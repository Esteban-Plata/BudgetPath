package com.budgetpath.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountModelsTest {
    @Test
    fun subgoalAllocationsCannotExceedGoalTarget() {
        val goal = SavingsGoal(
            name = "Trip",
            targetAmount = 1000.0,
            color = 0xFF6750A4
        ).copy(
            subgoals = listOf(
                AccountSubgoal(name = "Flights", allocatedAmount = 700.0)
            )
        )

        assertTrue(canAllocateSubgoal(goal, 300.0))
        assertFalse(canAllocateSubgoal(goal, 300.01))
        assertFalse(canAllocateSubgoal(goal, Double.NaN))
        assertEquals(300.0, availableGoalDeposit(goal, null), 0.0)
    }

    @Test
    fun goalDepositsAndWithdrawalsRespectAllocationAndCreateHistory() {
        val goal = SavingsGoal(
            name = "Trip",
            targetAmount = 1000.0,
            color = 0xFF6750A4
        ).copy(
            subgoals = listOf(
                AccountSubgoal(name = "Flights", allocatedAmount = 400.0)
            )
        )

        val deposited = adjustGoalBalance(goal, null, true, 600.0, "Today")
        assertEquals(600.0, deposited?.savedAmount ?: 0.0, 0.0)
        assertEquals(1, deposited?.history?.size)
        assertNull(adjustGoalBalance(goal, null, true, 600.01, "Today"))
        assertNull(adjustGoalBalance(goal, null, true, Double.NaN, "Today"))
        assertNull(adjustGoalBalance(goal, null, false, 1.0, "Today"))
    }

    @Test
    fun debtPaymentsReduceOutstandingBalanceAndCannotOverpay() {
        val debt = DebtAccount(
            name = "Card",
            originalAmount = 250.0,
            color = 0xFF1976D2
        )

        val paid = adjustDebtBalance(debt, isNewDebt = false, amount = 100.0, date = "Today")
        assertEquals(150.0, paid?.remainingAmount ?: 0.0, 0.0)
        assertEquals("Payment", paid?.history?.single()?.action)
        assertNull(adjustDebtBalance(debt, isNewDebt = false, amount = 251.0, date = "Today"))
        assertEquals(
            300.0,
            adjustDebtBalance(debt, isNewDebt = true, amount = 50.0, date = "Today")
                ?.remainingAmount ?: 0.0,
            0.0
        )
    }
}
