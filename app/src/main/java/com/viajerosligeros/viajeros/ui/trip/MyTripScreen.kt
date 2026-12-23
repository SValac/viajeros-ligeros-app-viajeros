package com.viajerosligeros.viajeros.ui.trip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.viajerosligeros.viajeros.data.TripSync
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.model.TripActivity
import com.viajerosligeros.viajeros.data.model.TripAnnouncement
import com.viajerosligeros.viajeros.data.model.TripTravel
import com.viajerosligeros.viajeros.data.sampleTrip
import com.viajerosligeros.viajeros.theme.Navy900
import com.viajerosligeros.viajeros.theme.Navy950
import com.viajerosligeros.viajeros.theme.Sea100
import com.viajerosligeros.viajeros.theme.ViajerosLigerosTheme
import com.viajerosligeros.viajeros.ui.announcements.noticeTime
import com.viajerosligeros.viajeros.ui.announcements.tripZone
import com.viajerosligeros.viajeros.ui.announcements.unreadCount
import com.viajerosligeros.viajeros.ui.announcements.urgentBanner
import com.viajerosligeros.viajeros.ui.announcements.urgentColors
import com.viajerosligeros.viajeros.ui.components.ActivityTag
import com.viajerosligeros.viajeros.ui.components.LightStatusBarIcons
import com.viajerosligeros.viajeros.ui.components.LucideIcons
import com.viajerosligeros.viajeros.ui.components.MapsButton
import com.viajerosligeros.viajeros.ui.components.TravelCover
import com.viajerosligeros.viajeros.ui.components.clockLabel
import com.viajerosligeros.viajeros.ui.components.clockOfInstant
import com.viajerosligeros.viajeros.ui.components.count
import com.viajerosligeros.viajeros.ui.components.dayOf
import com.viajerosligeros.viajeros.ui.components.daysLabel
import com.viajerosligeros.viajeros.ui.components.departureLabel
import com.viajerosligeros.viajeros.ui.components.itineraryNow
import com.viajerosligeros.viajeros.ui.components.rememberNowMinute
import com.viajerosligeros.viajeros.ui.components.today
import com.viajerosligeros.viajeros.ui.components.tripDays
import com.viajerosligeros.viajeros.ui.components.untilLabel
import com.viajerosligeros.viajeros.ui.components.weekdayDate
import com.viajerosligeros.viajeros.ui.components.OfflineBanner

enum class TripSection(val title: String) { Itinerary("Itinerario"), Included("Qué incluye"), Gallery("Galería"), Announcements("Avisos") }

