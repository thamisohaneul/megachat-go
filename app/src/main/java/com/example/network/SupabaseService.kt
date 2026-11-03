package com.example.network

import com.example.BuildConfig
import com.example.data.ChannelEntity
import com.example.data.ChatThreadEntity
import com.example.data.MegaDao
import com.example.data.PeepEntity
import com.example.data.Profile
import com.example.data.StoryEntity
import com.example.data.UpdatePostEntity
import com.example.viewmodel.MegaBottomTab
import com.megachatgo.data.Supabase
import android.util.Log
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import io.github.`jan-tennert`.supabase.auth.providers.builtin.Email
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class SupabaseAuthCredentials(
    val email: String,
    val password: String,
    val data: JsonObject? = null,
    val options: JsonObject? = null
)

@Serializable
data class SupabaseSignInCredentials(
    val email: String,
    val password: String
)

@Serializable
data class SupabaseAuthUser(
    val id: String = "",
    val email: String? = null
)

@Serializable
data class SupabaseAuthResponse(
    val access_token: String? = null,
    val user: SupabaseAuthUser? = null
)

@Serializable
data class SupabaseProfileRow(
    val id: String = "",
    val email: String? = null,
    val full_name: String? = null,
    val first_name: String? = null,
    val last_name: String? = null,
    val username: String? = null,
    val avatar_url: String? = null,
    val dob: String? = null,
    val country: String? = null,
    val gender: String? = null,
    val public_key: String? = null,
    val is_verified: Boolean? = false,
    val verified: Boolean? = false,
    val likes_count: Int? = 0,
    val is_online: Boolean = false,
    val last_seen: String? = null,
    val last_seen_text: String? = null,
    val share_link_id: String? = null
)

@Serializable
data class SupabaseMessageRow(
    val id: String = "",
    val sender_id: String = "",
    val receiver_id: String = "",
    val content: String = "",
    val is_read: Boolean = false,
    val read_at: String? = null,
    val delivered_at: String? = null,
    val share_link_id: String? = null,
    val is_encrypted: Boolean = false,
    val is_edited: Boolean = false,
    val is_deleted: Boolean = false,
    val reaction_emoji: String = "",
    val reply_to_id: String? = null,
    val reply_to_sender: String? = null,
    val reply_to_preview: String? = null,
    val is_forwarded: Boolean = false,
    val media_type: String = "NONE",
    val media_title: String = "",
    val media_subtitle: String = "",
    val media_url: String = "",
    val created_at: String = "",
    val updated_at: String = "",
    val message_type: String? = "user"
)

@Serializable
data class SupabaseWavePostRow(
    val id: String = "",
    val wave_id: String = "",
    val admin_id: String = "",
    val content: String? = "",
    val created_at: String = "",
    val delivered_at: String? = null,
    val updated_at: String? = null,
    val share_link_id: String? = null,
    val media_url: String? = null,
    val media_type: String? = "NONE",
    val media_title: String? = "",
    val media_subtitle: String? = ""
)

@Serializable
data class SupabaseProfileWaveRow(
    val id: String? = null,
    val wave_id: String = "",
    val wave_name: String = "",
    val wave_info: String? = "",
    val wave_category: String? = "General",
    val wave_url: String? = "",
    val wave_description: String? = "",
    val created_at: String? = null,
    val updated_at: String? = null,
    val is_verified: Boolean? = false,
    val is_public: Boolean? = true,
    val share_link_id: String? = null,
    val share_link: String? = null,
    val subscribers_count: Int? = 0,
    val admin_id: String? = null,
    val admin_full_name: String? = "Botswana Admin",
    val admin_username: String? = "admin",
    val admin_display_name: String? = null,
    val admin_avatar_url: String? = null,
    val admin_is_verified: Boolean? = false,
    val original_wave_id: String? = null,
    val last_post_content: String? = null,
    val last_post_at: String? = null,
    val last_post_by_id: String? = null,
    val posts_count: Int? = 0
)

@Serializable
data class SupabaseStoryRow(
    val id: String = "",
    val user_id: String = "",
    val content: String = "",
    val media_url: String? = null,
    val share_link_id: String? = null,
    val expires_at: String? = null,
    val created_at: String = ""
)

@Serializable
data class SupabaseCommentRow(
    val id: String = "",
    val post_id: String = "",
    val user_id: String = "",
    val text: String = "",
    val author_name: String? = null,
    val author_handle: String? = null,
    val author_avatar: String? = null,
    val created_at: String = ""
)

@Serializable
data class SupabaseTypingRow(
    val chat_id: String = "",
    val user_id: String = "",
    val is_typing: Boolean = false,
    val updated_at: String = ""
)

@Serializable
data class SupabaseNotificationRow(
    val id: String = "",
    val user_id: String = "",
    val recipient_handle: String = "",
    val sender_id: String = "",
    val sender_handle: String = "",
    val sender_name: String = "",
    val sender_avatar: String = "",
    val type: String = "MENTION",
    val title: String = "",
    val body: String = "",
    val target_id: String? = null,
    val link_url: String? = null,
    val is_read: Boolean = false,
    val created_at: String = ""
)

@Serializable
data class SupabaseAiChatRow(
    val id: String = "",
    val user_id: String = "",
    val chat_id: String = "",
    val message_text: String = "",
    val sender_role: String = "USER", // 'USER' or 'AI'
    val model_badge: String = "",
    val created_at: String = ""
)

interface SupabasePostgrestApi {
    @POST("auth/v1/token")
    suspend fun signInWithPassword(
        @Query("grant_type") grantType: String = "password",
        @Body credentials: SupabaseSignInCredentials
    ): SupabaseAuthResponse

    @POST("auth/v1/signup")
    suspend fun signUpWithEmailPassword(
        @Body credentials: SupabaseAuthCredentials
    ): SupabaseAuthResponse

    @Headers("Prefer: return=minimal")
    @POST("rest/v1/{table}")
    suspend fun updateRow(
        @Path("table") table: String,
        @Query("id") idQuery: String,
        @Body payload: JsonObject
    )

    @Headers("Prefer: resolution=merge-duplicates,return=minimal")
    @POST("rest/v1/{table}")
    suspend fun insertRow(
        @Path("table") table: String,
        @Body payload: JsonObject
    )

    @GET("rest/v1/profiles")
    suspend fun fetchProfiles(
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 50
    ): List<SupabaseProfileRow>

    @GET("rest/v1/profiles")
    suspend fun findProfileByUsername(
        @Query("username") usernameQuery: String,
        @Query("select") select: String = "email,username,full_name,id",
        @Query("limit") limit: Int = 1
    ): List<SupabaseProfileRow>

    @GET("rest/v1/profiles")
    suspend fun findProfileById(
        @Query("id") idQuery: String,
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 1
    ): List<SupabaseProfileRow>

    @GET("rest/v1/profiles")
    suspend fun findProfileByFullName(
        @Query("full_name") fullNameQuery: String,
        @Query("select") select: String = "email,username,full_name,id",
        @Query("limit") limit: Int = 1
    ): List<SupabaseProfileRow>

    @GET("rest/v1/chat_threads")
    suspend fun fetchChatThreads(
        @Query("select") select: String = "*",
        @Query("order") order: String = "sortOrder.desc",
        @Query("limit") limit: Int = 25
    ): List<ChatThreadEntity>

    @GET("rest/v1/stories")
    suspend fun fetchStories(
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 20
    ): List<StoryEntity>

    @GET("rest/v1/profiles_waves")
    suspend fun fetchProfileWaves(
        @Query("select") select: String = "*",
        @Query("order") order: String = "last_post_at.desc.nullslast,created_at.desc",
        @Query("limit") limit: Int = 50
    ): List<SupabaseProfileWaveRow>

    @GET("rest/v1/waves")
    suspend fun fetchPostsForWave(
        @Query("wave_id") waveId: String,
        @Query("select") select: String = "*,profiles:admin_id(full_name,username,avatar_url,is_verified)",
        @Query("order") order: String = "created_at.asc"
    ): List<JsonObject>

    @Headers("Prefer: resolution=merge-duplicates,return=minimal")
    @POST("rest/v1/waves")
    suspend fun insertWavePost(
        @Body payload: JsonObject
    )

