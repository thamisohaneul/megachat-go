package com.example.network

import com.example.BuildConfig
import com.example.data.ChannelEntity
import com.example.data.ChatThreadEntity
import com.example.data.MegaDao
import com.example.data.PeepEntity
import com.example.data.Profile
import com.example.data.RepostEntity
import com.example.data.StoryEntity
import com.example.data.UpdatePostEntity
import com.example.viewmodel.MegaBottomTab
import com.megachatgo.data.EncryptedPrefs
import com.megachatgo.data.Supabase
import android.util.Base64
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import com.example.data.SupabaseAiChatRow
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.PATCH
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
data class SupabaseRefreshCredentials(
    val refresh_token: String
)

@Serializable
data class SupabaseAuthUser(
    val id: String = "",
    val email: String? = null,
    val is_anonymous: Boolean? = null,
    val role: String? = null,
    val app_metadata: JsonObject? = null
)

@Serializable
data class SupabaseUserSession(
    val user: SupabaseAuthUser? = null
)

@Serializable
data class SupabaseAuthResponse(
    val access_token: String? = null,
    val refresh_token: String? = null,
    val expires_in: Long? = null,
    val token_type: String? = null,
    val user: SupabaseAuthUser? = null
)

@Serializable
data class SupabaseProfileRow(
    val id: String = "",
    val email: String? = null,
    val full_name: String? = null,
    val display_name: String? = null,
    val first_name: String? = null,
    val last_name: String? = null,
    val username: String? = null,
    val avatar_url: String? = null,
    val cover_url: String? = null,
    val dob: String? = null,
    val country: String? = null,
    val location: String? = null,
    val bio: String? = null,
    val mega_vibe: String? = null,
    val show_streaks: Boolean? = true,
    val streak_reminders: Boolean? = true,
    val badge_notifications: Boolean? = true,
    val main_badge_id: String? = null,
    val gender: String? = null,
    val public_key: String? = null,
    val is_verified: Boolean? = false,
    val is_official: Boolean? = false,
    val is_owner: Boolean? = false,
    val is_banned: Boolean? = false,
    val banned_until: String? = null,
    val verified: Boolean? = false,
    val verified_until: String? = null,
    val verified_since: String? = null,
    val verified_at: String? = null,
    val pending_phone: String? = null,
    val pending_phone_at: String? = null,
    val likes_count: Int? = 0,
    val is_online: Boolean = false,
    val last_seen: String? = null,
    val last_seen_text: String? = null,
    val share_link_id: String? = null,
    val is_private: Boolean? = false,
    val is_private_account: Boolean? = false,
    val ghost_mode: Boolean? = false,
    val notif_messages: Boolean? = true,
    val notif_calls: Boolean? = true,
    val notif_live: Boolean? = true,
    val notif_likes: Boolean? = false,
    val notif_comments: Boolean? = false,
    val notif_follows: Boolean? = false,
    val notif_reposts: Boolean? = false,
    val profile_qr_link: String? = null,
    val profile_qr_code: String? = null,
    val qr_updated_at: String? = null,
    val updated_at: String? = null,
    val is_deleted: Boolean? = false,
    val language: String? = null,
    val data_saver: Boolean? = null,
    val media_upload_quality: String? = null,
    val auto_download_quality: String? = null,
    val chat_theme: String? = null,
    val chat_bubble: String? = null,
    val comment_bubble: String? = null,
    val theme_mode: String? = null,
    val launch_gift_claimed_at: String? = null,
    val launch_gift_last_shown_on: String? = null,
    val created_at: String? = null
)

@Serializable
data class SupabaseMessageRow(
    val id: String = "",
    val sender_id: String? = null,
    val receiver_id: String? = null,
    val content: String? = "",
    val is_read: Boolean? = false,
    val read_at: String? = null,
    val delivered_at: String? = null,
    val share_link_id: String? = null,
    val is_encrypted: Boolean? = false,
    val is_edited: Boolean? = false,
    val is_deleted: Boolean? = false,
    val reaction_emoji: String? = null,
    val reply_to_id: String? = null,
    val reply_to_message_id: String? = null,
    val reply_to_sender: String? = null,
    val reply_to_preview: String? = null,
    val reply_to_content: String? = null,
    val reply_to_type: String? = null,
    val is_forwarded: Boolean? = false,
    val forwarded_from: String? = null,
    val is_delivered: Boolean? = false,
    val media_type: String? = null,
    val media_title: String? = null,
    val media_subtitle: String? = null,
    val media_url: String? = null,
    val video_url: String? = null,
    val image_url: String? = null,
    val media_urls: List<String>? = emptyList(),
    val media_types: List<String>? = emptyList(),
    val cloudinary_id: String? = null,
    val media_provider: String? = null,
    val provider_file_id: String? = null,
    val provider_file_ids: List<String>? = emptyList(),
    val thumbnail_url: String? = null,
    val duration: Int? = 0,
    val voice_note_url: String? = null,
    val voice_note_duration: Int? = 0,
    val voice_note_waveform: String? = null,
    val created_at: String? = null,
    val updated_at: String? = null,
    val message_type: String? = "user",
    val type: String? = null,
    val reply_to_story_id: String? = null,
    val story_media_url: String? = null,
    val story_media_type: String? = null,
    val reply_text: String? = null,
    val forwarded_wave_id: String? = null,
    val forwarded_wave_name: String? = null,
    val forwarded_wave_thumbnail: String? = null,
    val forwarded_wave_text: String? = null,
    val forwarded_wave_type: String? = null,
    val bubble_style: String? = null,
    val is_view_once: Boolean? = false,
    val view_once_opened_at: String? = null,
    val view_once_opened_by: String? = null,
    val scheduled_for: String? = null,
    val is_scheduled: Boolean? = false,
    val scheduled_sent_at: String? = null,
    val expires_at: String? = null,
    val kept_at: String? = null,
    val kept_by: String? = null
)

@Serializable
data class LiveKitTokenResponse(
    val token: String = "",
    val url: String = ""
)

@Serializable
data class CallRecordRow(
    val id: String = "",
    val caller_id: String = "",
    val receiver_id: String = "",
    val type: String = "voice",
    val status: String = "ringing",
    val room_name: String = "",
    val started_at: String? = null,
    val ended_at: String? = null
)

@Serializable
data class LiveStreamRow(
    val id: String = "",
    val host_id: String = "",
    val title: String = "",
    val room_name: String = "",
    val status: String = "live",
    val viewer_count: Int = 0,
    val started_at: String? = null,
    val ended_at: String? = null,
    val host_name: String? = null,
    val host_username: String? = null,
    val host_avatar_url: String? = null,
    val visibility: String = "followers",
    val is_host_verified: Boolean = false,
    val heart_count: Int = 0,
    val comment_count: Int = 0
)

@Serializable
data class LiveCommentRow(
    val id: String = "",
    val live_id: String = "",
    val user_id: String = "",
    val text: String = "",
    val created_at: String? = null,
    val full_name: String? = null,
    val username: String? = null,
    val avatar_url: String? = null
)

@Serializable
data class LiveHeartRow(
    val id: String = "",
    val live_id: String = "",
    val user_id: String = "",
    val created_at: String? = null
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
    val posts_count: Int? = 0,
    val is_deleted: Boolean? = false,
    val suspended_until: String? = null,
    val suspension_message: String? = null,
    val suspended_at: String? = null,
    val suspended_by: String? = null,
    val appeal_message: String? = null,
    val appeal_at: String? = null,
    val appeal_status: String? = null,
    val appeal_reply: String? = null
)

@Serializable
data class SupabaseStoryRow(
    val id: String = "",
    val user_id: String = "",
    val content: String = "",
    val media_url: String? = null,
    val share_link_id: String? = null,
    val expires_at: String? = null,
    val created_at: String = "",
    val story_type: String? = null,
    val shared_post_id: String? = null,
    val shared_post_image: String? = null,
    val shared_post_username: String? = null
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
    val is_deleted: Boolean = false,
    val is_edited: Boolean = false,
    val is_highlighted: Boolean = false,
    val mentions: String = "",
    val share_link_id: String? = null,
    val created_at: String = "",
    val bubble_style: String? = null
)

@Serializable
data class SupabaseTypingRow(
    val chat_id: String = "",
    val user_id: String = "",
    val is_typing: Boolean = false,
    val is_voice_noting: Boolean = false,
    val is_video_noting: Boolean = false,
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
    val avatar_url: String = "",
    val image: String = "",
    val type: String = "MENTION",
    val title: String = "",
    val body: String = "",
    val target_id: String? = null,
    val link_url: String? = null,
    val data: JsonObject? = null,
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

    @POST("auth/v1/token")
    suspend fun refreshAccessToken(
        @Query("grant_type") grantType: String = "refresh_token",
        @Body credentials: SupabaseRefreshCredentials
    ): SupabaseAuthResponse

    @POST("auth/v1/signup")
    suspend fun signUpWithEmailPassword(
        @Body credentials: SupabaseAuthCredentials
    ): SupabaseAuthResponse

    @Headers("Prefer: return=minimal")
    @PATCH("rest/v1/{table}")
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

    @Headers("Prefer: resolution=merge-duplicates,return=minimal")
    @POST("rest/v1/{table}")
    suspend fun insertRows(
        @Path("table") table: String,
        @Body payload: JsonArray
    )

    companion object {
        const val PROFILE_COLUMNS = "*"
        const val STORY_COLUMNS = "*"
        const val PROFILE_WAVE_COLUMNS = "*"
        const val WAVE_POST_COLUMNS = "*"
        const val PEEP_COLUMNS = "*"
        const val POST_COLUMNS = "*"
        const val MESSAGE_COLUMNS = "*"
        const val COMMENT_COLUMNS = "*"
        const val TYPING_COLUMNS = "*"
        const val AI_CHAT_COLUMNS = "*"
        const val NOTIFICATION_COLUMNS = "*"
    }

    @GET("rest/v1/profiles")
    suspend fun fetchProfiles(
        @Query("select") select: String = PROFILE_COLUMNS,
        @Query("or") notDeleted: String? = "(is_deleted.eq.false,is_deleted.is.null)",
        @Query("limit") limit: Int = 500
    ): List<SupabaseProfileRow>

    @GET("rest/v1/profiles")
    suspend fun findProfileByUsername(
        @Query("username") usernameQuery: String,
        @Query("select") select: String = PROFILE_COLUMNS,
        @Query("or") notDeleted: String? = "(is_deleted.eq.false,is_deleted.is.null)",
        @Query("limit") limit: Int = 1
    ): List<SupabaseProfileRow>

    @GET("rest/v1/profiles")
    suspend fun findProfileById(
        @Query("id") idQuery: String,
        @Query("select") select: String = PROFILE_COLUMNS,
        @Query("limit") limit: Int = 1
    ): List<SupabaseProfileRow>

    @GET("rest/v1/profiles")
    suspend fun findProfileByFullName(
        @Query("full_name") fullNameQuery: String,
        @Query("select") select: String = PROFILE_COLUMNS,
        @Query("or") notDeleted: String? = "(is_deleted.eq.false,is_deleted.is.null)",
        @Query("limit") limit: Int = 1
    ): List<SupabaseProfileRow>

    @GET("rest/v1/profiles")
    suspend fun fetchProfilesByIds(
        @Query("id") idInFilter: String,
        @Query("select") select: String = PROFILE_COLUMNS,
        @Query("limit") limit: Int = 50
    ): List<SupabaseProfileRow>

    @GET("rest/v1/chat_threads")
    suspend fun fetchChatThreads(
        @Query("select") select: String = "id,name,pic,last_message,last_message_at,unread_count",
        @Query("order") order: String = "last_message_at.desc",
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0
    ): ResponseBody

    @GET("rest/v1/stories")
    suspend fun fetchStories(
        @Query("select") select: String = "$STORY_COLUMNS,profiles(full_name,display_name,username,avatar_url,is_verified)",
        @Query("is_active") isActive: String = "eq.true",
        @Query("expires_at") expiresAt: String? = null,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 50
    ): List<JsonObject>

    @GET("rest/v1/profiles_waves")
    suspend fun fetchProfileWaves(
        @Query("select") select: String = PROFILE_WAVE_COLUMNS,
        @Query("or") notDeleted: String = "(is_deleted.eq.false,is_deleted.is.null)",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 100
    ): List<SupabaseProfileWaveRow>

    @GET("rest/v1/waves")
    suspend fun fetchPostsForWave(
        @Query("wave_id") waveId: String,
        @Query("select") select: String = "$WAVE_POST_COLUMNS,profiles:admin_id(full_name,username,avatar_url,is_verified)",
        @Query("or") notDeleted: String = "(is_deleted.eq.false,is_deleted.is.null)",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int? = null
    ): List<JsonObject>

    @GET("rest/v1/waves")
    suspend fun fetchWavePostByIdRaw(
        @Query("id") postId: String,
        @Query("select") select: String = "$WAVE_POST_COLUMNS,profiles:admin_id(full_name,username,avatar_url,is_verified)",
        @Query("limit") limit: Int = 1
    ): List<JsonObject>

    @Headers("Prefer: resolution=merge-duplicates,return=minimal")
    @POST("rest/v1/waves")
    suspend fun insertWavePost(
        @Body payload: JsonObject
    )

    @GET("rest/v1/peeps")
    suspend fun fetchPeeps(
        @Query("select") select: String = PEEP_COLUMNS,
        @Query("limit") limit: Int = 30
    ): List<PeepEntity>

    @Headers("Prefer: resolution=merge-duplicates,return=minimal")
    @POST("rest/v1/peeps")
    suspend fun upsertPeep(
        @Body peep: PeepEntity
    )

    @GET("rest/v1/posts")
    suspend fun fetchUpdatePosts(
        @Query("select") select: String = "$POST_COLUMNS,profiles:author_id(full_name,username,avatar_url,is_verified)",
        @Query("is_deleted") isDeleted: String = "eq.false",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 20
    ): List<JsonObject>

    @GET("rest/v1/messages")
    suspend fun fetchMessages(
        @Query("select") select: String = MESSAGE_COLUMNS,
        @Query("or") orFilter: String? = null,
        @Query("created_at") createdAtFilter: String? = null,
        @Query("order") order: String = "created_at.asc",
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int? = null
    ): ResponseBody

    @GET("rest/v1/comments")
    suspend fun fetchComments(
        @Query("post_id") postId: String? = null,
        @Query("select") select: String = "$COMMENT_COLUMNS,profiles:user_id(full_name,username,avatar_url,is_verified)",
        @Query("order") order: String = "created_at.asc",
        @Query("limit") limit: Int = 50
    ): List<JsonObject>

    @GET("rest/v1/typing_status")
    suspend fun fetchTypingStatus(
        @Query("chat_id") chatId: String,
        @Query("select") select: String = TYPING_COLUMNS,
        @Query("limit") limit: Int = 10
    ): List<SupabaseTypingRow>

    @GET("rest/v1/typing_status")
    suspend fun fetchAllRecentTypingStatus(
        @Query("select") select: String = TYPING_COLUMNS,
        @Query("updated_at") updatedAtFilter: String? = null,
        @Query("limit") limit: Int = 40
    ): List<SupabaseTypingRow>

    @GET("rest/v1/mega_ai_chats")
    suspend fun fetchAiChats(
        @Query("user_id") userIdFilter: String,
        @Query("select") select: String = AI_CHAT_COLUMNS,
        @Query("order") order: String = "created_at.asc",
        @Query("limit") limit: Int = 100
    ): List<SupabaseAiChatRow>

    @GET("rest/v1/mega_ai_chats")
    suspend fun fetchAiChatsForChat(
        @Query("user_id") userIdFilter: String,
        @Query("chat_id") chatIdFilter: String,
        @Query("select") select: String = AI_CHAT_COLUMNS,
        @Query("order") order: String = "created_at.asc",
        @Query("limit") limit: Int = 100
    ): List<SupabaseAiChatRow>

    @GET("rest/v1/notifications")
    suspend fun fetchNotifications(
        @Query("user_id") userIdFilter: String,
        @Query("type") typeFilter: String? = "neq.message_reaction",
        @Query("select") select: String = NOTIFICATION_COLUMNS,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 50
    ): List<SupabaseNotificationRow>

    @POST("rest/v1/rpc/get_feed")
    suspend fun getFeedRpc(
        @Body payload: JsonObject
    ): List<JsonObject>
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

    @Volatile
    var currentRefreshToken: String? = null

    @Volatile
    var currentTokenExpiresAtMs: Long = 0L

    @Volatile
    var lastStorageError: String? = null

    @Volatile
    private var appContextRef: android.content.Context? = null

    @Volatile
    var lastInsertError: String? = null

    private val tokenRefreshMutex = Mutex()
    private val pushTokenMutex = Mutex()
    private val isPushRegistrationInProgress = java.util.concurrent.atomic.AtomicBoolean(false)
    @Volatile
    private var inFlightPushUserId: String? = null
    private val pushRegistrationScope = CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    private val lastResumeRegTimeByUser = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private const val APP_RESUME_THROTTLE_MS = 60_000L
    private const val PUSH_DEBUG_PREFS = "megachat_push_debug_prefs"

    @Volatile
    var lastPushRegistrationError: String? = null

    @Volatile
    var lastPushHttpCode: Int? = null

    @Volatile
    var lastPushHttpMessage: String? = null

    data class PushDebugState(
        val lastSource: String = "none",
        val stageReached: String = "idle",
        val sessionStatus: String = "unknown",
        val firebaseInitStatus: String = "unknown",
        val tokenLength: Int? = null,
        val validationResult: String = "none",
        val upsertHttpCode: Int? = null,
        val upsertMessage: String = "none",
        val lastAttemptTimeMs: Long = 0L,
        val isRunning: Boolean = false
    )

    private val _pushDebugState = kotlinx.coroutines.flow.MutableStateFlow(PushDebugState())
    val pushDebugState: kotlinx.coroutines.flow.StateFlow<PushDebugState> = _pushDebugState
    private val pushDebugLoaded = java.util.concurrent.atomic.AtomicBoolean(false)

    private fun loadPushDebugStateIfNeeded(context: android.content.Context?) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        if (!pushDebugLoaded.compareAndSet(false, true)) return
        runCatching {
            val sp = ctx.getSharedPreferences(PUSH_DEBUG_PREFS, android.content.Context.MODE_PRIVATE)
            val savedLen = sp.getInt("token_length", -1).takeIf { it >= 0 }
            val savedCode = sp.getInt("upsert_http_code", -1).takeIf { it >= 0 }
            _pushDebugState.value = PushDebugState(
                lastSource = sp.getString("last_source", "none").orEmpty().ifBlank { "none" },
                stageReached = sp.getString("stage_reached", "idle").orEmpty().ifBlank { "idle" },
                sessionStatus = sp.getString("session_status", "unknown").orEmpty().ifBlank { "unknown" },
                firebaseInitStatus = sp.getString("firebase_init_status", "unknown").orEmpty().ifBlank { "unknown" },
                tokenLength = savedLen,
                validationResult = sp.getString("validation_result", "none").orEmpty().ifBlank { "none" },
                upsertHttpCode = savedCode,
                upsertMessage = sp.getString("upsert_message", "none").orEmpty().ifBlank { "none" },
                lastAttemptTimeMs = sp.getLong("last_attempt_time_ms", 0L),
                isRunning = false
            )
        }
    }

    private fun updatePushDebugState(
        context: android.content.Context? = appContextRef,
        transform: (PushDebugState) -> PushDebugState
    ) {
        loadPushDebugStateIfNeeded(context)
        val updated = transform(_pushDebugState.value)
        _pushDebugState.value = updated
        val ctx = context?.applicationContext ?: appContextRef ?: return
        runCatching {
            val editor = ctx.getSharedPreferences(PUSH_DEBUG_PREFS, android.content.Context.MODE_PRIVATE).edit()
            editor.putString("last_source", updated.lastSource)
            editor.putString("stage_reached", updated.stageReached)
            editor.putString("session_status", updated.sessionStatus)
            editor.putString("firebase_init_status", updated.firebaseInitStatus)
            if (updated.tokenLength != null) editor.putInt("token_length", updated.tokenLength) else editor.remove("token_length")
            editor.putString("validation_result", updated.validationResult)
            if (updated.upsertHttpCode != null) editor.putInt("upsert_http_code", updated.upsertHttpCode) else editor.remove("upsert_http_code")
            editor.putString("upsert_message", updated.upsertMessage)
            editor.putLong("last_attempt_time_ms", updated.lastAttemptTimeMs)
            editor.apply()
        }
    }

    private val appStartStoryCleanupDone = java.util.concurrent.atomic.AtomicBoolean(false)
    private val waveTextIdToRemoteUuid = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val remoteUuidToWaveTextId = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun clearInMemoryCaches() {
        cachedProfilePrivacyMap.clear()
        recentLocalStoryViewsMs.clear()
        recentLocalStoryLikes.clear()
        waveTextIdToRemoteUuid.clear()
        remoteUuidToWaveTextId.clear()
    }

    fun getCachedWaveTextIdByUuid(uuid: String): String? =
        remoteUuidToWaveTextId[uuid.trim()]?.takeIf { it.isNotBlank() }

    fun initSessionContext(context: android.content.Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        loadPushDebugStateIfNeeded(appCtx)
        if (currentAccessToken.isNullOrBlank()) {
            restoreSessionForUser(appCtx, EncryptedPrefs(appCtx).get("current_uid"))
        }
    }

    internal fun persistSessionToPrefs(
        context: android.content.Context?,
        user: SupabaseAuthUser?,
        accessToken: String?,
        refreshToken: String?,
        expiresInSec: Long?
    ) {
        val ctx = context?.applicationContext ?: appContextRef ?: return
        if (isAnonymousAuthSession(user, accessToken)) {
            Log.w("MEGA_LOGIN", "Blocked persisting anonymous auth session")
            clearActiveSession(ctx)
            return
        }
        val encPrefs = EncryptedPrefs(ctx)
        val uid = user?.id?.takeIf { it.isNotBlank() } ?: extractJwtSub(accessToken)
        val expiresAtMs = if (expiresInSec != null && expiresInSec > 0L) {
            System.currentTimeMillis() + expiresInSec * 1000L
        } else {
            extractJwtExpMs(accessToken)
        }
        currentTokenExpiresAtMs = expiresAtMs
        if (!accessToken.isNullOrBlank()) {
            encPrefs.save("auth_access_token", accessToken)
            if (!uid.isNullOrBlank()) {
                encPrefs.save("auth_access_token_$uid", accessToken)
            }
        }
        if (!refreshToken.isNullOrBlank()) {
            currentRefreshToken = refreshToken
            encPrefs.save("auth_refresh_token", refreshToken)
            if (!uid.isNullOrBlank()) {
                val savedEnc = com.example.security.SavedAccountCacheHelper
                    .saveEncryptedRefreshCredential(ctx, uid, refreshToken)
                if (savedEnc) {
                    // Do not leave plaintext per-account refresh token in SharedPreferences
                    encPrefs.remove("auth_refresh_token_$uid")
                } else {
                    encPrefs.save("auth_refresh_token_$uid", refreshToken)
                }
            }
        }
        if (expiresAtMs > 0L) {
            encPrefs.save("auth_expires_at_ms", expiresAtMs.toString())
            if (!uid.isNullOrBlank()) {
                encPrefs.save("auth_expires_at_ms_$uid", expiresAtMs.toString())
            }
        }
        if (!uid.isNullOrBlank()) {
            encPrefs.save("auth_user_id", uid)
            com.example.cache.LocalStorageAndNetworkManager.setActiveUserId(ctx, uid)
        }
        val cleanEmail = user?.email?.trim().orEmpty()
        if (cleanEmail.isNotBlank()) {
            encPrefs.save("auth_user_email", cleanEmail)
            if (!uid.isNullOrBlank()) {
                encPrefs.save("auth_user_email_$uid", cleanEmail)
            }
        }
    }

    fun restoreSessionForUser(context: android.content.Context, userId: String? = null) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val encPrefs = EncryptedPrefs(appCtx)
        val targetUid = userId?.trim()?.takeIf { it.isNotBlank() }
        val activeStoredUid = encPrefs.get("auth_user_id")
        val savedAccess = targetUid?.let { encPrefs.get("auth_access_token_$it") }?.takeIf { it.isNotBlank() }
            ?: if (targetUid == null || targetUid == activeStoredUid) encPrefs.get("auth_access_token") else null
        val savedRefresh = targetUid?.let { uid ->
            val fromKeystore = com.example.security.SavedAccountCacheHelper
                .getEncryptedRefreshCredential(appCtx, uid)
                ?.takeIf { it.isNotBlank() }
            if (fromKeystore != null) {
                fromKeystore
            } else {
                val legacy = encPrefs.get("auth_refresh_token_$uid")?.takeIf { it.isNotBlank() }
                if (legacy != null) {
                    val migrated = com.example.security.SavedAccountCacheHelper
                        .saveEncryptedRefreshCredential(appCtx, uid, legacy)
                    if (migrated) encPrefs.remove("auth_refresh_token_$uid")
                }
                legacy
            }
        } ?: if (targetUid == null || targetUid == activeStoredUid) {
            activeStoredUid?.let {
                com.example.security.SavedAccountCacheHelper.getEncryptedRefreshCredential(appCtx, it)
            }?.takeIf { it.isNotBlank() } ?: encPrefs.get("auth_refresh_token")
        } else null
        val savedExp = (targetUid?.let { encPrefs.get("auth_expires_at_ms_$it") }
            ?: if (targetUid == null || targetUid == activeStoredUid) encPrefs.get("auth_expires_at_ms") else null)
            ?.toLongOrNull() ?: 0L
        val savedEmail = targetUid?.let { encPrefs.get("auth_user_email_$it") }?.takeIf { it.isNotBlank() }
            ?: if (targetUid == null || targetUid == activeStoredUid) {
                encPrefs.get("auth_user_email") ?: encPrefs.get("current_email")
            } else null
        val resolvedUid = targetUid ?: activeStoredUid ?: extractJwtSub(savedAccess)
        if (isAnonymousAuthSession(null, savedAccess)) {
            Log.w("MEGA_LOGIN", "Cleared stored anonymous session during restore")
            clearActiveSession(appCtx)
            return
        }

        currentAccessToken = savedAccess?.takeIf { it.isNotBlank() }
        currentRefreshToken = savedRefresh?.takeIf { it.isNotBlank() }
        currentTokenExpiresAtMs = if (savedExp > 0L) savedExp else extractJwtExpMs(savedAccess)
        lastSignedInUser = if (!resolvedUid.isNullOrBlank()) {
            SupabaseAuthUser(id = resolvedUid, email = savedEmail)
        } else {
            null
        }
        if (!savedAccess.isNullOrBlank()) {
            encPrefs.save("auth_access_token", savedAccess)
        } else if (targetUid != null) {
            encPrefs.remove("auth_access_token")
        }
        if (!savedRefresh.isNullOrBlank()) {
            encPrefs.save("auth_refresh_token", savedRefresh)
        } else if (targetUid != null) {
            encPrefs.remove("auth_refresh_token")
        }
        if (!resolvedUid.isNullOrBlank()) {
            encPrefs.save("auth_user_id", resolvedUid)
            encPrefs.restoreKeysForUser(resolvedUid)
            com.example.cache.LocalStorageAndNetworkManager.setActiveUserId(appCtx, resolvedUid)
        }
        if (!savedEmail.isNullOrBlank()) {
            encPrefs.save("auth_user_email", savedEmail)
        }
    }

    fun clearActiveSession(context: android.content.Context? = null) {
        val ctx = context?.applicationContext ?: appContextRef
        lastSignedInUser = null
        currentAccessToken = null
        currentRefreshToken = null
        currentTokenExpiresAtMs = 0L
        clearInMemoryCaches()
        if (ctx != null) {
            com.example.cache.LocalStorageAndNetworkManager.setActiveUserId(ctx, "")
            val encPrefs = EncryptedPrefs(ctx)
            val prevUid = encPrefs.get("current_uid")?.trim()?.takeIf { it.isNotBlank() }
                ?: encPrefs.get("auth_user_id")?.trim()?.takeIf { it.isNotBlank() }
            if (!prevUid.isNullOrBlank()) {
                encPrefs.getPrivateKey()?.takeIf { it.isNotBlank() }?.let { priv ->
                    encPrefs.savePrivateKeyForUser(prevUid, priv)
                }
                encPrefs.getPublicKey()?.takeIf { it.isNotBlank() }?.let { pub ->
                    encPrefs.savePublicKeyForUser(prevUid, pub)
                }
                encPrefs.get("my_public_key")?.takeIf { it.isNotBlank() }?.let { myPub ->
                    encPrefs.save("my_public_key_$prevUid", myPub)
                }
            }
            encPrefs.remove("auth_access_token")
            encPrefs.remove("auth_refresh_token")
            encPrefs.remove("auth_expires_at_ms")
            encPrefs.remove("auth_user_id")
            encPrefs.remove("auth_user_email")
            encPrefs.remove("current_uid")
            encPrefs.remove("current_username")
            encPrefs.remove("current_email")
            encPrefs.clearActiveEncryptionKeys()
        }
    }

    private fun decodeJwtPayload(jwt: String?): JsonObject? {
        if (jwt.isNullOrBlank()) return null
        val parts = jwt.split(".")
        if (parts.size < 2) return null
        return runCatching {
            val decodedBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            json.parseToJsonElement(String(decodedBytes, Charsets.UTF_8)).jsonObject
        }.getOrNull()
    }

    private fun extractJwtSub(jwt: String?): String? {
        return decodeJwtPayload(jwt)?.get("sub")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
    }

    private fun extractJwtEmail(jwt: String?): String? {
        return decodeJwtPayload(jwt)?.get("email")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun extractJwtExpMs(jwt: String?): Long {
        val expSec = decodeJwtPayload(jwt)?.get("exp")?.jsonPrimitive?.longOrNull ?: return 0L
        return expSec * 1000L
    }

    fun isAnonymousAuthSession(
        user: SupabaseAuthUser? = lastSignedInUser,
        accessToken: String? = currentAccessToken
    ): Boolean {
        if (user?.is_anonymous == true) return true
        if (user?.role?.trim()?.equals("anon", ignoreCase = true) == true) return true
        val userAppProvider = user?.app_metadata
            ?.get("provider")
            ?.jsonPrimitive
            ?.contentOrNull
            ?.trim()
        if (userAppProvider?.equals("anonymous", ignoreCase = true) == true) return true

        val payload = decodeJwtPayload(accessToken) ?: return false
        if (payload["is_anonymous"]?.jsonPrimitive?.booleanOrNull == true) return true
        val jwtRole = payload["role"]?.jsonPrimitive?.contentOrNull?.trim()
        if (jwtRole?.equals("anon", ignoreCase = true) == true) return true
        val jwtAppProvider = payload["app_metadata"]
            ?.takeIf { it is JsonObject }
            ?.jsonObject
            ?.get("provider")
            ?.jsonPrimitive
            ?.contentOrNull
            ?.trim()
        if (jwtAppProvider?.equals("anonymous", ignoreCase = true) == true) return true
        val amrArray = payload["amr"]?.takeIf { it is JsonArray }?.jsonArray
        if (amrArray != null) {
            val hasAnonMethod = amrArray.any { item ->
                item is JsonObject &&
                    item["method"]?.jsonPrimitive?.contentOrNull?.trim()?.equals("anonymous", ignoreCase = true) == true
            }
            if (hasAnonMethod) return true
        }
        return false
    }

    fun currentAuthUserId(): String? {
        if (isAnonymousAuthSession()) return null
        return extractJwtSub(currentAccessToken) ?: lastSignedInUser?.id?.takeIf { it.isNotBlank() }
    }

    enum class RefreshOutcome {
        SUCCESS,
        REVOKED,
        EXPIRED_OR_INVALID,
        OFFLINE
    }

    @Volatile
    var lastRefreshOutcome: RefreshOutcome = RefreshOutcome.SUCCESS
        private set

    private fun classifyRefreshThrowable(t: Throwable): RefreshOutcome {
        return when (t) {
            is retrofit2.HttpException -> {
                val code = t.code()
                val errBody = runCatching { t.response()?.errorBody()?.string().orEmpty() }
                    .getOrDefault("")
                    .lowercase(Locale.US)
                when {
                    code in 500..599 -> RefreshOutcome.OFFLINE
                    code in listOf(400, 401, 403) && (
                        errBody.contains("session_not_found") ||
                            errBody.contains("revoked") ||
                            errBody.contains("session has been revoked") ||
                            errBody.contains("user_banned")
                        ) -> RefreshOutcome.REVOKED
                    code in listOf(400, 401, 403) -> RefreshOutcome.EXPIRED_OR_INVALID
                    else -> RefreshOutcome.OFFLINE
                }
            }
            is java.io.IOException -> RefreshOutcome.OFFLINE
            else -> {
                val msg = t.message.orEmpty().lowercase(Locale.US)
                if (msg.contains("session_not_found") || msg.contains("revoked")) {
                    RefreshOutcome.REVOKED
                } else {
                    RefreshOutcome.OFFLINE
                }
            }
        }
    }

    suspend fun ensureValidAccessToken(forceRefresh: Boolean = false): String? = withContext(Dispatchers.IO) {
        tokenRefreshMutex.withLock {
            val existing = currentAccessToken
            val now = System.currentTimeMillis()
            val expMs = if (currentTokenExpiresAtMs > 0L) currentTokenExpiresAtMs else extractJwtExpMs(existing)
            val isStillFresh = !existing.isNullOrBlank() && (expMs == 0L || now < expMs - 45_000L)
            if (!forceRefresh && isStillFresh) {
                lastRefreshOutcome = RefreshOutcome.SUCCESS
                return@withLock existing
            }
            val refresh = currentRefreshToken?.takeIf { it.isNotBlank() }
                ?: appContextRef?.let { ctx ->
                    val enc = EncryptedPrefs(ctx)
                    val uid = currentAuthUserId() ?: enc.get("current_uid")
                    uid?.let {
                        com.example.security.SavedAccountCacheHelper.getEncryptedRefreshCredential(ctx, it)
                            ?.takeIf { tok -> tok.isNotBlank() }
                            ?: enc.get("auth_refresh_token_$it")?.takeIf { tok -> tok.isNotBlank() }
                    } ?: enc.get("auth_refresh_token")
                }
            val service = api
            if (!refresh.isNullOrBlank() && service != null) {
                try {
                    val refreshed = service.refreshAccessToken(
                        credentials = SupabaseRefreshCredentials(refresh_token = refresh)
                    )
                    if (!refreshed.access_token.isNullOrBlank()) {
                        val authUser = refreshed.user ?: lastSignedInUser
                        if (isAnonymousAuthSession(authUser, refreshed.access_token)) {
                            Log.w("MEGA_LOGIN", "Rejected anonymous token refresh")
                            clearActiveSession(appContextRef)
                            lastRefreshOutcome = RefreshOutcome.EXPIRED_OR_INVALID
                            return@withLock null
                        }
                        currentAccessToken = refreshed.access_token
                        currentRefreshToken = refreshed.refresh_token ?: refresh
                        if (authUser != null) lastSignedInUser = authUser
                        persistSessionToPrefs(
                            context = appContextRef,
                            user = authUser,
                            accessToken = refreshed.access_token,
                            refreshToken = currentRefreshToken,
                            expiresInSec = refreshed.expires_in
                        )
                        lastRefreshOutcome = RefreshOutcome.SUCCESS
                        return@withLock currentAccessToken
                    } else {
                        lastRefreshOutcome = RefreshOutcome.EXPIRED_OR_INVALID
                    }
                } catch (t: Throwable) {
                    val outcome = classifyRefreshThrowable(t)
                    lastRefreshOutcome = outcome
                    Log.w("MEGA_LOGIN", "Token refresh outcome=$outcome: ${t.message}")
                    if (outcome == RefreshOutcome.REVOKED || outcome == RefreshOutcome.EXPIRED_OR_INVALID) {
                        return@withLock null
                    }
                }
            } else if (refresh.isNullOrBlank()) {
                lastRefreshOutcome = RefreshOutcome.EXPIRED_OR_INVALID
            }
            existing
        }
    }

    /**
     * Validates a saved account's Keystore-encrypted refresh credential for quick sign-in
     * without wiping the saved card on plain expiry or offline errors.
     */
    suspend fun validateRefreshCredentialForQuickSignIn(
        context: android.content.Context,
        userId: String
    ): RefreshOutcome = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return@withContext RefreshOutcome.EXPIRED_OR_INVALID
        val service = api ?: return@withContext RefreshOutcome.OFFLINE

        val encPrefs = EncryptedPrefs(appCtx)
        val storedRefresh = com.example.security.SavedAccountCacheHelper
            .getEncryptedRefreshCredential(appCtx, cleanUid)
            ?.takeIf { it.isNotBlank() }
            ?: encPrefs.get("auth_refresh_token_$cleanUid")?.takeIf { it.isNotBlank() }
            ?: return@withContext RefreshOutcome.EXPIRED_OR_INVALID

        tokenRefreshMutex.withLock {
            try {
                val refreshed = service.refreshAccessToken(
                    credentials = SupabaseRefreshCredentials(refresh_token = storedRefresh)
                )
                val newAccess = refreshed.access_token?.takeIf { it.isNotBlank() }
                    ?: return@withLock RefreshOutcome.EXPIRED_OR_INVALID
                val authUser = refreshed.user ?: SupabaseAuthUser(id = cleanUid)
                if (isAnonymousAuthSession(authUser, newAccess)) {
                    com.example.security.SavedAccountCacheHelper.clearEncryptedRefreshCredential(appCtx, cleanUid)
                    return@withLock RefreshOutcome.EXPIRED_OR_INVALID
                }
                val newRefresh = refreshed.refresh_token?.takeIf { it.isNotBlank() } ?: storedRefresh
                currentAccessToken = newAccess
                currentRefreshToken = newRefresh
                lastSignedInUser = authUser
                persistSessionToPrefs(
                    context = appCtx,
                    user = authUser,
                    accessToken = newAccess,
                    refreshToken = newRefresh,
                    expiresInSec = refreshed.expires_in
                )
                lastRefreshOutcome = RefreshOutcome.SUCCESS
                RefreshOutcome.SUCCESS
            } catch (t: Throwable) {
                val outcome = classifyRefreshThrowable(t)
                lastRefreshOutcome = outcome
                if (outcome == RefreshOutcome.REVOKED || outcome == RefreshOutcome.EXPIRED_OR_INVALID) {
                    com.example.security.SavedAccountCacheHelper.clearEncryptedRefreshCredential(appCtx, cleanUid)
                    encPrefs.remove("auth_refresh_token_$cleanUid")
                }
                outcome
            }
        }
    }

    fun isConfigured(): Boolean {
        val url = Supabase.supabaseUrl
        val key = Supabase.supabaseKey
        return (url.startsWith("https://") || url.startsWith("http://")) &&
            url != "https://your-project.supabase.co" &&
            key.isNotBlank() &&
            key != "MY_SUPABASE_ANON_KEY"
    }

    suspend fun update(table: String, id: String, payload: Map<String, Any?>): Boolean = withContext(Dispatchers.IO) {
        if (missingRemoteTables.contains(table)) return@withContext false
        val service = api ?: return@withContext false
        
        val jsonMap = mutableMapOf<String, JsonElement>()
        for ((k, v) in payload) {
            jsonMap[k] = when (v) {
                null -> JsonNull
                is String -> JsonPrimitive(v)
                is Number -> JsonPrimitive(v)
                is Boolean -> JsonPrimitive(v)
                else -> JsonPrimitive(v.toString())
            }
        }
        
        runCatching {
            service.updateRow(table, "eq.$id", JsonObject(jsonMap))
            true
        }.getOrDefault(false)
    }

    private fun prepareUploadImageBytes(
        context: android.content.Context,
        uri: android.net.Uri,
        rawBytes: ByteArray,
        kind: UploadImageKind = UploadImageKind.POST
    ): ByteArray {
        return runCatching {
            val orientation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    android.media.ExifInterface(stream).getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL
                    )
                }
            }.getOrNull() ?: android.media.ExifInterface.ORIENTATION_NORMAL
            val degrees = when (orientation) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            MediaUploadOptimizer.compressImageBytes(
                rawBytes = rawBytes,
                kind = kind,
                exifRotationDegrees = degrees
            )
        }.getOrDefault(rawBytes)
    }

    suspend fun uploadMediaUriToBucket(
        context: android.content.Context,
        uri: android.net.Uri,
        bucketName: String,
        path: String,
        contentTypeOverride: String? = null,
        skipVideoCompression: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        initSessionContext(context)
        if (bucketName.trim().equals("chat-media", ignoreCase = true)) {
            lastStorageError = "Bucket 'chat-media' is locked/private and disabled."
            Log.e("SupabaseClient", lastStorageError!!)
            return@withContext null
        }
        var tempVideoFile: java.io.File? = null
        var compressedVideoFile: java.io.File? = null
        return@withContext try {
            val detectedMime = contentTypeOverride?.takeIf { it.isNotBlank() }
                ?: runCatching { context.contentResolver.getType(uri) }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: if (path.endsWith(".mp4", ignoreCase = true) || path.endsWith(".mov", ignoreCase = true)) {
                    "video/mp4"
                } else {
                    "image/jpeg"
                }
            val success = if (detectedMime.startsWith("image/", ignoreCase = true)) {
                val imageKind = MediaUploadOptimizer.resolveImageKind(bucketName, path)
                val rawBytes = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    val f = java.io.File(uri.path!!)
                    if (f.exists()) f.readBytes() else return@withContext null
                } else {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
                }
                val bytes = prepareUploadImageBytes(context, uri, rawBytes, imageKind)
                val sizeErr = MediaUploadOptimizer.validateFileSizeForBucket(bytes.size.toLong(), bucketName, isVideo = false)
                if (sizeErr != null) {
                    lastStorageError = sizeErr
                    Log.e("SupabaseClient", sizeErr)
                    return@withContext null
                }
                storage.from(bucketName).upload(
                    path = path,
                    bytes = bytes,
                    upsert = true,
                    contentType = "image/jpeg"
                )
            } else {
                val cacheDir = java.io.File(context.cacheDir, "supabase_upload_tmp").apply { mkdirs() }
                val tmp = java.io.File(cacheDir, "sb_${System.currentTimeMillis()}_${(1000..9999).random()}.bin")
                tempVideoFile = tmp
                val copied = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    val src = java.io.File(uri.path!!)
                    if (src.exists() && src.length() > 0L) {
                        src.inputStream().use { input -> tmp.outputStream().use { out -> input.copyTo(out, 32 * 1024) } }
                        true
                    } else false
                } else {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        tmp.outputStream().use { out -> input.copyTo(out, 32 * 1024) }
                        true
                    } ?: false
                }
                if (!copied || !tmp.exists() || tmp.length() <= 0L) {
                    return@withContext null
                }
                val fileToUpload = if (!skipVideoCompression && detectedMime.startsWith("video/", ignoreCase = true)) {
                    compressedVideoFile = MediaUploadOptimizer.compressVideoTo720p(context, tmp)
                    compressedVideoFile ?: tmp
                } else {
                    tmp
                }
                val sizeErr = MediaUploadOptimizer.validateFileSizeForBucket(
                    fileToUpload.length(),
                    bucketName,
                    isVideo = detectedMime.startsWith("video/", ignoreCase = true)
                )
                if (sizeErr != null) {
                    lastStorageError = sizeErr
                    Log.e("SupabaseClient", sizeErr)
                    return@withContext null
                }
                storage.from(bucketName).uploadFile(
                    path = path,
                    file = fileToUpload,
                    upsert = true,
                    contentType = detectedMime
                )
            }
            if (success) {
                val publicUrl = storage.from(bucketName).publicUrl(path)
                if (MediaUploadOptimizer.isValidPublicSupabaseMediaUrl(publicUrl)) {
                    publicUrl
                } else {
                    lastStorageError = "Invalid public URL returned by storage: $publicUrl"
                    null
                }
            } else {
                null
            }
        } catch (e: Exception) {
            lastStorageError = e.message
            Log.e("SupabaseClient", "Failed to upload to $bucketName: ${e.message}")
            null
        } finally {
            runCatching { compressedVideoFile?.delete() }
            runCatching { tempVideoFile?.delete() }
        }
    }

    val missingRemoteTables: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
    private val missingColumnsByTable = java.util.concurrent.ConcurrentHashMap<String, MutableSet<String>>()

    @Volatile
    private var cachedApi: SupabasePostgrestApi? = null

    @Volatile
    internal var testBaseUrlOverride: String? = null

    @androidx.annotation.VisibleForTesting
    internal fun setTestBaseUrlOverrideForTesting(url: String?) {
        synchronized(this) {
            testBaseUrlOverride = url?.trim()?.takeIf { it.isNotBlank() }
            cachedApi = null
        }
    }

    internal fun effectiveBaseUrl(): String {
        val overrideUrl = testBaseUrlOverride?.trim().orEmpty()
        if (overrideUrl.startsWith("http://") || overrideUrl.startsWith("https://")) {
            return overrideUrl.trimEnd('/')
        }
        val rawUrl = Supabase.supabaseUrl.trim()
        return if ((rawUrl.startsWith("https://") || rawUrl.startsWith("http://")) && rawUrl.contains(".")) {
            rawUrl.trimEnd('/')
        } else {
            com.megachatgo.data.Supabase.DEFAULT_SUPABASE_URL.trimEnd('/')
        }
    }

    internal fun effectiveAnonKey(): String {
        val rawKey = Supabase.supabaseKey.trim()
        return if (rawKey.isNotBlank() && rawKey != "MY_SUPABASE_ANON_KEY" && rawKey.length > 20) {
            rawKey
        } else {
            com.megachatgo.data.Supabase.DEFAULT_SUPABASE_ANON_KEY
        }
    }

    fun getOrInitApi(): SupabasePostgrestApi {
        cachedApi?.let { return it }
        return synchronized(this) {
            cachedApi?.let { return it }
            val validUrl = effectiveBaseUrl() + "/"
            val rawKey = Supabase.supabaseKey.trim()
            val anonKey = if (rawKey.isNotBlank() && rawKey != "MY_SUPABASE_ANON_KEY" && rawKey.length > 20) {
                rawKey
            } else {
                com.megachatgo.data.Supabase.DEFAULT_SUPABASE_ANON_KEY
            }

            val authInterceptor = Interceptor { chain ->
                val requestPath = chain.request().url.encodedPath
                val isAuthEndpoint = requestPath.startsWith("/auth/v1/")
                val token = if (isAuthEndpoint) anonKey else (currentAccessToken ?: anonKey)
                val reqBuilder = chain.request().newBuilder()
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                if (!isAuthEndpoint) {
                    reqBuilder.header("Prefer", "return=minimal")
                }
                chain.proceed(reqBuilder.build())
            }

            val trafficInterceptor = Interceptor { chain ->
                val req = chain.request()
                val reqBytes = runCatching { req.body?.contentLength()?.coerceAtLeast(0L) ?: 0L }.getOrDefault(0L)
                val ctx = appContextRef
                if (ctx != null && reqBytes > 0L) {
                    com.example.cache.LocalStorageAndNetworkManager.recordSentBytes(
                        ctx,
                        reqBytes,
                        com.example.cache.TrafficCategory.MESSAGES
                    )
                }
                val resp = chain.proceed(req)
                if (ctx != null) {
                    val respBytes = runCatching {
                        val contentLen = resp.body?.contentLength() ?: -1L
                        if (contentLen > 0L) {
                            contentLen
                        } else {
                            resp.peekBody(256L * 1024L).bytes().size.toLong()
                        }
                    }.getOrDefault(0L)
                    if (respBytes > 0L) {
                        com.example.cache.LocalStorageAndNetworkManager.recordReceivedBytes(
                            ctx,
                            respBytes,
                            com.example.cache.TrafficCategory.MESSAGES
                        )
                    }
                }
                resp
            }

            val okHttp = OkHttpClient.Builder()
                .connectTimeout(15000, TimeUnit.MILLISECONDS)
                .readTimeout(15000, TimeUnit.MILLISECONDS)
                .writeTimeout(15000, TimeUnit.MILLISECONDS)
                .addInterceptor(authInterceptor)
                .addNetworkInterceptor(trafficInterceptor)
                .build()

            val instance = try {
                Retrofit.Builder()
                    .baseUrl(validUrl)
                    .client(okHttp)
                    .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                    .build()
                    .create(SupabasePostgrestApi::class.java)
            } catch (e: Exception) {
                Log.e("SupabaseClient", "Failed to build Retrofit with $validUrl: ${e.message}", e)
                Retrofit.Builder()
                    .baseUrl(com.megachatgo.data.Supabase.DEFAULT_SUPABASE_URL.trimEnd('/') + "/")
                    .client(okHttp)
                    .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                    .build()
                    .create(SupabasePostgrestApi::class.java)
            }
            cachedApi = instance
            instance
        }
    }

    val api: SupabasePostgrestApi?
        get() = runCatching { getOrInitApi() }.getOrNull()

    private suspend fun mergeRemoteChatsPreservingLatest(
        dao: MegaDao,
        remoteChats: List<ChatThreadEntity>
    ) {
        if (remoteChats.isEmpty()) return
        val changed = mutableListOf<ChatThreadEntity>()
        for (remote in remoteChats) {
            val local = dao.getChatById(remote.id)
            if (local == null || remote.sortOrder > local.sortOrder) {
                val normalized = if (remote.sortOrder > 1_000_000_000_000L) {
                    remote.copy(
                        timestampText = formatMegaChatListTimestamp(remote.sortOrder),
                        unreadCount = local?.unreadCount ?: remote.unreadCount
                    )
                } else {
                    remote.copy(unreadCount = local?.unreadCount ?: remote.unreadCount)
                }
                if (local == null || local != normalized) {
                    changed.add(normalized)
                }
            }
        }
        if (changed.isNotEmpty()) {
            dao.insertChats(changed)
        }
    }

    fun parseTimestamptzToMillis(rawCreatedAt: String?): Long {
        val trimmed = rawCreatedAt?.trim().orEmpty()
        if (trimmed.isBlank()) return 0L
        trimmed.toLongOrNull()?.takeIf { it > 0L }?.let { num ->
            return if (num < 10_000_000_000L) num * 1000L else num
        }
        val timeOnlyRegex = Regex("""^(\d{1,2}):(\d{2})(?::(\d{2}))?\s*(Z|[+-]\d{2}(?::?\d{2})?)$""", RegexOption.IGNORE_CASE)
        timeOnlyRegex.matchEntire(trimmed)?.let { m ->
            return runCatching {
                val hh = m.groupValues[1].padStart(2, '0')
                val mm = m.groupValues[2]
                val ss = m.groupValues[3].ifBlank { "00" }
                val rawOff = m.groupValues[4].uppercase(Locale.US)
                val normOff = when {
                    rawOff == "Z" -> "Z"
                    rawOff.length == 3 -> "$rawOff:00"
                    rawOff.length == 5 && !rawOff.contains(":") -> "${rawOff.substring(0, 3)}:${rawOff.substring(3, 5)}"
                    else -> rawOff
                }
                val todayUtc = java.time.LocalDate.now(java.time.ZoneOffset.UTC)
                val iso = "${todayUtc}T$hh:$mm:$ss$normOff"
                java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli()
            }.getOrDefault(0L)
        }
        return try {
            java.time.Instant.parse(trimmed).toEpochMilli()
        } catch (_: Exception) {
            try {
                var clean = trimmed.replace(" ", "T")
                clean = when {
                    clean.endsWith("+00") || clean.endsWith("-00") -> "${clean.dropLast(3)}+00:00"
                    Regex(""".*[+-]\d{2}$""").matches(clean) -> "$clean:00"
                    Regex(""".*[+-]\d{4}$""").matches(clean) -> {
                        "${clean.dropLast(2)}:${clean.takeLast(2)}"
                    }
                    !clean.endsWith("Z", ignoreCase = true) &&
                        !Regex(""".*[+-]\d{2}:\d{2}$""").matches(clean) &&
                        clean.contains("T") -> "${clean}Z"
                    else -> clean
                }
                java.time.OffsetDateTime.parse(clean).toInstant().toEpochMilli()
            } catch (_: Exception) {
                try {
                    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                        timeZone = java.util.TimeZone.getTimeZone("UTC")
                    }
                    val stripped = trimmed.substringBefore(".").substringBefore("+").substringBefore("Z").replace(" ", "T")
                    sdf.parse(stripped)?.time ?: 0L
                } catch (_: Exception) {
                    0L
                }
            }
        }
    }

    fun formatMegaChatListTimestamp(rawCreatedAt: String?): String {
        val epoch = parseTimestamptzToMillis(rawCreatedAt)
        if (epoch <= 0L) return ""
        return formatMegaChatListTimestamp(epoch)
    }

    fun formatMegaChatListTimestamp(epochMillis: Long): String {
        return formatMegaChatListTimestamp(epochMillis, System.currentTimeMillis())
    }

    fun formatMegaChatListTimestamp(epochMillis: Long, nowMillis: Long): String {
        if (epochMillis <= 0L) return ""
        return try {
            val zone = java.time.ZoneId.systemDefault()
            val instant = java.time.Instant.ofEpochMilli(epochMillis)
            val msgZdt = java.time.ZonedDateTime.ofInstant(instant, zone)
            val nowZdt = java.time.ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMillis), zone)
            val today = nowZdt.toLocalDate()
            val msgDate = msgZdt.toLocalDate()
            val daysAgo = java.time.temporal.ChronoUnit.DAYS.between(msgDate, today)
            val monthsAgo = java.time.temporal.ChronoUnit.MONTHS.between(msgDate, today)
            val yearsAgo = java.time.temporal.ChronoUnit.YEARS.between(msgDate, today)
            val hhMm = java.time.format.DateTimeFormatter.ofPattern("HH:mm", Locale.US).format(msgZdt)
            when {
                yearsAgo >= 10L -> "A decade ago"
                yearsAgo in 2L..9L -> "$yearsAgo years ago"
                yearsAgo == 1L -> "A year ago"
                monthsAgo in 6L..11L -> "$monthsAgo months ago"
                monthsAgo in 1L..5L || daysAgo >= 30L -> {
                    java.time.format.DateTimeFormatter.ofPattern("MMM dd yyyy", Locale.ENGLISH).format(msgZdt)
                }
                daysAgo in 14L..29L -> "2 weeks ago"
                daysAgo in 8L..13L -> {
                    val dayName = msgZdt.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)
                    "Last week $dayName"
                }
                daysAgo == 7L -> "A week ago"
                daysAgo == 6L -> "Days back"
                daysAgo == 5L -> msgZdt.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH)
                daysAgo == 4L -> "4 days ago"
                daysAgo == 3L -> "3 days ago"
                daysAgo == 2L -> "Day before Yesterday"
                daysAgo == 1L -> "Yesterday"
                else -> {
                    val elapsedMs = (nowMillis - epochMillis).coerceAtLeast(0L)
                    if (elapsedMs > 6L * 60L * 60L * 1000L) {
                        "Today $hhMm"
                    } else {
                        hhMm
                    }
                }
            }
        } catch (_: Exception) {
            ""
        }
    }

    fun resolveChatListTimestamp(
        createdAtStr: String?,
        latestMsgCreatedAt: Long,
        chatSortOrder: Long,
        fallbackTimestampText: String
    ): String {
        val fromCreatedAtStr = parseTimestamptzToMillis(createdAtStr)
        if (fromCreatedAtStr > 0L) {
            return formatMegaChatListTimestamp(fromCreatedAtStr)
        }
        if (latestMsgCreatedAt > 0L) {
            return formatMegaChatListTimestamp(latestMsgCreatedAt)
        }
        if (chatSortOrder > 1_000_000_000_000L) {
            return formatMegaChatListTimestamp(chatSortOrder)
        }
        val fromFallback = parseTimestamptzToMillis(fallbackTimestampText)
        if (fromFallback > 0L) {
            return formatMegaChatListTimestamp(fromFallback)
        }
        val trimmed = fallbackTimestampText.trim()
        return when {
            trimmed.equals("Now", ignoreCase = true) || trimmed.equals("Just now", ignoreCase = true) -> {
                formatMegaChatListTimestamp(System.currentTimeMillis())
            }
            trimmed.equals("2 days ago", ignoreCase = true) -> "Day before Yesterday"
            trimmed.startsWith("Today,", ignoreCase = true) -> {
                formatMegaChatListTimestamp(System.currentTimeMillis())
            }
            else -> trimmed
        }
    }

    fun formatRelativeTimeFromEpoch(epochMs: Long): String {
        if (epochMs <= 0L) return "Just now"
        val nowMs = System.currentTimeMillis()
        val diffMs = (nowMs - epochMs).coerceAtLeast(0L)
        val totalMinutes = diffMs / 60_000L
        if (totalMinutes <= 1L) return "Just now"
        if (totalMinutes < 60L) return "$totalMinutes mins ago"
        val totalHours = diffMs / 3_600_000L
        if (totalHours == 1L) return "1 hour ago"
        if (totalHours in 2L..5L) return "$totalHours hours ago"

        val zone = java.time.ZoneId.systemDefault()
        val postDate = java.time.Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()
        val todayDate = java.time.Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        if (postDate == todayDate) {
            return "Earlier today"
        }
        val daysBetween = java.time.temporal.ChronoUnit.DAYS.between(postDate, todayDate).coerceAtLeast(1L)
        return when {
            daysBetween == 1L -> "1 day ago"
            daysBetween < 7L -> "$daysBetween days ago"
            daysBetween < 30L -> {
                val weeks = (daysBetween / 7L).coerceAtLeast(1L)
                if (weeks == 1L) "1 week ago" else "$weeks weeks ago"
            }
            daysBetween < 365L -> {
                val months = (daysBetween / 30L).coerceAtLeast(1L)
                if (months == 1L) "A month ago" else "$months months ago"
            }
            else -> {
                val years = (daysBetween / 365L).coerceAtLeast(1L)
                if (years == 1L) "A year ago" else "$years years ago"
            }
        }
    }

    fun formatSupabasePostTime(rawCreatedAt: String?): String {
        val epoch = parseTimestamptzToMillis(rawCreatedAt)
        if (epoch <= 0L) return ""
        return formatRelativeTimeFromEpoch(epoch)
    }

    suspend fun fetchUpdatePostsFromRest(): List<JsonObject> = withContext(Dispatchers.IO) {
        runCatching { api?.fetchUpdatePosts().orEmpty() }.getOrDefault(emptyList())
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
        val effectiveTimeoutMs = if (tab == MegaBottomTab.PEEPS) {
            maxOf(maxWaitMs, BACKGROUND_SYNC_TIMEOUT_MS)
        } else {
            maxWaitMs
        }
        withTimeoutOrNull(effectiveTimeoutMs) {
            runCatching {
                coroutineScope {
                    when (tab) {
                        MegaBottomTab.UPDATES -> {
                            val storiesDeferred = async { fetchActiveStoriesFromSupabase(dao) }
                            val postsDeferred = async { service.fetchUpdatePosts() }
                            val remoteStories = storiesDeferred.await()
                            val remotePostsJson = postsDeferred.await()
                            val mappedPosts = remotePostsJson.filter { json ->
                                val isDeleted = json["is_deleted"]?.jsonPrimitive?.booleanOrNull ?: false
                                !isDeleted
                            }.map { json ->
                                mapJsonToUpdatePostEntity(json)
                            }
                            val deletedPostIds = remotePostsJson.filter { json ->
                                json["is_deleted"]?.jsonPrimitive?.booleanOrNull == true
                            }.mapNotNull { it["id"]?.jsonPrimitive?.contentOrNull }
                            if (remoteStories.isNotEmpty()) dao.insertStories(remoteStories)
                            if (mappedPosts.isNotEmpty()) dao.insertUpdatePosts(mappedPosts)
                            for (delId in deletedPostIds) {
                                dao.deleteUpdatePost(delId)
                                dao.deleteRepostsForPost(delId)
                            }
                        }
                        MegaBottomTab.WAVES -> {
                            fetchAllProfileWavesFromSupabase(dao)
                        }
                        MegaBottomTab.PEEPS -> {
                            fetchAccountsFromSupabase(dao)
                        }
                        MegaBottomTab.CHATS -> {
                            val remoteStories = fetchActiveStoriesFromSupabase(dao)
                            if (remoteStories.isNotEmpty()) dao.insertStories(remoteStories)
                        }
                        MegaBottomTab.PROFILE -> {
                            val remotePostsJson = service.fetchUpdatePosts()
                            val mappedPosts = remotePostsJson.filter { json ->
                                val isDeleted = json["is_deleted"]?.jsonPrimitive?.booleanOrNull ?: false
                                !isDeleted
                            }.map { json ->
                                mapJsonToUpdatePostEntity(json)
                            }
                            val deletedPostIds = remotePostsJson.filter { json ->
                                json["is_deleted"]?.jsonPrimitive?.booleanOrNull == true
                            }.mapNotNull { it["id"]?.jsonPrimitive?.contentOrNull }
                            if (mappedPosts.isNotEmpty()) dao.insertUpdatePosts(mappedPosts)
                            for (delId in deletedPostIds) {
                                dao.deleteUpdatePost(delId)
                                dao.deleteRepostsForPost(delId)
                            }
                        }
                    }
                }
                true
            }.getOrDefault(false)
        } ?: false
    }

    internal fun resolveActiveUserId(overrideUserId: String = ""): String {
        val fromAuth = auth.currentUserOrNull()?.id?.trim()?.takeIf { it.isNotBlank() && it != "self_user" && it != "logged_out" }
        val fromJwt = currentAuthUserId()?.trim()?.takeIf { it.isNotBlank() && it != "self_user" && it != "logged_out" }
        val fromOverride = overrideUserId.trim().takeIf { it.isNotBlank() && it != "self_user" && it != "logged_out" }
        val fromPrefs = appContextRef?.let { ctx ->
            runCatching { EncryptedPrefs(ctx).get("current_uid")?.trim() }.getOrNull()
        }?.takeIf { it.isNotBlank() && it != "self_user" && it != "logged_out" }
        return fromAuth ?: fromJwt ?: fromOverride ?: fromPrefs ?: ""
    }

    data class ResolvedProfileWaveIdentity(
        val profileWaveUuid: String,
        val waveTextId: String,
        val waveName: String,
        val waveUrl: String
    )

    data class ProfileWaveLookupOutcome(
        val identity: ResolvedProfileWaveIdentity? = null,
        val errorMessage: String? = null
    )

    suspend fun lookupProfileWaveForForward(waveIdOrUuid: String): ProfileWaveLookupOutcome = withContext(Dispatchers.IO) {
        val clean = waveIdOrUuid.trim()
        if (clean.isBlank()) {
            return@withContext ProfileWaveLookupOutcome(errorMessage = "Wave ID is missing")
        }
        if (!isConfigured()) {
            return@withContext ProfileWaveLookupOutcome(errorMessage = "Supabase is not configured")
        }
        runCatching { ensureValidAccessToken(forceRefresh = false) }
        val baseUrl = Supabase.supabaseUrl.trimEnd('/')
        val anonKey = Supabase.supabaseKey
        val activeToken = currentAccessToken ?: anonKey
        val encoded = URLEncoder.encode(clean, "UTF-8")

        fun fetchSingleWaveRow(column: String): Pair<JsonObject?, String?> {
            val url = "$baseUrl/rest/v1/profiles_waves?select=id,wave_id,wave_name,wave_url&$column=eq.$encoded&limit=1"
            val client = OkHttpClient.Builder()
                .connectTimeout(10000, TimeUnit.MILLISECONDS)
                .readTimeout(10000, TimeUnit.MILLISECONDS)
                .build()
            val req = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $activeToken")
                .header("Accept", "application/json")
                .get()
                .build()
            return try {
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string()
                    if (!resp.isSuccessful) {
                        null to formatSupabaseError(resp.code, body)
                    } else {
                        val arr = Json.parseToJsonElement(body.orEmpty().ifBlank { "[]" }).jsonArray
                        (arr.firstOrNull() as? JsonObject) to null
                    }
                }
            } catch (e: Exception) {
                null to (e.message ?: "Network error looking up Wave")
            }
        }

        var (rowObj, errMsg) = fetchSingleWaveRow("wave_id")
        if (rowObj == null && isValidUuid(clean)) {
            val byUuid = fetchSingleWaveRow("id")
            if (byUuid.first != null) {
                rowObj = byUuid.first
                errMsg = null
            } else if (errMsg.isNullOrBlank()) {
                errMsg = byUuid.second
            }
        }
        if (rowObj == null) {
            return@withContext ProfileWaveLookupOutcome(
                errorMessage = errMsg?.takeIf { it.isNotBlank() }
                    ?: "Wave record not found in profiles_waves for $clean"
            )
        }
        val rowUuid = rowObj.optString("id")?.trim().orEmpty()
        if (!isValidUuid(rowUuid)) {
            return@withContext ProfileWaveLookupOutcome(
                errorMessage = "Wave UUID missing or invalid in profiles_waves ($rowUuid)"
            )
        }
        val rowWaveId = rowObj.optString("wave_id")?.trim().orEmpty().ifBlank { clean }
        val rowWaveName = rowObj.optString("wave_name")?.trim().orEmpty().ifBlank { "Wave" }
        val rowWaveUrl = rowObj.optString("wave_url")?.trim().orEmpty()
        waveTextIdToRemoteUuid[rowWaveId] = rowUuid
        remoteUuidToWaveTextId[rowUuid] = rowWaveId
        ProfileWaveLookupOutcome(
            identity = ResolvedProfileWaveIdentity(
                profileWaveUuid = rowUuid,
                waveTextId = rowWaveId,
                waveName = rowWaveName,
                waveUrl = rowWaveUrl
            )
        )
    }

    internal suspend fun resolveWaveUuid(waveId: String): String {
        val clean = waveId.trim()
        if (clean.isBlank()) return ""
        if (isValidUuid(clean)) return clean
        waveTextIdToRemoteUuid[clean]?.takeIf { isValidUuid(it) }?.let { return it }
        val remoteUuid = runCatching {
            from("profiles_waves").select("id,wave_id") {
                filter { eq("wave_id", clean) }
                limit(1)
            }.decodeList<JsonObject>()
                .firstOrNull()
                ?.get("id")
                ?.jsonPrimitive
                ?.contentOrNull
                ?.trim()
        }.getOrNull()
        if (!remoteUuid.isNullOrBlank() && isValidUuid(remoteUuid)) {
            waveTextIdToRemoteUuid[clean] = remoteUuid
            remoteUuidToWaveTextId[remoteUuid] = clean
            return remoteUuid
        }
        return ensureValidUuidString(clean)
    }

    internal suspend fun candidateWaveUuids(waveId: String): List<String> {
        val clean = waveId.trim()
        if (clean.isBlank()) return emptyList()
        val resolved = resolveWaveUuid(clean)
        val deterministic = ensureValidUuidString(clean)
        return listOf(resolved, deterministic).distinct().filter { isValidUuid(it) }
    }

    suspend fun fetchWaveFollowStatus(waveId: String, userId: String): Boolean? = withContext(Dispatchers.IO) {
        val cleanWave = waveId.trim()
        val rawUser = resolveActiveUserId(userId)
        if (cleanWave.isBlank() || rawUser.isBlank() || !isConfigured()) return@withContext null
        val candidateUserIds = listOf(rawUser, ensureValidUuidString(rawUser)).distinct().filter { isValidUuid(it) }
        val candidateWaves = candidateWaveUuids(cleanWave)
        if (candidateUserIds.isEmpty() || candidateWaves.isEmpty()) return@withContext null
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                for (wid in candidateWaves) {
                    for (uid in candidateUserIds) {
                        val rows = from("wave_follows").select("wave_id,user_id") {
                            filter {
                                eq("wave_id", wid)
                                eq("user_id", uid)
                            }
                            limit(1)
                        }.decodeList<JsonObject>()
                        if (rows.isNotEmpty()) return@runCatching true
                    }
                }
                false
            }.getOrNull()
        }
    }

    suspend fun setWaveFollowed(
        waveId: String,
        waveName: String,
        userId: String,
        userHandle: String,
        follow: Boolean,
        newSurfersCount: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanWave = waveId.trim()
        val rawUser = resolveActiveUserId(userId)
        if (cleanWave.isBlank() || rawUser.isBlank() || !isConfigured()) return@withContext false
        val safeUser = if (isValidUuid(rawUser)) rawUser else ensureValidUuidString(rawUser)
        val candidateUserIds = listOf(safeUser, rawUser).distinct().filter { isValidUuid(it) }
        val candidateWaves = candidateWaveUuids(cleanWave)
        val targetWaveUuid = candidateWaves.firstOrNull() ?: ensureValidUuidString(cleanWave)
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                val ok = if (follow) {
                    var alreadyExists = false
                    for (wid in candidateWaves) {
                        for (uid in candidateUserIds) {
                            val existing = runCatching {
                                from("wave_follows").select("wave_id,user_id") {
                                    filter {
                                        eq("wave_id", wid)
                                        eq("user_id", uid)
                                    }
                                    limit(1)
                                }.decodeList<JsonObject>()
                            }.getOrDefault(emptyList())
                            if (existing.isNotEmpty()) {
                                alreadyExists = true
                                break
                            }
                        }
                        if (alreadyExists) break
                    }
                    if (alreadyExists) {
                        true
                    } else {
                        val payload = mapOf(
                            "wave_id" to targetWaveUuid,
                            "wave_name" to waveName,
                            "user_id" to safeUser,
                            "user_handle" to userHandle
                        )
                        from("wave_follows").upsert(
                            payload,
                            onConflict = "wave_id,user_id"
                        ) || from("wave_follows").insert(payload)
                    }
                } else {
                    var deletedAny = false
                    for (wid in candidateWaves) {
                        for (uid in candidateUserIds) {
                            val delOk = from("wave_follows").delete {
                                filter {
                                    eq("wave_id", wid)
                                    eq("user_id", uid)
                                }
                            }
                            if (delOk) deletedAny = true
                        }
                    }
                    deletedAny
                }
                if (ok) {
                    runCatching {
                        from("profiles_waves").update(mapOf("subscribers_count" to newSurfersCount)) {
                            filter {
                                if (isValidUuid(cleanWave)) eq("id", cleanWave) else eq("wave_id", cleanWave)
                            }
                        }
                    }
                }
                ok
            }.getOrDefault(false)
        } ?: false
    }

    private fun parseProfileWaveRowsFromJson(rows: List<JsonObject>): List<SupabaseProfileWaveRow> {
        return rows.mapNotNull { json ->
            val rawId = json["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val waveId = json["wave_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { rawId }
            if (waveId.isBlank()) return@mapNotNull null
            val isDeleted = json["is_deleted"]?.jsonPrimitive?.booleanOrNull ?: false
            if (isDeleted) return@mapNotNull null
            val waveName = json["wave_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                .ifBlank { json["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty() }
            SupabaseProfileWaveRow(
                id = rawId.ifBlank { null },
                wave_id = waveId,
                wave_name = waveName,
                wave_info = json["wave_info"]?.jsonPrimitive?.contentOrNull
                    ?: json["description"]?.jsonPrimitive?.contentOrNull,
                wave_category = json["wave_category"]?.jsonPrimitive?.contentOrNull
                    ?: json["category"]?.jsonPrimitive?.contentOrNull
                    ?: "General",
                wave_url = json["wave_url"]?.jsonPrimitive?.contentOrNull
                    ?: json["avatar_url"]?.jsonPrimitive?.contentOrNull,
                wave_description = json["wave_description"]?.jsonPrimitive?.contentOrNull,
                created_at = json["created_at"]?.jsonPrimitive?.contentOrNull,
                updated_at = json["updated_at"]?.jsonPrimitive?.contentOrNull,
                is_verified = json["is_verified"]?.jsonPrimitive?.booleanOrNull ?: false,
                is_public = json["is_public"]?.jsonPrimitive?.booleanOrNull ?: true,
                share_link_id = json["share_link_id"]?.jsonPrimitive?.contentOrNull,
                share_link = json["share_link"]?.jsonPrimitive?.contentOrNull,
                subscribers_count = json["subscribers_count"]?.jsonPrimitive?.intOrNull ?: 0,
                admin_id = json["admin_id"]?.jsonPrimitive?.contentOrNull,
                admin_full_name = json["admin_full_name"]?.jsonPrimitive?.contentOrNull ?: "Botswana Admin",
                admin_username = json["admin_username"]?.jsonPrimitive?.contentOrNull ?: "admin",
                admin_display_name = json["admin_display_name"]?.jsonPrimitive?.contentOrNull,
                admin_avatar_url = json["admin_avatar_url"]?.jsonPrimitive?.contentOrNull,
                admin_is_verified = json["admin_is_verified"]?.jsonPrimitive?.booleanOrNull ?: false,
                original_wave_id = json["original_wave_id"]?.jsonPrimitive?.contentOrNull,
                last_post_content = json["last_post_content"]?.jsonPrimitive?.contentOrNull,
                last_post_at = json["last_post_at"]?.jsonPrimitive?.contentOrNull,
                last_post_by_id = json["last_post_by_id"]?.jsonPrimitive?.contentOrNull,
                posts_count = json["posts_count"]?.jsonPrimitive?.intOrNull ?: 0,
                is_deleted = isDeleted,
                suspended_until = json["suspended_until"]?.jsonPrimitive?.contentOrNull,
                suspension_message = json["suspension_message"]?.jsonPrimitive?.contentOrNull,
                suspended_at = json["suspended_at"]?.jsonPrimitive?.contentOrNull,
                suspended_by = json["suspended_by"]?.jsonPrimitive?.contentOrNull,
                appeal_message = json["appeal_message"]?.jsonPrimitive?.contentOrNull,
                appeal_at = json["appeal_at"]?.jsonPrimitive?.contentOrNull,
                appeal_status = json["appeal_status"]?.jsonPrimitive?.contentOrNull,
                appeal_reply = json["appeal_reply"]?.jsonPrimitive?.contentOrNull
            )
        }
    }

    suspend fun fetchAllProfileWavesFromSupabase(
        dao: MegaDao? = null,
        overrideUserId: String = ""
    ): List<ChannelEntity> = withContext(Dispatchers.IO) {
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS * 2) {
            runCatching {
                var remoteProfileWaves = runCatching { api?.fetchProfileWaves() }.getOrNull().orEmpty()
                if (remoteProfileWaves.isEmpty()) {
                    val jsonRows = runCatching {
                        from("profiles_waves").select("*") {
                            order("created_at", ascending = false)
                            limit(100)
                        }.decodeList<JsonObject>()
                    }.getOrElse {
                        runCatching {
                            from("profiles_waves").select("*") {
                                limit(100)
                            }.decodeList<JsonObject>()
                        }.getOrDefault(emptyList())
                    }
                    remoteProfileWaves = parseProfileWaveRowsFromJson(jsonRows)
                }
                if (remoteProfileWaves.isNotEmpty()) {
                    for (row in remoteProfileWaves) {
                        val rawRowId = row.id?.trim().orEmpty()
                        val rawWaveKey = row.wave_id.trim()
                        if (rawWaveKey.isNotBlank() && isValidUuid(rawRowId)) {
                            waveTextIdToRemoteUuid[rawWaveKey] = rawRowId
                            remoteUuidToWaveTextId[rawRowId] = rawWaveKey
                        }
                    }

                    val myId = resolveActiveUserId(overrideUserId)
                    val userFollowedWaveIds = mutableSetOf<String>()
                    var remoteFollowsLoaded = false
                    val surfersCountMap = mutableMapOf<String, Int>()

                    if (myId.isNotBlank()) {
                        val candidateUserIds = listOf(myId, ensureValidUuidString(myId)).distinct().filter { isValidUuid(it) }
                        for (uid in candidateUserIds) {
                            runCatching {
                                val userFollows = from("wave_follows").select("wave_id") {
                                    filter { eq("user_id", uid) }
                                }.decodeList<JsonObject>()
                                remoteFollowsLoaded = true
                                userFollowedWaveIds.addAll(
                                    userFollows.mapNotNull { it["wave_id"]?.jsonPrimitive?.contentOrNull?.trim() }
                                        .filter { it.isNotBlank() }
                                )
                            }
                        }
                    }

                    runCatching {
                        val waveIdsForCounts = remoteProfileWaves.mapNotNull { it.wave_id.takeIf(String::isNotBlank) }.distinct().take(50)
                        if (waveIdsForCounts.isNotEmpty()) {
                            val allFollows = from("wave_follows").select("wave_id") {
                                filter { inList("wave_id", waveIdsForCounts) }
                                limit(500)
                            }.decodeList<JsonObject>()
                            for (follow in allFollows) {
                                val wId = follow["wave_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                                if (wId.isNotBlank()) {
                                    surfersCountMap[wId] = (surfersCountMap[wId] ?: 0) + 1
                                }
                            }
                        }
                    }

                    val localSubscribedIds = runCatching { dao?.getSubscribedChannelIds()?.toSet() }.getOrNull().orEmpty()
                    if (remoteFollowsLoaded) {
                        val mappedFollowedIds = remoteProfileWaves.mapNotNull { row ->
                            val wId = row.wave_id.ifBlank { row.id ?: "" }.trim()
                            val rId = row.id?.trim().orEmpty()
                            val detId = if (wId.isNotBlank()) ensureValidUuidString(wId) else ""
                            if (wId.isNotBlank() && (wId in userFollowedWaveIds || (rId.isNotBlank() && rId in userFollowedWaveIds) || (detId.isNotBlank() && detId in userFollowedWaveIds))) {
                                wId
                            } else null
                        }.toMutableSet().apply { addAll(userFollowedWaveIds) }
                        runCatching {
                            appContextRef?.getSharedPreferences("megachat_prefs", android.content.Context.MODE_PRIVATE)
                                ?.edit()
                                ?.putStringSet("followed_wave_ids", mappedFollowedIds)
                                ?.apply()
                        }
                    }

                    val mappedChannels = remoteProfileWaves.map { row ->
                        val waveId = row.wave_id.ifBlank { row.id ?: java.util.UUID.randomUUID().toString() }
                        val rowUuid = row.id?.trim().orEmpty()
                        val detUuid = ensureValidUuidString(waveId)
                        val isFollowed = if (remoteFollowsLoaded) {
                            waveId in userFollowedWaveIds ||
                                (rowUuid.isNotBlank() && rowUuid in userFollowedWaveIds) ||
                                detUuid in userFollowedWaveIds
                        } else {
                            waveId in userFollowedWaveIds ||
                                (rowUuid.isNotBlank() && rowUuid in userFollowedWaveIds) ||
                                detUuid in userFollowedWaveIds ||
                                waveId in localSubscribedIds ||
                                (rowUuid.isNotBlank() && rowUuid in localSubscribedIds)
                        }
                        val surfersCount = listOfNotNull(
                            surfersCountMap[waveId],
                            rowUuid.takeIf { it.isNotBlank() }?.let { surfersCountMap[it] },
                            surfersCountMap[detUuid]
                        ).maxOrNull() ?: (row.subscribers_count ?: 0)
                        ChannelEntity(
                            id = waveId,
                            name = row.wave_name.ifBlank { "Botswana Wave" },
                            category = row.wave_category ?: "General",
                            description = row.wave_info ?: "",
                            longDescription = row.wave_description ?: "",
                            subscribersCount = surfersCount,
                            isVerified = row.is_verified ?: false,
                            isSubscribed = isFollowed,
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
                            updatedAt = row.updated_at ?: "",
                            isDeleted = row.is_deleted == true,
                            suspendedUntil = row.suspended_until,
                            suspensionMessage = row.suspension_message,
                            suspendedAt = row.suspended_at,
                            suspendedBy = row.suspended_by,
                            appealMessage = row.appeal_message,
                            appealAt = row.appeal_at,
                            appealStatus = row.appeal_status,
                            appealReply = row.appeal_reply
                        )
                    }
                    appContextRef?.let { ctx ->
                        mappedChannels.forEach { ch ->
                            if (ch.imageResName.startsWith("http://") || ch.imageResName.startsWith("https://")) {
                                com.example.cache.SmartMediaCacheManager.registerMediaVersion(
                                    context = ctx,
                                    entityKey = "wave_${ch.id}",
                                    rawUrl = ch.imageResName,
                                    updatedAt = ch.updatedAt
                                )
                            }
                        }
                    }
                    if (dao != null) {
                        dao.insertChannels(mappedChannels)
                        Log.d("MEGA_WAVES", "✅ Synced ${mappedChannels.size} waves from profiles_waves & wave_follows (remoteFollows=$remoteFollowsLoaded, followed=${userFollowedWaveIds.size})")
                    }
                    mappedChannels.filter { !it.isDeleted }
                } else {
                    emptyList()
                }
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    suspend fun fetchProfileWaveById(
        waveId: String,
        dao: MegaDao? = null,
        overrideUserId: String = ""
    ): ChannelEntity? = withContext(Dispatchers.IO) {
        val cleanId = waveId.trim()
        if (cleanId.isBlank()) return@withContext null
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                val waveCols = "*"
                var rows = from("profiles_waves").select(waveCols) {
                    filter { eq("wave_id", cleanId) }
                    limit(1)
                }.decodeList<SupabaseProfileWaveRow>()
                if (rows.isEmpty() && isValidUuid(cleanId)) {
                    rows = from("profiles_waves").select(waveCols) {
                        filter { eq("id", cleanId) }
                        limit(1)
                    }.decodeList<SupabaseProfileWaveRow>()
                }
                val row = rows.firstOrNull() ?: return@runCatching null
                val myId = resolveActiveUserId(overrideUserId)
                val mappedId = row.wave_id.ifBlank { row.id ?: cleanId }
                val rawRowId = row.id?.trim().orEmpty()
                if (mappedId.isNotBlank() && isValidUuid(rawRowId)) {
                    waveTextIdToRemoteUuid[mappedId] = rawRowId
                    remoteUuidToWaveTextId[rawRowId] = mappedId
                }
                val isFollowed = if (myId.isNotBlank()) {
                    fetchWaveFollowStatus(mappedId, myId) ?: false
                } else false
                val channel = ChannelEntity(
                    id = mappedId,
                    name = row.wave_name.ifBlank { "Wave" },
                    category = row.wave_category ?: "General",
                    description = row.wave_info ?: "",
                    longDescription = row.wave_description ?: "",
                    subscribersCount = row.subscribers_count ?: 0,
                    isVerified = row.is_verified ?: false,
                    isSubscribed = isFollowed,
                    latestPostText = row.last_post_content ?: "",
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
                    updatedAt = row.updated_at ?: "",
                    isDeleted = row.is_deleted == true,
                    suspendedUntil = row.suspended_until,
                    suspensionMessage = row.suspension_message,
                    suspendedAt = row.suspended_at,
                    suspendedBy = row.suspended_by,
                    appealMessage = row.appeal_message,
                    appealAt = row.appeal_at,
                    appealStatus = row.appeal_status,
                    appealReply = row.appeal_reply
                )
                if (dao != null && !channel.isDeleted) {
                    dao.insertChannels(listOf(channel))
                }
                channel.takeIf { !it.isDeleted }
            }.getOrNull()
        }
    }

    internal fun formatSupabaseError(code: Int, rawBody: String?): String {
        val trimmed = rawBody?.trim().orEmpty()
        if (trimmed.isBlank()) return "Supabase error ($code)"
        val parsed = runCatching {
            val obj = Json.parseToJsonElement(trimmed).jsonObject
            val msg = obj["message"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val details = obj["details"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val hint = obj["hint"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val errCode = obj["code"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            listOfNotNull(
                msg.takeIf { it.isNotBlank() },
                details.takeIf { it.isNotBlank() && it != "null" },
                hint.takeIf { it.isNotBlank() && it != "null" },
                errCode.takeIf { it.isNotBlank() }?.let { "[$it]" }
            ).joinToString(" • ")
        }.getOrNull().orEmpty()
        val detailText = parsed.ifBlank { trimmed }
        return if (code > 0) "HTTP $code: $detailText" else detailText
    }

    suspend fun awaitAuthenticatedSession(context: android.content.Context? = null): Result<String> = withContext(Dispatchers.IO) {
        if (context != null) {
            initSessionContext(context)
        }
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        }
        var token = ensureValidAccessToken(forceRefresh = false)
        var uid = currentAuthUserId()?.takeIf { isValidUuid(it) }
            ?: auth.currentUserOrNull()?.id?.takeIf { isValidUuid(it) }
        if (token.isNullOrBlank() || uid.isNullOrBlank()) {
            token = ensureValidAccessToken(forceRefresh = true)
            uid = currentAuthUserId()?.takeIf { isValidUuid(it) }
                ?: auth.currentUserOrNull()?.id?.takeIf { isValidUuid(it) }
        }
        if (token.isNullOrBlank() || uid.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("No authenticated session. Please sign in and try again."))
        }
        Result.success(uid)
    }

    suspend fun fetchProfileIdentityForWave(userId: String): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        if (!isValidUuid(cleanUid)) {
            return@withContext Result.failure(IllegalStateException("Invalid authenticated user id"))
        }
        ensureValidAccessToken(forceRefresh = false)
        val baseUrl = Supabase.supabaseUrl.trimEnd('/')
        val anonKey = Supabase.supabaseKey
        var activeToken = currentAccessToken ?: anonKey
        val encodedUid = URLEncoder.encode(cleanUid, "UTF-8")
        val url = "$baseUrl/rest/v1/profiles?id=eq.$encodedUid&select=id,full_name,username&limit=1"
        runCatching {
            val client = OkHttpClient.Builder()
                .connectTimeout(15000, TimeUnit.MILLISECONDS)
                .readTimeout(15000, TimeUnit.MILLISECONDS)
                .build()
            fun executeGet(tok: String): Triple<Boolean, Int, String> {
                val req = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $tok")
                    .get()
                    .build()
                return client.newCall(req).execute().use { resp ->
                    Triple(resp.isSuccessful, resp.code, resp.body?.string().orEmpty())
                }
            }
            var (ok, code, body) = executeGet(activeToken)
            if (!ok && (code == 401 || code == 403 || body.contains("jwt", ignoreCase = true))) {
                val refreshed = ensureValidAccessToken(forceRefresh = true)
                if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                    activeToken = refreshed
                    val retry = executeGet(activeToken)
                    ok = retry.first
                    code = retry.second
                    body = retry.third
                }
            }
            if (!ok) {
                return@withContext Result.failure(IllegalStateException("Failed to fetch profile: ${formatSupabaseError(code, body)}"))
            }
            val arr = runCatching { Json.parseToJsonElement(body).jsonArray }.getOrNull()
            val row = arr?.firstOrNull()?.jsonObject
            val fullName = row?.get("full_name")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val username = row?.get("username")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            Result.success(fullName to username)
        }.getOrElse { e ->
            Result.failure(IllegalStateException("Failed to fetch profile: ${e.message ?: "Unknown error"}"))
        }
    }

    suspend fun insertProfileWaveRowExact(
        waveId: String,
        waveName: String,
        waveInfo: String,
        waveCategory: String,
        waveUrl: String?,
        isPublic: Boolean,
        adminId: String,
        adminFullName: String,
        adminUsername: String
    ): Result<ChannelEntity> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        }
        val cleanWaveUrl = waveUrl?.trim()?.takeIf { it.isNotBlank() }
        if (cleanWaveUrl != null && !cleanWaveUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalStateException("Invalid wave_url: must be an https:// URL"))
        }
        if (!isValidUuid(adminId.trim())) {
            return@withContext Result.failure(IllegalStateException("Invalid admin_id UUID for Wave creation"))
        }
        missingRemoteTables.remove("profiles_waves")
        ensureValidAccessToken(forceRefresh = false)
        val baseUrl = Supabase.supabaseUrl.trimEnd('/')
        val anonKey = Supabase.supabaseKey
        var activeToken = currentAccessToken
        if (activeToken.isNullOrBlank()) {
            activeToken = ensureValidAccessToken(forceRefresh = true)
        }
        if (activeToken.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("No authenticated session token available"))
        }

        // Exact profiles_waves schema columns only; DB defaults fill id, share_link_id, created_at, updated_at
        val payloadJson = buildJsonObject {
            put("wave_id", waveId.trim())
            put("wave_name", waveName.trim())
            put("wave_info", waveInfo.trim())
            put("wave_category", waveCategory.trim().ifBlank { "Community" })
            if (cleanWaveUrl == null) {
                put("wave_url", JsonNull)
            } else {
                put("wave_url", cleanWaveUrl)
            }
            put("is_public", isPublic)
            put("admin_id", adminId.trim())
            put("admin_full_name", adminFullName.trim())
            put("admin_username", adminUsername.trim())
            put("subscribers_count", 0)
            put("posts_count", 0)
            put("is_verified", false)
            put("is_deleted", false)
        }.toString()

        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS * 2) {
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(15000, TimeUnit.MILLISECONDS)
                    .writeTimeout(15000, TimeUnit.MILLISECONDS)
                    .readTimeout(15000, TimeUnit.MILLISECONDS)
                    .build()
                val url = "$baseUrl/rest/v1/profiles_waves"
                fun executePost(tok: String): Triple<Boolean, Int, String> {
                    val req = Request.Builder()
                        .url(url)
                        .header("apikey", anonKey)
                        .header("Authorization", "Bearer $tok")
                        .header("Content-Type", "application/json")
                        .header("Prefer", "return=representation")
                        .post(payloadJson.toRequestBody("application/json".toMediaType()))
                        .build()
                    return client.newCall(req).execute().use { resp ->
                        Triple(resp.isSuccessful, resp.code, resp.body?.string().orEmpty())
                    }
                }
                var (ok, code, body) = executePost(activeToken!!)
                if (!ok && (code == 401 || code == 403 || body.contains("jwt", ignoreCase = true))) {
                    val refreshed = ensureValidAccessToken(forceRefresh = true)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        activeToken = refreshed
                        val retry = executePost(refreshed)
                        ok = retry.first
                        code = retry.second
                        body = retry.third
                    }
                }
                if (!ok) {
                    val exactError = formatSupabaseError(code, body)
                    Log.e("MEGA_WAVES", "profiles_waves INSERT failed: $exactError")
                    return@runCatching Result.failure<ChannelEntity>(IllegalStateException(exactError))
                }

                val parsedJsonList = runCatching {
                    val el = Json.parseToJsonElement(body)
                    when (el) {
                        is JsonArray -> el.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
                        is JsonObject -> listOf(el)
                        else -> emptyList()
                    }
                }.getOrDefault(emptyList())
                val insertedRow = parseProfileWaveRowsFromJson(parsedJsonList).firstOrNull()
                val rawRowUuid = insertedRow?.id?.trim().orEmpty()
                val finalWaveId = insertedRow?.wave_id?.ifBlank { waveId.trim() } ?: waveId.trim()
                if (isValidUuid(rawRowUuid)) {
                    waveTextIdToRemoteUuid[finalWaveId] = rawRowUuid
                }
                val channel = ChannelEntity(
                    id = finalWaveId,
                    name = insertedRow?.wave_name?.ifBlank { waveName.trim() } ?: waveName.trim(),
                    category = insertedRow?.wave_category ?: waveCategory.trim().ifBlank { "Community" },
                    description = insertedRow?.wave_info ?: waveInfo.trim(),
                    subscribersCount = insertedRow?.subscribers_count ?: 0,
                    isVerified = insertedRow?.is_verified ?: false,
                    isSubscribed = true,
                    latestPostText = "by $adminFullName @${adminUsername.removePrefix("@")}",
                    latestPostTime = "Just now",
                    badgeEmoji = "🌊",
                    imageResName = insertedRow?.wave_url ?: cleanWaveUrl.orEmpty(),
                    adminId = insertedRow?.admin_id ?: adminId.trim(),
                    adminFullName = insertedRow?.admin_full_name ?: adminFullName.trim(),
                    adminUsername = insertedRow?.admin_username ?: adminUsername.trim(),
                    isPublic = insertedRow?.is_public ?: isPublic,
                    shareLinkId = insertedRow?.share_link_id.orEmpty(),
                    postsCount = insertedRow?.posts_count ?: 0,
                    createdAt = insertedRow?.created_at.orEmpty(),
                    updatedAt = insertedRow?.updated_at.orEmpty(),
                    isDeleted = insertedRow?.is_deleted == true
                )
                Log.d("MEGA_WAVES", "✅ Inserted row into profiles_waves: wave_id=$finalWaveId, wave_url=${channel.imageResName.ifBlank { "null" }}")
                Result.success(channel)
            }.getOrElse { e ->
                Result.failure(IllegalStateException(e.message ?: "Failed to insert into profiles_waves"))
            }
        } ?: Result.failure(IllegalStateException("Request timed out inserting into profiles_waves"))
    }

    suspend fun updateProfileWaveRowResult(
        waveId: String,
        waveName: String,
        waveInfo: String,
        waveUrl: String?
    ): Result<ChannelEntity?> = withContext(Dispatchers.IO) {
        val cleanId = waveId.trim()
        if (cleanId.isBlank() || !isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Missing Wave ID or Supabase configuration"))
        }
        val cleanWaveUrl = waveUrl?.trim()?.takeIf { it.isNotBlank() }
        if (cleanWaveUrl != null && !cleanWaveUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalStateException("Invalid wave_url: must be an https:// URL"))
        }
        ensureValidAccessToken(forceRefresh = false)
        val baseUrl = Supabase.supabaseUrl.trimEnd('/')
        val anonKey = Supabase.supabaseKey
        var activeToken = currentAccessToken ?: anonKey
        val nowIso = runCatching { java.time.Instant.now().toString() }.getOrElse { "" }
        val payloadObj = buildJsonObject {
            put("wave_name", waveName.trim())
            put("wave_info", waveInfo.trim())
            if (cleanWaveUrl == null) {
                put("wave_url", JsonNull)
            } else {
                put("wave_url", cleanWaveUrl)
            }
            if (nowIso.isNotBlank()) put("updated_at", nowIso)
        }.toString()

        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS * 2) {
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(15000, TimeUnit.MILLISECONDS)
                    .writeTimeout(15000, TimeUnit.MILLISECONDS)
                    .readTimeout(15000, TimeUnit.MILLISECONDS)
                    .build()

                suspend fun patchByColumn(col: String): Triple<Boolean, Int, List<JsonObject>> {
                    val encodedVal = URLEncoder.encode(cleanId, "UTF-8")
                    val url = "$baseUrl/rest/v1/profiles_waves?$col=eq.$encodedVal"
                    fun executePatch(tok: String): Triple<Boolean, Int, String> {
                        val req = Request.Builder()
                            .url(url)
                            .header("apikey", anonKey)
                            .header("Authorization", "Bearer $tok")
                            .header("Content-Type", "application/json")
                            .header("Prefer", "return=representation")
                            .patch(payloadObj.toRequestBody("application/json".toMediaType()))
                            .build()
                        return client.newCall(req).execute().use { resp ->
                            Triple(resp.isSuccessful, resp.code, resp.body?.string().orEmpty())
                        }
                    }
                    var (ok, code, body) = executePatch(activeToken)
                    if (!ok && (code == 401 || code == 403 || body.contains("jwt", ignoreCase = true))) {
                        val refreshed = ensureValidAccessToken(forceRefresh = true)
                        if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                            activeToken = refreshed
                            val retry = executePatch(activeToken)
                            ok = retry.first
                            code = retry.second
                            body = retry.third
                        }
                    }
                    if (!ok) {
                        val err = formatSupabaseError(code, body)
                        Log.e("MEGA_WAVES", "profiles_waves PATCH ($col=$cleanId) failed: $err")
                        throw IllegalStateException(err)
                    }
                    val arr = runCatching {
                        Json.parseToJsonElement(body).jsonArray.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
                    }.getOrDefault(emptyList())
                    return Triple(true, code, arr)
                }

                val (_, _, byWaveIdRows) = patchByColumn("wave_id")
                val matchedRows = if (byWaveIdRows.isNotEmpty()) {
                    byWaveIdRows
                } else if (isValidUuid(cleanId)) {
                    patchByColumn("id").third
                } else {
                    emptyList()
                }
                if (matchedRows.isEmpty()) {
                    return@runCatching Result.failure<ChannelEntity?>(
                        IllegalStateException("Wave '$cleanId' not found in profiles_waves")
                    )
                }
                val parsed = parseProfileWaveRowsFromJson(matchedRows).firstOrNull()
                val mapped = parsed?.let { row ->
                    ChannelEntity(
                        id = row.wave_id.ifBlank { cleanId },
                        name = row.wave_name.ifBlank { waveName.trim() },
                        category = row.wave_category ?: "General",
                        description = row.wave_info ?: waveInfo.trim(),
                        subscribersCount = row.subscribers_count ?: 0,
                        isVerified = row.is_verified ?: false,
                        isSubscribed = true,
                        imageResName = row.wave_url.orEmpty(),
                        adminId = row.admin_id ?: "",
                        adminFullName = row.admin_full_name ?: "",
                        adminUsername = row.admin_username ?: "",
                        isPublic = row.is_public ?: true,
                        shareLinkId = row.share_link_id ?: "",
                        postsCount = row.posts_count ?: 0,
                        createdAt = row.created_at ?: "",
                        updatedAt = row.updated_at ?: nowIso,
                        isDeleted = row.is_deleted == true
                    )
                }
                Result.success(mapped)
            }.getOrElse { e ->
                Result.failure(IllegalStateException(e.message ?: "Failed to update profiles_waves"))
            }
        } ?: Result.failure(IllegalStateException("Request timed out updating profiles_waves"))
    }

    suspend fun updateProfileWaveRow(
        waveId: String,
        waveName: String,
        waveInfo: String,
        waveUrl: String
    ): Boolean = updateProfileWaveRowResult(
        waveId = waveId,
        waveName = waveName,
        waveInfo = waveInfo,
        waveUrl = waveUrl.trim().takeIf { it.isNotBlank() }
    ).isSuccess

    suspend fun fetchWaveNotificationMuted(waveId: String, userId: String): Boolean = withContext(Dispatchers.IO) {
        val cleanWave = waveId.trim()
        val rawUser = resolveActiveUserId(userId)
        if (cleanWave.isBlank() || rawUser.isBlank() || !isConfigured()) return@withContext true
        missingRemoteTables.remove("wave_notification_settings")
        val candidateUserIds = listOf(rawUser, ensureValidUuidString(rawUser)).distinct().filter { isValidUuid(it) }
        val candidateWaves = candidateWaveUuids(cleanWave)
        if (candidateUserIds.isEmpty() || candidateWaves.isEmpty()) return@withContext true
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                for (wid in candidateWaves) {
                    for (uid in candidateUserIds) {
                        val rows = from("wave_notification_settings").select("is_muted") {
                            filter {
                                eq("wave_id", wid)
                                eq("user_id", uid)
                            }
                            limit(1)
                        }.decodeList<JsonObject>()
                        if (rows.isNotEmpty()) {
                            return@runCatching rows.first().optBool("is_muted", true)
                        }
                    }
                }
                true
            }.getOrDefault(true)
        } ?: true
    }

    suspend fun setWaveNotificationMuted(waveId: String, userId: String, isMuted: Boolean): Boolean = withContext(Dispatchers.IO) {
        val cleanWave = waveId.trim()
        val rawUser = resolveActiveUserId(userId)
        if (cleanWave.isBlank() || rawUser.isBlank() || !isConfigured()) return@withContext false
        val safeUser = if (isValidUuid(rawUser)) rawUser else ensureValidUuidString(rawUser)
        val candidateUserIds = listOf(safeUser, rawUser).distinct().filter { isValidUuid(it) }
        val candidateWaves = candidateWaveUuids(cleanWave)
        val targetWaveUuid = candidateWaves.firstOrNull() ?: ensureValidUuidString(cleanWave)
        missingRemoteTables.remove("wave_notification_settings")
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                // 1. Check if a row already exists under candidate UUIDs so we cleanly UPDATE in place
                for (wid in candidateWaves) {
                    for (uid in candidateUserIds) {
                        val existing = runCatching {
                            from("wave_notification_settings").select("wave_id,user_id") {
                                filter {
                                    eq("wave_id", wid)
                                    eq("user_id", uid)
                                }
                                limit(1)
                            }.decodeList<JsonObject>()
                        }.getOrDefault(emptyList())
                        if (existing.isNotEmpty()) {
                            val updated = from("wave_notification_settings").update(mapOf("is_muted" to isMuted)) {
                                filter {
                                    eq("wave_id", wid)
                                    eq("user_id", uid)
                                }
                            }
                            if (updated) return@runCatching true
                        }
                    }
                }

                // 2. Otherwise UPSERT on (wave_id, user_id), with direct INSERT fallback
                val payload = mapOf(
                    "wave_id" to targetWaveUuid,
                    "user_id" to safeUser,
                    "is_muted" to isMuted
                )
                from("wave_notification_settings").upsert(
                    row = payload,
                    onConflict = "wave_id,user_id"
                ) || from("wave_notification_settings").insert(payload)
            }.getOrDefault(false)
        } ?: false
    }

    suspend fun fetchWaveFollowsAndMuteMap(userId: String): Pair<Set<String>, Map<String, Boolean>> = withContext(Dispatchers.IO) {
        val rawUser = resolveActiveUserId(userId)
        if (rawUser.isBlank() || !isConfigured()) return@withContext (emptySet<String>() to emptyMap())
        val candidateUserIds = listOf(rawUser, ensureValidUuidString(rawUser)).distinct().filter { it.isNotBlank() }
        val followedIds = mutableSetOf<String>()
        val mutedByWaveId = mutableMapOf<String, Boolean>()
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            for (uid in candidateUserIds) {
                runCatching {
                    val followRows = from("wave_follows").select("wave_id") {
                        filter { eq("user_id", uid) }
                    }.decodeList<JsonObject>()
                    followRows.forEach { row ->
                        val wid = row["wave_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                        if (wid.isNotBlank()) followedIds.add(wid)
                    }
                }
                runCatching {
                    missingRemoteTables.remove("wave_notification_settings")
                    val settingRows = from("wave_notification_settings").select("wave_id,is_muted") {
                        filter { eq("user_id", uid) }
                    }.decodeList<JsonObject>()
                    settingRows.forEach { row ->
                        val wid = row["wave_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                        val muted = row.optBool("is_muted", false)
                        if (wid.isNotBlank()) mutedByWaveId[wid] = muted
                    }
                }
            }
        }
        followedIds to mutedByWaveId
    }

    private val waveForwardMutex = kotlinx.coroutines.sync.Mutex()

    suspend fun incrementWavePostForwardCount(postId: String): Int? = withContext(Dispatchers.IO) {
        val cleanId = postId.trim()
        if (cleanId.isBlank() || !isConfigured()) return@withContext null
        waveForwardMutex.lock()
        try {
            runCatching {
                val existing = from("waves").select("forwarded_count,forward_count") {
                    filter { eq("id", cleanId) }
                    limit(1)
                }.decodeList<JsonObject>().firstOrNull()
                val cur = existing?.optInt("forwarded_count", -1)?.takeIf { it >= 0 }
                    ?: existing?.optInt("forward_count", 0)
                    ?: 0
                val next = cur + 1
                from("waves").update(
                    mapOf(
                        "is_forwarded" to true,
                        "forwarded_count" to next,
                        "forward_count" to next
                    )
                ) {
                    filter { eq("id", cleanId) }
                }
                next
            }.getOrNull()
        } finally {
            waveForwardMutex.unlock()
        }
    }

    /**
     * Background warm-up sync for all tables without showing any blocking loader.
     */
    suspend fun warmUpAllTablesInBackground(dao: MegaDao) = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                coroutineScope {
                    val storiesJob = async { runCatching { fetchActiveStoriesFromSupabase(dao) }.getOrNull() }
                    val channelsJob = async { fetchAllProfileWavesFromSupabase(dao) }
                    val peepsJob = async { fetchAccountsFromSupabase(dao) }
                    val postsJob = async { runCatching { service.fetchUpdatePosts() }.getOrNull() }

                    storiesJob.await()?.takeIf { it.isNotEmpty() }?.let { dao.insertStories(it) }
                    channelsJob.await()
                    peepsJob.await()
                    postsJob.await()?.takeIf { it.isNotEmpty() }?.let { rows ->
                        val mapped = rows.filter { json ->
                            val isDeleted = json["is_deleted"]?.jsonPrimitive?.booleanOrNull ?: false
                            !isDeleted
                        }.map { json ->
                            mapJsonToUpdatePostEntity(json)
                        }
                        val deletedPostIds = rows.filter { json ->
                            json["is_deleted"]?.jsonPrimitive?.booleanOrNull == true
                        }.mapNotNull { it["id"]?.jsonPrimitive?.contentOrNull }
                        dao.insertUpdatePosts(mapped)
                        for (delId in deletedPostIds) {
                            dao.deleteUpdatePost(delId)
                        }
                    }
                }
            }
        }
    }

    fun mapJsonToUpdatePostEntity(json: JsonObject): UpdatePostEntity {
        val profile = json["profiles"]?.runCatching { jsonObject }?.getOrNull()
        val rawCreatedAt = json["created_at"]?.jsonPrimitive?.contentOrNull
        val authorId = json["user_id"]?.jsonPrimitive?.contentOrNull
            ?: json["author_id"]?.jsonPrimitive?.contentOrNull
            ?: json["admin_id"]?.jsonPrimitive?.contentOrNull
            ?: profile?.get("id")?.jsonPrimitive?.contentOrNull
            ?: ""

        val mediaUrlsList = runCatching {
            json["media_urls"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }?.filter { it.isNotBlank() }
        }.getOrNull().orEmpty()
        val videoUrl = json["video_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val mediaUrl = json["media_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val imageUrl = json["image_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val mediaTypeRaw = json["media_type"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()

        val resolvedMediaList: List<String> = if (mediaUrlsList.isNotEmpty()) {
            mediaUrlsList
        } else {
            val vList = videoUrl.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val mList = mediaUrl.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val iList = imageUrl.split(",").map { it.trim() }.filter { it.isNotBlank() }
            (vList + mList + iList).distinct()
        }
        val combinedMedia = resolvedMediaList.joinToString(",")
        val primaryMediaUrl = combinedMedia.ifBlank { null }
        val rawThumbnailUrl = json["thumbnail_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val resolvedThumbnailUrl = when {
            rawThumbnailUrl.isNotBlank() -> rawThumbnailUrl
            mediaTypeRaw.equals("video", ignoreCase = true) ->
                resolvedMediaList.firstOrNull()?.takeIf { it.isNotBlank() }?.replace(Regex("""\.[a-zA-Z0-9]+$"""), ".jpg").orEmpty()
            else -> resolvedMediaList.firstOrNull().orEmpty()
        }

        val authorName = profile?.get("full_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: profile?.get("display_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: profile?.get("name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: profile?.get("username")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: "User"
        val rawHandle = profile?.get("username")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "user"
        val authorHandle = if (rawHandle.startsWith("@")) rawHandle else "@$rawHandle"

        val contentText = json["content"]?.jsonPrimitive?.contentOrNull ?: ""
        val remoteHashtags = runCatching {
            json["hashtags"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }?.filter { it.isNotBlank() }
        }.getOrNull().orEmpty()
        val finalHashtags = if (remoteHashtags.isNotEmpty()) remoteHashtags else com.example.ui.components.extractHashtagsFromText(contentText)

        return UpdatePostEntity(
            id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
            authorName = authorName,
            authorHandle = authorHandle,
            authorAvatarResName = profile?.get("avatar_url")?.jsonPrimitive?.contentOrNull ?: "MC",
            location = "MegaChat Go",
            timeAgo = formatSupabasePostTime(rawCreatedAt),
            contentText = contentText,
            imageResName = combinedMedia,
            likesCount = json["likes_count"]?.jsonPrimitive?.intOrNull ?: 0,
            commentsCount = json["comments_count"]?.jsonPrimitive?.intOrNull ?: 0,
            isLiked = false,
            isVerified = profile?.get("is_verified")?.jsonPrimitive?.booleanOrNull ?: false,
            adminId = authorId,
            createdAt = rawCreatedAt.orEmpty(),
            shareLinkId = json["share_link_id"]?.jsonPrimitive?.contentOrNull,
            mediaUrl = primaryMediaUrl,
            mediaType = mediaTypeRaw.ifBlank { "NONE" },
            duration = json["duration"]?.jsonPrimitive?.intOrNull ?: 0,
            thumbnailUrl = resolvedThumbnailUrl.ifBlank { null },
            repostCount = json["repost_count"]?.jsonPrimitive?.intOrNull ?: 0,
            hashtags = finalHashtags
        )
    }

    suspend fun fetchPostsByHashtag(hashtag: String): List<UpdatePostEntity> = withContext(Dispatchers.IO) {
        val cleanTag = hashtag.trim()
        if (cleanTag.isBlank() || !isConfigured()) return@withContext emptyList()
        runCatching {
            val rows = from("posts")
                .select("${SupabasePostgrestApi.POST_COLUMNS},profiles:author_id(full_name,username,avatar_url,is_verified)") {
                    order("created_at", ascending = false)
                    limit(50)
                }.decodeList<JsonObject>()
            rows.mapNotNull { json ->
                val isDel = json["is_deleted"]?.jsonPrimitive?.booleanOrNull ?: false
                if (isDel) return@mapNotNull null
                val post = mapJsonToUpdatePostEntity(json)
                val tags = if (post.hashtags.isNotEmpty()) post.hashtags else com.example.ui.components.extractHashtagsFromText(post.contentText)
                val matches = tags.any { it.equals(cleanTag, ignoreCase = true) } ||
                    post.contentText.contains(cleanTag, ignoreCase = true)
                if (matches) post else null
            }
        }.getOrElse {
            Log.e("SupabaseService", "Failed to fetch posts by hashtag: ${it.message}")
            emptyList()
        }
    }

    data class PostPreviewFetchResult(
        val isAvailable: Boolean,
        val post: UpdatePostEntity? = null,
        val authorIsOwner: Boolean = false,
        val authorVerifiedUntil: String? = null
    )

    suspend fun fetchPostById(postId: String): UpdatePostEntity? = withContext(Dispatchers.IO) {
        val cleanId = UpdatePostEntity.normalizeOriginalPostId(postId.trim())
        if (cleanId.isBlank() || !isConfigured()) return@withContext null
        runCatching { ensureValidAccessToken(forceRefresh = false) }
        val selectVariants = listOf(
            "*,profiles:author_id(full_name,display_name,username,avatar_url,is_verified,verified,is_owner,verified_until,is_private,is_private_account)",
            "*,profiles:user_id(full_name,display_name,username,avatar_url,is_verified,verified,is_owner,verified_until,is_private,is_private_account)",
            "*"
        )
        val isUuidTarget = isValidUuid(cleanId)
        var rawJson: JsonObject? = null
        for (sel in selectVariants) {
            val found = if (isUuidTarget) {
                runCatching {
                    from("posts").select(sel) {
                        filter { eq("id", cleanId) }
                        limit(1)
                    }.decodeSingleOrNull<JsonObject>()
                }.getOrNull() ?: runCatching {
                    from("posts").select(sel) {
                        filter { eq("share_link_id", cleanId) }
                        limit(1)
                    }.decodeSingleOrNull<JsonObject>()
                }.getOrNull()
            } else {
                runCatching {
                    from("posts").select(sel) {
                        filter { eq("share_link_id", cleanId) }
                        limit(1)
                    }.decodeSingleOrNull<JsonObject>()
                }.getOrNull()
            }
            if (found != null) {
                rawJson = found
                break
            }
        }
        val row = rawJson ?: return@withContext null
        val isDeleted = row["is_deleted"]?.jsonPrimitive?.booleanOrNull == true
        if (isDeleted) return@withContext null

        val existingProfile = row["profiles"]?.runCatching { jsonObject }?.getOrNull()
        val ownerId = row["author_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: row["user_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: ""
        val enrichedJson = if (existingProfile == null && ownerId.isNotBlank()) {
            val prof = runCatching { fetchProfileById(ownerId) }.getOrNull()
            if (prof != null) {
                val profObj = buildJsonObject {
                    put("id", prof.id)
                    prof.full_name?.let { put("full_name", it) }
                    prof.display_name?.let { put("display_name", it) }
                    prof.username?.let { put("username", it) }
                    prof.avatar_url?.let { put("avatar_url", it) }
                    put("is_verified", prof.is_verified == true || prof.verified == true || prof.is_owner == true)
                    put("is_owner", prof.is_owner == true)
                    prof.verified_until?.let { put("verified_until", it) }
                }
                JsonObject(row + ("profiles" to profObj))
            } else row
        } else row

        val entity = mapJsonToUpdatePostEntity(enrichedJson)
        val rawVideoUrl = row["video_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val rawImageUrl = row["image_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val rawMediaUrls = runCatching {
            row["media_urls"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }?.filter { it.isNotBlank() }
        }.getOrNull().orEmpty()
        val profJson = enrichedJson["profiles"]?.runCatching { jsonObject }?.getOrNull()
        val authorIsOwner = profJson?.get("is_owner")?.jsonPrimitive?.booleanOrNull == true
        val authorVerifiedUntil = profJson?.get("verified_until")?.jsonPrimitive?.contentOrNull
        val effectiveVerified = com.example.ui.theme.MegaPremiumHelper.isPremium(authorVerifiedUntil, authorIsOwner) ||
            entity.isVerified
        entity.copy(
            photoUrl = rawImageUrl.ifBlank { null },
            videoUrl = rawVideoUrl.ifBlank { null },
            mediaUrlsCsv = rawMediaUrls.joinToString(",").ifBlank { entity.imageResName.ifBlank { null } },
            isVerified = effectiveVerified
        )
    }

    suspend fun fetchPostPreviewByCodeOrId(
        codeOrId: String,
        viewerId: String,
        followedIds: Set<String>
    ): PostPreviewFetchResult? = withContext(Dispatchers.IO) {
        val cleanId = UpdatePostEntity.normalizeOriginalPostId(codeOrId.trim())
        if (cleanId.isBlank() || !isConfigured()) return@withContext null
        runCatching { ensureValidAccessToken(forceRefresh = false) }
        val selectVariants = listOf(
            "*,profiles:author_id(id,full_name,display_name,username,avatar_url,is_verified,verified,is_owner,verified_until,is_private,is_private_account,is_deleted)",
            "*,profiles:user_id(id,full_name,display_name,username,avatar_url,is_verified,verified,is_owner,verified_until,is_private,is_private_account,is_deleted)",
            "*"
        )
        val isUuidTarget = isValidUuid(cleanId)
        var rawJson: JsonObject? = null
        for (sel in selectVariants) {
            val found = if (isUuidTarget) {
                runCatching {
                    from("posts").select(sel) {
                        filter { eq("id", cleanId) }
                        limit(1)
                    }.decodeSingleOrNull<JsonObject>()
                }.getOrNull() ?: runCatching {
                    from("posts").select(sel) {
                        filter { eq("share_link_id", cleanId) }
                        limit(1)
                    }.decodeSingleOrNull<JsonObject>()
                }.getOrNull()
            } else {
                runCatching {
                    from("posts").select(sel) {
                        filter { eq("share_link_id", cleanId) }
                        limit(1)
                    }.decodeSingleOrNull<JsonObject>()
                }.getOrNull()
            }
            if (found != null) {
                rawJson = found
                break
            }
        }
        val row = rawJson ?: return@withContext PostPreviewFetchResult(isAvailable = false)
        if (row["is_deleted"]?.jsonPrimitive?.booleanOrNull == true) {
            return@withContext PostPreviewFetchResult(isAvailable = false)
        }
        val ownerId = row["author_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: row["user_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: ""
        val cleanViewer = viewerId.removePrefix("peep_").trim()
        val isSelf = ownerId.isNotBlank() && cleanViewer.isNotBlank() && ownerId.equals(cleanViewer, ignoreCase = true)

        val isPostPrivate = row["is_private"]?.jsonPrimitive?.booleanOrNull == true
        if (isPostPrivate && !isSelf) {
            return@withContext PostPreviewFetchResult(isAvailable = false)
        }

        val existingProfile = row["profiles"]?.runCatching { jsonObject }?.getOrNull()
        val fetchedProfile = if (existingProfile == null && ownerId.isNotBlank()) {
            runCatching { fetchProfileById(ownerId) }.getOrNull()
        } else null

        val profileDeleted = (existingProfile?.get("is_deleted")?.jsonPrimitive?.booleanOrNull == true) ||
            (fetchedProfile?.is_deleted == true)
        if (profileDeleted) {
            return@withContext PostPreviewFetchResult(isAvailable = false)
        }

        val authorPrivate = (existingProfile?.get("is_private")?.jsonPrimitive?.booleanOrNull == true) ||
            (existingProfile?.get("is_private_account")?.jsonPrimitive?.booleanOrNull == true) ||
            (fetchedProfile?.is_private == true) ||
            (fetchedProfile?.is_private_account == true) ||
            isProfilePrivateByIdOrHandle(
                ownerId,
                existingProfile?.get("username")?.jsonPrimitive?.contentOrNull ?: fetchedProfile?.username
            )
        if (authorPrivate && !isSelf && ownerId !in followedIds) {
            return@withContext PostPreviewFetchResult(isAvailable = false)
        }

        val enrichedJson = if (existingProfile == null && fetchedProfile != null) {
            val profObj = buildJsonObject {
                put("id", fetchedProfile.id)
                fetchedProfile.full_name?.let { put("full_name", it) }
                fetchedProfile.display_name?.let { put("display_name", it) }
                fetchedProfile.username?.let { put("username", it) }
                fetchedProfile.avatar_url?.let { put("avatar_url", it) }
                put("is_verified", fetchedProfile.is_verified == true || fetchedProfile.verified == true || fetchedProfile.is_owner == true)
                put("is_owner", fetchedProfile.is_owner == true)
                fetchedProfile.verified_until?.let { put("verified_until", it) }
            }
            JsonObject(row + ("profiles" to profObj))
        } else row

        val entity = mapJsonToUpdatePostEntity(enrichedJson)
        val rawVideoUrl = row["video_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val rawImageUrl = row["image_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val rawMediaUrls = runCatching {
            row["media_urls"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }?.filter { it.isNotBlank() }
        }.getOrNull().orEmpty()
        val profJson = enrichedJson["profiles"]?.runCatching { jsonObject }?.getOrNull()
        val authorIsOwner = (profJson?.get("is_owner")?.jsonPrimitive?.booleanOrNull == true) ||
            (fetchedProfile?.is_owner == true)
        val authorVerifiedUntil = profJson?.get("verified_until")?.jsonPrimitive?.contentOrNull
            ?: fetchedProfile?.verified_until
        val effectiveVerified = com.example.ui.theme.MegaPremiumHelper.isPremium(authorVerifiedUntil, authorIsOwner) ||
            entity.isVerified

        PostPreviewFetchResult(
            isAvailable = true,
            post = entity.copy(
                photoUrl = rawImageUrl.ifBlank { null },
                videoUrl = rawVideoUrl.ifBlank { null },
                mediaUrlsCsv = rawMediaUrls.joinToString(",").ifBlank { entity.imageResName.ifBlank { null } },
                isVerified = effectiveVerified
            ),
            authorIsOwner = authorIsOwner,
            authorVerifiedUntil = authorVerifiedUntil
        )
    }

    private fun isShareCodeConflictError(errMsg: String?): Boolean {
        if (errMsg.isNullOrBlank()) return false
        val lower = errMsg.lowercase()
        return lower.contains("409") ||
            lower.contains("23505") ||
            lower.contains("duplicate key") ||
            lower.contains("unique constraint") ||
            lower.contains("share_link_id")
    }

    suspend fun insertPostWithShareCodeRetry(
        postData: MutableMap<String, Any?>,
        generateCode: () -> String = { com.example.ui.components.PostShareLinkHelper.generateElevenCharCode() },
        maxRetries: Int = 5
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        var currentCode = (postData["share_link_id"] as? String)?.trim().orEmpty()
        if (!com.example.ui.components.PostShareLinkHelper.isValidElevenCharCode(currentCode)) {
            currentCode = generateCode()
            postData["share_link_id"] = currentCode
        }
        val postsTable = from("posts")
        for (attempt in 0..maxRetries) {
            postData["share_link_id"] = currentCode
            val (ok, err) = runCatching { postsTable.insertWithError(postData) }
                .getOrElse { false to it.message }
            if (ok) {
                return@withContext true to currentCode
            }
            if (attempt < maxRetries && isShareCodeConflictError(err)) {
                currentCode = generateCode()
                continue
            }
            return@withContext false to currentCode
        }
        false to currentCode
    }

    suspend fun updatePostShareLinkIdWithRetry(
        postId: String,
        generateCode: () -> String = { com.example.ui.components.PostShareLinkHelper.generateElevenCharCode() },
        maxRetries: Int = 5
    ): String? = withContext(Dispatchers.IO) {
        val cleanPostId = UpdatePostEntity.normalizeOriginalPostId(postId.trim())
        if (cleanPostId.isBlank() || !isConfigured()) return@withContext null
        ensureValidAccessToken(forceRefresh = false)
        val baseUrl = Supabase.supabaseUrl.trimEnd('/')
        val anonKey = Supabase.supabaseKey
        var activeToken = currentAccessToken ?: anonKey
        val patchUrl = "$baseUrl/rest/v1/posts?id=eq.${URLEncoder.encode(cleanPostId, "UTF-8")}"
        val client = OkHttpClient.Builder()
            .connectTimeout(10000, TimeUnit.MILLISECONDS)
            .writeTimeout(10000, TimeUnit.MILLISECONDS)
            .readTimeout(10000, TimeUnit.MILLISECONDS)
            .build()

        for (attempt in 0..maxRetries) {
            val candidate = generateCode()
            val bodyStr = buildJsonObject {
                put("share_link_id", candidate)
            }.toString()
            val req = Request.Builder()
                .url(patchUrl)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $activeToken")
                .header("Content-Type", "application/json")
                .header("Prefer", "return=minimal")
                .patch(bodyStr.toRequestBody("application/json".toMediaType()))
                .build()
            val (statusCode, errText, ok) = runCatching {
                client.newCall(req).execute().use { resp ->
                    Triple(resp.code, resp.body?.string().orEmpty(), resp.isSuccessful)
                }
            }.getOrElse { Triple(0, it.message.orEmpty(), false) }

            if (ok) {
                return@withContext candidate
            }
            if ((statusCode == 401 || statusCode == 403 || errText.contains("jwt", ignoreCase = true)) && attempt == 0) {
                val refreshed = ensureValidAccessToken(forceRefresh = true)
                if (!refreshed.isNullOrBlank()) {
                    activeToken = refreshed
                }
                continue
            }
            if (attempt < maxRetries && (statusCode == 409 || isShareCodeConflictError(errText))) {
                continue
            }
            Log.w("SupabaseService", "updatePostShareLinkIdWithRetry failed ($statusCode): $errText")
            return@withContext null
        }
        null
    }

    suspend fun fetchFeedRpc(userId: String, limit: Int = 25, offset: Int = 0): List<JsonObject> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        val payload = buildJsonObject {
            put("p_user_id", userId)
            put("p_limit", limit)
            put("p_offset", offset)
        }
        runCatching {
            service.getFeedRpc(payload)
        }.getOrDefault(emptyList())
    }

    fun mapFeedJsonToUpdatePostEntity(json: JsonObject): UpdatePostEntity {
        val rawCreatedAt = json["created_at"]?.jsonPrimitive?.contentOrNull
        val authorId = json["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val username = json["username"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val fullName = json["full_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: json["display_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: json["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: username.ifBlank { "User" }
        val avatarUrl = json["avatar_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val content = json["content"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val relativeTime = json["relative_time"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val likeCount = json["like_count"]?.jsonPrimitive?.intOrNull
            ?: json["likes_count"]?.jsonPrimitive?.intOrNull
            ?: 0
        val commentCount = json["comment_count"]?.jsonPrimitive?.intOrNull
            ?: json["comments_count"]?.jsonPrimitive?.intOrNull
            ?: 0

        val videoUrl = json["video_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val mediaUrl = json["media_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val imageUrl = json["image_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val mediaTypeRaw = json["media_type"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()

        val resolvedMediaList = run {
            val vList = videoUrl.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val mList = mediaUrl.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val iList = imageUrl.split(",").map { it.trim() }.filter { it.isNotBlank() }
            (vList + mList + iList).distinct()
        }
        val combinedMedia = resolvedMediaList.joinToString(",")
        val primaryMediaUrl = combinedMedia.ifBlank { null }

        return UpdatePostEntity(
            id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
            authorName = fullName,
            authorHandle = if (username.startsWith("@")) username else "@$username",
            authorAvatarResName = avatarUrl.ifBlank { "MC" },
            location = "MegaChat Go",
            timeAgo = formatSupabasePostTime(rawCreatedAt).ifBlank { relativeTime.ifBlank { "Just now" } },
            contentText = content,
            imageResName = combinedMedia,
            likesCount = likeCount.coerceAtLeast(0),
            commentsCount = commentCount.coerceAtLeast(0),
            isLiked = false,
            isVerified = json["is_verified"]?.jsonPrimitive?.booleanOrNull ?: false,
            adminId = authorId,
            createdAt = rawCreatedAt.orEmpty(),
            shareLinkId = json["share_link_id"]?.jsonPrimitive?.contentOrNull,
            mediaUrl = primaryMediaUrl,
            mediaType = mediaTypeRaw.ifBlank { "NONE" },
            duration = json["duration"]?.jsonPrimitive?.intOrNull ?: 0,
            thumbnailUrl = resolvedMediaList.firstOrNull().orEmpty().ifBlank { null },
            repostCount = json["repost_count"]?.jsonPrimitive?.intOrNull ?: 0
        )
    }

    suspend fun fetchRepostsFromSupabase(): List<RepostEntity> = withContext(Dispatchers.IO) {
        val rawRows = runCatching {
            from("reposts").select("user_id,post_id,created_at,profiles:user_id(full_name,username,avatar_url)") {
                order("created_at", ascending = false)
                limit(200)
            }.decodeList<JsonObject>()
        }.getOrNull().orEmpty().ifEmpty {
            runCatching {
                from("reposts").select().decodeList<JsonObject>()
            }.getOrNull().orEmpty()
        }
        rawRows.mapNotNull { row ->
            val uId = row["user_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val pId = row["post_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (uId.isBlank() || pId.isBlank()) return@mapNotNull null
            val profile = row["profiles"]?.runCatching { jsonObject }?.getOrNull()
            val name = profile?.get("full_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: profile?.get("username")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: ""
            val avatar = profile?.get("avatar_url")?.jsonPrimitive?.contentOrNull.orEmpty()
            val createdAt = row["created_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
            RepostEntity(
                userId = uId,
                postId = pId,
                reposterName = name,
                reposterAvatar = avatar,
                createdAt = createdAt
            )
        }
    }

    suspend fun insertRepostToSupabase(userId: String, postId: String, createdAtIso: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureValidAccessToken(forceRefresh = false)
                from("reposts").upsert(
                    mapOf(
                        "user_id" to ensureValidUuidString(userId),
                        "post_id" to ensureValidUuidString(postId),
                        "created_at" to createdAtIso
                    )
                )
            }.getOrElse {
                runCatching {
                    from("reposts").insert(
                        mapOf(
                            "user_id" to ensureValidUuidString(userId),
                            "post_id" to ensureValidUuidString(postId),
                            "created_at" to createdAtIso
                        )
                    )
                }.getOrDefault(false)
            }
        }

    suspend fun deleteRepostFromSupabase(userId: String, postId: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureValidAccessToken(forceRefresh = false)
                val targetPostId = ensureValidUuidString(postId)
                val targetUserId = ensureValidUuidString(userId)
                val ok = from("reposts").delete {
                    filter {
                        eq("user_id", targetUserId)
                        eq("post_id", targetPostId)
                    }
                }
                if (!ok && targetUserId != userId) {
                    from("reposts").delete {
                        filter {
                            eq("user_id", userId)
                            eq("post_id", postId)
                        }
                    }
                } else {
                    ok
                }
            }.getOrDefault(false)
        }

    suspend fun deleteRepostsForPostInSupabase(postId: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureValidAccessToken(forceRefresh = false)
                from("reposts").delete {
                    filter { eq("post_id", ensureValidUuidString(postId)) }
                }
            }.getOrDefault(false)
        }

    suspend fun updatePostRepostCountInSupabase(postId: String, newCount: Int): Boolean =
        withContext(Dispatchers.IO) {
            val safeCount = newCount.coerceAtLeast(0)
            val targetId = ensureValidUuidString(postId)
            runCatching {
                ensureValidAccessToken(forceRefresh = false)
                val updated = from("posts").update(mapOf("repost_count" to safeCount)) {
                    filter { eq("id", targetId) }
                }
                updated || update("posts", targetId, mapOf("repost_count" to safeCount))
            }.getOrDefault(false)
        }

    suspend fun cleanupExpiredStoriesOnAppStart(dao: MegaDao? = null) = withContext(Dispatchers.IO) {
        if (!appStartStoryCleanupDone.compareAndSet(false, true)) return@withContext
        val nowIso = java.time.Instant.now().toString()
        runCatching { dao?.deactivateExpiredStories(nowIso) }
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            from("stories").update(mapOf("is_active" to false)) {
                filter {
                    lt("expires_at", nowIso)
                    eq("is_active", true)
                }
            }
        }
    }

    private val recentLocalStoryViewsMs = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val recentLocalStoryLikes = java.util.concurrent.ConcurrentHashMap<String, Pair<Boolean, Long>>()

    fun markLocalStoryViewed(storyId: String) {
        if (storyId.isNotBlank()) {
            recentLocalStoryViewsMs[storyId] = System.currentTimeMillis()
            appContextRef?.let { ctx ->
                val uid = currentAuthUserId()?.takeIf { it.isNotBlank() }
                    ?: auth.currentUserOrNull()?.id?.takeIf { it.isNotBlank() }
                    .orEmpty()
                com.example.data.LikesAndCommentsCache.markStoryViewed(ctx, uid, storyId)
            }
        }
    }

    fun setLocalStoryLiked(storyId: String, liked: Boolean) {
        if (storyId.isNotBlank()) {
            recentLocalStoryLikes[storyId] = liked to System.currentTimeMillis()
        }
    }

    suspend fun fetchActiveStoriesFromSupabase(dao: MegaDao? = null): List<StoryEntity> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        val nowMs = System.currentTimeMillis()
        val nowIso = java.time.Instant.ofEpochMilli(nowMs).toString()

        // Auto-expire locally (DO NOT delete rows)
        runCatching { dao?.deactivateExpiredStories(nowIso) }

        val myId = currentAuthUserId()?.takeIf { it.isNotBlank() }
            ?: auth.currentUserOrNull()?.id?.takeIf { it.isNotBlank() }
            .orEmpty()

        var remoteViewedLoaded = false
        var remoteLikedLoaded = false
        val remoteViewedIdsDeferred = async {
            if (myId.isBlank()) return@async emptySet<String>()
            runCatching {
                ensureValidAccessToken(forceRefresh = false)
                from("story_views").select("story_id") {
                    filter { eq("viewer_id", myId) }
                }.decodeList<JsonObject>()
                    .mapNotNull { it["story_id"]?.jsonPrimitive?.contentOrNull?.trim() }
                    .filter { it.isNotBlank() }
                    .toSet()
                    .also { remoteViewedLoaded = true }
            }.getOrDefault(emptySet())
        }
        val remoteLikedIdsDeferred = async {
            if (myId.isBlank()) return@async emptySet<String>()
            runCatching {
                ensureValidAccessToken(forceRefresh = false)
                from("story_likes").select("story_id") {
                    filter { eq("user_id", myId) }
                }.decodeList<JsonObject>()
                    .mapNotNull { it["story_id"]?.jsonPrimitive?.contentOrNull?.trim() }
                    .filter { it.isNotBlank() }
                    .toSet()
                    .also { remoteLikedLoaded = true }
            }.getOrDefault(emptySet())
        }
        val excludedStoryIdsDeferred = async {
            if (myId.isBlank()) return@async emptySet<String>()
            runCatching {
                ensureValidAccessToken(forceRefresh = false)
                from("story_excluded_users").select("story_id") {
                    filter { eq("excluded_user_id", myId) }
                }.decodeList<JsonObject>()
                    .mapNotNull { it["story_id"]?.jsonPrimitive?.contentOrNull?.trim() }
                    .filter { it.isNotBlank() }
                    .toSet()
            }.getOrDefault(emptySet())
        }

        var remoteFetchSucceeded = false
        val storyBaseCols = "*"
        val rows = runCatching {
            service.fetchStories(
                select = "$storyBaseCols,profiles(full_name,display_name,first_name,last_name,username,avatar_url,is_verified,verified),story_songs(*)",
                isActive = "eq.true",
                expiresAt = "gt.$nowIso",
                order = "created_at.desc",
                limit = 50
            ).also { remoteFetchSucceeded = true }
        }.recoverCatching {
            service.fetchStories(
                select = "$storyBaseCols,profiles(full_name,display_name,first_name,last_name,username,avatar_url,is_verified,verified)",
                isActive = "eq.true",
                expiresAt = "gt.$nowIso",
                order = "created_at.desc",
                limit = 50
            ).also { remoteFetchSucceeded = true }
        }.recoverCatching {
            service.fetchStories(
                select = "$storyBaseCols,profiles(name,username,profile_pic_url,avatar_url,is_verified,verified)",
                isActive = "eq.true",
                expiresAt = "gt.$nowIso",
                order = "created_at.desc",
                limit = 50
            ).also { remoteFetchSucceeded = true }
        }.recoverCatching {
            service.fetchStories(
                select = storyBaseCols,
                isActive = "eq.true",
                expiresAt = "gt.$nowIso",
                order = "created_at.desc",
                limit = 50
            ).also { remoteFetchSucceeded = true }
        }.getOrElse {
            runCatching {
                from("stories").select(storyBaseCols) {
                    filter {
                        eq("is_active", true)
                        gt("expires_at", nowIso)
                    }
                    order("created_at", ascending = false)
                    limit(50)
                }.decodeList<JsonObject>().also { remoteFetchSucceeded = true }
            }.getOrDefault(emptyList())
        }

        val remoteViewedIds = remoteViewedIdsDeferred.await()
        val remoteLikedIds = remoteLikedIdsDeferred.await()
        val excludedStoryIds = excludedStoryIdsDeferred.await()

        val fetchedStoryIds = rows.mapNotNull { it.optString("id")?.trim()?.takeIf(String::isNotBlank) }.distinct()
        val hasEmbeddedSongs = rows.any { it.containsKey("story_songs") }
        val fallbackSongsByStoryId: Map<String, JsonObject> = if (!hasEmbeddedSongs && fetchedStoryIds.isNotEmpty()) {
            runCatching {
                ensureValidAccessToken(forceRefresh = false)
                from("story_songs").select("*") {
                    filter { inList("story_id", fetchedStoryIds) }
                    limit(50)
                }.decodeList<JsonObject>()
                    .mapNotNull { row ->
                        val sid = row.optString("story_id")?.trim().takeIf { !it.isNullOrBlank() } ?: return@mapNotNull null
                        sid to row
                    }.toMap()
            }.getOrDefault(emptyMap())
        } else emptyMap()

        // Batch fetch any missing author profiles ONCE with in.(ids) — never fetch profiles one-by-one in a loop
        val missingProfileUserIds = rows.mapNotNull { json ->
            val hasEmbedded = json["profiles"]?.runCatching { jsonObject }?.getOrNull() != null
            if (hasEmbedded) null else json.optString("user_id")?.trim()?.takeIf { it.isNotBlank() && isValidUuid(it) }
        }.distinct()
        val profileCache = if (missingProfileUserIds.isNotEmpty()) {
            fetchProfilesBatch(missingProfileUserIds)
        } else emptyMap()

        val mapped = mutableListOf<StoryEntity>()
        for (json in rows) {
            val id = json.optString("id")?.takeIf { it.isNotBlank() } ?: continue
            val isActive = json.optBool("is_active", true)
            val expiresRaw = json.optString("expires_at").orEmpty()
            val expiresMs = parseTimestamptzToMillis(expiresRaw)
            val effectiveExpiresMs = if (expiresMs > 0L) {
                expiresMs
            } else {
                val createdMs = parseTimestamptzToMillis(json.optString("created_at"))
                if (createdMs > 0L) createdMs + 24L * 60L * 60L * 1000L else 0L
            }
            val userId = json.optString("user_id").orEmpty()
            val isExcludedFromStory = id in excludedStoryIds && !userId.equals(myId, ignoreCase = true)
            if (!isActive || isExcludedFromStory || (effectiveExpiresMs > 0L && effectiveExpiresMs <= nowMs)) {
                dao?.markStoryInactive(id)
                continue
            }
            val profile = json["profiles"]?.runCatching { jsonObject }?.getOrNull()
            val peepFallback = if (userId.isNotBlank()) {
                dao?.getPeepById(userId) ?: dao?.getPeepById("peep_$userId")
            } else null
            val profileFallback = if (profile == null && userId.isNotBlank()) {
                profileCache[userId] ?: inMemoryProfileCache[userId]
            } else null
            val existingLocal = dao?.getStoryById(id)

            val combinedProfileFirstLast = listOfNotNull(
                profile?.optString("first_name")?.trim()?.takeIf { it.isNotBlank() },
                profile?.optString("last_name")?.trim()?.takeIf { it.isNotBlank() }
            ).joinToString(" ").trim()
            val combinedFallbackFirstLast = listOfNotNull(
                profileFallback?.first_name?.trim()?.takeIf { it.isNotBlank() },
                profileFallback?.last_name?.trim()?.takeIf { it.isNotBlank() }
            ).joinToString(" ").trim()
            val cleanedExistingName = existingLocal?.userName?.trim()?.let { existing ->
                if (existing.startsWith("You (", ignoreCase = true) && existing.endsWith(")")) {
                    ""
                } else existing
            }
            val rawName = profile?.optString("full_name")?.takeIf { it.isNotBlank() }
                ?: combinedProfileFirstLast.takeIf { it.isNotBlank() }
                ?: profile?.optString("display_name")?.takeIf { it.isNotBlank() }
                ?: profile?.optString("name")?.takeIf { it.isNotBlank() }
                ?: profileFallback?.full_name?.takeIf { it.isNotBlank() }
                ?: combinedFallbackFirstLast.takeIf { it.isNotBlank() }
                ?: profileFallback?.display_name?.takeIf { it.isNotBlank() }
                ?: peepFallback?.name?.takeIf { it.isNotBlank() }
                ?: json.optString("user_name")?.takeIf { it.isNotBlank() }
                ?: cleanedExistingName?.takeIf { it.isNotBlank() }
                ?: profile?.optString("username")?.takeIf { it.isNotBlank() }
                ?: profileFallback?.username?.takeIf { it.isNotBlank() }
                ?: "User"
            val rawHandle = json.optString("user_handle")
                ?: profile?.optString("username")?.takeIf { it.isNotBlank() }
                ?: profileFallback?.username?.takeIf { it.isNotBlank() }
                ?: peepFallback?.handle?.takeIf { it.isNotBlank() }
                ?: existingLocal?.userHandle
                ?: "@user"
            val formattedHandle = if (rawHandle.startsWith("@")) rawHandle else "@$rawHandle"
            val isValidStoryAvatar: (String?) -> Boolean = { raw ->
                val s = raw?.trim().orEmpty()
                s.isNotBlank() && s != "MC" && s != "AI" && (s.contains("://") || s.startsWith("img_") || s.startsWith("drawable://"))
            }
            val avatar = profile?.optString("avatar_url")?.takeIf(isValidStoryAvatar)
                ?: profile?.optString("profile_pic_url")?.takeIf(isValidStoryAvatar)
                ?: profileFallback?.avatar_url?.takeIf(isValidStoryAvatar)
                ?: peepFallback?.avatarResName?.takeIf(isValidStoryAvatar)
                ?: json.optString("avatar_res_name")?.takeIf(isValidStoryAvatar)
                ?: existingLocal?.avatarResName?.takeIf(isValidStoryAvatar)
                ?: "MC"

            val storyTypeVal = json.optString("story_type")?.takeIf { it.isNotBlank() }
                ?: existingLocal?.storyType?.takeIf { it.isNotBlank() }
                ?: if (!json.optString("shared_post_id").isNullOrBlank()) "post_share" else "standard"
            val sharedPostIdVal = json.optString("shared_post_id")?.takeIf { it.isNotBlank() }
                ?: existingLocal?.sharedPostId
                ?: ""
            val sharedPostImageVal = json.optString("shared_post_image")?.takeIf { it.isNotBlank() }
                ?: existingLocal?.sharedPostImage
                ?: ""
            val sharedPostUsernameVal = json.optString("shared_post_username")?.takeIf { it.isNotBlank() }
                ?: existingLocal?.sharedPostUsername
                ?: ""
            val isPostShareRow = storyTypeVal.equals("post_share", ignoreCase = true) || sharedPostIdVal.isNotBlank()

            val mediaUrlsList = json.optStringList("media_urls")
            val mediaTypeRaw = json.optString("media_type")?.takeIf { it.isNotBlank() }
                ?: existingLocal?.mediaType
                ?: if (isPostShareRow) "photo" else if (mediaUrlsList.size >= 2) "collage" else "photo"
            val mediaUrlSingle = json.optString("media_url")?.trim().orEmpty()
            val mediaSource = when {
                isPostShareRow -> mediaUrlSingle.ifBlank { sharedPostImageVal }.ifBlank { existingLocal?.storyImageResName ?: "" }
                mediaTypeRaw.equals("text", ignoreCase = true) -> ""
                mediaUrlSingle.isNotBlank() -> mediaUrlSingle
                mediaUrlsList.isNotEmpty() -> mediaUrlsList.joinToString(",")
                else -> (json.optString("story_image_res_name") ?: existingLocal?.storyImageResName ?: "").trim()
            }
            val caption = json.optString("content")
                ?: json.optString("caption")
                ?: existingLocal?.caption
                ?: ""
            val rawCreatedAt = json.optString("created_at").orEmpty()
            val timeLabel = formatSupabasePostTime(rawCreatedAt).ifBlank {
                existingLocal?.timeAgo ?: "Recent"
            }
            val isCollageVal = json.optBool("is_collage", mediaTypeRaw.equals("collage", ignoreCase = true) || mediaUrlsList.size >= 2)
            val mediaCountVal = json.optInt("media_count", if (mediaUrlsList.isNotEmpty()) mediaUrlsList.size else if (mediaSource.isNotBlank()) 1 else 0)
            val shareLinkIdVal = json.optString("share_link_id") ?: existingLocal?.shareLinkId ?: ""
            val visibilityVal = json.optString("visibility") ?: existingLocal?.visibility ?: "Public"
            val viewCountVal = json.optInt("view_count", existingLocal?.viewCount ?: 0)

            val normalizedExpiresAt = when {
                effectiveExpiresMs > 0L -> java.time.Instant.ofEpochMilli(effectiveExpiresMs).toString()
                expiresRaw.isNotBlank() -> expiresRaw
                else -> existingLocal?.expiresAt ?: ""
            }

            val localViewedIds = appContextRef?.let {
                com.example.data.LikesAndCommentsCache.getViewedStoryIds(it, myId)
            }.orEmpty()
            val recentlyViewed = (nowMs - (recentLocalStoryViewsMs[id] ?: 0L)) < 20_000L
            val resolvedIsViewed = when {
                id in localViewedIds || recentlyViewed -> true
                remoteViewedLoaded -> id in remoteViewedIds
                else -> existingLocal?.isViewed ?: json.optBool("is_viewed", false)
            }
            val recentLikeEntry = recentLocalStoryLikes[id]
            val resolvedIsLiked = when {
                recentLikeEntry != null && (nowMs - recentLikeEntry.second) < 20_000L -> recentLikeEntry.first
                remoteLikedLoaded -> id in remoteLikedIds
                else -> existingLocal?.isLiked ?: json.optBool("is_liked", false)
            }

            val rawStickersData = json.optString("stickers_data") ?: existingLocal?.stickersData ?: ""
            val encodedTextPos = com.example.ui.components.StoryTextPositionCodec.decode(rawStickersData)
            val cleanStickersData = com.example.ui.components.StoryTextPositionCodec.strip(rawStickersData)
            val wallpaperColorVal = json.optString("wallpaper_color")?.takeIf { it.isNotBlank() }
                ?: existingLocal?.wallpaperColor?.takeIf { it.isNotBlank() }
                ?: ""
            val textXVal = json["text_x"]?.runCatching { jsonPrimitive.contentOrNull?.toFloatOrNull() }?.getOrNull()
                ?: encodedTextPos?.first
                ?: existingLocal?.textX
                ?: 0.5f
            val textYVal = json["text_y"]?.runCatching { jsonPrimitive.contentOrNull?.toFloatOrNull() }?.getOrNull()
                ?: encodedTextPos?.second
                ?: existingLocal?.textY
                ?: 0.5f
            val filterNameVal = json.optString("filter_name")?.takeIf { it.isNotBlank() }
                ?: existingLocal?.filterName
                ?: if (mediaTypeRaw.equals("text", true) && wallpaperColorVal.isNotBlank()) wallpaperColorVal else "Normal"

            val songObj = runCatching {
                val rawSongs = json["story_songs"]
                when (rawSongs) {
                    is JsonArray -> rawSongs.firstOrNull()?.jsonObject
                    is JsonObject -> rawSongs
                    else -> null
                }
            }.getOrNull() ?: fallbackSongsByStoryId[id]

            val musicTrackNameVal = songObj?.optString("track_name")?.takeIf { it.isNotBlank() }
                ?: existingLocal?.musicTrackName.orEmpty()
            val musicArtistNameVal = songObj?.optString("artist_name")?.takeIf { it.isNotBlank() }
                ?: existingLocal?.musicArtistName.orEmpty()
            val musicArtworkUrlVal = songObj?.optString("artwork_url")?.takeIf { it.isNotBlank() }
                ?: existingLocal?.musicArtworkUrl.orEmpty()
            val musicPreviewUrlVal = songObj?.optString("preview_url")?.takeIf { it.isNotBlank() }
                ?: existingLocal?.musicPreviewUrl.orEmpty()
            val musicStartSecondsVal = songObj?.optInt("start_time_seconds", existingLocal?.musicStartSeconds ?: 0)
                ?: (existingLocal?.musicStartSeconds ?: 0)
            val musicEndSecondsVal = songObj?.optInt("end_time_seconds", existingLocal?.musicEndSeconds ?: 15)
                ?: (existingLocal?.musicEndSeconds ?: 15)

            mapped.add(
                StoryEntity(
                    id = id,
                    userName = rawName,
                    userHandle = formattedHandle,
                    avatarResName = avatar,
                    storyImageResName = mediaSource,
                    caption = caption,
                    locationTag = json.optString("location_tag") ?: existingLocal?.locationTag ?: "Gaborone, Botswana 🇧🇼",
                    timeAgo = timeLabel,
                    isOnline = json.optBool("is_online", peepFallback?.isOnline ?: existingLocal?.isOnline ?: false),
                    isViewed = resolvedIsViewed,
                    likesCount = json.optInt("likes_count", existingLocal?.likesCount ?: 0),
                    isLiked = resolvedIsLiked,
                    isVerified = (profile?.optBool("is_verified") == true) ||
                        (profile?.optBool("verified") == true) ||
                        (profileFallback?.is_verified == true) ||
                        (profileFallback?.verified == true) ||
                        (peepFallback?.isVerified == true) ||
                        (json.optBool("is_verified") == true) ||
                        (existingLocal?.isVerified == true),
                    filterName = filterNameVal,
                    drawingData = json.optString("drawing_data") ?: existingLocal?.drawingData ?: "",
                    stickersData = cleanStickersData,
                    mentionsData = json.optString("mentions_data") ?: existingLocal?.mentionsData ?: "",
                    userId = userId.ifBlank { existingLocal?.userId ?: "" },
                    mediaType = mediaTypeRaw,
                    mediaUrlsCsv = if (mediaUrlsList.isNotEmpty()) mediaUrlsList.joinToString(",") else (existingLocal?.mediaUrlsCsv ?: mediaSource),
                    mediaCount = mediaCountVal,
                    isCollage = isCollageVal,
                    visibility = visibilityVal,
                    viewCount = viewCountVal,
                    shareLinkId = shareLinkIdVal,
                    createdAt = rawCreatedAt.ifBlank { existingLocal?.createdAt ?: "" },
                    expiresAt = normalizedExpiresAt,
                    isActive = true,
                    wallpaperColor = wallpaperColorVal,
                    textX = textXVal,
                    textY = textYVal,
                    musicTrackName = musicTrackNameVal,
                    musicArtistName = musicArtistNameVal,
                    musicArtworkUrl = musicArtworkUrlVal,
                    musicPreviewUrl = musicPreviewUrlVal,
                    musicStartSeconds = musicStartSecondsVal,
                    musicEndSeconds = musicEndSecondsVal,
                    storyType = storyTypeVal,
                    sharedPostId = sharedPostIdVal,
                    sharedPostImage = sharedPostImageVal,
                    sharedPostUsername = sharedPostUsernameVal
                )
            )
        }

        if (dao != null && remoteFetchSucceeded) {
            val activeRemoteIds = mapped.map { it.id }.toSet()
            val localActive = runCatching { dao.getActiveStoriesSnapshot() }.getOrDefault(emptyList())
            for (local in localActive) {
                val localExpired = com.example.data.isStoryExpired(local.expiresAt, nowMs)
                val createdMs = parseTimestamptzToMillis(local.createdAt)
                val isOldRemoteRowMissing = isValidUuid(local.id) &&
                    local.id !in activeRemoteIds &&
                    createdMs > 0L &&
                    (nowMs - createdMs) > 15_000L
                if (localExpired || isOldRemoteRowMissing) {
                    runCatching { dao.markStoryInactive(local.id) }
                }
            }
        }
        val sortedStories = com.example.data.sortStoriesAscending(mapped)
        if (remoteFetchSucceeded) {
            appContextRef?.let { ctx ->
                com.example.data.LikesAndCommentsCache.saveActiveStories(ctx, sortedStories)
            }
        }
        sortedStories
    }

    suspend fun fetchActiveStoryByIdFromSupabase(storyIdOrShareLink: String, dao: MegaDao? = null): StoryEntity? = withContext(Dispatchers.IO) {
        val activeStories = fetchActiveStoriesFromSupabase(dao)
        activeStories.find { it.id == storyIdOrShareLink || it.shareLinkId == storyIdOrShareLink }
    }

    /**
     * Fetches registered accounts from Supabase (via both profiles and peeps tables) for sign-in and account switching.
     */
    suspend fun fetchDeletedProfileIds(): Set<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext emptySet()
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                from("profiles").select("id") {
                    filter { eq("is_deleted", true) }
                }.decodeList<JsonObject>()
                    .mapNotNull { it["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { id -> id.isNotBlank() } }
                    .toSet()
            }.getOrDefault(emptySet())
        } ?: emptySet()
    }

    suspend fun fetchAccountsFromSupabase(dao: MegaDao? = null): List<PeepEntity> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                val (remotePeeps, allRemoteProfiles) = coroutineScope {
                    val peepsDeferred = async {
                        runCatching { service.fetchPeeps() }
                            .onFailure { Log.w("PEEPS_SYNC", "fetchPeeps failed: ${it.message}") }
                            .getOrDefault(emptyList())
                    }
                    val profilesDeferred = async {
                        runCatching { service.fetchProfiles() }
                            .onFailure { Log.w("PEEPS_SYNC", "fetchProfiles failed: ${it.message}") }
                            .getOrDefault(emptyList())
                    }
                    peepsDeferred.await() to profilesDeferred.await()
                }
                val deletedProfiles = allRemoteProfiles.filter { it.is_deleted == true }
                val deletedProfileIds = deletedProfiles.mapNotNull { row ->
                    row.id.trim().takeIf { it.isNotBlank() }
                }.toSet()
                val deletedHandles = deletedProfiles.mapNotNull { row ->
                    row.username?.trim()?.removePrefix("@")?.lowercase()?.takeIf { it.isNotBlank() }
                }.toSet()
                if (dao != null && deletedProfileIds.isNotEmpty()) {
                    deletedProfileIds.forEach { delId ->
                        runCatching { dao.deletePeepById(delId) }
                    }
                }
                val remoteProfiles = allRemoteProfiles.filterNot {
                    it.is_deleted == true ||
                        it.is_official == true ||
                        OfficialChannelApi.isOfficialUsername(it.username)
                }
                remoteProfiles.forEach { cacheProfilePrivacy(it) }
                val mappedProfiles = remoteProfiles.mapNotNull { row ->
                    val rawUsername = row.username?.trim().orEmpty()
                    val fullName = row.display_name?.trim().orEmpty().ifBlank {
                        row.full_name?.trim().orEmpty().ifBlank {
                            listOfNotNull(row.first_name?.trim(), row.last_name?.trim())
                                .filter { it.isNotBlank() }
                                .joinToString(" ")
                        }
                    }
                    val emailFallback = row.email?.substringBefore("@")?.trim().orEmpty()
                    if (rawUsername.isBlank() && fullName.isBlank() && emailFallback.isBlank()) return@mapNotNull null
                    val formattedHandle = if (rawUsername.startsWith("@")) {
                        rawUsername
                    } else if (rawUsername.isNotBlank()) {
                        "@$rawUsername"
                    } else if (fullName.isNotBlank()) {
                        "@" + fullName.lowercase().replace("[^a-z0-9]+".toRegex(), "_").trim('_')
                    } else {
                        "@" + emailFallback.lowercase().replace("[^a-z0-9]+".toRegex(), "_").trim('_')
                    }
                    val bioText = row.bio?.trim().orEmpty()
                    val cityText = row.location?.trim().orEmpty().ifBlank {
                        row.country?.trim().orEmpty().ifBlank { "Botswana 🇧🇼" }
                    }
                    val avatarUrl = row.avatar_url?.trim().orEmpty()
                    val coverUrl = row.cover_url?.trim().orEmpty()
                    appContextRef?.let { ctx ->
                        if (avatarUrl.isNotBlank()) {
                            com.example.cache.SmartMediaCacheManager.registerMediaVersion(
                                context = ctx,
                                entityKey = "profile_avatar_${row.id}",
                                rawUrl = avatarUrl,
                                updatedAt = row.updated_at
                            )
                        }
                        if (coverUrl.isNotBlank()) {
                            com.example.cache.SmartMediaCacheManager.registerMediaVersion(
                                context = ctx,
                                entityKey = "profile_cover_${row.id}",
                                rawUrl = coverUrl,
                                updatedAt = row.updated_at
                            )
                        }
                    }

                    PeepEntity(
                        id = row.id.ifBlank { "peep_acc_${formattedHandle.removePrefix("@")}" },
                        name = fullName.ifBlank { formattedHandle.removePrefix("@") },
                        handle = formattedHandle,
                        city = cityText,
                        roleBio = bioText,
                        avatarResName = if (avatarUrl.isNotBlank()) avatarUrl else "MC",
                        coverUrl = coverUrl,
                        isOnline = row.is_online == true,
                        hasStory = false,
                        mutualCount = 0,
                        isAdded = false,
                        linkedChatId = "chat_${formattedHandle.removePrefix("@")}",
                        isVerified = row.is_owner == true || row.is_verified == true || row.verified == true,
                        isOwner = row.is_owner == true,
                        public_key = row.public_key.orEmpty()
                    )
                }
                val activeRemotePeeps = remotePeeps.filterNot { peep ->
                    val cleanId = peep.id.removePrefix("peep_").trim()
                    val cleanHandle = peep.handle.removePrefix("@").trim().lowercase()
                    cleanId in deletedProfileIds ||
                        (cleanHandle.isNotBlank() && cleanHandle in deletedHandles) ||
                        OfficialChannelApi.isOfficialUsername(peep.handle)
                }
                val existingFollowedIds = runCatching { dao?.getFollowedPeepIds().orEmpty() }
                    .getOrDefault(emptyList())
                    .map { it.removePrefix("peep_").trim().lowercase() }
                    .filter { it.isNotBlank() }
                    .toSet()
                val cachedFollowTargets = appContextRef?.let { ctx ->
                    val myUid = resolveActiveUserId().removePrefix("peep_").trim()
                    if (myUid.isNotBlank()) {
                        com.example.data.LikesAndCommentsCache.getFollowsList(ctx)
                            .filter { it.first.removePrefix("peep_").trim().equals(myUid, ignoreCase = true) }
                            .map { it.second.removePrefix("peep_").trim().lowercase() }
                            .filter { it.isNotBlank() }
                            .toSet()
                    } else emptySet()
                }.orEmpty()
                val preservedFollowIds = existingFollowedIds + cachedFollowTargets
                val combined = (mappedProfiles + activeRemotePeeps)
                    .distinctBy { peep ->
                        val normHandle = peep.handle.trim().lowercase().removePrefix("@")
                        if (normHandle.isNotBlank()) normHandle else peep.id.trim().lowercase()
                    }
                    .map { peep ->
                        val cleanPid = peep.id.removePrefix("peep_").trim().lowercase()
                        if (!peep.isAdded && cleanPid.isNotBlank() && cleanPid in preservedFollowIds) {
                            peep.copy(isAdded = true)
                        } else {
                            peep
                        }
                    }
                if (combined.isNotEmpty()) {
                    dao?.insertPeeps(combined)
                }
                combined
            }.onFailure {
                Log.w("PEEPS_SYNC", "fetchAccountsFromSupabase failed: ${it.message}")
            }.getOrDefault(emptyList())
        } ?: run {
            Log.w("PEEPS_SYNC", "fetchAccountsFromSupabase timed out after ${BACKGROUND_SYNC_TIMEOUT_MS}ms")
            emptyList()
        }
    }

    private val cachedProfilePrivacyMap = java.util.concurrent.ConcurrentHashMap<String, Boolean>()
    private val cachedProfileHandlePrivacyMap = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    fun cacheProfilePrivacy(row: SupabaseProfileRow?) {
        if (row != null && row.id.isNotBlank()) {
            val isPrivate = (row.is_private == true) || (row.is_private_account == true)
            cachedProfilePrivacyMap[row.id] = isPrivate
            val normHandle = row.username?.trim()?.removePrefix("@")?.lowercase().orEmpty()
            if (normHandle.isNotBlank()) {
                cachedProfileHandlePrivacyMap[normHandle] = isPrivate
            }
            appContextRef?.let { ctx ->
                runCatching {
                    val prefs = ctx.getSharedPreferences("mega_profile_privacy_prefs", android.content.Context.MODE_PRIVATE)
                    prefs.edit().apply {
                        putBoolean("id_${row.id}", isPrivate)
                        if (normHandle.isNotBlank()) {
                            putBoolean("handle_$normHandle", isPrivate)
                        }
                        apply()
                    }
                }
                val avatarUrl = row.avatar_url?.trim().orEmpty()
                val coverUrl = row.cover_url?.trim().orEmpty()
                if (avatarUrl.isNotBlank()) {
                    com.example.cache.SmartMediaCacheManager.registerMediaVersion(
                        context = ctx,
                        entityKey = "profile_avatar_${row.id}",
                        rawUrl = avatarUrl,
                        updatedAt = row.updated_at
                    )
                }
                if (coverUrl.isNotBlank()) {
                    com.example.cache.SmartMediaCacheManager.registerMediaVersion(
                        context = ctx,
                        entityKey = "profile_cover_${row.id}",
                        rawUrl = coverUrl,
                        updatedAt = row.updated_at
                    )
                }
            }
        }
    }

    fun getCachedProfileIsPrivate(userId: String): Boolean? {
        if (userId.isBlank()) return null
        cachedProfilePrivacyMap[userId]?.let { return it }
        val cleanId = userId.removePrefix("peep_").trim()
        cachedProfilePrivacyMap[cleanId]?.let { return it }
        appContextRef?.let { ctx ->
            val prefs = ctx.getSharedPreferences("mega_profile_privacy_prefs", android.content.Context.MODE_PRIVATE)
            if (prefs.contains("id_$userId")) return prefs.getBoolean("id_$userId", false)
            if (prefs.contains("id_$cleanId")) return prefs.getBoolean("id_$cleanId", false)
        }
        return null
    }

    fun isProfilePrivateByIdOrHandle(userId: String?, handle: String?): Boolean {
        val cleanId = userId?.trim()?.removePrefix("peep_").orEmpty()
        if (cleanId.isNotBlank()) {
            getCachedProfileIsPrivate(cleanId)?.let { return it }
        }
        val normHandle = handle?.trim()?.removePrefix("@")?.lowercase().orEmpty()
        if (normHandle.isNotBlank()) {
            cachedProfileHandlePrivacyMap[normHandle]?.let { return it }
            appContextRef?.let { ctx ->
                val prefs = ctx.getSharedPreferences("mega_profile_privacy_prefs", android.content.Context.MODE_PRIVATE)
                if (prefs.contains("handle_$normHandle")) return prefs.getBoolean("handle_$normHandle", false)
            }
        }
        return false
    }

    private val inMemoryProfileCache = java.util.concurrent.ConcurrentHashMap<String, SupabaseProfileRow>()

    suspend fun fetchProfileById(userId: String, forceRefresh: Boolean = false): SupabaseProfileRow? = withContext(Dispatchers.IO) {
        val cleanId = userId.trim()
        if (cleanId.isBlank()) return@withContext null
        if (!forceRefresh) {
            inMemoryProfileCache[cleanId]?.let { return@withContext it }
        }
        val service = api ?: return@withContext null
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.findProfileById("eq.$cleanId").firstOrNull()?.also {
                    cacheProfilePrivacy(it)
                    inMemoryProfileCache[it.id] = it
                }
            }.getOrNull()
        }
    }

    suspend fun fetchProfileByUsername(rawUsername: String): SupabaseProfileRow? =
        fetchProfileByUsernameInternal(rawUsername = rawUsername, includeDeleted = false)

    suspend fun fetchProfileByUsernameIncludingDeleted(rawUsername: String): SupabaseProfileRow? =
        fetchProfileByUsernameInternal(rawUsername = rawUsername, includeDeleted = true)

    private suspend fun fetchProfileByUsernameInternal(
        rawUsername: String,
        includeDeleted: Boolean
    ): SupabaseProfileRow? = withContext(Dispatchers.IO) {
        val clean = rawUsername.trim().trimStart('@').trim()
        if (clean.isBlank()) return@withContext null
        val service = api ?: return@withContext null
        val minimalCols = "id,username,full_name,avatar_url,is_deleted"
        val notDeletedFilter = if (includeDeleted) null else "(is_deleted.eq.false,is_deleted.is.null)"
        fun matchValidRow(rows: List<SupabaseProfileRow>): SupabaseProfileRow? {
            return rows.firstOrNull { row ->
                row.id.isNotBlank() &&
                    (includeDeleted || row.is_deleted != true) &&
                    row.username?.trim()?.trimStart('@').equals(clean, ignoreCase = true)
            }
        }
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                matchValidRow(
                    service.findProfileByUsername(
                        usernameQuery = "ilike.$clean",
                        select = SupabasePostgrestApi.PROFILE_COLUMNS,
                        notDeleted = notDeletedFilter,
                        limit = 5
                    )
                ) ?: matchValidRow(
                    service.findProfileByUsername(
                        usernameQuery = "ilike.@$clean",
                        select = SupabasePostgrestApi.PROFILE_COLUMNS,
                        notDeleted = notDeletedFilter,
                        limit = 5
                    )
                )
            }.recoverCatching {
                matchValidRow(
                    service.findProfileByUsername(
                        usernameQuery = "ilike.$clean",
                        select = minimalCols,
                        notDeleted = notDeletedFilter,
                        limit = 5
                    )
                ) ?: matchValidRow(
                    service.findProfileByUsername(
                        usernameQuery = "ilike.@$clean",
                        select = minimalCols,
                        notDeleted = notDeletedFilter,
                        limit = 5
                    )
                )
            }.getOrNull()?.also { row ->
                if (row.is_deleted != true) {
                    cacheProfilePrivacy(row)
                }
            }
        }
    }

    suspend fun fetchProfileByFullName(rawFullName: String): SupabaseProfileRow? = withContext(Dispatchers.IO) {
        val clean = rawFullName.trim()
        if (clean.isBlank()) return@withContext null
        val service = api ?: return@withContext null
        val publicCols = "id,username,public_key,full_name,display_name,avatar_url,cover_url,bio,mega_vibe,show_streaks,streak_reminders,badge_notifications,main_badge_id,location,is_online,last_seen,last_seen_text,is_verified,is_private,is_private_account,ghost_mode,profile_qr_link,profile_qr_code,qr_updated_at,updated_at,is_deleted"
        val minimalCols = "id,username,full_name,avatar_url,is_deleted"
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.findProfileByFullName(
                    fullNameQuery = "ilike.$clean",
                    select = publicCols,
                    limit = 1
                ).firstOrNull { it.is_deleted != true }
            }.recoverCatching {
                service.findProfileByFullName(
                    fullNameQuery = "ilike.$clean",
                    select = minimalCols,
                    limit = 1
                ).firstOrNull { it.is_deleted != true }
            }.getOrNull()?.also { cacheProfilePrivacy(it) }
        }
    }

    suspend fun ensureAndFetchProfileQrFields(
        userId: String,
        usernameHint: String
    ): Triple<String, String, String>? = withContext(Dispatchers.IO) {
        val safeUid = userId.trim()
        if (safeUid.isBlank() || safeUid.startsWith("acc_")) {
            val fallbackLink = com.example.ui.components.ProfileQrCodeHelper.buildProfileQrLink(usernameHint)
            val fallbackCode = com.example.ui.components.ProfileQrCodeHelper.buildQrCodePayloadString(fallbackLink)
            return@withContext Triple(fallbackLink, fallbackCode, "")
        }
        val row = fetchProfileById(safeUid)
        val effectiveHandle = row?.username?.takeIf { it.isNotBlank() } ?: usernameHint
        val rawDbLink = row?.profile_qr_link?.trim().orEmpty()
        val rawDbCode = row?.profile_qr_code?.trim().orEmpty()
        val rawDbUpdatedAt = row?.qr_updated_at?.trim().orEmpty()

        val normalizedLink = com.example.ui.components.ProfileQrCodeHelper.normalizeProfileQrLink(
            dbLink = rawDbLink,
            fallbackUsername = effectiveHandle
        )

        if (rawDbLink.isBlank() || rawDbLink.contains("/@@") || rawDbCode.isBlank()) {
            val resolvedCode = rawDbCode.ifBlank {
                com.example.ui.components.ProfileQrCodeHelper.buildQrCodePayloadString(normalizedLink)
            }
            val nowIso = java.time.Instant.now().toString()
            runCatching {
                from("profiles").update(
                    mapOf(
                        "profile_qr_link" to normalizedLink,
                        "profile_qr_code" to resolvedCode,
                        "qr_updated_at" to nowIso
                    )
                ) {
                    filter { eq("id", safeUid) }
                }
            }
            Triple(normalizedLink, resolvedCode, nowIso)
        } else {
            Triple(normalizedLink, rawDbCode, rawDbUpdatedAt)
        }
    }

    suspend fun fetchProfileIdByMention(rawMention: String): String? = withContext(Dispatchers.IO) {
        val clean = rawMention.removePrefix("@").trim()
        if (clean.isBlank()) return@withContext null
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                val exact = from("profiles").select("id,is_deleted") {
                    filter {
                        eq("username", clean)
                        notTrue("is_deleted")
                    }
                    limit(1)
                }.decodeSingleOrNull<JsonObject>()
                if (exact?.get("is_deleted")?.jsonPrimitive?.booleanOrNull == true) return@runCatching null
                exact?.get("id")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            }.getOrNull()?.let { return@withTimeoutOrNull it }

            runCatching {
                val row = from("profiles").select("id,is_deleted") {
                    filter {
                        ilike("username", clean)
                        notTrue("is_deleted")
                    }
                    limit(1)
                }.decodeSingleOrNull<JsonObject>()
                if (row?.get("is_deleted")?.jsonPrimitive?.booleanOrNull == true) return@runCatching null
                row?.get("id")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            }.getOrNull()?.let { return@withTimeoutOrNull it }

            Log.w("MEGA_STORY_MENTION", "Mention username not found: $clean")
            null
        }
    }

    private fun JsonObject.optString(key: String): String? {
        val el = this[key] ?: return null
        if (el is JsonNull) return null
        val str = runCatching { el.jsonPrimitive.contentOrNull }.getOrNull() ?: return null
        return if (str == "null") null else str
    }

    private fun JsonObject.optBool(key: String, default: Boolean = false): Boolean {
        val el = this[key] ?: return default
        if (el is JsonNull) return default
        val prim = el as? JsonPrimitive ?: return default
        prim.booleanOrNull?.let { return it }
        prim.intOrNull?.let { return it != 0 }
        val text = prim.contentOrNull?.trim()?.lowercase() ?: return default
        return when (text) {
            "true", "t", "1", "yes" -> true
            "false", "f", "0", "no" -> false
            else -> default
        }
    }

    private fun JsonObject.optInt(key: String, default: Int = 0): Int {
        val el = this[key] ?: return default
        if (el is JsonNull) return default
        val prim = el as? JsonPrimitive ?: return default
        return prim.intOrNull ?: prim.doubleOrNull?.toInt() ?: prim.contentOrNull?.toIntOrNull() ?: default
    }

    private fun JsonObject.optStringList(key: String): List<String> {
        val el = this[key] ?: return emptyList()
        if (el is JsonNull) return emptyList()
        return when (el) {
            is JsonArray -> el.mapNotNull { item ->
                runCatching { item.jsonPrimitive.contentOrNull?.trim() }.getOrNull()
                    ?.takeIf { it.isNotBlank() && it != "null" }
            }
            is JsonPrimitive -> {
                val raw = el.contentOrNull?.trim().orEmpty()
                if (raw.isBlank() || raw == "null") {
                    emptyList()
                } else if (raw.startsWith("[")) {
                    runCatching {
                        Json.parseToJsonElement(raw).jsonArray.mapNotNull { item ->
                            item.jsonPrimitive.contentOrNull?.trim()
                                ?.takeIf { it.isNotBlank() && it != "null" }
                        }
                    }.getOrElse { emptyList() }
                } else if (raw.startsWith("{") && raw.endsWith("}")) {
                    val inner = raw.substring(1, raw.length - 1).trim()
                    if (inner.isBlank()) {
                        emptyList()
                    } else {
                        inner.split(",")
                            .map { it.trim().removeSurrounding("\"").trim() }
                            .filter { it.isNotBlank() && it != "null" }
                    }
                } else {
                    raw.split(",").map { it.trim() }.filter { it.isNotBlank() && it != "null" }
                }
            }
            else -> emptyList()
        }
    }

    private fun safeParseMessageRow(obj: JsonObject): SupabaseMessageRow? {
        return try {
            val id = obj.optString("id")?.trim().orEmpty()
            val senderId = obj.optString("sender_id")?.trim()?.takeIf { it.isNotBlank() }
            val receiverId = obj.optString("receiver_id")?.trim()?.takeIf { it.isNotBlank() }
            if (id.isBlank() || (senderId.isNullOrBlank() && receiverId.isNullOrBlank())) {
                return null
            }
            SupabaseMessageRow(
                id = id,
                sender_id = senderId,
                receiver_id = receiverId,
                content = obj.optString("content") ?: "",
                is_read = obj.optBool("is_read", false),
                read_at = obj.optString("read_at"),
                delivered_at = obj.optString("delivered_at"),
                share_link_id = obj.optString("share_link_id"),
                is_encrypted = obj.optBool("is_encrypted", false),
                is_edited = obj.optBool("is_edited", false),
                is_deleted = obj.optBool("is_deleted", false),
                reaction_emoji = obj.optString("reaction_emoji")?.takeIf { it.isNotBlank() } ?: obj.optString("emoji"),
                reply_to_id = obj.optString("reply_to_id")?.takeIf { it.isNotBlank() } ?: obj.optString("reply_to_message_id"),
                reply_to_message_id = obj.optString("reply_to_message_id"),
                reply_to_sender = obj.optString("reply_to_sender"),
                reply_to_preview = obj.optString("reply_to_preview")?.takeIf { it.isNotBlank() } ?: obj.optString("reply_to_content"),
                reply_to_content = obj.optString("reply_to_content"),
                reply_to_type = obj.optString("reply_to_type"),
                is_forwarded = obj.optBool("is_forwarded", false),
                forwarded_from = obj.optString("forwarded_from"),
                is_delivered = obj.optBool("is_delivered", false),
                media_type = obj.optString("media_type"),
                media_title = obj.optString("media_title"),
                media_subtitle = obj.optString("media_subtitle"),
                media_url = obj.optString("media_url"),
                video_url = obj.optString("video_url"),
                image_url = obj.optString("image_url"),
                media_urls = obj.optStringList("media_urls"),
                media_types = obj.optStringList("media_types"),
                cloudinary_id = obj.optString("cloudinary_id"),
                media_provider = obj.optString("media_provider")?.takeIf { it.isNotBlank() },
                provider_file_id = obj.optString("provider_file_id")?.takeIf { it.isNotBlank() },
                provider_file_ids = obj.optStringList("provider_file_ids"),
                thumbnail_url = obj.optString("thumbnail_url"),
                duration = obj.optInt("duration", 0),
                voice_note_url = obj.optString("voice_note_url"),
                voice_note_duration = obj.optInt("voice_note_duration", 0),
                voice_note_waveform = obj.optString("voice_note_waveform"),
                created_at = obj.optString("created_at"),
                updated_at = obj.optString("updated_at"),
                message_type = obj.optString("message_type") ?: "user",
                type = obj.optString("type")?.takeIf { it.isNotBlank() },
                reply_to_story_id = obj.optString("reply_to_story_id")?.takeIf { it.isNotBlank() },
                story_media_url = obj.optString("story_media_url")?.takeIf { it.isNotBlank() },
                story_media_type = obj.optString("story_media_type")?.takeIf { it.isNotBlank() },
                reply_text = obj.optString("reply_text")?.takeIf { it.isNotBlank() },
                forwarded_wave_id = obj.optString("forwarded_wave_id")?.takeIf { it.isNotBlank() },
                forwarded_wave_name = obj.optString("forwarded_wave_name")?.takeIf { it.isNotBlank() },
                forwarded_wave_thumbnail = obj.optString("forwarded_wave_thumbnail")?.takeIf { it.isNotBlank() },
                forwarded_wave_text = obj.optString("forwarded_wave_text")?.takeIf { it.isNotBlank() },
                forwarded_wave_type = obj.optString("forwarded_wave_type")?.takeIf { it.isNotBlank() },
                bubble_style = obj.optString("bubble_style")?.trim()?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) },
                is_view_once = obj.optBool("is_view_once", false),
                view_once_opened_at = obj.optString("view_once_opened_at")?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) },
                view_once_opened_by = obj.optString("view_once_opened_by")?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) },
                scheduled_for = obj.optString("scheduled_for")?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) },
                is_scheduled = obj.optBool("is_scheduled", false),
                scheduled_sent_at = obj.optString("scheduled_sent_at")?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) },
                expires_at = obj.optString("expires_at")?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) },
                kept_at = obj.optString("kept_at")?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) },
                kept_by = obj.optString("kept_by")?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            )
        } catch (e: Exception) {
            Log.w("MEGA_MESSAGES", "Skipping malformed message row: ${e.message}")
            null
        }
    }

    internal fun safeParseMessageObject(obj: JsonObject): SupabaseMessageRow? = safeParseMessageRow(obj)

    internal fun safeParseMessagesResponse(rawJson: String): List<SupabaseMessageRow> {
        if (rawJson.isBlank()) return emptyList()
        val array = try {
            Json.parseToJsonElement(rawJson).jsonArray
        } catch (e: Exception) {
            Log.e("MEGA_MESSAGES", "Failed to parse messages JSON array: ${e.message}")
            return emptyList()
        }
        val parsed = ArrayList<SupabaseMessageRow>(array.size)
        for (element in array) {
            try {
                val obj = element as? JsonObject ?: continue
                val row = safeParseMessageRow(obj)
                if (row != null) {
                    parsed.add(row)
                }
            } catch (e: Exception) {
                Log.w("MEGA_MESSAGES", "Skipping broken message element: ${e.message}")
            }
        }
        return parsed
    }

    suspend fun fetchMessagesForConversation(
        myId: String,
        peerId: String,
        sinceCreatedAtIso: String? = null,
        limit: Int = 200
    ): List<SupabaseMessageRow> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        val rawMyId = myId.trim()
        val rawPeerId = peerId.trim()
        if (rawMyId.isBlank() || rawPeerId.isBlank()) return@withContext emptyList()
        val cleanMyId = if (isValidUuid(rawMyId)) rawMyId else ensureValidUuidString(rawMyId)
        val cleanPeerId = if (isValidUuid(rawPeerId)) rawPeerId else ensureValidUuidString(rawPeerId)
        val orFilter = "(and(sender_id.eq.$cleanMyId,receiver_id.eq.$cleanPeerId),and(sender_id.eq.$cleanPeerId,receiver_id.eq.$cleanMyId))"
        val createdFilter = sinceCreatedAtIso?.trim()?.takeIf { it.isNotBlank() }?.let { "gt.$it" }
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                val rawBody = service.fetchMessages(
                    orFilter = orFilter,
                    createdAtFilter = createdFilter,
                    order = if (createdFilter != null) "created_at.asc" else "created_at.desc",
                    limit = limit
                ).use { it.string() }
                safeParseMessagesResponse(rawBody)
                    .filter { row ->
                        row.is_deleted != true &&
                            (row.is_scheduled != true || row.sender_id.equals(cleanMyId, ignoreCase = true) || row.sender_id.equals(rawMyId, ignoreCase = true))
                    }
                    .sortedBy { it.created_at.orEmpty() }
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    data class ConversationMessagesPageResult(
        val rawCount: Int,
        val activeMessages: List<SupabaseMessageRow>,
        val deletedMessageIds: Set<String>
    )

    suspend fun fetchMessagesPageForConversation(
        myId: String,
        peerId: String,
        limit: Int = 200,
        offset: Int = 0
    ): Result<ConversationMessagesPageResult> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        val rawMyId = myId.trim()
        val rawPeerId = peerId.trim()
        if (rawMyId.isBlank() || rawPeerId.isBlank()) {
            return@withContext Result.success(ConversationMessagesPageResult(0, emptyList(), emptySet()))
        }
        val cleanMyId = if (isValidUuid(rawMyId)) rawMyId else ensureValidUuidString(rawMyId)
        val cleanPeerId = if (isValidUuid(rawPeerId)) rawPeerId else ensureValidUuidString(rawPeerId)
        val orFilter = "(and(sender_id.eq.$cleanMyId,receiver_id.eq.$cleanPeerId),and(sender_id.eq.$cleanPeerId,receiver_id.eq.$cleanMyId))"
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                val rawBody = service.fetchMessages(
                    orFilter = orFilter,
                    order = "created_at.desc",
                    limit = limit,
                    offset = offset
                ).use { it.string() }
                val parsed = safeParseMessagesResponse(rawBody)
                val deletedIds = parsed.filter { it.is_deleted == true }.map { it.id }.toSet()
                val active = parsed.filter { row ->
                    row.is_deleted != true &&
                        (row.is_scheduled != true || row.sender_id.equals(cleanMyId, ignoreCase = true) || row.sender_id.equals(rawMyId, ignoreCase = true))
                }.sortedBy { it.created_at.orEmpty() }
                ConversationMessagesPageResult(
                    rawCount = parsed.size,
                    activeMessages = active,
                    deletedMessageIds = deletedIds
                )
            }
        } ?: Result.failure(IllegalStateException("Timed out fetching message page"))
    }

    suspend fun fetchAllMessagesForUser(
        userId: String,
        sinceCreatedAtIso: String? = null,
        limit: Int = 60
    ): List<SupabaseMessageRow> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        val rawId = userId.trim()
        if (rawId.isBlank()) return@withContext emptyList()
        val cleanId = if (isValidUuid(rawId)) rawId else ensureValidUuidString(rawId)
        val orFilter = "(sender_id.eq.$cleanId,receiver_id.eq.$cleanId)"
        val createdFilter = sinceCreatedAtIso?.trim()?.takeIf { it.isNotBlank() }?.let { "gt.$it" }
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                val rawBody = service.fetchMessages(
                    orFilter = orFilter,
                    createdAtFilter = createdFilter,
                    order = if (createdFilter != null) "created_at.asc" else "created_at.desc",
                    limit = limit
                ).use { it.string() }
                safeParseMessagesResponse(rawBody)
                    .filter { row ->
                        row.is_deleted != true &&
                            (row.is_scheduled != true || row.sender_id.equals(cleanId, ignoreCase = true) || row.sender_id.equals(rawId, ignoreCase = true))
                    }
                    .sortedBy { it.created_at.orEmpty() }
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    data class PaginatedMessagesChatPage(
        val remoteChats: List<ChatThreadEntity>,
        val latestMessages: List<SupabaseMessageRow>,
        val peerProfiles: Map<String, SupabaseProfileRow>,
        val hasMore: Boolean,
        val unreadTimestampsByPeer: Map<String, List<Long>> = emptyMap()
    )

    suspend fun fetchChatThreadsSummaryOnly(
        offset: Int = 0,
        limit: Int = 20
    ): List<ChatThreadEntity> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        if (missingRemoteTables.contains("chat_threads")) return@withContext emptyList()
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            val rawBody = runCatching {
                service.fetchChatThreads(
                    select = "id,name,pic,last_message,last_message_at,unread_count",
                    order = "last_message_at.desc",
                    limit = limit,
                    offset = offset
                ).use { it.string() }
            }.recoverCatching {
                service.fetchChatThreads(
                    select = "id,name,handle,avatar_res_name,last_message_preview,preview_type,timestamp_text,sort_order,unread_count,is_last_from_me,last_message_status,is_online,is_verified",
                    order = "sort_order.desc",
                    limit = limit,
                    offset = offset
                ).use { it.string() }
            }.getOrNull() ?: return@withTimeoutOrNull emptyList()

            val arr = runCatching { Json.parseToJsonElement(rawBody).jsonArray }.getOrNull()
                ?: return@withTimeoutOrNull emptyList()

            arr.mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val id = obj.optString("id")?.trim().orEmpty()
                if (id.isBlank()) return@mapNotNull null
                val name = obj.optString("name")?.trim().orEmpty().ifBlank { "User" }
                val pic = obj.optString("pic")?.trim()
                    ?: obj.optString("avatar_url")?.trim()
                    ?: obj.optString("avatar_res_name")?.trim()
                    ?: "MC"
                val lastMsg = obj.optString("last_message")?.trim()
                    ?: obj.optString("last_message_preview")?.trim()
                    ?: ""
                val lastMsgAtRaw = obj.optString("last_message_at")?.trim()
                val sortOrderVal = (runCatching { obj["sort_order"]?.jsonPrimitive?.longOrNull }.getOrNull() ?: 0L)
                    .takeIf { it > 0L }
                    ?: parseTimestamptzToMillis(lastMsgAtRaw)
                val timeText = obj.optString("timestamp_text")?.takeIf { it.isNotBlank() }
                    ?: formatMegaChatListTimestamp(sortOrderVal)
                ChatThreadEntity(
                    id = id,
                    name = name,
                    handle = obj.optString("handle")?.takeIf { it.isNotBlank() } ?: "@${name.lowercase(Locale.US).replace(" ", "_")}",
                    avatarResName = pic.ifBlank { "MC" },
                    lastMessagePreview = lastMsg,
                    previewType = obj.optString("preview_type")?.takeIf { it.isNotBlank() } ?: "TEXT",
                    timestampText = timeText,
                    sortOrder = sortOrderVal,
                    unreadCount = if (obj.optBool("is_last_from_me", false)) 0 else obj.optInt("unread_count", 0),
                    isLastFromMe = obj.optBool("is_last_from_me", false),
                    lastMessageStatus = obj.optString("last_message_status")?.takeIf { it.isNotBlank() } ?: "SENT",
                    isOnline = obj.optBool("is_online", false),
                    isVerified = obj.optBool("is_verified", false)
                )
            }
        } ?: emptyList()
    }

    suspend fun fetchProfilesBatch(userIds: List<String>, forceRefresh: Boolean = false): Map<String, SupabaseProfileRow> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyMap()
        val cleanIds = userIds.map { it.trim() }.filter { it.isNotBlank() && isValidUuid(it) }.distinct()
        if (cleanIds.isEmpty()) return@withContext emptyMap()
        val result = LinkedHashMap<String, SupabaseProfileRow>()
        val idsToFetch = if (forceRefresh) {
            cleanIds
        } else {
            cleanIds.filter { id ->
                val cached = inMemoryProfileCache[id]
                if (cached != null) {
                    result[id] = cached
                    false
                } else true
            }
        }
        if (idsToFetch.isEmpty()) return@withContext result
        val fetched = withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                idsToFetch.chunked(40).flatMap { batch ->
                    service.fetchProfilesByIds(
                        idInFilter = "in.(${batch.joinToString(",")})",
                        limit = batch.size
                    )
                }.onEach {
                    cacheProfilePrivacy(it)
                    inMemoryProfileCache[it.id] = it
                }.associateBy { it.id }
            }.getOrDefault(emptyMap())
        } ?: emptyMap()
        result.putAll(fetched)
        result
    }

    internal fun groupMessagesByPeerLatest(
        messages: List<SupabaseMessageRow>,
        myUserId: String
    ): List<Pair<String, SupabaseMessageRow>> {
        val cleanMyId = myUserId.trim()
        if (cleanMyId.isBlank() || messages.isEmpty()) return emptyList()
        val latestByPeer = LinkedHashMap<String, Pair<Long, SupabaseMessageRow>>()
        for (row in messages) {
            if (row.is_deleted == true) continue
            // Pending scheduled messages never appear as the main thread latest message for receivers (or replace normal preview directly here)
            if (row.is_scheduled == true) continue
            val s = row.sender_id?.trim().orEmpty()
            val r = row.receiver_id?.trim().orEmpty()
            val peer = when {
                s.equals(cleanMyId, ignoreCase = true) -> r
                r.equals(cleanMyId, ignoreCase = true) -> s
                else -> ""
            }
            if (peer.isBlank()) continue
            val msgTs = parseTimestamptzToMillis(row.created_at)
            val existing = latestByPeer[peer]
            if (existing == null || msgTs > existing.first) {
                latestByPeer[peer] = msgTs to row
            }
        }
        return latestByPeer.entries
            .sortedByDescending { it.value.first }
            .map { it.key to it.value.second }
    }

    suspend fun fetchPaginatedChatSummariesFromMessages(
        userId: String,
        offset: Int = 0,
        limit: Int = 20
    ): PaginatedMessagesChatPage = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext PaginatedMessagesChatPage(emptyList(), emptyList(), emptyMap(), false)
        val rawId = userId.trim()
        if (rawId.isBlank()) return@withContext PaginatedMessagesChatPage(emptyList(), emptyList(), emptyMap(), false)
        runCatching { ensureValidAccessToken(forceRefresh = false) }
        val cleanId = if (isValidUuid(rawId)) rawId else ensureValidUuidString(rawId)
        val orFilter = "(sender_id.eq.$cleanId,receiver_id.eq.$cleanId)"

        val batchSize = 200
        val maxBatches = 5
        val targetPeerCount = offset + limit + 1
        val collectedRows = ArrayList<SupabaseMessageRow>()
        val seenMessageIds = HashSet<String>()
        val seenPeers = HashSet<String>()
        var reachedEnd = false

        for (batchIndex in 0 until maxBatches) {
            val msgOffset = batchIndex * batchSize
            val batchRows = withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
                try {
                    val rawBody = service.fetchMessages(
                        select = "*",
                        orFilter = orFilter,
                        order = "created_at.desc",
                        limit = batchSize,
                        offset = if (msgOffset > 0) msgOffset else null
                    ).use { it.string() }
                    safeParseMessagesResponse(rawBody)
                } catch (e: retrofit2.HttpException) {
                    if (e.code() == 401 || e.code() == 403) {
                        val refreshed = ensureValidAccessToken(forceRefresh = true)
                        if (!refreshed.isNullOrBlank()) {
                            runCatching {
                                val retryBody = service.fetchMessages(
                                    select = "*",
                                    orFilter = orFilter,
                                    order = "created_at.desc",
                                    limit = batchSize,
                                    offset = if (msgOffset > 0) msgOffset else null
                                ).use { it.string() }
                                safeParseMessagesResponse(retryBody)
                            }.getOrNull()
                        } else {
                            null
                        }
                    } else {
                        Log.w("MEGA_MESSAGES", "fetchMessages HTTP ${e.code()}: ${e.message()}")
                        null
                    }
                } catch (e: Exception) {
                    Log.w("MEGA_MESSAGES", "fetchMessages error: ${e.message}")
                    null
                }
            }

            if (batchRows == null) {
                if (batchIndex == 0) {
                    return@withContext PaginatedMessagesChatPage(emptyList(), emptyList(), emptyMap(), false)
                }
                reachedEnd = true
                break
            }

            for (row in batchRows) {
                if (row.id.isNotBlank() && !seenMessageIds.add(row.id)) continue
                collectedRows.add(row)
                if (row.is_deleted != true && row.is_scheduled != true) {
                    val s = row.sender_id?.trim().orEmpty()
                    val r = row.receiver_id?.trim().orEmpty()
                    val peer = when {
                        s.equals(cleanId, ignoreCase = true) || s.equals(rawId, ignoreCase = true) -> r
                        r.equals(cleanId, ignoreCase = true) || r.equals(rawId, ignoreCase = true) -> s
                        else -> ""
                    }
                    if (peer.isNotBlank()) seenPeers.add(peer)
                }
            }

            if (batchRows.size < batchSize || seenPeers.size >= targetPeerCount) {
                if (batchRows.size < batchSize) reachedEnd = true
                break
            }
        }

        if (collectedRows.isEmpty()) {
            return@withContext PaginatedMessagesChatPage(emptyList(), emptyList(), emptyMap(), false)
        }

        val orderedPeers = groupMessagesByPeerLatest(collectedRows, cleanId)
        val pagedEntries = orderedPeers.drop(offset).take(limit)
        val peerIds = pagedEntries.map { it.first }.filter { it != "self" && !it.equals(cleanId, ignoreCase = true) }
        val profilesMap = fetchProfilesBatch(peerIds)
        val unreadTimestampsMap = HashMap<String, MutableList<Long>>()
        for (row in collectedRows) {
            if (row.is_deleted == true || row.is_scheduled == true) continue
            val s = row.sender_id?.trim().orEmpty()
            val r = row.receiver_id?.trim().orEmpty()
            val isIncoming = r.equals(cleanId, ignoreCase = true) && !s.equals(cleanId, ignoreCase = true)
            val isUnread = row.is_read != true && row.read_at.isNullOrBlank()
            if (isIncoming && isUnread && s.isNotBlank()) {
                val ts = parseTimestamptzToMillis(row.created_at)
                unreadTimestampsMap.getOrPut(s) { mutableListOf() }.add(ts)
            }
        }
        runCatching {
            val unreadBody = withTimeoutOrNull(4_000L) {
                service.fetchMessages(
                    select = "id,sender_id,receiver_id,created_at,is_read,read_at,is_scheduled",
                    orFilter = "(receiver_id.eq.$cleanId)",
                    order = "created_at.desc",
                    limit = 400,
                    offset = null
                ).use { it.string() }
            }
            if (!unreadBody.isNullOrBlank()) {
                val extraRows = safeParseMessagesResponse(unreadBody)
                val seenPerPeerIds = HashSet<String>()
                for (row in extraRows) {
                    if (row.is_deleted == true || row.is_scheduled == true) continue
                    val s = row.sender_id?.trim().orEmpty()
                    val r = row.receiver_id?.trim().orEmpty()
                    val isIncoming = r.equals(cleanId, ignoreCase = true) && !s.equals(cleanId, ignoreCase = true)
                    val isUnread = row.is_read != true && row.read_at.isNullOrBlank()
                    if (isIncoming && isUnread && s.isNotBlank()) {
                        val key = row.id.ifBlank { "${s}_${row.created_at}" }
                        if (seenPerPeerIds.add(key) && collectedRows.none { it.id.isNotBlank() && it.id == row.id }) {
                            val ts = parseTimestamptzToMillis(row.created_at)
                            unreadTimestampsMap.getOrPut(s) { mutableListOf() }.add(ts)
                        }
                    }
                }
            }
        }
        val hasMore = orderedPeers.size > offset + limit || (!reachedEnd && orderedPeers.size >= offset + limit)
        PaginatedMessagesChatPage(
            remoteChats = emptyList(),
            latestMessages = pagedEntries.map { it.second },
            peerProfiles = profilesMap,
            hasMore = hasMore,
            unreadTimestampsByPeer = unreadTimestampsMap
        )
    }

    suspend fun fetchMessageById(messageId: String): SupabaseMessageRow? = withContext(Dispatchers.IO) {
        val cleanMsgId = messageId.trim()
        if (cleanMsgId.isBlank()) return@withContext null
        val anonKey = effectiveAnonKey().ifBlank { return@withContext null }
        val baseUrl = effectiveBaseUrl().trimEnd('/').ifBlank { return@withContext null }
        var activeToken = ensureValidAccessToken(forceRefresh = false)
            ?.takeIf { it.isNotBlank() }
            ?: anonKey
        val encodedId = java.net.URLEncoder.encode(cleanMsgId, "UTF-8")
        val url = "$baseUrl/rest/v1/messages?select=*&id=eq.$encodedId&limit=1"
        withTimeoutOrNull(8_000L) {
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(6000, TimeUnit.MILLISECONDS)
                    .readTimeout(6000, TimeUnit.MILLISECONDS)
                    .build()

                fun buildReq(tok: String): Request = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $tok")
                    .get()
                    .build()

                client.newCall(buildReq(activeToken)).execute().use { resp ->
                    var raw = resp.body?.string().orEmpty()
                    var ok = resp.isSuccessful
                    if (!ok && (resp.code == 401 || resp.code == 403 || raw.contains("jwt", ignoreCase = true))) {
                        val refreshed = ensureValidAccessToken(forceRefresh = true)
                        if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                            activeToken = refreshed
                            client.newCall(buildReq(activeToken)).execute().use { retryResp ->
                                raw = retryResp.body?.string().orEmpty()
                                ok = retryResp.isSuccessful
                            }
                        }
                    }
                    if (!ok) null else safeParseMessagesResponse(raw).firstOrNull()
                }
            }.getOrNull()
        }
    }

    /**
     * Atomically marks a view-once message as opened ONLY where `view_once_opened_at IS NULL`.
     * Returns the updated [SupabaseMessageRow] if this caller won the race, or null if already opened / failed.
     */
    suspend fun markViewOnceOpenedAtomically(
        messageId: String,
        openedBy: String,
        openedAtIso: String
    ): SupabaseMessageRow? = withContext(Dispatchers.IO) {
        val cleanMsgId = messageId.trim()
        val cleanUserId = openedBy.trim()
        if (cleanMsgId.isBlank() || cleanUserId.isBlank()) return@withContext null
        val anonKey = effectiveAnonKey().ifBlank { return@withContext null }
        val baseUrl = effectiveBaseUrl().trimEnd('/').ifBlank { return@withContext null }
        var activeToken = ensureValidAccessToken(forceRefresh = false)
            ?.takeIf { it.isNotBlank() }
            ?: anonKey
        val encodedId = java.net.URLEncoder.encode(cleanMsgId, "UTF-8")
        val url = "$baseUrl/rest/v1/messages?id=eq.$encodedId&view_once_opened_at=is.null&is_view_once=eq.true"
        val payload = JsonObject(
            mapOf(
                "view_once_opened_at" to JsonPrimitive(openedAtIso),
                "view_once_opened_by" to JsonPrimitive(cleanUserId)
            )
        ).toString()

        withTimeoutOrNull(10_000L) {
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(8000, TimeUnit.MILLISECONDS)
                    .writeTimeout(8000, TimeUnit.MILLISECONDS)
                    .readTimeout(8000, TimeUnit.MILLISECONDS)
                    .build()

                fun buildReq(tok: String): Request = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $tok")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .patch(payload.toRequestBody("application/json".toMediaType()))
                    .build()

                client.newCall(buildReq(activeToken)).execute().use { resp ->
                    var code = resp.code
                    var raw = resp.body?.string().orEmpty()
                    var ok = resp.isSuccessful
                    if (!ok && (code == 401 || code == 403 || raw.contains("jwt", ignoreCase = true))) {
                        val refreshed = ensureValidAccessToken(forceRefresh = true)
                        if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                            activeToken = refreshed
                            client.newCall(buildReq(activeToken)).execute().use { retryResp ->
                                code = retryResp.code
                                raw = retryResp.body?.string().orEmpty()
                                ok = retryResp.isSuccessful
                            }
                        }
                    }
                    if (!ok) {
                        Log.w("MEGA_VIEW_ONCE", "markViewOnceOpenedAtomically failed ($code): $raw")
                        return@use null
                    }
                    safeParseMessagesResponse(raw).firstOrNull()
                }
            }.getOrNull()
        }
    }

    /**
     * Permanently clears content and media URLs of an opened view-once message in Supabase.
     */
    suspend fun clearViewOnceContentAndMedia(messageId: String): Boolean = withContext(Dispatchers.IO) {
        val cleanMsgId = messageId.trim()
        if (cleanMsgId.isBlank()) return@withContext false
        val payload = mapOf<String, Any?>(
            "content" to "",
            "media_url" to null,
            "media_urls" to emptyList<String>(),
            "video_url" to null,
            "image_url" to null,
            "thumbnail_url" to null,
            "voice_note_url" to null,
            "voice_note_waveform" to "",
            "provider_file_id" to null,
            "provider_file_ids" to emptyList<String>(),
            "cloudinary_id" to null
        )
        runCatching {
            from("messages").update(payload) {
                filter { eq("id", cleanMsgId) }
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Fetches pending scheduled messages created by [senderId] so the sender's pill & scheduled list stay synced.
     */
    suspend fun fetchPendingScheduledMessagesForSender(senderId: String): List<SupabaseMessageRow> = withContext(Dispatchers.IO) {
        val cleanId = senderId.trim()
        if (cleanId.isBlank()) return@withContext emptyList()
        val anonKey = effectiveAnonKey().ifBlank { return@withContext emptyList() }
        val baseUrl = effectiveBaseUrl().trimEnd('/').ifBlank { return@withContext emptyList() }
        var activeToken = ensureValidAccessToken(forceRefresh = false)
            ?.takeIf { it.isNotBlank() }
            ?: anonKey
        val encodedSender = java.net.URLEncoder.encode(cleanId, "UTF-8")
        val url = "$baseUrl/rest/v1/messages?select=*&sender_id=eq.$encodedSender&is_scheduled=eq.true&is_deleted=neq.true&order=scheduled_for.asc"
        withTimeoutOrNull(10_000L) {
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(8000, TimeUnit.MILLISECONDS)
                    .readTimeout(8000, TimeUnit.MILLISECONDS)
                    .build()

                fun buildReq(tok: String): Request = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $tok")
                    .get()
                    .build()

                client.newCall(buildReq(activeToken)).execute().use { resp ->
                    var raw = resp.body?.string().orEmpty()
                    var ok = resp.isSuccessful
                    if (!ok && (resp.code == 401 || resp.code == 403 || raw.contains("jwt", ignoreCase = true))) {
                        val refreshed = ensureValidAccessToken(forceRefresh = true)
                        if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                            activeToken = refreshed
                            client.newCall(buildReq(activeToken)).execute().use { retryResp ->
                                raw = retryResp.body?.string().orEmpty()
                                ok = retryResp.isSuccessful
                            }
                        }
                    }
                    if (!ok) emptyList() else safeParseMessagesResponse(raw)
                }
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    /**
     * Hard-deletes a pending scheduled message row from Supabase so it will never be released.
     */
    suspend fun deleteScheduledMessageRow(messageId: String): Boolean = withContext(Dispatchers.IO) {
        val cleanMsgId = messageId.trim()
        if (cleanMsgId.isBlank()) return@withContext false
        val anonKey = effectiveAnonKey().ifBlank { return@withContext false }
        val baseUrl = effectiveBaseUrl().trimEnd('/').ifBlank { return@withContext false }
        var activeToken = ensureValidAccessToken(forceRefresh = false)
            ?.takeIf { it.isNotBlank() }
            ?: anonKey
        val encodedId = java.net.URLEncoder.encode(cleanMsgId, "UTF-8")
        val url = "$baseUrl/rest/v1/messages?id=eq.$encodedId&is_scheduled=eq.true"
        withTimeoutOrNull(10_000L) {
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(8000, TimeUnit.MILLISECONDS)
                    .readTimeout(8000, TimeUnit.MILLISECONDS)
                    .build()

                fun buildReq(tok: String): Request = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $tok")
                    .delete()
                    .build()

                client.newCall(buildReq(activeToken)).execute().use { resp ->
                    if (!resp.isSuccessful && (resp.code == 401 || resp.code == 403)) {
                        val refreshed = ensureValidAccessToken(forceRefresh = true)
                        if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                            activeToken = refreshed
                            client.newCall(buildReq(activeToken)).execute().use { retryResp ->
                                return@use retryResp.isSuccessful
                            }
                        }
                    }
                    resp.isSuccessful
                }
            }.getOrDefault(false)
        } ?: false
    }

    suspend fun fetchChatFoldersForUser(userId: String): Pair<List<String>, Map<String, String>>? = withContext(Dispatchers.IO) {
        val cleanId = userId.trim()
        if (cleanId.isBlank() || !isValidUuid(cleanId) || missingRemoteTables.contains("chat_folders")) {
            return@withContext null
        }
        withTimeoutOrNull(4_500L) {
            runCatching {
                val rows = from("chat_folders").select("*") {
                    filter { eq("user_id", cleanId) }
                }.decodeList<JsonObject>()
                val row = rows.firstOrNull() ?: return@runCatching null
                val foldersRaw = row["folders_json"]?.jsonPrimitive?.contentOrNull
                    ?: row["folders"]?.jsonPrimitive?.contentOrNull
                    ?: ""
                val assignmentsRaw = row["assignments_json"]?.jsonPrimitive?.contentOrNull
                    ?: row["assignments"]?.jsonPrimitive?.contentOrNull
                    ?: ""
                val folders = runCatching {
                    val arr = org.json.JSONArray(foldersRaw)
                    buildList {
                        for (i in 0 until arr.length()) {
                            arr.optString(i).trim().takeIf { it.isNotBlank() }?.let { add(it) }
                        }
                    }
                }.getOrDefault(emptyList())
                val assignments = runCatching {
                    val obj = org.json.JSONObject(assignmentsRaw)
                    buildMap {
                        val keys = obj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = obj.optString(k).trim()
                            if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                        }
                    }
                }.getOrDefault(emptyMap())
                folders to assignments
            }.onFailure { err ->
                if (err.message?.contains("404") == true || err.message?.contains("PGRST205") == true) {
                    missingRemoteTables.add("chat_folders")
                }
            }.getOrNull()
        }
    }

    suspend fun upsertChatFoldersForUser(
        userId: String,
        folders: List<String>,
        assignments: Map<String, String>
    ) = withContext(Dispatchers.IO) {
        val cleanId = userId.trim()
        if (cleanId.isBlank() || !isValidUuid(cleanId) || missingRemoteTables.contains("chat_folders")) {
            return@withContext
        }
        runCatching {
            val foldersJson = org.json.JSONArray(folders.distinct()).toString()
            val assignmentsJson = org.json.JSONObject(assignments).toString()
            val payload = mapOf(
                "user_id" to cleanId,
                "folders_json" to foldersJson,
                "assignments_json" to assignmentsJson,
                "updated_at" to java.time.Instant.now().toString()
            )
            val ok = from("chat_folders").upsert(payload, onConflict = "user_id")
            if (!ok) {
                from("chat_folders").insert(payload)
            }
        }.onFailure { err ->
            if (err.message?.contains("404") == true || err.message?.contains("PGRST205") == true) {
                missingRemoteTables.add("chat_folders")
            }
        }
    }

    suspend fun fetchAiChatsForUser(userId: String): List<SupabaseAiChatRow> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        val cleanId = userId.trim()
        if (cleanId.isBlank()) return@withContext emptyList()
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.fetchAiChats(
                    userIdFilter = "eq.$cleanId",
                    order = "created_at.asc",
                    limit = 1000
                )
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    suspend fun fetchAiChatsForConversation(userId: String, chatId: String): List<SupabaseAiChatRow> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        val cleanUserId = userId.trim()
        val cleanChatId = chatId.trim()
        if (cleanUserId.isBlank() || cleanChatId.isBlank()) return@withContext emptyList()
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.fetchAiChatsForChat(
                    userIdFilter = "eq.$cleanUserId",
                    chatIdFilter = "eq.$cleanChatId",
                    order = "created_at.asc",
                    limit = 150
                )
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    suspend fun fetchPostsPageForWave(
        waveId: String,
        limit: Int = 200,
        offset: Int = 0
    ): Result<List<JsonObject>> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.fetchPostsForWave(
                    waveId = "eq.$waveId",
                    order = "created_at.desc",
                    limit = limit,
                    offset = offset
                )
            }
        } ?: Result.failure(IllegalStateException("Timed out fetching wave posts page"))
    }

    suspend fun fetchWavePostByIdRaw(
        postId: String
    ): Result<JsonObject?> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.fetchWavePostByIdRaw(postId = "eq.$postId").firstOrNull()
            }
        } ?: Result.failure(IllegalStateException("Timed out fetching wave post"))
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

                    val photoUrl = json["photo_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    val videoUrl = json["video_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    val voiceNoteUrl = json["voice_note_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    val videoNoteUrl = json["video_note_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    val audioUrl = json["audio_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    val parsedMediaUrls = buildList {
                        json["media_urls"]?.let { el ->
                            when (el) {
                                is kotlinx.serialization.json.JsonArray -> el.forEach { item ->
                                    (item as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
                                }
                                is kotlinx.serialization.json.JsonPrimitive -> el.contentOrNull.orEmpty()
                                    .removePrefix("[").removeSuffix("]")
                                    .split(",")
                                    .map { it.trim().trim('"') }
                                    .filter { it.isNotBlank() }
                                    .forEach { add(it) }
                                else -> Unit
                            }
                        }
                        photoUrl?.let { add(it) }
                        videoUrl?.let { add(it) }
                        voiceNoteUrl?.let { add(it) }
                        videoNoteUrl?.let { add(it) }
                        audioUrl?.let { add(it) }
                        json["media_url"]?.jsonPrimitive?.contentOrNull
                            ?.split(",")
                            ?.map { it.trim() }
                            ?.filter { it.isNotBlank() }
                            ?.forEach { add(it) }
                    }.distinct()
                    val combinedMediaUrlsCsv = parsedMediaUrls.joinToString(",")
                    val primaryMediaUrl = combinedMediaUrlsCsv.ifBlank {
                        json["media_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    }
                    val parsedCloudIds = buildList {
                        json["cloudinary_public_id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
                        json["cloudinary_public_ids"]?.let { el ->
                            when (el) {
                                is kotlinx.serialization.json.JsonArray -> el.forEach { item ->
                                    (item as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
                                }
                                is kotlinx.serialization.json.JsonPrimitive -> el.contentOrNull.orEmpty()
                                    .removePrefix("[").removeSuffix("]")
                                    .split(",")
                                    .map { it.trim().trim('"') }
                                    .filter { it.isNotBlank() }
                                    .forEach { add(it) }
                                else -> Unit
                            }
                        }
                    }.distinct()
                    val waveformRaw = json["waveform_data"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        ?: json["voice_note_waveform"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        ?: ""
                    val durationSec = json["duration_seconds"]?.jsonPrimitive?.intOrNull ?: 0
                    val thumbUrl = json["thumbnail_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }

                    UpdatePostEntity(
                        id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
                        authorName = profile?.get("full_name")?.jsonPrimitive?.contentOrNull ?: "Admin",
                        authorHandle = profile?.get("username")?.jsonPrimitive?.contentOrNull ?: "@admin",
                        authorAvatarResName = profile?.get("avatar_url")?.jsonPrimitive?.contentOrNull ?: "MC",
                        location = "Wave Room",
                        timeAgo = formattedExactTime,
                        contentText = json["content"]?.jsonPrimitive?.contentOrNull ?: "",
                        imageResName = primaryMediaUrl,
                        likesCount = 0,
                        commentsCount = 0,
                        isLiked = false,
                        aiSummaryOrTranslation = waveformRaw,
                        isVerified = profile?.get("is_verified")?.jsonPrimitive?.booleanOrNull ?: false,
                        channelId = json["wave_id"]?.jsonPrimitive?.contentOrNull ?: waveId,
                        adminId = json["admin_id"]?.jsonPrimitive?.contentOrNull ?: "",
                        createdAt = rawCreatedAt ?: "",
                        deliveredAt = json["delivered_at"]?.jsonPrimitive?.contentOrNull,
                        updatedAt = json["updated_at"]?.jsonPrimitive?.contentOrNull,
                        shareLinkId = json["share_link_id"]?.jsonPrimitive?.contentOrNull,
                        mediaUrl = primaryMediaUrl.ifBlank { null },
                        mediaType = json["media_type"]?.jsonPrimitive?.contentOrNull ?: "NONE",
                        mediaTitle = json["media_title"]?.jsonPrimitive?.contentOrNull ?: "",
                        mediaSubtitle = json["media_subtitle"]?.jsonPrimitive?.contentOrNull ?: "",
                        duration = durationSec,
                        isDeleted = json["is_deleted"]?.jsonPrimitive?.booleanOrNull == true,
                        thumbnailUrl = thumbUrl,
                        photoUrl = photoUrl,
                        videoUrl = videoUrl,
                        voiceNoteUrl = voiceNoteUrl,
                        videoNoteUrl = videoNoteUrl,
                        audioUrl = audioUrl,
                        mediaUrlsCsv = combinedMediaUrlsCsv.ifBlank { null },
                        cloudinaryPublicId = parsedCloudIds.firstOrNull(),
                        cloudinaryPublicIdsCsv = parsedCloudIds.joinToString(",").ifBlank { null },
                        mediaProvider = json["media_provider"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                        providerFileId = json["provider_file_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                        providerFileIdsCsv = buildList {
                            json["provider_file_id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
                            json["provider_file_ids"]?.let { el ->
                                when (el) {
                                    is kotlinx.serialization.json.JsonArray -> el.forEach { item ->
                                        (item as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
                                    }
                                    is kotlinx.serialization.json.JsonPrimitive -> el.contentOrNull.orEmpty()
                                        .removePrefix("[").removeSuffix("]")
                                        .split(",")
                                        .map { it.trim().trim('"') }
                                        .filter { it.isNotBlank() }
                                        .forEach { add(it) }
                                    else -> Unit
                                }
                            }
                        }.distinct().joinToString(",").ifBlank { null },
                        waveformData = waveformRaw.ifBlank { null }
                    )
                }.filterNot { it.isDeleted }
                if (mappedPosts.isNotEmpty()) {
                    dao.insertUpdatePosts(mappedPosts)
                }
            }
        }
    }

    suspend fun fetchComments(postId: String? = null, limit: Int = 300): List<JsonObject> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            val formattedPostId = if (postId != null) "eq.$postId" else null
            runCatching {
                service.fetchComments(postId = formattedPostId, limit = limit)
            }.recoverCatching {
                service.fetchComments(postId = formattedPostId, select = SupabasePostgrestApi.COMMENT_COLUMNS, limit = limit)
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    suspend fun fetchCommentLikes(commentIds: List<String>): List<JsonObject> = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext emptyList()
        val validIds = commentIds
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { if (isValidUuid(it)) it else ensureValidUuidString(it) }
            .distinct()
        if (validIds.isEmpty()) return@withContext emptyList()
        val allRows = mutableListOf<JsonObject>()
        validIds.chunked(50).forEach { chunk ->
            runCatching {
                val rows = from("comment_likes")
                    .select("id,comment_id,user_id,created_at") {
                        filter {
                            inList("comment_id", chunk)
                        }
                        limit(2000)
                    }
                    .decodeList<JsonObject>()
                allRows.addAll(rows)
            }.onFailure { e ->
                Log.w("MEGA_COMMENTS", "fetchCommentLikes failed for chunk: ${e.message}")
            }
        }
        allRows
    }

    suspend fun setCommentLikeRemote(
        commentId: String,
        userId: String,
        like: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        val cleanCommentId = commentId.trim()
        val cleanUserId = userId.trim()
        if (cleanCommentId.isBlank() || cleanUserId.isBlank()) return@withContext false
        val validCommentId = if (isValidUuid(cleanCommentId)) cleanCommentId else ensureValidUuidString(cleanCommentId)
        val validUserId = if (isValidUuid(cleanUserId)) cleanUserId else ensureValidUuidString(cleanUserId)

        val baseUrl = Supabase.supabaseUrl.trimEnd('/')
        val anonKey = Supabase.supabaseKey
        ensureValidAccessToken(forceRefresh = false)
        var activeToken = currentAccessToken ?: anonKey
        val client = OkHttpClient.Builder()
            .connectTimeout(10000, TimeUnit.MILLISECONDS)
            .writeTimeout(10000, TimeUnit.MILLISECONDS)
            .readTimeout(10000, TimeUnit.MILLISECONDS)
            .build()

        if (like) {
            val alreadyLiked = runCatching {
                val existing = from("comment_likes").select("id") {
                    filter {
                        eq("comment_id", validCommentId)
                        eq("user_id", validUserId)
                    }
                    limit(1)
                }.decodeList<JsonObject>()
                existing.isNotEmpty()
            }.getOrDefault(false)
            if (alreadyLiked) return@withContext true
        }

        fun buildRequest(token: String): Request {
            return if (like) {
                val payload = buildJsonObject {
                    put("id", JsonPrimitive(java.util.UUID.randomUUID().toString()))
                    put("comment_id", JsonPrimitive(validCommentId))
                    put("user_id", JsonPrimitive(validUserId))
                }.toString()
                Request.Builder()
                    .url("$baseUrl/rest/v1/comment_likes")
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=minimal")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            } else {
                val encodedComment = URLEncoder.encode(validCommentId, "UTF-8")
                val encodedUser = URLEncoder.encode(validUserId, "UTF-8")
                Request.Builder()
                    .url("$baseUrl/rest/v1/comment_likes?comment_id=eq.$encodedComment&user_id=eq.$encodedUser")
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=minimal")
                    .delete()
                    .build()
            }
        }

        return@withContext runCatching {
            client.newCall(buildRequest(activeToken)).execute().use { resp ->
                var ok = resp.isSuccessful
                var code = resp.code
                var errBody = if (!ok) resp.body?.string() else null
                if (!ok && (code == 401 || code == 403 || errBody?.contains("jwt", ignoreCase = true) == true)) {
                    val refreshed = ensureValidAccessToken(forceRefresh = true)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        activeToken = refreshed
                        client.newCall(buildRequest(activeToken)).execute().use { retryResp ->
                            ok = retryResp.isSuccessful
                            code = retryResp.code
                            errBody = if (!ok) retryResp.body?.string() else null
                        }
                    }
                }
                if (like && !ok && (code == 409 || errBody?.contains("duplicate", ignoreCase = true) == true || errBody?.contains("23505") == true)) {
                    ok = true
                }
                if (!ok) {
                    Log.e("MEGA_COMMENTS", "comment_likes ${if (like) "INSERT" else "DELETE"} failed ($code): $errBody")
                }
                ok
            }
        }.onFailure { e ->
            Log.e("MEGA_COMMENTS", "comment_likes ${if (like) "INSERT" else "DELETE"} exception: ${e.message}", e)
        }.getOrDefault(false)
    }

    fun isTypingRowFresh(updatedAt: String?, nowMs: Long = System.currentTimeMillis()): Boolean {
        val raw = updatedAt?.trim().orEmpty()
        if (raw.isBlank()) return false
        val updatedMs = parseTimestamptzToMillis(raw)
        if (updatedMs <= 0L) return false
        return (nowMs - updatedMs) <= 5_000L
    }

    fun resolveTypingDisplayText(
        rows: List<SupabaseTypingRow>,
        currentUserId: String,
        authUid: String? = auth.currentUserOrNull()?.id,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        val peerFreshRows = rows.filter { row ->
            row.user_id.isNotBlank() &&
                row.user_id != currentUserId &&
                row.user_id != authUid &&
                row.user_id != "acc_primary" &&
                !row.user_id.startsWith("acc_") &&
                (authUid == null || !row.user_id.equals(authUid, true)) &&
                isTypingRowFresh(row.updated_at, nowMs)
        }
        return when {
            peerFreshRows.any { it.is_video_noting } -> "is video noting..."
            peerFreshRows.any { it.is_voice_noting } -> "is voice noting..."
            peerFreshRows.any { it.is_typing } -> "is typing..."
            else -> null
        }
    }

    suspend fun updateRemoteTypingAndVoiceStatus(
        chatId: String,
        userId: String,
        isTyping: Boolean,
        isVoiceNoting: Boolean,
        isVideoNoting: Boolean = false
    ) = withContext(Dispatchers.IO) {
        if (chatId.isBlank() || userId.isBlank()) return@withContext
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
            "is_typing" to if (isVoiceNoting || isVideoNoting) false else isTyping,
            "is_voice_noting" to if (isVideoNoting) false else isVoiceNoting,
            "is_video_noting" to isVideoNoting,
            "updated_at" to nowIso
        )
        runCatching {
            from("typing_status").upsert(payload)
        }.onFailure { e ->
            val msg = e.message.orEmpty()
            if (msg.contains("PGRST205") || msg.contains("404")) {
                missingRemoteTables.add("typing_status")
            }
        }
    }

    suspend fun updateRemoteTyping(chatId: String, userId: String, isTyping: Boolean) {
        updateRemoteTypingAndVoiceStatus(
            chatId = chatId,
            userId = userId,
            isTyping = isTyping,
            isVoiceNoting = false,
            isVideoNoting = false
        )
    }

    suspend fun fetchRemoteChatStatusText(chatId: String, currentUserId: String): String? = withContext(Dispatchers.IO) {
        if (missingRemoteTables.contains("typing_status")) return@withContext null
        val service = api ?: return@withContext null
        val authUid = auth.currentUserOrNull()?.id
        withTimeoutOrNull(2500L) {
            runCatching {
                val list = service.fetchTypingStatus("eq.$chatId")
                resolveTypingDisplayText(list, currentUserId, authUid)
            }.getOrElse { e ->
                val msg = e.message.orEmpty()
                if (msg.contains("404") || msg.contains("PGRST205")) {
                    missingRemoteTables.add("typing_status")
                }
                null
            }
        }
    }

    suspend fun fetchAllRecentRemoteTypingStatuses(currentUserId: String): Map<String, String> = withContext(Dispatchers.IO) {
        if (missingRemoteTables.contains("typing_status")) return@withContext emptyMap()
        val service = api ?: return@withContext emptyMap()
        val authUid = auth.currentUserOrNull()?.id
        val sinceIso = try {
            java.time.Instant.now().minusSeconds(10).toString()
        } catch (_: Exception) {
            null
        }
        withTimeoutOrNull(2500L) {
            runCatching {
                val rows = service.fetchAllRecentTypingStatus(
                    updatedAtFilter = sinceIso?.let { "gte.$it" }
                )
                val nowMs = System.currentTimeMillis()
                rows.groupBy { it.chat_id }
                    .mapNotNull { (cId, chatRows) ->
                        if (cId.isBlank()) return@mapNotNull null
                        val status = resolveTypingDisplayText(chatRows, currentUserId, authUid, nowMs)
                        if (status != null) cId to status else null
                    }
                    .toMap()
            }.getOrElse { e ->
                val msg = e.message.orEmpty()
                if (msg.contains("404") || msg.contains("PGRST205")) {
                    missingRemoteTables.add("typing_status")
                }
                emptyMap()
            }
        } ?: emptyMap()
    }

    suspend fun fetchRemoteTyping(chatId: String, currentUserId: String): Boolean {
        return fetchRemoteChatStatusText(chatId, currentUserId) != null
    }

    data class MentionProfileRow(
        val id: String = "",
        val fullName: String = "",
        val username: String = "",
        val avatarUrl: String = "",
        val isVerified: Boolean = false
    )

    suspend fun searchProfilesForMention(query: String, limit: Int = 10): List<MentionProfileRow> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim().removePrefix("@")
        runCatching {
            val rows = from("profiles").select("id,full_name,username,avatar_url,is_verified,is_official,is_deleted") {
                filter {
                    notTrue("is_deleted")
                    if (cleanQuery.isNotBlank()) {
                        or {
                            ilike("username", "%$cleanQuery%")
                            ilike("full_name", "%$cleanQuery%")
                        }
                    }
                }
                limit(limit)
            }.decodeList<JsonObject>()
            rows.mapNotNull { row ->
                if (row["is_deleted"]?.jsonPrimitive?.booleanOrNull == true) return@mapNotNull null
                val isOfficialFlag = row["is_official"]?.jsonPrimitive?.booleanOrNull == true
                val id = row["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val rawUsername = row["username"]?.jsonPrimitive?.contentOrNull?.trim()?.removePrefix("@").orEmpty()
                if (isOfficialFlag || OfficialChannelApi.isOfficialUsername(rawUsername)) return@mapNotNull null
                if (id.isBlank() || rawUsername.isBlank()) return@mapNotNull null
                val fullName = row["full_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { rawUsername }
                val avatarUrl = row["avatar_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val verified = row["is_verified"]?.jsonPrimitive?.booleanOrNull ?: false
                MentionProfileRow(
                    id = id,
                    fullName = fullName,
                    username = rawUsername,
                    avatarUrl = avatarUrl,
                    isVerified = verified
                )
            }.distinctBy { it.username.lowercase() }.take(limit)
        }.getOrDefault(emptyList())
    }

    suspend fun fetchProfiles(): List<SupabaseProfileRow> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.fetchProfiles()
                    .filterNot { it.is_deleted == true || it.is_official == true || OfficialChannelApi.isOfficialUsername(it.username) }
                    .onEach { cacheProfilePrivacy(it) }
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
                notDeleted = null,
                limit = 1
            )
            val firstEmail = byUsername.firstOrNull()?.email?.trim()
            if (!firstEmail.isNullOrBlank()) {
                Log.d("MEGA_LOGIN", "Found email by username ($cleanInput): $firstEmail")
                println("Found email: $firstEmail")
                return@withContext firstEmail
            }
        }

        // Try username variant (with or without @)
        if (handleWithoutAt != cleanInput) {
            runCatching {
                val byUsernameNoAt = service.findProfileByUsername(
                    usernameQuery = "ilike.$handleWithoutAt",
                    select = "email,username,full_name,id",
                    notDeleted = null,
                    limit = 1
                )
                val firstEmail = byUsernameNoAt.firstOrNull()?.email?.trim()
                if (!firstEmail.isNullOrBlank()) {
                    Log.d("MEGA_LOGIN", "Found email by username ($handleWithoutAt): $firstEmail")
                    println("Found email: $firstEmail")
                    return@withContext firstEmail
                }
            }
        } else {
            runCatching {
                val byUsernameWithAt = service.findProfileByUsername(
                    usernameQuery = "ilike.$handleWithAt",
                    select = "email,username,full_name,id",
                    notDeleted = null,
                    limit = 1
                )
                val firstEmail = byUsernameWithAt.firstOrNull()?.email?.trim()
                if (!firstEmail.isNullOrBlank()) {
                    Log.d("MEGA_LOGIN", "Found email by username ($handleWithAt): $firstEmail")
                    println("Found email: $firstEmail")
                    return@withContext firstEmail
                }
            }
        }

        // 2. Try full name (Display name) with ilike
        runCatching {
            val byFullName = service.findProfileByFullName(
                fullNameQuery = "ilike.$cleanInput",
                select = "email,username,full_name,id",
                notDeleted = null,
                limit = 1
            )
            val firstEmail = byFullName.firstOrNull()?.email?.trim()
            if (!firstEmail.isNullOrBlank()) {
                Log.d("MEGA_LOGIN", "Found email by display name ($cleanInput): $firstEmail")
                println("Found email: $firstEmail")
                return@withContext firstEmail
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

        val fallbackEmail = matchedProfile?.email?.trim()
        if (!fallbackEmail.isNullOrBlank()) {
            Log.d("MEGA_LOGIN", "Found email from profiles list: $fallbackEmail")
            println("Found email: $fallbackEmail")
            return@withContext fallbackEmail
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
            val user = auth.signInWithPassword(email.trim(), password)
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
    var lastSignedInUser: SupabaseAuthUser? = null

    val auth = AuthClient()
    val storage = StorageClient()

    fun from(table: String): PostgrestTableClient = PostgrestTableClient(table)

    fun channel(topic: String): SupabaseChannel {
        return SupabaseChannel(topic)
    }

    const val VAPID_PUBLIC = "BBP6K6o3pQ6-YV6v9q8A3P7P6Z5R6S6T6U6V6W6X6Y6Z6A6B6C6D6E6F6G6H6I6J6K6L6M6N6O6P6Q6R6S6T6U6V6W6X6Y6Z"

    fun isValidUuid(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return false
        return try {
            java.util.UUID.fromString(trimmed)
            true
        } catch (_: Exception) {
            false
        }
    }

    internal fun sanitizeUuidColumnValue(table: String, column: String, value: String): String {
        val uuidCols = when (table) {
            "profiles" -> setOf("id", "share_link_id")
            "messages" -> setOf("id", "sender_id", "receiver_id", "share_link_id")
            "stories" -> setOf("user_id")
            "story_mentions" -> setOf("story_id", "mentioned_user_id")
            "story_views" -> setOf("story_id", "viewer_id")
            "story_likes" -> setOf("story_id", "user_id")
            "comments" -> setOf("id", "user_id", "share_link_id")
            "comment_likes" -> setOf("id", "user_id", "comment_id")
            "posts" -> setOf("user_id", "author_id")
            "post_likes" -> setOf("user_id")
            "message_reactions" -> setOf("user_id")
            "follows" -> setOf("follower_id", "following_id")
            "push_subscriptions" -> setOf("user_id")
            "profiles_waves" -> setOf("id", "admin_id", "last_post_by_id", "share_link_id")
            "wave_notification_settings" -> setOf("user_id", "wave_id")
            "wave_follows" -> setOf("user_id", "wave_id")
            "waves" -> setOf("admin_id", "share_link_id")
            "calls" -> setOf("id", "caller_id", "receiver_id")
            "live_streams" -> setOf("id", "host_id")
            "live_comments" -> setOf("id", "live_id", "user_id")
            "live_hearts" -> setOf("id", "live_id", "user_id")
            else -> emptySet()
        }
        val trimmed = value.trim()
        return if (column in uuidCols && trimmed.isNotBlank() && !isValidUuid(trimmed)) {
            ensureValidUuidString(trimmed)
        } else {
            value
        }
    }

    fun ensureValidUuidString(input: String): String {
        if (input.isBlank()) return java.util.UUID.randomUUID().toString()
        return try {
            java.util.UUID.fromString(input)
            input
        } catch (_: Exception) {
            java.util.UUID.nameUUIDFromBytes(input.toByteArray()).toString()
        }
    }

    fun isRealFcmTokenWithReason(token: String?): Pair<Boolean, String> {
        val t = token?.trim().orEmpty()
        if (t.isBlank()) return false to "blank"
        if (t.length < 100) return false to "length < 100 (got ${t.length})"
        if (!t.contains(':')) return false to "missing ':'"
        if (!t.contains("APA91b")) return false to "missing 'APA91b'"
        val lower = t.lowercase(Locale.US)
        val forbidden = listOf(" ", "\"", "'", "{", "}", "[", "]", "null", "undefined", "test", "placeholder")
        val hit = forbidden.firstOrNull { lower.contains(it) }
        if (hit != null) {
            return false to "contains forbidden token/placeholder '$hit'"
        }
        return true to "valid"
    }

    fun isRealFcmToken(token: String?): Boolean = isRealFcmTokenWithReason(token).first

    internal fun ensureFirebaseAppInitialized(context: android.content.Context?): Pair<Boolean, String> {
        val ctx = context?.applicationContext ?: appContextRef
        if (ctx == null) {
            val msg = "no_context"
            Log.e("PUSH_REG", "FirebaseApp init failed: $msg")
            return false to msg
        }
        return try {
            val apps = com.google.firebase.FirebaseApp.getApps(ctx)
            if (apps.isEmpty()) {
                val app = com.google.firebase.FirebaseApp.initializeApp(ctx)
                if (app != null) {
                    Log.i("PUSH_REG", "FirebaseApp init: initialized_now")
                    true to "initialized_now"
                } else {
                    val res = ctx.resources
                    val readerPkg = runCatching {
                        res.getResourcePackageName(com.google.android.gms.common.R.string.common_google_play_services_unknown_issue)
                    }.getOrNull().orEmpty()
                    val appPkg = ctx.packageName
                    val hasAppId = res.getIdentifier("google_app_id", "string", readerPkg) != 0 ||
                        res.getIdentifier("google_app_id", "string", appPkg) != 0
                    val hasSenderId = res.getIdentifier("gcm_defaultSenderId", "string", readerPkg) != 0 ||
                        res.getIdentifier("gcm_defaultSenderId", "string", appPkg) != 0
                    val hasApiKey = res.getIdentifier("google_api_key", "string", readerPkg) != 0 ||
                        res.getIdentifier("google_api_key", "string", appPkg) != 0
                    val hasProjectId = res.getIdentifier("project_id", "string", readerPkg) != 0 ||
                        res.getIdentifier("project_id", "string", appPkg) != 0
                    Log.e(
                        "PUSH_REG",
                        "FirebaseApp init: config_resources_missing (pkg=$appPkg readerPkg=$readerPkg google_app_id=$hasAppId gcm_defaultSenderId=$hasSenderId google_api_key=$hasApiKey project_id=$hasProjectId)"
                    )
                    false to "config_resources_missing"
                }
            } else {
                Log.i("PUSH_REG", "FirebaseApp init: already_initialized (apps=${apps.size})")
                true to "already_initialized"
            }
        } catch (t: Throwable) {
            val msg = "${t::class.java.simpleName}: ${t.message ?: "init failed"}"
            Log.e("PUSH_REG", "FirebaseApp init failed ($msg)", t)
            false to msg
        }
    }

    fun buildPushSubscriptionPayload(
        userId: String,
        token: String,
        deviceId: String? = null
    ): Map<String, Any?> = buildMap {
        put("user_id", userId)
        put("fcm_token", token)
        put("device_type", "android")
        if (!deviceId.isNullOrBlank()) {
            put("device_id", deviceId)
        }
    }

    private fun isTransientFcmFetchError(error: Throwable?): Boolean {
        if (error == null) return false
        val msg = error.message.orEmpty()
        return error is java.io.IOException ||
            error is java.util.concurrent.TimeoutException ||
            msg.contains("FCM Registration failed", ignoreCase = true) ||
            msg.contains("SERVICE_NOT_AVAILABLE", ignoreCase = true) ||
            msg.contains("INTERNAL_SERVER_ERROR", ignoreCase = true) ||
            msg.contains("TOO_MANY_REGISTRATIONS", ignoreCase = true) ||
            msg.contains("TIMEOUT", ignoreCase = true) ||
            msg.contains("Play Services unavailable", ignoreCase = true)
    }

    internal suspend fun fetchFcmTokenWithRetry(
        context: android.content.Context? = appContextRef,
        maxAttempts: Int = 1,
        timeoutMs: Long = 15_000L
    ): Result<String> {
        val (fbReady, fbStatus) = ensureFirebaseAppInitialized(context)
        if (!fbReady) {
            return Result.failure(IllegalStateException("FirebaseApp not initialized ($fbStatus)"))
        }
        val checkCtx = context?.applicationContext ?: appContextRef
        if (checkCtx != null) {
            val gmsStatus = runCatching {
                com.google.android.gms.common.GoogleApiAvailability.getInstance()
                    .isGooglePlayServicesAvailable(checkCtx)
            }.getOrNull()
            if (gmsStatus != null && gmsStatus != com.google.android.gms.common.ConnectionResult.SUCCESS) {
                val statusName = runCatching {
                    com.google.android.gms.common.GoogleApiAvailability.getInstance().getErrorString(gmsStatus)
                }.getOrDefault("code=$gmsStatus")
                val msg = "Google Play Services unavailable ($statusName)"
                Log.w("PUSH_REG", "Skipping FCM token fetch: $msg")
                return Result.failure(java.io.IOException(msg))
            }
        }
        var lastError: Throwable? = null
        for (attempt in 1..maxAttempts) {
            val result = withTimeoutOrNull(timeoutMs) {
                kotlin.coroutines.suspendCoroutine<Result<String>> { cont ->
                    try {
                        com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                            .addOnCompleteListener { task ->
                                val value = if (task.isSuccessful) task.result?.trim().orEmpty() else ""
                                if (task.isSuccessful && value.isNotBlank()) {
                                    cont.resumeWith(Result.success(Result.success(value)))
                                } else {
                                    val ex = task.exception
                                        ?: RuntimeException("FirebaseMessaging returned empty token (isSuccessful=${task.isSuccessful})")
                                    cont.resumeWith(Result.success(Result.failure(ex)))
                                }
                            }
                    } catch (t: Throwable) {
                        cont.resumeWith(Result.success(Result.failure(t)))
                    }
                }
            } ?: java.util.concurrent.TimeoutException("Token fetch timed out after ${timeoutMs / 1000}s (attempt $attempt)").let {
                Result.failure<String>(it)
            }

            val token = result.getOrNull()
            if (!token.isNullOrBlank()) {
                return Result.success(token)
            }
            lastError = result.exceptionOrNull() ?: RuntimeException("Empty FCM token (attempt $attempt)")
            val causeNote = lastError.cause?.let { " cause=${it::class.java.simpleName}:${it.message}" }.orEmpty()
            if (isTransientFcmFetchError(lastError)) {
                Log.w(
                    "PUSH_REG",
                    "FirebaseMessaging.token transient failure on attempt $attempt/$maxAttempts (${lastError::class.java.simpleName}): ${lastError.message}$causeNote"
                )
            } else {
                Log.e(
                    "PUSH_REG",
                    "FirebaseMessaging.token failed on attempt $attempt/$maxAttempts (${lastError::class.java.simpleName}): ${lastError.message}$causeNote",
                    lastError
                )
            }
            if (attempt < maxAttempts) {
                kotlinx.coroutines.delay(if (attempt == 1) 600L else 1500L)
            }
        }
        return Result.failure(lastError ?: RuntimeException("Unable to obtain FCM token"))
    }

    fun launchPushTokenRegistration(
        context: android.content.Context? = null,
        overrideUserId: String? = null,
        source: String = "unspecified",
        force: Boolean = false
    ): kotlinx.coroutines.Job = pushRegistrationScope.launch {
        registerPushTokenForCurrentUser(
            context = context?.applicationContext ?: appContextRef,
            overrideUserId = overrideUserId,
            source = source,
            force = force
        )
    }

    fun registerPushTokenOnAppResumeIfSessionExists(context: android.content.Context?) {
        val appCtx = context?.applicationContext ?: appContextRef ?: return
        pushRegistrationScope.launch {
            initSessionContext(appCtx)
            val uid = auth.currentSessionOrNull()?.user?.id?.trim()?.takeIf { it.isNotBlank() }
                ?: auth.currentUserOrNull()?.id?.trim()?.takeIf { it.isNotBlank() }
                ?: lastSignedInUser?.id?.trim()?.takeIf { it.isNotBlank() }
                ?: EncryptedPrefs(appCtx).get("current_uid")?.trim()?.takeIf { it.isNotBlank() }
                ?: extractJwtSub(currentAccessToken)?.trim()?.takeIf { it.isNotBlank() }
            if (uid.isNullOrBlank()) {
                return@launch
            }
            val now = System.currentTimeMillis()
            val lastMs = lastResumeRegTimeByUser[uid] ?: 0L
            if (now - lastMs < APP_RESUME_THROTTLE_MS) {
                return@launch
            }
            lastResumeRegTimeByUser[uid] = now
            registerPushTokenForCurrentUser(
                context = appCtx,
                overrideUserId = uid,
                source = "app_resume",
                force = false
            )
        }
    }

    suspend fun registerPushTokenForCurrentUser(
        context: android.content.Context? = null,
        overrideUserId: String? = null,
        explicitToken: String? = null,
        source: String = "unspecified",
        force: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        val normalizedSource = when (source) {
            "wire_login", "login", "email_login" -> "email_login"
            "phone_login", "complete_phone_auth" -> "phone_login"
            "wire_signup", "signup" -> "signup"
            "startup_session_restore", "startup_session_fallback", "main_activity_auth_effect" -> "session_restore"
            "foreground_resume", "app_resume" -> "app_resume"
            "switch_account", "account_switch" -> "account_switch"
            else -> source
        }
        val appCtx = context?.applicationContext ?: appContextRef
        val attemptTimeMs = System.currentTimeMillis()
        Log.i(
            "PUSH_REG",
            "called source=$normalizedSource overrideUserId=${overrideUserId ?: "null"} hasExplicitToken=${!explicitToken.isNullOrBlank()} force=$force"
        )
        updatePushDebugState(appCtx) {
            it.copy(
                lastSource = normalizedSource,
                stageReached = "called",
                lastAttemptTimeMs = attemptTimeMs,
                isRunning = true
            )
        }

        val targetHint = overrideUserId?.trim()?.takeIf { it.isNotBlank() }
        if (!force && !isPushRegistrationInProgress.compareAndSet(false, true)) {
            val activeTarget = inFlightPushUserId
            if (targetHint == null || targetHint == activeTarget) {
                Log.i("PUSH_REG", "deduped concurrent call (source=$normalizedSource, in-flight for $activeTarget)")
                return@withContext true
            }
            Log.i("PUSH_REG", "concurrent call for different user (active=$activeTarget, new=$targetHint); waiting on mutex")
        }
        isPushRegistrationInProgress.set(true)
        inFlightPushUserId = targetHint

        try {
            pushTokenMutex.withLock {
                if (!isConfigured()) {
                    lastPushRegistrationError = "Supabase client is not configured"
                    Log.e("PUSH_REG", "aborted: $lastPushRegistrationError")
                    updatePushDebugState(appCtx) {
                        it.copy(
                            stageReached = "aborted_not_configured",
                            upsertMessage = lastPushRegistrationError ?: "not configured"
                        )
                    }
                    return@withLock false
                }

                if (appCtx != null) {
                    initSessionContext(appCtx)
                }
                val (fbOk, fbStatus) = ensureFirebaseAppInitialized(appCtx)
                updatePushDebugState(appCtx) {
                    it.copy(
                        stageReached = if (fbOk) "firebase_init_ok" else "firebase_init_failed",
                        firebaseInitStatus = fbStatus,
                        upsertMessage = if (fbOk) it.upsertMessage else fbStatus
                    )
                }
                if (!fbOk && explicitToken == null) {
                    lastPushRegistrationError = "FirebaseApp init failed: $fbStatus"
                    Log.e("PUSH_REG", "aborting token fetch because FirebaseApp is not initialized ($fbStatus)")
                    return@withLock false
                }

                try {
                    ensureValidAccessToken(forceRefresh = false)
                    if (currentAccessToken.isNullOrBlank() && appCtx != null) {
                        val hintUid = overrideUserId?.trim()?.takeIf { it.isNotBlank() }
                            ?: EncryptedPrefs(appCtx).get("current_uid")
                        restoreSessionForUser(appCtx, hintUid)
                        ensureValidAccessToken(forceRefresh = false)
                    }
                } catch (ex: Throwable) {
                    Log.w("PUSH_REG", "token refresh/restore warning (${ex::class.java.simpleName}): ${ex.message}")
                }

                val sessionUserId = auth.currentSessionOrNull()?.user?.id?.trim()?.takeIf { it.isNotBlank() }
                    ?: auth.currentUserOrNull()?.id?.trim()?.takeIf { it.isNotBlank() }
                    ?: lastSignedInUser?.id?.trim()?.takeIf { it.isNotBlank() }

                val candidateUserId = sessionUserId
                    ?: overrideUserId?.trim()?.takeIf { it.isNotBlank() }
                    ?: appCtx?.let { EncryptedPrefs(it).get("current_uid")?.trim()?.takeIf { uid -> uid.isNotBlank() } }
                    ?: extractJwtSub(currentAccessToken)

                if (candidateUserId.isNullOrBlank()) {
                    lastPushRegistrationError = "No authenticated user_id available yet"
                    Log.w("PUSH_REG", "session user missing (source=$normalizedSource): $lastPushRegistrationError")
                    updatePushDebugState(appCtx) {
                        it.copy(
                            stageReached = "session_absent",
                            sessionStatus = "absent",
                            upsertMessage = lastPushRegistrationError ?: "no session"
                        )
                    }
                    return@withLock false
                }

                val trimmedCandidate = candidateUserId.trim()
                val userId = if (isValidUuid(trimmedCandidate)) {
                    trimmedCandidate
                } else {
                    ensureValidUuidString(trimmedCandidate)
                }
                if (userId.isBlank()) {
                    lastPushRegistrationError = "Resolved user_id is blank for candidate=$trimmedCandidate"
                    Log.e("PUSH_REG", "session user invalid: $lastPushRegistrationError")
                    updatePushDebugState(appCtx) {
                        it.copy(
                            stageReached = "session_invalid",
                            sessionStatus = "invalid",
                            upsertMessage = lastPushRegistrationError ?: "invalid user_id"
                        )
                    }
                    return@withLock false
                }
                inFlightPushUserId = userId

                val hasJwt = !currentAccessToken.isNullOrBlank()
                Log.i(
                    "PUSH_REG",
                    "session user present (userId=$userId, hasSession=${sessionUserId != null}, hasJwt=$hasJwt)"
                )
                updatePushDebugState(appCtx) {
                    it.copy(
                        stageReached = "session_present",
                        sessionStatus = "present (uid=${userId.take(8)}..., jwt=$hasJwt)"
                    )
                }
                if (!hasJwt) {
                    Log.w("PUSH_REG", "access_token missing in memory for userId=$userId; continuing PostgREST upsert without blocking")
                }

                updatePushDebugState(appCtx) {
                    it.copy(stageReached = "token_fetch_start")
                }
                val tokenResult = if (explicitToken != null) {
                    val trimmed = explicitToken.trim()
                    if (trimmed.isBlank()) {
                        Result.failure(IllegalArgumentException("Explicit FCM token is blank"))
                    } else {
                        Result.success(trimmed)
                    }
                } else {
                    fetchFcmTokenWithRetry(context = appCtx, maxAttempts = 1, timeoutMs = 15_000L)
                }
                var token = tokenResult.getOrNull()?.trim()
                var fetchError = tokenResult.exceptionOrNull()
                if (token.isNullOrBlank() && fetchError != null) {
                    val errDesc = "${fetchError::class.java.simpleName}: ${fetchError.message ?: "unknown"}"
                    updatePushDebugState(appCtx) {
                        it.copy(
                            stageReached = "token_fetch_error",
                            tokenLength = null,
                            validationResult = "skipped (fetch failed)",
                            upsertMessage = errDesc
                        )
                    }
                }

                var (isValid, validationReason) = isRealFcmTokenWithReason(token)
                if (!isValid) {
                    val invalidLen = token?.length ?: 0
                    val isFetchFailure = token.isNullOrBlank() && fetchError != null
                    if (isFetchFailure && isTransientFcmFetchError(fetchError)) {
                        val errSummary = "${fetchError!!::class.java.simpleName}: ${fetchError!!.message ?: "unknown"}"
                        Log.w("PUSH_REG", "FCM token fetch unavailable ($errSummary) for user_id=$userId; retrying once after 2 seconds")
                    } else {
                        Log.e("PUSH_REG", "PUSH_REG invalid length=$invalidLen reason=$validationReason for user_id=$userId; retrying token fetch once after 2 seconds")
                    }
                    updatePushDebugState(appCtx) {
                        it.copy(
                            stageReached = if (isFetchFailure) "token_fetch_error_retrying" else "validation_fail_retrying",
                            tokenLength = token?.length,
                            validationResult = if (isFetchFailure) "skipped (fetch failed)" else "FAIL: $validationReason"
                        )
                    }
                    val playServicesUnavailable = fetchError?.message?.contains("Play Services unavailable", ignoreCase = true) == true
                    if (explicitToken == null && !playServicesUnavailable) {
                        delay(2000L)
                        val retryResult = fetchFcmTokenWithRetry(context = appCtx, maxAttempts = 1, timeoutMs = 15_000L)
                        token = retryResult.getOrNull()?.trim()
                        fetchError = retryResult.exceptionOrNull()
                        val recheck = isRealFcmTokenWithReason(token)
                        isValid = recheck.first
                        validationReason = recheck.second
                    }
                }

                if (!isValid) {
                    val finalLen = token?.length ?: 0
                    val isFetchFailure = token.isNullOrBlank() && fetchError != null
                    val failErr = if (isFetchFailure) {
                        "${fetchError!!::class.java.simpleName}: ${fetchError!!.message ?: "token fetch failed"}"
                    } else {
                        "Invalid FCM token (length=$finalLen, reason=$validationReason)"
                    }
                    lastPushRegistrationError = failErr
                    if (isFetchFailure && isTransientFcmFetchError(fetchError)) {
                        Log.w("PUSH_REG", "FCM token fetch unavailable ($failErr); skipping push upsert for user_id=$userId (will retry on next resume/onNewToken)")
                    } else {
                        Log.e("PUSH_REG", "PUSH_REG invalid length=$finalLen reason=$validationReason; token fetch failure inserts nothing for user_id=$userId")
                    }
                    updatePushDebugState(appCtx) {
                        it.copy(
                            stageReached = if (isFetchFailure) "token_fetch_error" else "validation_fail",
                            tokenLength = token?.length,
                            validationResult = if (isFetchFailure) "skipped (fetch failed)" else "FAIL: $validationReason",
                            upsertHttpCode = null,
                            upsertMessage = failErr
                        )
                    }
                    return@withLock false
                }

                val validToken: String = token!!
                val deviceId = appCtx?.let { SecurityAuthApi.getOrCreateStableDeviceId(it) }.orEmpty()
                if (deviceId.isBlank()) {
                    val err = "Missing stable device_id for push_subscriptions upsert"
                    lastPushRegistrationError = err
                    Log.e("PUSH_REG", err)
                    return@withLock false
                }
                Log.i("PUSH_REG", "token success length=${validToken.length}")
                updatePushDebugState(appCtx) {
                    it.copy(
                        stageReached = "validation_pass",
                        tokenLength = validToken.length,
                        validationResult = "PASS (len=${validToken.length})"
                    )
                }

                lastPushHttpCode = null
                lastPushHttpMessage = null
                Log.i(
                    "PUSH_REG",
                    "upsert start table=push_subscriptions user_id=$userId device_id=$deviceId device_type=android"
                )
                updatePushDebugState(appCtx) {
                    it.copy(
                        stageReached = "upsert_start",
                        upsertHttpCode = null,
                        upsertMessage = "syncing /rest/v1/push_subscriptions..."
                    )
                }
                val (success, errorDetail) = upsertPushSubscriptionSafe(
                    userId = userId,
                    deviceId = deviceId,
                    validToken = validToken
                )
                val httpCode = lastPushHttpCode
                if (success) {
                    lastPushRegistrationError = null
                    val okMsg = lastPushHttpMessage ?: "OK"
                    Log.i("PUSH_REG", "upsert success user_id=$userId device_id=$deviceId http=${httpCode ?: 200}")
                    updatePushDebugState(appCtx) {
                        it.copy(
                            stageReached = "upsert_success",
                            upsertHttpCode = httpCode,
                            upsertMessage = "HTTP ${httpCode ?: 200}: $okMsg"
                        )
                    }
                    true
                } else {
                    val errText = errorDetail ?: lastInsertError ?: lastPushHttpMessage ?: "Unknown PostgREST upsert error"
                    lastPushRegistrationError = errText
                    Log.e("PUSH_REG", "upsert error user_id=$userId http=${httpCode ?: -1} $errText")
                    updatePushDebugState(appCtx) {
                        it.copy(
                            stageReached = "upsert_error",
                            upsertHttpCode = httpCode,
                            upsertMessage = errText
                        )
                    }
                    false
                }
            }
        } catch (t: Throwable) {
            val exDesc = "${t::class.java.simpleName}: ${t.message ?: "unexpected error"}"
            lastPushRegistrationError = exDesc
            Log.e("PUSH_REG", "registerPushTokenForCurrentUser exception ($exDesc)", t)
            updatePushDebugState(appCtx) {
                it.copy(
                    stageReached = "exception",
                    upsertMessage = exDesc
                )
            }
            false
        } finally {
            inFlightPushUserId = null
            isPushRegistrationInProgress.set(false)
            updatePushDebugState(appCtx) { it.copy(isRunning = false) }
        }
    }

    internal suspend fun upsertPushSubscriptionSafe(
        userId: String,
        deviceId: String,
        validToken: String,
        baseUrlOverride: String? = null,
        anonKeyOverride: String? = null,
        bearerTokenOverride: String? = null
    ): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        val cleanDeviceId = deviceId.trim()
        val cleanToken = validToken.trim()
        if (cleanUid.isBlank() || cleanDeviceId.isBlank() || cleanToken.isBlank()) {
            return@withContext false to "Missing user_id, device_id, or non-empty fcm_token"
        }

        val base = (baseUrlOverride ?: Supabase.supabaseUrl).trimEnd('/')
        val key = anonKeyOverride ?: Supabase.supabaseKey
        var activeToken = bearerTokenOverride ?: currentAccessToken ?: key
        val client = OkHttpClient.Builder()
            .connectTimeout(10_000L, TimeUnit.MILLISECONDS)
            .writeTimeout(10_000L, TimeUnit.MILLISECONDS)
            .readTimeout(10_000L, TimeUnit.MILLISECONDS)
            .build()
        val jsonMedia = "application/json; charset=utf-8".toMediaType()
        val encUid = URLEncoder.encode(cleanUid, "UTF-8")
        val encDid = URLEncoder.encode(cleanDeviceId, "UTF-8")
        val encTok = URLEncoder.encode(cleanToken, "UTF-8")
        val nowIso = java.time.Instant.now().toString()

        suspend fun queryRowId(filter: String): String? {
            fun execGet(tokenToUse: String): Triple<Int, String, String?> {
                val req = Request.Builder()
                    .url("$base/rest/v1/push_subscriptions?select=id,user_id,device_id,fcm_token&$filter&limit=1")
                    .header("apikey", key)
                    .header("Authorization", "Bearer $tokenToUse")
                    .get()
                    .build()
                return client.newCall(req).execute().use { resp ->
                    Triple(resp.code, resp.body?.string().orEmpty(), if (resp.isSuccessful) null else resp.message)
                }
            }
            var (code, body, _) = runCatching { execGet(activeToken) }.getOrElse { return null }
            if ((code == 401 || code == 403 || body.contains("jwt", ignoreCase = true)) && bearerTokenOverride == null) {
                val refreshed = ensureValidAccessToken(forceRefresh = true)
                if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                    activeToken = refreshed
                    val retry = runCatching { execGet(activeToken) }.getOrElse { return null }
                    code = retry.first
                    body = retry.second
                }
            }
            if (code !in 200..299 || body.isBlank()) return null
            val arr = runCatching { json.decodeFromString<JsonArray>(body) }.getOrNull() ?: return null
            val obj = arr.firstOrNull() as? JsonObject ?: return null
            return (obj["id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        }

        suspend fun patchOrPost(
            method: String,
            url: String,
            initialFields: MutableMap<String, JsonElement>
        ): Pair<Boolean, String?> {
            val missingColRegex = Regex("Could not find the '([^']+)' column")
            for (attempt in 0..4) {
                val bodyStr = JsonObject(initialFields).toString()
                fun execWrite(tokenToUse: String): Triple<Int, Boolean, String> {
                    val builder = Request.Builder()
                        .url(url)
                        .header("apikey", key)
                        .header("Authorization", "Bearer $tokenToUse")
                        .header("Content-Type", "application/json")
                        .header("Prefer", "return=minimal")
                    val reqBody = bodyStr.toRequestBody(jsonMedia)
                    if (method == "PATCH") builder.patch(reqBody) else builder.post(reqBody)
                    return client.newCall(builder.build()).execute().use { resp ->
                        Triple(resp.code, resp.isSuccessful, resp.body?.string().orEmpty())
                    }
                }
                var (code, ok, errBody) = runCatching { execWrite(activeToken) }.getOrElse { ex ->
                    lastPushHttpCode = null
                    lastPushHttpMessage = ex.message
                    return false to (ex.message ?: "Push subscription network error")
                }
                if (!ok && (code == 401 || code == 403 || errBody.contains("jwt", ignoreCase = true)) && bearerTokenOverride == null) {
                    val refreshed = ensureValidAccessToken(forceRefresh = true)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        activeToken = refreshed
                        val retry = runCatching { execWrite(activeToken) }.getOrElse { ex ->
                            lastPushHttpCode = null
                            lastPushHttpMessage = ex.message
                            return false to (ex.message ?: "Push subscription retry network error")
                        }
                        code = retry.first
                        ok = retry.second
                        errBody = retry.third
                    }
                }
                lastPushHttpCode = code
                if (ok) {
                    lastPushHttpMessage = "OK"
                    return true to null
                }
                val missingCol = if (code == 400 && (errBody.contains("PGRST204") || errBody.contains("Could not find the '"))) {
                    missingColRegex.find(errBody)?.groupValues?.getOrNull(1)
                } else null
                if (!missingCol.isNullOrBlank() && initialFields.containsKey(missingCol)) {
                    initialFields.remove(missingCol)
                    continue
                }
                val formattedErr = formatSupabaseError(code, errBody)
                lastPushHttpMessage = formattedErr
                return false to formattedErr
            }
            return false to "Push subscription write failed after retries"
        }

        // 1. Find existing row matching user_id + device_id -> update fcm_token (non-empty), device_type, updated_at
        val rowByDeviceId = queryRowId("user_id=eq.$encUid&device_id=eq.$encDid")
        if (!rowByDeviceId.isNullOrBlank()) {
            val fields = linkedMapOf<String, JsonElement>(
                "fcm_token" to JsonPrimitive(cleanToken),
                "device_type" to JsonPrimitive("android"),
                "updated_at" to JsonPrimitive(nowIso)
            )
            return@withContext patchOrPost(
                method = "PATCH",
                url = "$base/rest/v1/push_subscriptions?id=eq.${URLEncoder.encode(rowByDeviceId, "UTF-8")}&user_id=eq.$encUid",
                initialFields = fields
            )
        }

        // 2. If not found, find existing row matching user_id + fcm_token -> update its device_id instead of duplicating
        val rowByToken = queryRowId("user_id=eq.$encUid&fcm_token=eq.$encTok")
        if (!rowByToken.isNullOrBlank()) {
            val fields = linkedMapOf<String, JsonElement>(
                "device_id" to JsonPrimitive(cleanDeviceId),
                "device_type" to JsonPrimitive("android"),
                "updated_at" to JsonPrimitive(nowIso)
            )
            return@withContext patchOrPost(
                method = "PATCH",
                url = "$base/rest/v1/push_subscriptions?id=eq.${URLEncoder.encode(rowByToken, "UTF-8")}&user_id=eq.$encUid",
                initialFields = fields
            )
        }

        // 3. Only if neither exists -> insert ONE row for user_id + fcm_token + device_id + device_type
        val insertFields = linkedMapOf<String, JsonElement>(
            "user_id" to JsonPrimitive(cleanUid),
            "fcm_token" to JsonPrimitive(cleanToken),
            "device_id" to JsonPrimitive(cleanDeviceId),
            "device_type" to JsonPrimitive("android"),
            "updated_at" to JsonPrimitive(nowIso)
        )
        patchOrPost(
            method = "POST",
            url = "$base/rest/v1/push_subscriptions",
            initialFields = insertFields
        )
    }

    fun savePushToken(
        context: android.content.Context? = null,
        overrideUserId: String? = null,
        source: String = "savePushToken",
        force: Boolean = false
    ) {
        launchPushTokenRegistration(
            context = context,
            overrideUserId = overrideUserId,
            source = source,
            force = force
        )
    }

    suspend fun deletePushTokenForAccountSwitch(
        previousUserId: String?,
        context: android.content.Context? = null
    ) = withContext(Dispatchers.IO) {
        // Push safety: never delete push_subscriptions on account switch; only delete on explicit logout
        // for matching user_id + device_id.
        Log.i("PUSH_REG", "Account switch preserves push_subscriptions for previous user=$previousUserId")
    }

    suspend fun deletePushTokenOnLogout(
        userId: String? = null,
        context: android.content.Context? = null,
        deviceIdOverride: String? = null
    ) = withContext(Dispatchers.IO) {
        val appCtx = context?.applicationContext ?: appContextRef
        if (appCtx != null) {
            initSessionContext(appCtx)
        }
        try {
            val currentUid = currentAuthUserId()
            if (!userId.isNullOrBlank() && !currentUid.isNullOrBlank() && !currentUid.equals(userId, ignoreCase = true)) {
                Log.w("PUSH_REG", "deletePushTokenOnLogout skipped: another user ($currentUid) is already active (logout was for $userId)")
                return@withContext
            }

            ensureValidAccessToken(forceRefresh = false)
            val cleanUid = userId?.trim()?.takeIf { it.isNotBlank() }
                ?: currentAuthUserId()
                ?: appCtx?.let { EncryptedPrefs(it).get("current_uid") }
            val safeUid = cleanUid?.let { if (isValidUuid(it)) it else ensureValidUuidString(it) }?.takeIf { isValidUuid(it) }
            val deviceId = deviceIdOverride?.trim()?.takeIf { it.isNotBlank() }
                ?: appCtx?.let { SecurityAuthApi.getOrCreateStableDeviceId(it) }.orEmpty()

            if (safeUid.isNullOrBlank() || deviceId.isBlank()) {
                Log.w("PUSH_REG", "deletePushTokenOnLogout skipped: requires both user_id and device_id")
                return@withContext
            }

            val (deleted, err) = from("push_subscriptions").deleteWithError {
                filter {
                    eq("user_id", safeUid)
                    eq("device_id", deviceId)
                }
            }
            if (deleted) {
                Log.i("PUSH_REG", "Push subscription deleted on logout for user_id=$safeUid device_id=$deviceId")
            } else {
                Log.e("PUSH_REG", "deletePushTokenOnLogout FAILED for user_id=$safeUid device_id=$deviceId: $err")
            }
        } catch (e: Exception) {
            Log.e("PUSH_REG", "deletePushTokenOnLogout exception (${e::class.java.name}): ${e.message}", e)
        }
    }

    fun initPushNotifications(context: android.content.Context, userId: String) {
        if (userId.isBlank()) return
        savePushToken(context, userId, source = "initPushNotifications")
    }

    suspend fun hasPushSubscription(userId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext true
        runCatching {
            val safeUserId = ensureValidUuidString(userId)
            api?.fetchMessages(select = "id", orFilter = "user_id.eq.$safeUserId", limit = 1)?.close()
            true
        }.getOrDefault(true)
    }

    suspend fun fetchNotifications(userId: String): List<SupabaseNotificationRow> = withContext(Dispatchers.IO) {
        val service = api ?: return@withContext emptyList()
        withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
            runCatching {
                service.fetchNotifications(userIdFilter = "eq.$userId", typeFilter = "neq.message_reaction")
                    .filter {
                        val t = it.type.lowercase()
                        val title = it.title.lowercase()
                        val body = it.body.lowercase()
                        t != "message_reaction" &&
                        t != "message" &&
                        t != "new_message" &&
                        t != "call" &&
                        !t.contains("reaction") &&
                        !t.contains("call") &&
                        !title.contains("reacted") &&
                        !title.contains("call") &&
                        !body.contains("reacted") &&
                        !body.contains("call")
                    }
            }.getOrDefault(emptyList())
        } ?: emptyList()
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
        targetId: String = "",
        linkUrl: String? = null
    ) {
        if (userId.isBlank() && recipientHandle.isBlank()) return
        if (senderId.isNotBlank() && senderId == userId) return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val safeUserId = ensureValidUuidString(userId.ifBlank { recipientHandle })
                val recipientProfile = if (safeUserId.isNotBlank()) fetchProfileById(safeUserId) else null
                val finalRecipientHandle = recipientHandle.ifBlank {
                    recipientProfile?.username ?: "@user"
                }
                val finalSenderName = senderName.ifBlank {
                    val senderProf = if (senderId.isNotBlank()) fetchProfileById(senderId) else null
                    senderProf?.full_name ?: senderProf?.username ?: "User"
                }
                val finalSenderAvatar = senderAvatar.ifBlank {
                    val senderProf = if (senderId.isNotBlank()) fetchProfileById(senderId) else null
                    senderProf?.avatar_url ?: ""
                }

                val payload = mapOf(
                    "user_id" to safeUserId,
                    "recipient_handle" to finalRecipientHandle,
                    "sender_id" to senderId,
                    "sender_handle" to senderHandle,
                    "sender_name" to finalSenderName,
                    "sender_avatar" to finalSenderAvatar,
                    "type" to type,
                    "title" to title,
                    "body" to body,
                    "target_id" to targetId,
                    "link_url" to linkUrl
                )
                from("notifications").insert(payload)
                Log.d("MEGA_NOTIF", "✅ Notification saved to Supabase: $type for $finalRecipientHandle")
            }.onFailure { e ->
                Log.e("MEGA_NOTIF", "Failed to save notification: ${e.message}", e)
            }
        }
    }

    data class MegaAiEdgeResponse(
        val reply: String,
        val modelBadge: String = "gemini-2.0-flash",
        val chatId: String = "",
        val used: Int? = null,
        val limit: Int? = null,
        val remaining: Int? = null,
        val quotaExceeded: Boolean = false,
        val googleQuotaExceeded: Boolean = false,
        val isOwner: Boolean? = null
    )

    suspend fun callMegaAiEdgeFunction(
        message: String,
        chatId: String,
        userId: String
    ): Result<MegaAiEdgeResponse> = withContext(Dispatchers.IO) {
        val cleanMessage = message.trim()
        val cleanChatId = chatId.trim().ifBlank { "chat_mega_ai" }
        val cleanUserId = userId.trim()
        if (!isConfigured() || cleanMessage.isBlank() || cleanUserId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Check your Internet connection and try again"))
        }
        runCatching {
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey.trim()
            if (baseUrl.isBlank() || anonKey.isBlank()) {
                throw IllegalStateException("Check your Internet connection and try again")
            }
            val bodyJson = buildJsonObject {
                put("message", cleanMessage)
                put("message_text", cleanMessage)
                put("chat_id", cleanChatId)
                put("user_id", cleanUserId)
            }.toString()

            val client = OkHttpClient.Builder()
                .connectTimeout(15_000, TimeUnit.MILLISECONDS)
                .writeTimeout(15_000, TimeUnit.MILLISECONDS)
                .readTimeout(45_000, TimeUnit.MILLISECONDS)
                .build()

            val url = "$baseUrl/functions/v1/megaai"
            val request = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $anonKey")
                .header("Content-Type", "application/json")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            val resp = client.newCall(request).execute()
            val statusCode = resp.code
            val rawBody = resp.body?.string().orEmpty()
            resp.close()

            val trimmedBody = rawBody.trim()
            val parsedJson = if (trimmedBody.isNotBlank()) {
                runCatching {
                    kotlinx.serialization.json.Json.parseToJsonElement(trimmedBody)
                }.getOrNull()
            } else null
            val rootObj = runCatching { parsedJson?.jsonObject }.getOrNull()

            fun extractIntField(obj: JsonObject?, keys: List<String>): Int? {
                if (obj == null) return null
                val containers = listOfNotNull(
                    obj,
                    runCatching { obj["quota"]?.jsonObject }.getOrNull(),
                    runCatching { obj["data"]?.jsonObject }.getOrNull()
                )
                for (container in containers) {
                    for (k in keys) {
                        val prim = runCatching { container[k]?.jsonPrimitive }.getOrNull() ?: continue
                        val parsed = prim.intOrNull ?: prim.contentOrNull?.trim()?.toIntOrNull()
                        if (parsed != null) return parsed
                    }
                }
                return null
            }

            fun extractBoolField(obj: JsonObject?, keys: List<String>): Boolean? {
                if (obj == null) return null
                val containers = listOfNotNull(
                    obj,
                    runCatching { obj["quota"]?.jsonObject }.getOrNull(),
                    runCatching { obj["data"]?.jsonObject }.getOrNull()
                )
                for (container in containers) {
                    for (k in keys) {
                        val prim = runCatching { container[k]?.jsonPrimitive }.getOrNull() ?: continue
                        val parsed = prim.booleanOrNull
                            ?: prim.contentOrNull?.trim()?.lowercase()?.let {
                                when (it) {
                                    "true" -> true
                                    "false" -> false
                                    else -> null
                                }
                            }
                        if (parsed != null) return parsed
                    }
                }
                return null
            }

            val used = extractIntField(rootObj, listOf("used", "daily_used", "messages_used"))
            val limit = extractIntField(rootObj, listOf("limit", "daily_limit", "quota_limit"))
            val remaining = extractIntField(rootObj, listOf("remaining", "daily_remaining", "quota_remaining"))
            val serverIsOwner = extractBoolField(rootObj, listOf("is_owner", "isOwner"))
            val errorCode = runCatching {
                rootObj?.get("error_code")?.jsonPrimitive?.contentOrNull
                    ?: rootObj?.get("code")?.jsonPrimitive?.contentOrNull
            }.getOrNull().orEmpty().trim().lowercase()

            val googleQuotaFlag = extractBoolField(rootObj, listOf("google_quota_exceeded", "googleQuotaExceeded")) == true ||
                errorCode == "google_quota_exceeded" ||
                (statusCode == 429 && (
                    trimmedBody.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
                        trimmedBody.contains("google_quota", ignoreCase = true) ||
                        trimmedBody.contains("google quota", ignoreCase = true)
                    ))

            val dailyQuotaFlag = !googleQuotaFlag && (
                extractBoolField(rootObj, listOf("quota_exceeded", "quotaExceeded")) == true ||
                    errorCode == "quota_exceeded" ||
                    (remaining != null && remaining <= 0 && serverIsOwner != true)
                )

            if (statusCode !in 200..299 && !dailyQuotaFlag && !googleQuotaFlag) {
                Log.e("MEGA_AI", "megaai edge function HTTP $statusCode: ${rawBody.take(300)}")
                throw IllegalStateException("Check your Internet connection and try again")
            }

            if (trimmedBody.isBlank() && !dailyQuotaFlag && !googleQuotaFlag) {
                throw IllegalStateException("Check your Internet connection and try again")
            }

            fun extractTextFromObject(obj: JsonObject?): String {
                if (obj == null) return ""
                val directKeys = listOf("reply", "response", "answer", "message_text", "text", "content", "output")
                for (key in directKeys) {
                    val v = runCatching { obj[key]?.jsonPrimitive?.contentOrNull?.trim() }.getOrNull()
                    if (!v.isNullOrBlank()) return v
                }
                val messageVal = obj["message"]
                if (messageVal != null) {
                    val asStr = runCatching { messageVal.jsonPrimitive.contentOrNull?.trim() }.getOrNull()
                    if (!asStr.isNullOrBlank()) return asStr
                    val asObj = runCatching { messageVal.jsonObject }.getOrNull()
                    if (asObj != null) {
                        val nested = extractTextFromObject(asObj)
                        if (nested.isNotBlank()) return nested
                    }
                }
                val nestedContainers = listOf("data", "assistant_message", "ai_message", "assistant", "result")
                for (cKey in nestedContainers) {
                    val nestedObj = runCatching { obj[cKey]?.jsonObject }.getOrNull()
                    if (nestedObj != null) {
                        val nested = extractTextFromObject(nestedObj)
                        if (nested.isNotBlank()) return nested
                    }
                }
                return ""
            }

            val rawReplyText = if (rootObj != null) {
                extractTextFromObject(rootObj)
            } else if (statusCode in 200..299) {
                trimmedBody.removeSurrounding("\"")
            } else {
                ""
            }
            val explicitReply = rootObj?.let { obj ->
                val keys = listOf("reply", "answer", "response")
                keys.firstNotNullOfOrNull { key ->
                    runCatching { obj[key]?.jsonPrimitive?.contentOrNull?.trim() }.getOrNull()?.takeIf { it.isNotBlank() }
                } ?: keys.firstNotNullOfOrNull { key ->
                    runCatching { obj["data"]?.jsonObject?.get(key)?.jsonPrimitive?.contentOrNull?.trim() }.getOrNull()?.takeIf { it.isNotBlank() }
                }
            }.orEmpty()
            val replyText = when {
                googleQuotaFlag -> ""
                dailyQuotaFlag -> if (statusCode in 200..299) explicitReply else ""
                else -> rawReplyText
            }
            if (replyText.isBlank() && !dailyQuotaFlag && !googleQuotaFlag) {
                Log.e("MEGA_AI", "megaai edge function returned empty reply: ${trimmedBody.take(300)}")
                throw IllegalStateException("Check your Internet connection and try again")
            }

            val modelBadge = rootObj?.let { obj ->
                runCatching {
                    obj["model_badge"]?.jsonPrimitive?.contentOrNull
                        ?: obj["modelBadge"]?.jsonPrimitive?.contentOrNull
                        ?: obj["model"]?.jsonPrimitive?.contentOrNull
                        ?: obj["data"]?.jsonObject?.get("model_badge")?.jsonPrimitive?.contentOrNull
                        ?: obj["assistant_message"]?.jsonObject?.get("model_badge")?.jsonPrimitive?.contentOrNull
                }.getOrNull()
            }?.trim()?.ifBlank { null } ?: "gemini-2.0-flash"

            val returnedChatId = rootObj?.let { obj ->
                runCatching {
                    obj["chat_id"]?.jsonPrimitive?.contentOrNull
                        ?: obj["chatId"]?.jsonPrimitive?.contentOrNull
                        ?: obj["data"]?.jsonObject?.get("chat_id")?.jsonPrimitive?.contentOrNull
                        ?: obj["assistant_message"]?.jsonObject?.get("chat_id")?.jsonPrimitive?.contentOrNull
                }.getOrNull()
            }?.trim()?.ifBlank { null } ?: cleanChatId

            Log.d(
                "MEGA_AI",
                "✅ megaai edge function replied (chat_id=$returnedChatId, model=$modelBadge, used=$used, limit=$limit, remaining=$remaining, quotaExceeded=$dailyQuotaFlag, googleQuotaExceeded=$googleQuotaFlag)"
            )
            MegaAiEdgeResponse(
                reply = replyText,
                modelBadge = modelBadge,
                chatId = returnedChatId,
                used = used,
                limit = limit,
                remaining = remaining,
                quotaExceeded = dailyQuotaFlag,
                googleQuotaExceeded = googleQuotaFlag,
                isOwner = serverIsOwner
            )
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun saveAiChatMessage(
        chatId: String,
        messageText: String,
        role: String,
        modelBadge: String = "",
        id: String? = null
    ) {
        // Edge Function "megaai" is the sole writer to mega_ai_chats; app must never insert directly.
        Log.w("MEGA_AI", "Blocked direct insert to mega_ai_chats; Edge Function 'megaai' handles persistence.")
    }

    const val NO_INTERNET_MESSAGE = "No Internet connection"

    fun sanitizeToastIfRawError(rawMsg: String): String {
        val msg = rawMsg.trim()
        if (msg.isBlank()) return msg
        val lower = msg.lowercase()
        val looksLikeRawError = lower.contains("supabase.co") ||
            lower.contains("unable to resolve host") ||
            lower.contains("unknownhost") ||
            lower.contains("connectexception") ||
            lower.contains("sockettimeout") ||
            lower.contains("failed to connect") ||
            lower.contains("connection refused") ||
            lower.contains("connection reset") ||
            lower.contains("connection abort") ||
            lower.contains("no address associated") ||
            lower.contains("eai_nodata") ||
            lower.contains("eai_again") ||
            lower.contains("postgrest") ||
            lower.contains("java.net.") ||
            lower.contains("java.io.") ||
            lower.contains("okhttp") ||
            lower.contains("ktor") ||
            lower.contains("sslhandshake") ||
            lower.contains("exception:") ||
            lower.contains("stacktrace")
        return if (looksLikeRawError) {
            sanitizeAuthErrorMessageForUi(msg, fallback = "Something went wrong. Please try again.")
        } else {
            rawMsg
        }
    }

    fun sanitizeAuthErrorMessageForUi(
        rawMsg: String?,
        fallback: String = NO_INTERNET_MESSAGE
    ): String {
        val msg = rawMsg?.trim().orEmpty()
        if (msg.isBlank()) return fallback
        val lower = msg.lowercase()
        val isNetworkError = lower.contains("unable to resolve host") ||
            lower.contains("failed to connect") ||
            lower.contains("timeout") ||
            lower.contains("timed out") ||
            lower.contains("unknownhost") ||
            lower.contains("connectexception") ||
            lower.contains("socket") ||
            lower.contains("network") ||
            lower.contains("connection refused") ||
            lower.contains("connection reset") ||
            lower.contains("connection abort") ||
            lower.contains("no address associated") ||
            lower.contains("eai_nodata") ||
            lower.contains("eai_again") ||
            lower.contains("internet connection") ||
            lower.contains("offline") ||
            lower.contains("unreachable") ||
            lower.contains("supabase.co") ||
            lower.contains("sslhandshake")
        if (isNetworkError) {
            return NO_INTERNET_MESSAGE
        }
        return when {
            lower.contains("invalid login credentials") ||
                lower.contains("invalid_grant") ||
                lower.contains("invalid email or password") ->
                "Invalid email or password. Please check your credentials and try again."
            lower.contains("anonymous sign-in") ||
                lower.contains("anon user") ||
                lower.contains("anonymous") ->
                "Anonymous sign-in is not allowed. Please sign in with a registered account."
            lower.contains("no account found") ||
                lower.contains("user not found") ||
                lower.contains("account does not exist") ||
                lower.contains("not registered") ->
                "No account found. Please create an account first."
            lower.contains("email not confirmed") ->
                "Please confirm your email address first."
            lower.contains("user already registered") ||
                lower.contains("already registered") ||
                lower.contains("already exists") ->
                "An account with this email already exists. Please sign in instead."
            lower.contains("password") && (lower.contains("at least") || lower.contains("weak") || lower.contains("short")) ->
                "Password must be at least 8 characters."
            lower.contains("rate limit") || lower.contains("too many requests") ->
                "Too many attempts. Please wait a moment and try again."
            lower.contains("invalid") && lower.contains("email") ->
                "Please enter a valid email address."
            lower.contains("supabase") ||
                lower.contains("postgrest") ||
                lower.contains("apikey") ||
                lower.contains("api key") ||
                lower.contains("http") ||
                lower.contains("retrofit") ||
                lower.contains("okhttp") ||
                lower.contains("ktor") ||
                lower.contains("bearer") ||
                lower.contains("eyj") ||
                lower.contains("exception") ||
                lower.contains("stack") ||
                lower.contains("://") ||
                lower.contains("{") -> {
                Log.w("MEGA_AUTH", "Suppressed technical error from UI: $msg")
                fallback
            }
            else -> msg
        }
    }

    fun sanitizeAuthErrorForUi(
        e: Throwable?,
        fallback: String = NO_INTERNET_MESSAGE
    ): String {
        if (e == null) return fallback
        val msgLower = e.message.orEmpty().lowercase()
        val isExpectedUserFacing = (e is retrofit2.HttpException && e.code() in 400..499) ||
            msgLower.contains("invalid email or password") ||
            msgLower.contains("invalid login credentials") ||
            msgLower.contains("no account found") ||
            msgLower.contains("email not confirmed") ||
            msgLower.contains("already registered") ||
            msgLower.contains("rate limit") ||
            msgLower.contains("cannot be empty")
        if (isExpectedUserFacing) {
            Log.w("MEGA_AUTH", "Auth operation rejected: ${e.message}")
        } else {
            Log.e("MEGA_AUTH", "Operation error (hidden from UI): ${e.message}", e)
        }
        if (e is java.net.UnknownHostException ||
            e is java.net.ConnectException ||
            e is java.net.SocketTimeoutException ||
            e is java.io.InterruptedIOException ||
            e is javax.net.ssl.SSLException ||
            (e is java.io.IOException && e !is retrofit2.HttpException)
        ) {
            return NO_INTERNET_MESSAGE
        }
        return sanitizeAuthErrorMessageForUi(e.message, fallback)
    }

    internal fun extractSupabaseAuthError(e: Exception, fallback: String): String {
        if (e is retrofit2.HttpException) {
            if (e.code() in 400..499) {
                Log.w("MEGA_AUTH", "Supabase auth rejected (HTTP ${e.code()})")
            } else {
                Log.e("MEGA_AUTH", "Supabase auth exception: ${e.message}", e)
            }
            val rawBody = runCatching { e.response()?.errorBody()?.string() }.getOrNull().orEmpty()
            if (rawBody.isNotBlank()) {
                Log.w("MEGA_AUTH", "Supabase auth error body: $rawBody")
                val parsed = runCatching { json.parseToJsonElement(rawBody).jsonObject }.getOrNull()
                val detail = parsed?.get("error_description")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: parsed?.get("msg")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: parsed?.get("message")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: parsed?.get("error")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: rawBody
                return sanitizeAuthErrorMessageForUi(detail, fallback)
            }
        } else {
            Log.w("MEGA_AUTH", "Supabase auth warning: ${e.message}")
        }
        return sanitizeAuthErrorForUi(e, fallback)
    }

    class AuthClient {
        suspend fun signInWith(
            provider: Email,
            block: Email.Config.() -> Unit
        ): SupabaseAuthUser = withContext(Dispatchers.IO) {
            val cfg = Email.Config().apply(block)
            val email = cfg.email.trim().lowercase()
            val password = cfg.password
            if (email.isBlank() || password.isEmpty()) {
                throw Exception("Email and password cannot be empty")
            }
            try {
                val service = api ?: getOrInitApi()
                // Strict sign in call via Retrofit — NEVER auto-sign-up non-existent accounts
                val res = service.signInWithPassword(
                    credentials = SupabaseSignInCredentials(
                        email = email,
                        password = password
                    )
                )
                val user = res.user ?: throw Exception("No account found. Please create an account first.")
                val isAnonSession = isAnonymousAuthSession(user, res.access_token)
                val resolvedEmail = user.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                    ?: extractJwtEmail(res.access_token)?.lowercase()
                if (isAnonSession || user.id.isBlank() || resolvedEmail.isNullOrBlank()) {
                    clearActiveSession(appContextRef)
                    val rejectMsg = if (isAnonSession || resolvedEmail.isNullOrBlank()) {
                        "Anonymous sign-in is not allowed. Please sign in with a registered account."
                    } else {
                        "No account found. Please create an account first."
                    }
                    Log.w("MEGA_LOGIN", "Rejected unauthenticated/anonymous sign-in session (uid=${user.id}, isAnon=$isAnonSession)")
                    throw Exception(rejectMsg)
                }
                val authUser = SupabaseAuthUser(
                    id = user.id,
                    email = resolvedEmail,
                    is_anonymous = user.is_anonymous,
                    role = user.role,
                    app_metadata = user.app_metadata
                )
                lastSignedInUser = authUser

                // Keep currentAccessToken synced & persisted for Retrofit/Storage interceptors
                currentAccessToken = res.access_token
                persistSessionToPrefs(
                    context = appContextRef,
                    user = authUser,
                    accessToken = res.access_token,
                    refreshToken = res.refresh_token,
                    expiresInSec = res.expires_in
                )

                authUser
            } catch (e: Exception) {
                val realError = extractSupabaseAuthError(e, "No account found. Please create an account first.")
                Log.w("MEGA_LOGIN", "Sign in rejected: $realError")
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
            val password = cfg.password
            
            try {
                val service = api ?: getOrInitApi()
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
                persistSessionToPrefs(
                    context = appContextRef,
                    user = authUser,
                    accessToken = res.access_token,
                    refreshToken = res.refresh_token,
                    expiresInSec = res.expires_in
                )
                authUser
            } catch (e: Exception) {
                val msg = extractSupabaseAuthError(e, "Signup failed")
                // Fallback for DB constraint issues if trigger already exists
                if (msg.contains("violates not-null constraint", ignoreCase = true) ||
                    msg.contains("first_name", ignoreCase = true)
                ) {
                    val extractedUid = UUID.nameUUIDFromBytes(email.toByteArray()).toString()
                    val authUser = SupabaseAuthUser(id = extractedUid, email = email)
                    lastSignedInUser = authUser
                    authUser
                } else {
                    throw Exception(msg)
                }
            }
        }

        fun currentUserOrNull(): SupabaseAuthUser? = lastSignedInUser

        fun currentSessionOrNull(): SupabaseUserSession? {
            val user = currentUserOrNull() ?: return null
            return SupabaseUserSession(user)
        }

        suspend fun signOut() {
            clearActiveSession(appContextRef)
        }

        sealed class UnusedPlaceholderToPreserveLineFlow
    }

    sealed class ProfileLookupResult {
        data class Found(val profile: Profile) : ProfileLookupResult()
        data object NotFound : ProfileLookupResult()
        data class Error(val message: String) : ProfileLookupResult()
    }

    /**
     * Strictly checks whether the authenticated user has an existing row in the `profiles`
     * database table matching their authenticated `uid`. Never auto-creates a profile, never
     * falls back to local caches, and distinguishes an explicit empty DB result (`NotFound`)
     * from a transient HTTP/network error (`Error`).
     */
    suspend fun fetchExistingDatabaseProfileForSignIn(
        uid: String,
        email: String
    ): ProfileLookupResult = withContext(Dispatchers.IO) {
        val cleanUid = uid.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanUid.isBlank() || !isValidUuid(cleanUid) || cleanEmail.isBlank()) {
            return@withContext ProfileLookupResult.NotFound
        }
        val (ok, code, rawBody) = executePostgrestQueryWithStatus(
            table = "profiles",
            filters = listOf(PostgrestFilter("id", "eq", cleanUid)),
            columns = "*",
            limit = 1
        )
        if (!ok) {
            return@withContext ProfileLookupResult.Error(
                if (code > 0) "Unable to verify your account right now. Please try again."
                else NO_INTERNET_MESSAGE
            )
        }
        if (rawBody.isNullOrBlank()) {
            return@withContext ProfileLookupResult.NotFound
        }
        val parsed = runCatching {
            val trimmed = rawBody.trim()
            if (trimmed.startsWith("[")) {
                json.decodeFromString<List<Profile>>(trimmed)
            } else if (trimmed.startsWith("{")) {
                listOf(json.decodeFromString<Profile>(trimmed))
            } else {
                emptyList()
            }
        }.getOrElse { parseErr ->
            Log.w("MEGA_LOGIN", "Failed to parse profiles sign-in verification row: ${parseErr.message}")
            return@withContext ProfileLookupResult.Error("Unable to verify your account right now. Please try again.")
        }
        val matched = parsed.firstOrNull { row ->
            row.id.trim().equals(cleanUid, ignoreCase = true)
        } ?: return@withContext ProfileLookupResult.NotFound
        ProfileLookupResult.Found(matched)
    }

    private val lenientJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    private suspend fun insertReturningJsonObject(
        table: String,
        payload: JsonObject
    ): JsonObject? = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext null
        ensureValidAccessToken(forceRefresh = false)
        val baseUrl = Supabase.supabaseUrl.trimEnd('/')
        val anonKey = Supabase.supabaseKey
        val url = "$baseUrl/rest/v1/$table"
        var activeToken = currentAccessToken ?: anonKey
        val bodyStr = payload.toString()

        withTimeoutOrNull(12000L) {
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(10000, TimeUnit.MILLISECONDS)
                    .writeTimeout(10000, TimeUnit.MILLISECONDS)
                    .readTimeout(10000, TimeUnit.MILLISECONDS)
                    .build()

                fun buildReq(tok: String): Request = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $tok")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .post(bodyStr.toRequestBody("application/json".toMediaType()))
                    .build()

                client.newCall(buildReq(activeToken)).execute().use { resp ->
                    var code = resp.code
                    var raw = resp.body?.string().orEmpty()
                    var ok = resp.isSuccessful
                    if (!ok && (code == 401 || code == 403 || raw.contains("jwt", ignoreCase = true))) {
                        val refreshed = ensureValidAccessToken(forceRefresh = true)
                        if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                            activeToken = refreshed
                            client.newCall(buildReq(activeToken)).execute().use { retryResp ->
                                code = retryResp.code
                                raw = retryResp.body?.string().orEmpty()
                                ok = retryResp.isSuccessful
                            }
                        }
                    }
                    if (!ok) {
                        lastInsertError = raw
                        Log.w("MEGA_POSTGREST", "insertReturning($table) failed ($code): $raw")
                        return@use null
                    }
                    val trimmed = raw.trim()
                    if (trimmed.startsWith("[")) {
                        lenientJson.parseToJsonElement(trimmed).jsonArray.firstOrNull()?.jsonObject
                    } else if (trimmed.startsWith("{")) {
                        lenientJson.parseToJsonElement(trimmed).jsonObject
                    } else {
                        null
                    }
                }
            }.getOrNull()
        }
    }

    private fun parseLiveStreamJson(obj: JsonObject): LiveStreamRow {
        val prof = obj["profiles"]?.takeIf { it is JsonObject }?.jsonObject
        val hostName = prof?.get("full_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: prof?.get("display_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: prof?.get("username")?.jsonPrimitive?.contentOrNull
        val hostUsername = prof?.get("username")?.jsonPrimitive?.contentOrNull
        val hostAvatar = prof?.get("avatar_url")?.jsonPrimitive?.contentOrNull
        val isVerified = (prof?.get("is_verified")?.jsonPrimitive?.booleanOrNull == true) ||
            (prof?.get("verified")?.jsonPrimitive?.booleanOrNull == true)
        return LiveStreamRow(
            id = obj["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            host_id = obj["host_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            title = obj["title"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            room_name = obj["room_name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            status = obj["status"]?.jsonPrimitive?.contentOrNull ?: "live",
            viewer_count = obj["viewer_count"]?.jsonPrimitive?.intOrNull ?: 0,
            started_at = obj["started_at"]?.jsonPrimitive?.contentOrNull,
            ended_at = obj["ended_at"]?.jsonPrimitive?.contentOrNull,
            host_name = hostName,
            host_username = hostUsername,
            host_avatar_url = hostAvatar,
            visibility = obj["visibility"]?.jsonPrimitive?.contentOrNull?.ifBlank { "followers" } ?: "followers",
            is_host_verified = isVerified
        )
    }

    fun parseIsoEpochMs(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        return runCatching { java.time.Instant.parse(iso.trim()).toEpochMilli() }.getOrElse {
            runCatching {
                java.time.OffsetDateTime.parse(iso.trim()).toInstant().toEpochMilli()
            }.getOrDefault(0L)
        }
    }

    suspend fun createLiveKitToken(
        roomName: String,
        identity: String,
        name: String,
        isHost: Boolean
    ): Result<LiveKitTokenResponse> = withContext(Dispatchers.IO) {
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            var activeToken = currentAccessToken ?: anonKey
            val url = "$baseUrl/functions/v1/create-livekit-token"
            val bodyJson = buildJsonObject {
                put("roomName", roomName)
                put("identity", identity)
                put("name", name)
                put("isHost", isHost)
            }.toString()

            val client = OkHttpClient.Builder()
                .connectTimeout(15000, TimeUnit.MILLISECONDS)
                .writeTimeout(15000, TimeUnit.MILLISECONDS)
                .readTimeout(15000, TimeUnit.MILLISECONDS)
                .build()

            fun buildReq(token: String): Request = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(buildReq(activeToken)).execute().use { resp ->
                var code = resp.code
                var raw = resp.body?.string().orEmpty()
                var ok = resp.isSuccessful
                if (!ok && (code == 401 || code == 403 || raw.contains("jwt", ignoreCase = true))) {
                    val refreshed = ensureValidAccessToken(forceRefresh = true)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        activeToken = refreshed
                        client.newCall(buildReq(activeToken)).execute().use { retryResp ->
                            code = retryResp.code
                            raw = retryResp.body?.string().orEmpty()
                            ok = retryResp.isSuccessful
                        }
                    }
                }
                if (!ok) {
                    throw IllegalStateException("create-livekit-token failed ($code): $raw")
                }
                val parsed = lenientJson.decodeFromString<LiveKitTokenResponse>(raw)
                if (parsed.token.isBlank() || parsed.url.isBlank()) {
                    throw IllegalStateException("Missing token or url in LiveKit token response")
                }
                parsed
            }
        }
    }

    suspend fun sendLivePush(
        hostId: String,
        liveId: String,
        roomName: String,
        title: String,
        visibility: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            var activeToken = currentAccessToken ?: anonKey
            val safeHost = ensureValidUuidString(hostId)
            val cleanTitle = title.ifBlank { "Live now" }
            val safeVisibility = visibility.ifBlank { "followers" }
            val url = "$baseUrl/functions/v1/send-live-push"
            val bodyJson = buildJsonObject {
                put("host_id", safeHost)
                put("live_id", liveId)
                put("room_name", roomName)
                put("title", cleanTitle)
                put("visibility", safeVisibility)
            }.toString()
            val client = OkHttpClient.Builder()
                .connectTimeout(12000, TimeUnit.MILLISECONDS)
                .writeTimeout(12000, TimeUnit.MILLISECONDS)
                .readTimeout(12000, TimeUnit.MILLISECONDS)
                .build()

            fun buildReq(token: String) = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(buildReq(activeToken)).execute().use { resp ->
                var code = resp.code
                var raw = resp.body?.string().orEmpty()
                var ok = resp.isSuccessful
                if (!ok && (code == 401 || code == 403 || raw.contains("jwt", ignoreCase = true))) {
                    val refreshed = ensureValidAccessToken(forceRefresh = true)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        activeToken = refreshed
                        client.newCall(buildReq(activeToken)).execute().use { retryResp ->
                            code = retryResp.code
                            raw = retryResp.body?.string().orEmpty()
                            ok = retryResp.isSuccessful
                        }
                    }
                }
                val jsonObj = runCatching { lenientJson.parseToJsonElement(raw).jsonObject }.getOrNull()
                val okFlag = jsonObj?.get("ok")?.jsonPrimitive?.booleanOrNull
                if (ok && okFlag != false) {
                    val followerCount = jsonObj?.get("sent")?.jsonPrimitive?.intOrNull
                        ?: jsonObj?.get("count")?.jsonPrimitive?.intOrNull
                        ?: jsonObj?.get("sent_count")?.jsonPrimitive?.intOrNull
                        ?: jsonObj?.get("recipients")?.jsonPrimitive?.intOrNull
                        ?: jsonObj?.get("followers_count")?.jsonPrimitive?.intOrNull
                        ?: jsonObj?.get("delivered")?.jsonPrimitive?.intOrNull
                        ?: 0
                    val msg = "Live push sent to $followerCount followers!"
                    Log.d("MEGA_LIVE", msg)
                    println(msg)
                    true
                } else {
                    Log.w("MEGA_LIVE", "send-live-push ($code): $raw")
                    false
                }
            }
        }.getOrElse { e ->
            Log.w("MEGA_LIVE", "send-live-push failed: ${e.message}")
            false
        }
    }

    suspend fun sendCallPush(
        receiverId: String,
        callerId: String,
        callerName: String,
        callerAvatar: String,
        callId: String,
        roomName: String,
        type: String,
        mode: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            var activeToken = currentAccessToken ?: anonKey
            val url = "$baseUrl/functions/v1/send-call-push"
            val bodyJson = buildJsonObject {
                put("receiver_id", receiverId)
                put("caller_id", callerId)
                put("caller_name", callerName)
                put("caller_avatar", callerAvatar)
                put("call_id", callId)
                put("room_name", roomName)
                put("type", type)
                put("mode", mode)
            }.toString()
            val client = OkHttpClient.Builder()
                .connectTimeout(10000, TimeUnit.MILLISECONDS)
                .writeTimeout(10000, TimeUnit.MILLISECONDS)
                .readTimeout(10000, TimeUnit.MILLISECONDS)
                .build()

            fun buildReq(token: String) = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(buildReq(activeToken)).execute().use { resp ->
                var code = resp.code
                var raw = resp.body?.string().orEmpty()
                var ok = resp.isSuccessful
                if (!ok && (code == 401 || code == 403 || raw.contains("jwt", ignoreCase = true))) {
                    val refreshed = ensureValidAccessToken(forceRefresh = true)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        activeToken = refreshed
                        client.newCall(buildReq(activeToken)).execute().use { retryResp ->
                            code = retryResp.code
                            raw = retryResp.body?.string().orEmpty()
                            ok = retryResp.isSuccessful
                        }
                    }
                }
                Log.d("CALL_DEBUG", "send-call-push HTTP $code ok=$ok mode=$mode receiver=$receiverId callId=$callId body=$raw")
                ok
            }
        }.getOrElse { e ->
            Log.w("CALL_DEBUG", "send-call-push failed mode=$mode receiver=$receiverId callId=$callId: ${e.message}")
            false
        }
    }

    suspend fun sendRealtimeBroadcast(
        topic: String,
        event: String,
        payload: JsonObject
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext false
        ensureValidAccessToken(forceRefresh = false)
        val baseUrl = Supabase.supabaseUrl.trimEnd('/')
        val anonKey = Supabase.supabaseKey
        val activeToken = currentAccessToken ?: anonKey
        val url = "$baseUrl/realtime/v1/api/broadcast"
        val bodyJson = buildJsonObject {
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("topic", topic)
                    put("event", event)
                    put("payload", payload)
                })
            })
        }.toString()

        withTimeoutOrNull(8000L) {
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(8000, TimeUnit.MILLISECONDS)
                    .writeTimeout(8000, TimeUnit.MILLISECONDS)
                    .readTimeout(8000, TimeUnit.MILLISECONDS)
                    .build()
                val req = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $activeToken")
                    .header("Content-Type", "application/json")
                    .post(bodyJson.toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
        } ?: false
    }

    suspend fun createCallRecord(
        callerId: String,
        receiverId: String,
        type: String,
        roomName: String,
        callId: String = ""
    ): CallRecordRow? = withContext(Dispatchers.IO) {
        val safeCaller = ensureValidUuidString(callerId)
        val safeReceiver = ensureValidUuidString(receiverId)
        val nowIso = runCatching { java.time.Instant.now().toString() }.getOrElse { "" }
        val payload = buildJsonObject {
            if (callId.isNotBlank() && isValidUuid(callId.trim())) put("id", callId.trim())
            put("caller_id", safeCaller)
            put("receiver_id", safeReceiver)
            put("type", type)
            put("status", "ringing")
            put("room_name", roomName)
            if (nowIso.isNotBlank()) put("started_at", nowIso)
        }
        val inserted = insertReturningJsonObject("calls", payload)
        if (inserted != null) {
            runCatching {
                lenientJson.decodeFromJsonElement<CallRecordRow>(inserted)
            }.getOrNull()
        } else null
    }

    suspend fun updateCallStatus(
        callId: String,
        status: String,
        endedAt: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (callId.isBlank()) return@withContext false
        val updates = mutableMapOf<String, Any?>("status" to status)
        if (!endedAt.isNullOrBlank()) {
            updates["ended_at"] = endedAt
        }
        from("calls").update(updates) {
            filter { eq("id", callId) }
        }
    }

    suspend fun deleteCloudinaryAssets(publicIds: List<String>): Boolean = withContext(Dispatchers.IO) {
        val uniqueIds = publicIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (uniqueIds.isEmpty() || !isConfigured()) return@withContext false
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            var activeToken = currentAccessToken ?: anonKey
            val bodyJson = buildJsonObject {
                put("public_id", uniqueIds.first())
                putJsonArray("public_ids") {
                    uniqueIds.forEach { add(JsonPrimitive(it)) }
                }
            }.toString()
            val client = OkHttpClient.Builder()
                .connectTimeout(12000, TimeUnit.MILLISECONDS)
                .writeTimeout(12000, TimeUnit.MILLISECONDS)
                .readTimeout(12000, TimeUnit.MILLISECONDS)
                .build()
            val functionNames = listOf("delete-cloudinary", "cloudinary-delete")
            for (fnName in functionNames) {
                val url = "$baseUrl/functions/v1/$fnName"
                fun buildReq(token: String) = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .post(bodyJson.toRequestBody("application/json".toMediaType()))
                    .build()
                val ok = runCatching {
                    client.newCall(buildReq(activeToken)).execute().use { resp ->
                        if (resp.code == 401 || resp.code == 403) {
                            val refreshed = ensureValidAccessToken(forceRefresh = true)
                            if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                                activeToken = refreshed
                                return@use client.newCall(buildReq(activeToken)).execute().use { it.isSuccessful }
                            }
                        }
                        resp.isSuccessful
                    }
                }.getOrDefault(false)
                if (ok) return@runCatching true
            }
            false
        }.getOrDefault(false)
    }

    suspend fun deleteImageKitAssets(fileIds: List<String>): Pair<Int, String> = withContext(Dispatchers.IO) {
        val uniqueIds = fileIds
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            .distinct()
        if (uniqueIds.isEmpty()) {
            android.util.Log.w("ImageKitDebug", "imagekit-delete skipped: no fileId provided")
            return@withContext (400 to "No ImageKit file IDs provided")
        }
        if (!isConfigured()) return@withContext (503 to "Supabase not configured")
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            var activeToken = currentAccessToken?.takeIf { it.isNotBlank() }
                ?: return@runCatching (401 to "Missing authenticated Supabase session")
            val client = OkHttpClient.Builder()
                .connectTimeout(12000, TimeUnit.MILLISECONDS)
                .writeTimeout(12000, TimeUnit.MILLISECONDS)
                .readTimeout(12000, TimeUnit.MILLISECONDS)
                .build()
            val url = "$baseUrl/functions/v1/imagekit-delete"
            fun buildReq(token: String, payload: String) = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()

            var lastSuccessCode = 200
            var lastFailure: Pair<Int, String>? = null
            var deletedCount = 0

            for (fileId in uniqueIds) {
                val bodyJson = buildJsonObject {
                    put("file_id", fileId)
                    putJsonArray("file_ids") { add(JsonPrimitive(fileId)) }
                }.toString()
                val result = runCatching {
                    client.newCall(buildReq(activeToken, bodyJson)).execute().use { resp ->
                        val respBody = resp.body?.string().orEmpty()
                        if (resp.code == 401 || resp.code == 403) {
                            val refreshed = ensureValidAccessToken(forceRefresh = true)
                            if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                                activeToken = refreshed
                                return@use client.newCall(buildReq(activeToken, bodyJson)).execute().use { r2 ->
                                    r2.code to r2.body?.string().orEmpty()
                                }
                            }
                        }
                        resp.code to respBody
                    }
                }.getOrElse { e ->
                    0 to (e.message ?: "ImageKit delete exception")
                }

                if (result.first in 200..299) {
                    deletedCount++
                    lastSuccessCode = result.first
                } else {
                    lastFailure = result
                    android.util.Log.w(
                        "ImageKitDebug",
                        "imagekit-delete failed for fileId=$fileId HTTP ${result.first}: ${result.second.take(200)}"
                    )
                }
            }

            if (deletedCount == uniqueIds.size) {
                lastSuccessCode to "Deleted $deletedCount/${uniqueIds.size} file(s)"
            } else {
                val fail = lastFailure ?: (500 to "Partial delete ($deletedCount/${uniqueIds.size})")
                fail.first to "Deleted $deletedCount/${uniqueIds.size}: ${fail.second}"
            }
        }.getOrElse { e ->
            0 to (e.message ?: "ImageKit delete exception")
        }
    }

    suspend fun fetchCallById(callId: String): CallRecordRow? = withContext(Dispatchers.IO) {
        val cleanId = callId.trim()
        if (cleanId.isBlank() || !isConfigured()) return@withContext null
        runCatching {
            from("calls").select("*") {
                filter { eq("id", cleanId) }
                limit(1)
            }.decodeList<CallRecordRow>().firstOrNull()
        }.getOrNull()
    }

    suspend fun fetchPendingIncomingCalls(receiverId: String): List<CallRecordRow> = withContext(Dispatchers.IO) {
        val safeReceiver = ensureValidUuidString(receiverId)
        if (safeReceiver.isBlank()) return@withContext emptyList()
        from("calls").select("*") {
            filter {
                eq("receiver_id", safeReceiver)
                eq("status", "ringing")
            }
            order("started_at", ascending = false)
            limit(5)
        }.decodeList<CallRecordRow>()
    }

    suspend fun fetchCallsHistoryForUser(userId: String, limit: Int = 60): List<CallRecordRow> = withContext(Dispatchers.IO) {
        val safeUid = ensureValidUuidString(userId)
        if (safeUid.isBlank()) return@withContext emptyList()
        from("calls").select("*") {
            filter {
                or {
                    eq("caller_id", safeUid)
                    eq("receiver_id", safeUid)
                }
            }
            order("started_at", ascending = false)
            limit(limit)
        }.decodeList<CallRecordRow>()
    }

    suspend fun createLiveStream(
        hostId: String,
        title: String,
        roomName: String,
        visibility: String = "followers"
    ): LiveStreamRow? = withContext(Dispatchers.IO) {
        val safeHost = ensureValidUuidString(hostId)
        val nowIso = runCatching { java.time.Instant.now().toString() }.getOrElse { "" }
        val payload = buildJsonObject {
            put("host_id", safeHost)
            put("title", title.ifBlank { "Live now" })
            put("room_name", roomName)
            put("status", "live")
            put("viewer_count", 0)
            put("visibility", visibility.ifBlank { "followers" })
            if (nowIso.isNotBlank()) put("started_at", nowIso)
        }
        val inserted = insertReturningJsonObject("live_streams", payload)
        if (inserted != null) parseLiveStreamJson(inserted) else null
    }

    suspend fun endLiveStream(liveId: String): Boolean = withContext(Dispatchers.IO) {
        if (liveId.isBlank()) return@withContext false
        val nowIso = runCatching { java.time.Instant.now().toString() }.getOrElse { "" }
        val updates = mutableMapOf<String, Any?>("status" to "ended")
        if (nowIso.isNotBlank()) updates["ended_at"] = nowIso
        from("live_streams").update(updates) {
            filter { eq("id", liveId) }
        }
    }

    suspend fun fetchActiveLiveStreams(): List<LiveStreamRow> = withContext(Dispatchers.IO) {
        val joined = runCatching {
            from("live_streams").select("*,profiles:host_id(full_name,display_name,username,avatar_url,is_verified)") {
                filter { eq("status", "live") }
                order("started_at", ascending = false)
                limit(25)
            }.decodeList<JsonObject>()
        }.getOrDefault(emptyList())
        if (joined.isNotEmpty()) {
            return@withContext joined
                .map { parseLiveStreamJson(it) }
                .filter { it.status.equals("live", ignoreCase = true) && it.ended_at.isNullOrBlank() }
        }
        val plain = from("live_streams").select("*") {
            filter { eq("status", "live") }
            order("started_at", ascending = false)
            limit(25)
        }.decodeList<JsonObject>()
        plain
            .map { parseLiveStreamJson(it) }
            .filter { it.status.equals("live", ignoreCase = true) && it.ended_at.isNullOrBlank() }
    }

    suspend fun fetchLiveStreamById(liveId: String): LiveStreamRow? = withContext(Dispatchers.IO) {
        if (liveId.isBlank()) return@withContext null
        val row = from("live_streams").select("*") {
            filter { eq("id", liveId) }
            limit(1)
        }.decodeSingleOrNull<JsonObject>()
        row?.let { parseLiveStreamJson(it) }
    }

    suspend fun adjustLiveViewerCount(liveId: String, delta: Int): Int? = withContext(Dispatchers.IO) {
        if (liveId.isBlank()) return@withContext null
        val current = fetchLiveStreamById(liveId)?.viewer_count ?: 0
        val nextCount = (current + delta).coerceAtLeast(0)
        val ok = from("live_streams").update(mapOf("viewer_count" to nextCount)) {
            filter { eq("id", liveId) }
        }
        if (ok) nextCount else null
    }

    suspend fun insertLiveComment(
        liveId: String,
        userId: String,
        text: String
    ): LiveCommentRow? = withContext(Dispatchers.IO) {
        if (liveId.isBlank() || text.isBlank()) return@withContext null
        val safeLive = ensureValidUuidString(liveId)
        val safeUser = ensureValidUuidString(userId)
        val payload = buildJsonObject {
            put("live_id", safeLive)
            put("user_id", safeUser)
            put("text", text.trim())
        }
        val inserted = insertReturningJsonObject("live_comments", payload)
        if (inserted != null) {
            parseLiveCommentJson(inserted)
        } else null
    }

    private fun parseLiveCommentJson(obj: JsonObject): LiveCommentRow {
        val prof = obj["profiles"]?.takeIf { it is JsonObject }?.jsonObject
        val textVal = obj["text"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: obj["content"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val fullName = prof?.get("full_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: prof?.get("display_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: obj["full_name"]?.jsonPrimitive?.contentOrNull
        val username = prof?.get("username")?.jsonPrimitive?.contentOrNull
            ?: obj["username"]?.jsonPrimitive?.contentOrNull
        val avatarUrl = prof?.get("avatar_url")?.jsonPrimitive?.contentOrNull
            ?: obj["avatar_url"]?.jsonPrimitive?.contentOrNull
        return LiveCommentRow(
            id = obj["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            live_id = obj["live_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            user_id = obj["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            text = textVal,
            created_at = obj["created_at"]?.jsonPrimitive?.contentOrNull,
            full_name = fullName,
            username = username,
            avatar_url = avatarUrl
        )
    }

    suspend fun fetchLiveComments(liveId: String): List<LiveCommentRow> = withContext(Dispatchers.IO) {
        if (liveId.isBlank()) return@withContext emptyList()
        val joined = runCatching {
            from("live_comments").select("*,profiles:user_id(full_name,display_name,username,avatar_url)") {
                filter { eq("live_id", liveId) }
                order("created_at", ascending = true)
                limit(80)
            }.decodeList<JsonObject>()
        }.getOrDefault(emptyList())
        if (joined.isNotEmpty()) {
            return@withContext joined.map { parseLiveCommentJson(it) }
        }
        from("live_comments").select("*") {
            filter { eq("live_id", liveId) }
            order("created_at", ascending = true)
            limit(80)
        }.decodeList<JsonObject>().map { parseLiveCommentJson(it) }
    }

    suspend fun fetchLiveCommentCount(liveId: String): Int = withContext(Dispatchers.IO) {
        if (liveId.isBlank()) return@withContext 0
        from("live_comments").count {
            filter { eq("live_id", liveId) }
        }.toInt()
    }

    suspend fun insertLiveHeart(liveId: String, userId: String): Boolean = withContext(Dispatchers.IO) {
        if (liveId.isBlank()) return@withContext false
        from("live_hearts").insert(
            mapOf(
                "live_id" to ensureValidUuidString(liveId),
                "user_id" to ensureValidUuidString(userId)
            )
        )
    }

    suspend fun fetchLiveHeartCount(liveId: String): Int = withContext(Dispatchers.IO) {
        if (liveId.isBlank()) return@withContext 0
        from("live_hearts").count {
            filter { eq("live_id", liveId) }
        }.toInt()
    }

    suspend fun fetchFollowerCount(hostId: String): Int = withContext(Dispatchers.IO) {
        if (hostId.isBlank()) return@withContext 0
        val safeHost = ensureValidUuidString(hostId)
        from("follows").count {
            filter { eq("following_id", safeHost) }
        }.toInt()
    }

    class StorageClient {
        fun from(bucket: String): StorageBucketClient = StorageBucketClient(bucket)
    }

    class StorageBucketClient(private val bucket: String) {
        suspend fun upload(
            path: String,
            bytes: ByteArray,
            upsert: Boolean = true,
            contentType: String = "image/jpeg"
        ): Boolean = withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext false
            if (bucket.trim().equals("chat-media", ignoreCase = true)) {
                lastStorageError = "Bucket 'chat-media' is locked/private and disabled."
                Log.e("MEGA_STORAGE", lastStorageError!!)
                return@withContext false
            }
            lastStorageError = null
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val cleanPath = path.trimStart('/')
            val uploadUrl = "$baseUrl/storage/v1/object/$bucket/$cleanPath"
            val timeoutMs = if (bytes.size > 1_500_000 || contentType.startsWith("video/", ignoreCase = true)) {
                120_000L
            } else {
                30_000L
            }
            withTimeoutOrNull(timeoutMs) {
                runCatching {
                    val client = OkHttpClient.Builder()
                        .connectTimeout(15000, TimeUnit.MILLISECONDS)
                        .writeTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                        .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                        .build()
                    val mediaType = runCatching { contentType.toMediaType() }
                        .getOrElse { "application/octet-stream".toMediaType() }

                    fun executeUpload(authToken: String): Pair<Boolean, String?> {
                        val request = Request.Builder()
                            .url(uploadUrl)
                            .header("apikey", anonKey)
                            .header("Authorization", "Bearer $authToken")
                            .header("x-upsert", upsert.toString())
                            .post(bytes.toRequestBody(mediaType))
                            .build()
                        return client.newCall(request).execute().use { response ->
                            appContextRef?.let { ctx ->
                                com.example.cache.LocalStorageAndNetworkManager.recordSentBytes(
                                    ctx,
                                    bytes.size.toLong(),
                                    com.example.cache.TrafficCategory.MEDIA
                                )
                            }
                            val bodyText = response.body?.string()
                            if (!response.isSuccessful) {
                                Log.e("MEGA_STORAGE", "Upload to $bucket/$cleanPath failed (${response.code}): $bodyText")
                            }
                            response.isSuccessful to "${response.code}:$bodyText"
                        }
                    }

                    val firstToken = currentAccessToken ?: anonKey
                    var (ok, errInfo) = executeUpload(firstToken)
                    if (!ok && errInfo != null && (
                            errInfo.startsWith("401:") ||
                            errInfo.startsWith("403:") ||
                            errInfo.contains("Unauthorized", ignoreCase = true) ||
                            errInfo.contains("AccessDenied", ignoreCase = true) ||
                            errInfo.contains("row-level security", ignoreCase = true) ||
                            errInfo.contains("jwt", ignoreCase = true)
                        )
                    ) {
                        val refreshed = ensureValidAccessToken(forceRefresh = true)
                        if (!refreshed.isNullOrBlank() && refreshed != firstToken) {
                            val retryResult = executeUpload(refreshed)
                            ok = retryResult.first
                            errInfo = retryResult.second
                        }
                    }
                    if (!ok) {
                        lastStorageError = errInfo
                    }
                    ok
                }.onFailure { e ->
                    lastStorageError = e.message
                    Log.e("MEGA_STORAGE", "Upload exception for $bucket/$cleanPath: ${e.message}", e)
                }.getOrDefault(false)
            } ?: false
        }

        suspend fun uploadFile(
            path: String,
            file: java.io.File,
            upsert: Boolean = true,
            contentType: String = "video/mp4"
        ): Boolean = withContext(Dispatchers.IO) {
            if (!isConfigured() || !file.exists() || file.length() <= 0L) return@withContext false
            if (bucket.trim().equals("chat-media", ignoreCase = true)) {
                lastStorageError = "Bucket 'chat-media' is locked/private and disabled."
                Log.e("MEGA_STORAGE", lastStorageError!!)
                return@withContext false
            }
            lastStorageError = null
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val cleanPath = path.trimStart('/')
            val uploadUrl = "$baseUrl/storage/v1/object/$bucket/$cleanPath"
            val timeoutMs = 180_000L
            withTimeoutOrNull(timeoutMs) {
                runCatching {
                    val client = OkHttpClient.Builder()
                        .connectTimeout(20000, TimeUnit.MILLISECONDS)
                        .writeTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                        .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
                        .build()
                    val mediaType = runCatching { contentType.toMediaType() }
                        .getOrElse { "application/octet-stream".toMediaType() }

                    fun executeUpload(authToken: String): Pair<Boolean, String?> {
                        val request = Request.Builder()
                            .url(uploadUrl)
                            .header("apikey", anonKey)
                            .header("Authorization", "Bearer $authToken")
                            .header("x-upsert", upsert.toString())
                            .post(file.asRequestBody(mediaType))
                            .build()
                        return client.newCall(request).execute().use { response ->
                            appContextRef?.let { ctx ->
                                com.example.cache.LocalStorageAndNetworkManager.recordSentBytes(
                                    ctx,
                                    file.length(),
                                    com.example.cache.TrafficCategory.MEDIA
                                )
                            }
                            val bodyText = response.body?.string()
                            if (!response.isSuccessful) {
                                Log.e("MEGA_STORAGE", "File upload to $bucket/$cleanPath failed (${response.code}): $bodyText")
                            }
                            response.isSuccessful to "${response.code}:$bodyText"
                        }
                    }

                    val firstToken = currentAccessToken ?: anonKey
                    var (ok, errInfo) = executeUpload(firstToken)
                    if (!ok && errInfo != null && (
                            errInfo.startsWith("401:") ||
                            errInfo.startsWith("403:") ||
                            errInfo.contains("Unauthorized", ignoreCase = true) ||
                            errInfo.contains("AccessDenied", ignoreCase = true) ||
                            errInfo.contains("row-level security", ignoreCase = true) ||
                            errInfo.contains("jwt", ignoreCase = true)
                        )
                    ) {
                        val refreshed = ensureValidAccessToken(forceRefresh = true)
                        if (!refreshed.isNullOrBlank() && refreshed != firstToken) {
                            val retryResult = executeUpload(refreshed)
                            ok = retryResult.first
                            errInfo = retryResult.second
                        }
                    }
                    if (!ok) {
                        lastStorageError = errInfo
                    }
                    ok
                }.onFailure { e ->
                    lastStorageError = e.message
                    Log.e("MEGA_STORAGE", "File upload exception for $bucket/$cleanPath: ${e.message}", e)
                }.getOrDefault(false)
            } ?: false
        }

        suspend fun remove(paths: List<String>): Boolean = withContext(Dispatchers.IO) {
            val cleanPaths = paths
                .map { it.substringBefore("?").substringBefore("#").trimStart('/').trim() }
                .filter { it.isNotBlank() }
                .distinct()
            if (cleanPaths.isEmpty()) return@withContext true
            if (!isConfigured()) return@withContext false
            lastStorageError = null
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val removeUrl = "$baseUrl/storage/v1/object/$bucket"
            val payloadJson = buildJsonObject {
                put("prefixes", JsonArray(cleanPaths.map { JsonPrimitive(it) }))
            }.toString()

            withTimeoutOrNull(30_000L) {
                runCatching {
                    val client = OkHttpClient.Builder()
                        .connectTimeout(15000, TimeUnit.MILLISECONDS)
                        .writeTimeout(30000, TimeUnit.MILLISECONDS)
                        .readTimeout(30000, TimeUnit.MILLISECONDS)
                        .build()
                    val jsonMediaType = "application/json; charset=utf-8".toMediaType()

                    fun executeRemove(authToken: String): Pair<Boolean, String?> {
                        val request = Request.Builder()
                            .url(removeUrl)
                            .header("apikey", anonKey)
                            .header("Authorization", "Bearer $authToken")
                            .delete(payloadJson.toRequestBody(jsonMediaType))
                            .build()
                        return client.newCall(request).execute().use { response ->
                            val bodyText = response.body?.string()
                            if (!response.isSuccessful) {
                                Log.e("MEGA_STORAGE", "Remove from $bucket ($cleanPaths) failed (${response.code}): $bodyText")
                            } else {
                                Log.d("MEGA_STORAGE", "Removed from $bucket: $cleanPaths")
                            }
                            response.isSuccessful to "${response.code}:$bodyText"
                        }
                    }

                    val firstToken = currentAccessToken ?: anonKey
                    var (ok, errInfo) = executeRemove(firstToken)
                    if (!ok && errInfo != null && (
                            errInfo.startsWith("401:") ||
                            errInfo.startsWith("403:") ||
                            errInfo.contains("Unauthorized", ignoreCase = true) ||
                            errInfo.contains("AccessDenied", ignoreCase = true) ||
                            errInfo.contains("row-level security", ignoreCase = true) ||
                            errInfo.contains("jwt", ignoreCase = true)
                        )
                    ) {
                        val refreshed = ensureValidAccessToken(forceRefresh = true)
                        if (!refreshed.isNullOrBlank() && refreshed != firstToken) {
                            val retryResult = executeRemove(refreshed)
                            ok = retryResult.first
                            errInfo = retryResult.second
                        }
                    }
                    if (!ok) {
                        lastStorageError = errInfo
                    }
                    ok
                }.onFailure { e ->
                    lastStorageError = e.message
                    Log.e("MEGA_STORAGE", "Remove exception for $bucket ($cleanPaths): ${e.message}", e)
                }.getOrDefault(false)
            } ?: false
        }

        suspend fun downloadBytes(
            path: String,
            onProgress: ((downloadedBytes: Long, totalBytes: Long) -> Unit)? = null
        ): Result<ByteArray> = withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext Result.failure(IllegalStateException("Supabase not configured"))
            lastStorageError = null
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val cleanPath = path.trimStart('/')
            val objectUrl = "$baseUrl/storage/v1/object/authenticated/$bucket/$cleanPath"
            val client = OkHttpClient.Builder()
                .connectTimeout(20_000, TimeUnit.MILLISECONDS)
                .writeTimeout(60_000, TimeUnit.MILLISECONDS)
                .readTimeout(180_000, TimeUnit.MILLISECONDS)
                .build()

            fun executeDownload(authToken: String, url: String): Triple<Int, ByteArray?, String?> {
                val request = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $authToken")
                    .get()
                    .build()
                return client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val err = response.body?.string()
                        return@use Triple(response.code, null, err)
                    }
                    val body = response.body ?: return@use Triple(500, null, "Empty response body")
                    val total = body.contentLength().coerceAtLeast(0L)
                    val baos = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(16 * 1024)
                    var readTotal = 0L
                    body.byteStream().use { input ->
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            baos.write(buf, 0, n)
                            readTotal += n
                            onProgress?.invoke(readTotal, total)
                        }
                    }
                    val bytes = baos.toByteArray()
                    appContextRef?.let { ctx ->
                        com.example.cache.LocalStorageAndNetworkManager.recordReceivedBytes(
                            ctx,
                            bytes.size.toLong(),
                            com.example.cache.TrafficCategory.MEDIA
                        )
                    }
                    Triple(response.code, bytes, null)
                }
            }

            runCatching {
                val firstToken = currentAccessToken ?: anonKey
                var (code, bytes, err) = executeDownload(firstToken, objectUrl)
                if (code == 401 || code == 403) {
                    val refreshed = ensureValidAccessToken(forceRefresh = true)
                    if (!refreshed.isNullOrBlank() && refreshed != firstToken) {
                        val retry = executeDownload(refreshed, objectUrl)
                        code = retry.first
                        bytes = retry.second
                        err = retry.third
                    }
                }
                if (code == 404 || code == 400) {
                    val fallbackUrl = "$baseUrl/storage/v1/object/$bucket/$cleanPath"
                    val token = currentAccessToken ?: anonKey
                    val fb = executeDownload(token, fallbackUrl)
                    code = fb.first
                    bytes = fb.second
                    err = fb.third
                }
                if (code in 200..299 && bytes != null) {
                    bytes
                } else {
                    lastStorageError = "$code:${err.orEmpty()}"
                    error("Storage download failed ($code): ${err.orEmpty()}")
                }
            }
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

        suspend fun upsert(row: Map<String, Any?>, onConflict: String? = null): Boolean = insert(row, onConflict)

        private fun anyToJsonElement(value: Any?, tableName: String = table, key: String = ""): JsonElement {
            return when (value) {
                null -> JsonNull
                is JsonElement -> value
                is String -> JsonPrimitive(if (tableName.isNotBlank() && key.isNotBlank()) sanitizeUuidColumnValue(tableName, key, value) else value)
                is Number -> JsonPrimitive(value)
                is Boolean -> JsonPrimitive(value)
                is Iterable<*> -> JsonArray(value.map { anyToJsonElement(it, "", "") })
                is Array<*> -> JsonArray(value.map { anyToJsonElement(it, "", "") })
                is Map<*, *> -> JsonObject(value.entries.associate { (mk, mv) ->
                    mk.toString() to anyToJsonElement(mv, "", "")
                })
                else -> JsonPrimitive(value.toString())
            }
        }

        suspend fun insert(row: Map<String, Any?>, onConflict: String? = null): Boolean =
            insertWithError(row, onConflict).first

        suspend fun insertWithError(
            row: Map<String, Any?>,
            onConflict: String? = null
        ): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
            if (table != "push_subscriptions" && missingRemoteTables.contains(table)) {
                val msg = "Table '$table' is currently disabled after schema/access failure"
                lastInsertError = msg
                return@withContext false to msg
            }
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val token = SupabaseClient.currentAccessToken ?: anonKey
            val knownMissingCols = missingColumnsByTable[table]
            val jsonMap = mutableMapOf<String, JsonElement>()
            for ((k, v) in row) {
                if (knownMissingCols != null && k in knownMissingCols) continue
                jsonMap[k] = anyToJsonElement(v, table, k)
            }
            if (table == "profiles") {
                val rawId = (jsonMap["id"] as? JsonPrimitive)?.content.orEmpty()
                val targetUid = if (rawId.isNotBlank()) ensureValidUuidString(rawId) else (SupabaseClient.auth.currentUserOrNull()?.id ?: java.util.UUID.randomUUID().toString())
                jsonMap["id"] = JsonPrimitive(targetUid)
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

                // Preserve real signup dob; never overwrite or inject fake 2000-01-01
                val dobPrimitive = jsonMap["dob"] as? JsonPrimitive
                val rawDob = dobPrimitive?.content?.trim().orEmpty()
                if (rawDob.isBlank() || rawDob == "null") {
                    jsonMap.remove("dob")
                }

                // Ensure country is NOT null (avoids 23502 not-null constraint)
                val countryPrimitive = jsonMap["country"] as? JsonPrimitive
                val rawCountry = countryPrimitive?.content?.trim().orEmpty()
                if (rawCountry.isBlank() || rawCountry == "null") {
                    jsonMap["country"] = JsonPrimitive("Botswana")
                }
            }
            if (table == "stories") {
                val rawUid = (jsonMap["user_id"] as? JsonPrimitive)?.content.orEmpty()
                if (rawUid.isNotBlank()) {
                    jsonMap["user_id"] = JsonPrimitive(ensureValidUuidString(rawUid))
                }
                val rawId = (jsonMap["id"] as? JsonPrimitive)?.content.orEmpty()
                if (rawId.isNotBlank()) {
                    jsonMap["id"] = JsonPrimitive(ensureValidUuidString(rawId))
                }
                val rawSl = (jsonMap["share_link_id"] as? JsonPrimitive)?.content.orEmpty()
                if (rawSl.isNotBlank() && !isValidUuid(rawSl)) {
                    jsonMap["share_link_id"] = JsonPrimitive(ensureValidUuidString(rawSl))
                }
            }
            if (table == "comments") {
                val rawUid = (jsonMap["user_id"] as? JsonPrimitive)?.content.orEmpty()
                if (rawUid.isNotBlank()) {
                    jsonMap["user_id"] = JsonPrimitive(ensureValidUuidString(rawUid))
                }
                val commentText = (jsonMap["content"] as? JsonPrimitive)?.content
                    ?: (jsonMap["text"] as? JsonPrimitive)?.content
                    ?: ""
                jsonMap["content"] = JsonPrimitive(commentText)
                jsonMap.remove("text")
            }
            if (table == "messages") {
                val rawSender = (jsonMap["sender_id"] as? JsonPrimitive)?.content.orEmpty()
                if (rawSender.isNotBlank()) {
                    jsonMap["sender_id"] = JsonPrimitive(ensureValidUuidString(rawSender))
                }
                val rawReceiver = (jsonMap["receiver_id"] as? JsonPrimitive)?.content.orEmpty()
                if (rawReceiver.isNotBlank()) {
                    jsonMap["receiver_id"] = JsonPrimitive(ensureValidUuidString(rawReceiver))
                }
                val rawId = (jsonMap["id"] as? JsonPrimitive)?.content.orEmpty()
                if (rawId.isNotBlank()) {
                    jsonMap["id"] = JsonPrimitive(ensureValidUuidString(rawId))
                }
            }
            if (table == "story_mentions") {
                val rawSid = (jsonMap["story_id"] as? JsonPrimitive)?.content.orEmpty()
                if (rawSid.isNotBlank()) {
                    jsonMap["story_id"] = JsonPrimitive(ensureValidUuidString(rawSid))
                }
                val rawMuid = (jsonMap["mentioned_user_id"] as? JsonPrimitive)?.content.orEmpty()
                if (rawMuid.isNotBlank()) {
                    jsonMap["mentioned_user_id"] = JsonPrimitive(ensureValidUuidString(rawMuid))
                }
                jsonMap.remove("name")
            }
            val payload = JsonObject(jsonMap).toString()
            val url = when {
                onConflict != null -> "$baseUrl/rest/v1/$table?on_conflict=$onConflict"
                table == "push_subscriptions" -> "$baseUrl/rest/v1/push_subscriptions"
                table == "post_likes" -> "$baseUrl/rest/v1/post_likes?on_conflict=post_id,user_id"
                table == "comment_likes" -> "$baseUrl/rest/v1/comment_likes?on_conflict=user_id,comment_id"
                table == "message_reactions" -> "$baseUrl/rest/v1/message_reactions?on_conflict=message_id,user_id"
                table == "follows" -> "$baseUrl/rest/v1/follows?on_conflict=follower_id,following_id"
                table == "typing_status" -> "$baseUrl/rest/v1/typing_status?on_conflict=chat_id,user_id"
                table == "story_views" -> "$baseUrl/rest/v1/story_views?on_conflict=story_id,viewer_id"
                table == "story_likes" -> "$baseUrl/rest/v1/story_likes?on_conflict=story_id,user_id"
                table == "stories" && row.containsKey("id") -> "$baseUrl/rest/v1/stories?on_conflict=id"
                table == "stories" -> "$baseUrl/rest/v1/stories"
                table == "messages" && row.containsKey("id") -> "$baseUrl/rest/v1/messages?on_conflict=id"
                table == "messages" -> "$baseUrl/rest/v1/messages"
                table == "comments" && row.containsKey("id") -> "$baseUrl/rest/v1/comments?on_conflict=id"
                table == "comments" -> "$baseUrl/rest/v1/comments"
                !row.containsKey("id") -> "$baseUrl/rest/v1/$table"
                else -> "$baseUrl/rest/v1/$table?on_conflict=id"
            }
            val preferHeader = when (table) {
                "messages", "comments" -> "resolution=merge-duplicates,return=representation"
                "follows" -> "resolution=ignore-duplicates,return=minimal"
                "story_mentions" -> "return=minimal"
                "story_views", "story_likes" -> "resolution=merge-duplicates,return=minimal"
                else -> "resolution=merge-duplicates,return=minimal"
            }
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(10000, TimeUnit.MILLISECONDS)
                    .writeTimeout(10000, TimeUnit.MILLISECONDS)
                    .readTimeout(10000, TimeUnit.MILLISECONDS)
                    .build()
                var activeToken = token
                val request = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $activeToken")
                    .header("Content-Type", "application/json")
                    .header("Prefer", preferHeader)
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(request).execute().use { resp ->
                    var respCode = resp.code
                    var respBody = resp.body?.string()
                    var isSuccess = resp.isSuccessful
                    if (!isSuccess && (respCode == 401 || respCode == 403 || respBody?.contains("jwt", ignoreCase = true) == true)) {
                        val refreshed = ensureValidAccessToken(forceRefresh = true)
                        if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                            activeToken = refreshed
                            val refreshReq = Request.Builder()
                                .url(url)
                                .header("apikey", anonKey)
                                .header("Authorization", "Bearer $activeToken")
                                .header("Content-Type", "application/json")
                                .header("Prefer", preferHeader)
                                .post(payload.toRequestBody("application/json".toMediaType()))
                                .build()
                            client.newCall(refreshReq).execute().use { rResp ->
                                isSuccess = rResp.isSuccessful
                                respCode = rResp.code
                                respBody = rResp.body?.string()
                            }
                        }
                    }
                    if (!isSuccess) {
                        if (respCode == 409 || respBody?.contains("23505") == true || respBody?.contains("duplicate key") == true) {
                            if (table == "follows" || table == "post_likes" || table == "typing_status" || table == "message_reactions" || table == "story_mentions" || table == "story_views" || table == "story_likes") {
                                Log.d("MEGA_POSTGREST", "$table already exists (idempotent duplicate handled): $respBody")
                                return@use (true to null)
                            }
                        }
                        val isMissingColErr = respCode == 400 && (respBody?.contains("PGRST204") == true || respBody?.contains("Could not find the '") == true)
                        val isStoriesUuidSyntaxErr = (table == "stories" || table == "messages" || table == "profiles_waves" || table == "waves") && respCode == 400 && (
                            respBody?.contains("22P02") == true ||
                            respBody?.contains("invalid input syntax for type uuid", ignoreCase = true) == true
                        )
                        if (isMissingColErr || isStoriesUuidSyntaxErr) {
                            Log.w("MEGA_POSTGREST", "$table adapting to remote schema ($respCode): $respBody")
                        } else {
                            Log.e("MEGA_POSTGREST", "$table insert failed ($respCode): $respBody")
                        }
                        if (table != "push_subscriptions" && table != "comments" && table != "comment_likes" && table != "post_likes" && table != "follows" && table != "message_reactions" && table != "stories" && table != "story_mentions" && table != "wave_notification_settings" && table != "profiles_waves" && table != "waves" && (respCode == 404 || respCode == 401 || respBody?.contains("PGRST205") == true || respCode == 403 || respBody?.contains("42501") == true || respBody?.contains("permission denied") == true)) {
                            val formattedErr = formatSupabaseError(respCode, respBody)
                            lastInsertError = formattedErr
                            if (respCode == 404 || respBody?.contains("PGRST205") == true) {
                                missingRemoteTables.add(table)
                                Log.w("MEGA_POSTGREST", "Table '$table' missing ($respCode). Disabling sync for '$table'.")
                            } else {
                                Log.e("MEGA_POSTGREST", "Table '$table' insert failed ($respCode): $respBody")
                            }
                            return@use false to formattedErr
                        }
                        if (isMissingColErr || isStoriesUuidSyntaxErr) {
                            val dynamicMap = jsonMap.toMutableMap()
                            var lastErrBody = respBody
                            var lastErrCode = respCode
                            val missingColRegex = Regex("Could not find the '([^']+)' column")
                            val invalidUuidRegex = Regex("invalid input syntax for type uuid: \"([^\"]+)\"")
                            val tableMissingSet = missingColumnsByTable.getOrPut(table) {
                                java.util.concurrent.ConcurrentHashMap.newKeySet()
                            }
                            fun stripInvalidUuidValue(errText: String?): Boolean {
                                val badVal = errText?.let { invalidUuidRegex.find(it)?.groupValues?.getOrNull(1) } ?: return false
                                val badKeys = dynamicMap.entries.filter { (key, el) ->
                                    !(table == "messages" && key == "forwarded_wave_id") &&
                                        (el as? JsonPrimitive)?.content == badVal
                                }.map { it.key }
                                if (badKeys.isEmpty()) return false
                                badKeys.forEach { k ->
                                    if (table == "stories" && k == "share_link_id") {
                                        dynamicMap[k] = JsonPrimitive(ensureValidUuidString(badVal))
                                    } else {
                                        dynamicMap.remove(k)
                                    }
                                }
                                return true
                            }
                            if (isStoriesUuidSyntaxErr) {
                                if (!stripInvalidUuidValue(lastErrBody)) {
                                    if (table == "stories") {
                                        val rawSl = (dynamicMap["share_link_id"] as? JsonPrimitive)?.content.orEmpty()
                                        if (rawSl.isNotBlank() && !isValidUuid(rawSl)) {
                                            dynamicMap["share_link_id"] = JsonPrimitive(ensureValidUuidString(rawSl))
                                        }
                                    } else if (table == "messages") {
                                        val rawFwFrom = (dynamicMap["forwarded_from"] as? JsonPrimitive)?.content.orEmpty()
                                        if (rawFwFrom.isNotBlank() && !isValidUuid(rawFwFrom)) {
                                            dynamicMap.remove("forwarded_from")
                                        }
                                    }
                                }
                            }
                            for (attempt in 0 until 18) {
                                val missingCol = lastErrBody?.let { missingColRegex.find(it)?.groupValues?.getOrNull(1) }
                                val strippedUuid = stripInvalidUuidValue(lastErrBody)
                                if (!missingCol.isNullOrBlank() && dynamicMap.containsKey(missingCol)) {
                                    tableMissingSet.add(missingCol)
                                    dynamicMap.remove(missingCol)
                                } else if (!strippedUuid && attempt > 0) {
                                    break
                                }
                                val dynReq = Request.Builder()
                                    .url(url)
                                    .header("apikey", anonKey)
                                    .header("Authorization", "Bearer $activeToken")
                                    .header("Content-Type", "application/json")
                                    .header("Prefer", preferHeader)
                                    .post(JsonObject(dynamicMap).toString().toRequestBody("application/json".toMediaType()))
                                    .build()
                                var succeeded = false
                                client.newCall(dynReq).execute().use { dynResp ->
                                    if (dynResp.isSuccessful) {
                                        Log.d("MEGA_POSTGREST", "$table schema-adapted insert SUCCESS ✅ (skipped: $tableMissingSet)")
                                        succeeded = true
                                    } else {
                                        lastErrCode = dynResp.code
                                        lastErrBody = dynResp.body?.string()
                                        stripInvalidUuidValue(lastErrBody)
                                    }
                                }
                                if (succeeded) return@use true to null
                            }
                            var finalErr = formatSupabaseError(lastErrCode, lastErrBody)
                            if (table == "messages") {
                                val minKeys = setOf(
                                    "id", "sender_id", "receiver_id", "content", "is_encrypted", "is_read",
                                    "read_at", "delivered_at", "reply_to_id", "is_forwarded",
                                    "forwarded_wave_id", "forwarded_wave_name", "forwarded_wave_thumbnail", "forwarded_wave_text", "forwarded_wave_type",
                                    "type", "reply_to_story_id", "story_media_url", "story_media_type", "reply_text",
                                    "media_url", "media_urls", "media_types", "media_type",
                                    "media_title", "media_subtitle", "thumbnail_url", "voice_note_waveform",
                                    "cloudinary_id", "cloudinary_ids", "media_provider", "provider_file_id", "provider_file_ids", "bubble_style",
                                    "share_link_id", "created_at"
                                )
                                val minMap = dynamicMap.filterKeys {
                                    (it in minKeys || (it == "forwarded_from" && isValidUuid((dynamicMap[it] as? JsonPrimitive)?.content.orEmpty()))) &&
                                        it !in tableMissingSet
                                }
                                val minUrl = if (minMap.containsKey("id")) "$baseUrl/rest/v1/messages?on_conflict=id" else "$baseUrl/rest/v1/messages"
                                val minReq = Request.Builder()
                                    .url(minUrl)
                                    .header("apikey", anonKey)
                                    .header("Authorization", "Bearer $activeToken")
                                    .header("Content-Type", "application/json")
                                    .header("Prefer", "resolution=merge-duplicates,return=minimal")
                                    .post(JsonObject(minMap).toString().toRequestBody("application/json".toMediaType()))
                                    .build()
                                client.newCall(minReq).execute().use { retryResp ->
                                    val retryBody = retryResp.body?.string()
                                    if (retryResp.isSuccessful) {
                                        Log.d("MEGA_POSTGREST", "Messages fallback insert SUCCESS ✅")
                                        lastInsertError = null
                                        return@use true to null
                                    } else {
                                        finalErr = formatSupabaseError(retryResp.code, retryBody)
                                        Log.e("MEGA_POSTGREST", "Messages fallback insert failed (${retryResp.code} / prev $lastErrCode): $retryBody")
                                    }
                                }
                            } else {
                                Log.e("MEGA_POSTGREST", "$table schema-adapted insert failed ($lastErrCode): $lastErrBody")
                            }
                            lastInsertError = finalErr
                            return@use false to finalErr
                        }
                        var directErr = formatSupabaseError(respCode, respBody)
                        if (table == "message_reactions") {
                            val minReactKeys = setOf("message_id", "user_id", "reaction_emoji")
                            val minReactMap = jsonMap.filterKeys { it in minReactKeys }
                            val minReq = Request.Builder()
                                .url(url)
                                .header("apikey", anonKey)
                                .header("Authorization", "Bearer $activeToken")
                                .header("Content-Type", "application/json")
                                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                                .post(JsonObject(minReactMap).toString().toRequestBody("application/json".toMediaType()))
                                .build()
                            client.newCall(minReq).execute().use { retryResp ->
                                if (retryResp.isSuccessful) {
                                    lastInsertError = null
                                    return@use true to null
                                }
                            }
                        } else if (table == "messages") {
                            val tableMissingSet = missingColumnsByTable[table].orEmpty()
                            val minKeys = setOf(
                                "id", "sender_id", "receiver_id", "content", "is_encrypted", "is_read",
                                "read_at", "delivered_at", "reply_to_id", "is_forwarded",
                                "forwarded_wave_id", "forwarded_wave_name", "forwarded_wave_thumbnail", "forwarded_wave_text", "forwarded_wave_type",
                                "type", "reply_to_story_id", "story_media_url", "story_media_type", "reply_text",
                                "media_url", "media_urls", "media_types", "media_type",
                                "media_title", "media_subtitle", "thumbnail_url", "voice_note_waveform",
                                "cloudinary_id", "cloudinary_ids", "media_provider", "provider_file_id", "provider_file_ids", "bubble_style",
                                "share_link_id", "created_at"
                            )
                            val minMap = jsonMap.filterKeys {
                                (it in minKeys || (it == "forwarded_from" && isValidUuid((jsonMap[it] as? JsonPrimitive)?.content.orEmpty()))) &&
                                    it !in tableMissingSet
                            }
                            val minUrl = if (minMap.containsKey("id")) "$baseUrl/rest/v1/messages?on_conflict=id" else "$baseUrl/rest/v1/messages"
                            val minReq = Request.Builder()
                                .url(minUrl)
                                .header("apikey", anonKey)
                                .header("Authorization", "Bearer $activeToken")
                                .header("Content-Type", "application/json")
                                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                                .post(JsonObject(minMap).toString().toRequestBody("application/json".toMediaType()))
                                .build()
                            client.newCall(minReq).execute().use { retryResp ->
                                val retryBody = retryResp.body?.string()
                                if (retryResp.isSuccessful) {
                                    Log.d("MEGA_POSTGREST", "Messages fallback insert SUCCESS ✅: $retryBody")
                                    lastInsertError = null
                                    return@use true to null
                                } else {
                                    directErr = formatSupabaseError(retryResp.code, retryBody)
                                    Log.e("MEGA_POSTGREST", "Messages fallback insert failed (${retryResp.code}): $retryBody")
                                }
                            }
                        } else if (table == "profiles" && (row.containsKey("gender") || row.containsKey("public_key") || row.containsKey("country"))) {
                            val coreKeys = setOf("id", "email", "first_name", "last_name", "full_name", "username", "dob", "country", "avatar_url")
                            val coreMap = jsonMap.filterKeys { it in coreKeys }.toMutableMap()
                            if (coreMap["dob"] is JsonNull || (coreMap["dob"] as? JsonPrimitive)?.content.isNullOrBlank()) {
                                coreMap.remove("dob")
                            }
                            if (!coreMap.containsKey("country") || coreMap["country"] is JsonNull || (coreMap["country"] as? JsonPrimitive)?.content.isNullOrBlank()) {
                                coreMap["country"] = JsonPrimitive("Botswana")
                            }
                            val retryReq = Request.Builder()
                                .url(url)
                                .header("apikey", anonKey)
                                .header("Authorization", "Bearer $activeToken")
                                .header("Content-Type", "application/json")
                                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                                .post(JsonObject(coreMap).toString().toRequestBody("application/json".toMediaType()))
                                .build()
                            client.newCall(retryReq).execute().use { retryResp ->
                                if (retryResp.isSuccessful) {
                                    Log.d("MEGA_POSTGREST", "Profile created (core schema)!")
                                    lastInsertError = null
                                    return@use true to null
                                } else {
                                    Log.d("MEGA_POSTGREST", "Profile retry response (${retryResp.code}): ${retryResp.body?.string()}")
                                }
                            }
                        }
                        if (table == "push_subscriptions") {
                            lastPushHttpCode = respCode
                            lastPushHttpMessage = directErr
                            Log.e("PUSH_REG", "upsert HTTP $respCode error: $respBody")
                        }
                        lastInsertError = directErr
                        false to directErr
                    } else {
                        if (table == "push_subscriptions") {
                            lastPushHttpCode = respCode
                            lastPushHttpMessage = "OK"
                        }
                        Log.d("MEGA_POSTGREST", "$table created successfully! ($respBody)")
                        lastInsertError = null
                        true to null
                    }
                }
            }.getOrElse { e ->
                val exMsg = "${e::class.java.name}: ${e.message ?: "Supabase insert exception"}"
                lastInsertError = exMsg
                Log.e("MEGA_POSTGREST", "$table insert exception: $exMsg", e)
                if (table == "push_subscriptions") {
                    lastPushHttpCode = null
                    lastPushHttpMessage = exMsg
                    Log.e("PUSH_REG", "upsert http exception: $exMsg", e)
                }
                false to exMsg
            }
        }

        suspend fun insert(rows: List<Map<String, Any?>>): Boolean = withContext(Dispatchers.IO) {
            if (missingRemoteTables.contains(table) || rows.isEmpty()) {
                return@withContext false
            }
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val token = SupabaseClient.currentAccessToken ?: anonKey
            
            val jsonRows = rows.map { row ->
                val jsonMap = mutableMapOf<String, JsonElement>()
                for ((k, v) in row) {
                    jsonMap[k] = anyToJsonElement(v, "", "")
                }
                JsonObject(jsonMap)
            }
            
            val payload = JsonArray(jsonRows).toString()
            val url = "$baseUrl/rest/v1/$table"
            
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(15000, TimeUnit.MILLISECONDS)
                    .writeTimeout(15000, TimeUnit.MILLISECONDS)
                    .readTimeout(15000, TimeUnit.MILLISECONDS)
                    .build()
                val request = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "resolution=merge-duplicates,return=minimal")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(request).execute().use { resp ->
                    val isSuccess = resp.isSuccessful
                    if (!isSuccess) {
                        Log.e("MEGA_POSTGREST", "$table bulk insert failed (${resp.code}): ${resp.body?.string()}")
                    }
                    isSuccess
                }
            }.getOrDefault(false)
        }


        suspend fun update(
            row: Map<String, Any?>,
            builder: PostgrestQueryBuilder.() -> Unit = {}
        ): Boolean = withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext false
            ensureValidAccessToken(forceRefresh = false)
            val qb = PostgrestQueryBuilder().apply(builder)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            var activeToken = SupabaseClient.currentAccessToken ?: anonKey
            val urlBuilder = StringBuilder("$baseUrl/rest/v1/$table?")
            for (f in qb.filters) {
                if (f.op == "eq" || f.op == "neq" || f.op == "gt" || f.op == "lt") {
                    val safeVal = sanitizeUuidColumnValue(table, f.column, f.value)
                    if (safeVal.isBlank() && f.column == "id") {
                        return@withContext false
                    }
                    urlBuilder.append(f.column).append("=").append(f.op).append(".").append(URLEncoder.encode(safeVal, "UTF-8")).append("&")
                }
            }
            val knownMissingCols = missingColumnsByTable[table]
            val jsonMap = mutableMapOf<String, JsonElement>()
            for ((k, v) in row) {
                if (knownMissingCols != null && k in knownMissingCols) continue
                jsonMap[k] = anyToJsonElement(v, table, k)
            }
            if (jsonMap.isEmpty()) return@withContext true
            val patchUrl = urlBuilder.toString().trimEnd('&', '?')
            withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
                runCatching {
                    val client = OkHttpClient.Builder()
                        .connectTimeout(10000, TimeUnit.MILLISECONDS)
                        .writeTimeout(10000, TimeUnit.MILLISECONDS)
                        .readTimeout(10000, TimeUnit.MILLISECONDS)
                        .build()
                    val bodyStr = JsonObject(jsonMap).toString()
                    fun buildPatchRequest(authToken: String, payloadStr: String = bodyStr): Request {
                        return Request.Builder()
                            .url(patchUrl)
                            .header("apikey", anonKey)
                            .header("Authorization", "Bearer $authToken")
                            .header("Content-Type", "application/json")
                            .header("Prefer", "return=minimal")
                            .patch(payloadStr.toRequestBody("application/json".toMediaType()))
                            .build()
                    }
                    client.newCall(buildPatchRequest(activeToken)).execute().use { resp ->
                        var respCode = resp.code
                        var errBody = resp.body?.string()
                        var isSuccess = resp.isSuccessful
                        if (!isSuccess && (respCode == 401 || respCode == 403 || errBody?.contains("jwt", ignoreCase = true) == true)) {
                            val refreshed = ensureValidAccessToken(forceRefresh = true)
                            if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                                activeToken = refreshed
                                client.newCall(buildPatchRequest(activeToken)).execute().use { retryResp ->
                                    respCode = retryResp.code
                                    errBody = retryResp.body?.string()
                                    isSuccess = retryResp.isSuccessful
                                }
                            }
                        }
                        if (isSuccess) {
                            return@use true
                        }
                        val isMissingColErr = respCode == 400 && (errBody?.contains("PGRST204") == true || errBody?.contains("Could not find the '") == true)
                        if (isMissingColErr) {
                            val dynamicMap = jsonMap.toMutableMap()
                            var lastErrBody = errBody
                            val missingColRegex = Regex("Could not find the '([^']+)' column")
                            val tableMissingSet = missingColumnsByTable.getOrPut(table) {
                                java.util.concurrent.ConcurrentHashMap.newKeySet()
                            }
                            for (attempt in 0 until 8) {
                                val missingCol = lastErrBody?.let { missingColRegex.find(it)?.groupValues?.getOrNull(1) }
                                if (!missingCol.isNullOrBlank() && dynamicMap.containsKey(missingCol)) {
                                    tableMissingSet.add(missingCol)
                                    dynamicMap.remove(missingCol)
                                    if (dynamicMap.isEmpty()) return@use true
                                    var succeeded = false
                                    client.newCall(buildPatchRequest(activeToken, JsonObject(dynamicMap).toString())).execute().use { retryResp ->
                                        if (retryResp.isSuccessful) {
                                            succeeded = true
                                        } else {
                                            lastErrBody = retryResp.body?.string()
                                        }
                                    }
                                    if (succeeded) return@use true
                                } else {
                                    break
                                }
                            }
                            Log.w("MEGA_POSTGREST", "$table update adapted failed ($respCode): $lastErrBody")
                            false
                        } else {
                            Log.e("MEGA_POSTGREST", "$table update failed ($respCode): $errBody")
                            false
                        }
                    }
                }.getOrDefault(false)
            } ?: false
        }

        suspend fun deleteWithError(
            builder: PostgrestQueryBuilder.() -> Unit = {}
        ): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext (false to "Supabase is not configured")
            ensureValidAccessToken(forceRefresh = false)
            val qb = PostgrestQueryBuilder().apply(builder)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            var activeToken = SupabaseClient.currentAccessToken ?: anonKey
            val urlBuilder = StringBuilder("$baseUrl/rest/v1/$table?")
            for (f in qb.filters) {
                if (f.op == "eq" || f.op == "neq") {
                    val safeVal = sanitizeUuidColumnValue(table, f.column, f.value)
                    urlBuilder.append(f.column).append("=").append(f.op).append(".").append(URLEncoder.encode(safeVal, "UTF-8")).append("&")
                } else if (f.op == "in") {
                    urlBuilder.append(f.column).append("=in.(").append(f.value).append(")&")
                }
            }
            val deleteUrl = urlBuilder.toString().trimEnd('&', '?')
            withTimeoutOrNull(BACKGROUND_SYNC_TIMEOUT_MS) {
                runCatching {
                    val client = OkHttpClient.Builder()
                        .connectTimeout(10000, TimeUnit.MILLISECONDS)
                        .writeTimeout(10000, TimeUnit.MILLISECONDS)
                        .readTimeout(10000, TimeUnit.MILLISECONDS)
                        .build()
                    fun buildDeleteReq(authToken: String): Request = Request.Builder()
                        .url(deleteUrl)
                        .header("apikey", anonKey)
                        .header("Authorization", "Bearer $authToken")
                        .header("Content-Type", "application/json")
                        .header("Prefer", "return=minimal")
                        .delete()
                        .build()
                    client.newCall(buildDeleteReq(activeToken)).execute().use { resp ->
                        var code = resp.code
                        var errBody = resp.body?.string()
                        var isSuccess = resp.isSuccessful
                        if (!isSuccess && (code == 401 || code == 403 || errBody?.contains("jwt", ignoreCase = true) == true)) {
                            val refreshed = ensureValidAccessToken(forceRefresh = true)
                            if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                                activeToken = refreshed
                                client.newCall(buildDeleteReq(activeToken)).execute().use { retryResp ->
                                    code = retryResp.code
                                    errBody = retryResp.body?.string()
                                    isSuccess = retryResp.isSuccessful
                                }
                            }
                        }
                        if (isSuccess) {
                            true to null
                        } else {
                            val formatted = formatSupabaseError(code, errBody)
                            Log.e("MEGA_POSTGREST", "$table delete failed ($code): $errBody")
                            false to formatted
                        }
                    }
                }.getOrElse { e ->
                    val exMsg = e.message ?: "Supabase delete exception"
                    Log.e("MEGA_POSTGREST", "$table delete exception: $exMsg", e)
                    false to exMsg
                }
            } ?: (false to "Delete request timed out")
        }

        suspend fun delete(
            builder: PostgrestQueryBuilder.() -> Unit = {}
        ): Boolean = deleteWithError(builder).first

        suspend fun countOrNull(
            builder: PostgrestQueryBuilder.() -> Unit = {}
        ): Long? = withContext(Dispatchers.IO) {
            if (!isConfigured()) return@withContext null
            val qb = PostgrestQueryBuilder().apply(builder)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val token = SupabaseClient.currentAccessToken ?: anonKey
            val urlBuilder = StringBuilder("$baseUrl/rest/v1/$table?select=count&")
            for (f in qb.filters) {
                if (f.op == "eq") {
                    val safeVal = sanitizeUuidColumnValue(table, f.column, f.value)
                    urlBuilder.append(f.column).append("=eq.").append(URLEncoder.encode(safeVal, "UTF-8")).append("&")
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
                        if (!resp.isSuccessful) return@use null
                        val body = resp.body?.string() ?: "[]"
                        val json = Json.parseToJsonElement(body).jsonArray
                        val firstCount = json.firstOrNull()
                        if (firstCount != null) {
                            firstCount.jsonObject["count"]?.jsonPrimitive?.longOrNull
                        } else {
                            0L
                        }
                    }
                }.getOrNull()
            }
        }

        suspend fun count(
            builder: PostgrestQueryBuilder.() -> Unit = {}
        ): Long = countOrNull(builder) ?: 0L
    }

    suspend fun verifyCurrentUserPassword(
        userId: String,
        emailHint: String,
        password: String
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanPwd = password
        if (cleanPwd.isBlank()) return@withContext false
        val resolvedEmail = emailHint.trim().lowercase().ifBlank {
            auth.currentUserOrNull()?.email?.trim()?.lowercase().orEmpty()
        }.ifBlank {
            if (userId.isNotBlank()) {
                runCatching { fetchProfileById(userId)?.email?.trim()?.lowercase().orEmpty() }.getOrDefault("")
            } else ""
        }
        if (resolvedEmail.isBlank()) return@withContext false
        runCatching {
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val jsonBody = buildJsonObject {
                put("email", resolvedEmail)
                put("password", cleanPwd)
            }.toString()
            val req = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=password")
                .header("apikey", anonKey)
                .header("Content-Type", "application/json")
                .post(jsonBody.toRequestBody("application/json".toMediaType()))
                .build()
            val client = OkHttpClient.Builder()
                .connectTimeout(12000, TimeUnit.MILLISECONDS)
                .readTimeout(12000, TimeUnit.MILLISECONDS)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val body = resp.body?.string().orEmpty()
                val parsed = runCatching {
                    Json { ignoreUnknownKeys = true }.decodeFromString<SupabaseAuthResponse>(body)
                }.getOrNull()
                if (!parsed?.access_token.isNullOrBlank()) {
                    currentAccessToken = parsed?.access_token
                }
                true
            }
        }.getOrDefault(false)
    }

    suspend fun callDeleteAccountEdgeFunction(
        userId: String,
        password: String
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return@withContext false

        val token = ensureValidAccessToken(forceRefresh = false) ?: currentAccessToken ?: Supabase.supabaseKey
        val baseUrl = Supabase.supabaseUrl.trimEnd('/')
        val anonKey = Supabase.supabaseKey

        // 1. Mark profile is_deleted = true first so any active Supabase Realtime listeners immediately wipe & close
        runCatching {
            from("profiles").update(
                mapOf(
                    "is_deleted" to true,
                    "is_online" to false,
                    "last_seen_text" to "Deleted"
                )
            ) {
                filter { eq("id", cleanUid) }
            }
        }

        // 2. Invoke delete-account Edge Function (handles auth.admin.deleteUser + full server-side cascade)
        val edgeFunctionSuccess = runCatching {
            val bodyJson = buildJsonObject {
                put("user_id", cleanUid)
                put("password", password)
            }.toString()
            val req = Request.Builder()
                .url("$baseUrl/functions/v1/delete-account")
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()
            val client = OkHttpClient.Builder()
                .connectTimeout(20000, TimeUnit.MILLISECONDS)
                .readTimeout(20000, TimeUnit.MILLISECONDS)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w("MEGA_DELETE_ACC", "delete-account edge function returned ${resp.code}: ${resp.body?.string()}")
                }
                resp.isSuccessful
            }
        }.getOrDefault(false)

        // 3. Client-side cascade fallback (cleans up all user rows in DB tables & triggers DELETE realtime event)
        var profileDeletedOrMarked = edgeFunctionSuccess
        runCatching { from("wave_notification_settings").delete { filter { eq("user_id", cleanUid) } } }
        runCatching { from("wave_follows").delete { filter { eq("user_id", cleanUid) } } }
        runCatching { from("followers").delete { filter { eq("follower_id", cleanUid) } } }
        runCatching { from("followers").delete { filter { eq("following_id", cleanUid) } } }
        runCatching { from("notifications").delete { filter { eq("user_id", cleanUid) } } }
        runCatching { from("notifications").delete { filter { eq("actor_id", cleanUid) } } }
        runCatching { from("story_views").delete { filter { eq("viewer_id", cleanUid) } } }
        runCatching { from("story_likes").delete { filter { eq("user_id", cleanUid) } } }
        runCatching { from("stories").delete { filter { eq("user_id", cleanUid) } } }
        runCatching { from("post_likes").delete { filter { eq("user_id", cleanUid) } } }
        runCatching { from("comments").delete { filter { eq("user_id", cleanUid) } } }
        runCatching { from("reposts").delete { filter { eq("user_id", cleanUid) } } }
        runCatching { from("posts").delete { filter { eq("user_id", cleanUid) } } }
        runCatching { from("posts").delete { filter { eq("author_id", cleanUid) } } }
        runCatching { from("messages").delete { filter { eq("sender_id", cleanUid) } } }
        runCatching { from("messages").delete { filter { eq("receiver_id", cleanUid) } } }
        runCatching { from("profiles_waves").delete { filter { eq("admin_id", cleanUid) } } }
        runCatching { from("waves").delete { filter { eq("admin_id", cleanUid) } } }
        runCatching {
            from("profiles").delete { filter { eq("id", cleanUid) } }
            profileDeletedOrMarked = true
        }
        profileDeletedOrMarked
    }

    suspend fun fetchLatestPendingP39Verification(userId: String): com.example.data.P39VerificationRow? = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return@withContext null
        runCatching {
            from("p39_verifications").select {
                filter {
                    eq("user_id", cleanUid)
                    eq("status", "pending")
                }
                order("created_at", ascending = false)
                limit(1)
            }.decodeList<com.example.data.P39VerificationRow>().firstOrNull()
        }.getOrNull()
    }

    suspend fun fetchLatestP39VerificationForUser(userId: String): com.example.data.P39VerificationRow? = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return@withContext null
        runCatching {
            from("p39_verifications").select {
                filter {
                    eq("user_id", cleanUid)
                }
                order("created_at", ascending = false)
                limit(1)
            }.decodeList<com.example.data.P39VerificationRow>().firstOrNull()
        }.getOrNull()
    }

    suspend fun deleteP39VerificationById(id: String): Boolean = withContext(Dispatchers.IO) {
        val cleanId = id.trim()
        if (cleanId.isBlank()) return@withContext false
        runCatching {
            from("p39_verifications").delete {
                filter { eq("id", cleanId) }
            }
        }.getOrDefault(false)
    }

    suspend fun updateProfilePendingPhone(
        userId: String,
        normalizedPhone: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        val cleanPhone = normalizedPhone.trim()
        if (cleanUid.isBlank() || cleanPhone.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Missing user ID or phone number"))
        }
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        }
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            var activeToken = currentAccessToken ?: anonKey
            val nowIso = java.time.Instant.now().toString()
            val bodyJson = buildJsonObject {
                put("pending_phone", JsonPrimitive(cleanPhone))
                put("pending_phone_at", JsonPrimitive(nowIso))
            }.toString()
            val url = "$baseUrl/rest/v1/profiles?id=eq.${URLEncoder.encode(cleanUid, "UTF-8")}"
            val client = OkHttpClient.Builder()
                .connectTimeout(15000, TimeUnit.MILLISECONDS)
                .writeTimeout(15000, TimeUnit.MILLISECONDS)
                .readTimeout(15000, TimeUnit.MILLISECONDS)
                .build()

            fun buildReq(token: String) = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation")
                .patch(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            var respCode = 0
            var respBody: String? = null
            var ok = false
            client.newCall(buildReq(activeToken)).execute().use { resp ->
                respCode = resp.code
                respBody = resp.body?.string()
                ok = resp.isSuccessful
            }
            if (!ok && (respCode == 401 || respCode == 403 || respBody?.contains("jwt", ignoreCase = true) == true)) {
                val refreshed = ensureValidAccessToken(forceRefresh = true)
                if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                    activeToken = refreshed
                    client.newCall(buildReq(activeToken)).execute().use { resp ->
                        respCode = resp.code
                        respBody = resp.body?.string()
                        ok = resp.isSuccessful
                    }
                }
            }
            if (!ok) {
                val exactErr = respBody?.takeIf { it.isNotBlank() } ?: "HTTP $respCode"
                throw Exception("Supabase profiles update failed ($respCode): $exactErr")
            }
            if (respBody.isNullOrBlank() || respBody?.trim() == "[]") {
                throw Exception("Supabase profiles update affected 0 rows for current user")
            }
        }
    }

    suspend fun upsertPendingP39VerificationPhone(
        userId: String,
        userEmail: String,
        normalizedPhone: String
    ): Result<com.example.data.P39VerificationRow> = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        val cleanEmail = userEmail.trim()
        val cleanPhone = normalizedPhone.trim()
        if (cleanUid.isBlank() || cleanPhone.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Missing user ID or phone number"))
        }
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase is not configured"))
        }
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            var activeToken = currentAccessToken ?: anonKey
            val client = OkHttpClient.Builder()
                .connectTimeout(15000, TimeUnit.MILLISECONDS)
                .writeTimeout(15000, TimeUnit.MILLISECONDS)
                .readTimeout(15000, TimeUnit.MILLISECONDS)
                .build()

            val existing = fetchLatestPendingP39Verification(cleanUid)
            if (existing != null && existing.id.isNotBlank()) {
                val patchBody = buildJsonObject {
                    put("phone", JsonPrimitive(cleanPhone))
                    put("user_email", JsonPrimitive(cleanEmail))
                }.toString()
                val patchUrl = "$baseUrl/rest/v1/p39_verifications?id=eq.${URLEncoder.encode(existing.id, "UTF-8")}"
                fun buildPatch(token: String) = Request.Builder()
                    .url(patchUrl)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .patch(patchBody.toRequestBody("application/json".toMediaType()))
                    .build()

                var respCode = 0
                var respBody: String? = null
                var ok = false
                client.newCall(buildPatch(activeToken)).execute().use { resp ->
                    respCode = resp.code
                    respBody = resp.body?.string()
                    ok = resp.isSuccessful
                }
                if (!ok && (respCode == 401 || respCode == 403 || respBody?.contains("jwt", ignoreCase = true) == true)) {
                    val refreshed = ensureValidAccessToken(forceRefresh = true)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        activeToken = refreshed
                        client.newCall(buildPatch(activeToken)).execute().use { resp ->
                            respCode = resp.code
                            respBody = resp.body?.string()
                            ok = resp.isSuccessful
                        }
                    }
                }
                if (!ok) {
                    val exactErr = respBody?.takeIf { it.isNotBlank() } ?: "HTTP $respCode"
                    throw Exception("Supabase p39_verifications update failed ($respCode): $exactErr")
                }
                existing.copy(phone = cleanPhone, user_email = cleanEmail)
            } else {
                val insertBody = buildJsonObject {
                    put("user_id", JsonPrimitive(cleanUid))
                    put("user_email", JsonPrimitive(cleanEmail))
                    put("phone", JsonPrimitive(cleanPhone))
                    put("status", JsonPrimitive("pending"))
                }.toString()
                val insertUrl = "$baseUrl/rest/v1/p39_verifications"
                fun buildPost(token: String) = Request.Builder()
                    .url(insertUrl)
                    .header("apikey", anonKey)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .post(insertBody.toRequestBody("application/json".toMediaType()))
                    .build()

                var respCode = 0
                var respBody: String? = null
                var ok = false
                client.newCall(buildPost(activeToken)).execute().use { resp ->
                    respCode = resp.code
                    respBody = resp.body?.string()
                    ok = resp.isSuccessful
                }
                if (!ok && (respCode == 401 || respCode == 403 || respBody?.contains("jwt", ignoreCase = true) == true)) {
                    val refreshed = ensureValidAccessToken(forceRefresh = true)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        activeToken = refreshed
                        client.newCall(buildPost(activeToken)).execute().use { resp ->
                            respCode = resp.code
                            respBody = resp.body?.string()
                            ok = resp.isSuccessful
                        }
                    }
                }
                if (!ok) {
                    val exactErr = respBody?.takeIf { it.isNotBlank() } ?: "HTTP $respCode"
                    throw Exception("Supabase p39_verifications insert failed ($respCode): $exactErr")
                }
                val parsed = respBody?.let { raw ->
                    runCatching {
                        lenientJson.decodeFromString<List<com.example.data.P39VerificationRow>>(raw).firstOrNull()
                    }.getOrNull()
                }
                parsed ?: com.example.data.P39VerificationRow(
                    user_id = cleanUid,
                    user_email = cleanEmail,
                    phone = cleanPhone,
                    amount = 39,
                    status = "pending",
                    created_at = java.time.Instant.now().toString()
                )
            }
        }
    }

    suspend fun activateProfileMonthlyVerification(
        userId: String,
        verifiedUntilDate: String,
        verifiedSinceDate: String,
        verifiedAtIso: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return@withContext false
        runCatching {
            val payload = buildMap<String, Any?> {
                put("is_verified", true)
                put("verified_until", verifiedUntilDate)
                put("verified_since", verifiedSinceDate)
                if (!verifiedAtIso.isNullOrBlank()) {
                    put("verified_at", verifiedAtIso)
                }
            }
            val updated = from("profiles").update(payload) {
                filter { eq("id", cleanUid) }
            }
            if (updated) {
                inMemoryProfileCache.remove(cleanUid)
            }
            updated
        }.getOrDefault(false)
    }

    suspend fun expireProfileVerification(userId: String): Boolean = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return@withContext false
        runCatching {
            from("profiles").update(
                mapOf("is_verified" to false)
            ) {
                filter { eq("id", cleanUid) }
            }
        }.getOrDefault(false)
    }

    suspend fun fetchOwnerProfile(): Profile? = withContext(Dispatchers.IO) {
        runCatching {
            from("profiles")
                .select { filter { eq("is_owner", true) } }
                .decodeList<Profile>()
                .firstOrNull()
        }.getOrNull()
    }

    fun parseThemeModeBoolean(raw: String?): Boolean? {
        return when (raw?.trim()?.lowercase()) {
            "dark", "true" -> true
            "light", "false" -> false
            else -> null
        }
    }

    suspend fun updateProfileThemeMode(
        userId: String,
        themeMode: String
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanId = userId.trim().removePrefix("peep_")
        if (cleanId.isBlank() || !isValidUuid(cleanId)) return@withContext false
        val normalized = if (themeMode.trim().equals("dark", ignoreCase = true)) "dark" else "light"
        runCatching {
            from("profiles").update(mapOf("theme_mode" to normalized)) { filter { eq("id", cleanId) } }
            true
        }.getOrDefault(false)
    }

    suspend fun updateProfileAppearance(
        userId: String,
        chatTheme: String? = null,
        chatBubble: String? = null,
        commentBubble: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanId = userId.trim().removePrefix("peep_")
        if (cleanId.isBlank() || !isValidUuid(cleanId)) return@withContext false
        val payload = buildMap<String, Any?> {
            if (chatTheme != null) put("chat_theme", chatTheme.trim().ifBlank { "classic_clean" })
            if (chatBubble != null) put("chat_bubble", chatBubble.trim().ifBlank { "default" })
            if (commentBubble != null) put("comment_bubble", commentBubble.trim().ifBlank { "default" })
        }
        if (payload.isEmpty()) return@withContext false
        runCatching {
            from("profiles").update(payload) { filter { eq("id", cleanId) } }
            true
        }.getOrDefault(false)
    }

    suspend fun fetchUserChatThemeRow(userId: String, chatId: String): SupabaseUserChatThemeRow? = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim().removePrefix("peep_")
        val cleanChatId = chatId.trim()
        if (cleanUid.isBlank() || cleanChatId.isBlank() || !isValidUuid(cleanUid)) return@withContext null
        runCatching {
            from("user_chat_themes")
                .select {
                    filter {
                        eq("user_id", cleanUid)
                        eq("chat_id", cleanChatId)
                    }
                    limit(1)
                }
                .decodeList<SupabaseUserChatThemeRow>()
                .firstOrNull()
        }.getOrNull()
    }

    suspend fun fetchAllUserChatThemes(userId: String): List<SupabaseUserChatThemeRow> = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim().removePrefix("peep_")
        if (cleanUid.isBlank() || !isValidUuid(cleanUid)) return@withContext emptyList()
        runCatching {
            from("user_chat_themes")
                .select {
                    filter {
                        eq("user_id", cleanUid)
                    }
                }
                .decodeList<SupabaseUserChatThemeRow>()
        }.getOrElse { emptyList() }
    }

    suspend fun upsertUserChatThemeRow(
        userId: String,
        chatId: String,
        themeId: String? = null,
        bubbleId: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim().removePrefix("peep_")
        val cleanChatId = chatId.trim()
        if (cleanUid.isBlank() || cleanChatId.isBlank() || !isValidUuid(cleanUid)) return@withContext false
        runCatching {
            val existing = fetchUserChatThemeRow(cleanUid, cleanChatId)
            val payload = buildMap<String, Any?> {
                put("user_id", cleanUid)
                put("chat_id", cleanChatId)
                if (themeId != null) put("theme_id", themeId.trim().ifBlank { "classic_clean" })
                else if (existing?.theme_id != null) put("theme_id", existing.theme_id)
                if (bubbleId != null) put("bubble_id", bubbleId.trim().ifBlank { "default" })
                else if (existing?.bubble_id != null) put("bubble_id", existing.bubble_id)
                put("updated_at", java.time.Instant.now().toString())
            }
            from("user_chat_themes").upsert(payload, onConflict = "user_id,chat_id")
            true
        }.getOrDefault(false)
    }

    suspend fun submitImpersonationReport(
        reporterId: String,
        reportedId: String,
        reason: String = "",
        attemptedName: String = "",
        attemptedUsername: String = "",
        priority: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val rawCandidateId = reportedId.trim().removePrefix("peep_")
                .ifBlank { currentAuthUserId().orEmpty().trim() }
            val validReportedUuid = rawCandidateId.takeIf { it.isNotBlank() && isValidUuid(it) }
            val reportedProf = if (validReportedUuid != null && (attemptedName.isBlank() || attemptedUsername.isBlank())) {
                runCatching { fetchProfileById(validReportedUuid) }.getOrNull()
            } else null
            val cleanAttemptName = attemptedName.trim()
                .ifBlank { reportedProf?.full_name?.trim().orEmpty() }
                .ifBlank { reportedProf?.display_name?.trim().orEmpty() }
            val cleanAttemptUser = attemptedUsername.trim()
                .ifBlank { reportedProf?.username?.trim().orEmpty() }
            val rawReason = reason.trim()
            val baseReason = if (rawReason.contains("Tried name:", ignoreCase = true)) {
                rawReason
            } else {
                "Tried name: ${cleanAttemptName.ifBlank { "unknown" }} / username: ${cleanAttemptUser.ifBlank { "unknown" }}"
            }
            val resolvedReason = if (priority && !baseReason.contains("[PRIORITY]", ignoreCase = true)) {
                "[PRIORITY] $baseReason"
            } else baseReason
            val safeReporterId = reporterId.trim().ifBlank { validReportedUuid ?: "system" }
            val payload = buildMap<String, Any?> {
                put("reporter_id", safeReporterId)
                put("reported_id", validReportedUuid)
                put("reason", resolvedReason)
                put("status", "pending")
            }
            from("impersonation_reports").insert(payload)

            val ownerProfile = fetchOwnerProfile()
            if (ownerProfile != null && ownerProfile.id.isNotBlank() && ownerProfile.is_owner == true) {
                val attemptedSummary = listOfNotNull(
                    cleanAttemptName.takeIf { it.isNotBlank() },
                    cleanAttemptUser.takeIf { it.isNotBlank() }
                ).joinToString(" / ").ifBlank { resolvedReason }
                val notifTitle = if (priority) "🚨 Priority Impersonation Report" else "🚨 Impersonation Attempt!"
                val notifBody = if (priority) {
                    "[PRIORITY] Protected account report: $attemptedSummary"
                } else {
                    "Someone tried to use your name: $attemptedSummary!"
                }
                val notifPayload = buildMap<String, Any?> {
                    put("user_id", ownerProfile.id)
                    if (isValidUuid(safeReporterId)) {
                        put("sender_id", safeReporterId)
                    } else if (validReportedUuid != null) {
                        put("sender_id", validReportedUuid)
                    }
                    put("type", "impersonation_report")
                    put("title", notifTitle)
                    put("body", notifBody)
                    if (validReportedUuid != null) {
                        put("target_id", validReportedUuid)
                    }
                    put("link_url", "/owner_impersonation_reports")
                }
                from("notifications").insert(notifPayload)
            }
            true
        }.getOrDefault(false)
    }

    private fun parseImpersonationReportJson(obj: JsonObject): com.example.security.ImpersonationReportRow {
        fun str(key: String): String? {
            val el = obj[key] ?: return null
            if (el is kotlinx.serialization.json.JsonNull) return null
            return runCatching { el.jsonPrimitive.contentOrNull }.getOrNull()
        }
        return com.example.security.ImpersonationReportRow(
            id = str("id").orEmpty(),
            reporter_id = str("reporter_id"),
            reported_id = str("reported_id"),
            reason = str("reason").orEmpty(),
            status = str("status")?.ifBlank { "pending" } ?: "pending",
            created_at = str("created_at")
        )
    }

    private fun parseUserWarningJson(obj: JsonObject): com.example.security.UserWarningRow {
        fun str(key: String): String? {
            val el = obj[key] ?: return null
            if (el is kotlinx.serialization.json.JsonNull) return null
            return runCatching { el.jsonPrimitive.contentOrNull }.getOrNull()
        }
        val isRead = runCatching { obj["is_read"]?.jsonPrimitive?.booleanOrNull }.getOrNull() ?: false
        return com.example.security.UserWarningRow(
            id = str("id").orEmpty(),
            user_id = str("user_id").orEmpty(),
            warned_by = str("warned_by"),
            warning_text = str("warning_text").orEmpty(),
            report_id = str("report_id"),
            is_read = isRead,
            created_at = str("created_at"),
            context_type = str("context_type"),
            context_id = str("context_id"),
            wave_id = str("wave_id"),
            severity = str("severity")?.ifBlank { "warning" } ?: "warning"
        )
    }

    suspend fun fetchPendingImpersonationReports(): List<com.example.security.ImpersonationReportRow> = withContext(Dispatchers.IO) {
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            from("impersonation_reports")
                .select("*") {
                    filter { eq("status", "pending") }
                    order("created_at", ascending = false)
                }
                .decodeList<JsonObject>()
                .map { parseImpersonationReportJson(it) }
                .filter { it.id.isNotBlank() }
        }.onFailure { e ->
            Log.e("MODERATION", "fetchPendingImpersonationReports failed: ${e.message}")
        }.getOrDefault(emptyList())
    }

    suspend fun fetchOwnerImpersonationReportsResult(): Result<List<com.example.security.ImpersonationReportRow>> = withContext(Dispatchers.IO) {
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            val all = from("impersonation_reports")
                .select("*") {
                    order("created_at", ascending = false)
                }
                .decodeList<JsonObject>()
                .map { parseImpersonationReportJson(it) }
                .filter { row ->
                    row.id.isNotBlank() && !row.status.equals("dismissed", ignoreCase = true)
                }
            all.sortedBy { row ->
                when (row.status.trim().lowercase()) {
                    "pending", "new", "unread", "seen" -> 0
                    "warned" -> 1
                    "banned" -> 2
                    else -> 3
                }
            }
        }.onFailure { e ->
            Log.e("MODERATION", "fetchOwnerImpersonationReports failed: ${e.message}")
        }
    }

    suspend fun fetchOwnerImpersonationReports(): List<com.example.security.ImpersonationReportRow> =
        fetchOwnerImpersonationReportsResult().getOrDefault(emptyList())

    suspend fun fetchUnseenImpersonationReportsCount(): Int = withContext(Dispatchers.IO) {
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            val rows = from("impersonation_reports")
                .select("id,status") {
                    filter { inList("status", listOf("pending", "new", "unread")) }
                }
                .decodeList<JsonObject>()
            rows.count { obj ->
                val st = runCatching { obj["status"]?.jsonPrimitive?.contentOrNull }.getOrNull()?.trim()?.lowercase()
                st == "pending" || st == "new" || st == "unread"
            }
        }.onFailure { e ->
            Log.w("MODERATION", "fetchUnseenImpersonationReportsCount failed: ${e.message}")
        }.getOrDefault(0)
    }

    suspend fun markAllImpersonationReportsSeen(ownerUserId: String = ""): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            val unseenStatuses = listOf("pending", "new", "unread")
            val unseenRows = from("impersonation_reports")
                .select("id,status") {
                    filter { inList("status", unseenStatuses) }
                }
                .decodeList<JsonObject>()
            val unseenIds = unseenRows.mapNotNull { obj ->
                runCatching { obj["id"]?.jsonPrimitive?.contentOrNull }.getOrNull()?.trim()?.takeIf { it.isNotBlank() }
            }
            if (unseenIds.isNotEmpty()) {
                unseenIds.chunked(40).forEach { chunk ->
                    from("impersonation_reports").update(mapOf("status" to "seen")) {
                        filter { inList("id", chunk) }
                    }
                }
            }
            val cleanOwnerId = ownerUserId.trim().removePrefix("peep_")
            if (cleanOwnerId.isNotBlank() && isValidUuid(cleanOwnerId)) {
                runCatching {
                    from("notifications").update(mapOf("is_read" to true)) {
                        filter {
                            eq("user_id", cleanOwnerId)
                            eq("type", "impersonation_report")
                            eq("is_read", false)
                        }
                    }
                }
            }
            true
        }.onFailure { e ->
            Log.w("MODERATION", "markAllImpersonationReportsSeen failed: ${e.message}")
        }.getOrDefault(false)
    }

    suspend fun fetchWarningsForUsers(userIds: List<String>): Map<String, List<com.example.security.UserWarningRow>> = withContext(Dispatchers.IO) {
        val cleanIds = userIds.map { it.trim() }.filter { it.isNotBlank() && isValidUuid(it) }.distinct()
        if (cleanIds.isEmpty()) return@withContext emptyMap()
        val result = mutableMapOf<String, MutableList<com.example.security.UserWarningRow>>()
        cleanIds.chunked(40).forEach { chunk ->
            runCatching {
                ensureValidAccessToken(forceRefresh = false)
                val rows = from("user_warnings")
                    .select("*") {
                        filter { inList("user_id", chunk) }
                        order("created_at", ascending = false)
                        limit(200)
                    }
                    .decodeList<JsonObject>()
                    .map { parseUserWarningJson(it) }
                rows.forEach { w ->
                    if (w.user_id.isNotBlank()) {
                        result.getOrPut(w.user_id) { mutableListOf() }.add(w)
                    }
                }
            }.onFailure { e ->
                Log.w("MODERATION", "fetchWarningsForUsers failed: ${e.message}")
            }
        }
        result
    }

    suspend fun invokeBanUserEdgeFunction(
        action: String,
        targetUserId: String,
        reportId: String? = null,
        warningText: String? = null,
        reason: String? = null,
        duration: String? = null
    ): com.example.security.BanUserEdgeResult = withContext(Dispatchers.IO) {
        val cleanAction = action.trim().lowercase()
        val cleanTargetId = targetUserId.trim().removePrefix("peep_")
        if (cleanTargetId.isBlank() || !isValidUuid(cleanTargetId)) {
            return@withContext com.example.security.BanUserEdgeResult(
                ok = false,
                error = "No valid account ID for this report"
            )
        }
        // Safety guard: never warn or ban the owner account
        val targetProfile = runCatching { fetchProfileById(cleanTargetId) }.getOrNull()
        if (targetProfile?.is_owner == true && cleanAction != "unban") {
            return@withContext com.example.security.BanUserEdgeResult(
                ok = false,
                error = "Cannot $cleanAction the owner account"
            )
        }
        if (!isConfigured()) {
            return@withContext com.example.security.BanUserEdgeResult(
                ok = false,
                error = "Supabase is not configured"
            )
        }
        runCatching {
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            var activeToken = currentAccessToken?.takeIf { it.isNotBlank() }
                ?: ensureValidAccessToken(forceRefresh = true)?.takeIf { it.isNotBlank() }
                ?: return@runCatching com.example.security.BanUserEdgeResult(
                    ok = false,
                    error = "Not signed in (missing owner JWT). Please sign in again."
                )
            val url = "$baseUrl/functions/v1/ban-user"
            val bodyJson = buildJsonObject {
                put("action", cleanAction)
                put("target_user_id", cleanTargetId)
                if (!reportId.isNullOrBlank()) {
                    put("report_id", reportId.trim())
                }
                if (cleanAction == "warn" && !warningText.isNullOrBlank()) {
                    put("warning_text", warningText.trim())
                }
                if (cleanAction == "ban") {
                    put("reason", reason?.trim()?.ifBlank { "Impersonation" } ?: "Impersonation")
                    put("duration", duration?.trim()?.ifBlank { "forever" } ?: "forever")
                }
            }.toString()

            val client = OkHttpClient.Builder()
                .connectTimeout(15000, TimeUnit.MILLISECONDS)
                .writeTimeout(15000, TimeUnit.MILLISECONDS)
                .readTimeout(15000, TimeUnit.MILLISECONDS)
                .build()

            fun buildReq(token: String) = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(buildReq(activeToken)).execute().use { resp ->
                var code = resp.code
                var raw = resp.body?.string().orEmpty()
                var httpOk = resp.isSuccessful
                if (!httpOk && (code == 401 || code == 403 || raw.contains("jwt", ignoreCase = true))) {
                    val refreshed = ensureValidAccessToken(forceRefresh = true)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        activeToken = refreshed
                        client.newCall(buildReq(activeToken)).execute().use { retryResp ->
                            code = retryResp.code
                            raw = retryResp.body?.string().orEmpty()
                            httpOk = retryResp.isSuccessful
                        }
                    }
                }
                Log.d("MODERATION", "ban-user action=$cleanAction HTTP $code body=$raw")
                val parsedObj = runCatching {
                    Json { ignoreUnknownKeys = true }.parseToJsonElement(raw).jsonObject
                }.getOrNull()
                val okField = parsedObj?.get("ok")?.jsonPrimitive?.booleanOrNull
                val errField = parsedObj?.get("error")?.jsonPrimitive?.contentOrNull
                    ?: parsedObj?.get("message")?.jsonPrimitive?.contentOrNull
                val msgField = parsedObj?.get("message")?.jsonPrimitive?.contentOrNull
                val isOk = httpOk && (okField == true)
                if (isOk) {
                    inMemoryProfileCache.remove(cleanTargetId)
                    com.example.security.BanUserEdgeResult(ok = true, message = msgField)
                } else {
                    val exactErr = errField?.takeIf { it.isNotBlank() }
                        ?: raw.takeIf { it.isNotBlank() }
                        ?: "Request failed (HTTP $code)"
                    com.example.security.BanUserEdgeResult(ok = false, error = exactErr)
                }
            }
        }.getOrElse { e ->
            Log.e("MODERATION", "ban-user edge error: ${e.message}", e)
            com.example.security.BanUserEdgeResult(ok = false, error = e.message ?: "Network error")
        }
    }

    suspend fun banImpersonator(
        reportId: String,
        reportedId: String,
        duration: String = "forever",
        reason: String = "Impersonation"
    ): Boolean = invokeBanUserEdgeFunction(
        action = "ban",
        targetUserId = reportedId,
        reportId = reportId,
        reason = reason,
        duration = duration
    ).ok

    suspend fun fetchAppConfigResult(
        cachedConfig: com.example.maintenance.AppConfigState
    ): com.example.maintenance.MaintenanceFetchOutcome = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext com.example.maintenance.MaintenanceFetchOutcome.Offline(
                cachedConfig = cachedConfig,
                reason = "Supabase is not configured"
            )
        }
        try {
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val activeToken = currentAccessToken?.takeIf { it.isNotBlank() } ?: anonKey
            val url = "$baseUrl/rest/v1/app_config?id=eq.1&select=maintenance_mode,maintenance_title,maintenance_message,maintenance_details"
            val client = OkHttpClient.Builder()
                .connectTimeout(10000, TimeUnit.MILLISECONDS)
                .readTimeout(10000, TimeUnit.MILLISECONDS)
                .build()
            val req = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $activeToken")
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val code = resp.code
                val raw = resp.body?.string().orEmpty()
                Log.d("MAINTENANCE", "fetchAppConfig HTTP $code body=$raw")
                if (!resp.isSuccessful) {
                    if (com.example.maintenance.MaintenanceManager.isQuotaOrRestrictedError(code, raw)) {
                        return@withContext com.example.maintenance.MaintenanceFetchOutcome.QuotaOrRestricted(
                            cachedConfig = cachedConfig,
                            reason = "HTTP $code: ${raw.take(200)}"
                        )
                    }
                    return@withContext com.example.maintenance.MaintenanceFetchOutcome.Offline(
                        cachedConfig = cachedConfig,
                        reason = "HTTP $code"
                    )
                }
                val parsedArray = runCatching {
                    Json { ignoreUnknownKeys = true }.parseToJsonElement(raw).jsonArray
                }.getOrNull()
                val obj = parsedArray?.firstOrNull()?.jsonObject
                if (obj == null) {
                    return@withContext com.example.maintenance.MaintenanceFetchOutcome.Loaded(
                        com.example.maintenance.MaintenanceManager.normalizeConfig(
                            maintenanceMode = false,
                            title = cachedConfig.maintenanceTitle,
                            message = cachedConfig.maintenanceMessage,
                            details = cachedConfig.maintenanceDetails
                        )
                    )
                }
                val mode = obj["maintenance_mode"]?.jsonPrimitive?.booleanOrNull ?: false
                val title = obj["maintenance_title"]?.jsonPrimitive?.contentOrNull
                val message = obj["maintenance_message"]?.jsonPrimitive?.contentOrNull
                val details = obj["maintenance_details"]?.jsonPrimitive?.contentOrNull
                com.example.maintenance.MaintenanceFetchOutcome.Loaded(
                    com.example.maintenance.MaintenanceManager.normalizeConfig(
                        maintenanceMode = mode,
                        title = title,
                        message = message,
                        details = details
                    )
                )
            }
        } catch (e: Exception) {
            Log.w("MAINTENANCE", "fetchAppConfig failed: ${e.message}")
            if (com.example.maintenance.MaintenanceManager.isQuotaOrRestrictedError(0, e.message)) {
                com.example.maintenance.MaintenanceFetchOutcome.QuotaOrRestricted(
                    cachedConfig = cachedConfig,
                    reason = e.message ?: "Quota restricted"
                )
            } else {
                com.example.maintenance.MaintenanceFetchOutcome.Offline(
                    cachedConfig = cachedConfig,
                    reason = e.message ?: "Network error"
                )
            }
        }
    }

    suspend fun updateMaintenanceMode(
        enabled: Boolean
    ): com.example.maintenance.UpdateMaintenanceResult = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext com.example.maintenance.UpdateMaintenanceResult(
                ok = false,
                error = "Supabase is not configured"
            )
        }
        try {
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            var activeToken = currentAccessToken?.takeIf { it.isNotBlank() }
                ?: ensureValidAccessToken(forceRefresh = true)?.takeIf { it.isNotBlank() }
                ?: return@withContext com.example.maintenance.UpdateMaintenanceResult(
                    ok = false,
                    error = "Not signed in (missing owner JWT). Please sign in again."
                )
            val url = "$baseUrl/rest/v1/app_config?id=eq.1"
            val bodyJson = buildJsonObject {
                put("maintenance_mode", enabled)
            }.toString()
            val client = OkHttpClient.Builder()
                .connectTimeout(15000, TimeUnit.MILLISECONDS)
                .writeTimeout(15000, TimeUnit.MILLISECONDS)
                .readTimeout(15000, TimeUnit.MILLISECONDS)
                .build()

            fun buildReq(token: String) = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation")
                .patch(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(buildReq(activeToken)).execute().use { resp ->
                var code = resp.code
                var raw = resp.body?.string().orEmpty()
                var ok = resp.isSuccessful
                if (!ok && (code == 401 || raw.contains("jwt", ignoreCase = true))) {
                    val refreshed = ensureValidAccessToken(forceRefresh = true)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        activeToken = refreshed
                        client.newCall(buildReq(activeToken)).execute().use { retryResp ->
                            code = retryResp.code
                            raw = retryResp.body?.string().orEmpty()
                            ok = retryResp.isSuccessful
                        }
                    }
                }
                Log.d("MAINTENANCE", "updateMaintenanceMode($enabled) HTTP $code body=$raw")
                if (ok) {
                    com.example.maintenance.UpdateMaintenanceResult(ok = true)
                } else {
                    val isQuota = com.example.maintenance.MaintenanceManager.isQuotaOrRestrictedError(code, raw)
                    com.example.maintenance.UpdateMaintenanceResult(
                        ok = false,
                        isQuotaError = isQuota,
                        error = raw.takeIf { it.isNotBlank() }?.take(220) ?: "HTTP $code failed"
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("MAINTENANCE", "updateMaintenanceMode error: ${e.message}", e)
            com.example.maintenance.UpdateMaintenanceResult(
                ok = false,
                isQuotaError = com.example.maintenance.MaintenanceManager.isQuotaOrRestrictedError(0, e.message),
                error = e.message ?: "Network error"
            )
        }
    }

    suspend fun invokeBroadcastPushEdgeFunction(
        title: String,
        body: String,
        type: String
    ): com.example.maintenance.BroadcastPushResult = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext com.example.maintenance.BroadcastPushResult(
                ok = false,
                error = "Supabase is not configured"
            )
        }
        try {
            ensureValidAccessToken(forceRefresh = false)
            val baseUrl = Supabase.supabaseUrl.trimEnd('/')
            val anonKey = Supabase.supabaseKey
            var activeToken = currentAccessToken?.takeIf { it.isNotBlank() }
                ?: ensureValidAccessToken(forceRefresh = true)?.takeIf { it.isNotBlank() }
                ?: return@withContext com.example.maintenance.BroadcastPushResult(
                    ok = false,
                    error = "Not signed in (missing owner JWT). Please sign in again."
                )
            val url = "$baseUrl/functions/v1/broadcast-push"
            val bodyJson = buildJsonObject {
                put("title", title.trim())
                put("body", body.trim())
                put("type", type.trim().lowercase())
                put("channel_id", com.example.ui.components.BroadcastNotificationHelper.CHANNEL_BROADCAST_V2)
                put("android_channel_id", com.example.ui.components.BroadcastNotificationHelper.CHANNEL_BROADCAST_V2)
                put("priority", "high")
                put("sound", "default")
                put("vibrate", true)
            }.toString()

            val client = OkHttpClient.Builder()
                .connectTimeout(20000, TimeUnit.MILLISECONDS)
                .writeTimeout(20000, TimeUnit.MILLISECONDS)
                .readTimeout(20000, TimeUnit.MILLISECONDS)
                .build()

            fun buildReq(token: String) = Request.Builder()
                .url(url)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(buildReq(activeToken)).execute().use { resp ->
                var code = resp.code
                var raw = resp.body?.string().orEmpty()
                var httpOk = resp.isSuccessful
                if (!httpOk && (code == 401 || code == 403 || raw.contains("jwt", ignoreCase = true))) {
                    val refreshed = ensureValidAccessToken(forceRefresh = true)
                    if (!refreshed.isNullOrBlank() && refreshed != activeToken) {
                        activeToken = refreshed
                        client.newCall(buildReq(activeToken)).execute().use { retryResp ->
                            code = retryResp.code
                            raw = retryResp.body?.string().orEmpty()
                            httpOk = retryResp.isSuccessful
                        }
                    }
                }
                Log.d("MAINTENANCE", "broadcast-push type=$type HTTP $code body=$raw")
                val parsedObj = runCatching {
                    Json { ignoreUnknownKeys = true }.parseToJsonElement(raw).jsonObject
                }.getOrNull()
                val okField = parsedObj?.get("ok")?.jsonPrimitive?.booleanOrNull
                val sent = parsedObj?.get("sent")?.jsonPrimitive?.intOrNull
                val total = parsedObj?.get("total")?.jsonPrimitive?.intOrNull
                val msgField = parsedObj?.get("message")?.jsonPrimitive?.contentOrNull
                val errField = parsedObj?.get("error")?.jsonPrimitive?.contentOrNull
                    ?: parsedObj?.get("message")?.jsonPrimitive?.contentOrNull
                val isOk = httpOk && (okField == null || okField == true)
                if (isOk) {
                    com.example.maintenance.BroadcastPushResult(
                        ok = true,
                        sent = sent,
                        total = total,
                        message = msgField
                    )
                } else {
                    com.example.maintenance.BroadcastPushResult(
                        ok = false,
                        error = errField?.takeIf { it.isNotBlank() }
                            ?: raw.takeIf { it.isNotBlank() }
                            ?: "Request failed (HTTP $code)"
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("MAINTENANCE", "broadcast-push error: ${e.message}", e)
            com.example.maintenance.BroadcastPushResult(
                ok = false,
                error = e.message ?: "Network error"
            )
        }
    }

    suspend fun fetchUnreadUserWarnings(userId: String): List<com.example.security.UserWarningRow> = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank() || !isValidUuid(cleanUid)) return@withContext emptyList()
        runCatching {
            from("user_warnings")
                .select {
                    filter {
                        eq("user_id", cleanUid)
                        eq("is_read", false)
                    }
                    order("created_at", ascending = true)
                }
                .decodeList<com.example.security.UserWarningRow>()
        }.getOrDefault(emptyList())
    }

    suspend fun markUserWarningRead(warningId: String): Boolean = withContext(Dispatchers.IO) {
        val cleanId = warningId.trim()
        if (cleanId.isBlank()) return@withContext false
        runCatching {
            from("user_warnings").update(mapOf("is_read" to true)) {
                filter { eq("id", cleanId) }
            }
            true
        }.getOrDefault(false)
    }

    suspend fun fetchActivelyBannedUsersMap(): Map<String, String?> = withContext(Dispatchers.IO) {
        runCatching {
            val rows = from("profiles")
                .select("id,is_banned,banned_until,is_owner") {
                    filter { eq("is_banned", true) }
                }
                .decodeList<SupabaseProfileRow>()
            val nowMs = System.currentTimeMillis()
            rows.filter { row ->
                row.is_owner != true &&
                    com.example.security.ModerationConstants.isUserActivelyBanned(
                        isBanned = row.is_banned,
                        bannedUntil = row.banned_until,
                        nowMs = nowMs
                    )
            }.mapNotNull { row ->
                val cleanId = row.id.trim()
                if (cleanId.isBlank()) null else cleanId to row.banned_until
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    suspend fun fetchActivelyBannedUserIds(): Set<String> = fetchActivelyBannedUsersMap().keys

    suspend fun dismissImpersonationReport(reportId: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            from("impersonation_reports").update(mapOf("status" to "dismissed")) {
                filter { eq("id", reportId) }
            }
            true
        }.getOrDefault(false)
    }

    class SupabaseChannel(val topic: String) {
        private var socket: WebSocket? = null
        private val json = Json { ignoreUnknownKeys = true }
        private var onUpdateCallback: ((JsonObject) -> Unit)? = null
        private var heartbeatJob: kotlinx.coroutines.Job? = null
        private var onBroadcastCallback: ((String, JsonObject) -> Unit)? = null
        private val pendingPostgresConfigs = mutableListOf<Triple<String, String, String>>()
        private var enableBroadcast: Boolean = false

        fun addPostgresChange(
            schema: String = "public",
            table: String,
            filter: String = ""
        ): SupabaseChannel {
            pendingPostgresConfigs.add(Triple(schema, table, filter))
            return this
        }

        fun onBroadcast(handler: (event: String, payload: JsonObject) -> Unit): SupabaseChannel {
            enableBroadcast = true
            onBroadcastCallback = handler
            return this
        }

        fun onPostgresChanges(handler: (JsonObject) -> Unit): SupabaseChannel {
            onUpdateCallback = handler
            return this
        }

        fun connect(): SupabaseChannel {
            heartbeatJob?.cancel()
            heartbeatJob = null
            runCatching { socket?.close(1000, "Reconnect") }
            val cleanUrl = Supabase.supabaseUrl.trim()
            val resolvedBase = if (cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
                cleanUrl
            } else {
                com.megachatgo.data.Supabase.DEFAULT_SUPABASE_URL
            }
            val baseUrl = resolvedBase.replace("https://", "wss://").replace("http://", "ws://").trimEnd('/')
            val anonKey = Supabase.supabaseKey
            val wsUrl = "$baseUrl/realtime/v1/websocket?apikey=$anonKey&vsn=1.0.0"

            val client = OkHttpClient.Builder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .build()

            runCatching {
                val request = Request.Builder().url(wsUrl).build()
                socket = client.newWebSocket(request, object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        val joinMsg = buildJsonObject {
                            put("topic", "realtime:$topic")
                            put("event", "phx_join")
                            put("payload", buildJsonObject {
                                put("config", buildJsonObject {
                                    if (enableBroadcast) {
                                        put("broadcast", buildJsonObject {
                                            put("self", false)
                                            put("ack", false)
                                        })
                                    }
                                    if (pendingPostgresConfigs.isNotEmpty()) {
                                        put("postgres_changes", buildJsonArray {
                                            pendingPostgresConfigs.forEach { (schema, table, filter) ->
                                                add(buildJsonObject {
                                                    put("schema", schema)
                                                    put("table", table)
                                                    put("event", "*")
                                                    if (filter.isNotBlank()) {
                                                        put("filter", filter)
                                                    }
                                                })
                                            }
                                        })
                                    }
                                })
                                currentAccessToken?.takeIf { it.isNotBlank() }?.let { put("access_token", it) }
                            })
                            put("ref", "1")
                        }
                        webSocket.send(joinMsg.toString())

                        heartbeatJob?.cancel()
                        heartbeatJob = CoroutineScope(Dispatchers.IO).launch {
                            while (true) {
                                delay(30000)
                                val heartbeat = buildJsonObject {
                                    put("topic", "phoenix")
                                    put("event", "heartbeat")
                                    put("payload", buildJsonObject {})
                                    put("ref", "hb")
                                }
                                if (!webSocket.send(heartbeat.toString())) break
                            }
                        }
                    }

                    override fun onMessage(webSocket: WebSocket, text: String) {
                        try {
                            val msg = json.parseToJsonElement(text).jsonObject
                            val event = msg["event"]?.jsonPrimitive?.content
                            if (event == "postgres_changes") {
                                val rawPayload = msg["payload"]?.jsonObject
                                if (rawPayload != null) {
                                    val normalized = rawPayload["data"]?.runCatching { jsonObject }?.getOrNull() ?: rawPayload
                                    onUpdateCallback?.invoke(normalized)
                                }
                            } else if (event == "broadcast") {
                                val payloadWrapper = msg["payload"]?.jsonObject ?: return
                                val broadcastEvent = payloadWrapper["event"]?.jsonPrimitive?.content.orEmpty()
                                val innerPayload = payloadWrapper["payload"]?.jsonObject ?: payloadWrapper
                                onBroadcastCallback?.invoke(broadcastEvent, innerPayload)
                            }
                        } catch (e: Exception) {
                            Log.e("SUPABASE_REALTIME", "Error parsing message: ${e.message}")
                        }
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        Log.d("SUPABASE_REALTIME", "WebSocket status update / closed: ${t.message}")
                    }
                })
            }.onFailure { t ->
                Log.w("SUPABASE_REALTIME", "Failed to initialize WebSocket: ${t.message}")
            }
            return this
        }

        fun sendBroadcast(event: String, payload: JsonObject): Boolean {
            val ws = socket ?: return false
            val frame = buildJsonObject {
                put("topic", "realtime:$topic")
                put("event", "broadcast")
                put("payload", buildJsonObject {
                    put("type", "broadcast")
                    put("event", event)
                    put("payload", payload)
                })
                put("ref", System.currentTimeMillis().toString())
            }.toString()
            return runCatching { ws.send(frame) }.getOrDefault(false)
        }

        fun postgresChangeFilter(
            schema: String = "public",
            table: String,
            filter: String = "",
            onUpdate: (JsonObject) -> Unit
        ): SupabaseChannel {
            pendingPostgresConfigs.clear()
            pendingPostgresConfigs.add(Triple(schema, table, filter))
            this.onUpdateCallback = onUpdate
            return connect()
        }

        fun subscribe() {
            if (socket == null && (pendingPostgresConfigs.isNotEmpty() || enableBroadcast)) {
                connect()
            }
        }

        fun unsubscribe() {
            heartbeatJob?.cancel()
            heartbeatJob = null
            try {
                socket?.close(1000, "Unsubscribed")
            } catch (_: Exception) {}
            socket = null
        }
    }
}

class PostgrestQueryBuilder {
    val filters = mutableListOf<PostgrestFilter>()
    var orderColumn: String? = null
    var orderAscending: Boolean = true
    var limitCount: Int? = null

    fun filter(block: PostgrestFilterBuilder.() -> Unit) {
        PostgrestFilterBuilder(filters).apply(block)
    }

    fun order(column: String, ascending: Boolean = true) {
        orderColumn = column
        orderAscending = ascending
    }

    fun limit(count: Int) {
        limitCount = count
    }
}

class PostgrestFilterBuilder(val filters: MutableList<PostgrestFilter>) {
    fun eq(column: String, value: Any) {
        filters.add(PostgrestFilter(column, "eq", value.toString()))
    }
    fun neq(column: String, value: Any) {
        filters.add(PostgrestFilter(column, "neq", value.toString()))
    }
    fun ilike(column: String, value: Any) {
        filters.add(PostgrestFilter(column, "ilike", value.toString()))
    }
    fun gt(column: String, value: Any) {
        filters.add(PostgrestFilter(column, "gt", value.toString()))
    }
    fun lt(column: String, value: Any) {
        filters.add(PostgrestFilter(column, "lt", value.toString()))
    }
    fun exact(column: String, value: Any?) {
        if (value == null) {
            filters.add(PostgrestFilter(column, "is", "null"))
        } else {
            filters.add(PostgrestFilter(column, "eq", value.toString()))
        }
    }
    fun inList(column: String, values: List<String>) {
        if (values.isEmpty()) return
        val encoded = values.joinToString(",") { it.trim() }
        filters.add(PostgrestFilter(column, "in", encoded))
    }
    fun notTrue(column: String) {
        filters.add(PostgrestFilter(column, "not_is_true", "true"))
    }
    fun or(block: PostgrestFilterBuilder.() -> Unit) {
        val subFilters = mutableListOf<PostgrestFilter>()
        PostgrestFilterBuilder(subFilters).apply(block)
        val orExpr = subFilters.joinToString(",") { filter ->
            "${filter.column}.${filter.op}.${filter.value}"
        }
        filters.add(PostgrestFilter("or", "expr", "($orExpr)"))
    }
}

data class PostgrestFilter(
    val column: String,
    val op: String,
    val value: String
)

@PublishedApi
internal suspend fun executePostgrestQueryWithStatus(
    table: String,
    filters: List<PostgrestFilter>,
    columns: String = "*",
    limit: Int? = null,
    orderColumn: String? = null,
    orderAscending: Boolean = true
): Triple<Boolean, Int, String?> = withContext(Dispatchers.IO) {
    try {
        SupabaseClient.ensureValidAccessToken(forceRefresh = false)
        val baseUrl = SupabaseClient.effectiveBaseUrl()
        val anonKey = Supabase.supabaseKey
        val urlBuilder = StringBuilder("$baseUrl/rest/v1/$table?select=${URLEncoder.encode(columns, "UTF-8")}")
        for (f in filters) {
            val safeVal = SupabaseClient.sanitizeUuidColumnValue(table, f.column, f.value)
            when (f.op) {
                "eq" -> urlBuilder.append("&").append(f.column).append("=eq.").append(URLEncoder.encode(safeVal, "UTF-8"))
                "neq" -> urlBuilder.append("&").append(f.column).append("=neq.").append(URLEncoder.encode(safeVal, "UTF-8"))
                "gt" -> urlBuilder.append("&").append(f.column).append("=gt.").append(URLEncoder.encode(safeVal, "UTF-8"))
                "lt" -> urlBuilder.append("&").append(f.column).append("=lt.").append(URLEncoder.encode(safeVal, "UTF-8"))
                "ilike" -> urlBuilder.append("&").append(f.column).append("=ilike.").append(URLEncoder.encode(f.value, "UTF-8"))
                "in" -> urlBuilder.append("&").append(f.column).append("=in.(").append(f.value).append(")")
                "is" -> urlBuilder.append("&").append(f.column).append("=is.").append(URLEncoder.encode(f.value, "UTF-8"))
                "not_is_true" -> urlBuilder.append("&").append(f.column).append("=not.is.true")
                "expr" -> urlBuilder.append("&").append(f.column).append("=").append(URLEncoder.encode(f.value, "UTF-8"))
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

        val requestUrl = urlBuilder.toString()
        fun runOnce(authToken: String): Triple<Boolean, Int, String?> {
            val request = Request.Builder()
                .url(requestUrl)
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $authToken")
                .header("Accept", "application/json")
                .build()
            return client.newCall(request).execute().use { response ->
                val body = response.body?.string()
                Triple(response.isSuccessful, response.code, body)
            }
        }

        val firstToken = SupabaseClient.currentAccessToken ?: anonKey
        var (ok, code, body) = runOnce(firstToken)
        if (!ok && (code == 401 || code == 403 || (body != null && body.contains("jwt", ignoreCase = true)))) {
            val refreshed = SupabaseClient.ensureValidAccessToken(forceRefresh = true)
            if (!refreshed.isNullOrBlank() && refreshed != firstToken) {
                val retry = runOnce(refreshed)
                ok = retry.first
                code = retry.second
                body = retry.third
            }
        }
        if (!ok) {
            Log.w("MEGA_POSTGREST", "Query $table failed ($code): $body")
        }
        Triple(ok, code, body)
    } catch (e: Exception) {
        Log.w("MEGA_POSTGREST", "Query $table failed: ${e.message}")
        Triple(false, -1, null)
    }
}

@PublishedApi
internal suspend fun executePostgrestQuery(
    table: String,
    filters: List<PostgrestFilter>,
    columns: String = "*",
    limit: Int? = null,
    orderColumn: String? = null,
    orderAscending: Boolean = true
): String? {
    val (ok, _, body) = executePostgrestQueryWithStatus(
        table = table,
        filters = filters,
        columns = columns,
        limit = limit,
        orderColumn = orderColumn,
        orderAscending = orderAscending
    )
    return if (ok) body else null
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
    fun eq(column: String, value: Any): PostgrestResult {
        query.filters.add(PostgrestFilter(column, "eq", value.toString()))
        return this
    }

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
        throw Exception("Profile not found in $table")
    }

    suspend inline fun <reified T> decodeList(): List<T> {
        val rawBody = executePostgrestQuery(table, query.filters, columns, limit = query.limitCount, orderColumn = query.orderColumn, orderAscending = query.orderAscending)
        if (!rawBody.isNullOrBlank()) {
            val jsonSerializer = Json {
                ignoreUnknownKeys = true
                isLenient = true
                explicitNulls = false
                coerceInputValues = true
            }
            val jsonArray = runCatching {
                jsonSerializer.parseToJsonElement(rawBody).jsonArray
            }.getOrNull() ?: return emptyList()
            val results = ArrayList<T>(jsonArray.size)
            for (element in jsonArray) {
                try {
                    results.add(jsonSerializer.decodeFromJsonElement<T>(element))
                } catch (e: Exception) {
                    Log.w("MEGA_POSTGREST", "Skipping malformed row in $table: ${e.message}")
                }
            }
            return results
        }
        return emptyList()
    }

    suspend fun collect(collector: suspend (List<JsonObject>) -> Unit) {
        val list = decodeList<JsonObject>()
        collector(list)
    }
}
