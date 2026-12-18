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
import androidx.compose.ui.platform.LocalContext
import com.viajerosligeros.viajeros.ui.access.AccessScreen
import com.viajerosligeros.viajeros.ui.announcements.AnnouncementsScreen
import com.viajerosligeros.viajeros.ui.announcements.NotificationsPermissionScreen
import com.viajerosligeros.viajeros.ui.announcements.markNotificationsAsked
import com.viajerosligeros.viajeros.ui.announcements.shouldAskNotifications
import com.viajerosligeros.viajeros.ui.access.AccessViewModel
import com.viajerosligeros.viajeros.ui.access.NewCodeScreen
import com.viajerosligeros.viajeros.ui.access.NewCodeViewModel
import com.viajerosligeros.viajeros.ui.gallery.GalleryScreen
import com.viajerosligeros.viajeros.ui.gallery.PhotoViewerScreen
import com.viajerosligeros.viajeros.ui.included.IncludedScreen
import com.viajerosligeros.viajeros.ui.itinerary.ItineraryScreen
import com.viajerosligeros.viajeros.ui.trip.MyTripScreen
import com.viajerosligeros.viajeros.ui.trip.TripSection
import kotlinx.coroutines.flow.StateFlow

/**
 * [openAnnouncements] grows by one each time a notification is tapped: "Avisos" then opens on top of "Mi viaje".
 */
@Composable
fun MainNavigation(repository: TripRepository, isOnline: StateFlow<Boolean>, openAnnouncements: Int = 0,
    isDark: Boolean = false,
    onToggleTheme: () -> Unit = {},
) {
    val session: SessionViewModel = viewModel { SessionViewModel(repository, isOnline) }
    val online by session.isOnline.collectAsStateWithLifecycle()
    val trip by session.trip.collectAsStateWithLifecycle()
    val sync by session.sync.collectAsStateWithLifecycle()
    val isRefreshing by session.isRefreshing.collectAsStateWithLifecycle()
    val seenAt by session.announcementsSeenAt.collectAsStateWithLifecycle()
    val context = LocalContext.current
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
        // Once there is a trip, explain the notifications before Android asks (only the first time, Android 13+).
        if (rootScreen == MyTrip && shouldAskNotifications(context)) {
            markNotificationsAsked(context)
            backStack.add(NotificationsPermission)
        }
    }

    LaunchedEffect(openAnnouncements) {
        if (openAnnouncements == 0 || trip == null) return@LaunchedEffect
        backStack.clear()
        backStack.add(MyTrip)
        backStack.add(Announcements)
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
                AccessScreen(viewModel { AccessViewModel(repository) }, online, Modifier.imePadding())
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
                                    TripSection.Announcements -> Announcements
                                },
                            )
                        },
                        sync = sync,
                        isRefreshing = isRefreshing,
                        onRefresh = session::refresh,
                        onNewCode = { backStack.add(NewCode) },
                        isOnline = online,
                        announcementsSeenAt = seenAt,
                        isDark = isDark,
                        onToggleTheme = onToggleTheme,
                    )
                }
            }
            entry<Itinerary> { trip?.let { ItineraryScreen(it, back, sync, isRefreshing, session::refresh, isOnline = online) } }
            entry<ItineraryAt> { key ->
                trip?.let { ItineraryScreen(it, back, sync, isRefreshing, session::refresh, isOnline = online, focusActivityId = key.activityId) }
            }
            entry<Announcements> {
                trip?.let {
                    AnnouncementsScreen(
                        it, seenAt, onSeen = session::markAnnouncementsSeen, onBack = back,
                        onOpenActivity = { id -> backStack.add(ItineraryAt(id)) },
                        sync = sync, isRefreshing = isRefreshing, onRefresh = session::refresh, isOnline = online,
                    )
                }
            }
            entry<NotificationsPermission> { NotificationsPermissionScreen(onDone = back) }
            entry<Included> { trip?.let { IncludedScreen(it, back, sync, online) } }
            entry<Gallery> { trip?.let { GalleryScreen(it, back, onOpen = { index -> backStack.add(PhotoViewer(index)) }, sync = sync, isOnline = online) } }
            entry<PhotoViewer> { key -> trip?.let { PhotoViewerScreen(it.media, key.index, onClose = back, isOnline = online) } }
            entry<NewCode> {
                trip?.let {
                    NewCodeScreen(
                        viewModel { NewCodeViewModel(repository) }, it.travel.label, sync.phone.orEmpty(), online, onDone = back,
                        modifier = Modifier.imePadding(),
                    )
                }
            }
        },
    )
}
