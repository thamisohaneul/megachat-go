package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.orbit.OrbitInvite
import com.example.orbit.OrbitParticipant
import com.example.orbit.OrbitParticipantProfileLite
import com.example.orbit.OrbitPrivateRingPrefs
import com.example.orbit.OrbitRoom
import com.example.orbit.extractOrbitChatPeerId
import com.example.orbit.filterVisibleOngoingPrivateOrbitsForUser
import com.example.orbit.formatOrbitElapsedDuration
import com.example.orbit.groupOngoingPrivateOrbitsByPeer
import com.example.orbit.normalizeOrbitPeerId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OrbitLiveRingLogicTest {

    private val userA = "11111111-1111-1111-1111-111111111111"
    private val userB = "22222222-2222-2222-2222-222222222222"
    private val userC = "33333333-3333-3333-3333-333333333333"

    @Test
    fun filterVisibleOngoingPrivateOrbitsForUser_strictlyShowsOnlyLiveAuthorizedPrivateRooms() {
        val nowMs = 1_800_000_000_000L
        val futureIso = Instant.ofEpochMilli(nowMs + 3_600_000L).toString()
        val pastIso = Instant.ofEpochMilli(nowMs - 60_000L).toString()
        val startedIso = Instant.ofEpochMilli(nowMs - 120_000L).toString()

        val rooms = listOf(
            // 1. Live private room hosted by A, inviting B
            OrbitRoom(
                id = "room_host_live",
                hostId = userA,
                type = "private",
                status = "live",
                title = "Late Night Watch",
                inviteExpiresAt = futureIso,
                startedAt = startedIso
            ),
            // 2. Live private room hosted by B where A is invited/rejoinable ("left")
            OrbitRoom(
                id = "room_guest_rejoin",
                hostId = userB,
                type = "private",
                status = "live",
                title = "Music Session",
                inviteExpiresAt = futureIso,
                startedAt = startedIso
            ),
            // 3. Ended private room -> MUST NOT show
            OrbitRoom(
                id = "room_ended",
                hostId = userA,
                type = "private",
                status = "ended",
                title = "Old Orbit",
                inviteExpiresAt = futureIso
            ),
            // 4. Open room -> MUST NOT show as private live ring
            OrbitRoom(
                id = "room_open",
                hostId = userA,
                type = "open",
                status = "live",
                title = "Public Hangout",
                inviteExpiresAt = futureIso
            ),
            // 5. Expired invite room -> MUST NOT show
            OrbitRoom(
                id = "room_expired",
                hostId = userB,
                type = "private",
                status = "live",
                title = "Expired Private",
                inviteExpiresAt = pastIso
            ),
            // 6. Room where A was kicked -> MUST NOT show
            OrbitRoom(
                id = "room_kicked",
                hostId = userB,
                type = "private",
                status = "live",
                title = "Kicked Room",
                inviteExpiresAt = futureIso
            ),
            // 7. Third-party private room between B and C -> MUST NOT leak to A
            OrbitRoom(
                id = "room_third_party",
                hostId = userB,
                type = "private",
                status = "live",
                title = "Secret B&C",
                inviteExpiresAt = futureIso
            )
        )

        val invitesByRoom = mapOf(
            "room_host_live" to listOf(
                OrbitInvite(id = "inv1", roomId = "room_host_live", code = "orb_p_111", invitedUserId = userB, revokedAt = null, expiresAt = futureIso)
            ),
            "room_guest_rejoin" to listOf(
                OrbitInvite(id = "inv2", roomId = "room_guest_rejoin", code = "orb_p_222", invitedUserId = userA, revokedAt = null, expiresAt = futureIso)
            ),
            "room_ended" to listOf(
                OrbitInvite(id = "inv3", roomId = "room_ended", code = "orb_p_333", invitedUserId = userB, revokedAt = null, expiresAt = futureIso)
            ),
            "room_open" to listOf(
                OrbitInvite(id = "inv4", roomId = "room_open", code = "orb_o_444", invitedUserId = null, revokedAt = null, expiresAt = futureIso)
            ),
            "room_expired" to listOf(
                OrbitInvite(id = "inv5", roomId = "room_expired", code = "orb_p_555", invitedUserId = userA, revokedAt = null, expiresAt = pastIso)
            ),
            "room_kicked" to listOf(
                OrbitInvite(id = "inv6", roomId = "room_kicked", code = "orb_p_666", invitedUserId = userA, revokedAt = null, expiresAt = futureIso)
            ),
            "room_third_party" to listOf(
                OrbitInvite(id = "inv7", roomId = "room_third_party", code = "orb_p_777", invitedUserId = userC, revokedAt = null, expiresAt = futureIso)
            )
        )

        val participantsByRoom = mapOf(
            "room_host_live" to listOf(
                OrbitParticipant(id = "p1", roomId = "room_host_live", userId = userA, status = "joined")
            ),
            "room_guest_rejoin" to listOf(
                OrbitParticipant(id = "p2", roomId = "room_guest_rejoin", userId = userB, status = "joined"),
                OrbitParticipant(id = "p3", roomId = "room_guest_rejoin", userId = userA, status = "left")
            ),
            "room_kicked" to listOf(
                OrbitParticipant(id = "p4", roomId = "room_kicked", userId = userB, status = "joined"),
                OrbitParticipant(id = "p5", roomId = "room_kicked", userId = userA, status = "kicked")
            ),
            "room_third_party" to listOf(
                OrbitParticipant(id = "p6", roomId = "room_third_party", userId = userB, status = "joined"),
                OrbitParticipant(id = "p7", roomId = "room_third_party", userId = userC, status = "joined")
            )
        )

        val profiles = mapOf(
            userB to OrbitParticipantProfileLite(key = userB, displayName = "Bob", handle = "bob", avatarUrl = "avatar_bob"),
            userC to OrbitParticipantProfileLite(key = userC, displayName = "Cara", handle = "cara", avatarUrl = "avatar_cara")
        )

        val visibleForA = filterVisibleOngoingPrivateOrbitsForUser(
            myUserId = userA,
            rooms = rooms,
            invitesByRoom = invitesByRoom,
            participantsByRoom = participantsByRoom,
            profilesById = profiles,
            nowMs = nowMs
        )

        assertEquals(listOf("room_host_live", "room_guest_rejoin"), visibleForA.map { it.room.id })
        assertTrue(visibleForA.all { it.peerUserId == userB })
        assertEquals("left", visibleForA[1].selfStatus)

        val grouped = groupOngoingPrivateOrbitsByPeer(visibleForA)
        assertEquals(2, grouped[normalizeOrbitPeerId(userB)]?.size)
        assertFalse(grouped.containsKey(normalizeOrbitPeerId(userC)))
    }

    @Test
    fun peerIdExtraction_and_learningBubblePrefs_perAccount() {
        val context: Context = ApplicationProvider.getApplicationContext()
        assertEquals(userB, extractOrbitChatPeerId("chat_${userA}_${userB}", userA))
        assertEquals(userB, extractOrbitChatPeerId("peep_${userB}", userA))

        OrbitPrivateRingPrefs.resetForTest(context, userA)
        OrbitPrivateRingPrefs.resetForTest(context, userB)

        assertFalse(OrbitPrivateRingPrefs.hasSeenLearningBubble(context, userA))
        OrbitPrivateRingPrefs.markLearningBubbleSeen(context, userA)
        assertTrue(OrbitPrivateRingPrefs.hasSeenLearningBubble(context, userA))
        assertFalse(OrbitPrivateRingPrefs.hasSeenLearningBubble(context, userB))

        assertEquals("2m live", formatOrbitElapsedDuration(startedAtMs = 1_000_000L, nowMs = 1_125_000L))
    }
}
