package com.example.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DobAgeHelper
import com.example.data.OwnerInsightsResponse
import com.example.data.OwnerLiveStreamRow
import com.example.data.OwnerPostRow
import com.example.data.OwnerStoryRow
import com.example.data.OwnerWaveRow
import com.example.data.UniversalReportRow
import com.example.data.UserProfileState
import com.example.data.WarningAppealRow
import com.example.network.OwnerInsightsApi
import com.example.network.SupabaseClient
import com.example.network.SupabaseProfileRow
import com.example.security.ImpersonationReportRow
import com.example.security.UserWarningRow
import com.example.ui.components.MegaAvatar
import com.example.ui.components.OwnerNameBadge
import com.example.ui.components.OwnerSendWarningSheet
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun OwnerInsightsScreen(
    ownerProfile: UserProfileState,
    onOpenProfile: (String) -> Unit,
    onBack: () -> Unit
) {
    if (!ownerProfile.isOwner) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current
    var periodDays by remember { mutableIntStateOf(7) }
    var insights by remember { mutableStateOf<OwnerInsightsResponse?>(null) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var activePage by remember { mutableStateOf(OwnerInsightsPage.DASHBOARD) }
    var userFilter by remember { mutableStateOf(UserFilterMode.ALL) }
    var userFilterArg by remember { mutableStateOf<String?>(null) }
    var selectedWave by remember { mutableStateOf<OwnerWaveRow?>(null) }
    var warningTarget by remember { mutableStateOf<WarningTargetInfo?>(null) }

    var profileCache by remember { mutableStateOf<Map<String, SupabaseProfileRow>>(emptyMap()) }
    var allProfilesList by remember { mutableStateOf<List<SupabaseProfileRow>>(emptyList()) }
    var allWavesList by remember { mutableStateOf<List<OwnerWaveRow>>(emptyList()) }
    var allUniversalReports by remember { mutableStateOf<List<UniversalReportRow>>(emptyList()) }
    var allImpersonationReports by remember { mutableStateOf<List<ImpersonationReportRow>>(emptyList()) }
    var allWarningsList by remember { mutableStateOf<List<UserWarningRow>>(emptyList()) }
    var allAppealsList by remember { mutableStateOf<List<WarningAppealRow>>(emptyList()) }
    var allPostsList by remember { mutableStateOf<List<OwnerPostRow>>(emptyList()) }
    var allStoriesList by remember { mutableStateOf<List<OwnerStoryRow>>(emptyList()) }
    var allLivesList by remember { mutableStateOf<List<OwnerLiveStreamRow>>(emptyList()) }
    var officialForwardsList by remember { mutableStateOf<List<com.example.network.OfficialForwardInsightRow>>(emptyList()) }
    var hasLoadedUnifiedLists by remember { mutableStateOf(false) }

    var contentInitialTab by remember { mutableStateOf("posts") }
    var reportsInitialFilter by remember { mutableStateOf("all") }
    var warningsInitialTab by remember { mutableStateOf("appeals_pending") }

    val unifiedAllPeeps = remember(allProfilesList, periodDays) {
        computeInsightsUsersList(allProfilesList, UserFilterMode.ALL, periodDays = periodDays)
    }
    val unifiedNewPeeps = remember(allProfilesList, periodDays) {
        computeInsightsUsersList(allProfilesList, UserFilterMode.NEW, periodDays = periodDays)
    }
    val unifiedOnlineProfiles = remember(allProfilesList) {
        computeInsightsUsersList(allProfilesList, UserFilterMode.ONLINE)
    }
    val unifiedPremiumPeeps = remember(allProfilesList) {
        computeInsightsUsersList(allProfilesList, UserFilterMode.PREMIUM)
    }
    val unifiedBannedPeeps = remember(allProfilesList) {
        computeInsightsUsersList(allProfilesList, UserFilterMode.BANNED)
    }
    val unifiedDeletedPeeps = remember(allProfilesList) {
        computeInsightsUsersList(allProfilesList, UserFilterMode.DELETED)
    }
    val unifiedCountries = remember(allProfilesList) {
        computeInsightsCountries(allProfilesList)
    }
    val unifiedTopLocations = remember(allProfilesList) {
        computeInsightsTopLocations(allProfilesList)
    }
    val upcomingBirthdays = remember(allProfilesList) {
        computeInsightsUsersList(allProfilesList, UserFilterMode.BIRTHDAYS)
            .mapNotNull { p -> DobAgeHelper.nextBirthdayInfo(p.dob)?.let { p to it } }
            .take(5)
    }

    val pendingUniversalReports = remember(allUniversalReports) {
        allUniversalReports.filter { it.status.isNullOrBlank() || it.status.equals("pending", true) }
    }
    val pendingImpersonationReports = remember(allImpersonationReports) {
        allImpersonationReports.filter { it.status.isNullOrBlank() || it.status.equals("pending", true) }
    }
    val pendingReportsTotal = pendingUniversalReports.size + pendingImpersonationReports.size
    val totalReportsCount = allUniversalReports.size + allImpersonationReports.size

    val warningsTotal = allWarningsList.size
    val warningsUnread = allWarningsList.count { !it.is_read }
    val pendingWaveAppealsCount = remember(allWavesList) { allWavesList.count { it.appeal_status.equals("pending", true) } }
    val appealsPending = allAppealsList.count { it.status.equals("pending", true) } + pendingWaveAppealsCount
    val officialForwardsTotal = remember(officialForwardsList) { officialForwardsList.sumOf { it.forwardCount } }
    val warningsByUser = remember(allWarningsList) { allWarningsList.groupingBy { it.user_id }.eachCount() }
    var activityMetric by remember { mutableStateOf("messages") }

    suspend fun ensureProfiles(ids: List<String>) {
        val missing = ids.filter { it.isNotBlank() && it !in profileCache }.distinct()
        if (missing.isEmpty()) return
        val fetched = OwnerInsightsApi.fetchOwnerProfilesByIds(missing)
        if (fetched.isNotEmpty()) profileCache = profileCache + fetched
    }

    suspend fun refreshDashboard() {
        loading = insights == null && !hasLoadedUnifiedLists
        errorMsg = null
        OwnerInsightsApi.fetchOwnerInsights(periodDays).fold(
            onSuccess = { insights = it },
            onFailure = { errorMsg = it.message ?: "Failed to load insights" }
        )
        allWarningsList = OwnerInsightsApi.fetchAllUserWarnings(500, 0).distinctBy { it.id }
        allAppealsList = OwnerInsightsApi.fetchAllWarningAppeals(500, 0).distinctBy { it.id }
        allWavesList = OwnerInsightsApi.fetchOwnerWaves(500, 0).distinctBy { it.wave_id }
        allUniversalReports = OwnerInsightsApi.fetchAllUniversalReports(500, 0).distinctBy { it.id }
        allImpersonationReports = SupabaseClient.fetchOwnerImpersonationReports().distinctBy { it.id }
        allPostsList = OwnerInsightsApi.fetchOwnerPosts(100, 0).distinctBy { it.id }
        allStoriesList = OwnerInsightsApi.fetchOwnerStories(100, 0).distinctBy { it.id }
        allLivesList = OwnerInsightsApi.fetchOwnerLiveStreams(100, 0).distinctBy { it.id }
        com.example.network.OfficialChannelApi.fetchOfficialForwardsSummary()
            .onSuccess { officialForwardsList = it }
        val profs = OwnerInsightsApi.fetchAllOwnerProfiles()
        if (profs.isNotEmpty()) {
            allProfilesList = profs.distinctBy { it.id }
            profileCache = profileCache + allProfilesList.associateBy { it.id }
        }
        hasLoadedUnifiedLists = true
        loading = false
    }

    LaunchedEffect(periodDays) {
        refreshDashboard()
    }
    LaunchedEffect(periodDays) {
        while (true) {
            delay(60_000L)
            refreshDashboard()
        }
    }

    // Active sub-screen routing
    when (activePage) {
        OwnerInsightsPage.USERS -> OwnerUsersListView(
            ownerUserId = ownerProfile.id,
            initialFilter = userFilter,
            filterArg = userFilterArg,
            periodDays = periodDays,
            warningCountsByUser = warningsByUser,
            sharedProfiles = allProfilesList,
            onProfilesUpdated = { updated ->
                allProfilesList = updated.distinctBy { it.id }
                profileCache = profileCache + allProfilesList.associateBy { it.id }
            },
            onOpenProfile = onOpenProfile,
            onWarnUser = { warningTarget = it },
            onBack = { activePage = OwnerInsightsPage.DASHBOARD }
        )
        OwnerInsightsPage.PAYMENTS -> OwnerPaymentsListView(
            profileCache = profileCache,
            onLoadProfiles = { ensureProfiles(it) },
            onOpenProfile = onOpenProfile,
            onBack = { activePage = OwnerInsightsPage.DASHBOARD }
        )
        OwnerInsightsPage.CONTENT -> OwnerContentListView(
            ownerUserId = ownerProfile.id,
            profileCache = profileCache,
            initialTab = contentInitialTab,
            sharedPosts = allPostsList,
            sharedStories = allStoriesList,
            sharedLives = allLivesList,
            onLoadProfiles = { ensureProfiles(it) },
            onOpenProfile = onOpenProfile,
            onWarnUser = { warningTarget = it },
            onBack = { activePage = OwnerInsightsPage.DASHBOARD }
        )
        OwnerInsightsPage.WAVES -> OwnerWavesListView(
            profileCache = profileCache,
            sharedWaves = allWavesList,
            onLoadProfiles = { ensureProfiles(it) },
            onSelectWave = {
                selectedWave = it
                activePage = OwnerInsightsPage.WAVE_MONITOR
            },
            onBack = { activePage = OwnerInsightsPage.DASHBOARD }
        )
        OwnerInsightsPage.WAVE_MONITOR -> {
            val w = selectedWave
            if (w != null) {
                OwnerWaveMonitorView(
                    wave = w,
                    ownerUserId = ownerProfile.id,
                    ownerIsVerified = ownerProfile.isOwner,
                    profileCache = profileCache,
                    onLoadProfiles = { ensureProfiles(it) },
                    onOpenProfile = onOpenProfile,
                    onWarnUser = { warningTarget = it },
                    onWaveUpdated = { updated -> selectedWave = updated },
                    onBack = { activePage = OwnerInsightsPage.WAVES }
                )
            } else {
                activePage = OwnerInsightsPage.WAVES
            }
        }
        OwnerInsightsPage.COMMENTS -> OwnerCommentsMonitorView(
            ownerUserId = ownerProfile.id,
            profileCache = profileCache,
            onLoadProfiles = { ensureProfiles(it) },
            onOpenProfile = onOpenProfile,
            onWarnUser = { warningTarget = it },
            onBack = { activePage = OwnerInsightsPage.DASHBOARD }
        )
        OwnerInsightsPage.REPORTS -> OwnerReportsCombinedView(
            ownerUserId = ownerProfile.id,
            profileCache = profileCache,
            initialFilter = reportsInitialFilter,
            sharedUniversalReports = allUniversalReports,
            sharedImpersonationReports = allImpersonationReports,
            onLoadProfiles = { ensureProfiles(it) },
            onOpenProfile = onOpenProfile,
            onWarnUser = { warningTarget = it },
            onBack = {
                activePage = OwnerInsightsPage.DASHBOARD
                scope.launch { refreshDashboard() }
            }
        )
        OwnerInsightsPage.WARNINGS_APPEALS -> OwnerWarningsAndAppealsView(
            ownerUserId = ownerProfile.id,
            profileCache = profileCache,
            initialTab = warningsInitialTab,
            sharedWarnings = allWarningsList,
            sharedAppeals = allAppealsList,
            sharedWaves = allWavesList,
            onOpenWave = { wave ->
                selectedWave = wave
                activePage = OwnerInsightsPage.WAVE_MONITOR
            },
            onLoadProfiles = { ensureProfiles(it) },
            onOpenProfile = onOpenProfile,
            onBack = {
                activePage = OwnerInsightsPage.DASHBOARD
                scope.launch { refreshDashboard() }
            }
        )
        OwnerInsightsPage.OFFICIAL_FORWARDS -> OwnerOfficialForwardsView(
            sharedForwards = officialForwardsList,
            onBack = {
                activePage = OwnerInsightsPage.DASHBOARD
                scope.launch { refreshDashboard() }
            }
        )
        OwnerInsightsPage.DASHBOARD -> {
            BackHandler { onBack() }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
                    .testTag("owner_insights_dashboard")
            ) {
                // Header
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = if (isDark) 2.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Box(
                            modifier = Modifier
                                .clickable { onOpenProfile(ownerProfile.id) }
                                .padding(end = 10.dp)
                        ) {
                            MegaAvatar(
                                avatarResName = ownerProfile.avatarResName,
                                name = ownerProfile.name,
                                size = 46.dp,
                                isOwnProfileMedia = true
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MegaChat Insights",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Owner Dashboard • Auto-refresh 60s",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { scope.launch { refreshDashboard() } }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh insights")
                        }
                    }
                }

                if (loading && insights == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DeepPurplePrimary)
                    }
                } else {
                    val data = insights ?: OwnerInsightsResponse()
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Period Selector
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1 to "Today", 7 to "7 days", 30 to "30 days").forEach { (days, label) ->
                                    FilterChip(
                                        selected = periodDays == days,
                                        onClick = { periodDays = days },
                                        label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = DeepPurplePrimary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            if (!errorMsg.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(errorMsg.orEmpty(), color = InsightsRed, fontSize = 12.sp)
                            }
                        }

                        // Revenue Hero Card
                        item {
                            Surface(
                                color = DeepPurplePrimary,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activePage = OwnerInsightsPage.PAYMENTS }
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Revenue (Period / Total)", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = DobAgeHelper.formatPula(data.revenue_period),
                                            color = Color.White,
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "Total: ${DobAgeHelper.formatPula(data.revenue_total)}",
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(bottom = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = "${data.payments_verified_period} verified • ${data.payments_pending} pending (${DobAgeHelper.formatPula(data.payments_pending_amount)})",
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        // KPI Grid (all RPC fields)
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                KpiPairRow(
                                    KpiItem(
                                        "Total Peeps",
                                        "${if (hasLoadedUnifiedLists && allProfilesList.isNotEmpty()) unifiedAllPeeps.size else data.total_peeps}",
                                        DeepPurplePrimary
                                    ) {
                                        userFilter = UserFilterMode.ALL; userFilterArg = null; activePage = OwnerInsightsPage.USERS
                                    },
                                    KpiItem(
                                        "New Peeps",
                                        "${if (hasLoadedUnifiedLists && allProfilesList.isNotEmpty()) unifiedNewPeeps.size else data.new_peeps}",
                                        InsightsGreen
                                    ) {
                                        userFilter = UserFilterMode.NEW; userFilterArg = null; activePage = OwnerInsightsPage.USERS
                                    }
                                )
                                KpiPairRow(
                                    KpiItem(
                                        "Online Now",
                                        "${if (hasLoadedUnifiedLists && allProfilesList.isNotEmpty()) unifiedOnlineProfiles.size else data.online_now}",
                                        InsightsGreen
                                    ) {
                                        userFilter = UserFilterMode.ONLINE; userFilterArg = null; activePage = OwnerInsightsPage.USERS
                                    },
                                    KpiItem(
                                        "Premium Users",
                                        "${if (hasLoadedUnifiedLists && allProfilesList.isNotEmpty()) unifiedPremiumPeeps.size else data.premium_users}",
                                        DeepPurplePrimary
                                    ) {
                                        userFilter = UserFilterMode.PREMIUM; userFilterArg = null; activePage = OwnerInsightsPage.USERS
                                    }
                                )
                                KpiPairRow(
                                    KpiItem(
                                        "Posts",
                                        "${if (hasLoadedUnifiedLists) allPostsList.size else data.posts_period}",
                                        InsightsPurpleSoft
                                    ) {
                                        contentInitialTab = "posts"
                                        activePage = OwnerInsightsPage.CONTENT
                                    },
                                    KpiItem(
                                        "Stories",
                                        "${if (hasLoadedUnifiedLists) allStoriesList.size else data.stories_active}",
                                        InsightsPurpleSoft
                                    ) {
                                        contentInitialTab = "stories"
                                        activePage = OwnerInsightsPage.CONTENT
                                    }
                                )
                                KpiPairRow(
                                    KpiItem(
                                        "Waves",
                                        "${if (hasLoadedUnifiedLists) allWavesList.size else data.waves_period}",
                                        DeepPurplePrimary
                                    ) {
                                        activePage = OwnerInsightsPage.WAVES
                                    },
                                    KpiItem("Wave Followers", "${data.wave_followers}", DeepPurplePrimary) {
                                        activePage = OwnerInsightsPage.WAVES
                                    }
                                )
                                KpiPairRow(
                                    KpiItem("Messages", "${data.messages_period}", InsightsPurpleSoft) {},
                                    KpiItem("Mega AI Chats", "${data.mega_ai_chats_period}", InsightsPurpleSoft) {}
                                )
                                KpiPairRow(
                                    KpiItem("Calls", "${data.calls_period}", InsightsGreen) {},
                                    KpiItem("Missed Calls", "${data.missed_calls_period}", InsightsAmber) {}
                                )
                                KpiPairRow(
                                    KpiItem(
                                        "Live Streams",
                                        "${if (hasLoadedUnifiedLists) allLivesList.size else data.live_now}",
                                        InsightsRed
                                    ) {
                                        contentInitialTab = "live"
                                        activePage = OwnerInsightsPage.CONTENT
                                    },
                                    KpiItem(
                                        "Pending Reports",
                                        "${if (hasLoadedUnifiedLists) pendingReportsTotal else data.reports_pending}",
                                        InsightsRed
                                    ) {
                                        reportsInitialFilter = "pending"
                                        activePage = OwnerInsightsPage.REPORTS
                                    }
                                )
                                KpiPairRow(
                                    KpiItem(
                                        "Banned Users",
                                        "${if (hasLoadedUnifiedLists && allProfilesList.isNotEmpty()) unifiedBannedPeeps.size else data.banned_users}",
                                        InsightsRed
                                    ) {
                                        userFilter = UserFilterMode.BANNED; userFilterArg = null; activePage = OwnerInsightsPage.USERS
                                    },
                                    KpiItem(
                                        "Deleted Users",
                                        "${if (hasLoadedUnifiedLists && allProfilesList.isNotEmpty()) unifiedDeletedPeeps.size else data.deleted_users}",
                                        Color.Gray
                                    ) {
                                        userFilter = UserFilterMode.DELETED; userFilterArg = null; activePage = OwnerInsightsPage.USERS
                                    }
                                )
                                KpiPairRow(
                                    KpiItem("Warnings Sent", "$warningsTotal ($warningsUnread unread)", InsightsAmber) {
                                        warningsInitialTab = "warnings"
                                        activePage = OwnerInsightsPage.WARNINGS_APPEALS
                                    },
                                    KpiItem("Pending Appeals", "$appealsPending", if (appealsPending > 0) InsightsRed else InsightsGreen) {
                                        warningsInitialTab = "appeals_pending"
                                        activePage = OwnerInsightsPage.WARNINGS_APPEALS
                                    }
                                )
                                KpiPairRow(
                                    KpiItem("Official Forwards", "$officialForwardsTotal", DeepPurplePrimary) {
                                        activePage = OwnerInsightsPage.OFFICIAL_FORWARDS
                                    },
                                    KpiItem("Forwarded Posts", "${officialForwardsList.size}", InsightsPurpleSoft) {
                                        activePage = OwnerInsightsPage.OFFICIAL_FORWARDS
                                    }
                                )
                            }
                        }

                        // Quick Navigation Cards
                        item {
                            Text("Monitor & Moderation", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    InsightsNavRow(Icons.Filled.Payments, "Payments (P39)", "MyZaka verification history") {
                                        activePage = OwnerInsightsPage.PAYMENTS
                                    }
                                    InsightsNavRow(Icons.Filled.Waves, "Waves & Admins", "Inspect admins, followers & birthdates") {
                                        activePage = OwnerInsightsPage.WAVES
                                    }
                                    InsightsNavRow(Icons.Filled.Comment, "Comments Monitor", "Posts, waves & reported comments") {
                                        activePage = OwnerInsightsPage.COMMENTS
                                    }
                                    InsightsNavRow(Icons.Filled.VideoLibrary, "Posts, Stories & Live", "Inspect recent content & warn") {
                                        activePage = OwnerInsightsPage.CONTENT
                                    }
                                    InsightsNavRow(
                                        Icons.Filled.Flag,
                                        "All Reports",
                                        "${if (hasLoadedUnifiedLists) totalReportsCount else data.reports_pending} total • $pendingReportsTotal pending",
                                        badge = if (hasLoadedUnifiedLists) pendingReportsTotal else data.reports_pending
                                    ) {
                                        reportsInitialFilter = "all"
                                        activePage = OwnerInsightsPage.REPORTS
                                    }
                                    InsightsNavRow(Icons.Filled.Warning, "Warnings & Appeals", "Review apologies & MegaChat Go replies", badge = appealsPending) {
                                        warningsInitialTab = "appeals_pending"
                                        activePage = OwnerInsightsPage.WARNINGS_APPEALS
                                    }
                                }
                            }
                        }

                        // Signups Chart
                        item {
                            InsightsBarChartCard(
                                title = "Signups by Day",
                                labels = data.signups_by_day.map { it.date },
                                values = data.signups_by_day.map { it.count.toFloat() },
                                barColor = DeepPurplePrimary
                            )
                        }

                        // Activity Chart with selectable metric
                        item {
                            val actValues = data.activity_by_day.map { d ->
                                when (activityMetric) {
                                    "posts" -> d.posts.toFloat()
                                    "stories" -> d.stories.toFloat()
                                    "waves" -> d.waves.toFloat()
                                    "calls" -> d.calls.toFloat()
                                    "missed_calls" -> d.missed_calls.toFloat()
                                    "mega_ai" -> d.mega_ai_chats.toFloat()
                                    "reports" -> d.reports.toFloat()
                                    else -> d.messages.toFloat()
                                }
                            }
                            InsightsLineChartCard(
                                title = "Daily Activity",
                                labels = data.activity_by_day.map { it.date },
                                values = actValues,
                                lineColor = InsightsPurpleSoft,
                                headerExtra = {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    ) {
                                        listOf("messages", "posts", "stories", "waves", "calls", "missed_calls", "mega_ai", "reports").forEach { m ->
                                            FilterChip(
                                                selected = activityMetric == m,
                                                onClick = { activityMetric = m },
                                                label = { Text(m.replace('_', ' '), fontSize = 11.sp) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = DeepPurplePrimary,
                                                    selectedLabelColor = Color.White
                                                )
                                            )
                                        }
                                    }
                                }
                            )
                        }

                        // Revenue Chart
                        item {
                            InsightsBarChartCard(
                                title = "Daily Revenue (Pula)",
                                labels = data.activity_by_day.map { it.date },
                                values = data.activity_by_day.map { it.revenue.toFloat() },
                                barColor = InsightsGreen,
                                valueFormatter = { DobAgeHelper.formatPula(it.toDouble()) }
                            )
                        }

                        // Countries (unified with OwnerUsersListView COUNTRY filter)
                        item {
                            val countryRows = if (allProfilesList.isNotEmpty()) {
                                unifiedCountries
                            } else {
                                data.peeps_by_country.map { it.country to it.peeps }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Public, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Countries (${countryRows.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                    countryRows.forEach { (country, count) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    userFilter = UserFilterMode.COUNTRY
                                                    userFilterArg = country
                                                    activePage = OwnerInsightsPage.USERS
                                                }
                                                .padding(vertical = 8.dp, horizontal = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(country.ifBlank { "Unknown" }, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                            Text("$count peeps", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DeepPurplePrimary)
                                        }
                                    }
                                }
                            }
                        }

                        // Top Locations (unified with OwnerUsersListView LOCATION filter)
                        val locationRows = if (allProfilesList.isNotEmpty()) {
                            unifiedTopLocations
                        } else {
                            data.top_locations.map { it.location to it.peeps }
                        }
                        if (locationRows.isNotEmpty()) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Top Locations", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                        locationRows.forEach { (loc, count) ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        userFilter = UserFilterMode.LOCATION
                                                        userFilterArg = loc
                                                        activePage = OwnerInsightsPage.USERS
                                                    }
                                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(loc.ifBlank { "Unknown" }, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                                Text("$count peeps", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DeepPurplePrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Upcoming Birthdays (Next 5)
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                userFilter = UserFilterMode.BIRTHDAYS
                                                userFilterArg = null
                                                activePage = OwnerInsightsPage.USERS
                                            },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Cake, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Upcoming Birthdays", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text("See all", fontSize = 12.sp, color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                                    }
                                    if (upcomingBirthdays.isEmpty()) {
                                        Text("No birthdays available yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        upcomingBirthdays.forEach { (p, info) ->
                                            val (turningAge, daysUntil) = info
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenProfile(p.id) }
                                                    .padding(vertical = 4.dp)
                                            ) {
                                                MegaAvatar(avatarResName = p.avatar_url.orEmpty(), name = p.bestName(), size = 36.dp)
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    OwnerNameBadge(
                                                        name = p.bestName(),
                                                        isVerified = p.isEffectivelyVerified(),
                                                        isOwner = p.is_owner == true,
                                                        userId = p.id,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        badgeSize = 13.dp
                                                    )
                                                    Text(DobAgeHelper.formatShortDate(p.dob), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                StatusPill(
                                                    if (daysUntil == 0L) "Today • $turningAge!" else "In ${daysUntil}d ($turningAge)",
                                                    DeepPurplePrimary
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

    // Shared Owner Warning Sheet
    warningTarget?.let { target ->
        OwnerSendWarningSheet(
            ownerUserId = ownerProfile.id,
            targetUserId = target.userId,
            targetName = target.name,
            targetUsername = target.username,
            targetAvatarUrl = target.avatarUrl,
            targetDob = target.dob,
            targetIsVerified = target.isVerified,
            targetIsOwner = target.isOwner,
            contextType = target.contextType,
            contextLabel = target.contextLabel,
            contextId = target.contextId,
            waveId = target.waveId,
            waveName = target.waveName,
            reportId = target.reportId,
            onDismiss = { warningTarget = null },
            onWarningSent = {
                warningTarget = null
                scope.launch { refreshDashboard() }
            }
        )
    }
}

private data class KpiItem(
    val label: String,
    val value: String,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
private fun KpiPairRow(left: KpiItem, right: KpiItem) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KpiCard(left, Modifier.weight(1f))
        KpiCard(right, Modifier.weight(1f))
    }
}

@Composable
private fun KpiCard(item: KpiItem, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier.clickable { item.onClick() }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(item.label, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(4.dp))
            Text(item.value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = item.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun InsightsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: Int = 0,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(DeepPurplePrimary.copy(alpha = 0.12f))
        ) {
            Icon(icon, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(19.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (badge > 0) {
            Surface(color = InsightsRed, shape = CircleShape) {
                Text(
                    text = if (badge > 99) "99+" else "$badge",
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
