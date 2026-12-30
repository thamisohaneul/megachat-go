package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class PreviewType {
    TEXT,
    VOICE_NOTE,
    VIDEO_NOTE,
    IMAGE,
    MISSED_VIDEO_CALL,
    MISSED_VOICE_CALL,
    CALL_VOICE,
    CALL_VIDEO,
    FILE_PDF,
    FILE_FIG
}

enum class MessageStatus {
    QUEUED,
    SENT,
    DELIVERED,
    READ
}

enum class MessageMediaType {
    NONE,
    VOICE_NOTE,
    VIDEO_NOTE,
    IMAGE,
    VIDEO,
    CAROUSEL,
    MIXED,
    FILE_PDF,
    FILE_FIG,
    MISSED_VIDEO_CALL,
    MISSED_VOICE_CALL,
    CALL_VOICE,
    CALL_VIDEO
}

enum class CallDirectionKind {
    OUTGOING,
    INCOMING,
    MISSED,
    ACTIVE
}

@Serializable
data class CallHistoryItemUi(
    val id: String,
    val peerId: String,
    val peerName: String,
    val peerHandle: String = "",
    val peerAvatarUrl: String = "",
    val chatId: String = "",
    val isVideo: Boolean = false,
    val isOutgoing: Boolean = true,
    val isMissed: Boolean = false,
    val status: String = "ended",
    val durationSeconds: Int = 0,
    val timestampText: String = "",
    val sortOrder: Long = 0L
)

@Serializable
@Entity(tableName = "chat_threads")
data class ChatThreadEntity(
    @PrimaryKey val id: String,
    val name: String,
    val handle: String,
    @SerialName("avatar_res_name") val avatarResName: String,
    @SerialName("is_group") val isGroup: Boolean = false,
    @SerialName("group_member_initials") val groupMemberInitials: String = "",
    @SerialName("is_ai_bot") val isAiBot: Boolean = false,
    @SerialName("is_online") val isOnline: Boolean = false,
    @SerialName("has_story") val hasStory: Boolean = false,
    @SerialName("last_seen_text") val lastSeenText: String = "",
    @SerialName("last_message_preview") val lastMessagePreview: String,
    @SerialName("preview_type") val previewType: String = PreviewType.TEXT.name,
    @SerialName("preview_meta") val previewMeta: String = "",
    @SerialName("timestamp_text") val timestampText: String,
    @SerialName("sort_order") val sortOrder: Long = 0L,
    @SerialName("unread_count") val unreadCount: Int = 0,
    @SerialName("is_last_from_me") val isLastFromMe: Boolean = false,
    @SerialName("last_message_status") val lastMessageStatus: String = MessageStatus.SENT.name,
    @SerialName("is_pinned") val isPinned: Boolean = false,
    @SerialName("pinned_at") val pinnedAt: Long = 0L,
    @SerialName("is_muted") val isMuted: Boolean = false,
    @SerialName("is_blocked") val isBlocked: Boolean = false,
    @SerialName("is_request") val isRequest: Boolean = false,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("group_about") val groupAbout: String = "",
    val draft: String = "",
    @SerialName("current_key_id") val currentKeyId: String = "k1",
    val hasKeysChanged: Boolean = false,
    val ownerUserId: String = ""
) {
    @androidx.room.Ignore
    @kotlinx.serialization.Transient
    var lastMessage: Message? = null
        get() = field ?: if (lastMessagePreview.isNotBlank()) {
            Message(
                id = id,
                content = lastMessagePreview,
                media_type = when (previewType) {
                    PreviewType.VIDEO_NOTE.name -> "video_note"
                    PreviewType.VOICE_NOTE.name -> "voice_note"
                    PreviewType.IMAGE.name -> if (lastMessagePreview.contains("video", true)) "video" else "photo"
                    else -> "text"
                },
                is_read = lastMessageStatus.equals(MessageStatus.READ.name, ignoreCase = true),
                status = lastMessageStatus,
                read_at = if (lastMessageStatus.equals(MessageStatus.READ.name, ignoreCase = true)) "read" else null
            )
        } else null
}

@Serializable
@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["chatId", "ownerUserId", "createdAt"])]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val senderName: String,
    val sender_id: String = "",
    val isFromMe: Boolean,
    val text: String,
    val mediaType: String = MessageMediaType.NONE.name,
    val mediaTitle: String = "", // e.g. "Botswana_Pitch_Deck.pdf" or "MegaChat_UI_Kit.fig"
    val mediaSubtitle: String = "", // e.g. "1.2 MB • PDF" or "0:12" or "Compressed 78% • 142 KB"
    val mediaDrawableName: String = "",
    val replyToId: String? = null,
    val replyToSender: String? = null,
    val replyToPreview: String? = null,
    val replyToType: String? = null, // "text", "photo", "video", "voice"
    val reactionEmoji: String = "",
    val timestampText: String,
    val createdAt: Long,
    val status: String = MessageStatus.READ.name,
    val aiModelBadge: String = "", // e.g. "gemini-3.1-pro-preview • High Thinking"
    val isVerified: Boolean = false,
    val isOwner: Boolean = false,
    val isEncrypted: Boolean = false,
    val isEdited: Boolean = false,
    val isDeleted: Boolean = false,
    val isReplied: Boolean = false,
    val isDownloaded: Boolean = true,
    val isForwarded: Boolean = false,
    val forwardedFrom: String = "",
    val keyId: String = "k1",
    val deliveredAt: String? = null,
    val readAt: String? = null,
    val ownerUserId: String = "",
    val voiceWaveform: String = "",
    val messageType: String = "user",
    val replyToStoryId: String? = null,
    val storyMediaUrl: String? = null,
    val storyMediaType: String? = null,
    val replyText: String? = null,
    val forwardedWaveId: String? = null,
    val forwardedWaveName: String? = null,
    val forwardedWaveThumbnail: String? = null,
    val forwardedWaveText: String? = null,
    val forwardedWaveType: String? = null,
    val bubbleStyle: String = "",
    val isViewOnce: Boolean = false,
    val viewOnceOpenedAt: String? = null,
    val viewOnceOpenedBy: String? = null,
    val isScheduled: Boolean = false,
    val scheduledFor: String? = null,
    val scheduledSentAt: String? = null,
    val providerFileIdsCsv: String = "",
    val expiresAt: String? = null,
    val keptAt: String? = null,
    val keptBy: String? = null
) {
    val isViewOnceOpened: Boolean
        get() = isViewOnce && !viewOnceOpenedAt.isNullOrBlank()

    val isKept: Boolean
        get() = !keptAt.isNullOrBlank()

    val hasActiveTimer: Boolean
        get() = !isViewOnce && !expiresAt.isNullOrBlank()

    val expiresAtMillis: Long?
        get() = expiresAt?.trim()?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }?.let { iso ->
            runCatching { java.time.Instant.parse(iso).toEpochMilli() }
                .recoverCatching { java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli() }
                .getOrNull()
        }
}

@Serializable
data class MessageReactionDetail(
    val messageId: String,
    val userId: String,
    val userName: String,
    val avatarResName: String = "MC",
    val emoji: String,
    val isMine: Boolean = false
)

@Serializable
@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey val id: String,
    @SerialName("user_name") val userName: String,
    @SerialName("user_handle") val userHandle: String,
    @SerialName("avatar_res_name") val avatarResName: String = "",
    @SerialName("story_image_res_name") val storyImageResName: String = "",
    val caption: String = "",
    @SerialName("location_tag") val locationTag: String = "Gaborone, Botswana 🇧🇼",
    @SerialName("time_ago") val timeAgo: String = "2h ago",
    @SerialName("is_online") val isOnline: Boolean = false,
    @SerialName("is_viewed") val isViewed: Boolean = false,
    @SerialName("likes_count") val likesCount: Int = 0,
    @SerialName("is_liked") val isLiked: Boolean = false,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("filter_name") val filterName: String = "Normal",
    @SerialName("drawing_data") val drawingData: String = "",
    @SerialName("stickers_data") val stickersData: String = "",
    @SerialName("mentions_data") val mentionsData: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("media_type") val mediaType: String = "photo",
    @SerialName("media_urls") val mediaUrlsCsv: String = "",
    @SerialName("media_count") val mediaCount: Int = 1,
    @SerialName("is_collage") val isCollage: Boolean = false,
    val visibility: String = "Public",
    @SerialName("view_count") val viewCount: Int = 0,
    @SerialName("share_link_id") val shareLinkId: String = "",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("expires_at") val expiresAt: String = "",
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("wallpaper_color") val wallpaperColor: String = "",
    @SerialName("text_x") val textX: Float = 0.5f,
    @SerialName("text_y") val textY: Float = 0.5f,
    @SerialName("music_track_name") val musicTrackName: String = "",
    @SerialName("music_artist_name") val musicArtistName: String = "",
    @SerialName("music_artwork_url") val musicArtworkUrl: String = "",
    @SerialName("music_preview_url") val musicPreviewUrl: String = "",
    @SerialName("music_start_seconds") val musicStartSeconds: Int = 0,
    @SerialName("music_end_seconds") val musicEndSeconds: Int = 15,
    @SerialName("story_type") val storyType: String = "standard",
    @SerialName("shared_post_id") val sharedPostId: String = "",
    @SerialName("shared_post_image") val sharedPostImage: String = "",
    @SerialName("shared_post_username") val sharedPostUsername: String = ""
)

