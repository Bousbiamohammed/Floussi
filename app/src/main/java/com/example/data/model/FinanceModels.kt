package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberSavings
import com.example.ui.theme.CardBankEnd
import com.example.ui.theme.CardBankStart
import com.example.ui.theme.CardBusinessEnd
import com.example.ui.theme.CardBusinessStart
import com.example.ui.theme.CardCashEnd
import com.example.ui.theme.CardCashStart
import com.example.ui.theme.CardCoralEnd
import com.example.ui.theme.CardCoralStart
import com.example.ui.theme.CardVaultEnd
import com.example.ui.theme.CardVaultStart
import com.example.ui.theme.CoralExpense
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LimeIncome
import com.example.ui.theme.SkyFixed
import com.example.ui.theme.TealVariable

enum class AppLanguage(val code: String, val label: String, val isRtl: Boolean) {
    EN("EN", "English", false),
    FR("FR", "Français", false),
    AR("AR", "العربية", true);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}

/**
 * Internal amounts are stored in base currency (MAD) so switching display currency
 * converts cleanly without drifting ratios.
 */
enum class Currency(
    val code: String,
    val symbol: String,
    val rateFromMad: Double,
) {
    MAD("MAD", "MAD", 1.0),
    USD("USD", "$", 0.10),
    EUR("EUR", "€", 0.092);

    fun fromMad(madAmount: Double): Double = madAmount * rateFromMad
    fun toMad(displayAmount: Double): Double = displayAmount / rateFromMad

    companion object {
        fun fromCode(code: String?): Currency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MAD
    }
}

enum class AppMode {
    ANALYSIS,
    SAVING_PLAN,
}

enum class ChartPeriod(val months: Int) {
    MONTH_1(1),
    MONTH_6(6),
    YEAR_1(12),
}

enum class ChartMetric {
    COMBINED,
    INCOME,
    EXPENSES,
    SPENDING,
}

enum class AccountThemeKey(
    val startColor: Color,
    val endColor: Color,
    val accentColor: Color,
) {
    BANK(CardBankStart, CardBankEnd, LimeIncome),
    CASH(CardCashStart, CardCashEnd, TealVariable),
    VAULT(CardVaultStart, CardVaultEnd, AmberSavings),
    BUSINESS(CardBusinessStart, CardBusinessEnd, IndigoAccent),
    CORAL(CardCoralStart, CardCoralEnd, CoralExpense);

    companion object {
        fun fromName(name: String?): AccountThemeKey =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: BANK
    }
}

enum class TransactionType {
    INCOME,
    FIXED_BILL,
    VARIABLE_SPENDING;

    companion object {
        fun fromName(name: String?): TransactionType =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: VARIABLE_SPENDING
    }
}

enum class EntryCategory(
    val color: Color,
    val defaultType: TransactionType,
) {
    SALARY(LimeIncome, TransactionType.INCOME),
    FREELANCE(TealVariable, TransactionType.INCOME),
    BONUS(AmberSavings, TransactionType.INCOME),
    INVESTMENT(SkyFixed, TransactionType.INCOME),
    RENT(SkyFixed, TransactionType.FIXED_BILL),
    WATER(SkyFixed, TransactionType.FIXED_BILL),
    ELECTRICITY(AmberSavings, TransactionType.FIXED_BILL),
    INTERNET(IndigoAccent, TransactionType.FIXED_BILL),
    SUBSCRIPTIONS(CoralExpense, TransactionType.FIXED_BILL),
    GROCERIES(TealVariable, TransactionType.VARIABLE_SPENDING),
    DINING(AmberSavings, TransactionType.VARIABLE_SPENDING),
    TRANSPORT(SkyFixed, TransactionType.VARIABLE_SPENDING),
    SHOPPING(CoralExpense, TransactionType.VARIABLE_SPENDING),
    HEALTH(TealVariable, TransactionType.VARIABLE_SPENDING),
    ENTERTAINMENT(IndigoAccent, TransactionType.VARIABLE_SPENDING),
    OTHER_EXPENSE(CoralExpense, TransactionType.VARIABLE_SPENDING);

    companion object {
        fun fromName(name: String?): EntryCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: OTHER_EXPENSE
    }
}

data class Account(
    val id: Long = 0,
    val name: String,
    val presetKey: String? = null,
    val lastFour: String,
    val baseBalanceMad: Double,
    val themeKey: AccountThemeKey,
    val isDefault: Boolean = false,
)

data class AccountSummary(
    val account: Account,
    val liveBalanceMad: Double,
    val periodIncomeMad: Double,
    val periodExpenseMad: Double,
)

data class FinanceTransaction(
    val id: Long = 0,
    val accountId: Long,
    val title: String,
    val amountMad: Double,
    val type: TransactionType,
    val category: EntryCategory,
    val dateMillis: Long,
    val isPaid: Boolean = true,
    val dueDay: Int? = null,
    val notes: String = "",
    val receiptScanned: Boolean = false,
)

data class SavingsGoal(
    val id: Long = 0,
    val title: String,
    val presetKey: String? = null,
    val targetMad: Double,
    val savedMad: Double,
    val monthlyTargetMad: Double,
    val targetMonths: Int,
    val accentKey: AccountThemeKey = AccountThemeKey.VAULT,
)

data class SavingRule(
    val id: Long = 0,
    val ruleKey: String,
    val title: String,
    val description: String,
    val percentageOrAmount: Double,
    val isEnabled: Boolean,
)

data class ChartPoint(
    val label: String,
    val incomeMad: Double,
    val expensesMad: Double,
    val variableSpendingMad: Double,
    val fixedBillsMad: Double,
    val surplusMad: Double,
)

data class DonutSegment(
    val id: String,
    val label: String,
    val amountMad: Double,
    val color: Color,
    val percentage: Float,
)

data class SavingTip(
    val id: String,
    val severity: TipSeverity,
    val title: String,
    val body: String,
    val metricBadge: String,
)

enum class TipSeverity {
    POSITIVE,
    INFO,
    WARNING,
}

data class ReceiptExtraction(
    val merchantName: String,
    val dateIso: String,
    val totalAmount: Double,
    val currency: Currency,
    val suggestedCategory: EntryCategory,
    val suggestedType: TransactionType,
    val summary: String,
    val confidence: String,
)

data class FinanceBackupPayload(
    val exportedAtMillis: Long,
    val baseCurrency: String = "MAD",
    val accounts: List<Account>,
    val transactions: List<FinanceTransaction>,
    val goals: List<SavingsGoal>,
    val rules: List<SavingRule>,
)
