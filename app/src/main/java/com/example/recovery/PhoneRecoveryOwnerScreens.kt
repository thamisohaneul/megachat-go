package com.example.recovery

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.PeepEntity
import com.example.data.UserProfileState
import com.example.network.ProfilePrivacyAndLikesApi
import com.example.network.SupabaseClient
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.Locale

private enum class OwnerRecoveryStep {
    MAIN,
    PIN_SETUP,
    TRUSTED_PEEPS,
    TEST_RESULT
}

/**
 * Sections 1, 2, 3, and 4: Owner Phone Recovery Screen (`Settings > Privacy > Phone Recovery`).
 * No app name/logo header inside Recovery screens.
 */
@Composable
fun PhoneRecoveryOwnerScreen(
    profile: UserProfileState,
    peeps: List<PeepEntity>,
    controller: PhoneRecoveryController,
    onVerifyPassword: (String, (Boolean, String?) -> Unit) -> Unit,
    onOpenHelpAFriend: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val settings by controller.settings.collectAsState()
    val trustedIds by controller.trustedIds.collectAsState()
    val pinIsSet by controller.pinIsSet.collectAsState()
    val activeSession by controller.activeOwnerSession.collectAsState()
    val isLoading by controller.isLoadingOwnerState.collectAsState()

    var currentStep by remember { mutableStateOf(OwnerRecoveryStep.MAIN) }
    var permissionState by remember { mutableStateOf(PhoneRecoveryLocationHelper.getPermissionState(context)) }
    var trustedNamesMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var connectedCandidates by remember { mutableStateOf<List<TrustedPeepCandidate>>(emptyList()) }
    var isLoadingCandidates by remember { mutableStateOf(false) }

    var showDisableConfirm by remember { mutableStateOf(false) }
    var showWhileInUseEnableDialog by remember { mutableStateOf(false) }
    var showMissingRequirementDialog by remember { mutableStateOf<String?>(null) }
    var missingActionType by remember { mutableStateOf<String?>(null) }
    var isToggling by remember { mutableStateOf(false) }
    var isTestingRecovery by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<RecoveryTestResult?>(null) }
    var testError by remember { mutableStateOf<String?>(null) }
    var pendingEnableAfterPermission by remember { mutableStateOf(false) }

    fun openAppLocationSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    val fgPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        PhoneRecoveryApi.markLocationPermissionAsked(context)
        val updated = PhoneRecoveryLocationHelper.getPermissionState(context)
        permissionState = updated
        if (pendingEnableAfterPermission) {
            pendingEnableAfterPermission = false
            when (updated) {
                RecoveryLocationPermissionState.ALWAYS -> {
                    scope.launch {
                        isToggling = true
                        controller.setRecoveryEnabled(profile.id, true)
                            .onFailure { Toast.makeText(context, it.message ?: "Enable failed", Toast.LENGTH_SHORT).show() }
                        isToggling = false
                    }
                }
                RecoveryLocationPermissionState.WHILE_IN_USE -> {
                    showWhileInUseEnableDialog = true
                }
                RecoveryLocationPermissionState.DENIED,
                RecoveryLocationPermissionState.NOT_ASKED -> {
                    missingActionType = "PERMISSION_DENIED"
                    showMissingRequirementDialog = "Location permission is required before turning Phone Recovery on."
                }
            }
        }
    }

    val bgPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        permissionState = PhoneRecoveryLocationHelper.getPermissionState(context)
    }

    // Re-check permission state cleanly when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionState = PhoneRecoveryLocationHelper.getPermissionState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(profile.id) {
        controller.ensureSubscribedAndSync(profile.id)
    }

    // Resolve names for trusted peeps + connected peeps list
    LaunchedEffect(profile.id, trustedIds, peeps) {
        if (!SupabaseClient.isValidUuid(profile.id)) return@LaunchedEffect
        isLoadingCandidates = true
        try {
            val cleanSelf = profile.id.trim()
            val connected = ProfilePrivacyAndLikesApi.fetchConnectedPeepIds(cleanSelf)
                .map { it.trim() }
                .filter { SupabaseClient.isValidUuid(it) && !it.equals(cleanSelf, ignoreCase = true) }
                .distinct()
            val allIds = (connected + trustedIds.filter { SupabaseClient.isValidUuid(it) }).distinct()
            val profilesById = if (allIds.isNotEmpty()) {
                SupabaseClient.fetchProfilesBatch(allIds, forceRefresh = false)
            } else emptyMap()
            val localPeepsById = peeps.associateBy { it.id.removePrefix("peep_").trim().lowercase() }

            val nameMap = LinkedHashMap<String, String>()
            val candidateList = ArrayList<TrustedPeepCandidate>()
            allIds.forEach { uid ->
                val row = profilesById[uid] ?: profilesById[uid.lowercase()]
                val local = localPeepsById[uid.lowercase()]
                val name = row?.full_name?.takeIf { it.isNotBlank() }
                    ?: row?.display_name?.takeIf { it.isNotBlank() }
                    ?: local?.name?.takeIf { it.isNotBlank() }
                    ?: row?.username?.takeIf { it.isNotBlank() }
                    ?: "User"
                val rawHandle = row?.username?.takeIf { it.isNotBlank() } ?: local?.handle.orEmpty()
                val atHandle = rawHandle.trim().let { if (it.startsWith("@")) it else if (it.isBlank()) "@user" else "@$it" }
                val avatar = row?.avatar_url?.takeIf { it.isNotBlank() } ?: local?.avatarResName.orEmpty()
                if (uid in trustedIds || trustedIds.any { it.equals(uid, true) }) {
                    nameMap[uid] = name
                }
                if (uid in connected || uid in trustedIds) {
                    candidateList.add(
                        TrustedPeepCandidate(
                            userId = uid,
                            fullName = name,
                            handle = atHandle,
                            avatarUrl = avatar,
                            isTrusted = trustedIds.any { it.equals(uid, true) }
                        )
                    )
                }
            }
            trustedNamesMap = nameMap
            connectedCandidates = candidateList.sortedBy { it.fullName.lowercase() }
        } finally {
            isLoadingCandidates = false
        }
    }

    fun runSingleRecoveryTest() {
        if (!pinIsSet) {
            missingActionType = "PIN"
            showMissingRequirementDialog = "Set a 6-digit Recovery PIN before running Test Recovery."
            return
        }
        if (trustedIds.isEmpty()) {
            missingActionType = "TRUSTED"
            showMissingRequirementDialog = "Select at least one trusted peep first."
            return
        }
        if (!PhoneRecoveryLocationHelper.hasForegroundLocationPermission(context)) {
            fgPermLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
            return
        }
        if (!PhoneRecoveryLocationHelper.isGpsOrNetworkEnabled(context)) {
            testError = "Phone GPS / Location service is turned off. Turn on Location in system settings."
            currentStep = OwnerRecoveryStep.TEST_RESULT
            return
        }

        isTestingRecovery = true
        testError = null
        currentStep = OwnerRecoveryStep.TEST_RESULT
        scope.launch {
            val loc = PhoneRecoveryLocationHelper.captureSingleFix(context, allowCoarseFallback = false)
            if (loc == null) {
                isTestingRecovery = false
                testResult = null
                testError = "GPS timed out or location unavailable. Move near a window or check phone location settings."
                return@launch
            }
            val place = PhoneRecoveryLocationHelper.reverseGeocode(context, loc.latitude, loc.longitude, forceRefresh = true)
            val nowIso = Instant.now().toString()
            val battery = PhoneRecoveryLocationHelper.getBatteryPercent(context)
            // Update last_test_at ONLY on real GPS success; does NOT create session or insert location rows
            controller.recordSuccessfulTestTimestamp(profile.id, nowIso)
            testResult = RecoveryTestResult(
                lat = loc.latitude,
                lng = loc.longitude,
                accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else 0f,
                batteryPercent = battery,
                capturedAtIso = nowIso,
                capturedAtDisplay = PhoneRecoveryFormatters.formatTimestampReadable(nowIso),
                place = place
            )
            isTestingRecovery = false
        }
    }

    fun handleEnableToggleRequested(targetOn: Boolean) {
        if (!targetOn) {
            showDisableConfirm = true
            return
        }
        if (!pinIsSet) {
            missingActionType = "PIN"
            showMissingRequirementDialog = "Set a 6-digit Recovery PIN before enabling Phone Recovery."
            return
        }
        if (trustedIds.isEmpty()) {
            missingActionType = "TRUSTED"
            showMissingRequirementDialog = "Add at least one trusted peep before enabling Phone Recovery."
            return
        }
        val perm = PhoneRecoveryLocationHelper.getPermissionState(context)
        permissionState = perm
        when (perm) {
            RecoveryLocationPermissionState.ALWAYS -> {
                scope.launch {
                    isToggling = true
                    controller.setRecoveryEnabled(profile.id, true)
                        .onFailure { Toast.makeText(context, it.message ?: "Enable failed", Toast.LENGTH_SHORT).show() }
                    isToggling = false
                }
            }
            RecoveryLocationPermissionState.WHILE_IN_USE -> {
                showWhileInUseEnableDialog = true
            }
            RecoveryLocationPermissionState.NOT_ASKED,
            RecoveryLocationPermissionState.DENIED -> {
                pendingEnableAfterPermission = true
                fgPermLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }
        }
    }

    when (currentStep) {
        OwnerRecoveryStep.PIN_SETUP -> {
            PhoneRecoveryPinScreen(
                profile = profile,
                isChangeMode = pinIsSet,
                isDarkMode = profile.isDarkMode,
                onVerifyPassword = onVerifyPassword,
                onSubmitPinRpc = { pin -> controller.savePin(profile.id, pin) },
                onSuccess = { currentStep = OwnerRecoveryStep.MAIN },
                onCancel = { currentStep = OwnerRecoveryStep.MAIN }
            )
            return
        }
        OwnerRecoveryStep.TRUSTED_PEEPS -> {
            PhoneRecoveryTrustedPeepsScreen(
                ownerId = profile.id,
                candidates = connectedCandidates,
                trustedIds = trustedIds,
                isLoading = isLoadingCandidates,
                isDarkMode = profile.isDarkMode,
                onToggleTrusted = { targetId, wasTrusted ->
                    controller.toggleTrustedPeep(profile.id, targetId, wasTrusted)
                },
                onBack = { currentStep = OwnerRecoveryStep.MAIN }
            )
            return
        }
        OwnerRecoveryStep.TEST_RESULT -> {
            PhoneRecoveryTestResultScreen(
                isDarkMode = profile.isDarkMode,
                isLoading = isTestingRecovery,
                result = testResult,
                errorMessage = testError,
                onOpenLocationSettings = { openAppLocationSettings() },
                onTestAgain = { runSingleRecoveryTest() },
                onDone = { currentStep = OwnerRecoveryStep.MAIN }
            )
            return
        }
        OwnerRecoveryStep.MAIN -> Unit
    }

    BackHandler { onBack() }

    val bg = MaterialTheme.colorScheme.background
    val cardColor = if (profile.isDarkMode) Color(0xFF171326) else Color(0xFFF9F8FE)
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("phone_recovery_settings_screen")
    ) {
        // Header (No app name / logo)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("phone_recovery_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = onBg)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Phone Recovery",
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = onBg,
                modifier = Modifier.weight(1f)
            )
            if (isLoading || isToggling) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(end = 14.dp)
                        .size(20.dp),
                    strokeWidth = 2.dp,
                    color = DeepPurplePrimary
                )
            }
        }
        HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Active session banner on owner's device (Section 6)
                if (activeSession != null) {
                    Surface(
                        color = Color(0xFFDC2626).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFDC2626).copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = null,
                                tint = Color(0xFFDC2626)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Recovery session active, location sharing ON",
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = onBg,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { controller.stopActiveSessionAsOwner() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Stop", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Hero Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = if (profile.isDarkMode) {
                                    listOf(Color(0xFF331B6B), Color(0xFF1A1038))
                                } else {
                                    listOf(Color(0xFF5B21B6), Color(0xFF7C3AED))
                                }
                            )
                        )
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(38.dp)
                            )
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFF5B21B6),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Find this phone",
                                fontFamily = InterFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "If it is lost or stolen, a trusted peep can start recovery with your PIN.",
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }

                // Master Toggle Card
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isToggling) {
                                handleEnableToggleRequested(!settings.enabled)
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Phone Recovery",
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = onBg
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Location stays off until recovery starts.",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = muted
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = settings.enabled,
                            onCheckedChange = { handleEnableToggleRequested(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DeepPurplePrimary
                            ),
                            modifier = Modifier.testTag("phone_recovery_toggle")
                        )
                    }
                }

                // Honest Status Card
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Device Readiness",
                            fontFamily = InterFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = onBg
                        )
                        RecoveryStatusRow(
                            label = "Recovery ON",
                            value = if (settings.enabled) "Active" else "OFF",
                            valueColor = if (settings.enabled) Color(0xFF10B981) else muted
                        )
                        RecoveryStatusRow(
                            label = "Location permission",
                            value = permissionState.label,
                            valueColor = when (permissionState) {
                                RecoveryLocationPermissionState.ALWAYS -> Color(0xFF10B981)
                                RecoveryLocationPermissionState.WHILE_IN_USE -> Color(0xFFD97706)
                                else -> Color(0xFFDC2626)
                            },
                            actionLabel = if (permissionState != RecoveryLocationPermissionState.ALWAYS) "Update" else null,
                            onAction = {
                                when (permissionState) {
                                    RecoveryLocationPermissionState.WHILE_IN_USE -> {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                            openAppLocationSettings()
                                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            bgPermLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                                        }
                                    }
                                    RecoveryLocationPermissionState.NOT_ASKED -> {
                                        fgPermLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                    RecoveryLocationPermissionState.DENIED -> openAppLocationSettings()
                                    RecoveryLocationPermissionState.ALWAYS -> Unit
                                }
                            }
                        )
                        if (permissionState == RecoveryLocationPermissionState.WHILE_IN_USE) {
                            Text(
                                text = "While-in-use permission means recovery may stop if the app is closed or screen locked. Choose \"Allow all the time\" in Settings for locked-phone tracking.",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = Color(0xFFD97706)
                            )
                        }
                        RecoveryStatusRow(
                            label = "Recovery PIN",
                            value = if (pinIsSet) "Set" else "Not set",
                            valueColor = if (pinIsSet) Color(0xFF10B981) else Color(0xFFD97706)
                        )
                        val namesSummary = if (trustedIds.isEmpty()) {
                            "0 selected"
                        } else {
                            val resolvedNames = trustedIds.mapNotNull { id ->
                                trustedNamesMap[id] ?: trustedNamesMap.entries.firstOrNull { it.key.equals(id, true) }?.value
                            }
                            if (resolvedNames.isNotEmpty()) {
                                "${trustedIds.size} • ${resolvedNames.take(3).joinToString(", ")}${if (resolvedNames.size > 3) " +${resolvedNames.size - 3}" else ""}"
                            } else {
                                "${trustedIds.size} selected"
                            }
                        }
                        RecoveryStatusRow(
                            label = "Trusted peeps",
                            value = namesSummary,
                            valueColor = if (trustedIds.isNotEmpty()) onBg else Color(0xFFD97706)
                        )
                        RecoveryStatusRow(
                            label = "Last test time",
                            value = PhoneRecoveryFormatters.formatTimestampReadable(settings.lastTestAt),
                            valueColor = muted
                        )
                    }
                }

                // Working Action Buttons
                Button(
                    onClick = { runSingleRecoveryTest() },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("phone_recovery_test_button")
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Test Recovery", fontFamily = InterFontFamily, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { currentStep = OwnerRecoveryStep.PIN_SETUP },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("phone_recovery_pin_button")
                    ) {
                        Icon(Icons.Filled.Pin, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (pinIsSet) "Change PIN" else "Create PIN",
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { currentStep = OwnerRecoveryStep.TRUSTED_PEEPS },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("phone_recovery_trusted_button")
                    ) {
                        Icon(Icons.Filled.Group, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Trusted Peeps",
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenHelpAFriend,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("phone_recovery_help_friend_button")
                ) {
                    Icon(Icons.Filled.PersonSearch, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Help a Friend Recover",
                        fontFamily = InterFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Security Warning Card
                Surface(
                    color = Color(0xFFD97706).copy(alpha = 0.12f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Only trusted peeps with your PIN can start recovery. Never share your PIN publicly.",
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = onBg
                        )
                    }
                }

                Text(
                    text = "Location is used only during an active recovery session.",
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    color = muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                )
            }
        }
    }

    // Confirm Disable Dialog
    if (showDisableConfirm) {
        AlertDialog(
            onDismissRequest = { showDisableConfirm = false },
            title = { Text("Turn off Phone Recovery?") },
            text = {
                Text("Your PIN and trusted peeps stay saved, but nobody can start recovery for this phone while it is OFF.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDisableConfirm = false
                        scope.launch {
                            isToggling = true
                            controller.setRecoveryEnabled(profile.id, false)
                                .onFailure { Toast.makeText(context, it.message ?: "Disable failed", Toast.LENGTH_SHORT).show() }
                            isToggling = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Turn Off", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisableConfirm = false }) { Text("Cancel") }
            }
        )
    }

    // While-in-use honest permission guidance when turning ON
    if (showWhileInUseEnableDialog) {
        AlertDialog(
            onDismissRequest = { showWhileInUseEnableDialog = false },
            title = { Text("Background Location Notice") },
            text = {
                Text(
                    "Your location permission is set to \"While in use\". Phone Recovery may not send updates when the phone is locked or the app is closed.\n\nFor best protection, tap Open Settings and choose \"Allow all the time\"."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWhileInUseEnableDialog = false
                        openAppLocationSettings()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                ) {
                    Text("Open Settings", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showWhileInUseEnableDialog = false
                        scope.launch {
                            isToggling = true
                            controller.setRecoveryEnabled(profile.id, true)
                                .onFailure { Toast.makeText(context, it.message ?: "Enable failed", Toast.LENGTH_SHORT).show() }
                            isToggling = false
                        }
                    }
                ) {
                    Text("Enable anyway (app open only)")
                }
            }
        )
    }

    // Missing Prerequisite Guide Dialog (never fakes ON)
    showMissingRequirementDialog?.let { msg ->
        AlertDialog(
            onDismissRequest = { showMissingRequirementDialog = null },
            title = { Text("Complete Setup First") },
            text = { Text(msg) },
            confirmButton = {
                Button(
                    onClick = {
                        val action = missingActionType
                        showMissingRequirementDialog = null
                        missingActionType = null
                        when (action) {
                            "PIN" -> currentStep = OwnerRecoveryStep.PIN_SETUP
                            "TRUSTED" -> currentStep = OwnerRecoveryStep.TRUSTED_PEEPS
                            "PERMISSION_DENIED" -> openAppLocationSettings()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                ) {
                    val btnLabel = when (missingActionType) {
                        "PIN" -> "Set PIN"
                        "TRUSTED" -> "Select Peeps"
                        "PERMISSION_DENIED" -> "Open Settings"
                        else -> "OK"
                    }
                    Text(btnLabel, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showMissingRequirementDialog = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun RecoveryStatusRow(
    label: String,
    value: String,
    valueColor: Color,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 13.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontFamily = InterFontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 210.dp)
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, color = DeepPurplePrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Section 3: Trusted Peeps selector using existing followers/following/peeps.
 */
@Composable
fun PhoneRecoveryTrustedPeepsScreen(
    ownerId: String,
    candidates: List<TrustedPeepCandidate>,
    trustedIds: Set<String>,
    isLoading: Boolean,
    isDarkMode: Boolean,
    onToggleTrusted: suspend (String, Boolean) -> Result<Set<String>>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var busyIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val filtered = remember(candidates, query, ownerId) {
        val q = query.trim().lowercase()
        candidates.filter { item ->
            !item.userId.equals(ownerId, ignoreCase = true) &&
                (q.isBlank() ||
                    item.fullName.lowercase().contains(q) ||
                    item.handle.lowercase().contains(q))
        }
    }
    val selectedCount = trustedIds.size
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("phone_recovery_trusted_peeps_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = onBg)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Trusted Peeps",
                    fontFamily = InterFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onBg
                )
                Text(
                    text = "$selectedCount selected",
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    color = DeepPurplePrimary,
                    fontWeight = FontWeight.Medium
                )
            }
            Button(
                onClick = onBack,
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(end = 10.dp)
            ) {
                Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

        if (selectedCount == 0) {
            Surface(
                color = Color(0xFFD97706).copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add at least one trusted peep or nobody can start recovery for you.",
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        color = onBg
                    )
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search followers or following") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (isLoading && candidates.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DeepPurplePrimary)
            }
        } else if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = if (query.isBlank()) "Follow or connect with peeps first to choose someone you trust." else "No peeps match \"$query\".",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = muted,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.userId }) { candidate ->
                    val isSelected = trustedIds.any { it.equals(candidate.userId, true) }
                    val rowBusy = candidate.userId in busyIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !rowBusy) {
                                busyIds = busyIds + candidate.userId
                                scope.launch {
                                    onToggleTrusted(candidate.userId, isSelected)
                                        .onFailure { err ->
                                            Toast.makeText(context, err.message ?: "Update failed", Toast.LENGTH_SHORT).show()
                                        }
                                    busyIds = busyIds - candidate.userId
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MegaAvatar(
                            avatarResName = candidate.avatarUrl,
                            name = candidate.fullName,
                            size = 46.dp,
                            ownerId = candidate.userId
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = candidate.fullName,
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = onBg
                            )
                            Text(
                                text = candidate.handle,
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = muted
                            )
                        }
                        if (rowBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = DeepPurplePrimary)
                        } else {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = {
                                    busyIds = busyIds + candidate.userId
                                    scope.launch {
                                        onToggleTrusted(candidate.userId, isSelected)
                                            .onFailure { err ->
                                                Toast.makeText(context, err.message ?: "Update failed", Toast.LENGTH_SHORT).show()
                                            }
                                        busyIds = busyIds - candidate.userId
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = DeepPurplePrimary)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Section 4: Local Test Recovery result screen (NEVER transmits location to trusted peeps or starts session).
 */
@Composable
fun PhoneRecoveryTestResultScreen(
    isDarkMode: Boolean,
    isLoading: Boolean,
    result: RecoveryTestResult?,
    errorMessage: String?,
    onOpenLocationSettings: () -> Unit,
    onTestAgain: () -> Unit,
    onDone: () -> Unit
) {
    BackHandler(enabled = !isLoading) { onDone() }
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = if (isDarkMode) Color(0xFF171326) else Color(0xFFF9F8FE)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("phone_recovery_test_result_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDone, enabled = !isLoading) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = onBg)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Test Recovery",
                fontFamily = InterFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = onBg
            )
        }
        HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = DeepPurplePrimary)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Getting one GPS fix on this device...", fontFamily = InterFontFamily, color = onBg, fontWeight = FontWeight.Medium)
                    Text("Nothing is sent to trusted peeps.", fontFamily = InterFontFamily, fontSize = 12.5.sp, color = muted)
                }
            }
        } else if (result == null) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(52.dp))
                    Text("Test Could Not Complete", fontFamily = InterFontFamily, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = onBg)
                    Text(
                        text = errorMessage ?: "Unable to get a GPS fix right now.",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        color = muted,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = onOpenLocationSettings, modifier = Modifier.height(48.dp)) {
                            Text("Open Settings")
                        }
                        Button(
                            onClick = onTestAgain,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Test Again", color = Color.White)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Test successful",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Test successful",
                        fontFamily = InterFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981)
                    )
                }

                // Place name card
                Surface(color = cardColor, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = result.place.bigPlace,
                            fontFamily = InterFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = onBg
                        )
                        if (result.place.subPlace.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = result.place.subPlace,
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp,
                                color = muted
                            )
                        }
                    }
                }

                // Mini local map pin preview (drawn locally; sends zero network tracking)
                Surface(
                    color = if (isDarkMode) Color(0xFF1B1336) else Color(0xFFEDE9FE),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val step = 40f
                            var x = 0f
                            while (x < size.width) {
                                drawLine(Color(0xFF7C3AED).copy(alpha = 0.12f), Offset(x, 0f), Offset(x, size.height))
                                x += step
                            }
                            var y = 0f
                            while (y < size.height) {
                                drawLine(Color(0xFF7C3AED).copy(alpha = 0.12f), Offset(0f, y), Offset(size.width, y))
                                y += step
                            }
                            drawCircle(Color(0xFF7C3AED).copy(alpha = 0.22f), radius = 38.dp.toPx(), center = center)
                            drawCircle(Color(0xFF7C3AED), radius = 14.dp.toPx(), center = center)
                            drawCircle(Color.White, radius = 14.dp.toPx(), center = center, style = Stroke(width = 3.dp.toPx()))
                        }
                        Text(
                            text = "This Device Pin",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepPurplePrimary,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp)
                        )
                    }
                }

                Surface(color = cardColor, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        RecoveryStatusRow("Latitude", String.format(Locale.US, "%.6f", result.lat), onBg)
                        RecoveryStatusRow("Longitude", String.format(Locale.US, "%.6f", result.lng), onBg)
                        RecoveryStatusRow("Accuracy", "${result.accuracyMeters.toInt()} m", onBg)
                        RecoveryStatusRow("Time", result.capturedAtDisplay, muted)
                    }
                }

                Surface(
                    color = DeepPurplePrimary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Location shown only on this device, not sent to trusted peeps.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = onBg,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onTestAgain,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Again")
                    }
                    Button(
                        onClick = onDone,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
