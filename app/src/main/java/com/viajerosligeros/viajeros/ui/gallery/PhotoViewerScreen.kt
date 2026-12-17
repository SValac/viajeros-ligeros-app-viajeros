package com.viajerosligeros.viajeros.ui.gallery

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import coil3.compose.AsyncImage
import com.viajerosligeros.viajeros.data.model.TripMedia
import com.viajerosligeros.viajeros.theme.Navy900
import com.viajerosligeros.viajeros.ui.components.LucideIcons

private const val MAX_ZOOM = 4f
private const val DOUBLE_TAP_ZOOM = 2.5f

/** Full-screen photos of the trip, swiped sideways; photos zoom in place, videos still open in YouTube. */
@Composable
fun PhotoViewerScreen(media: List<TripMedia>, startIndex: Int, onClose: () -> Unit) {
    if (media.isEmpty()) return
    val pager = rememberPagerState(startIndex.coerceIn(0, media.lastIndex)) { media.size }
    LightStatusBarIcons()
    Column(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 4.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(LucideIcons.X, contentDescription = "Cerrar", tint = Color.White) }
            Text("${pager.currentPage + 1} de ${media.size}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), key = { media[it].id }) { page ->
            val m = media[page]
            if (m.isVideo) VideoPage(m) else ZoomablePhoto(m, isCurrent = pager.settledPage == page)
        }
        val caption = media.getOrNull(pager.currentPage)?.caption
        Box(Modifier.fillMaxWidth().heightIn(min = 96.dp).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp)) {
            if (!caption.isNullOrBlank()) Text(caption, color = Color.White, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ZoomablePhoto(media: TripMedia, isCurrent: Boolean) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    // The photo's own size once loaded: with Fit it can be shorter or narrower than its box.
    var photoSize by remember { mutableStateOf(Size.Unspecified) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    // A photo left behind while swiping comes back unzoomed.
    LaunchedEffect(isCurrent) { if (!isCurrent) { scale = 1f; offset = Offset.Zero } }
    Box(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { tap ->
                    if (scale > 1f) { scale = 1f; offset = Offset.Zero } else {
                        scale = DOUBLE_TAP_ZOOM
                        val center = Offset(size.width / 2f, size.height / 2f)
                        offset = clampOffset((center - tap) * (DOUBLE_TAP_ZOOM - 1f), fittedSize(photoSize, size), size, scale)
                    }
                })
            }
            .pointerInput(Unit) {
                // Pinch always zooms; one finger pans only while zoomed, otherwise the pager gets the swipe.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.size > 1 || scale > 1f) {
                            scale = (scale * event.calculateZoom()).coerceIn(1f, MAX_ZOOM)
                            offset = clampOffset(offset + event.calculatePan(), fittedSize(photoSize, size), size, scale)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        AsyncImage(
            model = media.publicUrl,
            contentDescription = media.caption ?: "Foto del viaje",
            contentScale = ContentScale.Fit,
            onSuccess = { photoSize = it.painter.intrinsicSize },
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
        )
    }
}

@Composable
private fun VideoPage(media: TripMedia) {
    val context = LocalContext.current
    Box(
        Modifier.fillMaxSize().clickable(role = Role.Button, onClickLabel = "Ver video") {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, media.publicUrl.toUri()))
            } catch (_: ActivityNotFoundException) {
                // Nothing on the phone plays it; the page just does nothing.
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = media.previewUrl,
            contentDescription = media.caption ?: "Video del viaje",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(72.dp).background(Navy900.copy(alpha = 0.72f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(PlayIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
            if (media.youtubeId != null) {
                Text(
                    "Se abre en YouTube",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/** The viewer is always black: light status bar icons while it is open, the theme's again when it closes. */
@Composable
private fun LightStatusBarIcons() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val before = controller.isAppearanceLightStatusBars
        controller.isAppearanceLightStatusBars = false
        onDispose { controller.isAppearanceLightStatusBars = before }
    }
}

/** Size the photo is drawn at with Fit inside [box]; the whole box until the photo has loaded. */
internal fun fittedSize(photo: Size, box: IntSize): Size {
    if (photo.isUnspecified || photo.width <= 0f || photo.height <= 0f) return Size(box.width.toFloat(), box.height.toFloat())
    val fit = minOf(box.width / photo.width, box.height / photo.height)
    return Size(photo.width * fit, photo.height * fit)
}

/** Keeps a zoomed photo on screen: it moves at most the part of the drawn [content] that sticks out of [box] on each side. */
internal fun clampOffset(offset: Offset, content: Size, box: IntSize, scale: Float): Offset {
    val maxX = ((content.width * scale - box.width) / 2f).coerceAtLeast(0f)
    val maxY = ((content.height * scale - box.height) / 2f).coerceAtLeast(0f)
    return Offset(offset.x.coerceIn(-maxX, maxX), offset.y.coerceIn(-maxY, maxY))
}
