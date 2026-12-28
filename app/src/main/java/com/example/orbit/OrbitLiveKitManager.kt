package com.example.orbit

import android.content.Context
import android.media.AudioManager
import android.util.Log
import io.livekit.android.AudioOptions
import io.livekit.android.AudioType
import io.livekit.android.LiveKit
import io.livekit.android.LiveKitOverrides
import io.livekit.android.RoomOptions
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.room.Room
import io.livekit.android.room.participant.Participant
import io.livekit.android.room.track.LocalAudioTrackOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Dedicated LiveKit room session for Orbit (`orbit-{room_id}`).
 * Completely separate from LiveKitSessionManager used by calls & Live streams.
 *
 * Drives REAL voice-level speaking indicators with 150ms attack / 350ms release debounce
 * using LiveKit `ActiveSpeakersChanged` + `participant.audioLevel` (never from `mic_on` alone).
 */
class OrbitLiveKitManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var room: Room? = null
    private var eventsJob: Job? = null
    private var levelsJob: Job? = null

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _isMicActive = MutableStateFlow(false)
    val isMicActive: StateFlow<Boolean> = _isMicActive.asStateFlow()

    private val _speakingStates = MutableStateFlow<Map<String, OrbitSpeakingState>>(emptyMap())
    val speakingStates: StateFlow<Map<String, OrbitSpeakingState>> = _speakingStates.asStateFlow()

    private val _usingActiveSpeakerFallbackOnly = MutableStateFlow(false)
    val usingActiveSpeakerFallbackOnly: StateFlow<Boolean> = _usingActiveSpeakerFallbackOnly.asStateFlow()

    // Debounce state per identity: (aboveSinceMs, lastAboveMs, isSpeaking)
    private data class DebounceEntry(
        var aboveSinceMs: Long = 0L,
        var lastAboveMs: Long = 0L,
        var speaking: Boolean = false
    )

    private val debounceMap = mutableMapOf<String, DebounceEntry>()
    private var activeSpeakerIdsFromEvent: Set<String> = emptySet()

    companion object {
        private const val TAG = "MEGA_ORBIT_LK"
        private const val AUDIO_THRESHOLD = 0.045f
        private const val ATTACK_MS = 150L
        private const val RELEASE_MS = 350L
        private const val POLL_INTERVAL_MS = 75L
    }

    suspend fun connect(
        url: String,
        token: String,
        canPublishAudio: Boolean,
        startMicOn: Boolean = false
    ): Result<Unit> = runCatching {
        disconnect()
        if (url.isBlank() || token.isBlank()) {
            error("Missing LiveKit url or token")
        }
        val options = RoomOptions(
            adaptiveStream = true,
            dynacast = true,
            audioTrackCaptureDefaults = LocalAudioTrackOptions(
                noiseSuppression = true,
                echoCancellation = true,
                autoGainControl = true
            )
        )
        val lkRoom = LiveKit.create(
            appContext = appContext,
            options = options,
            overrides = LiveKitOverrides(
                audioOptions = AudioOptions(
                    audioOutputType = AudioType.MediaAudioType()
                )
            )
        )
        room = lkRoom
        eventsJob = scope.launch {
            lkRoom.events.collect { event ->
                when (event) {
                    is RoomEvent.ActiveSpeakersChanged -> {
                        activeSpeakerIdsFromEvent = event.speakers
                            .mapNotNull { it.identity?.value?.takeIf { v -> v.isNotBlank() } }
                            .toSet()
                    }
                    is RoomEvent.Disconnected -> {
                        _isConnected.value = false
                        _isMicActive.value = false
                        _speakingStates.value = emptyMap()
                        debounceMap.clear()
                    }
                    else -> Unit
                }
            }
        }
        lkRoom.connect(url = url, token = token)
        _isConnected.value = true
        runCatching {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.mode = AudioManager.MODE_NORMAL
        }
        if (canPublishAudio && startMicOn) {
            setMicEnabled(true)
        } else {
            runCatching { lkRoom.localParticipant.setMicrophoneEnabled(false) }
            _isMicActive.value = false
        }
        startAudioLevelMonitor(lkRoom)
    }.onFailure { err ->
        Log.w(TAG, "Orbit LiveKit connect failed: ${err.message}")
        _isConnected.value = false
    }

    suspend fun setMicEnabled(enabled: Boolean): Boolean {
        val r = room ?: run {
            _isMicActive.value = false
            return false
        }
        return runCatching {
            r.localParticipant.setMicrophoneEnabled(enabled)
            _isMicActive.value = enabled
            enabled
        }.getOrElse { err ->
            Log.w(TAG, "Orbit mic toggle failed: ${err.message}")
            false
        }
    }

    private fun startAudioLevelMonitor(lkRoom: Room) {
        levelsJob?.cancel()
        levelsJob = scope.launch {
            var levelUnavailableCount = 0
            while (isActive && room === lkRoom) {
                val now = System.currentTimeMillis()
                val allParticipants = buildList<Participant> {
                    add(lkRoom.localParticipant)
                    addAll(lkRoom.remoteParticipants.values)
                }
                val nextStates = mutableMapOf<String, OrbitSpeakingState>()
                var anyAudioLevelNonZero = false
                for (p in allParticipants) {
                    val id = p.identity?.value?.takeIf { it.isNotBlank() } ?: continue
                    val rawLevel = runCatching { p.audioLevel }.getOrDefault(0f)
                    if (rawLevel > 0.001f) anyAudioLevelNonZero = true
                    val isEventSpeaker = id in activeSpeakerIdsFromEvent
                    val isActiveNow = (rawLevel >= AUDIO_THRESHOLD) || isEventSpeaker
                    val entry = debounceMap.getOrPut(id) { DebounceEntry() }
                    if (isActiveNow) {
                        if (entry.aboveSinceMs == 0L) entry.aboveSinceMs = now
                        entry.lastAboveMs = now
                        if (!entry.speaking && (now - entry.aboveSinceMs) >= ATTACK_MS) {
                            entry.speaking = true
                        }
                    } else {
                        entry.aboveSinceMs = 0L
                        if (entry.speaking && (now - entry.lastAboveMs) >= RELEASE_MS) {
                            entry.speaking = false
                        }
                    }
                    if (entry.speaking) {
                        val visualLevel = if (rawLevel > AUDIO_THRESHOLD) {
                            rawLevel.coerceIn(0.25f, 1.0f)
                        } else {
                            0.55f
                        }
                        nextStates[id] = OrbitSpeakingState(isSpeaking = true, level = visualLevel)
                    }
                }
                if (activeSpeakerIdsFromEvent.isNotEmpty() && !anyAudioLevelNonZero) {
                    levelUnavailableCount++
                    if (levelUnavailableCount > 12) _usingActiveSpeakerFallbackOnly.value = true
                } else if (anyAudioLevelNonZero) {
                    levelUnavailableCount = 0
                    _usingActiveSpeakerFallbackOnly.value = false
                }
                // Remove stale identities
                val aliveIds = allParticipants.mapNotNull { it.identity?.value }.toSet()
                debounceMap.keys.retainAll(aliveIds)
                _speakingStates.value = nextStates
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    fun disconnect() {
        levelsJob?.cancel()
        levelsJob = null
        eventsJob?.cancel()
        eventsJob = null
        activeSpeakerIdsFromEvent = emptySet()
        debounceMap.clear()
        val r = room
        room = null
        _isConnected.value = false
        _isMicActive.value = false
        _speakingStates.value = emptyMap()
        if (r != null) {
            runCatching { r.disconnect() }
            runCatching { r.release() }
        }
    }
}
