package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.DeviceSessionRow
import com.example.network.SecurityAlertRow
import com.example.network.SecurityAuthApi
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.SoftPurpleTint
import com.example.ui.theme.WarningAmber

private val LoggedOutChipBgLight = Color(0xFFF3F4F6)
private val LoggedOutChipFg = Color(0xFFB91C1C)

@Composable
fun SessionLocationExplanationDialog(
    onContinue: () -> Unit,
    onNotNow: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onNotNow,
        icon = {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = DeepPurplePrimary
            )
        },
        title = {
            Text(
                text = "Confirm your town for login security",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "Allow foreground location once so your logged-in device shows your town and country (for example, Serowe, Botswana) instead of an approximate IP city. Your location is only checked while the app is open and is never tracked in the background."
            )
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepPurplePrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("session_location_continue_button")
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onNotNow,
                modifier = Modifier.testTag("session_location_not_now_button")
            ) {
                Text("Not now")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityAlertsScreen(
    alerts: List<SecurityAlertRow>,
    sessions: List<DeviceSessionRow>,
    currentDeviceId: String,
    isRefreshing: Boolean,
    highlightAlertId: String? = null,
    onRefresh: () -> Unit,
    onSyncLocationAfterPermission: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onChangePassword: () -> Unit,
    onTrustDevice: (sessionId: String, alertId: String?, deviceId: String?) -> Unit,
    onLogoutDevice: (sessionId: String, alertId: String?, deviceId: String?, wasUnknown: Boolean, onDone: () -> Unit) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val bgColor = MaterialTheme.colorScheme.background
    val cardBg = if (isDark) Color(0xFF1A0B2E) else Color.White
    val borderColor = if (isDark) Color(0xFF342258) else Color(0xFFE9E2FF)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    var pendingLogoutSession by remember { mutableStateOf<DeviceSessionRow?>(null) }
    var pendingLogoutAlert by remember { mutableStateOf<SecurityAlertRow?>(null) }
    var showUnknownLoggedOutDialog by remember { mutableStateOf(false) }
    var showLocationExplanationDialog by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            SecurityAuthApi.hasLocationPermission(context)
        onSyncLocationAfterPermission(granted)
    }

    LaunchedEffect(Unit) {
        onRefresh()
        if (SecurityAuthApi.hasLocationPermission(context)) {
            onSyncLocationAfterPermission(true)
        } else if (!SecurityAuthApi.wasSessionLocationPromptShown(context)) {
            showLocationExplanationDialog = true
        } else {
            onSyncLocationAfterPermission(false)
        }
    }

    val activeSessions = remember(sessions) {
        SecurityAuthApi.filterVisibleDeviceSessions(sessions)
    }
    val hasUntrustedOrUnknownDevice = remember(activeSessions, alerts, currentDeviceId) {
        activeSessions.any { !it.is_trusted && it.device_id != currentDeviceId } ||
            alerts.any {
                it.isUnhandled &&
                    it.device_id != currentDeviceId &&
                    !SecurityAuthApi.isHiddenEmulatorModel(it.device_model)
            }
    }
    val sessionById = remember(sessions) { sessions.associateBy { it.id } }
    val sessionByDeviceId = remember(sessions) { sessions.groupBy { it.device_id }.mapValues { it.value.first() } }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = bgColor,
        topBar = {
            Surface(
                color = DeepPurplePrimary,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(58.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("security_alerts_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "Security alerts",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onOpenGuide,
                        modifier = Modifier.testTag("security_alerts_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = "MegaGuide Security Guide",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Shield Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF4C1D95), DeepPurplePrimary, DeepPurpleSecondary)
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = "Security Shield",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Security alerts",
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Devices logged in to your account",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                // Untrusted/Unknown Warning Banner
                if (hasUntrustedOrUnknownDevice) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDark) Color(0xFF2D1C0B) else Color(0xFFFFFBEB),
                            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Filled.WarningAmber,
                                        contentDescription = "Warning",
                                        tint = WarningAmber,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Don't recognise this device? Log it out and change your password.",
                                        color = if (isDark) Color(0xFFFDE68A) else Color(0xFF78350F),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        lineHeight = 18.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onChangePassword,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DeepPurplePrimary,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("security_banner_change_password_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Key,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Change password", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // Alerts Section Header
                item {
                    Text(
                        text = "Recent alerts",
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                    )
                }

                if (alerts.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDark) Color(0xFF2B1B4D) else SoftPurpleTint,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = "Protected",
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No security alerts",
                                    color = textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Your account is protected.",
                                    color = textSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(alerts, key = { it.id.ifBlank { "${it.device_id}_${it.created_at}" } }) { alert ->
                        val linkedSession = alert.effectiveSessionId?.let { sessionById[it] }
                            ?: alert.device_id?.let { sessionByDeviceId[it] }
                        val isCurrentDevice = !alert.device_id.isNullOrBlank() && alert.device_id == currentDeviceId
                        val isHighlighted = !highlightAlertId.isNullOrBlank() && alert.id == highlightAlertId

                        SecurityAlertCard(
                            alert = alert,
                            linkedSession = linkedSession,
                            isCurrentDevice = isCurrentDevice,
                            isHighlighted = isHighlighted,
                            isDark = isDark,
                            cardBg = cardBg,
                            borderColor = borderColor,
                            onTrust = {
                                val targetSessionId = linkedSession?.id ?: alert.effectiveSessionId.orEmpty()
                                onTrustDevice(targetSessionId, alert.id, alert.device_id)
                            },
                            onLogout = {
                                pendingLogoutAlert = alert
                                pendingLogoutSession = linkedSession
                            }
                        )
                    }
                }

                // Active Logged-in Devices Section
                item {
                    Text(
                        text = "Logged in devices",
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp, start = 2.dp)
                    )
                }

                if (activeSessions.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Devices,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Only this device is active right now.",
                                    color = textSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                } else {
                    items(activeSessions, key = { it.id.ifBlank { it.device_id } }) { session ->
                        val isThisDevice = !currentDeviceId.isBlank() && session.device_id == currentDeviceId
                        val showCurrentBadge = SecurityAuthApi.isCurrentDeviceSession(session, currentDeviceId)
                        ActiveDeviceSessionCard(
                            session = session,
                            isCurrentDevice = isThisDevice,
                            showCurrentDeviceBadge = showCurrentBadge,
                            isDark = isDark,
                            cardBg = cardBg,
                            borderColor = borderColor,
                            onLogoutClick = {
                                pendingLogoutSession = session
                                pendingLogoutAlert = null
                            }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showLocationExplanationDialog) {
        SessionLocationExplanationDialog(
            onContinue = {
                showLocationExplanationDialog = false
                SecurityAuthApi.markSessionLocationPromptShown(context)
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    )
                )
            },
            onNotNow = {
                showLocationExplanationDialog = false
                SecurityAuthApi.markSessionLocationPromptShown(context)
                onSyncLocationAfterPermission(false)
            }
        )
    }

    // Confirm Logout Dialog
    if (pendingLogoutSession != null || pendingLogoutAlert != null) {
        val targetDeviceName = SecurityAuthApi.buildSessionDeviceTitle(
            deviceBrand = pendingLogoutSession?.device_brand ?: pendingLogoutAlert?.device_brand,
            deviceModel = pendingLogoutSession?.device_model ?: pendingLogoutAlert?.device_model,
            deviceName = pendingLogoutSession?.device_name ?: pendingLogoutAlert?.device_name
        )
        val wasUnknown = pendingLogoutSession?.let { !it.is_trusted }
            ?: (pendingLogoutAlert?.isUnhandled == true)

        AlertDialog(
            onDismissRequest = {
                pendingLogoutSession = null
                pendingLogoutAlert = null
            },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Logout,
                    contentDescription = null,
                    tint = MissedCallRed
                )
            },
            title = { Text("Log out device?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This will immediately sign out $targetDeviceName from your account.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val s = pendingLogoutSession
                        val a = pendingLogoutAlert
                        pendingLogoutSession = null
                        pendingLogoutAlert = null
                        onLogoutDevice(
                            s?.id ?: a?.effectiveSessionId.orEmpty(),
                            a?.id,
                            s?.device_id ?: a?.device_id,
                            wasUnknown
                        ) {
                            if (wasUnknown) {
                                showUnknownLoggedOutDialog = true
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MissedCallRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_logout_device_button")
                ) {
                    Text("Log out device")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingLogoutSession = null
                        pendingLogoutAlert = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Unknown Device Logged Out Follow-up Dialog
    if (showUnknownLoggedOutDialog) {
        AlertDialog(
            onDismissRequest = { showUnknownLoggedOutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = DeepPurplePrimary
                )
            },
            title = { Text("Device logged out", fontWeight = FontWeight.Bold) },
            text = {
                Text("Device logged out. Change your password to protect your account?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnknownLoggedOutDialog = false
                        onChangePassword()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepPurplePrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("post_logout_change_password_button")
                ) {
                    Text("Change password")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnknownLoggedOutDialog = false }) {
                    Text("Later")
                }
            }
        )
    }
}

@Composable
private fun SecurityAlertCard(
    alert: SecurityAlertRow,
    linkedSession: DeviceSessionRow?,
    isCurrentDevice: Boolean,
    isHighlighted: Boolean,
    isDark: Boolean,
    cardBg: Color,
    borderColor: Color,
    onTrust: () -> Unit,
    onLogout: () -> Unit
) {
    val action = alert.normalizedAction
    val isPasswordChanged = action == "password_changed"
    val isLoggedOut = action == "logged_out" || linkedSession?.is_revoked == true
    val isTrusted = action == "trusted" || (linkedSession?.is_trusted == true && !isLoggedOut)

    val cardModifier = if (isHighlighted) {
        Modifier
            .fillMaxWidth()
            .border(2.dp, DeepPurpleSecondary, RoundedCornerShape(18.dp))
    } else {
        Modifier.fillMaxWidth()
    }

    val title = if (isPasswordChanged) {
        "Password changed"
    } else {
        SecurityAuthApi.buildSessionDeviceTitle(
            deviceBrand = linkedSession?.device_brand ?: alert.device_brand,
            deviceModel = linkedSession?.device_model ?: alert.device_model,
            deviceName = alert.device_name ?: linkedSession?.device_name
        )
    }
    val locationText = linkedSession?.let { SecurityAuthApi.formatSessionLocation(it) }
        ?.takeIf { it != "Unknown location" }
        ?: listOfNotNull(
            alert.current_city?.takeIf { it.isNotBlank() && !it.equals("unknown", true) }
                ?: alert.city?.takeIf { it.isNotBlank() && !it.equals("unknown", true) },
            alert.current_country?.takeIf { it.isNotBlank() && !it.equals("unknown", true) }
                ?: alert.country?.takeIf { it.isNotBlank() && !it.equals("unknown", true) }
        ).joinToString(", ").takeIf { it.isNotBlank() }
        ?: SecurityAuthApi.safeLocationLabel(alert.location)
    val timeText = SecurityAuthApi.formatDateTimeLabel(alert.created_at)

    val (chipText, chipBg, chipFg) = when {
        isPasswordChanged -> Triple("Password changed", if (isDark) Color(0xFF311F5B) else SoftPurpleTint, if (isDark) Color(0xFFDDD6FE) else DeepPurplePrimary)
        isLoggedOut -> Triple("Logged out", if (isDark) Color(0xFF2B1B20) else LoggedOutChipBgLight, LoggedOutChipFg)
        isTrusted -> Triple("Trusted", if (isDark) Color(0xFF311F5B) else SoftPurpleTint, if (isDark) Color(0xFFDDD6FE) else DeepPurplePrimary)
        else -> Triple("New", if (isDark) Color(0xFF3A260E) else Color(0xFFFFF7ED), WarningAmber)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, if (isHighlighted) DeepPurpleSecondary else borderColor),
        modifier = cardModifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF2B1B4D) else SoftPurpleTint,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPasswordChanged) Icons.Filled.Key else Icons.Filled.PhoneAndroid,
                            contentDescription = null,
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = chipBg
                        ) {
                            Text(
                                text = chipText,
                                color = chipFg,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (isCurrentDevice && !isPasswordChanged) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isTrusted) "This device • Trusted" else "This device • Waiting approval",
                            color = if (isTrusted) DeepPurpleSecondary else WarningAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!isTrusted && !isLoggedOut) {
                            Text(
                                text = "Approve from another device",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = locationText,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = timeText,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Action buttons for OTHER devices only (never self-revoke / self-approve)
            if (!isCurrentDevice && !isPasswordChanged && !isLoggedOut) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MissedCallRed.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MissedCallRed),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("alert_logout_device_button")
                    ) {
                        Text("Log out device", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (!isTrusted) {
                        Button(
                            onClick = onTrust,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepPurplePrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("alert_trust_device_button")
                        ) {
                            Text("This was me", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveDeviceSessionCard(
    session: DeviceSessionRow,
    isCurrentDevice: Boolean,
    showCurrentDeviceBadge: Boolean,
    isDark: Boolean,
    cardBg: Color,
    borderColor: Color,
    onLogoutClick: () -> Unit
) {
    val deviceTitle = SecurityAuthApi.buildSessionDeviceTitle(
        deviceBrand = session.device_brand,
        deviceModel = session.device_model,
        deviceName = session.device_name
    )
    val locationText = SecurityAuthApi.formatSessionLocation(session)
    val lastSeen = SecurityAuthApi.formatLastSeen(session.last_seen_at ?: session.created_at)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF2B1B4D) else SoftPurpleTint,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Devices,
                            contentDescription = null,
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = deviceTitle,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (showCurrentDeviceBadge) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDark) Color(0xFF1F3B2E) else Color(0xFFDCFCE7)
                            ) {
                                Text(
                                    text = "Current device",
                                    color = if (isDark) Color(0xFF86EFAC) else Color(0xFF166534),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (session.is_trusted) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDark) Color(0xFF311F5B) else SoftPurpleTint
                            ) {
                                Text(
                                    text = "Trusted",
                                    color = if (isDark) Color(0xFFDDD6FE) else DeepPurplePrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "$locationText • $lastSeen",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
            if (!isCurrentDevice) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onLogoutClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MissedCallRed.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MissedCallRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("session_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Log out", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun SecurityGuideScreen(
    onBack: () -> Unit,
    onViewSecurityAlerts: () -> Unit
) {
    BackHandler { onBack() }

    val isDark = LocalIsDarkTheme.current
    val bgColor = MaterialTheme.colorScheme.background
    val cardBg = if (isDark) Color(0xFF1A0B2E) else Color.White
    val borderColor = if (isDark) Color(0xFF342258) else Color(0xFFE9E2FF)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = bgColor,
        topBar = {
            Surface(
                color = DeepPurplePrimary,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(58.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("security_guide_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "MegaGuide",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF4C1D95), DeepPurplePrimary, DeepPurpleSecondary)
                            )
                        )
                        .padding(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = "Security Guide",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Security Guide",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "How MegaChat Go keeps your account safe",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            item {
                SecurityGuideCard(
                    icon = Icons.Filled.Shield,
                    title = "New device alerts",
                    description = "Whenever your account signs in on a new phone or tablet, we send an instant alert with the device name, approximate location, and time so you can act right away.",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    isDark = isDark
                )
            }
            item {
                SecurityGuideCard(
                    icon = Icons.Filled.CheckCircle,
                    title = "This was me (trusted device)",
                    description = "Tap \"This was me\" from your alert notification or Security alerts screen to mark a device as Trusted. Trusted devices won't trigger repeated login alerts.",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    isDark = isDark
                )
            }
            item {
                SecurityGuideCard(
                    icon = Icons.Filled.Logout,
                    title = "Log out device anytime",
                    description = "You can remove any other device from your account at any time — including trusted devices. It will be signed out immediately and shown a logout notice.",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    isDark = isDark
                )
            }
            item {
                SecurityGuideCard(
                    icon = Icons.Filled.LockReset,
                    title = "Change password (logs other devices out)",
                    description = "Updating your password in Edit Profile verifies your current password first, protects this device, and automatically signs out all other logged-in devices.",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    isDark = isDark
                )
            }
            item {
                SecurityGuideCard(
                    icon = Icons.Filled.MarkEmailRead,
                    title = "Forgot password (email link)",
                    description = "Use \"Forgot password?\" on the login screen to receive a secure email reset link that opens directly in MegaChat Go so you can set a new password and sign back in.",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    isDark = isDark
                )
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onViewSecurityAlerts,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepPurplePrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("guide_view_security_alerts_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View security alerts", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SecurityGuideCard(
    icon: ImageVector,
    title: String,
    description: String,
    cardBg: Color,
    borderColor: Color,
    isDark: Boolean
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDark) Color(0xFF2B1B4D) else SoftPurpleTint,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
        }
    }
}
