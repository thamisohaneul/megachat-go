package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DobAgeHelper
import com.example.data.OwnerCommentRow
import com.example.data.OwnerWaveRow
import com.example.data.UniversalReportRow
import com.example.data.WarningAppealRow
import com.example.data.WarningConstants
import com.example.data.str
import com.example.network.OwnerInsightsApi
import com.example.network.SupabaseClient
import com.example.network.SupabaseProfileRow
import androidx.compose.ui.platform.testTag
import com.example.security.ImpersonationReportRow
import com.example.security.ModerationConstants
import com.example.security.UserWarningRow
import com.example.ui.components.MegaAvatar
import com.example.ui.components.OwnerNameBadge
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

@Composable
internal fun OwnerWavesListView(
    profileCache: Map<String, SupabaseProfileRow>,
    sharedWaves: List<OwnerWaveRow> = emptyList(),
    onLoadProfiles: suspend (List<String>) -> Unit,
    onSelectWave: (OwnerWaveRow) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    var waves by remember(sharedWaves) { mutableStateOf(sharedWaves.distinctBy { it.wave_id }) }
    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(sharedWaves.isEmpty()) }
    var hasMore by remember { mutableStateOf(false) }

    fun load(reset: Boolean) {
        scope.launch {
            if (reset && waves.isEmpty()) loading = true
            val batch = OwnerInsightsApi.fetchOwnerWaves(500, if (reset) 0 else waves.size)
            waves = if (reset) batch.distinctBy { it.wave_id } else (waves + batch).distinctBy { it.wave_id }
            hasMore = batch.size >= 500
            onLoadProfiles(batch.mapNotNull { it.admin_id })
            loading = false
        }
    }
    LaunchedEffect(Unit) {
        if (sharedWaves.isEmpty()) {
            load(true)
        } else {
            onLoadProfiles(sharedWaves.mapNotNull { it.admin_id })
            loading = false
        }
    }

    val filtered = remember(waves, search) {
        val q = search.trim().lowercase()
        if (q.isBlank()) waves else waves.filter {
            it.wave_name.lowercase().contains(q) ||
                it.wave_category.orEmpty().lowercase().contains(q) ||
                it.admin_full_name.orEmpty().lowercase().contains(q) ||
                it.admin_username.orEmpty().lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        InsightsSubScreenTopBar(
            title = "All Waves",
            subtitle = "${filtered.size} active waves",
            onBack = onBack,
            onRefresh = { load(true) }
        )
        InsightsSearchField(query = search, placeholder = "Search wave, category, admin...", onQueryChange = { search = it })
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DeepPurplePrimary)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.wave_id }) { wave ->
                    val admin = wave.admin_id?.let { profileCache[it] }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectWave(wave) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                            MegaAvatar(
                                avatarResName = wave.wave_url.orEmpty(),
                                name = wave.wave_name,
                                size = 46.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                OwnerNameBadge(
                                    name = wave.wave_name,
                                    isVerified = wave.is_verified == true,
                                    isOwner = false,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    badgeSize = 15.dp
                                )
                                Text(
                                    text = "${wave.subscribers_count ?: 0} followers • ${wave.posts_count ?: 0} posts • ${wave.wave_category ?: "General"}",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Admin: ${admin?.bestName() ?: wave.admin_full_name ?: "Unknown"}",
                                    fontSize = 11.5.sp,
                                    color = DeepPurplePrimary
                                )
                                val isSuspended = wave.isEffectivelySuspended()
                                val hasPendingAppeal = wave.hasPendingAppeal()
                                if (isSuspended || hasPendingAppeal) {
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (isSuspended) {
                                            StatusPill("Suspended", InsightsRed)
                                        }
                                        if (hasPendingAppeal) {
                                            StatusPill("Appeal pending", InsightsAmber)
                                        }
                                    }
                                }
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (hasMore) {
                    item {
                        OutlinedButton(onClick = { load(false) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("Load more waves", color = DeepPurplePrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OwnerWaveMonitorView(
    wave: OwnerWaveRow,
    ownerUserId: String,
    ownerIsVerified: Boolean = false,
    profileCache: Map<String, SupabaseProfileRow>,
    onLoadProfiles: suspend (List<String>) -> Unit,
    onOpenProfile: (String) -> Unit,
    onWarnUser: (WarningTargetInfo) -> Unit,
    onWaveUpdated: (OwnerWaveRow) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentWave by remember(wave.wave_id) { mutableStateOf(wave) }
    var followerIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var waveReports by remember { mutableStateOf<List<UniversalReportRow>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var actionBusy by remember { mutableStateOf(false) }

    // Suspend dialog state
    var showSuspendDialog by remember { mutableStateOf(false) }
    var selectedDuration by remember { mutableStateOf(ModerationConstants.BAN_DURATION_OPTIONS[1]) } // 24 Hours default
    var suspendMessage by remember {
        mutableStateOf(
            WarningConstants.buildWaveSuspendMessage(
                waveName = wave.wave_name,
                durationLabel = ModerationConstants.BAN_DURATION_OPTIONS[1].first
            )
        )
    }
    var suspendMessageEdited by remember { mutableStateOf(false) }

    // Appeal reply dialog state
    var showRejectAppealDialog by remember { mutableStateOf(false) }
    var rejectReplyText by remember { mutableStateOf("Your appeal was reviewed, and the wave remains suspended as it violated our community standards.") }
    var approveReplyText by remember {
        mutableStateOf(WarningConstants.buildWaveAppealApprovedMessage(wave.wave_name))
    }
    var showApproveAppealDialog by remember { mutableStateOf(false) }

    LaunchedEffect(wave.wave_id) {
        scope.launch {
            loading = true
            OwnerInsightsApi.fetchSingleOwnerWave(wave.wave_id)?.let { fresh ->
                currentWave = fresh
                onWaveUpdated(fresh)
            }
            currentWave.admin_id?.let { onLoadProfiles(listOf(it)) }
            followerIds = OwnerInsightsApi.fetchWaveFollowerIds(currentWave.wave_id, 100)
            onLoadProfiles(followerIds)
            waveReports = OwnerInsightsApi.fetchAllUniversalReports(100, 0)
                .filter { it.wave_id == currentWave.wave_id }
            loading = false
        }
    }

    val admin = currentWave.admin_id?.let { profileCache[it] }
    val isSuspended = currentWave.isEffectivelySuspended()
    val hasPendingAppeal = currentWave.hasPendingAppeal()

    if (showSuspendDialog && ownerIsVerified) {
        AlertDialog(
            onDismissRequest = { if (!actionBusy) showSuspendDialog = false },
            title = { Text("Suspend ${currentWave.wave_name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select suspension duration:", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ModerationConstants.BAN_DURATION_OPTIONS.forEach { option ->
                            val isSel = selectedDuration.second == option.second
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    selectedDuration = option
                                    if (!suspendMessageEdited) {
                                        suspendMessage = WarningConstants.buildWaveSuspendMessage(
                                            waveName = currentWave.wave_name,
                                            durationLabel = option.first
                                        )
                                    }
                                },
                                label = { Text(option.first, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = DeepPurplePrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("suspend_duration_${option.second}")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = suspendMessage,
                        onValueChange = {
                            suspendMessage = it
                            suspendMessageEdited = true
                        },
                        label = { Text("Suspension message") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suspend_wave_message_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !actionBusy && suspendMessage.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = InsightsRed),
                    modifier = Modifier.testTag("confirm_suspend_wave_button"),
                    onClick = {
                        scope.launch {
                            actionBusy = true
                            val finalMsg = suspendMessage.trim()
                            OwnerInsightsApi.suspendWave(
                                waveId = currentWave.wave_id,
                                ownerId = ownerUserId,
                                durationCode = selectedDuration.second,
                                message = finalMsg
                            ).fold(
                                onSuccess = { updated ->
                                    currentWave = updated
                                    onWaveUpdated(updated)
                                    val adminId = updated.admin_id ?: currentWave.admin_id
                                    if (!adminId.isNullOrBlank() && adminId != ownerUserId) {
                                        val wn = updated.wave_name.ifBlank { currentWave.wave_name }
                                        val warningBody = when {
                                            finalMsg.contains(wn, ignoreCase = true) &&
                                                finalMsg.contains(selectedDuration.first, ignoreCase = true) -> finalMsg
                                            finalMsg.contains(wn, ignoreCase = true) ->
                                                "$finalMsg (Duration: ${selectedDuration.first})"
                                            else -> WarningConstants.buildWaveSuspendMessage(
                                                waveName = wn,
                                                durationLabel = selectedDuration.first
                                            )
                                        }
                                        OwnerInsightsApi.insertOwnerWarning(
                                            targetUserId = adminId,
                                            ownerUserId = ownerUserId,
                                            warningText = warningBody,
                                            severity = "final",
                                            contextType = "wave_admin",
                                            contextId = updated.wave_id,
                                            waveId = updated.wave_id
                                        )
                                    }
                                    showSuspendDialog = false
                                    Toast.makeText(context, "Wave suspended (${selectedDuration.first})", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = { err ->
                                    Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to suspend wave"), Toast.LENGTH_LONG).show()
                                }
                            )
                            actionBusy = false
                        }
                    }
                ) {
                    Text(if (actionBusy) "Suspending..." else "Suspend wave", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(enabled = !actionBusy, onClick = { showSuspendDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showApproveAppealDialog && ownerIsVerified) {
        AlertDialog(
            onDismissRequest = { if (!actionBusy) showApproveAppealDialog = false },
            title = { Text("Unsuspend / Approve appeal", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = approveReplyText,
                    onValueChange = { approveReplyText = it },
                    label = { Text("Message to admin") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("approve_appeal_reply_input")
                )
            },
            confirmButton = {
                Button(
                    enabled = !actionBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = InsightsGreen),
                    modifier = Modifier.testTag("confirm_approve_appeal_button"),
                    onClick = {
                        scope.launch {
                            actionBusy = true
                            val wn = currentWave.wave_name
                            val reply = WarningConstants.buildWaveAppealApprovedMessage(
                                waveName = wn,
                                extraReply = approveReplyText.trim()
                            )
                            OwnerInsightsApi.unsuspendWave(
                                waveId = currentWave.wave_id,
                                setAppealApproved = true,
                                replyMessage = reply
                            ).fold(
                                onSuccess = { updated ->
                                    currentWave = updated
                                    onWaveUpdated(updated)
                                    val adminId = updated.admin_id ?: currentWave.admin_id
                                    if (!adminId.isNullOrBlank() && adminId != ownerUserId) {
                                        val finalReply = WarningConstants.buildWaveAppealApprovedMessage(
                                            waveName = updated.wave_name.ifBlank { wn },
                                            extraReply = approveReplyText.trim()
                                        )
                                        OwnerInsightsApi.insertOwnerWarning(
                                            targetUserId = adminId,
                                            ownerUserId = ownerUserId,
                                            warningText = finalReply,
                                            severity = "warning",
                                            contextType = "wave_admin",
                                            contextId = updated.wave_id,
                                            waveId = updated.wave_id
                                        )
                                    }
                                    showApproveAppealDialog = false
                                    Toast.makeText(context, "Wave unsuspended & appeal approved", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = { err ->
                                    Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to approve appeal"), Toast.LENGTH_LONG).show()
                                }
                            )
                            actionBusy = false
                        }
                    }
                ) {
                    Text(if (actionBusy) "Saving..." else "Approve & Unsuspend", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(enabled = !actionBusy, onClick = { showApproveAppealDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showRejectAppealDialog && ownerIsVerified) {
        AlertDialog(
            onDismissRequest = { if (!actionBusy) showRejectAppealDialog = false },
            title = { Text("Reject appeal", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = rejectReplyText,
                    onValueChange = { rejectReplyText = it },
                    label = { Text("Reply message to admin") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("reject_appeal_reply_input")
                )
            },
            confirmButton = {
                Button(
                    enabled = !actionBusy && rejectReplyText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = InsightsRed),
                    modifier = Modifier.testTag("confirm_reject_appeal_button"),
                    onClick = {
                        scope.launch {
                            actionBusy = true
                            val wn = currentWave.wave_name
                            val reply = WarningConstants.buildWaveAppealRejectedMessage(
                                waveName = wn,
                                reply = rejectReplyText.trim()
                            )
                            OwnerInsightsApi.rejectWaveAppeal(
                                waveId = currentWave.wave_id,
                                replyMessage = reply
                            ).fold(
                                onSuccess = { updated ->
                                    currentWave = updated
                                    onWaveUpdated(updated)
                                    val adminId = updated.admin_id ?: currentWave.admin_id
                                    if (!adminId.isNullOrBlank() && adminId != ownerUserId) {
                                        OwnerInsightsApi.insertOwnerWarning(
                                            targetUserId = adminId,
                                            ownerUserId = ownerUserId,
                                            warningText = WarningConstants.buildWaveAppealRejectedMessage(
                                                waveName = updated.wave_name.ifBlank { wn },
                                                reply = rejectReplyText.trim()
                                            ),
                                            severity = "final",
                                            contextType = "wave_admin",
                                            contextId = updated.wave_id,
                                            waveId = updated.wave_id
                                        )
                                    }
                                    showRejectAppealDialog = false
                                    Toast.makeText(context, "Appeal rejected", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = { err ->
                                    Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to reject appeal"), Toast.LENGTH_LONG).show()
                                }
                            )
                            actionBusy = false
                        }
                    }
                ) {
                    Text(if (actionBusy) "Saving..." else "Reject appeal", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(enabled = !actionBusy, onClick = { showRejectAppealDialog = false }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        InsightsSubScreenTopBar(
            title = currentWave.wave_name,
            subtitle = "Wave Monitor • ${currentWave.subscribers_count ?: 0} followers",
            onBack = onBack
        )
        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Wave Admin", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DeepPurplePrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (isSuspended) StatusPill("Suspended", InsightsRed)
                                if (hasPendingAppeal) StatusPill("Appeal pending", InsightsAmber)
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { admin?.id?.let(onOpenProfile) }
                        ) {
                            MegaAvatar(
                                avatarResName = admin?.avatar_url.orEmpty(),
                                name = admin?.bestName() ?: currentWave.admin_full_name ?: "Admin",
                                size = 46.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                OwnerNameBadge(
                                    name = admin?.bestName() ?: currentWave.admin_full_name ?: "Admin",
                                    isVerified = admin?.isEffectivelyVerified() == true,
                                    isOwner = admin?.is_owner == true,
                                    handle = admin?.bestHandle() ?: currentWave.admin_username,
                                    userId = admin?.id,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    badgeSize = 15.dp
                                )
                                Text(
                                    text = DobAgeHelper.formatBirthdateWithAge(admin?.dob),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (currentWave.admin_id != null && currentWave.admin_id != ownerUserId && admin?.is_owner != true) {
                                Button(
                                    onClick = {
                                        onWarnUser(
                                            WarningTargetInfo(
                                                userId = currentWave.admin_id!!,
                                                name = admin?.bestName() ?: currentWave.admin_full_name ?: "Admin",
                                                username = admin?.bestHandle() ?: currentWave.admin_username.orEmpty(),
                                                avatarUrl = admin?.avatar_url,
                                                dob = admin?.dob,
                                                isVerified = admin?.isEffectivelyVerified() == true,
                                                isOwner = admin?.is_owner == true,
                                                contextType = "wave_admin",
                                                contextLabel = "Wave admin (${currentWave.wave_name})",
                                                contextId = currentWave.wave_id,
                                                waveId = currentWave.wave_id,
                                                waveName = currentWave.wave_name
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = InsightsAmber),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Warn admin", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (!currentWave.wave_info.isNullOrBlank()) {
                            Text(currentWave.wave_info!!, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "${currentWave.posts_count ?: 0} posts • ${waveReports.size} reports • Created ${DobAgeHelper.formatTimestamp(currentWave.created_at)}",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (ownerIsVerified) {
                            Spacer(modifier = Modifier.height(4.dp))
                            if (!isSuspended) {
                                Button(
                                    onClick = {
                                        selectedDuration = ModerationConstants.BAN_DURATION_OPTIONS[1]
                                        suspendMessage = WarningConstants.buildWaveSuspendMessage(
                                            waveName = currentWave.wave_name,
                                            durationLabel = selectedDuration.first
                                        )
                                        suspendMessageEdited = false
                                        showSuspendDialog = true
                                    },
                                    enabled = !actionBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = InsightsRed),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("suspend_wave_button")
                                ) {
                                    Text("Suspend wave", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            actionBusy = true
                                            val wn = currentWave.wave_name
                                            val msgText = if (hasPendingAppeal) {
                                                WarningConstants.buildWaveAppealApprovedMessage(wn)
                                            } else {
                                                WarningConstants.buildWaveUnsuspendMessage(wn)
                                            }
                                            OwnerInsightsApi.unsuspendWave(
                                                waveId = currentWave.wave_id,
                                                setAppealApproved = hasPendingAppeal,
                                                replyMessage = msgText
                                            ).fold(
                                                onSuccess = { updated ->
                                                    currentWave = updated
                                                    onWaveUpdated(updated)
                                                    val adminId = updated.admin_id ?: currentWave.admin_id
                                                    if (!adminId.isNullOrBlank() && adminId != ownerUserId) {
                                                        val updatedName = updated.wave_name.ifBlank { wn }
                                                        val finalText = if (hasPendingAppeal) {
                                                            WarningConstants.buildWaveAppealApprovedMessage(updatedName)
                                                        } else {
                                                            WarningConstants.buildWaveUnsuspendMessage(updatedName)
                                                        }
                                                        OwnerInsightsApi.insertOwnerWarning(
                                                            targetUserId = adminId,
                                                            ownerUserId = ownerUserId,
                                                            warningText = finalText,
                                                            severity = "warning",
                                                            contextType = "wave_admin",
                                                            contextId = updated.wave_id,
                                                            waveId = updated.wave_id
                                                        )
                                                    }
                                                    Toast.makeText(context, "Wave unsuspended", Toast.LENGTH_SHORT).show()
                                                },
                                                onFailure = { err ->
                                                    Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to unsuspend"), Toast.LENGTH_LONG).show()
                                                }
                                            )
                                            actionBusy = false
                                        }
                                    },
                                    enabled = !actionBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, InsightsGreen),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("unsuspend_wave_button")
                                ) {
                                    Text("Unsuspend", color = InsightsGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (isSuspended) {
                item {
                    Surface(
                        color = InsightsRed.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, InsightsRed.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${currentWave.wave_name} — Suspended", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InsightsRed)
                            Text(
                                text = currentWave.suspension_message?.takeIf { it.isNotBlank() }
                                    ?: "${currentWave.wave_name} has been suspended as it violated our community standards.",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Suspended until: ${currentWave.formatSuspendedUntil()}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!currentWave.appeal_message.isNullOrBlank()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hasPendingAppeal) InsightsAmber.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Admin Appeal • ${currentWave.wave_name}", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = DeepPurplePrimary, modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(8.dp))
                                val appealStatus = currentWave.appeal_status?.lowercase().orEmpty()
                                val statusColor = when (appealStatus) {
                                    "pending" -> InsightsAmber
                                    "approved" -> InsightsGreen
                                    "rejected" -> InsightsRed
                                    else -> DeepPurplePrimary
                                }
                                StatusPill(appealStatus.replaceFirstChar { it.uppercase() }.ifBlank { "Submitted" }, statusColor)
                            }
                            Text(
                                text = "Wave: ${currentWave.wave_name}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary
                            )
                            Text(
                                text = "From: ${admin?.bestName() ?: currentWave.admin_full_name ?: "Admin"} ${admin?.bestHandle() ?: currentWave.admin_username?.let { "@${it.removePrefix("@")}" }.orEmpty()}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Submitted: ${DobAgeHelper.formatTimestamp(currentWave.appeal_at)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = currentWave.appeal_message.orEmpty(),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!currentWave.appeal_reply.isNullOrBlank()) {
                                Text(
                                    text = "MegaChat Go reply: ${currentWave.appeal_reply}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (ownerIsVerified && hasPendingAppeal) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            approveReplyText = WarningConstants.buildWaveAppealApprovedMessage(currentWave.wave_name)
                                            showApproveAppealDialog = true
                                        },
                                        enabled = !actionBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = InsightsGreen),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("approve_appeal_button")
                                    ) {
                                        Text("Unsuspend / Approve appeal", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            showRejectAppealDialog = true
                                        },
                                        enabled = !actionBusy,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, InsightsRed),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("reject_appeal_button")
                                    ) {
                                        Text("Reject appeal", color = InsightsRed, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (waveReports.isNotEmpty()) {
                item {
                    Text("Wave Reports (${waveReports.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InsightsRed)
                }
                items(waveReports, key = { it.id }) { rep ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, InsightsRed.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${rep.report_type.uppercase()} • ${rep.reason}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            if (!rep.details.isNullOrBlank()) {
                                Text(rep.details, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${rep.status} • ${DobAgeHelper.formatTimestamp(rep.created_at)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Followers & Birthdates (${followerIds.size})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (loading) {
                item { CircularProgressIndicator(color = DeepPurplePrimary) }
            } else {
                items(followerIds, key = { it }) { fid ->
                    val fp = profileCache[fid]
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenProfile(fid) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                            MegaAvatar(avatarResName = fp?.avatar_url.orEmpty(), name = fp?.bestName() ?: "Follower", size = 38.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                OwnerNameBadge(
                                    name = fp?.bestName() ?: "Follower",
                                    isVerified = fp?.isEffectivelyVerified() == true,
                                    isOwner = fp?.is_owner == true,
                                    handle = fp?.bestHandle(),
                                    userId = fid,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    badgeSize = 14.dp
                                )
                                Text(
                                    text = DobAgeHelper.formatBirthdateWithAge(fp?.dob),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OwnerCommentsMonitorView(
    ownerUserId: String,
    profileCache: Map<String, SupabaseProfileRow>,
    onLoadProfiles: suspend (List<String>) -> Unit,
    onOpenProfile: (String) -> Unit,
    onWarnUser: (WarningTargetInfo) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    var filter by remember { mutableStateOf("all") }
    var comments by remember { mutableStateOf<List<OwnerCommentRow>>(emptyList()) }
    var reportedCommentIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var wavesById by remember { mutableStateOf<Map<String, OwnerWaveRow>>(emptyMap()) }
    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var hasMore by remember { mutableStateOf(false) }

    fun load(reset: Boolean) {
        scope.launch {
            if (reset) loading = true
            val batch = OwnerInsightsApi.fetchOwnerComments(100, if (reset) 0 else comments.size)
            comments = if (reset) batch else (comments + batch).distinctBy { it.id }
            hasMore = batch.size >= 100
            if (reset) {
                reportedCommentIds = OwnerInsightsApi.fetchAllUniversalReports(100, 0, "comment")
                    .mapNotNull { it.comment_id }
                    .toSet()
                wavesById = OwnerInsightsApi.fetchOwnerWaves(100, 0).associateBy { it.wave_id }
            }
            val uids = batch.mapNotNull { it.user_id } + wavesById.values.mapNotNull { it.admin_id }
            onLoadProfiles(uids)
            loading = false
        }
    }
    LaunchedEffect(Unit) { load(true) }

    val filtered = remember(comments, filter, reportedCommentIds, search, profileCache) {
        val q = search.trim().lowercase()
        comments.filter { c ->
            val tabOk = when (filter) {
                "posts" -> c.wave_id.isNullOrBlank()
                "waves" -> !c.wave_id.isNullOrBlank()
                "reported" -> c.id in reportedCommentIds
                else -> true
            }
            val qOk = q.isBlank() || c.content.lowercase().contains(q) ||
                profileCache[c.user_id.orEmpty()]?.bestName().orEmpty().lowercase().contains(q)
            tabOk && qOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        InsightsSubScreenTopBar(
            title = "Comments Monitor",
            subtitle = "${filtered.size} comments",
            onBack = onBack,
            onRefresh = { load(true) }
        )
        InsightsSearchField(query = search, placeholder = "Search comment text or author...", onQueryChange = { search = it })
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("all" to "All", "posts" to "Posts", "waves" to "Waves", "reported" to "Reported").forEach { (k, label) ->
                FilterChip(
                    selected = filter == k,
                    onClick = { filter = k },
                    label = { Text(label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DeepPurplePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DeepPurplePrimary)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { c ->
                    val author = c.user_id?.let { profileCache[it] }
                    val wave = c.wave_id?.let { wavesById[it] }
                    val waveAdmin = wave?.admin_id?.let { profileCache[it] }
                    val isReported = c.id in reportedCommentIds
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isReported) InsightsRed.copy(0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MegaAvatar(
                                    avatarResName = author?.avatar_url.orEmpty(),
                                    name = author?.bestName() ?: "User",
                                    size = 36.dp,
                                    modifier = Modifier.clickable { c.user_id?.let(onOpenProfile) }
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    OwnerNameBadge(
                                        name = author?.bestName() ?: "User",
                                        isVerified = author?.isEffectivelyVerified() == true,
                                        isOwner = author?.is_owner == true,
                                        handle = author?.bestHandle(),
                                        userId = c.user_id,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        badgeSize = 14.dp
                                    )
                                    Text(
                                        text = "${DobAgeHelper.formatTimestamp(c.created_at)}" + (wave?.let { " • Wave: ${it.wave_name}" }.orEmpty()),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isReported) StatusPill("Reported", InsightsRed)
                            }
                            Text(c.content.ifBlank { "(Media comment)" }, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            if (wave != null && wave.admin_id != null) {
                                Text(
                                    text = "Wave admin: ${waveAdmin?.bestName() ?: wave.admin_full_name ?: "Admin"}",
                                    fontSize = 11.5.sp,
                                    color = DeepPurplePrimary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (c.user_id != null && c.user_id != ownerUserId && author?.is_owner != true) {
                                    OutlinedButton(
                                        onClick = {
                                            onWarnUser(
                                                WarningTargetInfo(
                                                    userId = c.user_id,
                                                    name = author?.bestName() ?: "User",
                                                    username = author?.bestHandle().orEmpty(),
                                                    avatarUrl = author?.avatar_url,
                                                    dob = author?.dob,
                                                    isVerified = author?.isEffectivelyVerified() == true,
                                                    isOwner = author?.is_owner == true,
                                                    contextType = "comment",
                                                    contextLabel = "Comment",
                                                    contextId = c.id,
                                                    waveId = c.wave_id,
                                                    waveName = wave?.wave_name
                                                )
                                            )
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Warn author", fontSize = 12.sp, color = InsightsAmber)
                                    }
                                }
                                if (wave?.admin_id != null && wave.admin_id != ownerUserId && waveAdmin?.is_owner != true) {
                                    OutlinedButton(
                                        onClick = {
                                            onWarnUser(
                                                WarningTargetInfo(
                                                    userId = wave.admin_id,
                                                    name = waveAdmin?.bestName() ?: wave.admin_full_name ?: "Admin",
                                                    username = waveAdmin?.bestHandle() ?: wave.admin_username.orEmpty(),
                                                    avatarUrl = waveAdmin?.avatar_url,
                                                    dob = waveAdmin?.dob,
                                                    isVerified = waveAdmin?.isEffectivelyVerified() == true,
                                                    isOwner = waveAdmin?.is_owner == true,
                                                    contextType = "wave_admin",
                                                    contextLabel = "Wave admin (${wave.wave_name})",
                                                    contextId = c.id,
                                                    waveId = wave.wave_id,
                                                    waveName = wave.wave_name
                                                )
                                            )
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Warn admin", fontSize = 12.sp, color = DeepPurplePrimary)
                                    }
                                }
                            }
                        }
                    }
                }
                if (hasMore) {
                    item {
                        OutlinedButton(onClick = { load(false) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("Load more comments", color = DeepPurplePrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OwnerReportsCombinedView(
    ownerUserId: String,
    profileCache: Map<String, SupabaseProfileRow>,
    initialFilter: String = "all",
    sharedUniversalReports: List<UniversalReportRow> = emptyList(),
    sharedImpersonationReports: List<ImpersonationReportRow> = emptyList(),
    onLoadProfiles: suspend (List<String>) -> Unit,
    onOpenProfile: (String) -> Unit,
    onWarnUser: (WarningTargetInfo) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var filter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var universalReports by remember(sharedUniversalReports) {
        mutableStateOf(sharedUniversalReports.distinctBy { it.id })
    }
    var impersonationReports by remember(sharedImpersonationReports) {
        mutableStateOf(sharedImpersonationReports.distinctBy { it.id })
    }
    var loading by remember {
        mutableStateOf(sharedUniversalReports.isEmpty() && sharedImpersonationReports.isEmpty())
    }

    fun load() {
        scope.launch {
            loading = true
            universalReports = OwnerInsightsApi.fetchAllUniversalReports(500, 0).distinctBy { it.id }
            impersonationReports = SupabaseClient.fetchOwnerImpersonationReports().distinctBy { it.id }
            val uids = buildList {
                universalReports.forEach {
                    it.reporter_id?.let(::add)
                    it.reported_user_id?.let(::add)
                }
                impersonationReports.forEach {
                    it.reporter_id?.let(::add)
                    it.reported_id?.let(::add)
                }
            }
            onLoadProfiles(uids)
            loading = false
        }
    }
    LaunchedEffect(Unit) {
        if (sharedUniversalReports.isEmpty() && sharedImpersonationReports.isEmpty()) {
            load()
        } else {
            val uids = buildList {
                sharedUniversalReports.forEach {
                    it.reporter_id?.let(::add)
                    it.reported_user_id?.let(::add)
                }
                sharedImpersonationReports.forEach {
                    it.reporter_id?.let(::add)
                    it.reported_id?.let(::add)
                }
            }
            onLoadProfiles(uids)
            loading = false
        }
    }

    val filteredUniversal = remember(universalReports, filter) {
        when (filter) {
            "all" -> universalReports
            "pending" -> universalReports.filter { it.status.isNullOrBlank() || it.status.equals("pending", true) }
            "impersonation" -> emptyList()
            else -> universalReports.filter { it.report_type.equals(filter, true) }
        }
    }
    val filteredImpersonation = remember(impersonationReports, filter) {
        when (filter) {
            "all", "impersonation" -> impersonationReports
            "pending" -> impersonationReports.filter { it.status.isNullOrBlank() || it.status.equals("pending", true) }
            else -> emptyList()
        }
    }
    val showImpersonation = filter == "all" || filter == "pending" || filter == "impersonation"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        InsightsSubScreenTopBar(
            title = if (filter == "pending") "Pending Reports" else "All Reports",
            subtitle = "${filteredUniversal.size + filteredImpersonation.size} reports",
            onBack = onBack,
            onRefresh = { load() }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("all", "pending", "chat", "story", "post", "wave", "wave_post", "comment", "profile", "live", "impersonation").forEach { key ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = key },
                    label = { Text(key.replace('_', ' ').replaceFirstChar { it.uppercase() }, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DeepPurplePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DeepPurplePrimary)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filteredUniversal, key = { "u_${it.id}" }) { rep ->
                    val reporter = rep.reporter_id?.let { profileCache[it] }
                    val reported = rep.reported_user_id?.let { profileCache[it] }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(rep.report_type.uppercase(), DeepPurplePrimary)
                                StatusPill(
                                    rep.status.replaceFirstChar { it.uppercase() },
                                    when (rep.status.lowercase()) {
                                        "pending" -> InsightsRed
                                        "resolved" -> InsightsGreen
                                        "reviewed" -> DeepPurplePrimary
                                        else -> Color.Gray
                                    }
                                )
                            }
                            Text(rep.reason, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            if (!rep.details.isNullOrBlank()) {
                                Text(rep.details, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "By ${reporter?.bestName() ?: "User"} → Against ${reported?.bestName() ?: "Unknown"} • ${DobAgeHelper.formatTimestamp(rep.created_at)}",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            // Evidence viewer
                            rep.evidence?.let { ev ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("Evidence snapshot", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DeepPurplePrimary)
                                        when (ev) {
                                            is JsonObject -> {
                                                ev.forEach { (k, v) ->
                                                    if (v is JsonArray) {
                                                        Text("$k:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                                        v.take(5).forEach { msg ->
                                                            if (msg is JsonObject) {
                                                                Text(
                                                                    "• ${msg.str("sender_name")}: ${msg.str("text")}",
                                                                    fontSize = 11.sp,
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                            }
                                                        }
                                                    } else {
                                                        Text(
                                                            "${k.replace('_', ' ')}: ${v.toString().trim('"')}",
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                            else -> Text(ev.toString(), fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (rep.reported_user_id != null && rep.reported_user_id != ownerUserId && reported?.is_owner != true) {
                                    Button(
                                        onClick = {
                                            onWarnUser(
                                                WarningTargetInfo(
                                                    userId = rep.reported_user_id,
                                                    name = reported?.bestName() ?: "User",
                                                    username = reported?.bestHandle().orEmpty(),
                                                    avatarUrl = reported?.avatar_url,
                                                    dob = reported?.dob,
                                                    isVerified = reported?.isEffectivelyVerified() == true,
                                                    isOwner = reported?.is_owner == true,
                                                    contextType = rep.report_type,
                                                    contextLabel = "Reported ${rep.report_type}",
                                                    contextId = rep.post_id ?: rep.story_id ?: rep.comment_id ?: rep.wave_post_id ?: rep.wave_id,
                                                    waveId = rep.wave_id,
                                                    reportId = rep.id
                                                )
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = InsightsAmber),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Warn", color = Color.White, fontSize = 12.sp)
                                    }
                                }
                                listOf("reviewed" to "Reviewed", "resolved" to "Resolve", "dismissed" to "Dismiss").forEach { (st, lbl) ->
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val ok = OwnerInsightsApi.updateUniversalReportStatus(rep.id, st, ownerUserId)
                                                if (ok) {
                                                    Toast.makeText(context, "Marked $lbl", Toast.LENGTH_SHORT).show()
                                                    load()
                                                } else {
                                                    Toast.makeText(context, "Update failed", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(lbl, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                if (showImpersonation) {
                    items(filteredImpersonation, key = { "imp_${it.id}" }) { imp ->
                        val reported = imp.reported_id?.let { profileCache[it] }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, InsightsAmber.copy(0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { imp.reported_id?.let(onOpenProfile) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    StatusPill("IMPERSONATION", InsightsAmber)
                                    StatusPill(imp.status.replaceFirstChar { it.uppercase() }, Color.Gray)
                                }
                                Text(imp.reason, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "Account: ${reported?.bestName() ?: imp.triedName().ifBlank { "Unknown" }} • ${DobAgeHelper.formatTimestamp(imp.created_at)}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OwnerWarningsAndAppealsView(
    ownerUserId: String,
    profileCache: Map<String, SupabaseProfileRow>,
    initialTab: String = "appeals_pending",
    sharedWarnings: List<UserWarningRow> = emptyList(),
    sharedAppeals: List<WarningAppealRow> = emptyList(),
    sharedWaves: List<OwnerWaveRow> = emptyList(),
    onOpenWave: ((OwnerWaveRow) -> Unit)? = null,
    onLoadProfiles: suspend (List<String>) -> Unit,
    onOpenProfile: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember(initialTab) { mutableStateOf(initialTab) }
    var warnings by remember(sharedWarnings) { mutableStateOf(sharedWarnings.distinctBy { it.id }) }
    var appeals by remember(sharedAppeals) { mutableStateOf(sharedAppeals.distinctBy { it.id }) }
    var allWaves by remember(sharedWaves) { mutableStateOf(sharedWaves.distinctBy { it.wave_id }) }
    var wavesById by remember { mutableStateOf<Map<String, OwnerWaveRow>>(emptyMap()) }
    var replyDrafts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loading by remember { mutableStateOf(sharedWarnings.isEmpty() && sharedAppeals.isEmpty()) }

    fun load() {
        scope.launch {
            loading = true
            warnings = OwnerInsightsApi.fetchAllUserWarnings(500, 0).distinctBy { it.id }
            appeals = OwnerInsightsApi.fetchAllWarningAppeals(500, 0).distinctBy { it.id }
            allWaves = OwnerInsightsApi.fetchOwnerWaves(500, 0).distinctBy { it.wave_id }
            val wIds = warnings.mapNotNull { it.wave_id?.takeIf { id -> id.isNotBlank() } }.distinct()
            wavesById = if (wIds.isNotEmpty()) OwnerInsightsApi.fetchWavesByIds(wIds) else emptyMap()
            onLoadProfiles((warnings.map { it.user_id } + appeals.map { it.user_id }).distinct())
            loading = false
        }
    }
    LaunchedEffect(Unit) {
        if (sharedWarnings.isEmpty() && sharedAppeals.isEmpty()) {
            load()
        } else {
            val wIds = sharedWarnings.mapNotNull { it.wave_id?.takeIf { id -> id.isNotBlank() } }.distinct()
            wavesById = if (wIds.isNotEmpty()) OwnerInsightsApi.fetchWavesByIds(wIds) else emptyMap()
            onLoadProfiles((sharedWarnings.map { it.user_id } + sharedAppeals.map { it.user_id }).distinct())
            loading = false
        }
    }

    val filteredWarnings = remember(warnings, tab) {
        when (tab) {
            "unread" -> warnings.filter { !it.is_read }
            "final" -> warnings.filter { it.severity.equals("final", true) }
            else -> warnings
        }
    }
    val filteredAppeals = remember(appeals, tab) {
        if (tab == "appeals_pending") appeals.filter { it.status.equals("pending", true) } else appeals
    }
    val filteredWaveAppeals = remember(allWaves, tab) {
        when (tab) {
            "appeals_pending" -> allWaves.filter { it.appeal_status.equals("pending", true) }
            "appeals_all" -> allWaves.filter { !it.appeal_status.isNullOrBlank() }
            else -> emptyList()
        }
    }
    val totalPendingCount = appeals.count { it.status.equals("pending", true) } +
        allWaves.count { it.appeal_status.equals("pending", true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        InsightsSubScreenTopBar(
            title = "Warnings & Appeals",
            subtitle = "$totalPendingCount pending appeals",
            onBack = onBack,
            onRefresh = { load() }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "appeals_pending" to "Pending appeals",
                "appeals_all" to "All appeals",
                "all" to "All warnings",
                "unread" to "Unread",
                "final" to "Final"
            ).forEach { (k, label) ->
                FilterChip(
                    selected = tab == k,
                    onClick = { tab = k },
                    label = { Text(label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DeepPurplePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DeepPurplePrimary)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (tab == "appeals_pending" || tab == "appeals_all") {
                    if (filteredAppeals.isEmpty() && filteredWaveAppeals.isEmpty()) {
                        item {
                            Text("No appeals in this view.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                        }
                    }
                    items(filteredWaveAppeals, key = { "wave_appeal_${it.wave_id}" }) { w ->
                        val adminName = w.admin_full_name?.takeIf { it.isNotBlank() }
                            ?: w.admin_username?.takeIf { it.isNotBlank() }
                            ?: w.admin_id?.let { profileCache[it]?.bestName() }
                            ?: "Wave Admin"
                        val adminHandle = w.admin_username?.takeIf { it.isNotBlank() }?.let { "@${it.trimStart('@')}" }
                            ?: w.admin_id?.let { profileCache[it]?.bestHandle() }.orEmpty()
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, InsightsAmber.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenWave?.invoke(w) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusPill("WAVE APPEAL", DeepPurplePrimary)
                                    StatusPill(
                                        (w.appeal_status ?: "pending").replaceFirstChar { it.uppercase() },
                                        when (w.appeal_status?.lowercase()) {
                                            "accepted" -> InsightsGreen
                                            "rejected" -> InsightsRed
                                            else -> InsightsAmber
                                        }
                                    )
                                }
                                Text(w.wave_name.ifBlank { "Suspended Wave" }, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "Admin: $adminName ${if (adminHandle.isNotBlank()) "($adminHandle)" else ""}".trim(),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!w.appeal_message.isNullOrBlank()) {
                                    Text(w.appeal_message, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                }
                                if (!w.appeal_at.isNullOrBlank()) {
                                    Text(DobAgeHelper.formatTimestamp(w.appeal_at), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    items(filteredAppeals, key = { it.id }) { ap ->
                        val u = profileCache[ap.user_id]
                        val linkedWarning = warnings.firstOrNull { it.id == ap.warning_id }
                        val draft = replyDrafts[ap.id] ?: ap.owner_reply.orEmpty()
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { onOpenProfile(ap.user_id) }
                                ) {
                                    MegaAvatar(avatarResName = u?.avatar_url.orEmpty(), name = u?.bestName() ?: "User", size = 40.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        OwnerNameBadge(
                                            name = u?.bestName() ?: "User",
                                            isVerified = u?.isEffectivelyVerified() == true,
                                            isOwner = u?.is_owner == true,
                                            handle = u?.bestHandle(),
                                            userId = ap.user_id,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            badgeSize = 14.dp
                                        )
                                        Text(DobAgeHelper.formatTimestamp(ap.created_at), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(
                                        ap.status.replaceFirstChar { it.uppercase() },
                                        when (ap.status.lowercase()) {
                                            "accepted" -> InsightsGreen
                                            "rejected" -> InsightsRed
                                            else -> InsightsAmber
                                        }
                                    )
                                }
                                if (linkedWarning != null) {
                                    val linkedWaveName = linkedWarning.wave_id?.let { wavesById[it]?.wave_name }
                                        ?: WarningConstants.extractWaveNameFromWarningText(linkedWarning.warning_text)
                                    val chipLabel = WarningConstants.formatWarningContextChip(linkedWarning.context_type, linkedWaveName)
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            if (chipLabel.isNotBlank()) {
                                                Text(
                                                    text = chipLabel,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = DeepPurplePrimary
                                                )
                                            }
                                            Text(
                                                text = "Warning: ${linkedWarning.warning_text}",
                                                fontSize = 11.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Text(ap.message, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                OutlinedTextField(
                                    value = draft,
                                    onValueChange = { txt -> replyDrafts = replyDrafts + (ap.id to txt) },
                                    label = { Text("MegaChat Go reply") },
                                    minLines = 2,
                                    maxLines = 4,
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = DeepPurplePrimary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                OwnerInsightsApi.updateWarningAppeal(ap.id, "accepted", draft, ownerUserId).fold(
                                                    onSuccess = {
                                                        Toast.makeText(context, "Appeal accepted", Toast.LENGTH_SHORT).show()
                                                        load()
                                                    },
                                                    onFailure = { Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(it, "Failed"), Toast.LENGTH_SHORT).show() }
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = InsightsGreen),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Accept", color = Color.White, fontSize = 12.sp) }
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                OwnerInsightsApi.updateWarningAppeal(ap.id, "rejected", draft, ownerUserId).fold(
                                                    onSuccess = {
                                                        Toast.makeText(context, "Appeal rejected", Toast.LENGTH_SHORT).show()
                                                        load()
                                                    },
                                                    onFailure = { Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(it, "Failed"), Toast.LENGTH_SHORT).show() }
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = InsightsRed),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Reject", color = Color.White, fontSize = 12.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                OwnerInsightsApi.updateWarningAppeal(ap.id, ap.status, draft, ownerUserId).fold(
                                                    onSuccess = {
                                                        Toast.makeText(context, "Reply saved", Toast.LENGTH_SHORT).show()
                                                        load()
                                                    },
                                                    onFailure = { Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(it, "Failed"), Toast.LENGTH_SHORT).show() }
                                                )
                                            }
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Save reply", fontSize = 12.sp) }
                                }
                            }
                        }
                    }
                } else {
                    items(filteredWarnings, key = { it.id }) { w ->
                        val u = profileCache[w.user_id]
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenProfile(w.user_id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MegaAvatar(avatarResName = u?.avatar_url.orEmpty(), name = u?.bestName() ?: "User", size = 38.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        OwnerNameBadge(
                                            name = u?.bestName() ?: "User",
                                            isVerified = u?.isEffectivelyVerified() == true,
                                            isOwner = u?.is_owner == true,
                                            handle = u?.bestHandle(),
                                            userId = w.user_id,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            badgeSize = 14.dp
                                        )
                                        Text(DobAgeHelper.formatTimestamp(w.created_at), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(
                                        if (w.severity.equals("final", true)) "Final" else "Warning",
                                        if (w.severity.equals("final", true)) InsightsRed else InsightsAmber
                                    )
                                }
                                val resolvedWaveName = w.wave_id?.let { wavesById[it]?.wave_name }
                                    ?: WarningConstants.extractWaveNameFromWarningText(w.warning_text)
                                val chipLabel = WarningConstants.formatWarningContextChip(w.context_type, resolvedWaveName)
                                if (chipLabel.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DeepPurplePrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(w.warning_text, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = if (w.is_read) "Read by user" else "Unread",
                                    fontSize = 11.sp,
                                    color = if (w.is_read) InsightsGreen else InsightsRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OwnerOfficialForwardsView(
    sharedForwards: List<com.example.network.OfficialForwardInsightRow> = emptyList(),
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    var rows by remember(sharedForwards) { mutableStateOf(sharedForwards) }
    var loading by remember { mutableStateOf(sharedForwards.isEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            loading = true
            errorMsg = null
            com.example.network.OfficialChannelApi.fetchOfficialForwardsSummary()
                .onSuccess { rows = it }
                .onFailure { errorMsg = it.message ?: "Failed to load official forwards" }
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        if (sharedForwards.isEmpty()) load()
    }

    val totalForwards = remember(rows) { rows.sumOf { it.forwardCount } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        InsightsSubScreenTopBar(
            title = "Official Forwards",
            subtitle = "$totalForwards total forwards • ${rows.size} announcements",
            onBack = onBack,
            onRefresh = { load() }
        )
        if (!errorMsg.isNullOrBlank()) {
            Text(
                text = errorMsg.orEmpty(),
                color = InsightsRed,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DeepPurplePrimary)
            }
        } else if (rows.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No official announcement forwards yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(rows, key = { it.announcementId }) { item ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusPill(item.mediaType.replace('_', ' ').uppercase(), DeepPurplePrimary)
                                Text(
                                    text = item.body.ifBlank { "(${item.mediaType.replace('_', ' ')})" },
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.lastForwardedAt.isNotBlank()) {
                                    Text(
                                        text = "Last forwarded ${DobAgeHelper.formatTimestamp(item.lastForwardedAt)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${item.forwardCount}",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DeepPurplePrimary
                                )
                                Text(
                                    text = if (item.forwardCount == 1) "forward" else "forwards",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
