package com.viajerosligeros.viajeros.ui.access

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.viajerosligeros.viajeros.data.TripRepository
import com.viajerosligeros.viajeros.data.userMessage
import com.viajerosligeros.viajeros.theme.ViajerosLigerosTheme
import com.viajerosligeros.viajeros.ui.components.BackTopBar
import com.viajerosligeros.viajeros.ui.components.ErrorNote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import com.viajerosligeros.viajeros.ui.components.OfflineNote

/** The agency replaced the trip's code: only the code is asked, the phone is the saved one. */
class NewCodeViewModel(private val repository: TripRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(NewCodeUiState())
    val uiState: StateFlow<NewCodeUiState> = _uiState.asStateFlow()

    fun onCodeChange(value: String) {
        _uiState.update { it.copy(code = codeInput(value), error = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (!state.canSubmit) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                repository.replaceCode(state.code)
                _uiState.update { it.copy(done = true) }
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

data class NewCodeUiState(
    val code: String = "",
    val error: String? = null,
    val isLoading: Boolean = false,
    val done: Boolean = false,
) {
    val canSubmit: Boolean get() = !isLoading && code.length == CODE_LENGTH
}

@Composable
fun NewCodeScreen(
    viewModel: NewCodeViewModel,
    travelLabel: String,
    phone: String,
    isOnline: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) { if (state.done) onDone() }
    NewCodeContent(state, travelLabel, phone, viewModel::onCodeChange, viewModel::submit, onDone, modifier, isOnline)
}

@Composable
internal fun NewCodeContent(
    state: NewCodeUiState,
    travelLabel: String,
    phone: String,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isOnline: Boolean = true,
) {
    // Only the CRM can check the code: without signal the button waits for it.
    val canSubmit = state.canSubmit && isOnline
    Scaffold(modifier, topBar = { BackTopBar("Código nuevo", onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                "Tu agencia cambió el código de «$travelLabel». Escribe el nuevo para seguir recibiendo los cambios del viaje.",
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column {
                Text("Teléfono", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(phoneLabel(phone), style = MaterialTheme.typography.titleMedium)
            }
            state.error?.let { ErrorNote(it) }
            OutlinedTextField(
                value = state.code,
                onValueChange = onCodeChange,
                label = { Text("Código del viaje") },
                supportingText = { Text("6 letras y números.") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { if (canSubmit) onSubmit() }),
                modifier = Modifier.fillMaxWidth(),
            )
            if (!isOnline) OfflineNote("Conéctate a internet para revisar el código.")
            Button(onClick = onSubmit, enabled = canSubmit, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(if (state.isLoading) "Revisando…" else "Actualizar")
            }
            Text(
                "Tu viaje sigue guardado aunque no lo actualices.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** "341 108 2338" for the last 10 digits; anything else as typed. */
internal fun phoneLabel(phone: String): String =
    phone.takeLast(10).takeIf { it.length == 10 }?.let { "${it.take(3)} ${it.substring(3, 6)} ${it.drop(6)}" } ?: phone

@Preview(showBackground = true)
@Composable
private fun NewCodePreview() {
    ViajerosLigerosTheme { NewCodeContent(NewCodeUiState(), "Santuario Sierra Chincua", "3411082338", {}, {}, {}) }
}
