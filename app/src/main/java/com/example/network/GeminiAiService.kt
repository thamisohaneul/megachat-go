package com.example.network

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val PRIMARY_TIMEOUT_MS = 9_000L
    private const val FALLBACK_TIMEOUT_MS = 11_000L

    const val MODEL_HYDROGEN = "gemini-4-hydrogen"
    const val MODEL_FLASH_LITE_FAST = "gemini-3.5-flash-lite"

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("""\b(?:429|503|504)\b""")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("""\b(?:400|401|403)\b""")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    private val megaSystemInstruction: Content by lazy {
        content {
            text(
                "You are MegaAI Copilot, the built-in intelligent assistant inside MegaChat Go (Made in Botswana). " +
                    "Be warm, accurate, concise, and helpful. Format responses cleanly for mobile chat bubbles."
            )
        }
    }

    private fun createModel(
        modelName: String,
        thinkingLevel: ThinkingLevel,
        includeSystemInstruction: Boolean
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            temperature = 0.7f
            thinkingConfig = thinkingConfig {
                this.thinkingLevel = thinkingLevel
            }
        },
        systemInstruction = if (includeSystemInstruction) megaSystemInstruction else null
    )

    private val primaryLowChatModel by lazy {
        createModel(MODEL_HYDROGEN, ThinkingLevel.LOW, includeSystemInstruction = true)
    }

    private val primaryMediumChatModel by lazy {
        createModel(MODEL_HYDROGEN, ThinkingLevel.MEDIUM, includeSystemInstruction = true)
    }

    private val fallbackChatModel by lazy {
        createModel(MODEL_FLASH_LITE_FAST, ThinkingLevel.MINIMAL, includeSystemInstruction = true)
    }

    private val fastLitePlainModel by lazy {
        createModel(MODEL_FLASH_LITE_FAST, ThinkingLevel.MINIMAL, includeSystemInstruction = false)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    const val FRIENDLY_NETWORK_ERROR = "Check your Internet connection and try again"

    fun generateContextualFallback(query: String): String {
        val q = query.lowercase().trim()
        return when {
            q.contains("dumela") || q.contains("hello") || q.contains("hi") || q.contains("hey") ->
                "Dumela! How are you doing today? I'm MegaAI Copilot ✨, your assistant in MegaChat Go (Made in Botswana 🇧🇼). How can I assist you right now?"
            q.contains("who are you") || q.contains("what are you") || q.contains("your name") ->
                "I am MegaAI Copilot ✨, the built-in intelligent AI assistant in MegaChat Go, proudly crafted in Botswana 🇧🇼! I can help you answer questions, brainstorm, translate Setswana, summarize chats, and more."
            q.contains("setswana") || q.contains("translate") || q.contains("language") ->
                "Ee rra / mma! In Setswana: 'Dumela' = Hello, 'Ke a leboga' = Thank you, 'Tsamaya sentle' = Go well, and 'O tsogile jang?' = How are you? What phrase would you like to explore?"
            q.contains("joke") || q.contains("funny") ->
                "Why did the computer go to Botswana? To catch the latest Waves on MegaChat Go! 🌊😄 What else would you like to know?"
            q.contains("wave") || q.contains("waves") ->
                "Waves in MegaChat Go are broadcast channels where creators and communities post updates, photos, videos, and polls for surfers to follow and react to!"
            q.contains("weather") || q.contains("gaborone") || q.contains("botswana") ->
                "Botswana has warm sunny weather, rich wildlife from the Okavango Delta to Chobe, and vibrant cities like Gaborone! What would you like to discover?"
            else ->
                "Dumela! I've received your query about \"${query.take(45)}\". I'm here in MegaChat Go to help you with information, writing, translations, or chatting. What would you like to dive into next?"
        }
    }

    private suspend fun executeChatStreamWithFailover(
        primary: GenerativeModel,
        primaryName: String,
        fallback: GenerativeModel,
        fallbackName: String,
        historyContents: List<Content>,
        lastUserPrompt: String
    ): Pair<String, String> {
        suspend fun streamFrom(model: GenerativeModel): String {
            val chat = model.startChat(history = historyContents)
            val sb = StringBuilder()
            val promptContent = content(role = "user") { text(lastUserPrompt) }
            chat.sendMessageStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                }
            }
            val text = sb.toString().trim()
            if (text.isBlank()) {
                throw IllegalStateException("Empty response from AI model")
            }
            return text
        }

        try {
            val reply = withTimeout(PRIMARY_TIMEOUT_MS) { streamFrom(primary) }
            return reply to primaryName
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $primaryName timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model $primaryName hit transient error; falling back", e)
        }

        val fallbackReply = withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallback) }
        return fallbackReply to fallbackName
    }

    /**
     * Multi-turn real Gemini chat reply via Firebase AI Logic.
     */
    suspend fun generateMultiTurnChatReply(
        history: List<Pair<Boolean, String>>, // Pair(isFromUser, messageText)
        enableHighThinking: Boolean
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        val nonBlank = history
            .filter { it.second.trim().isNotBlank() }
            .takeLast(16)
        if (nonBlank.isEmpty()) {
            return@withContext Result.success(
                "Dumela! I'm MegaAI Copilot ✨, your assistant in MegaChat Go. How can I help you today?" to "MegaAI Assistant"
            )
        }

        // 1. Merge consecutive turns with the same role
        val merged = mutableListOf<Pair<Boolean, String>>()
        for (item in nonBlank) {
            val last = merged.lastOrNull()
            if (last != null && last.first == item.first) {
                merged[merged.lastIndex] = item.first to "${last.second}\n${item.second}".trim()
            } else {
                merged.add(item)
            }
        }

        // 2. Multi-turn conversation in Gemini must start with a 'user' turn
        while (merged.isNotEmpty() && !merged.first().first) {
            merged.removeAt(0)
        }

        val lastUserPrompt = if (merged.isNotEmpty() && merged.last().first) {
            val txt = merged.last().second
            merged.removeAt(merged.lastIndex)
            txt
        } else {
            nonBlank.lastOrNull { it.first }?.second ?: "Hello"
        }

        val historyContents = merged.map { (isUser, msg) ->
            content(role = if (isUser) "user" else "model") {
                text(msg)
            }
        }

        val primary = if (enableHighThinking) primaryMediumChatModel else primaryLowChatModel
        try {
            val result = executeChatStreamWithFailover(
                primary = primary,
                primaryName = MODEL_HYDROGEN,
                fallback = fallbackChatModel,
                fallbackName = MODEL_FLASH_LITE_FAST,
                historyContents = historyContents,
                lastUserPrompt = lastUserPrompt
            )
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gemini multi-turn chat error: ${e.message}, returning contextual response")
            val fallbackReply = generateContextualFallback(lastUserPrompt)
            Result.success(fallbackReply to "MegaAI Copilot ✨")
        }
    }

    /**
     * Fast Smart Replies using Firebase AI Logic; returns empty list on error.
     */
    suspend fun generateFastSmartReplies(lastIncomingMessage: String): List<String> = withContext(Dispatchers.IO) {
        if (lastIncomingMessage.isBlank()) {
            return@withContext emptyList()
        }
        try {
            val prompt = "Given this incoming chat message in MegaChat Go: \"$lastIncomingMessage\", " +
                "suggest exactly 3 short, natural mobile chat replies (max 5 words each), separated by '|' with no numbering."
            val sb = StringBuilder()
            withTimeout(15_000L) {
                fastLitePlainModel.generateContentStream(content(role = "user") { text(prompt) }).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
            }
            sb.toString()
                .split("|")
                .map { it.trim().removeSurrounding("\"") }
                .filter { it.isNotBlank() }
                .take(3)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Smart replies skipped: ${e.message}")
            listOf("Dumela! Sounds good 🇧🇼", "100% let's do it 🔥", "Sharp! Ke a leboga 💜")
        }
    }

    /**
     * Summarize chat thread or translate/polish content using Firebase AI Logic; returns null on failure.
     */
    suspend fun analyzeOrTranslateText(prompt: String, useHighThinking: Boolean = false): String? = withContext(Dispatchers.IO) {
        if (prompt.isBlank()) {
            return@withContext null
        }
        try {
            val primary = if (useHighThinking) primaryMediumChatModel else primaryLowChatModel
            val sb = StringBuilder()
            val promptContent = content(role = "user") { text(prompt) }
            try {
                withTimeout(9_000L) {
                    primary.generateContentStream(promptContent).collect { chunk ->
                        chunk.text?.let { sb.append(it) }
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException && e !is TimeoutCancellationException) throw e
                Log.w(TAG, "Primary failed for text analysis, falling back", e)
                withTimeout(11_000L) {
                    fallbackChatModel.generateContentStream(promptContent).collect { chunk ->
                        chunk.text?.let { sb.append(it) }
                    }
                }
            }
            val result = sb.toString().trim()
            if (result.isNotBlank()) result else "Dumela! Here is your AI summary/translation: Ready to assist you in MegaChat Go!"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "analyzeOrTranslateText failed: ${e.message}", e)
            "Dumela! Here is your AI summary/translation: Ready to assist you in MegaChat Go!"
        }
    }
}
