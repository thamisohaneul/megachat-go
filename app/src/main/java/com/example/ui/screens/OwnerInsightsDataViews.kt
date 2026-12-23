package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DobAgeHelper
import com.example.data.OwnerLiveStreamRow
import com.example.data.OwnerP39PaymentRow
import com.example.data.OwnerPostRow
import com.example.data.OwnerStoryRow
import com.example.data.isReceiverProfileOnline
import com.example.network.OfficialChannelApi
import com.example.network.OwnerInsightsApi
import com.example.network.SupabaseProfileRow
import com.example.ui.components.MegaAvatar
import com.example.ui.components.OwnerNameBadge
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit

internal val InsightsGreen = Color(0xFF16A34A)
internal val InsightsAmber = Color(0xFFD97706)
internal val InsightsRed = Color(0xFFDC2626)
internal val InsightsPurpleSoft = Color(0xFF7C3AED)

enum class OwnerInsightsPage {
    DASHBOARD,
    USERS,
    PAYMENTS,
    CONTENT,
    WAVES,
    WAVE_MONITOR,
    COMMENTS,
    REPORTS,
    WARNINGS_APPEALS,
    OFFICIAL_FORWARDS
}

enum class UserFilterMode(val label: String) {
    ALL("All Peeps"),
    NEW("New"),
    ONLINE("Online"),
    PREMIUM("Premium"),
    BANNED("Banned"),
    DELETED("Deleted"),
    COUNTRY("Country"),
    LOCATION("Location"),
    BIRTHDAYS("Birthdays")
}

data class WarningTargetInfo(
    val userId: String,
    val name: String,
    val username: String,
    val avatarUrl: String?,
    val dob: String?,
    val isVerified: Boolean,
    val isOwner: Boolean,
    val contextType: String,
    val contextLabel: String,
    val contextId: String? = null,
    val waveId: String? = null,
    val waveName: String? = null,
    val reportId: String? = null
)

internal fun SupabaseProfileRow.bestName(): String {
    val combined = listOfNotNull(first_name, last_name).joinToString(" ").trim()
    return full_name?.takeIf { it.isNotBlank() }
        ?: display_name?.takeIf { it.isNotBlank() }
        ?: combined.ifBlank { username?.takeIf { it.isNotBlank() } ?: "User" }
}

internal fun SupabaseProfileRow.bestHandle(): String {
    val raw = username?.trim().orEmpty().trimStart('@')
    return if (raw.isNotBlank()) "@$raw" else ""
}

internal fun SupabaseProfileRow.isEffectivelyVerified(): Boolean {
    if (is_owner == true) return true
    if (is_verified == true || verified == true) {
        val until = verified_until?.trim().orEmpty()
        if (until.isBlank() || until.equals("null", true)) return true
        val parsed = runCatching { Instant.parse(until) }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(until).toInstant() }.getOrNull()
        return parsed == null || parsed.isAfter(Instant.now())
    }
    return false
}

internal fun SupabaseProfileRow.isActivelyBanned(): Boolean {
    if (is_banned != true) return false
    val until = banned_until?.trim().orEmpty()
    if (until.isBlank() || until.equals("null", true)) return true
    val parsed = runCatching { Instant.parse(until) }.getOrNull()
        ?: runCatching { OffsetDateTime.parse(until).toInstant() }.getOrNull()
    return parsed == null || parsed.isAfter(Instant.now())
}

/**
 * Single source of truth for Online Now count and Online Users list in MegaChat Insights.
 * Excludes deleted rows and the official @megachat-go account; treats is_online/last_seen consistently.
 */
internal fun SupabaseProfileRow.isInsightsOnlineUser(): Boolean {
    if (is_deleted == true) return false
    if (is_official == true || OfficialChannelApi.isOfficialUsername(username)) return false
    return isReceiverProfileOnline(is_online, last_seen_text)
}

