package com.viajerosligeros.viajeros

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.viajerosligeros.viajeros.data.TripRepository
import com.viajerosligeros.viajeros.data.TripSync
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.model.TripTravel
import com.viajerosligeros.viajeros.ui.components.dayOf
import com.viajerosligeros.viajeros.ui.components.today
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Decides between the access screen and the saved trip, and keeps the saved trip fresh. The traveler has no account,
 * so there is no live feed: the coordinator's marks arrive by asking the CRM again, when the app comes to the front,
 * when the traveler pulls down, every minute while the trip is on and the app is open, and when the signal comes back.
 * Without signal it never calls: the saved trip shows at once instead of after a timeout.
 */
class SessionViewModel(
    private val repository: TripRepository,
    /** Whether the phone reaches the internet (see NetworkMonitor). */
    val isOnline: StateFlow<Boolean> = MutableStateFlow(true),
    private val today: () -> Long = ::today,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    val trip: StateFlow<Trip?> = repository.trip
    val sync: StateFlow<TripSync> = repository.sync
    val announcementsSeenAt: StateFlow<Long?> = repository.announcementsSeenAt

    fun markAnnouncementsSeen() = repository.markAnnouncementsSeen()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var polling: Job? = null

    /** When the last automatic refresh started; the signal can flap, so reconnecting refreshes at most every 30 s. */
    private var lastAutoRefreshAt: Long? = null

    init {
        viewModelScope.launch {
            isOnline.drop(1).filter { it }.collect {
                val last = lastAutoRefreshAt
                // Only while the app is in front (polling); in the background the worker keeps the trip fresh.
                if (polling != null && (last == null || clock() - last >= RECONNECT_THROTTLE_MS)) autoRefresh()
            }
        }
    }

    /** Each time the app comes to the front: drop a finished trip, ask the CRM for changes and keep asking. */
    fun onAppStart() {
        repository.clearIfOver(today())
        viewModelScope.launch { autoRefresh() }
        polling?.cancel()
        polling = viewModelScope.launch {
            while (true) {
                delay(POLL_MS)
                if (isOn(repository.trip.value?.travel, today())) autoRefresh()
            }
        }
    }

    /** The app went to the background: no calls while nobody looks. */
    fun onAppStop() {
        polling?.cancel()
        polling = null
    }

    /** Pull to refresh: shows the spinner until the CRM answers; without signal it stops at once (the banner says why). */
    fun refresh() {
        if (_isRefreshing.value || !isOnline.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                refreshQuietly()
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    private suspend fun autoRefresh() {
        if (!isOnline.value) return
        lastAutoRefreshAt = clock()
        refreshQuietly()
    }

    private suspend fun refreshQuietly() {
        try {
            repository.refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Offline keeps showing the saved trip; a revoked code is marked by the repository and shows a notice.
        }
    }

    private companion object {
        const val POLL_MS = 60_000L
        const val RECONNECT_THROTTLE_MS = 30_000L
    }
}

/** The trip is on: the agency says so, or today falls between departure and return. */
internal fun isOn(travel: TripTravel?, today: Long): Boolean {
    travel ?: return false
    if (travel.status == "in_progress") return true
    val start = dayOf(travel.startDate) ?: return false
    return today in start..(dayOf(travel.endDate) ?: start)
}