fun parseStoryTimestampMillis(raw: String): Long {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return 0L
    trimmed.toLongOrNull()?.takeIf { it > 0L }?.let { return it }
    return runCatching { java.time.Instant.parse(trimmed).toEpochMilli() }
        .getOrElse {
            val clean = trimmed.replace(" ", "T").let { s ->
                when {
                    s.endsWith("+00") -> "${s.removeSuffix("+00")}+00:00"
                    s.endsWith("-00") -> "${s.removeSuffix("-00")}+00:00"
                    else -> s
                }
            }
            runCatching { java.time.OffsetDateTime.parse(clean).toInstant().toEpochMilli() }
                .getOrElse {
                    runCatching {
                        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US).apply {
                            timeZone = java.util.TimeZone.getTimeZone("UTC")
                        }
                        val stripped = clean.substringBefore(".").substringBefore("+").substringBefore("Z")
                        sdf.parse(stripped)?.time ?: 0L
                    }.getOrDefault(0L)
                }
        }
}

fun isStoryExpired(expiresAt: String, nowMs: Long = System.currentTimeMillis()): Boolean {
    val expiresMs = parseStoryTimestampMillis(expiresAt)
    return expiresMs > 0L && expiresMs <= nowMs
}

fun isSelfStoryEntity(
    story: StoryEntity,
    myUserId: String,
    myHandle: String,
    myName: String = ""
): Boolean {
    val cleanUid = myUserId.removePrefix("peep_").trim()
    val storyUid = story.userId.removePrefix("peep_").trim()
    if (cleanUid.isNotBlank() && cleanUid != "self_user" && storyUid.isNotBlank() && storyUid != "self_user") {
        return storyUid.equals(cleanUid, ignoreCase = true)
    }
    val handleNorm = myHandle.removePrefix("@").trim().lowercase()
    val storyHandleNorm = story.userHandle.removePrefix("@").trim().lowercase()
    if (handleNorm.isNotBlank() && storyHandleNorm.isNotBlank()) {
        return storyHandleNorm == handleNorm
    }
    val cleanStoryName = story.userName.trim()
    return story.id.startsWith("self_") ||
        storyUid.equals("self_user", ignoreCase = true) ||
        cleanStoryName.equals("You", ignoreCase = true) ||
        cleanStoryName.startsWith("You (", ignoreCase = true) ||
        cleanStoryName.equals("Your Story", ignoreCase = true) ||
        (myName.isNotBlank() && cleanStoryName.equals(myName.trim(), ignoreCase = true))
}

fun storyAuthorKey(story: StoryEntity): String {
    return story.userId.trim().takeIf { it.isNotBlank() }
        ?: story.userHandle.removePrefix("@").trim().lowercase().takeIf { it.isNotBlank() }
        ?: story.userName.trim().lowercase().ifBlank { story.id }
}

fun sortStoriesAscending(stories: List<StoryEntity>): List<StoryEntity> {
    return stories.sortedWith(
        compareBy<StoryEntity>(
            { parseStoryTimestampMillis(it.createdAt).let { ms -> if (ms > 0L) ms else Long.MAX_VALUE } },
            { it.createdAt },
            { it.id }
        )
    )
}

fun groupAndOrderPeepStories(
    stories: List<StoryEntity>,
    myUserId: String,
    myHandle: String,
    myName: String = "",
    nowMs: Long = System.currentTimeMillis()
): List<List<StoryEntity>> {
    val nonSelfActive = stories.filter {
        it.isActive &&
            !isStoryExpired(it.expiresAt, nowMs) &&
            !isSelfStoryEntity(it, myUserId, myHandle, myName)
    }
    return nonSelfActive
        .groupBy { storyAuthorKey(it) }
        .values
        .map { sortStoriesAscending(it) }
        .sortedWith(
            compareByDescending<List<StoryEntity>> { group -> group.any { !it.isViewed } }
                .thenBy { group ->
                    val oldestUnseen = group.firstOrNull { !it.isViewed }
                    if (oldestUnseen != null) {
                        parseStoryTimestampMillis(oldestUnseen.createdAt).let { if (it > 0L) it else Long.MAX_VALUE }
                    } else {
                        Long.MAX_VALUE
                    }
                }
                .thenBy { group ->
                    val oldest = group.firstOrNull()
                    if (oldest != null) {
                        parseStoryTimestampMillis(oldest.createdAt).let { if (it > 0L) it else Long.MAX_VALUE }
                    } else {
                        Long.MAX_VALUE
                    }
                }
                .thenBy { group -> group.firstOrNull()?.userName?.lowercase().orEmpty() }
        )
}

@Serializable
data class StoryViewer(
    val id: String,
    val name: String,
    val username: String,
    val profile_pic_url: String,
    val is_verified: Boolean,
    val viewed_at: String,
    val hasLiked: Boolean = false
)

@Serializable
@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val id: String, // Maps to wave_id
    val name: String, // Maps to wave_name
    val category: String, // Maps to wave_category
    val description: String, // Maps to wave_info
    val longDescription: String = "", // Maps to wave_description
    val subscribersCount: Int = 0,
    val isVerified: Boolean = false,
    val isSubscribed: Boolean = false,
    val latestPostText: String = "", // Maps to last_post_content
    val latestPostTime: String = "", // Maps to last_post_at
    val badgeEmoji: String = "🌊",
    val imageResName: String = "", // Maps to wave_url
    val adminId: String = "",
    val adminFullName: String = "",
    val adminUsername: String = "",
    val adminDisplayName: String = "",
    val adminAvatarUrl: String = "",
    val adminIsVerified: Boolean = false,
    val isPublic: Boolean = true,
    val shareLinkId: String = "",
    val shareLink: String = "",
    val originalWaveId: String = "",
    val lastPostById: String = "",
    val postsCount: Int = 0,
    val createdAt: String = "",
    val updatedAt: String = "",
    val isDeleted: Boolean = false,
    val suspendedUntil: String? = null,
    val suspensionMessage: String? = null,
    val suspendedAt: String? = null,
    val suspendedBy: String? = null,
    val appealMessage: String? = null,
    val appealAt: String? = null,
    val appealStatus: String? = null,
    val appealReply: String? = null
) {
    fun isPermanentlySuspended(): Boolean {
        val raw = suspendedUntil?.trim().orEmpty()
        if (raw.isBlank() || raw.equals("null", true)) return false
        if (raw.equals("forever", true) || raw.equals("permanent", true)) return true
        val ms = com.example.security.ModerationConstants.parseIsoEpochMs(raw) ?: return false
        return ms >= 4_000_000_000_000L
    }

    fun isEffectivelySuspended(nowMs: Long = System.currentTimeMillis()): Boolean {
        val raw = suspendedUntil?.trim().orEmpty()
        if (raw.isBlank() || raw.equals("null", true)) return false
        if (raw.equals("forever", true) || raw.equals("permanent", true)) return true
        val untilMs = com.example.security.ModerationConstants.parseIsoEpochMs(raw) ?: return false
        return untilMs > nowMs
    }

    fun formatSuspendedUntil(): String {
        val raw = suspendedUntil?.trim().orEmpty()
        if (raw.isBlank() || raw.equals("null", true)) return ""
        if (isPermanentlySuspended()) return "Forever (Permanent)"
        return DobAgeHelper.formatTimestamp(raw)
    }
}

