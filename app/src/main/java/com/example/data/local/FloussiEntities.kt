package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.Account
import com.example.data.model.AccountThemeKey
import com.example.data.model.EntryCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.SavingRule
import com.example.data.model.SavingsGoal
import com.example.data.model.TransactionType

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val presetKey: String? = null,
    val lastFour: String,
    val baseBalanceMad: Double,
    val themeKey: String,
    val isDefault: Boolean = false,
) {
    fun toDomain() = Account(
        id = id,
        name = name,
        presetKey = presetKey,
        lastFour = lastFour,
        baseBalanceMad = baseBalanceMad,
        themeKey = AccountThemeKey.fromName(themeKey),
        isDefault = isDefault,
    )

    companion object {
        fun fromDomain(account: Account) = AccountEntity(
            id = account.id,
            name = account.name,
            presetKey = account.presetKey,
            lastFour = account.lastFour,
            baseBalanceMad = account.baseBalanceMad,
            themeKey = account.themeKey.name,
            isDefault = account.isDefault,
        )
    }
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val title: String,
    val amountMad: Double,
    val type: String,
    val category: String,
    val dateMillis: Long,
    val isPaid: Boolean = true,
    val dueDay: Int? = null,
    val notes: String = "",
    val receiptScanned: Boolean = false,
) {
    fun toDomain() = FinanceTransaction(
        id = id,
        accountId = accountId,
        title = title,
        amountMad = amountMad,
        type = TransactionType.fromName(type),
        category = EntryCategory.fromName(category),
        dateMillis = dateMillis,
        isPaid = isPaid,
        dueDay = dueDay,
        notes = notes,
        receiptScanned = receiptScanned,
    )

    companion object {
        fun fromDomain(tx: FinanceTransaction) = TransactionEntity(
            id = tx.id,
            accountId = tx.accountId,
            title = tx.title,
            amountMad = tx.amountMad,
            type = tx.type.name,
            category = tx.category.name,
            dateMillis = tx.dateMillis,
            isPaid = tx.isPaid,
            dueDay = tx.dueDay,
            notes = tx.notes,
            receiptScanned = tx.receiptScanned,
        )
    }
}

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val presetKey: String? = null,
    val targetMad: Double,
    val savedMad: Double,
    val monthlyTargetMad: Double,
    val targetMonths: Int,
    val accentKey: String,
) {
    fun toDomain() = SavingsGoal(
        id = id,
        title = title,
        presetKey = presetKey,
        targetMad = targetMad,
        savedMad = savedMad,
        monthlyTargetMad = monthlyTargetMad,
        targetMonths = targetMonths,
        accentKey = AccountThemeKey.fromName(accentKey),
    )

    companion object {
        fun fromDomain(goal: SavingsGoal) = SavingsGoalEntity(
            id = goal.id,
            title = goal.title,
            presetKey = goal.presetKey,
            targetMad = goal.targetMad,
            savedMad = goal.savedMad,
            monthlyTargetMad = goal.monthlyTargetMad,
            targetMonths = goal.targetMonths,
            accentKey = goal.accentKey.name,
        )
    }
}

@Entity(tableName = "saving_rules")
data class SavingRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleKey: String,
    val title: String,
    val description: String,
    val percentageOrAmount: Double,
    val isEnabled: Boolean,
) {
    fun toDomain() = SavingRule(
        id = id,
        ruleKey = ruleKey,
        title = title,
        description = description,
        percentageOrAmount = percentageOrAmount,
        isEnabled = isEnabled,
    )

    companion object {
        fun fromDomain(rule: SavingRule) = SavingRuleEntity(
            id = rule.id,
            ruleKey = rule.ruleKey,
            title = rule.title,
            description = rule.description,
            percentageOrAmount = rule.percentageOrAmount,
            isEnabled = rule.isEnabled,
        )
    }
}
