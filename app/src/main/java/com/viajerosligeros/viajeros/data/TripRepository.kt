package com.viajerosligeros.viajeros.data

import android.content.Context
import com.viajerosligeros.viajeros.data.model.RedeemResponse
import com.viajerosligeros.viajeros.data.model.SavedTrip
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.remote.supabase
import com.viajerosligeros.viajeros.ui.components.isTripOver
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * One trip at a time. Entering the phone and the trip code saves the trip on the phone; it stays there (and the app
 * opens straight on it) until the day after the return date, when it is deleted and the access screen comes back.
 */
interface TripRepository {
    /** The saved trip, or null when the traveler has to enter a code. */
    val trip: StateFlow<Trip?>

    /** When the trip last updated and whether its code still works. */
    val sync: StateFlow<TripSync>

    /** Checks the code with the CRM and saves the trip; throws [TripAccessException] when the CRM says no. */
    suspend fun redeem(phone: String, code: String)

    /**
     * Asks the CRM again with the saved phone and code, so itinerary or photo changes show up. A revoked code keeps
     * the trip and marks it in [sync]; the error is still thrown.
     */
    suspend fun refresh()

    /**
     * The agency gave the trip a new code: checks it with the saved phone and keeps it. A code of another trip is
     * refused with `other_travel`, since a traveler has one trip at a time.
     */
    suspend fun replaceCode(code: String)

    /** Deletes the saved trip once [today] is after its return date. */
    fun clearIfOver(today: Long)
}

data class TripSync(val updatedAt: Long? = null, val codeRevoked: Boolean = false, val phone: String? = null)

/** The CRM refused the code; [code] is the RPC's error, e.g. `invalid_code` or `code_expired`. */
class TripAccessException(val code: String) : Exception(code)

/** The RPC call, apart so tests can replace it. */
fun interface TripRemote {
    suspend fun redeem(phone: String, code: String): Trip
}

/** Where the trip is kept on the phone. */
interface TripStore {
    fun load(): SavedTrip?
    fun save(trip: SavedTrip)
    fun clear()
}

class DefaultTripRepository(
    private val store: TripStore,
    private val remote: TripRemote,
    private val clock: () -> Long = System::currentTimeMillis,
) : TripRepository {
    private var saved: SavedTrip? = store.load()
    private val _trip = MutableStateFlow(saved?.trip)
    override val trip: StateFlow<Trip?> = _trip.asStateFlow()
    private val _sync = MutableStateFlow(saved.toSync())
    override val sync: StateFlow<TripSync> = _sync.asStateFlow()

    override suspend fun redeem(phone: String, code: String) {
        save(SavedTrip(phone, code, remote.redeem(phone, code), updatedAt = clock()))
    }

    override suspend fun refresh() {
        val current = saved ?: return
        val fresh = try {
            remote.redeem(current.phone, current.code)
        } catch (e: TripAccessException) {
            if (e.code == "code_revoked" && saved == current) save(current.copy(codeRevoked = true))
            throw e
        }
        // The trip may have been deleted while the call was running; never bring it back.
        if (saved == current) save(current.copy(trip = fresh, updatedAt = clock(), codeRevoked = false))
    }

    override suspend fun replaceCode(code: String) {
        val current = saved ?: return
        val fresh = remote.redeem(current.phone, code)
        if (fresh.travel.id != current.trip.travel.id) throw TripAccessException("other_travel")
        if (saved == current) save(current.copy(code = code, trip = fresh, updatedAt = clock(), codeRevoked = false))
    }

    override fun clearIfOver(today: Long) {
        val travel = saved?.trip?.travel ?: return
        if (!isTripOver(today, travel)) return
        saved = null
        store.clear()
        _trip.value = null
        _sync.value = TripSync()
    }

    private fun save(trip: SavedTrip) {
        saved = trip
        store.save(trip)
        _trip.value = trip.trip
        _sync.value = trip.toSync()
    }

    private fun SavedTrip?.toSync() = TripSync(this?.updatedAt, this?.codeRevoked == true, this?.phone)
}

internal val tripJson = Json { ignoreUnknownKeys = true }

class SupabaseTripRemote : TripRemote {
    override suspend fun redeem(phone: String, code: String): Trip {
        val body = supabase.postgrest.rpc(
            "redeem_travel_access",
            buildJsonObject {
                put("p_phone", phone)
                put("p_code", code)
            },
        ).data
        return tripJson.decodeFromString<RedeemResponse>(body).toTrip()
    }
}

internal fun RedeemResponse.toTrip(): Trip {
    if (!success) throw TripAccessException(error ?: "unknown")
    return Trip(
        travel = travel ?: throw TripAccessException("unknown"),
        traveler = traveler ?: throw TripAccessException("unknown"),
        bus = bus,
        activities = activities,
        services = services,
        media = media,
    )
}

/** The trip as JSON in the app's private preferences. */
class SharedPrefsTripStore(context: Context) : TripStore {
    private val prefs = context.getSharedPreferences("trip", Context.MODE_PRIVATE)

    override fun load(): SavedTrip? {
        val json = prefs.getString(KEY, null) ?: return null
        return try {
            tripJson.decodeFromString<SavedTrip>(json)
        } catch (_: SerializationException) {
            // Saved by an older version in a shape that no longer reads: ask for the code again.
            clear()
            null
        } catch (_: IllegalArgumentException) {
            clear()
            null
        }
    }

    override fun save(trip: SavedTrip) {
        prefs.edit().putString(KEY, tripJson.encodeToString(SavedTrip.serializer(), trip)).apply()
    }

    override fun clear() {
        prefs.edit().remove(KEY).apply()
    }

    private companion object {
        const val KEY = "saved_trip"
    }
}
