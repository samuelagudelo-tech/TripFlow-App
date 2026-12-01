package com.tripflow.android.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tripflow.android.data.local.TripFlowDatabase
import com.tripflow.android.data.local.entity.ExpenseEntity
import com.tripflow.android.data.local.entity.TripEntity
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
import java.util.Locale

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val database = TripFlowDatabase.getDatabase(application)
    private val tripDao = database.tripDao()
    private val expenseDao = database.expenseDao()
    private val sessionManager = UserSessionManager.getInstance(application)

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val selectedTimeRange = MutableStateFlow(TimeRangeFilter.WEEK)
    private var dashboardJob: Job? = null

    init {
        loadDashboardData()
    }

    fun setTimeRange(filter: TimeRangeFilter) {
        selectedTimeRange.value = filter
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
                        if (userId <= 0L) {
                            flowOf(null to emptyList<ExpenseEntity>())
                        } else {
                            tripDao.getTripsByUser(userId).flatMapLatest { trips ->
                                val activeTrip = selectActiveOrUpcomingTrip(trips)
                                if (activeTrip == null) {
                                    flowOf(null to emptyList())
                                } else {
                                    expenseDao.getExpensesByTrip(activeTrip.id).map { expenses ->
                                        activeTrip to expenses
                                    }
                                }
                            }
                        }
                    }
                    .combine(selectedTimeRange) { (activeTrip, expenses), range ->
                        Triple(activeTrip, expenses, range)
                    }
                    .collect { (activeTrip, expenses, range) ->
                        if (activeTrip != null) {
                            processTripAndExpenses(activeTrip, expenses, range)
                        } else {
                            // Estado vacío: el usuario no tiene viajes propios registrados
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    activeTrip = null,
                                    activeTripExpenses = emptyList(),
                                    totalSpent = 0.0,
                                    budgetLimit = 0.0,
                                    currency = "USD",
                                    daysRemaining = 0,
                                    isOverBudget = false,
                                    selectedTimeRange = range,
                                    dailyStats = emptyList(),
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
                        activeTripExpenses = emptyList(),
                        totalSpent = 0.0,
                        budgetLimit = 0.0,
                        dailyStats = emptyList(),
                    )
                }
            }
        }
    }

    private fun processTripAndExpenses(
        trip: TripEntity,
        expenses: List<ExpenseEntity>,
        range: TimeRangeFilter
    ) {
        val totalSpent = expenses.sumOf { it.amount }
        val budgetLimit = trip.budgetLimit
        val daysRemaining = calculateDaysRemaining(trip.endDate)
        val isOver = (totalSpent > budgetLimit) && (budgetLimit > 0)
        val stats = calculateDailyStats(expenses, range)

        _uiState.update {
            it.copy(
                isLoading = false,
                activeTrip = trip,
                activeTripExpenses = expenses,
                totalSpent = totalSpent,
                budgetLimit = budgetLimit,
                currency = trip.currency.ifBlank { "USD" },
                daysRemaining = daysRemaining,
                isOverBudget = isOver,
                selectedTimeRange = range,
                dailyStats = stats,
                errorMessage = null,
            )
        }
    }

    private fun selectActiveOrUpcomingTrip(trips: List<TripEntity>): TripEntity? {
        if (trips.isEmpty()) return null
        val today = LocalDate.now()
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

    private fun calculateDaysRemaining(endDateStr: String): Long {
        return try {
            val end = LocalDate.parse(endDateStr.take(10), DateTimeFormatter.ISO_DATE)
            val today = LocalDate.now()
            val diff = ChronoUnit.DAYS.between(today, end)
            if (diff >= 0) diff else 0
        } catch (_: Exception) {
            0
        }
    }

    private fun calculateDailyStats(
        expenses: List<ExpenseEntity>,
        range: TimeRangeFilter
    ): List<DailyExpenseStat> {
        val today = LocalDate.now()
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

    private fun parseExpenseDate(rawDate: String): LocalDate? {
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