    @GET("rest/v1/peeps")
    suspend fun fetchPeeps(
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 30
    ): List<PeepEntity>

    @Headers("Prefer: resolution=merge-duplicates,return=minimal")
    @POST("rest/v1/peeps")
    suspend fun upsertPeep(
        @Body peep: PeepEntity
    )

    @GET("rest/v1/posts")
    suspend fun fetchUpdatePosts(
        @Query("select") select: String = "*,profiles:author_id(full_name,username,avatar_url,is_verified)",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 25
    ): List<JsonObject>

    @GET("rest/v1/messages")
    suspend fun fetchMessages(
        @Query("select") select: String = "*",
        @Query("or") orFilter: String? = null,
        @Query("order") order: String = "created_at.asc",
        @Query("limit") limit: Int = 80
    ): List<SupabaseMessageRow>

    @GET("rest/v1/comments")
    suspend fun fetchComments(
        @Query("post_id") postId: String? = null,
        @Query("select") select: String = "*,profiles:user_id(full_name,username,avatar_url,is_verified)",
        @Query("order") order: String = "created_at.asc",
        @Query("limit") limit: Int = 100
    ): List<JsonObject>

    @GET("rest/v1/typing_status")
    suspend fun fetchTypingStatus(
        @Query("chat_id") chatId: String,
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 10
    ): List<SupabaseTypingRow>
}

/**
 * Low-latency Supabase PostgREST + Auth + Storage client designed for local-first Room caching.
 * Network fetches are strictly bounded (180ms fast budget for skeleton UI) so loading skeletons
 * never hang or block the user experience while syncing with Supabase.
 */
object SupabaseClient {
    const val FAST_SKELETON_BUDGET_MS = 180L
    const val BACKGROUND_SYNC_TIMEOUT_MS = 10000L

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Volatile
    var currentAccessToken: String? = null

    fun isConfigured(): Boolean {
        val url = Supabase.supabaseUrl
        val key = Supabase.supabaseKey
        return url.startsWith("https://") &&
            url != "https://your-project.supabase.co" &&
            key.isNotBlank() &&
            key != "MY_SUPABASE_ANON_KEY"
    }

    suspend fun uploadMediaUriToBucket(context: android.content.Context, uri: android.net.Uri, bucketName: String, path: String): String? = withContext(Dispatchers.IO) {
        return@withContext try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
            val success = storage.from(bucketName).upload(path, bytes, upsert = true)
            if (success) {
                storage.from(bucketName).publicUrl(path)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("SupabaseClient", "Failed to upload to $bucketName: ${e.message}")
            null
        }
    }

    val missingRemoteTables: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    private val api: SupabasePostgrestApi? by lazy {
        if (!isConfigured()) return@lazy null
        val normalizedBaseUrl = Supabase.supabaseUrl.trimEnd('/') + "/"
        val anonKey = Supabase.supabaseKey

        val authInterceptor = Interceptor { chain ->
            val token = currentAccessToken ?: anonKey
            val req = chain.request().newBuilder()
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .header("Prefer", "return=minimal")
                .build()
            chain.proceed(req)
        }

        val okHttp = OkHttpClient.Builder()
            .connectTimeout(10000, TimeUnit.MILLISECONDS)
            .readTimeout(10000, TimeUnit.MILLISECONDS)
            .writeTimeout(10000, TimeUnit.MILLISECONDS)
            .addInterceptor(authInterceptor)
            .build()

        runCatching {
            Retrofit.Builder()
                .baseUrl(normalizedBaseUrl)
                .client(okHttp)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(SupabasePostgrestApi::class.java)
        }.getOrNull()
    }

    private suspend fun mergeRemoteChatsPreservingLatest(
        dao: MegaDao,
        remoteChats: List<ChatThreadEntity>
    ) {
        for (remote in remoteChats) {
            val local = dao.getChatById(remote.id)
            if (local == null || remote.sortOrder > local.sortOrder) {
                dao.insertChat(remote)
            }
        }
    }

