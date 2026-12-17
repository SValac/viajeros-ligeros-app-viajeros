package com.viajerosligeros.viajeros.ui.components

import com.viajerosligeros.viajeros.data.model.TripTravel
import java.util.Calendar
import java.util.TimeZone

/*
 * Dates for the trip screens, same helpers as the coordinator app. The CRM stores plain days (`yyyy-MM-dd`), so they
 * are handled as day numbers (days since 1970-01-01) with no time zone math. java.time needs API 26 and the app
 * supports 24, hence Calendar.
 */

private const val DAY_MS = 24 * 60 * 60 * 1000L
private val MONTHS = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")
private val WEEKDAYS = listOf("dom", "lun", "mar", "mié", "jue", "vie", "sáb")

private fun utc(): Calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))

/** Day number of a `yyyy-MM-dd` value (extra characters after the date are ignored); null when it does not parse. */
fun dayOf(iso: String?): Long? {
    val parts = iso?.take(10)?.split("-")?.mapNotNull(String::toIntOrNull) ?: return null
    if (parts.size != 3) return null
    val (y, m, d) = parts
    return utc().apply { clear(); set(y, m - 1, d) }.timeInMillis / DAY_MS
}

/** Today's day number on the phone's own calendar. */
fun today(): Long {
    val local = Calendar.getInstance()
    return utc().apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis / DAY_MS
}

private fun calendar(day: Long): Calendar = utc().apply { timeInMillis = day * DAY_MS }

/** "jue 18" */
fun weekdayDay(day: Long): String = calendar(day).let { "${WEEKDAYS[it.get(Calendar.DAY_OF_WEEK) - 1]} ${it.get(Calendar.DAY_OF_MONTH)}" }

/** "jue 18 dic" */
fun weekdayDate(day: Long): String = "${weekdayDay(day)} ${MONTHS[calendar(day).get(Calendar.MONTH)]}"

/** Length of the trip counting both ends: a Friday-to-Sunday trip is 3 days. */
fun tripDays(start: Long, end: Long?): Int = ((end ?: start) - start + 1).toInt().coerceAtLeast(1)

fun daysLabel(days: Int): String = if (days == 1) "1 día" else "$days días"

/** "Sale hoy", "Sale mañana", "Sale en 5 días"; null once the trip has started. */
fun departureLabel(today: Long, start: Long): String? = when (val left = start - today) {
    0L -> "Sale hoy"
    1L -> "Sale mañana"
    in 2L..Long.MAX_VALUE -> "Sale en $left días"
    else -> null
}

/**
 * True from the day after the return date (or after the departure when the trip has no return date): the saved trip
 * is deleted then. A trip without dates never ends on its own.
 */
fun isTripOver(today: Long, travel: TripTravel): Boolean {
    val last = dayOf(travel.endDate) ?: dayOf(travel.startDate) ?: return false
    return today > last
}

/** Itinerary day to open on: today's day while the trip runs, otherwise the first day with activities. */
fun initialDay(days: List<Int>, start: Long?, today: Long): Int {
    val current = start?.let { (today - it + 1).toInt() }
    return if (current != null && current in days) current else days.firstOrNull() ?: 1
}
