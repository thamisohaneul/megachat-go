package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChatBackgroundCategory
import com.example.data.ChatBackgroundStyle
import com.example.data.ChatFontSize
import com.example.data.PeepEntity
import com.example.data.UserProfileState
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.MegaPurpleGradient
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint
import com.example.viewmodel.MegaViewModel

private enum class ChatsSubScreen {
    MAIN,
    CHAT_THEME,
    GALLERY_PEEP_PICKER
}

private data class SampleGalleryPhoto(
    val id: String,
    val title: String,
    val subtitle: String,
    val uri: String,
    val drawableRes: Int
)

private val BundledGalleryPhotos = listOf(
    SampleGalleryPhoto(
        id = "okavango_sunset",
        title = "Okavango Sunset Lagoon",
        subtitle = "Gallery • Maun, Botswana",
        uri = "drawable://img_botswana_sunset_1790436069455",
        drawableRes = R.drawable.img_botswana_sunset_1790436069455
    ),
    SampleGalleryPhoto(
        id = "gaborone_portrait",
        title = "Gaborone Golden Hour",
        subtitle = "Gallery • CBD Skyline",
        uri = "drawable://img_avatar_kabelo_1790436036130",
        drawableRes = R.drawable.img_avatar_kabelo_1790436036130
    ),
    SampleGalleryPhoto(
        id = "maun_art_studio",
        title = "Delta Reed & Art Canvas",
        subtitle = "Gallery • Ngamiland",
        uri = "drawable://img_avatar_lesego_1790436047817",
        drawableRes = R.drawable.img_avatar_lesego_1790436047817
    ),
    SampleGalleryPhoto(
        id = "amapiano_studio",
        title = "Gaborone Night Studio",
        subtitle = "Gallery • Deep Purple Neon",
        uri = "drawable://img_avatar_thabo_1790436058384",
        drawableRes = R.drawable.img_avatar_thabo_1790436058384
    )
)