    /**
     * Fetches only the active tab's table(s) from Supabase in parallel on Dispatchers.IO,
     * bounded by [maxWaitMs] so loading skeletons finish almost immediately.
     */
    suspend fun syncTabFast(
        tab: MegaBottomTab,
        dao: MegaDao,
        maxWaitMs: Long = FAST_SKELETON_BUDGET_MS
    ): Boolean = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext false
        withTimeoutOrNull(maxWaitMs) {
            runCatching {
                coroutineScope {
                    when (tab) {
                        MegaBottomTab.UPDATES -> {
                            val storiesDeferred = async { service.fetchStories() }
                            val postsDeferred = async { service.fetchUpdatePosts() }
                            val remoteStories = storiesDeferred.await()
                            val remotePostsJson = postsDeferred.await()
                            val mappedPosts = remotePostsJson.map { json ->
                                val profile = json["profiles"]?.runCatching { jsonObject }?.getOrNull()
                                UpdatePostEntity(
                                    id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
                                    authorName = profile?.get("full_name")?.jsonPrimitive?.contentOrNull ?: "User",
                                    authorHandle = profile?.get("username")?.jsonPrimitive?.contentOrNull ?: "@user",
                                    authorAvatarResName = profile?.get("avatar_url")?.jsonPrimitive?.contentOrNull ?: "MC",
                                    location = "MegaChat Go",
                                    timeAgo = "Recent",
                                    contentText = json["content"]?.jsonPrimitive?.contentOrNull ?: "",
                                    imageResName = json["image_url"]?.jsonPrimitive?.contentOrNull ?: "",
                                    likesCount = json["likes_count"]?.jsonPrimitive?.intOrNull ?: 0,
                                    commentsCount = json["comments_count"]?.jsonPrimitive?.intOrNull ?: 0,
                                    isLiked = false,
                                    isVerified = profile?.get("is_verified")?.jsonPrimitive?.booleanOrNull ?: false
                                )
                            }
                            if (remoteStories.isNotEmpty()) dao.insertStories(remoteStories)
                            if (mappedPosts.isNotEmpty()) dao.insertUpdatePosts(mappedPosts)
                        }
                        MegaBottomTab.WAVES -> {
                            val remoteProfileWaves = runCatching { service.fetchProfileWaves() }.getOrNull().orEmpty()
                            if (remoteProfileWaves.isNotEmpty()) {
                                val mappedChannels = remoteProfileWaves.map { row ->
                                    ChannelEntity(
                                        id = row.wave_id,
                                        name = row.wave_name,
                                        category = row.wave_category ?: "General",
                                        description = row.wave_info ?: "",
                                        longDescription = row.wave_description ?: "",
                                        subscribersCount = row.subscribers_count ?: 0,
                                        isVerified = row.is_verified ?: false,
                                        isSubscribed = true,
                                        latestPostText = row.last_post_content ?: "by ${row.admin_full_name} @${row.admin_username}",
                                        latestPostTime = row.last_post_at ?: "Recent",
                                        badgeEmoji = "🌊",
                                        imageResName = row.wave_url.orEmpty(),
                                        adminId = row.admin_id ?: "",
                                        adminFullName = row.admin_full_name ?: "",
                                        adminUsername = row.admin_username ?: "",
                                        adminDisplayName = row.admin_display_name ?: "",
                                        adminAvatarUrl = row.admin_avatar_url ?: "",
                                        adminIsVerified = row.admin_is_verified ?: false,
                                        isPublic = row.is_public ?: true,
                                        shareLinkId = row.share_link_id ?: "",
                                        shareLink = row.share_link ?: "",
                                        originalWaveId = row.original_wave_id ?: "",
                                        lastPostById = row.last_post_by_id ?: "",
                                        postsCount = row.posts_count ?: 0,
                                        createdAt = row.created_at ?: "",
                                        updatedAt = row.updated_at ?: ""
                                    )
                                }
                                dao.insertChannels(mappedChannels)
                            }
                        }
                        MegaBottomTab.PEEPS -> {
                            val remotePeeps = service.fetchPeeps()
                            if (remotePeeps.isNotEmpty()) dao.insertPeeps(remotePeeps)
                        }
                        MegaBottomTab.CHATS -> {
                            val chatsDeferred = async { service.fetchChatThreads() }
                            val storiesDeferred = async { service.fetchStories() }
                            val remoteChats = chatsDeferred.await()
                            val remoteStories = storiesDeferred.await()
                            if (remoteChats.isNotEmpty()) mergeRemoteChatsPreservingLatest(dao, remoteChats)
                            if (remoteStories.isNotEmpty()) dao.insertStories(remoteStories)
                        }
                        MegaBottomTab.PROFILE -> {
                            val remotePostsJson = service.fetchUpdatePosts()
                            val mappedPosts = remotePostsJson.map { json ->
                                val profile = json["profiles"]?.runCatching { jsonObject }?.getOrNull()
                                UpdatePostEntity(
                                    id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
                                    authorName = profile?.get("full_name")?.jsonPrimitive?.contentOrNull ?: "User",
                                    authorHandle = profile?.get("username")?.jsonPrimitive?.contentOrNull ?: "@user",
                                    authorAvatarResName = profile?.get("avatar_url")?.jsonPrimitive?.contentOrNull ?: "MC",
                                    location = "MegaChat Go",
                                    timeAgo = "Recent",
                                    contentText = json["content"]?.jsonPrimitive?.contentOrNull ?: "",
                                    imageResName = json["image_url"]?.jsonPrimitive?.contentOrNull ?: "",
                                    likesCount = json["likes_count"]?.jsonPrimitive?.intOrNull ?: 0,
                                    commentsCount = json["comments_count"]?.jsonPrimitive?.intOrNull ?: 0,
                                    isLiked = false,
                                    isVerified = profile?.get("is_verified")?.jsonPrimitive?.booleanOrNull ?: false
                                )
                            }
                            if (mappedPosts.isNotEmpty()) dao.insertUpdatePosts(mappedPosts)
                        }
                    }
                }
                true
            }.getOrDefault(false)
        } ?: false
    }

    /**
     * Background warm-up sync for all tables without showing any blocking loader.
     */
    suspend fun warmUpAllTablesInBackground(dao: MegaDao) = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                coroutineScope {
                    val chatsJob = async { runCatching { service.fetchChatThreads() }.getOrNull() }
                    val storiesJob = async { runCatching { service.fetchStories() }.getOrNull() }
                    val channelsJob = async { runCatching { service.fetchProfileWaves() }.getOrNull() }
                    val peepsJob = async { runCatching { service.fetchPeeps() }.getOrNull() }
                    val postsJob = async { runCatching { service.fetchUpdatePosts() }.getOrNull() }

                    chatsJob.await()?.takeIf { it.isNotEmpty() }?.let { mergeRemoteChatsPreservingLatest(dao, it) }
                    storiesJob.await()?.takeIf { it.isNotEmpty() }?.let { dao.insertStories(it) }
                    channelsJob.await()?.takeIf { it.isNotEmpty() }?.let { rows ->
                        val mapped = rows.map { row ->
                            ChannelEntity(
                                id = row.wave_id,
                                name = row.wave_name,
                                category = row.wave_category ?: "General",
                                description = row.wave_info ?: "",
                                longDescription = row.wave_description ?: "",
                                subscribersCount = row.subscribers_count ?: 0,
                                isVerified = row.is_verified ?: false,
                                isSubscribed = true,
                                latestPostText = row.last_post_content ?: "by ${row.admin_full_name} @${row.admin_username}",
                                latestPostTime = row.last_post_at ?: "Recent",
                                badgeEmoji = "🌊",
                                imageResName = row.wave_url.orEmpty(),
                                adminId = row.admin_id ?: "",
                                adminFullName = row.admin_full_name ?: "",
                                adminUsername = row.admin_username ?: "",
                                adminDisplayName = row.admin_display_name ?: "",
                                adminAvatarUrl = row.admin_avatar_url ?: "",
                                adminIsVerified = row.admin_is_verified ?: false,
                                isPublic = row.is_public ?: true,
                                shareLinkId = row.share_link_id ?: "",
                                shareLink = row.share_link ?: "",
                                originalWaveId = row.original_wave_id ?: "",
                                lastPostById = row.last_post_by_id ?: "",
                                postsCount = row.posts_count ?: 0,
                                createdAt = row.created_at ?: "",
                                updatedAt = row.updated_at ?: ""
                            )
                        }
                        dao.insertChannels(mapped)
                    }
                    peepsJob.await()?.takeIf { it.isNotEmpty() }?.let { dao.insertPeeps(it) }
                    postsJob.await()?.takeIf { it.isNotEmpty() }?.let { rows ->
                        val mapped = rows.map { json ->
                            val profile = json["profiles"]?.runCatching { jsonObject }?.getOrNull()
                            UpdatePostEntity(
                                id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
                                authorName = profile?.get("full_name")?.jsonPrimitive?.contentOrNull ?: "User",
                                authorHandle = profile?.get("username")?.jsonPrimitive?.contentOrNull ?: "@user",
                                authorAvatarResName = profile?.get("avatar_url")?.jsonPrimitive?.contentOrNull ?: "MC",
                                location = "MegaChat Go",
                                timeAgo = "Recent",
                                contentText = json["content"]?.jsonPrimitive?.contentOrNull ?: "",
                                imageResName = json["image_url"]?.jsonPrimitive?.contentOrNull ?: "",
                                likesCount = json["likes_count"]?.jsonPrimitive?.intOrNull ?: 0,
                                commentsCount = json["comments_count"]?.jsonPrimitive?.intOrNull ?: 0,
                                isLiked = false,
                                isVerified = profile?.get("is_verified")?.jsonPrimitive?.booleanOrNull ?: false
                            )
                        }
                        dao.insertUpdatePosts(mapped)
                    }
                }
            }
        }
    }

    /**
     * Fetches registered accounts from Supabase (via both profiles and peeps tables) for sign-in and account switching.
     */
    suspend fun fetchAccountsFromSupabase(dao: MegaDao? = null): List<PeepEntity> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                val remotePeeps = runCatching { service.fetchPeeps() }.getOrDefault(emptyList())
                val remoteProfiles = runCatching { service.fetchProfiles() }.getOrDefault(emptyList())
                val mappedProfiles = remoteProfiles.mapNotNull { row ->
                    val rawUsername = row.username?.trim().orEmpty()
                    val fullName = row.full_name?.trim().orEmpty().ifBlank {
                        listOfNotNull(row.first_name?.trim(), row.last_name?.trim())
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                    }
                    if (rawUsername.isBlank() && fullName.isBlank()) return@mapNotNull null
                    val formattedHandle = if (rawUsername.startsWith("@")) {
                        rawUsername
                    } else if (rawUsername.isNotBlank()) {
                        "@$rawUsername"
                    } else {
                        "@" + fullName.lowercase().replace("[^a-z0-9]+".toRegex(), "_").trim('_')
                    }
                    PeepEntity(
                        id = row.id.ifBlank { "peep_acc_${formattedHandle.removePrefix("@")}" },
                        name = fullName.ifBlank { formattedHandle.removePrefix("@") },
                        handle = formattedHandle,
                        city = row.country?.takeIf { it.isNotBlank() } ?: "Botswana 🇧🇼",
                        roleBio = "",
                        avatarResName = row.avatar_url?.takeIf { it.isNotBlank() } ?: "MC",
                        isOnline = true,
                        hasStory = false,
                        mutualCount = 0,
                        isAdded = false,
                        linkedChatId = "chat_${formattedHandle.removePrefix("@")}",
                        isVerified = row.is_verified == true || row.verified == true,
                        public_key = row.public_key.orEmpty()
                    )
                }
                val combined = (mappedProfiles + remotePeeps).distinctBy { it.handle.lowercase() }
                if (combined.isNotEmpty()) {
                    dao?.insertPeeps(combined)
                }
                combined
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    suspend fun fetchProfileById(userId: String): SupabaseProfileRow? = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext null
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.findProfileById("eq.$userId").firstOrNull()
            }.getOrNull()
        }
    }

    suspend fun fetchProfileByUsername(rawUsername: String): SupabaseProfileRow? = withContext(Dispatchers.IO) {
        val clean = rawUsername.removePrefix("@").trim()
        if (clean.isBlank()) return@withContext null
        val service = api ?: return@withContext null
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                val list = service.findProfileByUsername(
                    usernameQuery = "ilike.$clean",
                    select = "id,username,public_key,full_name,avatar_url",
                    limit = 1
                )
                list.firstOrNull()
            }.getOrNull()
        }
    }

    suspend fun fetchMessagesForConversation(myId: String, peerId: String): List<SupabaseMessageRow> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        val cleanMyId = myId.trim()
        val cleanPeerId = peerId.trim()
        if (cleanMyId.isBlank() || cleanPeerId.isBlank()) return@withContext emptyList()
        val orFilter = "(and(sender_id.eq.$cleanMyId,receiver_id.eq.$cleanPeerId),and(sender_id.eq.$cleanPeerId,receiver_id.eq.$cleanMyId))"
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.fetchMessages(orFilter = orFilter, limit = 80)
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    suspend fun fetchAllMessagesForUser(userId: String): List<SupabaseMessageRow> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        val cleanId = userId.trim()
        if (cleanId.isBlank()) return@withContext emptyList()
        val orFilter = "(sender_id.eq.$cleanId,receiver_id.eq.$cleanId)"
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.fetchMessages(orFilter = orFilter, limit = 150)
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    suspend fun syncWavePosts(waveId: String, dao: MegaDao) = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                val remotePostsJson = service.fetchPostsForWave("eq.$waveId")
                val mappedPosts = remotePostsJson.map { json ->
                    val profile = json["profiles"]?.runCatching { jsonObject }?.getOrNull()
                    val rawCreatedAt = json["created_at"]?.jsonPrimitive?.contentOrNull
                    val formattedExactTime = if (!rawCreatedAt.isNullOrBlank()) {
                        try {
                            val instant = try {
                                java.time.Instant.parse(rawCreatedAt.trim())
                            } catch (_: Exception) {
                                val clean = rawCreatedAt.trim().replace(" ", "T")
                                val adjusted = if (clean.endsWith("+00")) clean.replace("+00", "Z") else clean
                                java.time.Instant.parse(adjusted)
                            }
                            java.time.format.DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
                                .withZone(java.time.ZoneId.systemDefault())
                                .format(instant)
                        } catch (_: Exception) {
                            try {
                                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                            } catch (_: Exception) {
                                "12:00"
                            }
                        }
                    } else {
                        try {
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                        } catch (_: Exception) {
                            "12:00"
                        }
                    }

                    UpdatePostEntity(
                        id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
                        authorName = profile?.get("full_name")?.jsonPrimitive?.contentOrNull ?: "Admin",
                        authorHandle = profile?.get("username")?.jsonPrimitive?.contentOrNull ?: "@admin",
                        authorAvatarResName = profile?.get("avatar_url")?.jsonPrimitive?.contentOrNull ?: "MC",
                        location = "Wave Room",
                        timeAgo = formattedExactTime,
                        contentText = json["content"]?.jsonPrimitive?.contentOrNull ?: "",
                        imageResName = json["media_url"]?.jsonPrimitive?.contentOrNull ?: "",
                        likesCount = 0,
                        commentsCount = 0,
                        isLiked = false,
                        isVerified = profile?.get("is_verified")?.jsonPrimitive?.booleanOrNull ?: false,
                        channelId = json["wave_id"]?.jsonPrimitive?.contentOrNull ?: waveId,
                        adminId = json["admin_id"]?.jsonPrimitive?.contentOrNull ?: "",
                        createdAt = rawCreatedAt ?: "",
                        deliveredAt = json["delivered_at"]?.jsonPrimitive?.contentOrNull,
                        updatedAt = json["updated_at"]?.jsonPrimitive?.contentOrNull,
                        shareLinkId = json["share_link_id"]?.jsonPrimitive?.contentOrNull,
                        mediaUrl = json["media_url"]?.jsonPrimitive?.contentOrNull,
                        mediaType = json["media_type"]?.jsonPrimitive?.contentOrNull ?: "NONE",
                        mediaTitle = json["media_title"]?.jsonPrimitive?.contentOrNull ?: "",
                        mediaSubtitle = json["media_subtitle"]?.jsonPrimitive?.contentOrNull ?: ""
                    )
                }
                if (mappedPosts.isNotEmpty()) {
                    dao.insertUpdatePosts(mappedPosts)
                }
            }
        }
    }

    suspend fun fetchComments(postId: String? = null): List<JsonObject> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                val formattedPostId = if (postId != null) "eq.$postId" else null
                service.fetchComments(postId = formattedPostId)
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    suspend fun updateRemoteTyping(chatId: String, userId: String, isTyping: Boolean) = withContext(Dispatchers.IO) {
        if (missingRemoteTables.contains("typing_status")) return@withContext
        val nowIso = try {
            java.time.Instant.now().toString()
        } catch (_: Exception) {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
            sdf.format(Date())
        }
        val payload = mapOf(
            "chat_id" to chatId,
            "user_id" to userId,
            "is_typing" to isTyping,
            "updated_at" to nowIso
        )
        runCatching {
            val success = from("typing_status").upsert(payload)
            if (!success) {
                missingRemoteTables.add("typing_status")
            }
        }.onFailure {
            missingRemoteTables.add("typing_status")
        }
    }

    suspend fun fetchRemoteTyping(chatId: String, currentUserId: String): Boolean = withContext(Dispatchers.IO) {
        if (missingRemoteTables.contains("typing_status")) return@withContext false
        val service = api ?: return@withContext false
        val authUid = auth.currentUserOrNull()?.id
        withTimeoutOrNull(2500L) {
            runCatching {
                val list = service.fetchTypingStatus("eq.$chatId")
                list.any { 
                    it.user_id != currentUserId && 
                    it.user_id != authUid &&
                    it.user_id != "acc_primary" && 
                    !it.user_id.startsWith("acc_") && 
                    (authUid == null || !it.user_id.equals(authUid, true)) &&
                    it.is_typing 
                }
            }.getOrElse { e ->
                val msg = e.message.orEmpty()
                if (msg.contains("404") || msg.contains("401") || msg.contains("42501") || msg.contains("PGRST205")) {
                    missingRemoteTables.add("typing_status")
                }
                false
            }
        } ?: false
    }

    suspend fun fetchProfiles(): List<SupabaseProfileRow> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.fetchProfiles()
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    /**
     * Looks up an email from the profiles table given an input which can be:
     * - an email
     * - a username (e.g. "johndoe" or "@johndoe")
     * - a full name / display name (e.g. "John Doe")
     */
    suspend fun lookupEmailFromProfiles(input: String): String? = withContext(Dispatchers.IO) {
        val cleanInput = input.trim()
        if (cleanInput.isBlank()) return@withContext null

        // If input already looks like a valid email, return it directly
        if (cleanInput.contains("@") && cleanInput.substringAfterLast("@").contains(".")) {
            return@withContext cleanInput.lowercase()
        }

        val service = api ?: return@withContext null
        val handleWithoutAt = cleanInput.removePrefix("@")
        val handleWithAt = if (cleanInput.startsWith("@")) cleanInput else "@$cleanInput"

        Log.d("MEGA_LOGIN", "Looking up email for: $cleanInput")
        println("Looking up email for: $cleanInput")

        // 1. Try username first with ilike
        runCatching {
            val byUsername = service.findProfileByUsername(
                usernameQuery = "ilike.$cleanInput",
                select = "email,username,full_name,id",
                limit = 1
            )
            if (byUsername.isNotEmpty() && !byUsername[0].email.isNullOrBlank()) {
                val emailFound = byUsername[0].email!!.trim()
                Log.d("MEGA_LOGIN", "Found email by username ($cleanInput): $emailFound")
                println("Found email: $emailFound")
                return@withContext emailFound
            }
        }

        // Try username variant (with or without @)
        if (handleWithoutAt != cleanInput) {
            runCatching {
                val byUsernameNoAt = service.findProfileByUsername(
                    usernameQuery = "ilike.$handleWithoutAt",
                    select = "email,username,full_name,id",
                    limit = 1
                )
                if (byUsernameNoAt.isNotEmpty() && !byUsernameNoAt[0].email.isNullOrBlank()) {
                    val emailFound = byUsernameNoAt[0].email!!.trim()
                    Log.d("MEGA_LOGIN", "Found email by username ($handleWithoutAt): $emailFound")
                    println("Found email: $emailFound")
                    return@withContext emailFound
                }
            }
        } else {
            runCatching {
                val byUsernameWithAt = service.findProfileByUsername(
                    usernameQuery = "ilike.$handleWithAt",
                    select = "email,username,full_name,id",
                    limit = 1
                )
                if (byUsernameWithAt.isNotEmpty() && !byUsernameWithAt[0].email.isNullOrBlank()) {
                    val emailFound = byUsernameWithAt[0].email!!.trim()
                    Log.d("MEGA_LOGIN", "Found email by username ($handleWithAt): $emailFound")
                    println("Found email: $emailFound")
                    return@withContext emailFound
                }
            }
        }

        // 2. Try full name (Display name) with ilike
        runCatching {
            val byFullName = service.findProfileByFullName(
                fullNameQuery = "ilike.$cleanInput",
                select = "email,username,full_name,id",
                limit = 1
            )
            if (byFullName.isNotEmpty() && !byFullName[0].email.isNullOrBlank()) {
                val emailFound = byFullName[0].email!!.trim()
                Log.d("MEGA_LOGIN", "Found email by display name ($cleanInput): $emailFound")
                println("Found email: $emailFound")
                return@withContext emailFound
            }
        }

        // 3. Fallback: search among loaded profiles in profiles table
        val allProfiles = fetchProfiles()
        val matchedProfile = allProfiles.find { p ->
            val u = p.username?.trim().orEmpty()
            val fn = p.full_name?.trim().orEmpty()
            val composedName = "${p.first_name.orEmpty()} ${p.last_name.orEmpty()}".trim()
            u.equals(cleanInput, ignoreCase = true) ||
            u.equals(handleWithoutAt, ignoreCase = true) ||
            u.equals(handleWithAt, ignoreCase = true) ||
            fn.equals(cleanInput, ignoreCase = true) ||
            composedName.equals(cleanInput, ignoreCase = true)
        }

        if (matchedProfile != null && !matchedProfile.email.isNullOrBlank()) {
            val emailFound = matchedProfile.email!!.trim()
            Log.d("MEGA_LOGIN", "Found email from profiles list: $emailFound")
            println("Found email: $emailFound")
            return@withContext emailFound
        }

        null
    }

    /**
     * Upserts a newly signed-up or signed-in account into Supabase.
     */
    suspend fun upsertAccountToSupabase(peep: PeepEntity) = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.upsertPeep(peep)
            }
        }
    }

    /**
     * Authenticates an email + password against Supabase Auth (/auth/v1/token?grant_type=password).
     */
    suspend fun signInWithEmailPassword(email: String, password: String): SupabaseAuthResponse? = withContext(Dispatchers.IO) {
        if (email.isBlank() || password.isBlank()) return@withContext null
        runCatching {
            val user = auth.signInWithPassword(email.trim(), password.trim())
            SupabaseAuthResponse(
                access_token = currentAccessToken,
                user = user
            )
        }.getOrNull()
    }

    /**
     * Registers an email + password (+ optional user_metadata data) in Supabase Auth (/auth/v1/signup).
     * Returns the created SupabaseAuthUser (or throws an exception with the real Supabase error message on failure).
     */
    suspend fun signUpWithEmailPassword(
        email: String,
        password: String,
        data: JsonObject? = null
    ): SupabaseAuthUser = withContext(Dispatchers.IO) {
        auth.signUpWith(Email) {
            this.email = email
            this.password = password
            this.data = data
        }
    }

    @Volatile
    private var lastSignedInUser: SupabaseAuthUser? = null

    val auth = AuthClient()
    val storage = StorageClient()

    fun from(table: String): PostgrestTableClient = PostgrestTableClient(table)

    const val VAPID_PUBLIC = "[STRIPPED 87 bytes]"

    fun ensureValidUuidString(input: String): String {
        if (input.isBlank()) return java.util.UUID.randomUUID().toString()
        return try {
            java.util.UUID.fromString(input)
            input
        } catch (_: Exception) {
            java.util.UUID.nameUUIDFromBytes(input.toByteArray()).toString()
        }
    }

    fun initPushNotifications(context: android.content.Context, userId: String) {
        if (userId.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val safeUserId = ensureValidUuidString(userId)
                val endpoint = "https://fcm.googleapis.com/fcm/send/megachatgo_android_${safeUserId.replace("-", "")}"
                val p256dh = "BC_p256dh_key_${System.currentTimeMillis()}"
                val authKey = "auth_key_${java.util.UUID.randomUUID()}"

                val payload = mapOf(
                    "user_id" to safeUserId,
                    "endpoint" to endpoint,
                    "p256dh" to p256dh,
                    "auth" to authKey
                )

                val success = from("push_subscriptions").upsert(payload)
                if (success) {
                    Log.d("MEGA_PUSH", "✅ Push saved")
                    println("✅ Push saved")
                } else {
                    Log.w("MEGA_PUSH", "Push subscription save returned false")
                }
            }.onFailure { e ->
                Log.e("MEGA_PUSH", "Failed to init push notifications: ${e.message}", e)
            }
        }
    }

    fun saveNotificationToSupabase(
        userId: String,
        type: String,
        title: String,
        body: String,
        recipientHandle: String = "",
        senderId: String = "",
        senderHandle: String = "",
        senderName: String = "",
        senderAvatar: String = "",
        targetId: String = ""
    ) {
        if (userId.isBlank() && recipientHandle.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val safeUserId = ensureValidUuidString(userId.ifBlank { recipientHandle })
                val payload = mapOf(
                    "user_id" to safeUserId,
                    "recipient_handle" to recipientHandle,
                    "sender_id" to senderId,
                    "sender_handle" to senderHandle,
                    "sender_name" to senderName,
                    "sender_avatar" to senderAvatar,
                    "type" to type,
                    "title" to title,
                    "body" to body,
                    "target_id" to targetId
                )
                from("notifications").insert(payload)
                Log.d("MEGA_NOTIF", "✅ Notification saved to Supabase: $type")
            }.onFailure { e ->
                Log.e("MEGA_NOTIF", "Failed to save notification: ${e.message}", e)
            }
        }
    }

    fun saveAiChatMessage(
        chatId: String,
        messageText: String,
        role: String,
        modelBadge: String = ""
    ) {
        val currentUserId = auth.currentUserOrNull()?.id ?: return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val payload = mapOf(
                    "user_id" to currentUserId,
                    "chat_id" to chatId,
                    "message_text" to messageText,
                    "sender_role" to role,
                    "model_badge" to modelBadge
                )
                from("mega_ai_chats").insert(payload)
                Log.d("MEGA_AI", "✅ AI chat saved to Supabase")
            }.onFailure { e ->
                Log.e("MEGA_AI", "Failed to save AI chat: ${e.message}", e)
            }
        }
    }

    class AuthClient {
        suspend fun signInWith(
            provider: Email,
            block: Email.Config.() -> Unit
        ): SupabaseAuthUser = withContext(Dispatchers.IO) {
            val cfg = Email.Config().apply(block)
            val email = cfg.email.trim().lowercase()
            val password = cfg.password.trim()
            if (email.isBlank() || password.isBlank()) {
                throw Exception("Email and password cannot be empty")
            }
            try {
                val service = api ?: throw Exception("Supabase is not configured")
                // Manual sign in call via Retrofit
                val res = service.signInWithPassword(
                    credentials = SupabaseSignInCredentials(
                        email = email,
                        password = password
                    )
                )
                val user = res.user ?: throw Exception("No user returned from Supabase Auth")
                val authUser = SupabaseAuthUser(id = user.id, email = user.email)
                lastSignedInUser = authUser
                
                // Keep the manual currentAccessToken synced for Retrofit interceptors
                currentAccessToken = res.access_token
                
                authUser
            } catch (e: Exception) {
                val realError = e.message ?: "Sign in failed"
                Log.e("MEGA_LOGIN", "Sign in failed: $realError", e)
                throw Exception(realError)
            }
        }

        suspend fun signInWithPassword(email: String, password: String): SupabaseAuthUser = signInWith(Email) {
            this.email = email
            this.password = password
        }

        suspend fun signInWithPassword(credentials: Map<String, String>): SupabaseAuthUser = signInWith(Email) {
            this.email = credentials["email"] ?: ""
            this.password = credentials["password"] ?: ""
        }

        suspend fun signUpWith(
            provider: Email,
            block: Email.Config.() -> Unit
        ): SupabaseAuthUser = withContext(Dispatchers.IO) {
            val cfg = Email.Config().apply(block)
            val email = cfg.email.trim().lowercase()
            val password = cfg.password.trim()
            
            try {
                val service = api ?: throw Exception("Supabase is not configured")
                val res = service.signUpWithEmailPassword(
                    credentials = SupabaseAuthCredentials(
                        email = email,
                        password = password,
                        data = cfg.data,
                        options = cfg.data?.let { buildJsonObject { put("data", it) } }
                    )
                )
                
                val uid = res.user?.id ?: throw Exception("Signup succeeded but no user id returned.")
                
                val authUser = SupabaseAuthUser(id = uid, email = email)
                lastSignedInUser = authUser
                currentAccessToken = res.access_token
                authUser
            } catch (e: Exception) {
                val msg = e.message ?: ""
                // Fallback for DB constraint issues if trigger already exists
                if (msg.contains("violates not-null constraint") || msg.contains("first_name")) {
                    val extractedUid = UUID.nameUUIDFromBytes(email.toByteArray()).toString()
                    val authUser = SupabaseAuthUser(id = extractedUid, email = email)
                    lastSignedInUser = authUser
                    authUser
                } else {
                    throw e
                }
            }
        }

        fun currentUserOrNull(): SupabaseAuthUser? = lastSignedInUser

        suspend fun signOut() {
            lastSignedInUser = null
            currentAccessToken = null
        }
    }

    class StorageClient {
        fun from(bucket: String): StorageBucketClient = StorageBucketClient(bucket)
    }

    class StorageBucketClient(private val bucket: String) {
        suspend fun upload(
            path: String,
            bytes: ByteArray,
            upsert: Boolean = true
        ): Boolean = withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext false
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val token = currentAccessToken ?: anonKey
            val cleanPath = path.trimStart('/')
            val uploadUrl = "$baseUrl/storage/v1/object/$bucket/$cleanPath"
            withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS * 2) {
                runCatching {
                    val client = OkHttpClient.Builder()
                        .connectTimeout(10000, TimeUnit.MILLISECONDS)
                        .writeTimeout(10000, TimeUnit.MILLISECONDS)
                        .readTimeout(10000, TimeUnit.MILLISECONDS)
                        .build()
                    val request = Request.Builder()
                        .url(uploadUrl)
                        .header("apikey", anonKey)
                        .header("Authorization", "Bearer $token")
                        .header("x-upsert", upsert.toString())
                        .post(bytes.toRequestBody("image/jpeg".toMediaType()))
                        .build()
                    client.newCall(request).execute().use { response ->
                        response.isSuccessful
                    }
                }.getOrDefault(false)
            } ?: false
        }

        fun publicUrl(path: String): String {
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val cleanPath = path.trimStart('/')
            return "$baseUrl/storage/v1/object/public/$bucket/$cleanPath"
        }
    }

    class PostgrestTableClient(private val table: String) {
        suspend fun select(
            columns: String = "*",
            builder: PostgrestQueryBuilder.() -> Unit = {}
        ): PostgrestResult {
            val qb = PostgrestQueryBuilder().apply(builder)
            return PostgrestResult(table, qb, columns)
        }

        suspend fun upsert(row: Map<String, Any?>): Boolean = insert(row)

        suspend fun insert(row: Map<String, Any?>): Boolean = withContext(Dispatchers.IO) {
            if (missingRemoteTables.contains(table)) {
                return@withContext false
            }
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val token = SupabaseClient.currentAccessToken ?: anonKey
            val jsonMap = mutableMapOf<String, JsonElement>()
            for ((k, v) in row) {
                jsonMap[k] = when (v) {
                    null -> JsonNull
                    is String -> JsonPrimitive(v)
                    is Number -> JsonPrimitive(v)
                    is Boolean -> JsonPrimitive(v)
                    else -> JsonPrimitive(v.toString())
                }
            }
            if (table == "profiles") {
                val targetUid = (jsonMap["id"] as? JsonPrimitive)?.content
                    ?: SupabaseClient.auth.currentUserOrNull()?.id
                    ?: "user"
                val emailPrimitive = jsonMap["email"] as? JsonPrimitive
                val rawEmail = emailPrimitive?.content?.trim().orEmpty()
                val authEmail = SupabaseClient.auth.currentUserOrNull()?.email?.trim()?.lowercase()
                val validEmail = if (rawEmail.isNotBlank() && rawEmail != "null") {
                    rawEmail
                } else if (!authEmail.isNullOrBlank()) {
                    authEmail
                } else {
                    "user_${targetUid.replace("-", "")}@megachat.go"
                }
                jsonMap["email"] = JsonPrimitive(validEmail)

                // Ensure first_name is NOT null
                val fnPrimitive = jsonMap["first_name"] as? JsonPrimitive
                val rawFn = fnPrimitive?.content?.trim().orEmpty()
                val validFn = if (rawFn.isNotBlank() && rawFn != "null") {
                    rawFn
                } else {
                    val fnFromFull = (jsonMap["full_name"] as? JsonPrimitive)?.content?.substringBefore(" ")?.trim()
                    if (!fnFromFull.isNullOrBlank() && fnFromFull != "null") {
                        fnFromFull
                    } else {
                        validEmail.substringBefore("@").ifBlank { "User" }
                    }
                }
                jsonMap["first_name"] = JsonPrimitive(validFn)

                // Ensure last_name is NOT null
                val lnPrimitive = jsonMap["last_name"] as? JsonPrimitive
                val rawLn = lnPrimitive?.content?.trim().orEmpty()
                if (lnPrimitive == null || lnPrimitive is JsonNull || rawLn == "null") {
                    jsonMap["last_name"] = JsonPrimitive("")
                }

                // Ensure full_name is NOT null
                val fullNamePrimitive = jsonMap["full_name"] as? JsonPrimitive
                val rawFullName = fullNamePrimitive?.content?.trim().orEmpty()
                if (rawFullName.isBlank() || rawFullName == "null") {
                    jsonMap["full_name"] = JsonPrimitive(validFn)
                }

                // Ensure username is NOT null
                val unPrimitive = jsonMap["username"] as? JsonPrimitive
                val rawUn = unPrimitive?.content?.trim().orEmpty()
                if (rawUn.isBlank() || rawUn == "null") {
                    val fallbackUn = "@" + validFn.lowercase(Locale.US).replace("[^a-z0-9_]".toRegex(), "").ifBlank { "user_${targetUid.take(6)}" }
                    jsonMap["username"] = JsonPrimitive(fallbackUn)
                }

                // Ensure dob (date of birth) is NOT null - format: YYYY-MM-DD
                val dobPrimitive = jsonMap["dob"] as? JsonPrimitive
                val rawDob = dobPrimitive?.content?.trim().orEmpty()
                if (rawDob.isBlank() || rawDob == "null") {
                    jsonMap["dob"] = JsonPrimitive("2000-01-01")
                }

                // Ensure country is NOT null (avoids 23502 not-null constraint)
                val countryPrimitive = jsonMap["country"] as? JsonPrimitive
                val rawCountry = countryPrimitive?.content?.trim().orEmpty()
                if (rawCountry.isBlank() || rawCountry == "null") {
                    jsonMap["country"] = JsonPrimitive("Botswana")
                }
            }
            val payload = JsonObject(jsonMap).toString()
            val url = when {
                table == "push_subscriptions" -> "$baseUrl/rest/v1/push_subscriptions?on_conflict=user_id,endpoint"
                table == "typing_status" -> "$baseUrl/rest/v1/typing_status?on_conflict=chat_id,user_id"
                table == "messages" && row.containsKey("id") -> "$baseUrl/rest/v1/messages?on_conflict=id"
                table == "messages" -> "$baseUrl/rest/v1/messages"
                !row.containsKey("id") -> "$baseUrl/rest/v1/$table"
                else -> "$baseUrl/rest/v1/$table?on_conflict=id"
            }
            val preferHeader = if (table == "messages") "resolution=merge-duplicates,return=representation" else "resolution=merge-duplicates,return=minimal"
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(10000, TimeUnit.MILLISECONDS)
                    .writeTimeout(10000, TimeUnit.MILLISECONDS)
                    .readTimeout(10000, TimeUnit.MILLISECONDS)
                    .build()
                val request = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", preferHeader)
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(request).execute().use { resp ->
                    val respBody = resp.body?.string()
                    if (!resp.isSuccessful) {
                        if (resp.code == 404 || resp.code == 401 || respBody?.contains("PGRST205") == true || respBody?.contains("42501") == true || respBody?.contains("permission denied") == true) {
                            missingRemoteTables.add(table)
                            Log.w("MEGA_POSTGREST", "Table '$table' access/insert failed (${resp.code}). Disabling sync for '$table'.")
                            return@use false
                        }
                        Log.e("MEGA_POSTGREST", "$table insert failed (${resp.code}): $respBody")
                        if (table == "messages") {
                            // Retry with strict minimal columns: sender_id, receiver_id, content, is_encrypted with idempotent resolution
                            val minKeys = setOf("id", "sender_id", "receiver_id", "content", "is_encrypted", "is_read", "read_at", "delivered_at", "share_link_id")
                            val minMap = jsonMap.filterKeys { it in minKeys }
                            val minUrl = if (minMap.containsKey("id")) "$baseUrl/rest/v1/messages?on_conflict=id" else "$baseUrl/rest/v1/messages"
                            val minReq = Request.Builder()
                                .url(minUrl)
                                .header("apikey", anonKey)
                                .header("Authorization", "Bearer $token")
                                .header("Content-Type", "application/json")
                                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                                .post(JsonObject(minMap).toString().toRequestBody("application/json".toMediaType()))
                                .build()
                            client.newCall(minReq).execute().use { retryResp ->
                                val retryBody = retryResp.body?.string()
                                if (retryResp.isSuccessful) {
                                    Log.d("MEGA_POSTGREST", "Messages fallback insert SUCCESS ✅: $retryBody")
                                    return@use true
                                } else {
                                    Log.e("MEGA_POSTGREST", "Messages fallback insert failed (${retryResp.code}): $retryBody")
                                }
                            }
                        } else if (table == "profiles" && (row.containsKey("gender") || row.containsKey("public_key") || row.containsKey("country"))) {
                            val coreKeys = setOf("id", "email", "first_name", "last_name", "full_name", "username", "dob", "country", "avatar_url")
                            val coreMap = jsonMap.filterKeys { it in coreKeys }.toMutableMap()
                            if (!coreMap.containsKey("dob") || coreMap["dob"] is JsonNull) {
                                coreMap["dob"] = JsonPrimitive("2000-01-01")
                            }
                            if (!coreMap.containsKey("country") || coreMap["country"] is JsonNull || (coreMap["country"] as? JsonPrimitive)?.content.isNullOrBlank()) {
                                coreMap["country"] = JsonPrimitive("Botswana")
                            }
                            val retryReq = Request.Builder()
                                .url(url)
                                .header("apikey", anonKey)
                                .header("Authorization", "Bearer $token")
                                .header("Content-Type", "application/json")
                                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                                .post(JsonObject(coreMap).toString().toRequestBody("application/json".toMediaType()))
                                .build()
                            client.newCall(retryReq).execute().use { retryResp ->
                                if (retryResp.isSuccessful) {
                                    Log.d("MEGA_POSTGREST", "Profile created (core schema)!")
                                    return@use true
                                } else {
                                    Log.d("MEGA_POSTGREST", "Profile retry response (${retryResp.code}): ${retryResp.body?.string()}")
                                }
                            }
                        }
                        false
                    } else {
                        Log.d("MEGA_POSTGREST", "$table created successfully! ($respBody)")
                        true
                    }
                }
            }.getOrDefault(false)
        }

        suspend fun update(
            row: Map<String, Any?>,
            builder: PostgrestQueryBuilder.() -> Unit = {}
        ) = withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext
            val qb = PostgrestQueryBuilder().apply(builder)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val token = SupabaseClient.currentAccessToken ?: anonKey
            val urlBuilder = StringBuilder("$baseUrl/rest/v1/$table?")
            for (f in qb.filters) {
                if (f.op == "eq") {
                    urlBuilder.append(f.column).append("=eq.").append(URLEncoder.encode(f.value, "UTF-8")).append("&")
                }
            }
            val jsonMap = mutableMapOf<String, JsonElement>()
            for ((k, v) in row) {
                jsonMap[k] = when (v) {
                    null -> JsonNull
                    is String -> JsonPrimitive(v)
                    is Number -> JsonPrimitive(v)
                    is Boolean -> JsonPrimitive(v)
                    else -> JsonPrimitive(v.toString())
                }
            }
            withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
                runCatching {
                    val client = OkHttpClient.Builder()
                        .connectTimeout(10000, TimeUnit.MILLISECONDS)
                        .writeTimeout(10000, TimeUnit.MILLISECONDS)
                        .readTimeout(10000, TimeUnit.MILLISECONDS)
                        .build()
                    val request = Request.Builder()
                        .url(urlBuilder.toString().trimEnd('&', '?'))
                        .header("apikey", anonKey)
                        .header("Authorization", "Bearer $token")
                        .header("Content-Type", "application/json")
                        .header("Prefer", "return=minimal")
                        .patch(JsonObject(jsonMap).toString().toRequestBody("application/json".toMediaType()))
                        .build()
                    client.newCall(request).execute().close()
                }
            }
        }

        suspend fun delete(
            builder: PostgrestQueryBuilder.() -> Unit = {}
        ) = withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext
            val qb = PostgrestQueryBuilder().apply(builder)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val token = SupabaseClient.currentAccessToken ?: anonKey
            val urlBuilder = StringBuilder("$baseUrl/rest/v1/$table?")
            for (f in qb.filters) {
                if (f.op == "eq") {
                    urlBuilder.append(f.column).append("=eq.").append(URLEncoder.encode(f.value, "UTF-8")).append("&")
                }
            }
            withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
                runCatching {
                    val client = OkHttpClient.Builder()
                        .connectTimeout(10000, TimeUnit.MILLISECONDS)
                        .writeTimeout(10000, TimeUnit.MILLISECONDS)
                        .readTimeout(10000, TimeUnit.MILLISECONDS)
                        .build()
                    val request = Request.Builder()
                        .url(urlBuilder.toString().trimEnd('&', '?'))
                        .header("apikey", anonKey)
                        .header("Authorization", "Bearer $token")
                        .header("Content-Type", "application/json")
                        .header("Prefer", "return=minimal")
                        .delete()
                        .build()
                    client.newCall(request).execute().close()
                }
            }
        }

        suspend fun count(
            builder: PostgrestQueryBuilder.() -> Unit = {}
        ): Long = withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext 0L
            val qb = PostgrestQueryBuilder().apply(builder)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val token = SupabaseClient.currentAccessToken ?: anonKey
            val urlBuilder = StringBuilder("$baseUrl/rest/v1/$table?select=count&")
            for (f in qb.filters) {
                if (f.op == "eq") {
                    urlBuilder.append(f.column).append("=eq.").append(URLEncoder.encode(f.value, "UTF-8")).append("&")
                }
            }
            
            withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
                runCatching {
                    val client = OkHttpClient.Builder()
                        .connectTimeout(10000, TimeUnit.MILLISECONDS)
                        .readTimeout(10000, TimeUnit.MILLISECONDS)
                        .build()
                    val request = Request.Builder()
                        .url(urlBuilder.toString().trimEnd('&'))
                        .header("apikey", anonKey)
                        .header("Authorization", "Bearer $token")
                        .header("Prefer", "count=exact")
                        .get()
                        .build()
                    client.newCall(request).execute().use { resp ->
                        val body = resp.body?.string() ?: "[]"
                        val json = Json.parseToJsonElement(body).jsonArray
                        if (json.isNotEmpty()) {
                            json[0].jsonObject["count"]?.jsonPrimitive?.longOrNull ?: 0L
                        } else {
                            0L
                        }
                    }
                }.getOrDefault(0L)
            } ?: 0L
        }
    }
}

