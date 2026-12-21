package com.example.network

import kotlinx.serialization.Serializable

@Serializable
data class SupabaseUserChatThemeRow(
    val id: String? = null,
    val user_id: String = "",
    val chat_id: String = "",
    val theme_id: String? = null,
    val bubble_id: String? = null,
    val updated_at: String? = null
)
