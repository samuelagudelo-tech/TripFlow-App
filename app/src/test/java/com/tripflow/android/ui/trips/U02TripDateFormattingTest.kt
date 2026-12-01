package com.tripflow.android.ui.trips

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/**
 * U02 — Prueba unitaria de parseo y formateo de rangos de fechas en TripsViewModel.
 * Cubre entradas válidas (mismo mes y cambio de año) y entradas inválidas o vacías.
 */
class U02TripDateFormattingTest {

    @Test
    fun u02_formatDatesRangeAndParseDate_validAndInvalidInputs_returnsExpectedStrings() {
        // Arrange (Preparar)
        val sameMonthStart = "2026-12-01"
        val sameMonthEnd = "2026-12-05"
        val crossYearStart = "2026-12-28"
        val crossYearEnd = "2027-01-03"
        val invalidStart = "31/12/2026"
        val invalidEnd = ""

        // Act (Actuar)
        val parsedValid = TripsViewModel.parseDate(sameMonthStart)
        val parsedInvalid = TripsViewModel.parseDate(invalidStart)
        val sameMonthFormatted = TripsViewModel.formatDatesRange(sameMonthStart, sameMonthEnd)
        val crossYearFormatted = TripsViewModel.formatDatesRange(crossYearStart, crossYearEnd)
        val fallbackFormatted = TripsViewModel.formatDatesRange(invalidStart, invalidEnd)

        // Assert (Comprobar)
        assertEquals(LocalDate.of(2026, 12, 1), parsedValid)
        assertNull(parsedInvalid)
        assertEquals("1 - 5 dic 2026", sameMonthFormatted)
        assertEquals("28 dic 2026 - 3 ene 2027", crossYearFormatted)
        assertEquals("31/12/2026 - ", fallbackFormatted)
    }
}
