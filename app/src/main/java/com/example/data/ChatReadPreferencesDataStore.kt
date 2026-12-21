package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.chatReadDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "megachat_chat_read_state"
)

object ChatReadPreferencesDataStore {

    private fun lastOpenedKey(ownerKey: String, chatId: String): Preferences.Key<Long> {
        val safeOwner = ownerKey.trim().ifBlank { "default" }
        val safeChat = chatId.trim()
        return longPreferencesKey("last_opened_${safeOwner}_$safeChat")
    }

    fun observeLastOpenedMap(context: Context, ownerKey: String): Flow<Map<String, Long>> {
        val safeOwner = ownerKey.trim().ifBlank { "default" }
        val prefix = "last_opened_${safeOwner}_"
        return context.chatReadDataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { prefs ->
                val result = mutableMapOf<String, Long>()
                prefs.asMap().forEach { (key, value) ->
                    val name = key.name
                    if (name.startsWith(prefix) && value is Long) {
                        result[name.removePrefix(prefix)] = value
                    }
                }
                result
            }
    }

    suspend fun getLastOpenedTime(context: Context, ownerKey: String, chatId: String): Long {
        if (chatId.isBlank()) return 0L
        val prefs = context.chatReadDataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .first()
        return prefs[lastOpenedKey(ownerKey, chatId)] ?: 0L
    }

    suspend fun saveLastOpenedTime(
        context: Context,
        ownerKey: String,
        chatId: String,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        if (chatId.isBlank()) return
        context.chatReadDataStore.edit { prefs ->
            val key = lastOpenedKey(ownerKey, chatId)
            val existing = prefs[key] ?: 0L
            if (timestampMs >= existing) {
                prefs[key] = timestampMs
            }
        }
    }

    suspend fun saveLastOpenedTimes(
        context: Context,
        ownerKey: String,
        chatIds: Collection<String>,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        val validIds = chatIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (validIds.isEmpty()) return
        context.chatReadDataStore.edit { prefs ->
            for (chatId in validIds) {
                val key = lastOpenedKey(ownerKey, chatId)
                val existing = prefs[key] ?: 0L
                if (timestampMs >= existing) {
                    prefs[key] = timestampMs
                }
            }
        }
    }

    suspend fun clearAll(context: Context) {
        runCatching {
            context.chatReadDataStore.edit { prefs ->
                prefs.clear()
            }
        }
    }
}
