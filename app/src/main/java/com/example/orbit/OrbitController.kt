package com.example.orbit

import android.content.Context
import android.util.Log
import com.example.network.SupabaseClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.example.orbit.components.OrbitLivePrivatePresenceRegistry
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import java.time.Instant
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class OrbitController(
    private val context: Context,
    private val onSendChatInvite: (peerChatId: String, text: String) -> Unit,
    private val onToast: (String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val liveKit = OrbitLiveKitManager(context)

    private val _roomState = MutableStateFlow(OrbitRoomUiState())
    val roomState: StateFlow<OrbitRoomUiState> = _roomState.asStateFlow()

    private val _hostSettings = MutableStateFlow(OrbitHostSettings())
    val hostSettings: StateFlow<OrbitHostSettings> = _hostSettings.asStateFlow()

    private val _myOrbits = MutableStateFlow<List<OrbitHistoryRow>>(emptyList())
    val myOrbits: StateFlow<List<OrbitHistoryRow>> = _myOrbits.asStateFlow()

    private val _isLoadingMyOrbits = MutableStateFlow(false)
    val isLoadingMyOrbits: StateFlow<Boolean> = _isLoadingMyOrbits.asStateFlow()

    private val _liveOpenOrbits = MutableStateFlow<List<OrbitLiveOpenItem>>(emptyList())
    val liveOpenOrbits: StateFlow<List<OrbitLiveOpenItem>> = _liveOpenOrbits.asStateFlow()

    private val _isLoadingLiveOpenOrbits = MutableStateFlow(false)
    val isLoadingLiveOpenOrbits: StateFlow<Boolean> = _isLoadingLiveOpenOrbits.asStateFlow()

    private val _ongoingPrivateOrbits = MutableStateFlow<List<OrbitLivePrivateEntry>>(emptyList())
    val ongoingPrivateOrbits: StateFlow<List<OrbitLivePrivateEntry>> = _ongoingPrivateOrbits.asStateFlow()

    val ongoingPrivateOrbitsByPeerId: StateFlow<Map<String, List<OrbitLivePrivateEntry>>> = _ongoingPrivateOrbits
        .map { groupOngoingPrivateOrbitsByPeer(it) }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    private val _isLoadingOngoingPrivateOrbits = MutableStateFlow(false)
    val isLoadingOngoingPrivateOrbits: StateFlow<Boolean> = _isLoadingOngoingPrivateOrbits.asStateFlow()

    private val _ongoingPrivateOrbitsError = MutableStateFlow<String?>(null)
    val ongoingPrivateOrbitsError: StateFlow<String?> = _ongoingPrivateOrbitsError.asStateFlow()

    private val _hasSeenOrbitRingBubble = MutableStateFlow(false)
    val hasSeenOrbitRingBubble: StateFlow<Boolean> = _hasSeenOrbitRingBubble.asStateFlow()

    private val _isAppForegrounded = MutableStateFlow(true)
    val isAppForegrounded: StateFlow<Boolean> = _isAppForegrounded.asStateFlow()

    private val _pendingJoinCode = MutableStateFlow("")
    val pendingJoinCode: StateFlow<String> = _pendingJoinCode.asStateFlow()

    private val _preselectedPrivatePeerId = MutableStateFlow<String?>(null)
    val preselectedPrivatePeerId: StateFlow<String?> = _preselectedPrivatePeerId.asStateFlow()

    private val _preselectedPrivatePeerName = MutableStateFlow<String?>(null)
    val preselectedPrivatePeerName: StateFlow<String?> = _preselectedPrivatePeerName.asStateFlow()

    private val _preselectedPrivateChatId = MutableStateFlow<String?>(null)
    val preselectedPrivateChatId: StateFlow<String?> = _preselectedPrivateChatId.asStateFlow()

    private val _replayRoom = MutableStateFlow<OrbitRoom?>(null)
    val replayRoom: StateFlow<OrbitRoom?> = _replayRoom.asStateFlow()

    private val _replayParticipants = MutableStateFlow<List<OrbitParticipant>>(emptyList())
    val replayParticipants: StateFlow<List<OrbitParticipant>> = _replayParticipants.asStateFlow()

    private val _replayQueue = MutableStateFlow<List<OrbitQueueItem>>(emptyList())
    val replayQueue: StateFlow<List<OrbitQueueItem>> = _replayQueue.asStateFlow()

    private val _replayEvents = MutableStateFlow<List<OrbitEvent>>(emptyList())
    val replayEvents: StateFlow<List<OrbitEvent>> = _replayEvents.asStateFlow()

    private val _replayLikes = MutableStateFlow<List<OrbitCommentLike>>(emptyList())
    val replayLikes: StateFlow<List<OrbitCommentLike>> = _replayLikes.asStateFlow()

    private val _replayReactions = MutableStateFlow<List<OrbitReactionRow>>(emptyList())
    val replayReactions: StateFlow<List<OrbitReactionRow>> = _replayReactions.asStateFlow()

    // In-app Gallery Picker persistent selection & upload queue state
    private val _pendingPickerSelection = MutableStateFlow<List<OrbitLocalMediaItem>>(emptyList())
    val pendingPickerSelection: StateFlow<List<OrbitLocalMediaItem>> = _pendingPickerSelection.asStateFlow()

    private val _uploadQueueState = MutableStateFlow<List<OrbitUploadItemState>>(emptyList())
    val uploadQueueState: StateFlow<List<OrbitUploadItemState>> = _uploadQueueState.asStateFlow()

    private val _isUploadingMedia = MutableStateFlow(false)
    val isUploadingMedia: StateFlow<Boolean> = _isUploadingMedia.asStateFlow()

    private val _lastUploadBucket = MutableStateFlow<String?>(null)
    val lastUploadBucket: StateFlow<String?> = _lastUploadBucket.asStateFlow()

    private val _lastUploadError = MutableStateFlow<String?>(null)
    val lastUploadError: StateFlow<String?> = _lastUploadError.asStateFlow()

    private val _deleteReplayState = MutableStateFlow(OrbitCleanupActionState())
    val deleteReplayState: StateFlow<OrbitCleanupActionState> = _deleteReplayState.asStateFlow()

    private val _summaryCleanupState = MutableStateFlow(OrbitCleanupActionState())
    val summaryCleanupState: StateFlow<OrbitCleanupActionState> = _summaryCleanupState.asStateFlow()

    private val _toastEvent = MutableStateFlow<OrbitToastEvent?>(null)
    val toastEvent: StateFlow<OrbitToastEvent?> = _toastEvent.asStateFlow()

    // Music / Watch Together discovery & library state
    private val _userLibrary = MutableStateFlow<List<OrbitLibraryItem>>(emptyList())
    val userLibrary: StateFlow<List<OrbitLibraryItem>> = _userLibrary.asStateFlow()

    private val _recentMedia = MutableStateFlow<List<OrbitSearchResultItem>>(emptyList())
    val recentMedia: StateFlow<List<OrbitSearchResultItem>> = _recentMedia.asStateFlow()

    private val _trendingMedia = MutableStateFlow<List<OrbitSearchResultItem>>(emptyList())
    val trendingMedia: StateFlow<List<OrbitSearchResultItem>> = _trendingMedia.asStateFlow()

    private val _isLoadingDiscovery = MutableStateFlow(false)
    val isLoadingDiscovery: StateFlow<Boolean> = _isLoadingDiscovery.asStateFlow()

    // In-app Audio upload state (orbit-media bucket, 25 MB max)
    private val _isUploadingAudio = MutableStateFlow(false)
    val isUploadingAudio: StateFlow<Boolean> = _isUploadingAudio.asStateFlow()

    private val _audioUploadProgress = MutableStateFlow(0f)
    val audioUploadProgress: StateFlow<Float> = _audioUploadProgress.asStateFlow()

    private val _audioUploadError = MutableStateFlow<String?>(null)
    val audioUploadError: StateFlow<String?> = _audioUploadError.asStateFlow()

    private val _audioUploadItem = MutableStateFlow<OrbitLocalAudioItem?>(null)
    val audioUploadItem: StateFlow<OrbitLocalAudioItem?> = _audioUploadItem.asStateFlow()

    // Mic ducking signal derived from real LiveKit speaking states
    val isAnySpeakerActive: StateFlow<Boolean> = liveKit.speakingStates
        .map { states -> states.values.any { it.isSpeaking } }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000L), false)

    // MegaChat Posts in Orbit state
    private val _pendingInitialPost = MutableStateFlow<OrbitResolvedPost?>(null)
    val pendingInitialPost: StateFlow<OrbitResolvedPost?> = _pendingInitialPost.asStateFlow()

    private val _resolvedPostsCache = MutableStateFlow<Map<String, OrbitPostLookupResult>>(emptyMap())
    val resolvedPostsCache: StateFlow<Map<String, OrbitPostLookupResult>> = _resolvedPostsCache.asStateFlow()

    fun setPendingInitialPost(post: OrbitResolvedPost?) {
        _pendingInitialPost.value = post
    }

    fun clearPendingInitialPost() {
        _pendingInitialPost.value = null
    }

    fun ensurePostResolved(item: OrbitQueueItem, forceRefresh: Boolean = false) {
        val pid = item.postId?.trim().orEmpty()
        if (pid.isBlank()) return
        val cacheKey = "$pid::${currentUserId.ifBlank { "guest" }}"
        val existing = _resolvedPostsCache.value[cacheKey]
        if (!forceRefresh && (existing is OrbitPostLookupResult.Loaded || existing is OrbitPostLookupResult.Loading)) {
            return
        }
        _resolvedPostsCache.update { it + (cacheKey to OrbitPostLookupResult.Loading) }
        scope.launch {
            val result = OrbitMegaChatPostApi.fetchPostById(
                postId = pid,
                currentUserId = currentUserId,
                queueHasPublicSnapshot = item.hasPublicSnapshot
            )
            _resolvedPostsCache.update { it + (cacheKey to result) }
        }
    }

    fun lookupPostCache(item: OrbitQueueItem): OrbitPostLookupResult? {
        val pid = item.postId?.trim().orEmpty()
        if (pid.isBlank()) return null
        val cacheKey = "$pid::${currentUserId.ifBlank { "guest" }}"
        return _resolvedPostsCache.value[cacheKey]
    }

    fun syncCurrentMediaIndex(index: Int) {
        val room = _roomState.value.room ?: return
        if (!canControlMedia()) return
        val safeIdx = index.coerceAtLeast(0)
        if (room.currentMediaIndex == safeIdx) return
        _roomState.update { prev ->
            prev.copy(room = prev.room?.copy(currentMediaIndex = safeIdx))
        }
        scope.launch {
            OrbitApi.updateRoomMediaIndex(room.id, safeIdx)
        }
    }

    /**
     * Starts a new Open (or Private) Orbit immediately with a MegaChat post as current media
     * (`current_queue_id` set and `current_media_index = 0`) with zero extra manual step.
     */
    fun startOrbitWithPost(
        post: OrbitResolvedPost,
        type: String,
        invitedPeerId: String? = null,
        invitedPeerName: String? = null,
        invitedPeerChatId: String? = null,
        onEntered: (OrbitRoom) -> Unit,
        onError: (String) -> Unit
    ) {
        val meta = OrbitMegaChatPostApi.toOrbitMediaMetadata(post)
        val isPrivate = type.equals("private", ignoreCase = true)
        val roomTitle = when {
            isPrivate && !invitedPeerName.isNullOrBlank() -> "Orbit with $invitedPeerName"
            !post.isPrivate && !meta.title.isNullOrBlank() -> meta.title.take(48)
            else -> "${currentUserName.ifBlank { "Host" }}'s ${if (isPrivate) "Private" else "Open"} Orbit"
        }
        val mode = when (post.mediaType) {
            "video" -> "watch"
            else -> "look"
        }
        createAndEnterOrbit(
            type = if (isPrivate) "private" else "open",
            mode = mode,
            title = roomTitle,
            themeId = "nebula_purple",
            allowGuests = if (isPrivate) false else hostSettings.value.defaultAllowGuests,
            joinRequests = if (isPrivate) false else hostSettings.value.defaultJoinRequests,
            allowComments = hostSettings.value.defaultAllowComments,
            allowReactions = hostSettings.value.defaultAllowReactions,
            guestsCanSuggest = hostSettings.value.defaultGuestsCanSuggest,
            saveReplay = hostSettings.value.defaultSaveReplay,
            expiryHours = if (isPrivate) 24 else hostSettings.value.defaultLinkExpiryHours,
            initialMedia = meta,
            initialMediaNote = "",
            invitedPeerId = if (isPrivate) invitedPeerId else null,
            invitedPeerChatId = if (isPrivate) invitedPeerChatId else null,
            sendInviteInChat = isPrivate && !invitedPeerChatId.isNullOrBlank(),
            onEntered = { room ->
                clearPendingInitialPost()
                onEntered(room)
            },
            onError = onError
        )
    }

    /**
     * Adds a MegaChat post as the active playing item in one of the current user's live hosted Orbits
     * and enters that room immediately.
     */
    fun addPostToLiveOrbitAndEnter(
        roomId: String,
        post: OrbitResolvedPost,
        onEntered: (OrbitRoom) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = currentUserId
        if (uid.isBlank()) {
            onError("Please sign in to add a post to your Orbit.")
            return
        }
        scope.launch {
            val inv = OrbitApi.fetchActiveInviteForRoom(roomId).getOrNull()
            if (inv == null) {
                onError("Could not find an active invite for that Orbit.")
                return@launch
            }
            val meta = OrbitMegaChatPostApi.toOrbitMediaMetadata(post)
            val inserted = OrbitApi.insertQueueItem(
                roomId = roomId,
                url = meta.url,
                source = meta.source,
                title = meta.title,
                thumbnailUrl = meta.thumbnailUrl,
                durationSeconds = meta.durationSeconds,
                note = null,
                addedBy = uid,
                addedByGuestId = null,
                position = 0,
                status = "playing",
                artist = meta.artist,
                externalId = meta.externalId,
                postId = meta.postId,
                postAuthorUsername = meta.postAuthorUsername,
                postMediaType = meta.postMediaType,
                isPrivatePost = meta.isPrivatePost
            ).getOrElse { err ->
                onError(err.message ?: "Could not add post to Orbit")
                return@launch
            }
            OrbitApi.updateRoom(
                roomId,
                buildJsonObject {
                    put("current_queue_id", inserted.id)
                    put("current_media_index", 0)
                    put("playback_state", if (post.mediaType == "video") "playing" else "paused")
                    put("playback_position_seconds", 0.0)
                    put("playback_updated_at", Instant.now().toString())
                }
            )
            val joinRes = OrbitApi.invokeOrbitJoin(code = inv.code, guestId = null, guestName = null)
            val joinedRoom = joinRes.room ?: OrbitApi.fetchRoom(roomId).getOrNull()
            if (joinedRoom == null) {
                onError(joinRes.errorMessage ?: "Could not enter that Orbit")
                return@launch
            }
            activeRoomCode = inv.code
            applyJoinedRoom(
                room = joinedRoom,
                invite = inv,
                self = joinRes.participant,
                lkUrl = joinRes.livekitUrl,
                lkToken = joinRes.livekitToken,
                lkRoomName = joinRes.livekitRoomName
            )
            hydrateRoomData(joinedRoom.id)
            subscribeRealtime(joinedRoom.id)
            emitToast(if (meta.isPrivatePost) "Post added to Orbit" else "Now playing post in Orbit")
            onEntered(joinedRoom)
        }
    }

    private var activeAudioUploadJob: Job? = null
    private var lastAutoAdvancedQueueId: String? = null
    private var activeUploadJob: Job? = null
    private var lastUploadPlayNow: Boolean = true
    private var lastUploadNote: String = ""
    private var lastUploadDataSaver: Boolean = false

    private var realtimeChannels: List<SupabaseClient.SupabaseChannel> = emptyList()
    private var subscribedRoomId: String? = null
    private var ongoingPrivateChannels: List<SupabaseClient.SupabaseChannel> = emptyList()
    private var subscribedOngoingPrivateUserId: String? = null
    private var ongoingPrivateRefreshDebounceJob: Job? = null
    private var ongoingPrivateExpiryJob: Job? = null
    private var themeUpdateJob: Job? = null
    private var previousThemeBeforeOptimistic: String? = null
    private var alertDismissJob: Job? = null
    private var toastSeq: Long = 0L
    private var hostSettingsVersion: Long = 0L
    private var activeRoomCode: String = ""
    private var currentUserId: String = ""
    private var currentUserName: String = ""
    private var currentUserAvatar: String = ""
    private var lastKnownCanSpeak: Boolean = false
    private val orbitPushSentRoomIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    // Live Reactions state: 600ms batching, offline queue, deduped remote bursts, double-tap comment like lock
    private val reactionPendingBatch = mutableMapOf<String, Int>()
    private val reactionInFlightAmounts = mutableMapOf<String, Int>()
    private val knownRemoteActorReactionCounts = mutableMapOf<String, Int>()
    private val recentBroadcastCredits = mutableMapOf<String, Int>()
    private val reactionActorProfilesRequested = mutableSetOf<String>()
    private val commentLikeInFlight = mutableSetOf<String>()
    private var reactionFlushJob: Job? = null
    private var reactionBroadcastChannel: SupabaseClient.SupabaseChannel? = null
    private var reactionFloatSeq: Long = 0L
    private var reactionRoomId: String? = null

    // Host-authoritative seek & playback sync refs
    private val isSeekingRef = AtomicBoolean(false)
    private val lastSeekAtRef = AtomicLong(0L)
    private val lastAppliedSeqRef = AtomicLong(0L)
    private val localPlaybackSeqRef = AtomicLong(0L)

    private val _isHostSeeking = MutableStateFlow(false)
    val isHostSeeking: StateFlow<Boolean> = _isHostSeeking.asStateFlow()

    private val _playbackSyncEvent = MutableStateFlow<OrbitPlaybackSyncState?>(null)
    val playbackSyncEvent: StateFlow<OrbitPlaybackSyncState?> = _playbackSyncEvent.asStateFlow()

    fun setHostSeeking(seeking: Boolean) {
        isSeekingRef.set(seeking)
        _isHostSeeking.value = seeking
    }

    private fun selfPlaybackActorKey(): String =
        currentUserId.takeIf { it.isNotBlank() }
            ?: "guest:${OrbitGuestPrefs.getOrCreateGuestId(context)}"

    private fun mergeRoomPreservingHostPlayback(prev: OrbitRoom?, fresh: OrbitRoom): OrbitRoom {
        if (prev == null || prev.id != fresh.id) return fresh
        if (prev.currentQueueId != fresh.currentQueueId) return fresh
        val freshUpdatedMs = parseOrbitIsoMs(fresh.playbackUpdatedAt)
        val shouldPreserve = when {
            isSeekingRef.get() -> true
            isHost() -> true
            canControlMedia() && lastSeekAtRef.get() > 0L && freshUpdatedMs <= lastSeekAtRef.get() -> true
            else -> false
        }
        return if (shouldPreserve) {
            fresh.copy(
                playbackState = prev.playbackState,
                playbackPositionSeconds = prev.playbackPositionSeconds,
                playbackUpdatedAt = prev.playbackUpdatedAt
            )
        } else {
            fresh
        }
    }

    private fun applyIncomingPlaybackSync(
        positionSeconds: Double,
        isPlaying: Boolean,
        updatedAtMs: Long,
        updatedBy: String,
        seq: Long,
        isHostSeek: Boolean
    ) {
        val room = _roomState.value.room ?: return
        if (isSeekingRef.get()) return
        if (isHost()) return
        val selfKey = selfPlaybackActorKey()
        if (updatedBy.isNotBlank() && updatedBy == selfKey) return
        if (seq > 0L) {
            if (seq <= lastAppliedSeqRef.get()) return
        } else if (updatedAtMs > 0L && updatedAtMs <= lastSeekAtRef.get()) {
            return
        }
        val effectiveUpdatedMs = if (updatedAtMs > 0L) updatedAtMs else System.currentTimeMillis()
        if (seq > 0L) lastAppliedSeqRef.set(seq)
        lastSeekAtRef.set(maxOf(lastSeekAtRef.get(), effectiveUpdatedMs))
        val safePos = positionSeconds.coerceAtLeast(0.0)
        val updatedIso = Instant.ofEpochMilli(effectiveUpdatedMs).toString()
        _roomState.update { prev ->
            val cur = prev.room ?: return@update prev
            if (cur.id != room.id) return@update prev
            prev.copy(
                room = cur.copy(
                    playbackPositionSeconds = safePos,
                    playbackState = if (isPlaying) "playing" else "paused",
                    playbackUpdatedAt = updatedIso
                )
            )
        }
        _playbackSyncEvent.value = OrbitPlaybackSyncState(
            roomId = room.id,
            positionSeconds = safePos,
            isPlaying = isPlaying,
            updatedAtMs = effectiveUpdatedMs,
            updatedBy = updatedBy,
            seq = seq,
            isHostSeek = isHostSeek
        )
    }

    /**
     * Fire-and-forget call to `send-orbit-push` strictly for Open Orbits that are `status=live`.
     * Called strictly AFTER the open invite row has been created so payload always includes `invite_code`.
     * Never blocks entering Orbit, never shows push errors to the host, and deduplicates locally once per room.
     */
    private fun maybeSendOpenOrbitPushFireAndForget(
        room: OrbitRoom,
        inviteCode: String,
        hostAvatarUrl: String
    ) {
        val roomId = room.id.trim()
        if (roomId.isBlank()) return
        if (room.isPrivate || !room.type.equals("open", ignoreCase = true)) return
        if (!room.status.equals("live", ignoreCase = true)) return
        if (!orbitPushSentRoomIds.add(roomId)) return
        scope.launch {
            OrbitApi.invokeSendOrbitPush(
                orbitId = roomId,
                inviteCode = inviteCode.trim(),
                orbitType = room.type,
                hostId = room.hostId.ifBlank { currentUserId },
                hostAvatarUrl = hostAvatarUrl.trim()
            ).onSuccess {
                Log.i(TAG, "send-orbit-push invoked successfully for open orbit=$roomId code=$inviteCode")
            }.onFailure { err ->
                Log.w(TAG, "send-orbit-push failed for orbit=$roomId: ${err.message}")
            }
        }
    }

    private sealed class ResolvedUuidRoomOutcome {
        data class Ready(val room: OrbitRoom, val inviteCode: String) : ResolvedUuidRoomOutcome()
        data class Ended(val room: OrbitRoom) : ResolvedUuidRoomOutcome()
        data class PrivateDenied(val room: OrbitRoom?) : ResolvedUuidRoomOutcome()
        data object Offline : ResolvedUuidRoomOutcome()
        data object NotFound : ResolvedUuidRoomOutcome()
        data class Error(val code: String, val message: String) : ResolvedUuidRoomOutcome()
    }

    private suspend fun resolveRoomByUuidForViewer(roomId: String): ResolvedUuidRoomOutcome {
        val cleanId = roomId.trim().lowercase(Locale.US)
        if (!OrbitInviteCodeHelper.isUuid(cleanId)) {
            return ResolvedUuidRoomOutcome.NotFound
        }
        val roomResult = OrbitApi.fetchRoom(cleanId)
        val roomErr = roomResult.exceptionOrNull()
        if (roomErr != null) {
            return if (OrbitApi.isOrbitOfflineException(roomErr)) {
                ResolvedUuidRoomOutcome.Offline
            } else {
                ResolvedUuidRoomOutcome.Error("unknown", roomErr.message ?: friendlyOrbitError("unknown").second)
            }
        }
        val room = roomResult.getOrNull() ?: return ResolvedUuidRoomOutcome.NotFound
        if (room.status.equals("ended", ignoreCase = true)) {
            return ResolvedUuidRoomOutcome.Ended(room)
        }

        val viewerUid = currentUserId.trim()
        if (room.isPrivate) {
            val isHost = viewerUid.isNotBlank() && room.hostId.equals(viewerUid, ignoreCase = true)
            val inviteRes = OrbitApi.fetchActiveInviteForRoom(room.id)
            if (inviteRes.isFailure && OrbitApi.isOrbitOfflineException(inviteRes.exceptionOrNull())) {
                return ResolvedUuidRoomOutcome.Offline
            }
            val activeInvite = inviteRes.getOrNull()?.takeIf { !it.isRevoked && !it.isExpired }
            val isInvitedUser = viewerUid.isNotBlank() &&
                activeInvite?.invitedUserId?.equals(viewerUid, ignoreCase = true) == true
            val participantsRes = if (!isHost && !isInvitedUser && viewerUid.isNotBlank()) {
                OrbitApi.fetchParticipants(room.id)
            } else null
            if (participantsRes?.isFailure == true && OrbitApi.isOrbitOfflineException(participantsRes.exceptionOrNull())) {
                return ResolvedUuidRoomOutcome.Offline
            }
            val selfPart = participantsRes?.getOrNull()
                ?.firstOrNull { it.userId.equals(viewerUid, ignoreCase = true) }
            val isPermittedParticipant = selfPart != null &&
                !selfPart.status.equals("kicked", ignoreCase = true) &&
                !selfPart.status.equals("declined", ignoreCase = true)

            if (!isHost && !isInvitedUser && !isPermittedParticipant) {
                return ResolvedUuidRoomOutcome.PrivateDenied(room)
            }
            val resolvedCode = activeInvite?.code?.takeIf { it.isNotBlank() }
                ?: if (isHost) {
                    val freshCode = OrbitInviteCodeHelper.generatePrivateCode()
                    OrbitApi.createInvite(
                        roomId = room.id,
                        code = freshCode,
                        invitedUserId = null,
                        expiresAt = room.inviteExpiresAt
                    ).getOrNull()?.code ?: freshCode
                } else {
                    return ResolvedUuidRoomOutcome.Error("invite_not_found", friendlyOrbitError("invite_not_found").second)
                }
            return ResolvedUuidRoomOutcome.Ready(room, resolvedCode)
        }

        // Open & live Orbit: any signed-in user can enter
        var inviteRes = OrbitApi.fetchActiveInviteForRoom(room.id)
        if (inviteRes.isFailure && OrbitApi.isOrbitOfflineException(inviteRes.exceptionOrNull())) {
            return ResolvedUuidRoomOutcome.Offline
        }
        var activeInvite = inviteRes.getOrNull()?.takeIf { !it.isRevoked && !it.isExpired }
        if (activeInvite == null) {
            // Brief retry in case room creation committed slightly before invite row
            delay(300L)
            inviteRes = OrbitApi.fetchActiveInviteForRoom(room.id)
            if (inviteRes.isFailure && OrbitApi.isOrbitOfflineException(inviteRes.exceptionOrNull())) {
                return ResolvedUuidRoomOutcome.Offline
            }
            activeInvite = inviteRes.getOrNull()?.takeIf { !it.isRevoked && !it.isExpired }
        }
        val code = activeInvite?.code?.takeIf { it.isNotBlank() }
            ?: if (viewerUid.isNotBlank() && room.hostId.equals(viewerUid, ignoreCase = true)) {
                val freshCode = OrbitInviteCodeHelper.generateOpenCode()
                OrbitApi.createInvite(
                    roomId = room.id,
                    code = freshCode,
                    invitedUserId = null,
                    expiresAt = room.inviteExpiresAt
                ).getOrNull()?.code ?: freshCode
            } else {
                // Open live room exists even if invite lookup wasn't readable; pass room.id to orbit-join fallback
                room.id
            }
        return ResolvedUuidRoomOutcome.Ready(room, code)
    }

    /**
     * Resolves an `orbit_live` notification tap or link directly into the live Orbit room (`onJoinedRoom`):
     * - Supports all 4 formats (`orb_p_`, `orb_o_`, raw Orbit UUID, or full invite/deep link).
     * - Never sends a valid tap to the "Enter an Orbit invite" paste screen.
     * - Enforces Private Orbit permissions (UUID never bypasses private access).
     * - Opens ended summary for ended rooms, offline retry toast when offline, or error toast when invalid.
     */
    fun resolveOrbitNotificationTap(
        orbitId: String,
        rawCode: String,
        rawDeepLink: String,
        rawUrl: String,
        onAlreadyInRoom: () -> Unit,
        onJoinedRoom: (OrbitRoom) -> Unit,
        onWaitingApproval: () -> Unit,
        onOpenEndedSummary: (OrbitRoom) -> Unit,
        onNavigateManualJoin: () -> Unit,
        onError: (code: String, message: String) -> Unit
    ) {
        val cleanId = orbitId.trim().takeIf { OrbitInviteCodeHelper.isUuid(it) }.orEmpty()
        val parsedFromText = listOf(rawCode, rawDeepLink, rawUrl, orbitId)
            .map { OrbitInviteCodeHelper.parseJoinTarget(it) }
        val explicitInviteCode = parsedFromText
            .firstOrNull { it.kind == OrbitInviteCodeHelper.OrbitJoinTargetKind.INVITE_CODE }
            ?.normalizedValue
            .orEmpty()
        val targetUuid = cleanId.ifBlank {
            parsedFromText.firstOrNull { it.kind == OrbitInviteCodeHelper.OrbitJoinTargetKind.ORBIT_UUID }
                ?.normalizedValue
                .orEmpty()
        }

        val activeRoom = _roomState.value.room
        if (activeRoom != null && activeRoom.isLive) {
            val sameById = targetUuid.isNotBlank() && activeRoom.id.equals(targetUuid, ignoreCase = true)
            val sameByCode = explicitInviteCode.isNotBlank() && activeRoomCode.equals(explicitInviteCode, ignoreCase = true)
            if (sameById || sameByCode) {
                onAlreadyInRoom()
                return
            }
        }

        if (explicitInviteCode.isBlank() && targetUuid.isBlank()) {
            onNavigateManualJoin()
            return
        }

        scope.launch {
            if (explicitInviteCode.isNotBlank()) {
                val invRes = OrbitApi.fetchInviteByCode(explicitInviteCode)
                if (invRes.isFailure && OrbitApi.isOrbitOfflineException(invRes.exceptionOrNull())) {
                    onError("network_error", friendlyOrbitError("network_error").second)
                    return@launch
                }
                val invite = invRes.getOrNull()
                if (invite != null) {
                    val rmRes = OrbitApi.fetchRoom(invite.roomId)
                    if (rmRes.isFailure && OrbitApi.isOrbitOfflineException(rmRes.exceptionOrNull())) {
                        onError("network_error", friendlyOrbitError("network_error").second)
                        return@launch
                    }
                    val rm = rmRes.getOrNull()
                    if (rm != null && rm.status.equals("ended", ignoreCase = true)) {
                        openEndedSummaryForRoom(rm, onOpenEndedSummary)
                        return@launch
                    }
                }
                joinByCodeInternal(
                    rawCodeOrLink = explicitInviteCode,
                    guestNameInput = "",
                    isLoggedIn = currentUserId.isNotBlank(),
                    onJoined = onJoinedRoom,
                    onWaiting = onWaitingApproval,
                    onError = { errCode, msg, errRoom ->
                        if (errCode.equals("orbit_ended", ignoreCase = true) && errRoom != null) {
                            scope.launch { openEndedSummaryForRoom(errRoom, onOpenEndedSummary) }
                        } else {
                            onError(errCode, msg)
                        }
                    }
                )
                return@launch
            }

            when (val outcome = resolveRoomByUuidForViewer(targetUuid)) {
                is ResolvedUuidRoomOutcome.Ready -> {
                    joinByCodeInternal(
                        rawCodeOrLink = outcome.inviteCode,
                        guestNameInput = "",
                        isLoggedIn = currentUserId.isNotBlank(),
                        onJoined = onJoinedRoom,
                        onWaiting = onWaitingApproval,
                        onError = { errCode, msg, errRoom ->
                            if (errCode.equals("orbit_ended", ignoreCase = true) && errRoom != null) {
                                scope.launch { openEndedSummaryForRoom(errRoom, onOpenEndedSummary) }
                            } else {
                                onError(errCode, msg)
                            }
                        }
                    )
                }
                is ResolvedUuidRoomOutcome.Ended -> {
                    openEndedSummaryForRoom(outcome.room, onOpenEndedSummary)
                }
                is ResolvedUuidRoomOutcome.PrivateDenied -> {
                    onError("orbit_private", "This Orbit is private")
                }
                is ResolvedUuidRoomOutcome.Offline -> {
                    onError("network_error", friendlyOrbitError("network_error").second)
                }
                is ResolvedUuidRoomOutcome.NotFound -> {
                    onError("invite_not_found", friendlyOrbitError("invite_not_found").second)
                }
                is ResolvedUuidRoomOutcome.Error -> {
                    onError(outcome.code, outcome.message)
                }
            }
        }
    }

    private suspend fun openEndedSummaryForRoom(
        endedRoom: OrbitRoom,
        onOpenEndedSummary: (OrbitRoom) -> Unit
    ) {
        val endedQueue = OrbitApi.fetchQueue(endedRoom.id).getOrDefault(emptyList())
        _roomState.update {
            it.copy(
                lastSummaryRoom = endedRoom,
                lastSummaryQueue = endedQueue,
                errorCode = null,
                errorMessage = null
            )
        }
        onOpenEndedSummary(endedRoom)
    }

    companion object {
        private const val TAG = "MEGA_ORBIT_CTRL"
    }

    private fun emitToast(message: String) {
        val clean = message.trim()
        if (clean.isBlank()) return
        _toastEvent.value = OrbitToastEvent(id = ++toastSeq, message = clean)
        onToast(clean)
    }

    fun consumeToastEvent(id: Long) {
        _toastEvent.update { cur -> if (cur?.id == id) null else cur }
    }

    fun updateViewerIdentity(userId: String, name: String, avatar: String) {
        val resolvedUid = userId.takeIf { SupabaseClient.isValidUuid(it) }.orEmpty()
        val prevUid = currentUserId
        val changed = resolvedUid != prevUid
        val switchingAwayFromSignedInUser = prevUid.isNotBlank() && changed
        currentUserId = resolvedUid
        currentUserName = name.ifBlank { "Me" }
        currentUserAvatar = avatar
        if (switchingAwayFromSignedInUser) {
            unsubscribeRealtime()
            unsubscribeOngoingPrivateOrbits()
            liveKit.disconnect()
            activeRoomCode = ""
            orbitPushSentRoomIds.clear()
            _pendingJoinCode.value = ""
            _roomState.value = OrbitRoomUiState()
            _ongoingPrivateOrbits.value = emptyList()
            OrbitLivePrivatePresenceRegistry.clear()
            com.example.ui.components.MegaCallNotificationHelper.cancelOrbitLiveNotifications(context)
        }
        if (currentUserId.isNotBlank()) {
            val cached = OrbitSettingsLocalCache.load(context, currentUserId)
            if (cached != null) {
                _hostSettings.value = cached
            } else if (changed) {
                _hostSettings.value = OrbitHostSettings(userId = currentUserId)
            }
            _hasSeenOrbitRingBubble.value = OrbitPrivateRingPrefs.hasSeenLearningBubble(context, currentUserId)
            if (changed || subscribedOngoingPrivateUserId != currentUserId) {
                subscribeOngoingPrivateOrbits(currentUserId)
                refreshOngoingPrivateOrbits(showLoading = _ongoingPrivateOrbits.value.isEmpty())
            }
        } else {
            hostSettingsVersion++
            _hostSettings.value = OrbitHostSettings()
            _hasSeenOrbitRingBubble.value = true
            _ongoingPrivateOrbits.value = emptyList()
            OrbitLivePrivatePresenceRegistry.clear()
            _ongoingPrivateOrbitsError.value = null
            _isLoadingOngoingPrivateOrbits.value = false
            unsubscribeOngoingPrivateOrbits()
            unsubscribeRealtime()
            liveKit.disconnect()
            activeRoomCode = ""
            orbitPushSentRoomIds.clear()
            _roomState.value = OrbitRoomUiState()
            com.example.ui.components.MegaCallNotificationHelper.cancelOrbitLiveNotifications(context)
        }
    }

    fun markAppForegrounded(foreground: Boolean) {
        _isAppForegrounded.value = foreground
    }

    fun markOrbitRingBubbleSeen() {
        val uid = currentUserId
        if (uid.isNotBlank()) {
            OrbitPrivateRingPrefs.markLearningBubbleSeen(context, uid)
        }
        _hasSeenOrbitRingBubble.value = true
    }

    fun viewerUserIdOrEmpty(): String = currentUserId

    fun isRoomHost(room: OrbitRoom?, explicitUserId: String = ""): Boolean {
        if (room == null || room.hostId.isBlank()) return false
        val uid = explicitUserId.takeIf { it.isNotBlank() } ?: currentUserId
        return uid.isNotBlank() && room.hostId == uid
    }

    fun clearDeleteReplayError() {
        _deleteReplayState.update { it.copy(lastErrorRoomId = null, lastErrorMessage = null) }
    }

    fun clearSummaryCleanupError() {
        _summaryCleanupState.update { it.copy(lastErrorRoomId = null, lastErrorMessage = null) }
    }

    @androidx.annotation.VisibleForTesting
    internal fun seedRoomStateForTest(
        room: OrbitRoom?,
        queue: List<OrbitQueueItem> = emptyList(),
        myOrbits: List<OrbitHistoryRow> = _myOrbits.value,
        replayRoom: OrbitRoom? = _replayRoom.value,
        replayQueue: List<OrbitQueueItem> = _replayQueue.value,
        lastSummaryRoom: OrbitRoom? = _roomState.value.lastSummaryRoom,
        lastSummaryQueue: List<OrbitQueueItem> = _roomState.value.lastSummaryQueue
    ) {
        _myOrbits.value = myOrbits
        _replayRoom.value = replayRoom
        _replayQueue.value = replayQueue
        _roomState.update {
            it.copy(
                room = room,
                queue = queue,
                lastSummaryRoom = lastSummaryRoom,
                lastSummaryQueue = lastSummaryQueue
            )
        }
    }

    fun setPendingJoinCode(rawCodeOrLink: String) {
        _pendingJoinCode.value = OrbitInviteCodeHelper.extractCode(rawCodeOrLink)
    }

    fun setPreselectedPrivatePeer(peerId: String?, peerName: String?, chatId: String?) {
        _preselectedPrivatePeerId.value = peerId?.takeIf { it.isNotBlank() }
        _preselectedPrivatePeerName.value = peerName?.takeIf { it.isNotBlank() }
        _preselectedPrivateChatId.value = chatId?.takeIf { it.isNotBlank() }
    }

    fun clearRoomError() {
        _roomState.update { it.copy(errorCode = null, errorMessage = null, rlsDiagnostic = null) }
    }

    fun loadHostSettings(force: Boolean = false) {
        val uid = currentUserId
        if (uid.isBlank()) return
        val startVersion = hostSettingsVersion
        if (force || _hostSettings.value.userId.isBlank()) {
            OrbitSettingsLocalCache.load(context, uid)?.let { _hostSettings.value = it }
        }
        scope.launch {
            OrbitApi.fetchHostSettings(uid).onSuccess { loaded ->
                if (hostSettingsVersion != startVersion || currentUserId != uid) return@onSuccess
                val resolved = loaded.copy(userId = uid)
                _hostSettings.value = resolved
                OrbitSettingsLocalCache.save(context, resolved)
            }.onFailure { err ->
                Log.w(TAG, "fetchHostSettings failed: ${err.message}")
            }
        }
    }

    fun saveHostSettings(updated: OrbitHostSettings) {
        val uid = currentUserId
        if (uid.isBlank()) {
            emitToast("Sign in to save Orbit settings")
            return
        }
        val saveVersion = ++hostSettingsVersion
        val toSave = updated.copy(userId = uid)
        _hostSettings.value = toSave
        OrbitSettingsLocalCache.save(context, toSave)
        scope.launch {
            OrbitApi.upsertHostSettings(toSave).onSuccess { saved ->
                if (hostSettingsVersion != saveVersion || currentUserId != uid) return@onSuccess
                val resolved = saved.copy(
                    userId = uid,
                    defaultLinkExpiryHours = toSave.defaultLinkExpiryHours
                )
                _hostSettings.value = resolved
                OrbitSettingsLocalCache.save(context, resolved)
            }.onFailure { err ->
                if (hostSettingsVersion == saveVersion) {
                    emitToast("Could not save Orbit settings: ${err.message}")
                }
            }
        }
    }

    fun loadMyOrbits(showErrorToast: Boolean = true) {
        val uid = currentUserId
        if (uid.isBlank()) {
            _myOrbits.value = emptyList()
            return
        }
        _isLoadingMyOrbits.value = true
        scope.launch {
            OrbitApi.fetchMyOrbits(uid).onSuccess { list ->
                _myOrbits.value = list
            }.onFailure { err ->
                if (showErrorToast) {
                    onToast("Could not load My Orbits: ${err.message}")
                }
            }
            _isLoadingMyOrbits.value = false
        }
    }

    fun loadLiveOpenOrbits(connectedUserIds: Set<String> = emptySet()) {
        _isLoadingLiveOpenOrbits.value = true
        scope.launch {
            OrbitApi.fetchLiveOpenOrbits(
                currentUserId = currentUserId,
                connectedUserIds = connectedUserIds
            ).onSuccess { list ->
                _liveOpenOrbits.value = list
            }.onFailure { err ->
                Log.w(TAG, "fetchLiveOpenOrbits failed: ${err.message}")
            }
            _isLoadingLiveOpenOrbits.value = false
        }
    }

    fun refreshOngoingPrivateOrbits(showLoading: Boolean = true) {
        val uid = currentUserId
        if (uid.isBlank()) {
            _ongoingPrivateOrbits.value = emptyList()
            OrbitLivePrivatePresenceRegistry.clear()
            _ongoingPrivateOrbitsError.value = null
            _isLoadingOngoingPrivateOrbits.value = false
            ongoingPrivateExpiryJob?.cancel()
            ongoingPrivateExpiryJob = null
            return
        }
        if (showLoading) {
            _isLoadingOngoingPrivateOrbits.value = true
        }
        scope.launch {
            OrbitApi.fetchMyOngoingPrivateOrbits(uid).onSuccess { list ->
                if (currentUserId != uid) return@onSuccess
                _ongoingPrivateOrbits.value = list
                OrbitLivePrivatePresenceRegistry.updateFromOngoingEntries(list, uid)
                _ongoingPrivateOrbitsError.value = null
                scheduleOngoingPrivateExpirySweep(list)
            }.onFailure { err ->
                if (currentUserId != uid) return@onFailure
                Log.w(TAG, "fetchMyOngoingPrivateOrbits failed: ${err.message}")
                _ongoingPrivateOrbitsError.value = err.message ?: "Could not load ongoing private Orbits"
            }
            _isLoadingOngoingPrivateOrbits.value = false
        }
    }

    private fun scheduleOngoingPrivateOrbitsRefreshDebounced() {
        ongoingPrivateRefreshDebounceJob?.cancel()
        ongoingPrivateRefreshDebounceJob = scope.launch {
            delay(250L)
            refreshOngoingPrivateOrbits(showLoading = false)
        }
    }

    private fun scheduleOngoingPrivateExpirySweep(entries: List<OrbitLivePrivateEntry>) {
        ongoingPrivateExpiryJob?.cancel()
        val nowMs = System.currentTimeMillis()
        val earliestExpMs = entries
            .mapNotNull { entry ->
                parseOrbitIsoMs(entry.room.inviteExpiresAt).takeIf { it > 0L }
            }
            .minOrNull() ?: return
        val waitMs = (earliestExpMs - nowMs + 1000L).coerceAtLeast(1000L)
        if (waitMs > 24L * 3600L * 1000L) return
        ongoingPrivateExpiryJob = scope.launch {
            delay(waitMs)
            refreshOngoingPrivateOrbits(showLoading = false)
        }
    }

    private fun subscribeOngoingPrivateOrbits(userId: String) {
        if (subscribedOngoingPrivateUserId == userId && ongoingPrivateChannels.isNotEmpty()) return
        unsubscribeOngoingPrivateOrbits()
        if (userId.isBlank()) return
        subscribedOngoingPrivateUserId = userId
        ongoingPrivateChannels = OrbitApi.subscribeOngoingPrivateOrbitsRealtime(
            myUserId = userId,
            onChanged = { scheduleOngoingPrivateOrbitsRefreshDebounced() }
        )
    }

    private fun unsubscribeOngoingPrivateOrbits() {
        ongoingPrivateRefreshDebounceJob?.cancel()
        ongoingPrivateRefreshDebounceJob = null
        ongoingPrivateExpiryJob?.cancel()
        ongoingPrivateExpiryJob = null
        ongoingPrivateChannels.forEach { ch -> runCatching { ch.unsubscribe() } }
        ongoingPrivateChannels = emptyList()
        subscribedOngoingPrivateUserId = null
    }

    fun removeOngoingPrivateRoomLocally(roomId: String) {
        if (roomId.isBlank()) return
        val nextList = _ongoingPrivateOrbits.value.filterNot { it.room.id == roomId }
        _ongoingPrivateOrbits.value = nextList
        OrbitLivePrivatePresenceRegistry.updateFromOngoingEntries(nextList, currentUserId)
    }

    fun enterOrJoinLivePrivateOrbit(
        entry: OrbitLivePrivateEntry,
        onJoined: (OrbitRoom) -> Unit,
        onWaiting: () -> Unit = { emitToast("Waiting for host approval...") },
        onEnded: () -> Unit = {},
        onError: (String) -> Unit = { msg -> emitToast(msg) }
    ) {
        val activeRoom = _roomState.value.room
        if (activeRoom != null && activeRoom.id == entry.room.id && activeRoom.isLive) {
            markOrbitRingBubbleSeen()
            onJoined(activeRoom)
            return
        }
        if (currentUserId.isBlank()) {
            onError("Sign in to join Private Orbit.")
            return
        }
        scope.launch {
            val latestRoom = OrbitApi.fetchRoom(entry.room.id).getOrNull()
            val expMs = parseOrbitIsoMs(latestRoom?.inviteExpiresAt)
            val isExpired = expMs > 0L && System.currentTimeMillis() > expMs
            if (latestRoom == null || !latestRoom.isLive || isExpired) {
                removeOngoingPrivateRoomLocally(entry.room.id)
                emitToast("This Orbit has ended")
                onEnded()
                return@launch
            }
            val activeInvite = OrbitApi.fetchActiveInviteForRoom(entry.room.id).getOrNull()
            val resolvedCode = activeInvite?.takeIf { !it.isRevoked && !it.isExpired }?.code
                ?: entry.inviteCode.takeIf { it.isNotBlank() && activeInvite == null }
            if (resolvedCode.isNullOrBlank()) {
                removeOngoingPrivateRoomLocally(entry.room.id)
                emitToast("This Orbit has ended")
                onEnded()
                return@launch
            }
            joinByCode(
                rawCodeOrLink = resolvedCode,
                guestNameInput = "",
                isLoggedIn = true,
                onJoined = { room ->
                    markOrbitRingBubbleSeen()
                    refreshOngoingPrivateOrbits(showLoading = false)
                    onJoined(room)
                },
                onWaiting = onWaiting,
                onError = { errCode, msg, _ ->
                    if (errCode.equals("orbit_ended", true) ||
                        errCode.equals("invite_expired", true) ||
                        errCode.equals("invite_revoked", true) ||
                        errCode.equals("kicked", true) ||
                        errCode.equals("declined", true)
                    ) {
                        removeOngoingPrivateRoomLocally(entry.room.id)
                        emitToast("This Orbit has ended")
                        onEnded()
                    } else {
                        onError(msg)
                    }
                }
            )
        }
    }

    fun createAndEnterOrbit(
        type: String,
        mode: String,
        title: String,
        themeId: String,
        allowGuests: Boolean,
        joinRequests: Boolean,
        allowComments: Boolean,
        allowReactions: Boolean,
        guestsCanSuggest: Boolean,
        saveReplay: Boolean,
        expiryHours: Int?,
        initialMedia: OrbitMediaMetadata?,
        initialMediaNote: String,
        initialLocalMedia: List<OrbitLocalMediaItem> = emptyList(),
        isDataSaverEnabled: Boolean = false,
        invitedPeerId: String?,
        invitedPeerChatId: String?,
        sendInviteInChat: Boolean,
        onEntered: (OrbitRoom) -> Unit,
        onError: (String) -> Unit
    ) {
        val hostId = currentUserId
        if (hostId.isBlank()) {
            onError("Please sign in to start an Orbit.")
            return
        }
        _roomState.update { it.copy(isLoading = true, errorCode = null, errorMessage = null, rlsDiagnostic = null) }
        scope.launch {
            val isPrivate = type.equals("private", ignoreCase = true)
            val resolvedExpiryHours = if (isPrivate) 24 else expiryHours
            val resolvedExpiryIso = OrbitInviteCodeHelper.expiryIsoFromHours(resolvedExpiryHours)
            val safeTitle = title.trim().ifBlank {
                if (isPrivate) {
                    val peerLabel = _preselectedPrivatePeerName.value?.takeIf { it.isNotBlank() } ?: "friend"
                    "Private Orbit with $peerLabel"
                } else {
                    "${currentUserName.ifBlank { "Host" }}'s Open Orbit"
                }
            }
            val roomRes = OrbitApi.createRoom(
                hostId = hostId,
                type = if (isPrivate) "private" else "open",
                mode = mode,
                title = safeTitle,
                allowGuests = allowGuests,
                joinRequests = joinRequests,
                allowComments = allowComments,
                allowReactions = allowReactions,
                guestsCanSuggest = guestsCanSuggest,
                saveReplay = saveReplay,
                themeId = themeId.ifBlank { "nebula_purple" },
                inviteExpiresAt = resolvedExpiryIso
            )
            val room = roomRes.getOrElse { err ->
                val msg = err.message ?: "Failed to create Orbit room"
                _roomState.update { it.copy(isLoading = false, rlsDiagnostic = msg) }
                onError(msg)
                return@launch
            }
            val code = if (isPrivate) OrbitInviteCodeHelper.generatePrivateCode() else OrbitInviteCodeHelper.generateOpenCode()
            val invite = OrbitApi.createInvite(
                roomId = room.id,
                code = code,
                invitedUserId = if (isPrivate) invitedPeerId else null,
                expiresAt = resolvedExpiryIso
            ).getOrNull()
            val effectiveCode = invite?.code?.takeIf { it.isNotBlank() } ?: code
            if (!isPrivate && room.isLive) {
                maybeSendOpenOrbitPushFireAndForget(
                    room = room,
                    inviteCode = effectiveCode,
                    hostAvatarUrl = currentUserAvatar
                )
            }

            val canInsertInitial = initialMedia != null && (
                !initialMedia.url.isNullOrBlank() ||
                    !initialMedia.postId.isNullOrBlank() ||
                    initialMedia.source.equals("megachat_post", ignoreCase = true)
            )
            if (canInsertInitial && initialMedia != null) {
                OrbitApi.insertQueueItem(
                    roomId = room.id,
                    url = initialMedia.url,
                    source = initialMedia.source,
                    title = initialMedia.title,
                    thumbnailUrl = initialMedia.thumbnailUrl,
                    durationSeconds = initialMedia.durationSeconds,
                    note = initialMediaNote,
                    addedBy = hostId,
                    addedByGuestId = null,
                    position = 0,
                    status = "playing",
                    artist = initialMedia.artist,
                    externalId = initialMedia.externalId,
                    postId = initialMedia.postId,
                    postAuthorUsername = initialMedia.postAuthorUsername,
                    postMediaType = initialMedia.postMediaType,
                    isPrivatePost = initialMedia.isPrivatePost
                ).onSuccess { qItem ->
                    OrbitApi.updateRoom(
                        room.id,
                        buildJsonObject {
                            put("current_queue_id", qItem.id)
                            put("current_media_index", 0)
                            put("playback_state", if (initialMedia.source.equals("megachat_post", true) && initialMedia.postMediaType == "video") "playing" else "paused")
                            put("playback_position_seconds", 0.0)
                            put("playback_updated_at", Instant.now().toString())
                        }
                    )
                }
            }

            // Ensure host joins via orbit-join so LiveKit token is minted strictly by orbit-join!
            val joinRes = OrbitApi.invokeOrbitJoin(code = code, guestId = null, guestName = null)
            if (joinRes.status == "error" && joinRes.room == null) {
                // Fallback enter with host participant row, reporting LiveKit limitation honestly
                val hostPart = OrbitApi.upsertHostParticipant(room.id, hostId).getOrNull()
                _roomState.update {
                    it.copy(
                        isLoading = false,
                        room = room,
                        invite = invite,
                        selfParticipant = hostPart,
                        errorCode = null,
                        errorMessage = null
                    )
                }
                onToast(joinRes.errorMessage ?: "Orbit created, audio token unavailable")
            } else {
                applyJoinedRoom(
                    room = joinRes.room ?: room,
                    invite = invite,
                    self = joinRes.participant,
                    lkUrl = joinRes.livekitUrl,
                    lkToken = joinRes.livekitToken,
                    lkRoomName = joinRes.livekitRoomName
                )
            }
            activeRoomCode = code

            // Send Private invite message via existing safe chat send if enabled & peer chat id present
            if (isPrivate && sendInviteInChat && !invitedPeerChatId.isNullOrBlank() && _hostSettings.value.notifyPrivateInvite) {
                val shareUrl = OrbitInviteCodeHelper.buildShareUrl(code)
                onSendChatInvite(invitedPeerChatId, "Join my Private Orbit \"$safeTitle\"\n$shareUrl")
            }

            hydrateRoomData(room.id)
            subscribeRealtime(room.id)

            // Upload staged local gallery items strictly AFTER real room_id exists
            if (initialLocalMedia.isNotEmpty()) {
                val playFirstImmediately = initialMedia == null
                uploadAndCommitGalleryMedia(
                    items = initialLocalMedia,
                    playNow = playFirstImmediately,
                    note = initialMediaNote,
                    isDataSaverEnabled = isDataSaverEnabled,
                    explicitRoomId = room.id,
                    clearPickerSelectionOnStart = true
                )
            }
            if (isPrivate) {
                refreshOngoingPrivateOrbits(showLoading = false)
            }
            onEntered(room)
        }
    }

    fun joinByCode(
        rawCodeOrLink: String,
        guestNameInput: String,
        isLoggedIn: Boolean,
        onJoined: (OrbitRoom) -> Unit,
        onWaiting: () -> Unit,
        onError: (code: String, message: String, room: OrbitRoom?) -> Unit
    ) {
        val target = OrbitInviteCodeHelper.parseJoinTarget(rawCodeOrLink)
        if (!target.isValid) {
            val err = friendlyOrbitError("invite_not_found")
            _roomState.update { it.copy(errorCode = "invite_not_found", errorMessage = err.second) }
            onError("invite_not_found", err.second, null)
            return
        }
        val guestId = if (!isLoggedIn) OrbitGuestPrefs.getOrCreateGuestId(context) else null
        val guestName = if (!isLoggedIn) {
            guestNameInput.trim().also { if (it.isNotBlank()) OrbitGuestPrefs.saveGuestName(context, it) }
        } else null

        if (!isLoggedIn && guestName.isNullOrBlank()) {
            onError("guest_name_required", "Please enter your name to join as a guest.", null)
            return
        }

        _roomState.update { it.copy(isJoining = true, errorCode = null, errorMessage = null) }
        scope.launch {
            if (target.kind == OrbitInviteCodeHelper.OrbitJoinTargetKind.ORBIT_UUID) {
                when (val outcome = resolveRoomByUuidForViewer(target.normalizedValue)) {
                    is ResolvedUuidRoomOutcome.Ready -> {
                        joinByCodeInternal(
                            rawCodeOrLink = outcome.inviteCode,
                            guestNameInput = guestNameInput,
                            isLoggedIn = isLoggedIn,
                            onJoined = onJoined,
                            onWaiting = onWaiting,
                            onError = onError
                        )
                    }
                    is ResolvedUuidRoomOutcome.Ended -> {
                        _roomState.update {
                            it.copy(
                                isJoining = false,
                                errorCode = "orbit_ended",
                                errorMessage = friendlyOrbitError("orbit_ended").second,
                                room = outcome.room
                            )
                        }
                        onError("orbit_ended", friendlyOrbitError("orbit_ended").second, outcome.room)
                    }
                    is ResolvedUuidRoomOutcome.PrivateDenied -> {
                        _roomState.update {
                            it.copy(
                                isJoining = false,
                                errorCode = "orbit_private",
                                errorMessage = "This Orbit is private"
                            )
                        }
                        onError("orbit_private", "This Orbit is private", null)
                    }
                    is ResolvedUuidRoomOutcome.Offline -> {
                        val msg = friendlyOrbitError("network_error").second
                        _roomState.update { it.copy(isJoining = false, errorCode = "network_error", errorMessage = msg) }
                        onError("network_error", msg, null)
                    }
                    is ResolvedUuidRoomOutcome.NotFound -> {
                        val msg = friendlyOrbitError("invite_not_found").second
                        _roomState.update { it.copy(isJoining = false, errorCode = "invite_not_found", errorMessage = msg) }
                        onError("invite_not_found", msg, null)
                    }
                    is ResolvedUuidRoomOutcome.Error -> {
                        _roomState.update { it.copy(isJoining = false, errorCode = outcome.code, errorMessage = outcome.message) }
                        onError(outcome.code, outcome.message, null)
                    }
                }
                return@launch
            }

            joinByCodeInternal(
                rawCodeOrLink = target.normalizedValue,
                guestNameInput = guestNameInput,
                isLoggedIn = isLoggedIn,
                onJoined = onJoined,
                onWaiting = onWaiting,
                onError = onError
            )
        }
    }

    private suspend fun joinByCodeInternal(
        rawCodeOrLink: String,
        guestNameInput: String,
        isLoggedIn: Boolean,
        onJoined: (OrbitRoom) -> Unit,
        onWaiting: () -> Unit,
        onError: (code: String, message: String, room: OrbitRoom?) -> Unit
    ) {
        val code = OrbitInviteCodeHelper.extractCode(rawCodeOrLink)
        val guestId = if (!isLoggedIn) OrbitGuestPrefs.getOrCreateGuestId(context) else null
        val guestName = if (!isLoggedIn) {
            guestNameInput.trim().also { if (it.isNotBlank()) OrbitGuestPrefs.saveGuestName(context, it) }
        } else null

        val res = OrbitApi.invokeOrbitJoin(code = code, guestId = guestId, guestName = guestName)
        _roomState.update { it.copy(isJoining = false) }
        when (res.status.lowercase(Locale.US)) {
            "joined" -> {
                val room = res.room
                if (room == null) {
                    val err = friendlyOrbitError("unknown")
                    _roomState.update { it.copy(errorCode = "unknown", errorMessage = err.second) }
                    onError("unknown", err.second, null)
                    return
                }
                activeRoomCode = code
                val invite = OrbitApi.fetchInviteByCode(code).getOrNull()
                applyJoinedRoom(
                    room = room,
                    invite = invite,
                    self = res.participant,
                    lkUrl = res.livekitUrl,
                    lkToken = res.livekitToken,
                    lkRoomName = res.livekitRoomName
                )
                hydrateRoomData(room.id)
                subscribeRealtime(room.id)
                onJoined(room)
            }
            "waiting" -> {
                val room = res.room
                if (room != null) {
                    activeRoomCode = code
                    _roomState.update {
                        it.copy(
                            room = room,
                            selfParticipant = res.participant,
                            errorCode = null,
                            errorMessage = null
                        )
                    }
                    subscribeRealtime(room.id)
                    hydrateRoomData(room.id)
                }
                onWaiting()
            }
            else -> {
                val rawErr = res.errorCode ?: "unknown"
                val codeErr = if (rawErr.equals("network_error", ignoreCase = true) ||
                    res.errorMessage?.contains("unable to resolve host", ignoreCase = true) == true ||
                    res.errorMessage?.contains("timeout", ignoreCase = true) == true
                ) {
                    "network_error"
                } else {
                    rawErr
                }
                val msg = if (codeErr == "orbit_private" || codeErr == "wrong_person") {
                    "This Orbit is private"
                } else if (codeErr == "network_error") {
                    friendlyOrbitError("network_error").second
                } else {
                    res.errorMessage ?: friendlyOrbitError(codeErr).second
                }
                _roomState.update {
                    it.copy(errorCode = codeErr, errorMessage = msg, room = res.room)
                }
                onError(codeErr, msg, res.room)
            }
        }
    }

    fun rejoinRoomFromHistory(row: OrbitHistoryRow, onJoined: (OrbitRoom) -> Unit, onError: (String) -> Unit) {
        scope.launch {
            val code = row.inviteCode.ifBlank {
                OrbitApi.fetchActiveInviteForRoom(row.room.id).getOrNull()?.code.orEmpty()
            }
            if (code.isBlank()) {
                onError("No active invite link found for this Orbit.")
                return@launch
            }
            joinByCode(
                rawCodeOrLink = code,
                guestNameInput = "",
                isLoggedIn = currentUserId.isNotBlank(),
                onJoined = onJoined,
                onWaiting = { onToast("Waiting for host approval...") },
                onError = { _, msg, _ -> onError(msg) }
            )
        }
    }

    private fun resetReactionTrackingForRoom(roomId: String) {
        if (reactionRoomId == roomId) return
        reactionFlushJob?.cancel()
        reactionFlushJob = null
        reactionPendingBatch.clear()
        reactionInFlightAmounts.clear()
        knownRemoteActorReactionCounts.clear()
        recentBroadcastCredits.clear()
        reactionActorProfilesRequested.clear()
        commentLikeInFlight.clear()
        reactionRoomId = roomId
        _roomState.update {
            it.copy(
                reactionRows = emptyList(),
                localOptimisticReactions = emptyMap(),
                floatingReactions = emptyList(),
                pendingReactionQueueCount = 0,
                reactionSyncError = null
            )
        }
    }

    private fun applyJoinedRoom(
        room: OrbitRoom,
        invite: OrbitInvite?,
        self: OrbitParticipant?,
        lkUrl: String?,
        lkToken: String?,
        lkRoomName: String?
    ) {
        resetReactionTrackingForRoom(room.id)
        isSeekingRef.set(false)
        _isHostSeeking.value = false
        lastSeekAtRef.set(0L)
        lastAppliedSeqRef.set(0L)
        localPlaybackSeqRef.set(0L)
        _playbackSyncEvent.value = null
        val canSpeakNow = self?.isHost == true || room.isPrivate || (self?.canSpeak == true)
        lastKnownCanSpeak = canSpeakNow
        _roomState.update {
            it.copy(
                isLoading = false,
                isJoining = false,
                errorCode = null,
                errorMessage = null,
                room = room,
                invite = invite ?: it.invite,
                selfParticipant = self ?: it.selfParticipant,
                livekitUrl = lkUrl,
                livekitToken = lkToken,
                livekitRoomName = lkRoomName ?: "orbit-${room.id}"
            )
        }
        if (!lkUrl.isNullOrBlank() && !lkToken.isNullOrBlank()) {
            scope.launch {
                val res = liveKit.connect(
                    url = lkUrl,
                    token = lkToken,
                    canPublishAudio = canSpeakNow,
                    startMicOn = false
                )
                _roomState.update { it.copy(isLiveKitConnected = res.isSuccess, isMicEnabledLocal = false) }
            }
        }
    }

    private suspend fun hydrateRoomData(roomId: String) {
        val r = OrbitApi.fetchRoom(roomId).getOrNull()
        val inv = OrbitApi.fetchActiveInviteForRoom(roomId).getOrNull()
        val parts = OrbitApi.fetchParticipants(roomId).getOrNull().orEmpty()
        val queue = OrbitApi.fetchQueue(roomId).getOrNull().orEmpty()
        val events = OrbitApi.fetchEvents(roomId, limit = 80).getOrNull().orEmpty()
        val likes = OrbitApi.fetchOrbitCommentLikes(roomId).getOrNull().orEmpty()
        val reactions = OrbitApi.fetchOrbitReactions(roomId).getOrNull()
        val userIds = buildList {
            r?.hostId?.let { add(it) }
            parts.mapNotNullTo(this) { it.userId }
            events.mapNotNullTo(this) { it.actorId }
            queue.mapNotNullTo(this) { it.addedBy }
            likes.mapNotNullTo(this) { it.userId }
            reactions?.mapNotNullTo(this) { it.userId }
        }
        val profiles = OrbitApi.fetchProfilesLite(userIds)
        val guestId = OrbitGuestPrefs.getOrCreateGuestId(context)
        val selfPart = parts.firstOrNull { p ->
            (currentUserId.isNotBlank() && p.userId == currentUserId) ||
                (currentUserId.isBlank() && p.guestId == guestId)
        }
        _roomState.update { prev ->
            prev.copy(
                room = r?.let { mergeRoomPreservingHostPlayback(prev.room, it) } ?: prev.room,
                invite = inv ?: prev.invite,
                participants = parts,
                selfParticipant = selfPart ?: prev.selfParticipant,
                queue = queue,
                events = events,
                hasMoreOlderComments = events.size >= 80,
                commentLikes = likes,
                profileCache = prev.profileCache + profiles
            )
        }
        if (reactions != null) {
            applyServerReactionRows(roomId = roomId, rows = reactions, spawnRemoteFloats = false)
        }
        handleSelfParticipantTransitions(selfPart, r ?: _roomState.value.room)
    }

    private fun handleSelfParticipantTransitions(self: OrbitParticipant?, room: OrbitRoom?) {
        if (self == null || room == null) return
        // Force mic off if host muted me
        if (self.mutedByHost && _roomState.value.isMicEnabledLocal) {
            scope.launch {
                liveKit.setMicEnabled(false)
                _roomState.update { it.copy(isMicEnabledLocal = false) }
                onToast("Muted by host")
            }
        }
        // Waiting -> Joined auto reconnect via orbit-join
        if (self.status.equals("joined", true) && _roomState.value.livekitToken.isNullOrBlank() && activeRoomCode.isNotBlank()) {
            scope.launch {
                val res = OrbitApi.invokeOrbitJoin(
                    code = activeRoomCode,
                    guestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                    guestName = if (currentUserId.isBlank()) OrbitGuestPrefs.getGuestName(context) else null
                )
                if (res.status == "joined" && !res.livekitToken.isNullOrBlank()) {
                    applyJoinedRoom(
                        room = res.room ?: room,
                        invite = _roomState.value.invite,
                        self = res.participant ?: self,
                        lkUrl = res.livekitUrl,
                        lkToken = res.livekitToken,
                        lkRoomName = res.livekitRoomName
                    )
                }
            }
        }
        // Speaker permission approved/revoked -> reconnect via orbit-join
        val nowCanSpeak = self.isHost || room.isPrivate || self.canSpeak
        if (nowCanSpeak != lastKnownCanSpeak && self.status.equals("joined", true) && activeRoomCode.isNotBlank()) {
            lastKnownCanSpeak = nowCanSpeak
            scope.launch {
                val res = OrbitApi.invokeOrbitJoin(
                    code = activeRoomCode,
                    guestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                    guestName = if (currentUserId.isBlank()) OrbitGuestPrefs.getGuestName(context) else null
                )
                if (res.status == "joined" && !res.livekitUrl.isNullOrBlank() && !res.livekitToken.isNullOrBlank()) {
                    liveKit.connect(res.livekitUrl, res.livekitToken, canPublishAudio = nowCanSpeak, startMicOn = false)
                    _roomState.update {
                        it.copy(
                            livekitUrl = res.livekitUrl,
                            livekitToken = res.livekitToken,
                            isMicEnabledLocal = false
                        )
                    }
                    onToast(if (nowCanSpeak) "You can now speak!" else "Switched to listen-only")
                }
            }
        }
    }

    private fun subscribeRealtime(roomId: String) {
        if (subscribedRoomId == roomId && realtimeChannels.isNotEmpty()) return
        unsubscribeRealtime()
        subscribedRoomId = roomId
        realtimeChannels = OrbitApi.subscribeRoomRealtime(
            roomId = roomId,
            onRoomChanged = { _ ->
                scope.launch {
                    val fresh = OrbitApi.fetchRoom(roomId).getOrNull() ?: return@launch
                    val wasLive = _roomState.value.room?.isLive == true
                    _roomState.update { prev ->
                        prev.copy(room = mergeRoomPreservingHostPlayback(prev.room, fresh))
                    }
                    if (wasLive && !fresh.isLive) {
                        captureSummaryAndDisconnect(fresh)
                    }
                }
            },
            onParticipantsChanged = { _ ->
                scope.launch {
                    val oldWaiting = _roomState.value.participants.count { it.status == "waiting" }
                    val oldHands = _roomState.value.participants.count { it.handRaised }
                    val parts = OrbitApi.fetchParticipants(roomId).getOrNull() ?: return@launch
                    val profiles = OrbitApi.fetchProfilesLite(parts.mapNotNull { it.userId })
                    val guestId = OrbitGuestPrefs.getOrCreateGuestId(context)
                    val selfPart = parts.firstOrNull { p ->
                        (currentUserId.isNotBlank() && p.userId == currentUserId) ||
                            (currentUserId.isBlank() && p.guestId == guestId)
                    }
                    _roomState.update { prev ->
                        prev.copy(
                            participants = parts,
                            selfParticipant = selfPart ?: prev.selfParticipant,
                            profileCache = prev.profileCache + profiles
                        )
                    }
                    val amHost = _roomState.value.room?.hostId == currentUserId && currentUserId.isNotBlank()
                    if (amHost) {
                        val newWaiting = parts.count { it.status == "waiting" }
                        val newHands = parts.count { it.handRaised }
                        if (newWaiting > oldWaiting && _hostSettings.value.notifyJoinRequests) {
                            showHostAlert("Join request", "Someone asked to join your Orbit", "request")
                        } else if (newHands > oldHands && _hostSettings.value.notifyRaiseHand) {
                            showHostAlert("Hand raised", "A participant raised their hand to speak", "hand")
                        }
                    }
                    handleSelfParticipantTransitions(selfPart, _roomState.value.room)
                    if (selfPart?.status == "kicked") {
                        _roomState.update { it.copy(errorCode = "kicked", errorMessage = friendlyOrbitError("kicked").second) }
                        liveKit.disconnect()
                    }
                }
            },
            onQueueChanged = { _ ->
                scope.launch {
                    val oldSuggested = _roomState.value.queue.count { it.status == "suggested" }
                    val queue = OrbitApi.fetchQueue(roomId).getOrNull() ?: return@launch
                    val missingAuthorIds = queue.mapNotNull { it.addedBy }
                        .filter { it.isNotBlank() && it !in _roomState.value.profileCache }
                        .distinct()
                    val newProfiles = if (missingAuthorIds.isNotEmpty()) {
                        OrbitApi.fetchProfilesLite(missingAuthorIds)
                    } else emptyMap()
                    _roomState.update {
                        it.copy(
                            queue = queue,
                            profileCache = if (newProfiles.isNotEmpty()) it.profileCache + newProfiles else it.profileCache
                        )
                    }
                    val amHost = _roomState.value.room?.hostId == currentUserId && currentUserId.isNotBlank()
                    val newSuggested = queue.count { it.status == "suggested" }
                    if (amHost && newSuggested > oldSuggested && _hostSettings.value.notifySuggestedMedia) {
                        showHostAlert("Suggested media", "Someone suggested a new link for the queue", "suggest")
                    }
                }
            },
            onEventsChanged = { _ ->
                scope.launch {
                    val latest = OrbitApi.fetchEvents(roomId, limit = 80).getOrNull() ?: return@launch
                    val existingIds = _roomState.value.events.map { it.id }.toSet()
                    val freshNew = latest.filter { it.id !in existingIds }
                    if (freshNew.isNotEmpty()) {
                        val myGuestId = OrbitGuestPrefs.getOrCreateGuestId(context)
                        freshNew.forEach { ev ->
                            val origType = ev.payload["original_event_type"]?.jsonPrimitive?.contentOrNull
                            val isDeclined = ev.eventType == "suggestion_declined" || origType == "suggestion_declined"
                            if (isDeclined) {
                                val targetUserId = ev.payload["target_user_id"]?.jsonPrimitive?.contentOrNull
                                val targetGuestId = ev.payload["target_guest_id"]?.jsonPrimitive?.contentOrNull
                                val matchesMe = (currentUserId.isNotBlank() && targetUserId == currentUserId) ||
                                    (currentUserId.isBlank() && !targetGuestId.isNullOrBlank() && targetGuestId == myGuestId)
                                if (matchesMe) {
                                    emitToast("Host declined your suggestion")
                                }
                            } else if (ev.eventType == "seek") {
                                val pos = ev.payload["position"]?.jsonPrimitive?.doubleOrNull
                                if (pos != null) {
                                    val playing = ev.payload["is_playing"]?.jsonPrimitive?.booleanOrNull
                                        ?: (_roomState.value.room?.isPlaying == true)
                                    val updatedAtMs = parseOrbitIsoMs(
                                        ev.payload["updated_at"]?.jsonPrimitive?.contentOrNull ?: ev.createdAt
                                    )
                                    val updatedBy = ev.payload["updated_by"]?.jsonPrimitive?.contentOrNull
                                        ?: ev.actorId
                                        ?: ev.actorGuestId?.let { "guest:$it" }.orEmpty()
                                    val seq = ev.payload["seq"]?.jsonPrimitive?.longOrNull ?: 0L
                                    applyIncomingPlaybackSync(
                                        positionSeconds = pos,
                                        isPlaying = playing,
                                        updatedAtMs = updatedAtMs,
                                        updatedBy = updatedBy,
                                        seq = seq,
                                        isHostSeek = true
                                    )
                                }
                            }
                        }
                        val newComments = freshNew.count { it.eventType == "comment" }
                        val profiles = OrbitApi.fetchProfilesLite(freshNew.mapNotNull { it.actorId })
                        _roomState.update { prev ->
                            val merged = (prev.events + freshNew).distinctBy { it.id }
                                .sortedBy { parseOrbitIsoMs(it.createdAt) }
                            prev.copy(
                                events = merged,
                                unreadCommentsCount = if (!prev.isCommentsVisible) prev.unreadCommentsCount + newComments else 0,
                                profileCache = prev.profileCache + profiles
                            )
                        }
                    }
                }
            },
            onOrbitCommentLikesChanged = { _ ->
                scope.launch {
                    val likes = OrbitApi.fetchOrbitCommentLikes(roomId).getOrNull() ?: return@launch
                    val missingIds = likes.mapNotNull { it.userId }
                        .filter { it.isNotBlank() && it !in _roomState.value.profileCache }
                        .distinct()
                    val profiles = if (missingIds.isNotEmpty()) OrbitApi.fetchProfilesLite(missingIds) else emptyMap()
                    _roomState.update {
                        it.copy(
                            commentLikes = likes,
                            profileCache = if (profiles.isNotEmpty()) it.profileCache + profiles else it.profileCache
                        )
                    }
                }
            },
            onOrbitReactionsChanged = { _ ->
                scope.launch {
                    val rows = OrbitApi.fetchOrbitReactions(roomId).getOrNull() ?: return@launch
                    applyServerReactionRows(roomId = roomId, rows = rows, spawnRemoteFloats = true)
                    if (reactionPendingBatch.values.sum() > 0 && _roomState.value.reactionSyncError != null) {
                        flushPendingReactions()
                    }
                }
            },
            onReactionBroadcast = { senderKey, rxKey, delta, _ ->
                scope.launch {
                    if (senderKey != selfReactionActorKey()) {
                        val spec = OrbitReactionType.fromKey(rxKey) ?: return@launch
                        val cKey = "$senderKey:${spec.key}"
                        recentBroadcastCredits[cKey] = (recentBroadcastCredits[cKey] ?: 0) + delta
                        spawnFloatingReactions(spec.key, delta.coerceIn(1, 8))
                    }
                }
            },
            onPlaybackBroadcast = { pos, playing, updatedAtMs, updatedBy, seq, isHostSeek ->
                scope.launch {
                    applyIncomingPlaybackSync(
                        positionSeconds = pos,
                        isPlaying = playing,
                        updatedAtMs = updatedAtMs,
                        updatedBy = updatedBy,
                        seq = seq,
                        isHostSeek = isHostSeek
                    )
                }
            }
        )
        reactionBroadcastChannel = realtimeChannels.lastOrNull()
    }

    fun onAppResumed() {
        _isAppForegrounded.value = true
        if (currentUserId.isNotBlank()) {
            subscribeOngoingPrivateOrbits(currentUserId)
            refreshOngoingPrivateOrbits(showLoading = false)
        }
        val rid = _roomState.value.room?.id ?: return
        if (_roomState.value.room?.isLive != true) return
        subscribeRealtime(rid)
        scope.launch {
            hydrateRoomData(rid)
            if (reactionPendingBatch.values.sum() > 0) {
                flushPendingReactions()
            }
        }
    }

    fun unsubscribeRealtime() {
        realtimeChannels.forEach { ch -> runCatching { ch.unsubscribe() } }
        realtimeChannels = emptyList()
        reactionBroadcastChannel = null
        subscribedRoomId = null
    }

    private fun showHostAlert(title: String, message: String, type: String) {
        alertDismissJob?.cancel()
        _roomState.update { it.copy(inAppAlert = OrbitInAppAlert(title = title, message = message, actionType = type)) }
        alertDismissJob = scope.launch {
            delay(4000L)
            _roomState.update { it.copy(inAppAlert = null) }
        }
    }

    fun dismissHostAlert() {
        alertDismissJob?.cancel()
        _roomState.update { it.copy(inAppAlert = null) }
    }

    // ---- Actions inside Orbit ----
    fun toggleMic() {
        val self = _roomState.value.selfParticipant
        val room = _roomState.value.room ?: return
        if (self?.mutedByHost == true) {
            onToast("Host muted your microphone")
            return
        }
        val canSpeak = self?.isHost == true || room.isPrivate || (self?.canSpeak == true)
        if (!canSpeak) {
            onToast("Raise your hand to request to speak")
            return
        }
        val target = !_roomState.value.isMicEnabledLocal
        scope.launch {
            val actual = liveKit.setMicEnabled(target)
            _roomState.update { it.copy(isMicEnabledLocal = actual) }
            self?.id?.takeIf { it.isNotBlank() }?.let { pid ->
                OrbitApi.updateParticipant(pid, buildJsonObject { put("mic_on", actual) })
            }
        }
    }

    fun toggleCommentsVisible() {
        _roomState.update {
            val next = !it.isCommentsVisible
            it.copy(isCommentsVisible = next, unreadCommentsCount = if (next) 0 else it.unreadCommentsCount)
        }
    }

    fun setCommentsVisible(visible: Boolean) {
        _roomState.update {
            it.copy(isCommentsVisible = visible, unreadCommentsCount = if (visible) 0 else it.unreadCommentsCount)
        }
    }

    fun sendComment(text: String) {
        val room = _roomState.value.room ?: return
        val clean = text.trim()
        if (clean.isBlank()) return
        if (!room.allowComments) {
            onToast("Comments are turned off by the host")
            return
        }
        val uid = currentUserId.takeIf { it.isNotBlank() }
        val guestId = if (uid == null) OrbitGuestPrefs.getOrCreateGuestId(context) else null
        val displayName = if (uid != null) currentUserName else OrbitGuestPrefs.getGuestName(context).ifBlank { "Guest" }
        scope.launch {
            OrbitApi.insertEvent(
                roomId = room.id,
                actorId = uid,
                actorGuestId = guestId,
                eventType = "comment",
                payload = buildOrbitCommentPayload(clean, displayName, currentUserAvatar)
            ).onSuccess { ev ->
                _roomState.update { prev ->
                    if (prev.events.any { it.id == ev.id }) prev
                    else prev.copy(events = prev.events + ev)
                }
            }.onFailure { err ->
                onToast(if (uid == null) "Guest comments require sign in or host RLS" else "Comment failed: ${err.message}")
            }
        }
    }

    fun loadOlderComments() {
        val room = _roomState.value.room ?: return
        if (_roomState.value.isLoadingOlderComments || !_roomState.value.hasMoreOlderComments) return
        val oldestIso = _roomState.value.events.firstOrNull()?.createdAt ?: return
        _roomState.update { it.copy(isLoadingOlderComments = true) }
        scope.launch {
            OrbitApi.fetchEvents(room.id, limit = 50, beforeIso = oldestIso).onSuccess { older ->
                _roomState.update { prev ->
                    val merged = (older + prev.events).distinctBy { it.id }
                        .sortedBy { parseOrbitIsoMs(it.createdAt) }
                    prev.copy(
                        events = merged,
                        hasMoreOlderComments = older.size >= 50,
                        isLoadingOlderComments = false
                    )
                }
            }.onFailure {
                _roomState.update { it.copy(isLoadingOlderComments = false) }
            }
        }
    }

    // STRICTLY uses orbit_comment_likes ONLY (never comment_likes!)
    // Double-tap guarded via commentLikeInFlight per commentEventId.
    fun toggleCommentLike(commentEventId: String) {
        val room = _roomState.value.room ?: return
        val uid = currentUserId.takeIf { it.isNotBlank() }
        if (uid == null) {
            onToast("Sign in to like comments")
            return
        }
        if (!commentLikeInFlight.add(commentEventId)) return
        val alreadyLiked = _roomState.value.commentLikes.any {
            it.commentEventId == commentEventId && it.userId == uid
        }
        scope.launch {
            try {
                if (alreadyLiked) {
                    OrbitApi.deleteOrbitCommentLike(room.id, commentEventId, uid, null).onSuccess {
                        _roomState.update { prev ->
                            prev.copy(commentLikes = prev.commentLikes.filterNot {
                                it.commentEventId == commentEventId && it.userId == uid
                            })
                        }
                    }.onFailure { err ->
                        onToast("Could not unlike: ${err.message}")
                    }
                } else {
                    OrbitApi.insertOrbitCommentLike(room.id, commentEventId, uid, null).onSuccess { added ->
                        _roomState.update { prev ->
                            if (prev.commentLikes.any { it.commentEventId == commentEventId && it.userId == uid }) prev
                            else prev.copy(commentLikes = prev.commentLikes + added)
                        }
                    }.onFailure { err ->
                        val msg = err.message.orEmpty()
                        if (!msg.contains("23505") && !msg.contains("duplicate", ignoreCase = true)) {
                            onToast("Could not like: $msg")
                        } else {
                            OrbitApi.fetchOrbitCommentLikes(room.id).onSuccess { freshLikes ->
                                _roomState.update { it.copy(commentLikes = freshLikes) }
                            }
                        }
                    }
                }
            } finally {
                commentLikeInFlight.remove(commentEventId)
            }
        }
    }

    private fun selfReactionActorKey(): String =
        if (currentUserId.isNotBlank()) "u:$currentUserId" else "g:${OrbitGuestPrefs.getOrCreateGuestId(context)}"

    private fun isRowFromSelf(row: OrbitReactionRow): Boolean {
        return if (currentUserId.isNotBlank()) {
            row.userId == currentUserId
        } else {
            val myGuestId = OrbitGuestPrefs.getOrCreateGuestId(context)
            row.userId.isNullOrBlank() && row.guestId == myGuestId
        }
    }

    private fun syncOptimisticReactionState() {
        val combined = mutableMapOf<String, Int>()
        OrbitReactionType.ALL.forEach { spec ->
            val sum = (reactionPendingBatch[spec.key] ?: 0) + (reactionInFlightAmounts[spec.key] ?: 0)
            if (sum > 0) combined[spec.key] = sum
        }
        val queuedTotal = reactionPendingBatch.values.sum()
        _roomState.update {
            it.copy(
                localOptimisticReactions = combined,
                pendingReactionQueueCount = queuedTotal
            )
        }
    }

    private fun spawnFloatingReactions(reactionKey: String, count: Int) {
        val spec = OrbitReactionType.fromKey(reactionKey) ?: return
        val spawnCount = count.coerceIn(1, 8)
        val newItems = (0 until spawnCount).map { idx ->
            val seq = ++reactionFloatSeq
            val bias = ((seq * 37L) % 100L) / 100f
            OrbitFloatingReaction(
                id = seq,
                reactionKey = spec.key,
                horizontalBias = bias,
                delayMs = idx * 85L
            )
        }
        _roomState.update { prev ->
            val combined = (prev.floatingReactions + newItems).takeLast(42)
            prev.copy(floatingReactions = combined)
        }
        scope.launch {
            delay(2500L + (spawnCount * 85L))
            val expiredIds = newItems.map { it.id }.toSet()
            _roomState.update { prev ->
                prev.copy(floatingReactions = prev.floatingReactions.filterNot { it.id in expiredIds })
            }
        }
    }

    private suspend fun applyServerReactionRows(
        roomId: String,
        rows: List<OrbitReactionRow>,
        spawnRemoteFloats: Boolean
    ) {
        val missingUserIds = rows.mapNotNull { it.userId?.takeIf { u -> u.isNotBlank() } }
            .distinct()
            .filter { it !in _roomState.value.profileCache && reactionActorProfilesRequested.add(it) }
        val newProfiles = if (missingUserIds.isNotEmpty()) {
            OrbitApi.fetchProfilesLite(missingUserIds)
        } else emptyMap()

        if (spawnRemoteFloats) {
            rows.forEach { row ->
                val spec = OrbitReactionType.fromKey(row.reaction) ?: return@forEach
                if (isRowFromSelf(row)) return@forEach
                val actorKey = if (!row.userId.isNullOrBlank()) "u:${row.userId}" else "g:${row.guestId.orEmpty()}"
                val cacheKey = "$roomId:$actorKey:${spec.key}"
                val prevTapCount = knownRemoteActorReactionCounts[cacheKey] ?: 0
                val nextTapCount = row.tapCount.coerceAtLeast(0)
                knownRemoteActorReactionCounts[cacheKey] = nextTapCount
                val delta = (nextTapCount - prevTapCount).coerceAtLeast(0)
                if (delta > 0) {
                    val creditKey = "$actorKey:${spec.key}"
                    val credited = recentBroadcastCredits[creditKey] ?: 0
                    val remainingToFloat = (delta - credited).coerceAtLeast(0)
                    recentBroadcastCredits[creditKey] = (credited - delta).coerceAtLeast(0)
                    if (remainingToFloat > 0) {
                        spawnFloatingReactions(spec.key, remainingToFloat.coerceIn(1, 8))
                    }
                }
            }
        } else {
            rows.forEach { row ->
                val spec = OrbitReactionType.fromKey(row.reaction) ?: return@forEach
                if (!isRowFromSelf(row)) {
                    val actorKey = if (!row.userId.isNullOrBlank()) "u:${row.userId}" else "g:${row.guestId.orEmpty()}"
                    knownRemoteActorReactionCounts["$roomId:$actorKey:${spec.key}"] = row.tapCount.coerceAtLeast(0)
                }
            }
        }

        _roomState.update { prev ->
            prev.copy(
                reactionRows = rows,
                profileCache = if (newProfiles.isNotEmpty()) prev.profileCache + newProfiles else prev.profileCache
            )
        }
    }

    fun sendReaction(reactionKey: String) = tapReaction(reactionKey)

    fun tapReaction(reactionKey: String) {
        val room = _roomState.value.room ?: return
        if (!room.isLive) return
        if (!room.allowReactions) {
            onToast("Reactions are turned off by the host")
            return
        }
        val spec = OrbitReactionType.fromKey(reactionKey) ?: return
        reactionPendingBatch[spec.key] = (reactionPendingBatch[spec.key] ?: 0) + 1
        syncOptimisticReactionState()
        spawnFloatingReactions(spec.key, 1)

        if (reactionFlushJob?.isActive != true) {
            reactionFlushJob = scope.launch {
                delay(600L)
                flushPendingReactions()
            }
        }
    }

    fun retryFailedReactions() {
        if (reactionPendingBatch.values.sum() <= 0) {
            _roomState.update { it.copy(reactionSyncError = null, pendingReactionQueueCount = 0) }
            return
        }
        scope.launch {
            flushPendingReactions()
        }
    }

    private suspend fun flushPendingReactions() {
        val room = _roomState.value.room ?: return
        if (!room.isLive) return
        val batchSnapshot = reactionPendingBatch
            .filterValues { it > 0 }
            .toMap()
        if (batchSnapshot.isEmpty()) return

        batchSnapshot.forEach { (key, amount) ->
            reactionPendingBatch.remove(key)
            reactionInFlightAmounts[key] = (reactionInFlightAmounts[key] ?: 0) + amount
        }
        syncOptimisticReactionState()

        val uid = currentUserId.takeIf { it.isNotBlank() }
        val guestId = if (uid == null) OrbitGuestPrefs.getOrCreateGuestId(context) else null
        val guestName = if (uid == null) OrbitGuestPrefs.getGuestName(context).ifBlank { "Guest" } else null
        val senderKey = selfReactionActorKey()

        var lastError: String? = null
        batchSnapshot.forEach { (key, amount) ->
            // Fast best-effort broadcast so other participants see floating burst right away
            runCatching {
                reactionBroadcastChannel?.sendBroadcast(
                    event = "orbit_reaction_burst",
                    payload = buildJsonObject {
                        put("sender_key", senderKey)
                        put("reaction", key)
                        put("delta", amount)
                        put("batch_id", "${System.nanoTime()}")
                    }
                )
            }

            val res = if (uid != null) {
                OrbitApi.incrementOrbitReactionRpc(
                    roomId = room.id,
                    reaction = key,
                    amount = amount
                )
            } else if (!guestId.isNullOrBlank()) {
                OrbitApi.invokeOrbitGuestReaction(
                    roomId = room.id,
                    reaction = key,
                    amount = amount,
                    guestId = guestId,
                    guestName = guestName.orEmpty(),
                    inviteCode = if (room.isPrivate) activeRoomCode.ifBlank { _roomState.value.invite?.code } else null
                )
            } else {
                Result.failure(IllegalStateException("Sign in required to send reactions"))
            }

            reactionInFlightAmounts[key] = ((reactionInFlightAmounts[key] ?: 0) - amount).coerceAtLeast(0)
            res.onSuccess { confirmedTapCount ->
                _roomState.update { prev ->
                    val existingIdx = prev.reactionRows.indexOfFirst { row ->
                        row.reaction.equals(key, true) && isRowFromSelf(row)
                    }
                    val updatedRows = if (existingIdx >= 0) {
                        prev.reactionRows.mapIndexed { idx, row ->
                            if (idx == existingIdx) {
                                row.copy(tapCount = maxOf(confirmedTapCount, row.tapCount + amount))
                            } else row
                        }
                    } else {
                        prev.reactionRows + OrbitReactionRow(
                            id = "self_${room.id}_$key",
                            roomId = room.id,
                            userId = uid,
                            guestId = guestId,
                            guestName = guestName,
                            reaction = key,
                            tapCount = maxOf(confirmedTapCount, amount)
                        )
                    }
                    prev.copy(reactionRows = updatedRows)
                }
            }.onFailure { err ->
                reactionPendingBatch[key] = (reactionPendingBatch[key] ?: 0) + amount
                lastError = err.message ?: "Could not save reactions"
            }
            syncOptimisticReactionState()
        }

        if (lastError != null) {
            _roomState.update {
                it.copy(
                    reactionSyncError = lastError,
                    pendingReactionQueueCount = reactionPendingBatch.values.sum()
                )
            }
        } else if (reactionPendingBatch.values.sum() == 0) {
            _roomState.update {
                it.copy(
                    reactionSyncError = null,
                    pendingReactionQueueCount = 0
                )
            }
        }
        if (reactionPendingBatch.values.sum() > 0 && lastError == null) {
            flushPendingReactions()
        }
    }

    fun ensureReactionProfilesLoaded(rows: List<OrbitReactionRow>) {
        val missing = rows.mapNotNull { it.userId?.takeIf { id -> id.isNotBlank() } }
            .distinct()
            .filter { it !in _roomState.value.profileCache }
        if (missing.isEmpty()) return
        scope.launch {
            val loaded = OrbitApi.fetchProfilesLite(missing)
            if (loaded.isNotEmpty()) {
                _roomState.update { it.copy(profileCache = it.profileCache + loaded) }
            }
        }
    }

    fun ensureCommentLikeProfilesLoaded(likes: List<OrbitCommentLike>) {
        val missing = likes.mapNotNull { it.userId?.takeIf { id -> id.isNotBlank() } }
            .distinct()
            .filter { it !in _roomState.value.profileCache }
        if (missing.isEmpty()) return
        scope.launch {
            val loaded = OrbitApi.fetchProfilesLite(missing)
            if (loaded.isNotEmpty()) {
                _roomState.update { it.copy(profileCache = it.profileCache + loaded) }
            }
        }
    }

    fun toggleRaiseHand() {
        val room = _roomState.value.room ?: return
        val self = _roomState.value.selfParticipant ?: return
        val next = !self.handRaised
        scope.launch {
            OrbitApi.updateParticipant(self.id, buildJsonObject { put("hand_raised", next) })
                .onSuccess { updated ->
                    _roomState.update { prev ->
                        prev.copy(
                            selfParticipant = updated ?: self.copy(handRaised = next),
                            participants = prev.participants.map { if (it.id == self.id) (updated ?: it.copy(handRaised = next)) else it }
                        )
                    }
                    if (next) {
                        OrbitApi.insertEvent(
                            roomId = room.id,
                            actorId = currentUserId.takeIf { it.isNotBlank() },
                            actorGuestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                            eventType = "raise_hand",
                            payload = buildJsonObject { put("name", self.guestName ?: currentUserName) }
                        )
                    }
                }
        }
    }

    // ---- Media Control & Queue ----
    fun canControlMedia(): Boolean {
        val room = _roomState.value.room ?: return false
        return room.isPrivate || (currentUserId.isNotBlank() && room.hostId == currentUserId)
    }

    fun isHost(): Boolean {
        val room = _roomState.value.room ?: return false
        return currentUserId.isNotBlank() && room.hostId == currentUserId
    }

    fun togglePlayPause() {
        val room = _roomState.value.room ?: return
        if (!canControlMedia()) {
            onToast("Synced with host — only the host controls playback")
            return
        }
        val nextPlaying = !room.isPlaying
        val pos = computeExpectedPlaybackPosition(room)
        val nowMs = System.currentTimeMillis()
        val now = Instant.ofEpochMilli(nowMs).toString()
        val seq = maxOf(localPlaybackSeqRef.incrementAndGet(), lastAppliedSeqRef.get() + 1L)
        val actorKey = selfPlaybackActorKey()
        localPlaybackSeqRef.set(seq)
        lastAppliedSeqRef.set(seq)
        lastSeekAtRef.set(nowMs)
        _roomState.update {
            it.copy(room = room.copy(playbackState = if (nextPlaying) "playing" else "paused", playbackPositionSeconds = pos, playbackUpdatedAt = now))
        }
        _playbackSyncEvent.value = OrbitPlaybackSyncState(
            roomId = room.id,
            positionSeconds = pos,
            isPlaying = nextPlaying,
            updatedAtMs = nowMs,
            updatedBy = actorKey,
            seq = seq,
            isHostSeek = false
        )
        scope.launch {
            OrbitApi.updateRoom(
                room.id,
                buildJsonObject {
                    put("playback_state", if (nextPlaying) "playing" else "paused")
                    put("playback_position_seconds", pos)
                    put("playback_updated_at", now)
                }
            )
            OrbitApi.insertEvent(
                roomId = room.id,
                actorId = currentUserId.takeIf { it.isNotBlank() },
                actorGuestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                eventType = if (nextPlaying) "play" else "pause",
                payload = buildJsonObject {
                    put("position", pos)
                    put("is_playing", nextPlaying)
                    put("updated_at", now)
                    put("updated_by", actorKey)
                    put("seq", seq)
                }
            )
            runCatching {
                reactionBroadcastChannel?.sendBroadcast(
                    event = "orbit_playback_sync",
                    payload = buildJsonObject {
                        put("position_seconds", pos)
                        put("is_playing", nextPlaying)
                        put("updated_at", now)
                        put("updated_at_ms", nowMs)
                        put("updated_by", actorKey)
                        put("seq", seq)
                        put("is_seek", false)
                    }
                )
            }
        }
    }

    fun seekTo(seconds: Double) {
        val room = _roomState.value.room ?: return
        if (!canControlMedia()) {
            onToast("Only the host can seek")
            return
        }
        val safeSec = seconds.coerceAtLeast(0.0)
        val nowMs = System.currentTimeMillis()
        val now = Instant.ofEpochMilli(nowMs).toString()
        val isPlayingNow = room.isPlaying
        val seq = maxOf(localPlaybackSeqRef.incrementAndGet(), lastAppliedSeqRef.get() + 1L)
        val actorKey = selfPlaybackActorKey()
        localPlaybackSeqRef.set(seq)
        lastAppliedSeqRef.set(seq)
        lastSeekAtRef.set(nowMs)
        isSeekingRef.set(false)
        _isHostSeeking.value = false
        _roomState.update {
            it.copy(room = room.copy(playbackPositionSeconds = safeSec, playbackUpdatedAt = now))
        }
        _playbackSyncEvent.value = OrbitPlaybackSyncState(
            roomId = room.id,
            positionSeconds = safeSec,
            isPlaying = isPlayingNow,
            updatedAtMs = nowMs,
            updatedBy = actorKey,
            seq = seq,
            isHostSeek = true
        )
        scope.launch {
            OrbitApi.updateRoom(
                room.id,
                buildJsonObject {
                    put("playback_position_seconds", safeSec)
                    put("playback_updated_at", now)
                }
            )
            OrbitApi.insertEvent(
                roomId = room.id,
                actorId = currentUserId.takeIf { it.isNotBlank() },
                actorGuestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                eventType = "seek",
                payload = buildJsonObject {
                    put("position", safeSec)
                    put("is_playing", isPlayingNow)
                    put("updated_at", now)
                    put("updated_by", actorKey)
                    put("seq", seq)
                }
            )
            runCatching {
                reactionBroadcastChannel?.sendBroadcast(
                    event = "orbit_playback_sync",
                    payload = buildJsonObject {
                        put("position_seconds", safeSec)
                        put("is_playing", isPlayingNow)
                        put("updated_at", now)
                        put("updated_at_ms", nowMs)
                        put("updated_by", actorKey)
                        put("seq", seq)
                        put("is_seek", true)
                    }
                )
            }
        }
    }

    fun reportMediaDuration(queueItemId: String, durationSeconds: Double) {
        val durInt = normalizeIntSeconds(durationSeconds) ?: return
        if (durInt <= 0) return
        val existing = _roomState.value.queue.firstOrNull { it.id == queueItemId } ?: return
        if (existing.durationSeconds != null && existing.durationSeconds > 0.0) return
        if (!canControlMedia()) return
        scope.launch {
            OrbitApi.updateQueueItem(queueItemId, buildJsonObject { put("duration_seconds", durInt) })
            _roomState.update { prev ->
                prev.copy(queue = prev.queue.map { if (it.id == queueItemId) it.copy(durationSeconds = durInt.toDouble()) else it })
            }
        }
    }

    private suspend fun resolvePlayableMetadataIfNeeded(meta: OrbitMediaMetadata): OrbitMediaMetadata {
        val src = meta.source.lowercase(Locale.US)
        val safeUrl = meta.url.orEmpty()
        return when (src) {
            "megachat_post" -> meta
            "archive" -> {
                val id = meta.externalId?.takeIf { it.isNotBlank() }
                    ?: OrbitInviteCodeHelper.extractArchiveIdentifier(safeUrl)
                if (!id.isNullOrBlank() && !safeUrl.contains("/download/")) {
                    val resolved = OrbitMediaSearchApi.resolveArchivePlayableMedia(id, preferAudio = false).getOrNull()
                    if (resolved != null) {
                        meta.copy(
                            url = resolved.url,
                            thumbnailUrl = meta.thumbnailUrl ?: resolved.thumbnailUrl,
                            durationSeconds = meta.durationSeconds ?: resolved.durationSeconds,
                            artist = meta.artist ?: resolved.artist,
                            externalId = id
                        )
                    } else meta
                } else meta
            }
            "audius" -> {
                val id = meta.externalId?.takeIf { it.isNotBlank() }
                if (!id.isNullOrBlank()) {
                    val refreshed = OrbitMediaSearchApi.resolveAudiusStreamUrl(id)
                    if (!refreshed.isNullOrBlank()) meta.copy(url = refreshed) else meta
                } else meta
            }
            else -> meta
        }
    }

    fun playNowMedia(meta: OrbitMediaMetadata, note: String) {
        val room = _roomState.value.room ?: return
        if (!canControlMedia()) {
            suggestOrQueueMedia(meta, note)
            return
        }
        scope.launch {
            val resolved = resolvePlayableMetadataIfNeeded(meta)
            val currentPlaying = _roomState.value.queue.firstOrNull { it.id == room.currentQueueId || it.status == "playing" }
            if (currentPlaying != null) {
                OrbitApi.updateQueueItem(currentPlaying.id, buildJsonObject { put("status", "played") })
            }
            val inserted = OrbitApi.insertQueueItem(
                roomId = room.id,
                url = resolved.url,
                source = resolved.source,
                title = resolved.title,
                thumbnailUrl = resolved.thumbnailUrl,
                durationSeconds = resolved.durationSeconds,
                note = note,
                addedBy = currentUserId.takeIf { it.isNotBlank() },
                addedByGuestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                position = 0,
                status = "playing",
                artist = resolved.artist,
                externalId = resolved.externalId,
                postId = resolved.postId,
                postAuthorUsername = resolved.postAuthorUsername,
                postMediaType = resolved.postMediaType,
                isPrivatePost = resolved.isPrivatePost
            ).getOrNull() ?: return@launch
            lastAutoAdvancedQueueId = null
            val now = Instant.now().toString()
            OrbitApi.updateRoom(
                room.id,
                buildJsonObject {
                    put("current_queue_id", inserted.id)
                    put("current_media_index", 0)
                    put("playback_state", "playing")
                    put("playback_position_seconds", 0.0)
                    put("playback_updated_at", now)
                }
            )
            OrbitApi.insertEvent(
                roomId = room.id,
                actorId = currentUserId.takeIf { it.isNotBlank() },
                actorGuestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                eventType = "change_media",
                payload = buildJsonObject {
                    if (!resolved.isPrivatePost) {
                        put("title", resolved.title.orEmpty())
                        if (!resolved.url.isNullOrBlank()) put("url", resolved.url)
                    } else {
                        put("title", "MegaChat Post")
                    }
                    put("source", resolved.source)
                }
            )
            hydrateRoomData(room.id)
            emitToast(if (resolved.isPrivatePost) "Now playing post" else "Now playing: ${resolved.title.orEmpty().ifBlank { orbitSourceDisplayLabel(resolved.source) }}")
        }
    }

    fun suggestOrQueueMedia(meta: OrbitMediaMetadata, note: String) {
        val room = _roomState.value.room ?: return
        val controller = canControlMedia()
        val status = if (controller) "queued" else "suggested"
        if (!controller && !room.guestsCanSuggest) {
            emitToast("Host turned off media suggestions")
            return
        }
        val maxPos = _roomState.value.queue.filter { it.status == "queued" }.maxOfOrNull { it.position } ?: 0
        scope.launch {
            val resolved = resolvePlayableMetadataIfNeeded(meta)
            OrbitApi.insertQueueItem(
                roomId = room.id,
                url = resolved.url,
                source = resolved.source,
                title = resolved.title,
                thumbnailUrl = resolved.thumbnailUrl,
                durationSeconds = resolved.durationSeconds,
                note = note,
                addedBy = currentUserId.takeIf { it.isNotBlank() },
                addedByGuestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                position = maxPos + 1,
                status = status,
                artist = resolved.artist,
                externalId = resolved.externalId,
                postId = resolved.postId,
                postAuthorUsername = resolved.postAuthorUsername,
                postMediaType = resolved.postMediaType,
                isPrivatePost = resolved.isPrivatePost
            ).onSuccess {
                hydrateRoomData(room.id)
                emitToast(if (controller) "Added to queue" else "Suggestion sent to host")
            }.onFailure { err ->
                emitToast("Could not add media: ${err.message}")
            }
        }
    }

    fun addMultipleMediaToQueueOrSuggest(
        items: List<OrbitMediaMetadata>,
        note: String = "",
        playFirstIfHost: Boolean = false
    ) {
        val room = _roomState.value.room ?: return
        val capped = items.take(10)
        if (capped.isEmpty()) return
        val controller = canControlMedia()
        if (!controller && !room.guestsCanSuggest) {
            emitToast("Host turned off media suggestions")
            return
        }
        scope.launch {
            var nextPos = _roomState.value.queue.filter { it.status == "queued" }.maxOfOrNull { it.position } ?: 0
            var addedCount = 0
            var firstPlayed = false
            for ((idx, rawMeta) in capped.withIndex()) {
                val resolved = resolvePlayableMetadataIfNeeded(rawMeta)
                val shouldPlayNow = controller && playFirstIfHost && idx == 0 && !firstPlayed
                if (shouldPlayNow) {
                    _roomState.value.queue.filter { it.status == "playing" || it.id == room.currentQueueId }
                        .forEach { old -> OrbitApi.updateQueueItem(old.id, buildJsonObject { put("status", "played") }) }
                }
                val pos = if (shouldPlayNow) 0 else {
                    nextPos += 1
                    nextPos
                }
                val status = when {
                    shouldPlayNow -> "playing"
                    controller -> "queued"
                    else -> "suggested"
                }
                OrbitApi.insertQueueItem(
                    roomId = room.id,
                    url = resolved.url,
                    source = resolved.source,
                    title = resolved.title,
                    thumbnailUrl = resolved.thumbnailUrl,
                    durationSeconds = resolved.durationSeconds,
                    note = note,
                    addedBy = currentUserId.takeIf { it.isNotBlank() },
                    addedByGuestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                    position = pos,
                    status = status,
                    artist = resolved.artist,
                    externalId = resolved.externalId,
                    postId = resolved.postId,
                    postAuthorUsername = resolved.postAuthorUsername,
                    postMediaType = resolved.postMediaType,
                    isPrivatePost = resolved.isPrivatePost
                ).onSuccess { inserted ->
                    addedCount++
                    if (shouldPlayNow) {
                        firstPlayed = true
                        lastAutoAdvancedQueueId = null
                        OrbitApi.updateRoom(
                            room.id,
                            buildJsonObject {
                                put("current_queue_id", inserted.id)
                                put("current_media_index", 0)
                                put("playback_state", "playing")
                                put("playback_position_seconds", 0.0)
                                put("playback_updated_at", Instant.now().toString())
                            }
                        )
                    }
                }
            }
            hydrateRoomData(room.id)
            if (addedCount > 0) {
                emitToast(
                    when {
                        controller && firstPlayed -> "Playing first • ${addedCount - 1} queued"
                        controller -> "Added $addedCount item${if (addedCount == 1) "" else "s"} to queue"
                        else -> "Sent $addedCount suggestion${if (addedCount == 1) "" else "s"} to host"
                    }
                )
            } else {
                emitToast("Could not add selected items")
            }
        }
    }

    // ---- Music / Watch Discovery & My Library ----
    fun loadMusicDiscoveryData() {
        if (_isLoadingDiscovery.value) return
        _isLoadingDiscovery.value = true
        scope.launch {
            val uid = currentUserId
            val libRes = if (uid.isNotBlank()) OrbitApi.fetchUserLibrary(uid).getOrDefault(emptyList()) else emptyList()
            val recentRes = if (uid.isNotBlank()) OrbitApi.fetchRecentQueuedMedia(uid, 20).getOrDefault(emptyList()) else emptyList()
            val trendingRes = OrbitApi.fetchTrendingOrbitMedia(20).getOrDefault(emptyList())
            _userLibrary.value = libRes
            _recentMedia.value = recentRes
            _trendingMedia.value = trendingRes
            _isLoadingDiscovery.value = false
        }
    }

    fun saveToLibrary(meta: OrbitMediaMetadata) {
        val uid = currentUserId
        if (uid.isBlank()) {
            emitToast("Sign in to save to library")
            return
        }
        scope.launch {
            OrbitApi.saveToUserLibraryWithStatus(uid, meta).onSuccess { outcome ->
                val saved = outcome.item
                _userLibrary.update { cur ->
                    (listOf(saved) + cur.filterNot { it.id == saved.id || (it.source.equals(saved.source, true) && it.externalId == saved.externalId) })
                }
                emitToast(if (outcome.alreadySaved) "Already saved" else "Saved to library")
            }.onFailure { err ->
                Log.e(TAG, "saveToLibrary failed", err)
                emitToast("Could not save, try again")
            }
        }
    }

    fun deleteFromLibrary(libraryId: String) {
        val uid = currentUserId
        if (uid.isBlank()) return
        scope.launch {
            OrbitApi.deleteFromUserLibrary(uid, libraryId).onSuccess {
                _userLibrary.update { cur -> cur.filterNot { it.id == libraryId } }
                emitToast("Removed from My Library")
            }.onFailure { err ->
                emitToast("Could not remove: ${err.message}")
            }
        }
    }

    // ---- In-App Audio Upload Pipeline (orbit-media bucket, 25 MB limit) ----
    fun uploadAndCommitAudio(
        item: OrbitLocalAudioItem,
        playNow: Boolean,
        note: String = "",
        onDone: ((Boolean) -> Unit)? = null
    ) {
        val room = _roomState.value.room ?: run {
            emitToast("Join an Orbit room first")
            onDone?.invoke(false)
            return
        }
        if (currentUserId.isBlank()) {
            emitToast("Sign in again to upload audio")
            onDone?.invoke(false)
            return
        }
        val controller = canControlMedia()
        if (!controller && !room.guestsCanSuggest) {
            emitToast("Host turned off media suggestions")
            onDone?.invoke(false)
            return
        }
        if (!item.isSupportedFormat) {
            val msg = "Unsupported format (.${item.extension}). Choose mp3, m4a, wav, or ogg."
            _audioUploadError.value = msg
            emitToast(msg)
            onDone?.invoke(false)
            return
        }
        if (item.isOversized) {
            val msg = "Audio exceeds 25 MB limit (${OrbitMediaStoreHelper.formatBytesShort(item.sizeBytes)})."
            _audioUploadError.value = msg
            emitToast(msg)
            onDone?.invoke(false)
            return
        }
        if (_isUploadingAudio.value) {
            emitToast("An audio upload is already running")
            return
        }

        _audioUploadItem.value = item
        _audioUploadError.value = null
        _audioUploadProgress.value = 0.04f
        _isUploadingAudio.value = true

        activeAudioUploadJob = scope.launch {
            try {
                val uploaded = OrbitMediaUploader.uploadOrbitAudioItem(
                    context = context,
                    roomId = room.id,
                    item = item,
                    onProgress = { pct -> _audioUploadProgress.value = pct.coerceIn(0f, 1f) }
                ).getOrElse { err ->
                    Log.e(TAG, "uploadAndCommitAudio failed", err)
                    val raw = err.message.orEmpty()
                    val msg = if (raw.isBlank() || raw.contains("{") || raw.contains("}")) {
                        "Audio upload failed. Please try again."
                    } else raw
                    _audioUploadError.value = msg
                    emitToast(msg)
                    onDone?.invoke(false)
                    return@launch
                }

                val shouldPlayNow = playNow && controller
                if (shouldPlayNow) {
                    _roomState.value.queue.filter { it.status == "playing" || it.id == room.currentQueueId }
                        .forEach { old -> OrbitApi.updateQueueItem(old.id, buildJsonObject { put("status", "played") }) }
                }
                val maxPos = _roomState.value.queue.filter { it.status == "queued" }.maxOfOrNull { it.position } ?: 0
                val status = when {
                    shouldPlayNow -> "playing"
                    controller -> "queued"
                    else -> "suggested"
                }
                val inserted = OrbitApi.insertQueueItem(
                    roomId = room.id,
                    url = uploaded.url,
                    source = "uploaded_audio",
                    title = uploaded.title,
                    thumbnailUrl = uploaded.thumbnailUrl,
                    durationSeconds = uploaded.durationSeconds,
                    note = note.trim(),
                    addedBy = currentUserId,
                    addedByGuestId = null,
                    position = if (shouldPlayNow) 0 else maxPos + 1,
                    status = status,
                    artist = uploaded.artist,
                    externalId = uploaded.externalId
                ).getOrElse { err ->
                    val msg = "Uploaded, but queue failed: ${err.message}"
                    _audioUploadError.value = msg
                    emitToast(msg)
                    onDone?.invoke(false)
                    return@launch
                }

                if (shouldPlayNow) {
                    lastAutoAdvancedQueueId = null
                    OrbitApi.updateRoom(
                        room.id,
                        buildJsonObject {
                            put("current_queue_id", inserted.id)
                            put("current_media_index", 0)
                            put("playback_state", "playing")
                            put("playback_position_seconds", 0.0)
                            put("playback_updated_at", Instant.now().toString())
                        }
                    )
                    OrbitApi.insertEvent(
                        roomId = room.id,
                        actorId = currentUserId,
                        actorGuestId = null,
                        eventType = "change_media",
                        payload = buildJsonObject {
                            put("title", uploaded.title)
                            put("url", uploaded.url)
                            put("source", "uploaded_audio")
                        }
                    )
                }
                hydrateRoomData(room.id)
                _audioUploadItem.value = null
                _audioUploadError.value = null
                _audioUploadProgress.value = 0f
                emitToast(
                    when {
                        shouldPlayNow -> "Now playing: ${uploaded.title}"
                        controller -> "Added audio to queue"
                        else -> "Suggestion sent to host"
                    }
                )
                onDone?.invoke(true)
            } catch (_: CancellationException) {
                _audioUploadError.value = "Upload cancelled"
                emitToast("Audio upload cancelled")
                onDone?.invoke(false)
            } finally {
                _isUploadingAudio.value = false
                activeAudioUploadJob = null
            }
        }
    }

    fun cancelAudioUpload() {
        activeAudioUploadJob?.cancel()
        activeAudioUploadJob = null
        _isUploadingAudio.value = false
        _audioUploadProgress.value = 0f
    }

    fun clearAudioUploadState() {
        if (!_isUploadingAudio.value) {
            _audioUploadItem.value = null
            _audioUploadError.value = null
            _audioUploadProgress.value = 0f
        }
    }

    fun autoAdvanceOnMediaEnded(endedQueueItemId: String) {
        val room = _roomState.value.room ?: return
        if (!canControlMedia()) return
        if (endedQueueItemId.isBlank() || endedQueueItemId == lastAutoAdvancedQueueId) return
        lastAutoAdvancedQueueId = endedQueueItemId
        scope.launch {
            OrbitApi.updateQueueItem(endedQueueItemId, buildJsonObject { put("status", "played") })
            val next = _roomState.value.queue
                .filter { it.status == "queued" && it.id != endedQueueItemId }
                .minByOrNull { it.position }
            if (next != null) {
                playQueueItem(next)
            } else {
                OrbitApi.updateRoom(
                    room.id,
                    buildJsonObject {
                        put("playback_state", "paused")
                        put("playback_position_seconds", 0.0)
                        put("playback_updated_at", Instant.now().toString())
                    }
                )
                hydrateRoomData(room.id)
            }
        }
    }

    // ---- In-App Gallery Picker Selection & Upload Pipeline ----
    fun togglePendingPickerItem(item: OrbitLocalMediaItem) {
        val current = _pendingPickerSelection.value
        val exists = current.any { it.id == item.id }
        if (exists) {
            _pendingPickerSelection.value = current.filterNot { it.id == item.id }
        } else {
            if (current.size >= ORBIT_MAX_GALLERY_SELECTION) {
                onToast("Maximum $ORBIT_MAX_GALLERY_SELECTION items allowed")
                return
            }
            _pendingPickerSelection.value = current + item
        }
    }

    fun removePendingPickerItem(itemId: String) {
        _pendingPickerSelection.value = _pendingPickerSelection.value.filterNot { it.id == itemId }
    }

    fun clearPendingPickerSelection() {
        _pendingPickerSelection.value = emptyList()
    }

    fun clearFinishedUploadBanner() {
        if (!_isUploadingMedia.value) {
            _uploadQueueState.value = emptyList()
            _lastUploadError.value = null
        }
    }

    fun cancelGalleryUploads() {
        val job = activeUploadJob
        activeUploadJob = null
        job?.cancel()
        _isUploadingMedia.value = false
        _uploadQueueState.update { list ->
            list.map { st ->
                if (st.status == OrbitUploadStatus.PENDING || st.status == OrbitUploadStatus.UPLOADING) {
                    st.copy(status = OrbitUploadStatus.CANCELLED, errorMessage = "Upload cancelled")
                } else st
            }
        }
        onToast("Upload cancelled")
    }

    fun retryFailedUploads(isDataSaverEnabled: Boolean) {
        val failedItems = _uploadQueueState.value
            .filter { it.status == OrbitUploadStatus.FAILED || it.status == OrbitUploadStatus.CANCELLED }
            .map { it.item }
        if (failedItems.isEmpty()) {
            onToast("No failed uploads to retry")
            return
        }
        uploadAndCommitGalleryMedia(
            items = failedItems,
            playNow = lastUploadPlayNow,
            note = lastUploadNote,
            isDataSaverEnabled = isDataSaverEnabled,
            clearPickerSelectionOnStart = false
        )
    }

    fun uploadAndCommitGalleryMedia(
        items: List<OrbitLocalMediaItem>,
        playNow: Boolean,
        note: String,
        isDataSaverEnabled: Boolean,
        explicitRoomId: String? = null,
        clearPickerSelectionOnStart: Boolean = true,
        onComplete: ((successCount: Int, failCount: Int) -> Unit)? = null
    ) {
        val room = _roomState.value.room
        val roomId = explicitRoomId ?: room?.id
        if (roomId.isNullOrBlank()) {
            onToast("Start the Orbit first before uploading")
            onComplete?.invoke(0, items.size)
            return
        }
        if (currentUserId.isBlank()) {
            onToast("Sign in again to upload")
            onComplete?.invoke(0, items.size)
            return
        }
        val controller = if (explicitRoomId != null) true else canControlMedia()
        if (!controller && room != null && !room.guestsCanSuggest) {
            onToast("Host turned off media suggestions")
            onComplete?.invoke(0, items.size)
            return
        }
        if (items.isEmpty()) {
            onToast("Select media first")
            onComplete?.invoke(0, 0)
            return
        }
        if (_isUploadingMedia.value) {
            onToast("An upload is already in progress")
            return
        }

        lastUploadPlayNow = playNow && controller
        lastUploadNote = note
        lastUploadDataSaver = isDataSaverEnabled

        val initialStates = items.map { item ->
            if (item.isOversized) {
                val label = if (item.isVideo) "Video" else "Image"
                onToast("$label \"${item.cleanTitle}\" exceeds ${item.maxAllowedMb} MB limit")
                OrbitUploadItemState(
                    item = item,
                    status = OrbitUploadStatus.OVERSIZED,
                    progress = 0f,
                    errorMessage = "Exceeds ${item.maxAllowedMb} MB limit"
                )
            } else {
                OrbitUploadItemState(item = item, status = OrbitUploadStatus.PENDING, progress = 0f)
            }
        }
        _uploadQueueState.value = initialStates
        _lastUploadError.value = null
        if (clearPickerSelectionOnStart) {
            _pendingPickerSelection.value = emptyList()
        }

        val validCount = initialStates.count { it.status == OrbitUploadStatus.PENDING }
        if (validCount == 0) {
            _isUploadingMedia.value = false
            onComplete?.invoke(0, initialStates.size)
            return
        }

        _isUploadingMedia.value = true
        activeUploadJob = scope.launch {
            var successCount = 0
            var failCount = initialStates.count { it.status == OrbitUploadStatus.OVERSIZED }
            var firstInsertedPlayNow = false
            var nextQueuedPos = _roomState.value.queue
                .filter { it.status == "queued" }
                .maxOfOrNull { it.position } ?: 0

            for (idx in initialStates.indices) {
                val stateItem = initialStates[idx]
                if (stateItem.status == OrbitUploadStatus.OVERSIZED) continue
                val media = stateItem.item

                _uploadQueueState.update { list ->
                    list.mapIndexed { i, s ->
                        if (i == idx) s.copy(status = OrbitUploadStatus.UPLOADING, progress = 0.05f, errorMessage = null)
                        else s
                    }
                }

                try {
                    val uploadRes = OrbitMediaUploader.uploadOrbitItem(
                        context = context,
                        userId = currentUserId,
                        roomId = roomId,
                        item = media,
                        isDataSaverEnabled = isDataSaverEnabled,
                        onProgress = { pct ->
                            _uploadQueueState.update { list ->
                                list.mapIndexed { i, s ->
                                    if (i == idx && s.status == OrbitUploadStatus.UPLOADING) {
                                        s.copy(progress = pct.coerceIn(0f, 1f))
                                    } else s
                                }
                            }
                        }
                    )
                    val uploaded = uploadRes.getOrElse { err ->
                        Log.e(TAG, "uploadAndCommitGalleryMedia item failed", err)
                        val raw = err.message.orEmpty()
                        val msg = if (raw.isBlank() || raw.contains("{") || raw.contains("}")) {
                            "Upload failed. Please try again."
                        } else raw
                        failCount++
                        _lastUploadError.value = msg
                        _uploadQueueState.update { list ->
                            list.mapIndexed { i, s ->
                                if (i == idx) s.copy(status = OrbitUploadStatus.FAILED, progress = 0f, errorMessage = msg)
                                else s
                            }
                        }
                        onToast(msg)
                        continue
                    }

                    _lastUploadBucket.value = uploaded.bucketUsed

                    // Only insert orbit_queue row AFTER valid public URL is returned
                    val isFirstPlayNow = lastUploadPlayNow && !firstInsertedPlayNow
                    val status = when {
                        isFirstPlayNow -> "playing"
                        controller -> "queued"
                        else -> "suggested"
                    }
                    val pos = if (isFirstPlayNow) 0 else {
                        nextQueuedPos += 1
                        nextQueuedPos
                    }

                    if (isFirstPlayNow) {
                        _roomState.value.queue
                            .filter { it.status == "playing" || it.id == _roomState.value.room?.currentQueueId }
                            .forEach { old ->
                                OrbitApi.updateQueueItem(old.id, buildJsonObject { put("status", "played") })
                            }
                    }

                    val qRes = OrbitApi.insertQueueItem(
                        roomId = roomId,
                        url = uploaded.url,
                        source = uploaded.source,
                        title = uploaded.title,
                        thumbnailUrl = uploaded.thumbnailUrl,
                        durationSeconds = uploaded.durationSeconds,
                        note = note.trim(),
                        addedBy = currentUserId,
                        addedByGuestId = null,
                        position = pos,
                        status = status
                    )
                    qRes.onSuccess { inserted ->
                        if (isFirstPlayNow) {
                            firstInsertedPlayNow = true
                            val now = Instant.now().toString()
                            OrbitApi.updateRoom(
                                roomId,
                                buildJsonObject {
                                    put("current_queue_id", inserted.id)
                                    put("current_media_index", 0)
                                    put("playback_state", "playing")
                                    put("playback_position_seconds", 0.0)
                                    put("playback_updated_at", now)
                                }
                            )
                            OrbitApi.insertEvent(
                                roomId = roomId,
                                actorId = currentUserId,
                                actorGuestId = null,
                                eventType = "change_media",
                                payload = buildJsonObject {
                                    put("title", uploaded.title)
                                    put("url", uploaded.url)
                                    put("source", uploaded.source)
                                }
                            )
                        }
                        successCount++
                        _uploadQueueState.update { list ->
                            list.mapIndexed { i, s ->
                                if (i == idx) {
                                    s.copy(
                                        status = OrbitUploadStatus.DONE,
                                        progress = 1f,
                                        uploadedUrl = uploaded.url,
                                        thumbnailUrl = uploaded.thumbnailUrl,
                                        bucketUsed = uploaded.bucketUsed,
                                        errorMessage = null
                                    )
                                } else s
                            }
                        }
                    }.onFailure { err ->
                        val msg = "queue insert failed: ${err.message}"
                        failCount++
                        _lastUploadError.value = msg
                        _uploadQueueState.update { list ->
                            list.mapIndexed { i, s ->
                                if (i == idx) s.copy(status = OrbitUploadStatus.FAILED, errorMessage = msg)
                                else s
                            }
                        }
                        onToast("Uploaded, but queue failed: ${err.message}")
                    }
                } catch (_: CancellationException) {
                    _uploadQueueState.update { list ->
                        list.mapIndexed { i, s ->
                            if (i == idx || s.status == OrbitUploadStatus.PENDING || s.status == OrbitUploadStatus.UPLOADING) {
                                s.copy(status = OrbitUploadStatus.CANCELLED, errorMessage = "Upload cancelled")
                            } else s
                        }
                    }
                    break
                }
            }

            _isUploadingMedia.value = false
            activeUploadJob = null
            if (successCount > 0) {
                hydrateRoomData(roomId)
                val summary = if (failCount > 0) {
                    "Uploaded $successCount item${if (successCount == 1) "" else "s"} ($failCount failed)"
                } else if (lastUploadPlayNow && firstInsertedPlayNow) {
                    if (successCount > 1) "Playing first upload • ${successCount - 1} queued" else "Now playing upload"
                } else if (controller) {
                    "Added $successCount upload${if (successCount == 1) "" else "s"} to queue"
                } else {
                    "Suggested $successCount upload${if (successCount == 1) "" else "s"} to host"
                }
                onToast(summary)
                if (failCount == 0) {
                    // Auto-clear success progress banner cleanly after short moment
                    delay(1200L)
                    if (!_isUploadingMedia.value && _uploadQueueState.value.none { it.status == OrbitUploadStatus.FAILED }) {
                        _uploadQueueState.value = emptyList()
                    }
                }
            }
            onComplete?.invoke(successCount, failCount)
        }
    }

    fun playQueueItem(item: OrbitQueueItem) {
        val room = _roomState.value.room ?: return
        if (!canControlMedia()) {
            onToast("Only the host can switch media")
            return
        }
        scope.launch {
            _roomState.value.queue.filter { it.status == "playing" && it.id != item.id }.forEach { old ->
                OrbitApi.updateQueueItem(old.id, buildJsonObject { put("status", "played") })
            }
            OrbitApi.updateQueueItem(item.id, buildJsonObject { put("status", "playing"); put("position", 0) })
            val now = Instant.now().toString()
            OrbitApi.updateRoom(
                room.id,
                buildJsonObject {
                    put("current_queue_id", item.id)
                    put("current_media_index", 0)
                    put("playback_state", "playing")
                    put("playback_position_seconds", 0.0)
                    put("playback_updated_at", now)
                }
            )
            OrbitApi.insertEvent(
                roomId = room.id,
                actorId = currentUserId.takeIf { it.isNotBlank() },
                actorGuestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                eventType = "change_media",
                payload = buildJsonObject {
                    put("title", if (item.isMegaChatPost && !item.hasPublicSnapshot) "MegaChat Post" else item.safeTitle)
                }
            )
            hydrateRoomData(room.id)
        }
    }

    fun playNextQueueItem() {
        val room = _roomState.value.room ?: return
        if (!canControlMedia()) {
            onToast("Only the host can skip")
            return
        }
        val next = _roomState.value.queue.filter { it.status == "queued" }.minByOrNull { it.position }
        if (next == null) {
            onToast("No next item in queue")
            return
        }
        playQueueItem(next)
    }

    fun playPreviousQueueItem() {
        if (!canControlMedia()) {
            onToast("Only the host can go back")
            return
        }
        val prev = _roomState.value.queue.filter { it.status == "played" }.lastOrNull()
        if (prev == null) {
            onToast("No previous media in history")
            return
        }
        playQueueItem(prev)
    }

    fun approveSuggestedItem(item: OrbitQueueItem) = acceptSuggestion(item, playNow = false)

    fun acceptSuggestion(item: OrbitQueueItem, playNow: Boolean) {
        val room = _roomState.value.room ?: return
        if (!canControlMedia()) {
            emitToast("Only the host can manage suggestions")
            return
        }
        if (playNow) {
            playQueueItem(item)
            emitToast("Now playing suggestion")
            return
        }
        val maxPos = _roomState.value.queue.filter { it.status == "queued" }.maxOfOrNull { it.position } ?: 0
        scope.launch {
            OrbitApi.updateQueueItem(item.id, buildJsonObject { put("status", "queued"); put("position", maxPos + 1) })
            hydrateRoomData(room.id)
            emitToast("Added suggestion to queue")
        }
    }

    fun declineSuggestion(item: OrbitQueueItem) {
        val room = _roomState.value.room ?: return
        if (!canControlMedia()) return
        scope.launch {
            OrbitApi.updateQueueItem(item.id, buildJsonObject { put("status", "removed") })
            _roomState.update { prev -> prev.copy(queue = prev.queue.filterNot { it.id == item.id }) }
            OrbitApi.insertEvent(
                roomId = room.id,
                actorId = currentUserId.takeIf { it.isNotBlank() },
                actorGuestId = null,
                eventType = "suggestion_declined",
                payload = buildJsonObject {
                    put("queue_item_id", item.id)
                    put("title", if (item.isMegaChatPost && !item.hasPublicSnapshot) "MegaChat Post" else item.safeTitle)
                    if (!item.addedBy.isNullOrBlank()) put("target_user_id", item.addedBy)
                    if (!item.addedByGuestId.isNullOrBlank()) put("target_guest_id", item.addedByGuestId)
                }
            )
            emitToast("Suggestion declined")
        }
    }

    fun clearAllSuggestions() {
        val room = _roomState.value.room ?: return
        if (!canControlMedia()) return
        val suggested = _roomState.value.queue.filter { it.status == "suggested" }
        if (suggested.isEmpty()) return
        scope.launch {
            suggested.forEach { item ->
                OrbitApi.updateQueueItem(item.id, buildJsonObject { put("status", "removed") })
                if (!item.addedBy.isNullOrBlank() || !item.addedByGuestId.isNullOrBlank()) {
                    OrbitApi.insertEvent(
                        roomId = room.id,
                        actorId = currentUserId.takeIf { it.isNotBlank() },
                        actorGuestId = null,
                        eventType = "suggestion_declined",
                        payload = buildJsonObject {
                            put("queue_item_id", item.id)
                            put("title", if (item.isMegaChatPost && !item.hasPublicSnapshot) "MegaChat Post" else item.safeTitle)
                            if (!item.addedBy.isNullOrBlank()) put("target_user_id", item.addedBy)
                            if (!item.addedByGuestId.isNullOrBlank()) put("target_guest_id", item.addedByGuestId)
                        }
                    )
                }
            }
            _roomState.update { prev -> prev.copy(queue = prev.queue.filterNot { it.status == "suggested" }) }
            emitToast("Cleared all suggestions")
        }
    }

    fun removeOrDeclineQueueItem(item: OrbitQueueItem) {
        if (item.status == "suggested" && canControlMedia()) {
            declineSuggestion(item)
            return
        }
        scope.launch {
            OrbitApi.updateQueueItem(item.id, buildJsonObject { put("status", "removed") })
            _roomState.update { prev -> prev.copy(queue = prev.queue.filterNot { it.id == item.id }) }
        }
    }

    fun moveQueueItem(itemId: String, direction: Int) {
        val queued = _roomState.value.queue.filter { it.status == "queued" }.sortedBy { it.position }.toMutableList()
        val idx = queued.indexOfFirst { it.id == itemId }
        val target = idx + direction
        if (idx < 0 || target !in queued.indices) return
        val swapped = queued[idx]
        queued[idx] = queued[target]
        queued[target] = swapped
        scope.launch {
            queued.forEachIndexed { i, q ->
                OrbitApi.updateQueueItem(q.id, buildJsonObject { put("position", i + 1) })
            }
            _roomState.value.room?.id?.let { hydrateRoomData(it) }
        }
    }

    // ---- Host Theme Realtime Switch (Optimistic + Debounce + Revert on failure) ----
    fun changeRoomThemeLive(themeId: String) {
        val room = _roomState.value.room ?: return
        if (!isHost()) {
            onToast("Host controls theme")
            return
        }
        if (previousThemeBeforeOptimistic == null) {
            previousThemeBeforeOptimistic = room.themeId
        }
        // Optimistic immediate apply on host
        _roomState.update { it.copy(room = room.copy(themeId = themeId)) }
        themeUpdateJob?.cancel()
        themeUpdateJob = scope.launch {
            delay(120L)
            val fallback = previousThemeBeforeOptimistic ?: "nebula_purple"
            OrbitApi.updateRoomTheme(room.id, themeId).onSuccess { updated ->
                previousThemeBeforeOptimistic = null
                if (updated != null) {
                    _roomState.update { prev ->
                        prev.copy(room = mergeRoomPreservingHostPlayback(prev.room, updated))
                    }
                }
            }.onFailure { err ->
                previousThemeBeforeOptimistic = null
                _roomState.update { it.copy(room = it.room?.copy(themeId = fallback)) }
                onToast("Theme update failed: ${err.message}")
            }
        }
    }

    // ---- Host Participant Management ----
    fun approveParticipant(p: OrbitParticipant) = updatePart(p.id, buildJsonObject {
        put("status", "joined")
        put("joined_at", Instant.now().toString())
    }, "Approved")

    fun declineParticipant(p: OrbitParticipant) = updatePart(p.id, buildJsonObject { put("status", "declined") }, "Declined")

    fun undoDeclineParticipant(p: OrbitParticipant) = updatePart(p.id, buildJsonObject { put("status", "waiting") }, "Moved back to requests")

    fun toggleMuteParticipant(p: OrbitParticipant) {
        val next = !p.mutedByHost
        updatePart(p.id, buildJsonObject {
            put("muted_by_host", next)
            if (next) put("mic_on", false)
        }, if (next) "Muted participant" else "Unmuted participant")
    }

    fun toggleCanSpeak(p: OrbitParticipant) {
        val next = !p.canSpeak
        updatePart(p.id, buildJsonObject {
            put("can_speak", next)
            put("hand_raised", false)
            if (next) put("muted_by_host", false)
        }, if (next) "Speaker permission granted" else "Revoked speaking permission")
    }

    fun kickParticipant(p: OrbitParticipant) {
        val room = _roomState.value.room ?: return
        scope.launch {
            OrbitApi.updateParticipant(p.id, buildJsonObject {
                put("status", "kicked")
                put("left_at", Instant.now().toString())
            })
            OrbitApi.insertEvent(
                roomId = room.id,
                actorId = currentUserId.takeIf { it.isNotBlank() },
                actorGuestId = null,
                eventType = "kicked",
                payload = buildJsonObject { put("participant_id", p.id) }
            )
            hydrateRoomData(room.id)
            if (room.isPrivate) {
                refreshOngoingPrivateOrbits(showLoading = false)
            }
            emitToast("Participant removed")
        }
    }

    private fun updatePart(id: String, patch: kotlinx.serialization.json.JsonObject, toast: String) {
        scope.launch {
            OrbitApi.updateParticipant(id, patch).onSuccess {
                _roomState.value.room?.id?.let { hydrateRoomData(it) }
                emitToast(toast)
            }.onFailure { err ->
                emitToast("Action failed: ${err.message}")
            }
        }
    }

    // ---- Room Toggles / Expiry / Invite Revoke ----
    fun updateRoomToggle(field: String, value: Boolean) {
        val room = _roomState.value.room ?: return
        if (!isHost()) return
        scope.launch {
            OrbitApi.updateRoom(room.id, buildJsonObject { put(field, value) }).onSuccess { updated ->
                if (updated != null) _roomState.update { prev ->
                    prev.copy(room = mergeRoomPreservingHostPlayback(prev.room, updated))
                }
            }.onFailure { err ->
                emitToast("Could not update: ${err.message}")
            }
        }
    }

    fun updateRoomExpiry(hours: Int?) {
        val room = _roomState.value.room ?: return
        val inv = _roomState.value.invite
        if (!isHost()) return
        val newExp = OrbitInviteCodeHelper.expiryIsoFromHours(hours)
        val expiryLabel = when (hours) {
            1 -> "1h"
            24 -> "24h"
            168 -> "7d"
            else -> "Never"
        }
        scope.launch {
            val roomPatch = buildJsonObject {
                if (newExp != null) put("invite_expires_at", newExp) else put("invite_expires_at", JsonNull)
            }
            val roomRes = OrbitApi.updateRoom(room.id, roomPatch)
            if (roomRes.isFailure) {
                emitToast("Could not update invite expiry: ${roomRes.exceptionOrNull()?.message ?: "unknown error"}")
                return@launch
            }
            val updatedRoom = roomRes.getOrNull() ?: room.copy(inviteExpiresAt = newExp)
            if (inv != null) {
                OrbitApi.revokeInvite(inv.id)
            }
            val newCode = if (room.isPrivate) OrbitInviteCodeHelper.generatePrivateCode() else OrbitInviteCodeHelper.generateOpenCode()
            OrbitApi.createInvite(room.id, newCode, inv?.invitedUserId, newExp).onSuccess { created ->
                activeRoomCode = created.code
                _roomState.update { prev ->
                    prev.copy(
                        invite = created,
                        room = mergeRoomPreservingHostPlayback(prev.room, updatedRoom.copy(inviteExpiresAt = newExp))
                    )
                }
                emitToast("Invite link expiry set to $expiryLabel")
                if (room.isPrivate) {
                    refreshOngoingPrivateOrbits(showLoading = false)
                }
            }.onFailure { err ->
                _roomState.update { prev ->
                    prev.copy(room = mergeRoomPreservingHostPlayback(prev.room, updatedRoom.copy(inviteExpiresAt = newExp)))
                }
                emitToast("Could not update invite link: ${err.message ?: "error"}")
            }
        }
    }

    fun regenerateInvite() {
        val room = _roomState.value.room ?: return
        val inv = _roomState.value.invite
        if (!isHost()) return
        scope.launch {
            if (inv != null) OrbitApi.revokeInvite(inv.id)
            val newCode = if (room.isPrivate) OrbitInviteCodeHelper.generatePrivateCode() else OrbitInviteCodeHelper.generateOpenCode()
            OrbitApi.createInvite(room.id, newCode, inv?.invitedUserId, room.inviteExpiresAt).onSuccess { created ->
                activeRoomCode = created.code
                _roomState.update { it.copy(invite = created) }
                emitToast("Invite link revoked & regenerated")
                if (room.isPrivate) {
                    refreshOngoingPrivateOrbits(showLoading = false)
                }
            }.onFailure { err ->
                emitToast("Could not regenerate link: ${err.message}")
            }
        }
    }

    fun leaveOrbit() {
        val room = _roomState.value.room
        val self = _roomState.value.selfParticipant
        if (room != null) {
            reactionFlushJob?.cancel()
            reactionFlushJob = null
            scope.launch {
                flushPendingReactions()
                val latestReactions = OrbitApi.fetchOrbitReactions(room.id).getOrNull()
                if (latestReactions != null) {
                    applyServerReactionRows(roomId = room.id, rows = latestReactions, spawnRemoteFloats = false)
                }
                captureSummaryAndDisconnect(room)
                if (self != null && !self.status.equals("kicked", true)) {
                    OrbitApi.updateParticipant(self.id, buildJsonObject {
                        put("status", "left")
                        put("mic_on", false)
                        put("left_at", Instant.now().toString())
                    })
                    OrbitApi.insertEvent(
                        roomId = room.id,
                        actorId = currentUserId.takeIf { it.isNotBlank() },
                        actorGuestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                        eventType = "left"
                    )
                }
                if (room.isPrivate) {
                    refreshOngoingPrivateOrbits(showLoading = false)
                }
            }
        } else {
            liveKit.disconnect()
            unsubscribeRealtime()
        }
    }

    fun endOrbit() {
        val room = _roomState.value.room ?: return
        if (!isHost()) return
        val now = Instant.now().toString()
        val endedRoom = room.copy(status = "ended", endedAt = now, playbackState = "paused")
        reactionFlushJob?.cancel()
        reactionFlushJob = null
        _summaryCleanupState.update { state ->
            state.copy(
                inProgressRoomId = if (state.inProgressRoomId == room.id) null else state.inProgressRoomId,
                lastErrorRoomId = if (state.lastErrorRoomId == room.id) null else state.lastErrorRoomId,
                lastErrorMessage = if (state.lastErrorRoomId == room.id) null else state.lastErrorMessage,
                completedCleanupRoomIds = state.completedCleanupRoomIds - room.id
            )
        }
        scope.launch {
            flushPendingReactions()
            OrbitApi.updateRoom(room.id, buildJsonObject {
                put("status", "ended")
                put("ended_at", now)
                put("playback_state", "paused")
            })
            OrbitApi.insertEvent(
                roomId = room.id,
                actorId = currentUserId.takeIf { it.isNotBlank() },
                actorGuestId = null,
                eventType = "ended"
            )
            val latestReactions = OrbitApi.fetchOrbitReactions(room.id).getOrNull()
            if (latestReactions != null) {
                applyServerReactionRows(roomId = room.id, rows = latestReactions, spawnRemoteFloats = false)
            }
            // Never delete uploaded media immediately when ending Orbit (even when save_replay = false).
            // Cron deletes un-saved uploaded media after 24h, or host can clean up manually in Summary.
                captureSummaryAndDisconnect(endedRoom)
            removeOngoingPrivateRoomLocally(room.id)
            refreshOngoingPrivateOrbits(showLoading = false)
            if (!room.saveReplay) {
                onToast("Orbit ended, media cleanup scheduled")
            }
        }
    }

    private fun captureSummaryAndDisconnect(room: OrbitRoom) {
        val cur = _roomState.value
        unsubscribeRealtime()
        liveKit.disconnect()
        _roomState.update {
            it.copy(
                lastSummaryRoom = room,
                lastSummaryParticipants = cur.participants,
                lastSummaryQueue = cur.queue,
                lastSummaryEvents = cur.events,
                lastSummaryCommentLikes = cur.commentLikes,
                lastSummaryReactions = cur.reactionRows,
                lastSummaryInviteCode = cur.invite?.code.orEmpty(),
                room = null,
                isLiveKitConnected = false,
                isMicEnabledLocal = false
            )
        }
    }

    fun refreshSummaryBreakdown(roomId: String) {
        if (roomId.isBlank()) return
        scope.launch {
            val reactions = OrbitApi.fetchOrbitReactions(roomId).getOrNull()
            val likes = OrbitApi.fetchOrbitCommentLikes(roomId).getOrNull()
            val events = OrbitApi.fetchEvents(roomId, limit = 200).getOrNull()
            val parts = OrbitApi.fetchParticipants(roomId).getOrNull()
            val missingIds = buildList {
                reactions?.mapNotNullTo(this) { it.userId }
                likes?.mapNotNullTo(this) { it.userId }
                events?.mapNotNullTo(this) { it.actorId }
                parts?.mapNotNullTo(this) { it.userId }
            }.distinct().filter { it.isNotBlank() && it !in _roomState.value.profileCache }
            val loadedProfiles = if (missingIds.isNotEmpty()) OrbitApi.fetchProfilesLite(missingIds) else emptyMap()
            _roomState.update { cur ->
                if (cur.lastSummaryRoom?.id != roomId) cur
                else cur.copy(
                    lastSummaryReactions = reactions ?: cur.lastSummaryReactions,
                    lastSummaryCommentLikes = likes ?: cur.lastSummaryCommentLikes,
                    lastSummaryEvents = events ?: cur.lastSummaryEvents,
                    lastSummaryParticipants = parts ?: cur.lastSummaryParticipants,
                    profileCache = if (loadedProfiles.isNotEmpty()) cur.profileCache + loadedProfiles else cur.profileCache
                )
            }
        }
    }

    private fun isOrbitMediaBucketUrl(url: String?): Boolean {
        val clean = url?.trim()?.lowercase(Locale.US).orEmpty()
        return clean.contains("/storage/v1/object/") && clean.contains("/orbit-media/")
    }

    private fun applyLocalCleanupToQueue(items: List<OrbitQueueItem>): List<OrbitQueueItem> =
        items.map { item ->
            val uploadedMedia = isOrbitMediaBucketUrl(item.url)
            val uploadedThumb = isOrbitMediaBucketUrl(item.thumbnailUrl)
            if (uploadedMedia || uploadedThumb) {
                item.copy(thumbnailUrl = if (uploadedThumb || uploadedMedia) null else item.thumbnailUrl)
            } else {
                // External YouTube / Spotify / SoundCloud / web links remain untouched
                item
            }
        }

    // ---- Replay ----
    fun loadReplay(roomId: String, onReady: () -> Unit, onError: (String) -> Unit) {
        scope.launch {
            val room = OrbitApi.fetchRoom(roomId).getOrNull()
            if (room == null) {
                onError("Replay not found")
                return@launch
            }
            val parts = OrbitApi.fetchParticipants(roomId).getOrNull().orEmpty()
            val queue = OrbitApi.fetchQueue(roomId).getOrNull().orEmpty()
            val events = OrbitApi.fetchEvents(roomId, limit = 200).getOrNull().orEmpty()
            val likes = OrbitApi.fetchOrbitCommentLikes(roomId).getOrNull().orEmpty()
            val reactions = OrbitApi.fetchOrbitReactions(roomId).getOrNull().orEmpty()
            val profiles = OrbitApi.fetchProfilesLite(
                parts.mapNotNull { it.userId } +
                    events.mapNotNull { it.actorId } +
                    likes.mapNotNull { it.userId } +
                    reactions.mapNotNull { it.userId } +
                    listOf(room.hostId)
            )
            _replayRoom.value = room
            _replayParticipants.value = parts
            _replayQueue.value = queue
            _replayEvents.value = events
            _replayLikes.value = likes
            _replayReactions.value = reactions
            _roomState.update { prev -> prev.copy(profileCache = prev.profileCache + profiles) }
            onReady()
        }
    }

    fun deleteReplay(roomId: String, onDone: () -> Unit) {
        if (_deleteReplayState.value.inProgressRoomId == roomId) return
        val knownRoom = _replayRoom.value?.takeIf { it.id == roomId }
            ?: _myOrbits.value.firstOrNull { it.room.id == roomId }?.room
            ?: _roomState.value.room?.takeIf { it.id == roomId }
            ?: _roomState.value.lastSummaryRoom?.takeIf { it.id == roomId }

        val activeLiveRoom = _roomState.value.room?.takeIf { it.id == roomId && it.isLive }
        if (knownRoom?.isLive == true || activeLiveRoom != null) {
            onToast("Cannot delete replay while Orbit room is live")
            return
        }
        val uid = currentUserId
        if (uid.isBlank() || (knownRoom != null && knownRoom.hostId != uid)) {
            onToast("Only the Orbit host can delete replay media")
            return
        }

        _deleteReplayState.update {
            it.copy(inProgressRoomId = roomId, lastErrorRoomId = null, lastErrorMessage = null)
        }
        scope.launch {
            val verifiedRoom = knownRoom ?: OrbitApi.fetchRoom(roomId).getOrNull()
            if (verifiedRoom == null) {
                val err = "Orbit room not found"
                _deleteReplayState.update {
                    it.copy(inProgressRoomId = null, lastErrorRoomId = roomId, lastErrorMessage = err)
                }
                onToast(err)
                return@launch
            }
            if (verifiedRoom.isLive) {
                val err = "Cannot delete replay while Orbit room is live"
                _deleteReplayState.update {
                    it.copy(inProgressRoomId = null, lastErrorRoomId = null, lastErrorMessage = null)
                }
                onToast(err)
                return@launch
            }
            if (verifiedRoom.hostId != uid) {
                val err = "Only the Orbit host can delete replay media"
                _deleteReplayState.update {
                    it.copy(inProgressRoomId = null, lastErrorRoomId = null, lastErrorMessage = null)
                }
                onToast(err)
                return@launch
            }

            OrbitApi.invokeCleanupOrbitMedia(roomId = roomId, forceDeleteReplay = true).onSuccess {
                _myOrbits.update { list ->
                    list.map { row ->
                        if (row.room.id == roomId) {
                            val updatedCover = if (isOrbitMediaBucketUrl(row.coverThumbnailUrl)) null else row.coverThumbnailUrl
                            row.copy(
                                room = row.room.copy(saveReplay = false),
                                coverThumbnailUrl = updatedCover
                            )
                        } else row
                    }
                }
                if (_replayRoom.value?.id == roomId) {
                    _replayRoom.value = _replayRoom.value?.copy(saveReplay = false)
                    _replayQueue.update { applyLocalCleanupToQueue(it) }
                }
                _roomState.update { cur ->
                    if (cur.lastSummaryRoom?.id == roomId) {
                        cur.copy(
                            lastSummaryRoom = cur.lastSummaryRoom.copy(saveReplay = false),
                            lastSummaryQueue = applyLocalCleanupToQueue(cur.lastSummaryQueue)
                        )
                    } else cur
                }
                _deleteReplayState.update {
                    it.copy(
                        inProgressRoomId = null,
                        lastErrorRoomId = null,
                        lastErrorMessage = null,
                        completedCleanupRoomIds = it.completedCleanupRoomIds + roomId
                    )
                }
                onToast("Replay media deleted")
                loadMyOrbits(showErrorToast = false)
                onDone()
            }.onFailure { err ->
                val exactError = err.message?.takeIf { it.isNotBlank() } ?: "Could not delete replay media"
                _deleteReplayState.update {
                    it.copy(
                        inProgressRoomId = null,
                        lastErrorRoomId = roomId,
                        lastErrorMessage = exactError
                    )
                }
                onToast(exactError)
            }
        }
    }

    fun cleanupSummaryMediaNow(roomId: String, onDone: () -> Unit = {}) {
        if (_summaryCleanupState.value.inProgressRoomId == roomId) return
        val knownRoom = _roomState.value.lastSummaryRoom?.takeIf { it.id == roomId }
            ?: _roomState.value.room?.takeIf { it.id == roomId }
        val activeLiveRoom = _roomState.value.room?.takeIf { it.id == roomId && it.isLive }
        if (knownRoom == null || knownRoom.isLive || activeLiveRoom != null) {
            onToast("Cannot clean up media while Orbit room is live")
            return
        }
        val uid = currentUserId
        if (uid.isBlank() || knownRoom.hostId != uid) {
            onToast("Only the Orbit host can delete uploaded media")
            return
        }
        if (knownRoom.saveReplay) {
            onToast("Summary cleanup is only available when Save Replay is off")
            return
        }

        _summaryCleanupState.update {
            it.copy(inProgressRoomId = roomId, lastErrorRoomId = null, lastErrorMessage = null)
        }
        scope.launch {
            OrbitApi.invokeCleanupOrbitMedia(roomId = roomId, forceDeleteReplay = false).onSuccess {
                _roomState.update { cur ->
                    if (cur.lastSummaryRoom?.id == roomId) {
                        cur.copy(lastSummaryQueue = applyLocalCleanupToQueue(cur.lastSummaryQueue))
                    } else cur
                }
                _myOrbits.update { list ->
                    list.map { row ->
                        if (row.room.id == roomId && isOrbitMediaBucketUrl(row.coverThumbnailUrl)) {
                            row.copy(coverThumbnailUrl = null)
                        } else row
                    }
                }
                _summaryCleanupState.update {
                    it.copy(
                        inProgressRoomId = null,
                        lastErrorRoomId = null,
                        lastErrorMessage = null,
                        completedCleanupRoomIds = it.completedCleanupRoomIds + roomId
                    )
                }
                onToast("Media deleted")
                onDone()
            }.onFailure { err ->
                val exactError = err.message?.takeIf { it.isNotBlank() } ?: "Could not delete uploaded media"
                _summaryCleanupState.update {
                    it.copy(
                        inProgressRoomId = null,
                        lastErrorRoomId = roomId,
                        lastErrorMessage = exactError
                    )
                }
                onToast(exactError)
            }
        }
    }

    fun toggleReplayCommentLike(roomId: String, commentEventId: String) {
        val uid = currentUserId.takeIf { it.isNotBlank() }
        if (uid == null) {
            onToast("Sign in to like comments")
            return
        }
        val lockKey = "replay_$commentEventId"
        if (!commentLikeInFlight.add(lockKey)) return
        val liked = _replayLikes.value.any { it.commentEventId == commentEventId && it.userId == uid }
        scope.launch {
            try {
                if (liked) {
                    OrbitApi.deleteOrbitCommentLike(roomId, commentEventId, uid, null).onSuccess {
                        _replayLikes.update { list -> list.filterNot { it.commentEventId == commentEventId && it.userId == uid } }
                    }
                } else {
                    OrbitApi.insertOrbitCommentLike(roomId, commentEventId, uid, null).onSuccess { added ->
                        _replayLikes.update { list ->
                            if (list.any { it.commentEventId == commentEventId && it.userId == uid }) list
                            else list + added
                        }
                    }
                }
            } finally {
                commentLikeInFlight.remove(lockKey)
            }
        }
    }

    fun computeExpectedPlaybackPosition(room: OrbitRoom): Double {
        if (!room.isPlaying) return room.playbackPositionSeconds
        val updatedMs = parseOrbitIsoMs(room.playbackUpdatedAt)
        if (updatedMs <= 0L) return room.playbackPositionSeconds
        val deltaSec = ((System.currentTimeMillis() - updatedMs) / 1000.0).coerceAtLeast(0.0)
        return room.playbackPositionSeconds + deltaSec
    }

    fun dispose() {
        unsubscribeRealtime()
        unsubscribeOngoingPrivateOrbits()
        OrbitLivePrivatePresenceRegistry.clear()
        liveKit.disconnect()
    }
}