@Serializable
@Entity(tableName = "peeps")
data class PeepEntity(
    @PrimaryKey val id: String,
    val name: String,
    val handle: String,
    val city: String,
    @SerialName("role_bio") val roleBio: String = "",
    @SerialName("avatar_res_name") val avatarResName: String = "",
    @SerialName("is_online") val isOnline: Boolean = false,
    @SerialName("has_story") val hasStory: Boolean = false,
    @SerialName("mutual_count") val mutualCount: Int = 0,
    val isAdded: Boolean = false,
    @SerialName("linked_chat_id") val linkedChatId: String = "",
    val isVerified: Boolean = false,
    @SerialName("is_owner") val isOwner: Boolean = false,
    val isRequested: Boolean = false,
    val public_key: String = "",
    @SerialName("last_seen_text") val lastSeenText: String = "",
    @SerialName("last_message_preview") val lastMessagePreview: String = "",
    @SerialName("preview_type") val previewType: String = "TEXT",
    @SerialName("timestamp_text") val timestampText: String = "",
    @SerialName("sort_order") val sortOrder: Long = 0L,
    @SerialName("unread_count") val unreadCount: Int = 0,
    @SerialName("cover_url") val coverUrl: String = "",
    @SerialName("verified_until") val verifiedUntil: String = ""
)

@Serializable
@Entity(
    tableName = "reposts",
    primaryKeys = ["userId", "postId"]
)
data class RepostEntity(
    val userId: String,
    val postId: String,
    val reposterName: String = "",
    val reposterAvatar: String = "",
    val createdAt: String = ""
)

@Serializable
@Entity(tableName = "update_posts")
data class UpdatePostEntity(
    @PrimaryKey val id: String,
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarResName: String = "",
    val location: String = "",
    val timeAgo: String = "",
    val contentText: String = "",
    val imageResName: String = "",
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val isLiked: Boolean = false,
    val isCommented: Boolean = false,
    val aiSummaryOrTranslation: String = "",
    val isVerified: Boolean = false,
    val channelId: String = "", // Maps to wave_id
    val adminId: String = "",
    val createdAt: String = "",
    val deliveredAt: String? = null,
    val updatedAt: String? = null,
    val shareLinkId: String? = null,
    val mediaUrl: String? = null,
    val mediaType: String? = "NONE",
    val mediaTitle: String? = "",
    val mediaSubtitle: String? = "",
    val duration: Int = 0,
    val isDeleted: Boolean = false,
    val thumbnailUrl: String? = null,
    val repostCount: Int = 0,
    val isRepostedByMe: Boolean = false,
    val originalPostId: String? = null,
    val repostedByUserId: String = "",
    val repostedByName: String = "",
    val repostedByAvatar: String = "",
    val repostedAt: String = "",
    val photoUrl: String? = null,
    val videoUrl: String? = null,
    val voiceNoteUrl: String? = null,
    val videoNoteUrl: String? = null,
    val audioUrl: String? = null,
    val mediaUrlsCsv: String? = null,
    val cloudinaryPublicId: String? = null,
    val cloudinaryPublicIdsCsv: String? = null,
    val mediaProvider: String? = null,
    val providerFileId: String? = null,
    val providerFileIdsCsv: String? = null,
    val waveformData: String? = null,
    val hashtags: List<String> = emptyList()
) {
    fun effectiveOriginalId(): String = originalPostId?.takeIf { it.isNotBlank() }
        ?: normalizeOriginalPostId(id)

    fun isRepostPointer(): Boolean = !originalPostId.isNullOrBlank() ||
        id.startsWith("repost_ptr_") ||
        repostedByName.isNotBlank()

    companion object {
        fun buildRepostPointerId(userId: String, postId: String): String =
            "repost_ptr_${userId.ifBlank { "self" }}__${normalizeOriginalPostId(postId)}"

        fun normalizeOriginalPostId(idOrPointerId: String): String {
            return if (idOrPointerId.startsWith("repost_ptr_") && idOrPointerId.contains("__")) {
                idOrPointerId.substringAfter("__")
            } else {
                idOrPointerId
            }
        }
    }
}

@Serializable
data class PostCommentItem(
    val id: String,
    val postId: String,
    val authorName: String,
    val authorHandle: String,
    val authorAvatarResName: String,
    val text: String,
    val timeAgo: String = "Just now",
    val createdAt: Long = System.currentTimeMillis(),
    val isLiked: Boolean = false,
    val likesCount: Int = 0,
    val isEdited: Boolean = false,
    val isDeleted: Boolean = false,
    val isHighlighted: Boolean = false,
    val mentions: String = "",
    val shareLinkId: String = "",
    val isVerified: Boolean = false,
    val userId: String = "",
    val bubbleStyle: String = ""
) {
    fun toEntity(): PostCommentEntity = PostCommentEntity(
        id = id,
        postId = postId,
        authorName = authorName,
        authorHandle = authorHandle,
        authorAvatarResName = authorAvatarResName,
        text = text,
        timeAgo = timeAgo,
        createdAt = createdAt,
        isLiked = isLiked,
        likesCount = likesCount,
        isEdited = isEdited,
        isDeleted = isDeleted,
        isHighlighted = isHighlighted,
        mentions = mentions,
        shareLinkId = shareLinkId,
        isVerified = isVerified,
        userId = userId,
        bubbleStyle = bubbleStyle
    )
}

@Entity(tableName = "user_appearance")
data class UserAppearanceEntity(
    @PrimaryKey val ownerUserId: String,
    val chatTheme: String = "classic_clean",
    val chatBubble: String = "default",
    val commentBubble: String = "default",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "post_comments",
    indices = [Index(value = ["postId", "createdAt"])]
)
data class PostCommentEntity(
    @PrimaryKey val id: String,
    val postId: String,
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarResName: String = "",
    val text: String = "",
    val timeAgo: String = "Just now",
    val createdAt: Long = System.currentTimeMillis(),
    val isLiked: Boolean = false,
    val likesCount: Int = 0,
    val isEdited: Boolean = false,
    val isDeleted: Boolean = false,
    val isHighlighted: Boolean = false,
    val mentions: String = "",
    val shareLinkId: String = "",
    val isVerified: Boolean = false,
    val userId: String = "",
    val bubbleStyle: String = ""
) {
    fun toPostCommentItem(): PostCommentItem = PostCommentItem(
        id = id,
        postId = postId,
        authorName = authorName,
        authorHandle = authorHandle,
        authorAvatarResName = authorAvatarResName,
        text = text,
        timeAgo = timeAgo,
        createdAt = createdAt,
        isLiked = isLiked,
        likesCount = likesCount,
        isEdited = isEdited,
        isDeleted = isDeleted,
        isHighlighted = isHighlighted,
        mentions = mentions,
        shareLinkId = shareLinkId,
        isVerified = isVerified,
        userId = userId,
        bubbleStyle = bubbleStyle
    )
}

