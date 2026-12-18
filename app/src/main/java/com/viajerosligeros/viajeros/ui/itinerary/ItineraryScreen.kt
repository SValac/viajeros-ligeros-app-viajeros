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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import com.viajerosligeros.viajeros.data.TripSync
import com.viajerosligeros.viajeros.data.model.MapLocation
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.model.TripActivity
import com.viajerosligeros.viajeros.data.sampleTrip
import com.viajerosligeros.viajeros.theme.ViajerosLigerosTheme
import com.viajerosligeros.viajeros.ui.components.ActivityTag
import com.viajerosligeros.viajeros.ui.components.BackTopBar
import com.viajerosligeros.viajeros.ui.components.LucideIcons
import com.viajerosligeros.viajeros.ui.components.clockLabel
import com.viajerosligeros.viajeros.ui.components.clockOfInstant
import com.viajerosligeros.viajeros.ui.components.dayOf
import com.viajerosligeros.viajeros.ui.components.initialDay
import com.viajerosligeros.viajeros.ui.components.itineraryNow
import com.viajerosligeros.viajeros.ui.components.markMinute
import com.viajerosligeros.viajeros.ui.components.rememberNowMinute
import com.viajerosligeros.viajeros.ui.components.today
import com.viajerosligeros.viajeros.ui.components.weekdayDay
import com.viajerosligeros.viajeros.ui.components.OfflineBanner

/** Read only: the coordinator runs the itinerary, the traveler follows it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItineraryScreen(
    trip: Trip,
    onBack: () -> Unit,
    sync: TripSync = TripSync(),
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    isOnline: Boolean = true,
    today: Long = today(),
    now: Long = rememberNowMinute(),
    /** Opens on this activity (a notice links to it) instead of today's. */
    focusActivityId: String? = null,
) {
    val start = dayOf(trip.travel.startDate)
    val days = trip.activities.map { it.day }.distinct().sorted()
    val focusDay = trip.activities.firstOrNull { it.id == focusActivityId }?.day
    var selectedDay by rememberSaveable { mutableIntStateOf(focusDay ?: initialDay(days, start, today)) }
    val subtitle = listOfNotNull(trip.travel.label, sync.updatedAt?.let { "actualizado ${clockOfInstant(it)}" }).joinToString(" · ")
    Scaffold(topBar = { BackTopBar("Itinerario", onBack, subtitle = subtitle) }) { padding ->
        Column(Modifier.padding(padding)) {
            if (!isOnline) OfflineBanner(sync.updatedAt, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
            PullToRefreshBox(isRefreshing, onRefresh, Modifier.weight(1f)) {
                ItineraryContent(
                    trip.activities, days, start, selectedDay, { selectedDay = it },
                    todayDay = start?.let { (today - it + 1).toInt() }, now = now, focusActivityId = focusActivityId,
                )
            }
        }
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
    focusActivityId: String? = null,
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
            val focusId = focusActivityId?.takeIf { id -> dayActivities.any { it.id == id } } ?: (state.current ?: state.next)?.id
            val focus = dayActivities.indexOfFirst { it.id == focusId }.coerceAtLeast(0)
            LazyColumn(
                state = rememberLazyListState(initialFirstVisibleItemIndex = focus),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(dayActivities, key = { it.id }) { a ->
                    val moment = when (a.id) {
                        state.current?.id -> ActivityMoment.Now
                        state.next?.id -> ActivityMoment.Next
                        else -> if (state.isPast(a)) ActivityMoment.Past else null
                    }
                    val isNow = moment == ActivityMoment.Now
                    ActivityRow(
                        a, moment,
                        startedAt = state.currentStart.takeIf { isNow && state.byCoordinator },
                        endsAt = state.currentEnd.takeIf { isNow },
                        finishedAt = markMinute(a.finishedAt),
                    )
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
private fun ActivityRow(a: TripActivity, moment: ActivityMoment?, startedAt: Long?, endsAt: Long?, finishedAt: Long?) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val rowModifier = Modifier.fillMaxWidth().then(if (moment == ActivityMoment.Past) Modifier.alpha(0.55f) else Modifier)
    Row(rowModifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Once the coordinator starts it, the real start replaces the planned one.
        val time = startedAt?.let(::clockLabel) ?: a.time?.takeIf { it.isNotBlank() }?.take(5)
        Column(Modifier.width(52.dp).padding(top = 14.dp)) {
            Text(
                time ?: "Sin hora",
                style = MaterialTheme.typography.labelLarge,
                color = if (time != null) MaterialTheme.colorScheme.primary else muted,
            )
            when {
                startedAt != null -> Text("inició", style = MaterialTheme.typography.labelMedium, color = muted)
                endsAt != null -> Text("a ${clockLabel(endsAt)}", style = MaterialTheme.typography.labelMedium, color = muted)
            }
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
                    else -> finishedAt?.let {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(LucideIcons.Check, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                "Terminó ${clockLabel(it)}", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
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
