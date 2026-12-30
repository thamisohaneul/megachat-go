package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SavedAccount
import com.example.network.BiometricUnlockHelper
import com.example.network.PasskeyBiometricOutcome
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.OnlineGreen
import java.io.File

/**
 * Shared Passkey verification dialog for saved-account sign-in AND in-app account switching.
 * Displays account avatar, full name, and @username, triggers real BiometricPrompt first,
 * and offers Retry / Use password / Back on cancel, error, or lockout.
 */
@Composable
fun PasskeyAccountSignInDialog(
    account: SavedAccount,
    onBiometricPassed: () -> Unit,
    onSubmitPassword: (password: String, onDone: (success: Boolean, error: String?) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val hostActivity = context as? FragmentActivity
    val biometricReady = remember(context) { BiometricUnlockHelper.isAvailable(context) }

    var passwordMode by remember(account.id) { mutableStateOf(!biometricReady) }
    var isLockedOut by remember(account.id) { mutableStateOf(false) }
    var statusMessage by remember(account.id) {
        mutableStateOf(
            if (biometricReady) {
                "Waiting for fingerprint or face verification..."
            } else {
                "Biometric unlock unavailable on this device. Enter password to sign in."
            }
        )
    }
    var passwordInput by remember(account.id) { mutableStateOf("") }
    var passwordVisible by remember(account.id) { mutableStateOf(false) }
    var passwordError by remember(account.id) { mutableStateOf<String?>(null) }
    var isSubmittingPassword by remember(account.id) { mutableStateOf(false) }

    fun triggerBiometric() {
        if (!biometricReady || hostActivity == null) {
            passwordMode = true
            statusMessage = "Enter password to sign in to ${account.handle.ifBlank { account.name }}."
            return
        }
        statusMessage = "Verify fingerprint or face to sign in."
        BiometricUnlockHelper.showPasskeyPrompt(
            activity = hostActivity,
            title = "Sign in with Passkey",
            subtitle = "${account.name} (${account.handle.ifBlank { account.email }})",
            negativeButtonText = "Use password"
        ) { outcome ->
            when (outcome) {
                PasskeyBiometricOutcome.Succeeded -> {
                    onBiometricPassed()
                }
                PasskeyBiometricOutcome.Cancelled -> {
                    statusMessage = "Verification cancelled. Retry biometric or use your password."
                }
                is PasskeyBiometricOutcome.Lockout -> {
                    isLockedOut = true
                    statusMessage = outcome.message
                }
                is PasskeyBiometricOutcome.FailedOrError -> {
                    statusMessage = outcome.message
                }
            }
        }
    }

    LaunchedEffect(account.id) {
        if (biometricReady) {
            triggerBiometric()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmittingPassword) onDismiss() },
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val cachedFile = remember(account.cachedAvatarPath) {
                    account.cachedAvatarPath.takeIf { it.isNotBlank() }
                        ?.let { File(it) }
                        ?.takeIf { it.exists() && it.length() > 0L }
                }
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .border(2.dp, OnlineGreen, CircleShape)
                        .padding(3.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        cachedFile != null -> AsyncImage(
                            model = cachedFile,
                            contentDescription = account.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        account.customAvatarUri.startsWith("drawable://") -> Image(
                            painter = painterResource(id = R.drawable.img_avatar_kabelo_1790436036130),
                            contentDescription = account.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        account.customAvatarUri.isNotBlank() -> AsyncImage(
                            model = Uri.parse(account.customAvatarUri),
                            contentDescription = account.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> MegaAvatar(
                            avatarResName = account.avatarResName,
                            name = account.name,
                            size = 56.dp,
                            isOnline = false,
                            hasStoryRing = false
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = account.name,
                    fontFamily = InterFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = account.handle.ifBlank { account.email },
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = DeepPurplePrimary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = null,
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Passkey protected",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepPurplePrimary
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = statusMessage,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    color = if (isLockedOut) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (passwordMode) {
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            passwordError = null
                        },
                        label = { Text("Password") },
                        singleLine = true,
                        enabled = !isSubmittingPassword,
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
                            .testTag("passkey_unlock_password_input")
                    )
                    passwordError?.let { err ->
                        Text(
                            text = err,
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            color = Color(0xFFEF4444),
                            modifier = Modifier.testTag("passkey_unlock_password_error")
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (passwordMode) {
                Button(
                    onClick = {
                        if (isSubmittingPassword) return@Button
                        if (passwordInput.isBlank()) {
                            passwordError = "Enter your password"
                            return@Button
                        }
                        isSubmittingPassword = true
                        passwordError = null
                        onSubmitPassword(passwordInput) { ok, err ->
                            isSubmittingPassword = false
                            if (!ok) {
                                passwordError = err ?: "Incorrect password"
                            }
                        }
                    },
                    enabled = !isSubmittingPassword,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepPurplePrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("passkey_unlock_submit_password_button")
                ) {
                    if (isSubmittingPassword) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text("Sign in")
                    }
                }
            } else {
                Button(
                    onClick = {
                        passwordMode = true
                        passwordError = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepPurplePrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("passkey_use_password_button")
                ) {
                    Text("Use password")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = { if (!isSubmittingPassword) onDismiss() },
                    enabled = !isSubmittingPassword,
                    modifier = Modifier.testTag("passkey_back_button")
                ) {
                    Text("Back")
                }
                if (!passwordMode && biometricReady && !isLockedOut) {
                    OutlinedButton(
                        onClick = { triggerBiometric() },
                        modifier = Modifier.testTag("passkey_retry_biometric_button")
                    ) {
                        Text("Retry")
                    }
                }
            }
        },
        modifier = Modifier.testTag("passkey_account_sign_in_dialog")
    )
}
