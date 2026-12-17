package com.viajerosligeros.viajeros

import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.viajerosligeros.viajeros.data.TripRepository
import com.viajerosligeros.viajeros.ui.access.AccessScreen
import com.viajerosligeros.viajeros.ui.access.AccessViewModel
import com.viajerosligeros.viajeros.ui.access.NewCodeScreen
import com.viajerosligeros.viajeros.ui.access.NewCodeViewModel
import com.viajerosligeros.viajeros.ui.gallery.GalleryScreen
import com.viajerosligeros.viajeros.ui.gallery.PhotoViewerScreen
import com.viajerosligeros.viajeros.ui.included.IncludedScreen
import com.viajerosligeros.viajeros.ui.itinerary.ItineraryScreen
import com.viajerosligeros.viajeros.ui.trip.MyTripScreen
import com.viajerosligeros.viajeros.ui.trip.TripSection

@Composable
fun MainNavigation(repository: TripRepository) {
    val session: SessionViewModel = viewModel { SessionViewModel(repository) }
    val trip by session.trip.collectAsStateWithLifecycle()
    val sync by session.sync.collectAsStateWithLifecycle()
    val isRefreshing by session.isRefreshing.collectAsStateWithLifecycle()
    LifecycleStartEffect(session) {
        session.onAppStart()
        onStopOrDispose { session.onAppStop() }
    }

    val rootScreen = if (trip == null) Access else MyTrip
    val backStack = rememberNavBackStack(rootScreen)
    val back = { backStack.removeLastOrNull(); Unit }

    // Entering a code or the trip ending swaps the root and forgets the screens above it.
    LaunchedEffect(rootScreen) {
        if (backStack.firstOrNull() != rootScreen) {
            backStack.clear()
            backStack.add(rootScreen)
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Access> {
                AccessScreen(viewModel { AccessViewModel(repository) }, Modifier.imePadding())
            }
            // The trip screens only exist while a trip is saved; for the frame after it is deleted they draw nothing.
            entry<MyTrip> {
                trip?.let { t ->
                    MyTripScreen(
                        t,
                        onOpenSection = { section ->
                            backStack.add(
                                when (section) {
                                    TripSection.Itinerary -> Itinerary
                                    TripSection.Included -> Included
                                    TripSection.Gallery -> Gallery
                                },
                            )
                        },
                        sync = sync,
                        isRefreshing = isRefreshing,
                        onRefresh = session::refresh,
                        onNewCode = { backStack.add(NewCode) },
                    )
                }
            }
            entry<Itinerary> { trip?.let { ItineraryScreen(it, back, sync, isRefreshing, session::refresh) } }
            entry<Included> { trip?.let { IncludedScreen(it, back) } }
            entry<Gallery> { trip?.let { GalleryScreen(it, back, onOpen = { index -> backStack.add(PhotoViewer(index)) }) } }
            entry<PhotoViewer> { key -> trip?.let { PhotoViewerScreen(it.media, key.index, onClose = back) } }
            entry<NewCode> {
                trip?.let {
                    NewCodeScreen(
                        viewModel { NewCodeViewModel(repository) }, it.travel.label, sync.phone.orEmpty(), onDone = back,
                        modifier = Modifier.imePadding(),
                    )
                }
            }
        },
    )
}
