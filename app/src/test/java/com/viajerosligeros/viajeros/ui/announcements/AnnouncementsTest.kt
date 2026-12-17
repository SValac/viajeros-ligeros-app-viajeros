package com.viajerosligeros.viajeros.ui.announcements

import com.viajerosligeros.viajeros.data.sampleTrip
import com.viajerosligeros.viajeros.ui.components.epochMsOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.TimeZone

class AnnouncementsTest {
    private val list = sampleTrip.announcements // urgent 11:50, 10:15 (Mexico City, Dec 18), 20:40 the day before
    private val mexico = TimeZone.getTimeZone("America/Mexico_City")
    private fun at(iso: String) = epochMsOf(iso)!!

    @Test
    fun everythingIsNewUntilAvisosOpensThenOnlyLaterOnes() {
        assertEquals(3, unreadCount(list, null))
        assertEquals(2, unreadCount(list, at("2026-12-18T10:00:00-06:00")))
        assertEquals(0, unreadCount(list, at(list.first().createdAt)))
    }

    @Test
    fun urgentBannerOnlyWhileNewAndForTwoHours() {
        val urgent = list.first()
        assertEquals(urgent, urgentBanner(list, null, at("2026-12-18T12:00:00-06:00")))
        assertEquals(urgent, urgentBanner(list, null, at("2026-12-18T13:50:00-06:00")))
        assertNull(urgentBanner(list, null, at("2026-12-18T13:51:00-06:00")))
        assertNull(urgentBanner(list, at(urgent.createdAt), at("2026-12-18T12:00:00-06:00")))
    }

    @Test
    fun timesReadInTheTripZone() {
        val now = at("2026-12-18T12:00:00-06:00")
        assertEquals("11:50", noticeTime(list[0].createdAt, mexico, now))
        assertEquals("Ayer 20:40", noticeTime(list[2].createdAt, mexico, now))
        assertEquals("mié 16 dic 12:00", noticeTime("2026-12-16T18:00:00Z", mexico, now))
        assertNull(noticeTime(null, mexico, now))
    }

    @Test
    fun tripZoneFallsBackToThePhoneZone() {
        assertEquals("America/Mexico_City", tripZone(sampleTrip.travel).id)
        assertEquals(TimeZone.getDefault(), tripZone(sampleTrip.travel.copy(timeZone = null)))
        assertEquals(TimeZone.getDefault(), tripZone(sampleTrip.travel.copy(timeZone = "Nowhere/Land")))
    }

    @Test
    fun authorIsTheCoordinatorOrTheAgency() {
        assertEquals("Carlos Méndez · coordinador", authorLine(list[0]))
        assertEquals("Viajeros Ligeros", authorLine(list[2]))
    }
}
