package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import java.util.Locale

enum class CleanupCategory(val label: String) {
    ALL("All items"),
    LARGE_FILES("Larger than 5 MB"),
    REDUNDANT_MEDIA("Redundant & Forwarded")
}

enum class CleanupMediaType(val label: String, val icon: ImageVector, val badgeColor: Color) {
    VIDEO("Video", Icons.Filled.VideoFile, Color(0xFF7C3AED)),
    PHOTO("Photo", Icons.Filled.Image, Color(0xFF0EA5E9)),
    DOCUMENT("Document", Icons.Filled.Description, Color(0xFFF59E0B)),
    AUDIO("Audio", Icons.Filled.AudioFile, Color(0xFF10B981)),
    ARCHIVE("Archive", Icons.Filled.FolderZip, Color(0xFFEC4899))
}

enum class CleanupSortOrder(val label: String) {
    LARGEST("Largest first"),
    NEWEST("Newest first"),
    OLDEST("Oldest first")
}

data class CleanupMediaItem(
    val id: String,
    val title: String,
    val senderOrChat: String,
    val sizeMb: Double,
    val mediaType: CleanupMediaType,
    val isLargeFile: Boolean,
    val isRedundant: Boolean,
    val redundancyReason: String,
    val forwardCount: Int = 0,
    val duplicateCopies: Int = 1,
    val timestampOrder: Int
)

fun defaultCleanupMediaItems(): List<CleanupMediaItem> = listOf(
    CleanupMediaItem(
        id = "keynote_4k_video",
        title = "Serowe_Tech_Summit_Keynote_4K.mp4",
        senderOrChat = "Lyno Platforms Official",
        sizeMb = 128.4,
        mediaType = CleanupMediaType.VIDEO,
        isLargeFile = true,
        isRedundant = false,
        redundancyReason = "Large 4K video (> 5 MB)",
        timestampOrder = 8
    ),
    CleanupMediaItem(
        id = "lyno_ai_walkthrough",
        title = "Lyno_AI_Demo_Walkthrough_HD.mp4",
        senderOrChat = "Kabelo Moeng",
        sizeMb = 84.2,
        mediaType = CleanupMediaType.VIDEO,
        isLargeFile = true,
        isRedundant = true,
        redundancyReason = "Forwarded many times • 2 copies",
        forwardCount = 8,
        duplicateCopies = 2,
        timestampOrder = 7
    ),
    CleanupMediaItem(
        id = "pitch_deck_pdf",
        title = "Gaborone_Pitch_Deck_v4_Final.pdf",
        senderOrChat = "Botswana Founders Hub",
        sizeMb = 46.5,
        mediaType = CleanupMediaType.DOCUMENT,
        isLargeFile = true,
        isRedundant = false,
        redundancyReason = "Large document (> 5 MB)",
        timestampOrder = 6
    ),
    CleanupMediaItem(
        id = "design_bundle_zip",
        title = "MegaChat_Design_Assets_Bundle.zip",
        senderOrChat = "Amantle Khama",
        sizeMb = 38.0,
        mediaType = CleanupMediaType.ARCHIVE,
        isLargeFile = true,
        isRedundant = true,
        redundancyReason = "Duplicate archive (2 copies)",
        duplicateCopies = 2,
        timestampOrder = 5
    ),
    CleanupMediaItem(
        id = "forwarded_morning_clip",
        title = "Motivational_Morning_Quote_HD.mp4",
        senderOrChat = "Family & Friends Group",
        sizeMb = 19.6,
        mediaType = CleanupMediaType.VIDEO,
        isLargeFile = true,
        isRedundant = true,
        redundancyReason = "Forwarded many times (14x)",
        forwardCount = 14,
        duplicateCopies = 3,
        timestampOrder = 4
    ),
    CleanupMediaItem(
        id = "duplicate_burst_photos",
        title = "IMG_20260925_Duplicate_Burst_Set.jpg",
        senderOrChat = "Lesedi Mpho",
        sizeMb = 11.4,
        mediaType = CleanupMediaType.PHOTO,
        isLargeFile = true,
        isRedundant = true,
        redundancyReason = "3 identical burst copies",
        duplicateCopies = 3,
        timestampOrder = 3
    ),
    CleanupMediaItem(
        id = "funny_meme_reaction",
        title = "Funny_Meme_Reaction_Clip.mp4",
        senderOrChat = "University Devs Chat",
        sizeMb = 8.9,
        mediaType = CleanupMediaType.VIDEO,
        isLargeFile = true,
        isRedundant = true,
        redundancyReason = "Forwarded many times (9x)",
        forwardCount = 9,
        duplicateCopies = 2,
        timestampOrder = 2
    ),
    CleanupMediaItem(
        id = "redundant_voice_note",
        title = "Voice_Note_Brainstorm_Copy_2.m4a",
        senderOrChat = "Tshepo Kgosi",
        sizeMb = 5.8,
        mediaType = CleanupMediaType.AUDIO,
        isLargeFile = true,
        isRedundant = true,
        redundancyReason = "Cached duplicate audio (2 copies)",
        duplicateCopies = 2,
        timestampOrder = 1
    )
)

