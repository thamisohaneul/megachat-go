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
    val url: String = "",
    val source: String = "web", // youtube | spotify | soundcloud | twitch | direct_video | direct_audio | image | web
    val title: String = "",
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerialName("duration_seconds") val durationSeconds: Double? = null,
    val note: String? = null,
    @SerialName("added_by") val addedBy: String? = null,
    @SerialName("added_by_guest_id") val addedByGuestId: String? = null,
    val position: Int = 0,
    val status: String = "queued", // "suggested" | "queued" | "playing" | "played" | "removed"
    @SerialName("created_at") val createdAt: String? = null
)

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
    val url: String,
    val source: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val durationSeconds: Double? = null
)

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
    val lastSummaryInviteCode: String = ""
)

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

    fun extractCode(rawInput: String?): String {
        val trimmed = rawInput?.trim().orEmpty()
        if (trimmed.isBlank()) return ""
        if (trimmed.startsWith("orb_p_") || trimmed.startsWith("orb_o_")) {
            return trimmed.substringBefore("&").substringBefore("#").substringBefore("?").substringBefore("/").trim()
        }
        return runCatching {
            val uri = Uri.parse(trimmed)
            val fromQuery = uri.getQueryParameter("code")?.takeIf { it.isNotBlank() }
            if (!fromQuery.isNullOrBlank()) return@runCatching fromQuery.trim()
            val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            val path = uri.path.orEmpty()
            when {
                (scheme == "megachat-go" || scheme == "megachat" || scheme == "megachatgo") && host == "orbit" -> {
                    path.trimStart('/').substringBefore("/").substringBefore("?").trim()
                }
                path.contains("/orbit/") -> {
                    path.substringAfter("/orbit/").substringBefore("/").substringBefore("?").trim()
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
        return path.startsWith("/orbit/")
    }

    fun isOrbitLinkString(raw: String?): Boolean {
        val s = raw?.trim().orEmpty()
        if (s.isBlank()) return false
        if (s.startsWith("orb_p_") || s.startsWith("orb_o_")) return true
        if (s.startsWith("/orbit/", ignoreCase = true) || s.startsWith("orbit/", ignoreCase = true)) return true
        return runCatching { isOrbitUri(Uri.parse(s)) }.getOrDefault(false)
    }

    fun detectSource(rawUrl: String): String {
        val u = rawUrl.trim().lowercase(Locale.US)
        return when {
            u.contains("youtube.com") || u.contains("youtu.be") -> "youtube"
            u.contains("spotify.com") -> "spotify"
            u.contains("soundcloud.com") -> "soundcloud"
            u.contains("twitch.tv") -> "twitch"
            u.endsWith(".mp4") || u.endsWith(".mov") || u.endsWith(".webm") || u.endsWith(".m3u8") -> "direct_video"
            u.endsWith(".mp3") || u.endsWith(".wav") || u.endsWith(".m4a") || u.endsWith(".aac") || u.endsWith(".ogg") -> "direct_audio"
            u.endsWith(".jpg") || u.endsWith(".jpeg") || u.endsWith(".png") || u.endsWith(".webp") || u.endsWith(".gif") -> "image"
            else -> "web"
        }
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

    fun clear(context: Context, userId: String? = null) {
        runCatching {
            val editor = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            if (userId.isNullOrBlank()) {
                editor.clear()
            } else {
                editor.remove("settings_$userId")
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
    "wrong_person" -> "Private Orbit" to "This Private Orbit is locked to another person."
    "orbit_ended" -> "Orbit ended" to "This Orbit session has already ended."
    "guests_disabled" -> "Sign in required" to "The host disabled guest access for this Orbit. Sign in to join."
    "invite_not_found" -> "Invite not found" to "We couldn't find an Orbit matching that code or link."
    "invite_revoked" -> "Invite revoked" to "This invite link was revoked by the host."
    "kicked" -> "Removed from Orbit" to "You were removed from this Orbit by the host."
    "declined" -> "Request declined" to "The host declined your request to join this Orbit."
    else -> "Couldn't join Orbit" to "Please check the code and your connection, then try again."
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
    "youtube" -> "YouTube"
    "spotify" -> "Spotify"
    "soundcloud" -> "SoundCloud"
    "twitch" -> "Twitch"
    "direct_video" -> "Video"
    "direct_audio" -> "Audio"
    "image" -> "Image"
    "upload" -> "Upload"
    else -> "Web"
}

fun orbitQueueSourceDisplay(source: String, url: String): String {
    val cleanUrl = url.lowercase(Locale.US)
    val isUploaded = cleanUrl.contains("/storage/v1/object/public/")
    return if (isUploaded && (source.equals("direct_video", true) || source.equals("image", true))) {
        "Upload"
    } else {
        orbitSourceDisplayLabel(source)
    }
}

/**
 * Display-side only cleaner for uploaded/direct media titles.
 * Never mutates orbit_queue rows. Preserves YouTube/Spotify/etc. titles untouched.
 */
fun formatOrbitMediaDisplayTitle(
    rawTitle: String,
    source: String,
    url: String
): String {
    val src = source.lowercase(Locale.US)
    val lowerUrl = url.lowercase(Locale.US)
    val isUploadedOrDirect = lowerUrl.contains("/storage/v1/object/public/") ||
        src == "image" || src == "direct_video" || src == "direct_audio" || src == "upload"

    if (!isUploadedOrDirect) {
        return rawTitle.trim().ifBlank { orbitSourceDisplayLabel(source) }
    }

    val fallback = when (src) {
        "image" -> "Uploaded image"
        "direct_video" -> "Uploaded video"
        "direct_audio" -> "Uploaded audio"
        else -> "Uploaded media"
    }

    val candidate = rawTitle.trim().ifBlank {
        runCatching { Uri.decode(Uri.parse(url).lastPathSegment.orEmpty()) }.getOrDefault("")
    }
    if (candidate.isBlank()) return fallback

    var cleaned = candidate
        .replace(Regex("…|\\.\\.\\."), " ")
        // Strip file extensions
        .replace(Regex("\\.(jpg|jpeg|png|webp|gif|heic|heif|bmp|mp4|mov|m4v|webm|mkv|avi|mp3|wav|m4a|aac|ogg)$", RegexOption.IGNORE_CASE), "")
        // Strip full UUIDs (dashed, underscored, or space-separated)
        .replace(Regex("\\b[0-9a-f]{8}[-_\\s][0-9a-f]{4}[-_\\s][0-9a-f]{4}[-_\\s][0-9a-f]{4}[-_\\s][0-9a-f]{6,12}\\b", RegexOption.IGNORE_CASE), " ")
        // Strip ISO/date/time patterns
        .replace(Regex("\\b\\d{4}[-_]?\\d{2}[-_]?\\d{2}(?:[-_\\s]\\d{2}[-_:]?\\d{2}[-_:]?\\d{2})?\\b"), " ")
        // Convert separators to spaces
        .replace(Regex("[_\\-]+"), " ")
        // Strip common camera/device prefixes at start
        .replace(Regex("^(?:img|vid|pxl|dsc|dji|mvimg|screenshot|screen|dcim|wa|snap|photo|video|image)\\s+", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s+"), " ")
        .trim()

    val rawTokens = cleaned.split(' ').filter { it.isNotBlank() }
    val filteredTokens = rawTokens.filterIndexed { index, token ->
        val lower = token.lowercase(Locale.US)
        val isHexChars = lower.all { it in '0'..'9' || it in 'a'..'f' }
        val digitCount = lower.count { it.isDigit() }
        val isPureLongDigits = lower.all { it.isDigit() } && lower.length >= 4
        val isLongTimestampOrHash = isHexChars && lower.length >= 6 && digitCount >= 1
        // Drop 4-char UUID hex chunks like 178b, 4be5, 8a0c when another hex chunk/digit token is nearby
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
        // Preserve brand/camelCase casing like MegaChatGo; title-case plain lowercase words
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

fun formatOrbitSyncActionLabel(source: String, isPlaying: Boolean): String = when (source.lowercase(Locale.US)) {
    "image" -> "Showing"
    "spotify", "soundcloud", "direct_audio" -> if (isPlaying) "Listening" else "Paused"
    else -> if (isPlaying) "Playing" else "Paused"
}

fun formatOrbitSyncRowText(source: String, isPlaying: Boolean, canControl: Boolean): String {
    val action = formatOrbitSyncActionLabel(source, isPlaying)
    val prefix = if (canControl) "Sync controller" else "Synced with host"
    return "$prefix • $action"
}

fun buildOrbitCommentPayload(text: String, name: String, avatarUrl: String): JsonObject = buildJsonObject {
    put("text", text)
    put("name", name)
    if (avatarUrl.isNotBlank()) put("avatar_url", avatarUrl)
}
