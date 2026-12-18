package com.viajerosligeros.viajeros.ui.included

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.viajerosligeros.viajeros.data.model.Trip
import com.viajerosligeros.viajeros.data.model.TripService
import com.viajerosligeros.viajeros.data.sampleTrip
import com.viajerosligeros.viajeros.theme.ViajerosLigerosTheme
import com.viajerosligeros.viajeros.ui.components.BackTopBar
import com.viajerosligeros.viajeros.ui.components.LucideIcons
import com.viajerosligeros.viajeros.data.TripSync
import com.viajerosligeros.viajeros.ui.components.OfflineBanner

@Composable
fun IncludedScreen(trip: Trip, onBack: () -> Unit, sync: TripSync = TripSync(), isOnline: Boolean = true) {
    Scaffold(topBar = { BackTopBar("Qué incluye", onBack, subtitle = trip.travel.label) }) { padding ->
        Column(Modifier.padding(padding)) {
            if (!isOnline) OfflineBanner(sync.updatedAt, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
            IncludedContent(trip.services, Modifier.weight(1f))
        }
    }
}

@Composable
internal fun IncludedContent(services: List<TripService>, modifier: Modifier = Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (services.isEmpty()) {
            Text("La agencia aún no publica los servicios.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ServiceSection("Incluye", services.filter { it.included }, included = true)
        ServiceSection("No incluye", services.filterNot { it.included }, included = false)
    }
}

@Composable
private fun ServiceSection(title: String, services: List<TripService>, included: Boolean) {
    if (services.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            services.forEachIndexed { i, service ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                ServiceRow(service, included)
            }
        }
    }
}

@Composable
private fun ServiceRow(service: TripService, included: Boolean) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val (container, tint) = if (included) {
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        }
        Box(Modifier.size(28.dp).background(container, CircleShape), contentAlignment = Alignment.Center) {
            Icon(
                if (included) LucideIcons.Check else LucideIcons.X,
                contentDescription = if (included) "Incluido" else "No incluido",
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
        }
        Column(Modifier.weight(1f).padding(top = 3.dp)) {
            Text(service.name, style = MaterialTheme.typography.titleSmall)
            service.description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun IncludedPreview() {
    ViajerosLigerosTheme { IncludedScreen(sampleTrip, onBack = {}) }
}
