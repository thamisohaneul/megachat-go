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

    @Query("SELECT * FROM chat_threads WHERE isRequest = 0 AND ownerUserId = :ownerUserId ORDER BY isPinned DESC, sortOrder DESC")
    fun observeMainChatsForOwner(ownerUserId: String): Flow<List<ChatThreadEntity>>

    @Query("SELECT * FROM chat_threads WHERE isRequest = 1 ORDER BY sortOrder DESC")
    fun observeMessageRequests(): Flow<List<ChatThreadEntity>>

    @Query("SELECT * FROM chat_threads WHERE isRequest = 1 AND ownerUserId = :ownerUserId ORDER BY sortOrder DESC")
    fun observeMessageRequestsForOwner(ownerUserId: String): Flow<List<ChatThreadEntity>>

    @Query("SELECT * FROM chat_threads WHERE id = :chatId LIMIT 1")
    suspend fun getChatById(chatId: String): ChatThreadEntity?

    @Query("SELECT * FROM chat_threads")
    suspend fun getAllChats(): List<ChatThreadEntity>

    @Query("SELECT * FROM chat_threads WHERE ownerUserId = :ownerUserId")
    suspend fun getChatsForOwnerSync(ownerUserId: String): List<ChatThreadEntity>

    @Query("SELECT * FROM chat_messages WHERE ownerUserId = :ownerUserId ORDER BY createdAt ASC")
    suspend fun getAllMessagesForOwnerSync(ownerUserId: String): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_threads WHERE id IN (:chatIds) AND ownerUserId = :ownerUserId ORDER BY sortOrder DESC LIMIT 1")
    suspend fun getChatByAliasesForOwner(chatIds: List<String>, ownerUserId: String): ChatThreadEntity?

    @Query("UPDATE chat_threads SET ownerUserId = :ownerUserId WHERE ownerUserId = ''")
    suspend fun claimUnownedChats(ownerUserId: String)

    @Query("UPDATE chat_messages SET ownerUserId = :ownerUserId WHERE ownerUserId = ''")
    suspend fun claimUnownedMessages(ownerUserId: String)

    @Query("UPDATE chat_threads SET ownerUserId = :newOwnerUserId WHERE ownerUserId = :oldOwnerUserId")
    suspend fun migrateChatsOwner(oldOwnerUserId: String, newOwnerUserId: String)

    @Query("UPDATE chat_messages SET ownerUserId = :newOwnerUserId WHERE ownerUserId = :oldOwnerUserId")
    suspend fun migrateMessagesOwner(oldOwnerUserId: String, newOwnerUserId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChats(chats: List<ChatThreadEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: ChatThreadEntity)

    @Update
    suspend fun updateChat(chat: ChatThreadEntity)

    @Query("UPDATE chat_threads SET unreadCount = 0 WHERE id = :chatId AND unreadCount != 0")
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

    @Query("UPDATE chat_threads SET unreadCount = :unreadCount WHERE id = :chatId AND unreadCount != :unreadCount")
    suspend fun updateChatUnreadCount(chatId: String, unreadCount: Int)

    @Query("DELETE FROM chat_threads WHERE id = :chatId")
    suspend fun deleteChat(chatId: String)

    // Messages (exclude pending scheduled messages from main chat timelines)
    @Query("SELECT * FROM chat_messages WHERE chatId = :chatId AND isScheduled = 0 ORDER BY createdAt ASC")
    fun observeMessagesForChat(chatId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE ownerUserId = :ownerUserId AND isScheduled = 0 ORDER BY createdAt ASC")
    fun observeMessagesForOwner(ownerUserId: String): Flow<List<ChatMessageEntity>>

    @Query("""
        SELECT m.* FROM chat_messages m
        INNER JOIN (
            SELECT chatId, isFromMe, MAX(createdAt) AS maxCreatedAt
            FROM chat_messages
            WHERE ownerUserId = :ownerUserId AND isDeleted = 0 AND isScheduled = 0
            GROUP BY chatId, isFromMe
        ) latest ON m.chatId = latest.chatId AND m.isFromMe = latest.isFromMe AND m.createdAt = latest.maxCreatedAt
        WHERE m.ownerUserId = :ownerUserId AND m.isDeleted = 0 AND m.isScheduled = 0
    """)
    fun observeLatestMessagesForOwner(ownerUserId: String): Flow<List<ChatMessageEntity>>

    @Query("""
        SELECT * FROM (
            SELECT * FROM chat_messages
            WHERE chatId IN (:chatIds) AND ownerUserId = :ownerUserId AND isScheduled = 0
            ORDER BY createdAt DESC
            LIMIT :limit
        ) ORDER BY createdAt ASC
    """)
    fun observeMessagesForChatIdsPaged(chatIds: List<String>, ownerUserId: String, limit: Int): Flow<List<ChatMessageEntity>>

    @Query("SELECT COUNT(*) FROM chat_messages WHERE chatId IN (:chatIds) AND ownerUserId = :ownerUserId AND isScheduled = 0")
    fun observeMessageCountForChatIds(chatIds: List<String>, ownerUserId: String): Flow<Int>

    @Query("SELECT * FROM chat_messages WHERE chatId IN (:chatIds) AND ownerUserId = :ownerUserId AND isScheduled = 1 AND isFromMe = 1 AND isDeleted = 0 ORDER BY scheduledFor ASC, createdAt ASC")
    fun observePendingScheduledMessagesForChatIds(chatIds: List<String>, ownerUserId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE ownerUserId = :ownerUserId AND isScheduled = 1 AND isFromMe = 1 AND isDeleted = 0 ORDER BY scheduledFor ASC, createdAt ASC")
    fun observeAllPendingScheduledMessagesForOwner(ownerUserId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE chatId IN (:chatIds) AND ownerUserId = :ownerUserId AND isScheduled = 1 AND isFromMe = 1 AND isDeleted = 0 ORDER BY scheduledFor ASC, createdAt ASC")
    suspend fun getPendingScheduledMessagesForChatIdsSync(chatIds: List<String>, ownerUserId: String): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE chatId = :chatId AND isScheduled = 0 ORDER BY createdAt ASC")
    suspend fun getMessagesForChatSync(chatId: String): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE chatId IN (:chatIds) AND ownerUserId = :ownerUserId AND isScheduled = 0 ORDER BY createdAt ASC")
    suspend fun getMessagesForChatIdsSync(chatIds: List<String>, ownerUserId: String): List<ChatMessageEntity>

    @Query("SELECT MAX(createdAt) FROM chat_messages WHERE chatId IN (:chatIds) AND ownerUserId = :ownerUserId AND isScheduled = 0")
    suspend fun getMaxCreatedAtForChatIds(chatIds: List<String>, ownerUserId: String): Long?

    @Query("SELECT * FROM chat_messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): ChatMessageEntity?

    @Query("SELECT * FROM chat_messages WHERE (status = 'QUEUED' OR status = 'PENDING') AND isScheduled = 0 ORDER BY createdAt ASC")
    suspend fun getPendingOutgoingMessages(): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE (status = 'QUEUED' OR status = 'PENDING') AND isScheduled = 0 AND (ownerUserId = :ownerUserId OR ownerUserId = '') ORDER BY createdAt ASC")
    suspend fun getPendingOutgoingMessagesForOwner(ownerUserId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ChatMessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("UPDATE chat_messages SET status = :status WHERE id = :messageId")
    suspend fun updateMessageStatus(messageId: String, status: String)

    @Query("UPDATE chat_messages SET status = 'READ' WHERE chatId = :chatId AND isFromMe = 0 AND status != 'READ' AND isScheduled = 0")
    suspend fun markIncomingMessagesAsReadInChat(chatId: String)

    @Query("UPDATE chat_messages SET status = 'READ', readAt = COALESCE(readAt, :readAt) WHERE chatId = :chatId AND isFromMe = 0 AND isScheduled = 0 AND (status != 'READ' OR readAt IS NULL)")
    suspend fun markIncomingMessagesAsReadWithTimestamp(chatId: String, readAt: String)

    @Query("UPDATE chat_messages SET status = 'READ' WHERE chatId = :chatId AND isFromMe = 1 AND status != 'READ' AND isScheduled = 0")
    suspend fun markOutgoingMessagesAsReadInChat(chatId: String)

    @Query("UPDATE chat_messages SET status = 'DELIVERED', deliveredAt = COALESCE(deliveredAt, :deliveredAt) WHERE chatId = :chatId AND isFromMe = 1 AND status = 'SENT' AND isScheduled = 0")
    suspend fun markOutgoingMessagesAsDeliveredInChat(chatId: String, deliveredAt: String)

    @Query("UPDATE chat_messages SET status = 'READ', readAt = COALESCE(readAt, :readAt) WHERE chatId = :chatId AND isFromMe = 1 AND status IN ('SENT', 'DELIVERED') AND isScheduled = 0")
    suspend fun markOutgoingMessagesAsReadWithTimestampInChat(chatId: String, readAt: String)

    @Query("UPDATE chat_messages SET reactionEmoji = :emoji WHERE id = :messageId")
    suspend fun updateMessageReaction(messageId: String, emoji: String)

    @Query("UPDATE chat_messages SET isDownloaded = 1 WHERE id = :messageId")
    suspend fun markMessageDownloaded(messageId: String)

    @Query("UPDATE chat_messages SET text = :newText, isEdited = 1 WHERE id = :messageId")
    suspend fun updateMessageText(messageId: String, newText: String)

    @Query("UPDATE chat_messages SET text = :tombstoneText, isDeleted = 1 WHERE id = :messageId")
    suspend fun markMessageDeleted(messageId: String, tombstoneText: String)

    @Query("UPDATE chat_messages SET viewOnceOpenedAt = :openedAt, viewOnceOpenedBy = :openedBy WHERE id = :messageId")
    suspend fun markMessageViewOnceOpened(messageId: String, openedAt: String, openedBy: String)

    @Query("UPDATE chat_messages SET text = '', mediaDrawableName = '', providerFileIdsCsv = '', viewOnceOpenedAt = COALESCE(viewOnceOpenedAt, :openedAt), viewOnceOpenedBy = COALESCE(viewOnceOpenedBy, :openedBy) WHERE id = :messageId")
    suspend fun clearViewOnceContentLocally(messageId: String, openedAt: String, openedBy: String)

    @Query("UPDATE chat_messages SET isScheduled = 0, scheduledSentAt = :releasedAtIso, createdAt = :newCreatedAt WHERE id = :messageId")
    suspend fun markScheduledMessageReleased(messageId: String, releasedAtIso: String, newCreatedAt: Long)

    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: String)

    @Query("DELETE FROM chat_messages WHERE chatId = :chatId")
    suspend fun clearMessagesForChat(chatId: String)

    // Stories
    @Query("SELECT * FROM stories WHERE isActive = 1 ORDER BY createdAt DESC, id DESC")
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

    @Query("SELECT * FROM stories WHERE isActive = 1 AND (id = :idOrShareLink OR shareLinkId = :idOrShareLink) LIMIT 1")
    suspend fun getStoryByIdOrShareLink(idOrShareLink: String): StoryEntity?

    @Query("UPDATE stories SET isActive = 0 WHERE id = :storyId")
    suspend fun markStoryInactive(storyId: String)

    @Query("SELECT * FROM stories WHERE isActive = 1")
    suspend fun getActiveStoriesSnapshot(): List<StoryEntity>

    @Query("UPDATE stories SET isActive = 0 WHERE isActive = 1 AND expiresAt != '' AND expiresAt <= :nowIso")
    suspend fun deactivateExpiredStories(nowIso: String)

    @Query("DELETE FROM stories WHERE id = :storyId")
    suspend fun deleteStory(storyId: String)

    // Channels
    @Query("SELECT * FROM channels WHERE isDeleted = 0 ORDER BY subscribersCount DESC")
    fun observeChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT id FROM channels WHERE isSubscribed = 1")
    suspend fun getSubscribedChannelIds(): List<String>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    suspend fun getChannelById(channelId: String): ChannelEntity?

    @Query("SELECT * FROM channels WHERE isDeleted = 1 ORDER BY updatedAt DESC, name ASC")
    fun observeDeletedChannels(): Flow<List<ChannelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<ChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannel(channel: ChannelEntity)

    @Update
    suspend fun updateChannel(channel: ChannelEntity)

    @Query("UPDATE channels SET isSubscribed = 0")
    suspend fun clearAllChannelSubscriptions()

    @Query("UPDATE channels SET isDeleted = 1 WHERE id = :channelId")
    suspend fun softDeleteChannel(channelId: String)

    @Query("DELETE FROM channels WHERE id = :channelId")
    suspend fun deleteChannel(channelId: String)

    @Query("DELETE FROM channels")
    suspend fun deleteAllChannels()

    // Peeps
    @Query("SELECT * FROM peeps")
    fun observePeeps(): Flow<List<PeepEntity>>

    @Query("SELECT * FROM peeps WHERE id = :peepId LIMIT 1")
    suspend fun getPeepById(peepId: String): PeepEntity?

    @Query("SELECT id FROM peeps WHERE isAdded = 1")
    suspend fun getFollowedPeepIds(): List<String>

    @Query("DELETE FROM peeps WHERE (handle = :handle OR handle = '@' || :handle OR REPLACE(handle, '@', '') = REPLACE(:handle, '@', '')) AND id != :keepId")
    suspend fun deleteDuplicatePeepsByHandle(handle: String, keepId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeeps(peeps: List<PeepEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeep(peep: PeepEntity)

    @Update
    suspend fun updatePeep(peep: PeepEntity)

    @Query("SELECT * FROM update_posts WHERE channelId = '' AND isDeleted = 0 ORDER BY createdAt DESC, id DESC")
    fun observeUpdatePosts(): Flow<List<UpdatePostEntity>>

    @Query("SELECT id FROM update_posts")
    suspend fun getAllPostIds(): List<String>

    @Query("SELECT * FROM update_posts")
    suspend fun getAllPosts(): List<UpdatePostEntity>

    @Query("SELECT * FROM update_posts WHERE channelId = :channelId AND isDeleted = 0 ORDER BY id ASC")
    fun observeUpdatePostsForChannel(channelId: String): Flow<List<UpdatePostEntity>>

    @Query("SELECT * FROM update_posts WHERE channelId = :channelId AND isDeleted = 1 ORDER BY id DESC")
    fun observeDeletedUpdatePostsForChannel(channelId: String): Flow<List<UpdatePostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUpdatePosts(posts: List<UpdatePostEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUpdatePost(post: UpdatePostEntity)

    @Update
    suspend fun updatePost(post: UpdatePostEntity)

    @Query("UPDATE update_posts SET isDeleted = 1 WHERE id = :postId")
    suspend fun softDeleteUpdatePost(postId: String)

    @Query("SELECT * FROM update_posts WHERE id = :postId LIMIT 1")
    suspend fun getUpdatePostById(postId: String): UpdatePostEntity?

    @Query("DELETE FROM update_posts WHERE id = :postId")
    suspend fun deleteUpdatePost(postId: String)

    @Query("SELECT * FROM reposts ORDER BY createdAt DESC")
    fun observeReposts(): Flow<List<RepostEntity>>

    @Query("SELECT * FROM reposts ORDER BY createdAt DESC")
    suspend fun getAllReposts(): List<RepostEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepost(repost: RepostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReposts(reposts: List<RepostEntity>)

    @Query("DELETE FROM reposts WHERE userId = :userId AND postId = :postId")
    suspend fun deleteRepost(userId: String, postId: String)

    @Query("DELETE FROM reposts WHERE postId = :postId")
    suspend fun deleteRepostsForPost(postId: String)

    @Query("DELETE FROM reposts")
    suspend fun deleteAllReposts()

    @Query("DELETE FROM update_posts")
    suspend fun deleteAllPosts()

    @Query("DELETE FROM stories")
    suspend fun deleteAllStories()

    @Query("DELETE FROM peeps")
    suspend fun deleteAllPeeps()

    @Query("DELETE FROM peeps WHERE id = :peepId OR id = 'peep_' || :peepId")
    suspend fun deletePeepById(peepId: String)

    @Query("DELETE FROM update_posts WHERE adminId = :authorId OR adminId = 'peep_' || :authorId OR repostedByUserId = :authorId")
    suspend fun deletePostsForAuthor(authorId: String)

    @Query("DELETE FROM reposts WHERE userId = :userId OR userId = 'peep_' || :userId")
    suspend fun deleteRepostsByUser(userId: String)

    @Query("DELETE FROM stories WHERE userId = :authorId OR userId = 'peep_' || :authorId")
    suspend fun deleteStoriesForAuthor(authorId: String)

    @Query("DELETE FROM chat_threads WHERE id IN (:chatIds)")
    suspend fun deleteChatsByIds(chatIds: List<String>)

    @Query("DELETE FROM chat_messages WHERE chatId IN (:chatIds) OR sender_id = :userId")
    suspend fun deleteMessagesForChatIdsOrSender(chatIds: List<String>, userId: String)

    @Query("DELETE FROM chat_messages WHERE sender_id = :userId")
    suspend fun deleteMessagesBySender(userId: String)

    @Query("DELETE FROM channels WHERE adminId = :adminId OR adminId = 'peep_' || :adminId")
    suspend fun deleteChannelsForAdmin(adminId: String)

    @Query("SELECT COUNT(*) FROM peeps")
    suspend fun getPeepCount(): Int

    @Query("SELECT COUNT(*) FROM chat_threads")
    suspend fun getChatCount(): Int

    @Query("SELECT COUNT(*) FROM chat_threads WHERE ownerUserId = :ownerUserId")
    suspend fun countChatsForOwner(ownerUserId: String): Int

    @Query("SELECT COUNT(*) FROM chat_messages WHERE ownerUserId = :ownerUserId AND isDeleted = 0")
    suspend fun countMessagesForOwner(ownerUserId: String): Int

    @Query("""
        SELECT COUNT(*) FROM peeps 
        WHERE id != :userId1 AND id != :userId2 
        AND isAdded = 1
    """)
    suspend fun calculateMutualConnectionsCount(userId1: String, userId2: String): Int

    // User Appearance (SQLite immediate persistence for chat/comment bubbles & theme)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserAppearance(appearance: UserAppearanceEntity)

    @Query("SELECT * FROM user_appearance WHERE ownerUserId = :ownerUserId LIMIT 1")
    suspend fun getUserAppearanceSync(ownerUserId: String): UserAppearanceEntity?

    // Post Comments (SQLite immediate persistence for sent & received comment bubbles)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPostComments(comments: List<PostCommentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPostComment(comment: PostCommentEntity)

    @Query("SELECT * FROM post_comments WHERE postId = :postId AND isDeleted = 0 ORDER BY createdAt DESC")
    suspend fun getCommentsForPostSync(postId: String): List<PostCommentEntity>

    @Query("SELECT * FROM post_comments WHERE isDeleted = 0 ORDER BY createdAt DESC")
    suspend fun getAllCommentsSync(): List<PostCommentEntity>

    @Query("DELETE FROM post_comments WHERE id = :commentId")
    suspend fun deleteCommentById(commentId: String)
}
