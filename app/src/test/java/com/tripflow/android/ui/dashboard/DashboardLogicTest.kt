package com.tripflow.android.ui.dashboard

import com.tripflow.android.data.local.entity.ExpenseEntity
import com.tripflow.android.data.local.entity.TripEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas unitarias de la lógica de negocio del Dashboard (DashboardViewModel.Companion):
 * - Selección de viaje activo / próximo
 * - Desglose de gastos por categoría
 * - Ritmo diario sugerido y alerta preventiva de presupuesto (80% - 100%)
 * - Agrupación de estadísticas diarias y marcador de día actual
 */
class DashboardLogicTest {

    @Test
    fun selectActiveOrUpcomingTrip_prioritizesActiveThenNearestUpcoming() {
        val today = LocalDate.of(2026, 12, 15)
        val finished = TripEntity(
            id = 1,
            userId = 1,
            destination = "Bogotá",
            startDate = "2026-11-01",
            endDate = "2026-11-05",
            budgetLimit = 800.0,
        )
        val upcomingFar = TripEntity(
            id = 2,
            userId = 1,
            destination = "Tokio",
            startDate = "2027-01-10",
            endDate = "2027-01-20",
            budgetLimit = 5000.0,
        )
        val upcomingNear = TripEntity(
            id = 3,
            userId = 1,
            destination = "Madrid",
            startDate = "2026-12-25",
            endDate = "2026-12-30",
            budgetLimit = 4000.0,
        )
        val active = TripEntity(
            id = 4,
            userId = 1,
            destination = "Cartagena",
            startDate = "2026-12-13",
            endDate = "2026-12-20",
            budgetLimit = 2500.0,
        )

        assertEquals(
            active.id,
            DashboardViewModel.selectActiveOrUpcomingTrip(
                listOf(finished, upcomingFar, upcomingNear, active),
                today,
            )?.id,
        )
        assertEquals(
            upcomingNear.id,
            DashboardViewModel.selectActiveOrUpcomingTrip(
                listOf(finished, upcomingFar, upcomingNear),
                today,
            )?.id,
        )
        assertEquals(
            finished.id,
            DashboardViewModel.selectActiveOrUpcomingTrip(listOf(finished), today)?.id,
        )
        assertNull(DashboardViewModel.selectActiveOrUpcomingTrip(emptyList(), today))
    }

    @Test
    fun calculateCategoryBreakdown_groupsNormalizesAndSortsDescending() {
        val expenses = listOf(
            ExpenseEntity(id = 1, tripId = 1, title = "Vuelo", amount = 500.0, category = "Vuelos", date = "2026-12-13"),
            ExpenseEntity(id = 2, tripId = 1, title = "Cena", amount = 100.0, category = "Alimentación", date = "2026-12-14"),
            ExpenseEntity(id = 3, tripId = 1, title = "Almuerzo", amount = 200.0, category = "Alimentación", date = "2026-12-15"),
            ExpenseEntity(id = 4, tripId = 1, title = "Souvenir", amount = 200.0, category = "   ", date = "2026-12-15"),
        )

        val breakdown = DashboardViewModel.calculateCategoryBreakdown(expenses)

        assertEquals(3, breakdown.size)
        assertEquals("Vuelos", breakdown[0].category)
        assertEquals(500.0, breakdown[0].amount, 0.001)
        assertEquals(0.50f, breakdown[0].percentage, 0.001f)

        assertEquals("Alimentación", breakdown[1].category)
        assertEquals(300.0, breakdown[1].amount, 0.001)
        assertEquals(0.30f, breakdown[1].percentage, 0.001f)

        assertEquals("Otros", breakdown[2].category)
        assertEquals(200.0, breakdown[2].amount, 0.001)
        assertEquals(0.20f, breakdown[2].percentage, 0.001f)
    }

    @Test
    fun budgetAllowanceAndNearLimitAlert_handleActiveUpcomingFinishedAndThresholds() {
        val today = LocalDate.of(2026, 12, 15)

        // Viaje en curso del 13 al 20 dic: del 15 al 20 hay 6 días inclusive -> 600 / 6 = 100.0
        val activeAllowance = DashboardViewModel.calculateDailyBudgetAllowance(
            totalSpent = 1900.0,
            budgetLimit = 2500.0,
            startDateStr = "2026-12-13",
            endDateStr = "2026-12-20",
            today = today,
        )
        assertEquals(100.0, activeAllowance!!, 0.001)

        // Viaje próximo del 25 al 29 dic (5 días): 4000 / 5 = 800.0
        val upcomingAllowance = DashboardViewModel.calculateDailyBudgetAllowance(
            totalSpent = 0.0,
            budgetLimit = 4000.0,
            startDateStr = "2026-12-25",
            endDateStr = "2026-12-29",
            today = today,
        )
        assertEquals(800.0, upcomingAllowance!!, 0.001)

        // Viaje finalizado retorna null
        val finishedAllowance = DashboardViewModel.calculateDailyBudgetAllowance(
            totalSpent = 500.0,
            budgetLimit = 1000.0,
            startDateStr = "2026-11-01",
            endDateStr = "2026-11-10",
            today = today,
        )
        assertNull(finishedAllowance)

        // Umbral preventivo 80% - 100%
        assertFalse(DashboardViewModel.isNearBudgetLimit(799.0, 1000.0, alertsEnabled = true))
        assertTrue(DashboardViewModel.isNearBudgetLimit(800.0, 1000.0, alertsEnabled = true))
        assertTrue(DashboardViewModel.isNearBudgetLimit(1000.0, 1000.0, alertsEnabled = true))
        assertFalse(DashboardViewModel.isNearBudgetLimit(1001.0, 1000.0, alertsEnabled = true))
        assertFalse(DashboardViewModel.isNearBudgetLimit(900.0, 1000.0, alertsEnabled = false))
    }

    @Test
    fun calculateDailyStats_parsesMultipleDateFormatsAndMarksToday() {
        val today = LocalDate.of(2026, 12, 15) // Martes
        val expenses = listOf(
            ExpenseEntity(id = 1, tripId = 1, title = "Vuelo", amount = 650.0, category = "Vuelos", date = "13/12/2026"),
            ExpenseEntity(id = 2, tripId = 1, title = "Hotel", amount = 780.0, category = "Alojamiento", date = "2026-12-14"),
            ExpenseEntity(id = 3, tripId = 1, title = "Cena", amount = 165.0, category = "Alimentación", date = "15/12/2026"),
        )

        val weekStats = DashboardViewModel.calculateDailyStats(expenses, TimeRangeFilter.WEEK, today)

        assertEquals(7, weekStats.size)
        assertEquals("Dom", weekStats[0].dayLabel)
        assertEquals(650.0, weekStats[0].amount, 0.001)
        assertFalse(weekStats[0].isToday)

        assertEquals("Lun", weekStats[1].dayLabel)
        assertEquals(780.0, weekStats[1].amount, 0.001)

        assertEquals("Mar", weekStats[2].dayLabel)
        assertEquals(165.0, weekStats[2].amount, 0.001)
        assertTrue(weekStats[2].isToday)
        assertEquals(1, weekStats.count { it.isToday })
    }
}
