package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActivityNotificationItem
import com.example.data.ActivityNotificationType
import com.example.data.FeedRankingEngine
import com.example.data.FeedRankingStorage
import com.example.data.LocalFeedRankingState
import com.example.data.PeepEntity
import com.example.data.PostCommentItem
import com.example.data.UpdatePostEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FeedRankingEngineTest {

    private lateinit var context: Context
    private val myId = "user_me"
    private val nowMs = 1_750_000_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        FeedRankingStorage.clearState(context, myId)
    }

    private fun post(
        id: String,
        authorId: String,
        authorName: String = "Author $authorId",
        authorHandle: String = "@$authorId",
        ageMs: Long = 10L * 60L * 1000L,
        likesCount: Int = 0,
        commentsCount: Int = 0,
        isLiked: Boolean = false,
        isCommented: Boolean = false
    ): UpdatePostEntity = UpdatePostEntity(
        id = id,
        adminId = authorId,
        authorName = authorName,
        authorHandle = authorHandle,
        contentText = "Post $id by $authorName",
        createdAt = (nowMs - ageMs).toString(),
        likesCount = likesCount,
        commentsCount = commentsCount,
        isLiked = isLiked,
        isCommented = isCommented
    )

    @Test
    fun `follow score ranks mutual above following above follower above non-follow`() {
        val followsPairs = listOf(
            myId to "u_mutual",
            "u_mutual" to myId,
            myId to "u_following",
            "u_follower" to myId
        )

        val posts = listOf(
            post("p_stranger", "u_stranger"),
            post("p_follower", "u_follower"),
            post("p_following", "u_following"),
            post("p_mutual", "u_mutual")
        )

        val ranked = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            followsPairs = followsPairs,
            nowMs = nowMs
        )

        assertEquals(
            listOf("p_mutual", "p_following", "p_follower", "p_stranger"),
            ranked.map { it.id }
        )
    }

    @Test
    fun `interaction score caps likes at 50 comments at 60 and rewards incoming interactions by 20`() {
        // u_comments: 3 comments (+60) -> beats u_likes: 10 likes (capped at +50)
        // u_incoming: interacted with my post (+20) -> beats u_none (0, plus -20 never interacted penalty)
        val myPost = post("p_mine", myId, authorName = "Me", authorHandle = "@me", ageMs = 20L * 60L * 60L * 1000L)
        val localState = LocalFeedRankingState(
            likedPostIdsByAuthor = mapOf(
                "u_likes" to (1..10).map { "old_l_$it" }.toSet()
            ),
            commentedIdsByAuthor = mapOf(
                "u_comments" to (1..5).map { "old_c_$it" }.toSet()
            )
        )

        val postComments = mapOf(
            myPost.id to listOf(
                PostCommentItem(
                    id = "c_incoming_1",
                    postId = myPost.id,
                    authorName = "Incoming User",
                    authorHandle = "@u_incoming",
                    authorAvatarResName = "",
                    text = "Love this!",
                    userId = "u_incoming"
                )
            )
        )

        val posts = listOf(
            post("p_none", "u_none"),
            post("p_incoming", "u_incoming"),
            post("p_likes", "u_likes"),
            post("p_comments", "u_comments"),
            myPost
        )

        val ranked = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            myHandle = "@me",
            myName = "Me",
            postComments = postComments,
            localState = localState,
            nowMs = nowMs
        )

        val withoutMyPost = ranked.map { it.id }.filterNot { it == myPost.id }
        assertEquals(
            listOf("p_comments", "p_likes", "p_incoming", "p_none"),
            withoutMyPost
        )
    }

    @Test
    fun `recency weights favor under 1h over under 6h over under 24h over older than 3 days`() {
        val posts = listOf(
            post("p_4d", "u_4d", ageMs = 4L * 24L * 60L * 60L * 1000L),
            post("p_12h", "u_12h", ageMs = 12L * 60L * 60L * 1000L),
            post("p_3h", "u_3h", ageMs = 3L * 60L * 60L * 1000L),
            post("p_20m", "u_20m", ageMs = 20L * 60L * 1000L)
        )
        val follows = listOf("u_4d", "u_12h", "u_3h", "u_20m").map { myId to it }

        val ranked = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            followsPairs = follows,
            nowMs = nowMs
        )

        assertEquals(
            listOf("p_20m", "p_3h", "p_12h", "p_4d"),
            ranked.map { it.id }
        )
    }

    @Test
    fun `fast skip penalizes skipped post and 3 consecutive skips hide author locally for 24 hours`() {
        // 1st fast skip: post is marked skipped, streak = 1, author still visible
        FeedRankingStorage.recordPostFastSkip(context, myId, "p_skip_1", "u_spam", nowMs)
        var state = FeedRankingStorage.loadState(context, myId)
        assertTrue("p_skip_1" in state.skippedPostIds)
        assertEquals(1, state.consecutiveSkipStreakByAuthor["u_spam"])
        assertFalse(state.hiddenUntilByAuthor.containsKey("u_spam"))

        // Skipped post ranks below non-skipped post from equally-followed author
        val postsCheck1 = listOf(
            post("p_skip_1", "u_spam"),
            post("p_fresh", "u_spam_2")
        )
        val rankedAfter1Skip = FeedRankingEngine.rankFeedPosts(
            posts = postsCheck1,
            myUserId = myId,
            followsPairs = listOf(myId to "u_spam", myId to "u_spam_2"),
            localState = state,
            nowMs = nowMs
        )
        assertEquals(listOf("p_fresh", "p_skip_1"), rankedAfter1Skip.map { it.id })

        // 2nd and 3rd consecutive fast skips -> author hidden for 24h
        FeedRankingStorage.recordPostFastSkip(context, myId, "p_skip_2", "u_spam", nowMs + 1000L)
        state = FeedRankingStorage.recordPostFastSkip(context, myId, "p_skip_3", "u_spam", nowMs + 2000L)
        assertEquals(3, state.consecutiveSkipStreakByAuthor["u_spam"])
        assertEquals(nowMs + 2000L + FeedRankingStorage.HIDE_DURATION_MS, state.hiddenUntilByAuthor["u_spam"])

        val rankedHidden = FeedRankingEngine.rankFeedPosts(
            posts = listOf(post("p_spam_new", "u_spam"), post("p_fresh", "u_spam_2")),
            myUserId = myId,
            followsPairs = listOf(myId to "u_spam", myId to "u_spam_2"),
            localState = state,
            nowMs = nowMs + 10_000L
        )
        assertEquals(listOf("p_fresh"), rankedHidden.map { it.id })

        // After 24h expires, author reappears
        val rankedAfter24h = FeedRankingEngine.rankFeedPosts(
            posts = listOf(post("p_spam_new", "u_spam"), post("p_fresh", "u_spam_2")),
            myUserId = myId,
            followsPairs = listOf(myId to "u_spam", myId to "u_spam_2"),
            localState = state,
            nowMs = nowMs + 2000L + FeedRankingStorage.HIDE_DURATION_MS + 1L
        )
        assertEquals(listOf("p_fresh", "p_spam_new"), rankedAfter24h.map { it.id })

        // Dwelling / engaging resets streak and clears hide
        state = FeedRankingStorage.recordPostDwellOrEngagement(context, myId, "p_spam_new", "u_spam")
        assertEquals(0, state.consecutiveSkipStreakByAuthor["u_spam"])
        assertFalse(state.hiddenUntilByAuthor.containsKey("u_spam"))
    }

    @Test
    fun `already liked or commented posts move below un-interacted posts and never show same author 3 times in a row`() {
        val follows = listOf(myId to "u_a", myId to "u_b", myId to "u_c")
        val posts = listOf(
            // u_a has 4 fresh posts, u_b and u_c have fresh posts, plus high-engagement already-liked/commented posts
            post("p_liked", "u_a", ageMs = 1L * 60L * 1000L, likesCount = 500, isLiked = true),
            post("p_commented", "u_b", ageMs = 2L * 60L * 1000L, commentsCount = 40, isCommented = true),
            post("p_a1", "u_a", ageMs = 5L * 60L * 1000L),
            post("p_a2", "u_a", ageMs = 6L * 60L * 1000L),
            post("p_a3", "u_a", ageMs = 7L * 60L * 1000L),
            post("p_a4", "u_a", ageMs = 8L * 60L * 1000L),
            post("p_b1", "u_b", ageMs = 30L * 60L * 1000L),
            post("p_c1", "u_c", ageMs = 35L * 60L * 1000L)
        )

        val ranked = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            followsPairs = follows,
            likedPostIds = setOf("p_liked"),
            commentedPostIds = setOf("p_commented"),
            nowMs = nowMs
        )

        val ids = ranked.map { it.id }
        // Already interacted posts must be at the bottom below all 6 fresh posts
        assertTrue(ids.indexOf("p_liked") >= 6)
        assertTrue(ids.indexOf("p_commented") >= 6)

        // Never 3 consecutive posts from the same author
        val authors = ranked.map { it.adminId }
        for (i in 2 until authors.size) {
            assertFalse(
                "3 consecutive posts from ${authors[i]} in $authors",
                authors[i] == authors[i - 1] && authors[i - 1] == authors[i - 2]
            )
        }
    }

    @Test
    fun `final mix reserves 10 percent discovery slot for trending non-followed post and includes friends of friends`() {
        val follows = mutableListOf<Pair<String, String>>()
        val posts = mutableListOf<UpdatePostEntity>()

        // 7 followed authors (High tier)
        for (i in 1..7) {
            val uid = "u_followed_$i"
            follows.add(myId to uid)
            posts.add(post("p_high_$i", uid, ageMs = i * 5L * 60L * 1000L, likesCount = 5))
        }
        // 2 friends of friends (Medium tier)
        follows.add("u_followed_1" to "u_fof_1")
        follows.add("u_followed_2" to "u_fof_2")
        posts.add(post("p_fof_1", "u_fof_1", ageMs = 15L * 60L * 1000L, likesCount = 3))
        posts.add(post("p_fof_2", "u_fof_2", ageMs = 20L * 60L * 1000L, likesCount = 2))

        // 1 trending discovery post from a stranger I do NOT follow
        posts.add(post("p_trending_discovery", "u_stranger_viral", ageMs = 10L * 60L * 1000L, likesCount = 250, commentsCount = 80))

        val ranked = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            followsPairs = follows,
            activityNotifications = listOf(
                ActivityNotificationItem(
                    id = "n1",
                    type = ActivityNotificationType.POST_COMMENT,
                    postId = "p_other",
                    actorName = "Followed 1",
                    actorHandle = "@u_followed_1",
                    actorAvatarResName = "",
                    titleText = "Followed 1 commented",
                    previewText = "Nice!",
                    actorId = "u_followed_1"
                )
            ),
            nowMs = nowMs
        )

        val ids = ranked.map { it.id }
        assertEquals(10, ids.size)
        // High tier leads (70%), FOF in medium slot (index 3), trending discovery included in discovery slot (index 6)
        assertEquals("p_fof_1", ids[3])
        assertEquals("p_trending_discovery", ids[6])
    }

    @Test
    fun `learns from time spent (dwell time) on author content and boosts that author above others`() {
        // User spends 15 seconds reading u_dwell's posts
        FeedRankingStorage.recordPostDwellTime(context, myId, "p_old_dwell", "u_dwell", 15_000L)
        val state = FeedRankingStorage.loadState(context, myId)

        val posts = listOf(
            post("p_no_dwell", "u_no_dwell"),
            post("p_with_dwell", "u_dwell")
        )

        // Both are followed equally
        val follows = listOf(myId to "u_no_dwell", myId to "u_dwell")

        val ranked = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            followsPairs = follows,
            localState = state,
            nowMs = nowMs
        )

        assertEquals(listOf("p_with_dwell", "p_no_dwell"), ranked.map { it.id })
    }

    @Test
    fun `never shows 2 or 3 posts following each other of the same peep when other authors exist`() {
        val follows = listOf(myId to "u_a", myId to "u_b")
        val posts = listOf(
            post("p_a1", "u_a", ageMs = 1L * 60L * 1000L),
            post("p_a2", "u_a", ageMs = 2L * 60L * 1000L),
            post("p_a3", "u_a", ageMs = 3L * 60L * 1000L),
            post("p_b1", "u_b", ageMs = 4L * 60L * 1000L),
            post("p_b2", "u_b", ageMs = 5L * 60L * 1000L),
            post("p_b3", "u_b", ageMs = 6L * 60L * 1000L)
        )

        val ranked = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            followsPairs = follows,
            nowMs = nowMs
        )

        val authors = ranked.map { it.adminId }
        for (i in 1 until authors.size) {
            assertFalse(
                "Never show 2 or 3 posts following each other of same author: found ${authors[i]} at $i and ${authors[i - 1]} at ${i - 1}",
                authors[i] == authors[i - 1]
            )
        }
    }

    @Test
    fun `shows significantly less posts of peeps he does not follow and who do not follow him`() {
        val follows = listOf(myId to "u_followed")
        val posts = listOf(
            post("p_stranger_1", "u_stranger_1"),
            post("p_stranger_2", "u_stranger_2"),
            post("p_followed", "u_followed")
        )

        val ranked = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            followsPairs = follows,
            nowMs = nowMs
        )

        // Followed post is strictly at the top, strangers are pushed down
        assertEquals("p_followed", ranked.first().id)
        assertTrue(ranked.indexOfFirst { it.id == "p_stranger_1" } > 0)
        assertTrue(ranked.indexOfFirst { it.id == "p_stranger_2" } > 0)
    }

    @Test
    fun `refresh and restart surfaces other relevant posts from high-interest authors`() {
        val follows = listOf(myId to "u_fav")
        val stateWithP1Seen = LocalFeedRankingState(
            seenPostIds = setOf("p_fav_1")
        )

        val posts = listOf(
            post("p_fav_1", "u_fav", ageMs = 5L * 60L * 1000L),
            post("p_fav_2", "u_fav", ageMs = 6L * 60L * 1000L)
        )

        val ranked = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            followsPairs = follows,
            localState = stateWithP1Seen,
            nowMs = nowMs
        )

        // Unseen p_fav_2 surfaces before already-seen p_fav_1
        assertEquals("p_fav_2", ranked.first().id)
        assertEquals("p_fav_1", ranked.last().id)
    }

    @Test
    fun `updates refresh rotates different video and discovery posts even when none are liked`() {
        val video1 = post("p_vid_1", "u_creator_1", ageMs = 15L * 60L * 1000L, likesCount = 10)
            .copy(mediaType = "VIDEO", mediaUrl = "https://res.cloudinary.com/demo/video/upload/v1/vid1.mp4")
        val video2 = post("p_vid_2", "u_creator_2", ageMs = 20L * 60L * 1000L, likesCount = 12)
            .copy(mediaType = "VIDEO", mediaUrl = "https://res.cloudinary.com/demo/video/upload/v1/vid2.mp4")
        val discovery1 = post("p_disc_1", "u_stranger_1", ageMs = 25L * 60L * 1000L, likesCount = 50)
        val discovery2 = post("p_disc_2", "u_stranger_2", ageMs = 30L * 60L * 1000L, likesCount = 45)
        val posts = listOf(video1, video2, discovery1, discovery2)

        // Initial load (nothing liked, nothing seen yet)
        val initial = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            followsPairs = emptyList(),
            localState = LocalFeedRankingState(refreshCounter = 0),
            nowMs = nowMs
        )
        val firstDisplayedId = initial.first().id

        // User refreshes WITHOUT liking anything -> currently displayed top post is marked seen
        val refresh1 = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            followsPairs = emptyList(),
            localState = LocalFeedRankingState(
                seenPostIds = setOf(firstDisplayedId),
                refreshCounter = 1
            ),
            nowMs = nowMs
        )
        assertFalse(
            "Top post after refresh must differ even when nothing was liked",
            refresh1.first().id == firstDisplayedId
        )

        // Subsequent refresh once all posts have been seen still rotates order via refreshCounter
        val allIds = posts.map { it.id }.toSet()
        val refresh2 = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            followsPairs = emptyList(),
            localState = LocalFeedRankingState(seenPostIds = allIds, refreshCounter = 2),
            nowMs = nowMs
        )
        val refresh3 = FeedRankingEngine.rankFeedPosts(
            posts = posts,
            myUserId = myId,
            followsPairs = emptyList(),
            localState = LocalFeedRankingState(seenPostIds = allIds, refreshCounter = 5),
            nowMs = nowMs
        )
        assertTrue(refresh2.map { it.id }.toSet() == allIds)
        assertTrue(refresh3.map { it.id }.toSet() == allIds)
        assertFalse(
            "Consecutive refreshes when all seen should rotate post order",
            refresh2.map { it.id } == refresh3.map { it.id }
        )
    }
}
