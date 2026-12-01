package com.tripflow.android.ui.trips

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/**
 * U01 — Prueba unitaria de cálculo de estado y duración de viaje en TripsViewModel.
 * Cubre entradas válidas (activo, próximo, finalizado) y casos límite/error (fechas invertidas y malformadas).
 */
class U01TripStatusAndDaysTest {

    @Test
    fun u01_computeStatusAndDays_validAndEdgeCases_returnsExpectedValues() {
        // Arrange (Preparar)
        val today = LocalDate.now()
        val activeStart = today.minusDays(1).toString()
        val activeEnd = today.plusDays(3).toString()
        val upcomingStart = today.plusDays(5).toString()
        val upcomingEnd = today.plusDays(8).toString()
        val finishedStart = today.minusDays(10).toString()
        val finishedEnd = today.minusDays(2).toString()
        val invalidDate = "fecha-invalida"

        // Act (Actuar)
        val activeStatus = TripsViewModel.computeStatus(activeStart, activeEnd)
        val activeDays = TripsViewModel.computeDays(activeStart, activeEnd)
        val upcomingStatus = TripsViewModel.computeStatus(upcomingStart, upcomingEnd)
        val finishedStatus = TripsViewModel.computeStatus(finishedStart, finishedEnd)
        val malformedStatus = TripsViewModel.computeStatus(invalidDate, activeEnd)
        val invertedDays = TripsViewModel.computeDays(activeEnd, activeStart)
        val malformedDays = TripsViewModel.computeDays(invalidDate, activeEnd)

        // Assert (Comprobar)
        assertEquals(TripStatus.ACTIVE, activeStatus)
        assertEquals(5L, activeDays)
        assertEquals(TripStatus.UPCOMING, upcomingStatus)
        assertEquals(TripStatus.FINISHED, finishedStatus)
        assertEquals(TripStatus.UPCOMING, malformedStatus)
        assertEquals(1L, invertedDays)
        assertEquals(1L, malformedDays)
    }
}
