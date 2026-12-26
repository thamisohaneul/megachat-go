package com.example.network

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.time.Instant
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class ChatFolderRow(
    val id: String = "",
    val user_id: String = "",
    val name: String = "",
    val icon: String = "folder",
    val color: String = "#4A0E8A",
    val sort_order: Int = 0,
    val is_default: Boolean = false,
    val created_at: String? = null
)

@Serializable
data class ChatFolderMemberRow(
    val id: String = "",
    val folder_id: String = "",
    val user_id: String = "",
    val peer_id: String = "",
    val created_at: String? = null
)

/**
 * Normalizes peer_id for chat folder members.
 * Supports peer UUIDs (e.g. Elliot), "@mega_ai" / "chat_mega_ai", and "official_chat".
 */
fun resolveFolderPeerId(rawChatId: String, currentUserId: String): String {
    val clean = rawChatId.trim()
    return when {
        clean == "chat_mega_ai" || clean == "mega_ai" || clean == "@mega_ai" || clean.contains("mega_ai", ignoreCase = true) -> "chat_mega_ai"
        clean == OFFICIAL_CHAT_ID || clean == "official_chat" || clean.equals("official", ignoreCase = true) -> "official_chat"
        clean == "chat_self" || clean == "saved_messages" || clean == "chat_saved_messages" -> "chat_self"
        clean.startsWith("chat_") -> {
            val stripped = clean.removePrefix("chat_")
            val parts = stripped.split("_")
            if (parts.size == 2 && currentUserId.isNotBlank()) {
                if (parts[0].equals(currentUserId, ignoreCase = true)) parts[1] else parts[0]
            } else {
                stripped
            }
        }
        else -> clean
    }
}

/**
 * Offline cache ONLY — Supabase tables `chat_folders` and `chat_folder_members`
 * are the real source of truth. Keyed strictly by account [userId].
 */
object ChatFoldersCache {
    private const val PREFS_NAME = "megachat_folders_cache"
    private const val KEY_FOLDERS_PREFIX = "folders_"
    private const val KEY_MEMBERS_PREFIX = "members_"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveFolders(context: Context, userId: String, folders: List<ChatFolderRow>) {
        if (userId.isBlank()) return
        runCatching {
            val encoded = json.encodeToString(folders)
            prefs(context).edit().putString(KEY_FOLDERS_PREFIX + userId, encoded).apply()
        }
    }

    fun getFolders(context: Context, userId: String): List<ChatFolderRow> {
        if (userId.isBlank()) return emptyList()
        val raw = prefs(context).getString(KEY_FOLDERS_PREFIX + userId, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<ChatFolderRow>>(raw)
        }.getOrDefault(emptyList())
    }

    fun saveMembers(context: Context, userId: String, members: List<ChatFolderMemberRow>) {
        if (userId.isBlank()) return
        runCatching {
            val encoded = json.encodeToString(members)
            prefs(context).edit().putString(KEY_MEMBERS_PREFIX + userId, encoded).apply()
        }
    }

    fun getMembers(context: Context, userId: String): List<ChatFolderMemberRow> {
        if (userId.isBlank()) return emptyList()
        val raw = prefs(context).getString(KEY_MEMBERS_PREFIX + userId, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<ChatFolderMemberRow>>(raw)
        }.getOrDefault(emptyList())
    }

    fun clear(context: Context) {
        runCatching {
            prefs(context).edit().clear().apply()
        }
    }
}

object ChatFoldersApi {
    private const val TAG = "ChatFoldersApi"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun baseUrl(): String = SupabaseClient.effectiveBaseUrl()
    private fun anonKey(): String = SupabaseClient.effectiveAnonKey()
    private suspend fun bearerToken(): String? =
        SupabaseClient.ensureValidAccessToken(forceRefresh = false) ?: SupabaseClient.currentAccessToken

    val DEFAULT_SEED_FOLDERS = listOf(
        ChatFolderRow(name = "Work", icon = "briefcase", color = "#4A0E8A", sort_order = 0, is_default = true),
        ChatFolderRow(name = "Family", icon = "people", color = "#7B1FA2", sort_order = 1, is_default = true),
        ChatFolderRow(name = "Community", icon = "groups", color = "#512DA8", sort_order = 2, is_default = true)
    )

