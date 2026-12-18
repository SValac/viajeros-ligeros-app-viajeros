package com.viajerosligeros.viajeros

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.viajerosligeros.viajeros.push.EXTRA_ANNOUNCEMENT_ID
import com.viajerosligeros.viajeros.theme.ThemePreference
import com.viajerosligeros.viajeros.theme.ViajerosLigerosTheme

// The scrims enableEdgeToEdge uses by default for the 3-button navigation bar.
private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

class MainActivity : ComponentActivity() {
    /** Grows by one per tapped notification; the navigation then opens "Avisos". */
    private val openAnnouncements = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // On a recreation (rotation) the same intent comes back: it was handled already.
        if (savedInstanceState == null) handle(intent)
        val app = application as ViajerosApp
        setContent {
            var chosen by remember { mutableStateOf(ThemePreference.load(this)) }
            val dark = chosen ?: isSystemInDarkTheme()
            // The system bars follow the app's theme, not the phone's, so their icons stay readable.
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark },
                )
                onDispose {}
            }
            ViajerosLigerosTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MainNavigation(
                        app.tripRepository, app.network.isOnline, openAnnouncements.intValue,
                        isDark = dark,
                        onToggleTheme = { chosen = !dark; ThemePreference.save(this, !dark) },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        if (intent?.hasExtra(EXTRA_ANNOUNCEMENT_ID) == true) openAnnouncements.intValue++
    }
}
