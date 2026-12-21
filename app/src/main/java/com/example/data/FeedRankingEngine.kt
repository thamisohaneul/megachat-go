package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.ceil

@Serializable
data class LocalFeedRankingState(
    val skippedPostIds: Set<String> = emptySet(),
    val consecutiveSkipStreakByAuthor: Map<String, Int> = emptyMap(),
    val hiddenUntilByAuthor: Map<String, Long> = emptyMap(),
    val likedPostIdsByAuthor: Map<String, Set<String>> = emptyMap(),
    val commentedIdsByAuthor: Map<String, Set<String>> = emptyMap(),
    val authorsWhoInteractedWithMe: Set<String> = emptySet(),
    val dwellTimeMsByAuthor: Map<String, Long> = emptyMap(),
    val dwellCountByAuthor: Map<String, Int> = emptyMap(),
    val highDwellPostIds: Set<String> = emptySet(),
    val seenPostIds: Set<String> = emptySet(),
    val refreshCounter: Int = 0,
    val interestTokens: Map<String, Int> = emptyMap(),
    val videoDwellCount: Int = 0,
    val photoDwellCount: Int = 0,
    val textDwellCount: Int = 0
)

object FeedRankingStorage {
    private const val PREF_NAME = "megachat_feed_ranking_prefs"
    private const val KEY_STATE_PREFIX = "ranking_state_"
    const val HIDE_DURATION_MS: Long = 24L * 60L * 60L * 1000L

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun storageKey(userId: String): String =
        KEY_STATE_PREFIX + userId.trim().ifBlank { "default" }

    @Synchronized
    fun loadState(context: Context, userId: String): LocalFeedRankingState {
        return runCatching {
            val raw = prefs(context).getString(storageKey(userId), null) ?: return LocalFeedRankingState()
            json.decodeFromString<LocalFeedRankingState>(raw)
        }.getOrDefault(LocalFeedRankingState())
    }

    @Synchronized
    fun saveState(context: Context, userId: String, state: LocalFeedRankingState) {
        runCatching {
            val encoded = json.encodeToString(state)
            prefs(context).edit().putString(storageKey(userId), encoded).apply()
        }
    }

    @Synchronized
    fun recordPostFastSkip(
        context: Context,
        userId: String,
        postId: String,
        authorKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): LocalFeedRankingState {
        if (postId.isBlank() || authorKey.isBlank()) return loadState(context, userId)
        val current = loadState(context, userId)
        val updatedSkipped = current.skippedPostIds + postId
        val nextStreak = (current.consecutiveSkipStreakByAuthor[authorKey] ?: 0) + 1
        val updatedStreaks = current.consecutiveSkipStreakByAuthor.toMutableMap().apply {
            this[authorKey] = nextStreak
        }
        val updatedHidden = current.hiddenUntilByAuthor.toMutableMap()
        if (nextStreak >= 3) {
            updatedHidden[authorKey] = nowMs + HIDE_DURATION_MS
        }
        val updatedSeen = current.seenPostIds + postId
        val next = current.copy(
            skippedPostIds = updatedSkipped,
            seenPostIds = updatedSeen,
            consecutiveSkipStreakByAuthor = updatedStreaks,
            hiddenUntilByAuthor = updatedHidden
        )
        saveState(context, userId, next)
        return next
    }

    private val stopWords = setOf(
        "the", "and", "for", "that", "with", "this", "from", "have", "just", "you", "your",
        "are", "was", "were", "will", "not", "but", "what", "when", "out", "all", "about"
    )

    fun extractInterestTokens(contentText: String): List<String> {
        if (contentText.isBlank()) return emptyList()
        return Regex("""[#@]?[a-zA-Z0-9_]{3,}""")
            .findAll(contentText.lowercase())
            .map { it.value.removePrefix("#").removePrefix("@") }
            .filter { it.length >= 3 && it !in stopWords }
            .distinct()
            .take(12)
            .toList()
    }

    private fun mergeInterestTokens(
        existing: Map<String, Int>,
        tokens: List<String>,
        weight: Int
    ): Map<String, Int> {
        if (tokens.isEmpty() || weight <= 0) return existing
        val updated = existing.toMutableMap()
        for (t in tokens) {
            updated[t] = ((updated[t] ?: 0) + weight).coerceAtMost(50)
        }
        return if (updated.size > 80) {
            updated.entries.sortedByDescending { it.value }.take(80).associate { it.key to it.value }
        } else {
            updated
        }
    }

