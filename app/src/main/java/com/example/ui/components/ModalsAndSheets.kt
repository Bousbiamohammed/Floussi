package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Account
import com.example.data.model.AccountThemeKey
import com.example.data.model.Currency
import com.example.data.model.EntryCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.SavingsGoal
import com.example.data.model.TransactionType
import com.example.i18n.FloussiStrings
import com.example.i18n.categoryLabel
import com.example.i18n.typeLabel
import com.example.ui.ReceiptScanState
import com.example.ui.theme.AmberSavings
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralExpense
import com.example.ui.theme.CoralExpenseSoft
import com.example.ui.theme.InkOnLime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LimeIncome
import com.example.ui.theme.LimeIncomeSoft
import com.example.ui.theme.SkyFixed
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TealVariable
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.formatIsoDate
import com.example.util.parseIsoDateToMillis
import java.util.Locale

data class TransactionDraft(
    val editingId: Long = 0L,
    val initialAccountId: Long,
    val initialTitle: String = "",
    val initialAmountDisplay: String = "",
    val initialType: TransactionType = TransactionType.VARIABLE_SPENDING,
    val initialCategory: EntryCategory = EntryCategory.GROCERIES,
    val initialDateMillis: Long = System.currentTimeMillis(),
    val initialIsPaid: Boolean = true,
    val initialDueDay: String = "1",
    val initialNotes: String = "",
    val initialReceiptScanned: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEntryBottomSheet(
    draft: TransactionDraft,
    accounts: List<Account>,
    currency: Currency,
    strings: FloussiStrings,
    scanState: ReceiptScanState,
    cameraWarning: String?,
    onScanCameraClick: () -> Unit,
    onScanUploadClick: () -> Unit,
    onDismissError: () -> Unit,
    onSave: (
        id: Long,
        accountId: Long,
        title: String,
        amountDisplay: Double,
        type: TransactionType,
        category: EntryCategory,
        dateMillis: Long,
        isPaid: Boolean,
        dueDay: Int?,
        notes: String,
        receiptScanned: Boolean,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember(draft) { mutableStateOf(draft.initialType) }
    var selectedAccountId by remember(draft) {
        mutableStateOf(draft.initialAccountId.takeIf { id -> accounts.any { it.id == id } } ?: accounts.firstOrNull()?.id ?: 1L)
    }
    var selectedCategory by remember(draft) { mutableStateOf(draft.initialCategory) }
    var title by remember(draft) { mutableStateOf(draft.initialTitle) }
    var amountText by remember(draft) { mutableStateOf(draft.initialAmountDisplay) }
    var dateIso by remember(draft) { mutableStateOf(formatIsoDate(draft.initialDateMillis)) }
    var dueDayText by remember(draft) { mutableStateOf(draft.initialDueDay) }
    var isPaid by remember(draft) { mutableStateOf(draft.initialIsPaid) }
    var notes by remember(draft) { mutableStateOf(draft.initialNotes) }
    var receiptScanned by remember(draft) { mutableStateOf(draft.initialReceiptScanned) }
    var detectedCurrencyHint by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Auto-fill form whenever AI receipt extraction finishes
    LaunchedEffect(scanState) {
        if (scanState is ReceiptScanState.Success) {
            val ext = scanState.extraction
            title = ext.merchantName
            if (ext.dateIso.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                dateIso = ext.dateIso
            }
            val amountInMad = ext.currency.toMad(ext.totalAmount)
            val convertedDisplay = currency.fromMad(amountInMad)
            amountText = if (convertedDisplay > 0.0) {
                String.format(Locale.US, "%.2f", convertedDisplay).trimEnd('0').trimEnd('.')
            } else ""
            detectedCurrencyHint = if (ext.currency != currency) {
                "${strings.detectedCurrencyNote} ${ext.totalAmount} ${ext.currency.code}"
            } else null
            selectedCategory = ext.suggestedCategory
            selectedType = ext.suggestedType
            if (ext.summary.isNotBlank()) {
                notes = ext.summary
            }
            receiptScanned = true
            errorMsg = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceElevated,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (draft.editingId == 0L) strings.modalAddEntryTitle else strings.modalEditEntryTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.close,
                        tint = TextSecondary,
                    )
                }
            }

            // AI Receipt Scanner Card
            AiReceiptScannerCard(
                scanState = scanState,
                cameraWarning = cameraWarning,
                detectedCurrencyHint = detectedCurrencyHint,
                strings = strings,
                onCameraClick = onScanCameraClick,
                onUploadClick = onScanUploadClick,
                onRetryClick = {
                    onDismissError()
                    onScanUploadClick()
                },
            )

            // Entry Type Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    TransactionType.VARIABLE_SPENDING to TealVariable,
                    TransactionType.FIXED_BILL to SkyFixed,
                    TransactionType.INCOME to LimeIncome,
                ).forEach { (type, accent) ->
                    val active = selectedType == type
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) accent else SurfaceContainerHigh)
                            .border(1.dp, if (active) accent else BorderSubtle, RoundedCornerShape(12.dp))
                            .clickable {
                                selectedType = type
                                if (selectedCategory.defaultType != type) {
                                    selectedCategory = EntryCategory.entries.first { it.defaultType == type }
                                }
                            }
                            .testTag("entry_type_${type.name.lowercase()}")
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.typeLabel(type),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (active) InkOnLime else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Title / Merchant
            FloussiOutlinedField(
                value = title,
                onValueChange = {
                    title = it
                    errorMsg = null
                },
                label = strings.titleLabel,
                testTag = "entry_title_input",
            )

            // Amount + Date side by side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FloussiOutlinedField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMsg = null
                    },
                    label = "${strings.amountLabel} (${currency.code})",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "entry_amount_input",
                    modifier = Modifier.weight(1.1f),
                )
                FloussiOutlinedField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = "${strings.dateLabel} (YYYY-MM-DD)",
                    testTag = "entry_date_input",
                    modifier = Modifier.weight(1f),
                )
            }

            // Account Selector Chips
            Text(
                text = strings.accountLabel,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(accounts, key = { it.id }) { acc ->
                    val selected = acc.id == selectedAccountId
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) LimeIncomeSoft else SurfaceContainerHigh)
                            .border(
                                1.dp,
                                if (selected) LimeIncome else BorderSubtle,
                                RoundedCornerShape(50),
                            )
                            .clickable { selectedAccountId = acc.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${localizedAccountTitle(acc, strings)} ••${acc.lastFour}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) LimeIncome else TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Category Chips filtered by type (or all)
            Text(
                text = strings.categoryLabel,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            val categoryOptions = EntryCategory.entries.filter { it.defaultType == selectedType }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categoryOptions, key = { it.name }) { cat ->
                    val selected = cat == selectedCategory
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) cat.color.copy(alpha = 0.2f) else SurfaceContainerHigh)
                            .border(
                                1.dp,
                                if (selected) cat.color else BorderSubtle,
                                RoundedCornerShape(50),
                            )
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = categoryIcon(cat),
                                contentDescription = null,
                                tint = if (selected) cat.color else TextSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.categoryLabel(cat),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) cat.color else TextPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Fixed Bill options: Due day + Paid toggle
            if (selectedType == TransactionType.FIXED_BILL) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FloussiOutlinedField(
                        value = dueDayText,
                        onValueChange = { dueDayText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = strings.dueDayLabel,
                        keyboardType = KeyboardType.Number,
                        testTag = "entry_due_day_input",
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = strings.markAsPaid,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = isPaid,
                            onCheckedChange = { isPaid = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = InkOnLime,
                                checkedTrackColor = LimeIncome,
                            ),
                        )
                    }
                }
            }

            // Notes
            FloussiOutlinedField(
                value = notes,
                onValueChange = { notes = it },
                label = strings.notesLabel,
                testTag = "entry_notes_input",
            )

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralExpense,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderStrong),
                ) {
                    Text(strings.cancel, color = TextPrimary)
                }
                Button(
                    onClick = {
                        val parsedAmount = amountText.replace(',', '.').toDoubleOrNull()
                        if (title.isBlank()) {
                            errorMsg = strings.validationTitleError
                            return@Button
                        }
                        if (parsedAmount == null || parsedAmount <= 0.0) {
                            errorMsg = strings.validationAmountError
                            return@Button
                        }
                        onSave(
                            draft.editingId,
                            selectedAccountId,
                            title,
                            parsedAmount,
                            selectedType,
                            selectedCategory,
                            parseIsoDateToMillis(dateIso),
                            isPaid,
                            dueDayText.toIntOrNull(),
                            notes,
                            receiptScanned,
                        )
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp)
                        .testTag("save_entry_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LimeIncome,
                        contentColor = InkOnLime,
                    ),
                ) {
                    Text(
                        text = strings.save,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun AiReceiptScannerCard(
    scanState: ReceiptScanState,
    cameraWarning: String?,
    detectedCurrencyHint: String?,
    strings: FloussiStrings,
    onCameraClick: () -> Unit,
    onUploadClick: () -> Unit,
    onRetryClick: () -> Unit,
) {
    val previewBitmap: Bitmap? = when (scanState) {
        is ReceiptScanState.Scanning -> scanState.preview
        is ReceiptScanState.Success -> scanState.preview
        is ReceiptScanState.Error -> scanState.preview
        ReceiptScanState.Idle -> null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(SurfaceContainerHigh, Color(0xFF1B2418)),
                ),
            )
            .border(1.dp, LimeIncome.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = strings.receiptImagePreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, BorderStrong, RoundedCornerShape(12.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(LimeIncomeSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = LimeIncome,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = strings.aiScanBannerTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        if (scanState is ReceiptScanState.Success) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(LimeIncomeSoft)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = strings.scanSuccessBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LimeIncome,
                                )
                            }
                        }
                    }
                    Text(
                        text = when (scanState) {
                            is ReceiptScanState.Scanning -> strings.scanningReceipt
                            is ReceiptScanState.Success -> detectedCurrencyHint ?: strings.aiScanBannerDesc
                            is ReceiptScanState.Error -> scanState.message
                            ReceiptScanState.Idle -> strings.aiScanBannerDesc
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (scanState is ReceiptScanState.Error) CoralExpense else TextSecondary,
                    )
                }

                if (scanState is ReceiptScanState.Scanning) {
                    CircularProgressIndicator(
                        color = LimeIncome,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            if (cameraWarning != null) {
                Text(
                    text = cameraWarning,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberSavings,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LimeIncome)
                        .clickable(enabled = scanState !is ReceiptScanState.Scanning, onClick = onCameraClick)
                        .testTag("receipt_camera_button")
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = InkOnLime,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.scanWithCamera,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkOnLime,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceElevated)
                        .border(1.dp, BorderStrong, RoundedCornerShape(12.dp))
                        .clickable(enabled = scanState !is ReceiptScanState.Scanning, onClick = onUploadClick)
                        .testTag("receipt_upload_button")
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.uploadReceipt,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                        )
                    }
                }
            }

            if (scanState is ReceiptScanState.Error) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CoralExpenseSoft)
                        .clickable(onClick = onRetryClick)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = CoralExpense,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${strings.scanErrorTitle} · ${strings.scanRetry}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = CoralExpense,
                    )
                }
            }
        }
    }
}

