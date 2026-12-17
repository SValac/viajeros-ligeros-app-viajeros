package com.viajerosligeros.viajeros.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.viajerosligeros.viajeros.ViajerosApp
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/** Receives the CRM's pushes and FCM's new tokens. */
class ViajerosMessagingService : FirebaseMessagingService() {
    private val app: ViajerosApp get() = application as ViajerosApp

    override fun onNewToken(token: String) {
        app.appScope.launch { quietly { app.tripRepository.registerPushToken(token) } }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val push = AnnouncementPush.from(message.data) ?: return
        val repository = app.tripRepository
        // A token left from an older trip may still get pushes for it; only the saved trip's notices show.
        if (repository.trip.value?.travel?.id != push.travelId) return
        showAnnouncement(this, push)
        // The push only says "there is news": the notice list comes with the trip.
        app.appScope.launch { quietly { repository.refresh() } }
    }

    private suspend fun quietly(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Offline or refused: the next refresh of the app tries again.
        }
    }
}
