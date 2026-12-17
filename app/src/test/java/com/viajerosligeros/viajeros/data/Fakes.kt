package com.viajerosligeros.viajeros.data

import com.viajerosligeros.viajeros.data.model.SavedTrip
import com.viajerosligeros.viajeros.data.model.Trip

class FakeTripStore(var saved: SavedTrip? = null) : TripStore {
    var seenAt: Long? = null
    var pushKey: String? = null
    override fun load(): SavedTrip? = saved
    override fun save(trip: SavedTrip) { saved = trip }
    override fun clear() { saved = null; seenAt = null; pushKey = null }
    override fun loadSeenAt(): Long? = seenAt
    override fun saveSeenAt(value: Long?) { seenAt = value }
    override fun loadPushKey(): String? = pushKey
    override fun savePushKey(value: String?) { pushKey = value }
}

/** Answers with [trip] or throws [error]; records each call. */
class FakeTripRemote(var trip: Trip = sampleTrip, var error: Exception? = null) : TripRemote {
    val calls = mutableListOf<Pair<String, String>>()
    val tokenCalls = mutableListOf<Triple<String, String, String>>()
    var tokenError: Exception? = null
    override suspend fun redeem(phone: String, code: String): Trip {
        calls += phone to code
        error?.let { throw it }
        return trip
    }

    override suspend fun registerPushToken(phone: String, code: String, token: String) {
        tokenCalls += Triple(phone, code, token)
        tokenError?.let { throw it }
    }
}

class FakePushTokens(var token: String? = "tok-1") : PushTokens {
    var deleted = 0
    override suspend fun current(): String? = token
    override fun delete() { deleted++ }
}
