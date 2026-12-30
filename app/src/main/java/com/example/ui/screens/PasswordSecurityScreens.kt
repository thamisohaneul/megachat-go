package com.example.ui.screens

import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.RecoveryDeepLinkData
import com.example.network.SecurityAuthApi
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.LightPurpleAccent
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.SoftPurpleTint
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class PasswordStrength(
    val label: String,
    val progress: Float,
    val color: Color
)

private fun computePasswordStrength(password: String): PasswordStrength {
    if (password.isEmpty()) return PasswordStrength("", 0f, Color.Gray)
    var score = 0
    if (password.length >= 8) score++
    if (password.length >= 12) score++
    if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
    if (password.any { it.isDigit() }) score++
    if (password.any { !it.isLetterOrDigit() }) score++

    return when {
        password.length < 8 || score <= 1 -> PasswordStrength("Weak", 0.25f, MissedCallRed)
        score == 2 -> PasswordStrength("Fair", 0.5f, WarningAmber)
        score == 3 || score == 4 -> PasswordStrength("Good", 0.75f, DeepPurpleSecondary)
        else -> PasswordStrength("Strong", 1f, DeepPurplePrimary)
    }
}

@Composable
private fun PasswordStrengthMeter(password: String) {
    if (password.isEmpty()) return
    val strength = computePasswordStrength(password)
    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Password strength",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = strength.label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = strength.color
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { strength.progress },
            color = strength.color,
            trackColor = strength.color.copy(alpha = 0.16f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
        )
    }
}

