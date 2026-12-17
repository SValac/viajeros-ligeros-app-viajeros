package com.viajerosligeros.viajeros.ui.announcements

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.viajerosligeros.viajeros.data.model.TripAnnouncement
import com.viajerosligeros.viajeros.data.model.TripTravel
import com.viajerosligeros.viajeros.theme.Red300
import com.viajerosligeros.viajeros.theme.Red50
import com.viajerosligeros.viajeros.theme.Red500
import com.viajerosligeros.viajeros.theme.Red600
import com.viajerosligeros.viajeros.theme.Red700
import com.viajerosligeros.viajeros.theme.Red950
import com.viajerosligeros.viajeros.ui.components.LucideIcons
import com.viajerosligeros.viajeros.ui.components.clockLabel
import com.viajerosligeros.viajeros.ui.components.epochMsOf
import com.viajerosligeros.viajeros.ui.components.wallMinute
import com.viajerosligeros.viajeros.ui.components.weekdayDate
import java.util.TimeZone

/*
 * The coordinator's notices: what counts as new, the urgent banner of "Mi viaje" and how their times read.
 */

private const val DAY_MIN = 24 * 60L
private const val URGENT_BANNER_MS = 2 * 60 * 60 * 1000L

/** The trip's own zone, so "13:30" means the same for everyone on the bus; the phone's for older saved trips. */
fun tripZone(travel: TripTravel): TimeZone {
    val id = travel.timeZone?.trim()?.takeIf { it.isNotEmpty() } ?: return TimeZone.getDefault()
    // An unknown id gives GMT; then the phone's zone is the better guess.
    return TimeZone.getTimeZone(id).takeIf { it.id == id } ?: TimeZone.getDefault()
}

/** Sent after the newest notice the traveler has seen; everything is new before opening "Avisos" once. */
fun isNew(a: TripAnnouncement, seenAt: Long?): Boolean {
    val created = epochMsOf(a.createdAt) ?: return false
    return seenAt == null || created > seenAt
}

fun unreadCount(announcements: List<TripAnnouncement>, seenAt: Long?): Int = announcements.count { isNew(it, seenAt) }

/** Newest urgent notice not seen yet and sent in the last 2 hours: it shows on top of "Mi viaje". */
fun urgentBanner(announcements: List<TripAnnouncement>, seenAt: Long?, nowMs: Long): TripAnnouncement? =
    announcements.firstOrNull { a ->
        a.isUrgent && isNew(a, seenAt) && (epochMsOf(a.createdAt) ?: Long.MIN_VALUE) >= nowMs - URGENT_BANNER_MS
    }

/** "11:50" today, "Ayer 20:40", otherwise "mié 16 dic 12:00", in [zone]; null when [iso] does not parse. */
fun noticeTime(iso: String?, zone: TimeZone, nowMs: Long): String? {
    val at = wallMinute(epochMsOf(iso) ?: return null, zone)
    val day = at.floorDiv(DAY_MIN)
    return when (wallMinute(nowMs, zone).floorDiv(DAY_MIN) - day) {
        0L -> clockLabel(at)
        1L -> "Ayer ${clockLabel(at)}"
        else -> "${weekdayDate(day)} ${clockLabel(at)}"
    }
}

/** "Carlos Méndez · coordinador", or the agency when its staff wrote it. */
fun authorLine(a: TripAnnouncement): String = a.authorName?.takeIf { it.isNotBlank() }?.let { "$it · coordinador" } ?: "Viajeros Ligeros"

fun kindLabel(kind: String): String = when (kind) {
    "schedule_change" -> "Cambio de horario"
    "meeting_point" -> "Punto de reunión"
    else -> "Aviso general"
}

fun kindIcon(kind: String): ImageVector = when (kind) {
    "schedule_change" -> LucideIcons.Clock
    "meeting_point" -> LucideIcons.MapPin
    else -> LucideIcons.Megaphone
}

/** Red of urgent notices, lighter on the dark theme. */
data class UrgentColors(val accent: Color, val border: Color, val container: Color, val onAccent: Color)

@Composable
fun urgentColors(): UrgentColors =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) UrgentColors(Red300, Red500, Red950, Red950)
    else UrgentColors(Red700, Red600, Red50, Color.White)

/** The notice's kind icon in a rounded square: red when urgent, sea when new, grey once seen. */
@Composable
fun KindBadge(a: TripAnnouncement, isNew: Boolean, modifier: Modifier = Modifier) {
    val urgent = urgentColors()
    val scheme = MaterialTheme.colorScheme
    val (background, tint) = when {
        a.isUrgent -> urgent.container to urgent.accent
        isNew -> scheme.primaryContainer to scheme.primary
        // The dark scheme has no surfaceVariant of its own, so the grey comes from the text colour.
        else -> scheme.onSurfaceVariant.copy(alpha = 0.12f) to scheme.onSurfaceVariant
    }
    Box(modifier.size(36.dp).background(background, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
        Icon(kindIcon(a.kind), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}
