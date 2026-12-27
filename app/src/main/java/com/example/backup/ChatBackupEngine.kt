package com.example.backup

import android.content.Context
import android.util.Log
import com.example.cache.SmartMediaCacheManager
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.MegaDatabase
import com.example.data.MessageMediaType
import com.example.data.UserProfileState
import com.example.network.BlockedUsersApi
import com.example.network.ChatDeletionRow
import com.example.network.ChatDisappearingRow
import com.example.network.ChatLockApi
import com.example.network.ChatLockRow
import com.example.network.DisappearingMessagesApi
import com.example.network.MutedChatRow
import com.example.network.MutedChatsApi
import com.example.network.MutedChatsCache
import com.example.network.DisappearingCache
import com.example.network.SupabaseClient
import com.example.network.parseIsoToMillis
import com.example.network.resolveChatLockPeerId
import com.example.viewmodel.MegaViewModel
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

@Serializable
data class BackupChatRecord(
    val id: String,
    val peerId: String,
    val name: String,
    val handle: String,
    val avatarResName: String,
    val isOnline: Boolean = false,
    val lastMessagePreview: String = "",
    val previewType: String = "TEXT",
    val previewMeta: String = "",
    val timestampText: String = "",
    val sortOrder: Long = 0L,
    val unreadCount: Int = 0,
    val isLastFromMe: Boolean = false,
    val lastMessageStatus: String = "SENT",
    val isPinned: Boolean = false,
    val pinnedAt: Long = 0L,
    val isMuted: Boolean = false,
    val mutedUntilIso: String? = null,
    val isBlocked: Boolean = false,
    val isRequest: Boolean = false,
    val isVerified: Boolean = false,
    val draft: String = "",
    val isLocked: Boolean = false,
    val isHiddenLocked: Boolean = false,
    val disappearingSeconds: Int? = null,
    val folderName: String? = null,
    val chatThemeId: String? = null,
    val deletedAtIso: String? = null
)

@Serializable
data class BackupMessageRecord(
    val id: String,
    val chatId: String,
    val senderName: String,
    val senderId: String = "",
    val isFromMe: Boolean,
    val text: String,
    val mediaType: String = MessageMediaType.NONE.name,
    val mediaTitle: String = "",
    val mediaSubtitle: String = "",
    val mediaDrawableName: String = "",
    val replyToId: String? = null,
    val replyToSender: String? = null,
    val replyToPreview: String? = null,
    val replyToType: String? = null,
    val reactionEmoji: String = "",
    val timestampText: String = "",
    val createdAt: Long = 0L,
    val status: String = "READ",
    val isVerified: Boolean = false,
    val isOwner: Boolean = false,
    val isEncrypted: Boolean = false,
    val isEdited: Boolean = false,
    val isReplied: Boolean = false,
    val isDownloaded: Boolean = true,
    val isForwarded: Boolean = false,
    val forwardedFrom: String = "",
    val deliveredAt: String? = null,
    val readAt: String? = null,
    val voiceWaveform: String = "",
    val messageType: String = "user",
    val replyToStoryId: String? = null,
    val storyMediaUrl: String? = null,
    val storyMediaType: String? = null,
    val replyText: String? = null,
    val bubbleStyle: String = "",
    val isViewOnce: Boolean = false,
    val viewOnceOpenedAt: String? = null,
    val viewOnceOpenedBy: String? = null,
    val isScheduled: Boolean = false,
    val scheduledFor: String? = null,
    val scheduledSentAt: String? = null,
    val expiresAt: String? = null,
    val keptAt: String? = null,
    val keptBy: String? = null
)

@Serializable
data class BackupMediaManifestEntry(
    val messageId: String,
    val chatId: String,
    val mediaType: String,
    val remoteUrl: String,
    val isVideoOrGif: Boolean = false
)

@Serializable
data class BackupReminderRecord(
    val id: String = "",
    val peerId: String = "",
    val chatId: String = "",
    val peerName: String = "",
    val peerAvatarResName: String = "",
    val messageId: String = "",
    val previewText: String = "",
    val mediaLabel: String = "",
    val mediaThumbUrl: String = "",
    val remindAtIso: String = "",
    val status: String = "pending"
)

