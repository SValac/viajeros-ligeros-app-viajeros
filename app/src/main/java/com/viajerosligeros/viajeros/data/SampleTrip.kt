package com.viajerosligeros.viajeros.data

import com.viajerosligeros.viajeros.data.model.MapLocation
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.model.TripActivity
import com.viajerosligeros.viajeros.data.model.TripAnnouncement
import com.viajerosligeros.viajeros.data.model.TripBus
import com.viajerosligeros.viajeros.data.model.TripMedia
import com.viajerosligeros.viajeros.data.model.TripService
import com.viajerosligeros.viajeros.data.model.TripTravel
import com.viajerosligeros.viajeros.data.model.TripTraveler

/** The trip of the Design artifact, for previews and UI tests. */
val sampleTrip = Trip(
    travel = TripTravel(
        id = "t1",
        label = "Santuario Sierra Chincua, Tlalpujahua y Morelia",
        destination = "Michoacán",
        startDate = "2026-12-18",
        endDate = "2026-12-20",
        description = "Visita el santuario de la mariposa monarca en Sierra Chincua, recorre el pueblo mágico de " +
            "Tlalpujahua y termina con una noche en el centro histórico de Morelia.",
        status = "published",
        timeZone = "America/Mexico_City",
    ),
    traveler = TripTraveler(
        "p1", "Ana", "López", seat = 14, boardingPoint = "Plaza Principal, Colima",
        boardingPointLocation = MapLocation(19.2433, -103.7284), isRepresentative = true,
    ),
    bus = TripBus("b1", model = "i8", brand = "Irizar", seatCount = 45),
    activities = listOf(
        TripActivity(
            "a1", 1, "Salida de la terminal", description = "Llega 20 minutos antes para el pase de lista.", time = "05:30",
            location = "Terminal Norte, andén 4", mapLocation = MapLocation(19.24, -103.72),
        ),
        TripActivity("a2", 1, "Desayuno en carretera", time = "09:00", location = "Fonda La Troje"),
        TripActivity("a3", 1, "Comida", time = "14:30", location = "Restaurante Mariposa"),
        TripActivity("a4", 2, "Tiempo libre en Tlalpujahua"),
    ),
    services = listOf(
        TripService("s1", "Transporte redondo", "Autobús de turismo con baño y aire acondicionado."),
        TripService("s2", "Hospedaje 2 noches", "Habitación compartida en Morelia."),
        TripService("s3", "Desayunos"),
        TripService("s4", "Comidas y cenas", included = false),
    ),
    media = listOf(
        TripMedia("m1", "https://example.com/1.jpg"),
        TripMedia("m2", "https://www.youtube.com/watch?v=abcdefghijk", mediaType = "video", source = "youtube", youtubeId = "abcdefghijk"),
    ),
    announcements = listOf(
        TripAnnouncement(
            "n4", kind = "meeting_point", priority = "urgent", title = "Nos vemos en la caseta de guardabosques",
            body = "La entrada principal está cerrada. Nos reunimos en la caseta de guardabosques, a la izquierda del " +
                "estacionamiento, a las 13:30.",
            activityId = "a3", authorName = "Carlos Méndez", createdAt = "2026-12-18T17:50:00+00:00",
        ),
        TripAnnouncement(
            "n3", kind = "schedule_change", title = "La comida se recorre a las 15:00",
            body = "El restaurante nos pidió llegar media hora después. Lleven algo para el camino.",
            activityId = "a3", authorName = "Carlos Méndez", createdAt = "2026-12-18T16:15:00+00:00",
            editedAt = "2026-12-18T16:22:00+00:00",
        ),
        TripAnnouncement(
            "n2", title = "Lleven chamarra",
            body = "En el santuario la temperatura baja a 4 °C por la mañana. Lleven chamarra, gorro y zapato cerrado.",
            createdAt = "2026-12-18T02:40:00+00:00",
        ),
    ),
)
