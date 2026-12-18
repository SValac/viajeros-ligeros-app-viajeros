package com.viajerosligeros.viajeros.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
  primary = Sea400, onPrimary = Navy950, primaryContainer = Sea950, onPrimaryContainer = Sea100,
  secondaryContainer = Sea950, onSecondaryContainer = Sea100,
  background = Navy950, onBackground = Navy50, surface = Navy900, onSurface = Navy50,
  surfaceVariant = Navy800, onSurfaceVariant = Navy100, outline = Navy500, error = Color(0xFFF08A3C),
  errorContainer = Ember900, onErrorContainer = Color(0xFFFFD9BF),
)

private val LightColorScheme = lightColorScheme(
  primary = Sea700, onPrimary = Color.White, primaryContainer = Sea50, onPrimaryContainer = Sea800,
  secondaryContainer = Sea50, onSecondaryContainer = Sea800,
  background = Mist, onBackground = Navy900, surface = Color.White, onSurface = Navy900,
  surfaceVariant = Gray100, onSurfaceVariant = Slate500, outline = Slate400, outlineVariant = Line,
  error = Ember700, errorContainer = Ember50, onErrorContainer = Ember900,
)

@Composable
fun ViajerosLigerosTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
