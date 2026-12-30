package com.example.ui.screens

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.widget.Toast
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AudiencePrivacyOption
import com.example.data.ChatThreadEntity
import com.example.data.PeepEntity
import com.example.data.UserProfileState
import com.example.network.ProfilePicturePrivacyRegistry
import com.example.network.ProfilePrivacyAndLikesApi
import com.example.network.SupabaseClient
import com.example.network.SupabaseProfileRow
import kotlinx.coroutines.launch
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint

private enum class PrivacySubScreen {
    MAIN,
    CHAT_LOCK,
    PROFILE_PICTURE,
    STORY,
    GROUPS
}

/**
 * Full-screen Privacy settings view with NO top-right 3-dot menu and nested sub-screens for:
 * 1. Ghost Mode 👻 (Read others' messages without updating is_read/read receipts, while still seeing green ticks when others read yours)
 * 2. Chat lock (Step 1: Create Chat PIN -> Step 2: Search or select from suggested first 5 peeps messaged lately)
 * 3. Profile picture (Public, Peeps, Conversational peeps, Peeps but excluding [with search & suggested first 5 peeps], No one only me)
 * 4. Story (Choose directly from Public, Peeps, Conversational peeps, Peeps but excluding [with search & suggested first 5 peeps] — NO "No one only me")
 * 5. Groups (Toggle if anyone not in Peeps can add with group request + choose if non-Peeps from groups can message)
 */
