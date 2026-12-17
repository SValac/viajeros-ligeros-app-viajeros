package com.viajerosligeros.viajeros.ui.components

import com.viajerosligeros.viajeros.data.model.TripActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ItineraryNowTest {
    private val start = dayOf("2026-12-18")!!
    private fun at(day: Int, hhmm: String) = (start + day - 1) * 24 * 60 + minutesOfDay(hhmm)!!

    private val departure = TripActivity("dep", 1, "Salida", time = "21:30")
    private val bus = TripActivity("bus", 1, "Camino", time = "23:00")
    private val breakfast = TripActivity("bf", 2, "Desayuno", time = "08:00", endTime = "09:00")
    private val sanctuary = TripActivity("sa", 2, "Santuario", time = "11:30")
    private val free = TripActivity("free", 2, "Libre")
    private val all = listOf(sanctuary, free, bus, breakfast, departure)

    @Test
    fun beforeTheTripOnlyTheFirstActivityIsNext() {
        val now = itineraryNow(all, start, at(1, "10:00") - 2 * 24 * 60)
        assertNull(now.current)
        assertEquals(departure, now.next)
        assertEquals(at(1, "21:30"), now.nextStart)
    }

    @Test
    fun theLastStartedActivityLastsUntilTheNextOneOvernight() {
        val now = itineraryNow(all, start, at(2, "03:00"))
        assertEquals(bus, now.current)
        assertNull(now.currentEnd)
        assertEquals(breakfast, now.next)
    }

    @Test
    fun anActivityEndsAtItsEndTime() {
        val during = itineraryNow(all, start, at(2, "08:30"))
        assertEquals(breakfast, during.current)
        assertEquals(at(2, "09:00"), during.currentEnd)

        val after = itineraryNow(all, start, at(2, "10:00"))
        assertNull(after.current)
        assertEquals(sanctuary, after.next)
        assertTrue(after.isPast(breakfast, start, at(2, "10:00")))
    }

    @Test
    fun anEndBeforeTheStartIsAfterMidnight() {
        val party = TripActivity("p", 1, "Fiesta", time = "22:00", endTime = "01:00")
        assertEquals(party, itineraryNow(listOf(party), start, at(2, "00:30")).current)
        assertNull(itineraryNow(listOf(party), start, at(2, "01:00")).current)
    }

    @Test
    fun activitiesWithoutTimeOrTripWithoutStartAreLeftOut() {
        val now = itineraryNow(all, start, at(3, "12:00"))
        assertEquals(sanctuary, now.current)
        assertNull(now.next)
        assertFalse(now.isPast(free, start, at(3, "12:00")))
        assertTrue(itineraryNow(all, null, at(2, "12:00")).isEmpty)
    }

    @Test
    fun badTimesDoNotParse() {
        assertEquals(21 * 60 + 30, minutesOfDay("21:30"))
        assertEquals(8 * 60, minutesOfDay("08:00:00"))
        assertNull(minutesOfDay("25:00"))
        assertNull(minutesOfDay("tarde"))
        assertNull(minutesOfDay(null))
    }

    @Test
    fun untilLabelOnlyForTheNextTwelveHours() {
        assertEquals("En 45 min", untilLabel(0, 45))
        assertEquals("En 2 h", untilLabel(0, 120))
        assertEquals("En 2 h 10 min", untilLabel(0, 130))
        assertNull(untilLabel(0, 13 * 60))
        assertNull(untilLabel(10, 10))
        assertEquals("05:30", clockLabel(at(1, "05:30")))
    }
}
