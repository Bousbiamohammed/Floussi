package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import com.example.data.model.Currency
import com.example.data.model.EntryCategory
import com.example.data.model.ReceiptExtraction
import com.example.data.model.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max

private const val TAG = "ReceiptScannerService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_DIMENSION = 1440

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val ALLOWED_CATEGORIES = EntryCategory.entries.map { it.name }
private val ALLOWED_TYPES = listOf(
    TransactionType.VARIABLE_SPENDING.name,
    TransactionType.FIXED_BILL.name,
    TransactionType.INCOME.name,
)
private val ALLOWED_CURRENCIES = listOf("MAD", "USD", "EUR")

private val receiptSchema = Schema.obj(
    properties = mapOf(
        "merchantName" to Schema.string(
            description = "Clean store, restaurant, utility provider, or merchant name from the receipt.",
        ),
        "date" to Schema.string(
            description = "Receipt date formatted strictly as YYYY-MM-DD. Use empty string if missing.",
        ),
        "totalAmount" to Schema.double(
            description = "Final grand total paid on the receipt as a positive decimal number (no currency symbol).",
        ),
        "currency" to Schema.enumeration(
            values = ALLOWED_CURRENCIES,
            description = "Detected currency code: MAD (Moroccan Dirham / DH / د.م.), USD, or EUR. Default to MAD if unclear.",
        ),
        "suggestedCategory" to Schema.enumeration(
            values = ALLOWED_CATEGORIES,
            description = "Best matching expense or income category for this receipt.",
        ),
        "entryType" to Schema.enumeration(
            values = ALLOWED_TYPES,
            description = "FIXED_BILL for rent/utilities/internet/subscriptions, INCOME for payouts/refunds/invoices paid to user, otherwise VARIABLE_SPENDING.",
        ),
        "summary" to Schema.string(
            description = "Short 1-line note summarizing key items or bill reference (max 80 chars).",
        ),
        "confidence" to Schema.enumeration(
            values = listOf("high", "medium", "low"),
            description = "Extraction confidence based on image clarity.",
        ),
    ),
    optionalProperties = listOf("summary", "date"),
)

class ReceiptScannerService {

    private fun receiptConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = receiptSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL returns HTTP 400).
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = receiptConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = receiptConfig(ThinkingLevel.MINIMAL),
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun scanReceipt(
        bitmap: Bitmap,
        defaultCurrency: Currency,
    ): ReceiptExtraction = withContext(Dispatchers.Default) {
        val resized = downscaleIfNeeded(bitmap)
        val prompt = content {
            image(resized)
            text(
                """
                Analyze this receipt, invoice, or utility bill photo (may be in Arabic, French, or English).
                Extract:
                1. Merchant or provider name (merchantName)
                2. Transaction date in strict YYYY-MM-DD format (date)
                3. Final grand total amount as a decimal number (totalAmount)
                4. Currency among MAD, USD, EUR (if Moroccan DH/MAD/د.م. choose MAD; if ambiguous use ${defaultCurrency.code})
                5. Best category (suggestedCategory) and entryType (FIXED_BILL for rent/water/electricity/internet/subscriptions, INCOME for payouts/salary slips, otherwise VARIABLE_SPENDING)
                6. A very short summary note of the items purchased or billing month (summary)
                """.trimIndent(),
            )
        }

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI model returned an empty response.")
        }

        val json = JSONObject(jsonString)
        val merchant = json.optString("merchantName").trim().ifEmpty { "Receipt" }
        val dateIso = json.optString("date").trim()
        val total = json.optDouble("totalAmount", 0.0).coerceAtLeast(0.0)
        val currency = Currency.fromCode(json.optString("currency", defaultCurrency.code))
        val category = EntryCategory.fromName(json.optString("suggestedCategory"))
        val suggestedType = TransactionType.fromName(json.optString("entryType", category.defaultType.name))
        val summary = json.optString("summary", "").trim()
        val confidence = json.optString("confidence", "medium").trim()

        ReceiptExtraction(
            merchantName = merchant,
            dateIso = dateIso,
            totalAmount = total,
            currency = currency,
            suggestedCategory = category,
            suggestedType = suggestedType,
            summary = summary,
            confidence = confidence,
        )
    }

    private fun downscaleIfNeeded(bitmap: Bitmap): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= MAX_IMAGE_DIMENSION) return bitmap
        val scale = MAX_IMAGE_DIMENSION.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}

suspend fun decodeReceiptBitmap(context: Context, uri: Uri): Bitmap? =
    withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val longest = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (longest / sampleSize > MAX_IMAGE_DIMENSION * 2) {
                sampleSize *= 2
            }

            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            } ?: return@withContext null

            val rotationDegrees = context.contentResolver.openInputStream(uri)?.use { stream ->
                try {
                    when (
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL,
                        )
                    ) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } catch (_: Exception) {
                    0f
                }
            } ?: 0f

            if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            } else {
                decoded
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode receipt image from URI: $uri", e)
            null
        }
    }
