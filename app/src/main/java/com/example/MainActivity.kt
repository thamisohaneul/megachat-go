package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import android.net.Uri
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.filled.Verified
import com.example.ui.screens.MegaChatPremiumBenefitsScreen
import com.example.ui.screens.PhotoViewerScreen
import com.example.ui.screens.PostDetailScreen
import com.example.ui.screens.VerificationInsightScreen
import com.example.ui.screens.VerifyWithP39PaymentScreen
import com.example.data.MessageMediaType
import com.example.data.allMedia
import com.example.ui.components.ConnectivityUiState
import com.example.ui.components.LocalConnectivityState
import com.example.ui.components.LocalMediaRetryTick
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.LinearProgressIndicator
import coil.compose.AsyncImage
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppLanguage
import com.example.data.PeepEntity
import com.example.data.LocalAppLanguage
import com.example.data.ChatThreadEntity
import com.example.data.StoryEntity
import com.megachatgo.data.EncryptedPrefs
import android.Manifest
import android.content.pm.PackageManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.util.Log
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import com.google.firebase.messaging.FirebaseMessaging
import com.example.network.SupabaseClient
import com.example.network.SupabaseAuthUser
import com.example.ui.components.FullScreenVideoNoteViewer
import com.example.ui.components.LocalChatFontSize
import com.example.ui.components.LocalHideReadReceipts
import com.example.ui.components.LocalOnInternalLinkClick
import com.example.ui.components.LocalOnMentionClick
import com.example.ui.components.MegaBottomNavigationBar
import com.example.ui.components.MegaHeadsUpNotificationOverlay
import com.example.ui.components.MegaNotificationHelper
import com.example.ui.components.StoryViewerOverlay
import com.example.ui.screens.ActiveCallScreenHost
import com.example.ui.screens.FloatingCallPiPVideo
import com.example.ui.screens.GoLiveScreen
import com.example.ui.screens.IncomingCallScreen
import com.example.ui.screens.LiveRoomScreen
import com.example.ui.screens.MinimizedCallBanner
import com.example.ui.screens.LivesScreen
import com.example.ui.screens.MegaNotificationsScreen
import com.example.ui.screens.AccountSettingsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.WavesScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.ChatsSettingsScreen
import com.example.ui.screens.EditProfileScreen
import com.example.ui.screens.HelpAndFeedbackSettingsScreen
import com.example.ui.screens.InviteFriendScreen
import com.example.ui.screens.LanguageSettingsScreen
import com.example.ui.screens.AutoSelectCountryFromLocationEffect
import com.example.ui.screens.LoggedInAccountsScreen
import com.example.data.UpdatePostEntity
import com.example.ui.screens.MegaPostDetailScreen
import com.example.ui.screens.LynoChatBubbleBoltIcon
import com.example.ui.screens.WhatsAppStyleBoltBubbleIcon
import com.example.ui.screens.MegaSearchScreen
import com.example.ui.screens.NotificationsSettingsScreen
import com.example.ui.screens.PeepsScreen
import com.example.ui.screens.PrivacySettingsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.CreateStoryScreen
import com.example.ui.screens.StoryMediaPickerScreen
import com.example.ui.screens.StorageAndDataSettingsScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MegaChatGoTheme
import com.example.viewmodel.MegaBottomTab
import com.example.viewmodel.MegaViewModel
import com.example.backup.DriveAuthInitResult
import com.example.backup.GoogleDriveAppDataClient
import com.example.network.BackupDestination
import com.example.network.BackupLocalPrefs
import com.example.services.BackupOperationMode
import com.example.services.ChatBackupForegroundService
import com.example.ui.screens.BackupDestinationScreen
import com.example.ui.screens.BackupFoundVaultScreen
import com.example.ui.screens.BackupProgressScreen
import com.example.ui.screens.ChatBackupMainScreen
import com.example.ui.screens.DeleteBackupDialog
import com.example.ui.screens.EncryptedBackupScreen
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

object MegaNavRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_CHATS = "chats"
    const val ROUTE_CHAT = "chat"
    const val ROUTE_CHAT_ROOM = "chat/{chatId}"
    const val ROUTE_PROFILE = "profile"
    const val ROUTE_UPDATES = "updates"
    const val ROUTE_CHANNELS = "channels"
    const val ROUTE_PEEPS = "peeps"
    const val ROUTE_AUTH = "auth"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_ACCOUNT_SETTINGS = "account_settings"
    const val ROUTE_PRIVACY_SETTINGS = "privacy_settings"
    const val ROUTE_PRIVACY_SETTINGS_STORY = "privacy_settings/story"
    const val ROUTE_CHATS_SETTINGS = "chats_settings"
    const val ROUTE_APPEARANCE = "appearance"
    const val ROUTE_NOTIFICATIONS_SETTINGS = "notifications_settings"
    const val ROUTE_STORAGE_SETTINGS = "storage_settings"
    const val ROUTE_LANGUAGE_SETTINGS = "language_settings"
    const val ROUTE_HELP_SETTINGS = "help_settings"
    const val ROUTE_INVITE_FRIEND = "invite_friend"
    const val ROUTE_EDIT_PROFILE = "edit_profile"
    const val ROUTE_ACCOUNTS = "accounts"
    const val ROUTE_PEEP_PROFILE = "peep_profile/{peepId}"
    const val ROUTE_SEARCH = "search"
    const val ROUTE_MEGA_PREMIUM_BENEFITS = "mega_premium_benefits"
    const val ROUTE_VERIFY_P39_PAYMENT = "verify_p39_payment"
    const val ROUTE_VERIFICATION_INSIGHT = "verification_insight"
    const val ROUTE_OWNER_INSIGHTS = "owner_insights"
    const val ROUTE_OFFICIAL_CHAT = "official_chat"
    const val ROUTE_USER_WARNINGS = "user_warnings"
    const val ROUTE_STORY_SELECT_MEDIA = "story_select_media"
    const val ROUTE_LIVE_SPECTRUM_STORY = "live_spectrum_story?mediaUris={mediaUris}&mediaType={mediaType}"
    const val ROUTE_SECURITY_ALERTS = "security_alerts"
    const val ROUTE_SECURITY_GUIDE = "security_guide"
    const val ROUTE_CHANGE_PASSWORD = "change_password"
    const val ROUTE_SET_NEW_PASSWORD = "set_new_password"
    const val ROUTE_CHAT_LOCK_SETTINGS = "chat_lock_settings"
    const val ROUTE_CHAT_BACKUP = "chat_backup"
    const val ROUTE_BACKUP_DESTINATION = "backup_destination"
    const val ROUTE_ENCRYPTED_BACKUP = "encrypted_backup"
    const val ROUTE_BACKUP_PROGRESS = "backup_progress"
    const val ROUTE_BACKUP_FOUND = "backup_found"
    const val ROUTE_MY_STREAKS = "my_streaks"
    const val ROUTE_MUTED_STREAKS = "muted_streaks"
    const val ROUTE_BADGES = "badges"
    const val ROUTE_BADGES_CLAIMABLE = "badges_claimable"
    const val ROUTE_REMINDERS = "reminders"
    const val ROUTE_ORBIT_CREATE = "orbit_create"
    const val ROUTE_ORBIT_JOIN = "orbit_join"
    const val ROUTE_ORBIT_ROOM = "orbit_room"
    const val ROUTE_ORBIT_SETTINGS = "orbit_settings"
    const val ROUTE_ORBIT_MY_ORBITS = "orbit_my_orbits"
    const val ROUTE_ORBIT_SUMMARY = "orbit_summary"
    const val ROUTE_ORBIT_REPLAY = "orbit_replay"
    const val ROUTE_PHONE_RECOVERY = "phone_recovery"
    const val ROUTE_PHONE_RECOVERY_HELP_FRIEND = "phone_recovery_help_friend"
    const val ROUTE_PHONE_RECOVERY_LIVE_MAP = "phone_recovery_live_map/{sessionId}?ownerId={ownerId}&ownerName={ownerName}&ownerHandle={ownerHandle}&ownerAvatar={ownerAvatar}"

    fun chatRoomRoute(chatId: String): String = "chat/$chatId"
    fun peepProfileRoute(peepId: String): String = "peep_profile/$peepId"
    fun liveSpectrumStoryRoute(mediaUris: List<String>, mediaType: String): String {
        val encodedUris = Uri.encode(mediaUris.joinToString(","))
        val encodedType = Uri.encode(mediaType.ifBlank { "none" })
        return "live_spectrum_story?mediaUris=$encodedUris&mediaType=$encodedType"
    }
    fun phoneRecoveryLiveMapRoute(sessionId: String, owner: com.example.recovery.TrustedOwnerItem): String {
        return "phone_recovery_live_map/${Uri.encode(sessionId)}" +
            "?ownerId=${Uri.encode(owner.ownerId)}" +
            "&ownerName=${Uri.encode(owner.fullName)}" +
            "&ownerHandle=${Uri.encode(owner.handle)}" +
            "&ownerAvatar=${Uri.encode(owner.avatarUrl)}"
    }

    fun routeForTab(tab: MegaBottomTab): String = when (tab) {
        MegaBottomTab.UPDATES -> ROUTE_UPDATES
        MegaBottomTab.WAVES -> ROUTE_CHANNELS
        MegaBottomTab.PEEPS -> ROUTE_PEEPS
        MegaBottomTab.CHATS -> ROUTE_CHATS
        MegaBottomTab.PROFILE -> ROUTE_PROFILE
    }

    fun tabForRoute(route: String?): MegaBottomTab? = when (route) {
        ROUTE_HOME, ROUTE_UPDATES -> MegaBottomTab.UPDATES
        ROUTE_CHANNELS -> MegaBottomTab.WAVES
        ROUTE_PEEPS -> MegaBottomTab.PEEPS
        ROUTE_CHATS -> MegaBottomTab.CHATS
        ROUTE_PROFILE -> MegaBottomTab.PROFILE
        else -> null
    }
}

@Serializable
object HomeRoute

@Serializable
data class ChatRoute(val chatId: String = "chat_lesego")

@Serializable
object ProfileRoute

class MainActivity : androidx.fragment.app.FragmentActivity() {
    private var safeResources: Resources? = null

    override fun getResources(): Resources {
        val base = super.getResources()
        val current = safeResources
        if (current != null && current.configuration == base.configuration) {
            return current
        }
        @Suppress("DEPRECATION")
        val wrapped = object : Resources(base.assets, base.displayMetrics, base.configuration) {
            private fun ensureValidPackageId(resid: Int) {
                val pkgId = (resid ushr 24) and 0xFF
                if (pkgId != 0x7F && pkgId != 0x01) {
                    throw NotFoundException("Unable to find resource ID #0x${Integer.toHexString(resid)}")
                }
            }

            override fun getResourceName(resid: Int): String {
                ensureValidPackageId(resid)
                return base.getResourceName(resid)
            }

            override fun getResourcePackageName(resid: Int): String {
                ensureValidPackageId(resid)
                return base.getResourcePackageName(resid)
            }

            override fun getResourceTypeName(resid: Int): String {
                ensureValidPackageId(resid)
                return base.getResourceTypeName(resid)
            }

            override fun getResourceEntryName(resid: Int): String {
                ensureValidPackageId(resid)
                return base.getResourceEntryName(resid)
            }
        }
        safeResources = wrapped
        return wrapped
    }

    private val megaViewModel: MegaViewModel by viewModels()
    val supabase = SupabaseClient
    private var isOpeningOverlaySettings: Boolean = false
    private var pendingOverlayDialogOnResume: Boolean = false
    private var lastOverlayPromptCallId: String? = null
    internal val showOverlayPermissionPromptFlow = kotlinx.coroutines.flow.MutableStateFlow(false)

    internal fun launchOverlayPermissionSettings() {
        isOpeningOverlaySettings = true
        showOverlayPermissionPromptFlow.value = false
        pendingOverlayDialogOnResume = false
        runCatching {
            val settingsIntent = Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(settingsIntent)
        }.onFailure {
            isOpeningOverlaySettings = false
        }
    }

    private var lastBackgroundedAtMs: Long = 0L

    override fun onStart() {
        super.onStart()
        megaViewModel.startPresenceTracking()
        val leftAt = lastBackgroundedAtMs
        if (leftAt > 0L) {
            val timeoutSec = megaViewModel.chatLockSettings.value?.lock_timeout_seconds ?: 30
            if ((System.currentTimeMillis() - leftAt) >= timeoutSec * 1000L) {
                megaViewModel.panicLockAllNow()
            }
            lastBackgroundedAtMs = 0L
        }
    }

    override fun onResume() {
        super.onResume()
        isOpeningOverlaySettings = false
        com.example.services.CallFloatingOverlayService.hideOverlay(this)
        if (pendingOverlayDialogOnResume) {
            pendingOverlayDialogOnResume = false
            if (megaViewModel.activeCall.value != null && !android.provider.Settings.canDrawOverlays(this)) {
                showOverlayPermissionPromptFlow.value = true
            }
        }
        megaViewModel.refreshModerationState()
        megaViewModel.refreshSecurityAlertsAndSessions()
        megaViewModel.refreshStreaksAndBadges()
        megaViewModel.loadAndSyncReminders()
        val km = getSystemService(android.app.KeyguardManager::class.java)
        if (com.example.recovery.PhoneRecoveryAlertManager.isRinging.value && (km == null || !km.isKeyguardLocked)) {
            com.example.recovery.PhoneRecoveryAlertManager.stopLoudRing(this, markDone = true)
        }
        val currentRecoveryUid = megaViewModel.userProfile.value.id
        if (megaViewModel.userProfile.value.isAuthenticated && currentRecoveryUid.isNotBlank()) {
            megaViewModel.phoneRecoveryController.onAppForegrounded(currentRecoveryUid)
        }
        com.example.seasonal.SeasonalLiveFrameManager.recomputeStates()
        com.example.seasonal.SeasonalLiveFrameManager.ensureRealtimeSubscribed(applicationContext)
        com.example.network.SupabaseClient.registerPushTokenOnAppResumeIfSessionExists(applicationContext)
        lifecycleScope.launch {
            com.example.seasonal.SeasonalLiveFrameManager.fetchAndApply(applicationContext)
            megaViewModel.evaluateMaintenanceOnEntry(allowBypassForOwnerLogin = true)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isChangingConfigurations || isOpeningOverlaySettings) return
        val callState = megaViewModel.activeCall.value ?: return
        com.example.services.NotificationForegroundService.startCallForeground(
            context = this,
            peerName = callState.chatName,
            isVideo = callState.isVideo,
            callId = callState.callId,
            roomName = callState.roomName,
            peerId = callState.peerId
        )
        megaViewModel.liveKitManager.ensureCallAudioActive()
        com.example.services.CallOverlayBridge.updateState(
            callState,
            megaViewModel.liveKitManager.roomFlow.value,
            megaViewModel.liveKitManager.localVideoTrack.value,
            megaViewModel.liveKitManager.remoteVideoTrack.value
        )
        if (android.provider.Settings.canDrawOverlays(this)) {
            com.example.services.CallFloatingOverlayService.showOverlay(this)
        } else {
            val prefs = getSharedPreferences("megachat_app_prefs", android.content.Context.MODE_PRIVATE)
            val alreadyPrompted = prefs.getBoolean("has_prompted_overlay_permission", false)
            val callKey = callState.callId.ifBlank { callState.roomName }
            if (!alreadyPrompted && lastOverlayPromptCallId != callKey) {
                prefs.edit().putBoolean("has_prompted_overlay_permission", true).apply()
                lastOverlayPromptCallId = callKey
                pendingOverlayDialogOnResume = true
                runCatching {
                    android.widget.Toast.makeText(
                        this,
                        "Allow MegaChat Go to show floating call over other apps",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        com.example.ui.components.releaseActiveExoPlayer()
        if (!isChangingConfigurations) {
            lastBackgroundedAtMs = System.currentTimeMillis()
            megaViewModel.setUserRecentlyLeft()
            megaViewModel.autoEndLiveIfHostBackgrounded()
            val callState = megaViewModel.activeCall.value
            if (callState != null) {
                com.example.services.NotificationForegroundService.startCallForeground(
                    context = this,
                    peerName = callState.chatName,
                    isVideo = callState.isVideo,
                    callId = callState.callId,
                    roomName = callState.roomName,
                    peerId = callState.peerId
                )
                megaViewModel.liveKitManager.ensureCallAudioActive()
                val room = megaViewModel.liveKitManager.roomFlow.value
                val localTrack = megaViewModel.liveKitManager.localVideoTrack.value
                val remoteTrack = megaViewModel.liveKitManager.remoteVideoTrack.value
                com.example.services.CallOverlayBridge.updateState(callState, room, localTrack, remoteTrack)
                if (android.provider.Settings.canDrawOverlays(this)) {
                    com.example.services.CallFloatingOverlayService.showOverlay(this)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) {
            com.example.seasonal.SeasonalLiveFrameManager.unsubscribeRealtime()
            megaViewModel.setUserRecentlyLeft()
            megaViewModel.autoEndLiveIfHostBackgrounded()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val startupLanguage = com.example.data.AppLanguage.fromCodeOrName(
            com.example.data.LanguagePreferencesDataStore.getSavedLanguageCodeSync(this)
        )
        com.example.data.LanguagePreferencesDataStore.applyLocale(this, startupLanguage)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.decorView.importantForContentCapture =
                View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        }
        MegaNotificationHelper.ensureChannels(this)
        com.example.ui.components.MegaCallNotificationHelper.ensureCallChannels(this)
        com.example.telecom.MegaCallTelecomManager.ensurePhoneAccountRegistered(this)
        

        com.example.maintenance.MaintenanceManager.hydrate(this)
        com.example.seasonal.SeasonalLiveFrameManager.hydrate(this)
        com.example.ui.components.SecurityAlertNotificationHelper.ensureChannel(this)
        val handledResetDeepLink = handlePasswordResetIntent(intent)
        val handledSecurityAlertPush = if (handledResetDeepLink) false else handleSecurityAlertPushIntent(intent)
        val handledBroadcastDetails = if (handledResetDeepLink || handledSecurityAlertPush) true else handleBroadcastPushIntent(intent)
        val handledMuteFallback = if (!handledResetDeepLink && intent?.getStringExtra("notification_action") == "open_mute_sheet") {
            megaViewModel.requestOpenMuteSheet(
                peerId = intent.getStringExtra("peer_id").orEmpty(),
                chatId = intent.getStringExtra("chat_id").orEmpty(),
                peerName = intent.getStringExtra("sender_name").orEmpty()
            )
            true
        } else false
        val rawInitialDeepLink: String? = when {
            handledResetDeepLink -> null
            handledSecurityAlertPush -> "/security_alerts"
            handledBroadcastDetails -> null
            handledMuteFallback -> null
            else -> parseIntentToInternalLink(intent)
        }
        val initialDeepLink: String? = when (rawInitialDeepLink) {
            "/notifications" -> {
                megaViewModel.triggerOpenNotifications()
                null
            }
            "/owner_impersonation_reports" -> {
                megaViewModel.triggerOpenOwnerReports()
                null
            }
            "/maintenance_details" -> {
                megaViewModel.triggerOpenMaintenanceDetailsFromPush()
                null
            }
            "/maintenance_check" -> {
                null
            }
            "/banned" -> {
                megaViewModel.showBannedScreenFromIntent(
                    bannedUntil = intent?.getStringExtra("banned_until"),
                    reason = intent?.getStringExtra("moderation_body")
                )
                null
            }
            "backup_progress" -> {
                megaViewModel.triggerOpenBackupProgress()
                null
            }
            else -> {
                if (rawInitialDeepLink?.startsWith("unhandled_path:") == true) {
                    val unhandledPath = rawInitialDeepLink.removePrefix("unhandled_path:").ifBlank { "/" }
                    android.util.Log.w("DeepLink", "Unhandled https/app link path on cold start: $unhandledPath")
                    megaViewModel.showToast("This link path is not handled in the app ($unhandledPath)")
                    null
                } else {
                    rawInitialDeepLink
                }
            }
        }
        megaViewModel.handleIncomingCallIntent(intent)
        megaViewModel.handleIncomingLiveIntent(intent)
        megaViewModel.handleNotificationActionIntent(intent)
        megaViewModel.handleReminderNotificationIntent(intent)
        val initialOrbitPushTap = extractOrbitPushTapPayload(intent)

        setContent {
            MegaChatGoApp(
                megaViewModel = megaViewModel,
                initialDeepLink = if (initialOrbitPushTap != null) "" else (initialDeepLink ?: ""),
                warmDeepLinkSignal = warmDeepLinkSignal.value,
                initialOrbitPushTap = initialOrbitPushTap,
                warmOrbitPushTapSignal = warmOrbitPushTapSignal.value
            )
        }

        // Create channel for status panel
        val channel = NotificationChannel("megachat_all", "MegaChat Go", NotificationManager.IMPORTANCE_HIGH)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun extractDeepLinkFromIntent(intent: android.content.Intent?): String? =
        extractDeepLinkStringFromIntent(intent)

    internal fun parseIntentToInternalLink(intent: android.content.Intent?): String? =
        resolveIntentToInternalLink(
            intent = intent,
            resolveFallbackChat = {
                resolveNotificationChatFallbackLink(
                    intent = intent,
                    myUserId = EncryptedPrefs(this).get("current_uid").orEmpty()
                        .ifBlank { SupabaseClient.currentAuthUserId().orEmpty() }
                )
            }
        )

    fun parseDeepLinkToCommand(rawLink: String?): String {
        if (rawLink.isNullOrBlank()) return ""
        val clean = rawLink.trim()
        return when {
            clean.startsWith("s:") || clean.startsWith("post:") -> clean
            clean.startsWith("/p/") || clean.startsWith("/share/") || clean.startsWith("/s/") -> {
                val shareId = clean.removePrefix("/p/").removePrefix("/share/").removePrefix("/s/").substringBefore("?").trim()
                if (shareId.isNotBlank()) "s:$shareId" else ""
            }
            clean == "/messages" || clean.startsWith("/messages") || clean == "/chats" -> "/messages"
            clean.startsWith("/@") -> {
                clean.removePrefix("/@").substringBefore("/").lowercase().trim()
            }
            clean.startsWith("/user/") -> {
                clean.removePrefix("/user/").substringBefore("/").lowercase().trim()
            }
            clean.startsWith("@") -> {
                clean.removePrefix("@").substringBefore("/").lowercase().trim()
            }
            else -> clean
        }
    }

    fun savePushToken() {
        SupabaseClient.savePushToken(this)
    }

    private fun handleBroadcastPushIntent(intent: android.content.Intent?): Boolean {
        if (intent == null) return false
        val openScreen = intent.getStringExtra("open_screen")?.trim().orEmpty()
        val bType = intent.getStringExtra("broadcast_type")?.trim()?.lowercase().orEmpty()
        val bTitle = intent.getStringExtra("broadcast_title")?.trim().orEmpty()
        val bBody = intent.getStringExtra("broadcast_body")?.trim().orEmpty()
        val bTag = intent.getStringExtra("broadcast_tag")?.trim().orEmpty()
        val bTs = intent.getLongExtra("broadcast_timestamp", 0L).takeIf { it > 0L } ?: System.currentTimeMillis()
        if (com.example.maintenance.MaintenanceManager.isBroadcastPushType(bType) && (bTitle.isNotBlank() || bBody.isNotBlank())) {
            val rec = com.example.maintenance.BroadcastRecord(
                id = bTag.ifBlank { "broadcast_${bType}_${(bTitle + bBody).hashCode()}" },
                title = bTitle.ifBlank { "MegaChat Go" },
                body = bBody,
                type = bType,
                tag = bTag.ifBlank { "broadcast_${bType}_${(bTitle + bBody).hashCode()}" },
                timestampMs = bTs,
                isRead = false
            )
            com.example.maintenance.MaintenanceManager.saveBroadcast(this, rec)
            com.example.maintenance.MaintenanceManager.triggerBroadcastPopupIfNew(this, rec)
        }
        val deepLinkExtra = intent.getStringExtra("deep_link")?.trim().orEmpty()
        if (openScreen.equals("maintenance_details", ignoreCase = true) ||
            deepLinkExtra == "/maintenance_details" ||
            deepLinkExtra == "maintenance_details"
        ) {
            megaViewModel.triggerOpenMaintenanceDetailsFromPush()
            return true
        }
        if (openScreen.equals("open_app", ignoreCase = true) ||
            deepLinkExtra == "/maintenance_check" ||
            deepLinkExtra == "maintenance_check"
        ) {
            lifecycleScope.launch {
                megaViewModel.evaluateMaintenanceOnEntry(showToastIfBlocked = false)
            }
            return true
        }
        return false
    }

    private fun handlePasswordResetIntent(intent: android.content.Intent?): Boolean {
        val uri = intent?.data ?: return false
        if (!com.example.network.SecurityAuthApi.isResetPasswordUri(uri)) return false
        val parsed = com.example.network.SecurityAuthApi.parseResetPasswordUri(uri)
        megaViewModel.setPendingPasswordResetLink(parsed)
        return true
    }

    private fun handleSecurityAlertPushIntent(intent: android.content.Intent?): Boolean {
        val deepLinkExtra = intent?.getStringExtra("deep_link").orEmpty()
        val typeExtra = intent?.getStringExtra("type").orEmpty()
        if (deepLinkExtra == "/security_alerts" || deepLinkExtra == "security_alerts" || typeExtra == "security_alert") {
            val alertId = intent?.getStringExtra("highlight_alert_id")
            megaViewModel.setHighlightSecurityAlertId(alertId)
            return true
        }
        return false
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (handlePasswordResetIntent(intent)) {
            return
        }
        if (handleSecurityAlertPushIntent(intent)) {
            megaViewModel.triggerOpenSecurityAlerts(intent.getStringExtra("highlight_alert_id"))
            return
        }
        if (handleBroadcastPushIntent(intent)) {
            return
        }
        if (intent.getStringExtra("notification_action") == "open_mute_sheet") {
            megaViewModel.requestOpenMuteSheet(
                peerId = intent.getStringExtra("peer_id").orEmpty(),
                chatId = intent.getStringExtra("chat_id").orEmpty(),
                peerName = intent.getStringExtra("sender_name").orEmpty()
            )
            return
        }
        val orbitTap = extractOrbitPushTapPayload(intent)
        if (orbitTap != null) {
            warmOrbitPushTapSignal.value = System.nanoTime() to orbitTap
            return
        }
        if (megaViewModel.handleIncomingCallIntent(intent) ||
            megaViewModel.handleIncomingLiveIntent(intent) ||
            megaViewModel.handleNotificationActionIntent(intent) ||
            megaViewModel.handleReminderNotificationIntent(intent)
        ) {
            return
        }
        val link = parseIntentToInternalLink(intent)
        if (link == "/notifications") {
            megaViewModel.triggerOpenNotifications()
            return
        }
        if (link == "/owner_impersonation_reports") {
            megaViewModel.triggerOpenOwnerReports()
            return
        }
        if (link == "/banned") {
            megaViewModel.showBannedScreenFromIntent(
                bannedUntil = intent.getStringExtra("banned_until"),
                reason = intent.getStringExtra("moderation_body")
            )
            return
        }
        if (link == "backup_progress") {
            megaViewModel.triggerOpenBackupProgress()
            return
        }
        if (link?.startsWith("unhandled_path:") == true) {
            val unhandledPath = link.removePrefix("unhandled_path:").ifBlank { "/" }
            android.util.Log.w("DeepLink", "Unhandled https/app link path on warm start: $unhandledPath")
            megaViewModel.showToast("This link path is not handled in the app ($unhandledPath)")
            return
        }
        if (link != null) {
            lifecycleScope.launch {
                val blocked = megaViewModel.evaluateMaintenanceOnEntry(showToastIfBlocked = true)
                if (blocked) return@launch
                val isAuth = megaViewModel.userProfile.value.isAuthenticated ||
                    !EncryptedPrefs(this@MainActivity).get("current_uid").isNullOrEmpty()
                if (com.example.orbit.OrbitInviteCodeHelper.isOrbitLinkString(link) ||
                    link.equals("orbit", ignoreCase = true)
                ) {
                    if (isAuth) {
                        warmDeepLinkSignal.value = System.nanoTime() to link
                    } else {
                        megaViewModel.setPendingDeepLink(link)
                        megaViewModel.triggerOpenAuthForDeepLink()
                        megaViewModel.showToast("Please sign in or sign up to join Orbit 🔒")
                    }
                    return@launch
                }
                if (isAuth) {
                    megaViewModel.handleDeepLink(link)
                } else {
                    megaViewModel.setPendingDeepLink(link)
                    megaViewModel.triggerOpenAuthForDeepLink()
                    megaViewModel.showToast("Please log in first to view this content 🔒")
                }
            }
        }
    }

    private val warmDeepLinkSignal = androidx.compose.runtime.mutableStateOf<Pair<Long, String>?>(null)
    private val warmOrbitPushTapSignal = androidx.compose.runtime.mutableStateOf<Pair<Long, OrbitPushTapPayload>?>(null)

    companion object {
        fun extractDeepLinkStringFromIntent(intent: Intent?): String? {
            intent?.getStringExtra("megachat_deep_link")?.let { if (it.isNotBlank()) return it }
            intent?.getStringExtra("deep_link")?.let { if (it.isNotBlank()) return it }
            intent?.getStringExtra("link_url")?.let { if (it.isNotBlank()) return it }
            intent?.getStringExtra("linkUrl")?.let { if (it.isNotBlank()) return it }
            intent?.data?.let { uri ->
                if (com.example.orbit.OrbitInviteCodeHelper.isOrbitUri(uri)) {
                    val code = com.example.orbit.OrbitInviteCodeHelper.extractCode(uri.toString())
                    return if (code.isNotBlank()) "orbit/$code" else "orbit"
                }
                val postIdParam = uri.getQueryParameter("post_id")?.takeIf { it.isNotBlank() }
                    ?: uri.fragment?.substringAfter("post=", "")?.takeIf { it.isNotBlank() }
                val schemeLower = uri.scheme?.lowercase().orEmpty()
                if (schemeLower == "megachat" || schemeLower == "megachatgo" || schemeLower == "megachat-go") {
                    val host = uri.host.orEmpty()
                    val path = uri.path.orEmpty()
                    val base = "/$host$path".replace("//", "/")
                    return if (!postIdParam.isNullOrBlank() && (base.startsWith("/wave/") || base.startsWith("/join/"))) {
                        "$base#post=$postIdParam"
                    } else base
                }
                val path = uri.path
                if (!path.isNullOrBlank()) {
                    return if (!postIdParam.isNullOrBlank() && (path.startsWith("/wave/") || path.startsWith("/join/"))) {
                        "$path#post=$postIdParam"
                    } else path
                }
            }
            return null
        }

        fun isExternalAppLinkIntent(intent: Intent?): Boolean {
            if (intent?.action != Intent.ACTION_VIEW) return false
            val uri = intent.data ?: return false
            val scheme = uri.scheme?.lowercase().orEmpty()
            val host = uri.host?.lowercase().orEmpty()
            return ((scheme == "https" || scheme == "http") &&
                (host == "megachat-go.vercel.app" || host == "thamisohaneul.github.io")) ||
                scheme == "megachat-go" || scheme == "megachat" || scheme == "megachatgo"
        }

        fun resolveIntentToInternalLink(
            intent: Intent?,
            resolveFallbackChat: () -> String? = { null }
        ): String? {
            return runCatching {
                val rawPath = extractDeepLinkStringFromIntent(intent)?.trim().orEmpty()
                val intentUri = intent?.data
                val isExternalLink = isExternalAppLinkIntent(intent)
                if (rawPath.isBlank() || rawPath == "/") {
                    val extraWaveId = (intent?.getStringExtra("wave_id") ?: intent?.getStringExtra("waveId"))?.trim().orEmpty()
                    if (extraWaveId.isNotBlank()) {
                        val notifAction = intent?.getStringExtra("notification_action").orEmpty().trim()
                        val extraPostId = if (notifAction.equals("view_wave", ignoreCase = true)) {
                            (intent?.getStringExtra("post_id") ?: intent?.getStringExtra("postId"))?.trim().orEmpty()
                        } else ""
                        return@runCatching if (extraPostId.isNotBlank()) "/wave/$extraWaveId#post=$extraPostId" else "/wave/$extraWaveId"
                    }
                    val fallbackChatLink = resolveFallbackChat()
                    if (!fallbackChatLink.isNullOrBlank()) {
                        return@runCatching fallbackChatLink
                    }
                    if (isExternalLink) {
                        return@runCatching "unhandled_path:${intentUri?.path.orEmpty().ifBlank { "/" }}"
                    }
                    return@runCatching null
                }
                val rawNormalized = if (rawPath.startsWith("http://", ignoreCase = true) || rawPath.startsWith("https://", ignoreCase = true)) {
                    runCatching {
                        val parsed = android.net.Uri.parse(rawPath)
                        val basePath = parsed.path.orEmpty()
                        val postParam = parsed.getQueryParameter("post_id")?.takeIf { it.isNotBlank() }
                            ?: parsed.fragment?.substringAfter("post=", "")?.takeIf { it.isNotBlank() }
                        if (!postParam.isNullOrBlank() && (basePath.startsWith("/wave/") || basePath.startsWith("/join/"))) {
                            "$basePath#post=$postParam"
                        } else basePath
                    }.getOrDefault(rawPath)
                } else {
                    rawPath
                }
                val path = if (rawNormalized.startsWith("/megachat-go/", ignoreCase = true) &&
                    !rawNormalized.startsWith("/megachat-go/orbit", ignoreCase = true)
                ) {
                    rawNormalized.removePrefix("/megachat-go").ifBlank { "/" }
                } else if (rawNormalized.equals("/megachat-go", ignoreCase = true)) {
                    "/"
                } else {
                    rawNormalized
                }
                val notifAction = intent?.getStringExtra("notification_action")?.trim().orEmpty()
                if (notifAction.equals("view_insight", ignoreCase = true)) {
                    return@runCatching "verification_insight"
                }
                if (notifAction.equals("view_profile", ignoreCase = true)) {
                    return@runCatching "self_profile"
                }
                if (notifAction.equals("view_badge", ignoreCase = true)) {
                    return@runCatching "badges_claimable"
                }
                if (notifAction.equals("renew", ignoreCase = true) || notifAction.equals("renew_premium", ignoreCase = true)) {
                    return@runCatching "renew_premium"
                }
                val resolved: String? = when {
                    rawPath.startsWith("orbit/", ignoreCase = true) || path.startsWith("/orbit/", ignoreCase = true) -> {
                        val candidate = when {
                            rawPath.startsWith("orbit/", ignoreCase = true) -> rawPath.substringAfter("/")
                            rawPath.startsWith("/orbit/", ignoreCase = true) -> rawPath.substringAfter("/orbit/")
                            else -> rawPath
                        }
                        val extracted = com.example.orbit.OrbitInviteCodeHelper.extractCode(candidate)
                        val code = if (extracted.startsWith("orbit/", ignoreCase = true)) {
                            extracted.substringAfter("/")
                        } else {
                            extracted
                        }.trim()
                        if (code.isNotBlank() && !code.equals("orbit", ignoreCase = true)) "orbit/$code" else "orbit"
                    }
                    rawPath.equals("orbit", ignoreCase = true) || path.equals("/orbit", ignoreCase = true) -> "orbit"
                    path == "/badges_claimable" || path == "badges_claimable" -> "badges_claimable"
                    path == "/badges" || path == "badges" -> "badges"
                    path == "/my_streaks" || path == "my_streaks" -> "my_streaks"
                    path == "/backup_progress" || path == "backup_progress" -> "backup_progress"
                    path == "/notifications_settings" || path == "notifications_settings" -> "notifications_settings"
                    path == "/verification_insight" || path == "verification_insight" -> "verification_insight"
                    path == "/renew_premium" || path == "renew_premium" -> "renew_premium"
                    path == "/profile" || path == "profile" -> "self_profile"
                    path.contains("/@") && path.contains("/p/") -> {
                        val postId = path.substringAfter("/p/").substringBefore("/").substringBefore("?").trim()
                        if (postId.isNotBlank()) "post/$postId" else null
                    }
                    path.startsWith("/@") -> {
                        val username = path.removePrefix("/").trimStart('@').substringBefore("/").substringBefore("?").trim()
                        if (username.isNotBlank()) "profile/$username" else null
                    }
                    path.startsWith("/user/") -> {
                        val username = path.removePrefix("/user/").substringBefore("/").substringBefore("?").trim()
                        if (username.isNotBlank()) "profile/$username" else null
                    }
                    path.startsWith("/profile/") -> {
                        val username = path.removePrefix("/profile/").substringBefore("/").substringBefore("?").trim()
                        if (username.isNotBlank()) "profile/$username" else null
                    }
                    path.startsWith("/p/") -> {
                        val postId = path.removePrefix("/p/").substringBefore("/").substringBefore("?").trim()
                        if (postId.isNotBlank()) "post/$postId" else null
                    }
                    path.startsWith("/post/") -> {
                        val postId = path.removePrefix("/post/").substringBefore("/").substringBefore("?").trim()
                        if (postId.isNotBlank()) "post/$postId" else null
                    }
                    path.startsWith("/s/") || path.startsWith("/share/") -> {
                        val shareId = path.removePrefix("/s/").removePrefix("/share/").substringBefore("/").substringBefore("?").trim()
                        if (shareId.isNotBlank()) "post/$shareId" else null
                    }
                    path.startsWith("/wave/") || path.startsWith("/join/") -> {
                        val waveSegment = path.removePrefix("/wave/").removePrefix("/join/")
                        val postFragment = waveSegment.substringAfter("#post=", "").substringBefore("&").trim()
                        val waveId = waveSegment.substringBefore("#").substringBefore("/").substringBefore("?").trim()
                        if (waveId.isNotBlank()) {
                            if (postFragment.isNotBlank()) "/wave/$waveId#post=$postFragment" else "/wave/$waveId"
                        } else null
                    }
                    path.startsWith("/live/") -> {
                        val liveId = path.removePrefix("/live/").substringBefore("/").substringBefore("?").trim()
                        if (liveId.isNotBlank()) "/live/$liveId" else null
                    }
                    path.startsWith("/story/") -> {
                        val storyId = path.removePrefix("/story/").substringBefore("/").substringBefore("?").trim()
                        if (storyId.isNotBlank()) "/story/$storyId" else null
                    }
                    path.startsWith("/chat/") -> {
                        val chatId = path.removePrefix("/chat/").substringBefore("/").substringBefore("?").trim()
                        if (chatId.isNotBlank()) "/chat/$chatId" else null
                    }
                    path.startsWith("/messages") || path.startsWith("/chats") -> "messages"
                    else -> null
                }
                if (resolved == null && isExternalLink) {
                    "unhandled_path:${intentUri?.path.orEmpty().ifBlank { path.ifBlank { "/" } }}"
                } else {
                    resolved
                }
            }.getOrNull()
        }

        fun createAcceptCallIntent(
            context: android.content.Context,
            callId: String,
            callerId: String,
            callerName: String,
            callerAvatar: String,
            callType: String,
            roomName: String
        ): Intent {
            return Intent(context.applicationContext, MainActivity::class.java).apply {
                action = "ACCEPT"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("call_action", "accept_call")
                putExtra("call_id", callId)
                putExtra("caller_id", callerId)
                putExtra("caller_name", callerName)
                putExtra("caller_avatar", callerAvatar)
                putExtra("avatar_url", callerAvatar)
                putExtra("call_type", callType)
                putExtra("room_name", roomName)
                putExtra("type", "call")
                putExtra("mode", "incoming")
            }
        }

        fun resolveNotificationChatFallbackLink(intent: Intent?, myUserId: String): String? {
            if (intent == null) return null
            val extraChatId = (intent.getStringExtra("chat_id") ?: intent.getStringExtra("chatId"))?.trim().orEmpty()
            if (extraChatId.isNotBlank()) return "/chat/$extraChatId"

            val rawType = intent.getStringExtra("type")?.trim()?.lowercase().orEmpty()
            val isNonChat = rawType == "wave" ||
                rawType == "wave_mention" ||
                rawType == "post" ||
                rawType == "new_post" ||
                rawType == "live" ||
                rawType == "live_stream" ||
                rawType == "orbit_live" ||
                rawType == "verified" ||
                rawType == "verification" ||
                rawType == "verify_reminder" ||
                rawType == "warning" ||
                rawType == "banned"
            if (isNonChat) return null

            val peerId = (intent.getStringExtra("peer_user_id")
                ?: intent.getStringExtra("sender_id")
                ?: intent.getStringExtra("senderId"))
                ?.trim()
                .orEmpty()
            val cleanMyId = myUserId.trim()
            if (peerId.isNotBlank() && cleanMyId.isNotBlank()) {
                val s1 = SupabaseClient.ensureValidUuidString(cleanMyId)
                val s2 = SupabaseClient.ensureValidUuidString(peerId)
                return "/chat/chat_${listOf(s1, s2).sorted().joinToString("_")}"
            }
            return null
        }

        fun createJoinLiveIntent(
            context: android.content.Context,
            liveId: String,
            roomName: String,
            hostId: String,
            hostName: String,
            hostAvatar: String,
            title: String
        ): Intent {
            return Intent(context.applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (liveId.isNotBlank()) {
                    data = android.net.Uri.parse("https://megachat-go.vercel.app/live/$liveId")
                    putExtra("deep_link", "/live/$liveId")
                    putExtra("link_url", "/live/$liveId")
                }
                putExtra("type", "live")
                putExtra("live_action", "join_live")
                putExtra("live_id", liveId)
                putExtra("room_name", roomName)
                putExtra("host_id", hostId)
                putExtra("host_name", hostName)
                putExtra("host_avatar", hostAvatar)
                putExtra("live_title", title)
            }
        }

        fun createJoinOrbitIntent(
            context: android.content.Context,
            orbitId: String,
            code: String,
            deepLink: String,
            url: String,
            notificationTag: String,
            notificationId: Int,
            orbitType: String = "open",
            hostId: String = "",
            hostAvatarUrl: String = ""
        ): Intent {
            return Intent(context.applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                val preferredUriStr = deepLink.takeIf { it.isNotBlank() }
                    ?: if (code.isNotBlank()) "https://thamisohaneul.github.io/megachat-go/orbit/?code=$code"
                    else if (orbitId.isNotBlank()) "https://thamisohaneul.github.io/megachat-go/orbit/?orbit_id=$orbitId"
                    else url.takeIf { it.isNotBlank() }
                if (!preferredUriStr.isNullOrBlank()) {
                    runCatching { data = android.net.Uri.parse(preferredUriStr) }
                }
                putExtra("type", "orbit_live")
                putExtra("click_action", "OPEN_ORBIT")
                putExtra("orbit_id", orbitId)
                putExtra("invite_code", code)
                putExtra("code", code)
                putExtra("orbit_type", orbitType)
                if (hostId.isNotBlank()) putExtra("host_id", hostId)
                if (hostAvatarUrl.isNotBlank()) putExtra("host_avatar_url", hostAvatarUrl)
                putExtra("deep_link", deepLink)
                putExtra("url", url)
                putExtra("notification_tag", notificationTag)
                putExtra("notification_id", notificationId)
            }
        }

        fun extractOrbitPushTapPayload(intent: Intent?): OrbitPushTapPayload? {
            if (intent == null) return null
            val rawType = intent.getStringExtra("type")?.trim().orEmpty()
            val clickAction = intent.getStringExtra("click_action")?.trim().orEmpty()
            val rawOrbitId = (intent.getStringExtra("orbit_id")
                ?: intent.getStringExtra("orbitId")
                ?: intent.getStringExtra("room_id")).orEmpty().trim()
            val rawDeepLink = (intent.getStringExtra("deep_link")
                ?: intent.getStringExtra("deepLink")
                ?: intent.getStringExtra("link_url")
                ?: intent.getStringExtra("linkUrl")).orEmpty().trim()
            val rawUrl = (intent.getStringExtra("url") ?: intent.data?.toString()).orEmpty().trim()
            val hasOrbitLinkExtra = com.example.orbit.OrbitInviteCodeHelper.isOrbitLinkString(rawDeepLink) ||
                com.example.orbit.OrbitInviteCodeHelper.isOrbitLinkString(rawUrl)
            val isOrbitTap = rawType.equals("orbit_live", ignoreCase = true) ||
                rawType.equals("orbit_started", ignoreCase = true) ||
                clickAction.equals("OPEN_ORBIT", ignoreCase = true) ||
                rawOrbitId.isNotBlank() ||
                (rawType.isBlank() && hasOrbitLinkExtra)
            if (!isOrbitTap) return null
            val rawCode = (intent.getStringExtra("invite_code") ?: intent.getStringExtra("code")).orEmpty().trim()
            val rawOrbitType = (intent.getStringExtra("orbit_type") ?: intent.getStringExtra("orbitType")).orEmpty().trim()
            val rawHostId = (intent.getStringExtra("host_id") ?: intent.getStringExtra("hostId") ?: intent.getStringExtra("sender_id")).orEmpty().trim()
            val rawHostAvatar = (intent.getStringExtra("host_avatar_url") ?: intent.getStringExtra("host_avatar") ?: intent.getStringExtra("sender_avatar")).orEmpty().trim()
            // Clear consumed extras so configuration change or resolveIntentToInternalLink won't re-trigger
            intent.removeExtra("click_action")
            intent.removeExtra("orbit_id")
            intent.removeExtra("orbitId")
            intent.removeExtra("room_id")
            intent.removeExtra("type")
            intent.removeExtra("deep_link")
            intent.removeExtra("link_url")
            return OrbitPushTapPayload(
                orbitId = rawOrbitId,
                code = rawCode,
                deepLink = rawDeepLink,
                url = rawUrl,
                orbitType = rawOrbitType,
                hostId = rawHostId,
                hostAvatarUrl = rawHostAvatar
            )
        }
    }
}

data class OrbitPushTapPayload(
    val orbitId: String,
    val code: String,
    val deepLink: String,
    val url: String,
    val orbitType: String = "open",
    val hostId: String = "",
    val hostAvatarUrl: String = ""
)

fun hasInternetConnection(context: android.content.Context): Boolean {
    return try {
        val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Exception) {
        true
    }
}

@Composable
fun MegaChatGoApp(
    megaViewModel: MegaViewModel = viewModel(),
    navController: NavHostController = rememberNavController(),
    initialDeepLink: String = "",
    warmDeepLinkSignal: Pair<Long, String>? = null,
    initialOrbitPushTap: OrbitPushTapPayload? = null,
    warmOrbitPushTapSignal: Pair<Long, OrbitPushTapPayload>? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        var skipInitialStart = true
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START) {
                if (skipInitialStart) {
                    skipInitialStart = false
                } else {
                    megaViewModel.onAppForegroundResume()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val selectedTab by megaViewModel.selectedTab.collectAsStateWithLifecycle()
    val refreshingTabs by megaViewModel.refreshingTabs.collectAsStateWithLifecycle()
    val activeChatId by megaViewModel.activeChatId.collectAsStateWithLifecycle()
    val showAuthScreen by megaViewModel.showAuthScreen.collectAsStateWithLifecycle()
    val userProfile by megaViewModel.userProfile.collectAsStateWithLifecycle()
    val launchGiftSettings by megaViewModel.launchGiftSettings.collectAsStateWithLifecycle()
    val showLaunchGiftScreen by megaViewModel.showLaunchGiftScreen.collectAsStateWithLifecycle()
    val officialProfile by megaViewModel.officialProfile.collectAsStateWithLifecycle()
    val officialSettings by megaViewModel.officialSettings.collectAsStateWithLifecycle()
    val officialAnnouncements by megaViewModel.officialAnnouncements.collectAsStateWithLifecycle()
    val officialReactions by megaViewModel.officialReactions.collectAsStateWithLifecycle()
    val officialViewCounts by megaViewModel.officialViewCounts.collectAsStateWithLifecycle()
    val officialForwardCounts by megaViewModel.officialForwardCounts.collectAsStateWithLifecycle()
    val officialMuteState by megaViewModel.officialMuteState.collectAsStateWithLifecycle()
    val megaAiQuota by megaViewModel.megaAiQuota.collectAsStateWithLifecycle()
    val savedAccounts by megaViewModel.savedAccounts.collectAsStateWithLifecycle()
    val securityAlerts by megaViewModel.securityAlerts.collectAsStateWithLifecycle()
    val deviceSessions by megaViewModel.deviceSessions.collectAsStateWithLifecycle()
    val unhandledSecurityAlertsCount by megaViewModel.unhandledSecurityAlertsCount.collectAsStateWithLifecycle()
    val securityAlertsRefreshing by megaViewModel.securityAlertsRefreshing.collectAsStateWithLifecycle()
    val currentDeviceId by megaViewModel.currentDeviceId.collectAsStateWithLifecycle()
    val promptLocationPermissionOnLogin by megaViewModel.promptLocationPermissionOnLogin.collectAsStateWithLifecycle()
    val forcedLogoutDialogVisible by megaViewModel.forcedLogoutDialogVisible.collectAsStateWithLifecycle()
    val pendingPasswordResetLink by megaViewModel.pendingPasswordResetLink.collectAsStateWithLifecycle()
    val highlightSecurityAlertId by megaViewModel.highlightSecurityAlertId.collectAsStateWithLifecycle()
    val chatLockRows by megaViewModel.chatLockRows.collectAsStateWithLifecycle()
    val chatLockSettings by megaViewModel.chatLockSettings.collectAsStateWithLifecycle()
    val chatDeletions by megaViewModel.chatDeletions.collectAsStateWithLifecycle()
    val mutedChats by megaViewModel.mutedChats.collectAsStateWithLifecycle()
    val chatDisappearingRows by megaViewModel.chatDisappearingRows.collectAsStateWithLifecycle()
    val pendingMuteSheetTarget by megaViewModel.pendingMuteSheetTarget.collectAsStateWithLifecycle()
    val chatBackupRow by megaViewModel.chatBackupRow.collectAsStateWithLifecycle()
    val showBackupFoundVaultPrompt by megaViewModel.showBackupFoundVaultPrompt.collectAsStateWithLifecycle()
    val backupServiceUiState by ChatBackupForegroundService.uiState.collectAsStateWithLifecycle()
    val pendingReminderOpen by megaViewModel.pendingReminderOpen.collectAsStateWithLifecycle()
    val activeOwnerRecoverySession by megaViewModel.phoneRecoveryController.activeOwnerSession.collectAsStateWithLifecycle()
    val isRecoveryRinging by com.example.recovery.PhoneRecoveryAlertManager.isRinging.collectAsStateWithLifecycle()
    val activeLostRecoveryOverlay by com.example.recovery.PhoneRecoveryAlertManager.activeLostOverlay.collectAsStateWithLifecycle()

    var showLoginLocationDialog by remember { mutableStateOf(false) }
    val loginLocationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            com.example.network.SecurityAuthApi.hasLocationPermission(context)
        megaViewModel.syncCurrentDeviceLocationAfterPermissionResult(granted)
    }

    LaunchedEffect(promptLocationPermissionOnLogin, userProfile.isAuthenticated) {
        if (promptLocationPermissionOnLogin && userProfile.isAuthenticated) {
            megaViewModel.consumeLoginLocationPrompt()
            if (com.example.network.SecurityAuthApi.hasLocationPermission(context)) {
                megaViewModel.syncCurrentDeviceLocationAfterPermissionResult(true)
            } else if (!com.example.network.SecurityAuthApi.wasSessionLocationPromptShown(context)) {
                showLoginLocationDialog = true
            } else {
                megaViewModel.syncCurrentDeviceLocationAfterPermissionResult(false)
            }
        }
    }

    var isAuthorizingDrive by remember { mutableStateOf(false) }

    fun handleDriveAccessToken(token: String) {
        coroutineScope.launch {
            val profileRes = GoogleDriveAppDataClient.fetchDriveUserProfile(token)
            isAuthorizingDrive = false
            profileRes.onSuccess { info ->
                BackupLocalPrefs.saveGoogleDriveSession(
                    context = context,
                    userId = userProfile.id,
                    accessToken = token,
                    email = info.email,
                    displayName = info.displayName,
                    avatarUrl = info.avatarUrl
                )
                megaViewModel.updateBackupDestination(BackupDestination.GOOGLE_DRIVE, info.email)
                megaViewModel.showToast("Connected Google Drive (${info.email})")
            }.onFailure { err ->
                megaViewModel.showToast(err.localizedMessage ?: "Could not verify Google account")
            }
        }
    }

    val driveAuthLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val activity = context.findActivity()
        if (result.resultCode == Activity.RESULT_OK && result.data != null && activity != null) {
            runCatching {
                Identity.getAuthorizationClient(activity).getAuthorizationResultFromIntent(result.data)
            }.onSuccess { authResult ->
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    handleDriveAccessToken(token)
                } else {
                    isAuthorizingDrive = false
                    megaViewModel.showToast("Google Drive access was not granted")
                }
            }.onFailure { err ->
                isAuthorizingDrive = false
                megaViewModel.showToast(err.localizedMessage ?: "Google Drive authorization failed")
            }
        } else {
            isAuthorizingDrive = false
        }
    }

    fun launchGoogleDriveAuth() {
        val activity = context.findActivity()
        if (activity == null) {
            megaViewModel.showToast("Unable to start Google Drive authorization")
            return
        }
        coroutineScope.launch {
            isAuthorizingDrive = true
            when (val res = GoogleDriveAppDataClient.requestDriveAuthorization(activity)) {
                is DriveAuthInitResult.Authorized -> handleDriveAccessToken(res.accessToken)
                is DriveAuthInitResult.NeedsResolution -> {
                    runCatching {
                        driveAuthLauncher.launch(IntentSenderRequest.Builder(res.pendingIntent.intentSender).build())
                    }.onFailure { err ->
                        isAuthorizingDrive = false
                        megaViewModel.showToast(err.localizedMessage ?: "Could not open Google sign-in")
                    }
                }
                is DriveAuthInitResult.Failed -> {
                    isAuthorizingDrive = false
                    megaViewModel.showToast(res.message)
                }
            }
        }
    }

    val appPrefs = remember(context) {
        context.getSharedPreferences("megachat_app_prefs", android.content.Context.MODE_PRIVATE)
    }
    val hasPromptedNotification = remember {
        mutableStateOf(appPrefs.getBoolean("has_prompted_notification_permission", false))
    }
    val showFullScreenIntentDialog = remember { mutableStateOf(false) }

    fun checkFullScreenIntentFirstOpen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = context.getSystemService(NotificationManager::class.java)
            val canFullScreen = runCatching { nm?.canUseFullScreenIntent() ?: true }.getOrDefault(true)
            val alreadyPrompted = appPrefs.getBoolean("has_prompted_full_screen_intent", false)
            if (!canFullScreen && !alreadyPrompted) {
                appPrefs.edit().putBoolean("has_prompted_full_screen_intent", true).apply()
                showFullScreenIntentDialog.value = true
            }
        }
    }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        appPrefs.edit().putBoolean("has_prompted_notification_permission", true).apply()
        hasPromptedNotification.value = true
        if (isGranted) {
            megaViewModel.showToast("Notifications enabled! 🔔")
            if (userProfile.isAuthenticated) {
                megaViewModel.registerCurrentDevicePushToken(userProfile.id.takeIf { it.isNotBlank() }, source = "notif_perm_granted")
            }
            MegaNotificationHelper.postAppNotification(
                context = context,
                title = "Lyno • MegaChat Go",
                message = "Connected • You're online ⚡",
                channelId = MegaNotificationHelper.CHANNEL_GENERAL,
                notificationId = 1001,
                showInAppHeadsUp = false
            )
        } else {
            android.util.Log.i("PUSH_REG", "POST_NOTIFICATIONS denied; push token registration remains active")
            if (userProfile.isAuthenticated) {
                megaViewModel.registerCurrentDevicePushToken(userProfile.id.takeIf { it.isNotBlank() }, source = "notif_perm_denied_ensure")
            }
        }
        checkFullScreenIntentFirstOpen()
    }

    if (showFullScreenIntentDialog.value && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        AlertDialog(
            onDismissRequest = { showFullScreenIntentDialog.value = false },
            title = { Text("Enable full-screen incoming calls") },
            text = { Text("Allow MegaChat Go to show full-screen incoming voice and video calls on your lock screen.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFullScreenIntentDialog.value = false
                        runCatching {
                            val settingsIntent = Intent(
                                android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                android.net.Uri.parse("package:${context.packageName}")
                            ).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(settingsIntent)
                        }
                    },
                    modifier = Modifier.testTag("allow_full_screen_intent_button")
                ) {
                    Text("Allow")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showFullScreenIntentDialog.value = false },
                    modifier = Modifier.testTag("dismiss_full_screen_intent_button")
                ) {
                    Text("Not now")
                }
            }
        )
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val isAlreadyGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!isAlreadyGranted) {
                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else {
                MegaNotificationHelper.postAppNotification(
                    context = context,
                    title = "Lyno • MegaChat Go",
                    message = "Connected • You're online ⚡",
                    channelId = MegaNotificationHelper.CHANNEL_GENERAL,
                    notificationId = 1001,
                    showInAppHeadsUp = false
                )
                checkFullScreenIntentFirstOpen()
            }
        } else {
            MegaNotificationHelper.postAppNotification(
                context = context,
                title = "Lyno • MegaChat Go",
                message = "Connected • You're online ⚡",
                channelId = MegaNotificationHelper.CHANNEL_GENERAL,
                notificationId = 1001,
                showInAppHeadsUp = false
            )
            checkFullScreenIntentFirstOpen()
        }
    }

    val mainChats by megaViewModel.mainChats.collectAsStateWithLifecycle()

    LaunchedEffect(userProfile.isAuthenticated, userProfile.id) {
        if (userProfile.isAuthenticated) {
            val uid = userProfile.id.ifBlank {
                // Fallback to searching saved accounts if ID is blank but authenticated
                savedAccounts.find { it.handle == userProfile.handle }?.id ?: ""
            }
            if (uid.isNotBlank()) {
                // Set online immediately
                megaViewModel.setOnlineStatus(uid)
            }
            // Always register current device FCM push token unconditionally (POST_NOTIFICATIONS denied must NOT block)
            megaViewModel.registerCurrentDevicePushToken(
                overrideUserId = uid.takeIf { it.isNotBlank() },
                source = "session_restore"
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasNotifPerm = androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasNotifPerm) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }
    val messageRequests by megaViewModel.messageRequests.collectAsStateWithLifecycle()
    val stories by megaViewModel.stories.collectAsStateWithLifecycle()
    val currentAppLanguage by megaViewModel.appLanguage.collectAsStateWithLifecycle()
    LaunchedEffect(currentAppLanguage.code) {
        java.util.Locale.setDefault(currentAppLanguage.toJavaLocale())
    }
    val channels by megaViewModel.channels.collectAsStateWithLifecycle()
    val peeps by megaViewModel.peeps.collectAsStateWithLifecycle()

    // MegaChat Go ORBIT controller (lifecycle-aware, dedicated LiveKit + orbit_comment_likes only)
    val orbitController = remember(context.applicationContext) {
        com.example.orbit.OrbitController(
            context = context.applicationContext,
            onSendChatInvite = { peerChatId, text ->
                megaViewModel.sendMessage(chatId = peerChatId, text = text)
            },
            onToast = { msg -> megaViewModel.showToast(msg) }
        )
    }
    var showOrbitChooserSheet by remember { mutableStateOf(false) }
    var showOrbitPeerPickerSheet by remember { mutableStateOf(false) }
    var playInOrbitPostId by remember { mutableStateOf<String?>(null) }
    var orbitCreateInitialType by remember { mutableStateOf("open") }
    val orbitPreselectedPeerId by orbitController.preselectedPrivatePeerId.collectAsStateWithLifecycle()
    val orbitPreselectedPeerName by orbitController.preselectedPrivatePeerName.collectAsStateWithLifecycle()
    val orbitPreselectedChatId by orbitController.preselectedPrivateChatId.collectAsStateWithLifecycle()
    val orbitHostDefaults by orbitController.hostSettings.collectAsStateWithLifecycle()
    val orbitPendingJoinCode by orbitController.pendingJoinCode.collectAsStateWithLifecycle()
    val liveOpenOrbits by orbitController.liveOpenOrbits.collectAsStateWithLifecycle()
    val isLoadingLiveOpenOrbits by orbitController.isLoadingLiveOpenOrbits.collectAsStateWithLifecycle()
    val ongoingPrivateOrbits by orbitController.ongoingPrivateOrbits.collectAsStateWithLifecycle()
    val ongoingPrivateOrbitsByPeerId by orbitController.ongoingPrivateOrbitsByPeerId.collectAsStateWithLifecycle()
    val isLoadingOngoingPrivateOrbits by orbitController.isLoadingOngoingPrivateOrbits.collectAsStateWithLifecycle()
    val ongoingPrivateOrbitsError by orbitController.ongoingPrivateOrbitsError.collectAsStateWithLifecycle()
    val hasSeenOrbitRingBubble by orbitController.hasSeenOrbitRingBubble.collectAsStateWithLifecycle()
    val isAppForegrounded by orbitController.isAppForegrounded.collectAsStateWithLifecycle()
    val rootSessionUnlockedPeerIds by megaViewModel.sessionUnlockedPeerIds.collectAsStateWithLifecycle()
    var showOngoingPrivateOrbitsSheet by remember { mutableStateOf(false) }
    var multiPrivateOrbitPickerState by remember {
        mutableStateOf<Triple<String, List<com.example.orbit.OrbitLivePrivateEntry>, Boolean>?>(null)
    }

    LaunchedEffect(userProfile.id, userProfile.fullName, userProfile.name, userProfile.customAvatarUri, userProfile.avatarResName) {
        orbitController.updateViewerIdentity(
            userId = userProfile.id,
            name = userProfile.fullName.ifBlank { userProfile.name.ifBlank { userProfile.handle.removePrefix("@") } },
            avatar = userProfile.customAvatarUri.ifBlank { userProfile.avatarResName }
        )
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, orbitController) {
        val orbitObs = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> orbitController.onAppResumed()
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE,
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> orbitController.markAppForegrounded(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(orbitObs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(orbitObs)
            orbitController.dispose()
        }
    }
    val updatePosts by megaViewModel.updatePosts.collectAsStateWithLifecycle()
    val feedPosts by megaViewModel.feedPosts.collectAsStateWithLifecycle()
    val hasMoreFeedPosts by megaViewModel.hasMoreFeedPosts.collectAsStateWithLifecycle()
    val isLoadingMoreFeedPosts by megaViewModel.isLoadingMoreFeedPosts.collectAsStateWithLifecycle()
    val repostsList by megaViewModel.repostsList.collectAsStateWithLifecycle()

    /* LaunchedEffect(Unit) {
        while (true) {
            delay(3000)
            megaViewModel.triggerTabRefresh(MegaBottomTab.CHATS)
            megaViewModel.triggerTabRefresh(MegaBottomTab.UPDATES)
        }
    } */

    val postComments by megaViewModel.postComments.collectAsStateWithLifecycle()
    val activityNotifications by megaViewModel.activityNotifications.collectAsStateWithLifecycle()
    val activeMessages by megaViewModel.activeChatMessages.collectAsStateWithLifecycle()
    val hasMoreActiveMessages by megaViewModel.hasMoreActiveMessages.collectAsStateWithLifecycle()
    val followerIds by megaViewModel.followerIds.collectAsStateWithLifecycle()
    val followsPairs by megaViewModel.followsPairs.collectAsStateWithLifecycle()
    val searchResults by megaViewModel.searchResults.collectAsStateWithLifecycle()

    val orbitConnectedUserIds = remember(followsPairs, userProfile.id) {
        val myUid = userProfile.id
        if (myUid.isBlank()) {
            emptySet()
        } else {
            buildSet {
                followsPairs.forEach { (followerId, followingId) ->
                    if (followerId == myUid && followingId.isNotBlank() && followingId != myUid) {
                        add(followingId)
                    } else if (followingId == myUid && followerId.isNotBlank() && followerId != myUid) {
                        add(followerId)
                    }
                }
            }
        }
    }

    val joinLiveOpenOrbitItem: (com.example.orbit.OrbitLiveOpenItem) -> Unit = { item ->
        val code = item.inviteCode.trim()
        val isLoggedIn = userProfile.isAuthenticated && userProfile.id.isNotBlank()
        if (code.isBlank()) {
            megaViewModel.showToast("Could not find an active invite for this Orbit.")
        } else if (!isLoggedIn) {
            orbitController.setPendingJoinCode(code)
            megaViewModel.setPendingDeepLink("orbit/$code")
            megaViewModel.setShowAuthScreen(true)
            runCatching { navController.navigate(MegaNavRoutes.ROUTE_AUTH) { launchSingleTop = true } }
            megaViewModel.showToast("Please sign in or sign up to join Orbit 🔒")
        } else {
            orbitController.setPendingJoinCode(code)
            orbitController.joinByCode(
                rawCodeOrLink = code,
                guestNameInput = "",
                isLoggedIn = true,
                onJoined = {
                    orbitController.setPendingJoinCode("")
                    navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) { launchSingleTop = true }
                },
                onWaiting = {
                    navController.navigate(MegaNavRoutes.ROUTE_ORBIT_JOIN) { launchSingleTop = true }
                },
                onError = { _, msg, _ ->
                    if (msg.isNotBlank()) megaViewModel.showToast(msg)
                    navController.navigate(MegaNavRoutes.ROUTE_ORBIT_JOIN) { launchSingleTop = true }
                }
            )
        }
    }

    LaunchedEffect(
        userProfile.isAuthenticated,
        userProfile.id,
        peeps.size,
        mainChats.size,
        messageRequests.size,
        stories.size,
        channels.size,
        updatePosts.size,
        feedPosts.size,
        postComments.size,
        activityNotifications.size,
        searchResults.size,
        followerIds.size,
        followsPairs.size
    ) {
        val viewerId = userProfile.id
        if (userProfile.isAuthenticated && viewerId.isNotBlank()) {
            com.example.network.ProfilePicturePrivacyRegistry.currentViewerId =
                com.example.network.ProfilePicturePrivacyRegistry.cleanId(viewerId)
            val allOwnerIds = buildSet<String> {
                peeps.forEach { p ->
                    add(p.id)
                    com.example.network.ProfilePicturePrivacyRegistry.registerAvatarUrlOwner(p.avatarResName, p.id)
                }
                mainChats.forEach { c ->
                    if (!c.isGroup && !c.isAiBot) {
                        val pid = com.example.network.ProfilePicturePrivacyRegistry.extractPeerUuidFromChatId(c.id, viewerId)
                        if (pid.isNotBlank()) {
                            add(pid)
                            com.example.network.ProfilePicturePrivacyRegistry.registerAvatarUrlOwner(c.avatarResName, pid)
                        }
                    }
                }
                messageRequests.forEach { r ->
                    if (!r.isGroup && !r.isAiBot) {
                        val pid = com.example.network.ProfilePicturePrivacyRegistry.extractPeerUuidFromChatId(r.id, viewerId)
                        if (pid.isNotBlank()) {
                            add(pid)
                            com.example.network.ProfilePicturePrivacyRegistry.registerAvatarUrlOwner(r.avatarResName, pid)
                        }
                    }
                }
                stories.forEach { s ->
                    if (s.userId.isNotBlank()) {
                        add(s.userId)
                        com.example.network.ProfilePicturePrivacyRegistry.registerAvatarUrlOwner(s.avatarResName, s.userId)
                    }
                }
                channels.forEach { ch ->
                    if (ch.adminId.isNotBlank()) add(ch.adminId)
                }
                updatePosts.forEach { p ->
                    if (p.adminId.isNotBlank()) {
                        add(p.adminId)
                        com.example.network.ProfilePicturePrivacyRegistry.registerAvatarUrlOwner(p.authorAvatarResName, p.adminId)
                    }
                }
                feedPosts.forEach { p ->
                    if (p.adminId.isNotBlank()) {
                        add(p.adminId)
                        com.example.network.ProfilePicturePrivacyRegistry.registerAvatarUrlOwner(p.authorAvatarResName, p.adminId)
                    }
                }
                postComments.values.forEach { list ->
                    list.forEach { cm ->
                        if (cm.userId.isNotBlank()) {
                            add(cm.userId)
                            com.example.network.ProfilePicturePrivacyRegistry.registerAvatarUrlOwner(cm.authorAvatarResName, cm.userId)
                        }
                    }
                }
                activityNotifications.forEach { n ->
                    if (n.actorId.isNotBlank()) {
                        add(n.actorId)
                        com.example.network.ProfilePicturePrivacyRegistry.registerAvatarUrlOwner(n.actorAvatarResName, n.actorId)
                    }
                }
                searchResults.forEach { sr ->
                    if (sr.id.isNotBlank()) {
                        add(sr.id)
                        com.example.network.ProfilePicturePrivacyRegistry.registerAvatarUrlOwner(sr.avatarResName, sr.id)
                    }
                }
                addAll(followerIds)
                followsPairs.forEach { (a, b) ->
                    add(a)
                    add(b)
                }
            }
            com.example.network.ProfilePrivacyAndLikesApi.refreshViewerAvatarVisibilityCache(
                viewerId = viewerId,
                ownerIds = allOwnerIds,
                context = context
            )
            com.example.network.ProfilePrivacyAndLikesApi.fetchMyProfilePicturePrivacy(viewerId).onSuccess { saved ->
                com.example.network.ProfilePicturePrivacyRegistry.updateOwnerPrivacy(viewerId, saved)
            }
        }
    }

    val chatSearchQuery by megaViewModel.chatSearchQuery.collectAsStateWithLifecycle()
    val channelSearchQuery by megaViewModel.channelSearchQuery.collectAsStateWithLifecycle()
    val chatDrafts by megaViewModel.chatDrafts.collectAsStateWithLifecycle()
    val latestMessagesByChat by megaViewModel.latestMessagesByChat.collectAsStateWithLifecycle()
    val latestMyMessagesByChat by megaViewModel.latestMyMessagesByChat.collectAsStateWithLifecycle()
    val messageReactionsMap by megaViewModel.messageReactionsMap.collectAsStateWithLifecycle()
    val userReactedMessageIds by megaViewModel.userReactedMessageIds.collectAsStateWithLifecycle()
    val customChatFolders by megaViewModel.customFolders.collectAsStateWithLifecycle()
    val chatFolderAssignments by megaViewModel.chatFolderAssignments.collectAsStateWithLifecycle()
    val chatsLoadError by megaViewModel.chatsLoadError.collectAsStateWithLifecycle()
    val isInitialChatsSyncing by megaViewModel.isInitialChatsSyncing.collectAsStateWithLifecycle()
    val isLoadingMoreChats by megaViewModel.isLoadingMoreChats.collectAsStateWithLifecycle()
    val hasMoreChats by megaViewModel.hasMoreChats.collectAsStateWithLifecycle()
    val lastViewedPostId by megaViewModel.lastViewedPostId.collectAsStateWithLifecycle()
    val pendingRestorePostId by megaViewModel.pendingRestorePostId.collectAsStateWithLifecycle()
    val storySelectedMedia by megaViewModel.storySelectedMedia.collectAsStateWithLifecycle()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as android.app.Activity).window
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
            val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !userProfile.isDarkMode
            insetsController.isAppearanceLightNavigationBars = !userProfile.isDarkMode
        }
    }
    val peepSearchQuery by megaViewModel.peepSearchQuery.collectAsStateWithLifecycle()

    val typingByChat by megaViewModel.typingByChat.collectAsStateWithLifecycle()
    val smartReplies by megaViewModel.smartReplies.collectAsStateWithLifecycle()
    val highThinkingEnabled by megaViewModel.highThinkingEnabled.collectAsStateWithLifecycle()
    val replyingToMessage by megaViewModel.replyingToMessage.collectAsStateWithLifecycle()
    val playingVoiceNoteId by megaViewModel.playingVoiceNoteId.collectAsStateWithLifecycle()
    val voiceNoteProgress by megaViewModel.voiceNoteProgress.collectAsStateWithLifecycle()
    val activeStory by megaViewModel.activeStory.collectAsStateWithLifecycle()
    val activeFullscreenVideoNote by megaViewModel.activeFullscreenVideoNote.collectAsStateWithLifecycle()
    val pendingCommentFocusPostId by megaViewModel.pendingCommentFocusPostId.collectAsStateWithLifecycle()
    val activeCall by megaViewModel.activeCall.collectAsStateWithLifecycle()
    val incomingCall by megaViewModel.incomingCall.collectAsStateWithLifecycle()
    val callHistoryRecords by megaViewModel.callHistoryRecords.collectAsStateWithLifecycle()
    val activeLiveStreams by megaViewModel.activeLiveStreams.collectAsStateWithLifecycle()
    val currentLiveStream by megaViewModel.currentLiveStream.collectAsStateWithLifecycle()
    val liveComments by megaViewModel.liveComments.collectAsStateWithLifecycle()
    val floatingHearts by megaViewModel.floatingHearts.collectAsStateWithLifecycle()
    val liveJoinRequests by megaViewModel.liveJoinRequests.collectAsStateWithLifecycle()
    val showGoLiveScreen by megaViewModel.showGoLiveScreen.collectAsStateWithLifecycle()
    val showWatchLivesSheet by megaViewModel.showWatchLivesSheet.collectAsStateWithLifecycle()
    val liveKitRoom by megaViewModel.liveKitManager.roomFlow.collectAsStateWithLifecycle()
    val liveKitLocalVideoTrack by megaViewModel.liveKitManager.localVideoTrack.collectAsStateWithLifecycle()
    val liveKitRemoteVideoTrack by megaViewModel.liveKitManager.remoteVideoTrack.collectAsStateWithLifecycle()
    val liveKitRemoteTiles by megaViewModel.liveKitManager.remoteParticipantTiles.collectAsStateWithLifecycle()
    val liveKitFrontCamera by megaViewModel.liveKitManager.isFrontCamera.collectAsStateWithLifecycle()
    val liveKitMicMuted by megaViewModel.liveKitManager.isMicMuted.collectAsStateWithLifecycle()
    val liveKitCallSignalMetrics by megaViewModel.liveKitManager.callSignalMetrics.collectAsStateWithLifecycle()
    val feedPreviewRoom by megaViewModel.liveKitManager.feedPreviewRoomFlow.collectAsStateWithLifecycle()
    val feedPreviewLiveId by megaViewModel.liveKitManager.feedPreviewLiveId.collectAsStateWithLifecycle()
    val feedPreviewVideoTrack by megaViewModel.liveKitManager.feedPreviewVideoTrack.collectAsStateWithLifecycle()
    val toastMessage by megaViewModel.toastMessage.collectAsStateWithLifecycle()
    val aiSummaryText by megaViewModel.aiSummaryDialogText.collectAsStateWithLifecycle()
    val isOnline by megaViewModel.isOnline.collectAsStateWithLifecycle()
    val justCameBackOnline by megaViewModel.justCameBackOnline.collectAsStateWithLifecycle()
    val isAuthSessionRestored by megaViewModel.isAuthSessionRestored.collectAsStateWithLifecycle()
    val offlineSessionRetryBanner by megaViewModel.offlineSessionRetryBanner.collectAsStateWithLifecycle()
    val prefillLoginIdentifier by megaViewModel.prefillLoginIdentifier.collectAsStateWithLifecycle()
    val prefillLoginMessage by megaViewModel.prefillLoginMessage.collectAsStateWithLifecycle()
    val mediaRetryTick by megaViewModel.mediaRetryTick.collectAsStateWithLifecycle()
    val headsUpBanner by MegaNotificationHelper.activeHeadsUpBanner.collectAsStateWithLifecycle()
    val deletedAccountIds by megaViewModel.deletedAccountIds.collectAsStateWithLifecycle()
    val activelyBannedUserIds by megaViewModel.activelyBannedUserIds.collectAsStateWithLifecycle()
    val bannedUntilByUserId by megaViewModel.bannedUntilByUserId.collectAsStateWithLifecycle()
    val savedAccountBanStates by megaViewModel.savedAccountBanStates.collectAsStateWithLifecycle()
    val unseenImpersonationReportsCount by megaViewModel.unseenImpersonationReportsCount.collectAsStateWithLifecycle()
    val chatStreaksByPeer by megaViewModel.chatStreaksByPeer.collectAsStateWithLifecycle()
    val mutedStreakPeerIds by megaViewModel.mutedStreakPeerIds.collectAsStateWithLifecycle()
    val userBadgesList by megaViewModel.userBadges.collectAsStateWithLifecycle()
    val activeStreakRows = remember(chatStreaksByPeer) {
        val now = System.currentTimeMillis()
        chatStreaksByPeer.values.filter { it.streak_count >= 1 && !it.isExpired(now) }
    }
    val activeStreaksCount = activeStreakRows.size
    val longestCurrentStreak = remember(activeStreakRows) {
        activeStreakRows.maxOfOrNull { it.streak_count } ?: 0
    }
    val bestStreakDays = remember(chatStreaksByPeer) {
        chatStreaksByPeer.values.maxOfOrNull { maxOf(it.best_streak, it.streak_count) } ?: 0
    }
    val resolvedBadgeStates = remember(userBadgesList, bestStreakDays) {
        com.example.network.BadgesApi.resolveBadgeStates(userBadgesList, bestStreakDays)
    }
    val claimableBadgesCount = remember(resolvedBadgeStates) {
        resolvedBadgeStates.count { it.status == com.example.network.BadgeStatus.CLAIMABLE }
    }
    LaunchedEffect(userProfile.id, userProfile.isAuthenticated) {
        if (userProfile.isAuthenticated) {
            megaViewModel.refreshMyBlockedUsers()
            megaViewModel.refreshStreaksAndBadges(userProfile.id)
        }
    }
    var isReplyingToHeadsUp by remember { mutableStateOf(false) }

    var chatPendingPinUnlock by remember { mutableStateOf<ChatThreadEntity?>(null) }

    LaunchedEffect(headsUpBanner, isReplyingToHeadsUp) {
        if (headsUpBanner != null && !isReplyingToHeadsUp) {
            val timeoutMs = if (headsUpBanner?.isFollowNotification == true) 6500L else 4500L
            delay(timeoutMs)
            if (!isReplyingToHeadsUp) {
                MegaNotificationHelper.dismissHeadsUpBanner()
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isInsideOrbitRoom = currentRoute == MegaNavRoutes.ROUTE_ORBIT_ROOM
    val handleGoToOngoingOrbitEntries: (
        List<com.example.orbit.OrbitLivePrivateEntry>,
        String,
        Boolean
    ) -> Unit = { entries, peerName, isLocked ->
        when {
            entries.isEmpty() -> {
                megaViewModel.showToast("This Orbit has ended")
                orbitController.refreshOngoingPrivateOrbits(showLoading = false)
            }
            entries.size > 1 -> {
                multiPrivateOrbitPickerState = Triple(peerName, entries, isLocked)
            }
            else -> {
                orbitController.enterOrJoinLivePrivateOrbit(
                    entry = entries.first(),
                    onJoined = {
                        navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) {
                            launchSingleTop = true
                        }
                    },
                    onError = { msg -> megaViewModel.showToast(msg) }
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        com.example.maintenance.MaintenanceManager.hydrate(context)
        com.example.seasonal.SeasonalLiveFrameManager.hydrate(context)
        com.example.seasonal.SeasonalLiveFrameManager.ensureRealtimeSubscribed(context)
        launch {
            com.example.seasonal.SeasonalLiveFrameManager.fetchAndApply(context)
        }
        while (true) {
            delay(60_000L)
            com.example.seasonal.SeasonalLiveFrameManager.recomputeStates()
        }
    }
    LaunchedEffect(justCameBackOnline) {
        if (justCameBackOnline) {
            com.example.seasonal.SeasonalLiveFrameManager.fetchAndApply(context)
            com.example.seasonal.SeasonalLiveFrameManager.ensureRealtimeSubscribed(context, forceReconnect = true)
            megaViewModel.revalidateSessionOnReconnect()
        }
    }
    val maintenanceConfig by com.example.maintenance.MaintenanceManager.configFlow.collectAsStateWithLifecycle()
    val localBroadcasts by com.example.maintenance.MaintenanceManager.localBroadcastsFlow.collectAsStateWithLifecycle()
    val activeBroadcastPopup by com.example.maintenance.MaintenanceManager.activePopupFlow.collectAsStateWithLifecycle()
    val isQuotaRestricted by com.example.maintenance.MaintenanceManager.isQuotaRestrictedFlow.collectAsStateWithLifecycle()
    val maintenanceScreenMode by megaViewModel.maintenanceScreenMode.collectAsStateWithLifecycle()
    val isCheckingMaintenance by megaViewModel.isCheckingMaintenance.collectAsStateWithLifecycle()
    val ownerBypassAuthMode by megaViewModel.ownerBypassAuthMode.collectAsStateWithLifecycle()
    val ownerBypassActive by megaViewModel.ownerBypassActive.collectAsStateWithLifecycle()
    val pendingMaintenanceDetailsFromPush by megaViewModel.pendingMaintenanceDetailsFromPush.collectAsStateWithLifecycle()
    val isOwnerToolsAllowed = remember(userProfile.isOwner, userProfile.id, ownerBypassActive, maintenanceConfig.maintenanceMode) {
        userProfile.isOwner || megaViewModel.isCurrentUserAllowedOwnerBypass()
    }

    // Splash Screen shown when the app opens, bypassed immediately when launching into a call, live viewer, or video note
    var showSplashScreen by rememberSaveable {
        mutableStateOf(
            initialDeepLink.isBlank() &&
                incomingCall == null &&
                activeCall == null &&
                currentLiveStream == null &&
                activeFullscreenVideoNote == null
        )
    }
    LaunchedEffect(showSplashScreen, pendingMaintenanceDetailsFromPush) {
        if (pendingMaintenanceDetailsFromPush) {
            showSplashScreen = false
            megaViewModel.consumePendingMaintenanceDetailsFromPush()
            return@LaunchedEffect
        }
        if (showSplashScreen) {
            // Always run Splash maintenance check AND cold-start session validation BEFORE showing Home/Feed/Chat
            val maintDeferred = kotlinx.coroutines.coroutineScope {
                val checkStart = System.currentTimeMillis()
                val blocked = megaViewModel.evaluateMaintenanceOnEntry()
                if (!megaViewModel.isAuthSessionRestored.value) {
                    kotlinx.coroutines.withTimeoutOrNull(8000L) {
                        megaViewModel.isAuthSessionRestored.first { it }
                    }
                }
                val elapsed = System.currentTimeMillis() - checkStart
                if (elapsed < 1200L) delay(1200L - elapsed)
                blocked
            }
            if (forcedLogoutDialogVisible) {
                navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
            showSplashScreen = false
            if (maintDeferred && maintenanceScreenMode != com.example.maintenance.MaintenanceOverlayMode.DETAILS) {
                // MaintenanceScreen overlay will render and block Home/SignIn/SignUp
            }
        }
    }
    LaunchedEffect(incomingCall != null, activeCall != null, currentLiveStream != null) {
        val inCallFlow = incomingCall != null || activeCall != null
        if (inCallFlow || currentLiveStream != null) {
            showSplashScreen = false
        }
        val act = view.context as? android.app.Activity
        if (act != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            act.setShowWhenLocked(inCallFlow)
            act.setTurnScreenOn(inCallFlow)
        }
    }
    androidx.compose.runtime.DisposableEffect(megaViewModel) {
        com.example.services.CallOverlayBridge.onToggleMute = { megaViewModel.toggleCallMicMute() }
        com.example.services.CallOverlayBridge.onEndCall = { megaViewModel.endCall() }
        com.example.services.CallOverlayBridge.onFlipCamera = { megaViewModel.flipCallCamera() }
        com.example.services.CallOverlayBridge.onToggleSpeaker = { megaViewModel.toggleCallSpeaker() }
        onDispose {
            com.example.services.CallOverlayBridge.onToggleMute = null
            com.example.services.CallOverlayBridge.onEndCall = null
            com.example.services.CallOverlayBridge.onFlipCamera = null
            com.example.services.CallOverlayBridge.onToggleSpeaker = null
        }
    }
    LaunchedEffect(activeCall, liveKitRoom, liveKitLocalVideoTrack, liveKitRemoteVideoTrack) {
        com.example.services.CallOverlayBridge.updateState(
            state = activeCall,
            r = liveKitRoom,
            local = liveKitLocalVideoTrack,
            remote = liveKitRemoteVideoTrack
        )
        if (activeCall == null) {
            com.example.services.CallFloatingOverlayService.hideOverlay(context)
        }
    }
    val isWatchingLiveAsViewer = activeCall == null &&
        currentLiveStream != null &&
        currentLiveStream?.isHost != true &&
        currentLiveStream?.isCoHost != true
    LaunchedEffect(activeCall != null, isWatchingLiveAsViewer) {
        (view.context as? android.app.Activity)?.volumeControlStream = when {
            activeCall != null -> android.media.AudioManager.STREAM_VOICE_CALL
            isWatchingLiveAsViewer -> android.media.AudioManager.STREAM_MUSIC
            else -> android.media.AudioManager.USE_DEFAULT_STREAM_TYPE
        }
    }
    val hostMainActivity = view.context as? MainActivity
    val showOverlayPermissionDialog by (hostMainActivity?.showOverlayPermissionPromptFlow
        ?: remember { kotlinx.coroutines.flow.MutableStateFlow(false) })
        .collectAsStateWithLifecycle()
    if (showOverlayPermissionDialog) {
        AlertDialog(
            onDismissRequest = {
                hostMainActivity?.showOverlayPermissionPromptFlow?.value = false
            },
            title = { Text("Floating call bubble") },
            text = { Text("Allow MegaChat Go to show floating call over other apps") },
            confirmButton = {
                TextButton(
                    onClick = {
                        hostMainActivity?.launchOverlayPermissionSettings()
                    },
                    modifier = Modifier.testTag("allow_overlay_permission_button")
                ) {
                    Text("Allow")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        hostMainActivity?.showOverlayPermissionPromptFlow?.value = false
                        if (activeCall != null) {
                            hostMainActivity?.moveTaskToBack(true)
                        }
                    },
                    modifier = Modifier.testTag("dismiss_overlay_permission_button")
                ) {
                    Text("Not now")
                }
            }
        )
    }
    LaunchedEffect(userProfile.isAuthenticated, selectedTab) {
        if (userProfile.isAuthenticated && selectedTab == MegaBottomTab.CHATS) {
            megaViewModel.refreshCallHistory()
            megaViewModel.checkAndTriggerLaunchGiftOnChatsOpen()
        }
    }

    val initialStartDestination = remember {
        val lastScreen = EncryptedPrefs(context).get("last_screen")
        if (lastScreen == "accounts" && !userProfile.isAuthenticated && savedAccounts.isNotEmpty()) {
            MegaNavRoutes.ROUTE_ACCOUNTS
        } else if (lastScreen == "auth" || !userProfile.isAuthenticated) {
            MegaNavRoutes.ROUTE_AUTH
        } else if (userProfile.isAuthenticated) {
            MegaNavRoutes.ROUTE_UPDATES
        } else {
            MegaNavRoutes.ROUTE_AUTH
        }
    }

    val pinLimitPremiumPrompt by megaViewModel.pinLimitPremiumPrompt.collectAsStateWithLifecycle()
    LaunchedEffect(pinLimitPremiumPrompt) {
        if (!pinLimitPremiumPrompt.isNullOrBlank()) {
            delay(5000L)
            megaViewModel.dismissPinLimitPremiumPrompt()
        }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            megaViewModel.clearToast()
        }
    }

    // Keep ViewModel state synchronized when navigation changes via back press or direct route navigation
    LaunchedEffect(currentRoute, navBackStackEntry) {
        when (currentRoute) {
            MegaNavRoutes.ROUTE_CHAT_ROOM, MegaNavRoutes.ROUTE_CHAT -> {
                val argChatId = navBackStackEntry?.arguments?.getString("chatId")
                    ?: activeChatId
                    ?: mainChats.firstOrNull()?.id
                if (argChatId != null && activeChatId != argChatId) {
                    megaViewModel.openChatRoom(argChatId)
                }
            }
            MegaNavRoutes.ROUTE_AUTH -> {
                if (!showAuthScreen) {
                    megaViewModel.setShowAuthScreen(true)
                }
                if (!ownerBypassAuthMode) {
                    megaViewModel.evaluateMaintenanceOnEntry(showToastIfBlocked = false)
                }
            }
            else -> {
                if (activeChatId != null) {
                    megaViewModel.closeChatRoom()
                }
                if (showAuthScreen) {
                    megaViewModel.setShowAuthScreen(false)
                }
                MegaNavRoutes.tabForRoute(currentRoute)?.let { mappedTab ->
                    if (selectedTab != mappedTab) {
                        megaViewModel.selectTab(mappedTab)
                    } else if (mappedTab == MegaBottomTab.UPDATES) {
                        val restoringPost = !navBackStackEntry?.savedStateHandle?.get<String>("restore_post_id").isNullOrBlank() ||
                            !pendingRestorePostId.isNullOrBlank()
                        if (!restoringPost && !showSplashScreen) {
                            megaViewModel.refreshUpdatesOnReturn()
                        }
                    }
                }
            }
        }
    }

    val totalUnreadChats by megaViewModel.chatsTabBadgeCount.collectAsStateWithLifecycle()
    val hasUnreadWavesDot by megaViewModel.hasUnreadWavesDot.collectAsStateWithLifecycle()

    // Bottom Navigation visibility state on the Updates screen:
    // - Hides when user scrolls up (swipes up through content) and stays hidden even when lifting hand
    // - Appears again only when user scrolls back down (swipes down / scrolls toward top)
    var isBottomNavVisible by remember { mutableStateOf(true) }
    var isSubScreenFullScreen by remember { mutableStateOf(false) }

    val isFullScreenDestination = isSubScreenFullScreen ||
        currentRoute == MegaNavRoutes.ROUTE_CHAT_ROOM ||
        currentRoute == MegaNavRoutes.ROUTE_CHAT ||
        currentRoute?.startsWith("profile/") == true ||
        currentRoute?.startsWith("peep_profile/") == true ||
        currentRoute?.startsWith("photo_viewer/") == true ||
        currentRoute?.startsWith("post_detail/") == true ||
        currentRoute?.startsWith("post/") == true ||
        currentRoute == MegaNavRoutes.ROUTE_AUTH ||
        currentRoute == MegaNavRoutes.ROUTE_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_ACCOUNT_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_PRIVACY_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_CHATS_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_APPEARANCE ||
        currentRoute == MegaNavRoutes.ROUTE_NOTIFICATIONS_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_STORAGE_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_LANGUAGE_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_HELP_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_INVITE_FRIEND ||
        currentRoute == MegaNavRoutes.ROUTE_ACCOUNTS ||
        currentRoute == MegaNavRoutes.ROUTE_EDIT_PROFILE ||
        currentRoute == MegaNavRoutes.ROUTE_SEARCH ||
        currentRoute == MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS ||
        currentRoute == MegaNavRoutes.ROUTE_VERIFY_P39_PAYMENT ||
        currentRoute == MegaNavRoutes.ROUTE_VERIFICATION_INSIGHT ||
        currentRoute == MegaNavRoutes.ROUTE_OWNER_INSIGHTS ||
        currentRoute == MegaNavRoutes.ROUTE_OFFICIAL_CHAT ||
        currentRoute == MegaNavRoutes.ROUTE_USER_WARNINGS ||
        currentRoute == MegaNavRoutes.ROUTE_STORY_SELECT_MEDIA ||
        currentRoute == MegaNavRoutes.ROUTE_SECURITY_ALERTS ||
        currentRoute == MegaNavRoutes.ROUTE_SECURITY_GUIDE ||
        currentRoute == MegaNavRoutes.ROUTE_CHANGE_PASSWORD ||
        currentRoute == MegaNavRoutes.ROUTE_SET_NEW_PASSWORD ||
        currentRoute == MegaNavRoutes.ROUTE_CHAT_LOCK_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_CHAT_BACKUP ||
        currentRoute == MegaNavRoutes.ROUTE_BACKUP_DESTINATION ||
        currentRoute == MegaNavRoutes.ROUTE_ENCRYPTED_BACKUP ||
        currentRoute == MegaNavRoutes.ROUTE_BACKUP_PROGRESS ||
        currentRoute == MegaNavRoutes.ROUTE_BACKUP_FOUND ||
        currentRoute == MegaNavRoutes.ROUTE_MY_STREAKS ||
        currentRoute == MegaNavRoutes.ROUTE_MUTED_STREAKS ||
        currentRoute == MegaNavRoutes.ROUTE_BADGES ||
        currentRoute == MegaNavRoutes.ROUTE_BADGES_CLAIMABLE ||
        currentRoute == MegaNavRoutes.ROUTE_REMINDERS ||
        currentRoute == MegaNavRoutes.ROUTE_ORBIT_CREATE ||
        currentRoute == MegaNavRoutes.ROUTE_ORBIT_JOIN ||
        currentRoute == MegaNavRoutes.ROUTE_ORBIT_ROOM ||
        currentRoute == MegaNavRoutes.ROUTE_ORBIT_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_ORBIT_MY_ORBITS ||
        currentRoute == MegaNavRoutes.ROUTE_ORBIT_SUMMARY ||
        currentRoute == MegaNavRoutes.ROUTE_ORBIT_REPLAY ||
        currentRoute == MegaNavRoutes.ROUTE_PHONE_RECOVERY ||
        currentRoute == MegaNavRoutes.ROUTE_PHONE_RECOVERY_HELP_FRIEND ||
        currentRoute?.startsWith("phone_recovery_live_map") == true ||
        currentRoute?.startsWith("live_spectrum_story") == true

    LaunchedEffect(showBackupFoundVaultPrompt, userProfile.isAuthenticated) {
        if (showBackupFoundVaultPrompt && userProfile.isAuthenticated) {
            showSplashScreen = false
            if (currentRoute != MegaNavRoutes.ROUTE_BACKUP_FOUND) {
                navController.navigate(MegaNavRoutes.ROUTE_BACKUP_FOUND) {
                    launchSingleTop = true
                }
            }
        }
    }

    var pendingOrbitPushTapAfterAuth by remember { mutableStateOf<OrbitPushTapPayload?>(null) }

    val extractCleanOrbitCode: (String) -> String = { rawLink ->
        if (rawLink.equals("orbit", ignoreCase = true) || rawLink.equals("/orbit", ignoreCase = true)) {
            ""
        } else {
            val candidate = if (rawLink.startsWith("orbit/", ignoreCase = true)) rawLink.substringAfter("/") else rawLink
            com.example.orbit.OrbitInviteCodeHelper.extractCode(candidate).let { c ->
                val stripped = if (c.startsWith("orbit/", ignoreCase = true)) c.substringAfter("/") else c
                if (stripped.equals("orbit", ignoreCase = true) || stripped.startsWith("http", ignoreCase = true)) "" else stripped
            }
        }
    }

    var lastHandledOrbitTapKey by remember { mutableStateOf("") }
    var lastHandledOrbitTapAtMs by remember { mutableStateOf(0L) }

    val openAuthenticatedOrbitLink: (String) -> Unit = { rawLink ->
        val parsed = com.example.orbit.OrbitInviteCodeHelper.parseJoinTarget(rawLink)
        if (!parsed.isValid) {
            runCatching {
                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_JOIN) {
                    launchSingleTop = true
                }
            }
        } else {
            val tap = OrbitPushTapPayload(
                orbitId = if (parsed.kind == com.example.orbit.OrbitInviteCodeHelper.OrbitJoinTargetKind.ORBIT_UUID) parsed.normalizedValue else "",
                code = if (parsed.kind == com.example.orbit.OrbitInviteCodeHelper.OrbitJoinTargetKind.INVITE_CODE) parsed.normalizedValue else "",
                deepLink = rawLink,
                url = rawLink
            )
            orbitController.resolveOrbitNotificationTap(
                orbitId = tap.orbitId,
                rawCode = tap.code,
                rawDeepLink = tap.deepLink,
                rawUrl = tap.url,
                onAlreadyInRoom = {
                    if (navController.currentDestination?.route != MegaNavRoutes.ROUTE_ORBIT_ROOM) {
                        runCatching {
                            navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) { launchSingleTop = true }
                        }
                    }
                },
                onJoinedRoom = {
                    orbitController.setPendingJoinCode("")
                    runCatching {
                        navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) {
                            popUpTo(MegaNavRoutes.ROUTE_ORBIT_JOIN) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onWaitingApproval = {
                    runCatching {
                        navController.navigate(MegaNavRoutes.ROUTE_ORBIT_JOIN) { launchSingleTop = true }
                    }
                },
                onOpenEndedSummary = {
                    runCatching {
                        navController.navigate(MegaNavRoutes.ROUTE_ORBIT_SUMMARY) { launchSingleTop = true }
                    }.onFailure {
                        megaViewModel.showToast("Orbit ended")
                    }
                },
                onNavigateManualJoin = {
                    runCatching {
                        navController.navigate(MegaNavRoutes.ROUTE_ORBIT_JOIN) { launchSingleTop = true }
                    }
                },
                onError = { _, msg ->
                    if (msg.isNotBlank()) megaViewModel.showToast(msg)
                }
            )
        }
    }

    val openOrbitFromTap: (OrbitPushTapPayload) -> Unit = { tap ->
        showSplashScreen = false
        val dedupTapKey = listOf(tap.orbitId, tap.code, tap.deepLink, tap.url).joinToString("|").lowercase()
        val nowMs = System.currentTimeMillis()
        if (dedupTapKey.isNotBlank() &&
            dedupTapKey == lastHandledOrbitTapKey &&
            (nowMs - lastHandledOrbitTapAtMs) < 1500L &&
            userProfile.isAuthenticated
        ) {
            // Suppress duplicate tap invocation in the same burst
        } else {
            lastHandledOrbitTapKey = dedupTapKey
            lastHandledOrbitTapAtMs = nowMs
            if (!userProfile.isAuthenticated || userProfile.id.isBlank()) {
                pendingOrbitPushTapAfterAuth = tap
                val fallbackCode = com.example.orbit.OrbitInviteCodeHelper.extractCode(
                    tap.code.ifBlank { tap.deepLink.ifBlank { tap.url.ifBlank { tap.orbitId } } }
                )
                if (fallbackCode.isNotBlank()) {
                    orbitController.setPendingJoinCode(fallbackCode)
                    megaViewModel.setPendingDeepLink("orbit/$fallbackCode")
                }
                megaViewModel.setShowAuthScreen(true)
                runCatching {
                    navController.navigate(MegaNavRoutes.ROUTE_AUTH) { launchSingleTop = true }
                }
                megaViewModel.showToast("Please sign in or sign up to join Orbit 🔒")
            } else {
                if (orbitController.viewerUserIdOrEmpty() != userProfile.id) {
                    orbitController.updateViewerIdentity(
                        userId = userProfile.id,
                        name = userProfile.fullName.ifBlank { userProfile.name.ifBlank { userProfile.handle.removePrefix("@") } },
                        avatar = userProfile.customAvatarUri.ifBlank { userProfile.avatarResName }
                    )
                }
                orbitController.resolveOrbitNotificationTap(
                    orbitId = tap.orbitId,
                    rawCode = tap.code,
                    rawDeepLink = tap.deepLink,
                    rawUrl = tap.url,
                    onAlreadyInRoom = {
                        if (navController.currentDestination?.route != MegaNavRoutes.ROUTE_ORBIT_ROOM) {
                            runCatching {
                                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) { launchSingleTop = true }
                            }
                        }
                    },
                    onJoinedRoom = {
                        orbitController.setPendingJoinCode("")
                        runCatching {
                            navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) {
                                popUpTo(MegaNavRoutes.ROUTE_ORBIT_JOIN) { inclusive = true }
                                launchSingleTop = true
                            }
                        }.onFailure { err ->
                            android.util.Log.w("ORBIT_PUSH", "Orbit room navigation failed: ${err.message}", err)
                        }
                    },
                    onWaitingApproval = {
                        runCatching {
                            navController.navigate(MegaNavRoutes.ROUTE_ORBIT_JOIN) { launchSingleTop = true }
                        }
                    },
                    onOpenEndedSummary = {
                        runCatching {
                            navController.navigate(MegaNavRoutes.ROUTE_ORBIT_SUMMARY) { launchSingleTop = true }
                        }.onFailure { _ ->
                            megaViewModel.showToast("Orbit ended")
                        }
                    },
                    onNavigateManualJoin = {
                        runCatching {
                            navController.navigate(MegaNavRoutes.ROUTE_ORBIT_JOIN) { launchSingleTop = true }
                        }
                    },
                    onError = { _, msg ->
                        if (msg.isNotBlank()) megaViewModel.showToast(msg)
                    }
                )
            }
        }
    }

    LaunchedEffect(initialOrbitPushTap) {
        if (initialOrbitPushTap != null) {
            openOrbitFromTap(initialOrbitPushTap)
        }
    }

    LaunchedEffect(warmOrbitPushTapSignal) {
        val tap = warmOrbitPushTapSignal?.second ?: return@LaunchedEffect
        openOrbitFromTap(tap)
    }

    LaunchedEffect(warmDeepLinkSignal) {
        val orbitLink = warmDeepLinkSignal?.second.orEmpty()
        if (orbitLink.isNotBlank() &&
            (com.example.orbit.OrbitInviteCodeHelper.isOrbitLinkString(orbitLink) || orbitLink.equals("orbit", ignoreCase = true))
        ) {
            showSplashScreen = false
            val cleanedCode = extractCleanOrbitCode(orbitLink)
            if (userProfile.isAuthenticated) {
                openAuthenticatedOrbitLink(orbitLink)
            } else {
                orbitController.setPendingJoinCode(cleanedCode)
                megaViewModel.setPendingDeepLink(if (cleanedCode.isNotBlank()) "orbit/$cleanedCode" else "orbit")
                megaViewModel.setShowAuthScreen(true)
                runCatching {
                    navController.navigate(MegaNavRoutes.ROUTE_AUTH) { launchSingleTop = true }
                }
                megaViewModel.showToast("Please sign in or sign up to join Orbit 🔒")
            }
        }
    }

    LaunchedEffect(initialDeepLink) {
        if (initialDeepLink.isNotBlank()) {
            android.util.Log.d("DeepLink", "Processing deep link: $initialDeepLink")
            val maintBlocked = megaViewModel.evaluateMaintenanceOnEntry(showToastIfBlocked = true)
            if (maintBlocked) {
                showSplashScreen = false
                return@LaunchedEffect
            }
            if (com.example.orbit.OrbitInviteCodeHelper.isOrbitLinkString(initialDeepLink) ||
                initialDeepLink.equals("orbit", ignoreCase = true)
            ) {
                showSplashScreen = false
                val cleanedCode = extractCleanOrbitCode(initialDeepLink)
                if (userProfile.isAuthenticated) {
                    openAuthenticatedOrbitLink(initialDeepLink)
                } else {
                    orbitController.setPendingJoinCode(cleanedCode)
                    megaViewModel.setPendingDeepLink(if (cleanedCode.isNotBlank()) "orbit/$cleanedCode" else "orbit")
                    megaViewModel.setShowAuthScreen(true)
                    runCatching {
                        navController.navigate(MegaNavRoutes.ROUTE_AUTH) { launchSingleTop = true }
                    }
                    megaViewModel.showToast("Please sign in or sign up to join Orbit 🔒")
                }
                return@LaunchedEffect
            }
            if (userProfile.isAuthenticated) {
                megaViewModel.handleDeepLink(initialDeepLink, navigateWhenDone = true, fromQrOrExternalLink = true)
                runCatching {
                    when {
                        initialDeepLink.startsWith("post/") -> {
                            navController.navigate(initialDeepLink) {
                                launchSingleTop = true
                            }
                        }
                    initialDeepLink == "notifications_settings" || initialDeepLink == "/notifications_settings" -> {
                        navController.navigate(MegaNavRoutes.ROUTE_NOTIFICATIONS_SETTINGS) {
                            launchSingleTop = true
                        }
                    }
                    initialDeepLink == "verification_insight" || initialDeepLink == "/verification_insight" -> {
                        showSplashScreen = false
                        navController.navigate(MegaNavRoutes.ROUTE_SETTINGS) {
                            launchSingleTop = true
                        }
                        navController.navigate(MegaNavRoutes.ROUTE_VERIFICATION_INSIGHT) {
                            launchSingleTop = true
                        }
                    }
                    initialDeepLink == "renew_premium" || initialDeepLink == "/renew_premium" -> {
                        showSplashScreen = false
                        navController.navigate(MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS) {
                            launchSingleTop = true
                        }
                        navController.navigate(MegaNavRoutes.ROUTE_VERIFY_P39_PAYMENT) {
                            launchSingleTop = true
                        }
                    }
                    initialDeepLink == "self_profile" || initialDeepLink == "/profile" -> {
                        showSplashScreen = false
                        megaViewModel.selectTab(MegaBottomTab.PROFILE)
                        navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                    initialDeepLink == "messages" -> {
                        navController.navigate(MegaNavRoutes.ROUTE_CHATS) {
                            launchSingleTop = true
                        }
                    }
                    initialDeepLink == "/security_alerts" || initialDeepLink == "security_alerts" -> {
                        showSplashScreen = false
                        navController.navigate(MegaNavRoutes.ROUTE_SECURITY_ALERTS) {
                            launchSingleTop = true
                        }
                    }
                    initialDeepLink == "backup_progress" || initialDeepLink == "/backup_progress" -> {
                        showSplashScreen = false
                        navController.navigate(MegaNavRoutes.ROUTE_BACKUP_PROGRESS) {
                            launchSingleTop = true
                        }
                    }
                    initialDeepLink == "badges_claimable" || initialDeepLink == "/badges_claimable" -> {
                        showSplashScreen = false
                        navController.navigate(MegaNavRoutes.ROUTE_BADGES_CLAIMABLE) {
                            launchSingleTop = true
                        }
                    }
                    initialDeepLink == "badges" || initialDeepLink == "/badges" -> {
                        showSplashScreen = false
                        navController.navigate(MegaNavRoutes.ROUTE_BADGES) {
                            launchSingleTop = true
                        }
                    }
                    initialDeepLink == "my_streaks" || initialDeepLink == "/my_streaks" -> {
                        showSplashScreen = false
                        navController.navigate(MegaNavRoutes.ROUTE_MY_STREAKS) {
                            launchSingleTop = true
                        }
                    }
                    }
                }.onFailure { err ->
                    android.util.Log.w("DeepLink", "Cold deep link navigation error: ${err.message}", err)
                    megaViewModel.showToast("This link path is not handled in the app")
                }
            } else {
                showSplashScreen = false
                megaViewModel.setPendingDeepLink(initialDeepLink)
                megaViewModel.setShowAuthScreen(true)
                runCatching {
                    navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
                        launchSingleTop = true
                    }
                }
                megaViewModel.showToast("Please log in first to view this content 🔒")
            }
        }
    }

    LaunchedEffect(userProfile.isAuthenticated, userProfile.id) {
        if (userProfile.isAuthenticated && userProfile.id.isNotBlank()) {
            if (orbitController.viewerUserIdOrEmpty() != userProfile.id) {
                orbitController.updateViewerIdentity(
                    userId = userProfile.id,
                    name = userProfile.fullName.ifBlank { userProfile.name.ifBlank { userProfile.handle.removePrefix("@") } },
                    avatar = userProfile.customAvatarUri.ifBlank { userProfile.avatarResName }
                )
            }
            val pendingPushTap = pendingOrbitPushTapAfterAuth
            if (pendingPushTap != null) {
                pendingOrbitPushTapAfterAuth = null
                megaViewModel.consumePendingDeepLink()
                openOrbitFromTap(pendingPushTap)
                return@LaunchedEffect
            }
            val pending = megaViewModel.consumePendingDeepLink()
            if (!pending.isNullOrBlank()) {
                android.util.Log.d("DeepLink", "Processing pending deep link after login: $pending")
                if (com.example.orbit.OrbitInviteCodeHelper.isOrbitLinkString(pending) ||
                    pending.equals("orbit", ignoreCase = true)
                ) {
                    showSplashScreen = false
                    openAuthenticatedOrbitLink(pending)
                    return@LaunchedEffect
                }
                megaViewModel.handleDeepLink(pending, navigateWhenDone = true, fromQrOrExternalLink = true)
                runCatching {
                    when {
                        pending.startsWith("post/") -> {
                            navController.navigate(pending) {
                                launchSingleTop = true
                            }
                        }
                        pending == "notifications_settings" || pending == "/notifications_settings" -> {
                            navController.navigate(MegaNavRoutes.ROUTE_NOTIFICATIONS_SETTINGS) {
                                launchSingleTop = true
                            }
                        }
                        pending == "verification_insight" || pending == "/verification_insight" -> {
                            showSplashScreen = false
                            navController.navigate(MegaNavRoutes.ROUTE_SETTINGS) {
                                launchSingleTop = true
                            }
                            navController.navigate(MegaNavRoutes.ROUTE_VERIFICATION_INSIGHT) {
                                launchSingleTop = true
                            }
                        }
                        pending == "renew_premium" || pending == "/renew_premium" -> {
                            showSplashScreen = false
                            navController.navigate(MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS) {
                                launchSingleTop = true
                            }
                            navController.navigate(MegaNavRoutes.ROUTE_VERIFY_P39_PAYMENT) {
                                launchSingleTop = true
                            }
                        }
                        pending == "self_profile" || pending == "/profile" -> {
                            showSplashScreen = false
                            megaViewModel.selectTab(MegaBottomTab.PROFILE)
                            navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                        pending == "messages" -> {
                            navController.navigate(MegaNavRoutes.ROUTE_CHATS) {
                                launchSingleTop = true
                            }
                        }
                        pending == "backup_progress" || pending == "/backup_progress" -> {
                            showSplashScreen = false
                            navController.navigate(MegaNavRoutes.ROUTE_BACKUP_PROGRESS) {
                                launchSingleTop = true
                            }
                        }
                        pending == "badges_claimable" || pending == "/badges_claimable" -> {
                            showSplashScreen = false
                            navController.navigate(MegaNavRoutes.ROUTE_BADGES_CLAIMABLE) {
                                launchSingleTop = true
                            }
                        }
                        pending == "badges" || pending == "/badges" -> {
                            showSplashScreen = false
                            navController.navigate(MegaNavRoutes.ROUTE_BADGES) {
                                launchSingleTop = true
                            }
                        }
                        pending == "my_streaks" || pending == "/my_streaks" -> {
                            showSplashScreen = false
                            navController.navigate(MegaNavRoutes.ROUTE_MY_STREAKS) {
                                launchSingleTop = true
                            }
                        }
                    }
                }.onFailure { err ->
                    android.util.Log.w("DeepLink", "Pending deep link navigation error: ${err.message}", err)
                    megaViewModel.showToast("This link path is not handled in the app")
                }
            }
        }
    }

    val navRoute by megaViewModel.navigationRoute.collectAsStateWithLifecycle()
    LaunchedEffect(navRoute) {
        val route = navRoute
        if (!route.isNullOrBlank()) {
            android.util.Log.d("DeepLink", "Navigating via navigationRoute: $route")
            showSplashScreen = false
            when (route) {
                MegaNavRoutes.ROUTE_VERIFICATION_INSIGHT -> {
                    if (currentRoute != MegaNavRoutes.ROUTE_SETTINGS && currentRoute != MegaNavRoutes.ROUTE_VERIFICATION_INSIGHT) {
                        navController.navigate(MegaNavRoutes.ROUTE_SETTINGS) { launchSingleTop = true }
                    }
                    navController.navigate(MegaNavRoutes.ROUTE_VERIFICATION_INSIGHT) { launchSingleTop = true }
                }
                MegaNavRoutes.ROUTE_VERIFY_P39_PAYMENT -> {
                    if (currentRoute != MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS && currentRoute != MegaNavRoutes.ROUTE_VERIFY_P39_PAYMENT) {
                        navController.navigate(MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS) { launchSingleTop = true }
                    }
                    navController.navigate(MegaNavRoutes.ROUTE_VERIFY_P39_PAYMENT) { launchSingleTop = true }
                }
                MegaNavRoutes.ROUTE_PROFILE -> {
                    megaViewModel.selectTab(MegaBottomTab.PROFILE)
                    navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
                MegaNavRoutes.ROUTE_AUTH -> {
                    navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
                else -> {
                    runCatching {
                        navController.navigate(route) { launchSingleTop = true }
                    }.onFailure { err ->
                        android.util.Log.w("DeepLink", "Unhandled route navigation '$route': ${err.message}", err)
                        megaViewModel.showToast("This link path is not handled in the app")
                    }
                }
            }
            megaViewModel.clearNavigationRoute()
        }
    }

    LaunchedEffect(pendingPasswordResetLink) {
        if (pendingPasswordResetLink != null) {
            showSplashScreen = false
            navController.navigate(MegaNavRoutes.ROUTE_SET_NEW_PASSWORD) {
                launchSingleTop = true
            }
        }
    }

    if (forcedLogoutDialogVisible) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {},
            properties = androidx.compose.ui.window.DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            ),
            title = {
                androidx.compose.material3.Text(
                    text = "Logged out",
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            },
            text = {
                androidx.compose.material3.Text(
                    com.example.security.SavedAccountCacheHelper.REMOTE_SECURITY_LOGOUT_MESSAGE
                )
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        megaViewModel.dismissForcedLogoutDialog()
                        megaViewModel.setShowAuthScreen(true)
                        navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = com.example.ui.theme.DeepPurplePrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("forced_logout_go_to_login_button")
                ) {
                    androidx.compose.material3.Text("Go to login")
                }
            }
        )
    }

    if (showLoginLocationDialog && userProfile.isAuthenticated) {
        com.example.ui.screens.SessionLocationExplanationDialog(
            onContinue = {
                showLoginLocationDialog = false
                com.example.network.SecurityAuthApi.markSessionLocationPromptShown(context)
                loginLocationPermissionLauncher.launch(
                    arrayOf(
                        android.Manifest.permission.ACCESS_COARSE_LOCATION,
                        android.Manifest.permission.ACCESS_FINE_LOCATION
                    )
                )
            },
            onNotNow = {
                showLoginLocationDialog = false
                com.example.network.SecurityAuthApi.markSessionLocationPromptShown(context)
                megaViewModel.syncCurrentDeviceLocationAfterPermissionResult(false)
            }
        )
    }

    val errorMessage by megaViewModel.errorMessage.collectAsStateWithLifecycle()
    LaunchedEffect(errorMessage) {
        val err = errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
        }
    }

    // Automatically access location when app is installed/launched to select user's country
    AutoSelectCountryFromLocationEffect { detected ->
        megaViewModel.selectCountry(
            countryName = detected.name,
            countryIso = detected.isoCode,
            flagEmoji = detected.flagEmoji,
            isAutoDetected = true
        )
    }

    val activeTab = MegaNavRoutes.tabForRoute(currentRoute) ?: selectedTab
    // Only the Updates screen hides the bottom navigation bar on scroll
    val canHideBottomNavOnScroll = activeTab == MegaBottomTab.UPDATES

    LaunchedEffect(currentRoute, selectedTab) {
        isBottomNavVisible = true
        if (
            currentRoute != MegaNavRoutes.ROUTE_UPDATES &&
            currentRoute != MegaNavRoutes.ROUTE_HOME &&
            currentRoute != MegaNavRoutes.ROUTE_PROFILE &&
            currentRoute != MegaNavRoutes.ROUTE_PEEP_PROFILE &&
            currentRoute != MegaNavRoutes.ROUTE_CHANNELS &&
            currentRoute != MegaNavRoutes.ROUTE_CHATS &&
            currentRoute != MegaNavRoutes.ROUTE_PEEPS
        ) {
            isSubScreenFullScreen = false
        }
    }

    val nestedScrollConnection = remember(canHideBottomNavOnScroll) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!canHideBottomNavOnScroll) {
                    isBottomNavVisible = true
                    return Offset.Zero
                }
                if (source == NestedScrollSource.UserInput) {
                    if (available.y < -3f) {
                        isBottomNavVisible = false
                    } else if (available.y > 3f) {
                        isBottomNavVisible = true
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (!canHideBottomNavOnScroll) {
                    isBottomNavVisible = true
                }
                return Velocity.Zero
            }
        }
    }

    val navigateToUpdatesWithoutRefresh: () -> Unit = {
        isBottomNavVisible = true
        isSubScreenFullScreen = false
        megaViewModel.selectTab(MegaBottomTab.UPDATES)
        val targetRoute = MegaNavRoutes.ROUTE_UPDATES
        if (currentRoute == MegaNavRoutes.ROUTE_PEEP_PROFILE) {
            navController.navigate(targetRoute) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        } else if (currentRoute != targetRoute && currentRoute != MegaNavRoutes.ROUTE_HOME) {
            navController.navigate(targetRoute) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val navigateToTab: (MegaBottomTab) -> Unit = { tab ->
        val wasAlreadyOnUpdates = currentRoute == MegaNavRoutes.ROUTE_UPDATES ||
            currentRoute == MegaNavRoutes.ROUTE_HOME
        val wasSubScreenOpen = isSubScreenFullScreen
        isBottomNavVisible = true
        isSubScreenFullScreen = false
        // Updates refreshes when user taps the Updates tab
        if (tab == MegaBottomTab.UPDATES) {
            megaViewModel.triggerTabRefresh(MegaBottomTab.UPDATES)
        } else if (tab == MegaBottomTab.CHATS) {
            megaViewModel.triggerTabRefresh(tab)
        }
        megaViewModel.selectTab(tab)
        val targetRoute = MegaNavRoutes.routeForTab(tab)
        if (tab == MegaBottomTab.UPDATES && currentRoute == MegaNavRoutes.ROUTE_PEEP_PROFILE) {
            navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        } else if (currentRoute != targetRoute) {
            navController.navigate(targetRoute) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val navigateToChatRoom: (String) -> Unit = { chatId ->
        if (chatId == com.example.network.OFFICIAL_CHAT_ID) {
            megaViewModel.markOfficialRead()
            megaViewModel.refreshOfficialChannel()
            navController.navigate(MegaNavRoutes.ROUTE_OFFICIAL_CHAT) {
                launchSingleTop = true
            }
        } else {
            val chat = mainChats.find { it.id == chatId }
            val actualIsLocked = userProfile.lockedChatPins.containsKey(chatId)
            
            if (actualIsLocked && chat != null) {
                chatPendingPinUnlock = chat
            } else {
                megaViewModel.openChatRoom(chatId)
                navController.navigate(MegaNavRoutes.chatRoomRoute(chatId)) {
                    launchSingleTop = true
                }
            }
        }
    }

    data class LockedReminderNavigationRequest(
        val peerId: String,
        val chatId: String,
        val peerName: String,
        val messageId: String
    )
    var pendingLockedReminderUnlock by remember { mutableStateOf<LockedReminderNavigationRequest?>(null) }

    val openReminderTargetSafely: (peerId: String, chatId: String, peerName: String, messageId: String, isLockedHint: Boolean) -> Unit =
        { rawPeerId, rawChatId, rawPeerName, messageId, isLockedHint ->
            megaViewModel.pruneExpiredUnlockedPeers()
            val matchChat = mainChats.firstOrNull { c ->
                (rawChatId.isNotBlank() && c.id == rawChatId) ||
                    (rawPeerId.isNotBlank() && (com.example.network.resolveChatLockPeerId(c.id, userProfile.id).equals(rawPeerId, true) || c.id.contains(rawPeerId, true)))
            }
            val resolvedChatId = matchChat?.id ?: rawChatId.ifBlank { "chat_$rawPeerId" }
            val resolvedPeerId = rawPeerId.ifBlank { com.example.network.resolveChatLockPeerId(resolvedChatId, userProfile.id) }
            val resolvedName = matchChat?.name ?: rawPeerName.ifBlank { "Locked chat" }
            val isLocked = isLockedHint ||
                megaViewModel.isPeerLockedRemote(resolvedPeerId) ||
                userProfile.lockedChatPins.containsKey(resolvedChatId)
            val alreadyUnlocked = resolvedPeerId in megaViewModel.sessionUnlockedPeerIds.value
            val proceedOpen: () -> Unit = {
                megaViewModel.setPendingJumpToMessage(messageId)
                megaViewModel.openChatRoom(resolvedChatId)
                navController.navigate(MegaNavRoutes.chatRoomRoute(resolvedChatId)) {
                    launchSingleTop = true
                }
            }
            if (isLocked && !alreadyUnlocked) {
                val fragAct = context.findActivity() as? androidx.fragment.app.FragmentActivity
                if (fragAct != null &&
                    com.example.network.BiometricUnlockHelper.isAvailable(context) &&
                    com.example.network.ChatLockLocalPrefs.isBiometricEnabled(context)
                ) {
                    com.example.network.BiometricUnlockHelper.showPrompt(
                        activity = fragAct,
                        title = "Unlock chat",
                        subtitle = "Verify to view reminder",
                        onSuccess = {
                            megaViewModel.markPeerUnlockedForSession(resolvedPeerId)
                            proceedOpen()
                        },
                        onFallbackToPin = {
                            pendingLockedReminderUnlock = LockedReminderNavigationRequest(
                                peerId = resolvedPeerId,
                                chatId = resolvedChatId,
                                peerName = resolvedName,
                                messageId = messageId
                            )
                        }
                    )
                } else {
                    pendingLockedReminderUnlock = LockedReminderNavigationRequest(
                        peerId = resolvedPeerId,
                        chatId = resolvedChatId,
                        peerName = resolvedName,
                        messageId = messageId
                    )
                }
            } else {
                proceedOpen()
            }
        }

    LaunchedEffect(pendingReminderOpen, userProfile.isAuthenticated, mainChats.size) {
        val target = pendingReminderOpen
        if (target != null && userProfile.isAuthenticated) {
            megaViewModel.consumePendingReminderOpen()
            showSplashScreen = false
            openReminderTargetSafely(target.peerId, target.chatId, "", target.messageId, target.isLocked)
        }
    }

    val openAddStoryFlow: () -> Unit = {
        megaViewModel.clearStorySelectedMedia()
        navController.navigate(MegaNavRoutes.ROUTE_STORY_SELECT_MEDIA) {
            launchSingleTop = true
        }
    }

    val navigateToAuth: () -> Unit = {
        megaViewModel.setShowAuthScreen(true)
        navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
            launchSingleTop = true
        }
    }

    val onMentionClickAction: (String) -> Unit = { handle ->
        showSplashScreen = false
        val cleanHandle = handle.trim().trimStart('@').substringBefore("/").substringBefore("?").trim().lowercase()
        if (cleanHandle.isBlank()) {
            megaViewModel.showToast("No profile found related to that username")
        } else {
            val isSelf = cleanHandle.equals(userProfile.handle.trim().trimStart('@'), ignoreCase = true)
            if (isSelf) {
                megaViewModel.selectTab(MegaBottomTab.PROFILE)
                navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                    launchSingleTop = true
                }
            } else {
                coroutineScope.launch {
                    val resolvedPeep = megaViewModel.resolveVerifiedPeepByHandle(cleanHandle, includeDeleted = true)
                    if (resolvedPeep != null) {
                        navController.navigate(MegaNavRoutes.peepProfileRoute(resolvedPeep.id)) {
                            launchSingleTop = true
                        }
                    } else {
                        megaViewModel.showToast("No profile found related to that username")
                    }
                }
            }
        }
    }

    val onInternalLinkClickAction: (String) -> Unit = { rawUrl ->
        showSplashScreen = false
        val cleanUrl = com.example.ui.components.stripTrailingUrlPunctuation(rawUrl.trim()).first
        if (cleanUrl.startsWith("#")) {
            megaViewModel.setSearchQuery(cleanUrl)
            navController.navigate(MegaNavRoutes.ROUTE_SEARCH) {
                launchSingleTop = true
            }
        } else if (com.example.orbit.OrbitInviteCodeHelper.isOrbitLinkString(cleanUrl)) {
            val cleanedCode = extractCleanOrbitCode(cleanUrl)
            if (userProfile.isAuthenticated) {
                openAuthenticatedOrbitLink(cleanUrl)
            } else {
                orbitController.setPendingJoinCode(cleanedCode)
                megaViewModel.setPendingDeepLink(if (cleanedCode.isNotBlank()) "orbit/$cleanedCode" else "orbit")
                megaViewModel.setShowAuthScreen(true)
                runCatching { navController.navigate(MegaNavRoutes.ROUTE_AUTH) { launchSingleTop = true } }
                megaViewModel.showToast("Please sign in or sign up to join Orbit 🔒")
            }
        } else {
            val path = try {
                val normalized = when {
                    cleanUrl.startsWith("megachat://", ignoreCase = true) ||
                        cleanUrl.startsWith("megachatgo://", ignoreCase = true) ||
                        cleanUrl.startsWith("megachat-go://", ignoreCase = true) -> {
                        val u = android.net.Uri.parse(cleanUrl)
                        "/${u.host.orEmpty()}${u.path.orEmpty()}".replace("//", "/")
                    }
                    cleanUrl.startsWith("/") || cleanUrl.startsWith("@") -> cleanUrl
                    cleanUrl.startsWith("http://", ignoreCase = true) || cleanUrl.startsWith("https://", ignoreCase = true) -> {
                        android.net.Uri.parse(cleanUrl).path ?: ""
                    }
                    else -> {
                        android.net.Uri.parse("https://$cleanUrl").path ?: cleanUrl
                    }
                }
                normalized
            } catch (_: Exception) {
                cleanUrl
            }

            when {
                path.startsWith("/live/") || path.startsWith("live/") -> {
                    val liveId = path.removePrefix("/live/").removePrefix("live/").substringBefore("/").substringBefore("?").trim()
                    if (liveId.isNotBlank()) {
                        megaViewModel.handleDeepLink("/live/$liveId", navigateWhenDone = true)
                    }
                }
                path.startsWith("/wave/") || path.startsWith("wave/") ||
                    path.startsWith("/join/") || path.startsWith("join/") -> {
                    val waveSegment = path
                        .removePrefix("/wave/")
                        .removePrefix("wave/")
                        .removePrefix("/join/")
                        .removePrefix("join/")
                    val highlightPost = waveSegment.substringAfter("#post=", "").substringBefore("&").trim()
                        .ifBlank {
                            runCatching { android.net.Uri.parse(cleanUrl).getQueryParameter("post_id") }.getOrNull().orEmpty().trim()
                        }
                    val waveId = waveSegment
                        .substringBefore("#")
                        .substringBefore("/")
                        .substringBefore("?")
                        .trim()
                    if (waveId.isNotBlank()) {
                        megaViewModel.openWaveRoom(waveId, highlightPostId = highlightPost.takeIf { it.isNotBlank() })
                        navController.navigate(MegaNavRoutes.ROUTE_CHANNELS) {
                            launchSingleTop = true
                        }
                    }
                }
                path.startsWith("/story/") || path.startsWith("story/") -> {
                    val storyId = path.removePrefix("/story/").removePrefix("story/").substringBefore("/").substringBefore("?").trim()
                    if (storyId.isNotBlank()) {
                        megaViewModel.openStoryById(storyId)
                    }
                }
                path.startsWith("/chat/") || path.startsWith("chat/") -> {
                    val chatTarget = path.removePrefix("/chat/").removePrefix("chat/").substringBefore("/").substringBefore("?").trim()
                    if (chatTarget.isNotBlank()) {
                        navigateToChatRoom(chatTarget)
                    }
                }
                path == "/messages" || path.startsWith("/messages/") || path == "/chats" || path.startsWith("/chats/") -> {
                    megaViewModel.selectTab(MegaBottomTab.CHATS)
                    navController.navigate(MegaNavRoutes.ROUTE_CHATS) {
                        launchSingleTop = true
                    }
                }
                path.contains("/@") && path.contains("/p/") -> {
                    val targetPostId = path.substringAfter("/p/").substringBefore("/").substringBefore("?").trim()
                    if (targetPostId.isNotBlank()) {
                        megaViewModel.handleDeepLink("/p/$targetPostId", navigateWhenDone = false)
                        navController.navigate("post_detail/$targetPostId") {
                            launchSingleTop = true
                        }
                    }
                }
                path.startsWith("/s/") || path.startsWith("/share/") || path.startsWith("/p/") || path.startsWith("/post/") -> {
                    val targetPostId = path
                        .removePrefix("/s/")
                        .removePrefix("/share/")
                        .removePrefix("/p/")
                        .removePrefix("/post/")
                        .substringBefore("/")
                        .substringBefore("?")
                        .trim()
                    if (targetPostId.isNotBlank()) {
                        val isShortShare = path.startsWith("/s/") || path.startsWith("/share/")
                        val deepLinkPath = if (isShortShare) "/s/$targetPostId" else "/p/$targetPostId"
                        if (userProfile.isAuthenticated) {
                            megaViewModel.handleDeepLink(deepLinkPath, navigateWhenDone = false)
                            navController.navigate("post_detail/$targetPostId") {
                                launchSingleTop = true
                            }
                        } else {
                            megaViewModel.setPendingDeepLink("post/$targetPostId")
                            navigateToAuth()
                            megaViewModel.showToast("Please log in first to view this content 🔒")
                        }
                    }
                }
                path.startsWith("/@") || path.startsWith("/user/") || path.startsWith("/profile/") || cleanUrl.startsWith("@") -> {
                    val isExternalProfileUrl = com.example.ui.components.isInternalMegaChatUrl(cleanUrl) && !cleanUrl.startsWith("@")
                    val username = path
                        .removePrefix("/user/")
                        .removePrefix("/profile/")
                        .trimStart('/')
                        .trimStart('@')
                        .substringBefore("/")
                        .substringBefore("?")
                        .trim()
                        .lowercase()
                    if (username.isNotBlank()) {
                        if (userProfile.isAuthenticated) {
                            if (isExternalProfileUrl) {
                                megaViewModel.handleDeepLink(
                                    deepLink = "/@$username",
                                    navigateWhenDone = true,
                                    fromQrOrExternalLink = true
                                )
                            } else {
                                onMentionClickAction(username)
                            }
                        } else {
                            megaViewModel.setPendingDeepLink("profile/$username")
                            navigateToAuth()
                            megaViewModel.showToast("Please log in first to view this content 🔒")
                        }
                    } else {
                        megaViewModel.showToast(
                            if (isExternalProfileUrl) "No profile found related to that qr code"
                            else "No profile found related to that username"
                        )
                    }
                }
                else -> {
                    val externalHref = if (!cleanUrl.startsWith("http://", ignoreCase = true) && !cleanUrl.startsWith("https://", ignoreCase = true)) {
                        "https://$cleanUrl"
                    } else {
                        cleanUrl
                    }
                    runCatching {
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(externalHref))
                        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }
                }
            }
        }
    }
    var showGlobalNotificationsScreen by rememberSaveable { mutableStateOf(false) }

    val openNotificationsSignal by megaViewModel.openNotificationsSignal.collectAsStateWithLifecycle()
    LaunchedEffect(openNotificationsSignal) {
        if (openNotificationsSignal) {
            showGlobalNotificationsScreen = true
            megaViewModel.consumeOpenNotificationsSignal()
        }
    }

    var showOwnerReportsScreen by rememberSaveable { mutableStateOf(false) }
    val openOwnerReportsSignal by megaViewModel.openOwnerReportsSignal.collectAsStateWithLifecycle()
    LaunchedEffect(openOwnerReportsSignal, userProfile.isOwner) {
        if (openOwnerReportsSignal) {
            if (userProfile.isOwner) {
                showOwnerReportsScreen = true
            }
            megaViewModel.consumeOpenOwnerReportsSignal()
        }
    }

    LaunchedEffect(Unit) {
        com.example.ui.components.ModerationNotificationHelper.events.collect { event ->
            when (event) {
                is com.example.ui.components.ModerationPushEvent.Banned -> {
                    megaViewModel.triggerRemoteBannedKick(
                        bannedUntil = event.bannedUntil,
                        reason = event.reason.ifBlank { "Your account has been suspended by MegaChat Go moderation." }
                    )
                }
                is com.example.ui.components.ModerationPushEvent.Warning -> {
                    megaViewModel.refreshModerationState()
                }
            }
        }
    }

    val maintScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(showOwnerReportsScreen, userProfile.isOwner) {
        if (showOwnerReportsScreen && userProfile.isOwner) {
            megaViewModel.markImpersonationReportsSeen()
        }
    }
    if (userProfile.isOwner && showOwnerReportsScreen) {
        MegaChatGoTheme(darkTheme = userProfile.isDarkMode) {
            com.example.ui.screens.OwnerImpersonationReportsScreen(
                onBack = { showOwnerReportsScreen = false },
                onOpenProfile = { usernameOrId ->
                    showOwnerReportsScreen = false
                    navController.navigate(MegaNavRoutes.peepProfileRoute(usernameOrId)) { launchSingleTop = true }
                },
                onModerationChanged = {
                    megaViewModel.refreshModerationState()
                    megaViewModel.checkPendingImpersonationReportsIfOwner()
                },
                onUserUnbanned = { unbannedUserId ->
                    maintScope.launch {
                        megaViewModel.restoreUnbannedUserToPeeps(unbannedUserId)
                    }
                },
                onReportsSeen = {
                    megaViewModel.markImpersonationReportsSeen()
                }
            )
        }
        return
    }

    if (maintenanceScreenMode == com.example.maintenance.MaintenanceOverlayMode.DETAILS) {
        MegaChatGoTheme(darkTheme = userProfile.isDarkMode) {
            com.example.ui.screens.MaintenanceDetailsScreen(
                config = maintenanceConfig,
                isChecking = isCheckingMaintenance,
                isMaintenanceOn = maintenanceConfig.maintenanceMode || isQuotaRestricted,
                onOpenApp = {
                    megaViewModel.retryMaintenanceCheck {
                        showSplashScreen = false
                        val dest = if (userProfile.isAuthenticated) MegaNavRoutes.ROUTE_UPDATES else MegaNavRoutes.ROUTE_AUTH
                        navController.navigate(dest) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onTryAgain = {
                    megaViewModel.retryMaintenanceCheck {
                        showSplashScreen = false
                        val dest = if (userProfile.isAuthenticated) MegaNavRoutes.ROUTE_UPDATES else MegaNavRoutes.ROUTE_AUTH
                        navController.navigate(dest) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onBack = {
                    megaViewModel.closeMaintenanceDetails()
                }
            )
        }
        return
    }

    if (maintenanceScreenMode == com.example.maintenance.MaintenanceOverlayMode.MAINTENANCE &&
        activeCall == null &&
        incomingCall == null
    ) {
        MegaChatGoTheme(darkTheme = userProfile.isDarkMode) {
            com.example.ui.screens.MaintenanceScreen(
                config = maintenanceConfig,
                isChecking = isCheckingMaintenance,
                onTryAgain = {
                    megaViewModel.retryMaintenanceCheck {
                        showSplashScreen = false
                        val dest = if (userProfile.isAuthenticated) MegaNavRoutes.ROUTE_UPDATES else MegaNavRoutes.ROUTE_AUTH
                        navController.navigate(dest) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onSeeMaintenance = {
                    megaViewModel.openMaintenanceDetails()
                },
                onOwnerSignIn = {
                    megaViewModel.enterOwnerSignInFromMaintenance()
                    showSplashScreen = false
                    navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        return
    }

    val bannedScreenState by megaViewModel.bannedScreenState.collectAsStateWithLifecycle()
    if (bannedScreenState != null) {
        MegaChatGoTheme(darkTheme = userProfile.isDarkMode) {
            com.example.ui.components.BannedAccountScreen(
                state = bannedScreenState!!,
                onSwitchAccount = {
                    megaViewModel.dismissBannedScreen()
                    megaViewModel.setShowAuthScreen(true)
                    navController.navigate(MegaNavRoutes.ROUTE_ACCOUNTS) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBackToSignIn = {
                    megaViewModel.dismissBannedScreen()
                    megaViewModel.setShowAuthScreen(true)
                    navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        return
    }

    // Warnings are delivered ONLY via the Chats header warning icon + full-screen Warnings screen.
    // No login popup dialog.

    activeBroadcastPopup?.let { popupRecord ->
        MegaChatGoTheme(darkTheme = userProfile.isDarkMode) {
            com.example.ui.screens.BroadcastPopupDialog(
                record = popupRecord,
                onPrimaryAction = {
                    com.example.maintenance.MaintenanceManager.dismissBroadcastPopup()
                    megaViewModel.markLocalBroadcastRead(popupRecord.id)
                    if (com.example.maintenance.MaintenanceManager.isMaintenanceBroadcastType(popupRecord.type)) {
                        megaViewModel.openMaintenanceDetails()
                    } else {
                        maintScope.launch {
                            val blocked = megaViewModel.evaluateMaintenanceOnEntry(showToastIfBlocked = true)
                            if (!blocked) {
                                showSplashScreen = false
                            }
                        }
                    }
                },
                onLater = {
                    com.example.maintenance.MaintenanceManager.dismissBroadcastPopup()
                }
            )
        }
    }

    val pendingReports by megaViewModel.pendingImpersonationReports.collectAsState()
    LaunchedEffect(userProfile.isOwner, userProfile.id) {
        if (userProfile.isOwner) {
            megaViewModel.checkPendingImpersonationReportsIfOwner()
        }
    }

    if (userProfile.isOwner && pendingReports.isNotEmpty()) {
        val currentReport = pendingReports.first()
        val hasValidAccount = currentReport.hasValidReportedAccount()
        val displayTriedName = currentReport.triedName().ifBlank { "Unknown" }
        val displayTriedUsername = currentReport.triedUsername().ifBlank { "Unknown" }
        val targetLabel = "Name: $displayTriedName | Username: $displayTriedUsername"
        var showPopup by remember(currentReport.id) { mutableStateOf(true) }
        var showWarnDialog by remember(currentReport.id) { mutableStateOf(false) }
        var showBanDialog by remember(currentReport.id) { mutableStateOf(false) }

        if (showWarnDialog && hasValidAccount) {
            com.example.ui.components.WarnUserDialog(
                targetDisplayLabel = targetLabel,
                onDismiss = { showWarnDialog = false },
                onSendWarning = { warningText ->
                    megaViewModel.warnReportedUser(
                        reportId = currentReport.id,
                        reportedId = currentReport.reported_id.orEmpty(),
                        warningText = warningText
                    )
                },
                onSuccess = {
                    showWarnDialog = false
                    showPopup = false
                    android.widget.Toast.makeText(context, "Warning sent", android.widget.Toast.LENGTH_SHORT).show()
                }
            )
        } else if (showBanDialog && hasValidAccount) {
            com.example.ui.components.BanUserDurationDialog(
                targetDisplayLabel = targetLabel,
                onDismiss = { showBanDialog = false },
                onSelectDuration = { durationCode, _ ->
                    megaViewModel.banReportedUser(
                        reportId = currentReport.id,
                        reportedId = currentReport.reported_id.orEmpty(),
                        duration = durationCode,
                        reason = "Impersonation"
                    )
                },
                onSuccess = { durationLabel ->
                    showBanDialog = false
                    showPopup = false
                    android.widget.Toast.makeText(context, "User banned ($durationLabel)", android.widget.Toast.LENGTH_SHORT).show()
                }
            )
        } else if (showPopup) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("🚨 Someone tried to impersonate you!") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Name tried: $displayTriedName")
                        Text("Username tried: $displayTriedUsername")
                        Text("Time: ${currentReport.formattedTime()}")
                        if (!hasValidAccount) {
                            Text(
                                text = "No account",
                                color = Color(0xFFDC2626),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showWarnDialog = true },
                                enabled = hasValidAccount,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFD97706),
                                    disabledContainerColor = Color(0xFFD1D5DB)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("owner_popup_warn_button")
                            ) {
                                Text("Warn", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                            }
                            Button(
                                onClick = { showBanDialog = true },
                                enabled = hasValidAccount,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFDC2626),
                                    disabledContainerColor = Color(0xFFD1D5DB)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("owner_popup_ban_button")
                            ) {
                                Text("Ban", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(
                        onClick = {
                            megaViewModel.dismissImpersonationReport(currentReport.id)
                            showPopup = false
                        },
                        modifier = Modifier.testTag("owner_popup_dismiss_button")
                    ) {
                        Text("Dismiss")
                    }
                }
            )
        }
    }

    val badgeDirectory = remember(userProfile.id, userProfile.isOwner, userProfile.handle, userProfile.isVerified, peeps) {
        val ownerHandles = mutableSetOf<String>()
        val verifiedHandles = mutableSetOf<String>()
        val ownerIds = mutableSetOf<String>()
        if (userProfile.isOwner) {
            userProfile.id.takeIf { it.isNotBlank() }?.let { ownerIds.add(it) }
            val h = com.example.ui.components.normalizeHandleKey(userProfile.handle)
            if (h.isNotBlank()) ownerHandles.add(h)
        }
        if (userProfile.isVerified) {
            com.example.ui.components.normalizeHandleKey(userProfile.handle).takeIf { it.isNotBlank() }?.let { verifiedHandles.add(it) }
        }
        peeps.forEach { peep ->
            val h = com.example.ui.components.normalizeHandleKey(peep.handle)
            if (peep.isOwner) {
                if (h.isNotBlank()) ownerHandles.add(h)
                peep.id.takeIf { it.isNotBlank() }?.let { ownerIds.add(it) }
            }
            if (peep.isVerified && h.isNotBlank()) {
                verifiedHandles.add(h)
            }
        }
        com.example.ui.components.MegaChatBadgeDirectory(
            ownerHandles = ownerHandles,
            verifiedHandles = verifiedHandles,
            ownerIds = ownerIds
        )
    }

    if (showGlobalNotificationsScreen) {
        MegaChatGoTheme(darkTheme = userProfile.isDarkMode) {
            CompositionLocalProvider(
                LocalHideReadReceipts provides false,
                LocalChatFontSize provides userProfile.chatFontSize,
                LocalAppLanguage provides currentAppLanguage,
                LocalOnMentionClick provides onMentionClickAction,
                LocalOnInternalLinkClick provides onInternalLinkClickAction,
                com.example.ui.components.LocalMegaChatBadgeDirectory provides badgeDirectory,
                LocalConnectivityState provides ConnectivityUiState(isOnline = isOnline, justCameBackOnline = justCameBackOnline),
                LocalMediaRetryTick provides mediaRetryTick
            ) {
                MegaNotificationsScreen(
                    notifications = activityNotifications,
                    posts = updatePosts,
                    peeps = peeps,
                    channels = channels,
                    userProfile = userProfile,
                    postComments = postComments,
                    followsPairs = followsPairs,
                    activeLiveStreams = activeLiveStreams,
                    onFollowBack = { notif ->
                        val followerId = notif.actorId.ifBlank { notif.postId }
                        megaViewModel.followBackFromNotification(
                            followerUserId = followerId,
                            followerName = notif.actorName,
                            followerHandle = notif.actorHandle,
                            followerAvatar = notif.actorAvatarResName
                        )
                    },
                    onAcceptFollowRequest = { notif ->
                        megaViewModel.acceptFollowRequest(notif)
                    },
                    onDeclineFollowRequest = { notif ->
                        megaViewModel.declineFollowRequest(notif)
                    },
                    onMarkNotificationRead = { notifId -> megaViewModel.markActivityNotificationRead(notifId) },
                    onMarkAllRead = { megaViewModel.markAllActivityNotificationsRead() },
                    onToggleLikePost = { megaViewModel.toggleLikePost(it) },
                    onAddCommentToPost = { post, commentText -> megaViewModel.addCommentToPost(post, commentText) },
                    onOpenAuthorProfile = { peep ->
                        showGlobalNotificationsScreen = false
                        val isSelf = peep.id == "self_user" || peep.handle.removePrefix("@").equals(userProfile.handle.removePrefix("@"), ignoreCase = true)
                        if (isSelf) {
                            megaViewModel.selectTab(MegaBottomTab.PROFILE)
                            navController.navigate(MegaNavRoutes.ROUTE_PROFILE) { launchSingleTop = true }
                        } else {
                            navController.navigate(MegaNavRoutes.peepProfileRoute(peep.id)) { launchSingleTop = true }
                        }
                    },
                    onOpenWave = { waveId ->
                        showGlobalNotificationsScreen = false
                        megaViewModel.openWaveRoom(waveId)
                        megaViewModel.selectTab(MegaBottomTab.WAVES)
                        navController.navigate(MegaNavRoutes.ROUTE_CHANNELS) { launchSingleTop = true }
                    },
                    onOpenStoryById = { storyId ->
                        showGlobalNotificationsScreen = false
                        megaViewModel.openStoryById(storyId)
                    },
                    onOpenChat = { chatId ->
                        showGlobalNotificationsScreen = false
                        navigateToChatRoom(chatId)
                    },
                    onOpenPost = null,
                    onOpenLiveNotification = { notif ->
                        showGlobalNotificationsScreen = false
                        megaViewModel.openLiveFromNotification(notif)
                    },
                    onOpenOrbitNotification = { notif ->
                        showGlobalNotificationsScreen = false
                        openOrbitFromTap(
                            OrbitPushTapPayload(
                                orbitId = notif.postId.trim(),
                                code = "",
                                deepLink = notif.commentId.trim(),
                                url = notif.commentId.trim()
                            )
                        )
                    },
                    onJoinLiveStream = { stream ->
                        showGlobalNotificationsScreen = false
                        megaViewModel.joinLiveStream(stream)
                    },
                    localBroadcasts = localBroadcasts,
                    onMarkBroadcastRead = { key -> megaViewModel.markLocalBroadcastRead(key) },
                    onOpenMaintenanceDetails = {
                        showGlobalNotificationsScreen = false
                        megaViewModel.openMaintenanceDetails()
                    },
                    onOpenAnnouncementApp = {
                        showGlobalNotificationsScreen = false
                    },
                    onBack = { showGlobalNotificationsScreen = false }
                )
            }
        }
        return
    }

    val seasonalSettings by com.example.seasonal.SeasonalLiveFrameManager.settingsFlow.collectAsStateWithLifecycle()
    val isSeasonalActive by com.example.seasonal.SeasonalLiveFrameManager.isFrameActiveFlow.collectAsStateWithLifecycle()
    val isGiftBubblesActive by com.example.seasonal.SeasonalLiveFrameManager.isGiftBubblesActiveFlow.collectAsStateWithLifecycle()
    val isSantaCapActive by com.example.seasonal.SeasonalLiveFrameManager.isSantaCapActiveFlow.collectAsStateWithLifecycle()

    MegaChatGoTheme(darkTheme = userProfile.isDarkMode) {
        CompositionLocalProvider(
            LocalHideReadReceipts provides false,
            LocalChatFontSize provides userProfile.chatFontSize,
            LocalAppLanguage provides currentAppLanguage,
            LocalOnMentionClick provides onMentionClickAction,
            LocalOnInternalLinkClick provides onInternalLinkClickAction,
            com.example.ui.components.LocalMegaChatBadgeDirectory provides badgeDirectory,
            LocalConnectivityState provides ConnectivityUiState(isOnline = isOnline, justCameBackOnline = justCameBackOnline),
            LocalMediaRetryTick provides mediaRetryTick,
            com.example.ui.components.LocalSeasonalLiveFrameActive provides isSeasonalActive,
            com.example.ui.components.LocalSeasonalGiftBubblesActive provides isGiftBubblesActive,
            com.example.ui.components.LocalSeasonalSantaCapActive provides isSantaCapActive,
            com.example.orbit.components.LocalOrbitPlayPostHandler provides { pid ->
                if (pid.isNotBlank()) playInOrbitPostId = pid
            }
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .nestedScroll(nestedScrollConnection)
                .pointerInput(canHideBottomNavOnScroll) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val anyPressed = event.changes.any { it.pressed }

                            if (!canHideBottomNavOnScroll) {
                                isBottomNavVisible = true
                                continue
                            }

                            val totalDy = event.changes.fold(0f) { acc, change ->
                                acc + change.positionChangeIgnoreConsumed().y
                            }
                            if (anyPressed) {
                                if (totalDy < -6f) {
                                    isBottomNavVisible = false
                                } else if (totalDy > 6f) {
                                    isBottomNavVisible = true
                                }
                            }
                        }
                    }
                }
        ) {
            if (isSeasonalActive) {
                com.example.ui.components.ChristmasSeasonalLiveFrameOverlay(
                    isActive = true,
                    sparklesEnabled = seasonalSettings.isSparklesActive(),
                    isDarkMode = userProfile.isDarkMode,
                    avoidBottomRightComposerZone = currentRoute == MegaNavRoutes.ROUTE_CHAT_ROOM ||
                        currentRoute == MegaNavRoutes.ROUTE_CHAT ||
                        currentRoute == MegaNavRoutes.ROUTE_OFFICIAL_CHAT,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(5000f)
                )
            }
            val isUploading by megaViewModel.isUploading.collectAsStateWithLifecycle()
            val uploadProgress by megaViewModel.uploadProgress.collectAsStateWithLifecycle()
            val uploadOverlayTitle by megaViewModel.uploadOverlayTitle.collectAsStateWithLifecycle()
            val uploadCompletionMessage by megaViewModel.uploadCompletionMessage.collectAsStateWithLifecycle()
            val postPublishedScrollTrigger by megaViewModel.postPublishedScrollTrigger.collectAsStateWithLifecycle()
            val isFeedRandomOrder by megaViewModel.isFeedRandomOrder.collectAsStateWithLifecycle()

            AnimatedVisibility(
                visible = isOwnerToolsAllowed && (maintenanceConfig.maintenanceMode || isQuotaRestricted) && !showSplashScreen,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(animationSpec = tween(180)),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(animationSpec = tween(180)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .zIndex(9998f)
            ) {
                com.example.ui.screens.OwnerMaintenanceBanner(
                    isQuotaRestricted = isQuotaRestricted,
                    onOpenSettings = {
                        navController.navigate(MegaNavRoutes.ROUTE_SETTINGS) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            AnimatedVisibility(
                visible = (activeTab != MegaBottomTab.UPDATES) && (isUploading || uploadCompletionMessage != null),
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(animationSpec = tween(180)),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(animationSpec = tween(180)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .zIndex(9999f)
            ) {
                val isCompletedBanner = !isUploading && uploadCompletionMessage != null
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCompletedBanner) {
                        Color(0xFF10B981)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    border = if (isCompletedBanner) null else BorderStroke(
                        0.8.dp,
                        Color(0xFF7C3AED).copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(if (isCompletedBanner) "upload_post_shared_banner" else "upload_top_progress_bar")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            if (isCompletedBanner) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Post shared",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = uploadCompletionMessage ?: "Post shared ✨️",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF7C3AED),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = uploadOverlayTitle,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${uploadProgress.coerceIn(0, 100)}%",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF7C3AED),
                                        modifier = Modifier.testTag("upload_top_progress_percent")
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    IconButton(
                                        onClick = { megaViewModel.cancelUpload() },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Cancel Upload",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (!isCompletedBanner) {
                            LinearProgressIndicator(
                                progress = (uploadProgress / 100f).coerceIn(0f, 1f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp),
                                color = Color(0xFF7C3AED),
                                trackColor = Color(0xFF7C3AED).copy(alpha = 0.18f)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(
                    visible = activeCall?.isMinimized == true,
                    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(animationSpec = tween(180)),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(animationSpec = tween(180))
                ) {
                    activeCall?.let { minimizedState ->
                        MinimizedCallBanner(
                            callState = minimizedState,
                            onRestore = { megaViewModel.restoreActiveCall() },
                            onToggleMute = { megaViewModel.toggleCallMicMute() },
                            onToggleSpeaker = { megaViewModel.toggleCallSpeaker() },
                            onEndCall = { megaViewModel.endCall() }
                        )
                    }
                }

                Scaffold(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val promptText = pinLimitPremiumPrompt
                            if (!promptText.isNullOrBlank()) {
                                Surface(
                                    onClick = {
                                        megaViewModel.dismissPinLimitPremiumPrompt()
                                        navController.navigate(MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS) {
                                            launchSingleTop = true
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = com.example.ui.theme.DeepPurplePrimary,
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("pin_limit_premium_prompt")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = promptText,
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Benefits",
                                            color = Color(0xFFE9D8FD),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF16103C),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .border(1.dp, Color(0xFFE5DDF5), RoundedCornerShape(16.dp))
                                )
                            }
                        }
                    },
                    bottomBar = {
                        AnimatedVisibility(
                            visible = !isFullScreenDestination && (!canHideBottomNavOnScroll || isBottomNavVisible),
                            enter = slideInVertically(
                                initialOffsetY = { fullHeight -> fullHeight },
                                animationSpec = tween(durationMillis = 220)
                            ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                            exit = slideOutVertically(
                                targetOffsetY = { fullHeight -> fullHeight },
                                animationSpec = tween(durationMillis = 220)
                            ) + fadeOut(animationSpec = tween(durationMillis = 160))
                        ) {
                            MegaBottomNavigationBar(
                                selectedTab = activeTab,
                                unreadChatsCount = totalUnreadChats,
                                hasUnreadWaves = hasUnreadWavesDot,
                                onSelectTab = navigateToTab
                            )
                        }
                    }
                ) { innerPadding ->
                    androidx.activity.compose.BackHandler(enabled = activeCall != null) {
                        val act = view.context as? MainActivity
                        val curCall = activeCall
                        if (curCall != null) {
                            com.example.services.NotificationForegroundService.startCallForeground(
                                context = context,
                                peerName = curCall.chatName,
                                isVideo = curCall.isVideo,
                                callId = curCall.callId,
                                roomName = curCall.roomName,
                                peerId = curCall.peerId
                            )
                            val alreadyPrompted = appPrefs.getBoolean("has_prompted_overlay_permission", false)
                            if (!android.provider.Settings.canDrawOverlays(context) && !alreadyPrompted && act != null) {
                                appPrefs.edit().putBoolean("has_prompted_overlay_permission", true).apply()
                                act.showOverlayPermissionPromptFlow.value = true
                            } else {
                                if (android.provider.Settings.canDrawOverlays(context)) {
                                    com.example.services.CallOverlayBridge.updateState(
                                        state = curCall,
                                        r = liveKitRoom,
                                        local = liveKitLocalVideoTrack,
                                        remote = liveKitRemoteVideoTrack
                                    )
                                    com.example.services.CallFloatingOverlayService.showOverlay(context)
                                }
                                act?.moveTaskToBack(true)
                            }
                        }
                    }
                    NavHost(
                        navController = navController,
                        startDestination = initialStartDestination,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (activeCall?.isMinimized == true) Modifier
                                else Modifier.windowInsetsPadding(WindowInsets.statusBars)
                            )
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                    // Updates View (Default landing screen after splash screen)
                    val renderUpdatesHome: @Composable () -> Unit = {
                        UpdatesScreen(
                            stories = stories,
                            posts = feedPosts,
                            peeps = peeps,
                            channels = channels,
                            savedAccounts = savedAccounts,
                            userProfile = userProfile,
                            postComments = postComments,
                            activityNotifications = activityNotifications,
                            followerIds = followerIds,
                            followsPairs = followsPairs,
                            onFollowBack = { notif ->
                                val followerId = notif.actorId.ifBlank { notif.postId }
                                megaViewModel.followBackFromNotification(
                                    followerUserId = followerId,
                                    followerName = notif.actorName,
                                    followerHandle = notif.actorHandle,
                                    followerAvatar = notif.actorAvatarResName
                                )
                            },
                            onAcceptFollowRequest = { notif ->
                                megaViewModel.acceptFollowRequest(notif)
                            },
                            onDeclineFollowRequest = { notif ->
                                megaViewModel.declineFollowRequest(notif)
                            },
                            isRefreshing = MegaBottomTab.UPDATES in refreshingTabs,
                            postPublishedScrollTrigger = postPublishedScrollTrigger,
                            onConsumePostPublishedScrollTrigger = {
                                megaViewModel.consumePostPublishedScrollTrigger()
                            },
                            onRefresh = { megaViewModel.triggerTabRefresh(MegaBottomTab.UPDATES) },
                            onStoryClick = { megaViewModel.openStory(it) },
                            onAddStory = { cap, loc, img, aud, mentions -> 
                                megaViewModel.addNewStory(cap, loc, img, aud, mentions) 
                            },
                            onAddStoryWithImage = { cap, loc, img, aud, mentions ->
                                megaViewModel.updateStoryPrivacy(option = aud)
                                megaViewModel.addNewStory(cap, loc, img, aud, mentions)
                            },
                            onAddStoryFull = { cap, loc, img, aud, mentions, filter, drawing, stickers, mentionsData ->
                                megaViewModel.updateStoryPrivacy(option = aud)
                                megaViewModel.addNewStory(cap, loc, img, aud, mentions, filter, drawing, stickers, mentionsData)
                            },
                            onCreatePost = { txt, loc, photo -> megaViewModel.createUpdatePost(txt, loc, photo) },
                            onCreatePostFull = { txt, loc, photo, img, _ ->
                                if (img.isNotBlank() && (img.contains("content://") || img.contains("file://"))) {
                                    val uris = img.split(",").map { it.trim() }.filter { it.isNotBlank() }.map { s: String -> Uri.parse(s) }
                                    megaViewModel.createPostMulti(context, txt, uris)
                                } else {
                                    megaViewModel.createUpdatePost(txt, loc, photo, img)
                                }
                            },
                            onPublishCreatePost = { caption, mediaItems, onProgress ->
                                megaViewModel.publishCreatePost(context, caption, mediaItems, onProgress)
                            },
                            onStartPublishCreatePost = { caption, mediaItems ->
                                megaViewModel.startPublishCreatePost(context, caption, mediaItems)
                                navigateToUpdatesWithoutRefresh()
                            },
                            isShuffledFeed = isFeedRandomOrder,
                            onPostScrolledPastFast = { megaViewModel.recordFeedPostFastSkip(it) },
                            onPostDwellOrEngage = { megaViewModel.recordFeedPostDwellOrEngagement(it) },
                            onPostDwellTime = { post, dwellMs -> megaViewModel.recordFeedPostDwellTime(post, dwellMs) },
                            onMarkPostShown = { megaViewModel.markFeedPostShown(it) },
                            activeLiveStreams = activeLiveStreams,
                            feedPreviewRoom = feedPreviewRoom,
                            feedPreviewLiveId = feedPreviewLiveId,
                            feedPreviewVideoTrack = feedPreviewVideoTrack,
                            onGoLiveClick = { megaViewModel.openGoLiveScreen() },
                            onWatchLivesClick = { megaViewModel.openWatchLivesSheet() },
                            onJoinLiveStream = { stream -> megaViewModel.joinLiveStream(stream) },
                            onHeartLivePost = { stream -> megaViewModel.sendHeartFromFeed(stream) },
                            onCommentLivePost = { stream -> megaViewModel.joinLiveStream(stream, focusComments = true) },
                            onOpenLiveNotification = { notif -> megaViewModel.openLiveFromNotification(notif) },
                            isUploading = isUploading,
                            uploadProgress = uploadProgress,
                            uploadTitle = uploadOverlayTitle,
                            uploadCompletionMessage = uploadCompletionMessage,
                            onCancelUpload = { megaViewModel.cancelUpload() },
                            onDeletePost = { postId -> megaViewModel.deleteUpdatePost(postId) },
                            onDeleteStory = { storyId -> megaViewModel.deleteStory(storyId) },
                            onToggleLikePost = { megaViewModel.toggleLikePost(it) },
                            onAddCommentToPost = { post, commentText ->
                                megaViewModel.addCommentToPost(post, commentText)
                            },
                            onEditCommentOnPost = { postId, commentId, newText ->
                                megaViewModel.editCommentOnPost(postId, commentId, newText)
                            },
                            onDeleteCommentOnPost = { post, commentId ->
                                megaViewModel.deleteCommentOnPost(post, commentId)
                            },
                            onToggleLikeCommentOnPost = { postId, commentId ->
                                megaViewModel.toggleLikeCommentOnPost(postId, commentId)
                            },
                            onRepostPost = { post ->
                                megaViewModel.repostUpdatePost(post)
                            },
                            onAddToStoryFromPost = { post ->
                                megaViewModel.sharePostToStory(post)
                            },
                            onTranslatePostWithAi = { megaViewModel.translatePostWithGemini(it) },
                            onSharePostToChat = { preview ->
                                megaViewModel.sendMessage(
                                    chatId = "chat_gaborone_devs",
                                    text = preview
                                )
                                megaViewModel.showToast("Shared post to Gaborone Devs Hub 🇧🇼")
                            },
                            onMarkNotificationRead = { notifId ->
                                megaViewModel.markActivityNotificationRead(notifId)
                            },
                            onMarkAllNotificationsRead = {
                                megaViewModel.markAllActivityNotificationsRead()
                            },
                            onSyncSupabase = { megaViewModel.syncSupabaseSearchData() },
                            onOpenAccountProfile = { peep ->
                                val isSelf = peep.id == "self_user" ||
                                    peep.handle.removePrefix("@").equals(userProfile.handle.removePrefix("@"), ignoreCase = true) ||
                                    peep.name.equals(userProfile.name, ignoreCase = true)
                                if (isSelf) {
                                    megaViewModel.selectTab(MegaBottomTab.PROFILE)
                                    navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navController.navigate(MegaNavRoutes.peepProfileRoute(peep.id)) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onOpenChat = navigateToChatRoom,
                            onOpenWavesTab = {
                                megaViewModel.selectTab(MegaBottomTab.WAVES)
                            },
                            onOpenWaveById = { waveId ->
                                megaViewModel.openWaveRoom(waveId)
                            },
                            onOpenSearchScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_SEARCH) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenCreateStoryScreen = openAddStoryFlow,
                            onOpenStoryById = { megaViewModel.openStoryById(it) },
                            onSubScreenFullScreenChanged = { isSubFullScreen ->
                                isSubScreenFullScreen = isSubFullScreen
                            },
                            onPhotoClick = { postId, page ->
                                navController.currentBackStackEntry?.savedStateHandle?.set("last_viewed_post_id", postId)
                                megaViewModel.setLastViewedPostId(postId)
                                navController.navigate("photo_viewer/$postId/$page") {
                                    launchSingleTop = true
                                }
                            },
                            onVideoClick = { postId ->
                                navController.currentBackStackEntry?.savedStateHandle?.set("last_viewed_post_id", postId)
                                megaViewModel.setLastViewedPostId(postId)
                                navController.navigate("post_detail/$postId") {
                                    launchSingleTop = true
                                }
                            },
                            feedListState = megaViewModel.feedListState,
                            lastViewedPostId = lastViewedPostId,
                            restoreViewedPostId = navController.currentBackStackEntry?.savedStateHandle?.get<String>("restore_post_id") ?: pendingRestorePostId,
                            onRememberViewedPost = { postId ->
                                navController.currentBackStackEntry?.savedStateHandle?.set("last_viewed_post_id", postId)
                                megaViewModel.setLastViewedPostId(postId)
                            },
                            onClearViewedPost = {
                                navController.currentBackStackEntry?.savedStateHandle?.remove<String>("last_viewed_post_id")
                                megaViewModel.clearLastViewedPostId()
                            },
                            onClearRestoreViewedPost = {
                                navController.currentBackStackEntry?.savedStateHandle?.remove<String>("restore_post_id")
                                megaViewModel.clearPendingRestorePostId()
                            },
                            deletedAccountIds = deletedAccountIds,
                            hasMorePosts = hasMoreFeedPosts,
                            isLoadingMorePosts = isLoadingMoreFeedPosts,
                            onLoadMorePosts = { megaViewModel.loadMoreFeedPosts() }
                        )
                    }

                    // Chats View
                    val renderChatsHome: @Composable () -> Unit = {
                        val totalWarningsCount by megaViewModel.totalWarningsCount.collectAsStateWithLifecycle()
                        val unreadWarningsCount by megaViewModel.unreadWarningsCount.collectAsStateWithLifecycle()
                        val sessionUnlockedPeerIds by megaViewModel.sessionUnlockedPeerIds.collectAsStateWithLifecycle()
                        val isHiddenChatsRevealed by megaViewModel.isHiddenChatsRevealed.collectAsStateWithLifecycle()
                        val isDecoyChatsRevealed by megaViewModel.isDecoyChatsRevealed.collectAsStateWithLifecycle()
                        val pendingScheduledMap by megaViewModel.pendingScheduledMessagesByChat.collectAsStateWithLifecycle()
                        val pendingScheduledChatIds = remember(pendingScheduledMap) {
                            pendingScheduledMap.filterValues { it.isNotEmpty() }.keys
                        }
                        LaunchedEffect(userProfile.id) {
                            megaViewModel.refreshUserWarningCounts()
                            megaViewModel.refreshOfficialChannel()
                        }
                        ChatsScreen(
                            chats = mainChats,
                            messageRequests = messageRequests,
                            stories = stories,
                            typingByChat = typingByChat,
                            searchQuery = chatSearchQuery,
                            isDataSaverEnabled = userProfile.isDataSaverEnabled,
                            isDarkMode = userProfile.isDarkMode,
                            lockedChatPins = userProfile.lockedChatPins,
                            isRefreshing = MegaBottomTab.CHATS in refreshingTabs,
                            isInitialSyncing = isInitialChatsSyncing,
                            isLoadingMoreChats = isLoadingMoreChats,
                            hasMoreChats = hasMoreChats,
                            onLoadMoreChats = { megaViewModel.loadNextChatsPage() },
                            chatsLoadError = chatsLoadError,
                            activelyBannedUserIds = activelyBannedUserIds,
                            bannedUntilByUserId = bannedUntilByUserId,
                            deletedAccountIds = deletedAccountIds,
                            onRefresh = {
                                megaViewModel.triggerTabRefresh(MegaBottomTab.CHATS)
                                megaViewModel.refreshUserWarningCounts()
                                megaViewModel.refreshMyBlockedUsers()
                                orbitController.refreshOngoingPrivateOrbits(showLoading = false)
                            },
                            onSearchQueryChange = { megaViewModel.setChatSearchQuery(it) },
                            onChatClick = navigateToChatRoom,
                            onStoryClick = { megaViewModel.openStory(it) },
                            onAddStory = { cap, loc, img, aud, mentions ->
                                megaViewModel.addNewStory(cap, loc, img, aud, mentions)
                            },
                            onAddStoryFull = { cap, loc, img, aud, mentions, filter, drawing, stickers, mentionsData ->
                                megaViewModel.updateStoryPrivacy(option = aud)
                                megaViewModel.addNewStory(cap, loc, img, aud, mentions, filter, drawing, stickers, mentionsData)
                            },
                            onOpenCreateStoryScreen = openAddStoryFlow,
                            onCreateChatOrGroup = { n, h, isGroup, photoUri, groupAbout ->
                                megaViewModel.createNewChatOrGroup(n, h, isGroup, photoUri, groupAbout)
                            },
                            onAcceptRequest = { megaViewModel.acceptMessageRequest(it) },
                            onDeclineRequest = { megaViewModel.declineOrDeleteChat(it) },
                            onToggleDataSaver = { megaViewModel.toggleDataSaver() },
                            onMarkAllRead = { megaViewModel.markAllRead() },
                            onOpenReminders = {
                                navController.navigate(MegaNavRoutes.ROUTE_REMINDERS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenOrbitChooser = {
                                showOrbitChooserSheet = true
                            },
                            onSetChatLockPin = { chatId, pin, q, a -> megaViewModel.setChatLockPin(chatId, pin, q, a) },
                            onSubScreenFullScreenChanged = { isSubFullScreen ->
                                isSubScreenFullScreen = isSubFullScreen
                            },
                            onDeleteChat = { chatId ->
                                megaViewModel.declineOrDeleteChat(chatId)
                            },
                            onBlockPeep = { peepId ->
                                megaViewModel.blockChatUser(peepId)
                                megaViewModel.toggleAddPeepById(peepId, nextAdded = false)
                            },
                            onNavigateToPeeps = {
                                megaViewModel.selectTab(MegaBottomTab.PEEPS)
                                navController.navigate(MegaNavRoutes.ROUTE_PEEPS) {
                                    launchSingleTop = true
                                }
                            },
                            onTogglePinChat = { chatId ->
                                megaViewModel.togglePinChat(chatId)
                            },
                            onToggleMuteOfficial = {
                                megaViewModel.toggleOfficialMute()
                            },
                            userProfile = userProfile,
                            peeps = peeps,
                            followerIds = followerIds,
                            followsPairs = followsPairs,
                            chatDrafts = chatDrafts,
                            latestMessagesByChat = latestMessagesByChat,
                            latestMyMessagesByChat = latestMyMessagesByChat,
                            messageReactionsMap = messageReactionsMap,
                            userReactedMessageIds = userReactedMessageIds,
                            activeCall = activeCall,
                            callHistoryRecords = callHistoryRecords,
                            onStartCallFromHistory = { peerId, peerName, peerHandle, peerAvatar, isVideo ->
                                megaViewModel.startCallByPeerInfo(
                                    peerId = peerId,
                                    peerName = peerName,
                                    peerHandle = peerHandle,
                                    peerAvatar = peerAvatar,
                                    isVideo = isVideo
                                )
                            },
                            customFolders = customChatFolders,
                            chatFolderAssignments = chatFolderAssignments,
                            onAddCustomFolder = { folderName -> megaViewModel.addCustomChatFolder(folderName) },
                            onAssignChatToFolder = { chatId, folder -> megaViewModel.assignChatToFolder(chatId, folder) },
                            onAssignChatsToFolder = { chatIds, folder -> megaViewModel.assignChatsToFolder(chatIds, folder) },
                            onRemoveChatFromFolders = { chatId -> megaViewModel.removeChatFromFolders(chatId) },
                            totalWarningsCount = totalWarningsCount,
                            unreadWarningsCount = unreadWarningsCount,
                            onOpenWarnings = {
                                navController.navigate(MegaNavRoutes.ROUTE_USER_WARNINGS) {
                                    launchSingleTop = true
                                }
                            },
                            chatLockRows = chatLockRows,
                            chatLockSettings = chatLockSettings,
                            chatDeletions = chatDeletions,
                            sessionUnlockedPeerIds = sessionUnlockedPeerIds,
                            isHiddenChatsRevealed = isHiddenChatsRevealed,
                            isDecoyChatsRevealed = isDecoyChatsRevealed,
                            pendingScheduledChatIds = pendingScheduledChatIds,
                            onSaveMasterPin = { pin, onDone -> megaViewModel.saveMasterChatLockPin(pin, onDone) },
                            onLockChatPeer = { peerId, isHidden -> megaViewModel.lockChatPeer(peerId, isHidden) },
                            onUnlockChatPeer = { peerId -> megaViewModel.unlockChatPeer(peerId) },
                            onDeleteChatPersisted = { peerId, chatId -> megaViewModel.deleteChatPersistedForMe(peerId, chatId) },
                            onMarkPeerUnlocked = { peerId -> megaViewModel.markPeerUnlockedForSession(peerId) },
                            onRevealHiddenChats = { megaViewModel.revealHiddenChats() },
                            onRevealDecoyChats = { megaViewModel.revealDecoyChats() },
                            onHideRevealedChats = { megaViewModel.hideRevealedLockedChats() },
                            onRemoveAllChatLocks = { megaViewModel.removeAllChatLocksAndCodes() },
                            mutedChats = mutedChats,
                            onMuteChatPeer = { peerId, peerName, mutedUntilIso ->
                                megaViewModel.muteChatPeer(peerId, peerName, mutedUntilIso)
                            },
                            onUnmuteChatPeer = { peerId, peerName ->
                                megaViewModel.unmuteChatPeer(peerId, peerName)
                            },
                            chatDisappearingRows = chatDisappearingRows,
                            onOpenBackupProgress = {
                                navController.navigate(MegaNavRoutes.ROUTE_BACKUP_PROGRESS) {
                                    launchSingleTop = true
                                }
                            },
                            onRetryInterruptedBackup = {
                                megaViewModel.startManualBackupNow()
                                navController.navigate(MegaNavRoutes.ROUTE_BACKUP_PROGRESS) {
                                    launchSingleTop = true
                                }
                            },
                            onDismissInterruptedBackup = {
                                megaViewModel.dismissInterruptedBackupBanner()
                            },
                            onConfirmMobileDataBackup = { allow ->
                                megaViewModel.confirmMobileDataBackupAndRun(allow)
                            },
                            chatStreaksByPeer = chatStreaksByPeer,
                            mutedStreakPeerIds = mutedStreakPeerIds,
                            onToggleMuteStreak = { peerId, peerName, mute ->
                                megaViewModel.toggleMuteStreak(peerId, peerName, mute)
                            },
                            onClaimBadge = { badge ->
                                megaViewModel.claimUserBadge(badge) { ok ->
                                    megaViewModel.showToast(
                                        if (ok) "${badge.title} badge claimed!" else "Could not claim badge"
                                    )
                                }
                            },
                            onOpenStreakSettings = {
                                navController.navigate(MegaNavRoutes.ROUTE_NOTIFICATIONS_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            claimableBadgeForStreak = { maxDays ->
                                com.example.network.BadgesApi.resolveBadgeStates(userBadgesList, maxDays)
                                    .firstOrNull { it.status == com.example.network.BadgeStatus.CLAIMABLE }
                                    ?.item
                            },
                            ongoingPrivateOrbits = ongoingPrivateOrbits,
                            ongoingPrivateOrbitsByPeerId = ongoingPrivateOrbitsByPeerId,
                            hasSeenOrbitRingBubble = hasSeenOrbitRingBubble,
                            isAppForegrounded = isAppForegrounded,
                            isInsideOrbitRoom = isInsideOrbitRoom,
                            onMarkOrbitRingBubbleSeen = { orbitController.markOrbitRingBubbleSeen() },
                            onGoToOngoingOrbit = handleGoToOngoingOrbitEntries,
                            onDisposeCleanup = { megaViewModel.cancelChatRealtime() }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_HOME) {
                        renderUpdatesHome()
                    }

                    composable(MegaNavRoutes.ROUTE_CHATS) {
                        renderChatsHome()
                    }

                    composable("messages") {
                        renderChatsHome()
                    }

                    // Updates View
                    composable(MegaNavRoutes.ROUTE_UPDATES) {
                        LaunchedEffect(Unit) {
                            megaViewModel.evaluateMaintenanceOnEntry(allowBypassForOwnerLogin = false)
                            megaViewModel.fetchNotifications()
                            megaViewModel.subscribeNotifications()
                            if (pendingRestorePostId.isNullOrBlank()) {
                                megaViewModel.refreshUpdatesOnReturn()
                            }
                        }
                        renderUpdatesHome()
                    }

                    // Search View (Supabase Registered Accounts + MegaChat Go Posts 3-column grid + Post Detail with Comments)
                    composable(MegaNavRoutes.ROUTE_SEARCH) {
                        val initialSearchQuery by megaViewModel.searchQuery.collectAsStateWithLifecycle()
                        LaunchedEffect(userProfile.id, orbitConnectedUserIds) {
                            orbitController.loadLiveOpenOrbits(orbitConnectedUserIds)
                        }
                        MegaSearchScreen(
                            initialSearchQuery = initialSearchQuery,
                            peeps = peeps,
                            searchResults = searchResults,
                            onSearchQueryChange = { q ->
                                megaViewModel.setSearchQuery(q)
                                megaViewModel.searchUsers(q)
                            },
                            savedAccounts = savedAccounts,
                            posts = updatePosts,
                            userProfile = userProfile,
                            postComments = postComments,
                            activeLiveStreams = activeLiveStreams,
                            liveOpenOrbits = liveOpenOrbits,
                            isDataSaverEnabled = userProfile.isDataSaverEnabled,
                            onJoinLiveOrbit = { item -> joinLiveOpenOrbitItem(item) },
                            deletedAccountIds = deletedAccountIds,
                            followsPairs = followsPairs,
                            channels = channels,
                            onWaveClick = { wave ->
                                megaViewModel.openWaveRoom(wave.id)
                                megaViewModel.selectTab(MegaBottomTab.WAVES)
                                navController.navigate(MegaNavRoutes.ROUTE_CHANNELS) {
                                    launchSingleTop = true
                                }
                            },
                            onWatchLive = { megaViewModel.joinLiveStream(it) },
                            onSyncSupabase = { megaViewModel.syncSupabaseSearchData() },
                            onAccountClick = { peep ->
                                val isSelf = peep.handle.equals(userProfile.handle, ignoreCase = true)
                                if (isSelf) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navController.navigate(MegaNavRoutes.peepProfileRoute(peep.id)) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onToggleLikePost = { megaViewModel.toggleLikePost(it) },
                            onAddCommentToPost = { post, commentText ->
                                megaViewModel.addCommentToPost(post, commentText)
                            },
                            onSharePostToChat = { preview ->
                                megaViewModel.sendMessage(
                                    chatId = "chat_gaborone_devs",
                                    text = preview
                                )
                                megaViewModel.showToast("Shared post to Gaborone Devs Hub 🇧🇼")
                            },
                            onDeletePost = { postId -> megaViewModel.deleteUpdatePost(postId) },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_UPDATES)
                                }
                            }
                        )
                    }

                    // Waves View
                    composable(MegaNavRoutes.ROUTE_CHANNELS) {
                        WavesScreen(
                            viewModel = megaViewModel,
                            channels = channels,
                            userProfile = userProfile,
                            searchQuery = channelSearchQuery,
                            isRefreshing = MegaBottomTab.WAVES in refreshingTabs,
                            isDarkMode = userProfile.isDarkMode,
                            onRefresh = { megaViewModel.triggerTabRefresh(MegaBottomTab.WAVES) },
                            onSearchQueryChange = { megaViewModel.setChannelSearchQuery(it) },
                            onToggleSubscribe = { megaViewModel.toggleChannelSubscription(it) },
                            onCreateChannel = { n, c, d, id -> megaViewModel.createChannel(n, c, d, "", id) },
                            onCreateChannelWithImage = { n, c, d, img, id -> megaViewModel.createChannel(n, c, d, img, id) },
                            onDeleteChannel = { wave, reason -> megaViewModel.deleteChannel(wave, reason) },
                            onOpenChat = navigateToChatRoom,
                            onSubScreenFullScreenChanged = { isSubFullScreen ->
                                isSubScreenFullScreen = isSubFullScreen
                            },
                            onOpenNotificationsScreen = {
                                megaViewModel.markAllActivityNotificationsRead()
                                showGlobalNotificationsScreen = true
                            }
                        )
                    }

                    // Photo Viewer View
                    composable("photo_viewer/{postId}/{mediaIndex}") { backStackEntry ->
                        val rawPostId = backStackEntry.arguments?.getString("postId") ?: ""
                        val postId = UpdatePostEntity.normalizeOriginalPostId(rawPostId)
                        val mediaIndex = backStackEntry.arguments?.getString("mediaIndex")?.toIntOrNull() ?: 0
                        PhotoViewerScreen(
                            postId = postId,
                            mediaIndex = mediaIndex,
                            navController = navController,
                            megaViewModel = megaViewModel
                        )
                    }

                    // Post Detail View
                    composable("post_detail/{postId}") { backStackEntry ->
                        val rawPostId = backStackEntry.arguments?.getString("postId") ?: ""
                        val postId = UpdatePostEntity.normalizeOriginalPostId(rawPostId)
                        PostDetailScreen(
                            postId = postId,
                            navController = navController,
                            megaViewModel = megaViewModel
                        )
                    }

                    // Post Detail View
                    composable("post/{postId}") { backStackEntry ->
                        val postId = backStackEntry.arguments?.getString("postId") ?: ""
                        val post by megaViewModel.selectedPost.collectAsStateWithLifecycle()
                        val selectedProfile by megaViewModel.selectedProfile.collectAsStateWithLifecycle()
                        val postComments by megaViewModel.postComments.collectAsStateWithLifecycle()
                        val likedPostIds by megaViewModel.likedPostIds.collectAsStateWithLifecycle()
                        val postLikesCounts by megaViewModel.postLikesCounts.collectAsStateWithLifecycle()

                        val matchedFromList = updatePosts.firstOrNull { it.id == postId || it.shareLinkId == postId }

                        val entity: UpdatePostEntity? = if (matchedFromList != null) {
                            matchedFromList.copy(
                                isLiked = matchedFromList.isLiked || (matchedFromList.id in likedPostIds),
                                likesCount = postLikesCounts[matchedFromList.id] ?: matchedFromList.likesCount
                            )
                        } else if (post != null) {
                            val ownerId = post!!.user_id ?: post!!.author_id ?: ""
                            val selProf = selectedProfile
                            val matchingPeep = peeps.firstOrNull {
                                it.id == ownerId ||
                                (selProf != null && selProf.username != null && it.handle.removePrefix("@").equals(selProf.username!!.removePrefix("@"), ignoreCase = true))
                            }
                            val realAuthorName: String = when {
                                selProf != null && !selProf.full_name.isNullOrBlank() -> selProf.full_name!!
                                selProf != null && !selProf.username.isNullOrBlank() -> selProf.username!!
                                matchingPeep != null && matchingPeep.name.isNotBlank() -> matchingPeep.name
                                ownerId == userProfile.id -> userProfile.fullName.ifBlank { userProfile.name }
                                else -> "User"
                            }
                            val realAuthorHandle: String = when {
                                selProf != null && !selProf.username.isNullOrBlank() -> {
                                    val h = selProf.username!!
                                    if (h.startsWith("@")) h else "@$h"
                                }
                                matchingPeep != null && matchingPeep.handle.isNotBlank() -> matchingPeep.handle
                                ownerId == userProfile.id -> userProfile.handle
                                else -> "@user"
                            }
                            val realAvatarUrl = selProf?.avatar_url
                                ?: matchingPeep?.avatarResName
                                ?: (if (ownerId == userProfile.id) userProfile.avatarResName else "")
                            val isVerified = selProf?.is_verified ?: matchingPeep?.isVerified ?: false

                            val postMediaUrls = post!!.allMedia()
                            UpdatePostEntity(
                                id = post!!.id,
                                authorName = realAuthorName,
                                authorHandle = realAuthorHandle,
                                authorAvatarResName = realAvatarUrl,
                                location = "",
                                timeAgo = "Just now",
                                contentText = post!!.content ?: "",
                                imageResName = postMediaUrls.joinToString(",") { it.url },
                                mediaUrl = postMediaUrls.firstOrNull()?.url,
                                mediaType = post!!.media_type ?: "NONE",
                                duration = post!!.duration ?: 0,
                                likesCount = postLikesCounts[post!!.id] ?: post!!.likes_count,
                                commentsCount = post!!.comments_count,
                                isLiked = post!!.id in likedPostIds,
                                isVerified = isVerified,
                                shareLinkId = post!!.share_link_id
                            )
                        } else null

                        val postAuthorIdForDeleteCheck = (matchedFromList?.adminId
                            ?: post?.user_id
                            ?: post?.author_id
                            ?: "")
                            .removePrefix("peep_")
                            .trim()
                        LaunchedEffect(deletedAccountIds, postAuthorIdForDeleteCheck) {
                            if (postAuthorIdForDeleteCheck.isNotBlank() &&
                                (postAuthorIdForDeleteCheck in deletedAccountIds || "peep_$postAuthorIdForDeleteCheck" in deletedAccountIds)
                            ) {
                                android.widget.Toast.makeText(context, "This account is no longer available", android.widget.Toast.LENGTH_SHORT).show()
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_UPDATES)
                                }
                            }
                        }

                        if (entity != null) {
                            val currentComments = postComments[entity.id] ?: emptyList()
                            LaunchedEffect(entity.id) {
                                megaViewModel.fetchLikesForPost(entity.id)
                                megaViewModel.fetchCommentsForPost(entity.id)
                            }
                            val shouldAutoFocusComment = !pendingCommentFocusPostId.isNullOrBlank() &&
                                (pendingCommentFocusPostId == entity.id || pendingCommentFocusPostId == entity.effectiveOriginalId() || pendingCommentFocusPostId == postId)
                            MegaPostDetailScreen(
                                post = entity,
                                peeps = peeps,
                                userProfile = userProfile,
                                comments = currentComments,
                                megaViewModel = megaViewModel,
                                autoFocusCommentInput = shouldAutoFocusComment,
                                onAutoFocusConsumed = { megaViewModel.consumeCommentFocusForPost(entity.id) },
                                onToggleLike = { megaViewModel.toggleLikePost(entity) },
                                onAddComment = { megaViewModel.addCommentToPost(entity, it) },
                                onEditComment = { commentId, newText -> megaViewModel.editCommentOnPost(entity.id, commentId, newText) },
                                onDeleteComment = { commentId -> megaViewModel.deleteCommentOnPost(entity, commentId) },
                                onToggleLikeComment = { commentId -> megaViewModel.toggleLikeCommentOnPost(entity.id, commentId) },
                                onSharePost = {
                                    coroutineScope.launch {
                                        val shareUrl = megaViewModel.ensurePostShareUrl(entity)
                                        megaViewModel.sendMessage(
                                            chatId = "chat_gaborone_devs",
                                            text = "Check out this post: $shareUrl"
                                        )
                                        megaViewModel.showToast("Shared post to Gaborone Devs Hub 🇧🇼")
                                    }
                                },
                                onOpenAuthorProfile = { peep ->
                                    val isSelf = peep.id == "self_user" || peep.handle.removePrefix("@").equals(userProfile.handle.removePrefix("@"), ignoreCase = true)
                                    if (isSelf) {
                                        megaViewModel.selectTab(MegaBottomTab.PROFILE)
                                        navController.navigate(MegaNavRoutes.ROUTE_PROFILE) { launchSingleTop = true }
                                    } else {
                                        navController.navigate(MegaNavRoutes.peepProfileRoute(peep.id)) { launchSingleTop = true }
                                    }
                                },
                                onDeletePost = {
                                    megaViewModel.deleteUpdatePost(entity.id)
                                    if (!navController.popBackStack()) {
                                        navController.navigate(MegaNavRoutes.ROUTE_UPDATES)
                                    }
                                },
                                onBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(MegaNavRoutes.ROUTE_UPDATES)
                                    }
                                }
                            )
                        }
                    }

                    // Peeps View
                    composable(MegaNavRoutes.ROUTE_PEEPS) {
                        LaunchedEffect(userProfile.id) {
                            megaViewModel.refreshPeepsFromSupabase(force = true)
                            megaViewModel.refreshFollowsAndPeepsCounts()
                        }
                        PeepsScreen(
                            peeps = peeps,
                            stories = stories,
                            userProfile = userProfile,
                            searchQuery = peepSearchQuery,
                            isRefreshing = MegaBottomTab.PEEPS in refreshingTabs,
                            onRefresh = {
                                megaViewModel.refreshFollowsAndPeepsCounts()
                                megaViewModel.triggerTabRefresh(MegaBottomTab.PEEPS)
                            },
                            onSearchQueryChange = { megaViewModel.setPeepSearchQuery(it) },
                            onToggleAddPeep = { megaViewModel.toggleAddPeep(it) },
                            onAddCustomPeep = { n, h, c, b -> megaViewModel.addNewPeepCustom(n, h, c, b) },
                            onMessagePeep = { peepToMessage ->
                                val chatId = megaViewModel.resolveExistingChatIdForPeep(peepToMessage)
                                navigateToChatRoom(chatId)
                            },
                            onPeepClick = { peep ->
                                val isSelf = peep.handle.removePrefix("@").equals(userProfile.handle.removePrefix("@"), ignoreCase = true) ||
                                             peep.name.equals(userProfile.fullName.ifBlank { userProfile.name }, ignoreCase = true)
                                if (isSelf) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                                        launchSingleTop = true
                                    }

                                } else {
                                    navController.navigate(MegaNavRoutes.peepProfileRoute(peep.id)) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onStoryClick = { megaViewModel.openStory(it) },
                            onAddStory = { cap, loc -> megaViewModel.addNewStory(cap, loc) },
                            onOpenNotificationsScreen = {
                                megaViewModel.markAllActivityNotificationsRead()
                                showGlobalNotificationsScreen = true
                            },
                            followsPairs = followsPairs
                        )
                    }

                    // Peep Profile View (opened when user taps a peep on the Peeps screen: no Edit Profile button, no Settings icon, shows Follow/Unfollow + Message buttons)
                    composable(
                        route = MegaNavRoutes.ROUTE_PEEP_PROFILE,
                        arguments = listOf(navArgument("peepId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val requestedPeepId = backStackEntry.arguments?.getString("peepId")
                        val currentContext = LocalContext.current
                        val cleanRequestedPeepId = requestedPeepId?.removePrefix("peep_")?.trim().orEmpty()
                        val cleanReqLookup = cleanRequestedPeepId
                        var remoteResolvedPeep by remember(requestedPeepId) { mutableStateOf<PeepEntity?>(null) }
                        var isTargetDeleted by remember(requestedPeepId, cleanRequestedPeepId) {
                            mutableStateOf(
                                cleanRequestedPeepId.isNotBlank() &&
                                    (cleanRequestedPeepId in deletedAccountIds || "peep_$cleanRequestedPeepId" in deletedAccountIds)
                            )
                        }
                        LaunchedEffect(deletedAccountIds, cleanRequestedPeepId) {
                            if (cleanRequestedPeepId.isNotBlank() &&
                                (cleanRequestedPeepId in deletedAccountIds || "peep_$cleanRequestedPeepId" in deletedAccountIds)
                            ) {
                                isTargetDeleted = true
                            }
                        }
                        val localMatchedPeep = peeps.find {
                            it.id == requestedPeepId ||
                                (cleanReqLookup.isNotBlank() && it.id.removePrefix("peep_").equals(cleanReqLookup, ignoreCase = true)) ||
                                (cleanReqLookup.isNotBlank() && it.handle.removePrefix("@").equals(cleanReqLookup, ignoreCase = true))
                        } ?: searchResults.find {
                            it.id == requestedPeepId ||
                                (cleanReqLookup.isNotBlank() && it.id.removePrefix("peep_").equals(cleanReqLookup, ignoreCase = true)) ||
                                (cleanReqLookup.isNotBlank() && it.handle.removePrefix("@").equals(cleanReqLookup, ignoreCase = true))
                        }
                        val targetPeep = localMatchedPeep ?: remoteResolvedPeep ?: PeepEntity(
                            id = cleanReqLookup.ifBlank { requestedPeepId.orEmpty() },
                            name = "User",
                            handle = if (cleanReqLookup.isNotBlank() && !cleanReqLookup.contains("-")) "@$cleanReqLookup" else "@user",
                            city = "",
                            roleBio = "",
                            avatarResName = "MC",
                            isOnline = false,
                            hasStory = false,
                            mutualCount = 0,
                            isAdded = false,
                            linkedChatId = ""
                        )

                        var followersCount by remember(requestedPeepId) {
                            val cached = requestedPeepId?.let { com.example.data.FollowCache.get(currentContext, it) }
                            mutableStateOf<Long?>(cached?.followers)
                        }
                        var followingCount by remember(requestedPeepId) {
                            val cached = requestedPeepId?.let { com.example.data.FollowCache.get(currentContext, it) }
                            mutableStateOf<Long?>(cached?.following)
                        }
                        
                        LaunchedEffect(requestedPeepId) {
                            if (cleanReqLookup.isNotBlank()) {
                                val row = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    if (com.example.network.SupabaseClient.isValidUuid(cleanReqLookup)) {
                                        com.example.network.SupabaseClient.fetchProfileById(cleanReqLookup, forceRefresh = true)
                                    } else {
                                        com.example.network.SupabaseClient.fetchProfileByUsernameIncludingDeleted(cleanReqLookup)
                                    }
                                }
                                if (row?.is_deleted == true) {
                                    megaViewModel.markAccountDeleted(row.id)
                                    isTargetDeleted = true
                                    return@LaunchedEffect
                                }
                                if (localMatchedPeep == null) {
                                    if (row != null && row.id.isNotBlank()) {
                                        val resolvedUsername = row.username?.trim()?.removePrefix("@").orEmpty()
                                        val resolvedName = (row.full_name ?: row.display_name).orEmpty().ifBlank { resolvedUsername.ifBlank { "User" } }
                                        remoteResolvedPeep = PeepEntity(
                                            id = row.id,
                                            name = resolvedName,
                                            handle = if (resolvedUsername.isNotBlank()) "@$resolvedUsername" else "@user",
                                            city = row.location.orEmpty(),
                                            roleBio = row.bio.orEmpty(),
                                            avatarResName = row.avatar_url.orEmpty(),
                                            isOnline = row.is_online,
                                            hasStory = false,
                                            mutualCount = 0,
                                            isAdded = false,
                                            linkedChatId = "",
                                            isVerified = com.example.ui.theme.MegaPremiumHelper.isPremium(row) || row.is_verified == true || row.verified == true,
                                            isOwner = row.is_owner == true,
                                            public_key = row.public_key.orEmpty(),
                                            lastSeenText = row.last_seen_text.orEmpty(),
                                            coverUrl = row.cover_url.orEmpty(),
                                            verifiedUntil = row.verified_until.orEmpty()
                                        )
                                    } else if (!isTargetDeleted) {
                                        android.widget.Toast.makeText(currentContext, "Profile not found", android.widget.Toast.LENGTH_SHORT).show()
                                        if (!navController.popBackStack()) {
                                            navController.navigate(MegaNavRoutes.ROUTE_PEEPS) {
                                                launchSingleTop = true
                                            }
                                        }
                                        return@LaunchedEffect
                                    }
                                }
                            }
                            if (!isTargetDeleted) {
                                requestedPeepId?.let { id ->
                                    com.example.data.FollowCache.get(currentContext, id)?.let { cached ->
                                        followersCount = cached.followers
                                        followingCount = cached.following
                                    }
                                    followersCount = megaViewModel.getFollowersCount(id)
                                    followingCount = megaViewModel.getFollowingCount(id)
                                }
                            }
                        }

                        if (isTargetDeleted) {
                            com.example.ui.screens.UnavailableAccountProfileScreen(
                                isDarkMode = userProfile.isDarkMode,
                                onBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(MegaNavRoutes.ROUTE_PEEPS) {
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            )
                            return@composable
                        }

                        ProfileScreen(
                            profile = userProfile,
                            posts = updatePosts,
                            reposts = repostsList,
                            allPeeps = peeps,
                            postComments = postComments,
                            isRefreshing = MegaBottomTab.PROFILE in refreshingTabs,
                            onRefresh = {
                                megaViewModel.refreshUserProfile()
                                megaViewModel.refreshSocialData()
                            },
                            onUpdateProfile = { _, _, _, _ -> },
                            viewedPeep = targetPeep,
                            onBackFromPeepProfile = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PEEPS)
                                }
                            },
                            onToggleFollowPeep = { peepToToggle ->
                                megaViewModel.toggleAddPeep(peepToToggle)
                                // Refresh counts after toggle
                                coroutineScope.launch {
                                    followersCount = megaViewModel.getFollowersCount(peepToToggle.id)
                                    followingCount = megaViewModel.getFollowingCount(peepToToggle.id)
                                }
                            },
                            onMessagePeep = { peepToMessage ->
                                val chatId = megaViewModel.resolveExistingChatIdForPeep(peepToMessage)
                                navigateToChatRoom(chatId)
                            },
                            onSelectPeep = { selectedPeep ->
                                navController.navigate(MegaNavRoutes.peepProfileRoute(selectedPeep.id)) {
                                    launchSingleTop = true
                                }
                            },
                            onToggleLikePost = { megaViewModel.toggleLikePost(it) },
                            onAddCommentToPost = { post, commentText ->
                                megaViewModel.addCommentToPost(post, commentText)
                            },
                            onEditCommentOnPost = { postId, commentId, newText ->
                                megaViewModel.editCommentOnPost(postId, commentId, newText)
                            },
                            onDeleteCommentOnPost = { post, commentId ->
                                megaViewModel.deleteCommentOnPost(post, commentId)
                            },
                            onDeletePost = { postId -> megaViewModel.deleteUpdatePost(postId) },
                            onOpenPostDetail = { postId ->
                                navController.navigate("post_detail/$postId") {
                                    launchSingleTop = true
                                }
                            },
                            onSubScreenFullScreenChanged = { isSubFullScreen ->
                                isSubScreenFullScreen = isSubFullScreen
                            },
                            followersCount = followersCount,
                            followingCount = followingCount,
                            followerIds = followerIds,
                            followsPairs = followsPairs,
                            stories = stories,
                            onStoryClick = { megaViewModel.openStory(it) },
                            activeLiveStreams = activeLiveStreams,
                            currentLiveStream = currentLiveStream,
                            liveCoverRoom = feedPreviewRoom,
                            liveCoverLiveId = feedPreviewLiveId,
                            liveCoverVideoTrack = feedPreviewVideoTrack,
                            onRequestLiveCoverPreview = { stream -> megaViewModel.requestLiveCoverPreview(stream) },
                            onJoinLiveStream = { stream -> megaViewModel.joinLiveStream(stream) },
                            onUploadCoverPhoto = { uri -> megaViewModel.uploadAndSaveCoverPhoto(context, uri) },
                            onRemoveCoverPhoto = { megaViewModel.removeCoverPhoto() },
                            onAddToStoryFromPost = { post -> megaViewModel.sharePostToStory(post) },
                            activelyBannedUserIds = activelyBannedUserIds,
                            bannedUntilByUserId = bannedUntilByUserId,
                            deletedAccountIds = deletedAccountIds
                        )
                    }

                    // DeepLink Profile View: profile/{username}
                    composable(
                        route = "profile/{username}",
                        arguments = listOf(navArgument("username") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val targetUsername = backStackEntry.arguments?.getString("username")
                            ?.trimStart('@')
                            ?.lowercase()
                            ?.trim()
                            .orEmpty()
                        val currentContext = LocalContext.current
                        var verifiedPeep by remember(targetUsername) { mutableStateOf<PeepEntity?>(null) }
                        var isResolvingProfile by remember(targetUsername) { mutableStateOf(true) }

                        LaunchedEffect(targetUsername) {
                            isResolvingProfile = true
                            val resolved = megaViewModel.resolveVerifiedPeepByHandle(targetUsername, includeDeleted = true)
                            verifiedPeep = resolved
                            isResolvingProfile = false
                            if (resolved == null) {
                                megaViewModel.showToast("No profile found related to that qr code")
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PEEPS) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        }

                        val targetPeep = verifiedPeep
                        if (isResolvingProfile && targetPeep == null) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(color = com.example.ui.theme.DeepPurplePrimary)
                            }
                            return@composable
                        }
                        if (targetPeep == null) {
                            return@composable
                        }

                        val cleanTargetPeepId = targetPeep.id.removePrefix("peep_").trim()
                        val isTargetDeleted = cleanTargetPeepId.isNotBlank() &&
                            (cleanTargetPeepId in deletedAccountIds || "peep_$cleanTargetPeepId" in deletedAccountIds)
                        if (isTargetDeleted) {
                            com.example.ui.screens.UnavailableAccountProfileScreen(
                                isDarkMode = userProfile.isDarkMode,
                                onBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(MegaNavRoutes.ROUTE_PEEPS) {
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            )
                            return@composable
                        }

                        var followersCount by remember(targetUsername, targetPeep.id) {
                            val cached = com.example.data.FollowCache.get(currentContext, targetPeep.id)
                            mutableStateOf<Long?>(cached?.followers)
                        }
                        var followingCount by remember(targetUsername, targetPeep.id) {
                            val cached = com.example.data.FollowCache.get(currentContext, targetPeep.id)
                            mutableStateOf<Long?>(cached?.following)
                        }

                        LaunchedEffect(targetPeep.id) {
                            followersCount = megaViewModel.getFollowersCount(targetPeep.id)
                            followingCount = megaViewModel.getFollowingCount(targetPeep.id)
                        }

                        ProfileScreen(
                            profile = userProfile,
                            posts = updatePosts,
                            reposts = repostsList,
                            allPeeps = peeps,
                            postComments = postComments,
                            isRefreshing = false,
                            onRefresh = {},
                            onUpdateProfile = { _, _, _, _ -> },
                            viewedPeep = targetPeep,
                            activelyBannedUserIds = activelyBannedUserIds,
                            bannedUntilByUserId = bannedUntilByUserId,
                            deletedAccountIds = deletedAccountIds,
                            onBackFromPeepProfile = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PEEPS)
                                }
                            },
                            onToggleFollowPeep = { peepToToggle ->
                                megaViewModel.toggleAddPeep(peepToToggle)
                                coroutineScope.launch {
                                    followersCount = megaViewModel.getFollowersCount(peepToToggle.id)
                                    followingCount = megaViewModel.getFollowingCount(peepToToggle.id)
                                }
                            },
                            onMessagePeep = { peepToMessage ->
                                val chatId = megaViewModel.resolveExistingChatIdForPeep(peepToMessage)
                                navigateToChatRoom(chatId)
                            },
                            onSelectPeep = { selectedPeep ->
                                navController.navigate("profile/${selectedPeep.handle.removePrefix("@")}") {
                                    launchSingleTop = true
                                }
                            },
                            onToggleLikePost = { megaViewModel.toggleLikePost(it) },
                            onAddCommentToPost = { post, commentText ->
                                megaViewModel.addCommentToPost(post, commentText)
                            },
                            onDeletePost = { postId -> megaViewModel.deleteUpdatePost(postId) },
                            onOpenPostDetail = { postId ->
                                navController.navigate("post_detail/$postId") {
                                    launchSingleTop = true
                                }
                            },
                            onSubScreenFullScreenChanged = { isSubFullScreen ->
                                isSubScreenFullScreen = isSubFullScreen
                            },
                            followersCount = followersCount,
                            followingCount = followingCount,
                            followerIds = followerIds,
                            followsPairs = followsPairs,
                            stories = stories,
                            onStoryClick = { megaViewModel.openStory(it) },
                            activeLiveStreams = activeLiveStreams,
                            currentLiveStream = currentLiveStream,
                            liveCoverRoom = feedPreviewRoom,
                            liveCoverLiveId = feedPreviewLiveId,
                            liveCoverVideoTrack = feedPreviewVideoTrack,
                            onRequestLiveCoverPreview = { stream -> megaViewModel.requestLiveCoverPreview(stream) },
                            onJoinLiveStream = { stream -> megaViewModel.joinLiveStream(stream) },
                            onUploadCoverPhoto = { uri -> megaViewModel.uploadAndSaveCoverPhoto(context, uri) },
                            onRemoveCoverPhoto = { megaViewModel.removeCoverPhoto() },
                            onAddToStoryFromPost = { post -> megaViewModel.sharePostToStory(post) }
                        )
                    }

                    // Profile View
                    composable(MegaNavRoutes.ROUTE_PROFILE) {
                        val currentContext = LocalContext.current
                        val effectiveUserId = userProfile.id.ifBlank { userProfile.handle }
                        var followersCount by remember(effectiveUserId) {
                            val cached = com.example.data.FollowCache.get(currentContext, effectiveUserId)
                            mutableStateOf<Long?>(cached?.followers)
                        }
                        var followingCount by remember(effectiveUserId) {
                            val cached = com.example.data.FollowCache.get(currentContext, effectiveUserId)
                            mutableStateOf<Long?>(cached?.following)
                        }
                        
                        LaunchedEffect(effectiveUserId) {
                            if (effectiveUserId.isNotBlank()) {
                                com.example.data.FollowCache.get(currentContext, effectiveUserId)?.let { cached ->
                                    followersCount = cached.followers
                                    followingCount = cached.following
                                }
                                followersCount = megaViewModel.getFollowersCount(effectiveUserId)
                                followingCount = megaViewModel.getFollowingCount(effectiveUserId)
                            }
                            if (userProfile.isOwner) {
                                megaViewModel.refreshUnseenImpersonationReportsCount()
                            }
                        }

                        ProfileScreen(
                            profile = userProfile,
                            posts = updatePosts,
                            reposts = repostsList,
                            allPeeps = peeps,
                            postComments = postComments,
                            stories = stories,
                            onStoryClick = { megaViewModel.openStory(it) },
                            isRefreshing = MegaBottomTab.PROFILE in refreshingTabs,
                            onRefresh = { megaViewModel.triggerTabRefresh(MegaBottomTab.PROFILE) },
                            onUpdateProfile = { n, h, c, b -> megaViewModel.updateProfile(n, h, c, b) },
                            onRefreshOrEnsureProfileQr = { megaViewModel.refreshOrEnsureProfileQr() },
                            onOpenEditProfileScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_EDIT_PROFILE) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenSettingsScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            showSettingsRedDot = userProfile.isOwner && unseenImpersonationReportsCount > 0,
                            onToggleDarkMode = { megaViewModel.toggleDarkMode() },
                            onToggleDataSaver = { megaViewModel.toggleDataSaver() },
                            onOpenAuthScreen = navigateToAuth,
                            onToggleFollowPeep = { peepToToggle ->
                                megaViewModel.toggleAddPeep(peepToToggle)
                            },
                            onMessagePeep = { peepToMessage ->
                                val chatId = megaViewModel.resolveExistingChatIdForPeep(peepToMessage)
                                navigateToChatRoom(chatId)
                            },
                            onSelectPeep = { selectedPeep ->
                                navController.navigate(MegaNavRoutes.peepProfileRoute(selectedPeep.id)) {
                                    launchSingleTop = true
                                }
                            },
                            onToggleLikePost = { megaViewModel.toggleLikePost(it) },
                            onAddCommentToPost = { post, commentText ->
                                megaViewModel.addCommentToPost(post, commentText)
                            },
                            onDeletePost = { postId -> megaViewModel.deleteUpdatePost(postId) },
                            onCreatePostFull = { content, location, includePhoto, imageResOrUri, _ ->
                                if (imageResOrUri.isNotBlank() && (imageResOrUri.contains("content://") || imageResOrUri.contains("file://"))) {
                                    val uris = imageResOrUri.split(",").map { it.trim() }.filter { it.isNotBlank() }.map { s: String -> Uri.parse(s) }
                                    megaViewModel.createPostMulti(context, content, uris)
                                } else {
                                    megaViewModel.createUpdatePost(
                                        content = content,
                                        location = location,
                                        includePhoto = includePhoto,
                                        customImageResOrUri = imageResOrUri
                                    )
                                }
                            },
                            onPublishCreatePost = { caption, mediaItems, onProgress ->
                                megaViewModel.publishCreatePost(context, caption, mediaItems, onProgress)
                            },
                            onStartPublishCreatePost = { caption, mediaItems ->
                                megaViewModel.startPublishCreatePost(context, caption, mediaItems)
                                navigateToUpdatesWithoutRefresh()
                            },
                            onNavigateToUpdates = {
                                navigateToUpdatesWithoutRefresh()
                            },
                            onOpenCreateStoryScreen = openAddStoryFlow,
                            onAddStoryWithImage = { caption, location, imageResOrUri, audience, mentions ->
                                megaViewModel.addNewStory(
                                    caption = caption,
                                    location = location,
                                    customImageResOrUri = imageResOrUri,
                                    audience = audience,
                                    mentionedPeepIds = mentions
                                )
                            },
                            onAddStoryFull = { caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData ->
                                megaViewModel.updateStoryPrivacy(option = audience)
                                megaViewModel.addNewStory(
                                    caption = caption,
                                    location = location,
                                    customImageResOrUri = imageResOrUri,
                                    audience = audience,
                                    mentionedPeepIds = mentions,
                                    filterName = filter,
                                    drawingData = drawing,
                                    stickersData = stickers,
                                    mentionsData = mentionsData
                                )
                            },
                            onClaimDailyLogin = { megaViewModel.claimDailyLoginMegaCoins() },
                            onInviteFriendReward = { friendLabel -> megaViewModel.rewardInviteFriendMegaCoins(friendLabel) },
                            onReceiveReactionReward = { megaViewModel.rewardPostReactionMegaCoins() },
                            onPurchaseOrEquipTheme = { theme -> megaViewModel.purchaseOrEquipProfileTheme(theme) },
                            onBoostStory24h = { megaViewModel.boostStoryVisibility24h() },
                            onPurchaseVerifiedBadge = { megaViewModel.purchaseVerifiedBadge() },
                            onOpenPostDetail = { postId ->
                                navController.navigate("post_detail/$postId") {
                                    launchSingleTop = true
                                }
                            },
                            onSubScreenFullScreenChanged = { isSubFullScreen ->
                                isSubScreenFullScreen = isSubFullScreen
                            },
                            followersCount = followersCount,
                            followingCount = followingCount,
                            followerIds = followerIds,
                            followsPairs = followsPairs,
                            activeLiveStreams = activeLiveStreams,
                            currentLiveStream = currentLiveStream,
                            liveCoverRoom = feedPreviewRoom,
                            liveCoverLiveId = feedPreviewLiveId,
                            liveCoverVideoTrack = feedPreviewVideoTrack,
                            onRequestLiveCoverPreview = { stream -> megaViewModel.requestLiveCoverPreview(stream) },
                            onJoinLiveStream = { stream -> megaViewModel.joinLiveStream(stream) },
                            onUploadCoverPhoto = { uri -> megaViewModel.uploadAndSaveCoverPhoto(context, uri) },
                            onRemoveCoverPhoto = { megaViewModel.removeCoverPhoto() },
                            onAddToStoryFromPost = { post -> megaViewModel.sharePostToStory(post) },
                            onOpenGetVerifiedScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS) {
                                    launchSingleTop = true
                                }
                            },
                            activeStreaksCount = activeStreaksCount,
                            longestCurrentStreak = longestCurrentStreak,
                            bestStreakDays = bestStreakDays,
                            claimableBadgesCount = claimableBadgesCount,
                            onOpenMyStreaks = {
                                navController.navigate(MegaNavRoutes.ROUTE_MY_STREAKS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenBadges = {
                                navController.navigate(MegaNavRoutes.ROUTE_BADGES) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    // Edit Profile View (Lyno Platforms CEO Tebogo Seroke premium Edit Profile screen)
                    composable(MegaNavRoutes.ROUTE_EDIT_PROFILE) {
                        EditProfileScreen(
                            profile = userProfile,
                            onSaveProfile = { name, handle, city, bio, email, isPrivate, avatarUri ->
                                megaViewModel.updateProfile(
                                    name = name,
                                    handle = handle,
                                    city = city,
                                    bio = bio,
                                    email = email,
                                    isPrivateAccount = isPrivate,
                                    customAvatarUri = avatarUri
                                )
                            },
                            onSaveMegaVibe = { vibe ->
                                megaViewModel.updateMegaVibe(vibe)
                            },
                            onChangePassword = {
                                navController.navigate(MegaNavRoutes.ROUTE_CHANGE_PASSWORD) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PROFILE)
                                }
                            }
                        )
                    }

                    // Settings View
                    composable(MegaNavRoutes.ROUTE_SETTINGS) {
                        LaunchedEffect(userProfile.id, userProfile.isOwner) {
                            if (userProfile.isOwner) {
                                megaViewModel.refreshUnseenImpersonationReportsCount()
                            }
                        }
                        var switchPasskeyTarget by remember {
                            mutableStateOf<com.example.data.SavedAccount?>(null)
                        }
                        switchPasskeyTarget?.let { targetAcc ->
                            com.example.ui.components.PasskeyAccountSignInDialog(
                                account = targetAcc,
                                onBiometricPassed = {
                                    switchPasskeyTarget = null
                                    megaViewModel.attemptQuickSignInFromSavedAccount(
                                        account = targetAcc,
                                        usedPasskeyUnlock = true,
                                        onSuccess = {},
                                        onNeedPassword = { _, _ ->
                                            megaViewModel.setShowAuthScreen(true)
                                            navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                },
                                onSubmitPassword = { pwd, onDone ->
                                    megaViewModel.signInSavedAccountWithPassword(
                                        context = context,
                                        account = targetAcc,
                                        password = pwd,
                                        onSuccess = {
                                            switchPasskeyTarget = null
                                            onDone(true, null)
                                        },
                                        onError = { errMsg ->
                                            onDone(false, errMsg)
                                        }
                                    )
                                },
                                onDismiss = { switchPasskeyTarget = null }
                            )
                        }
                        SettingsScreen(
                            profile = userProfile,
                            savedAccounts = savedAccounts,
                            onSwitchAccount = { account ->
                                val isPasskeyOn = com.example.security.SavedAccountCacheHelper
                                    .isPasskeyEnabledForAccount(context, account.id) || account.passkeyEnabled
                                if (isPasskeyOn && account.id != userProfile.id) {
                                    switchPasskeyTarget = account
                                } else {
                                    megaViewModel.attemptQuickSignInFromSavedAccount(
                                        account = account,
                                        usedPasskeyUnlock = false,
                                        onSuccess = {},
                                        onNeedPassword = { _, _ ->
                                            megaViewModel.setShowAuthScreen(true)
                                            navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                }
                            },
                            onVerifyPassword = { password ->
                                megaViewModel.verifyAccountPassword(password)
                            },
                            onPasskeyChanged = { enabled, fp, face ->
                                megaViewModel.setAccountPasskeyEnabled(
                                    userId = userProfile.id,
                                    enabled = enabled,
                                    fingerprint = fp,
                                    face = face
                                )
                            },
                            onRemovePasskeyDevice = {
                                megaViewModel.removePasskeyDeviceForAccount(userProfile.id)
                            },
                            onToggleDarkMode = { megaViewModel.toggleDarkMode() },
                            onToggleDataSaver = { megaViewModel.toggleDataSaver() },
                            onSelectChatBackground = { bgId -> megaViewModel.selectChatBackground(bgId) },
                            onOpenEditProfileScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_EDIT_PROFILE) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenAccountScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_ACCOUNT_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            onChangePassword = {
                                navController.navigate(MegaNavRoutes.ROUTE_CHANGE_PASSWORD) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenPrivacyScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_PRIVACY_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenChatsScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_CHATS_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenAppearanceScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_APPEARANCE) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenNotificationsScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_NOTIFICATIONS_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenStorageAndDataScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_STORAGE_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenLanguageScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_LANGUAGE_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            onSelectLanguage = { langCode ->
                                megaViewModel.setAppLanguage(langCode)
                            },
                            onOpenHelpScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_HELP_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenInviteFriendScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_INVITE_FRIEND) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenVerificationInsightScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_VERIFICATION_INSIGHT) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenGetVerifiedScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenProfile = { profileTarget ->
                                val clean = profileTarget.removePrefix("@").trim()
                                navController.navigate("profile/$clean") {
                                    launchSingleTop = true
                                }
                            },
                            onOpenOwnerInsightsScreen = {
                                if (userProfile.isOwner) {
                                    navController.navigate(MegaNavRoutes.ROUTE_OWNER_INSIGHTS) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            isOwnerToolsVisible = isOwnerToolsAllowed,
                            unseenImpersonationReportsCount = if (userProfile.isOwner) unseenImpersonationReportsCount else 0,
                            onOwnerReportsOpened = {
                                megaViewModel.markImpersonationReportsSeen()
                            },
                            onUserUnbanned = { unbannedUserId ->
                                maintScope.launch {
                                    megaViewModel.restoreUnbannedUserToPeeps(unbannedUserId)
                                }
                            },
                            onOpenAuthScreen = navigateToAuth,
                            launchGiftSettings = launchGiftSettings,
                            onLaunchGiftSettingsUpdated = { saved ->
                                megaViewModel.onLaunchGiftSettingsUpdated(saved)
                            },
                            officialProfile = officialProfile,
                            officialSettings = officialSettings,
                            officialAnnouncementsCount = officialAnnouncements.size,
                            onOfficialProfileUpdated = { updated ->
                                megaViewModel.onOfficialProfileUpdated(updated)
                            },
                            onOfficialSettingsUpdated = { updated ->
                                megaViewModel.onOfficialSettingsUpdated(updated)
                            },
                            onOpenOfficialChat = {
                                megaViewModel.markOfficialRead()
                                megaViewModel.refreshOfficialChannel(force = true)
                                navController.navigate(MegaNavRoutes.ROUTE_OFFICIAL_CHAT) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenOrbitSettings = {
                                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            onLogout = {
                                megaViewModel.logoutCurrentAccount(
                                    com.example.security.LogoutReason.MANUAL_THIS_DEVICE
                                )
                                navController.navigate(MegaNavRoutes.ROUTE_ACCOUNTS) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PROFILE)
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_OWNER_INSIGHTS) {
                        if (userProfile.isOwner) {
                            com.example.ui.screens.OwnerInsightsScreen(
                                ownerProfile = userProfile,
                                onOpenProfile = { profileTarget ->
                                    val clean = profileTarget.removePrefix("@").trim()
                                    if (clean.isBlank()) {
                                        megaViewModel.showToast("Profile not found")
                                    } else if (clean == userProfile.id) {
                                        navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                                            launchSingleTop = true
                                        }
                                    } else {
                                        navController.navigate(MegaNavRoutes.peepProfileRoute(clean)) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                    }
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) {
                                navController.popBackStack()
                            }
                        }
                    }

                    composable(MegaNavRoutes.ROUTE_OFFICIAL_CHAT) {
                        LaunchedEffect(Unit) {
                            megaViewModel.markOfficialRead()
                            megaViewModel.refreshOfficialChannel(force = true)
                        }
                        com.example.ui.screens.OfficialChatRoomScreen(
                            officialProfile = officialProfile,
                            officialSettings = officialSettings,
                            announcements = officialAnnouncements,
                            reactions = officialReactions,
                            viewCounts = officialViewCounts,
                            forwardCounts = officialForwardCounts,
                            currentUserId = userProfile.id,
                            isOwner = userProfile.isOwner,
                            isMuted = officialMuteState.muted,
                            isPinned = officialMuteState.pinned,
                            isDarkMode = userProfile.isDarkMode,
                            isDataSaverEnabled = userProfile.isDataSaverEnabled,
                            peeps = peeps,
                            normalChatsForForward = mainChats,
                            onToggleMute = { megaViewModel.toggleOfficialMute() },
                            onTogglePin = { megaViewModel.toggleOfficialPin() },
                            onProfileUpdated = { updated -> megaViewModel.onOfficialProfileUpdated(updated) },
                            onSettingsUpdated = { updated -> megaViewModel.onOfficialSettingsUpdated(updated) },
                            onSendAnnouncement = { body, mediaUri, mediaType, durationSec, onProgress ->
                                megaViewModel.sendOfficialAnnouncement(body, mediaUri, mediaType, durationSec, onProgress)
                            },
                            onSendAnnouncementBatch = { body, items, onProgress ->
                                megaViewModel.sendOfficialAnnouncementBatch(body, items, 0, onProgress)
                            },
                            onEditAnnouncement = { id, body, newMediaUri, mediaType, durationSec, onProgress ->
                                megaViewModel.editOfficialAnnouncement(id, body, newMediaUri, mediaType, durationSec, onProgress)
                            },
                            onDeleteAnnouncement = { announcement ->
                                megaViewModel.deleteOfficialAnnouncement(announcement)
                            },
                            onReactAnnouncement = { id, emoji ->
                                megaViewModel.reactOfficialAnnouncement(id, emoji)
                            },
                            onRecordView = { id ->
                                megaViewModel.recordOfficialView(id)
                            },
                            onRecordAction = { id, action, targetUserId ->
                                megaViewModel.recordOfficialAction(id, action, targetUserId)
                            },
                            onForwardToChat = { targetChatId, announcement ->
                                megaViewModel.forwardOfficialAnnouncementToChat(targetChatId, announcement)
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_CHATS) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_USER_WARNINGS) {
                        com.example.ui.screens.UserWarningsScreen(
                            currentUserId = userProfile.id,
                            onBack = {
                                megaViewModel.refreshUserWarningCounts()
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_CHATS)
                                }
                            },
                            onCountsChanged = {
                                megaViewModel.refreshUserWarningCounts()
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_APPEARANCE) {
                        val isCurrentPremium = remember(userProfile.verifiedUntil, userProfile.isOwner) {
                            com.example.ui.theme.MegaPremiumHelper.isPremium(
                                verifiedUntil = userProfile.verifiedUntil,
                                isOwner = userProfile.isOwner
                            )
                        }
                        val isLaunchGiftClaimed = remember(userProfile.launchGiftClaimedAt) {
                            com.example.ui.theme.MegaAppearanceCatalog.isLaunchGiftClaimed(userProfile.launchGiftClaimedAt)
                        }
                        val isOfficialAccount = remember(userProfile.handle) {
                            com.example.network.LaunchGiftApi.isOfficialMegaChatAccount(userProfile.handle)
                        }
                        LaunchedEffect(Unit) {
                            if (!isLaunchGiftClaimed && !isOfficialAccount) {
                                megaViewModel.refreshLaunchGiftSettings()
                            }
                        }
                        com.example.ui.screens.FullScreenPeepChatThemeScreen(
                            chatName = "Appearance",
                            currentThemeId = userProfile.chatTheme,
                            isDarkMode = userProfile.isDarkMode,
                            onClose = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            },
                            onSelectTheme = { chosenTheme ->
                                megaViewModel.saveAppearanceTheme(chosenTheme)
                            },
                            currentChatBubbleId = com.example.ui.theme.MegaAppearanceCatalog.resolveEffectivePickerChatBubbleId(
                                savedBubbleId = userProfile.chatBubble,
                                isPremium = isCurrentPremium,
                                isOwner = userProfile.isOwner,
                                isLaunchGiftClaimed = isLaunchGiftClaimed
                            ),
                            currentCommentBubbleId = com.example.ui.theme.MegaAppearanceCatalog.resolveEffectivePickerCommentBubbleId(
                                savedBubbleId = userProfile.commentBubble,
                                isPremium = isCurrentPremium,
                                isOwner = userProfile.isOwner,
                                isLaunchGiftClaimed = isLaunchGiftClaimed
                            ),
                            isPremium = isCurrentPremium,
                            isOwner = userProfile.isOwner,
                            launchGiftClaimed = isLaunchGiftClaimed,
                            launchGiftSettings = launchGiftSettings,
                            isOfficialAccount = isOfficialAccount,
                            onOpenLaunchGift = {
                                megaViewModel.openLaunchGiftScreen()
                            },
                            onSelectChatBubble = { bubbleId ->
                                megaViewModel.saveAppearanceChatBubble(bubbleId)
                            },
                            onSelectCommentBubble = { bubbleId ->
                                megaViewModel.saveAppearanceCommentBubble(bubbleId)
                            },
                            onOpenBenefits = {
                                navController.navigate(MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS) {
                                    launchSingleTop = true
                                }
                            },
                            onApplyAll = { chosenTheme, chosenChatBubble, chosenCommentBubble ->
                                megaViewModel.saveAppearance(
                                    themeId = chosenTheme,
                                    chatBubbleId = chosenChatBubble,
                                    commentBubbleId = chosenCommentBubble
                                )
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS) {
                        MegaChatPremiumBenefitsScreen(
                            onContinueToPay = {
                                navController.navigate(MegaNavRoutes.ROUTE_VERIFY_P39_PAYMENT) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PROFILE)
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_VERIFY_P39_PAYMENT) {
                        val p39State by megaViewModel.p39VerificationState.collectAsStateWithLifecycle()
                        VerifyWithP39PaymentScreen(
                            uiState = p39State,
                            onLoadPendingState = { megaViewModel.loadPendingP39VerificationState() },
                            onSavePhoneAndContinue = { rawPhone -> megaViewModel.saveMyZakaPhoneAndContinue(rawPhone) },
                            onEditPhone = { megaViewModel.editMyZakaPhone() },
                            onCheckPaymentNow = { megaViewModel.checkP39PaymentNow(userInitiated = true) },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS)
                                }
                            },
                            onVerifiedAutoReturn = {
                                navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                                    popUpTo(MegaNavRoutes.ROUTE_PROFILE) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_VERIFICATION_INSIGHT) {
                        LaunchedEffect(Unit) {
                            megaViewModel.checkAndEnforceVerificationExpiry()
                        }
                        VerificationInsightScreen(
                            profile = userProfile,
                            onOpenGetVerified = {
                                navController.navigate(MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            }
                        )
                    }

                    // Account Settings View (Login and security: Passkeys, Email address, Two-step verification, Delete Account)
                    composable(MegaNavRoutes.ROUTE_ACCOUNT_SETTINGS) {
                        AccountSettingsScreen(
                            profile = userProfile,
                            onOpenAuthScreen = navigateToAuth,
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            },
                            onVerifyPassword = { password ->
                                megaViewModel.verifyAccountPassword(password)
                            },
                            onDeleteAccount = { password ->
                                megaViewModel.deleteCurrentUserAccount(password)
                            },
                            onAccountDeleted = {
                                navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            onChangePassword = {
                                navController.navigate(MegaNavRoutes.ROUTE_CHANGE_PASSWORD) {
                                    launchSingleTop = true
                                }
                            },
                            onPasskeyChanged = { enabled, fp, face ->
                                megaViewModel.setAccountPasskeyEnabled(
                                    userId = userProfile.id,
                                    enabled = enabled,
                                    fingerprint = fp,
                                    face = face
                                )
                            },
                            onRemovePasskeyDevice = {
                                megaViewModel.removePasskeyDeviceForAccount(userProfile.id)
                            }
                        )
                    }

                    // Privacy Settings View (Ghost Mode, Chat lock, Profile picture, Story, Groups)
                    composable(MegaNavRoutes.ROUTE_PRIVACY_SETTINGS) {
                        PrivacySettingsScreen(
                            profile = userProfile,
                            chats = mainChats,
                            peeps = peeps,
                            onSetHideReadReceipts = { megaViewModel.setGhostMode(it) },
                            onSetGhostMode = { megaViewModel.setGhostMode(it) },
                            onSetChatLockPin = { chatId, pin -> megaViewModel.setChatLockPin(chatId, pin) },
                            onSetChatLockPinWithSecurity = { chatId, pin, question, answer ->
                                megaViewModel.setChatLockPin(chatId, pin, question, answer)
                            },
                            onRemoveChatLockPin = { chatId -> megaViewModel.removeChatLockPin(chatId) },
                            onUpdateProfilePicPrivacy = { opt, excluded ->
                                megaViewModel.updateProfilePicPrivacy(opt, excluded)
                            },
                            onUpdateStoryPrivacy = { sameAsProfilePic, opt, excluded ->
                                megaViewModel.updateStoryPrivacy(sameAsProfilePic, opt, excluded)
                            },
                            onUpdateGroupsPrivacy = { anyoneAdd, nonPeepsMsg ->
                                megaViewModel.updateGroupsPrivacy(anyoneAdd, nonPeepsMsg)
                            },
                            unhandledSecurityAlertsCount = unhandledSecurityAlertsCount,
                            onOpenSecurityAlerts = {
                                megaViewModel.setHighlightSecurityAlertId(null)
                                navController.navigate(MegaNavRoutes.ROUTE_SECURITY_ALERTS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenChatLockSettings = {
                                navController.navigate(MegaNavRoutes.ROUTE_CHAT_LOCK_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenPhoneRecovery = {
                                navController.navigate(MegaNavRoutes.ROUTE_PHONE_RECOVERY) {
                                    launchSingleTop = true
                                }
                            },
                            onSetShowStreaks = { enabled ->
                                megaViewModel.updateStreakBadgeProfileFlag("show_streaks", enabled)
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            }
                        )
                    }

                    // Chat Lock Settings Screen (NO bottom navigation bar)
                    composable(MegaNavRoutes.ROUTE_CHAT_LOCK_SETTINGS) {
                        com.example.ui.screens.ChatLockSettingsScreen(
                            settings = chatLockSettings,
                            lockedRows = chatLockRows,
                            allChats = mainChats,
                            userEmail = userProfile.email,
                            onSaveMasterPin = { pin -> megaViewModel.saveMasterChatLockPin(pin) },
                            onSaveSecretCode = { code -> megaViewModel.saveSecretCode(code) },
                            onSaveDecoyCode = { code -> megaViewModel.saveDecoyCode(code) },
                            onUpdateTimeoutSeconds = { secs -> megaViewModel.updateChatLockTimeoutSeconds(secs) },
                            onRemoveChatLockCompletely = { megaViewModel.removeAllChatLocksAndCodes() },
                            onOpenLockedChatInfo = { peerId ->
                                val matchChat = mainChats.firstOrNull {
                                    com.example.network.resolveChatLockPeerId(it.id, userProfile.id) == peerId || it.id == peerId
                                }
                                if (matchChat != null) {
                                    navController.navigate(MegaNavRoutes.chatRoomRoute(matchChat.id)) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PRIVACY_SETTINGS)
                                }
                            }
                        )
                    }

                    // Security Alerts Screen (NO bottom navigation bar)
                    composable(MegaNavRoutes.ROUTE_SECURITY_ALERTS) {
                        com.example.ui.screens.SecurityAlertsScreen(
                            alerts = securityAlerts,
                            sessions = deviceSessions,
                            currentDeviceId = currentDeviceId,
                            isRefreshing = securityAlertsRefreshing,
                            highlightAlertId = highlightSecurityAlertId,
                            onRefresh = { megaViewModel.refreshSecurityAlertsAndSessions() },
                            onSyncLocationAfterPermission = { granted ->
                                megaViewModel.syncCurrentDeviceLocationAfterPermissionResult(granted)
                            },
                            onBack = {
                                megaViewModel.setHighlightSecurityAlertId(null)
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PRIVACY_SETTINGS)
                                }
                            },
                            onOpenGuide = {
                                navController.navigate(MegaNavRoutes.ROUTE_SECURITY_GUIDE) {
                                    launchSingleTop = true
                                }
                            },
                            onChangePassword = {
                                navController.navigate(MegaNavRoutes.ROUTE_CHANGE_PASSWORD) {
                                    launchSingleTop = true
                                }
                            },
                            onTrustDevice = { sessionId, alertId, deviceId ->
                                megaViewModel.trustDeviceSession(sessionId, alertId, deviceId)
                            },
                            onLogoutDevice = { sessionId, alertId, deviceId, _, onDone ->
                                megaViewModel.revokeOtherDeviceSession(
                                    sessionId = sessionId,
                                    alertId = alertId,
                                    deviceId = deviceId,
                                    onSuccess = onDone
                                )
                            }
                        )
                    }

                    // Security Guide / MegaGuide Screen (NO bottom navigation bar)
                    composable(MegaNavRoutes.ROUTE_SECURITY_GUIDE) {
                        com.example.ui.screens.SecurityGuideScreen(
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SECURITY_ALERTS)
                                }
                            },
                            onViewSecurityAlerts = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SECURITY_ALERTS) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        )
                    }

                    // Change Password Screen (NO bottom navigation bar)
                    composable(MegaNavRoutes.ROUTE_CHANGE_PASSWORD) {
                        com.example.ui.screens.ChangePasswordScreen(
                            userEmail = userProfile.email,
                            userId = userProfile.id,
                            currentDeviceId = currentDeviceId,
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_EDIT_PROFILE)
                                }
                            },
                            onPasswordChanged = {
                                megaViewModel.onPasswordChangedClearSavedPasskeyAndCredential(userProfile.id)
                                megaViewModel.refreshSecurityAlertsAndSessions()
                            }
                        )
                    }

                    // Set New Password Deep-Link Screen (NO bottom navigation bar)
                    composable(MegaNavRoutes.ROUTE_SET_NEW_PASSWORD) {
                        com.example.ui.screens.SetNewPasswordScreen(
                            recoveryData = pendingPasswordResetLink,
                            onBackToLogin = {
                                megaViewModel.setPendingPasswordResetLink(null)
                                megaViewModel.logoutCurrentAccount(
                                    com.example.security.LogoutReason.MANUAL_THIS_DEVICE
                                )
                                megaViewModel.setShowAuthScreen(true)
                                navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    // Direct Story Privacy Audience Settings View (opened from Story 3-dots -> Audience)
                    composable(MegaNavRoutes.ROUTE_PRIVACY_SETTINGS_STORY) {
                        PrivacySettingsScreen(
                            profile = userProfile,
                            chats = mainChats,
                            peeps = peeps,
                            initialSubScreen = "STORY",
                            onSetHideReadReceipts = { megaViewModel.setGhostMode(it) },
                            onSetGhostMode = { megaViewModel.setGhostMode(it) },
                            onSetChatLockPin = { chatId, pin -> megaViewModel.setChatLockPin(chatId, pin) },
                            onSetChatLockPinWithSecurity = { chatId, pin, question, answer ->
                                megaViewModel.setChatLockPin(chatId, pin, question, answer)
                            },
                            onRemoveChatLockPin = { chatId -> megaViewModel.removeChatLockPin(chatId) },
                            onUpdateProfilePicPrivacy = { opt, excluded ->
                                megaViewModel.updateProfilePicPrivacy(opt, excluded)
                            },
                            onUpdateStoryPrivacy = { sameAsProfilePic, opt, excluded ->
                                megaViewModel.updateStoryPrivacy(sameAsProfilePic, opt, excluded)
                            },
                            onUpdateGroupsPrivacy = { anyoneAdd, nonPeepsMsg ->
                                megaViewModel.updateGroupsPrivacy(anyoneAdd, nonPeepsMsg)
                            },
                            unhandledSecurityAlertsCount = unhandledSecurityAlertsCount,
                            onOpenSecurityAlerts = {
                                navController.navigate(MegaNavRoutes.ROUTE_SECURITY_ALERTS) { launchSingleTop = true }
                            },
                            onOpenChatLockSettings = {
                                navController.navigate(MegaNavRoutes.ROUTE_CHAT_LOCK_SETTINGS) { launchSingleTop = true }
                            },
                            onOpenPhoneRecovery = {
                                navController.navigate(MegaNavRoutes.ROUTE_PHONE_RECOVERY) { launchSingleTop = true }
                            },
                            onSetShowStreaks = { enabled ->
                                megaViewModel.updateStreakBadgeProfileFlag("show_streaks", enabled)
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_UPDATES)
                                }
                            }
                        )
                    }

                    // Chats Settings View (Theme mode, Chat theme, Media visibility, Font size half-screen)
                    composable(MegaNavRoutes.ROUTE_CHATS_SETTINGS) {
                        ChatsSettingsScreen(
                            profile = userProfile,
                            peeps = peeps,
                            onSetDarkMode = { megaViewModel.setDarkMode(it) },
                            onToggleDarkMode = {},
                            onSelectChatBackground = { bgId -> megaViewModel.selectChatBackground(bgId) },
                            onSetPeepChatTheme = { chatId, uri, peepIdAlias ->
                                megaViewModel.setPeepChatTheme(chatId, uri, peepIdAlias)
                            },
                            onRemovePeepChatTheme = { chatId, peepIdAlias ->
                                megaViewModel.removePeepChatTheme(chatId, peepIdAlias)
                            },
                            onSetMediaVisibility = { visible -> megaViewModel.setMediaVisibility(visible) },
                            onSetChatFontSize = { fontSize -> megaViewModel.setChatFontSize(fontSize) },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            }
                        )
                    }

                    // Notifications Settings View (Full-screen Messages, Groups, and Story notifications with half-screen Vibrate sheet)
                    composable(MegaNavRoutes.ROUTE_NOTIFICATIONS_SETTINGS) {
                        NotificationsSettingsScreen(
                            profile = userProfile,
                            onUpdateMessagesNotifications = { prefs ->
                                megaViewModel.updateMessagesNotifications(prefs)
                            },
                            onUpdateGroupsNotifications = { prefs ->
                                megaViewModel.updateGroupsNotifications(prefs)
                            },
                            onUpdateStoryNotifications = { prefs ->
                                megaViewModel.updateStoryNotifications(prefs)
                            },
                            onResetNotificationSettings = {
                                megaViewModel.resetNotificationSettings()
                            },
                            mutedStreaksCount = mutedStreakPeerIds.size,
                            onToggleStreakReminders = { enabled ->
                                megaViewModel.updateStreakBadgeProfileFlag("streak_reminders", enabled)
                            },
                            onToggleBadgeNotifications = { enabled ->
                                megaViewModel.updateStreakBadgeProfileFlag("badge_notifications", enabled)
                            },
                            onOpenMutedStreaks = {
                                navController.navigate(MegaNavRoutes.ROUTE_MUTED_STREAKS) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            }
                        )
                    }

                    // Global Message Reminders Screen (NO bottom navigation bar)
                    composable(MegaNavRoutes.ROUTE_REMINDERS) {
                        val allReminders by megaViewModel.messageReminders.collectAsStateWithLifecycle()
                        val remindersRefreshing by megaViewModel.remindersRefreshing.collectAsStateWithLifecycle()
                        LaunchedEffect(userProfile.id) {
                            megaViewModel.loadAndSyncReminders()
                        }
                        com.example.ui.screens.MessageRemindersScreen(
                            reminders = allReminders,
                            isDarkMode = userProfile.isDarkMode,
                            peerFilterId = null,
                            peerFilterName = null,
                            isRefreshing = remindersRefreshing,
                            onRefresh = { megaViewModel.loadAndSyncReminders() },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_CHATS)
                                }
                            },
                            onOpenReminderMessage = { rem ->
                                openReminderTargetSafely(
                                    rem.peerId,
                                    rem.chatId,
                                    rem.peerName,
                                    rem.messageId,
                                    rem.isLockedChat || rem.isHiddenChat
                                )
                            },
                            onEditReminderTime = { rem, nextMs ->
                                megaViewModel.updateMessageReminderTime(rem, nextMs)
                            },
                            onMarkDone = { rem ->
                                megaViewModel.markReminderDone(rem)
                            },
                            onRemoveReminder = { rem ->
                                megaViewModel.removeMessageReminder(rem, showToastMsg = false)
                            },
                            onUndoRemove = { rem ->
                                megaViewModel.restoreMessageReminder(rem)
                            }
                        )
                    }

                    // ---- MegaChat Go ORBIT Destinations (NO bottom navigation bar) ----
                    composable(MegaNavRoutes.ROUTE_ORBIT_CREATE) {
                        com.example.orbit.screens.OrbitCreateScreen(
                            controller = orbitController,
                            initialType = orbitCreateInitialType,
                            preselectedPeerId = orbitPreselectedPeerId,
                            preselectedPeerName = orbitPreselectedPeerName,
                            preselectedChatId = orbitPreselectedChatId,
                            hostDefaults = orbitHostDefaults,
                            isDarkMode = userProfile.isDarkMode,
                            isDataSaverEnabled = userProfile.isDataSaverEnabled,
                            onPickPeerRequest = { showOrbitPeerPickerSheet = true },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_CHATS)
                                }
                            },
                            onEnteredRoom = {
                                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) {
                                    popUpTo(MegaNavRoutes.ROUTE_ORBIT_CREATE) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_ORBIT_JOIN) {
                        LaunchedEffect(userProfile.isAuthenticated) {
                            if (!userProfile.isAuthenticated) {
                                val code = orbitPendingJoinCode.trim()
                                if (code.isNotBlank()) {
                                    megaViewModel.setPendingDeepLink("orbit/$code")
                                }
                                megaViewModel.setShowAuthScreen(true)
                                navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
                                    popUpTo(MegaNavRoutes.ROUTE_ORBIT_JOIN) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                        if (userProfile.isAuthenticated) {
                            com.example.orbit.screens.OrbitJoinScreen(
                                controller = orbitController,
                                initialCode = orbitPendingJoinCode,
                                isLoggedIn = true,
                                isDarkMode = userProfile.isDarkMode,
                                isDataSaverEnabled = userProfile.isDataSaverEnabled,
                                onBack = {
                                    if (!navController.popBackStack()) {
                                        navController.navigate(MegaNavRoutes.ROUTE_CHATS)
                                    }
                                },
                                onJoinedRoom = {
                                    navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) {
                                        popUpTo(MegaNavRoutes.ROUTE_ORBIT_JOIN) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenReplay = { roomId ->
                                    orbitController.loadReplay(
                                        roomId = roomId,
                                        onReady = {
                                            navController.navigate(MegaNavRoutes.ROUTE_ORBIT_REPLAY) { launchSingleTop = true }
                                        },
                                        onError = { msg -> megaViewModel.showToast(msg) }
                                    )
                                }
                            )
                        }
                    }

                    composable(MegaNavRoutes.ROUTE_ORBIT_ROOM) {
                        com.example.orbit.screens.OrbitRoomScreen(
                            controller = orbitController,
                            currentUserId = userProfile.id,
                            isDarkMode = userProfile.isDarkMode,
                            isDataSaverEnabled = userProfile.isDataSaverEnabled,
                            onExitToSummary = {
                                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_SUMMARY) {
                                    popUpTo(MegaNavRoutes.ROUTE_ORBIT_ROOM) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onExitBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_CHATS)
                                }
                            },
                            onOpenPostDetail = { postId ->
                                if (postId.isNotBlank()) {
                                    navController.navigate("post_detail/$postId") { launchSingleTop = true }
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_ORBIT_SETTINGS) {
                        com.example.orbit.screens.OrbitSettingsScreen(
                            controller = orbitController,
                            isDarkMode = userProfile.isDarkMode,
                            isDataSaverEnabled = userProfile.isDataSaverEnabled,
                            onOpenMyOrbits = {
                                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_MY_ORBITS) { launchSingleTop = true }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_ORBIT_MY_ORBITS) {
                        com.example.orbit.screens.MyOrbitsScreen(
                            controller = orbitController,
                            currentUserId = userProfile.id,
                            isDarkMode = userProfile.isDarkMode,
                            isDataSaverEnabled = userProfile.isDataSaverEnabled,
                            onCreateOrbit = {
                                orbitCreateInitialType = "open"
                                orbitController.setPreselectedPrivatePeer(null, null, null)
                                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_CREATE) { launchSingleTop = true }
                            },
                            onRejoinedRoom = {
                                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) { launchSingleTop = true }
                            },
                            onOpenReplay = { roomId ->
                                orbitController.loadReplay(
                                    roomId = roomId,
                                    onReady = {
                                        navController.navigate(MegaNavRoutes.ROUTE_ORBIT_REPLAY) { launchSingleTop = true }
                                    },
                                    onError = { msg -> megaViewModel.showToast(msg) }
                                )
                            },
                            onOpenSummaryFromHistory = { row ->
                                orbitController.loadReplay(
                                    roomId = row.room.id,
                                    onReady = {
                                        navController.navigate(MegaNavRoutes.ROUTE_ORBIT_REPLAY) { launchSingleTop = true }
                                    },
                                    onError = { msg -> megaViewModel.showToast(msg) }
                                )
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_ORBIT_SETTINGS)
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_ORBIT_SUMMARY) {
                        com.example.orbit.screens.OrbitSummaryScreen(
                            controller = orbitController,
                            currentUserId = userProfile.id,
                            isDarkMode = userProfile.isDarkMode,
                            isDataSaverEnabled = userProfile.isDataSaverEnabled,
                            onDone = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_CHATS)
                                }
                            },
                            onStartAgain = { type ->
                                orbitCreateInitialType = type
                                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_CREATE) {
                                    popUpTo(MegaNavRoutes.ROUTE_ORBIT_SUMMARY) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_ORBIT_REPLAY) {
                        com.example.orbit.screens.OrbitReplayScreen(
                            controller = orbitController,
                            currentUserId = userProfile.id,
                            isDarkMode = userProfile.isDarkMode,
                            isDataSaverEnabled = userProfile.isDataSaverEnabled,
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_ORBIT_MY_ORBITS)
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_PHONE_RECOVERY) {
                        com.example.recovery.PhoneRecoveryOwnerScreen(
                            profile = userProfile,
                            peeps = peeps,
                            controller = megaViewModel.phoneRecoveryController,
                            onVerifyPassword = { password, callback ->
                                coroutineScope.launch {
                                    val ok = megaViewModel.verifyAccountPassword(password)
                                    callback(ok, if (ok) null else "Incorrect password.")
                                }
                            },
                            onOpenHelpAFriend = {
                                navController.navigate(MegaNavRoutes.ROUTE_PHONE_RECOVERY_HELP_FRIEND) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PRIVACY_SETTINGS)
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_PHONE_RECOVERY_HELP_FRIEND) {
                        com.example.recovery.PhoneRecoveryHelpFriendScreen(
                            currentUserId = userProfile.id,
                            isDarkMode = userProfile.isDarkMode,
                            onOpenLiveMapSession = { sessionId, owner ->
                                navController.navigate(MegaNavRoutes.phoneRecoveryLiveMapRoute(sessionId, owner)) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PHONE_RECOVERY)
                                }
                            }
                        )
                    }

                    composable(
                        route = MegaNavRoutes.ROUTE_PHONE_RECOVERY_LIVE_MAP,
                        arguments = listOf(
                            androidx.navigation.navArgument("sessionId") { type = androidx.navigation.NavType.StringType },
                            androidx.navigation.navArgument("ownerId") { type = androidx.navigation.NavType.StringType; defaultValue = "" },
                            androidx.navigation.navArgument("ownerName") { type = androidx.navigation.NavType.StringType; defaultValue = "Friend" },
                            androidx.navigation.navArgument("ownerHandle") { type = androidx.navigation.NavType.StringType; defaultValue = "" },
                            androidx.navigation.navArgument("ownerAvatar") { type = androidx.navigation.NavType.StringType; defaultValue = "" }
                        )
                    ) { backStackEntry ->
                        val args = backStackEntry.arguments
                        val sid = Uri.decode(args?.getString("sessionId").orEmpty())
                        val oid = Uri.decode(args?.getString("ownerId").orEmpty())
                        val oName = Uri.decode(args?.getString("ownerName").orEmpty()).ifBlank { "Friend" }
                        val oHandle = Uri.decode(args?.getString("ownerHandle").orEmpty())
                        val oAvatar = Uri.decode(args?.getString("ownerAvatar").orEmpty())
                        com.example.recovery.PhoneRecoveryLiveMapScreen(
                            sessionId = sid,
                            owner = com.example.recovery.TrustedOwnerItem(
                                ownerId = oid,
                                fullName = oName,
                                handle = oHandle,
                                avatarUrl = oAvatar
                            ),
                            currentUserId = userProfile.id,
                            currentUserName = userProfile.fullName.ifBlank { userProfile.name },
                            currentUserPhone = userProfile.phone,
                            isDarkMode = userProfile.isDarkMode,
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PHONE_RECOVERY_HELP_FRIEND)
                                }
                            }
                        )
                    }

                    // Storage and Data Settings View (Full-screen redesigned Storage & Data + Chat Backup)
                    composable(MegaNavRoutes.ROUTE_STORAGE_SETTINGS) {
                        var showDeleteBackupFromStorageDialog by remember { mutableStateOf(false) }

                        LaunchedEffect(Unit) {
                            megaViewModel.refreshChatBackupMetadata()
                        }

                        StorageAndDataSettingsScreen(
                            profile = userProfile,
                            backupRow = chatBackupRow,
                            onSetDataSaver = { enabled ->
                                megaViewModel.setDataSaverEnabled(enabled)
                            },
                            onSetMediaUploadQuality = { quality ->
                                megaViewModel.setMediaUploadQuality(quality)
                            },
                            onSetAutoDownloadQuality = { quality ->
                                megaViewModel.setAutoDownloadQuality(quality)
                            },
                            onResetStorageAndDataSettings = {
                                megaViewModel.resetStorageAndDataSettings()
                            },
                            onOpenChatBackup = {
                                navController.navigate(MegaNavRoutes.ROUTE_CHAT_BACKUP) {
                                    launchSingleTop = true
                                }
                            },
                            onDeleteBackupRequest = {
                                if (chatBackupRow?.hasCompletedBackup == true) {
                                    showDeleteBackupFromStorageDialog = true
                                }
                            },
                            onOpenHelpGuide = {
                                navController.navigate(MegaNavRoutes.ROUTE_SECURITY_GUIDE) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            }
                        )

                        val activeBackup = chatBackupRow
                        if (showDeleteBackupFromStorageDialog && activeBackup != null) {
                            DeleteBackupDialog(
                                backupRow = activeBackup,
                                onConfirmDelete = { pw, onResult ->
                                    megaViewModel.deleteRemoteBackup(pw) { ok, err ->
                                        onResult(ok, err)
                                        if (ok) showDeleteBackupFromStorageDialog = false
                                    }
                                },
                                onDismiss = { showDeleteBackupFromStorageDialog = false }
                            )
                        }
                    }

                    composable(MegaNavRoutes.ROUTE_CHAT_BACKUP) {
                        LaunchedEffect(Unit) {
                            megaViewModel.refreshChatBackupMetadata()
                        }
                        ChatBackupMainScreen(
                            profile = userProfile,
                            backupRow = chatBackupRow,
                            hasSessionPassword = megaViewModel.hasSessionBackupPassword(),
                            isServiceRunning = backupServiceUiState.isRunning,
                            onRefreshMetadata = { megaViewModel.refreshChatBackupMetadata() },
                            onBackUpNow = { pw ->
                                if (!backupServiceUiState.isRunning) {
                                    megaViewModel.startManualBackupNow(pw)
                                }
                                navController.navigate(MegaNavRoutes.ROUTE_BACKUP_PROGRESS) {
                                    launchSingleTop = true
                                }
                            },
                            onRestoreBackup = { pw ->
                                if (!backupServiceUiState.isRunning) {
                                    megaViewModel.startManualRestoreNow(pw)
                                }
                                navController.navigate(MegaNavRoutes.ROUTE_BACKUP_PROGRESS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenDestination = {
                                navController.navigate(MegaNavRoutes.ROUTE_BACKUP_DESTINATION) {
                                    launchSingleTop = true
                                }
                            },
                            onUpdateAutoBackup = { freq, wifiOnly ->
                                megaViewModel.updateAutoBackupFrequency(freq, wifiOnly)
                            },
                            onToggleIncludeVideos = { include ->
                                megaViewModel.updateBackupIncludeVideos(include)
                            },
                            onOpenEncryptedBackup = {
                                navController.navigate(MegaNavRoutes.ROUTE_ENCRYPTED_BACKUP) {
                                    launchSingleTop = true
                                }
                            },
                            onDeleteBackupConfirmed = { pw, onResult ->
                                megaViewModel.deleteRemoteBackup(pw, onResult)
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_STORAGE_SETTINGS)
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_BACKUP_DESTINATION) {
                        BackupDestinationScreen(
                            profile = userProfile,
                            backupRow = chatBackupRow,
                            isAuthorizingDrive = isAuthorizingDrive,
                            onSelectDestination = { dest, email ->
                                megaViewModel.updateBackupDestination(dest, email)
                            },
                            onConnectGoogleAccount = { launchGoogleDriveAuth() },
                            onDisconnectGoogleDrive = { deleteFile, onDone ->
                                megaViewModel.disconnectGoogleDrive(deleteFile, onDone)
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_CHAT_BACKUP)
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_ENCRYPTED_BACKUP) {
                        EncryptedBackupScreen(
                            profile = userProfile,
                            backupRow = chatBackupRow,
                            onEnableOrChangePassword = { newPw, curPw, onResult ->
                                megaViewModel.enableOrChangeEncryptedBackup(newPw, curPw, onResult)
                            },
                            onTurnOffEncryption = { curPw, onResult ->
                                megaViewModel.turnOffEncryptedBackup(curPw, onResult)
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_CHAT_BACKUP)
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_BACKUP_PROGRESS) {
                        BackupProgressScreen(
                            profile = userProfile,
                            serviceState = backupServiceUiState,
                            onCancel = { megaViewModel.cancelActiveBackupJob() },
                            onContinueUsingApp = {
                                if (!navController.popBackStack()) {
                                    megaViewModel.selectTab(MegaBottomTab.CHATS)
                                    navController.navigate(MegaNavRoutes.ROUTE_CHATS) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onRetry = {
                                if (backupServiceUiState.mode == BackupOperationMode.RESTORING) {
                                    megaViewModel.startManualRestoreNow()
                                } else {
                                    megaViewModel.startManualBackupNow()
                                }
                            },
                            onSwitchToMegaChatCloud = {
                                megaViewModel.switchToMegaChatCloudAndRetryBackup()
                            },
                            onReconnectDrive = {
                                megaViewModel.clearBackupUiTerminalState()
                                launchGoogleDriveAuth()
                            },
                            onDone = {
                                megaViewModel.clearBackupUiTerminalState()
                                if (!navController.popBackStack()) {
                                    megaViewModel.selectTab(MegaBottomTab.CHATS)
                                    navController.navigate(MegaNavRoutes.ROUTE_CHATS) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_BACKUP_FOUND) {
                        BackupFoundVaultScreen(
                            profile = userProfile,
                            backupRow = chatBackupRow,
                            serviceState = backupServiceUiState,
                            isAuthorizingDrive = isAuthorizingDrive,
                            onConnectGoogleAccount = { launchGoogleDriveAuth() },
                            onRestore = { pw ->
                                megaViewModel.startManualRestoreNow(pw)
                            },
                            onSkip = {
                                megaViewModel.markBackupVaultSkipped()
                                if (!navController.popBackStack()) {
                                    megaViewModel.selectTab(MegaBottomTab.CHATS)
                                    navController.navigate(MegaNavRoutes.ROUTE_CHATS) {
                                        popUpTo(0) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onContinueAfterRestore = {
                                megaViewModel.clearBackupUiTerminalState()
                                megaViewModel.dismissBackupFoundVaultPrompt()
                                megaViewModel.selectTab(MegaBottomTab.CHATS)
                                navController.navigate(MegaNavRoutes.ROUTE_CHATS) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    // My Streaks Screen (NO bottom navigation bar)
                    composable(MegaNavRoutes.ROUTE_MY_STREAKS) {
                        LaunchedEffect(Unit) {
                            megaViewModel.refreshStreaksAndBadges()
                        }
                        com.example.ui.screens.MyStreaksScreen(
                            profile = userProfile,
                            streaks = chatStreaksByPeer.values.toList(),
                            mutedStreakPeerIds = mutedStreakPeerIds,
                            peeps = peeps,
                            chats = mainChats,
                            claimableBadgeForStreak = { maxDays ->
                                com.example.network.BadgesApi.resolveBadgeStates(userBadgesList, maxDays)
                                    .firstOrNull { it.status == com.example.network.BadgeStatus.CLAIMABLE }
                                    ?.item
                            },
                            onToggleMuteStreak = { peerId, peerName, mute ->
                                megaViewModel.toggleMuteStreak(peerId, peerName, mute)
                            },
                            onOpenChat = { peerId, existingChatId ->
                                val targetChatId = existingChatId
                                    ?: mainChats.firstOrNull { it.id.contains(peerId, ignoreCase = true) }?.id
                                    ?: "chat_$peerId"
                                navigateToChatRoom(targetChatId)
                            },
                            onClaimBadge = { badge ->
                                megaViewModel.claimUserBadge(badge) { ok ->
                                    megaViewModel.showToast(
                                        if (ok) "${badge.title} badge claimed!" else "Could not claim badge"
                                    )
                                }
                            },
                            onOpenStreakSettings = {
                                navController.navigate(MegaNavRoutes.ROUTE_NOTIFICATIONS_SETTINGS) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PROFILE)
                                }
                            }
                        )
                    }

                    // Muted Streaks Settings Screen (NO bottom navigation bar)
                    composable(MegaNavRoutes.ROUTE_MUTED_STREAKS) {
                        LaunchedEffect(Unit) {
                            megaViewModel.refreshStreaksAndBadges()
                        }
                        com.example.ui.screens.MutedStreaksScreen(
                            profile = userProfile,
                            mutedStreakPeerIds = mutedStreakPeerIds,
                            peeps = peeps,
                            chats = mainChats,
                            onUnmuteStreak = { peerId, peerName ->
                                megaViewModel.toggleMuteStreak(peerId, peerName, mute = false)
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_NOTIFICATIONS_SETTINGS)
                                }
                            }
                        )
                    }

                    // Badges Showcase Screen (NO bottom navigation bar)
                    composable(MegaNavRoutes.ROUTE_BADGES) {
                        LaunchedEffect(Unit) {
                            megaViewModel.refreshStreaksAndBadges()
                        }
                        com.example.ui.screens.BadgesScreen(
                            profile = userProfile,
                            badgeStates = resolvedBadgeStates,
                            mainBadgeId = userProfile.mainBadgeId,
                            highlightClaimable = false,
                            onClaimBadge = { badge, onDone ->
                                megaViewModel.claimUserBadge(badge, onDone)
                            },
                            onSetMainBadge = { badgeId ->
                                megaViewModel.setMainBadge(badgeId)
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PROFILE)
                                }
                            }
                        )
                    }

                    // Badges Showcase Screen with Claimable highlighted (from badge_earned push action, NO bottom nav)
                    composable(MegaNavRoutes.ROUTE_BADGES_CLAIMABLE) {
                        LaunchedEffect(Unit) {
                            megaViewModel.refreshStreaksAndBadges()
                        }
                        com.example.ui.screens.BadgesScreen(
                            profile = userProfile,
                            badgeStates = resolvedBadgeStates,
                            mainBadgeId = userProfile.mainBadgeId,
                            highlightClaimable = true,
                            onClaimBadge = { badge, onDone ->
                                megaViewModel.claimUserBadge(badge, onDone)
                            },
                            onSetMainBadge = { badgeId ->
                                megaViewModel.setMainBadge(badgeId)
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PROFILE)
                                }
                            }
                        )
                    }

                    // App Language Settings View (Switch between English, Setswana, and 28+ languages stored in DataStore)
                    composable(MegaNavRoutes.ROUTE_LANGUAGE_SETTINGS) {
                        LanguageSettingsScreen(
                            profile = userProfile,
                            onSelectLanguage = { langCode ->
                                megaViewModel.setAppLanguage(langCode)
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            }
                        )
                    }

                    // Help and Feedback Settings View (Help Centre -> Contact us with Lyno agent, Send Feedback with screenshot, Terms of Service, Privacy Policy)
                    composable(MegaNavRoutes.ROUTE_HELP_SETTINGS) {
                        HelpAndFeedbackSettingsScreen(
                            profile = userProfile,
                            onFeedbackSubmitted = { msg ->
                                megaViewModel.showToast(msg)
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            }
                        )
                    }

                    // Full-screen Invite a friend View (https://megachat-go.vercel.app/@username + download landing link)
                    composable(MegaNavRoutes.ROUTE_INVITE_FRIEND) {
                        InviteFriendScreen(
                            profile = userProfile,
                            onOpenAccountFromLink = { link ->
                                megaViewModel.openAccountFromShareLink(link)
                                navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            }
                        )
                    }

                    // Logged-in Accounts View (reached when tapping Log out in Settings)
                    composable(MegaNavRoutes.ROUTE_ACCOUNTS) {
                        LaunchedEffect(Unit) {
                            megaViewModel.refreshSavedAccountBanStates()
                        }
                        var passkeyPromptAccount by remember {
                            mutableStateOf<com.example.data.SavedAccount?>(null)
                        }
                        val proceedQuickSignIn: (com.example.data.SavedAccount, Boolean) -> Unit = { account, usedPasskey ->
                            megaViewModel.attemptQuickSignInFromSavedAccount(
                                account = account,
                                usedPasskeyUnlock = usedPasskey,
                                onSuccess = {
                                    val cleanId = account.id.removePrefix("peep_").trim()
                                    val handleKey = "@${account.handle.trim().removePrefix("@").lowercase()}"
                                    if (cleanId !in deletedAccountIds && handleKey !in deletedAccountIds) {
                                        megaViewModel.selectTab(MegaBottomTab.UPDATES)
                                        navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                onNeedPassword = { _, _ ->
                                    megaViewModel.setShowAuthScreen(true)
                                    navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        passkeyPromptAccount?.let { lockedAcc ->
                            com.example.ui.components.PasskeyAccountSignInDialog(
                                account = lockedAcc,
                                onBiometricPassed = {
                                    passkeyPromptAccount = null
                                    proceedQuickSignIn(lockedAcc, true)
                                },
                                onSubmitPassword = { pwd, onDone ->
                                    megaViewModel.signInSavedAccountWithPassword(
                                        context = context,
                                        account = lockedAcc,
                                        password = pwd,
                                        onSuccess = {
                                            passkeyPromptAccount = null
                                            onDone(true, null)
                                            megaViewModel.selectTab(MegaBottomTab.UPDATES)
                                            navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                                                popUpTo(0) { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        },
                                        onError = { errMsg ->
                                            onDone(false, errMsg)
                                        }
                                    )
                                },
                                onDismiss = { passkeyPromptAccount = null }
                            )
                        }
                        LoggedInAccountsScreen(
                            currentProfile = userProfile,
                            savedAccounts = savedAccounts,
                            bannedAccountStates = savedAccountBanStates,
                            onSelectAccount = { account ->
                                val cleanAccountId = account.id.removePrefix("peep_").trim()
                                if (cleanAccountId.isNotBlank() && (cleanAccountId in deletedAccountIds || "peep_$cleanAccountId" in deletedAccountIds)) {
                                    megaViewModel.showToast("This account is unavailable.")
                                    return@LoggedInAccountsScreen
                                }
                                val cachedBan = savedAccountBanStates[account.id.trim().lowercase()]
                                    ?: savedAccountBanStates["@${account.handle.trim().removePrefix("@").lowercase()}"]
                                val stillBanned = !account.isOwner && cachedBan != null &&
                                    com.example.security.ModerationConstants.isUserActivelyBanned(
                                        isBanned = true,
                                        bannedUntil = cachedBan.bannedUntil
                                    )
                                if (stillBanned) {
                                    megaViewModel.switchToAccount(account)
                                    return@LoggedInAccountsScreen
                                }
                                val isPasskeyOn = com.example.security.SavedAccountCacheHelper
                                    .isPasskeyEnabledForAccount(context, account.id) || account.passkeyEnabled
                                if (isPasskeyOn) {
                                    passkeyPromptAccount = account
                                } else {
                                    proceedQuickSignIn(account, false)
                                }
                            },
                            onRemoveAccount = { accountId ->
                                megaViewModel.removeSavedAccount(accountId)
                            },
                            onAddAnotherAccount = navigateToAuth,
                            onCreateNewAccount = { name, handle, email, city, bio, avatarRes ->
                                megaViewModel.createNewAccount(name, handle, email, city, bio, avatarRes)
                            },
                            onWireSignupFinalStep = { ctx, emailState, passwordState, firstNameState, lastNameState, dobState, countryState, genderState, avatarUrl, onSuccess, onError ->
                                megaViewModel.wireSignupFinalStep(
                                    context = ctx,
                                    email = emailState, // from Screen 1
                                    password = passwordState,
                                    firstName = firstNameState, // Tebogo
                                    lastName = lastNameState, // Seroke
                                    dob_dd_mm_yyyy = dobState, // 15-08-2000
                                    country = countryState, // Botswana
                                    gender = genderState,
                                    avatarUrl = avatarUrl, // from immediate picture upload
                                    onError = onError
                                ) { generatedUsername ->
                                    // Navigate to Home -> will be @tebogo_seroke
                                    println(generatedUsername)
                                    onSuccess(generatedUsername)
                                }
                            },
                            onUploadAvatar = { ctx, uri ->
                                megaViewModel.uploadAvatarImmediately(ctx, uri)
                            },
                            onSelectCountry = { countryName, countryIso, flagEmoji, isAutoDetected ->
                                megaViewModel.selectCountry(countryName, countryIso, flagEmoji, isAutoDetected)
                            },
                            onWireLogin = { ctx, email, password, onSuccess, onError ->
                                megaViewModel.wireLogin(
                                    context = ctx,
                                    email = email,
                                    password = password,
                                    onSuccess = { profile ->
                                        onSuccess(profile)
                                        megaViewModel.selectTab(MegaBottomTab.UPDATES)
                                        navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onError = { errorMsg ->
                                        onError(errorMsg)
                                    }
                                )
                            },
                            onStartChatting = {
                                megaViewModel.selectTab(MegaBottomTab.UPDATES)
                                navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_UPDATES)
                                }
                            }
                        )
                    }

                    // Individual Chat Room View ("chat/{chatId}" and "chat")
                    val renderChatRoom: @Composable (String?) -> Unit = { requestedChatId ->
                        val resolvedChat = remember(mainChats, messageRequests, peeps, savedAccounts, requestedChatId, activeChatId, userProfile.id) {
                            val idToFind = requestedChatId ?: activeChatId
                            val aliases = if (!idToFind.isNullOrBlank()) {
                                megaViewModel.resolveChatIdAliases(idToFind, peeps, userProfile.id)
                            } else emptyList()
                            val rawChat = (mainChats + messageRequests).find { it.id == idToFind || it.id in aliases }
                                ?: peeps.find { peep ->
                                    val cleanHandle = peep.handle.removePrefix("@").trim()
                                    peep.linkedChatId == idToFind ||
                                        peep.id == idToFind ||
                                        peep.linkedChatId in aliases ||
                                        "chat_${peep.id}" == idToFind ||
                                        (cleanHandle.isNotBlank() && "chat_$cleanHandle".equals(idToFind, ignoreCase = true)) ||
                                        (userProfile.id.isNotBlank() && peep.id.isNotBlank() && megaViewModel.getChatId(userProfile.id, peep.id) == idToFind)
                                }?.let { peep ->
                                    com.example.data.ChatThreadEntity(
                                        id = idToFind ?: peep.linkedChatId,
                                        ownerUserId = userProfile.id.ifBlank { "local_default" },
                                        name = peep.name,
                                        handle = peep.handle,
                                        avatarResName = peep.avatarResName,
                                        isGroup = false,
                                        isOnline = peep.isOnline,
                                        hasStory = peep.hasStory,
                                        lastSeenText = if (peep.isOnline) "Online" else "Left recently",
                                        lastMessagePreview = "Tap to start chatting 💜",
                                        previewType = com.example.data.PreviewType.TEXT.name,
                                        timestampText = "Just now",
                                        sortOrder = System.currentTimeMillis(),
                                        unreadCount = 0
                                    )
                                }
                                ?: if (idToFind == "chat_mega_ai") {
                                    com.example.data.ChatThreadEntity(
                                        id = "chat_mega_ai",
                                        ownerUserId = userProfile.id.ifBlank { "local_default" },
                                        name = "MegaAI Copilot ✨",
                                        handle = "@mega_ai",
                                        avatarResName = "AI",
                                        isGroup = false,
                                        isOnline = false,
                                        hasStory = false,
                                        lastSeenText = "Online 24/7",
                                        lastMessagePreview = "Ask me anything or tap for AI assistance!",
                                        previewType = com.example.data.PreviewType.TEXT.name,
                                        timestampText = "Now",
                                        sortOrder = System.currentTimeMillis(),
                                        unreadCount = 0,
                                        isAiBot = true,
                                        isVerified = true
                                    )
                                } else if (!idToFind.isNullOrBlank()) {
                                    val fallbackTitle = idToFind.removePrefix("chat_")
                                        .replace("_", " ")
                                        .trim()
                                        .takeIf { it.isNotBlank() && !it.contains("-") }
                                        ?.replaceFirstChar { it.uppercaseChar() }
                                        ?: "Chat"
                                    com.example.data.ChatThreadEntity(
                                        id = idToFind,
                                        ownerUserId = userProfile.id.ifBlank { "local_default" },
                                        name = fallbackTitle,
                                        handle = "@${fallbackTitle.lowercase().replace(" ", "_")}",
                                        avatarResName = "MC",
                                        isGroup = false,
                                        isOnline = false,
                                        hasStory = false,
                                        lastSeenText = "Left recently",
                                        lastMessagePreview = "Tap to start chatting 💜",
                                        previewType = com.example.data.PreviewType.TEXT.name,
                                        timestampText = "Just now",
                                        sortOrder = System.currentTimeMillis(),
                                        unreadCount = 0
                                    )
                                } else {
                                    mainChats.firstOrNull()
                                }

                            if (rawChat != null && !rawChat.isGroup && !rawChat.isAiBot) {
                                val matchedPeep = peeps.find {
                                    it.linkedChatId == rawChat.id ||
                                        it.id == rawChat.id ||
                                        it.linkedChatId in aliases ||
                                        (userProfile.id.isNotBlank() && it.id.isNotBlank() && megaViewModel.getChatId(userProfile.id, it.id) == rawChat.id) ||
                                        (rawChat.handle.isNotBlank() && it.handle.equals(rawChat.handle, ignoreCase = true)) ||
                                        it.name.equals(rawChat.name, ignoreCase = true)
                                }
                                val matchedAccount = savedAccounts.find {
                                    (rawChat.handle.isNotBlank() && it.handle.equals(rawChat.handle, ignoreCase = true)) ||
                                        it.name.equals(rawChat.name, ignoreCase = true)
                                }
                                val peepActualAvatar = matchedAccount?.effectiveUploadedAvatar()?.takeIf { it.isNotBlank() }
                                    ?: matchedPeep?.avatarResName?.takeIf { it.isNotBlank() }
                                    ?: rawChat.avatarResName
                                val peepActualName = matchedAccount?.name?.takeIf { it.isNotBlank() }
                                    ?: matchedPeep?.name?.takeIf { it.isNotBlank() }
                                    ?: rawChat.name
                                val peepActualHandle = matchedAccount?.handle?.takeIf { it.isNotBlank() }
                                    ?: matchedPeep?.handle?.takeIf { it.isNotBlank() }
                                    ?: rawChat.handle
                                rawChat.copy(
                                    name = peepActualName,
                                    handle = peepActualHandle,
                                    avatarResName = peepActualAvatar,
                                    isOnline = matchedPeep?.isOnline ?: rawChat.isOnline,
                                    hasStory = matchedPeep?.hasStory ?: rawChat.hasStory,
                                    isVerified = matchedPeep?.isVerified ?: rawChat.isVerified
                                )
                            } else {
                                rawChat
                            }
                        }

                        if (resolvedChat != null) {
                            LaunchedEffect(resolvedChat.id) {
                                if (activeChatId != resolvedChat.id) {
                                    megaViewModel.openChatRoom(resolvedChat.id)
                                }
                            }
                            val effectiveChatBackgroundId = userProfile.peepChatThemes[resolvedChat.id]
                                ?: userProfile.peepChatThemes[resolvedChat.handle]
                                ?: userProfile.chatTheme.takeIf { it.isNotBlank() }
                                ?: userProfile.chatBackgroundId
                            Box(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                ChatRoomScreen(
                                    chat = resolvedChat,
                                    viewModel = megaViewModel,
                                    allChats = mainChats,
                                    peeps = peeps,
                                    stories = stories,
                                    messages = activeMessages,
                                    typingStatus = typingByChat[resolvedChat.id],
                                    smartReplies = smartReplies,
                                    highThinkingEnabled = highThinkingEnabled,
                                    replyingToMessage = replyingToMessage,
                                    playingVoiceNoteId = playingVoiceNoteId,
                                    voiceNoteProgress = voiceNoteProgress,
                                    isDataSaverEnabled = userProfile.isDataSaverEnabled,
                                    chatBackgroundId = effectiveChatBackgroundId,
                                    isDarkMode = userProfile.isDarkMode,
                                    currentUserProfile = userProfile,
                                    megaAiQuota = megaAiQuota,
                                    aiSummaryText = aiSummaryText,
                                    onBack = {
                                        megaViewModel.closeChatRoom()
                                        if (!navController.popBackStack()) {
                                            navController.navigate(MegaNavRoutes.ROUTE_HOME)
                                        }
                                    },
                                    onSendMessage = { text, mediaType, mediaTitle, mediaSub, drawable ->
                                        if (mediaType == MessageMediaType.IMAGE || mediaType == MessageMediaType.VIDEO || mediaType == MessageMediaType.CAROUSEL) {
                                            val uris = drawable.split(",").map { it.trim() }.filter { it.isNotBlank() }.map { s: String -> Uri.parse(s) }
                                            val matchedPeep = peeps.find { it.linkedChatId == resolvedChat.id || it.id == resolvedChat.id }
                                            val targetReceiverId = matchedPeep?.id ?: resolvedChat.id.removePrefix("chat_")
                                            megaViewModel.sendChatMedia(
                                                context = context,
                                                receiverId = targetReceiverId,
                                                caption = text,
                                                fileUris = uris,
                                                chatId = resolvedChat.id
                                            )
                                        } else {
                                            megaViewModel.sendMessage(
                                                chatId = resolvedChat.id,
                                                text = text,
                                                mediaType = mediaType,
                                                mediaTitle = mediaTitle,
                                                mediaSubtitle = mediaSub,
                                                mediaDrawableName = drawable
                                            )
                                        }
                                    },
                                    onSendViewOnceMessage = { text, mediaType, mediaTitle, mediaSub, drawable ->
                                        if (mediaType == MessageMediaType.IMAGE || mediaType == MessageMediaType.VIDEO || mediaType == MessageMediaType.CAROUSEL) {
                                            val uris = drawable.split(",").map { it.trim() }.filter { it.isNotBlank() }.map { s: String -> Uri.parse(s) }
                                            val matchedPeep = peeps.find { it.linkedChatId == resolvedChat.id || it.id == resolvedChat.id }
                                            val targetReceiverId = matchedPeep?.id ?: resolvedChat.id.removePrefix("chat_")
                                            megaViewModel.sendChatMedia(
                                                context = context,
                                                receiverId = targetReceiverId,
                                                caption = text,
                                                fileUris = uris,
                                                chatId = resolvedChat.id,
                                                isViewOnce = true
                                            )
                                        } else {
                                            megaViewModel.sendMessage(
                                                chatId = resolvedChat.id,
                                                text = text,
                                                mediaType = mediaType,
                                                mediaTitle = mediaTitle,
                                                mediaSubtitle = mediaSub,
                                                mediaDrawableName = drawable,
                                                isViewOnce = true
                                            )
                                        }
                                    },
                                    onScheduleMessage = { text, mediaType, mediaTitle, mediaSub, drawable, scheduledForIso ->
                                        if (mediaType == MessageMediaType.IMAGE || mediaType == MessageMediaType.VIDEO || mediaType == MessageMediaType.CAROUSEL) {
                                            val uris = drawable.split(",").map { it.trim() }.filter { it.isNotBlank() }.map { s: String -> Uri.parse(s) }
                                            val matchedPeep = peeps.find { it.linkedChatId == resolvedChat.id || it.id == resolvedChat.id }
                                            val targetReceiverId = matchedPeep?.id ?: resolvedChat.id.removePrefix("chat_")
                                            megaViewModel.sendChatMedia(
                                                context = context,
                                                receiverId = targetReceiverId,
                                                caption = text,
                                                fileUris = uris,
                                                chatId = resolvedChat.id,
                                                scheduledForIso = scheduledForIso
                                            )
                                        } else {
                                            megaViewModel.sendMessage(
                                                chatId = resolvedChat.id,
                                                text = text,
                                                mediaType = mediaType,
                                                mediaTitle = mediaTitle,
                                                mediaSubtitle = mediaSub,
                                                mediaDrawableName = drawable,
                                                scheduledForIso = scheduledForIso
                                            )
                                        }
                                    },
                                    onSelectReply = { megaViewModel.setReplyingTo(it) },
                                    onReactMessage = { msgId, emoji -> 
                                        if (emoji.isEmpty()) megaViewModel.unlikeMessage(msgId)
                                        else megaViewModel.reactToMessage(msgId, emoji)
                                    },
                                    onDeleteMessage = { msgId -> megaViewModel.deleteMessage(msgId) },
                                    onForwardMessage = { msg, targetChatId -> megaViewModel.forwardMessage(msg, targetChatId) },
                                    onTogglePlayVoiceNote = { msgId -> megaViewModel.togglePlayVoiceNote(msgId) },
                                    onSeekVoiceNote = { msgId, fraction -> megaViewModel.seekVoiceNote(msgId, fraction) },
                                    onToggleHighThinking = { megaViewModel.toggleHighThinking() },
                                    onSummarizeChat = { megaViewModel.summarizeActiveChatWithGemini() },
                                    onDismissAiSummary = { megaViewModel.dismissAiSummaryDialog() },
                                    onStartVoiceCall = {
                                        megaViewModel.startOutgoingCall(
                                            chat = resolvedChat,
                                            isVideo = false
                                        )
                                    },
                                    onStartOrbitWithPeer = { peerUserId, peerName, chatId ->
                                        orbitController.setPreselectedPrivatePeer(peerUserId, peerName, chatId)
                                        orbitCreateInitialType = "private"
                                        navController.navigate(MegaNavRoutes.ROUTE_ORBIT_CREATE) {
                                            launchSingleTop = true
                                        }
                                    },
                                    ongoingPrivateOrbitsByPeerId = ongoingPrivateOrbitsByPeerId,
                                    hasSeenOrbitRingBubble = hasSeenOrbitRingBubble,
                                    isAppForegrounded = isAppForegrounded,
                                    isInsideOrbitRoom = isInsideOrbitRoom,
                                    onMarkOrbitRingBubbleSeen = { orbitController.markOrbitRingBubbleSeen() },
                                    onGoToOngoingOrbit = handleGoToOngoingOrbitEntries,
                                    onStartVideoCall = {
                                        megaViewModel.startOutgoingCall(
                                            chat = resolvedChat,
                                            isVideo = true
                                        )
                                    },
                                    onWaveOpen = { waveId ->
                                        megaViewModel.openWaveRoom(waveId)
                                        megaViewModel.selectTab(MegaBottomTab.WAVES)
                                        navController.navigate(MegaNavRoutes.ROUTE_CHANNELS) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onSendVoiceNote = { filePath, durationSec, waveformCsv ->
                                        megaViewModel.sendVoiceNoteMessage(
                                            context = context,
                                            chatId = resolvedChat.id,
                                            filePath = filePath,
                                            durationSeconds = durationSec,
                                            waveformCsv = waveformCsv
                                        )
                                    },
                                    onSendVoiceNoteWithOptions = { filePath, durationSec, waveformCsv, isViewOnce, scheduledForIso ->
                                        megaViewModel.sendVoiceNoteMessage(
                                            context = context,
                                            chatId = resolvedChat.id,
                                            filePath = filePath,
                                            durationSeconds = durationSec,
                                            waveformCsv = waveformCsv,
                                            isViewOnce = isViewOnce,
                                            scheduledForIso = scheduledForIso
                                        )
                                    },
                                    onSendVideoNote = { filePath, durationSec ->
                                        megaViewModel.sendVideoNoteMessage(
                                            context = context,
                                            chatId = resolvedChat.id,
                                            filePath = filePath,
                                            durationSeconds = durationSec
                                        )
                                    },
                                    onSendVideoNoteWithOptions = { filePath, durationSec, isViewOnce, scheduledForIso ->
                                        megaViewModel.sendVideoNoteMessage(
                                            context = context,
                                            chatId = resolvedChat.id,
                                            filePath = filePath,
                                            durationSeconds = durationSec,
                                            isViewOnce = isViewOnce,
                                            scheduledForIso = scheduledForIso
                                        )
                                    },
                                    onBlockUser = {
                                        megaViewModel.blockChatUser(resolvedChat.id)
                                    },
                                    onReportUser = { reason -> megaViewModel.reportChatUser(resolvedChat.id, reason) },
                                    onUnblockUser = {
                                        megaViewModel.unblockChatUser(resolvedChat.id)
                                    },
                                    onViewPeep = {
                                        val matchedPeep = peeps.find {
                                            it.linkedChatId == resolvedChat.id ||
                                                it.handle.equals(resolvedChat.handle, ignoreCase = true) ||
                                                it.name.equals(resolvedChat.name, ignoreCase = true)
                                        }
                                        val targetPeepId = matchedPeep?.id ?: resolvedChat.id
                                        navController.navigate(MegaNavRoutes.peepProfileRoute(targetPeepId)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenPeepStory = {
                                        val nowMs = System.currentTimeMillis()
                                        val matchedStory = stories.find {
                                            it.isActive &&
                                                !com.example.data.isStoryExpired(it.expiresAt, nowMs) &&
                                                (it.userHandle.equals(resolvedChat.handle, ignoreCase = true) ||
                                                    it.userName.equals(resolvedChat.name, ignoreCase = true))
                                        }?.copy(
                                            userName = resolvedChat.name,
                                            userHandle = resolvedChat.handle,
                                            avatarResName = resolvedChat.avatarResName
                                        ) ?: com.example.data.StoryEntity(
                                            id = "story_${resolvedChat.id}",
                                            userName = resolvedChat.name,
                                            userHandle = resolvedChat.handle,
                                            avatarResName = resolvedChat.avatarResName,
                                            storyImageResName = "img_botswana_sunset_1790436069455",
                                            caption = "Golden hour vibes in Gaborone 🌅🇧🇼💜",
                                            locationTag = "Gaborone, Botswana 🇧🇼",
                                            timeAgo = "15m ago",
                                            isOnline = resolvedChat.isOnline,
                                            isViewed = false
                                        )
                                        megaViewModel.openStory(matchedStory)
                                    },
                                    onSelectPeepChatTheme = { chosenTheme ->
                                        megaViewModel.savePerChatTheme(resolvedChat.id, chosenTheme)
                                    },
                                    onCreateGroupWithPeep = { groupName, membersHandles ->
                                        megaViewModel.createNewChatOrGroup(
                                            name = groupName,
                                            handleOrMembers = membersHandles,
                                            isGroup = true
                                        )
                                    },
                                    onEditMessage = { msgId, newText ->
                                        megaViewModel.editMessage(msgId, newText)
                                    },
                                    onRenamePeep = { newName ->
                                        megaViewModel.renamePeepAndChat(resolvedChat.id, newName)
                                    },
                                    onUpdateGroupAbout = { newAbout ->
                                        megaViewModel.updateGroupAbout(resolvedChat.id, newAbout)
                                    },
                                    onAddMembersToGroup = { initials ->
                                        megaViewModel.addMembersToGroup(resolvedChat.id, initials)
                                    },
                                    onMuteGroup = { duration ->
                                        megaViewModel.muteGroupNotifications(resolvedChat.id, duration)
                                    },
                                    onUnmuteGroup = {
                                        megaViewModel.unmuteGroupNotifications(resolvedChat.id)
                                    },
                                    onOpenBenefits = {
                                        navController.navigate(MegaNavRoutes.ROUTE_MEGA_PREMIUM_BENEFITS) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onOpenStreakSettings = {
                                        navController.navigate(MegaNavRoutes.ROUTE_NOTIFICATIONS_SETTINGS) {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }
                        }
                    }

                    composable(
                        route = MegaNavRoutes.ROUTE_CHAT_ROOM,
                        arguments = listOf(
                            navArgument("chatId") {
                                type = NavType.StringType
                                defaultValue = "chat_lesego"
                            }
                        )
                    ) { backStackEntry ->
                        val chatId = backStackEntry.arguments?.getString("chatId")
                        renderChatRoom(chatId)
                    }

                    composable(MegaNavRoutes.ROUTE_CHAT) {
                        renderChatRoom(activeChatId)
                    }

                    // MegaChat Go Login View (shown on first app launch after splash screen and when tapping 'Log into another account')
                    composable(MegaNavRoutes.ROUTE_AUTH) {
                        AuthScreen(
                            currentProfile = userProfile,
                            initialIdentifier = prefillLoginIdentifier,
                            infoMessage = prefillLoginMessage,
                            onCompleteAuth = { phone, name, bio, avatar ->
                                megaViewModel.completePhoneAuth(phone, name, bio, avatar) { success ->
                                    if (success) {
                                        megaViewModel.clearPrefillLogin()
                                        megaViewModel.registerCurrentDevicePushToken()
                                        megaViewModel.selectTab(MegaBottomTab.UPDATES)
                                        navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            },
                            onCreateNewAccount = { name, handle, email, city, bio, avatarRes ->
                                megaViewModel.createNewAccount(name, handle, email, city, bio, avatarRes)
                            },
                            onWireSignupFinalStep = { ctx, emailState, passwordState, firstNameState, lastNameState, dobState, countryState, genderState, avatarUrl, onSuccess, onError ->
                                megaViewModel.wireSignupFinalStep(
                                    context = ctx,
                                    email = emailState, // from Screen 1
                                    password = passwordState,
                                    firstName = firstNameState, // Tebogo
                                    lastName = lastNameState, // Seroke
                                    dob_dd_mm_yyyy = dobState, // 15-08-2000
                                    country = countryState, // Botswana
                                    gender = genderState,
                                    avatarUrl = avatarUrl, // from immediate picture upload
                                    onError = onError
                                ) { generatedUsername ->
                                    // Navigate to Home -> will be @tebogo_seroke
                                    println(generatedUsername)
                                    onSuccess(generatedUsername)
                                }
                            },
                            onUploadAvatar = { ctx, uri ->
                                megaViewModel.uploadAvatarImmediately(ctx, uri)
                            },
                            onSelectCountry = { countryName, countryIso, flagEmoji, isAutoDetected ->
                                megaViewModel.selectCountry(countryName, countryIso, flagEmoji, isAutoDetected)
                            },
                            onWireLogin = { ctx, email, password, onSuccess, onError ->
                                megaViewModel.wireLogin(
                                    context = ctx,
                                    email = email,
                                    password = password,
                                    onSuccess = { profile ->
                                        megaViewModel.clearPrefillLogin()
                                        android.widget.Toast.makeText(ctx, "Logged in as ${profile.full_name}", android.widget.Toast.LENGTH_LONG).show()
                                        onSuccess(profile)
                                        megaViewModel.selectTab(MegaBottomTab.UPDATES)
                                        navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    },
                                    onError = { errorMsg ->
                                        onError(errorMsg)
                                    }
                                )
                            },
                            onStartChatting = {
                                megaViewModel.setShowAuthScreen(false)
                                megaViewModel.selectTab(MegaBottomTab.UPDATES)
                                navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            ownerBypass = ownerBypassAuthMode,
                            onCheckMaintenanceBeforeSignIn = {
                                val blocked = megaViewModel.evaluateMaintenanceOnEntry(
                                    allowBypassForOwnerLogin = true,
                                    showToastIfBlocked = true
                                )
                                !blocked
                            },
                            onCheckMaintenanceBeforeSignUp = {
                                val blocked = megaViewModel.evaluateMaintenanceOnEntry(
                                    allowBypassForOwnerLogin = false,
                                    showToastIfBlocked = true
                                )
                                !blocked
                            },
                            onCancel = {
                                if (ownerBypassAuthMode) {
                                    megaViewModel.exitOwnerSignInToMaintenanceIfNeeded()
                                } else if (userProfile.isAuthenticated) {
                                    megaViewModel.setShowAuthScreen(false)
                                    if (!navController.popBackStack()) {
                                        megaViewModel.selectTab(MegaBottomTab.UPDATES)
                                        navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            }
                        )
                    }

                    // Step 1 of Add Story Flow: Select photo / Recents / Videos / Camera 90s
                    composable(MegaNavRoutes.ROUTE_STORY_SELECT_MEDIA) {
                        StoryMediaPickerScreen(
                            initialSelection = storySelectedMedia,
                            onMediaConfirmed = { selected ->
                                megaViewModel.setStorySelectedMedia(selected)
                                val uris = selected.map { it.first.toString() }
                                val mediaType = when {
                                    selected.isEmpty() -> "none"
                                    selected.any { it.second } -> "video"
                                    else -> "photo"
                                }
                                navController.navigate(MegaNavRoutes.liveSpectrumStoryRoute(uris, mediaType)) {
                                    launchSingleTop = true
                                }
                            },
                            onBack = {
                                megaViewModel.clearStorySelectedMedia()
                                if (!navController.popBackStack()) {
                                    navigateToUpdatesWithoutRefresh()
                                }
                            }
                        )
                    }

                    // Step 2 of Add Story Flow: Existing Live Spectrum Story Editor
                    composable(
                        route = MegaNavRoutes.ROUTE_LIVE_SPECTRUM_STORY,
                        arguments = listOf(
                            navArgument("mediaUris") {
                                type = NavType.StringType
                                defaultValue = ""
                            },
                            navArgument("mediaType") {
                                type = NavType.StringType
                                defaultValue = "none"
                            }
                        )
                    ) { backStackEntry ->
                        val rawUris = Uri.decode(backStackEntry.arguments?.getString("mediaUris").orEmpty())
                        val rawType = Uri.decode(backStackEntry.arguments?.getString("mediaType").orEmpty()).ifBlank { "none" }
                        val parsedUris = rawUris.split(",").map { it.trim() }.filter { it.isNotBlank() }

                        CreateStoryScreen(
                            userProfile = userProfile,
                            allPeeps = peeps,
                            initialMediaUris = parsedUris,
                            initialMediaType = rawType,
                            onOpenMediaPicker = {
                                val popped = navController.popBackStack(
                                    MegaNavRoutes.ROUTE_STORY_SELECT_MEDIA,
                                    inclusive = false
                                )
                                if (!popped) {
                                    navController.navigate(MegaNavRoutes.ROUTE_STORY_SELECT_MEDIA) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onPublishStory = { caption, location, imageResOrUri, audience, mentions ->
                                megaViewModel.updateStoryPrivacy(option = audience)
                                megaViewModel.addNewStory(
                                    caption = caption,
                                    location = location,
                                    customImageResOrUri = imageResOrUri,
                                    audience = audience,
                                    mentionedPeepIds = mentions
                                )
                                megaViewModel.clearStorySelectedMedia()
                                isBottomNavVisible = true
                                isSubScreenFullScreen = false
                                megaViewModel.selectTab(MegaBottomTab.UPDATES)
                                if (!navController.popBackStack(MegaNavRoutes.ROUTE_UPDATES, inclusive = false)) {
                                    navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            onPublishStoryFull = { caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData ->
                                megaViewModel.updateStoryPrivacy(option = audience)
                                megaViewModel.addNewStory(
                                    caption = caption,
                                    location = location,
                                    customImageResOrUri = imageResOrUri,
                                    audience = audience,
                                    mentionedPeepIds = mentions,
                                    filterName = filter,
                                    drawingData = drawing,
                                    stickersData = stickers,
                                    mentionsData = mentionsData
                                )
                                megaViewModel.clearStorySelectedMedia()
                                isBottomNavVisible = true
                                isSubScreenFullScreen = false
                                megaViewModel.selectTab(MegaBottomTab.UPDATES)
                                if (!navController.popBackStack(MegaNavRoutes.ROUTE_UPDATES, inclusive = false)) {
                                    navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            onDeleteStory = {
                                megaViewModel.clearStorySelectedMedia()
                                if (!navController.popBackStack()) {
                                    navigateToUpdatesWithoutRefresh()
                                }
                            },
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navigateToUpdatesWithoutRefresh()
                                }
                            }
                        )
                    }
                }
            }
            }

            // Full-screen Story Viewer Overlay
            var storyOverlayHiddenForProfileNav by remember { mutableStateOf(false) }
            var storyReturnBackStackId by remember { mutableStateOf<String?>(null) }
            var hasEnteredProfileFromStory by remember { mutableStateOf(false) }

            LaunchedEffect(navBackStackEntry?.id, currentRoute, activeStory?.id) {
                if (activeStory == null) {
                    storyOverlayHiddenForProfileNav = false
                    hasEnteredProfileFromStory = false
                    storyReturnBackStackId = null
                } else if (storyOverlayHiddenForProfileNav) {
                    when {
                        currentRoute == MegaNavRoutes.ROUTE_PEEP_PROFILE || currentRoute == MegaNavRoutes.ROUTE_PROFILE -> {
                            hasEnteredProfileFromStory = true
                        }
                        hasEnteredProfileFromStory && navBackStackEntry?.id == storyReturnBackStackId -> {
                            storyOverlayHiddenForProfileNav = false
                            hasEnteredProfileFromStory = false
                            storyReturnBackStackId = null
                        }
                        currentRoute == MegaNavRoutes.ROUTE_CHAT_ROOM -> {
                            storyOverlayHiddenForProfileNav = false
                            hasEnteredProfileFromStory = false
                            storyReturnBackStackId = null
                            megaViewModel.closeStory()
                        }
                    }
                }
            }

            activeStory?.let { story ->
                val isInChatRoom = currentRoute == MegaNavRoutes.ROUTE_CHAT_ROOM ||
                    currentRoute == MegaNavRoutes.ROUTE_CHAT ||
                    activeChatId != null
                val isSelf = com.example.data.isSelfStoryEntity(
                    story = story,
                    myUserId = userProfile.id,
                    myHandle = userProfile.handle,
                    myName = userProfile.name
                )
                val nowMs = System.currentTimeMillis()
                val activeStoriesList = stories.filter {
                    it.isActive && !com.example.data.isStoryExpired(it.expiresAt, nowMs)
                }
                val matchedPeep = peeps.find {
                    (story.userId.isNotBlank() && (it.id == story.userId || it.id == "peep_${story.userId}")) ||
                        it.handle.removePrefix("@").equals(story.userHandle.removePrefix("@"), ignoreCase = true) ||
                        it.name.equals(story.userName, ignoreCase = true)
                }
                val resolvedFullNameForAuthor = if (isSelf) {
                    userProfile.fullName.ifBlank { userProfile.name }
                } else {
                    matchedPeep?.name?.ifBlank { story.userName } ?: story.userName
                }

                val selfStories = activeStoriesList.filter {
                    com.example.data.isSelfStoryEntity(it, userProfile.id, userProfile.handle, userProfile.name)
                }.let { com.example.data.sortStoriesAscending(it) }

                val peepStoryGroups = com.example.data.groupAndOrderPeepStories(
                    stories = activeStoriesList,
                    myUserId = userProfile.id,
                    myHandle = userProfile.handle,
                    myName = userProfile.name,
                    nowMs = nowMs
                )

                val orderedGroups: List<List<StoryEntity>> = if (isSelf && !isInChatRoom) {
                    val myGroup = if (selfStories.isNotEmpty()) selfStories else listOf(story)
                    listOf(myGroup) + peepStoryGroups
                } else if (isSelf) {
                    if (selfStories.isNotEmpty()) listOf(selfStories) else listOf(listOf(story))
                } else if (isInChatRoom) {
                    val key = com.example.data.storyAuthorKey(story)
                    val thisAuthorStories = activeStoriesList.filter {
                        com.example.data.storyAuthorKey(it) == key
                    }.let { com.example.data.sortStoriesAscending(it) }
                    if (thisAuthorStories.isNotEmpty()) listOf(thisAuthorStories) else listOf(listOf(story))
                } else {
                    peepStoryGroups.ifEmpty { listOf(listOf(story)) }
                }

                val startGroupIdx = if (isSelf || isInChatRoom) {
                    0
                } else {
                    val key = com.example.data.storyAuthorKey(story)
                    peepStoryGroups.indexOfFirst { group ->
                        group.any { it.id == story.id || com.example.data.storyAuthorKey(it) == key }
                    }.coerceAtLeast(0)
                }

                val currentGroup = orderedGroups.getOrElse(startGroupIdx) { listOf(story) }
                val startStoryIdx = currentGroup.indexOfFirst { it.id == story.id }.let { idx ->
                    if (idx >= 0) idx else 0
                }

                val mainContext = this
                StoryViewerOverlay(
                    story = story.copy(userName = resolvedFullNameForAuthor.ifBlank { story.userName }),
                    allUserStories = currentGroup,
                    allStories = if (isInChatRoom) currentGroup else activeStoriesList,
                    storyGroups = orderedGroups,
                    startGroupIndex = startGroupIdx,
                    initialIndex = startStoryIdx,
                    viewModel = megaViewModel,
                    isExternallyPaused = storyOverlayHiddenForProfileNav,
                    onClose = {
                        storyOverlayHiddenForProfileNav = false
                        hasEnteredProfileFromStory = false
                        storyReturnBackStackId = null
                        megaViewModel.closeStory()
                        val isFromChats = activeTab == MegaBottomTab.CHATS || currentRoute == MegaNavRoutes.ROUTE_CHATS
                        if (!isInChatRoom && !isFromChats) {
                            megaViewModel.selectTab(MegaBottomTab.UPDATES)
                            if (currentRoute != MegaNavRoutes.ROUTE_UPDATES && currentRoute != MegaNavRoutes.ROUTE_HOME) {
                                navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                                    launchSingleTop = true
                                }
                            }
                        } else if (isFromChats) {
                            megaViewModel.selectTab(MegaBottomTab.CHATS)
                        }
                    },
                    onLike = { megaViewModel.likeActiveStory() },
                    onReplyToStory = { replyText ->
                        val currentStory = activeStory ?: story
                        megaViewModel.sendStoryReply(currentStory, replyText)
                    },
                    isSelfStory = isSelf,
                    currentUserHandle = userProfile.handle,
                    currentUserFullName = userProfile.fullName.ifBlank { userProfile.name },
                    allPeeps = peeps,
                    storyViews = emptyList(),
                    onOpenAuthorProfile = {
                        megaViewModel.closeStory()
                        if (isSelf) {
                            navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                                launchSingleTop = true
                            }
                        } else if (matchedPeep != null) {
                            navController.navigate(MegaNavRoutes.peepProfileRoute(matchedPeep.id)) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onOpenViewerProfile = { viewerId ->
                        val cleanViewerId = viewerId.trim().removePrefix("peep_")
                        if (cleanViewerId.isNotBlank()) {
                            storyReturnBackStackId = navController.currentBackStackEntry?.id
                            hasEnteredProfileFromStory = false
                            storyOverlayHiddenForProfileNav = true
                            if (cleanViewerId == userProfile.id || viewerId == userProfile.id || viewerId == userProfile.handle) {
                                navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                                    launchSingleTop = true
                                }
                            } else {
                                navController.navigate(MegaNavRoutes.peepProfileRoute(cleanViewerId)) {
                                    launchSingleTop = true
                                }
                            }
                        }
                    },
                    onStoryChange = { nextStory ->
                        megaViewModel.openStory(nextStory)
                    },
                    onDeleteStory = { storyToDelete ->
                        megaViewModel.deleteStory(storyToDelete.id)
                    },
                    onOpenStoryAudienceSettings = {
                        megaViewModel.closeStory()
                        navController.navigate(MegaNavRoutes.ROUTE_PRIVACY_SETTINGS_STORY) {
                            launchSingleTop = true
                        }
                    },
                    onOpenSharedPost = { sharedPostId ->
                        megaViewModel.closeStory()
                        megaViewModel.openSharedPostFromStory(sharedPostId) { resolvedPostId ->
                            navController.navigate("post_detail/$resolvedPostId") {
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            // Full-Screen Video Note Viewer (opened directly from push notification "Video note" action)
            activeFullscreenVideoNote?.let { videoNoteState ->
                FullScreenVideoNoteViewer(
                    state = videoNoteState,
                    onClose = { megaViewModel.closeFullscreenVideoNote() },
                    onOpenChat = if (videoNoteState.chatId.isNotBlank()) {
                        {
                            val targetChat = videoNoteState.chatId
                            megaViewModel.closeFullscreenVideoNote()
                            megaViewModel.openChatRoom(targetChat)
                            navController.navigate(MegaNavRoutes.chatRoomRoute(targetChat)) {
                                launchSingleTop = true
                            }
                        }
                    } else null,
                    modifier = Modifier.zIndex(9500f)
                )
            }

            if (showOrbitChooserSheet) {
                com.example.orbit.screens.OrbitChooserSheet(
                    isDarkMode = userProfile.isDarkMode,
                    isDataSaverEnabled = userProfile.isDataSaverEnabled,
                    ongoingPrivateCount = ongoingPrivateOrbits.size,
                    onDismiss = { showOrbitChooserSheet = false },
                    onCreatePrivate = {
                        orbitCreateInitialType = "private"
                        showOrbitPeerPickerSheet = true
                    },
                    onCreateOpen = {
                        orbitController.setPreselectedPrivatePeer(null, null, null)
                        orbitCreateInitialType = "open"
                        navController.navigate(MegaNavRoutes.ROUTE_ORBIT_CREATE) { launchSingleTop = true }
                    },
                    onJoinWithCode = {
                        orbitController.setPendingJoinCode("")
                        navController.navigate(MegaNavRoutes.ROUTE_ORBIT_JOIN) { launchSingleTop = true }
                    },
                    onOpenMyOrbits = {
                        navController.navigate(MegaNavRoutes.ROUTE_ORBIT_MY_ORBITS) { launchSingleTop = true }
                    },
                    onOpenOngoingPrivateOrbits = {
                        orbitController.refreshOngoingPrivateOrbits(showLoading = ongoingPrivateOrbits.isEmpty())
                        showOngoingPrivateOrbitsSheet = true
                    }
                )
            }

            if (showOngoingPrivateOrbitsSheet) {
                val lockedOrbitPeerIds = remember(chatLockRows, rootSessionUnlockedPeerIds) {
                    chatLockRows
                        .map { com.example.orbit.normalizeOrbitPeerId(it.peer_id) }
                        .filter { pid -> pid.isNotBlank() && pid !in rootSessionUnlockedPeerIds }
                        .toSet()
                }
                com.example.orbit.screens.OrbitOngoingPrivateOrbitsSheet(
                    entries = ongoingPrivateOrbits,
                    isLoading = isLoadingOngoingPrivateOrbits,
                    errorMessage = ongoingPrivateOrbitsError,
                    lockedPeerIds = lockedOrbitPeerIds,
                    isDarkMode = userProfile.isDarkMode,
                    isDataSaverEnabled = userProfile.isDataSaverEnabled,
                    hasSeenOrbitRingBubble = hasSeenOrbitRingBubble,
                    isAppForegrounded = isAppForegrounded,
                    isInsideOrbitRoom = isInsideOrbitRoom,
                    onMarkOrbitRingBubbleSeen = { orbitController.markOrbitRingBubbleSeen() },
                    onRefresh = { orbitController.refreshOngoingPrivateOrbits(showLoading = true) },
                    onSelectEntry = { chosenEntry ->
                        val normPeer = com.example.orbit.normalizeOrbitPeerId(chosenEntry.peerUserId)
                        val peerLockedNow = normPeer.isNotBlank() && normPeer in lockedOrbitPeerIds
                        if (!peerLockedNow) {
                            orbitController.enterOrJoinLivePrivateOrbit(
                                entry = chosenEntry,
                                onJoined = {
                                    navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) {
                                        launchSingleTop = true
                                    }
                                },
                                onError = { msg -> megaViewModel.showToast(msg) }
                            )
                        } else {
                            val fragAct = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
                                .filterIsInstance<androidx.fragment.app.FragmentActivity>()
                                .firstOrNull()
                            if (fragAct != null &&
                                com.example.network.BiometricUnlockHelper.isAvailable(context) &&
                                com.example.network.ChatLockLocalPrefs.isBiometricEnabled(context)
                            ) {
                                com.example.network.BiometricUnlockHelper.showPrompt(
                                    activity = fragAct,
                                    title = "Unlock chat",
                                    subtitle = "Verify to enter Private Orbit",
                                    onSuccess = {
                                        megaViewModel.markPeerUnlockedForSession(normPeer)
                                        orbitController.enterOrJoinLivePrivateOrbit(
                                            entry = chosenEntry,
                                            onJoined = {
                                                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) {
                                                    launchSingleTop = true
                                                }
                                            },
                                            onError = { msg -> megaViewModel.showToast(msg) }
                                        )
                                    },
                                    onFallbackToPin = {
                                        megaViewModel.showToast("Unlock chat in Chats tab first to enter this locked Private Orbit")
                                    }
                                )
                            } else {
                                megaViewModel.showToast("Unlock chat in Chats tab first to enter this locked Private Orbit")
                            }
                        }
                    },
                    onDismiss = { showOngoingPrivateOrbitsSheet = false }
                )
            }

            multiPrivateOrbitPickerState?.let { (peerName, peerEntries, peerIsLocked) ->
                com.example.orbit.components.OrbitMultiPrivateRoomPickerSheet(
                    peerName = peerName,
                    entries = peerEntries,
                    isDarkMode = userProfile.isDarkMode,
                    isLocked = peerIsLocked,
                    onSelectEntry = { chosen ->
                        multiPrivateOrbitPickerState = null
                        orbitController.enterOrJoinLivePrivateOrbit(
                            entry = chosen,
                            onJoined = {
                                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) {
                                    launchSingleTop = true
                                }
                            },
                            onError = { msg -> megaViewModel.showToast(msg) }
                        )
                    },
                    onDismiss = { multiPrivateOrbitPickerState = null }
                )
            }

            if (showOrbitPeerPickerSheet) {
                val peerChoices = remember(peeps, mainChats) {
                    val mappedFromPeeps = peeps.filter {
                        it.id.isNotBlank() && !it.id.equals("chat_mega_ai", true) && !it.id.equals(userProfile.id, true)
                    }.map { p ->
                        com.example.orbit.screens.OrbitPeerChoice(
                            userId = p.id,
                            chatId = p.linkedChatId.ifBlank { p.id },
                            name = p.name.ifBlank { p.handle },
                            handle = p.handle,
                            avatarUrl = p.avatarResName
                        )
                    }
                    if (mappedFromPeeps.isNotEmpty()) mappedFromPeeps
                    else mainChats.filter { !it.isGroup && !it.isAiBot && it.id != "chat_mega_ai" }.map { c ->
                        com.example.orbit.screens.OrbitPeerChoice(
                            userId = c.id.removePrefix("chat_"),
                            chatId = c.id,
                            name = c.name,
                            handle = c.handle,
                            avatarUrl = c.avatarResName
                        )
                    }
                }
                com.example.orbit.screens.OrbitPeerPickerSheet(
                    peers = peerChoices,
                    isDarkMode = userProfile.isDarkMode,
                    onDismiss = { showOrbitPeerPickerSheet = false },
                    onPickPeer = { peer ->
                        orbitController.setPreselectedPrivatePeer(peer.userId, peer.name, peer.chatId)
                        orbitCreateInitialType = "private"
                        navController.navigate(MegaNavRoutes.ROUTE_ORBIT_CREATE) { launchSingleTop = true }
                    }
                )
            }

            playInOrbitPostId?.let { targetPostId ->
                com.example.orbit.components.OrbitPlayInOrbitSheet(
                    postId = targetPostId,
                    currentUserId = userProfile.id,
                    isDarkMode = userProfile.isDarkMode,
                    onDismiss = { playInOrbitPostId = null },
                    onStartOpenOrbit = { resolvedPost ->
                        orbitController.startOrbitWithPost(
                            post = resolvedPost,
                            type = "open",
                            onEntered = {
                                playInOrbitPostId = null
                                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) { launchSingleTop = true }
                            },
                            onError = { msg ->
                                playInOrbitPostId = null
                                megaViewModel.showToast(msg)
                            }
                        )
                    },
                    onAddToLiveOrbit = { roomId, resolvedPost ->
                        orbitController.addPostToLiveOrbitAndEnter(
                            roomId = roomId,
                            post = resolvedPost,
                            onEntered = {
                                playInOrbitPostId = null
                                navController.navigate(MegaNavRoutes.ROUTE_ORBIT_ROOM) { launchSingleTop = true }
                            },
                            onError = { msg ->
                                playInOrbitPostId = null
                                megaViewModel.showToast(msg)
                            }
                        )
                    },
                    onStartPrivateOrbitWithPeerPicker = { resolvedPost ->
                        playInOrbitPostId = null
                        orbitController.setPendingInitialPost(resolvedPost)
                        orbitCreateInitialType = "private"
                        showOrbitPeerPickerSheet = true
                    }
                )
            }

            // Dedicated Full-Screen Deep Purple Lives Screen
            if (showWatchLivesSheet) {
                LaunchedEffect(showWatchLivesSheet, orbitConnectedUserIds) {
                    orbitController.loadLiveOpenOrbits(orbitConnectedUserIds)
                }
                LivesScreen(
                    liveStreams = activeLiveStreams,
                    isDarkMode = userProfile.isDarkMode,
                    openOrbits = liveOpenOrbits,
                    isLoadingOpenOrbits = isLoadingLiveOpenOrbits,
                    isDataSaverEnabled = userProfile.isDataSaverEnabled,
                    onJoinOpenOrbit = { item ->
                        megaViewModel.closeWatchLivesSheet()
                        joinLiveOpenOrbitItem(item)
                    },
                    onRefreshOpenOrbits = {
                        orbitController.loadLiveOpenOrbits(orbitConnectedUserIds)
                    },
                    onClose = { megaViewModel.closeWatchLivesSheet() },
                    onSelectLive = { stream -> megaViewModel.joinLiveStream(stream) }
                )
            }

            // Go Live Screen (Camera preview + Title input + Start Live)
            if (showGoLiveScreen) {
                GoLiveScreen(
                    onClose = { megaViewModel.closeGoLiveScreen() },
                    onStartLive = { title, visibility -> megaViewModel.startGoLive(title, visibility) }
                )
            }

            // Live Streaming Room Overlay (Host & Viewer)
            currentLiveStream?.let { liveState ->
                LiveRoomScreen(
                    liveState = liveState,
                    room = liveKitRoom,
                    localVideoTrack = liveKitLocalVideoTrack,
                    remoteVideoTrack = liveKitRemoteVideoTrack,
                    remoteParticipantTiles = liveKitRemoteTiles,
                    comments = liveComments,
                    floatingHearts = floatingHearts,
                    joinRequests = liveJoinRequests,
                    isFrontCamera = liveKitFrontCamera,
                    isMicMuted = liveKitMicMuted,
                    onFlipCamera = { megaViewModel.flipLiveCamera() },
                    onSendComment = { commentText -> megaViewModel.sendLiveComment(commentText) },
                    onSendHeart = { megaViewModel.sendLiveHeart() },
                    onDoubleTapHeart = { xFrac, yFrac ->
                        megaViewModel.sendLiveHeart(tapXFraction = xFrac, tapYFraction = yFrac)
                    },
                    onRequestJoinLive = { megaViewModel.requestJoinLive() },
                    onLeaveCoHost = { megaViewModel.leaveCoHostToViewer() },
                    onToggleCoHostMicMute = { megaViewModel.toggleCoHostMicMute() },
                    onRespondJoinRequest = { request, accept ->
                        megaViewModel.respondToJoinRequest(request, accept)
                    },
                    onShareLive = { megaViewModel.shareCurrentLive() },
                    onEndOrLeaveLive = { megaViewModel.endOrLeaveLiveStream() },
                    onDismissEnded = { megaViewModel.dismissEndedLiveOverlay() }
                )
            }

            // Floating Draggable + Resizable Video Call PiP when minimized
            activeCall?.takeIf { it.isMinimized && it.isVideo }?.let { pipCallState ->
                FloatingCallPiPVideo(
                    callState = pipCallState,
                    room = liveKitRoom,
                    localVideoTrack = liveKitLocalVideoTrack,
                    remoteVideoTrack = liveKitRemoteVideoTrack,
                    onRestore = { megaViewModel.restoreActiveCall() },
                    onEndCall = { megaViewModel.endCall() },
                    modifier = Modifier.zIndex(8500f)
                )
            }

            // Full-screen Voice / Video Call Overlay (LiveKit)
            activeCall?.takeIf { !it.isMinimized }?.let { callState ->
                ActiveCallScreenHost(
                    callState = callState,
                    room = liveKitRoom,
                    localVideoTrack = liveKitLocalVideoTrack,
                    remoteVideoTrack = liveKitRemoteVideoTrack,
                    signalMetrics = liveKitCallSignalMetrics,
                    onToggleMute = { megaViewModel.toggleCallMicMute() },
                    onToggleSpeaker = { megaViewModel.toggleCallSpeaker() },
                    onFlipCamera = { megaViewModel.flipCallCamera() },
                    onSwitchToVideo = { megaViewModel.switchVoiceToVideoCall() },
                    onEndCall = { megaViewModel.endCall() },
                    onMinimize = { megaViewModel.minimizeActiveCall() },
                    onAcceptVideoSwitch = { megaViewModel.acceptVideoSwitchRequest() },
                    onDeclineVideoSwitch = { megaViewModel.declineVideoSwitchRequest() }
                )
            }

            // Full-screen Incoming Call Overlay
            incomingCall?.let { incoming ->
                IncomingCallScreen(
                    incomingCall = incoming,
                    onDecline = { megaViewModel.declineIncomingCall() },
                    onAccept = { megaViewModel.acceptIncomingCall() }
                )
            }

            // Heads-Up Notification Banner displaying the exact uploaded MegaChat Go icon
            MegaHeadsUpNotificationOverlay(
                bannerState = if (showSplashScreen) null else headsUpBanner,
                onOpenChat = navigateToChatRoom,
                onDismiss = {
                    isReplyingToHeadsUp = false
                    MegaNotificationHelper.dismissHeadsUpBanner()
                },
                onQuickReply = { replyChatId, replyMessage ->
                    megaViewModel.sendMessage(
                        chatId = replyChatId,
                        text = replyMessage
                    )
                },
                onReplyingStateChanged = { replying ->
                    isReplyingToHeadsUp = replying
                },
                onOpenProfile = { followerId, followerHandle ->
                    val cleanHandle = followerHandle.removePrefix("@").trim()
                    val matched = peeps.find {
                        it.id == followerId ||
                            (cleanHandle.isNotBlank() && it.handle.removePrefix("@").equals(cleanHandle, ignoreCase = true))
                    }
                    if (matched != null) {
                        navController.navigate(MegaNavRoutes.peepProfileRoute(matched.id)) {
                            launchSingleTop = true
                        }
                    } else if (cleanHandle.isNotBlank()) {
                        navController.navigate("profile/$cleanHandle") {
                            launchSingleTop = true
                        }
                    } else if (followerId.isNotBlank()) {
                        navController.navigate(MegaNavRoutes.peepProfileRoute(followerId)) {
                            launchSingleTop = true
                        }
                    }
                },
                onFollowBack = { fId, fName, fHandle, fAvatar ->
                    megaViewModel.followBackFromNotification(
                        followerUserId = fId,
                        followerName = fName,
                        followerHandle = fHandle,
                        followerAvatar = fAvatar
                    )
                },
                onLikeMessage = { likeChatId, likeMessageId ->
                    megaViewModel.likeLatestMessageFromNotification(likeChatId, likeMessageId)
                },
                onMarkAsRead = { readChatId, readPeerId ->
                    megaViewModel.markChatReadFromNotification(readChatId, readPeerId)
                },
                onMuteChat = { muteChatId, mutePeerId, mutePeerName ->
                    megaViewModel.requestOpenMuteSheet(mutePeerId, muteChatId, mutePeerName)
                },
                onOpenNotificationSettings = {
                    navController.navigate(MegaNavRoutes.ROUTE_NOTIFICATIONS_SETTINGS) {
                        launchSingleTop = true
                    }
                },
                onClearNotification = { notifId ->
                    if (notifId != 0) {
                        runCatching {
                            androidx.core.app.NotificationManagerCompat.from(context).cancel(notifId)
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
            )

            pendingMuteSheetTarget?.let { target ->
                com.example.ui.components.MuteChatSheet(
                    peerName = target.peerName,
                    onDismiss = { megaViewModel.clearPendingMuteSheet() },
                    onConfirmMute = { option ->
                        val untilIso = option.computeMutedUntilIso()
                        megaViewModel.clearPendingMuteSheet()
                        megaViewModel.muteChatPeer(target.peerId, target.peerName, untilIso)
                    }
                )
            }

            // Global celebration popup when user verification activates anywhere in the app
            val celebrationMessage by megaViewModel.verificationCelebrationEvent.collectAsStateWithLifecycle()
            LaunchedEffect(celebrationMessage) {
                if (!celebrationMessage.isNullOrBlank()) {
                    kotlinx.coroutines.delay(5500L)
                    megaViewModel.dismissVerificationCelebration()
                }
            }
            AnimatedVisibility(
                visible = !showSplashScreen && !celebrationMessage.isNullOrBlank() && currentRoute != MegaNavRoutes.ROUTE_VERIFY_P39_PAYMENT,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically(initialOffsetY = { -it }),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically(targetOffsetY = { -it }),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                val isDarkPopup = userProfile.isDarkMode || com.example.ui.theme.LocalIsDarkTheme.current
                val popupTint = if (isDarkPopup) Color(0xFFD8B4FE) else Color(0xFF4A0E8A)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = if (isDarkPopup) 0.dp else 10.dp,
                    border = androidx.compose.foundation.BorderStroke(
                        1.2.dp,
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(Color(0xFF7C3AED), Color(0xFFFF6EC4))
                        )
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .clickable { megaViewModel.dismissVerificationCelebration() }
                        .testTag("global_verified_celebration_popup")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Filled.Verified,
                            contentDescription = "Verified",
                            tint = popupTint,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = celebrationMessage.orEmpty(),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = popupTint,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Offline session check banner (never purges saved account on network failure)
            if (offlineSessionRetryBanner && userProfile.isAuthenticated && !showSplashScreen) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .testTag("offline_session_retry_banner"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Offline — session will re-verify when connected.",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        androidx.compose.material3.TextButton(
                            onClick = { megaViewModel.revalidateSessionOnReconnect() },
                            modifier = Modifier.testTag("offline_session_retry_button")
                        ) {
                            Text("Retry", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Active Phone Recovery / Ringing / Lost Alert Owner Banner
            if ((activeOwnerRecoverySession != null || isRecoveryRinging || activeLostRecoveryOverlay != null) &&
                userProfile.isAuthenticated &&
                !showSplashScreen &&
                activeCall == null &&
                incomingCall == null
            ) {
                Surface(
                    color = Color(0xFF3B0764),
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .testTag("active_phone_recovery_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    isRecoveryRinging -> "Phone Recovery Ring Active"
                                    activeLostRecoveryOverlay != null -> "Lost Phone Alert"
                                    else -> "Phone Recovery active"
                                },
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activeLostRecoveryOverlay?.message
                                    ?: "Sharing live location with trusted recovery.",
                                color = Color(0xFFE9D5FF),
                                fontSize = 11.5.sp,
                                maxLines = 2
                            )
                        }
                        if (isRecoveryRinging) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = { megaViewModel.phoneRecoveryController.stopLoudRingAsOwner() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Silence", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (activeOwnerRecoverySession != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = { megaViewModel.phoneRecoveryController.stopActiveSessionAsOwner() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Stop", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        } else if (activeLostRecoveryOverlay != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            TextButton(
                                onClick = { com.example.recovery.PhoneRecoveryAlertManager.dismissLostOverlay(context) }
                            ) {
                                Text("Dismiss", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // MegaChat Splash Screen on app launch — never covers active/incoming calls or Live Viewer
            AnimatedVisibility(
                visible = showSplashScreen && activeCall == null && incomingCall == null && currentLiveStream == null,
                enter = fadeIn(animationSpec = tween(durationMillis = 150)),
                exit = fadeOut(animationSpec = tween(durationMillis = 240))
            ) {
                MegaSplashScreen(
                    isDarkMode = userProfile.isDarkMode,
                    onDismiss = { showSplashScreen = false }
                )
            }

            // MegaChat Go Christmas Launch Gift Full-Screen Experience
            val isLaunchGiftEligibleOverlay = showLaunchGiftScreen &&
                !showSplashScreen &&
                userProfile.isAuthenticated &&
                !com.example.network.LaunchGiftApi.isOfficialMegaChatAccount(userProfile.handle) &&
                activeCall == null &&
                incomingCall == null &&
                currentLiveStream == null
            AnimatedVisibility(
                visible = isLaunchGiftEligibleOverlay,
                enter = fadeIn(animationSpec = tween(durationMillis = 220)),
                exit = fadeOut(animationSpec = tween(durationMillis = 200))
            ) {
                com.example.ui.screens.ChristmasLaunchGiftScreen(
                    currentThemeId = userProfile.chatTheme,
                    currentChatBubbleId = userProfile.chatBubble,
                    isDarkMode = userProfile.isDarkMode,
                    isOwner = userProfile.isOwner,
                    isAlreadyClaimed = com.example.ui.theme.MegaAppearanceCatalog.isLaunchGiftClaimed(userProfile.launchGiftClaimedAt),
                    onDismiss = { megaViewModel.dismissLaunchGiftScreen() },
                    onClaimAllOnly = { megaViewModel.claimLaunchGiftAllOnly() },
                    onClaimAndApply = { itemId -> megaViewModel.claimLaunchGiftAndApply(itemId) }
                )
            }

            // Global Chat Lock PIN Prompt Dialog & Security Recovery
            chatPendingPinUnlock?.let { targetChat ->
                var enteredPin by remember(targetChat.id) { mutableStateOf("") }
                var pinError by remember(targetChat.id) { mutableStateOf(false) }
                var isForgotPinMode by remember(targetChat.id) { mutableStateOf(false) }
                var securityAnswerInput by remember(targetChat.id) { mutableStateOf("") }
                var securityAnswerError by remember(targetChat.id) { mutableStateOf<String?>(null) }
                var isSecurityAnswerVerified by remember(targetChat.id) { mutableStateOf(false) }
                var newPinInput by remember(targetChat.id) { mutableStateOf("") }
                var confirmNewPinInput by remember(targetChat.id) { mutableStateOf("") }
                var newPinError by remember(targetChat.id) { mutableStateOf<String?>(null) }

                val expectedPin = userProfile.lockedChatPins[targetChat.id]
                val backupQuestion = userProfile.lockedChatBackupQuestions[targetChat.id]
                    ?: userProfile.globalChatLockBackupQuestion

                if (expectedPin.isNullOrBlank()) {
                    LaunchedEffect(targetChat.id) {
                        val id = targetChat.id
                        chatPendingPinUnlock = null
                        megaViewModel.openChatRoom(id)
                        navController.navigate(MegaNavRoutes.chatRoomRoute(id)) {
                            launchSingleTop = true
                        }
                    }
                } else if (!isForgotPinMode) {
                    AlertDialog(
                        onDismissRequest = { chatPendingPinUnlock = null },
                        title = { Text("Unlock ${targetChat.name} 🔒", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Enter the Chat Lock PIN you created for ${targetChat.name} to view messages.",
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = enteredPin,
                                    onValueChange = {
                                        enteredPin = it.filter { ch -> ch.isDigit() }.take(4)
                                        pinError = false
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                                    ),
                                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                    label = { Text("Enter 4-Digit Chat PIN") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("unlock_chat_pin_input")
                                )
                                if (pinError) {
                                    Text(
                                        text = "Incorrect PIN. Please try again.",
                                        fontSize = 12.5.sp,
                                        color = Color(0xFFEF4444),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            isForgotPinMode = true
                                            securityAnswerInput = ""
                                            securityAnswerError = null
                                            isSecurityAnswerVerified = false
                                        },
                                        modifier = Modifier.testTag("unlock_chat_forgot_pin_button")
                                    ) {
                                        Text(
                                            text = "Forgot PIN?",
                                            color = Color(0xFF7C3AED),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    if (enteredPin.isNotBlank() && enteredPin == expectedPin) {
                                        val id = targetChat.id
                                        chatPendingPinUnlock = null
                                        megaViewModel.openChatRoom(id)
                                        navController.navigate(MegaNavRoutes.chatRoomRoute(id)) {
                                            launchSingleTop = true
                                        }
                                    } else {
                                        pinError = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C1D95)),
                                modifier = Modifier.testTag("unlock_chat_confirm_button")
                            ) {
                                Text("Unlock Chat", color = Color.White)
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { chatPendingPinUnlock = null },
                                modifier = Modifier.testTag("unlock_chat_cancel_button")
                            ) {
                                Text("Cancel")
                            }
                        }
                    )
                } else {
                    // Forgot PIN Recovery Flow
                    AlertDialog(
                        onDismissRequest = { chatPendingPinUnlock = null },
                        title = {
                            Text(
                                text = if (isSecurityAnswerVerified) "Reset or Delete PIN 🔑" else "Forgot PIN Recovery 🛡️",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (!isSecurityAnswerVerified) {
                                    Text(
                                        text = "Answer your backup security question to reset, change, or delete your PIN for ${targetChat.name}:",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Surface(
                                        color = Color(0xFF7C3AED).copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "Security Question:",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF7C3AED)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = backupQuestion,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = securityAnswerInput,
                                        onValueChange = {
                                            securityAnswerInput = it
                                            securityAnswerError = null
                                        },
                                        label = { Text("Your Answer") },
                                        placeholder = { Text("e.g. Blue, Purple") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("unlock_chat_security_answer_input")
                                    )
                                    if (securityAnswerError != null) {
                                        Text(
                                            text = securityAnswerError!!,
                                            fontSize = 12.sp,
                                            color = Color(0xFFEF4444),
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.testTag("unlock_chat_security_answer_error")
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Security verified! You can delete this chat lock or create a new 4-digit PIN.",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            val id = targetChat.id
                                            megaViewModel.removeChatLockPin(id)
                                            chatPendingPinUnlock = null
                                            megaViewModel.openChatRoom(id)
                                            navController.navigate(MegaNavRoutes.chatRoomRoute(id)) {
                                                launchSingleTop = true
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("unlock_chat_delete_pin_button")
                                    ) {
                                        Icon(Icons.Filled.LockOpen, contentDescription = null, tint = Color.White)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Delete PIN & Unlock", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        text = "Or Change / Reset PIN:",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    OutlinedTextField(
                                        value = newPinInput,
                                        onValueChange = {
                                            newPinInput = it.filter { c -> c.isDigit() }.take(4)
                                            newPinError = null
                                        },
                                        label = { Text("New 4-Digit PIN") },
                                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("unlock_chat_new_pin_input")
                                    )
                                    OutlinedTextField(
                                        value = confirmNewPinInput,
                                        onValueChange = {
                                            confirmNewPinInput = it.filter { c -> c.isDigit() }.take(4)
                                            newPinError = null
                                        },
                                        label = { Text("Confirm New PIN") },
                                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("unlock_chat_confirm_new_pin_input")
                                    )
                                    if (newPinError != null) {
                                        Text(
                                            text = newPinError!!,
                                            fontSize = 12.sp,
                                            color = Color(0xFFEF4444),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            if (newPinInput.length != 4 || !newPinInput.all { it.isDigit() }) {
                                                newPinError = "PIN must be exactly 4 digits."
                                            } else if (newPinInput != confirmNewPinInput) {
                                                newPinError = "PINs do not match."
                                            } else {
                                                val id = targetChat.id
                                                megaViewModel.setChatLockPin(id, newPinInput, backupQuestion, securityAnswerInput)
                                                chatPendingPinUnlock = null
                                                megaViewModel.openChatRoom(id)
                                                navController.navigate(MegaNavRoutes.chatRoomRoute(id)) {
                                                    launchSingleTop = true
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C1D95)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("unlock_chat_update_pin_button")
                                    ) {
                                        Text("Save New PIN & Unlock", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            if (!isSecurityAnswerVerified) {
                                Button(
                                    onClick = {
                                        val storedAnswer = userProfile.lockedChatBackupAnswers[targetChat.id]?.trim()
                                            ?: userProfile.globalChatLockBackupAnswer.trim()
                                        val entered = securityAnswerInput.trim()
                                        if (entered.isNotBlank() && (storedAnswer.isBlank() || entered.equals(storedAnswer, ignoreCase = true) || storedAnswer.contains(entered, ignoreCase = true) || entered.contains(storedAnswer, ignoreCase = true))) {
                                            isSecurityAnswerVerified = true
                                            securityAnswerError = null
                                        } else {
                                            securityAnswerError = "Incorrect answer. Please check your spelling and try again."
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C1D95)),
                                    modifier = Modifier.testTag("unlock_chat_verify_security_button")
                                ) {
                                    Text("Verify Answer", color = Color.White)
                                }
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    isForgotPinMode = false
                                    isSecurityAnswerVerified = false
                                    securityAnswerError = null
                                },
                                modifier = Modifier.testTag("unlock_chat_back_to_pin_button")
                            ) {
                                Text("Back to PIN")
                            }
                        }
                    )
                }
            }
        }
        pendingLockedReminderUnlock?.let { req ->
            com.example.ui.components.ChatLockPinKeypadDialog(
                mode = com.example.ui.components.PinKeypadMode.VERIFY_CURRENT,
                targetPeerName = req.peerName,
                settings = chatLockSettings,
                showBiometricButton = com.example.network.BiometricUnlockHelper.isAvailable(context) &&
                    com.example.network.ChatLockLocalPrefs.isBiometricEnabled(context),
                onBiometricClick = {
                    val fragAct = context.findActivity() as? androidx.fragment.app.FragmentActivity
                    if (fragAct != null) {
                        com.example.network.BiometricUnlockHelper.showPrompt(
                            activity = fragAct,
                            title = "Unlock chat",
                            subtitle = req.peerName,
                            onSuccess = {
                                pendingLockedReminderUnlock = null
                                megaViewModel.markPeerUnlockedForSession(req.peerId)
                                megaViewModel.setPendingJumpToMessage(req.messageId)
                                megaViewModel.openChatRoom(req.chatId)
                                navController.navigate(MegaNavRoutes.chatRoomRoute(req.chatId)) {
                                    launchSingleTop = true
                                }
                            },
                            onFallbackToPin = {}
                        )
                    }
                },
                onPinVerified = {
                    pendingLockedReminderUnlock = null
                    megaViewModel.markPeerUnlockedForSession(req.peerId)
                    megaViewModel.setPendingJumpToMessage(req.messageId)
                    megaViewModel.openChatRoom(req.chatId)
                    navController.navigate(MegaNavRoutes.chatRoomRoute(req.chatId)) {
                        launchSingleTop = true
                    }
                },
                onDismiss = { pendingLockedReminderUnlock = null }
            )
        }
        }
    }
}

@Composable
fun MegaSplashScreen(
    isDarkMode: Boolean,
    onDismiss: () -> Unit
) {
    var activeLoadingDot by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(260)
            activeLoadingDot = (activeLoadingDot + 1) % 3
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF3B0582))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("mega_splash_screen")
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centered exact MegaChat app icon
            Image(
                painter = painterResource(id = R.drawable.megachat_white_bubble_purple_bolt_icon_1790579095122),
                contentDescription = "MegaChat Go App Icon",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(108.dp)
                    .shadow(12.dp, RoundedCornerShape(26.dp))
                    .clip(RoundedCornerShape(26.dp))
                    .testTag("mega_splash_center_icon")
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 3 crisp white loading dots on Deep Purple splash background
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("mega_splash_loading_dots")
            ) {
                for (dotIndex in 0 until 3) {
                    val isCurrentDot = activeLoadingDot == dotIndex
                    val dotAlpha = when {
                        isCurrentDot -> 1.0f
                        (dotIndex + 1) % 3 == activeLoadingDot -> 0.72f
                        else -> 0.4f
                    }
                    Box(
                        modifier = Modifier
                            .size(if (isCurrentDot) 10.dp else 9.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = dotAlpha))
                            .testTag("mega_splash_dot_$dotIndex")
                    )
                }
            }
        }

        // Bottom Brand Signature Footer: "from" on top of the icon and "Lyno"
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .testTag("mega_splash_from_lyno_footer")
        ) {
            Text(
                text = "from",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.testTag("mega_splash_from_text")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.testTag("mega_splash_lyno_brand_row")
            ) {
                WhatsAppStyleBoltBubbleIcon(
                    size = 24.dp,
                    strokeColor = Color.White,
                    boltColor = Color(0xFFFDE047),
                    modifier = Modifier.testTag("mega_splash_lyno_footer_icon")
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "Lyno",
                    fontFamily = InterFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.testTag("mega_splash_lyno_text")
                )
            }
        }
    }
}

private suspend fun <T> com.google.android.gms.tasks.Task<T>.await(): T = kotlin.coroutines.suspendCoroutine { cont ->
    addOnCompleteListener { task ->
        if (task.isSuccessful) {
            cont.resumeWith(Result.success(task.result))
        } else {
            cont.resumeWith(Result.failure(task.exception ?: RuntimeException("Task failed")))
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

