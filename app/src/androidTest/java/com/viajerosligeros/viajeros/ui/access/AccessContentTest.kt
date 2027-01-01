package com.viajerosligeros.viajeros.ui.access

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
    fun legalLinks_openTheirPages() {
        val opened = mutableListOf<String>()
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) { opened += uri }
        }
        composeTestRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) { AccessContent(AccessUiState(), {}, {}, {}) }
        }
        composeTestRule.onNodeWithText("Aviso de privacidad").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Términos de servicio").performScrollTo().performClick()
        assertEquals(listOf("https://viajeros-ligeros.app/privacidad", "https://viajeros-ligeros.app/terminos"), opened)
    }

    @Test
    fun error_isShown() {
        setContent(AccessUiState(phone = "3125550148", code = "MX4K7Q", error = "El teléfono o el código no son correctos."))
        composeTestRule.onNodeWithText("El teléfono o el código no son correctos.").assertExists()
    }
}
