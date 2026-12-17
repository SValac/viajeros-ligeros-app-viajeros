package com.viajerosligeros.viajeros.data

import com.viajerosligeros.viajeros.data.model.MapLocation
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.model.TripActivity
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
    ),
    traveler = TripTraveler("p1", "Ana", "López", seat = 14, boardingPoint = "Plaza Principal, Colima", isRepresentative = true),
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
)
