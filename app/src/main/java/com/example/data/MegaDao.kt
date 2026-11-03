package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MegaDao {
    // Chat Threads
    @Query("SELECT * FROM chat_threads WHERE isRequest = 0 ORDER BY isPinned DESC, sortOrder DESC")
    fun observeMainChats(): Flow<List<ChatThreadEntity>>

    @Query("SELECT * FROM chat_threads WHERE isRequest = 1 ORDER BY sortOrder DESC")
    fun observeMessageRequests(): Flow<List<ChatThreadEntity>>

    @Query("SELECT * FROM chat_threads WHERE id = :chatId LIMIT 1")
    suspend fun getChatById(chatId: String): ChatThreadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChats(chats: List<ChatThreadEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: ChatThreadEntity)

    @Update
    suspend fun updateChat(chat: ChatThreadEntity)

    @Query("UPDATE chat_threads SET unreadCount = 0 WHERE id = :chatId")
    suspend fun markChatRead(chatId: String)
    
    @Query("UPDATE chat_threads SET draft = :draft WHERE id = :chatId")
    suspend fun updateChatDraft(chatId: String, draft: String)

    @Query("UPDATE chat_threads SET unreadCount = 0")
    suspend fun markAllChatsRead()

    @Query("UPDATE chat_threads SET isRequest = 0 WHERE id = :chatId")
    suspend fun acceptMessageRequest(chatId: String)

    @Query("DELETE FROM chat_threads")
    suspend fun clearAllChats()

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()

    @Query("DELETE FROM chat_threads WHERE id = :chatId")
    suspend fun deleteChat(chatId: String)

    // Messages
    @Query("SELECT * FROM chat_messages WHERE chatId = :chatId ORDER BY createdAt ASC")
    fun observeMessagesForChat(chatId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE chatId = :chatId ORDER BY createdAt ASC")
    suspend fun getMessagesForChatSync(chatId: String): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): ChatMessageEntity?

    @Query("SELECT * FROM chat_messages WHERE status = 'QUEUED' OR status = 'PENDING' ORDER BY createdAt ASC")
    suspend fun getPendingOutgoingMessages(): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ChatMessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("UPDATE chat_messages SET status = :status WHERE id = :messageId")
    suspend fun updateMessageStatus(messageId: String, status: String)

    @Query("UPDATE chat_messages SET status = 'READ' WHERE chatId = :chatId AND isFromMe = 0")
    suspend fun markIncomingMessagesAsReadInChat(chatId: String)

    @Query("UPDATE chat_messages SET status = 'READ' WHERE chatId = :chatId AND isFromMe = 1")
    suspend fun markOutgoingMessagesAsReadInChat(chatId: String)

    @Query("UPDATE chat_messages SET reactionEmoji = :emoji WHERE id = :messageId")
    suspend fun updateMessageReaction(messageId: String, emoji: String)

    @Query("UPDATE chat_messages SET text = :newText, isEdited = 1 WHERE id = :messageId")
    suspend fun updateMessageText(messageId: String, newText: String)

    @Query("UPDATE chat_messages SET text = :tombstoneText, isDeleted = 1 WHERE id = :messageId")
    suspend fun markMessageDeleted(messageId: String, tombstoneText: String)

    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: String)

    @Query("DELETE FROM chat_messages WHERE chatId = :chatId")
    suspend fun clearMessagesForChat(chatId: String)

    // Stories
    @Query("SELECT * FROM stories")
    fun observeStories(): Flow<List<StoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStories(stories: List<StoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStory(story: StoryEntity)

    @Query("UPDATE stories SET isViewed = 1 WHERE id = :storyId")
    suspend fun markStoryViewed(storyId: String)

    @Query("UPDATE stories SET likesCount = likesCount + 1, isLiked = 1 WHERE id = :storyId")
    suspend fun likeStory(storyId: String)

    @Query("SELECT * FROM stories WHERE id = :storyId LIMIT 1")
    suspend fun getStoryById(storyId: String): StoryEntity?

    @Query("DELETE FROM stories WHERE id = :storyId")
    suspend fun deleteStory(storyId: String)

    // Channels
    @Query("SELECT * FROM channels ORDER BY subscribersCount DESC")
    fun observeChannels(): Flow<List<ChannelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<ChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannel(channel: ChannelEntity)

    @Update
    suspend fun updateChannel(channel: ChannelEntity)

    @Query("DELETE FROM channels WHERE id = :channelId")
    suspend fun deleteChannel(channelId: String)

    // Peeps
    @Query("SELECT * FROM peeps")
    fun observePeeps(): Flow<List<PeepEntity>>

    @Query("SELECT * FROM peeps WHERE id = :peepId LIMIT 1")
    suspend fun getPeepById(peepId: String): PeepEntity?

    @Query("DELETE FROM peeps WHERE (handle = :handle OR handle = '@' || :handle OR REPLACE(handle, '@', '') = REPLACE(:handle, '@', '')) AND id != :keepId")
    suspend fun deleteDuplicatePeepsByHandle(handle: String, keepId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeeps(peeps: List<PeepEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeep(peep: PeepEntity)

    @Update
    suspend fun updatePeep(peep: PeepEntity)

    // Updates Feed
    @Query("SELECT * FROM update_posts WHERE channelId = '' ORDER BY CAST(REPLACE(REPLACE(id, 'post_', ''), 'stream_', '') AS INTEGER) DESC, id DESC")
    fun observeUpdatePosts(): Flow<List<UpdatePostEntity>>

    @Query("SELECT * FROM update_posts WHERE channelId = :channelId ORDER BY id ASC")
    fun observeUpdatePostsForChannel(channelId: String): Flow<List<UpdatePostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUpdatePosts(posts: List<UpdatePostEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUpdatePost(post: UpdatePostEntity)

    @Update
    suspend fun updatePost(post: UpdatePostEntity)

    @Query("DELETE FROM update_posts WHERE id = :postId")
    suspend fun deleteUpdatePost(postId: String)

    @Query("SELECT COUNT(*) FROM peeps")
    suspend fun getPeepCount(): Int

    @Query("SELECT COUNT(*) FROM chat_threads")
    suspend fun getChatCount(): Int

    @Query("""
        SELECT COUNT(*) FROM peeps 
        WHERE id != :userId1 AND id != :userId2 
        AND isAdded = 1
    """)
    suspend fun calculateMutualConnectionsCount(userId1: String, userId2: String): Int
}
