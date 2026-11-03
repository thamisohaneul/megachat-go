package com.megachatgo.data

import com.example.BuildConfig
import io.github.`jan-tennert`.supabase.createSupabaseClient
import io.github.`jan-tennert`.supabase.auth.Auth
import io.github.`jan-tennert`.supabase.postgrest.Postgrest
import io.github.`jan-tennert`.supabase.storage.Storage

/**
 * MegaChat Go Supabase configuration & client bridge for `https://oytqbkxndblzhouumiuo.supabase.co`.
 * Connects Auth, Postgrest, and Storage capabilities via BuildConfig (configured in the AI Studio Secrets panel).
 */
object Supabase {
    const val DEFAULT_SUPABASE_URL = "https://oytqbkxndblzhouumiuo.supabase.co"
    const val DEFAULT_SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im95dHFia3huZGJsemhvdXVtaXVvIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTE1NzI3MjQsImV4cCI6MjEwNzE0ODcyNH0.TJiXLu5_QEEpdSVddbIPvq0LavxIjX5K5xqG8wl8f58"

    val supabaseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().takeIf {
            it.isNotBlank() && it != "https://your-project.supabase.co"
        } ?: DEFAULT_SUPABASE_URL

    val supabaseKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim().takeIf {
            it.isNotBlank() && it != "MY_SUPABASE_ANON_KEY"
        } ?: DEFAULT_SUPABASE_ANON_KEY

    val client = createSupabaseClient(
        supabaseUrl = supabaseUrl,
        supabaseKey = supabaseKey
    ) {
        install(Auth)
        install(Postgrest)
        install(Storage)
    }
}