    @Synchronized
    fun recordPostDwellTime(
        context: Context,
        userId: String,
        postId: String,
        authorKey: String,
        dwellMs: Long,
        postContent: String = "",
        hasVideo: Boolean = false,
        hasPhoto: Boolean = false
    ): LocalFeedRankingState {
        if (authorKey.isBlank() || dwellMs < 500L) return loadState(context, userId)
        val current = loadState(context, userId)
        val curDwell = current.dwellTimeMsByAuthor[authorKey] ?: 0L
        val curCount = current.dwellCountByAuthor[authorKey] ?: 0
        val updatedDwellMap = current.dwellTimeMsByAuthor.toMutableMap().apply {
            this[authorKey] = curDwell + dwellMs
        }
        val updatedCountMap = current.dwellCountByAuthor.toMutableMap().apply {
            this[authorKey] = curCount + 1
        }
        val updatedHighDwell = if (dwellMs >= 3000L && postId.isNotBlank()) {
            current.highDwellPostIds + postId
        } else {
            current.highDwellPostIds
        }
        val updatedSeen = if (postId.isNotBlank()) current.seenPostIds + postId else current.seenPostIds
        val updatedSkipped = if (postId.isNotBlank()) current.skippedPostIds - postId else current.skippedPostIds
        val updatedStreaks = current.consecutiveSkipStreakByAuthor.toMutableMap().apply {
            this[authorKey] = 0
        }
        val updatedHidden = current.hiddenUntilByAuthor.toMutableMap().apply {
            remove(authorKey)
        }
        val tokenWeight = if (dwellMs >= 3000L) 2 else 1
        val updatedTokens = mergeInterestTokens(
            current.interestTokens,
            extractInterestTokens(postContent),
            tokenWeight
        )
        val next = current.copy(
            skippedPostIds = updatedSkipped,
            consecutiveSkipStreakByAuthor = updatedStreaks,
            hiddenUntilByAuthor = updatedHidden,
            dwellTimeMsByAuthor = updatedDwellMap,
            dwellCountByAuthor = updatedCountMap,
            highDwellPostIds = updatedHighDwell,
            seenPostIds = updatedSeen,
            interestTokens = updatedTokens,
            videoDwellCount = current.videoDwellCount + if (hasVideo) 1 else 0,
            photoDwellCount = current.photoDwellCount + if (hasPhoto && !hasVideo) 1 else 0,
            textDwellCount = current.textDwellCount + if (!hasVideo && !hasPhoto) 1 else 0
        )
        saveState(context, userId, next)
        return next
    }

    @Synchronized
    fun recordPostDwellOrEngagement(
        context: Context,
        userId: String,
        postId: String,
        authorKey: String
    ): LocalFeedRankingState {
        return recordPostDwellTime(context, userId, postId, authorKey, 2000L)
    }

    @Synchronized
    fun recordFeedRefresh(
        context: Context,
        userId: String
    ): LocalFeedRankingState {
        val current = loadState(context, userId)
        val next = current.copy(refreshCounter = current.refreshCounter + 1)
        saveState(context, userId, next)
        return next
    }

    @Synchronized
    fun markPostsAsSeen(
        context: Context,
        userId: String,
        postIds: Set<String>
    ): LocalFeedRankingState {
        if (postIds.isEmpty()) return loadState(context, userId)
        val current = loadState(context, userId)
        val updatedSeen = current.seenPostIds + postIds
        val next = current.copy(seenPostIds = updatedSeen)
        saveState(context, userId, next)
        return next
    }

    @Synchronized
    fun recordLikeGiven(
        context: Context,
        userId: String,
        postId: String,
        authorKey: String,
        isLiked: Boolean,
        postContent: String = "",
        hasVideo: Boolean = false,
        hasPhoto: Boolean = false
    ): LocalFeedRankingState {
        if (postId.isBlank() || authorKey.isBlank()) return loadState(context, userId)
        val current = loadState(context, userId)
        val updatedLikesByAuthor = current.likedPostIdsByAuthor.toMutableMap()
        val existingSet = updatedLikesByAuthor[authorKey].orEmpty()
        updatedLikesByAuthor[authorKey] = if (isLiked) existingSet + postId else existingSet - postId

        val updatedSkipped = if (isLiked) current.skippedPostIds - postId else current.skippedPostIds
        val updatedStreaks = if (isLiked) {
            current.consecutiveSkipStreakByAuthor.toMutableMap().apply { this[authorKey] = 0 }
        } else current.consecutiveSkipStreakByAuthor
        val updatedHidden = if (isLiked) {
            current.hiddenUntilByAuthor.toMutableMap().apply { remove(authorKey) }
        } else current.hiddenUntilByAuthor

        val curDwell = current.dwellTimeMsByAuthor[authorKey] ?: 0L
        val updatedDwellMap = if (isLiked) {
            current.dwellTimeMsByAuthor.toMutableMap().apply { this[authorKey] = curDwell + 5000L }
        } else current.dwellTimeMsByAuthor
        val updatedHighDwell = if (isLiked && postId.isNotBlank()) current.highDwellPostIds + postId else current.highDwellPostIds
        val updatedSeen = if (isLiked && postId.isNotBlank()) current.seenPostIds + postId else current.seenPostIds
        val updatedTokens = if (isLiked) {
            mergeInterestTokens(current.interestTokens, extractInterestTokens(postContent), 3)
        } else current.interestTokens

        val next = current.copy(
            skippedPostIds = updatedSkipped,
            consecutiveSkipStreakByAuthor = updatedStreaks,
            hiddenUntilByAuthor = updatedHidden,
            likedPostIdsByAuthor = updatedLikesByAuthor,
            dwellTimeMsByAuthor = updatedDwellMap,
            highDwellPostIds = updatedHighDwell,
            seenPostIds = updatedSeen,
            interestTokens = updatedTokens,
            videoDwellCount = current.videoDwellCount + if (isLiked && hasVideo) 1 else 0,
            photoDwellCount = current.photoDwellCount + if (isLiked && hasPhoto && !hasVideo) 1 else 0
        )
        saveState(context, userId, next)
        return next
    }

