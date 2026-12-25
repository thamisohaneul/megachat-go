package com.example.data

import com.example.network.SupabaseClient
import com.example.viewmodel.MegaBottomTab
import kotlinx.coroutines.flow.Flow

class MegaRepository(private val dao: MegaDao) {

    val mainChats: Flow<List<ChatThreadEntity>> = dao.observeMainChats()
    val messageRequests: Flow<List<ChatThreadEntity>> = dao.observeMessageRequests()
    val stories: Flow<List<StoryEntity>> = dao.observeStories()
    val channels: Flow<List<ChannelEntity>> = dao.observeChannels()
    val deletedChannels: Flow<List<ChannelEntity>> = dao.observeDeletedChannels()
    val peeps: Flow<List<PeepEntity>> = dao.observePeeps()
    val updatePosts: Flow<List<UpdatePostEntity>> = dao.observeUpdatePosts()
    val reposts: Flow<List<RepostEntity>> = dao.observeReposts()

    fun observeMainChatsForOwner(ownerUserId: String): Flow<List<ChatThreadEntity>> =
        dao.observeMainChatsForOwner(ownerUserId)

    fun observeMessageRequestsForOwner(ownerUserId: String): Flow<List<ChatThreadEntity>> =
        dao.observeMessageRequestsForOwner(ownerUserId)

    fun observeMessages(chatId: String): Flow<List<ChatMessageEntity>> =
        dao.observeMessagesForChat(chatId)

    fun observeMessagesForOwner(ownerUserId: String): Flow<List<ChatMessageEntity>> =
        dao.observeMessagesForOwner(ownerUserId)

    fun observeLatestMessagesForOwner(ownerUserId: String): Flow<List<ChatMessageEntity>> =
        dao.observeLatestMessagesForOwner(ownerUserId)

    fun observeMessagesPaged(chatIds: List<String>, ownerUserId: String, limit: Int): Flow<List<ChatMessageEntity>> =
        dao.observeMessagesForChatIdsPaged(chatIds, ownerUserId, limit)

    fun observeMessageCountForChatIds(chatIds: List<String>, ownerUserId: String): Flow<Int> =
        dao.observeMessageCountForChatIds(chatIds, ownerUserId)

    fun observePendingScheduledMessagesForChatIds(chatIds: List<String>, ownerUserId: String): Flow<List<ChatMessageEntity>> =
        dao.observePendingScheduledMessagesForChatIds(chatIds, ownerUserId)

    fun observeAllPendingScheduledMessagesForOwner(ownerUserId: String): Flow<List<ChatMessageEntity>> =
        dao.observeAllPendingScheduledMessagesForOwner(ownerUserId)

    suspend fun getPendingScheduledMessagesForChatIdsSync(chatIds: List<String>, ownerUserId: String): List<ChatMessageEntity> =
        dao.getPendingScheduledMessagesForChatIdsSync(chatIds, ownerUserId)

    suspend fun getMessagesSync(chatId: String): List<ChatMessageEntity> =
        dao.getMessagesForChatSync(chatId)

    suspend fun getMessagesForChatIdsSync(chatIds: List<String>, ownerUserId: String): List<ChatMessageEntity> =
        dao.getMessagesForChatIdsSync(chatIds, ownerUserId)

    suspend fun getMaxCreatedAtForChatIds(chatIds: List<String>, ownerUserId: String): Long? =
        dao.getMaxCreatedAtForChatIds(chatIds, ownerUserId)

    suspend fun getChatById(chatId: String): ChatThreadEntity? =
        dao.getChatById(chatId)

    suspend fun getChatByAliasesForOwner(chatIds: List<String>, ownerUserId: String): ChatThreadEntity? =
        dao.getChatByAliasesForOwner(chatIds, ownerUserId)

    suspend fun claimUnownedRowsForOwner(ownerUserId: String) {
        if (ownerUserId.isBlank()) return
        dao.claimUnownedChats(ownerUserId)
        dao.claimUnownedMessages(ownerUserId)
    }

