package com.viajerosligeros.viajeros.ui.announcements

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.viajerosligeros.viajeros.theme.Navy900
import com.viajerosligeros.viajeros.theme.Sea700
import com.viajerosligeros.viajeros.theme.Sea800
import com.viajerosligeros.viajeros.theme.ViajerosLigerosTheme
import com.viajerosligeros.viajeros.ui.components.LucideIcons

private const val PREFS = "app"
private const val ASKED = "notifications_asked"

/** Android 13+ needs the traveler's OK to show notifications; it is asked once, after entering the code. */
fun shouldAskNotifications(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
        !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ASKED, false)

fun markNotificationsAsked(context: Context) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(ASKED, true).apply()
}

/** Why the app wants notifications, then Android's own prompt. Either answer goes on to the trip. */
@Composable
fun NotificationsPermissionScreen(onDone: () -> Unit) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onDone() }
    NotificationsPermissionContent(
        onAccept = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else onDone()
        },
        onLater = onDone,
    )
}

@Composable
internal fun NotificationsPermissionContent(onAccept: () -> Unit, onLater: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        // The outer ring is wider than the box and gets cut by it, as in the design.
        Box(
            Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(24.dp)).background(Navy900),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.requiredSize(260.dp).background(Sea800.copy(alpha = 0.6f), CircleShape))
            Box(Modifier.size(170.dp).background(Sea700, CircleShape))
            Icon(LucideIcons.Bell, null, Modifier.size(72.dp), tint = Color.White)
        }
        Text(
            "Entérate al momento de los cambios", style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 28.dp),
        )
        Text(
            "Tu coordinador te avisará por aquí durante el viaje. Activa las notificaciones para que te lleguen aunque " +
                "la app esté cerrada.",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
        Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Reason(LucideIcons.Clock, "Cambios de horario")
            Reason(LucideIcons.MapPin, "Dónde nos reunimos")
            Reason(LucideIcons.Megaphone, "Avisos de tu coordinador")
        }
        Spacer(Modifier.height(32.dp))
        Button(onClick = onAccept, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Activar notificaciones") }
        TextButton(onClick = onLater, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp)) { Text("Ahora no") }
        Text(
            "Los avisos siempre están en Mi viaje › Avisos.", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
}

@Composable
private fun Reason(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(32.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true, heightDp = 844)
@Composable
private fun NotificationsPermissionPreview() {
    ViajerosLigerosTheme { NotificationsPermissionContent(onAccept = {}, onLater = {}) }
}
