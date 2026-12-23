package com.viajerosligeros.viajeros.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.viajerosligeros.viajeros.data.model.MapLocation

private const val GOOGLE_MAPS = "com.google.android.apps.maps"

/** Opens the point straight in Google Maps; without it installed, the same link opens in the browser. */
private fun openInGoogleMaps(context: Context, location: MapLocation) {
    val view = Intent(Intent.ACTION_VIEW, location.mapsUrl.toUri())
    try {
        context.startActivity(Intent(view).setPackage(GOOGLE_MAPS))
    } catch (_: ActivityNotFoundException) {
        context.startActivity(view)
    }
}

@Composable
fun MapsButton(location: MapLocation, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    TextButton({ openInGoogleMaps(context, location) }, modifier) {
        Icon(LucideIcons.MapPin, null, Modifier.padding(end = 6.dp).size(20.dp))
        Text("Cómo llegar")
    }
}
