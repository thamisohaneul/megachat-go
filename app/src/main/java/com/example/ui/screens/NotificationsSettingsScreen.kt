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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsOff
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
    mutedStreaksCount: Int = 0,
    onToggleStreakReminders: ((Boolean) -> Unit)? = null,
    onToggleBadgeNotifications: ((Boolean) -> Unit)? = null,
    onOpenMutedStreaks: (() -> Unit)? = null,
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
    var streakReminders by remember(profile.streakReminders) {
        mutableStateOf(profile.streakReminders)
    }
    var badgeNotifications by remember(profile.badgeNotifications) {
        mutableStateOf(profile.badgeNotifications)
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

    val updateSetting: (String, Boolean) -> Unit = updateSetting@{ column, nextVal ->
        val prevVal = when (column) {
            "notif_messages" -> notifMessages
            "notif_calls" -> notifCalls
            "notif_live" -> notifLive
            "notif_likes" -> notifLikes
            "notif_comments" -> notifComments
            "notif_follows" -> notifFollows
            "notif_reposts" -> notifReposts
            else -> !nextVal
        }
        val applyLocal: (Boolean) -> Unit = { value ->
            when (column) {
                "notif_messages" -> notifMessages = value
                "notif_calls" -> notifCalls = value
                "notif_live" -> notifLive = value
                "notif_likes" -> notifLikes = value
                "notif_comments" -> notifComments = value
                "notif_follows" -> notifFollows = value
                "notif_reposts" -> notifReposts = value
            }
            asyncPrefs.edit().putBoolean(column, value).apply()
        }

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        val isOnline = if (cm != null) {
            val net = cm.activeNetwork
            net != null && cm.getNetworkCapabilities(net)
                ?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        } else {
            true
        }
        if (!isOnline) {
            android.widget.Toast.makeText(
                context,
                SupabaseClient.NO_INTERNET_MESSAGE,
                android.widget.Toast.LENGTH_SHORT
            ).show()
            return@updateSetting
        }

        applyLocal(nextVal)

        coroutineScope.launch(Dispatchers.IO) {
            val meId = resolveCurrentUserId()
            if (meId.isNotBlank()) {
                val res = runCatching {
                    SupabaseClient.from("profiles").update(mapOf(column to nextVal)) {
                        filter { eq("id", meId) }
                    }
                }
                if (!res.getOrDefault(false)) {
                    res.exceptionOrNull()?.let { e ->
                        Log.e("NotificationsSettings", "Failed to update $column=$nextVal for $meId: ${e.message}")
                    }
                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                        applyLocal(prevVal)
                        android.widget.Toast.makeText(
                            context,
                            SupabaseClient.sanitizeAuthErrorForUi(res.exceptionOrNull(), SupabaseClient.NO_INTERNET_MESSAGE),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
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

            // 8. Streaks & Badges section
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Streaks & Badges",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPurplePrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            NotificationToggleItem(
                title = "Streak reminders",
                subtitle = if (streakReminders) "Remind before streak ends" else "Streak pushes turned off",
                checked = streakReminders,
                onCheckedChange = { next ->
                    streakReminders = next
                    if (onToggleStreakReminders != null) {
                        onToggleStreakReminders(next)
                    }
                },
                testTag = "notif_toggle_streak_reminders",
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor
            )
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))
            NotificationToggleItem(
                title = "Badge notifications",
                subtitle = if (badgeNotifications) "Notify when new badges unlock" else "Badge pushes turned off",
                checked = badgeNotifications,
                onCheckedChange = { next ->
                    badgeNotifications = next
                    if (onToggleBadgeNotifications != null) {
                        onToggleBadgeNotifications(next)
                    }
                },
                testTag = "notif_toggle_badge_notifications",
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor
            )
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))
            if (onOpenMutedStreaks != null) {
                Surface(
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenMutedStreaks() }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("notif_muted_streaks_row")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsOff,
                            contentDescription = "Muted streaks",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Muted streaks",
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryTextColor
                            )
                            Text(
                                text = if (mutedStreaksCount == 0) "None muted"
                                else "$mutedStreaksCount muted",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = secondaryTextColor
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open muted streaks",
                            tint = secondaryTextColor
                        )
                    }
                }
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))
            }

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