    @Synchronized
    fun recordCommentGiven(
        context: Context,
        userId: String,
        postId: String,
        authorKey: String,
        commentKey: String = postId,
        postContent: String = "",
        hasVideo: Boolean = false,
        hasPhoto: Boolean = false
    ): LocalFeedRankingState {
        if (authorKey.isBlank()) return loadState(context, userId)
        val current = loadState(context, userId)
        val updatedCommentsByAuthor = current.commentedIdsByAuthor.toMutableMap()
        val key = commentKey.ifBlank { postId }
        if (key.isNotBlank()) {
            updatedCommentsByAuthor[authorKey] = updatedCommentsByAuthor[authorKey].orEmpty() + key
        }
        val updatedSkipped = if (postId.isNotBlank()) current.skippedPostIds - postId else current.skippedPostIds
        val updatedStreaks = current.consecutiveSkipStreakByAuthor.toMutableMap().apply {
            this[authorKey] = 0
        }
        val updatedHidden = current.hiddenUntilByAuthor.toMutableMap().apply {
            remove(authorKey)
        }
        val curDwell = current.dwellTimeMsByAuthor[authorKey] ?: 0L
        val updatedDwellMap = current.dwellTimeMsByAuthor.toMutableMap().apply { this[authorKey] = curDwell + 10000L }
        val updatedHighDwell = if (postId.isNotBlank()) current.highDwellPostIds + postId else current.highDwellPostIds
        val updatedSeen = if (postId.isNotBlank()) current.seenPostIds + postId else current.seenPostIds
        val updatedTokens = mergeInterestTokens(current.interestTokens, extractInterestTokens(postContent), 5)

        val next = current.copy(
            skippedPostIds = updatedSkipped,
            consecutiveSkipStreakByAuthor = updatedStreaks,
            hiddenUntilByAuthor = updatedHidden,
            commentedIdsByAuthor = updatedCommentsByAuthor,
            dwellTimeMsByAuthor = updatedDwellMap,
            highDwellPostIds = updatedHighDwell,
            seenPostIds = updatedSeen,
            interestTokens = updatedTokens,
            videoDwellCount = current.videoDwellCount + if (hasVideo) 2 else 0,
            photoDwellCount = current.photoDwellCount + if (hasPhoto && !hasVideo) 2 else 0
        )
        saveState(context, userId, next)
        return next
    }

    @Synchronized
    fun clearState(context: Context, userId: String) {
        prefs(context).edit().remove(storageKey(userId)).apply()
    }

    @Synchronized
    fun clearAll(context: Context) {
        runCatching {
            prefs(context).edit().clear().commit()
        }
    }
}

object FeedRankingEngine {

    private enum class FeedTier {
        HIGH,
        MEDIUM,
        DISCOVERY
    }

    data class ScoredPost(
        val post: UpdatePostEntity,
        val authorKey: String,
        val isSelfPost: Boolean,
        val iFollowThem: Boolean,
        val theyFollowMe: Boolean,
        val isFriendOfFriend: Boolean,
        val followScore: Int,
        val interactionScore: Int,
        val recencyScore: Int,
        val skipPenalty: Int,
        val alreadyInteractedWithPost: Boolean,
        val trendingScore: Int,
        val totalScore: Int,
        val createdAtMs: Long,
        val shuffleSortKey: Int = 0
    )

    private fun stablePostShuffleValue(postId: String, seed: Long, modulo: Int): Int {
        if (modulo <= 0) return 0
        var h = postId.hashCode().toLong() xor (seed * -7046029254386353131L)
        h = (h xor (h ushr 30)) * -4658895280553007687L
        h = (h xor (h ushr 27)) * -7723592293110700685L
        h = h xor (h ushr 31)
        return ((h and Long.MAX_VALUE) % modulo.toLong()).toInt()
    }

    fun normalizeHandle(raw: String): String =
        raw.trim().removePrefix("@").lowercase()

    fun resolveAuthorKey(
        post: UpdatePostEntity,
        peeps: List<PeepEntity> = emptyList()
    ): String {
        val admin = post.adminId.trim()
        if (admin.isNotBlank()) return admin.lowercase()
        val normHandle = normalizeHandle(post.authorHandle)
        val normName = post.authorName.trim().lowercase()
        val matchedPeep = peeps.firstOrNull { peep ->
            (normHandle.isNotBlank() && normalizeHandle(peep.handle) == normHandle) ||
                (normName.isNotBlank() && peep.name.trim().lowercase() == normName)
        }
        if (matchedPeep != null && matchedPeep.id.isNotBlank()) {
            return matchedPeep.id.trim().lowercase()
        }
        return when {
            normHandle.isNotBlank() -> "handle:$normHandle"
            normName.isNotBlank() -> "name:$normName"
            else -> "post:${post.id}"
        }
    }

    fun parseTimestampMillis(raw: String?): Long {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return 0L
        trimmed.toLongOrNull()?.let { return it }
        runCatching { return java.time.Instant.parse(trimmed).toEpochMilli() }
        runCatching {
            val iso = trimmed.replace(" ", "T").let { s ->
                when {
                    s.endsWith("+00") -> "${s.removeSuffix("+00")}+00:00"
                    s.endsWith("Z") || s.contains("+") -> s
                    else -> "${s}Z"
                }
            }
            return java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli()
        }
        return 0L
    }

