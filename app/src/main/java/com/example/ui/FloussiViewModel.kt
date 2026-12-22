package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.ReceiptScannerService
import com.example.ai.decodeReceiptBitmap
import com.example.data.local.SettingsStore
import com.example.data.model.Account
import com.example.data.model.AccountSummary
import com.example.data.model.AccountThemeKey
import com.example.data.model.AppLanguage
import com.example.data.model.AppMode
import com.example.data.model.ChartMetric
import com.example.data.model.ChartPeriod
import com.example.data.model.Currency
import com.example.data.model.EntryCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.ReceiptExtraction
import com.example.data.model.SavingRule
import com.example.data.model.SavingsGoal
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceRepository
import com.example.util.computePeriodStartMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "FloussiViewModel"

sealed interface ReceiptScanState {
    data object Idle : ReceiptScanState
    data class Scanning(val preview: Bitmap?) : ReceiptScanState
    data class Success(
        val extraction: ReceiptExtraction,
        val preview: Bitmap?,
    ) : ReceiptScanState
    data class Error(
        val message: String,
        val preview: Bitmap?,
    ) : ReceiptScanState
}

enum class EntriesTab {
    ALL,
    FIXED_BILLS,
    INCOME,
    SPENDING,
}

data class FloussiUiState(
    val language: AppLanguage = AppLanguage.EN,
    val currency: Currency = Currency.MAD,
    val mode: AppMode = AppMode.ANALYSIS,
    val selectedAccountId: Long? = null,
    val chartPeriod: ChartPeriod = ChartPeriod.MONTH_6,
    val chartMetric: ChartMetric = ChartMetric.COMBINED,
    val entriesTab: EntriesTab = EntriesTab.ALL,
    val accounts: List<Account> = emptyList(),
    val accountSummaries: List<AccountSummary> = emptyList(),
    val allTransactions: List<FinanceTransaction> = emptyList(),
    val filteredTransactions: List<FinanceTransaction> = emptyList(),
    val periodTransactions: List<FinanceTransaction> = emptyList(),
    val goals: List<SavingsGoal> = emptyList(),
    val rules: List<SavingRule> = emptyList(),
    val totalNetBalanceMad: Double = 0.0,
    val periodIncomeMad: Double = 0.0,
    val periodFixedBillsMad: Double = 0.0,
    val periodVariableSpendingMad: Double = 0.0,
    val periodExpensesMad: Double = 0.0,
    val periodSurplusMad: Double = 0.0,
    val isLoading: Boolean = true,
)

