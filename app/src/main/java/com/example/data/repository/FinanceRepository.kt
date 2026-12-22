package com.example.data.repository

import com.example.data.local.AccountEntity
import com.example.data.local.FloussiDao
import com.example.data.local.SavingRuleEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.model.Account
import com.example.data.model.AccountThemeKey
import com.example.data.model.EntryCategory
import com.example.data.model.FinanceBackupPayload
import com.example.data.model.FinanceTransaction
import com.example.data.model.SavingRule
import com.example.data.model.SavingsGoal
import com.example.data.model.TransactionType
import com.example.util.formatIsoDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * Clean repository contract so a remote backend (e.g., Supabase sync layer)
 * can be plugged in later without changing ViewModels or Compose UI.
 */
interface FinanceRepository {
    val accounts: Flow<List<Account>>
    val transactions: Flow<List<FinanceTransaction>>
    val goals: Flow<List<SavingsGoal>>
    val rules: Flow<List<SavingRule>>

    suspend fun ensureSeeded()
    suspend fun resetToSampleData()
    suspend fun addAccount(account: Account): Long
    suspend fun upsertTransaction(tx: FinanceTransaction): Long
    suspend fun deleteTransaction(id: Long)
    suspend fun toggleTransactionPaid(id: Long, isPaid: Boolean)
    suspend fun addGoal(goal: SavingsGoal): Long
    suspend fun contributeToGoal(id: Long, amountMad: Double)
    suspend fun deleteGoal(id: Long)
    suspend fun toggleRule(id: Long, enabled: Boolean)
    suspend fun exportJson(): String
    suspend fun exportCsv(): String
    suspend fun importJson(rawJson: String): Result<Int>
}