    fun rankFeedPosts(
        posts: List<UpdatePostEntity>,
        myUserId: String = "",
        myHandle: String = "",
        myName: String = "",
        peeps: List<PeepEntity> = emptyList(),
        followerIds: Set<String> = emptySet(),
        followsPairs: List<Pair<String, String>> = emptyList(),
        followedWaveIds: Set<String> = emptySet(),
        blockedUserIds: Set<String> = emptySet(),
        mutedUserIds: Set<String> = emptySet(),
        likedPostIds: Set<String> = emptySet(),
        commentedPostIds: Set<String> = emptySet(),
        postComments: Map<String, List<PostCommentItem>> = emptyMap(),
        activityNotifications: List<ActivityNotificationItem> = emptyList(),
        localState: LocalFeedRankingState = LocalFeedRankingState(),
        nowMs: Long = System.currentTimeMillis(),
        sessionShuffleSeed: Long = 0L,
        timestampParser: (String?) -> Long = ::parseTimestampMillis
    ): List<UpdatePostEntity> {
        if (posts.isEmpty()) return emptyList()

        val blockedNorm = blockedUserIds.map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        val mutedNorm = mutedUserIds.map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        val excludedAuthors = blockedNorm + mutedNorm

        val activePosts = if (excludedAuthors.isNotEmpty()) {
            posts.filter { post ->
                val admin = post.adminId.trim().lowercase()
                val handle = normalizeHandle(post.authorHandle)
                val name = post.authorName.trim().lowercase()
                admin !in excludedAuthors &&
                    handle !in excludedAuthors &&
                    name !in excludedAuthors &&
                    "handle:$handle" !in excludedAuthors &&
                    "name:$name" !in excludedAuthors
            }
        } else {
            posts
        }
        if (activePosts.isEmpty()) return emptyList()

        val myIdNorm = myUserId.trim().lowercase()
        val myHandleNorm = normalizeHandle(myHandle)
        val myNameNorm = myName.trim().lowercase()

        val peepsByHandle = mutableMapOf<String, PeepEntity>()
        val peepsByName = mutableMapOf<String, PeepEntity>()
        val peepsById = mutableMapOf<String, PeepEntity>()
        for (p in peeps) {
            val pid = p.id.trim().lowercase()
            if (pid.isNotBlank()) peepsById[pid] = p
            val h = normalizeHandle(p.handle)
            if (h.isNotBlank()) peepsByHandle[h] = p
            val n = p.name.trim().lowercase()
            if (n.isNotBlank()) peepsByName[n] = p
        }

        val myFollowingIds = mutableSetOf<String>()
        val myFollowerIds = mutableSetOf<String>()
        followerIds.map { it.trim().lowercase() }.filter { it.isNotBlank() }.forEach {
            myFollowerIds.add(it)
        }
        peeps.filter { it.isAdded }.mapNotNull { it.id.trim().lowercase().takeIf { id -> id.isNotBlank() } }.forEach {
            myFollowingIds.add(it)
        }
        if (myIdNorm.isNotBlank()) {
            for ((fIdRaw, fgIdRaw) in followsPairs) {
                val fId = fIdRaw.trim().lowercase()
                val fgId = fgIdRaw.trim().lowercase()
                if (fId == myIdNorm && fgId.isNotBlank()) {
                    myFollowingIds.add(fgId)
                }
                if (fgId == myIdNorm && fId.isNotBlank()) {
                    myFollowerIds.add(fId)
                }
            }
        }

        val friendsOfFriendsIds = mutableSetOf<String>()
        for ((fIdRaw, fgIdRaw) in followsPairs) {
            val fId = fIdRaw.trim().lowercase()
            val fgId = fgIdRaw.trim().lowercase()
            if (fId in myFollowingIds && fgId.isNotBlank() && fgId != myIdNorm && fgId !in myFollowingIds) {
                friendsOfFriendsIds.add(fgId)
            }
        }

        val hasNoSocialGraph = myFollowingIds.isEmpty() && myFollowerIds.isEmpty() && followedWaveIds.isEmpty()
        val effectiveShuffleSeed = ((localState.refreshCounter.toLong() + 1L) * 1000003L) xor sessionShuffleSeed

        fun isSelf(post: UpdatePostEntity): Boolean {
            val adminNorm = post.adminId.trim().lowercase()
            val pHandle = normalizeHandle(post.authorHandle)
            val pName = post.authorName.trim().lowercase()
            return (myIdNorm.isNotBlank() && adminNorm == myIdNorm) ||
                (myHandleNorm.isNotBlank() && pHandle == myHandleNorm) ||
                (myNameNorm.isNotBlank() && pName == myNameNorm)
        }

        fun resolveAuthorIdAndKey(post: UpdatePostEntity): Pair<String, String> {
            val adminNorm = post.adminId.trim().lowercase()
            val pHandle = normalizeHandle(post.authorHandle)
            val pName = post.authorName.trim().lowercase()
            val matchedPeep = (if (adminNorm.isNotBlank()) peepsById[adminNorm] else null)
                ?: (if (pHandle.isNotBlank()) peepsByHandle[pHandle] else null)
                ?: (if (pName.isNotBlank()) peepsByName[pName] else null)
            val resolvedId = adminNorm.ifBlank { matchedPeep?.id?.trim()?.lowercase().orEmpty() }
            val resolvedKey = resolvedId.ifBlank {
                when {
                    pHandle.isNotBlank() -> "handle:$pHandle"
                    pName.isNotBlank() -> "name:$pName"
                    else -> "post:${post.id}"
                }
            }
            return resolvedId to resolvedKey
        }

        val myPostIds = posts.filter(::isSelf).map { it.id }.toSet()

        // Derive per-author interaction sets from both in-memory app data and local storage
        val likedPostsByAuthor = mutableMapOf<String, MutableSet<String>>()
        val commentsByMePerAuthor = mutableMapOf<String, MutableSet<String>>()
        val incomingInteractors = localState.authorsWhoInteractedWithMe.map { it.lowercase() }.toMutableSet()

        for ((ak, postSet) in localState.likedPostIdsByAuthor) {
            likedPostsByAuthor.getOrPut(ak.lowercase()) { mutableSetOf() }.addAll(postSet)
        }
        for ((ak, commentSet) in localState.commentedIdsByAuthor) {
            commentsByMePerAuthor.getOrPut(ak.lowercase()) { mutableSetOf() }.addAll(commentSet)
        }

        for (post in posts) {
            val (_, ak) = resolveAuthorIdAndKey(post)
            if (post.isLiked || post.id in likedPostIds) {
                likedPostsByAuthor.getOrPut(ak) { mutableSetOf() }.add(post.id)
            }
            val commentsOnPost = postComments[post.id].orEmpty()
            val myComments = commentsOnPost.filter { c ->
                val cUid = c.userId.trim().lowercase()
                val cHandle = normalizeHandle(c.authorHandle)
                val cName = c.authorName.trim().lowercase()
                (myIdNorm.isNotBlank() && cUid == myIdNorm) ||
                    (myHandleNorm.isNotBlank() && cHandle == myHandleNorm) ||
                    (myNameNorm.isNotBlank() && cName == myNameNorm)
            }
            if (myComments.isNotEmpty()) {
                val set = commentsByMePerAuthor.getOrPut(ak) { mutableSetOf() }
                myComments.forEach { set.add(it.id.ifBlank { "${post.id}_${it.createdAt}" }) }
            } else if (post.isCommented || post.id in commentedPostIds) {
                commentsByMePerAuthor.getOrPut(ak) { mutableSetOf() }.add(post.id)
            }

            if (post.id in myPostIds) {
                for (c in commentsOnPost) {
                    val cUid = c.userId.trim().lowercase()
                    val cHandle = normalizeHandle(c.authorHandle)
                    val cName = c.authorName.trim().lowercase()
                    val isMine = (myIdNorm.isNotBlank() && cUid == myIdNorm) ||
                        (myHandleNorm.isNotBlank() && cHandle == myHandleNorm) ||
                        (myNameNorm.isNotBlank() && cName == myNameNorm)
                    if (!isMine) {
                        if (cUid.isNotBlank()) incomingInteractors.add(cUid)
                        if (cHandle.isNotBlank()) incomingInteractors.add("handle:$cHandle")
                        if (cName.isNotBlank()) incomingInteractors.add("name:$cName")
                    }
                }
            }
        }

        for (notif in activityNotifications) {
            val looksLikeInteractionOnMyPost = notif.type == ActivityNotificationType.POST_COMMENT ||
                notif.titleText.contains("like", ignoreCase = true) ||
                notif.previewText.contains("liked your post", ignoreCase = true) ||
                notif.previewText.contains("commented", ignoreCase = true)
            if (looksLikeInteractionOnMyPost) {
                val aid = notif.actorId.trim().lowercase()
                val aHandle = normalizeHandle(notif.actorHandle)
                val aName = notif.actorName.trim().lowercase()
                if (aid.isNotBlank() && aid != myIdNorm) incomingInteractors.add(aid)
                if (aHandle.isNotBlank() && aHandle != myHandleNorm) incomingInteractors.add("handle:$aHandle")
                if (aName.isNotBlank() && aName != myNameNorm) incomingInteractors.add("name:$aName")
            }
        }

        // Score every post and filter out 24h-hidden authors (never hide own posts)
        val scoredPosts = mutableListOf<ScoredPost>()
        for (post in activePosts.distinctBy { it.effectiveOriginalId() }) {
            val (authorId, authorKey) = resolveAuthorIdAndKey(post)
            val selfPost = isSelf(post)
            val hiddenUntil = localState.hiddenUntilByAuthor[authorKey] ?: 0L
            if (!selfPost && hiddenUntil > nowMs) {
                continue
            }

            val matchedPeep = (if (authorId.isNotBlank()) peepsById[authorId] else null)
                ?: peepsByHandle[normalizeHandle(post.authorHandle)]
                ?: peepsByName[post.authorName.trim().lowercase()]

            val iFollowThem = !selfPost && (
                (authorId.isNotBlank() && authorId in myFollowingIds) ||
                    (matchedPeep?.isAdded == true)
                )
            val isFollowedWave = post.channelId.isNotBlank() && post.channelId in followedWaveIds
            val theyFollowMe = !selfPost && (authorId.isNotBlank() && authorId in myFollowerIds)
            val isMutual = iFollowThem && theyFollowMe
            val isFoF = !selfPost && !iFollowThem && !isFollowedWave && authorId.isNotBlank() && authorId in friendsOfFriendsIds

            // 1. Follow Score (non-negative so non-followed discovery posts can mix in cleanly)
            val followScore = when {
                isMutual -> 75
                isFollowedWave -> 70
                iFollowThem -> 60
                theyFollowMe -> 30
                selfPost -> 60
                isFoF -> 10
                else -> 0
            }

            // 2. Interaction Score (Likes, Comments, Dwell Time / Time Spent learning like Facebook/Instagram)
            val likesGivenCount = likedPostsByAuthor[authorKey]?.size ?: 0
            val commentsGivenCount = commentsByMePerAuthor[authorKey]?.size ?: 0
            val pHandle = normalizeHandle(post.authorHandle)
            val pName = post.authorName.trim().lowercase()
            val theyInteractedWithMe = !selfPost && (
                authorKey in incomingInteractors ||
                    (authorId.isNotBlank() && authorId in incomingInteractors) ||
                    (pHandle.isNotBlank() && "handle:$pHandle" in incomingInteractors) ||
                    (pName.isNotBlank() && "name:$pName" in incomingInteractors)
                )
            val likeScore = (likesGivenCount * 10).coerceAtMost(50)
            val commentScore = (commentsGivenCount * 20).coerceAtMost(60)
            val incomingScore = if (theyInteractedWithMe) 20 else 0

            // Learn from time spent (dwell time) on this author's content
            val dwellMs = localState.dwellTimeMsByAuthor[authorKey] ?: 0L
            val dwellCount = localState.dwellCountByAuthor[authorKey] ?: 0
            val dwellSeconds = (dwellMs / 1000L).coerceAtMost(300L)
            val dwellScore = ((dwellSeconds / 3L) * 5 + dwellCount * 4).toInt().coerceAtMost(60)
            val highDwellBonus = if (post.id in localState.highDwellPostIds) 15 else 0

            val interactionScore = likeScore + commentScore + incomingScore + dwellScore + highDwellBonus

            // 2b. Learned Content/Topic & Media-Type Affinity (persisted across restarts)
            val postTokens = FeedRankingStorage.extractInterestTokens(post.contentText)
            val topicAffinityScore = if (localState.interestTokens.isNotEmpty() && postTokens.isNotEmpty()) {
                postTokens.sumOf { t -> localState.interestTokens[t] ?: 0 }.coerceAtMost(30)
            } else 0
            val hasVideoMedia = post.mediaType.equals("VIDEO", ignoreCase = true) ||
                post.mediaUrl?.contains(".mp4", ignoreCase = true) == true ||
                post.mediaUrl?.contains("megachat_videos", ignoreCase = true) == true
            val hasPhotoMedia = !hasVideoMedia && (
                post.mediaType.equals("IMAGE", ignoreCase = true) ||
                    post.mediaType.equals("CAROUSEL", ignoreCase = true) ||
                    post.imageResName.isNotBlank() ||
                    !post.mediaUrl.isNullOrBlank()
                )
            val mediaAffinityScore = when {
                hasVideoMedia && localState.videoDwellCount > localState.photoDwellCount + 2 -> 10
                hasPhotoMedia && localState.photoDwellCount > localState.videoDwellCount + 2 -> 8
                else -> 0
            }

            // 3. Recency Score (newest first across feed while preserving equal-age test ties)
            val effectiveTs = post.repostedAt.ifBlank { post.createdAt }
            val createdMs = timestampParser(effectiveTs)
            val ageMs = if (createdMs > 0L) (nowMs - createdMs).coerceAtLeast(0L) else Long.MAX_VALUE
            val recencyScore = when {
                ageMs < 5L * 60L * 1000L -> 450
                ageMs < 15L * 60L * 1000L -> 360
                ageMs < 30L * 60L * 1000L -> 300
                ageMs < 60L * 60L * 1000L -> 250
                ageMs < 3L * 60L * 60L * 1000L -> 180
                ageMs < 6L * 60L * 60L * 1000L -> 130
                ageMs < 12L * 60L * 60L * 1000L -> 85
                ageMs < 24L * 60L * 60L * 1000L -> 50
                ageMs < 3L * 24L * 60L * 60L * 1000L -> 20
                else -> 0
            }

            // 24h High likes + comments + views boost:
            val trending24hBoost = if (ageMs < 24L * 60L * 60L * 1000L) {
                (post.likesCount * 3) + (post.commentsCount * 5)
            } else {
                0
            }

            // 4. Skip Penalty
            var skipPenalty = 0
            if (post.id in localState.skippedPostIds) {
                skipPenalty -= 30
            }
            val skipStreak = localState.consecutiveSkipStreakByAuthor[authorKey] ?: 0
            if (skipStreak >= 3) {
                skipPenalty -= 80
            }

            // 5. Already liked / commented post demotion (exempt fresh repost pointers so new reposts stay at top)
            val isFreshRepostPointer = post.isRepostPointer() && ageMs < 60L * 60L * 1000L
            val alreadyInteracted = !isFreshRepostPointer && (
                post.isLiked ||
                    post.effectiveOriginalId() in likedPostIds ||
                    post.isCommented ||
                    post.effectiveOriginalId() in commentedPostIds
                )
            val alreadyInteractedPenalty = if (alreadyInteracted) -120 else 0

            // 6. Keep brand-new self-published posts & own reposts (< 5 min) right at the top
            val isOwnFreshRepost = post.isRepostPointer() &&
                (post.repostedByUserId.trim().lowercase() == myIdNorm ||
                    post.repostedByUserId == "self_user") &&
                ageMs < 5L * 60L * 1000L
            val brandNewSelfBoost = if ((selfPost || isOwnFreshRepost) && ageMs < 5L * 60L * 1000L) 250 else 0

            // 7. Seen & Refresh Rotation: On refresh, restart, or no-follower discovery, rotate and surface varied posts
            val isSeen = post.id in localState.seenPostIds || post.effectiveOriginalId() in localState.seenPostIds
            val seenPenalty = if (isSeen && !selfPost) -500 else 0
            val unseenBoost = if (!isSeen) 40 else 0
            val cycle = localState.refreshCounter
            val shuffleKey = stablePostShuffleValue(post.id, effectiveShuffleSeed, 10_000)
            val refreshRotation = when {
                hasNoSocialGraph -> stablePostShuffleValue(post.id, effectiveShuffleSeed, 420)
                cycle > 0 || sessionShuffleSeed != 0L -> stablePostShuffleValue(post.id, effectiveShuffleSeed, 280)
                else -> 0
            }

            val trendingScore = (post.likesCount * 3) + (post.commentsCount * 5) + recencyScore
            val baseTotalScore = followScore + interactionScore + trending24hBoost + topicAffinityScore + mediaAffinityScore +
                recencyScore + skipPenalty + alreadyInteractedPenalty + brandNewSelfBoost +
                seenPenalty + unseenBoost + refreshRotation
            val authorPeep = peepsById[post.adminId.trim().lowercase()]
                ?: peepsByHandle[normalizeHandle(post.authorHandle)]
                ?: peepsByName[post.authorName.trim().lowercase()]
            val isAuthorPremium = (authorPeep != null && com.example.ui.theme.MegaPremiumHelper.isPremium(authorPeep)) ||
                (authorPeep == null && post.isVerified)
            val totalScore = if (isAuthorPremium && baseTotalScore > 0) {
                (baseTotalScore * 1.5).toInt()
            } else {
                baseTotalScore
            }

            scoredPosts.add(
                ScoredPost(
                    post = post,
                    authorKey = authorKey,
                    isSelfPost = selfPost,
                    iFollowThem = iFollowThem,
                    theyFollowMe = theyFollowMe,
                    isFriendOfFriend = isFoF,
                    followScore = followScore,
                    interactionScore = interactionScore,
                    recencyScore = recencyScore,
                    skipPenalty = skipPenalty,
                    alreadyInteractedWithPost = alreadyInteracted,
                    trendingScore = trendingScore,
                    totalScore = totalScore,
                    createdAtMs = createdMs,
                    shuffleSortKey = shuffleKey
                )
            )
        }

        // Filter out seen posts first. If all (or nearly all) available posts were shown, reshuffle the pool!
        val unseenScored = scoredPosts.filter {
            it.post.id !in localState.seenPostIds && it.post.effectiveOriginalId() !in localState.seenPostIds
        }
        val seenScored = scoredPosts.filter {
            it.post.id in localState.seenPostIds || it.post.effectiveOriginalId() in localState.seenPostIds
        }.sortedWith(
            compareByDescending<ScoredPost> { it.shuffleSortKey + (it.trendingScore / 4) }
                .thenByDescending { it.createdAtMs }
        )

        val cycle = localState.refreshCounter
        val allAvailableShown = unseenScored.isEmpty() || (unseenScored.size == 1 && scoredPosts.size > 3)
        val shouldReshuffle = allAvailableShown || hasNoSocialGraph || cycle > 0

        val targetScored = when {
            allAvailableShown -> {
                val reshuffleSeed = effectiveShuffleSeed xor 0x517cc1b727220a95L
                scoredPosts.map { sp ->
                    val reshuffleBoost = stablePostShuffleValue(sp.post.id, reshuffleSeed, 2400)
                    val lightAffinity = (sp.followScore / 2) + if (sp.isSelfPost && sp.recencyScore >= 450) 500 else 0
                    sp.copy(
                        totalScore = reshuffleBoost + lightAffinity,
                        shuffleSortKey = reshuffleBoost
                    )
                }
            }
            unseenScored.isNotEmpty() -> unseenScored
            else -> scoredPosts
        }

        // Partition: un-interacted posts stay above already-liked/commented posts (unless reshuffling all seen)
        val fresh = if (allAvailableShown) targetScored else targetScored.filterNot { it.alreadyInteractedWithPost }
        val alreadyInteracted = if (allAvailableShown) {
            emptyList()
        } else {
            targetScored.filter { it.alreadyInteractedWithPost }
                .sortedWith(compareByDescending<ScoredPost> { it.totalScore }.thenByDescending { it.createdAtMs })
        }

        val mixedFresh = build702010Mix(
            candidates = fresh,
            useShuffleOrder = allAvailableShown || (hasNoSocialGraph && shouldReshuffle)
        )
        val orderedFresh = enforceNoConsecutivePerAuthor(mixedFresh)
        val orderedInteracted = enforceNoConsecutivePerAuthor(
            ordered = alreadyInteracted,
            initialPrevAuthor = orderedFresh.lastOrNull()?.authorKey,
            initialSecondPrevAuthor = if (orderedFresh.size >= 2) orderedFresh[orderedFresh.size - 2].authorKey else null
        )

        val freshPosts = (orderedFresh + orderedInteracted).map { it.post }
        val olderPopularPosts = if (!allAvailableShown && unseenScored.isNotEmpty() && seenScored.isNotEmpty()) {
            val freshIds = freshPosts.map { it.id }.toSet()
            seenScored.filter { it.post.id !in freshIds }.map { it.post }
        } else {
            emptyList()
        }

        // Never show posts of same user following each other back-to-back
        return (freshPosts + olderPopularPosts).distinctBy { it.effectiveOriginalId() }
    }

