package com.viajerosligeros.viajeros.ui.access

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.viajerosligeros.viajeros.R
import com.viajerosligeros.viajeros.theme.Navy50
import com.viajerosligeros.viajeros.theme.Navy900
import com.viajerosligeros.viajeros.theme.ViajerosLigerosTheme
import com.viajerosligeros.viajeros.ui.components.ErrorNote
import com.viajerosligeros.viajeros.ui.components.LightStatusBarIcons
import com.viajerosligeros.viajeros.ui.components.OfflineNote

private const val PRIVACY_URL = "https://viajeros-ligeros.app/privacidad"
private const val TERMS_URL = "https://viajeros-ligeros.app/terminos"

@Composable
fun AccessScreen(viewModel: AccessViewModel, isOnline: Boolean, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AccessContent(state, viewModel::onPhoneChange, viewModel::onCodeChange, viewModel::submit, modifier, isOnline)
}

@Composable
internal fun AccessContent(
    state: AccessUiState,
    onPhoneChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    isOnline: Boolean = true,
) {
    // Only the CRM can check the code: without signal the button waits for it.
    val canSubmit = state.canSubmit && isOnline
    val uriHandler = LocalUriHandler.current
    LightStatusBarIcons()
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState())) {
        // Navy header with the agency's feather, as in the coordinator app's login.
        Column(
            Modifier.fillMaxWidth().background(Navy900).statusBarsPadding().padding(top = 8.dp, bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(painterResource(R.drawable.logo_viajeros_ligeros), contentDescription = "Logo de Viajeros Ligeros", Modifier.size(168.dp))
            Text(
                "VIAJEROS LIGEROS",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.5.sp),
                color = Navy50,
                modifier = Modifier.offset(y = (-24).dp),
            )
        }
        Column(
            Modifier
                .offset(y = (-24).dp)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text("Hola, viajero", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Entra con tu teléfono y el código de tu viaje.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            state.error?.let { ErrorNote(it) }
            OutlinedTextField(
                value = state.phone,
                onValueChange = onPhoneChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Teléfono") },
                supportingText = { Text("El que diste al reservar, a 10 dígitos.") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                enabled = !state.isLoading,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
            )
            OutlinedTextField(
                value = state.code,
                onValueChange = onCodeChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Código del viaje") },
                supportingText = { Text("6 letras y números.") },
                textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 6.sp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Ascii,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { if (canSubmit) onSubmit() }),
                enabled = !state.isLoading,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
            )
            if (!isOnline) OfflineNote("Conéctate a internet para entrar con tu código.")
            Button(onClick = onSubmit, enabled = canSubmit, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                if (state.isLoading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Ver mi viaje")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "¿No tienes el código? Pídeselo a tu agencia o a tu coordinador.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                // Google Play asks for the privacy policy inside the app; without a browser the tap does nothing.
                // Side by side; with a large font the second link wraps instead of being cut.
                FlowRow(horizontalArrangement = Arrangement.Center) {
                    TextButton({ runCatching { uriHandler.openUri(PRIVACY_URL) } }) { Text("Aviso de privacidad") }
                    TextButton({ runCatching { uriHandler.openUri(TERMS_URL) } }) { Text("Términos de servicio") }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AccessPreview() {
    ViajerosLigerosTheme { AccessContent(AccessUiState(phone = "3125550148", code = "MX4K7Q"), {}, {}, {}) }
}

@Preview(showBackground = true)
@Composable
private fun AccessErrorPreview() {
    ViajerosLigerosTheme {
        AccessContent(
            AccessUiState(phone = "3125550184", code = "MX4K7Q", error = "El teléfono o el código no son correctos."),
            {}, {}, {},
        )
    }
}
