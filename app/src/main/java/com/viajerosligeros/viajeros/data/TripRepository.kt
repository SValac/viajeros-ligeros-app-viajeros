package com.viajerosligeros.viajeros.data

import android.content.Context
import com.viajerosligeros.viajeros.data.model.RedeemResponse
import com.viajerosligeros.viajeros.data.model.SavedTrip
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.remote.supabase
import com.viajerosligeros.viajeros.ui.components.epochMsOf
import com.viajerosligeros.viajeros.ui.components.isTripOver
import io.github.jan.supabase.postgrest.postgrest
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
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

    /** Deletes the saved trip once [today] is after its return date, and stops its push notices. */
    fun clearIfOver(today: Long)

    /**
     * Newest `createdAt` (epoch ms) of the notices the traveler has seen; null before opening "Avisos" the first
     * time, so the notices sent before entering the code count as new.
     */
    val announcementsSeenAt: StateFlow<Long?>

    /** The traveler opened "Avisos": every notice they have now counts as seen. */
    fun markAnnouncementsSeen()

    /**
     * Links this phone's push [token] to the traveler with the saved phone and code. Does nothing without a trip, with
     * a revoked code, or when this token is already registered with this code; throws when the CRM refuses it.
     */
    suspend fun registerPushToken(token: String)
}

data class TripSync(val updatedAt: Long? = null, val codeRevoked: Boolean = false, val phone: String? = null)

/** The CRM refused the code; [code] is the RPC's error, e.g. `invalid_code` or `code_expired`. */
class TripAccessException(val code: String) : Exception(code)

/** The RPC calls, apart so tests can replace them. */
interface TripRemote {
    suspend fun redeem(phone: String, code: String): Trip

    /** Throws [TripAccessException] with the RPC's error when it says no. */
    suspend fun registerPushToken(phone: String, code: String, token: String)
}

/** This phone's FCM token, apart so tests can replace it. */
interface PushTokens {
    /** Null when there is none (no Google Play services, no network for the first one). */
    suspend fun current(): String?

    /** Drops the token, so the CRM stops sending to it (FCM answers UNREGISTERED and the CRM deletes it). */
    fun delete()
}

/** Where the trip is kept on the phone. */
interface TripStore {
    fun load(): SavedTrip?
    fun save(trip: SavedTrip)

    /** Deletes the trip and everything kept with it (seen notices, registered push token). */
    fun clear()

    fun loadSeenAt(): Long?
    fun saveSeenAt(value: Long?)

    /** "<code>:<token>" last registered with the CRM; it changes when either does. */
    fun loadPushKey(): String?
    fun savePushKey(value: String?)
}

