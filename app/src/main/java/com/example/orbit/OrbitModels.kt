package com.example.orbit

import android.content.Context
import android.net.Uri
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.security.SecureRandom
import java.time.Instant
import java.time.OffsetDateTime
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

const val ORBIT_SHARE_BASE_URL = "https://thamisohaneul.github.io/megachat-go/orbit/?code="
const val ORBIT_DEEP_LINK_SCHEME_PREFIX = "megachat-go://orbit/"

@Serializable
data class OrbitRoom(
    val id: String = "",
    @SerialName("host_id") val hostId: String = "",
    val type: String = "open", // "private" | "open"
    val mode: String = "watch", // "watch" | "listen" | "look"
    val title: String = "",
    @SerialName("cover_url") val coverUrl: String? = null,
    val status: String = "live", // "live" | "ended"
    @SerialName("allow_guests") val allowGuests: Boolean = true,
    @SerialName("join_requests") val joinRequests: Boolean = false,
    @SerialName("allow_comments") val allowComments: Boolean = true,
    @SerialName("allow_reactions") val allowReactions: Boolean = true,
    @SerialName("guests_can_suggest") val guestsCanSuggest: Boolean = true,
    @SerialName("save_replay") val saveReplay: Boolean = false,
    @SerialName("theme_id") val themeId: String = "nebula_purple",
    @SerialName("invite_expires_at") val inviteExpiresAt: String? = null,
    @SerialName("current_queue_id") val currentQueueId: String? = null,
    @SerialName("current_media_index") val currentMediaIndex: Int = 0,
    @SerialName("playback_state") val playbackState: String = "paused", // "playing" | "paused"
    @SerialName("playback_position_seconds") val playbackPositionSeconds: Double = 0.0,
    @SerialName("playback_updated_at") val playbackUpdatedAt: String? = null,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("ended_at") val endedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
) {
    val isPrivate: Boolean get() = type.equals("private", ignoreCase = true)
    val isLive: Boolean get() = status.equals("live", ignoreCase = true)
    val isPlaying: Boolean get() = playbackState.equals("playing", ignoreCase = true)
}

@Serializable
data class OrbitInvite(
    val id: String = "",
    @SerialName("room_id") val roomId: String = "",
    val code: String = "",
    @SerialName("invited_user_id") val invitedUserId: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("revoked_at") val revokedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
) {
    val isRevoked: Boolean get() = !revokedAt.isNullOrBlank()
    val isExpired: Boolean
        get() {
            val exp = expiresAt?.takeIf { it.isNotBlank() } ?: return false
            val expMs = parseOrbitIsoMs(exp)
            return expMs > 0L && System.currentTimeMillis() > expMs
        }
}

@Serializable
data class OrbitParticipant(
    val id: String = "",
    @SerialName("room_id") val roomId: String = "",
    @SerialName("user_id") val userId: String? = null,
    @SerialName("guest_id") val guestId: String? = null,
    @SerialName("guest_name") val guestName: String? = null,
    val role: String = "member", // "host" | "member" | "guest"
    val status: String = "joined", // "waiting" | "joined" | "declined" | "left" | "kicked"
    @SerialName("mic_on") val micOn: Boolean = false,
    @SerialName("muted_by_host") val mutedByHost: Boolean = false,
    @SerialName("hand_raised") val handRaised: Boolean = false,
    @SerialName("can_speak") val canSpeak: Boolean = false,
    @SerialName("joined_at") val joinedAt: String? = null,
    @SerialName("left_at") val leftAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null
) {
    val isHost: Boolean get() = role.equals("host", ignoreCase = true)
    val isGuest: Boolean get() = role.equals("guest", ignoreCase = true) || (!guestId.isNullOrBlank() && userId.isNullOrBlank())
    val identityKey: String get() = userId?.takeIf { it.isNotBlank() } ?: guestId?.takeIf { it.isNotBlank() } ?: id
}

@Serializable
data class OrbitQueueItem(
    val id: String = "",
    @SerialName("room_id") val roomId: String = "",
    val url: String? = null,
    val source: String = "web", // megachat_post | youtube | dailymotion | archive | peertube | uploaded_audio | spotify | soundcloud | audius | shazam | apple_music | twitch | direct_video | direct_audio | image | web
    val title: String? = null,
    val artist: String? = null,
    @SerialName("external_id") val externalId: String? = null,
    @SerialName("post_id") val postId: String? = null,
    @SerialName("post_author_username") val postAuthorUsername: String? = null,
    @SerialName("post_media_type") val postMediaType: String? = null,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerialName("duration_seconds") val durationSeconds: Double? = null,
    val note: String? = null,
    @SerialName("added_by") val addedBy: String? = null,
    @SerialName("added_by_guest_id") val addedByGuestId: String? = null,
    val position: Int = 0,
    val status: String = "queued", // "suggested" | "queued" | "playing" | "played" | "removed"
    @SerialName("created_at") val createdAt: String? = null
) {
    val safeUrl: String get() = url.orEmpty()
    val safeTitle: String get() = title.orEmpty()
    val isMegaChatPost: Boolean get() = source.equals("megachat_post", ignoreCase = true) || !postId.isNullOrBlank()
    val hasPublicSnapshot: Boolean
        get() = !url.isNullOrBlank() || !thumbnailUrl.isNullOrBlank() || !title.isNullOrBlank()
}