class LocalFinanceRepository(
    private val dao: FloussiDao,
) : FinanceRepository {

    override val accounts: Flow<List<Account>> =
        dao.observeAccounts().map { list -> list.map { it.toDomain() } }

    override val transactions: Flow<List<FinanceTransaction>> =
        dao.observeTransactions().map { list -> list.map { it.toDomain() } }

    override val goals: Flow<List<SavingsGoal>> =
        dao.observeGoals().map { list -> list.map { it.toDomain() } }

    override val rules: Flow<List<SavingRule>> =
        dao.observeRules().map { list -> list.map { it.toDomain() } }

    override suspend fun ensureSeeded() {
        if (dao.countAccounts() == 0) {
            seedSampleData()
        }
    }

    override suspend fun resetToSampleData() {
        dao.clearTransactions()
        dao.clearGoals()
        dao.clearRules()
        dao.clearAccounts()
        seedSampleData()
    }

    private suspend fun seedSampleData() {
        val accountEntities = listOf(
            AccountEntity(
                name = "Main Bank",
                presetKey = "bank",
                lastFour = "5419",
                baseBalanceMad = 14200.0,
                themeKey = AccountThemeKey.BANK.name,
                isDefault = true,
            ),
            AccountEntity(
                name = "Cash / Wallet",
                presetKey = "cash",
                lastFour = "0021",
                baseBalanceMad = 2850.0,
                themeKey = AccountThemeKey.CASH.name,
            ),
            AccountEntity(
                name = "Savings Vault",
                presetKey = "vault",
                lastFour = "8840",
                baseBalanceMad = 32500.0,
                themeKey = AccountThemeKey.VAULT.name,
            ),
            AccountEntity(
                name = "Business / Side",
                presetKey = "business",
                lastFour = "3912",
                baseBalanceMad = 9100.0,
                themeKey = AccountThemeKey.BUSINESS.name,
            ),
        )
        val ids = dao.insertAccounts(accountEntities)
        val bankId = ids.getOrElse(0) { 1L }
        val cashId = ids.getOrElse(1) { 2L }
        val vaultId = ids.getOrElse(2) { 3L }
        val businessId = ids.getOrElse(3) { 4L }

        val txs = mutableListOf<TransactionEntity>()

        fun daysAgo(days: Int): Long = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -days)
        }.timeInMillis

        fun monthOffset(monthsBack: Int, dayOfMonth: Int): Long = Calendar.getInstance().apply {
            add(Calendar.MONTH, -monthsBack)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceAtMost(maxDay))
        }.timeInMillis

        // Current month active entries (visible in 1 Month, 6 Months, and 1 Year views)
        txs += listOf(
            TransactionEntity(
                accountId = bankId,
                title = "Monthly Salary",
                amountMad = 14500.0,
                type = TransactionType.INCOME.name,
                category = EntryCategory.SALARY.name,
                dateMillis = daysAgo(24),
                isPaid = true,
            ),
            TransactionEntity(
                accountId = businessId,
                title = "UI Design Sprint",
                amountMad = 4200.0,
                type = TransactionType.INCOME.name,
                category = EntryCategory.FREELANCE.name,
                dateMillis = daysAgo(11),
                isPaid = true,
            ),
            TransactionEntity(
                accountId = bankId,
                title = "Apartment Rent",
                amountMad = 4500.0,
                type = TransactionType.FIXED_BILL.name,
                category = EntryCategory.RENT.name,
                dateMillis = daysAgo(21),
                isPaid = true,
                dueDay = 1,
            ),
            TransactionEntity(
                accountId = bankId,
                title = "Water Utility",
                amountMad = 180.0,
                type = TransactionType.FIXED_BILL.name,
                category = EntryCategory.WATER.name,
                dateMillis = daysAgo(15),
                isPaid = true,
                dueDay = 10,
            ),
            TransactionEntity(
                accountId = bankId,
                title = "Electricity Bill",
                amountMad = 420.0,
                type = TransactionType.FIXED_BILL.name,
                category = EntryCategory.ELECTRICITY.name,
                dateMillis = daysAgo(6),
                isPaid = false,
                dueDay = 25,
            ),
            TransactionEntity(
                accountId = bankId,
                title = "Fiber Internet",
                amountMad = 299.0,
                type = TransactionType.FIXED_BILL.name,
                category = EntryCategory.INTERNET.name,
                dateMillis = daysAgo(18),
                isPaid = true,
                dueDay = 5,
            ),
            TransactionEntity(
                accountId = bankId,
                title = "Cloud & Streaming Plans",
                amountMad = 340.0,
                type = TransactionType.FIXED_BILL.name,
                category = EntryCategory.SUBSCRIPTIONS.name,
                dateMillis = daysAgo(4),
                isPaid = false,
                dueDay = 27,
            ),
            TransactionEntity(
                accountId = cashId,
                title = "Marjane Groceries",
                amountMad = 960.0,
                type = TransactionType.VARIABLE_SPENDING.name,
                category = EntryCategory.GROCERIES.name,
                dateMillis = daysAgo(14),
                isPaid = true,
            ),
            TransactionEntity(
                accountId = cashId,
                title = "Cafe & Lunch",
                amountMad = 480.0,
                type = TransactionType.VARIABLE_SPENDING.name,
                category = EntryCategory.DINING.name,
                dateMillis = daysAgo(8),
                isPaid = true,
            ),
            TransactionEntity(
                accountId = bankId,
                title = "Fuel & Tram Pass",
                amountMad = 620.0,
                type = TransactionType.VARIABLE_SPENDING.name,
                category = EntryCategory.TRANSPORT.name,
                dateMillis = daysAgo(5),
                isPaid = true,
            ),
            TransactionEntity(
                accountId = cashId,
                title = "Weekly Market Produce",
                amountMad = 510.0,
                type = TransactionType.VARIABLE_SPENDING.name,
                category = EntryCategory.GROCERIES.name,
                dateMillis = daysAgo(2),
                isPaid = true,
            ),
            TransactionEntity(
                accountId = vaultId,
                title = "Monthly Vault Yield",
                amountMad = 350.0,
                type = TransactionType.INCOME.name,
                category = EntryCategory.INVESTMENT.name,
                dateMillis = daysAgo(3),
                isPaid = true,
            ),
        )

        // Historical months (monthsBack 1..11) for crisp 6-month and 1-year trend curves
        val monthlyProfiles = listOf(
            // salary, freelance, fixed, variable
            listOf(14500.0, 3100.0, 5600.0, 3200.0),
            listOf(14500.0, 2600.0, 5580.0, 3850.0),
            listOf(14500.0, 5400.0, 5740.0, 3400.0),
            listOf(14000.0, 2900.0, 5490.0, 2980.0),
            listOf(14000.0, 3800.0, 5600.0, 4150.0),
            listOf(14000.0, 1900.0, 5520.0, 3600.0),
            listOf(13500.0, 3400.0, 5400.0, 3100.0),
            listOf(13500.0, 2200.0, 5400.0, 3450.0),
            listOf(13500.0, 4100.0, 5350.0, 2900.0),
            listOf(13500.0, 2700.0, 5300.0, 3300.0),
            listOf(13000.0, 3000.0, 5200.0, 2850.0),
        )
        monthlyProfiles.forEachIndexed { idx, p ->
            val m = idx + 1
            txs += TransactionEntity(
                accountId = bankId,
                title = "Monthly Salary",
                amountMad = p[0],
                type = TransactionType.INCOME.name,
                category = EntryCategory.SALARY.name,
                dateMillis = monthOffset(m, 2),
                isPaid = true,
            )
            txs += TransactionEntity(
                accountId = businessId,
                title = "Side Projects",
                amountMad = p[1],
                type = TransactionType.INCOME.name,
                category = EntryCategory.FREELANCE.name,
                dateMillis = monthOffset(m, 14),
                isPaid = true,
            )
            txs += TransactionEntity(
                accountId = bankId,
                title = "Monthly Fixed Bills",
                amountMad = p[2],
                type = TransactionType.FIXED_BILL.name,
                category = EntryCategory.RENT.name,
                dateMillis = monthOffset(m, 5),
                isPaid = true,
                dueDay = 1,
            )
            txs += TransactionEntity(
                accountId = cashId,
                title = "Everyday Spending",
                amountMad = p[3],
                type = TransactionType.VARIABLE_SPENDING.name,
                category = EntryCategory.GROCERIES.name,
                dateMillis = monthOffset(m, 19),
                isPaid = true,
            )
        }

        dao.insertTransactions(txs)

        dao.insertGoals(
            listOf(
                SavingsGoalEntity(
                    title = "Emergency Fund",
                    presetKey = "emergency",
                    targetMad = 60000.0,
                    savedMad = 32500.0,
                    monthlyTargetMad = 2500.0,
                    targetMonths = 11,
                    accentKey = AccountThemeKey.VAULT.name,
                ),
                SavingsGoalEntity(
                    title = "Summer Travel",
                    presetKey = "travel",
                    targetMad = 18000.0,
                    savedMad = 10400.0,
                    monthlyTargetMad = 1200.0,
                    targetMonths = 7,
                    accentKey = AccountThemeKey.CASH.name,
                ),
                SavingsGoalEntity(
                    title = "Laptop Upgrade",
                    presetKey = "tech",
                    targetMad = 15000.0,
                    savedMad = 6200.0,
                    monthlyTargetMad = 1100.0,
                    targetMonths = 8,
                    accentKey = AccountThemeKey.BUSINESS.name,
                ),
            ),
        )

        dao.insertRules(
            listOf(
                SavingRuleEntity(
                    ruleKey = "pct_20",
                    title = "Save 20% of Income",
                    description = "Automatic fifth of every cash inflow",
                    percentageOrAmount = 20.0,
                    isEnabled = true,
                ),
                SavingRuleEntity(
                    ruleKey = "round_up",
                    title = "Round-up Spending",
                    description = "Round purchases up to nearest 10",
                    percentageOrAmount = 10.0,
                    isEnabled = false,
                ),
                SavingRuleEntity(
                    ruleKey = "pay_first",
                    title = "Pay Yourself First",
                    description = "Reserve fixed amount on day 1",
                    percentageOrAmount = 1500.0,
                    isEnabled = true,
                ),
            ),
        )
    }

    override suspend fun addAccount(account: Account): Long =
        dao.insertAccount(AccountEntity.fromDomain(account))

    override suspend fun upsertTransaction(tx: FinanceTransaction): Long {
        return if (tx.id == 0L) {
            dao.insertTransaction(TransactionEntity.fromDomain(tx))
        } else {
            dao.updateTransaction(TransactionEntity.fromDomain(tx))
            tx.id
        }
    }

    override suspend fun deleteTransaction(id: Long) = dao.deleteTransactionById(id)

    override suspend fun toggleTransactionPaid(id: Long, isPaid: Boolean) =
        dao.updateTransactionPaidStatus(id, isPaid)

    override suspend fun addGoal(goal: SavingsGoal): Long =
        dao.insertGoal(SavingsGoalEntity.fromDomain(goal))

    override suspend fun contributeToGoal(id: Long, amountMad: Double) =
        dao.contributeToGoal(id, amountMad)

    override suspend fun deleteGoal(id: Long) = dao.deleteGoalById(id)

    override suspend fun toggleRule(id: Long, enabled: Boolean) =
        dao.updateRuleEnabled(id, enabled)

    override suspend fun exportJson(): String {
        val accs = accounts.first()
        val txs = transactions.first()
        val gs = goals.first()
        val rs = rules.first()

        val root = JSONObject().apply {
            put("app", "Floussi")
            put("version", 1)
            put("exportedAtMillis", System.currentTimeMillis())
            put("baseCurrency", "MAD")
            put("accounts", JSONArray().apply {
                accs.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("name", a.name)
                        put("presetKey", a.presetKey ?: JSONObject.NULL)
                        put("lastFour", a.lastFour)
                        put("baseBalanceMad", a.baseBalanceMad)
                        put("themeKey", a.themeKey.name)
                        put("isDefault", a.isDefault)
                    })
                }
            })
            put("transactions", JSONArray().apply {
                txs.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("accountId", t.accountId)
                        put("title", t.title)
                        put("amountMad", t.amountMad)
                        put("type", t.type.name)
                        put("category", t.category.name)
                        put("dateMillis", t.dateMillis)
                        put("isPaid", t.isPaid)
                        put("dueDay", t.dueDay ?: JSONObject.NULL)
                        put("notes", t.notes)
                        put("receiptScanned", t.receiptScanned)
                    })
                }
            })
            put("goals", JSONArray().apply {
                gs.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("title", g.title)
                        put("presetKey", g.presetKey ?: JSONObject.NULL)
                        put("targetMad", g.targetMad)
                        put("savedMad", g.savedMad)
                        put("monthlyTargetMad", g.monthlyTargetMad)
                        put("targetMonths", g.targetMonths)
                        put("accentKey", g.accentKey.name)
                    })
                }
            })
            put("rules", JSONArray().apply {
                rs.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("ruleKey", r.ruleKey)
                        put("title", r.title)
                        put("description", r.description)
                        put("percentageOrAmount", r.percentageOrAmount)
                        put("isEnabled", r.isEnabled)
                    })
                }
            })
        }
        return root.toString(2)
    }

    override suspend fun exportCsv(): String {
        val accMap = accounts.first().associateBy { it.id }
        val txs = transactions.first()
        val sb = StringBuilder()
        sb.appendLine("id,date,title,type,category,amount_mad,account,is_paid,due_day,receipt_scanned,notes")
        txs.forEach { t ->
            fun esc(s: String) = "\"${s.replace("\"", "\"\"")}\""
            sb.appendLine(
                listOf(
                    t.id.toString(),
                    formatIsoDate(t.dateMillis),
                    esc(t.title),
                    t.type.name,
                    t.category.name,
                    String.format(java.util.Locale.US, "%.2f", t.amountMad),
                    esc(accMap[t.accountId]?.name ?: ""),
                    t.isPaid.toString(),
                    t.dueDay?.toString() ?: "",
                    t.receiptScanned.toString(),
                    esc(t.notes),
                ).joinToString(","),
            )
        }
        return sb.toString()
    }

    override suspend fun importJson(rawJson: String): Result<Int> = runCatching {
        val root = JSONObject(rawJson)
        val accArr = root.optJSONArray("accounts") ?: JSONArray()
        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        val goalArr = root.optJSONArray("goals") ?: JSONArray()
        val ruleArr = root.optJSONArray("rules") ?: JSONArray()

        val importedAccounts = (0 until accArr.length()).map { i ->
            val o = accArr.getJSONObject(i)
            AccountEntity(
                id = o.optLong("id", 0L),
                name = o.getString("name"),
                presetKey = if (o.isNull("presetKey")) null else o.optString("presetKey"),
                lastFour = o.optString("lastFour", "0000"),
                baseBalanceMad = o.optDouble("baseBalanceMad", 0.0),
                themeKey = o.optString("themeKey", AccountThemeKey.BANK.name),
                isDefault = o.optBoolean("isDefault", false),
            )
        }
        val importedTxs = (0 until txArr.length()).map { i ->
            val o = txArr.getJSONObject(i)
            TransactionEntity(
                id = o.optLong("id", 0L),
                accountId = o.optLong("accountId", 1L),
                title = o.getString("title"),
                amountMad = o.optDouble("amountMad", 0.0),
                type = o.optString("type", TransactionType.VARIABLE_SPENDING.name),
                category = o.optString("category", EntryCategory.OTHER_EXPENSE.name),
                dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
                isPaid = o.optBoolean("isPaid", true),
                dueDay = if (o.isNull("dueDay")) null else o.optInt("dueDay"),
                notes = o.optString("notes", ""),
                receiptScanned = o.optBoolean("receiptScanned", false),
            )
        }
        val importedGoals = (0 until goalArr.length()).map { i ->
            val o = goalArr.getJSONObject(i)
            SavingsGoalEntity(
                id = o.optLong("id", 0L),
                title = o.getString("title"),
                presetKey = if (o.isNull("presetKey")) null else o.optString("presetKey"),
                targetMad = o.optDouble("targetMad", 1000.0),
                savedMad = o.optDouble("savedMad", 0.0),
                monthlyTargetMad = o.optDouble("monthlyTargetMad", 500.0),
                targetMonths = o.optInt("targetMonths", 6),
                accentKey = o.optString("accentKey", AccountThemeKey.VAULT.name),
            )
        }
        val importedRules = (0 until ruleArr.length()).map { i ->
            val o = ruleArr.getJSONObject(i)
            SavingRuleEntity(
                id = o.optLong("id", 0L),
                ruleKey = o.optString("ruleKey", "custom"),
                title = o.getString("title"),
                description = o.optString("description", ""),
                percentageOrAmount = o.optDouble("percentageOrAmount", 0.0),
                isEnabled = o.optBoolean("isEnabled", false),
            )
        }

        if (importedAccounts.isEmpty() && importedTxs.isEmpty()) {
            throw IllegalArgumentException("Empty backup payload")
        }

        if (importedAccounts.isNotEmpty()) {
            dao.clearAccounts()
            dao.insertAccounts(importedAccounts)
        }
        if (importedTxs.isNotEmpty()) {
            dao.clearTransactions()
            dao.insertTransactions(importedTxs)
        }
        if (importedGoals.isNotEmpty()) {
            dao.clearGoals()
            dao.insertGoals(importedGoals)
        }
        if (importedRules.isNotEmpty()) {
            dao.clearRules()
            dao.insertRules(importedRules)
        }
        importedTxs.size
    }

    @Suppress("unused")
    suspend fun snapshotPayload(): FinanceBackupPayload = FinanceBackupPayload(
        exportedAtMillis = System.currentTimeMillis(),
        accounts = accounts.first(),
        transactions = transactions.first(),
        goals = goals.first(),
        rules = rules.first(),
    )
}
