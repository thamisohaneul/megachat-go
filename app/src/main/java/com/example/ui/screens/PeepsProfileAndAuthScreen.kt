package com.example.ui.screens

import com.example.ui.components.isUploadedAvatarSource
import com.example.ui.components.ProfileQrCodeHelper
import com.example.ui.components.ProfileQrCameraScannerDialog
import com.example.ui.components.GenuineProfileQrCanvas
import androidx.compose.material.icons.filled.QrCodeScanner
import com.example.data.Profile
import com.megachatgo.data.Supabase
import com.example.network.SupabaseClient
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.filled.Person
import io.github.`jan-tennert`.supabase.auth.providers.builtin.Email
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AudiencePrivacyOption
import com.example.data.ExclusiveProfileTheme
import com.example.data.MegaCoinTransaction
import com.example.data.MegaCoinTransactionType
import com.example.data.PeepEntity
import com.example.data.PostCommentItem
import com.example.data.StoryEntity
import com.example.data.UpdatePostEntity
import com.example.data.UserProfileState
import com.example.ui.components.ChatBackgroundSettingsSection
import com.example.ui.components.FullScreenMediaViewerModal
import com.example.ui.components.MegaAvatar
import com.example.ui.components.PeepsLoadingSkeletonList
import com.example.ui.components.ProfileLoadingSkeletonList
import com.example.ui.components.SkeletonPullToRefreshBox
import com.example.ui.components.ViewableMediaItem
import com.example.ui.components.buildProfilePostsList
import com.example.ui.components.resolveDrawableId
import com.example.ui.components.resolveVisibleProfileAvatar
import com.example.ui.components.saveMediaToGallery
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LightPurpleAccent
import com.example.ui.theme.MegaHeaderGradient
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint
import java.util.Locale

@Composable
fun PeepsScreen(
    peeps: List<PeepEntity>,
    stories: List<StoryEntity> = emptyList(),
    userProfile: UserProfileState = UserProfileState(),
    searchQuery: String,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onToggleAddPeep: (PeepEntity) -> Unit,
    onAddCustomPeep: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onMessagePeep: (String) -> Unit,
    onPeepClick: (PeepEntity) -> Unit = {},
    onStoryClick: (StoryEntity) -> Unit = {},
    onAddStory: (String, String) -> Unit = { _, _ -> },
    onOpenNotificationsScreen: (() -> Unit)? = null
) {
    val filteredPeeps = remember(peeps, searchQuery, userProfile) {
        val currHandle = userProfile.handle.removePrefix("@").lowercase(java.util.Locale.US)
        val currName = userProfile.name.trim().lowercase(java.util.Locale.US)
        val selfPeep = PeepEntity(
            id = if (userProfile.id.isNotBlank()) userProfile.id else "self_user",
            name = userProfile.name.ifBlank { userProfile.fullName.ifBlank { "You" } },
            handle = userProfile.handle.ifBlank { "@you" },
            city = userProfile.city.ifBlank { "Gaborone" },
            roleBio = userProfile.bio.ifBlank { "MegaChat Member" },
            avatarResName = userProfile.avatarResName,
            isOnline = false,
            hasStory = false,
            mutualCount = 0,
            linkedChatId = "chat_self",
            isVerified = userProfile.hasPurchasedVerifiedBadge
        )
        val combined = listOf(selfPeep) + peeps
        val deduplicated = combined.distinctBy { peep ->
            val cleanH = peep.handle.trim().lowercase().removePrefix("@")
            if (cleanH.isNotBlank()) cleanH else peep.name.trim().lowercase()
        }
        if (searchQuery.isBlank()) deduplicated
        else deduplicated.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.city.contains(searchQuery, ignoreCase = true) ||
                it.roleBio.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("peeps_screen")
    ) {
        // Header pulled up closer to status bar (top-right Add Peep button removed)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 2.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Peeps",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Discover creators, builders & friends in Botswana 🇧🇼",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

        }

        // Search Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .height(38.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search Peeps",
                    tint = DeepPurplePrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search peeps to connect...",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Search
                        ),
                        textStyle = TextStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground),
                        cursorBrush = SolidColor(DeepPurplePrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Vertical List of Peeps with Pull-to-Refresh Loading Skeletons
        SkeletonPullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            testTagPrefix = "peeps",
            skeletonContent = { PeepsLoadingSkeletonList() }
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("peeps_list")
            ) {
                if (filteredPeeps.isEmpty()) {
                    item(key = "empty_peeps_item") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 60.dp, horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val infiniteTransition = rememberInfiniteTransition()
                                val alphaAnim by infiniteTransition.animateFloat(
                                    initialValue = 0.45f,
                                    targetValue = 1.0f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(1100, easing = LinearEasing),
                                        repeatMode = RepeatMode.Reverse
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(DeepPurplePrimary.copy(alpha = 0.12f * alphaAnim)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PeopleOutline,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary.copy(alpha = alphaAnim),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "No peeps yet,wait for others to be part of the Lyno family",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPurplePrimary.copy(alpha = alphaAnim),
                                    textAlign = TextAlign.Center,
                                    lineHeight = 22.sp,
                                    modifier = Modifier.testTag("peeps_empty_state_text")
                                )
                            }
                        }
                    }
                } else {
                    items(filteredPeeps, key = { it.id }) { peep ->
                        PeepListItem(
                            peep = peep,
                            userProfile = userProfile,
                            onClick = { onPeepClick(peep) },
                            onToggleAdd = { onToggleAddPeep(peep) },
                            onMessage = {
                                val isSelf = run {
                                    val peepHandleNorm = peep.handle.trim().lowercase().removePrefix("@")
                                    val userHandleNorm = userProfile.handle.trim().lowercase().removePrefix("@")
                                    val peepNameNorm = peep.name.trim().lowercase()
                                    val userNameNorm = userProfile.fullName.ifBlank { userProfile.name }.trim().lowercase()
                                    val emailPrefix = userProfile.email.substringBefore("@").trim().lowercase()
                                    (userHandleNorm.isNotBlank() && (peepHandleNorm == userHandleNorm || peepHandleNorm.replace("_", "") == userHandleNorm.replace("_", ""))) ||
                                    (userNameNorm.isNotBlank() && peepNameNorm == userNameNorm) ||
                                    (emailPrefix.isNotBlank() && (peepHandleNorm == emailPrefix || peepNameNorm == emailPrefix)) ||
                                    peep.id == userProfile.id ||
                                    peep.linkedChatId.startsWith("chat_self") ||
                                    peep.id.removePrefix("peep_").equals(userHandleNorm, ignoreCase = true) ||
                                    peep.id.removePrefix("peep_acc_").equals(userHandleNorm, ignoreCase = true)
                                }
                                val targetChatId = if (isSelf) "chat_self" else peep.linkedChatId
                                onMessagePeep(targetChatId)
                            }
                        )
                    }
                }
            }
        }
    }
}

internal fun formatCompactFollowersCount(count: Long): String {
    if (count < 1000L) return count.toString()
    return when {
        count >= 1_000_000_000L -> {
            val truncatedTenths = (count / 100_000_000L).toDouble() / 10.0
            if (truncatedTenths % 1.0 == 0.0) {
                "${truncatedTenths.toLong()}B"
            } else {
                String.format(java.util.Locale.US, "%.1fB", truncatedTenths)
            }
        }
        count >= 1_000_000L -> {
            val truncatedTenths = (count / 100_000L).toDouble() / 10.0
            if (truncatedTenths % 1.0 == 0.0) {
                "${truncatedTenths.toLong()}M"
            } else {
                String.format(java.util.Locale.US, "%.1fM", truncatedTenths)
            }
        }
        else -> {
            val truncatedTenths = (count / 100L).toDouble() / 10.0
            if (truncatedTenths % 1.0 == 0.0) {
                "${truncatedTenths.toLong()}K"
            } else {
                String.format(java.util.Locale.US, "%.1fK", truncatedTenths)
            }
        }
    }
}

internal fun computePeepFollowersRawCount(peep: PeepEntity): Long {
    return peep.mutualCount.toLong()
}

