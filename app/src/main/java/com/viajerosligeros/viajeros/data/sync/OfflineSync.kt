package com.viajerosligeros.viajeros.data.sync

import android.content.Context
import coil3.SingletonImageLoader
import com.viajerosligeros.viajeros.data.TripRepository
import com.viajerosligeros.viajeros.data.isNetworkError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Keeps the saved trip fresh without the app open: the repository already saves the trip, and this schedules its
 * refresh every 6 h. Pictures are not downloaded ahead (many travelers never open the gallery): each one is fetched the
 * first time a screen shows it and Coil's disk cache keeps it for later without signal. When the trip is deleted (it
 * ended), those pictures and the background refresh go with it.
 */
class OfflineSync(
    private val context: Context,
    private val repository: TripRepository,
) {
    /** Follows the saved trip for as long as [scope] lives: call once, from the Application. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            repository.trip.collect { trip ->
                if (trip == null) {
                    SyncWorker.cancel(context)
                    clearImages()
                } else {
                    SyncWorker.schedulePeriodic(context)
                }
            }
        }
    }

    /** The worker's run: asks the CRM again. False when the signal dropped (retry later). */
    suspend fun syncInBackground(): Boolean {
        try {
            repository.refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A refused code keeps the saved trip (the repository marks it); only a network error is worth a retry.
            if (e.isNetworkError()) return false
        }
        return true
    }

    private fun clearImages() {
        SingletonImageLoader.get(context).run {
            memoryCache?.clear()
            diskCache?.clear()
        }
    }
}
