package com.viajerosligeros.viajeros.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.viajerosligeros.viajeros.data.model.TripActivity
import kotlinx.coroutines.delay
import java.util.Calendar

/*
 * Where the trip is right now. Times are wall-clock minutes (day number * 1440 + minutes of the day), the same plain
 * days as TripDates, so the phone's time zone never shifts an activity.
 */

private const val DAY_MIN = 24 * 60L

/** Minutes of the day of an "HH:mm" value; null when it does not parse. */
internal fun minutesOfDay(hhmm: String?): Int? {
    val parts = hhmm?.trim()?.take(5)?.split(":") ?: return null
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
    return if (h in 0..23 && m in 0..59) h * 60 + m else null
}

/** Now on the phone's own clock, as wall-clock minutes. */
fun nowMinute(): Long {
    val local = Calendar.getInstance()
    return today() * DAY_MIN + local.get(Calendar.HOUR_OF_DAY) * 60 + local.get(Calendar.MINUTE)
}

/** [nowMinute], updated when the minute changes. */
@Composable
fun rememberNowMinute(): Long {
    val now = remember { mutableLongStateOf(nowMinute()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay((60 - Calendar.getInstance().get(Calendar.SECOND)) * 1000L)
            now.longValue = nowMinute()
        }
    }
    return now.longValue
}

/**
 * Current activity: the last one that has started, until its end time or, without one, until the next starts.
 * Next: the first that has not started, on any day. Activities without a time are left out of both.
 */
data class ItineraryNow(
    val current: TripActivity? = null,
    val currentEnd: Long? = null,
    val next: TripActivity? = null,
    val nextStart: Long? = null,
) {
    val isEmpty: Boolean get() = current == null && next == null

    /** Started and not current: shown dimmed. */
    fun isPast(a: TripActivity, start: Long?, now: Long): Boolean =
        a.id != current?.id && (startMinute(a, start) ?: Long.MAX_VALUE) <= now
}

/** Wall-clock minute an activity starts; null without trip start or time. */
internal fun startMinute(a: TripActivity, start: Long?): Long? {
    val minutes = minutesOfDay(a.time) ?: return null
    return ((start ?: return null) + a.day - 1) * DAY_MIN + minutes
}

/** End minute; an end before the start means it ends after midnight. */
private fun endMinute(a: TripActivity, begins: Long): Long? {
    val minutes = minutesOfDay(a.endTime) ?: return null
    val sameDay = begins - begins.mod(DAY_MIN) + minutes
    return if (sameDay > begins) sameDay else sameDay + DAY_MIN
}

fun itineraryNow(activities: List<TripActivity>, start: Long?, now: Long): ItineraryNow {
    val timed = activities.mapNotNull { a -> startMinute(a, start)?.let { a to it } }.sortedBy { it.second }
    val started = timed.lastOrNull { it.second <= now }
    val upcoming = timed.firstOrNull { it.second > now }
    val end = started?.let { endMinute(it.first, it.second) }
    val current = started?.takeIf { end == null || now < end }
    return ItineraryNow(current?.first, end.takeIf { current != null }, upcoming?.first, upcoming?.second)
}

/** "En 45 min", "En 2 h", "En 2 h 10 min"; null past 12 hours, where the date says more. */
fun untilLabel(now: Long, at: Long): String? {
    val left = at - now
    if (left <= 0 || left > 12 * 60) return null
    val h = left / 60
    val m = left % 60
    return when {
        h == 0L -> "En $m min"
        m == 0L -> "En $h h"
        else -> "En $h h $m min"
    }
}

/** "HH:mm" of a wall-clock minute. */
fun clockLabel(minute: Long): String = minute.mod(DAY_MIN).let { "%02d:%02d".format(it / 60, it % 60) }

/** The "Ahora" and "Sigue" tags of the itinerary. */
@Composable
fun ActivityTag(text: String, strong: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
        color = if (strong) colors.onPrimary else colors.onPrimaryContainer,
        modifier = modifier
            .background(if (strong) colors.primary else colors.primaryContainer, RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}
