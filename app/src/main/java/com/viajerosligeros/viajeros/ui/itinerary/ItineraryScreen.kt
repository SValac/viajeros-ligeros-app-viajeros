package com.viajerosligeros.viajeros.ui.itinerary

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.viajerosligeros.viajeros.data.model.MapLocation
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.model.TripActivity
import com.viajerosligeros.viajeros.data.sampleTrip
import com.viajerosligeros.viajeros.theme.ViajerosLigerosTheme
import com.viajerosligeros.viajeros.ui.components.BackTopBar
import com.viajerosligeros.viajeros.ui.components.LucideIcons
import com.viajerosligeros.viajeros.ui.components.dayOf
import com.viajerosligeros.viajeros.ui.components.initialDay
import com.viajerosligeros.viajeros.ui.components.today
import com.viajerosligeros.viajeros.ui.components.weekdayDay

/** Read only: the coordinator runs the itinerary, the traveler follows it. */
@Composable
fun ItineraryScreen(trip: Trip, onBack: () -> Unit, today: Long = today()) {
    val start = dayOf(trip.travel.startDate)
    val days = trip.activities.map { it.day }.distinct().sorted()
    var selectedDay by rememberSaveable { mutableIntStateOf(initialDay(days, start, today)) }
    Scaffold(topBar = { BackTopBar("Itinerario", onBack, subtitle = trip.travel.label) }) { padding ->
        ItineraryContent(trip.activities, days, start, selectedDay, { selectedDay = it }, Modifier.padding(padding))
    }
}

@Composable
internal fun ItineraryContent(
    activities: List<TripActivity>,
    days: List<Int>,
    start: Long?,
    selectedDay: Int,
    onDayChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        if (activities.isEmpty()) {
            Text("La agencia aún no publica el itinerario.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            return
        }
        LazyRow(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(days) { d ->
                val selected = d == selectedDay
                val date = start?.takeIf { selected }?.let { " · ${weekdayDay(it + d - 1)}" }.orEmpty()
                FilterChip(selected = selected, onClick = { onDayChange(d) }, label = { Text("Día $d$date") })
            }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(activitiesOfDay(activities, selectedDay), key = { it.id }) { ActivityRow(it) }
        }
    }
}

/** The day's activities by time; the ones without a time go last. */
internal fun activitiesOfDay(activities: List<TripActivity>, day: Int): List<TripActivity> =
    activities.filter { it.day == day }.sortedWith(compareBy(nullsLast()) { it.time?.takeIf(String::isNotBlank) })

@Composable
private fun ActivityRow(a: TripActivity) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val time = a.time?.takeIf { it.isNotBlank() }?.take(5)
        Text(
            time ?: "Sin hora",
            Modifier.width(52.dp).padding(top = 14.dp),
            style = MaterialTheme.typography.labelLarge,
            color = if (time != null) MaterialTheme.colorScheme.primary else muted,
        )
        Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(a.title, style = MaterialTheme.typography.titleMedium)
                a.location?.takeIf { it.isNotBlank() }?.let {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(LucideIcons.MapPin, contentDescription = null, tint = muted, modifier = Modifier.size(14.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = muted)
                    }
                }
                a.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                }
                a.mapLocation?.let { MapsButton(it, Modifier.offset(x = (-12).dp)) }
            }
        }
    }
}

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
private fun MapsButton(location: MapLocation, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    TextButton({ openInGoogleMaps(context, location) }, modifier) {
        Icon(LucideIcons.MapPin, null, Modifier.padding(end = 6.dp).size(20.dp))
        Text("Cómo llegar")
    }
}

@Preview(showBackground = true)
@Composable
private fun ItineraryPreview() {
    ViajerosLigerosTheme { ItineraryScreen(sampleTrip, onBack = {}) }
}
