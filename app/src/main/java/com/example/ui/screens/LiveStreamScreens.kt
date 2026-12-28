package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.network.ActiveLiveStreamState
import com.example.network.FloatingHeartUi
import com.example.network.LiveCommentUi
import com.example.network.LiveJoinRequestUi
import com.example.network.LiveRemoteParticipantTile
import com.example.network.LiveStreamRow
import com.example.network.SupabaseClient
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import io.livekit.android.compose.ui.ScaleType
import io.livekit.android.compose.ui.VideoTrackView
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

private val LiveRed = Color(0xFFEF4444)
private val LiveDeepPurple = Color(0xFF5B21B6)
private val LivePinkHeart = Color(0xFFEC4899)
private val LiveEndMaroon = Color(0xFF7A1F3D)
private val LiveTextShadow = Shadow(color = Color.Black.copy(alpha = 0.80f), offset = Offset(0f, 1.5f), blurRadius = 5f)

@Composable
fun UpdatesLiveTopBarPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = LiveRed,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
            .height(28.dp)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("updates_live_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Videocam,
                contentDescription = "LIVE",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "LIVE",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveOptionsBottomSheet(
    onDismiss: () -> Unit,
    onGoLiveClick: () -> Unit,
    onWatchLivesClick: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("live_options_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = LiveRed.copy(alpha = 0.1f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable {
                        onDismiss()
                        onGoLiveClick()
                    }
                    .testTag("live_option_go_live")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = LiveRed, shape = CircleShape, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Videocam, contentDescription = null, tint = Color.White)
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Go Live",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                color = DeepPurplePrimary.copy(alpha = 0.1f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable {
                        onDismiss()
                        onWatchLivesClick()
                    }
                    .testTag("live_option_watch_lives")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = DeepPurplePrimary, shape = CircleShape, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.LiveTv, contentDescription = null, tint = Color.White)
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Watch Lives",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
fun LivesScreen(
    liveStreams: List<LiveStreamRow>,
    isDarkMode: Boolean = false,
    openOrbits: List<com.example.orbit.OrbitLiveOpenItem> = emptyList(),
    isLoadingOpenOrbits: Boolean = false,
    isDataSaverEnabled: Boolean = false,
    onJoinOpenOrbit: ((com.example.orbit.OrbitLiveOpenItem) -> Unit)? = null,
    onRefreshOpenOrbits: (() -> Unit)? = null,
    onClose: () -> Unit,
    onSelectLive: (LiveStreamRow) -> Unit
) {
    BackHandler(onBack = onClose)

    // Defense-in-depth: strictly Open & Live Orbits only (never Private)
    val publicLiveOrbits = remember(openOrbits) {
        openOrbits.filter { !it.room.isPrivate && it.room.isLive }
    }
    var selectedLivesTab by remember { mutableIntStateOf(0) } // 0 = Live Streams, 1 = Join Open Orbits

    val bgBrush = if (isDarkMode) {
        Brush.verticalGradient(listOf(Color(0xFF170D2E), Color(0xFF0E081C)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFF6F2FF), Color(0xFFFFFFFF)))
    }
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val subTextColor = if (isDarkMode) Color(0xFFA79BC2) else Color(0xFF6B7280)
    val cardBg = if (isDarkMode) Color(0xFF231642) else Color.White

    Surface(
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .testTag("dedicated_lives_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Top Deep Purple App Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("lives_screen_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DeepPurplePrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (selectedLivesTab == 1) "Open Orbits" else "Lives",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                if (selectedLivesTab == 1) {
                    if (onRefreshOpenOrbits != null) {
                        IconButton(
                            onClick = onRefreshOpenOrbits,
                            modifier = Modifier.testTag("lives_open_orbits_refresh")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh Open Orbits",
                                tint = DeepPurplePrimary
                            )
                        }
                    }
                    Surface(
                        color = DeepPurplePrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurplePrimary)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${publicLiveOrbits.size} open",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary
                            )
                        }
                    }
                } else {
                    Surface(
                        color = LiveRed.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, LiveRed.copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(LiveRed)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${liveStreams.size} live",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = LiveRed
                            )
                        }
                    }
                }
            }

            // Segmented Pill Switch: Live Streams | Join Open Orbits
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                val streamsSelected = selectedLivesTab == 0
                Surface(
                    onClick = { selectedLivesTab = 0 },
                    shape = RoundedCornerShape(999.dp),
                    color = if (streamsSelected) DeepPurplePrimary else cardBg,
                    border = BorderStroke(
                        1.dp,
                        if (streamsSelected) DeepPurplePrimary else DeepPurplePrimary.copy(alpha = if (isDarkMode) 0.35f else 0.18f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lives_tab_streams")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LiveTv,
                            contentDescription = null,
                            tint = if (streamsSelected) Color.White else DeepPurplePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Live Streams",
                            color = if (streamsSelected) Color.White else textColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val orbitsSelected = selectedLivesTab == 1
                Surface(
                    onClick = {
                        selectedLivesTab = 1
                        onRefreshOpenOrbits?.invoke()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (orbitsSelected) Color(0xFFA78BFA) else DeepPurplePrimary.copy(alpha = if (isDarkMode) 0.35f else 0.18f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (orbitsSelected) {
                                Brush.horizontalGradient(listOf(Color(0xFF7C3AED), Color(0xFF2563EB)))
                            } else {
                                Brush.horizontalGradient(listOf(cardBg, cardBg))
                            }
                        )
                        .testTag("lives_tab_open_orbits")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        com.example.orbit.components.AnimatedOrbitIcon(
                            size = 18.dp,
                            planetColor = if (orbitsSelected) Color.White else DeepPurplePrimary,
                            ringColor = if (orbitsSelected) Color(0xFFE9D5FF) else Color(0xFFA78BFA),
                            satelliteColor = if (orbitsSelected) Color.White else Color(0xFF2563EB),
                            glowColor = Color(0xFFA78BFA),
                            isDataSaverEnabled = isDataSaverEnabled
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (publicLiveOrbits.isNotEmpty()) {
                                "Join Open Orbits (${publicLiveOrbits.size})"
                            } else {
                                "Join Open Orbits"
                            },
                            color = if (orbitsSelected) Color.White else textColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (selectedLivesTab == 1) {
                // Join Open Orbits view (strictly Open Live Orbits — never Private)
                when {
                    isLoadingOpenOrbits && publicLiveOrbits.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = DeepPurplePrimary)
                        }
                    }
                    publicLiveOrbits.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(
                                    color = DeepPurplePrimary.copy(alpha = 0.14f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(80.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        com.example.orbit.components.AnimatedOrbitIcon(
                                            size = 42.dp,
                                            planetColor = DeepPurplePrimary,
                                            ringColor = Color(0xFFA78BFA),
                                            satelliteColor = Color(0xFF2563EB),
                                            glowColor = Color(0xFFA78BFA),
                                            isDataSaverEnabled = isDataSaverEnabled
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "No Open Orbits live right now",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "When hosts start a public Open Orbit, you can join right from here. Private Orbits are never listed publicly.",
                                    fontSize = 13.5.sp,
                                    color = subTextColor,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("lives_open_orbits_list")
                        ) {
                            items(publicLiveOrbits, key = { it.room.id }) { orbitItem ->
                                com.example.orbit.components.OrbitLiveOpenRowCard(
                                    item = orbitItem,
                                    isDarkMode = isDarkMode,
                                    isDataSaverEnabled = isDataSaverEnabled,
                                    onJoin = { chosen -> onJoinOpenOrbit?.invoke(chosen) },
                                    showJoinButton = true
                                )
                            }
                        }
                    }
                }
            } else if (liveStreams.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            color = DeepPurplePrimary.copy(alpha = 0.14f),
                            shape = CircleShape,
                            modifier = Modifier.size(80.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.LiveTv,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No one is live right now",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "When people or hosts you follow go live, their broadcasts will appear here.",
                            fontSize = 13.5.sp,
                            color = subTextColor,
                            textAlign = TextAlign.Center
                        )
                        if (publicLiveOrbits.isNotEmpty() || onJoinOpenOrbit != null) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Surface(
                                onClick = {
                                    selectedLivesTab = 1
                                    onRefreshOpenOrbits?.invoke()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.horizontalGradient(listOf(Color(0xFF7C3AED), Color(0xFF2563EB)))
                                    )
                                    .testTag("lives_empty_join_open_orbits_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp)
                                ) {
                                    com.example.orbit.components.AnimatedOrbitIcon(
                                        size = 20.dp,
                                        planetColor = Color.White,
                                        ringColor = Color(0xFFE9D5FF),
                                        satelliteColor = Color.White,
                                        glowColor = Color(0xFFC4B5FD),
                                        isDataSaverEnabled = isDataSaverEnabled
                                    )
                                    Text(
                                        text = if (publicLiveOrbits.isNotEmpty()) {
                                            "Join Open Orbits (${publicLiveOrbits.size})"
                                        } else {
                                            "Join Open Orbits"
                                        },
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val featured = liveStreams.first()
                val remaining = liveStreams.drop(1)

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Featured Hero Live Card
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                        val hostName = featured.host_name?.takeIf { it.isNotBlank() } ?: "Host"
                        val featuredKey = featured.id.ifBlank { featured.room_name }
                        Surface(
                            onClick = { onSelectLive(featured) },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(22.dp),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lives_featured_card_$featuredKey")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFF3B0764))
                                        )
                                    )
                                    .padding(18.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Surface(
                                            color = LiveRed,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "FEATURED • LIVE",
                                                color = Color.White,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.42f),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Visibility,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "${formatViewerCountLabel(featured.viewer_count)} watching",
                                                    color = Color.White,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(62.dp)
                                                .border(2.5.dp, Color.White, CircleShape)
                                                .padding(2.dp)
                                        ) {
                                            MegaAvatar(
                                                avatarResName = featured.host_avatar_url.orEmpty(),
                                                name = hostName,
                                                size = 58.dp,
                                                isOnline = true,
                                                hasStoryRing = false
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            com.example.ui.components.OwnerNameBadge(
                                                name = hostName,
                                                isVerified = featured.is_host_verified,
                                                handle = featured.host_username,
                                                userId = featured.host_id,
                                                color = Color.White,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                badgeSize = 16.dp,
                                                badgeLeadingSpacing = 5.dp
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = featured.title.ifBlank { "Live broadcast" },
                                                color = Color.White.copy(alpha = 0.88f),
                                                fontSize = 13.5.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = "Watch Live",
                                                color = Color(0xFF4C1D95),
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Remaining Live Streams Grid
                    gridItems(remaining, key = { it.id.ifBlank { it.room_name } }) { stream ->
                        val hostName = stream.host_name?.takeIf { it.isNotBlank() } ?: "Host"
                        val cardKey = stream.id.ifBlank { stream.room_name }
                        Surface(
                            onClick = { onSelectLive(stream) },
                            color = cardBg,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = if (isDarkMode) 0.35f else 0.16f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lives_grid_card_$cardKey")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFF3B1D6E), Color(0xFF1A0F36))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .border(2.dp, LiveRed, CircleShape)
                                            .padding(2.dp)
                                    ) {
                                        MegaAvatar(
                                            avatarResName = stream.host_avatar_url.orEmpty(),
                                            name = hostName,
                                            size = 52.dp,
                                            isOnline = true,
                                            hasStoryRing = false
                                        )
                                    }
                                    Surface(
                                        color = LiveRed,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(7.dp)
                                    ) {
                                        Text(
                                            text = "LIVE",
                                            color = Color.White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(7.dp)
                                    ) {
                                        Text(
                                            text = formatViewerCountLabel(stream.viewer_count),
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Column {
                                    com.example.ui.components.OwnerNameBadge(
                                        name = hostName,
                                        isVerified = stream.is_host_verified,
                                        handle = stream.host_username,
                                        userId = stream.host_id,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor,
                                        badgeSize = 14.dp,
                                        badgeLeadingSpacing = 4.dp
                                    )
                                    Text(
                                        text = stream.title.ifBlank { "Live now" },
                                        fontSize = 12.sp,
                                        color = subTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchLivesBottomSheet(
    liveStreams: List<LiveStreamRow>,
    onDismiss: () -> Unit,
    onSelectLive: (LiveStreamRow) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("watch_lives_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Text(
                text = "Live Streams",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (liveStreams.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No active live streams right now",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(liveStreams, key = { it.id.ifBlank { it.room_name } }) { stream ->
                        LiveStreamFeedCard(
                            stream = stream,
                            onClick = { onSelectLive(stream) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun LiveStreamFeedCard(
    stream: LiveStreamRow,
    onClick: () -> Unit,
    onHeartClick: () -> Unit = onClick,
    onCommentClick: () -> Unit = onClick,
    previewRoom: Room? = null,
    previewVideoTrack: VideoTrack? = null,
    modifier: Modifier = Modifier
) {
    val hostName = stream.host_name?.takeIf { it.isNotBlank() } ?: "Host"
    val hostHandle = stream.host_username?.takeIf { it.isNotBlank() }?.let { if (it.startsWith("@")) it else "@$it" } ?: "@host"
    val title = stream.title.ifBlank { "Live now" }
    val cardKey = stream.id.ifBlank { stream.room_name }
    val formattedTime = remember(stream.started_at) {
        if (!stream.started_at.isNullOrBlank()) {
            SupabaseClient.formatSupabasePostTime(stream.started_at)
        } else "Just now"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .clickable(onClick = onClick)
            .testTag("live_feed_card_$cardKey")
    ) {
        // 1. Header: Avatar (Deep Purple ring) + Full Name + verified ONLY if true + @username • Time (NO 3 dots)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .border(2.dp, LiveDeepPurple, CircleShape)
                    .padding(2.dp)
            ) {
                MegaAvatar(
                    avatarResName = stream.host_avatar_url.orEmpty(),
                    name = hostName,
                    size = 40.dp,
                    isOnline = true,
                    hasStoryRing = false
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                com.example.ui.components.OwnerNameBadge(
                    name = hostName,
                    isVerified = stream.is_host_verified,
                    handle = stream.host_username,
                    userId = stream.host_id,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    badgeSize = 16.dp,
                    badgeLeadingSpacing = 6.dp,
                    verifiedTestTag = "live_post_verified_$cardKey"
                )
                Text(
                    text = "$hostHandle • $formattedTime",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
            }
        }

        // 2. Title: OUTSIDE the video, aligned with post header text
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onBackground,
            lineHeight = 20.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("live_post_title_$cardKey")
        )

        // 3. Video area: Edge-to-edge full screen width, NO horizontal padding, NO rounded corners on sides
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .background(Color(0xFF0E0A18))
                .clickable(onClick = onClick)
                .testTag("live_video_area_$cardKey"),
            contentAlignment = Alignment.Center
        ) {
            if (previewVideoTrack != null) {
                VideoTrackView(
                    videoTrack = previewVideoTrack,
                    passedRoom = previewRoom,
                    mirror = false,
                    scaleType = ScaleType.Fill,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Live host blurred backdrop (NO red Videocam icon and NO "Tap to watch Live" placeholder)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFF281748), Color(0xFF100B1C)))),
                    contentAlignment = Alignment.Center
                ) {
                    Box(modifier = Modifier.blur(22.dp).alpha(0.65f)) {
                        MegaAvatar(
                            avatarResName = stream.host_avatar_url.orEmpty(),
                            name = hostName,
                            size = 220.dp,
                            isOnline = false,
                            hasStoryRing = false
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f))
                    )
                }
            }

            // Inside video ONLY: Red pill "LIVE" + Black blur pill "X watching" at top-left
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = LiveRed,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "LIVE",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.60f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = "Watching",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${formatViewerCountLabel(stream.viewer_count)} watching",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 4. Bottom of post: Far right Heart + real count + Comment + real count
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onHeartClick)
                        .testTag("live_feed_heart_$cardKey")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FavoriteBorder,
                        contentDescription = "Likes",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatViewerCountLabel(stream.heart_count),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onCommentClick)
                        .testTag("live_feed_comment_$cardKey")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatViewerCountLabel(stream.comment_count),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

@Composable
fun GoLiveScreen(
    onClose: () -> Unit,
    onStartLive: (title: String, visibility: String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var liveTitle by remember { mutableStateOf("") }
    var selectedVisibility by remember { mutableStateOf("followers") } // "followers" or "public"
    var useFrontCamera by remember { mutableStateOf(true) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] ?: hasCameraPermission
        hasAudioPermission = grants[Manifest.permission.RECORD_AUDIO] ?: hasAudioPermission
        if (!hasCameraPermission || !hasAudioPermission) {
            Toast.makeText(context, "Camera and microphone permissions are required to Go Live", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission || !hasAudioPermission) {
            permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("go_live_screen"),
        color = Color.Black
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasCameraPermission) {
                val previewView = remember {
                    PreviewView(context).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                }
                DisposableEffect(useFrontCamera, lifecycleOwner) {
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    val executor = ContextCompat.getMainExecutor(context)
                    cameraProviderFuture.addListener({
                        runCatching {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val selector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
                        }
                    }, executor)
                    onDispose {
                        runCatching { cameraProviderFuture.get().unbindAll() }
                    }
                }
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF120E1D)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Allow Camera & Mic access to preview your Live",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.45f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("go_live_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Go Live", tint = Color.White)
                }

                IconButton(
                    onClick = { useFrontCamera = !useFrontCamera },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("go_live_flip_camera_button")
                ) {
                    Icon(Icons.Filled.FlipCameraAndroid, contentDescription = "Flip Camera", tint = Color.White)
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = liveTitle,
                    onValueChange = { liveTitle = it },
                    placeholder = {
                        Text(
                            text = "What's your Live about?",
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = LiveRed,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
                        focusedContainerColor = Color.Black.copy(alpha = 0.45f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.45f),
                        cursorColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("go_live_title_input")
                )

                // Privacy picker: "Followers Only" (default) / "Public"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = if (selectedVisibility == "followers") LiveDeepPurple else Color.White.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedVisibility = "followers" }
                            .testTag("go_live_privacy_followers")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.People,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Followers Only",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        color = if (selectedVisibility == "public") LiveDeepPurple else Color.White.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedVisibility = "public" }
                            .testTag("go_live_privacy_public")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Public,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Public",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (!hasCameraPermission || !hasAudioPermission) {
                            permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                        } else {
                            onStartLive(liveTitle.trim(), selectedVisibility)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveRed),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("go_live_start_button")
                ) {
                    Icon(Icons.Filled.Videocam, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Start Live",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiveRoomScreen(
    liveState: ActiveLiveStreamState,
    room: Room?,
    localVideoTrack: VideoTrack?,
    remoteVideoTrack: VideoTrack?,
    remoteParticipantTiles: List<LiveRemoteParticipantTile> = emptyList(),
    comments: List<LiveCommentUi>,
    floatingHearts: List<FloatingHeartUi>,
    joinRequests: List<LiveJoinRequestUi> = emptyList(),
    isFrontCamera: Boolean = true,
    isMicMuted: Boolean = false,
    onFlipCamera: () -> Unit = {},
    onSendComment: (String) -> Unit,
    onSendHeart: () -> Unit,
    onDoubleTapHeart: (Float, Float) -> Unit = { _, _ -> onSendHeart() },
    onRequestJoinLive: () -> Unit = {},
    onLeaveCoHost: () -> Unit = {},
    onToggleCoHostMicMute: () -> Unit = {},
    onRespondJoinRequest: (LiveJoinRequestUi, Boolean) -> Unit = { _, _ -> },
    onShareLive: () -> Unit = {},
    onEndOrLeaveLive: () -> Unit,
    onDismissEnded: () -> Unit
) {
    val context = LocalContext.current
    var commentDraft by remember { mutableStateOf("") }
    val commentFocusRequester = remember { FocusRequester() }
    val commentsListState = rememberLazyListState()
    var showEndLiveConfirmDialog by remember { mutableStateOf(false) }
    var showReportLiveSheet by remember { mutableStateOf(false) }
    var reportingLiveComment by remember { mutableStateOf<LiveCommentUi?>(null) }
    val currentLiveUserId = remember { SupabaseClient.currentAuthUserId().orEmpty() }

    // 4-Hour Live Timer calculation from started_at
    val startedAtEpochMs = remember(liveState.startedAt, liveState.liveId) {
        SupabaseClient.parseIsoEpochMs(liveState.startedAt).let { parsed ->
            if (parsed > 0L) parsed else System.currentTimeMillis()
        }
    }
    var elapsedMinutes by remember(startedAtEpochMs) {
        mutableLongStateOf(((System.currentTimeMillis() - startedAtEpochMs).coerceAtLeast(0L)) / 60_000L)
    }
    LaunchedEffect(startedAtEpochMs, liveState.isEnded) {
        while (!liveState.isEnded) {
            elapsedMinutes = ((System.currentTimeMillis() - startedAtEpochMs).coerceAtLeast(0L)) / 60_000L
            delay(1_000L)
        }
    }

    val clampedMinutes = elapsedMinutes.coerceIn(0L, 240L)
    val elapsedHoursPart = clampedMinutes / 60L
    val elapsedMinutesPart = clampedMinutes % 60L
    val timerLabel = remember(elapsedHoursPart, elapsedMinutesPart) {
        String.format(Locale.US, "%02d:%02d / 04:00", elapsedHoursPart, elapsedMinutesPart)
    }

    // 10-Min Warning Banner at 03:50 (230 minutes) - shown ONCE for 10 seconds
    var hasShownTenMinWarning by remember(liveState.liveId) { mutableStateOf(false) }
    var showTenMinWarningBanner by remember(liveState.liveId) { mutableStateOf(false) }
    LaunchedEffect(elapsedMinutes, liveState.isHost, liveState.isEnded) {
        if (liveState.isHost && !hasShownTenMinWarning && !liveState.isEnded && elapsedMinutes in 230L..239L) {
            hasShownTenMinWarning = true
            showTenMinWarningBanner = true
            delay(10_000L)
            showTenMinWarningBanner = false
        }
    }

    val isFourHourLimitReached = elapsedMinutes >= 240L

    // Auto-close viewer 2s after Live ends (either host ended or 04:00 reached)
    LaunchedEffect(liveState.isHost, liveState.isEnded, isFourHourLimitReached) {
        if (!liveState.isHost && (liveState.isEnded || isFourHourLimitReached)) {
            delay(2_000L)
            onDismissEnded()
        }
    }

    // Focus comment input when user tapped Comment button on Live feed post
    LaunchedEffect(liveState.focusCommentsOnOpen) {
        if (liveState.focusCommentsOnOpen) {
            delay(250L)
            runCatching { commentFocusRequester.requestFocus() }
        }
    }

    // Back button / gesture handling: Host ALWAYS sees End Live confirmation everywhere!
    BackHandler {
        when {
            liveState.isHost && isFourHourLimitReached -> onEndOrLeaveLive()
            liveState.isHost && !liveState.isEnded -> showEndLiveConfirmDialog = true
            liveState.isEnded -> onDismissEnded()
            else -> onEndOrLeaveLive()
        }
    }

    val joinPermissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val camOk = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val micOk = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (camOk && micOk) {
            onRequestJoinLive()
        } else {
            Toast.makeText(context, "Camera & mic permissions are required to join Live", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(comments.size) {
        if (comments.isNotEmpty()) {
            commentsListState.animateScrollToItem(comments.lastIndex)
        }
    }

    val hostTileTrack = remember(remoteParticipantTiles, liveState.hostId, remoteVideoTrack) {
        remoteParticipantTiles.firstOrNull { it.identity == liveState.hostId }?.videoTrack
            ?: remoteVideoTrack
            ?: remoteParticipantTiles.firstOrNull()?.videoTrack
    }
    val activeMainTrack = if (liveState.isHost) localVideoTrack else hostTileTrack

    // Collect up to 4 co-host small video tiles (when co-hosts join)
    val coHostSmallTiles = remember(
        liveState.isHost,
        liveState.isCoHost,
        liveState.hostId,
        localVideoTrack,
        remoteParticipantTiles,
        hostTileTrack
    ) {
        val list = mutableListOf<Triple<String, String, VideoTrack>>()
        if (!liveState.isHost && liveState.isCoHost && localVideoTrack != null) {
            list.add(Triple("local_cohost", "You", localVideoTrack))
        }
        remoteParticipantTiles.forEach { tile ->
            val isMainHostTile = !liveState.isHost && (
                tile.identity == liveState.hostId ||
                    (liveState.hostId.isBlank() && tile.videoTrack == hostTileTrack)
                )
            if (!isMainHostTile) {
                tile.videoTrack?.let { track ->
                    list.add(Triple(tile.identity, tile.name.ifBlank { "Guest" }, track))
                }
            }
        }
        list.take(4)
    }

    // Draggable offset for co-host small video container (bottom-right default)
    var coHostDragOffsetX by remember { mutableFloatStateOf(0f) }
    var coHostDragOffsetY by remember { mutableFloatStateOf(0f) }

    // 4-Hour Limit Reached Dialog for Host
    if (liveState.isHost && isFourHourLimitReached && !liveState.isEnded) {
        AlertDialog(
            onDismissRequest = { onEndOrLeaveLive() },
            title = {
                Text(
                    text = "Live ended - 4 hour limit reached!",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color.White
                )
            },
            text = {
                Text(
                    text = "Live ended - 4 hour limit reached! Thanks for going live!",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.90f)
                )
            },
            confirmButton = {
                Button(
                    onClick = onEndOrLeaveLive,
                    colors = ButtonDefaults.buttonColors(containerColor = LiveDeepPurple),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("live_limit_ok_button")
                ) {
                    Text("OK", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = Color(0xFF1E1B2E),
            modifier = Modifier.testTag("live_time_limit_dialog")
        )
    }

    if (showReportLiveSheet) {
        val liveEv = remember(liveState.liveId, liveState.title, liveState.hostFullName) {
            kotlinx.serialization.json.buildJsonObject {
                put("title", kotlinx.serialization.json.JsonPrimitive(liveState.title))
                put("host_name", kotlinx.serialization.json.JsonPrimitive(liveState.hostFullName))
                put("host_username", kotlinx.serialization.json.JsonPrimitive(liveState.hostUsername))
                put("viewer_count", kotlinx.serialization.json.JsonPrimitive(liveState.viewerCount))
            }
        }
        com.example.ui.components.UniversalReportBottomSheet(
            headerLabel = "Report Live Stream",
            questionText = "Why are you reporting this live stream?",
            reportType = "live",
            reporterId = currentLiveUserId,
            reportedUserId = liveState.hostId.takeIf { it.isNotBlank() },
            liveStreamId = liveState.liveId,
            evidence = liveEv,
            onDismiss = { showReportLiveSheet = false }
        )
    }

    reportingLiveComment?.let { lc ->
        val lcEv = remember(lc.id, lc.text) {
            kotlinx.serialization.json.buildJsonObject {
                put("author_name", kotlinx.serialization.json.JsonPrimitive(lc.fullName.ifBlank { lc.username }))
                put("comment_text", kotlinx.serialization.json.JsonPrimitive(lc.text.take(280)))
                put("live_title", kotlinx.serialization.json.JsonPrimitive(liveState.title))
            }
        }
        com.example.ui.components.UniversalReportBottomSheet(
            headerLabel = "Report Live Comment",
            questionText = "Why are you reporting this comment?",
            reportType = "live_comment",
            reporterId = currentLiveUserId,
            reportedUserId = lc.userId.takeIf { it.isNotBlank() },
            liveStreamId = liveState.liveId,
            commentId = lc.id,
            evidence = lcEv,
            onDismiss = { reportingLiveComment = null }
        )
    }

    // End Live Confirmation Dialog for Host (shown on End Live, X button, or Back)
    if (showEndLiveConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showEndLiveConfirmDialog = false },
            title = {
                Text(
                    text = "Are you sure you want to end this Live?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color.White
                )
            },
            text = {
                Text(
                    text = "Your viewers will no longer see you.",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndLiveConfirmDialog = false
                        onEndOrLeaveLive()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveEndMaroon),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("confirm_end_live_button")
                ) {
                    Text("End Live", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEndLiveConfirmDialog = false },
                    modifier = Modifier.testTag("cancel_end_live_button")
                ) {
                    Text("Cancel", color = Color.Gray, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = Color(0xFF1E1B2E),
            modifier = Modifier.testTag("end_live_confirm_dialog")
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_room_screen"),
        color = Color.Black
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(liveState.liveId) {
                    detectTapGestures(
                        onDoubleTap = { tapOffset ->
                            val xFrac = if (size.width > 0) (tapOffset.x / size.width.toFloat()).coerceIn(0.05f, 0.96f) else 0.9f
                            val yFrac = if (size.height > 0) (tapOffset.y / size.height.toFloat()).coerceIn(0.15f, 0.90f) else 0.8f
                            onDoubleTapHeart(xFrac, yFrac)
                        }
                    )
                }
        ) {
            // Full screen live video / black screen fallback (NO profile picture in center)
            if (activeMainTrack != null) {
                VideoTrackView(
                    videoTrack = activeMainTrack,
                    passedRoom = room,
                    mirror = if (liveState.isHost) isFrontCamera else false,
                    scaleType = ScaleType.Fill,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (liveState.isConnecting) "Connecting to live..." else "Video off",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Readability scrim over video
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.56f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
            )

            // Co-Host small draggable video tiles (max 4 joiners) at bottom-right
            if (coHostSmallTiles.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 148.dp)
                        .offset { IntOffset(coHostDragOffsetX.roundToInt(), coHostDragOffsetY.roundToInt()) }
                        .pointerInput(coHostSmallTiles.size) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                coHostDragOffsetX += dragAmount.x
                                coHostDragOffsetY += dragAmount.y
                            }
                        }
                        .testTag("live_cohost_tiles_container"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    coHostSmallTiles.forEach { (id, name, track) ->
                        Box(
                            modifier = Modifier
                                .size(width = 96.dp, height = 136.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(2.dp, LiveDeepPurple, RoundedCornerShape(14.dp))
                                .background(Color.Black)
                        ) {
                            VideoTrackView(
                                videoTrack = track,
                                passedRoom = room,
                                mirror = (id == "local_cohost" && isFrontCamera),
                                scaleType = ScaleType.Fill,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(4.dp)
                            ) {
                                Text(
                                    text = name,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Top overlay:
            // Row 1 (clean): Full Name (untruncated) + followers on LEFT | [LIVE] [👁️ Count] [Flip] [X] on RIGHT
            // Row 2 (own line): Title bold white left-aligned with drop shadow
            // Row 3 (centered under Title): Timer pill "00:00 / 04:00"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        com.example.ui.components.OwnerNameBadge(
                            name = liveState.hostFullName.ifBlank { "Host" },
                            isVerified = false,
                            userId = liveState.hostId,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            style = TextStyle(shadow = LiveTextShadow),
                            badgeSize = 16.dp,
                            textTestTag = "live_host_full_name"
                        )
                        Text(
                            text = formatFollowerCountLabel(liveState.hostFollowerCount),
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(shadow = LiveTextShadow),
                            modifier = Modifier.testTag("live_host_followers")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            color = LiveRed,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("live_badge_pill")
                        ) {
                            Text(
                                text = "LIVE",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            color = Color.Black.copy(alpha = 0.50f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Visibility,
                                    contentDescription = "Viewers",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = formatViewerCountLabel(liveState.viewerCount),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("live_viewer_count")
                                )
                            }
                        }

                        if (liveState.isHost || liveState.isCoHost) {
                            IconButton(
                                onClick = onFlipCamera,
                                modifier = Modifier
                                    .size(34.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("live_flip_camera_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FlipCameraAndroid,
                                    contentDescription = "Flip Camera",
                                    tint = Color.White
                                )
                            }
                        }

                        if (!liveState.isHost) {
                            IconButton(
                                onClick = { showReportLiveSheet = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("live_report_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = "Report live stream",
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (liveState.isHost) {
                                    showEndLiveConfirmDialog = true
                                } else {
                                    onEndOrLeaveLive()
                                }
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("live_close_x_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Leave or close live",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Row 2: Title on its OWN line, bold white left-aligned with drop shadow
                Text(
                    text = liveState.title.ifBlank { "Live now" },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = LiveTextShadow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_top_title")
                )

                // Top-center Timer pill directly under Title ("00:00 / 04:00")
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("live_timer_pill")
                    ) {
                        Text(
                            text = timerLabel,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // 10-minute warning banner at 03:50 (Deep Purple, shows once for 10 seconds)
                if (showTenMinWarningBanner) {
                    Surface(
                        color = LiveDeepPurple,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_ten_min_warning_banner")
                    ) {
                        Text(
                            text = "Your Live will end in 10 minutes! Say bye to your viewers!",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Host incoming Co-Host Join Request popup
                if (liveState.isHost) {
                    joinRequests.firstOrNull()?.let { request ->
                        Surface(
                            color = Color(0xFF1F1638).copy(alpha = 0.94f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, LiveDeepPurple, RoundedCornerShape(14.dp))
                                .testTag("live_join_request_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MegaAvatar(
                                    avatarResName = request.avatarUrl,
                                    name = request.fullName,
                                    size = 34.dp,
                                    isOnline = false,
                                    hasStoryRing = false
                                )
                                Text(
                                    text = "${request.fullName} wants to Join Live",
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { onRespondJoinRequest(request, false) },
                                    modifier = Modifier.testTag("decline_join_request_button")
                                ) {
                                    Text("Decline", color = Color.White.copy(alpha = 0.78f), fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = { onRespondJoinRequest(request, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = LiveDeepPurple),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("accept_join_request_button")
                                ) {
                                    Text("Accept", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Floating Hearts on RIGHT SIDE (x = 85%-95% width, y = 85% -> 30% height, Deep Purple + Pink, 2.5s wiggle + fade)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("live_hearts_overlay")
            ) {
                val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                floatingHearts.forEach { heart ->
                    RightFloatingLiveHeart(
                        heart = heart,
                        maxWidthPx = widthPx,
                        maxHeightPx = heightPx
                    )
                }
            }

            // Bottom overlay stack: Left comments + Comment input + ONE horizontal bottom action bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyColumn(
                    state = commentsListState,
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .heightIn(max = 220.dp)
                        .testTag("live_comments_list"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(comments, key = { it.id }) { item ->
                        Box(
                            modifier = Modifier.combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    if (!item.isSystemJoin && !item.userId.equals(currentLiveUserId, ignoreCase = true)) {
                                        reportingLiveComment = item
                                    }
                                }
                            )
                        ) {
                            LiveCommentBubble(comment = item)
                        }
                    }
                }

                // Bottom input bar: Streamer 40.dp circular avatar with Deep Purple ring on left + "Add comment" + Deep Purple Send
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .border(2.dp, LiveDeepPurple, CircleShape)
                            .padding(2.dp)
                            .testTag("live_host_avatar_ring")
                    ) {
                        MegaAvatar(
                            avatarResName = liveState.hostAvatarUrl,
                            name = liveState.hostFullName,
                            size = 40.dp,
                            isOnline = false,
                            hasStoryRing = false
                        )
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (commentDraft.isEmpty()) {
                                    Text(
                                        text = "Add comment",
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 14.sp
                                    )
                                }
                                BasicTextField(
                                    value = commentDraft,
                                    onValueChange = { commentDraft = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                                    cursorBrush = SolidColor(Color.White),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            if (commentDraft.isNotBlank()) {
                                                onSendComment(commentDraft)
                                                commentDraft = ""
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(commentFocusRequester)
                                        .testTag("live_comment_input")
                                )
                            }
                        }
                    }

                    Surface(
                        color = LiveDeepPurple,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(42.dp)
                            .minimumInteractiveComponentSize()
                            .clickable {
                                if (commentDraft.isNotBlank()) {
                                    onSendComment(commentDraft)
                                    commentDraft = ""
                                }
                            }
                            .testTag("live_send_comment_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send comment",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Bottom ONE horizontal row: Heart + count, Comment + count, Join Live (viewer) or End Live (host)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        LiveBottomActionCount(
                            icon = Icons.Filled.Favorite,
                            count = liveState.heartsCount,
                            tint = Color.White,
                            contentDescription = "Send heart",
                            testTag = "live_heart_button",
                            onClick = onSendHeart
                        )
                        LiveBottomActionCount(
                            icon = Icons.Filled.ChatBubbleOutline,
                            count = comments.size,
                            tint = Color.White,
                            contentDescription = "Focus comment",
                            testTag = "live_comment_count_button",
                            onClick = { runCatching { commentFocusRequester.requestFocus() } }
                        )
                    }

                    when {
                        liveState.isHost -> {
                            Surface(
                                color = LiveEndMaroon,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { showEndLiveConfirmDialog = true }
                                    .testTag("live_end_button")
                            ) {
                                Text(
                                    text = "End Live",
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                )
                            }
                        }

                        liveState.isCoHost -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = onToggleCoHostMicMute,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .testTag("live_cohost_mute_button")
                                ) {
                                    Icon(
                                        imageVector = if (isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                        contentDescription = if (isMicMuted) "Unmute" else "Mute",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Surface(
                                    color = LiveEndMaroon,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(onClick = onLeaveCoHost)
                                        .testTag("live_leave_join_button")
                                ) {
                                    Text(
                                        text = "Leave Join",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        else -> {
                            Surface(
                                color = if (liveState.joinRequestPending) Color.White.copy(alpha = 0.25f) else LiveDeepPurple,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = !liveState.joinRequestPending) {
                                        val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (hasCam && hasMic) {
                                            onRequestJoinLive()
                                        } else {
                                            joinPermissionsLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                                        }
                                    }
                                    .testTag("live_join_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = "Join Live",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (liveState.joinRequestPending) "Requested..." else "Join Live",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // "Live ended" overlay shown to viewers when Host ends stream (auto-closes after 2 seconds)
            if (liveState.isEnded || (!liveState.isHost && isFourHourLimitReached)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.82f))
                        .testTag("live_ended_overlay"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MegaAvatar(
                            avatarResName = liveState.hostAvatarUrl,
                            name = liveState.hostFullName,
                            size = 84.dp,
                            isOnline = false,
                            hasStoryRing = false
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isFourHourLimitReached) "Live ended" else "Live ended",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Host ended Live",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onDismissEnded,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.testTag("live_ended_done_button")
                        ) {
                            Text("Back", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCommentBubble(comment: LiveCommentUi) {
    if (comment.isSystemJoin) {
        Surface(
            color = Color.Black.copy(alpha = 0.42f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("live_comment_bubble_${comment.id}")
        ) {
            Text(
                text = "${comment.fullName.ifBlank { comment.username.removePrefix("@") }} joined",
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
        return
    }

    val displayAuthor = comment.fullName.takeIf { it.isNotBlank() }
        ?: "@${comment.username.removePrefix("@")}"
    val badgeDir = com.example.ui.components.LocalMegaChatBadgeDirectory.current
    val isCommentAuthorOwner = com.example.ui.components.isOwnerIdentity(
        name = displayAuthor,
        handle = comment.username,
        userId = comment.userId,
        directory = badgeDir
    )
    Surface(
        color = if (isCommentAuthorOwner) Color.Transparent else LiveDeepPurple.copy(alpha = 0.62f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .then(
                if (isCommentAuthorOwner) {
                    ownerSpiderWebBubbleModifier(
                        isMine = true,
                        isDarkMode = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                } else {
                    Modifier
                }
            )
            .testTag("live_comment_bubble_${comment.id}")
    ) {
        Box {
            Row(
                modifier = Modifier.padding(
                    start = 10.dp,
                    end = if (isCommentAuthorOwner) 22.dp else 10.dp,
                    top = 6.dp,
                    bottom = 6.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MegaAvatar(
                    avatarResName = comment.avatarUrl,
                    name = displayAuthor,
                    size = 24.dp,
                    isOnline = false,
                    hasStoryRing = false
                )
                Column {
                    com.example.ui.components.OwnerNameBadge(
                        name = displayAuthor,
                        isVerified = isCommentAuthorOwner,
                        isOwner = isCommentAuthorOwner,
                        handle = comment.username,
                        userId = comment.userId,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        badgeSize = 13.dp
                    )
                    com.example.ui.components.LinkifiedText(
                        text = comment.text,
                        isOwn = true,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
            if (isCommentAuthorOwner) {
                Text(
                    text = "🕷",
                    fontSize = 10.sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveBottomActionCount(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int,
    tint: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Text(
            text = formatViewerCountLabel(count),
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun RightFloatingLiveHeart(
    heart: FloatingHeartUi,
    maxWidthPx: Float,
    maxHeightPx: Float
) {
    val progress = remember(heart.id) { Animatable(0f) }
    LaunchedEffect(heart.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = heart.durationMs, easing = LinearEasing)
        )
    }
    val p = progress.value
    val targetLaneX = maxWidthPx * (0.85f + (heart.horizontalBias * 0.08f))
    val startX = (heart.tapStartXFraction?.let { maxWidthPx * it } ?: targetLaneX)
    val startY = (heart.tapStartYFraction?.let { maxHeightPx * it } ?: (maxHeightPx * 0.83f))
    val endY = maxHeightPx * 0.30f

    // Blend X quickly into right lane (85%..95%) with slight wiggle
    val blendFactor = (p * 2.5f).coerceIn(0f, 1f)
    val baseX = startX + ((targetLaneX - startX) * blendFactor)
    val wigglePx = sin(p * PI.toFloat() * 3.5f + heart.horizontalBias * 6f) * 18f
    val xPx = (baseX + wigglePx).roundToInt()
    val yPx = (startY + ((endY - startY) * p)).roundToInt()

    val alpha = when {
        p < 0.1f -> p / 0.1f
        p > 0.72f -> ((1f - p) / 0.28f).coerceIn(0f, 1f)
        else -> 1f
    }
    val tint = if (heart.isPink) LivePinkHeart else LiveDeepPurple

    Icon(
        imageVector = Icons.Filled.Favorite,
        contentDescription = null,
        tint = tint,
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .alpha(alpha)
            .size((heart.sizeDp + (p * 6f)).dp)
    )
}

fun formatViewerCountLabel(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000f)
        count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000f)
        else -> "$count"
    }
}

fun formatFollowerCountLabel(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM followers", count / 1_000_000f)
        count >= 1_000 -> String.format(Locale.US, "%.1fK followers", count / 1_000f)
        count == 1 -> "1 follower"
        else -> "$count followers"
    }
}