internal fun computeUnifiedOnlineProfiles(profiles: List<SupabaseProfileRow>): List<SupabaseProfileRow> {
    return profiles
        .distinctBy { it.id }
        .filter { it.isInsightsOnlineUser() }
}

/**
 * Single source of truth for non-official profiles in MegaChat Insights (distinct by id).
 */
internal fun computeInsightsNonOfficialProfiles(profiles: List<SupabaseProfileRow>): List<SupabaseProfileRow> {
    return profiles
        .distinctBy { it.id }
        .filterNot { it.is_official == true || OfficialChannelApi.isOfficialUsername(it.username) }
}

/**
 * Single source of truth for every tappable Insights user KPI card and OwnerUsersListView.
 * Guarantees card count == list size across All, New, Online, Premium, Banned, Deleted, Country, Location, Birthdays.
 */
internal fun computeInsightsUsersList(
    profiles: List<SupabaseProfileRow>,
    filterMode: UserFilterMode,
    filterArg: String? = null,
    periodDays: Int = 7
): List<SupabaseProfileRow> {
    val cutoff = Instant.now().minus(periodDays.toLong(), ChronoUnit.DAYS)
    val nonOfficial = computeInsightsNonOfficialProfiles(profiles)
    return when (filterMode) {
        UserFilterMode.ALL -> nonOfficial.filter { it.is_deleted != true }
        UserFilterMode.NEW -> nonOfficial.filter { p ->
            p.is_deleted != true && run {
                val ca = runCatching { Instant.parse(p.created_at) }.getOrNull()
                    ?: runCatching { OffsetDateTime.parse(p.created_at).toInstant() }.getOrNull()
                ca != null && !ca.isBefore(cutoff)
            }
        }
        UserFilterMode.ONLINE -> computeUnifiedOnlineProfiles(nonOfficial)
        UserFilterMode.PREMIUM -> nonOfficial.filter { it.is_deleted != true && it.isEffectivelyVerified() }
        UserFilterMode.BANNED -> nonOfficial.filter { it.is_deleted != true && it.isActivelyBanned() }
        UserFilterMode.DELETED -> nonOfficial.filter { it.is_deleted == true }
        UserFilterMode.COUNTRY -> nonOfficial.filter { p ->
            p.is_deleted != true &&
                (filterArg.isNullOrBlank() || p.country.orEmpty().trim().equals(filterArg.trim(), ignoreCase = true))
        }
        UserFilterMode.LOCATION -> nonOfficial.filter { p ->
            p.is_deleted != true &&
                (filterArg.isNullOrBlank() || p.location.orEmpty().trim().equals(filterArg.trim(), ignoreCase = true))
        }
        UserFilterMode.BIRTHDAYS -> nonOfficial
            .filter { it.is_deleted != true && DobAgeHelper.nextBirthdayInfo(it.dob) != null }
            .sortedBy { DobAgeHelper.nextBirthdayInfo(it.dob)?.second ?: Long.MAX_VALUE }
    }
}

internal fun computeInsightsCountries(profiles: List<SupabaseProfileRow>): List<Pair<String, Int>> {
    return computeInsightsNonOfficialProfiles(profiles)
        .filter { it.is_deleted != true }
        .groupBy { it.country.orEmpty().trim().ifBlank { "Unknown" } }
        .filterKeys { !it.equals("Unknown", ignoreCase = true) }
        .map { (country, rows) -> country to rows.size }
        .sortedByDescending { it.second }
}

internal fun computeInsightsTopLocations(profiles: List<SupabaseProfileRow>): List<Pair<String, Int>> {
    return computeInsightsNonOfficialProfiles(profiles)
        .filter { it.is_deleted != true && !it.location.isNullOrBlank() }
        .groupBy { it.location.orEmpty().trim() }
        .map { (loc, rows) -> loc to rows.size }
        .sortedByDescending { it.second }
        .take(10)
}

