package com.budgetpath.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

data class BudgetCategoryTotal(
    val category: String,
    val amount: Double
)

fun aggregateExpensesByCategory(
    transactions: Iterable<Transaction>
): List<BudgetCategoryTotal> {
    return transactions
        .asSequence()
        .filter { it.transactionType.equals("Expense", ignoreCase = true) }
        .groupBy { it.category.ifBlank { "Other" } }
        .map { (category, entries) ->
            BudgetCategoryTotal(category, entries.sumOf { it.amount })
        }
        .sortedByDescending { it.amount }
}

private val chartColors = listOf(
    Color(0xFF7E57C2),
    Color(0xFF66BB6A),
    Color(0xFFFFCA28),
    Color(0xFF29B6F6),
    Color(0xFFFF7043),
    Color(0xFFEC407A)
)

@Composable
fun BudgetPieChart(
    categoryTotals: List<BudgetCategoryTotal>,
    currencySymbol: String
) {
    val totalSpent = categoryTotals.sumOf { it.amount }
    val holeColor = MaterialTheme.colorScheme.surface

    if (totalSpent <= 0.0) {
        Text(
            text = "Add an expense to see your spending chart.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(240.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(240.dp)) {
                var startAngle = -90f
                categoryTotals.forEachIndexed { index, category ->
                    val sweepAngle = (category.amount / totalSpent * 360f).toFloat()
                    drawArc(
                        color = chartColors[index % chartColors.size],
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = true
                    )
                    startAngle += sweepAngle
                }
                drawCircle(
                    color = holeColor,
                    radius = size.minDimension * 0.27f
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Total Spent",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$currencySymbol${String.format(Locale.US, "%,.2f", totalSpent)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        categoryTotals.forEachIndexed { index, category ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Spacer(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(chartColors[index % chartColors.size])
                )
                Text(
                    text = category.category,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$currencySymbol${String.format(Locale.US, "%,.2f", category.amount)}",
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
