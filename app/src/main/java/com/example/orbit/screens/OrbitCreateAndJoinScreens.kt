package com.example.orbit.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orbit.OrbitApi
import com.example.orbit.OrbitController
import com.example.orbit.OrbitGuestPrefs
import com.example.orbit.OrbitHostSettings
import com.example.orbit.OrbitInviteCodeHelper
import com.example.orbit.OrbitLivePrivateEntry
import com.example.orbit.OrbitMediaMetadata
import com.example.orbit.OrbitMegaChatPostApi
import com.example.orbit.OrbitRoom
import com.example.orbit.OrbitThemeCatalog
import com.example.orbit.OrbitThemeSpec
import com.example.orbit.components.AnimatedOrbitIcon
import com.example.orbit.components.ORBIT_RING_BLUE
import com.example.orbit.components.ORBIT_RING_PURPLE
import com.example.orbit.components.OrbitAddMediaSheet
import com.example.orbit.components.OrbitAddMediaTab
import com.example.orbit.components.OrbitBackdrop
import com.example.orbit.components.OrbitFirstTimeLearningBubbleHost
import com.example.orbit.components.OrbitPlanetPreview
import com.example.orbit.components.OrbitRingAnchorRegistry
import com.example.orbit.components.OrbitRingSurfacePriority
import com.example.orbit.components.OrbitThemePickerSheet
import com.example.orbit.components.orbitLiveRingAnchor
import com.example.orbit.components.orbitPressScaleClickable
import com.example.orbit.components.rememberOrbitAnimationsEnabled
import com.example.orbit.formatOrbitElapsedDuration
import com.example.orbit.friendlyOrbitError
import com.example.orbit.normalizeOrbitPeerId
import com.example.orbit.orbitSourceDisplayLabel
import com.example.ui.components.MegaAvatar
import kotlinx.coroutines.launch

