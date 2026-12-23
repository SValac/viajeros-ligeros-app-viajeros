package com.viajerosligeros.viajeros.data.model

import kotlinx.serialization.Serializable

/*
 * The trip as the CRM's `redeem_travel_access(p_phone, p_code)` RPC returns it (camelCase JSON). The same classes are
 * saved on the phone, so the app opens the trip without internet. The RPC is shared with the public web site: the
 * CRM only adds fields to it, so every field that may be missing has a default and unknown fields are ignored.
 */

@Serializable
data class RedeemResponse(
    val success: Boolean,
    val error: String? = null,
    val travel: TripTravel? = null,
    val traveler: TripTraveler? = null,
    val bus: TripBus? = null,
    val activities: List<TripActivity> = emptyList(),
    val services: List<TripService> = emptyList(),
    val media: List<TripMedia> = emptyList(),
    val announcements: List<TripAnnouncement> = emptyList(),
)

@Serializable
data class Trip(
    val travel: TripTravel,
    val traveler: TripTraveler,
    val bus: TripBus? = null,
    val activities: List<TripActivity> = emptyList(),
    val services: List<TripService> = emptyList(),
    val media: List<TripMedia> = emptyList(),
    /** The coordinator's notices, newest first (at most 50). Each answer brings the whole list, deleted ones gone. */
    val announcements: List<TripAnnouncement> = emptyList(),
)

/** What the app keeps on the phone: the trip plus the phone and code to refresh it. */
@Serializable
data class SavedTrip(
    val phone: String,
    val code: String,
    val trip: Trip,
    /** When the CRM last answered, in epoch milliseconds; null for trips saved before this was kept. */
    val updatedAt: Long? = null,
    /** The agency replaced the code: the trip stays, but it no longer updates until the new code is entered. */
    val codeRevoked: Boolean = false,
)

@Serializable
data class TripTravel(
    val id: String,
    val label: String,
    val destination: String? = null,
    /** Plain days, `yyyy-MM-dd`. */
    val startDate: String? = null,
    val endDate: String? = null,
    val description: String? = null,
    val imageUrl: String? = null,
    val status: String = "",
    /** IANA zone of the trip, e.g. "America/Mexico_City"; null in trips saved before the CRM sent it. */
    val timeZone: String? = null,
)

@Serializable
data class TripTraveler(
    val id: String,
    val firstName: String,
    val lastName: String = "",
    val seat: Int? = null,
    val boardingPoint: String? = null,
    /** Null until the agency sets it; absent in trips saved before the CRM sent it. */
    val boardingPointLocation: MapLocation? = null,
    val isRepresentative: Boolean = false,
) {
    val fullName: String get() = "$firstName $lastName".trim()
}

@Serializable
data class TripBus(val id: String, val model: String? = null, val brand: String? = null, val seatCount: Int? = null) {
    val title: String get() = listOfNotNull(brand, model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Autobús" }
}

/** Map point of an activity or of the boarding point, as the CRM stores it. */
@Serializable
data class MapLocation(val lat: Double, val lng: Double, val placeId: String? = null, val address: String? = null) {
    /** Google Maps search URL; with a place id Maps opens the exact place instead of a bare coordinate. */
    val mapsUrl: String
        get() = "https://www.google.com/maps/search/?api=1&query=$lat,$lng" + (placeId?.let { "&query_place_id=$it" } ?: "")
}

@Serializable
data class TripActivity(
    val id: String,
    val day: Int,
    val title: String,
    val description: String? = null,
    /** "HH:mm" as typed in the CRM; null when the activity has no time. */
    val time: String? = null,
    /** "HH:mm" when the activity ends; optional, the RPC may not send it. */
    val endTime: String? = null,
    /** When the coordinator started it in their app (ISO-8601 with zone); null until then. */
    val startedAt: String? = null,
    /** When the coordinator finished it; null until then. */
    val finishedAt: String? = null,
    val location: String? = null,
    val mapLocation: MapLocation? = null,
)

@Serializable
data class TripService(val id: String, val name: String, val description: String? = null, val included: Boolean = true)

@Serializable
data class TripMedia(
    val id: String,
    val publicUrl: String,
    val thumbnailUrl: String? = null,
    /** "image" or "video". */
    val mediaType: String = "image",
    /** Description, up to 2000 characters. */
    val caption: String? = null,
    /** "upload", "url" or "youtube". */
    val source: String = "upload",
    val youtubeId: String? = null,
    /** Name of the trip stop where it was taken, e.g. "Morelia". */
    val place: String? = null,
    /** Point of interest, e.g. "Acueducto". */
    val title: String? = null,
) {
    val isVideo: Boolean get() = mediaType == "video"

    /** Picture for the grid: the CRM's thumbnail, YouTube's own for a YouTube video, the photo itself otherwise. */
    val previewUrl: String?
        get() = thumbnailUrl
            ?: youtubeId?.let { "https://img.youtube.com/vi/$it/mqdefault.jpg" } // 16:9, hqdefault has black bars
            ?: publicUrl.takeIf { !isVideo }
}

/** A notice from the coordinator or the agency's staff. */
@Serializable
data class TripAnnouncement(
    val id: String,
    /** "schedule_change", "meeting_point" or "general". */
    val kind: String = "general",
    /** "normal" or "urgent". */
    val priority: String = "normal",
    val title: String,
    val body: String = "",
    /** The itinerary activity it is about, if any. */
    val activityId: String? = null,
    /** Null when the agency's staff wrote it. */
    val authorName: String? = null,
    /** ISO-8601 with zone. */
    val createdAt: String,
    val editedAt: String? = null,
) {
    val isUrgent: Boolean get() = priority == "urgent"
}
