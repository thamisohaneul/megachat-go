package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class PreviewType {
    TEXT,
    VOICE_NOTE,
    IMAGE,
    MISSED_VIDEO_CALL,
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
    IMAGE,
    FILE_PDF,
    FILE_FIG,
    MISSED_VIDEO_CALL
}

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
    @SerialName("last_message_status") val lastMessageStatus: String = MessageStatus.READ.name,
    @SerialName("is_pinned") val isPinned: Boolean = false,
    @SerialName("is_muted") val isMuted: Boolean = false,
    @SerialName("is_blocked") val isBlocked: Boolean = false,
    @SerialName("is_request") val isRequest: Boolean = false,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("group_about") val groupAbout: String = "",
    val draft: String = "",
    @SerialName("current_key_id") val currentKeyId: String = "k1",
    val hasKeysChanged: Boolean = false
)

@Serializable
@Entity(tableName = "chat_messages")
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
    val reactionEmoji: String = "",
    val timestampText: String,
    val createdAt: Long,
    val status: String = MessageStatus.READ.name,
    val aiModelBadge: String = "", // e.g. "gemini-3.1-pro-preview • High Thinking"
    val isVerified: Boolean = false,
    val isEncrypted: Boolean = false,
    val isEdited: Boolean = false,
    val isDeleted: Boolean = false,
    val keyId: String = "k1",
    val deliveredAt: String? = null,
    val readAt: String? = null
)

@Serializable
@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey val id: String,
    @SerialName("user_name") val userName: String,
    @SerialName("user_handle") val userHandle: String,
    @SerialName("avatar_res_name") val avatarResName: String,
    @SerialName("story_image_res_name") val storyImageResName: String,
    val caption: String,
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
    @SerialName("mentions_data") val mentionsData: String = ""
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
    val updatedAt: String = ""
)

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
    val isRequested: Boolean = false,
    val public_key: String = "",
    @SerialName("last_seen_text") val lastSeenText: String = "",
    @SerialName("last_message_preview") val lastMessagePreview: String = "",
    @SerialName("preview_type") val previewType: String = "TEXT",
    @SerialName("timestamp_text") val timestampText: String = "",
    @SerialName("sort_order") val sortOrder: Long = 0L,
    @SerialName("unread_count") val unreadCount: Int = 0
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
    val mediaSubtitle: String? = ""
)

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
    val isVerified: Boolean = false
)

enum class ActivityNotificationType {
    NEW_POST,
    POST_COMMENT,
    STORY_MENTION,
    NEW_MESSAGE,
    WAVE_NOTIFICATION,
    STORY_NOTIFICATION,
    GENERAL_ACTIVITY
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
    val targetChatId: String = ""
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
    val lastActiveLabel: String = "$city • $handle",
    val isVerified: Boolean = false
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
        badgeLabel = "👑 Royal Gold"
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
    val avatarResName: String = "",
    val customAvatarUri: String = "",
    val isPrivateAccount: Boolean = false,
    val postsCount: Int = 0,
    val followersCount: String = "0",
    val followingCount: String = "0",
    val isDarkMode: Boolean = false,
    val isDataSaverEnabled: Boolean = true,
    val dataSavedMb: Float = 184.6f,
    val chatBackgroundId: String = ChatBackgroundStyle.DEFAULT_CLEAN.id,
    val isAuthenticated: Boolean = false,
    val hideReadReceipts: Boolean = false,
    val lockedChatPins: Map<String, String> = emptyMap(),
    val lockedChatBackupQuestions: Map<String, String> = emptyMap(),
    val lockedChatBackupAnswers: Map<String, String> = emptyMap(),
    val globalChatLockBackupQuestion: String = "What is your favourite color?",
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
    val id: String,
    val email: String,
    val full_name: String? = null,
    val first_name: String? = null,
    val last_name: String? = null,
    val username: String? = null,
    val avatar_url: String? = null,
    val dob: String? = null,
    val country: String? = null,
    val gender: String? = null,
    val public_key: String? = null,
    val is_online: Boolean = false,
    val last_seen: String? = null,
    val last_seen_text: String? = null,
    val is_verified: Boolean = false
)