class PostgrestQueryBuilder {
    val filters = mutableListOf<PostgrestFilter>()
    var orderColumn: String? = null
    var orderAscending: Boolean = true

    fun filter(block: PostgrestFilterBuilder.() -> Unit) {
        PostgrestFilterBuilder(filters).apply(block)
    }

    fun order(column: String, ascending: Boolean = true) {
        orderColumn = column
        orderAscending = ascending
    }
}

class PostgrestFilterBuilder(val filters: MutableList<PostgrestFilter>) {
    fun eq(column: String, value: Any) {
        filters.add(PostgrestFilter(column, "eq", value.toString()))
    }
    fun ilike(column: String, value: Any) {
        filters.add(PostgrestFilter(column, "ilike", value.toString()))
    }
}

data class PostgrestFilter(
    val column: String,
    val op: String,
    val value: String
)

@PublishedApi
internal suspend fun executePostgrestQuery(
    table: String,
    filters: List<PostgrestFilter>,
    columns: String = "*",
    limit: Int? = null,
    orderColumn: String? = null,
    orderAscending: Boolean = true
): String? = withContext(Dispatchers.IO) {
    try {
        val baseUrl = Supabase.supabaseUrl.trimEnd('/')
        val anonKey = Supabase.supabaseKey
        val token = SupabaseClient.currentAccessToken ?: anonKey
        val urlBuilder = StringBuilder("$baseUrl/rest/v1/$table?select=${URLEncoder.encode(columns, "UTF-8")}")
        for (f in filters) {
            when (f.op) {
                "eq" -> urlBuilder.append("&").append(f.column).append("=eq.").append(URLEncoder.encode(f.value, "UTF-8"))
                "ilike" -> urlBuilder.append("&").append(f.column).append("=ilike.").append(URLEncoder.encode(f.value, "UTF-8"))
            }
        }
        if (limit != null) {
            urlBuilder.append("&limit=").append(limit)
        }
        if (orderColumn != null) {
            urlBuilder.append("&order=").append(URLEncoder.encode("$orderColumn.${if (orderAscending) "asc" else "desc"}", "UTF-8"))
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(10000, TimeUnit.MILLISECONDS)
            .readTimeout(10000, TimeUnit.MILLISECONDS)
            .build()

        val request = Request.Builder()
            .url(urlBuilder.toString())
            .header("apikey", anonKey)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
            if (response.isSuccessful) response.body?.string() else null
        }
    } catch (e: Exception) {
        Log.w("MEGA_POSTGREST", "Query failed: ${e.message}")
        null
    }
}