@Composable
private fun SecurePasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    errorText: String?,
    enabled: Boolean,
    testTag: String
) {
    val isDark = LocalIsDarkTheme.current
    val focusedBorder = DeepPurplePrimary
    val unfocusedBorder = if (isDark) Color(0xFF342258) else Color(0xFFD8D0F5)

    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            enabled = enabled,
            isError = !errorText.isNullOrBlank(),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = if (!errorText.isNullOrBlank()) MissedCallRed else DeepPurplePrimary
                )
            },
            trailingIcon = {
                IconButton(
                    onClick = onToggleVisible,
                    enabled = enabled
                ) {
                    Icon(
                        imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (visible) "Hide password" else "Show password",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false
            ),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = focusedBorder,
                unfocusedBorderColor = unfocusedBorder,
                errorBorderColor = MissedCallRed,
                focusedLabelColor = focusedBorder,
                cursorColor = DeepPurplePrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                color = MissedCallRed,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@Composable
fun ChangePasswordScreen(
    userEmail: String,
    userId: String,
    currentDeviceId: String,
    onBack: () -> Unit,
    onPasswordChanged: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val hostView = LocalView.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current

    // Disable autofill while on password screen
    LaunchedEffect(hostView) {
        val prev = hostView.importantForAutofill
        hostView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        // Note: cleared when leaving via DisposableEffect isn't needed unless user switches apps
        @Suppress("UNUSED_VARIABLE") val _ignore = prev
    }

    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var showCurrent by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }

    var currentError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    val newPasswordError = remember(newPassword, currentPassword) {
        when {
            newPassword.isEmpty() -> null
            newPassword.length < 8 -> "Use at least 8 characters"
            currentPassword.isNotEmpty() && newPassword == currentPassword -> "New password must be different from current password"
            else -> null
        }
    }
    val confirmError = remember(confirmPassword, newPassword) {
        when {
            confirmPassword.isEmpty() -> null
            confirmPassword != newPassword -> "Passwords do not match"
            else -> null
        }
    }
    val isFormValid = currentPassword.isNotEmpty() &&
        newPassword.length >= 8 &&
        newPassword != currentPassword &&
        confirmPassword == newPassword

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = DeepPurplePrimary, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(58.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (!isSubmitting) onBack() },
                        modifier = Modifier.testTag("change_password_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "Change Password",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF4C1D95), DeepPurplePrimary, DeepPurpleSecondary)
                        )
                    )
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Change Password",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Re-enter your existing password to confirm it's you",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isDark) Color(0xFF1A0B2E) else Color.White,
                border = BorderStroke(1.dp, if (isDark) Color(0xFF342258) else Color(0xFFE9E2FF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SecurePasswordField(
                        value = currentPassword,
                        onValueChange = {
                            currentPassword = it
                            currentError = null
                        },
                        label = "Current password",
                        placeholder = "Enter existing password",
                        visible = showCurrent,
                        onToggleVisible = { showCurrent = !showCurrent },
                        errorText = currentError,
                        enabled = !isSubmitting,
                        testTag = "change_password_current_input"
                    )

                    Column {
                        SecurePasswordField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            label = "New password",
                            placeholder = "Minimum 8 characters",
                            visible = showNew,
                            onToggleVisible = { showNew = !showNew },
                            errorText = newPasswordError,
                            enabled = !isSubmitting,
                            testTag = "change_password_new_input"
                        )
                        PasswordStrengthMeter(newPassword)
                    }

                    SecurePasswordField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = "Confirm new password",
                        placeholder = "Re-enter new password",
                        visible = showConfirm,
                        onToggleVisible = { showConfirm = !showConfirm },
                        errorText = confirmError,
                        enabled = !isSubmitting,
                        testTag = "change_password_confirm_input"
                    )
                }
            }

            Text(
                text = "All other logged-in devices will be signed out once your password is changed.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    if (!isFormValid || isSubmitting) return@Button
                    if (userEmail.isBlank()) {
                        Toast.makeText(context, "Unable to verify email for this account.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isSubmitting = true
                    currentError = null
                    scope.launch {
                        val verify = SecurityAuthApi.verifyCurrentPassword(userEmail, currentPassword)
                        if (!verify.success) {
                            currentError = verify.errorMessage ?: "Current password is incorrect"
                            currentPassword = ""
                            isSubmitting = false
                            return@launch
                        }

                        val update = SecurityAuthApi.updatePassword(newPassword)
                        if (!update.success) {
                            isSubmitting = false
                            Toast.makeText(
                                context,
                                update.errorMessage ?: "Could not update password.",
                                Toast.LENGTH_LONG
                            ).show()
                            return@launch
                        }

                        if (userId.isNotBlank()) {
                            runCatching { SecurityAuthApi.revokeAllOtherSessions(userId, currentDeviceId) }
                            runCatching { SecurityAuthApi.createPasswordChangedAlert(context, userId) }
                        }

                        currentPassword = ""
                        newPassword = ""
                        confirmPassword = ""
                        isSubmitting = false
                        onPasswordChanged()
                        showSuccessDialog = true
                    }
                },
                enabled = isFormValid && !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepPurplePrimary,
                    contentColor = Color.White,
                    disabledContainerColor = if (isDark) Color(0xFF2E2740) else Color(0xFFE5E7EB),
                    disabledContentColor = if (isDark) Color(0xFF7B7394) else Color(0xFF9CA3AF)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("change_password_submit_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Updating...", fontWeight = FontWeight.Bold)
                } else {
                    Text("Update Password", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }

            OutlinedButton(
                onClick = { if (!isSubmitting) onBack() },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("change_password_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                onBack()
            },
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = DeepPurplePrimary
                )
            },
            title = { Text("Password updated", fontWeight = FontWeight.Bold) },
            text = { Text("Password changed. Other devices logged out.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepPurplePrimary,
                        contentColor = Color.White
                    )
                ) {
                    Text("Done")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordResetSheet(
    initialEmail: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalIsDarkTheme.current

    var email by remember(initialEmail) { mutableStateOf(initialEmail.trim()) }
    var isSending by remember { mutableStateOf(false) }
    var sentSuccess by remember { mutableStateOf(false) }
    var cooldownSeconds by remember { mutableIntStateOf(SecurityAuthApi.getPasswordResetCooldownRemainingSeconds(context)) }

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1000L)
            cooldownSeconds = (cooldownSeconds - 1).coerceAtLeast(0)
        }
    }

    val trimmedEmail = email.trim()
    val isValidEmail = trimmedEmail.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()
    val emailError = when {
        trimmedEmail.isEmpty() -> null
        !isValidEmail -> "Enter a valid email address"
        else -> null
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSending) onDismiss() },
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xFF1A0B2E) else Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!sentSuccess) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) Color(0xFF2B1B4D) else SoftPurpleTint,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.LockReset,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Reset Password",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "We'll email you a secure link to set a new password",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email address") },
                    placeholder = { Text("you@example.com") },
                    singleLine = true,
                    enabled = !isSending,
                    isError = emailError != null,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Email,
                            contentDescription = null,
                            tint = if (emailError != null) MissedCallRed else DeepPurplePrimary
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DeepPurplePrimary,
                        errorBorderColor = MissedCallRed,
                        focusedLabelColor = DeepPurplePrimary,
                        cursorColor = DeepPurplePrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forgot_password_email_input")
                )
                if (emailError != null) {
                    Text(
                        text = emailError,
                        color = MissedCallRed,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }

                if (cooldownSeconds > 0) {
                    Text(
                        text = "You can request another link in ${cooldownSeconds}s",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSending,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (!isValidEmail || isSending || cooldownSeconds > 0) return@Button
                            isSending = true
                            scope.launch {
                                val res = SecurityAuthApi.sendPasswordResetEmail(trimmedEmail)
                                isSending = false
                                if (res.success) {
                                    SecurityAuthApi.startPasswordResetCooldown(context)
                                    cooldownSeconds = 60
                                    sentSuccess = true
                                } else {
                                    Toast.makeText(
                                        context,
                                        res.errorMessage ?: "Unable to send reset link.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        enabled = isValidEmail && !isSending && cooldownSeconds == 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepPurplePrimary,
                            contentColor = Color.White,
                            disabledContainerColor = if (isDark) Color(0xFF2E2740) else Color(0xFFE5E7EB),
                            disabledContentColor = if (isDark) Color(0xFF7B7394) else Color(0xFF9CA3AF)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("forgot_password_send_button")
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text("Send Reset Link", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) Color(0xFF2B1B4D) else SoftPurpleTint,
                        modifier = Modifier.size(62.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.MarkEmailRead,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Check your email",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "If an account exists for that email, a reset link has been sent.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepPurplePrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("forgot_password_done_button")
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
fun SetNewPasswordScreen(
    recoveryData: RecoveryDeepLinkData?,
    onBackToLogin: () -> Unit
) {
    BackHandler { onBackToLogin() }

    val context = LocalContext.current
    val hostView = LocalView.current
    val scope = rememberCoroutineScope()
    val isDark = LocalIsDarkTheme.current

    LaunchedEffect(hostView) {
        hostView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    }

    var resolvedToken by remember(recoveryData) { mutableStateOf(recoveryData?.accessToken.orEmpty()) }
    var isResolvingToken by remember(recoveryData) { mutableStateOf(false) }
    var isExpired by remember(recoveryData) {
        mutableStateOf(recoveryData == null || recoveryData.isExpiredOrInvalid)
    }

    LaunchedEffect(recoveryData) {
        if (recoveryData != null && !recoveryData.isExpiredOrInvalid && recoveryData.accessToken.isBlank() && recoveryData.hasPkceCode) {
            isResolvingToken = true
            val exchanged = SecurityAuthApi.exchangeRecoveryCode(recoveryData.code)
            isResolvingToken = false
            if (exchanged.success && exchanged.accessToken.isNotBlank()) {
                resolvedToken = exchanged.accessToken
                isExpired = false
            } else {
                isExpired = true
            }
        }
    }

    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val newError = remember(newPassword) {
        if (newPassword.isNotEmpty() && newPassword.length < 8) "Use at least 8 characters" else null
    }
    val confirmError = remember(confirmPassword, newPassword) {
        if (confirmPassword.isNotEmpty() && confirmPassword != newPassword) "Passwords do not match" else null
    }
    val isValid = newPassword.length >= 8 && confirmPassword == newPassword && resolvedToken.isNotBlank()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = DeepPurplePrimary, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(58.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (!isSubmitting) onBackToLogin() },
                        modifier = Modifier.testTag("set_new_password_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to login",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "Set New Password",
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                isResolvingToken -> {
                    Spacer(modifier = Modifier.height(60.dp))
                    CircularProgressIndicator(color = DeepPurplePrimary)
                    Text(
                        text = "Verifying reset link...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
                isExpired -> {
                    Spacer(modifier = Modifier.height(48.dp))
                    Surface(
                        shape = CircleShape,
                        color = MissedCallRed.copy(alpha = 0.12f),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = "Reset link expired",
                                tint = MissedCallRed,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Text(
                        text = "Reset link expired",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "This password reset link is invalid or has expired. Please request a new one from the login screen.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onBackToLogin,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepPurplePrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("reset_expired_back_to_login_button")
                    ) {
                        Text("Back to login", fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF4C1D95), DeepPurplePrimary, DeepPurpleSecondary)
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Create a new password",
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Choose a strong password for your MegaChat Go account",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isDark) Color(0xFF1A0B2E) else Color.White,
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF342258) else Color(0xFFE9E2FF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column {
                                SecurePasswordField(
                                    value = newPassword,
                                    onValueChange = { newPassword = it },
                                    label = "New password",
                                    placeholder = "Minimum 8 characters",
                                    visible = showNew,
                                    onToggleVisible = { showNew = !showNew },
                                    errorText = newError,
                                    enabled = !isSubmitting,
                                    testTag = "set_new_password_input"
                                )
                                PasswordStrengthMeter(newPassword)
                            }
                            SecurePasswordField(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it },
                                label = "Confirm password",
                                placeholder = "Re-enter new password",
                                visible = showConfirm,
                                onToggleVisible = { showConfirm = !showConfirm },
                                errorText = confirmError,
                                enabled = !isSubmitting,
                                testTag = "set_new_password_confirm_input"
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (!isValid || isSubmitting) return@Button
                            isSubmitting = true
                            scope.launch {
                                val updated = SecurityAuthApi.updatePassword(
                                    newPassword = newPassword,
                                    accessTokenOverride = resolvedToken
                                )
                                if (!updated.success) {
                                    isSubmitting = false
                                    if (updated.statusCode == 401 || updated.statusCode == 403) {
                                        isExpired = true
                                    } else {
                                        Toast.makeText(
                                            context,
                                            updated.errorMessage ?: "Could not reset password.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    return@launch
                                }

                                val recoveredUid = SecurityAuthApi.fetchUserIdForAccessToken(resolvedToken)
                                if (!recoveredUid.isNullOrBlank()) {
                                    com.example.security.SavedAccountCacheHelper.clearPasskeyForAccount(context, recoveredUid)
                                    com.example.security.SavedAccountCacheHelper.clearEncryptedRefreshCredential(context, recoveredUid)
                                    com.megachatgo.data.EncryptedPrefs(context).remove("auth_refresh_token_$recoveredUid")
                                    runCatching {
                                        SecurityAuthApi.revokeAllSessions(
                                            userId = recoveredUid,
                                            accessTokenOverride = resolvedToken
                                        )
                                    }
                                }

                                newPassword = ""
                                confirmPassword = ""
                                isSubmitting = false
                                Toast.makeText(
                                    context,
                                    "Password reset. Log in with your new password.",
                                    Toast.LENGTH_LONG
                                ).show()
                                onBackToLogin()
                            }
                        },
                        enabled = isValid && !isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepPurplePrimary,
                            contentColor = Color.White,
                            disabledContainerColor = if (isDark) Color(0xFF2E2740) else Color(0xFFE5E7EB),
                            disabledContentColor = if (isDark) Color(0xFF7B7394) else Color(0xFF9CA3AF)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("set_new_password_submit_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text("Reset Password", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }

                    TextButton(
                        onClick = onBackToLogin,
                        enabled = !isSubmitting
                    ) {
                        Text("Back to login", color = if (isDark) LightPurpleAccent else DeepPurplePrimary)
                    }
                }
            }
        }
    }
}