data class OrbitPeerChoice(
    val userId: String,
    val chatId: String,
    val name: String,
    val handle: String,
    val avatarUrl: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrbitChooserSheet(
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    ongoingPrivateCount: Int = 0,
    onDismiss: () -> Unit,
    onCreatePrivate: () -> Unit,
    onCreateOpen: () -> Unit,
    onJoinWithCode: () -> Unit,
    onOpenMyOrbits: () -> Unit,
    onOpenOngoingPrivateOrbits: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val theme = OrbitThemeCatalog.getTheme("nebula_purple", isDark = isDarkMode)
    val sheetBg = if (isDarkMode) Color(0xF524103F) else Color(0xFFFAF8FF)
    val textColor = if (isDarkMode) Color.White else Color(0xFF1B1035)
    val mutedColor = if (isDarkMode) Color(0xFFC4B5FD) else Color(0xFF6D6390)
    val borderColor = if (isDarkMode) Color(0x47A78BFA) else Color(0x296D28D9)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(44.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFA78BFA).copy(alpha = 0.55f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.buttonGradient)
                ) {
                    AnimatedOrbitIcon(
                        size = 28.dp,
                        isDataSaverEnabled = isDataSaverEnabled,
                        planetColor = Color.White,
                        ringColor = Color(0xFFE9D5FF),
                        satelliteColor = Color.White,
                        glowColor = Color(0xFFA78BFA)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Orbit",
                        color = textColor,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Watch, listen, and talk live in sync",
                        color = mutedColor,
                        fontSize = 13.sp
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .orbitPressScaleClickable(onClickLabel = "Close Orbit menu") { onDismiss() }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isDarkMode) Color.White.copy(alpha = 0.12f) else Color(0xFFEDE7FF))
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = textColor, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OrbitChooserRow(
                icon = Icons.Filled.Lock,
                title = "Create Private Orbit",
                subtitle = "1-on-1 locked to a friend from your chats",
                textColor = textColor,
                mutedColor = mutedColor,
                borderColor = borderColor,
                cardBg = if (isDarkMode) Color(0x594C1D95) else Color.White,
                accentBrush = Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF4C1D95))),
                testTag = "orbit_chooser_private",
                onClick = {
                    onDismiss()
                    onCreatePrivate()
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            OrbitChooserRow(
                icon = Icons.Filled.Public,
                title = "Create Open Orbit",
                subtitle = "Share a link with friends and guests",
                textColor = textColor,
                mutedColor = mutedColor,
                borderColor = borderColor,
                cardBg = if (isDarkMode) Color(0x594C1D95) else Color.White,
                accentBrush = Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF2563EB))),
                testTag = "orbit_chooser_open",
                onClick = {
                    onDismiss()
                    onCreateOpen()
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            OrbitChooserRow(
                icon = Icons.Filled.Link,
                title = "Join with code or link",
                subtitle = "Enter an orb_p_ / orb_o_ code or paste URL",
                textColor = textColor,
                mutedColor = mutedColor,
                borderColor = borderColor,
                cardBg = if (isDarkMode) Color(0x594C1D95) else Color.White,
                accentBrush = Brush.linearGradient(listOf(Color(0xFF5B21B6), Color(0xFF2563EB))),
                testTag = "orbit_chooser_join",
                onClick = {
                    onDismiss()
                    onJoinWithCode()
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            OrbitChooserRow(
                icon = Icons.Filled.History,
                title = "My Orbits",
                subtitle = "Rejoin live rooms, view summaries & replays",
                textColor = textColor,
                mutedColor = mutedColor,
                borderColor = borderColor,
                cardBg = if (isDarkMode) Color(0x594C1D95) else Color.White,
                accentBrush = Brush.linearGradient(listOf(Color(0xFF6D28D9), Color(0xFFA78BFA))),
                testTag = "orbit_chooser_history",
                onClick = {
                    onDismiss()
                    onOpenMyOrbits()
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
            OrbitChooserRow(
                icon = Icons.Filled.Groups,
                title = "Ongoing Private Orbits",
                subtitle = if (ongoingPrivateCount > 0) {
                    "$ongoingPrivateCount live private ${if (ongoingPrivateCount == 1) "Orbit" else "Orbits"} with you now"
                } else {
                    "Live private Orbits you belong to right now"
                },
                textColor = textColor,
                mutedColor = mutedColor,
                borderColor = borderColor,
                cardBg = if (isDarkMode) Color(0x594C1D95) else Color.White,
                accentBrush = Brush.linearGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE)),
                badgeCount = ongoingPrivateCount,
                testTag = "orbit_chooser_ongoing_private",
                onClick = {
                    onDismiss()
                    onOpenOngoingPrivateOrbits()
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun OrbitChooserRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    textColor: Color,
    mutedColor: Color,
    borderColor: Color,
    cardBg: Color,
    accentBrush: Brush,
    badgeCount: Int = 0,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .orbitPressScaleClickable(onClickLabel = title, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentBrush)
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = textColor, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = mutedColor, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (badgeCount > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.horizontalGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE)))
                ) {
                    Text(
                        text = "$badgeCount LIVE",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = mutedColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrbitPeerPickerSheet(
    peers: List<OrbitPeerChoice>,
    isDarkMode: Boolean,
    onDismiss: () -> Unit,
    onPickPeer: (OrbitPeerChoice) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(peers, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) peers
        else peers.filter {
            it.name.lowercase().contains(q) || it.handle.lowercase().contains(q)
        }
    }
    val sheetBg = if (isDarkMode) Color(0xF524103F) else Color(0xFFFAF8FF)
    val textColor = if (isDarkMode) Color.White else Color(0xFF1B1035)
    val mutedColor = if (isDarkMode) Color(0xFFC4B5FD) else Color(0xFF6D6390)
    val borderColor = if (isDarkMode) Color(0x47A78BFA) else Color(0x296D28D9)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(44.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFA78BFA).copy(alpha = 0.55f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "Pick a friend for Private Orbit",
                color = textColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Only this person will be allowed to join with your invite link.",
                color = mutedColor,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDarkMode) Color(0xFF17082E) else Color(0xFFEDE7FF),
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = mutedColor, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text("Search chats or friends...", color = mutedColor.copy(alpha = 0.7f), fontSize = 14.sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = textColor, fontSize = 14.sp),
                            cursorBrush = SolidColor(Color(0xFF7C3AED)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(36.dp).clickable { query = "" }
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = mutedColor, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (filtered.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().height(160.dp)
                ) {
                    Text("No matching contacts found", color = mutedColor, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().height(340.dp)
                ) {
                    items(filtered, key = { it.userId + "_" + it.chatId }) { peer ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDarkMode) Color(0x594C1D95) else Color.White,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .orbitPressScaleClickable(onClickLabel = "Start Private Orbit with ${peer.name}") {
                                    onDismiss()
                                    onPickPeer(peer)
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                OrbitSmallAvatar(url = peer.avatarUrl, name = peer.name, sizeDp = 42, accent = Color(0xFF7C3AED))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(peer.name, color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (peer.handle.isNotBlank()) {
                                        Text(peer.handle, color = mutedColor, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFFA78BFA), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrbitCreateScreen(
    controller: OrbitController,
    initialType: String,
    preselectedPeerId: String?,
    preselectedPeerName: String?,
    preselectedChatId: String?,
    hostDefaults: OrbitHostSettings,
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    onPickPeerRequest: () -> Unit,
    onBack: () -> Unit,
    onEnteredRoom: (OrbitRoom) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var roomType by remember(initialType) { mutableStateOf(if (initialType.equals("private", true)) "private" else "open") }
    var mode by remember { mutableStateOf("watch") }
    var title by remember(preselectedPeerName, roomType) {
        mutableStateOf(
            if (roomType == "private" && !preselectedPeerName.isNullOrBlank()) {
                "Orbit with $preselectedPeerName"
            } else ""
        )
    }
    var themeId by remember { mutableStateOf("nebula_purple") }
    var showThemePicker by remember { mutableStateOf(false) }
    var showAddMediaSheet by remember { mutableStateOf(false) }
    val selectedGalleryItems by controller.pendingPickerSelection.collectAsState()
    val pendingInitialPost by controller.pendingInitialPost.collectAsState()

    var mediaInput by remember { mutableStateOf("") }
    var mediaNote by remember { mutableStateOf("") }
    var isFetchingMedia by remember { mutableStateOf(false) }
    var mediaPreview by remember { mutableStateOf<OrbitMediaMetadata?>(null) }
    var mediaError by remember { mutableStateOf<String?>(null) }

    var allowGuests by remember(hostDefaults) { mutableStateOf(hostDefaults.defaultAllowGuests) }
    var joinRequests by remember(hostDefaults) { mutableStateOf(hostDefaults.defaultJoinRequests) }
    var allowComments by remember(hostDefaults) { mutableStateOf(hostDefaults.defaultAllowComments) }
    var allowReactions by remember(hostDefaults) { mutableStateOf(hostDefaults.defaultAllowReactions) }
    var guestsCanSuggest by remember(hostDefaults) { mutableStateOf(hostDefaults.defaultGuestsCanSuggest) }
    var saveReplay by remember(hostDefaults) { mutableStateOf(hostDefaults.defaultSaveReplay) }
    var sendInviteInChat by remember { mutableStateOf(!preselectedChatId.isNullOrBlank()) }
    var isCreating by remember { mutableStateOf(false) }
    var createError by remember { mutableStateOf<String?>(null) }

    val baseTheme = remember(themeId, isDarkMode) { OrbitThemeCatalog.getTheme(themeId, isDark = isDarkMode) }
    val animatedPrimary by animateColorAsState(baseTheme.primary, tween(600), label = "create_primary")
    val textColor = baseTheme.textColor
    val mutedColor = baseTheme.mutedColor
    val cardBg = baseTheme.cardBg
    val borderColor = baseTheme.borderColor

    BackHandler {
        when {
            showAddMediaSheet -> showAddMediaSheet = false
            showThemePicker -> showThemePicker = false
            else -> onBack()
        }
    }

    fun resolveMediaPreview(raw: String) {
        val clean = raw.trim()
        if (clean.isBlank()) {
            mediaPreview = null
            mediaError = null
            return
        }
        if (!OrbitInviteCodeHelper.isValidHttpUrl(clean)) {
            mediaPreview = null
            mediaError = "Enter a valid link (https://...)"
            return
        }
        mediaError = null
        isFetchingMedia = true
        scope.launch {
            val fetched = OrbitApi.fetchMediaMetadata(clean)
            mediaPreview = fetched
            isFetchingMedia = false
        }
    }

    OrbitBackdrop(theme = baseTheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .orbitPressScaleClickable(onClickLabel = "Back", onClick = onBack)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = textColor)
                    }
                    AnimatedOrbitIcon(
                        size = 30.dp,
                        isDataSaverEnabled = isDataSaverEnabled,
                        planetColor = baseTheme.planetColor,
                        ringColor = baseTheme.ringColor,
                        satelliteColor = baseTheme.accent,
                        glowColor = baseTheme.glowColor
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Start Orbit",
                        color = textColor,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Scrollable Body
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 16.dp)
                        .widthIn(max = 600.dp)
                        .align(Alignment.CenterHorizontally)
                ) {
                    // Private / Open 2 cards
                    Text("TYPE", color = mutedColor, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        OrbitTypeCard(
                            selected = roomType == "private",
                            icon = Icons.Filled.Lock,
                            title = "Private",
                            subtitle = "Locked to 1 friend",
                            theme = baseTheme,
                            modifier = Modifier.weight(1f).testTag("orbit_create_type_private"),
                            onClick = { roomType = "private" }
                        )
                        OrbitTypeCard(
                            selected = roomType == "open",
                            icon = Icons.Filled.Public,
                            title = "Open",
                            subtitle = "Link & guests",
                            theme = baseTheme,
                            modifier = Modifier.weight(1f).testTag("orbit_create_type_open"),
                            onClick = { roomType = "open" }
                        )
                    }

                    if (roomType == "private") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .orbitPressScaleClickable(onClickLabel = "Choose friend") { onPickPeerRequest() }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(Icons.Filled.Groups, contentDescription = null, tint = animatedPrimary, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("INVITED PERSON", color = mutedColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                                    Text(
                                        text = preselectedPeerName?.takeIf { it.isNotBlank() } ?: "Tap to choose a friend",
                                        color = textColor,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text("Change", color = animatedPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Mode Segmented Control: Watch / Listen / Look
                    Text("MODE", color = mutedColor, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = baseTheme.card2Bg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            listOf(
                                Triple("watch", "Watch", Icons.Filled.Movie),
                                Triple("listen", "Listen", Icons.Filled.MusicNote),
                                Triple("look", "Look", Icons.Filled.PhotoLibrary)
                            ).forEach { (key, label, ic) ->
                                val active = mode == key
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) baseTheme.buttonGradient else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                                        .orbitPressScaleClickable(onClickLabel = "$label mode") { mode = key }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(ic, contentDescription = null, tint = if (active) Color.White else mutedColor, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            label,
                                            color = if (active) Color.White else textColor,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Title input
                    Text("TITLE", color = mutedColor, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            if (title.isEmpty()) {
                                Text(
                                    if (roomType == "private") "Late night watch..." else "Weekend hang...",
                                    color = mutedColor.copy(alpha = 0.7f),
                                    fontSize = 15.sp
                                )
                            }
                            BasicTextField(
                                value = title,
                                onValueChange = { if (it.length <= 80) title = it },
                                singleLine = true,
                                textStyle = TextStyle(color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                                cursorBrush = SolidColor(animatedPrimary),
                                modifier = Modifier.fillMaxWidth().testTag("orbit_create_title_input")
                            )
                        }
                    }

                    // Media (Gallery Picker or Paste Link)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("MEDIA (OPTIONAL)", color = mutedColor, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = animatedPrimary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .testTag("orbit_create_gallery_btn")
                                .orbitPressScaleClickable(onClickLabel = "Open Gallery picker") {
                                    focusManager.clearFocus()
                                    showAddMediaSheet = true
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = animatedPrimary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (selectedGalleryItems.isEmpty()) "Gallery" else "Gallery (${selectedGalleryItems.size})",
                                    color = if (baseTheme.isLight) animatedPrimary else Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    if (selectedGalleryItems.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${selectedGalleryItems.size} selected · uploads after Start",
                                        color = mutedColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "Clear",
                                        color = baseTheme.danger,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clickable { controller.clearPendingPickerSelection() }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    itemsIndexed(selectedGalleryItems, key = { _, it -> "cr_${it.id}" }) { idx, sel ->
                                        Box(modifier = Modifier.size(56.dp)) {
                                            AsyncImage(
                                                model = sel.uri,
                                                contentDescription = sel.cleanTitle,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .border(1.5.dp, baseTheme.glowColor, RoundedCornerShape(10.dp))
                                                    .clickable { showAddMediaSheet = true }
                                            )
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .size(18.dp)
                                                    .clip(RoundedCornerShape(topEnd = 6.dp, bottomStart = 10.dp))
                                                    .background(animatedPrimary)
                                            ) {
                                                Text((idx + 1).toString(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                            }
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.78f))
                                                    .clickable { controller.removePendingPickerItem(sel.id) }
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = "Remove ${sel.cleanTitle}", tint = Color.White, modifier = Modifier.size(11.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, if (mediaError != null) baseTheme.danger else borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Link, contentDescription = null, tint = animatedPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (mediaInput.isEmpty()) {
                                        Text("Paste YouTube, Spotify, image, or video link", color = mutedColor.copy(alpha = 0.7f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    BasicTextField(
                                        value = mediaInput,
                                        onValueChange = {
                                            mediaInput = it
                                            mediaError = null
                                        },
                                        singleLine = true,
                                        textStyle = TextStyle(color = textColor, fontSize = 14.sp),
                                        cursorBrush = SolidColor(animatedPrimary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = {
                                            focusManager.clearFocus()
                                            resolveMediaPreview(mediaInput)
                                        }),
                                        modifier = Modifier.fillMaxWidth().testTag("orbit_create_media_input")
                                    )
                                }
                                if (mediaInput.isNotEmpty()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(36.dp).clickable {
                                            mediaInput = ""
                                            mediaPreview = null
                                            mediaError = null
                                        }
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear link", tint = mutedColor, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(baseTheme.card2Bg)
                                        .orbitPressScaleClickable(onClickLabel = "Paste link") {
                                            val clip = clipboard.getText()?.text?.trim().orEmpty()
                                            if (clip.isNotBlank()) {
                                                mediaInput = clip
                                                resolveMediaPreview(clip)
                                            } else {
                                                Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                ) {
                                    Icon(Icons.Filled.ContentPaste, contentDescription = "Paste", tint = textColor, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (mediaInput.isNotBlank() && mediaPreview == null && !isFetchingMedia) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = animatedPrimary.copy(alpha = 0.16f),
                                    modifier = Modifier.orbitPressScaleClickable(onClickLabel = "Load preview") {
                                        focusManager.clearFocus()
                                        resolveMediaPreview(mediaInput)
                                    }
                                ) {
                                    Text("Preview link", color = animatedPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                }
                            }
                            if (isFetchingMedia) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, color = animatedPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Fetching media info...", color = mutedColor, fontSize = 12.5.sp)
                                }
                            }
                            mediaError?.let {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(it, color = baseTheme.danger, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                            }
                            mediaPreview?.let { meta ->
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = baseTheme.card2Bg,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        if (!meta.thumbnailUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = meta.thumbnailUrl,
                                                contentDescription = meta.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp))
                                            )
                                        } else {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(baseTheme.buttonGradient)
                                            ) {
                                                Icon(Icons.Filled.Link, contentDescription = null, tint = Color.White)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(meta.title.orEmpty(), color = textColor, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(orbitSourceDisplayLabel(meta.source), color = mutedColor, fontSize = 12.sp)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                BasicTextField(
                                    value = mediaNote,
                                    onValueChange = { if (it.length <= 120) mediaNote = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = textColor, fontSize = 13.sp),
                                    cursorBrush = SolidColor(animatedPrimary),
                                    decorationBox = { inner ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (baseTheme.isLight) Color(0xFFEDE7FF) else Color(0xFF17082E))
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            if (mediaNote.isEmpty()) {
                                                Text("Add a short note (optional)", color = mutedColor.copy(alpha = 0.7f), fontSize = 13.sp)
                                            }
                                            inner()
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Theme row
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("orbit_create_theme_row")
                            .orbitPressScaleClickable(onClickLabel = "Choose Orbit theme") { showThemePicker = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            OrbitPlanetPreview(theme = baseTheme, size = 40.dp, showSatellite = true, isDataSaverEnabled = isDataSaverEnabled)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Theme", color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text("${baseTheme.name} · 50 live worlds", color = mutedColor, fontSize = 12.5.sp)
                            }
                            Icon(Icons.Filled.Palette, contentDescription = null, tint = animatedPrimary, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Toggles card
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            if (roomType == "open") {
                                OrbitToggleRow("Allow guests", "Anyone with the link can join without account", allowGuests, baseTheme) { allowGuests = it }
                                HorizontalDivider(color = borderColor)
                                OrbitToggleRow("Join requests", "Approve people before they enter", joinRequests, baseTheme) { joinRequests = it }
                                HorizontalDivider(color = borderColor)
                                OrbitToggleRow("Guests can suggest media", "Let members send links to your queue", guestsCanSuggest, baseTheme) { guestsCanSuggest = it }
                                HorizontalDivider(color = borderColor)
                            } else if (!preselectedChatId.isNullOrBlank()) {
                                OrbitToggleRow("Send invite in chat", "Drop the invite link straight into your chat", sendInviteInChat, baseTheme) { sendInviteInChat = it }
                                HorizontalDivider(color = borderColor)
                            }
                            OrbitToggleRow("Comments", "Show live comment stream inside Orbit", allowComments, baseTheme) { allowComments = it }
                            HorizontalDivider(color = borderColor)
                            OrbitToggleRow("Reactions", "Allow floating reactions in Orbit", allowReactions, baseTheme) { allowReactions = it }
                            HorizontalDivider(color = borderColor)
                            OrbitToggleRow("Save replay", "Keep event history & comments after Orbit ends", saveReplay, baseTheme) { saveReplay = it }
                        }
                    }

                    createError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = baseTheme.danger.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, baseTheme.danger.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(err, color = baseTheme.danger, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
                        }
                    }
                }

                // Sticky Start button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(baseTheme.buttonGradient)
                            .testTag("orbit_create_start_button")
                            .orbitPressScaleClickable(enabled = !isCreating, onClickLabel = "Start Orbit") {
                                if (roomType == "private" && preselectedPeerId.isNullOrBlank()) {
                                    Toast.makeText(context, "Choose a friend for your Private Orbit", Toast.LENGTH_SHORT).show()
                                    onPickPeerRequest()
                                    return@orbitPressScaleClickable
                                }
                                createError = null
                                isCreating = true
                                scope.launch {
                                    val resolvedMedia = mediaPreview
                                        ?: pendingInitialPost?.let { OrbitMegaChatPostApi.toOrbitMediaMetadata(it) }
                                        ?: if (mediaInput.isNotBlank() && OrbitInviteCodeHelper.isValidHttpUrl(mediaInput)) {
                                            OrbitApi.fetchMediaMetadata(mediaInput)
                                        } else null
                                    controller.createAndEnterOrbit(
                                        type = roomType,
                                        mode = mode,
                                        title = title,
                                        themeId = themeId,
                                        allowGuests = if (roomType == "private") false else allowGuests,
                                        joinRequests = if (roomType == "private") false else joinRequests,
                                        allowComments = allowComments,
                                        allowReactions = allowReactions,
                                        guestsCanSuggest = guestsCanSuggest,
                                        saveReplay = saveReplay,
                                        expiryHours = if (roomType == "private") 24 else hostDefaults.defaultLinkExpiryHours,
                                        initialMedia = resolvedMedia,
                                        initialMediaNote = mediaNote.trim(),
                                        initialLocalMedia = selectedGalleryItems,
                                        isDataSaverEnabled = isDataSaverEnabled,
                                        invitedPeerId = if (roomType == "private") preselectedPeerId else null,
                                        invitedPeerChatId = if (roomType == "private") preselectedChatId else null,
                                        sendInviteInChat = roomType == "private" && sendInviteInChat,
                                        onEntered = { room ->
                                            controller.clearPendingInitialPost()
                                            isCreating = false
                                            onEnteredRoom(room)
                                        },
                                        onError = { msg ->
                                            isCreating = false
                                            createError = msg
                                        }
                                    )
                                }
                            }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (isCreating) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Starting Orbit...", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            } else {
                                Text(
                                    if (roomType == "private") "Start Private Orbit" else "Start Open Orbit",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (showThemePicker) {
                OrbitThemePickerSheet(
                    selectedThemeId = themeId,
                    isDataSaverEnabled = isDataSaverEnabled,
                    showHostControlsButton = false,
                    onSelectTheme = { picked -> themeId = picked.id },
                    onDismiss = { showThemePicker = false },
                    onDone = { showThemePicker = false }
                )
            }

            if (showAddMediaSheet) {
                OrbitAddMediaSheet(
                    theme = baseTheme,
                    initialTab = OrbitAddMediaTab.GALLERY,
                    isCreateMode = true,
                    isLoggedIn = true,
                    canControl = true,
                    guestsCanSuggest = true,
                    selectedItems = selectedGalleryItems,
                    topInteractiveKeepOutDp = 64.dp,
                    onToggleSelect = { controller.togglePendingPickerItem(it) },
                    onRemoveSelected = { controller.removePendingPickerItem(it) },
                    onClearSelection = { controller.clearPendingPickerSelection() },
                    onUploadSelected = { _, _ -> showAddMediaSheet = false },
                    onPlayNowLink = { meta, note ->
                        mediaPreview = meta
                        mediaInput = meta.url.orEmpty()
                        mediaNote = note
                        showAddMediaSheet = false
                    },
                    onQueueOrSuggestLink = { meta, note ->
                        mediaPreview = meta
                        mediaInput = meta.url.orEmpty()
                        mediaNote = note
                        showAddMediaSheet = false
                    },
                    onDismiss = { showAddMediaSheet = false }
                )
            }
        }
    }
}

@Composable
private fun OrbitTypeCard(
    selected: Boolean,
    icon: ImageVector,
    title: String,
    subtitle: String,
    theme: OrbitThemeSpec,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) theme.primary.copy(alpha = if (theme.isLight) 0.12f else 0.34f) else theme.cardBg,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) theme.glowColor else theme.borderColor),
        modifier = modifier.orbitPressScaleClickable(onClickLabel = title, onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) theme.buttonGradient else Brush.linearGradient(listOf(theme.card2Bg, theme.card2Bg)))
                ) {
                    Icon(icon, contentDescription = null, tint = if (selected) Color.White else theme.textColor, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.weight(1f))
                if (selected) {
                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = theme.glowColor, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, color = theme.textColor, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, color = theme.mutedColor, fontSize = 12.sp)
        }
    }
}

@Composable
internal fun OrbitToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    theme: OrbitThemeSpec,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = theme.textColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = theme.mutedColor, fontSize = 12.5.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = theme.primary,
                uncheckedThumbColor = theme.mutedColor,
                uncheckedTrackColor = theme.card2Bg
            )
        )
    }
}

@Composable
fun OrbitJoinScreen(
    controller: OrbitController,
    initialCode: String,
    isLoggedIn: Boolean,
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    onBack: () -> Unit,
    onJoinedRoom: (OrbitRoom) -> Unit,
    onOpenReplay: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var codeInput by remember(initialCode) { mutableStateOf(OrbitInviteCodeHelper.extractCode(initialCode)) }
    var guestName by remember { mutableStateOf(OrbitGuestPrefs.getGuestName(context)) }
    var previewRoom by remember { mutableStateOf<OrbitRoom?>(null) }
    var isWaiting by remember { mutableStateOf(false) }
    var isJoining by remember { mutableStateOf(false) }
    var errorCode by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var errorRoom by remember { mutableStateOf<OrbitRoom?>(null) }

    val activeTheme = remember(previewRoom?.themeId, errorRoom?.themeId, isDarkMode) {
        OrbitThemeCatalog.getTheme(previewRoom?.themeId ?: errorRoom?.themeId ?: "nebula_purple", isDark = isDarkMode)
    }

    // Watch waiting -> joined transition via controller roomState
    LaunchedEffect(Unit) {
        controller.roomState.collect { st ->
            if (isWaiting && st.selfParticipant?.status.equals("joined", true) && st.room != null) {
                isWaiting = false
                onJoinedRoom(st.room)
            } else if (isWaiting && st.selfParticipant?.status.equals("declined", true)) {
                isWaiting = false
                errorCode = "declined"
                errorMessage = friendlyOrbitError("declined").second
            }
        }
    }

    // Prefetch preview room when valid code, UUID, or full invite link supplied
    LaunchedEffect(codeInput) {
        val target = OrbitInviteCodeHelper.parseJoinTarget(codeInput)
        when (target.kind) {
            OrbitInviteCodeHelper.OrbitJoinTargetKind.INVITE_CODE -> {
                val inv = OrbitApi.fetchInviteByCode(target.normalizedValue).getOrNull()
                if (inv != null) {
                    previewRoom = OrbitApi.fetchRoom(inv.roomId).getOrNull()
                }
            }
            OrbitInviteCodeHelper.OrbitJoinTargetKind.ORBIT_UUID -> {
                val rm = OrbitApi.fetchRoom(target.normalizedValue).getOrNull()
                previewRoom = if (rm != null && !rm.isPrivate) rm else null
            }
            OrbitInviteCodeHelper.OrbitJoinTargetKind.EMPTY -> {
                if (codeInput.isBlank()) previewRoom = null
            }
        }
    }

    BackHandler(onBack = onBack)

    val animate = rememberOrbitAnimationsEnabled(isDataSaverEnabled)
    val inf = rememberInfiniteTransition(label = "join_rings")
    val pulse by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wait_pulse"
    )
    val ringAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000), RepeatMode.Restart),
        label = "join_ring_angle"
    )

    OrbitBackdrop(theme = activeTheme) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .widthIn(max = 520.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp).orbitPressScaleClickable(onClickLabel = "Back", onClick = onBack)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = activeTheme.textColor)
                }
                Text("Join Orbit", color = activeTheme.textColor, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Live orbit rings hero logo
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(150.dp)) {
                Canvas(modifier = Modifier.size(140.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val rx = size.width * 0.45f
                    val ry = size.height * 0.19f
                    rotate(if (animate) -16f + (ringAngle % 12f) - 6f else -14f, c) {
                        drawOval(
                            color = activeTheme.ringColor.copy(alpha = 0.55f),
                            topLeft = Offset(c.x - rx, c.y - ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                    rotate(16f, c) {
                        drawOval(
                            color = activeTheme.accent.copy(alpha = 0.35f),
                            topLeft = Offset(c.x - rx * 0.85f, c.y - ry * 0.9f),
                            size = Size(rx * 1.7f, ry * 1.8f),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }
                Box(modifier = Modifier.scale(if (isWaiting && animate) pulse else 1f)) {
                    OrbitPlanetPreview(
                        theme = activeTheme,
                        size = 86.dp,
                        showSatellite = true,
                        isDataSaverEnabled = isDataSaverEnabled
                    )
                }
            }

            if (isWaiting) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = activeTheme.cardBg,
                    border = BorderStroke(1.dp, activeTheme.borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text("Waiting for host approval", color = activeTheme.textColor, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            previewRoom?.title?.takeIf { it.isNotBlank() }?.let { "You requested to join \"$it\". We'll bring you right in as soon as the host approves." }
                                ?: "We'll bring you right in as soon as the host approves.",
                            color = activeTheme.mutedColor,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        CircularProgressIndicator(color = activeTheme.primary, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                        Spacer(modifier = Modifier.height(18.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = activeTheme.card2Bg,
                            modifier = Modifier.orbitPressScaleClickable {
                                isWaiting = false
                                controller.leaveOrbit()
                            }
                        ) {
                            Text("Cancel request", color = activeTheme.textColor, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
                        }
                    }
                }
            } else {
                Text(
                    text = previewRoom?.title?.takeIf { it.isNotBlank() } ?: "Enter an Orbit invite",
                    color = activeTheme.textColor,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = previewRoom?.let { r ->
                        "${if (r.isPrivate) "Private" else "Open"} Orbit · ${r.mode.replaceFirstChar { it.uppercase() }} · ${activeTheme.name}"
                    } ?: "Paste an invite link, Orbit ID, or orb_p_ / orb_o_ code.",
                    color = activeTheme.mutedColor,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = activeTheme.cardBg,
                    border = BorderStroke(1.dp, activeTheme.borderColor),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = activeTheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (codeInput.isEmpty()) {
                                Text("orb_o_..., Orbit ID, or link", color = activeTheme.mutedColor.copy(alpha = 0.7f), fontSize = 15.sp)
                            }
                            BasicTextField(
                                value = codeInput,
                                onValueChange = {
                                    codeInput = it
                                    errorCode = null
                                    errorMessage = null
                                },
                                singleLine = true,
                                textStyle = TextStyle(color = activeTheme.textColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                                cursorBrush = SolidColor(activeTheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                modifier = Modifier.fillMaxWidth().testTag("orbit_join_code_input")
                            )
                        }
                        if (codeInput.isNotEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(36.dp).clickable {
                                    codeInput = ""
                                    previewRoom = null
                                }
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = activeTheme.mutedColor, modifier = Modifier.size(18.dp))
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(activeTheme.card2Bg)
                                .orbitPressScaleClickable(onClickLabel = "Paste invite code") {
                                    val clip = clipboard.getText()?.text?.trim().orEmpty()
                                    if (clip.isNotBlank()) {
                                        codeInput = OrbitInviteCodeHelper.extractCode(clip)
                                    } else {
                                        Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                    }
                                }
                        ) {
                            Icon(Icons.Filled.ContentPaste, contentDescription = "Paste", tint = activeTheme.textColor, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (!isLoggedIn) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = activeTheme.cardBg,
                        border = BorderStroke(1.dp, activeTheme.borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Sign in required",
                                color = activeTheme.textColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Please sign in or sign up to join this Orbit as a participant.",
                                color = activeTheme.mutedColor,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(activeTheme.buttonGradient)
                        .testTag("orbit_join_button")
                        .orbitPressScaleClickable(enabled = !isJoining, onClickLabel = if (isLoggedIn) "Join Orbit" else "Sign in to Join") {
                            focusManager.clearFocus()
                            if (!isLoggedIn) {
                                onBack()
                                return@orbitPressScaleClickable
                            }
                            errorCode = null
                            errorMessage = null
                            isJoining = true
                            controller.joinByCode(
                                rawCodeOrLink = codeInput,
                                guestNameInput = "",
                                isLoggedIn = true,
                                onJoined = { room ->
                                    isJoining = false
                                    onJoinedRoom(room)
                                },
                                onWaiting = {
                                    isJoining = false
                                    isWaiting = true
                                },
                                onError = { code, msg, room ->
                                    isJoining = false
                                    errorCode = code
                                    errorMessage = msg
                                    errorRoom = room
                                }
                            )
                        }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (isJoining) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Joining...", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        } else {
                            Text("Join Orbit", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (!errorCode.isNullOrBlank()) {
                    val (errTitle, defaultBody) = friendlyOrbitError(errorCode)
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = activeTheme.danger.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, activeTheme.danger.copy(alpha = 0.48f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(errTitle, color = activeTheme.danger, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(errorMessage?.takeIf { it.isNotBlank() } ?: defaultBody, color = activeTheme.textColor, fontSize = 13.5.sp)
                            if (errorCode.equals("orbit_ended", true) && errorRoom?.saveReplay == true) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = activeTheme.primary,
                                    modifier = Modifier.orbitPressScaleClickable {
                                        onOpenReplay(errorRoom!!.id)
                                    }
                                ) {
                                    Text("View Replay", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
        }
    }
}

@Composable
internal fun OrbitSmallAvatar(
    url: String,
    name: String,
    sizeDp: Int,
    accent: Color
) {
    if (url.isNotBlank()) {
        AsyncImage(
            model = url,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .border(1.dp, accent.copy(alpha = 0.4f), CircleShape)
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.25f))
                .border(1.dp, accent.copy(alpha = 0.5f), CircleShape)
        ) {
            Text(
                text = name.trim().take(1).uppercase().ifBlank { "?" },
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (sizeDp * 0.4f).sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrbitOngoingPrivateOrbitsSheet(
    entries: List<OrbitLivePrivateEntry>,
    isLoading: Boolean,
    errorMessage: String?,
    lockedPeerIds: Set<String> = emptySet(),
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    hasSeenOrbitRingBubble: Boolean = true,
    isAppForegrounded: Boolean = true,
    isInsideOrbitRoom: Boolean = false,
    onMarkOrbitRingBubbleSeen: () -> Unit = {},
    onRefresh: () -> Unit,
    onSelectEntry: (OrbitLivePrivateEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (isDarkMode) Color(0xF524103F) else Color(0xFFFAF8FF)
    val textColor = if (isDarkMode) Color.White else Color(0xFF1B1035)
    val mutedColor = if (isDarkMode) Color(0xFFC4B5FD) else Color(0xFF6D6390)
    val borderColor = if (isDarkMode) Color(0x47A78BFA) else Color(0x296D28D9)
    val anchorRegistry = remember { OrbitRingAnchorRegistry() }
    var sheetContainerWindowRect by remember { mutableStateOf<Rect?>(null) }

    BackHandler(enabled = true) {
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(44.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFA78BFA).copy(alpha = 0.55f))
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        sheetContainerWindowRect = coords.boundsInWindow()
                    }
                }
                .testTag("orbit_ongoing_private_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE)))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ongoing Private Orbits",
                            color = textColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Live private rooms you belong to right now",
                            color = mutedColor,
                            fontSize = 12.5.sp
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("orbit_ongoing_private_refresh")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh ongoing private Orbits",
                            tint = mutedColor
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("orbit_ongoing_private_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Ongoing Private Orbits",
                            tint = textColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when {
                    isLoading && entries.isEmpty() -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = ORBIT_RING_PURPLE)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Checking live private Orbits...",
                                    color = mutedColor,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                    }

                    !errorMessage.isNullOrBlank() && entries.isEmpty() -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isDarkMode) Color(0x3D4C1D95) else Color.White,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(20.dp)
                            ) {
                                Text(
                                    text = "Couldn't load ongoing Private Orbits",
                                    color = textColor,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = errorMessage,
                                    color = mutedColor,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Brush.horizontalGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE)))
                                        .clickable(onClickLabel = "Retry") { onRefresh() }
                                        .testTag("orbit_ongoing_private_retry")
                                ) {
                                    Text(
                                        text = "Retry",
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    entries.isEmpty() -> {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isDarkMode) Color(0x3D4C1D95) else Color.White,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .testTag("orbit_ongoing_private_empty")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 28.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE)))
                                ) {
                                    AnimatedOrbitIcon(
                                        size = 30.dp,
                                        isDataSaverEnabled = isDataSaverEnabled,
                                        planetColor = Color.White,
                                        ringColor = Color(0xFFE9D5FF),
                                        satelliteColor = Color.White,
                                        glowColor = Color(0xFFA78BFA)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "No ongoing private Orbits",
                                    color = textColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "When a friend invites you to a live Private Orbit or your private room is active, it will appear here.",
                                    color = mutedColor,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp)
                        ) {
                            itemsIndexed(entries, key = { _, e -> e.room.id }) { _, entry ->
                                val peerNorm = normalizeOrbitPeerId(entry.peerUserId)
                                val isPeerLocked = peerNorm.isNotBlank() && peerNorm in lockedPeerIds
                                val displayName = entry.peerName.ifBlank { "Private Friend" }
                                val displayHandle = entry.peerHandle.trim().let {
                                    when {
                                        it.isBlank() -> ""
                                        it.startsWith("@") -> it
                                        else -> "@$it"
                                    }
                                }
                                val roomTitle = if (isPeerLocked) {
                                    "Locked Private Orbit"
                                } else {
                                    entry.room.title.ifBlank { "Private Orbit" }
                                }
                                val actionLabel = if (entry.isUserHost || entry.selfStatus == "left") "Rejoin" else "Join"
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isDarkMode) Color(0x594C1D95) else Color.White,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable(onClickLabel = "$actionLabel $displayName Orbit") {
                                            onMarkOrbitRingBubbleSeen()
                                            onDismiss()
                                            onSelectEntry(entry)
                                        }
                                        .testTag("orbit_ongoing_private_row_${entry.room.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        MegaAvatar(
                                            avatarResName = entry.peerAvatarUrl,
                                            name = displayName,
                                            size = 50.dp,
                                            hasOngoingOrbit = true,
                                            isDataSaverEnabled = isDataSaverEnabled,
                                            showOrbitLiveBadge = true,
                                            ownerId = peerNorm.takeIf { it.isNotBlank() },
                                            modifier = Modifier.orbitLiveRingAnchor(
                                                registry = anchorRegistry,
                                                anchorKey = "ongoing_private_${entry.room.id}",
                                                active = !isPeerLocked,
                                                peerUserId = peerNorm,
                                                displayName = displayName,
                                                hasStoryAndOrbit = false,
                                                surfacePriority = OrbitRingSurfacePriority.ONGOING_PRIVATE_ORBITS_LIST,
                                                entries = listOf(entry),
                                                isLocked = isPeerLocked
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = displayName,
                                                    color = textColor,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (displayHandle.isNotBlank()) {
                                                    Text(
                                                        text = displayHandle,
                                                        color = mutedColor,
                                                        fontSize = 12.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = roomTitle,
                                                color = mutedColor,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "Started ${formatOrbitElapsedDuration(entry.startedAtMs)} • ${entry.participantCount} in room",
                                                color = mutedColor.copy(alpha = 0.85f),
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.Transparent,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    Brush.horizontalGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE))
                                                )
                                                .clickable(onClickLabel = actionLabel) {
                                                    onMarkOrbitRingBubbleSeen()
                                                    onDismiss()
                                                    onSelectEntry(entry)
                                                }
                                                .testTag("orbit_ongoing_private_join_${entry.room.id}")
                                        ) {
                                            Text(
                                                text = actionLabel,
                                                color = Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val firstVisibleUnlockedEntry = remember(entries, lockedPeerIds) {
                entries.firstOrNull { normalizeOrbitPeerId(it.peerUserId) !in lockedPeerIds }
            }
            val showOngoingListBubble = !hasSeenOrbitRingBubble &&
                isAppForegrounded &&
                !isInsideOrbitRoom &&
                firstVisibleUnlockedEntry != null
            if (showOngoingListBubble) {
                val target = anchorRegistry.pickBestVisibleTarget(sheetContainerWindowRect)
                OrbitFirstTimeLearningBubbleHost(
                    visible = true,
                    target = target,
                    fallbackPeerName = firstVisibleUnlockedEntry!!.peerName.ifBlank { "Friend" },
                    fallbackHasStoryAndOrbit = false,
                    isDarkMode = isDarkMode,
                    isDataSaverEnabled = isDataSaverEnabled,
                    containerWindowRect = sheetContainerWindowRect,
                    bottomInsetForFallback = 20.dp,
                    onDismissMarkSeen = onMarkOrbitRingBubbleSeen,
                    onTapTarget = { tapped ->
                        val chosen = tapped?.entries?.firstOrNull() ?: firstVisibleUnlockedEntry
                        onMarkOrbitRingBubbleSeen()
                        onDismiss()
                        onSelectEntry(chosen)
                    }
                )
            }
        }
    }
}

