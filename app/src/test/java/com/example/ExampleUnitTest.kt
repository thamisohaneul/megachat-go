package com.example

import com.example.network.SupabaseClient
import com.example.ui.screens.formatStoryTime
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.TimeZone
import org.junit.Assert.*
import org.junit.Test

/**
 * Local JVM unit tests.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun formatStoryTime_convertsTimestamptzToViewerLocalTime() {
    val originalTz = TimeZone.getDefault()
    try {
      val todayUtc = LocalDate.now(ZoneOffset.UTC).toString()
      val utcPostgresTs = "$todayUtc 12:41:00+00"
      val utcIsoTs = "${todayUtc}T12:41:00.123456+00:00"
      val shortTimeOffset = "12:41+00"

      // Botswana viewer (UTC+2) sees 14:41
      TimeZone.setDefault(TimeZone.getTimeZone("Africa/Gaborone"))
      assertEquals("Today • 14:41", formatStoryTime(utcPostgresTs))
      assertEquals("Today • 14:41", formatStoryTime(utcIsoTs))
      assertEquals("Today • 14:41", formatStoryTime(shortTimeOffset))
      assertFalse(formatStoryTime(shortTimeOffset).contains("+00"))
      assertTrue(SupabaseClient.formatSupabasePostTime(utcPostgresTs).endsWith("14:41"))

      // London viewer (UTC+0) sees 12:41 (during winter UTC+0)
      TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
      assertEquals("Today • 12:41", formatStoryTime(utcPostgresTs))
      assertEquals("Today • 12:41", formatStoryTime(utcIsoTs))
      assertEquals("Today • 12:41", formatStoryTime(shortTimeOffset))
      assertTrue(SupabaseClient.formatSupabasePostTime(utcPostgresTs).endsWith("12:41"))
    } finally {
      TimeZone.setDefault(originalTz)
    }
  }

  @Test
  fun messagesGrouping_takesLatestMessagePerPeerAndPaginatesBy20() {
    val myId = "11111111-1111-1111-1111-111111111111"
    val jsonBuilder = StringBuilder("[")
    // Create 25 peers, peer 0 has 2 messages (older and newer), peer 1 has a deleted newer message
    for (i in 0 until 25) {
      val peerId = String.format("22222222-2222-2222-2222-%012d", i)
      val minute = String.format("%02d", i)
      if (i > 0) jsonBuilder.append(",")
      jsonBuilder.append(
        """{"id":"msg-$i-a","sender_id":"$myId","receiver_id":"$peerId","content":"Msg $i","media_type":"NONE","is_read":true,"is_deleted":false,"created_at":"2026-11-27T10:$minute:00+00:00"}"""
      )
    }
    // Newer message for peer 0
    jsonBuilder.append(
      """,{"id":"msg-0-latest","sender_id":"22222222-2222-2222-2222-000000000000","receiver_id":"$myId","content":"Latest from peer 0","media_type":"NONE","is_read":false,"is_deleted":false,"created_at":"2026-11-27T11:00:00+00:00"}"""
    )
    // Deleted newer message for peer 1 should be ignored
    jsonBuilder.append(
      """,{"id":"msg-1-del","sender_id":"22222222-2222-2222-2222-000000000001","receiver_id":"$myId","content":"Deleted","media_type":"NONE","is_read":false,"is_deleted":true,"created_at":"2026-11-27T11:05:00+00:00"}"""
    )
    jsonBuilder.append("]")

    val parsed = SupabaseClient.safeParseMessagesResponse(jsonBuilder.toString())
    val grouped = SupabaseClient.groupMessagesByPeerLatest(parsed, myId)

    assertEquals(25, grouped.size)
    // Peer 0 should be first with its latest non-deleted message
    assertEquals("22222222-2222-2222-2222-000000000000", grouped.first().first)
    assertEquals("Latest from peer 0", grouped.first().second.content)
    // Peer 1 should keep its non-deleted message, not the deleted one
    val peer1 = grouped.first { it.first == "22222222-2222-2222-2222-000000000001" }
    assertEquals("Msg 1", peer1.second.content)
    // Pagination 20 at a time
    val page0 = grouped.drop(0).take(20)
    val page1 = grouped.drop(20).take(20)
    assertEquals(20, page0.size)
    assertEquals(5, page1.size)
  }

  @Test
  fun storyOrder_sortsAscendingAndGroupsPeepsUnseenFirst() {
    val myId = "my-user-id"
    val nowMs = 1700000000000L
    val oneHourAgo = "2026-11-27T10:00:00Z"
    val twoHoursAgo = "2026-11-27T09:00:00Z"
    val threeHoursAgo = "2026-11-27T08:00:00Z"
    val fourHoursAgo = "2026-11-27T07:00:00Z"
    val futureExpire = "2026-11-28T12:00:00Z"

    // Peep A (Tebogo): posted A1 at 08:00 (seen), A2 at 10:00 (unseen)
    val a1 = com.example.data.StoryEntity(
      id = "a1",
      userId = "user_tebogo",
      userName = "Tebogo",
      userHandle = "tebogo",
      createdAt = threeHoursAgo,
      expiresAt = futureExpire,
      isActive = true,
      isViewed = true
    )
    val a2 = com.example.data.StoryEntity(
      id = "a2",
      userId = "user_tebogo",
      userName = "Tebogo",
      userHandle = "tebogo",
      createdAt = oneHourAgo,
      expiresAt = futureExpire,
      isActive = true,
      isViewed = false
    )

    // Peep B (Bernard): posted B1 at 07:00 (unseen), B2 at 09:00 (unseen)
    val b1 = com.example.data.StoryEntity(
      id = "b1",
      userId = "user_bernard",
      userName = "Bernard",
      userHandle = "bernard",
      createdAt = fourHoursAgo,
      expiresAt = futureExpire,
      isActive = true,
      isViewed = false
    )
    val b2 = com.example.data.StoryEntity(
      id = "b2",
      userId = "user_bernard",
      userName = "Bernard",
      userHandle = "bernard",
      createdAt = twoHoursAgo,
      expiresAt = futureExpire,
      isActive = true,
      isViewed = false
    )

    // Peep C (Mark): posted C1 at 07:30 (all seen)
    val c1 = com.example.data.StoryEntity(
      id = "c1",
      userId = "user_mark",
      userName = "Mark",
      userHandle = "mark",
      createdAt = "2026-11-27T07:30:00Z",
      expiresAt = futureExpire,
      isActive = true,
      isViewed = true
    )

    // Own story: should be excluded from peepStoryGroups
    val ownStory = com.example.data.StoryEntity(
      id = "own1",
      userId = myId,
      userName = "You",
      userHandle = "me",
      createdAt = oneHourAgo,
      expiresAt = futureExpire,
      isActive = true,
      isViewed = false
    )

    // Test sortStoriesAscending: oldest first
    val tebogoAsc = com.example.data.sortStoriesAscending(listOf(a2, a1))
    assertEquals("a1", tebogoAsc[0].id)
    assertEquals("a2", tebogoAsc[1].id)

    // Test groupAndOrderPeepStories
    val allStories = listOf(a2, c1, b2, ownStory, a1, b1)
    val groups = com.example.data.groupAndOrderPeepStories(
      stories = allStories,
      myUserId = myId,
      myHandle = "me",
      myName = "You",
      nowMs = nowMs
    )

    // 3 peep groups (Tebogo, Bernard, Mark). Own story excluded.
    assertEquals(3, groups.size)

    // Unseen peeps come first, ordered by oldest unseen story!
    // Bernard's oldest unseen is b1 at 07:00.
    // Tebogo's oldest unseen is a2 at 10:00.
    // Mark has NO unseen stories (all seen), so Mark is last.
    // Therefore order must be: Bernard (07:00) -> Tebogo (10:00) -> Mark (seen)
    assertEquals("user_bernard", groups[0].first().userId)
    assertEquals("user_tebogo", groups[1].first().userId)
    assertEquals("user_mark", groups[2].first().userId)

    // Each peep's stories MUST be in ASC order (oldest first, so tap opens first story)
    assertEquals("b1", groups[0][0].id)
    assertEquals("b2", groups[0][1].id)
    assertEquals("a1", groups[1][0].id)
    assertEquals("a2", groups[1][1].id)
    assertEquals("c1", groups[2][0].id)

    // Check ring status:
    // Bernard: has unviewed -> true (Spectrum)
    assertTrue(groups[0].any { !it.isViewed })
    // Tebogo: has unviewed -> true (Spectrum)
    assertTrue(groups[1].any { !it.isViewed })
    // Mark: all seen -> false (Grey)
    assertFalse(groups[2].any { !it.isViewed })
  }

  @Test
  fun storyWallpaperAndTextPositionCodec_preserveColorHexAndCoordinates() {
    assertEquals(
      "#22C55E",
      com.example.ui.components.StoryTextWallpapers.resolveColorHex("wallpaper_green")
    )
    assertEquals(
      "#22C55E",
      com.example.ui.components.StoryTextWallpapers.resolveColorHex("#22c55e")
    )
    assertEquals(
      "wallpaper_green",
      com.example.ui.components.StoryTextWallpapers.findById("#22C55E").id
    )

    val encoded = com.example.ui.components.StoryTextPositionCodec.encode(
      stickersData = "s1|🔥|500|250",
      textX = 0.25f,
      textY = 0.72f
    )
    val decoded = com.example.ui.components.StoryTextPositionCodec.decode(encoded)
    assertNotNull(decoded)
    assertEquals(0.25f, decoded!!.first, 0.001f)
    assertEquals(0.72f, decoded.second, 0.001f)
    assertEquals("s1|🔥|500|250", com.example.ui.components.StoryTextPositionCodec.strip(encoded))

    com.example.ui.components.StoryPublishExtras.set(
      excludedPeepIds = listOf("peep_1", "peep_2"),
      wallpaperColorHex = "#22C55E",
      textXNorm = 0.35f,
      textYNorm = 0.65f
    )
    val consumed = com.example.ui.components.StoryPublishExtras.consume()
    assertNotNull(consumed)
    assertEquals(listOf("peep_1", "peep_2"), consumed!!.excludedPeepIds)
    assertEquals("#22C55E", consumed.wallpaperColorHex)
    assertEquals(0.35f, consumed.textXNorm, 0.001f)
    assertEquals(0.65f, consumed.textYNorm, 0.001f)
    assertNull(com.example.ui.components.StoryPublishExtras.consume())
  }
}
