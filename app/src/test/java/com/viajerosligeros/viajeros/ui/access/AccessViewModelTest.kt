package com.viajerosligeros.viajeros.ui.access

import com.viajerosligeros.viajeros.data.DefaultTripRepository
import com.viajerosligeros.viajeros.data.FakeTripRemote
import com.viajerosligeros.viajeros.data.FakeTripStore
import com.viajerosligeros.viajeros.data.TripAccessException
import com.viajerosligeros.viajeros.data.sampleTrip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccessViewModelTest {
    private val remote = FakeTripRemote()
    private val repo = DefaultTripRepository(FakeTripStore(), remote)
    private val vm = AccessViewModel(repo)

    @Before fun setup() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun inputsAreCleanedUp() {
        assertEquals("3125550148", phoneInput("312 555-0148"))
        assertEquals("MX4K7Q", codeInput("mx-4k 7q9"))
        assertEquals("BC", codeInput("ábc"))
    }

    @Test
    fun needsTenDigitsAndSixCharacters() {
        vm.onPhoneChange("312555014")
        vm.onCodeChange("MX4K7Q")
        assertFalse(vm.uiState.value.canSubmit)
        vm.onPhoneChange("3125550148")
        assertTrue(vm.uiState.value.canSubmit)
    }

    @Test
    fun goodCodeSavesTheTrip() {
        vm.onPhoneChange("3125550148")
        vm.onCodeChange("mx4k7q")
        vm.submit()
        assertEquals(listOf("3125550148" to "MX4K7Q"), remote.calls)
        assertEquals(sampleTrip, repo.trip.value)
        assertNull(vm.uiState.value.error)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun refusedCodeShowsTheCrmReason() {
        remote.error = TripAccessException("phone_not_registered")
        vm.onPhoneChange("3125550184")
        vm.onCodeChange("MX4K7Q")
        vm.submit()
        assertEquals("Este teléfono no está registrado en ese viaje. Revisa el número o pregunta a tu agencia.", vm.uiState.value.error)
        vm.onPhoneChange("3125550148")
        assertNull(vm.uiState.value.error)
    }
}
