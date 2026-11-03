package com.example

import android.content.Intent
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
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
import com.megachatgo.data.EncryptedPrefs
import com.example.ui.components.ActiveCallOverlay
import com.example.ui.components.LocalChatFontSize
import com.example.ui.components.LocalHideReadReceipts
import com.example.ui.components.LocalOnMentionClick
import com.example.ui.components.MegaBottomNavigationBar
import com.example.ui.components.MegaHeadsUpNotificationOverlay
import com.example.ui.components.MegaNotificationHelper
import com.example.ui.components.StoryViewerOverlay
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
import com.example.ui.screens.LynoChatBubbleBoltIcon
import com.example.ui.screens.WhatsAppStyleBoltBubbleIcon
import com.example.ui.screens.MegaSearchScreen
import com.example.ui.screens.NotificationsSettingsScreen
import com.example.ui.screens.PeepsScreen
import com.example.ui.screens.PrivacySettingsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StorageAndDataSettingsScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MegaChatGoTheme
import com.example.viewmodel.MegaBottomTab
import com.example.viewmodel.MegaViewModel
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
    const val ROUTE_NOTIFICATIONS_SETTINGS = "notifications_settings"
    const val ROUTE_STORAGE_SETTINGS = "storage_settings"
    const val ROUTE_LANGUAGE_SETTINGS = "language_settings"
    const val ROUTE_HELP_SETTINGS = "help_settings"
    const val ROUTE_INVITE_FRIEND = "invite_friend"
    const val ROUTE_EDIT_PROFILE = "edit_profile"
    const val ROUTE_ACCOUNTS = "accounts"
    const val ROUTE_PEEP_PROFILE = "peep_profile/{peepId}"
    const val ROUTE_SEARCH = "search"

    fun chatRoomRoute(chatId: String): String = "chat/$chatId"
    fun peepProfileRoute(peepId: String): String = "peep_profile/$peepId"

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

class MainActivity : ComponentActivity() {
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

    override fun onStart() {
        super.onStart()
        megaViewModel.startPresenceTracking()
    }

    override fun onStop() {
        super.onStop()
        megaViewModel.setUserRecentlyLeft()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.decorView.importantForContentCapture =
                View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        }
        MegaNotificationHelper.ensureChannels(this)
        