@Serializable
data class WavePostReactionItem(
    val id: String = "",
    @SerialName("post_id") val postId: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("reaction_emoji") val reactionEmoji: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

enum class ActivityNotificationType {
    NEW_POST,
    POST_COMMENT,
    COMMENT_HIGHLIGHT,
    STORY_MENTION,
    NEW_MESSAGE,
    WAVE_NOTIFICATION,
    WAVE_MENTION,
    LIVE_NOTIFICATION,
    ORBIT_LIVE,
    STORY_NOTIFICATION,
    NEW_FOLLOWER,
    FOLLOW_REQUEST,
    VERIFIED,
    GENERAL_ACTIVITY,
    BROADCAST_MAINTENANCE,
    BROADCAST_MAINTENANCE_DONE,
    BROADCAST_ANNOUNCEMENT
}

@Serializable
data class ActivityNotificationItem(
    val id: String,
    val type: ActivityNotificationType,
    val postId: String,
    val actorName: String,
    val actorHandle: String,
    val actorAvatarResName: String,
    val titleText: String,
    val previewText: String,
    val postImageResName: String = "",
    val timeAgo: String = "Just now",
    val isRead: Boolean = false,
    val recipientHandle: String = "",
    val excludedActorHandle: String = "",
    val isVerified: Boolean = false,
    val channelId: String = "",
    val targetChatId: String = "",
    val commentId: String = "",
    val actorId: String = "",
    val actorAvatars: List<String> = emptyList(),
    val actorNames: List<String> = emptyList(),
    val actorsTotalCount: Int = 1,
    val createdAtEpoch: Long = 0L,
    val waveId: String = "",
    val waveName: String = "",
    val waveAvatar: String = "",
    val waveText: String = ""
)

enum class StoryVisualEffect(val label: String, val badgeEmoji: String, val tintHex: Long, val overlayAlpha: Float) {
    NORMAL("Original", "✨", 0xFF000000, 0.0f),
    VIBRANT_GLOW("Vibrant Glow", "🌈", 0xFF7C3AED, 0.22f),
    CYBER_PURPLE("Cyber Purple", "💜", 0xFF4B0082, 0.34f),
    GOLDEN_HOUR("Golden Hour", "🌅", 0xFFD97706, 0.25f),
    RETRO_FILM("Retro Film", "🎞️", 0xFF92400E, 0.28f),
    NEON_PULSE("Neon Pulse", "⚡", 0xFFEC4899, 0.26f)
}

enum class StoryTextStyle(val label: String) {
    CLASSIC("Classic"),
    NEON("Neon Glow"),
    TYPEWRITER("Typewriter"),
    BOLD_PILL("Bold Banner")
}

enum class ChatBackgroundCategory(val label: String) {
    SOLID_COLOR("Unique Colors"),
    LANDSCAPE("Landscapes")
}

enum class ChatBackgroundStyle(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: ChatBackgroundCategory,
    val lightBaseHex: Long,
    val darkBaseHex: Long,
    val accentHex: Long,
    val secondaryAccentHex: Long,
    val landscapeDrawableName: String = ""
) {
    // 1. UNIQUE COLORS: Deep Turquoise up to Classic Clean
    DEEP_TURQUOISE(
        id = "color_#FF0F766E",
        title = "Deep Turquoise",
        subtitle = "Deep tropical teal tone",
        category = ChatBackgroundCategory.SOLID_COLOR,
        lightBaseHex = 0xFF0F766E,
        darkBaseHex = 0xFF0F766E,
        accentHex = 0xFF0D9488,
        secondaryAccentHex = 0xFF2DD4BF
    ),
    ELECTRIC_ORCHID(
        id = "color_#FF9333EA",
        title = "Electric Orchid",
        subtitle = "Vibrant royal orchid shade",
        category = ChatBackgroundCategory.SOLID_COLOR,
        lightBaseHex = 0xFF9333EA,
        darkBaseHex = 0xFF9333EA,
        accentHex = 0xFF9333EA,
        secondaryAccentHex = 0xFFC084FC
    ),
    TERRACOTTA_SPICE(
        id = "color_#FFC2410C",
        title = "Terracotta Spice",
        subtitle = "Warm terracotta earth tone",
        category = ChatBackgroundCategory.SOLID_COLOR,
        lightBaseHex = 0xFFC2410C,
        darkBaseHex = 0xFFC2410C,
        accentHex = 0xFFC2410C,
        secondaryAccentHex = 0xFFFB923C
    ),
    SAPPHIRE_BLUE(
        id = "color_#FF1D4ED8",
        title = "Sapphire Blue",
        subtitle = "Deep ocean sapphire hue",
        category = ChatBackgroundCategory.SOLID_COLOR,
        lightBaseHex = 0xFF1D4ED8,
        darkBaseHex = 0xFF1D4ED8,
        accentHex = 0xFF1D4ED8,
        secondaryAccentHex = 0xFF60A5FA
    ),
    BERRY_MAGNETA(
        id = "color_#FFBE185D",
        title = "Berry Magenta",
        subtitle = "Rich berry magenta accent",
        category = ChatBackgroundCategory.SOLID_COLOR,
        lightBaseHex = 0xFFBE185D,
        darkBaseHex = 0xFFBE185D,
        accentHex = 0xFFBE185D,
        secondaryAccentHex = 0xFFF472B6
    ),
    OLIVE_MEADOW(
        id = "color_#FF3F6212",
        title = "Olive Meadow",
        subtitle = "Lush olive meadow green",
        category = ChatBackgroundCategory.SOLID_COLOR,
        lightBaseHex = 0xFF3F6212,
        darkBaseHex = 0xFF3F6212,
        accentHex = 0xFF3F6212,
        secondaryAccentHex = 0xFF84CC16
    ),
    PERIWINKLE_NIGHT(
        id = "color_#FF4338CA",
        title = "Periwinkle Night",
        subtitle = "Twilight indigo periwinkle",
        category = ChatBackgroundCategory.SOLID_COLOR,
        lightBaseHex = 0xFF4338CA,
        darkBaseHex = 0xFF4338CA,
        accentHex = 0xFF4338CA,
        secondaryAccentHex = 0xFF818CF8
    ),
    ARCTIC_CERULEAN(
        id = "color_#FF0369A1",
        title = "Arctic Cerulean",
        subtitle = "Crisp glacier cerulean blue",
        category = ChatBackgroundCategory.SOLID_COLOR,
        lightBaseHex = 0xFF0369A1,
        darkBaseHex = 0xFF0369A1,
        accentHex = 0xFF0369A1,
        secondaryAccentHex = 0xFF38BDF8
    ),
    DEFAULT_CLEAN(
        id = "solid_default",
        title = "Classic Clean",
        subtitle = "Minimalist clean canvas",
        category = ChatBackgroundCategory.SOLID_COLOR,
        lightBaseHex = 0xFFFFFFFF,
        darkBaseHex = 0xFF0F0A1E,
        accentHex = 0xFF6D28D9,
        secondaryAccentHex = 0xFF8B5CF6
    ),

    // 2. LANDSCAPES: trees, beaches, animals, houses, cars, stars, sky, universe
    LANDSCAPE_TREES(
        id = "landscape_trees",
        title = "Trees",
        subtitle = "Lush green forest canopy",
        category = ChatBackgroundCategory.LANDSCAPE,
        lightBaseHex = 0xFF14532D,
        darkBaseHex = 0xFF052E16,
        accentHex = 0xFF22C55E,
        secondaryAccentHex = 0xFF86EFAC,
        landscapeDrawableName = "scene_trees"
    ),
    LANDSCAPE_BEACHES(
        id = "landscape_beaches",
        title = "Beaches",
        subtitle = "Turquoise waves & golden sand",
        category = ChatBackgroundCategory.LANDSCAPE,
        lightBaseHex = 0xFF0284C7,
        darkBaseHex = 0xFF0C4A6E,
        accentHex = 0xFF38BDF8,
        secondaryAccentHex = 0xFFFDE047,
        landscapeDrawableName = "scene_beaches"
    ),
    LANDSCAPE_ANIMALS(
        id = "landscape_animals",
        title = "Animals",
        subtitle = "Majestic wildlife at golden hour",
        category = ChatBackgroundCategory.LANDSCAPE,
        lightBaseHex = 0xFFB45309,
        darkBaseHex = 0xFF451A03,
        accentHex = 0xFFF59E0B,
        secondaryAccentHex = 0xFFFDE68A,
        landscapeDrawableName = "scene_animals"
    ),
    LANDSCAPE_HOUSES(
        id = "landscape_houses",
        title = "Houses",
        subtitle = "Scenic modern hillside homes",
        category = ChatBackgroundCategory.LANDSCAPE,
        lightBaseHex = 0xFF334155,
        darkBaseHex = 0xFF0F172A,
        accentHex = 0xFF94A3B8,
        secondaryAccentHex = 0xFFE2E8F0,
        landscapeDrawableName = "scene_houses"
    ),
    LANDSCAPE_CARS(
        id = "landscape_cars",
        title = "Cars",
        subtitle = "Sleek supercars on coastal highway",
        category = ChatBackgroundCategory.LANDSCAPE,
        lightBaseHex = 0xFF1E293B,
        darkBaseHex = 0xFF090D16,
        accentHex = 0xFFEF4444,
        secondaryAccentHex = 0xFFFCA5A5,
        landscapeDrawableName = "scene_cars"
    ),
    LANDSCAPE_STARS(
        id = "landscape_stars",
        title = "Stars",
        subtitle = "Shining constellations in night sky",
        category = ChatBackgroundCategory.LANDSCAPE,
        lightBaseHex = 0xFF0F0A28,
        darkBaseHex = 0xFF070414,
        accentHex = 0xFFA855F7,
        secondaryAccentHex = 0xFFE9D5FF,
        landscapeDrawableName = "scene_stars"
    ),
    LANDSCAPE_SKY(
        id = "landscape_sky",
        title = "Sky",
        subtitle = "Soft clouds & sunlit blue horizon",
        category = ChatBackgroundCategory.LANDSCAPE,
        lightBaseHex = 0xFF0369A1,
        darkBaseHex = 0xFF082F49,
        accentHex = 0xFF38BDF8,
        secondaryAccentHex = 0xFFE0F2FE,
        landscapeDrawableName = "scene_sky"
    ),
    LANDSCAPE_UNIVERSE(
        id = "landscape_universe",
        title = "Universe",
        subtitle = "Galaxies, nebulae & cosmic dust",
        category = ChatBackgroundCategory.LANDSCAPE,
        lightBaseHex = 0xFF2E1065,
        darkBaseHex = 0xFF13052E,
        accentHex = 0xFFC084FC,
        secondaryAccentHex = 0xFFF0ABFC,
        landscapeDrawableName = "scene_universe"
    );

    companion object {
        fun fromId(id: String): ChatBackgroundStyle =
            entries.find { it.id == id } ?: DEFAULT_CLEAN
    }
}

enum class AudiencePrivacyOption(val label: String) {
    PUBLIC("Public"),
    PEEPS("Peeps"),
    CONVERSATIONAL_PEEPS("Conversational peeps"),
    PEEPS_EXCLUDING("Peeps but excluding"),
    NO_ONE("No one only me")
}

enum class ChatFontSize(val label: String, val messageSp: Float) {
    SMALL("Small", 12.5f),
    MEDIUM("Medium", 14.5f),
    LARGE("Large", 17.5f);

    companion object {
        fun fromNameOrLabel(value: String): ChatFontSize =
            entries.find {
                it.name.equals(value, ignoreCase = true) ||
                    it.label.equals(value, ignoreCase = true)
            } ?: MEDIUM
    }
}

enum class NotificationVibrateOption(val label: String) {
    OFF("Off"),
    DEFAULT("Default"),
    SHORT("Short"),
    LONG("Long");

    companion object {
        fun fromNameOrLabel(value: String): NotificationVibrateOption =
            entries.find {
                it.name.equals(value, ignoreCase = true) ||
                    it.label.equals(value, ignoreCase = true)
            } ?: DEFAULT
    }
}

data class NotificationCategoryPrefs(
    val conversationTones: Boolean = true,
    val notificationTone: Boolean = true,
    val vibrate: NotificationVibrateOption = NotificationVibrateOption.DEFAULT,
    val highPriorityNotifications: Boolean = true,
    val reactionNotifications: Boolean = true
)

enum class MediaUploadQuality(val label: String, val description: String) {
    STANDARD("Standard quality", "Faster to send, smaller file size"),
    HD("HD quality", "Slower to send, can be 6 times larger");

    companion object {
        fun fromNameOrLabel(value: String): MediaUploadQuality =
            entries.find {
                it.name.equals(value, ignoreCase = true) ||
                    it.label.equals(value, ignoreCase = true)
            } ?: STANDARD
    }
}

enum class AutoDownloadQuality(val label: String) {
    AUTO("Auto"),
    STANDARD("Standard quality"),
    HD("HD quality");

    companion object {
        fun fromNameOrLabel(value: String): AutoDownloadQuality =
            entries.find {
                it.name.equals(value, ignoreCase = true) ||
                    it.label.equals(value, ignoreCase = true)
            } ?: AUTO
    }
}

data class SavedAccount(
    val id: String,
    val name: String,
    val handle: String,
    val email: String = "thamisohaneul@gmail.com",
    val phone: String = "",
    val city: String,
    val bio: String,
    val avatarResName: String,
    val customAvatarUri: String = "",
    val coverUrl: String = "",
    val lastActiveLabel: String = "$city • $handle",
    val isVerified: Boolean = false,
    val isOwner: Boolean = false,
    val lastUsedAtMs: Long = 0L,
    val passkeyEnabled: Boolean = false,
    val cachedAvatarPath: String = ""
) {
    fun effectiveUploadedAvatar(): String = customAvatarUri.ifBlank { avatarResName }
}

enum class MegaCoinTransactionType {
    EARNED_DAILY_LOGIN,
    EARNED_INVITE_FRIEND,
    EARNED_POST_REACTION,
    SPENT_PROFILE_THEME,
    SPENT_STORY_BOOST,
    SPENT_VERIFIED_BADGE
}

@Serializable
data class MegaCoinTransaction(
    val id: String,
    val title: String,
    val description: String,
    val amount: Int,
    val isEarned: Boolean,
    val timestampText: String,
    val type: MegaCoinTransactionType
)

enum class ExclusiveProfileTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val costCoins: Int,
    val primaryHex: Long,
    val secondaryHex: Long,
    val badgeLabel: String
) {
    DEFAULT(
        id = "theme_default",
        title = "Classic MegaChat Purple",
        subtitle = "Standard MegaChat Go signature look",
        costCoins = 0,
        primaryHex = 0xFF4B0082,
        secondaryHex = 0xFF7C3AED,
        badgeLabel = "💜 Classic"
    ),
    OKAVANGO_GOLD(
        id = "theme_okavango_gold",
        title = "Royal Okavango Gold",
        subtitle = "Shimmering delta gold & royal indigo aura",
        costCoins = 120,
        primaryHex = 0xFFB45309,
        secondaryHex = 0xFFF59E0B,
        badgeLabel = " Royal Gold"
    ),
    KALAHARI_SUNSET(
        id = "theme_kalahari_sunset",
        title = "Kalahari Sunset Glow",
        subtitle = "Warm crimson-violet desert horizon theme",
        costCoins = 150,
        primaryHex = 0xFFBE185D,
        secondaryHex = 0xFFF43F5E,
        badgeLabel = "🌅 Sunset Glow"
    ),
    CYBER_GABORONE(
        id = "theme_cyber_gaborone",
        title = "Cyber Gaborone Neon",
        subtitle = "Electric cyan & ultraviolet diamond pulse",
        costCoins = 200,
        primaryHex = 0xFF0284C7,
        secondaryHex = 0xFF38BDF8,
        badgeLabel = "⚡ Cyber Neon"
    );

    companion object {
        fun fromId(id: String): ExclusiveProfileTheme =
            entries.find { it.id == id } ?: DEFAULT
    }
}

