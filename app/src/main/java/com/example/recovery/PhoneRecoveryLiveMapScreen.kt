package com.example.recovery

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.network.SupabaseClient
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import java.util.Locale

/**
 * Sections 7 & 8: Live Recovery Map + Commands (Ring Phone, Lost Message, Copy Coordinates, Go to Maps, Stop).
 * Clean full-screen UI with NO app name or logo header.
 */
@Composable
fun PhoneRecoveryLiveMapScreen(
    sessionId: String,
    owner: TrustedOwnerItem,
    currentUserId: String,
    currentUserName: String,
    currentUserPhone: String,
    isDarkMode: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var sessionState by remember(sessionId) { mutableStateOf<PhoneRecoverySession?>(null) }
    var trailPoints by remember(sessionId) { mutableStateOf<List<PhoneRecoveryLocationPoint>>(emptyList()) }
    var commandsList by remember(sessionId) { mutableStateOf<List<PhoneRecoveryCommand>>(emptyList()) }
    var currentPlace by remember(sessionId) {
        mutableStateOf(ReverseGeocodePlace("Waiting for GPS...", "", unavailable = true))
    }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    var mapMode by remember(currentUserId) {
        mutableStateOf(PhoneRecoveryApi.getSavedMapMode(context, currentUserId))
    }
    var is3DEnabled by remember(currentUserId) {
        mutableStateOf(PhoneRecoveryApi.getSaved3DEnabled(context, currentUserId))
    }
    var autoFollow by remember { mutableStateOf(true) }
    var showLayersPopover by remember { mutableStateOf(false) }
    var showLostMessageDialog by remember { mutableStateOf(false) }
    var showStopConfirmDialog by remember { mutableStateOf(false) }
    var isStopping by remember { mutableStateOf(false) }
    var isSendingCommand by remember { mutableStateOf(false) }

    var lostMessageInput by remember(currentUserName) {
        val cleanName = currentUserName.ifBlank { "me" }
        mutableStateOf("This phone is lost. Please call $cleanName.")
    }
    var lostPhoneInput by remember(currentUserPhone) { mutableStateOf(currentUserPhone) }

    var pulsePhase by remember { mutableFloatStateOf(0f) }
    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var activeStyleRef by remember { mutableStateOf<Style?>(null) }

    // Determine latest known coordinate from either latest location row or session last_*
    val latestPoint = remember(trailPoints, sessionState) {
        val fromTrail = trailPoints.lastOrNull()
        val sess = sessionState
        if (fromTrail != null) {
            fromTrail
        } else if (sess?.lastLat != null && sess.lastLng != null) {
            PhoneRecoveryLocationPoint(
                sessionId = sess.id,
                ownerId = sess.ownerId,
                lat = sess.lastLat,
                lng = sess.lastLng,
                bearing = sess.lastBearing,
                speed = sess.lastSpeed,
                accuracy = sess.lastAccuracy,
                battery = sess.lastBattery,
                recordedAt = sess.lastSeenAt ?: sess.startedAt
            )
        } else {
            null
        }
    }

    val latestLat = latestPoint?.lat
    val latestLng = latestPoint?.lng
    val lastSeenIso = latestPoint?.recordedAt ?: sessionState?.lastSeenAt
    val lastSeenEpoch = PhoneRecoveryFormatters.parseIsoEpochMs(lastSeenIso)
    val isEnded = sessionState?.status?.let {
        it.equals("stopped", true) || it.equals("expired", true)
    } == true || (sessionState?.expiresAt?.let {
        val exp = PhoneRecoveryFormatters.parseIsoEpochMs(it)
        exp > 0L && nowMs > exp
    } == true)

    val isOffline60s = !isEnded && (lastSeenEpoch == 0L || (nowMs - lastSeenEpoch) >= 60_000L)
    val effectiveBattery = latestPoint?.battery ?: sessionState?.lastBattery

    // Tick clock & pulse animation while screen is open
    LaunchedEffect(Unit) {
        while (isActive) {
            nowMs = System.currentTimeMillis()
            pulsePhase = (pulsePhase + 0.08f) % 1f
            delay(180L)
        }
    }

    // Load initial session, locations, commands + subscribe ONCE per sessionId
    DisposableEffect(sessionId) {
        val ch = SupabaseClient.channel("phone-recovery-viewer-$sessionId")
        val job = scope.launch {
            PhoneRecoveryApi.fetchSessionById(sessionId).onSuccess { sessionState = it }
            PhoneRecoveryApi.fetchSessionLocations(sessionId).onSuccess { trailPoints = it }
            PhoneRecoveryApi.fetchSessionCommands(sessionId).onSuccess { commandsList = it }

            ch.addPostgresChange(
                schema = "public",
                table = "phone_recovery_sessions",
                filter = "id=eq.$sessionId"
            ).addPostgresChange(
                schema = "public",
                table = "phone_recovery_locations",
                filter = "session_id=eq.$sessionId"
            ).addPostgresChange(
                schema = "public",
                table = "phone_recovery_commands",
                filter = "session_id=eq.$sessionId"
            ).onPostgresChanges { payload ->
                scope.launch {
                    val table = payload["table"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
                    val rec = (payload["record"] as? JsonObject) ?: (payload["new"] as? JsonObject)
                    if (rec != null) {
                        when {
                            table.contains("locations") || (table.isBlank() && rec.containsKey("lat")) -> {
                                val pt = PhoneRecoveryApi.parseLocationJson(rec)
                                if (pt.sessionId == sessionId) {
                                    trailPoints = (trailPoints + pt).distinctBy {
                                        it.id.ifBlank { "${it.recordedAt}_${it.lat}_${it.lng}" }
                                    }
                                }
                            }
                            table.contains("commands") || (table.isBlank() && rec.containsKey("type")) -> {
                                val cmd = PhoneRecoveryApi.parseCommandJson(rec)
                                if (cmd.sessionId == sessionId) {
                                    commandsList = (listOf(cmd) + commandsList.filterNot { it.id == cmd.id })
                                }
                            }
                            else -> {
                                val s = PhoneRecoveryApi.parseSessionJson(rec)
                                if (s.id == sessionId) sessionState = s
                            }
                        }
                    } else {
                        PhoneRecoveryApi.fetchSessionById(sessionId).onSuccess { sessionState = it }
                        PhoneRecoveryApi.fetchSessionLocations(sessionId).onSuccess { trailPoints = it }
                        PhoneRecoveryApi.fetchSessionCommands(sessionId).onSuccess { commandsList = it }
                    }
                }
            }.connect()
        }

        onDispose {
            job.cancel()
            runCatching { ch.unsubscribe() }
        }
    }

    // Fallback light refresh every 20s only while not ended (covers missed websocket packets gracefully)
    LaunchedEffect(sessionId, isEnded) {
        if (isEnded) return@LaunchedEffect
        while (isActive) {
            delay(20_000L)
            PhoneRecoveryApi.fetchSessionById(sessionId).onSuccess { sessionState = it }
            PhoneRecoveryApi.fetchSessionLocations(sessionId).onSuccess { pts ->
                if (pts.isNotEmpty()) trailPoints = pts
            }
            PhoneRecoveryApi.fetchSessionCommands(sessionId).onSuccess { cmds ->
                commandsList = cmds
            }
        }
    }

    // Throttled reverse geocoding whenever latest coordinates arrive
    LaunchedEffect(latestLat, latestLng) {
        if (latestLat != null && latestLng != null) {
            currentPlace = PhoneRecoveryLocationHelper.reverseGeocode(context, latestLat, latestLng)
        }
    }

    // Sync MapLibre overlays + camera on style / coordinate / pulse changes
    LaunchedEffect(activeStyleRef, trailPoints, latestLat, latestLng, isOffline60s, pulsePhase) {
        val style = activeStyleRef ?: return@LaunchedEffect
        if (style.isFullyLoaded) {
            PhoneRecoveryMapStyles.syncRecoveryOverlays(
                style = style,
                points = trailPoints,
                latestLat = latestLat,
                latestLng = latestLng,
                latestAccuracyM = latestPoint?.accuracy,
                isOffline = isOffline60s || isEnded,
                pulsePhase = pulsePhase
            )
        }
    }

    LaunchedEffect(mapRef, latestLat, latestLng, autoFollow) {
        val m = mapRef ?: return@LaunchedEffect
        if (autoFollow && latestLat != null && latestLng != null) {
            val targetZoom = if (m.cameraPosition.zoom < 12.0) 16.0 else m.cameraPosition.zoom
            val tilt = if (is3DEnabled) 48.0 else m.cameraPosition.tilt
            m.animateCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(LatLng(latestLat, latestLng))
                        .zoom(targetZoom)
                        .tilt(tilt)
                        .build()
                ),
                650
            )
        }
    }

    BackHandler {
        onBack()
    }

    val ringCmd = remember(commandsList) {
        commandsList.firstOrNull { it.type.equals("ring", true) }
    }
    val lostCmd = remember(commandsList) {
        commandsList.firstOrNull { it.type.equals("lost_message", true) }
    }
    val isRingActive = ringCmd != null && (ringCmd.status.equals("pending", true) || ringCmd.status.equals("delivered", true))

    val cardBg = if (isDarkMode) Color(0xFF161224).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.97f)
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("phone_recovery_live_map_screen")
    ) {
        // Full-Screen MapLibre MapView
        val mapView = remember {
            MapLibre.getInstance(context.applicationContext)
            MapView(context).apply { onCreate(null) }
        }

        DisposableEffect(lifecycleOwner, mapView) {
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                runCatching { mapView.onStart() }
            }
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                runCatching { mapView.onResume() }
            }
            val obs = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> runCatching { mapView.onStart() }
                    Lifecycle.Event.ON_RESUME -> runCatching { mapView.onResume() }
                    Lifecycle.Event.ON_PAUSE -> runCatching { mapView.onPause() }
                    Lifecycle.Event.ON_STOP -> runCatching { mapView.onStop() }
                    Lifecycle.Event.ON_DESTROY -> runCatching { mapView.onDestroy() }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(obs)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(obs)
                runCatching { mapView.onPause() }
                runCatching { mapView.onStop() }
                runCatching { mapView.onDestroy() }
            }
        }

        LaunchedEffect(mapRef, mapMode, isDarkMode, is3DEnabled) {
            val m = mapRef ?: return@LaunchedEffect
            m.setStyle(PhoneRecoveryMapStyles.buildStyleBuilder(mapMode, isDarkMode, is3DEnabled)) { loadedStyle ->
                activeStyleRef = loadedStyle
                if (mapMode == RecoveryMapMode.STANDARD) {
                    PhoneRecoveryMapStyles.applyStandard3DBuildingsIfSupported(loadedStyle, is3DEnabled)
                }
                val tiltDeg = if (is3DEnabled) 48.0 else 0.0
                val curTarget = if (latestLat != null && latestLng != null) LatLng(latestLat, latestLng) else m.cameraPosition.target
                if (curTarget != null) {
                    m.animateCamera(
                        CameraUpdateFactory.newCameraPosition(
                            CameraPosition.Builder()
                                .target(curTarget)
                                .zoom(if (m.cameraPosition.zoom < 4.0) 15.5 else m.cameraPosition.zoom)
                                .tilt(tiltDeg)
                                .build()
                        ),
                        450
                    )
                }
            }
        }

        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        mapRef = map
                        map.uiSettings.isCompassEnabled = false
                        map.uiSettings.isAttributionEnabled = false
                        map.uiSettings.isLogoEnabled = false
                        map.addOnCameraMoveStartedListener { reason ->
                            if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                                autoFollow = false
                            }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Floating Top Bar Card (NO app name / logo)
        Surface(
            color = cardBg,
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = onBg)
                }
                MegaAvatar(
                    avatarResName = owner.avatarUrl,
                    name = owner.fullName,
                    size = 38.dp,
                    ownerId = owner.ownerId
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${owner.fullName}'s phone",
                        fontFamily = InterFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = onBg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val badgeColor = when {
                            isEnded -> Color(0xFFDC2626)
                            isOffline60s -> Color(0xFF6B7280)
                            else -> Color(0xFF10B981)
                        }
                        val badgeLabel = when {
                            isEnded -> "Ended"
                            isOffline60s -> "Offline"
                            else -> "Live"
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(badgeColor)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = badgeLabel,
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeColor
                        )
                        if (effectiveBattery != null) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.Filled.BatteryStd,
                                contentDescription = "Battery",
                                tint = muted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$effectiveBattery%",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = muted
                            )
                        }
                    }
                }
            }
        }

        // Right-Side Map Controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MapFloatingControlButton(
                icon = Icons.Filled.Layers,
                label = "Layers",
                active = showLayersPopover,
                cardBg = cardBg,
                onClick = { showLayersPopover = !showLayersPopover }
            )
            MapFloatingControlButton(
                icon = Icons.Filled.Explore,
                label = "Reset compass north",
                active = false,
                cardBg = cardBg,
                onClick = {
                    mapRef?.let { m ->
                        m.animateCamera(
                            CameraUpdateFactory.newCameraPosition(
                                CameraPosition.Builder(m.cameraPosition).bearing(0.0).build()
                            ),
                            350
                        )
                    }
                }
            )
            MapFloatingControlButton(
                icon = Icons.Filled.MyLocation,
                label = "Recenter & auto-follow",
                active = autoFollow,
                cardBg = cardBg,
                onClick = {
                    autoFollow = !autoFollow
                    if (autoFollow && latestLat != null && latestLng != null) {
                        mapRef?.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(LatLng(latestLat, latestLng), 16.5),
                            500
                        )
                    }
                }
            )
            MapFloatingControlButton(
                icon = Icons.Filled.Add,
                label = "Zoom in",
                active = false,
                cardBg = cardBg,
                onClick = { mapRef?.animateCamera(CameraUpdateFactory.zoomIn(), 250) }
            )
            MapFloatingControlButton(
                icon = Icons.Filled.Remove,
                label = "Zoom out",
                active = false,
                cardBg = cardBg,
                onClick = { mapRef?.animateCamera(CameraUpdateFactory.zoomOut(), 250) }
            )
            MapFloatingControlButton(
                icon = Icons.Filled.LocationCity,
                label = "Toggle 3D buildings & tilt",
                active = is3DEnabled,
                cardBg = cardBg,
                onClick = {
                    val next = !is3DEnabled
                    is3DEnabled = next
                    PhoneRecoveryApi.save3DEnabled(context, currentUserId, next)
                    if (!mapMode.supports3DBuildings && next) {
                        Toast.makeText(
                            context,
                            "3D camera tilt enabled (3D buildings require MegaChat or Standard mode)",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }

        // Layers Popover
        if (showLayersPopover) {
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(20.dp),
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 78.dp, end = 66.dp)
                    .width(268.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Map Layers",
                        fontFamily = InterFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = onBg
                    )
                    // Exact order: MegaChat, Standard, Satellite, Hybrid, Terrain
                    RecoveryMapMode.entries.forEach { mode ->
                        val selected = mode == mapMode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) DeepPurplePrimary.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable {
                                    mapMode = mode
                                    PhoneRecoveryApi.saveMapMode(context, currentUserId, mode)
                                    showLayersPopover = false
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.title,
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) DeepPurplePrimary else onBg
                                )
                                Text(
                                    text = mode.subtitle,
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.sp,
                                    color = muted
                                )
                            }
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = DeepPurplePrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    // 3D buildings toggle (honestly disabled on raster Satellite/Hybrid/Terrain)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "3D buildings",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (mapMode.supports3DBuildings) onBg else muted
                            )
                            Text(
                                text = if (mapMode.supports3DBuildings) "Extruded buildings & 3D tilt" else "Vector maps only (MegaChat/Standard)",
                                fontSize = 11.sp,
                                color = muted
                            )
                        }
                        Switch(
                            checked = is3DEnabled && mapMode.supports3DBuildings,
                            enabled = mapMode.supports3DBuildings,
                            onCheckedChange = {
                                is3DEnabled = it
                                PhoneRecoveryApi.save3DEnabled(context, currentUserId, it)
                            }
                        )
                    }

                    // Traffic toggle (honestly disabled — no commercial traffic API key)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Traffic",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = muted
                            )
                            Text(
                                text = "Unavailable (no live traffic API key)",
                                fontSize = 11.sp,
                                color = muted
                            )
                        }
                        Switch(checked = false, enabled = false, onCheckedChange = {})
                    }
                }
            }
        }

        // Bottom Sheet: Location Telemetry, Commands & Ended Summary
        Surface(
            color = cardBg,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            tonalElevation = 10.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isEnded) {
                    // Section 9 Ended Audit Summary
                    Surface(
                        color = Color(0xFFDC2626).copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Recovery Session Ended",
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFDC2626)
                            )
                            Text(
                                text = "Started: ${PhoneRecoveryFormatters.formatTimestampReadable(sessionState?.startedAt)}",
                                fontSize = 12.sp,
                                color = onBg
                            )
                            Text(
                                text = "Ended: ${PhoneRecoveryFormatters.formatTimestampReadable(sessionState?.stoppedAt ?: sessionState?.expiresAt)}",
                                fontSize = 12.sp,
                                color = onBg
                            )
                        }
                    }
                }

                // Place headline + badge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (latestLat == null) "Waiting for phone's first GPS fix..." else currentPlace.bigPlace,
                            fontFamily = InterFontFamily,
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = onBg,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (latestLat != null && currentPlace.subPlace.isNotBlank()) {
                            Text(
                                text = currentPlace.subPlace,
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        color = when {
                            isEnded -> Color(0xFFDC2626).copy(alpha = 0.14f)
                            isOffline60s -> Color(0xFF6B7280).copy(alpha = 0.16f)
                            else -> Color(0xFF10B981).copy(alpha = 0.15f)
                        },
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = when {
                                isEnded -> "Ended"
                                isOffline60s -> "Last location"
                                else -> "Live"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isEnded -> Color(0xFFDC2626)
                                isOffline60s -> Color(0xFF4B5563)
                                else -> Color(0xFF10B981)
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Telemetry Grid
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TelemetryCell(
                        label = "Latitude",
                        value = latestLat?.let { String.format(Locale.US, "%.6f", it) } ?: "--",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryCell(
                        label = "Longitude",
                        value = latestLng?.let { String.format(Locale.US, "%.6f", it) } ?: "--",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryCell(
                        label = "Bearing",
                        value = PhoneRecoveryFormatters.formatBearingDisplay(latestPoint?.bearing),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TelemetryCell(
                        label = "Speed",
                        value = PhoneRecoveryFormatters.formatSpeedKmh(latestPoint?.speed),
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryCell(
                        label = "Accuracy",
                        value = PhoneRecoveryFormatters.formatAccuracyMeters(latestPoint?.accuracy),
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryCell(
                        label = "Last seen",
                        value = PhoneRecoveryFormatters.formatRelativeTime(lastSeenIso, nowMs),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Command status strip if any recent command was sent
                if (ringCmd != null || lostCmd != null) {
                    val statusSummary = buildList {
                        ringCmd?.let {
                            val st = if (isOffline60s && it.status.equals("pending", true)) "Pending (phone offline)" else it.status.replaceFirstChar { c -> c.uppercase() }
                            add("Ring: $st")
                        }
                        lostCmd?.let {
                            val st = if (isOffline60s && it.status.equals("pending", true)) "Pending (phone offline)" else it.status.replaceFirstChar { c -> c.uppercase() }
                            add("Lost msg: $st")
                        }
                    }.joinToString(" • ")
                    Text(
                        text = statusSummary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = DeepPurplePrimary
                    )
                }

                // Ring & Lost Message Row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !isEnded && !isSendingCommand,
                        onClick = {
                            isSendingCommand = true
                            scope.launch {
                                val cmdType = if (isRingActive) "stop_ring" else "ring"
                                PhoneRecoveryApi.sendCommand(
                                    sessionId = sessionId,
                                    ownerId = owner.ownerId,
                                    createdBy = currentUserId,
                                    type = cmdType
                                ).onSuccess { cmd ->
                                    commandsList = listOf(cmd) + commandsList.filterNot { it.id == cmd.id }
                                    Toast.makeText(
                                        context,
                                        if (cmdType == "ring") "Ring command sent" else "Stop ring sent",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Command failed", Toast.LENGTH_SHORT).show()
                                }
                                isSendingCommand = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRingActive) Color(0xFFD97706) else DeepPurplePrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("live_map_ring_button")
                    ) {
                        Icon(
                            imageVector = if (isRingActive) Icons.Filled.NotificationsOff else Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRingActive) "Stop Ring" else "Ring Phone",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        enabled = !isEnded && !isSendingCommand,
                        onClick = { showLostMessageDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("live_map_lost_message_button")
                    ) {
                        Icon(Icons.Filled.Message, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Lost Message", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Copy Coordinates + Go to Maps + Directions Row
                val hasCoords = latestLat != null && latestLng != null
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = hasCoords,
                        onClick = {
                            if (latestLat != null && latestLng != null) {
                                val textToCopy = PhoneRecoveryFormatters.formatCoordinatesClipboardText(
                                    ownerName = owner.fullName,
                                    bigPlace = currentPlace.bigPlace,
                                    subPlace = currentPlace.subPlace,
                                    lat = latestLat,
                                    lng = latestLng,
                                    bearingDeg = latestPoint?.bearing,
                                    speedMps = latestPoint?.speed,
                                    accuracyM = latestPoint?.accuracy,
                                    lastSeenDisplay = PhoneRecoveryFormatters.formatRelativeTime(lastSeenIso, nowMs)
                                )
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Recovery Coordinates", textToCopy))
                                Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("live_map_copy_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Copy", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        enabled = hasCoords,
                        onClick = {
                            if (latestLat != null && latestLng != null) {
                                val pinLabel = "${owner.fullName}'s phone, ${currentPlace.bigPlace}"
                                PhoneRecoveryMapStyles.openExternalGoogleMaps(context, latestLat, latestLng, pinLabel)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(48.dp)
                            .testTag("live_map_go_to_maps_button")
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Go to Maps", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        enabled = hasCoords,
                        onClick = {
                            if (latestLat != null && latestLng != null) {
                                PhoneRecoveryMapStyles.openExternalDirections(context, latestLat, latestLng)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(48.dp)
                            .testTag("live_map_directions_button")
                    ) {
                        Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Route", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Stop Full-Width Red Button (or Back if already ended)
                if (!isEnded) {
                    Button(
                        enabled = !isStopping,
                        onClick = { showStopConfirmDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("live_map_stop_button")
                    ) {
                        if (isStopping) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.StopCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Stop Recovery", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Back", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Lost Message Composer Dialog
    if (showLostMessageDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSendingCommand) showLostMessageDialog = false },
            title = { Text("Send Lost Phone Message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = lostMessageInput,
                        onValueChange = { lostMessageInput = it },
                        label = { Text("Message on lost phone") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = lostPhoneInput,
                        onValueChange = { lostPhoneInput = it },
                        label = { Text("Callback phone number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSendingCommand && lostMessageInput.isNotBlank(),
                    onClick = {
                        isSendingCommand = true
                        scope.launch {
                            PhoneRecoveryApi.sendCommand(
                                sessionId = sessionId,
                                ownerId = owner.ownerId,
                                createdBy = currentUserId,
                                type = "lost_message",
                                message = lostMessageInput.trim(),
                                callNumber = lostPhoneInput.trim().takeIf { it.isNotBlank() }
                            ).onSuccess { cmd ->
                                commandsList = listOf(cmd) + commandsList.filterNot { it.id == cmd.id }
                                showLostMessageDialog = false
                                Toast.makeText(context, "Lost message sent", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Failed to send message", Toast.LENGTH_SHORT).show()
                            }
                            isSendingCommand = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                ) {
                    Text("Send", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLostMessageDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Stop Recovery Confirmation Dialog
    if (showStopConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isStopping) showStopConfirmDialog = false },
            title = { Text("Stop Phone Recovery?") },
            text = { Text("The phone will immediately stop sending location updates and close any active ring.") },
            confirmButton = {
                Button(
                    enabled = !isStopping,
                    onClick = {
                        isStopping = true
                        scope.launch {
                            PhoneRecoveryApi.stopRecoveryRpc(sessionId).onSuccess {
                                PhoneRecoveryApi.fetchSessionById(sessionId).onSuccess { sessionState = it }
                                showStopConfirmDialog = false
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Could not stop session", Toast.LENGTH_SHORT).show()
                            }
                            isStopping = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Stop Session", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopConfirmDialog = false }) { Text("Keep Active") }
            }
        )
    }
}

@Composable
private fun MapFloatingControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    cardBg: Color,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) DeepPurplePrimary else cardBg,
        shape = CircleShape,
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.size(48.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color.White else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun TelemetryCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(
                text = label,
                fontFamily = InterFontFamily,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontFamily = InterFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
