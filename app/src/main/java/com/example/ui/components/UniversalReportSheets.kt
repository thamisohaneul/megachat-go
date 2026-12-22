package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DobAgeHelper
import com.example.data.ReportConstants
import com.example.data.UniversalReportSubmitResult
import com.example.data.WarningConstants
import com.example.network.OwnerInsightsApi
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement

private val StoryReportPurple = Color(0xFF7C3AED)
private val ReportDangerRed = Color(0xFFEF4444)

/**
 * Exact Story-sheet design used for Post, Comment, Profile, Live, and Live Comment reports.
 * Never fakes success: awaits real Supabase `reports` insert.
 */
@Composable
fun UniversalReportBottomSheet(
    headerLabel: String,
    questionText: String,
    reportType: String,
    reporterId: String,
    reportedUserId: String?,
    postId: String? = null,
    storyId: String? = null,
    waveId: String? = null,
    wavePostId: String? = null,
    commentId: String? = null,
    liveStreamId: String? = null,
    chatId: String? = null,
    evidence: JsonElement? = null,
    onDismiss: () -> Unit,
    onSubmitted: () -> Unit = onDismiss
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var selectedReason by remember { mutableStateOf<String?>(null) }
    var customText by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val isOtherSelected = selectedReason == "Other"
    val canSubmit = !isSubmitting && selectedReason != null && (!isOtherSelected || customText.trim().isNotBlank())

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.50f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { if (!isSubmitting) onDismiss() }
                )
                .imePadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("universal_report_sheet_$reportType")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                            .align(Alignment.CenterHorizontally)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = headerLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StoryReportPurple
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = questionText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    ReportConstants.STORY_POST_REASONS.forEach { reason ->
                        val isSelected = selectedReason == reason
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .selectable(
                                    selected = isSelected,
                                    onClick = {
                                        selectedReason = reason
                                        errorMsg = null
                                    },
                                    role = Role.RadioButton
                                )
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    selectedReason = reason
                                    errorMsg = null
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = StoryReportPurple)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = reason,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (isOtherSelected) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customText,
                            onValueChange = {
                                customText = it
                                errorMsg = null
                            },
                            placeholder = { Text("Write what you're reporting for...") },
                            minLines = 3,
                            maxLines = 5,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StoryReportPurple,
                                cursorColor = StoryReportPurple
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("universal_report_other_input")
                        )
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMsg.orEmpty(),
                            fontSize = 12.5.sp,
                            color = ReportDangerRed,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Cancel", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                val reasonToSend = selectedReason ?: return@Button
                                isSubmitting = true
                                errorMsg = null
                                scope.launch {
                                    val res: UniversalReportSubmitResult = OwnerInsightsApi.insertUniversalReport(
                                        reporterId = reporterId,
                                        reportedUserId = reportedUserId,
                                        reportType = reportType,
                                        reason = reasonToSend,
                                        details = if (isOtherSelected) customText.trim() else null,
                                        postId = postId,
                                        storyId = storyId,
                                        waveId = waveId,
                                        wavePostId = wavePostId,
                                        commentId = commentId,
                                        liveStreamId = liveStreamId,
                                        chatId = chatId,
                                        evidence = evidence
                                    )
                                    isSubmitting = false
                                    if (res.ok) {
                                        Toast.makeText(context, "Report sent. We'll review it.", Toast.LENGTH_SHORT).show()
                                        onSubmitted()
                                    } else if (res.isDuplicate) {
                                        Toast.makeText(context, "You already reported this.", Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    } else {
                                        errorMsg = res.error ?: "Could not send report. Please try again."
                                    }
                                }
                            },
                            enabled = canSubmit,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StoryReportPurple,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("universal_report_submit_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text("Submit Report", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Exact Wave-sheet design for reporting Wave Posts.
 */
@Composable
fun WavePostReportBottomSheet(
    reporterId: String,
    reportedUserId: String?,
    waveId: String,
    wavePostId: String,
    evidence: JsonElement?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDarkMode = LocalIsDarkTheme.current
    var selectedReasonIndex by remember { mutableIntStateOf(0) }
    var optionalDetailText by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.50f))
                .clickable(enabled = !isSubmitting) { onDismiss() }
                .imePadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.72f)
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Report Post",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = onDismiss, enabled = !isSubmitting) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Text(
                        text = "Why are you reporting this post? Your report is kept confidential.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReportConstants.WAVE_REASONS.forEachIndexed { idx, reason ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedReasonIndex = idx }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedReasonIndex == idx,
                                    onClick = { selectedReasonIndex = idx },
                                    colors = RadioButtonDefaults.colors(selectedColor = DeepPurplePrimary)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = reason,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = optionalDetailText,
                        onValueChange = { optionalDetailText = it },
                        placeholder = { Text("Describe details (optional)...", fontSize = 13.sp) },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!errorMsg.isNullOrBlank()) {
                        Text(text = errorMsg.orEmpty(), color = ReportDangerRed, fontSize = 12.sp)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isSubmitting,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Cancel", color = if (isDarkMode) Color.White else Color.Black)
                        }

                        Button(
                            onClick = {
                                val reason = ReportConstants.WAVE_REASONS.getOrElse(selectedReasonIndex) { "Other reasons" }
                                isSubmitting = true
                                errorMsg = null
                                scope.launch {
                                    val res = OwnerInsightsApi.insertUniversalReport(
                                        reporterId = reporterId,
                                        reportedUserId = reportedUserId,
                                        reportType = "wave_post",
                                        reason = reason,
                                        details = optionalDetailText.trim().ifBlank { null },
                                        waveId = waveId,
                                        wavePostId = wavePostId,
                                        evidence = evidence
                                    )
                                    isSubmitting = false
                                    if (res.ok) {
                                        Toast.makeText(context, "Report sent. We'll review it.", Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    } else if (res.isDuplicate) {
                                        Toast.makeText(context, "You already reported this.", Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    } else {
                                        errorMsg = res.error ?: "Could not send report. Please try again."
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = ReportDangerRed),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Text("Submit Report", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Owner-only warning bottom sheet.
 * Inserts ONLY into `user_warnings` (never inserts into `notifications`).
 */
@Composable
fun OwnerSendWarningSheet(
    ownerUserId: String,
    targetUserId: String,
    targetName: String,
    targetUsername: String,
    targetAvatarUrl: String?,
    targetDob: String?,
    targetIsVerified: Boolean,
    targetIsOwner: Boolean,
    contextType: String,
    contextLabel: String,
    contextId: String? = null,
    waveId: String? = null,
    waveName: String? = null,
    reportId: String? = null,
    onDismiss: () -> Unit,
    onWarningSent: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    var selectedReason by remember {
        mutableStateOf(
            if (contextType.equals("wave_admin", true) || contextType.equals("wave", true)) {
                "Wave not moderated"
            } else "Spam"
        )
    }
    var severity by remember { mutableStateOf("warning") } // "warning" | "final"
    var message by remember {
        mutableStateOf(
            WarningConstants.buildPrefilledMessage(
                contextType = contextType,
                waveName = waveName,
                reason = selectedReason
            )
        )
    }
    var isSending by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val cleanHandle = if (targetUsername.startsWith("@")) targetUsername else if (targetUsername.isNotBlank()) "@$targetUsername" else ""

    Dialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(enabled = !isSending) { onDismiss() }
                .imePadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("owner_send_warning_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (severity == "final") ReportDangerRed else DeepPurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Send Warning",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = onDismiss, enabled = !isSending) {
                            Icon(Icons.Filled.Close, contentDescription = "Close")
                        }
                    }

                    // Target identity card
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            MegaAvatar(
                                avatarResName = targetAvatarUrl.orEmpty(),
                                name = targetName,
                                size = 44.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                OwnerNameBadge(
                                    name = targetName.ifBlank { "User" },
                                    isVerified = targetIsVerified,
                                    isOwner = targetIsOwner,
                                    handle = cleanHandle,
                                    userId = targetUserId,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    badgeSize = 15.dp
                                )
                                if (cleanHandle.isNotBlank()) {
                                    Text(
                                        text = cleanHandle,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${DobAgeHelper.formatBirthdateWithAge(targetDob)} • $contextLabel",
                                    fontSize = 11.5.sp,
                                    color = if (isDark) Color(0xFFD8B4FE) else DeepPurplePrimary
                                )
                            }
                        }
                    }

                    Text(
                        text = "Reason",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        WarningConstants.REASON_CHIPS.forEach { chip ->
                            val selected = selectedReason == chip
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedReason = chip
                                    message = WarningConstants.buildPrefilledMessage(
                                        contextType = contextType,
                                        waveName = waveName,
                                        reason = chip
                                    )
                                },
                                label = { Text(chip, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepPurplePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text(
                        text = "Severity",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = severity == "warning",
                            onClick = { severity = "warning" },
                            label = { Text("Warning") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepPurplePrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            selected = severity == "final",
                            onClick = { severity = "final" },
                            label = { Text("Final warning") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ReportDangerRed,
                                selectedLabelColor = Color.White
                            )
                        )
                    }

                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Warning message") },
                        minLines = 3,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!errorMsg.isNullOrBlank()) {
                        Text(text = errorMsg.orEmpty(), color = ReportDangerRed, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            if (targetUserId == ownerUserId || targetIsOwner) {
                                errorMsg = "Cannot warn self or owner account."
                                return@Button
                            }
                            if (message.trim().isBlank()) return@Button
                            isSending = true
                            errorMsg = null
                            val isWaveWarning = !waveName.isNullOrBlank() && (
                                contextType.equals("wave_admin", ignoreCase = true) ||
                                    contextType.equals("wave", ignoreCase = true) ||
                                    contextType.equals("wave_post", ignoreCase = true)
                                )
                            val finalText = if (isWaveWarning) {
                                WarningConstants.buildWaveWarnMessage(
                                    waveName = waveName.orEmpty(),
                                    message = message.trim()
                                )
                            } else {
                                "$selectedReason: ${message.trim()}"
                            }
                            scope.launch {
                                val res = OwnerInsightsApi.insertOwnerWarning(
                                    targetUserId = targetUserId,
                                    ownerUserId = ownerUserId,
                                    warningText = finalText,
                                    severity = severity,
                                    reportId = reportId,
                                    contextType = contextType,
                                    contextId = contextId,
                                    waveId = waveId
                                )
                                isSending = false
                                res.fold(
                                    onSuccess = {
                                        Toast.makeText(
                                            context,
                                            "Warning sent to ${cleanHandle.ifBlank { targetName }}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        onWarningSent()
                                    },
                                    onFailure = { e ->
                                        errorMsg = e.message ?: "Failed to send warning"
                                    }
                                )
                            }
                        },
                        enabled = !isSending && message.trim().isNotBlank() && !targetIsOwner && targetUserId != ownerUserId,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("owner_send_warning_submit")
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Text("Send warning", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
