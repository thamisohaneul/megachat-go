package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatThreadEntity
import com.example.data.PeepEntity
import com.example.network.ChatFolderMemberRow
import com.example.network.ChatFolderRow
import com.example.network.OFFICIAL_CHAT_ID
import com.example.network.resolveFolderPeerId
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.SoftPurpleTint

val PURPLE_SHADES_PALETTE = listOf(
    "#4A0E8A",
    "#7B1FA2",
    "#9C27B0",
    "#673AB7",
    "#512DA8",
    "#311B92"
)

fun parseHexColor(hex: String, defaultColor: Color = DeepPurplePrimary): Color {
    return runCatching {
        val clean = hex.removePrefix("#")
        val parsed = clean.toLong(16)
        if (clean.length == 6) Color(parsed or 0xFF000000) else Color(parsed)
    }.getOrDefault(defaultColor)
}

fun mapFolderIconNameToVector(iconName: String): ImageVector {
    return when (iconName.lowercase().trim()) {
        "all" -> Icons.Filled.Folder
        "unread" -> Icons.Filled.MarkChatUnread
        "calls" -> Icons.Filled.Call
        "work", "briefcase" -> Icons.Filled.Work
        "family", "people" -> Icons.Filled.FamilyRestroom
        "community", "groups" -> Icons.Filled.Groups
        "star", "favorite" -> Icons.Filled.Star
        "heart" -> Icons.Filled.Favorite
        "school" -> Icons.Filled.School
        "sports", "sport" -> Icons.Filled.SportsSoccer
        "music" -> Icons.Filled.MusicNote
        "code", "dev" -> Icons.Filled.Code
        "shopping", "shop" -> Icons.Filled.ShoppingBag
        "bookmark" -> Icons.Filled.Bookmark
        else -> Icons.Filled.FolderSpecial
    }
}

/**
 * Chat Folders row under stories:
 * [All] [Unread] [Calls] [Work] [Family] [Community] [custom...] [+ Folder]
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MegaChatFoldersRow(
    visible: Boolean,
    folderNames: List<String>,
    selectedFolder: String,
    onSelectFolder: (String) -> Unit,
    onAddFolderClick: () -> Unit,
    unreadBadges: Map<String, Int> = emptyMap(),
    dbFolders: List<ChatFolderRow> = emptyList(),
    onAddPeepsToFolder: ((ChatFolderRow) -> Unit)? = null,
    onEditFolder: ((ChatFolderRow) -> Unit)? = null,
    onDeleteFolder: ((ChatFolderRow) -> Unit)? = null,
    isDarkMode: Boolean = false
) {
    if (!visible) return

    val unselectedBg = if (isDarkMode) Color(0xFF261D3B) else SoftPurpleTint
    val unselectedText = if (isDarkMode) Color(0xFFE8DEF8) else Color(0xFF16103C)

    Column {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chat_folders_row")
        ) {
            items(folderNames.distinct(), key = { "folder_chip_$it" }) { folderName ->
                val isSelected = selectedFolder.equals(folderName, ignoreCase = true)
                val badgeCount = unreadBadges[folderName.lowercase()] ?: unreadBadges[folderName] ?: 0
                val matchingDbFolder = dbFolders.firstOrNull { it.name.equals(folderName, ignoreCase = true) }
                val isSystemFolder = folderName.equals("all", true) ||
                    folderName.equals("unread", true) ||
                    folderName.equals("calls", true)

                var showMenu by remember { mutableStateOf(false) }

                Box {
                    Surface(
                        color = if (isSelected) DeepPurplePrimary else unselectedBg,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .testTag("folder_chip_$folderName")
                            .combinedClickable(
                                onClick = { onSelectFolder(folderName) },
                                onLongClick = {
                                    if (!isSystemFolder && matchingDbFolder != null) {
                                        showMenu = true
                                    }
                                }
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            val iconVector = matchingDbFolder?.let { mapFolderIconNameToVector(it.icon) }
                                ?: mapFolderIconNameToVector(folderName)

                            Icon(
                                imageVector = iconVector,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else DeepPurplePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = folderName,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) Color.White else unselectedText
                            )

                            if (badgeCount > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else DeepPurplePrimary)
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) DeepPurplePrimary else Color.White
                                    )
                                }
                            }
                        }
                    }

                    if (showMenu && matchingDbFolder != null) {
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add peeps to folder") },
                                leadingIcon = {
                                    Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = DeepPurplePrimary)
                                },
                                onClick = {
                                    showMenu = false
                                    onAddPeepsToFolder?.invoke(matchingDbFolder)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit folder") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Edit, contentDescription = null, tint = DeepPurplePrimary)
                                },
                                onClick = {
                                    showMenu = false
                                    onEditFolder?.invoke(matchingDbFolder)
                                }
                            )
                            if (!matchingDbFolder.is_default) {
                                DropdownMenuItem(
                                    text = { Text("Delete folder", color = MissedCallRed) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Delete, contentDescription = null, tint = MissedCallRed)
                                    },
                                    onClick = {
                                        showMenu = false
                                        onDeleteFolder?.invoke(matchingDbFolder)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // + Folder button
            item(key = "add_folder_btn") {
                Surface(
                    onClick = onAddFolderClick,
                    color = unselectedBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("add_custom_folder_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add Folder",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+ Folder",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 0.6.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        )
    }
}

/**
 * Clean Empty Folder View strictly adhering to user specifications:
 * - Soft lavender circle with folder/chat icon.
 * - Title: "No chats in <FolderName>"
 * - Exactly ONE deep purple pill button: [＋ Add peeps to folder]
 * - NO messy subtitle, NO "Start New conversation", NO "Retry", NO "Clear Filter / Search".
 * - Empty Unread: clean icon + "All caught up" (no button).
 * - Empty Calls: clean icon + "No calls yet" (no button).
 * - Search no results inside folder: "No results in <FolderName>" only (no messy buttons).
 */
