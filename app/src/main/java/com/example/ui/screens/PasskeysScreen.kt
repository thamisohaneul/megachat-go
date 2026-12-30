package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RemoveModerator
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UserProfileState
import com.example.network.BiometricAvailability
import com.example.network.BiometricUnlockHelper
import com.example.network.PasskeyBiometricOutcome
import com.example.security.SavedAccountCacheHelper
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.OnlineGreen
import kotlinx.coroutines.launch
import java.io.File

private enum class PasswordConfirmPurpose {
    ENABLE_PASSKEY,
    DISABLE_PASSKEY
}

private enum class BiometricTestStatus {
    NONE,
    PASSED,
    FAILED
}

/**
 * Dedicated per-account Passkeys security center.
 *
 * Uses local Android BiometricPrompt verification + Android Keystore AES-256-GCM
 * encrypted credential references bound to this device (no WebAuthn server credentials).
 */
@Composable
fun PasskeysScreen(
    profile: UserProfileState,
    onVerifyPassword: suspend (String) -> Boolean,
    onPasskeyEnabledChanged: (enabled: Boolean, fingerprint: Boolean, face: Boolean) -> Unit,
    onRemoveThisDevice: () -> Unit,
    onLearnMore: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hostActivity = context as? FragmentActivity
    val isDark = profile.isDarkMode

    val biometricAvailability = remember(context) { BiometricUnlockHelper.getAvailability(context) }
    val isBiometricReady = biometricAvailability == BiometricAvailability.READY
    val deviceName = remember { SavedAccountCacheHelper.getDeviceDisplayName() }

    var isEnabled by remember(profile.id) {
        mutableStateOf(SavedAccountCacheHelper.isPasskeyEnabledForAccount(context, profile.id))
    }
    var enabledAtMs by remember(profile.id) {
        mutableLongStateOf(SavedAccountCacheHelper.getPasskeyEnabledAtMs(context, profile.id))
    }
    var lastUsedAtMs by remember(profile.id) {
        mutableLongStateOf(SavedAccountCacheHelper.getPasskeyLastUsedAtMs(context, profile.id))
    }
    var hasLocalCredential by remember(profile.id) {
        mutableStateOf(SavedAccountCacheHelper.hasLocalPasskeyCredential(context, profile.id))
    }

    var passwordDialogPurpose by remember { mutableStateOf<PasswordConfirmPurpose?>(null) }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var isVerifyingPassword by remember { mutableStateOf(false) }

    var showDisableChoiceDialog by remember { mutableStateOf(false) }
    var showRemoveConfirmDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }
    var testStatus by remember { mutableStateOf(BiometricTestStatus.NONE) }
    var testMessage by remember { mutableStateOf<String?>(null) }

    fun syncStateFromStore() {
        isEnabled = SavedAccountCacheHelper.isPasskeyEnabledForAccount(context, profile.id)
        enabledAtMs = SavedAccountCacheHelper.getPasskeyEnabledAtMs(context, profile.id)
        lastUsedAtMs = SavedAccountCacheHelper.getPasskeyLastUsedAtMs(context, profile.id)
        hasLocalCredential = SavedAccountCacheHelper.hasLocalPasskeyCredential(context, profile.id)
    }

    fun launchEnableBiometricStep() {
        if (!isBiometricReady || hostActivity == null) {
            feedbackBanner = "Set up fingerprint or face lock in phone settings first."
            feedbackIsError = true
            return
        }
        val handleDisplay = profile.handle.ifBlank { profile.email }
        BiometricUnlockHelper.showPasskeyPrompt(
            activity = hostActivity,
            title = "Enable Passkeys",
            subtitle = "Confirm fingerprint or face for $handleDisplay",
            negativeButtonText = "Cancel"
        ) { result ->
            when (result) {
                PasskeyBiometricOutcome.Succeeded -> {
                    val fp = context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_FINGERPRINT)
                    val face = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q &&
                        context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_FACE)
                    val ok = SavedAccountCacheHelper.enablePasskeyForAccount(
                        context = context,
                        userId = profile.id,
                        fingerprint = fp || !face,
                        face = face
                    )
                    if (ok) {
                        onPasskeyEnabledChanged(true, fp || !face, face)
                        syncStateFromStore()
                        feedbackBanner = "Passkey protection enabled for this account on this device."
                        feedbackIsError = false
                    } else {
                        feedbackBanner = "Could not store device key securely. Try again."
                        feedbackIsError = true
                    }
                }
                PasskeyBiometricOutcome.Cancelled -> {
                    syncStateFromStore()
                    feedbackBanner = "Biometric confirmation cancelled. Passkeys remain OFF."
                    feedbackIsError = true
                }
                is PasskeyBiometricOutcome.Lockout -> {
                    syncStateFromStore()
                    feedbackBanner = result.message
                    feedbackIsError = true
                }
                is PasskeyBiometricOutcome.FailedOrError -> {
                    syncStateFromStore()
                    feedbackBanner = result.message
                    feedbackIsError = true
                }
            }
        }
    }

    fun startEnableFlow() {
        if (!isBiometricReady) {
            feedbackBanner = "Set up fingerprint or face lock in phone settings first."
            feedbackIsError = true
            return
        }
        passwordInput = ""
        passwordVisible = false
        passwordError = null
        passwordDialogPurpose = PasswordConfirmPurpose.ENABLE_PASSKEY
    }

    fun startDisableFlow() {
        showDisableChoiceDialog = true
    }

    fun runDisableBiometric() {
        if (!isBiometricReady || hostActivity == null) {
            passwordInput = ""
            passwordVisible = false
            passwordError = null
            passwordDialogPurpose = PasswordConfirmPurpose.DISABLE_PASSKEY
            return
        }
        BiometricUnlockHelper.showPasskeyPrompt(
            activity = hostActivity,
            title = "Disable Passkeys",
            subtitle = "Confirm fingerprint or face to turn off protection",
            negativeButtonText = "Use password"
        ) { result ->
            when (result) {
                PasskeyBiometricOutcome.Succeeded -> {
                    SavedAccountCacheHelper.disablePasskeyForAccount(context, profile.id)
                    onPasskeyEnabledChanged(false, false, false)
                    syncStateFromStore()
                    feedbackBanner = "Passkeys turned OFF for this account."
                    feedbackIsError = false
                }
                PasskeyBiometricOutcome.Cancelled -> {
                    feedbackBanner = "Disable cancelled. Passkeys remain ON."
                    feedbackIsError = false
                }
                is PasskeyBiometricOutcome.Lockout -> {
                    feedbackBanner = result.message
                    feedbackIsError = true
                }
                is PasskeyBiometricOutcome.FailedOrError -> {
                    feedbackBanner = result.message
                    feedbackIsError = true
                }
            }
        }
    }

    fun runTestBiometric() {
        if (!isBiometricReady || hostActivity == null) {
            testStatus = BiometricTestStatus.FAILED
            testMessage = "Set up fingerprint or face lock in phone settings first."
            return
        }
        BiometricUnlockHelper.showPasskeyPrompt(
            activity = hostActivity,
            title = "Test Fingerprint / Face",
            subtitle = "Testing device biometrics for ${profile.handle.ifBlank { profile.name }}",
            negativeButtonText = "Cancel"
        ) { result ->
            when (result) {
                PasskeyBiometricOutcome.Succeeded -> {
                    testStatus = BiometricTestStatus.PASSED
                    testMessage = "Biometric test passed. Your current Passkey setting (${if (isEnabled) "ON" else "OFF"}) was not changed."
                }
                PasskeyBiometricOutcome.Cancelled -> {
                    testStatus = BiometricTestStatus.FAILED
                    testMessage = "Biometric test cancelled. Passkey setting unchanged."
                }
                is PasskeyBiometricOutcome.Lockout -> {
                    testStatus = BiometricTestStatus.FAILED
                    testMessage = result.message
                }
                is PasskeyBiometricOutcome.FailedOrError -> {
                    testStatus = BiometricTestStatus.FAILED
                    testMessage = result.message
                }
            }
        }
    }

    BackHandler {
        when {
            passwordDialogPurpose != null -> if (!isVerifyingPassword) passwordDialogPurpose = null
            showDisableChoiceDialog -> showDisableChoiceDialog = false
            showRemoveConfirmDialog -> showRemoveConfirmDialog = false
            else -> onBack()
        }
    }

    val backgroundColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.7f)
    val primaryText = MaterialTheme.colorScheme.onBackground
    val secondaryText = MaterialTheme.colorScheme.onSurfaceVariant

    val heroGradientStart by animateColorAsState(
        targetValue = when {
            isEnabled && isDark -> Color(0xFF0D3B2E)
            isEnabled && !isDark -> Color(0xFF14532D)
            !isEnabled && isDark -> Color(0xFF231942)
            else -> Color(0xFF3C1B86)
        },
        animationSpec = tween(320),
        label = "heroStart"
    )
    val heroGradientEnd by animateColorAsState(
        targetValue = when {
            isEnabled && isDark -> Color(0xFF1E293B)
            isEnabled && !isDark -> Color(0xFF4C1D95)
            !isEnabled && isDark -> Color(0xFF111827)
            else -> Color(0xFF6D28D9)
        },
        animationSpec = tween(320),
        label = "heroEnd"
    )
    val shieldRingColor by animateColorAsState(
        targetValue = if (isEnabled) Color(0xFF34D399) else Color(0xFFC4B5FD),
        animationSpec = tween(320),
        label = "shieldRing"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("passkeys_full_screen")
    ) {
        // Header: Back button, "Passkeys" title, Learn more menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("passkeys_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = primaryText
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Passkeys",
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText,
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.testTag("passkeys_more_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More options",
                        tint = primaryText
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Learn more", fontFamily = InterFontFamily) },
                        onClick = {
                            showMenu = false
                            onLearnMore()
                        },
                        modifier = Modifier.testTag("passkeys_learn_more_item")
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.7.dp, color = cardBorder)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Honest banner when device lacks enrolled fingerprint/face
            if (!isBiometricReady) {
                Surface(
                    color = Color(0xFFF59E0B).copy(alpha = if (isDark) 0.18f else 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("passkeys_no_biometric_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = "Biometric setup required",
                            tint = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Set up fingerprint or face lock in phone settings first",
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryText
                            )
                            Text(
                                text = "Password sign-in remains active for this account.",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                        }
                    }
                }
            }

            // 1. Hero Card with Shield + Fingerprint inside glowing ring
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(heroGradientStart, heroGradientEnd)))
                    .border(
                        width = if (isEnabled) 1.5.dp else 1.dp,
                        color = shieldRingColor.copy(alpha = if (isEnabled) 0.7f else 0.3f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 22.dp)
                    .testTag("passkeys_hero_card")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        shieldRingColor.copy(alpha = if (isEnabled) 0.36f else 0.16f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .border(
                                width = if (isEnabled) 2.dp else 1.2.dp,
                                color = shieldRingColor.copy(alpha = if (isEnabled) 0.9f else 0.4f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (isEnabled) 0.16f else 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = "Protection shield",
                                tint = shieldRingColor,
                                modifier = Modifier.size(44.dp)
                            )
                            Icon(
                                imageVector = Icons.Filled.Fingerprint,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Protect this account",
                        fontFamily = InterFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Use fingerprint or face lock to protect sign-in on this device.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = Color.White.copy(alpha = 0.86f),
                        lineHeight = 19.sp
                    )
                }
            }

            // 2. Account Identity Card
            val displayName = profile.fullName.ifBlank { profile.name }.ifBlank { "MegaChat User" }
            val displayHandle = profile.handle.ifBlank { profile.email }
            val pillBg = if (isEnabled) OnlineGreen.copy(alpha = 0.16f) else Color(0xFFF59E0B).copy(alpha = 0.16f)
            val pillTextColor = if (isEnabled) {
                if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
            } else {
                if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
            }
            val avatarRingColor = if (isEnabled) OnlineGreen else secondaryText.copy(alpha = 0.4f)

            Surface(
                color = surfaceColor,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, cardBorder),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("passkeys_account_identity_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val cachedThumb = remember(profile.id) {
                        SavedAccountCacheHelper.getExistingAvatarThumbnailPath(context, profile.id)
                            .takeIf { it.isNotBlank() }
                            ?.let { File(it) }
                            ?.takeIf { it.exists() && it.length() > 0L }
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, avatarRingColor, CircleShape)
                            .padding(3.dp)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val avatarUrl = profile.customAvatarUri.ifBlank { profile.effectiveUploadedAvatar() }
                        when {
                            cachedThumb != null -> AsyncImage(
                                model = cachedThumb,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            avatarUrl.startsWith("drawable://") -> Image(
                                painter = painterResource(id = R.drawable.img_avatar_kabelo_1790436036130),
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            avatarUrl.isNotBlank() -> AsyncImage(
                                model = Uri.parse(avatarUrl),
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            else -> MegaAvatar(
                                avatarResName = profile.avatarResName,
                                name = displayName,
                                size = 48.dp,
                                isOnline = false,
                                hasStoryRing = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = displayHandle,
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = pillBg,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("passkeys_status_pill")
                    ) {
                        Text(
                            text = if (isEnabled) "PROTECTED" else "NOT PROTECTED",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = pillTextColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // 3. Big Toggle Card
            val toggleCardBg by animateColorAsState(
                targetValue = if (isEnabled) {
                    OnlineGreen.copy(alpha = if (isDark) 0.14f else 0.09f)
                } else {
                    surfaceColor
                },
                animationSpec = tween(260),
                label = "toggleBg"
            )
            val toggleCardBorder by animateColorAsState(
                targetValue = if (isEnabled) OnlineGreen.copy(alpha = 0.55f) else cardBorder,
                animationSpec = tween(260),
                label = "toggleBorder"
            )
            Surface(
                color = toggleCardBg,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.2.dp, toggleCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = isBiometricReady || isEnabled) {
                        if (isEnabled) startDisableFlow() else startEnableFlow()
                    }
                    .testTag("passkeys_toggle_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isEnabled) OnlineGreen.copy(alpha = 0.18f)
                                else DeepPurplePrimary.copy(alpha = 0.14f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = "Require Passkey",
                            tint = if (isEnabled) OnlineGreen else DeepPurplePrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Require Passkey to sign in",
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Ask fingerprint or face before opening this saved account",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = secondaryText,
                            lineHeight = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    CustomPasskeyPillToggle(
                        checked = isEnabled,
                        enabled = isBiometricReady || isEnabled,
                        onToggle = {
                            if (isEnabled) startDisableFlow() else startEnableFlow()
                        }
                    )
                }
            }

            // Inline operation / test feedback banner
            feedbackBanner?.let { msg ->
                val bannerColor = if (feedbackIsError) Color(0xFFEF4444) else OnlineGreen
                Surface(
                    color = bannerColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("passkeys_feedback_banner")
                ) {
                    Text(
                        text = msg,
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = primaryText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                    )
                }
            }

            // 4. Device Status Card
            Surface(
                color = surfaceColor,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("passkeys_device_status_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Smartphone,
                            contentDescription = "This device",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = deviceName,
                            fontFamily = InterFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryText,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = DeepPurplePrimary.copy(alpha = 0.13f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "This device only",
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) Color(0xFFC4B5FD) else DeepPurplePrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.6.dp, color = cardBorder)

                    DeviceStatusRow(
                        label = "Passkey protection",
                        value = if (isEnabled) "ON" else "OFF",
                        valueColor = if (isEnabled) OnlineGreen else secondaryText,
                        secondaryColor = secondaryText
                    )
                    DeviceStatusRow(
                        label = "Enabled date",
                        value = if (isEnabled) SavedAccountCacheHelper.formatPasskeyTimestamp(enabledAtMs) else "Never",
                        valueColor = primaryText,
                        secondaryColor = secondaryText
                    )
                    DeviceStatusRow(
                        label = "Last used date",
                        value = SavedAccountCacheHelper.formatPasskeyTimestamp(lastUsedAtMs),
                        valueColor = primaryText,
                        secondaryColor = secondaryText
                    )
                }
            }

            // 5. Unique 2-Column Action Button Grid (all working buttons)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isEnabled) {
                    val enableAllowed = isBiometricReady
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (enableAllowed) 1f else 0.5f)
                    ) {
                        Column {
                            Button(
                                onClick = { startEnableFlow() },
                                enabled = enableAllowed,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(DeepPurplePrimary, Color(0xFF7C3AED))
                                        )
                                    )
                                    .testTag("passkeys_enable_button")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Filled.Fingerprint,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Enable Passkeys",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (!enableAllowed) {
                                Text(
                                    text = "Enroll biometric first",
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.sp,
                                    color = secondaryText,
                                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                )
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { startDisableFlow() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        border = BorderStroke(1.2.dp, Color(0xFFF59E0B).copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .testTag("passkeys_disable_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.RemoveModerator,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Disable Passkeys",
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309),
                                maxLines = 1
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { runTestBiometric() },
                        enabled = isBiometricReady,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        border = BorderStroke(
                            1.2.dp,
                            if (isBiometricReady) DeepPurplePrimary.copy(alpha = 0.65f) else cardBorder
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .testTag("passkeys_test_biometric_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = null,
                                tint = if (isBiometricReady) DeepPurplePrimary else secondaryText,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Test Fingerprint/Face",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isBiometricReady) primaryText else secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!isBiometricReady) {
                        Text(
                            text = "Biometrics unavailable",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            color = secondaryText,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                        )
                    }
                }
            }

            if (testStatus != BiometricTestStatus.NONE && !testMessage.isNullOrBlank()) {
                val testColor = if (testStatus == BiometricTestStatus.PASSED) OnlineGreen else Color(0xFFEF4444)
                Surface(
                    color = testColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, testColor.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("passkeys_test_result_card")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (testStatus == BiometricTestStatus.PASSED) {
                                Icons.Filled.CheckCircle
                            } else {
                                Icons.Filled.WarningAmber
                            },
                            contentDescription = null,
                            tint = testColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = testMessage.orEmpty(),
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = primaryText
                        )
                    }
                }
            }

            // 6. Separate Danger Zone Card at bottom
            val canRemoveDevice = isEnabled || hasLocalCredential ||
                SavedAccountCacheHelper.hasEncryptedRefreshCredential(context, profile.id)
            Surface(
                color = Color(0xFFDC2626).copy(alpha = if (isDark) 0.10f else 0.05f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.42f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("passkeys_danger_zone_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Danger Zone",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFDC2626)
                    )
                    Text(
                        text = "Remove this device's saved passkey credential for this account. Other accounts and devices remain untouched.",
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        color = secondaryText,
                        lineHeight = 18.sp
                    )
                    OutlinedButton(
                        onClick = { showRemoveConfirmDialog = true },
                        enabled = canRemoveDevice,
                        border = BorderStroke(
                            1.2.dp,
                            if (canRemoveDevice) Color(0xFFDC2626) else cardBorder
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("passkeys_remove_device_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = if (canRemoveDevice) Color(0xFFDC2626) else secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Remove this device",
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (canRemoveDevice) Color(0xFFDC2626) else secondaryText
                        )
                    }
                    if (!canRemoveDevice) {
                        Text(
                            text = "No device passkey or saved credential stored for this account.",
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp,
                            color = secondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    // Password Confirmation Dialog (Enable step 1 OR Disable fallback)
    passwordDialogPurpose?.let { purpose ->
        val isForEnable = purpose == PasswordConfirmPurpose.ENABLE_PASSKEY
        AlertDialog(
            onDismissRequest = { if (!isVerifyingPassword) passwordDialogPurpose = null },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = DeepPurplePrimary
                )
            },
            title = {
                Text(
                    text = if (isForEnable) "Confirm account password" else "Disable Passkeys",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isForEnable) {
                            "Enter the password for ${profile.handle.ifBlank { profile.email }} before registering biometrics on this device."
                        } else {
                            "Enter your password to turn off Passkey sign-in protection on this device."
                        },
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = secondaryText
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            passwordError = null
                        },
                        label = { Text("Account password") },
                        singleLine = true,
                        enabled = !isVerifyingPassword,
                        isError = passwordError != null,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("passkeys_password_confirm_input")
                    )
                    passwordError?.let { err ->
                        Text(
                            text = err,
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = Color(0xFFEF4444),
                            modifier = Modifier.testTag("passkeys_password_confirm_error")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isVerifyingPassword || passwordInput.isBlank()) {
                            if (passwordInput.isBlank()) passwordError = "Enter your password"
                            return@Button
                        }
                        isVerifyingPassword = true
                        passwordError = null
                        scope.launch {
                            val ok = runCatching { onVerifyPassword(passwordInput) }.getOrDefault(false)
                            isVerifyingPassword = false
                            if (!ok) {
                                passwordError = "Incorrect password. Passkeys unchanged."
                                return@launch
                            }
                            passwordInput = ""
                            passwordDialogPurpose = null
                            if (isForEnable) {
                                launchEnableBiometricStep()
                            } else {
                                SavedAccountCacheHelper.disablePasskeyForAccount(context, profile.id)
                                onPasskeyEnabledChanged(false, false, false)
                                syncStateFromStore()
                                feedbackBanner = "Passkeys turned OFF for this account."
                                feedbackIsError = false
                            }
                        }
                    },
                    enabled = !isVerifyingPassword,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    modifier = Modifier.testTag("passkeys_password_confirm_button")
                ) {
                    if (isVerifyingPassword) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(if (isForEnable) "Continue" else "Disable", color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { if (!isVerifyingPassword) passwordDialogPurpose = null },
                    enabled = !isVerifyingPassword
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Disable Passkeys Confirmation Choice (Fingerprint/Face OR Password)
    if (showDisableChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showDisableChoiceDialog = false },
            title = {
                Text(
                    text = "Disable Passkeys?",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Confirm with fingerprint/face or your account password to turn off Passkey protection.",
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                if (isBiometricReady) {
                    Button(
                        onClick = {
                            showDisableChoiceDialog = false
                            runDisableBiometric()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        modifier = Modifier.testTag("passkeys_disable_biometric_confirm")
                    ) {
                        Text("Use Biometric", color = Color.White)
                    }
                } else {
                    Button(
                        onClick = {
                            showDisableChoiceDialog = false
                            passwordInput = ""
                            passwordError = null
                            passwordDialogPurpose = PasswordConfirmPurpose.DISABLE_PASSKEY
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                    ) {
                        Text("Use password", color = Color.White)
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { showDisableChoiceDialog = false }) {
                        Text("Cancel")
                    }
                    if (isBiometricReady) {
                        TextButton(
                            onClick = {
                                showDisableChoiceDialog = false
                                passwordInput = ""
                                passwordError = null
                                passwordDialogPurpose = PasswordConfirmPurpose.DISABLE_PASSKEY
                            },
                            modifier = Modifier.testTag("passkeys_disable_use_password")
                        ) {
                            Text("Use password")
                        }
                    }
                }
            }
        )
    }

    // Remove this device confirmation dialog
    if (showRemoveConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirmDialog = false },
            title = {
                Text(
                    text = "Remove passkey from this device?",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This deletes the local passkey credential and quick sign-in token for ${profile.handle.ifBlank { profile.name }} on $deviceName. Other accounts and devices stay untouched.",
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRemoveConfirmDialog = false
                        onRemoveThisDevice()
                        syncStateFromStore()
                        feedbackBanner = "Device passkey removed for this account."
                        feedbackIsError = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("passkeys_confirm_remove_device_button")
                ) {
                    Text("Remove", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CustomPasskeyPillToggle(
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color(0xFF9CA3AF).copy(alpha = 0.4f)
            checked -> OnlineGreen
            else -> Color(0xFF9CA3AF).copy(alpha = 0.55f)
        },
        animationSpec = tween(220),
        label = "pillTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 3.dp,
        animationSpec = tween(220),
        label = "pillThumb"
    )
    Box(
        modifier = Modifier
            .size(width = 54.dp, height = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onToggle)
            .testTag("passkeys_custom_toggle"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
private fun DeviceStatusRow(
    label: String,
    value: String,
    valueColor: Color,
    secondaryColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            color = secondaryColor
        )
        Text(
            text = value,
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}