    suspend fun migrateOwnerRows(oldOwnerUserId: String, newOwnerUserId: String) {
        if (oldOwnerUserId.isBlank() || newOwnerUserId.isBlank() || oldOwnerUserId == newOwnerUserId) return
        dao.migrateChatsOwner(oldOwnerUserId, newOwnerUserId)
        dao.migrateMessagesOwner(oldOwnerUserId, newOwnerUserId)
    }

    suspend fun getMessageById(messageId: String): ChatMessageEntity? =
        dao.getMessageById(messageId)

    suspend fun getPendingOutgoingMessages(): List<ChatMessageEntity> =
        dao.getPendingOutgoingMessages()

    suspend fun getPendingOutgoingMessagesForOwner(ownerUserId: String): List<ChatMessageEntity> =
        dao.getPendingOutgoingMessagesForOwner(ownerUserId)

    suspend fun insertChat(chat: ChatThreadEntity) = dao.insertChat(chat)
    suspend fun getAllChats(): List<ChatThreadEntity> = dao.getAllChats()
    suspend fun insertChats(chats: List<ChatThreadEntity>) = dao.insertChats(chats)
    suspend fun updateChat(chat: ChatThreadEntity) = dao.updateChat(chat)
    suspend fun markChatRead(chatId: String) = dao.markChatRead(chatId)
    suspend fun updateChatDraft(chatId: String, draft: String) = dao.updateChatDraft(chatId, draft)
    suspend fun markAllChatsRead() = dao.markAllChatsRead()
    suspend fun updateChatUnreadCount(chatId: String, unreadCount: Int) = dao.updateChatUnreadCount(chatId, unreadCount)
    suspend fun acceptRequest(chatId: String) = dao.acceptMessageRequest(chatId)
    suspend fun deleteChat(chatId: String) = dao.deleteChat(chatId)

    suspend fun insertMessage(message: ChatMessageEntity) = dao.insertMessage(message)
    suspend fun insertMessages(messages: List<ChatMessageEntity>) = dao.insertMessages(messages)
    suspend fun updateMessageStatus(messageId: String, status: String) =
        dao.updateMessageStatus(messageId, status)
    suspend fun markIncomingMessagesAsReadInChat(chatId: String) =
        dao.markIncomingMessagesAsReadInChat(chatId)
    suspend fun markIncomingMessagesAsReadWithTimestamp(chatId: String, readAt: String) =
        dao.markIncomingMessagesAsReadWithTimestamp(chatId, readAt)
    suspend fun markOutgoingMessagesAsReadInChat(chatId: String) =
        dao.markOutgoingMessagesAsReadInChat(chatId)
    suspend fun markOutgoingMessagesAsDeliveredInChat(chatId: String, deliveredAt: String) =
        dao.markOutgoingMessagesAsDeliveredInChat(chatId, deliveredAt)
    suspend fun markOutgoingMessagesAsReadWithTimestampInChat(chatId: String, readAt: String) =
        dao.markOutgoingMessagesAsReadWithTimestampInChat(chatId, readAt)
    suspend fun updateMessageReaction(messageId: String, emoji: String) =
        dao.updateMessageReaction(messageId, emoji)
    suspend fun markMessageDownloaded(messageId: String) =
        dao.markMessageDownloaded(messageId)
    suspend fun updateMessageText(messageId: String, newText: String) =
        dao.updateMessageText(messageId, newText)
    suspend fun markMessageDeleted(messageId: String, tombstoneText: String) =
        dao.markMessageDeleted(messageId, tombstoneText)
    suspend fun markMessageViewOnceOpened(messageId: String, openedAt: String, openedBy: String) =
        dao.markMessageViewOnceOpened(messageId, openedAt, openedBy)
    suspend fun clearViewOnceContentLocally(messageId: String, openedAt: String, openedBy: String) =
        dao.clearViewOnceContentLocally(messageId, openedAt, openedBy)
    suspend fun markScheduledMessageReleased(messageId: String, releasedAtIso: String, newCreatedAt: Long) =
        dao.markScheduledMessageReleased(messageId, releasedAtIso, newCreatedAt)
    suspend fun deleteMessage(messageId: String) = dao.deleteMessage(messageId)
    suspend fun clearChatMessages(chatId: String) = dao.clearMessagesForChat(chatId)