fun defaultMegaCoinTransactions(): List<MegaCoinTransaction> = listOf(
    MegaCoinTransaction(
        id = "tx_init_reactions",
        title = "Post Reactions Reward",
        description = "Earned from reactions received on your posts",
        amount = 40,
        isEarned = true,
        timestampText = "Today, 10:15 AM",
        type = MegaCoinTransactionType.EARNED_POST_REACTION
    ),
    MegaCoinTransaction(
        id = "tx_init_invite",
        title = "Invited Friend Bonus",
        description = "Invited @lesego_art to join MegaChat Go",
        amount = 100,
        isEarned = true,
        timestampText = "Yesterday",
        type = MegaCoinTransactionType.EARNED_INVITE_FRIEND
    ),
    MegaCoinTransaction(
        id = "tx_init_login",
        title = "Daily Login Reward (Day 3)",
        description = "Daily login streak check-in bonus",
        amount = 110,
        isEarned = true,
        timestampText = "2 days ago",
        type = MegaCoinTransactionType.EARNED_DAILY_LOGIN
    )
)

data class UserProfileState(
    val id: String = "",
    val name: String = "",
    val fullName: String = "",
    val handle: String = "",
    val email: String = "",
    val phone: String = "",
    val city: String = "",
    val country: String = "",
    val selectedCountry: String = "",
    val selectedCountryIso: String = "BW",
    val bio: String = "",
    val megaVibe: String = "",
    val avatarResName: String = "",
    val customAvatarUri: String = "",
    val coverUrl: String = "",
    val showStreaks: Boolean = true,
    val streakReminders: Boolean = true,
    val badgeNotifications: Boolean = true,
    val mainBadgeId: String? = null,
    val isPrivateAccount: Boolean = false,
    val postsCount: Int = 0,
    val followersCount: String = "0",
    val followingCount: String = "0",
    val isDarkMode: Boolean = false,
    val isDataSaverEnabled: Boolean = false,
    val dataSavedMb: Float = 0f,
    val chatBackgroundId: String = ChatBackgroundStyle.DEFAULT_CLEAN.id,
    val isAuthenticated: Boolean = false,
    val hideReadReceipts: Boolean = false,
    val ghostMode: Boolean = false,
    val lockedChatPins: Map<String, String> = emptyMap(),
    val lockedChatBackupQuestions: Map<String, String> = emptyMap(),
    val lockedChatBackupAnswers: Map<String, String> = emptyMap(),
    val globalChatLockBackupQuestion: String = "",
    val globalChatLockBackupAnswer: String = "Purple",
    val profilePicPrivacy: AudiencePrivacyOption = AudiencePrivacyOption.PUBLIC,
    val excludedProfilePicPeepIds: Set<String> = emptySet(),
    val storySameAsProfilePic: Boolean = false,
    val storyPrivacy: AudiencePrivacyOption = AudiencePrivacyOption.PEEPS,
    val excludedStoryPeepIds: Set<String> = emptySet(),
    val groupsAnyoneCanAddWithRequest: Boolean = true,
    val groupsNonPeepsCanMessage: Boolean = true,
    val mediaVisibility: Boolean = true,
    val chatFontSize: ChatFontSize = ChatFontSize.MEDIUM,
    val peepChatThemes: Map<String, String> = emptyMap(),
    val peepChatBubbles: Map<String, String> = emptyMap(),
    val messagesNotifications: NotificationCategoryPrefs = NotificationCategoryPrefs(),
    val groupsNotifications: NotificationCategoryPrefs = NotificationCategoryPrefs(),
    val storyNotifications: NotificationCategoryPrefs = NotificationCategoryPrefs(),
    val mediaUploadQuality: MediaUploadQuality = MediaUploadQuality.STANDARD,
    val autoDownloadQuality: AutoDownloadQuality = AutoDownloadQuality.AUTO,
    val appLanguageCode: String = "en",
    val megaCoinsBalance: Int = 250,
    val dailyLoginClaimedToday: Boolean = false,
    val loginStreakDays: Int = 3,
    val invitedFriendsCount: Int = 2,
    val postReactionsEarnedCount: Int = 8,
    val unlockedProfileThemeIds: Set<String> = setOf(ExclusiveProfileTheme.DEFAULT.id),
    val activeProfileThemeId: String = ExclusiveProfileTheme.DEFAULT.id,
    val isStoryBoosted24h: Boolean = false,
    val storyBoostExpiresText: String = "24h remaining",
    val hasPurchasedVerifiedBadge: Boolean = false,
    val isVerified: Boolean = false,
    val isOwner: Boolean = false,
    val verifiedUntil: String = "",
    val verifiedSince: String = "",
    val verifiedAt: String = "",
    val chatTheme: String = "classic_clean",
    val chatBubble: String = "default",
    val commentBubble: String = "default",
    val launchGiftClaimedAt: String = "",
    val launchGiftLastShownOn: String = "",
    val pendingPhone: String = "",
    val pendingPhoneAt: String = "",
    val notifMessages: Boolean = true,
    val notifCalls: Boolean = true,
    val notifLive: Boolean = true,
    val notifLikes: Boolean = false,
    val notifComments: Boolean = false,
    val notifFollows: Boolean = false,
    val notifReposts: Boolean = false,
    val profileQrLink: String = "",
    val profileQrCode: String = "",
    val qrUpdatedAt: String = "",
    val megaCoinTransactions: List<MegaCoinTransaction> = defaultMegaCoinTransactions()
) {
    fun effectiveUploadedAvatar(): String = customAvatarUri.ifBlank { avatarResName }
}

