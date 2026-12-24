package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.ChatBackgroundStyle
import com.example.data.LanguagePreferencesDataStore
import com.example.data.SavedAccount
import com.example.data.UserProfileState
import com.example.ui.components.ChatBackgroundSettingsSection
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint
import java.util.Locale

private val SettingsPageLightBg = Color(0xFFF3F2F7)
private val BadgeVibrantPurple = Color(0xFF7C3AED)
private val BadgeDeepIndigo = Color(0xFF340B63)
private val ChevronGray = Color(0xFFC4C4C8)

private enum class ActiveSettingsSheet {
    CHATS,
    HELP
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    profile: UserProfileState,
    savedAccounts: List<SavedAccount> = emptyList(),
    onSwitchAccount: (SavedAccount) -> Unit = {},
    onToggleDarkMode: () -> Unit,
    onToggleDataSaver: () -> Unit,
    onSelectChatBackground: (String) -> Unit = {},
    onOpenEditProfileScreen: () -> Unit = {},
    onOpenAccountScreen: (() -> Unit)? = null,
    onOpenPrivacyScreen: (() -> Unit)? = null,
    onOpenChatsScreen: (() -> Unit)? = null,
    onOpenNotificationsScreen: (() -> Unit)? = null,
    onOpenStorageAndDataScreen: (() -> Unit)? = null,
    onOpenLanguageScreen: (() -> Unit)? = null,
    onSelectLanguage: (String) -> Unit = {},
    onOpenHelpScreen: (() -> Unit)? = null,
    onOpenInviteFriendScreen: (() -> Unit)? = null,
    onOpenVerificationInsightScreen: (() -> Unit)? = null,
    onOpenGetVerifiedScreen: () -> Unit = {},
    onOpenProfile: ((String) -> Unit)? = null,
    onOpenOwnerReportsScreen: (() -> Unit)? = null,
    onOpenOwnerInsightsScreen: (() -> Unit)? = null,
    unseenImpersonationReportsCount: Int = 0,
    onOwnerReportsOpened: (() -> Unit)? = null,
    isOwnerToolsVisible: Boolean = profile.isOwner,
    onUserUnbanned: ((String) -> Unit)? = null,
    onOpenAuthScreen: () -> Unit,
    onLogout: (() -> Unit)? = null,
    onOpenAppearanceScreen: (() -> Unit)? = null,
    launchGiftSettings: com.example.network.LaunchGiftSettings? = null,
    onLaunchGiftSettingsUpdated: (com.example.network.LaunchGiftSettings) -> Unit = {},
    officialProfile: com.example.network.OfficialProfile? = null,
    officialSettings: com.example.network.OfficialSettings? = null,
    officialAnnouncementsCount: Int = 0,
    onOfficialProfileUpdated: (com.example.network.OfficialProfile) -> Unit = {},
    onOfficialSettingsUpdated: (com.example.network.OfficialSettings) -> Unit = {},
    onOpenOfficialChat: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dataStoreLangCode by LanguagePreferencesDataStore
        .observeLanguageCode(context)
        .collectAsStateWithLifecycle(initialValue = profile.appLanguageCode)
    val activeAmbientLang = com.example.data.LocalAppLanguage.current
    var localLanguageCode by remember(activeAmbientLang.code, profile.appLanguageCode) {
        mutableStateOf(activeAmbientLang.code.ifBlank { profile.appLanguageCode.ifBlank { "en" } })
    }
    LaunchedEffect(dataStoreLangCode) {
        if (dataStoreLangCode.isNotBlank() && localLanguageCode.isBlank()) {
            localLanguageCode = dataStoreLangCode
        }
    }
    val currentLanguage = activeAmbientLang
    val s = currentLanguage.localizedStrings