@Composable
internal fun InsightsSubScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isDark) 2.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onRefresh != null) {
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Refresh",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
internal fun InsightsSearchField(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = { Text(placeholder, fontSize = 13.sp) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                }
            }
        },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = DeepPurplePrimary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    )
}

@Composable
internal fun InsightsBarChartCard(
    title: String,
    labels: List<String>,
    values: List<Float>,
    barColor: Color = DeepPurplePrimary,
    valueFormatter: (Float) -> String = { it.toInt().toString() }
) {
    var selectedIdx by remember(labels, values) { mutableIntStateOf(if (values.isNotEmpty()) values.lastIndex else -1) }
    val isDark = LocalIsDarkTheme.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selectedIdx in values.indices && selectedIdx in labels.indices) {
                    Surface(
                        color = barColor.copy(alpha = if (isDark) 0.25f else 0.12f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "${labels[selectedIdx].takeLast(5)}: ${valueFormatter(values[selectedIdx])}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFE9D5FF) else barColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (values.isEmpty()) {
                Text(
                    text = "No chart data for this period.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .pointerInput(values) {
                            detectTapGestures { offset ->
                                val step = size.width / values.size.toFloat()
                                val idx = (offset.x / step).toInt().coerceIn(0, values.lastIndex)
                                selectedIdx = idx
                            }
                        }
                ) {
                    val slotW = size.width / values.size.toFloat()
                    val barW = (slotW * 0.58f).coerceIn(6f, 44f)
                    drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2f)
                    drawLine(gridColor, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = 1f)
                    values.forEachIndexed { idx, v ->
                        val ratio = (v / maxVal).coerceIn(0f, 1f)
                        val barH = (size.height - 10f) * ratio
                        val x = idx * slotW + (slotW - barW) / 2f
                        val y = size.height - barH
                        drawRoundRect(
                            color = if (idx == selectedIdx) barColor else barColor.copy(alpha = 0.55f),
                            topLeft = Offset(x, y.coerceAtMost(size.height - 4f)),
                            size = Size(barW, barH.coerceAtLeast(4f)),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = labels.firstOrNull()?.takeLast(5).orEmpty(),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tap a bar to inspect",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = labels.lastOrNull()?.takeLast(5).orEmpty(),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun InsightsLineChartCard(
    title: String,
    labels: List<String>,
    values: List<Float>,
    lineColor: Color = InsightsPurpleSoft,
    valueFormatter: (Float) -> String = { it.toInt().toString() },
    headerExtra: (@Composable () -> Unit)? = null
) {
    var selectedIdx by remember(labels, values) { mutableIntStateOf(if (values.isNotEmpty()) values.lastIndex else -1) }
    val isDark = LocalIsDarkTheme.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selectedIdx in values.indices && selectedIdx in labels.indices) {
                    Surface(
                        color = lineColor.copy(alpha = if (isDark) 0.25f else 0.12f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "${labels[selectedIdx].takeLast(5)}: ${valueFormatter(values[selectedIdx])}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFE9D5FF) else lineColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            if (headerExtra != null) {
                Spacer(modifier = Modifier.height(8.dp))
                headerExtra()
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (values.isEmpty()) {
                Text(
                    text = "No activity data yet.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
                val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .pointerInput(values) {
                            detectTapGestures { offset ->
                                if (values.size == 1) {
                                    selectedIdx = 0
                                } else {
                                    val step = size.width / (values.size - 1).toFloat()
                                    selectedIdx = (offset.x / step + 0.5f).toInt().coerceIn(0, values.lastIndex)
                                }
                            }
                        }
                ) {
                    drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2f)
                    drawLine(gridColor, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = 1f)
                    val pts = values.mapIndexed { idx, v ->
                        val x = if (values.size == 1) size.width / 2f else idx * (size.width / (values.size - 1).toFloat())
                        val ratio = (v / maxVal).coerceIn(0f, 1f)
                        val y = (size.height - 14f) * (1f - ratio) + 6f
                        Offset(x, y)
                    }
                    if (pts.size > 1) {
                        val path = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                        }
                        drawPath(path, color = lineColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
                    }
                    pts.forEachIndexed { idx, pt ->
                        drawCircle(
                            color = if (idx == selectedIdx) lineColor else lineColor.copy(alpha = 0.7f),
                            radius = if (idx == selectedIdx) 10f else 5f,
                            center = pt
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(labels.firstOrNull()?.takeLast(5).orEmpty(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Tap a point to inspect", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(labels.lastOrNull()?.takeLast(5).orEmpty(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun OwnerUsersListView(
    ownerUserId: String,
    initialFilter: UserFilterMode,
    filterArg: String?,
    periodDays: Int,
    warningCountsByUser: Map<String, Int>,
    sharedProfiles: List<SupabaseProfileRow> = emptyList(),
    onProfilesUpdated: (List<SupabaseProfileRow>) -> Unit = {},
    onOpenProfile: (String) -> Unit,
    onWarnUser: (WarningTargetInfo) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    var filterMode by remember(initialFilter) { mutableStateOf(initialFilter) }
    var search by remember { mutableStateOf("") }
    var allProfiles by remember(sharedProfiles.isNotEmpty()) {
        mutableStateOf(sharedProfiles.distinctBy { it.id })
    }
    var loading by remember { mutableStateOf(sharedProfiles.isEmpty()) }
    var hasMore by remember { mutableStateOf(false) }

    fun load(reset: Boolean) {
        scope.launch {
            if (reset && allProfiles.isEmpty()) loading = true
            val merged = OwnerInsightsApi.fetchAllOwnerProfiles()
            if (merged.isNotEmpty()) {
                allProfiles = merged.distinctBy { it.id }
                onProfilesUpdated(allProfiles)
            }
            hasMore = false
            loading = false
        }
    }
    LaunchedEffect(Unit) {
        if (sharedProfiles.isEmpty()) {
            load(true)
        } else {
            allProfiles = sharedProfiles.distinctBy { it.id }
            loading = false
        }
    }

    val filtered = remember(allProfiles, filterMode, filterArg, search, periodDays) {
        val base = computeInsightsUsersList(
            profiles = allProfiles,
            filterMode = filterMode,
            filterArg = filterArg,
            periodDays = periodDays
        )
        val q = search.trim().lowercase()
        if (q.isBlank()) base else base.filter {
            it.bestName().lowercase().contains(q) ||
                it.username.orEmpty().lowercase().contains(q) ||
                it.country.orEmpty().lowercase().contains(q) ||
                it.location.orEmpty().lowercase().contains(q)
        }
    }

    val titleText = when {
        filterMode == UserFilterMode.COUNTRY && !filterArg.isNullOrBlank() -> "Peeps • $filterArg"
        filterMode == UserFilterMode.LOCATION && !filterArg.isNullOrBlank() -> "Peeps • $filterArg"
        else -> filterMode.label
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        InsightsSubScreenTopBar(
            title = titleText,
            subtitle = "${filtered.size} shown",
            onBack = onBack,
            onRefresh = { load(true) }
        )
        InsightsSearchField(query = search, placeholder = "Search name, @username, country...", onQueryChange = { search = it })
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UserFilterMode.entries.forEach { mode ->
                FilterChip(
                    selected = filterMode == mode,
                    onClick = { filterMode = mode },
                    label = { Text(mode.label, fontSize = 12.sp) },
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
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { p ->
                    val warnCount = warningCountsByUser[p.id] ?: 0
                    val bday = if (filterMode == UserFilterMode.BIRTHDAYS) DobAgeHelper.nextBirthdayInfo(p.dob) else null
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenProfile(p.id) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            MegaAvatar(
                                avatarResName = p.avatar_url.orEmpty(),
                                name = p.bestName(),
                                size = 46.dp,
                                isOnline = p.isInsightsOnlineUser()
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                OwnerNameBadge(
                                    name = p.bestName(),
                                    isVerified = p.isEffectivelyVerified(),
                                    isOwner = p.is_owner == true,
                                    handle = p.bestHandle(),
                                    userId = p.id,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    badgeSize = 15.dp
                                )
                                Text(
                                    text = listOfNotNull(
                                        p.bestHandle().takeIf { it.isNotBlank() },
                                        p.country?.takeIf { it.isNotBlank() },
                                        p.location?.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ").ifBlank { "No location" },
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = DobAgeHelper.formatBirthdateWithAge(p.dob) +
                                        (bday?.let { (age, days) ->
                                            if (days == 0L) " • Today turns $age!" else " • In ${days}d (turns $age)"
                                        }.orEmpty()),
                                    fontSize = 11.5.sp,
                                    color = if (bday != null) DeepPurplePrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                                    if (p.isActivelyBanned()) StatusPill("Banned", InsightsRed)
                                    if (p.is_deleted == true) StatusPill("Deleted", Color.Gray)
                                    if (warnCount > 0) StatusPill("$warnCount warn", InsightsAmber)
                                }
                            }
                            if (p.id != ownerUserId && p.is_owner != true && p.is_deleted != true) {
                                IconButton(
                                    onClick = {
                                        onWarnUser(
                                            WarningTargetInfo(
                                                userId = p.id,
                                                name = p.bestName(),
                                                username = p.bestHandle(),
                                                avatarUrl = p.avatar_url,
                                                dob = p.dob,
                                                isVerified = p.isEffectivelyVerified(),
                                                isOwner = p.is_owner == true,
                                                contextType = "profile",
                                                contextLabel = "User profile",
                                                contextId = p.id
                                            )
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = "Send warning",
                                        tint = InsightsAmber
                                    )
                                }
                            }
                        }
                    }
                }
                if (hasMore) {
                    item {
                        OutlinedButton(
                            onClick = { load(false) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Load more peeps", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OwnerPaymentsListView(
    profileCache: Map<String, SupabaseProfileRow>,
    onLoadProfiles: suspend (List<String>) -> Unit,
    onOpenProfile: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    var payments by remember { mutableStateOf<List<OwnerP39PaymentRow>>(emptyList()) }
    var statusFilter by remember { mutableStateOf("all") }
    var search by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var hasMore by remember { mutableStateOf(false) }

    fun load(reset: Boolean) {
        scope.launch {
            if (reset) loading = true
            val batch = OwnerInsightsApi.fetchOwnerP39Payments(limit = 100, offset = if (reset) 0 else payments.size)
            payments = if (reset) batch else (payments + batch).distinctBy { it.id }
            hasMore = batch.size >= 100
            onLoadProfiles(batch.map { it.user_id })
            loading = false
        }
    }
    LaunchedEffect(Unit) { load(true) }

    val filtered = remember(payments, statusFilter, search, profileCache) {
        val q = search.trim().lowercase()
        payments.filter { pay ->
            (statusFilter == "all" || pay.status.equals(statusFilter, true)) &&
                (q.isBlank() || pay.phone.lowercase().contains(q) ||
                    pay.user_email.orEmpty().lowercase().contains(q) ||
                    profileCache[pay.user_id]?.bestName().orEmpty().lowercase().contains(q))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        InsightsSubScreenTopBar(
            title = "P39 Payments",
            subtitle = "MyZaka verification ledger (read-only)",
            onBack = onBack,
            onRefresh = { load(true) }
        )
        InsightsSearchField(query = search, placeholder = "Search phone, email, user...", onQueryChange = { search = it })
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("all" to "All", "verified" to "Verified", "pending" to "Pending", "expired" to "Expired").forEach { (k, label) ->
                FilterChip(
                    selected = statusFilter == k,
                    onClick = { statusFilter = k },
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
            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { pay ->
                    val p = profileCache[pay.user_id]
                    val isVerified = pay.status.equals("verified", true)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (pay.user_id.isNotBlank()) onOpenProfile(pay.user_id) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                            MegaAvatar(
                                avatarResName = p?.avatar_url.orEmpty(),
                                name = p?.bestName() ?: pay.user_email ?: "User",
                                size = 44.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                OwnerNameBadge(
                                    name = p?.bestName() ?: pay.user_email ?: "User",
                                    isVerified = p?.isEffectivelyVerified() == true,
                                    isOwner = p?.is_owner == true,
                                    handle = p?.bestHandle(),
                                    userId = pay.user_id,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    badgeSize = 14.dp
                                )
                                Text(
                                    text = "Phone: ${pay.phone.ifBlank { "—" }}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DobAgeHelper.formatTimestamp(pay.verified_at ?: pay.created_at),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = DobAgeHelper.formatPula(pay.amount),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isVerified) InsightsGreen else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusPill(
                                    label = pay.status.replaceFirstChar { it.uppercase() },
                                    color = if (isVerified) InsightsGreen else if (pay.status.equals("pending", true)) InsightsAmber else Color.Gray
                                )
                            }
                        }
                    }
                }
                if (hasMore) {
                    item {
                        OutlinedButton(onClick = { load(false) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("Load more payments", color = DeepPurplePrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OwnerContentListView(
    ownerUserId: String,
    profileCache: Map<String, SupabaseProfileRow>,
    initialTab: String = "posts",
    sharedPosts: List<OwnerPostRow> = emptyList(),
    sharedStories: List<OwnerStoryRow> = emptyList(),
    sharedLives: List<OwnerLiveStreamRow> = emptyList(),
    onLoadProfiles: suspend (List<String>) -> Unit,
    onOpenProfile: (String) -> Unit,
    onWarnUser: (WarningTargetInfo) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()
    var tab by remember(initialTab) { mutableStateOf(initialTab) }
    var posts by remember(sharedPosts) { mutableStateOf(sharedPosts.distinctBy { it.id }) }
    var stories by remember(sharedStories) { mutableStateOf(sharedStories.distinctBy { it.id }) }
    var lives by remember(sharedLives) { mutableStateOf(sharedLives.distinctBy { it.id }) }
    var loading by remember { mutableStateOf(false) }

    fun load(force: Boolean = false) {
        scope.launch {
            loading = force || when (tab) {
                "posts" -> posts.isEmpty()
                "stories" -> stories.isEmpty()
                else -> lives.isEmpty()
            }
            when (tab) {
                "posts" -> {
                    if (force || posts.isEmpty()) {
                        posts = OwnerInsightsApi.fetchOwnerPosts(100, 0).distinctBy { it.id }
                    }
                    onLoadProfiles(posts.mapNotNull { it.user_id ?: it.author_id })
                }
                "stories" -> {
                    if (force || stories.isEmpty()) {
                        stories = OwnerInsightsApi.fetchOwnerStories(100, 0).distinctBy { it.id }
                    }
                    onLoadProfiles(stories.mapNotNull { it.user_id })
                }
                "live" -> {
                    if (force || lives.isEmpty()) {
                        lives = OwnerInsightsApi.fetchOwnerLiveStreams(100, 0).distinctBy { it.id }
                    }
                    onLoadProfiles(lives.mapNotNull { it.host_id ?: it.user_id })
                }
            }
            loading = false
        }
    }
    LaunchedEffect(tab) { load(force = false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        InsightsSubScreenTopBar(
            title = "Content Monitor",
            subtitle = when (tab) {
                "posts" -> "${posts.size} posts"
                "stories" -> "${stories.size} stories"
                else -> "${lives.size} live streams"
            },
            onBack = onBack,
            onRefresh = { load(force = true) }
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("posts" to "Posts", "stories" to "Stories", "live" to "Live").forEach { (k, label) ->
                FilterChip(
                    selected = tab == k,
                    onClick = { tab = k },
                    label = { Text(label) },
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
            LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (tab) {
                    "posts" -> items(posts, key = { it.id }) { post ->
                        val uid = post.user_id ?: post.author_id.orEmpty()
                        val p = profileCache[uid]
                        ContentRowCard(
                            author = p,
                            authorId = uid,
                            body = (post.content ?: post.caption).orEmpty().ifBlank { "(Media post)" },
                            meta = "${DobAgeHelper.formatTimestamp(post.created_at)} • ${post.likes_count ?: 0} likes • ${post.comments_count ?: 0} comments",
                            ownerUserId = ownerUserId,
                            contextType = "post",
                            contextId = post.id,
                            onOpenProfile = onOpenProfile,
                            onWarnUser = onWarnUser
                        )
                    }
                    "stories" -> items(stories, key = { it.id }) { story ->
                        val uid = story.user_id.orEmpty()
                        val p = profileCache[uid]
                        ContentRowCard(
                            author = p,
                            authorId = uid,
                            body = story.caption.orEmpty().ifBlank { "(${story.media_type ?: "Story"})" },
                            meta = "Posted ${DobAgeHelper.formatTimestamp(story.created_at)}",
                            ownerUserId = ownerUserId,
                            contextType = "story",
                            contextId = story.id,
                            onOpenProfile = onOpenProfile,
                            onWarnUser = onWarnUser
                        )
                    }
                    "live" -> items(lives, key = { it.id }) { live ->
                        val uid = live.host_id ?: live.user_id.orEmpty()
                        val p = profileCache[uid]
                        ContentRowCard(
                            author = p,
                            authorId = uid,
                            body = live.title.orEmpty().ifBlank { "Live stream (${live.status ?: "ended"})" },
                            meta = "${live.status ?: "unknown"} • ${live.viewer_count ?: 0} viewers • ${DobAgeHelper.formatTimestamp(live.started_at ?: live.created_at)}",
                            ownerUserId = ownerUserId,
                            contextType = "live",
                            contextId = live.id,
                            onOpenProfile = onOpenProfile,
                            onWarnUser = onWarnUser
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContentRowCard(
    author: SupabaseProfileRow?,
    authorId: String,
    body: String,
    meta: String,
    ownerUserId: String,
    contextType: String,
    contextId: String,
    onOpenProfile: (String) -> Unit,
    onWarnUser: (WarningTargetInfo) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MegaAvatar(
                    avatarResName = author?.avatar_url.orEmpty(),
                    name = author?.bestName() ?: "User",
                    size = 36.dp,
                    modifier = Modifier.clickable { if (authorId.isNotBlank()) onOpenProfile(authorId) }
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    OwnerNameBadge(
                        name = author?.bestName() ?: "User",
                        isVerified = author?.isEffectivelyVerified() == true,
                        isOwner = author?.is_owner == true,
                        handle = author?.bestHandle(),
                        userId = authorId,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        badgeSize = 14.dp
                    )
                    Text(meta, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (authorId.isNotBlank() && authorId != ownerUserId && author?.is_owner != true) {
                    IconButton(
                        onClick = {
                            onWarnUser(
                                WarningTargetInfo(
                                    userId = authorId,
                                    name = author?.bestName() ?: "User",
                                    username = author?.bestHandle().orEmpty(),
                                    avatarUrl = author?.avatar_url,
                                    dob = author?.dob,
                                    isVerified = author?.isEffectivelyVerified() == true,
                                    isOwner = author?.is_owner == true,
                                    contextType = contextType,
                                    contextLabel = contextType.replaceFirstChar { it.uppercase() },
                                    contextId = contextId
                                )
                            )
                        }
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = "Warn author", tint = InsightsAmber)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun StatusPill(label: String, color: Color) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        color = color.copy(alpha = if (isDark) 0.22f else 0.12f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) color.copy(alpha = 0.95f) else color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}
