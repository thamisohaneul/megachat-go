package com.example.data

import com.example.network.SupabaseClient
import com.example.viewmodel.MegaBottomTab
import kotlinx.coroutines.flow.Flow

class MegaRepository(private val dao: MegaDao) {

    val mainChats: Flow<List<ChatThreadEntity>> = dao.observeMainChats()
    val messageRequests: Flow<List<ChatThreadEntity>> = dao.observeMessageRequests()
    val stories: Flow<List<StoryEntity>> = dao.observeStories()
    val channels: Flow<List<ChannelEntity>> = dao.observeChannels()
    val peeps: Flow<List<PeepEntity>> = dao.observePeeps()
    val updatePosts: Flow<List<UpdatePostEntity>> = dao.observeUpdatePosts()

    fun observeMessages(chatId: String): Flow<List<ChatMessageEntity>> =
        dao.observeMessagesForChat(chatId)

    suspend fun getMessagesSync(chatId: String): List<ChatMessageEntity> =
        dao.getMessagesForChatSync(chatId)

    suspend fun getChatById(chatId: String): ChatThreadEntity? =
        dao.getChatById(chatId)

    suspend fun getMessageById(messageId: String): ChatMessageEntity? =
        dao.getMessageById(messageId)

    suspend fun getPendingOutgoingMessages(): List<ChatMessageEntity> =
        dao.getPendingOutgoingMessages()

    suspend fun insertChat(chat: ChatThreadEntity) = dao.insertChat(chat)
    suspend fun updateChat(chat: ChatThreadEntity) = dao.updateChat(chat)
    suspend fun markChatRead(chatId: String) = dao.markChatRead(chatId)
    suspend fun updateChatDraft(chatId: String, draft: String) = dao.updateChatDraft(chatId, draft)
    suspend fun markAllChatsRead() = dao.markAllChatsRead()
    suspend fun acceptRequest(chatId: String) = dao.acceptMessageRequest(chatId)
    suspend fun deleteChat(chatId: String) = dao.deleteChat(chatId)

    suspend fun insertMessage(message: ChatMessageEntity) = dao.insertMessage(message)
    suspend fun insertMessages(messages: List<ChatMessageEntity>) = dao.insertMessages(messages)
    suspend fun updateMessageStatus(messageId: String, status: String) =
        dao.updateMessageStatus(messageId, status)
    suspend fun markIncomingMessagesAsReadInChat(chatId: String) =
        dao.markIncomingMessagesAsReadInChat(chatId)
    suspend fun markOutgoingMessagesAsReadInChat(chatId: String) =
        dao.markOutgoingMessagesAsReadInChat(chatId)
    suspend fun updateMessageReaction(messageId: String, emoji: String) =
        dao.updateMessageReaction(messageId, emoji)
    suspend fun updateMessageText(messageId: String, newText: String) =
        dao.updateMessageText(messageId, newText)
    suspend fun markMessageDeleted(messageId: String, tombstoneText: String) =
        dao.markMessageDeleted(messageId, tombstoneText)
    suspend fun deleteMessage(messageId: String) = dao.deleteMessage(messageId)
    suspend fun clearChatMessages(chatId: String) = dao.clearMessagesForChat(chatId)

    suspend fun insertStory(story: StoryEntity) = dao.insertStory(story)
    suspend fun markStoryViewed(storyId: String) = dao.markStoryViewed(storyId)
    suspend fun likeStory(storyId: String) = dao.likeStory(storyId)
    suspend fun deleteStory(storyId: String) = dao.deleteStory(storyId)
    suspend fun getStoryById(storyId: String): StoryEntity? = dao.getStoryById(storyId)

    suspend fun insertChannel(channel: ChannelEntity) = dao.insertChannel(channel)
    suspend fun updateChannel(channel: ChannelEntity) = dao.updateChannel(channel)
    suspend fun deleteChannel(channelId: String) = dao.deleteChannel(channelId)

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
    suspend fun updatePost(post: UpdatePostEntity) = dao.updatePost(post)
    suspend fun deleteUpdatePost(postId: String) = dao.deleteUpdatePost(postId)
    fun observeUpdatePostsForChannel(channelId: String): Flow<List<UpdatePostEntity>> =
        dao.observeUpdatePostsForChannel(channelId)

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

    suspend fun ensureSeeded() {
        if (dao.getChatById("chat_mega_ai") == null) {
            dao.insertChat(
                ChatThreadEntity(
                    id = "chat_mega_ai",
                    name = "MegaAI Copilot ✨",
                    handle = "@mega_ai",
                    avatarResName = "AI",
                    isGroup = false,
                    isOnline = true,
                    hasStory = false,
                    lastSeenText = "Always online",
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