@Composable
private fun PeepListItem(
    peep: PeepEntity,
    userProfile: UserProfileState = UserProfileState(),
    showFollowButton: Boolean = true,
    onClick: () -> Unit = {},
    onToggleAdd: () -> Unit,
    onMessage: () -> Unit
) {
    val visiblePeepAvatar = resolveVisibleProfileAvatar(
        rawUploadedAvatar = peep.avatarResName,
        profilePicPrivacy = userProfile.profilePicPrivacy,
        excludedPeepIds = userProfile.excludedProfilePicPeepIds,
        targetPeepId = peep.id,
        isFollowingOrFollower = peep.isAdded
    )
    val isCurrentLoggedInAccount = remember(peep, userProfile) {
        val peepHandleNorm = peep.handle.trim().lowercase().removePrefix("@")
        val userHandleNorm = userProfile.handle.trim().lowercase().removePrefix("@")
        val peepNameNorm = peep.name.trim().lowercase()
        val userNameNorm = userProfile.fullName.ifBlank { userProfile.name }.trim().lowercase()
        val emailPrefix = userProfile.email.substringBefore("@").trim().lowercase()

        (userHandleNorm.isNotBlank() && (peepHandleNorm == userHandleNorm || peepHandleNorm.replace("_", "") == userHandleNorm.replace("_", ""))) ||
        (userNameNorm.isNotBlank() && peepNameNorm == userNameNorm) ||
        (emailPrefix.isNotBlank() && (peepHandleNorm == emailPrefix || peepNameNorm == emailPrefix)) ||
        peep.id.removePrefix("peep_").equals(userHandleNorm, ignoreCase = true) ||
        peep.id.removePrefix("peep_acc_").equals(userHandleNorm, ignoreCase = true)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("peep_list_item_${peep.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .testTag("peep_avatar_box_${peep.id}"),
                contentAlignment = Alignment.Center
            ) {
                MegaAvatar(
                    avatarResName = visiblePeepAvatar,
                    name = peep.name,
                    size = 50.dp,
                    isOnline = peep.isOnline,
                    hasStoryRing = false,
                    onlineDotSize = 13.dp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = peep.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (peep.isVerified) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Verified Profile",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                val formattedFollowers = formatCompactFollowersCount(computePeepFollowersRawCount(peep))
                val cleanHandle = if (peep.handle.startsWith("@")) peep.handle else "@${peep.handle.ifBlank { "user" }}"
                Text(
                    text = "$cleanHandle • $formattedFollowers followers • ${peep.mutualCount} mutual peeps",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .testTag("peep_followers_subtitle_${peep.id}")
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isCurrentLoggedInAccount) {
                    Surface(
                        color = SoftPurpleTint,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("peep_you_badge_${peep.id}")
                    ) {
                        Text(
                            text = "You",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else if (showFollowButton) {
                    Button(
                        onClick = onToggleAdd,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                peep.isAdded -> SoftPurpleTint
                                peep.isRequested -> Color.LightGray
                                else -> DeepPurplePrimary
                            },
                            contentColor = when {
                                peep.isAdded -> DeepPurplePrimary
                                peep.isRequested -> Color.DarkGray
                                else -> Color.White
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("peep_follow_button_${peep.id}")
                    ) {
                        Text(
                            text = when {
                                peep.isAdded -> "Following"
                                peep.isRequested -> "Requested"
                                else -> "Follow"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    onClick = onMessage,
                    color = SoftPurpleTint,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.ChatBubbleOutline,
                            contentDescription = "Chat with ${peep.name}",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

private enum class ProfileTabSection {
    POSTS,
    FOLLOWERS,
    FOLLOWING,
    WALLET
}

private fun drawableResIdToName(drawableResId: Int?): String = when (drawableResId) {
    R.drawable.img_avatar_kabelo_1790436036130 -> "img_avatar_kabelo_1790436036130"
    R.drawable.img_avatar_lesego_1790436047817 -> "img_avatar_lesego_1790436047817"
    R.drawable.img_avatar_thabo_1790436058384 -> "img_avatar_thabo_1790436058384"
    R.drawable.megachat_white_bubble_purple_bolt_icon_1790579095122 -> "megachat_white_bubble_purple_bolt_icon_1790579095122"
    R.drawable.img_botswana_sunset_1790436069455 -> "img_botswana_sunset_1790436069455"
    else -> ""
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: UserProfileState,
    posts: List<UpdatePostEntity>,
    allPeeps: List<PeepEntity> = emptyList(),
    postComments: Map<String, List<PostCommentItem>> = emptyMap(),
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onUpdateProfile: (String, String, String, String) -> Unit,
    onOpenEditProfileScreen: () -> Unit = {},
    onOpenSettingsScreen: () -> Unit = {},
    onToggleDarkMode: () -> Unit = {},
    onToggleDataSaver: () -> Unit = {},
    onOpenAuthScreen: () -> Unit = {},
    viewedPeep: PeepEntity? = null,
    onBackFromPeepProfile: (() -> Unit)? = null,
    onToggleFollowPeep: ((PeepEntity) -> Unit)? = null,
    onMessagePeep: ((PeepEntity) -> Unit)? = null,
    onSelectPeep: ((PeepEntity) -> Unit)? = null,
    onToggleLikePost: ((UpdatePostEntity) -> Unit)? = null,
    onAddCommentToPost: ((UpdatePostEntity, String) -> Unit)? = null,
    onDeletePost: ((String) -> Unit)? = null,
    onRepostPost: ((UpdatePostEntity) -> Unit)? = null,
    onAddToStoryFromPost: ((UpdatePostEntity) -> Unit)? = null,
    followersCount: Long? = null,
    followingCount: Long? = null,
    onOpenCreatePostScreen: (() -> Unit)? = null,
    onOpenCreateStoryScreen: (() -> Unit)? = null,
    onCreatePostFull: ((String, String, Boolean, String, AudiencePrivacyOption) -> Unit)? = null,
    onAddStoryWithImage: ((String, String, String, AudiencePrivacyOption, List<String>) -> Unit)? = null,
    onAddStoryFull: ((String, String, String, AudiencePrivacyOption, List<String>, String, String, String, String) -> Unit)? = null,
    onClaimDailyLogin: (() -> Unit)? = null,
    onInviteFriendReward: ((String) -> Unit)? = null,
    onReceiveReactionReward: (() -> Unit)? = null,
    onPurchaseOrEquipTheme: ((ExclusiveProfileTheme) -> Unit)? = null,
    onBoostStory24h: (() -> Unit)? = null,
    onPurchaseVerifiedBadge: (() -> Unit)? = null,
    onSubScreenFullScreenChanged: ((Boolean) -> Unit)? = null,
    followerIds: Set<String> = emptySet()
) {
    var internalSelectedPeep by remember(viewedPeep?.id) { mutableStateOf<PeepEntity?>(null) }
    val activePeep = internalSelectedPeep ?: viewedPeep
    var showEditDialog by remember { mutableStateOf(false) }
    var showProfilePlusMenu by remember { mutableStateOf(false) }
    var showProfileCreatePostScreen by remember { mutableStateOf(false) }
    var showProfileCreateStoryScreen by remember { mutableStateOf(false) }
    var selectedSection by remember(activePeep?.id) { mutableStateOf(ProfileTabSection.POSTS) }
    var activeViewedMediaItem by remember { mutableStateOf<ViewableMediaItem?>(null) }
    var activeCommentPostId by remember { mutableStateOf<String?>(null) }
    var likedMediaIds by remember(posts) { mutableStateOf(posts.filter { it.isLiked }.map { it.id }.toSet()) }
    var customLikeCounts by remember { mutableStateOf(mapOf<String, Int>()) }
    var localPostComments by remember { mutableStateOf(mapOf<String, List<PostCommentItem>>()) }
    var deletedCommentIds by remember { mutableStateOf(setOf<String>()) }
    var commentCounter by remember { mutableIntStateOf(0) }
    val isViewingPeep = activePeep != null
    var editedPeepNameOverride by remember(activePeep?.id) { mutableStateOf<String?>(null) }
    var showPeepMoreMenu by remember { mutableStateOf(false) }
    var showEditPeepNameDialog by remember { mutableStateOf(false) }
    var showSharePeepFullScreen by remember { mutableStateOf(false) }
    var showShareProfileSheet by remember { mutableStateOf(false) }
    var showCameraScannerDialog by remember { mutableStateOf(false) }
    var showGroupsInCommonDialog by remember { mutableStateOf(false) }

    val profileScrollState = rememberScrollState()

    val isProfileSubScreenFullScreen = showProfileCreatePostScreen ||
        showProfileCreateStoryScreen ||
        showSharePeepFullScreen ||
        showShareProfileSheet ||
        showCameraScannerDialog ||
        activeCommentPostId != null ||
        (activeViewedMediaItem != null && activeViewedMediaItem?.isProfilePicture == false)

    androidx.compose.runtime.LaunchedEffect(isProfileSubScreenFullScreen) {
        onSubScreenFullScreenChanged?.invoke(isProfileSubScreenFullScreen)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            onSubScreenFullScreenChanged?.invoke(false)
        }
    }

    // Local MegaCoins state synchronized with profile so standalone ProfileScreen tests and full ViewModel flows both work seamlessly
    var localBalance by remember(profile.megaCoinsBalance) { mutableIntStateOf(profile.megaCoinsBalance) }
    var localDailyClaimed by remember(profile.dailyLoginClaimedToday) { mutableStateOf(profile.dailyLoginClaimedToday) }
    var localStreakDays by remember(profile.loginStreakDays) { mutableIntStateOf(profile.loginStreakDays) }
    var localInvitedCount by remember(profile.invitedFriendsCount) { mutableIntStateOf(profile.invitedFriendsCount) }
    var localReactionsEarnedCount by remember(profile.postReactionsEarnedCount) { mutableIntStateOf(profile.postReactionsEarnedCount) }
    var localUnlockedThemes by remember(profile.unlockedProfileThemeIds) { mutableStateOf(profile.unlockedProfileThemeIds) }
    var localActiveThemeId by remember(profile.activeProfileThemeId) { mutableStateOf(profile.activeProfileThemeId) }
    var localStoryBoosted by remember(profile.isStoryBoosted24h) { mutableStateOf(profile.isStoryBoosted24h) }
    var localHasVerifiedBadge by remember(profile.hasPurchasedVerifiedBadge) { mutableStateOf(profile.hasPurchasedVerifiedBadge) }
    var localTransactions by remember(profile.megaCoinTransactions) { mutableStateOf(profile.megaCoinTransactions) }
    var walletStatusBanner by remember { mutableStateOf<String?>(null) }
    val activeExclusiveTheme = remember(localActiveThemeId) { ExclusiveProfileTheme.fromId(localActiveThemeId) }

    val handleClaimDailyLogin: () -> Unit = {
        if (!localDailyClaimed) {
            val reward = 50
            val nextStreak = localStreakDays + 1
            val tx = MegaCoinTransaction(
                id = "tx_login_${System.currentTimeMillis()}",
                title = "Daily Login Bonus (Day $nextStreak)",
                description = "Earned +$reward MegaCoins for daily check-in",
                amount = reward,
                isEarned = true,
                timestampText = "Just now",
                type = MegaCoinTransactionType.EARNED_DAILY_LOGIN
            )
            localBalance += reward
            localDailyClaimed = true
            localStreakDays = nextStreak
            localTransactions = listOf(tx) + localTransactions
            walletStatusBanner = "Claimed +$reward MegaCoins for Daily Login! 🪙"
        } else {
            walletStatusBanner = "Daily login bonus already claimed today! Come back tomorrow 🪙"
        }
        onClaimDailyLogin?.invoke()
    }

    val handleInviteFriendReward: (String) -> Unit = { friendLabel ->
        val reward = 75
        val tx = MegaCoinTransaction(
            id = "tx_invite_${System.currentTimeMillis()}",
            title = "Invited Friend Bonus",
            description = "Earned +$reward MegaCoins for inviting $friendLabel",
            amount = reward,
            isEarned = true,
            timestampText = "Just now",
            type = MegaCoinTransactionType.EARNED_INVITE_FRIEND
        )
        localBalance += reward
        localInvitedCount += 1
        localTransactions = listOf(tx) + localTransactions
        walletStatusBanner = "Earned +$reward MegaCoins for inviting $friendLabel! 🪙"
        onInviteFriendReward?.invoke(friendLabel)
    }

    val handleReceiveReactionReward: () -> Unit = {
        val reward = 25
        val tx = MegaCoinTransaction(
            id = "tx_reaction_${System.currentTimeMillis()}",
            title = "Post Reactions Reward",
            description = "Earned +$reward MegaCoins from reactions on your post",
            amount = reward,
            isEarned = true,
            timestampText = "Just now",
            type = MegaCoinTransactionType.EARNED_POST_REACTION
        )
        localBalance += reward
        localReactionsEarnedCount += 1
        localTransactions = listOf(tx) + localTransactions
        walletStatusBanner = "Earned +$reward MegaCoins from post reactions! 🪙"
        onReceiveReactionReward?.invoke()
    }

    val handlePurchaseOrEquipTheme: (ExclusiveProfileTheme) -> Unit = { theme ->
        if (theme.id in localUnlockedThemes) {
            localActiveThemeId = theme.id
            walletStatusBanner = "Equipped ${theme.title} profile theme! 🎨"
        } else if (localBalance >= theme.costCoins) {
            val tx = MegaCoinTransaction(
                id = "tx_theme_${System.currentTimeMillis()}",
                title = "Unlocked ${theme.title}",
                description = "Purchased exclusive profile theme",
                amount = theme.costCoins,
                isEarned = false,
                timestampText = "Just now",
                type = MegaCoinTransactionType.SPENT_PROFILE_THEME
            )
            localBalance = (localBalance - theme.costCoins).coerceAtLeast(0)
            localUnlockedThemes = localUnlockedThemes + theme.id
            localActiveThemeId = theme.id
            localTransactions = listOf(tx) + localTransactions
            walletStatusBanner = "Unlocked & equipped ${theme.title}! 🎨🪙"
        } else {
            walletStatusBanner = "Need ${theme.costCoins} MegaCoins to unlock ${theme.title}!"
        }
        onPurchaseOrEquipTheme?.invoke(theme)
    }

    val handleBoostStory24h: () -> Unit = {
        val cost = 100
        if (localStoryBoosted) {
            walletStatusBanner = "Your story visibility is already boosted for 24 hours! ⚡"
        } else if (localBalance >= cost) {
            val tx = MegaCoinTransaction(
                id = "tx_boost_${System.currentTimeMillis()}",
                title = "24h Story Visibility Boost",
                description = "Boosted your story to top visibility for 24 hours",
                amount = cost,
                isEarned = false,
                timestampText = "Just now",
                type = MegaCoinTransactionType.SPENT_STORY_BOOST
            )
            localBalance = (localBalance - cost).coerceAtLeast(0)
            localStoryBoosted = true
            localTransactions = listOf(tx) + localTransactions
            walletStatusBanner = "Story visibility boosted for 24 hours! ⚡🪙"
        } else {
            walletStatusBanner = "Need $cost MegaCoins to boost story visibility for 24h!"
        }
        onBoostStory24h?.invoke()
    }

    val handlePurchaseVerifiedBadge: () -> Unit = {
        val cost = 150
        if (localHasVerifiedBadge) {
            walletStatusBanner = "Verified Badge is already active on your profile! ✓"
        } else if (localBalance >= cost) {
            val tx = MegaCoinTransaction(
                id = "tx_verified_${System.currentTimeMillis()}",
                title = "Purchased Verified Badge",
                description = "Unlocked permanent MegaChat Go Verified Badge",
                amount = cost,
                isEarned = false,
                timestampText = "Just now",
                type = MegaCoinTransactionType.SPENT_VERIFIED_BADGE
            )
            localBalance = (localBalance - cost).coerceAtLeast(0)
            localHasVerifiedBadge = true
            localTransactions = listOf(tx) + localTransactions
            walletStatusBanner = "Official Verified Badge unlocked! ✓🪙"
        } else {
            walletStatusBanner = "Need $cost MegaCoins to purchase Verified Badge!"
        }
        onPurchaseVerifiedBadge?.invoke()
    }

    if (showProfileCreatePostScreen) {
        CreatePostScreen(
            userProfile = profile,
            onPublishPost = { content, location, includePhoto, imageResOrUri, audience ->
                onCreatePostFull?.invoke(content, location, includePhoto, imageResOrUri, audience)
                showProfileCreatePostScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            },
            onDeletePost = {
                showProfileCreatePostScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            },
            onBack = {
                showProfileCreatePostScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            }
        )
        return
    }

    if (showProfileCreateStoryScreen) {
        CreateStoryScreen(
            userProfile = profile,
            allPeeps = allPeeps,
            onPublishStory = { caption, location, imageResOrUri, audience, mentions ->
                onAddStoryWithImage?.invoke(caption, location, imageResOrUri, audience, mentions)
                showProfileCreateStoryScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            },
            onPublishStoryFull = { caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData ->
                onAddStoryFull?.invoke(caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData)
                    ?: onAddStoryWithImage?.invoke(caption, location, imageResOrUri, audience, mentions)
                showProfileCreateStoryScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            },
            onDeleteStory = {
                showProfileCreateStoryScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            },
            onBack = {
                showProfileCreateStoryScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            }
        )
        return
    }

    if (isViewingPeep && (onBackFromPeepProfile != null || internalSelectedPeep != null)) {
        BackHandler {
            when {
                activeCommentPostId != null -> activeCommentPostId = null
                activeViewedMediaItem != null -> activeViewedMediaItem = null
                selectedSection != ProfileTabSection.POSTS -> selectedSection = ProfileTabSection.POSTS
                internalSelectedPeep != null -> internalSelectedPeep = null
                else -> onBackFromPeepProfile?.invoke()
            }
        }
    }

    val displayedName = if (isViewingPeep) (editedPeepNameOverride ?: activePeep?.name ?: profile.name) else (profile.fullName.ifBlank { profile.name })
    val displayedHandle = activePeep?.handle ?: profile.handle
    val displayedCountry = activePeep?.city ?: profile.city.ifBlank { profile.country }
    val displayedBio = activePeep?.roleBio ?: profile.bio
    val rawDisplayedAvatar = activePeep?.avatarResName ?: profile.effectiveUploadedAvatar()
    val displayedAvatarRes = resolveVisibleProfileAvatar(
        rawUploadedAvatar = rawDisplayedAvatar,
        profilePicPrivacy = profile.profilePicPrivacy,
        excludedPeepIds = profile.excludedProfilePicPeepIds,
        targetPeepId = activePeep?.id,
        isFollowingOrFollower = activePeep?.isAdded ?: true
    )

    // ... (rest of code)
    // Find all occurrences of displayedCountry and replace with displayedCountry in this file
    // I will use sed to replace them all at once
    // Actually, sed might be risky, I will manually replace with edit_file if possible or search/replace block.
    // Given the number of occurrences, I will do it in chunks.

    val fallbackPeeps = remember {
        listOf(
            PeepEntity(
                id = "peep_1",
                name = "Lesego Mpho",
                handle = "@lesego_art",
                city = "Maun 🇧🇼",
                roleBio = "Visual Storyteller & Okavango Photographer 📸",
                avatarResName = "img_avatar_lesego_1790436047817",
                isOnline = false,
                hasStory = true,
                mutualCount = 34,
                isAdded = false,
                linkedChatId = "chat_lesego"
            ),
            PeepEntity(
                id = "peep_2",
                name = "Thabo Beats",
                handle = "@thabo_beats",
                city = "Gaborone 🇧🇼",
                roleBio = "Amapiano Producer & Sound Engineer 🎹🔥",
                avatarResName = "img_avatar_thabo_1790436058384",
                isOnline = false,
                hasStory = true,
                mutualCount = 52,
                isAdded = false,
                linkedChatId = "chat_thabo"
            ),
            PeepEntity(
                id = "peep_3",
                name = "Amantle Seretse",
                handle = "@amantle_bw",
                city = "Gaborone 🇧🇼",
                roleBio = "FinTech Product Lead • Marathon Runner 🏃🏾‍♀️",
                avatarResName = "AM",
                isOnline = false,
                hasStory = true,
                mutualCount = 19,
                isAdded = false,
                linkedChatId = "chat_amantle"
            ),
            PeepEntity(
                id = "peep_4",
                name = "Kgosi Modise",
                handle = "@kgosi_tech",
                city = "Francistown 🇧🇼",
                roleBio = "Distributed Systems & Offline-First Architect ⚡",
                avatarResName = "KG",
                isOnline = false,
                hasStory = true,
                mutualCount = 27,
                isAdded = false,
                linkedChatId = "chat_kgosi"
            ),
            PeepEntity(
                id = "peep_5",
                name = "Neo Khama",
                handle = "@neo_designs",
                city = "Gaborone 🇧🇼",
                roleBio = "Design Systems • Glassmorphism & Motion 💜",
                avatarResName = "NE",
                isOnline = false,
                hasStory = true,
                mutualCount = 41,
                isAdded = false,
                linkedChatId = "chat_neo"
            ),
            PeepEntity(
                id = "peep_6",
                name = "Boitumelo Tau",
                handle = "@boity_bw",
                city = "Kasane 🇧🇼",
                roleBio = "Eco-Safari Curator & Wildlife Conservationist 🦁",
                avatarResName = "BO",
                isOnline = false,
                hasStory = true,
                mutualCount = 15,
                isAdded = false,
                linkedChatId = "chat_boitumelo"
            )
        )
    }

    val sourcePeeps = if (allPeeps.isNotEmpty()) allPeeps else fallbackPeeps

    val currentUserAsPeep = remember(profile) {
        PeepEntity(
            id = profile.id.ifBlank { "current_user_me" },
            name = profile.fullName.ifBlank { profile.name.ifBlank { "You" } },
            handle = profile.handle.ifBlank { "@user" },
            city = profile.city.ifBlank { profile.country },
            roleBio = profile.bio.ifBlank { "MegaChat User" },
            avatarResName = profile.effectiveUploadedAvatar().ifBlank { "MC" },
            isOnline = false,
            hasStory = false,
            mutualCount = 0,
            isAdded = true,
            linkedChatId = "chat_self",
            isVerified = profile.isVerified
        )
    }

    // Users who followed this profile
    val followersForProfile = remember(sourcePeeps, activePeep?.id, activePeep?.isAdded, followerIds, currentUserAsPeep, profile) {
        val rawList = if (activePeep != null) {
            val others = sourcePeeps.filter { it.id != activePeep.id }
            val shift = (activePeep.id.hashCode().let { kotlin.math.abs(it) }) % others.size.coerceAtLeast(1)
            val baseList = others.drop(shift) + others.take(shift)
            if (activePeep.isAdded) {
                listOf(currentUserAsPeep) + baseList.filter { it.id != currentUserAsPeep.id }
            } else {
                baseList.filter { it.id != currentUserAsPeep.id }
            }
        } else {
            // For self, use actual followerIds
            sourcePeeps.filter { it.id in followerIds }
        }
        rawList.distinctBy { it.id }
            .filterNot { it.id == profile.id || it.handle.equals(profile.handle, ignoreCase = true) || it.name.equals(profile.name, ignoreCase = true) }
    }

    // Users this profile is following
    val followingForProfile = remember(sourcePeeps, activePeep?.id, profile) {
        val rawList = if (activePeep != null) {
            // Fallback for others
            val others = sourcePeeps.filter { it.id != activePeep.id }.reversed()
            val shift = ((activePeep.id.hashCode().let { kotlin.math.abs(it) }) + 2) % others.size.coerceAtLeast(1)
            others.drop(shift) + others.take(shift)
        } else {
            // For self, show all peeps that the user is currently following
            sourcePeeps.filter { it.isAdded }
        }
        rawList.distinctBy { it.id }
            .filterNot { it.id == profile.id || it.handle.equals(profile.handle, ignoreCase = true) || it.name.equals(profile.name, ignoreCase = true) }
    }

    val ownerKey = activePeep?.id ?: "self_user"
    val effectiveAvatarForPosts = displayedAvatarRes
    var deletedProfilePostIds by remember { mutableStateOf(setOf<String>()) }

    // Combine any user-published posts for this profile with the 18 rich profile posts (6 rows of 3)
    val profilePostsList = remember(ownerKey, displayedName, displayedHandle, effectiveAvatarForPosts, displayedCountry, posts, deletedProfilePostIds) {
        val authoredFeedItems = posts.filter {
            it.channelId.isBlank() &&
                !it.contentText.startsWith("POLL|") &&
                (it.authorHandle.equals(displayedHandle, ignoreCase = true) ||
                    it.authorName.equals(displayedName, ignoreCase = true))
        }.map { feedPost ->
            val firstSource = feedPost.imageResName.substringBefore(",").trim()
            val resolvedDrawable = resolveDrawableId(firstSource)
            val isCustomUri = firstSource.startsWith("content://") ||
                firstSource.startsWith("file://") ||
                firstSource.startsWith("http://") ||
                firstSource.startsWith("https://") ||
                firstSource.startsWith("drawable://")
            ViewableMediaItem(
                id = feedPost.id,
                title = "",
                caption = feedPost.contentText,
                authorName = displayedName,
                authorHandle = displayedHandle,
                authorAvatarResName = effectiveAvatarForPosts,
                locationOrSubtitle = "${feedPost.location} • ${feedPost.timeAgo}",
                drawableResId = resolvedDrawable,
                imageUri = if (isCustomUri || feedPost.imageResName.contains(",")) feedPost.imageResName else "",
                initialLikesCount = feedPost.likesCount,
                isProfilePicture = false
            )
        }
        val baseItems = buildProfilePostsList(
            ownerId = ownerKey,
            ownerName = displayedName,
            ownerHandle = displayedHandle,
            ownerAvatar = effectiveAvatarForPosts,
            ownerCity = displayedCountry
        )
        (authoredFeedItems + baseItems)
            .distinctBy { it.id }
            .filterNot { it.id in deletedProfilePostIds }
    }

    val openProfilePictureViewer: () -> Unit = open@{
        val targetAvatar = rawDisplayedAvatar.ifBlank { displayedAvatarRes }
        val resolvedDrawable = resolveDrawableId(targetAvatar) ?: resolveDrawableId(displayedAvatarRes)
        if (!isUploadedAvatarSource(targetAvatar) && resolvedDrawable == null) {
            // Accounts without profile picture: tapping header does not open anything
            return@open
        }
        val uriToView = if (
            targetAvatar.startsWith("content://") ||
            targetAvatar.startsWith("file://") ||
            targetAvatar.startsWith("http://") ||
            targetAvatar.startsWith("https://") ||
            targetAvatar.startsWith("drawable://")
        ) {
            targetAvatar
        } else if (resolvedDrawable != null) {
            ""
        } else if (targetAvatar.isNotBlank()) {
            "drawable://$targetAvatar"
        } else {
            ""
        }
        activeViewedMediaItem = ViewableMediaItem(
            id = "avatar_${ownerKey}",
            title = displayedName,
            caption = displayedBio.ifBlank { "Verified MegaChat Go profile picture from $displayedCountry" },
            authorName = displayedName,
            authorHandle = displayedHandle,
            authorAvatarResName = targetAvatar,
            locationOrSubtitle = displayedCountry,
            drawableResId = resolvedDrawable,
            imageUri = uriToView,
            initialLikesCount = 0,
            isProfilePicture = true
        )
    }

    if (activeCommentPostId != null) {
        val targetId = activeCommentPostId!!
        val allProfileAndFollowerMedia = remember(profilePostsList, followersForProfile) {
            profilePostsList + followersForProfile.mapNotNull { fp ->
                buildProfilePostsList(
                    ownerId = fp.id,
                    ownerName = fp.name,
                    ownerHandle = fp.handle,
                    ownerAvatar = fp.avatarResName,
                    ownerCity = fp.city
                ).firstOrNull()
            }
        }
        val matchedMedia = allProfileAndFollowerMedia.find { it.id == targetId }
        val matchedFeedPost = posts.find { it.id == targetId }
        val itemLikes = customLikeCounts[targetId]
            ?: matchedMedia?.initialLikesCount
            ?: matchedFeedPost?.likesCount
            ?: 0
        val itemLiked = (targetId in likedMediaIds) || (matchedFeedPost?.isLiked == true)
        val mergedComments = mergeRemoteAndLocalComments(
            remote = postComments[targetId].orEmpty(),
            local = localPostComments[targetId].orEmpty()
        ).filterNot { it.id in deletedCommentIds }

        val targetPostEntity = matchedFeedPost?.copy(
            likesCount = itemLikes,
            isLiked = itemLiked,
            commentsCount = mergedComments.size
        ) ?: matchedMedia?.let { media ->
            UpdatePostEntity(
                id = media.id,
                authorName = media.authorName,
                authorHandle = media.authorHandle,
                authorAvatarResName = media.authorAvatarResName,
                location = media.locationOrSubtitle.substringBefore(" • ").ifBlank { displayedCountry },
                timeAgo = media.locationOrSubtitle.substringAfter(" • ", "1d ago"),
                contentText = when {
                    media.title.isNotBlank() && media.caption.isNotBlank() -> "${media.title.trim().removePrefix("—").removePrefix("-").trim()} — ${media.caption.trim().removePrefix("—").removePrefix("-").trim()}"
                    media.title.isNotBlank() -> media.title.trim().removePrefix("—").removePrefix("-").trim()
                    else -> media.caption.trim().removePrefix("—").removePrefix("-").trim()
                },
                imageResName = media.imageUri.ifBlank { drawableResIdToName(media.drawableResId) },
                likesCount = itemLikes,
                commentsCount = mergedComments.size,
                isLiked = itemLiked
            )
        }

        if (targetPostEntity != null) {
            MegaPostDetailScreen(
                post = targetPostEntity,
                peeps = sourcePeeps,
                userProfile = profile,
                comments = mergedComments,
                onToggleLike = {
                    val nowLiked = !itemLiked
                    likedMediaIds = if (nowLiked) likedMediaIds + targetId else likedMediaIds - targetId
                    customLikeCounts = customLikeCounts + (
                        targetId to (if (nowLiked) itemLikes + 1 else (itemLikes - 1).coerceAtLeast(0))
                    )
                    onToggleLikePost?.invoke(targetPostEntity)
                },
                onAddComment = { commentText ->
                    val trimmed = commentText.trim()
                    if (trimmed.isNotBlank()) {
                        if (onAddCommentToPost != null) {
                            onAddCommentToPost.invoke(targetPostEntity, trimmed)
                        } else {
                            commentCounter += 1
                            val newComment = PostCommentItem(
                                id = "profile_comment_${System.currentTimeMillis()}_$commentCounter",
                                postId = targetId,
                                authorName = profile.name,
                                authorHandle = profile.handle,
                                authorAvatarResName = profile.effectiveUploadedAvatar(),
                                text = trimmed,
                                timeAgo = "Just now"
                            )
                            val existing = localPostComments[targetId].orEmpty()
                            localPostComments = localPostComments + (targetId to (existing + newComment))
                        }
                    }
                },
                onDeleteComment = { commentId ->
                    deletedCommentIds = deletedCommentIds + commentId
                    val existing = localPostComments[targetId].orEmpty()
                    localPostComments = localPostComments + (targetId to existing.filterNot { it.id == commentId })
                },
                onOpenAuthorProfile = { peep ->
                    activeCommentPostId = null
                    internalSelectedPeep = peep
                    onSelectPeep?.invoke(peep)
                },
                onDeletePost = {
                    deletedProfilePostIds = deletedProfilePostIds + targetId
                    onDeletePost?.invoke(targetId)
                    activeCommentPostId = null
                    onSubScreenFullScreenChanged?.invoke(false)
                },
                onBack = {
                    activeCommentPostId = null
                    onSubScreenFullScreenChanged?.invoke(false)
                }
            )
            return
        }
    }

    if (activeViewedMediaItem != null && activeViewedMediaItem?.isProfilePicture == false) {
        val currentMedia = activeViewedMediaItem!!
        val initialIdx = profilePostsList.indexOfFirst { it.id == currentMedia.id }.coerceAtLeast(0)
        ProfilePostFormatStyleModal(
            items = profilePostsList,
            initialIndex = initialIdx,
            peeps = sourcePeeps,
            userProfile = profile,
            displayedCountry = displayedCountry,
            isItemLiked = { item -> item.id in likedMediaIds },
            getItemLikesCount = { item -> customLikeCounts[item.id] ?: item.initialLikesCount },
            getItemComments = { item ->
                val defaults = emptyList<PostCommentItem>()
                val mergedUserComments = mergeRemoteAndLocalComments(
                    remote = postComments[item.id].orEmpty(),
                    local = localPostComments[item.id].orEmpty()
                )
                (defaults + mergedUserComments)
                    .distinctBy { it.id }
                    .filterNot { it.id in deletedCommentIds }
            },
            onToggleItemLike = { item ->
                val itemLikedNow = item.id !in likedMediaIds
                val itemCount = customLikeCounts[item.id] ?: item.initialLikesCount
                val newLikes = if (itemLikedNow) itemCount + 1 else (itemCount - 1).coerceAtLeast(0)
                likedMediaIds = if (itemLikedNow) likedMediaIds + item.id else likedMediaIds - item.id
                customLikeCounts = customLikeCounts + (item.id to newLikes)
                val currentItemCommentsCount = mergeRemoteAndLocalComments(
                    remote = postComments[item.id].orEmpty(),
                    local = localPostComments[item.id].orEmpty()
                ).filterNot { it.id in deletedCommentIds }.size
                val postEntity = UpdatePostEntity(
                    id = item.id,
                    authorName = item.authorName,
                    authorHandle = item.authorHandle,
                    authorAvatarResName = item.authorAvatarResName,
                    location = item.locationOrSubtitle.substringBefore(" • ").ifBlank { displayedCountry },
                    timeAgo = item.locationOrSubtitle.substringAfter(" • ", "1d ago"),
                    contentText = when {
                        item.title.isNotBlank() && item.caption.isNotBlank() -> "${item.title.trim().removePrefix("—").removePrefix("-").trim()} — ${item.caption.trim().removePrefix("—").removePrefix("-").trim()}"
                        item.title.isNotBlank() -> item.title.trim().removePrefix("—").removePrefix("-").trim()
                        else -> item.caption.trim().removePrefix("—").removePrefix("-").trim()
                    },
                    imageResName = item.imageUri.ifBlank { drawableResIdToName(item.drawableResId) },
                    likesCount = newLikes,
                    commentsCount = currentItemCommentsCount,
                    isLiked = itemLikedNow
                )
                onToggleLikePost?.invoke(postEntity)
            },
            onAddCommentToItem = { item, commentText ->
                val trimmed = commentText.trim()
                if (trimmed.isNotBlank()) {
                    val existing = localPostComments[item.id].orEmpty()
                    val postEntity = UpdatePostEntity(
                        id = item.id,
                        authorName = item.authorName,
                        authorHandle = item.authorHandle,
                        authorAvatarResName = item.authorAvatarResName,
                        location = item.locationOrSubtitle.substringBefore(" • ").ifBlank { displayedCountry },
                        timeAgo = item.locationOrSubtitle.substringAfter(" • ", "1d ago"),
                        contentText = when {
                            item.title.isNotBlank() && item.caption.isNotBlank() -> "${item.title.trim().removePrefix("—").removePrefix("-").trim()} — ${item.caption.trim().removePrefix("—").removePrefix("-").trim()}"
                            item.title.isNotBlank() -> item.title.trim().removePrefix("—").removePrefix("-").trim()
                            else -> item.caption.trim().removePrefix("—").removePrefix("-").trim()
                        },
                        imageResName = item.imageUri.ifBlank { drawableResIdToName(item.drawableResId) },
                        likesCount = customLikeCounts[item.id] ?: item.initialLikesCount,
                        commentsCount = (postComments[item.id].orEmpty().size + existing.size + 1),
                        isLiked = item.id in likedMediaIds
                    )
                    if (onAddCommentToPost != null) {
                        onAddCommentToPost.invoke(postEntity, trimmed)
                    } else {
                        commentCounter += 1
                        val newComment = PostCommentItem(
                            id = "profile_comment_${System.currentTimeMillis()}_$commentCounter",
                            postId = item.id,
                            authorName = profile.name,
                            authorHandle = profile.handle,
                            authorAvatarResName = profile.effectiveUploadedAvatar(),
                            text = trimmed,
                            timeAgo = "Just now"
                        )
                        localPostComments = localPostComments + (item.id to (existing + newComment))
                    }
                }
            },
            onDeleteCommentFromItem = { item, commentId ->
                deletedCommentIds = deletedCommentIds + commentId
                val existing = localPostComments[item.id].orEmpty()
                localPostComments = localPostComments + (item.id to existing.filterNot { it.id == commentId })
            },
            onOpenMentionedPeep = { peep ->
                activeViewedMediaItem = null
                internalSelectedPeep = peep
                onSelectPeep?.invoke(peep)
            },
            onDeletePostItem = if (!isViewingPeep) {
                { itemToDelete ->
                    deletedProfilePostIds = deletedProfilePostIds + itemToDelete.id
                    onDeletePost?.invoke(itemToDelete.id)
                    activeViewedMediaItem = null
                    onSubScreenFullScreenChanged?.invoke(false)
                }
            } else null,
            onRepostPost = onRepostPost,
            onAddToStoryFromPost = onAddToStoryFromPost,
            onDismiss = {
                activeViewedMediaItem = null
                onSubScreenFullScreenChanged?.invoke(false)
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("profile_screen")
    ) {
        // Top header bar: Add ('+') icon at top left corner ('Create a post', 'Add story') and Settings icon at top right corner for own profile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 0.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isViewingPeep && (onBackFromPeepProfile != null || internalSelectedPeep != null)) {
                    IconButton(
                        onClick = {
                            if (internalSelectedPeep != null) {
                                internalSelectedPeep = null
                            } else {
                                onBackFromPeepProfile?.invoke()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("peep_profile_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    Box {
                        IconButton(
                            onClick = { showProfilePlusMenu = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("profile_add_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Create a post, Add story",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        DropdownMenu(
                            expanded = showProfilePlusMenu,
                            onDismissRequest = { showProfilePlusMenu = false },
                            modifier = Modifier.testTag("profile_plus_dropdown_menu")
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Create a post",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                },
                                onClick = {
                                    showProfilePlusMenu = false
                                    onSubScreenFullScreenChanged?.invoke(true)
                                    if (onOpenCreatePostScreen != null) {
                                        onOpenCreatePostScreen()
                                    } else {
                                        showProfileCreatePostScreen = true
                                    }
                                },
                                modifier = Modifier.testTag("profile_plus_option_create_post")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Add story",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                },
                                onClick = {
                                    showProfilePlusMenu = false
                                    onSubScreenFullScreenChanged?.invoke(true)
                                    if (onOpenCreateStoryScreen != null) {
                                        onOpenCreateStoryScreen()
                                    } else {
                                        showProfileCreateStoryScreen = true
                                    }
                                },
                                modifier = Modifier.testTag("profile_plus_option_add_story")
                            )
                        }
                    }
                }
            }
            if (!isViewingPeep) {
                IconButton(
                    onClick = onOpenSettingsScreen,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("profile_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        SkeletonPullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            testTagPrefix = "profile",
            modifier = Modifier.fillMaxSize(),
            skeletonContent = { ProfileLoadingSkeletonList() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(profileScrollState)
                    .padding(bottom = 96.dp)
                    .testTag("profile_lazy_column"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                run {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 6.dp)
                    ) {
                        // Centered Profile Picture with Deep Purple ring (viewable when tapped with like count & download to gallery)
                        val hasUploadedPic = isUploadedAvatarSource(rawDisplayedAvatar) ||
                            isUploadedAvatarSource(displayedAvatarRes) ||
                            resolveDrawableId(displayedAvatarRes) != null
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .then(
                                    if (hasUploadedPic) Modifier.clickable(onClick = openProfilePictureViewer) else Modifier
                                )
                                .testTag("profile_avatar_box"),
                            contentAlignment = Alignment.Center
                        ) {
                            MegaAvatar(
                                avatarResName = displayedAvatarRes,
                                name = displayedName,
                                size = 76.dp,
                                isOnline = activePeep?.isOnline ?: false,
                                hasStoryRing = true
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = displayedName,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            val isActuallyVerified = if (isViewingPeep) {
                                activePeep?.isVerified == true || 
                                activePeep?.handle?.removePrefix("@")?.equals("kabelo_bw", ignoreCase = true) == true ||
                                activePeep?.name?.contains("Thabo Beats", ignoreCase = true) == true
                            } else {
                                localHasVerifiedBadge || 
                                profile.hasPurchasedVerifiedBadge || 
                                profile.name.contains("Thabo Beats", ignoreCase = true) || 
                                profile.handle.contains("thabo_beats", ignoreCase = true)
                            }
                            if (isActuallyVerified) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .testTag("profile_verified_badge_icon")
                                )
                            }
                        }

                        Text(
                            text = displayedHandle,
                            fontSize = 13.sp,
                            color = if (!isViewingPeep) Color(activeExclusiveTheme.primaryHex) else DeepPurplePrimary,
                            fontWeight = FontWeight.Medium
                        )

                        if (!isViewingPeep && (activeExclusiveTheme != ExclusiveProfileTheme.DEFAULT || localStoryBoosted || localHasVerifiedBadge)) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (activeExclusiveTheme != ExclusiveProfileTheme.DEFAULT) {
                                    Surface(
                                        color = Color(activeExclusiveTheme.primaryHex).copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("profile_active_theme_badge")
                                    ) {
                                        Text(
                                            text = activeExclusiveTheme.badgeLabel,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(activeExclusiveTheme.primaryHex),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (localStoryBoosted) {
                                    Surface(
                                        color = Color(0xFFF59E0B).copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("profile_story_boost_badge")
                                    ) {
                                        Text(
                                            text = "⚡ Story Boosted 24h",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFB45309),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = displayedCountry,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Bio: Only displayed if non-blank (when account is first created, user has no Bio until they add it)
                        if (displayedBio.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = displayedBio,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .testTag("profile_bio_text")
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Interactive Stats Row: Posts | Followers | Following
                        val followersStatValue = when {
                            followersCount != null -> followersCount.toString()
                            activePeep != null -> followersForProfile.size.toString()
                            else -> maxOf(profile.followersCount.toIntOrNull() ?: 0, followersForProfile.size).toString()
                        }
                        val followingStatValue = when {
                            followingCount != null -> followingCount.toString()
                            activePeep != null -> followingForProfile.size.toString()
                            else -> maxOf(profile.followingCount.toIntOrNull() ?: 0, followingForProfile.size).toString()
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp, horizontal = 6.dp)
                            ) {
                                val displayedPostsCount = profilePostsList.size.toString()
                                ProfileStatColumn(
                                    value = displayedPostsCount,
                                    label = "Posts",
                                    isSelected = selectedSection == ProfileTabSection.POSTS,
                                    testTag = "profile_stat_posts",
                                    onClick = { selectedSection = ProfileTabSection.POSTS },
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileStatColumn(
                                    value = followersStatValue,
                                    label = "Followers",
                                    isSelected = selectedSection == ProfileTabSection.FOLLOWERS,
                                    testTag = "profile_stat_followers",
                                    onClick = { selectedSection = ProfileTabSection.FOLLOWERS },
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileStatColumn(
                                    value = followingStatValue,
                                    label = "Following",
                                    isSelected = selectedSection == ProfileTabSection.FOLLOWING,
                                    testTag = "profile_stat_following",
                                    onClick = { selectedSection = ProfileTabSection.FOLLOWING },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (activePeep != null) {
                            val isViewingSelf = remember(activePeep, profile) {
                                val peepH = activePeep.handle.trim().lowercase().removePrefix("@")
                                val userH = profile.handle.trim().lowercase().removePrefix("@")
                                val peepN = activePeep.name.trim().lowercase()
                                val userN = profile.fullName.ifBlank { profile.name }.trim().lowercase()
                                (userH.isNotBlank() && peepH == userH) ||
                                (userN.isNotBlank() && peepN == userN) ||
                                activePeep.id.removePrefix("peep_").equals(userH, ignoreCase = true)
                            }
                            // Peep Profile Action Buttons: Follow/Unfollow button (only for other users) + Message button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isViewingSelf) {
                                    Button(
                                        onClick = {
                                            Log.d("PeepsProfile", "Follow button tapped for: ${activePeep.id}, name: ${activePeep.name}")
                                            onToggleFollowPeep?.invoke(activePeep)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = when {
                                                activePeep.isAdded -> SoftPurpleTint
                                                activePeep.isRequested -> Color.LightGray
                                                else -> DeepPurplePrimary
                                            },
                                            contentColor = when {
                                                activePeep.isAdded -> DeepPurplePrimary
                                                activePeep.isRequested -> Color.DarkGray
                                                else -> Color.White
                                            }
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .testTag("peep_profile_follow_button")
                                    ) {
                                        Text(
                                            text = when {
                                                activePeep.isAdded -> "Unfollow"
                                                activePeep.isRequested -> "Requested"
                                                else -> "Follow"
                                            },
                                            color = when {
                                                activePeep.isAdded -> DeepPurplePrimary
                                                activePeep.isRequested -> Color.DarkGray
                                                else -> Color.White
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Button(
                                    onClick = { onMessagePeep?.invoke(activePeep) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SoftPurpleTint,
                                        contentColor = DeepPurplePrimary
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .testTag("peep_profile_message_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ChatBubbleOutline,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Message",
                                        color = DeepPurplePrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                onClick = { showGroupsInCommonDialog = true },
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("peep_profile_groups_in_common_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.GroupAdd,
                                            contentDescription = "Groups in common",
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "Groups in common",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                            Text(
                                                text = "No groups in common with $displayedName",
                                                fontSize = 11.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else {
                            // Own Profile: Edit Profile Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = onOpenEditProfileScreen,
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .testTag("edit_profile_button")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit Profile", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                                Button(
                                    onClick = { showShareProfileSheet = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary.copy(alpha = 0.15f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .testTag("share_profile_button")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share profile", color = DeepPurplePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                when (selectedSection) {
                    ProfileTabSection.POSTS -> {
                        if (profilePostsList.isEmpty()) {
                            AnimatedLivePostsPlaceholder()
                        } else {
                            // Posts & Media Grid Header (3-column media grid; tapping any tile opens Post Format Style where user can like & comment)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Posts & Media Grid",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.testTag("profile_posts_grid_header")
                                )
                                Text(
                                    text = "Tap any post to like & comment",
                                    fontSize = 11.5.sp,
                                    color = DeepPurplePrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            // 3-Column Posts & Media Grid on Profile screen
                            val chunkedGridRows = profilePostsList.chunked(3)
                            chunkedGridRows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowItems.forEach { postItem ->
                                        val globalIndex = profilePostsList.indexOf(postItem)
                                        val itemLikes = customLikeCounts[postItem.id] ?: postItem.initialLikesCount
                                        val itemLiked = postItem.id in likedMediaIds
                                        val mergedComments = mergeRemoteAndLocalComments(
                                            remote = postComments[postItem.id].orEmpty(),
                                            local = localPostComments[postItem.id].orEmpty()
                                        )
                                        val commentsCount = mergedComments.size

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable {
                                                    activeCommentPostId = postItem.id
                                                }
                                                .testTag("profile_post_item_$globalIndex")
                                        ) {
                                            val firstGridSource = postItem.imageUri.substringBefore(",").trim()
                                            val cleanCustomUri = firstGridSource.removePrefix("drawable://")
                                            val uriDrawableId = resolveDrawableId(cleanCustomUri)
                                            val effectiveDrawableId = uriDrawableId ?: postItem.drawableResId

                                            if (firstGridSource.isNotBlank() && uriDrawableId == null) {
                                                AsyncImage(
                                                    model = Uri.parse(firstGridSource),
                                                    contentDescription = postItem.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else if (effectiveDrawableId != null && effectiveDrawableId != 0) {
                                                Image(
                                                    painter = painterResource(id = effectiveDrawableId),
                                                    contentDescription = postItem.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(DeepPurplePrimary, DeepPurpleSecondary)
                                                            )
                                                        )
                                                        .padding(8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = postItem.caption,
                                                        color = Color.White,
                                                        fontSize = 11.sp,
                                                        maxLines = 4,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }

                                            // Subtle bottom gradient with Like & Comment counts badge
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .align(Alignment.BottomCenter)
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(
                                                                Color.Transparent,
                                                                Color.Black.copy(alpha = 0.68f)
                                                            )
                                                        )
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Favorite,
                                                            contentDescription = null,
                                                            tint = if (itemLiked) Color(0xFFEC4899) else Color.White,
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            text = "$itemLikes",
                                                            color = Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = Icons.Filled.ChatBubbleOutline,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            text = "$commentsCount",
                                                            color = Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    ProfileTabSection.WALLET -> {
                        // MegaCoins and Wallet removed from Profile screen
                    }

                    ProfileTabSection.FOLLOWERS -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isViewingPeep) "Followers of $displayedName" else "Your Followers",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.testTag("profile_followers_header")
                            )
                            Text(
                                text = "see all",
                                fontSize = 12.sp,
                                color = DeepPurplePrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("profile_followers_see_all")
                            )
                        }

                        if (followersForProfile.isEmpty() && (viewedPeep == null || !viewedPeep.isAdded)) {
                            Surface(
                                color = DeepPurplePrimary.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 16.dp)
                                    .testTag("profile_followers_empty_state")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PeopleOutline,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "No Followers yet",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        } else {
                            followersForProfile.forEach { followerPeep ->
                                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                    PeepListItem(
                                        peep = followerPeep,
                                        userProfile = profile,
                                        showFollowButton = true,
                                        onClick = { onSelectPeep?.invoke(followerPeep) },
                                        onToggleAdd = { onToggleFollowPeep?.invoke(followerPeep) },
                                        onMessage = { onMessagePeep?.invoke(followerPeep) }
                                    )
                                }
                            }

                            if (followersForProfile.isNotEmpty()) {
                                // Followers' Posts feed in Updates style (so user can like & comment on Followers' posts directly)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Followers' Posts",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.testTag("profile_followers_posts_header")
                                    )
                                    Text(
                                        text = "Like & comment",
                                        fontSize = 11.5.sp,
                                        color = DeepPurplePrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                followersForProfile.forEach { followerPeep ->
                                    val followerPostItem = remember(followerPeep.id) {
                                        buildProfilePostsList(
                                            ownerId = followerPeep.id,
                                            ownerName = followerPeep.name,
                                            ownerHandle = followerPeep.handle,
                                            ownerAvatar = followerPeep.avatarResName,
                                            ownerCity = followerPeep.city
                                        ).firstOrNull()
                                    }
                                    if (followerPostItem != null) {
                                        val fLikes = customLikeCounts[followerPostItem.id] ?: followerPostItem.initialLikesCount
                                        val fLiked = followerPostItem.id in likedMediaIds
                                        val fComments = mergeRemoteAndLocalComments(
                                            remote = postComments[followerPostItem.id].orEmpty(),
                                            local = localPostComments[followerPostItem.id].orEmpty()
                                        ).filterNot { it.id in deletedCommentIds }
                                        val followerPostEntity = UpdatePostEntity(
                                            id = followerPostItem.id,
                                            authorName = followerPeep.name,
                                            authorHandle = followerPeep.handle,
                                            authorAvatarResName = followerPeep.avatarResName,
                                            location = followerPeep.city,
                                            timeAgo = "3h ago",
                                            contentText = when {
                                                followerPostItem.title.isNotBlank() && followerPostItem.caption.isNotBlank() -> "${followerPostItem.title.trim().removePrefix("—").removePrefix("-").trim()} — ${followerPostItem.caption.trim().removePrefix("—").removePrefix("-").trim()}"
                                                followerPostItem.title.isNotBlank() -> followerPostItem.title.trim().removePrefix("—").removePrefix("-").trim()
                                                else -> followerPostItem.caption.trim().removePrefix("—").removePrefix("-").trim()
                                            },
                                            imageResName = drawableResIdToName(followerPostItem.drawableResId),
                                            likesCount = fLikes,
                                            commentsCount = fComments.size,
                                            isLiked = fLiked
                                        )
                                        MegaPostCard(
                                            post = followerPostEntity,
                                            commentsCountOverride = fComments.size,
                                            onOpenPost = { activeCommentPostId = followerPostEntity.id },
                                            onOpenComments = { activeCommentPostId = followerPostEntity.id },
                                            onOpenAuthorProfile = { onSelectPeep?.invoke(followerPeep) },
                                            onLike = {
                                                val nowLiked = !fLiked
                                                likedMediaIds = if (nowLiked) likedMediaIds + followerPostItem.id else likedMediaIds - followerPostItem.id
                                                customLikeCounts = customLikeCounts + (
                                                    followerPostItem.id to (if (nowLiked) fLikes + 1 else (fLikes - 1).coerceAtLeast(0))
                                                )
                                                onToggleLikePost?.invoke(followerPostEntity)
                                            },
                                            cardTestTag = "follower_post_card_${followerPeep.id}"
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ProfileTabSection.FOLLOWING -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isViewingPeep) "Users $displayedName is Following" else "People You Follow",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.testTag("profile_following_header")
                            )
                            Text(
                                text = "see all",
                                fontSize = 12.sp,
                                color = DeepPurplePrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("profile_following_see_all")
                            )
                        }

                        if (followingForProfile.isEmpty()) {
                            Surface(
                                color = DeepPurplePrimary.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 16.dp)
                                    .testTag("profile_following_empty_state")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PersonAdd,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "No Following peeps yet",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        } else {
                            followingForProfile.forEach { followingPeep ->
                                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                    PeepListItem(
                                        peep = followingPeep,
                                        userProfile = profile,
                                        showFollowButton = true,
                                        onClick = { onSelectPeep?.invoke(followingPeep) },
                                        onToggleAdd = { onToggleFollowPeep?.invoke(followingPeep) },
                                        onMessage = { onMessagePeep?.invoke(followingPeep) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeViewedMediaItem?.let { currentMedia ->
        val isLiked = currentMedia.id in likedMediaIds
        val currentLikesCount = customLikeCounts[currentMedia.id] ?: currentMedia.initialLikesCount
        val mediaList = if (currentMedia.isProfilePicture) listOf(currentMedia) else profilePostsList
        val initialIdx = if (currentMedia.isProfilePicture) 0 else profilePostsList.indexOf(currentMedia).coerceAtLeast(0)
        FullScreenMediaViewerModal(
            item = currentMedia,
            items = mediaList,
            initialIndex = initialIdx,
            isLiked = isLiked,
            likesCount = currentLikesCount,
            onToggleLike = {
                val nowLiked = !isLiked
                likedMediaIds = if (nowLiked) likedMediaIds + currentMedia.id else likedMediaIds - currentMedia.id
                customLikeCounts = customLikeCounts + (
                    currentMedia.id to (if (nowLiked) currentLikesCount + 1 else (currentLikesCount - 1).coerceAtLeast(0))
                )
            },
            isItemLiked = { item -> item.id in likedMediaIds },
            getItemLikesCount = { item -> customLikeCounts[item.id] ?: item.initialLikesCount },
            onToggleItemLike = { item ->
                val itemLikedNow = item.id !in likedMediaIds
                val itemCount = customLikeCounts[item.id] ?: item.initialLikesCount
                likedMediaIds = if (itemLikedNow) likedMediaIds + item.id else likedMediaIds - item.id
                customLikeCounts = customLikeCounts + (
                    item.id to (if (itemLikedNow) itemCount + 1 else (itemCount - 1).coerceAtLeast(0))
                )
            },
            onDismiss = { activeViewedMediaItem = null }
        )
    }

    if (showEditPeepNameDialog && activePeep != null) {
        var tempName by remember { mutableStateOf(displayedName) }
        AlertDialog(
            onDismissRequest = { showEditPeepNameDialog = false },
            title = { Text("Edit Peep Name 💜", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Customize display name for ${activePeep.handle}:", fontSize = 13.sp)
                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        label = { Text("Peep Name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth().testTag("edit_peep_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (tempName.isNotBlank()) {
                            editedPeepNameOverride = tempName.trim()
                        }
                        showEditPeepNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    modifier = Modifier.testTag("edit_peep_name_save_button")
                ) {
                    Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditPeepNameDialog = false }) {
                    Text("Cancel", color = DeepPurplePrimary)
                }
            },
            modifier = Modifier.testTag("edit_peep_name_dialog")
        )
    }

    if (showGroupsInCommonDialog && activePeep != null) {
        val commonGroups = remember(activePeep.id) {
            emptyList<Pair<String, String>>()
        }
        AlertDialog(
            onDismissRequest = { showGroupsInCommonDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Groups in Common", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (commonGroups.isEmpty()) {
                        Text(
                            text = "You and $displayedName have no groups in common yet.",
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text("You and $displayedName are both members of these groups:", fontSize = 13.sp)
                        commonGroups.forEach { (gTitle, gSub) ->
                            Surface(
                                color = SoftPurpleTint,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    MegaAvatar(
                                        avatarResName = "GROUP",
                                        name = gTitle,
                                        size = 38.dp,
                                        isGroup = true
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(text = gTitle, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = DeepPurplePrimary)
                                        Text(text = gSub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showGroupsInCommonDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    modifier = Modifier.testTag("groups_in_common_close_button")
                ) {
                    Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            modifier = Modifier.testTag("groups_in_common_dialog")
        )
    }

    if (showSharePeepFullScreen && activePeep != null) {
        val allTargetPeeps = remember(allPeeps) {
            allPeeps.ifEmpty {
                listOf(
                    PeepEntity("p1", "Lesego Mpho", "@lesego_art", "Gaborone", "Artist", "img_avatar_lesego_1790436047817", true, true, 12, false, "chat_lesego"),
                    PeepEntity("p2", "Thabo Beats", "@thabo_beats", "Gaborone", "Producer", "img_avatar_thabo_1790436058384", true, true, 52, false, "chat_thabo")
                )
            }
        }
        var shareSearchQuery by remember { mutableStateOf("") }
        val sharedPeepIds = remember { mutableStateListOf<String>() }

        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .testTag("share_peep_fullscreen_modal")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    IconButton(onClick = { showSharePeepFullScreen = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close", tint = DeepPurplePrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Share Peep Profile", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(text = "Share $displayedName (${activePeep.handle}) with friends", fontSize = 12.sp, color = DeepPurplePrimary)
                    }
                }

                OutlinedTextField(
                    value = shareSearchQuery,
                    onValueChange = { shareSearchQuery = it },
                    placeholder = { Text("Search peeps to send profile to...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = DeepPurplePrimary) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )

                val filteredTargets = remember(allTargetPeeps, shareSearchQuery) {
                    if (shareSearchQuery.isBlank()) allTargetPeeps
                    else allTargetPeeps.filter { it.name.contains(shareSearchQuery, ignoreCase = true) || it.handle.contains(shareSearchQuery, ignoreCase = true) }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredTargets, key = { it.id }) { target ->
                        val isSent = target.id in sharedPeepIds
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                MegaAvatar(avatarResName = target.avatarResName, name = target.name, size = 44.dp, isOnline = target.isOnline)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = target.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(text = target.handle, fontSize = 12.sp, color = DeepPurplePrimary)
                                }
                                Button(
                                    onClick = {
                                        if (!isSent) sharedPeepIds.add(target.id)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSent) SoftPurpleTint else DeepPurplePrimary,
                                        contentColor = if (isSent) DeepPurplePrimary else Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(if (isSent) "Sent ✓" else "Send", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(profile.name) }
        var handle by remember { mutableStateOf(profile.handle) }
        var city by remember { mutableStateOf(profile.city) }
        var bio by remember { mutableStateOf(profile.bio) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile 💜", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        label = { Text("Full Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        label = { Text("Username Handle") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        label = { Text("City") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        label = { Text("Bio") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(name, handle, city, bio)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                ) {
                    Text("Save Changes", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showShareProfileSheet) {
        ModalBottomSheet(
            onDismissRequest = { showShareProfileSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("share_profile_bottom_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                var selectedStyle by remember { mutableStateOf(QrCardStyle.SUNSET) }
                val cleanHandle = profile.handle.removePrefix("@").ifBlank { "user" }.lowercase()
                val profileLink = "https://megachat.app/@$cleanHandle"
                val context = LocalContext.current

                InstagramStyleProfileQrCard(
                    profile = profile,
                    displayedName = displayedName,
                    profileLink = profileLink,
                    style = selectedStyle,
                    onStyleSelected = { selectedStyle = it }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            val clip = android.content.ClipData.newPlainText("MegaChat Profile Link", profileLink)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Profile link copied! 📋", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("copy_profile_link_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy", color = DeepPurplePrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }

                    Button(
                        onClick = {
                            val shareIntent = android.content.Intent().apply {
                                action = android.content.Intent.ACTION_SEND
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_TEXT, "Scan my QR or view my profile on MegaChat Go: $profileLink")
                            }
                            context.startActivity(android.content.Intent.createChooser(shareIntent, "Share profile via"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = selectedStyle.primaryColor),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("share_profile_external_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }

                    Button(
                        onClick = {
                            showShareProfileSheet = false
                            showCameraScannerDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(44.dp)
                            .testTag("scan_qr_camera_button")
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan QR", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (showCameraScannerDialog) {
        val context = LocalContext.current
        ProfileQrCameraScannerDialog(
            availablePeeps = allPeeps,
            onDismiss = { showCameraScannerDialog = false },
            onScannedUser = { scannedUserRaw ->
                showCameraScannerDialog = false
                val targetClean = scannedUserRaw.removePrefix("@").lowercase().trim()
                val matched = allPeeps.firstOrNull {
                    it.handle.removePrefix("@").equals(targetClean, ignoreCase = true) ||
                        it.name.equals(targetClean, ignoreCase = true) ||
                        it.id.equals(targetClean, ignoreCase = true)
                } ?: PeepEntity(
                    id = "scanned_${System.currentTimeMillis()}",
                    name = targetClean.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString() },
                    handle = "@$targetClean",
                    city = "Botswana",
                    roleBio = "MegaChat Go user • Connected via QR Code ⚡",
                    avatarResName = "img_avatar_thabo_1790436058384",
                    isOnline = false,
                    hasStory = false,
                    mutualCount = 1,
                    isAdded = true,
                    linkedChatId = "chat_scanned_$targetClean",
                    isVerified = true
                )
                internalSelectedPeep = matched
                onSelectPeep?.invoke(matched)
                Toast.makeText(context, "Scanned @$targetClean's profile! ⚡", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

enum class QrCardStyle(
    val label: String,
    val gradientColors: List<Color>,
    val primaryColor: Color,
    val badgeEmoji: String
) {
    SUNSET(
        label = "Sunset",
        gradientColors = listOf(
            Color(0xFF833AB4),
            Color(0xFFC13584),
            Color(0xFFE1306C),
            Color(0xFFFD1D1D),
            Color(0xFFF77737)
        ),
        primaryColor = Color(0xFFC13584),
        badgeEmoji = "🌅"
    ),
    AZURE(
        label = "Azure",
        gradientColors = listOf(
            Color(0xFF0085FF),
            Color(0xFF1185FE),
            Color(0xFF1D4ED8),
            Color(0xFF0B192C)
        ),
        primaryColor = Color(0xFF0085FF),
        badgeEmoji = "🌊"
    ),
    ROYAL(
        label = "Purple",
        gradientColors = listOf(
            Color(0xFF38007F),
            Color(0xFF4B0082),
            Color(0xFF6D28D9),
            Color(0xFF9333EA)
        ),
        primaryColor = Color(0xFF4B0082),
        badgeEmoji = "💜"
    )
}

@Composable
private fun ProfileStatColumn(
    value: String,
    label: String,
    isSelected: Boolean = false,
    testTag: String = "",
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) SoftPurpleTint else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 8.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = DeepPurplePrimary
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) DeepPurplePrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (isSelected) DeepPurplePrimary else Color.Transparent)
        )
    }
}

@Composable
fun InstagramStyleProfileQrCard(
    profile: UserProfileState,
    displayedName: String,
    profileLink: String = "https://megachat.app/@${profile.handle.removePrefix("@").ifBlank { "user" }}",
    style: QrCardStyle = QrCardStyle.SUNSET,
    onStyleSelected: (QrCardStyle) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cleanHandle = "@" + profile.handle.removePrefix("@").ifBlank { "user" }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        // Pure theme switch chips: Sunset, Azure, Purple
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            QrCardStyle.entries.forEach { s ->
                val isSelected = s == style
                Surface(
                    onClick = { onStyleSelected(s) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) s.primaryColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, if (isSelected) Color.White.copy(alpha = 0.5f) else Color.Transparent),
                    modifier = Modifier.height(30.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(text = s.badgeEmoji, fontSize = 11.5.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = s.label,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // The card with gradient background and smooth rounded aesthetic
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(brush = Brush.linearGradient(colors = style.gradientColors))
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .testTag("instagram_style_qr_card_container"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("instagram_style_qr_inner_card")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 12.dp)
                ) {
                    // Header label - purely branded without external platform names
                    Text(
                        text = "MEGACHAT GO",
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp,
                        letterSpacing = 2.sp,
                        color = style.primaryColor
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Genuine Scannable QR Code Canvas with central avatar cutout
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(152.dp)
                    ) {
                        GenuineProfileQrCanvas(
                            qrContent = profileLink,
                            dotColor = style.primaryColor,
                            modifier = Modifier
                                .size(144.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .testTag("profile_genuine_qr_canvas")
                        )

                        // Center Profile Picture with gradient border ring
                        Surface(
                            color = Color.White,
                            shape = CircleShape,
                            shadowElevation = 5.dp,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(
                                        border = BorderStroke(
                                            width = 2.dp,
                                            brush = Brush.linearGradient(colors = style.gradientColors)
                                        ),
                                        shape = CircleShape
                                    )
                                    .padding(2.dp)
                            ) {
                                MegaAvatar(
                                    avatarResName = profile.effectiveUploadedAvatar(),
                                    name = displayedName,
                                    size = 38.dp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // User name & Verified badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = displayedName,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = Color(0xFF1E1B4B)
                        )
                        if (profile.isVerified || profile.hasPurchasedVerifiedBadge) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Verified",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Pill Handle container
                    Surface(
                        color = style.primaryColor.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = cleanHandle,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = style.primaryColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Scan with camera or in-app scanner ⚡",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

/**
 * Full-screen Post Format Style view opened when tapping any tile in the Profile screen's
 * Posts & Media Grid. Displays the post in MegaChat Go Post Format style where the user can
 * Like, Comment, view existing comments, step through posts, and save media to gallery.
 */
@Composable
private fun ProfilePostFormatStyleModal(
    items: List<ViewableMediaItem>,
    initialIndex: Int,
    peeps: List<PeepEntity> = emptyList(),
    userProfile: UserProfileState,
    displayedCountry: String,
    isItemLiked: (ViewableMediaItem) -> Boolean,
    getItemLikesCount: (ViewableMediaItem) -> Int,
    getItemComments: (ViewableMediaItem) -> List<PostCommentItem>,
    onToggleItemLike: (ViewableMediaItem) -> Unit,
    onAddCommentToItem: (ViewableMediaItem, String) -> Unit,
    onDeleteCommentFromItem: (ViewableMediaItem, String) -> Unit = { _, _ -> },
    onOpenMentionedPeep: (PeepEntity) -> Unit = {},
    onDeletePostItem: ((ViewableMediaItem) -> Unit)? = null,
    onRepostPost: ((UpdatePostEntity) -> Unit)? = null,
    onAddToStoryFromPost: ((UpdatePostEntity) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val safeItems = if (items.isNotEmpty()) items else return
    var currentIndex by remember(safeItems, initialIndex) {
        mutableIntStateOf(initialIndex.coerceIn(0, safeItems.lastIndex))
    }
    val currentItem = safeItems[currentIndex.coerceIn(0, safeItems.lastIndex)]
    val isLiked = isItemLiked(currentItem)
    val likesCount = getItemLikesCount(currentItem)
    val comments = getItemComments(currentItem)
    var showDeletePostConfirmDialog by remember(currentItem.id) { mutableStateOf(false) }
    var commentFieldValue by remember(currentItem.id) { mutableStateOf(TextFieldValue("")) }
    var mentionSearchQuery by remember(currentItem.id) { mutableStateOf("") }
    var isCaptionExpanded by remember(currentItem.id) { mutableStateOf(false) }
    var savedStatusBanner by remember(currentItem.id) { mutableStateOf<String?>(null) }
    var showFullScreenPostPhoto by remember(currentItem.id) { mutableStateOf(false) }
    var fullScreenInitialPhotoIndex by remember(currentItem.id) { mutableIntStateOf(0) }
    var likedCommentIds by remember(currentItem.id) { mutableStateOf(setOf<String>()) }
    var editedCommentTexts by remember(currentItem.id) { mutableStateOf(mapOf<String, String>()) }
    var editingComment by remember(currentItem.id) { mutableStateOf<PostCommentItem?>(null) }
    var editDraftText by remember(currentItem.id) { mutableStateOf("") }
    var deletingComment by remember(currentItem.id) { mutableStateOf<PostCommentItem?>(null) }
    val commentInputFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val clipboardManager = LocalClipboardManager.current
    val modalListState = androidx.compose.foundation.lazy.rememberLazyListState()

    val isDark = userProfile.isDarkMode || MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryTextColor = if (isDark) Color.White else Color(0xFF111827)
    val secondaryTextColor = if (isDark) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    val mentionSourcePeeps = remember(peeps) {
        if (peeps.isNotEmpty()) {
            peeps
        } else {
            listOf(
                PeepEntity(
                    id = "peep_1",
                    name = "Lesego Mpho",
                    handle = "@lesego_art",
                    city = "Maun 🇧🇼",
                    roleBio = "Visual Storyteller & Okavango Photographer 📸",
                    avatarResName = "img_avatar_lesego_1790436047817",
                    isOnline = false,
                    hasStory = true,
                    mutualCount = 34,
                    isAdded = true,
                    linkedChatId = "chat_lesego"
                ),
                PeepEntity(
                    id = "peep_2",
                    name = "Thabo Beats",
                    handle = "@thabo_beats",
                    city = "Gaborone 🇧🇼",
                    roleBio = "Amapiano Producer & Sound Engineer 🎹🔥",
                    avatarResName = "img_avatar_thabo_1790436058384",
                    isOnline = false,
                    hasStory = true,
                    mutualCount = 52,
                    isAdded = true,
                    linkedChatId = "chat_thabo"
                ),
                PeepEntity(
                    id = "peep_3",
                    name = "Amantle Seretse",
                    handle = "@amantle_bw",
                    city = "Gaborone 🇧🇼",
                    roleBio = "FinTech Product Lead • Marathon Runner 🏃🏾‍♀️",
                    avatarResName = "AM",
                    isOnline = false,
                    hasStory = true,
                    mutualCount = 19,
                    isAdded = true,
                    linkedChatId = "chat_amantle"
                )
            )
        }
    }
    val activeMentionTokenInfo = remember(commentFieldValue.text, commentFieldValue.selection) {
        val text = commentFieldValue.text
        val cursor = commentFieldValue.selection.end.coerceIn(0, text.length)
        val beforeCursor = text.substring(0, cursor)
        val lastAtIndex = beforeCursor.lastIndexOf('@')
        if (lastAtIndex >= 0) {
            val validStart = lastAtIndex == 0 || beforeCursor[lastAtIndex - 1].isWhitespace()
            val queryAfterAt = beforeCursor.substring(lastAtIndex + 1)
            if (validStart && !queryAfterAt.contains(' ') && !queryAfterAt.contains('\n')) {
                Triple(lastAtIndex, cursor, queryAfterAt)
            } else {
                null
            }
        } else {
            null
        }
    }
    val mentionPeepCandidates = remember(activeMentionTokenInfo, mentionSourcePeeps, mentionSearchQuery) {
        val info = activeMentionTokenInfo ?: return@remember emptyList()
        val query = if (mentionSearchQuery.isNotBlank()) {
            mentionSearchQuery.trim().lowercase()
        } else {
            info.third.trim().lowercase()
        }
        val filtered = if (query.isEmpty()) {
            mentionSourcePeeps
        } else {
            mentionSourcePeeps.filter {
                it.name.lowercase().contains(query) ||
                    it.handle.removePrefix("@").lowercase().contains(query)
            }
        }
        filtered.take(8)
    }
    val showHighlightOption = remember(activeMentionTokenInfo, mentionSearchQuery) {
        val info = activeMentionTokenInfo ?: return@remember false
        val q = if (mentionSearchQuery.isNotBlank()) {
            mentionSearchQuery.trim().lowercase()
        } else {
            info.third.trim().lowercase()
        }
        q.isEmpty() || "highlight".startsWith(q) || "highlights".startsWith(q)
    }

    val currentItemImages = remember(currentItem.imageUri) {
        parsePostImageList(currentItem.imageUri)
    }

    if (showFullScreenPostPhoto) {
        if (currentItemImages.size > 1) {
            FullScreenPostImagesDialog(
                postId = currentItem.id,
                contentText = when {
                    currentItem.title.isNotBlank() && currentItem.caption.isNotBlank() -> "${currentItem.title.trim().removePrefix("—").removePrefix("-").trim()} — ${currentItem.caption.trim().removePrefix("—").removePrefix("-").trim()}"
                    currentItem.title.isNotBlank() -> currentItem.title.trim().removePrefix("—").removePrefix("-").trim()
                    else -> currentItem.caption.trim().removePrefix("—").removePrefix("-").trim()
                },
                imageResName = currentItem.imageUri,
                initialPage = fullScreenInitialPhotoIndex,
                onDismiss = { showFullScreenPostPhoto = false }
            )
        } else {
            FullScreenMediaViewerModal(
                item = currentItem,
                items = listOf(currentItem),
                initialIndex = 0,
                isLiked = isLiked,
                likesCount = likesCount,
                onToggleLike = { onToggleItemLike(currentItem) },
                isItemLiked = { item -> isItemLiked(item) },
                getItemLikesCount = { item -> getItemLikesCount(item) },
                onToggleItemLike = { item -> onToggleItemLike(item) },
                onDismiss = { showFullScreenPostPhoto = false }
            )
        }
    }

    if (showDeletePostConfirmDialog && onDeletePostItem != null) {
        AlertDialog(
            onDismissRequest = { showDeletePostConfirmDialog = false },
            modifier = Modifier.testTag("profile_post_delete_confirm_dialog"),
            title = {
                Text(
                    text = "Delete Post?",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete this post? It will be permanently removed from your profile.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeletePostConfirmDialog = false
                        onDeletePostItem(currentItem)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.testTag("profile_post_delete_confirm_yes_button")
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeletePostConfirmDialog = false },
                    modifier = Modifier.testTag("profile_post_delete_confirm_cancel_button")
                ) {
                    Text("Cancel", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    // Comment Delete Confirmation Dialog ("Even when user deletes a comment it has to ask him first that is he sure he wants to delete it")
    deletingComment?.let { commentToDelete ->
        AlertDialog(
            onDismissRequest = { deletingComment = null },
            modifier = Modifier.testTag("comment_delete_confirm_dialog_${commentToDelete.id}"),
            title = {
                Text(
                    text = "Delete Comment?",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete this comment? This action cannot be undone.",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCommentFromItem(currentItem, commentToDelete.id)
                        if (editingComment?.id == commentToDelete.id) {
                            editingComment = null
                        }
                        deletingComment = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.testTag("comment_delete_confirm_yes_${commentToDelete.id}")
                ) {
                    Text("Yes, Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingComment = null },
                    modifier = Modifier.testTag("comment_delete_confirm_no_${commentToDelete.id}")
                ) {
                    Text("Cancel", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    editingComment?.let { targetComment ->
        AlertDialog(
            onDismissRequest = { editingComment = null },
            title = {
                Text(
                    text = "Edit or Delete Comment",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editDraftText,
                        onValueChange = { editDraftText = it },
                        label = { Text("Your comment") },
                        singleLine = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comment_edit_input")
                    )
                    TextButton(
                        onClick = {
                            val toDelete = targetComment
                            editingComment = null
                            deletingComment = toDelete
                        },
                        modifier = Modifier.testTag("comment_delete_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete Comment",
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Delete Comment",
                            color = Color(0xFFEF4444),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = editDraftText.trim()
                        if (trimmed.isNotBlank()) {
                            editedCommentTexts = editedCommentTexts + (targetComment.id to trimmed)
                        }
                        editingComment = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    modifier = Modifier.testTag("comment_save_edit_button")
                ) {
                    Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingComment = null }) {
                    Text("Cancel", color = DeepPurplePrimary)
                }
            }
        )
    }

    var previousModalCommentsCount by remember(currentItem.id) { mutableIntStateOf(comments.size) }
    androidx.compose.runtime.LaunchedEffect(currentItem.id) {
        modalListState.requestScrollToItem(0)
    }
    androidx.compose.runtime.LaunchedEffect(comments.size) {
        if (comments.size > previousModalCommentsCount && comments.isNotEmpty()) {
            val targetIdx = (modalListState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            modalListState.scrollToItem(targetIdx)
        }
        previousModalCommentsCount = comments.size
    }

    val formattedHandle = remember(currentItem.authorHandle) {
        if (currentItem.authorHandle.startsWith("@")) currentItem.authorHandle else "@${currentItem.authorHandle}"
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isKeyboardOpen = imeBottomPx > 0
    var isCommentInputFocused by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(isKeyboardOpen, isCommentInputFocused, commentFieldValue.text) {
        if ((isKeyboardOpen || (isCommentInputFocused && commentFieldValue.text.isNotEmpty())) && comments.isNotEmpty()) {
            val targetIdx = (modalListState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            modalListState.scrollToItem(targetIdx)
        }
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .testTag("post_media_viewer_modal")
        ) {
            // Top Header Bar: Back/Close + Post Format Title & Counter ("1 / 18") + Next/Prev & Save
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .testTag("profile_post_format_screen"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("viewer_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Profile Grid",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "Post",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${currentItem.authorName} • ${formattedHandle}",
                                fontSize = 11.sp,
                                lineHeight = 12.sp,
                                color = DeepPurplePrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (safeItems.size > 1) {
                            IconButton(
                                onClick = {
                                    currentIndex = if (currentIndex > 0) currentIndex - 1 else safeItems.lastIndex
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("viewer_prev_post_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Previous Post",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Surface(
                                color = SoftPurpleTint,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${currentIndex + 1} / ${safeItems.size}",
                                    color = DeepPurplePrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    currentIndex = if (currentIndex < safeItems.lastIndex) currentIndex + 1 else 0
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("viewer_next_post_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Next Post",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val ok = saveMediaToGallery(
                                    context = context,
                                    title = currentItem.title,
                                    drawableResId = currentItem.drawableResId,
                                    imageUri = currentItem.imageUri,
                                    avatarResName = currentItem.authorAvatarResName,
                                    authorName = currentItem.authorName,
                                    isProfilePicture = currentItem.isProfilePicture
                                )
                                savedStatusBanner = if (ok) {
                                    "Saved \"${currentItem.title}\" to phone gallery"
                                } else {
                                    "Saved copy of \"${currentItem.title}\" to device storage"
                                }
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("viewer_download_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FileDownload,
                                contentDescription = "Save to gallery",
                                tint = DeepPurplePrimary
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            if (savedStatusBanner != null) {
                Surface(
                    color = Color(0xFF10B981).copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("viewer_saved_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = savedStatusBanner ?: "",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // Scrollable Post Format Content + Comments List
            LazyColumn(
                state = modalListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("post_detail_screen"),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                item(key = "post_format_card_${currentItem.id}") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = 1.dp,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            // Author Header Row (same format as Updates screen MegaPostCard)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MegaAvatar(
                                    avatarResName = currentItem.authorAvatarResName,
                                    name = currentItem.authorName,
                                    size = 36.dp,
                                    isOnline = false
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = currentItem.authorName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.testTag("post_detail_author_name")
                                        )
                                    }
                                    Text(
                                        text = "${formattedHandle} • ${currentItem.locationOrSubtitle.ifBlank { displayedCountry }}",
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                var showFormatMoreMenu by remember { mutableStateOf(false) }
                                Box {
                                    IconButton(
                                        onClick = { showFormatMoreMenu = true },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("profile_post_more_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MoreVert,
                                            contentDescription = "More post options",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showFormatMoreMenu,
                                        onDismissRequest = { showFormatMoreMenu = false },
                                        modifier = Modifier.testTag("profile_post_menu_dropdown")
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Repeat,
                                                        contentDescription = null,
                                                        tint = DeepPurplePrimary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text("Re-post", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            },
                                            onClick = {
                                                showFormatMoreMenu = false
                                                val postEntity = UpdatePostEntity(
                                                    id = currentItem.id,
                                                    authorName = currentItem.authorName,
                                                    authorHandle = currentItem.authorHandle,
                                                    authorAvatarResName = currentItem.authorAvatarResName,
                                                    location = currentItem.locationOrSubtitle.substringBefore(" •").ifBlank { displayedCountry },
                                                    timeAgo = "Just now",
                                                    contentText = currentItem.caption,
                                                    imageResName = currentItem.imageUri.ifBlank { drawableResIdToName(currentItem.drawableResId) },
                                                    isVerified = peeps.find { it.handle.equals(currentItem.authorHandle, ignoreCase = true) }?.isVerified == true
                                                )
                                                onRepostPost?.invoke(postEntity)
                                                savedStatusBanner = "Re-posted to your feed! 🔁💜"
                                            },
                                            modifier = Modifier.testTag("profile_post_menu_repost")
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Filled.AutoAwesomeMotion,
                                                        contentDescription = null,
                                                        tint = DeepPurplePrimary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text("Add to story", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            },
                                            onClick = {
                                                showFormatMoreMenu = false
                                                val postEntity = UpdatePostEntity(
                                                    id = currentItem.id,
                                                    authorName = currentItem.authorName,
                                                    authorHandle = currentItem.authorHandle,
                                                    authorAvatarResName = currentItem.authorAvatarResName,
                                                    location = currentItem.locationOrSubtitle.substringBefore(" •").ifBlank { displayedCountry },
                                                    timeAgo = "Just now",
                                                    contentText = currentItem.caption,
                                                    imageResName = currentItem.imageUri.ifBlank { drawableResIdToName(currentItem.drawableResId) },
                                                    isVerified = peeps.find { it.handle.equals(currentItem.authorHandle, ignoreCase = true) }?.isVerified == true
                                                )
                                                onAddToStoryFromPost?.invoke(postEntity)
                                                savedStatusBanner = "Added post to your story 📸"
                                            },
                                            modifier = Modifier.testTag("profile_post_menu_add_to_story")
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Filled.ContentCopy,
                                                        contentDescription = null,
                                                        tint = DeepPurplePrimary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text("Copy text", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            },
                                            onClick = {
                                                showFormatMoreMenu = false
                                                val textToCopy = currentItem.caption.ifBlank { currentItem.title }
                                                runCatching { clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(textToCopy)) }
                                                copyPostTextToClipboard(context, textToCopy)
                                                savedStatusBanner = "Copied post text to clipboard"
                                            },
                                            modifier = Modifier.testTag("profile_post_menu_copy_text")
                                        )
                                        if (onDeletePostItem != null) {
                                            DropdownMenuItem(
                                                text = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = Icons.Filled.DeleteOutline,
                                                            contentDescription = null,
                                                            tint = Color(0xFFEF4444),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = "Delete post",
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFFEF4444)
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    showFormatMoreMenu = false
                                                    showDeletePostConfirmDialog = true
                                                },
                                                modifier = Modifier.testTag("profile_post_menu_delete_post")
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Post Caption / Title in Post Format Style with deep purple hashtag & mention highlights + see more / see less (ONLY for posts > 4 lines)
                            val isGenericCaption = currentItem.title.endsWith("'s Post", ignoreCase = true) ||
                                currentItem.title.endsWith("'s post", ignoreCase = true) ||
                                currentItem.title.contains("Tebogo Seroke's post", ignoreCase = true)
                            val cleanTitle = (if (isGenericCaption) "" else currentItem.title).trim().removePrefix("—").removePrefix("-").trim()
                            val cleanCap = currentItem.caption.trim().removePrefix("—").removePrefix("-").trim()
                            val captionText = when {
                                cleanCap.isNotBlank() && cleanTitle.isNotBlank() -> "$cleanTitle — $cleanCap"
                                cleanCap.isNotBlank() -> cleanCap
                                else -> cleanTitle
                            }
                            if (captionText.isNotBlank()) {
                                val isLongCaption = captionText.length > 150 || isPostMoreThanFourLines(captionText)
                                if (isCaptionExpanded && isLongCaption) {
                                    Text(
                                        text = "see less",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepPurplePrimary,
                                        modifier = Modifier
                                            .padding(bottom = 4.dp)
                                            .clickable { isCaptionExpanded = false }
                                            .testTag("post_detail_see_less")
                                    )
                                }
                                val annotatedCaption = remember(captionText, primaryTextColor) {
                                    buildHighlightedPostText(
                                        text = captionText,
                                        baseColor = primaryTextColor,
                                        highlightColor = DeepPurplePrimary
                                    )
                                }
                                androidx.compose.foundation.text.ClickableText(
                                    text = annotatedCaption,
                                    maxLines = if (isCaptionExpanded) Int.MAX_VALUE else 3,
                                    overflow = if (isCaptionExpanded) androidx.compose.ui.text.style.TextOverflow.Clip else androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp,
                                        color = primaryTextColor
                                    ),
                                    modifier = Modifier.testTag("profile_post_format_caption"),
                                    onClick = { offset ->
                                        val hitToken = annotatedCaption.getStringAnnotations(
                                            tag = "MENTION",
                                            start = (offset - 2).coerceAtLeast(0),
                                            end = (offset + 2).coerceAtMost(annotatedCaption.length)
                                        ).firstOrNull()?.item
                                            ?: annotatedCaption.getStringAnnotations(
                                                tag = "MENTION_HANDLE",
                                                start = (offset - 2).coerceAtLeast(0),
                                                end = (offset + 2).coerceAtMost(annotatedCaption.length)
                                            ).firstOrNull()?.item
                                            ?: extractMentionedHandlesFromText(captionText).firstOrNull()
                                        if (hitToken != null) {
                                            val cleanTarget = hitToken.removePrefix("@").lowercase()
                                            val matchedPeep = mentionSourcePeeps.firstOrNull {
                                                it.handle.removePrefix("@").lowercase() == cleanTarget ||
                                                    it.name.lowercase().replace(" ", "_") == cleanTarget ||
                                                    it.name.lowercase().contains(cleanTarget)
                                            }
                                            if (matchedPeep != null) {
                                                onOpenMentionedPeep(matchedPeep)
                                            }
                                        }
                                    }
                                )
                                if (!isCaptionExpanded && isLongCaption) {
                                    Text(
                                        text = "...more",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepPurplePrimary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .clickable { isCaptionExpanded = true }
                                            .testTag("post_detail_see_more")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Clean & Visible Post Image in the exact same format as Updates screen (MegaPostCard)
                            if (currentItemImages.size > 1) {
                                val itemPagerState = androidx.compose.foundation.pager.rememberPagerState(
                                    pageCount = { currentItemImages.size }
                                )
                                val hasAnyCustomUpload = currentItemImages.any {
                                    val clean = it.removePrefix("drawable://")
                                    isCustomImageUri(clean) && resolveDrawableId(clean) == null
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (hasAnyCustomUpload) Modifier.aspectRatio(1f)
                                                else Modifier.height(180.dp)
                                            )
                                            .clip(RoundedCornerShape(14.dp))
                                            .testTag("profile_post_format_photo")
                                    ) {
                                        androidx.compose.foundation.pager.HorizontalPager(
                                            state = itemPagerState,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .testTag("profile_post_format_carousel_pager")
                                        ) { page ->
                                            val pageSource = currentItemImages[page].removePrefix("drawable://")
                                            val pageDrawable = resolveDrawableId(pageSource)
                                            val pageIsCustom = isCustomImageUri(pageSource)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clickable {
                                                        fullScreenInitialPhotoIndex = page
                                                        showFullScreenPostPhoto = true
                                                    }
                                            ) {
                                                if (pageIsCustom) {
                                                    AsyncImage(
                                                        model = Uri.parse(pageSource),
                                                        contentDescription = currentItem.title,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else if (pageDrawable != null) {
                                                    Image(
                                                        painter = painterResource(id = pageDrawable),
                                                        contentDescription = currentItem.title,
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                        }
                                        // Instagram-style top-right photo counter pill (same as Updates screen)
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.68f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = "${itemPagerState.currentPage + 1}/${currentItemImages.size}",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Instagram-style dot indicators below the multi-photo post (same as Updates screen)
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        currentItemImages.indices.forEach { idx ->
                                            val isCurrent = itemPagerState.currentPage == idx
                                            Box(
                                                modifier = Modifier
                                                    .size(if (isCurrent) 7.dp else 5.5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isCurrent) DeepPurplePrimary
                                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                                    )
                                            )
                                        }
                                    }
                                }
                            } else {
                                val firstSource = currentItem.imageUri.substringBefore(",").trim()
                                val cleanCustomUri = firstSource.removePrefix("drawable://")
                                val uriDrawableId = resolveDrawableId(cleanCustomUri)
                                val effectiveDrawableId = uriDrawableId ?: currentItem.drawableResId
                                val isCustomUpload = firstSource.isNotBlank() && uriDrawableId == null
                                if (isCustomUpload) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(220.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                fullScreenInitialPhotoIndex = 0
                                                showFullScreenPostPhoto = true
                                            }
                                            .testTag("profile_post_format_photo"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = Uri.parse(firstSource),
                                            contentDescription = currentItem.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                } else if (effectiveDrawableId != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(220.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                fullScreenInitialPhotoIndex = 0
                                                showFullScreenPostPhoto = true
                                            }
                                            .testTag("profile_post_format_photo"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = effectiveDrawableId),
                                            contentDescription = currentItem.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Like & Comment Action Bar in Post Format Style
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    color = if (isLiked) SoftPurpleTint else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { onToggleItemLike(currentItem) }
                                        .testTag("viewer_like_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clickable { onToggleItemLike(currentItem) }
                                                .testTag("post_detail_like_button")
                                        ) {
                                            Icon(
                                                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                                contentDescription = "Like Post",
                                                tint = if (isLiked) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = "$likesCount Likes",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isLiked) DeepPurplePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .clickable { onToggleItemLike(currentItem) }
                                                .testTag("post_detail_likes_count_text")
                                        )
                                    }
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.testTag("post_detail_comment_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ChatBubbleOutline,
                                            contentDescription = "Comments",
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${comments.size} Comments",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DeepPurplePrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Comments Section Header
                item(key = "post_format_comments_header") {
                    Text(
                        text = "Comments (${comments.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                    )
                }

                // Comments List
                items(
                    items = comments,
                    key = { it.id }
                ) { comment ->
                    val normalizedOwnHandle = if (userProfile.handle.startsWith("@")) userProfile.handle else "@${userProfile.handle}"
                    val normalizedCommentHandle = if (comment.authorHandle.startsWith("@")) comment.authorHandle else "@${comment.authorHandle}"
                    val isOwnComment = comment.authorName.equals(userProfile.name, ignoreCase = true) ||
                        normalizedCommentHandle.equals(normalizedOwnHandle, ignoreCase = true)
                    val isCommentLiked = comment.id in likedCommentIds
                    val commentLikesTotal = (if (isCommentLiked) 1 else 0)
                    val displayedCommentText = editedCommentTexts[comment.id] ?: comment.text

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                            .semantics {
                                if (isOwnComment) {
                                    onLongClick(label = "Edit or delete comment") {
                                        editDraftText = displayedCommentText
                                        editingComment = comment
                                        true
                                    }
                                }
                            }
                            .pointerInput(comment.id, isOwnComment, displayedCommentText, isCommentLiked) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (!isOwnComment) {
                                            likedCommentIds = if (comment.id in likedCommentIds) {
                                                likedCommentIds - comment.id
                                            } else {
                                                likedCommentIds + comment.id
                                            }
                                        }
                                    },
                                    onLongPress = {
                                        if (isOwnComment) {
                                            editDraftText = displayedCommentText
                                            editingComment = comment
                                        }
                                    }
                                )
                            }
                            .testTag("post_comment_item_${comment.id}"),
                        verticalAlignment = Alignment.Top
                    ) {
                        MegaAvatar(
                            avatarResName = comment.authorAvatarResName,
                            name = comment.authorName,
                            size = 34.dp,
                            isOnline = false
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = comment.authorName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = primaryTextColor
                                    )
                                    if (comment.isVerified) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified",
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${comment.authorHandle} • ${comment.timeAgo}",
                                        fontSize = 11.sp,
                                        color = secondaryTextColor
                                    )
                                }

                                if (isOwnComment) {
                                    IconButton(
                                        onClick = { deletingComment = comment },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("comment_delete_button_${comment.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete own comment",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                likedCommentIds = if (comment.id in likedCommentIds) {
                                                    likedCommentIds - comment.id
                                                } else {
                                                    likedCommentIds + comment.id
                                                }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .testTag("comment_like_badge_${comment.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isCommentLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = "Double tap or tap to like comment",
                                            tint = if (isCommentLiked) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        if (commentLikesTotal > 0) {
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "$commentLikesTotal",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCommentLiked) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("comment_like_count_${comment.id}")
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            val annotatedComment = remember(displayedCommentText, primaryTextColor) {
                                buildHighlightedPostText(
                                    text = displayedCommentText,
                                    baseColor = primaryTextColor,
                                    highlightColor = DeepPurplePrimary
                                )
                            }
                            val commentMentionedHandles = remember(displayedCommentText) {
                                extractMentionedHandlesFromText(displayedCommentText)
                            }
                            androidx.compose.foundation.text.ClickableText(
                                text = annotatedComment,
                                style = TextStyle(
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp,
                                    color = primaryTextColor
                                ),
                                modifier = Modifier.testTag("post_comment_text_${comment.id}"),
                                onClick = { offset ->
                                    val hitToken = annotatedComment.getStringAnnotations(
                                        tag = "MENTION",
                                        start = (offset - 2).coerceAtLeast(0),
                                        end = (offset + 2).coerceAtMost(annotatedComment.length)
                                    ).firstOrNull()?.item
                                        ?: annotatedComment.getStringAnnotations(
                                            tag = "MENTION_HANDLE",
                                            start = (offset - 2).coerceAtLeast(0),
                                            end = (offset + 2).coerceAtMost(annotatedComment.length)
                                        ).firstOrNull()?.item
                                        ?: commentMentionedHandles.firstOrNull()
                                    if (hitToken != null) {
                                        val cleanTarget = hitToken.removePrefix("@").lowercase()
                                        val matchedPeep = mentionSourcePeeps.firstOrNull {
                                            it.handle.removePrefix("@").lowercase() == cleanTarget ||
                                                it.name.lowercase().replace(" ", "_") == cleanTarget ||
                                                it.name.lowercase().contains(cleanTarget)
                                        }
                                        if (matchedPeep != null) {
                                            onOpenMentionedPeep(matchedPeep)
                                        }
                                    }
                                }
                            )
                            if (commentMentionedHandles.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    commentMentionedHandles.forEach { rawMention ->
                                        val cleanHandle = rawMention.removePrefix("@")
                                        val mentionedPeep = mentionSourcePeeps.firstOrNull {
                                            it.handle.removePrefix("@").equals(cleanHandle, ignoreCase = true) ||
                                                it.name.replace(" ", "_").equals(cleanHandle, ignoreCase = true) ||
                                                it.name.contains(cleanHandle, ignoreCase = true)
                                        }
                                        if (mentionedPeep != null) {
                                            Surface(
                                                color = SoftPurpleTint,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onOpenMentionedPeep(mentionedPeep) }
                                                    .testTag("comment_mention_chip_${comment.id}_$cleanHandle")
                                            ) {
                                                Text(
                                                    text = "@$cleanHandle",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = DeepPurplePrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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

            // @ Mention & @highlight Suggestions Popup Bar when user types '@' (includes search bar to search peeps to mention)
            if (activeMentionTokenInfo != null) {
                Surface(
                    color = if (isDark) Color(0xFF1E1435) else SoftPurpleTint,
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_detail_mention_suggestions_bar")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("mention_suggestions_popup")
                    ) {
                        // Search bar to search peeps to mention when '@' is tapped on posts opened from Profile screen
                        Surface(
                            color = if (isDark) Color(0xFF2B1C48) else Color.White,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .testTag("mention_user_search_bar")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Search peeps to mention",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (mentionSearchQuery.isEmpty()) {
                                        Text(
                                            text = "Search peeps to mention...",
                                            fontSize = 12.sp,
                                            color = secondaryTextColor
                                        )
                                    }
                                    BasicTextField(
                                        value = mentionSearchQuery,
                                        onValueChange = { mentionSearchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontSize = 12.5.sp,
                                            color = primaryTextColor
                                        ),
                                        cursorBrush = SolidColor(DeepPurplePrimary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("mention_search_input")
                                    )
                                }
                                if (mentionSearchQuery.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear mention search",
                                        tint = secondaryTextColor,
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clickable { mentionSearchQuery = "" }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Mention a Peep or tap @highlight (auto-spaces so you can keep typing):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepPurplePrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (showHighlightOption) {
                                item(key = "mention_highlight_option") {
                                    Surface(
                                        color = DeepPurplePrimary,
                                        shape = RoundedCornerShape(18.dp),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable {
                                                val info = activeMentionTokenInfo
                                                if (info != null) {
                                                    val replacement = "@highlight "
                                                    val currentText = commentFieldValue.text
                                                    val updated = currentText.substring(0, info.first) +
                                                        replacement +
                                                        currentText.substring(info.second)
                                                    val newCursor = info.first + replacement.length
                                                    commentFieldValue = TextFieldValue(
                                                        text = updated,
                                                        selection = TextRange(newCursor)
                                                    )
                                                    mentionSearchQuery = ""
                                                    runCatching { commentInputFocusRequester.requestFocus() }
                                                    keyboardController?.show()
                                                }
                                            }
                                            .testTag("post_detail_mention_item_highlight")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = "Highlight",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column {
                                                Text(
                                                    text = "Highlight",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "@highlight",
                                                    fontSize = 10.5.sp,
                                                    color = Color.White.copy(alpha = 0.9f),
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            items(
                                items = mentionPeepCandidates,
                                key = { it.id }
                            ) { candidatePeep ->
                                val cleanHandle = if (candidatePeep.handle.startsWith("@")) {
                                    candidatePeep.handle
                                } else {
                                    "@${candidatePeep.handle}"
                                }
                                Surface(
                                    color = if (isDark) Color(0xFF2E1B50) else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(18.dp),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            val info = activeMentionTokenInfo
                                            if (info != null) {
                                                val replacement = "$cleanHandle "
                                                val currentText = commentFieldValue.text
                                                val updated = currentText.substring(0, info.first) +
                                                    replacement +
                                                    currentText.substring(info.second)
                                                val newCursor = info.first + replacement.length
                                                commentFieldValue = TextFieldValue(
                                                    text = updated,
                                                    selection = TextRange(newCursor)
                                                )
                                                mentionSearchQuery = ""
                                                runCatching { commentInputFocusRequester.requestFocus() }
                                                keyboardController?.show()
                                            }
                                        }
                                        .testTag("post_detail_mention_item_${candidatePeep.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        MegaAvatar(
                                            avatarResName = candidatePeep.avatarResName,
                                            name = candidatePeep.name,
                                            size = 24.dp,
                                            isOnline = candidatePeep.isOnline
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column {
                                            Text(
                                                text = candidatePeep.name,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryTextColor
                                            )
                                            Text(
                                                text = cleanHandle,
                                                fontSize = 10.5.sp,
                                                color = DeepPurplePrimary,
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

            // Bottom Add Comment Bar in Post Format Style: moved up from the bottom of the screen and sits on top of the keyboard with a small space so user can see what they are typing
            val profileMentionTransformation = remember(primaryTextColor) {
                DeepPurpleMentionVisualTransformation(
                    baseColor = primaryTextColor,
                    highlightColor = DeepPurplePrimary
                )
            }
            val inputBottomSpace = if (isKeyboardOpen) 10.dp else 28.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = inputBottomSpace)
                    .testTag("post_detail_input_bar_container"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MegaAvatar(
                    avatarResName = userProfile.effectiveUploadedAvatar(),
                    name = userProfile.name,
                    size = 36.dp,
                    isOnline = false
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val isMultiLineComment = commentFieldValue.text.contains("\n")
                    OutlinedTextField(
                        value = commentFieldValue,
                        onValueChange = { commentFieldValue = it },
                        visualTransformation = profileMentionTransformation,
                        textStyle = TextStyle(
                            fontSize = 13.5.sp,
                            color = primaryTextColor
                        ),
                        placeholder = {
                            Text(
                                text = "Comment to $formattedHandle...",
                                fontSize = 13.sp,
                                color = secondaryTextColor
                            )
                        },
                        singleLine = !isMultiLineComment,
                        maxLines = if (isMultiLineComment) 4 else 1,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Default
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = primaryTextColor,
                            unfocusedTextColor = primaryTextColor,
                            cursorColor = DeepPurplePrimary,
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = DeepPurplePrimary
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(commentInputFocusRequester)
                            .onFocusChanged { focusState ->
                                isCommentInputFocused = focusState.isFocused
                            }
                            .testTag("post_detail_comment_input")
                    )
                    if (commentFieldValue.text.isEmpty()) {
                        Text(
                            text = "Comment to $formattedHandle...",
                            fontSize = 13.sp,
                            color = Color.Transparent,
                            modifier = Modifier
                                .padding(start = 16.dp)
                                .testTag("post_detail_comment_placeholder")
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                        contentDescription = "Shift down comment line",
                        tint = DeepPurplePrimary,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 12.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .clickable {
                                val currentText = commentFieldValue.text
                                val selectionStart = commentFieldValue.selection.start.coerceIn(0, currentText.length)
                                val selectionEnd = commentFieldValue.selection.end.coerceIn(selectionStart, currentText.length)
                                val updated = currentText.substring(0, selectionStart) + "\n" + currentText.substring(selectionEnd)
                                commentFieldValue = TextFieldValue(
                                    text = updated,
                                    selection = TextRange(selectionStart + 1)
                                )
                                runCatching { commentInputFocusRequester.requestFocus() }
                                keyboardController?.show()
                            }
                            .testTag("comment_shift_down_button")
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val trimmed = commentFieldValue.text.trim()
                        if (trimmed.isNotBlank()) {
                            onAddCommentToItem(currentItem, trimmed)
                            commentFieldValue = TextFieldValue("")
                        }
                    },
                    enabled = commentFieldValue.text.isNotBlank(),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepPurplePrimary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("post_detail_comment_submit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Post comment",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Post", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    currentProfile: UserProfileState,
    onCompleteAuth: (String, String, String, String) -> Unit,
    onCreateNewAccount: ((String, String, String, String, String, String) -> Unit)? = null,
    onWireSignupFinalStep: ((android.content.Context, String, String, String, String, String, String, String, String?, (String) -> Unit) -> Unit)? = null,
    onUploadAvatar: (suspend (android.content.Context, Uri) -> String?)? = null,
    onSelectCountry: ((String, String, String, Boolean) -> Unit)? = null,
    onWireLogin: ((Context, String, String, (Profile) -> Unit, (String) -> Unit) -> Unit)? = null,
    onStartChatting: (() -> Unit)? = null,
    onCancel: () -> Unit
) {
    var showSignUpOnboarding by rememberSaveable { mutableStateOf(false) }
    val allCountries = remember { getAllWorldCountries() }
    var selectedCountry by remember(currentProfile.selectedCountryIso) {
        val initialIso = currentProfile.selectedCountryIso.ifBlank { "BW" }
        val found = allCountries.find { it.isoCode.equals(initialIso, ignoreCase = true) }
            ?: WorldCountry(name = "Botswana", isoCode = "BW", flagEmoji = "🇧🇼")
        mutableStateOf(found)
    }

    BackHandler {
        if (showSignUpOnboarding) {
            showSignUpOnboarding = false
        } else {
            onCancel()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("auth_screen")
    ) {
        if (showSignUpOnboarding) {
            CreateNewAccountFullScreen(
                isDarkMode = currentProfile.isDarkMode,
                selectedCountry = selectedCountry,
                onWireSignupFinalStep = onWireSignupFinalStep,
                onUploadAvatar = onUploadAvatar,
                onPersistCreatedAccount = { name, handle, email, location, bio, avatarRes ->
                    val formattedHandle = if (handle.startsWith("@")) handle else "@$handle"
                    onCreateNewAccount?.invoke(name, formattedHandle, email, location, bio, avatarRes)
                },
                onCountrySelectedDuringOnboarding = { chosen ->
                    selectedCountry = chosen
                    onSelectCountry?.invoke(chosen.name, chosen.isoCode, chosen.flagEmoji, false)
                },
                onCreateAccount = { finalName, finalHandle, finalEmail, finalLocation, finalBio, selectedAvatar ->
                    val formattedHandle = if (finalHandle.startsWith("@")) finalHandle else "@$finalHandle"
                    onCreateNewAccount?.invoke(finalName, formattedHandle, finalEmail, finalLocation, finalBio, selectedAvatar)
                    onCompleteAuth(finalEmail, finalName, finalBio, selectedAvatar)
                },
                onCancel = { showSignUpOnboarding = false },
                onStartChatting = {
                    showSignUpOnboarding = false
                    onStartChatting?.invoke()
                }
            )
        } else {
            MegaChatGoLoginScreen(
                onLoginSuccess = { emailInput ->
                    val resolvedEmail = emailInput.trim()
                    val derivedName = if (resolvedEmail.isNotBlank() && resolvedEmail.contains("@")) {
                        resolvedEmail.substringBefore("@")
                            .split(".", "_", "-")
                            .filter { it.isNotBlank() }
                            .joinToString(" ") { part ->
                                part.replaceFirstChar { it.uppercaseChar() }
                            }
                    } else {
                        ""
                    }
                    onCompleteAuth(
                        resolvedEmail,
                        derivedName,
                        currentProfile.bio,
                        currentProfile.avatarResName
                    )
                },
                onOpenSignUp = { showSignUpOnboarding = true },
                onWireLogin = onWireLogin
            )
        }
    }
}

/**
 * Exact MegaChat Go Login Screen shown:
 * 1. After the splash screen when the app is opened for the first time
 * 2. When the user taps "Log into another account" on the Logged-in Accounts screen
 */
@Composable
fun MegaChatGoLoginScreen(
    onLoginSuccess: (String) -> Unit,
    onOpenSignUp: () -> Unit,
    onWireLogin: ((Context, String, String, (Profile) -> Unit, (String) -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var emailOrUsername by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetFeedbackBanner by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    fun hasInternetConnection(): Boolean {
        return try {
            val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            true
        }
    }

    fun handleSignIn() {
        val input = emailOrUsername.trim().lowercase()
        val passwordValue = password.trim()

        if (input.isEmpty() || passwordValue.isEmpty()) {
            val msg = "Enter email and password"
            resetFeedbackBanner = msg
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            return
        }

        val isEmail = input.contains("@") && input.substringAfterLast("@").contains(".")
        if (!isEmail) {
            val msg = "Use your real email address (e.g. user@gmail.com)"
            resetFeedbackBanner = msg
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
            return
        }

        if (!hasInternetConnection()) {
            val msg = "Check your internet connection & try again"
            resetFeedbackBanner = msg
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            return
        }

        isLoading = true
        resetFeedbackBanner = null

        coroutineScope.launch {
            try {
                val cleanEmail = input

                // NOW SIGN IN WITH EMAIL + PASSWORD (NOT signUp!)
                if (onWireLogin != null) {
                    onWireLogin(
                        context,
                        cleanEmail,
                        passwordValue,
                        { profile ->
                            Log.d("MEGA_LOGIN", "✅ SIGNED IN: ${profile.email}")
                            println("✅ SIGNED IN: ${profile.email}")
                            println("Welcome ${profile.full_name} ${profile.username}")
                            println("Avatar: ${profile.avatar_url}")
                            isLoading = false
                            onLoginSuccess(cleanEmail)
                        },
                        { errorMsg ->
                            Log.e("MEGA_LOGIN", "Sign in failed: $errorMsg")
                            println("Sign in failed: $errorMsg")
                            val failMsg = "Sign in failed: $errorMsg"
                            resetFeedbackBanner = failMsg
                            android.widget.Toast.makeText(context, failMsg, android.widget.Toast.LENGTH_LONG).show()
                            isLoading = false
                        }
                    )
                } else {
                    try {
                        Log.d("MEGA_LOGIN", "Calling Supabase auth signInWithPassword for: $cleanEmail")
                        SupabaseClient.auth.signInWithPassword(
                            mapOf("email" to cleanEmail, "password" to passwordValue)
                        )

                        val user = SupabaseClient.auth.currentUserOrNull()
                        val userEmail = user?.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: cleanEmail
                        Log.d("MEGA_LOGIN", "✅ SIGNED IN: $userEmail")
                        println("✅ SIGNED IN: $userEmail")

                        val uid = user?.id ?: ""
                        var profile = runCatching {
                            Supabase.client.from("profiles")
                                .select { filter { eq("id", uid) } }
                                .decodeSingleOrNull<Profile>()
                        }.getOrNull() ?: runCatching {
                            Supabase.client.from("profiles")
                                .select { filter { eq("email", userEmail) } }
                                .decodeSingleOrNull<Profile>()
                        }.getOrNull()

                        if (profile == null) {
                            val fallbackName = userEmail.substringBefore("@").ifBlank { "User" }
                            val fallbackUsername = "@" + fallbackName.replace(" ", "_").lowercase(Locale.US)
                            val profileMap = mapOf<String, Any?>(
                                "id" to uid,
                                "email" to userEmail,
                                "full_name" to fallbackName,
                                "first_name" to fallbackName,
                                "last_name" to "",
                                "username" to fallbackUsername,
                                "dob" to "2000-01-01",
                                "country" to "Botswana",
                                "avatar_url" to "",
                                "public_key" to ""
                            )
                            runCatching { Supabase.client.from("profiles").upsert(profileMap) }
                            profile = Profile(
                                id = uid,
                                email = userEmail,
                                full_name = fallbackName,
                                first_name = fallbackName,
                                last_name = "",
                                username = fallbackUsername,
                                dob = "2000-01-01",
                                avatar_url = "",
                                public_key = ""
                            )
                        }

                        println("Welcome ${profile.full_name} ${profile.username}")
                        println("Avatar: ${profile.avatar_url}")
                        isLoading = false
                        onLoginSuccess(cleanEmail)
                    } catch (e: Exception) {
                        val realError = e.message ?: "Sign in failed"
                        Log.e("MEGA_LOGIN", "Sign in failed: $realError", e)
                        println("Sign in failed: $realError")
                        val failMsg = if (realError.contains("Invalid login credentials", ignoreCase = true)) {
                            "Invalid login credentials. Please check your password or sign up."
                        } else {
                            "Sign in failed: $realError"
                        }
                        resetFeedbackBanner = failMsg
                        android.widget.Toast.makeText(context, failMsg, android.widget.Toast.LENGTH_LONG).show()
                        isLoading = false
                    }
                }
            } catch (err: Exception) {
                val errMsg = err.message ?: "Error"
                Log.e("MEGA_LOGIN", "Error: $errMsg", err)
                val displayMsg = "Error: $errMsg"
                resetFeedbackBanner = displayMsg
                android.widget.Toast.makeText(context, displayMsg, android.widget.Toast.LENGTH_LONG).show()
                isLoading = false
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFCFBFF))
            .testTag("megachat_login_screen")
    ) {
        // Soft pastel lavender corner curves in top-left and bottom-right matching the reference image
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-left pastel lavender wave
            val topLeftWave = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.285f, 0f)
                cubicTo(
                    w * 0.21f, h * 0.055f,
                    w * 0.12f, h * 0.11f,
                    0f, h * 0.145f
                )
                close()
            }
            drawPath(
                path = topLeftWave,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFE0DAFA),
                        Color(0xFFECE8FC)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.28f, h * 0.15f)
                )
            )

            // Bottom-right pastel lavender diagonal wave
            val bottomRightWave = Path().apply {
                moveTo(w, h * 0.815f)
                cubicTo(
                    w * 0.88f, h * 0.88f,
                    w * 0.76f, h * 0.945f,
                    w * 0.66f, h
                )
                lineTo(w, h)
                close()
            }
            drawPath(
                path = bottomRightWave,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFEDE9FC),
                        Color(0xFFE2DCFA)
                    ),
                    start = Offset(w * 0.66f, h * 0.82f),
                    end = Offset(w, h)
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Main Center Login Content
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // 3D Glossy White Speech Bubble with Golden Lightning Bolt inside
                LoginHero3DBubbleWithBolt(
                    modifier = Modifier
                        .size(104.dp)
                        .testTag("login_hero_bubble_icon")
                )

                Spacer(modifier = Modifier.height(2.dp))

                // "MegaChat" with superscript purple "Go" pill badge at the top-right
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = Color(0xFF171A26),
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 40.sp,
                                    letterSpacing = (-0.8).sp
                                )
                            ) {
                                append("Mega")
                            }
                            withStyle(
                                SpanStyle(
                                    color = Color(0xFF6C1DF2),
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 40.sp,
                                    letterSpacing = (-0.8).sp
                                )
                            ) {
                                append("Chat")
                            }
                        },
                        modifier = Modifier
                            .padding(end = 26.dp, top = 6.dp)
                            .testTag("login_megachat_title")
                    )

                    // Superscript "Go" purple pill badge
                    Surface(
                        color = Color(0xFF6214EB),
                        shape = RoundedCornerShape(999.dp),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-6).dp)
                            .testTag("login_go_badge")
                    ) {
                        Text(
                            text = "Go",
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Wide-tracked subtitle: "Connect Beyond the Limits"
                Text(
                    text = "Connect Beyond the Limits",
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF565F77),
                    letterSpacing = 2.1.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("login_subtitle_text")
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Label = "Email address"
                Text(
                    text = "Email address",
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF43495B),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, bottom = 6.dp)
                )

                // 1. Email address rounded pill input
                Surface(
                    color = Color(0xFFF7F8FC),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .border(
                            width = 1.2.dp,
                            color = Color(0xFFE3E6F2),
                            shape = RoundedCornerShape(26.dp)
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = "Email address",
                            tint = Color(0xFF6312EC),
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (emailOrUsername.isEmpty()) {
                                Text(
                                    text = "Enter your email address",
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF8B95B0)
                                )
                            }
                            BasicTextField(
                                value = emailOrUsername,
                                onValueChange = { emailOrUsername = it },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.None,
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Next
                                ),
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF171A26)
                                ),
                                cursorBrush = SolidColor(Color(0xFF6312EC)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_email_input")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Label = "Password"
                Text(
                    text = "Password",
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF43495B),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, bottom = 6.dp)
                )

                // 2. Password rounded pill input with lock icon & eye-slash visibility toggle
                Surface(
                    color = Color(0xFFF7F8FC),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .border(
                            width = 1.2.dp,
                            color = Color(0xFFE3E6F2),
                            shape = RoundedCornerShape(26.dp)
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 20.dp, end = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Password",
                            tint = Color(0xFF6312EC),
                            modifier = Modifier.size(23.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (password.isEmpty()) {
                                Text(
                                    text = "Password",
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF8B95B0)
                                )
                            }
                            BasicTextField(
                                value = password,
                                onValueChange = { password = it },
                                singleLine = true,
                                visualTransformation = if (passwordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF171A26)
                                ),
                                cursorBrush = SolidColor(Color(0xFF6312EC)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input")
                            )
                        }
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("login_password_visibility_toggle")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Outlined.Visibility
                                } else {
                                    Icons.Outlined.VisibilityOff
                                },
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = Color(0xFF8B95B0),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Right-aligned "Forgot password?" link
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = "Forgot password?",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF6214EB),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showForgotPasswordDialog = true }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("login_forgot_password_button")
                    )
                }

                resetFeedbackBanner?.let { banner ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = banner,
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF6214EB),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Full-width purple gradient pill button: "Log In →"
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(999.dp),
                            ambientColor = Color(0xFF6C1DF2),
                            spotColor = Color(0xFF6C1DF2)
                        )
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF560DE1),
                                    Color(0xFF7B3FF2),
                                    Color(0xFFA884F8)
                                )
                            )
                        )
                        .clickable(enabled = !isLoading) {
                            handleSignIn()
                        }
                        .testTag("login_submit_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Log In",
                                fontFamily = InterFontFamily,
                                fontSize = 18.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // "Don't have an account?  Sign Up →"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Don't have an account?",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF6E7790)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenSignUp() }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("login_sign_up_button")
                    ) {
                        Text(
                            text = "Sign Up",
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6214EB)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFF6214EB),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Brand Signature Footer: "from" on top of golden lightning circle emblem + "Lyno"
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("login_from_lyno_footer")
            ) {
                Text(
                    text = "from",
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF7E869D)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    LoginLynoGoldenBoltCircleEmblem(size = 26.dp)
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "Lyno",
                        fontFamily = InterFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4F566B)
                    )
                }
            }
        }
    }

    if (showForgotPasswordDialog) {
        var recoveryEmail by remember(emailOrUsername) { mutableStateOf(emailOrUsername) }
        AlertDialog(
            onDismissRequest = { showForgotPasswordDialog = false },
            title = {
                Text(
                    text = "Reset Password",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter your email address and we'll send you a password reset link.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp
                    )
                    OutlinedTextField(
                        value = recoveryEmail,
                        onValueChange = { recoveryEmail = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            keyboardType = KeyboardType.Email
                        ),
                        label = { Text("Email address") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = recoveryEmail.trim().ifBlank { "your email" }
                        resetFeedbackBanner = "Password reset link sent to $target ✨"
                        showForgotPasswordDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6214EB))
                ) {
                    Text("Send Reset Link", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPasswordDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * 3D glossy white-pearl speech bubble with soft lavender rim lighting and a 3D golden lightning bolt inside,
 * matching the exact hero icon in the MegaChat Go login screen image.
 */
@Composable
fun LoginHero3DBubbleWithBolt(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Soft lavender-purple ambient drop shadow beneath the 3D speech bubble
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF9F85F7).copy(alpha = 0.36f),
                    Color(0xFFC4B5FD).copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * 0.50f, h * 0.56f),
                radius = w * 0.46f
            ),
            topLeft = Offset(w * 0.06f, h * 0.14f),
            size = Size(w * 0.88f, h * 0.80f)
        )

        // 3D Speech Bubble silhouette with smooth bottom-left tail
        val bubblePath = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            cubicTo(
                w * 0.80f, h * 0.14f,
                w * 0.90f, h * 0.32f,
                w * 0.88f, h * 0.51f
            )
            cubicTo(
                w * 0.86f, h * 0.70f,
                w * 0.66f, h * 0.81f,
                w * 0.41f, h * 0.79f
            )
            // Bottom-left tail
            cubicTo(
                w * 0.34f, h * 0.84f,
                w * 0.25f, h * 0.88f,
                w * 0.20f, h * 0.87f
            )
            cubicTo(
                w * 0.17f, h * 0.86f,
                w * 0.20f, h * 0.77f,
                w * 0.22f, h * 0.71f
            )
            cubicTo(
                w * 0.12f, h * 0.60f,
                w * 0.11f, h * 0.40f,
                w * 0.20f, h * 0.27f
            )
            cubicTo(
                w * 0.28f, h * 0.17f,
                w * 0.38f, h * 0.14f,
                w * 0.50f, h * 0.14f
            )
            close()
        }

        // Pearl white to soft lavender-tinted 3D body gradient
        drawPath(
            path = bubblePath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFFAF8FF),
                    Color(0xFFEDE8FA),
                    Color(0xFFDDD5F3)
                ),
                start = Offset(w * 0.24f, h * 0.18f),
                end = Offset(w * 0.80f, h * 0.80f)
            )
        )

        // Subtle lavender-silver 3D rim border
        drawPath(
            path = bubblePath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFEAE4FA),
                    Color(0xFFC4B5FD),
                    Color(0xFFD8CFF8)
                ),
                start = Offset(w * 0.15f, h * 0.15f),
                end = Offset(w * 0.85f, h * 0.85f)
            ),
            style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        )

        // Glossy white inner dome highlight
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White,
                    Color.White.copy(alpha = 0.0f)
                ),
                center = Offset(w * 0.46f, h * 0.35f),
                radius = w * 0.30f
            ),
            topLeft = Offset(w * 0.20f, h * 0.18f),
            size = Size(w * 0.58f, h * 0.42f)
        )

        // Soft purple glow behind the lightning bolt
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF9333EA).copy(alpha = 0.28f),
                    Color.Transparent
                ),
                center = Offset(w * 0.50f, h * 0.47f),
                radius = w * 0.20f
            ),
            center = Offset(w * 0.50f, h * 0.47f),
            radius = w * 0.20f
        )

        // 3D Purple Lightning Bolt (⚡) inside the white speech bubble
        val boltPath = Path().apply {
            moveTo(w * 0.54f, h * 0.27f)
            lineTo(w * 0.39f, h * 0.49f)
            lineTo(w * 0.49f, h * 0.49f)
            lineTo(w * 0.45f, h * 0.69f)
            lineTo(w * 0.61f, h * 0.45f)
            lineTo(w * 0.51f, h * 0.45f)
            close()
        }

        drawPath(
            path = boltPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFD8B4FE),
                    Color(0xFFA855F7),
                    Color(0xFF9333EA),
                    Color(0xFF6B21A8)
                ),
                start = Offset(w * 0.40f, h * 0.27f),
                end = Offset(w * 0.58f, h * 0.69f)
            )
        )

        drawPath(
            path = boltPath,
            color = Color(0xFF6B21A8).copy(alpha = 0.45f),
            style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
        )
    }
}

/**
 * Golden circular lightning bolt emblem displayed next to "Lyno" at the bottom of the Login screen.
 */
@Composable
fun LoginLynoGoldenBoltCircleEmblem(
    size: androidx.compose.ui.unit.Dp = 26.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFDE047), Color(0xFFF59E0B))
            ),
            radius = w * 0.40f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(width = 2.1.dp.toPx())
        )

        val boltPath = Path().apply {
            moveTo(w * 0.59f, h * 0.10f)
            lineTo(w * 0.27f, h * 0.53f)
            lineTo(w * 0.49f, h * 0.53f)
            lineTo(w * 0.39f, h * 0.90f)
            lineTo(w * 0.73f, h * 0.45f)
            lineTo(w * 0.51f, h * 0.45f)
            close()
        }
        drawPath(
            path = boltPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFE047), Color(0xFFF59E0B))
            )
        )
    }
}

@Composable
fun MegaCoinsWalletSection(
    balance: Int,
    dailyLoginClaimed: Boolean,
    loginStreakDays: Int,
    invitedFriendsCount: Int,
    postReactionsEarnedCount: Int,
    unlockedThemeIds: Set<String>,
    activeThemeId: String,
    isStoryBoosted24h: Boolean,
    hasPurchasedVerifiedBadge: Boolean,
    transactions: List<MegaCoinTransaction>,
    statusBanner: String? = null,
    onClaimDailyLogin: () -> Unit,
    onInviteFriend: () -> Unit,
    onCollectReactions: () -> Unit,
    onSelectOrBuyTheme: (ExclusiveProfileTheme) -> Unit,
    onBoostStory24h: () -> Unit,
    onPurchaseVerifiedBadge: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("profile_wallet_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Wallet Balance Hero Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = DeepPurplePrimary,
            tonalElevation = 4.dp,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(DeepPurplePrimary, DeepPurpleSecondary)
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "MegaCoins Wallet",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$balance MegaCoins",
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.testTag("wallet_balance_text")
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = "🪙 Streak: ${loginStreakDays}d",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Invited Friends: $invitedFriendsCount • Post Reaction Rewards: $postReactionsEarnedCount",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (!statusBanner.isNullOrBlank()) {
            Surface(
                color = SoftPurpleTint,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wallet_status_banner")
            ) {
                Text(
                    text = statusBanner,
                    color = DeepPurplePrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // 2. Earn MegaCoins Section (Daily Login, Invite Friends, Post Reactions)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Earn MegaCoins 🪙",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )

                // Daily Login
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Login Check-In",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (dailyLoginClaimed) "Claimed today • Day $loginStreakDays streak" else "Earn +50 MegaCoins for logging in today",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onClaimDailyLogin,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (dailyLoginClaimed) SoftPurpleTint else DeepPurplePrimary,
                            contentColor = if (dailyLoginClaimed) DeepPurplePrimary else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("wallet_claim_daily_login_button")
                    ) {
                        Text(
                            text = if (dailyLoginClaimed) "Claimed ✓" else "Claim +50 🪙",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // Invite Friends
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Invite Friends to MegaChat Go",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Earn +75 MegaCoins per invited friend ($invitedFriendsCount invited)",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onInviteFriend,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("wallet_invite_friend_button")
                    ) {
                        Text(
                            text = "Invite +75 🪙",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // Post Reactions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Post Reactions Bonus",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Earn +25 MegaCoins when your posts receive reactions",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onCollectReactions,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("wallet_collect_reactions_button")
                    ) {
                        Text(
                            text = "Collect +25 🪙",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 3. Spend MegaCoins: Boost Story Visibility (24h), Purchase Verified Badge, Exclusive Profile Themes
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "MegaCoins Store & Perks ✨",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )

                // Boost Story Visibility 24h
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Boost Story Visibility (24 Hours)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (isStoryBoosted24h) "Active • Featured at top of Peeps' stories for 24h ⚡" else "Pin your story to top visibility for 24 hours",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onBoostStory24h,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isStoryBoosted24h) SoftPurpleTint else DeepPurplePrimary,
                            contentColor = if (isStoryBoosted24h) DeepPurplePrimary else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("wallet_boost_story_button")
                    ) {
                        Text(
                            text = if (isStoryBoosted24h) "Boosted ⚡" else "100 🪙 Boost",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // Purchase Verified Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Verified Profile Badge ✓",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (hasPurchasedVerifiedBadge) "Unlocked • Official Golden Verified Badge active" else "Unlock the permanent Golden Verified Badge",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onPurchaseVerifiedBadge,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasPurchasedVerifiedBadge) SoftPurpleTint else DeepPurplePrimary,
                            contentColor = if (hasPurchasedVerifiedBadge) DeepPurplePrimary else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("wallet_buy_verified_badge_button")
                    ) {
                        Text(
                            text = if (hasPurchasedVerifiedBadge) "Verified ✓" else "150 🪙 Buy",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "Exclusive Profile Themes 🎨",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )

                ExclusiveProfileTheme.entries.forEach { theme ->
                    val isUnlocked = theme.id in unlockedThemeIds
                    val isEquipped = theme.id == activeThemeId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(theme.primaryHex), Color(theme.secondaryHex))
                                        )
                                    )
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = theme.title,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = theme.subtitle,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = { onSelectOrBuyTheme(theme) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    isEquipped -> SoftPurpleTint
                                    isUnlocked -> DeepPurpleSecondary
                                    else -> DeepPurplePrimary
                                },
                                contentColor = if (isEquipped) DeepPurplePrimary else Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.testTag("wallet_theme_button_${theme.id}")
                        ) {
                            Text(
                                text = when {
                                    isEquipped -> "Equipped"
                                    isUnlocked -> "Equip"
                                    else -> "${theme.costCoins} 🪙 Unlock"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 4. Transaction History Section
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 2.dp,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wallet_transaction_history_list")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transaction History",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("wallet_transaction_history_header")
                    )
                    Text(
                        text = "${transactions.size} transactions",
                        fontSize = 11.5.sp,
                        color = DeepPurplePrimary,
                        fontWeight = FontWeight.Medium
                    )
                }

                transactions.forEach { tx ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("wallet_tx_item_${tx.id}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.title,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${tx.description} • ${tx.timestampText}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (tx.isEarned) "+${tx.amount} 🪙" else "-${tx.amount} 🪙",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = if (tx.isEarned) OnlineGreen else Color(0xFFEF4444)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedLivePostsPlaceholder(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "posts_live_anim")
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )
    val scaleAnim by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Surface(
        color = DeepPurplePrimary.copy(alpha = 0.08f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, DeepPurplePrimary.copy(alpha = 0.45f * alphaAnim)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 20.dp)
            .graphicsLayer {
                scaleX = scaleAnim
                scaleY = scaleAnim
            }
            .testTag("profile_posts_animated_placeholder")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 36.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(DeepPurplePrimary.copy(alpha = 0.15f * alphaAnim)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.GridView,
                    contentDescription = null,
                    tint = DeepPurplePrimary.copy(alpha = alphaAnim),
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No posts yet",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPurplePrimary.copy(alpha = alphaAnim),
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("profile_posts_empty_text")
            )
        }
    }
}

