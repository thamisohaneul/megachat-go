package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfileState
import com.example.viewmodel.MegaViewModel
import com.example.viewmodel.P39VerificationUiState
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

val DeepPurpleVerifiedColor = Color(0xFF4A0E8A)
val MegaPremiumGradientColors = listOf(
    Color(0xFF4A0E8A),
    Color(0xFF7C3AED),
    Color(0xFFC084FC)
)
val MegaRenewOrangeGradientColors = listOf(
    Color(0xFFEA580C),
    Color(0xFFFB923C),
    Color(0xFFFACC15)
)
private val MegaCardBorderGradient = listOf(
    Color(0xFF7C3AED),
    Color(0xFFFF6EC4)
)

private data class PremiumBenefitItem(
    val icon: ImageVector,
    val gradientColors: List<Color>,
    val text: String
)

@Composable
fun MegaChatPremiumBenefitsScreen(
    onContinueToPay: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val scrollState = rememberScrollState()
    val benefits = remember {
        listOf(
            PremiumBenefitItem(
                icon = Icons.Filled.Verified,
                gradientColors = listOf(Color(0xFF7C3AED), Color(0xFFA855F7)),
                text = "Deep Purple Verified Badge on your profile"
            ),
            PremiumBenefitItem(
                icon = Icons.Filled.Search,
                gradientColors = listOf(Color(0xFFFF6EC4), Color(0xFFFB7185)),
                text = "Priority in search results - Top on Search screen"
            ),
            PremiumBenefitItem(
                icon = Icons.Filled.Security,
                gradientColors = listOf(Color(0xFF60A5FA), Color(0xFF8B5CF6)),
                text = "Enhanced protection & security from scams"
            ),
            PremiumBenefitItem(
                icon = Icons.Filled.RocketLaunch,
                gradientColors = listOf(Color(0xFFFB923C), Color(0xFFFACC15)),
                text = "Boosted reach & faster growth - Posts go viral"
            ),
            PremiumBenefitItem(
                icon = Icons.Filled.Star,
                gradientColors = listOf(Color(0xFF4ADE80), Color(0xFF2DD4BF)),
                text = "Early access to exclusive features"
            ),
            PremiumBenefitItem(
                icon = Icons.Filled.Palette,
                gradientColors = listOf(Color(0xFF2DD4BF), Color(0xFF38BDF8)),
                text = "Custom chat themes & palette"
            ),
            PremiumBenefitItem(
                icon = Icons.Filled.PushPin,
                gradientColors = listOf(Color(0xFFFACC15), Color(0xFFFB923C)),
                text = "Pin up to 10 chats instead of 5"
            )
        )
    }

    val isDark = com.example.ui.theme.LocalIsDarkTheme.current ||
        MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pageBg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val onBg = MaterialTheme.colorScheme.onSurface
    val subText = MaterialTheme.colorScheme.onSurfaceVariant
    val accentTint = if (isDark) Color(0xFFD8B4FE) else DeepPurpleVerifiedColor
    val shieldBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("megachat_premium_benefits_screen")
    ) {
        // Soft linear gradient glow at top (10% alpha)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF4A0E8A).copy(alpha = 0.10f),
                            Color(0xFFFF6EC4).copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Soft blurred purple -> pink glow behind bottom area of card
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp)
                .size(width = 300.dp, height = 160.dp)
                .blur(48.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF7C3AED).copy(alpha = 0.22f),
                            Color(0xFFFF6EC4).copy(alpha = 0.18f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("premium_benefits_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = accentTint
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Theme-aware card with soft 1dp purple -> pink gradient border
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(26.dp),
                shadowElevation = if (isDark) 0.dp else 6.dp,
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(MegaCardBorderGradient)
                ),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .testTag("premium_benefits_card")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    Text(
                        text = "MegaChat Premium",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentTint,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "P39 / month",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = subText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Small Deep Purple shield + checkmark icon with blurred radial gradient glow
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(84.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .blur(20.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFF7C3AED).copy(alpha = 0.42f),
                                            Color(0xFFFF6EC4).copy(alpha = 0.30f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Surface(
                            color = shieldBg,
                            shape = CircleShape,
                            shadowElevation = if (isDark) 0.dp else 4.dp,
                            border = BorderStroke(
                                1.dp,
                                Brush.linearGradient(MegaCardBorderGradient)
                            ),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = "MegaChat Premium Shield",
                                    tint = if (isDark) Color(0xFFC084FC) else DeepPurpleVerifiedColor,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Benefits list
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        benefits.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(item.gradientColors))
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = item.text,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = onBg,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp, start = 42.dp)
                        ) {
                            Text(
                                text = "More benefits coming soon",
                                fontSize = 12.5.sp,
                                color = subText,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // Centered small gradient pill button (NOT full width)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.linearGradient(MegaPremiumGradientColors))
                            .clickable(onClick = onContinueToPay)
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                            .testTag("premium_get_verified_pill_button")
                    ) {
                        Text(
                            text = "Get Verified • P39 / month",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Cancel anytime",
                        fontSize = 11.5.sp,
                        color = subText,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun VerifyWithP39PaymentScreen(
    uiState: P39VerificationUiState,
    onLoadPendingState: () -> Unit,
    onSavePhoneAndContinue: (String) -> Unit,
    onEditPhone: () -> Unit,
    onCheckPaymentNow: () -> Unit,
    onBack: () -> Unit,
    onVerifiedAutoReturn: () -> Unit
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        onLoadPendingState()
    }

    LaunchedEffect(uiState.isVerifiedSuccess) {
        if (uiState.isVerifiedSuccess) {
            delay(2000L)
            onVerifiedAutoReturn()
        }
    }

    var phoneInput by remember(uiState.savedPhone) {
        mutableStateOf(uiState.savedPhone)
    }
    LaunchedEffect(uiState.savedPhone) {
        if (uiState.savedPhone.isNotBlank() && phoneInput.isBlank()) {
            phoneInput = uiState.savedPhone
        }
    }

    val normalizedInput = remember(phoneInput) {
        MegaViewModel.normalizeMyZakaPhone(phoneInput)
    }
    val isPhoneValid = remember(normalizedInput) {
        MegaViewModel.isValidMyZakaPhone(normalizedInput)
    }
    val showValidationError = phoneInput.isNotBlank() && !isPhoneValid
    val showPaymentInstructions = !uiState.isEditingPhone && uiState.savedPhone.isNotBlank()

    val scrollState = rememberScrollState()
    val copyOwnerNumber: () -> Unit = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("MegaChat Owner MyZaka", "76032945"))
        Toast.makeText(context, "Number copied", Toast.LENGTH_SHORT).show()
    }

    val isDark = com.example.ui.theme.LocalIsDarkTheme.current ||
        MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pageBg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val onBg = MaterialTheme.colorScheme.onSurface
    val subText = MaterialTheme.colorScheme.onSurfaceVariant
    val accentTint = if (isDark) Color(0xFFD8B4FE) else DeepPurpleVerifiedColor
    val softPurpleBg = MaterialTheme.colorScheme.surfaceVariant
    val softPurpleBorder = MaterialTheme.colorScheme.outlineVariant
    val warnBg = if (isDark) Color(0xFF3A250A) else Color(0xFFFFFBEB)
    val warnBorder = if (isDark) Color(0xFFB45309) else Color(0xFFFDE68A)
    val warnText = if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)
    val errBg = if (isDark) Color(0xFF3B1219) else Color(0xFFFEF2F2)
    val errBorder = if (isDark) Color(0xFF991B1B) else Color(0xFFFCA5A5)
    val errText = if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("verify_p39_payment_screen")
    ) {
        // Soft ambient top glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF4A0E8A).copy(alpha = 0.09f),
                            Color(0xFFFF6EC4).copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            // Top bar with Back button + "Get Verified ✅"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("verify_p39_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = accentTint
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Get Verified ✅",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentTint
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = "Verified Badge",
                    tint = accentTint,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Verify your account with P39!",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onBg,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pay via MyZaka *167# to get the Deep Purple verified badge!",
                    fontSize = 13.sp,
                    color = subText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "P39 / month • Cancel anytime",
                    fontSize = 11.5.sp,
                    color = subText.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                if (uiState.isLoadingInitial) {
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(22.dp),
                        shadowElevation = if (isDark) 0.dp else 4.dp,
                        border = BorderStroke(1.dp, Brush.linearGradient(MegaCardBorderGradient)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(28.dp)
                        ) {
                            CircularProgressIndicator(
                                color = accentTint,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Loading verification details...",
                                fontSize = 13.sp,
                                color = subText
                            )
                        }
                    }
                } else if (!showPaymentInstructions) {
                    // STEP 1: Enter & Save MyZaka Number
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(22.dp),
                        shadowElevation = if (isDark) 0.dp else 4.dp,
                        border = BorderStroke(1.dp, Brush.linearGradient(MegaCardBorderGradient)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("p39_phone_input_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
                        ) {
                            Text(
                                text = "Your MyZaka number *",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentTint
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = phoneInput,
                                onValueChange = { phoneInput = it },
                                placeholder = {
                                    Text(
                                        text = "71 234 567",
                                        color = subText.copy(alpha = 0.7f)
                                    )
                                },
                                singleLine = true,
                                isError = showValidationError,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Done
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accentTint,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                    focusedTextColor = onBg,
                                    unfocusedTextColor = onBg,
                                    errorTextColor = onBg,
                                    errorBorderColor = MaterialTheme.colorScheme.error,
                                    cursorColor = accentTint
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("p39_myzaka_number_input")
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            if (showValidationError) {
                                Text(
                                    text = "Enter a valid 8-digit MyZaka number starting with 7",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = errText,
                                    modifier = Modifier.testTag("p39_phone_validation_error")
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }

                            Text(
                                text = "Enter the EXACT number you will pay from. If you pay from a different number, verification will fail.",
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = subText
                            )

                            if (!uiState.errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    color = errBg,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, errBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("p39_save_error_banner")
                                ) {
                                    Text(
                                        text = uiState.errorMessage,
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        color = errText,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Button(
                                onClick = { onSavePhoneAndContinue(phoneInput) },
                                enabled = isPhoneValid && !uiState.isSavingPhone,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DeepPurpleVerifiedColor,
                                    contentColor = Color.White,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    disabledContentColor = subText.copy(alpha = 0.65f)
                                ),
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("p39_save_number_continue_button")
                            ) {
                                if (uiState.isSavingPhone) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Saving...",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                } else {
                                    Text(
                                        text = "Save Number & Continue",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // STEP 2: Payment Instructions (ONLY shown after BOTH Supabase saves succeed)
                    val savedPhone = uiState.savedPhone

                    // Big & clear saved number card + Edit action
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(22.dp),
                        shadowElevation = if (isDark) 0.dp else 4.dp,
                        border = BorderStroke(1.dp, Brush.linearGradient(MegaCardBorderGradient)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("p39_payment_instructions_card")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Pay from: $savedPhone",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accentTint,
                                    modifier = Modifier.testTag("p39_saved_pay_from_text")
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(
                                    onClick = {
                                        phoneInput = savedPhone
                                        onEditPhone()
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("p39_edit_phone_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit number",
                                        tint = accentTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Edit",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentTint
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Now dial *167# and send P39 or more to:",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = onBg,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Big Owner MyZaka number + Copy button
                            Surface(
                                color = softPurpleBg,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, softPurpleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = "76 032 945",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp,
                                        color = accentTint,
                                        modifier = Modifier.testTag("p39_owner_myzaka_number_text")
                                    )
                                    Surface(
                                        color = DeepPurpleVerifiedColor,
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(onClick = copyOwnerNumber)
                                            .testTag("p39_copy_number_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = "Copy owner MyZaka number",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Copy",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Exact required amount & warning lines
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✅ P39 = Verified",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = onBg
                                )
                                Text(
                                    text = "✅ More than P39 = Verified + support MegaChat Go 💜",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentTint
                                )
                                Text(
                                    text = "❌ Less than P39 = NOT verified",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                                )
                                Surface(
                                    color = warnBg,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, warnBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "⚠️ Pay from $savedPhone exactly. Different number = no verification.",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 18.sp,
                                        color = warnText,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Text(
                                    text = "No reference/code to enter. Verification can take up to 15 minutes.",
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = subText
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Dial *167# button (copies 76032945 with no spaces, no code/reference)
                    OutlinedButton(
                        onClick = {
                            copyOwnerNumber()
                            runCatching {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:*167%23"))
                                context.startActivity(dialIntent)
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.2.dp, accentTint),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = cardBg,
                            contentColor = accentTint
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("p39_ussd_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = null,
                            tint = accentTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Dial *167#",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Waiting + status feedback
                    val pulseTransition = rememberInfiniteTransition(label = "p39WaitingPulse")
                    val pulseAlpha by pulseTransition.animateFloat(
                        initialValue = 0.45f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(900, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "p39WaitingPulseAlpha"
                    )
                    Surface(
                        color = softPurpleBg,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, softPurpleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    color = accentTint,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .alpha(pulseAlpha)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Waiting for P39 payment from $savedPhone...",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentTint,
                                    modifier = Modifier.alpha(pulseAlpha)
                                )
                            }

                            if (!uiState.statusMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = cardBg,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("p39_check_status_message")
                                ) {
                                    Text(
                                        text = uiState.statusMessage,
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp,
                                        color = accentTint,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // "I have paid - Check verification" button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.linearGradient(MegaPremiumGradientColors))
                            .clickable(enabled = !uiState.isCheckingPayment) {
                                onCheckPaymentNow()
                            }
                            .padding(horizontal = 26.dp, vertical = 13.dp)
                            .testTag("p39_i_have_paid_check_button")
                    ) {
                        if (uiState.isCheckingPayment) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Checking verification...",
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Text(
                                text = "I have paid - Check verification",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }

        // Verified! Celebration overlay with confetti + Deep Purple check
        if (uiState.isVerifiedSuccess) {
            P39VerifiedConfettiOverlay(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("p39_verified_success_overlay")
            )
        }
    }
}

@Composable
private fun P39VerifiedConfettiOverlay(modifier: Modifier = Modifier) {
    val confettiAnim = rememberInfiniteTransition(label = "p39Confetti")
    val progress by confettiAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "p39ConfettiProgress"
    )
    val confettiColors = remember {
        listOf(
            Color(0xFF4A0E8A),
            Color(0xFF7C3AED),
            Color(0xFFFF6EC4),
            Color(0xFF10B981),
            Color(0xFFFACC15),
            Color(0xFF38BDF8)
        )
    }

    val isDark = com.example.ui.theme.LocalIsDarkTheme.current ||
        MaterialTheme.colorScheme.background.luminance() < 0.5f
    val overlayBg = MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
    val cardSurface = MaterialTheme.colorScheme.surface
    val titleColor = if (isDark) Color(0xFFD8B4FE) else DeepPurpleVerifiedColor
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.background(overlayBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val count = 36
            for (i in 0 until count) {
                val seed = (i * 73) % 100
                val xFraction = seed / 100f
                val startY = ((i * 29) % 100) / 100f
                val y = ((startY + progress) % 1f) * size.height
                val x = xFraction * size.width + sin((progress * 6.28f + i).toDouble()).toFloat() * 18f
                drawCircle(
                    color = confettiColors[i % confettiColors.size],
                    radius = (6f + (i % 4) * 2.5f),
                    center = Offset(x, y)
                )
            }
        }

        Surface(
            color = cardSurface,
            shape = RoundedCornerShape(26.dp),
            shadowElevation = if (isDark) 0.dp else 10.dp,
            border = BorderStroke(1.2.dp, Brush.linearGradient(MegaCardBorderGradient)),
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .widthIn(max = 360.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 26.dp, vertical = 28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = "Verified",
                    tint = titleColor,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Verified!",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "You're Verified! Welcome to MegaChat Premium!",
                    fontSize = 13.5.sp,
                    color = subtitleColor,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun VerificationInsightScreen(
    profile: UserProfileState,
    onOpenGetVerified: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val isOwner = profile.isOwner
    val isExpired = !isOwner && MegaViewModel.isVerificationExpired(profile.verifiedUntil)
    val isActivelyVerified = isOwner || (profile.isVerified && !isExpired)
    val daysLeft = if (isOwner) null else MegaViewModel.daysUntilVerificationExpiry(profile.verifiedUntil)
    val isExpiringSoon = !isOwner && isActivelyVerified && daysLeft != null && daysLeft in 0L..3L

    val isDark = com.example.ui.theme.LocalIsDarkTheme.current ||
        MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pageBg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val onBg = MaterialTheme.colorScheme.onSurface
    val subText = MaterialTheme.colorScheme.onSurfaceVariant
    val accentTint = if (isDark) Color(0xFFD8B4FE) else DeepPurpleVerifiedColor
    val pillPurpleBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF3E8FF)
    val pillOrangeBg = if (isDark) Color(0xFF3E2208) else Color(0xFFFFEDD5)
    val pillNeutralBg = MaterialTheme.colorScheme.surfaceVariant
    val verifiedSinceDisplay = com.example.data.DobAgeHelper.formatVerifiedSinceText(
        isOwner = isOwner,
        isVerified = isActivelyVerified,
        verifiedAt = profile.verifiedAt
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("verification_insight_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF4A0E8A).copy(alpha = if (isDark) 0.22f else 0.09f),
                            Color(0xFFFF6EC4).copy(alpha = if (isDark) 0.14f else 0.08f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("verification_insight_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = accentTint
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Verification insight",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentTint
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                color = cardBg,
                shape = RoundedCornerShape(24.dp),
                shadowElevation = if (isDark) 0.dp else 4.dp,
                border = BorderStroke(1.dp, Brush.linearGradient(MegaCardBorderGradient)),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "MegaChat Premium Badge",
                        tint = if (isActivelyVerified) {
                            if (isDark) Color(0xFFC084FC) else DeepPurpleVerifiedColor
                        } else {
                            subText
                        },
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "MegaChat Premium",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentTint
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    com.example.ui.components.OwnerNameBadge(
                        name = profile.name,
                        isVerified = isActivelyVerified,
                        isOwner = isOwner,
                        handle = profile.handle,
                        userId = profile.id,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = onBg,
                        badgeSize = 16.dp,
                        horizontalArrangement = Arrangement.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = when {
                            isOwner -> pillPurpleBg
                            isExpiringSoon -> pillOrangeBg
                            isActivelyVerified -> pillPurpleBg
                            else -> pillNeutralBg
                        },
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = when {
                                isOwner -> "MegaChat Premium • Owner • Forever"
                                isExpiringSoon -> "Expiring Soon"
                                isActivelyVerified -> "Verified Active"
                                isExpired -> "Expired"
                                else -> "Not Verified"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                isOwner -> accentTint
                                isExpiringSoon -> if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C)
                                isActivelyVerified -> accentTint
                                else -> subText
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    InsightDateRow(
                        label = "Verified since",
                        value = verifiedSinceDisplay
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    InsightDateRow(
                        label = "Verified until",
                        value = if (isOwner) "Forever" else profile.verifiedUntil.ifBlank { if (isActivelyVerified) "Monthly" else "—" }
                    )
                    if (isActivelyVerified) {
                        Spacer(modifier = Modifier.height(12.dp))
                        InsightDateRow(
                            label = "Account protection",
                            value = "Protected account"
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    InsightDateRow(
                        label = "Early access",
                        value = if (isActivelyVerified) "Early access: Active" else "Locked"
                    )

                    if (!isOwner) {
                        if (isExpiringSoon) {
                            val daysText = when (daysLeft) {
                                0L -> "today"
                                1L -> "in 1 day"
                                else -> "in $daysLeft days"
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Surface(
                                color = if (isDark) Color(0xFF3E2208) else Color(0xFFFFF7ED),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, if (isDark) Color(0xFFB45309) else Color(0xFFFDBA74)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Your verification ends $daysText! Pay P39 to renew!",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDark) Color(0xFFFED7AA) else Color(0xFF9A3412),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.linearGradient(MegaRenewOrangeGradientColors))
                                    .clickable(onClick = onOpenGetVerified)
                                    .padding(horizontal = 24.dp, vertical = 10.dp)
                                    .testTag("insight_renew_button")
                            ) {
                                Text(
                                    text = "Renew",
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else if (!isActivelyVerified) {
                            Spacer(modifier = Modifier.height(22.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Brush.linearGradient(MegaPremiumGradientColors))
                                    .clickable(onClick = onOpenGetVerified)
                                    .padding(horizontal = 22.dp, vertical = 10.dp)
                                    .testTag("insight_get_verified_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Get verified ✅",
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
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

@Composable
private fun InsightDateRow(label: String, value: String) {
    val rowBg = MaterialTheme.colorScheme.surfaceVariant
    val borderStroke = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val valueColor = MaterialTheme.colorScheme.onSurface
    Surface(
        color = rowBg,
        shape = RoundedCornerShape(14.dp),
        border = borderStroke,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.5.sp,
                color = labelColor,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = value,
                fontSize = 13.5.sp,
                color = valueColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