    private fun build702010Mix(
        candidates: List<ScoredPost>,
        useShuffleOrder: Boolean = false
    ): List<ScoredPost> {
        if (candidates.size <= 1) return candidates

        // 1 in every 10 discovery mix (10% discovery slot for normal users, higher mix when no followers / reshuffling)
        val discoveryTarget = if (candidates.size >= 3) {
            if (useShuffleOrder) {
                ceil(candidates.size * 0.50).toInt().coerceAtLeast(1)
            } else {
                ceil(candidates.size * 0.10).toInt().coerceAtLeast(1)
            }
        } else {
            0
        }
        val discoveryQueue = if (discoveryTarget > 0) {
            candidates.filter {
                !it.iFollowThem &&
                    !it.isSelfPost &&
                    !it.theyFollowMe &&
                    it.interactionScore < 20
            }
                .sortedWith(
                    if (useShuffleOrder) {
                        compareByDescending<ScoredPost> { it.totalScore }
                            .thenByDescending { it.shuffleSortKey }
                            .thenByDescending { it.createdAtMs }
                    } else {
                        compareByDescending<ScoredPost> { it.trendingScore }
                            .thenByDescending { it.totalScore }
                            .thenByDescending { it.createdAtMs }
                    }
                )
                .take(discoveryTarget)
                .toMutableList()
        } else {
            mutableListOf()
        }
        val discoveryIds = discoveryQueue.map { it.post.id }.toSet()

        val highQueue = candidates.filter {
            it.post.id !in discoveryIds &&
                (it.isSelfPost || it.iFollowThem || it.theyFollowMe || it.interactionScore >= 20)
        }.sortedWith(
            compareByDescending<ScoredPost> { it.totalScore }
                .thenByDescending { it.createdAtMs }
        ).toMutableList()

        val mediumFoFQueue = candidates.filter {
            it.post.id !in discoveryIds &&
                !(it.isSelfPost || it.iFollowThem || it.theyFollowMe || it.interactionScore >= 20) &&
                it.isFriendOfFriend
        }.sortedWith(
            compareByDescending<ScoredPost> { it.totalScore }
                .thenByDescending { it.createdAtMs }
        ).toMutableList()

        val pureStrangerQueue = candidates.filter {
            it.post.id !in discoveryIds &&
                !(it.isSelfPost || it.iFollowThem || it.theyFollowMe || it.interactionScore >= 20) &&
                !it.isFriendOfFriend
        }.sortedWith(
            compareByDescending<ScoredPost> { it.totalScore }
                .thenByDescending { it.createdAtMs }
        ).toMutableList()

        // 70/20/10 pattern with medium FoF at index 3 and discovery at index 6:
        val pattern = listOf(
            FeedTier.HIGH,
            FeedTier.HIGH,
            FeedTier.HIGH,
            FeedTier.MEDIUM,
            FeedTier.HIGH,
            FeedTier.HIGH,
            FeedTier.DISCOVERY,
            FeedTier.HIGH,
            FeedTier.MEDIUM,
            FeedTier.HIGH
        )

        val result = ArrayList<ScoredPost>(candidates.size)
        var step = 0
        while (highQueue.isNotEmpty() || mediumFoFQueue.isNotEmpty() || discoveryQueue.isNotEmpty() || pureStrangerQueue.isNotEmpty()) {
            val desiredTier = pattern[step % pattern.size]
            step++
            val picked = when (desiredTier) {
                FeedTier.HIGH -> when {
                    highQueue.isNotEmpty() -> highQueue.removeAt(0)
                    mediumFoFQueue.isNotEmpty() -> mediumFoFQueue.removeAt(0)
                    discoveryQueue.isNotEmpty() -> discoveryQueue.removeAt(0)
                    else -> pureStrangerQueue.removeAt(0)
                }
                FeedTier.MEDIUM -> when {
                    mediumFoFQueue.isNotEmpty() -> mediumFoFQueue.removeAt(0)
                    highQueue.isNotEmpty() -> highQueue.removeAt(0)
                    discoveryQueue.isNotEmpty() -> discoveryQueue.removeAt(0)
                    else -> pureStrangerQueue.removeAt(0)
                }
                FeedTier.DISCOVERY -> when {
                    discoveryQueue.isNotEmpty() -> discoveryQueue.removeAt(0)
                    pureStrangerQueue.isNotEmpty() -> pureStrangerQueue.removeAt(0)
                    mediumFoFQueue.isNotEmpty() -> mediumFoFQueue.removeAt(0)
                    else -> highQueue.removeAt(0)
                }
            }
            result.add(picked)
        }
        return result
    }

