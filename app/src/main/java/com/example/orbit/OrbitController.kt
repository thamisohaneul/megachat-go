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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.util.Locale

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

    private var activeUploadJob: Job? = null
    private var lastUploadPlayNow: Boolean = true
    private var lastUploadNote: String = ""
    private var lastUploadDataSaver: Boolean = false

    private var realtimeChannels: List<SupabaseClient.SupabaseChannel> = emptyList()
    private var subscribedRoomId: String? = null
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
        val changed = resolvedUid != currentUserId
        currentUserId = resolvedUid
        currentUserName = name.ifBlank { "Me" }
        currentUserAvatar = avatar
        if (currentUserId.isNotBlank()) {
            val cached = OrbitSettingsLocalCache.load(context, currentUserId)
            if (cached != null) {
                _hostSettings.value = cached
            } else if (changed) {
                _hostSettings.value = OrbitHostSettings(userId = currentUserId)
            }
        } else {
            hostSettingsVersion++
            _hostSettings.value = OrbitHostSettings()
        }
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

            if (initialMedia != null && initialMedia.url.isNotBlank()) {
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
                    status = "playing"
                ).onSuccess { qItem ->
                    OrbitApi.updateRoom(
                        room.id,
                        buildJsonObject {
                            put("current_queue_id", qItem.id)
                            put("playback_state", "paused")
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
        val code = OrbitInviteCodeHelper.extractCode(rawCodeOrLink)
        if (code.isBlank()) {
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
            val res = OrbitApi.invokeOrbitJoin(code = code, guestId = guestId, guestName = guestName)
            _roomState.update { it.copy(isJoining = false) }
            when (res.status.lowercase(Locale.US)) {
                "joined" -> {
                    val room = res.room
                    if (room == null) {
                        val err = friendlyOrbitError("unknown")
                        _roomState.update { it.copy(errorCode = "unknown", errorMessage = err.second) }
                        onError("unknown", err.second, null)
                        return@launch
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
                    val codeErr = res.errorCode ?: "unknown"
                    val msg = res.errorMessage ?: friendlyOrbitError(codeErr).second
                    _roomState.update {
                        it.copy(errorCode = codeErr, errorMessage = msg, room = res.room)
                    }
                    onError(codeErr, msg, res.room)
                }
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

    private fun applyJoinedRoom(
        room: OrbitRoom,
        invite: OrbitInvite?,
        self: OrbitParticipant?,
        lkUrl: String?,
        lkToken: String?,
        lkRoomName: String?
    ) {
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
        val userIds = buildList {
            r?.hostId?.let { add(it) }
            parts.mapNotNullTo(this) { it.userId }
            events.mapNotNullTo(this) { it.actorId }
            queue.mapNotNullTo(this) { it.addedBy }
        }
        val profiles = OrbitApi.fetchProfilesLite(userIds)
        val guestId = OrbitGuestPrefs.getOrCreateGuestId(context)
        val selfPart = parts.firstOrNull { p ->
            (currentUserId.isNotBlank() && p.userId == currentUserId) ||
                (currentUserId.isBlank() && p.guestId == guestId)
        }
        _roomState.update { prev ->
            prev.copy(
                room = r ?: prev.room,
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
                    _roomState.update { it.copy(room = fresh) }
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
                    _roomState.update { it.copy(queue = queue) }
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
                    _roomState.update { it.copy(commentLikes = likes) }
                }
            }
        )
    }

    fun onAppResumed() {
        val rid = _roomState.value.room?.id ?: return
        if (_roomState.value.room?.isLive != true) return
        subscribeRealtime(rid)
        scope.launch { hydrateRoomData(rid) }
    }

    fun unsubscribeRealtime() {
        realtimeChannels.forEach { ch -> runCatching { ch.unsubscribe() } }
        realtimeChannels = emptyList()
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
    fun toggleCommentLike(commentEventId: String) {
        val room = _roomState.value.room ?: return
        val uid = currentUserId.takeIf { it.isNotBlank() }
        if (uid == null) {
            // Guest local toggle with honest toast
            _roomState.update { prev ->
                val next = if (commentEventId in prev.guestLocalLikedCommentIds) {
                    prev.guestLocalLikedCommentIds - commentEventId
                } else {
                    prev.guestLocalLikedCommentIds + commentEventId
                }
                prev.copy(guestLocalLikedCommentIds = next)
            }
            onToast("Liked locally — sign in to save likes")
            return
        }
        val alreadyLiked = _roomState.value.commentLikes.any {
            it.commentEventId == commentEventId && it.userId == uid
        }
        scope.launch {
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
                        prev.copy(commentLikes = prev.commentLikes + added)
                    }
                }.onFailure { err ->
                    onToast("Could not like: ${err.message}")
                }
            }
        }
    }

    fun sendReaction(reactionKey: String) {
        val room = _roomState.value.room ?: return
        if (!room.allowReactions) {
            onToast("Reactions are turned off by the host")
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
                eventType = "reaction",
                payload = buildJsonObject {
                    put("reaction", reactionKey)
                    put("name", displayName)
                }
            ).onSuccess { ev ->
                _roomState.update { prev ->
                    if (prev.events.any { it.id == ev.id }) prev
                    else prev.copy(events = prev.events + ev)
                }
            }.onFailure { err ->
                onToast("Reaction failed: ${err.message}")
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
        val now = Instant.now().toString()
        _roomState.update {
            it.copy(room = room.copy(playbackState = if (nextPlaying) "playing" else "paused", playbackPositionSeconds = pos, playbackUpdatedAt = now))
        }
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
                payload = buildJsonObject { put("position", pos) }
            )
        }
    }

    fun seekTo(seconds: Double) {
        val room = _roomState.value.room ?: return
        if (!canControlMedia()) {
            onToast("Only the host can seek")
            return
        }
        val safeSec = seconds.coerceAtLeast(0.0)
        val now = Instant.now().toString()
        _roomState.update {
            it.copy(room = room.copy(playbackPositionSeconds = safeSec, playbackUpdatedAt = now))
        }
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
                payload = buildJsonObject { put("position", safeSec) }
            )
        }
    }

    fun reportMediaDuration(queueItemId: String, durationSeconds: Double) {
        if (durationSeconds <= 0.0) return
        val existing = _roomState.value.queue.firstOrNull { it.id == queueItemId } ?: return
        if (existing.durationSeconds != null && existing.durationSeconds > 0.0) return
        if (!canControlMedia()) return
        scope.launch {
            OrbitApi.updateQueueItem(queueItemId, buildJsonObject { put("duration_seconds", durationSeconds) })
            _roomState.update { prev ->
                prev.copy(queue = prev.queue.map { if (it.id == queueItemId) it.copy(durationSeconds = durationSeconds) else it })
            }
        }
    }

    fun playNowMedia(meta: OrbitMediaMetadata, note: String) {
        val room = _roomState.value.room ?: return
        if (!canControlMedia()) {
            suggestOrQueueMedia(meta, note)
            return
        }
        scope.launch {
            val currentPlaying = _roomState.value.queue.firstOrNull { it.id == room.currentQueueId || it.status == "playing" }
            if (currentPlaying != null) {
                OrbitApi.updateQueueItem(currentPlaying.id, buildJsonObject { put("status", "played") })
            }
            val inserted = OrbitApi.insertQueueItem(
                roomId = room.id,
                url = meta.url,
                source = meta.source,
                title = meta.title,
                thumbnailUrl = meta.thumbnailUrl,
                durationSeconds = meta.durationSeconds,
                note = note,
                addedBy = currentUserId.takeIf { it.isNotBlank() },
                addedByGuestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                position = 0,
                status = "playing"
            ).getOrNull() ?: return@launch
            val now = Instant.now().toString()
            OrbitApi.updateRoom(
                room.id,
                buildJsonObject {
                    put("current_queue_id", inserted.id)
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
                payload = buildJsonObject { put("title", meta.title); put("url", meta.url) }
            )
            hydrateRoomData(room.id)
            onToast("Now playing: ${meta.title}")
        }
    }

    fun suggestOrQueueMedia(meta: OrbitMediaMetadata, note: String) {
        val room = _roomState.value.room ?: return
        val controller = canControlMedia()
        val status = if (controller) "queued" else "suggested"
        if (!controller && !room.guestsCanSuggest) {
            onToast("Host turned off media suggestions")
            return
        }
        val maxPos = _roomState.value.queue.filter { it.status == "queued" }.maxOfOrNull { it.position } ?: 0
        scope.launch {
            OrbitApi.insertQueueItem(
                roomId = room.id,
                url = meta.url,
                source = meta.source,
                title = meta.title,
                thumbnailUrl = meta.thumbnailUrl,
                durationSeconds = meta.durationSeconds,
                note = note,
                addedBy = currentUserId.takeIf { it.isNotBlank() },
                addedByGuestId = if (currentUserId.isBlank()) OrbitGuestPrefs.getOrCreateGuestId(context) else null,
                position = maxPos + 1,
                status = status
            ).onSuccess {
                hydrateRoomData(room.id)
                onToast(if (controller) "Added to queue" else "Sent suggestion to host")
            }.onFailure { err ->
                onToast("Could not add media: ${err.message}")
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
            onToast("Sign in to upload")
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
                        val msg = err.message ?: "Upload failed"
                        failCount++
                        _lastUploadError.value = msg
                        _uploadQueueState.update { list ->
                            list.mapIndexed { i, s ->
                                if (i == idx) s.copy(status = OrbitUploadStatus.FAILED, progress = 0f, errorMessage = msg)
                                else s
                            }
                        }
                        onToast("Upload failed: $msg")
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
                payload = buildJsonObject { put("title", item.title) }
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

    fun approveSuggestedItem(item: OrbitQueueItem) {
        val maxPos = _roomState.value.queue.filter { it.status == "queued" }.maxOfOrNull { it.position } ?: 0
        scope.launch {
            OrbitApi.updateQueueItem(item.id, buildJsonObject { put("status", "queued"); put("position", maxPos + 1) })
            _roomState.value.room?.id?.let { hydrateRoomData(it) }
            onToast("Approved to queue")
        }
    }

    fun removeOrDeclineQueueItem(item: OrbitQueueItem) {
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
                    _roomState.update { it.copy(room = updated) }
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
                if (updated != null) _roomState.update { it.copy(room = updated) }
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
                _roomState.update {
                    it.copy(
                        invite = created,
                        room = updatedRoom.copy(inviteExpiresAt = newExp)
                    )
                }
                emitToast("Invite link expiry set to $expiryLabel")
            }.onFailure { err ->
                _roomState.update { it.copy(room = updatedRoom.copy(inviteExpiresAt = newExp)) }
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
            }.onFailure { err ->
                emitToast("Could not regenerate link: ${err.message}")
            }
        }
    }

    fun leaveOrbit() {
        val room = _roomState.value.room
        val self = _roomState.value.selfParticipant
        if (room != null) {
            captureSummaryAndDisconnect(room)
            scope.launch {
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
        _summaryCleanupState.update { state ->
            state.copy(
                inProgressRoomId = if (state.inProgressRoomId == room.id) null else state.inProgressRoomId,
                lastErrorRoomId = if (state.lastErrorRoomId == room.id) null else state.lastErrorRoomId,
                lastErrorMessage = if (state.lastErrorRoomId == room.id) null else state.lastErrorMessage,
                completedCleanupRoomIds = state.completedCleanupRoomIds - room.id
            )
        }
        scope.launch {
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
            // Never delete uploaded media immediately when ending Orbit (even when save_replay = false).
            // Cron deletes un-saved uploaded media after 24h, or host can clean up manually in Summary.
            captureSummaryAndDisconnect(endedRoom)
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
                lastSummaryInviteCode = cur.invite?.code.orEmpty(),
                room = null,
                isLiveKitConnected = false,
                isMicEnabledLocal = false
            )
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
            val profiles = OrbitApi.fetchProfilesLite(
                parts.mapNotNull { it.userId } + events.mapNotNull { it.actorId } + listOf(room.hostId)
            )
            _replayRoom.value = room
            _replayParticipants.value = parts
            _replayQueue.value = queue
            _replayEvents.value = events
            _replayLikes.value = likes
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
        val liked = _replayLikes.value.any { it.commentEventId == commentEventId && it.userId == uid }
        scope.launch {
            if (liked) {
                OrbitApi.deleteOrbitCommentLike(roomId, commentEventId, uid, null).onSuccess {
                    _replayLikes.update { list -> list.filterNot { it.commentEventId == commentEventId && it.userId == uid } }
                }
            } else {
                OrbitApi.insertOrbitCommentLike(roomId, commentEventId, uid, null).onSuccess { added ->
                    _replayLikes.update { list -> list + added }
                }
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
        liveKit.disconnect()
    }
}
