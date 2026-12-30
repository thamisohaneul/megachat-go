package com.example.ui.screens

import com.example.ui.components.isUploadedAvatarSource
import com.example.ui.components.ProfileQrCodeHelper
import com.example.ui.components.ProfileQrCameraScannerDialog
import com.example.ui.components.GenuineProfileQrCanvas
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.BottomSheetDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.data.Profile
import com.example.data.allMedia
import com.megachatgo.data.Supabase
import com.example.network.SupabaseClient
import com.example.data.RepostEntity
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import com.example.ui.components.LiveHeartBubblesEffect
import com.example.ui.components.CommentHeartLikeButton
import com.example.ui.components.megaStyledCommentBubble
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Link
import io.github.`jan-tennert`.supabase.auth.providers.builtin.Email
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PeopleOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChatBubble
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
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
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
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
import com.example.network.ActiveLiveStreamState
import com.example.network.LiveStreamRow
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
import io.livekit.android.compose.ui.ScaleType
import io.livekit.android.compose.ui.VideoTrackView
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack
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
    onMessagePeep: (PeepEntity) -> Unit,
    onPeepClick: (PeepEntity) -> Unit = {},
    onStoryClick: (StoryEntity) -> Unit = {},
    onAddStory: (String, String) -> Unit = { _, _ -> },
    onOpenNotificationsScreen: (() -> Unit)? = null,
    followsPairs: List<Pair<String, String>> = emptyList()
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
                    text = com.example.data.LocalAppLanguage.current.localizedStrings.peepsTab,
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

        com.example.ui.components.ConnectivityBanner()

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
                            text = com.example.data.LocalAppLanguage.current.localizedStrings.searchPeepsPlaceholder,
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
                        val fCount = followsPairs.count { it.second == peep.id }.toLong()
                        val fgCount = followsPairs.count { it.first == peep.id }.toLong()
                        val nowMs = remember { System.currentTimeMillis() }
                        val peepHandleNorm = remember(peep.handle) { peep.handle.trim().lowercase().removePrefix("@") }
                        val peepNameNorm = remember(peep.name) { peep.name.trim().lowercase() }
                        val myHandleNorm = remember(userProfile.handle) { userProfile.handle.trim().lowercase().removePrefix("@") }
                        val isSelfRow = remember(peep, userProfile) {
                            (myHandleNorm.isNotBlank() && (peepHandleNorm == myHandleNorm || peepHandleNorm.replace("_", "") == myHandleNorm.replace("_", ""))) ||
                                peep.id == userProfile.id ||
                                peep.linkedChatId.startsWith("chat_self")
                        }
                        val peepStories = remember(stories, peep.id, peepHandleNorm, peepNameNorm, isSelfRow, userProfile) {
                            stories.filter { st ->
                                st.isActive && !com.example.data.isStoryExpired(st.expiresAt, nowMs) && run {
                                    if (isSelfRow) {
                                        com.example.data.isSelfStoryEntity(st, userProfile.id, userProfile.handle, userProfile.name)
                                    } else {
                                        val stHandle = st.userHandle.removePrefix("@").trim().lowercase()
                                        val stName = st.userName.replace("(You)", "").replace("Your Story", "").trim().lowercase()
                                        val normStUid = st.userId.removePrefix("peep_")
                                        val normPeepUid = peep.id.removePrefix("peep_")
                                        (peepHandleNorm.isNotBlank() && stHandle == peepHandleNorm) ||
                                            (normPeepUid.isNotBlank() && normStUid == normPeepUid) ||
                                            (peepNameNorm.isNotBlank() && stName == peepNameNorm)
                                    }
                                }
                            }
                        }
                        val peepHasStoryRing = peepStories.isNotEmpty() || peep.hasStory
                        val peepIsStoryViewed = peepStories.isNotEmpty() && peepStories.all { it.isViewed }
                        val cleanMyIdForFollow = userProfile.id.removePrefix("peep_").trim()
                        val cleanPeepIdForFollow = peep.id.removePrefix("peep_").trim()
                        val isFollowedByPairs = cleanMyIdForFollow.isNotBlank() && followsPairs.any {
                            it.first.removePrefix("peep_").trim().equals(cleanMyIdForFollow, ignoreCase = true) &&
                                it.second.removePrefix("peep_").trim().equals(cleanPeepIdForFollow, ignoreCase = true)
                        }
                        val effectivePeep = if (!peep.isAdded && isFollowedByPairs) {
                            peep.copy(isAdded = true, isRequested = false)
                        } else {
                            peep
                        }
                        PeepListItem(
                            peep = effectivePeep,
                            userProfile = userProfile,
                            followersCount = fCount,
                            followingCount = fgCount,
                            hasStoryRing = peepHasStoryRing,
                            isStoryViewed = peepIsStoryViewed,
                            onAvatarClick = if (peepStories.isNotEmpty()) {
                                {
                                    val targetStory = peepStories.firstOrNull { !it.isViewed } ?: peepStories.first()
                                    onStoryClick(targetStory)
                                }
                            } else null,
                            onClick = { onPeepClick(effectivePeep) },
                            onToggleAdd = { onToggleAddPeep(effectivePeep) },
                            onMessage = {
                                val isSelf = run {
                                    val userNameNorm = userProfile.fullName.ifBlank { userProfile.name }.trim().lowercase()
                                    val emailPrefix = userProfile.email.substringBefore("@").trim().lowercase()
                                    isSelfRow ||
                                    (userNameNorm.isNotBlank() && peepNameNorm == userNameNorm) ||
                                    (emailPrefix.isNotBlank() && (peepHandleNorm == emailPrefix || peepNameNorm == emailPrefix)) ||
                                    peep.id.removePrefix("peep_").equals(myHandleNorm, ignoreCase = true) ||
                                    peep.id.removePrefix("peep_acc_").equals(myHandleNorm, ignoreCase = true)
                                }
                                if (isSelf) {
                                    onMessagePeep(effectivePeep.copy(linkedChatId = "chat_self"))
                                } else {
                                    onMessagePeep(effectivePeep)
                                }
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
    followersCount: Long = 0L,
    followingCount: Long = 0L,
    hasStoryRing: Boolean = peep.hasStory,
    isStoryViewed: Boolean = false,
    onAvatarClick: (() -> Unit)? = null,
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
                    .then(if (onAvatarClick != null) Modifier.clickable(onClick = onAvatarClick) else Modifier)
                    .testTag("peep_avatar_box_${peep.id}"),
                contentAlignment = Alignment.Center
            ) {
                MegaAvatar(
                    avatarResName = visiblePeepAvatar,
                    name = peep.name,
                    size = 50.dp,
                    isOnline = peep.isOnline,
                    hasStoryRing = hasStoryRing,
                    isStoryViewed = isStoryViewed,
                    onlineDotSize = 13.dp,
                    ownerId = peep.id,
                    isConnectedPeep = peep.isAdded
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                com.example.ui.components.OwnerNameBadge(
                    name = peep.name,
                    isVerified = peep.isOwner || peep.isVerified,
                    isOwner = peep.isOwner,
                    handle = peep.handle,
                    userId = peep.id,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    badgeSize = 16.dp
                )
                val formattedFollowers = formatCompactFollowersCount(followersCount)
                val formattedFollowing = formatCompactFollowersCount(followingCount)
                val cleanHandle = if (peep.handle.startsWith("@")) peep.handle else "@${peep.handle.ifBlank { "user" }}"
                Text(
                    text = "$cleanHandle • $formattedFollowers followers • $formattedFollowing following",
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
                        val peepCardStrings = com.example.data.LocalAppLanguage.current.localizedStrings
                        Text(
                            text = when {
                                peep.isAdded -> peepCardStrings.followingLabel
                                peep.isRequested -> peepCardStrings.requestsLabel
                                else -> peepCardStrings.followLabel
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfileState,
    posts: List<UpdatePostEntity>,
    reposts: List<RepostEntity> = emptyList(),
    allPeeps: List<PeepEntity> = emptyList(),
    stories: List<StoryEntity> = emptyList(),
    onStoryClick: (StoryEntity) -> Unit = {},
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
    onEditCommentOnPost: ((String, String, String) -> Unit)? = null,
    onDeleteCommentOnPost: ((UpdatePostEntity, String) -> Unit)? = null,
    onDeletePost: ((String) -> Unit)? = null,
    onRepostPost: ((UpdatePostEntity) -> Unit)? = null,
    onAddToStoryFromPost: ((UpdatePostEntity) -> Unit)? = null,
    followersCount: Long? = null,
    followingCount: Long? = null,
    onOpenCreatePostScreen: (() -> Unit)? = null,
    onOpenCreateStoryScreen: (() -> Unit)? = null,
    onCreatePostFull: ((String, String, Boolean, String, AudiencePrivacyOption) -> Unit)? = null,
    onPublishCreatePost: (suspend (caption: String, mediaItems: List<Pair<Uri, Boolean>>, onProgressUpdate: (Int, Int) -> Unit) -> Result<UpdatePostEntity>)? = null,
    onStartPublishCreatePost: ((caption: String, mediaItems: List<Pair<Uri, Boolean>>) -> Unit)? = null,
    onNavigateToUpdates: () -> Unit = {},
    onAddStoryWithImage: ((String, String, String, AudiencePrivacyOption, List<String>) -> Unit)? = null,
    onAddStoryFull: ((String, String, String, AudiencePrivacyOption, List<String>, String, String, String, String) -> Unit)? = null,
    onClaimDailyLogin: (() -> Unit)? = null,
    onInviteFriendReward: ((String) -> Unit)? = null,
    onReceiveReactionReward: (() -> Unit)? = null,
    onPurchaseOrEquipTheme: ((ExclusiveProfileTheme) -> Unit)? = null,
    onBoostStory24h: (() -> Unit)? = null,
    onPurchaseVerifiedBadge: (() -> Unit)? = null,
    onSubScreenFullScreenChanged: ((Boolean) -> Unit)? = null,
    onOpenPostDetail: ((String) -> Unit)? = null,
    followerIds: Set<String> = emptySet(),
    followsPairs: List<Pair<String, String>> = emptyList(),
    isViewedProfilePrivate: Boolean? = null,
    activeLiveStreams: List<LiveStreamRow> = emptyList(),
    currentLiveStream: ActiveLiveStreamState? = null,
    liveCoverRoom: Room? = null,
    liveCoverLiveId: String? = null,
    liveCoverVideoTrack: VideoTrack? = null,
    onRequestLiveCoverPreview: (LiveStreamRow) -> Unit = {},
    onJoinLiveStream: (LiveStreamRow) -> Unit = {},
    onUploadCoverPhoto: (Uri) -> Unit = {},
    onRemoveCoverPhoto: () -> Unit = {},
    onRefreshOrEnsureProfileQr: () -> Unit = {},
    onOpenGetVerifiedScreen: () -> Unit = {},
    showSettingsRedDot: Boolean = false,
    activelyBannedUserIds: Set<String> = emptySet(),
    bannedUntilByUserId: Map<String, String?> = emptyMap(),
    deletedAccountIds: Set<String> = emptySet(),
    activeStreaksCount: Int = 0,
    longestCurrentStreak: Int = 0,
    bestStreakDays: Int = 0,
    claimableBadgesCount: Int = 0,
    onOpenMyStreaks: (() -> Unit)? = null,
    onOpenBadges: (() -> Unit)? = null
) {
    var internalSelectedPeep by remember(viewedPeep?.id) { mutableStateOf<PeepEntity?>(null) }
    val rawActivePeep = internalSelectedPeep ?: viewedPeep
    val activePeep = remember(rawActivePeep, allPeeps) {
        rawActivePeep?.let { target ->
            allPeeps.find { it.id == target.id } ?: target
        }
    }
    var showEditDialog by remember { mutableStateOf(false) }
    var showProfilePlusMenu by remember { mutableStateOf(false) }
    var showProfileCreatePostScreen by remember { mutableStateOf(false) }
    var showProfileStoryMediaPicker by remember { mutableStateOf(false) }
    var showProfileCreateStoryScreen by remember { mutableStateOf(false) }
    var profileStorySelection by remember { mutableStateOf<List<Pair<Uri, Boolean>>>(emptyList()) }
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
    var showReportProfileSheetLocal by remember { mutableStateOf(false) }
    var showOwnerWarnProfileSheetLocal by remember { mutableStateOf(false) }
    var showBlockProfileConfirmLocal by remember { mutableStateOf(false) }
    var showUnblockProfileConfirmLocal by remember { mutableStateOf(false) }
    var isProfileBlockedByMeLocal by remember(activePeep?.id) { mutableStateOf(false) }
    var showEditPeepNameDialog by remember { mutableStateOf(false) }
    var showSharePeepFullScreen by remember { mutableStateOf(false) }
    var showShareProfileSheet by remember { mutableStateOf(false) }
    var showCameraScannerDialog by remember { mutableStateOf(false) }
    var showAllFollowersList by remember { mutableStateOf(false) }
    var showAllFollowingList by remember { mutableStateOf(false) }
    var showCoverOptionsDialog by remember { mutableStateOf(false) }
    var pendingCoverCameraUri by remember { mutableStateOf<Uri?>(null) }
    var localCoverOverrideUrl by remember(profile.coverUrl, activePeep?.id) { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val coverGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            localCoverOverrideUrl = uri.toString()
            onUploadCoverPhoto(uri)
        }
    }

    val coverCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val capturedUri = pendingCoverCameraUri
        if (success && capturedUri != null) {
            localCoverOverrideUrl = capturedUri.toString()
            onUploadCoverPhoto(capturedUri)
        }
    }

    val launchCoverCamera = {
        runCatching {
            val file = java.io.File(context.cacheDir, "cover_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCoverCameraUri = uri
            coverCameraLauncher.launch(uri)
        }.onFailure {
            Toast.makeText(context, "Unable to open camera", Toast.LENGTH_SHORT).show()
        }
    }

    val coverCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            launchCoverCamera()
        } else {
            Toast.makeText(context, "Camera permission required to take cover photo", Toast.LENGTH_SHORT).show()
        }
    }

    val profileScrollState = rememberScrollState()
    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = onRefresh
    )

    val isProfileSubScreenFullScreen = showProfileCreatePostScreen ||
        showProfileStoryMediaPicker ||
        showProfileCreateStoryScreen ||
        showSharePeepFullScreen ||
        showShareProfileSheet ||
        showCameraScannerDialog ||
        activeCommentPostId != null ||
        showAllFollowersList ||
        showAllFollowingList ||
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
            peeps = allPeeps,
            onPublishMediaPost = onPublishCreatePost,
            onStartBackgroundPublish = onStartPublishCreatePost,
            onPublishPost = { content, location, includePhoto, imageResOrUri, audience ->
                onCreatePostFull?.invoke(content, location, includePhoto, imageResOrUri, audience)
                showProfileCreatePostScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            },
            onDeletePost = {
                showProfileCreatePostScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            },
            onNavigateToUpdates = {
                showProfileCreatePostScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
                onNavigateToUpdates()
            },
            onBack = {
                showProfileCreatePostScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            }
        )
        return
    }

    if (showProfileStoryMediaPicker) {
        StoryMediaPickerScreen(
            initialSelection = profileStorySelection,
            onMediaConfirmed = { selected ->
                profileStorySelection = selected
                showProfileStoryMediaPicker = false
                showProfileCreateStoryScreen = true
            },
            onBack = {
                profileStorySelection = emptyList()
                showProfileStoryMediaPicker = false
                onSubScreenFullScreenChanged?.invoke(false)
            }
        )
        return
    }

    if (showProfileCreateStoryScreen) {
        val chosenUris = profileStorySelection.map { it.first.toString() }
        val chosenType = when {
            profileStorySelection.isEmpty() -> "none"
            profileStorySelection.any { it.second } -> "video"
            else -> "photo"
        }
        CreateStoryScreen(
            userProfile = profile,
            allPeeps = allPeeps,
            initialMediaUris = chosenUris,
            initialMediaType = chosenType,
            onOpenMediaPicker = {
                showProfileCreateStoryScreen = false
                showProfileStoryMediaPicker = true
            },
            onPublishStory = { caption, location, imageResOrUri, audience, mentions ->
                onAddStoryWithImage?.invoke(caption, location, imageResOrUri, audience, mentions)
                profileStorySelection = emptyList()
                showProfileCreateStoryScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            },
            onPublishStoryFull = { caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData ->
                onAddStoryFull?.invoke(caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData)
                    ?: onAddStoryWithImage?.invoke(caption, location, imageResOrUri, audience, mentions)
                profileStorySelection = emptyList()
                showProfileCreateStoryScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            },
            onDeleteStory = {
                profileStorySelection = emptyList()
                showProfileCreateStoryScreen = false
                onSubScreenFullScreenChanged?.invoke(false)
            },
            onBack = {
                profileStorySelection = emptyList()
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

    val viewedProfileOwnerId = activePeep?.id ?: profile.id
    var viewedAvatarPrivacyLoaded by remember(viewedProfileOwnerId, profile.id, isViewingPeep) {
        mutableStateOf(!isViewingPeep)
    }
    var viewedAvatarPrivacySnapshot by remember(viewedProfileOwnerId, profile.id, isViewingPeep) {
        mutableStateOf(
            com.example.network.ProfilePicturePrivacySnapshot(
                privacy = if (isViewingPeep) AudiencePrivacyOption.NO_ONE else profile.profilePicPrivacy,
                excludedUserIds = if (isViewingPeep) emptySet() else profile.excludedProfilePicPeepIds,
                isViewerConnectedPeep = !isViewingPeep
            )
        )
    }
    var profilePicLikesCount by remember(viewedProfileOwnerId) { mutableIntStateOf(0) }
    var profilePicLikedByMe by remember(viewedProfileOwnerId) { mutableStateOf(false) }

    LaunchedEffect(viewedProfileOwnerId, profile.id, isViewingPeep) {
        if (isViewingPeep && viewedProfileOwnerId.isNotBlank()) {
            val snap = com.example.network.ProfilePrivacyAndLikesApi.fetchPrivacySnapshotForViewer(
                ownerId = viewedProfileOwnerId,
                viewerId = profile.id
            )
            com.example.network.ProfilePicturePrivacyRegistry.currentViewerId =
                com.example.network.ProfilePicturePrivacyRegistry.cleanId(profile.id)
            com.example.network.ProfilePicturePrivacyRegistry.updateOwnerPrivacy(viewedProfileOwnerId, snap.privacy)
            val cleanOwner = com.example.network.ProfilePicturePrivacyRegistry.cleanId(viewedProfileOwnerId)
            val cleanViewer = com.example.network.ProfilePicturePrivacyRegistry.cleanId(profile.id)
            com.example.network.ProfilePicturePrivacyRegistry.updateOwnerConnection(
                viewedProfileOwnerId,
                snap.isViewerConnectedPeep
            )
            com.example.network.ProfilePicturePrivacyRegistry.updateOwnerExclusionForViewer(
                viewedProfileOwnerId,
                snap.excludedUserIds.any { it.equals(cleanViewer, ignoreCase = true) }
            )
            viewedAvatarPrivacySnapshot = snap
            viewedAvatarPrivacyLoaded = true
        } else {
            viewedAvatarPrivacyLoaded = true
        }
    }

    val canViewerSeeViewedAvatar = if (!isViewingPeep) {
        true
    } else if (!viewedAvatarPrivacyLoaded) {
        false
    } else {
        com.example.network.ProfilePrivacyAndLikesApi.canViewerSeeProfilePicture(
            ownerId = viewedProfileOwnerId,
            viewerId = profile.id,
            privacy = viewedAvatarPrivacySnapshot.privacy,
            excludedUserIds = viewedAvatarPrivacySnapshot.excludedUserIds,
            isConnectedPeep = viewedAvatarPrivacySnapshot.isViewerConnectedPeep
        )
    }

    LaunchedEffect(viewedProfileOwnerId, profile.id, canViewerSeeViewedAvatar) {
        if (canViewerSeeViewedAvatar && viewedProfileOwnerId.isNotBlank()) {
            com.example.network.ProfilePrivacyAndLikesApi.fetchProfilePictureLikes(
                profileId = viewedProfileOwnerId,
                viewerId = profile.id
            ).onSuccess { snap ->
                profilePicLikesCount = snap.count
                profilePicLikedByMe = snap.likedByMe
            }
        } else {
            profilePicLikesCount = 0
            profilePicLikedByMe = false
        }
    }

    val displayedName = if (isViewingPeep) (editedPeepNameOverride ?: activePeep?.name ?: profile.name) else (profile.fullName.ifBlank { profile.name })
    val displayedHandle = activePeep?.handle ?: profile.handle
    val displayedCountry = activePeep?.city ?: profile.city.ifBlank { profile.country }
    val displayedBio = activePeep?.roleBio ?: profile.bio
    val rawDisplayedAvatar = activePeep?.avatarResName ?: profile.effectiveUploadedAvatar()
    val displayedAvatarRes = if (canViewerSeeViewedAvatar) {
        resolveVisibleProfileAvatar(
            rawUploadedAvatar = rawDisplayedAvatar,
            profilePicPrivacy = AudiencePrivacyOption.PUBLIC,
            excludedPeepIds = emptySet(),
            targetPeepId = activePeep?.id,
            isFollowingOrFollower = true
        )
    } else {
        ""
    }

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

    // Users who followed this profile & users this profile is following
    val currentUserId = profile.id.trim()
    val targetUserId = (activePeep?.id ?: profile.id).trim()
    val profileUserId = targetUserId
    val isOwnProfile = remember(activePeep, currentUserId, profileUserId, profile.handle) {
        if (activePeep == null) {
            true
        } else {
            val idsMatch = currentUserId.isNotBlank() && profileUserId.equals(currentUserId, ignoreCase = true)
            val myH = profile.handle.trim().lowercase().removePrefix("@")
            val peepH = activePeep.handle.trim().lowercase().removePrefix("@")
            idsMatch || (myH.isNotBlank() && peepH == myH && currentUserId.isBlank())
        }
    }
    val isFollowingTarget = remember(currentUserId, profileUserId, activePeep?.isAdded, allPeeps, followsPairs) {
        (activePeep?.isAdded == true) ||
            (profileUserId.isNotBlank() && allPeeps.any { it.id == profileUserId && it.isAdded }) ||
            (currentUserId.isNotBlank() && profileUserId.isNotBlank() && followsPairs.any {
                it.first.equals(currentUserId, ignoreCase = true) && it.second.equals(profileUserId, ignoreCase = true)
            })
    }
    var remoteTargetIsPrivate by remember(targetUserId, isViewedProfilePrivate, profile.isPrivateAccount, isOwnProfile) {
        mutableStateOf(
            when {
                isViewedProfilePrivate != null -> isViewedProfilePrivate
                isOwnProfile -> profile.isPrivateAccount
                else -> SupabaseClient.getCachedProfileIsPrivate(targetUserId) ?: false
            }
        )
    }
    var remoteTargetCoverUrl by remember(targetUserId, activePeep?.coverUrl, profile.coverUrl, isOwnProfile) {
        mutableStateOf(
            if (isOwnProfile) profile.coverUrl
            else activePeep?.coverUrl.orEmpty()
        )
    }
    val cleanTargetUserId = targetUserId.removePrefix("peep_").trim()
    val knownDeletedLocally = isViewingPeep && !isOwnProfile && cleanTargetUserId.isNotBlank() && (
        cleanTargetUserId in deletedAccountIds ||
            "peep_$cleanTargetUserId" in deletedAccountIds
    )
    var remoteTargetIsDeleted by remember(targetUserId, activePeep?.handle, isOwnProfile, knownDeletedLocally) {
        mutableStateOf(knownDeletedLocally)
    }
    val knownBannedLocally = !isOwnProfile && cleanTargetUserId.isNotBlank() && cleanTargetUserId in activelyBannedUserIds
    var remoteTargetIsBanned by remember(targetUserId, isOwnProfile, knownBannedLocally) {
        mutableStateOf(knownBannedLocally)
    }
    var remoteTargetBannedUntil by remember(targetUserId, isOwnProfile, knownBannedLocally) {
        mutableStateOf(if (knownBannedLocally) bannedUntilByUserId[cleanTargetUserId] else null)
    }
    LaunchedEffect(targetUserId, activePeep?.handle, isOwnProfile, isViewedProfilePrivate, profile.isPrivateAccount, profile.coverUrl, knownBannedLocally) {
        if (isViewedProfilePrivate != null) {
            remoteTargetIsPrivate = isViewedProfilePrivate
            if (isOwnProfile) {
                remoteTargetCoverUrl = profile.coverUrl
                remoteTargetIsBanned = false
                remoteTargetBannedUntil = null
                remoteTargetIsDeleted = false
                return@LaunchedEffect
            }
        } else if (isOwnProfile) {
            remoteTargetIsPrivate = profile.isPrivateAccount
            remoteTargetCoverUrl = profile.coverUrl
            remoteTargetIsBanned = false
            remoteTargetBannedUntil = null
            remoteTargetIsDeleted = false
            return@LaunchedEffect
        }
        if (targetUserId.isBlank()) return@LaunchedEffect
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val cleanLookup = targetUserId.removePrefix("peep_").trim()
                val remoteProf = if (SupabaseClient.isValidUuid(cleanLookup)) {
                    SupabaseClient.fetchProfileById(cleanLookup, forceRefresh = true)
                } else {
                    val cleanHandle = activePeep?.handle?.removePrefix("@")?.trim().orEmpty()
                    if (cleanHandle.isNotBlank()) SupabaseClient.fetchProfileByUsernameIncludingDeleted(cleanHandle) else null
                }
                if (remoteProf != null) {
                    if (remoteProf.is_deleted == true) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            remoteTargetIsDeleted = true
                        }
                        return@withContext
                    }
                    val priv = (remoteProf.is_private == true) || (remoteProf.is_private_account == true)
                    val cov = remoteProf.cover_url?.trim().orEmpty()
                    val bannedActive = remoteProf.is_owner != true &&
                        com.example.security.ModerationConstants.isUserActivelyBanned(
                            isBanned = remoteProf.is_banned,
                            bannedUntil = remoteProf.banned_until
                        )
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        if (isViewedProfilePrivate == null) {
                            remoteTargetIsPrivate = priv
                        }
                        if (cov.isNotBlank()) {
                            remoteTargetCoverUrl = cov
                        }
                        remoteTargetIsBanned = bannedActive
                        remoteTargetBannedUntil = remoteProf.banned_until
                    }
                }
            }
            // Check own block status for this profile
            if (!isOwnProfile && SupabaseClient.isValidUuid(profile.id) && SupabaseClient.isValidUuid(targetUserId)) {
                val blocked = com.example.network.BlockedUsersApi.isBlockedByMe(profile.id, targetUserId).getOrDefault(false)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    isProfileBlockedByMeLocal = blocked
                }
            }
        }
    }
    if (isViewingPeep && !isOwnProfile && (knownDeletedLocally || remoteTargetIsDeleted)) {
        UnavailableAccountProfileScreen(
            isDarkMode = profile.isDarkMode,
            onBack = {
                if (internalSelectedPeep != null) {
                    internalSelectedPeep = null
                } else {
                    onBackFromPeepProfile?.invoke()
                }
            }
        )
        return
    }
    val isTargetAccountPrivate = if (isOwnProfile) profile.isPrivateAccount else remoteTargetIsPrivate
    val shouldHidePrivatePostsGrid = isTargetAccountPrivate && !isFollowingTarget && !isOwnProfile

    val allKnownAccounts = remember(sourcePeeps, currentUserAsPeep, profile.id) {
        (sourcePeeps + currentUserAsPeep).distinctBy { it.id }
    }
    var fetchedFollowerAccounts by remember(targetUserId) {
        mutableStateOf(
            com.example.data.LikesAndCommentsCache.getFollowAccountsCache(context, targetUserId, "followers")
        )
    }
    var fetchedFollowingAccounts by remember(targetUserId) {
        mutableStateOf(
            com.example.data.LikesAndCommentsCache.getFollowAccountsCache(context, targetUserId, "following")
        )
    }

    val followersForProfile = remember(allKnownAccounts, targetUserId, followsPairs, followerIds, fetchedFollowerAccounts, deletedAccountIds) {
        val fIds = followsPairs.filter { it.second == targetUserId }.map { it.first }.toSet()
        val combinedIds = if (targetUserId == profile.id) (fIds + followerIds) else fIds
        val matchedPeeps = allKnownAccounts.filter { it.id in combinedIds && it.id != targetUserId }
        val merged = (matchedPeeps + fetchedFollowerAccounts)
            .filter { it.id != targetUserId }
            .distinctBy { it.id }
        val raw = if (merged.isNotEmpty() && combinedIds.isEmpty()) merged
        else if (matchedPeeps.isNotEmpty()) (matchedPeeps + fetchedFollowerAccounts.filter { it.id in combinedIds }).distinctBy { it.id }
        else fetchedFollowerAccounts.filter { it.id != targetUserId }
        raw.filterNot { p ->
            val cleanPId = p.id.removePrefix("peep_").trim()
            cleanPId.isNotBlank() && (cleanPId in deletedAccountIds || "peep_$cleanPId" in deletedAccountIds)
        }
    }

    val followingForProfile = remember(allKnownAccounts, targetUserId, followsPairs, fetchedFollowingAccounts, deletedAccountIds) {
        val fIds = followsPairs.filter { it.first == targetUserId }.map { it.second }.toSet()
        val combinedIds = if (targetUserId == profile.id && fIds.isEmpty()) {
            allKnownAccounts.filter { it.isAdded && it.id != targetUserId }.map { it.id }.toSet()
        } else fIds
        val matchedPeeps = allKnownAccounts.filter { it.id in combinedIds && it.id != targetUserId }
        val merged = (matchedPeeps + fetchedFollowingAccounts)
            .filter { it.id != targetUserId }
            .distinctBy { it.id }
        val raw = if (merged.isNotEmpty() && combinedIds.isEmpty()) merged
        else if (matchedPeeps.isNotEmpty()) (matchedPeeps + fetchedFollowingAccounts.filter { it.id in combinedIds }).distinctBy { it.id }
        else fetchedFollowingAccounts.filter { it.id != targetUserId }
        raw.filterNot { p ->
            val cleanPId = p.id.removePrefix("peep_").trim()
            cleanPId.isNotBlank() && (cleanPId in deletedAccountIds || "peep_$cleanPId" in deletedAccountIds)
        }
    }

    LaunchedEffect(targetUserId, followersForProfile) {
        if (followersForProfile.isNotEmpty()) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.example.data.LikesAndCommentsCache.saveFollowAccountsCache(
                    context,
                    targetUserId,
                    "followers",
                    followersForProfile
                )
            }
        }
    }
    LaunchedEffect(targetUserId, followingForProfile) {
        if (followingForProfile.isNotEmpty()) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.example.data.LikesAndCommentsCache.saveFollowAccountsCache(
                    context,
                    targetUserId,
                    "following",
                    followingForProfile
                )
            }
        }
    }

    var dynamicFollowersCount by remember(targetUserId) {
        val cached = com.example.data.FollowCache.get(context, targetUserId)?.followers
        val initialFromParam = if (activePeep?.id == viewedPeep?.id) followersCount else null
        val fromPairs = followsPairs.count { it.second == targetUserId }.takeIf { it > 0 }?.toLong()
        val fromAccounts = fetchedFollowerAccounts.size.takeIf { it > 0 }?.toLong()
        mutableStateOf<Long?>(cached ?: initialFromParam ?: fromPairs ?: fromAccounts)
    }
    var dynamicFollowingCount by remember(targetUserId) {
        val cached = com.example.data.FollowCache.get(context, targetUserId)?.following
        val initialFromParam = if (activePeep?.id == viewedPeep?.id) followingCount else null
        val fromPairs = followsPairs.count { it.first == targetUserId }.takeIf { it > 0 }?.toLong()
        val fromAccounts = fetchedFollowingAccounts.size.takeIf { it > 0 }?.toLong()
        mutableStateOf<Long?>(cached ?: initialFromParam ?: fromPairs ?: fromAccounts)
    }

    LaunchedEffect(targetUserId, activePeep?.handle, activePeep?.isAdded) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                var effectiveTargetId = targetUserId
                var fCount = SupabaseClient.from("follows").countOrNull {
                    filter { eq("following_id", effectiveTargetId) }
                }
                var fgCount = SupabaseClient.from("follows").countOrNull {
                    filter { eq("follower_id", effectiveTargetId) }
                }

                if ((fCount == null || fCount == 0L) && (fgCount == null || fgCount == 0L) && activePeep != null) {
                    val handleClean = activePeep.handle.removePrefix("@").trim()
                    val profileRow = SupabaseClient.fetchProfileByUsername(handleClean)
                    if (profileRow != null && profileRow.id != targetUserId) {
                        val resolvedId = profileRow.id
                        val fCount2 = SupabaseClient.from("follows").countOrNull {
                            filter { eq("following_id", resolvedId) }
                        }
                        val fgCount2 = SupabaseClient.from("follows").countOrNull {
                            filter { eq("follower_id", resolvedId) }
                        }
                        if (fCount2 != null && fgCount2 != null && (fCount2 > 0L || fgCount2 > 0L)) {
                            effectiveTargetId = resolvedId
                            fCount = fCount2
                            fgCount = fgCount2
                            com.example.data.FollowCache.set(context, resolvedId, fCount2, fgCount2)
                        }
                    }
                }

                // Fetch actual follower & following IDs and resolve their profiles so the account lists never show empty
                val remoteFollowerIds = runCatching {
                    SupabaseClient.from("follows").select("follower_id") {
                        filter { eq("following_id", effectiveTargetId) }
                    }.decodeList<kotlinx.serialization.json.JsonObject>()
                        .mapNotNull { it["follower_id"]?.let { el -> if (el is kotlinx.serialization.json.JsonPrimitive) el.content else null } }
                        .distinct()
                }.getOrNull()

                val remoteFollowingIds = runCatching {
                    SupabaseClient.from("follows").select("following_id") {
                        filter { eq("follower_id", effectiveTargetId) }
                    }.decodeList<kotlinx.serialization.json.JsonObject>()
                        .mapNotNull { it["following_id"]?.let { el -> if (el is kotlinx.serialization.json.JsonPrimitive) el.content else null } }
                        .distinct()
                }.getOrNull()

                suspend fun resolveAccountsForIds(ids: List<String>, markAdded: Boolean): List<PeepEntity> {
                    val resolved = mutableListOf<PeepEntity>()
                    for (uid in ids) {
                        if (uid == effectiveTargetId || uid == targetUserId) continue
                        val existing = allKnownAccounts.find { it.id == uid }
                        if (existing != null) {
                            resolved.add(existing)
                        } else {
                            val prof = SupabaseClient.fetchProfileById(uid)
                            if (prof != null) {
                                val rawHandle = prof.username?.takeIf { it.isNotBlank() } ?: "user_${uid.take(5)}"
                                val handle = if (rawHandle.startsWith("@")) rawHandle else "@$rawHandle"
                                resolved.add(
                                    PeepEntity(
                                        id = prof.id,
                                        name = prof.display_name?.takeIf { it.isNotBlank() } ?: prof.full_name ?: handle.removePrefix("@"),
                                        handle = handle,
                                        city = prof.location?.takeIf { it.isNotBlank() } ?: prof.country ?: "Botswana 🇧🇼",
                                        roleBio = prof.bio?.takeIf { it.isNotBlank() } ?: "Lyno Member",
                                        avatarResName = prof.avatar_url ?: "MC",
                                        coverUrl = prof.cover_url?.trim().orEmpty(),
                                        isOnline = prof.is_online,
                                        hasStory = false,
                                        mutualCount = 0,
                                        isAdded = markAdded || allKnownAccounts.any { it.id == prof.id && it.isAdded },
                                        linkedChatId = "chat_${prof.id}",
                                        isVerified = prof.is_verified ?: false
                                    )
                                )
                            }
                        }
                    }
                    return resolved.distinctBy { it.id }
                }

                val resolvedFollowers = remoteFollowerIds?.let { resolveAccountsForIds(it, false) }
                val resolvedFollowing = remoteFollowingIds?.let { resolveAccountsForIds(it, targetUserId == profile.id) }

                if (resolvedFollowers != null) {
                    com.example.data.LikesAndCommentsCache.saveFollowAccountsCache(context, targetUserId, "followers", resolvedFollowers)
                }
                if (resolvedFollowing != null) {
                    com.example.data.LikesAndCommentsCache.saveFollowAccountsCache(context, targetUserId, "following", resolvedFollowing)
                }

                if (fCount != null && fgCount != null) {
                    com.example.data.FollowCache.set(context, targetUserId, fCount, fgCount)
                }

                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    if (resolvedFollowers != null) fetchedFollowerAccounts = resolvedFollowers
                    if (resolvedFollowing != null) fetchedFollowingAccounts = resolvedFollowing
                    if (fCount != null) dynamicFollowersCount = fCount
                    if (fgCount != null) dynamicFollowingCount = fgCount
                }
            }
        }
    }

    val ownerKey = activePeep?.id ?: "self_user"
    val effectiveAvatarForPosts = displayedAvatarRes
    var deletedProfilePostIds by remember { mutableStateOf(setOf<String>()) }

    // Combine any user-published posts for this profile with the 18 rich profile posts (6 rows of 3)
    // When private & not owner & not following: do NOT load post data.
    val profilePostsList = remember(ownerKey, profileUserId, displayedName, displayedHandle, effectiveAvatarForPosts, displayedCountry, posts, deletedProfilePostIds, activePeep?.id, shouldHidePrivatePostsGrid) {
        if (shouldHidePrivatePostsGrid) {
            emptyList()
        } else {
            val normDisplayedHandle = displayedHandle.removePrefix("@").trim()
            val authoredFeedItems = posts.filter {
                !it.isDeleted &&
                    it.channelId.isBlank() &&
                    !it.isRepostPointer() &&
                    it.repostedByName.isBlank() &&
                    it.originalPostId.isNullOrBlank() &&
                    it.repostedByUserId.isBlank() &&
                    !it.contentText.startsWith("POLL|") &&
                    (it.authorHandle.removePrefix("@").trim().equals(normDisplayedHandle, ignoreCase = true) ||
                        it.authorName.equals(displayedName, ignoreCase = true) ||
                        it.adminId.equals(profileUserId, ignoreCase = true) ||
                        (activePeep != null && activePeep.id.isNotBlank() && it.adminId == activePeep.id))
            }.distinctBy {
                UpdatePostEntity.normalizeOriginalPostId(it.effectiveOriginalId())
            }.map { feedPost ->
                val canonicalId = UpdatePostEntity.normalizeOriginalPostId(feedPost.effectiveOriginalId())
                val firstSource = feedPost.imageResName.substringBefore(",").trim()
                val resolvedDrawable = resolveDrawableId(firstSource)
                val isCustomUri = firstSource.startsWith("content://") ||
                    firstSource.startsWith("file://") ||
                    firstSource.startsWith("http://") ||
                    firstSource.startsWith("https://") ||
                    firstSource.startsWith("drawable://")
                ViewableMediaItem(
                    id = canonicalId,
                    title = "",
                    caption = feedPost.contentText,
                    authorName = displayedName,
                    authorHandle = displayedHandle,
                    authorAvatarResName = effectiveAvatarForPosts,
                    locationOrSubtitle = "${feedPost.location} • ${SupabaseClient.formatSupabasePostTime(feedPost.createdAt).ifBlank { feedPost.timeAgo }}",
                    drawableResId = resolvedDrawable,
                    imageUri = if (isCustomUri || feedPost.imageResName.contains(",")) feedPost.imageResName else "",
                    initialLikesCount = feedPost.likesCount,
                    isProfilePicture = false,
                    isCommented = feedPost.isCommented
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
                .distinctBy { UpdatePostEntity.normalizeOriginalPostId(it.id) }
                .filterNot {
                    val normId = UpdatePostEntity.normalizeOriginalPostId(it.id)
                    it.id in deletedProfilePostIds || normId in deletedProfilePostIds
                }
        }
    }

    var selectedMediaSubTab by remember(profileUserId) { mutableIntStateOf(0) }
    var remoteUserReposts by remember(profileUserId) { mutableStateOf<List<RepostEntity>>(emptyList()) }
    var fetchedOriginalPostsById by remember(profileUserId) { mutableStateOf<Map<String, UpdatePostEntity>>(emptyMap()) }

    LaunchedEffect(profileUserId) {
        remoteUserReposts = emptyList()
        fetchedOriginalPostsById = emptyMap()
        if (profileUserId.isBlank()) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanUuid = SupabaseClient.ensureValidUuidString(profileUserId)
                val queryUserId = if (SupabaseClient.isValidUuid(cleanUuid)) cleanUuid else profileUserId
                val rows = SupabaseClient.from("reposts")
                    .select("user_id,post_id,created_at,profiles:user_id(full_name,username,avatar_url)") {
                        filter { eq("user_id", queryUserId) }
                        order("created_at", ascending = false)
                        limit(150)
                    }.decodeList<JsonObject>()

                val parsed = rows.mapNotNull { row ->
                    val uId = row["user_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val pId = row["post_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (uId.isBlank() || pId.isBlank()) return@mapNotNull null
                    val prof = row["profiles"]?.runCatching { jsonObject }?.getOrNull()
                    val name = prof?.get("full_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        ?: prof?.get("username")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        ?: displayedName
                    val avatar = prof?.get("avatar_url")?.jsonPrimitive?.contentOrNull.takeIf { !it.isNullOrBlank() }
                        ?: effectiveAvatarForPosts
                    val createdAt = row["created_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    RepostEntity(uId, pId, name, avatar, createdAt)
                }
                withContext(Dispatchers.Main) {
                    remoteUserReposts = parsed
                }
            }.onFailure { err ->
                Log.e("PeepsProfile", "Failed to fetch profile reposts for $profileUserId", err)
            }
        }
    }

    val matchedUserReposts = remember(remoteUserReposts, profileUserId) {
        val cleanProfileId = profileUserId.lowercase()
        val cleanUuid = SupabaseClient.ensureValidUuidString(profileUserId).lowercase()
        remoteUserReposts.filter { r ->
            val uid = r.userId.trim().lowercase()
            uid.isBlank() || uid == cleanProfileId || (cleanUuid.isNotBlank() && uid == cleanUuid) || r.reposterName.equals(displayedName, ignoreCase = true)
        }.distinctBy { it.postId }.sortedByDescending { it.createdAt }
    }

    LaunchedEffect(matchedUserReposts) {
        val missingIds = matchedUserReposts.map { it.postId }.distinct().filter { pId ->
            posts.none { it.id == pId || it.effectiveOriginalId() == pId } && !fetchedOriginalPostsById.containsKey(pId)
        }
        if (missingIds.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val fetched = SupabaseClient.from("posts")
                        .select("*,profiles:author_id(full_name,username,avatar_url,is_verified)") {
                            filter { inList("id", missingIds) }
                        }.decodeList<JsonObject>()
                    val mapped = fetched.associate { json ->
                        val post = SupabaseClient.mapJsonToUpdatePostEntity(json)
                        post.id to post
                    }
                    if (mapped.isNotEmpty()) {
                        withContext(Dispatchers.Main) {
                            fetchedOriginalPostsById = fetchedOriginalPostsById + mapped
                        }
                    }
                }
            }
        }
    }

    val profileRepostsList = remember(matchedUserReposts, posts, fetchedOriginalPostsById, deletedProfilePostIds) {
        matchedUserReposts.mapNotNull { repost ->
            val cleanRepostPostId = UpdatePostEntity.normalizeOriginalPostId(repost.postId)
            val origPost = posts.find {
                !it.isDeleted && !it.isRepostPointer() &&
                    (it.id == cleanRepostPostId || it.effectiveOriginalId() == cleanRepostPostId)
            }
                ?: posts.find { !it.isDeleted && (it.id == cleanRepostPostId || it.effectiveOriginalId() == cleanRepostPostId) }
                ?: fetchedOriginalPostsById[cleanRepostPostId]
                ?: fetchedOriginalPostsById[repost.postId]
                ?: return@mapNotNull null

            val canonicalId = UpdatePostEntity.normalizeOriginalPostId(origPost.effectiveOriginalId())
            if (origPost.id in deletedProfilePostIds || canonicalId in deletedProfilePostIds) return@mapNotNull null

            val firstSource = origPost.imageResName.substringBefore(",").trim().ifBlank { origPost.mediaUrl.orEmpty() }
            val resolvedDrawable = resolveDrawableId(firstSource)
            val isCustomUri = firstSource.startsWith("content://") ||
                firstSource.startsWith("file://") ||
                firstSource.startsWith("http://") ||
                firstSource.startsWith("https://") ||
                firstSource.startsWith("drawable://")
            ViewableMediaItem(
                id = canonicalId,
                title = "",
                caption = origPost.contentText,
                authorName = origPost.authorName,
                authorHandle = origPost.authorHandle,
                authorAvatarResName = origPost.authorAvatarResName,
                locationOrSubtitle = "${origPost.location} • ${SupabaseClient.formatSupabasePostTime(origPost.createdAt).ifBlank { origPost.timeAgo }}",
                drawableResId = resolvedDrawable,
                imageUri = if (isCustomUri || origPost.imageResName.contains(",")) origPost.imageResName else firstSource,
                initialLikesCount = origPost.likesCount,
                isProfilePicture = false,
                isCommented = origPost.isCommented
            )
        }.distinctBy { UpdatePostEntity.normalizeOriginalPostId(it.id) }
    }

    val openProfilePictureViewer: () -> Unit = open@{
        if (!canViewerSeeViewedAvatar) {
            // Hidden by profile picture privacy: never open fullscreen or leak avatar URL
            return@open
        }
        val targetAvatar = displayedAvatarRes
        val resolvedDrawable = resolveDrawableId(targetAvatar)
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
        coroutineScope.launch {
            com.example.network.ProfilePrivacyAndLikesApi.fetchProfilePictureLikes(
                profileId = viewedProfileOwnerId,
                viewerId = profile.id
            ).onSuccess { snap ->
                profilePicLikesCount = snap.count
                profilePicLikedByMe = snap.likedByMe
            }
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
            initialLikesCount = profilePicLikesCount,
            isProfilePicture = true
        )
    }

    if (!shouldHidePrivatePostsGrid && activeCommentPostId != null) {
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
                isLiked = itemLiked,
                isCommented = media.isCommented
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
                                authorName = profile.fullName.ifBlank { profile.name },
                                authorHandle = profile.handle,
                                authorAvatarResName = profile.effectiveUploadedAvatar(),
                                text = trimmed,
                                timeAgo = "Just now",
                                bubbleStyle = com.example.ui.theme.MegaAppearanceCatalog.resolveOutgoingCommentBubbleId(
                                    savedBubbleId = profile.commentBubble,
                                    isPremium = com.example.ui.theme.MegaPremiumHelper.isPremium(profile),
                                    isOwner = profile.isOwner,
                                    isLaunchGiftClaimed = com.example.ui.theme.MegaAppearanceCatalog.isLaunchGiftClaimed(profile.launchGiftClaimedAt)
                                )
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

    if (showAllFollowersList) {
        BackHandler {
            showAllFollowersList = false
            onSubScreenFullScreenChanged?.invoke(false)
        }
        FollowersListScreen(
            title = if (isViewingPeep) "Followers of $displayedName" else "Your Followers",
            users = followersForProfile,
            onUserClick = { clickedPeep ->
                showAllFollowersList = false
                onSubScreenFullScreenChanged?.invoke(false)
                internalSelectedPeep = clickedPeep
                onSelectPeep?.invoke(clickedPeep)
            },
            onBack = {
                showAllFollowersList = false
                onSubScreenFullScreenChanged?.invoke(false)
            }
        )
        return
    }

    if (showAllFollowingList) {
        BackHandler {
            showAllFollowingList = false
            onSubScreenFullScreenChanged?.invoke(false)
        }
        FollowersListScreen(
            title = if (isViewingPeep) "$displayedName is Following" else "People You Follow",
            users = followingForProfile,
            onUserClick = { clickedPeep ->
                showAllFollowingList = false
                onSubScreenFullScreenChanged?.invoke(false)
                internalSelectedPeep = clickedPeep
                onSelectPeep?.invoke(clickedPeep)
            },
            onBack = {
                showAllFollowingList = false
                onSubScreenFullScreenChanged?.invoke(false)
            }
        )
        return
    }

    if (activeViewedMediaItem != null && activeViewedMediaItem?.isProfilePicture == false) {
        val currentMedia = activeViewedMediaItem!!
        val activeMediaList = if (profileRepostsList.any { it.id == currentMedia.id }) profileRepostsList else profilePostsList
        val initialIdx = activeMediaList.indexOfFirst { it.id == currentMedia.id }.coerceAtLeast(0)
        ProfilePostFormatStyleModal(
            items = activeMediaList,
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
                    isLiked = itemLikedNow,
                    isCommented = item.isCommented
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
                        isLiked = item.id in likedMediaIds,
                        isCommented = item.isCommented
                    )
                    if (onAddCommentToPost != null) {
                        onAddCommentToPost.invoke(postEntity, trimmed)
                    } else {
                        commentCounter += 1
                        val newComment = PostCommentItem(
                            id = "profile_comment_${System.currentTimeMillis()}_$commentCounter",
                            postId = item.id,
                            authorName = profile.fullName.ifBlank { profile.name },
                            authorHandle = profile.handle,
                            authorAvatarResName = profile.effectiveUploadedAvatar(),
                            text = trimmed,
                            timeAgo = "Just now",
                            bubbleStyle = com.example.ui.theme.MegaAppearanceCatalog.resolveOutgoingCommentBubbleId(
                                savedBubbleId = profile.commentBubble,
                                isPremium = com.example.ui.theme.MegaPremiumHelper.isPremium(profile),
                                isOwner = profile.isOwner,
                                isLaunchGiftClaimed = com.example.ui.theme.MegaAppearanceCatalog.isLaunchGiftClaimed(profile.launchGiftClaimedAt)
                            )
                        )
                        localPostComments = localPostComments + (item.id to (existing + newComment))
                    }
                }
            },
            onEditCommentFromItem = { item, commentId, newText ->
                onEditCommentOnPost?.invoke(item.id, commentId, newText)
            },
            onDeleteCommentFromItem = { item, commentId ->
                deletedCommentIds = deletedCommentIds + commentId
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
                    commentsCount = mergeRemoteAndLocalComments(
                        remote = postComments[item.id].orEmpty(),
                        local = localPostComments[item.id].orEmpty()
                    ).filterNot { it.id in deletedCommentIds }.size,
                    isLiked = item.id in likedMediaIds,
                    isCommented = item.isCommented
                )
                onDeleteCommentOnPost?.invoke(postEntity, commentId)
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
                                        profileStorySelection = emptyList()
                                        showProfileStoryMediaPicker = true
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
                    Box {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                        if (showSettingsRedDot) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFFDC2626))
                                    .testTag("profile_settings_red_dot")
                            )
                        }
                    }
                }
            } else {
                Box {
                    IconButton(
                        onClick = { showPeepMoreMenu = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("peep_profile_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "More profile options",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    DropdownMenu(
                        expanded = showPeepMoreMenu,
                        onDismissRequest = { showPeepMoreMenu = false },
                        modifier = Modifier.testTag("peep_profile_dropdown_menu")
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Link,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Copy profile link",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                            },
                            onClick = {
                                showPeepMoreMenu = false
                                val handleStr = activePeep?.handle ?: profile.handle
                                val profileLink = ProfileQrCodeHelper.buildProfileQrLink(handleStr)
                                copyPostTextToClipboard(context, profileLink)
                                android.widget.Toast.makeText(context, "Profile link copied to clipboard 🔗", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("peep_profile_copy_link_item")
                        )

                        if (activePeep != null && activePeep.id.isNotBlank() && activePeep.id != profile.id) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Security,
                                            contentDescription = null,
                                            tint = Color(0xFFDC2626),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Report Impersonation 🛡️",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = Color(0xFFDC2626)
                                        )
                                    }
                                },
                                onClick = {
                                    showPeepMoreMenu = false
                                    val reporterUid = profile.id.trim().ifBlank { SupabaseClient.currentAuthUserId().orEmpty().trim() }.ifBlank { "system" }
                                    val reportedUid = activePeep.id.trim().removePrefix("peep_")
                                    val realName = activePeep.name.trim().ifBlank { "unknown" }
                                    val realUsername = activePeep.handle.trim().ifBlank { "unknown" }
                                    coroutineScope.launch {
                                        val isTargetPremium = com.example.ui.theme.MegaPremiumHelper.isPremium(activePeep)
                                        SupabaseClient.submitImpersonationReport(
                                            reporterId = reporterUid,
                                            reportedId = reportedUid,
                                            attemptedName = realName,
                                            attemptedUsername = realUsername,
                                            reason = "Tried name: $realName / username: $realUsername",
                                            priority = isTargetPremium
                                        )
                                        android.widget.Toast.makeText(
                                            context,
                                            "Report submitted to Owner for review 🛡️",
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                modifier = Modifier.testTag("peep_profile_report_impersonation_item")
                            )
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Flag,
                                            contentDescription = null,
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Report profile",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = Color(0xFFEF4444)
                                        )
                                    }
                                },
                                onClick = {
                                    showPeepMoreMenu = false
                                    showReportProfileSheetLocal = true
                                },
                                modifier = Modifier.testTag("peep_profile_report_profile_item")
                            )
                            if (profile.isOwner && !activePeep.isOwner) {
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.Warning,
                                                contentDescription = null,
                                                tint = Color(0xFFD97706),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Send warning",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = Color(0xFFD97706)
                                            )
                                        }
                                    },
                                    onClick = {
                                        showPeepMoreMenu = false
                                        showOwnerWarnProfileSheetLocal = true
                                    },
                                    modifier = Modifier.testTag("peep_profile_owner_warn_item")
                                )
                            }
                            if (!isOwnProfile && activePeep.id.isNotBlank() && SupabaseClient.isValidUuid(activePeep.id.removePrefix("peep_"))) {
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.Block,
                                                contentDescription = null,
                                                tint = Color(0xFFEF4444),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (isProfileBlockedByMeLocal) "Unblock" else "Block",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = Color(0xFFEF4444)
                                            )
                                        }
                                    },
                                    onClick = {
                                        showPeepMoreMenu = false
                                        if (isProfileBlockedByMeLocal) {
                                            showUnblockProfileConfirmLocal = true
                                        } else {
                                            showBlockProfileConfirmLocal = true
                                        }
                                    },
                                    modifier = Modifier.testTag("peep_profile_block_item")
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showBlockProfileConfirmLocal && activePeep != null) {
            val targetHandle = activePeep.handle.trim().let { if (it.startsWith("@")) it else "@${it.ifBlank { activePeep.name }}" }
            val targetUuid = activePeep.id.removePrefix("peep_").trim()
            AlertDialog(
                onDismissRequest = { showBlockProfileConfirmLocal = false },
                title = { Text("Block $targetHandle?") },
                text = { Text("Block $targetHandle? They won't be able to message or call you.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showBlockProfileConfirmLocal = false
                            coroutineScope.launch {
                                val res = com.example.network.BlockedUsersApi.blockUser(profile.id.trim(), targetUuid)
                                res.onSuccess {
                                    isProfileBlockedByMeLocal = true
                                    android.widget.Toast.makeText(context, "Blocked $targetHandle", android.widget.Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    android.widget.Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to block user"), android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.testTag("confirm_profile_block_button")
                    ) {
                        Text("Block", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showBlockProfileConfirmLocal = false }) { Text("Cancel") }
                }
            )
        }

        if (showUnblockProfileConfirmLocal && activePeep != null) {
            val targetHandle = activePeep.handle.trim().let { if (it.startsWith("@")) it else "@${it.ifBlank { activePeep.name }}" }
            val targetUuid = activePeep.id.removePrefix("peep_").trim()
            AlertDialog(
                onDismissRequest = { showUnblockProfileConfirmLocal = false },
                title = { Text("Unblock $targetHandle?") },
                text = { Text("Unblock $targetHandle? They will be able to message and call you again.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showUnblockProfileConfirmLocal = false
                            coroutineScope.launch {
                                val res = com.example.network.BlockedUsersApi.unblockUser(profile.id.trim(), targetUuid)
                                res.onSuccess {
                                    isProfileBlockedByMeLocal = false
                                    android.widget.Toast.makeText(context, "Unblocked $targetHandle", android.widget.Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    android.widget.Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to unblock user"), android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.testTag("confirm_profile_unblock_button")
                    ) {
                        Text("Unblock", color = DeepPurplePrimary, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showUnblockProfileConfirmLocal = false }) { Text("Cancel") }
                }
            )
        }

        if (showReportProfileSheetLocal && activePeep != null && activePeep.id.isNotBlank() && activePeep.id != profile.id) {
            val profEv = remember(activePeep.id, activePeep.name, activePeep.handle) {
                kotlinx.serialization.json.buildJsonObject {
                    put("name", kotlinx.serialization.json.JsonPrimitive(activePeep.name))
                    put("username", kotlinx.serialization.json.JsonPrimitive(activePeep.handle))
                    put("city", kotlinx.serialization.json.JsonPrimitive(activePeep.city))
                }
            }
            com.example.ui.components.UniversalReportBottomSheet(
                headerLabel = "Report Profile",
                questionText = "Why are you reporting ${activePeep.name}?",
                reportType = "profile",
                reporterId = profile.id.ifBlank { SupabaseClient.currentAuthUserId().orEmpty() },
                reportedUserId = activePeep.id.removePrefix("peep_"),
                evidence = profEv,
                onDismiss = { showReportProfileSheetLocal = false }
            )
        }

        if (showOwnerWarnProfileSheetLocal && profile.isOwner && activePeep != null && !activePeep.isOwner) {
            com.example.ui.components.OwnerSendWarningSheet(
                ownerUserId = profile.id,
                targetUserId = activePeep.id.removePrefix("peep_"),
                targetName = activePeep.name,
                targetUsername = activePeep.handle,
                targetAvatarUrl = activePeep.avatarResName,
                targetDob = null,
                targetIsVerified = activePeep.isVerified,
                targetIsOwner = activePeep.isOwner,
                contextType = "profile",
                contextLabel = "User profile",
                contextId = activePeep.id.removePrefix("peep_"),
                onDismiss = { showOwnerWarnProfileSheetLocal = false },
                onWarningSent = { showOwnerWarnProfileSheetLocal = false }
            )
        }

        com.example.ui.components.ConnectivityBanner()

        if (!isOwnProfile && (remoteTargetIsBanned || knownBannedLocally)) {
            val effectiveUntil = remoteTargetBannedUntil ?: bannedUntilByUserId[cleanTargetUserId]
            val shortSuspended = com.example.security.ModerationConstants.formatShortSuspendedStatus(
                isBanned = true,
                bannedUntil = effectiveUntil
            ) ?: "Suspended"
            val suspendedDetailText = com.example.security.ModerationConstants.formatAccountSuspendedMessage(effectiveUntil)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
                    .testTag("banned_profile_unavailable"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = shortSuspended,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFFEF4444),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("profile_suspended_status_label")
                    )
                    Text(
                        text = suspendedDetailText,
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            return@Column
        }

        SkeletonPullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            testTagPrefix = "profile",
            modifier = Modifier.fillMaxSize(),
            skeletonContent = { ProfileLoadingSkeletonList() }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pullRefresh(pullRefreshState)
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
                    val displayedCoverUrl = if (isOwnProfile) {
                        (localCoverOverrideUrl ?: profile.coverUrl).trim()
                    } else {
                        remoteTargetCoverUrl.ifBlank { activePeep?.coverUrl.orEmpty() }.trim()
                    }
                    val profileMediaCtx = LocalContext.current
                    LaunchedEffect(isOwnProfile, displayedAvatarRes, displayedCoverUrl) {
                        if (isOwnProfile) {
                            com.example.cache.SmartMediaCacheManager.registerOwnMedia(
                                context = profileMediaCtx,
                                avatarUrl = displayedAvatarRes,
                                coverUrl = displayedCoverUrl
                            )
                        }
                    }
                    val normProfileUid = profileUserId.removePrefix("peep_").trim()
                    val normProfileHandle = displayedHandle.removePrefix("@").trim().lowercase()
                    val activeProfileLiveStream = remember(activeLiveStreams, currentLiveStream, normProfileUid, normProfileHandle) {
                        activeLiveStreams.firstOrNull { stream ->
                            stream.status.equals("live", ignoreCase = true) &&
                                !(currentLiveStream != null && currentLiveStream.isEnded && currentLiveStream.liveId == stream.id) &&
                                (
                                    (normProfileUid.isNotBlank() && stream.host_id.removePrefix("peep_").equals(normProfileUid, ignoreCase = true)) ||
                                        (normProfileHandle.isNotBlank() && stream.host_username?.removePrefix("@")?.trim()?.lowercase() == normProfileHandle)
                                    )
                        }
                    }
                    val isProfileLive = activeProfileLiveStream != null
                    LaunchedEffect(activeProfileLiveStream?.id, activeProfileLiveStream?.status) {
                        val live = activeProfileLiveStream
                        if (live != null && live.status.equals("live", ignoreCase = true)) {
                            onRequestLiveCoverPreview(live)
                        }
                    }

                    val hasUploadedPic = canViewerSeeViewedAvatar && (
                        isUploadedAvatarSource(displayedAvatarRes) ||
                            resolveDrawableId(displayedAvatarRes) != null
                        )
                    val profileActiveStories = remember(stories, isViewingPeep, activePeep, profile) {
                        val nowMs = System.currentTimeMillis()
                        stories.filter { st ->
                            st.isActive && !com.example.data.isStoryExpired(st.expiresAt, nowMs) && run {
                                if (!isViewingPeep) {
                                    com.example.data.isSelfStoryEntity(st, profile.id, profile.handle, profile.name)
                                } else {
                                    val target = activePeep
                                    val targetHandle = target?.handle?.removePrefix("@")?.trim()?.lowercase().orEmpty()
                                    val targetName = target?.name?.trim()?.lowercase().orEmpty()
                                    val stHandle = st.userHandle.removePrefix("@").trim().lowercase()
                                    val stName = st.userName.replace("(You)", "").replace("Your Story", "").trim().lowercase()
                                    val normStUid = st.userId.removePrefix("peep_")
                                    val normTargetUid = target?.id?.removePrefix("peep_").orEmpty()
                                    (targetHandle.isNotBlank() && stHandle == targetHandle) ||
                                        (normTargetUid.isNotBlank() && normStUid == normTargetUid) ||
                                        (targetName.isNotBlank() && stName == targetName)
                                }
                            }
                        }
                    }
                    val profileHasStoryRing = profileActiveStories.isNotEmpty() || (isViewingPeep && activePeep?.hasStory == true)
                    val profileIsStoryViewed = profileActiveStories.isNotEmpty() && profileActiveStories.all { it.isViewed }

                    // Full-width edge-to-edge 16:6 Cover + Centered 120.dp Avatar overlapping bottom edge by 60.dp
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val coverHeight = maxWidth * (6f / 16f)
                        val avatarOverlapTop = (coverHeight - 60.dp).coerceAtLeast(0.dp)
                        val liveRed = Color(0xFFEF4444)
                        val coverStream = activeProfileLiveStream
                        val previewMatchesCover = coverStream != null &&
                            liveCoverLiveId != null &&
                            (liveCoverLiveId == coverStream.id || liveCoverLiveId == coverStream.room_name)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(coverHeight)
                                .clip(RectangleShape)
                                .then(
                                    if (isProfileLive) {
                                        Modifier.border(3.dp, liveRed, RectangleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(
                                    enabled = isProfileLive || isOwnProfile
                                ) {
                                    if (isProfileLive && coverStream != null) {
                                        onJoinLiveStream(coverStream)
                                    } else if (isOwnProfile) {
                                        showCoverOptionsDialog = true
                                    }
                                }
                                .testTag("profile_cover_container"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isProfileLive && coverStream != null) {
                                if (previewMatchesCover && liveCoverVideoTrack != null) {
                                    VideoTrackView(
                                        videoTrack = liveCoverVideoTrack,
                                        passedRoom = liveCoverRoom,
                                        mirror = false,
                                        scaleType = ScaleType.Fill,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("profile_live_cover_video")
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(0xFF281748), DeepPurplePrimary, Color(0xFF100B1C))
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (displayedCoverUrl.isNotBlank()) {
                                            val liveCoverModel = remember(displayedCoverUrl, isOwnProfile, profileMediaCtx) {
                                                com.example.cache.SmartMediaCacheManager.buildImageRequest(
                                                    context = profileMediaCtx,
                                                    rawUrl = displayedCoverUrl,
                                                    mediaCategory = if (isOwnProfile) com.example.cache.CachedMediaCategory.OWN_COVER else com.example.cache.CachedMediaCategory.COVER,
                                                    isOwnProfileMedia = isOwnProfile
                                                )
                                            }
                                            AsyncImage(
                                                model = liveCoverModel,
                                                contentDescription = "Live cover backdrop",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .blur(18.dp)
                                                    .alpha(0.55f)
                                            )
                                        } else {
                                            Box(modifier = Modifier.blur(20.dp).alpha(0.55f)) {
                                                MegaAvatar(
                                                    avatarResName = displayedAvatarRes,
                                                    name = displayedName,
                                                    size = 180.dp,
                                                    isOnline = false,
                                                    hasStoryRing = false
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.28f))
                                        )
                                    }
                                }

                                // Top-left LIVE badge: 80.dp x 28.dp
                                Surface(
                                    color = liveRed,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                        .size(width = 80.dp, height = 28.dp)
                                        .testTag("profile_live_cover_badge")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Text(
                                            text = "LIVE",
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }

                                // Top-right viewer count
                                Surface(
                                    color = Color.Black.copy(alpha = 0.58f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .testTag("profile_live_cover_viewers")
                                ) {
                                    Text(
                                        text = "${coverStream.viewer_count} watching",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }

                                // Tap to watch LIVE prompt
                                Surface(
                                    color = Color.Black.copy(alpha = 0.62f),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 10.dp)
                                        .testTag("profile_live_cover_tap_prompt")
                                ) {
                                    Text(
                                        text = "Tap to watch LIVE",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    DeepPurplePrimary,
                                                    Color(0xFF7C3AED),
                                                    LightPurpleAccent
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (displayedCoverUrl.isBlank() && isOwnProfile) {
                                        Text(
                                            text = "Add Cover Photo",
                                            color = Color.White.copy(alpha = 0.92f),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            modifier = Modifier
                                                .padding(bottom = 26.dp)
                                                .testTag("profile_add_cover_prompt")
                                        )
                                    }
                                    if (displayedCoverUrl.isNotBlank()) {
                                        val coverImageModel = remember(displayedCoverUrl, isOwnProfile, profileMediaCtx) {
                                            com.example.cache.SmartMediaCacheManager.buildImageRequest(
                                                context = profileMediaCtx,
                                                rawUrl = displayedCoverUrl,
                                                mediaCategory = if (isOwnProfile) com.example.cache.CachedMediaCategory.OWN_COVER else com.example.cache.CachedMediaCategory.COVER,
                                                isOwnProfileMedia = isOwnProfile
                                            )
                                        }
                                        val profileCoverFadeBg = MaterialTheme.colorScheme.background
                                        AsyncImage(
                                            model = coverImageModel,
                                            contentDescription = "Profile cover photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .testTag("profile_cover_image")
                                        )
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            val profileVibrantBlurFilter = remember {
                                                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.34f) })
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer {
                                                        compositingStrategy = CompositingStrategy.Offscreen
                                                    }
                                                    .drawWithContent {
                                                        drawContent()
                                                        drawRect(
                                                            brush = Brush.verticalGradient(
                                                                0.0f to Color.Transparent,
                                                                0.44f to Color.Transparent,
                                                                0.64f to Color.Black.copy(alpha = 0.60f),
                                                                0.84f to Color.Black.copy(alpha = 0.94f),
                                                                1.0f to Color.Black
                                                            ),
                                                            blendMode = BlendMode.DstIn
                                                        )
                                                    }
                                                    .blur(radius = 14.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                                            ) {
                                                AsyncImage(
                                                    model = coverImageModel,
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Crop,
                                                    colorFilter = profileVibrantBlurFilter,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            0.0f to Color.Transparent,
                                                            0.50f to Color.Transparent,
                                                            0.78f to Color.White.copy(alpha = 0.09f),
                                                            1.0f to Color.Transparent
                                                        )
                                                    )
                                            )
                                        }
                                        com.example.ui.components.LiquidCoverDropletsOverlay(
                                            accentColor = DeepPurplePrimary,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .height((coverHeight * 0.22f).coerceAtLeast(34.dp))
                                                .background(
                                                    Brush.verticalGradient(
                                                        0.0f to Color.Transparent,
                                                        0.45f to profileCoverFadeBg.copy(alpha = 0.08f),
                                                        0.76f to profileCoverFadeBg.copy(alpha = 0.44f),
                                                        0.92f to profileCoverFadeBg.copy(alpha = 0.82f),
                                                        1.0f to profileCoverFadeBg
                                                    )
                                                )
                                        )
                                    } else {
                                        com.example.ui.components.LiquidCoverDropletsOverlay(
                                            accentColor = DeepPurplePrimary,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            if (isOwnProfile && !isProfileLive) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.58f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 12.dp, bottom = 12.dp)
                                        .size(36.dp)
                                        .clickable { showCoverOptionsDialog = true }
                                        .testTag("profile_edit_cover_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Icon(
                                            imageVector = Icons.Filled.PhotoCamera,
                                            contentDescription = "Edit Cover Photo",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val isOwner = profile.isOwner
                        val isProfileVerificationExpired = com.example.viewmodel.MegaViewModel.isVerificationExpired(profile.verifiedUntil)
                        val isOwnActivelyVerified = isOwner || (profile.isVerified && !isProfileVerificationExpired)
                        val daysLeftOnProfile = com.example.viewmodel.MegaViewModel.daysUntilVerificationExpiry(profile.verifiedUntil)
                        val isRenewDueOnProfile = !isViewingPeep && !isOwner && isOwnActivelyVerified && daysLeftOnProfile != null && daysLeftOnProfile in 0L..3L
                        val showGetVerifiedPill = !isViewingPeep && !isOwner && !isOwnActivelyVerified
                        val showVerificationAvatarPill = showGetVerifiedPill || isRenewDueOnProfile

                        // Centered 120.dp Avatar overlapping Cover bottom edge by 60.dp (60.dp inside, 60.dp below)
                        var showProfileAvatarStoryMenu by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = avatarOverlapTop)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (profileActiveStories.isNotEmpty()) {
                                            Modifier.clickable { showProfileAvatarStoryMenu = true }
                                        } else if (hasUploadedPic) {
                                            Modifier.clickable(onClick = openProfilePictureViewer)
                                        } else Modifier
                                    )
                                    .testTag("profile_avatar_box"),
                                contentAlignment = Alignment.Center
                            ) {
                                MegaAvatar(
                                    avatarResName = displayedAvatarRes,
                                    name = displayedName,
                                    size = 114.dp,
                                    isOnline = false,
                                    hasStoryRing = profileHasStoryRing,
                                    isStoryViewed = profileIsStoryViewed,
                                    storyRingWidth = 3.5.dp,
                                    storyRingPadding = 3.5.dp,
                                    isOwnProfileMedia = isOwnProfile,
                                    ownerId = viewedProfileOwnerId,
                                    isConnectedPeep = viewedAvatarPrivacySnapshot.isViewerConnectedPeep
                                )
                            }

                            if (showVerificationAvatarPill) {
                                val pillGradient = if (isRenewDueOnProfile) {
                                    MegaRenewOrangeGradientColors
                                } else {
                                    MegaPremiumGradientColors
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .offset(y = 14.dp)
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = onOpenGetVerifiedScreen
                                        )
                                        .testTag(if (isRenewDueOnProfile) "profile_renew_pill_button" else "profile_get_verified_pill_button")
                                ) {
                                    Surface(
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(999.dp),
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Brush.linearGradient(pillGradient))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            if (!isRenewDueOnProfile) {
                                                Icon(
                                                    imageVector = Icons.Filled.Verified,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                            Text(
                                                text = if (isRenewDueOnProfile) "Renew" else "Get verified ✅",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            DropdownMenu(
                                expanded = showProfileAvatarStoryMenu,
                                onDismissRequest = { showProfileAvatarStoryMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("View story") },
                                    onClick = {
                                        showProfileAvatarStoryMenu = false
                                        val targetStory = profileActiveStories.firstOrNull { !it.isViewed }
                                            ?: profileActiveStories.firstOrNull()
                                        if (targetStory != null) {
                                            onStoryClick(targetStory)
                                        }
                                    },
                                    modifier = Modifier.testTag("profile_avatar_menu_view_story")
                                )
                                DropdownMenuItem(
                                    text = { Text("View profile picture") },
                                    onClick = {
                                        showProfileAvatarStoryMenu = false
                                        openProfilePictureViewer()
                                    },
                                    modifier = Modifier.testTag("profile_avatar_menu_view_photo")
                                )
                            }
                        }
                    }

                    val showAvatarBottomPill = !isViewingPeep && !profile.isOwner && (!profile.isVerified || com.example.viewmodel.MegaViewModel.isVerificationExpired(profile.verifiedUntil) || (com.example.viewmodel.MegaViewModel.daysUntilVerificationExpiry(profile.verifiedUntil)?.let { it in 0L..3L } == true))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 20.dp,
                                end = 20.dp,
                                top = if (showAvatarBottomPill) 16.dp else 8.dp,
                                bottom = 6.dp
                            )
                    ) {

                        val peepIsOwner = activePeep?.isOwner == true
                        val isOwnerBadge = if (isViewingPeep) peepIsOwner else profile.isOwner
                        val isActuallyVerified = if (isViewingPeep) {
                            activePeep?.isVerified == true || peepIsOwner
                        } else {
                            profile.isOwner || (profile.isVerified && !com.example.viewmodel.MegaViewModel.isVerificationExpired(profile.verifiedUntil))
                        }
                        com.example.ui.components.OwnerNameBadge(
                            name = displayedName,
                            isVerified = isActuallyVerified,
                            isOwner = isOwnerBadge,
                            handle = displayedHandle,
                            userId = if (isViewingPeep) activePeep?.id else profile.id,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            badgeSize = 18.dp,
                            badgeLeadingSpacing = 6.dp,
                            horizontalArrangement = Arrangement.Center,
                            verifiedTestTag = "profile_verified_badge_icon"
                        )

                        Text(
                            text = displayedHandle,
                            fontSize = 13.sp,
                            color = if (!isViewingPeep) Color(activeExclusiveTheme.primaryHex) else DeepPurplePrimary,
                            fontWeight = FontWeight.Medium
                        )

                        if (!isViewingPeep && (activeExclusiveTheme != ExclusiveProfileTheme.DEFAULT || localStoryBoosted)) {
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
                            com.example.ui.components.LinkifiedText(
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

                        var remoteTargetBadgeStates by remember(targetUserId) { mutableStateOf<List<com.example.network.ResolvedBadgeState>>(emptyList()) }
                        var remoteTargetMainBadgeId by remember(targetUserId) { mutableStateOf<String?>(null) }
                        var localUserBadgeStates by remember(profile.id) { mutableStateOf<List<com.example.network.ResolvedBadgeState>>(emptyList()) }
                        var showRemoteShowcaseSheet by remember { mutableStateOf(false) }

                        LaunchedEffect(targetUserId, isViewingPeep, profile.id) {
                            if (isViewingPeep && targetUserId.isNotBlank()) {
                                runCatching {
                                    val rows = com.example.network.BadgesApi.fetchUserBadges(targetUserId)
                                    val settings = com.example.network.BadgesApi.fetchStreakBadgeSettings(targetUserId)
                                    val resolvedStates = com.example.network.BadgesApi.resolveBadgeStates(rows, 0)
                                    remoteTargetBadgeStates = resolvedStates
                                    remoteTargetMainBadgeId = settings?.main_badge_id
                                }
                            } else if (!isViewingPeep && profile.id.isNotBlank()) {
                                runCatching {
                                    val rows = com.example.network.BadgesApi.fetchUserBadges(profile.id)
                                    val resolvedStates = com.example.network.BadgesApi.resolveBadgeStates(rows, 0)
                                    localUserBadgeStates = resolvedStates
                                }
                            }
                        }

                        val effectiveBadgeStates = if (isViewingPeep) remoteTargetBadgeStates else localUserBadgeStates
                        val effectiveMainBadgeId = if (isViewingPeep) remoteTargetMainBadgeId else profile.mainBadgeId

                        if (effectiveBadgeStates.any { it.status == com.example.network.BadgeStatus.EARNED }) {
                            com.example.ui.components.ProfileEarnedBadgesRow(
                                badgeStates = effectiveBadgeStates,
                                mainBadgeId = effectiveMainBadgeId,
                                onOpenShowcase = {
                                    if (isViewingPeep) {
                                        showRemoteShowcaseSheet = true
                                    } else {
                                        onOpenBadges?.invoke()
                                    }
                                },
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            if (showRemoteShowcaseSheet) {
                                com.example.ui.components.UserEarnedBadgesShowcaseSheet(
                                    userName = displayedName,
                                    badgeStates = effectiveBadgeStates,
                                    mainBadgeId = effectiveMainBadgeId,
                                    isDarkMode = profile.isDarkMode,
                                    onDismiss = { showRemoteShowcaseSheet = false }
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        // Interactive Stats Row: Posts | Followers | Following
                        val followersStatValue = (dynamicFollowersCount
                            ?: (if (activePeep?.id == viewedPeep?.id) followersCount else null)
                            ?: com.example.data.FollowCache.get(context, targetUserId)?.followers
                            ?: followsPairs.count { it.second == targetUserId }.takeIf { it > 0 }?.toLong()
                            ?: followersForProfile.size.toLong()).toString()

                        val followingStatValue = (dynamicFollowingCount
                            ?: (if (activePeep?.id == viewedPeep?.id) followingCount else null)
                            ?: com.example.data.FollowCache.get(context, targetUserId)?.following
                            ?: followsPairs.count { it.first == targetUserId }.takeIf { it > 0 }?.toLong()
                            ?: followingForProfile.size.toLong()).toString()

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
                                val profileStrings = com.example.data.LocalAppLanguage.current.localizedStrings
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
                                                activePeep.isAdded -> profileStrings.followingLabel
                                                activePeep.isRequested -> profileStrings.requestsLabel
                                                else -> profileStrings.followLabel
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
                                        text = profileStrings.messageLabel,
                                        color = DeepPurplePrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            // Own Profile: Edit Profile Button
                            val ownProfileStrings = com.example.data.LocalAppLanguage.current.localizedStrings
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
                                    Text(ownProfileStrings.editProfileLabel, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                                    Text(ownProfileStrings.shareLabel, color = DeepPurplePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                            if (onOpenMyStreaks != null || onOpenBadges != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                val summaryDark = com.example.ui.theme.LocalIsDarkTheme.current
                                val summaryBg = if (summaryDark) Color(0xFF1F1435) else Color(0xFFF6F2FD)
                                val summaryBorder = if (summaryDark) Color(0xFF3A265E) else Color(0xFFE4DAFA)
                                val summaryTitle = if (summaryDark) Color.White else Color(0xFF16103C)
                                val summarySub = if (summaryDark) Color(0xFFC4B5DF) else Color(0xFF6B5B87)
                                val summaryAccent = if (summaryDark) Color(0xFFC084FC) else DeepPurplePrimary
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (onOpenMyStreaks != null) {
                                        Surface(
                                            onClick = onOpenMyStreaks,
                                            color = summaryBg,
                                            shape = RoundedCornerShape(16.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, summaryBorder),
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .testTag("profile_streaks_summary_card")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(summaryAccent.copy(alpha = 0.16f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = androidx.compose.material.icons.Icons.Filled.LocalFireDepartment,
                                                        contentDescription = "Streaks",
                                                        tint = if (activeStreaksCount > 0) Color(0xFFF97316) else summaryAccent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Streaks",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = summaryTitle,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = if (activeStreaksCount > 0) {
                                                            "$activeStreaksCount active • Best $bestStreakDays"
                                                        } else if (bestStreakDays > 0) {
                                                            "Best $bestStreakDays days"
                                                        } else {
                                                            "No active streaks"
                                                        },
                                                        fontSize = 11.sp,
                                                        color = summarySub,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (longestCurrentStreak > 0) {
                                                    Text(
                                                        text = longestCurrentStreak.toString(),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFF97316)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (onOpenBadges != null) {
                                        Surface(
                                            onClick = onOpenBadges,
                                            color = summaryBg,
                                            shape = RoundedCornerShape(16.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, summaryBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("profile_badges_row_card")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(CircleShape)
                                                            .background(summaryAccent.copy(alpha = 0.16f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = androidx.compose.material.icons.Icons.Filled.EmojiEvents,
                                                            contentDescription = "Badges",
                                                            tint = summaryAccent,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    if (claimableBadgesCount > 0) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(10.dp)
                                                                .clip(CircleShape)
                                                                .background(DeepPurplePrimary)
                                                                .border(1.5.dp, summaryBg, CircleShape)
                                                                .align(Alignment.TopEnd)
                                                                .testTag("profile_badges_claimable_dot")
                                                        )
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Badges",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = summaryTitle,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = if (claimableBadgesCount > 0) {
                                                            "$claimableBadgesCount to claim"
                                                        } else {
                                                            "View showcase"
                                                        },
                                                        fontSize = 11.sp,
                                                        color = if (claimableBadgesCount > 0) summaryAccent else summarySub,
                                                        fontWeight = if (claimableBadgesCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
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

                when (selectedSection) {
                    ProfileTabSection.POSTS -> {
                        if (shouldHidePrivatePostsGrid) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 48.dp)
                                    .testTag("private_account_posts_placeholder"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "This account is private",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("private_account_title")
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Follow this account to see their posts.",
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("private_account_subtitle")
                                )
                            }
                        } else {
                            // TikTok-style Tab Bar (Tab 1: Grid icon, Tab 2: Repost icon)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp)
                                    .testTag("profile_tiktok_tab_bar"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Tab 1: Grid icon (4 squares)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .clickable { selectedMediaSubTab = 0 }
                                        .testTag("profile_tab_grid"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.GridView,
                                                contentDescription = "Posts Grid",
                                                tint = if (selectedMediaSubTab == 0) DeepPurplePrimary else Color.Gray,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        if (selectedMediaSubTab == 0) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.45f)
                                                    .height(2.5.dp)
                                                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                                    .background(DeepPurplePrimary)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.height(2.5.dp))
                                        }
                                    }
                                }

                                // Tab 2: Repost icon (2 arrows loop)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .clickable { selectedMediaSubTab = 1 }
                                        .testTag("profile_tab_reposts"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Repeat,
                                                contentDescription = "Reposts Grid",
                                                tint = if (selectedMediaSubTab == 1) DeepPurplePrimary else Color.Gray,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        if (selectedMediaSubTab == 1) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.45f)
                                                    .height(2.5.dp)
                                                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                                    .background(DeepPurplePrimary)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.height(2.5.dp))
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.fillMaxWidth(),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            val currentDisplayItems = if (selectedMediaSubTab == 0) profilePostsList else profileRepostsList
                            val isRepostTab = selectedMediaSubTab == 1

                            if (selectedMediaSubTab == 0 && profilePostsList.isEmpty()) {
                                AnimatedLivePostsPlaceholder()
                            } else if (selectedMediaSubTab == 1 && profileRepostsList.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp, horizontal = 24.dp)
                                        .testTag("profile_no_reposts_container"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Repeat,
                                            contentDescription = "No reposts yet",
                                            tint = Color.Gray,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "No reposts yet",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                // 3-Column Posts or Reposts Grid on Profile screen
                                val chunkedGridRows = currentDisplayItems.chunked(3)
                                chunkedGridRows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        rowItems.forEach { postItem ->
                                            val globalIndex = currentDisplayItems.indexOf(postItem)
                                            val itemLikes = customLikeCounts[postItem.id] ?: postItem.initialLikesCount
                                            val itemLiked = postItem.id in likedMediaIds
                                            val mergedComments = mergeRemoteAndLocalComments(
                                                remote = postComments[postItem.id].orEmpty(),
                                                local = localPostComments[postItem.id].orEmpty()
                                            )
                                            val commentsCount = if (mergedComments.isNotEmpty()) mergedComments.size else {
                                                posts.find { it.id == postItem.id }?.commentsCount ?: fetchedOriginalPostsById[postItem.id]?.commentsCount ?: 0
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                                    .clickable {
                                                        if (onOpenPostDetail != null && (posts.any { it.id == postItem.id } || fetchedOriginalPostsById.containsKey(postItem.id))) {
                                                            onOpenPostDetail(postItem.id)
                                                        } else {
                                                            activeViewedMediaItem = postItem
                                                        }
                                                    }
                                                    .testTag(if (isRepostTab) "profile_repost_item_$globalIndex" else "profile_post_item_$globalIndex")
                                            ) {
                                                val firstGridSource = postItem.imageUri.substringBefore(",").trim()
                                                val cleanCustomUri = firstGridSource.removePrefix("drawable://")
                                                val uriDrawableId = resolveDrawableId(cleanCustomUri)
                                                val effectiveDrawableId = uriDrawableId ?: postItem.drawableResId

                                                val matchingPost = posts.find { it.id == postItem.id } ?: fetchedOriginalPostsById[postItem.id]
                                                val postMedia = matchingPost?.allMedia()?.firstOrNull()
                                                val isVideoPost = postMedia?.type == "video" || firstGridSource.endsWith(".mp4", ignoreCase = true) || firstGridSource.contains("megachat_videos", ignoreCase = true)
                                                val videoThumb = postMedia?.thumbnail ?: (if (isVideoPost) {
                                                    val src = postMedia?.url ?: firstGridSource
                                                    if (src.endsWith(".mp4", ignoreCase = true) || src.contains("megachat_videos")) src.replace(Regex("""\.[a-zA-Z0-9]+$"""), ".jpg") else src
                                                } else null)

                                                if (videoThumb != null && videoThumb.isNotBlank()) {
                                                    AsyncImage(
                                                        model = videoThumb,
                                                        contentDescription = postItem.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.4f))
                                                            .align(Alignment.Center),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.PlayArrow,
                                                            contentDescription = "Play video",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .padding(6.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(Color.Black.copy(alpha = 0.5f))
                                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = (if ((matchingPost?.duration ?: 0) > 0) String.format("%d:%02d", (matchingPost?.duration ?: 0) / 60, (matchingPost?.duration ?: 0) % 60) else "0:12"),
                                                            color = Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                } else if (firstGridSource.isNotBlank() && uriDrawableId == null) {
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

                                                // Small Repost icon badge on each repost thumbnail (top-right)
                                                if (isRepostTab) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(6.dp)
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.6f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Repeat,
                                                            contentDescription = "Reposted",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(13.dp)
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
                                                                tint = if (itemLiked) Color(0xFFEF4444) else Color.White,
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
                                modifier = Modifier
                                    .testTag("profile_followers_see_all")
                                    .clickable {
                                        showAllFollowersList = true
                                        onSubScreenFullScreenChanged?.invoke(true)
                                    }
                            )
                        }

                        if (followersForProfile.isEmpty()) {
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
                                val fCount = followsPairs.count { it.second == followerPeep.id }.takeIf { it > 0 }?.toLong()
                                    ?: com.example.data.FollowCache.get(context, followerPeep.id)?.followers ?: 0L
                                val fgCount = followsPairs.count { it.first == followerPeep.id }.takeIf { it > 0 }?.toLong()
                                    ?: com.example.data.FollowCache.get(context, followerPeep.id)?.following ?: 0L
                                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                    PeepListItem(
                                        peep = followerPeep,
                                        userProfile = profile,
                                        followersCount = fCount,
                                        followingCount = fgCount,
                                        showFollowButton = true,
                                        onClick = {
                                            internalSelectedPeep = followerPeep
                                            onSelectPeep?.invoke(followerPeep)
                                        },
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
                                            isLiked = fLiked,
                                            isCommented = followerPostItem.isCommented
                                        )
                                        val followerPostStoryShareCount = stories.count {
                                            it.isActive &&
                                                it.sharedPostId.isNotBlank() &&
                                                UpdatePostEntity.normalizeOriginalPostId(it.sharedPostId.trim()) == followerPostEntity.effectiveOriginalId()
                                        }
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
                                            onRepost = onRepostPost,
                                            onAddToStory = onAddToStoryFromPost,
                                            storyShareCount = followerPostStoryShareCount,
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
                                modifier = Modifier
                                    .testTag("profile_following_see_all")
                                    .clickable {
                                        showAllFollowingList = true
                                        onSubScreenFullScreenChanged?.invoke(true)
                                    }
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
                                val fCount = followsPairs.count { it.second == followingPeep.id }.takeIf { it > 0 }?.toLong()
                                    ?: com.example.data.FollowCache.get(context, followingPeep.id)?.followers ?: 0L
                                val fgCount = followsPairs.count { it.first == followingPeep.id }.takeIf { it > 0 }?.toLong()
                                    ?: com.example.data.FollowCache.get(context, followingPeep.id)?.following ?: 0L
                                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                    PeepListItem(
                                        peep = followingPeep,
                                        userProfile = profile,
                                        followersCount = fCount,
                                        followingCount = fgCount,
                                        showFollowButton = true,
                                        onClick = {
                                            internalSelectedPeep = followingPeep
                                            onSelectPeep?.invoke(followingPeep)
                                        },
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
        val isPic = currentMedia.isProfilePicture
        val isLiked = if (isPic) profilePicLikedByMe else (currentMedia.id in likedMediaIds)
        val currentLikesCount = if (isPic) profilePicLikesCount else (customLikeCounts[currentMedia.id] ?: currentMedia.initialLikesCount)
        val activeMediaList = if (profileRepostsList.any { it.id == currentMedia.id }) profileRepostsList else profilePostsList
        val mediaList = if (isPic) listOf(currentMedia) else activeMediaList
        val initialIdx = if (isPic) 0 else activeMediaList.indexOf(currentMedia).coerceAtLeast(0)
        val toggleProfilePicLikeAction: () -> Unit = toggle@{
            if (!isViewingPeep || !canViewerSeeViewedAvatar) return@toggle
            val prevLiked = profilePicLikedByMe
            val prevCount = profilePicLikesCount
            val nowLiked = !prevLiked
            profilePicLikedByMe = nowLiked
            profilePicLikesCount = if (nowLiked) prevCount + 1 else (prevCount - 1).coerceAtLeast(0)
            coroutineScope.launch {
                val res = if (nowLiked) {
                    com.example.network.ProfilePrivacyAndLikesApi.likeProfilePicture(
                        profileId = viewedProfileOwnerId,
                        likerId = profile.id
                    )
                } else {
                    com.example.network.ProfilePrivacyAndLikesApi.unlikeProfilePicture(
                        profileId = viewedProfileOwnerId,
                        likerId = profile.id
                    )
                }
                res.onFailure { err ->
                    profilePicLikedByMe = prevLiked
                    profilePicLikesCount = prevCount
                    Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Could not update like"), Toast.LENGTH_SHORT).show()
                }
            }
        }
        FullScreenMediaViewerModal(
            item = currentMedia,
            items = mediaList,
            initialIndex = initialIdx,
            isLiked = isLiked,
            likesCount = currentLikesCount,
            onToggleLike = {
                if (isPic) {
                    toggleProfilePicLikeAction()
                } else {
                    val nowLiked = !isLiked
                    likedMediaIds = if (nowLiked) likedMediaIds + currentMedia.id else likedMediaIds - currentMedia.id
                    customLikeCounts = customLikeCounts + (
                        currentMedia.id to (if (nowLiked) currentLikesCount + 1 else (currentLikesCount - 1).coerceAtLeast(0))
                    )
                }
            },
            isItemLiked = { item -> if (item.isProfilePicture) profilePicLikedByMe else (item.id in likedMediaIds) },
            getItemLikesCount = { item -> if (item.isProfilePicture) profilePicLikesCount else (customLikeCounts[item.id] ?: item.initialLikesCount) },
            onToggleItemLike = { item ->
                if (item.isProfilePicture) {
                    toggleProfilePicLikeAction()
                } else {
                    val itemLikedNow = item.id !in likedMediaIds
                    val itemCount = customLikeCounts[item.id] ?: item.initialLikesCount
                    likedMediaIds = if (itemLikedNow) likedMediaIds + item.id else likedMediaIds - item.id
                    customLikeCounts = customLikeCounts + (
                        item.id to (if (itemLikedNow) itemCount + 1 else (itemCount - 1).coerceAtLeast(0))
                    )
                }
            },
            onDismiss = { activeViewedMediaItem = null },
            isOwnProfilePicture = !isViewingPeep,
            canShowProfilePicLikes = canViewerSeeViewedAvatar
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
                                MegaAvatar(avatarResName = target.avatarResName, name = target.name, size = 44.dp, isOnline = target.isOnline, ownerId = target.id, isConnectedPeep = target.isAdded)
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
        var editErrorText by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile 💜", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            editErrorText = null
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words
                        ),
                        label = { Text("Full Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = handle,
                        onValueChange = {
                            handle = it
                            editErrorText = null
                        },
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
                        onValueChange = {
                            bio = it
                            editErrorText = null
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        label = { Text("Bio") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!editErrorText.isNullOrBlank()) {
                        Text(
                            text = editErrorText.orEmpty(),
                            color = Color(0xFFDC2626),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("profile_dialog_edit_error")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val effectiveHandle = if (profile.isOwner) {
                            "@${com.example.security.OwnerAccountProtection.OWNER_USERNAME}"
                        } else handle
                        val currentReportedUid = profile.id.trim()
                            .ifBlank { SupabaseClient.currentAuthUserId().orEmpty().trim() }
                        val isBlockedExact = com.example.security.OwnerAccountProtection.isBlockedExactName(name, profile.isOwner)
                        val isBlockedBio = com.example.security.OwnerAccountProtection.isBlockedBioClaim(bio, profile.isOwner)
                        val usernameError = com.example.security.OwnerAccountProtection.validateUsername(effectiveHandle, profile.isOwner)
                        if (usernameError != null) {
                            editErrorText = usernameError
                            android.widget.Toast.makeText(context, usernameError, android.widget.Toast.LENGTH_SHORT).show()
                            if (!profile.isOwner) {
                                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                    com.example.network.SupabaseClient.submitImpersonationReport(
                                        reporterId = "system",
                                        reportedId = currentReportedUid,
                                        attemptedName = name,
                                        attemptedUsername = effectiveHandle,
                                        reason = "Tried name: $name / username: $effectiveHandle"
                                    )
                                }
                            }
                            return@Button
                        }
                        if (isBlockedExact || isBlockedBio || com.example.security.OwnerAccountProtection.isFakeOwnerClaim(name, bio, profile.isOwner)) {
                            val errMsg = if (isBlockedExact) {
                                "This name is reserved for the owner of MegaChat Go!"
                            } else {
                                "This name + bio combination is reserved for the owner of MegaChat Go!"
                            }
                            editErrorText = errMsg
                            android.widget.Toast.makeText(context, errMsg, android.widget.Toast.LENGTH_LONG).show()
                            if (!profile.isOwner) {
                                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                    com.example.network.SupabaseClient.submitImpersonationReport(
                                        reporterId = "system",
                                        reportedId = currentReportedUid,
                                        attemptedName = name,
                                        attemptedUsername = effectiveHandle,
                                        reason = "Tried name: $name / username: $effectiveHandle"
                                    )
                                }
                            }
                            return@Button
                        }
                        editErrorText = null
                        onUpdateProfile(name, effectiveHandle, city, bio)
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

    if (showCoverOptionsDialog && isOwnProfile) {
        val hasCurrentCoverForDialog = (localCoverOverrideUrl ?: profile.coverUrl).trim().isNotBlank()
        AlertDialog(
            onDismissRequest = { showCoverOptionsDialog = false },
            title = { Text("Cover Photo", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showCoverOptionsDialog = false
                                coverGalleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("profile_cover_option_gallery")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = "Gallery",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Gallery", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showCoverOptionsDialog = false
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    launchCoverCamera()
                                } else {
                                    coverCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                            .testTag("profile_cover_option_camera")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = "Camera",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Camera", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                    }

                    if (hasCurrentCoverForDialog) {
                        Surface(
                            color = Color(0xFFEF4444).copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showCoverOptionsDialog = false
                                    localCoverOverrideUrl = ""
                                    onRemoveCoverPhoto()
                                }
                                .testTag("profile_cover_option_remove")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Remove Cover",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    "Remove Cover",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = Color(0xFFEF4444)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCoverOptionsDialog = false }) {
                    Text("Close")
                }
            },
            modifier = Modifier.testTag("profile_cover_options_dialog")
        )
    }

    if (showShareProfileSheet) {
        val context = LocalContext.current
        LaunchedEffect(showShareProfileSheet, profile.id, profile.handle) {
            onRefreshOrEnsureProfileQr()
        }
        val atUsername = ProfileQrCodeHelper.normalizeSingleAtHandle(profile.handle)
        val profileLink = ProfileQrCodeHelper.normalizeProfileQrLink(
            dbLink = profile.profileQrLink,
            fallbackUsername = atUsername
        )
        ModalBottomSheet(
            onDismissRequest = { showShareProfileSheet = false },
            containerColor = Color.Black,
            contentColor = Color.White,
            dragHandle = {
                BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.35f))
            },
            modifier = Modifier.testTag("share_profile_bottom_sheet")
        ) {
            ThreadsStyleProfileQrBottomSheetContent(
                profile = profile,
                displayedName = displayedName,
                atUsername = atUsername,
                profileLink = profileLink,
                onDownloadQr = {
                    coroutineScope.launch {
                        val qrBitmap = ProfileQrCodeHelper.generateThreadsStyleQrPngBitmap(
                            context = context,
                            qrLink = profileLink,
                            username = atUsername,
                            avatarSource = profile.effectiveUploadedAvatar(),
                            displayName = displayedName
                        )
                        val savedUri = ProfileQrCodeHelper.saveQrBitmapToGallery(
                            context = context,
                            bitmap = qrBitmap,
                            username = atUsername
                        )
                        if (savedUri != null) {
                            Toast.makeText(context, "QR code saved to Gallery", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Could not save QR code image", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onScanQr = {
                    showShareProfileSheet = false
                    showCameraScannerDialog = true
                },
                onCopyLink = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    val clip = android.content.ClipData.newPlainText("MegaChat Profile Link", profileLink)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "Profile link copied", Toast.LENGTH_SHORT).show()
                },
                onShareTo = {
                    coroutineScope.launch {
                        val qrBitmap = ProfileQrCodeHelper.generateThreadsStyleQrPngBitmap(
                            context = context,
                            qrLink = profileLink,
                            username = atUsername,
                            avatarSource = profile.effectiveUploadedAvatar(),
                            displayName = displayedName
                        )
                        val shareUri = ProfileQrCodeHelper.createShareableQrPngUri(
                            context = context,
                            bitmap = qrBitmap,
                            username = atUsername
                        )
                        val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            if (shareUri != null) {
                                type = "image/png"
                                putExtra(android.content.Intent.EXTRA_STREAM, shareUri)
                                clipData = android.content.ClipData.newRawUri("MegaChat Profile QR", shareUri)
                                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            } else {
                                type = "text/plain"
                            }
                            putExtra(android.content.Intent.EXTRA_TEXT, profileLink)
                        }
                        context.startActivity(android.content.Intent.createChooser(shareIntent, "Share profile via"))
                    }
                }
            )
        }
    }

    if (showCameraScannerDialog) {
        val context = LocalContext.current
        ProfileQrCameraScannerDialog(
            availablePeeps = allPeeps,
            onDismiss = { showCameraScannerDialog = false },
            onScannedUser = { scannedQrRaw ->
                showCameraScannerDialog = false
                val scannedTarget = ProfileQrCodeHelper.parseScannedProfileTarget(scannedQrRaw)
                val targetUsername = scannedTarget.username?.trimStart('@')?.trim().orEmpty()
                val targetUserId = scannedTarget.userId?.trim().orEmpty()

                if (targetUsername.isBlank() && targetUserId.isBlank()) {
                    Toast.makeText(context, "No profile found related to that qr code", Toast.LENGTH_SHORT).show()
                    return@ProfileQrCameraScannerDialog
                }

                val myUsername = profile.handle.trim().trimStart('@').trim()
                if ((targetUsername.isNotBlank() && targetUsername.equals(myUsername, ignoreCase = true)) ||
                    (targetUserId.isNotBlank() && targetUserId == profile.id)
                ) {
                    Toast.makeText(context, "This is your own profile! 💜", Toast.LENGTH_SHORT).show()
                    return@ProfileQrCameraScannerDialog
                }

                coroutineScope.launch {
                    val remoteProfile = runCatching {
                        when {
                            targetUsername.isNotBlank() -> SupabaseClient.fetchProfileByUsername(targetUsername)
                            targetUserId.isNotBlank() -> SupabaseClient.fetchProfileById(targetUserId)
                            else -> null
                        }
                    }.onFailure { err ->
                        android.util.Log.e("ProfileQrScanner", "QR profile lookup failed", err)
                    }.getOrNull()

                    val cachedPeepFallback = if (remoteProfile == null) {
                        allPeeps.firstOrNull { p ->
                            (targetUserId.isNotBlank() && p.id == targetUserId) ||
                                (targetUsername.isNotBlank() && p.handle.trimStart('@').equals(targetUsername, ignoreCase = true))
                        }
                    } else null

                    if (remoteProfile != null && remoteProfile.id.isNotBlank()) {
                        val resolvedUsername = remoteProfile.username?.trimStart('@')?.trim().orEmpty()
                            .ifBlank { targetUsername }
                        if (resolvedUsername.equals(myUsername, ignoreCase = true) ||
                            (profile.id.isNotBlank() && remoteProfile.id == profile.id)
                        ) {
                            Toast.makeText(context, "This is your own profile! 💜", Toast.LENGTH_SHORT).show()
                            return@launch
                        }
                        val existingPeep = allPeeps.firstOrNull { p ->
                            p.id == remoteProfile.id ||
                                p.handle.trimStart('@').equals(resolvedUsername, ignoreCase = true)
                        }
                        val displayName = remoteProfile.display_name?.ifBlank { null }
                            ?: remoteProfile.full_name?.ifBlank { null }
                            ?: existingPeep?.name
                            ?: resolvedUsername.replaceFirstChar {
                                if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString()
                            }
                        val finalPeep = PeepEntity(
                            id = remoteProfile.id,
                            name = displayName,
                            handle = ProfileQrCodeHelper.normalizeSingleAtHandle(resolvedUsername),
                            city = remoteProfile.location?.ifBlank { null } ?: existingPeep?.city ?: "Botswana",
                            roleBio = remoteProfile.bio?.ifBlank { null } ?: existingPeep?.roleBio ?: "",
                            avatarResName = remoteProfile.avatar_url?.ifBlank { null } ?: existingPeep?.avatarResName ?: "",
                            coverUrl = remoteProfile.cover_url?.ifBlank { null } ?: existingPeep?.coverUrl ?: "",
                            isOnline = remoteProfile.is_online,
                            hasStory = existingPeep?.hasStory ?: false,
                            mutualCount = existingPeep?.mutualCount ?: 0,
                            isAdded = existingPeep?.isAdded ?: false,
                            linkedChatId = existingPeep?.linkedChatId ?: "chat_${remoteProfile.id}",
                            isVerified = remoteProfile.is_verified == true || remoteProfile.verified == true || (existingPeep?.isVerified == true),
                            public_key = remoteProfile.public_key.orEmpty().ifBlank { existingPeep?.public_key.orEmpty() }
                        )
                        internalSelectedPeep = finalPeep
                        onSelectPeep?.invoke(finalPeep)
                    } else if (cachedPeepFallback != null) {
                        internalSelectedPeep = cachedPeepFallback
                        onSelectPeep?.invoke(cachedPeepFallback)
                    } else {
                        Toast.makeText(context, "No profile found related to that qr code", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }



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
fun ProfileStatColumn(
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
fun ThreadsStyleProfileQrBottomSheetContent(
    profile: UserProfileState,
    displayedName: String,
    atUsername: String = ProfileQrCodeHelper.normalizeSingleAtHandle(profile.handle),
    profileLink: String = ProfileQrCodeHelper.normalizeProfileQrLink(profile.profileQrLink, atUsername),
    onDownloadQr: () -> Unit = {},
    onScanQr: () -> Unit = {},
    onCopyLink: () -> Unit = {},
    onShareTo: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Threads-style Black & White QR Card
        Surface(
            color = Color.Black,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("threads_style_qr_card_container")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                // High-contrast White QR on Black background with small center avatar (<= 12% of QR size)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(224.dp)
                ) {
                    GenuineProfileQrCanvas(
                        qrContent = profileLink,
                        dotColor = Color.White,
                        backgroundColor = Color.Black,
                        cutoutRadiusRatio = 0.06f,
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .testTag("profile_genuine_qr_canvas")
                    )

                    // Small Center Profile Picture (26.dp inside 220.dp QR = 11.8% <= 12%) with White border
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(1.5.dp, Color.White, CircleShape)
                            .padding(1.5.dp)
                            .testTag("profile_qr_center_avatar")
                    ) {
                        MegaAvatar(
                            avatarResName = profile.effectiveUploadedAvatar(),
                            name = displayedName,
                            size = 23.dp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                com.example.ui.components.OwnerNameBadge(
                    name = displayedName,
                    isVerified = profile.isOwner || (profile.isVerified && !com.example.viewmodel.MegaViewModel.isVerificationExpired(profile.verifiedUntil)),
                    isOwner = profile.isOwner,
                    handle = atUsername,
                    userId = profile.id,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    badgeSize = 18.dp,
                    horizontalArrangement = Arrangement.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = atUsername,
                    color = Color.White.copy(alpha = 0.76f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("profile_qr_username_text")
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Buttons: Download + Scan
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onDownloadQr,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1C1C1E),
                    contentColor = Color.White
                ),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("download_profile_qr_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = "Download QR",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Download",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Button(
                onClick = onScanQr,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("scan_qr_camera_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = "Scan QR",
                    tint = Color.Black,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Scan",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Rows: Copy link + Share to
        Surface(
            color = Color(0xFF141416),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onCopyLink)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("copy_profile_link_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Link,
                        contentDescription = "Copy link",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Copy link",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = profileLink,
                            color = Color(0xFF9CA3AF),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        tint = Color(0xFF9CA3AF),
                        modifier = Modifier.size(16.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(Color.White.copy(alpha = 0.12f))
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onShareTo)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("share_profile_external_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share to",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Share to",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Share QR image & profile link",
                            color = Color(0xFF9CA3AF),
                            fontSize = 12.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFF9CA3AF),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

/**
 * Full-screen Post Format Style view opened when tapping any tile in the Profile screen's
 * Posts & Media Grid. Displays the post in MegaChat Go Post Format style where the user can
 * Like, Comment, view existing comments, step through posts, and save media to gallery.
 */
@Composable
fun ProfilePostFormatStyleModal(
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
    onEditCommentFromItem: (ViewableMediaItem, String, String) -> Unit = { _, _, _ -> },
    onDeleteCommentFromItem: (ViewableMediaItem, String) -> Unit = { _, _ -> },
    onOpenMentionedPeep: (PeepEntity) -> Unit = {},
    onDeletePostItem: ((ViewableMediaItem) -> Unit)? = null,
    onRepostPost: ((UpdatePostEntity) -> Unit)? = null,
    onAddToStoryFromPost: ((UpdatePostEntity) -> Unit)? = null,
    onDismiss: () -> Unit,
    modalViewModel: com.example.viewmodel.MegaViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val safeItems = if (items.isNotEmpty()) items else return
    var currentIndex by remember(safeItems, initialIndex) {
        mutableIntStateOf(initialIndex.coerceIn(0, safeItems.lastIndex))
    }
    var showReportModalPostSheet by remember { mutableStateOf(false) }
    val currentItem = safeItems[currentIndex.coerceIn(0, safeItems.lastIndex)]
    val isLiked = isItemLiked(currentItem)
    val likesCount = getItemLikesCount(currentItem).coerceAtLeast(0)
    val comments = getItemComments(currentItem)
    var showDeletePostConfirmDialog by remember(currentItem.id) { mutableStateOf(false) }
    var commentFieldValue by remember(currentItem.id) { mutableStateOf(TextFieldValue("")) }
    var mentionSearchQuery by remember(currentItem.id) { mutableStateOf("") }
    var isCaptionExpanded by remember(currentItem.id) { mutableStateOf(false) }
    var savedStatusBanner by remember(currentItem.id) { mutableStateOf<String?>(null) }
    var showFullScreenPostPhoto by remember(currentItem.id) { mutableStateOf(false) }
    var fullScreenInitialPhotoIndex by remember(currentItem.id) { mutableIntStateOf(0) }
    var localLikedCommentState by remember(comments) { mutableStateOf<Map<String, Pair<Boolean, Int>>>(emptyMap()) }
    var editedCommentTexts by remember(currentItem.id) { mutableStateOf(mapOf<String, String>()) }
    var editingComment by remember(currentItem.id) { mutableStateOf<PostCommentItem?>(null) }
    var editDraftText by remember(currentItem.id) { mutableStateOf("") }
    var deletingComment by remember(currentItem.id) { mutableStateOf<PostCommentItem?>(null) }
    val commentInputFocusRequester = remember { FocusRequester() }
    var heartBubbleTrigger by remember { mutableIntStateOf(0) }
    val pulseScale = remember { Animatable(1f) }

    androidx.compose.runtime.LaunchedEffect(currentItem.id) {
        modalViewModel.fetchLikesForPost(currentItem.id)
        modalViewModel.fetchCommentsForPost(currentItem.id)
    }

    androidx.compose.runtime.LaunchedEffect(heartBubbleTrigger) {
        if (heartBubbleTrigger > 0) {
            pulseScale.animateTo(1.45f, spring(dampingRatio = 0.45f, stiffness = 400f))
            pulseScale.animateTo(if (isLiked) 1.25f else 1f, spring(dampingRatio = 0.6f))
        }
    }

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
                            onEditCommentFromItem(currentItem, targetComment.id, trimmed)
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
                                coroutineScope.launch {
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
                                        "Could not save \"${currentItem.title}\""
                                    }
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
                        tonalElevation = 1.dp,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            // Author Header Row (same format as Updates screen MegaPostCard)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 6.dp)
                            ) {
                                val isModalAuthorSelf = currentItem.authorHandle.removePrefix("@")
                                    .equals(userProfile.handle.removePrefix("@"), ignoreCase = true) ||
                                    currentItem.authorName.equals(userProfile.name, ignoreCase = true)
                                val matchedModalAuthor = peeps.firstOrNull { p ->
                                    (currentItem.authorHandle.isNotBlank() && p.handle.removePrefix("@").equals(currentItem.authorHandle.removePrefix("@"), ignoreCase = true)) ||
                                        (currentItem.authorName.isNotBlank() && p.name.equals(currentItem.authorName, ignoreCase = true))
                                }
                                MegaAvatar(
                                    avatarResName = currentItem.authorAvatarResName,
                                    name = currentItem.authorName,
                                    size = 36.dp,
                                    isOnline = if (isModalAuthorSelf) !userProfile.ghostMode else (matchedModalAuthor?.isOnline == true)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    com.example.ui.components.OwnerNameBadge(
                                        name = currentItem.authorName,
                                        isVerified = (matchedModalAuthor?.isOwner == true) || matchedModalAuthor?.isVerified == true || (isModalAuthorSelf && (userProfile.isOwner || (userProfile.isVerified && !com.example.viewmodel.MegaViewModel.isVerificationExpired(userProfile.verifiedUntil)))),
                                        isOwner = (matchedModalAuthor?.isOwner == true) || (isModalAuthorSelf && userProfile.isOwner),
                                        handle = formattedHandle,
                                        userId = matchedModalAuthor?.id,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        badgeSize = 16.dp,
                                        textTestTag = "post_detail_author_name"
                                    )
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
                                            .offset(x = 4.dp)
                                            .testTag("profile_post_more_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MoreVert,
                                            contentDescription = "More post options",
                                            tint = if (com.example.ui.theme.LocalIsDarkTheme.current) Color.White else Color(0xFF5B21B6),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showFormatMoreMenu,
                                        onDismissRequest = { showFormatMoreMenu = false },
                                        modifier = Modifier.testTag("profile_post_menu_dropdown")
                                    ) {
                                        val profileOrbitPlayHandler = com.example.orbit.components.LocalOrbitPlayPostHandler.current
                                        if (profileOrbitPlayHandler != null) {
                                            DropdownMenuItem(
                                                text = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = Icons.Filled.PlayArrow,
                                                            contentDescription = null,
                                                            tint = DeepPurplePrimary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text("Play in Orbit", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                },
                                                onClick = {
                                                    showFormatMoreMenu = false
                                                    profileOrbitPlayHandler(currentItem.id)
                                                },
                                                modifier = Modifier.testTag("profile_post_menu_play_in_orbit")
                                            )
                                        }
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
                                                    isVerified = peeps.find { it.handle.equals(currentItem.authorHandle, ignoreCase = true) }?.isVerified == true,
                                                    likesCount = likesCount,
                                                    commentsCount = comments.size,
                                                    isLiked = isLiked,
                                                    isCommented = currentItem.isCommented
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
                                                    isVerified = peeps.find { it.handle.equals(currentItem.authorHandle, ignoreCase = true) }?.isVerified == true,
                                                    likesCount = likesCount,
                                                    commentsCount = comments.size,
                                                    isLiked = isLiked,
                                                    isCommented = currentItem.isCommented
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
                                        if (onDeletePostItem == null) {
                                            DropdownMenuItem(
                                                text = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Flag,
                                                            contentDescription = null,
                                                            tint = Color(0xFFEF4444),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = "Report post",
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = Color(0xFFEF4444)
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    showFormatMoreMenu = false
                                                    showReportModalPostSheet = true
                                                },
                                                modifier = Modifier.testTag("profile_post_menu_report_post")
                                            )
                                        }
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
                            if (showReportModalPostSheet) {
                                val postEv = remember(currentItem.id, currentItem.caption, currentItem.title) {
                                    kotlinx.serialization.json.buildJsonObject {
                                        put("content_preview", kotlinx.serialization.json.JsonPrimitive(currentItem.caption.ifBlank { currentItem.title }.take(280)))
                                        put("author_name", kotlinx.serialization.json.JsonPrimitive(currentItem.authorName))
                                    }
                                }
                                com.example.ui.components.UniversalReportBottomSheet(
                                    headerLabel = "Report Post",
                                    questionText = "Why are you reporting this post?",
                                    reportType = "post",
                                    reporterId = userProfile.id.ifBlank { SupabaseClient.currentAuthUserId().orEmpty() },
                                    reportedUserId = null,
                                    postId = currentItem.id,
                                    evidence = postEv,
                                    onDismiss = { showReportModalPostSheet = false }
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            val profileMediaItems = remember(currentItem.id, currentItem.imageUri, currentItem.drawableResId, currentItemImages) {
                                if (currentItemImages.isNotEmpty()) {
                                    currentItemImages.map { rawSrc ->
                                        val cleanUrl = rawSrc.trim()
                                        val isVid = cleanUrl.endsWith(".mp4", ignoreCase = true) ||
                                            cleanUrl.contains("megachat_videos", ignoreCase = true)
                                        com.example.data.MediaItem(
                                            url = cleanUrl,
                                            type = if (isVid) "video" else "image"
                                        )
                                    }
                                } else {
                                    val fallbackUrl = currentItem.imageUri.trim().ifBlank {
                                        drawableResIdToName(currentItem.drawableResId)
                                    }
                                    if (fallbackUrl.isNotBlank()) {
                                        val isVid = fallbackUrl.endsWith(".mp4", ignoreCase = true) ||
                                            fallbackUrl.contains("megachat_videos", ignoreCase = true)
                                        listOf(
                                            com.example.data.MediaItem(
                                                url = fallbackUrl,
                                                type = if (isVid) "video" else "image"
                                            )
                                        )
                                    } else {
                                        emptyList()
                                    }
                                }
                            }
                            val hasProfileMedia = profileMediaItems.isNotEmpty()
                            val captionLineLimit = if (hasProfileMedia) 3 else 15

                            // Post Caption / Title in Post Format Style: 3 lines if uploaded with photos/videos, 15 lines if text-only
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
                                var isLongCaption by remember(currentItem.id, captionText, captionLineLimit) {
                                    mutableStateOf(isPostTooLong(captionText, captionLineLimit))
                                }
                                if (isCaptionExpanded && isLongCaption) {
                                    Text(
                                        text = "see less",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepPurplePrimary,
                                        modifier = Modifier
                                            .padding(horizontal = 16.dp, vertical = 2.dp)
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
                                val ambientInternalLinkClick = com.example.ui.components.LocalOnInternalLinkClick.current
                                androidx.compose.foundation.text.ClickableText(
                                    text = annotatedCaption,
                                    maxLines = if (isCaptionExpanded) Int.MAX_VALUE else captionLineLimit,
                                    overflow = if (isCaptionExpanded) androidx.compose.ui.text.style.TextOverflow.Clip else androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp,
                                        color = primaryTextColor
                                    ),
                                    onTextLayout = { layoutResult ->
                                        if (!isCaptionExpanded) {
                                            isLongCaption = layoutResult.hasVisualOverflow ||
                                                layoutResult.didOverflowHeight ||
                                                layoutResult.lineCount > captionLineLimit ||
                                                isPostTooLong(captionText, captionLineLimit)
                                        }
                                    },
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp)
                                        .testTag("profile_post_format_caption"),
                                    onClick = { offset ->
                                        val hitHashtag = annotatedCaption.getStringAnnotations(
                                            tag = "HASHTAG",
                                            start = (offset - 2).coerceAtLeast(0),
                                            end = (offset + 2).coerceAtMost(annotatedCaption.length)
                                        ).firstOrNull()?.item
                                        if (hitHashtag != null) {
                                            ambientInternalLinkClick?.invoke(hitHashtag)
                                            return@ClickableText
                                        }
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
                                            .padding(horizontal = 16.dp, vertical = 2.dp)
                                            .clickable { isCaptionExpanded = true }
                                            .testTag("post_detail_see_more")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Shared PostMediaContainer format (0.dp horizontal padding + 24.dp rounded corners) matching Feed & PostDetail
                            if (profileMediaItems.isNotEmpty()) {
                                com.example.ui.components.PostMediaCarousel(
                                    mediaItems = profileMediaItems,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_post_format_photo"),
                                    onPhotoClick = { page ->
                                        fullScreenInitialPhotoIndex = page
                                        showFullScreenPostPhoto = true
                                    },
                                    onVideoClick = {
                                        fullScreenInitialPhotoIndex = 0
                                        showFullScreenPostPhoto = true
                                    },
                                    showDotsInternal = true
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Like & Comment Action Bar in Post Format Style (RIGHT-aligned like Updates & PostDetail)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Surface(
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable {
                                            heartBubbleTrigger++
                                            onToggleItemLike(currentItem)
                                        }
                                        .testTag("viewer_like_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.testTag("post_detail_like_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                                    contentDescription = "Like Post",
                                                    tint = if (isLiked) Color(0xFFEF4444) else if (com.example.ui.theme.LocalIsDarkTheme.current) Color.White else Color(0xFF5B21B6),
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .scale(pulseScale.value)
                                                )
                                                LiveHeartBubblesEffect(
                                                    trigger = heartBubbleTrigger,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = if (likesCount == 1) "1 Like" else "${likesCount.coerceAtLeast(0)} Likes",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isLiked) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                            imageVector = if (currentItem.isCommented) Icons.Filled.ChatBubble else Icons.Filled.ChatBubbleOutline,
                                            contentDescription = "Comments",
                                            tint = if (currentItem.isCommented) Color(0xFF1D9BF0) else if (com.example.ui.theme.LocalIsDarkTheme.current) Color.White else Color(0xFF5B21B6),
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
                    val isOwnComment = (comment.userId.isNotBlank() && comment.userId == userProfile.id) ||
                        comment.authorName.equals(userProfile.name, ignoreCase = true) ||
                        normalizedCommentHandle.equals(normalizedOwnHandle, ignoreCase = true)
                    val matchedCommentPeep = peeps.firstOrNull { p ->
                        (comment.userId.isNotBlank() && p.id == comment.userId) ||
                            (comment.authorHandle.isNotBlank() && p.handle.removePrefix("@").equals(comment.authorHandle.removePrefix("@"), ignoreCase = true)) ||
                            (comment.authorName.isNotBlank() && p.name.equals(comment.authorName, ignoreCase = true))
                    }
                    val isCommentAuthorOnline = if (isOwnComment) !userProfile.ghostMode else (matchedCommentPeep?.isOnline == true)
                    val likeOverride = localLikedCommentState[comment.id]
                    val isCommentLiked = likeOverride?.first ?: comment.isLiked
                    val commentLikesTotal = (likeOverride?.second ?: comment.likesCount).coerceAtLeast(0)
                    val displayedCommentText = editedCommentTexts[comment.id] ?: comment.text
                    val toggleModalCommentLike = {
                        val nextLiked = !isCommentLiked
                        val nextCount = (commentLikesTotal + if (nextLiked) 1 else -1).coerceAtLeast(0)
                        localLikedCommentState = localLikedCommentState + (comment.id to (nextLiked to nextCount))
                        modalViewModel.toggleLikeCommentOnPost(currentItem.id, comment.id)
                    }

                    val badgeDir = com.example.ui.components.LocalMegaChatBadgeDirectory.current
                    val isCommentAuthorOwner = (isOwnComment && userProfile.isOwner) ||
                        matchedCommentPeep?.isOwner == true ||
                        com.example.ui.components.isOwnerIdentity(
                            name = comment.authorName,
                            handle = comment.authorHandle,
                            userId = comment.userId,
                            directory = badgeDir
                        )
                    val isDarkViewer = userProfile.isDarkMode || com.example.ui.theme.LocalIsDarkTheme.current
                    val commentBubblePrimaryText = when {
                        !isCommentAuthorOwner -> primaryTextColor
                        isOwnComment || isDarkViewer -> Color.White
                        else -> Color(0xFF1A0736)
                    }
                    val commentBubbleSecondaryText = when {
                        !isCommentAuthorOwner -> secondaryTextColor
                        isOwnComment || isDarkViewer -> Color.White.copy(alpha = 0.78f)
                        else -> Color(0xFF4C1D95).copy(alpha = 0.80f)
                    }
                    val commentBubbleMentionColor = when {
                        !isCommentAuthorOwner -> DeepPurplePrimary
                        isOwnComment || isDarkViewer -> Color(0xFFE9D5FF)
                        else -> DeepPurplePrimary
                    }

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
                            .pointerInput(comment.id, isOwnComment, displayedCommentText, isCommentLiked, commentLikesTotal) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (!isOwnComment) {
                                            toggleModalCommentLike()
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
                            isOnline = isCommentAuthorOnline
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        val modalCommentBubbleSpec = remember(comment.bubbleStyle, isCommentAuthorOwner) {
                            com.example.ui.theme.MegaAppearanceCatalog.resolveDisplayCommentBubble(
                                commentBubbleStyle = comment.bubbleStyle,
                                isAuthorOwner = isCommentAuthorOwner
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    when {
                                        modalCommentBubbleSpec.tier != com.example.ui.theme.AppearanceTier.FREE &&
                                            modalCommentBubbleSpec.id != com.example.ui.theme.MegaAppearanceCatalog.OWNER_DEFAULT_COMMENT_BUBBLE_ID -> {
                                            Modifier.megaStyledCommentBubble(
                                                spec = modalCommentBubbleSpec,
                                                isDarkMode = isDarkViewer
                                            )
                                        }
                                        isCommentAuthorOwner -> {
                                            ownerSpiderWebBubbleModifier(
                                                isMine = isOwnComment,
                                                isDarkMode = isDarkViewer,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        }
                                        else -> Modifier
                                    }
                                )
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (isCommentAuthorOwner) Modifier.padding(end = 16.dp) else Modifier)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        com.example.ui.components.OwnerNameBadge(
                                            name = comment.authorName,
                                            isVerified = comment.isVerified,
                                            isOwner = isCommentAuthorOwner,
                                            handle = comment.authorHandle,
                                            userId = comment.userId,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = commentBubblePrimaryText,
                                            badgeSize = 14.dp,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        val relativeModalCommentTime = SupabaseClient.formatRelativeTimeFromEpoch(comment.createdAt)
                                            .ifBlank { SupabaseClient.formatSupabasePostTime(comment.timeAgo) }
                                            .ifBlank { comment.timeAgo.ifBlank { "Just now" } }
                                        Text(
                                            text = relativeModalCommentTime,
                                            fontSize = 11.sp,
                                            color = commentBubbleSecondaryText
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
                                                tint = if (isCommentAuthorOwner && (isOwnComment || isDarkViewer)) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else {
                                        CommentHeartLikeButton(
                                            isLiked = isCommentLiked,
                                            likesCount = commentLikesTotal,
                                            onLikeClick = toggleModalCommentLike,
                                            testTagPrefix = comment.id,
                                            purpleColor = if (isCommentAuthorOwner && isDarkViewer) Color(0xFFE9D5FF) else DeepPurplePrimary,
                                            unlikedColor = if (isCommentAuthorOwner) commentBubbleSecondaryText else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                val annotatedComment = remember(displayedCommentText, commentBubblePrimaryText, commentBubbleMentionColor, isCommentAuthorOwner, isOwnComment, isDarkViewer) {
                                    buildHighlightedPostText(
                                        text = displayedCommentText,
                                        baseColor = commentBubblePrimaryText,
                                        highlightColor = commentBubbleMentionColor,
                                        isOwn = isCommentAuthorOwner && (isOwnComment || isDarkViewer)
                                    )
                                }
                                val commentMentionedHandles = remember(displayedCommentText) {
                                    extractMentionedHandlesFromText(displayedCommentText)
                                }
                                val ambientInternalLinkClick = com.example.ui.components.LocalOnInternalLinkClick.current
                                val ambientMentionClick = com.example.ui.components.LocalOnMentionClick.current
                                androidx.compose.foundation.text.ClickableText(
                                    text = annotatedComment,
                                    style = TextStyle(
                                        fontSize = 13.5.sp,
                                        lineHeight = 18.sp,
                                        color = commentBubblePrimaryText
                                    ),
                                    modifier = Modifier.testTag("post_comment_text_${comment.id}"),
                                    onClick = { offset ->
                                        val hitUrl = annotatedComment.getStringAnnotations(
                                            tag = "URL",
                                            start = (offset - 1).coerceAtLeast(0),
                                            end = (offset + 1).coerceAtMost(annotatedComment.length)
                                        ).firstOrNull()?.item
                                        if (hitUrl != null) {
                                            com.example.ui.components.handleMegaChatLinkClick(
                                                rawUrl = hitUrl,
                                                context = context,
                                                onInternalLinkClick = ambientInternalLinkClick,
                                                onMentionClick = ambientMentionClick
                                            )
                                            return@ClickableText
                                        }
                                        val hitHashtag = annotatedComment.getStringAnnotations(
                                            tag = "HASHTAG",
                                            start = (offset - 2).coerceAtLeast(0),
                                            end = (offset + 2).coerceAtMost(annotatedComment.length)
                                        ).firstOrNull()?.item
                                        if (hitHashtag != null) {
                                            ambientInternalLinkClick?.invoke(hitHashtag)
                                            return@ClickableText
                                        }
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
                                        if (hitToken != null) {
                                            val cleanTarget = hitToken.removePrefix("@").lowercase()
                                            val matchedPeep = mentionSourcePeeps.firstOrNull {
                                                it.handle.removePrefix("@").lowercase() == cleanTarget ||
                                                    it.name.lowercase().replace(" ", "_") == cleanTarget ||
                                                    it.name.lowercase().contains(cleanTarget)
                                            }
                                            if (matchedPeep != null) {
                                                onOpenMentionedPeep(matchedPeep)
                                            } else {
                                                ambientMentionClick?.invoke(hitToken)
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
                                                    color = if (isCommentAuthorOwner && (isOwnComment || isDarkViewer)) Color.White.copy(alpha = 0.16f) else SoftPurpleTint,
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
                                                        color = commentBubbleMentionColor,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (isCommentAuthorOwner) {
                                Text(
                                    text = "🕷",
                                    fontSize = 10.sp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-4).dp)
                                )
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
    onWireSignupFinalStep: ((android.content.Context, String, String, String, String, String, String, String, String?, (String) -> Unit, (String) -> Unit) -> Unit)? = null,
    onUploadAvatar: (suspend (android.content.Context, Uri) -> String?)? = null,
    onSelectCountry: ((String, String, String, Boolean) -> Unit)? = null,
    onWireLogin: ((Context, String, String, (Profile) -> Unit, (String) -> Unit) -> Unit)? = null,
    onStartChatting: (() -> Unit)? = null,
    ownerBypass: Boolean = false,
    onCheckMaintenanceBeforeSignIn: (suspend () -> Boolean)? = null,
    onCheckMaintenanceBeforeSignUp: (suspend () -> Boolean)? = null,
    initialIdentifier: String = "",
    infoMessage: String? = null,
    onCancel: () -> Unit
) {
    var showSignUpOnboarding by rememberSaveable { mutableStateOf(false) }
    val authContext = androidx.compose.ui.platform.LocalContext.current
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
                    if (onWireSignupFinalStep == null) {
                        val formattedHandle = if (finalHandle.startsWith("@")) finalHandle else "@$finalHandle"
                        onCreateNewAccount?.invoke(finalName, formattedHandle, finalEmail, finalLocation, finalBio, selectedAvatar)
                        onCompleteAuth(finalEmail, finalName, finalBio, selectedAvatar)
                    }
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
                onOpenSignUp = {
                    if (ownerBypass) {
                        android.widget.Toast.makeText(
                            authContext,
                            "MegaChat Go is under maintenance",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    } else {
                        showSignUpOnboarding = true
                    }
                },
                onWireLogin = onWireLogin,
                onCheckMaintenanceBeforeSignIn = onCheckMaintenanceBeforeSignIn,
                onCheckMaintenanceBeforeSignUp = onCheckMaintenanceBeforeSignUp,
                initialIdentifier = initialIdentifier,
                infoMessage = infoMessage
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
    onCheckMaintenanceBeforeSignIn: (suspend () -> Boolean)? = null,
    onCheckMaintenanceBeforeSignUp: (suspend () -> Boolean)? = null,
    initialIdentifier: String = "",
    infoMessage: String? = null,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var emailOrUsername by remember(initialIdentifier) { mutableStateOf(initialIdentifier) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetFeedbackBanner by remember(infoMessage) { mutableStateOf(infoMessage) }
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
            val msg = "Check your Internet connection and try again"
            resetFeedbackBanner = msg
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            return
        }

        isLoading = true
        resetFeedbackBanner = null

        coroutineScope.launch {
            try {
                if (onCheckMaintenanceBeforeSignIn != null) {
                    val allowed = onCheckMaintenanceBeforeSignIn()
                    if (!allowed) {
                        isLoading = false
                        return@launch
                    }
                }
                val cleanEmail = input

                // NOW SIGN IN WITH EMAIL + PASSWORD (NOT signUp!)
                if (onWireLogin != null) {
                    onWireLogin(
                        context,
                        cleanEmail,
                        passwordValue,
                        { profile ->
                            Log.d("MEGA_LOGIN", "✅ SIGNED IN: ${profile.email}")
                            isLoading = false
                        },
                        { errorMsg ->
                            Log.w("MEGA_LOGIN", "Sign in failed: $errorMsg")
                            val failMsg = SupabaseClient.sanitizeAuthErrorMessageForUi(
                                errorMsg,
                                "Check your Internet connection and try again"
                            )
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
                        if (user == null ||
                            user.id.isBlank() ||
                            user.email.isNullOrBlank() ||
                            SupabaseClient.isAnonymousAuthSession(user)
                        ) {
                            runCatching { SupabaseClient.clearActiveSession(context) }
                            runCatching { SupabaseClient.auth.signOut() }
                            val msg = "Anonymous sign-in is not allowed. Please sign in with a registered account."
                            resetFeedbackBanner = msg
                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                            isLoading = false
                            return@launch
                        }

                        val uid = user.id.trim()
                        val userEmail = user.email.trim().lowercase()
                        val profile = when (val lookup = SupabaseClient.fetchExistingDatabaseProfileForSignIn(uid, userEmail)) {
                            is SupabaseClient.ProfileLookupResult.Found -> lookup.profile
                            is SupabaseClient.ProfileLookupResult.NotFound -> {
                                runCatching { SupabaseClient.clearActiveSession(context) }
                                runCatching { SupabaseClient.auth.signOut() }
                                val msg = "No account found. Please create an account first."
                                resetFeedbackBanner = msg
                                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                                isLoading = false
                                return@launch
                            }
                            is SupabaseClient.ProfileLookupResult.Error -> {
                                runCatching { SupabaseClient.clearActiveSession(context) }
                                runCatching { SupabaseClient.auth.signOut() }
                                val msg = lookup.message
                                resetFeedbackBanner = msg
                                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                                isLoading = false
                                return@launch
                            }
                        }

                        if (profile.is_deleted == true) {
                            runCatching { SupabaseClient.clearActiveSession(context) }
                            runCatching { SupabaseClient.auth.signOut() }
                            val msg = "This account is unavailable."
                            resetFeedbackBanner = msg
                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                            isLoading = false
                            return@launch
                        }

                        if (com.example.network.OfficialChannelApi.isOfficialAccount(profile.is_official, profile.username)) {
                            runCatching { SupabaseClient.clearActiveSession(context) }
                            runCatching { SupabaseClient.auth.signOut() }
                            val msg = "This account cannot be used to sign in"
                            resetFeedbackBanner = msg
                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                            isLoading = false
                            return@launch
                        }

                        if (profile.is_owner != true && com.example.security.ModerationConstants.isUserActivelyBanned(
                                isBanned = profile.is_banned,
                                bannedUntil = profile.banned_until
                            )
                        ) {
                            runCatching { SupabaseClient.clearActiveSession(context) }
                            runCatching { SupabaseClient.auth.signOut() }
                            val banDisplay = com.example.security.ModerationConstants.formatBannedUntilDisplay(profile.banned_until)
                            val msg = "Your account is $banDisplay."
                            resetFeedbackBanner = msg
                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                            isLoading = false
                            return@launch
                        }

                        Log.d("MEGA_LOGIN", "✅ SIGNED IN WITH DATABASE PROFILE: $userEmail (${profile.id})")
                        isLoading = false
                        SupabaseClient.savePushToken(
                            context = context.applicationContext,
                            overrideUserId = profile.id,
                            source = "email_login"
                        )
                        onLoginSuccess(cleanEmail)
                    } catch (e: Exception) {
                        val failMsg = SupabaseClient.sanitizeAuthErrorForUi(
                            e,
                            "Check your Internet connection and try again"
                        )
                        Log.w("MEGA_LOGIN", "Sign in failed: ${e.message}", e)
                        resetFeedbackBanner = failMsg
                        android.widget.Toast.makeText(context, failMsg, android.widget.Toast.LENGTH_LONG).show()
                        isLoading = false
                    }
                }
            } catch (err: Exception) {
                val failMsg = SupabaseClient.sanitizeAuthErrorForUi(
                    err,
                    "Check your Internet connection and try again"
                )
                Log.w("MEGA_LOGIN", "Error: ${err.message}", err)
                resetFeedbackBanner = failMsg
                android.widget.Toast.makeText(context, failMsg, android.widget.Toast.LENGTH_LONG).show()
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
                            .clickable {
                                if (onCheckMaintenanceBeforeSignUp != null) {
                                    coroutineScope.launch {
                                        val allowed = onCheckMaintenanceBeforeSignUp()
                                        if (allowed) {
                                            onOpenSignUp()
                                        }
                                    }
                                } else {
                                    onOpenSignUp()
                                }
                            }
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
        ForgotPasswordResetSheet(
            initialEmail = emailOrUsername,
            onDismiss = { showForgotPasswordDialog = false }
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
fun UnavailableAccountProfileScreen(
    isDarkMode: Boolean,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val bgColor = if (isDarkMode) Color(0xFF0E081A) else MaterialTheme.colorScheme.background
    val textColor = if (isDarkMode) Color.White else MaterialTheme.colorScheme.onBackground
    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("unavailable_account_screen")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .testTag("unavailable_account_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = DeepPurplePrimary
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(DeepPurplePrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PersonOff,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    text = "This account is unavailable",
                    color = textColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("unavailable_account_text")
                )
            }
        }
    }
}



