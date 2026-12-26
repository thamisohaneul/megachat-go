package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatThreadEntity
import com.example.network.BiometricCapability
import com.example.network.BiometricUnlockHelper
import com.example.network.ChatLockLocalPrefs
import com.example.network.ChatLockRow
import com.example.network.ChatLockSettingsRow
import com.example.ui.components.ChatLockPinKeypadDialog
import com.example.ui.components.PinKeypadMode
import com.example.ui.components.SecretOrDecoyCodeScreen
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.SoftPurpleTint

@Composable
fun ChatLockSettingsScreen(
    settings: ChatLockSettingsRow?,
    lockedRows: List<ChatLockRow>,
    allChats: List<ChatThreadEntity>,
    userEmail: String,
    onSaveMasterPin: (String) -> Unit,
    onSaveSecretCode: (String) -> Unit,
    onSaveDecoyCode: (String) -> Unit,
    onUpdateTimeoutSeconds: (Int) -> Unit,
    onRemoveChatLockCompletely: () -> Unit,
    onOpenLockedChatInfo: (peerId: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF1A0B2E) else Color.White
    val borderColor = if (isDark) Color(0xFF342258) else Color(0xFFE9E2FF)

    val bioCap = remember { BiometricUnlockHelper.getCapability(context) }
    var biometricEnabled by remember { mutableStateOf(ChatLockLocalPrefs.isBiometricEnabled(context)) }
    var panicLockEnabled by remember { mutableStateOf(ChatLockLocalPrefs.isPanicLockEnabled(context)) }

    var showSecretCodeScreen by remember { mutableStateOf(false) }
    var showDecoyCodeScreen by remember { mutableStateOf(false) }
    var showChangePinFlow by remember { mutableStateOf(false) }
    var showTimeoutDialog by remember { mutableStateOf(false) }
    var showRemoveConfirm by remember { mutableStateOf(false) }
    var showVerifyForRemove by remember { mutableStateOf(false) }

    if (showSecretCodeScreen) {
        SecretOrDecoyCodeScreen(
            isDecoyMode = false,
            existingSettings = settings,
            onSaveCode = { code ->
                showSecretCodeScreen = false
                onSaveSecretCode(code)
            },
            onBack = { showSecretCodeScreen = false }
        )
        return
    }

    if (showDecoyCodeScreen) {
        SecretOrDecoyCodeScreen(
            isDecoyMode = true,
            existingSettings = settings,
            onSaveCode = { code ->
                showDecoyCodeScreen = false
                onSaveDecoyCode(code)
            },
            onBack = { showDecoyCodeScreen = false }
        )
        return
    }

    if (showChangePinFlow) {
        ChatLockPinKeypadDialog(
            mode = PinKeypadMode.CREATE_MASTER,
            settings = settings,
            onPinCreated = { newPin ->
                showChangePinFlow = false
                onSaveMasterPin(newPin)
            },
            onDismiss = { showChangePinFlow = false }
        )
    }

    if (showVerifyForRemove) {
        ChatLockPinKeypadDialog(
            mode = PinKeypadMode.VERIFY_CURRENT,
            settings = settings,
            onPinVerified = {
                showVerifyForRemove = false
                ChatLockLocalPrefs.setBiometricEnabled(context, false)
                onRemoveChatLockCompletely()
            },
            onDismiss = { showVerifyForRemove = false }
        )
    }

    val currentTimeout = settings?.lock_timeout_seconds ?: 30
    val timeoutLabel = when (currentTimeout) {
        0 -> "Immediately"
        60 -> "1 minute"
        300 -> "5 minutes"
        else -> "30 seconds"
    }

    val chatByPeerId = remember(allChats, settings?.user_id) {
        allChats.associateBy { com.example.network.resolveChatLockPeerId(it.id, settings?.user_id.orEmpty()) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = DeepPurplePrimary) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(58.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_lock_settings_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text("Chat Lock", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF4C1D95), DeepPurplePrimary, DeepPurpleSecondary)))
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Protected chats", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Hide locked chats per chat in Chat info. Reveal hidden chats by typing your secret code in search.",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Secret code
            item {
                ChatLockSettingsNavRow(
                    icon = Icons.Filled.VisibilityOff,
                    title = "Secret code",
                    subtitle = if (settings?.hasSecretCode == true) "On • Reveals hidden locked chats" else "Off • Tap to create",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    onClick = { showSecretCodeScreen = true }
                )
            }

            // Decoy code
            item {
                ChatLockSettingsNavRow(
                    icon = Icons.Filled.Key,
                    title = "Decoy code",
                    subtitle = if (settings?.hasDecoyCode == true) "On • Shows empty Locked chats screen" else "Off • Optional fake code",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    onClick = { showDecoyCodeScreen = true }
                )
            }

            // Biometric toggle (ONLY when hardware + enrolled)
            if (bioCap != BiometricCapability.NONE) {
                item {
                    val label = if (bioCap == BiometricCapability.FACE) "Use Face unlock" else "Use fingerprint"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = DeepPurplePrimary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground)
                                Text("Unlock chats faster on this device", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = biometricEnabled,
                                onCheckedChange = {
                                    biometricEnabled = it
                                    ChatLockLocalPrefs.setBiometricEnabled(context, it)
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = DeepPurplePrimary)
                            )
                        }
                    }
                }
            }

            // Change master PIN
            item {
                ChatLockSettingsNavRow(
                    icon = Icons.Filled.LockOpen,
                    title = if (settings?.hasMasterPin == true) "Change PIN" else "Create master PIN",
                    subtitle = "One 4-digit PIN for all locked chats",
                    cardBg = cardBg,
                    borderColor = borderColor,
                    onClick = { showChangePinFlow = true }
                )
            }

            // Lock timeout
            item {
                ChatLockSettingsNavRow(
                    icon = Icons.Filled.Timer,
                    title = "Lock timeout",
                    subtitle = timeoutLabel,
                    cardBg = cardBg,
                    borderColor = borderColor,
                    onClick = { showTimeoutDialog = true }
                )
            }

            // Panic lock toggle
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.PhonelinkLock, contentDescription = null, tint = DeepPurplePrimary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Panic lock", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground)
                            Text("Shake hard twice or triple-tap chat header to lock immediately", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = panicLockEnabled,
                            onCheckedChange = {
                                panicLockEnabled = it
                                ChatLockLocalPrefs.setPanicLockEnabled(context, it)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = DeepPurplePrimary)
                        )
                    }
                }
            }

            // Locked chats list
            item {
                Text(
                    text = "Locked chats (${lockedRows.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                )
            }

            if (lockedRows.isEmpty()) {
                item {
                    Text(
                        text = "No locked chats yet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            } else {
                items(lockedRows, key = { it.peer_id }) { row ->
                    val chat = chatByPeerId[row.peer_id]
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenLockedChatInfo(row.peer_id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(chat?.name ?: "Locked chat", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(if (row.is_hidden) "Hidden from Chats" else "Visible with lock", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Remove Chat Lock
            if (settings?.hasMasterPin == true || lockedRows.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { showRemoveConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MissedCallRed, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("remove_all_chat_lock_button")
                    ) {
                        Text("Remove Chat Lock", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showTimeoutDialog) {
        val options = listOf(0 to "Immediately", 30 to "30 seconds", 60 to "1 minute", 300 to "5 minutes")
        AlertDialog(
            onDismissRequest = { showTimeoutDialog = false },
            title = { Text("Lock timeout", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    options.forEach { (secs, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateTimeoutSeconds(secs)
                                    showTimeoutDialog = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(
                                selected = currentTimeout == secs,
                                onClick = {
                                    onUpdateTimeoutSeconds(secs)
                                    showTimeoutDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = DeepPurplePrimary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimeoutDialog = false }) { Text("Close") }
            }
        )
    }

    if (showRemoveConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            title = { Text("Remove Chat Lock?", fontWeight = FontWeight.Bold) },
            text = { Text("This unlocks all locked chats and clears your PIN, secret code, and decoy code.") },
            confirmButton = {
                Button(
                    onClick = {
                        showRemoveConfirm = false
                        if (settings?.hasMasterPin == true) {
                            showVerifyForRemove = true
                        } else {
                            onRemoveChatLockCompletely()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MissedCallRed, contentColor = Color.White)
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ChatLockSettingsNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    cardBg: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onBackground)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
