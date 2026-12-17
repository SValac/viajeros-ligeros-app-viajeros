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
import java.util.TimeZone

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
 * Current and next activity. The coordinator's marks decide: "now" is the one they started and have not finished,
 * "next" the first one left that they have not started. Times move during a trip, so a finished activity moves the
 * traveler on even if the schedule says otherwise. Until the coordinator marks anything, the schedule decides: the
 * last activity that has started is current, until its end time or until the next starts. Activities without a time
 * only count once the coordinator marks them.
 */
data class ItineraryNow(
    val current: TripActivity? = null,
    /** When the current one started: the coordinator's mark, or else its planned time. */
    val currentStart: Long? = null,
    val currentEnd: Long? = null,
    val next: TripActivity? = null,
    /** Planned start of the next one. */
    val nextStart: Long? = null,
    val byCoordinator: Boolean = false,
    val pastIds: Set<String> = emptySet(),
) {
    val isEmpty: Boolean get() = current == null && next == null

    /** Done or left behind: shown dimmed. */
    fun isPast(a: TripActivity): Boolean = a.id in pastIds
}

/** Wall-clock minute an activity is planned to start; null without trip start or time. */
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

fun itineraryNow(
    activities: List<TripActivity>,
    start: Long?,
    now: Long,
    zone: TimeZone = TimeZone.getDefault(),
): ItineraryNow =
    if (activities.any { it.startedAt != null || it.finishedAt != null }) byCoordinator(activities, start, zone)
    else bySchedule(activities, start, now)

private fun byCoordinator(activities: List<TripActivity>, start: Long?, zone: TimeZone): ItineraryNow {
    val ordered = activities.sortedWith(compareBy<TripActivity> { it.day }.thenBy(nullsLast()) { minutesOfDay(it.time) })
    val current = ordered.filter { it.startedAt != null && it.finishedAt == null }
        .maxByOrNull { markMinute(it.startedAt, zone) ?: Long.MIN_VALUE }
    val next = ordered.firstOrNull { it.finishedAt == null && it.startedAt == null && it.id != current?.id }
    // Everything before the current (or next) one is behind, marked or not; with neither left, the whole trip is.
    val anchor = ordered.indexOf(current ?: next).takeIf { it >= 0 } ?: ordered.size
    val past = ordered.filterIndexed { i, a -> i < anchor || a.finishedAt != null }.map { it.id }.toSet() - setOfNotNull(current?.id)
    return ItineraryNow(
        current = current,
        currentStart = current?.let { markMinute(it.startedAt, zone) ?: startMinute(it, start) },
        next = next,
        nextStart = next?.let { startMinute(it, start) },
        byCoordinator = true,
        pastIds = past,
    )
}

private fun bySchedule(activities: List<TripActivity>, start: Long?, now: Long): ItineraryNow {
    val timed = activities.mapNotNull { a -> startMinute(a, start)?.let { a to it } }.sortedBy { it.second }
    val started = timed.lastOrNull { it.second <= now }
    val upcoming = timed.firstOrNull { it.second > now }
    val end = started?.let { endMinute(it.first, it.second) }
    val current = started?.takeIf { end == null || now < end }
    val past = timed.filter { it.second <= now && it.first.id != current?.first?.id }.map { it.first.id }.toSet()
    return ItineraryNow(current?.first, current?.second, end.takeIf { current != null }, upcoming?.first, upcoming?.second, pastIds = past)
}

private val ISO = Regex("""(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})(?::(\d{2})(?:\.\d+)?)?(Z|[+-]\d{2}(?::?\d{2})?)?""")

/** An ISO-8601 instant (as Postgres sends timestamptz) in epoch milliseconds; without a zone it is UTC. Null when it does not parse. */
fun epochMsOf(iso: String?): Long? {
    val m = ISO.matchEntire(iso?.trim() ?: return null) ?: return null
    val (y, mo, d, h, mi) = m.destructured
    val sec = m.groupValues[6].toIntOrNull() ?: 0
    val offset = m.groupValues[7].let { z ->
        if (z.isEmpty() || z == "Z") 0
        else {
            val digits = z.drop(1).replace(":", "")
            val minutes = digits.take(2).toInt() * 60 + (digits.drop(2).toIntOrNull() ?: 0)
            if (z[0] == '-') -minutes else minutes
        }
    }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(y.toInt(), mo.toInt() - 1, d.toInt(), h.toInt(), mi.toInt(), sec)
    }.timeInMillis - offset * 60_000L
}

/** An instant as a wall-clock minute in [zone]. */
fun wallMinute(epochMs: Long, zone: TimeZone = TimeZone.getDefault()): Long {
    val local = Calendar.getInstance(zone).apply { timeInMillis = epochMs }
    val day = dayOf("%04d-%02d-%02d".format(local.get(Calendar.YEAR), local.get(Calendar.MONTH) + 1, local.get(Calendar.DAY_OF_MONTH)))!!
    return day * DAY_MIN + local.get(Calendar.HOUR_OF_DAY) * 60 + local.get(Calendar.MINUTE)
}

/** A coordinator mark as a wall-clock minute in [zone], the phone's own; null when it does not parse. */
internal fun markMinute(iso: String?, zone: TimeZone = TimeZone.getDefault()): Long? = epochMsOf(iso)?.let { wallMinute(it, zone) }

/** Local "HH:mm" of an epoch-milliseconds instant, for "Actualizado 21:40". */
fun clockOfInstant(epochMs: Long): String =
    Calendar.getInstance().apply { timeInMillis = epochMs }.let { "%02d:%02d".format(it.get(Calendar.HOUR_OF_DAY), it.get(Calendar.MINUTE)) }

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
