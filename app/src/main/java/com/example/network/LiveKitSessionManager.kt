package com.example.network

import android.content.Context
import android.media.AudioManager
import android.util.Log
import io.livekit.android.AudioOptions
import io.livekit.android.AudioType
import io.livekit.android.LiveKit
import io.livekit.android.LiveKitOverrides
import io.livekit.android.RoomOptions
import io.livekit.android.audio.NoAudioHandler
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.room.Room
import io.livekit.android.room.participant.VideoTrackPublishDefaults
import io.livekit.android.room.track.CameraPosition
import io.livekit.android.room.track.DataPublishReliability
import io.livekit.android.room.track.LocalAudioTrackOptions
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.RemoteAudioTrack
import io.livekit.android.room.track.RemoteTrackPublication
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoEncoding
import io.livekit.android.room.track.VideoPreset169
import io.livekit.android.room.track.VideoTrack
import io.livekit.android.room.participant.ConnectionQuality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

enum class CallUiStatus {
    OUTGOING_RINGING,
    CONNECTING,
    CONNECTED,
    DECLINED,
    MISSED
}

enum class CallSignalTier(
    val barsCount: Int,
    val label: String,
    val colorArgb: Long
) {
    POOR(barsCount = 1, label = "Poor", colorArgb = 0xFFEF4444L),
    WEAK(barsCount = 2, label = "Weak", colorArgb = 0xFFFACC15L),
    BETTER(barsCount = 3, label = "Better", colorArgb = 0xFF8B5CF6L),
    EXCELLENT(barsCount = 5, label = "Excellent", colorArgb = 0xFF22C55EL)
}

data class CallSignalMetrics(
    val pingMs: Int = 42,
    val packetLossPercent: Float = 0f,
    val tier: CallSignalTier = CallSignalTier.EXCELLENT,
    val voiceActivityLevel: Float = 0.25f
)

fun evaluateCallSignalTier(
    pingMs: Int,
    packetLossPercent: Float,
    lkQuality: ConnectionQuality? = null
): CallSignalTier {
    return when {
        lkQuality == ConnectionQuality.LOST ||
            lkQuality == ConnectionQuality.POOR ||
            pingMs >= 300 ||
            packetLossPercent >= 8.0f -> CallSignalTier.POOR
        pingMs >= 160 || packetLossPercent >= 3.0f -> CallSignalTier.WEAK
        pingMs >= 85 || packetLossPercent >= 1.0f -> CallSignalTier.BETTER
        else -> CallSignalTier.EXCELLENT
    }
}

data class IncomingCallState(
    val callId: String,
    val roomName: String,
    val callerId: String,
    val callerName: String,
    val callerAvatar: String,
    val callType: String,
    val acceptLabel: String = "Accept",
    val declineLabel: String = "Decline"
) {
    val isVideo: Boolean
        get() = callType.equals("video", ignoreCase = true)
}

data class CallSignalMessage(
    val type: String,
    val from: String = "",
    val fromName: String = "",
    val roomName: String = "",
    val senderIdentity: String = ""
)

data class LiveCommentUi(
    val id: String,
    val liveId: String,
    val userId: String,
    val username: String,
    val fullName: String = "",
    val avatarUrl: String,
    val text: String,
    val createdAt: String = "",
    val isSystemJoin: Boolean = false
)

data class FloatingHeartUi(
    val id: Long,
    val horizontalBias: Float,
    val sizeDp: Int = 26,
    val isParticle: Boolean = false,
    val isPink: Boolean = false,
    val durationMs: Int = 2500,
    val tapStartXFraction: Float? = null,
    val tapStartYFraction: Float? = null
)

data class LiveJoinRequestUi(
    val userId: String,
    val fullName: String,
    val username: String,
    val avatarUrl: String
)

data class LiveRemoteParticipantTile(
    val identity: String,
    val name: String,
    val videoTrack: VideoTrack?,
    val isMicMuted: Boolean = false
)