internal fun formatMb(value: Double): String {
    return String.format(Locale.US, "%.1f MB", value.coerceAtLeast(0.0))
}

@Composable
fun CleanupWizardEntryCard(
    remainingItems: List<CleanupMediaItem>,
    freedMbTotal: Double,
    cardColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    dividerColor: Color,
    onOpenWizard: () -> Unit,
    onOpenWithCategory: (CleanupCategory) -> Unit
) {
    val largeFiles = remember(remainingItems) { remainingItems.filter { it.isLargeFile } }
    val redundantFiles = remember(remainingItems) { remainingItems.filter { it.isRedundant } }
    val totalCleanableMb = remember(remainingItems) { remainingItems.sumOf { it.sizeMb } }
    val largeFilesMb = remember(largeFiles) { largeFiles.sumOf { it.sizeMb } }
    val redundantMb = remember(redundantFiles) { redundantFiles.sumOf { it.sizeMb } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Storage management",
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = DeepPurplePrimary,
            modifier = Modifier.padding(start = 4.dp)
        )

        Surface(
            color = cardColor,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("storage_cleanup_wizard_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenWizard)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .testTag("storage_cleanup_wizard_row")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(DeepPurplePrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CleaningServices,
                            contentDescription = null,
                            tint = DeepPurplePrimary
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Cleanup Wizard",
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                            Surface(
                                color = DeepPurplePrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "Manage storage",
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeepPurplePrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = "Identify large files (> 5 MB) and redundant or forwarded media to free up space",
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = secondaryTextColor
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = if (remainingItems.isNotEmpty()) {
                                "${formatMb(totalCleanableMb)} can be freed • ${remainingItems.size} items detected"
                            } else {
                                "All clean! Freed ${formatMb(freedMbTotal)}"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (remainingItems.isNotEmpty()) DeepPurplePrimary else Color(0xFF10B981),
                            modifier = Modifier.testTag("storage_cleanup_wizard_summary")
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Cleanup Wizard",
                        tint = secondaryTextColor
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Segmented WhatsApp-style Storage Preview Bar
                val largeFraction = ((largeFilesMb / 500.0).toFloat()).coerceIn(0.05f, 0.55f)
                val redundantFraction = ((redundantMb / 500.0).toFloat()).coerceIn(0.04f, 0.35f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(DeepPurplePrimary.copy(alpha = 0.12f))
                ) {
                    if (remainingItems.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(largeFraction)
                                .background(DeepPurplePrimary)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(redundantFraction)
                                .background(Color(0xFFF59E0B))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f - (if (remainingItems.isNotEmpty()) (largeFraction + redundantFraction) else 0f))
                            .background(Color.Transparent)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                HorizontalDivider(thickness = 0.6.dp, color = dividerColor)

                Spacer(modifier = Modifier.height(10.dp))

                // Quick shortcuts into Large files & Redundant media
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { onOpenWithCategory(CleanupCategory.LARGE_FILES) },
                        color = DeepPurplePrimary.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("storage_cleanup_quick_large_files")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Larger than 5 MB",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryTextColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${formatMb(largeFilesMb)} • ${largeFiles.size} files",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary
                            )
                        }
                    }

                    Surface(
                        onClick = { onOpenWithCategory(CleanupCategory.REDUNDANT_MEDIA) },
                        color = Color(0xFFF59E0B).copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("storage_cleanup_quick_redundant_media")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Redundant media",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryTextColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${formatMb(redundantMb)} • ${redundantFiles.size} items",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFD97706)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CleanupWizardFullScreen(
    isDarkMode: Boolean,
    backgroundColor: Color,
    cardColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    dividerColor: Color,
    remainingItems: List<CleanupMediaItem>,
    selectedCategory: CleanupCategory,
    onSelectCategory: (CleanupCategory) -> Unit,
    freedMbTotal: Double,
    lastFreedBannerMessage: String?,
    showMoreMenu: Boolean,
    onToggleMoreMenu: (Boolean) -> Unit,
    onDeleteItems: (Set<String>) -> Unit,
    onRestoreAllItems: () -> Unit,
    onResetSettings: () -> Unit,
    onBack: () -> Unit
) {
    var selectedIds by rememberSaveable(remainingItems) {
        mutableStateOf(emptySet<String>())
    }
    var sortOrder by rememberSaveable {
        mutableStateOf(CleanupSortOrder.LARGEST)
    }
    var showSortMenu by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var deleteAllDuplicateCopies by rememberSaveable { mutableStateOf(true) }

    val filteredItems = remember(remainingItems, selectedCategory, sortOrder) {
        val base = when (selectedCategory) {
            CleanupCategory.ALL -> remainingItems
            CleanupCategory.LARGE_FILES -> remainingItems.filter { it.isLargeFile }
            CleanupCategory.REDUNDANT_MEDIA -> remainingItems.filter { it.isRedundant }
        }
        when (sortOrder) {
            CleanupSortOrder.LARGEST -> base.sortedByDescending { it.sizeMb }
            CleanupSortOrder.NEWEST -> base.sortedByDescending { it.timestampOrder }
            CleanupSortOrder.OLDEST -> base.sortedBy { it.timestampOrder }
        }
    }

    val largeFilesList = remember(remainingItems) { remainingItems.filter { it.isLargeFile } }
    val redundantList = remember(remainingItems) { remainingItems.filter { it.isRedundant } }

    val totalRemainingMb = remember(remainingItems) { remainingItems.sumOf { it.sizeMb } }
    val largeFilesMb = remember(largeFilesList) { largeFilesList.sumOf { it.sizeMb } }
    val redundantMb = remember(redundantList) { redundantList.sumOf { it.sizeMb } }
    val appBaseStorageMb = 107.5 // Chat DB & essential cache
    val totalUsedMb = totalRemainingMb + appBaseStorageMb

    val selectedItems = remember(remainingItems, selectedIds) {
        remainingItems.filter { it.id in selectedIds }
    }
    val selectedSizeMb = remember(selectedItems) {
        selectedItems.sumOf { it.sizeMb }
    }

    val allFilteredSelected = filteredItems.isNotEmpty() &&
        filteredItems.all { it.id in selectedIds }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("cleanup_wizard_screen")
    ) {
        // Top Header Bar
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
                            .testTag("cleanup_wizard_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = if (isDarkMode) Color.White else Color(0xFF1A0B2E)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cleanup Wizard",
                            fontFamily = InterFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) Color.White else Color(0xFF1A0B2E),
                            modifier = Modifier.testTag("cleanup_wizard_header_title")
                        )
                        Text(
                            text = "Manage storage • Free up space",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = secondaryTextColor
                        )
                    }

                    // Sort Button
                    Box {
                        IconButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("cleanup_sort_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = "Sort files",
                                tint = if (isDarkMode) Color.White else Color(0xFF1A0B2E)
                            )
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            CleanupSortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = order.label,
                                            fontFamily = InterFontFamily,
                                            fontWeight = if (sortOrder == order) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sortOrder == order) DeepPurplePrimary else primaryTextColor
                                        )
                                    },
                                    onClick = {
                                        sortOrder = order
                                        showSortMenu = false
                                    },
                                    modifier = Modifier.testTag("cleanup_sort_option_${order.name.lowercase()}")
                                )
                            }
                        }
                    }

                    // 3-Dot More Menu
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
                                        text = "Restore sample files",
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.CleaningServices,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary
                                    )
                                },
                                onClick = {
                                    onToggleMoreMenu(false)
                                    onRestoreAllItems()
                                },
                                modifier = Modifier.testTag("cleanup_restore_menu_item")
                            )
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

        // Scrollable Body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Celebration banner when space has been freed
            AnimatedVisibility(visible = lastFreedBannerMessage != null) {
                Surface(
                    color = Color(0xFF10B981).copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cleanup_wizard_freed_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = lastFreedBannerMessage.orEmpty(),
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryTextColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 1. WhatsApp-Style Storage Meter Card
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cleanup_wizard_meter_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = formatMb(totalUsedMb),
                                fontFamily = InterFontFamily,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepPurplePrimary,
                                modifier = Modifier.testTag("cleanup_wizard_used_space_value")
                            )
                            Text(
                                text = "Used by MegaChat",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = secondaryTextColor
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "42.6 GB",
                                fontFamily = InterFontFamily,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                            Text(
                                text = "Free on device",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = secondaryTextColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Multi-segment horizontal storage bar
                    val largeSeg = ((largeFilesMb / 600.0).toFloat()).coerceIn(0.02f, 0.50f)
                    val redundantSeg = ((redundantMb / 600.0).toFloat()).coerceIn(0.02f, 0.35f)
                    val baseSeg = 0.12f
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(DeepPurplePrimary.copy(alpha = 0.10f))
                    ) {
                        if (largeFilesMb > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(largeSeg)
                                    .background(DeepPurplePrimary)
                            )
                        }
                        if (redundantMb > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(redundantSeg)
                                    .background(Color(0xFFF59E0B))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(baseSeg)
                                .background(Color(0xFF0EA5E9))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight((1f - largeSeg - redundantSeg - baseSeg).coerceAtLeast(0.05f))
                                .background(Color.Transparent)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Legend
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StorageLegendDot(
                            color = DeepPurplePrimary,
                            label = "Large files (${formatMb(largeFilesMb)})",
                            textColor = secondaryTextColor
                        )
                        StorageLegendDot(
                            color = Color(0xFFF59E0B),
                            label = "Redundant (${formatMb(redundantMb)})",
                            textColor = secondaryTextColor
                        )
                        StorageLegendDot(
                            color = Color(0xFF0EA5E9),
                            label = "Chats & cache (${formatMb(appBaseStorageMb)})",
                            textColor = secondaryTextColor
                        )
                    }

                    if (freedMbTotal > 0.0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Total space freed with Cleanup Wizard: ${formatMb(freedMbTotal)}",
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF10B981),
                            modifier = Modifier.testTag("cleanup_wizard_total_freed_text")
                        )
                    }
                }
            }

            // 2. WhatsApp-style "Review and delete items" Breakdown Cards
            Text(
                text = "Review and delete items",
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPurplePrimary,
                modifier = Modifier.padding(start = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Card A: Larger than 5 MB
                val isLargeActive = selectedCategory == CleanupCategory.LARGE_FILES
                Surface(
                    onClick = {
                        onSelectCategory(
                            if (isLargeActive) CleanupCategory.ALL else CleanupCategory.LARGE_FILES
                        )
                    },
                    color = if (isLargeActive) DeepPurplePrimary.copy(alpha = 0.14f) else cardColor,
                    border = if (isLargeActive) BorderStroke(1.5.dp, DeepPurplePrimary) else null,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cleanup_card_large_files")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Larger than 5 MB",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatMb(largeFilesMb),
                            fontFamily = InterFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeepPurplePrimary
                        )
                        Text(
                            text = "${largeFilesList.size} large files",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = secondaryTextColor
                        )
                    }
                }

                // Card B: Forwarded many times & Duplicate media
                val isRedundantActive = selectedCategory == CleanupCategory.REDUNDANT_MEDIA
                Surface(
                    onClick = {
                        onSelectCategory(
                            if (isRedundantActive) CleanupCategory.ALL else CleanupCategory.REDUNDANT_MEDIA
                        )
                    },
                    color = if (isRedundantActive) Color(0xFFF59E0B).copy(alpha = 0.15f) else cardColor,
                    border = if (isRedundantActive) BorderStroke(1.5.dp, Color(0xFFF59E0B)) else null,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cleanup_card_redundant_media")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CopyAll,
                                contentDescription = null,
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Redundant media",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatMb(redundantMb),
                            fontFamily = InterFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFD97706)
                        )
                        Text(
                            text = "Forwarded & duplicates (${redundantList.size})",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = secondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. Smart Cleanup Recommendation Card (1-Tap Select Redundant or Select All)
            if (remainingItems.isNotEmpty()) {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cleanup_smart_suggestions_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoFixHigh,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Smart Cleanup Suggestions",
                                    fontFamily = InterFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryTextColor
                                )
                                Text(
                                    text = "Quickly select duplicate copies, frequently forwarded clips, or all large files",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryTextColor
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val redundantIds = remainingItems
                                        .filter { it.isRedundant }
                                        .map { it.id }
                                        .toSet()
                                    selectedIds = redundantIds
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cleanup_smart_select_redundant_button")
                            ) {
                                Text(
                                    text = "Select Redundant (${redundantList.size})",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeepPurplePrimary
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    selectedIds = if (allFilteredSelected) {
                                        selectedIds - filteredItems.map { it.id }.toSet()
                                    } else {
                                        selectedIds + filteredItems.map { it.id }.toSet()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cleanup_select_all_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SelectAll,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (allFilteredSelected) "Deselect All" else "Select All (${filteredItems.size})",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeepPurplePrimary
                                )
                            }
                        }
                    }
                }
            }

            // 4. Category Filter Chips + Sort Label
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cleanup_wizard_filter_tabs"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CleanupCategory.entries.forEach { category ->
                    val isSelected = selectedCategory == category
                    val tag = when (category) {
                        CleanupCategory.ALL -> "cleanup_filter_all"
                        CleanupCategory.LARGE_FILES -> "cleanup_filter_large"
                        CleanupCategory.REDUNDANT_MEDIA -> "cleanup_filter_redundant"
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectCategory(category) },
                        label = {
                            Text(
                                text = category.label,
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepPurplePrimary.copy(alpha = 0.16f),
                            selectedLabelColor = DeepPurplePrimary
                        ),
                        modifier = Modifier.testTag(tag)
                    )
                }
            }

            // 5. File List or Empty State
            if (filteredItems.isEmpty()) {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cleanup_empty_state_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "All Clean! Storage is Optimized",
                            fontFamily = InterFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "No large files or redundant media remaining in this category.",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = secondaryTextColor
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        TextButton(
                            onClick = onRestoreAllItems,
                            modifier = Modifier.testTag("cleanup_restore_items_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Restore sample files",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepPurplePrimary
                            )
                        }
                    }
                }
            } else {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cleanup_files_list_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${filteredItems.size} items • Sorted by ${sortOrder.label.lowercase()}",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryTextColor
                            )
                            Text(
                                text = formatMb(filteredItems.sumOf { it.sizeMb }),
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary
                            )
                        }

                        HorizontalDivider(thickness = 0.6.dp, color = dividerColor)

                        filteredItems.forEachIndexed { index, item ->
                            val isChecked = item.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (isChecked) {
                                            selectedIds - item.id
                                        } else {
                                            selectedIds + item.id
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("cleanup_item_${item.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        selectedIds = if (checked) {
                                            selectedIds + item.id
                                        } else {
                                            selectedIds - item.id
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = DeepPurplePrimary
                                    ),
                                    modifier = Modifier.testTag("cleanup_checkbox_${item.id}")
                                )

                                Spacer(modifier = Modifier.width(6.dp))

                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(item.mediaType.badgeColor.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.mediaType.icon,
                                        contentDescription = item.mediaType.label,
                                        tint = item.mediaType.badgeColor,
                                        modifier = Modifier.size(22.dp)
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
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Text(
                                            text = formatMb(item.sizeMb),
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepPurplePrimary
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = "${item.mediaType.label} • ${item.senderOrChat}",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.sp,
                                        color = secondaryTextColor
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    // WhatsApp-style tags (Forwarded many times / Duplicate / > 5 MB)
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (item.isLargeFile) {
                                            Surface(
                                                color = DeepPurplePrimary.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "> 5 MB",
                                                    fontFamily = InterFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = DeepPurplePrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        if (item.forwardCount > 0) {
                                            Surface(
                                                color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.Forward,
                                                        contentDescription = null,
                                                        tint = Color(0xFFD97706),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = "Forwarded ${item.forwardCount}x",
                                                        fontFamily = InterFontFamily,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFFD97706)
                                                    )
                                                }
                                            }
                                        } else if (item.isRedundant) {
                                            Surface(
                                                color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = item.redundancyReason,
                                                    fontFamily = InterFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFD97706),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (index < filteredItems.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = dividerColor,
                                    modifier = Modifier.padding(start = 64.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Sticky Action Bar for Deleting Selected Files
        Surface(
            color = if (isDarkMode) Color(0xFF1A0B2E) else Color.White,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedItems.isEmpty()) {
                                "Select files to clean up"
                            } else {
                                "${selectedItems.size} selected • ${formatMb(selectedSizeMb)}"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            modifier = Modifier.testTag("cleanup_selected_summary_text")
                        )
                        Text(
                            text = if (selectedItems.isEmpty()) {
                                "${formatMb(totalRemainingMb)} available to free"
                            } else {
                                "Ready to free ${formatMb(selectedSizeMb)}"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = secondaryTextColor
                        )
                    }

                    Button(
                        onClick = { showDeleteConfirmDialog = true },
                        enabled = selectedItems.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepPurplePrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("cleanup_delete_selected_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedItems.isEmpty()) {
                                "Clean Up"
                            } else {
                                "Delete (${formatMb(selectedSizeMb)})"
                            },
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }
    }

    // WhatsApp-style Delete Confirmation Dialog
    if (showDeleteConfirmDialog && selectedItems.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = {
                Text(
                    text = "Delete ${selectedItems.size} item(s)?",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "These items will be deleted from MegaChat storage. You will free up ${formatMb(selectedSizeMb)} of space.",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        color = secondaryTextColor
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { deleteAllDuplicateCopies = !deleteAllDuplicateCopies }
                    ) {
                        Checkbox(
                            checked = deleteAllDuplicateCopies,
                            onCheckedChange = { deleteAllDuplicateCopies = it },
                            colors = CheckboxDefaults.colors(checkedColor = DeepPurplePrimary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Also delete any duplicate copies of these media files",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = primaryTextColor
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val idsToRemove = selectedIds
                        selectedIds = emptySet()
                        showDeleteConfirmDialog = false
                        onDeleteItems(idsToRemove)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("cleanup_confirm_delete_button")
                ) {
                    Text(
                        text = "Delete (${formatMb(selectedSizeMb)})",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirmDialog = false },
                    modifier = Modifier.testTag("cleanup_cancel_delete_button")
                ) {
                    Text(
                        text = "Cancel",
                        fontFamily = InterFontFamily,
                        color = DeepPurplePrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            modifier = Modifier.testTag("cleanup_confirm_delete_dialog")
        )
    }
}

@Composable
private fun StorageLegendDot(
    color: Color,
    label: String,
    textColor: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 11.5.sp,
            color = textColor
        )
    }
}
