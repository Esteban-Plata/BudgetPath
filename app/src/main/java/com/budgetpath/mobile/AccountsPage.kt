package com.budgetpath.mobile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetpath.mobile.ui.theme.CardBackground
import com.budgetpath.mobile.ui.theme.CardBorder
import com.budgetpath.mobile.ui.theme.NavyCard
import java.util.Locale

private enum class AccountSection {
    Home,
    Goals,
    GoalDetail,
    GoalHistory,
    Debts
}

private val accountColors = listOf(
    Color(0xFF6750A4),
    Color(0xFF1976D2),
    Color(0xFF00897B),
    Color(0xFF558B2F),
    Color(0xFFF9A825),
    Color(0xFFEF6C00),
    Color(0xFFD84315),
    Color(0xFFC2185B)
)

private val accountIcons = listOf(
    "Star" to Icons.Outlined.Star,
    "Home" to Icons.Outlined.Home,
    "Travel" to Icons.Outlined.Flight,
    "Education" to Icons.Outlined.School,
    "Car" to Icons.Outlined.DirectionsCar,
    "Shopping" to Icons.Outlined.ShoppingBag,
    "Debt" to Icons.Outlined.CreditCard,
    "Goal" to Icons.Outlined.Flag
)

private fun accountIcon(name: String?): ImageVector? {
    return accountIcons.firstOrNull { it.first == name }?.second
}

private fun moneyText(amount: Double): String {
    return "${AppSettings.currencySymbol}${String.format(Locale.US, "%,.2f", amount)}"
}

