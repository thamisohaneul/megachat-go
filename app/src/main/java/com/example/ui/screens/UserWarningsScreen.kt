package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DobAgeHelper
import com.example.data.OwnerWaveRow
import com.example.data.WarningAppealRow
import com.example.data.WarningConstants
import com.example.network.OFFICIAL_SUBTITLE
import com.example.network.OfficialAnnouncement
import com.example.network.OfficialChannelApi
import com.example.network.OfficialProfile
import com.example.network.OwnerInsightsApi
import com.example.network.SupabaseClient
import com.example.security.UserWarningRow
import com.example.ui.components.OfficialAvatar
import com.example.ui.components.OfficialDeepPurpleBadge
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch

private val WarningRed = Color(0xFFDC2626)
private val AcceptedGreen = Color(0xFF16A34A)

@Composable
fun UserWarningsScreen(
    currentUserId: String,
    onBack: () -> Unit,
    onCountsChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    val accent = if (isDark) Color(0xFFD8B4FE) else DeepPurplePrimary

    var isLoading by remember { mutableStateOf(true) }
    var warnings by remember { mutableStateOf<List<UserWarningRow>>(emptyList()) }
    var appeals by remember { mutableStateOf<List<WarningAppealRow>>(emptyList()) }
    var wavesById by remember { mutableStateOf<Map<String, OwnerWaveRow>>(emptyMap()) }
    var officialProfile by remember {
        mutableStateOf(
            OfficialProfile(
                username = "megachat-go",
                fullName = "MegaChat Go",
                displayName = "MegaChat Go",
                isOfficial = true,
                isVerified = true
            )
        )
    }
    var officialAnnouncements by remember { mutableStateOf<List<OfficialAnnouncement>>(emptyList()) }
    var showOfficialProfile by remember { mutableStateOf(false) }
    var showOfficialAllMedia by remember { mutableStateOf(false) }
    var selectedWarning by remember { mutableStateOf<UserWarningRow?>(null) }

    fun loadAll() {
        scope.launch {
            isLoading = true
            val w = OwnerInsightsApi.fetchUserWarningsForUser(currentUserId, limit = 100)
            val a = OwnerInsightsApi.fetchMyWarningAppeals(currentUserId)
            val official = OfficialChannelApi.fetchOfficialProfile().getOrNull()
            val waveIds = w.mapNotNull { it.wave_id?.takeIf { id -> id.isNotBlank() } }.distinct()
            val waveMap = if (waveIds.isNotEmpty()) OwnerInsightsApi.fetchWavesByIds(waveIds) else emptyMap()
            warnings = w
            appeals = a
            wavesById = waveMap
            if (official != null) {
                officialProfile = official
            }
            isLoading = false
        }
    }

    fun openOfficialProfile() {
        showOfficialProfile = true
        if (officialAnnouncements.isEmpty()) {
            scope.launch {
                officialAnnouncements = OfficialChannelApi.fetchAnnouncements().getOrDefault(emptyList())
            }
        }
    }

    LaunchedEffect(currentUserId) {
        loadAll()
    }

    BackHandler {
        when {
            showOfficialAllMedia -> showOfficialAllMedia = false
            showOfficialProfile -> showOfficialProfile = false
            selectedWarning != null -> selectedWarning = null
            else -> onBack()
        }
    }

    if (showOfficialAllMedia) {
        OfficialAllMediaScreen(
            announcements = officialAnnouncements,
            isDarkMode = isDark,
            onJumpToAnnouncement = { showOfficialAllMedia = false },
            onBack = { showOfficialAllMedia = false }
        )
        return
    }

    if (showOfficialProfile) {
        OfficialPublicProfileScreen(
            officialProfile = officialProfile,
            announcements = officialAnnouncements,
            isMuted = false,
            isDarkMode = isDark,
            onToggleMute = {},
            onOpenAllMedia = { showOfficialAllMedia = true },
            onBack = { showOfficialProfile = false }
        )
        return
    }

    val active = selectedWarning
    if (active != null) {
        val activeWaveName = active.wave_id?.let { wavesById[it]?.wave_name }
            ?: WarningConstants.extractWaveNameFromWarningText(active.warning_text)
        WarningDetailView(
            warning = active,
            officialProfile = officialProfile,
            resolvedWaveName = activeWaveName,
            appealsForWarning = appeals.filter { it.warning_id == active.id },
            currentUserId = currentUserId,
            onOpenOfficialProfile = { openOfficialProfile() },
            onBack = { selectedWarning = null },
            onMarkedRead = {
                warnings = warnings.map { if (it.id == active.id) it.copy(is_read = true) else it }
                selectedWarning = active.copy(is_read = true)
                onCountsChanged()
            },
            onAppealSent = { newAppeal ->
                appeals = listOf(newAppeal) + appeals
                Toast.makeText(context, "Appeal sent to MegaChat Go", Toast.LENGTH_SHORT).show()
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("user_warnings_screen")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("warnings_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = accent
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Warnings from MegaChat Go",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val unread = warnings.count { !it.is_read }
                Text(
                    text = if (unread > 0) "$unread unread warning${if (unread == 1) "" else "s"}" else "${warnings.size} total",
                    fontSize = 12.sp,
                    color = if (unread > 0) WarningRed else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { loadAll() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = accent)
            }
        }

        // Official MegaChat Go Header Card (NEVER owner personal profile)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clickable { openOfficialProfile() }
                .testTag("warnings_official_header_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp)
            ) {
                OfficialAvatar(
                    avatarUrl = officialProfile.avatarUrl,
                    size = 44.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = officialProfile.effectiveName,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        OfficialDeepPurpleBadge(size = 15.dp)
                    }
                    Text(
                        text = officialProfile.handleWithAt,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = OFFICIAL_SUBTITLE,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = DeepPurplePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DeepPurplePrimary)
            }
        } else if (warnings.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "You have no warnings.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(warnings, key = { it.id.ifBlank { it.created_at.orEmpty() + it.warning_text } }) { w ->
                    val isFinal = w.severity.equals("final", ignoreCase = true)
                    val latestAppeal = appeals.firstOrNull { it.warning_id == w.id }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (!w.is_read) 1.5.dp else 1.dp,
                            color = when {
                                isFinal && !w.is_read -> WarningRed
                                !w.is_read -> DeepPurplePrimary
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedWarning = w }
                            .testTag("warning_item_${w.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background((if (isFinal) WarningRed else DeepPurplePrimary).copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = if (isFinal) WarningRed else accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isFinal) "Final warning" else "Warning",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFinal) WarningRed else accent
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!w.is_read) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(WarningRed)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = DobAgeHelper.formatTimestamp(w.created_at),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = w.warning_text,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (!w.is_read) FontWeight.SemiBold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                val resolvedWaveName = w.wave_id?.let { wavesById[it]?.wave_name }
                                    ?: WarningConstants.extractWaveNameFromWarningText(w.warning_text)
                                val contextChipLabel = WarningConstants.formatWarningContextChip(w.context_type, resolvedWaveName)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (contextChipLabel.isNotBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = contextChipLabel,
                                                fontSize = 10.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (latestAppeal != null) {
                                        val (chipLabel, chipColor) = when {
                                            latestAppeal.status.equals("accepted", true) -> "Accepted" to AcceptedGreen
                                            latestAppeal.status.equals("rejected", true) -> "Rejected" to WarningRed
                                            !latestAppeal.owner_reply.isNullOrBlank() -> "MegaChat Go replied" to accent
                                            latestAppeal.status.equals("pending", true) -> "Pending" to Color(0xFFD97706)
                                            else -> "Reviewed" to accent
                                        }
                                        Surface(
                                            color = chipColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = chipLabel,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = chipColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
    }
}

@Composable
private fun WarningDetailView(
    warning: UserWarningRow,
    officialProfile: OfficialProfile,
    resolvedWaveName: String?,
    appealsForWarning: List<WarningAppealRow>,
    currentUserId: String,
    onOpenOfficialProfile: () -> Unit,
    onBack: () -> Unit,
    onMarkedRead: () -> Unit,
    onAppealSent: (WarningAppealRow) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    val accent = if (isDark) Color(0xFFD8B4FE) else DeepPurplePrimary
    val isFinal = warning.severity.equals("final", ignoreCase = true)

    var isMarkingRead by remember { mutableStateOf(false) }
    var appealText by remember { mutableStateOf("") }
    var isSendingAppeal by remember { mutableStateOf(false) }
    var appealError by remember { mutableStateOf<String?>(null) }

    val hasPendingAppeal = appealsForWarning.any { it.status.equals("pending", ignoreCase = true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = accent)
            }
            Text(
                text = "Warning details",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, (if (isFinal) WarningRed else DeepPurplePrimary).copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenOfficialProfile() }
                            .testTag("warning_detail_official_header")
                    ) {
                        OfficialAvatar(
                            avatarUrl = officialProfile.avatarUrl,
                            size = 42.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = officialProfile.effectiveName,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                OfficialDeepPurpleBadge(size = 14.dp)
                            }
                            Text(
                                text = "${officialProfile.handleWithAt} • $OFFICIAL_SUBTITLE",
                                fontSize = 11.5.sp,
                                color = DeepPurplePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = DobAgeHelper.formatTimestamp(warning.created_at),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = (if (isFinal) WarningRed else DeepPurplePrimary).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (isFinal) "Final warning" else "Warning",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isFinal) WarningRed else accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        val detailContextChip = WarningConstants.formatWarningContextChip(warning.context_type, resolvedWaveName)
                        if (detailContextChip.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = detailContextChip,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = warning.warning_text,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            if (warning.is_read || isMarkingRead) return@Button
                            isMarkingRead = true
                            scope.launch {
                                val ok = SupabaseClient.markUserWarningRead(warning.id)
                                isMarkingRead = false
                                if (ok) {
                                    onMarkedRead()
                                } else {
                                    Toast.makeText(context, "Could not update read status", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = !warning.is_read && !isMarkingRead,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepPurplePrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = Color.White,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("warning_i_understand_button")
                    ) {
                        if (isMarkingRead) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else if (warning.is_read) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Read", fontWeight = FontWeight.SemiBold)
                        } else {
                            Text("I understand", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Apology / Appeal Section
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Apology / Appeal",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    OutlinedTextField(
                        value = appealText,
                        onValueChange = {
                            appealText = it
                            appealError = null
                        },
                        enabled = !hasPendingAppeal && !isSendingAppeal,
                        placeholder = { Text("Write your apology or appeal to MegaChat Go...") },
                        minLines = 3,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("warning_appeal_input")
                    )

                    if (!appealError.isNullOrBlank()) {
                        Text(text = appealError.orEmpty(), color = WarningRed, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            val msg = appealText.trim()
                            if (msg.isBlank() || hasPendingAppeal) return@Button
                            isSendingAppeal = true
                            appealError = null
                            scope.launch {
                                val res = OwnerInsightsApi.insertWarningAppeal(
                                    warningId = warning.id,
                                    userId = currentUserId,
                                    message = msg
                                )
                                isSendingAppeal = false
                                res.fold(
                                    onSuccess = { row ->
                                        appealText = ""
                                        onAppealSent(row)
                                    },
                                    onFailure = { e ->
                                        appealError = e.message ?: "Failed to send appeal. Please try again."
                                    }
                                )
                            }
                        },
                        enabled = appealText.trim().isNotBlank() && !hasPendingAppeal && !isSendingAppeal,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("warning_send_appeal_button")
                    ) {
                        if (isSendingAppeal) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Text(
                                text = if (hasPendingAppeal) "Appeal pending review" else "Send apology / appeal",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    appealsForWarning.forEach { appeal ->
                        val statusColor = when (appeal.status.lowercase()) {
                            "accepted" -> AcceptedGreen
                            "rejected" -> WarningRed
                            "reviewed" -> accent
                            else -> Color(0xFFD97706)
                        }
                        val statusLabel = when (appeal.status.lowercase()) {
                            "accepted" -> "Accepted"
                            "rejected" -> "Rejected"
                            "reviewed" -> "Reviewed"
                            else -> "Pending review"
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = statusLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
                                    )
                                    Text(
                                        text = DobAgeHelper.formatTimestamp(appeal.created_at),
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = appeal.message,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!appeal.owner_reply.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        color = DeepPurplePrimary.copy(alpha = if (isDark) 0.28f else 0.08f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "MegaChat Go reply: ${appeal.owner_reply}",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (!appeal.reviewed_at.isNullOrBlank()) {
                                                Text(
                                                    text = "Reviewed ${DobAgeHelper.formatTimestamp(appeal.reviewed_at)}",
                                                    fontSize = 10.5.sp,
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
            }
        }
    }
}