@Serializable
data class OrbitEvent(
    val id: String = "",
    @SerialName("room_id") val roomId: String = "",
    @SerialName("actor_id") val actorId: String? = null,
    @SerialName("actor_guest_id") val actorGuestId: String? = null,
    @SerialName("event_type") val eventType: String = "", // comment, reaction, raise_hand, change_media, play, pause, seek, kicked, ended, joined, left
    val payload: JsonObject = buildJsonObject {},
    @SerialName("created_at") val createdAt: String? = null
) {
    val commentText: String
        get() = payload["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val actorName: String
        get() = payload["name"]?.jsonPrimitive?.contentOrNull
            ?: payload["guest_name"]?.jsonPrimitive?.contentOrNull
            ?: payload["actor_name"]?.jsonPrimitive?.contentOrNull
            ?: "Someone"
    val actorAvatar: String
        get() = payload["avatar_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val reactionKey: String
        get() = payload["reaction"]?.jsonPrimitive?.contentOrNull
            ?: payload["key"]?.jsonPrimitive?.contentOrNull
            ?: "heart"
}

@Serializable
data class OrbitCommentLike(
    val id: String = "",
    @SerialName("room_id") val roomId: String = "",
    @SerialName("comment_event_id") val commentEventId: String = "",
    @SerialName("user_id") val userId: String? = null,
    @SerialName("guest_id") val guestId: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class OrbitReactionRow(
    val id: String = "",
    @SerialName("room_id") val roomId: String = "",
    @SerialName("user_id") val userId: String? = null,
    @SerialName("guest_id") val guestId: String? = null,
    @SerialName("guest_name") val guestName: String? = null,
    val reaction: String = "",
    @SerialName("tap_count") val tapCount: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

enum class OrbitReactionType(
    val key: String,
    val emoji: String,
    val label: String,
    val barColorHex: Long
) {
    LOVE("love", "❤️", "Love", 0xFFFB7185),
    HAHA("haha", "😂", "Haha", 0xFFFACC15),
    FIRE("fire", "🔥", "Fire", 0xFFF97316),
    WOW("wow", "😮", "Wow", 0xFF38BDF8),
    CLAP("clap", "👏", "Clap", 0xFFA78BFA),
    LIKE("like", "👍", "Like", 0xFF60A5FA);

    companion object {
        val ALL: List<OrbitReactionType> = entries.toList()

        fun fromKey(raw: String?): OrbitReactionType? {
            val clean = raw?.trim()?.lowercase(Locale.US).orEmpty()
            return entries.firstOrNull { it.key == clean }
        }
    }
}

data class OrbitFloatingReaction(
    val id: Long,
    val reactionKey: String,
    val horizontalBias: Float,
    val delayMs: Long = 0L
)

data class OrbitReactorSummary(
    val actorKey: String,
    val userId: String?,
    val guestId: String?,
    val displayName: String,
    val avatarUrl: String,
    val totalCount: Int,
    val topReaction: OrbitReactionType,
    val countsByReaction: Map<String, Int>
)

@Serializable
data class OrbitHostSettings(
    @SerialName("user_id") val userId: String = "",
    @SerialName("default_allow_guests") val defaultAllowGuests: Boolean = true,
    @SerialName("default_join_requests") val defaultJoinRequests: Boolean = false,
    @SerialName("default_allow_comments") val defaultAllowComments: Boolean = true,
    @SerialName("default_allow_reactions") val defaultAllowReactions: Boolean = true,
    @SerialName("default_guests_can_suggest") val defaultGuestsCanSuggest: Boolean = true,
    @SerialName("default_save_replay") val defaultSaveReplay: Boolean = false,
    @SerialName("default_link_expiry_hours") val defaultLinkExpiryHours: Int? = 24, // 1, 24, 168, null
    @SerialName("notify_private_invite") val notifyPrivateInvite: Boolean = true,
    @SerialName("notify_join_requests") val notifyJoinRequests: Boolean = true,
    @SerialName("notify_raise_hand") val notifyRaiseHand: Boolean = true,
    @SerialName("notify_suggested_media") val notifySuggestedMedia: Boolean = true,
    @SerialName("notify_orbit_started") val notifyOrbitStarted: Boolean = false,
    @SerialName("updated_at") val updatedAt: String? = null
)

data class OrbitJoinResult(
    val status: String, // "joined" | "waiting" | error code
    val room: OrbitRoom? = null,
    val participant: OrbitParticipant? = null,
    val livekitUrl: String? = null,
    val livekitToken: String? = null,
    val livekitRoomName: String? = null,
    val errorCode: String? = null,
    val errorMessage: String? = null
)

data class OrbitMediaMetadata(
    val url: String? = null,
    val source: String,
    val title: String? = null,
    val thumbnailUrl: String? = null,
    val durationSeconds: Double? = null,
    val artist: String? = null,
    val externalId: String? = null,
    val postId: String? = null,
    val postAuthorUsername: String? = null,
    val postMediaType: String? = null,
    val isPrivatePost: Boolean = false
)

enum class OrbitMegaChatPostFilter(val label: String) {
    ALL("All"),
    MY_POSTS("My Posts"),
    FOLLOWING("Following")
}

data class OrbitPostMediaSlide(
    val url: String,
    val isVideo: Boolean,
    val thumbnailUrl: String? = null,
    val durationSeconds: Double? = null
)

data class OrbitResolvedPost(
    val id: String,
    val authorId: String,
    val authorUsername: String,
    val authorDisplayName: String,
    val authorAvatarUrl: String? = null,
    val caption: String = "",
    val createdAt: String = "",
    val mediaType: String = "text", // "video" | "image" | "carousel" | "text"
    val slides: List<OrbitPostMediaSlide> = emptyList(),
    val thumbnailUrl: String? = null,
    val durationSeconds: Double? = null,
    val isPrivate: Boolean = false
)

sealed interface OrbitPostLookupResult {
    data object Loading : OrbitPostLookupResult
    data class Loaded(val post: OrbitResolvedPost) : OrbitPostLookupResult
    data class PrivateBlocked(val message: String = "This post is private") : OrbitPostLookupResult
    data class Unavailable(val message: String = "Post unavailable") : OrbitPostLookupResult
    data class Error(val message: String) : OrbitPostLookupResult
}

enum class OrbitMusicCategory(val label: String) {
    ALL("All"),
    MUSIC("Music"),
    MOVIES("Movies"),
    LIVE("Live"),
    SHORTS("Shorts")
}

enum class OrbitMusicSourceFilter(val label: String, val sourceKey: String) {
    ALL("All", "all"),
    YOUTUBE("YouTube", "youtube"),
    DAILYMOTION("Dailymotion", "dailymotion"),
    ARCHIVE("Archive", "archive"),
    PEERTUBE("PeerTube", "peertube"),
    SOUNDCLOUD("SoundCloud", "soundcloud"),
    AUDIUS("Audius", "audius")
}

data class OrbitSearchResultItem(
    val source: String,
    val externalId: String,
    val url: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String? = null,
    val durationSeconds: Double? = null,
    val isLive: Boolean = false,
    val isShort: Boolean = false,
    val isAudioOnly: Boolean = false,
    val year: String? = null,
    val licence: String? = null,
    val playCount: Long? = null,
    val embedUrl: String? = null,
    val instanceHost: String? = null
) {
    val selectionKey: String get() = "${source.lowercase(Locale.US)}:$externalId"
    fun toMetadata(): OrbitMediaMetadata = OrbitMediaMetadata(
        url = url,
        source = source,
        title = title,
        thumbnailUrl = thumbnailUrl,
        durationSeconds = durationSeconds,
        artist = artist.takeIf { it.isNotBlank() },
        externalId = externalId.takeIf { it.isNotBlank() }
    )
}

data class OrbitSearchSourceError(
    val source: String,
    val message: String
)

data class OrbitSearchResponse(
    val items: List<OrbitSearchResultItem>,
    val sourceErrors: List<OrbitSearchSourceError>
)

@Serializable
data class OrbitLibraryItem(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val source: String = "",
    @SerialName("external_id") val externalId: String = "",
    val url: String = "",
    val title: String = "",
    val artist: String? = null,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerialName("duration_seconds") val durationSeconds: Double? = null,
    @SerialName("created_at") val createdAt: String? = null
) {
    fun toMetadata(): OrbitMediaMetadata = OrbitMediaMetadata(
        url = url,
        source = source,
        title = title,
        thumbnailUrl = thumbnailUrl,
        durationSeconds = durationSeconds,
        artist = artist,
        externalId = externalId.takeIf { it.isNotBlank() }
    )
}

fun interleaveOrbitSearchResults(
    bySource: Map<String, List<OrbitSearchResultItem>>,
    order: List<String> = bySource.keys.toList()
): List<OrbitSearchResultItem> {
    val orderedKeys = order.filter { !bySource[it].isNullOrEmpty() }
    if (orderedKeys.isEmpty()) return emptyList()
    val maxLen = orderedKeys.maxOf { bySource[it]?.size ?: 0 }
    val out = mutableListOf<OrbitSearchResultItem>()
    for (idx in 0 until maxLen) {
        for (k in orderedKeys) {
            val list = bySource[k] ?: continue
            if (idx < list.size) out += list[idx]
        }
    }
    return out
}

data class OrbitSpeakingState(
    val isSpeaking: Boolean = false,
    val level: Float = 0f
)

data class OrbitParticipantProfileLite(
    val key: String,
    val displayName: String,
    val handle: String = "",
    val avatarUrl: String = ""
)

data class OrbitHistoryRow(
    val room: OrbitRoom,
    val participantCount: Int = 0,
    val mediaCount: Int = 0,
    val inviteCode: String = "",
    val coverThumbnailUrl: String? = null
)

data class OrbitLiveOpenItem(
    val room: OrbitRoom,
    val inviteCode: String = "",
    val thumbnailUrl: String? = null,
    val joinedCount: Int = 0,
    val joinedUserIds: List<String> = emptyList(),
    val commentLikesCount: Int = 0,
    val totalReactionsCount: Int = 0,
    val stackedConnectionProfiles: List<OrbitParticipantProfileLite> = emptyList()
)

data class OrbitInAppAlert(
    val id: Long = System.nanoTime(),
    val title: String,
    val message: String,
    val actionType: String = "info" // "request" | "hand" | "suggest" | "info"
)

data class OrbitRoomUiState(
    val isLoading: Boolean = false,
    val isJoining: Boolean = false,
    val errorCode: String? = null,
    val errorMessage: String? = null,
    val rlsDiagnostic: String? = null,
    val room: OrbitRoom? = null,
    val invite: OrbitInvite? = null,
    val participants: List<OrbitParticipant> = emptyList(),
    val selfParticipant: OrbitParticipant? = null,
    val queue: List<OrbitQueueItem> = emptyList(),
    val events: List<OrbitEvent> = emptyList(),
    val hasMoreOlderComments: Boolean = false,
    val isLoadingOlderComments: Boolean = false,
    val commentLikes: List<OrbitCommentLike> = emptyList(),
    val guestLocalLikedCommentIds: Set<String> = emptySet(),
    val livekitUrl: String? = null,
    val livekitToken: String? = null,
    val livekitRoomName: String? = null,
    val isMicEnabledLocal: Boolean = false,
    val isLiveKitConnected: Boolean = false,
    val syncStatusText: String = "Synced with host",
    val unreadCommentsCount: Int = 0,
    val isCommentsVisible: Boolean = true,
    val inAppAlert: OrbitInAppAlert? = null,
    val profileCache: Map<String, OrbitParticipantProfileLite> = emptyMap(),
    val lastSummaryRoom: OrbitRoom? = null,
    val lastSummaryParticipants: List<OrbitParticipant> = emptyList(),
    val lastSummaryQueue: List<OrbitQueueItem> = emptyList(),
    val lastSummaryEvents: List<OrbitEvent> = emptyList(),
    val lastSummaryCommentLikes: List<OrbitCommentLike> = emptyList(),
    val lastSummaryReactions: List<OrbitReactionRow> = emptyList(),
    val lastSummaryInviteCode: String = "",
    val reactionRows: List<OrbitReactionRow> = emptyList(),
    val localOptimisticReactions: Map<String, Int> = emptyMap(),
    val floatingReactions: List<OrbitFloatingReaction> = emptyList(),
    val pendingReactionQueueCount: Int = 0,
    val reactionSyncError: String? = null
) {
    val reactionCountsByType: Map<String, Int>
        get() {
            val totals = mutableMapOf<String, Int>()
            OrbitReactionType.ALL.forEach { totals[it.key] = 0 }
            reactionRows.forEach { row ->
                val spec = OrbitReactionType.fromKey(row.reaction) ?: return@forEach
                totals[spec.key] = (totals[spec.key] ?: 0) + row.tapCount.coerceAtLeast(0)
            }
            localOptimisticReactions.forEach { (key, pending) ->
                val spec = OrbitReactionType.fromKey(key) ?: return@forEach
                totals[spec.key] = (totals[spec.key] ?: 0) + pending.coerceAtLeast(0)
            }
            return totals
        }

    val totalReactionsCount: Int
        get() = reactionCountsByType.values.sum()
}

data class OrbitCleanupActionState(
    val inProgressRoomId: String? = null,
    val lastErrorRoomId: String? = null,
    val lastErrorMessage: String? = null,
    val completedCleanupRoomIds: Set<String> = emptySet()
)

data class OrbitCleanupResult(
    val ok: Boolean = true,
    val roomId: String = "",
    val deletedFiles: Int = 0,
    val clearedThumbnails: Int = 0,
    val saveReplay: Boolean? = null,
    val message: String? = null
)

object OrbitInviteCodeHelper {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
    private val random = SecureRandom()

    private val UUID_REGEX = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    )
    private val INVITE_CODE_REGEX = Regex("^orb_[po]_[A-Za-z0-9_-]{4,}$")

    enum class OrbitJoinTargetKind {
        INVITE_CODE,
        ORBIT_UUID,
        EMPTY
    }

    data class ParsedOrbitJoinTarget(
        val kind: OrbitJoinTargetKind,
        val normalizedValue: String,
        val rawInput: String
    ) {
        val isValid: Boolean get() = kind != OrbitJoinTargetKind.EMPTY && normalizedValue.isNotBlank()
    }

    fun isUuid(raw: String?): Boolean {
        val clean = raw?.trim().orEmpty()
        return clean.isNotEmpty() && UUID_REGEX.matches(clean)
    }

    fun isInviteCode(raw: String?): Boolean {
        val clean = raw?.trim().orEmpty()
        return clean.isNotEmpty() && INVITE_CODE_REGEX.matches(clean)
    }

    fun generatePrivateCode(): String = "orb_p_" + randomChars(12)
    fun generateOpenCode(): String = "orb_o_" + randomChars(12)

    private fun randomChars(len: Int): String = buildString(len) {
        repeat(len) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
    }

    fun buildShareUrl(code: String): String {
        val clean = extractCode(code).ifBlank { code.trim() }
        return "$ORBIT_SHARE_BASE_URL${Uri.encode(clean)}"
    }

    fun buildAppSchemeUrl(code: String): String {
        val clean = extractCode(code).ifBlank { code.trim() }
        return "$ORBIT_DEEP_LINK_SCHEME_PREFIX${Uri.encode(clean)}"
    }

    /**
     * Universal Orbit target extractor supporting all 4 formats:
     * 1. Raw Orbit UUID (`orbit_rooms.id`)
     * 2. Private invite code (`orb_p_*`)
     * 3. Open invite code (`orb_o_*`)
     * 4. Full HTTPS or megachat-go:// invite/deep links containing either a code or UUID.
     * Implemented using pure Kotlin / java.net.URI so it runs identically in app & JVM tests.
     */
    fun parseJoinTarget(rawInput: String?): ParsedOrbitJoinTarget {
        val trimmed = rawInput?.trim().orEmpty()
        if (trimmed.isBlank()) {
            return ParsedOrbitJoinTarget(OrbitJoinTargetKind.EMPTY, "", "")
        }

        val extracted = extractCode(trimmed)
        if (isInviteCode(extracted)) {
            return ParsedOrbitJoinTarget(OrbitJoinTargetKind.INVITE_CODE, extracted, trimmed)
        }
        if (isUuid(extracted)) {
            return ParsedOrbitJoinTarget(OrbitJoinTargetKind.ORBIT_UUID, extracted.lowercase(Locale.US), trimmed)
        }
        return ParsedOrbitJoinTarget(OrbitJoinTargetKind.EMPTY, extracted, trimmed)
    }

    private fun cleanTokenSegment(candidate: String?): String {
        val clean = candidate?.trim().orEmpty()
            .substringBefore("&")
            .substringBefore("#")
            .substringBefore("?")
            .substringBefore("/")
            .trim()
        return if (clean.equals("orbit", ignoreCase = true) || clean.equals("megachat-go", ignoreCase = true)) "" else clean
    }

    private fun extractQueryParam(rawQuery: String?, key: String): String? {
        if (rawQuery.isNullOrBlank()) return null
        return rawQuery.split('&').firstNotNullOfOrNull { pair ->
            val eqIdx = pair.indexOf('=')
            if (eqIdx <= 0) return@firstNotNullOfOrNull null
            val k = pair.substring(0, eqIdx).trim()
            if (!k.equals(key, ignoreCase = true)) return@firstNotNullOfOrNull null
            val rawVal = pair.substring(eqIdx + 1)
            runCatching { java.net.URLDecoder.decode(rawVal, "UTF-8") }.getOrDefault(rawVal).trim()
        }?.takeIf { it.isNotBlank() }
    }

    fun extractCode(rawInput: String?): String {
        val trimmed = rawInput?.trim().orEmpty()
        if (trimmed.isBlank()) return ""
        if (trimmed.startsWith("orb_p_") || trimmed.startsWith("orb_o_")) {
            return cleanTokenSegment(trimmed)
        }
        if (isUuid(trimmed)) {
            return trimmed.lowercase(Locale.US)
        }
        val bareNoSlash = trimmed.removePrefix("/").trim()
        if (bareNoSlash.startsWith("orbit/", ignoreCase = true)) {
            val seg = cleanTokenSegment(bareNoSlash.substringAfter("/"))
            if (seg.isNotBlank()) return seg
        }
        return runCatching {
            val uri = java.net.URI(trimmed)
            val query = uri.rawQuery
            val fromQuery = extractQueryParam(query, "code")
                ?: extractQueryParam(query, "invite_code")
                ?: extractQueryParam(query, "orbit_id")
                ?: extractQueryParam(query, "room_id")
                ?: extractQueryParam(query, "id")
            if (!fromQuery.isNullOrBlank()) {
                val cleanedQueryVal = cleanTokenSegment(fromQuery)
                if (cleanedQueryVal.isNotBlank()) {
                    return@runCatching if (isUuid(cleanedQueryVal)) cleanedQueryVal.lowercase(Locale.US) else cleanedQueryVal
                }
            }
            val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            val path = uri.path.orEmpty()
            when {
                (scheme == "megachat-go" || scheme == "megachat" || scheme == "megachatgo") && host == "orbit" -> {
                    val seg = cleanTokenSegment(path.trimStart('/'))
                    if (isUuid(seg)) seg.lowercase(Locale.US) else seg
                }
                path.contains("/orbit/", ignoreCase = true) -> {
                    val idx = path.lowercase(Locale.US).indexOf("/orbit/")
                    val seg = cleanTokenSegment(path.substring(idx + "/orbit/".length))
                    if (isUuid(seg)) seg.lowercase(Locale.US) else seg
                }
                else -> trimmed
            }
        }.getOrDefault(trimmed)
    }

    fun isOrbitUri(uri: Uri?): Boolean {
        if (uri == null) return false
        val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
        val host = uri.host?.lowercase(Locale.US).orEmpty()
        val path = uri.path?.lowercase(Locale.US).orEmpty()
        if ((scheme == "megachat-go" || scheme == "megachat" || scheme == "megachatgo") &&
            (host == "orbit" || path.startsWith("/orbit"))
        ) return true
        if ((scheme == "https" || scheme == "http") &&
            host.contains("thamisohaneul.github.io") &&
            path.startsWith("/megachat-go/orbit")
        ) return true
        return path.startsWith("/orbit/") || path == "/orbit"
    }

    fun isOrbitLinkString(raw: String?): Boolean {
        val s = raw?.trim().orEmpty()
        if (s.isBlank()) return false
        if (s.startsWith("orb_p_") || s.startsWith("orb_o_")) return true
        if (s.startsWith("/orbit/", ignoreCase = true) ||
            s.startsWith("orbit/", ignoreCase = true) ||
            s.equals("/orbit", ignoreCase = true) ||
            s.equals("orbit", ignoreCase = true)
        ) return true
        return runCatching {
            val uri = java.net.URI(s)
            val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            val path = uri.path?.lowercase(Locale.US).orEmpty()
            ((scheme == "megachat-go" || scheme == "megachat" || scheme == "megachatgo") &&
                (host == "orbit" || path.startsWith("/orbit"))) ||
                ((scheme == "https" || scheme == "http") &&
                    host.contains("thamisohaneul.github.io") &&
                    path.startsWith("/megachat-go/orbit")) ||
                path.startsWith("/orbit/")
        }.getOrDefault(false)
    }

    fun detectSource(rawUrl: String): String {
        val u = rawUrl.trim().lowercase(Locale.US)
        return when {
            u.contains("youtube.com") || u.contains("youtu.be") -> "youtube"
            u.contains("dailymotion.com") || u.contains("dai.ly") -> "dailymotion"
            u.contains("archive.org/details") || u.contains("archive.org/download") -> "archive"
            u.contains("soundcloud.com") -> "soundcloud"
            u.contains("audius.co") -> "audius"
            u.contains("spotify.com") -> "spotify"
            u.contains("shazam.com") -> "shazam"
            u.contains("music.apple.com") -> "apple_music"
            u.contains("twitch.tv") -> "twitch"
            extractPeerTubeInfo(rawUrl) != null -> "peertube"
            u.endsWith(".mp4") || u.endsWith(".mov") || u.endsWith(".webm") || u.endsWith(".m3u8") -> "direct_video"
            u.endsWith(".mp3") || u.endsWith(".wav") || u.endsWith(".m4a") || u.endsWith(".aac") || u.endsWith(".ogg") -> "direct_audio"
            u.endsWith(".jpg") || u.endsWith(".jpeg") || u.endsWith(".png") || u.endsWith(".webp") || u.endsWith(".gif") -> "image"
            else -> "web"
        }
    }

    fun extractDailymotionId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        return runCatching {
            val uri = Uri.parse(trimmed)
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            val segs = uri.pathSegments
            when {
                host.contains("dai.ly") -> segs.firstOrNull()?.takeIf { it.isNotBlank() }
                host.contains("dailymotion.com") -> {
                    val idx = segs.indexOfFirst { it.equals("video", true) }
                    if (idx >= 0 && idx + 1 < segs.size) segs[idx + 1].substringBefore("_").takeIf { it.isNotBlank() } else null
                }
                else -> null
            }
        }.getOrNull()
    }

    fun extractArchiveIdentifier(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        return runCatching {
            val uri = Uri.parse(trimmed)
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            if (!host.contains("archive.org")) return@runCatching null
            val segs = uri.pathSegments
            val idx = segs.indexOfFirst { it.equals("details", true) || it.equals("download", true) }
            if (idx >= 0 && idx + 1 < segs.size) segs[idx + 1].takeIf { it.isNotBlank() } else null
        }.getOrNull()
    }

    fun extractPeerTubeInfo(rawUrl: String): Pair<String, String>? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        return runCatching {
            val uri = Uri.parse(trimmed)
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            if (host.isBlank() || !host.contains('.')) return@runCatching null
            val segs = uri.pathSegments
            when {
                segs.size >= 2 && segs[0].equals("w", true) -> {
                    host to segs[1].takeIf { it.length >= 6 }!!
                }
                segs.size >= 3 && segs[0].equals("videos", true) &&
                    (segs[1].equals("watch", true) || segs[1].equals("embed", true)) -> {
                    host to segs[2].takeIf { it.length >= 6 }!!
                }
                else -> null
            }
        }.getOrNull()
    }

    fun extractYouTubeId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        return runCatching {
            val uri = Uri.parse(trimmed)
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            when {
                host.contains("youtu.be") -> uri.pathSegments.firstOrNull()?.takeIf { it.length >= 6 }
                host.contains("youtube.com") -> {
                    uri.getQueryParameter("v")?.takeIf { it.length >= 6 }
                        ?: uri.pathSegments.let { segs ->
                            val idx = segs.indexOfFirst { it == "embed" || it == "shorts" || it == "live" }
                            if (idx >= 0 && idx + 1 < segs.size) segs[idx + 1] else null
                        }
                }
                else -> null
            }
        }.getOrNull()
    }

    fun isValidHttpUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return false
        return runCatching {
            val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
                trimmed
            } else {
                "https://$trimmed"
            }
            val uri = Uri.parse(normalized)
            val host = uri.host.orEmpty()
            host.contains('.') && host.length >= 4
        }.getOrDefault(false)
    }

    fun normalizeHttpUrl(rawUrl: String): String {
        val t = rawUrl.trim()
        return if (t.startsWith("http://", true) || t.startsWith("https://", true)) t else "https://$t"
    }

    fun expiryIsoFromHours(hours: Int?): String? {
        if (hours == null || hours <= 0) return null
        return Instant.now().plusSeconds(hours * 3600L).toString()
    }
}

