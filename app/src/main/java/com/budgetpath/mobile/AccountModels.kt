package com.budgetpath.mobile

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AccountLogEntry(
    val action: String,
    val amount: Double,
    val targetName: String,
    val date: String
)

data class AccountSubgoal(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val allocatedAmount: Double,
    val iconName: String? = null,
    val savedAmount: Double = 0.0,
    val history: List<AccountLogEntry> = emptyList()
)

data class SavingsGoal(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val targetAmount: Double,
    val color: Long,
    val iconName: String? = null,
    val savedAmount: Double = 0.0,
    val subgoals: List<AccountSubgoal> = emptyList(),
    val history: List<AccountLogEntry> = emptyList()
) {
    val totalSaved: Double
        get() = savedAmount + subgoals.sumOf { it.savedAmount }

    val allocatedToSubgoals: Double
        get() = subgoals.sumOf { it.allocatedAmount }
}

data class DebtAccount(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val originalAmount: Double,
    val remainingAmount: Double = originalAmount,
    val color: Long,
    val iconName: String? = null,
    val history: List<AccountLogEntry> = emptyList()
)

data class AccountsData(
    val goals: List<SavingsGoal> = emptyList(),
    val debts: List<DebtAccount> = emptyList()
)

fun canAllocateSubgoal(goal: SavingsGoal, amount: Double): Boolean {
    return amount.isFinite() &&
        amount > 0.0 &&
        goal.allocatedToSubgoals + amount <= goal.targetAmount + 0.000001
}

fun availableGoalDeposit(goal: SavingsGoal, subgoalId: String?): Double {
    if (subgoalId == null) {
        return (goal.targetAmount - goal.allocatedToSubgoals - goal.savedAmount).coerceAtLeast(0.0)
    }
    val subgoal = goal.subgoals.firstOrNull { it.id == subgoalId } ?: return 0.0
    return (subgoal.allocatedAmount - subgoal.savedAmount).coerceAtLeast(0.0)
}

fun adjustGoalBalance(
    goal: SavingsGoal,
    subgoalId: String?,
    isDeposit: Boolean,
    amount: Double,
    date: String
): SavingsGoal? {
    if (!amount.isFinite() || amount <= 0.0) return null
    if (isDeposit && amount > availableGoalDeposit(goal, subgoalId) + 0.000001) return null

    val updatedHistory: (List<AccountLogEntry>, String) -> List<AccountLogEntry> =
        { history, targetName ->
            history + AccountLogEntry(
                action = if (isDeposit) "Deposit" else "Withdrawal",
                amount = amount,
                targetName = targetName,
                date = date
            )
        }

    if (subgoalId == null) {
        if (!isDeposit && amount > goal.savedAmount) return null
        return goal.copy(
            savedAmount = goal.savedAmount + if (isDeposit) amount else -amount,
            history = updatedHistory(goal.history, goal.name)
        )
    }

    val subgoal = goal.subgoals.firstOrNull { it.id == subgoalId } ?: return null
    if (!isDeposit && amount > subgoal.savedAmount) return null
    return goal.copy(
        subgoals = goal.subgoals.map {
            if (it.id == subgoalId) {
                it.copy(
                    savedAmount = it.savedAmount + if (isDeposit) amount else -amount,
                    history = updatedHistory(it.history, it.name)
                )
            } else {
                it
            }
        },
        history = updatedHistory(goal.history, subgoal.name)
    )
}

fun adjustDebtBalance(
    debt: DebtAccount,
    isNewDebt: Boolean,
    amount: Double,
    date: String
): DebtAccount? {
    if (!amount.isFinite() || amount <= 0.0 || (!isNewDebt && amount > debt.remainingAmount)) {
        return null
    }
    return debt.copy(
        remainingAmount = debt.remainingAmount + if (isNewDebt) amount else -amount,
        history = debt.history + AccountLogEntry(
            action = if (isNewDebt) "Added debt" else "Payment",
            amount = amount,
            targetName = debt.name,
            date = date
        )
    )
}