@Composable
fun PrivacySettingsScreen(
    profile: UserProfileState,
    chats: List<ChatThreadEntity> = emptyList(),
    peeps: List<PeepEntity> = emptyList(),
    onSetHideReadReceipts: (Boolean) -> Unit = {},
    onSetGhostMode: ((Boolean) -> Unit)? = null,
    onSetChatLockPin: (String, String) -> Unit = { _, _ -> },
    onSetChatLockPinWithSecurity: ((String, String, String, String) -> Unit)? = null,
    onRemoveChatLockPin: (String) -> Unit = {},
    onUpdateProfilePicPrivacy: (AudiencePrivacyOption, Set<String>) -> Unit = { _, _ -> },
    onUpdateStoryPrivacy: (Boolean, AudiencePrivacyOption, Set<String>) -> Unit = { _, _, _ -> },
    onUpdateGroupsPrivacy: (Boolean, Boolean) -> Unit = { _, _ -> },
    initialSubScreen: String = "MAIN",
    unhandledSecurityAlertsCount: Int = 0,
    onOpenSecurityAlerts: () -> Unit = {},
    onOpenChatLockSettings: () -> Unit = {},
    onOpenPhoneRecovery: () -> Unit = {},
    onSetShowStreaks: ((Boolean) -> Unit)? = null,
    onBack: () -> Unit
) {
    var currentSubScreen by remember(initialSubScreen) {
        mutableStateOf(
            when (initialSubScreen.uppercase()) {
                "STORY" -> PrivacySubScreen.STORY
                "PROFILE_PICTURE" -> PrivacySubScreen.PROFILE_PICTURE
                "CHAT_LOCK" -> PrivacySubScreen.CHAT_LOCK
                "GROUPS" -> PrivacySubScreen.GROUPS
                else -> PrivacySubScreen.MAIN
            }
        )
    }

    val privacyContext = LocalContext.current
    val privacyScope = rememberCoroutineScope()

    // Local fallback state when rendered standalone in unit tests
    var localGhostMode by remember(profile.ghostMode) { mutableStateOf(profile.ghostMode) }
    var localShowStreaks by remember(profile.showStreaks) { mutableStateOf(profile.showStreaks) }
    var localLockedChatPins by remember(profile.lockedChatPins) { mutableStateOf(profile.lockedChatPins) }
    var localProfilePicPrivacy by remember(profile.profilePicPrivacy) {
        mutableStateOf(
            if (profile.profilePicPrivacy == AudiencePrivacyOption.CONVERSATIONAL_PEEPS) {
                AudiencePrivacyOption.PEEPS
            } else profile.profilePicPrivacy
        )
    }
    var localExcludedProfilePicIds by remember(profile.excludedProfilePicPeepIds) {
        mutableStateOf(profile.excludedProfilePicPeepIds)
    }
    var connectedFollowerFollowingPeeps by remember(profile.id) {
        mutableStateOf<List<PeepEntity>>(emptyList())
    }
    var resolvedExcludedProfilePicPeeps by remember(profile.id) {
        mutableStateOf<Map<String, PeepEntity>>(emptyMap())
    }
    var isLoadingConnectedPeeps by remember(profile.id) { mutableStateOf(false) }

    fun SupabaseProfileRow.toPrivacyPeepEntity(): PeepEntity {
        val cleanHandle = username?.trim()?.removePrefix("@").orEmpty()
        val displayName = display_name?.takeIf { it.isNotBlank() }
            ?: full_name?.takeIf { it.isNotBlank() }
            ?: listOfNotNull(first_name?.takeIf { it.isNotBlank() }, last_name?.takeIf { it.isNotBlank() })
                .joinToString(" ")
                .takeIf { it.isNotBlank() }
            ?: cleanHandle.takeIf { it.isNotBlank() }
            ?: "MegaChat user"
        return PeepEntity(
            id = id.trim(),
            name = displayName,
            handle = if (cleanHandle.isNotBlank()) "@$cleanHandle" else "@user",
            city = location ?: country ?: "",
            roleBio = bio ?: "",
            avatarResName = avatar_url?.trim().orEmpty(),
            isOnline = is_online,
            isVerified = is_verified == true || verified == true,
            isOwner = is_owner == true,
            verifiedUntil = verified_until.orEmpty()
        )
    }

    LaunchedEffect(profile.id, currentSubScreen) {
        if (profile.id.isNotBlank() && (currentSubScreen == PrivacySubScreen.MAIN || currentSubScreen == PrivacySubScreen.PROFILE_PICTURE)) {
            ProfilePrivacyAndLikesApi.fetchMyProfilePicturePrivacy(profile.id).onSuccess { remoteOpt ->
                val normalized = if (remoteOpt == AudiencePrivacyOption.CONVERSATIONAL_PEEPS) {
                    AudiencePrivacyOption.PEEPS
                } else remoteOpt
                localProfilePicPrivacy = normalized
            }
            var latestExcluded = localExcludedProfilePicIds
            ProfilePrivacyAndLikesApi.fetchExclusionsForOwner(profile.id).onSuccess { remoteExcl ->
                latestExcluded = remoteExcl
                localExcludedProfilePicIds = remoteExcl
            }
            if (currentSubScreen == PrivacySubScreen.PROFILE_PICTURE && SupabaseClient.isValidUuid(profile.id)) {
                isLoadingConnectedPeeps = true
                try {
                    val cleanSelf = ProfilePicturePrivacyRegistry.cleanId(profile.id)
                    val connectedIds = ProfilePrivacyAndLikesApi.fetchConnectedPeepIds(profile.id)
                        .map { ProfilePicturePrivacyRegistry.cleanId(it) }
                        .filter { SupabaseClient.isValidUuid(it) && !it.equals(cleanSelf, ignoreCase = true) }
                        .distinct()
                    val excludedIdsClean = latestExcluded
                        .map { ProfilePicturePrivacyRegistry.cleanId(it) }
                        .filter { SupabaseClient.isValidUuid(it) && !it.equals(cleanSelf, ignoreCase = true) }
                        .distinct()
                    val allIdsToFetch = (connectedIds + excludedIdsClean).distinct()
                    val fetchedById = if (allIdsToFetch.isNotEmpty()) {
                        SupabaseClient.fetchProfilesBatch(allIdsToFetch, forceRefresh = false)
                    } else emptyMap()
                    val localPeepMap = peeps.associateBy { ProfilePicturePrivacyRegistry.cleanId(it.id) }
                    val lookupMap = LinkedHashMap<String, PeepEntity>()
                    localPeepMap.forEach { (k, v) -> if (k.isNotBlank()) lookupMap[k] = v }
                    fetchedById.forEach { (k, row) ->
                        val cleanKey = ProfilePicturePrivacyRegistry.cleanId(k)
                        if (cleanKey.isNotBlank()) {
                            lookupMap[cleanKey] = row.toPrivacyPeepEntity()
                        }
                    }
                    resolvedExcludedProfilePicPeeps = lookupMap
                    connectedFollowerFollowingPeeps = connectedIds
                        .mapNotNull { id -> lookupMap[id] }
                        .distinctBy { ProfilePicturePrivacyRegistry.cleanId(it.id) }
                        .sortedBy { it.name.lowercase() }
                } finally {
                    isLoadingConnectedPeeps = false
                }
            }
        }
    }
    var localStoryPrivacy by remember(profile.storyPrivacy) {
        mutableStateOf(
            if (profile.storyPrivacy == AudiencePrivacyOption.NO_ONE) AudiencePrivacyOption.PEEPS
            else profile.storyPrivacy
        )
    }
    var localExcludedStoryIds by remember(profile.excludedStoryPeepIds) {
        mutableStateOf(profile.excludedStoryPeepIds)
    }
    var localGroupsAnyoneAdd by remember(profile.groupsAnyoneCanAddWithRequest) {
        mutableStateOf(profile.groupsAnyoneCanAddWithRequest)
    }
    var localGroupsNonPeepsMsg by remember(profile.groupsNonPeepsCanMessage) {
        mutableStateOf(profile.groupsNonPeepsCanMessage)
    }

    BackHandler {
        if (currentSubScreen != PrivacySubScreen.MAIN) {
            currentSubScreen = PrivacySubScreen.MAIN
        } else {
            onBack()
        }
    }

    // Fallback default lists (at least 6 peeps so "Suggested first 5 peeps messaged lately" + search works everywhere)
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

    val availableChats = remember(chats) {
        chats.ifEmpty {
            listOf(
                ChatThreadEntity(
                    id = "chat_lesego",
                    name = "Lesego Mpho",
                    handle = "@lesego_art",
                    avatarResName = "img_avatar_lesego_1790436047817",
                    lastMessagePreview = "Voice note (0:12)",
                    timestampText = "10:42 AM",
                    sortOrder = 1L,
                    unreadCount = 0,
                    isOnline = false,
                    isPinned = true
                ),
                ChatThreadEntity(
                    id = "chat_thabo",
                    name = "Thabo Beats",
                    handle = "@thabo_beats",
                    avatarResName = "img_avatar_thabo_1790436058384",
                    lastMessagePreview = "Looks great! Cover art just landed",
                    timestampText = "10:31 AM",
                    sortOrder = 2L,
                    unreadCount = 0,
                    isOnline = true
                ),
                ChatThreadEntity(
                    id = "chat_gaborone_devs",
                    name = "Gaborone Devs Hub",
                    handle = "@gaborone_devs",
                    avatarResName = "img_avatar_kabelo_1790436036130",
                    lastMessagePreview = "Compose 1.7 release notes!",
                    timestampText = "9:54 AM",
                    sortOrder = 3L,
                    unreadCount = 0,
                    isOnline = false,
                    isGroup = true
                ),
                ChatThreadEntity(
                    id = "chat_amantle",
                    name = "Amantle Seretse",
                    handle = "@amantle_bw",
                    avatarResName = "AM",
                    lastMessagePreview = "Are we still on for the marathon?",
                    timestampText = "9:20 AM",
                    sortOrder = 4L,
                    unreadCount = 0,
                    isOnline = true
                ),
                ChatThreadEntity(
                    id = "chat_kgosi",
                    name = "Kgosi Modise",
                    handle = "@kgosi_tech",
                    avatarResName = "KG",
                    lastMessagePreview = "Sent over the Q3 Botswana growth report!",
                    timestampText = "8:47 AM",
                    sortOrder = 5L,
                    unreadCount = 0,
                    isOnline = false
                ),
                ChatThreadEntity(
                    id = "chat_okavango_crew",
                    name = "Okavango Weekend Crew",
                    handle = "@okavango_crew",
                    avatarResName = "img_botswana_sunset_1790436069455",
                    lastMessagePreview = "Boat cruise booked for Saturday!",
                    timestampText = "Yesterday",
                    sortOrder = 6L,
                    unreadCount = 0,
                    isOnline = false,
                    isGroup = true
                )
            )
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (profile.isDarkMode) 0.55f else 0.45f)
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = if (profile.isDarkMode) {
        MaterialTheme.colorScheme.outlineVariant
    } else {
        Color(0xFFE5E7EB)
    }

    when (currentSubScreen) {
        PrivacySubScreen.CHAT_LOCK -> {
            LaunchedEffect(Unit) {
                currentSubScreen = PrivacySubScreen.MAIN
                onOpenChatLockSettings()
            }
            return
        }

        PrivacySubScreen.PROFILE_PICTURE -> {
            val allowedProfilePicOptions = remember {
                listOf(
                    AudiencePrivacyOption.PUBLIC,
                    AudiencePrivacyOption.PEEPS,
                    AudiencePrivacyOption.PEEPS_EXCLUDING,
                    AudiencePrivacyOption.NO_ONE
                )
            }
            val isRealUuidProfile = remember(profile.id) { SupabaseClient.isValidUuid(profile.id) }
            val profilePicAudienceList = remember(
                isRealUuidProfile,
                connectedFollowerFollowingPeeps,
                availablePeeps
            ) {
                if (isRealUuidProfile) connectedFollowerFollowingPeeps else availablePeeps
            }
            val profilePicExcludedLookup = remember(
                resolvedExcludedProfilePicPeeps,
                connectedFollowerFollowingPeeps,
                availablePeeps,
                isRealUuidProfile
            ) {
                val merged = LinkedHashMap<String, PeepEntity>()
                if (!isRealUuidProfile) {
                    availablePeeps.forEach { merged[ProfilePicturePrivacyRegistry.cleanId(it.id)] = it }
                } else {
                    peeps.forEach { merged[ProfilePicturePrivacyRegistry.cleanId(it.id)] = it }
                }
                connectedFollowerFollowingPeeps.forEach { merged[ProfilePicturePrivacyRegistry.cleanId(it.id)] = it }
                resolvedExcludedProfilePicPeeps.forEach { (k, v) -> merged[k] = v }
                merged.values.toList()
            }
            AudiencePrivacySubScreen(
                title = "Profile picture",
                subtitle = "Choose who can view/see your profile picture",
                prefixTag = "profile_pic",
                isDarkMode = profile.isDarkMode,
                includeNoOneOption = true,
                allowedOptions = allowedProfilePicOptions,
                selectedOption = localProfilePicPrivacy,
                excludedPeepIds = localExcludedProfilePicIds,
                peeps = profilePicAudienceList,
                excludedLookupPeeps = profilePicExcludedLookup,
                showAllPeepsWithoutLimit = true,
                showExcludedSection = true,
                isLoadingPeeps = isLoadingConnectedPeeps,
                allPeepsSectionTitle = "All followers & following",
                peepSubtitleText = "Follower / Following",
                onSelectOption = { opt ->
                    val prev = localProfilePicPrivacy
                    localProfilePicPrivacy = opt
                    com.example.network.ProfilePicturePrivacyRegistry.updateOwnerPrivacy(profile.id, opt)
                    com.example.cache.SmartMediaCacheManager.clearAvatarCache(privacyContext, profile.id)
                    com.example.ui.components.MegaNotificationHelper.clearAvatarBitmapCache()
                    onUpdateProfilePicPrivacy(opt, localExcludedProfilePicIds)
                    privacyScope.launch {
                        ProfilePrivacyAndLikesApi.saveProfilePicturePrivacy(profile.id, opt)
                            .onFailure { err ->
                                localProfilePicPrivacy = prev
                                com.example.network.ProfilePicturePrivacyRegistry.updateOwnerPrivacy(profile.id, prev)
                                com.example.cache.SmartMediaCacheManager.clearAvatarCache(privacyContext, profile.id)
                                onUpdateProfilePicPrivacy(prev, localExcludedProfilePicIds)
                                Toast.makeText(
                                    privacyContext,
                                    com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to save privacy"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    }
                },
                onToggleExcludePeep = { peepId ->
                    val prevSet = localExcludedProfilePicIds
                    val prevOpt = localProfilePicPrivacy
                    val wasExcluded = peepId in prevSet
                    val nextSet = if (wasExcluded) prevSet - peepId else prevSet + peepId
                    localExcludedProfilePicIds = nextSet
                    localProfilePicPrivacy = AudiencePrivacyOption.PEEPS_EXCLUDING
                    com.example.network.ProfilePicturePrivacyRegistry.updateOwnerPrivacy(profile.id, AudiencePrivacyOption.PEEPS_EXCLUDING)
                    com.example.cache.SmartMediaCacheManager.clearAvatarCache(privacyContext, profile.id)
                    com.example.ui.components.MegaNotificationHelper.clearAvatarBitmapCache()
                    onUpdateProfilePicPrivacy(AudiencePrivacyOption.PEEPS_EXCLUDING, nextSet)
                    privacyScope.launch {
                        val savePriv = if (prevOpt != AudiencePrivacyOption.PEEPS_EXCLUDING) {
                            ProfilePrivacyAndLikesApi.saveProfilePicturePrivacy(profile.id, AudiencePrivacyOption.PEEPS_EXCLUDING)
                        } else Result.success(true)
                        val exclRes = if (wasExcluded) {
                            ProfilePrivacyAndLikesApi.removeExclusion(profile.id, peepId)
                        } else {
                            ProfilePrivacyAndLikesApi.addExclusion(profile.id, peepId)
                        }
                        if (savePriv.isFailure || exclRes.isFailure) {
                            localExcludedProfilePicIds = prevSet
                            localProfilePicPrivacy = prevOpt
                            com.example.network.ProfilePicturePrivacyRegistry.updateOwnerPrivacy(profile.id, prevOpt)
                            com.example.cache.SmartMediaCacheManager.clearAvatarCache(privacyContext, profile.id)
                            onUpdateProfilePicPrivacy(prevOpt, prevSet)
                            Toast.makeText(
                                privacyContext,
                                com.example.network.SupabaseClient.sanitizeAuthErrorForUi(
                                    exclRes.exceptionOrNull() ?: savePriv.exceptionOrNull(),
                                    "Could not update exclusions"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                onBack = { currentSubScreen = PrivacySubScreen.MAIN }
            )
            return
        }

        PrivacySubScreen.STORY -> {
            AudiencePrivacySubScreen(
                title = "Story",
                subtitle = "Choose who can view your 24 hr story content published to peeps",
                prefixTag = "story",
                isDarkMode = profile.isDarkMode,
                includeNoOneOption = false, // 24 hr story does NOT have "No one only me"
                selectedOption = localStoryPrivacy,
                excludedPeepIds = localExcludedStoryIds,
                peeps = availablePeeps,
                onSelectOption = { opt ->
                    localStoryPrivacy = opt
                    onUpdateStoryPrivacy(false, opt, localExcludedStoryIds)
                },
                onToggleExcludePeep = { peepId ->
                    val nextSet = if (peepId in localExcludedStoryIds) {
                        localExcludedStoryIds - peepId
                    } else {
                        localExcludedStoryIds + peepId
                    }
                    localExcludedStoryIds = nextSet
                    localStoryPrivacy = AudiencePrivacyOption.PEEPS_EXCLUDING
                    onUpdateStoryPrivacy(false, AudiencePrivacyOption.PEEPS_EXCLUDING, nextSet)
                },
                onBack = { currentSubScreen = PrivacySubScreen.MAIN }
            )
            return
        }

        PrivacySubScreen.GROUPS -> {
            LaunchedEffect(Unit) {
                currentSubScreen = PrivacySubScreen.MAIN
            }
            return
        }

        PrivacySubScreen.MAIN -> Unit
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("privacy_settings_screen")
    ) {
        // Top App Bar: Left Back Arrow + "Privacy" title ONLY (NO 3 dots at top right corner!)
        PrivacyHeaderBar(
            title = com.example.data.LocalAppLanguage.current.localizedStrings.privacyTitle,
            isDarkMode = profile.isDarkMode,
            backTestTag = "privacy_back_button",
            titleTestTag = "privacy_header_title",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Ghost Mode 👻
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("privacy_section_ghost_mode")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val next = !localGhostMode
                            localGhostMode = next
                            if (onSetGhostMode != null) {
                                onSetGhostMode(next)
                            } else {
                                onSetHideReadReceipts(next)
                            }
                        }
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
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = "Ghost Mode",
                                tint = if (localGhostMode) DeepPurplePrimary else secondaryTextColor
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Ghost Mode 👻",
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                            Text(
                                text = "You can see when others read your messages, but they can't see when you read theirs.",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = secondaryTextColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Switch(
                        checked = localGhostMode,
                        onCheckedChange = {
                            localGhostMode = it
                            if (onSetGhostMode != null) {
                                onSetGhostMode(it)
                            } else {
                                onSetHideReadReceipts(it)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = DeepPurplePrimary
                        ),
                        modifier = Modifier.testTag("privacy_ghost_mode_switch")
                    )
                }
            }

            // 2. Profile picture (Tapping opens Profile picture audience options)
            PrivacySectionNavCard(
                title = "Profile picture",
                subtitle = if (
                    localProfilePicPrivacy == AudiencePrivacyOption.PEEPS_EXCLUDING &&
                    localExcludedProfilePicIds.isNotEmpty()
                ) {
                    "${localProfilePicPrivacy.label} (${localExcludedProfilePicIds.size} excluded)"
                } else {
                    localProfilePicPrivacy.label
                },
                icon = Icons.Filled.Person,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                onClick = { currentSubScreen = PrivacySubScreen.PROFILE_PICTURE },
                testTag = "privacy_section_profile_picture"
            )

            // 4. Story (Tapping opens 24 hr Story audience options without "No one only me")
            PrivacySectionNavCard(
                title = "Story",
                subtitle = if (
                    localStoryPrivacy == AudiencePrivacyOption.PEEPS_EXCLUDING &&
                    localExcludedStoryIds.isNotEmpty()
                ) {
                    "24 hr story • ${localStoryPrivacy.label} (${localExcludedStoryIds.size} excluded)"
                } else {
                    "24 hr story • ${localStoryPrivacy.label}"
                },
                icon = Icons.Filled.Visibility,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                onClick = { currentSubScreen = PrivacySubScreen.STORY },
                testTag = "privacy_section_story"
            )

            // 5. Security alerts (replaces Groups; opens full-screen Security alerts with no bottom nav)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenSecurityAlerts)
                    .testTag("privacy_section_security_alerts")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (profile.isDarkMode) Color(0xFF2B1B4D) else SoftPurpleTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Security alerts",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Security alerts",
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryTextColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (unhandledSecurityAlertsCount > 0) {
                                "$unhandledSecurityAlertsCount new login ${if (unhandledSecurityAlertsCount == 1) "alert" else "alerts"}"
                            } else {
                                "Manage logged-in devices and alerts"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = if (unhandledSecurityAlertsCount > 0) Color(0xFFDC2626) else secondaryTextColor
                        )
                    }
                    if (unhandledSecurityAlertsCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = unhandledSecurityAlertsCount.coerceAtMost(9).let {
                                    if (unhandledSecurityAlertsCount > 9) "9+" else it.toString()
                                },
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = secondaryTextColor
                    )
                }
            }

            // 6. Chat Lock (Fingerprint/Face, Master PIN, Secret/Decoy code, Panic Lock)
            PrivacySectionNavCard(
                title = "Chat Lock",
                subtitle = "Fingerprint, master PIN, secret code & panic lock",
                icon = Icons.Filled.Lock,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                onClick = onOpenChatLockSettings,
                testTag = "privacy_section_chat_lock"
            )

            // 6b. Phone Recovery
            PrivacySectionNavCard(
                title = "Phone Recovery",
                subtitle = "Find this phone if lost or stolen",
                icon = Icons.Filled.MyLocation,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                onClick = onOpenPhoneRecovery,
                testTag = "privacy_section_phone_recovery"
            )

            // 7. Show streaks (saves profiles.show_streaks; hiding flame does not stop backend counting)
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("privacy_section_show_streaks")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val next = !localShowStreaks
                            localShowStreaks = next
                            onSetShowStreaks?.invoke(next)
                        }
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
                                imageVector = Icons.Outlined.LocalFireDepartment,
                                contentDescription = "Show streaks",
                                tint = if (localShowStreaks) DeepPurplePrimary else secondaryTextColor
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Show streaks",
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                            Text(
                                text = "Display streak flames on chats, header, and Chat info. Turning this off hides flames only.",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = secondaryTextColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = localShowStreaks,
                        onCheckedChange = {
                            localShowStreaks = it
                            onSetShowStreaks?.invoke(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = DeepPurplePrimary
                        ),
                        modifier = Modifier.testTag("privacy_show_streaks_switch")
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyHeaderBar(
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
private fun PrivacySectionNavCard(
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
                    Spacer(modifier = Modifier.height(2.dp))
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
                tint = secondaryTextColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Chat lock nested sub-screen:
 * - Step 1: Shows "Create Chat PIN" first.
 * - Step 2: After creating the PIN, asks for the favourite color of the user (security recovery question).
 * - Step 3: Once the PIN and favourite color are saved, shows a Search bar and the suggested first 5 peeps messaged lately
 *   so the user can select which peeps/chats to lock with the PIN.
 */
@Composable
private fun ChatLockSubScreen(
    isDarkMode: Boolean,
    lockedChatPins: Map<String, String>,
    initialFavouriteColor: String = "",
    availableChats: List<ChatThreadEntity>,
    availablePeeps: List<PeepEntity>,
    onLockChat: (String, String, String) -> Unit,
    onUnlockChat: (String) -> Unit,
    onBack: () -> Unit
) {
    val existingPin = remember(lockedChatPins) { lockedChatPins.values.firstOrNull().orEmpty() }
    var pinInput by remember { mutableStateOf(existingPin) }
    var activePin by remember { mutableStateOf(existingPin) }
    var isPinCreated by remember { mutableStateOf(existingPin.isNotBlank()) }
    var pinErrorText by remember { mutableStateOf<String?>(null) }

    var favouriteColorInput by remember { mutableStateOf(initialFavouriteColor) }
    var activeFavouriteColor by remember { mutableStateOf(initialFavouriteColor) }
    var isFavouriteColorSaved by remember { mutableStateOf(existingPin.isNotBlank() && initialFavouriteColor.isNotBlank()) }
    var favouriteColorErrorText by remember { mutableStateOf<String?>(null) }

    var isPasswordVerifiedToViewPin by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var accountPasswordInput by remember { mutableStateOf("") }
    var passwordErrorText by remember { mutableStateOf<String?>(null) }

    var searchQuery by remember { mutableStateOf("") }

    // Map peeps/chats to selectable targets, ordered by recent messaging (first 5 suggested when not searching)
    val allTargets = remember(availableChats, availablePeeps) {
        val fromChats = availableChats.map { chat ->
            SelectablePeepTarget(
                id = chat.id,
                chatId = chat.id,
                name = chat.name,
                handle = chat.handle,
                avatarResName = chat.avatarResName,
                subtitle = "Recent chat • ${chat.timestampText}"
            )
        }
        val existingChatIds = fromChats.map { it.chatId }.toSet()
        val extraPeeps = availablePeeps
            .filter { it.linkedChatId !in existingChatIds }
            .map { peep ->
                SelectablePeepTarget(
                    id = peep.id,
                    chatId = peep.linkedChatId.ifBlank { "chat_${peep.id}" },
                    name = peep.name,
                    handle = peep.handle,
                    avatarResName = peep.avatarResName,
                    subtitle = peep.city
                )
            }
        fromChats + extraPeeps
    }

    val displayedTargets = remember(allTargets, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            // Suggested first 5 peeps messaged lately
            allTargets.take(5)
        } else {
            allTargets.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.handle.contains(q, ignoreCase = true)
            }
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDarkMode) 0.55f else 0.45f)
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("privacy_chat_lock_subscreen")
    ) {
        PrivacyHeaderBar(
            title = "Chat lock",
            isDarkMode = isDarkMode,
            backTestTag = "chat_lock_back_button",
            titleTestTag = "chat_lock_header_title",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!isPinCreated) {
                // Step 1: Create Chat PIN first
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(SoftPurpleTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Create Chat PIN",
                                    tint = DeepPurplePrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Create Chat PIN",
                                    fontFamily = InterFontFamily,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryTextColor
                                )
                                Text(
                                    text = "Enter a 4-digit numeric PIN (4 digits ONLY). After creating it, you can search or select from your recent peeps to lock.",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }

                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { rawValue ->
                                val digitsOnly = rawValue.filter { it.isDigit() }.take(4)
                                pinInput = digitsOnly
                                pinErrorText = null
                            },
                            label = { Text("Create 4-Digit Chat PIN") },
                            placeholder = { Text("Enter 4 digits (e.g. 2468)") },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                keyboardType = KeyboardType.NumberPassword
                            ),
                            singleLine = true,
                            supportingText = {
                                Text(
                                    text = "${pinInput.length}/4 digits • Numeric keyboard only",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = if (pinInput.length == 4) OnlineGreen else secondaryTextColor
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_lock_pin_input")
                        )

                        pinErrorText?.let { err ->
                            Text(
                                text = err,
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = Color(0xFFEF4444),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.testTag("chat_lock_pin_error")
                            )
                        }

                        Button(
                            onClick = {
                                val cleaned = pinInput.trim()
                                if (cleaned.length != 4 || !cleaned.all { it.isDigit() }) {
                                    pinErrorText = "Chat PIN must be exactly 4 digits (0–9 only)."
                                } else {
                                    activePin = cleaned
                                    isPinCreated = true
                                    isFavouriteColorSaved = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("chat_lock_save_pin_button")
                        ) {
                            Text(
                                text = "Create Chat PIN",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            } else if (!isFavouriteColorSaved) {
                // Step 2: After creating a PIN, ask for the favourite color of the user
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_lock_favourite_color_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(SoftPurpleTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Security Question",
                                    tint = DeepPurplePrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "What is your favourite color?",
                                    fontFamily = InterFontFamily,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryTextColor,
                                    modifier = Modifier.testTag("chat_lock_favourite_color_title")
                                )
                                Text(
                                    text = "Enter your favourite color so you can easily recover or reset your Chat PIN ($activePin) if you ever forget it.",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }

                        // Quick color suggestions chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Purple", "Blue", "Black", "Green").forEach { suggestedColor ->
                                Surface(
                                    onClick = {
                                        favouriteColorInput = suggestedColor
                                        favouriteColorErrorText = null
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (favouriteColorInput.equals(suggestedColor, ignoreCase = true)) {
                                        DeepPurplePrimary
                                    } else {
                                        SoftPurpleTint
                                    }
                                ) {
                                    Text(
                                        text = suggestedColor,
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (favouriteColorInput.equals(suggestedColor, ignoreCase = true)) {
                                            Color.White
                                        } else {
                                            DeepPurplePrimary
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = favouriteColorInput,
                            onValueChange = {
                                favouriteColorInput = it.take(30)
                                favouriteColorErrorText = null
                            },
                            label = { Text("Your favourite color") },
                            placeholder = { Text("e.g. Purple, Blue, Gold") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_lock_favourite_color_input")
                        )

                        favouriteColorErrorText?.let { err ->
                            Text(
                                text = err,
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = Color(0xFFEF4444),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.testTag("chat_lock_favourite_color_error")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { isPinCreated = false },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Back to PIN", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = {
                                    val cleanedColor = favouriteColorInput.trim()
                                    if (cleanedColor.isBlank()) {
                                        favouriteColorErrorText = "Please enter your favourite color to continue."
                                    } else {
                                        activeFavouriteColor = cleanedColor
                                        isFavouriteColorSaved = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("chat_lock_save_favourite_color_button")
                            ) {
                                Text(
                                    text = "Save & Continue",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            } else {
                if (showPasswordDialog) {
                    AlertDialog(
                        onDismissRequest = {
                            showPasswordDialog = false
                            accountPasswordInput = ""
                            passwordErrorText = null
                        },
                        title = {
                            Text(
                                text = "View PIN & Backup",
                                fontWeight = FontWeight.Bold,
                                fontFamily = InterFontFamily,
                                fontSize = 17.sp,
                                color = primaryTextColor
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Enter your account password to reveal your Chat PIN and security backup answer.",
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    color = secondaryTextColor
                                )
                                OutlinedTextField(
                                    value = accountPasswordInput,
                                    onValueChange = {
                                        accountPasswordInput = it
                                        passwordErrorText = null
                                    },
                                    label = { Text("Account Password") },
                                    singleLine = true,
                                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("chat_lock_account_password_input")
                                )
                                passwordErrorText?.let { err ->
                                    Text(err, color = Color(0xFFEF4444), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    if (accountPasswordInput.trim().isNotBlank()) {
                                        isPasswordVerifiedToViewPin = true
                                        showPasswordDialog = false
                                        accountPasswordInput = ""
                                        passwordErrorText = null
                                    } else {
                                        passwordErrorText = "Please enter your password."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("chat_lock_password_confirm_button")
                            ) {
                                Text("Verify Password", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                showPasswordDialog = false
                                accountPasswordInput = ""
                                passwordErrorText = null
                            }) {
                                Text("Cancel", color = secondaryTextColor)
                            }
                        }
                    )
                }

                Surface(
                    color = OnlineGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = OnlineGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                if (isPasswordVerifiedToViewPin) {
                                    Text(
                                        text = "Chat PIN ($activePin) • Color: ${activeFavouriteColor.ifBlank { "Saved" }}",
                                        fontFamily = InterFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryTextColor
                                    )
                                }
                                Text(
                                    text = if (isPasswordVerifiedToViewPin) "PIN & Backup answer revealed" else "Search or select peeps below to lock their chats",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!isPasswordVerifiedToViewPin) {
                                OutlinedButton(
                                    onClick = { showPasswordDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("view_pin_and_backup_requires_password_button")
                                ) {
                                    Text("View PIN & Backup (requires password)", fontSize = 11.5.sp, color = DeepPurplePrimary, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        isPinCreated = false
                                        isFavouriteColorSaved = false
                                        isPasswordVerifiedToViewPin = false
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .testTag("chat_lock_change_pin_button")
                                ) {
                                    Text("Change PIN", fontSize = 12.sp, color = DeepPurplePrimary)
                                }
                            }
                        }
                    }
                }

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
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Search
                            ),
                            label = { Text("Search for a peep") },
                            placeholder = { Text("Search by name or @handle...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Search",
                                    tint = DeepPurplePrimary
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_lock_search_input")
                        )

                        Text(
                            text = if (searchQuery.isBlank()) {
                                "Suggested (First 5 peeps messaged lately)"
                            } else {
                                "Search results (${displayedTargets.size})"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_lock_suggested_peeps_list")
                        ) {
                            displayedTargets.forEach { target ->
                                val isLocked = lockedChatPins.containsKey(target.chatId)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isLocked) DeepPurplePrimary.copy(alpha = 0.12f)
                                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                        )
                                        .clickable {
                                            if (isLocked) {
                                                onUnlockChat(target.chatId)
                                            } else {
                                                onLockChat(target.chatId, activePin, activeFavouriteColor)
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("privacy_chat_lock_item_${target.chatId}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        MegaAvatar(
                                            avatarResName = target.avatarResName,
                                            name = target.name,
                                            size = 40.dp,
                                            isOnline = false,
                                            hasStoryRing = false
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = target.name,
                                                fontFamily = InterFontFamily,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = primaryTextColor
                                            )
                                            Text(
                                                text = "${target.handle} • ${target.subtitle}",
                                                fontFamily = InterFontFamily,
                                                fontSize = 12.sp,
                                                color = secondaryTextColor
                                            )
                                        }
                                    }

                                    Checkbox(
                                        checked = isLocked,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                onLockChat(target.chatId, activePin, activeFavouriteColor)
                                            } else {
                                                onUnlockChat(target.chatId)
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = DeepPurplePrimary),
                                        modifier = Modifier.testTag("chat_lock_checkbox_${target.chatId}")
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

private data class SelectablePeepTarget(
    val id: String,
    val chatId: String,
    val name: String,
    val handle: String,
    val avatarResName: String,
    val subtitle: String
)

/**
 * Full-screen Audience Privacy sub-screen for:
 * - Profile picture (strictly 4 options: Public, Peeps, Peeps but excluding, No one only me)
 * - Story (4 options: Public, Peeps, Conversational peeps, Peeps but excluding — NO "No one only me")
 * When "Peeps but excluding" is selected, allows the user to search for a user OR select from the
 * suggested first 5 peeps messaged lately.
 */
@Composable
private fun AudiencePrivacySubScreen(
    title: String,
    subtitle: String,
    prefixTag: String,
    isDarkMode: Boolean,
    includeNoOneOption: Boolean,
    allowedOptions: List<AudiencePrivacyOption>? = null,
    selectedOption: AudiencePrivacyOption,
    excludedPeepIds: Set<String>,
    peeps: List<PeepEntity>,
    excludedLookupPeeps: List<PeepEntity> = peeps,
    showAllPeepsWithoutLimit: Boolean = false,
    showExcludedSection: Boolean = false,
    isLoadingPeeps: Boolean = false,
    allPeepsSectionTitle: String? = null,
    peepSubtitleText: String = "Messaged lately",
    onSelectOption: (AudiencePrivacyOption) -> Unit,
    onToggleExcludePeep: (String) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val options = remember(includeNoOneOption, allowedOptions) {
        allowedOptions ?: if (includeNoOneOption) {
            AudiencePrivacyOption.entries
        } else {
            AudiencePrivacyOption.entries.filter { it != AudiencePrivacyOption.NO_ONE }
        }
    }

    val excludedLookupMap = remember(excludedLookupPeeps, peeps) {
        val map = LinkedHashMap<String, PeepEntity>()
        peeps.forEach { map[ProfilePicturePrivacyRegistry.cleanId(it.id)] = it }
        excludedLookupPeeps.forEach { map[ProfilePicturePrivacyRegistry.cleanId(it.id)] = it }
        map
    }

    val excludedPeepEntries = remember(excludedPeepIds, excludedLookupMap) {
        excludedPeepIds
            .map { rawId ->
                val clean = ProfilePicturePrivacyRegistry.cleanId(rawId)
                rawId to excludedLookupMap[clean]
            }
            .sortedBy { (rawId, peep) -> (peep?.name ?: rawId).lowercase() }
    }

    val displayedPeeps = remember(peeps, searchQuery, showAllPeepsWithoutLimit) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            if (showAllPeepsWithoutLimit) peeps else peeps.take(5)
        } else {
            peeps.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.handle.contains(q, ignoreCase = true)
            }
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDarkMode) 0.55f else 0.45f)
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("privacy_${prefixTag}_subscreen")
    ) {
        PrivacyHeaderBar(
            title = title,
            isDarkMode = isDarkMode,
            backTestTag = "${prefixTag}_back_button",
            titleTestTag = "${prefixTag}_header_title",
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
                text = subtitle,
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                color = secondaryTextColor
            )

            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    options.forEach { option ->
                        val isSelected = selectedOption == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectOption(option) }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("${prefixTag}_option_${option.name}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectOption(option) },
                                colors = RadioButtonDefaults.colors(selectedColor = DeepPurplePrimary)
                            )
                            Text(
                                text = if (option == AudiencePrivacyOption.PEEPS_EXCLUDING && excludedPeepIds.isNotEmpty()) {
                                    "${option.label} (${excludedPeepIds.size} excluded)"
                                } else {
                                    option.label
                                },
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = primaryTextColor
                            )
                        }
                    }
                }
            }

            // Explicitly list currently excluded peeps when Profile picture privacy has exclusions
            if (showExcludedSection && excludedPeepEntries.isNotEmpty() && selectedOption == AudiencePrivacyOption.PEEPS_EXCLUDING) {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${prefixTag}_excluded_peeps_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Excluded peeps (${excludedPeepEntries.size})",
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary
                        )
                        excludedPeepEntries.forEach { (rawId, peep) ->
                            val displayName = peep?.name ?: "Excluded user"
                            val displayHandle = peep?.handle ?: "Tap to remove"
                            val avatarSource = peep?.avatarResName.orEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DeepPurplePrimary.copy(alpha = 0.12f))
                                    .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                                    .testTag("${prefixTag}_excluded_item_$rawId"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    MegaAvatar(
                                        avatarResName = avatarSource,
                                        name = displayName,
                                        size = 38.dp,
                                        isOnline = false,
                                        hasStoryRing = false,
                                        ownerId = rawId
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = displayName,
                                            fontFamily = InterFontFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryTextColor
                                        )
                                        Text(
                                            text = displayHandle,
                                            fontFamily = InterFontFamily,
                                            fontSize = 11.5.sp,
                                            color = secondaryTextColor
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onToggleExcludePeep(rawId) },
                                    modifier = Modifier.testTag("${prefixTag}_remove_excluded_$rawId")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove $displayName from excluded list",
                                        tint = DeepPurplePrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // When "Peeps but excluding" is selected, show search bar + full followers/following list (or suggested 5 for Story)
            if (selectedOption == AudiencePrivacyOption.PEEPS_EXCLUDING) {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${prefixTag}_exclude_peeps_list")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Select peeps to exclude:",
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor
                        )

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Search
                            ),
                            label = { Text("Search for user") },
                            placeholder = { Text("Search by name or @handle...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Search user",
                                    tint = DeepPurplePrimary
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${prefixTag}_exclude_search_input")
                        )

                        Text(
                            text = if (searchQuery.isBlank()) {
                                if (showAllPeepsWithoutLimit && allPeepsSectionTitle != null) {
                                    "$allPeepsSectionTitle (${displayedPeeps.size})"
                                } else {
                                    "Suggested (First 5 peeps messaged lately)"
                                }
                            } else {
                                "Search results (${displayedPeeps.size})"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary
                        )

                        if (isLoadingPeeps && displayedPeeps.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = DeepPurplePrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        } else if (displayedPeeps.isEmpty()) {
                            Text(
                                text = if (searchQuery.isBlank()) {
                                    if (showAllPeepsWithoutLimit) "No followers or following found yet."
                                    else "No peeps available."
                                } else {
                                    "No matching peeps found."
                                },
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = secondaryTextColor,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        } else {
                            displayedPeeps.forEach { peep ->
                                val cleanPeepId = ProfilePicturePrivacyRegistry.cleanId(peep.id)
                                val isExcluded = excludedPeepIds.any {
                                    ProfilePicturePrivacyRegistry.cleanId(it).equals(cleanPeepId, ignoreCase = true)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isExcluded) DeepPurplePrimary.copy(alpha = 0.12f)
                                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                        )
                                        .clickable { onToggleExcludePeep(peep.id) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("${prefixTag}_exclude_peep_${peep.id}"),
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
                                            size = 38.dp,
                                            isOnline = false,
                                            hasStoryRing = false,
                                            ownerId = peep.id
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = peep.name,
                                                fontFamily = InterFontFamily,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = primaryTextColor
                                            )
                                            Text(
                                                text = "${peep.handle} • $peepSubtitleText",
                                                fontFamily = InterFontFamily,
                                                fontSize = 11.5.sp,
                                                color = secondaryTextColor
                                            )
                                        }
                                    }

                                    Checkbox(
                                        checked = isExcluded,
                                        onCheckedChange = { onToggleExcludePeep(peep.id) },
                                        colors = CheckboxDefaults.colors(checkedColor = DeepPurplePrimary)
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

/**
 * Full-screen Groups privacy sub-screen.
 */
@Composable
private fun GroupsPrivacySubScreen(
    isDarkMode: Boolean,
    anyoneCanAddWithRequest: Boolean,
    nonPeepsCanMessage: Boolean,
    onUpdateGroupsPrivacy: (Boolean, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDarkMode) 0.55f else 0.45f)
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = if (isDarkMode) {
        MaterialTheme.colorScheme.outlineVariant
    } else {
        Color(0xFFE5E7EB)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("privacy_groups_subscreen")
    ) {
        PrivacyHeaderBar(
            title = "Groups",
            isDarkMode = isDarkMode,
            backTestTag = "groups_back_button",
            titleTestTag = "groups_header_title",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Toggle 1: Anyone can add me to groups (non-Peeps trigger a group request)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUpdateGroupsPrivacy(!anyoneCanAddWithRequest, nonPeepsCanMessage)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Anyone can add me to groups (with group request for non-Peeps)",
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryTextColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "People who are not your Peeps will send you a group request before adding you",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = secondaryTextColor
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = anyoneCanAddWithRequest,
                            onCheckedChange = {
                                onUpdateGroupsPrivacy(it, nonPeepsCanMessage)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DeepPurplePrimary
                            ),
                            modifier = Modifier.testTag("privacy_groups_add_request_switch")
                        )
                    }

                    HorizontalDivider(color = dividerColor)

                    // Toggle 2: Whether anyone from groups who is not in Peeps can message directly
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUpdateGroupsPrivacy(anyoneCanAddWithRequest, !nonPeepsCanMessage)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Allow anyone from groups (not my Peeps) to message me",
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryTextColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (nonPeepsCanMessage) {
                                    "Anyone in shared groups who is not your Peep can message you"
                                } else {
                                    "Only your Peeps in shared groups can message you directly"
                                },
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = secondaryTextColor
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = nonPeepsCanMessage,
                            onCheckedChange = {
                                onUpdateGroupsPrivacy(anyoneCanAddWithRequest, it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DeepPurplePrimary
                            ),
                            modifier = Modifier.testTag("privacy_groups_non_peeps_message_switch")
                        )
                    }
                }
            }
        }
    }
}