object OrbitGuestPrefs {
    private const val PREF_NAME = "megachat_orbit_guest_prefs"
    private const val KEY_GUEST_ID = "orbit_guest_id"
    private const val KEY_GUEST_NAME = "orbit_guest_name"

    fun getOrCreateGuestId(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_GUEST_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = "guest_" + UUID.randomUUID().toString().replace("-", "").take(16)
        prefs.edit().putString(KEY_GUEST_ID, created).apply()
        return created
    }

    fun getGuestName(context: Context): String {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GUEST_NAME, "").orEmpty()
    }

    fun saveGuestName(context: Context, name: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GUEST_NAME, name.trim())
            .apply()
    }
}

object OrbitSettingsLocalCache {
    private const val PREF_NAME = "megachat_orbit_host_settings_cache"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun save(context: Context, settings: OrbitHostSettings) {
        if (settings.userId.isBlank()) return
        runCatching {
            val encoded = json.encodeToString(OrbitHostSettings.serializer(), settings)
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString("settings_${settings.userId}", encoded)
                .apply()
        }
    }

    fun load(context: Context, userId: String): OrbitHostSettings? {
        if (userId.isBlank()) return null
        return runCatching {
            val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString("settings_$userId", null) ?: return null
            json.decodeFromString(OrbitHostSettings.serializer(), raw)
        }.getOrNull()
    }