fun loadAccountsData(context: Context, userKey: String): AccountsData {
    val raw = context.getSharedPreferences("BudgetPathAccounts", Context.MODE_PRIVATE)
        .getString(storageKey(userKey), null) ?: return AccountsData()
    val root = JSONObject(raw)
    return AccountsData(
        goals = root.optJSONArray("goals").toObjectList { it.toSavingsGoal() },
        debts = root.optJSONArray("debts").toObjectList { it.toDebtAccount() }
    )
}

fun saveAccountsData(context: Context, userKey: String, data: AccountsData) {
    val root = JSONObject()
        .put("goals", JSONArray().apply { data.goals.forEach { put(it.toJson()) } })
        .put("debts", JSONArray().apply { data.debts.forEach { put(it.toJson()) } })
    context.getSharedPreferences("BudgetPathAccounts", Context.MODE_PRIVATE)
        .edit()
        .putString(storageKey(userKey), root.toString())
        .apply()
}

private fun storageKey(userKey: String): String {
    return "account_data_${userKey.ifBlank { "default" }}"
}

private fun <T> JSONArray?.toObjectList(transform: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { index ->
        optJSONObject(index)?.let(transform)
    }
}

private fun JSONObject.toSavingsGoal(): SavingsGoal {
    return SavingsGoal(
        id = optString("id"),
        name = optString("name"),
        targetAmount = optDouble("targetAmount"),
        color = optLong("color"),
        iconName = optNullableString("iconName"),
        savedAmount = optDouble("savedAmount"),
        subgoals = optJSONArray("subgoals").toObjectList { it.toSubgoal() },
        history = optJSONArray("history").toHistory()
    )
}

private fun JSONObject.toSubgoal(): AccountSubgoal {
    return AccountSubgoal(
        id = optString("id"),
        name = optString("name"),
        allocatedAmount = optDouble("allocatedAmount"),
        iconName = optNullableString("iconName"),
        savedAmount = optDouble("savedAmount"),
        history = optJSONArray("history").toHistory()
    )
}

private fun JSONObject.toDebtAccount(): DebtAccount {
    return DebtAccount(
        id = optString("id"),
        name = optString("name"),
        originalAmount = optDouble("originalAmount"),
        remainingAmount = optDouble("remainingAmount"),
        color = optLong("color"),
        iconName = optNullableString("iconName"),
        history = optJSONArray("history").toHistory()
    )
}

private fun JSONArray?.toHistory(): List<AccountLogEntry> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { index ->
        optJSONObject(index)?.let {
            AccountLogEntry(
                action = it.optString("action"),
                amount = it.optDouble("amount"),
                targetName = it.optString("targetName"),
                date = it.optString("date")
            )
        }
    }
}

private fun SavingsGoal.toJson(): JSONObject {
    return JSONObject()
        .put("id", id)
        .put("name", name)
        .put("targetAmount", targetAmount)
        .put("color", color)
        .put("iconName", iconName)
        .put("savedAmount", savedAmount)
        .put("subgoals", JSONArray().apply { subgoals.forEach { put(it.toJson()) } })
        .put("history", history.toJson())
}

private fun AccountSubgoal.toJson(): JSONObject {
    return JSONObject()
        .put("id", id)
        .put("name", name)
        .put("allocatedAmount", allocatedAmount)
        .put("iconName", iconName)
        .put("savedAmount", savedAmount)
        .put("history", history.toJson())
}

private fun DebtAccount.toJson(): JSONObject {
    return JSONObject()
        .put("id", id)
        .put("name", name)
        .put("originalAmount", originalAmount)
        .put("remainingAmount", remainingAmount)
        .put("color", color)
        .put("iconName", iconName)
        .put("history", history.toJson())
}

private fun List<AccountLogEntry>.toJson(): JSONArray {
    return JSONArray().apply {
        forEach { entry ->
            put(
                JSONObject()
                    .put("action", entry.action)
                    .put("amount", entry.amount)
                    .put("targetName", entry.targetName)
                    .put("date", entry.date)
            )
        }
    }
}

private fun JSONObject.optNullableString(key: String): String? {
    return optString(key).takeUnless { it.isBlank() || it == "null" }
}

fun accountActionTimestamp(): String {
    return SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US).format(Date())
}
