package com.viajerosligeros.viajeros.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/** "Sin conexión · Mostrando lo guardado, actualizado hace 3 h": the same words as the coordinator app. */
@Composable
fun OfflineBanner(updatedAt: Long?, modifier: Modifier = Modifier, now: Long = System.currentTimeMillis()) =
    OfflineNote("Mostrando lo guardado" + updatedAt?.let { ", actualizado ${updatedAgo(it, now)}" }.orEmpty(), modifier)

/** "Sin conexión · <what>", e.g. why a button that needs the CRM is off. */
@Composable
fun OfflineNote(what: String, modifier: Modifier = Modifier) {
    val text = buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("Sin conexión") }
        append(" · $what")
    }
    Notice(text, LucideIcons.WifiOff, modifier)
}

/** "hace un momento", "hace 5 min", "hace 3 h", "hace 1 día", "hace 2 días". */
fun updatedAgo(at: Long, now: Long): String {
    val minutes = ((now - at) / 60_000).coerceAtLeast(0)
    return when {
        minutes < 1 -> "hace un momento"
        minutes < 60 -> "hace $minutes min"
        minutes < 24 * 60 -> "hace ${minutes / 60} h"
        minutes < 48 * 60 -> "hace 1 día"
        else -> "hace ${minutes / (24 * 60)} días"
    }
}
