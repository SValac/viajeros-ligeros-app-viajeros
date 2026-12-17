package com.viajerosligeros.viajeros.data

import com.viajerosligeros.viajeros.data.model.SavedTrip
import com.viajerosligeros.viajeros.data.model.Trip

class FakeTripStore(var saved: SavedTrip? = null) : TripStore {
    override fun load(): SavedTrip? = saved
    override fun save(trip: SavedTrip) { saved = trip }
    override fun clear() { saved = null }
}

/** Answers with [trip] or throws [error]; records each call. */
class FakeTripRemote(var trip: Trip = sampleTrip, var error: Exception? = null) : TripRemote {
    val calls = mutableListOf<Pair<String, String>>()
    override suspend fun redeem(phone: String, code: String): Trip {
        calls += phone to code
        error?.let { throw it }
        return trip
    }
}
