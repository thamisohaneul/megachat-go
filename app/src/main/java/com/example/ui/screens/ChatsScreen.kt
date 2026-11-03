package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DesignServices
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Block
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatThreadEntity
import com.example.data.PeepEntity
import com.example.data.PreviewType
import com.example.data.StoryEntity
import com.example.data.UserProfileState
import androidx.compose.material.icons.filled.Delete
import com.example.ui.components.ChatsLoadingSkeletonList
import com.example.ui.components.DashedAddStoryItem
import com.example.ui.components.MegaAvatar
import com.example.ui.components.MessageStatusIcon
import com.example.ui.components.SkeletonPullToRefreshBox
import com.example.ui.components.StoryCircleItem
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.TopStatusBarNotificationBoltBadge
import com.example.ui.components.MegaNotificationHelper
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    chats: List<ChatThreadEntity>,
    messageRequests: List<ChatThreadEntity>,
    stories: List<StoryEntity>,
    typingByChat: Map<String, String>,
    searchQuery: String,
    isDataSaverEnabled: Boolean,
    isDarkMode: Boolean,
    lockedChatPins: Map<String, String> = emptyMap(),
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onChatClick: (String) -> Unit,
    onStoryClick: (StoryEntity) -> Unit,
    onAddStory: (caption: String, location: String, imageUri: String, audience: com.example.data.AudiencePrivacyOption, mentions: List<String>) -> Unit,
    onAddStoryFull: ((caption: String, location: String, imageResOrUri: String, audience: com.example.data.AudiencePrivacyOption, mentionedPeepIds: List<String>, filterName: String, drawingData: String, stickersData: String, mentionsData: String) -> Unit)? = null,
    onCreateChatOrGroup: (name: String, handle: String, isGroup: Boolean, avatarUri: String?, groupAbout: String) -> Unit,
    onAddPeep: (String, String, String, String) -> Unit,
    onAcceptRequest: (String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onToggleDataSaver: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenAuthScreen: () -> Unit,
    onSubScreenFullScreenChanged: (Boolean) -> Unit = {},
    onSetChatLockPin: ((String, String, String, String) -> Unit)? = null,
    onBlockPeep: ((String) -> Unit)? = null,
    onViewPeep: ((String) -> Unit)? = null,
    onDeleteChat: ((String) -> Unit)? = null,
    onNavigateToPeeps: () -> Unit = {},
    onTogglePinChat: (String) -> Unit = {},
    userProfile: UserProfileState,
    peeps: List<PeepEntity> = emptyList(),
    chatDrafts: Map<String, String> = emptyMap(),
    onOpenNotificationsScreen: (() -> Unit)? = null
) {
    val selectedChatIds = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    var showLockChatFullScreenFor by remember { mutableStateOf<String?>(null) }
    var viewingDetailChat by remember { mutableStateOf<ChatThreadEntity?>(null) }
    var pendingBlockChat by remember { mutableStateOf<ChatThreadEntity?>(null) }
    var localBlockedChatIds by remember { mutableStateOf(setOf<String>()) }

    var showFabMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showRequestsSheet by remember { mutableStateOf(false) }
    var showAddStoryDialog by remember { mutableStateOf(false) }
    var showCreateStoryScreen by remember { mutableStateOf(false) }

    LaunchedEffect(showCreateStoryScreen) {
        onSubScreenFullScreenChanged?.invoke(showCreateStoryScreen)
    }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showCreateGroupFullScreen by remember { mutableStateOf(false) }
    var showAddPeepDialog by remember { mutableStateOf(false) }
    var showContextMenuFor by remember { mutableStateOf<ChatThreadEntity?>(null) }

    var selectedFolder by remember { mutableStateOf("All") }
    var customFolders by remember { mutableStateOf(listOf("All", "Unread", "Work", "Family", "Community")) }
    var chatFolderAssignments by remember { mutableStateOf(mapOf<String, String>()) }
    var chatNeedingFolderAssignment by remember { mutableStateOf<ChatThreadEntity?>(null) }
    var showAddFolderDialog by remember { mutableStateOf(false) }
    var newFolderNameInput by remember { mutableStateOf("") }
    var showFoldersBar by remember { mutableStateOf(false) }

    val foldersNestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -6f) {
                    showFoldersBar = false
                } else if (available.y > 6f) {
                    showFoldersBar = true
                }
                return Offset.Zero
            }
        }
    }

    val categorizedChats = remember(chats, searchQuery, selectedFolder, chatFolderAssignments) {
        val nonEmptiedChats = chats.filter {
            it.lastMessagePreview.isNotBlank()
        }
        val sortedByLatest = nonEmptiedChats.sortedWith(
            compareByDescending<ChatThreadEntity> { it.isPinned }.thenByDescending { it.sortOrder }
        )
        val searchFiltered = if (searchQuery.isBlank()) {
            sortedByLatest
        } else {
            sortedByLatest.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.lastMessagePreview.contains(searchQuery, ignoreCase = true) ||
                    it.handle.contains(searchQuery, ignoreCase = true)
            }
        }
        when (selectedFolder.lowercase()) {
            "all" -> searchFiltered
            "unread" -> searchFiltered.filter { it.unreadCount > 0 }
            "groups" -> searchFiltered.filter { it.isGroup }
            else -> {
                val assigned = searchFiltered.map { chat ->
                    val folder = chatFolderAssignments[chat.id] ?: when {
                        chat.isGroup && (chat.name.contains("work", true) || chat.name.contains("dev", true) || chat.name.contains("office", true) || chat.name.contains("team", true)) -> "Work"
                        chat.isGroup && (chat.name.contains("family", true) || chat.name.contains("home", true) || chat.name.contains("relatives", true)) -> "Family"
                        chat.isGroup && (chat.name.contains("community", true) || chat.name.contains("gaborone", true) || chat.name.contains("bw", true) || chat.name.contains("club", true)) -> "Community"
                        else -> "All"
                    }
                    chat to folder
                }
                assigned.filter { it.second.equals(selectedFolder, ignoreCase = true) }.map { it.first }
            }
        }
    }
    val filteredChats = categorizedChats

    val chatsListState = rememberLazyListState()
    val topChatKey = filteredChats.firstOrNull()?.let { "${it.id}_${it.sortOrder}" }
    androidx.compose.runtime.LaunchedEffect(topChatKey) {
        if (filteredChats.isNotEmpty()) {
            chatsListState.scrollToItem(0)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("chats_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (selectedChatIds.isNotEmpty()) {
                // Contextual Selection Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DeepPurplePrimary.copy(alpha = 0.12f))
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { selectedChatIds.clear() }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear Selection", tint = DeepPurplePrimary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${selectedChatIds.size} selected",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // "Select All" Action
                        TextButton(onClick = {
                            selectedChatIds.clear()
                            selectedChatIds.addAll(filteredChats.map { it.id })
                        }) {
                            Text("Select All", color = DeepPurplePrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // 1. Compact Header ("Chats" 20sp semibold top-left, New Chat + / Message Requests ! / 3-dot menu top-right) pulled up snug to status bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 0.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Chats",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("chats_header_title")
                        )
                        if (isDataSaverEnabled) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = SoftPurpleTint,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { onToggleDataSaver() }
                            ) {
                                Text(
                                    text = "⚡ Go Saver",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPurplePrimary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {


                        // Message Requests (!) Icon with Compact Badge
                        IconButton(
                            onClick = { showRequestsSheet = true },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("header_message_requests_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(SoftPurpleTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "!",
                                        color = DeepPurplePrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    )
                                }
                                if (messageRequests.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(width = if (messageRequests.size > 9) 15.dp else 12.dp, height = 12.dp)
                                            .clip(CircleShape)
                                            .background(DeepPurplePrimary)
                                            .testTag("chats_requests_badge"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = messageRequests.size.toString(),
                                            color = Color.White,
                                            fontSize = 7.sp,
                                            lineHeight = 7.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }

                        // 3-dot Menu
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("header_overflow_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "More options",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Start a new chat") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.AddComment, contentDescription = null, tint = DeepPurplePrimary)
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onNavigateToPeeps()
                                    },
                                    modifier = Modifier.testTag("chats_menu_start_new_chat")
                                )
                                DropdownMenuItem(
                                    text = { Text("Mark all as read") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.DoneAll, contentDescription = null, tint = Color(0xFF22C55E))
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onMarkAllRead()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isDataSaverEnabled) "Data Saver: ON (78% saved)" else "Data Saver: OFF") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.DataSaverOn, contentDescription = null, tint = OnlineGreen)
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onToggleDataSaver()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 2. Search Bar: Rounded (24.dp), placeholder "Search chats...", light gray-purple #F5F3FF, purple search icon
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .height(38.dp)
                    .testTag("chats_search_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search chats",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search chats...",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Search
                            ),
                            textStyle = TextStyle(
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            cursorBrush = SolidColor(DeepPurplePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chats_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onSearchQueryChange("") }
                        )
                    }
                }
            }

            // 3. Stories & Active Row: Horizontal scroll below search bar (grouped by author so multiple stories only show 1 profile header)
            val selfStories = remember(stories, userProfile) {
                stories.filter {
                    it.userHandle.equals(userProfile.handle, ignoreCase = true) ||
                        it.userName.startsWith("You", ignoreCase = true) ||
                        (userProfile.name.isNotBlank() && it.userName.equals(userProfile.name, ignoreCase = true))
                }
            }
            val peepStoryGroups = remember(stories, userProfile) {
                val nonSelf = stories.filterNot {
                    it.userHandle.equals(userProfile.handle, ignoreCase = true) ||
                        it.userName.startsWith("You", ignoreCase = true) ||
                        (userProfile.name.isNotBlank() && it.userName.equals(userProfile.name, ignoreCase = true))
                }
                nonSelf.groupBy { it.userHandle.ifBlank { it.userName } }.values.toList()
            }
            var localViewedChatStoryIds by remember { mutableStateOf(setOf<String>()) }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stories_active_row")
            ) {
                val hasUnviewedSelfStory = selfStories.any { !it.isViewed && it.id !in localViewedChatStoryIds }
                item(key = "add_story") {
                    DashedAddStoryItem(
                        avatarResName = userProfile.effectiveUploadedAvatar(),
                        userName = userProfile.name,
                        hasStoryRing = hasUnviewedSelfStory,
                        onClick = { showCreateStoryScreen = true }
                    )
                }
                // User's own Story bubble right after Add Story (if user uploaded 1 or more stories: only 1 profile header)
                if (selfStories.isNotEmpty()) {
                    val userFirstStory = selfStories.first()
                    val hasUnviewedSelfStory = selfStories.any { !it.isViewed && it.id !in localViewedChatStoryIds }
                    item(key = "self_story_group") {
                        StoryCircleItem(
                            story = userFirstStory.copy(
                                userName = userProfile.name.ifBlank { userFirstStory.userName },
                                isViewed = !hasUnviewedSelfStory,
                                isVerified = false
                            ),
                            avatarResNameOverride = userProfile.effectiveUploadedAvatar(),
                            hasDeepPurpleRing = hasUnviewedSelfStory,
                            labelOverride = "Your Story",
                            onClick = {
                                localViewedChatStoryIds = localViewedChatStoryIds + selfStories.map { it.id }
                                onStoryClick(userFirstStory)
                            }
                        )
                    }
                }
                // Peeps' stories grouped by author (1 circle per peep, even if 2 or more stories are added)
                items(peepStoryGroups, key = { group -> group.first().id }) { authorStories ->
                    val firstStory = authorStories.first()
                    val hasUnviewedStory = authorStories.any { !it.isViewed && it.id !in localViewedChatStoryIds }
                    val matchedPeep = peeps.find {
                        it.handle.equals(firstStory.userHandle, ignoreCase = true) ||
                            it.name.equals(firstStory.userName, ignoreCase = true)
                    }
                    val authorCleanName = (matchedPeep?.name ?: firstStory.userName)
                        .replace("(You)", "")
                        .replace("Your Story", "")
                        .trim()
                        .ifEmpty { "Peep" }
                    val rawStoryAvatar = matchedPeep?.avatarResName?.ifBlank { firstStory.avatarResName } ?: firstStory.avatarResName
                    StoryCircleItem(
                        story = firstStory.copy(
                            userName = authorCleanName,
                            isViewed = !hasUnviewedStory,
                            isVerified = false
                        ),
                        avatarResNameOverride = rawStoryAvatar,
                        hasDeepPurpleRing = hasUnviewedStory,
                        onClick = {
                            localViewedChatStoryIds = localViewedChatStoryIds + authorStories.map { it.id }
                            onStoryClick(firstStory)
                        }
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.6.dp,
                color = MaterialTheme.colorScheme.outline
            )

            // Custom Folders / Categories Bar for Group Chats & Conversations (Messenger-style: hidden until user scrolls down)
            AnimatedVisibility(
                visible = showFoldersBar || selectedFolder != "All",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_folders_row")
                    ) {
                        items(customFolders, key = { it }) { folderName ->
                            val isSelected = selectedFolder.equals(folderName, ignoreCase = true)
                            Surface(
                                onClick = { selectedFolder = folderName },
                                color = if (isSelected) DeepPurplePrimary else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("folder_chip_$folderName")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = when (folderName.lowercase()) {
                                            "all" -> Icons.Filled.Folder
                                            "unread" -> Icons.Filled.MarkChatUnread
                                            "groups" -> Icons.Filled.Groups
                                            "work" -> Icons.Filled.Work
                                            "family" -> Icons.Filled.FamilyRestroom
                                            "community" -> Icons.Filled.Groups
                                            else -> Icons.Filled.FolderSpecial
                                        },
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else DeepPurplePrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = folderName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                        item(key = "add_folder_btn") {
                            Surface(
                                onClick = { showAddFolderDialog = true },
                                color = SoftPurpleTint,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("add_custom_folder_chip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add Folder",
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "+ Folder",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepPurplePrimary
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            // 4. Compact WhatsApp-Sized Chat List with Pull-to-Refresh Loading Skeletons
            SkeletonPullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                testTagPrefix = "chats",
                skeletonContent = { ChatsLoadingSkeletonList() }
            ) {
                if (filteredChats.isEmpty()) {
                    EmptyChatsStateView(
                        searchQuery = searchQuery,
                        selectedFolder = selectedFolder,
                        onNavigateToPeeps = onNavigateToPeeps,
                        onClearSearchOrFilter = {
                            onSearchQueryChange("")
                            selectedFolder = "All"
                        }
                    )
                } else {
                    LazyColumn(
                        state = chatsListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(foldersNestedScrollConnection)
                            .testTag("chats_list"),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        items(filteredChats, key = { it.id }) { chat ->
                            val isLocked by remember(lockedChatPins, chat.id) {
                                derivedStateOf { lockedChatPins.containsKey(chat.id) }
                            }
                            val matchingStory = stories.find { s ->
                                s.userHandle.removePrefix("@").equals(chat.handle.removePrefix("@"), ignoreCase = true) ||
                                    s.userName.equals(chat.name, ignoreCase = true) ||
                                    (chat.id.startsWith("chat_") && s.userHandle.removePrefix("@").contains(chat.id.removePrefix("chat_"), ignoreCase = true))
                            } ?: if (chat.hasStory) {
                                StoryEntity(
                                    id = "story_${chat.id}",
                                    userName = chat.name,
                                    userHandle = chat.handle,
                                    avatarResName = chat.avatarResName,
                                    storyImageResName = "img_botswana_sunset_1790436069455",
                                    caption = "Story from ${chat.name} 🇧🇼✨",
                                    locationTag = "Gaborone, Botswana 🇧🇼",
                                    timeAgo = "1h ago",
                                    isOnline = chat.isOnline,
                                    isViewed = false
                                )
                            } else null

                            Box {
                                CompactChatRowItem(
                                    chat = chat,
                                    typingStatus = typingByChat[chat.id],
                                    isLocked = isLocked,
                                    onClick = {
                                        if (selectedChatIds.isNotEmpty()) {
                                            if (chat.id in selectedChatIds) {
                                                selectedChatIds.remove(chat.id)
                                            } else {
                                                selectedChatIds.add(chat.id)
                                            }
                                        } else {
                                            onChatClick(chat.id)
                                        }
                                    },
                                    onLongClick = {
                                        if (selectedChatIds.isNotEmpty()) {
                                            if (chat.id in selectedChatIds) {
                                                selectedChatIds.remove(chat.id)
                                            } else {
                                                selectedChatIds.add(chat.id)
                                            }
                                        } else {
                                            showContextMenuFor = chat
                                        }
                                    },
                                    selectionCountLabel = if (chat.id in selectedChatIds) {
                                        (selectedChatIds.indexOf(chat.id) + 1).toString()
                                    } else null,
                                    onAvatarClick = if (matchingStory != null && selectedChatIds.isEmpty()) {
                                        { onStoryClick(matchingStory) }
                                    } else null,
                                    onAssignFolder = {
                                        chatNeedingFolderAssignment = chat
                                    },
                                    draftMessage = chatDrafts[chat.id]
                                )

                                DropdownMenu(
                                    expanded = showContextMenuFor?.id == chat.id,
                                    onDismissRequest = { showContextMenuFor = null },
                                    modifier = Modifier.testTag("chat_context_menu_${chat.id}")
                                ) {
                                    val isMegaAi = chat.isAiBot || chat.id == "chat_mega_ai"
                                    
                                    DropdownMenuItem(
                                        text = { Text(if (chat.isGroup) "View group" else "View peep") },
                                        leadingIcon = {
                                            Icon(if (chat.isGroup) Icons.Filled.Groups else Icons.Filled.Person, contentDescription = null, tint = DeepPurplePrimary)
                                        },
                                        onClick = {
                                            val target = showContextMenuFor ?: chat
                                            showContextMenuFor = null
                                            viewingDetailChat = target
                                        },
                                        modifier = Modifier.testTag("chat_context_menu_view_group")
                                    )

                                    if (!isLocked) {
                                        if (!isMegaAi && !chat.isGroup) {
                                            DropdownMenuItem(
                                                text = { Text("Block peep") },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.Block, contentDescription = null, tint = MissedCallRed)
                                                },
                                                onClick = {
                                                    val target = showContextMenuFor ?: chat
                                                    showContextMenuFor = null
                                                    pendingBlockChat = target
                                                },
                                                modifier = Modifier.testTag("chat_context_menu_block_peep")
                                            )
                                        }

                                        DropdownMenuItem(
                                            text = { Text(if (chat.isPinned) "Unpin chat" else "Pin to top") },
                                            leadingIcon = {
                                                Icon(Icons.Filled.PushPin, contentDescription = null, tint = DeepPurplePrimary)
                                            },
                                            onClick = {
                                                val target = showContextMenuFor ?: chat
                                                showContextMenuFor = null
                                                onTogglePinChat(target.id)
                                            },
                                            modifier = Modifier.testTag("chat_context_menu_pin_chat")
                                        )

                                        DropdownMenuItem(
                                            text = { Text("Lock chat") },
                                            leadingIcon = {
                                                Icon(Icons.Filled.Lock, contentDescription = null, tint = DeepPurplePrimary)
                                            },
                                            onClick = {
                                                val target = showContextMenuFor ?: chat
                                                showContextMenuFor = null
                                                showLockChatFullScreenFor = target.id
                                            },
                                            modifier = Modifier.testTag("chat_context_menu_lock_chat")
                                        )

                                        if (!isMegaAi) {
                                            DropdownMenuItem(
                                                text = { Text("Delete chat", color = MissedCallRed) },
                                                leadingIcon = {
                                                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MissedCallRed)
                                                },
                                                onClick = {
                                                    val target = showContextMenuFor ?: chat
                                                    showContextMenuFor = null
                                                    onDeleteChat?.invoke(target.id)
                                                },
                                                modifier = Modifier.testTag("chat_context_menu_delete_chat")
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(start = 74.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5. MegaAI Copilot FAB at bottom right (sole FAB on the chat screen)
        val megaAiChat = remember(chats) {
            chats.find { it.id == "chat_mega_ai" || it.isAiBot }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            FloatingActionButton(
                onClick = {
                    onChatClick("chat_mega_ai")
                },
                containerColor = if (isDarkMode) Color(0xFF23183B) else Color(0xFFF5F3FF),
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 5.dp,
                    pressedElevation = 8.dp
                ),
                modifier = Modifier
                    .size(56.dp)
                    .border(
                        width = 1.2.dp,
                        color = DeepPurplePrimary.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .testTag("chats_mega_ai_fab")
            ) {
                MegaAvatar(
                    avatarResName = megaAiChat?.avatarResName ?: "AI",
                    name = megaAiChat?.name ?: "MegaAI Copilot ✨",
                    size = 40.dp,
                    isOnline = false,
                    hasStoryRing = false,
                    isGroup = false,
                    isAiBot = megaAiChat?.isAiBot ?: true
                )
            }
        }
    }

    // Message Requests Bottom Sheet
    if (showRequestsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRequestsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Message Requests (${messageRequests.size})",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Filled.MarkChatUnread,
                        contentDescription = null,
                        tint = DeepPurplePrimary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Peeps outside your contacts who want to connect on MegaChat Go.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                if (messageRequests.isEmpty()) {
                    Text(
                        text = "No pending message requests right now 🎉",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    messageRequests.forEach { req ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MegaAvatar(
                                        avatarResName = req.avatarResName,
                                        name = req.name,
                                        size = 44.dp,
                                        isOnline = req.isOnline
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = req.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = req.lastMessagePreview,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { onDeclineRequest(req.id) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Decline")
                                    }
                                    Button(
                                        onClick = {
                                            onAcceptRequest(req.id)
                                            showRequestsSheet = false
                                            onChatClick(req.id)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DeepPurplePrimary,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Accept & Chat")
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showCreateStoryScreen) {
        CreateStoryScreen(
            userProfile = userProfile,
            allPeeps = peeps,
            onPublishStory = { caption, location, imageResOrUri, audience, mentionedPeepIds ->
                onAddStory(caption, location, imageResOrUri, audience, mentionedPeepIds)
                showCreateStoryScreen = false
            },
            onPublishStoryFull = { caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData ->
                onAddStoryFull?.invoke(caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData)
                    ?: onAddStory(caption, location, imageResOrUri, audience, mentions)
                showCreateStoryScreen = false
            },
            onDeleteStory = {
                showCreateStoryScreen = false
            },
            onBack = {
                showCreateStoryScreen = false
            }
        )
        return
    }

    // Add 24h Story Dialog
    if (showAddStoryDialog) {
        var caption by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("Gaborone, Botswana 🇧🇼") }
        AlertDialog(
            onDismissRequest = { showAddStoryDialog = false },
            title = { Text("Add 24h Story 📸", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        label = { Text("Story caption") },
                        placeholder = { Text("What's happening in Botswana today?") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        label = { Text("Location tag") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddStory(caption.ifBlank { "Vibes in Gaborone 🇧🇼✨" }, location, "", com.example.data.AudiencePrivacyOption.PUBLIC, emptyList())
                        showAddStoryDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                ) {
                    Text("Share Story", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddStoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // New Chat Dialog
    if (showNewChatDialog) {
        var name by remember { mutableStateOf("") }
        var phoneOrHandle by remember { mutableStateOf("+267 ") }
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { Text("Start New Chat 💬", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        label = { Text("Contact Name") },
                        placeholder = { Text("e.g. Mpho Kgosidintsi") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phoneOrHandle,
                        onValueChange = { phoneOrHandle = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        label = { Text("Phone or @handle") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreateChatOrGroup(name, phoneOrHandle, false, null, "")
                            showNewChatDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                ) {
                    Text("Open Chat", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewChatDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Keep MainActivity bottom bar state in sync with full-screen group creation overlay & detail screen
    androidx.compose.runtime.LaunchedEffect(showCreateGroupFullScreen || showCreateGroupDialog || showLockChatFullScreenFor != null || viewingDetailChat != null) {
        onSubScreenFullScreenChanged(showCreateGroupFullScreen || showCreateGroupDialog || showLockChatFullScreenFor != null || viewingDetailChat != null)
    }

    // WhatsApp-Style Full Screen Group Creation
    if (showCreateGroupFullScreen || showCreateGroupDialog) {
        WhatsAppCreateGroupFullScreen(
            chats = chats,
            isDarkMode = isDarkMode,
            onDismiss = {
                showCreateGroupFullScreen = false
                showCreateGroupDialog = false
            },
            onGroupCreated = { groupName, members, groupAbout, groupPhotoUri ->
                onCreateChatOrGroup(groupName, members, true, groupPhotoUri, groupAbout)
                showCreateGroupFullScreen = false
                showCreateGroupDialog = false
            }
        )
    }

    // Add New Peep Dialog
    if (showAddPeepDialog) {
        var peepName by remember { mutableStateOf("") }
        var peepCity by remember { mutableStateOf("Gaborone 🇧🇼") }
        var peepBio by remember { mutableStateOf("Creative & Tech Builder ✨") }
        AlertDialog(
            onDismissRequest = { showAddPeepDialog = false },
            title = { Text("Add New Peep 🇧🇼", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = peepName,
                        onValueChange = { peepName = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        label = { Text("Full Name") },
                        placeholder = { Text("e.g.Oratile Motsumi") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = peepCity,
                        onValueChange = { peepCity = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        label = { Text("City") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = peepBio,
                        onValueChange = { peepBio = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        label = { Text("Short Bio") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (peepName.isNotBlank()) {
                            onAddPeep(peepName, "", peepCity, peepBio)
                            showAddPeepDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                ) {
                    Text("Add Peep", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPeepDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Folder Assignment Dialog
    if (chatNeedingFolderAssignment != null) {
        val targetChat = chatNeedingFolderAssignment!!
        AlertDialog(
            onDismissRequest = { chatNeedingFolderAssignment = null },
            title = { Text("Organize into Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select folder category for \"${targetChat.name}\":")
                    customFolders.filter { it != "All" }.forEach { folder ->
                        OutlinedButton(
                            onClick = {
                                chatFolderAssignments = chatFolderAssignments + (targetChat.id to folder)
                                chatNeedingFolderAssignment = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(folder)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            chatFolderAssignments = chatFolderAssignments + (targetChat.id to "All")
                            chatNeedingFolderAssignment = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Remove from folders (All)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { chatNeedingFolderAssignment = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Custom Folder Dialog
    if (showAddFolderDialog) {
        AlertDialog(
            onDismissRequest = { showAddFolderDialog = false },
            title = { Text("Create Custom Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter category name (e.g. Startup, School, Hobbies):")
                    OutlinedTextField(
                        value = newFolderNameInput,
                        onValueChange = { newFolderNameInput = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newFolderNameInput.trim()
                        if (trimmed.isNotBlank() && !customFolders.contains(trimmed)) {
                            customFolders = customFolders + trimmed
                            selectedFolder = trimmed
                        }
                        newFolderNameInput = ""
                        showAddFolderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                ) {
                    Text("Add Folder")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddFolderDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // 4. Selection Mode Bottom Action Bar
    if (selectedChatIds.isNotEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 16.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                color = if (isDarkMode) Color(0xFF1F1A30) else Color(0xFFF6F5FB),
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .testTag("chat_selection_actions_bar")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Actions for ${selectedChatIds.size} selected",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        val firstSelectedId = selectedChatIds.firstOrNull()
                        val firstChat = chats.find { it.id == firstSelectedId }
                        val isSingleChat = firstChat != null && !firstChat.isGroup

                        // 1. View Peep / View Group / View AI
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    if (firstChat != null) {
                                        viewingDetailChat = firstChat
                                        selectedChatIds.clear()
                                    }
                                }
                                .padding(8.dp)
                                .testTag("selection_action_view_peep")
                        ) {
                            Icon(
                                imageVector = if (firstChat?.isAiBot == true) Icons.Filled.AutoAwesome else if (firstChat?.isGroup == true) Icons.Filled.Groups else Icons.Filled.Person,
                                contentDescription = null,
                                tint = DeepPurplePrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (firstChat?.isAiBot == true) "View AI" else if (firstChat?.isGroup == true) "View Group" else "View Peep",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepPurplePrimary
                            )
                        }

                        // 2. Select All (Hide for AI)
                        if (firstChat?.isAiBot != true) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        selectedChatIds.clear()
                                        selectedChatIds.addAll(filteredChats.map { it.id })
                                    }
                                    .padding(8.dp)
                                    .testTag("selection_action_select_all")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SelectAll,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Select All",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeepPurplePrimary
                                )
                            }
                        }

                        // 3. Block Peep (only for peeps, not groups or AI)
                        val isGroupOrAi = firstChat?.isGroup == true || firstChat?.isAiBot == true
                        if (!isGroupOrAi) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        pendingBlockChat = firstChat
                                    }
                                    .padding(8.dp)
                                    .testTag("selection_action_block_peep")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Block,
                                    contentDescription = null,
                                    tint = Color(0xFFEF4444)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Block Peep",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFEF4444)
                                )
                            }
                        }

                        // 4. Lock Chat
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    showLockChatFullScreenFor = firstSelectedId
                                }
                                .padding(8.dp)
                                .testTag("selection_action_lock_chat")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = DeepPurplePrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Lock Chat",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepPurplePrimary
                            )
                        }

                        // 5. Delete Chat (except for AI)
                        if (firstChat?.isAiBot != true) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        selectedChatIds.forEach { id ->
                                            onDeleteChat?.invoke(id)
                                        }
                                        selectedChatIds.clear()
                                    }
                                    .padding(8.dp)
                                    .testTag("selection_action_delete_chat")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = null,
                                    tint = Color(0xFFEF4444)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Delete Chat",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFEF4444)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 5. Full Screen Lock Chat PIN Entry Overlay with Custom Numeric Keyboard & Backup Question
    if (showLockChatFullScreenFor != null) {
        val targetChatId = showLockChatFullScreenFor!!
        val targetChat = chats.find { it.id == targetChatId }
        var enteredDigits by remember(targetChatId) { mutableStateOf("") }
        var firstPin by remember(targetChatId) { mutableStateOf<String?>(null) }
        var isConfirming by remember(targetChatId) { mutableStateOf(false) }
        var isSettingBackup by remember(targetChatId) { mutableStateOf(false) }
        var confirmedPin by remember(targetChatId) { mutableStateOf("") }
        var selectedQuestion by remember(targetChatId) { mutableStateOf("What is your favourite color?") }
        var securityAnswer by remember(targetChatId) { mutableStateOf("") }
        var errorText by remember(targetChatId) { mutableStateOf<String?>(null) }

        Surface(
            color = if (isDarkMode) Color(0xFF0F0A1E) else Color(0xFFFBFBFE),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("lock_chat_fullscreen_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showLockChatFullScreenFor = null }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepPurplePrimary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSettingBackup) "Backup Security Question" else "Lock Chat",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkMode) Color.White else Color(0xFF16103C)
                    )
                }

                if (!isSettingBackup) {
                    // Middle section: Lock icon, prompt text, and 4-digit indicators
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (isConfirming) "Confirm your PIN" else "Create a 4-digit lock PIN for ${targetChat?.name ?: "this chat"}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) Color.White else Color(0xFF16103C),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorText ?: "Keep this chat private. You will need to enter this PIN to unlock the chat thread.",
                            fontSize = 12.sp,
                            color = if (errorText != null) Color(0xFFEF4444) else (if (isDarkMode) Color(0xFFB5A9DF) else Color(0xFF675C8E)),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        Spacer(modifier = Modifier.height(32.dp))

                        // 4 Indicator Circles
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (i in 0 until 4) {
                                val isFilled = i < enteredDigits.length
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = 2.dp,
                                            color = if (errorText != null) Color(0xFFEF4444) else DeepPurplePrimary,
                                            shape = CircleShape
                                        )
                                        .background(
                                            color = if (isFilled) (if (errorText != null) Color(0xFFEF4444) else DeepPurplePrimary) else Color.Transparent,
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }

                    // Custom Numeric Keyboard / Num Pad at the bottom
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val keyRows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("Cancel", "0", "⌫")
                        )

                        keyRows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                row.forEach { digit ->
                                    Surface(
                                        onClick = {
                                            when (digit) {
                                                "Cancel" -> {
                                                    showLockChatFullScreenFor = null
                                                }
                                                "⌫" -> {
                                                    if (enteredDigits.isNotEmpty()) {
                                                        enteredDigits = enteredDigits.dropLast(1)
                                                        errorText = null
                                                    }
                                                }
                                                else -> {
                                                    if (enteredDigits.length < 4) {
                                                        val newDigits = enteredDigits + digit
                                                        if (newDigits.length == 4) {
                                                            if (!isConfirming) {
                                                                firstPin = newDigits
                                                                enteredDigits = ""
                                                                isConfirming = true
                                                            } else {
                                                                if (newDigits == firstPin) {
                                                                    // Pin fully confirmed! Proceed to Step 3 Backup Question
                                                                    confirmedPin = newDigits
                                                                    isSettingBackup = true
                                                                    enteredDigits = ""
                                                                    errorText = null
                                                                } else {
                                                                    errorText = "PINs do not match. Try again."
                                                                    enteredDigits = ""
                                                                }
                                                            }
                                                        } else {
                                                            enteredDigits = newDigits
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        color = if (isDarkMode) Color(0xFF23183B) else Color(0xFFF2F1F8),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(56.dp)
                                            .testTag("lock_chat_keypad_$digit")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = digit,
                                                fontSize = if (digit == "Cancel") 13.sp else 19.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (digit == "Cancel" || digit == "⌫") DeepPurplePrimary else (if (isDarkMode) Color.White else Color(0xFF16103C))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Step 3: Security Question Backup Configuration
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(DeepPurplePrimary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Text(
                            text = "Set Backup Security Question 🛡️",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) Color.White else Color(0xFF16103C),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )

                        Text(
                            text = "Answer a backup question below. If you ever forget your PIN, you can use this answer to reset or delete your PIN anytime.",
                            fontSize = 13.sp,
                            color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )

                        Surface(
                            color = if (isDarkMode) Color(0xFF1E1438) else Color(0xFFF3E8FF),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Security Question:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPurplePrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = selectedQuestion,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkMode) Color.White else Color(0xFF16103C)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = securityAnswer,
                            onValueChange = { securityAnswer = it },
                            label = { Text("Your Favourite Color / Answer") },
                            placeholder = { Text("e.g. Blue, Purple, Green") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lock_chat_security_answer_input")
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        val isAnswerEntered = securityAnswer.trim().isNotEmpty()
                        Button(
                            enabled = isAnswerEntered,
                            onClick = {
                                val finalAnswer = securityAnswer.trim()
                                val finalPin = confirmedPin.ifBlank { firstPin.orEmpty() }
                                onSetChatLockPin?.invoke(targetChatId, finalPin, selectedQuestion, finalAnswer)
                                showLockChatFullScreenFor = null
                                selectedChatIds.clear()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepPurplePrimary,
                                disabledContainerColor = Color(0xFFD1D5DB),
                                disabledContentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("lock_chat_save_backup_button")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save PIN & Lock Chat", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    }

    // 6. Full Screen Group / Peep Profile Detail View (Opened from 'View group' / 'View peep' on Chats list)
    if (viewingDetailChat != null) {
        val targetDetailChat = viewingDetailChat!!
        FullScreenPeepProfileDetailScreen(
            chat = targetDetailChat,
            isDarkMode = isDarkMode,
            allChats = chats,
            userProfile = userProfile,
            onClose = { viewingDetailChat = null },
            onMessage = {
                val id = targetDetailChat.id
                viewingDetailChat = null
                onChatClick(id)
            },
            onReport = {
                viewingDetailChat = null
            },
            onBlock = {
                viewingDetailChat = null
                pendingBlockChat = targetDetailChat
            },
            onRenamePeep = { _ -> },
            onLeaveGroup = {
                val id = targetDetailChat.id
                viewingDetailChat = null
                onDeleteChat?.invoke(id)
            }
        )
    }

    // 7. Half-Screen Block Peep Reason Sheet (Opened when user taps and holds a chat and taps 'Block peep')
    pendingBlockChat?.let { targetToBlock ->
        BlockPeepHalfScreenSheet(
            chatName = targetToBlock.name,
            onDismiss = { pendingBlockChat = null },
            onConfirmBlockWithReason = { _ ->
                val idToBlock = targetToBlock.id
                localBlockedChatIds = localBlockedChatIds + idToBlock
                pendingBlockChat = null
                selectedChatIds.clear()
                onBlockPeep?.invoke(idToBlock)
            }
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CompactChatRowItem(
    chat: ChatThreadEntity,
    typingStatus: String?,
    isLocked: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    selectionCountLabel: String? = null,
    onAvatarClick: (() -> Unit)? = null,
    onAssignFolder: () -> Unit,
    draftMessage: String? = null
) {
    val previewType = runCatching { PreviewType.valueOf(chat.previewType) }.getOrDefault(PreviewType.TEXT)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .testTag("chat_item_${chat.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 48dp profile picture small circle (or 4-avatar cluster for group) with story click if story exists
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable(
                    enabled = onAvatarClick != null,
                    onClick = { onAvatarClick?.invoke() }
                )
        ) {
            val isAiContact = chat.isAiBot || chat.id == "chat_mega_ai" || chat.name.contains("MegaAI", ignoreCase = true)
            MegaAvatar(
                avatarResName = chat.avatarResName,
                name = chat.name,
                size = 48.dp,
                isOnline = if (isAiContact) false else chat.isOnline,
                hasStoryRing = chat.hasStory,
                isGroup = chat.isGroup,
                groupInitials = chat.groupMemberInitials,
                isAiBot = isAiContact,
                onlineDotSize = 11.dp
            )
            if (selectionCountLabel != null) {
                Surface(
                    color = DeepPurplePrimary,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.TopStart)
                        .testTag("chat_select_badge_${chat.id}"),
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = selectionCountLabel,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Middle column: Name bold 16sp + Message preview 14sp gray
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = chat.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val isMegaAi = chat.isAiBot || chat.id == "chat_mega_ai" || chat.name.contains("MegaAI", ignoreCase = true)
                    if (!chat.isGroup && (chat.isVerified || isMegaAi)) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Verified Profile",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (chat.isAiBot) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = SoftPurpleTint,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "AI",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepPurplePrimary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (isLocked) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked Chat",
                            tint = DeepPurplePrimary,
                            modifier = Modifier
                                .size(15.dp)
                                .testTag("locked_chat_badge_${chat.id}")
                        )
                    }
                }

                // Timestamp and unread badge right-aligned
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = chat.timestampText,
                        fontSize = 12.sp,
                        fontWeight = if (chat.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (chat.unreadCount > 0) DeepPurplePrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (chat.unreadCount > 0) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .height(15.dp)
                                .width(if (chat.unreadCount > 9) 19.dp else 15.dp)
                                .clip(CircleShape)
                                .background(DeepPurplePrimary)
                                .testTag("chat_unread_badge_${chat.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chat.unreadCount.toString(),
                                color = Color.White,
                                fontSize = 9.sp,
                                lineHeight = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Message Preview with rich icons (Voice note 0:12, Image, Video call missed, PDF, Fig)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isLocked) {
                        Text(
                            text = "🔒 Chat locked • Tap to enter PIN",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = DeepPurplePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (!draftMessage.isNullOrBlank() || chat.draft.isNotBlank()) {
                        val displayDraft = if (!draftMessage.isNullOrBlank()) draftMessage else chat.draft
                        Text(
                            text = "Draft: ",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = DeepPurplePrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = displayDraft,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (typingStatus != null) {
                        val displayTyping = if (chat.id == "chat_mega_ai" || chat.isAiBot) {
                            if (typingStatus.contains("typing", ignoreCase = true)) {
                                typingStatus.replace("typing", "thinking", ignoreCase = true)
                            } else {
                                "MegaAI is thinking..."
                            }
                        } else {
                            typingStatus
                        }
                        Text(
                            text = displayTyping,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = DeepPurplePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        if (chat.isLastFromMe) {
                            MessageStatusIcon(status = chat.lastMessageStatus)
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        val previewText = when {
                            !chat.isGroup -> chat.lastMessagePreview
                            chat.lastMessagePreview.contains(":") -> chat.lastMessagePreview
                            chat.isLastFromMe -> "You: ${chat.lastMessagePreview}"
                            else -> chat.lastMessagePreview
                        }

                        when (previewType) {
                            PreviewType.VOICE_NOTE -> {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = "Voice Note",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = chat.previewMeta.ifBlank { "0:12" },
                                    fontSize = 14.sp,
                                    color = DeepPurplePrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "• $previewText",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.IMAGE -> {
                                Icon(
                                    imageVector = Icons.Filled.Image,
                                    contentDescription = "Image",
                                    tint = DeepPurpleSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = previewText,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.MISSED_VIDEO_CALL -> {
                                Icon(
                                    imageVector = Icons.Filled.VideocamOff,
                                    contentDescription = "Missed Video Call",
                                    tint = MissedCallRed,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Video call missed",
                                    fontSize = 14.sp,
                                    color = MissedCallRed,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.FILE_PDF -> {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = "PDF File",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = previewText,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.FILE_FIG -> {
                                Icon(
                                    imageVector = Icons.Filled.DesignServices,
                                    contentDescription = "Figma File",
                                    tint = DeepPurpleSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = previewText,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.TEXT -> {
                                val isDeletedText = previewText.contains("deleted", ignoreCase = true) ||
                                    chat.lastMessagePreview.contains("deleted", ignoreCase = true)
                                Text(
                                    text = previewText,
                                    fontSize = 14.sp,
                                    color = if (isDeletedText) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Right-side indicators: Pin + Unread Badge Deep-Purple #6D28D9 with white text
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (chat.isPinned) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FabMenuOptionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp,
        tonalElevation = 3.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(SoftPurpleTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = DeepPurplePrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsAppCreateGroupFullScreen(
    chats: List<ChatThreadEntity>,
    isDarkMode: Boolean,
    onDismiss: () -> Unit,
    onGroupCreated: (groupName: String, memberNames: String, groupAbout: String, photoUri: String?) -> Unit
) {
    var step by remember { mutableStateOf(1) }
    var groupSubject by remember { mutableStateOf("") }
    var groupDescription by remember { mutableStateOf("") }
    var participantSearchQuery by remember { mutableStateOf("") }
    val selectedParticipantIds = remember { mutableStateListOf<String>() }
    var selectedGroupPhotoUri by remember { mutableStateOf<Uri?>(null) }

    // WhatsApp Group Permissions State
    var canEditSettings by remember { mutableStateOf(true) }
    var canSendMessages by remember { mutableStateOf(true) }
    var canAddMembers by remember { mutableStateOf(true) }
    var requireAdminApproval by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedGroupPhotoUri = uri
        }
    }

    when (step) {
        1 -> BackHandler(onBack = onDismiss)
        2 -> BackHandler(onBack = { step = 1 })
        3 -> BackHandler(onBack = { step = 2 })
    }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color.White
    val surfaceColor = if (isDarkMode) Color(0xFF1E1235) else Color(0xFFF6F5FA)
    val cardBg = if (isDarkMode) Color(0xFF180E2B) else Color(0xFFF8F9FA)
    val textColor = if (isDarkMode) Color.White else Color(0xFF111827)
    val subtitleColor = if (isDarkMode) Color(0xFFA79BC2) else Color(0xFF6B7280)
    val dividerColor = if (isDarkMode) Color(0xFF281A43) else Color(0xFFE5E7EB)

    val candidateContacts = remember(chats) {
        val nonGroups = chats.filter { !it.isGroup && !it.isAiBot }
        if (nonGroups.isNotEmpty()) nonGroups else chats
    }

    val filteredContacts = remember(candidateContacts, participantSearchQuery) {
        if (participantSearchQuery.isBlank()) candidateContacts
        else candidateContacts.filter {
            it.name.contains(participantSearchQuery, ignoreCase = true) ||
                it.handle.contains(participantSearchQuery, ignoreCase = true)
        }
    }

    val selectedContacts = remember(candidateContacts, selectedParticipantIds.size) {
        candidateContacts.filter { it.id in selectedParticipantIds }
    }

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .testTag("whatsapp_create_group_fullscreen")
    ) {
        when (step) {
            1 -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("create_group_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = textColor
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "New group",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                    modifier = Modifier.testTag("create_group_header_title")
                                )
                                Text(
                                    text = if (selectedParticipantIds.isEmpty()) "Add participants"
                                    else "${selectedParticipantIds.size} of 100 selected",
                                    fontSize = 12.5.sp,
                                    color = subtitleColor,
                                    modifier = Modifier.testTag("create_group_participants_counter")
                                )
                            }
                        }

                        AnimatedVisibility(visible = selectedContacts.isNotEmpty()) {
                            Column {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("create_group_selected_chips_row")
                                ) {
                                    items(selectedContacts, key = { it.id }) { contact ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.width(60.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.TopEnd) {
                                                MegaAvatar(
                                                    avatarResName = contact.avatarResName,
                                                    name = contact.name,
                                                    size = 46.dp,
                                                    isOnline = false,
                                                    isGroup = false
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isDarkMode) Color(0xFF332352) else Color(0xFF6B7280))
                                                        .clickable { selectedParticipantIds.remove(contact.id) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "Remove ${contact.name}",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = contact.name,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = textColor
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
                            }
                        }

                        Surface(
                            color = surfaceColor,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .height(40.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                BasicTextField(
                                    value = participantSearchQuery,
                                    onValueChange = { participantSearchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(fontSize = 13.5.sp, color = textColor),
                                    cursorBrush = SolidColor(DeepPurplePrimary),
                                    decorationBox = { innerTextField ->
                                        if (participantSearchQuery.isEmpty()) {
                                            Text("Search name or number...", fontSize = 13.5.sp, color = subtitleColor)
                                        }
                                        innerTextField()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                if (participantSearchQuery.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear",
                                        tint = subtitleColor,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { participantSearchQuery = "" }
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Contacts on MegaChat",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepPurplePrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(bottom = 90.dp)
                        ) {
                            items(filteredContacts, key = { it.id }) { contact ->
                                val isSelected = contact.id in selectedParticipantIds
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (isSelected) selectedParticipantIds.remove(contact.id)
                                            else selectedParticipantIds.add(contact.id)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                        .testTag("group_contact_row_${contact.id}")
                                ) {
                                    MegaAvatar(
                                        avatarResName = contact.avatarResName,
                                        name = contact.name,
                                        size = 46.dp,
                                        isOnline = contact.isOnline,
                                        isGroup = contact.isGroup
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = contact.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = textColor
                                            )
                                            val isContactAi = contact.isAiBot || contact.id == "chat_mega_ai" || contact.name.contains("MegaAI", ignoreCase = true)
                                            if (contact.isVerified || isContactAi) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    imageVector = Icons.Filled.Verified,
                                                    contentDescription = "Verified",
                                                    tint = DeepPurplePrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = contact.lastMessagePreview.ifBlank { "Hey there! I am using MegaChat Go 🇧🇼" },
                                            fontSize = 12.5.sp,
                                            color = subtitleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) DeepPurplePrimary else Color.Transparent)
                                            .border(
                                                width = 2.dp,
                                                color = if (isSelected) DeepPurplePrimary else subtitleColor.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = dividerColor,
                                    modifier = Modifier.padding(start = 76.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = selectedParticipantIds.isNotEmpty(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(20.dp)
                    ) {
                        FloatingActionButton(
                            onClick = { step = 2 },
                            containerColor = DeepPurplePrimary,
                            contentColor = Color.White,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("create_group_next_step_fab")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
            2 -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            IconButton(
                                onClick = { step = 1 },
                                modifier = Modifier.testTag("create_group_back_to_step1_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = textColor
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "New group",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                                Text(
                                    text = "Add subject",
                                    fontSize = 12.5.sp,
                                    color = subtitleColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            // Camera / Group photo picker (WhatsApp style group icon if no photo)
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(if (isDarkMode) Color(0xFF233138) else Color(0xFFCFD8DC))
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("group_icon_picker"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedGroupPhotoUri != null) {
                                    AsyncImage(
                                        model = selectedGroupPhotoUri,
                                        contentDescription = "Selected Group Photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(DeepPurplePrimary)
                                            .border(1.5.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CameraAlt,
                                            contentDescription = "Change photo",
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                } else {
                                    // WhatsApp default group icon without group photo
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Group,
                                            contentDescription = "Group icon",
                                            tint = if (isDarkMode) Color(0xFFAEBAC1) else Color(0xFF54656F),
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(DeepPurplePrimary)
                                                .border(1.5.dp, Color.White, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CameraAlt,
                                                contentDescription = "Add photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    BasicTextField(
                                        value = groupSubject,
                                        onValueChange = { if (it.length <= 15) groupSubject = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textColor
                                        ),
                                        cursorBrush = SolidColor(DeepPurplePrimary),
                                        decorationBox = { innerTextField ->
                                            if (groupSubject.isEmpty()) {
                                                Text(
                                                    "Type group name here...",
                                                    fontSize = 15.sp,
                                                    color = subtitleColor
                                                )
                                            }
                                            innerTextField()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("group_subject_input")
                                    )
                                    Text(
                                        text = "${15 - groupSubject.length}",
                                        fontSize = 11.5.sp,
                                        color = subtitleColor,
                                        modifier = Modifier.testTag("group_name_char_counter")
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEmotions,
                                        contentDescription = "Emoji",
                                        tint = subtitleColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                HorizontalDivider(
                                    thickness = 1.5.dp,
                                    color = DeepPurplePrimary,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Provide a group name and optional group icon",
                            fontSize = 12.sp,
                            color = subtitleColor,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Group Info / Description (max 50 words)",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        androidx.compose.material3.OutlinedTextField(
                            value = groupDescription,
                            onValueChange = { newVal ->
                                val words = newVal.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
                                if (words.size <= 50 || newVal.length < groupDescription.length) {
                                    groupDescription = newVal
                                }
                            },
                            placeholder = {
                                Text(
                                    text = "What is this group about?...",
                                    fontSize = 14.sp,
                                    color = subtitleColor
                                )
                            },
                            textStyle = TextStyle(fontSize = 14.5.sp, color = textColor),
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DeepPurplePrimary,
                                unfocusedBorderColor = dividerColor,
                                cursorColor = DeepPurplePrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .height(90.dp)
                                .testTag("group_description_input")
                        )
                        val wordCount = if (groupDescription.isBlank()) 0 else groupDescription.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }.size
                        Text(
                            text = "$wordCount / 50 words",
                            fontSize = 11.5.sp,
                            color = if (wordCount >= 50) Color.Red else subtitleColor,
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(20.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                        // WhatsApp-Style Group Permissions Entry Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { step = 3 }
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                .testTag("group_permissions_row")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = "Group permissions",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Group permissions",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor
                                )
                                val permSummary = buildList {
                                    if (canEditSettings) add("Edit settings")
                                    if (canSendMessages) add("Send messages")
                                    if (canAddMembers) add("Add members")
                                }.joinToString(", ").ifBlank { "Admin only" }
                                Text(
                                    text = "Members can: $permSummary",
                                    fontSize = 12.5.sp,
                                    color = subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = subtitleColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Participants: ${selectedContacts.size}",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(selectedContacts, key = { it.id }) { contact ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(60.dp)
                                ) {
                                    MegaAvatar(
                                        avatarResName = contact.avatarResName,
                                        name = contact.name,
                                        size = 46.dp,
                                        isOnline = false,
                                        isGroup = false
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = contact.name,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = textColor
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(100.dp))
                    }

                    FloatingActionButton(
                        onClick = {
                            val finalName = if (groupSubject.isNotBlank()) groupSubject.trim().take(15) else "New Group 🇧🇼"
                            val membersString = selectedContacts.joinToString(", ") { it.name }
                            onGroupCreated(finalName, membersString, groupDescription, selectedGroupPhotoUri?.toString())
                        },
                        containerColor = DeepPurplePrimary,
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(20.dp)
                            .size(56.dp)
                            .testTag("create_group_finalize_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Create Group",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
            3 -> {
                // Step 3: Full Screen Group Permissions (WhatsApp Style)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .testTag("group_permissions_fullscreen")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        IconButton(
                            onClick = { step = 2 },
                            modifier = Modifier.testTag("group_permissions_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = textColor
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Group permissions",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            modifier = Modifier.testTag("group_permissions_header_title")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Members can:",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )

                    WhatsAppPermissionToggleRow(
                        title = "Edit group settings",
                        subtitle = "This includes the name, icon, description, and group permissions.",
                        checked = canEditSettings,
                        onCheckedChange = { canEditSettings = it },
                        textColor = textColor,
                        subtitleColor = subtitleColor,
                        testTag = "perm_edit_settings_switch"
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 20.dp))

                    WhatsAppPermissionToggleRow(
                        title = "Send messages",
                        subtitle = "Turn off to only allow group admins to send messages.",
                        checked = canSendMessages,
                        onCheckedChange = { canSendMessages = it },
                        textColor = textColor,
                        subtitleColor = subtitleColor,
                        testTag = "perm_send_messages_switch"
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 20.dp))

                    WhatsAppPermissionToggleRow(
                        title = "Add other members",
                        subtitle = "Turn off to only allow group admins to add members to this group.",
                        checked = canAddMembers,
                        onCheckedChange = { canAddMembers = it },
                        textColor = textColor,
                        subtitleColor = subtitleColor,
                        testTag = "perm_add_members_switch"
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Admins can:",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )

                    WhatsAppPermissionToggleRow(
                        title = "Approve new members",
                        subtitle = "When turned on, admins must approve anyone who wants to join the group.",
                        checked = requireAdminApproval,
                        onCheckedChange = { requireAdminApproval = it },
                        textColor = textColor,
                        subtitleColor = subtitleColor,
                        testTag = "perm_approve_members_switch"
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "These permissions apply to all members of this group. Group admins will always be able to change group settings and send messages.",
                                fontSize = 12.sp,
                                color = subtitleColor,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }
    }
}

@Composable
private fun WhatsAppPermissionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    textColor: Color,
    subtitleColor: Color,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                color = subtitleColor,
                lineHeight = 16.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = DeepPurplePrimary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = subtitleColor.copy(alpha = 0.4f)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

/**
 * Empty state UI for ChatsScreen:
 * Friendly illustration, message, and a button to start a new chat!
 */
@Composable
fun EmptyChatsStateView(
    searchQuery: String,
    selectedFolder: String,
    onNavigateToPeeps: () -> Unit,
    onClearSearchOrFilter: () -> Unit
) {
    val isFiltering = searchQuery.isNotBlank() || selectedFolder != "All"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 40.dp)
            .testTag("chats_empty_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Soft Purple Circular Container with Speech Bubble Icon
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(DeepPurplePrimary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (searchQuery.isNotBlank()) Icons.Filled.SearchOff else Icons.Filled.Forum,
                contentDescription = null,
                tint = DeepPurplePrimary,
                modifier = Modifier.size(46.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Title Text
        Text(
            text = when {
                searchQuery.isNotBlank() -> "No chats matching \"$searchQuery\""
                selectedFolder != "All" -> "No chats in $selectedFolder"
                else -> "No conversations yet 💬"
            },
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Friendly Subtitle Text
        Text(
            text = when {
                searchQuery.isNotBlank() -> "Try searching for a different contact name or handle."
                selectedFolder != "All" -> "You can assign chats to the $selectedFolder folder or start a new conversation."
                else -> "Start a new conversation or select any peep to chat with across Botswana & beyond! 🇧🇼✨"
            },
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Primary Action Button: Start New conversation
        Button(
            onClick = onNavigateToPeeps,
            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("empty_state_start_chat_button")
        ) {
            Icon(
                imageVector = Icons.Filled.AddComment,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Start New conversation",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        if (isFiltering) {
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(
                onClick = onClearSearchOrFilter,
                modifier = Modifier.testTag("empty_state_clear_filter_button")
            ) {
                Text(
                    text = "Clear Filter / Search",
                    color = DeepPurplePrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}