class FloussiViewModel(
    private val repository: FinanceRepository,
    private val settingsStore: SettingsStore,
    private val receiptScanner: ReceiptScannerService = ReceiptScannerService(),
) : ViewModel() {

    private val _language = MutableStateFlow(settingsStore.getLanguage())
    private val _currency = MutableStateFlow(settingsStore.getCurrency())
    private val _mode = MutableStateFlow(AppMode.ANALYSIS)
    private val _selectedAccountId = MutableStateFlow<Long?>(null)
    private val _chartPeriod = MutableStateFlow(ChartPeriod.MONTH_6)
    private val _chartMetric = MutableStateFlow(ChartMetric.COMBINED)
    private val _entriesTab = MutableStateFlow(EntriesTab.ALL)

    private val _receiptScanState = MutableStateFlow<ReceiptScanState>(ReceiptScanState.Idle)
    val receiptScanState: StateFlow<ReceiptScanState> = _receiptScanState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val controlsFlow = combine(
        _language,
        _currency,
        _mode,
        _selectedAccountId,
        _chartPeriod,
    ) { lang, curr, mode, accId, period ->
        ControlsSnapshot(lang, curr, mode, accId, period)
    }

    private val secondaryControlsFlow = combine(
        _chartMetric,
        _entriesTab,
    ) { metric, tab ->
        metric to tab
    }

    private val dataFlow = combine(
        repository.accounts,
        repository.transactions,
        repository.goals,
        repository.rules,
    ) { accounts, transactions, goals, rules ->
        DataSnapshot(accounts, transactions, goals, rules)
    }

    val uiState: StateFlow<FloussiUiState> = combine(
        controlsFlow,
        secondaryControlsFlow,
        dataFlow,
    ) { controls, (metric, tab), data ->
        val periodStart = computePeriodStartMillis(controls.period)

        val summaries = data.accounts.map { account ->
            val accTxs = data.transactions.filter { it.accountId == account.id }
            val netTx = accTxs.sumOf { tx ->
                when (tx.type) {
                    TransactionType.INCOME -> tx.amountMad
                    TransactionType.FIXED_BILL -> if (tx.isPaid) -tx.amountMad else 0.0
                    TransactionType.VARIABLE_SPENDING -> -tx.amountMad
                }
            }
            val periodAccTxs = accTxs.filter { it.dateMillis >= periodStart }
            val pInc = periodAccTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMad }
            val pExp = periodAccTxs.filter { it.type != TransactionType.INCOME }.sumOf { it.amountMad }
            AccountSummary(
                account = account,
                liveBalanceMad = account.baseBalanceMad + netTx,
                periodIncomeMad = pInc,
                periodExpenseMad = pExp,
            )
        }

        val scopedTransactions = if (controls.selectedAccountId != null) {
            data.transactions.filter { it.accountId == controls.selectedAccountId }
        } else {
            data.transactions
        }

        val periodTxs = scopedTransactions.filter { it.dateMillis >= periodStart }
        val pIncome = periodTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMad }
        val pFixed = periodTxs.filter { it.type == TransactionType.FIXED_BILL }.sumOf { it.amountMad }
        val pVariable = periodTxs.filter { it.type == TransactionType.VARIABLE_SPENDING }.sumOf { it.amountMad }
        val pExpenses = pFixed + pVariable

        val displayedNetBalance = if (controls.selectedAccountId != null) {
            summaries.firstOrNull { it.account.id == controls.selectedAccountId }?.liveBalanceMad ?: 0.0
        } else {
            summaries.sumOf { it.liveBalanceMad }
        }

        FloussiUiState(
            language = controls.language,
            currency = controls.currency,
            mode = controls.mode,
            selectedAccountId = controls.selectedAccountId,
            chartPeriod = controls.period,
            chartMetric = metric,
            entriesTab = tab,
            accounts = data.accounts,
            accountSummaries = summaries,
            allTransactions = data.transactions,
            filteredTransactions = scopedTransactions,
            periodTransactions = periodTxs,
            goals = data.goals,
            rules = data.rules,
            totalNetBalanceMad = displayedNetBalance,
            periodIncomeMad = pIncome,
            periodFixedBillsMad = pFixed,
            periodVariableSpendingMad = pVariable,
            periodExpensesMad = pExpenses,
            periodSurplusMad = pIncome - pExpenses,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FloussiUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun setLanguage(language: AppLanguage) {
        _language.value = language
        settingsStore.setLanguage(language)
    }

    fun setCurrency(currency: Currency) {
        _currency.value = currency
        settingsStore.setCurrency(currency)
    }

    fun setMode(mode: AppMode) {
        _mode.value = mode
    }

    fun selectAccountFilter(accountId: Long?) {
        _selectedAccountId.value = if (_selectedAccountId.value == accountId) null else accountId
    }

    fun setChartPeriod(period: ChartPeriod) {
        _chartPeriod.value = period
    }

    fun setChartMetric(metric: ChartMetric) {
        _chartMetric.value = metric
    }

    fun setEntriesTab(tab: EntriesTab) {
        _entriesTab.value = tab
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun addAccount(
        name: String,
        lastFour: String,
        openingBalanceDisplay: Double,
        themeKey: AccountThemeKey,
    ) {
        val currentCurrency = _currency.value
        val cleanLastFour = lastFour.filter { it.isDigit() }.takeLast(4).padStart(4, '0')
        viewModelScope.launch {
            repository.addAccount(
                Account(
                    name = name.trim(),
                    presetKey = null,
                    lastFour = cleanLastFour,
                    baseBalanceMad = currentCurrency.toMad(openingBalanceDisplay),
                    themeKey = themeKey,
                ),
            )
        }
    }

    fun upsertTransaction(
        id: Long = 0L,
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
    ) {
        val amountMad = _currency.value.toMad(amountDisplay)
        viewModelScope.launch {
            repository.upsertTransaction(
                FinanceTransaction(
                    id = id,
                    accountId = accountId,
                    title = title.trim(),
                    amountMad = amountMad,
                    type = type,
                    category = category,
                    dateMillis = dateMillis,
                    isPaid = isPaid,
                    dueDay = if (type == TransactionType.FIXED_BILL) dueDay?.coerceIn(1, 31) else null,
                    notes = notes.trim(),
                    receiptScanned = receiptScanned,
                ),
            )
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    fun toggleTransactionPaid(id: Long, isPaid: Boolean) {
        viewModelScope.launch {
            repository.toggleTransactionPaid(id, isPaid)
        }
    }

    fun addGoal(
        title: String,
        targetDisplay: Double,
        savedDisplay: Double,
        targetMonths: Int,
        accentKey: AccountThemeKey,
    ) {
        val curr = _currency.value
        val targetMad = curr.toMad(targetDisplay).coerceAtLeast(1.0)
        val savedMad = curr.toMad(savedDisplay).coerceAtLeast(0.0)
        val months = targetMonths.coerceAtLeast(1)
        val monthly = ((targetMad - savedMad).coerceAtLeast(0.0) / months)
        viewModelScope.launch {
            repository.addGoal(
                SavingsGoal(
                    title = title.trim(),
                    presetKey = null,
                    targetMad = targetMad,
                    savedMad = savedMad,
                    monthlyTargetMad = monthly,
                    targetMonths = months,
                    accentKey = accentKey,
                ),
            )
        }
    }

    fun contributeToGoal(goalId: Long, amountDisplay: Double) {
        val amountMad = _currency.value.toMad(amountDisplay)
        if (amountMad <= 0.0) return
        viewModelScope.launch {
            repository.contributeToGoal(goalId, amountMad)
        }
    }

    fun deleteGoal(goalId: Long) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
        }
    }

    fun toggleRule(ruleId: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleRule(ruleId, enabled)
        }
    }

    fun scanReceiptFromUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        val currentCurrency = _currency.value
        viewModelScope.launch {
            _receiptScanState.value = ReceiptScanState.Scanning(preview = null)
            var decoded: Bitmap? = null
            try {
                decoded = decodeReceiptBitmap(appContext, uri)
                if (decoded == null) {
                    _receiptScanState.value = ReceiptScanState.Error(
                        message = "Could not load the selected image. Please try another photo.",
                        preview = null,
                    )
                    return@launch
                }
                _receiptScanState.value = ReceiptScanState.Scanning(preview = decoded)
                val extracted = receiptScanner.scanReceipt(decoded, currentCurrency)
                _receiptScanState.value = ReceiptScanState.Success(
                    extraction = extracted,
                    preview = decoded,
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Receipt scan timed out", e)
                _receiptScanState.value = ReceiptScanState.Error(
                    message = "Receipt analysis timed out. Please try again with a clearer photo.",
                    preview = decoded,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Receipt scan failed", e)
                _receiptScanState.value = ReceiptScanState.Error(
                    message = e.localizedMessage ?: "Failed to analyze receipt.",
                    preview = decoded,
                )
            }
        }
    }

    fun clearReceiptScanState() {
        _receiptScanState.value = ReceiptScanState.Idle
    }

    suspend fun exportJson(): String = repository.exportJson()
    suspend fun exportCsv(): String = repository.exportCsv()

    fun importJson(rawJson: String, successMsg: String, errorMsg: String) {
        viewModelScope.launch {
            val result = repository.importJson(rawJson)
            if (result.isSuccess) {
                _selectedAccountId.value = null
                _snackbarMessage.value = successMsg
            } else {
                Log.e(TAG, "JSON import failed", result.exceptionOrNull())
                _snackbarMessage.value = errorMsg
            }
        }
    }

    fun resetToSampleData() {
        viewModelScope.launch {
            repository.resetToSampleData()
            _selectedAccountId.value = null
        }
    }

    private data class ControlsSnapshot(
        val language: AppLanguage,
        val currency: Currency,
        val mode: AppMode,
        val selectedAccountId: Long?,
        val period: ChartPeriod,
    )

    private data class DataSnapshot(
        val accounts: List<Account>,
        val transactions: List<FinanceTransaction>,
        val goals: List<SavingsGoal>,
        val rules: List<SavingRule>,
    )

    class Factory(
        private val repository: FinanceRepository,
        private val settingsStore: SettingsStore,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FloussiViewModel(repository, settingsStore) as T
        }
    }
}
