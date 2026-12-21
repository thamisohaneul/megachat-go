package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object LikesAndCommentsCache {
    private const val PREF_NAME = "megachat_likes_comments_cache"
    private const val KEY_LIKED_POST_IDS = "liked_post_ids_"
    private const val KEY_POST_LIKES_COUNTS = "post_likes_counts"
    private const val KEY_COMMENTS_PREFIX = "comments_for_post_"
    private const val KEY_FOLLOWS_LIST = "follows_list_cache"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    fun saveLikedPostIds(context: Context, userId: String, likedIds: Set<String>) {
        if (userId.isBlank()) return
        runCatching {
            val key = KEY_LIKED_POST_IDS + userId
            getPrefs(context).edit().putStringSet(key, likedIds).apply()
        }
    }

    fun getLikedPostIds(context: Context, userId: String): Set<String> {
        if (userId.isBlank()) return emptySet()
        return runCatching {
            val key = KEY_LIKED_POST_IDS + userId
            getPrefs(context).getStringSet(key, emptySet())?.toSet() ?: emptySet()
        }.getOrDefault(emptySet())
    }

    fun saveCommentedPostIds(context: Context, userId: String, commentedIds: Set<String>) {
        if (userId.isBlank()) return
        runCatching {
            val key = "commented_post_ids_" + userId
            getPrefs(context).edit().putStringSet(key, commentedIds).apply()
        }
    }

    fun getCommentedPostIds(context: Context, userId: String): Set<String> {
        if (userId.isBlank()) return emptySet()
        return runCatching {
            val key = "commented_post_ids_" + userId
            getPrefs(context).getStringSet(key, emptySet())?.toSet() ?: emptySet()
        }.getOrDefault(emptySet())
    }

    fun savePostLikesCounts(context: Context, counts: Map<String, Int>) {
        runCatching {
            val encoded = json.encodeToString(counts)
            getPrefs(context).edit().putString(KEY_POST_LIKES_COUNTS, encoded).apply()
        }
    }

    fun getPostLikesCounts(context: Context): Map<String, Int> {
        return runCatching {
            val raw = getPrefs(context).getString(KEY_POST_LIKES_COUNTS, null) ?: return emptyMap()
            json.decodeFromString<Map<String, Int>>(raw)
        }.getOrDefault(emptyMap())
    }

    fun saveCommentsForPost(context: Context, postId: String, comments: List<PostCommentItem>) {
        if (postId.isBlank()) return
        runCatching {
            val key = KEY_COMMENTS_PREFIX + postId
            val encoded = json.encodeToString(comments)
            getPrefs(context).edit().putString(key, encoded).apply()
        }
    }

    fun getCommentsForPost(context: Context, postId: String): List<PostCommentItem> {
        if (postId.isBlank()) return emptyList()
        return runCatching {
            val key = KEY_COMMENTS_PREFIX + postId
            val raw = getPrefs(context).getString(key, null) ?: return emptyList()
            json.decodeFromString<List<PostCommentItem>>(raw)
        }.getOrDefault(emptyList())
    }

    fun saveFollowsList(context: Context, follows: List<Pair<String, String>>) {
        runCatching {
            val serializable = follows.map { "${it.first}:${it.second}" }
            val encoded = json.encodeToString(serializable)
            getPrefs(context).edit().putString(KEY_FOLLOWS_LIST, encoded).apply()
        }
    }

    fun getFollowsList(context: Context): List<Pair<String, String>> {
        return runCatching {
            val raw = getPrefs(context).getString(KEY_FOLLOWS_LIST, null) ?: return emptyList()
            val list = json.decodeFromString<List<String>>(raw)
            list.mapNotNull { item ->
                val parts = item.split(":")
                if (parts.size == 2) Pair(parts[0], parts[1]) else null
            }
        }.getOrDefault(emptyList())
    }

    fun saveReceivedPhoto(context: Context, photoUrl: String) {
        if (photoUrl.isBlank() || photoUrl == "NONE") return
        runCatching {
            val prefs = getPrefs(context)
            val existing = prefs.getStringSet("received_chat_photos", emptySet())?.toMutableSet() ?: mutableSetOf()
            existing.add(photoUrl)
            prefs.edit().putStringSet("received_chat_photos", existing).apply()
        }
    }

    fun getReceivedPhotos(context: Context): Set<String> {
        return runCatching {
            getPrefs(context).getStringSet("received_chat_photos", emptySet())?.toSet() ?: emptySet()
        }.getOrDefault(emptySet())
    }

    fun saveNotifications(context: Context, userId: String, notifs: List<ActivityNotificationItem>) {
        if (userId.isBlank()) return
        runCatching {
            val key = "cached_notifications_$userId"
            val encoded = json.encodeToString(notifs)
            getPrefs(context).edit().putString(key, encoded).apply()
        }
    }

    fun getNotifications(context: Context, userId: String): List<ActivityNotificationItem> {
        if (userId.isBlank()) return emptyList()
        return runCatching {
            val key = "cached_notifications_$userId"
            val raw = getPrefs(context).getString(key, null) ?: return emptyList()
            json.decodeFromString<List<ActivityNotificationItem>>(raw)
        }.getOrDefault(emptyList())
    }

    fun saveFollowAccountsCache(context: Context, userId: String, kind: String, accounts: List<PeepEntity>) {
        if (userId.isBlank()) return
        runCatching {
            val key = "follow_accounts_${kind}_$userId"
            val encoded = json.encodeToString(accounts)
            getPrefs(context).edit().putString(key, encoded).apply()
        }
    }

    fun getFollowAccountsCache(context: Context, userId: String, kind: String): List<PeepEntity> {
        if (userId.isBlank()) return emptyList()
        return runCatching {
            val key = "follow_accounts_${kind}_$userId"
            val raw = getPrefs(context).getString(key, null) ?: return emptyList()
            json.decodeFromString<List<PeepEntity>>(raw)
        }.getOrDefault(emptyList())
    }

    fun saveActiveStories(context: Context, stories: List<StoryEntity>) {
        runCatching {
            val encoded = json.encodeToString(stories)
            getPrefs(context).edit().putString("cached_active_stories_v1", encoded).apply()
        }
    }

    fun getActiveStories(context: Context): List<StoryEntity> {
        return runCatching {
            val raw = getPrefs(context).getString("cached_active_stories_v1", null) ?: return emptyList()
            val nowMs = System.currentTimeMillis()
            json.decodeFromString<List<StoryEntity>>(raw)
                .filter { it.isActive && !isStoryExpired(it.expiresAt, nowMs) }
        }.getOrDefault(emptyList())
    }

    fun markStoryViewed(context: Context, viewerUserId: String, storyId: String) {
        if (storyId.isBlank()) return
        runCatching {
            val prefs = getPrefs(context)
            val uid = viewerUserId.trim().ifBlank { "default" }
            val userKey = "viewed_story_ids_$uid"
            val globalKey = "viewed_story_ids_global"
            val userSet = prefs.getStringSet(userKey, emptySet())?.toMutableSet() ?: mutableSetOf()
            val globalSet = prefs.getStringSet(globalKey, emptySet())?.toMutableSet() ?: mutableSetOf()
            userSet.add(storyId)
            globalSet.add(storyId)
            prefs.edit()
                .putStringSet(userKey, userSet)
                .putStringSet(globalKey, globalSet)
                .apply()
        }
    }

    fun getViewedStoryIds(context: Context, viewerUserId: String = ""): Set<String> {
        return runCatching {
            val prefs = getPrefs(context)
            val uid = viewerUserId.trim()
            val globalSet = prefs.getStringSet("viewed_story_ids_global", emptySet())?.toSet() ?: emptySet()
            if (uid.isBlank()) {
                globalSet
            } else {
                val userSet = prefs.getStringSet("viewed_story_ids_$uid", emptySet())?.toSet() ?: emptySet()
                userSet + globalSet
            }
        }.getOrDefault(emptySet())
    }

    fun savePostLikerAvatars(context: Context, avatarsByPost: Map<String, List<String>>) {
        runCatching {
            val encoded = json.encodeToString(avatarsByPost)
            getPrefs(context).edit().putString("post_liker_avatars_v1", encoded).apply()
        }
    }

    fun getPostLikerAvatars(context: Context): Map<String, List<String>> {
        return runCatching {
            val raw = getPrefs(context).getString("post_liker_avatars_v1", null) ?: return emptyMap()
            json.decodeFromString<Map<String, List<String>>>(raw)
        }.getOrDefault(emptyMap())
    }

    fun clearAll(context: Context) {
        runCatching {
            getPrefs(context).edit().clear().commit()
        }
    }
}