/**
 * Full-screen Chats Settings view containing:
 * 1. Theme mode toggle (switches between Light mode and Dark mode, saved to async storage)
 * 2. Chat theme (choose any provided theme by the app like WhatsApp, OR choose an image from gallery
 *    and use as a chat theme for a specific peep with search and select after choosing an image)
 * 3. Media visibility (toggle to show newly downloaded media in your device's gallery)
 * 4. Font size (Small, Medium, or Large shown in a WhatsApp-style half-screen bottom sheet)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsSettingsScreen(
    profile: UserProfileState,
    peeps: List<PeepEntity> = emptyList(),
    onSetDarkMode: (Boolean) -> Unit = {},
    onToggleDarkMode: () -> Unit = {},
    onSelectChatBackground: (String) -> Unit = {},
    onSetPeepChatTheme: (String, String, String?) -> Unit = { _, _, _ -> },
    onRemovePeepChatTheme: (String, String?) -> Unit = { _, _ -> },
    onSetMediaVisibility: (Boolean) -> Unit = {},
    onSetChatFontSize: (ChatFontSize) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val asyncPrefs = remember(context) {
        context.getSharedPreferences(MegaViewModel.PREFS_NAME, Context.MODE_PRIVATE)
    }

    var currentSubScreen by remember { mutableStateOf(ChatsSubScreen.MAIN) }
    var showFontSizeHalfScreen by remember { mutableStateOf(false) }

    // Local synchronized states so standalone previews/tests also reflect changes immediately
    var localIsDarkMode by remember(profile.isDarkMode) { mutableStateOf(profile.isDarkMode) }
    var localChatBackgroundId by remember(profile.chatBackgroundId) { mutableStateOf(profile.chatBackgroundId) }
    var localMediaVisibility by remember(profile.mediaVisibility) { mutableStateOf(profile.mediaVisibility) }
    var localChatFontSize by remember(profile.chatFontSize) { mutableStateOf(profile.chatFontSize) }
    var localPeepChatThemes by remember(profile.peepChatThemes) { mutableStateOf(profile.peepChatThemes) }

    // State for the "Choose image from gallery -> Search & select a specific peep" flow
    var chosenGalleryImageUri by remember { mutableStateOf<String?>(null) }
    var statusFeedbackBanner by remember { mutableStateOf<String?>(null) }

    val availablePeeps = remember(peeps) {
        peeps.ifEmpty {
            listOf(
                PeepEntity("peep_1", "Lesego Mpho", "@lesego_art", "Maun 🇧🇼", "Photographer", "img_avatar_lesego_1790436047817", true, true, 34, false, "chat_lesego"),
                PeepEntity("peep_2", "Thabo Beats", "@thabo_beats", "Gaborone 🇧🇼", "Producer", "img_avatar_thabo_1790436058384", true, true, 52, false, "chat_thabo"),
                PeepEntity("peep_3", "Amantle Seretse", "@amantle_bw", "Gaborone 🇧🇼", "Product Lead", "AM", true, true, 19, false, "chat_amantle"),
                PeepEntity("peep_4", "Kgosi Modise", "@kgosi_tech", "Francistown 🇧🇼", "Architect", "KG", false, true, 27, false, "chat_kgosi"),
                PeepEntity("peep_5", "Neo Khama", "@neo_designs", "Gaborone 🇧🇼", "Designer", "NE", true, true, 41, false, "chat_neo"),
                PeepEntity("peep_6", "Boitumelo Tau", "@boity_bw", "Kasane 🇧🇼", "Conservationist", "BO", true, true, 15, false, "chat_okavango_crew")
            )
        }
    }

    // Zero-permission Android Photo Picker launcher for choosing a gallery image for a specific peep
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            chosenGalleryImageUri = uri.toString()
            currentSubScreen = ChatsSubScreen.GALLERY_PEEP_PICKER
        }
    }

    BackHandler {
        when {
            showFontSizeHalfScreen -> showFontSizeHalfScreen = false
            currentSubScreen == ChatsSubScreen.GALLERY_PEEP_PICKER -> {
                currentSubScreen = ChatsSubScreen.CHAT_THEME
            }
            currentSubScreen == ChatsSubScreen.CHAT_THEME -> {
                currentSubScreen = ChatsSubScreen.MAIN
            }
            else -> onBack()
        }
    }

    val updateThemeMode: (Boolean) -> Unit = { nextDark ->
        val prev = localIsDarkMode
        localIsDarkMode = nextDark
        asyncPrefs.edit().putBoolean(MegaViewModel.KEY_DARK_MODE, nextDark).apply()
        onSetDarkMode(nextDark)
        if (prev != nextDark) {
            onToggleDarkMode()
        }
    }

    val updateMediaVisibility: (Boolean) -> Unit = { visible ->
        localMediaVisibility = visible
        asyncPrefs.edit().putBoolean(MegaViewModel.KEY_MEDIA_VISIBILITY, visible).apply()
        onSetMediaVisibility(visible)
    }

    val updateFontSize: (ChatFontSize) -> Unit = { size ->
        localChatFontSize = size
        asyncPrefs.edit().putString(MegaViewModel.KEY_CHAT_FONT_SIZE, size.name).apply()
        onSetChatFontSize(size)
    }

    val updateGlobalTheme: (String) -> Unit = { bgId ->
        localChatBackgroundId = bgId
        asyncPrefs.edit().putString(MegaViewModel.KEY_CHAT_BACKGROUND_ID, bgId).apply()
        onSelectChatBackground(bgId)
    }

    val assignGalleryThemeToPeep: (PeepEntity, String) -> Unit = { peep, imageUri ->
        val primaryKey = peep.linkedChatId.ifBlank { peep.id }
        val updatedMap = localPeepChatThemes.toMutableMap().apply {
            put(primaryKey, imageUri)
            put(peep.id, imageUri)
        }
        localPeepChatThemes = updatedMap
        val serialized = updatedMap.entries.joinToString("||") { "${it.key}::=${it.value}" }
        asyncPrefs.edit().putString(MegaViewModel.KEY_PEEP_CHAT_THEMES, serialized).apply()
        onSetPeepChatTheme(primaryKey, imageUri, peep.id)
        statusFeedbackBanner = "Applied gallery image chat theme to ${peep.name} 💜"
        currentSubScreen = ChatsSubScreen.CHAT_THEME
    }

    val removeGalleryThemeForPeep: (PeepEntity) -> Unit = { peep ->
        val primaryKey = peep.linkedChatId.ifBlank { peep.id }
        val updatedMap = localPeepChatThemes.toMutableMap().apply {
            remove(primaryKey)
            remove(peep.id)
        }
        localPeepChatThemes = updatedMap
        val serialized = updatedMap.entries.joinToString("||") { "${it.key}::=${it.value}" }
        asyncPrefs.edit().putString(MegaViewModel.KEY_PEEP_CHAT_THEMES, serialized).apply()
        onRemovePeepChatTheme(primaryKey, peep.id)
    }

    when (currentSubScreen) {
        ChatsSubScreen.CHAT_THEME -> {
            ChatThemeSubScreen(
                isDarkMode = localIsDarkMode,
                selectedBackgroundId = localChatBackgroundId,
                peeps = availablePeeps,
                peepChatThemes = localPeepChatThemes,
                statusFeedbackBanner = statusFeedbackBanner,
                onSelectProvidedTheme = { bgId ->
                    updateGlobalTheme(bgId)
                },
                onOpenGalleryForPeep = {
                    statusFeedbackBanner = null
                    currentSubScreen = ChatsSubScreen.GALLERY_PEEP_PICKER
                    runCatching {
                        galleryPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                },
                onRemovePeepTheme = removeGalleryThemeForPeep,
                onBack = { currentSubScreen = ChatsSubScreen.MAIN }
            )
            return
        }

        ChatsSubScreen.GALLERY_PEEP_PICKER -> {
            GalleryImagePeepThemeSubScreen(
                isDarkMode = localIsDarkMode,
                selectedImageUri = chosenGalleryImageUri,
                peeps = availablePeeps,
                peepChatThemes = localPeepChatThemes,
                onLaunchSystemGallery = {
                    runCatching {
                        galleryPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                },
                onSelectGalleryImageUri = { uri ->
                    chosenGalleryImageUri = uri
                },
                onAssignThemeToPeep = { peep, imageUri ->
                    assignGalleryThemeToPeep(peep, imageUri)
                },
                onBack = { currentSubScreen = ChatsSubScreen.CHAT_THEME }
            )
            return
        }

        ChatsSubScreen.MAIN -> Unit
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (localIsDarkMode) 0.55f else 0.45f)
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val activeStyle = remember(localChatBackgroundId) { ChatBackgroundStyle.fromId(localChatBackgroundId) }

    val customPeepCount = remember(localPeepChatThemes, availablePeeps) {
        availablePeeps.count { peep ->
            val key = peep.linkedChatId.ifBlank { peep.id }
            localPeepChatThemes.containsKey(key) || localPeepChatThemes.containsKey(peep.id)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("chats_settings_screen")
    ) {
        ChatsHeaderBar(
            title = "Chats",
            isDarkMode = localIsDarkMode,
            backTestTag = "chats_settings_back_button",
            titleTestTag = "chats_settings_header_title",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Display",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPurplePrimary,
                modifier = Modifier.padding(start = 4.dp)
            )

            // 1. Theme mode toggle (switches between Light mode and Dark mode, saved to async storage)
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chats_row_theme_mode")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { updateThemeMode(!localIsDarkMode) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(SoftPurpleTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (localIsDarkMode) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                                contentDescription = "Theme mode",
                                tint = DeepPurplePrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Theme mode",
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                            Text(
                                text = if (localIsDarkMode) {
                                    "Dark mode • Saved to async storage"
                                } else {
                                    "Light mode • Saved to async storage"
                                },
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = secondaryTextColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Switch(
                        checked = localIsDarkMode,
                        onCheckedChange = { updateThemeMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = DeepPurplePrimary
                        ),
                        modifier = Modifier.testTag("chats_theme_mode_switch")
                    )
                }
            }

            // 2. Chat theme (choose from provided app themes OR choose an image from gallery for a specific peep)
            ChatsSectionNavCard(
                title = "Chat theme",
                subtitle = buildString {
                    append(activeStyle.title)
                    if (customPeepCount > 0) {
                        append(" • $customPeepCount custom peep theme(s)")
                    } else {
                        append(" • App themes or gallery image for a peep")
                    }
                },
                icon = Icons.Filled.Palette,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                onClick = { currentSubScreen = ChatsSubScreen.CHAT_THEME },
                testTag = "chats_row_chat_theme"
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Chat settings",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPurplePrimary,
                modifier = Modifier.padding(start = 4.dp)
            )

            // 3. Media visibility (allows user to show newly downloaded media in your device's gallery)
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chats_row_media_visibility")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { updateMediaVisibility(!localMediaVisibility) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(SoftPurpleTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Image,
                                contentDescription = "Media visibility",
                                tint = DeepPurplePrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Media visibility",
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                            Text(
                                text = "Show newly downloaded media in your device's gallery",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = secondaryTextColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Switch(
                        checked = localMediaVisibility,
                        onCheckedChange = { updateMediaVisibility(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = DeepPurplePrimary
                        ),
                        modifier = Modifier.testTag("chats_media_visibility_switch")
                    )
                }
            }

            // 4. Font size (Small, Medium, or Large shown in a half screen like WhatsApp)
            ChatsSectionNavCard(
                title = "Font size",
                subtitle = localChatFontSize.label,
                icon = Icons.Filled.FormatSize,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                onClick = { showFontSizeHalfScreen = true },
                testTag = "chats_row_font_size"
            )
        }
    }

    // Half-screen bottom sheet for Font size (Small, Medium, Large) just like WhatsApp
    if (showFontSizeHalfScreen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
        ModalBottomSheet(
            onDismissRequest = { showFontSizeHalfScreen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.testTag("chats_font_size_half_screen")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Font size",
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor,
                        modifier = Modifier.testTag("font_size_sheet_title")
                    )
                    IconButton(onClick = { showFontSizeHalfScreen = false }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = secondaryTextColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                ChatFontSize.entries.forEach { sizeOption ->
                    val isSelected = localChatFontSize == sizeOption
                    val optionTag = "font_size_option_${sizeOption.name.lowercase()}"
                    Surface(
                        onClick = {
                            updateFontSize(sizeOption)
                            showFontSizeHalfScreen = false
                        },
                        color = if (isSelected) {
                            DeepPurplePrimary.copy(alpha = 0.12f)
                        } else {
                            Color.Transparent
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(optionTag)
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
                                    updateFontSize(sizeOption)
                                    showFontSizeHalfScreen = false
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = DeepPurplePrimary
                                )
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sizeOption.label,
                                    fontFamily = InterFontFamily,
                                    fontSize = sizeOption.messageSp.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = primaryTextColor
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
                        onClick = { showFontSizeHalfScreen = false },
                        modifier = Modifier.testTag("font_size_sheet_cancel")
                    ) {
                        Text("Cancel", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ChatThemeSubScreen(
    isDarkMode: Boolean,
    selectedBackgroundId: String,
    peeps: List<PeepEntity>,
    peepChatThemes: Map<String, String>,
    statusFeedbackBanner: String?,
    onSelectProvidedTheme: (String) -> Unit,
    onOpenGalleryForPeep: () -> Unit,
    onRemovePeepTheme: (PeepEntity) -> Unit,
    onBack: () -> Unit
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDarkMode) 0.55f else 0.45f)
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val activeStyle = remember(selectedBackgroundId) { ChatBackgroundStyle.fromId(selectedBackgroundId) }

    val peepsWithCustomTheme = remember(peeps, peepChatThemes) {
        peeps.mapNotNull { peep ->
            val key = peep.linkedChatId.ifBlank { peep.id }
            val uri = peepChatThemes[key] ?: peepChatThemes[peep.id]
            if (!uri.isNullOrBlank()) peep to uri else null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("chat_theme_sub_screen")
    ) {
        ChatsHeaderBar(
            title = "Chat theme",
            isDarkMode = isDarkMode,
            backTestTag = "chat_theme_back_button",
            titleTestTag = "chat_theme_header_title",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!statusFeedbackBanner.isNullOrBlank()) {
                Surface(
                    color = OnlineGreen.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_theme_status_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = OnlineGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = statusFeedbackBanner,
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryTextColor
                        )
                    }
                }
            }

            // 1. Live WhatsApp-style Chat Theme Preview
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Active Theme Preview • ${activeStyle.title}",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )

                    ChatWallpaperBackground(
                        chatBackgroundId = selectedBackgroundId,
                        isDarkMode = isDarkMode || activeStyle == ChatBackgroundStyle.DEFAULT_CLEAN,
                        patternOpacityMultiplier = 1.4f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = 1.dp,
                                color = DeepPurplePrimary.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .testTag("chat_theme_live_preview")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        ) {
                            Surface(
                                color = if (isDarkMode || activeStyle == ChatBackgroundStyle.DEFAULT_CLEAN) {
                                    Color(0xFF281D46)
                                } else {
                                    Color.White.copy(alpha = 0.94f)
                                },
                                shape = RoundedCornerShape(14.dp, 14.dp, 14.dp, 4.dp),
                                shadowElevation = 1.dp
                            ) {
                                Text(
                                    text = "Dumela! 🇧🇼 How does this chat theme look?",
                                    fontSize = 12.sp,
                                    color = if (isDarkMode || activeStyle == ChatBackgroundStyle.DEFAULT_CLEAN) {
                                        Color.White
                                    } else {
                                        Color(0xFF1A0B2E)
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .clip(RoundedCornerShape(14.dp, 14.dp, 4.dp, 14.dp))
                                    .background(MegaPurpleGradient)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Sharp! Love the colors 💜✨",
                                    fontSize = 12.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // 2. Choose an image from gallery and use as a chat theme for a specific peep
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(SoftPurpleTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = "Choose from gallery",
                                tint = DeepPurplePrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Custom Gallery Theme for a Peep",
                                fontFamily = InterFontFamily,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                            Text(
                                text = "Choose an image from gallery, then search and select a specific peep",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = secondaryTextColor
                            )
                        }
                    }

                    Button(
                        onClick = onOpenGalleryForPeep,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_theme_choose_gallery_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Choose from gallery for a specific peep",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (peepsWithCustomTheme.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Active Peep Gallery Themes (${peepsWithCustomTheme.size})",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary
                        )
                        peepsWithCustomTheme.forEach { (peep, uri) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("active_peep_theme_${peep.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MegaAvatar(
                                    avatarResName = peep.avatarResName,
                                    name = peep.name,
                                    size = 36.dp,
                                    isOnline = peep.isOnline
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = peep.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = primaryTextColor
                                    )
                                    Text(
                                        text = "Custom gallery image applied • ${peep.handle}",
                                        fontSize = 11.5.sp,
                                        color = OnlineGreen
                                    )
                                }
                                ChatWallpaperBackground(
                                    chatBackgroundId = uri,
                                    isDarkMode = isDarkMode,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                IconButton(
                                    onClick = { onRemovePeepTheme(peep) },
                                    modifier = Modifier.testTag("remove_peep_theme_${peep.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove custom peep theme",
                                        tint = MissedCallRed
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Available Themes Provided by the App (Unique Colors & Landscapes)
            val solidStyles = remember { ChatBackgroundStyle.entries.filter { it.category == ChatBackgroundCategory.SOLID_COLOR } }
            val landscapeStyles = remember { ChatBackgroundStyle.entries.filter { it.category == ChatBackgroundCategory.LANDSCAPE } }

            Text(
                text = "Unique Colors (Deep Turquoise to Classic Clean)",
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = primaryTextColor
            )

            val chunkedSolid = remember(solidStyles) { solidStyles.chunked(3) }
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("provided_app_themes_solid_grid")
            ) {
                chunkedSolid.forEach { rowStyles ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowStyles.forEach { style ->
                            val isSelected = style.id == activeStyle.id
                            ProvidedThemeTile(
                                style = style,
                                isSelected = isSelected,
                                isDarkMode = isDarkMode,
                                onClick = { onSelectProvidedTheme(style.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowStyles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Landscape Wallpapers",
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = primaryTextColor
            )

            val chunkedLandscapes = remember(landscapeStyles) { landscapeStyles.chunked(3) }
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("provided_app_themes_landscape_grid")
            ) {
                chunkedLandscapes.forEach { rowStyles ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowStyles.forEach { style ->
                            val isSelected = style.id == activeStyle.id
                            ProvidedThemeTile(
                                style = style,
                                isSelected = isSelected,
                                isDarkMode = isDarkMode,
                                onClick = { onSelectProvidedTheme(style.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowStyles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ProvidedThemeTile(
    style: ChatBackgroundStyle,
    isSelected: Boolean,
    isDarkMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) DeepPurplePrimary else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (isSelected) 2.5.dp else 1.dp

    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(borderWidth, borderColor, RoundedCornerShape(16.dp))
            .testTag("chat_theme_provided_${style.id}")
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                ChatWallpaperBackground(
                    chatBackgroundId = style.id,
                    isDarkMode = isDarkMode || style == ChatBackgroundStyle.DEEP_TURQUOISE,
                    patternOpacityMultiplier = 1.6f,
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Miniature WhatsApp-style chat bubbles inside each theme tile
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.88f))
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.End)
                                .width(48.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background( Color(style.accentHex) )
                        )
                    }
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(DeepPurplePrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = style.title,
                fontFamily = InterFontFamily,
                fontSize = 11.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) DeepPurplePrimary else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Step 1: Choose an image from gallery (via system gallery picker OR bundled gallery images).
 * Step 2: After choosing an image, search and select a specific peep to apply the gallery image as their chat theme.
 */
