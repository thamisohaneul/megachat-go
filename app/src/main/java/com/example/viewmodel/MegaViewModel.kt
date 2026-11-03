package com.example.viewmodel

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ui.components.resolveDrawableId
import kotlinx.coroutines.withContext
import com.example.data.AudiencePrivacyOption
import com.example.data.FollowCache
import com.example.data.FollowCounts
import com.example.data.ActivityNotificationItem
import com.example.data.ActivityNotificationType
import com.example.data.AppLanguage
import com.example.data.AutoDownloadQuality
import com.example.data.ChannelEntity
import com.example.data.ChatBackgroundStyle
import com.example.data.ChatFontSize
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.ExclusiveProfileTheme
import com.example.data.LanguagePreferencesDataStore
import com.example.data.MediaUploadQuality
import com.example.data.MegaCoinTransaction
import com.example.data.MegaCoinTransactionType
import com.example.data.MegaDatabase
import com.example.data.MegaRepository
import com.example.data.MessageMediaType
import com.example.data.MessageStatus
import com.example.data.NotificationCategoryPrefs
import com.example.data.NotificationVibrateOption
import com.example.data.PeepEntity
import com.example.data.PostCommentItem
import com.example.data.PreviewType
import com.example.data.Profile
import com.example.data.SavedAccount
import com.example.data.StoryEntity
import com.example.data.UpdatePostEntity
import com.example.data.UserProfileState
import com.example.data.buildExactUploadedChatRoomMessages
import com.example.network.GeminiClient
import com.example.network.SupabaseClient
import com.example.ui.components.MegaNotificationHelper
import com.megachatgo.data.E2EE
import com.megachatgo.data.EncryptedPrefs
import com.megachatgo.data.Supabase
import com.example.network.SupabaseProfileWaveRow
import io.github.`jan-tennert`.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MegaBottomTab(val title: String, val index: Int) {
    UPDATES("Updates", 0),
    WAVES("Waves", 1),
    PEEPS("Peeps", 2),
    CHATS("Chats", 3),
    PROFILE("Profile", 4)
}

data class ActiveCallState(
    val chatName: String,
    val avatarResName: String,
    val isVideo: Boolean,
    val durationSeconds: Int = 0
)

class MegaViewModel(application: Application) : AndroidViewModel(application) {



    companion object {
        const val PREFS_NAME = "megachat_async_storage"
        const val KEY_DARK_MODE = "is_dark_mode"
        const val KEY_DATA_SAVER = "is_data_saver_enabled"
        const val KEY_USER_ID = "user_id"
        const val KEY_USER_NAME = "user_name"
        const val KEY_USER_FULL_NAME = "user_full_name"
        const val KEY_USER_HANDLE = "user_handle"
        const val KEY_USER_EMAIL = "user_email"
        const val KEY_USER_CITY = "user_city"
        const val KEY_USER_COUNTRY = "user_country"
        const val KEY_USER_BIO = "user_bio"
        const val KEY_USER_PHONE = "user_phone"
        const val KEY_USER_AVATAR = "user_avatar"
        const val KEY_USER_CUSTOM_AVATAR_URI = "user_custom_avatar_uri"
        const val KEY_USER_PRIVATE_ACCOUNT = "user_private_account"
        const val KEY_CHAT_BACKGROUND_ID = "chat_background_id"
        const val KEY_MEDIA_VISIBILITY = "media_visibility"
        const val KEY_CHAT_FONT_SIZE = "chat_font_size"
        const val KEY_PEEP_CHAT_THEMES = "peep_chat_themes"
        const val KEY_MSG_NOTIF_PREFS = "messages_notification_prefs"
        const val KEY_GRP_NOTIF_PREFS = "groups_notification_prefs"
        const val KEY_STORY_NOTIF_PREFS = "story_notification_prefs"
        const val KEY_MEDIA_UPLOAD_QUALITY = "media_upload_quality"
        const val KEY_AUTO_DOWNLOAD_QUALITY = "auto_download_quality"
        const val KEY_SELECTED_COUNTRY = "selected_country_name"
        const val KEY_SELECTED_COUNTRY_ISO = "selected_country_iso"
        const val KEY_IS_AUTHENTICATED = "is_authenticated_v2"
        const val KEY_SAVED_ACCOUNTS_DATA = "saved_accounts_serialized_v1"
        const val KEY_APP_LANGUAGE = "app_language_code"
        const val KEY_PROFILE_PIC_PRIVACY = "profile_pic_privacy"
        const val KEY_EXCLUDED_PROFILE_PIC_PEEPS = "excluded_profile_pic_peep_ids"
        const val KEY_STORY_PRIVACY = "story_privacy"
        const val KEY_EXCLUDED_STORY_PEEPS = "excluded_story_peep_ids"
        const val KEY_HIDE_READ_RECEIPTS = "hide_read_receipts"
    }

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val repository: MegaRepository

    // Bottom Navigation: Updates is selected by default after splash screen!
    private val _selectedTab = MutableStateFlow(MegaBottomTab.UPDATES)
    val selectedTab: StateFlow<MegaBottomTab> = _selectedTab.asStateFlow()

    // Skeleton refresh state per tab (Updates, Channels, Peeps, Chats, Profile)
    private val _refreshingTabs = MutableStateFlow<Set<MegaBottomTab>>(emptySet())
    val refreshingTabs: StateFlow<Set<MegaBottomTab>> = _refreshingTabs.asStateFlow()
    private val refreshJobs = mutableMapOf<MegaBottomTab, Job>()

    // Active Chat Room ID (null when on main tabs, non-null hides Bottom Nav & opens ChatRoomScreen)
    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    // Whether the Phone OTP Auth flow screen is shown
    private val _showAuthScreen = MutableStateFlow(false)
    val showAuthScreen: StateFlow<Boolean> = _showAuthScreen.asStateFlow()

    // Search Queries
    private val _chatSearchQuery = MutableStateFlow("")
    val chatSearchQuery: StateFlow<String> = _chatSearchQuery.asStateFlow()

    private val _channelSearchQuery = MutableStateFlow("")
    val channelSearchQuery: StateFlow<String> = _channelSearchQuery.asStateFlow()

    private val _peepSearchQuery = MutableStateFlow("")
    val peepSearchQuery: StateFlow<String> = _peepSearchQuery.asStateFlow()

    // User Profile & Preferences (Dark Mode, Data Saver, Logged-in Account) loaded from persistent device storage
    private val _userProfile = MutableStateFlow(loadPersistedUserProfile())
    val userProfile: StateFlow<UserProfileState> = _userProfile.asStateFlow()

    // Logged-in / saved accounts on this device (persisted across app restarts)
    private val _savedAccounts = MutableStateFlow(loadPersistedSavedAccounts(_userProfile.value))
    val savedAccounts: StateFlow<List<SavedAccount>> = _savedAccounts.asStateFlow()

    // Typing & AI Thinking indicators per chatId
    private val _typingByChat = MutableStateFlow<Map<String, String>>(emptyMap())
    val typingByChat: StateFlow<Map<String, String>> = _typingByChat.asStateFlow()

    // Follower IDs for the current user
    private val _followerIds = MutableStateFlow<Set<String>>(emptySet())
    val followerIds: StateFlow<Set<String>> = _followerIds.asStateFlow()

    // High Thinking Mode toggle (uses gemini-3.1-pro-preview with ThinkingLevel.HIGH)
    private val _highThinkingEnabled = MutableStateFlow(false)
    val highThinkingEnabled: StateFlow<Boolean> = _highThinkingEnabled.asStateFlow()

    // Fast Smart Replies generated by gemini-3.1-flash-lite-preview
    private val _smartReplies = MutableStateFlow(
        listOf("Dumela! Sounds good 🇧🇼", "100% let's do it 🔥", "Sharp! Ke a leboga 💜")
    )
    val smartReplies: StateFlow<List<String>> = _smartReplies.asStateFlow()

    // Currently replying-to message in active chat room
    private val _replyingToMessage = MutableStateFlow<ChatMessageEntity?>(null)
    val replyingToMessage: StateFlow<ChatMessageEntity?> = _replyingToMessage.asStateFlow()

    // Currently playing voice note ID & progress
    private val _playingVoiceNoteId = MutableStateFlow<String?>(null)
    val playingVoiceNoteId: StateFlow<String?> = _playingVoiceNoteId.asStateFlow()

    private val _voiceNoteProgress = MutableStateFlow(0f)
    val voiceNoteProgress: StateFlow<Float> = _voiceNoteProgress.asStateFlow()
    private var voicePlaybackJob: Job? = null

    // Active Story Viewer
    private val _activeStory = MutableStateFlow<StoryEntity?>(null)
    val activeStory: StateFlow<StoryEntity?> = _activeStory.asStateFlow()

    // Active Voice/Video Call Overlay
    private val _activeCall = MutableStateFlow<ActiveCallState?>(null)
    val activeCall: StateFlow<ActiveCallState?> = _activeCall.asStateFlow()
    private var callTimerJob: Job? = null

    // Snackbar / Banner feedback message
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // AI Summary Dialog output
        // Local auto-save draft for chat input field
    private val _chatDrafts = MutableStateFlow<Map<String, String>>(emptyMap())
    val chatDrafts: StateFlow<Map<String, String>> = _chatDrafts.asStateFlow()

    fun getChatDraft(chatId: String): String = _chatDrafts.value[chatId].orEmpty()

    fun saveChatDraft(chatId: String, text: String) {
        _chatDrafts.update { current -> current + (chatId to text) }
        viewModelScope.launch {
            repository.updateChatDraft(chatId, text)
        }
    }

    fun clearChatDraft(chatId: String) {
        _chatDrafts.update { current -> current - chatId }
        viewModelScope.launch {
            repository.updateChatDraft(chatId, "")
        }
    }

    private val _aiSummaryDialogText = MutableStateFlow<String?>(null)
    val aiSummaryDialogText: StateFlow<String?> = _aiSummaryDialogText.asStateFlow()

    private val _userOwnedChannelIds = MutableStateFlow<Set<String>>(emptySet())
    val userOwnedChannelIds: StateFlow<Set<String>> = _userOwnedChannelIds.asStateFlow()

    fun markWaveAsOwned(waveId: String) {
        _userOwnedChannelIds.update { it + waveId }
    }

    // Comments per UpdatePostEntity in MegaChat Go
    private val _postComments = MutableStateFlow<Map<String, List<PostCommentItem>>>(buildInitialPostComments())
    val postComments: StateFlow<Map<String, List<PostCommentItem>>> = _postComments.asStateFlow()

    // Activity Notifications (ONLY for new posts and comments — chat messages go exclusively to their 1:1 chats)
    private val _activityNotifications = MutableStateFlow<List<ActivityNotificationItem>>(buildInitialActivityNotifications())
    val activityNotifications: StateFlow<List<ActivityNotificationItem>> = _activityNotifications.asStateFlow()

    // Real timestamp of when the user backgrounded or exited the app
    private val _lastAppExitTimestamp = MutableStateFlow(0L)
    val lastAppExitTimestamp: StateFlow<Long> = _lastAppExitTimestamp.asStateFlow()

    fun recordAppBackgrounded(timestamp: Long = System.currentTimeMillis()) {
        _lastAppExitTimestamp.value = timestamp
    }

    // Live-streamed posts (both user-published posts and incoming posts from other users) that stream immediately without refresh
    private val _liveStreamedPosts = MutableStateFlow<List<UpdatePostEntity>>(emptyList())
    private var incomingStreamCursor = 0

