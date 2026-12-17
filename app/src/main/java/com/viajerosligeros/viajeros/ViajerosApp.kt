package com.viajerosligeros.viajeros

import android.app.Application
import com.viajerosligeros.viajeros.data.DefaultTripRepository
import com.viajerosligeros.viajeros.data.SharedPrefsTripStore
import com.viajerosligeros.viajeros.data.SupabaseTripRemote
import com.viajerosligeros.viajeros.data.TripRepository
import com.viajerosligeros.viajeros.push.FirebasePushTokens
import com.viajerosligeros.viajeros.push.createAnnouncementsChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual DI: the one trip repository of the app lives here, so every screen sees the same saved trip. */
class ViajerosApp : Application() {
    /** Work that outlives a screen, such as a push's refresh; on the main thread like the screens' calls. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val tripRepository: TripRepository by lazy {
        DefaultTripRepository(SharedPrefsTripStore(this), SupabaseTripRemote(), pushTokens = FirebasePushTokens())
    }

    override fun onCreate() {
        super.onCreate()
        createAnnouncementsChannel(this)
    }
}
