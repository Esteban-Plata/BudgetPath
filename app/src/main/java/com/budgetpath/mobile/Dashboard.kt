package com.budgetpath.mobile

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetpath.mobile.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

// One transaction
data class Transaction(
    val name: String,
    val date: String,
    val amount: Double,
    val icon: ImageVector,
    val iconColor: Color = Color(0xFF475569),
    val tileColor: Color = Color(0xFFE8ECF1),
    val category: String = "Other",
    val transactionType: String = "Expense"
)

@Composable
fun Dashboard(
    transactions: SnapshotStateList<Transaction>,
    spent: Double,
    onSpentChange: (Double) -> Unit
) {
    val api = remember { AuthApi() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Load saved transactions
    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            api.getTransactions()
        }

        if (result.successful) {
            transactions.clear()

            for (saved in result.transactions) {
                val category = saved.category ?: "Other"

                transactions.add(
                    Transaction(
                        name = saved.description ?: "Transaction",
                        date = saved.date,
                        amount = saved.amount,
                        icon = getIcon(category),
                        category = category,
                        transactionType = saved.transactionType
                    )
                )
            }

            // Calculate total spending after income is subtracted
            val totalSpent = result.transactions.sumOf { transaction ->
                if (transaction.transactionType == "Income") {
                    -transaction.amount
                } else {
                    transaction.amount
                }
            }

            onSpentChange(totalSpent)
        } else {
            Toast.makeText(
                context,
                result.error ?: "Could not load transactions.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Use the saved budget, or the sample budget if one has not been set
    val total = if (AppSettings.budgetTotal > 0.0) {
        AppSettings.budgetTotal
    } else {
        sampleTotal
    }

    val remaining = total - spent

    var showBudgetBox by remember { mutableStateOf(false) }
    var showTransaction by remember { mutableStateOf(false) }

    // Show the new transaction form
    if (showTransaction) {
        NewTransactionDialog(
            onCancel = {
                showTransaction = false
            },
            onCreate = { newTransaction ->

                scope.launch {
                    // Save the transaction before adding it to the screen
                    val result = withContext(Dispatchers.IO) {
                        api.createTransaction(
                            amount = newTransaction.amount,
                            transactionType = newTransaction.transactionType,
                            category = newTransaction.category,
                            description = newTransaction.name
                        )
                    }

                    if (result.successful && result.transaction != null) {
                        val saved = result.transaction

                        val category = saved.category ?: "Other"

                        // Add the saved transaction to the list
                        transactions.add(
                            0,
                            Transaction(
                                name = saved.description ?: newTransaction.name,
                                date = saved.date,
                                amount = saved.amount,
                                icon = getIcon(category),
                                category = category,
                                transactionType = saved.transactionType
                            )
                        )

                        // Update the remaining budget
                        if (saved.transactionType == "Income") {
                            onSpentChange(spent - saved.amount)
                        } else {
                            onSpentChange(spent + saved.amount)
                        }

                        showTransaction = false
                    } else {
                        Toast.makeText(
                            context,
                            result.error ?: "Could not save transaction.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        )
    }

    // Show the edit budget form
    if (showBudgetBox) {
        EditBudget(
            currentBudget = total,
            onCancel = {
                showBudgetBox = false
            },
            onSave = { newTotal ->

                AppSettings.updateBudgetTotal(newTotal)

                // Save the new budget to PostgreSQL
                AppSettings.saveToServer()

                showBudgetBox = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBackground),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        // Budget card
        item {
            BudgetCard(
                remaining = remaining,
                total = total,
                daysLeft = AppSettings.daysLeft,
                periodEnd = AppSettings.periodEndText,
                onAddClick = {
                    showTransaction = true
                },
                onEditClick = {
                    showBudgetBox = true
                }
            )
        }

        // Divider
        item {
            HorizontalDivider(
                modifier = Modifier.padding(
                    horizontal = 8.dp,
                    vertical = 8.dp
                ),
                color = CardBorder
            )
        }

        // Recent transactions title
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Recent Transactions",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium
                )

                TextButton(onClick = { }) {
                    Text(
                        "See All",
                        color = LinkBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Transaction cards
        items(transactions) { transaction ->
            TransactionCard(
                transaction = transaction,
                onCardClick = {}
            )
        }
    }
}

@Composable
fun BudgetCard(
    remaining: Double,
    total: Double,
    daysLeft: Int,
    periodEnd: String,
    onAddClick: () -> Unit,
    onEditClick: () -> Unit
) {
    // Calculate the remaining percentage
    val percentLeft = if (total > 0.0) {
        (remaining / total).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val remainingText = String.format(Locale.US, "%.2f", remaining)
    val totalText = String.format(Locale.US, "%.2f", total)
    val symbol = AppSettings.currencySymbol

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .background(
                NavyCard,
                RoundedCornerShape(
                    topStart = 56.dp,
                    topEnd = 56.dp,
                    bottomStart = 72.dp,
                    bottomEnd = 72.dp
                )
            )
            .padding(
                horizontal = 24.dp,
                vertical = 32.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            "Take-Home Budget:",
            color = Color.White,
            fontSize = 24.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row {
            Text(
                text = "$symbol$remainingText /",
                color = Color.White,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.alignByBaseline()
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = "$symbol$totalText total",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.alignByBaseline()
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row {
            Text(
                "Period Ends:",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.alignByBaseline()
            )

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                periodEnd,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.alignByBaseline()
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Remaining:",
                color = Color.White,
                fontSize = 14.sp
            )

            Text(
                "$daysLeft Days Left",
                color = Color.White,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(ProgressTrack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(percentLeft)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(ProgressFill)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "0%",
                color = Color.White,
                fontSize = 14.sp
            )

            Text(
                "100%",
                color = Color.White,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            PillButton(
                text = "Add\nTransaction",
                icon = Icons.Outlined.CreditCard,
                onClick = onAddClick
            )

            PillButton(
                text = "Edit\nBudget",
                icon = Icons.Outlined.AttachMoney,
                onClick = onEditClick
            )
        }
    }
}

// Buttons inside the budget card
@Composable
fun PillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.height(56.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = PillBackground,
            contentColor = PillText
        )
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun TransactionCard(
    transaction: Transaction,
    onCardClick: () -> Unit
) {
    val amountText = String.format(
        Locale.US,
        "%.2f",
        transaction.amount
    )

    var iconColor = transaction.iconColor
    var tileColor = transaction.tileColor

    // Set the colors based on the transaction category
    when (transaction.category) {
        "Bills" -> {
            iconColor = BillsIcon
            tileColor = BillsSquare
        }

        "Shopping" -> {
            iconColor = ShoppingIcon
            tileColor = ShoppingColor
        }

        "Food" -> {
            iconColor = FoodIcon
            tileColor = FoodColor
        }

        "Gas" -> {
            iconColor = GasIcon
            tileColor = GasColor
        }
    }

    val amountLabel = if (transaction.transactionType == "Income") {
        "+${AppSettings.currencySymbol}$amountText"
    } else {
        "-${AppSettings.currencySymbol}$amountText"
    }

    Card(
        onClick = onCardClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardBackground
        ),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // Transaction icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tileColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    transaction.icon,
                    contentDescription = null,
                    tint = iconColor
                )
            }

            // Transaction name and date
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            ) {
                Text(
                    transaction.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                Text(
                    transaction.date,
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            }

            // Transaction amount
            Text(
                text = amountLabel,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DashboardPreview() {
    val transactions = remember {
        mutableStateListOf<Transaction>().apply {
            addAll(sampleTransactions)
        }
    }

    Dashboard(
        transactions = transactions,
        spent = sampleTotal - sampleRemaining,
        onSpentChange = {}
    )
}