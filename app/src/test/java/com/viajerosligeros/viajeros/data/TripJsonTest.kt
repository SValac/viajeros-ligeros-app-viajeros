package com.viajerosligeros.viajeros.data

import com.viajerosligeros.viajeros.data.model.RedeemResponse
import com.viajerosligeros.viajeros.data.model.TripMedia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class TripJsonTest {
    @Test
    fun readsTheRpcAnswerAndIgnoresNewFields() {
        val json = """
            {"success":true,"newField":1,
             "travel":{"id":"t","label":"Morelia","destination":null,"startDate":"2026-12-18","endDate":"2026-12-20",
                       "description":null,"imageUrl":null,"status":"published"},
             "traveler":{"id":"p","firstName":"Ana","lastName":"López","seat":null,"boardingPoint":"","isRepresentative":false},
             "bus":null,
             "activities":[{"id":"a","day":1,"title":"Salida","description":"","time":"05:30","location":null,
                            "mapLocation":{"lat":19.2,"lng":-103.7,"placeId":"x"}}],
             "services":[{"id":"s","name":"Desayunos","description":null,"included":false}],
             "media":[{"id":"m","publicUrl":"https://x/a.jpg","thumbnailUrl":null,"mediaType":"image","caption":null,
                       "source":"upload","youtubeId":null,"stopId":"st","place":"Morelia","title":"Acueducto"}]}
        """.trimIndent()
        val trip = tripJson.decodeFromString<RedeemResponse>(json).toTrip()
        assertEquals("Ana López", trip.traveler.fullName)
        assertNull(trip.bus)
        assertEquals("05:30", trip.activities.single().time)
        assertEquals("x", trip.activities.single().mapLocation?.placeId)
        assertEquals(false, trip.services.single().included)
        assertEquals("Morelia", trip.media.single().place)
        assertEquals("Acueducto", trip.media.single().title)
        assertEquals(emptyList<Any>(), trip.announcements)
        assertNull(trip.travel.timeZone)
    }

    @Test
    fun readsAnnouncementsAndTheTripZone() {
        val json = """
            {"success":true,
             "travel":{"id":"t","label":"Morelia","status":"in_progress","timeZone":"America/Mexico_City"},
             "traveler":{"id":"p","firstName":"Ana"},
             "announcements":[
               {"id":"n2","kind":"meeting_point","priority":"urgent","title":"Caseta","body":"A las 13:30",
                "activityId":"a3","authorName":null,"createdAt":"2026-12-18T17:50:00+00:00","editedAt":null},
               {"id":"n1","kind":"general","priority":"normal","title":"Chamarra","body":"",
                "activityId":null,"authorName":"Carlos","createdAt":"2026-12-18T02:40:00+00:00","editedAt":"2026-12-18T02:45:00+00:00"}]}
        """.trimIndent()
        val trip = tripJson.decodeFromString<RedeemResponse>(json).toTrip()
        assertEquals("America/Mexico_City", trip.travel.timeZone)
        assertEquals(listOf("n2", "n1"), trip.announcements.map { it.id })
        assertEquals(true, trip.announcements[0].isUrgent)
        assertNull(trip.announcements[0].authorName)
        assertEquals("a3", trip.announcements[0].activityId)
        assertEquals("2026-12-18T02:45:00+00:00", trip.announcements[1].editedAt)
    }

    @Test
    fun readsTheBoardingPointLocationWhenTheCrmSendsIt() {
        fun location(field: String) = tripJson.decodeFromString<RedeemResponse>(
            """{"success":true,"travel":{"id":"t","label":"Morelia"},"traveler":{"id":"p","firstName":"Ana","boardingPoint":"Colima"$field}}""",
        ).toTrip().traveler.boardingPointLocation

        val point = location(""","boardingPointLocation":{"lat":19.7,"lng":-103.46,"placeId":"x","city":"Ciudad Guzmán"}""")
        assertEquals("https://www.google.com/maps/search/?api=1&query=19.7,-103.46&query_place_id=x", point?.mapsUrl)
        assertNull(location(""","boardingPointLocation":{"lat":19.7,"lng":-103.46}""")?.placeId)
        assertNull(location(""","boardingPointLocation":null"""))
        assertNull(location(""))
    }

    @Test
    fun refusedAnswerThrowsItsCode() {
        val e = assertThrows(TripAccessException::class.java) {
            tripJson.decodeFromString<RedeemResponse>("""{"success":false,"error":"code_expired"}""").toTrip()
        }
        assertEquals("code_expired", e.code)
        assertEquals("El código venció: el viaje terminó.", e.userMessage())
    }

    @Test
    fun unknownCodeAndOfflineHaveSpanishMessages() {
        assertEquals("No se pudo abrir el viaje. Intenta de nuevo.", TripAccessException("nope").userMessage())
        assertEquals("Sin conexión.", IOException("timeout").userMessage())
    }

    @Test
    fun previewUrlPicksThumbnailThenYoutubeThenPhoto() {
        assertEquals("https://x/t.jpg", TripMedia("1", "https://x/v.mp4", thumbnailUrl = "https://x/t.jpg", mediaType = "video").previewUrl)
        assertEquals(
            "https://img.youtube.com/vi/abcdefghijk/mqdefault.jpg",
            TripMedia("2", "https://www.youtube.com/watch?v=abcdefghijk", mediaType = "video", youtubeId = "abcdefghijk").previewUrl,
        )
        assertEquals("https://x/a.jpg", TripMedia("3", "https://x/a.jpg").previewUrl)
        assertNull(TripMedia("4", "https://x/v.mp4", mediaType = "video").previewUrl)
    }
}
