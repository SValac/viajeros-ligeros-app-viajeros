package com.viajerosligeros.viajeros.ui.gallery

import android.content.ActivityNotFoundException
import android.content.Intent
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.model.TripMedia
import com.viajerosligeros.viajeros.theme.Navy900
import com.viajerosligeros.viajeros.ui.components.BackTopBar
import com.viajerosligeros.viajeros.ui.trip.photosLine

/** The album is managed from the CRM; tapping a photo or video opens it in the phone's own viewer or YouTube. */
@Composable
fun GalleryScreen(trip: Trip, onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(topBar = { BackTopBar("Fotos", onBack, subtitle = photosLine(trip).takeIf { trip.media.isNotEmpty() }) }) { padding ->
        GalleryGrid(trip.media, Modifier.padding(padding)) { media ->
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, media.publicUrl.toUri()))
            } catch (_: ActivityNotFoundException) {
                // Nothing on the phone opens it; the tile just does nothing.
            }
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
                AsyncImage(
                    model = m.previewUrl,
                    contentDescription = m.caption ?: if (m.isVideo) "Video del viaje" else "Foto del viaje",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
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
private val PlayIcon: ImageVector by lazy {
    ImageVector.Builder("Play", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            PathParser().parsePathString("M7 4.5v15a1 1 0 0 0 1.5.86l12-7.5a1 1 0 0 0 0-1.72l-12-7.5A1 1 0 0 0 7 4.5z").toNodes(),
            fill = SolidColor(Color.Black),
        )
    }.build()
}
