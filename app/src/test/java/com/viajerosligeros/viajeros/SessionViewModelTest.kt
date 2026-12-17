package com.viajerosligeros.viajeros

import com.viajerosligeros.viajeros.data.DefaultTripRepository
import com.viajerosligeros.viajeros.data.FakeTripRemote
import com.viajerosligeros.viajeros.data.FakeTripStore
import com.viajerosligeros.viajeros.data.model.SavedTrip
import com.viajerosligeros.viajeros.data.sampleTrip
import com.viajerosligeros.viajeros.ui.components.dayOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModelTest {
    private val returnDay = dayOf(sampleTrip.travel.endDate)!!
    private val remote = FakeTripRemote()
    private val repo = DefaultTripRepository(FakeTripStore(SavedTrip("3125550148", "MX4K7Q", sampleTrip)), remote)

    @Before fun setup() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun offlineStartKeepsTheSavedTrip() {
        remote.error = IOException()
        SessionViewModel(repo).onAppStart(returnDay)
        assertEquals(sampleTrip, repo.trip.value)
    }

    @Test
    fun startAfterTheReturnDayDeletesTheTripWithoutCallingTheCrm() {
        SessionViewModel(repo).onAppStart(returnDay + 1)
        assertNull(repo.trip.value)
        assertEquals(emptyList<Pair<String, String>>(), remote.calls)
    }
}
