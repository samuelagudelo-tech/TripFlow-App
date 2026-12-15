package com.tripflow.android.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tripflow.android.data.local.TripFlowDatabase
import com.tripflow.android.data.local.entity.ExpenseEntity
import com.tripflow.android.data.local.entity.TripEntity
import com.tripflow.android.data.preferences.UserPreferencesManager
import com.tripflow.android.data.session.UserSessionManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val database = TripFlowDatabase.getDatabase(application)
    private val tripDao = database.tripDao()
    private val expenseDao = database.expenseDao()
    private val sessionManager = UserSessionManager.getInstance(application)
    private val preferencesManager = UserPreferencesManager.getInstance(application)

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val selectedTimeRange = MutableStateFlow(TimeRangeFilter.WEEK)
    private val selectedTripId = MutableStateFlow<Long?>(null)
    private var dashboardJob: Job? = null

    private data class DashboardSnapshot(
        val trips: List<TripEntity>,
        val activeTrip: TripEntity?,
        val expenses: List<ExpenseEntity>,
    )

    init {
        loadDashboardData()
    }

    fun setTimeRange(filter: TimeRangeFilter) {
        selectedTimeRange.value = filter
    }

    fun selectTrip(tripId: Long) {
        selectedTripId.value = tripId
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun loadDashboardData() {
        dashboardJob?.cancel()
        dashboardJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                // Consultamos exclusivamente los viajes y gastos del usuario activo en sesión
                sessionManager.activeUserId
                    .flatMapLatest { userId ->
                        selectedTripId.value = null
                        if (userId <= 0L) {
                            flowOf(DashboardSnapshot(emptyList(), null, emptyList()))
                        } else {
                            combine(
                                tripDao.getTripsByUser(userId),
                                selectedTripId,
                            ) { trips, manualTripId ->
                                val resolvedTrip = trips.firstOrNull { it.id == manualTripId }
                                    ?: selectActiveOrUpcomingTrip(trips)
                                trips to resolvedTrip
                            }.flatMapLatest { (trips, activeTrip) ->
                                if (activeTrip == null) {
                                    flowOf(DashboardSnapshot(trips, null, emptyList()))
                                } else {
                                    expenseDao.getExpensesByTrip(activeTrip.id).map { expenses ->
                                        DashboardSnapshot(trips, activeTrip, expenses)
                                    }
                                }
                            }
                        }
                    }
                    .combine(selectedTimeRange) { snapshot, range ->
                        snapshot to range
                    }
                    .combine(preferencesManager.overdraftAlerts) { (snapshot, range), alertsEnabled ->
                        Triple(snapshot, range, alertsEnabled)
                    }
                    .collect { (snapshot, range, alertsEnabled) ->
                        val activeTrip = snapshot.activeTrip
                        if (activeTrip != null) {
                            processTripAndExpenses(
                                availableTrips = snapshot.trips,
                                trip = activeTrip,
                                expenses = snapshot.expenses,
                                range = range,
                                alertsEnabled = alertsEnabled,
                            )
                        } else {
                            // Estado vacío: el usuario no tiene viajes propios registrados
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    activeTrip = null,
                                    availableTrips = emptyList(),
                                    activeTripExpenses = emptyList(),
                                    totalSpent = 0.0,
                                    budgetLimit = 0.0,
                                    currency = "USD",
                                    daysRemaining = 0,
                                    dailyBudgetAllowance = null,
                                    isOverBudget = false,
                                    isNearBudgetLimit = false,
                                    overdraftAlertsEnabled = alertsEnabled,
                                    selectedTimeRange = range,
                                    dailyStats = emptyList(),
                                    categoryBreakdown = emptyList(),
                                    errorMessage = null,
                                )
                            }
                        }
                    }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Error al cargar datos",
                        activeTrip = null,
                        availableTrips = emptyList(),
                        activeTripExpenses = emptyList(),
                        totalSpent = 0.0,
                        budgetLimit = 0.0,
                        dailyBudgetAllowance = null,
                        dailyStats = emptyList(),
                        categoryBreakdown = emptyList(),
                    )
                }
            }
        }
    }

    private fun processTripAndExpenses(
        availableTrips: List<TripEntity>,
        trip: TripEntity,
        expenses: List<ExpenseEntity>,
        range: TimeRangeFilter,
        alertsEnabled: Boolean,
    ) {
        val today = LocalDate.now()
        val totalSpent = expenses.sumOf { it.amount }
        val budgetLimit = trip.budgetLimit
        val daysRemaining = calculateDaysRemaining(trip.endDate, today)
        val isOver = (totalSpent > budgetLimit) && (budgetLimit > 0.0)
        val isNear = isNearBudgetLimit(totalSpent, budgetLimit, alertsEnabled)
        val dailyAllowance = calculateDailyBudgetAllowance(
            totalSpent = totalSpent,
            budgetLimit = budgetLimit,
            startDateStr = trip.startDate,
            endDateStr = trip.endDate,
            today = today,
        )
        val stats = calculateDailyStats(expenses, range, today)
        val breakdown = calculateCategoryBreakdown(expenses)

        _uiState.update {
            it.copy(
                isLoading = false,
                activeTrip = trip,
                availableTrips = availableTrips,
                activeTripExpenses = expenses,
                totalSpent = totalSpent,
                budgetLimit = budgetLimit,
                currency = trip.currency.ifBlank { "USD" },
                daysRemaining = daysRemaining,
                dailyBudgetAllowance = dailyAllowance,
                isOverBudget = isOver,
                isNearBudgetLimit = isNear,
                overdraftAlertsEnabled = alertsEnabled,
                selectedTimeRange = range,
                dailyStats = stats,
                categoryBreakdown = breakdown,
                errorMessage = null,
            )
        }
    }

    companion object {
        private const val NEAR_BUDGET_THRESHOLD = 0.80

        fun selectActiveOrUpcomingTrip(
            trips: List<TripEntity>,
            today: LocalDate = LocalDate.now(),
        ): TripEntity? {
            if (trips.isEmpty()) return null
            val formatter = DateTimeFormatter.ISO_DATE

            // Buscar viaje activo: start <= today <= end
            val active = trips.firstOrNull { trip ->
                try {
                    val start = LocalDate.parse(trip.startDate.take(10), formatter)
                    val end = LocalDate.parse(trip.endDate.take(10), formatter)
                    !today.isBefore(start) && !today.isAfter(end)
                } catch (_: Exception) {
                    false
                }
            }
            if (active != null) return active

            // O viaje próximo: start > today
            val upcoming = trips.asSequence().filter { trip ->
                try {
                    val start = LocalDate.parse(trip.startDate.take(10), formatter)
                    today.isBefore(start)
                } catch (_: Exception) {
                    false
                }
            }.minByOrNull { trip ->
                LocalDate.parse(trip.startDate.take(10), formatter)
            }

            return upcoming ?: trips.firstOrNull()
        }

        fun calculateDaysRemaining(
            endDateStr: String,
            today: LocalDate = LocalDate.now(),
        ): Long {
            return try {
                val end = LocalDate.parse(endDateStr.take(10), DateTimeFormatter.ISO_DATE)
                val diff = ChronoUnit.DAYS.between(today, end)
                if (diff >= 0) diff else 0
            } catch (_: Exception) {
                0
            }
        }

        fun calculateDailyBudgetAllowance(
            totalSpent: Double,
            budgetLimit: Double,
            startDateStr: String,
            endDateStr: String,
            today: LocalDate = LocalDate.now(),
        ): Double? {
            if (budgetLimit <= 0.0) return null
            val remaining = (budgetLimit - totalSpent).coerceAtLeast(0.0)
            return try {
                val start = LocalDate.parse(startDateStr.take(10), DateTimeFormatter.ISO_DATE)
                val end = LocalDate.parse(endDateStr.take(10), DateTimeFormatter.ISO_DATE)
                val effectiveDays = when {
                    today.isAfter(end) -> 0L
                    today.isBefore(start) -> ChronoUnit.DAYS.between(start, end) + 1L
                    else -> ChronoUnit.DAYS.between(today, end) + 1L
                }
                if (effectiveDays <= 0L) null else remaining / effectiveDays.toDouble()
            } catch (_: Exception) {
                null
            }
        }

        fun isNearBudgetLimit(
            totalSpent: Double,
            budgetLimit: Double,
            alertsEnabled: Boolean,
        ): Boolean {
            if (!alertsEnabled || budgetLimit <= 0.0) return false
            if (totalSpent > budgetLimit) return false
            return (totalSpent / budgetLimit) >= NEAR_BUDGET_THRESHOLD
        }

        fun calculateCategoryBreakdown(
            expenses: List<ExpenseEntity>,
        ): List<CategoryExpenseSummary> {
            val validExpenses = expenses.filter { it.amount > 0.0 }
            if (validExpenses.isEmpty()) return emptyList()

            val total = validExpenses.sumOf { it.amount }
            if (total <= 0.0) return emptyList()

            return validExpenses
                .groupBy { it.category.trim().ifBlank { "Otros" } }
                .map { (category, list) ->
                    val sum = list.sumOf { it.amount }
                    CategoryExpenseSummary(
                        category = category,
                        amount = sum,
                        percentage = (sum / total).toFloat().coerceIn(0f, 1f),
                    )
                }
                .sortedByDescending { it.amount }
        }

        fun calculateDailyStats(
            expenses: List<ExpenseEntity>,
            range: TimeRangeFilter,
            today: LocalDate = LocalDate.now(),
        ): List<DailyExpenseStat> {
            val fullDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

            // Agrupamos gastos por fecha normalizada (soporta ISO yyyy-MM-dd, dd/MM/yyyy y millis)
            val expensesByDay = mutableMapOf<LocalDate, Double>()
            for (expense in expenses) {
                val parsedDate = parseExpenseDate(expense.date)
                    ?: Instant.ofEpochMilli(expense.createdAt)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                expensesByDay[parsedDate] = (expensesByDay[parsedDate] ?: 0.0) + expense.amount
            }

            val (startDate, numDays) = when (range) {
                TimeRangeFilter.WEEK -> {
                    // Semana calendario fija en orden: Domingo -> Sábado
                    val sunday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
                    sunday to 7
                }
                TimeRangeFilter.MONTH -> {
                    val yearMonth = YearMonth.from(today)
                    yearMonth.atDay(1) to yearMonth.lengthOfMonth()
                }
            }

            val result = mutableListOf<DailyExpenseStat>()
            for (i in 0 until numDays) {
                val date = startDate.plusDays(i.toLong())
                val dateKey = date.format(fullDateFormatter)
                val label = if (range == TimeRangeFilter.WEEK) {
                    shortDayLabel(date.dayOfWeek)
                } else {
                    date.dayOfMonth.toString()
                }
                val amount = expensesByDay[date] ?: 0.0
                result.add(
                    DailyExpenseStat(
                        dayLabel = label,
                        amount = amount,
                        dateString = dateKey,
                        isToday = date == today,
                    )
                )
            }
            return result
        }

        private fun shortDayLabel(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
            DayOfWeek.SUNDAY -> "Dom"
            DayOfWeek.MONDAY -> "Lun"
            DayOfWeek.TUESDAY -> "Mar"
            DayOfWeek.WEDNESDAY -> "Mié"
            DayOfWeek.THURSDAY -> "Jue"
            DayOfWeek.FRIDAY -> "Vie"
            DayOfWeek.SATURDAY -> "Sáb"
        }

        fun parseExpenseDate(rawDate: String): LocalDate? {
            val trimmed = rawDate.trim()
            if (trimmed.isBlank()) return null

            trimmed.toLongOrNull()?.let { millis ->
                return try {
                    Instant.ofEpochMilli(millis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                } catch (_: Exception) {
                    null
                }
            }

            if (trimmed.length >= 10 && trimmed[4] == '-' && trimmed[7] == '-') {
                try {
                    return LocalDate.parse(trimmed.take(10), DateTimeFormatter.ISO_LOCAL_DATE)
                } catch (_: Exception) {
                }
            }

            return try {
                LocalDate.parse(trimmed, DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            } catch (_: Exception) {
                null
            }
        }
    }
}