    var activeSheet by remember { mutableStateOf<ActiveSettingsSheet?>(null) }
    var showInlineAccountSettings by remember { mutableStateOf(false) }
    var showInlinePrivacySettings by remember { mutableStateOf(false) }
    var showInlineChatsSettings by remember { mutableStateOf(false) }
    var showInlineNotificationsSettings by remember { mutableStateOf(false) }
    var showInlineStorageAndDataSettings by remember { mutableStateOf(false) }
    var showInlineLanguageSettings by remember { mutableStateOf(false) }
    var showInlineHelpSettings by remember { mutableStateOf(false) }
    var showInlineInviteFriendSettings by remember { mutableStateOf(false) }
    var showInlineLoggedInAccounts by remember { mutableStateOf(false) }
    var showInlineVerificationInsight by remember { mutableStateOf(false) }
    var showInlineImpersonationReports by remember { mutableStateOf(false) }
    var showInlineMaintenanceUpdates by remember { mutableStateOf(false) }
    var showInlineLaunchGiftSettings by remember { mutableStateOf(false) }
    var showInlineOfficialManagement by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }

    val showOwnerAdmin = profile.isOwner || isOwnerToolsVisible

    if (profile.isOwner && showInlineOfficialManagement) {
        OwnerOfficialManagementScreen(
            isOwner = profile.isOwner,
            isDarkMode = profile.isDarkMode,
            officialProfile = officialProfile ?: com.example.network.OfficialProfile(),
            officialSettings = officialSettings ?: com.example.network.OfficialSettings(),
            totalAnnouncements = officialAnnouncementsCount,
            onProfileUpdated = onOfficialProfileUpdated,
            onSettingsUpdated = onOfficialSettingsUpdated,
            onOpenSendAnnouncement = {
                showInlineOfficialManagement = false
                onOpenOfficialChat?.invoke()
            },
            onBack = { showInlineOfficialManagement = false }
        )
        return
    }

    if (profile.isOwner && showInlineLaunchGiftSettings) {
        OwnerLaunchGiftSettingsScreen(
            isOwner = profile.isOwner,
            isDarkMode = profile.isDarkMode,
            initialSettings = launchGiftSettings,
            onSaved = onLaunchGiftSettingsUpdated,
            onBack = { showInlineLaunchGiftSettings = false }
        )
        return
    }

    if (profile.isOwner && showInlineMaintenanceUpdates) {
        MaintenanceUpdatesScreen(
            isDarkMode = profile.isDarkMode,
            cardBackground = MaterialTheme.colorScheme.surface,
            dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            onBack = { showInlineMaintenanceUpdates = false }
        )
        return
    }

    if (showOwnerAdmin && showInlineImpersonationReports) {
        LaunchedEffect(Unit) {
            onOwnerReportsOpened?.invoke()
        }
        OwnerImpersonationReportsScreen(
            onBack = { showInlineImpersonationReports = false },
            onOpenProfile = onOpenProfile,
            onUserUnbanned = onUserUnbanned,
            onReportsSeen = onOwnerReportsOpened
        )
        return
    }

    if (showInlineLoggedInAccounts) {
        LoggedInAccountsScreen(
            currentProfile = profile,
            savedAccounts = savedAccounts,
            onSelectAccount = { account ->
                onSwitchAccount(account)
                showInlineLoggedInAccounts = false
            },
            onRemoveAccount = {},
            onAddAnotherAccount = onOpenAuthScreen,
            onBack = { showInlineLoggedInAccounts = false }
        )
        return
    }

    if (showInlineAccountSettings) {
        AccountSettingsScreen(
            profile = profile,
            onOpenAuthScreen = onOpenAuthScreen,
            onBack = { showInlineAccountSettings = false }
        )
        return
    }

    if (showInlinePrivacySettings) {
        PrivacySettingsScreen(
            profile = profile,
            onBack = { showInlinePrivacySettings = false }
        )
        return
    }

    if (showInlineChatsSettings) {
        ChatsSettingsScreen(
            profile = profile,
            onToggleDarkMode = onToggleDarkMode,
            onSelectChatBackground = onSelectChatBackground,
            onBack = { showInlineChatsSettings = false }
        )
        return
    }

    if (showInlineNotificationsSettings) {
        NotificationsSettingsScreen(
            profile = profile,
            onBack = { showInlineNotificationsSettings = false }
        )
        return
    }

    if (showInlineStorageAndDataSettings) {
        StorageAndDataSettingsScreen(
            profile = profile,
            onSetDataSaver = { onToggleDataSaver() },
            onBack = { showInlineStorageAndDataSettings = false }
        )
        return
    }

    if (showInlineLanguageSettings) {
        LanguageSettingsScreen(
            profile = profile.copy(appLanguageCode = localLanguageCode),
            onSelectLanguage = { newCode ->
                localLanguageCode = newCode
                onSelectLanguage(newCode)
            },
            onBack = { showInlineLanguageSettings = false }
        )
        return
    }

    if (showInlineHelpSettings) {
        HelpAndFeedbackSettingsScreen(
            profile = profile,
            onBack = { showInlineHelpSettings = false }
        )
        return
    }

    if (showInlineInviteFriendSettings) {
        InviteFriendScreen(
            profile = profile,
            onBack = { showInlineInviteFriendSettings = false }
        )
        return
    }

    if (showInlineVerificationInsight) {
        VerificationInsightScreen(
            profile = profile,
            onOpenGetVerified = {
                showInlineVerificationInsight = false
                onOpenGetVerifiedScreen()
            },
            onBack = { showInlineVerificationInsight = false }
        )
        return
    }

    BackHandler {
        if (showLogoutConfirmDialog) {
            showLogoutConfirmDialog = false
        } else if (activeSheet != null) {
            activeSheet = null
        } else {
            onBack()
        }
    }

    val pageBackground = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.background
    } else {
        SettingsPageLightBg
    }
    val cardBackground = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.surface
    } else {
        Color.White
    }
    val dividerColor = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    } else {
        Color(0xFFEEEEF2)
    }

    val initials = remember(profile.name) {
        profile.name.trim()
            .split("\\s+".toRegex())
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .take(2)
            .ifBlank { "TS" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBackground)
            .testTag("settings_screen")
    ) {
        // Top Header Bar: Left chevron `<` and centered "Settings" title
        Surface(
            color = cardBackground,
            tonalElevation = 0.dp
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(44.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = if (profile.isDarkMode) Color.White else Color(0xFF3A3A3C),
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Text(
                        text = s.settingsTitle,
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .testTag("settings_title")
                    )
                }
                HorizontalDivider(thickness = 0.7.dp, color = dividerColor)
            }
        }

        // Scrollable Grouped Cards List
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. User Profile Card (Circular purple initials/photo avatar + Name + right chevron)
            Surface(
                onClick = onOpenEditProfileScreen,
                color = cardBackground,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_profile_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background( Color(0xFF6D28D9) ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profile.customAvatarUri.isNotBlank()) {
                            if (profile.customAvatarUri.startsWith("drawable://")) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_avatar_kabelo_1790436036130),
                                    contentDescription = profile.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = Uri.parse(profile.customAvatarUri),
                                    contentDescription = profile.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            MegaAvatar(
                                avatarResName = profile.avatarResName,
                                name = profile.name,
                                size = 58.dp,
                                isOnline = false,
                                hasStoryRing = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    com.example.ui.components.OwnerNameBadge(
                        name = profile.name,
                        isVerified = profile.isOwner || (profile.isVerified && !com.example.viewmodel.MegaViewModel.isVerificationExpired(profile.verifiedUntil)),
                        isOwner = profile.isOwner,
                        handle = profile.handle,
                        userId = profile.id,
                        fontFamily = InterFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        badgeSize = 18.dp,
                        badgeLeadingSpacing = 6.dp,
                        modifier = Modifier.weight(1f)
                    )

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Edit Profile",
                        tint = ChevronGray,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (showOwnerAdmin) {
                Text(
                    text = "OWNER ADMINISTRATION",
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4A0E8A),
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
                )
                Surface(
                    color = cardBackground,
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        WhatsAppStyleSettingsRow(
                            title = "Impersonation reports",
                            subtitle = "Review flagged accounts & impersonation queue",
                            badgeColor = Color(0xFF4A0E8A),
                            notificationBadgeCount = if (profile.isOwner) unseenImpersonationReportsCount else 0,
                            iconContent = {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = "Impersonation reports",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            },
                            onClick = {
                                onOwnerReportsOpened?.invoke()
                                if (onOpenOwnerReportsScreen != null) {
                                    onOpenOwnerReportsScreen()
                                } else {
                                    showInlineImpersonationReports = true
                                }
                            },
                            testTag = "settings_row_owner_impersonation_reports"
                        )
                        if (profile.isOwner) {
                            SettingsRowDivider(dividerColor)
                            WhatsAppStyleSettingsRow(
                                title = "Maintenance updates",
                                subtitle = "Maintenance mode & broadcast push",
                                badgeColor = Color(0xFF4A0E8A),
                                iconContent = {
                                    Icon(
                                        imageVector = Icons.Filled.Build,
                                        contentDescription = "Maintenance updates",
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                },
                                onClick = { showInlineMaintenanceUpdates = true },
                                testTag = "settings_row_owner_maintenance_updates"
                            )
                            SettingsRowDivider(dividerColor)
                            val ownerAvatarUrl = profile.avatarResName.trim()
                            var ownerAvatarFailed by remember(ownerAvatarUrl) { mutableStateOf(false) }
                            val hasOwnerAvatar = ownerAvatarUrl.startsWith("http", ignoreCase = true) && !ownerAvatarFailed
                            WhatsAppStyleSettingsRow(
                                title = "MegaChat Insights",
                                subtitle = "Users, revenue, countries and growth",
                                badgeColor = Color(0xFF4A0E8A),
                                iconContent = {
                                    if (hasOwnerAvatar) {
                                        Box(modifier = Modifier.size(40.dp)) {
                                            coil.compose.AsyncImage(
                                                model = ownerAvatarUrl,
                                                contentDescription = "Owner Insights",
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                onError = { ownerAvatarFailed = true },
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                            )
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF4A0E8A))
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.BarChart,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.BarChart,
                                            contentDescription = "MegaChat Insights",
                                            tint = Color.White,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                },
                                onClick = { onOpenOwnerInsightsScreen?.invoke() },
                                testTag = "settings_row_owner_megachat_insights"
                            )
                            SettingsRowDivider(dividerColor)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showInlineOfficialManagement = true }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("settings_row_owner_official_account")
                            ) {
                                com.example.ui.components.OfficialAvatar(
                                    avatarUrl = officialProfile?.avatarUrl.orEmpty(),
                                    size = 40.dp
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = officialProfile?.effectiveName ?: "MegaChat Go",
                                            fontFamily = InterFontFamily,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        com.example.ui.components.OfficialDeepPurpleBadge(
                                            size = 15.dp
                                        )
                                    }
                                    Text(
                                        text = "@megachat-go • Official announcements",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Manage Official MegaChat Go",
                                    tint = ChevronGray,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            SettingsRowDivider(dividerColor)
                            WhatsAppStyleSettingsRow(
                                title = "Launch Gift",
                                subtitle = launchGiftSettings?.formattedRange()?.takeIf { it.isNotBlank() }
                                    ?: "Edit gift claim start and end dates",
                                badgeColor = Color(0xFF4A0E8A),
                                iconContent = {
                                    Icon(
                                        imageVector = Icons.Filled.CardGiftcard,
                                        contentDescription = "Launch Gift",
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                },
                                onClick = { showInlineLaunchGiftSettings = true },
                                testTag = "settings_row_owner_launch_gift"
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (profile.isOwner) {
                val pushDebug by com.example.network.SupabaseClient.pushDebugState.collectAsStateWithLifecycle()
                val formattedLastAttempt = remember(pushDebug.lastAttemptTimeMs) {
                    if (pushDebug.lastAttemptTimeMs <= 0L) {
                        "never"
                    } else {
                        java.text.SimpleDateFormat("HH:mm:ss dd MMM", java.util.Locale.getDefault())
                            .format(java.util.Date(pushDebug.lastAttemptTimeMs))
                    }
                }
                Text(
                    text = "PUSH DEBUG",
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4A0E8A),
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
                )
                Surface(
                    color = cardBackground,
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_card_owner_push_debug")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val debugRows = listOf(
                            "Last source" to pushDebug.lastSource,
                            "Stage reached" to pushDebug.stageReached,
                            "Session" to pushDebug.sessionStatus,
                            "Firebase init" to pushDebug.firebaseInitStatus,
                            "Token length" to (pushDebug.tokenLength?.toString() ?: "none"),
                            "Validation" to pushDebug.validationResult,
                            "Upsert result" to "${pushDebug.upsertHttpCode?.let { "HTTP $it" } ?: "none"} • ${pushDebug.upsertMessage}",
                            "Last attempt" to formattedLastAttempt
                        )
                        debugRows.forEachIndexed { index, (label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(108.dp)
                                )
                                Text(
                                    text = value,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (index < debugRows.lastIndex) {
                                HorizontalDivider(color = dividerColor, thickness = 0.6.dp)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                com.example.network.SupabaseClient.launchPushTokenRegistration(
                                    context = context.applicationContext,
                                    overrideUserId = profile.id.takeIf { it.isNotBlank() },
                                    source = "manual_debug_retry",
                                    force = true
                                )
                            },
                            enabled = !pushDebug.isRunning,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4A0E8A),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_btn_retry_push_reg")
                        ) {
                            Text(
                                text = if (pushDebug.isRunning) "Registering..." else "Retry Push Registration",
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // 2. Group 1 Card: Account, Privacy, Chats, Wallpaper
            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    WhatsAppStyleSettingsRow(
                        title = s.accountTitle,
                        subtitle = s.accountSubtitle,
                        badgeColor = BadgeDeepIndigo,
                        iconContent = {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        },
                        onClick = {
                            if (onOpenAccountScreen != null) {
                                onOpenAccountScreen()
                            } else {
                                showInlineAccountSettings = true
                            }
                        },
                        testTag = "settings_row_account"
                    )
                    SettingsRowDivider(dividerColor)

                    val isInsightActive = profile.isOwner || (profile.isVerified && !com.example.viewmodel.MegaViewModel.isVerificationExpired(profile.verifiedUntil))
                    WhatsAppStyleSettingsRow(
                        title = "Verification insight",
                        subtitle = if (profile.isOwner) "MegaChat Premium • Owner • Forever" else if (isInsightActive) "MegaChat Premium • Active" else "MegaChat Premium • P39 / month",
                        badgeColor = DeepPurpleVerifiedColor,
                        iconContent = {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verification insight",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        },
                        onClick = {
                            if (onOpenVerificationInsightScreen != null) {
                                onOpenVerificationInsightScreen()
                            } else {
                                showInlineVerificationInsight = true
                            }
                        },
                        testTag = "settings_row_verification_insight"
                    )
                    SettingsRowDivider(dividerColor)

                    if (onOpenAppearanceScreen != null) {
                        WhatsAppStyleSettingsRow(
                            title = "Appearance",
                            subtitle = "Chat theme & bubbles",
                            badgeColor = BadgeVibrantPurple,
                            iconContent = {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = "Appearance",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            },
                            onClick = onOpenAppearanceScreen,
                            testTag = "settings_row_appearance"
                        )
                        SettingsRowDivider(dividerColor)
                    }

                    WhatsAppStyleSettingsRow(
                        title = s.privacyTitle,
                        subtitle = s.privacySubtitle,
                        badgeColor = BadgeDeepIndigo,
                        iconContent = {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        },
                        onClick = {
                            if (onOpenPrivacyScreen != null) {
                                onOpenPrivacyScreen()
                            } else {
                                showInlinePrivacySettings = true
                            }
                        },
                        testTag = "settings_row_privacy"
                    )
                    SettingsRowDivider(dividerColor)

                    WhatsAppStyleSettingsRow(
                        title = s.chatsTitle,
                        subtitle = s.chatsSubtitle,
                        badgeColor = BadgeDeepIndigo,
                        iconContent = {
                            Icon(
                                imageVector = Icons.Filled.ChatBubble,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = {
                            if (onOpenChatsScreen != null) {
                                onOpenChatsScreen()
                            } else {
                                showInlineChatsSettings = true
                            }
                        },
                        testTag = "settings_row_chats"
                    )
                }
            }

            // 3. Group 2 Card: Notifications, Storage and data
            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    WhatsAppStyleSettingsRow(
                        title = s.notificationsTitle,
                        subtitle = s.notificationsSubtitle,
                        badgeColor = BadgeDeepIndigo,
                        iconContent = {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onClick = {
                            if (onOpenNotificationsScreen != null) {
                                onOpenNotificationsScreen()
                            } else {
                                showInlineNotificationsSettings = true
                            }
                        },
                        testTag = "settings_row_notifications"
                    )
                    SettingsRowDivider(dividerColor)

                    WhatsAppStyleSettingsRow(
                        title = s.storageTitle,
                        subtitle = s.storageSubtitle,
                        badgeColor = BadgeDeepIndigo,
                        iconContent = {
                            StorageCylinderBadgeIcon()
                        },
                        onClick = {
                            if (onOpenStorageAndDataScreen != null) {
                                onOpenStorageAndDataScreen()
                            } else {
                                showInlineStorageAndDataSettings = true
                            }
                        },
                        testTag = "settings_row_storage"
                    )
                    SettingsRowDivider(dividerColor)

                    WhatsAppStyleSettingsRow(
                        title = s.appLanguageTitle,
                        subtitle = if (currentLanguage.nativeName.equals(currentLanguage.englishName, ignoreCase = true)) {
                            currentLanguage.englishName
                        } else {
                            "${currentLanguage.nativeName} • ${currentLanguage.englishName}"
                        },
                        badgeColor = BadgeDeepIndigo,
                        iconContent = {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = s.appLanguageTitle,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onClick = {
                            if (onOpenLanguageScreen != null) {
                                onOpenLanguageScreen()
                            } else {
                                showInlineLanguageSettings = true
                            }
                        },
                        testTag = "settings_row_language"
                    )
                }
            }

            // 4. Group 3 Card: Help, Invite a friend
            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    WhatsAppStyleSettingsRow(
                        title = s.helpTitle,
                        subtitle = s.helpSubtitle,
                        badgeColor = BadgeDeepIndigo,
                        iconContent = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        onClick = {
                            if (onOpenHelpScreen != null) {
                                onOpenHelpScreen()
                            } else {
                                showInlineHelpSettings = true
                            }
                        },
                        testTag = "settings_row_help"
                    )
                    SettingsRowDivider(dividerColor)

                    WhatsAppStyleSettingsRow(
                        title = s.inviteFriendTitle,
                        subtitle = "${s.inviteSubtitle} (${buildLoggedAccountShareLink(profile)})",
                        badgeColor = BadgeDeepIndigo,
                        iconContent = {
                            Icon(
                                imageVector = Icons.Filled.PersonAdd,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        },
                        onClick = {
                            if (onOpenInviteFriendScreen != null) {
                                onOpenInviteFriendScreen()
                            } else {
                                showInlineInviteFriendSettings = true
                            }
                        },
                        testTag = "settings_row_invite"
                    )
                }
            }

            // 5. Log out Card just below the Invite a friend section
            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = if (profile.isDarkMode) 0.dp else 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                WhatsAppStyleSettingsRow(
                    title = s.logoutTitle,
                    subtitle = s.logoutSubtitle,
                    badgeColor = MissedCallRed,
                    titleColor = MissedCallRed,
                    iconContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = s.logoutTitle,
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    },
                    onClick = { showLogoutConfirmDialog = true },
                    testTag = "settings_row_logout"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 5. Bottom Brand Signature Footer: "from" + Chat Bubble with ⚡️ inside + "Lyno"
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 32.dp)
                    .testTag("settings_brand_footer")
            ) {
                Text(
                    text = "from",
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF8E8E93)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    WhatsAppStyleBoltBubbleIcon(
                        size = 24.dp,
                        strokeColor = if (profile.isDarkMode) Color.White else Color(0xFF4B0D96),
                        boltColor = Color(0xFFF59E0B)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "Lyno",
                        fontFamily = InterFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Version 1.0.0+2",
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF8E8E93),
                    modifier = Modifier.testTag("settings_version_text")
                )
            }
        }
    }

    // Confirmation Dialog when user taps Log out: "Are you sure you want to log out from MegaChat"
    if (showLogoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmDialog = false },
            title = {
                Text(
                    text = s.logoutTitle,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = s.logoutConfirmMessage,
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    modifier = Modifier.testTag("logout_confirmation_message")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirmDialog = false
                        if (onLogout != null) {
                            onLogout()
                        } else {
                            showInlineLoggedInAccounts = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MissedCallRed),
                    modifier = Modifier.testTag("logout_confirm_button")
                ) {
                    Text(
                        text = s.logoutTitle,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutConfirmDialog = false },
                    modifier = Modifier.testTag("logout_cancel_button")
                ) {
                    Text(
                        text = s.cancelLabel,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            modifier = Modifier.testTag("logout_confirmation_dialog")
        )
    }

    // Interactive Bottom Sheets for each Settings section
    activeSheet?.let { sheet ->
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (sheet) {
                            ActiveSettingsSheet.CHATS -> "Chats & Theme"
                            ActiveSettingsSheet.HELP -> "Help"
                        },
                        fontFamily = InterFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(onClick = { activeSheet = null }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (sheet) {
                    ActiveSettingsSheet.CHATS -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.DarkMode, contentDescription = null, tint = DeepPurplePrimary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Deep Purple Dark Mode",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "#0F0A1E / #1A0B2E OLED theme",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = profile.isDarkMode,
                                onCheckedChange = { onToggleDarkMode() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = DeepPurplePrimary
                                ),
                                modifier = Modifier.testTag("settings_dark_mode_switch")
                            )
                        }
                    }

                    ActiveSettingsSheet.HELP -> {
                        Text(
                            text = "MegaChat Go Help Center • Version 1.0.0+2",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "End-to-end encrypted messaging, 24h stories, waves, and low-data voice & video calls built by Lyno (Version 1.0.0+2).",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun WhatsAppStyleSettingsRow(
    title: String,
    subtitle: String?,
    badgeColor: Color,
    titleColor: Color = MaterialTheme.colorScheme.onBackground,
    notificationBadgeCount: Int = 0,
    iconContent: @Composable () -> Unit,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rounded square icon container matching the WhatsApp-style purple badges in screenshot
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            iconContent()
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleColor
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (notificationBadgeCount > 0) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFDC2626))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
                    .testTag("${testTag}_badge")
            ) {
                Text(
                    text = if (notificationBadgeCount > 99) "99+" else notificationBadgeCount.toString(),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = title,
            tint = ChevronGray,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SettingsRowDivider(color: Color) {
    HorizontalDivider(
        thickness = 0.6.dp,
        color = color,
        modifier = Modifier.padding(start = 70.dp, end = 16.dp)
    )
}

@Composable
private fun SettingsToggleItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = DeepPurplePrimary
            )
        )
    }
}

/**
 * Framed picture icon with sun and mountain peaks matching the Wallpaper badge in the screenshot.
 */
@Composable
private fun WallpaperFrameBadgeIcon() {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        // Outer white rounded frame
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.06f, h * 0.12f),
            size = Size(w * 0.88f, h * 0.76f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = stroke)
        )

        // Small golden/amber sun circle at top-left inside frame
        drawCircle(
            color = Color(0xFFFBBF24),
            radius = w * 0.11f,
            center = Offset(w * 0.33f, h * 0.36f)
        )

        // Mountain peaks at bottom inside frame
        val mountainPath = Path().apply {
            moveTo(w * 0.14f, h * 0.78f)
            lineTo(w * 0.42f, h * 0.48f)
            lineTo(w * 0.62f, h * 0.68f)
            lineTo(w * 0.74f, h * 0.54f)
            lineTo(w * 0.86f, h * 0.78f)
            close()
        }
        drawPath(mountainPath, color = Color(0xFF38BDF8))
    }
}

/**
 * 3-disc database cylinder icon matching the "Storage and data" badge in the screenshot.
 */
@Composable
private fun StorageCylinderBadgeIcon() {
    Canvas(modifier = Modifier.size(21.dp)) {
        val w = size.width
        val h = size.height
        val discHeight = h * 0.24f
        val gap = h * 0.08f

        for (i in 0..2) {
            val top = h * 0.08f + i * (discHeight + gap)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.14f, top),
                size = Size(w * 0.72f, discHeight),
                cornerRadius = CornerRadius(discHeight / 2f, discHeight / 2f)
            )
        }
    }
}

