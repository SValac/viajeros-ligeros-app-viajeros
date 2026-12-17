package com.viajerosligeros.viajeros.data

import com.viajerosligeros.viajeros.data.model.SavedTrip
import com.viajerosligeros.viajeros.ui.components.dayOf
import com.viajerosligeros.viajeros.ui.components.epochMsOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

class PushTokenTest {
    private val saved = SavedTrip("3125550148", "MX4K7Q", sampleTrip)

    @Test
    fun withoutTripNothingIsRegistered() = runTest {
        val remote = FakeTripRemote()
        DefaultTripRepository(FakeTripStore(), remote).registerPushToken("tok-1")
        assertEquals(emptyList<Any>(), remote.tokenCalls)
    }

    @Test
    fun redeemRegistersTheTokenOnceForThatCode() = runTest {
        val store = FakeTripStore()
        val remote = FakeTripRemote()
        val repo = DefaultTripRepository(store, remote, pushTokens = FakePushTokens())
        repo.redeem("3125550148", "MX4K7Q")
        repo.refresh()
        assertEquals(listOf(Triple("3125550148", "MX4K7Q", "tok-1")), remote.tokenCalls)
        assertEquals("MX4K7Q:tok-1", store.pushKey)
    }

    @Test
    fun aFailedRegistrationDoesNotBreakRedeemAndIsRetriedOnRefresh() = runTest {
        val store = FakeTripStore()
        val remote = FakeTripRemote().apply { tokenError = IOException() }
        val repo = DefaultTripRepository(store, remote, pushTokens = FakePushTokens())
        repo.redeem("3125550148", "MX4K7Q")
        assertEquals(sampleTrip, repo.trip.value)
        assertNull(store.pushKey)

        remote.tokenError = null
        repo.refresh()
        assertEquals(2, remote.tokenCalls.size)
        assertEquals("MX4K7Q:tok-1", store.pushKey)
    }

    @Test
    fun aNewCodeOrANewTokenRegistersAgain() = runTest {
        val store = FakeTripStore(saved).apply { pushKey = "MX4K7Q:tok-1" }
        val remote = FakeTripRemote()
        val repo = DefaultTripRepository(store, remote, pushTokens = FakePushTokens())
        repo.replaceCode("NEW123")
        repo.registerPushToken("tok-2")
        assertEquals(
            listOf(Triple("3125550148", "NEW123", "tok-1"), Triple("3125550148", "NEW123", "tok-2")),
            remote.tokenCalls,
        )
    }

    @Test
    fun aRevokedCodeRegistersNothing() = runTest {
        val remote = FakeTripRemote()
        DefaultTripRepository(FakeTripStore(saved.copy(codeRevoked = true)), remote).registerPushToken("tok-1")
        assertEquals(emptyList<Any>(), remote.tokenCalls)
    }

    @Test
    fun theEndedTripDropsTheTokenAndTheSeenMark() {
        val store = FakeTripStore(saved).apply { seenAt = 5L; pushKey = "MX4K7Q:tok-1" }
        val tokens = FakePushTokens()
        val repo = DefaultTripRepository(store, FakeTripRemote(), pushTokens = tokens)
        repo.clearIfOver(dayOf(sampleTrip.travel.endDate)!! + 1)
        assertEquals(1, tokens.deleted)
        assertNull(store.seenAt)
        assertNull(store.pushKey)
        assertNull(repo.announcementsSeenAt.value)
    }

    @Test
    fun openingAvisosMarksTheNewestAndRedeemStartsOver() = runTest {
        val store = FakeTripStore(saved)
        val repo = DefaultTripRepository(store, FakeTripRemote())
        repo.markAnnouncementsSeen()
        val newest = epochMsOf(sampleTrip.announcements.first().createdAt)
        assertEquals(newest, repo.announcementsSeenAt.value)
        assertEquals(newest, store.seenAt)

        repo.redeem("3125550148", "MX4K7Q")
        assertNull(repo.announcementsSeenAt.value)
    }
}