    suspend fun insertStory(story: StoryEntity) = dao.insertStory(story)
    suspend fun markStoryViewed(storyId: String) = dao.markStoryViewed(storyId)
    suspend fun likeStory(storyId: String) = dao.likeStory(storyId)
    suspend fun markStoryInactive(storyId: String) = dao.markStoryInactive(storyId)
    suspend fun deactivateExpiredStories(nowIso: String) = dao.deactivateExpiredStories(nowIso)
    suspend fun deleteStory(storyId: String) = dao.deleteStory(storyId)
    suspend fun getStoryById(storyId: String): StoryEntity? = dao.getStoryById(storyId)
    suspend fun getStoryByIdOrShareLink(idOrShareLink: String): StoryEntity? = dao.getStoryByIdOrShareLink(idOrShareLink)

    suspend fun insertChannel(channel: ChannelEntity) = dao.insertChannel(channel)
    suspend fun updateChannel(channel: ChannelEntity) = dao.updateChannel(channel)
    suspend fun softDeleteChannel(channelId: String) = dao.softDeleteChannel(channelId)
    suspend fun deleteChannel(channelId: String) = dao.softDeleteChannel(channelId)
    suspend fun deleteAllChannels() = dao.deleteAllChannels()

    suspend fun insertPeep(peep: PeepEntity) {
        dao.deleteDuplicatePeepsByHandle(peep.handle, peep.id)
        dao.insertPeep(peep)
    }
    suspend fun insertPeeps(peeps: List<PeepEntity>) {
        val distinct = peeps.distinctBy { 
            val h = it.handle.trim().lowercase().removePrefix("@")
            if (h.isNotBlank()) h else it.name.trim().lowercase()
        }
        dao.insertPeeps(distinct)
    }
    suspend fun updatePeep(peep: PeepEntity) = dao.updatePeep(peep)
    suspend fun getPeepById(peepId: String): PeepEntity? = dao.getPeepById(peepId)
    suspend fun calculateMutualConnections(userId1: String, userId2: String): Int =
        dao.calculateMutualConnectionsCount(userId1, userId2)

    suspend fun insertUpdatePosts(posts: List<UpdatePostEntity>) = dao.insertUpdatePosts(posts)

    suspend fun insertUpdatePost(post: UpdatePostEntity) = dao.insertUpdatePost(post)
    suspend fun getUpdatePostById(postId: String): UpdatePostEntity? = dao.getUpdatePostById(postId)
    suspend fun updatePost(post: UpdatePostEntity) = dao.updatePost(post)
    suspend fun deleteUpdatePost(postId: String) {
        val normalizedId = UpdatePostEntity.normalizeOriginalPostId(postId)
        dao.deleteUpdatePost(normalizedId)
        dao.deleteRepostsForPost(normalizedId)
    }
    suspend fun softDeleteWavePost(postId: String) {
        val normalizedId = UpdatePostEntity.normalizeOriginalPostId(postId)
        dao.softDeleteUpdatePost(normalizedId)
    }
    suspend fun getAllReposts(): List<RepostEntity> = dao.getAllReposts()
    suspend fun insertRepost(repost: RepostEntity) = dao.insertRepost(repost)
    suspend fun insertReposts(reposts: List<RepostEntity>) = dao.insertReposts(reposts)
    suspend fun deleteRepost(userId: String, postId: String) =
        dao.deleteRepost(userId, UpdatePostEntity.normalizeOriginalPostId(postId))
    suspend fun deleteRepostsForPost(postId: String) =
        dao.deleteRepostsForPost(UpdatePostEntity.normalizeOriginalPostId(postId))
    suspend fun deleteAllReposts() = dao.deleteAllReposts()
    suspend fun purgeUserLocalRecords(userId: String, chatIds: List<String>, preserveChats: Boolean = false) {
        dao.deletePeepById(userId)
        dao.deletePostsForAuthor(userId)
        dao.deleteRepostsByUser(userId)
        dao.deleteStoriesForAuthor(userId)
        dao.deleteChannelsForAdmin(userId)
        if (!preserveChats) {
            if (chatIds.isNotEmpty()) {
                dao.deleteChatsByIds(chatIds)
                dao.deleteMessagesForChatIdsOrSender(chatIds, userId)
            } else {
                dao.deleteMessagesBySender(userId)
            }
        }
    }
    suspend fun getAllPostIds(): List<String> = dao.getAllPostIds()
    suspend fun getAllPosts(): List<UpdatePostEntity> = dao.getAllPosts()
    fun observeUpdatePostsForChannel(channelId: String): Flow<List<UpdatePostEntity>> =
        dao.observeUpdatePostsForChannel(channelId)
    fun observeDeletedUpdatePostsForChannel(channelId: String): Flow<List<UpdatePostEntity>> =
        dao.observeDeletedUpdatePostsForChannel(channelId)