@Composable
fun CleanEmptyFolderStateView(
    folderName: String,
    searchQuery: String,
    hasError: Boolean,
    onAddPeepsClick: () -> Unit,
    onNavigateToPeeps: () -> Unit,
    onRetry: () -> Unit,
    onClearFilter: () -> Unit,
    isDarkMode: Boolean = false
) {
    val normFolder = folderName.trim()
    val isSearching = searchQuery.isNotBlank()
    val lavenderCircleColor = if (isDarkMode) Color(0xFF261D3B) else Color(0xFFF3EDF7)
    val titleTextColor = if (isDarkMode) Color.White else Color(0xFF16103C)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Soft lavender circle with clean vector icon
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(lavenderCircleColor),
            contentAlignment = Alignment.Center
        ) {
            val iconVector = when {
                isSearching -> Icons.Filled.SearchOff
                normFolder.equals("unread", true) -> Icons.Filled.DoneAll
                normFolder.equals("calls", true) -> Icons.Filled.Call
                else -> Icons.Filled.FolderOpen
            }
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = DeepPurplePrimary,
                modifier = Modifier.size(42.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Title Text
        val titleText = when {
            isSearching && normFolder.isNotBlank() && !normFolder.equals("all", true) -> "No results in $normFolder"
            isSearching -> "No chats matching \"$searchQuery\""
            normFolder.equals("unread", true) -> "All caught up"
            normFolder.equals("calls", true) -> "No calls yet"
            normFolder.isNotBlank() && !normFolder.equals("all", true) -> "No chats in $normFolder"
            else -> "No chats yet!"
        }

        Text(
            text = titleText,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = titleTextColor,
            textAlign = TextAlign.Center
        )

        // Clean Empty state buttons
        when {
            // Search inside folder: clean text only, NO messy buttons
            isSearching && !normFolder.equals("all", true) -> {
                // Nothing else per specification: "Search no results inside folder: No results in <FolderName> only (no messy buttons)"
            }
            // Empty Unread: "clean icon + All caught up (no button)"
            normFolder.equals("unread", true) -> {
                // No button
            }
            // Empty Calls: "clean icon + No calls yet (no button)"
            normFolder.equals("calls", true) -> {
                // No button
            }
            // Empty Work/Family/Community/custom folder: "Exactly ONE deep purple pill button: [＋ Add peeps to folder]"
            !normFolder.equals("all", true) && !isSearching -> {
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onAddPeepsClick,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_state_add_peeps_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add peeps to folder",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            // Default "All" empty state
            else -> {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isSearching) "Try searching for a different contact name or handle."
                    else if (hasError) "Could not load your conversations. Check your connection and tap Retry."
                    else "Start a new conversation or select any peep to chat with across Botswana & beyond! 🇧🇼✨",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(24.dp))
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
                if (hasError) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("Retry", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (isSearching) {
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(onClick = onClearFilter) {
                        Text("Clear Search", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * Add Peeps to Folder Picker Sheet:
 * Lists existing chats/peeps (avatar, name, preview/handle, Elliot, MegaAI, MegaChat Go official).
 * Checkbox circle on right; already members are checked purple.
 * Multi-select toggle; bottom button "Add X peeps".
 * Locked/hidden/blocked/deleted peeps must never appear. No groups.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPeepsToFolderBottomSheet(
    folderName: String,
    folderId: String,
    currentMembers: List<ChatFolderMemberRow>,
    allChats: List<ChatThreadEntity>,
    peeps: List<PeepEntity>,
    currentUserId: String,
    lockedChatPeerIds: Set<String>,
    blockedPeerIds: Set<String>,
    deletedAccountIds: Set<String>,
    onSaveMembers: (folderId: String, selectedPeerIds: Set<String>) -> Unit,
    onDismiss: () -> Unit,
    isDarkMode: Boolean = false
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }

    // Resolve initially checked peer IDs for this folder
    val initialCheckedPeerIds = remember(currentMembers, folderId) {
        currentMembers.filter { it.folder_id == folderId }
            .map { it.peer_id.trim().lowercase() }
            .toSet()
    }
    var selectedPeerIds by remember { mutableStateOf(initialCheckedPeerIds) }

    // Build candidate list of peeps/chats (Elliot, AI, official, standard peeps)
    // Filter out: groups, self chat, locked/hidden, blocked, deleted accounts
    data class CandidatePeep(
        val peerId: String,
        val name: String,
        val subtitle: String,
        val avatarRes: String,
        val isAi: Boolean = false,
        val isOfficial: Boolean = false
    )

    val candidates: List<CandidatePeep> = remember(allChats, peeps, currentUserId, lockedChatPeerIds, blockedPeerIds, deletedAccountIds) {
        val list = mutableListOf<CandidatePeep>()
        val seenPeerIds = mutableSetOf<String>()

        fun isExcluded(pid: String, name: String): Boolean {
            val norm = pid.lowercase().trim()
            if (norm in seenPeerIds) return true
            if (norm in blockedPeerIds || norm in deletedAccountIds) return true
            if (norm in lockedChatPeerIds) return true
            if (norm == "chat_self" || norm == "saved_messages" || (currentUserId.isNotBlank() && norm == currentUserId.lowercase())) return true
            return false
        }

        // 1. Existing Chats
        allChats.filterNot { it.isGroup }.forEach { c ->
            val pid = resolveFolderPeerId(c.id, currentUserId)
            if (!isExcluded(pid, c.name)) {
                seenPeerIds.add(pid.lowercase().trim())
                list.add(
                    CandidatePeep(
                        peerId = pid,
                        name = c.name,
                        subtitle = c.lastMessagePreview.ifBlank { c.handle },
                        avatarRes = c.avatarResName,
                        isAi = c.isAiBot || pid == "chat_mega_ai",
                        isOfficial = pid == "official_chat" || c.id == OFFICIAL_CHAT_ID
                    )
                )
            }
        }

        // 2. Peeps from phonebook / contacts not yet in active chats list
        peeps.forEach { p ->
            val pid = resolveFolderPeerId(p.id, currentUserId)
            if (!isExcluded(pid, p.name)) {
                seenPeerIds.add(pid.lowercase().trim())
                list.add(
                    CandidatePeep(
                        peerId = pid,
                        name = p.name,
                        subtitle = p.handle,
                        avatarRes = p.avatarResName
                    )
                )
            }
        }

        list
    }

    val filteredCandidates = remember(candidates, searchQuery) {
        if (searchQuery.isBlank()) candidates
        else {
            val q = searchQuery.trim().lowercase()
            candidates.filter {
                it.name.lowercase().contains(q) ||
                    it.subtitle.lowercase().contains(q) ||
                    it.peerId.lowercase().contains(q)
            }
        }
    }

    val addedCount = remember(selectedPeerIds, initialCheckedPeerIds) {
        (selectedPeerIds - initialCheckedPeerIds).size
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isDarkMode) Color(0xFF140E26) else Color.White,
        tonalElevation = 6.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(DeepPurplePrimary.copy(alpha = 0.3f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("add_peeps_to_folder_sheet")
        ) {
            // Header: Title
            Text(
                text = "Add peeps to $folderName",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDarkMode) Color.White else Color(0xFF16103C)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search peeps...", fontSize = 14.sp) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = DeepPurplePrimary)
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Color.Gray)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeepPurplePrimary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_peeps_search_field")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Candidate List
            if (filteredCandidates.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) "No peeps found" else "No available peeps",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredCandidates, key = { it.peerId }) { candidate ->
                        val isChecked = candidate.peerId.lowercase() in selectedPeerIds

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val norm = candidate.peerId.lowercase()
                                    selectedPeerIds = if (isChecked) {
                                        selectedPeerIds - norm
                                    } else {
                                        selectedPeerIds + norm
                                    }
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("candidate_row_${candidate.peerId}")
                        ) {
                            // Avatar
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurplePrimary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    candidate.isAi -> {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    candidate.isOfficial -> {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = null,
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = null,
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Name & Preview
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = candidate.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkMode) Color.White else Color(0xFF16103C),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (candidate.subtitle.isNotBlank()) {
                                    Text(
                                        text = candidate.subtitle,
                                        fontSize = 13.sp,
                                        color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6E6882),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Checkbox circle
                            Surface(
                                shape = CircleShape,
                                color = if (isChecked) DeepPurplePrimary else Color.Transparent,
                                border = if (isChecked) null else BorderStroke(1.5.dp, DeepPurplePrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.size(24.dp)
                            ) {
                                if (isChecked) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Bottom Action Button
            val buttonText = when {
                addedCount > 0 -> "Add $addedCount ${if (addedCount == 1) "peep" else "peeps"}"
                selectedPeerIds != initialCheckedPeerIds -> "Save"
                else -> "Done"
            }

            Button(
                onClick = {
                    onSaveMembers(folderId, selectedPeerIds)
                    Toast.makeText(context, "Added to $folderName", Toast.LENGTH_SHORT).show()
                    onDismiss()
                },
                enabled = selectedPeerIds.isNotEmpty() || initialCheckedPeerIds.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("add_peeps_done_button")
            ) {
                Text(
                    text = buttonText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

/**
 * Create Custom Folder Sheet (+ Folder):
 * Name input + Icon picker + Purple shades palette + Validation (max 10 custom).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateCustomFolderSheet(
    existingFolderNames: List<String>,
    onConfirm: (name: String, icon: String, color: String) -> Unit,
    onDismiss: () -> Unit,
    isDarkMode: Boolean = false
) {
    val context = LocalContext.current
    var folderNameInput by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("folder") }
    var selectedColor by remember { mutableStateOf(PURPLE_SHADES_PALETTE.first()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val iconOptions = listOf(
        "folder" to Icons.Filled.Folder,
        "briefcase" to Icons.Filled.Work,
        "people" to Icons.Filled.FamilyRestroom,
        "community" to Icons.Filled.Groups,
        "star" to Icons.Filled.Star,
        "favorite" to Icons.Filled.Favorite,
        "school" to Icons.Filled.School,
        "sport" to Icons.Filled.SportsSoccer,
        "music" to Icons.Filled.MusicNote,
        "code" to Icons.Filled.Code,
        "shopping" to Icons.Filled.ShoppingBag,
        "bookmark" to Icons.Filled.Bookmark
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isDarkMode) Color(0xFF140E26) else Color.White,
        tonalElevation = 6.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(DeepPurplePrimary.copy(alpha = 0.3f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("create_custom_folder_sheet")
        ) {
            Text(
                text = "New Folder",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDarkMode) Color.White else Color(0xFF16103C)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Folder Name Input
            OutlinedTextField(
                value = folderNameInput,
                onValueChange = {
                    folderNameInput = it
                    errorMessage = null
                },
                label = { Text("Folder Name") },
                placeholder = { Text("e.g. Botswana Tech, Hobbies, College") },
                singleLine = true,
                isError = errorMessage != null,
                supportingText = errorMessage?.let { { Text(it, color = MissedCallRed) } },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = parseHexColor(selectedColor),
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_folder_name_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Icon Picker
            Text(
                text = "Choose Icon",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDarkMode) Color.White else Color(0xFF16103C)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(iconOptions, key = { it.first }) { (name, vector) ->
                    val isChosen = selectedIcon == name
                    Surface(
                        onClick = { selectedIcon = name },
                        color = if (isChosen) parseHexColor(selectedColor) else if (isDarkMode) Color(0xFF261D3B) else SoftPurpleTint,
                        shape = CircleShape,
                        border = if (isChosen) null else BorderStroke(1.dp, parseHexColor(selectedColor).copy(alpha = 0.3f)),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = vector,
                                contentDescription = name,
                                tint = if (isChosen) Color.White else parseHexColor(selectedColor),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Color Palette
            Text(
                text = "Color Shade",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDarkMode) Color.White else Color(0xFF16103C)
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(PURPLE_SHADES_PALETTE, key = { it }) { hex ->
                    val isChosen = selectedColor.equals(hex, ignoreCase = true)
                    val colorObj = parseHexColor(hex)
                    Surface(
                        onClick = { selectedColor = hex },
                        color = colorObj,
                        shape = CircleShape,
                        border = if (isChosen) BorderStroke(3.dp, Color.White) else null,
                        modifier = Modifier.size(36.dp)
                    ) {
                        if (isChosen) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Confirm Button
            Button(
                onClick = {
                    val trimmed = folderNameInput.trim()
                    val systemTabs = setOf("all", "unread", "calls")
                    when {
                        trimmed.isBlank() -> {
                            errorMessage = "Please enter a folder name"
                        }
                        trimmed.lowercase() in systemTabs -> {
                            errorMessage = "\"$trimmed\" is a reserved system folder name"
                        }
                        existingFolderNames.any { it.equals(trimmed, ignoreCase = true) } -> {
                            errorMessage = "A folder named \"$trimmed\" already exists"
                        }
                        else -> {
                            onConfirm(trimmed, selectedIcon, selectedColor)
                            onDismiss()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = parseHexColor(selectedColor)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("create_folder_confirm_button")
            ) {
                Text(
                    text = "Create Folder",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

/**
 * Edit Folder Dialog (Rename / Icon / Color).
 */
@Composable
fun EditFolderDialog(
    folder: ChatFolderRow,
    existingFolderNames: List<String>,
    onConfirm: (ChatFolderRow) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember(folder.name) { mutableStateOf(folder.name) }
    var selectedIcon by remember(folder.icon) { mutableStateOf(folder.icon) }
    var selectedColor by remember(folder.color) { mutableStateOf(folder.color) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${folder.name} Folder", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!folder.is_default) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = {
                            nameInput = it
                            errorMessage = null
                        },
                        label = { Text("Folder Name") },
                        singleLine = true,
                        isError = errorMessage != null,
                        supportingText = errorMessage?.let { { Text(it, color = MissedCallRed) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text("Default folders cannot be renamed.", fontSize = 13.sp, color = Color.Gray)
                }

                // Palette
                Text("Color", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PURPLE_SHADES_PALETTE, key = { it }) { hex ->
                        val isChosen = selectedColor.equals(hex, ignoreCase = true)
                        Surface(
                            onClick = { selectedColor = hex },
                            color = parseHexColor(hex),
                            shape = CircleShape,
                            border = if (isChosen) BorderStroke(2.dp, Color.White) else null,
                            modifier = Modifier.size(32.dp)
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = nameInput.trim()
                    if (!folder.is_default) {
                        if (trimmed.isBlank()) {
                            errorMessage = "Name cannot be empty"
                            return@Button
                        }
                        if (existingFolderNames.any { it.equals(trimmed, ignoreCase = true) && !it.equals(folder.name, ignoreCase = true) }) {
                            errorMessage = "A folder named \"$trimmed\" already exists"
                            return@Button
                        }
                    }
                    onConfirm(
                        folder.copy(
                            name = if (folder.is_default) folder.name else trimmed,
                            icon = selectedIcon,
                            color = selectedColor
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = parseHexColor(selectedColor))
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * Delete Folder Dialog with confirmation:
 * "Delete <FolderName> folder? Chats will not be deleted."
 */
@Composable
fun DeleteFolderConfirmationDialog(
    folderName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete $folderName folder?", fontWeight = FontWeight.Bold) },
        text = {
            Text("Chats will not be deleted and will remain visible in All chats.", fontSize = 14.sp)
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MissedCallRed)
            ) {
                Text("Delete", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * Organize Chat into Folders Dialog (multi-checkbox for assigning one chat to multiple folders).
 */
@Composable
fun OrganizeChatIntoFoldersDialog(
    targetChat: ChatThreadEntity,
    currentUserId: String,
    dbFolders: List<ChatFolderRow>,
    folderMembers: List<ChatFolderMemberRow>,
    onSaveMemberships: (folderIds: Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val normPeerId = remember(targetChat.id, currentUserId) {
        resolveFolderPeerId(targetChat.id, currentUserId).lowercase()
    }

    val initialSelectedFolderIds = remember(folderMembers, normPeerId) {
        folderMembers.filter {
            it.peer_id.trim().lowercase() == normPeerId ||
                it.peer_id.trim().lowercase() == targetChat.id.lowercase()
        }.map { it.folder_id }.toSet()
    }
    var selectedFolderIds by remember { mutableStateOf(initialSelectedFolderIds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Organize into Folders", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Assign \"${targetChat.name}\" to folders:",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                dbFolders.forEach { folder ->
                    val isChecked = folder.id in selectedFolderIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedFolderIds = if (isChecked) {
                                    selectedFolderIds - folder.id
                                } else {
                                    selectedFolderIds + folder.id
                                }
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                selectedFolderIds = if (checked) {
                                    selectedFolderIds + folder.id
                                } else {
                                    selectedFolderIds - folder.id
                                }
                            },
                            colors = CheckboxDefaults.colors(checkedColor = DeepPurplePrimary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = mapFolderIconNameToVector(folder.icon),
                            contentDescription = null,
                            tint = parseHexColor(folder.color),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(folder.name, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveMemberships(selectedFolderIds)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
