package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ChatMessageEntity
import com.example.data.MessageMediaType
import com.example.network.LocalMessageReminder
import com.example.network.MessageReminderFormatter
import com.example.network.ReminderTimeBucket
import com.example.receiver.MessageReminderScheduler
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.SoftPurpleTint
import kotlinx.coroutines.launch
import java.util.Calendar

fun reminderMediaSummary(msg: ChatMessageEntity): Pair<String, String> {
    return when {
        msg.mediaType.equals(MessageMediaType.VOICE_NOTE.name, true) ->
            "Voice note ${msg.mediaSubtitle.ifBlank { "" }}".trim() to msg.text.trim()
        msg.mediaType.equals(MessageMediaType.VIDEO_NOTE.name, true) ->
            "Video note ${msg.mediaSubtitle.ifBlank { "" }}".trim() to msg.text.trim()
        msg.mediaType.equals(MessageMediaType.VIDEO.name, true) ->
            "Video" to msg.text.trim()
        msg.mediaType.equals(MessageMediaType.IMAGE.name, true) ||
            msg.mediaType.equals(MessageMediaType.CAROUSEL.name, true) ->
            "Photo" to msg.text.trim()
        msg.mediaType.equals(MessageMediaType.FILE_PDF.name, true) ||
            msg.mediaType.equals(MessageMediaType.FILE_FIG.name, true) ->
            (msg.mediaTitle.ifBlank { "Document" }) to msg.text.trim()
        else -> "" to msg.text.trim()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimePickerBottomSheet(
    peerName: String,
    previewText: String,
    mediaLabel: String,
    mediaThumbUrl: String,
    existingReminder: LocalMessageReminder?,
    isDarkMode: Boolean,
    isSaving: Boolean = false,
    onSetReminder: (Long) -> Unit,
    onRemoveReminder: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nowMs = remember { System.currentTimeMillis() }
    val tonightPassed = remember(nowMs) { MessageReminderFormatter.isTonight19Passed(nowMs) }

    var selectedChip by remember(existingReminder?.id) {
        mutableStateOf(
            if (existingReminder != null) "custom"
            else if (!tonightPassed) "tonight"
            else "in1h"
        )
    }
    var chosenTimeMs by remember(existingReminder?.id) {
        mutableLongStateOf(
            when {
                existingReminder != null && existingReminder.remindAtMs > nowMs -> existingReminder.remindAtMs
                !tonightPassed -> MessageReminderFormatter.tonight19Ms()
                else -> nowMs + 60L * 60_000L
            }
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showExactAlarmDialog by remember { mutableStateOf(false) }

    val sheetBg = if (isDarkMode) Color(0xFF140D26) else Color.White
    val cardBg = if (isDarkMode) Color(0xFF1E1538) else Color(0xFFF6F2FF)
    val primaryText = if (isDarkMode) Color.White else Color(0xFF1A103D)
    val secondaryText = if (isDarkMode) Color(0xFFBBAED8) else Color(0xFF6B5B95)

    fun openCustomDateTimePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = chosenTimeMs.coerceAtLeast(System.currentTimeMillis() + 60_000L) }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val picked = Calendar.getInstance().apply {
                            set(year, month, day, hour, minute, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        if (picked <= System.currentTimeMillis()) {
                            errorMsg = "Pick a future time"
                        } else {
                            errorMsg = null
                            selectedChip = "custom"
                            chosenTimeMs = picked
                        }
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    true
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis() - 1000L
        }.show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(DeepPurplePrimary.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existingReminder != null) {
                            "Reminder • ${MessageReminderFormatter.formatShort(existingReminder.remindAtMs)}"
                        } else "Remind me",
                        fontFamily = InterFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                    if (peerName.isNotBlank()) {
                        Text(
                            text = peerName,
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = secondaryText
                        )
                    }
                }
            }

            // Message preview card
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.15f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    if (mediaThumbUrl.isNotBlank() && mediaThumbUrl.startsWith("http", ignoreCase = true)) {
                        AsyncImage(
                            model = mediaThumbUrl,
                            contentDescription = "Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        if (mediaLabel.isNotBlank()) {
                            Text(
                                text = mediaLabel,
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepPurplePrimary
                            )
                        }
                        if (previewText.isNotBlank()) {
                            Text(
                                text = remember(previewText) {
                                    com.example.ui.components.formatMegaRichText(previewText)
                                },
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                color = primaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Quick time chips (2x2 clean grid)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ReminderChip(
                        label = "In 1 hour",
                        selected = selectedChip == "in1h",
                        enabled = true,
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f).testTag("reminder_chip_1h"),
                        onClick = {
                            selectedChip = "in1h"
                            chosenTimeMs = System.currentTimeMillis() + 60L * 60_000L
                            errorMsg = null
                        }
                    )
                    ReminderChip(
                        label = "Tonight 19:00",
                        selected = selectedChip == "tonight",
                        enabled = !tonightPassed,
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f).testTag("reminder_chip_tonight"),
                        onClick = {
                            if (!tonightPassed) {
                                selectedChip = "tonight"
                                chosenTimeMs = MessageReminderFormatter.tonight19Ms()
                                errorMsg = null
                            }
                        }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ReminderChip(
                        label = "Tomorrow 09:00",
                        selected = selectedChip == "tomorrow",
                        enabled = true,
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f).testTag("reminder_chip_tomorrow"),
                        onClick = {
                            selectedChip = "tomorrow"
                            chosenTimeMs = MessageReminderFormatter.tomorrow09Ms()
                            errorMsg = null
                        }
                    )
                    ReminderChip(
                        label = if (selectedChip == "custom") MessageReminderFormatter.formatShort(chosenTimeMs) else "Pick date/time",
                        selected = selectedChip == "custom",
                        enabled = true,
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f).testTag("reminder_chip_custom"),
                        onClick = { openCustomDateTimePicker() }
                    )
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg!!,
                    color = Color(0xFFEF4444),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Button(
                onClick = {
                    val now = System.currentTimeMillis()
                    if (chosenTimeMs <= now) {
                        errorMsg = "Pick a future time"
                        return@Button
                    }
                    if (MessageReminderScheduler.shouldPromptExactAlarmOnce(context)) {
                        showExactAlarmDialog = true
                    }
                    onSetReminder(chosenTimeMs)
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("reminder_set_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Text(
                        text = if (existingReminder != null) "Update reminder" else "Set reminder",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }

            if (existingReminder != null) {
                TextButton(
                    onClick = onRemoveReminder,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("reminder_remove_button")
                ) {
                    Text(
                        text = "Remove reminder",
                        color = Color(0xFFEF4444),
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }

    if (showExactAlarmDialog) {
        AlertDialog(
            onDismissRequest = { showExactAlarmDialog = false },
            title = { Text("Allow exact reminders", fontWeight = FontWeight.Bold) },
            text = { Text("Enable Alarms & reminders so your message reminders ring at the exact minute, even when your phone is idle.") },
            confirmButton = {
                TextButton(onClick = {
                    showExactAlarmDialog = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                }) {
                    Text("Settings", color = DeepPurplePrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExactAlarmDialog = false }) {
                    Text("Later", color = secondaryText)
                }
            }
        )
    }
}

@Composable
private fun ReminderChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> if (isDarkMode) Color(0xFF1C1829) else Color(0xFFEEEAF6)
        selected -> DeepPurplePrimary
        else -> if (isDarkMode) Color(0xFF1F1639) else SoftPurpleTint
    }
    val fg = when {
        !enabled -> if (isDarkMode) Color(0xFF6B6284) else Color(0xFF9E94B8)
        selected -> Color.White
        else -> DeepPurplePrimary
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = if (selected) null else BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = if (enabled) 0.25f else 0.08f)),
        modifier = modifier.height(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(
                text = label,
                fontFamily = InterFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageRemindersScreen(
    reminders: List<LocalMessageReminder>,
    isDarkMode: Boolean,
    peerFilterId: String? = null,
    peerFilterName: String? = null,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onBack: () -> Unit,
    onOpenReminderMessage: (LocalMessageReminder) -> Unit,
    onEditReminderTime: (LocalMessageReminder, Long) -> Unit,
    onMarkDone: (LocalMessageReminder) -> Unit,
    onRemoveReminder: (LocalMessageReminder) -> Unit,
    onUndoRemove: (LocalMessageReminder) -> Unit
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var editingReminder by remember { mutableStateOf<LocalMessageReminder?>(null) }

    val filteredPending = remember(reminders, peerFilterId) {
        val now = System.currentTimeMillis()
        reminders.filter { rem ->
            rem.isPending &&
                (peerFilterId.isNullOrBlank() || rem.peerId.equals(peerFilterId, ignoreCase = true)) &&
                !MessageReminderFormatter.isDisappearingExpiredBefore(rem, now)
        }.sortedBy { it.remindAtMs }
    }

    val grouped = remember(filteredPending) {
        val now = System.currentTimeMillis()
        ReminderTimeBucket.entries.mapNotNull { bucket ->
            val items = filteredPending.filter { MessageReminderFormatter.bucketFor(it.remindAtMs, now) == bucket }
            if (items.isEmpty()) null else bucket to items
        }
    }

    val bg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant

    fun removeWithUndo(item: LocalMessageReminder) {
        onRemoveReminder(item)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Reminder removed",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                onUndoRemove(item)
            }
        }
    }

    Scaffold(
        containerColor = bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("message_reminders_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("reminders_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = textColor)
                }
                Text(
                    text = if (!peerFilterName.isNullOrBlank()) "Reminders • $peerFilterName" else "Reminders",
                    fontFamily = InterFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = DeepPurplePrimary.copy(alpha = 0.14f))

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                if (grouped.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurplePrimary.copy(alpha = 0.12f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsNone,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary.copy(alpha = 0.72f),
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (!peerFilterName.isNullOrBlank()) "No reminders with $peerFilterName" else "No reminders",
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                textAlign = TextAlign.Center
                            )
                            if (peerFilterName.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Long-press a message and tap Remind me.",
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    color = subColor,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        grouped.forEach { (bucket, items) ->
                            item(key = "hdr_${bucket.name}") {
                                Text(
                                    text = bucket.label,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (bucket == ReminderTimeBucket.OVERDUE) Color(0xFFEF4444) else DeepPurplePrimary,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
                                )
                            }
                            items(items, key = { it.id.ifBlank { it.messageId } }) { item ->
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { value ->
                                        if (value == SwipeToDismissBoxValue.EndToStart) {
                                            removeWithUndo(item)
                                            true
                                        } else false
                                    }
                                )
                                SwipeToDismissBox(
                                    state = dismissState,
                                    enableDismissFromStartToEnd = false,
                                    backgroundContent = {
                                        Box(
                                            contentAlignment = Alignment.CenterEnd,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(Color(0xFFEF4444).copy(alpha = 0.16f))
                                                .padding(horizontal = 20.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Remove reminder",
                                                tint = Color(0xFFEF4444)
                                            )
                                        }
                                    }
                                ) {
                                    ReminderListItemCard(
                                        item = item,
                                        showPeerName = peerFilterId.isNullOrBlank(),
                                        cardBg = cardBg,
                                        textColor = textColor,
                                        subColor = subColor,
                                        onClick = { onOpenReminderMessage(item) },
                                        onEdit = { editingReminder = item },
                                        onDone = { onMarkDone(item) },
                                        onRemove = { removeWithUndo(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingReminder?.let { target ->
        ReminderTimePickerBottomSheet(
            peerName = target.peerName,
            previewText = target.previewText,
            mediaLabel = target.mediaLabel,
            mediaThumbUrl = target.mediaThumbUrl,
            existingReminder = target,
            isDarkMode = isDarkMode,
            onSetReminder = { nextMs ->
                editingReminder = null
                onEditReminderTime(target, nextMs)
            },
            onRemoveReminder = {
                editingReminder = null
                removeWithUndo(target)
            },
            onDismiss = { editingReminder = null }
        )
    }
}

@Composable
private fun ReminderListItemCard(
    item: LocalMessageReminder,
    showPeerName: Boolean,
    cardBg: Color,
    textColor: Color,
    subColor: Color,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDone: () -> Unit,
    onRemove: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        color = cardBg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("reminder_row_${item.messageId}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            MegaAvatar(
                avatarResName = item.peerAvatarResName,
                name = item.peerName.ifBlank { "Chat" },
                size = 44.dp,
                isOnline = false
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (showPeerName) {
                    Text(
                        text = item.peerName.ifBlank { "Chat" },
                        fontFamily = InterFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val preview = when {
                    item.mediaLabel.isNotBlank() && item.previewText.isNotBlank() -> "${item.mediaLabel} • ${item.previewText}"
                    item.mediaLabel.isNotBlank() -> item.mediaLabel
                    item.previewText.isNotBlank() -> item.previewText
                    else -> "Saved message"
                }
                Text(
                    text = preview,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    color = if (showPeerName) subColor else textColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.AccessTime,
                        contentDescription = null,
                        tint = if (item.isOverdue) Color(0xFFEF4444) else DeepPurplePrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = MessageReminderFormatter.formatShort(item.remindAtMs),
                        fontFamily = InterFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (item.isOverdue) Color(0xFFEF4444) else DeepPurplePrimary
                    )
                }
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = subColor)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = DeepPurplePrimary) },
                        onClick = {
                            menuOpen = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Done") },
                        leadingIcon = { Icon(Icons.Filled.Check, contentDescription = null, tint = DeepPurplePrimary) },
                        onClick = {
                            menuOpen = false
                            onDone()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove", color = Color(0xFFEF4444)) },
                        leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = Color(0xFFEF4444)) },
                        onClick = {
                            menuOpen = false
                            onRemove()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ChatRoomRemindersHost(
    showPeerRemindersScreen: Boolean,
    reminderSheetTargetMessage: ChatMessageEntity?,
    showReminderNotifDeniedDialog: Boolean,
    allMessageReminders: List<LocalMessageReminder>,
    pendingRemindersByMsgId: Map<String, LocalMessageReminder>,
    remindersRefreshing: Boolean,
    peerId: String,
    chat: com.example.data.ChatThreadEntity,
    isDarkMode: Boolean,
    isCurrentChatLocked: Boolean,
    isCurrentChatHidden: Boolean,
    viewModel: com.example.viewmodel.MegaViewModel?,
    onClosePeerRemindersScreen: () -> Unit,
    onJumpToMessage: (String) -> Unit,
    onDismissSheet: () -> Unit,
    onDismissNotifDeniedDialog: () -> Unit,
    onEnsureNotificationPermission: () -> Unit
) {
    val context = LocalContext.current

    if (showPeerRemindersScreen) {
        MessageRemindersScreen(
            reminders = allMessageReminders,
            isDarkMode = isDarkMode,
            peerFilterId = peerId,
            peerFilterName = chat.name,
            isRefreshing = remindersRefreshing,
            onRefresh = { viewModel?.loadAndSyncReminders() },
            onBack = onClosePeerRemindersScreen,
            onOpenReminderMessage = { rem ->
                onClosePeerRemindersScreen()
                onJumpToMessage(rem.messageId)
            },
            onEditReminderTime = { rem, nextMs ->
                viewModel?.updateMessageReminderTime(rem, nextMs)
            },
            onMarkDone = { rem ->
                viewModel?.markReminderDone(rem)
            },
            onRemoveReminder = { rem ->
                viewModel?.removeMessageReminder(rem, showToastMsg = false)
            },
            onUndoRemove = { rem ->
                viewModel?.restoreMessageReminder(rem)
            }
        )
    }

    reminderSheetTargetMessage?.let { remTarget ->
        val (mediaLabel, previewText) = remember(remTarget.id) { reminderMediaSummary(remTarget) }
        val thumbUrl = remember(remTarget.id) {
            remTarget.mediaDrawableName.split(",").firstOrNull()?.trim().orEmpty()
                .takeIf { it.startsWith("http", ignoreCase = true) }.orEmpty()
        }
        val existingRem = pendingRemindersByMsgId[remTarget.id]
        ReminderTimePickerBottomSheet(
            peerName = chat.name,
            previewText = previewText,
            mediaLabel = mediaLabel,
            mediaThumbUrl = thumbUrl,
            existingReminder = existingRem,
            isDarkMode = isDarkMode,
            onSetReminder = { chosenMs ->
                onDismissSheet()
                viewModel?.setMessageReminder(
                    msg = remTarget,
                    chat = chat,
                    remindAtMs = chosenMs,
                    isLocked = isCurrentChatLocked,
                    isHidden = isCurrentChatHidden
                )
                onEnsureNotificationPermission()
            },
            onRemoveReminder = {
                onDismissSheet()
                if (existingRem != null) {
                    viewModel?.removeMessageReminder(existingRem, showToastMsg = true)
                }
            },
            onDismiss = onDismissSheet
        )
    }

    if (showReminderNotifDeniedDialog) {
        AlertDialog(
            onDismissRequest = onDismissNotifDeniedDialog,
            title = { Text("Enable notifications", fontWeight = FontWeight.Bold) },
            text = { Text("Your reminder was saved, but notifications are turned off. Allow notifications in Settings so MegaChat Go can alert you.") },
            confirmButton = {
                TextButton(onClick = {
                    onDismissNotifDeniedDialog()
                    runCatching {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }
                }) {
                    Text("Settings", color = DeepPurplePrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissNotifDeniedDialog) {
                    Text("Dismiss")
                }
            }
        )
    }
}