@Composable
fun AccountsPage(userKey: String) {
    val context = LocalContext.current
    var data by remember(userKey) { mutableStateOf(loadAccountsData(context, userKey)) }
    var section by remember { mutableStateOf(AccountSection.Home) }
    var selectedGoalId by remember { mutableStateOf<String?>(null) }
    var selectedHistorySubgoalId by remember { mutableStateOf<String?>(null) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showSubgoalDialog by remember { mutableStateOf(false) }
    var showDebtDialog by remember { mutableStateOf(false) }
    var showGoalActionDialog by remember { mutableStateOf(false) }
    var showDebtActionDialog by remember { mutableStateOf(false) }

    fun updateData(updated: AccountsData) {
        data = updated
        saveAccountsData(context, userKey, updated)
    }

    val selectedGoal = data.goals.firstOrNull { it.id == selectedGoalId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (section != AccountSection.Home) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        section = when (section) {
                            AccountSection.GoalDetail -> AccountSection.Goals
                            AccountSection.GoalHistory -> AccountSection.GoalDetail
                            else -> AccountSection.Home
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Text(
                    text = when (section) {
                        AccountSection.Goals -> "Goals"
                        AccountSection.GoalDetail -> selectedGoal?.name ?: "Goal"
                        AccountSection.GoalHistory ->
                            selectedGoal?.let { goal ->
                                if (selectedHistorySubgoalId == null) {
                                    "${goal.name} History"
                                } else {
                                    "${goal.subgoals.firstOrNull {
                                        it.id == selectedHistorySubgoalId
                                    }?.name ?: goal.name} History"
                                }
                            } ?: "Goal History"
                        AccountSection.Debts -> "Debts"
                        AccountSection.Home -> "Accounts"
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Text(
                text = "Accounts",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )
        }

        when (section) {
            AccountSection.Home -> AccountsLanding(
                onGoals = { section = AccountSection.Goals },
                onDebts = { section = AccountSection.Debts }
            )
            AccountSection.Goals -> GoalsList(
                goals = data.goals,
                onCreate = { showGoalDialog = true },
                onOpen = { goal ->
                    selectedGoalId = goal.id
                    section = AccountSection.GoalDetail
                },
                onMoneyAction = { showGoalActionDialog = true }
            )
            AccountSection.GoalDetail -> {
                if (selectedGoal != null) {
                    GoalDetails(
                        goal = selectedGoal,
                        onAddSubgoal = { showSubgoalDialog = true },
                        onMoneyAction = { showGoalActionDialog = true },
                        onHistory = {
                            selectedHistorySubgoalId = null
                            section = AccountSection.GoalHistory
                        },
                        onSubgoalHistory = { subgoalId ->
                            selectedHistorySubgoalId = subgoalId
                            section = AccountSection.GoalHistory
                        }
                    )
                } else {
                    EmptyAccountsMessage("This goal is no longer available.")
                }
            }
            AccountSection.GoalHistory -> {
                val history = selectedGoal?.let { goal ->
                    if (selectedHistorySubgoalId == null) {
                        goal.history
                    } else {
                        goal.subgoals.firstOrNull { it.id == selectedHistorySubgoalId }
                            ?.history.orEmpty()
                    }
                }.orEmpty()
                HistoryList(history)
            }
            AccountSection.Debts -> DebtsList(
                debts = data.debts,
                onCreate = { showDebtDialog = true },
                onMoneyAction = { showDebtActionDialog = true }
            )
        }
    }

    if (showGoalDialog) {
        AccountEntryDialog(
            title = "Create Goal",
            nameLabel = "Goal Name",
            amountLabel = "Allocate Goal Amount",
            confirmLabel = "Create Goal",
            onDismiss = { showGoalDialog = false },
            onSubmit = { name, amount, color, icon ->
                updateData(
                    data.copy(
                        goals = data.goals + SavingsGoal(
                            name = name,
                            targetAmount = amount,
                            color = color,
                            iconName = icon
                        )
                    )
                )
                showGoalDialog = false
            }
        )
    }

    if (showSubgoalDialog && selectedGoal != null) {
        AccountEntryDialog(
            title = "Create Subgoal",
            nameLabel = "Subgoal Name",
            amountLabel = "Subgoal Amount",
            confirmLabel = "Create Subgoal",
            initialColor = selectedGoal.color,
            showColorPicker = false,
            maxAmount = selectedGoal.targetAmount - selectedGoal.allocatedToSubgoals,
            onDismiss = { showSubgoalDialog = false },
            onSubmit = { name, amount, _, icon ->
                val subgoal = AccountSubgoal(
                    name = name,
                    allocatedAmount = amount,
                    iconName = icon
                )
                val updatedGoal = selectedGoal.copy(
                    subgoals = selectedGoal.subgoals + subgoal
                )
                if (canAllocateSubgoal(selectedGoal, amount)) {
                    updateData(
                        data.copy(goals = data.goals.map {
                            if (it.id == selectedGoal.id) updatedGoal else it
                        })
                    )
                    showSubgoalDialog = false
                }
            }
        )
    }

    if (showDebtDialog) {
        AccountEntryDialog(
            title = "Create Debt",
            nameLabel = "Debt Name",
            amountLabel = "Debt Amount",
            confirmLabel = "Create Debt",
            colorLabel = "Debt color",
            onDismiss = { showDebtDialog = false },
            onSubmit = { name, amount, color, icon ->
                updateData(
                    data.copy(
                        debts = data.debts + DebtAccount(
                            name = name,
                            originalAmount = amount,
                            color = color,
                            iconName = icon
                        )
                    )
                )
                showDebtDialog = false
            }
        )
    }

    if (showGoalActionDialog) {
        GoalMoneyActionDialog(
            goals = data.goals,
            onDismiss = { showGoalActionDialog = false },
            onSubmit = { goalId, subgoalId, isDeposit, amount ->
                val updatedGoals = data.goals.map { goal ->
                    if (goal.id == goalId) {
                        adjustGoalBalance(
                            goal = goal,
                            subgoalId = subgoalId,
                            isDeposit = isDeposit,
                            amount = amount,
                            date = accountActionTimestamp()
                        ) ?: goal
                    } else {
                        goal
                    }
                }
                val changed = updatedGoals != data.goals
                if (changed) {
                    updateData(data.copy(goals = updatedGoals))
                    showGoalActionDialog = false
                }
            }
        )
    }

    if (showDebtActionDialog) {
        DebtMoneyActionDialog(
            debts = data.debts,
            onDismiss = { showDebtActionDialog = false },
            onSubmit = { debtId, isNewDebt, amount ->
                val updatedDebts = data.debts.map { debt ->
                    if (debt.id == debtId) {
                        adjustDebtBalance(
                            debt = debt,
                            isNewDebt = isNewDebt,
                            amount = amount,
                            date = accountActionTimestamp()
                        ) ?: debt
                    } else {
                        debt
                    }
                }
                if (updatedDebts != data.debts) {
                    updateData(data.copy(debts = updatedDebts))
                    showDebtActionDialog = false
                }
            }
        )
    }
}

@Composable
private fun AccountsLanding(onGoals: () -> Unit, onDebts: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Manage your financial plans",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 16.sp
        )
        AccountNavigationCard(
            title = "Goals",
            description = "Create savings goals and track deposits.",
            icon = Icons.Outlined.Flag,
            onClick = onGoals
        )
        AccountNavigationCard(
            title = "Debts",
            description = "Track balances and record payments.",
            icon = Icons.Outlined.CreditCard,
            onClick = onDebts
        )
    }
}

