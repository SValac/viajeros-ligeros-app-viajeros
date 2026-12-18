package com.viajerosligeros.viajeros.theme

import android.content.Context

/** The traveler's choice with the top-right button of "Mi viaje"; null until the first tap, then the phone's setting rules. */
object ThemePreference {
  private const val PREFS = "app"
  private const val KEY = "dark_theme"

  fun load(context: Context): Boolean? {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    return if (prefs.contains(KEY)) prefs.getBoolean(KEY, false) else null
  }

  fun save(context: Context, dark: Boolean) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, dark).apply()
  }
}
