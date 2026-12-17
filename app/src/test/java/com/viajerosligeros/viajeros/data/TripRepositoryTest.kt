package com.viajerosligeros.viajeros.data

import com.viajerosligeros.viajeros.data.model.SavedTrip
import com.viajerosligeros.viajeros.ui.components.dayOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class TripRepositoryTest {
    private val returnDay = dayOf(sampleTrip.travel.endDate)!!

    @Test
    fun startsWithTheSavedTrip() {
        val repo = DefaultTripRepository(FakeTripStore(SavedTrip("3125550148", "MX4K7Q", sampleTrip)), FakeTripRemote())
        assertEquals(sampleTrip, repo.trip.value)
    }

    @Test
    fun redeemSavesTheTripWithPhoneAndCode() = runTest {
        val store = FakeTripStore()
        val repo = DefaultTripRepository(store, FakeTripRemote(), clock = { 500L })
        repo.redeem("3125550148", "MX4K7Q")
        assertEquals(sampleTrip, repo.trip.value)
        assertEquals(SavedTrip("3125550148", "MX4K7Q", sampleTrip, updatedAt = 500L), store.saved)
    }

    @Test
    fun refusedCodeSavesNothing() = runTest {
        val store = FakeTripStore()
        val repo = DefaultTripRepository(store, FakeTripRemote(error = TripAccessException("invalid_code")))
        assertThrows(TripAccessException::class.java) { kotlinx.coroutines.runBlocking { repo.redeem("3125550148", "AAAAAA") } }
        assertNull(repo.trip.value)
        assertNull(store.saved)
    }

    @Test
    fun refreshUsesTheSavedCodeAndKeepsTheTripWhenOffline() = runTest {
        val remote = FakeTripRemote()
        val repo = DefaultTripRepository(FakeTripStore(SavedTrip("3125550148", "MX4K7Q", sampleTrip)), remote)
        val changed = sampleTrip.copy(activities = emptyList())
        remote.trip = changed
        repo.refresh()
        assertEquals(listOf("3125550148" to "MX4K7Q"), remote.calls)
        assertEquals(changed, repo.trip.value)

        remote.error = IOException()
        assertThrows(IOException::class.java) { kotlinx.coroutines.runBlocking { repo.refresh() } }
        assertEquals(changed, repo.trip.value)
    }

    @Test
    fun refreshWithoutTripCallsNothing() = runTest {
        val remote = FakeTripRemote()
        DefaultTripRepository(FakeTripStore(), remote).refresh()
        assertEquals(emptyList<Pair<String, String>>(), remote.calls)
    }

    @Test
    fun tripStaysOnReturnDayAndGoesTheDayAfter() {
        val store = FakeTripStore(SavedTrip("3125550148", "MX4K7Q", sampleTrip))
        val repo = DefaultTripRepository(store, FakeTripRemote())
        repo.clearIfOver(returnDay)
        assertEquals(sampleTrip, repo.trip.value)

        repo.clearIfOver(returnDay + 1)
        assertNull(repo.trip.value)
        assertNull(store.saved)
    }

    @Test
    fun refreshRecordsTheTimeAndARevokedCodeKeepsTheTrip() = runTest {
        val store = FakeTripStore(SavedTrip("3125550148", "MX4K7Q", sampleTrip))
        val remote = FakeTripRemote()
        val repo = DefaultTripRepository(store, remote, clock = { 1_000L })
        repo.refresh()
        assertEquals(TripSync(updatedAt = 1_000L, codeRevoked = false, phone = "3125550148"), repo.sync.value)

        remote.error = TripAccessException("code_revoked")
        assertThrows(TripAccessException::class.java) { kotlinx.coroutines.runBlocking { repo.refresh() } }
        assertEquals(sampleTrip, repo.trip.value)
        assertEquals(true, repo.sync.value.codeRevoked)
        assertEquals(true, store.saved?.codeRevoked)
    }

    @Test
    fun aNewCodeOfTheSameTripReplacesTheOldOne() = runTest {
        val store = FakeTripStore(SavedTrip("3125550148", "MX4K7Q", sampleTrip, codeRevoked = true))
        val remote = FakeTripRemote()
        val repo = DefaultTripRepository(store, remote, clock = { 2_000L })
        repo.replaceCode("NEW123")
        assertEquals(listOf("3125550148" to "NEW123"), remote.calls)
        assertEquals(SavedTrip("3125550148", "NEW123", sampleTrip, updatedAt = 2_000L), store.saved)
        assertEquals(false, repo.sync.value.codeRevoked)
    }

    @Test
    fun aCodeOfAnotherTripIsRefused() = runTest {
        val saved = SavedTrip("3125550148", "MX4K7Q", sampleTrip, codeRevoked = true)
        val store = FakeTripStore(saved)
        val other = sampleTrip.copy(travel = sampleTrip.travel.copy(id = "otro"))
        val repo = DefaultTripRepository(store, FakeTripRemote(trip = other))
        val e = assertThrows(TripAccessException::class.java) { kotlinx.coroutines.runBlocking { repo.replaceCode("OTRO12") } }
        assertEquals("other_travel", e.code)
        assertEquals(saved, store.saved)
    }
}