data class ActiveLiveStreamState(
    val liveId: String,
    val roomName: String,
    val title: String,
    val hostId: String,
    val hostFullName: String,
    val hostUsername: String,
    val hostAvatarUrl: String,
    val hostFollowerCount: Int = 0,
    val viewerCount: Int = 0,
    val heartsCount: Int = 0,
    val sharesCount: Int = 0,
    val isHost: Boolean = false,
    val isCoHost: Boolean = false,
    val joinRequestPending: Boolean = false,
    val focusCommentsOnOpen: Boolean = false,
    val startedAt: String = "",
    val isEnded: Boolean = false,
    val isConnecting: Boolean = false,
    val errorMessage: String? = null
)

class LiveKitSessionManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val signalJson = Json { ignoreUnknownKeys = true; isLenient = true }

    private var activeRoom: Room? = null
    private var eventJob: Job? = null
    private var signalMonitorJob: Job? = null

    private var feedPreviewRoom: Room? = null
    private var feedPreviewJob: Job? = null
    @Volatile
    private var isCallAudioSession: Boolean = false

    private val _roomFlow = MutableStateFlow<Room?>(null)
    val roomFlow: StateFlow<Room?> = _roomFlow.asStateFlow()

    private val _localVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val localVideoTrack: StateFlow<VideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val remoteVideoTrack: StateFlow<VideoTrack?> = _remoteVideoTrack.asStateFlow()

    private val _remoteParticipantTiles = MutableStateFlow<List<LiveRemoteParticipantTile>>(emptyList())
    val remoteParticipantTiles: StateFlow<List<LiveRemoteParticipantTile>> = _remoteParticipantTiles.asStateFlow()

    private val _feedPreviewRoomFlow = MutableStateFlow<Room?>(null)
    val feedPreviewRoomFlow: StateFlow<Room?> = _feedPreviewRoomFlow.asStateFlow()

    private val _feedPreviewLiveId = MutableStateFlow<String?>(null)
    val feedPreviewLiveId: StateFlow<String?> = _feedPreviewLiveId.asStateFlow()

    private val _feedPreviewVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val feedPreviewVideoTrack: StateFlow<VideoTrack?> = _feedPreviewVideoTrack.asStateFlow()

    private val _isMicMuted = MutableStateFlow(false)
    val isMicMuted: StateFlow<Boolean> = _isMicMuted.asStateFlow()

    private val _isCameraEnabled = MutableStateFlow(false)
    val isCameraEnabled: StateFlow<Boolean> = _isCameraEnabled.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(false)
    val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _isFrontCamera = MutableStateFlow(true)
    val isFrontCamera: StateFlow<Boolean> = _isFrontCamera.asStateFlow()

    private val _hasRemoteParticipant = MutableStateFlow(false)
    val hasRemoteParticipant: StateFlow<Boolean> = _hasRemoteParticipant.asStateFlow()

    private val _callSignalMetrics = MutableStateFlow(CallSignalMetrics())
    val callSignalMetrics: StateFlow<CallSignalMetrics> = _callSignalMetrics.asStateFlow()

    private val _incomingCallSignals = MutableSharedFlow<CallSignalMessage>(extraBufferCapacity = 32)
    val incomingCallSignals: SharedFlow<CallSignalMessage> = _incomingCallSignals.asSharedFlow()

    suspend fun connect(
        url: String,
        token: String,
        publishAudio: Boolean,
        publishVideo: Boolean,
        speakerDefault: Boolean
    ): Result<Room> {
        return runCatching {
            disconnectFeedPreview()
            disconnect()
            val roomOptions = RoomOptions(
                adaptiveStream = true,
                dynacast = true,
                audioTrackCaptureDefaults = LocalAudioTrackOptions(
                    noiseSuppression = true,
                    echoCancellation = true,
                    autoGainControl = true,
                    highPassFilter = true,
                    typingNoiseDetection = true
                ),
                videoTrackCaptureDefaults = LocalVideoTrackOptions(
                    position = CameraPosition.FRONT,
                    captureParams = VideoPreset169.H1080.capture
                ),
                videoTrackPublishDefaults = VideoTrackPublishDefaults(
                    videoEncoding = VideoEncoding(
                        maxBitrate = 2_500_000,
                        maxFps = 30
                    ),
                    simulcast = true
                )
            )
            isCallAudioSession = publishAudio
            val room = if (publishAudio) {
                LiveKit.create(appContext = appContext, options = roomOptions)
            } else {
                LiveKit.create(
                    appContext = appContext,
                    options = roomOptions,
                    overrides = LiveKitOverrides(
                        audioOptions = AudioOptions(
                            audioOutputType = AudioType.MediaAudioType()
                        )
                    )
                )
            }
            activeRoom = room
            _roomFlow.value = room
            _isMicMuted.value = !publishAudio
            _isCameraEnabled.value = publishVideo
            _isFrontCamera.value = true
            if (publishAudio) {
                com.example.audio.CallAudioCleanupHelper.acquireCallAudioFocus(appContext)
                setSpeakerphone(speakerDefault)
            } else {
                _isSpeakerOn.value = false
                ensureMediaAudioMode()
            }

            eventJob = scope.launch {
                room.events.collect { event ->
                    when (event) {
                        is RoomEvent.ParticipantConnected,
                        is RoomEvent.ParticipantDisconnected,
                        is RoomEvent.TrackSubscribed,
                        is RoomEvent.TrackUnsubscribed,
                        is RoomEvent.TrackPublished,
                        is RoomEvent.TrackUnpublished,
                        is RoomEvent.TrackMuted,
                        is RoomEvent.TrackUnmuted -> refreshTrackSnapshots(room)
                        is RoomEvent.DataReceived -> {
                            val raw = runCatching { event.data.decodeToString() }.getOrNull().orEmpty()
                            if (raw.isNotBlank()) {
                                runCatching {
                                    val obj = signalJson.parseToJsonElement(raw).jsonObject
                                    val sigType = obj["type"]?.jsonPrimitive?.contentOrNull.orEmpty()
                                    if (sigType.isNotBlank()) {
                                        _incomingCallSignals.tryEmit(
                                            CallSignalMessage(
                                                type = sigType,
                                                from = obj["from"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                                                fromName = obj["fromName"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                                                roomName = obj["room_name"]?.jsonPrimitive?.contentOrNull
                                                    ?: obj["roomName"]?.jsonPrimitive?.contentOrNull
                                                    ?: room.name.orEmpty(),
                                                senderIdentity = event.participant?.identity?.value.orEmpty()
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }

            room.connect(url = url, token = token)

            if (publishAudio) {
                runCatching { room.localParticipant.setMicrophoneEnabled(true) }
            } else {
                runCatching { room.localParticipant.setMicrophoneEnabled(false) }
            }
            if (publishVideo) {
                runCatching { room.localParticipant.setCameraEnabled(true) }
            }
            if (!publishAudio) {
                ensureMediaAudioMode()
            }

            refreshTrackSnapshots(room)
            startSignalMonitor(room)
            room
        }.onFailure { err ->
            Log.e("LIVEKIT", "Room connect failed: ${err.message}", err)
        }
    }

    suspend fun sendCallSignal(payloadJson: String, topic: String = "call_signal"): Boolean {
        val room = activeRoom ?: return false
        return runCatching {
            val res = room.localParticipant.publishData(
                data = payloadJson.toByteArray(Charsets.UTF_8),
                reliability = DataPublishReliability.RELIABLE,
                topic = topic
            )
            res.isSuccess
        }.getOrDefault(false)
    }

    suspend fun connectFeedPreview(
        liveId: String,
        url: String,
        token: String
    ) {
        if (activeRoom != null) return
        if (_feedPreviewLiveId.value == liveId && feedPreviewRoom != null) return
        runCatching {
            disconnectFeedPreview()
            val previewOptions = RoomOptions(
                adaptiveStream = true,
                dynacast = true
            )
            val room = LiveKit.create(
                appContext = appContext,
                options = previewOptions,
                overrides = LiveKitOverrides(
                    audioOptions = AudioOptions(
                        audioOutputType = AudioType.MediaAudioType(),
                        audioHandler = NoAudioHandler()
                    )
                )
            )
            feedPreviewRoom = room
            _feedPreviewRoomFlow.value = room
            _feedPreviewLiveId.value = liveId

            feedPreviewJob = scope.launch {
                room.events.collect { event ->
                    when (event) {
                        is RoomEvent.TrackSubscribed -> {
                            muteRoomAudioTracks(room)
                            refreshFeedPreviewSnapshot(room)
                        }
                        is RoomEvent.ParticipantConnected,
                        is RoomEvent.ParticipantDisconnected,
                        is RoomEvent.TrackUnsubscribed,
                        is RoomEvent.TrackPublished,
                        is RoomEvent.TrackUnpublished -> refreshFeedPreviewSnapshot(room)
                        else -> Unit
                    }
                }
            }

            room.connect(url = url, token = token)
            muteRoomAudioTracks(room)
            refreshFeedPreviewSnapshot(room)
        }.onFailure { err ->
            Log.d("LIVEKIT_FEED", "Feed preview connect skipped: ${err.message}")
            disconnectFeedPreview()
        }
    }

    private fun muteRoomAudioTracks(room: Room) {
        room.remoteParticipants.values.forEach { participant ->
            val audioPub = participant.getTrackPublication(Track.Source.MICROPHONE)
            runCatching { (audioPub as? RemoteTrackPublication)?.setEnabled(false) }
            runCatching { (audioPub?.track as? RemoteAudioTrack)?.setVolume(0.0) }
        }
    }

    private fun refreshFeedPreviewSnapshot(room: Room) {
        val previewVideo = room.remoteParticipants.values
            .asSequence()
            .mapNotNull { it.getTrackPublication(Track.Source.CAMERA)?.track as? VideoTrack }
            .firstOrNull()
        _feedPreviewVideoTrack.value = previewVideo
    }

    fun disconnectFeedPreview() {
        feedPreviewJob?.cancel()
        feedPreviewJob = null
        val preview = feedPreviewRoom
        feedPreviewRoom = null
        _feedPreviewRoomFlow.value = null
        _feedPreviewLiveId.value = null
        _feedPreviewVideoTrack.value = null
        if (preview != null) {
            runCatching { preview.disconnect() }
            runCatching { preview.release() }
        }
    }

    suspend fun setMicMuted(muted: Boolean) {
        _isMicMuted.value = muted
        // Touches microphone ONLY — leaves camera state untouched!
        runCatching {
            activeRoom?.localParticipant?.setMicrophoneEnabled(!muted)
        }
    }

    suspend fun setCameraEnabled(enabled: Boolean) {
        _isCameraEnabled.value = enabled
        runCatching {
            activeRoom?.localParticipant?.setCameraEnabled(enabled)
        }
        activeRoom?.let { refreshTrackSnapshots(it) }
    }

    suspend fun flipCamera() {
        val room = activeRoom ?: return
        val nextFront = !_isFrontCamera.value
        _isFrontCamera.value = nextFront
        val localTrack = room.localParticipant
            .getTrackPublication(Track.Source.CAMERA)
            ?.track as? LocalVideoTrack
        if (localTrack != null) {
            runCatching {
                localTrack.switchCamera(
                    position = if (nextFront) CameraPosition.FRONT else CameraPosition.BACK
                )
            }.onFailure {
                runCatching { localTrack.switchCamera() }
            }
        }
        refreshTrackSnapshots(room)
    }

    private fun ensureMediaAudioMode() {
        runCatching {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                runCatching { am.clearCommunicationDevice() }
            }
            @Suppress("DEPRECATION")
            runCatching {
                am.stopBluetoothSco()
                am.isBluetoothScoOn = false
            }
            @Suppress("DEPRECATION")
            runCatching { am.isSpeakerphoneOn = false }
            am.mode = AudioManager.MODE_NORMAL
        }
    }

    fun setSpeakerphone(enabled: Boolean) {
        _isSpeakerOn.value = enabled
        if (!isCallAudioSession) {
            ensureMediaAudioMode()
            return
        }
        runCatching {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = enabled
        }
    }

    fun ensureCallAudioActive() {
        if (!isCallAudioSession) return
        com.example.audio.CallAudioCleanupHelper.acquireCallAudioFocus(appContext)
        if (!_isMicMuted.value) {
            scope.launch {
                runCatching { activeRoom?.localParticipant?.setMicrophoneEnabled(true) }
            }
        }
    }

    private fun startSignalMonitor(room: Room) {
        signalMonitorJob?.cancel()
        signalMonitorJob = scope.launch {
            while (isActive && activeRoom === room) {
                val lkQuality = room.localParticipant.connectionQuality
                val measuredPing = withContext(Dispatchers.IO) {
                    measureCallPingMs()
                }
                val estimatedLoss = when (lkQuality) {
                    ConnectionQuality.EXCELLENT -> 0.2f
                    ConnectionQuality.GOOD -> 1.4f
                    ConnectionQuality.POOR -> 5.5f
                    ConnectionQuality.LOST -> 12.0f
                    else -> if (measuredPing > 220) 4.0f else 0.5f
                }
                val localAudioLevel = runCatching { room.localParticipant.audioLevel }.getOrDefault(0f)
                val remoteAudioLevel = room.remoteParticipants.values
                    .maxOfOrNull { runCatching { it.audioLevel }.getOrDefault(0f) } ?: 0f
                val voiceLevel = maxOf(localAudioLevel, remoteAudioLevel).coerceIn(0.15f, 1.0f)
                val tier = evaluateCallSignalTier(
                    pingMs = measuredPing,
                    packetLossPercent = estimatedLoss,
                    lkQuality = lkQuality
                )
                _callSignalMetrics.value = CallSignalMetrics(
                    pingMs = measuredPing,
                    packetLossPercent = estimatedLoss,
                    tier = tier,
                    voiceActivityLevel = voiceLevel
                )
                delay(2_000L)
            }
        }
    }

    private fun measureCallPingMs(): Int {
        return runCatching {
            val startNs = System.nanoTime()
            java.net.Socket().use { socket ->
                socket.connect(java.net.InetSocketAddress("1.1.1.1", 443), 1200)
            }
            ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceIn(8, 999)
        }.getOrElse { 55 }
    }

    fun disconnect() {
        signalMonitorJob?.cancel()
        signalMonitorJob = null
        eventJob?.cancel()
        eventJob = null
        val room = activeRoom
        activeRoom = null
        isCallAudioSession = false
        _roomFlow.value = null
        _localVideoTrack.value = null
        _remoteVideoTrack.value = null
        _remoteParticipantTiles.value = emptyList()
        _hasRemoteParticipant.value = false
        _isMicMuted.value = false
        _isCameraEnabled.value = false
        _callSignalMetrics.value = CallSignalMetrics()
        if (room != null) {
            runCatching { room.disconnect() }
            runCatching { room.release() }
        }
        com.example.audio.CallAudioCleanupHelper.resetSystemAudioState(appContext)
    }

    private fun refreshTrackSnapshots(room: Room) {
        val localPub = room.localParticipant.getTrackPublication(Track.Source.CAMERA)
        _localVideoTrack.value = if (localPub != null && !localPub.muted) localPub.track as? VideoTrack else null

        val remotes = room.remoteParticipants.values
        _hasRemoteParticipant.value = remotes.isNotEmpty()
        val tiles = remotes.mapNotNull { participant ->
            val videoPub = participant.getTrackPublication(Track.Source.CAMERA)
            val video = if (videoPub != null && !videoPub.muted) videoPub.track as? VideoTrack else null
            val audioPub = participant.getTrackPublication(Track.Source.MICROPHONE)
            val idStr = participant.identity?.value.orEmpty()
            val nameStr = participant.name?.takeIf { it.isNotBlank() } ?: "Guest"
            if (video != null || participant.videoTrackPublications.isNotEmpty()) {
                LiveRemoteParticipantTile(
                    identity = idStr,
                    name = nameStr,
                    videoTrack = video,
                    isMicMuted = audioPub?.muted ?: false
                )
            } else null
        }
        _remoteParticipantTiles.value = tiles
        _remoteVideoTrack.value = tiles.firstNotNullOfOrNull { it.videoTrack }
    }
}
