package com.viajerosligeros.viajeros

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Access : NavKey

@Serializable
data object MyTrip : NavKey

@Serializable
data object Itinerary : NavKey

/** The itinerary opened from a notice, on the activity it is about. */
@Serializable
data class ItineraryAt(val activityId: String) : NavKey

@Serializable
data object Announcements : NavKey

/** Explains the notifications before Android asks for the permission (Android 13+). */
@Serializable
data object NotificationsPermission : NavKey

@Serializable
data object Included : NavKey

@Serializable
data object Gallery : NavKey

@Serializable
data class PhotoViewer(val index: Int) : NavKey

@Serializable
data object NewCode : NavKey