    /**
     * Fetches all chat_folders for [userId] ordered by sort_order ascending, created_at ascending.
     */
    suspend fun fetchFolders(userId: String): List<ChatFolderRow> = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return@withContext emptyList()
        val token = bearerToken() ?: return@withContext emptyList()
        val encUid = URLEncoder.encode(cleanUid, "UTF-8")
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_folders?select=*&user_id=eq.$encUid&order=sort_order.asc,created_at.asc")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "fetchFolders HTTP ${resp.code}")
                    return@use emptyList()
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<ChatFolderRow>>(raw)
            }
        }.getOrElse {
            Log.w(TAG, "fetchFolders failed: ${it.message}")
            emptyList()
        }
    }

    /**
     * Fetches all chat_folder_members for [userId].
     */
    suspend fun fetchMembers(userId: String): List<ChatFolderMemberRow> = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return@withContext emptyList()
        val token = bearerToken() ?: return@withContext emptyList()
        val encUid = URLEncoder.encode(cleanUid, "UTF-8")
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_folder_members?select=*&user_id=eq.$encUid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "fetchMembers HTTP ${resp.code}")
                    return@use emptyList()
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<ChatFolderMemberRow>>(raw)
            }
        }.getOrElse {
            Log.w(TAG, "fetchMembers failed: ${it.message}")
            emptyList()
        }
    }

    /**
     * Creates a new folder or seeds a default folder in chat_folders.
     */
    suspend fun createFolder(folder: ChatFolderRow): ChatFolderRow? = withContext(Dispatchers.IO) {
        val cleanUid = folder.user_id.trim()
        if (cleanUid.isBlank() || folder.name.isBlank()) return@withContext null
        val token = bearerToken() ?: return@withContext null
        val folderId = folder.id.ifBlank { UUID.randomUUID().toString() }
        val nowIso = folder.created_at ?: Instant.now().toString()
        val payload = buildJsonObject {
            put("id", folderId)
            put("user_id", cleanUid)
            put("name", folder.name.trim())
            put("icon", folder.icon)
            put("color", folder.color)
            put("sort_order", folder.sort_order)
            put("is_default", folder.is_default)
            put("created_at", nowIso)
        }.toString()

        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_folders")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Prefer", "resolution=merge-duplicates,return=representation")
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "createFolder HTTP ${resp.code}")
                    return@use null
                }
                val raw = resp.body?.string().orEmpty()
                val createdList = if (raw.isNotBlank()) json.decodeFromString<List<ChatFolderRow>>(raw) else emptyList()
                createdList.firstOrNull() ?: folder.copy(id = folderId, created_at = nowIso)
            }
        }.getOrElse {
            Log.w(TAG, "createFolder failed: ${it.message}")
            null
        }
    }

    /**
     * Updates an existing folder (rename, icon, color).
     */
    suspend fun updateFolder(folder: ChatFolderRow): Boolean = withContext(Dispatchers.IO) {
        if (folder.id.isBlank() || folder.user_id.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val encId = URLEncoder.encode(folder.id, "UTF-8")
        val encUid = URLEncoder.encode(folder.user_id, "UTF-8")
        val payload = buildJsonObject {
            put("name", folder.name.trim())
            put("icon", folder.icon)
            put("color", folder.color)
            put("sort_order", folder.sort_order)
        }.toString()

        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_folders?id=eq.$encId&user_id=eq.$encUid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .patch(payload.toRequestBody(jsonMediaType))
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp -> resp.isSuccessful }
        }.getOrDefault(false)
    }

    /**
     * Deletes a folder and cascades member rows.
     */
    suspend fun deleteFolder(userId: String, folderId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || folderId.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val encFid = URLEncoder.encode(folderId, "UTF-8")
        val encUid = URLEncoder.encode(userId, "UTF-8")

        // 1. Delete folder members
        val delMembersReq = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_folder_members?folder_id=eq.$encFid&user_id=eq.$encUid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .delete()
            .build()
        runCatching { httpClient.newCall(delMembersReq).execute().close() }

        // 2. Delete folder
        val delFolderReq = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_folders?id=eq.$encFid&user_id=eq.$encUid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .delete()
            .build()

        runCatching {
            httpClient.newCall(delFolderReq).execute().use { resp -> resp.isSuccessful }
        }.getOrDefault(false)
    }

    /**
     * Adds member peer_ids to a folder.
     */
    suspend fun addFolderMembers(userId: String, folderId: String, peerIds: List<String>): Boolean = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        val cleanFid = folderId.trim()
        val cleanPeers = peerIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanUid.isBlank() || cleanFid.isBlank() || cleanPeers.isEmpty()) return@withContext false
        val token = bearerToken() ?: return@withContext false

        val rows = cleanPeers.map { pid ->
            ChatFolderMemberRow(
                id = UUID.randomUUID().toString(),
                folder_id = cleanFid,
                user_id = cleanUid,
                peer_id = pid,
                created_at = Instant.now().toString()
            )
        }
        val payload = json.encodeToString(rows)

        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_folder_members")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Prefer", "resolution=merge-duplicates")
            .post(payload.toRequestBody(jsonMediaType))
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp -> resp.isSuccessful }
        }.getOrDefault(false)
    }

    /**
     * Removes a single member from a folder.
     */
    suspend fun removeFolderMember(userId: String, folderId: String, peerId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || folderId.isBlank() || peerId.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val encFid = URLEncoder.encode(folderId, "UTF-8")
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encPid = URLEncoder.encode(peerId, "UTF-8")

        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_folder_members?folder_id=eq.$encFid&user_id=eq.$encUid&peer_id=eq.$encPid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .delete()
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp -> resp.isSuccessful }
        }.getOrDefault(false)
    }

    /**
     * Synchronizes all members for a folder:
     * Keeps members in [targetPeerIds], deletes any member not in [targetPeerIds], and adds new members.
     */
    suspend fun setFolderMembers(
        userId: String,
        folderId: String,
        targetPeerIds: Set<String>,
        currentMembers: List<ChatFolderMemberRow>
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        val cleanFid = folderId.trim()
        if (cleanUid.isBlank() || cleanFid.isBlank()) return@withContext false

        val existingForFolder = currentMembers.filter { it.folder_id == cleanFid }
        val existingPeers = existingForFolder.map { it.peer_id.trim().lowercase() }.toSet()
        val targetNorm = targetPeerIds.map { it.trim().lowercase() }.toSet()

        // Peeps to remove
        val toRemove = existingForFolder.filter { it.peer_id.trim().lowercase() !in targetNorm }
        toRemove.forEach { member ->
            removeFolderMember(cleanUid, cleanFid, member.peer_id)
        }

        // Peeps to add
        val toAdd = targetPeerIds.filter { it.trim().lowercase() !in existingPeers }
        if (toAdd.isNotEmpty()) {
            addFolderMembers(cleanUid, cleanFid, toAdd)
        }
        true
    }

    /**
     * Synchronizes a single peer's folder memberships across all folders:
     * Used by the "Organize into Folder" dialog.
     */
    suspend fun setPeerFolderMemberships(
        userId: String,
        peerId: String,
        targetFolderIds: Set<String>,
        allFolders: List<ChatFolderRow>,
        currentMembers: List<ChatFolderMemberRow>
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        val cleanPid = peerId.trim()
        if (cleanUid.isBlank() || cleanPid.isBlank()) return@withContext false

        val peerMemberships = currentMembers.filter {
            it.peer_id.equals(cleanPid, ignoreCase = true)
        }.map { it.folder_id }.toSet()

        // Folders to remove this peer from
        val foldersToRemoveFrom = peerMemberships - targetFolderIds
        foldersToRemoveFrom.forEach { folderId ->
            removeFolderMember(cleanUid, folderId, cleanPid)
        }

        // Folders to add this peer to
        val foldersToAddTo = targetFolderIds - peerMemberships
        foldersToAddTo.forEach { folderId ->
            addFolderMembers(cleanUid, folderId, listOf(cleanPid))
        }
        true
    }

    /**
     * Seeds default Work, Family, Community folders if user has no folders yet in DB.
     */
    suspend fun seedDefaultFoldersIfEmpty(userId: String): List<ChatFolderRow> = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return@withContext emptyList()
        val existing = fetchFolders(cleanUid)
        if (existing.isNotEmpty()) return@withContext existing

        val seeded = mutableListOf<ChatFolderRow>()
        DEFAULT_SEED_FOLDERS.forEachIndexed { index, def ->
            val created = createFolder(
                def.copy(
                    id = UUID.randomUUID().toString(),
                    user_id = cleanUid,
                    sort_order = index,
                    is_default = true
                )
            )
            if (created != null) seeded.add(created)
        }
        seeded
    }

    /**
     * One-time migration from legacy AsyncStorage:
     * Migrates old custom folders and chat assignments into chat_folders & chat_folder_members.
     */
    suspend fun migrateLegacyStorage(
        context: Context,
        userId: String,
        existingDbFolders: List<ChatFolderRow>
    ): Pair<List<ChatFolderRow>, List<ChatFolderMemberRow>> = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return@withContext Pair(existingDbFolders, emptyList())

        val prefs = context.getSharedPreferences("megachat_async_storage", Context.MODE_PRIVATE)
        val migrationKey = "chat_folders_migrated_v2_$cleanUid"
        if (prefs.getBoolean(migrationKey, false)) {
            val members = fetchMembers(cleanUid)
            return@withContext Pair(existingDbFolders, members)
        }

        val foldersByName = existingDbFolders.associateBy { it.name.trim().lowercase() }.toMutableMap()
        val allFolders = existingDbFolders.toMutableList()

        // 1. Read old custom folders
        val legacyCustomFoldersRaw = prefs.getString("chat_custom_folders_v1_$cleanUid", null)
            ?: prefs.getString("chat_custom_folders_v1", null)

        val legacyCustomFolders = runCatching {
            val arr = org.json.JSONArray(legacyCustomFoldersRaw.orEmpty())
            buildList {
                for (i in 0 until arr.length()) {
                    val n = arr.optString(i).trim()
                    if (n.isNotBlank()) add(n)
                }
            }
        }.getOrDefault(emptyList())

        val systemNames = setOf("all", "unread", "calls", "groups", "work", "family", "community")
        legacyCustomFolders.forEach { customName ->
            val norm = customName.lowercase()
            if (norm !in systemNames && norm !in foldersByName) {
                val newFolder = createFolder(
                    ChatFolderRow(
                        id = UUID.randomUUID().toString(),
                        user_id = cleanUid,
                        name = customName,
                        icon = "folder",
                        color = "#4A0E8A",
                        sort_order = allFolders.size,
                        is_default = false
                    )
                )
                if (newFolder != null) {
                    allFolders.add(newFolder)
                    foldersByName[norm] = newFolder
                }
            }
        }

        // 2. Read old folder assignments: map of chatId -> folderName
        val legacyAssignmentsRaw = prefs.getString("chat_folder_assignments_v1_$cleanUid", null)
            ?: prefs.getString("chat_folder_assignments_v1", null)

        val legacyAssignments = runCatching {
            val obj = org.json.JSONObject(legacyAssignmentsRaw.orEmpty())
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k).trim()
                    if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())

        legacyAssignments.forEach { (chatId, folderName) ->
            val targetFolder = foldersByName[folderName.trim().lowercase()]
            if (targetFolder != null && targetFolder.id.isNotBlank()) {
                val peerId = resolveFolderPeerId(chatId, cleanUid)
                if (peerId.isNotBlank()) {
                    addFolderMembers(cleanUid, targetFolder.id, listOf(peerId))
                }
            }
        }

        prefs.edit().putBoolean(migrationKey, true).apply()
        val finalMembers = fetchMembers(cleanUid)
        Pair(allFolders, finalMembers)
    }
}