fun buildExactUploadedChatRoomMessages(
    chatId: String,
    peerName: String,
    baseTimeMs: Long = 1_700_000_000_000L
): List<ChatMessageEntity> {
    return emptyList()
}

@Serializable
data class Profile(
    val id: String = "",
    val email: String = "",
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
    val gender: String? = null,
    val public_key: String? = null,
    val is_online: Boolean = false,
    val last_seen: String? = null,
    val last_seen_text: String? = null,
    val is_verified: Boolean? = false,
    val is_official: Boolean? = false,
    val is_owner: Boolean? = false,
    val is_banned: Boolean? = false,
    val is_deleted: Boolean? = false,
    val banned_until: String? = null,
    val verified_until: String? = null,
    val verified_since: String? = null,
    val verified_at: String? = null,
    val pending_phone: String? = null,
    val pending_phone_at: String? = null,
    val bio: String? = null,
    val mega_vibe: String? = null,
    val show_streaks: Boolean? = true,
    val streak_reminders: Boolean? = true,
    val badge_notifications: Boolean? = true,
    val main_badge_id: String? = null,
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
    val theme_mode: String? = null
)

@Serializable
data class P39VerificationRow(
    val id: String = "",
    val user_id: String = "",
    val user_email: String? = null,
    val phone: String = "",
    val amount: Int = 39,
    val status: String = "pending",
    val created_at: String? = null,
    val verified_at: String? = null
)

@Serializable
data class SupabaseAiChatRow(
    val id: String = "",
    val user_id: String = "",
    val chat_id: String = "",
    val message_text: String = "",
    val sender_role: String = "USER", // "USER" or "AI"
    val model_badge: String? = "",
    val bubble_id: String? = null,
    val theme_id: String? = null,
    val created_at: String = ""
)

@Serializable
data class AiChatSession(
    val chatId: String,
    val title: String,
    val lastMessage: String,
    val timestamp: Long,
    val timestampText: String,
    val messageCount: Int
)

enum class Screen {
    PostDetail,
    Profile
}

@Serializable
data class Post(
    val id: String = "",
    val user_id: String = "",
    val author_id: String? = null,
    val content: String = "",
    val created_at: String = "",
    val is_deleted: Boolean = false,
    val video_url: String? = null,
    val media_url: String? = null,
    val image_url: String? = null,
    val thumbnail_url: String? = null,
    val cloudinary_id: String? = null,
    val media_provider: String? = null,
    val provider_file_id: String? = null,
    val provider_file_ids: List<String>? = emptyList(),
    val duration: Int? = 0,
    val media_type: String? = "text",
    val media_urls: List<String>? = emptyList(),
    val cloudinary_ids: List<String>? = emptyList(),
    val media_types: List<String>? = emptyList(),
    val likes_count: Int = 0,
    val comments_count: Int = 0,
    val share_link_id: String? = null
)

@Serializable
data class Message(
    val id: String = "",
    val sender_id: String? = null,
    val receiver_id: String? = null,
    val content: String? = "",
    val image_url: String? = null,
    val video_url: String? = null,
    val media_url: String? = null,
    val media_urls: List<String>? = emptyList(),
    val media_types: List<String>? = emptyList(),
    val media_type: String? = null,
    val thumbnail_url: String? = null,
    val created_at: String? = null,
    val is_temp: Boolean = false,
    val is_delivered: Boolean = false,
    val delivered_at: String? = null,
    val is_read: Boolean? = false,
    val read_at: String? = null,
    val is_deleted: Boolean? = false,
    val status: String = MessageStatus.SENT.name,
    val cloudinary_id: String? = null,
    val media_provider: String? = null,
    val provider_file_id: String? = null,
    val provider_file_ids: List<String>? = emptyList(),
    val duration: Int? = 0,
    val cloudinary_ids: List<String>? = emptyList(),
    val voice_note_url: String? = null,
    val voice_note_duration: Int? = 0,
    val voice_note_waveform: String? = null
)

const val PRESENCE_OFFLINE_AFTER_MS = 24L * 60L * 60L * 1000L

fun formatRecentlyLeftText(
    lastSeenMs: Long,
    zoneId: java.time.ZoneId = java.time.ZoneId.systemDefault()
): String {
    val safeMs = if (lastSeenMs > 0L) lastSeenMs else System.currentTimeMillis()
    val hhMm = java.time.format.DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.US)
        .withZone(zoneId)
        .format(java.time.Instant.ofEpochMilli(safeMs))
    return "Recently left $hhMm"
}

