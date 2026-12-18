package com.viajerosligeros.viajeros.data

import io.github.jan.supabase.exceptions.RestException
import java.io.IOException

/** Short text for the user, in Spanish; never a stack trace or a URL. */
fun Throwable.userMessage(): String = when (this) {
    is TripAccessException -> ACCESS_ERRORS[code] ?: "No se pudo abrir el viaje. Intenta de nuevo."
    is RestException -> error
    else -> if (isNetworkError()) "Sin conexión." else message ?: "Error desconocido"
}

/**
 * No signal, a timeout or a dead DNS: an [IOException] somewhere in the causes (supabase-kt's HttpRequestException
 * is one). Then the saved trip is still good; a refusal from the CRM is a [TripAccessException] instead.
 */
fun Throwable.isNetworkError(): Boolean = generateSequence(this) { it.cause }.any { it is IOException }

/** Errors of `redeem_travel_access`, worded as in the Design artifact ("Acceso · error"). */
private val ACCESS_ERRORS = mapOf(
    "invalid_phone" to "El teléfono debe tener 10 dígitos.",
    "invalid_code" to "El código no es correcto.",
    "too_many_attempts" to "Demasiados intentos, espera 15 minutos.",
    "phone_not_registered" to "Este teléfono no está registrado en ese viaje. Revisa el número o pregunta a tu agencia.",
    "code_revoked" to "Ese código ya no sirve, pide el nuevo.",
    "code_expired" to "El código venció: el viaje terminó.",
    "travel_not_eligible" to "El viaje aún no está disponible.",
    // Not from the CRM: the new code opened a different trip (see TripRepository.replaceCode).
    "other_travel" to "Ese código es de otro viaje. Revisa con tu coordinador.",
)
