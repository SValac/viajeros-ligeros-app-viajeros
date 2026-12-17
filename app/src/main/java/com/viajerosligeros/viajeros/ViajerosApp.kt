package com.viajerosligeros.viajeros

import android.app.Application
import com.viajerosligeros.viajeros.data.DefaultTripRepository
import com.viajerosligeros.viajeros.data.SharedPrefsTripStore
import com.viajerosligeros.viajeros.data.SupabaseTripRemote
import com.viajerosligeros.viajeros.data.TripRepository

/** Manual DI: the one trip repository of the app lives here, so every screen sees the same saved trip. */
class ViajerosApp : Application() {
    val tripRepository: TripRepository by lazy { DefaultTripRepository(SharedPrefsTripStore(this), SupabaseTripRemote()) }
}
