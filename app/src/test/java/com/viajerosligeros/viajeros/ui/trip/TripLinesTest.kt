package com.viajerosligeros.viajeros.ui.trip

import com.viajerosligeros.viajeros.data.model.TripActivity
import com.viajerosligeros.viajeros.data.model.TripMedia
import com.viajerosligeros.viajeros.data.model.TripService
import com.viajerosligeros.viajeros.data.sampleTrip
import com.viajerosligeros.viajeros.ui.itinerary.activitiesOfDay
import org.junit.Assert.assertEquals
import org.junit.Test

class TripLinesTest {
    @Test
    fun servicesLine() {
        assertEquals("3 incluidos · 1 no", servicesLine(sampleTrip))
        assertEquals("1 incluido", servicesLine(sampleTrip.copy(services = listOf(TripService("s", "Guía")))))
        assertEquals("Sin servicios", servicesLine(sampleTrip.copy(services = emptyList())))
    }

    @Test
    fun photosLine() {
        assertEquals("2 fotos y videos", photosLine(sampleTrip))
        assertEquals("1 foto", photosLine(sampleTrip.copy(media = listOf(TripMedia("m", "https://x/a.jpg")))))
        assertEquals("Aún no hay fotos", photosLine(sampleTrip.copy(media = emptyList())))
    }

    @Test
    fun dayActivitiesGoByTimeWithUntimedLast() {
        val list = listOf(
            TripActivity("late", 1, "Cena", time = "20:00"),
            TripActivity("free", 1, "Libre"),
            TripActivity("early", 1, "Salida", time = "05:30"),
            TripActivity("other", 2, "Otro día", time = "01:00"),
        )
        assertEquals(listOf("early", "late", "free"), activitiesOfDay(list, 1).map { it.id })
    }
}
