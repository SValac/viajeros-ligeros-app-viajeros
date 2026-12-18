package com.viajerosligeros.viajeros.data.sync

import android.content.Context
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Size
import com.viajerosligeros.viajeros.data.TripRepository
import com.viajerosligeros.viajeros.data.isNetworkError
import com.viajerosligeros.viajeros.data.model.Trip
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/**
 * Keeps on the phone what the traveler needs without signal. The trip itself is already saved by the repository;
 * this adds its pictures (in Coil's disk cache, where the screens look first) and the refresh every 6 h. When the
 * trip is deleted (it ended), the pictures and the background refresh go with it.
 */
class OfflineSync(
    private val context: Context,
    private val repository: TripRepository,
    private val network: NetworkMonitor,
) {
    /** Follows the saved trip for as long as [scope] lives: call once, from the Application. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            // Latest: a newer trip cancels the download of the older one's pictures.
            repository.trip.collectLatest { trip ->
                if (trip == null) {
                    SyncWorker.cancel(context)
                    clearImages()
                } else {
                    SyncWorker.schedulePeriodic(context)
                    if (network.isOnline.value) prefetch(trip)
                }
            }
        }
    }

    /** The worker's run: asks the CRM again and saves the pictures. False when the signal dropped (retry later). */
    suspend fun syncInBackground(): Boolean {
        try {
            repository.refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A refused code keeps the saved trip (the repository marks it); only a network error is worth a retry.
            if (e.isNetworkError()) return false
        }
        repository.trip.value?.let { prefetch(it) }
        return true
    }

    /** The cover and every grid picture; the full-size photos only off metered networks (they weigh the most). */
    private suspend fun prefetch(trip: Trip) {
        val loader = SingletonImageLoader.get(context)
        imageUrls(trip, fullPhotos = !network.isMetered).forEach { url ->
            // A small decode is enough: the disk cache keeps the downloaded file as is. A failed picture is skipped.
            loader.execute(
                ImageRequest.Builder(context).data(url).size(Size(256, 256)).memoryCachePolicy(CachePolicy.DISABLED).build()
            )
        }
    }

    private fun clearImages() {
        SingletonImageLoader.get(context).run {
            memoryCache?.clear()
            diskCache?.clear()
        }
    }
}

/** The URLs exactly as the screens load them, or Coil would not find them without signal. */
internal fun imageUrls(trip: Trip, fullPhotos: Boolean): List<String> =
    (listOfNotNull(trip.travel.imageUrl) +
        trip.media.mapNotNull { it.previewUrl } +
        if (fullPhotos) trip.media.filterNot { it.isVideo }.map { it.publicUrl } else emptyList())
        .filter { it.isNotBlank() }
        .distinct()
