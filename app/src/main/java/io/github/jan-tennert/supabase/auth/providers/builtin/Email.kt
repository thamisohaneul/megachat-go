package io.github.`jan-tennert`.supabase.auth.providers.builtin

import kotlinx.serialization.json.JsonObject

object Email {
    class Config {
        var email: String = ""
        var password: String = ""
        var data: JsonObject? = null
    }
}
