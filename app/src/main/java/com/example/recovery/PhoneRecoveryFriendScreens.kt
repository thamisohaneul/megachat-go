package com.example.recovery

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.SupabaseClient
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.launch

/**
 * Section 5: Help a Friend Recover + Enter Recovery PIN screens.
 * No app name/logo header inside Recovery screens.
 */
@Composable
fun PhoneRecoveryHelpFriendScreen(
    currentUserId: String,
    isDarkMode: Boolean,
    onOpenLiveMapSession: (sessionId: String, owner: TrustedOwnerItem) -> Unit,
    onBack: () -> Unit
) {
    var selectedOwnerForPin by remember { mutableStateOf<TrustedOwnerItem?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var ownersList by remember { mutableStateOf<List<TrustedOwnerItem>>(emptyList()) }
    var refreshNonce by remember { mutableStateOf(0) }

    LaunchedEffect(currentUserId, refreshNonce) {
        if (!SupabaseClient.isValidUuid(currentUserId)) {
            isLoading = false
            loadError = "Sign in to view friends who chose you as trusted peep."
            return@LaunchedEffect
        }
        isLoading = true
        loadError = null
        val ownerIdsRes = PhoneRecoveryApi.fetchOwnersWhoTrustMe(currentUserId)
        ownerIdsRes.onSuccess { ownerIds ->
            if (ownerIds.isEmpty()) {
                ownersList = emptyList()
                isLoading = false
                return@onSuccess
            }
            val profilesMap = runCatching {
                SupabaseClient.fetchProfilesBatch(ownerIds, forceRefresh = true)
            }.getOrDefault(emptyMap())

            val resolved = ownerIds.map { oid ->
                val row = profilesMap[oid] ?: profilesMap[oid.lowercase()]
                val name = row?.full_name?.takeIf { it.isNotBlank() }
                    ?: row?.display_name?.takeIf { it.isNotBlank() }
                    ?: row?.username?.takeIf { it.isNotBlank() }
                    ?: "Friend"
                val handleRaw = row?.username?.trim().orEmpty()
                val handle = if (handleRaw.startsWith("@")) handleRaw else if (handleRaw.isBlank()) "@user" else "@$handleRaw"
                val activeSess = runCatching {
                    PhoneRecoveryApi.fetchActiveSessionForOwner(oid).getOrNull()
                }.getOrNull()
                TrustedOwnerItem(
                    ownerId = oid,
                    fullName = name,
                    handle = handle,
                    avatarUrl = row?.avatar_url.orEmpty(),
                    hasActiveSession = activeSess != null
                )
            }.sortedBy { it.fullName.lowercase() }
            ownersList = resolved
            isLoading = false
        }.onFailure { err ->
            loadError = err.message ?: "Could not load trusted requests."
            isLoading = false
        }
    }

    selectedOwnerForPin?.let { targetOwner ->
        PhoneRecoveryEnterPinScreen(
            owner = targetOwner,
            isDarkMode = isDarkMode,
            onSessionStarted = { sessionId ->
                selectedOwnerForPin = null
                onOpenLiveMapSession(sessionId, targetOwner)
            },
            onBack = { selectedOwnerForPin = null }
        )
        return
    }

    BackHandler { onBack() }

    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = if (isDarkMode) Color(0xFF171326) else Color(0xFFF9F8FE)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("help_friend_recovery_screen")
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
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Help a Friend Recover",
                fontFamily = InterFontFamily,
                fontSize = 19.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = onBg,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { refreshNonce++ }) {
                Text("Refresh", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
            }
        }
        HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "People who chose you as trusted peep",
                        fontFamily = InterFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = onBg
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Only shared with consent given before. PIN is required.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        color = muted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = DeepPurplePrimary)
                    }
                }
                !loadError.isNullOrBlank() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = loadError.orEmpty(),
                                color = Color(0xFFDC2626),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { refreshNonce++ },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                            ) {
                                Text("Try Again", color = Color.White)
                            }
                        }
                    }
                }
                ownersList.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurplePrimary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PersonOff,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Nobody has chosen you as trusted peep yet.",
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = muted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(ownersList, key = { it.ownerId }) { owner ->
                            Surface(
                                color = cardColor,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MegaAvatar(
                                        avatarResName = owner.avatarUrl,
                                        name = owner.fullName,
                                        size = 48.dp,
                                        ownerId = owner.ownerId
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = owner.fullName,
                                            fontFamily = InterFontFamily,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = onBg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = owner.handle,
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.sp,
                                            color = muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (owner.hasActiveSession) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Active session in progress",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF10B981)
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { selectedOwnerForPin = owner },
                                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Start Recovery", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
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
fun PhoneRecoveryEnterPinScreen(
    owner: TrustedOwnerItem,
    isDarkMode: Boolean,
    onSessionStarted: (sessionId: String) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pinBuffer by remember { mutableStateOf("") }
    var isStarting by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { pinBuffer = "" }
    }

    BackHandler(enabled = !isStarting) {
        pinBuffer = ""
        onBack()
    }

    fun submitStartRecovery() {
        val candidate = pinBuffer.trim()
        pinBuffer = ""
        if (candidate.length != 6) {
            errorText = "Enter the 6-digit recovery PIN."
            return
        }
        isStarting = true
        errorText = null
        scope.launch {
            val res = PhoneRecoveryApi.startRecoveryRpc(owner.ownerId, candidate)
            isStarting = false
            res.onSuccess { sessionId ->
                onSessionStarted(sessionId)
            }.onFailure { err ->
                errorText = err.message ?: "Could not start recovery."
            }
        }
    }

    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val cardColor = if (isDarkMode) Color(0xFF171326) else Color(0xFFF9F8FE)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("enter_recovery_pin_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (!isStarting) {
                        pinBuffer = ""
                        onBack()
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = onBg)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Enter Recovery PIN",
                fontFamily = InterFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = onBg
            )
        }
        HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MegaAvatar(
                            avatarResName = owner.avatarUrl,
                            name = owner.fullName,
                            size = 64.dp,
                            ownerId = owner.ownerId
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = owner.fullName,
                            fontFamily = InterFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = onBg
                        )
                        Text(
                            text = owner.handle,
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            color = muted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = DeepPurplePrimary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Trusted peep",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeepPurplePrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "Enter ${owner.fullName}'s 6-digit Recovery PIN",
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = onBg,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(6) { idx ->
                        val filled = idx < pinBuffer.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (filled) DeepPurplePrimary else Color.Transparent)
                                .border(
                                    width = 2.dp,
                                    color = if (filled) DeepPurplePrimary else muted.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (!errorText.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFFDC2626).copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorText.orEmpty(),
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFDC2626),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                RecoveryNumericKeypad(
                    isDarkMode = isDarkMode,
                    onDigit = { digit ->
                        if (!isStarting && pinBuffer.length < 6) {
                            errorText = null
                            pinBuffer += digit
                        }
                    },
                    onBackspace = {
                        if (!isStarting && pinBuffer.isNotEmpty()) {
                            errorText = null
                            pinBuffer = pinBuffer.dropLast(1)
                        }
                    },
                    onClear = {
                        if (!isStarting) {
                            errorText = null
                            pinBuffer = ""
                        }
                    }
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    enabled = !isStarting && pinBuffer.length == 6,
                    onClick = { submitStartRecovery() },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_live_recovery_button")
                ) {
                    if (isStarting) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.LocationSearching, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Start Live Recovery",
                            fontFamily = InterFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