    /**
     * Performs an ultra-fast, time-bounded Supabase fetch for the given tab and merges results
     * into Room so loading skeletons resolve almost instantly.
     */
    suspend fun syncTabFromSupabase(tab: MegaBottomTab): Boolean {
        return SupabaseClient.syncTabFast(tab, dao)
    }

    suspend fun syncWavePosts(waveId: String) {
        SupabaseClient.syncWavePosts(waveId, dao)
    }

    /**
     * Warms up all tables from Supabase in the background without blocking UI rendering.
     */
    suspend fun warmUpSupabaseInBackground() {
        SupabaseClient.warmUpAllTablesInBackground(dao)
    }

    suspend fun saveUserAppearance(
        ownerUserId: String,
        chatTheme: String,
        chatBubble: String,
        commentBubble: String
    ) {
        if (ownerUserId.isBlank()) return
        dao.upsertUserAppearance(
            UserAppearanceEntity(
                ownerUserId = ownerUserId,
                chatTheme = chatTheme,
                chatBubble = chatBubble,
                commentBubble = commentBubble,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getUserAppearanceSync(ownerUserId: String): UserAppearanceEntity? {
        if (ownerUserId.isBlank()) return null
        return dao.getUserAppearanceSync(ownerUserId)
    }

    suspend fun insertPostComment(comment: PostCommentItem) {
        dao.insertPostComment(comment.toEntity())
    }

    suspend fun insertPostComments(comments: List<PostCommentItem>) {
        if (comments.isNotEmpty()) {
            dao.insertPostComments(comments.map { it.toEntity() })
        }
    }

    suspend fun getCommentsForPostSync(postId: String): List<PostCommentItem> =
        dao.getCommentsForPostSync(postId).map { it.toPostCommentItem() }

    suspend fun getAllCommentsSync(): List<PostCommentItem> =
        dao.getAllCommentsSync().map { it.toPostCommentItem() }

    suspend fun deletePostCommentById(commentId: String) =
        dao.deleteCommentById(commentId)

    suspend fun ensureSeeded() {
        if (dao.getChatById("chat_mega_ai") == null) {
            dao.insertChat(
                ChatThreadEntity(
                    id = "chat_mega_ai",
                    name = "MegaAI Copilot ✨",
                    handle = "@mega_ai",
                    avatarResName = "AI",
                    isGroup = false,
                    isOnline = false,
                    hasStory = false,
                    lastSeenText = "Online 24/7",
                    lastMessagePreview = "Ask me anything or tap for AI assistance!",
                    previewType = PreviewType.TEXT.name,
                    timestampText = "Now",
                    sortOrder = System.currentTimeMillis() + 10000L,
                    unreadCount = 0,
                    isRequest = false,
                    isAiBot = true,
                    isVerified = true
                )
            )
        }
        if (dao.getPeepCount() == 0) {
            // No initial mock peeps seeded
        }
    }
}
