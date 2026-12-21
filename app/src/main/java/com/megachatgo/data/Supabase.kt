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
        get() {
            val candidate = runCatching { BuildConfig.SUPABASE_URL }.getOrNull()?.trim().orEmpty()
            return if ((candidate.startsWith("https://") || candidate.startsWith("http://")) &&
                candidate != "https://your-project.supabase.co" &&
                candidate.contains(".")
            ) {
                candidate
            } else {
                DEFAULT_SUPABASE_URL
            }
        }

    val supabaseKey: String
        get() {
            val candidate = runCatching { BuildConfig.SUPABASE_ANON_KEY }.getOrNull()?.trim().orEmpty()
            return if (candidate.isNotBlank() &&
                candidate != "MY_SUPABASE_ANON_KEY" &&
                candidate.length > 20
            ) {
                candidate
            } else {
                DEFAULT_SUPABASE_ANON_KEY
            }
        }

    val client by lazy {
        try {
            createSupabaseClient(
                supabaseUrl = supabaseUrl,
                supabaseKey = supabaseKey
            ) {
                install(Auth)
                install(Postgrest)
                install(Storage)
            }
        } catch (_: Exception) {
            createSupabaseClient(
                supabaseUrl = DEFAULT_SUPABASE_URL,
                supabaseKey = DEFAULT_SUPABASE_ANON_KEY
            ) {
                install(Auth)
                install(Postgrest)
                install(Storage)
            }
        }
    }
}
