package com.viajerosligeros.viajeros.ui.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.model.TripMedia
import com.viajerosligeros.viajeros.theme.Navy900
import com.viajerosligeros.viajeros.ui.components.BackTopBar
import com.viajerosligeros.viajeros.ui.trip.photosLine
import androidx.compose.foundation.layout.Column
import com.viajerosligeros.viajeros.data.TripSync
import com.viajerosligeros.viajeros.ui.components.OfflineBanner
import com.viajerosligeros.viajeros.ui.components.LucideIcons
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue

/** The album is managed from the CRM; tapping a photo or video opens the viewer at that position. */
@Composable
fun GalleryScreen(
    trip: Trip,
    onBack: () -> Unit,
    onOpen: (index: Int) -> Unit,
    sync: TripSync = TripSync(),
    isOnline: Boolean = true,
) {
    Scaffold(topBar = { BackTopBar("Galería", onBack, subtitle = photosLine(trip).takeIf { trip.media.isNotEmpty() }) }) { padding ->
        Column(Modifier.padding(padding)) {
            if (!isOnline) OfflineBanner(sync.updatedAt, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
            GalleryGrid(trip.media, Modifier.weight(1f)) { media -> onOpen(trip.media.indexOf(media)) }
        }
    }
}

@Composable
internal fun GalleryGrid(media: List<TripMedia>, modifier: Modifier = Modifier, onOpen: (TripMedia) -> Unit = {}) {
    if (media.isEmpty()) {
        Text("Aún no hay fotos.", modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    LazyVerticalGrid(
        GridCells.Fixed(3), modifier, contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(media, key = { it.id }) { m ->
            Box(
                Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(role = Role.Image, onClickLabel = if (m.isVideo) "Ver video" else "Ver foto") { onOpen(m) },
                contentAlignment = Alignment.Center,
            ) {
                // Without signal, a picture that was not saved yet shows as a grey tile with this icon.
                var failed by remember(m.previewUrl) { mutableStateOf(false) }
                AsyncImage(
                    model = m.previewUrl,
                    contentDescription = m.title ?: m.caption ?: if (m.isVideo) "Video del viaje" else "Foto del viaje",
                    contentScale = ContentScale.Crop,
                    onError = { failed = true },
                    onSuccess = { failed = false },
                    modifier = Modifier.fillMaxSize(),
                )
                if (failed && !m.isVideo) {
                    Icon(LucideIcons.ImageOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
                }
                if (m.isVideo) {
                    Box(Modifier.size(40.dp).background(Navy900.copy(alpha = 0.72f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(PlayIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/** Filled play triangle (Lucide's `play` is outlined; the design draws it solid). */
internal val PlayIcon: ImageVector by lazy {
    ImageVector.Builder("Play", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            PathParser().parsePathString("M7 4.5v15a1 1 0 0 0 1.5.86l12-7.5a1 1 0 0 0 0-1.72l-12-7.5A1 1 0 0 0 7 4.5z").toNodes(),
            fill = SolidColor(Color.Black),
        )
    }.build()
}