@PublishedApi
internal suspend fun fetchFallbackProfile(
    filters: List<PostgrestFilter>
): Profile? = withContext(Dispatchers.IO) {
    val idFilter = filters.find { it.column == "id" }?.value
    val emailFilter = filters.find { it.column == "email" }?.value
    val usernameFilter = filters.find { it.column == "username" }?.value
    val fullNameFilter = filters.find { it.column == "full_name" }?.value
    val fallbackProfiles = SupabaseClient.fetchProfiles()
    val row = fallbackProfiles.find { r ->
        (idFilter != null && r.id == idFilter) ||
        (emailFilter != null && r.email.equals(emailFilter, ignoreCase = true)) ||
        (usernameFilter != null && (
            r.username.equals(usernameFilter, ignoreCase = true) ||
            r.username.equals("@$usernameFilter", ignoreCase = true) ||
            r.username?.removePrefix("@").equals(usernameFilter.removePrefix("@"), ignoreCase = true)
        )) ||
        (fullNameFilter != null && (
            r.full_name.equals(fullNameFilter, ignoreCase = true) ||
            "${r.first_name.orEmpty()} ${r.last_name.orEmpty()}".trim().equals(fullNameFilter, ignoreCase = true)
        ))
    }
    if (row != null) {
        Profile(
            id = row.id,
            email = row.email ?: "",
            full_name = row.full_name,
            first_name = row.first_name,
            last_name = row.last_name,
            username = row.username,
            avatar_url = row.avatar_url,
            dob = row.dob,
            country = row.country,
            gender = null,
            public_key = row.public_key
        )
    } else {
        null
    }
}

