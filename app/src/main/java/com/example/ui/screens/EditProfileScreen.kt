package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UserProfileState
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.OnlineGreen

private val BrandDeepPurple = Color(0xFF4B0082)
private val BrandDarkerPurple = Color(0xFF1A0B2E)
private val ToggleOffGray = Color(0xFFD1D5DB)

@Composable
fun EditProfileScreen(
    profile: UserProfileState,
    onSaveProfile: (
        name: String,
        handle: String,
        city: String,
        bio: String,
        email: String,
        isPrivateAccount: Boolean,
        customAvatarUri: String
    ) -> Unit,
    onImpersonationAttempt: ((attemptedName: String, attemptedUsername: String) -> Unit)? = null,
    onChangePassword: () -> Unit = {},
    onSaveMegaVibe: ((String) -> Unit)? = null,
    onBack: () -> Unit
) {
    // Populate directly from the currently logged-in user's profile state (Username is locked and non-editable)
    var displayName by remember(profile.id) { mutableStateOf(profile.name) }
    val username = profile.handle
    var bio by remember(profile.id) { mutableStateOf(profile.bio) }
    var megaVibe by remember(profile.id) { mutableStateOf(profile.megaVibe) }
    var location by remember(profile.id) { mutableStateOf(profile.city) }
    LaunchedEffect(profile.id, profile.megaVibe) {
        if (megaVibe.isEmpty() && profile.megaVibe.isNotEmpty()) {
            megaVibe = profile.megaVibe
        }
    }
    var isPrivateAccount by remember(profile.id) {
        mutableStateOf(profile.isPrivateAccount)
    }
    var customAvatarUri by remember(profile.id) {
        mutableStateOf(profile.customAvatarUri)
    }

    BackHandler {
        onBack()
    }

    // Zero-permission Android Photo Picker -> directly uploads and applies the selected photo without cropping
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            customAvatarUri = uri.toString()
        } else {
            customAvatarUri = customAvatarUri.ifBlank { "drawable://img_avatar_kabelo_1790436036130" }
        }
    }

    val triggerPhotoUpload: () -> Unit = {
        runCatching {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.onFailure {
            customAvatarUri = customAvatarUri.ifBlank { "drawable://img_avatar_kabelo_1790436036130" }
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    var saveErrorMessage by remember(profile.id) { mutableStateOf<String?>(null) }
    val errorScope = rememberCoroutineScope()
    // Saving updates the user profile in MegaViewModel and navigates straight back to ProfileScreen
    val performSaveAndExit: () -> Unit = {
        val finalName = displayName.trim().ifBlank { profile.name }
        val finalBio = bio.trim()
        val finalHandle = if (profile.isOwner) {
            "@${com.example.security.OwnerAccountProtection.OWNER_USERNAME}"
        } else {
            profile.handle
        }

        val isBlockedExact = com.example.security.OwnerAccountProtection.isBlockedExactName(finalName, profile.isOwner)
        val isBlockedBio = com.example.security.OwnerAccountProtection.isBlockedBioClaim(finalBio, profile.isOwner)
        val usernameError = com.example.security.OwnerAccountProtection.validateUsername(finalHandle, profile.isOwner)

        val currentReportedUid = profile.id.trim()
            .ifBlank { com.example.network.SupabaseClient.currentAuthUserId().orEmpty().trim() }

        if (usernameError != null) {
            saveErrorMessage = usernameError
            android.widget.Toast.makeText(context, usernameError, android.widget.Toast.LENGTH_SHORT).show()
            if (!profile.isOwner) {
                errorScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.network.SupabaseClient.submitImpersonationReport(
                        reporterId = "system",
                        reportedId = currentReportedUid,
                        attemptedName = finalName,
                        attemptedUsername = finalHandle,
                        reason = "Tried name: $finalName / username: $finalHandle"
                    )
                }
            }
        } else if (isBlockedExact) {
            val errMsg = "This name is reserved for the owner of MegaChat Go!"
            saveErrorMessage = errMsg
            android.widget.Toast.makeText(context, errMsg, android.widget.Toast.LENGTH_LONG).show()
            if (!profile.isOwner) {
                errorScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.network.SupabaseClient.submitImpersonationReport(
                        reporterId = "system",
                        reportedId = currentReportedUid,
                        attemptedName = finalName,
                        attemptedUsername = finalHandle,
                        reason = "Tried name: $finalName / username: $finalHandle"
                    )
                }
            }
        } else if (isBlockedBio) {
            val errMsg = "This name + bio combination is reserved for the owner of MegaChat Go!"
            saveErrorMessage = errMsg
            android.widget.Toast.makeText(context, errMsg, android.widget.Toast.LENGTH_LONG).show()
            if (!profile.isOwner) {
                errorScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.network.SupabaseClient.submitImpersonationReport(
                        reporterId = "system",
                        reportedId = currentReportedUid,
                        attemptedName = finalName,
                        attemptedUsername = finalHandle,
                        reason = "Tried name: $finalName / username: $finalHandle"
                    )
                }
            }
        } else {
            saveErrorMessage = null
            val finalMegaVibe = com.example.network.sanitizeMegaVibe(megaVibe).trim()
            onSaveProfile(
                finalName,
                finalHandle,
                location.trim().ifBlank { profile.city },
                finalBio,
                profile.email,
                isPrivateAccount,
                customAvatarUri
            )
            onSaveMegaVibe?.invoke(finalMegaVibe)
            onBack()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("edit_profile_screen")
        ) {
            // 1. HEADER: Left back chevron in gray circle, center title "Edit Profile" bold 17sp, right Save text button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable(onClick = onBack)
                        .testTag("edit_profile_back_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = com.example.data.LocalAppLanguage.current.localizedStrings.editProfileLabel,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("edit_profile_header_title")
                )

                Text(
                    text = com.example.data.LocalAppLanguage.current.localizedStrings.saveLabel,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = if (MaterialTheme.colorScheme.background == BrandDarkerPurple) DeepPurplePrimary else BrandDeepPurple,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = performSaveAndExit)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("edit_profile_header_save")
                )
            }

            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 2. AVATAR SECTION (centered):
                // 110dp circular avatar + 36dp bottom-right pencil button + "Tap to upload real photo"
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(116.dp)
                ) {
                    val hasCustomPhoto = customAvatarUri.isNotBlank()
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .shadow(
                                elevation = 10.dp,
                                shape = CircleShape,
                                ambientColor = BrandDarkerPurple.copy(alpha = 0.25f)
                            )
                            .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            .clip(CircleShape)
                            .background(BrandDarkerPurple)
                            .clickable(onClick = triggerPhotoUpload)
                            .testTag("edit_profile_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasCustomPhoto) {
                            if (customAvatarUri.startsWith("drawable://")) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_avatar_kabelo_1790436036130),
                                    contentDescription = "Selected Profile Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = Uri.parse(customAvatarUri),
                                    contentDescription = "Selected Profile Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            MegaAvatar(
                                avatarResName = profile.avatarResName,
                                name = displayName.ifBlank { profile.name },
                                size = 110.dp,
                                isOnline = false,
                                hasStoryRing = false
                            )
                        }
                    }

                    // Bottom-right overlapping 36dp circular edit button
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-2).dp, y = (-2).dp)
                            .size(36.dp)
                            .shadow(6.dp, CircleShape)
                            .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            .clip(CircleShape)
                            .background(BrandDeepPurple)
                            .clickable(onClick = triggerPhotoUpload)
                            .testTag("edit_profile_pencil_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Upload photo",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Tap to upload real photo",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = DeepPurplePrimary,
                    modifier = Modifier
                        .clickable(onClick = triggerPhotoUpload)
                        .padding(vertical = 2.dp)
                        .testTag("tap_to_upload_photo_text")
                )

                Spacer(modifier = Modifier.height(8.dp))

                com.example.ui.components.OwnerNameBadge(
                    name = displayName.ifBlank { profile.name },
                    isVerified = profile.isOwner || (profile.isVerified && !com.example.viewmodel.MegaViewModel.isVerificationExpired(profile.verifiedUntil)),
                    isOwner = profile.isOwner,
                    handle = profile.handle,
                    userId = profile.id,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    badgeSize = 18.dp,
                    horizontalArrangement = Arrangement.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 3. FORM (grouped cards, 5.dp gap, bound to the logged-in user's exact fields)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // DISPLAY NAME
                    AppFormCard(
                        label = "DISPLAY NAME",
                        value = displayName,
                        onValueChange = {
                            displayName = it
                            saveErrorMessage = null
                        },
                        fontWeight = FontWeight.Medium,
                        testTag = "input_display_name"
                    )

                    // USERNAME (locked / non-editable — cannot be changed)
                    AppFormCard(
                        label = "USERNAME",
                        value = username,
                        onValueChange = {},
                        fontWeight = FontWeight.Medium,
                        testTag = "input_username",
                        readOnly = true,
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Username locked",
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    Text(
                        text = "Username can't be changed",
                        fontFamily = InterFontFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xFF9CA3AF),
                        modifier = Modifier.padding(start = 6.dp, top = 0.dp, bottom = 2.dp)
                    )

                    // BIO (textarea 60dp height, character counter bottom right)
                    AppBioCard(
                        label = "BIO",
                        value = bio,
                        onValueChange = {
                            if (it.length <= 150) {
                                bio = it
                                saveErrorMessage = null
                            }
                        },
                        charCounterText = "${bio.length}/150",
                        testTag = "input_bio"
                    )

                    // MEGA VIBE (completely separate from Bio; shown ONLY in Chat info; max 100 graphemes emoji-safe)
                    val megaVibeGraphemeCount = remember(megaVibe) {
                        com.example.network.countMegaVibeGraphemes(megaVibe)
                    }
                    AppBioCard(
                        label = "MEGA VIBE",
                        helperText = "Shown only in Chat info",
                        placeholder = "Drop your Mega Vibe...",
                        value = megaVibe,
                        onValueChange = {
                            megaVibe = com.example.network.sanitizeMegaVibe(it, maxGraphemes = 100, maxNewlines = 3)
                            saveErrorMessage = null
                        },
                        charCounterText = "$megaVibeGraphemeCount/100",
                        testTag = "input_mega_vibe",
                        counterTestTag = "mega_vibe_char_counter"
                    )

                    // LOCATION (exact logged-in user's location with pin icon on right)
                    AppFormCard(
                        label = "LOCATION",
                        value = location,
                        onValueChange = { location = it },
                        fontWeight = FontWeight.Normal,
                        testTag = "input_location",
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = "Location Pin",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4. TOGGLE ROW: "Private Account" title 15sp medium, subtitle "Only approved followers can see" 13sp gray
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isPrivateAccount = !isPrivateAccount }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Private Account",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Only approved followers can see",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        IosStyleToggleSwitch(
                            checked = isPrivateAccount,
                            onCheckedChange = { isPrivateAccount = it },
                            modifier = Modifier.testTag("private_account_toggle")
                        )
                    }
                }

                if (!saveErrorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = Color(0xFFDC2626).copy(alpha = 0.10f),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_error_banner")
                    ) {
                        Text(
                            text = saveErrorMessage.orEmpty(),
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = Color(0xFFDC2626),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                } else {
                    Spacer(modifier = Modifier.height(22.dp))
                }

                // 5. SAVE BUTTON: Full width, deep purple #4B0082, white text, 16sp semibold, rounded-2xl, saves and returns to Profile
                val saveInteractionSource = remember { MutableInteractionSource() }
                val isSavePressed by saveInteractionSource.collectIsPressedAsState()
                val saveScale by animateFloatAsState(
                    targetValue = if (isSavePressed) 0.98f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "saveButtonScale"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(saveScale)
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = Color(0x594B0082),
                            spotColor = Color(0x594B0082)
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(BrandDeepPurple)
                        .clickable(
                            interactionSource = saveInteractionSource,
                            indication = null,
                            onClick = performSaveAndExit
                        )
                        .padding(vertical = 16.dp)
                        .testTag("edit_profile_save_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = com.example.data.LocalAppLanguage.current.localizedStrings.saveChangesLabel,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    onClick = onChangePassword,
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxWidth().testTag("change_password_button")
                ) {
                    Text(
                        text = "Change Password",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        color = DeepPurplePrimary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AppFormCard(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    fontWeight: FontWeight,
    testTag: String,
    readOnly: Boolean = false,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Words,
    trailingContent: (@Composable () -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val unfocusedBorder = MaterialTheme.colorScheme.outline
    val borderColor by animateColorAsState(
        targetValue = if (isFocused && !readOnly) BrandDeepPurple else unfocusedBorder,
        animationSpec = tween(150),
        label = "cardBorderColor"
    )
    val ringColor by animateColorAsState(
        targetValue = if (isFocused && !readOnly) BrandDeepPurple.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(150),
        label = "cardRingColor"
    )

    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val bringScope = rememberCoroutineScope()
    LaunchedEffect(isFocused, value) {
        if (isFocused && !readOnly) {
            delay(80L)
            bringIntoViewRequester.bringIntoView()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .border(
                width = if (isFocused && !readOnly) 3.dp else 0.dp,
                color = ringColor,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(if (isFocused && !readOnly) 1.5.dp else 0.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(
                width = if (isFocused && !readOnly) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 0.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = { if (!readOnly) onValueChange(it) },
                    readOnly = readOnly,
                    enabled = !readOnly,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = capitalization
                    ),
                    textStyle = TextStyle(
                        fontFamily = InterFontFamily,
                        fontWeight = fontWeight,
                        fontSize = 14.5.sp,
                        color = if (readOnly) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        }
                    ),
                    cursorBrush = SolidColor(BrandDeepPurple),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged {
                            isFocused = it.isFocused
                            if (it.isFocused && !readOnly) {
                                bringScope.launch {
                                    delay(120L)
                                    bringIntoViewRequester.bringIntoView()
                                }
                            }
                        }
                        .testTag(testTag)
                )
                if (trailingContent != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    trailingContent()
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AppBioCard(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    charCounterText: String,
    testTag: String,
    helperText: String? = null,
    placeholder: String = "Add a bio to your profile...",
    counterTestTag: String = "bio_char_counter"
) {
    var isFocused by remember { mutableStateOf(false) }
    val unfocusedBorder = MaterialTheme.colorScheme.outline
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) BrandDeepPurple else unfocusedBorder,
        animationSpec = tween(150),
        label = "bioBorderColor"
    )
    val ringColor by animateColorAsState(
        targetValue = if (isFocused) BrandDeepPurple.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(150),
        label = "bioRingColor"
    )

    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val bringScope = rememberCoroutineScope()
    LaunchedEffect(isFocused, value) {
        if (isFocused) {
            delay(80L)
            bringIntoViewRequester.bringIntoView()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .border(
                width = if (isFocused) 3.dp else 0.dp,
                color = ringColor,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(if (isFocused) 1.5.dp else 0.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!helperText.isNullOrBlank()) {
                    Text(
                        text = helperText,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    textStyle = TextStyle(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    cursorBrush = SolidColor(BrandDeepPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .onFocusChanged {
                            isFocused = it.isFocused
                            if (it.isFocused) {
                                bringScope.launch {
                                    delay(120L)
                                    bringIntoViewRequester.bringIntoView()
                                }
                            }
                        }
                        .testTag(testTag)
                )
                Text(
                    text = charCounterText,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .testTag(counterTestTag)
                )
            }
        }
    }
}

@Composable
private fun IosStyleToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) BrandDeepPurple else ToggleOffGray,
        animationSpec = tween(durationMillis = 220),
        label = "iosToggleTrack"
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "iosToggleKnob"
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .size(22.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}