    private fun enforceNoConsecutivePerAuthor(
        ordered: List<ScoredPost>,
        initialPrevAuthor: String? = null,
        initialSecondPrevAuthor: String? = null
    ): List<ScoredPost> {
        if (ordered.isEmpty()) return ordered
        if (ordered.size == 1) return ordered
        val remaining = ordered.toMutableList()
        val result = ArrayList<ScoredPost>(ordered.size)
        while (remaining.isNotEmpty()) {
            val lastAuthor = result.lastOrNull()?.authorKey ?: initialPrevAuthor
            val secondLastAuthor = when {
                result.size >= 2 -> result[result.size - 2].authorKey
                result.size == 1 -> initialPrevAuthor
                else -> initialSecondPrevAuthor
            }
            val countsByAuthor = remaining.groupingBy { it.authorKey }.eachCount()
            val nonLastCandidates = if (lastAuthor != null) {
                remaining.withIndex().filter { it.value.authorKey != lastAuthor }
            } else {
                remaining.withIndex().toList()
            }

            val pickIdx = if (nonLastCandidates.isNotEmpty()) {
                // Mathematical Pigeonhole Guarantee:
                // If any eligible author X (!= lastAuthor) has count(X) > remaining.size / 2,
                // we MUST place X now to avoid forcing consecutive X's later.
                val mustPlaceAuthor = nonLastCandidates
                    .maxByOrNull { countsByAuthor[it.value.authorKey] ?: 0 }
                val mustCount = mustPlaceAuthor?.let { countsByAuthor[it.value.authorKey] ?: 0 } ?: 0
                if (mustCount * 2 > remaining.size) {
                    mustPlaceAuthor!!.index
                } else {
                    nonLastCandidates.first().index
                }
            } else {
                // Only same author left in remaining
                val isStrictlyBlocked = lastAuthor != null && secondLastAuthor != null && lastAuthor == secondLastAuthor
                if (isStrictlyBlocked) 0 else 0
            }
            result.add(remaining.removeAt(pickIdx))
        }
        return result
    }

