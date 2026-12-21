package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.network.SupabaseClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MegaAICopilotViewModel : ViewModel() {
    private val _chatState = MutableStateFlow("")
    val chatState: StateFlow<String> = _chatState.asStateFlow()

    fun sendMessage(message: String) {
        val trimmed = message.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            try {
                val uid = SupabaseClient.auth.currentUserOrNull()?.id.orEmpty()
                if (uid.isBlank()) {
                    _chatState.value = "Check your Internet connection and try again"
                    return@launch
                }
                val existingChatId = SupabaseClient.fetchAiChatsForUser(uid)
                    .firstOrNull { it.chat_id.isNotBlank() }
                    ?.chat_id
                    ?.trim()
                    ?: "chat_mega_ai"
                val result = SupabaseClient.callMegaAiEdgeFunction(
                    message = trimmed,
                    chatId = existingChatId,
                    userId = uid
                )
                result.onSuccess { resp ->
                    _chatState.value = resp.reply
                }.onFailure { err ->
                    Log.e("MegaAICopilotVM", "megaai edge function error", err)
                    _chatState.value = "Check your Internet connection and try again"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MegaAICopilotVM", "megaai edge function error", e)
                _chatState.value = "Check your Internet connection and try again"
            }
        }
    }
}
