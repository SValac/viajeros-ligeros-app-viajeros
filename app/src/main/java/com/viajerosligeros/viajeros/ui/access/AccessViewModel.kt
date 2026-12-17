package com.viajerosligeros.viajeros.ui.access

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.viajerosligeros.viajeros.data.TripRepository
import com.viajerosligeros.viajeros.data.userMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/** Phone + trip code form. On success the repository saves the trip and the navigation moves to "Mi viaje". */
class AccessViewModel(private val repository: TripRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(AccessUiState())
    val uiState: StateFlow<AccessUiState> = _uiState.asStateFlow()

    fun onPhoneChange(value: String) {
        _uiState.update { it.copy(phone = phoneInput(value), error = null) }
    }

    fun onCodeChange(value: String) {
        _uiState.update { it.copy(code = codeInput(value), error = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (!state.canSubmit) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                repository.redeem(state.phone, state.code)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.userMessage()) }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}

data class AccessUiState(
    val phone: String = "",
    val code: String = "",
    val error: String? = null,
    val isLoading: Boolean = false,
) {
    val canSubmit: Boolean get() = !isLoading && phone.length >= 10 && code.length == CODE_LENGTH
}

const val CODE_LENGTH = 6

/** Digits only; room for a country code (+52) since the CRM compares the last 10 digits. */
internal fun phoneInput(value: String): String = value.filter { it in '0'..'9' }.take(13)

/** The CRM's codes are 6 letters and numbers; they are stored in capitals. */
internal fun codeInput(value: String): String =
    value.filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }.uppercase().take(CODE_LENGTH)