@Composable
private fun GalleryImagePeepThemeSubScreen(
    isDarkMode: Boolean,
    selectedImageUri: String?,
    peeps: List<PeepEntity>,
    peepChatThemes: Map<String, String>,
    onLaunchSystemGallery: () -> Unit,
    onSelectGalleryImageUri: (String) -> Unit,
    onAssignThemeToPeep: (PeepEntity, String) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val backgroundColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDarkMode) 0.55f else 0.45f)
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    val suggestedFirstFivePeeps = remember(peeps) { peeps.take(5) }
    val filteredPeeps = remember(peeps, suggestedFirstFivePeeps, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            suggestedFirstFivePeeps
        } else {
            peeps.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.handle.contains(q, ignoreCase = true) ||
                    it.city.contains(q, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("gallery_peep_picker_screen")
    ) {
        ChatsHeaderBar(
            title = if (selectedImageUri == null) "Choose Gallery Image" else "Select Peep for Chat Theme",
            isDarkMode = isDarkMode,
            backTestTag = "gallery_peep_picker_back_button",
            titleTestTag = "gallery_peep_picker_title",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Step 1: Gallery Image Picker Section
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "1. Choose an image from gallery",
                                fontFamily = InterFontFamily,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                            Text(
                                text = if (selectedImageUri != null) {
                                    "Gallery image selected • Now search and select a peep below"
                                } else {
                                    "Pick a photo from your device gallery to unlock peep selection"
                                },
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = if (selectedImageUri != null) OnlineGreen else secondaryTextColor
                            )
                        }
                        OutlinedButton(
                            onClick = onLaunchSystemGallery,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("browse_device_gallery_button")
                        ) {
                            Text("Device Gallery", fontSize = 12.sp)
                        }
                    }

                    // Selectable Gallery Photos Grid
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        BundledGalleryPhotos.forEachIndexed { index, photo ->
                            val isChosen = selectedImageUri == photo.uri
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(82.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (isChosen) 2.5.dp else 1.dp,
                                        color = if (isChosen) DeepPurplePrimary else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelectGalleryImageUri(photo.uri) }
                                    .testTag("gallery_photo_item_$index")
                            ) {
                                Image(
                                    painter = painterResource(id = photo.drawableRes),
                                    contentDescription = photo.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = if (isChosen) 0.15f else 0.32f))
                                )
                                Text(
                                    text = photo.title.substringBefore(" "),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp)
                                )
                                if (isChosen) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(DeepPurplePrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Step 2: Search and select a specific peep AFTER choosing an image
            if (selectedImageUri != null) {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_theme_peep_selector_section")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "2. Search and select a Peep for this Chat Theme",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor
                        )

                        // Preview of chosen gallery image
                        ChatWallpaperBackground(
                            chatBackgroundId = selectedImageUri,
                            isDarkMode = isDarkMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "🖼️ Gallery image ready • Tap any peep below to apply",
                                        fontSize = 12.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Search bar to search for a specific peep
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Search
                            ),
                            label = { Text("Search peep by name or @handle") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Search peep"
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear search"
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_theme_peep_search_input")
                        )

                        Text(
                            text = if (searchQuery.isBlank()) {
                                "Suggested Peeps (${filteredPeeps.size})"
                            } else {
                                "Search results (${filteredPeeps.size})"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary
                        )

                        filteredPeeps.forEach { peep ->
                            val key = peep.linkedChatId.ifBlank { peep.id }
                            val hasThisTheme = peepChatThemes[key] == selectedImageUri ||
                                peepChatThemes[peep.id] == selectedImageUri

                            Surface(
                                onClick = { onAssignThemeToPeep(peep, selectedImageUri) },
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_theme_select_peep_${peep.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        MegaAvatar(
                                            avatarResName = peep.avatarResName,
                                            name = peep.name,
                                            size = 40.dp,
                                            isOnline = peep.isOnline
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = peep.name,
                                                fontFamily = InterFontFamily,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = primaryTextColor
                                            )
                                            Text(
                                                text = "${peep.handle} • ${peep.city}",
                                                fontFamily = InterFontFamily,
                                                fontSize = 12.sp,
                                                color = secondaryTextColor
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = { onAssignThemeToPeep(peep, selectedImageUri) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (hasThisTheme) OnlineGreen else DeepPurplePrimary
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("chat_theme_apply_peep_${peep.id}")
                                    ) {
                                        Text(
                                            text = if (hasThisTheme) "Applied" else "Select",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatsHeaderBar(
    title: String,
    isDarkMode: Boolean,
    backTestTag: String,
    titleTestTag: String,
    onBack: () -> Unit
) {
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val dividerColor = if (isDarkMode) {
        MaterialTheme.colorScheme.outlineVariant
    } else {
        Color(0xFFE5E7EB)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag(backTestTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = primaryTextColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = primaryTextColor,
                modifier = Modifier.testTag(titleTestTag)
            )
        }

        HorizontalDivider(thickness = 0.7.dp, color = dividerColor)
    }
}

@Composable
private fun ChatsSectionNavCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    cardColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = cardColor,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SoftPurpleTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = DeepPurplePrimary
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = title,
                        fontFamily = InterFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )
                    Text(
                        text = subtitle,
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        color = secondaryTextColor
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = secondaryTextColor
            )
        }
    }
}