fun formatPresenceStatus(
    isOnline: Boolean?,
    lastSeenIso: String?,
    lastSeenText: String? = null,
    nowMs: Long = System.currentTimeMillis(),
    zoneId: java.time.ZoneId = java.time.ZoneId.systemDefault()
): String {
    if (isOnline == true) return "Online"
    val lastSeenMs = if (!lastSeenIso.isNullOrBlank()) parseStoryTimestampMillis(lastSeenIso) else 0L
    if (lastSeenMs > 0L) {
        val elapsedMs = nowMs - lastSeenMs
        return if (elapsedMs < PRESENCE_OFFLINE_AFTER_MS) {
            formatRecentlyLeftText(lastSeenMs, zoneId)
        } else {
            "Offline"
        }
    }
    val seen = lastSeenText?.trim().orEmpty()
    if (seen.startsWith("Recently left", ignoreCase = true)) {
        val hhMmMatch = Regex("""\b(\d{2}:\d{2})\b""").find(seen)
        if (hhMmMatch != null && !seen.contains("AM", ignoreCase = true) && !seen.contains("PM", ignoreCase = true)) {
            return "Recently left ${hhMmMatch.groupValues[1]}"
        }
        val amPmMatch = Regex("""\b(\d{1,2}:\d{2}\s*[AP]M)\b""", RegexOption.IGNORE_CASE).find(seen)
        if (amPmMatch != null) {
            val parsed = runCatching {
                java.time.LocalTime.parse(
                    amPmMatch.groupValues[1].trim().uppercase(java.util.Locale.US),
                    java.time.format.DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.US)
                ).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.US))
            }.getOrNull()
            if (!parsed.isNullOrBlank()) return "Recently left $parsed"
        }
    }
    return "Offline"
}

fun isReceiverProfileOnline(isOnline: Boolean?, lastSeenText: String?): Boolean {
    if (isOnline == true) return true
    val seen = lastSeenText?.trim().orEmpty()
    if (seen.startsWith("Offline", ignoreCase = true) ||
        seen.startsWith("Recently left", ignoreCase = true) ||
        seen.startsWith("Left recently", ignoreCase = true)
    ) {
        return false
    }
    return seen.equals("Online", ignoreCase = true) || seen.equals("Always online", ignoreCase = true)
}

fun formatVideoDurationText(durationSec: Int, subtitle: String = ""): String {
    val subMatch = Regex("""\b(\d{1,2}:\d{2})\b""").find(subtitle)
    if (subMatch != null) return subMatch.groupValues[1]
    if (durationSec > 0) {
        val mins = durationSec / 60
        val secs = durationSec % 60
        return String.format(java.util.Locale.US, "%d:%02d", mins, secs)
    }
    return "0:12"
}

fun formatVideoNoteDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
}

data class MediaItem(
    val url: String,
    val type: String, // "image" or "video"
    val thumbnail: String? = null
)

fun isVideoUrlString(url: String): Boolean {
    val clean = url.substringBefore("?").trim().lowercase()
    return clean.contains("megachat_videos") ||
        clean.contains("/video/upload/") ||
        clean.endsWith(".mp4") ||
        clean.endsWith(".mov") ||
        clean.endsWith(".mkv") ||
        clean.endsWith(".webm") ||
        clean.endsWith(".m4v") ||
        clean.endsWith(".avi")
}

fun deriveVideoThumbnailUrl(url: String, explicitThumb: String? = null): String? {
    val explicit = explicitThumb?.trim()?.takeIf { it.isNotBlank() }
    if (explicit != null) return explicit
    val clean = url.trim()
    if (clean.isBlank()) return null
    return when {
        clean.contains("cloudinary", ignoreCase = true) ->
            clean.replace(Regex("""\.[a-zA-Z0-9]+$"""), ".jpg")
        clean.contains("ik.imagekit.io", ignoreCase = true) && isVideoUrlString(clean) ->
            "${clean.substringBefore("?").trimEnd('/')}/ik-thumbnail.jpg"
        else -> null
    }
}

fun Post.allMedia(): List<MediaItem> {
    // 1. media_urls FIRST
    if (!media_urls.isNullOrEmpty()) {
        val cleaned = media_urls.map { it.trim() }.filter { it.isNotBlank() }
        if (cleaned.isNotEmpty()) {
            return cleaned.mapIndexed { i, url ->
                val itemType = media_types?.getOrNull(i)?.takeIf { it.isNotBlank() }
                    ?: if (isVideoUrlString(url)) "video" else if (media_type == "video" && cleaned.size == 1) "video" else "image"
                val thumb = if (itemType == "video") deriveVideoThumbnailUrl(url, thumbnail_url) else null
                MediaItem(url, itemType, thumb)
            }
        }
    }
    // 2. video_url SECOND - split comma-separated URLs too
    if (!video_url.isNullOrBlank()) {
        val urls = video_url.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val extraPhotos = image_url.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() && it !in urls }
        val combined = (urls + extraPhotos).distinct()
        if (combined.isNotEmpty()) {
            return combined.map { u ->
                val isVid = u in urls || isVideoUrlString(u)
                val thumb = if (isVid) deriveVideoThumbnailUrl(u, thumbnail_url) else null
                MediaItem(u, if (isVid) "video" else "image", thumb)
            }
        }
    }
    // 3. media_url THIRD
    if (!media_url.isNullOrBlank()) {
        val urls = media_url.split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (urls.isNotEmpty()) {
            return urls.map { u ->
                val isVid = isVideoUrlString(u) || (media_type == "video" && urls.size == 1)
                val thumb = if (isVid) deriveVideoThumbnailUrl(u, thumbnail_url) else null
                MediaItem(u, if (isVid) "video" else "image", thumb)
            }
        }
    }
    // 4. image_url LAST - supports comma-separated multi-photo and multi-video URLs
    if (!image_url.isNullOrBlank()) {
        val urls = image_url.split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (urls.isNotEmpty()) {
            return urls.map { u ->
                val isVid = isVideoUrlString(u)
                val thumb = if (isVid) deriveVideoThumbnailUrl(u, thumbnail_url) else null
                MediaItem(u, if (isVid) "video" else "image", thumb)
            }
        }
    }
    val fallbackUrl = media_urls?.firstOrNull() ?: video_url ?: media_url ?: image_url ?: ""
    if (fallbackUrl.isBlank()) return emptyList()
    val isVid = isVideoUrlString(fallbackUrl) || media_type == "video"
    val thumb = if (isVid) deriveVideoThumbnailUrl(fallbackUrl, thumbnail_url) else null
    return listOf(MediaItem(fallbackUrl, if (isVid) "video" else "image", thumb))
}

fun getChatMediaUrls(
    mediaUrls: List<String>? = null,
    mediaUrl: String? = null,
    videoUrl: String? = null,
    imageUrl: String? = null
): List<String> {
    if (!mediaUrls.isNullOrEmpty()) {
        val cleaned = mediaUrls.map { it.trim() }.filter { it.isNotBlank() && it != "NONE" }
        if (cleaned.isNotEmpty()) return cleaned.distinct()
    }
    val collected = mutableListOf<String>()
    listOf(mediaUrl, videoUrl, imageUrl).forEach { raw ->
        if (!raw.isNullOrBlank()) {
            raw.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() && it != "NONE" }
                .forEach { url ->
                    if (url !in collected) collected.add(url)
                }
        }
    }
    return collected
}

fun ChatMessageEntity.getChatMediaUrls(): List<String> =
    getChatMediaUrls(mediaUrl = mediaDrawableName)

fun Message.allMedia(): List<MediaItem> {
    if (media_type.equals("voice_note", ignoreCase = true) ||
        media_type.equals("VOICE_NOTE", ignoreCase = true) ||
        media_type.equals("video_note", ignoreCase = true) ||
        media_type.equals("VIDEO_NOTE", ignoreCase = true) ||
        !voice_note_url.isNullOrBlank()
    ) {
        return emptyList()
    }
    val urls = getChatMediaUrls(
        mediaUrls = media_urls,
        mediaUrl = media_url,
        videoUrl = video_url,
        imageUrl = image_url
    )
    if (urls.isEmpty()) return emptyList()

    val fromMediaUrls = !media_urls.isNullOrEmpty() && media_urls.any { it.isNotBlank() }
    val videoSet = video_url.orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()

    return urls.mapIndexed { i, url ->
        val explicitType = if (fromMediaUrls) media_types?.getOrNull(i)?.takeIf { it.isNotBlank() } else null
        val isVid = explicitType?.equals("video", ignoreCase = true) == true ||
            url in videoSet ||
            isVideoUrlString(url) ||
            (media_type.equals("video", ignoreCase = true) && urls.size == 1)
        val thumb = if (isVid) deriveVideoThumbnailUrl(url, thumbnail_url) else null
        MediaItem(url, if (isVid) "video" else "image", thumb)
    }
}