    fun enforceNoConsecutiveAuthors(
        posts: List<UpdatePostEntity>,
        peeps: List<PeepEntity> = emptyList()
    ): List<UpdatePostEntity> {
        if (posts.size <= 1) return posts
        val remaining = posts.toMutableList()
        val result = ArrayList<UpdatePostEntity>(posts.size)
        while (remaining.isNotEmpty()) {
            val lastKey = result.lastOrNull()?.let { resolveAuthorKey(it, peeps) }
            val keys = remaining.map { resolveAuthorKey(it, peeps) }
            val countsByKey = keys.groupingBy { it }.eachCount()
            val nonLastIndices = if (lastKey != null) {
                keys.withIndex().filter { it.value != lastKey }
            } else {
                keys.withIndex().toList()
            }
            val pickIdx = if (nonLastIndices.isNotEmpty()) {
                val mustPlace = nonLastIndices.maxByOrNull { countsByKey[it.value] ?: 0 }
                val mustCount = mustPlace?.let { countsByKey[it.value] ?: 0 } ?: 0
                if (mustCount * 2 > remaining.size) {
                    mustPlace!!.index
                } else {
                    nonLastIndices.first().index
                }
            } else {
                0
            }
            result.add(remaining.removeAt(pickIdx))
        }
        return result
    }
}
