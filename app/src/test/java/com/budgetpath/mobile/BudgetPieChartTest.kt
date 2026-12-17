package com.budgetpath.mobile

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class BudgetPieChartTest {
    @Test
    fun aggregatesExpensesByCategoryAndExcludesIncome() {
        val transactions = listOf(
            transaction("Food", 12.5),
            transaction("Food", 7.5),
            transaction("Gas", 20.0),
            transaction("Other", 100.0, transactionType = "Income")
        )

        assertEquals(
            listOf(
                BudgetCategoryTotal("Food", 20.0),
                BudgetCategoryTotal("Gas", 20.0)
            ),
            aggregateExpensesByCategory(transactions)
        )
    }

    @Test
    fun monthlyBudgetPeriodUsesTheCurrentAnchorBasedPeriod() {
        val range = currentBudgetPeriodRange(
            anchorMillis = dateMillis(2026, Calendar.JANUARY, 31),
            budgetLength = "Monthly",
            nowMillis = dateMillis(2026, Calendar.MARCH, 15)
        )

        assertEquals(dateMillis(2026, Calendar.FEBRUARY, 28), range.startInclusiveMillis)
        assertEquals(dateMillis(2026, Calendar.MARCH, 31), range.endExclusiveMillis)
    }

    @Test
    fun includesTransactionsOnlyInsideTheCurrentPeriod() {
        val period = BudgetPeriodRange(
            startInclusiveMillis = dateMillis(2026, Calendar.JANUARY, 1),
            endExclusiveMillis = dateMillis(2026, Calendar.FEBRUARY, 1)
        )
        val transactions = listOf(
            transaction("Food", 10.0).copy(date = "Jan 31, 2026"),
            transaction("Gas", 20.0).copy(date = "Feb 1, 2026"),
            transaction("Shopping", 30.0).copy(date = "October 29, 2026 2:14 PM")
        )

        assertEquals(
            listOf(transactions.first()),
            transactionsInPeriod(transactions, period)
        )
    }

    private fun transaction(
        category: String,
        amount: Double,
        transactionType: String = "Expense"
    ) = Transaction(
        name = "Test",
        date = "Today",
        amount = amount,
        icon = Icons.Outlined.AttachMoney,
        iconColor = Color.Black,
        category = category,
        transactionType = transactionType
    )

    private fun dateMillis(year: Int, month: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, month, day)
        }.timeInMillis
    }
}
