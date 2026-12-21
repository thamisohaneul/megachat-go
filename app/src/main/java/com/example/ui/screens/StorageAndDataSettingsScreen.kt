package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cache.LocalStorageAndNetworkManager
import com.example.cache.RealMediaBucketType
import com.example.cache.RealStorageSnapshot
import com.example.cache.formatBytesReadable
import com.example.data.MegaDatabase
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AutoDownloadQuality
import com.example.data.MediaUploadQuality
import com.example.data.UserProfileState
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.OnlineGreen
import com.example.viewmodel.MegaViewModel

private data class NetworkUsageCategoryItem(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val sentMbText: String,
    val receivedMbText: String,
    val whatsappCompactStats: String,
    val storageAndDataDetail: String,
    val progressFraction: Float
)

/**
 * Full-screen Storage and data settings screen displaying:
 * 1. Top-right 3 dots menu -> "Reset settings"
 * 2. Data Saver toggle (ON to save data which will compress photos; OFF enables quality photos)
 * 3. Network usage (opens full-screen Network usage view showing real Sent and
 *    Received bytes, and WhatsApp-style list of Media, Messages, Storage, and Roaming)
 * 4. Media upload quality (opens half-screen bottom sheet: Standard quality vs HD quality)
 * 5. Auto download quality (opens half-screen bottom sheet: Auto, Standard quality, HD quality)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageAndDataSettingsScreen(
    profile: UserProfileState,
    onSetDataSaver: (Boolean) -> Unit = {},
    onSetMediaUploadQuality: (MediaUploadQuality) -> Unit = {},
    onSetAutoDownloadQuality: (AutoDownloadQuality) -> Unit = {},
    onResetStorageAndDataSettings: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val asyncPrefs = remember(context) {
        context.getSharedPreferences(MegaViewModel.PREFS_NAME, Context.MODE_PRIVATE)
    }

    var isDataSaverEnabled by remember(profile.isDataSaverEnabled) {
        mutableStateOf(profile.isDataSaverEnabled)
    }
    var mediaUploadQuality by remember(profile.mediaUploadQuality) {
        mutableStateOf(profile.mediaUploadQuality)
    }
    var autoDownloadQuality by remember(profile.autoDownloadQuality) {
        mutableStateOf(profile.autoDownloadQuality)
    }

    var showNetworkUsageScreen by remember { mutableStateOf(false) }
    var showCleanupWizardScreen by remember { mutableStateOf(false) }
    var cleanupSelectedCategory by remember { mutableStateOf(CleanupCategory.ALL) }
    var showMediaUploadQualitySheet by remember { mutableStateOf(false) }
    var showAutoDownloadQualitySheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val dao = remember(context) { runCatching { MegaDatabase.getInstance(context).megaDao() }.getOrNull() }
    val usageVersion by LocalStorageAndNetworkManager.usageVersion.collectAsStateWithLifecycle()
    var realSnapshot by remember {
        mutableStateOf(RealStorageSnapshot(userId = profile.id))
    }

    LaunchedEffect(profile.id, usageVersion) {
        val snap = LocalStorageAndNetworkManager.scanRealStorageSnapshot(context, profile.id, dao)
        realSnapshot = snap
    }

    val allCatalogCleanupItems = remember(realSnapshot.allCachedMediaItems) {
        realSnapshot.allCachedMediaItems.map { item ->
            CleanupMediaItem(
                id = item.path,
                title = item.title,
                senderOrChat = item.bucketLabel,
                sizeMb = item.sizeBytes.toDouble() / (1024.0 * 1024.0),
                mediaType = if (item.isVideo) CleanupMediaType.VIDEO else when (item.bucketType) {
                    RealMediaBucketType.VOICE_NOTES -> CleanupMediaType.AUDIO
                    else -> CleanupMediaType.PHOTO
                },
                isLargeFile = item.sizeBytes > LocalStorageAndNetworkManager.LARGE_FILE_THRESHOLD_BYTES,
                isRedundant = item.isDuplicateCopy,
                redundancyReason = if (item.isDuplicateCopy) "Duplicate cache file • Safe to delete"
                else if (item.sizeBytes > LocalStorageAndNetworkManager.LARGE_FILE_THRESHOLD_BYTES) "Large media file (> 5 MB)"
                else "Cached file",
                forwardCount = 0,
                duplicateCopies = if (item.isDuplicateCopy) 2 else 1,
                timestampOrder = (item.lastModifiedMs / 1000L).toInt()
            )
        }
    }

    var deletedCleanupIds by remember {
        mutableStateOf(emptySet<String>())
    }
    var lastFreedBannerMessage by remember { mutableStateOf<String?>(null) }

    val remainingCleanupItems = remember(allCatalogCleanupItems, deletedCleanupIds) {
        allCatalogCleanupItems.filter { it.id !in deletedCleanupIds }
    }
    val freedMbTotal = remember(allCatalogCleanupItems, deletedCleanupIds) {
        allCatalogCleanupItems.filter { it.id in deletedCleanupIds }.sumOf { it.sizeMb }
    }

    val deleteCleanupItems: (Set<String>) -> Unit = { idsToRemove ->
        coroutineScope.launch {
            val freedBytes = LocalStorageAndNetworkManager.deleteCachedItems(context, idsToRemove.toList())
            val freedMb = freedBytes.toDouble() / (1024.0 * 1024.0)
            deletedCleanupIds = deletedCleanupIds + idsToRemove
            if (freedMb > 0.0) {
                lastFreedBannerMessage = "Freed ${formatMb(freedMb)} by deleting ${idsToRemove.size} item(s)!"
            }
            realSnapshot = LocalStorageAndNetworkManager.scanRealStorageSnapshot(context, profile.id, dao)
        }
    }

    val rescanStorageItems: () -> Unit = {
        deletedCleanupIds = emptySet()
        lastFreedBannerMessage = null
        coroutineScope.launch {
            realSnapshot = LocalStorageAndNetworkManager.scanRealStorageSnapshot(context, profile.id, dao)
        }
    }

    val saveDataSaver: (Boolean) -> Unit = { enabled ->
        isDataSaverEnabled = enabled
        asyncPrefs.edit().putBoolean(MegaViewModel.KEY_DATA_SAVER, enabled).apply()
        onSetDataSaver(enabled)
    }

    val saveMediaUploadQuality: (MediaUploadQuality) -> Unit = { quality ->
        mediaUploadQuality = quality
        asyncPrefs.edit().putString(MegaViewModel.KEY_MEDIA_UPLOAD_QUALITY, quality.name).apply()
        onSetMediaUploadQuality(quality)
    }

    val saveAutoDownloadQuality: (AutoDownloadQuality) -> Unit = { quality ->
        autoDownloadQuality = quality
        asyncPrefs.edit().putString(MegaViewModel.KEY_AUTO_DOWNLOAD_QUALITY, quality.name).apply()
        onSetAutoDownloadQuality(quality)
    }

    val resetAllStorageSettings: () -> Unit = {
        isDataSaverEnabled = true
        mediaUploadQuality = MediaUploadQuality.STANDARD
        autoDownloadQuality = AutoDownloadQuality.AUTO
        deletedCleanupIds = emptySet()
        lastFreedBannerMessage = null
        asyncPrefs.edit()
            .putBoolean(MegaViewModel.KEY_DATA_SAVER, true)
            .putString(MegaViewModel.KEY_MEDIA_UPLOAD_QUALITY, MediaUploadQuality.STANDARD.name)
            .putString(MegaViewModel.KEY_AUTO_DOWNLOAD_QUALITY, AutoDownloadQuality.AUTO.name)
            .apply()
        LocalStorageAndNetworkManager.resetNetworkCountersForUser(context, profile.id)
        coroutineScope.launch {
            realSnapshot = LocalStorageAndNetworkManager.scanRealStorageSnapshot(context, profile.id, dao)
        }
        onSetDataSaver(true)
        onSetMediaUploadQuality(MediaUploadQuality.STANDARD)
        onSetAutoDownloadQuality(AutoDownloadQuality.AUTO)
        onResetStorageAndDataSettings()
    }

    BackHandler {
        when {
            showMediaUploadQualitySheet -> showMediaUploadQualitySheet = false
            showAutoDownloadQualitySheet -> showAutoDownloadQualitySheet = false
            showMoreMenu -> showMoreMenu = false
            showCleanupWizardScreen -> showCleanupWizardScreen = false
            showNetworkUsageScreen -> showNetworkUsageScreen = false
            else -> onBack()
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(
        alpha = if (profile.isDarkMode) 0.55f else 0.45f
    )
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outline.copy(
        alpha = if (profile.isDarkMode) 0.3f else 0.25f
    )

    if (showCleanupWizardScreen) {
        CleanupWizardFullScreen(
            isDarkMode = profile.isDarkMode,
            backgroundColor = backgroundColor,
            cardColor = cardColor,
            primaryTextColor = primaryTextColor,
            secondaryTextColor = secondaryTextColor,
            dividerColor = dividerColor,
            remainingItems = remainingCleanupItems,
            selectedCategory = cleanupSelectedCategory,
            onSelectCategory = { cleanupSelectedCategory = it },
            freedMbTotal = freedMbTotal,
            lastFreedBannerMessage = lastFreedBannerMessage,
            showMoreMenu = showMoreMenu,
            onToggleMoreMenu = { showMoreMenu = it },
            onDeleteItems = deleteCleanupItems,
            onRestoreAllItems = rescanStorageItems,
            onResetSettings = {
                showMoreMenu = false
                resetAllStorageSettings()
            },
            onBack = { showCleanupWizardScreen = false },
            appBaseStorageMb = realSnapshot.messagesStorageMb.toDouble(),
            deviceFreeBytesText = formatBytesReadable(realSnapshot.deviceFreeBytes)
        )
        return
    }

    if (showNetworkUsageScreen) {
        NetworkUsageFullScreen(
            snapshot = realSnapshot,
            isDarkMode = profile.isDarkMode,
            backgroundColor = backgroundColor,
            cardColor = cardColor,
            primaryTextColor = primaryTextColor,
            secondaryTextColor = secondaryTextColor,
            dividerColor = dividerColor,
            showMoreMenu = showMoreMenu,
            onToggleMoreMenu = { showMoreMenu = it },
            onResetSettings = {
                showMoreMenu = false
                resetAllStorageSettings()
            },
            onBack = { showNetworkUsageScreen = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("storage_and_data_settings_screen")
    ) {
        // Top Header Bar with Back button, Title, and 3-dot menu at top-right corner
        Surface(
            color = if (profile.isDarkMode) Color(0xFF1A0B2E) else Color.White,
            tonalElevation = 1.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("storage_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Text(
                        text = com.example.data.LocalAppLanguage.current.localizedStrings.storageTitle,
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("storage_settings_header_title")
                    )

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("storage_more_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More options",
                                tint = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E)
                            )
                        }

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            modifier = Modifier.testTag("storage_more_dropdown_menu")
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Reset settings",
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.RestartAlt,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    resetAllStorageSettings()
                                },
                                modifier = Modifier.testTag("storage_reset_settings_menu_item")
                            )
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
            }
        }

        // Scrollable Full-Screen Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Data Saver Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Data Saver",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary,
                    modifier = Modifier.padding(start = 4.dp)
                )

                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { saveDataSaver(!isDataSaverEnabled) }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("storage_data_saver_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isDataSaverEnabled) OnlineGreen.copy(alpha = 0.16f)
                                        else DeepPurplePrimary.copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DataSaverOn,
                                    contentDescription = null,
                                    tint = if (isDataSaverEnabled) OnlineGreen else DeepPurplePrimary
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = "Data Saver",
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryTextColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isDataSaverEnabled) {
                                        "ON • Saves data by compressing photos"
                                    } else {
                                        "OFF • Quality photos enabled"
                                    },
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDataSaverEnabled) OnlineGreen else DeepPurplePrimary,
                                    modifier = Modifier.testTag("storage_data_saver_status")
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Toggle ON to save data which will compress photos, or toggle OFF to enable quality photos",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Switch(
                            checked = isDataSaverEnabled,
                            onCheckedChange = { saveDataSaver(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DeepPurplePrimary
                            ),
                            modifier = Modifier.testTag("storage_data_saver_switch")
                        )
                    }
                }
            }

            // 2. Network Usage Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Network",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary,
                    modifier = Modifier.padding(start = 4.dp)
                )

                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showNetworkUsageScreen = true }
                            .padding(horizontal = 16.dp, vertical = 15.dp)
                            .testTag("storage_network_usage_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(DeepPurplePrimary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DataUsage,
                                contentDescription = null,
                                tint = DeepPurplePrimary
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Network usage",
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryTextColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${formatBytesReadable(realSnapshot.totalNetworkBytes)} Sent ${formatBytesReadable(realSnapshot.sentBytes)}. Received ${formatBytesReadable(realSnapshot.receivedBytes)}",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = secondaryTextColor,
                                modifier = Modifier.testTag("storage_network_usage_summary")
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open Network usage",
                            tint = secondaryTextColor
                        )
                    }
                }
            }

            // 2b. Cleanup Wizard (WhatsApp-style Manage Storage) Section
            CleanupWizardEntryCard(
                remainingItems = remainingCleanupItems,
                freedMbTotal = freedMbTotal,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                dividerColor = dividerColor,
                onOpenWizard = {
                    cleanupSelectedCategory = CleanupCategory.ALL
                    showCleanupWizardScreen = true
                },
                onOpenWithCategory = { category ->
                    cleanupSelectedCategory = category
                    showCleanupWizardScreen = true
                }
            )

            // 3. Media Quality Section (Media upload quality & Auto download quality)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Media quality",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary,
                    modifier = Modifier.padding(start = 4.dp)
                )

                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Media upload quality row (opens half-screen)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showMediaUploadQualitySheet = true }
                                .padding(horizontal = 16.dp, vertical = 15.dp)
                                .testTag("storage_media_upload_quality_row")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(DeepPurplePrimary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.HighQuality,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Media upload quality",
                                        fontFamily = InterFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryTextColor
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Select the quality for photos to be sent at in chats",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp,
                                        color = secondaryTextColor
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${mediaUploadQuality.label} (${mediaUploadQuality.description})",
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DeepPurplePrimary,
                                        modifier = Modifier.testTag("storage_media_upload_quality_value")
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Choose Media upload quality",
                                    tint = secondaryTextColor
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Column(
                                modifier = Modifier.padding(start = 52.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "• Standard quality — Faster to send, smaller file size",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor
                                )
                                Text(
                                    text = "• HD quality — Slower to send, can be 6 times larger",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }

                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = dividerColor,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        // Auto download quality row (opens half-screen)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAutoDownloadQualitySheet = true }
                                .padding(horizontal = 16.dp, vertical = 15.dp)
                                .testTag("storage_auto_download_quality_row")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(DeepPurplePrimary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDownload,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto download quality",
                                        fontFamily = InterFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryTextColor
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Photos will be automatically downloaded in HD quality",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp,
                                        color = secondaryTextColor
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = autoDownloadQuality.label,
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DeepPurplePrimary,
                                        modifier = Modifier.testTag("storage_auto_download_quality_value")
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Choose Auto download quality",
                                    tint = secondaryTextColor
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Column(
                                modifier = Modifier.padding(start = 52.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "• Auto",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor
                                )
                                Text(
                                    text = "• Standard quality",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor
                                )
                                Text(
                                    text = "• HD quality",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Half-screen bottom sheet for Media upload quality
    if (showMediaUploadQualitySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
        ModalBottomSheet(
            onDismissRequest = { showMediaUploadQualitySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.testTag("media_upload_quality_half_screen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Media upload quality",
                            fontFamily = InterFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            modifier = Modifier.testTag("media_upload_quality_sheet_title")
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Select the quality for photos to be sent at in chats",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = secondaryTextColor
                        )
                    }
                    IconButton(onClick = { showMediaUploadQualitySheet = false }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = secondaryTextColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                MediaUploadQuality.entries.forEach { option ->
                    val isSelected = mediaUploadQuality == option
                    val tag = when (option) {
                        MediaUploadQuality.STANDARD -> "upload_quality_option_standard"
                        MediaUploadQuality.HD -> "upload_quality_option_hd"
                    }
                    Surface(
                        onClick = {
                            saveMediaUploadQuality(option)
                            showMediaUploadQualitySheet = false
                        },
                        color = if (isSelected) {
                            DeepPurplePrimary.copy(alpha = 0.12f)
                        } else {
                            Color.Transparent
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(tag)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    saveMediaUploadQuality(option)
                                    showMediaUploadQualitySheet = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = DeepPurplePrimary
                                )
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = option.label,
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = primaryTextColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = option.description,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { showMediaUploadQualitySheet = false },
                        modifier = Modifier.testTag("media_upload_quality_cancel")
                    ) {
                        Text(
                            text = "Cancel",
                            color = DeepPurplePrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // Half-screen bottom sheet for Auto download quality
    if (showAutoDownloadQualitySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
        ModalBottomSheet(
            onDismissRequest = { showAutoDownloadQualitySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.testTag("auto_download_quality_half_screen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 290.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto download quality",
                            fontFamily = InterFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            modifier = Modifier.testTag("auto_download_quality_sheet_title")
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Photos will be automatically downloaded in HD quality",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = secondaryTextColor
                        )
                    }
                    IconButton(onClick = { showAutoDownloadQualitySheet = false }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = secondaryTextColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                AutoDownloadQuality.entries.forEach { option ->
                    val isSelected = autoDownloadQuality == option
                    val tag = when (option) {
                        AutoDownloadQuality.AUTO -> "auto_download_option_auto"
                        AutoDownloadQuality.STANDARD -> "auto_download_option_standard"
                        AutoDownloadQuality.HD -> "auto_download_option_hd"
                    }
                    Surface(
                        onClick = {
                            saveAutoDownloadQuality(option)
                            showAutoDownloadQualitySheet = false
                        },
                        color = if (isSelected) {
                            DeepPurplePrimary.copy(alpha = 0.12f)
                        } else {
                            Color.Transparent
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(tag)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    saveAutoDownloadQuality(option)
                                    showAutoDownloadQualitySheet = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = DeepPurplePrimary
                                )
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = option.label,
                                fontFamily = InterFontFamily,
                                fontSize = 15.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = primaryTextColor
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { showAutoDownloadQualitySheet = false },
                        modifier = Modifier.testTag("auto_download_quality_cancel")
                    ) {
                        Text(
                            text = "Cancel",
                            color = DeepPurplePrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun NetworkUsageFullScreen(
    snapshot: RealStorageSnapshot,
    isDarkMode: Boolean,
    backgroundColor: Color,
    cardColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    dividerColor: Color,
    showMoreMenu: Boolean,
    onToggleMoreMenu: (Boolean) -> Unit,
    onResetSettings: () -> Unit,
    onBack: () -> Unit
) {
    val usageCategories = remember(snapshot) {
        val totalNet = (snapshot.sentBytes + snapshot.receivedBytes).toFloat().coerceAtLeast(1f)
        listOf(
            NetworkUsageCategoryItem(
                id = "media",
                title = "Media",
                icon = Icons.Filled.PermMedia,
                sentMbText = formatBytesReadable(snapshot.mediaSentBytes),
                receivedMbText = formatBytesReadable(snapshot.mediaReceivedBytes),
                whatsappCompactStats = "${formatBytesReadable(snapshot.mediaSentBytes)} Sent  ${formatBytesReadable(snapshot.mediaReceivedBytes)}",
                storageAndDataDetail = "Storage used: ${formatBytesReadable(snapshot.mediaCacheBytes)} • Photos, videos & voice notes",
                progressFraction = ((snapshot.mediaSentBytes + snapshot.mediaReceivedBytes) / totalNet).coerceIn(0f, 1f)
            ),
            NetworkUsageCategoryItem(
                id = "messages",
                title = "Messages",
                icon = Icons.Filled.ChatBubbleOutline,
                sentMbText = formatBytesReadable(snapshot.messagesSentBytes),
                receivedMbText = formatBytesReadable(snapshot.messagesReceivedBytes),
                whatsappCompactStats = "${formatBytesReadable(snapshot.messagesSentBytes)} Sent  ${formatBytesReadable(snapshot.messagesReceivedBytes)}",
                storageAndDataDetail = "Storage used: ${formatBytesReadable(snapshot.messagesDbBytes)} • ${snapshot.messageCount} messages across ${snapshot.chatCount} chats",
                progressFraction = ((snapshot.messagesSentBytes + snapshot.messagesReceivedBytes) / totalNet).coerceIn(0f, 1f)
            ),
            NetworkUsageCategoryItem(
                id = "storage",
                title = "Storage",
                icon = Icons.Filled.Storage,
                sentMbText = formatBytesReadable(snapshot.messagesDbBytes),
                receivedMbText = formatBytesReadable(snapshot.mediaCacheBytes),
                whatsappCompactStats = "${formatBytesReadable(snapshot.messagesDbBytes)} DB  ${formatBytesReadable(snapshot.mediaCacheBytes)} Cache",
                storageAndDataDetail = "Storage used: ${formatBytesReadable(snapshot.totalAppStorageBytes)} • Local database & media cache",
                progressFraction = (snapshot.mediaCacheBytes.toFloat() / (snapshot.totalAppStorageBytes.toFloat().coerceAtLeast(1f))).coerceIn(0f, 1f)
            ),
            NetworkUsageCategoryItem(
                id = "roaming",
                title = "Roaming",
                icon = Icons.Filled.Public,
                sentMbText = formatBytesReadable(snapshot.roamingBytes),
                receivedMbText = "0.0 MB",
                whatsappCompactStats = "${formatBytesReadable(snapshot.roamingBytes)} Roamed",
                storageAndDataDetail = if (snapshot.roamingBytes > 0) "Roaming usage: ${formatBytesReadable(snapshot.roamingBytes)}" else "0.0 MB • No roaming usage recorded",
                progressFraction = (snapshot.roamingBytes / totalNet).coerceIn(0f, 1f)
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("network_usage_screen")
    ) {
        // Header Bar with Back button, Title, and 3-dot menu
        Surface(
            color = if (isDarkMode) Color(0xFF1A0B2E) else Color.White,
            tonalElevation = 1.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("network_usage_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = if (isDarkMode) Color.White else Color(0xFF1A0B2E)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Text(
                        text = "Network usage",
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkMode) Color.White else Color(0xFF1A0B2E),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("network_usage_header_title")
                    )

                    Box {
                        IconButton(
                            onClick = { onToggleMoreMenu(true) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("storage_more_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More options",
                                tint = if (isDarkMode) Color.White else Color(0xFF1A0B2E)
                            )
                        }

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { onToggleMoreMenu(false) },
                            modifier = Modifier.testTag("storage_more_dropdown_menu")
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Reset settings",
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.RestartAlt,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary
                                    )
                                },
                                onClick = onResetSettings,
                                modifier = Modifier.testTag("storage_reset_settings_menu_item")
                            )
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // WhatsApp-style Total Usage Hero Card
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("network_usage_total_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = "Usage",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryTextColor
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = formatBytesReadable(snapshot.totalNetworkBytes),
                        fontFamily = InterFontFamily,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryTextColor,
                        modifier = Modifier.testTag("network_usage_total_value")
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${formatBytesReadable(snapshot.totalNetworkBytes)} Sent ${formatBytesReadable(snapshot.sentBytes)}. Received ${formatBytesReadable(snapshot.receivedBytes)}",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = DeepPurplePrimary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    HorizontalDivider(thickness = 0.6.dp, color = dividerColor)

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "↑ Sent",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = secondaryTextColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatBytesReadable(snapshot.sentBytes),
                                fontFamily = InterFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor,
                                modifier = Modifier.testTag("network_usage_total_sent")
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "↓ Received",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = secondaryTextColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatBytesReadable(snapshot.receivedBytes),
                                fontFamily = InterFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor,
                                modifier = Modifier.testTag("network_usage_total_received")
                            )
                        }
                    }
                }
            }

            // WhatsApp-style Breakdown List: Media, Messages, Storage, Roaming
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    usageCategories.forEachIndexed { index, item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 15.dp)
                                .testTag("network_usage_item_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(DeepPurplePrimary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = item.title,
                                            fontFamily = InterFontFamily,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryTextColor
                                        )

                                        Text(
                                            text = item.whatsappCompactStats,
                                            fontFamily = InterFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DeepPurplePrimary
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = item.storageAndDataDetail,
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.sp,
                                        color = secondaryTextColor
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "↑ Sent ${item.sentMbText}",
                                            fontFamily = InterFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = secondaryTextColor
                                        )
                                        Text(
                                            text = "↓ Received ${item.receivedMbText}",
                                            fontFamily = InterFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = secondaryTextColor
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    LinearProgressIndicator(
                                        progress = { item.progressFraction },
                                        color = DeepPurplePrimary,
                                        trackColor = DeepPurplePrimary.copy(alpha = 0.15f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                }
                            }
                        }

                        if (index < usageCategories.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = dividerColor,
                                modifier = Modifier.padding(start = 66.dp, end = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
