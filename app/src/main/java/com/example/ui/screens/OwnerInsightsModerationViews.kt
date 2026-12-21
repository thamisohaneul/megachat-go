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
import com.example.data.str
import com.example.network.OwnerInsightsApi
import com.example.network.SupabaseClient
import com.example.network.SupabaseProfileRow
import com.example.security.ImpersonationReportRow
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
    onLoadProfiles: suspend (List<String>) -> Unit,
    onSelectWave: (OwnerWaveRow) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    var waves by remember { mutableStateOf<List<OwnerWaveRow>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var hasMore by remember { mutableStateOf(false) }

    fun load(reset: Boolean) {
        scope.launch {
            if (reset) loading = true
            val batch = OwnerInsightsApi.fetchOwnerWaves(100, if (reset) 0 else waves.size)
            waves = if (reset) batch else (waves + batch).distinctBy { it.wave_id }
            hasMore = batch.size >= 100
            onLoadProfiles(batch.mapNotNull { it.admin_id })
            loading = false
        }
    }
    LaunchedEffect(Unit) { load(true) }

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
    profileCache: Map<String, SupabaseProfileRow>,
    onLoadProfiles: suspend (List<String>) -> Unit,
    onOpenProfile: (String) -> Unit,
    onWarnUser: (WarningTargetInfo) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    var followerIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var waveReports by remember { mutableStateOf<List<UniversalReportRow>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(wave.wave_id) {
        scope.launch {
            loading = true
            wave.admin_id?.let { onLoadProfiles(listOf(it)) }
            followerIds = OwnerInsightsApi.fetchWaveFollowerIds(wave.wave_id, 100)
            onLoadProfiles(followerIds)
            waveReports = OwnerInsightsApi.fetchAllUniversalReports(100, 0)
                .filter { it.wave_id == wave.wave_id }
            loading = false
        }
    }

    val admin = wave.admin_id?.let { profileCache[it] }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        InsightsSubScreenTopBar(
            title = wave.wave_name,
            subtitle = "Wave Monitor • ${wave.subscribers_count ?: 0} followers",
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
                        Text("Wave Admin", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DeepPurplePrimary)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { admin?.id?.let(onOpenProfile) }
                        ) {
                            MegaAvatar(
                                avatarResName = admin?.avatar_url.orEmpty(),
                                name = admin?.bestName() ?: wave.admin_full_name ?: "Admin",
                                size = 46.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                OwnerNameBadge(
                                    name = admin?.bestName() ?: wave.admin_full_name ?: "Admin",
                                    isVerified = admin?.isEffectivelyVerified() == true,
                                    isOwner = admin?.is_owner == true,
                                    handle = admin?.bestHandle() ?: wave.admin_username,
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
                            if (wave.admin_id != null && wave.admin_id != ownerUserId && admin?.is_owner != true) {
                                Button(
                                    onClick = {
                                        onWarnUser(
                                            WarningTargetInfo(
                                                userId = wave.admin_id,
                                                name = admin?.bestName() ?: wave.admin_full_name ?: "Admin",
                                                username = admin?.bestHandle() ?: wave.admin_username.orEmpty(),
                                                avatarUrl = admin?.avatar_url,
                                                dob = admin?.dob,
                                                isVerified = admin?.isEffectivelyVerified() == true,
                                                isOwner = admin?.is_owner == true,
                                                contextType = "wave_admin",
                                                contextLabel = "Wave admin (${wave.wave_name})",
                                                contextId = wave.wave_id,
                                                waveId = wave.wave_id,
                                                waveName = wave.wave_name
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
                        if (!wave.wave_info.isNullOrBlank()) {
                            Text(wave.wave_info, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "${wave.posts_count ?: 0} posts • ${waveReports.size} reports • Created ${DobAgeHelper.formatTimestamp(wave.created_at)}",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
    onLoadProfiles: suspend (List<String>) -> Unit,
    onOpenProfile: (String) -> Unit,
    onWarnUser: (WarningTargetInfo) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var filter by remember { mutableStateOf("all") }
    var universalReports by remember { mutableStateOf<List<UniversalReportRow>>(emptyList()) }
    var impersonationReports by remember { mutableStateOf<List<ImpersonationReportRow>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    fun load() {
        scope.launch {
            loading = true
            universalReports = OwnerInsightsApi.fetchAllUniversalReports(100, 0)
            impersonationReports = SupabaseClient.fetchOwnerImpersonationReports()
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
    LaunchedEffect(Unit) { load() }

    val filteredUniversal = remember(universalReports, filter) {
        when (filter) {
            "all" -> universalReports
            "impersonation" -> emptyList()
            else -> universalReports.filter { it.report_type.equals(filter, true) }
        }
    }
    val showImpersonation = filter == "all" || filter == "impersonation"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        InsightsSubScreenTopBar(
            title = "All Reports",
            subtitle = "${filteredUniversal.size + (if (showImpersonation) impersonationReports.size else 0)} reports",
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
            listOf("all", "chat", "story", "post", "wave", "wave_post", "comment", "profile", "live", "impersonation").forEach { key ->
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
                    items(impersonationReports, key = { "imp_${it.id}" }) { imp ->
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
    onLoadProfiles: suspend (List<String>) -> Unit,
    onOpenProfile: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf("appeals_pending") }
    var warnings by remember { mutableStateOf<List<UserWarningRow>>(emptyList()) }
    var appeals by remember { mutableStateOf<List<WarningAppealRow>>(emptyList()) }
    var replyDrafts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }

    fun load() {
        scope.launch {
            loading = true
            warnings = OwnerInsightsApi.fetchAllUserWarnings(100, 0)
            appeals = OwnerInsightsApi.fetchAllWarningAppeals(100, 0)
            onLoadProfiles((warnings.map { it.user_id } + appeals.map { it.user_id }).distinct())
            loading = false
        }
    }
    LaunchedEffect(Unit) { load() }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        InsightsSubScreenTopBar(
            title = "Warnings & Appeals",
            subtitle = "${appeals.count { it.status.equals("pending", true) }} pending appeals",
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
                    if (filteredAppeals.isEmpty()) {
                        item {
                            Text("No appeals in this view.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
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
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Warning: ${linkedWarning.warning_text}",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                                Text(ap.message, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                OutlinedTextField(
                                    value = draft,
                                    onValueChange = { txt -> replyDrafts = replyDrafts + (ap.id to txt) },
                                    label = { Text("Owner reply") },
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
                                                    onFailure = { Toast.makeText(context, it.message ?: "Failed", Toast.LENGTH_SHORT).show() }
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
                                                    onFailure = { Toast.makeText(context, it.message ?: "Failed", Toast.LENGTH_SHORT).show() }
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
                                                    onFailure = { Toast.makeText(context, it.message ?: "Failed", Toast.LENGTH_SHORT).show() }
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