@Serializable
data class ChatBackupSnapshot(
    val schemaVersion: Int = 1,
    val userId: String,
    val username: String,
    val createdAtIso: String,
    val includeVideos: Boolean = false,
    val chats: List<BackupChatRecord> = emptyList(),
    val messages: List<BackupMessageRecord> = emptyList(),
    val mediaManifest: List<BackupMediaManifestEntry> = emptyList(),
    val blockedPeerIds: List<String> = emptyList(),
    val customFolders: List<String> = emptyList(),
    val folderAssignments: Map<String, String> = emptyMap(),
    val defaultDisappearingSeconds: Int? = null,
    val globalChatTheme: String = "classic_clean",
    val globalChatBubble: String = "default",
    val globalCommentBubble: String = "default",
    val peepChatThemes: Map<String, String> = emptyMap(),
    val reminders: List<BackupReminderRecord> = emptyList()
)

data class BuiltBackupArtifact(
    val snapshot: ChatBackupSnapshot,
    val encryptedBytes: ByteArray,
    val chatCount: Int,
    val messageCount: Int,
    val sizeBytes: Long
)

data class BackupRestoreSummary(
    val chatsRestored: Int,
    val messagesRestored: Int,
    val mediaItemsCount: Int,
    val skippedCount: Int
)

