package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.network.SupabaseClient
import com.example.network.SupabaseProfileRow
import com.example.security.ImpersonationReportRow
import com.example.security.ModerationConstants
import com.example.security.UserWarningRow
import com.example.ui.components.BanUserDurationDialog
import com.example.ui.components.WarnUserDialog
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val OwnerPurple = Color(0xFF4A0E8A)
private val LightPurpleBg = Color(0xFFF6F0FD)
private val DangerRed = Color(0xFFDC2626)
private val WarnAmber = Color(0xFFD97706)

private enum class ReportFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    WARNED("Warned"),
    BANNED("Banned")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerImpersonationReportsScreen(
    onBack: () -> Unit,
    onOpenProfile: ((String) -> Unit)? = null,
    onModerationChanged: (() -> Unit)? = null,
    onUserUnbanned: ((String) -> Unit)? = null,
    onReportsSeen: (() -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var refreshKey by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reports by remember { mutableStateOf<List<ImpersonationReportRow>>(emptyList()) }
    val reportedProfiles = remember { mutableStateMapOf<String, SupabaseProfileRow?>() }
    val warningsByUser = remember { mutableStateMapOf<String, List<UserWarningRow>>() }
    var selectedFilter by remember { mutableStateOf(ReportFilter.ALL) }
    var warnTarget by remember { mutableStateOf<ImpersonationReportRow?>(null) }
    var banTarget by remember { mutableStateOf<ImpersonationReportRow?>(null) }
    var unbanningReportId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshKey) {
        isLoading = true
        loadError = null
        val fetchResult = SupabaseClient.fetchOwnerImpersonationReportsResult()
        fetchResult.onSuccess { list ->
            reports = list
            isLoading = false
            onReportsSeen?.invoke()

            val targetIds = list.mapNotNull { it.reported_id?.trim()?.removePrefix("peep_")?.takeIf(String::isNotBlank) }
                .filter { SupabaseClient.isValidUuid(it) }
                .distinct()
            if (targetIds.isNotEmpty()) {
                val batchedProfiles = withContext(Dispatchers.IO) {
                    SupabaseClient.fetchProfilesBatch(targetIds, forceRefresh = true)
                }
                targetIds.forEach { id ->
                    reportedProfiles[id] = batchedProfiles[id]
                }
                val batchedWarnings = withContext(Dispatchers.IO) {
                    SupabaseClient.fetchWarningsForUsers(targetIds)
                }
                warningsByUser.clear()
                warningsByUser.putAll(batchedWarnings)
            }
        }.onFailure { err ->
            loadError = err.message?.takeIf { it.isNotBlank() } ?: "Could not load impersonation reports."
            isLoading = false
        }
    }

    fun isRowBanned(report: ImpersonationReportRow): Boolean {
        val cleanId = report.reported_id?.trim()?.removePrefix("peep_").orEmpty()
        val prof = if (cleanId.isNotBlank()) reportedProfiles[cleanId] else null
        return ModerationConstants.isUserActivelyBanned(prof?.is_banned, prof?.banned_until) ||
            report.status.equals("banned", ignoreCase = true)
    }

    fun isRowWarned(report: ImpersonationReportRow): Boolean {
        val cleanId = report.reported_id?.trim()?.removePrefix("peep_").orEmpty()
        return report.status.equals("warned", ignoreCase = true) ||
            (!warningsByUser[cleanId].isNullOrEmpty())
    }

    fun isRowPendingStatus(report: ImpersonationReportRow): Boolean {
        val st = report.status.trim().lowercase()
        return st == "pending" || st == "new" || st == "unread" || st == "seen"
    }

    val pendingCount = reports.count { isRowPendingStatus(it) && !isRowBanned(it) }
    val warnedCount = reports.count { isRowWarned(it) }
    val bannedCount = reports.count { isRowBanned(it) }

    val profileSnapshot = reportedProfiles.toMap()
    val warningsSnapshot = warningsByUser.toMap()
    val filteredReports = remember(reports, selectedFilter, profileSnapshot, warningsSnapshot) {
        when (selectedFilter) {
            ReportFilter.ALL -> reports
            ReportFilter.PENDING -> reports.filter { isRowPendingStatus(it) && !isRowBanned(it) }
            ReportFilter.WARNED -> reports.filter { isRowWarned(it) }
            ReportFilter.BANNED -> reports.filter { isRowBanned(it) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Impersonation Reports",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            com.example.ui.components.MegaChatOwnerLogoBadge(size = 18.dp)
                        }
                        Text(
                            text = "Owner Review Queue • Warn & Ban Controls",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp,
                            color = OwnerPurple
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("owner_reports_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { refreshKey++ },
                        modifier = Modifier.testTag("owner_reports_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh reports",
                            tint = OwnerPurple
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("owner_impersonation_reports_screen")
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLoading && reports.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OwnerPurple)
                }
            } else if (loadError != null && reports.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Failed to load reports",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = DangerRed
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = loadError.orEmpty(),
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { refreshKey++ },
                        colors = ButtonDefaults.buttonColors(containerColor = OwnerPurple),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("owner_reports_retry_button")
                    ) {
                        Text("Retry", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            color = LightPurpleBg,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = OwnerPurple,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "$pendingCount Pending • $warnedCount Warned • $bannedCount Banned",
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = OwnerPurple
                                        )
                                        Text(
                                            text = "Tap Warn to send a warning or Ban to pick a duration (1h, 24h, 7d, 30d, Forever).",
                                            fontFamily = InterFontFamily,
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val counts = mapOf(
                                ReportFilter.ALL to reports.size,
                                ReportFilter.PENDING to pendingCount,
                                ReportFilter.WARNED to warnedCount,
                                ReportFilter.BANNED to bannedCount
                            )
                            ReportFilter.entries.forEach { filter ->
                                val selected = selectedFilter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedFilter = filter },
                                    label = {
                                        Text(
                                            text = "${filter.label} (${counts[filter] ?: 0})",
                                            fontFamily = InterFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = OwnerPurple,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("owner_reports_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (filteredReports.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp, horizontal = 24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = LightPurpleBg,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = OwnerPurple,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = if (selectedFilter == ReportFilter.ALL) "Queue is clear 🛡️" else "No ${selectedFilter.label.lowercase()} reports",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Impersonation reports appear here with Warn, Ban durations (1 Hour, 24 Hours, 7 Days, 30 Days, Forever), Unban, and Dismiss actions.",
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filteredReports, key = { it.id.ifBlank { it.hashCode().toString() } }) { report ->
                            val reportedId = report.reported_id?.trim()?.removePrefix("peep_").orEmpty()
                            val reportedUser = if (reportedId.isNotBlank()) reportedProfiles[reportedId] else null
                            val userWarnings = if (reportedId.isNotBlank()) warningsByUser[reportedId].orEmpty() else emptyList()
                            ImpersonationReportCard(
                                report = report,
                                reportedUser = reportedUser,
                                userWarnings = userWarnings,
                                isUnbanning = unbanningReportId == report.id,
                                onViewProfile = {
                                    if (report.hasValidReportedAccount()) {
                                        if (onOpenProfile != null) {
                                            val target = reportedUser?.username?.removePrefix("@")?.ifBlank { reportedId }
                                                ?: reportedId
                                            onOpenProfile(target)
                                        } else {
                                            Toast.makeText(context, "Opening profile for $reportedId", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onWarnUser = {
                                    if (report.hasValidReportedAccount() && reportedUser?.is_owner != true) {
                                        warnTarget = report
                                    }
                                },
                                onBanUser = {
                                    if (report.hasValidReportedAccount() && reportedUser?.is_owner != true) {
                                        banTarget = report
                                    }
                                },
                                onUnbanUser = {
                                    if (!report.hasValidReportedAccount()) return@ImpersonationReportCard
                                    unbanningReportId = report.id
                                    coroutineScope.launch {
                                        val result = SupabaseClient.invokeBanUserEdgeFunction(
                                            action = "unban",
                                            targetUserId = reportedId,
                                            reportId = report.id
                                        )
                                        unbanningReportId = null
                                        if (result.ok) {
                                            Toast.makeText(context, "User unbanned", Toast.LENGTH_SHORT).show()
                                            onUserUnbanned?.invoke(reportedId)
                                            onModerationChanged?.invoke()
                                            refreshKey++
                                        } else {
                                            Toast.makeText(
                                                context,
                                                result.error ?: "Failed to unban user",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                },
                                onDismissReport = {
                                    coroutineScope.launch {
                                        val success = SupabaseClient.dismissImpersonationReport(report.id)
                                        if (success) {
                                            Toast.makeText(context, "Report dismissed", Toast.LENGTH_SHORT).show()
                                            onModerationChanged?.invoke()
                                            refreshKey++
                                        } else {
                                            Toast.makeText(context, "Failed to dismiss report.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    warnTarget?.let { report ->
        val reportedId = report.reported_id.orEmpty().trim().removePrefix("peep_")
        val reportedUser = reportedProfiles[reportedId]
        val label = listOfNotNull(
            reportedUser?.full_name?.takeIf { it.isNotBlank() } ?: report.triedName().takeIf { it.isNotBlank() },
            (reportedUser?.username ?: report.triedUsername()).takeIf { it.isNotBlank() }?.let { if (it.startsWith("@")) it else "@$it" }
        ).joinToString(" • ")
        WarnUserDialog(
            targetDisplayLabel = label,
            onDismiss = { warnTarget = null },
            onSendWarning = { warningText ->
                SupabaseClient.invokeBanUserEdgeFunction(
                    action = "warn",
                    targetUserId = reportedId,
                    reportId = report.id,
                    warningText = warningText
                )
            },
            onSuccess = {
                warnTarget = null
                Toast.makeText(context, "Warning sent", Toast.LENGTH_SHORT).show()
                onModerationChanged?.invoke()
                refreshKey++
            }
        )
    }

    banTarget?.let { report ->
        val reportedId = report.reported_id.orEmpty().trim().removePrefix("peep_")
        val reportedUser = reportedProfiles[reportedId]
        val label = listOfNotNull(
            reportedUser?.full_name?.takeIf { it.isNotBlank() } ?: report.triedName().takeIf { it.isNotBlank() },
            (reportedUser?.username ?: report.triedUsername()).takeIf { it.isNotBlank() }?.let { if (it.startsWith("@")) it else "@$it" }
        ).joinToString(" • ")
        BanUserDurationDialog(
            targetDisplayLabel = label,
            onDismiss = { banTarget = null },
            onSelectDuration = { durationCode, _ ->
                SupabaseClient.invokeBanUserEdgeFunction(
                    action = "ban",
                    targetUserId = reportedId,
                    reportId = report.id,
                    reason = "Impersonation",
                    duration = durationCode
                )
            },
            onSuccess = { durationLabel ->
                banTarget = null
                Toast.makeText(context, "User banned ($durationLabel)", Toast.LENGTH_SHORT).show()
                onModerationChanged?.invoke()
                refreshKey++
            }
        )
    }
}

@Composable
internal fun ImpersonationReportCard(
    report: ImpersonationReportRow,
    reportedUser: SupabaseProfileRow?,
    userWarnings: List<UserWarningRow>,
    isUnbanning: Boolean,
    onViewProfile: () -> Unit,
    onWarnUser: () -> Unit,
    onBanUser: () -> Unit,
    onUnbanUser: () -> Unit,
    onDismissReport: () -> Unit
) {
    val hasAccount = report.hasValidReportedAccount()
    val isTargetOwner = reportedUser?.is_owner == true
    val isProfileActivelyBanned = reportedUser != null &&
        !isTargetOwner &&
        ModerationConstants.isUserActivelyBanned(
            isBanned = reportedUser.is_banned,
            bannedUntil = reportedUser.banned_until
        )
    val hadBanRecord = reportedUser?.is_banned == true || report.status.equals("banned", ignoreCase = true)
    val isBanStatusRow = isProfileActivelyBanned || hadBanRecord
    val isBanExpired = !isProfileActivelyBanned && hadBanRecord && reportedUser != null
    val isWarned = report.status.equals("warned", ignoreCase = true) || userWarnings.isNotEmpty()
    val canModerate = hasAccount && !isTargetOwner

    val displayName = reportedUser?.full_name?.takeIf { it.isNotBlank() }
        ?: report.triedName().takeIf { it.isNotBlank() }
        ?: reportedUser?.username?.takeIf { it.isNotBlank() }
        ?: if (hasAccount) "Flagged Account" else "No account"
    val rawHandle = reportedUser?.username?.takeIf { it.isNotBlank() }
        ?: report.triedUsername().takeIf { it.isNotBlank() }
        ?: if (hasAccount) report.reported_id?.take(8).orEmpty() else ""
    val handle = if (rawHandle.isNotBlank()) {
        if (rawHandle.startsWith("@")) rawHandle else "@$rawHandle"
    } else "No account"

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("impersonation_report_card_${report.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (report.reporter_id == "system") LightPurpleBg else Color(0xFFF3F4F6)
                    ) {
                        Text(
                            text = if (report.reporter_id == "system") "🤖 Auto-Flag" else "👤 Report",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (report.reporter_id == "system") OwnerPurple else Color(0xFF374151),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (isBanStatusRow) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isBanExpired) Color(0xFF6B7280).copy(alpha = 0.14f) else DangerRed.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = if (isBanExpired) "Ban expired" else "Banned",
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isBanExpired) Color(0xFF4B5563) else DangerRed,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else if (isWarned) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = WarnAmber.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (userWarnings.size > 1) "Warned (${userWarnings.size})" else "Warned",
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarnAmber,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = report.created_at?.take(16)?.replace("T", " ") ?: "Pending",
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                    color = Color(0xFF9CA3AF),
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Reason: ${report.reason.ifBlank { "Impersonation attempt" }}",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = DangerRed
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.8.dp, Color(0xFFE5E7EB)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    val avatarUrl = reportedUser?.avatar_url
                    if (!avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = "Reported user avatar",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE5E7EB)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE5E7EB)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color(0xFF6B7280),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = handle,
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = if (hasAccount) OwnerPurple else Color(0xFF6B7280),
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!hasAccount) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "No account",
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp,
                                color = DangerRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else if (isBanStatusRow) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isBanExpired) {
                                    "Previous ban expired"
                                } else {
                                    "Ban status: ${ModerationConstants.formatBannedUntilDisplay(reportedUser?.banned_until)}"
                                },
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp,
                                color = if (isBanExpired) Color(0xFF6B7280) else DangerRed,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            val bioText = reportedUser?.bio?.takeIf { it.isNotBlank() } ?: "No bio provided"
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Bio: $bioText",
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (userWarnings.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                val latestWarning = userWarnings.first()
                Surface(
                    color = WarnAmber.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, WarnAmber.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = "⚠️ Latest warning (${userWarnings.size} total)${if (latestWarning.is_read) " • Read" else " • Unread"}",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = WarnAmber
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = latestWarning.warning_text.ifBlank { "Warning sent" },
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary moderation row: ALWAYS shows Warn, Ban (duration chooser), and Dismiss cleanly
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onWarnUser,
                    enabled = canModerate,
                    border = BorderStroke(1.dp, if (canModerate) WarnAmber else Color(0xFFD1D5DB)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("warn_impersonator_button_${report.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (canModerate) WarnAmber else Color(0xFF9CA3AF),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Warn",
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (canModerate) WarnAmber else Color(0xFF9CA3AF),
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onBanUser,
                    enabled = canModerate,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerRed,
                        disabledContainerColor = Color(0xFFD1D5DB)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("ban_impersonator_button_${report.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Ban",
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                TextButton(
                    onClick = onDismissReport,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("dismiss_impersonator_report_${report.id}")
                ) {
                    Text(
                        text = "Dismiss",
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF6B7280),
                        maxLines = 1
                    )
                }
            }

            if (hasAccount && isBanStatusRow) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onViewProfile,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("view_impersonator_profile_${report.id}")
                    ) {
                        Text(
                            text = "View Profile",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    if (isProfileActivelyBanned) {
                        Button(
                            onClick = onUnbanUser,
                            enabled = !isUnbanning,
                            colors = ButtonDefaults.buttonColors(containerColor = OwnerPurple),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("unban_impersonator_button_${report.id}")
                        ) {
                            if (isUnbanning) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = "Unban",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            } else if (hasAccount) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = onViewProfile,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("view_impersonator_profile_${report.id}")
                ) {
                    Text(
                        text = "View reported profile",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OwnerPurple,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
