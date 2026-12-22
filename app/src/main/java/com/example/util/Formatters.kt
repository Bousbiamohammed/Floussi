package com.example.util

import com.example.data.model.AppLanguage
import com.example.data.model.ChartPeriod
import com.example.data.model.ChartPoint
import com.example.data.model.Currency
import com.example.data.model.DonutSegment
import com.example.data.model.EntryCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.SavingTip
import com.example.data.model.TipSeverity
import com.example.data.model.TransactionType
import com.example.i18n.FloussiStrings
import com.example.i18n.categoryLabel
import com.example.ui.theme.AmberSavings
import com.example.ui.theme.CoralExpense
import com.example.ui.theme.LimeIncome
import com.example.ui.theme.SkyFixed
import com.example.ui.theme.TealVariable
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

fun formatMoney(
    madAmount: Double,
    currency: Currency,
    compact: Boolean = false,
    showSign: Boolean = false,
): String {
    val converted = currency.fromMad(madAmount)
    val absVal = abs(converted)
    val sign = when {
        converted < -0.005 -> "−"
        showSign && converted > 0.005 -> "+"
        else -> ""
    }
    val symbols = DecimalFormatSymbols(Locale.US)
    val formattedNumber = if (compact && absVal >= 1000.0) {
        val k = absVal / 1000.0
        val df = DecimalFormat(if (k >= 10.0) "#,##0" else "#,##0.#", symbols)
        "${df.format(k)}k"
    } else {
        val showDecimals = currency != Currency.MAD && absVal < 1000.0 && (absVal % 1.0) > 0.01
        val pattern = if (showDecimals) "#,##0.00" else "#,##0"
        DecimalFormat(pattern, symbols).format(absVal)
    }

    return when (currency) {
        Currency.MAD -> "$sign$formattedNumber MAD"
        Currency.USD -> "$sign$$formattedNumber"
        Currency.EUR -> "$sign€$formattedNumber"
    }
}

fun formatShortDate(millis: Long, language: AppLanguage): String {
    val locale = when (language) {
        AppLanguage.AR -> Locale("ar", "MA")
        AppLanguage.FR -> Locale.FRENCH
        AppLanguage.EN -> Locale.US
    }
    return SimpleDateFormat("dd MMM yyyy", locale).format(Date(millis))
}

fun formatIsoDate(millis: Long): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
}

fun parseIsoDateToMillis(iso: String?): Long {
    if (iso.isNullOrBlank()) return System.currentTimeMillis()
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(iso.trim())
        parsed?.time ?: System.currentTimeMillis()
    } catch (_: Exception) {
        System.currentTimeMillis()
    }
}

fun computePeriodStartMillis(period: ChartPeriod): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    when (period) {
        ChartPeriod.MONTH_1 -> cal.add(Calendar.DAY_OF_YEAR, -29)
        ChartPeriod.MONTH_6 -> {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.add(Calendar.MONTH, -5)
        }
        ChartPeriod.YEAR_1 -> {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.add(Calendar.MONTH, -11)
        }
    }
    return cal.timeInMillis
}

fun buildChartSeries(
    transactions: List<FinanceTransaction>,
    period: ChartPeriod,
    strings: FloussiStrings,
): List<ChartPoint> {
    val now = Calendar.getInstance()
    return when (period) {
        ChartPeriod.MONTH_1 -> {
            // 6 five-day buckets across last 30 days
            val bucketCount = 6
            val buckets = (bucketCount - 1 downTo 0).map { idx ->
                val endCal = (now.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -idx * 5)
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                }
                val startCal = (endCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -4)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }
                val dayLabel = "${endCal.get(Calendar.DAY_OF_MONTH)}/${endCal.get(Calendar.MONTH) + 1}"
                val items = transactions.filter { it.dateMillis in startCal.timeInMillis..endCal.timeInMillis }
                bucketToChartPoint(dayLabel, items)
            }
            buckets
        }
        ChartPeriod.MONTH_6 -> {
            (5 downTo 0).map { offset ->
                val target = (now.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, -offset)
                }
                val month = target.get(Calendar.MONTH)
                val year = target.get(Calendar.YEAR)
                val items = transactions.filter { tx ->
                    val c = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
                    c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == month
                }
                bucketToChartPoint(strings.monthShortNames[month], items)
            }
        }
        ChartPeriod.YEAR_1 -> {
            (11 downTo 0).map { offset ->
                val target = (now.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, -offset)
                }
                val month = target.get(Calendar.MONTH)
                val year = target.get(Calendar.YEAR)
                val items = transactions.filter { tx ->
                    val c = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
                    c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == month
                }
                bucketToChartPoint(strings.monthShortNames[month], items)
            }
        }
    }
}

