package io.github.`jan-tennert`.supabase

import com.example.network.SupabaseClient
import io.github.`jan-tennert`.supabase.auth.Auth
import io.github.`jan-tennert`.supabase.postgrest.Postgrest
import io.github.`jan-tennert`.supabase.storage.Storage

class SupabaseClientBuilder {
    fun install(plugin: Any) {}
}

fun createSupabaseClient(
    supabaseUrl: String,
    supabaseKey: String,
    block: SupabaseClientBuilder.() -> Unit = {}
): SupabaseClient {
    SupabaseClientBuilder().apply(block)
    return SupabaseClient
}