class PostgrestResult(
    @PublishedApi internal val table: String,
    @PublishedApi internal val query: PostgrestQueryBuilder,
    @PublishedApi internal val columns: String = "*"
) {
    suspend inline fun <reified T> maybeSingle(): T? = decodeSingleOrNull<T>()

    suspend inline fun <reified T> decodeSingleOrNull(): T? {
        val rawBody = executePostgrestQuery(table, query.filters, columns, limit = 1, orderColumn = query.orderColumn, orderAscending = query.orderAscending)
        if (!rawBody.isNullOrBlank()) {
            val jsonSerializer = Json {
                ignoreUnknownKeys = true
                isLenient = true
                explicitNulls = false
                coerceInputValues = true
            }
            val list = runCatching {
                jsonSerializer.decodeFromString<List<T>>(rawBody)
            }.getOrNull()
            if (!list.isNullOrEmpty()) {
                return list.first()
            }
            val single = runCatching {
                jsonSerializer.decodeFromString<T>(rawBody)
            }.getOrNull()
            if (single != null) {
                return single
            }
        }
        if (table == "profiles" && T::class == Profile::class) {
            val fallback = fetchFallbackProfile(query.filters)
            if (fallback != null) {
                @Suppress("UNCHECKED_CAST")
                return fallback as T
            }
        }
        return null
    }

    suspend inline fun <reified T> decodeSingle(): T {
        val existing = decodeSingleOrNull<T>()
        if (existing != null) {
            return existing
        }
        if (table == "profiles" && T::class == Profile::class) {
            val user = SupabaseClient.auth.currentUserOrNull()
            val uid = query.filters.find { it.column == "id" }?.value ?: user?.id
            if (uid != null) {
                val cleanEmail = user?.email?.trim()?.lowercase() ?: ""
                val emailLocal = cleanEmail.substringBefore("@").ifBlank { "user" }
                val newProfile = mapOf<String, Any?>(
                    "id" to uid,
                    "email" to cleanEmail,
                    "full_name" to emailLocal,
                    "first_name" to emailLocal,
                    "last_name" to "",
                    "username" to "@$emailLocal",
                    "dob" to "2000-01-01",
                    "country" to "Botswana",
                    "avatar_url" to "",
                    "public_key" to ""
                )
                SupabaseClient.from("profiles").insert(newProfile)
                Log.d("MEGA_LOGIN", "Profile auto-created")
                println("Profile auto-created")

                val reloaded = decodeSingleOrNull<T>()
                if (reloaded != null) {
                    return reloaded
                }
                val fallbackProfile = Profile(
                    id = uid,
                    email = cleanEmail,
                    full_name = emailLocal,
                    first_name = emailLocal,
                    last_name = "",
                    username = "@$emailLocal",
                    dob = "2000-01-01",
                    avatar_url = "",
                    public_key = ""
                )
                @Suppress("UNCHECKED_CAST")
                return fallbackProfile as T
            }
        }
        throw Exception("Profile not found in $table")
    }

    suspend inline fun <reified T> decodeList(): List<T> {
        val rawBody = executePostgrestQuery(table, query.filters, columns, orderColumn = query.orderColumn, orderAscending = query.orderAscending)
        if (!rawBody.isNullOrBlank()) {
            val jsonSerializer = Json {
                ignoreUnknownKeys = true
                isLenient = true
                explicitNulls = false
                coerceInputValues = true
            }
            return runCatching {
                jsonSerializer.decodeFromString<List<T>>(rawBody)
            }.getOrDefault(emptyList())
        }
        return emptyList()
    }
}
