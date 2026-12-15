package com.tripflow.android.ui.dashboard

import com.tripflow.android.data.local.entity.ExpenseEntity
import com.tripflow.android.data.local.entity.TripEntity

enum class TimeRangeFilter {
    WEEK,
    MONTH,
}

data class DailyExpenseStat(
    val dayLabel: String,
    val amount: Double,
    val dateString: String,
    val isToday: Boolean = false,
)

data class CategoryExpenseSummary(
    val category: String,
    val amount: Double,
    val percentage: Float,
)

data class DashboardUiState(
    val isLoading: Boolean = false,
    val activeTrip: TripEntity? = null,
    val availableTrips: List<TripEntity> = emptyList(),
    val activeTripExpenses: List<ExpenseEntity> = emptyList(),
    val totalSpent: Double = 0.0,
    val budgetLimit: Double = 0.0,
    val currency: String = "USD",
    val daysRemaining: Long = 0,
    val dailyBudgetAllowance: Double? = null,
    val isOverBudget: Boolean = false,
    val isNearBudgetLimit: Boolean = false,
    val overdraftAlertsEnabled: Boolean = true,
    val selectedTimeRange: TimeRangeFilter = TimeRangeFilter.WEEK,
    val dailyStats: List<DailyExpenseStat> = emptyList(),
    val categoryBreakdown: List<CategoryExpenseSummary> = emptyList(),
    val errorMessage: String? = null,
)
