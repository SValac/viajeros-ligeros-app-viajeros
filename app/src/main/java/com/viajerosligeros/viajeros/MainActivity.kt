package com.viajerosligeros.viajeros

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import com.viajerosligeros.viajeros.push.EXTRA_ANNOUNCEMENT_ID
import com.viajerosligeros.viajeros.theme.ViajerosLigerosTheme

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
            ViajerosLigerosTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MainNavigation(app.tripRepository, app.network.isOnline, openAnnouncements.intValue)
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