    // App Language preference stored in Jetpack DataStore
    val selectedLanguageCode: StateFlow<String> = LanguagePreferencesDataStore
        .observeLanguageCode(application)
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            _userProfile.value.appLanguageCode
        )

    // Room Flows
    val mainChats: StateFlow<List<ChatThreadEntity>>
    val messageRequests: StateFlow<List<ChatThreadEntity>>
    val stories: StateFlow<List<StoryEntity>>
    val channels: StateFlow<List<ChannelEntity>>
    val peeps: StateFlow<List<PeepEntity>>
    val updatePosts: StateFlow<List<UpdatePostEntity>>
    val activeChatMessages: StateFlow<List<ChatMessageEntity>>

    init {
        val dao = MegaDatabase.getInstance(application).megaDao()
        repository = MegaRepository(dao)
        MegaNotificationHelper.ensureChannels(application)
        registerNetworkConnectivityMonitor()

        viewModelScope.launch {
            repository.ensureSeeded()
            // Recovery: If authenticated but id is blank, try to find it from saved accounts or Supabase
            if (_userProfile.value.isAuthenticated && _userProfile.value.id.isBlank()) {
                val handle = _userProfile.value.handle
                val matchedSaved = _savedAccounts.value.find { it.handle == handle }
                if (matchedSaved != null) {
                    _userProfile.update { it.copy(id = matchedSaved.id) }
                    persistUserProfile(_userProfile.value)
                } else if (handle.isNotBlank()) {
                    SupabaseClient.fetchProfileByUsername(handle)?.let { remote ->
                        _userProfile.update { it.copy(id = remote.id) }
                        persistUserProfile(_userProfile.value)
                    }
                }
            }
            repository.warmUpSupabaseInBackground()
            startGlobalRealtimeSync()
        }

        viewModelScope.launch {
            LanguagePreferencesDataStore.observeLanguageCode(application).collect { storedLangCode ->
                val resolved = AppLanguage.fromCodeOrName(storedLangCode)
                if (_userProfile.value.appLanguageCode != resolved.code) {
                    _userProfile.update { current ->
                        val updated = current.copy(appLanguageCode = resolved.code)
                        persistUserProfile(updated)
                        updated
                    }
                }
            }
        }

        mainChats = repository.mainChats.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            emptyList()
        )
        messageRequests = repository.messageRequests.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            emptyList()
        )
        stories = repository.stories.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            emptyList()
        )
        channels = repository.channels.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            emptyList()
        )
        peeps = repository.peeps.map { list ->
            list.distinctBy { peep ->
                val normHandle = peep.handle.trim().lowercase().removePrefix("@")
                if (normHandle.isNotBlank()) normHandle else peep.name.trim().lowercase()
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            emptyList()
        )
        updatePosts = combine(
            _liveStreamedPosts,
            repository.updatePosts
        ) { streamed, persisted ->
            (streamed + persisted)
                .filter { it.channelId.isBlank() && !it.contentText.startsWith("POLL|") }
                .distinctBy { it.id }
                .map { post ->
                    val clean = post.contentText.trim().removePrefix("—").removePrefix("-").trim()
                    if (clean != post.contentText) post.copy(contentText = clean) else post
                }
                .sortedByDescending { postSortRank(it) }
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            emptyList()
        )

        // Do not auto-stream mock posts so Updates feed starts empty until user creates posts
        /*
        viewModelScope.launch(Dispatchers.IO) {
            delay(3500L)
            streamNextCommunityPostInternal()
        }
        */

        @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
        activeChatMessages = combine(_activeChatId, peeps, _userProfile) { chatId, peepsList, profile ->
            Triple(chatId, peepsList, profile)
        }.flatMapLatest { (chatId, peepsList, profile) ->
            if (chatId == null) flowOf(emptyList())
            else {
                val matchedPeep = peepsList.find { it.linkedChatId == chatId || it.id == chatId }
                val isSelf = chatId.contains("self") || 
                             matchedPeep?.handle?.equals(profile.handle, true) == true ||
                             matchedPeep?.name?.equals(profile.name, true) == true
                
                val myPrivateKey = EncryptedPrefs(getApplication()).getPrivateKey() ?: ""
                val myPublicKey = EncryptedPrefs(getApplication()).get("my_public_key") ?: ""
                val theirPublicKey = if (isSelf) myPublicKey else (matchedPeep?.public_key ?: "")

                repository.observeMessages(chatId).map { messages ->
                    val decryptedList = messages.map { msg ->
                        if (msg.isEncrypted && msg.text.isNotBlank() && !isSelf) {
                            if (myPrivateKey.isNotBlank() && theirPublicKey.isNotBlank()) {
                                val decrypted = E2EE.decryptMessage(msg.text, myPrivateKey, theirPublicKey)
                                msg.copy(text = decrypted)
                            } else {
                                msg
                            }
                        } else msg
                    }

                    val deduped = mutableListOf<ChatMessageEntity>()
                    for (msg in decryptedList) {
                        val existingIndex = deduped.indexOfFirst { existing ->
                            existing.id == msg.id || (
                                existing.isFromMe == msg.isFromMe &&
                                existing.text == msg.text &&
                                existing.mediaType == msg.mediaType &&
                                Math.abs(existing.createdAt - msg.createdAt) < 25_000L
                            )
                        }
                        if (existingIndex >= 0) {
                            val existing = deduped[existingIndex]
                            val preferred = if (existing.status == MessageStatus.SENT.name || existing.status == MessageStatus.READ.name) existing else msg
                            deduped[existingIndex] = preferred.copy(
                                createdAt = minOf(existing.createdAt, msg.createdAt),
                                timestampText = existing.timestampText.ifBlank { msg.timestampText }
                            )
                        } else {
                            deduped.add(msg)
                        }
                    }
                    deduped.sortedBy { it.createdAt }
                }
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            emptyList()
        )
    }

    private fun registerNetworkConnectivityMonitor() {
        runCatching {
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm?.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    viewModelScope.launch(Dispatchers.IO) {
                        syncPendingOutgoingMessages()
                    }
                }
            })
        }
    }

    suspend fun syncPendingOutgoingMessages() {
        val pending = repository.getPendingOutgoingMessages()
        if (pending.isEmpty()) return
        Log.d("MEGA_SYNC", "Pushing ${pending.size} pending offline messages to Supabase")
        for (msg in pending) {
            val existingChat = repository.getChatById(msg.chatId)
            val isGroupOrBot = existingChat?.let { it.isGroup || it.isAiBot } ?: false
            val matchedPeep = peeps.value.find { it.linkedChatId == msg.chatId || it.id == msg.chatId }
            var receiverId = matchedPeep?.id

            if (receiverId == null || receiverId.startsWith("peep_") || receiverId.startsWith("chat_")) {
                val cleanReceiverHandle = (existingChat?.handle?.removePrefix("@") ?: existingChat?.name ?: msg.chatId)
                    .replace("@", "").trim().lowercase()
                val slugReceiverHandle = cleanReceiverHandle.replace(" ", "_")
                val remoteProfile = SupabaseClient.fetchProfileByUsername(cleanReceiverHandle)
                    ?: SupabaseClient.fetchProfileByUsername(slugReceiverHandle)
                    ?: if (slugReceiverHandle.contains("mark") || slugReceiverHandle.contains("zuck")) {
                        SupabaseClient.fetchProfileByUsername("mark_zuckerberg")
                    } else null
                if (remoteProfile != null) {
                    receiverId = remoteProfile.id
                }
            }

            if (receiverId != null && !isGroupOrBot) {
                var myId = SupabaseClient.auth.currentUserOrNull()?.id 
                    ?: EncryptedPrefs(getApplication()).get("current_uid")
                if (myId == null || !myId.contains("-")) {
                    val myClean = _userProfile.value.handle.replace("@", "").trim().lowercase()
                    val myProfile = SupabaseClient.fetchProfileByUsername(myClean)
                    if (myProfile != null) {
                        myId = myProfile.id
                        EncryptedPrefs(getApplication()).save("current_uid", myProfile.id)
                    }
                }

                if (myId != null) {
                    val isoCreated = try {
                        java.time.Instant.ofEpochMilli(msg.createdAt).toString()
                    } catch (_: Exception) {
                        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                        sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                        sdf.format(Date(msg.createdAt))
                    }

                    val remoteMsg = mutableMapOf<String, Any?>(
                        "id" to msg.id,
                        "sender_id" to myId,
                        "receiver_id" to receiverId,
                        "content" to msg.text,
                        "is_encrypted" to false,
                        "created_at" to isoCreated
                    )
                    if (msg.mediaType != MessageMediaType.NONE.name) {
                        remoteMsg["media_type"] = msg.mediaType
                        remoteMsg["media_title"] = msg.mediaTitle
                        remoteMsg["media_subtitle"] = msg.mediaSubtitle
                        remoteMsg["media_url"] = msg.mediaDrawableName
                    }
                    val success = SupabaseClient.from("messages").insert(remoteMsg)
                    if (success) {
                        Log.d("MEGA_SYNC", "Synced pending message ${msg.id} to Supabase ✅")
                        repository.insertMessage(msg.copy(status = MessageStatus.SENT.name))
                    }
                }
            } else {
                repository.insertMessage(msg.copy(status = MessageStatus.SENT.name))
            }
        }
    }

    fun setOnlineStatus(userId: String) {
        if (userId.isBlank()) return
        Log.d("MegaViewModel", "Setting online status for $userId")
        viewModelScope.launch(Dispatchers.IO) {
            try {
                SupabaseClient.from("profiles").update(
                    mapOf(
                        "is_online" to true,
                        "last_seen" to java.time.Instant.now().toString(),
                        "last_seen_text" to "Online"
                    )
                ) {
                    filter { eq("id", userId) }
                }
            } catch (e: Exception) {
                Log.e("MegaViewModel", "Failed to set online status for $userId: ${e.message}")
            }
        }
    }

    private fun loadPersistedUserProfile(): UserProfileState {
        val defaults = UserProfileState()
        val rawSavedName = prefs.getString(KEY_USER_NAME, defaults.name) ?: defaults.name
        val rawSavedHandle = prefs.getString(KEY_USER_HANDLE, defaults.handle) ?: defaults.handle
        val isLegacyMegaChatUser = rawSavedName.equals("MegaChat User", ignoreCase = true) ||
            rawSavedHandle.equals("@megachat_user", ignoreCase = true)
        val savedName = if (isLegacyMegaChatUser) "" else rawSavedName
        val savedHandle = if (isLegacyMegaChatUser) "" else rawSavedHandle
        val savedEmail = if (isLegacyMegaChatUser) "" else (prefs.getString(KEY_USER_EMAIL, defaults.email) ?: defaults.email)
        val savedCity = prefs.getString(KEY_USER_CITY, defaults.city) ?: defaults.city
        val savedBio = prefs.getString(KEY_USER_BIO, defaults.bio) ?: defaults.bio
        val savedAvatar = prefs.getString(KEY_USER_AVATAR, defaults.avatarResName) ?: defaults.avatarResName

        val savedFontSize = prefs.getString(KEY_CHAT_FONT_SIZE, defaults.chatFontSize.name) ?: defaults.chatFontSize.name
        val savedPeepThemesRaw = prefs.getString(KEY_PEEP_CHAT_THEMES, "") ?: ""
        val parsedPeepThemes = savedPeepThemesRaw
            .split("||")
            .mapNotNull { entry ->
                val parts = entry.split("::=", limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    parts[0] to parts[1]
                } else {
                    null
                }
            }
            .toMap()

        return defaults.copy(
            id = prefs.getString(KEY_USER_ID, defaults.id) ?: defaults.id,
            isDarkMode = prefs.getBoolean(KEY_DARK_MODE, defaults.isDarkMode),
            isDataSaverEnabled = prefs.getBoolean(KEY_DATA_SAVER, defaults.isDataSaverEnabled),
            name = savedName.ifBlank { defaults.name },
            fullName = prefs.getString(KEY_USER_FULL_NAME, defaults.fullName) ?: defaults.fullName,
            handle = savedHandle.ifBlank { defaults.handle },
            email = savedEmail.ifBlank { defaults.email },
            city = savedCity.ifBlank { defaults.city },
            country = prefs.getString(KEY_USER_COUNTRY, defaults.country) ?: defaults.country,
            selectedCountry = prefs.getString(KEY_SELECTED_COUNTRY, defaults.selectedCountry) ?: defaults.selectedCountry,
            selectedCountryIso = prefs.getString(KEY_SELECTED_COUNTRY_ISO, defaults.selectedCountryIso) ?: defaults.selectedCountryIso,
            bio = savedBio.ifBlank { defaults.bio },
            phone = prefs.getString(KEY_USER_PHONE, defaults.phone) ?: defaults.phone,
            avatarResName = savedAvatar.ifBlank { defaults.avatarResName },
            customAvatarUri = prefs.getString(KEY_USER_CUSTOM_AVATAR_URI, defaults.customAvatarUri) ?: defaults.customAvatarUri,
            isPrivateAccount = prefs.getBoolean(KEY_USER_PRIVATE_ACCOUNT, defaults.isPrivateAccount),
            isAuthenticated = if (isLegacyMegaChatUser || savedName.isBlank()) false else prefs.getBoolean(KEY_IS_AUTHENTICATED, defaults.isAuthenticated),
            hideReadReceipts = prefs.getBoolean(KEY_HIDE_READ_RECEIPTS, defaults.hideReadReceipts),
            profilePicPrivacy = prefs.getString(KEY_PROFILE_PIC_PRIVACY, null)?.let { saved ->
                AudiencePrivacyOption.entries.find { it.name == saved || it.label.equals(saved, ignoreCase = true) }
            } ?: defaults.profilePicPrivacy,
            excludedProfilePicPeepIds = (prefs.getString(KEY_EXCLUDED_PROFILE_PIC_PEEPS, "") ?: "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet(),
            storyPrivacy = prefs.getString(KEY_STORY_PRIVACY, null)?.let { saved ->
                AudiencePrivacyOption.entries.find { it.name == saved || it.label.equals(saved, ignoreCase = true) }
            } ?: defaults.storyPrivacy,
            excludedStoryPeepIds = (prefs.getString(KEY_EXCLUDED_STORY_PEEPS, "") ?: "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet(),
            chatBackgroundId = prefs.getString(KEY_CHAT_BACKGROUND_ID, defaults.chatBackgroundId) ?: defaults.chatBackgroundId,
            mediaVisibility = prefs.getBoolean(KEY_MEDIA_VISIBILITY, defaults.mediaVisibility),
            chatFontSize = ChatFontSize.fromNameOrLabel(savedFontSize),
            peepChatThemes = parsedPeepThemes,
            messagesNotifications = parseNotificationPrefs(
                prefs.getString(KEY_MSG_NOTIF_PREFS, null),
                defaults.messagesNotifications
            ),
            groupsNotifications = parseNotificationPrefs(
                prefs.getString(KEY_GRP_NOTIF_PREFS, null),
                defaults.groupsNotifications
            ),
            storyNotifications = parseNotificationPrefs(
                prefs.getString(KEY_STORY_NOTIF_PREFS, null),
                defaults.storyNotifications
            ),
            mediaUploadQuality = MediaUploadQuality.fromNameOrLabel(
                prefs.getString(KEY_MEDIA_UPLOAD_QUALITY, defaults.mediaUploadQuality.name)
                    ?: defaults.mediaUploadQuality.name
            ),
            autoDownloadQuality = AutoDownloadQuality.fromNameOrLabel(
                prefs.getString(KEY_AUTO_DOWNLOAD_QUALITY, defaults.autoDownloadQuality.name)
                    ?: defaults.autoDownloadQuality.name
            ),
            appLanguageCode = AppLanguage.fromCodeOrName(
                prefs.getString(KEY_APP_LANGUAGE, defaults.appLanguageCode)
            ).code
        )
    }

    private fun serializeNotificationPrefs(p: NotificationCategoryPrefs): String {
        return listOf(
            p.conversationTones.toString(),
            p.notificationTone.toString(),
            p.vibrate.name,
            p.highPriorityNotifications.toString(),
            p.reactionNotifications.toString()
        ).joinToString("|")
    }

    private fun parseNotificationPrefs(raw: String?, fallback: NotificationCategoryPrefs): NotificationCategoryPrefs {
        if (raw.isNullOrBlank()) return fallback
        val parts = raw.split("|")
        if (parts.size < 5) return fallback
        return NotificationCategoryPrefs(
            conversationTones = parts[0].toBooleanStrictOrNull() ?: fallback.conversationTones,
            notificationTone = parts[1].toBooleanStrictOrNull() ?: fallback.notificationTone,
            vibrate = NotificationVibrateOption.fromNameOrLabel(parts[2]),
            highPriorityNotifications = parts[3].toBooleanStrictOrNull() ?: fallback.highPriorityNotifications,
            reactionNotifications = parts[4].toBooleanStrictOrNull() ?: fallback.reactionNotifications
        )
    }

    private fun persistUserProfile(state: UserProfileState) {
        val serializedPeepThemes = state.peepChatThemes.entries
            .joinToString("||") { "${it.key}::=${it.value}" }
        prefs.edit()
            .putString(KEY_USER_ID, state.id)
            .putBoolean(KEY_DARK_MODE, state.isDarkMode)
            .putBoolean(KEY_DATA_SAVER, state.isDataSaverEnabled)
            .putString(KEY_USER_NAME, state.name)
            .putString(KEY_USER_FULL_NAME, state.fullName)
            .putString(KEY_USER_HANDLE, state.handle)
            .putString(KEY_USER_EMAIL, state.email)
            .putString(KEY_USER_CITY, state.city)
            .putString(KEY_USER_COUNTRY, state.country)
            .putString(KEY_SELECTED_COUNTRY, state.selectedCountry)
            .putString(KEY_SELECTED_COUNTRY_ISO, state.selectedCountryIso)
            .putString(KEY_USER_BIO, state.bio)
            .putString(KEY_USER_PHONE, state.phone)
            .putString(KEY_USER_AVATAR, state.avatarResName)
            .putString(KEY_USER_CUSTOM_AVATAR_URI, state.customAvatarUri)
            .putBoolean(KEY_USER_PRIVATE_ACCOUNT, state.isPrivateAccount)
            .putBoolean(KEY_IS_AUTHENTICATED, state.isAuthenticated)
            .putBoolean(KEY_HIDE_READ_RECEIPTS, state.hideReadReceipts)
            .putString(KEY_PROFILE_PIC_PRIVACY, state.profilePicPrivacy.name)
            .putString(KEY_EXCLUDED_PROFILE_PIC_PEEPS, state.excludedProfilePicPeepIds.joinToString(","))
            .putString(KEY_STORY_PRIVACY, state.storyPrivacy.name)
            .putString(KEY_EXCLUDED_STORY_PEEPS, state.excludedStoryPeepIds.joinToString(","))
            .putString(KEY_CHAT_BACKGROUND_ID, state.chatBackgroundId)
            .putBoolean(KEY_MEDIA_VISIBILITY, state.mediaVisibility)
            .putString(KEY_CHAT_FONT_SIZE, state.chatFontSize.name)
            .putString(KEY_PEEP_CHAT_THEMES, serializedPeepThemes)
            .putString(KEY_MSG_NOTIF_PREFS, serializeNotificationPrefs(state.messagesNotifications))
            .putString(KEY_GRP_NOTIF_PREFS, serializeNotificationPrefs(state.groupsNotifications))
            .putString(KEY_STORY_NOTIF_PREFS, serializeNotificationPrefs(state.storyNotifications))
            .putString(KEY_MEDIA_UPLOAD_QUALITY, state.mediaUploadQuality.name)
            .putString(KEY_AUTO_DOWNLOAD_QUALITY, state.autoDownloadQuality.name)
            .putString(KEY_APP_LANGUAGE, state.appLanguageCode)
            .apply()
    }

    private fun persistSavedAccounts(accounts: List<SavedAccount>) {
        val serialized = accounts.joinToString("\n;;;\n") { acc ->
            listOf(
                acc.id.replace("|~", " "),
                acc.name.replace("|~", " "),
                acc.handle.replace("|~", " "),
                acc.email.replace("|~", " "),
                acc.phone.replace("|~", " "),
                acc.city.replace("|~", " "),
                acc.bio.replace("|~", " "),
                acc.avatarResName.replace("|~", " "),
                acc.customAvatarUri.replace("|~", " "),
                acc.lastActiveLabel.replace("|~", " ")
            ).joinToString("|~")
        }
        prefs.edit().putString(KEY_SAVED_ACCOUNTS_DATA, serialized).apply()
    }

    private fun loadPersistedSavedAccounts(current: UserProfileState): List<SavedAccount> {
        val defaultList = buildInitialSavedAccounts(current)
        val raw = prefs.getString(KEY_SAVED_ACCOUNTS_DATA, null)
        if (raw.isNullOrBlank()) return defaultList
        val parsed = raw.split("\n;;;\n").mapNotNull { row ->
            val p = row.split("|~")
            if (p.size >= 8 && p[1].isNotBlank() && p[2].isNotBlank()) {
                SavedAccount(
                    id = p[0].ifBlank { "acc_${p[2]}" },
                    name = p[1],
                    handle = p[2],
                    email = p.getOrElse(3) { "" },
                    phone = p.getOrElse(4) { "" },
                    city = p.getOrElse(5) { current.city },
                    bio = p.getOrElse(6) { current.bio },
                    avatarResName = p.getOrElse(7) { current.avatarResName },
                    customAvatarUri = p.getOrElse(8) { "" },
                    lastActiveLabel = p.getOrElse(9) { "${p.getOrElse(5) { current.city }} • ${p[2]}" }
                )
            } else {
                null
            }
        }
        val cleanedParsed = parsed.filterNot { acc ->
            acc.id == "acc_tebogo" ||
                acc.id == "acc_secondary" ||
                acc.name.equals("MegaChat User", ignoreCase = true) ||
                acc.handle.equals("@megachat_user", ignoreCase = true)
        }
        if (cleanedParsed.isEmpty()) return defaultList
        val parsedHandles = cleanedParsed.map { it.handle.lowercase(Locale.US) }.toSet()
        return cleanedParsed + defaultList.filterNot { it.handle.lowercase(Locale.US) in parsedHandles }
    }

    fun syncUserMessagesFromSupabase() {
        viewModelScope.launch(Dispatchers.IO) {
            val myId = SupabaseClient.auth.currentUserOrNull()?.id ?: _userProfile.value.handle
            if (myId.isBlank()) return@launch
            val allMsgs = SupabaseClient.fetchAllMessagesForUser(myId)
            if (allMsgs.isNotEmpty()) {
                val myPrivateKey = EncryptedPrefs(getApplication()).getPrivateKey() ?: ""
                val peepsList = peeps.value

                for (remote in allMsgs) {
                    val isFromMe = remote.sender_id == myId
                    val otherUserId = if (isFromMe) remote.receiver_id else remote.sender_id
                    val matchedPeep = peepsList.find { it.id == otherUserId || it.linkedChatId == "chat_$otherUserId" || it.handle.removePrefix("@") == otherUserId }
                    val peerPublicKey = matchedPeep?.public_key.orEmpty()
                    val targetChatId = matchedPeep?.linkedChatId ?: "chat_$otherUserId"

                    val plainContent = if (remote.is_encrypted && remote.content.isNotBlank() && !remote.content.startsWith("🚫")) {
                        if (myPrivateKey.isNotBlank() && peerPublicKey.isNotBlank()) {
                            E2EE.decryptMessage(remote.content, myPrivateKey, peerPublicKey)
                        } else {
                            remote.content
                        }
                    } else {
                        remote.content
                    }

                    val createdEpoch = parseSupabaseTimestamp(remote.created_at)
                    val formattedTime = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                        .withZone(java.time.ZoneId.systemDefault())
                        .format(java.time.Instant.ofEpochMilli(createdEpoch))

                    val existingMsg = repository.getMessageById(remote.id)
                    val isNewMsg = existingMsg == null

                    val existingChat = repository.getChatById(targetChatId)
                    if (existingChat == null) {
                        val newChat = ChatThreadEntity(
                            id = targetChatId,
                            name = matchedPeep?.name ?: "User",
                            handle = matchedPeep?.handle ?: "@user_${otherUserId.take(5)}",
                            avatarResName = matchedPeep?.avatarResName ?: "MC",
                            lastMessagePreview = if (remote.is_deleted) "🚫 This message was deleted" else plainContent,
                            previewType = if (remote.media_type != "NONE") remote.media_type else PreviewType.TEXT.name,
                            timestampText = formattedTime,
                            sortOrder = createdEpoch,
                            unreadCount = if (!isFromMe && _activeChatId.value != targetChatId) 1 else 0
                        )
                        repository.insertChat(newChat)
                    } else {
                        val isNewer = createdEpoch >= existingChat.sortOrder
                        val updatedChat = existingChat.copy(
                            lastMessagePreview = if (isNewer) (if (remote.is_deleted) "🚫 This message was deleted" else plainContent) else existingChat.lastMessagePreview,
                            previewType = if (isNewer && remote.media_type != "NONE") remote.media_type else existingChat.previewType,
                            timestampText = if (isNewer) formattedTime else existingChat.timestampText,
                            sortOrder = maxOf(existingChat.sortOrder, createdEpoch),
                            unreadCount = if (isNewMsg && _activeChatId.value != targetChatId && !isFromMe) existingChat.unreadCount + 1 else existingChat.unreadCount
                        )
                        repository.updateChat(updatedChat)
                    }

                    val entity = ChatMessageEntity(
                        id = remote.id,
                        chatId = targetChatId,
                        senderName = if (isFromMe) _userProfile.value.name else (matchedPeep?.name ?: "User"),
                        sender_id = remote.sender_id,
                        isFromMe = isFromMe,
                        text = if (remote.is_deleted) "🚫 This message was deleted" else plainContent,
                        mediaType = remote.media_type ?: MessageMediaType.NONE.name,
                        mediaTitle = remote.media_title.orEmpty(),
                        mediaSubtitle = remote.media_subtitle.orEmpty(),
                        mediaDrawableName = remote.media_url.orEmpty(),
                        replyToId = remote.reply_to_id,
                        replyToSender = remote.reply_to_sender,
                        replyToPreview = remote.reply_to_preview,
                        reactionEmoji = remote.reaction_emoji.orEmpty(),
                        timestampText = formattedTime,
                        createdAt = createdEpoch,
                        status = if (isFromMe) MessageStatus.READ.name else MessageStatus.DELIVERED.name,
                        isEncrypted = remote.is_encrypted,
                        isEdited = remote.is_edited,
                        isDeleted = remote.is_deleted
                    )
                    repository.insertMessage(entity)
                }
            }
        }
    }

    fun selectTab(tab: MegaBottomTab) {
        _selectedTab.value = tab
        if (tab == MegaBottomTab.CHATS) {
            syncUserMessagesFromSupabase()
        }
    }

    fun triggerTabRefresh(tab: MegaBottomTab, durationMs: Long = 220L) {
        refreshJobs[tab]?.cancel()
        _refreshingTabs.update { it + tab }
        viewModelScope.launch {
            repository.syncTabFromSupabase(tab)
            if (tab == MegaBottomTab.CHATS) {
                syncUserMessagesFromSupabase()
            }
        }
        refreshJobs[tab] = viewModelScope.launch {
            delay(durationMs.coerceIn(120L, 280L))
            _refreshingTabs.update { it - tab }
        }
    }

    fun openChatRoom(chatId: String) {
        _activeChatId.value = chatId
        _replyingToMessage.value = null
        viewModelScope.launch {
            val existing = repository.getChatById(chatId)
            if (chatId.startsWith("chat_self") || chatId.contains("self")) {
                val profile = _userProfile.value
                val now = System.currentTimeMillis()
                val initialRealTime = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                    .withZone(java.time.ZoneId.systemDefault())
                    .format(java.time.Instant.ofEpochMilli(now))
                val selfName = profile.fullName.ifBlank { profile.name.ifBlank { "You" } }
                val selfHandle = profile.handle.ifBlank { "@you" }
                val selfAvatar = profile.effectiveUploadedAvatar().ifBlank { profile.avatarResName }
                val chatToSave = (existing ?: ChatThreadEntity(
                    id = chatId,
                    name = selfName,
                    handle = selfHandle,
                    avatarResName = selfAvatar,
                    isGroup = false,
                    isOnline = false,
                    hasStory = false,
                    lastSeenText = "Online",
                    lastMessagePreview = "Message yourself",
                    previewType = PreviewType.TEXT.name,
                    timestampText = initialRealTime,
                    sortOrder = now,
                    unreadCount = 0,
                    isRequest = false,
                    isAiBot = false
                )).copy(
                    name = selfName,
                    handle = selfHandle,
                    avatarResName = selfAvatar,
                    isOnline = false,
                    lastSeenText = "Online"
                )
                repository.insertChat(chatToSave)
                if (existing == null) {
                    repository.insertMessages(buildExactUploadedChatRoomMessages(chatId, selfName, now - 600_000L))
                } else {
                    repository.markChatRead(chatId)
                }
            } else if (existing == null) {
                if (chatId == "chat_mega_ai") {
                    repository.insertChat(
                        ChatThreadEntity(
                            id = "chat_mega_ai",
                            name = "MegaAI Copilot ✨",
                            handle = "@mega_ai",
                            avatarResName = "AI",
                            isGroup = false,
                            isOnline = false,
                            hasStory = false,
                            lastSeenText = "Online 24/7",
                            lastMessagePreview = "Ask me anything or tap for AI assistance!",
                            previewType = PreviewType.TEXT.name,
                            timestampText = "Now",
                            sortOrder = System.currentTimeMillis() + 10000L,
                            unreadCount = 0,
                            isRequest = false,
                            isAiBot = true
                        )
                    )
                } else {
                    val matchedPeep = peeps.value.find { it.linkedChatId == chatId || it.id == chatId }
                    if (matchedPeep != null) {
                        val now = System.currentTimeMillis()
                        val initialRealTime = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                            .withZone(java.time.ZoneId.systemDefault())
                            .format(java.time.Instant.ofEpochMilli(now))
                        repository.insertChat(
                            ChatThreadEntity(
                                id = chatId,
                                name = matchedPeep.name,
                                handle = matchedPeep.handle,
                                avatarResName = matchedPeep.avatarResName,
                                isGroup = false,
                                isOnline = matchedPeep.isOnline,
                                hasStory = matchedPeep.hasStory,
                                lastSeenText = if (matchedPeep.isOnline) "Online" else "Recently left",
                                lastMessagePreview = "",
                                previewType = PreviewType.TEXT.name,
                                timestampText = initialRealTime,
                                sortOrder = now,
                                unreadCount = 0,
                                isRequest = false
                            )
                        )
                        repository.insertMessages(buildExactUploadedChatRoomMessages(chatId, matchedPeep.name, now - 600_000L))
                    }
                }
            } else {
                repository.markChatRead(chatId)
            }
            startRemoteChatSync(chatId)
            val msgs = repository.getMessagesSync(chatId)
            val lastIncoming = msgs.lastOrNull { !it.isFromMe }?.text
            if (!lastIncoming.isNullOrBlank()) {
                val suggestions = GeminiClient.generateFastSmartReplies(lastIncoming)
                _smartReplies.value = suggestions
            }
        }
    }

    private var remoteChatJob: Job? = null

    private fun startRemoteChatSync(chatId: String) {
        remoteChatJob?.cancel()
        remoteChatJob = viewModelScope.launch(Dispatchers.IO) {
            val matchedPeep = peeps.value.find { it.linkedChatId == chatId || it.id == chatId }
            if (matchedPeep == null) return@launch
            val myId = ensureAndGetUserId()
            val myPrivateKey = EncryptedPrefs(getApplication()).getPrivateKey() ?: ""
            val peerPublicKey = matchedPeep.public_key

            while (activeChatId.value == chatId) {
                runCatching {
                    // Mark incoming messages as read in Supabase when chat is opened
                    val nowIso = try {
                        java.time.Instant.now().toString()
                    } catch (_: Exception) {
                        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                        sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                        sdf.format(Date())
                    }
                    SupabaseClient.from("messages").update(
                        mapOf(
                            "is_read" to true,
                            "read_at" to nowIso
                        )
                    ) {
                        filter {
                            eq("receiver_id", myId)
                            eq("sender_id", matchedPeep.id)
                            eq("is_read", false)
                        }
                    }
                    repository.markChatRead(chatId)
                    repository.markIncomingMessagesAsReadInChat(chatId)

                    // 1. Sync messages from Supabase
                    val remoteMsgs = SupabaseClient.fetchMessagesForConversation(myId, matchedPeep.id)
                    val remoteIds = remoteMsgs.map { it.id }.toSet()

                    // Real-time delete of messages deleted from Supabase
                    val localMsgs = repository.getMessagesSync(chatId)
                    for (local in localMsgs) {
                        if (local.id.length >= 32 && !remoteIds.contains(local.id) && local.status != MessageStatus.QUEUED.name && local.status != "PENDING") {
                            repository.deleteMessage(local.id)
                        }
                    }

                    val peerProfile = SupabaseClient.fetchProfileById(matchedPeep.id)
                    val isPeerOnline = peerProfile?.is_online == true

                    for (remote in remoteMsgs) {
                        val isFromMe = remote.sender_id == myId
                        val plainContent = if (remote.is_encrypted && remote.content.isNotBlank() && !remote.content.startsWith("🚫")) {
                            if (myPrivateKey.isNotBlank() && peerPublicKey.isNotBlank()) {
                                E2EE.decryptMessage(remote.content, myPrivateKey, peerPublicKey)
                            } else {
                                remote.content
                            }
                        } else {
                            remote.content
                        }
                        val rawTimeIso = if (!remote.delivered_at.isNullOrBlank()) remote.delivered_at else remote.created_at
                        val displayEpoch = try {
                            java.time.Instant.parse(rawTimeIso).toEpochMilli()
                        } catch (_: Exception) {
                            try {
                                java.time.Instant.parse(remote.created_at).toEpochMilli()
                            } catch (_: Exception) {
                                System.currentTimeMillis()
                            }
                        }
                        val createdEpoch = try {
                            java.time.Instant.parse(remote.created_at).toEpochMilli()
                        } catch (_: Exception) {
                            displayEpoch
                        }
                        val formattedTime = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                            .withZone(java.time.ZoneId.systemDefault())
                            .format(java.time.Instant.ofEpochMilli(displayEpoch))

                        if (isFromMe) {
                            val pendingMatch = localMsgs.find { it.isFromMe && it.id != remote.id && it.text == plainContent && Math.abs(it.createdAt - createdEpoch) < 25_000L }
                            if (pendingMatch != null) {
                                repository.deleteMessage(pendingMatch.id)
                            }
                        }

                        // WhatsApp-style read receipt:
                        // is_read == true: READ (✓✓ #5B21B6)
                        // delivered_at != null or receiver is online: DELIVERED (✓✓ grey)
                        // else: SENT (✓ single grey)
                        val isDelivered = !remote.delivered_at.isNullOrBlank() || isPeerOnline

                        if (isFromMe && isPeerOnline && remote.delivered_at.isNullOrBlank()) {
                            SupabaseClient.from("messages").update(
                                mapOf("delivered_at" to nowIso)
                            ) {
                                filter { eq("id", remote.id) }
                            }
                        }

                        val msgStatus = when {
                            isFromMe -> {
                                when {
                                    remote.is_read -> MessageStatus.READ.name
                                    isDelivered -> MessageStatus.DELIVERED.name
                                    else -> MessageStatus.SENT.name
                                }
                            }
                            else -> MessageStatus.READ.name
                        }

                        val entity = ChatMessageEntity(
                            id = remote.id,
                            chatId = chatId,
                            senderName = if (isFromMe) _userProfile.value.name else matchedPeep.name,
                            isFromMe = isFromMe,
                            text = if (remote.is_deleted) "🚫 This message was deleted" else plainContent,
                            mediaType = remote.media_type ?: MessageMediaType.NONE.name,
                            mediaTitle = remote.media_title.orEmpty(),
                            mediaSubtitle = remote.media_subtitle.orEmpty(),
                            mediaDrawableName = remote.media_url.orEmpty(),
                            replyToId = remote.reply_to_id,
                            replyToSender = remote.reply_to_sender,
                            replyToPreview = remote.reply_to_preview,
                            reactionEmoji = remote.reaction_emoji.orEmpty(),
                            timestampText = formattedTime,
                            createdAt = createdEpoch,
                            status = msgStatus,
                            isEncrypted = remote.is_encrypted,
                            isEdited = remote.is_edited,
                            isDeleted = remote.is_deleted,
                            deliveredAt = remote.delivered_at,
                            readAt = remote.read_at
                        )
                        repository.insertMessage(entity)
                    }

                    val latestRemote = remoteMsgs.maxByOrNull { it.created_at }
                    if (latestRemote != null) {
                        val isLatestFromMe = latestRemote.sender_id == myId
                        val chat = repository.getChatById(chatId)
                        if (chat != null && isLatestFromMe) {
                            val latestStatus = when {
                                latestRemote.is_read -> MessageStatus.READ.name
                                !latestRemote.delivered_at.isNullOrBlank() || isPeerOnline -> MessageStatus.DELIVERED.name
                                else -> MessageStatus.SENT.name
                            }
                            if (chat.lastMessageStatus != latestStatus) {
                                repository.updateChat(chat.copy(lastMessageStatus = latestStatus))
                            }
                        }
                    }

                    // 2. Real-time peer is_verified status check
                    if (peerProfile != null) {
                        val isPeerVer = peerProfile.is_verified == true
                        if (isPeerVer != matchedPeep.isVerified) {
                            val updatedPeep = matchedPeep.copy(isVerified = isPeerVer)
                            repository.updatePeep(updatedPeep)
                            val chat = repository.getChatById(chatId)
                            if (chat != null && chat.isVerified != isPeerVer) {
                                repository.updateChat(chat.copy(isVerified = isPeerVer))
                            }
                        }
                    }

                    // 3. Real-time own is_verified status check
                    if (myId.isNotBlank()) {
                        val myRemote = SupabaseClient.fetchProfileById(myId)
                        if (myRemote != null) {
                            val isMyVer = myRemote.is_verified == true
                            if (isMyVer != _userProfile.value.isVerified) {
                                _userProfile.update { current ->
                                    val updated = current.copy(isVerified = isMyVer, hasPurchasedVerifiedBadge = isMyVer)
                                    persistUserProfile(updated)
                                    updated
                                }
                            }
                        }
                    }

                    // 4. Sync remote typing status
                    val isRemoteTyping = SupabaseClient.fetchRemoteTyping(chatId, myId)
                    _typingByChat.update { current ->
                        if (isRemoteTyping) {
                            current + (chatId to "is typing...")
                        } else {
                            current - chatId
                        }
                    }
                }
                delay(1200L)
            }
        }
    }

    private suspend fun startGlobalRealtimeSync() {
        while (true) {
            runCatching {
                val profile = _userProfile.value
                val myId = SupabaseClient.auth.currentUserOrNull()?.id ?: profile.handle
                if (myId.isNotBlank() && profile.isAuthenticated) {
                    val myRemote = SupabaseClient.fetchProfileById(myId)
                    if (myRemote != null) {
                        val isMyVer = myRemote.is_verified == true
                        if (isMyVer != profile.isVerified) {
                            _userProfile.update { current ->
                                val updated = current.copy(isVerified = isMyVer, hasPurchasedVerifiedBadge = isMyVer)
                                persistUserProfile(updated)
                                updated
                            }
                        }
                    }
                    setOnlineStatus(myId)
                    syncPendingOutgoingMessages()

                    val allMsgs = SupabaseClient.fetchAllMessagesForUser(myId)
                    if (allMsgs.isNotEmpty()) {
                        val myPrivateKey = EncryptedPrefs(getApplication()).getPrivateKey() ?: ""
                        val peepsList = peeps.value

                        for (remote in allMsgs) {
                            val isFromMe = remote.sender_id == myId
                            val otherUserId = if (isFromMe) remote.receiver_id else remote.sender_id
                            val matchedPeep = peepsList.find { it.id == otherUserId || it.linkedChatId == "chat_$otherUserId" || it.handle.removePrefix("@") == otherUserId }
                            val peerPublicKey = matchedPeep?.public_key.orEmpty()
                            val targetChatId = matchedPeep?.linkedChatId ?: "chat_$otherUserId"

                            val plainContent = if (remote.is_encrypted && remote.content.isNotBlank() && !remote.content.startsWith("🚫")) {
                                if (myPrivateKey.isNotBlank() && peerPublicKey.isNotBlank()) {
                                    E2EE.decryptMessage(remote.content, myPrivateKey, peerPublicKey)
                                } else {
                                    remote.content
                                }
                            } else {
                                remote.content
                            }

                            val rawTimeIso = if (!remote.delivered_at.isNullOrBlank()) remote.delivered_at else remote.created_at
                            val displayEpoch = try {
                                java.time.Instant.parse(rawTimeIso).toEpochMilli()
                            } catch (_: Exception) {
                                parseSupabaseTimestamp(remote.created_at)
                            }
                            val createdEpoch = parseSupabaseTimestamp(remote.created_at)
                            val formattedTime = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                                .withZone(java.time.ZoneId.systemDefault())
                                .format(java.time.Instant.ofEpochMilli(displayEpoch))

                            val existingMsg = repository.getMessageById(remote.id)
                            val isNewMsg = existingMsg == null

                            val existingChat = repository.getChatById(targetChatId)
                            val peerIsOnline = matchedPeep?.isOnline == true
                            val isDelivered = !remote.delivered_at.isNullOrBlank() || peerIsOnline
                            val msgStatus = if (isFromMe) {
                                if (remote.is_read) MessageStatus.READ.name
                                else if (isDelivered) MessageStatus.DELIVERED.name
                                else MessageStatus.SENT.name
                            } else {
                                MessageStatus.READ.name
                            }

                            if (existingChat == null) {
                                // Create missing chat thread so chat screen shows thread for logged in user
                                val newChat = ChatThreadEntity(
                                    id = targetChatId,
                                    name = matchedPeep?.name ?: "User",
                                    handle = matchedPeep?.handle ?: "@user_${otherUserId.take(5)}",
                                    avatarResName = matchedPeep?.avatarResName ?: "MC",
                                    lastMessagePreview = if (remote.is_deleted) "🚫 This message was deleted" else plainContent,
                                    previewType = if (remote.media_type != "NONE") remote.media_type else PreviewType.TEXT.name,
                                    timestampText = formattedTime,
                                    sortOrder = createdEpoch,
                                    unreadCount = if (!isFromMe && activeChatId.value != targetChatId) 1 else 0,
                                    isLastFromMe = isFromMe,
                                    lastMessageStatus = msgStatus
                                )
                                repository.insertChat(newChat)
                            } else {
                                val isNewer = createdEpoch >= existingChat.sortOrder
                                val updatedChat = existingChat.copy(
                                    lastMessagePreview = if (isNewer) (if (remote.is_deleted) "🚫 This message was deleted" else plainContent) else existingChat.lastMessagePreview,
                                    previewType = if (isNewer && remote.media_type != "NONE") remote.media_type else existingChat.previewType,
                                    timestampText = if (isNewer) formattedTime else existingChat.timestampText,
                                    sortOrder = maxOf(existingChat.sortOrder, createdEpoch),
                                    unreadCount = if (isNewMsg && activeChatId.value != targetChatId && !isFromMe) existingChat.unreadCount + 1 else existingChat.unreadCount,
                                    isLastFromMe = if (isNewer) isFromMe else existingChat.isLastFromMe,
                                    lastMessageStatus = if (isNewer && isFromMe) msgStatus else existingChat.lastMessageStatus
                                )
                                repository.updateChat(updatedChat)
                            }

                            val entity = ChatMessageEntity(
                                id = remote.id,
                                chatId = targetChatId,
                                senderName = if (isFromMe) profile.name else (matchedPeep?.name ?: "User"),
                                isFromMe = isFromMe,
                                text = if (remote.is_deleted) "🚫 This message was deleted" else plainContent,
                                mediaType = remote.media_type ?: MessageMediaType.NONE.name,
                                mediaTitle = remote.media_title.orEmpty(),
                                mediaSubtitle = remote.media_subtitle.orEmpty(),
                                mediaDrawableName = remote.media_url.orEmpty(),
                                replyToId = remote.reply_to_id,
                                replyToSender = remote.reply_to_sender,
                                replyToPreview = remote.reply_to_preview,
                                reactionEmoji = remote.reaction_emoji.orEmpty(),
                                timestampText = formattedTime,
                                createdAt = createdEpoch,
                                status = msgStatus,
                                isEncrypted = remote.is_encrypted,
                                isEdited = remote.is_edited,
                                isDeleted = remote.is_deleted,
                                deliveredAt = remote.delivered_at,
                                readAt = remote.read_at
                            )
                            repository.insertMessage(entity)
                        }
                    }

                    // 5. Sync follows
                    syncFollows(myId)
                }
            }
            delay(2500L)
        }
    }

    private suspend fun syncFollows(myId: String) {
        try {
            val followingIds = SupabaseClient.from("follows").select("following_id") {
                filter { eq("follower_id", myId) }
            }.decodeList<JsonObject>().mapNotNull { it["following_id"]?.jsonPrimitive?.contentOrNull }

            val followerIds = SupabaseClient.from("follows").select("follower_id") {
                filter { eq("following_id", myId) }
            }.decodeList<JsonObject>().mapNotNull { it["follower_id"]?.jsonPrimitive?.contentOrNull }

            // Ensure all following/followers are in peeps table
            val allRelevantIds = (followingIds + followerIds).distinct()
            val allPeeps = peeps.value
            val existingIds = allPeeps.map { it.id }.toSet()
            val missingIds = allRelevantIds.filter { it !in existingIds }

            for (id in missingIds) {
                val profile = SupabaseClient.fetchProfileById(id)
                if (profile != null) {
                    val handle = profile.username ?: "@user_${id.take(5)}"
                    repository.insertPeep(PeepEntity(
                        id = id,
                        name = profile.full_name ?: handle.removePrefix("@"),
                        handle = if (handle.startsWith("@")) handle else "@$handle",
                        city = profile.country ?: "Botswana 🇧🇼",
                        roleBio = "Lyno Member",
                        avatarResName = profile.avatar_url ?: "MC",
                        isOnline = profile.is_online,
                        hasStory = false,
                        mutualCount = 0,
                        isAdded = followingIds.contains(id),
                        linkedChatId = "chat_${id.take(8)}",
                        isVerified = profile.is_verified ?: false
                    ))
                }
            }

            // Update isAdded for existing peeps
            for (peep in allPeeps) {
                val isFollowing = followingIds.contains(peep.id)
                if (peep.isAdded != isFollowing) {
                    repository.updatePeep(peep.copy(isAdded = isFollowing))
                }
            }
            
            // Update counts and follower IDs in profile and cache
            _followerIds.value = followerIds.toSet()
            _userProfile.update { current ->
                current.copy(
                    followersCount = followerIds.size.toString(),
                    followingCount = followingIds.size.toString()
                )
            }
            FollowCache.set(getApplication(), myId, followerIds.size.toLong(), followingIds.size.toLong())
        } catch (e: Exception) {
            Log.e("MegaViewModel", "Follow sync failed: ${e.message}")
        }
    }

    fun closeChatRoom() {
        remoteChatJob?.cancel()
        remoteChatJob = null
        _activeChatId.value?.let { currentChatId: String ->
            sendTypingStatus(currentChatId, false)
        }
        _activeChatId.value = null
        _replyingToMessage.value = null
        stopVoiceNotePlayback()
    }

    fun sendTypingStatus(chatId: String, isTyping: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val myId = ensureAndGetUserId()
            if (myId.isNotBlank() && !myId.startsWith("acc_")) {
                SupabaseClient.updateRemoteTyping(chatId, myId, isTyping)
            }
        }
    }

    fun setShowAuthScreen(show: Boolean) {
        _showAuthScreen.value = show
    }

    private fun buildInitialSavedAccounts(current: UserProfileState): List<SavedAccount> {
        if ((current.name.isBlank() && current.handle.isBlank()) ||
            current.name.equals("MegaChat User", ignoreCase = true)
        ) {
            return emptyList()
        }
        return listOf(
            SavedAccount(
                id = "acc_primary",
                name = current.name,
                handle = current.handle,
                email = current.email,
                phone = current.phone,
                city = current.city,
                bio = current.bio,
                avatarResName = current.avatarResName,
                customAvatarUri = current.customAvatarUri,
                lastActiveLabel = "${current.city} • ${current.handle}"
            )
        )
    }

    suspend fun syncAccountsFromSupabase() {
        // Logged-in Accounts must remain device-local only. STOP selective profile sync.
        /*
        val dao = MegaDatabase.getInstance(getApplication()).megaDao()
        val remotePeeps = SupabaseClient.fetchAccountsFromSupabase(dao)
        if (remotePeeps.isEmpty()) return

        val remoteAccounts = remotePeeps.map { peep ->
            val handleClean = if (peep.handle.startsWith("@")) peep.handle else "@${peep.handle}"
            val isUri = peep.avatarResName.startsWith("http://") ||
                peep.avatarResName.startsWith("https://") ||
                peep.avatarResName.startsWith("content://") ||
                peep.avatarResName.startsWith("file://") ||
                peep.avatarResName.startsWith("drawable://")
            SavedAccount(
                id = peep.id,
                name = peep.name,
                handle = handleClean,
                email = "", // Removed from display
                phone = "",
                city = peep.city,
                bio = peep.roleBio,
                avatarResName = if (isUri) "" else peep.avatarResName,
                customAvatarUri = if (isUri) peep.avatarResName else "",
                lastActiveLabel = "${peep.city} • $handleClean",
                isVerified = peep.isVerified
            )
        }

        _savedAccounts.update { existing ->
            val filteredExisting = existing.filterNot { acc ->
                acc.id == "acc_tebogo" ||
                    acc.id == "acc_secondary" ||
                    acc.name.equals("MegaChat User", ignoreCase = true) ||
                    acc.handle.equals("@megachat_user", ignoreCase = true) ||
                    (acc.handle.equals("@tebogo_seroke", ignoreCase = true) &&
                        remoteAccounts.none { it.handle.equals("@tebogo_seroke", ignoreCase = true) }) ||
                    (acc.handle.equals("@kabelo_bw", ignoreCase = true) &&
                        remoteAccounts.none { it.handle.equals("@kabelo_bw", ignoreCase = true) })
            }
            val remoteHandles = remoteAccounts.map { it.handle.lowercase(Locale.US) }.toSet()
            val merged = remoteAccounts + filteredExisting.filterNot {
                it.handle.lowercase(Locale.US) in remoteHandles
            }
            persistSavedAccounts(merged)
            merged
        }

        // If userProfile has no name yet, or was holding a stale mock account not in Supabase, sync with first Supabase account
        val firstRemote = remoteAccounts.firstOrNull()
        if (firstRemote != null) {
            _userProfile.update { current ->
                if (current.name.isBlank() ||
                    current.name.equals("MegaChat User", ignoreCase = true) ||
                    (current.handle.equals("@tebogo_seroke", ignoreCase = true) &&
                        remoteAccounts.none { it.handle.equals("@tebogo_seroke", ignoreCase = true) })
                ) {
                    val updated = current.copy(
                        name = firstRemote.name,
                        handle = firstRemote.handle,
                        email = firstRemote.email,
                        city = firstRemote.city.ifBlank { current.city },
                        bio = firstRemote.bio,
                        avatarResName = firstRemote.avatarResName,
                        customAvatarUri = firstRemote.customAvatarUri
                    )
                    persistUserProfile(updated)
                    updated
                } else {
                    current
                }
            }
        }
        */
    }

    private fun syncSavedAccountWithProfile(
        profile: UserProfileState,
        statusLabel: String = "${profile.city} • ${profile.handle}"
    ) {
        if (profile.name.isBlank() && profile.handle.isBlank()) return
        _savedAccounts.update { list ->
            val matchIndex = list.indexOfFirst {
                (profile.handle.isNotBlank() && it.handle.equals(profile.handle, ignoreCase = true)) ||
                    (profile.email.isNotBlank() && it.email.equals(profile.email, ignoreCase = true))
            }
            val updatedAccount = SavedAccount(
                id = if (matchIndex >= 0) list[matchIndex].id else "acc_${System.currentTimeMillis()}",
                name = profile.name,
                handle = profile.handle,
                email = profile.email,
                phone = profile.phone,
                city = profile.city,
                bio = profile.bio,
                avatarResName = profile.avatarResName,
                customAvatarUri = profile.customAvatarUri,
                lastActiveLabel = statusLabel
            )
            val nextList = if (matchIndex >= 0) {
                list.toMutableList().apply { set(matchIndex, updatedAccount) }
            } else {
                listOf(updatedAccount) + list
            }
            persistSavedAccounts(nextList)
            nextList
        }
    }

    fun logoutCurrentAccount() {
        val current = _userProfile.value
        syncSavedAccountWithProfile(current, statusLabel = "${current.city} • ${current.handle}")
        val encryptedPrefs = EncryptedPrefs(getApplication())
        encryptedPrefs.save("last_screen", "logged-in-accounts")

        val myId = SupabaseClient.auth.currentUserOrNull()?.id ?: current.id.ifBlank { current.handle }

        viewModelScope.launch(Dispatchers.IO) {
            // 1. Set Supabase profile status to offline
            if (myId.isNotBlank()) {
                runCatching {
                    val nowIso = try {
                        java.time.Instant.now().toString()
                    } catch (_: Exception) {
                        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                        sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                        sdf.format(Date())
                    }
                    SupabaseClient.from("profiles").update(
                        mapOf(
                            "is_online" to false,
                            "last_seen" to nowIso,
                            "last_seen_text" to "Offline"
                        )
                    ) {
                        filter { eq("id", myId) }
                    }
                }
            }

            // 2. Completely wipe all chats and messages from Room database (borrow-phone safe)
            val dao = MegaDatabase.getInstance(getApplication()).megaDao()
            dao.clearAllChats()
            dao.clearAllMessages()

            // 3. Clear follow caches and drafts
            FollowCache.clearAll(getApplication())

            // 4. Sign out Supabase session
            runCatching {
                SupabaseClient.auth.signOut()
            }
        }

        _activeChatId.value = null
        _replyingToMessage.value = null
        _userProfile.update {
            val updated = it.copy(isAuthenticated = false)
            persistUserProfile(updated)
            updated
        }
        if (current.name.isNotBlank()) {
            showToast("Logged out of ${current.name}")
        }
    }

    fun switchToAccount(account: SavedAccount) {
        val encryptedPrefs = EncryptedPrefs(getApplication())
        encryptedPrefs.save("last_screen", "updates")
        viewModelScope.launch {
            val dao = MegaDatabase.getInstance(getApplication()).megaDao()
            dao.clearAllChats()
            dao.clearAllMessages()

            val myId = SupabaseClient.auth.currentUserOrNull()?.id ?: account.id
            if (myId.isNotBlank()) {
                val allMsgs = SupabaseClient.fetchAllMessagesForUser(myId)
                if (allMsgs.isNotEmpty()) {
                    val myPrivateKey = EncryptedPrefs(getApplication()).getPrivateKey() ?: ""
                    val peepsList = peeps.value
                    val messagesByThread = mutableMapOf<String, MutableList<ChatMessageEntity>>()
                    val peepByThread = mutableMapOf<String, PeepEntity?>()

                    for (remote in allMsgs) {
                        val isFromMe = remote.sender_id == myId
                        val otherUserId = if (isFromMe) remote.receiver_id else remote.sender_id
                        val matchedPeep = peepsList.find { it.id == otherUserId || it.linkedChatId == "chat_$otherUserId" || it.handle.removePrefix("@") == otherUserId }
                        val peerPublicKey = matchedPeep?.public_key.orEmpty()
                        val targetChatId = matchedPeep?.linkedChatId ?: "chat_$otherUserId"
                        peepByThread[targetChatId] = matchedPeep

                        val plainContent = if (remote.is_encrypted && remote.content.isNotBlank() && !remote.content.startsWith("🚫")) {
                            if (myPrivateKey.isNotBlank() && peerPublicKey.isNotBlank()) {
                                E2EE.decryptMessage(remote.content, myPrivateKey, peerPublicKey)
                            } else {
                                remote.content
                            }
                        } else {
                            remote.content
                        }
                        val createdEpoch = parseSupabaseTimestamp(remote.created_at)
                        val formattedTime = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                            .withZone(java.time.ZoneId.systemDefault())
                            .format(java.time.Instant.ofEpochMilli(createdEpoch))
                        val entity = ChatMessageEntity(
                            id = remote.id,
                            chatId = targetChatId,
                            senderName = if (isFromMe) account.name else (matchedPeep?.name ?: "User"),
                            isFromMe = isFromMe,
                            text = if (remote.is_deleted) "🚫 This message was deleted" else plainContent,
                            mediaType = remote.media_type ?: MessageMediaType.NONE.name,
                            mediaTitle = remote.media_title.orEmpty(),
                            mediaSubtitle = remote.media_subtitle.orEmpty(),
                            mediaDrawableName = remote.media_url.orEmpty(),
                            replyToId = remote.reply_to_id,
                            replyToSender = remote.reply_to_sender,
                            replyToPreview = remote.reply_to_preview,
                            reactionEmoji = remote.reaction_emoji.orEmpty(),
                            timestampText = formattedTime,
                            createdAt = createdEpoch,
                            status = MessageStatus.READ.name,
                            isEncrypted = remote.is_encrypted,
                            isEdited = remote.is_edited,
                            isDeleted = remote.is_deleted
                        )
                        repository.insertMessage(entity)
                        messagesByThread.getOrPut(targetChatId) { mutableListOf() }.add(entity)
                    }

                    // Create or update chat thread for every conversation so chats screen is never empty
                    for ((threadId, threadMsgs) in messagesByThread) {
                        val latestMsg = threadMsgs.maxByOrNull { it.createdAt } ?: continue
                        val matchedPeep = peepByThread[threadId]
                        val unreadCount = threadMsgs.count { !it.isFromMe }
                        val threadEntity = ChatThreadEntity(
                            id = threadId,
                            name = matchedPeep?.name ?: "User",
                            handle = matchedPeep?.handle ?: "@user",
                            avatarResName = matchedPeep?.avatarResName ?: "MC",
                            lastMessagePreview = latestMsg.text,
                            previewType = latestMsg.mediaType,
                            timestampText = latestMsg.timestampText,
                            sortOrder = latestMsg.createdAt,
                            unreadCount = unreadCount,
                            isLastFromMe = latestMsg.isFromMe,
                            isOnline = matchedPeep?.isOnline ?: false
                        )
                        repository.insertChat(threadEntity)
                    }
                }
            }
        }
        _userProfile.update {
            val updated = it.copy(
                id = account.id,
                name = account.name,
                handle = account.handle,
                email = account.email.ifBlank { it.email },
                phone = account.phone,
                city = account.city,
                bio = account.bio,
                avatarResName = account.avatarResName,
                customAvatarUri = account.customAvatarUri,
                isAuthenticated = true
            )
            persistUserProfile(updated)
            syncSavedAccountWithProfile(updated, statusLabel = "${updated.city} • ${updated.handle}")
            updated
        }
        showToast("Signed in as ${account.name} 💜")
    }

    fun selectCountry(countryName: String, countryIso: String, flagEmoji: String, isAutoDetected: Boolean = false) {
        val formattedLocation = if (flagEmoji.isNotBlank()) "$countryName $flagEmoji" else countryName
        _userProfile.update { current ->
            val updated = current.copy(
                selectedCountry = countryName,
                selectedCountryIso = countryIso,
                city = if (!isAutoDetected) formattedLocation else current.city
            )
            persistUserProfile(updated)
            syncSavedAccountWithProfile(updated, statusLabel = "${updated.city} • ${updated.handle}")
            updated
        }
        if (!isAutoDetected) {
            showToast("Selected country: $formattedLocation")
        }
    }

    fun createNewAccount(
        name: String,
        handle: String,
        email: String,
        city: String,
        bio: String,
        avatarResName: String
    ) {
        val cleanName = name.trim().ifBlank {
            email.substringBefore("@")
                .split(".", "_", "-")
                .filter { it.isNotBlank() }
                .joinToString(" ") { part -> part.replaceFirstChar { it.uppercaseChar() } }
                .ifBlank { handle.removePrefix("@").trim() }
        }
        val cleanHandle = handle.trim().let { raw ->
            if (raw.isBlank()) {
                "@" + cleanName.lowercase().replace("[^a-z0-9]+".toRegex(), "_").trim('_')
            } else if (raw.startsWith("@")) {
                raw
            } else {
                "@$raw"
            }
        }
        val cleanEmail = email.trim().ifBlank {
            "${cleanHandle.removePrefix("@")}@gmail.com"
        }
        val cleanCity = city.trim().ifBlank {
            "${_userProfile.value.selectedCountry} 🇧🇼"
        }
        val cleanBio = bio.trim()
        val isUploadedUri = avatarResName.startsWith("content://") ||
            avatarResName.startsWith("file://") ||
            avatarResName.startsWith("http://") ||
            avatarResName.startsWith("https://") ||
            avatarResName.startsWith("drawable://")
        val cleanAvatar = if (isUploadedUri) "" else avatarResName.trim()
        val cleanCustomUri = if (isUploadedUri) avatarResName.trim() else ""

        val newAccount = SavedAccount(
            id = "acc_${System.currentTimeMillis()}",
            name = cleanName,
            handle = cleanHandle,
            email = cleanEmail,
            phone = "",
            city = cleanCity,
            bio = cleanBio,
            avatarResName = cleanAvatar,
            customAvatarUri = cleanCustomUri,
            lastActiveLabel = "$cleanCity • $cleanHandle"
        )

        _savedAccounts.update { list ->
            val nextList = listOf(newAccount) + list.filterNot {
                it.handle.equals(cleanHandle, ignoreCase = true) ||
                    it.email.equals(cleanEmail, ignoreCase = true)
            }
            persistSavedAccounts(nextList)
            nextList
        }

        _userProfile.update { current ->
            val updated = current.copy(
                id = newAccount.id,
                name = cleanName,
                handle = cleanHandle,
                email = cleanEmail,
                city = cleanCity,
                bio = cleanBio,
                avatarResName = cleanAvatar,
                customAvatarUri = cleanCustomUri,
                isAuthenticated = true
            )
            persistUserProfile(updated)
            updated
        }
        viewModelScope.launch {
            val peepEntity = PeepEntity(
                id = "peep_acc_${cleanHandle.removePrefix("@")}",
                name = cleanName,
                handle = cleanHandle,
                city = cleanCity,
                roleBio = cleanBio,
                avatarResName = cleanCustomUri.ifBlank { cleanAvatar.ifBlank { "MC" } },
                isOnline = false,
                hasStory = false,
                mutualCount = 0,
                isAdded = false,
                linkedChatId = "chat_${cleanHandle.removePrefix("@")}"
            )
            repository.insertPeep(peepEntity)
            SupabaseClient.upsertAccountToSupabase(peepEntity)
        }
        showToast("Created new account for $cleanName ($cleanEmail) 💜")
    }

    suspend fun calculateMutualConnections(userId1: String, userId2: String): Int {
        return repository.calculateMutualConnections(userId1, userId2)
    }

    suspend fun uploadAvatarImmediately(context: Context, uri: Uri): String? {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.readBytes() ?: return null
            val fileName = "temp_signup/${System.currentTimeMillis()}.jpg"
            
            val success = Supabase.client.storage.from("avatars").upload(fileName, bytes)
            if (!success) {
                Log.e("MEGA_AVATAR", "Immediate upload failed in storage")
                return null
            }
            val url = Supabase.client.storage.from("avatars").publicUrl(fileName)
            Log.d("MEGA_AVATAR", "Immediate upload SUCCESS: $url")
            url
        } catch (e: Exception) {
            Log.e("MEGA_AVATAR", "Immediate upload FAILED: ${e.message}", e)
            null
        }
    }

    fun wireSignupFinalStep(
        context: Context,
        email: String,
        password: String,
        firstName: String, // Tebogo
        lastName: String, // Seroke
        dob_dd_mm_yyyy: String, // 15-08-2000
        country: String,
        gender: String, // e.g. "Male", "Female", "Other"
        avatarUrl: String?,
        onError: ((String) -> Unit)? = null,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val cleanEmail = email.trim().lowercase()
                val cleanPass = password.trim()
                val cleanFirst = firstName.trim().lowercase().replace("[^a-z0-9]".toRegex(), "")
                val cleanLast = lastName.trim().lowercase().replace("[^a-z0-9]".toRegex(), "")
                val username = "@${cleanFirst}_${cleanLast}"
                val fullName = "${firstName.trim()} ${lastName.trim()}"

                // Format DOB if available
                val dobForDB = try {
                    val inFmt = SimpleDateFormat("dd-MM-yyyy", Locale.US)
                    val outFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    outFmt.format(inFmt.parse(dob_dd_mm_yyyy)!!)
                } catch (_: Exception) {
                    "2000-08-15"
                }

                // 1. E2E Keys
                val kp = E2EE.generateKeyPair()
                val pub = E2EE.publicKeyToString(kp.public)
                val priv = E2EE.privateKeyToString(kp.private)
                EncryptedPrefs(context).savePrivateKey(priv)

                // 2. STEP 1: UPLOAD AVATAR TO BUCKET FIRST and get publicUrl
                var publicAvatarUrl: String = ""
                if (!avatarUrl.isNullOrBlank()) {
                    if (avatarUrl.startsWith("http://") || avatarUrl.startsWith("https://")) {
                        publicAvatarUrl = avatarUrl
                    } else if (avatarUrl.startsWith("content://") || avatarUrl.startsWith("file://")) {
                        try {
                            val uri = Uri.parse(avatarUrl)
                            val bytes = context.contentResolver.openInputStream(uri)?.readBytes()
                            if (bytes != null) {
                                val fileName = "temp_signup/${System.currentTimeMillis()}.jpg"
                                val uploaded = Supabase.client.storage.from("avatars").upload(fileName, bytes)
                                if (uploaded) {
                                    publicAvatarUrl = Supabase.client.storage.from("avatars").publicUrl(fileName)
                                    Log.d("MEGA_SIGNUP", "Uploaded avatar publicUrl: $publicAvatarUrl")
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("MEGA_SIGNUP", "Avatar upload error: ${e.message}", e)
                        }
                    }
                }

                // 3. STEP 2: SIGNUP TO AUTHENTICATION WITH avatar_url inside options.data
                val authMetadata = buildJsonObject {
                    put("first_name", firstName.trim())
                    put("last_name", lastName.trim())
                    put("full_name", fullName)
                    put("username", username.replace("@", "").lowercase())
                    put("country", country)
                    put("avatar_url", publicAvatarUrl)
                    put("gender", gender)
                    put("dob", dobForDB)
                    put("public_key", pub)
                }

                Log.d("MEGA_SIGNUP", "Calling Supabase Auth signUp for $cleanEmail...")
                val authUser = try {
                    SupabaseClient.auth.signUpWith(Email) {
                        this.email = cleanEmail
                        this.password = cleanPass
                        this.data = authMetadata
                    }
                } catch (e: Exception) {
                    val errMsg = e.message ?: "Signup failed"
                    val isConstraint = errMsg.contains("first_name", ignoreCase = true) || errMsg.contains("violates not-null constraint", ignoreCase = true)
                    if (isConstraint) {
                        val extractedUid = Regex("Failing row contains \\(([a-f0-9\\-]{36}),")
                            .find(errMsg)?.groupValues?.getOrNull(1)
                            ?: java.util.UUID.nameUUIDFromBytes(cleanEmail.toByteArray()).toString()
                        Log.d("MEGA_SIGNUP", "Handled Supabase DB trigger note with userId: $extractedUid")
                        com.example.network.SupabaseAuthUser(id = extractedUid, email = cleanEmail)
                    } else {
                        Log.w("MEGA_SIGNUP", "SIGNUP NOTE: $errMsg")
                        showToast(errMsg)
                        onError?.invoke(errMsg)
                        return@launch
                    }
                }

                val userId = authUser.id.takeIf { it.isNotBlank() }
                    ?: java.util.UUID.nameUUIDFromBytes(cleanEmail.toByteArray()).toString()
                Log.d("MEGA_SIGNUP", "Auth user created: $userId")

                // 4. STEP 4: AUTO-LOGIN after signup to establish session & auth token
                try {
                    SupabaseClient.auth.signInWith(Email) {
                        this.email = cleanEmail
                        this.password = cleanPass
                    }
                    Log.d("MEGA_SIGNUP", "Auto-login success for $cleanEmail")
                } catch (e: Exception) {
                    Log.w("MEGA_SIGNUP", "Auto-login note: ${e.message}")
                }

                // 5. STEP 3: CREATE / UPDATE PROFILES TABLE - DO NOT READ FROM METADATA, USE LOCAL VARIABLES
                val profileMap = mapOf<String, Any?>(
                    "id" to userId,
                    "email" to cleanEmail,
                    "first_name" to firstName.trim(),
                    "last_name" to lastName.trim(),
                    "full_name" to fullName,
                    "username" to username.replace("@", "").lowercase(),
                    "country" to country,
                    "avatar_url" to publicAvatarUrl, // USE LOCAL VARIABLE NOT USER METADATA
                    "gender" to gender,
                    "dob" to dobForDB,
                    "public_key" to pub
                )
                try {
                    val profileUpsertSuccess = Supabase.client.from("profiles").upsert(profileMap)
                    if (!profileUpsertSuccess) {
                        Log.w("MEGA_SIGNUP", "Profile upsert returned false (table permissions/network)")
                    } else {
                        Log.d("MEGA_SIGNUP", "Profile upserted successfully for user $username ($userId)")
                    }
                } catch (e: Exception) {
                    Log.w("MEGA_SIGNUP", "Profile upsert note: ${e.message}")
                }

                // Persist authenticated state
                val cleanCity = "$country 🇧🇼"
                val newAccount = SavedAccount(
                    id = userId,
                    name = fullName,
                    handle = username,
                    email = cleanEmail,
                    phone = "",
                    city = cleanCity,
                    bio = "",
                    avatarResName = "",
                    customAvatarUri = publicAvatarUrl,
                    lastActiveLabel = "$cleanCity • $username"
                )
                _savedAccounts.update { list ->
                    val nextList = listOf(newAccount) + list.filterNot {
                        it.handle.equals(username, ignoreCase = true) ||
                            it.email.equals(cleanEmail, ignoreCase = true)
                    }
                    persistSavedAccounts(nextList)
                    nextList
                }
                _userProfile.update { current ->
                    val updated = current.copy(
                        name = fullName,
                        handle = username,
                        email = cleanEmail,
                        city = cleanCity,
                        avatarResName = "",
                        customAvatarUri = publicAvatarUrl,
                        selectedCountry = country,
                        isAuthenticated = true
                    )
                    persistUserProfile(updated)
                    updated
                }

                // Insert into local Room database
                val peepEntity = PeepEntity(
                    id = "peep_$userId",
                    name = fullName,
                    handle = username,
                    city = cleanCity,
                    roleBio = "",
                    avatarResName = publicAvatarUrl.ifBlank { "MC" },
                    isOnline = false,
                    hasStory = false,
                    mutualCount = 0,
                    isAdded = true,
                    linkedChatId = "chat_${username.removePrefix("@")}"
                )
                repository.insertPeep(peepEntity)

                showToast("Account created successfully! Welcome $username 💜")
                onSuccess(username)

            } catch (e: Exception) {
                val msg = e.message ?: "Signup error"
                Log.w("MEGA_SIGNUP", "SIGNUP NOTE: $msg", e)
                showToast(msg)
                onError?.invoke(msg)
            }
        }
    }

    fun wireLogin(
        context: Context,
        email: String,
        password: String,
        onSuccess: (Profile) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val input = email.trim()
                val cleanPass = password.trim()

                if (input.isBlank() || cleanPass.isBlank()) {
                    onError("Enter email and password")
                    return@launch
                }

                val isEmail = input.contains("@") && input.substringAfterLast("@").contains(".")
                if (!isEmail) {
                    onError("Use your real email address (e.g. user@gmail.com)")
                    return@launch
                }

                val cleanEmail = input.lowercase()
                Log.d("MEGA_LOGIN", "Trying login with: $cleanEmail")

                // NOW SIGN IN WITH EMAIL + PASSWORD (NO SIGNUP FALLBACK - SIGN IN MUST NEVER CREATE ACCOUNT)
                SupabaseClient.auth.signInWith(Email) {
                    this.email = cleanEmail
                    this.password = cleanPass
                }

                Log.d("MEGA_LOGIN", "Auth success")
                println("Auth success")

                val user = SupabaseClient.auth.currentUserOrNull()
                val uid = user?.id ?: throw Exception("Auth success but user ID is missing")
                val userEmail = user.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: cleanEmail

                Log.d("MEGA_LOGIN", "✅ SIGNED IN: $userEmail")
                println("✅ SIGNED IN: $userEmail")

                var profile = runCatching {
                    Supabase.client.from("profiles")
                        .select { filter { eq("id", uid) } }
                        .decodeSingleOrNull<Profile>()
                }.getOrNull() ?: runCatching {
                    Supabase.client.from("profiles")
                        .select { filter { eq("email", userEmail) } }
                        .decodeSingleOrNull<Profile>()
                }.getOrNull()

                if (profile == null) {
                    val fallbackName = userEmail.substringBefore("@").ifBlank { "User" }
                    val fallbackUsername = "@" + fallbackName.replace(" ", "_").lowercase(Locale.US)
                    val profileMap = mapOf<String, Any?>(
                        "id" to uid,
                        "email" to userEmail,
                        "full_name" to fallbackName,
                        "first_name" to fallbackName,
                        "last_name" to "",
                        "username" to fallbackUsername,
                        "dob" to "2000-01-01",
                        "country" to "Botswana",
                        "avatar_url" to "",
                        "public_key" to ""
                    )
                    runCatching { Supabase.client.from("profiles").upsert(profileMap) }
                    profile = Profile(
                        id = uid,
                        email = userEmail,
                        full_name = fallbackName,
                        first_name = fallbackName,
                        last_name = "",
                        username = fallbackUsername,
                        dob = "2000-01-01",
                        avatar_url = "",
                        public_key = ""
                    )
                }

                Log.d("MEGA_LOGIN", "Profile loaded: ${profile.username} ${profile.avatar_url}")
                println("Profile loaded: ${profile.username} ${profile.avatar_url}")

                // Save session locally
                EncryptedPrefs(context).save("current_uid", uid)
                EncryptedPrefs(context).save("current_username", profile.username ?: "")
                EncryptedPrefs(context).save("current_email", profile.email)

                // Switch account immediately to signed-in user
                val resolvedName = profile.full_name?.takeIf { it.isNotBlank() }
                    ?: listOfNotNull(profile.first_name, profile.last_name).filter { it.isNotBlank() }.joinToString(" ").takeIf { it.isNotBlank() }
                    ?: profile.username?.removePrefix("@")
                    ?: profile.email.substringBefore("@")
                val resolvedHandle = profile.username?.takeIf { it.isNotBlank() }?.let { if (it.startsWith("@")) it else "@$it" }
                    ?: "@" + resolvedName.lowercase().replace("[^a-z0-9]+".toRegex(), "_").trim('_')
                val isAvatarUrl = profile.avatar_url?.isNotBlank() == true
                val account = SavedAccount(
                    id = profile.id,
                    name = resolvedName,
                    handle = resolvedHandle,
                    email = profile.email,
                    phone = "",
                    city = profile.country?.takeIf { it.isNotBlank() } ?: "",
                    bio = "",
                    avatarResName = if (isAvatarUrl) profile.avatar_url!! else "MC",
                    customAvatarUri = if (isAvatarUrl) profile.avatar_url!! else "",
                    lastActiveLabel = "${profile.country?.takeIf { it.isNotBlank() } ?: ""} • $resolvedHandle",
                    isVerified = false
                )
                switchToAccount(account)
                _showAuthScreen.value = false

                onSuccess(profile)

            } catch (e: Exception) {
                // SHOW REAL SUPABASE ERROR, not generic
                val realError = e.message ?: "Unknown"
                Log.e("MEGA_LOGIN", "REAL ERROR: $realError", e)
                println("REAL LOGIN ERROR: $realError")
                onError(realError) // will show "Email not confirmed" if that's it
            }
        }
    }

    fun openAccountFromShareLink(rawLinkOrHost: String) {
        val cleanedSlug = rawLinkOrHost
            .trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("megachat://")
            .removePrefix("megachat-go://")
            .substringAfter("user/")
            .substringBefore("/")
            .removePrefix("mc.")
            .trim('_')
            .lowercase()
        if (cleanedSlug.isBlank()) return

        val matchedPeep = peeps.value.find { peep ->
            val pId = peep.id.lowercase()
            val pHandle = peep.handle.removePrefix("@").trim().lowercase()
            val pNameSlug = peep.name.trim().lowercase().replace("[^a-z0-9]+".toRegex(), "_")
            pId == cleanedSlug || pHandle == cleanedSlug || pNameSlug == cleanedSlug || pId.contains(cleanedSlug)
        }

        val matchedSaved = _savedAccounts.value.find { acc ->
            val accId = acc.id.lowercase()
            val accNameSlug = acc.name.trim().lowercase().replace("[^a-z0-9]+".toRegex(), "_").trim('_')
            val accHandleSlug = acc.handle.removePrefix("@").trim().lowercase()
            accId == cleanedSlug || accNameSlug == cleanedSlug || accHandleSlug == cleanedSlug
        }

        if (matchedPeep != null) {
            _selectedTab.value = MegaBottomTab.PEEPS
            showToast("Opened @${matchedPeep.handle.removePrefix("@")}'s profile 💜")
        } else if (matchedSaved != null) {
            switchToAccount(matchedSaved)
            showToast("Opened ${matchedSaved.name}'s profile 💜")
        } else {
            val formattedName = cleanedSlug.split("_")
                .filter { it.isNotBlank() }
                .joinToString(" ") { part -> part.replaceFirstChar { it.uppercaseChar() } }
                .ifBlank { "User" }
            showToast("Opened $formattedName (@$cleanedSlug) 💜")
            _selectedTab.value = MegaBottomTab.PROFILE
        }
    }

    fun removeSavedAccount(accountId: String) {
        _savedAccounts.update { list ->
            val nextList = list.filterNot { it.id == accountId }
            persistSavedAccounts(nextList)
            nextList
        }
    }

    private fun hasActiveInternetConnection(): Boolean {
        return try {
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    fun completePhoneAuth(
        phoneOrEmail: String,
        name: String,
        bio: String,
        avatarResName: String,
        password: String = "",
        onResult: ((Boolean) -> Unit)? = null
    ) {
        if (!hasActiveInternetConnection()) {
            showToast("Check your internet connection & try again")
            onResult?.invoke(false)
            return
        }
        val trimmedInput = phoneOrEmail.trim()
        if (trimmedInput.isBlank()) {
            showToast("Please enter your email or password")
            onResult?.invoke(false)
            return
        }
        val emailLocalPart = trimmedInput.substringBefore("@").trim()

        viewModelScope.launch {
            // 1. Fetch accounts directly from Supabase and attempt Supabase Auth if password provided
            val dao = MegaDatabase.getInstance(getApplication()).megaDao()
            val authResult = if (password.isNotBlank() && trimmedInput.contains("@")) {
                SupabaseClient.signInWithEmailPassword(trimmedInput, password)
            } else {
                null
            }
            val remotePeeps = SupabaseClient.fetchAccountsFromSupabase(dao)
            // syncAccountsFromSupabase removed to only show accounts that logged in on this phone

            // Match against Supabase accounts first
            val matchedPeep = remotePeeps.find { p ->
                val cleanPeepHandle = p.handle.removePrefix("@").trim()
                val peepEmail = "${cleanPeepHandle.lowercase(Locale.US)}@gmail.com"
                peepEmail.equals(trimmedInput, ignoreCase = true) ||
                    cleanPeepHandle.equals(emailLocalPart, ignoreCase = true) ||
                    cleanPeepHandle.equals(trimmedInput.removePrefix("@"), ignoreCase = true) ||
                    p.name.equals(trimmedInput, ignoreCase = true) ||
                    p.name.replace(" ", ".").equals(emailLocalPart, ignoreCase = true) ||
                    p.name.replace(" ", "_").equals(emailLocalPart, ignoreCase = true)
            } ?: peeps.value.find { p ->
                val cleanPeepHandle = p.handle.removePrefix("@").trim()
                val peepEmail = "${cleanPeepHandle.lowercase(Locale.US)}@gmail.com"
                peepEmail.equals(trimmedInput, ignoreCase = true) ||
                    cleanPeepHandle.equals(emailLocalPart, ignoreCase = true) ||
                    cleanPeepHandle.equals(trimmedInput.removePrefix("@"), ignoreCase = true) ||
                    p.name.equals(trimmedInput, ignoreCase = true) ||
                    p.name.replace(" ", ".").equals(emailLocalPart, ignoreCase = true) ||
                    p.name.replace(" ", "_").equals(emailLocalPart, ignoreCase = true)
            }

            if (matchedPeep != null) {
                val handleClean = if (matchedPeep.handle.startsWith("@")) matchedPeep.handle else "@${matchedPeep.handle}"
                val isUri = matchedPeep.avatarResName.startsWith("http://") ||
                    matchedPeep.avatarResName.startsWith("https://") ||
                    matchedPeep.avatarResName.startsWith("content://") ||
                    matchedPeep.avatarResName.startsWith("file://") ||
                    matchedPeep.avatarResName.startsWith("drawable://")
                val resolvedEmail = if (trimmedInput.contains("@")) {
                    trimmedInput
                } else {
                    "${handleClean.removePrefix("@").lowercase(Locale.US)}@gmail.com"
                }
                val supAccount = SavedAccount(
                    id = matchedPeep.id,
                    name = matchedPeep.name,
                    handle = handleClean,
                    email = resolvedEmail,
                    phone = "",
                    city = matchedPeep.city,
                    bio = matchedPeep.roleBio,
                    avatarResName = if (isUri) "" else matchedPeep.avatarResName,
                    customAvatarUri = if (isUri) matchedPeep.avatarResName else "",
                    lastActiveLabel = "${matchedPeep.city} • $handleClean",
                    isVerified = matchedPeep.isVerified
                )
                switchToAccount(supAccount)
                _showAuthScreen.value = false
                onResult?.invoke(true)
                return@launch
            }

            // If authenticated directly via Supabase Auth GoTrue token endpoint
            if (authResult?.access_token != null) {
                val authEmail = authResult.user?.email ?: trimmedInput
                val handleSlug = authEmail.substringBefore("@").lowercase(Locale.US).replace("[^a-z0-9]+".toRegex(), "_").trim('_')
                val displayName = name.ifBlank {
                    handleSlug.split("_").filter { it.isNotBlank() }.joinToString(" ") { it.replaceFirstChar { c -> c.uppercaseChar() } }
                }.ifBlank { authEmail.substringBefore("@") }
                val supAccount = SavedAccount(
                    id = authResult.user?.id?.ifBlank { "acc_$handleSlug" } ?: "acc_$handleSlug",
                    name = displayName,
                    handle = "@$handleSlug",
                    email = authEmail,
                    phone = "",
                    city = _userProfile.value.city.ifBlank { "" },
                    bio = bio,
                    avatarResName = avatarResName,
                    customAvatarUri = "",
                    lastActiveLabel = "${_userProfile.value.city.ifBlank { "" }} • @$handleSlug"
                )
                switchToAccount(supAccount)
                _showAuthScreen.value = false
                onResult?.invoke(true)
                return@launch
            }

            // Check if it matches an already synced/created account in _savedAccounts
            val matchedSaved = _savedAccounts.value.find { acc ->
                acc.name.isNotBlank() &&
                    !acc.name.equals("MegaChat User", ignoreCase = true) && (
                        acc.email.equals(trimmedInput, ignoreCase = true) ||
                            acc.handle.removePrefix("@").equals(emailLocalPart, ignoreCase = true) ||
                            acc.handle.removePrefix("@").equals(trimmedInput.removePrefix("@"), ignoreCase = true) ||
                            acc.name.equals(trimmedInput, ignoreCase = true)
                        )
            }
            if (matchedSaved != null) {
                switchToAccount(matchedSaved)
                _showAuthScreen.value = false
                onResult?.invoke(true)
                return@launch
            }

            // If no match found, do not create a dummy account!
            onResult?.invoke(false)
        }
    }

    fun updateUploadedAvatar(customAvatarUri: String) {
        val trimmed = customAvatarUri.trim()
        _userProfile.update {
            val updated = it.copy(
                customAvatarUri = trimmed,
                avatarResName = if (trimmed.isNotBlank()) trimmed else it.avatarResName
            )
            persistUserProfile(updated)
            syncSavedAccountWithProfile(updated, statusLabel = "Signed in on this device")
            updated
        }
    }

    fun updateProfile(
        name: String,
        handle: String,
        city: String,
        bio: String,
        email: String = _userProfile.value.email,
        isPrivateAccount: Boolean = _userProfile.value.isPrivateAccount,
        customAvatarUri: String = _userProfile.value.customAvatarUri
    ) {
        _userProfile.update {
            val effectiveCustom = customAvatarUri.trim().ifBlank { it.customAvatarUri }
            val updated = it.copy(
                name = name.ifBlank { it.name },
                handle = handle.ifBlank { it.handle },
                email = email.ifBlank { it.email },
                city = city.ifBlank { it.city },
                country = city.ifBlank { it.country },
                bio = bio.trim(),
                isPrivateAccount = isPrivateAccount,
                customAvatarUri = effectiveCustom,
                avatarResName = if (effectiveCustom.isNotBlank()) effectiveCustom else it.avatarResName
            )
            persistUserProfile(updated)
            syncSavedAccountWithProfile(updated, statusLabel = "Signed in on this device")
            updated
        }
        showToast("Profile saved!")
    }

    fun toggleDarkMode() {
        _userProfile.update {
            val updated = it.copy(isDarkMode = !it.isDarkMode)
            persistUserProfile(updated)
            updated
        }
    }

    fun setDarkMode(isDark: Boolean) {
        _userProfile.update {
            val updated = it.copy(isDarkMode = isDark)
            persistUserProfile(updated)
            updated
        }
    }

    fun selectChatBackground(backgroundId: String) {
        val style = ChatBackgroundStyle.fromId(backgroundId)
        _userProfile.update {
            val updated = it.copy(chatBackgroundId = style.id)
            persistUserProfile(updated)
            updated
        }
        showToast("Chat theme set to ${style.title} 🎨")
    }

    fun setPeepChatTheme(peepOrChatId: String, themeOrImageUri: String, peepIdAlias: String? = null) {
        _userProfile.update {
            val updatedMap = it.peepChatThemes.toMutableMap().apply {
                put(peepOrChatId, themeOrImageUri)
                if (!peepIdAlias.isNullOrBlank()) {
                    put(peepIdAlias, themeOrImageUri)
                }
            }
            val updated = it.copy(peepChatThemes = updatedMap)
            persistUserProfile(updated)
            updated
        }
    }

    fun removePeepChatTheme(peepOrChatId: String, peepIdAlias: String? = null) {
        _userProfile.update {
            val updatedMap = it.peepChatThemes.toMutableMap().apply {
                remove(peepOrChatId)
                if (!peepIdAlias.isNullOrBlank()) {
                    remove(peepIdAlias)
                }
            }
            val updated = it.copy(peepChatThemes = updatedMap)
            persistUserProfile(updated)
            updated
        }
        showToast("Peep chat theme reset to default")
    }

    fun setMediaVisibility(visible: Boolean) {
        _userProfile.update {
            val updated = it.copy(mediaVisibility = visible)
            persistUserProfile(updated)
            updated
        }
    }

    fun setChatFontSize(fontSize: ChatFontSize) {
        _userProfile.update {
            val updated = it.copy(chatFontSize = fontSize)
            persistUserProfile(updated)
            updated
        }
        showToast("Font size set to ${fontSize.label}")
    }

    fun setAppLanguage(languageCodeOrName: String) {
        val resolved = AppLanguage.fromCodeOrName(languageCodeOrName)
        _userProfile.update {
            val updated = it.copy(appLanguageCode = resolved.code)
            persistUserProfile(updated)
            updated
        }
        viewModelScope.launch {
            LanguagePreferencesDataStore.saveLanguagePreference(getApplication(), resolved.code)
        }
        showToast("Language switched to ${resolved.englishName} (${resolved.nativeName}) ${resolved.flagEmoji}")
    }

    fun setHideReadReceipts(hide: Boolean) {
        _userProfile.update {
            val updated = it.copy(hideReadReceipts = hide)
            persistUserProfile(updated)
            updated
        }
    }

    fun setChatLockPin(
        chatId: String,
        pin: String,
        backupQuestion: String = "What is your favourite color?",
        backupAnswer: String = ""
    ) {
        if (pin.isBlank()) {
            removeChatLockPin(chatId)
            return
        }
        val chat = mainChats.value.find { it.id == chatId }
        val chatName = chat?.name ?: "Chat"
        android.util.Log.d("ChatLock", "Setting PIN for $chatId: $pin, q: $backupQuestion, a: $backupAnswer")
        _userProfile.update {
            val updatedPins = it.lockedChatPins.toMutableMap().apply {
                put(chatId, pin)
            }
            val resolvedQuestion = backupQuestion.ifBlank { "What is your favourite color?" }
            val updatedQuestions = it.lockedChatBackupQuestions.toMutableMap().apply {
                put(chatId, resolvedQuestion)
            }
            val updatedAnswers = it.lockedChatBackupAnswers.toMutableMap().apply {
                if (backupAnswer.isNotBlank()) {
                    put(chatId, backupAnswer.trim())
                }
            }
            val updated = it.copy(
                lockedChatPins = updatedPins,
                lockedChatBackupQuestions = updatedQuestions,
                lockedChatBackupAnswers = updatedAnswers,
                globalChatLockBackupQuestion = resolvedQuestion,
                globalChatLockBackupAnswer = if (backupAnswer.isNotBlank()) backupAnswer.trim() else it.globalChatLockBackupAnswer
            )
            android.util.Log.d("ChatLock", "Updated pins map: $updatedPins")
            persistUserProfile(updated)
            updated
        }
        showToast("Chat lock PIN set for $chatName 🔒")
        try {
            MegaNotificationHelper.postSampleNotification(
                context = getApplication(),
                senderName = "Security Alert 🔒",
                messageText = "Chat lock PIN has been successfully set for $chatName.",
                categoryLabel = "Chat Lock • Privacy",
                chatId = chatId
            )
        } catch (_: Exception) {}
    }

    fun removeChatLockPin(chatId: String) {
        val chat = mainChats.value.find { it.id == chatId }
        val chatName = chat?.name ?: "Chat"
        _userProfile.update {
            val updatedPins = it.lockedChatPins.toMutableMap().apply {
                remove(chatId)
            }
            val updatedQuestions = it.lockedChatBackupQuestions.toMutableMap().apply {
                remove(chatId)
            }
            val updatedAnswers = it.lockedChatBackupAnswers.toMutableMap().apply {
                remove(chatId)
            }
            val updated = it.copy(
                lockedChatPins = updatedPins,
                lockedChatBackupQuestions = updatedQuestions,
                lockedChatBackupAnswers = updatedAnswers
            )
            persistUserProfile(updated)
            updated
        }
        showToast("Chat lock removed for $chatName 🔓")
    }

    fun updateProfilePicPrivacy(
        option: AudiencePrivacyOption,
        excludedPeepIds: Set<String> = _userProfile.value.excludedProfilePicPeepIds
    ) {
        _userProfile.update {
            val updated = it.copy(
                profilePicPrivacy = option,
                excludedProfilePicPeepIds = excludedPeepIds
            )
            persistUserProfile(updated)
            updated
        }
    }

    fun updateStoryPrivacy(
        sameAsProfilePic: Boolean = false,
        option: AudiencePrivacyOption,
        excludedPeepIds: Set<String> = _userProfile.value.excludedStoryPeepIds
    ) {
        val validStoryOption = if (option == AudiencePrivacyOption.NO_ONE) {
            AudiencePrivacyOption.PEEPS
        } else {
            option
        }
        _userProfile.update {
            val updated = it.copy(
                storySameAsProfilePic = false,
                storyPrivacy = validStoryOption,
                excludedStoryPeepIds = excludedPeepIds
            )
            persistUserProfile(updated)
            updated
        }
    }

    fun updateGroupsPrivacy(
        anyoneCanAddWithRequest: Boolean,
        nonPeepsCanMessage: Boolean
    ) {
        _userProfile.update {
            val updated = it.copy(
                groupsAnyoneCanAddWithRequest = anyoneCanAddWithRequest,
                groupsNonPeepsCanMessage = nonPeepsCanMessage
            )
            persistUserProfile(updated)
            updated
        }
    }

    fun updateMessagesNotifications(notificationPrefs: NotificationCategoryPrefs) {
        _userProfile.update {
            val updated = it.copy(messagesNotifications = notificationPrefs)
            persistUserProfile(updated)
            updated
        }
    }

    fun updateGroupsNotifications(notificationPrefs: NotificationCategoryPrefs) {
        _userProfile.update {
            val updated = it.copy(groupsNotifications = notificationPrefs)
            persistUserProfile(updated)
            updated
        }
    }

    fun updateStoryNotifications(notificationPrefs: NotificationCategoryPrefs) {
        _userProfile.update {
            val updated = it.copy(storyNotifications = notificationPrefs)
            persistUserProfile(updated)
            updated
        }
    }

    fun resetNotificationSettings() {
        val defaultPrefs = NotificationCategoryPrefs()
        _userProfile.update {
            val updated = it.copy(
                messagesNotifications = defaultPrefs,
                groupsNotifications = defaultPrefs,
                storyNotifications = defaultPrefs
            )
            persistUserProfile(updated)
            updated
        }
        showToast("Notification settings reset to default")
    }

    fun setDataSaverEnabled(enabled: Boolean) {
        _userProfile.update {
            val updated = it.copy(isDataSaverEnabled = enabled)
            persistUserProfile(updated)
            updated
        }
        showToast(
            if (enabled) "Data Saver ON • Compresses photos to save data"
            else "Data Saver OFF • Quality photos enabled"
        )
    }

    fun setMediaUploadQuality(quality: MediaUploadQuality) {
        _userProfile.update {
            val updated = it.copy(mediaUploadQuality = quality)
            persistUserProfile(updated)
            updated
        }
        showToast("Media upload quality set to ${quality.label}")
    }

    fun setAutoDownloadQuality(quality: AutoDownloadQuality) {
        _userProfile.update {
            val updated = it.copy(autoDownloadQuality = quality)
            persistUserProfile(updated)
            updated
        }
        showToast("Auto download quality set to ${quality.label}")
    }

    fun resetStorageAndDataSettings() {
        _userProfile.update {
            val updated = it.copy(
                isDataSaverEnabled = true,
                dataSavedMb = 184.6f,
                mediaUploadQuality = MediaUploadQuality.STANDARD,
                autoDownloadQuality = AutoDownloadQuality.AUTO
            )
            persistUserProfile(updated)
            updated
        }
        showToast("Storage and data settings reset to default")
    }

    fun toggleDataSaver() {
        _userProfile.update {
            val next = !it.isDataSaverEnabled
            showToast(
                if (next) "Data Saver ON • Compressing media up to 78% 🇧🇼"
                else "Data Saver OFF • Full original resolution"
            )
            val updated = it.copy(isDataSaverEnabled = next)
            persistUserProfile(updated)
            updated
        }
    }

    fun toggleHighThinking() {
        _highThinkingEnabled.update {
            val next = !it
            showToast(
                if (next) "🧠 High Thinking Mode ON (gemini-3.1-pro-preview • ThinkingLevel.HIGH)"
                else "⚡ Fast Mode ON (gemini-3.5-flash)"
            )
            next
        }
    }

    fun setChatSearchQuery(q: String) {
        _chatSearchQuery.value = q
    }

    fun setChannelSearchQuery(q: String) {
        _channelSearchQuery.value = q
    }

    fun setPeepSearchQuery(q: String) {
        _peepSearchQuery.value = q
    }

    fun setReplyingTo(message: ChatMessageEntity?) {
        _replyingToMessage.value = message
    }

    private suspend fun uploadLocalImagesToSupabase(
        context: Context,
        chatId: String,
        msgId: String,
        mediaDrawableName: String
    ): String = withContext(Dispatchers.IO) {
        if (!SupabaseClient.isConfigured()) return@withContext mediaDrawableName
        val items = mediaDrawableName.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val uploadedUrls = items.mapIndexed { index, uriStr ->
            if (uriStr.startsWith("http://") || uriStr.startsWith("https://")) {
                return@mapIndexed uriStr
            }
            val bytes = runCatching {
                val resolver = context.contentResolver
                val bmp = when {
                    uriStr.startsWith("content://") || uriStr.startsWith("file://") -> {
                        val uri = Uri.parse(uriStr)
                        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }
                    uriStr.startsWith("/") -> {
                        BitmapFactory.decodeFile(uriStr)
                    }
                    else -> {
                        val resId = resolveDrawableId(uriStr.removePrefix("drawable://"))
                        if (resId != null) BitmapFactory.decodeResource(context.resources, resId) else null
                    }
                }
                if (bmp != null) {
                    val maxDim = 1280
                    val scale = if (bmp.width > maxDim || bmp.height > maxDim) {
                        val maxSrc = maxOf(bmp.width, bmp.height)
                        maxDim.toFloat() / maxSrc
                    } else 1.0f
                    val scaled = if (scale < 1.0f) {
                        Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true)
                    } else bmp
                    val stream = java.io.ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 80, stream)
                    stream.toByteArray()
                } else null
            }.getOrNull()

            if (bytes != null && bytes.isNotEmpty()) {
                val cleanChatId = chatId.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
                val storagePath = "chats/$cleanChatId/img_${msgId}_${System.currentTimeMillis()}_$index.jpg"
                val success = SupabaseClient.storage.from("chat-media").upload(storagePath, bytes)
                if (success) {
                    SupabaseClient.storage.from("chat-media").publicUrl(storagePath)
                } else {
                    uriStr
                }
            } else {
                uriStr
            }
        }
        uploadedUrls.joinToString(",")
    }

    fun sendMessage(
        chatId: String,
        text: String,
        mediaType: MessageMediaType = MessageMediaType.NONE,
        mediaTitle: String = "",
        mediaSubtitle: String = "",
        mediaDrawableName: String = "",
        customReplyToId: String? = null,
        customReplyToSender: String? = null,
        customReplyToPreview: String? = null,
        isForwarded: Boolean = false
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && mediaType == MessageMediaType.NONE) return
        if (_activeChatId.value == null) {
            _activeChatId.value = chatId
        }
        clearChatDraft(chatId)

        val replyTarget = _replyingToMessage.value
        _replyingToMessage.value = null

        val now = System.currentTimeMillis()
        val timeFormatted = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
            .withZone(java.time.ZoneId.systemDefault())
            .format(java.time.Instant.ofEpochMilli(now))
        val msgId = java.util.UUID.randomUUID().toString()

        val previewType = when (mediaType) {
            MessageMediaType.VOICE_NOTE -> PreviewType.VOICE_NOTE
            MessageMediaType.IMAGE -> PreviewType.IMAGE
            MessageMediaType.FILE_PDF -> PreviewType.FILE_PDF
            MessageMediaType.FILE_FIG -> PreviewType.FILE_FIG
            MessageMediaType.MISSED_VIDEO_CALL -> PreviewType.MISSED_VIDEO_CALL
            MessageMediaType.NONE -> PreviewType.TEXT
        }

        val isStoryReply = customReplyToId?.startsWith("story_") == true
        val previewText = when {
            mediaType == MessageMediaType.VOICE_NOTE -> "Voice note ($mediaSubtitle)"
            mediaType == MessageMediaType.IMAGE -> "Image • ${trimmed.ifBlank { "Photo" }}"
            mediaType == MessageMediaType.FILE_PDF -> "File PDF $mediaSubtitle"
            mediaType == MessageMediaType.FILE_FIG -> "Fig $mediaSubtitle"
            mediaType == MessageMediaType.MISSED_VIDEO_CALL -> "Video call missed"
            isStoryReply -> "📸 Replied to story: $trimmed"
            else -> trimmed
        }

        viewModelScope.launch {
            val existingChat = repository.getChatById(chatId)
            val isGroupOrBot = existingChat?.let { it.isGroup || it.isAiBot } ?: false
            val matchedPeep = peeps.value.find { it.linkedChatId == chatId || it.id == chatId }
            val currentSenderId = SupabaseClient.auth.currentUserOrNull()?.id ?: EncryptedPrefs(getApplication()).get("current_uid")

            // Clean receiver username from chat handle or name (e.g. "mark_zuckerberg")
            val cleanReceiverHandle = (existingChat?.handle?.removePrefix("@") ?: existingChat?.name ?: chatId)
                .replace("@", "").trim().lowercase()
            val slugReceiverHandle = cleanReceiverHandle.replace(" ", "_")

            var receiverId = matchedPeep?.id
            var theirPublicKey = matchedPeep?.public_key.orEmpty()

            // Resolve receiver profile and public key from Supabase if not present or placeholder
            if (theirPublicKey.isBlank() || receiverId == null || receiverId.startsWith("peep_") || receiverId.startsWith("chat_")) {
                val remoteProfile = if (receiverId != null && !receiverId.startsWith("peep_") && !receiverId.startsWith("chat_")) {
                    SupabaseClient.fetchProfileById(receiverId)
                } else {
                    SupabaseClient.fetchProfileByUsername(cleanReceiverHandle)
                        ?: SupabaseClient.fetchProfileByUsername(slugReceiverHandle)
                        ?: if (slugReceiverHandle.contains("mark") || slugReceiverHandle.contains("zuck")) {
                            SupabaseClient.fetchProfileByUsername("mark_zuckerberg")
                        } else null
                }

                if (remoteProfile != null) {
                    receiverId = remoteProfile.id
                    theirPublicKey = remoteProfile.public_key.orEmpty()
                    if (matchedPeep != null) {
                        repository.insertPeep(matchedPeep.copy(id = remoteProfile.id, public_key = theirPublicKey))
                    }
                }
            }

            var myPrivateKey = EncryptedPrefs(getApplication()).getPrivateKey() ?: ""
            if (myPrivateKey.isBlank()) {
                val kp = E2EE.generateKeyPair()
                val pub = E2EE.publicKeyToString(kp.public)
                myPrivateKey = E2EE.privateKeyToString(kp.private)
                EncryptedPrefs(getApplication()).savePrivateKey(myPrivateKey)
                EncryptedPrefs(getApplication()).save("my_public_key", pub)
                val currentUid = SupabaseClient.auth.currentUserOrNull()?.id ?: EncryptedPrefs(getApplication()).get("current_uid")
                if (currentUid != null) {
                    val safeEmail = SupabaseClient.auth.currentUserOrNull()?.email ?: _userProfile.value.email.ifBlank { "user_${currentUid.replace("-", "")}@megachat.go" }
                    val safeName = _userProfile.value.fullName.ifBlank { _userProfile.value.name.ifBlank { safeEmail.substringBefore("@") } }
                    val firstName = safeName.substringBefore(" ").ifBlank { safeName }
                    val lastName = safeName.substringAfter(" ", "").ifBlank { "User" }
                    val username = _userProfile.value.handle.ifBlank { "@" + safeName.lowercase().replace(" ", "_") }
                    SupabaseClient.from("profiles").upsert(
                        mapOf(
                            "id" to currentUid,
                            "email" to safeEmail,
                            "full_name" to safeName,
                            "first_name" to firstName,
                            "last_name" to lastName,
                            "username" to username,
                            "dob" to "2000-01-01",
                            "public_key" to pub
                        )
                    )
                }
            }

            val isSelf = chatId.contains("self") || 
                         matchedPeep?.handle?.equals(_userProfile.value.handle, true) == true ||
                         matchedPeep?.name?.equals(_userProfile.value.name, true) == true

            if (!isGroupOrBot && theirPublicKey.isBlank() && !isSelf) {
                showToast("Receiver has no public key! Tell them to log in.")
                return@launch
            }

             // Send real text (not gibberish) to messages table with is_encrypted = false
            val isEncrypted = false

            val outgoing = ChatMessageEntity(
                id = msgId,
                chatId = chatId,
                senderName = _userProfile.value.name,
                sender_id = currentSenderId ?: _userProfile.value.handle,
                isFromMe = true,
                text = trimmed, // Real text sent inside chat
                mediaType = mediaType.name,
                mediaTitle = mediaTitle,
                mediaSubtitle = mediaSubtitle,
                mediaDrawableName = mediaDrawableName,
                replyToId = customReplyToId ?: replyTarget?.id,
                replyToSender = customReplyToSender ?: replyTarget?.senderName,
                replyToPreview = customReplyToPreview ?: replyTarget?.text?.take(60),
                timestampText = timeFormatted,
                createdAt = now,
                status = if (isStoryReply) MessageStatus.DELIVERED.name else MessageStatus.QUEUED.name,
                isEncrypted = isEncrypted,
                isEdited = false,
                isDeleted = false
            )
            repository.insertMessage(outgoing)

            // Update chat thread preview and sort order
            if (existingChat != null) {
                repository.updateChat(existingChat.copy(
                    lastMessagePreview = previewText,
                    previewType = previewType.name,
                    timestampText = timeFormatted,
                    sortOrder = now,
                    isLastFromMe = true,
                    lastMessageStatus = MessageStatus.SENT.name
                ))
            }
            
            // Sync to Supabase if recipient is a real user (not bot/group)
            if (receiverId != null && !isGroupOrBot) {
                var myId = SupabaseClient.auth.currentUserOrNull()?.id 
                    ?: EncryptedPrefs(getApplication()).get("current_uid")

                if (myId == null || !myId.contains("-")) {
                    val myClean = _userProfile.value.handle.replace("@", "").trim().lowercase()
                    val myProfile = SupabaseClient.fetchProfileByUsername(myClean)
                        ?: SupabaseClient.fetchProfileByUsername("tebogo_seroke")
                    if (myProfile != null) {
                        myId = myProfile.id
                        EncryptedPrefs(getApplication()).save("current_uid", myProfile.id)
                    } else {
                        myId = myId ?: _userProfile.value.handle
                    }
                }

                val isoCreated = try {
                    java.time.Instant.ofEpochMilli(now).toString()
                } catch (_: Exception) {
                    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                    sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                    sdf.format(Date(now))
                }

                // Determine whether the receiver is online right now
                val receiverProfile = SupabaseClient.fetchProfileById(receiverId)
                val isReceiverOnline = receiverProfile?.is_online == true
                val initialStatus = if (isReceiverOnline) MessageStatus.DELIVERED.name else MessageStatus.SENT.name

                val remoteMsg = mutableMapOf<String, Any?>(
                    "id" to msgId,
                    "sender_id" to myId,
                    "receiver_id" to receiverId,
                    "content" to trimmed, // Real text sent inside chat, NOT gibberish
                    "is_encrypted" to false,
                    "is_read" to false,
                    "share_link_id" to java.util.UUID.randomUUID().toString(),
                    "created_at" to isoCreated
                )
                if (isReceiverOnline) {
                    remoteMsg["delivered_at"] = isoCreated
                }
                var finalMediaUrl = mediaDrawableName
                if (mediaType == MessageMediaType.IMAGE && mediaDrawableName.isNotBlank()) {
                    finalMediaUrl = uploadLocalImagesToSupabase(getApplication(), chatId, msgId, mediaDrawableName)
                }
                if (mediaType != MessageMediaType.NONE) {
                    remoteMsg["media_type"] = mediaType.name
                    remoteMsg["media_title"] = mediaTitle
                    remoteMsg["media_subtitle"] = mediaSubtitle
                    remoteMsg["media_url"] = finalMediaUrl
                }
                val success = SupabaseClient.from("messages").insert(remoteMsg)
                if (success) {
                    Log.d("MEGA_MESSAGES", "Saved real text message to Supabase public.messages ✅: ${trimmed.take(25)}...")
                    repository.insertMessage(outgoing.copy(status = initialStatus, mediaDrawableName = finalMediaUrl))
                } else {
                    Log.w("MEGA_MESSAGES", "Could not send to Supabase, buffered in Room for auto-sync")
                    repository.insertMessage(outgoing.copy(status = MessageStatus.SENT.name, mediaDrawableName = finalMediaUrl))
                }
            } else {
                repository.insertMessage(outgoing.copy(status = MessageStatus.SENT.name))
            }

            // Increment Data Saver stats if sending media
            if (mediaType != MessageMediaType.NONE && _userProfile.value.isDataSaverEnabled) {
                _userProfile.update { it.copy(dataSavedMb = it.dataSavedMb + 1.4f) }
            }

            val currentMaxSortOrder = mainChats.value.maxOfOrNull { it.sortOrder } ?: 0L
            val outgoingSortOrder = maxOf(now, currentMaxSortOrder + 1L)

            val groupFormattedPreview = if (existingChat?.isGroup == true) "You: $previewText" else previewText
            val receiverOnlineNow = receiverId?.let { SupabaseClient.fetchProfileById(it)?.is_online == true } ?: false
            val threadStatus = if (receiverOnlineNow) MessageStatus.DELIVERED.name else MessageStatus.SENT.name

            val chat = if (existingChat != null) {
                val updatedChat = existingChat.copy(
                    lastMessagePreview = groupFormattedPreview,
                    previewType = previewType.name,
                    previewMeta = mediaSubtitle,
                    timestampText = timeFormatted,
                    sortOrder = outgoingSortOrder,
                    unreadCount = 0,
                    isLastFromMe = true,
                    lastMessageStatus = threadStatus,
                    isRequest = false,
                    isBlocked = false
                )
                repository.updateChat(updatedChat)
                updatedChat
            } else {
                val matchedPeep = peeps.value.find { it.linkedChatId == chatId || it.id == chatId }
                val fallbackName = matchedPeep?.name ?: chatId.removePrefix("chat_").replaceFirstChar { it.uppercaseChar() }
                val fallbackHandle = matchedPeep?.handle ?: "@${fallbackName.lowercase().replace(" ", "_")}"
                val newChat = ChatThreadEntity(
                    id = chatId,
                    name = fallbackName,
                    handle = fallbackHandle,
                    avatarResName = matchedPeep?.avatarResName ?: "",
                    isGroup = false,
                    isOnline = matchedPeep?.isOnline ?: true,
                    hasStory = matchedPeep?.hasStory ?: false,
                    lastSeenText = "",
                    lastMessagePreview = previewText,
                    previewType = previewType.name,
                    previewMeta = mediaSubtitle,
                    timestampText = timeFormatted,
                    sortOrder = outgoingSortOrder,
                    unreadCount = 0,
                    isLastFromMe = true,
                    lastMessageStatus = MessageStatus.SENT.name,
                    isRequest = false,
                    isBlocked = false
                )
                repository.insertChat(newChat)
                newChat
            }

            // Simulate realtime WebSocket status progression: SENT -> DELIVERED -> READ
            delay(450)
            repository.updateMessageStatus(msgId, MessageStatus.DELIVERED.name)
            repository.getChatById(chatId)?.let {
                repository.updateChat(it.copy(lastMessageStatus = MessageStatus.DELIVERED.name))
            }

            delay(550)
            repository.updateMessageStatus(msgId, MessageStatus.READ.name)
            repository.getChatById(chatId)?.let {
                repository.updateChat(it.copy(lastMessageStatus = MessageStatus.READ.name))
            }

            // If this is the MegaAI Copilot chat OR user explicitly tagged @ai, call Gemini API!
            if (chat.isAiBot || trimmed.startsWith("@ai", ignoreCase = true)) {
                val useHighThinking = _highThinkingEnabled.value
                _typingByChat.update {
                    it + (chatId to if (useHighThinking) "MegaAI is deep thinking (Gemini 3.1 Pro)..." else "MegaAI is thinking...")
                }

                // Save user prompt to Supabase AI chat table
                SupabaseClient.saveAiChatMessage(
                    chatId = chatId,
                    messageText = trimmed,
                    role = "USER"
                )

                val allMessages = repository.getMessagesSync(chatId)
                val historyPairs = allMessages.map { it.isFromMe to it.text }
                val (aiReplyText, modelBadge) = GeminiClient.generateMultiTurnChatReply(
                    history = historyPairs,
                    enableHighThinking = useHighThinking
                )

                // Save AI response to Supabase AI chat table
                SupabaseClient.saveAiChatMessage(
                    chatId = chatId,
                    messageText = aiReplyText,
                    role = "AI",
                    modelBadge = modelBadge
                )

                _typingByChat.update { it - chatId }

                val replyNow = maxOf(
                    System.currentTimeMillis(),
                    (mainChats.value.maxOfOrNull { it.sortOrder } ?: outgoingSortOrder) + 1L
                )
                val replyTime = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                    .withZone(java.time.ZoneId.systemDefault())
                    .format(java.time.Instant.ofEpochMilli(replyNow))
                val aiMsg = ChatMessageEntity(
                    id = "msg_ai_$replyNow",
                    chatId = chatId,
                    senderName = if (chat.isAiBot) chat.name else "MegaAI Copilot ✨",
                    isFromMe = false,
                    text = aiReplyText,
                    timestampText = replyTime,
                    createdAt = replyNow,
                    status = MessageStatus.READ.name,
                    aiModelBadge = modelBadge
                )
                repository.insertMessage(aiMsg)
                val aiPreviewLine = aiReplyText.lineSequence().firstOrNull()?.take(65) ?: aiReplyText.take(65)
                repository.getChatById(chatId)?.let { latestChat ->
                    repository.updateChat(
                        latestChat.copy(
                            lastMessagePreview = aiPreviewLine,
                            previewType = PreviewType.TEXT.name,
                            timestampText = replyTime,
                            sortOrder = replyNow,
                            isLastFromMe = false,
                            isRequest = false
                        )
                    )
                }
                MegaNotificationHelper.postSampleNotification(
                    context = getApplication(),
                    senderName = aiMsg.senderName,
                    messageText = aiPreviewLine,
                    highPriority = _userProfile.value.messagesNotifications.highPriorityNotifications,
                    notificationId = chatId.hashCode(),
                    chatId = chatId,
                    categoryLabel = "New Message • now",
                    showInAppHeadsUp = true
                )
                _smartReplies.value = GeminiClient.generateFastSmartReplies(aiReplyText)
            } else {
                // Real messages from users and Supabase only — no automated simulated canned replies
            }
        }
    }

    private fun buildContextualContactReply(contactName: String, userText: String, mediaType: MessageMediaType): String {
        return when (mediaType) {
            MessageMediaType.VOICE_NOTE -> "Heard your voice note loud and clear! Crystal audio quality 🎧💜"
            MessageMediaType.IMAGE -> "Image • Looks great! Love the colors 🔥🇧🇼"
            MessageMediaType.FILE_PDF -> "Got the PDF! Reviewing it now 📄👍"
            MessageMediaType.FILE_FIG -> "Opened the Figma file — those 16px rounded cards & purple tokens look super sleek 🎨✨"
            else -> {
                val lower = userText.lowercase()
                when {
                    lower.contains("dumela") || lower.contains("hello") || lower.contains("hi") ->
                        "Hey there! Hope your day in Gaborone is going great 🇧🇼💜"
                    lower.contains("braai") || lower.contains("weekend") ->
                        "Count me in for the weekend! Let's coordinate in the group 🔥"
                    lower.contains("pula") ->
                        "Pula! 🇧🇼🌧️ MegaChat Go is flying!"
                    else ->
                        "Got your message! 💜"
                }
            }
        }
    }

    fun reactToMessage(messageId: String, emoji: String) {
        viewModelScope.launch {
            repository.updateMessageReaction(messageId, emoji)
            val original = repository.getMessageById(messageId)
            if (original != null) {
                val remoteUpdate = mapOf("reaction_emoji" to emoji)
                SupabaseClient.from("messages").update(remoteUpdate) {
                    filter { eq("id", messageId) }
                }
            }
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            val original = repository.getMessageById(messageId)
            repository.markMessageDeleted(messageId, "🚫 You deleted this message")
            if (original != null) {
                repository.getChatById(original.chatId)?.let { chat ->
                    repository.insertChat(chat.copy(lastMessagePreview = "🚫 You deleted this message"))
                }
            }
            val remoteUpdate = mapOf(
                "is_deleted" to true,
                "content" to "🚫 This message was deleted"
            )
            SupabaseClient.from("messages").update(remoteUpdate) {
                filter { eq("id", messageId) }
            }
            showToast("Message deleted")
        }
    }

    fun clearChatMessages(chatId: String) {
        viewModelScope.launch {
            repository.clearChatMessages(chatId)
            repository.getChatById(chatId)?.let { chat ->
                repository.insertChat(chat.copy(lastMessagePreview = "", unreadCount = 0))
            }
            showToast("Chat cleared")
        }
    }

    fun observeMessagesForChat(chatId: String): Flow<List<ChatMessageEntity>> = repository.observeMessages(chatId)

    fun followVerifiedUser(authorHandle: String, authorName: String) {
        viewModelScope.launch {
            val cleanHandle = if (authorHandle.startsWith("@")) authorHandle else "@$authorHandle"
            val matchedPeep = peeps.value.find { it.handle.equals(cleanHandle, ignoreCase = true) || it.name.equals(authorName, ignoreCase = true) }
            if (matchedPeep != null) {
                repository.updatePeep(matchedPeep.copy(isAdded = true, isRequested = false))
            }
            val currentUserId = SupabaseClient.auth.currentUserOrNull()?.id
            val targetUserId = matchedPeep?.id
            
            if (!currentUserId.isNullOrBlank() && !targetUserId.isNullOrBlank()) {
                try {
                    SupabaseClient.from("follows").insert(
                        mapOf(
                            "follower_id" to currentUserId,
                            "following_id" to targetUserId
                        )
                    )
                } catch (e: Exception) {
                    Log.e("MegaViewModel", "Failed to insert follow to supabase: ${e.message}")
                }
            } else {
                Log.e("MegaViewModel", "Cannot follow: Missing or blank IDs (Current: '$currentUserId', Target: '$targetUserId')")
            }
            showToast("Following $authorName")
        }
    }

    suspend fun getFollowersCount(userId: String): Long {
        if (userId.isBlank()) return 0L
        val cached = FollowCache.get(getApplication(), userId)
        val initial = cached?.followers ?: 0L
        return try {
            val remote = SupabaseClient.from("follows").count {
                filter { eq("following_id", userId) }
            }
            FollowCache.set(getApplication(), userId, remote, cached?.following ?: 0L)
            remote
        } catch (e: Exception) {
            initial
        }
    }

    suspend fun getFollowingCount(userId: String): Long {
        if (userId.isBlank()) return 0L
        val cached = FollowCache.get(getApplication(), userId)
        val initial = cached?.following ?: 0L
        return try {
            val remote = SupabaseClient.from("follows").count {
                filter { eq("follower_id", userId) }
            }
            FollowCache.set(getApplication(), userId, cached?.followers ?: 0L, remote)
            remote
        } catch (e: Exception) {
            initial
        }
    }

    fun editMessage(messageId: String, newText: String) {
        val cleaned = newText.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            val original = repository.getMessageById(messageId) ?: return@launch
            val chatId = original.chatId
            
            val matchedPeep = peeps.value.find { it.linkedChatId == chatId || it.id == chatId }
            val theirPublicKey = matchedPeep?.public_key ?: ""
            val myPrivateKey = EncryptedPrefs(getApplication()).getPrivateKey() ?: ""
            val isGroupOrBot = repository.getChatById(chatId)?.let { it.isGroup || it.isAiBot } ?: false

            val finalMessageText = if (cleaned.isNotEmpty() && theirPublicKey.isNotBlank() && myPrivateKey.isNotBlank() && !isGroupOrBot) {
                E2EE.encryptMessage(cleaned, myPrivateKey, theirPublicKey)
            } else {
                cleaned
            }
            repository.updateMessageText(messageId, finalMessageText)
            
            // Sync edit to Supabase
            if (matchedPeep != null && !isGroupOrBot) {
                val nowIso = try {
                    java.time.Instant.now().toString()
                } catch (_: Exception) {
                    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                    sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                    sdf.format(Date())
                }
                val remoteUpdate = mapOf(
                    "content" to finalMessageText,
                    "is_encrypted" to (finalMessageText != cleaned),
                    "is_edited" to true,
                    "updated_at" to nowIso
                )
                SupabaseClient.from("messages").update(remoteUpdate) {
                    filter { eq("id", messageId) }
                }
            }
        }
    }

    fun forwardMessage(message: ChatMessageEntity, targetChatId: String) {
        viewModelScope.launch {
            sendMessage(
                chatId = targetChatId,
                text = message.text.removePrefix("↪ Forwarded: "),
                mediaType = runCatching { MessageMediaType.valueOf(message.mediaType) }.getOrDefault(MessageMediaType.NONE),
                mediaTitle = message.mediaTitle,
                mediaSubtitle = message.mediaSubtitle,
                mediaDrawableName = message.mediaDrawableName,
                isForwarded = true
            )
            val targetChat = repository.getChatById(targetChatId)
            showToast("Forwarded to ${targetChat?.name ?: "Chat"} ✨")
        }
    }


    fun summarizeActiveChatWithGemini() {
        val chatId = _activeChatId.value ?: return
        viewModelScope.launch {
            val msgs = repository.getMessagesSync(chatId)
            if (msgs.isEmpty()) {
                showToast("No messages to summarize yet")
                return@launch
            }
            _aiSummaryDialogText.value = "⏳ MegaAI (${if (_highThinkingEnabled.value) "gemini-3.1-pro-preview • High Thinking" else "gemini-3.5-flash"}) is analyzing ${msgs.size} messages..."
            val transcript = msgs.takeLast(15).joinToString("\n") { "${it.senderName}: ${it.text}" }
            val prompt = "Summarize this MegaChat Go conversation in 3 concise bullet points and provide a 1-line Setswana greeting/takeaway at the end:\n$transcript"
            val result = GeminiClient.analyzeOrTranslateText(
                prompt = prompt,
                useHighThinking = _highThinkingEnabled.value
            )
            _aiSummaryDialogText.value = result
        }
    }

    fun dismissAiSummaryDialog() {
        _aiSummaryDialogText.value = null
    }

    fun translatePostWithGemini(post: UpdatePostEntity) {
        viewModelScope.launch {
            val prompt = "Provide a short Setswana translation and cultural highlight for this MegaChat Go post: \"${post.contentText}\""
            val aiText = GeminiClient.analyzeOrTranslateText(prompt, useHighThinking = false)
            repository.updatePost(post.copy(aiSummaryOrTranslation = aiText))
        }
    }

    fun createNewChatOrGroup(name: String, handleOrMembers: String, isGroup: Boolean, customAvatarUri: String? = null, groupAbout: String = "") {
        if (name.isBlank()) return
        val now = System.currentTimeMillis()
        val id = if (isGroup) "group_$now" else "chat_$now"
        val initials = name.split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .take(2)
            .ifBlank { "MC" }

        val memberCount = handleOrMembers.split(",").filter { it.isNotBlank() }.size + 1
        val newThread = ChatThreadEntity(
            id = id,
            name = name.trim(),
            handle = handleOrMembers.ifBlank { "@${name.lowercase().replace(" ", "_")}" },
            avatarResName = customAvatarUri?.ifBlank { null } ?: if (isGroup) "GROUP" else initials,
            isGroup = isGroup,
            groupMemberInitials = if (isGroup) {
                handleOrMembers.split(",")
                    .filter { it.isNotBlank() }
                    .take(4)
                    .map { it.removePrefix("@").take(2).uppercase() }
                    .joinToString(",")
            } else "",
            isOnline = false,
            hasStory = false,
            lastSeenText = if (isGroup) "${memberCount - 1} Online • Group" else "Online",
            lastMessagePreview = if (isGroup) "Group created • Say Dumela! 🇧🇼" else "Tap to start chatting 💜",
            previewType = PreviewType.TEXT.name,
            timestampText = "Just now",
            sortOrder = now,
            unreadCount = 0,
            groupAbout = groupAbout.trim()
        )
        viewModelScope.launch {
            repository.insertChat(newThread)
            repository.insertMessages(buildExactUploadedChatRoomMessages(id, name.trim(), now - 600_000L))
            openChatRoom(id)
        }
    }

    fun acceptMessageRequest(chatId: String) {
        viewModelScope.launch {
            repository.acceptRequest(chatId)
            showToast("Message request accepted! Moved to Chats 💜")
        }
    }

    fun declineOrDeleteChat(chatId: String) {
        viewModelScope.launch {
            repository.deleteChat(chatId)
            if (_activeChatId.value == chatId) {
                _activeChatId.value = null
            }
            showToast("Conversation removed")
        }
    }

    fun blockChatUser(chatId: String) {
        viewModelScope.launch {
            val chat = repository.getChatById(chatId) ?: return@launch
            repository.updateChat(chat.copy(isBlocked = true))
            showToast("Blocked 🚫 ${chat.name}. Unblock a peep to continue...")
        }
    }

    fun unblockChatUser(chatId: String) {
        viewModelScope.launch {
            val chat = repository.getChatById(chatId) ?: return@launch
            repository.updateChat(chat.copy(isBlocked = false))
            showToast("Unblocked ${chat.name} 💜")
        }
    }

    fun leaveAndDeleteGroup(chatId: String) {
        viewModelScope.launch {
            val chat = repository.getChatById(chatId)
            repository.deleteChat(chatId)
            if (_activeChatId.value == chatId) {
                _activeChatId.value = null
            }
            showToast("You left and deleted ${chat?.name ?: "group"} 👋")
        }
    }

    fun muteGroupNotifications(chatId: String, durationText: String) {
        viewModelScope.launch {
            val chat = repository.getChatById(chatId) ?: return@launch
            repository.updateChat(chat.copy(isMuted = true))
            showToast("Muted notifications for $durationText 🔇")
        }
    }

    fun togglePinChat(chatId: String) {
        viewModelScope.launch {
            val chat = repository.getChatById(chatId) ?: return@launch
            val nextPinned = !chat.isPinned
            repository.updateChat(chat.copy(isPinned = nextPinned))
            showToast(if (nextPinned) "Chat pinned to top 📌" else "Chat unpinned")
        }
    }

    fun unmuteGroupNotifications(chatId: String) {
        viewModelScope.launch {
            val chat = repository.getChatById(chatId) ?: return@launch
            repository.updateChat(chat.copy(isMuted = false))
            showToast("Unmuted notifications 🔔")
        }
    }

    fun addMembersToGroup(chatId: String, addedInitials: String) {
        viewModelScope.launch {
            val chat = repository.getChatById(chatId) ?: return@launch
            val updatedInitials = if (chat.groupMemberInitials.isBlank()) addedInitials else "${chat.groupMemberInitials},$addedInitials"
            val totalMembers = updatedInitials.split(',').filter { it.isNotBlank() }.size + 1
            repository.updateChat(chat.copy(groupMemberInitials = updatedInitials, lastSeenText = "$totalMembers members"))
            sendMessage(chatId = chatId, text = "Added new members to the group 👥")
            showToast("Added members to ${chat.name} 👥")
        }
    }

    fun sendSystemMessage(chatId: String, text: String) {
        viewModelScope.launch {
            sendMessage(chatId = chatId, text = text)
        }
    }

    fun reportChatUser(chatId: String, reason: String) {
        viewModelScope.launch {
            repository.getChatById(chatId)
            showToast("Report has been sent at Lyno for review")
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            repository.markAllChatsRead()
            showToast("All chats marked as read ✓✓")
        }
    }

    // Stories
    fun openStory(story: StoryEntity) {
        _activeStory.value = story
        viewModelScope.launch(Dispatchers.IO) {
            repository.markStoryViewed(story.id)
            runCatching {
                val myId = ensureAndGetUserId()
                SupabaseClient.from("story_views").upsert(
                    mapOf("story_id" to story.id, "viewer_id" to myId)
                )
            }
        }
    }

    fun closeStory() {
        _activeStory.value = null
    }

    fun openStoryById(storyId: String) {
        viewModelScope.launch {
            val story = repository.getStoryById(storyId)
            if (story != null) {
                openStory(story)
            } else {
                showToast("Story not found or expired 🗑️")
            }
        }
    }

    fun likeActiveStory() {
        val current = _activeStory.value ?: return
        val updated = current.copy(likesCount = current.likesCount + 1, isLiked = true)
        _activeStory.value = updated
        viewModelScope.launch(Dispatchers.IO) {
            repository.likeStory(current.id)
            runCatching {
                val myId = ensureAndGetUserId()
                SupabaseClient.from("story_likes").upsert(
                    mapOf("story_id" to current.id, "user_id" to myId)
                )
            }
        }
    }

    fun addNewStory(
        caption: String,
        location: String,
        customImageResOrUri: String = "",
        audience: AudiencePrivacyOption = AudiencePrivacyOption.PUBLIC,
        mentionedPeepIds: List<String> = emptyList(),
        filterName: String = "Normal",
        drawingData: String = "",
        stickersData: String = "",
        mentionsData: String = ""
    ) {
        if (caption.isBlank() && customImageResOrUri.isBlank() && drawingData.isBlank() && stickersData.isBlank() && mentionsData.isBlank()) return
        val now = System.currentTimeMillis()
        val profile = _userProfile.value
        val story = StoryEntity(
            id = "story_$now",
            userName = "You (${profile.name.substringBefore(" ")})",
            userHandle = profile.handle,
            avatarResName = profile.effectiveUploadedAvatar(),
            storyImageResName = customImageResOrUri,
            caption = caption.trim(),
            locationTag = location.ifBlank { "Gaborone, Botswana 🇧🇼" },
            timeAgo = "Just now",
            isOnline = false,
            isViewed = false,
            likesCount = 0,
            isLiked = false,
            isVerified = profile.isVerified,
            filterName = filterName.ifBlank { "Normal" },
            drawingData = drawingData,
            stickersData = stickersData,
            mentionsData = mentionsData
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertStory(story)
            
            // Sync to Supabase stories
            runCatching {
                val myId = ensureAndGetUserId()
                val storyShareLinkId = java.util.UUID.randomUUID().toString()
                SupabaseClient.from("stories").insert(
                    mapOf(
                        "id" to story.id,
                        "user_id" to myId,
                        "content" to caption.trim(),
                        "media_url" to customImageResOrUri,
                        "caption" to caption.trim(),
                        "filter_name" to filterName.ifBlank { "Normal" },
                        "drawing_data" to drawingData,
                        "stickers_data" to stickersData,
                        "share_link_id" to storyShareLinkId
                    )
                )
                // Parse mentions and push to story_mentions
                val mentionRegex = Regex("""@(\w+)""")
                val rawMatches = mentionRegex.findAll(caption + " " + mentionsData).map { it.groupValues[1] }.toList()
                for (uname in rawMatches) {
                    val remoteProfile = SupabaseClient.fetchProfileByUsername(uname)
                    val mentionedUid = remoteProfile?.id ?: peeps.value.find { it.handle.removePrefix("@").equals(uname, true) }?.id
                    if (mentionedUid != null) {
                        SupabaseClient.from("story_mentions").insert(
                            mapOf("story_id" to story.id, "mentioned_user_id" to mentionedUid)
                        )
                    }
                }
            }

            // Send notifications to mentioned peeps
            if (mentionedPeepIds.isNotEmpty()) {
                val generatedNotifs = mentionedPeepIds.mapNotNull { peepId ->
                    val peep = peeps.value.find { it.id == peepId }
                    if (peep != null) {
                        ActivityNotificationItem(
                            id = "notif_story_mention_${now}_${peepId}",
                            type = ActivityNotificationType.STORY_MENTION,
                            postId = story.id, // Reuse postId for storyId
                            actorName = profile.name,
                            actorHandle = profile.handle,
                            actorAvatarResName = profile.effectiveUploadedAvatar(),
                            titleText = "Story Mention",
                            previewText = "@${profile.handle} mentioned you on their story 💜",
                            postImageResName = story.storyImageResName,
                            timeAgo = "Just now",
                            isRead = false,
                            recipientHandle = peep.handle,
                            excludedActorHandle = profile.handle,
                            isVerified = profile.isVerified
                        )
                    } else null
                }
                if (generatedNotifs.isNotEmpty()) {
                    _activityNotifications.update { generatedNotifs + it }
                }
            }
            
            showToast("24h Story published! 💜")
        }
    }

    fun deleteStory(storyId: String) {
        if (_activeStory.value?.id == storyId) {
            _activeStory.value = null
        }
        viewModelScope.launch {
            repository.deleteStory(storyId)
            showToast("Story deleted 🗑️")
        }
    }

    // Channels
    fun toggleChannelSubscription(channel: ChannelEntity) {
        viewModelScope.launch {
            val nextSub = !channel.isSubscribed
            val delta = if (nextSub) 1 else -1
            repository.updateChannel(
                channel.copy(
                    isSubscribed = nextSub,
                    subscribersCount = (channel.subscribersCount + delta).coerceAtLeast(0)
                )
            )
            showToast(if (nextSub) "Joined ${channel.name} 🔔" else "Left ${channel.name}")
        }
    }

    suspend fun verifyAndExtractMentions(text: String): Pair<Boolean, List<String>> = withContext(Dispatchers.IO) {
        val mentionRegex = Regex("""@(\w+)""")
        val rawMatches = mentionRegex.findAll(text).map { it.groupValues[1] }.distinct().toList()
        if (rawMatches.isEmpty()) return@withContext Pair(true, emptyList())

        val matchedUserIds = mutableListOf<String>()
        val currentPeeps = peeps.value
        for (uname in rawMatches) {
            val localPeep = currentPeeps.find {
                it.handle.removePrefix("@").equals(uname, ignoreCase = true) ||
                it.name.replace(" ", "").equals(uname, ignoreCase = true) ||
                it.id == uname
            }
            val uid = localPeep?.id ?: SupabaseClient.fetchProfileByUsername(uname)?.id
            if (uid.isNullOrBlank()) {
                Log.w("MegaViewModel", "Mention check failed for handle: @$uname")
                return@withContext Pair(false, emptyList())
            }
            matchedUserIds.add(uid)
        }
        return@withContext Pair(true, matchedUserIds)
    }

    fun createWaveWithMedia(
        context: Context,
        name: String,
        category: String,
        description: String,
        imageResName: String = "",
        onResult: (success: Boolean, errorMessage: String?) -> Unit
    ) {
        if (name.isBlank()) {
            onResult(false, "Wave name cannot be empty")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val mentionCheck = verifyAndExtractMentions("$name $description")
            if (!mentionCheck.first) {
                withContext(Dispatchers.Main) {
                    onResult(false, "No matching username")
                }
                return@launch
            }

            var finalMediaUrl = imageResName
            if (imageResName.startsWith("content://") || imageResName.startsWith("file://")) {
                runCatching {
                    val uri = Uri.parse(imageResName)
                    val path = "wave_avatars/${java.util.UUID.randomUUID()}.jpg"
                    val uploadedUrl = SupabaseClient.uploadMediaUriToBucket(context, uri, "wave-media", path)
                    if (!uploadedUrl.isNullOrBlank()) {
                        finalMediaUrl = uploadedUrl
                    }
                }
            }

            val channelId = "chan_${System.currentTimeMillis()}"
            val channel = ChannelEntity(
                id = channelId,
                name = name.trim(),
                category = category.ifBlank { "Community" },
                description = description.ifBlank { "Official broadcast wave on MegaChat Go." },
                subscribersCount = 1,
                isVerified = false,
                isSubscribed = true,
                latestPostText = "🎉 Wave created! Welcome to ${name.trim()} 🇧🇼",
                latestPostTime = "Just now",
                badgeEmoji = "🌊",
                imageResName = finalMediaUrl
            )

            repository.insertChannel(channel)
            markWaveAsOwned(channelId)

            runCatching {
                val myId = ensureAndGetUserId()
                val waveShareLinkId = java.util.UUID.randomUUID().toString()
                val profile = _userProfile.value

                SupabaseClient.from("profiles_waves").insert(
                    mapOf(
                        "wave_id" to channelId,
                        "wave_name" to name.trim(),
                        "wave_info" to description.trim(),
                        "wave_category" to category.ifBlank { "Community" },
                        "wave_url" to finalMediaUrl,
                        "admin_id" to myId,
                        "admin_full_name" to profile.fullName,
                        "admin_username" to profile.handle,
                        "admin_display_name" to profile.name,
                        "admin_avatar_url" to profile.effectiveUploadedAvatar(),
                        "admin_is_verified" to (profile.isVerified || profile.hasPurchasedVerifiedBadge),
                        "share_link_id" to waveShareLinkId,
                        "share_link" to "megachat.go/wave/$waveShareLinkId",
                        "is_public" to true,
                        "is_verified" to false,
                        "subscribers_count" to 1,
                        "posts_count" to 0,
                        "original_wave_id" to "",
                        "last_post_content" to "Wave created",
                        "last_post_at" to java.time.Instant.now().toString(),
                        "last_post_by_id" to myId,
                        "created_at" to java.time.Instant.now().toString(),
                        "updated_at" to java.time.Instant.now().toString()
                    )
                )

                for (uid in mentionCheck.second) {
                    SupabaseClient.from("wave_mentions").insert(
                        mapOf("wave_id" to channelId, "mentioned_user_id" to uid)
                    )
                }
            }

            showToast("Wave \"${name.trim()}\" is now live! 🌊")
            withContext(Dispatchers.Main) {
                onResult(true, null)
            }
        }
    }

    suspend fun uploadWaveMediaPhotos(context: Context, imageUris: List<String>): List<String> = withContext(Dispatchers.IO) {
        imageUris.map { rawUri ->
            if (rawUri.startsWith("content://") || rawUri.startsWith("file://")) {
                runCatching {
                    val uri = Uri.parse(rawUri)
                    val path = "wave_posts/${java.util.UUID.randomUUID()}.jpg"
                    SupabaseClient.uploadMediaUriToBucket(context, uri, "wave-media", path)
                }.getOrNull() ?: rawUri
            } else {
                rawUri
            }
        }
    }

    fun createChannel(name: String, category: String, description: String, imageResName: String = "", customId: String = "") {
        if (name.isBlank()) return
        val channelId = customId.ifBlank { "chan_${System.currentTimeMillis()}" }
        val channel = ChannelEntity(
            id = channelId,
            name = name.trim(),
            category = category.ifBlank { "Community" },
            description = description.ifBlank { "Official Botswana broadcast wave on MegaChat Go." },
            subscribersCount = 1,
            isVerified = false,
            isSubscribed = true,
            latestPostText = "🎉 Wave created! Welcome to ${name.trim()} 🇧🇼",
            latestPostTime = "Just now",
            badgeEmoji = "🌊",
            imageResName = imageResName
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertChannel(channel)
            markWaveAsOwned(channelId)

            // Sync to Supabase waves table
            runCatching {
                val myId = ensureAndGetUserId()
                val waveShareLinkId = java.util.UUID.randomUUID().toString()

                SupabaseClient.from("profiles_waves").insert(
                    mapOf(
                        "wave_id" to channelId,
                        "wave_name" to name.trim(),
                        "wave_info" to description.ifBlank { "Official Botswana broadcast wave on MegaChat Go." },
                        "wave_category" to category.ifBlank { "Community" },
                        "wave_url" to imageResName,
                        "admin_id" to myId,
                        "admin_full_name" to _userProfile.value.fullName,
                        "admin_username" to _userProfile.value.handle,
                        "share_link_id" to waveShareLinkId,
                        "is_public" to true,
                        "is_verified" to false,
                        "created_at" to java.time.Instant.now().toString(),
                        "updated_at" to java.time.Instant.now().toString()
                    )
                )
                // Parse mentions and push to wave_mentions
                val mentionRegex = Regex("""@(\w+)""")
                val rawMatches = mentionRegex.findAll(name + " " + description).map { it.groupValues[1] }.toList()
                for (uname in rawMatches) {
                    val remoteProfile = SupabaseClient.fetchProfileByUsername(uname)
                    val mentionedUid = remoteProfile?.id ?: peeps.value.find { it.handle.removePrefix("@").equals(uname, true) }?.id
                    if (mentionedUid != null) {
                        SupabaseClient.from("wave_mentions").insert(
                            mapOf("wave_id" to channelId, "mentioned_user_id" to mentionedUid)
                        )
                    }
                }
            }

            showToast("Wave \"${name.trim()}\" is now live! 🌊")
        }
    }

    fun updateWaveDetails(
        context: Context,
        channelId: String,
        newName: String,
        newCategory: String,
        newDescription: String,
        newImageUri: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            var finalMediaUrl = newImageUri
            if (newImageUri.startsWith("content://") || newImageUri.startsWith("file://")) {
                runCatching {
                    val uri = Uri.parse(newImageUri)
                    val path = "wave_avatars/${java.util.UUID.randomUUID()}.jpg"
                    val uploadedUrl = SupabaseClient.uploadMediaUriToBucket(context, uri, "wave-media", path)
                    if (!uploadedUrl.isNullOrBlank()) {
                        finalMediaUrl = uploadedUrl
                    }
                }
            }

            val existing = channels.value.find { it.id == channelId }
            val updated = (existing ?: ChannelEntity(
                id = channelId,
                name = newName.trim(),
                category = newCategory,
                description = newDescription.trim(),
                subscribersCount = 1,
                isVerified = false,
                isSubscribed = true,
                latestPostText = "Wave details updated ✨",
                latestPostTime = "Just now",
                badgeEmoji = "🌊",
                imageResName = finalMediaUrl
            )).copy(
                name = newName.trim(),
                category = newCategory,
                description = newDescription.trim(),
                imageResName = finalMediaUrl
            )

            repository.insertChannel(updated)

            runCatching {
                SupabaseClient.from("waves").update(
                    mapOf(
                        "name" to newName.trim(),
                        "category" to newCategory,
                        "description" to newDescription.trim(),
                        "media_url" to finalMediaUrl
                    )
                ) {
                    filter { eq("id", channelId) }
                }
            }

            showToast("Wave details saved! ✨")
        }
    }

    fun deleteChannel(channel: ChannelEntity, reason: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteChannel(channel.id)
            runCatching {
                SupabaseClient.from("waves").delete {
                    filter { eq("id", channel.id) }
                }
            }
            showToast("Wave \"${channel.name}\" deleted 🗑️")
        }
    }

    fun recordWaveView(waveId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val myId = ensureAndGetUserId()
                SupabaseClient.from("wave_views").upsert(
                    mapOf("wave_id" to waveId, "viewer_id" to myId)
                )
            }
        }
    }

    fun likeWave(waveId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val myId = ensureAndGetUserId()
                SupabaseClient.from("wave_likes").upsert(
                    mapOf("wave_id" to waveId, "user_id" to myId)
                )
            }
        }
    }

    private var presenceHeartbeatJob: Job? = null

    fun startPresenceTracking() {
        setUserOnline()
        presenceHeartbeatJob?.cancel()
        presenceHeartbeatJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(30_000L) // 30s heartbeat
                setUserOnline()
            }
        }
    }

    fun setUserOnline() {
        viewModelScope.launch(Dispatchers.IO) {
            val myId = SupabaseClient.auth.currentUserOrNull()?.id
                ?: EncryptedPrefs(getApplication()).get("current_uid")
                ?: return@launch
            val nowIso = try {
                java.time.Instant.now().toString()
            } catch (_: Exception) {
                val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                sdf.format(Date())
            }
            SupabaseClient.from("profiles").update(
                mapOf(
                    "is_online" to true,
                    "last_seen" to nowIso,
                    "last_seen_text" to "Online"
                )
            ) {
                filter { eq("id", myId) }
            }

            // When receiver gets back online, update delivered_at on pending unread messages sent to me
            SupabaseClient.from("messages").update(
                mapOf("delivered_at" to nowIso)
            ) {
                filter {
                    eq("receiver_id", myId)
                    eq("is_read", false)
                }
            }
        }
    }

    fun setUserRecentlyLeft() {
        presenceHeartbeatJob?.cancel()
        viewModelScope.launch(Dispatchers.IO) {
            val myId = SupabaseClient.auth.currentUserOrNull()?.id
                ?: EncryptedPrefs(getApplication()).get("current_uid")
                ?: return@launch
            val now = System.currentTimeMillis()
            val timeStr = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                .withZone(java.time.ZoneId.systemDefault())
                .format(java.time.Instant.ofEpochMilli(now))
            val nowIso = try {
                java.time.Instant.now().toString()
            } catch (_: Exception) {
                val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                sdf.format(Date())
            }
            SupabaseClient.from("profiles").update(
                mapOf(
                    "is_online" to false,
                    "last_seen" to nowIso,
                    "last_seen_text" to "Recently left $timeStr"
                )
            ) {
                filter { eq("id", myId) }
            }
        }
    }

    fun getShareUrl(type: String, shareLinkId: String): String {
        return "https://megachat.app/$type/$shareLinkId"
    }

    fun handleDeepLink(link: String) {
        val clean = link.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("megachat://")
            .removePrefix("megachat-go://")
        val path = clean.substringAfter("/", "")
        val rawSegments = if (path.isBlank() && clean.contains("/")) clean.split("/") else path.split("/")
        val segments = rawSegments.filter { it.isNotBlank() }
        if (segments.size >= 2) {
            val type = segments[0].lowercase()
            val linkId = segments[1]
            when (type) {
                "wave" -> {
                    openWaveRoom(linkId)
                    showToast("Opened shared Wave 🌊")
                }
                "story" -> {
                    val matchedStory = stories.value.find { it.id == linkId || it.id.contains(linkId) }
                    if (matchedStory != null) {
                        openStory(matchedStory)
                    } else {
                        selectTab(MegaBottomTab.UPDATES)
                    }
                    showToast("Opened shared Story 📸")
                }
                "post" -> {
                    selectTab(MegaBottomTab.UPDATES)
                    showToast("Opened shared Post 📝")
                }
                "user" -> {
                    openAccountFromShareLink(linkId)
                }
            }
        } else if (segments.size == 1) {
            openAccountFromShareLink(segments[0])
        } else if (clean.contains("mc.")) {
            openAccountFromShareLink(clean)
        }
    }

    suspend fun ensureAndGetUserId(): String {
        val currentId = _userProfile.value.id.trim()
        val isValidUuid = currentId.isNotBlank() && 
            !currentId.startsWith("acc_") && 
            !currentId.equals("null", ignoreCase = true) && 
            currentId.contains("-")

        if (isValidUuid) {
            return currentId
        }

        // 1. Check active Supabase Auth user ID
        val authId = SupabaseClient.auth.currentUserOrNull()?.id?.trim()
        if (!authId.isNullOrBlank() && !authId.equals("null", ignoreCase = true) && !authId.startsWith("acc_")) {
            _userProfile.update { it.copy(id = authId) }
            persistUserProfile(_userProfile.value)
            return authId
        }

        // 2. Try remote profile lookup by handle or name in Supabase
        val handle = _userProfile.value.handle.ifBlank { _userProfile.value.name }.trim()
        if (handle.isNotBlank()) {
            try {
                val remote = SupabaseClient.fetchProfileByUsername(handle)
                if (remote != null && remote.id.isNotBlank() && !remote.id.startsWith("acc_") && !remote.id.equals("null", ignoreCase = true)) {
                    _userProfile.update { it.copy(id = remote.id) }
                    persistUserProfile(_userProfile.value)
                    return remote.id
                }
            } catch (_: Exception) {}
        }

        // 3. Look in device prefs for a valid UUID
        val savedId = prefs.getString(KEY_USER_ID, null)?.trim()
        if (!savedId.isNullOrBlank() && !savedId.startsWith("acc_") && !savedId.equals("null", ignoreCase = true) && savedId.contains("-")) {
            _userProfile.update { it.copy(id = savedId) }
            return savedId
        }

        // 4. Generate a fresh valid UUID
        val generatedUuid = java.util.UUID.randomUUID().toString()
        _userProfile.update { it.copy(id = generatedUuid) }
        persistUserProfile(_userProfile.value)
        return generatedUuid
    }

    // Peeps
    fun toggleAddPeep(peep: PeepEntity) {
        viewModelScope.launch {
            val isFollowed = peep.isAdded
            val currentUserId = ensureAndGetUserId()
            val targetUserId = peep.id
            
            Log.d("MegaViewModel", "Toggling follow: $currentUserId -> $targetUserId (Currently followed: $isFollowed)")

            if (currentUserId.isBlank() || targetUserId.isBlank()) {
                Log.e("MegaViewModel", "Cannot toggle follow: Missing or blank IDs (User: '$currentUserId', Peep: '$targetUserId')")
                showToast("Please sign in to follow peeps! 💜")
                return@launch
            }

            if (isFollowed) {
                // Unfollow: update target peep's follower count immediately (decrease by 1)
                val newMutual = (peep.mutualCount - 1).coerceAtLeast(0)
                repository.updatePeep(peep.copy(isAdded = false, isRequested = false, mutualCount = newMutual))
                _userProfile.update { current ->
                    val cur = current.followingCount.toIntOrNull() ?: 0
                    current.copy(followingCount = (cur - 1).coerceAtLeast(0).toString())
                }
                showToast("Unfollowed ${peep.name}")
                try {
                    val deleted = SupabaseClient.from("follows").delete {
                        filter {
                            eq("follower_id", currentUserId)
                            eq("following_id", targetUserId)
                        }
                    }
                    Log.d("MegaViewModel", "Unfollow result: $deleted")
                    updatePeepFollowerCount(targetUserId)
                    updateFollowingCount(currentUserId)
                    updateFollowerCount(currentUserId)
                } catch (e: Exception) {
                    Log.e("MegaViewModel", "Failed to delete follow in Supabase: ${e.message}")
                }
            } else {
                // Follow: update target peep's follower count immediately (increase by 1)
                val newMutual = peep.mutualCount + 1
                repository.updatePeep(peep.copy(isAdded = true, isRequested = false, mutualCount = newMutual))
                _userProfile.update { current ->
                    val cur = current.followingCount.toIntOrNull() ?: 0
                    current.copy(followingCount = (cur + 1).toString())
                }
                showToast("Following ${peep.name}")
                try {
                    val inserted = SupabaseClient.from("follows").insert(
                        mapOf(
                            "follower_id" to currentUserId,
                            "following_id" to targetUserId
                        )
                    )
                    Log.d("MegaViewModel", "Follow result: $inserted")
                    updatePeepFollowerCount(targetUserId)
                    updateFollowingCount(currentUserId)
                    updateFollowerCount(currentUserId)
                } catch (e: Exception) {
                    Log.e("MegaViewModel", "Failed to insert follow to Supabase: ${e.message}")
                }
            }
        }
    }

    private suspend fun updatePeepFollowerCount(peepId: String) {
        try {
            val count = getFollowersCount(peepId)
            repository.getPeepById(peepId)?.let { peep ->
                repository.updatePeep(peep.copy(mutualCount = count.toInt()))
            }
        } catch (e: Exception) {
            Log.e("MegaViewModel", "Failed to update peep count: ${e.message}")
        }
    }

    private suspend fun updateFollowingCount(userId: String) {
        try {
            val count = getFollowingCount(userId)
            _userProfile.update { current ->
                current.copy(followingCount = count.toString())
            }
        } catch (e: Exception) {
            Log.e("MegaViewModel", "Failed to update following count: ${e.message}")
        }
    }

    private suspend fun updateFollowerCount(userId: String) {
        try {
            val count = getFollowersCount(userId)
            _userProfile.update { current ->
                current.copy(followersCount = count.toString())
            }
        } catch (e: Exception) {
            Log.e("MegaViewModel", "Failed to update follower count: ${e.message}")
        }
    }

    fun toggleAddPeepById(peepId: String, nextAdded: Boolean) {
        viewModelScope.launch {
            repository.getPeepById(peepId)?.let { peep ->
                repository.updatePeep(peep.copy(isAdded = nextAdded))
            }
        }
    }

    fun addNewPeepCustom(name: String, handle: String, city: String, roleBio: String) {
        if (name.isBlank()) return
        val now = System.currentTimeMillis()
        val chatId = "chat_peep_$now"
        val initials = name.split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .take(2)
            .ifBlank { "BW" }

        viewModelScope.launch {
            val peep = PeepEntity(
                id = "peep_$now",
                name = name.trim(),
                handle = handle.ifBlank { "@${name.lowercase().replace(" ", "_")}" },
                city = city.ifBlank { "Gaborone 🇧🇼" },
                roleBio = roleBio.ifBlank { "MegaChat Go Explorer 🇧🇼✨" },
                avatarResName = initials,
                isOnline = false,
                hasStory = false,
                mutualCount = 1,
                isAdded = true,
                linkedChatId = chatId
            )
            repository.insertPeep(peep)
            repository.insertChat(
                ChatThreadEntity(
                    id = chatId,
                    name = name.trim(),
                    handle = peep.handle,
                    avatarResName = initials,
                    isGroup = false,
                    isOnline = false,
                    hasStory = false,
                    lastSeenText = "",
                    lastMessagePreview = "Connected via Peeps 🇧🇼 Say Dumela!",
                    previewType = PreviewType.TEXT.name,
                    timestampText = "Just now",
                    sortOrder = now,
                    unreadCount = 0
                )
            )
            repository.insertMessages(buildExactUploadedChatRoomMessages(chatId, name.trim(), now - 600_000L))
            rewardInviteFriendMegaCoins(name.trim())
            showToast("${name.trim()} added to Peeps & Chats! (+75 MegaCoins 🪙)")
        }
    }

    // Updates Feed Posts
    private fun postSortRank(post: UpdatePostEntity): Long {
        val numericSuffix = post.id
            .removePrefix("post_")
            .removePrefix("stream_")
            .substringAfterLast("_")
            .toLongOrNull()
        if (numericSuffix != null) return numericSuffix
        return if (post.timeAgo.equals("Just now", ignoreCase = true)) Long.MAX_VALUE / 2 else 0L
    }

    fun toggleLikePost(post: UpdatePostEntity) {
        val next = !post.isLiked
        val delta = if (next) 1 else -1
        val cleanContent = post.contentText.trim().removePrefix("—").removePrefix("-").trim()
        val updated = post.copy(
            contentText = cleanContent,
            isLiked = next,
            likesCount = (post.likesCount + delta).coerceAtLeast(0)
        )
        _liveStreamedPosts.update { list ->
            list.map { if (it.id == post.id) updated else it }
        }
        if (next) {
            rewardPostReactionMegaCoins(
                postTitleOrSnippet = cleanContent.take(28).ifBlank { "post" },
                amount = 10,
                silentToast = true
            )
        }
        viewModelScope.launch {
            repository.updatePost(updated)
        }
    }

    fun addCommentToPost(post: UpdatePostEntity, commentText: String) {
        val trimmed = commentText.trim()
        if (trimmed.isBlank()) return
        val profile = _userProfile.value
        val now = System.currentTimeMillis()
        val newComment = PostCommentItem(
            id = java.util.UUID.randomUUID().toString(),
            postId = post.id,
            authorName = profile.name,
            authorHandle = profile.handle,
            authorAvatarResName = profile.effectiveUploadedAvatar(),
            text = trimmed,
            timeAgo = "Just now"
        )
        _postComments.update { currentMap ->
            val existing = currentMap[post.id].orEmpty()
            val isDuplicate = existing.any { it.id == newComment.id || (it.authorHandle == newComment.authorHandle && it.text == newComment.text) }
            if (isDuplicate) {
                currentMap
            } else {
                currentMap + (post.id to (listOf(newComment) + existing))
            }
        }

        val mentionRegex = Regex("@([A-Za-z0-9_.]+)")
        val mentionedHandles = mentionRegex.findAll(trimmed)
            .map { "@" + it.groupValues[1] }
            .filterNot { it.equals("@highlight", ignoreCase = true) }
            .distinctBy { it.lowercase(Locale.US) }
            .toList()

        val generatedNotifs = if (mentionedHandles.isNotEmpty()) {
            mentionedHandles.mapIndexed { idx, targetHandle ->
                ActivityNotificationItem(
                    id = "notif_mention_${now}_$idx",
                    type = ActivityNotificationType.POST_COMMENT,
                    postId = post.id,
                    actorName = profile.name,
                    actorHandle = profile.handle,
                    actorAvatarResName = profile.effectiveUploadedAvatar(),
                    titleText = "${profile.name} mentioned you in a comment",
                    previewText = "\"$trimmed\"",
                    postImageResName = post.imageResName,
                    timeAgo = "Just now",
                    isRead = false,
                    recipientHandle = targetHandle,
                    excludedActorHandle = profile.handle
                )
            }
        } else {
            val postOwnerHandle = if (post.authorHandle.startsWith("@")) post.authorHandle else "@${post.authorHandle}"
            val isCommentingOnOwnPost = postOwnerHandle.equals(profile.handle, ignoreCase = true) ||
                post.authorName.equals(profile.name, ignoreCase = true)
            if (!isCommentingOnOwnPost) {
                listOf(
                    ActivityNotificationItem(
                        id = "notif_comment_$now",
                        type = ActivityNotificationType.POST_COMMENT,
                        postId = post.id,
                        actorName = profile.name,
                        actorHandle = profile.handle,
                        actorAvatarResName = profile.effectiveUploadedAvatar(),
                        titleText = "${profile.name} commented on ${post.authorName}'s post",
                        previewText = "\"$trimmed\"",
                        postImageResName = post.imageResName,
                        timeAgo = "Just now",
                        isRead = false,
                        recipientHandle = postOwnerHandle,
                        excludedActorHandle = profile.handle
                    )
                )
            } else {
                emptyList()
            }
        }

        if (generatedNotifs.isNotEmpty()) {
            _activityNotifications.update { generatedNotifs + it }
        }
        val updatedPost = post.copy(commentsCount = post.commentsCount + 1)
        _liveStreamedPosts.update { list ->
            list.map { if (it.id == post.id) updatedPost else it }
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.updatePost(updatedPost)
            runCatching {
                val currentUserId = SupabaseClient.auth.currentUserOrNull()?.id ?: profile.handle
                SupabaseClient.from("comments").insert(
                    mapOf(
                        "id" to newComment.id,
                        "user_id" to currentUserId,
                        "post_id" to post.id,
                        "text" to trimmed,
                        "created_at" to java.time.Instant.ofEpochMilli(now).toString()
                    )
                )
            }
        }
    }

    fun fetchCommentsForPost(postId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val remoteComments = SupabaseClient.fetchComments(postId)
                if (remoteComments.isNotEmpty()) {
                    val mapped = remoteComments.map { json: JsonObject ->
                        val profile = json["profiles"]?.runCatching { jsonObject }?.getOrNull()
                        val createdAtRaw = json["created_at"]?.jsonPrimitive?.contentOrNull
                        val createdEpoch = if (createdAtRaw != null) parseSupabaseTimestamp(createdAtRaw) else System.currentTimeMillis()
                        
                        PostCommentItem(
                            id = json["id"]?.jsonPrimitive?.contentOrNull ?: java.util.UUID.randomUUID().toString(),
                            postId = postId,
                            authorName = profile?.get("full_name")?.jsonPrimitive?.contentOrNull ?: "User",
                            authorHandle = profile?.get("username")?.jsonPrimitive?.contentOrNull ?: "@user",
                            authorAvatarResName = profile?.get("avatar_url")?.jsonPrimitive?.contentOrNull ?: "MC",
                            text = json["text"]?.jsonPrimitive?.contentOrNull ?: "",
                            timeAgo = formatSupabaseTimestamp(createdAtRaw),
                            createdAt = createdEpoch,
                            isVerified = profile?.get("is_verified")?.jsonPrimitive?.booleanOrNull ?: false
                        )
                    }
                    _postComments.update { current ->
                        val localList = current[postId].orEmpty()
                        val combined = (mapped + localList)
                        val deduped = mutableListOf<PostCommentItem>()
                        for (comment in combined) {
                            val exists = deduped.any { it.id == comment.id || (it.authorHandle == comment.authorHandle && it.text == comment.text) }
                            if (!exists) {
                                deduped.add(comment)
                            }
                        }
                        current + (postId to deduped.sortedByDescending { it.createdAt })
                    }
                }
            }
        }
    }

    fun editCommentOnPost(postId: String, commentId: String, newText: String) {
        val trimmed = newText.trim()
        if (trimmed.isBlank()) return
        _postComments.update { currentMap ->
            val existing = currentMap[postId].orEmpty()
            val updatedList = existing.map { comment ->
                if (comment.id == commentId) {
                    val contentChanged = comment.text != trimmed
                    comment.copy(text = trimmed, isEdited = comment.isEdited || contentChanged)
                } else {
                    comment
                }
            }
            currentMap + (postId to updatedList)
        }
        showToast("Comment updated ✏️")
    }

    fun deleteCommentOnPost(post: UpdatePostEntity, commentId: String) {
        _postComments.update { currentMap ->
            val existing = currentMap[post.id].orEmpty()
            currentMap + (post.id to existing.filterNot { it.id == commentId })
        }
        val updatedPost = post.copy(commentsCount = (post.commentsCount - 1).coerceAtLeast(0))
        _liveStreamedPosts.update { list ->
            list.map { if (it.id == post.id) updatedPost else it }
        }
        viewModelScope.launch {
            repository.updatePost(updatedPost)
        }
        showToast("Comment deleted 🗑️")
    }

    fun toggleLikeCommentOnPost(postId: String, commentId: String) {
        _postComments.update { currentMap ->
            val existing = currentMap[postId].orEmpty()
            val updatedList = existing.map { comment ->
                if (comment.id == commentId) {
                    val nextLiked = !comment.isLiked
                    val delta = if (nextLiked) 1 else -1
                    comment.copy(
                        isLiked = nextLiked,
                        likesCount = (comment.likesCount + delta).coerceAtLeast(0)
                    )
                } else {
                    comment
                }
            }
            currentMap + (postId to updatedList)
        }
    }

    fun markActivityNotificationRead(notificationId: String) {
        _activityNotifications.update { list ->
            list.map { if (it.id == notificationId) it.copy(isRead = true) else it }
        }
    }

    fun markAllActivityNotificationsRead() {
        _activityNotifications.update { list ->
            list.map { it.copy(isRead = true) }
        }
    }

    private fun buildInitialActivityNotifications(): List<ActivityNotificationItem> = emptyList()

    fun syncSupabaseSearchData() {
        viewModelScope.launch {
            repository.warmUpSupabaseInBackground()
        }
    }

    private fun buildInitialPostComments(): Map<String, List<PostCommentItem>> = emptyMap()

    fun createUpdatePost(
        content: String,
        location: String,
        includePhoto: Boolean,
        customImageResOrUri: String = ""
    ) {
        if (content.isBlank() && !includePhoto && customImageResOrUri.isBlank()) return
        val now = System.currentTimeMillis()
        val profile = _userProfile.value
        val resolvedImage = when {
            customImageResOrUri.isNotBlank() -> customImageResOrUri
            includePhoto -> "img_botswana_sunset_1790436069455"
            else -> ""
        }
        val post = UpdatePostEntity(
            id = "post_$now",
            authorName = profile.name,
            authorHandle = profile.handle,
            authorAvatarResName = profile.effectiveUploadedAvatar(),
            location = location.ifBlank { profile.city },
            timeAgo = "Just now",
            contentText = content.trim(),
            imageResName = resolvedImage,
            likesCount = 0,
            commentsCount = 0,
            isLiked = false
        )
        // Immediately stream to the top of the Updates screen without needing a refresh
        _liveStreamedPosts.update { current ->
            listOf(post) + current.filterNot { it.id == post.id }
        }
        _selectedTab.value = MegaBottomTab.UPDATES
        _userProfile.update { it.copy(postsCount = it.postsCount + 1) }

        val mentionRegex = Regex("@([A-Za-z0-9_.]+)")
        val mentionedHandles = mentionRegex.findAll(content.trim())
            .map { "@" + it.groupValues[1] }
            .filterNot { it.equals("@highlight", ignoreCase = true) }
            .distinctBy { it.lowercase(Locale.US) }
            .toList()

        val mentionNotifs = mentionedHandles.mapIndexed { idx, targetHandle ->
            ActivityNotificationItem(
                id = "notif_post_mention_${now}_$idx",
                type = ActivityNotificationType.NEW_POST,
                postId = post.id,
                actorName = profile.name,
                actorHandle = profile.handle,
                actorAvatarResName = profile.effectiveUploadedAvatar(),
                titleText = "${profile.name} mentioned you in a post",
                previewText = content.trim().ifBlank { "Shared a photo from ${post.location}" },
                postImageResName = resolvedImage,
                timeAgo = "Just now",
                isRead = false,
                recipientHandle = targetHandle,
                excludedActorHandle = profile.handle
            )
        }

        val newPostNotif = ActivityNotificationItem(
            id = "notif_post_$now",
            type = ActivityNotificationType.NEW_POST,
            postId = post.id,
            actorName = profile.name,
            actorHandle = profile.handle,
            actorAvatarResName = profile.effectiveUploadedAvatar(),
            titleText = "${profile.name} published a new post",
            previewText = content.trim().ifBlank { "Shared a photo from ${post.location}" },
            postImageResName = resolvedImage,
            timeAgo = "Just now",
            isRead = false,
            excludedActorHandle = if (mentionedHandles.isNotEmpty()) profile.handle else ""
        )
        // Do not notify self for own posts, only notify mentioned users
        if (mentionNotifs.isNotEmpty()) {
            _activityNotifications.update { mentionNotifs + it }
        }
        viewModelScope.launch {
            repository.insertUpdatePost(post)
            showToast("Update posted to MegaChat feed! 🇧🇼")
        }
    }

    fun notifyWaveRoomMentions(waveId: String, waveName: String, waveText: String) {
        val profile = _userProfile.value
        val now = System.currentTimeMillis()
        val mentionRegex = Regex("""@([A-Za-z0-9_.]+)""")
        val mentionedHandles = mentionRegex.findAll(waveText.trim())
            .map { "@" + it.groupValues[1] }
            .filterNot { it.equals("@highlight", ignoreCase = true) }
            .distinctBy { it.lowercase(Locale.US) }
            .toList()

        if (mentionedHandles.isEmpty()) return

        val mentionNotifs = mentionedHandles.mapIndexed { idx, targetHandle ->
            ActivityNotificationItem(
                id = "notif_wave_mention_${now}_$idx",
                type = ActivityNotificationType.NEW_POST,
                postId = "",
                actorName = waveName,
                actorHandle = profile.handle,
                actorAvatarResName = profile.effectiveUploadedAvatar(),
                titleText = "Wave '$waveName' mentioned you in their wave post 🌊",
                previewText = waveText.trim(),
                postImageResName = "",
                timeAgo = "Just now",
                isRead = false,
                recipientHandle = targetHandle,
                excludedActorHandle = profile.handle,
                channelId = waveId
            )
        }

        _activityNotifications.update { mentionNotifs + it }
    }

    /**
     * Streams a post published by another user directly onto the Updates screen in real time
     * so the user sees it immediately without refreshing.
     */
    fun streamIncomingUserPost(
        authorName: String,
        authorHandle: String,
        authorAvatarResName: String = "",
        location: String = "Gaborone, Botswana 🇧🇼",
        contentText: String,
        imageResName: String = "img_botswana_sunset_1790436069455"
    ): UpdatePostEntity {
        val now = System.currentTimeMillis() + (++incomingStreamCursor)
        val formattedHandle = if (authorHandle.startsWith("@")) authorHandle else "@$authorHandle"
        val incomingPost = UpdatePostEntity(
            id = "stream_$now",
            authorName = authorName,
            authorHandle = formattedHandle,
            authorAvatarResName = authorAvatarResName,
            location = location,
            timeAgo = "Just now",
            contentText = contentText.trim(),
            imageResName = imageResName,
            likesCount = 0,
            commentsCount = 0,
            isLiked = false
        )
        _liveStreamedPosts.update { current ->
            listOf(incomingPost) + current.filterNot { it.id == incomingPost.id }
        }
        val incomingNotif = ActivityNotificationItem(
            id = "notif_stream_$now",
            type = ActivityNotificationType.NEW_POST,
            postId = incomingPost.id,
            actorName = authorName,
            actorHandle = formattedHandle,
            actorAvatarResName = authorAvatarResName,
            titleText = "$authorName published a new post",
            previewText = contentText.trim(),
            postImageResName = imageResName,
            timeAgo = "Just now",
            isRead = false
        )
        _activityNotifications.update { listOf(incomingNotif) + it }
        viewModelScope.launch {
            repository.insertUpdatePost(incomingPost)
        }
        return incomingPost
    }

    private suspend fun streamNextCommunityPostInternal() {
        val communityStreamPresets = listOf(
            Triple(
                "Neo Khama",
                "@neo_designs",
                "Live from Gaborone Design Week 💜 Shipping real-time streaming updates across Botswana with zero refresh needed! 🇧🇼✨"
            ),
            Triple(
                "Lesego Mpho",
                "@lesego_art",
                "Fresh aerial shots over the Okavango Delta waterways just landed on the live stream! 📸🌅"
            )
        )
        val (name, handle, text) = communityStreamPresets[incomingStreamCursor % communityStreamPresets.size]
        streamIncomingUserPost(
            authorName = name,
            authorHandle = handle,
            authorAvatarResName = "",
            location = "Gaborone, Botswana 🇧🇼",
            contentText = text,
            imageResName = "img_botswana_sunset_1790436069455"
        )
    }

    fun repostUpdatePost(originalPost: UpdatePostEntity) {
        val now = System.currentTimeMillis()
        val profile = _userProfile.value
        val repostContent = if (originalPost.contentText.startsWith("🔁 Reposted from")) {
            originalPost.contentText
        } else {
            "🔁 Reposted from ${originalPost.authorHandle}:\n${originalPost.contentText}"
        }
        val post = UpdatePostEntity(
            id = "repost_$now",
            authorName = profile.name,
            authorHandle = profile.handle,
            authorAvatarResName = profile.effectiveUploadedAvatar(),
            location = profile.city,
            timeAgo = "Just now",
            contentText = repostContent,
            imageResName = originalPost.imageResName,
            likesCount = 0,
            commentsCount = 0,
            isLiked = false
        )
        _liveStreamedPosts.update { current ->
            listOf(post) + current.filterNot { it.id == post.id }
        }
        _selectedTab.value = MegaBottomTab.UPDATES
        _userProfile.update { it.copy(postsCount = it.postsCount + 1) }

        val newPostNotif = ActivityNotificationItem(
            id = "notif_repost_$now",
            type = ActivityNotificationType.NEW_POST,
            postId = post.id,
            actorName = profile.name,
            actorHandle = profile.handle,
            actorAvatarResName = profile.effectiveUploadedAvatar(),
            titleText = "${profile.name} re-posted a post",
            previewText = repostContent.take(80),
            postImageResName = originalPost.imageResName,
            timeAgo = "Just now",
            isRead = false
        )
        // Do not notify self for own reposts
        viewModelScope.launch {
            repository.insertUpdatePost(post)
            showToast("Re-posted to your feed! 🔁💜")
        }
    }

    fun deleteUpdatePost(postId: String) {
        _liveStreamedPosts.update { list -> list.filterNot { it.id == postId } }
        _postComments.update { it - postId }
        _activityNotifications.update { list -> list.filterNot { it.postId == postId } }
        viewModelScope.launch {
            repository.deleteUpdatePost(postId)
            _userProfile.update { it.copy(postsCount = (it.postsCount - 1).coerceAtLeast(0)) }
            showToast("Post deleted 🗑️")
        }
    }

    // Voice Note Playback Simulation
    fun togglePlayVoiceNote(messageId: String) {
        if (_playingVoiceNoteId.value == messageId) {
            stopVoiceNotePlayback()
            return
        }
        stopVoiceNotePlayback()
        _playingVoiceNoteId.value = messageId
        _voiceNoteProgress.value = 0f
        voicePlaybackJob = viewModelScope.launch {
            val steps = 40
            for (i in 1..steps) {
                delay(120)
                _voiceNoteProgress.value = i.toFloat() / steps
            }
            _playingVoiceNoteId.value = null
            _voiceNoteProgress.value = 0f
        }
    }

    private fun stopVoiceNotePlayback() {
        voicePlaybackJob?.cancel()
        _playingVoiceNoteId.value = null
        _voiceNoteProgress.value = 0f
    }

    // Voice / Video Call Simulation
    fun startCall(chatName: String, avatarResName: String, isVideo: Boolean) {
        callTimerJob?.cancel()
        _activeCall.value = ActiveCallState(
            chatName = chatName,
            avatarResName = avatarResName,
            isVideo = isVideo,
            durationSeconds = 0
        )
        callTimerJob = viewModelScope.launch {
            var seconds = 0
            while (true) {
                delay(1000)
                seconds++
                _activeCall.update { it?.copy(durationSeconds = seconds) }
            }
        }
    }

    fun endCall() {
        callTimerJob?.cancel()
        _activeCall.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
        MegaNotificationHelper.postAppNotification(
            context = getApplication(),
            title = "MegaChat Go",
            message = message,
            showInAppHeadsUp = false
        )
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    // MegaCoins In-App Currency & Wallet Actions
    fun claimDailyLoginMegaCoins() {
        val current = _userProfile.value
        if (current.dailyLoginClaimedToday) {
            showToast("Daily login bonus already claimed today! Come back tomorrow 🪙")
            return
        }
        val reward = 50
        val nextStreak = current.loginStreakDays + 1
        val tx = MegaCoinTransaction(
            id = "tx_login_${System.currentTimeMillis()}",
            title = "Daily Login Bonus (Day $nextStreak)",
            description = "Earned +$reward MegaCoins for daily check-in",
            amount = reward,
            isEarned = true,
            timestampText = "Just now",
            type = MegaCoinTransactionType.EARNED_DAILY_LOGIN
        )
        _userProfile.update {
            it.copy(
                megaCoinsBalance = it.megaCoinsBalance + reward,
                dailyLoginClaimedToday = true,
                loginStreakDays = nextStreak,
                megaCoinTransactions = listOf(tx) + it.megaCoinTransactions
            )
        }
        showToast("Claimed +$reward MegaCoins for Daily Login! 🪙")
    }

    fun rewardInviteFriendMegaCoins(friendLabel: String = "a friend") {
        val reward = 75
        val tx = MegaCoinTransaction(
            id = "tx_invite_${System.currentTimeMillis()}",
            title = "Invited Friend Bonus",
            description = "Earned +$reward MegaCoins for inviting $friendLabel",
            amount = reward,
            isEarned = true,
            timestampText = "Just now",
            type = MegaCoinTransactionType.EARNED_INVITE_FRIEND
        )
        _userProfile.update {
            it.copy(
                megaCoinsBalance = it.megaCoinsBalance + reward,
                invitedFriendsCount = it.invitedFriendsCount + 1,
                megaCoinTransactions = listOf(tx) + it.megaCoinTransactions
            )
        }
        showToast("Earned +$reward MegaCoins for inviting $friendLabel! 🪙")
    }

    fun rewardPostReactionMegaCoins(
        postTitleOrSnippet: String = "your post",
        amount: Int = 25,
        silentToast: Boolean = false
    ) {
        val tx = MegaCoinTransaction(
            id = "tx_reaction_${System.currentTimeMillis()}",
            title = "Post Reactions Reward",
            description = "Earned +$amount MegaCoins from reactions on \"$postTitleOrSnippet\"",
            amount = amount,
            isEarned = true,
            timestampText = "Just now",
            type = MegaCoinTransactionType.EARNED_POST_REACTION
        )
        _userProfile.update {
            it.copy(
                megaCoinsBalance = it.megaCoinsBalance + amount,
                postReactionsEarnedCount = it.postReactionsEarnedCount + 1,
                megaCoinTransactions = listOf(tx) + it.megaCoinTransactions
            )
        }
        if (!silentToast) {
            showToast("Earned +$amount MegaCoins from post reactions! 🪙")
        }
    }

    fun purchaseOrEquipProfileTheme(theme: ExclusiveProfileTheme) {
        val current = _userProfile.value
        if (theme.id in current.unlockedProfileThemeIds) {
            _userProfile.update { it.copy(activeProfileThemeId = theme.id) }
            showToast("Equipped ${theme.title} profile theme! 🎨")
            return
        }
        if (current.megaCoinsBalance < theme.costCoins) {
            showToast("Need ${theme.costCoins} MegaCoins to unlock ${theme.title}!")
            return
        }
        val tx = MegaCoinTransaction(
            id = "tx_theme_${System.currentTimeMillis()}",
            title = "Unlocked ${theme.title}",
            description = "Purchased exclusive profile theme",
            amount = theme.costCoins,
            isEarned = false,
            timestampText = "Just now",
            type = MegaCoinTransactionType.SPENT_PROFILE_THEME
        )
        _userProfile.update {
            it.copy(
                megaCoinsBalance = (it.megaCoinsBalance - theme.costCoins).coerceAtLeast(0),
                unlockedProfileThemeIds = it.unlockedProfileThemeIds + theme.id,
                activeProfileThemeId = theme.id,
                megaCoinTransactions = listOf(tx) + it.megaCoinTransactions
            )
        }
        showToast("Unlocked & equipped ${theme.title}! 🎨🪙")
    }

    fun boostStoryVisibility24h(costCoins: Int = 100) {
        val current = _userProfile.value
        if (current.isStoryBoosted24h) {
            showToast("Your story visibility is already boosted for 24 hours! ⚡")
            return
        }
        if (current.megaCoinsBalance < costCoins) {
            showToast("Need $costCoins MegaCoins to boost story visibility for 24h!")
            return
        }
        val tx = MegaCoinTransaction(
            id = "tx_boost_${System.currentTimeMillis()}",
            title = "24h Story Visibility Boost",
            description = "Boosted your story to top visibility for 24 hours",
            amount = costCoins,
            isEarned = false,
            timestampText = "Just now",
            type = MegaCoinTransactionType.SPENT_STORY_BOOST
        )
        _userProfile.update {
            it.copy(
                megaCoinsBalance = (it.megaCoinsBalance - costCoins).coerceAtLeast(0),
                isStoryBoosted24h = true,
                storyBoostExpiresText = "Active • 24h remaining",
                megaCoinTransactions = listOf(tx) + it.megaCoinTransactions
            )
        }
        showToast("Story visibility boosted for 24 hours! ⚡🪙")
    }

    fun purchaseVerifiedBadge(costCoins: Int = 150) {
        val current = _userProfile.value
        if (current.hasPurchasedVerifiedBadge) {
            showToast("Verified Badge is already active on your profile! ✓")
            return
        }
        if (current.megaCoinsBalance < costCoins) {
            showToast("Need $costCoins MegaCoins to purchase Verified Badge!")
            return
        }
        val tx = MegaCoinTransaction(
            id = "tx_verified_${System.currentTimeMillis()}",
            title = "Purchased Verified Badge",
            description = "Unlocked permanent MegaChat Go Verified Badge",
            amount = costCoins,
            isEarned = false,
            timestampText = "Just now",
            type = MegaCoinTransactionType.SPENT_VERIFIED_BADGE
        )
        _userProfile.update {
            it.copy(
                megaCoinsBalance = (it.megaCoinsBalance - costCoins).coerceAtLeast(0),
                hasPurchasedVerifiedBadge = true,
                megaCoinTransactions = listOf(tx) + it.megaCoinTransactions
            )
        }
        showToast("Official Verified Badge unlocked! ✓🪙")
    }

    fun renamePeepAndChat(chatId: String, newName: String) {
        viewModelScope.launch {
            val existingChat = (mainChats.value + messageRequests.value).find { it.id == chatId }
            if (existingChat != null) {
                val updatedChat = existingChat.copy(name = newName)
                repository.updateChat(updatedChat)
            }
            val existingPeep = peeps.value.find { it.linkedChatId == chatId || it.id == chatId }
            if (existingPeep != null) {
                val updatedPeep = existingPeep.copy(name = newName)
                repository.updatePeep(updatedPeep)
            }
            showToast("Renamed group to $newName ✏️")
        }
    }

    fun updateGroupAbout(chatId: String, newAbout: String) {
        viewModelScope.launch {
            val existingChat = (mainChats.value + messageRequests.value).find { it.id == chatId }
            if (existingChat != null) {
                val updatedChat = existingChat.copy(groupAbout = newAbout)
                repository.updateChat(updatedChat)
            }
            showToast("Group description updated! 📝")
        }
    }

    fun updateGroupDetails(chatId: String, newTitle: String, newAbout: String, newAvatarUri: String) {
        viewModelScope.launch {
            val existingChat = (mainChats.value + messageRequests.value).find { it.id == chatId }
            if (existingChat != null) {
                val updatedChat = existingChat.copy(
                    name = newTitle.trim().ifBlank { existingChat.name },
                    groupAbout = newAbout.trim(),
                    avatarResName = if (newAvatarUri.isNotBlank()) newAvatarUri else existingChat.avatarResName
                )
                repository.updateChat(updatedChat)
            }
            showToast("Group details updated! ✨")
        }
    }

    fun observePostsForChannel(channelId: String): Flow<List<UpdatePostEntity>> =
        repository.observeUpdatePostsForChannel(channelId)

    suspend fun insertPostForWave(channelId: String, post: UpdatePostEntity) {
        runCatching {
            val postWithChannel = post.copy(channelId = channelId)
            repository.insertUpdatePost(postWithChannel)

            val myId = ensureAndGetUserId()
            SupabaseClient.from("waves").insert(
                mapOf(
                    "id" to post.id,
                    "wave_id" to channelId,
                    "admin_id" to myId,
                    "content" to post.contentText,
                    "media_url" to post.imageResName,
                    "media_type" to if (post.imageResName.isNotBlank()) "IMAGE" else "NONE",
                    "media_title" to "",
                    "media_subtitle" to "",
                    "share_link_id" to java.util.UUID.randomUUID().toString(),
                    "created_at" to java.time.Instant.now().toString(),
                    "delivered_at" to java.time.Instant.now().toString(),
                    "updated_at" to java.time.Instant.now().toString()
                )
            )
        }.onFailure { e ->
            android.util.Log.e("MegaViewModel", "Failed to insert wave post", e)
        }
    }

    suspend fun syncWavePosts(waveId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                // Fetch posts for this wave, including admin profile details
                val service = SupabaseClient.from("waves")
                val result = service.select("*,profiles:admin_id(full_name,username,avatar_url,is_verified)") {
                    filter { eq("wave_id", waveId) }
                    order("created_at", ascending = true)
                }
                
                val remotePosts = result.decodeList<JsonObject>()
                if (remotePosts.isNotEmpty()) {
                    val entities = remotePosts.map { json: JsonObject ->
                        val profile = json["profiles"]?.runCatching { jsonObject }?.getOrNull()
                        UpdatePostEntity(
                            id = json["id"]?.jsonPrimitive?.contentOrNull ?: "",
                            authorName = profile?.get("full_name")?.jsonPrimitive?.contentOrNull ?: "Admin",
                            authorHandle = profile?.get("username")?.jsonPrimitive?.contentOrNull ?: "@admin",
                            authorAvatarResName = profile?.get("avatar_url")?.jsonPrimitive?.contentOrNull ?: "MC",
                            location = "Wave Room",
                            timeAgo = formatSupabaseTimestamp(json["created_at"]?.jsonPrimitive?.contentOrNull),
                            contentText = json["content"]?.jsonPrimitive?.contentOrNull ?: "",
                            imageResName = json["media_url"]?.jsonPrimitive?.contentOrNull ?: "",
                            channelId = json["wave_id"]?.jsonPrimitive?.contentOrNull ?: waveId,
                            isVerified = profile?.get("is_verified")?.jsonPrimitive?.booleanOrNull ?: false,
                            adminId = json["admin_id"]?.jsonPrimitive?.contentOrNull ?: "",
                            createdAt = json["created_at"]?.jsonPrimitive?.contentOrNull ?: "",
                            deliveredAt = json["delivered_at"]?.jsonPrimitive?.contentOrNull,
                            updatedAt = json["updated_at"]?.jsonPrimitive?.contentOrNull,
                            shareLinkId = json["share_link_id"]?.jsonPrimitive?.contentOrNull,
                            mediaUrl = json["media_url"]?.jsonPrimitive?.contentOrNull,
                            mediaType = json["media_type"]?.jsonPrimitive?.contentOrNull ?: "NONE",
                            mediaTitle = json["media_title"]?.jsonPrimitive?.contentOrNull ?: "",
                            mediaSubtitle = json["media_subtitle"]?.jsonPrimitive?.contentOrNull ?: ""
                        )
                    }
                    repository.insertUpdatePosts(entities)
                }
            }.onFailure { e ->
                android.util.Log.e("MegaViewModel", "Sync wave posts failed for $waveId", e)
            }
        }
    }

    suspend fun sendWavePost(waveId: String, content: String): Result<Boolean> {
        val myId = ensureAndGetUserId()
        // Allow posting if user is marked as owner or if it's a mock chan_ ID
        val isOwner = waveId in userOwnedChannelIds.value || waveId.startsWith("chan_")
        if (!isOwner) {
            return Result.failure(Exception("Only admin can post in this wave"))
        }
        if (content.isBlank()) {
            return Result.failure(Exception("Empty content"))
        }

        return runCatching {
            val postId = "post_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}"
            val nowInstant = java.time.Instant.now()
            val nowIso = nowInstant.toString()
            val exactTimeStr = java.time.format.DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
                .withZone(java.time.ZoneId.systemDefault())
                .format(nowInstant)

            SupabaseClient.from("waves").insert(
                mapOf(
                    "id" to postId,
                    "wave_id" to waveId,
                    "admin_id" to myId,
                    "content" to content.trim(),
                    "share_link_id" to java.util.UUID.randomUUID().toString(),
                    "created_at" to nowIso,
                    "delivered_at" to nowIso,
                    "updated_at" to nowIso,
                    "media_type" to "NONE",
                    "media_url" to "",
                    "media_title" to "",
                    "media_subtitle" to ""
                )
            )
            // Notify mentions
            val waveName = channels.value.find { it.id == waveId }?.name ?: "Wave"
            notifyWaveRoomMentions(waveId, waveName, content.trim())

            // Also insert locally to ensure instant UI update with exact time
            insertPostForWave(waveId, UpdatePostEntity(
                id = postId,
                authorName = _userProfile.value.name,
                authorHandle = _userProfile.value.handle,
                authorAvatarResName = _userProfile.value.effectiveUploadedAvatar(),
                location = _userProfile.value.city,
                timeAgo = exactTimeStr,
                createdAt = nowIso,
                contentText = content.trim(),
                channelId = waveId
            ))
            true
        }
    }

    private fun formatSupabaseTimestamp(raw: String?): String {
        if (raw.isNullOrBlank()) {
            return try {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            } catch (_: Exception) {
                "12:00"
            }
        }
        val clean = raw.trim()
        if (Regex("""^\d{1,2}:\d{2}(\s*[AaPp][Mm])?$""").matches(clean)) {
            return clean
        }
        return try {
            val epoch = parseSupabaseTimestamp(clean)
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epoch))
        } catch (_: Exception) {
            try {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            } catch (_: Exception) {
                "12:00"
            }
        }
    }

    suspend fun deleteWavePost(postId: String) {
        runCatching {
            repository.deleteUpdatePost(postId)
            SupabaseClient.from("waves").delete {
                filter { eq("id", postId) }
            }
        }.onFailure { e ->
            android.util.Log.e("MegaViewModel", "Failed to delete wave post", e)
        }
    }

    fun recordWavePostView(postId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val myId = ensureAndGetUserId()
                SupabaseClient.from("wave_post_views").upsert(
                    mapOf("post_id" to postId, "viewer_id" to myId)
                )
            }
        }
    }

    fun recordWavePostReaction(postId: String, reactionEmoji: String = "👍") {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val myId = ensureAndGetUserId()
                SupabaseClient.from("wave_post_reactions").upsert(
                    mapOf("post_id" to postId, "user_id" to myId, "reaction_emoji" to reactionEmoji)
                )
            }
        }
    }

    fun forwardWaveMediaToChat(
        receiverId: String,
        mediaUrl: String,
        caption: String,
        isVideo: Boolean = false
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val myId = ensureAndGetUserId()
            val msgId = "msg_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}"
            val timeFormatted = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            val now = System.currentTimeMillis()
            val mediaTypeStr = if (isVideo) "VIDEO" else MessageMediaType.IMAGE.name

            val localMsg = ChatMessageEntity(
                id = msgId,
                chatId = receiverId,
                senderName = _userProfile.value.name,
                sender_id = myId,
                isFromMe = true,
                text = caption.ifBlank { if (isVideo) "🎥 Shared Video" else "📷 Shared Photo" },
                mediaType = mediaTypeStr,
                mediaTitle = if (isVideo) "Wave Video" else "Wave Photo",
                mediaDrawableName = mediaUrl,
                timestampText = timeFormatted,
                createdAt = now,
                status = MessageStatus.SENT.name
            )

            repository.insertMessage(localMsg)

            runCatching {
                SupabaseClient.from("messages").insert(
                    mapOf(
                        "id" to msgId,
                        "sender_id" to myId,
                        "receiver_id" to receiverId,
                        "content" to caption.ifBlank { if (isVideo) "🎥 Shared Video" else "📷 Shared Photo" },
                        "media_type" to mediaTypeStr,
                        "media_url" to mediaUrl,
                        "media_title" to if (isVideo) "Wave Video" else "Wave Photo",
                        "is_forwarded" to true,
                        "share_link_id" to java.util.UUID.randomUUID().toString()
                    )
                )
            }

            showToast("Forwarded to chat! ↗️")
        }
    }

    suspend fun refreshWaveRoom() {
        runCatching {
            repository.syncTabFromSupabase(MegaBottomTab.WAVES)
        }
    }

    val targetWaveIdToOpen = MutableStateFlow<String?>(null)

    fun openWaveRoom(waveId: String) {
        targetWaveIdToOpen.value = waveId
        selectTab(MegaBottomTab.WAVES)
        closeChatRoom()
    }

    fun clearTargetWave() {
        targetWaveIdToOpen.value = null
    }

    private fun parseSupabaseTimestamp(raw: String?): Long {
        if (raw.isNullOrBlank()) return System.currentTimeMillis()
        return try {
            java.time.Instant.parse(raw).toEpochMilli()
        } catch (_: Exception) {
            try {
                val clean = raw.replace(" ", "T")
                val adjusted = if (clean.endsWith("+00")) clean.replace("+00", "Z") else clean
                java.time.Instant.parse(adjusted).toEpochMilli()
            } catch (_: Exception) {
                try {
                    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                        timeZone = java.util.TimeZone.getTimeZone("UTC")
                    }
                    val clean = raw.substringBefore(".").substringBefore("+").substringBefore("Z").replace(" ", "T")
                    sdf.parse(clean)?.time ?: System.currentTimeMillis()
                } catch (_: Exception) {
                    System.currentTimeMillis()
                }
            }
        }
    }
}
