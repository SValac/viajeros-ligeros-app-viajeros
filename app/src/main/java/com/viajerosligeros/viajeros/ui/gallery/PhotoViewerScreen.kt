package com.viajerosligeros.viajeros.ui.gallery

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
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
import com.viajerosligeros.viajeros.theme.Navy100
import coil3.compose.rememberAsyncImagePainter

private const val MAX_ZOOM = 4f
private const val DOUBLE_TAP_ZOOM = 2.5f

/**
 * Full-screen photos of the trip, swiped sideways; photos zoom in place, videos still open in YouTube.
 * Place, title and description sit over the photo on a gradient; one tap hides or shows them with the top bar.
 */
@Composable
fun PhotoViewerScreen(media: List<TripMedia>, startIndex: Int, onClose: () -> Unit, isOnline: Boolean = true) {
    if (media.isEmpty()) return
    val pager = rememberPagerState(startIndex.coerceIn(0, media.lastIndex)) { media.size }
    var showChrome by rememberSaveable { mutableStateOf(true) }
    // The page whose description is open: swiping to another page closes it, rotating keeps it.
    var expandedPage by rememberSaveable { mutableStateOf<Int?>(null) }
    val expanded = expandedPage == pager.currentPage
    BackHandler(enabled = expanded) { expandedPage = null }
    LightStatusBarIcons()
    val current = media[pager.currentPage.coerceIn(0, media.lastIndex)]
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val toggleChrome = { showChrome = !showChrome }
        HorizontalPager(pager, Modifier.fillMaxSize(), key = { media[it].id }) { page ->
            val m = media[page]
            if (m.isVideo) VideoPage(m, isOnline, toggleChrome) else ZoomablePhoto(m, isCurrent = pager.settledPage == page, onTap = toggleChrome)
        }
        if (expanded) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable(interactionSource = null, indication = null, onClickLabel = "Ver menos") { expandedPage = null },
            )
        }
        if (showChrome) {
            Row(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)))
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) { Icon(LucideIcons.X, contentDescription = "Cerrar", tint = Color.White) }
                Text("${pager.currentPage + 1} de ${media.size}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            if (current.hasDetails) {
                MediaDetails(
                    current, expanded, onToggle = { expandedPage = if (expanded) null else pager.currentPage },
                    Modifier.align(Alignment.BottomCenter).heightIn(max = maxHeight * 0.68f),
                )
            }
        }
    }
}

private val TripMedia.hasDetails: Boolean
    get() = !place.isNullOrBlank() || !title.isNullOrBlank() || !caption.isNullOrBlank()

/** Stop, title and description over the photo; the description shows two lines until "Ver más". */
@Composable
private fun MediaDetails(media: TripMedia, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    var overflows by remember(media.id) { mutableStateOf(false) }
    val fade = if (expanded) 0.18f else 0.45f
    Column(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to Color.Transparent, fade to Color.Black.copy(alpha = 0.82f)))
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = if (expanded) 24.dp else 96.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        media.place?.takeIf { it.isNotBlank() }?.let { place ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(LucideIcons.MapPin, contentDescription = null, tint = DetailsMuted, modifier = Modifier.size(16.dp))
                Text(place, color = DetailsMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        media.title?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp)
        }
        media.caption?.takeIf { it.isNotBlank() }?.let { caption ->
            Text(
                caption,
                color = Color(0xFFF2F5F7),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
            )
            if (expanded || overflows) {
                Text(
                    if (expanded) "Ver menos" else "Ver más",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clickable(role = Role.Button, onClick = onToggle)
                        .wrapContentHeight(Alignment.CenterVertically),
                )
            }
        }
    }
}

private val DetailsMuted = Color(0xFFDBE6EC)

@Composable
private fun ZoomablePhoto(media: TripMedia, isCurrent: Boolean, onTap: () -> Unit) {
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
                detectTapGestures(onTap = { onTap() }, onDoubleTap = { tap ->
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
            contentDescription = media.title ?: media.caption ?: "Foto del viaje",
            contentScale = ContentScale.Fit,
            // A photo never opened with signal is not saved: without signal its thumbnail stands in (saved if the grid was seen).
            error = media.previewUrl?.let { rememberAsyncImagePainter(it) },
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
private fun VideoPage(media: TripMedia, isOnline: Boolean, onTap: () -> Unit) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = { onTap() }) }, contentAlignment = Alignment.Center) {
        AsyncImage(
            model = media.previewUrl,
            contentDescription = media.title ?: media.caption ?: "Video del viaje",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        Column(
            Modifier.clickable(enabled = isOnline, role = Role.Button, onClickLabel = "Ver video") {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, media.publicUrl.toUri()))
                } catch (_: ActivityNotFoundException) {
                    // Nothing on the phone plays it; the button just does nothing.
                }
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(72.dp).background(Navy900.copy(alpha = 0.72f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(PlayIcon, contentDescription = null, tint = if (isOnline) Color.White else Navy100.copy(alpha = 0.7f), modifier = Modifier.size(32.dp))
            }
            val label = when {
                !isOnline -> "Necesitas conexión para ver el video"
                media.youtubeId != null -> "Se abre en YouTube"
                else -> null
            }
            if (label != null) {
                Text(
                    label,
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
