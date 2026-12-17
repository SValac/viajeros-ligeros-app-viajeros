package com.viajerosligeros.viajeros.ui.itinerary

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.viajerosligeros.viajeros.data.model.MapLocation
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.model.TripActivity
import com.viajerosligeros.viajeros.data.sampleTrip
import com.viajerosligeros.viajeros.theme.ViajerosLigerosTheme
import com.viajerosligeros.viajeros.ui.components.ActivityTag
import com.viajerosligeros.viajeros.ui.components.BackTopBar
import com.viajerosligeros.viajeros.ui.components.LucideIcons
import com.viajerosligeros.viajeros.ui.components.clockLabel
import com.viajerosligeros.viajeros.ui.components.dayOf
import com.viajerosligeros.viajeros.ui.components.initialDay
import com.viajerosligeros.viajeros.ui.components.itineraryNow
import com.viajerosligeros.viajeros.ui.components.rememberNowMinute
import com.viajerosligeros.viajeros.ui.components.today
import com.viajerosligeros.viajeros.ui.components.weekdayDay

/** Read only: the coordinator runs the itinerary, the traveler follows it. */
@Composable
fun ItineraryScreen(trip: Trip, onBack: () -> Unit, today: Long = today(), now: Long = rememberNowMinute()) {
    val start = dayOf(trip.travel.startDate)
    val days = trip.activities.map { it.day }.distinct().sorted()
    var selectedDay by rememberSaveable { mutableIntStateOf(initialDay(days, start, today)) }
    Scaffold(topBar = { BackTopBar("Itinerario", onBack, subtitle = trip.travel.label) }) { padding ->
        ItineraryContent(
            trip.activities, days, start, selectedDay, { selectedDay = it }, Modifier.padding(padding),
            todayDay = start?.let { (today - it + 1).toInt() }, now = now,
        )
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
    todayDay: Int? = null,
    now: Long = Long.MIN_VALUE,
) {
    val state = itineraryNow(activities, start, now)
    Column(modifier) {
        if (activities.isEmpty()) {
            Text("La agencia aún no publica el itinerario.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            return
        }
        LazyRow(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(days) { d ->
                val selected = d == selectedDay
                val date = start?.takeIf { selected }?.let { " · ${weekdayDay(it + d - 1)}" }.orEmpty()
                val name = if (d == todayDay) "Hoy" else "Día $d"
                FilterChip(selected = selected, onClick = { onDayChange(d) }, label = { Text("$name$date") })
            }
        }
        val dayActivities = activitiesOfDay(activities, selectedDay)
        // Each day keeps its own scroll; it opens on the current activity, or else the next one.
        key(selectedDay) {
            val focus = dayActivities.indexOfFirst { it.id == (state.current ?: state.next)?.id }.coerceAtLeast(0)
            LazyColumn(
                state = rememberLazyListState(initialFirstVisibleItemIndex = focus),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(dayActivities, key = { it.id }) { a ->
                    val moment = when (a.id) {
                        state.current?.id -> ActivityMoment.Now
                        state.next?.id -> ActivityMoment.Next
                        else -> if (state.isPast(a, start, now)) ActivityMoment.Past else null
                    }
                    ActivityRow(a, moment, state.currentEnd.takeIf { moment == ActivityMoment.Now })
                }
            }
        }
    }
}

/** The day's activities by time; the ones without a time go last. */
internal fun activitiesOfDay(activities: List<TripActivity>, day: Int): List<TripActivity> =
    activities.filter { it.day == day }.sortedWith(compareBy(nullsLast()) { it.time?.takeIf(String::isNotBlank) })

internal enum class ActivityMoment { Past, Now, Next }

@Composable
private fun ActivityRow(a: TripActivity, moment: ActivityMoment?, endsAt: Long?) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val rowModifier = Modifier.fillMaxWidth().then(if (moment == ActivityMoment.Past) Modifier.alpha(0.55f) else Modifier)
    Row(rowModifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val time = a.time?.takeIf { it.isNotBlank() }?.take(5)
        Column(Modifier.width(52.dp).padding(top = 14.dp)) {
            Text(
                time ?: "Sin hora",
                style = MaterialTheme.typography.labelLarge,
                color = if (time != null) MaterialTheme.colorScheme.primary else muted,
            )
            endsAt?.let { Text("a ${clockLabel(it)}", style = MaterialTheme.typography.labelMedium, color = muted) }
        }
        Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = if (moment == ActivityMoment.Now) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                when (moment) {
                    ActivityMoment.Now -> ActivityTag("Ahora", strong = true, Modifier.padding(bottom = 4.dp))
                    ActivityMoment.Next -> ActivityTag("Sigue", strong = false, Modifier.padding(bottom = 4.dp))
                    else -> Unit
                }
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
