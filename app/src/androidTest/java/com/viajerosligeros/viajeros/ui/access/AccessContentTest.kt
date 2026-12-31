package com.viajerosligeros.viajeros.ui.access

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AccessContentTest {
    @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private var submitted = 0

    private fun setContent(state: AccessUiState) {
        composeTestRule.setContent { AccessContent(state, {}, {}, { submitted++ }) }
    }

    @Test
    fun emptyForm_cannotSubmit() {
        setContent(AccessUiState())
        composeTestRule.onNodeWithText("Ver mi viaje").assertIsNotEnabled()
    }

    @Test
    fun filledForm_submits() {
        setContent(AccessUiState(phone = "3125550148", code = "MX4K7Q"))
        composeTestRule.onNodeWithText("Ver mi viaje").assertIsEnabled().performClick()
        assertEquals(1, submitted)
    }

    @Test
    fun privacyNotice_isOffered() {
        setContent(AccessUiState())
        composeTestRule.onNodeWithText("Aviso de privacidad").assertExists()
    }

    @Test
    fun error_isShown() {
        setContent(AccessUiState(phone = "3125550148", code = "MX4K7Q", error = "El teléfono o el código no son correctos."))
        composeTestRule.onNodeWithText("El teléfono o el código no son correctos.").assertExists()
    }
}