object ChatBackupEngine {
    private const val TAG = "ChatBackupEngine"
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        explicitNulls = false
    }

    internal fun isVideoOrGifMessage(msg: ChatMessageEntity): Boolean {
        if (msg.mediaType.equals(MessageMediaType.VIDEO.name, ignoreCase = true)) return true
        val urlLower = msg.mediaDrawableName.trim().lowercase()
        val subLower = msg.mediaSubtitle.trim().lowercase()
        val titleLower = msg.mediaTitle.trim().lowercase()
        if (urlLower.endsWith(".gif") || titleLower.endsWith(".gif") || subLower.contains("gif")) return true
        if ((msg.mediaType.equals(MessageMediaType.CAROUSEL.name, ignoreCase = true) ||
                msg.mediaType.equals(MessageMediaType.MIXED.name, ignoreCase = true)) &&
            (urlLower.contains(".mp4") || urlLower.contains("video"))
        ) {
            return true
        }
        return false
    }

    /**
     * Pure filtering & sanitization transform for backup creation (unit-tested).
     */
    internal fun filterAndSanitizeMessagesForBackup(
        messages: List<ChatMessageEntity>,
        deletionsByPeerMs: Map<String, Long>,
        chatPeerMap: Map<String, String>,
        includeVideos: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<List<BackupMessageRecord>, List<BackupMediaManifestEntry>> {
        val outMessages = mutableListOf<BackupMessageRecord>()
        val manifest = mutableListOf<BackupMediaManifestEntry>()

        for (msg in messages) {
            if (msg.isDeleted) continue
            // Scheduled: only keep user's own pending scheduled messages
            if (msg.isScheduled && !msg.isFromMe) continue
            // Disappearing: exclude expired messages unless Kept
            val expMs = parseIsoToMillis(msg.expiresAt)
            if (expMs != null && expMs <= nowMs && msg.keptAt.isNullOrBlank()) continue
            // Chat deletion cutoff
            val peerId = chatPeerMap[msg.chatId]?.lowercase().orEmpty()
            val deletedCutoff = deletionsByPeerMs[peerId]
            if (deletedCutoff != null && msg.createdAt in 1L..deletedCutoff) continue

            val isVideoOrGif = isVideoOrGifMessage(msg)

            // View Once: NEVER export actual text, media URI, file IDs, or waveform
            val sanitized = if (msg.isViewOnce) {
                BackupMessageRecord(
                    id = msg.id,
                    chatId = msg.chatId,
                    senderName = msg.senderName,
                    senderId = msg.sender_id,
                    isFromMe = msg.isFromMe,
                    text = "",
                    mediaType = msg.mediaType,
                    mediaTitle = "",
                    mediaSubtitle = "",
                    mediaDrawableName = "",
                    replyToId = msg.replyToId,
                    replyToSender = msg.replyToSender,
                    replyToPreview = msg.replyToPreview,
                    replyToType = msg.replyToType,
                    reactionEmoji = msg.reactionEmoji,
                    timestampText = msg.timestampText,
                    createdAt = msg.createdAt,
                    status = msg.status,
                    isVerified = msg.isVerified,
                    isOwner = msg.isOwner,
                    isEncrypted = msg.isEncrypted,
                    isEdited = false,
                    isReplied = msg.isReplied,
                    isDownloaded = false,
                    isForwarded = false,
                    forwardedFrom = "",
                    deliveredAt = msg.deliveredAt,
                    readAt = msg.readAt,
                    voiceWaveform = "",
                    messageType = msg.messageType,
                    bubbleStyle = msg.bubbleStyle,
                    isViewOnce = true,
                    viewOnceOpenedAt = msg.viewOnceOpenedAt,
                    viewOnceOpenedBy = msg.viewOnceOpenedBy,
                    isScheduled = msg.isScheduled,
                    scheduledFor = msg.scheduledFor,
                    scheduledSentAt = msg.scheduledSentAt,
                    expiresAt = msg.expiresAt,
                    keptAt = msg.keptAt,
                    keptBy = msg.keptBy
                )
            } else {
                val remoteUrl = msg.mediaDrawableName.trim().takeIf {
                    it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
                }.orEmpty()

                val effectiveMediaUrl = if (isVideoOrGif && !includeVideos) "" else remoteUrl
                if (remoteUrl.isNotBlank() && (!isVideoOrGif || includeVideos)) {
                    manifest.add(
                        BackupMediaManifestEntry(
                            messageId = msg.id,
                            chatId = msg.chatId,
                            mediaType = msg.mediaType,
                            remoteUrl = remoteUrl,
                            isVideoOrGif = isVideoOrGif
                        )
                    )
                }

                BackupMessageRecord(
                    id = msg.id,
                    chatId = msg.chatId,
                    senderName = msg.senderName,
                    senderId = msg.sender_id,
                    isFromMe = msg.isFromMe,
                    text = msg.text,
                    mediaType = msg.mediaType,
                    mediaTitle = msg.mediaTitle,
                    mediaSubtitle = if (isVideoOrGif && !includeVideos) "Video excluded from backup" else msg.mediaSubtitle,
                    mediaDrawableName = effectiveMediaUrl,
                    replyToId = msg.replyToId,
                    replyToSender = msg.replyToSender,
                    replyToPreview = msg.replyToPreview,
                    replyToType = msg.replyToType,
                    reactionEmoji = msg.reactionEmoji,
                    timestampText = msg.timestampText,
                    createdAt = msg.createdAt,
                    status = msg.status,
                    isVerified = msg.isVerified,
                    isOwner = msg.isOwner,
                    isEncrypted = msg.isEncrypted,
                    isEdited = msg.isEdited,
                    isReplied = msg.isReplied,
                    isDownloaded = msg.isDownloaded && (!isVideoOrGif || includeVideos),
                    isForwarded = msg.isForwarded,
                    forwardedFrom = msg.forwardedFrom,
                    deliveredAt = msg.deliveredAt,
                    readAt = msg.readAt,
                    voiceWaveform = msg.voiceWaveform,
                    messageType = msg.messageType,
                    replyToStoryId = msg.replyToStoryId,
                    storyMediaUrl = msg.storyMediaUrl,
                    storyMediaType = msg.storyMediaType,
                    replyText = msg.replyText,
                    bubbleStyle = msg.bubbleStyle,
                    isViewOnce = false,
                    viewOnceOpenedAt = null,
                    viewOnceOpenedBy = null,
                    isScheduled = msg.isScheduled,
                    scheduledFor = msg.scheduledFor,
                    scheduledSentAt = msg.scheduledSentAt,
                    expiresAt = msg.expiresAt,
                    keptAt = msg.keptAt,
                    keptBy = msg.keptBy
                )
            }
            outMessages.add(sanitized)
        }
        return outMessages to manifest
    }

    suspend fun buildBackupArtifact(
        context: Context,
        userId: String,
        profile: UserProfileState,
        includeVideos: Boolean,
        backupPassword: String?,
        customFolders: List<String>,
        folderAssignments: Map<String, String>
    ): BuiltBackupArtifact {
        val dao = MegaDatabase.getInstance(context).megaDao()
        val nowMs = System.currentTimeMillis()

        val ownerChats = dao.getChatsForOwnerSync(userId)
            .ifEmpty { dao.getAllChats().filter { it.ownerUserId == userId || it.ownerUserId.isBlank() } }
            .filterNot { it.isGroup }

        val ownerMessages = dao.getAllMessagesForOwnerSync(userId)

        val mutedRows: List<MutedChatRow> = runCatching { MutedChatsApi.fetchMutedChats(userId) }
            .getOrDefault(MutedChatsCache.getRows(context, userId))
        val mutedByPeer = mutedRows.associateBy { it.peer_id.trim().lowercase() }

        val lockRows: List<ChatLockRow> = runCatching { ChatLockApi.fetchChatLocks(userId) }
            .getOrDefault(emptyList())
        val lockByPeer = lockRows.associateBy { it.peer_id.trim().lowercase() }

        val deletions: List<ChatDeletionRow> = runCatching { ChatLockApi.fetchChatDeletions(userId) }
            .getOrDefault(emptyList())
        val deletionsByPeerIso = deletions.associate { it.peer_id.trim().lowercase() to it.deleted_at }
        val deletionsByPeerMs = deletionsByPeerIso.mapValuesNotNull { (_, iso) -> parseIsoToMillis(iso) }

        val disappearingRows: List<ChatDisappearingRow> = runCatching {
            DisappearingMessagesApi.fetchChatDisappearingForUser(userId)
        }.getOrDefault(DisappearingCache.getRows(context, userId))
        val defaultDisappearing = runCatching { DisappearingMessagesApi.fetchDefaultTimer(userId) }
            .getOrNull() ?: DisappearingCache.getDefaultSeconds(context, userId)

        val blockedIds = runCatching { BlockedUsersApi.fetchMyBlockedUserIds(userId).getOrNull() }
            .getOrNull()
            ?: ownerChats.filter { it.isBlocked }.map {
                resolveChatLockPeerId(it.id, userId).lowercase()
            }.toSet()

        val chatPeerMap = mutableMapOf<String, String>()
        val backupChats = ownerChats.map { chat ->
            val peerId = resolveChatLockPeerId(chat.id, userId)
            val peerNorm = peerId.lowercase()
            chatPeerMap[chat.id] = peerNorm
            val muteRow = mutedByPeer[peerNorm]
            val lockRow = lockByPeer[peerNorm]
            val disRow = disappearingRows.firstOrNull { it.matchesPair(userId, peerId) }
            val safePreview = if (chat.previewMeta.contains("view_once", ignoreCase = true)) {
                ""
            } else {
                chat.lastMessagePreview
            }
            BackupChatRecord(
                id = chat.id,
                peerId = peerId,
                name = chat.name,
                handle = chat.handle,
                avatarResName = chat.avatarResName,
                isOnline = chat.isOnline,
                lastMessagePreview = safePreview,
                previewType = chat.previewType,
                previewMeta = chat.previewMeta,
                timestampText = chat.timestampText,
                sortOrder = chat.sortOrder,
                unreadCount = chat.unreadCount,
                isLastFromMe = chat.isLastFromMe,
                lastMessageStatus = chat.lastMessageStatus,
                isPinned = chat.isPinned,
                pinnedAt = chat.pinnedAt,
                isMuted = muteRow?.isActive(nowMs) == true || chat.isMuted,
                mutedUntilIso = muteRow?.muted_until,
                isBlocked = peerNorm in blockedIds || chat.isBlocked,
                isRequest = chat.isRequest,
                isVerified = chat.isVerified,
                draft = chat.draft,
                isLocked = lockRow != null,
                isHiddenLocked = lockRow?.is_hidden == true,
                disappearingSeconds = disRow?.duration_seconds,
                folderName = folderAssignments[chat.id],
                chatThemeId = profile.peepChatThemes[chat.id] ?: profile.peepChatThemes[peerId],
                deletedAtIso = deletionsByPeerIso[peerNorm]
            )
        }

        val (backupMessages, manifest) = filterAndSanitizeMessagesForBackup(
            messages = ownerMessages.filter { msg ->
                val p = chatPeerMap[msg.chatId] ?: resolveChatLockPeerId(msg.chatId, userId).lowercase()
                p !in blockedIds
            },
            deletionsByPeerMs = deletionsByPeerMs,
            chatPeerMap = chatPeerMap,
            includeVideos = includeVideos,
            nowMs = nowMs
        )

        val backupReminders = com.example.network.MessageReminderStore.loadAll(context, userId)
            .filter { rem -> rem.isPending && rem.remindAtMs > nowMs && !com.example.network.MessageReminderFormatter.isDisappearingExpiredBefore(rem, nowMs) }
            .map { rem ->
                BackupReminderRecord(
                    id = rem.id,
                    peerId = rem.peerId,
                    chatId = rem.chatId,
                    peerName = rem.peerName,
                    peerAvatarResName = rem.peerAvatarResName,
                    messageId = rem.messageId,
                    previewText = rem.previewText,
                    mediaLabel = rem.mediaLabel,
                    mediaThumbUrl = rem.mediaThumbUrl,
                    remindAtIso = rem.remindAtIso.ifBlank { com.example.network.MessageReminderFormatter.msToIso(rem.remindAtMs) },
                    status = rem.status
                )
            }

        val snapshot = ChatBackupSnapshot(
            userId = userId,
            username = profile.handle,
            createdAtIso = Instant.now().toString(),
            includeVideos = includeVideos,
            chats = backupChats,
            messages = backupMessages,
            mediaManifest = manifest,
            blockedPeerIds = blockedIds.toList(),
            customFolders = customFolders.distinct(),
            folderAssignments = folderAssignments,
            defaultDisappearingSeconds = defaultDisappearing,
            globalChatTheme = profile.chatTheme,
            globalChatBubble = profile.chatBubble,
            globalCommentBubble = profile.commentBubble,
            peepChatThemes = profile.peepChatThemes,
            reminders = backupReminders
        )

        val jsonBytes = json.encodeToString(snapshot).toByteArray(Charsets.UTF_8)
        val encrypted = BackupCrypto.encryptBackupPayload(
            plainJsonBytes = jsonBytes,
            userId = userId,
            backupPassword = backupPassword
        )

        return BuiltBackupArtifact(
            snapshot = snapshot,
            encryptedBytes = encrypted,
            chatCount = backupChats.size,
            messageCount = backupMessages.size,
            sizeBytes = encrypted.size.toLong()
        )
    }

    suspend fun restoreFromEncryptedBytes(
        context: Context,
        userId: String,
        encryptedBytes: ByteArray,
        backupPassword: String?,
        onStageProgress: (stage: String, percent: Int) -> Unit = { _, _ -> }
    ): Result<Pair<ChatBackupSnapshot, BackupRestoreSummary>> = runCatching {
        onStageProgress("Decrypting backup", 45)
        val plainBytes = BackupCrypto.decryptBackupPayload(
            encryptedBytes = encryptedBytes,
            userId = userId,
            backupPassword = backupPassword
        )
        val snapshot = json.decodeFromString<ChatBackupSnapshot>(plainBytes.toString(Charsets.UTF_8))
        if (!snapshot.userId.equals(userId, ignoreCase = true) && snapshot.userId.isNotBlank()) {
            error("Backup belongs to a different MegaChat Go account")
        }

        onStageProgress("Restoring chats & settings", 68)
        val dao = MegaDatabase.getInstance(context).megaDao()
        val nowMs = System.currentTimeMillis()
        var skippedCount = 0

        val blockedSet = snapshot.blockedPeerIds.map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()

        // Existing local chats & messages to ensure clean merge without duplicates (newer wins)
        val existingChatsById = dao.getChatsForOwnerSync(userId).associateBy { it.id }
        val existingMsgsById = dao.getAllMessagesForOwnerSync(userId).associateBy { it.id }

        val mergedChats = snapshot.chats.map { b ->
            val existing = existingChatsById[b.id]
            val useExistingNewer = existing != null && existing.sortOrder > b.sortOrder
            ChatThreadEntity(
                id = b.id,
                name = if (useExistingNewer) existing!!.name else b.name,
                handle = b.handle,
                avatarResName = if (useExistingNewer) existing!!.avatarResName else b.avatarResName,
                isGroup = false,
                isOnline = b.isOnline,
                lastMessagePreview = if (useExistingNewer) existing!!.lastMessagePreview else b.lastMessagePreview,
                previewType = if (useExistingNewer) existing!!.previewType else b.previewType,
                previewMeta = if (useExistingNewer) existing!!.previewMeta else b.previewMeta,
                timestampText = if (useExistingNewer) existing!!.timestampText else b.timestampText,
                sortOrder = maxOf(b.sortOrder, existing?.sortOrder ?: 0L),
                unreadCount = if (useExistingNewer) existing!!.unreadCount else b.unreadCount,
                isLastFromMe = if (useExistingNewer) existing!!.isLastFromMe else b.isLastFromMe,
                lastMessageStatus = if (useExistingNewer) existing!!.lastMessageStatus else b.lastMessageStatus,
                isPinned = b.isPinned || (existing?.isPinned == true),
                pinnedAt = maxOf(b.pinnedAt, existing?.pinnedAt ?: 0L),
                isMuted = b.isMuted,
                isBlocked = b.isBlocked || (b.peerId.lowercase() in blockedSet),
                isRequest = b.isRequest,
                isVerified = b.isVerified,
                draft = existing?.draft?.takeIf { it.isNotBlank() } ?: b.draft,
                ownerUserId = userId
            )
        }
        if (mergedChats.isNotEmpty()) {
            dao.insertChats(mergedChats)
        }

        val chatDeletionCutoff = snapshot.chats.mapNotNull { c ->
            parseIsoToMillis(c.deletedAtIso)?.let { c.peerId.lowercase() to it }
        }.toMap()
        val chatPeerMap = snapshot.chats.associate { it.id to it.peerId.lowercase() }

        val mergedMessages = mutableListOf<ChatMessageEntity>()
        for (m in snapshot.messages) {
            val peerNorm = chatPeerMap[m.chatId] ?: resolveChatLockPeerId(m.chatId, userId).lowercase()
            if (peerNorm in blockedSet) {
                skippedCount++
                continue
            }
            val delCutoff = chatDeletionCutoff[peerNorm]
            if (delCutoff != null && m.createdAt in 1L..delCutoff) {
                skippedCount++
                continue
            }
            val expMs = parseIsoToMillis(m.expiresAt)
            if (expMs != null && expMs <= nowMs && m.keptAt.isNullOrBlank()) {
                skippedCount++
                continue
            }
            val existing = existingMsgsById[m.id]
            // Newer / already-opened View Once or kept status wins
            val effectiveOpenedAt = existing?.viewOnceOpenedAt ?: m.viewOnceOpenedAt
            val effectiveOpenedBy = existing?.viewOnceOpenedBy ?: m.viewOnceOpenedBy
            val effectiveKeptAt = existing?.keptAt ?: m.keptAt
            val effectiveKeptBy = existing?.keptBy ?: m.keptBy
            val effectiveText = if (m.isViewOnce) "" else if (existing != null && existing.isEdited) existing.text else m.text

            mergedMessages.add(
                ChatMessageEntity(
                    id = m.id,
                    chatId = m.chatId,
                    senderName = m.senderName,
                    sender_id = m.senderId,
                    isFromMe = m.isFromMe,
                    text = effectiveText,
                    mediaType = m.mediaType,
                    mediaTitle = if (m.isViewOnce) "" else m.mediaTitle,
                    mediaSubtitle = if (m.isViewOnce) "" else m.mediaSubtitle,
                    mediaDrawableName = if (m.isViewOnce) "" else m.mediaDrawableName,
                    replyToId = m.replyToId,
                    replyToSender = m.replyToSender,
                    replyToPreview = m.replyToPreview,
                    replyToType = m.replyToType,
                    reactionEmoji = m.reactionEmoji.ifBlank { existing?.reactionEmoji.orEmpty() },
                    timestampText = m.timestampText,
                    createdAt = m.createdAt,
                    status = existing?.status ?: m.status,
                    isVerified = m.isVerified,
                    isOwner = m.isOwner,
                    isEncrypted = m.isEncrypted,
                    isEdited = m.isEdited || (existing?.isEdited == true),
                    isDeleted = existing?.isDeleted == true,
                    isReplied = m.isReplied,
                    isDownloaded = m.isDownloaded,
                    isForwarded = m.isForwarded,
                    forwardedFrom = m.forwardedFrom,
                    deliveredAt = existing?.deliveredAt ?: m.deliveredAt,
                    readAt = existing?.readAt ?: m.readAt,
                    ownerUserId = userId,
                    voiceWaveform = if (m.isViewOnce) "" else m.voiceWaveform,
                    messageType = m.messageType,
                    replyToStoryId = m.replyToStoryId,
                    storyMediaUrl = m.storyMediaUrl,
                    storyMediaType = m.storyMediaType,
                    replyText = m.replyText,
                    bubbleStyle = m.bubbleStyle,
                    isViewOnce = m.isViewOnce,
                    viewOnceOpenedAt = effectiveOpenedAt,
                    viewOnceOpenedBy = effectiveOpenedBy,
                    isScheduled = m.isScheduled,
                    scheduledFor = m.scheduledFor,
                    scheduledSentAt = m.scheduledSentAt,
                    expiresAt = m.expiresAt,
                    keptAt = effectiveKeptAt,
                    keptBy = effectiveKeptBy
                )
            )
        }
        if (mergedMessages.isNotEmpty()) {
            dao.insertMessages(mergedMessages)
        }

        onStageProgress("Restoring chat preferences & locks", 84)
        // Restore chat folders locally + Supabase
        val asyncPrefs = context.getSharedPreferences(MegaViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        if (snapshot.customFolders.isNotEmpty() || snapshot.folderAssignments.isNotEmpty()) {
            val foldersJson = org.json.JSONArray(snapshot.customFolders).toString()
            val assignJson = org.json.JSONObject(snapshot.folderAssignments).toString()
            asyncPrefs.edit()
                .putString("chat_custom_folders_v1_$userId", foldersJson)
                .putString("chat_folder_assignments_v1_$userId", assignJson)
                .apply()
            runCatching {
                SupabaseClient.upsertChatFoldersForUser(userId, snapshot.customFolders, snapshot.folderAssignments)
            }
        }

        // Restore per-chat muted, deleted_at, disappearing timers, locks (hashes remain on server!)
        snapshot.chats.forEach { c ->
            if (c.isMuted && SupabaseClient.isValidUuid(c.peerId)) {
                runCatching { MutedChatsApi.upsertMute(userId, c.peerId, c.mutedUntilIso) }
                MutedChatsCache.upsertLocalRow(context, userId, c.peerId, c.mutedUntilIso)
            }
            if (!c.deletedAtIso.isNullOrBlank() && c.peerId.isNotBlank()) {
                runCatching { ChatLockApi.upsertChatDeletion(userId, c.peerId, c.deletedAtIso) }
            }
            if (c.isLocked && c.peerId.isNotBlank()) {
                runCatching { ChatLockApi.upsertChatLock(userId, c.peerId, c.isHiddenLocked) }
            }
            if (c.disappearingSeconds != null && c.disappearingSeconds > 0 && SupabaseClient.isValidUuid(c.peerId)) {
                runCatching { DisappearingMessagesApi.upsertChatDisappearing(userId, c.peerId, c.disappearingSeconds) }
            }
        }
        snapshot.defaultDisappearingSeconds?.takeIf { it > 0 }?.let { defSec ->
            DisappearingCache.saveDefaultSeconds(context, userId, defSec)
            runCatching { DisappearingMessagesApi.upsertDefaultTimer(userId, defSec) }
        }
        snapshot.blockedPeerIds.forEach { blockedId ->
            if (SupabaseClient.isValidUuid(blockedId)) {
                runCatching { BlockedUsersApi.blockUser(userId, blockedId) }
            }
        }
        // Restore pending message reminders locally + Supabase + reschedule future alarms
        if (snapshot.reminders.isNotEmpty()) {
            com.example.network.MessageReminderStore.setActiveUserId(context, userId)
            val nowRestoreMs = System.currentTimeMillis()
            snapshot.reminders.forEach { rem ->
                if (!rem.status.equals("pending", ignoreCase = true) || rem.messageId.isBlank()) return@forEach
                val remindMs = com.example.network.MessageReminderFormatter.parseIsoToMs(rem.remindAtIso)
                if (remindMs <= 0L) return@forEach
                val localRem = com.example.network.LocalMessageReminder(
                    id = rem.id.ifBlank { java.util.UUID.randomUUID().toString() },
                    userId = userId,
                    peerId = rem.peerId,
                    chatId = rem.chatId,
                    peerName = rem.peerName,
                    peerAvatarResName = rem.peerAvatarResName,
                    messageId = rem.messageId,
                    previewText = rem.previewText,
                    mediaLabel = rem.mediaLabel,
                    mediaThumbUrl = rem.mediaThumbUrl,
                    remindAtMs = remindMs,
                    remindAtIso = rem.remindAtIso,
                    status = "pending",
                    needsSync = true,
                    updatedAtMs = nowRestoreMs
                )
                com.example.network.MessageReminderStore.upsertLocal(context, localRem)
                val synced = runCatching {
                    com.example.network.MessageRemindersApi.upsertReminder(
                        userId = userId,
                        peerId = rem.peerId,
                        messageId = rem.messageId,
                        remindAtIso = rem.remindAtIso,
                        status = "pending"
                    )
                }.getOrNull()
                if (synced != null) {
                    com.example.network.MessageReminderStore.upsertLocal(
                        context,
                        localRem.copy(id = synced.id.ifBlank { localRem.id }, needsSync = false)
                    )
                }
                if (remindMs > nowRestoreMs) {
                    com.example.receiver.MessageReminderScheduler.schedule(context, localRem)
                }
            }
        }

        // Lazy prefetch imagekit thumbnails for restored media manifest (photos / avatars)
        onStageProgress("Finishing up", 95)
        val imagePrefetchUrls = snapshot.mediaManifest
            .filter { !it.isVideoOrGif && it.mediaType.equals(MessageMediaType.IMAGE.name, ignoreCase = true) }
            .take(24)
            .map { Triple(it.remoteUrl, null as String?, com.example.cache.CachedMediaCategory.OTHER_IMAGE) }
        if (imagePrefetchUrls.isNotEmpty()) {
            runCatching { SmartMediaCacheManager.prefetchImages(context, imagePrefetchUrls) }
        }

        Log.d(TAG, "Restored ${mergedChats.size} chats, ${mergedMessages.size} messages, skipped=$skippedCount")
        snapshot to BackupRestoreSummary(
            chatsRestored = mergedChats.size,
            messagesRestored = mergedMessages.size,
            mediaItemsCount = snapshot.mediaManifest.size,
            skippedCount = skippedCount
        )
    }

    private inline fun <K, V, R> Map<K, V>.mapValuesNotNull(transform: (Map.Entry<K, V>) -> R?): Map<K, R> {
        val result = LinkedHashMap<K, R>(size)
        for (entry in this) {
            val v = transform(entry)
            if (v != null) result[entry.key] = v
        }
        return result
    }
}
