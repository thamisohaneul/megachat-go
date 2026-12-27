package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.network.OFFICIAL_SUBTITLE
import com.example.network.OfficialAnnouncement
import com.example.network.OfficialAnnouncementInsights
import com.example.network.OfficialChannelApi
import com.example.network.OfficialProfile
import com.example.network.OfficialSettings
import com.example.network.OfficialUserSnippet
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.OfficialAvatar
import com.example.ui.components.OfficialDeepPurpleBadge
import com.example.ui.components.megaStyledChatBubble
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MegaAppearanceCatalog
import kotlinx.coroutines.launch

/**
 * Owner-only Official Account Management & Official Settings screen.
 * Allows editing avatar (bucket "avatars", path official/megachat-go-{timestamp}.jpg),
 * full_name/display_name, bio, bubble_style (ALL incl. Spider), chat_theme (ALL), reaction_mode ('default'/'more').
 */
@Composable
fun OwnerOfficialManagementScreen(
    isOwner: Boolean,
    isDarkMode: Boolean,
    officialProfile: OfficialProfile,
    officialSettings: OfficialSettings,
    totalAnnouncements: Int,
    onProfileUpdated: (OfficialProfile) -> Unit,
    onSettingsUpdated: (OfficialSettings) -> Unit,
    onOpenSendAnnouncement: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (!isOwner) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    var nameInput by remember(officialProfile.fullName) { mutableStateOf(officialProfile.fullName) }
    var bioInput by remember(officialProfile.bio) { mutableStateOf(officialProfile.bio) }
    var avatarUrl by remember(officialProfile.avatarUrl) { mutableStateOf(officialProfile.avatarUrl) }
    var isSavingProfile by remember { mutableStateOf(false) }
    var isUploadingAvatar by remember { mutableStateOf(false) }
    var avatarError by remember { mutableStateOf<String?>(null) }

    var selectedBubble by remember(officialSettings.bubbleStyle) { mutableStateOf(officialSettings.bubbleStyle) }
    var selectedTheme by remember(officialSettings.chatTheme) { mutableStateOf(officialSettings.chatTheme) }
    var selectedReactionMode by remember(officialSettings.reactionMode) { mutableStateOf(officialSettings.reactionMode) }
    var isSavingSettings by remember { mutableStateOf(false) }

    val allBubbles = remember {
        buildList {
            add(MegaAppearanceCatalog.defaultChatBubble)
            addAll(MegaAppearanceCatalog.launchGiftChatBubbles)
            addAll(MegaAppearanceCatalog.premiumChatBubbles)
            addAll(MegaAppearanceCatalog.ownerChatBubbles)
        }.distinctBy { it.id }
    }
    val allThemes = remember {
        MegaAppearanceCatalog.allThemes.distinctBy { it.id }
    }
    var activeOfficialPreview by remember { mutableStateOf<AppearancePreviewRequest?>(null) }

    val previewReq = activeOfficialPreview
    if (previewReq != null) {
        AppearancePreviewScreen(
            request = previewReq,
            savedThemeId = selectedTheme,
            initialDarkMode = isDarkMode,
            isPremium = true,
            isOwner = true,
            isLaunchGiftClaimed = true,
            onOpenLaunchGift = null,
            onBack = { activeOfficialPreview = null },
            onApplyTheme = { chosenThemeId ->
                selectedTheme = chosenThemeId
                scope.launch {
                    OfficialChannelApi.saveOfficialSettings(
                        bubbleStyle = selectedBubble,
                        chatTheme = chosenThemeId,
                        reactionMode = selectedReactionMode
                    ).onSuccess { saved ->
                        onSettingsUpdated(saved)
                    }.onFailure { err ->
                        Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to save theme"), Toast.LENGTH_LONG).show()
                    }
                }
            },
            onApplyChatBubble = { chosenBubbleId ->
                selectedBubble = chosenBubbleId
                scope.launch {
                    OfficialChannelApi.saveOfficialSettings(
                        bubbleStyle = chosenBubbleId,
                        chatTheme = selectedTheme,
                        reactionMode = selectedReactionMode
                    ).onSuccess { saved ->
                        onSettingsUpdated(saved)
                    }.onFailure { err ->
                        Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to save bubble"), Toast.LENGTH_LONG).show()
                    }
                }
            },
            onApplyCommentBubble = {},
            onOpenBenefits = {},
            canApplySharedTheme = false,
            onRequestApplyThemeScope = null
        )
        return
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isUploadingAvatar = true
        avatarError = null
        scope.launch {
            OfficialChannelApi.uploadOfficialAvatar(context, uri)
                .onSuccess { uploadedUrl ->
                    OfficialChannelApi.updateOfficialProfile(
                        officialId = officialProfile.id,
                        avatarUrl = uploadedUrl
                    ).onSuccess { updated ->
                        avatarUrl = updated.avatarUrl
                        onProfileUpdated(updated)
                        Toast.makeText(context, "Official avatar updated", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        val safeErr = com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Could not save avatar URL")
                        avatarError = safeErr
                        Toast.makeText(context, safeErr, Toast.LENGTH_LONG).show()
                    }
                }
                .onFailure { err ->
                    val safeErr = com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Avatar upload failed")
                    avatarError = safeErr
                    Toast.makeText(context, safeErr, Toast.LENGTH_LONG).show()
                }
            isUploadingAvatar = false
        }
    }

    val bg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        color = bg,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("owner_official_management_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("owner_official_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = textColor)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("MegaChat Go Settings", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = textColor)
                    Text(OFFICIAL_SUBTITLE, fontSize = 12.sp, color = DeepPurplePrimary)
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Quick Send announcement CTA
                Button(
                    onClick = onOpenSendAnnouncement,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("owner_official_send_announcement_button")
                ) {
                    Icon(Icons.Filled.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send announcement", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                // Edit Official Profile Card
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text("Official Profile", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textColor)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clickable(enabled = !isUploadingAvatar) {
                                        avatarPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("owner_official_avatar_picker")
                            ) {
                                OfficialAvatar(avatarUrl = avatarUrl, size = 72.dp)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(DeepPurplePrimary)
                                        .border(1.5.dp, Color.White, CircleShape)
                                ) {
                                    if (isUploadingAvatar) {
                                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                    } else {
                                        Icon(Icons.Filled.CameraAlt, contentDescription = "Pick avatar", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(nameInput.ifBlank { "MegaChat Go" }, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textColor)
                                    OfficialDeepPurpleBadge(size = 18.dp)
                                }
                                Text("@megachat-go (locked)", fontSize = 12.5.sp, color = subColor)
                                Text("Tap photo to update official avatar", fontSize = 11.sp, color = DeepPurplePrimary)
                            }
                        }

                        if (!avatarError.isNullOrBlank()) {
                            Text(
                                text = avatarError.orEmpty(),
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 11.5.sp
                            )
                        }

                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Display & Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("owner_official_name_input")
                        )

                        OutlinedTextField(
                            value = bioInput,
                            onValueChange = { bioInput = it },
                            label = { Text("Bio") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("owner_official_bio_input")
                        )

                        Button(
                            onClick = {
                                if (nameInput.isBlank()) {
                                    Toast.makeText(context, "Name cannot be empty", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                isSavingProfile = true
                                scope.launch {
                                    OfficialChannelApi.updateOfficialProfile(
                                        officialId = officialProfile.id,
                                        fullName = nameInput.trim(),
                                        bio = bioInput.trim()
                                    ).onSuccess { updated ->
                                        onProfileUpdated(updated)
                                        Toast.makeText(context, "Official profile saved", Toast.LENGTH_SHORT).show()
                                    }.onFailure { err ->
                                        Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to save profile"), Toast.LENGTH_LONG).show()
                                    }
                                    isSavingProfile = false
                                }
                            },
                            enabled = !isSavingProfile,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("owner_official_save_profile_button")
                        ) {
                            if (isSavingProfile) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            else Text("Save Profile", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Official Settings Card
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text("Official Settings", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textColor)
                        Text("Applies to all users inside the official chatroom only.", fontSize = 11.5.sp, color = subColor)

                        // Bubble style picker (ALL styles including Spider)
                        Text("Bubble Style (All including Spider)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                        allBubbles.forEachIndexed { idx, spec ->
                                val active = selectedBubble == spec.id
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(104.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (active) 2.2.dp else 1.dp,
                                            color = if (active) DeepPurplePrimary else DeepPurplePrimary.copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            activeOfficialPreview = AppearancePreviewRequest(
                                                kind = AppearancePreviewKind.CHAT_BUBBLE,
                                                initialIndex = idx,
                                                bubbles = allBubbles
                                            )
                                        }
                                        .padding(6.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                            .then(
                                                if (spec.id == "default" || spec.tier == com.example.ui.theme.AppearanceTier.FREE) {
                                                    Modifier.background(DeepPurplePrimary, RoundedCornerShape(10.dp))
                                                } else {
                                                    Modifier.megaStyledChatBubble(spec = spec, isMine = false, isDarkMode = isDarkMode, defaultShape = RoundedCornerShape(10.dp))
                                                }
                                            )
                                    ) {
                                        Text("Hi", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = spec.name,
                                        fontSize = 10.sp,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }

                        // Chat theme picker (ALL themes)
                        Text("Chat Theme (All themes)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                        allThemes.forEachIndexed { idx, tSpec ->
                                val active = selectedTheme == tSpec.id
                                Box(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (active) 2.5.dp else 1.dp,
                                            color = if (active) DeepPurplePrimary else DeepPurplePrimary.copy(alpha = 0.25f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            activeOfficialPreview = AppearancePreviewRequest(
                                                kind = AppearancePreviewKind.THEME,
                                                initialIndex = idx,
                                                themes = allThemes
                                            )
                                        }
                                ) {
                                    ChatWallpaperBackground(
                                        chatBackgroundId = tSpec.id,
                                        isDarkMode = isDarkMode,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.35f))
                                            .padding(6.dp)
                                    ) {
                                        if (active) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp).align(Alignment.TopEnd))
                                        }
                                        Text(
                                            text = tSpec.name,
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.align(Alignment.BottomStart)
                                        )
                                    }
                                }
                            }
                        }

                        // Reaction mode: exactly 'default' or 'more'
                        Text("Reactions", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textColor)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("default" to "Default reactions", "more" to "Allow more reactions").forEach { (mode, label) ->
                                val active = selectedReactionMode == mode
                                Surface(
                                    onClick = { selectedReactionMode = mode },
                                    color = if (active) DeepPurplePrimary else cardBg,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = if (active) 1f else 0.3f)),
                                    modifier = Modifier.weight(1f).testTag("owner_official_reaction_mode_$mode")
                                ) {
                                    Text(
                                        text = label,
                                        color = if (active) Color.White else textColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                isSavingSettings = true
                                scope.launch {
                                    OfficialChannelApi.saveOfficialSettings(
                                        bubbleStyle = selectedBubble,
                                        chatTheme = selectedTheme,
                                        reactionMode = selectedReactionMode
                                    ).onSuccess { saved ->
                                        onSettingsUpdated(saved)
                                        Toast.makeText(context, "Official settings saved", Toast.LENGTH_SHORT).show()
                                    }.onFailure { err ->
                                        Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to save settings"), Toast.LENGTH_LONG).show()
                                    }
                                    isSavingSettings = false
                                }
                            },
                            enabled = !isSavingSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("owner_official_save_settings_button")
                        ) {
                            if (isSavingSettings) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            else Text("Save Official Settings", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

/**
 * Public Profile screen for Official MegaChat Go Account (same screen for header tap or 3-dots View profile).
 * NO follow/unfollow, NO message button, NO call/video, NO block/report, NO posts/waves/stories, NO follower counts.
 */
@Composable
fun OfficialPublicProfileScreen(
    officialProfile: OfficialProfile,
    announcements: List<OfficialAnnouncement>,
    isMuted: Boolean,
    isDarkMode: Boolean,
    onToggleMute: () -> Unit,
    onOpenAllMedia: () -> Unit,
    onOpenMediaItem: ((OfficialAnnouncement) -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val recentMedia = remember(announcements) {
        announcements.filter { it.isImage || it.isVideo || it.isVideoNote }
            .sortedByDescending { it.createdAtMs }
            .take(3)
    }

    val bg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        color = bg,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("official_public_profile_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("official_profile_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = textColor)
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
            ) {
                OfficialAvatar(avatarUrl = officialProfile.avatarUrl, size = 104.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = officialProfile.effectiveName,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    OfficialDeepPurpleBadge(size = 22.dp)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = officialProfile.handleWithAt, fontSize = 14.sp, color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = OFFICIAL_SUBTITLE, fontSize = 13.sp, color = subColor)
                if (officialProfile.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = remember(officialProfile.bio) {
                            com.example.ui.components.formatMegaRichText(officialProfile.bio)
                        },
                        fontSize = 14.sp,
                        color = textColor,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Mute toggle
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onToggleMute)
                    .testTag("official_profile_mute_row")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Filled.NotificationsOff else Icons.Filled.Notifications,
                        contentDescription = "Mute notifications",
                        tint = DeepPurplePrimary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Mute notifications",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = isMuted,
                        onCheckedChange = { onToggleMute() },
                        colors = SwitchDefaults.colors(checkedTrackColor = DeepPurplePrimary)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Media shared in this chat
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenAllMedia)
                    .testTag("official_profile_media_row")
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = "Media shared in this chat",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open All media",
                            tint = DeepPurplePrimary
                        )
                    }
                    if (recentMedia.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val previewItems = recentMedia.take(3)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("official_profile_media_grid_preview")
                        ) {
                            previewItems.forEach { m ->
                                val isCircular = m.isVideoNote
                                val tileShape = if (isCircular) CircleShape else RoundedCornerShape(10.dp)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clickable {
                                            if (onOpenMediaItem != null) onOpenMediaItem(m)
                                            else onOpenAllMedia()
                                        }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(tileShape)
                                            .background(Color(0xFF1F1633))
                                            .then(
                                                if (isCircular) Modifier.border(2.dp, DeepPurplePrimary, CircleShape)
                                                else Modifier
                                            )
                                    ) {
                                        AsyncImage(
                                            model = if (m.isVideo || m.isVideoNote) m.effectiveThumbnailUrl.ifBlank { m.mediaUrl } else m.mediaUrl,
                                            contentDescription = if (isCircular) "Video note" else if (m.isVideo) "Video" else "Photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (m.isVideo || m.isVideoNote) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color.Black.copy(alpha = 0.25f))
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.Videocam,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(26.dp).align(Alignment.Center)
                                            )
                                        }
                                    }
                                }
                            }
                            repeat(3 - previewItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap to view photos, videos, voice notes & links",
                            fontSize = 12.sp,
                            color = subColor,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Owner-only announcement insights bottom sheet (opened via swipe left or long-press -> View insights).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfficialAnnouncementInsightsSheet(
    announcementId: String,
    initialTab: Int = 0,
    onDismiss: () -> Unit
) {
    var insights by remember(announcementId) { mutableStateOf<OfficialAnnouncementInsights?>(null) }
    var isLoading by remember(announcementId) { mutableStateOf(true) }
    var selectedTab by remember(announcementId) { mutableStateOf(initialTab) }

    LaunchedEffect(announcementId) {
        isLoading = true
        insights = OfficialChannelApi.fetchAnnouncementInsights(announcementId).getOrNull()
        isLoading = false
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("official_announcement_insights_sheet")
        ) {
            Text("Announcement Insights", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            val data = insights
            val tabs = listOf(
                "Views (${data?.viewers?.size ?: 0})",
                "Reactions (${data?.reactors?.size ?: 0})",
                "Forwards (${data?.forwarders?.size ?: 0})",
                "Copies (${data?.copies?.size ?: 0})",
                "Saves (${data?.saves?.size ?: 0})"
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                tabs.forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        color = if (active) DeepPurplePrimary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (isLoading) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(160.dp)) {
                    CircularProgressIndicator(color = DeepPurplePrimary)
                }
            } else {
                val rows: List<OfficialUserSnippet> = when (selectedTab) {
                    0 -> data?.viewers.orEmpty()
                    1 -> data?.reactors.orEmpty()
                    2 -> data?.forwarders.orEmpty()
                    3 -> data?.copies.orEmpty()
                    else -> data?.saves.orEmpty()
                }
                if (rows.isEmpty()) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(120.dp)) {
                        Text("No activity yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(280.dp)) {
                        items(rows) { r ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            ) {
                                OfficialAvatar(avatarUrl = r.avatarUrl, size = 38.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.fullName, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                    Text(
                                        text = if (r.username.isNotBlank()) "@${r.username}" else r.id.take(8),
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(r.detail, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DeepPurplePrimary)
                                    Text(r.timestamp.take(16).replace("T", " "), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider(alpha = 0.2f)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HorizontalDivider(alpha: Float) {
    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = alpha))
}
