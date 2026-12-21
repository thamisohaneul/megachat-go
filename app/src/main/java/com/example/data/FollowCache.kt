package com.example.data

import android.content.Context
import java.util.concurrent.ConcurrentHashMap

data class FollowCounts(
    val followers: Long,
    val following: Long,
    val cachedAt: Long = System.currentTimeMillis()
)

object FollowCache {
    private val memory = ConcurrentHashMap<String, FollowCounts>()

    fun get(context: Context, userId: String): FollowCounts? {
        if (userId.isBlank()) return null
        memory[userId]?.let { return it }
        val prefs = context.getSharedPreferences("megachat_follow_cache", Context.MODE_PRIVATE)
        val raw = prefs.getString("counts_$userId", null) ?: return null
        val parts = raw.split(":")
        if (parts.size >= 2) {
            val f = parts[0].toLongOrNull() ?: 0L
            val g = parts[1].toLongOrNull() ?: 0L
            val t = parts.getOrNull(2)?.toLongOrNull() ?: System.currentTimeMillis()
            val counts = FollowCounts(f, g, t)
            memory[userId] = counts
            return counts
        }
        return null
    }

    fun set(context: Context, userId: String, followers: Long, following: Long) {
        if (userId.isBlank()) return
        val counts = FollowCounts(followers, following)
        memory[userId] = counts
        val prefs = context.getSharedPreferences("megachat_follow_cache", Context.MODE_PRIVATE)
        prefs.edit().putString("counts_$userId", "$followers:$following:${counts.cachedAt}").apply()
    }

    fun clearUser(context: Context, userId: String) {
        if (userId.isBlank()) return
        memory.remove(userId)
        val prefs = context.getSharedPreferences("megachat_follow_cache", Context.MODE_PRIVATE)
        prefs.edit().remove("counts_$userId").apply()
    }

    fun clearAll(context: Context) {
        memory.clear()
        val prefs = context.getSharedPreferences("megachat_follow_cache", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
    }
}