/** The app's home: the saved trip. There is no way out on purpose; the trip goes away the day after the return. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyTripScreen(
    trip: Trip,
    onOpenSection: (TripSection) -> Unit,
    modifier: Modifier = Modifier,
    sync: TripSync = TripSync(),
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onNewCode: () -> Unit = {},
    isOnline: Boolean = true,
    today: Long = today(),
    now: Long = rememberNowMinute(),
    announcementsSeenAt: Long? = null,
    isDark: Boolean = false,
    onToggleTheme: () -> Unit = {},
    nowMs: Long = remember(now) { System.currentTimeMillis() },
) {
    // Keyed by the theme: switching it redraws the system bars, which would bring the dark icons back over the photo.
    LightStatusBarIcons(isDark)
    PullToRefreshBox(isRefreshing, onRefresh, modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Hero(trip.travel, today, isDark, onToggleTheme)
            // The sheet slides 24dp over the photo; offset moves it without changing the layout size.
            Column(
                Modifier
                    .offset(y = (-24).dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .padding(16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!isOnline) OfflineBanner(sync.updatedAt) else sync.updatedAt?.let {
                    Text(
                        "Actualizado ${clockOfInstant(it)} · desliza hacia abajo para actualizar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                urgentBanner(trip.announcements, announcementsSeenAt, nowMs)?.let { a ->
                    UrgentBanner(a, tripZone(trip.travel), nowMs) { onOpenSection(TripSection.Announcements) }
                }
                if (sync.codeRevoked) RevokedCodeNote(onNewCode)
                Facts(trip.travel)
                YourPlace(trip)
                NowCard(trip, now) { onOpenSection(TripSection.Itinerary) }
                AnnouncementsRow(trip, announcementsSeenAt) { onOpenSection(TripSection.Announcements) }
                // IntrinsicSize.Min gives both tiles the height of the taller one.
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTile(
                        TripSection.Itinerary, LucideIcons.Calendar,
                        if (trip.activities.isEmpty()) "Sin actividades" else count(trip.activities.size, "actividad", "actividades"),
                        onOpenSection,
                    )
                    SectionTile(TripSection.Included, LucideIcons.SquareCheck, servicesLine(trip), onOpenSection)
                }
                trip.travel.description?.takeIf { it.isNotBlank() }?.let { About(it) }
                // Photos matter least during the trip, so they go last.
                PhotosTile(trip) { onOpenSection(TripSection.Gallery) }
            }
        }
    }
}

internal fun servicesLine(trip: Trip): String {
    val included = trip.services.count { it.included }
    val excluded = trip.services.size - included
    return when {
        trip.services.isEmpty() -> "Sin servicios"
        excluded == 0 -> count(included, "incluido", "incluidos")
        else -> "${count(included, "incluido", "incluidos")} · $excluded no"
    }
}

internal fun photosLine(trip: Trip): String {
    val media = trip.media
    return when {
        media.isEmpty() -> "Aún no hay fotos"
        media.any { it.isVideo } -> "${media.size} fotos y videos"
        else -> count(media.size, "foto", "fotos")
    }
}

private fun statusLabel(status: String) = when (status) {
    "published" -> "Próximo viaje"
    "in_progress" -> "En curso"
    "completed" -> "Terminado"
    else -> null
}

@Composable
private fun Hero(travel: TripTravel, today: Long, isDark: Boolean, onToggleTheme: () -> Unit) {
    val start = dayOf(travel.startDate)
    val end = dayOf(travel.endDate)
    Box(Modifier.fillMaxWidth().height(280.dp).background(Navy900)) {
        TravelCover(travel.imageUrl, Modifier.fillMaxSize(), iconSize = 48)
        // Dark at the top for the status bar and at the bottom for the title, clear in the middle.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Navy950.copy(alpha = 0.45f), 0.26f to Color.Transparent,
                    0.42f to Color.Transparent, 1f to Navy950.copy(alpha = 0.82f),
                ),
            ),
        )
        statusLabel(travel.status)?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 16.dp, top = 18.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(999.dp))
                    .padding(horizontal = 11.dp, vertical = 5.dp),
            )
        }
        // Light/dark switch: the icon is the mode a tap goes to.
        IconButton(
            onClick = onToggleTheme,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 9.dp, end = 8.dp)
                .background(Navy950.copy(alpha = 0.45f), CircleShape),
        ) {
            Icon(
                if (isDark) LucideIcons.Sun else LucideIcons.Moon,
                contentDescription = if (isDark) "Cambiar a modo claro" else "Cambiar a modo oscuro",
                tint = Color.White,
            )
        }
        Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 20.dp, bottom = 40.dp)) {
            if (start != null) {
                val total = tripDays(start, end)
                val moment = if (travel.status == "in_progress") {
                    "Día ${(today - start + 1).toInt().coerceIn(1, total)} de $total"
                } else {
                    departureLabel(today, start)
                }
                Text(
                    listOfNotNull(moment, "${daysLabel(total)} de viaje").joinToString(" · "),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.92f),
                )
            }
            Text(travel.label, style = MaterialTheme.typography.headlineSmall, color = Color.White, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun WhiteCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    val shape = RoundedCornerShape(16.dp)
    if (onClick != null) Card(onClick = onClick, modifier = modifier, shape = shape, colors = colors) { content() }
    else Card(modifier = modifier, shape = shape, colors = colors) { content() }
}

@Composable
private fun Facts(travel: TripTravel) {
    val facts = listOfNotNull(
        dayOf(travel.startDate)?.let { "Salida" to weekdayDate(it) },
        dayOf(travel.endDate)?.let { "Regreso" to weekdayDate(it) },
        // Often the trip's name already says where it goes; then the title is enough.
        travel.destination?.takeIf { it.isNotBlank() && !travel.label.contains(it, ignoreCase = true) }?.let { "Destino" to it },
    )
    if (facts.isEmpty()) return
    WhiteCard {
        // IntrinsicSize.Min lets the dividers stretch to the tallest fact.
        Row(Modifier.height(IntrinsicSize.Min)) {
            facts.forEachIndexed { i, (label, value) ->
                if (i > 0) VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        value, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun YourPlace(trip: Trip) {
    val traveler = trip.traveler
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    WhiteCard {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.size(72.dp).background(Navy900, RoundedCornerShape(14.dp)),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("ASIENTO", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp), color = Sea100)
                Text(traveler.seat?.toString() ?: "—", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Column {
                    Text("Hola, ${traveler.fullName}", style = MaterialTheme.typography.bodySmall, color = muted)
                    if (traveler.isRepresentative) {
                        Text(
                            "Representante de tu grupo",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                traveler.boardingPoint?.takeIf { it.isNotBlank() }?.let {
                    Column {
                        Text("Subes en", style = MaterialTheme.typography.bodySmall, color = muted)
                        Text(it, style = MaterialTheme.typography.titleSmall)
                        traveler.boardingPointLocation?.let { point -> MapsButton(point, Modifier.offset(x = (-12).dp)) }
                    }
                }
                trip.bus?.let { bus ->
                    Column {
                        Text("Autobús", style = MaterialTheme.typography.bodySmall, color = muted)
                        // The CRM's model often names the size already ("Turismo 45 asientos"), so no seat count here.
                        Text(bus.title, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

/** "Ahora" and "Sigue" from the itinerary; before the trip, its first activity. Hidden when there is neither. */
@Composable
private fun NowCard(trip: Trip, now: Long, onOpen: () -> Unit) {
    val start = dayOf(trip.travel.startDate)
    val state = itineraryNow(trip.activities, start, now)
    if (state.isEmpty) return
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val tripDay = start?.let { (now / DAY_MINUTES - it + 1).toInt() }?.takeIf { it >= 1 }
    WhiteCard(onClick = onOpen) {
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (tripDay != null) "Hoy · Día $tripDay" else "Primera actividad",
                    style = MaterialTheme.typography.bodySmall, color = muted, modifier = Modifier.weight(1f),
                )
                Text(TripSection.Itinerary.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Icon(LucideIcons.ChevronRight, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            }
            state.current?.let { a ->
                val detail = when {
                    state.byCoordinator -> state.currentStart?.let { "Inició ${clockLabel(it)} · tu coordinador la marcó" }
                    else -> state.currentEnd?.let { "Hasta las ${clockLabel(it)}" }
                }
                NowRow("Ahora", strong = true, a, state.currentStart, detail)
            }
            if (state.current != null && state.next != null) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            state.next?.let { a ->
                val at = state.nextStart
                val detail = when {
                    at == null -> null
                    // The coordinator sets the pace, so a countdown would promise too much: show the plan.
                    state.byCoordinator -> if (at / DAY_MINUTES == now / DAY_MINUTES) "Planeada ${clockLabel(at)}"
                        else "Planeada ${weekdayDate(at / DAY_MINUTES)} · ${clockLabel(at)}"
                    else -> untilLabel(now, at) ?: weekdayDate(at / DAY_MINUTES)
                }
                NowRow("Sigue", strong = false, a, at, detail)
            }
        }
    }
}