private fun bucketToChartPoint(label: String, items: List<FinanceTransaction>): ChartPoint {
    val income = items.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMad }
    val fixed = items.filter { it.type == TransactionType.FIXED_BILL }.sumOf { it.amountMad }
    val variable = items.filter { it.type == TransactionType.VARIABLE_SPENDING }.sumOf { it.amountMad }
    val expenses = fixed + variable
    return ChartPoint(
        label = label,
        incomeMad = income,
        expensesMad = expenses,
        variableSpendingMad = variable,
        fixedBillsMad = fixed,
        surplusMad = max(0.0, income - expenses),
    )
}

fun buildDonutSegments(
    incomeMad: Double,
    fixedMad: Double,
    variableMad: Double,
    strings: FloussiStrings,
    focusExpensesOnly: Boolean,
    variableItems: List<FinanceTransaction>,
): List<DonutSegment> {
    if (focusExpensesOnly) {
        val totalExp = fixedMad + variableMad
        if (totalExp <= 0.01) return emptyList()
        if (variableItems.isNotEmpty() && fixedMad <= 0.01) {
            val byCategory = variableItems.groupBy { it.category }
                .mapValues { (_, list) -> list.sumOf { it.amountMad } }
                .entries.sortedByDescending { it.value }
                .take(4)
            val sum = byCategory.sumOf { it.value }.coerceAtLeast(1.0)
            return byCategory.map { (cat, amt) ->
                DonutSegment(
                    id = cat.name,
                    label = strings.categoryLabel(cat),
                    amountMad = amt,
                    color = cat.color,
                    percentage = ((amt / sum) * 100f).toFloat(),
                )
            }
        }
        return listOf(
            DonutSegment(
                id = "fixed",
                label = strings.legendFixedTitle,
                amountMad = fixedMad,
                color = SkyFixed,
                percentage = ((fixedMad / totalExp) * 100f).toFloat(),
            ),
            DonutSegment(
                id = "variable",
                label = strings.legendVariableTitle,
                amountMad = variableMad,
                color = TealVariable,
                percentage = ((variableMad / totalExp) * 100f).toFloat(),
            ),
        ).filter { it.amountMad > 0.01 }
    }

    val surplus = max(0.0, incomeMad - (fixedMad + variableMad))
    val totalFlow = (fixedMad + variableMad + surplus).coerceAtLeast(incomeMad)
    if (totalFlow <= 0.01) return emptyList()
    return listOf(
        DonutSegment(
            id = "fixed",
            label = strings.legendFixedTitle,
            amountMad = fixedMad,
            color = SkyFixed,
            percentage = ((fixedMad / totalFlow) * 100f).toFloat(),
        ),
        DonutSegment(
            id = "variable",
            label = strings.legendVariableTitle,
            amountMad = variableMad,
            color = TealVariable,
            percentage = ((variableMad / totalFlow) * 100f).toFloat(),
        ),
        DonutSegment(
            id = "surplus",
            label = strings.legendSavingsTitle,
            amountMad = surplus,
            color = AmberSavings,
            percentage = ((surplus / totalFlow) * 100f).toFloat(),
        ),
    ).filter { it.amountMad > 0.01 }
}