@Composable
fun AddAccountDialog(
    currency: Currency,
    strings: FloussiStrings,
    onSave: (name: String, lastFour: String, openingBalanceDisplay: Double, themeKey: AccountThemeKey) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var lastFour by remember { mutableStateOf("4082") }
    var balanceText by remember { mutableStateOf("0") }
    var themeKey by remember { mutableStateOf(AccountThemeKey.BANK) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, BorderSubtle),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.addAccount,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
                FloussiOutlinedField(
                    value = name,
                    onValueChange = { name = it },
                    label = strings.accountNameLabel,
                    testTag = "account_name_input",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FloussiOutlinedField(
                        value = lastFour,
                        onValueChange = { lastFour = it.filter { c -> c.isDigit() }.take(4) },
                        label = strings.accountLastFourLabel,
                        keyboardType = KeyboardType.Number,
                        testTag = "account_last_four_input",
                        modifier = Modifier.weight(1f),
                    )
                    FloussiOutlinedField(
                        value = balanceText,
                        onValueChange = { balanceText = it },
                        label = "${strings.initialBalanceLabel} (${currency.code})",
                        keyboardType = KeyboardType.Decimal,
                        testTag = "account_balance_input",
                        modifier = Modifier.weight(1.2f),
                    )
                }
                Text(
                    text = strings.accountColorLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccountThemeKey.entries.forEach { key ->
                        val selected = key == themeKey
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(key.accentColor)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) TextPrimary else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { themeKey = key },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderStrong),
                    ) { Text(strings.cancel, color = TextPrimary) }
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onSave(
                                    name,
                                    lastFour,
                                    balanceText.replace(',', '.').toDoubleOrNull() ?: 0.0,
                                    themeKey,
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LimeIncome,
                            contentColor = InkOnLime,
                        ),
                    ) { Text(strings.save, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun AddGoalDialog(
    currency: Currency,
    strings: FloussiStrings,
    onSave: (title: String, target: Double, saved: Double, months: Int, accentKey: AccountThemeKey) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var savedText by remember { mutableStateOf("0") }
    var monthsText by remember { mutableStateOf("12") }
    var accentKey by remember { mutableStateOf(AccountThemeKey.VAULT) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, BorderSubtle),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.addGoal,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
                FloussiOutlinedField(
                    value = title,
                    onValueChange = { title = it },
                    label = strings.goalTitleLabel,
                    testTag = "goal_title_input",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FloussiOutlinedField(
                        value = targetText,
                        onValueChange = { targetText = it },
                        label = "${strings.goalTargetLabel} (${currency.code})",
                        keyboardType = KeyboardType.Decimal,
                        testTag = "goal_target_input",
                        modifier = Modifier.weight(1f),
                    )
                    FloussiOutlinedField(
                        value = savedText,
                        onValueChange = { savedText = it },
                        label = strings.goalSavedLabel,
                        keyboardType = KeyboardType.Decimal,
                        testTag = "goal_saved_input",
                        modifier = Modifier.weight(1f),
                    )
                }
                FloussiOutlinedField(
                    value = monthsText,
                    onValueChange = { monthsText = it.filter { c -> c.isDigit() }.take(3) },
                    label = strings.goalMonthsLabel,
                    keyboardType = KeyboardType.Number,
                    testTag = "goal_months_input",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(AccountThemeKey.VAULT, AccountThemeKey.CASH, AccountThemeKey.BANK, AccountThemeKey.BUSINESS).forEach { key ->
                        val selected = key == accentKey
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(key.accentColor)
                                .border(
                                    if (selected) 3.dp else 1.dp,
                                    if (selected) TextPrimary else Color.Transparent,
                                    CircleShape,
                                )
                                .clickable { accentKey = key },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderStrong),
                    ) { Text(strings.cancel, color = TextPrimary) }
                    Button(
                        onClick = {
                            val target = targetText.replace(',', '.').toDoubleOrNull() ?: 0.0
                            if (title.isNotBlank() && target > 0.0) {
                                onSave(
                                    title,
                                    target,
                                    savedText.replace(',', '.').toDoubleOrNull() ?: 0.0,
                                    monthsText.toIntOrNull()?.coerceAtLeast(1) ?: 12,
                                    accentKey,
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LimeIncome,
                            contentColor = InkOnLime,
                        ),
                    ) { Text(strings.save, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun ContributeGoalDialog(
    goal: SavingsGoal,
    currency: Currency,
    strings: FloussiStrings,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var amountText by remember { mutableStateOf("500") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, BorderSubtle),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = localizedGoalTitle(goal, strings),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
                FloussiOutlinedField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "${strings.contributeAmountLabel} (${currency.code})",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "contribute_amount_input",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderStrong),
                    ) { Text(strings.cancel, color = TextPrimary) }
                    Button(
                        onClick = {
                            val amt = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
                            if (amt > 0.0) onConfirm(amt)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LimeIncome,
                            contentColor = InkOnLime,
                        ),
                    ) { Text(strings.confirm, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun DataBackupDialog(
    strings: FloussiStrings,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportJson: () -> Unit,
    onResetSample: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, BorderSubtle),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.dataModalTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = TextSecondary)
                    }
                }
                Text(
                    text = strings.dataModalSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )

                BackupActionRow(
                    icon = Icons.Rounded.Download,
                    label = strings.exportJson,
                    accent = LimeIncome,
                    onClick = onExportJson,
                )
                BackupActionRow(
                    icon = Icons.Rounded.Download,
                    label = strings.exportCsv,
                    accent = SkyFixed,
                    onClick = onExportCsv,
                )
                BackupActionRow(
                    icon = Icons.Rounded.Upload,
                    label = strings.importJson,
                    accent = AmberSavings,
                    onClick = onImportJson,
                )
                BackupActionRow(
                    icon = Icons.Rounded.Refresh,
                    label = strings.resetSampleData,
                    accent = CoralExpense,
                    onClick = onResetSample,
                )

                Text(
                    text = strings.syncReadyNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun BackupActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceContainerHigh)
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
        )
    }
}

@Composable
private fun FloussiOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = if (keyboardType == KeyboardType.Decimal || keyboardType == KeyboardType.Number) {
                JetBrainsMonoFamily
            } else {
                MaterialTheme.typography.bodyMedium.fontFamily
            },
            color = TextPrimary,
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = LimeIncome,
            unfocusedBorderColor = BorderSubtle,
            focusedLabelColor = LimeIncome,
            unfocusedLabelColor = TextSecondary,
            cursorColor = LimeIncome,
            focusedContainerColor = SurfaceContainerHigh,
            unfocusedContainerColor = SurfaceContainerHigh,
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
    )
}
