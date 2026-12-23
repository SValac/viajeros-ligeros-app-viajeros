package com.viajerosligeros.viajeros.ui.trip

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.viajerosligeros.viajeros.data.TripSync
import com.viajerosligeros.viajeros.data.sampleTrip
import com.viajerosligeros.viajeros.ui.components.dayOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MyTripScreenTest {
    @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<TripSection>()

    private companion object {
        val DAY = dayOf("2026-12-16")!!
    }

    private fun setContent(isOnline: Boolean = true) {
        composeTestRule.setContent {
            // Two days before departure at 10:00, so the screen never depends on the real clock.
            MyTripScreen(
                sampleTrip, onOpenSection = { opened += it }, sync = TripSync(updatedAt = System.currentTimeMillis()),
                isOnline = isOnline, today = DAY, now = DAY * 24 * 60 + 10 * 60,
            )
        }
    }

    @Test
    fun showsTheTravelersPlace() {
        setContent()
        composeTestRule.onNodeWithText("Sale en 2 días · 3 días de viaje").assertExists()
        composeTestRule.onNodeWithText("14").assertExists()
        composeTestRule.onNodeWithText("Hola, Ana López").assertExists()
        composeTestRule.onNodeWithText("Representante de tu grupo").assertExists()
        composeTestRule.onNodeWithText("Plaza Principal, Colima").assertExists()
        composeTestRule.onNodeWithText("Cómo llegar").assertExists()
        composeTestRule.onNodeWithText("Irizar i8").assertExists()
    }

    @Test
    fun theUpdateTimeShowsOnlyOffline() {
        setContent(isOnline = false)
        composeTestRule.onNodeWithText("actualizado hace", substring = true).assertExists()
    }

    @Test
    fun onlineThereIsNoUpdateTime() {
        setContent()
        composeTestRule.onNodeWithText("actualizado", substring = true, ignoreCase = true).assertDoesNotExist()
    }

    @Test
    fun beforeTheTripTheFirstActivityIsNext() {
        setContent()
        composeTestRule.onNodeWithText("Primera actividad").performScrollTo().assertExists()
        composeTestRule.onNodeWithText("SIGUE").assertExists()
        composeTestRule.onNodeWithText("Salida de la terminal").assertExists()
        composeTestRule.onNodeWithText("Primera actividad").performClick()
        assertEquals(listOf(TripSection.Itinerary), opened)
    }

    @Test
    fun tilesOpenTheirSections() {
        setContent()
        composeTestRule.onNodeWithText("Qué incluye").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Galería").performScrollTo().performClick()
        assertEquals(listOf(TripSection.Included, TripSection.Gallery), opened)
    }
}