fun computeSmartSavingTips(
    periodTransactions: List<FinanceTransaction>,
    allFixedBills: List<FinanceTransaction>,
    currency: Currency,
    strings: FloussiStrings,
): List<SavingTip> {
    val tips = mutableListOf<SavingTip>()
    val income = periodTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMad }
    val fixed = periodTransactions.filter { it.type == TransactionType.FIXED_BILL }.sumOf { it.amountMad }
    val variable = periodTransactions.filter { it.type == TransactionType.VARIABLE_SPENDING }.sumOf { it.amountMad }
    val expenses = fixed + variable
    val surplus = income - expenses
    val savingsRate = if (income > 0) ((surplus / income) * 100.0).roundToInt() else 0
    val fixedRatio = if (income > 0) ((fixed / income) * 100.0).roundToInt() else 0

    if (income > 0 && surplus < 0) {
        tips += SavingTip(
            id = "deficit",
            severity = TipSeverity.WARNING,
            title = strings.tipDeficitTitle,
            body = String.format(Locale.US, strings.tipDeficitBody, formatMoney(abs(surplus), currency)),
            metricBadge = formatMoney(surplus, currency, compact = true),
        )
    }

    val unpaidBills = allFixedBills.filter { !it.isPaid }
    if (unpaidBills.isNotEmpty()) {
        val unpaidTotal = unpaidBills.sumOf { it.amountMad }
        tips += SavingTip(
            id = "unpaid",
            severity = TipSeverity.WARNING,
            title = strings.tipUnpaidTitle,
            body = String.format(Locale.US, strings.tipUnpaidBody, unpaidBills.size, formatMoney(unpaidTotal, currency)),
            metricBadge = "${unpaidBills.size} ${strings.unpaidBillsCount}",
        )
    }

    if (fixedRatio >= 45 && income > 0) {
        tips += SavingTip(
            id = "high_fixed",
            severity = TipSeverity.WARNING,
            title = strings.tipHighFixedTitle,
            body = String.format(Locale.US, strings.tipHighFixedBody, fixedRatio),
            metricBadge = "$fixedRatio%",
        )
    }

    val subsTotal = allFixedBills.filter { it.category == EntryCategory.SUBSCRIPTIONS }.sumOf { it.amountMad }
    if (subsTotal > 0) {
        tips += SavingTip(
            id = "subs",
            severity = TipSeverity.INFO,
            title = strings.tipSubsTitle,
            body = String.format(
                Locale.US,
                strings.tipSubsBody,
                formatMoney(subsTotal, currency),
                formatMoney(subsTotal * 0.3, currency),
            ),
            metricBadge = "-30%",
        )
    }

    val topVar = periodTransactions
        .filter { it.type == TransactionType.VARIABLE_SPENDING }
        .groupBy { it.category }
        .mapValues { (_, list) -> list.sumOf { it.amountMad } }
        .maxByOrNull { it.value }
    if (topVar != null && variable > 0) {
        val share = ((topVar.value / variable) * 100.0).roundToInt()
        tips += SavingTip(
            id = "top_cat",
            severity = TipSeverity.INFO,
            title = strings.tipTopCategoryTitle,
            body = String.format(
                Locale.US,
                strings.tipTopCategoryBody,
                strings.categoryLabel(topVar.key),
                formatMoney(topVar.value, currency),
                share,
                formatMoney(topVar.value * 0.15, currency),
            ),
            metricBadge = "$share%",
        )
    }

    if (income > 0 && savingsRate >= 20) {
        tips += SavingTip(
            id = "great_savings",
            severity = TipSeverity.POSITIVE,
            title = strings.tipGreatSavingsTitle,
            body = String.format(
                Locale.US,
                strings.tipGreatSavingsBody,
                savingsRate,
                formatMoney(surplus, currency),
            ),
            metricBadge = "$savingsRate%",
        )
    } else if (income > 0 && surplus >= 0) {
        val needed = max(0.0, income * 0.20 - surplus)
        tips += SavingTip(
            id = "low_savings",
            severity = TipSeverity.INFO,
            title = strings.tipLowSavingsTitle,
            body = String.format(
                Locale.US,
                strings.tipLowSavingsBody,
                savingsRate,
                formatMoney(needed, currency),
            ),
            metricBadge = "20%",
        )
    }

    return tips.take(4)
}

fun metricColor(isIncome: Boolean, isFixed: Boolean = false): androidx.compose.ui.graphics.Color =
    when {
        isIncome -> LimeIncome
        isFixed -> SkyFixed
        else -> CoralExpense
    }
