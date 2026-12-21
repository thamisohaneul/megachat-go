package com.example.ui.screens

import android.content.Context
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.NotificationCategoryPrefs
import com.example.data.UserProfileState
import com.example.network.SupabaseClient
import com.example.ui.components.MegaNotificationHelper
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.viewmodel.MegaViewModel
import com.megachatgo.data.EncryptedPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data class NotificationSettingsRow(
    val notif_messages: Boolean? = true,
    val notif_calls: Boolean? = true,
    val notif_live: Boolean? = true,
    val notif_likes: Boolean? = false,
    val notif_comments: Boolean? = false,
    val notif_follows: Boolean? = false,
    val notif_reposts: Boolean? = false
)

/**
 * Settings > Notifications Screen.
 * Displays Deep Purple toggles when ON, Grey when OFF for:
 * - Messages: ON (default) - "Pop-up + Sound"
 * - Calls: ON (default) - "Pop-up + Ring"
 * - Live: ON (default) - "Pop-up + Sound"
 * - Likes: OFF (default = SILENT) - "Silent - Tray only", with hint "OFF = Silent, no pop-up. ON = Pop-up!"
 * - Comments: OFF (default = SILENT)
 * - Follows: OFF (default = SILENT)
 * - Reposts: OFF (default = SILENT)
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
    val coroutineScope = rememberCoroutineScope()
    val asyncPrefs = remember(context) {
        context.getSharedPreferences(MegaViewModel.PREFS_NAME, Context.MODE_PRIVATE)
    }

    var notifMessages by remember {
        mutableStateOf(asyncPrefs.getBoolean("notif_messages", profile.notifMessages))
    }
    var notifCalls by remember {
        mutableStateOf(asyncPrefs.getBoolean("notif_calls", profile.notifCalls))
    }
    var notifLive by remember {
        mutableStateOf(asyncPrefs.getBoolean("notif_live", profile.notifLive))
    }
    var notifLikes by remember {
        mutableStateOf(asyncPrefs.getBoolean("notif_likes", profile.notifLikes))
    }
    var notifComments by remember {
        mutableStateOf(asyncPrefs.getBoolean("notif_comments", profile.notifComments))
    }
    var notifFollows by remember {
        mutableStateOf(asyncPrefs.getBoolean("notif_follows", profile.notifFollows))
    }
    var notifReposts by remember {
        mutableStateOf(asyncPrefs.getBoolean("notif_reposts", profile.notifReposts))
    }

    BackHandler {
        onBack()
    }

    // Helper to resolve current user ID
    fun resolveCurrentUserId(): String {
        if (profile.id.isNotBlank() && profile.id != "guest") return profile.id
        SupabaseClient.auth.currentUserOrNull()?.id?.takeIf { it.isNotBlank() }?.let { return it }
        runCatching { EncryptedPrefs(context).get("current_uid") }.getOrNull()?.takeIf { !it.isNullOrBlank() }?.let { return it }
        return ""
    }

    // Query notification settings from Supabase profiles table on screen open
    LaunchedEffect(Unit) {
        val meId = resolveCurrentUserId()
        if (meId.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val row = SupabaseClient.from("profiles")
                        .select("notif_messages,notif_calls,notif_live,notif_likes,notif_comments,notif_follows,notif_reposts") {
                            filter { eq("id", meId) }
                        }
                        .decodeList<NotificationSettingsRow>()
                        .firstOrNull()

                    if (row != null) {
                        withContext(Dispatchers.Main) {
                            row.notif_messages?.let {
                                notifMessages = it
                                asyncPrefs.edit().putBoolean("notif_messages", it).apply()
                            }
                            row.notif_calls?.let {
                                notifCalls = it
                                asyncPrefs.edit().putBoolean("notif_calls", it).apply()
                            }
                            row.notif_live?.let {
                                notifLive = it
                                asyncPrefs.edit().putBoolean("notif_live", it).apply()
                            }
                            row.notif_likes?.let {
                                notifLikes = it
                                asyncPrefs.edit().putBoolean("notif_likes", it).apply()
                            }
                            row.notif_comments?.let {
                                notifComments = it
                                asyncPrefs.edit().putBoolean("notif_comments", it).apply()
                            }
                            row.notif_follows?.let {
                                notifFollows = it
                                asyncPrefs.edit().putBoolean("notif_follows", it).apply()
                            }
                            row.notif_reposts?.let {
                                notifReposts = it
                                asyncPrefs.edit().putBoolean("notif_reposts", it).apply()
                            }
                        }
                    }
                }.onFailure { e ->
                    Log.d("NotificationsSettings", "Failed to query profiles notification settings: ${e.message}")
                }
            }
        }
    }

    val updateSetting: (String, Boolean) -> Unit = { column, nextVal ->
        when (column) {
            "notif_messages" -> notifMessages = nextVal
            "notif_calls" -> notifCalls = nextVal
            "notif_live" -> notifLive = nextVal
            "notif_likes" -> notifLikes = nextVal
            "notif_comments" -> notifComments = nextVal
            "notif_follows" -> notifFollows = nextVal
            "notif_reposts" -> notifReposts = nextVal
        }
        asyncPrefs.edit().putBoolean(column, nextVal).apply()

        coroutineScope.launch(Dispatchers.IO) {
            val meId = resolveCurrentUserId()
            if (meId.isNotBlank()) {
                runCatching {
                    SupabaseClient.from("profiles").update(mapOf(column to nextVal)) {
                        filter { eq("id", meId) }
                    }
                }.onFailure { e ->
                    Log.e("NotificationsSettings", "Failed to update $column=$nextVal for $meId: ${e.message}")
                }
            }
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outline.copy(
        alpha = if (profile.isDarkMode) 0.3f else 0.2f
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .testTag("notifications_settings_screen")
    ) {
        // Top Header Bar
        Surface(
            color = if (profile.isDarkMode) Color(0xFF1A0B2E) else Color.White,
            tonalElevation = 1.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(44.dp)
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
                        text = com.example.data.LocalAppLanguage.current.localizedStrings.notificationsTitle,
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (profile.isDarkMode) Color.White else Color(0xFF1A0B2E)
                    )
                }
                HorizontalDivider(color = dividerColor, thickness = 0.8.dp)
            }
        }

        // Toggles List
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 4.dp)
        ) {
            // Notification Preview Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clickable {
                        MegaNotificationHelper.postAppNotification(
                            context = context,
                            title = "Tebogo Seroke",
                            message = "MegaChat Go Version 1.0.0+1 is live ⚡",
                            showInAppHeadsUp = true
                        )
                    }
                    .testTag("notifications_transparent_icon_preview_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (profile.isDarkMode) Color(0xFF2E1065) else Color(0xFFF3E8FF)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_notification_megachat_transparent),
                        contentDescription = "Notification App Icon",
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("transparent_notification_app_icon")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tebogo Seroke",
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTextColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "MegaChat Go Version 1.0.0+1 is live ⚡",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = secondaryTextColor
                        )
                    }
                }
            }
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

            // 1. Messages: ON (default) - "Pop-up + Sound"
            NotificationToggleItem(
                title = "Messages",
                subtitle = if (notifMessages) "Pop-up + Sound" else "Silent - Tray only",
                checked = notifMessages,
                onCheckedChange = { updateSetting("notif_messages", it) },
                testTag = "notif_toggle_messages",
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor
            )
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))

            // 2. Calls: ON (default) - "Pop-up + Ring"
            NotificationToggleItem(
                title = "Calls",
                subtitle = if (notifCalls) "Pop-up + Ring" else "Silent - Tray only",
                checked = notifCalls,
                onCheckedChange = { updateSetting("notif_calls", it) },
                testTag = "notif_toggle_calls",
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor
            )
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))

            // 3. Live: ON (default) - "Pop-up + Sound"
            NotificationToggleItem(
                title = "Live",
                subtitle = if (notifLive) "Pop-up + Sound" else "Silent - Tray only",
                checked = notifLive,
                onCheckedChange = { updateSetting("notif_live", it) },
                testTag = "notif_toggle_live",
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor
            )
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))

            // 4. Likes: OFF (default = SILENT) - "Silent - Tray only" + Hint text
            NotificationToggleItem(
                title = "Likes",
                subtitle = if (notifLikes) "Pop-up + Sound" else "Silent - Tray only",
                checked = notifLikes,
                onCheckedChange = { updateSetting("notif_likes", it) },
                testTag = "notif_toggle_likes",
                helperText = "OFF = Silent, no pop-up. ON = Pop-up!",
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor
            )
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))

            // 5. Comments: OFF (default = SILENT)
            NotificationToggleItem(
                title = "Comments",
                subtitle = if (notifComments) "Pop-up + Sound" else "Silent - Tray only",
                checked = notifComments,
                onCheckedChange = { updateSetting("notif_comments", it) },
                testTag = "notif_toggle_comments",
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor
            )
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))

            // 6. Follows: OFF (default = SILENT)
            NotificationToggleItem(
                title = "Follows",
                subtitle = if (notifFollows) "Pop-up + Sound" else "Silent - Tray only",
                checked = notifFollows,
                onCheckedChange = { updateSetting("notif_follows", it) },
                testTag = "notif_toggle_follows",
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor
            )
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))

            // 7. Reposts: OFF (default = SILENT)
            NotificationToggleItem(
                title = "Reposts",
                subtitle = if (notifReposts) "Pop-up + Sound" else "Silent - Tray only",
                checked = notifReposts,
                onCheckedChange = { updateSetting("notif_reposts", it) },
                testTag = "notif_toggle_reposts",
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor
            )
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun NotificationToggleItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    helperText: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = InterFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryTextColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    color = secondaryTextColor
                )
                if (helperText != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = helperText,
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (checked) DeepPurplePrimary else secondaryTextColor.copy(alpha = 0.85f),
                        modifier = Modifier.testTag("notif_likes_hint_text")
                    )
                }
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = DeepPurplePrimary,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color(0xFF9E9E9E),
                    uncheckedBorderColor = Color.Transparent
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
