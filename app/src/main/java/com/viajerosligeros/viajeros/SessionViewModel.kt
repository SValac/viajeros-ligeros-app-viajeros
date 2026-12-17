package com.viajerosligeros.viajeros

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.viajerosligeros.viajeros.data.TripRepository
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.ui.components.today
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/** Decides between the access screen and the saved trip, and keeps the saved trip fresh. */
class SessionViewModel(private val repository: TripRepository) : ViewModel() {
    val trip: StateFlow<Trip?> = repository.trip

    /** Each time the app comes to the front: drop a finished trip, then ask the CRM for changes. */
    fun onAppStart(today: Long = today()) {
        repository.clearIfOver(today)
        viewModelScope.launch {
            try {
                repository.refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Offline, or the agency changed the code: keep showing the saved trip.
            }
        }
    }
}
