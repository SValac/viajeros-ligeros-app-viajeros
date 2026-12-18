package com.viajerosligeros.viajeros.ui.announcements

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.viajerosligeros.viajeros.data.TripSync
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.model.TripActivity
import com.viajerosligeros.viajeros.data.model.TripAnnouncement
import com.viajerosligeros.viajeros.data.sampleTrip
import com.viajerosligeros.viajeros.theme.ViajerosLigerosTheme
import com.viajerosligeros.viajeros.ui.components.BackTopBar
import com.viajerosligeros.viajeros.ui.components.LucideIcons
import com.viajerosligeros.viajeros.ui.components.clockOfInstant
import com.viajerosligeros.viajeros.ui.components.epochMsOf
import com.viajerosligeros.viajeros.ui.components.rememberNowMinute
import java.util.TimeZone
import com.viajerosligeros.viajeros.ui.components.OfflineBanner

/** The coordinator's notices, newest first. Opening the screen marks them all as seen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnouncementsScreen(
    trip: Trip,
    seenAt: Long?,
    onSeen: () -> Unit,
    onBack: () -> Unit,
    onOpenActivity: (String) -> Unit,
    sync: TripSync = TripSync(),
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    isOnline: Boolean = true,
    nowMs: Long = rememberNowMinute().let { remember(it) { System.currentTimeMillis() } },
) {
    // The dots show what was new when the screen opened, even after marking it seen.
    val seenAtOpen by rememberSaveable { mutableStateOf(seenAt) }
    LaunchedEffect(trip.announcements) { onSeen() }
    val zone = remember(trip.travel.timeZone) { tripZone(trip.travel) }
    val subtitle = sync.updatedAt?.let { "Actualizado ${clockOfInstant(it)}" }
    Scaffold(topBar = { BackTopBar("Avisos", onBack, subtitle = subtitle) }) { padding ->
        Column(Modifier.padding(padding)) {
            if (!isOnline) OfflineBanner(sync.updatedAt, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
            PullToRefreshBox(isRefreshing, onRefresh, Modifier.weight(1f).fillMaxSize()) {
                if (trip.announcements.isEmpty()) {
                    EmptyAnnouncements()
                } else {
                    val activities = remember(trip.activities) { trip.activities.associateBy { it.id } }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(trip.announcements, key = { it.id }) { a ->
                            AnnouncementCard(
                                a, isNew(a, seenAtOpen), zone, nowMs,
                                activity = a.activityId?.let(activities::get), onOpenActivity = onOpenActivity,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementCard(
    a: TripAnnouncement,
    isNew: Boolean,
    zone: TimeZone,
    nowMs: Long,
    activity: TripActivity?,
    onOpenActivity: (String) -> Unit,
) {
    val urgent = urgentColors()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (a.isUrgent) BorderStroke(1.5.dp, urgent.border) else null,
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = if (activity != null) 2.dp else 14.dp)) {
            KindBadge(a, isNew)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (a.isUrgent) {
                        Text(
                            "Urgente", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = urgent.onAccent,
                            modifier = Modifier.background(urgent.accent, RoundedCornerShape(999.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Text(kindLabel(a.kind), style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.weight(1f))
                    if (isNew) Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape).semantics { contentDescription = "Nuevo" })
                    noticeTime(a.createdAt, zone, nowMs)?.let {
                        Text(
                            it, style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (isNew) FontWeight.SemiBold else null),
                            color = if (isNew) MaterialTheme.colorScheme.onSurface else muted,
                        )
                    }
                }
                Text(
                    a.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (isNew) FontWeight.Bold else FontWeight.SemiBold),
                    modifier = Modifier.padding(top = 6.dp),
                )
                if (a.body.isNotBlank()) {
                    Text(a.body, style = MaterialTheme.typography.bodyMedium, color = muted, modifier = Modifier.padding(top = 4.dp))
                }
                val edited = noticeTime(a.editedAt, zone, nowMs)?.let { "editado ${it.replaceFirstChar(Char::lowercase)}" }
                Text(
                    listOfNotNull(authorLine(a), edited).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.padding(top = 8.dp),
                )
                activity?.let {
                    TextButton(onClick = { onOpenActivity(it.id) }, modifier = Modifier.offset(x = (-12).dp)) {
                        Text("${it.title} · ver en el itinerario", modifier = Modifier.weight(1f, fill = false))
                        Icon(LucideIcons.ChevronRight, null, Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAnnouncements() {
    // Scrollable so pull to refresh works on the empty screen too.
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.padding(top = 120.dp).size(72.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(LucideIcons.Megaphone, null, Modifier.size(34.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text("Todavía no hay avisos", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        Text(
            "Aquí verás los cambios de horario, puntos de reunión y avisos de tu coordinador durante el viaje.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp).widthIn(max = 290.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AnnouncementsPreview() {
    val now = epochMsOf("2026-12-18T12:00:00-06:00")!!
    ViajerosLigerosTheme { AnnouncementsScreen(sampleTrip, seenAt = null, onSeen = {}, onBack = {}, onOpenActivity = {}, nowMs = now) }
}
