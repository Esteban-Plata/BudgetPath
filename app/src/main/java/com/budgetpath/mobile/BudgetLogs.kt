package com.budgetpath.mobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class BudgetPeriodRange(
    val startInclusiveMillis: Long,
    val endExclusiveMillis: Long
)

fun currentBudgetPeriodRange(
    anchorMillis: Long,
    budgetLength: String,
    nowMillis: Long
): BudgetPeriodRange {
    val anchor = Calendar.getInstance().apply {
        timeInMillis = anchorMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val today = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    fun periodStart(index: Int): Calendar {
        return (anchor.clone() as Calendar).apply {
            when (budgetLength) {
                "Weekly" -> add(Calendar.DAY_OF_YEAR, index * 7)
                "Biweekly" -> add(Calendar.DAY_OF_YEAR, index * 14)
                else -> add(Calendar.MONTH, index)
            }
        }
    }

    var index = when (budgetLength) {
        "Weekly" -> ((today.timeInMillis - anchor.timeInMillis) / (7L * 24 * 60 * 60 * 1000)).toInt()
        "Biweekly" -> ((today.timeInMillis - anchor.timeInMillis) / (14L * 24 * 60 * 60 * 1000)).toInt()
        else -> {
            (today.get(Calendar.YEAR) - anchor.get(Calendar.YEAR)) * 12 +
                today.get(Calendar.MONTH) - anchor.get(Calendar.MONTH)
        }
    }.coerceAtLeast(0)

    while (index > 0 && today.before(periodStart(index))) {
        index -= 1
    }
    while (!today.before(periodStart(index + 1))) {
        index += 1
    }

    return BudgetPeriodRange(
        startInclusiveMillis = periodStart(index).timeInMillis,
        endExclusiveMillis = periodStart(index + 1).timeInMillis
    )
}

fun transactionsInPeriod(
    transactions: Iterable<Transaction>,
    period: BudgetPeriodRange
): List<Transaction> {
    return transactions.filter { transaction ->
        val date = transactionDateMillis(transaction.date)
        date != null &&
            date >= period.startInclusiveMillis &&
            date < period.endExclusiveMillis
    }
}

fun transactionDateMillis(value: String): Long? {
    val dateFormats = listOf(
        SimpleDateFormat("MMM dd, yyyy", Locale.US),
        SimpleDateFormat("MMMM d, yyyy h:mm a", Locale.US)
    ).onEach { it.isLenient = false }

    return dateFormats.firstNotNullOfOrNull { format ->
        val position = ParsePosition(0)
        format.parse(value, position)
            ?.takeIf { position.index == value.length }
            ?.time
    }
}

@Composable
fun TransactionLogPage(transactions: List<Transaction>) {
    var previousLogNumber by remember { mutableIntStateOf(0) }
    val currentPeriod = AppSettings.currentBudgetPeriodRange
    val currentPeriodTransactions = transactionsInPeriod(transactions, currentPeriod)
    val undatedTransactions = transactions.filter {
        transactionDateMillis(it.date) == null
    }
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }
    val periodEndDate = remember(currentPeriod.endExclusiveMillis) {
        Calendar.getInstance().apply {
            timeInMillis = currentPeriod.endExclusiveMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }.time
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = if (previousLogNumber == 0) {
                        "Current Budget Log"
                    } else {
                        "Previous Budget Log #$previousLogNumber"
                    },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (previousLogNumber == 0) {
                item {
                    Text(
                        text = "${dateFormatter.format(currentPeriod.startInclusiveMillis)} - " +
                            dateFormatter.format(periodEndDate),
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (AppSettings.budgetTotal > 0.0) {
                    item {
                        Text(
                            text = "Period budget: ${AppSettings.currencySymbol}" +
                                String.format(Locale.US, "%,.2f", AppSettings.budgetTotal),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                item {
                    BudgetPieChart(
                        categoryTotals = aggregateExpensesByCategory(currentPeriodTransactions),
                        currencySymbol = AppSettings.currencySymbol
                    )
                }

                if (currentPeriodTransactions.isEmpty()) {
                    item {
                        Text(
                            text = "No transactions are recorded for this budget period.",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    item {
                        Text(
                            text = "Transactions",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    items(currentPeriodTransactions) { transaction ->
                        TransactionCard(transaction = transaction, onCardClick = {})
                    }
                }

                if (undatedTransactions.isNotEmpty()) {
                    item {
                        Text(
                            text = "${undatedTransactions.size} transaction(s) have an " +
                                "unrecognized date and are excluded from this period's chart.",
                            color = androidx.compose.material3.MaterialTheme.colorScheme.error
                        )
                    }
                    items(undatedTransactions) { transaction ->
                        TransactionCard(transaction = transaction, onCardClick = {})
                    }
                }
            } else {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "This previous log is an empty snapshot. Previous-period " +
                                "transactions are not archived yet.",
                            textAlign = TextAlign.Center
                        )
                        TextButton(onClick = { previousLogNumber = 0 }) {
                            Text("Return to current log")
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { previousLogNumber += 1 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Open previous budget log"
            )
        }
    }
}
