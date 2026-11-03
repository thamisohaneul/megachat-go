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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NotificationCategoryPrefs
import com.example.data.NotificationVibrateOption
import com.example.data.UserProfileState
import com.example.ui.components.MegaNotificationHelper
import com.example.ui.components.TransparentNotificationAppIcon
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.viewmodel.MegaViewModel

private enum class NotificationSectionTarget(val title: String, val tagPrefix: String) {
    MESSAGES("Messages", "messages"),
    GROUPS("Groups", "groups"),
    STORY("Story", "story")
}

/**
 * Full-screen Notifications settings screen displaying:
 * 1. Messages section:
 *    - Conversation tones (toggle ON or OFF)
 *    - Notification tone (toggle ON or OFF)
 *    - Vibrate (• Off • Default • Short • Long — opens in a half-screen bottom sheet)
 *    - Use high priority notifications (show previews of notifications at the top of the screen)
 *    - Reaction notification (show notifications for reactions to messages you send/receive)
 * 2. Groups section:
 *    - Same 5 customizable settings as above for Groups
 * 3. Story section:
 *    - Same 5 customizable settings as above for Story
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSettingsScreen(
    profile: UserProfileState,
    onUpdateMessagesNotifications: (NotificationCategoryPrefs) -> Unit = {},
    onUpdateGroupsNotifications: (NotificationCategoryPrefs) -> Unit = {},
    onUpdateStoryNotifications: (NotificationCategoryPrefs) -> Unit = {},
    onResetNotificationSettings: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val asyncPrefs = remember(context) {
        context.getSharedPreferences(MegaViewModel.PREFS_NAME, Context.MODE_PRIVATE)
    }

    var messagesPrefs by remember(profile.messagesNotifications) {
        mutableStateOf(profile.messagesNotifications)
    }
    var groupsPrefs by remember(profile.groupsNotifications) {
        mutableStateOf(profile.groupsNotifications)
    }
    var storyPrefs by remember(profile.storyNotifications) {
        mutableStateOf(profile.storyNotifications)
    }

    var activeVibrateTarget by remember { mutableStateOf<NotificationSectionTarget?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }

    BackHandler {
        if (activeVibrateTarget != null) {
            activeVibrateTarget = null
        } else if (showMoreMenu) {
            showMoreMenu = false
        } else {
            onBack()
        }
    }

    val serializePrefs: (NotificationCategoryPrefs) -> String = { p ->
        listOf(
            p.conversationTones.toString(),
            p.notificationTone.toString(),
            p.vibrate.name,
            p.highPriorityNotifications.toString(),
            p.reactionNotifications.toString()
        ).joinToString("|")
    }

    val saveMessagesPrefs: (NotificationCategoryPrefs) -> Unit = { updated ->
        messagesPrefs = updated
        asyncPrefs.edit()
            .putString(MegaViewModel.KEY_MSG_NOTIF_PREFS, serializePrefs(updated))
            .apply()
        onUpdateMessagesNotifications(updated)
    }

    val saveGroupsPrefs: (NotificationCategoryPrefs) -> Unit = { updated ->
        groupsPrefs = updated
        asyncPrefs.edit()
            .putString(MegaViewModel.KEY_GRP_NOTIF_PREFS, serializePrefs(updated))
            .apply()
        onUpdateGroupsNotifications(updated)
    }

    val saveStoryPrefs: (NotificationCategoryPrefs) -> Unit = { updated ->
        storyPrefs = updated
        asyncPrefs.edit()
            .putString(MegaViewModel.KEY_STORY_NOTIF_PREFS, serializePrefs(updated))
            .apply()
        onUpdateStoryNotifications(updated)
    }

    val resetAllNotificationSettings: () -> Unit = {
        val defaults = NotificationCategoryPrefs()
        val serializedDefault = serializePrefs(defaults)
        messagesPrefs = defaults
        groupsPrefs = defaults
        storyPrefs = defaults
        asyncPrefs.edit()
            .putString(MegaViewModel.KEY_MSG_NOTIF_PREFS, serializedDefault)
            .putString(MegaViewModel.KEY_GRP_NOTIF_PREFS, serializedDefault)
            .putString(MegaViewModel.KEY_STORY_NOTIF_PREFS, serializedDefault)
            .apply()
        onUpdateMessagesNotifications(defaults)
        onUpdateGroupsNotifications(defaults)
        onUpdateStoryNotifications(defaults)
        onResetNotificationSettings()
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("notifications_settings_screen")
    ) {
        // Top Header Bar: Notifications signature moved up in line with Chats (top = 0.dp, bottom = 2.dp, 20.sp SemiBold)
        Surface(
            color = if (profile.isDarkMode) Color(0xFF1A0B2E) else Color.White,
            tonalElevation = 1.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 0.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("notifications_settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Text(
                        text = "Notifications",
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("notifications_settings_header_title")
                    )

                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("notifications_more_menu_button")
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
                            modifier = Modifier.testTag("notifications_more_dropdown_menu")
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
                                    resetAllNotificationSettings()
                                },
                                modifier = Modifier.testTag("notifications_reset_settings_menu_item")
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

        // Full-Screen Scrollable Content for Messages, Groups, and Story with balanced spacing
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Official MegaChat Go Notification Icon Preview (Status Bar, Notification Shade, Lock Screen & Heads-Up)
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        MegaNotificationHelper.postSampleNotification(
                            context = context,
                            senderName = "Tebogo Seroke",
                            messageText = "MegaChat Go Version 1.0.0+1 is live ⚡",
                            highPriority = messagesPrefs.highPriorityNotifications,
                            chatId = "chat_tebogo",
                            showInAppHeadsUp = true,
                            isChatNotification = true
                        )
                    }
                    .testTag("notifications_transparent_icon_preview_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TransparentNotificationAppIcon(
                        size = 42.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tebogo Seroke",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "MegaChat Go Version 1.0.0+1 is live ⚡",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = secondaryTextColor
                        )
                    }
                }
            }

            // 1. Messages Section
            NotificationCategorySectionCard(
                sectionTitle = "Messages",
                tagPrefix = NotificationSectionTarget.MESSAGES.tagPrefix,
                prefs = messagesPrefs,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                dividerColor = dividerColor,
                onToggleConversationTones = { enabled ->
                    saveMessagesPrefs(messagesPrefs.copy(conversationTones = enabled))
                },
                onToggleNotificationTone = { enabled ->
                    saveMessagesPrefs(messagesPrefs.copy(notificationTone = enabled))
                },
                onOpenVibrateHalfScreen = {
                    activeVibrateTarget = NotificationSectionTarget.MESSAGES
                },
                onToggleHighPriority = { enabled ->
                    saveMessagesPrefs(messagesPrefs.copy(highPriorityNotifications = enabled))
                },
                onToggleReactionNotification = { enabled ->
                    saveMessagesPrefs(messagesPrefs.copy(reactionNotifications = enabled))
                }
            )

            // 2. Groups Section
            NotificationCategorySectionCard(
                sectionTitle = "Groups",
                tagPrefix = NotificationSectionTarget.GROUPS.tagPrefix,
                prefs = groupsPrefs,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                dividerColor = dividerColor,
                onToggleConversationTones = { enabled ->
                    saveGroupsPrefs(groupsPrefs.copy(conversationTones = enabled))
                },
                onToggleNotificationTone = { enabled ->
                    saveGroupsPrefs(groupsPrefs.copy(notificationTone = enabled))
                },
                onOpenVibrateHalfScreen = {
                    activeVibrateTarget = NotificationSectionTarget.GROUPS
                },
                onToggleHighPriority = { enabled ->
                    saveGroupsPrefs(groupsPrefs.copy(highPriorityNotifications = enabled))
                },
                onToggleReactionNotification = { enabled ->
                    saveGroupsPrefs(groupsPrefs.copy(reactionNotifications = enabled))
                }
            )

            // 3. Story Section
            NotificationCategorySectionCard(
                sectionTitle = "Story",
                tagPrefix = NotificationSectionTarget.STORY.tagPrefix,
                prefs = storyPrefs,
                cardColor = cardColor,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                dividerColor = dividerColor,
                onToggleConversationTones = { enabled ->
                    saveStoryPrefs(storyPrefs.copy(conversationTones = enabled))
                },
                onToggleNotificationTone = { enabled ->
                    saveStoryPrefs(storyPrefs.copy(notificationTone = enabled))
                },
                onOpenVibrateHalfScreen = {
                    activeVibrateTarget = NotificationSectionTarget.STORY
                },
                onToggleHighPriority = { enabled ->
                    saveStoryPrefs(storyPrefs.copy(highPriorityNotifications = enabled))
                },
                onToggleReactionNotification = { enabled ->
                    saveStoryPrefs(storyPrefs.copy(reactionNotifications = enabled))
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Half-screen bottom sheet for Vibrate (• Off • Default • Short • Long)
    activeVibrateTarget?.let { target ->
        val currentVibrate = when (target) {
            NotificationSectionTarget.MESSAGES -> messagesPrefs.vibrate
            NotificationSectionTarget.GROUPS -> groupsPrefs.vibrate
            NotificationSectionTarget.STORY -> storyPrefs.vibrate
        }
        val onSelectVibrate: (NotificationVibrateOption) -> Unit = { selected ->
            when (target) {
                NotificationSectionTarget.MESSAGES ->
                    saveMessagesPrefs(messagesPrefs.copy(vibrate = selected))
                NotificationSectionTarget.GROUPS ->
                    saveGroupsPrefs(groupsPrefs.copy(vibrate = selected))
                NotificationSectionTarget.STORY ->
                    saveStoryPrefs(storyPrefs.copy(vibrate = selected))
            }
            activeVibrateTarget = null
        }

        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
        ModalBottomSheet(
            onDismissRequest = { activeVibrateTarget = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.testTag("notifications_vibrate_half_screen")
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
                    Column {
                        Text(
                            text = "Vibrate",
                            fontFamily = InterFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor,
                            modifier = Modifier.testTag("vibrate_sheet_title")
                        )
                        Text(
                            text = "${target.title} notifications",
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = secondaryTextColor
                        )
                    }
                    IconButton(onClick = { activeVibrateTarget = null }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = secondaryTextColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                NotificationVibrateOption.entries.forEach { option ->
                    val isSelected = currentVibrate == option
                    val optionTag = "vibrate_option_${option.name.lowercase()}"
                    Surface(
                        onClick = { onSelectVibrate(option) },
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
                                .padding(horizontal = 10.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectVibrate(option) },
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
                        onClick = { activeVibrateTarget = null },
                        modifier = Modifier.testTag("vibrate_sheet_cancel")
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
private fun NotificationCategorySectionCard(
    sectionTitle: String,
    tagPrefix: String,
    prefs: NotificationCategoryPrefs,
    cardColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    dividerColor: Color,
    onToggleConversationTones: (Boolean) -> Unit,
    onToggleNotificationTone: (Boolean) -> Unit,
    onOpenVibrateHalfScreen: () -> Unit,
    onToggleHighPriority: (Boolean) -> Unit,
    onToggleReactionNotification: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notifications_section_$tagPrefix"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = sectionTitle,
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = DeepPurplePrimary,
            modifier = Modifier
                .padding(start = 4.dp)
                .testTag("${tagPrefix}_section_header")
        )

        Surface(
            color = cardColor,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 1. Conversation tones = The user toggles it ON or OFF
                NotificationSwitchRow(
                    title = "Conversation tones",
                    subtitle = "Play sounds for incoming and outgoing messages",
                    checked = prefs.conversationTones,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    rowTestTag = "${tagPrefix}_conversation_tones_row",
                    switchTestTag = "${tagPrefix}_conversation_tones_switch",
                    onCheckedChange = onToggleConversationTones
                )

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = dividerColor,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // 2. Notification tone = toggles ON or OFF
                NotificationSwitchRow(
                    title = "Notification tone",
                    subtitle = if (prefs.notificationTone) "On • Default notification sound" else "Off",
                    checked = prefs.notificationTone,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    rowTestTag = "${tagPrefix}_notification_tone_row",
                    switchTestTag = "${tagPrefix}_notification_tone_switch",
                    onCheckedChange = onToggleNotificationTone
                )

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = dividerColor,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // 3. Vibrate = • Off • Default • Short • Long (opens half screen)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenVibrateHalfScreen() }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("${tagPrefix}_vibrate_row")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Vibrate",
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryTextColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = prefs.vibrate.label,
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = secondaryTextColor,
                            modifier = Modifier.testTag("${tagPrefix}_vibrate_value")
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = dividerColor,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // 4. Use high priority notifications = show previews of notifications at the top of the screen
                NotificationSwitchRow(
                    title = "Use high priority notifications",
                    subtitle = "Show previews of notifications at the top of the screen",
                    checked = prefs.highPriorityNotifications,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    rowTestTag = "${tagPrefix}_high_priority_row",
                    switchTestTag = "${tagPrefix}_high_priority_switch",
                    onCheckedChange = onToggleHighPriority
                )

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = dividerColor,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // 5. Reaction notification = show notifications for reactions to messages you send/receive
                NotificationSwitchRow(
                    title = "Reaction notification",
                    subtitle = "Show notifications for reactions to messages you send/receive",
                    checked = prefs.reactionNotifications,
                    primaryTextColor = primaryTextColor,
                    secondaryTextColor = secondaryTextColor,
                    rowTestTag = "${tagPrefix}_reaction_notification_row",
                    switchTestTag = "${tagPrefix}_reaction_notification_switch",
                    onCheckedChange = onToggleReactionNotification
                )
            }
        }
    }
}

@Composable
private fun NotificationSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    rowTestTag: String,
    switchTestTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(rowTestTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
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

        Spacer(modifier = Modifier.width(12.dp))

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = DeepPurplePrimary
            ),
            modifier = Modifier.testTag(switchTestTag)
        )
    }
}
