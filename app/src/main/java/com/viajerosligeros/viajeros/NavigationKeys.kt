package com.viajerosligeros.viajeros

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Access : NavKey

@Serializable
data object MyTrip : NavKey

@Serializable
data object Itinerary : NavKey

@Serializable
data object Included : NavKey

@Serializable
data object Gallery : NavKey

@Serializable
data class PhotoViewer(val index: Int) : NavKey

@Serializable
data object NewCode : NavKey