private const val DAY_MINUTES = 24 * 60

@Composable
private fun NowRow(tag: String, strong: Boolean, a: TripActivity, at: Long?, detail: String?) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            at?.let(::clockLabel) ?: "Sin hora", style = MaterialTheme.typography.labelLarge,
            color = if (at != null) MaterialTheme.colorScheme.primary else muted,
            modifier = Modifier.width(52.dp).padding(top = 22.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ActivityTag(tag, strong)
            Text(a.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 2.dp))
            a.location?.takeIf { it.isNotBlank() }?.let {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(LucideIcons.MapPin, contentDescription = null, tint = muted, modifier = Modifier.size(14.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = muted)
                }
            }
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = muted) }
        }
    }
}

/** The agency replaced the code: the saved trip still shows, but it no longer updates until the new one is entered. */
@Composable
private fun RevokedCodeNote(onNewCode: () -> Unit) {
    val content = MaterialTheme.colorScheme.onErrorContainer
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(16.dp))
            .padding(start = 14.dp, end = 14.dp, top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(LucideIcons.CircleAlert, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text("Tu código del viaje cambió", style = MaterialTheme.typography.titleSmall, color = content)
            Text(
                "Ves lo último que se guardó. Para recibir cambios, pide el código nuevo a tu coordinador.",
                style = MaterialTheme.typography.bodySmall, color = content, modifier = Modifier.padding(top = 2.dp),
            )
            TextButton(onClick = onNewCode, modifier = Modifier.offset(x = (-12).dp)) {
                Text("Poner código nuevo", color = content)
            }
        }
    }
}

