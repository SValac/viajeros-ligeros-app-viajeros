package com.viajerosligeros.viajeros.data.remote

import com.viajerosligeros.viajeros.BuildConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

/** Travelers have no account: the app only calls the CRM's public RPC with the publishable key. */
val supabase = createSupabaseClient(supabaseUrl = BuildConfig.SUPABASE_URL, supabaseKey = BuildConfig.SUPABASE_KEY) {
    install(Postgrest)
}