@Composable
private fun AccountNavigationCard(
    title: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun GoalsList(
    goals: List<SavingsGoal>,
    onCreate: () -> Unit,
    onOpen: (SavingsGoal) -> Unit,
    onMoneyAction: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp,
            top = 8.dp,
            end = 16.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCreate, modifier = Modifier.weight(1f)) {
                    Text("Create Goal")
                }
                OutlinedButton(onClick = onMoneyAction, modifier = Modifier.weight(1f)) {
                    Text("Deposit / Withdraw")
                }
            }
        }
        if (goals.isEmpty()) {
            item {
                EmptyAccountsMessage("No goals yet. Create a goal to start saving.")
            }
        } else {
            items(goals, key = { it.id }) { goal ->
                GoalCard(goal = goal, onClick = { onOpen(goal) })
            }
        }
    }
}

@Composable
private fun GoalCard(goal: SavingsGoal, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccountIconBadge(goal.iconName, goal.color)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            ) {
                Text(goal.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${moneyText(goal.totalSaved)} saved of ${moneyText(goal.targetAmount)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.material3.LinearProgressIndicator(
                    progress = {
                        if (goal.targetAmount > 0) {
                            (goal.totalSaved / goal.targetAmount).toFloat().coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    color = Color(goal.color.toInt())
                )
            }
        }
    }
}

@Composable
private fun GoalDetails(
    goal: SavingsGoal,
    onAddSubgoal: () -> Unit,
    onMoneyAction: () -> Unit,
    onHistory: () -> Unit,
    onSubgoalHistory: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp,
            top = 4.dp,
            end = 16.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = NavyCard)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(goal.name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${moneyText(goal.totalSaved)} saved / ${moneyText(goal.targetAmount)}",
                        color = Color.White,
                        fontSize = 18.sp
                    )
                    Text(
                        "${moneyText(goal.targetAmount - goal.allocatedToSubgoals)} available " +
                            "for subgoal allocation",
                        color = Color.White
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAddSubgoal, modifier = Modifier.weight(1f)) {
                    Text("Add Subgoal")
                }
                OutlinedButton(onClick = onMoneyAction, modifier = Modifier.weight(1f)) {
                    Text("Deposit / Withdraw")
                }
            }
        }
        item {
            OutlinedButton(onClick = onHistory, modifier = Modifier.fillMaxWidth()) {
                Text("View Goal History")
            }
        }
        item {
            Text("Subgoals", fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
        if (goal.subgoals.isEmpty()) {
            item { EmptyAccountsMessage("No subgoals. You can allocate part of this goal to subgoals.") }
        } else {
            items(goal.subgoals, key = { it.id }) { subgoal ->
                Card(
                    onClick = { onSubgoalHistory(subgoal.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AccountIconBadge(subgoal.iconName, goal.color)
                        Column(modifier = Modifier.padding(start = 12.dp)) {
                            Text(subgoal.name, fontWeight = FontWeight.Bold)
                            Text(
                                "${moneyText(subgoal.savedAmount)} saved / " +
                                    "${moneyText(subgoal.allocatedAmount)} allocated",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Tap to view deposit and withdrawal history",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebtsList(
    debts: List<DebtAccount>,
    onCreate: () -> Unit,
    onMoneyAction: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp,
            top = 8.dp,
            end = 16.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCreate, modifier = Modifier.weight(1f)) {
                    Text("Create Debt")
                }
                OutlinedButton(onClick = onMoneyAction, modifier = Modifier.weight(1f)) {
                    Text("Add Debt / Pay")
                }
            }
        }
        if (debts.isEmpty()) {
            item { EmptyAccountsMessage("No debts yet. Add a debt to track its balance.") }
        } else {
            items(debts, key = { it.id }) { debt ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AccountIconBadge(debt.iconName, debt.color)
                        Column(modifier = Modifier.padding(start = 14.dp)) {
                            Text(debt.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${moneyText(debt.remainingAmount)} remaining of " +
                                    moneyText(debt.originalAmount),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${debt.history.size} recorded transactions",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryList(history: List<AccountLogEntry>) {
    if (history.isEmpty()) {
        EmptyAccountsMessage("No deposits or withdrawals have been recorded yet.")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp,
            top = 4.dp,
            end = 16.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(history.asReversed()) { entry ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.action, fontWeight = FontWeight.Bold)
                        if (entry.targetName.isNotBlank()) {
                            Text(entry.targetName, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(entry.date, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(moneyText(entry.amount), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun EmptyAccountsMessage(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AccountIconBadge(iconName: String?, color: Long) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Color(color.toInt())),
        contentAlignment = Alignment.Center
    ) {
        val icon = accountIcon(iconName)
        if (icon != null) {
            Icon(icon, contentDescription = iconName, tint = Color.White)
        }
    }
}

@Composable
private fun AccountEntryDialog(
    title: String,
    nameLabel: String,
    amountLabel: String,
    confirmLabel: String,
    initialColor: Long = accountColors.first().toArgb().toLong(),
    colorLabel: String = "Goal color",
    showColorPicker: Boolean = true,
    maxAmount: Double? = null,
    onDismiss: () -> Unit,
    onSubmit: (String, Double, Long, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(initialColor) }
    var selectedIcon by remember { mutableStateOf<String?>(null) }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(nameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(amountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (maxAmount != null) {
                    Text(
                        "Available to allocate: ${moneyText(maxAmount)}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AccountIconPicker(
                    selectedIcon = selectedIcon,
                    onSelect = { selectedIcon = it }
                )
                if (showColorPicker) {
                    Text(colorLabel, fontWeight = FontWeight.Medium)
                    ColorPicker(
                        selectedColor = selectedColor,
                        onColorSelected = { selectedColor = it }
                    )
                }
                validationMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amount = amountText.toDoubleOrNull()
                when {
                    name.isBlank() -> validationMessage = "Enter a name."
                    amount == null || !amount.isFinite() || amount <= 0.0 ->
                        validationMessage = "Enter an amount greater than zero."
                    maxAmount != null && amount > maxAmount + 0.000001 ->
                        validationMessage = "Subgoal allocations cannot exceed the goal amount."
                    else -> onSubmit(name.trim(), amount, selectedColor, selectedIcon)
                }
            }) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ColorPicker(selectedColor: Long, onColorSelected: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        accountColors.chunked(4).forEach { rowColors ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowColors.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(color)
                            .clickable { onColorSelected(color.toArgb().toLong()) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedColor == color.toArgb().toLong()) {
                            Text("✓", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountIconPicker(
    selectedIcon: String?,
    onSelect: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            val label = selectedIcon ?: "No icon (optional)"
            accountIcon(selectedIcon)?.let {
                Icon(it, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(label)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("No icon (optional)") },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            accountIcons.forEach { (name, icon) ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(name)
                        }
                    },
                    onClick = {
                        onSelect(name)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun GoalMoneyActionDialog(
    goals: List<SavingsGoal>,
    onDismiss: () -> Unit,
    onSubmit: (String, String?, Boolean, Double) -> Unit
) {
    var selectedGoalId by remember { mutableStateOf(goals.firstOrNull()?.id) }
    var selectedSubgoalId by remember { mutableStateOf<String?>(null) }
    var isDeposit by remember { mutableStateOf(true) }
    var amountText by remember { mutableStateOf("") }
    var validationMessage by remember { mutableStateOf<String?>(null) }
    val selectedGoal = goals.firstOrNull { it.id == selectedGoalId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Goal Deposit / Withdrawal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (goals.isEmpty()) {
                    Text("Create a goal before recording a deposit or withdrawal.")
                } else {
                    AccountDropdown(
                        label = "Goal",
                        options = goals.map { it.id to it.name },
                        selectedId = selectedGoalId,
                        onSelected = {
                            selectedGoalId = it
                            selectedSubgoalId = null
                        }
                    )
                    selectedGoal?.subgoals?.takeIf { it.isNotEmpty() }?.let { subgoals ->
                        AccountDropdown(
                            label = "Goal or subgoal",
                            options = listOf(selectedGoal.id to selectedGoal.name) +
                                subgoals.map { it.id to it.name },
                            selectedId = selectedSubgoalId ?: selectedGoal.id,
                            onSelected = {
                                selectedSubgoalId = it.takeUnless { id -> id == selectedGoal.id }
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isDeposit,
                            onClick = { isDeposit = true },
                            label = { Text("Deposit") }
                        )
                        FilterChip(
                            selected = !isDeposit,
                            onClick = { isDeposit = false },
                            label = { Text("Withdraw") }
                        )
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    validationMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = goals.isNotEmpty(),
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || !amount.isFinite() || amount <= 0.0) {
                        validationMessage = "Enter an amount greater than zero."
                    } else if (selectedGoal == null) {
                        validationMessage = "Select a goal."
                    } else {
                        val target = selectedGoalId!!
                        val subgoalId = selectedSubgoalId
                        val currentBalance = if (subgoalId == null) {
                            selectedGoal.savedAmount
                        } else {
                            selectedGoal.subgoals.firstOrNull { it.id == subgoalId }?.savedAmount ?: 0.0
                        }
                        if (!isDeposit && amount > currentBalance) {
                            validationMessage = "Withdrawal cannot exceed the saved balance."
                        } else if (
                            isDeposit &&
                            amount > availableGoalDeposit(selectedGoal, subgoalId) + 0.000001
                        ) {
                            validationMessage = "Deposit exceeds the remaining allocated amount."
                        } else {
                            onSubmit(target, subgoalId, isDeposit, amount)
                        }
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DebtMoneyActionDialog(
    debts: List<DebtAccount>,
    onDismiss: () -> Unit,
    onSubmit: (String, Boolean, Double) -> Unit
) {
    var selectedDebtId by remember { mutableStateOf(debts.firstOrNull()?.id) }
    var isNewDebt by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var validationMessage by remember { mutableStateOf<String?>(null) }
    val selectedDebt = debts.firstOrNull { it.id == selectedDebtId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Debt / Pay Debt") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (debts.isEmpty()) {
                    Text("Create a debt before adding a balance or recording a payment.")
                } else {
                    AccountDropdown(
                        label = "Debt",
                        options = debts.map { it.id to it.name },
                        selectedId = selectedDebtId,
                        onSelected = { selectedDebtId = it }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isNewDebt,
                            onClick = { isNewDebt = false },
                            label = { Text("Pay debt") }
                        )
                        FilterChip(
                            selected = isNewDebt,
                            onClick = { isNewDebt = true },
                            label = { Text("Add debt") }
                        )
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    validationMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = debts.isNotEmpty(),
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    when {
                        amount == null || !amount.isFinite() || amount <= 0.0 ->
                            validationMessage = "Enter an amount greater than zero."
                        selectedDebt == null -> validationMessage = "Select a debt."
                        !isNewDebt && amount > selectedDebt.remainingAmount ->
                            validationMessage = "Payment cannot exceed the remaining debt."
                        else -> onSubmit(selectedDebtId!!, isNewDebt, amount)
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AccountDropdown(
    label: String,
    options: List<Pair<String, String>>,
    selectedId: String?,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text("$label: ${options.firstOrNull { it.first == selectedId }?.second ?: "Select"}")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelected(id)
                        expanded = false
                    }
                )
            }
        }
    }
}
