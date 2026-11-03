package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MegaAICopilotViewModel : ViewModel() {
    private val generativeModel = GenerativeModel(
        modelName = "gemini-1.5-flash",
        apiKey = BuildConfig.GEMINI_API_KEY
    )

    private val _chatState = MutableStateFlow<String>("")
    val chatState: StateFlow<String> = _chatState

    fun sendMessage(message: String) {
        viewModelScope.launch {
            try {
                val response = generativeModel.generateContent(message)
                _chatState.value = response.text ?: "No response"
            } catch (e: Exception) {
                _chatState.value = "Error: ${e.message}"
            }
        }
    }
}