        // Start Foreground Service to keep notification system alive
        val serviceIntent = Intent(this, com.example.services.NotificationForegroundService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
        
        MegaNotificationHelper.postSampleNotification(
            context = this,
            senderName = "MegaChat Go",
            messageText = "Live activity & mentions listener active ⚡",
            notificationId = 1001,
            categoryLabel = "System Service",
            showInAppHeadsUp = false,
            isOngoing = true
        )
        val initialDeepLink = intent?.data?.toString()
        setContent {
            MegaChatGoApp(megaViewModel = megaViewModel, initialDeepLink = initialDeepLink)
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val deepLink = intent.data?.toString()
        if (!deepLink.isNullOrBlank()) {
            megaViewModel.handleDeepLink(deepLink)
        }
    }
}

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
fun NoInternetScreen(onRetry: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "offline_anim")
    val pulseAnim by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = Color(0xFF0F0A1E)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF9333EA).copy(alpha = pulseAnim * 0.4f), // Purple
                            Color(0xFF3B82F6).copy(alpha = pulseAnim * 0.3f), // Blue
                            Color(0xFFEAB308).copy(alpha = pulseAnim * 0.2f), // Yellow
                            Color(0xFF22C55E).copy(alpha = pulseAnim * 0.2f), // Green
                            Color(0xFF0F0A1E)
                        )
                    )
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.15f),
                    modifier = Modifier.size(96.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "No Internet connection try again later",
                    fontSize = 20.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = androidx.compose.ui.graphics.Color.White,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Please check your network connection and try again.",
                    fontSize = 14.sp,
                    color = androidx.compose.ui.graphics.Color(0xFFA59AB8),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF9333EA)),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(50.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Info, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Try Again", color = androidx.compose.ui.graphics.Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
fun MegaChatGoApp(
    megaViewModel: MegaViewModel = viewModel(),
    navController: NavHostController = rememberNavController(),
    initialDeepLink: String? = null
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    var isConnected by remember { mutableStateOf(hasInternetConnection(context)) }

    if (!isConnected) {
        NoInternetScreen(onRetry = {
            isConnected = hasInternetConnection(context)
        })
        return
    }

    val selectedTab by megaViewModel.selectedTab.collectAsStateWithLifecycle()
    val refreshingTabs by megaViewModel.refreshingTabs.collectAsStateWithLifecycle()
    val activeChatId by megaViewModel.activeChatId.collectAsStateWithLifecycle()
    val showAuthScreen by megaViewModel.showAuthScreen.collectAsStateWithLifecycle()
    val userProfile by megaViewModel.userProfile.collectAsStateWithLifecycle()
    val savedAccounts by megaViewModel.savedAccounts.collectAsStateWithLifecycle()

    val appPrefs = remember(context) {
        context.getSharedPreferences("megachat_app_prefs", android.content.Context.MODE_PRIVATE)
    }
    val hasPromptedNotification = remember {
        mutableStateOf(appPrefs.getBoolean("has_prompted_notification_permission", false))
    }
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        appPrefs.edit().putBoolean("has_prompted_notification_permission", true).apply()
        hasPromptedNotification.value = true
        if (isGranted) {
            megaViewModel.showToast("Notifications enabled! 🔔")
            MegaNotificationHelper.postAppNotification(
                context = context,
                title = "Lyno • MegaChat Go",
                message = "Connected • You're online ⚡",
                channelId = MegaNotificationHelper.CHANNEL_GENERAL,
                notificationId = 1001,
                showInAppHeadsUp = false
            )
        }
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
                
                // Save push notification subscription to Supabase push_subscriptions table
                com.example.network.SupabaseClient.initPushNotifications(context, uid)
                
                // Heartbeat every 20 seconds
                while (true) {
                    delay(20000)
                    megaViewModel.setOnlineStatus(uid)
                }
            }
        }
    }
    val messageRequests by megaViewModel.messageRequests.collectAsStateWithLifecycle()
    val stories by megaViewModel.stories.collectAsStateWithLifecycle()
    val channels by megaViewModel.channels.collectAsStateWithLifecycle()
    val peeps by megaViewModel.peeps.collectAsStateWithLifecycle()
    val updatePosts by megaViewModel.updatePosts.collectAsStateWithLifecycle()
    val postComments by megaViewModel.postComments.collectAsStateWithLifecycle()
    val activityNotifications by megaViewModel.activityNotifications.collectAsStateWithLifecycle()
    val activeMessages by megaViewModel.activeChatMessages.collectAsStateWithLifecycle()
    val followerIds by megaViewModel.followerIds.collectAsStateWithLifecycle()

    val chatSearchQuery by megaViewModel.chatSearchQuery.collectAsStateWithLifecycle()
    val channelSearchQuery by megaViewModel.channelSearchQuery.collectAsStateWithLifecycle()
    val chatDrafts by megaViewModel.chatDrafts.collectAsStateWithLifecycle()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as android.app.Activity).window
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
    val activeCall by megaViewModel.activeCall.collectAsStateWithLifecycle()
    val toastMessage by megaViewModel.toastMessage.collectAsStateWithLifecycle()
    val aiSummaryText by megaViewModel.aiSummaryDialogText.collectAsStateWithLifecycle()
    val headsUpBanner by MegaNotificationHelper.activeHeadsUpBanner.collectAsStateWithLifecycle()
    var isReplyingToHeadsUp by remember { mutableStateOf(false) }

    var chatPendingPinUnlock by remember { mutableStateOf<ChatThreadEntity?>(null) }

    LaunchedEffect(headsUpBanner, isReplyingToHeadsUp) {
        if (headsUpBanner != null && !isReplyingToHeadsUp) {
            delay(4500)
            if (!isReplyingToHeadsUp) {
                MegaNotificationHelper.dismissHeadsUpBanner()
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Splash Screen shown when the app opens, then transitions to the main app
    var showSplashScreen by remember { mutableStateOf(true) }
    LaunchedEffect(showSplashScreen) {
        if (showSplashScreen) {
            delay(2500)
            showSplashScreen = false
        }
    }

    val initialStartDestination = remember {
        val lastScreen = EncryptedPrefs(context).get("last_screen")
        if (lastScreen == "logged-in-accounts") {
            MegaNavRoutes.ROUTE_ACCOUNTS
        } else if (userProfile.isAuthenticated) {
            MegaNavRoutes.ROUTE_UPDATES
        } else {
            MegaNavRoutes.ROUTE_AUTH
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
                    }
                }
            }
        }
    }

    val totalUnreadChats = remember(mainChats) {
        mainChats.sumOf { it.unreadCount }
    }

    // Bottom Navigation visibility state on the Updates screen:
    // - Hides when user scrolls up (swipes up through content) and stays hidden even when lifting hand
    // - Appears again only when user scrolls back down (swipes down / scrolls toward top)
    var isBottomNavVisible by remember { mutableStateOf(true) }
    var isSubScreenFullScreen by remember { mutableStateOf(false) }

    val isFullScreenDestination = isSubScreenFullScreen ||
        currentRoute == MegaNavRoutes.ROUTE_CHAT_ROOM ||
        currentRoute == MegaNavRoutes.ROUTE_CHAT ||
        currentRoute == MegaNavRoutes.ROUTE_AUTH ||
        currentRoute == MegaNavRoutes.ROUTE_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_ACCOUNT_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_PRIVACY_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_CHATS_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_NOTIFICATIONS_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_STORAGE_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_LANGUAGE_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_HELP_SETTINGS ||
        currentRoute == MegaNavRoutes.ROUTE_INVITE_FRIEND ||
        currentRoute == MegaNavRoutes.ROUTE_ACCOUNTS ||
        currentRoute == MegaNavRoutes.ROUTE_EDIT_PROFILE ||
        currentRoute == MegaNavRoutes.ROUTE_SEARCH

    LaunchedEffect(initialDeepLink) {
        if (!initialDeepLink.isNullOrBlank()) {
            megaViewModel.handleDeepLink(initialDeepLink)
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

    val navigateToTab: (MegaBottomTab) -> Unit = { tab ->
        isBottomNavVisible = true
        isSubScreenFullScreen = false
        // When user taps Updates icon (or re-taps current tab), refresh with loading skeletons
        if (tab == MegaBottomTab.UPDATES || tab == activeTab) {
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
                    saveState = tab != MegaBottomTab.UPDATES
                }
                launchSingleTop = true
                restoreState = tab != MegaBottomTab.UPDATES
            }
        }
    }

    val navigateToChatRoom: (String) -> Unit = { chatId ->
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

    val navigateToAuth: () -> Unit = {
        megaViewModel.setShowAuthScreen(true)
        navController.navigate(MegaNavRoutes.ROUTE_AUTH) {
            launchSingleTop = true
        }
    }

    val onMentionClickAction: (String) -> Unit = { handle ->
        val cleanHandle = handle.removePrefix("@").lowercase()
        val foundPeep = peeps.find { it.handle.removePrefix("@").lowercase() == cleanHandle }
        if (foundPeep != null) {
            val isSelf = foundPeep.id == "self_user" ||
                foundPeep.handle.removePrefix("@").equals(userProfile.handle.removePrefix("@"), ignoreCase = true)
            if (isSelf) {
                megaViewModel.selectTab(MegaBottomTab.PROFILE)
                navController.navigate(MegaNavRoutes.ROUTE_PROFILE) {
                    launchSingleTop = true
                }
            } else {
                navController.navigate(MegaNavRoutes.peepProfileRoute(foundPeep.id)) {
                    launchSingleTop = true
                }
            }
        } else {
            megaViewModel.showToast("Profile @$cleanHandle")
        }
    }
    var showGlobalNotificationsScreen by rememberSaveable { mutableStateOf(false) }

    if (showGlobalNotificationsScreen) {
        MegaNotificationsScreen(
            notifications = activityNotifications,
            posts = updatePosts,
            peeps = peeps,
            userProfile = userProfile,
            postComments = postComments,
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
            onOpenWave = { _ ->
                showGlobalNotificationsScreen = false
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
            onBack = { showGlobalNotificationsScreen = false }
        )
        return
    }

    MegaChatGoTheme(darkTheme = userProfile.isDarkMode) {
        CompositionLocalProvider(
            LocalHideReadReceipts provides userProfile.hideReadReceipts,
            LocalChatFontSize provides userProfile.chatFontSize,
            LocalAppLanguage provides AppLanguage.fromCodeOrName(userProfile.appLanguageCode),
            LocalOnMentionClick provides onMentionClickAction
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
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
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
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
                            onSelectTab = navigateToTab
                        )
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = initialStartDestination,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    // Updates View (Default landing screen after splash screen)
                    val renderUpdatesHome: @Composable () -> Unit = {
                        UpdatesScreen(
                            stories = stories,
                            posts = updatePosts,
                            peeps = peeps,
                            savedAccounts = savedAccounts,
                            userProfile = userProfile,
                            postComments = postComments,
                            activityNotifications = activityNotifications,
                            isRefreshing = MegaBottomTab.UPDATES in refreshingTabs,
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
                                megaViewModel.createUpdatePost(txt, loc, photo, img)
                            },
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
                                megaViewModel.addNewStory(
                                    caption = post.contentText,
                                    location = post.location,
                                    customImageResOrUri = post.imageResName,
                                    audience = userProfile.storyPrivacy
                                )
                                megaViewModel.showToast("Added post to your story 📸")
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
                            onOpenSearchScreen = {
                                navController.navigate(MegaNavRoutes.ROUTE_SEARCH) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenStoryById = { megaViewModel.openStoryById(it) },
                            onSubScreenFullScreenChanged = { isSubFullScreen ->
                                isSubScreenFullScreen = isSubFullScreen
                            }
                        )
                    }

                    // Chats View
                    val renderChatsHome: @Composable () -> Unit = {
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
                            onRefresh = { megaViewModel.triggerTabRefresh(MegaBottomTab.CHATS) },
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
                            onCreateChatOrGroup = { n, h, isGroup, photoUri, groupAbout ->
                                megaViewModel.createNewChatOrGroup(n, h, isGroup, photoUri, groupAbout)
                            },
                            onAddPeep = { n, h, c, b -> megaViewModel.addNewPeepCustom(n, h, c, b) },
                            onAcceptRequest = { megaViewModel.acceptMessageRequest(it) },
                            onDeclineRequest = { megaViewModel.declineOrDeleteChat(it) },
                            onToggleDataSaver = { megaViewModel.toggleDataSaver() },
                            onToggleDarkMode = { megaViewModel.toggleDarkMode() },
                            onMarkAllRead = { megaViewModel.markAllRead() },
                            onOpenAuthScreen = navigateToAuth,
                            onSetChatLockPin = { chatId, pin, q, a -> megaViewModel.setChatLockPin(chatId, pin, q, a) },
                            onSubScreenFullScreenChanged = { isSubFullScreen ->
                                isSubScreenFullScreen = isSubFullScreen
                            },
                            onDeleteChat = { chatId ->
                                megaViewModel.declineOrDeleteChat(chatId)
                            },
                            onViewPeep = { peepId ->
                                navController.navigate(MegaNavRoutes.peepProfileRoute(peepId)) {
                                    launchSingleTop = true
                                }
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
                            userProfile = userProfile,
                            peeps = peeps,
                            chatDrafts = chatDrafts,
                            onOpenNotificationsScreen = { showGlobalNotificationsScreen = true }
                        )
                    }

                    composable(MegaNavRoutes.ROUTE_HOME) {
                        renderUpdatesHome()
                    }

                    composable(MegaNavRoutes.ROUTE_CHATS) {
                        renderChatsHome()
                    }

                    // Updates View
                    composable(MegaNavRoutes.ROUTE_UPDATES) {
                        renderUpdatesHome()
                    }

                    // Search View (Supabase Registered Accounts + MegaChat Go Posts 3-column grid + Post Detail with Comments)
                    composable(MegaNavRoutes.ROUTE_SEARCH) {
                        MegaSearchScreen(
                            peeps = peeps,
                            savedAccounts = savedAccounts,
                            posts = updatePosts,
                            userProfile = userProfile,
                            postComments = postComments,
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
                            onOpenNotificationsScreen = { showGlobalNotificationsScreen = true }
                        )
                    }

                    // Peeps View
                    composable(MegaNavRoutes.ROUTE_PEEPS) {
                        PeepsScreen(
                            peeps = peeps,
                            stories = stories,
                            userProfile = userProfile,
                            searchQuery = peepSearchQuery,
                            isRefreshing = MegaBottomTab.PEEPS in refreshingTabs,
                            onRefresh = { megaViewModel.triggerTabRefresh(MegaBottomTab.PEEPS) },
                            onSearchQueryChange = { megaViewModel.setPeepSearchQuery(it) },
                            onToggleAddPeep = { megaViewModel.toggleAddPeep(it) },
                            onAddCustomPeep = { n, h, c, b -> megaViewModel.addNewPeepCustom(n, h, c, b) },
                            onMessagePeep = navigateToChatRoom,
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
                            onOpenNotificationsScreen = { showGlobalNotificationsScreen = true }
                        )
                    }

                    // Peep Profile View (opened when user taps a peep on the Peeps screen: no Edit Profile button, no Settings icon, shows Follow/Unfollow + Message buttons)
                    composable(
                        route = MegaNavRoutes.ROUTE_PEEP_PROFILE,
                        arguments = listOf(navArgument("peepId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val requestedPeepId = backStackEntry.arguments?.getString("peepId")
                        val currentContext = LocalContext.current
                        val targetPeep = peeps.find {
                            it.id == requestedPeepId ||
                                it.handle.removePrefix("@").equals(requestedPeepId?.removePrefix("peep_"), ignoreCase = true)
                        } ?: peeps.firstOrNull()

                        var followersCount by remember(requestedPeepId) {
                            val cached = requestedPeepId?.let { com.example.data.FollowCache.get(currentContext, it) }
                            mutableStateOf<Long?>(cached?.followers)
                        }
                        var followingCount by remember(requestedPeepId) {
                            val cached = requestedPeepId?.let { com.example.data.FollowCache.get(currentContext, it) }
                            mutableStateOf<Long?>(cached?.following)
                        }
                        
                        LaunchedEffect(requestedPeepId) {
                            requestedPeepId?.let { id ->
                                com.example.data.FollowCache.get(currentContext, id)?.let { cached ->
                                    followersCount = cached.followers
                                    followingCount = cached.following
                                }
                                followersCount = megaViewModel.getFollowersCount(id)
                                followingCount = megaViewModel.getFollowingCount(id)
                            }
                        }

                        ProfileScreen(
                            profile = userProfile,
                            posts = updatePosts,
                            allPeeps = peeps,
                            postComments = postComments,
                            isRefreshing = false,
                            onRefresh = {},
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
                                navigateToChatRoom(peepToMessage.linkedChatId)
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
                            onSubScreenFullScreenChanged = { isSubFullScreen ->
                                isSubScreenFullScreen = isSubFullScreen
                            },
                            followersCount = followersCount,
                            followingCount = followingCount,
                            followerIds = followerIds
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
                        }

                        ProfileScreen(
                            profile = userProfile,
                            posts = updatePosts,
                            allPeeps = peeps,
                            postComments = postComments,
                            isRefreshing = MegaBottomTab.PROFILE in refreshingTabs,
                            onRefresh = { megaViewModel.triggerTabRefresh(MegaBottomTab.PROFILE) },
                            onUpdateProfile = { n, h, c, b -> megaViewModel.updateProfile(n, h, c, b) },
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
                            onToggleDarkMode = { megaViewModel.toggleDarkMode() },
                            onToggleDataSaver = { megaViewModel.toggleDataSaver() },
                            onOpenAuthScreen = navigateToAuth,
                            onToggleFollowPeep = { peepToToggle ->
                                megaViewModel.toggleAddPeep(peepToToggle)
                            },
                            onMessagePeep = { peepToMessage ->
                                navigateToChatRoom(peepToMessage.linkedChatId)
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
                                megaViewModel.createUpdatePost(
                                    content = content,
                                    location = location,
                                    includePhoto = includePhoto,
                                    customImageResOrUri = imageResOrUri
                                )
                            },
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
                            onSubScreenFullScreenChanged = { isSubFullScreen ->
                                isSubScreenFullScreen = isSubFullScreen
                            },
                            followersCount = followersCount,
                            followingCount = followingCount,
                            followerIds = followerIds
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
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_PROFILE)
                                }
                            }
                        )
                    }

                    // Settings View
                    composable(MegaNavRoutes.ROUTE_SETTINGS) {
                        SettingsScreen(
                            profile = userProfile,
                            savedAccounts = savedAccounts,
                            onSwitchAccount = { account ->
                                megaViewModel.switchToAccount(account)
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
                            onOpenAuthScreen = navigateToAuth,
                            onLogout = {
                                megaViewModel.logoutCurrentAccount()
                                navController.navigate(MegaNavRoutes.ROUTE_ACCOUNTS) {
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

                    // Account Settings View (Login and security: Passkeys, Email address, Two-step verification)
                    composable(MegaNavRoutes.ROUTE_ACCOUNT_SETTINGS) {
                        AccountSettingsScreen(
                            profile = userProfile,
                            onOpenAuthScreen = navigateToAuth,
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            }
                        )
                    }

                    // Privacy Settings View (Read receipts, Chat lock, Profile picture, Story, Groups)
                    composable(MegaNavRoutes.ROUTE_PRIVACY_SETTINGS) {
                        PrivacySettingsScreen(
                            profile = userProfile,
                            chats = mainChats,
                            peeps = peeps,
                            onSetHideReadReceipts = { megaViewModel.setHideReadReceipts(it) },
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
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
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
                            onSetHideReadReceipts = { megaViewModel.setHideReadReceipts(it) },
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
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
                                }
                            }
                        )
                    }

                    // Storage and Data Settings View (Full-screen Data Saver, Network Usage, Media Upload Quality, Auto Download Quality)
                    composable(MegaNavRoutes.ROUTE_STORAGE_SETTINGS) {
                        StorageAndDataSettingsScreen(
                            profile = userProfile,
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
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(MegaNavRoutes.ROUTE_SETTINGS)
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

                    // Full-screen Invite a friend View (Share link https://mc.<logged_in_name> + top-right contact search)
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
                        LoggedInAccountsScreen(
                            currentProfile = userProfile,
                            savedAccounts = savedAccounts,
                            onSelectAccount = { account ->
                                megaViewModel.switchToAccount(account)
                                megaViewModel.selectTab(MegaBottomTab.UPDATES)
                                navController.navigate(MegaNavRoutes.ROUTE_UPDATES) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onRemoveAccount = { accountId ->
                                megaViewModel.removeSavedAccount(accountId)
                            },
                            onAddAnotherAccount = navigateToAuth,
                            onCreateNewAccount = { name, handle, email, city, bio, avatarRes ->
                                megaViewModel.createNewAccount(name, handle, email, city, bio, avatarRes)
                            },
                            onWireSignupFinalStep = { ctx, emailState, passwordState, firstNameState, lastNameState, dobState, countryState, genderState, avatarUrl, onSuccess ->
                                megaViewModel.wireSignupFinalStep(
                                    context = ctx,
                                    email = emailState, // from Screen 1
                                    password = passwordState,
                                    firstName = firstNameState, // Tebogo
                                    lastName = lastNameState, // Seroke
                                    dob_dd_mm_yyyy = dobState, // 15-08-2000
                                    country = countryState, // Botswana
                                    gender = genderState,
                                    avatarUrl = avatarUrl // from immediate picture upload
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
                        val resolvedChat = remember(mainChats, messageRequests, peeps, savedAccounts, requestedChatId, activeChatId) {
                            val idToFind = requestedChatId ?: activeChatId
                            val rawChat = (mainChats + messageRequests).find { it.id == idToFind }
                                ?: peeps.find { it.linkedChatId == idToFind || it.id == idToFind }?.let { peep ->
                                    com.example.data.ChatThreadEntity(
                                        id = idToFind ?: peep.linkedChatId,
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
                                ?: mainChats.firstOrNull()

                            if (rawChat != null && !rawChat.isGroup && !rawChat.isAiBot) {
                                val matchedPeep = peeps.find {
                                    it.linkedChatId == rawChat.id ||
                                        it.id == rawChat.id ||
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
                                ?: userProfile.chatBackgroundId
                            Box(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                ChatRoomScreen(
                                    chat = resolvedChat,
                                    viewModel = megaViewModel,
                                    allChats = mainChats,
                                    peeps = peeps,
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
                                    aiSummaryText = aiSummaryText,
                                    onBack = {
                                        megaViewModel.closeChatRoom()
                                        if (!navController.popBackStack()) {
                                            navController.navigate(MegaNavRoutes.ROUTE_HOME)
                                        }
                                    },
                                    onSendMessage = { text, mediaType, mediaTitle, mediaSub, drawable ->
                                        megaViewModel.sendMessage(
                                            chatId = resolvedChat.id,
                                            text = text,
                                            mediaType = mediaType,
                                            mediaTitle = mediaTitle,
                                            mediaSubtitle = mediaSub,
                                            mediaDrawableName = drawable
                                        )
                                    },
                                    onSelectReply = { megaViewModel.setReplyingTo(it) },
                                    onReactMessage = { msgId, emoji -> megaViewModel.reactToMessage(msgId, emoji) },
                                    onDeleteMessage = { msgId -> megaViewModel.deleteMessage(msgId) },
                                    onForwardMessage = { msg, targetChatId -> megaViewModel.forwardMessage(msg, targetChatId) },
                                    onTogglePlayVoiceNote = { msgId -> megaViewModel.togglePlayVoiceNote(msgId) },
                                    onToggleHighThinking = { megaViewModel.toggleHighThinking() },
                                    onSummarizeChat = { megaViewModel.summarizeActiveChatWithGemini() },
                                    onDismissAiSummary = { megaViewModel.dismissAiSummaryDialog() },
                                    onStartVoiceCall = {
                                        megaViewModel.startCall(
                                            chatName = resolvedChat.name,
                                            avatarResName = resolvedChat.avatarResName,
                                            isVideo = false
                                        )
                                    },
                                    onStartVideoCall = {
                                        megaViewModel.startCall(
                                            chatName = resolvedChat.name,
                                            avatarResName = resolvedChat.avatarResName,
                                            isVideo = true
                                        )
                                    },
                                    onWaveOpen = { waveId -> megaViewModel.openWaveRoom(waveId) },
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
                                        val matchedStory = stories.find {
                                            it.userHandle.equals(resolvedChat.handle, ignoreCase = true) ||
                                                it.userName.equals(resolvedChat.name, ignoreCase = true)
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
                                        megaViewModel.setPeepChatTheme(
                                            peepOrChatId = resolvedChat.id,
                                            themeOrImageUri = chosenTheme,
                                            peepIdAlias = resolvedChat.handle
                                        )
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
                            onCompleteAuth = { phone, name, bio, avatar ->
                                megaViewModel.completePhoneAuth(phone, name, bio, avatar) { success ->
                                    if (success) {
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
                            onWireSignupFinalStep = { ctx, emailState, passwordState, firstNameState, lastNameState, dobState, countryState, genderState, avatarUrl, onSuccess ->
                                megaViewModel.wireSignupFinalStep(
                                    context = ctx,
                                    email = emailState, // from Screen 1
                                    password = passwordState,
                                    firstName = firstNameState, // Tebogo
                                    lastName = lastNameState, // Seroke
                                    dob_dd_mm_yyyy = dobState, // 15-08-2000
                                    country = countryState, // Botswana
                                    gender = genderState,
                                    avatarUrl = avatarUrl // from immediate picture upload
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
                            onCancel = {
                                if (userProfile.isAuthenticated) {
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
                }
            }

            // Full-screen Story Viewer Overlay
            activeStory?.let { story ->
                val simulatedStoryViews = remember { mutableStateMapOf<String, List<PeepEntity>>() }
                val currentStoryForViews = activeStory ?: story
                val currentStoryId = currentStoryForViews.id

                val isInChatRoom = currentRoute == MegaNavRoutes.ROUTE_CHAT_ROOM ||
                    currentRoute == MegaNavRoutes.ROUTE_CHAT ||
                    activeChatId != null
                val isSelf = story.userHandle.removePrefix("@").equals(userProfile.handle.removePrefix("@"), ignoreCase = true) ||
                    story.userName.startsWith("You", ignoreCase = true)

                LaunchedEffect(currentStoryId) {
                    if (isSelf && !simulatedStoryViews.containsKey(currentStoryId)) {
                        simulatedStoryViews[currentStoryId] = emptyList()
                        delay(6000L)
                        if (peeps.isNotEmpty()) {
                            simulatedStoryViews[currentStoryId] = peeps.take(2)
                        }
                    }
                }
                val authorStories = stories.filter {
                    if (isSelf) {
                        it.userHandle.equals(userProfile.handle, ignoreCase = true) ||
                            it.userName.startsWith("You", ignoreCase = true)
                    } else {
                        it.userHandle.equals(story.userHandle, ignoreCase = true) ||
                            it.userName.equals(story.userName, ignoreCase = true)
                    }
                }.map {
                    if (!isSelf && story.avatarResName.isNotBlank()) {
                        it.copy(
                            userName = story.userName,
                            userHandle = story.userHandle,
                            avatarResName = story.avatarResName
                        )
                    } else {
                        it
                    }
                }.ifEmpty { listOf(story) }
                val initialIdx = authorStories.indexOfFirst { it.id == story.id }.coerceAtLeast(0)
                val matchedPeep = peeps.find {
                    it.handle.equals(story.userHandle, ignoreCase = true) ||
                        it.name.equals(story.userName, ignoreCase = true)
                }

                StoryViewerOverlay(
                    story = story,
                    allUserStories = authorStories,
                    allStories = if (isInChatRoom) authorStories else stories,
                    initialIndex = initialIdx,
                    onClose = {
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
                        val currentAuthorPeep = peeps.find {
                            it.handle.equals(currentStory.userHandle, ignoreCase = true) ||
                                it.name.equals(currentStory.userName, ignoreCase = true)
                        } ?: matchedPeep
                        val targetChat = currentAuthorPeep?.linkedChatId
                            ?: "chat_${currentStory.userHandle.removePrefix("@").ifBlank { "lesego" }}"
                        megaViewModel.sendMessage(
                            chatId = targetChat,
                            text = replyText,
                            customReplyToId = "story_${currentStory.id}",
                            customReplyToSender = "📸 Replied to ${currentStory.userName}'s story",
                            customReplyToPreview = currentStory.caption.ifBlank { "24h Story • ${currentStory.locationTag}" }
                        )
                        megaViewModel.showToast("✓ Delivered • Replied to ${currentStory.userName}'s story 💬")
                    },
                    isSelfStory = isSelf,
                    currentUserHandle = userProfile.handle,
                    storyViews = if (isSelf) {
                        simulatedStoryViews[currentStoryId] ?: emptyList()
                    } else {
                        emptyList()
                    },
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
                    }
                )
            }

            // Full-screen Voice / Video Call Overlay
            activeCall?.let { callState ->
                ActiveCallOverlay(
                    callState = callState,
                    onEndCall = { megaViewModel.endCall() }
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
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
            )

            // MegaChat Splash Screen on app launch — automatically transitions into the main app
            AnimatedVisibility(
                visible = showSplashScreen,
                enter = fadeIn(animationSpec = tween(durationMillis = 150)),
                exit = fadeOut(animationSpec = tween(durationMillis = 240))
            ) {
                MegaSplashScreen(
                    isDarkMode = userProfile.isDarkMode,
                    onDismiss = { showSplashScreen = false }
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
            .background(Color.White)
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("mega_splash_screen")
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centered exact MegaChat app icon (white bubble + purple bolt; transparent icon is used ONLY for notifications)
            Image(
                painter = painterResource(id = R.drawable.megachat_white_bubble_purple_bolt_icon_1790579095122),
                contentDescription = "MegaChat Go App Icon",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(108.dp)
                    .shadow(10.dp, RoundedCornerShape(26.dp))
                    .clip(RoundedCornerShape(26.dp))
                    .testTag("mega_splash_center_icon")
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 3 deep purple loading dots below the centered icon similar to Facebook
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
                        else -> 0.45f
                    }
                    Box(
                        modifier = Modifier
                            .size(if (isCurrentDot) 10.dp else 9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF3B0582).copy(alpha = dotAlpha))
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
                color = Color(0xFF8E8E93),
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
                    strokeColor = Color(0xFF4B0D96),
                    boltColor = Color(0xFFF59E0B),
                    modifier = Modifier.testTag("mega_splash_lyno_footer_icon")
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "Lyno",
                    fontFamily = InterFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A0B2E),
                    modifier = Modifier.testTag("mega_splash_lyno_text")
                )
            }
        }
    }
}
