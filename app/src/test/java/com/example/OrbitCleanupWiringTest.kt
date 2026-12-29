package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.orbit.OrbitApi
import com.example.orbit.OrbitController
import com.example.orbit.OrbitEvent
import com.example.orbit.OrbitHistoryRow
import com.example.orbit.OrbitQueueItem
import com.example.orbit.OrbitRoom
import com.example.orbit.screens.MyOrbitsScreen
import com.example.orbit.screens.OrbitReplayScreen
import com.example.orbit.screens.OrbitSummaryScreen
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xhdpi")
class OrbitCleanupWiringTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val hostId = "00000000-0000-0000-0000-000000000001"
    private val otherUserId = "00000000-0000-0000-0000-000000000002"
    private val json = Json { ignoreUnknownKeys = true }

    private val cleanupCalls = mutableListOf<Pair<String, String>>()
    private val toasts = mutableListOf<String>()

    @Before
    fun setUp() {
        cleanupCalls.clear()
        toasts.clear()
        OrbitApi.cleanupHttpOverride = null
        OrbitApi.fetchRoomOverride = null
        OrbitApi.updateRoomOverride = null
        OrbitApi.insertEventOverride = null
        OrbitApi.fetchMyOrbitsOverride = null
    }

    @After
    fun tearDown() {
        OrbitApi.cleanupHttpOverride = null
        OrbitApi.fetchRoomOverride = null
        OrbitApi.updateRoomOverride = null
        OrbitApi.insertEventOverride = null
        OrbitApi.fetchMyOrbitsOverride = null
    }

    private fun newController(viewerId: String = hostId): OrbitController {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        return OrbitController(
            context = ctx,
            onSendChatInvite = { _, _ -> },
            onToast = { msg -> toasts.add(msg) }
        ).apply {
            updateViewerIdentity(viewerId, "Tester", "")
        }
    }

    @Test
    fun `host delete replay in My Orbits calls cleanup-orbit-media deletes orbit-media removes thumbnail leaves external link untouched and refreshes save_replay false`() {
        val roomId = "room_replay_1"
        val uploadedUrl = "https://oytqbkxndblzhouumiuo.supabase.co/storage/v1/object/public/orbit-media/$hostId/$roomId/1700_photo.jpg"
        val uploadedThumb = "https://oytqbkxndblzhouumiuo.supabase.co/storage/v1/object/public/orbit-media/$hostId/$roomId/1700_photo_thumb.jpg"
        val youtubeUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        val youtubeThumb = "https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg"

        val storageFiles = mutableMapOf(
            "orbit-media/$hostId/$roomId/1700_photo.jpg" to "img-bytes",
            "orbit-media/$hostId/$roomId/1700_photo_thumb.jpg" to "thumb-bytes"
        )
        val queueTable = mutableListOf(
            OrbitQueueItem(
                id = "q_upload_1",
                roomId = roomId,
                url = uploadedUrl,
                source = "image",
                title = "Uploaded photo",
                thumbnailUrl = uploadedThumb,
                position = 0,
                status = "played"
            ),
            OrbitQueueItem(
                id = "q_yt_1",
                roomId = roomId,
                url = youtubeUrl,
                source = "youtube",
                title = "External Track",
                thumbnailUrl = youtubeThumb,
                position = 1,
                status = "played"
            )
        )
        var serverRoom = OrbitRoom(
            id = roomId,
            hostId = hostId,
            type = "open",
            title = "Movie Night",
            status = "ended",
            saveReplay = true,
            endedAt = "2026-12-27T12:00:00Z"
        )

        OrbitApi.fetchMyOrbitsOverride = {
            Result.success(
                listOf(
                    OrbitHistoryRow(
                        room = serverRoom,
                        participantCount = 3,
                        mediaCount = queueTable.size,
                        coverThumbnailUrl = queueTable.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }?.thumbnailUrl
                    )
                )
            )
        }
        OrbitApi.cleanupHttpOverride = { url, bodyJson ->
            cleanupCalls.add(url to bodyJson)
            val parsed = json.parseToJsonElement(bodyJson).jsonObject
            assertEquals(roomId, parsed["room_id"]?.jsonPrimitive?.content)
            assertEquals(true, parsed["force_delete_replay"]?.jsonPrimitive?.booleanOrNull)

            // Simulated Edge Function deletes orbit-media files + clears uploaded queue thumbnails only
            storageFiles.keys.filter { it.startsWith("orbit-media/$hostId/$roomId/") }.toList().forEach {
                storageFiles.remove(it)
            }
            for (i in queueTable.indices) {
                val item = queueTable[i]
                if (item.url?.contains("/orbit-media/") == true) {
                    queueTable[i] = item.copy(thumbnailUrl = null)
                }
            }
            serverRoom = serverRoom.copy(saveReplay = false)
            Triple(200, """{"ok":true,"deleted_files":2,"cleared_thumbnails":1,"save_replay":false}""", true)
        }

        val controller = newController(hostId)
        controller.seedRoomStateForTest(
            room = null,
            replayRoom = serverRoom,
            replayQueue = queueTable.toList(),
            myOrbits = listOf(OrbitHistoryRow(room = serverRoom, participantCount = 3, mediaCount = 2, coverThumbnailUrl = uploadedThumb))
        )

        composeTestRule.setContent {
            MyOrbitsScreen(
                controller = controller,
                currentUserId = hostId,
                isDarkMode = true,
                isDataSaverEnabled = false,
                onCreateOrbit = {},
                onRejoinedRoom = {},
                onOpenReplay = {},
                onOpenSummaryFromHistory = {},
                onBack = {}
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("orbit_my_orbits_delete_replay_$roomId").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Delete replay and uploaded media?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("orbit_delete_replay_confirm_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, cleanupCalls.size)
        assertTrue(cleanupCalls.first().first.endsWith("/functions/v1/cleanup-orbit-media"))
        assertTrue(storageFiles.isEmpty())
        assertNull(queueTable[0].thumbnailUrl)
        assertEquals(youtubeUrl, queueTable[1].url)
        assertEquals(youtubeThumb, queueTable[1].thumbnailUrl)
        assertFalse(controller.myOrbits.value.first().room.saveReplay)
        assertTrue(toasts.contains("Replay media deleted"))
        assertEquals(0, composeTestRule.onAllNodesWithTag("orbit_my_orbits_delete_replay_$roomId").fetchSemanticsNodes().size)
    }

    @Test
    fun `replay delete error shows exact error toast and retry button succeeds`() {
        val roomId = "room_replay_retry"
        val endedRoom = OrbitRoom(
            id = roomId,
            hostId = hostId,
            type = "open",
            title = "Retry Test",
            status = "ended",
            saveReplay = true,
            endedAt = "2026-12-27T12:00:00Z"
        )
        var attempt = 0
        var backedOut = false

        OrbitApi.fetchMyOrbitsOverride = {
            Result.success(listOf(OrbitHistoryRow(room = endedRoom.copy(saveReplay = false))))
        }
        OrbitApi.cleanupHttpOverride = { url, bodyJson ->
            cleanupCalls.add(url to bodyJson)
            attempt++
            if (attempt == 1) {
                Triple(503, """{"error":"Storage gateway timeout (503)"}""", false)
            } else {
                Triple(200, """{"ok":true,"deleted_files":1,"save_replay":false}""", true)
            }
        }

        val controller = newController(hostId)
        controller.seedRoomStateForTest(
            room = null,
            replayRoom = endedRoom,
            myOrbits = listOf(OrbitHistoryRow(room = endedRoom))
        )

        composeTestRule.setContent {
            OrbitReplayScreen(
                controller = controller,
                currentUserId = hostId,
                isDarkMode = true,
                isDataSaverEnabled = false,
                onBack = { backedOut = true }
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("orbit_replay_delete_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("orbit_delete_replay_confirm_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, cleanupCalls.size)
        assertFalse(backedOut)
        assertTrue(toasts.contains("Storage gateway timeout (503)"))
        composeTestRule.onNodeWithTag("orbit_delete_replay_error_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("Storage gateway timeout (503)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("orbit_delete_replay_retry_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(2, cleanupCalls.size)
        assertTrue(backedOut)
        assertTrue(toasts.contains("Replay media deleted"))
        assertFalse(controller.replayRoom.value!!.saveReplay)
    }

    @Test
    fun `host end orbit with save_replay false does not call cleanup immediately and toasts scheduled cleanup`() {
        val roomId = "room_end_sched"
        val liveRoom = OrbitRoom(
            id = roomId,
            hostId = hostId,
            type = "open",
            title = "Night Session",
            status = "live",
            saveReplay = false,
            startedAt = "2026-12-28T10:00:00Z"
        )

        OrbitApi.updateRoomOverride = { id, _ ->
            Result.success(liveRoom.copy(id = id, status = "ended", endedAt = "2026-12-28T11:00:00Z"))
        }
        OrbitApi.insertEventOverride = { id, type ->
            Result.success(OrbitEvent(id = "ev_1", roomId = id, actorId = hostId, eventType = type))
        }
        OrbitApi.cleanupHttpOverride = { url, bodyJson ->
            cleanupCalls.add(url to bodyJson)
            Triple(200, """{"ok":true}""", true)
        }

        val controller = newController(hostId)
        controller.seedRoomStateForTest(room = liveRoom)

        controller.endOrbit()
        composeTestRule.waitForIdle()

        assertEquals(0, cleanupCalls.size)
        assertEquals("ended", controller.roomState.value.lastSummaryRoom?.status)
        assertTrue(toasts.contains("Orbit ended, media cleanup scheduled"))
    }

    @Test
    fun `summary host save_replay false shows delete media now handles error retry and disables as Media deleted`() {
        val roomId = "room_summary_1"
        val endedRoom = OrbitRoom(
            id = roomId,
            hostId = hostId,
            type = "open",
            title = "Summary Room",
            status = "ended",
            saveReplay = false,
            endedAt = "2026-12-28T11:00:00Z"
        )
        var attempt = 0
        OrbitApi.cleanupHttpOverride = { url, bodyJson ->
            cleanupCalls.add(url to bodyJson)
            val parsed = json.parseToJsonElement(bodyJson).jsonObject
            assertEquals(roomId, parsed["room_id"]?.jsonPrimitive?.content)
            assertFalse(parsed.containsKey("force_delete_replay"))
            attempt++
            if (attempt == 1) {
                Triple(500, """{"error":"Bucket delete failed"}""", false)
            } else {
                Triple(200, """{"ok":true,"deleted_files":2}""", true)
            }
        }

        val controller = newController(hostId)
        controller.seedRoomStateForTest(room = null, lastSummaryRoom = endedRoom)

        composeTestRule.setContent {
            OrbitSummaryScreen(
                controller = controller,
                currentUserId = hostId,
                isDarkMode = true,
                isDataSaverEnabled = false,
                onDone = {},
                onStartAgain = {}
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("orbit_summary_delete_media_button").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, cleanupCalls.size)
        assertTrue(toasts.contains("Bucket delete failed"))
        composeTestRule.onNodeWithTag("orbit_summary_retry_cleanup_button").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(2, cleanupCalls.size)
        assertTrue(toasts.contains("Media deleted"))
        composeTestRule.onNodeWithText("Media deleted").performScrollTo().assertIsDisplayed()

        // Disabled button click does not invoke cleanup again
        composeTestRule.onNodeWithTag("orbit_summary_delete_media_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, cleanupCalls.size)
    }

    @Test
    fun `live room is blocked from cleanup in controller and hides delete buttons in UI`() {
        val roomId = "room_live_blocked"
        val liveRoom = OrbitRoom(
            id = roomId,
            hostId = hostId,
            type = "open",
            title = "Still Live",
            status = "live",
            saveReplay = false,
            startedAt = "2026-12-28T11:00:00Z"
        )
        OrbitApi.fetchRoomOverride = { Result.success(liveRoom) }
        OrbitApi.cleanupHttpOverride = { url, bodyJson ->
            cleanupCalls.add(url to bodyJson)
            Triple(200, """{"ok":true}""", true)
        }

        val controller = newController(hostId)
        controller.seedRoomStateForTest(
            room = liveRoom,
            myOrbits = listOf(OrbitHistoryRow(room = liveRoom.copy(saveReplay = true))),
            replayRoom = liveRoom.copy(saveReplay = true),
            lastSummaryRoom = liveRoom
        )

        var doneCalled = false
        controller.deleteReplay(roomId) { doneCalled = true }
        controller.cleanupSummaryMediaNow(roomId) { doneCalled = true }
        composeTestRule.waitForIdle()

        assertFalse(doneCalled)
        assertEquals(0, cleanupCalls.size)
        assertTrue(toasts.any { it.contains("live", ignoreCase = true) })

        composeTestRule.setContent {
            OrbitSummaryScreen(
                controller = controller,
                currentUserId = hostId,
                isDarkMode = true,
                isDataSaverEnabled = false,
                onDone = {},
                onStartAgain = {}
            )
        }
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("orbit_summary_delete_media_button").fetchSemanticsNodes().size)
    }

    @Test
    fun `non-host is blocked from cleanup in controller and sees no delete buttons in My Orbits Replay or Summary`() {
        val roomId = "room_non_host_blocked"
        val endedReplayRoom = OrbitRoom(
            id = roomId,
            hostId = hostId,
            type = "open",
            title = "Host Owned Room",
            status = "ended",
            saveReplay = true,
            endedAt = "2026-12-28T11:00:00Z"
        )
        val endedSummaryRoom = endedReplayRoom.copy(saveReplay = false)

        OrbitApi.fetchRoomOverride = { Result.success(endedReplayRoom) }
        OrbitApi.fetchMyOrbitsOverride = {
            Result.success(listOf(OrbitHistoryRow(room = endedReplayRoom)))
        }
        OrbitApi.cleanupHttpOverride = { url, bodyJson ->
            cleanupCalls.add(url to bodyJson)
            Triple(200, """{"ok":true}""", true)
        }

        val controller = newController(otherUserId)
        controller.seedRoomStateForTest(
            room = null,
            myOrbits = listOf(OrbitHistoryRow(room = endedReplayRoom)),
            replayRoom = endedReplayRoom,
            lastSummaryRoom = endedSummaryRoom
        )

        var doneCalled = false
        controller.deleteReplay(roomId) { doneCalled = true }
        controller.cleanupSummaryMediaNow(roomId) { doneCalled = true }
        composeTestRule.waitForIdle()

        assertFalse(doneCalled)
        assertEquals(0, cleanupCalls.size)
        assertTrue(toasts.any { it.contains("host", ignoreCase = true) })

        composeTestRule.setContent {
            MyOrbitsScreen(
                controller = controller,
                currentUserId = otherUserId,
                isDarkMode = true,
                isDataSaverEnabled = false,
                onCreateOrbit = {},
                onRejoinedRoom = {},
                onOpenReplay = {},
                onOpenSummaryFromHistory = {},
                onBack = {}
            )
            OrbitReplayScreen(
                controller = controller,
                currentUserId = otherUserId,
                isDarkMode = true,
                isDataSaverEnabled = false,
                onBack = {}
            )
            OrbitSummaryScreen(
                controller = controller,
                currentUserId = otherUserId,
                isDarkMode = true,
                isDataSaverEnabled = false,
                onDone = {},
                onStartAgain = {}
            )
        }
        composeTestRule.waitForIdle()

        assertEquals(0, composeTestRule.onAllNodesWithTag("orbit_my_orbits_delete_replay_$roomId").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("orbit_replay_delete_button").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("orbit_summary_delete_media_button").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Delete uploaded media now").fetchSemanticsNodes().size)
    }
}