@Composable
private fun IconBadge(icon: ImageVector) {
    Box(
        Modifier.size(36.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun RowScope.SectionTile(section: TripSection, icon: ImageVector, detail: String, onOpen: (TripSection) -> Unit) {
    WhiteCard(Modifier.weight(1f).fillMaxHeight(), onClick = { onOpen(section) }) {
        Column(Modifier.fillMaxHeight().heightIn(min = 104.dp).padding(14.dp)) {
            IconBadge(icon)
            Spacer(Modifier.height(12.dp))
            Spacer(Modifier.weight(1f))
            Text(section.title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PhotosTile(trip: Trip, onClick: () -> Unit) {
    WhiteCard(onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(LucideIcons.Image)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(TripSection.Gallery.title, style = MaterialTheme.typography.titleSmall)
                Text(photosLine(trip), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val urls = trip.media.mapNotNull { it.previewUrl }.take(3)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                urls.forEachIndexed { i, url ->
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))) {
                        AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        val more = trip.media.size - urls.size
                        if (i == urls.lastIndex && more > 0) {
                            Box(Modifier.fillMaxSize().background(Navy900.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                                Text("+$more", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Entry to "Avisos": the latest title and how many are new. */
@Composable
private fun AnnouncementsRow(trip: Trip, seenAt: Long?, onClick: () -> Unit) {
    val unread = unreadCount(trip.announcements, seenAt)
    val detail = trip.announcements.firstOrNull()?.title ?: "Sin avisos por ahora"
    val label = if (unread > 0) "Avisos, ${count(unread, "nuevo", "nuevos")}" else "Avisos"
    WhiteCard(Modifier.semantics(mergeDescendants = true) { contentDescription = label }, onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(LucideIcons.Megaphone)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(TripSection.Announcements.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (unread > 0) {
                Text(
                    unread.toString(), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary, textAlign = TextAlign.Center,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(999.dp))
                        .widthIn(min = 24.dp)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
            Icon(
                LucideIcons.ChevronRight, null, Modifier.padding(start = 8.dp).size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** An urgent notice not seen yet from the last 2 hours; it goes away on opening "Avisos" or after the 2 hours. */
@Composable
private fun UrgentBanner(a: TripAnnouncement, zone: java.util.TimeZone, nowMs: Long, onClick: () -> Unit) {
    val urgent = urgentColors()
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = urgent.container),
        border = BorderStroke(1.5.dp, urgent.border),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(36.dp).background(urgent.accent, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                Icon(LucideIcons.TriangleAlert, null, Modifier.size(20.dp), tint = urgent.onAccent)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    listOfNotNull("Urgente", noticeTime(a.createdAt, zone, nowMs)).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = urgent.accent,
                )
                Text(a.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(top = 2.dp))
                if (a.body.isNotBlank()) {
                    Text(
                        a.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Icon(LucideIcons.ChevronRight, null, Modifier.padding(top = 9.dp).size(18.dp), tint = urgent.accent)
        }
    }
}

@Composable
private fun About(description: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    WhiteCard {
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 4.dp)) {
            Text("Sobre el viaje", style = MaterialTheme.typography.titleSmall)
            Text(
                // The CRM's trip description is rich text (HTML from its editor).
                remember(description) {
                    // Trailing paragraphs from the editor would leave a blank line above "Leer menos".
                    AnnotatedString.fromHtml(description).let { it.subSequence(0, it.text.trimEnd().length) }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
            TextButton(onClick = { expanded = !expanded }, modifier = Modifier.offset(x = (-12).dp)) {
                Text(if (expanded) "Leer menos" else "Leer más")
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun MyTripPreview() {
    ViajerosLigerosTheme { MyTripScreen(sampleTrip, onOpenSection = {}, today = dayOf("2026-12-16")!!, now = dayOf("2026-12-16")!! * 24 * 60 + 10 * 60) }
}
