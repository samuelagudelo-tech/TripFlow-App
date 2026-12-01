package com.tripflow.android.ui.expenses

import com.tripflow.android.data.local.entity.TripEntity
import com.tripflow.android.data.model.Expense
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseBudgetOverdraftTest {

    private fun trip(id: Long = 1L, budgetLimit: Double = 800.0) = TripEntity(
        id = id,
        userId = 10L,
        destination = "Madrid, España",
        startDate = "2026-12-01",
        endDate = "2026-12-05",
        budgetLimit = budgetLimit,
        currency = "USD"
    )

    @Test
    fun expenseAbove100ButWithinTripBudget_isNotOverBudget() {
        val selectedTrip = trip(id = 1L, budgetLimit = 500_000.0)

        assertFalse(
            isExpenseOverBudget(
                expenseAmount = 150_000.0,
                trip = selectedTrip,
                expenses = emptyList()
            )
        )
    }

    @Test
    fun expenseMatchingRemainingBudgetExactly_includingDecimalPrecision_isNotOverBudget() {
        val selectedTrip = trip(id = 1L, budgetLimit = 0.3)
        val existingExpenses = listOf(
            Expense(id = "1", tripId = "1", title = "Café", amount = 0.1)
        )

        assertFalse(
            isExpenseOverBudget(
                expenseAmount = 0.2,
                trip = selectedTrip,
                expenses = existingExpenses
            )
        )
    }

    @Test
    fun cumulativeExpensesExceedingTripBudget_isOverBudget() {
        val selectedTrip = trip(id = 1L, budgetLimit = 800.0)
        val existingExpenses = listOf(
            Expense(id = "1", tripId = "1", title = "Vuelo", amount = 500.0),
            Expense(id = "2", tripId = "1", title = "Hotel", amount = 250.0)
        )

        assertFalse(
            isExpenseOverBudget(
                expenseAmount = 50.0,
                trip = selectedTrip,
                expenses = existingExpenses
            )
        )
        assertTrue(
            isExpenseOverBudget(
                expenseAmount = 50.01,
                trip = selectedTrip,
                expenses = existingExpenses
            )
        )
    }

    @Test
    fun expensesFromOtherTrips_doNotConsumeSelectedTripBudget() {
        val selectedTrip = trip(id = 1L, budgetLimit = 500.0)
        val existingExpenses = listOf(
            Expense(id = "1", tripId = "2", title = "Otro viaje", amount = 900.0)
        )

        assertFalse(
            isExpenseOverBudget(
                expenseAmount = 400.0,
                trip = selectedTrip,
                expenses = existingExpenses
            )
        )
    }

    @Test
    fun nonPositiveBudgetLimit_neverTriggersOverdraft() {
        val selectedTrip = trip(id = 1L, budgetLimit = 0.0)

        assertFalse(
            isExpenseOverBudget(
                expenseAmount = 200.0,
                trip = selectedTrip,
                expenses = emptyList()
            )
        )
    }
}