    fun setOrbitStartedExplicitPref(context: Context, userId: String, enabled: Boolean) {
        if (userId.isBlank()) return
        runCatching {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean("notify_orbit_started_explicit_set_$userId", true)
                .putBoolean("notify_orbit_started_enabled_$userId", enabled)
                .apply()
        }
    }

    fun isOrbitStartedNotificationDisabled(context: Context, userId: String): Boolean {
        if (userId.isBlank()) return false
        return runCatching {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val explicitlySet = prefs.getBoolean("notify_orbit_started_explicit_set_$userId", false)
            if (explicitlySet) {
                !prefs.getBoolean("notify_orbit_started_enabled_$userId", true)
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun clear(context: Context, userId: String? = null) {
        runCatching {
            val editor = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            if (userId.isNullOrBlank()) {
                editor.clear()
            } else {
                editor.remove("settings_$userId")
                editor.remove("notify_orbit_started_explicit_set_$userId")
                editor.remove("notify_orbit_started_enabled_$userId")
            }
            editor.commit()
        }
    }
}

data class OrbitToastEvent(
    val id: Long,
    val message: String
)

fun parseOrbitIsoMs(iso: String?): Long {
    val clean = iso?.trim().orEmpty()
    if (clean.isBlank()) return 0L
    return runCatching { Instant.parse(clean).toEpochMilli() }
        .recoverCatching { OffsetDateTime.parse(clean).toInstant().toEpochMilli() }
        .getOrDefault(0L)
}

fun formatOrbitDuration(seconds: Long): String {
    val s = seconds.coerceAtLeast(0L)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
    else String.format(Locale.US, "%02d:%02d", m, sec)
}

fun friendlyOrbitError(code: String?): Pair<String, String> = when (code?.lowercase(Locale.US)) {
    "invite_expired" -> "Invite expired" to "This Orbit invite link has expired. Ask the host for a fresh invite link."
    "wrong_person", "orbit_private", "private_orbit", "forbidden" -> "This Orbit is private" to "Only the host or invited participants can join this Private Orbit."
    "orbit_ended" -> "Orbit ended" to "This Orbit session has already ended."
    "guests_disabled" -> "Sign in required" to "The host disabled guest access for this Orbit. Sign in to join."
    "invite_not_found" -> "Invite not found" to "We couldn't find an Orbit matching that code or link."
    "invite_revoked" -> "Invite revoked" to "This invite link was revoked by the host."
    "kicked" -> "Removed from Orbit" to "You were removed from this Orbit by the host."
    "declined" -> "Request declined" to "The host declined your request to join this Orbit."
    "network_error", "offline" -> "Offline" to "Check your internet connection and try again."
    else -> "Couldn't join Orbit" to "Please check the code and your connection, then try again."
}

/**
 * Canonical dedupe key / Android notification tag / collapse key for `orbit_live`:
 * `orbit_live:{orbit_id}:{recipient_user_id}`
 */
fun buildOrbitLiveDedupeKey(
    orbitId: String,
    recipientUserId: String,
    fallbackCode: String = ""
): String {
    val cleanOrbit = orbitId.trim().lowercase(Locale.US)
        .ifBlank { fallbackCode.trim().lowercase(Locale.US) }
        .ifBlank { "unknown" }
    val cleanRecipient = recipientUserId.trim().lowercase(Locale.US)
    return if (cleanRecipient.isNotBlank()) {
        "orbit_live:$cleanOrbit:$cleanRecipient"
    } else {
        "orbit_live:$cleanOrbit"
    }
}

/**
 * Enforces host self-suppression, account mismatch isolation, private push safety,
 * and user's Orbit notification setting.
 */
fun shouldSuppressOrbitLivePush(
    activeUserId: String,
    hostUserId: String,
    orbitType: String,
    invitedUserId: String = "",
    targetRecipientId: String = "",
    isToggleDisabled: Boolean = false
): Boolean {
    if (isToggleDisabled) return true
    val cleanActive = activeUserId.trim()
    val cleanHost = hostUserId.trim()
    val cleanTarget = targetRecipientId.trim()
    val cleanInvited = invitedUserId.trim()

    // Never notify the host about their own Orbit
    if (cleanActive.isNotBlank() && cleanHost.isNotBlank() && cleanActive.equals(cleanHost, ignoreCase = true)) {
        return true
    }
    // Never leak notifications intended for a different logged-in account on this device
    if (cleanActive.isNotBlank() && cleanTarget.isNotBlank() && !cleanActive.equals(cleanTarget, ignoreCase = true)) {
        return true
    }
    // Private Orbit notifications may ONLY go to the specifically invited participant
    if (orbitType.trim().equals("private", ignoreCase = true) &&
        cleanActive.isNotBlank() &&
        cleanInvited.isNotBlank() &&
        !cleanActive.equals(cleanInvited, ignoreCase = true)
    ) {
        return true
    }
    return false
}

fun cleanDirectMediaFilename(url: String): String {
    val path = runCatching { Uri.parse(url).lastPathSegment }.getOrNull().orEmpty()
    if (path.isBlank()) return "Media"
    return Uri.decode(path)
        .substringBefore("?")
        .substringBeforeLast(".")
        .replace('_', ' ')
        .replace('-', ' ')
        .trim()
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
        .ifBlank { "Media" }
}

fun orbitSourceDisplayLabel(source: String): String = when (source.lowercase(Locale.US)) {
    "megachat_post" -> "Post"
    "youtube" -> "YouTube"
    "dailymotion" -> "Dailymotion"
    "archive" -> "Archive"
    "peertube" -> "PeerTube"
    "uploaded_audio" -> "Audio"
    "audius" -> "Audius"
    "spotify" -> "Spotify"
    "soundcloud" -> "SoundCloud"
    "shazam" -> "Shazam"
    "apple_music" -> "Apple Music"
    "twitch" -> "Twitch"
    "direct_video" -> "Video"
    "direct_audio" -> "Audio"
    "image" -> "Image"
    "upload" -> "Upload"
    else -> "Web"
}

fun isOrbitPreviewOnlySource(source: String): Boolean =
    source.lowercase(Locale.US) in setOf("spotify", "shazam", "apple_music")

fun isOrbitMusicSource(source: String): Boolean =
    source.lowercase(Locale.US) in setOf("uploaded_audio", "soundcloud", "audius", "direct_audio", "spotify", "shazam", "apple_music")

fun orbitQueueSourceDisplay(source: String, url: String?): String {
    val cleanUrl = url.orEmpty().lowercase(Locale.US)
    val isUploaded = cleanUrl.contains("/storage/v1/object/public/")
    return when {
        source.equals("megachat_post", true) -> "MegaChat Post"
        source.equals("uploaded_audio", true) -> "Audio"
        isUploaded && (source.equals("direct_video", true) || source.equals("image", true)) -> "Upload"
        else -> orbitSourceDisplayLabel(source)
    }
}

/**
 * Display-side only cleaner for uploaded/direct media titles.
 * Never mutates orbit_queue rows. Preserves YouTube/Dailymotion/Archive/PeerTube/Audius/etc. titles untouched.
 */
fun formatOrbitMediaDisplayTitle(
    rawTitle: String?,
    source: String,
    url: String?
): String {
    val src = source.lowercase(Locale.US)
    val safeRaw = rawTitle.orEmpty().trim()
    val safeUrl = url.orEmpty()
    if (src == "megachat_post") {
        val uuidLike = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE)
            .matches(safeRaw)
        return when {
            safeRaw.isBlank() || uuidLike -> "MegaChat Post"
            safeRaw.equals("megachatgo 0", ignoreCase = true) -> "MegaChat Post"
            else -> safeRaw
        }
    }
    val lowerUrl = safeUrl.lowercase(Locale.US)
    val isUploadedOrDirect = lowerUrl.contains("/storage/v1/object/public/") ||
        src == "image" || src == "direct_video" || src == "direct_audio" || src == "uploaded_audio" || src == "upload"

    if (!isUploadedOrDirect) {
        return safeRaw.ifBlank { orbitSourceDisplayLabel(source) }
    }

    val fallback = when (src) {
        "image" -> "Uploaded image"
        "direct_video" -> "Uploaded video"
        "direct_audio", "uploaded_audio" -> "Uploaded audio"
        else -> "Uploaded media"
    }

    val candidate = safeRaw.ifBlank {
        runCatching { Uri.decode(Uri.parse(safeUrl).lastPathSegment.orEmpty()) }.getOrDefault("")
    }
    if (candidate.isBlank()) return fallback

    val cleaned = candidate
        .replace(Regex("…|\\.\\.\\."), " ")
        .replace(Regex("\\.(jpg|jpeg|png|webp|gif|heic|heif|bmp|mp4|mov|m4v|webm|mkv|avi|mp3|wav|m4a|aac|ogg)$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\b[0-9a-f]{8}[-_\\s][0-9a-f]{4}[-_\\s][0-9a-f]{4}[-_\\s][0-9a-f]{4}[-_\\s][0-9a-f]{6,12}\\b", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("\\b\\d{4}[-_]?\\d{2}[-_]?\\d{2}(?:[-_\\s]\\d{2}[-_:]?\\d{2}[-_:]?\\d{2})?\\b"), " ")
        .replace(Regex("[_\\-]+"), " ")
        .replace(Regex("^(?:img|vid|pxl|dsc|dji|mvimg|screenshot|screen|dcim|wa|snap|photo|video|image|aud)\\s+", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s+"), " ")
        .trim()

    val rawTokens = cleaned.split(' ').filter { it.isNotBlank() }
    val filteredTokens = rawTokens.filterIndexed { index, token ->
        val lower = token.lowercase(Locale.US)
        val isHexChars = lower.all { it in '0'..'9' || it in 'a'..'f' }
        val digitCount = lower.count { it.isDigit() }
        val isPureLongDigits = lower.all { it.isDigit() } && lower.length >= 4
        val isLongTimestampOrHash = isHexChars && lower.length >= 6 && digitCount >= 1
        val prevIsHexLike = index > 0 && rawTokens[index - 1].lowercase(Locale.US).let { p ->
            p.all { it in '0'..'9' || it in 'a'..'f' } && p.any { it.isDigit() } && p.length >= 4
        }
        val nextIsHexLike = index + 1 < rawTokens.size && rawTokens[index + 1].lowercase(Locale.US).let { n ->
            n.all { it in '0'..'9' || it in 'a'..'f' } && n.any { it.isDigit() } && n.length >= 4
        }
        val isUuidFragment = isHexChars && lower.length == 4 && digitCount >= 1 && (prevIsHexLike || nextIsHexLike)
        val isDeviceJunk = lower in setOf("thumb", "scaled", "copy", "resized", "compressed", "exported", "final") && rawTokens.size > 1
        val isPrefixToken = lower in setOf("img", "vid", "pxl", "dsc", "wa") && rawTokens.size > 1

        !(isPureLongDigits || isLongTimestampOrHash || isUuidFragment || isDeviceJunk || isPrefixToken)
    }

    val meaningful = filteredTokens.joinToString(" ") { token ->
        if (token.any { it.isUpperCase() }) {
            token
        } else {
            token.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
        }
    }.trim()

    val lowerMeaningful = meaningful.lowercase(Locale.US)
    return if (meaningful.isBlank() || lowerMeaningful in setOf("image", "photo", "video", "audio", "media", "file", "upload")) {
        fallback
    } else {
        meaningful
    }
}

fun formatOrbitSyncActionLabel(source: String, isPlaying: Boolean, canControl: Boolean = false): String = when (source.lowercase(Locale.US)) {
    "image" -> "Showing"
    "spotify", "shazam", "apple_music" -> "Preview only"
    "uploaded_audio", "soundcloud", "audius", "direct_audio" -> when {
        !isPlaying -> "Paused"
        canControl -> "Listening"
        else -> "Listening live"
    }
    "youtube", "dailymotion", "archive", "peertube", "direct_video" -> when {
        !isPlaying -> "Paused"
        canControl -> "Watching"
        else -> "Watching live"
    }
    else -> if (isPlaying) "Playing" else "Paused"
}

fun formatOrbitSyncRowText(source: String, isPlaying: Boolean, canControl: Boolean): String {
    if (isOrbitPreviewOnlySource(source)) return "Preview only • Open in ${orbitSourceDisplayLabel(source)}"
    val action = formatOrbitSyncActionLabel(source, isPlaying, canControl)
    val prefix = if (canControl) "Sync controller" else "Synced with host"
    return "$prefix • $action"
}

fun buildOrbitCommentPayload(text: String, name: String, avatarUrl: String): JsonObject = buildJsonObject {
    put("text", text)
    put("name", name)
    if (avatarUrl.isNotBlank()) put("avatar_url", avatarUrl)
}

fun formatOrbitCompactCount(count: Int): String {
    val safe = count.coerceAtLeast(0)
    return when {
        safe < 1000 -> safe.toString()
        safe < 1_000_000 -> {
            val tenths = (safe / 100)
            val whole = tenths / 10
            val frac = tenths % 10
            if (frac == 0) "${whole}k" else "${whole}.${frac}k"
        }
        else -> {
            val tenths = (safe / 100_000)
            val whole = tenths / 10
            val frac = tenths % 10
            if (frac == 0) "${whole}M" else "${whole}.${frac}M"
        }
    }
}

/**
 * Normalizes a duration value into a non-negative integer number of seconds for Postgres integer columns.
 * Returns null if missing, blank, NaN, infinite, out of Int range, or negative.
 * Examples: 125.0 -> 125, 125.4 -> 125, 125.6 -> 126, null -> null, -1 -> null.
 */
fun normalizeIntSeconds(value: Number?): Int? {
    if (value == null) return null
    val d = value.toDouble()
    if (!d.isFinite() || d < 0.0 || d > Int.MAX_VALUE.toDouble()) return null
    return d.roundToInt()
}

/**
 * Parses a numeric or float string duration into a non-negative integer number of seconds.
 * Examples: "125.0" -> 125, "125" -> 125, " 124.6 " -> 125, "abc" -> null, null -> null, "-2" -> null.
 */
fun normalizeIntSeconds(value: String?): Int? {
    val clean = value?.trim().orEmpty()
    if (clean.isEmpty()) return null
    val d = clean.toDoubleOrNull() ?: return null
    if (!d.isFinite() || d < 0.0 || d > Int.MAX_VALUE.toDouble()) return null
    return d.roundToInt()
}

/**
 * Converts a duration given in milliseconds to a rounded non-negative integer number of seconds.
 */
fun normalizeIntSecondsFromMs(milliseconds: Number?): Int? {
    if (milliseconds == null) return null
    val ms = milliseconds.toDouble()
    if (!ms.isFinite() || ms < 0.0) return null
    val sec = ms / 1000.0
    if (!sec.isFinite() || sec > Int.MAX_VALUE.toDouble()) return null
    return sec.roundToInt()
}

fun formatOrbitCommaCount(count: Int): String =
    java.text.NumberFormat.getIntegerInstance(Locale.US).format(count.coerceAtLeast(0))

fun buildOrbitReactionTotals(rows: List<OrbitReactionRow>): Map<String, Int> {
    val map = linkedMapOf<String, Int>()
    OrbitReactionType.ALL.forEach { map[it.key] = 0 }
    rows.forEach { row ->
        val spec = OrbitReactionType.fromKey(row.reaction) ?: return@forEach
        map[spec.key] = (map[spec.key] ?: 0) + row.tapCount.coerceAtLeast(0)
    }
    return map
}

fun buildOrbitTopReactors(
    rows: List<OrbitReactionRow>,
    profiles: Map<String, OrbitParticipantProfileLite>
): List<OrbitReactorSummary> {
    val grouped = linkedMapOf<String, MutableList<OrbitReactionRow>>()
    rows.forEach { row ->
        val count = row.tapCount.coerceAtLeast(0)
        if (count <= 0) return@forEach
        if (OrbitReactionType.fromKey(row.reaction) == null) return@forEach
        val key = when {
            !row.userId.isNullOrBlank() -> "u:${row.userId}"
            !row.guestId.isNullOrBlank() -> "g:${row.guestId}"
            !row.guestName.isNullOrBlank() -> "gn:${row.guestName.trim().lowercase(Locale.US)}"
            else -> "row:${row.id}"
        }
        grouped.getOrPut(key) { mutableListOf() }.add(row)
    }
    return grouped.entries.mapNotNull { (actorKey, actorRows) ->
        val first = actorRows.firstOrNull() ?: return@mapNotNull null
        val uid = first.userId?.takeIf { it.isNotBlank() }
        val gid = first.guestId?.takeIf { it.isNotBlank() }
        val prof = uid?.let { profiles[it] }
        val guestDisplay = actorRows.firstNotNullOfOrNull { it.guestName?.trim()?.takeIf { n -> n.isNotBlank() } }
        val displayName = prof?.displayName?.takeIf { it.isNotBlank() }
            ?: guestDisplay
            ?: if (uid != null) "Member" else "Guest"
        val avatarUrl = prof?.avatarUrl.orEmpty()
        val byReaction = linkedMapOf<String, Int>()
        actorRows.forEach { r ->
            val spec = OrbitReactionType.fromKey(r.reaction) ?: return@forEach
            byReaction[spec.key] = (byReaction[spec.key] ?: 0) + r.tapCount.coerceAtLeast(0)
        }
        val total = byReaction.values.sum()
        if (total <= 0) return@mapNotNull null
        val topKey = OrbitReactionType.ALL.maxByOrNull { byReaction[it.key] ?: 0 } ?: OrbitReactionType.LOVE
        OrbitReactorSummary(
            actorKey = actorKey,
            userId = uid,
            guestId = gid,
            displayName = displayName,
            avatarUrl = avatarUrl,
            totalCount = total,
            topReaction = topKey,
            countsByReaction = byReaction
        )
    }.sortedByDescending { it.totalCount }
}

data class OrbitPlaybackSyncState(
    val roomId: String = "",
    val positionSeconds: Double = 0.0,
    val isPlaying: Boolean = false,
    val updatedAtMs: Long = 0L,
    val updatedBy: String = "",
    val seq: Long = 0L,
    val isHostSeek: Boolean = false
)

data class OrbitLivePrivateEntry(
    val room: OrbitRoom,
    val inviteCode: String = "",
    val peerUserId: String = "",
    val peerName: String = "",
    val peerHandle: String = "",
    val peerAvatarUrl: String = "",
    val participantCount: Int = 1,
    val startedAtMs: Long = 0L,
    val isUserHost: Boolean = false,
    val selfStatus: String = "invited"
)

fun normalizeOrbitPeerId(raw: String?): String =
    raw?.trim()?.removePrefix("peep_")?.lowercase(Locale.US).orEmpty()

fun extractOrbitChatPeerId(chatId: String?, myUserId: String?): String {
    val cleanChat = chatId?.trim().orEmpty()
    if (cleanChat.isBlank()) return ""
    val myNorm = normalizeOrbitPeerId(myUserId)
    val uuidRegex = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}", RegexOption.IGNORE_CASE)
    val matches = uuidRegex.findAll(cleanChat).map { it.value.lowercase(Locale.US) }.toList()
    if (matches.isNotEmpty()) {
        val other = matches.firstOrNull { it != myNorm }
        if (!other.isNullOrBlank()) return other
        if (matches.size == 1 && matches[0] == myNorm) return myNorm
    }
    return cleanChat.removePrefix("chat_").removePrefix("peep_").lowercase(Locale.US)
}

fun groupOngoingPrivateOrbitsByPeer(
    entries: List<OrbitLivePrivateEntry>
): Map<String, List<OrbitLivePrivateEntry>> {
    if (entries.isEmpty()) return emptyMap()
    return entries
        .filter { it.room.isPrivate && it.room.isLive && it.peerUserId.isNotBlank() }
        .groupBy { normalizeOrbitPeerId(it.peerUserId) }
        .mapValues { (_, list) ->
            list.sortedByDescending { it.startedAtMs }
        }
}

fun filterVisibleOngoingPrivateOrbitsForUser(
    myUserId: String,
    rooms: List<OrbitRoom>,
    invitesByRoom: Map<String, List<OrbitInvite>>,
    participantsByRoom: Map<String, List<OrbitParticipant>>,
    profilesById: Map<String, OrbitParticipantProfileLite> = emptyMap(),
    nowMs: Long = System.currentTimeMillis()
): List<OrbitLivePrivateEntry> {
    val myNorm = normalizeOrbitPeerId(myUserId)
    if (myNorm.isBlank()) return emptyList()
    return rooms.mapNotNull { room ->
        if (!room.isPrivate || !room.isLive) return@mapNotNull null
        val roomExpMs = parseOrbitIsoMs(room.inviteExpiresAt)
        if (roomExpMs > 0L && nowMs > roomExpMs) return@mapNotNull null

        val parts = participantsByRoom[room.id].orEmpty()
        val selfPart = parts.firstOrNull { normalizeOrbitPeerId(it.userId) == myNorm }
        val selfStatusLower = selfPart?.status?.lowercase(Locale.US).orEmpty()
        if (selfStatusLower == "kicked" || selfStatusLower == "declined") return@mapNotNull null

        val validInvites = invitesByRoom[room.id].orEmpty().filter { inv ->
            if (inv.isRevoked) return@filter false
            val expMs = parseOrbitIsoMs(inv.expiresAt)
            expMs <= 0L || nowMs <= expMs
        }
        val bestInvite = validInvites.firstOrNull() ?: return@mapNotNull null

        val isHost = normalizeOrbitPeerId(room.hostId) == myNorm
        val isInvited = validInvites.any { normalizeOrbitPeerId(it.invitedUserId) == myNorm }
        val isActiveOrLeftParticipant = selfPart != null && selfStatusLower in setOf("joined", "waiting", "left")
        if (!isHost && !isInvited && !isActiveOrLeftParticipant) return@mapNotNull null

        val resolvedPeerId = if (isHost) {
            val otherParts = parts.filter { p ->
                val uid = normalizeOrbitPeerId(p.userId)
                uid.isNotBlank() && uid != myNorm
            }
            val kickedOtherIds = otherParts
                .filter { it.status.equals("kicked", true) || it.status.equals("declined", true) }
                .map { normalizeOrbitPeerId(it.userId) }
                .toSet()
            val candidateFromJoined = otherParts.firstOrNull {
                it.status.equals("joined", true) || it.status.equals("waiting", true)
            }?.userId?.let(::normalizeOrbitPeerId)
            val candidateFromInvite = validInvites.firstNotNullOfOrNull { inv ->
                normalizeOrbitPeerId(inv.invitedUserId).takeIf { it.isNotBlank() && it != myNorm }
            }
            val candidateFromLeft = otherParts.firstOrNull {
                it.status.equals("left", true)
            }?.userId?.let(::normalizeOrbitPeerId)
            val chosen = candidateFromJoined ?: candidateFromInvite ?: candidateFromLeft.orEmpty()
            if (chosen.isBlank() || (candidateFromJoined == null && chosen in kickedOtherIds)) {
                return@mapNotNull null
            }
            chosen
        } else {
            normalizeOrbitPeerId(room.hostId)
        }

        if (resolvedPeerId.isBlank() || resolvedPeerId == myNorm) return@mapNotNull null
        val peerProf = profilesById[resolvedPeerId]
            ?: profilesById.entries.firstOrNull { normalizeOrbitPeerId(it.key) == resolvedPeerId }?.value
        val activeJoinedCount = parts.count { it.status.equals("joined", true) }.coerceAtLeast(1)
        val startedMs = parseOrbitIsoMs(room.startedAt ?: room.createdAt)
        OrbitLivePrivateEntry(
            room = room,
            inviteCode = bestInvite.code,
            peerUserId = resolvedPeerId,
            peerName = peerProf?.displayName.orEmpty(),
            peerHandle = peerProf?.handle.orEmpty(),
            peerAvatarUrl = peerProf?.avatarUrl.orEmpty(),
            participantCount = activeJoinedCount,
            startedAtMs = startedMs,
            isUserHost = isHost,
            selfStatus = selfStatusLower.ifBlank { if (isHost) "host" else "invited" }
        )
    }.sortedByDescending { it.startedAtMs }
}

fun formatOrbitElapsedDuration(startedAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (startedAtMs <= 0L) return "Live now"
    val diffSec = ((nowMs - startedAtMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just started"
        diffSec < 3600L -> "${diffSec / 60L}m live"
        else -> {
            val h = diffSec / 3600L
            val m = (diffSec % 3600L) / 60L
            if (m == 0L) "${h}h live" else "${h}h ${m}m live"
        }
    }
}

object OrbitPrivateRingPrefs {
    private const val PREF_NAME = "megachat_orbit_private_ring_prefs"

    fun hasSeenLearningBubble(context: Context, userId: String): Boolean {
        val clean = normalizeOrbitPeerId(userId)
        if (clean.isBlank()) return true
        return runCatching {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getBoolean("seen_orbit_ring_bubble_$clean", false)
        }.getOrDefault(false)
    }

    fun markLearningBubbleSeen(context: Context, userId: String) {
        val clean = normalizeOrbitPeerId(userId)
        if (clean.isBlank()) return
        runCatching {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean("seen_orbit_ring_bubble_$clean", true)
                .apply()
        }
    }

    @androidx.annotation.VisibleForTesting
    internal fun resetForTest(context: Context, userId: String) {
        val clean = normalizeOrbitPeerId(userId)
        if (clean.isBlank()) return
        runCatching {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove("seen_orbit_ring_bubble_$clean")
                .commit()
        }
    }
}


