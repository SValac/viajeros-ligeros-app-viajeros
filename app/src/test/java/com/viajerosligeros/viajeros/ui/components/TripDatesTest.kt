package com.viajerosligeros.viajeros.ui.components

import com.viajerosligeros.viajeros.data.model.TripTravel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripDatesTest {
    private val dec18 = dayOf("2026-12-18")!!

    @Test
    fun tripIsOverFromTheDayAfterReturn() {
        val travel = TripTravel("t", "Viaje", startDate = "2026-12-18", endDate = "2026-12-20")
        assertFalse(isTripOver(dec18 + 2, travel))
        assertTrue(isTripOver(dec18 + 3, travel))
    }

    @Test
    fun withoutReturnTheDepartureCountsAndWithoutDatesItNeverEnds() {
        assertTrue(isTripOver(dec18 + 1, TripTravel("t", "Viaje", startDate = "2026-12-18")))
        assertFalse(isTripOver(dec18 + 100, TripTravel("t", "Viaje")))
    }

    @Test
    fun initialDayIsTodayWhileTheTripRuns() {
        val days = listOf(1, 2, 3)
        assertEquals(2, initialDay(days, dec18, dec18 + 1))
        assertEquals(1, initialDay(days, dec18, dec18 - 2))
        assertEquals(1, initialDay(days, null, dec18))
        assertEquals(2, initialDay(listOf(2, 3), dec18, dec18))
        assertEquals(1, initialDay(emptyList(), dec18, dec18))
    }

    @Test
    fun weekdayLabels() {
        assertEquals("vie 18", weekdayDay(dec18))
        assertEquals("vie 18 dic", weekdayDate(dec18))
    }
}