fun ChatMessageEntity.allMedia(): List<MediaItem> {
    if (mediaType.equals(MessageMediaType.VOICE_NOTE.name, ignoreCase = true) ||
        mediaType.equals("voice_note", ignoreCase = true) ||
        mediaType.equals(MessageMediaType.VIDEO_NOTE.name, ignoreCase = true) ||
        mediaType.equals("video_note", ignoreCase = true)
    ) {
        return emptyList()
    }
    val items = getChatMediaUrls()
    if (items.isEmpty()) return emptyList()
    return items.map { item ->
        val isVid = isVideoUrlString(item) ||
            (mediaType.equals("VIDEO", ignoreCase = true) && items.size == 1)
        val thumb = if (isVid) deriveVideoThumbnailUrl(item) else null
        MediaItem(url = item, type = if (isVid) "video" else "image", thumbnail = thumb)
    }
}

fun UpdatePostEntity.allMedia(): List<MediaItem> {
    val items = mutableListOf<String>()
    if (imageResName.isNotBlank()) {
        items.addAll(imageResName.split(",").map { it.trim() }.filter { it.isNotBlank() })
    }
    if (!mediaUrl.isNullOrBlank()) {
        mediaUrl.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { url ->
            if (url !in items) {
                items.add(url)
            }
        }
    }
    if (items.isEmpty()) return emptyList()

    return items.map { item ->
        val isVid = isVideoUrlString(item) || (mediaType.equals("VIDEO", ignoreCase = true) && items.size == 1)
        val thumb = if (isVid) deriveVideoThumbnailUrl(item) else null
        MediaItem(url = item, type = if (isVid) "video" else "image", thumbnail = thumb)
    }
}

data class ForwardedWaveMeta(
    val waveId: String,
    val waveName: String,
    val mediaKind: String,
    val thumbUrl: String,
    val snippet: String,
    val postId: String = "",
    val waveAvatarUrl: String = ""
)

object WaveForwardCodec {
    private const val PREFIX = "MEGA_WAVE_V1||"

    private fun sanitize(input: String): String =
        input.replace("||", " ").replace("\n", " ").trim()

    fun encode(
        waveId: String,
        waveName: String,
        mediaKind: String,
        thumbUrl: String,
        snippet: String,
        postId: String = "",
        waveAvatarUrl: String = ""
    ): String {
        val parts = mutableListOf(
            "MEGA_WAVE_V1",
            sanitize(waveId),
            sanitize(waveName),
            sanitize(mediaKind),
            sanitize(thumbUrl),
            sanitize(snippet).take(140)
        )
        val cleanPostId = sanitize(postId)
        val cleanAvatar = sanitize(waveAvatarUrl)
        if (cleanPostId.isNotBlank() || cleanAvatar.isNotBlank()) {
            parts.add(cleanPostId)
        }
        if (cleanAvatar.isNotBlank()) {
            parts.add(cleanAvatar)
        }
        return parts.joinToString("||")
    }

    fun decode(forwardedFrom: String?): ForwardedWaveMeta? {
        val raw = forwardedFrom?.trim().orEmpty()
        if (!raw.startsWith(PREFIX)) return null
        val parts = raw.split("||")
        val waveId = parts.getOrNull(1)?.trim().orEmpty()
        if (waveId.isBlank()) return null
        return ForwardedWaveMeta(
            waveId = waveId,
            waveName = parts.getOrNull(2)?.trim().orEmpty().ifBlank { "Wave" },
            mediaKind = parts.getOrNull(3)?.trim().orEmpty().ifBlank { "TEXT" },
            thumbUrl = parts.getOrNull(4)?.trim().orEmpty(),
            snippet = parts.getOrNull(5)?.trim().orEmpty(),
            postId = parts.getOrNull(6)?.trim().orEmpty(),
            waveAvatarUrl = parts.getOrNull(7)?.trim().orEmpty()
        )
    }

    fun resolveMeta(message: ChatMessageEntity): ForwardedWaveMeta? {
        val decodedFrom = decode(message.forwardedFrom)
        val decodedType = decode(message.forwardedWaveType)
        val decodedText = decode(message.forwardedWaveText)
        val explicitWaveId = message.forwardedWaveId?.trim().orEmpty()
        if (explicitWaveId.isNotBlank()) {
            val waveTitle = message.forwardedWaveName?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                ?: decodedFrom?.waveName?.takeIf { it.isNotBlank() }
                ?: decodedType?.waveName?.takeIf { it.isNotBlank() }
                ?: message.forwardedFrom.trim().takeIf {
                    it.isNotBlank() && !it.equals("Forwarded", ignoreCase = true) && !it.startsWith(PREFIX)
                }
                ?: "Wave"
            val thumb = message.forwardedWaveThumbnail?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                ?: decodedFrom?.thumbUrl?.takeIf { it.isNotBlank() }
                ?: message.mediaDrawableName.split(",").firstOrNull()?.trim().orEmpty()
            val snippet = message.forwardedWaveText?.trim()
                ?.takeIf { it.isNotBlank() && !it.startsWith(PREFIX) && !it.equals("null", ignoreCase = true) }
                ?: decodedFrom?.snippet?.takeIf { it.isNotBlank() }
                ?: message.text.trim()
            val kind = decodedType?.mediaKind?.takeIf { it.isNotBlank() }
                ?: message.forwardedWaveType?.trim()
                    ?.takeIf { it.isNotBlank() && !it.startsWith(PREFIX) && !it.equals("null", ignoreCase = true) }
                ?: decodedFrom?.mediaKind?.takeIf { it.isNotBlank() }
                ?: message.mediaType
                .ifBlank { "TEXT" }
            return ForwardedWaveMeta(
                waveId = explicitWaveId,
                waveName = waveTitle,
                mediaKind = kind,
                thumbUrl = thumb,
                snippet = snippet,
                postId = decodedFrom?.postId?.takeIf { it.isNotBlank() }
                    ?: decodedType?.postId?.takeIf { it.isNotBlank() }
                    ?: decodedText?.postId.orEmpty(),
                waveAvatarUrl = decodedFrom?.waveAvatarUrl?.takeIf { it.isNotBlank() }
                    ?: decodedType?.waveAvatarUrl?.takeIf { it.isNotBlank() }
                    ?: decodedText?.waveAvatarUrl.orEmpty()
            )
        }
        return decodedFrom ?: decodedType ?: decodedText
    }
}

data class WaveMyReaction(
    val emoji: String,
    val fullName: String,
    val avatarResName: String
)

data class WaveChannelReactionBreakdown(
    val totalCount: Int,
    val myReaction: WaveMyReaction?,
    val emojiCounts: List<Pair<String, Int>>,
    val otherEmojiCounts: List<Pair<String, Int>>
)

fun buildWaveChannelReactionBreakdown(
    reactions: List<WavePostReactionItem>,
    localFallbackEmoji: String,
    currentUserIds: Set<String>,
    myFullName: String,
    myAvatarResName: String
): WaveChannelReactionBreakdown {
    val cleanUserIds = currentUserIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
    val effectiveList = if (reactions.isNotEmpty()) {
        reactions
    } else if (localFallbackEmoji.isNotBlank()) {
        listOf(
            WavePostReactionItem(
                id = "local_my_reaction",
                postId = "",
                userId = cleanUserIds.firstOrNull().orEmpty(),
                reactionEmoji = localFallbackEmoji
            )
        )
    } else {
        emptyList()
    }

    val mine = effectiveList.firstOrNull { item ->
        item.reactionEmoji.isNotBlank() &&
            item.userId.isNotBlank() &&
            cleanUserIds.any { uid -> item.userId.equals(uid, ignoreCase = true) }
    } ?: if (reactions.isEmpty() && localFallbackEmoji.isNotBlank()) {
        WavePostReactionItem(reactionEmoji = localFallbackEmoji)
    } else {
        null
    }

    val myReactionObj = mine?.let {
        WaveMyReaction(
            emoji = it.reactionEmoji,
            fullName = myFullName.ifBlank { "You" },
            avatarResName = myAvatarResName
        )
    }

    val validReactions = effectiveList.filter { it.reactionEmoji.isNotBlank() }
    val allCounts = validReactions
        .groupingBy { it.reactionEmoji }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .map { it.key to it.value }

    val othersOnly = if (mine != null) {
        val idx = validReactions.indexOf(mine)
        if (idx >= 0) validReactions.filterIndexed { i, _ -> i != idx } else validReactions
    } else {
        validReactions
    }
    val otherCounts = othersOnly
        .groupingBy { it.reactionEmoji }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .map { it.key to it.value }

    return WaveChannelReactionBreakdown(
        totalCount = validReactions.size,
        myReaction = myReactionObj,
        emojiCounts = allCounts,
        otherEmojiCounts = otherCounts
    )
}