class DefaultTripRepository(
    private val store: TripStore,
    private val remote: TripRemote,
    private val clock: () -> Long = System::currentTimeMillis,
    private val pushTokens: PushTokens? = null,
) : TripRepository {
    private var saved: SavedTrip? = store.load()
    private val _trip = MutableStateFlow(saved?.trip)
    override val trip: StateFlow<Trip?> = _trip.asStateFlow()
    private val _sync = MutableStateFlow(saved.toSync())
    override val sync: StateFlow<TripSync> = _sync.asStateFlow()
    private val _seenAt = MutableStateFlow(store.loadSeenAt())
    override val announcementsSeenAt: StateFlow<Long?> = _seenAt.asStateFlow()

    /**
     * One call to the CRM at a time (the screens, a push and the background sync all refresh), so an older answer
     * never overwrites a newer one. [clearIfOver] needs no lock: each write below checks the trip is still there.
     */
    private val calls = Mutex()

    override suspend fun redeem(phone: String, code: String) = calls.withLock {
        // The time the request started: an answer that crossed a change in the CRM never looks newer than it is.
        val startedAt = clock()
        val fresh = remote.redeem(phone, code)
        // A new trip: its notices, even the ones sent before entering the code, count as new.
        setSeenAt(null)
        save(SavedTrip(phone, code, fresh, updatedAt = startedAt))
        syncPushTokenQuietly()
    }

    override suspend fun refresh() = calls.withLock {
        val current = saved ?: return@withLock
        val startedAt = clock()
        val fresh = try {
            remote.redeem(current.phone, current.code)
        } catch (e: TripAccessException) {
            if (e.code == "code_revoked" && saved == current) save(current.copy(codeRevoked = true))
            throw e
        }
        // The trip may have been deleted while the call was running; never bring it back.
        if (saved == current) save(current.copy(trip = fresh, updatedAt = startedAt, codeRevoked = false))
        // Usually a no-op; it registers the token if an earlier try failed (offline) or the token changed.
        syncPushTokenQuietly()
    }

    override suspend fun replaceCode(code: String) = calls.withLock {
        val current = saved ?: return@withLock
        val startedAt = clock()
        val fresh = remote.redeem(current.phone, code)
        if (fresh.travel.id != current.trip.travel.id) throw TripAccessException("other_travel")
        if (saved == current) save(current.copy(code = code, trip = fresh, updatedAt = startedAt, codeRevoked = false))
        // The CRM deleted the tokens when it replaced the code: register again with the new one.
        syncPushTokenQuietly()
    }

    override fun clearIfOver(today: Long) {
        val travel = saved?.trip?.travel ?: return
        if (!isTripOver(today, travel)) return
        saved = null
        store.clear()
        _trip.value = null
        _sync.value = TripSync()
        _seenAt.value = null
        pushTokens?.delete()
    }

    override fun markAnnouncementsSeen() {
        val newest = saved?.trip?.announcements?.mapNotNull { epochMsOf(it.createdAt) }?.maxOrNull() ?: return
        if (newest > (_seenAt.value ?: Long.MIN_VALUE)) setSeenAt(newest)
    }

    override suspend fun registerPushToken(token: String) {
        val current = saved ?: return
        if (current.codeRevoked || token.isBlank()) return
        val key = "${current.code}:$token"
        if (store.loadPushKey() == key) return
        remote.registerPushToken(current.phone, current.code, token)
        if (saved?.code == current.code) store.savePushKey(key)
    }

    /** Push is a bonus: without it the notices still arrive with each refresh, so failures are ignored here. */
    private suspend fun syncPushTokenQuietly() {
        try {
            pushTokens?.current()?.let { registerPushToken(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    private fun setSeenAt(value: Long?) {
        _seenAt.value = value
        store.saveSeenAt(value)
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

/** Answer of `register_push_token`. */
@Serializable
internal data class RpcResult(val success: Boolean, val error: String? = null)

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

    override suspend fun registerPushToken(phone: String, code: String, token: String) {
        val body = supabase.postgrest.rpc(
            "register_push_token",
            buildJsonObject {
                put("p_phone", phone)
                put("p_code", code)
                put("p_token", token)
            },
        ).data
        val result = tripJson.decodeFromString<RpcResult>(body)
        if (!result.success) throw TripAccessException(result.error ?: "unknown")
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
        announcements = announcements,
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
        prefs.edit().remove(KEY).remove(SEEN_AT).remove(PUSH_KEY).apply()
    }

    // Apart from the trip, so saving a refreshed trip never overwrites them.
    override fun loadSeenAt(): Long? = if (prefs.contains(SEEN_AT)) prefs.getLong(SEEN_AT, 0L) else null

    override fun saveSeenAt(value: Long?) {
        prefs.edit().apply { if (value == null) remove(SEEN_AT) else putLong(SEEN_AT, value) }.apply()
    }

    override fun loadPushKey(): String? = prefs.getString(PUSH_KEY, null)

    override fun savePushKey(value: String?) {
        prefs.edit().putString(PUSH_KEY, value).apply()
    }

    private companion object {
        const val KEY = "saved_trip"
        const val SEEN_AT = "announcements_seen_at"
        const val PUSH_KEY = "push_key"
    }
}
