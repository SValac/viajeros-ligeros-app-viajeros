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
        SessionViewModel(repo, today = { returnDay }).onAppStart()
        assertEquals(sampleTrip, repo.trip.value)
    }

    @Test
    fun startAfterTheReturnDayDeletesTheTripWithoutCallingTheCrm() {
        SessionViewModel(repo, today = { returnDay + 1 }).onAppStart()
        assertNull(repo.trip.value)
        assertEquals(emptyList<Pair<String, String>>(), remote.calls)
    }

    @Test
    fun theTripIsOnBetweenDepartureAndReturnOrWhenTheAgencySaysSo() {
        val travel = sampleTrip.travel
        val start = dayOf(travel.startDate)!!
        assertEquals(false, isOn(travel, start - 1))
        assertEquals(true, isOn(travel, start))
        assertEquals(true, isOn(travel, returnDay))
        assertEquals(false, isOn(travel, returnDay + 1))
        assertEquals(true, isOn(travel.copy(status = "in_progress"), start - 1))
        assertEquals(false, isOn(null, start))
    }
}
