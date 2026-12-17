package com.viajerosligeros.viajeros.ui.trip

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.viajerosligeros.viajeros.data.sampleTrip
import com.viajerosligeros.viajeros.ui.components.dayOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MyTripScreenTest {
    @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<TripSection>()

    private fun setContent() {
        composeTestRule.setContent { MyTripScreen(sampleTrip, onOpenSection = { opened += it }, today = dayOf("2026-12-16")!!) }
    }

    @Test
    fun showsTheTravelersPlace() {
        setContent()
        composeTestRule.onNodeWithText("Sale en 2 días · 3 días de viaje").assertExists()
        composeTestRule.onNodeWithText("14").assertExists()
        composeTestRule.onNodeWithText("Hola, Ana López").assertExists()
        composeTestRule.onNodeWithText("Representante de tu grupo").assertExists()
        composeTestRule.onNodeWithText("Plaza Principal, Colima").assertExists()
        composeTestRule.onNodeWithText("Irizar i8").assertExists()
    }

    @Test
    fun tilesOpenTheirSections() {
        setContent()
        composeTestRule.onNodeWithText("Qué incluye").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Fotos").performScrollTo().performClick()
        assertEquals(listOf(TripSection.Included, TripSection.Gallery), opened)
    }
}
