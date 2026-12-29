package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.derivedStateOf
import com.example.data.allMedia
import com.example.ui.components.VideoPlayer
import com.example.ui.components.CommentHeartLikeButton
import com.example.ui.components.megaStyledCommentBubble
import androidx.navigation.NavHostController
import com.example.MegaNavRoutes
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Brush
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.example.ui.components.ZoomableMediaBox
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.R
import com.example.data.ActivityNotificationItem
import com.example.data.ActivityNotificationType
import com.example.data.AudiencePrivacyOption
import com.example.data.ChannelEntity
import com.example.data.PeepEntity
import com.example.data.PostCommentItem
import com.example.data.allMedia
import com.example.data.SavedAccount
import com.example.data.StoryEntity
import com.example.data.StoryTextStyle
import com.example.data.StoryVisualEffect
import com.example.data.UpdatePostEntity
import com.example.data.UserProfileState
import com.example.viewmodel.MegaViewModel
import com.example.ui.components.MegaAvatar
import com.example.ui.components.resolveDrawableId
import com.example.ui.components.resolveVisibleProfileAvatar
import android.content.Intent
import androidx.compose.ui.text.style.TextDecoration
import com.example.ui.theme.DeepPurpleVerified
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.SoftPurpleTint
import com.example.ui.components.LiveHeartBubblesEffect
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.components.InstagramLikeButton
import com.example.network.LiveStreamRow
import com.example.network.SupabaseClient

fun buildHighlightedPostText(
    text: String,
    baseColor: Color,
    highlightColor: Color = Color(0xFF3B82F6),
    isOwn: Boolean = false,
    formatMarkdown: Boolean = true
): AnnotatedString {
    val linkColor = if (isOwn) Color(0xFFE9D5FF) else DeepPurplePrimary
    val hashtagColor = if (isOwn) Color(0xFF93C5FD) else Color(0xFF3B82F6)
    if (formatMarkdown) {
        return com.example.ui.components.buildMegaRichAnnotatedText(
            text = text,
            baseColor = baseColor,
            linkColor = linkColor,
            mentionColor = highlightColor,
            mentionFontWeight = FontWeight.Medium,
            hashtagColor = hashtagColor,
            useLinkAnnotations = false,
            emitClickableCombinedTag = true
        )
    }
    val urlRegex = Regex("""(https?://[^\s]+|www\.[^\s]+|megachat(?:-?go)?://[^\s]+|megachat-go\.vercel\.app/[^\s]+|thamisohaneul\.github\.io/megachat-go/orbit[^\s]*|/(?:post|user|profile|wave|join|live|orbit|story|chat|messages|p|s|share)/[^\s]+|/@[A-Za-z0-9_.]+)""")
    val tokenRegex = Regex("""(https?://[^\s]+|www\.[^\s]+|megachat(?:-?go)?://[^\s]+|megachat-go\.vercel\.app/[^\s]+|thamisohaneul\.github\.io/megachat-go/orbit[^\s]*|/(?:post|user|profile|wave|join|live|orbit|story|chat|messages|p|s|share)/[^\s]+|/@[A-Za-z0-9_.]+|@[A-Za-z0-9_.]+|#[A-Za-z0-9_.]+)""")

    return buildAnnotatedString {
        var lastIndex = 0
        for (match in tokenRegex.findAll(text)) {
            if (match.range.first > lastIndex) {
                withStyle(style = SpanStyle(color = baseColor)) {
                    append(text.substring(lastIndex, match.range.first))
                }
            }
            val rawToken = match.value
            val (token, trailingPunct) = com.example.ui.components.stripTrailingUrlPunctuation(rawToken)
            val isUrl = urlRegex.matches(token) || token.startsWith("/")
            val isUserMention = !isUrl && token.startsWith("@") &&
                token.length > 1 &&
                !token.equals("@highlight", ignoreCase = true)

            if (isUrl && token.isNotBlank()) {
                pushStringAnnotation(tag = "URL", annotation = token)
                pushStringAnnotation(tag = "CLICKABLE", annotation = "URL:$token")
                withStyle(
                    style = SpanStyle(
                        color = linkColor,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline
                    )
                ) {
                    append(token)
                }
                pop()
                pop()
                if (trailingPunct.isNotEmpty()) {
                    withStyle(style = SpanStyle(color = baseColor)) { append(trailingPunct) }
                }
            } else if (isUserMention) {
                pushStringAnnotation(tag = "MENTION", annotation = token)
                pushStringAnnotation(tag = "MENTION_HANDLE", annotation = token)
                pushStringAnnotation(tag = "CLICKABLE", annotation = "MENTION:$token")
                withStyle(
                    style = SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.Medium
                    )
                ) {
                    append(token)
                }
                pop()
                pop()
                pop()
                if (trailingPunct.isNotEmpty()) {
                    withStyle(style = SpanStyle(color = baseColor)) { append(trailingPunct) }
                }
            } else if (token.startsWith("#") && token.length > 1) {
                pushStringAnnotation(tag = "HASHTAG", annotation = token)
                pushStringAnnotation(tag = "CLICKABLE", annotation = "HASHTAG:$token")
                withStyle(
                    style = SpanStyle(
                        color = if (isOwn) Color(0xFF93C5FD) else Color(0xFF3B82F6),
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append(token)
                }
                pop()
                pop()
                if (trailingPunct.isNotEmpty()) {
                    withStyle(style = SpanStyle(color = baseColor)) { append(trailingPunct) }
                }
            } else {
                withStyle(
                    style = SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append(rawToken)
                }
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < text.length) {
            withStyle(style = SpanStyle(color = baseColor)) {
                append(text.substring(lastIndex))
            }
        }
    }
}

fun extractMentionedHandlesFromText(text: String): List<String> {
    val regex = Regex("@([A-Za-z0-9_.]+)")
    return regex.findAll(text)
        .map { "@" + it.groupValues[1] }
        .filterNot { it.equals("@highlight", ignoreCase = true) }
        .distinct()
        .toList()
}

suspend fun savePostPhotoToGallery(context: Context, imageResName: String, postId: String, index: Int = 0): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val fileName = "MegaChatGo_${postId}_${index}_${System.currentTimeMillis()}.jpg"
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/MegaChatGo")
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues) ?: return@withContext false

        val loader = context.imageLoader
        val request = ImageRequest.Builder(context)
            .data(if (isCustomImageUri(imageResName)) imageResName else resolveDrawableId(imageResName))
            .allowHardware(false)
            .build()

        val result = loader.execute(request)
        if (result is SuccessResult) {
            val bitmap = (result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                ?: return@withContext false
            resolver.openOutputStream(uri)?.use { outStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, outStream)
                outStream.flush()
            }
            true
        } else {
            false
        }
    } catch (e: Exception) {
        android.util.Log.e("SaveToGallery", "Failed to save photo $index: ${e.message}")
        false
    }
}

class DeepPurpleMentionVisualTransformation(
    private val baseColor: Color,
    private val highlightColor: Color = DeepPurplePrimary
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val annotated = buildHighlightedPostText(
            text = text.text,
            baseColor = baseColor,
            highlightColor = highlightColor,
            formatMarkdown = false
        )
        return TransformedText(annotated, OffsetMapping.Identity)
    }
}

fun parsePostImageList(imageResName: String): List<String> {
    return imageResName.split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() }
}

fun estimatePostLineCount(text: String, charsPerLine: Int = 52): Int {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return 0
    return trimmed.lines().sumOf { line ->
        if (line.isEmpty()) 1 else ((line.length - 1) / charsPerLine) + 1
    }
}

fun isPostTooLong(text: String, limit: Int): Boolean {
    return text.lines().size > limit || estimatePostLineCount(text, charsPerLine = 52) > limit
}

fun isPostMoreThanFifteenLines(text: String): Boolean {
    return isPostTooLong(text, 15)
}

fun isCustomImageUri(source: String): Boolean {
    val clean = source.trim()
    return clean.startsWith("content://") ||
        clean.startsWith("file://") ||
        clean.startsWith("http://") ||
        clean.startsWith("https://")
}

fun copyPostTextToClipboard(context: Context, text: String) {
    if (text.isBlank()) return
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText("MegaChat Go Post", text)
        clipboard?.setPrimaryClip(clip)
    }
    runCatching {
        Toast.makeText(context, "Copied post text to clipboard", Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenPostImagesDialog(
    postId: String,
    contentText: String,
    imageResName: String,
    initialPage: Int = 0,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val imageList = remember(imageResName) {
        parsePostImageList(imageResName).filter {
            resolveDrawableId(it) != null || isCustomImageUri(it)
        }.ifEmpty {
            if (imageResName.isNotBlank()) listOf(imageResName.trim()) else emptyList()
        }
    }
    val safeInitialPage = initialPage.coerceIn(0, (imageList.size - 1).coerceAtLeast(0))
    val fullScreenPagerState = rememberPagerState(
        initialPage = safeInitialPage,
        pageCount = { imageList.size.coerceAtLeast(1) }
    )
    val coroutineScope = rememberCoroutineScope()
    var gallerySavedFeedback by remember(postId) { mutableStateOf<String?>(null) }
    var isSavingImages by remember(postId) { mutableStateOf(false) }
    var saveProgressText by remember(postId) { mutableStateOf<String?>(null) }
    var showSaveOptionsDropdown by remember(postId) { mutableStateOf(false) }

    val performSaveAllPhotos: () -> Unit = {
        coroutineScope.launch {
            isSavingImages = true
            val total = imageList.size
            var successCount = 0
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                for (i in 0 until total) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        saveProgressText = "Saving ${i + 1}/$total..."
                    }
                    val img = imageList[i]
                    val ok = try {
                        savePostPhotoToGallery(context, img, postId, i)
                    } catch (e: Exception) {
                        false
                    }
                    if (ok) successCount++
                    kotlinx.coroutines.delay(16)
                }
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                isSavingImages = false
                saveProgressText = null
                gallerySavedFeedback = if (total > 1) {
                    "Saved $successCount of $total photos to gallery 📸"
                } else {
                    "Saved photo to gallery 📸"
                }
                Toast.makeText(context, gallerySavedFeedback, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val performSaveCurrentPhoto: () -> Unit = {
        coroutineScope.launch {
            isSavingImages = true
            val currentIdx = fullScreenPagerState.currentPage
            val currentImg = imageList.getOrElse(currentIdx) { imageResName }
            saveProgressText = "Saving photo ${currentIdx + 1}..."
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    savePostPhotoToGallery(context, currentImg, postId, currentIdx)
                } catch (e: Exception) {
                    false
                }
            }
            isSavingImages = false
            saveProgressText = null
            val msg = if (ok) "Saved photo ${currentIdx + 1} to gallery 📸" else "Failed to save photo"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.Black,
            modifier = Modifier
                .fillMaxSize()
                .testTag("post_fullscreen_photo_dialog")
        ) {
            var currentZoomScale by remember { mutableFloatStateOf(1f) }
            LaunchedEffect(fullScreenPagerState.currentPage) {
                currentZoomScale = 1f
            }
            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = fullScreenPagerState,
                    userScrollEnabled = currentZoomScale <= 1.02f,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("post_fullscreen_photo_pager")
                ) { page ->
                    val currentSource = imageList.getOrElse(page) { imageResName }
                    val pageDrawable = resolveDrawableId(currentSource)
                    val pageIsCustomUri = isCustomImageUri(currentSource)

                    ZoomableMediaBox(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("post_fullscreen_photo_page_$page"),
                        onScaleChanged = { newScale ->
                            if (page == fullScreenPagerState.currentPage) {
                                currentZoomScale = newScale
                            }
                        }
                    ) { zoomModifier ->
                        val tagModifier = if (page == fullScreenPagerState.currentPage) {
                            Modifier.testTag("post_fullscreen_photo_image")
                        } else {
                            Modifier
                        }
                        if (pageIsCustomUri) {
                            AsyncImage(
                                model = Uri.parse(currentSource),
                                contentDescription = "$contentText (Photo ${page + 1} of ${imageList.size})",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(zoomModifier)
                                    .then(tagModifier)
                            )
                        } else if (pageDrawable != null) {
                            Image(
                                painter = painterResource(id = pageDrawable),
                                contentDescription = "$contentText (Photo ${page + 1} of ${imageList.size})",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(zoomModifier)
                                    .then(tagModifier)
                            )
                        }
                    }
                }

                // Prev / Next navigation controls for 2 or more images in full screen
                if (imageList.size > 1) {
                    if (fullScreenPagerState.currentPage > 0) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    fullScreenPagerState.animateScrollToPage(
                                        (fullScreenPagerState.currentPage - 1).coerceAtLeast(0)
                                    )
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 12.dp)
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .testTag("post_fullscreen_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous full screen photo",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    if (fullScreenPagerState.currentPage < imageList.lastIndex) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    fullScreenPagerState.animateScrollToPage(
                                        (fullScreenPagerState.currentPage + 1).coerceAtMost(imageList.lastIndex)
                                    )
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 12.dp)
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .testTag("post_fullscreen_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next full screen photo",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                // Top bar with Close, Multi-photo Counter (when 2+ images), & Save to Gallery buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("post_fullscreen_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close full screen photo",
                                tint = Color.White
                            )
                        }

                        if (imageList.size > 1) {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("post_fullscreen_photo_counter")
                            ) {
                                Text(
                                    text = "${fullScreenPagerState.currentPage + 1}/${imageList.size}",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Box {
                        Button(
                            onClick = {
                                if (isSavingImages) return@Button
                                if (imageList.size > 1) {
                                    showSaveOptionsDropdown = true
                                } else {
                                    performSaveCurrentPhoto()
                                }
                            },
                            enabled = !isSavingImages,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("post_fullscreen_download_button")
                        ) {
                            if (isSavingImages) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = saveProgressText ?: "Saving...",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = "Download photo to gallery",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Save to Gallery",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showSaveOptionsDropdown,
                            onDismissRequest = { showSaveOptionsDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Save current photo (${fullScreenPagerState.currentPage + 1}/${imageList.size})",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                onClick = {
                                    showSaveOptionsDropdown = false
                                    performSaveCurrentPhoto()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Save all photos (${imageList.size})",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                onClick = {
                                    showSaveOptionsDropdown = false
                                    performSaveAllPhotos()
                                }
                            )
                        }
                    }
                }

                if (isSavingImages && saveProgressText != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .testTag("post_fullscreen_saving_indicator")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp)
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = DeepPurplePrimary,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = saveProgressText!!,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Bottom swipe indicator dots when post has 2 or more images
                if (imageList.size > 1) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (gallerySavedFeedback != null) 80.dp else 28.dp)
                    ) {
                        Text(
                            text = "Swipe left or right to view photos",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        com.example.ui.components.InstagramDots(
                            totalPages = imageList.size,
                            currentPage = fullScreenPagerState.currentPage,
                            isDarkTheme = true,
                            modifier = Modifier.testTag("post_fullscreen_photo_dots")
                        )
                    }
                }

                if (gallerySavedFeedback != null) {
                    Surface(
                        color = DeepPurplePrimary,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 36.dp)
                            .testTag("post_fullscreen_saved_banner")
                    ) {
                        Text(
                            text = gallerySavedFeedback!!,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

fun insertMentionWithAutoSpace(currentText: String, rawHandle: String): String {
    val cleanHandle = rawHandle.trim().removePrefix("@")
    val lastAtIndex = currentText.lastIndexOf('@')
    val prefix = if (lastAtIndex >= 0) {
        currentText.substring(0, lastAtIndex)
    } else {
        currentText
    }
    val spacedPrefix = when {
        prefix.isEmpty() -> ""
        prefix.endsWith(" ") || prefix.endsWith("\n") -> prefix
        else -> "$prefix "
    }
    return "$spacedPrefix@$cleanHandle "
}

/**
 * Shared Facebook/Updates-style Post Card used on:
 * - Updates Screen
 * - Profile Screen (Posts & Media section, Followers' posts, Peeps' posts)
 * - Live Preview in Create Post Screen
 *
 * Rules:
 * - NO 'Setswana AI' button, NO download icon, NO share icon
 * - Unlimited text when post has NO image
 * - 3 lines of text + clickable "see more" ONLY when the post is uploaded with an image (just like Facebook)
 * - 3 dots menu with: Delete post, Re-post, Add to story
 * - Direct Like & Comment actions
 * - Hashtags (#Lyno_Platforms) and mentions (@peep) highlighted in deep purple
 */

@Composable
fun MegaPostCard(
    post: UpdatePostEntity,
    authorHasStoryRing: Boolean = false,
    authorIsStoryViewed: Boolean = false,
    commentsCountOverride: Int? = null,
    onOpenPost: () -> Unit = {},
    onOpenComments: () -> Unit = onOpenPost,
    onOpenAuthorProfile: (() -> Unit)? = null,
    onOpenAuthorStory: (() -> Unit)? = null,
    onOpenMentionedPeep: ((String) -> Unit)? = null,
    onLike: () -> Unit,
    onDeletePost: (() -> Unit)? = null,
    onRepost: ((UpdatePostEntity) -> Unit)? = null,
    onRepostPost: ((UpdatePostEntity) -> Unit)? = onRepost,
    onAddToStory: ((UpdatePostEntity) -> Unit)? = null,
    storyShareCount: Int = 0,
    onPhotoClick: ((Int) -> Unit)? = null,
    onVideoClick: (() -> Unit)? = null,
    isUpdatesFeed: Boolean = false,
    isAutoplay: Boolean = false,
    currentUserId: String = "",
    currentUserName: String = "",
    currentUserHandle: String = "",
    modifier: Modifier = Modifier,
    cardTestTag: String = "update_post_card_${post.id}"
) {
    val imageList = remember(post.imageResName) {
        parsePostImageList(post.imageResName).filter {
            resolveDrawableId(it) != null || isCustomImageUri(it)
        }
    }
    val postMediaList = remember(post) { post.allMedia() }
    val hasMedia = postMediaList.isNotEmpty()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var isTextExpanded by rememberSaveable(post.id) { mutableStateOf(false) }
    val lineLimit = if (hasMedia) 4 else 15
    var textHasOverflow by remember(post.contentText, hasMedia) {
        mutableStateOf(
            isPostTooLong(post.contentText, lineLimit)
        )
    }
    var showCardFullScreenPhoto by rememberSaveable(post.id) { mutableStateOf(false) }
    var cardFullScreenInitialPage by rememberSaveable(post.id) { mutableIntStateOf(0) }
    var showPostMenu by remember { mutableStateOf(false) }
    var showReportPostSheet by remember { mutableStateOf(false) }
    var pendingMenuAction by remember { mutableStateOf<String?>(null) } // "DELETE", "REPOST", "ADD_TO_STORY"
    var postTextLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var showCopiedFeedback by remember(post.id) { mutableStateOf(false) }
    var heartBubbleTrigger by remember { mutableIntStateOf(0) }

    val copyPostTextAction: () -> Unit = {
        if (post.contentText.isNotBlank()) {
            runCatching { clipboardManager.setText(AnnotatedString(post.contentText)) }
            copyPostTextToClipboard(context, post.contentText)
            showCopiedFeedback = true
        }
    }

    val effectiveCommentsCount = commentsCountOverride ?: post.commentsCount

    if (showCardFullScreenPhoto && hasMedia) {
        FullScreenPostImagesDialog(
            postId = post.id,
            contentText = post.contentText,
            imageResName = post.imageResName,
            initialPage = cardFullScreenInitialPage,
            onDismiss = { showCardFullScreenPhoto = false }
        )
    }

    var isDeleting by remember { mutableStateOf(false) }
    var deleteStatus by remember { mutableStateOf("") }

    if (isDeleting) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Deleting Post", fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    CircularProgressIndicator(color = DeepPurplePrimary)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(deleteStatus, textAlign = TextAlign.Center)
                }
            },
            confirmButton = {},
            dismissButton = {}
        )
    }

    if (pendingMenuAction != null && !isDeleting) {
        val dialogStrings = com.example.data.LocalAppLanguage.current.localizedStrings
        val dialogQuestion = when (pendingMenuAction) {
            "DELETE" -> "Are you sure you want to delete this post ?"
            "REPOST" -> if (post.isRepostedByMe) "Are you sure you want to remove your repost ?" else "Are you sure you want to repost this post ?"
            else -> "Are you sure you want to add this post to your story ?"
        }
        val confirmButtonLabel = when (pendingMenuAction) {
            "DELETE" -> dialogStrings.deleteLabel
            "REPOST" -> if (post.isRepostedByMe) dialogStrings.removeRepostLabel else dialogStrings.repostLabel
            else -> dialogStrings.addToStoryLabel
        }
        AlertDialog(
            onDismissRequest = { pendingMenuAction = null },
            title = {
                Text(
                    text = "Confirm Action",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = dialogQuestion,
                    fontSize = 14.sp,
                    modifier = Modifier.testTag("post_action_confirmation_text_${post.id}")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val action = pendingMenuAction
                        pendingMenuAction = null
                        if (action == "DELETE") {
                            coroutineScope.launch {
                                isDeleting = true
                                deleteStatus = "Deleting post..."
                                try {
                                    val targetOriginalId = post.effectiveOriginalId()
                                    val supabase = com.example.network.SupabaseClient
                                    val updatedViaFrom = supabase.from("posts").update(mapOf("is_deleted" to true)) {
                                        filter { eq("id", targetOriginalId) }
                                    }
                                    val updatedRemote = updatedViaFrom || supabase.update("posts", targetOriginalId, mapOf("is_deleted" to true))
                                    if (updatedRemote || !targetOriginalId.contains("-")) {
                                        deleteStatus = "Post deleted ✅"
                                        delay(350)
                                        onDeletePost?.invoke()
                                    } else {
                                        deleteStatus = "Failed to delete. Try again."
                                        delay(1500)
                                    }
                                } catch (e: Exception) {
                                    deleteStatus = "Failed to delete. Try again."
                                    delay(1500)
                                } finally {
                                    isDeleting = false
                                }
                            }
                        } else if (action == "REPOST") {
                            onRepostPost?.invoke(post)
                        } else if (action == "ADD_TO_STORY") {
                            onAddToStory?.invoke(post)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pendingMenuAction == "DELETE") Color(0xFFEF4444) else DeepPurplePrimary
                    ),
                    modifier = Modifier.testTag("post_action_confirm_yes_${post.id}")
                ) {
                    Text(confirmButtonLabel, color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingMenuAction = null },
                    modifier = Modifier.testTag("post_action_confirm_no_${post.id}")
                ) {
                    Text(dialogStrings.cancelLabel)
                }
            },
            modifier = Modifier.testTag("post_action_confirm_dialog_${post.id}")
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .padding(0.dp)
            .then(
                if (!cardTestTag.startsWith("profile_post_item_")) {
                    Modifier.testTag(cardTestTag)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onOpenPost)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (cardTestTag.startsWith("profile_post_item_")) {
                            Modifier
                                .clickable(onClick = onOpenPost)
                                .testTag(cardTestTag)
                        } else {
                            Modifier
                        }
                    )
            ) {
            if (post.isRepostPointer()) {
                val isOwnRepost = (currentUserId.isNotBlank() && post.repostedByUserId.equals(currentUserId, ignoreCase = true)) ||
                    post.repostedByUserId == "self_user" ||
                    (currentUserName.isNotBlank() && post.repostedByName.equals(currentUserName, ignoreCase = true)) ||
                    post.repostedByName.equals("You", ignoreCase = true)
                val reposterLabel = if (isOwnRepost) "You" else post.repostedByName.ifBlank { "Someone" }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("post_repost_header_${post.id}")
                ) {
                    MegaAvatar(
                        avatarResName = post.repostedByAvatar.ifBlank { post.authorAvatarResName },
                        name = post.repostedByName.ifBlank { reposterLabel },
                        size = 20.dp,
                        isOnline = false
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Repeat,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$reposterLabel reposted • ${post.authorName}'s post",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepPurplePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    val isReposterOwner = com.example.ui.components.isOwnerIdentity(
                        name = post.repostedByName,
                        directory = com.example.ui.components.LocalMegaChatBadgeDirectory.current
                    )
                    if (isReposterOwner) {
                        com.example.ui.components.MegaChatVerifiedAndOwnerBadges(
                            isVerified = true,
                            isOwner = true,
                            badgeSize = 13.dp,
                            leadingSpacing = 4.dp
                        )
                    }
                    if (isOwnRepost && post.repostedByName.isNotBlank() && !post.repostedByName.equals("You", ignoreCase = true)) {
                        Text(
                            text = " · ${post.repostedByName}",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            // Author Row: px-4 start, tighter end padding so 3-dots sits further right
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .then(
                            if (authorHasStoryRing && onOpenAuthorStory != null) {
                                Modifier.clickable(onClick = onOpenAuthorStory)
                            } else if (onOpenAuthorProfile != null) {
                                Modifier.clickable(onClick = onOpenAuthorProfile)
                            } else {
                                Modifier
                            }
                        )
                        .testTag("post_author_account_${post.id}")
                ) {
                    MegaAvatar(
                        avatarResName = post.authorAvatarResName,
                        name = post.authorName,
                        size = 40.dp,
                        isOnline = false,
                        hasStoryRing = authorHasStoryRing,
                        isStoryViewed = authorIsStoryViewed
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (onOpenAuthorProfile != null) {
                                Modifier.clickable(onClick = onOpenAuthorProfile)
                            } else {
                                Modifier
                            }
                        )
                        .testTag("post_author_name_${post.id}")
                ) {
                    com.example.ui.components.OwnerNameBadge(
                        name = post.authorName,
                        isVerified = post.isVerified,
                        handle = post.authorHandle,
                        userId = post.adminId,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        badgeSize = 16.dp,
                        badgeLeadingSpacing = 6.dp
                    )
                    Text(
                        text = "${post.authorHandle} • ${com.example.network.SupabaseClient.formatSupabasePostTime(post.createdAt)}",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        modifier = Modifier.clickable {
                            if (onOpenMentionedPeep != null) {
                                onOpenMentionedPeep(post.authorHandle)
                            } else {
                                onOpenAuthorProfile?.invoke()
                            }
                        }
                    )
                }

                // 3-Dots Menu moved slightly further right toward edge of post
                Box {
                    val topMenuIconColor = if (com.example.ui.theme.LocalIsDarkTheme.current) Color.White else Color(0xFF5B21B6)
                    IconButton(
                        onClick = { showPostMenu = true },
                        modifier = Modifier
                            .size(36.dp)
                            .offset(x = 4.dp)
                            .testTag("post_more_button_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "More post options",
                            tint = topMenuIconColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showPostMenu,
                        onDismissRequest = { showPostMenu = false },
                        modifier = Modifier.testTag("post_menu_dropdown_${post.id}")
                    ) {
                        val localizedPostStrings = com.example.data.LocalAppLanguage.current.localizedStrings
                        val orbitPlayHandler = com.example.orbit.components.LocalOrbitPlayPostHandler.current
                        if (orbitPlayHandler != null) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = Color(0xFF5B21B6),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Play in Orbit",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                },
                                onClick = {
                                    showPostMenu = false
                                    orbitPlayHandler(post.effectiveOriginalId())
                                },
                                modifier = Modifier.testTag("post_menu_play_in_orbit_${post.id}")
                            )
                        }
                        if (onDeletePost != null) {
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
                                        Text(localizedPostStrings.deletePostLabel, color = Color(0xFFEF4444), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                },
                                onClick = {
                                    showPostMenu = false
                                    pendingMenuAction = "DELETE"
                                },
                                modifier = Modifier.testTag("post_menu_delete_${post.id}")
                            )
                        }
                        if (onRepostPost != null) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Repeat,
                                            contentDescription = null,
                                            tint = Color(0xFF5B21B6),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (post.isRepostedByMe) localizedPostStrings.removeRepostLabel else localizedPostStrings.repostLabel,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                },
                                onClick = {
                                    showPostMenu = false
                                    pendingMenuAction = "REPOST"
                                },
                                modifier = Modifier.testTag("post_menu_repost_${post.id}")
                            )
                        }
                        if (onAddToStory != null) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesomeMotion,
                                            contentDescription = null,
                                            tint = Color(0xFF5B21B6),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(localizedPostStrings.addToStoryLabel, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                },
                                onClick = {
                                    showPostMenu = false
                                    pendingMenuAction = "ADD_TO_STORY"
                                },
                                modifier = Modifier.testTag("post_menu_add_to_story_${post.id}")
                            )
                        }

                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Link,
                                        contentDescription = null,
                                        tint = Color(0xFF5B21B6),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(localizedPostStrings.copyLinkLabel, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            },
                            onClick = {
                                showPostMenu = false
                                coroutineScope.launch {
                                    val existing = post.shareLinkId?.trim().orEmpty()
                                    val finalCode = if (com.example.ui.components.PostShareLinkHelper.isValidElevenCharCode(existing)) {
                                        existing
                                    } else {
                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                            com.example.network.SupabaseClient.updatePostShareLinkIdWithRetry(
                                                postId = post.effectiveOriginalId(),
                                                generateCode = { com.example.ui.components.PostShareLinkHelper.generateElevenCharCode() },
                                                maxRetries = 5
                                            )
                                        } ?: com.example.ui.components.PostShareLinkHelper.generateElevenCharCode()
                                    }
                                    com.example.ui.components.SharedPostPreviewCache.primePreview(
                                        context = context,
                                        post = post.copy(shareLinkId = finalCode)
                                    )
                                    val link = com.example.ui.components.PostShareLinkHelper.buildShareUrl(finalCode)
                                    runCatching { clipboardManager.setText(AnnotatedString(link)) }
                                    copyPostTextToClipboard(context, link)
                                    Toast.makeText(context, "Post link copied to clipboard 🔗", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.testTag("post_menu_copy_link_${post.id}")
                        )
                        if (post.contentText.isNotBlank()) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = null,
                                            tint = Color(0xFF5B21B6),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(localizedPostStrings.copyTextLabel, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                },
                                onClick = {
                                    showPostMenu = false
                                    copyPostTextAction()
                                },
                                modifier = Modifier.testTag("post_menu_copy_text_${post.id}")
                            )
                        }
                        val isOwnPostForReport = onDeletePost != null ||
                            (currentUserId.isNotBlank() && post.adminId.equals(currentUserId, ignoreCase = true))
                        if (!isOwnPostForReport) {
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
                                    showPostMenu = false
                                    showReportPostSheet = true
                                },
                                modifier = Modifier.testTag("post_menu_report_${post.id}")
                            )
                        }
                    }
                }
            }

            if (showReportPostSheet) {
                val targetPostId = post.effectiveOriginalId()
                val targetAuthorId = post.adminId.takeIf { it.isNotBlank() }
                val reportEvidence = remember(post.id, post.contentText, post.authorName) {
                    kotlinx.serialization.json.buildJsonObject {
                        put("author_name", kotlinx.serialization.json.JsonPrimitive(post.authorName))
                        put("author_handle", kotlinx.serialization.json.JsonPrimitive(post.authorHandle))
                        put("content_preview", kotlinx.serialization.json.JsonPrimitive(post.contentText.take(280)))
                        put("media_type", kotlinx.serialization.json.JsonPrimitive(post.mediaType.orEmpty().ifBlank { "text" }))
                        put("created_at", kotlinx.serialization.json.JsonPrimitive(post.createdAt.ifBlank { post.timeAgo }))
                    }
                }
                val activeReporterId = currentUserId.ifBlank {
                    com.example.network.SupabaseClient.currentAuthUserId().orEmpty()
                }
                com.example.ui.components.UniversalReportBottomSheet(
                    headerLabel = "Report Post",
                    questionText = "Why are you reporting this post?",
                    reportType = "post",
                    reporterId = activeReporterId,
                    reportedUserId = targetAuthorId,
                    postId = targetPostId,
                    evidence = reportEvidence,
                    onDismiss = { showReportPostSheet = false }
                )
            }

            if (post.contentText.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))

                if (textHasOverflow && isTextExpanded) {
                    Text(
                        text = "see less",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary,
                        modifier = Modifier
                            .padding(start = 16.dp, end = 16.dp, bottom = 4.dp)
                            .clickable { isTextExpanded = false }
                            .testTag("post_see_less_${post.id}")
                    )
                }

                // Post text (3 lines if has image, 15 lines if text-only)
                val maxLinesForPost = if (isTextExpanded) Int.MAX_VALUE else lineLimit
                val annotatedPostText = buildHighlightedPostText(post.contentText, MaterialTheme.colorScheme.onBackground)
                Text(
                    text = annotatedPostText,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    maxLines = maxLinesForPost,
                    overflow = if (isTextExpanded) TextOverflow.Clip else TextOverflow.Ellipsis,
                    onTextLayout = { layoutResult: TextLayoutResult ->
                        postTextLayoutResult = layoutResult
                        if (!isTextExpanded) {
                            textHasOverflow = layoutResult.hasVisualOverflow || layoutResult.didOverflowHeight || layoutResult.lineCount > lineLimit || isPostTooLong(post.contentText, lineLimit)
                        }
                    },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .semantics {
                            onLongClick(label = "Copy post text") {
                                copyPostTextAction()
                                true
                            }
                        }
                        .then(
                            run {
                                val ambientInternalLinkClick = com.example.ui.components.LocalOnInternalLinkClick.current
                                val ambientMentionClick = com.example.ui.components.LocalOnMentionClick.current
                                val hasClickable = annotatedPostText.getStringAnnotations("CLICKABLE", 0, annotatedPostText.length).isNotEmpty()
                                if (hasClickable) {
                                    Modifier.pointerInput(annotatedPostText, onOpenMentionedPeep, ambientInternalLinkClick, ambientMentionClick) {
                                        detectTapGestures(
                                            onTap = { tapPos ->
                                                val layout = postTextLayoutResult
                                                val offset = layout?.getOffsetForPosition(tapPos) ?: 0
                                                val urlMatch = annotatedPostText.getStringAnnotations(
                                                    tag = "URL",
                                                    start = (offset - 1).coerceAtLeast(0),
                                                    end = (offset + 1).coerceAtMost(annotatedPostText.length)
                                                ).firstOrNull()?.item
                                                if (urlMatch != null) {
                                                    com.example.ui.components.handleMegaChatLinkClick(
                                                        rawUrl = urlMatch,
                                                        context = context,
                                                        onInternalLinkClick = ambientInternalLinkClick,
                                                        onMentionClick = onOpenMentionedPeep ?: ambientMentionClick
                                                    )
                                                    return@detectTapGestures
                                                }
                                                val clickedHashtag = annotatedPostText.getStringAnnotations(
                                                    tag = "HASHTAG",
                                                    start = (offset - 1).coerceAtLeast(0),
                                                    end = (offset + 1).coerceAtMost(annotatedPostText.length)
                                                ).firstOrNull()?.item
                                                if (clickedHashtag != null) {
                                                    ambientInternalLinkClick?.invoke(clickedHashtag)
                                                    return@detectTapGestures
                                                }
                                                val clickedMention = annotatedPostText.getStringAnnotations(
                                                    tag = "MENTION",
                                                    start = (offset - 1).coerceAtLeast(0),
                                                    end = (offset + 1).coerceAtMost(annotatedPostText.length)
                                                ).firstOrNull()?.item
                                                if (clickedMention != null) {
                                                    (onOpenMentionedPeep ?: ambientMentionClick)?.invoke(clickedMention)
                                                } else {
                                                    onOpenPost()
                                                }
                                            },
                                            onLongPress = {
                                                copyPostTextAction()
                                            }
                                        )
                                    }
                                } else Modifier
                            }
                        )
                        .testTag("post_text_${post.id}")
                )

                if (textHasOverflow && !isTextExpanded) {
                    Text(
                        text = "see more",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary,
                        modifier = Modifier
                            .padding(start = 16.dp, end = 16.dp, top = 2.dp)
                            .clickable { isTextExpanded = true }
                            .testTag("post_see_more_${post.id}")
                    )
                }
            }
            }

            // Post Media (Photos/Videos Carousel)
            if (hasMedia) {
                val currentPostIsLiked by rememberUpdatedState(post.isLiked)
                val currentPostOnLike by rememberUpdatedState(onLike)
                Spacer(modifier = Modifier.height(10.dp))
                com.example.ui.components.PostMedia(
                    entity = post,
                    modifier = Modifier.fillMaxWidth(),
                    onPhotoClick = onPhotoClick ?: { onOpenPost() },
                    onVideoClick = onVideoClick ?: { onOpenPost() },
                    onDoubleTapLike = {
                        if (!currentPostIsLiked) {
                            currentPostOnLike()
                        }
                    },
                    isUpdatesFeed = isUpdatesFeed,
                    isAutoplay = isAutoplay,
                    showDotsInternal = true
                )
                Spacer(modifier = Modifier.height(6.dp))
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Action Row: Like, Comment, and Repost (Deep Purple filled when reposted, outline when not)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                val isDark = com.example.ui.theme.LocalIsDarkTheme.current
                val commentIconColor = if (post.isCommented) Color(0xFF1D9BF0) else if (isDark) Color.White else Color(0xFF5B21B6)
                val storyIconColor = if (isDark) Color.White else Color(0xFF5B21B6)
                val repostOutlineColor = if (isDark) Color.White else Color(0xFF5B21B6)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InstagramLikeButton(
                            isLiked = post.isLiked,
                            onLikeClick = onLike
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = post.likesCount.coerceAtLeast(0).toString(),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("post_likes_count_${post.id}")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                onClick = onOpenComments
                            )
                            .padding(vertical = 4.dp)
                            .testTag("update_post_comments_button_${post.id}")
                    ) {
                        Icon(
                            imageVector = if (post.isCommented) Icons.Filled.ChatBubble else Icons.Filled.ChatBubbleOutline,
                            contentDescription = "Comments",
                            tint = commentIconColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = effectiveCommentsCount.toString(),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("post_comments_count_${post.id}")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable(
                                enabled = onAddToStory != null,
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                onClick = { onAddToStory?.invoke(post) }
                            )
                            .padding(vertical = 4.dp)
                            .testTag("post_add_to_story_button_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesomeMotion,
                            contentDescription = com.example.data.LocalAppLanguage.current.localizedStrings.addToStoryLabel,
                            tint = storyIconColor,
                            modifier = Modifier.size(22.dp)
                        )
                        if (storyShareCount > 0) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = storyShareCount.toString(),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.testTag("post_add_to_story_count_${post.id}")
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable(
                                enabled = onRepostPost != null,
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                onClick = { onRepostPost?.invoke(post) }
                            )
                            .padding(vertical = 4.dp)
                            .semantics { selected = post.isRepostedByMe }
                            .testTag("post_repost_button_${post.id}")
                    ) {
                        if (post.isRepostedByMe) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurplePrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Repeat,
                                    contentDescription = "Reposted",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Repeat,
                                contentDescription = "Repost",
                                tint = repostOutlineColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = post.repostCount.coerceAtLeast(0).toString(),
                            fontSize = 13.5.sp,
                            fontWeight = if (post.isRepostedByMe) FontWeight.Bold else FontWeight.Medium,
                            color = if (post.isRepostedByMe) DeepPurplePrimary else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("post_repost_count_${post.id}")
                        )
                    }
                }
            }
        }
    }
}

/**
 * MegaChat Go Search Screen:
 * - Top bar with Back arrow and pill-shaped "Search accounts or posts..." input
 * - "Recent" section with "Clear all" action showing accounts registered in Supabase (from `peeps` + `savedAccounts`)
 * - "Recent Posts" section showing a 3-column square photo grid of posts posted in MegaChat Go (`updatePosts`)
 * - Tapping any photo in "Recent Posts" opens `MegaPostDetailScreen` for that post, showing who posted it and allowing comments
 */
@Composable
fun MegaSearchScreen(
    initialSearchQuery: String = "",
    peeps: List<PeepEntity>,
    searchResults: List<PeepEntity> = emptyList(),
    onSearchQueryChange: (String) -> Unit = {},
    savedAccounts: List<SavedAccount> = emptyList(),
    posts: List<UpdatePostEntity>,
    userProfile: UserProfileState = UserProfileState(),
    postComments: Map<String, List<PostCommentItem>> = emptyMap(),
    activeLiveStreams: List<LiveStreamRow> = emptyList(),
    liveOpenOrbits: List<com.example.orbit.OrbitLiveOpenItem> = emptyList(),
    isDataSaverEnabled: Boolean = false,
    onJoinLiveOrbit: ((com.example.orbit.OrbitLiveOpenItem) -> Unit)? = null,
    deletedAccountIds: Set<String> = emptySet(),
    followsPairs: List<Pair<String, String>> = emptyList(),
    channels: List<ChannelEntity> = emptyList(),
    onWaveClick: (ChannelEntity) -> Unit = {},
    onWatchLive: (LiveStreamRow) -> Unit = {},
    onSyncSupabase: () -> Unit = {},
    onAccountClick: (PeepEntity) -> Unit = {},
    onToggleLikePost: (UpdatePostEntity) -> Unit = {},
    onAddCommentToPost: (UpdatePostEntity, String) -> Unit = { _, _ -> },
    onSharePostToChat: (String) -> Unit = {},
    onDeletePost: ((String) -> Unit)? = null,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) {
        onSyncSupabase()
    }
    val searchLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(searchLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                onSyncSupabase()
            }
        }
        searchLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { searchLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var searchQuery by rememberSaveable(initialSearchQuery) { mutableStateOf(initialSearchQuery) }
    var dismissedAccountIds by remember { mutableStateOf(setOf<String>()) }
    var selectedPostIdForDetail by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(initialSearchQuery) {
        if (initialSearchQuery != searchQuery) {
            searchQuery = initialSearchQuery
        }
    }

    val cleanHashtagQuery = searchQuery.trim()
    val isHashtagSearch = cleanHashtagQuery.startsWith("#")

    var remoteHashtagPosts by remember { mutableStateOf<List<UpdatePostEntity>>(emptyList()) }
    LaunchedEffect(cleanHashtagQuery, isHashtagSearch) {
        if (isHashtagSearch && cleanHashtagQuery.length > 1) {
            val remote = SupabaseClient.fetchPostsByHashtag(cleanHashtagQuery)
            if (remote.isNotEmpty()) {
                remoteHashtagPosts = remote
            }
        } else {
            remoteHashtagPosts = emptyList()
        }
    }

    val allHashtagsWithStats = remember(posts, remoteHashtagPosts) {
        val tagCounts = mutableMapOf<String, Int>()
        val tagDisplay = mutableMapOf<String, String>()
        (posts + remoteHashtagPosts).distinctBy { it.id }.forEach { p ->
            val tags = if (p.hashtags.isNotEmpty()) p.hashtags else com.example.ui.components.extractHashtagsFromText(p.contentText)
            tags.forEach { rawTag ->
                val clean = if (rawTag.startsWith("#")) rawTag.trim() else "#${rawTag.trim()}"
                val lower = clean.lowercase()
                tagCounts[lower] = (tagCounts[lower] ?: 0) + 1
                if (!tagDisplay.containsKey(lower)) {
                    tagDisplay[lower] = clean
                }
            }
        }
        tagCounts.map { (lower, count) ->
            val displayTag = tagDisplay[lower] ?: lower
            displayTag to count
        }.sortedByDescending { it.second }
    }

    val matchingHashtagSuggestions = remember(allHashtagsWithStats, cleanHashtagQuery, isHashtagSearch) {
        if (!isHashtagSearch) {
            emptyList()
        } else {
            val prefix = cleanHashtagQuery.lowercase()
            allHashtagsWithStats.filter { (tag, _) ->
                tag.lowercase().startsWith(prefix) || tag.lowercase().contains(prefix)
            }
        }
    }

    fun isAccountDeleted(rawId: String): Boolean {
        val clean = rawId.removePrefix("peep_").trim()
        if (clean.isBlank() || deletedAccountIds.isEmpty()) return false
        return clean in deletedAccountIds || "peep_$clean" in deletedAccountIds || rawId.trim() in deletedAccountIds
    }

    val allSupabaseAccounts = remember(peeps, savedAccounts, userProfile, deletedAccountIds) {
        val merged = mutableListOf<PeepEntity>()
        val seenHandles = mutableSetOf<String>()

        peeps.forEach { peep ->
            if (!isAccountDeleted(peep.id)) {
                val cleanKey = peep.handle.removePrefix("@").trim().lowercase()
                if (cleanKey.isNotBlank() && seenHandles.add(cleanKey)) {
                    merged.add(peep)
                }
            }
        }

        savedAccounts.forEach { acc ->
            if (!isAccountDeleted(acc.id)) {
                val cleanKey = acc.handle.removePrefix("@").trim().lowercase()
                if (cleanKey.isNotBlank() && seenHandles.add(cleanKey)) {
                    merged.add(
                        PeepEntity(
                            id = acc.id,
                            name = acc.name,
                            handle = if (acc.handle.startsWith("@")) acc.handle else "@${acc.handle}",
                            city = acc.city,
                            roleBio = acc.bio.ifBlank { "Registered on MegaChat Go • server" },
                            avatarResName = acc.effectiveUploadedAvatar(),
                            isOnline = false,
                            hasStory = false,
                            mutualCount = 14,
                            isAdded = true,
                            linkedChatId = "chat_${cleanKey}"
                        )
                    )
                }
            }
        }

        merged
    }

    val filteredAccounts = remember(allSupabaseAccounts, searchResults, searchQuery, dismissedAccountIds, deletedAccountIds, isHashtagSearch) {
        if (searchQuery.isBlank() || isHashtagSearch) {
            emptyList()
        } else {
            val localMatches = allSupabaseAccounts
                .filterNot { it.id in dismissedAccountIds || isAccountDeleted(it.id) }
                .filter { acc ->
                    acc.name.contains(searchQuery, ignoreCase = true) ||
                        acc.handle.contains(searchQuery, ignoreCase = true) ||
                        acc.city.contains(searchQuery, ignoreCase = true) ||
                        acc.roleBio.contains(searchQuery, ignoreCase = true)
                }
            (searchResults + localMatches)
                .filterNot { it.id in dismissedAccountIds || isAccountDeleted(it.id) }
                .distinctBy { it.id.removePrefix("peep_") }
                .sortedWith(
                    compareBy<PeepEntity> { acc ->
                        when {
                            acc.isOwner -> 1
                            com.example.ui.theme.MegaPremiumHelper.isPremium(acc) -> 0
                            else -> 2
                        }
                    }.thenBy { it.name.lowercase() }
                )
        }
    }

    val myUid = remember(userProfile.id) {
        userProfile.id.ifBlank { SupabaseClient.auth.currentUserOrNull()?.id.orEmpty() }
            .removePrefix("peep_")
            .trim()
    }
    val followedAuthorIds = remember(followsPairs, peeps, myUid) {
        val fromPairs = if (myUid.isNotBlank()) {
            followsPairs.asSequence()
                .filter { it.first.removePrefix("peep_").equals(myUid, ignoreCase = true) }
                .map { it.second.removePrefix("peep_").trim() }
                .filter { it.isNotBlank() }
                .toSet()
        } else {
            emptySet()
        }
        val fromPeeps = peeps.asSequence()
            .filter { it.isAdded }
            .map { it.id.removePrefix("peep_").trim() }
            .filter { it.isNotBlank() }
            .toSet()
        fromPairs + fromPeeps
    }
    val followedAuthorHandles = remember(peeps, followedAuthorIds) {
        peeps.asSequence()
            .filter { it.isAdded || it.id.removePrefix("peep_").trim() in followedAuthorIds }
            .map { it.handle.removePrefix("@").trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()
    }

    val filteredWaves = remember(channels, searchQuery, isHashtagSearch) {
        if (searchQuery.isBlank() || isHashtagSearch) {
            emptyList()
        } else {
            channels
                .filterNot { it.isDeleted }
                .filter { wave ->
                    wave.name.contains(searchQuery, ignoreCase = true) ||
                        wave.description.contains(searchQuery, ignoreCase = true) ||
                        wave.category.contains(searchQuery, ignoreCase = true)
                }
                .distinctBy { it.id }
                .sortedWith(compareByDescending<ChannelEntity> { it.isVerified }.thenBy { it.name.lowercase() })
        }
    }

    val megaChatPostsWithPhotos = remember(
        posts,
        remoteHashtagPosts,
        searchQuery,
        cleanHashtagQuery,
        isHashtagSearch,
        deletedAccountIds,
        userProfile.id,
        userProfile.handle,
        followedAuthorIds,
        followedAuthorHandles,
        peeps
    ) {
        val selfCleanId = myUid
        val selfCleanHandle = userProfile.handle.removePrefix("@").trim().lowercase()
        val combinedBase = (posts + remoteHashtagPosts).distinctBy { it.id }
        val activePosts = combinedBase
            .filterNot { post -> isAccountDeleted(post.adminId) }
            .filter { post ->
                val postAuthorId = post.adminId.removePrefix("peep_").trim()
                val postAuthorHandle = post.authorHandle.removePrefix("@").trim().lowercase()
                val isOwn = (selfCleanId.isNotBlank() && postAuthorId.equals(selfCleanId, ignoreCase = true)) ||
                    (selfCleanHandle.isNotBlank() && postAuthorHandle.isNotBlank() && postAuthorHandle == selfCleanHandle)
                if (isOwn) {
                    true
                } else {
                    val isPrivateAuthor = SupabaseClient.isProfilePrivateByIdOrHandle(postAuthorId, post.authorHandle)
                    if (!isPrivateAuthor) {
                        true
                    } else {
                        (postAuthorId.isNotBlank() && postAuthorId in followedAuthorIds) ||
                            (postAuthorHandle.isNotBlank() && postAuthorHandle in followedAuthorHandles)
                    }
                }
            }
        if (isHashtagSearch) {
            val tagWithoutHash = cleanHashtagQuery.removePrefix("#").lowercase()
            activePosts.filter { post ->
                val postTags = if (post.hashtags.isNotEmpty()) {
                    post.hashtags
                } else {
                    com.example.ui.components.extractHashtagsFromText(post.contentText)
                }
                if (tagWithoutHash.isEmpty()) {
                    postTags.isNotEmpty()
                } else {
                    postTags.any { tag ->
                        val tClean = tag.trim().removePrefix("#").lowercase()
                        tClean == tagWithoutHash || tClean.contains(tagWithoutHash)
                    } || post.contentText.contains(cleanHashtagQuery, ignoreCase = true)
                }
            }.sortedByDescending { SupabaseClient.parseTimestamptzToMillis(it.createdAt) }
        } else if (searchQuery.isBlank()) {
            activePosts
        } else {
            activePosts.filter { post ->
                post.contentText.contains(searchQuery, ignoreCase = true) ||
                    post.authorName.contains(searchQuery, ignoreCase = true) ||
                    post.authorHandle.contains(searchQuery, ignoreCase = true) ||
                    post.location.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val activeDetailPost = remember(posts, selectedPostIdForDetail) {
        posts.find { it.id == selectedPostIdForDetail }
    }

    if (activeDetailPost != null) {
        MegaPostDetailScreen(
            post = activeDetailPost,
            peeps = peeps,
            userProfile = userProfile,
            comments = postComments[activeDetailPost.id].orEmpty(),
            onToggleLike = { onToggleLikePost(activeDetailPost) },
            onAddComment = { commentText ->
                onAddCommentToPost(activeDetailPost, commentText)
            },
            onDeletePost = onDeletePost?.let { deleter ->
                {
                    deleter(activeDetailPost.id)
                    selectedPostIdForDetail = null
                }
            },
            onOpenAuthorProfile = { authorPeep ->
                selectedPostIdForDetail = null
                onAccountClick(authorPeep)
            },
            onBack = { selectedPostIdForDetail = null }
        )
        return
    }

    BackHandler {
        if (searchQuery.isNotBlank()) {
            searchQuery = ""
            onSearchQueryChange("")
        } else {
            onBack()
        }
    }

    val isDark = userProfile.isDarkMode
    val bgColor = if (isDark) MaterialTheme.colorScheme.background else Color.White
    val primaryTextColor = if (isDark) Color.White else Color(0xFF111827)
    val secondaryTextColor = if (isDark) Color.White.copy(alpha = 0.65f) else Color(0xFF6B7280)
    val searchPillBgColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF3F4F6)
    val dividerColor = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.22f) else Color(0xFFE5E7EB)
    val rowDividerColor = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.14f) else Color(0xFFF3F4F6)

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .imePadding()
            .testTag("mega_search_screen")
    ) {
        // Top Bar: Back Button + Pill Search Field ("Search accounts or posts...")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    if (searchQuery.isNotBlank()) {
                        searchQuery = ""
                        onSearchQueryChange("")
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier
                    .size(40.dp)
                    .testTag("search_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = primaryTextColor
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Surface(
                color = searchPillBgColor,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .testTag("search_input_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = Color(0xFF9CA3AF),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search accounts or posts...",
                                color = Color(0xFF9CA3AF),
                                fontSize = 14.sp,
                                fontFamily = InterFontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                onSearchQueryChange(it)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.None,
                                imeAction = ImeAction.Search
                            ),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                },
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                }
                            ),
                            textStyle = TextStyle(
                                fontSize = 14.sp,
                                color = primaryTextColor,
                                fontFamily = InterFontFamily
                            ),
                            cursorBrush = SolidColor(DeepPurplePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_query_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear search",
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier
                                .size(18.dp)
                                .clickable {
                                    searchQuery = ""
                                    onSearchQueryChange("")
                                }
                                .testTag("search_clear_query_button")
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.8.dp, color = dividerColor)

        com.example.ui.components.ConnectivityBanner()

        val displayedSearchLives = remember(activeLiveStreams, searchQuery, deletedAccountIds) {
            val nonDeletedLives = activeLiveStreams.filterNot { isAccountDeleted(it.host_id) }
            if (searchQuery.isBlank()) nonDeletedLives
            else nonDeletedLives.filter {
                (it.host_name.orEmpty()).contains(searchQuery, ignoreCase = true) ||
                    (it.host_username.orEmpty()).contains(searchQuery, ignoreCase = true) ||
                    it.title.contains(searchQuery, ignoreCase = true)
            }
        }
        if (displayedSearchLives.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp)
                    .testTag("search_lives_section")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Lives",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = primaryTextColor,
                        fontFamily = InterFontFamily
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_lives_row")
                ) {
                    items(displayedSearchLives, key = { it.id.ifBlank { it.room_name } }) { live ->
                        val hostName = live.host_name?.takeIf { it.isNotBlank() } ?: "Host"
                        val cardKey = live.id.ifBlank { live.room_name }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(74.dp)
                                .clickable {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onWatchLive(live)
                                }
                                .testTag("search_live_item_$cardKey")
                        ) {
                            Box(contentAlignment = Alignment.BottomCenter) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .border(2.5.dp, Color(0xFFEF4444), CircleShape)
                                        .padding(3.dp)
                                ) {
                                    MegaAvatar(
                                        avatarResName = live.host_avatar_url.orEmpty(),
                                        name = hostName,
                                        size = 54.dp,
                                        isOnline = true,
                                        hasStoryRing = false
                                    )
                                }
                                Surface(
                                    color = Color(0xFFEF4444),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, bgColor)
                                ) {
                                    Text(
                                        text = "LIVE",
                                        color = Color.White,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = hostName,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.6.dp, color = rowDividerColor)
        }

        val displayedLiveOpenOrbits = remember(liveOpenOrbits, searchQuery) {
            val publicLive = liveOpenOrbits.filter { !it.room.isPrivate && it.room.isLive }
            if (searchQuery.isBlank()) publicLive
            else publicLive.filter {
                it.room.title.contains(searchQuery, ignoreCase = true) ||
                    it.room.mode.contains(searchQuery, ignoreCase = true)
            }
        }
        if (displayedLiveOpenOrbits.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("search_live_orbits_section"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    com.example.orbit.components.AnimatedOrbitIcon(
                        size = 18.dp,
                        planetColor = Color(0xFF7C3AED),
                        ringColor = Color(0xFFA78BFA),
                        satelliteColor = Color(0xFF2563EB),
                        glowColor = Color(0xFFA78BFA),
                        isDataSaverEnabled = isDataSaverEnabled
                    )
                    Text(
                        text = "Live Orbits",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = primaryTextColor,
                        fontFamily = InterFontFamily,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF7C3AED).copy(alpha = if (isDark) 0.25f else 0.12f)
                    ) {
                        Text(
                            text = "${displayedLiveOpenOrbits.size} live",
                            color = if (isDark) Color(0xFFE9D5FF) else Color(0xFF6D28D9),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_live_orbits_column")
                ) {
                    displayedLiveOpenOrbits.forEach { orbitItem ->
                        com.example.orbit.components.OrbitLiveOpenRowCard(
                            item = orbitItem,
                            isDarkMode = isDark,
                            isDataSaverEnabled = isDataSaverEnabled,
                            onJoin = { chosen ->
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                onJoinLiveOrbit?.invoke(chosen)
                            },
                            showJoinButton = true
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.6.dp, color = rowDividerColor)
        }

        val searchGridState = rememberLazyGridState()
        LaunchedEffect(searchQuery, filteredAccounts.firstOrNull()?.id) {
            if (searchQuery.isNotBlank() &&
                (searchGridState.firstVisibleItemIndex > 0 || searchGridState.firstVisibleItemScrollOffset > 0)
            ) {
                searchGridState.scrollToItem(0)
            }
        }
        LaunchedEffect(searchGridState.isScrollInProgress) {
            if (searchGridState.isScrollInProgress) {
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        }

        val searchBgPalette = remember {
            listOf(
                Color(0xFF7C3AED), // Violet
                Color(0xFFDB2777), // Pink
                Color(0xFF059669), // Emerald
                Color(0xFFDC2626), // Red
                Color(0xFFEA580C), // Orange
                Color(0xFF2563EB), // Blue
                Color(0xFF9333EA), // Purple
                Color(0xFF0D9488)  // Teal
            )
        }
        val visibleVideoPostIds by remember(megaChatPostsWithPhotos) {
            derivedStateOf {
                val visibleKeys = searchGridState.layoutInfo.visibleItemsInfo
                    .mapNotNull { it.key as? String }
                    .toSet()
                megaChatPostsWithPhotos
                    .asSequence()
                    .filter { post ->
                        "search_post_${post.id}" in visibleKeys &&
                            post.allMedia().firstOrNull()?.type == "video"
                    }
                    .take(2)
                    .map { it.id }
                    .toSet()
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = searchGridState,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 72.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("search_content_list")
        ) {
            if (searchQuery.isNotBlank() &&
                !isHashtagSearch &&
                filteredAccounts.isEmpty() &&
                filteredWaves.isEmpty() &&
                megaChatPostsWithPhotos.isEmpty() &&
                displayedSearchLives.isEmpty()
            ) {
                item(
                    key = "search_no_results_item",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No results",
                            color = secondaryTextColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = InterFontFamily,
                            modifier = Modifier.testTag("search_no_results")
                        )
                    }
                }
            }

            // Section 1: Accounts matching search query (only shown when searching)
            if (searchQuery.isNotBlank() && filteredAccounts.isNotEmpty()) {
                item(
                    key = "search_accounts_header_item",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Accounts",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = primaryTextColor,
                            fontFamily = InterFontFamily,
                            modifier = Modifier.testTag("search_recent_header")
                        )
                    }
                }

                // Accounts registered in Supabase
                gridItems(
                    items = filteredAccounts,
                    key = { "supabase_account_${it.id}" },
                    span = { GridItemSpan(maxLineSpan) }
                ) { account ->
                    val isSelf = account.handle.equals(userProfile.handle, ignoreCase = true)
                    val visibleAvatar = resolveVisibleProfileAvatar(
                        rawUploadedAvatar = if (isSelf) {
                            userProfile.effectiveUploadedAvatar().ifBlank { account.avatarResName }
                        } else {
                            account.avatarResName
                        },
                        profilePicPrivacy = userProfile.profilePicPrivacy,
                        excludedPeepIds = userProfile.excludedProfilePicPeepIds,
                        targetPeepId = account.id,
                        isFollowingOrFollower = if (isSelf) true else account.isAdded
                    )

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onAccountClick(account)
                                }
                                .padding(horizontal = 4.dp, vertical = 10.dp)
                                .testTag("search_account_row_${account.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MegaAvatar(
                                avatarResName = visibleAvatar,
                                name = account.name,
                                size = 44.dp,
                                isOnline = false,
                                ownerId = account.id,
                                isConnectedPeep = if (isSelf) true else account.isAdded,
                                isOwnProfileMedia = isSelf
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                com.example.ui.components.OwnerNameBadge(
                                    name = account.name.ifBlank { account.handle.removePrefix("@") },
                                    isVerified = account.isVerified,
                                    handle = account.handle,
                                    userId = account.id,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = primaryTextColor,
                                    fontFamily = InterFontFamily,
                                    badgeSize = 15.dp,
                                    badgeLeadingSpacing = 6.dp
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                val cleanHandle = account.handle.removePrefix("@").trim()
                                Text(
                                    text = if (cleanHandle.isNotBlank()) "@$cleanHandle" else account.handle,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 12.5.sp,
                                    color = secondaryTextColor,
                                    fontFamily = InterFontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = {
                                    dismissedAccountIds = dismissedAccountIds + account.id
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("search_dismiss_account_${account.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove ${account.name} from search",
                                    tint = Color(0xFF9CA3AF),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = rowDividerColor,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            // Section 1.5: Waves matching search query (with realtime verified badge from profiles_waves.is_verified)
            if (searchQuery.isNotBlank() && filteredWaves.isNotEmpty()) {
                item(
                    key = "search_waves_header_item",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Waves",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = primaryTextColor,
                            fontFamily = InterFontFamily,
                            modifier = Modifier.testTag("search_waves_header")
                        )
                    }
                }

                gridItems(
                    items = filteredWaves,
                    key = { "supabase_wave_${it.id}" },
                    span = { GridItemSpan(maxLineSpan) }
                ) { wave ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onWaveClick(wave)
                                }
                                .padding(horizontal = 4.dp, vertical = 10.dp)
                                .testTag("search_wave_row_${wave.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurplePrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                val drawableId = resolveDrawableId(wave.imageResName)
                                if (drawableId != null) {
                                    Image(
                                        painter = painterResource(id = drawableId),
                                        contentDescription = wave.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (wave.imageResName.startsWith("http://") || wave.imageResName.startsWith("https://") || wave.imageResName.startsWith("content://") || wave.imageResName.startsWith("file://")) {
                                    val waveCtx = LocalContext.current
                                    val waveReq = remember(wave.imageResName, wave.updatedAt, waveCtx) {
                                        com.example.cache.SmartMediaCacheManager.buildImageRequest(
                                            context = waveCtx,
                                            rawUrl = wave.imageResName,
                                            updatedAt = wave.updatedAt,
                                            mediaCategory = com.example.cache.CachedMediaCategory.WAVE_AVATAR
                                        )
                                    }
                                    AsyncImage(
                                        model = waveReq,
                                        contentDescription = wave.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(text = "✨️", fontSize = 18.sp)
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                com.example.ui.components.OwnerNameBadge(
                                    name = wave.name.replace("Channels", "Waves", ignoreCase = true).replace("Channel", "Wave", ignoreCase = true),
                                    isVerified = wave.isVerified,
                                    isOwnerOverride = com.example.ui.components.isOwnerIdentity(
                                        handle = wave.adminUsername,
                                        userId = wave.adminId,
                                        directory = com.example.ui.components.LocalMegaChatBadgeDirectory.current
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = primaryTextColor,
                                    fontFamily = InterFontFamily,
                                    badgeSize = 15.dp,
                                    badgeLeadingSpacing = 5.dp,
                                    verifiedTestTag = "search_wave_verified_badge_${wave.id}"
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "${wave.category} • ${wave.subscribersCount} surfers",
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 12.5.sp,
                                    color = secondaryTextColor,
                                    fontFamily = InterFontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = rowDividerColor,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            // Section 0: Hashtag Suggestions when typing #...
            if (isHashtagSearch && matchingHashtagSuggestions.isNotEmpty()) {
                item(
                    key = "search_hashtag_suggestions_item",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 6.dp)
                            .testTag("search_hashtag_suggestions_row")
                    ) {
                        matchingHashtagSuggestions.take(8).forEach { (tag, count) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        searchQuery = tag
                                        onSearchQueryChange(tag)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 9.dp)
                                    .testTag("search_hashtag_suggestion_${tag.removePrefix("#").lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tag,
                                    color = if (isDark) Color(0xFF93C5FD) else Color(0xFF3B82F6),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    fontFamily = InterFontFamily
                                )
                                Text(
                                    text = "$count ${if (count == 1) "post" else "posts"}",
                                    color = secondaryTextColor,
                                    fontSize = 12.5.sp,
                                    fontFamily = InterFontFamily
                                )
                            }
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = rowDividerColor,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }

            // Section 0.5: Big #Hashtag Header + Count when viewing a hashtag
            if (isHashtagSearch && cleanHashtagQuery.length > 1) {
                item(
                    key = "search_hashtag_header_item",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = cleanHashtagQuery,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 24.sp,
                            color = if (isDark) Color(0xFF93C5FD) else Color(0xFF3B82F6),
                            fontFamily = InterFontFamily,
                            modifier = Modifier.testTag("search_hashtag_title")
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val count = megaChatPostsWithPhotos.size
                        Text(
                            text = "$count ${if (count == 1) "post" else "posts"}",
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = secondaryTextColor,
                            fontFamily = InterFontFamily,
                            modifier = Modifier.testTag("search_hashtag_count")
                        )
                    }
                }
                if (megaChatPostsWithPhotos.isEmpty()) {
                    item(
                        key = "search_hashtag_empty_item",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No posts yet for $cleanHashtagQuery",
                                color = secondaryTextColor,
                                fontSize = 14.sp,
                                fontFamily = InterFontFamily
                            )
                        }
                    }
                }
            }

            // 3-Column Grid of Posts (Video autoplay muted when visible, Photos, Text-only vibrant cards)
            gridItemsIndexed(
                items = megaChatPostsWithPhotos,
                key = { _, post -> "search_post_${post.id}" }
            ) { globalIndex, post ->
                val mediaItems = remember(post.id, post.imageResName, post.mediaUrl, post.mediaType) {
                    post.allMedia()
                }
                val firstMedia = mediaItems.firstOrNull()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFF3F4F6))
                        .clickable {
                            selectedPostIdForDetail = post.id
                        }
                        .testTag("search_post_photo_${post.id}")
                ) {
                    when {
                        firstMedia?.type == "video" -> {
                            VideoPlayer(
                                videoUrl = firstMedia.url,
                                thumbnailUrl = firstMedia.thumbnail,
                                autoPlay = (post.id in visibleVideoPostIds),
                                isMutedDefault = true,
                                allowControls = false,
                                isLooping = true,
                                wrapVideoHeight = false,
                                useActiveRegistry = false,
                                cornerRadius = 4.dp,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("search_post_photo_index_$globalIndex"),
                                onTap = {
                                    selectedPostIdForDetail = post.id
                                }
                            )
                        }
                        firstMedia != null -> {
                            val firstImgSource = firstMedia.url.trim()
                            val resolvedDrawable = resolveDrawableId(firstImgSource.removePrefix("drawable://"))
                            val isCustomUri = isCustomImageUri(firstImgSource) || firstImgSource.startsWith("http", ignoreCase = true)
                            if (isCustomUri) {
                                AsyncImage(
                                    model = Uri.parse(firstImgSource),
                                    contentDescription = "${post.authorName}'s post: ${post.contentText}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("search_post_photo_index_$globalIndex")
                                )
                            } else if (resolvedDrawable != null) {
                                Image(
                                    painter = painterResource(id = resolvedDrawable),
                                    contentDescription = "${post.authorName}'s post: ${post.contentText}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("search_post_photo_index_$globalIndex")
                                )
                            } else {
                                val cardBg = searchBgPalette[kotlin.math.abs(post.id.hashCode()) % searchBgPalette.size]
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(cardBg)
                                        .padding(8.dp)
                                        .testTag("search_post_photo_index_$globalIndex"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = post.contentText.trim().take(80),
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        else -> {
                            // Text-only post: vibrant deterministic non-white/non-black background card
                            val cardBg = searchBgPalette[kotlin.math.abs(post.id.hashCode()) % searchBgPalette.size]
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(cardBg)
                                    .padding(8.dp)
                                    .testTag("search_post_photo_index_$globalIndex"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = post.contentText.trim().take(80).ifBlank { post.authorName },
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Small heart icon showing likes_count at bottom left of post
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp)
                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Likes",
                            tint = if (post.isLiked) Color(0xFFEF4444) else Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${post.likesCount.coerceAtLeast(0)}",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full Post & Comment Screen opened when a user taps a post photo in Search ("Recent Posts"),
 * taps Comment on Updates / Profile / Followers' posts, or taps a notification:
 * - Shows who posted it (Author avatar, full name, verified badge, @handle, location, timeAgo)
 * - Shows the post with Facebook-style text rules (unlimited if text-only; 3 lines + "See more" if uploaded with an image)
 * - Comment input has placeholder "Comment to @<username>..." (e.g., "Comment to @tebogo_seroke...")
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MegaPostDetailScreen(
    post: UpdatePostEntity,
    peeps: List<PeepEntity> = emptyList(),
    userProfile: UserProfileState = UserProfileState(),
    comments: List<PostCommentItem> = emptyList(),
    megaViewModel: MegaViewModel = viewModel(),
    onToggleLike: () -> Unit,
    onAddComment: (String) -> Unit,
    onEditComment: (commentId: String, newText: String) -> Unit = { _, _ -> },
    onDeleteComment: (commentId: String) -> Unit = {},
    onToggleLikeComment: ((commentId: String) -> Unit)? = null,
    onSharePost: () -> Unit = {},
    onDeletePost: (() -> Unit)? = null,
    onRepostPost: ((UpdatePostEntity) -> Unit)? = null,
    onAddToStory: ((UpdatePostEntity) -> Unit)? = null,
    onOpenAuthorProfile: (PeepEntity) -> Unit = {},
    highlightedCommentId: String? = null,
    autoFocusCommentInput: Boolean = false,
    onAutoFocusConsumed: () -> Unit = {},
    onBack: () -> Unit
) {
    val targetOriginalPostId = remember(post.id, post.originalPostId) { post.effectiveOriginalId() }
    val detailCoroutineScope = rememberCoroutineScope()
    LaunchedEffect(targetOriginalPostId) {
        megaViewModel.fetchLikesForPost(targetOriginalPostId)
        megaViewModel.fetchCommentsForPost(targetOriginalPostId)
    }

    val followsPairs by megaViewModel.followsPairs.collectAsStateWithLifecycle()
    val vmLikedPostIds by megaViewModel.likedPostIds.collectAsStateWithLifecycle()
    val vmPostLikesCounts by megaViewModel.postLikesCounts.collectAsStateWithLifecycle()
    val vmRepostedPostIds by megaViewModel.repostedPostIds.collectAsStateWithLifecycle()
    val vmPostRepostCounts by megaViewModel.postRepostCounts.collectAsStateWithLifecycle()
    val vmStories by megaViewModel.stories.collectAsStateWithLifecycle()
    val detailStoryShareCount = remember(vmStories, targetOriginalPostId) {
        vmStories.count {
            it.isActive &&
                it.sharedPostId.isNotBlank() &&
                UpdatePostEntity.normalizeOriginalPostId(it.sharedPostId.trim()) == targetOriginalPostId
        }
    }
    var localToggledLiked by remember(targetOriginalPostId) { mutableStateOf<Boolean?>(null) }
    var localToggledCount by remember(targetOriginalPostId) { mutableStateOf<Int?>(null) }
    val effectiveIsLiked = localToggledLiked ?: (post.isLiked || (targetOriginalPostId in vmLikedPostIds))
    val effectiveLikesCount = localToggledCount ?: (vmPostLikesCounts[targetOriginalPostId] ?: post.likesCount)
    val effectiveIsReposted = post.isRepostedByMe || (targetOriginalPostId in vmRepostedPostIds)
    val effectiveRepostCount = (vmPostRepostCounts[targetOriginalPostId] ?: post.repostCount).coerceAtLeast(0)

    var commentFieldValue by remember(post.id) {
        mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(""))
    }
    
    if (post.isDeleted) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.PersonOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "This post was deleted",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onBack) {
                    Text("Go Back", color = DeepPurplePrimary)
                }
            }
        }
        return
    }

    val commentDraft = commentFieldValue.text
    var mentionSearchQuery by rememberSaveable(post.id) { mutableStateOf("") }
    var isHighlightSelected by rememberSaveable(post.id) { mutableStateOf(false) }

    var selectedCommentIdForMenu by remember(post.id) { mutableStateOf<String?>(null) }
    var commentIdPendingDelete by remember(post.id) { mutableStateOf<String?>(null) }
    var showDeletePostConfirmDialog by remember(post.id) { mutableStateOf(false) }
    var pendingDetailMenuAction by remember(post.id) { mutableStateOf<String?>(null) } // "REPOST", "ADD_TO_STORY"
    var showDetailReportPostSheet by remember(post.id) { mutableStateOf(false) }
    var reportingCommentTarget by remember(post.id) { mutableStateOf<Triple<String, String?, String>?>(null) }
    var editingCommentId by remember(post.id) { mutableStateOf<String?>(null) }
    var editCommentDraft by remember(post.id) { mutableStateOf("") }

    var localCommentEdits by remember(post.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var localDeletedCommentIds by remember(post.id) { mutableStateOf<Set<String>>(emptySet()) }
    var localLikedCommentState by remember(comments) { mutableStateOf<Map<String, Pair<Boolean, Int>>>(emptyMap()) }

    val commentFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(autoFocusCommentInput, post.id) {
        if (autoFocusCommentInput) {
            kotlinx.coroutines.delay(150L)
            runCatching {
                commentFocusRequester.requestFocus()
                keyboardController?.show()
            }
            onAutoFocusConsumed()
        }
    }
    val commentsListState = rememberLazyListState()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var showDetailCopiedFeedback by remember(post.id) { mutableStateOf(false) }

    val copyDetailPostTextAction: () -> Unit = {
        if (post.contentText.isNotBlank()) {
            runCatching { clipboardManager.setText(AnnotatedString(post.contentText)) }
            copyPostTextToClipboard(context, post.contentText)
            showDetailCopiedFeedback = true
        }
    }

    val effectiveComments = remember(comments, localCommentEdits, localDeletedCommentIds, localLikedCommentState) {
        comments
            .filterNot { it.id in localDeletedCommentIds }
            .map { comment ->
                val editedText = localCommentEdits[comment.id]
                val likeOverride = localLikedCommentState[comment.id]
                comment.copy(
                    text = editedText ?: comment.text,
                    isEdited = editedText != null || comment.isEdited,
                    isLiked = likeOverride?.first ?: comment.isLiked,
                    likesCount = likeOverride?.second ?: comment.likesCount
                )
            }
    }

    val postImagesList = remember(post.imageResName) {
        parsePostImageList(post.imageResName).filter {
            resolveDrawableId(it) != null || isCustomImageUri(it)
        }
    }
    val resolvedDrawable = resolveDrawableId(post.imageResName)
    val isCustomUri = isCustomImageUri(post.imageResName.substringBefore(","))
    val hasImage = post.allMedia().isNotEmpty() || postImagesList.isNotEmpty() || resolvedDrawable != null || isCustomUri || !post.mediaUrl.isNullOrBlank()

    // Auto-scroll to highlighted comment if provided
    LaunchedEffect(highlightedCommentId, effectiveComments) {
        if (!highlightedCommentId.isNullOrBlank() && effectiveComments.isNotEmpty()) {
            val targetIdx = effectiveComments.indexOfFirst { it.id == highlightedCommentId }
            if (targetIdx >= 0) {
                // Header items: Author Header (1), Content/Photo (up to 2), Actions (1), Header (1)
                val headerOffset = 3 + (if (post.contentText.isNotBlank()) 1 else 0) + (if (hasImage) 1 else 0)
                commentsListState.animateScrollToItem(headerOffset + targetIdx)
            }
        }
    }

    var previousCommentCount by remember(post.id) { mutableIntStateOf(effectiveComments.size) }
    LaunchedEffect(effectiveComments.size) {
        if (effectiveComments.size > previousCommentCount && effectiveComments.isNotEmpty()) {
            val targetIdx = (commentsListState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            commentsListState.scrollToItem(targetIdx)
        }
        previousCommentCount = effectiveComments.size
    }

    if (showDeletePostConfirmDialog && onDeletePost != null) {
        AlertDialog(
            onDismissRequest = { showDeletePostConfirmDialog = false },
            title = {
                Text(
                    text = "Delete Post?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete this post? It will be removed immediately.",
                    fontSize = 14.sp,
                    modifier = Modifier.testTag("post_detail_delete_confirm_text")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeletePostConfirmDialog = false
                        onDeletePost()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.testTag("post_detail_delete_confirm_yes")
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeletePostConfirmDialog = false },
                    modifier = Modifier.testTag("post_detail_delete_confirm_no")
                ) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("post_detail_delete_confirm_dialog")
        )
    }

    if (pendingDetailMenuAction != null) {
        val dialogStrings = com.example.data.LocalAppLanguage.current.localizedStrings
        val dialogQuestion = when (pendingDetailMenuAction) {
            "REPOST" -> if (effectiveIsReposted) "Are you sure you want to remove your repost ?" else "Are you sure you want to repost this post ?"
            else -> "Are you sure you want to add this post to your story ?"
        }
        val confirmButtonLabel = when (pendingDetailMenuAction) {
            "REPOST" -> if (effectiveIsReposted) dialogStrings.removeRepostLabel else dialogStrings.repostLabel
            else -> dialogStrings.addToStoryLabel
        }
        AlertDialog(
            onDismissRequest = { pendingDetailMenuAction = null },
            title = {
                Text(
                    text = "Confirm Action",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = dialogQuestion,
                    fontSize = 14.sp,
                    modifier = Modifier.testTag("post_detail_action_confirmation_text")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val action = pendingDetailMenuAction
                        pendingDetailMenuAction = null
                        if (action == "REPOST") {
                            (onRepostPost ?: { target -> megaViewModel.repostUpdatePost(target) })(post)
                        } else if (action == "ADD_TO_STORY") {
                            (onAddToStory ?: { target -> megaViewModel.sharePostToStory(target) })(post)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    modifier = Modifier.testTag("post_detail_action_confirm_yes")
                ) {
                    Text(confirmButtonLabel, color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDetailMenuAction = null },
                    modifier = Modifier.testTag("post_detail_action_confirm_no")
                ) {
                    Text(dialogStrings.cancelLabel)
                }
            },
            modifier = Modifier.testTag("post_detail_action_confirm_dialog")
        )
    }

    if (showDetailReportPostSheet) {
        val reportEvidence = remember(post.id, post.contentText) {
            kotlinx.serialization.json.buildJsonObject {
                put("author_name", kotlinx.serialization.json.JsonPrimitive(post.authorName))
                put("author_handle", kotlinx.serialization.json.JsonPrimitive(post.authorHandle))
                put("content_preview", kotlinx.serialization.json.JsonPrimitive(post.contentText.take(280)))
                put("media_type", kotlinx.serialization.json.JsonPrimitive(post.mediaType.orEmpty().ifBlank { "text" }))
            }
        }
        val activeReporter = com.example.network.SupabaseClient.currentAuthUserId().orEmpty()
        com.example.ui.components.UniversalReportBottomSheet(
            headerLabel = "Report Post",
            questionText = "Why are you reporting this post?",
            reportType = "post",
            reporterId = activeReporter,
            reportedUserId = post.adminId.takeIf { it.isNotBlank() },
            postId = post.effectiveOriginalId(),
            evidence = reportEvidence,
            onDismiss = { showDetailReportPostSheet = false }
        )
    }

    reportingCommentTarget?.let { (cId, cAuthorId, cText) ->
        val cEvidence = remember(cId, cText) {
            kotlinx.serialization.json.buildJsonObject {
                put("comment_preview", kotlinx.serialization.json.JsonPrimitive(cText.take(280)))
                put("post_id", kotlinx.serialization.json.JsonPrimitive(post.effectiveOriginalId()))
            }
        }
        val activeReporter = com.example.network.SupabaseClient.currentAuthUserId().orEmpty()
        com.example.ui.components.UniversalReportBottomSheet(
            headerLabel = "Report Comment",
            questionText = "Why are you reporting this comment?",
            reportType = "comment",
            reporterId = activeReporter,
            reportedUserId = cAuthorId,
            postId = post.effectiveOriginalId(),
            commentId = cId,
            evidence = cEvidence,
            onDismiss = { reportingCommentTarget = null }
        )
    }

    commentIdPendingDelete?.let { pendingCommentId ->
        AlertDialog(
            onDismissRequest = { commentIdPendingDelete = null },
            title = {
                Text(
                    text = "Delete Comment",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete this comment?",
                    fontSize = 14.sp,
                    modifier = Modifier.testTag("comment_delete_confirm_text_$pendingCommentId")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        localDeletedCommentIds = localDeletedCommentIds + pendingCommentId
                        onDeleteComment(pendingCommentId)
                        commentIdPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.testTag("comment_delete_confirm_yes_$pendingCommentId")
                ) {
                    Text("Yes, Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { commentIdPendingDelete = null },
                    modifier = Modifier.testTag("comment_delete_confirm_no_$pendingCommentId")
                ) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("comment_delete_confirm_dialog_$pendingCommentId")
        )
    }

    BackHandler {
        onBack()
    }

    val formattedAuthorHandle = remember(post.authorHandle) {
        val raw = post.authorHandle.trim()
        if (raw.startsWith("@")) raw else "@$raw"
    }

    val isSelfPost = (userProfile.id.isNotBlank() && post.adminId.equals(userProfile.id, ignoreCase = true)) ||
        formattedAuthorHandle.equals(userProfile.handle, ignoreCase = true) ||
        post.authorName.equals(userProfile.name, ignoreCase = true)
    val matchedAuthorPeep = remember(peeps, post, userProfile, isSelfPost) {
        if (isSelfPost) {
            PeepEntity(
                id = "self_user",
                name = userProfile.name,
                handle = userProfile.handle,
                city = userProfile.city,
                roleBio = userProfile.bio,
                avatarResName = userProfile.effectiveUploadedAvatar(),
                isOnline = false,
                hasStory = false,
                mutualCount = 24,
                isAdded = true,
                linkedChatId = "chat_self"
            )
        } else {
            peeps.find {
                it.handle.equals(post.authorHandle, ignoreCase = true) ||
                    it.name.equals(post.authorName, ignoreCase = true)
            } ?: PeepEntity(
                id = "peep_${formattedAuthorHandle.removePrefix("@")}",
                name = post.authorName,
                handle = formattedAuthorHandle,
                city = post.location,
                roleBio = "",
                avatarResName = post.authorAvatarResName,
                isOnline = false,
                hasStory = false,
                mutualCount = 0,
                isAdded = true,
                linkedChatId = "chat_lesego"
            )
        }
    }

    val rawAuthorAvatar = if (isSelfPost) {
        userProfile.effectiveUploadedAvatar().ifBlank { post.authorAvatarResName }
    } else {
        matchedAuthorPeep.avatarResName.ifBlank { post.authorAvatarResName }
    }
    val visibleAuthorAvatar = resolveVisibleProfileAvatar(
        rawUploadedAvatar = rawAuthorAvatar,
        profilePicPrivacy = userProfile.profilePicPrivacy,
        excludedPeepIds = userProfile.excludedProfilePicPeepIds,
        targetPeepId = if (isSelfPost) userProfile.id else (matchedAuthorPeep.id.takeIf { it.isNotBlank() } ?: post.adminId),
        isFollowingOrFollower = if (isSelfPost) true else matchedAuthorPeep.isAdded
    )
    val isAuthorOnline = remember(isSelfPost, userProfile.ghostMode, matchedAuthorPeep.isOnline) {
        if (isSelfPost) !userProfile.ghostMode else matchedAuthorPeep.isOnline
    }
    val relativePostTime = remember(post.createdAt, post.timeAgo) {
        com.example.network.SupabaseClient.formatSupabasePostTime(post.createdAt)
            .ifBlank { com.example.network.SupabaseClient.formatSupabasePostTime(post.timeAgo) }
            .ifBlank { post.timeAgo.ifBlank { "Just now" } }
    }

    var isTextExpanded by rememberSaveable(post.id) { mutableStateOf(false) }
    val lineLimit = if (hasImage) 3 else 15
    var textHasOverflow by remember(post.contentText, hasImage) {
        mutableStateOf(
            isPostTooLong(post.contentText, lineLimit)
        )
    }

    val isDark = userProfile.isDarkMode || MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bgColor = if (isDark) MaterialTheme.colorScheme.background else Color.White
    val primaryTextColor = if (isDark) Color.White else Color(0xFF111827)
    val secondaryTextColor = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF6B7280)
    val dividerColor = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.22f) else Color(0xFFE5E7EB)

    val fallbackMentionPeeps = remember {
        emptyList<PeepEntity>()
    }

    val availablePeepsForMentions = remember(peeps, fallbackMentionPeeps) {
        if (peeps.isNotEmpty()) {
            val existingHandles = peeps.map { it.handle.lowercase() }.toSet()
            peeps + fallbackMentionPeeps.filter { it.handle.lowercase() !in existingHandles }
        } else {
            fallbackMentionPeeps
        }
    }

    var showFullScreenPhoto by rememberSaveable(post.id) { mutableStateOf(false) }
    var initialFullScreenPhotoIndex by rememberSaveable(post.id) { mutableIntStateOf(0) }
    var captionLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    val resolveMentionedPeepOrNull: (String) -> PeepEntity? = { rawHandle ->
        val normalized = com.example.ui.components.ProfileQrCodeHelper.normalizeSingleAtHandle(rawHandle)
        val isSelfMention = normalized.equals(
            com.example.ui.components.ProfileQrCodeHelper.normalizeSingleAtHandle(userProfile.handle),
            ignoreCase = true
        )
        if (isSelfMention) {
            PeepEntity(
                id = "self_user",
                name = userProfile.name,
                handle = normalized,
                city = userProfile.city,
                roleBio = userProfile.bio,
                avatarResName = userProfile.effectiveUploadedAvatar(),
                isOnline = false,
                hasStory = false,
                mutualCount = 24,
                isAdded = true,
                linkedChatId = "chat_self"
            )
        } else {
            availablePeepsForMentions.find {
                !it.id.startsWith("peep_") && (
                    it.handle.equals(normalized, ignoreCase = true) ||
                        it.name.replace(" ", "_").equals(normalized.removePrefix("@"), ignoreCase = true)
                    )
            }
        }
    }

    val mentionHandler = com.example.ui.components.LocalOnMentionClick.current
    val openVerifiedMentionedPeep: (String) -> Unit = { rawHandle ->
        if (mentionHandler != null) {
            mentionHandler(rawHandle)
        } else {
            val local = resolveMentionedPeepOrNull(rawHandle)
            if (local != null) {
                onOpenAuthorProfile(local)
            } else {
                android.widget.Toast.makeText(
                    context,
                    "No profile found related to that username",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val resolveMentionedPeep: (String) -> PeepEntity = { rawHandle ->
        val normalized = com.example.ui.components.ProfileQrCodeHelper.normalizeSingleAtHandle(rawHandle)
        resolveMentionedPeepOrNull(normalized) ?: PeepEntity(
            id = "peep_${normalized.removePrefix("@").lowercase()}",
            name = normalized.removePrefix("@")
                .split("_", ".")
                .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } },
            handle = normalized,
            city = "Gaborone 🇧🇼",
            roleBio = "MegaChat Go Peep 🇧🇼",
            avatarResName = "",
            isOnline = false,
            hasStory = false,
            mutualCount = 18,
            isAdded = true,
            linkedChatId = "chat_lesego"
        )
    }

    if (showFullScreenPhoto && hasImage) {
        FullScreenPostImagesDialog(
            postId = post.id,
            contentText = post.contentText,
            imageResName = post.imageResName,
            initialPage = initialFullScreenPhotoIndex,
            onDismiss = { showFullScreenPhoto = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .imePadding()
            .testTag("post_detail_screen")
    ) {
        // Top App Bar (Bin icon removed from commenting screen; post deletion stays in 3-dots menu on Updates)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("post_detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = primaryTextColor
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "Post",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = primaryTextColor,
                        fontFamily = InterFontFamily
                    )
                    Text(
                        text = "Posted by ${post.authorName} ($formattedAuthorHandle) • $relativePostTime",
                        fontSize = 11.5.sp,
                        color = secondaryTextColor,
                        fontFamily = InterFontFamily,
                        modifier = Modifier.testTag("post_detail_posted_by_label")
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.8.dp, color = dividerColor)

        // Scrollable Post Content + Comments positioned right above the keyboard & input bar
        LazyColumn(
            state = commentsListState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("post_detail_scroll_list"),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            // 1. Author Header ("shows who posted it")
            item(key = "post_detail_author_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 3.dp)
                        .testTag("post_detail_author_header"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clickable { onOpenAuthorProfile(matchedAuthorPeep) }
                            .testTag("post_detail_author_avatar")
                    ) {
                        MegaAvatar(
                            avatarResName = visibleAuthorAvatar,
                            name = post.authorName,
                            size = 34.dp,
                            isOnline = isAuthorOnline
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        com.example.ui.components.OwnerNameBadge(
                            name = post.authorName,
                            isVerified = post.isVerified,
                            handle = post.authorHandle,
                            userId = post.adminId,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = primaryTextColor,
                            fontFamily = InterFontFamily,
                            badgeSize = 16.dp,
                            badgeLeadingSpacing = 6.dp,
                            textTestTag = "post_detail_author_name",
                            modifier = Modifier.clickable { onOpenAuthorProfile(matchedAuthorPeep) }
                        )
                        Text(
                            text = "$formattedAuthorHandle • ${post.location} • $relativePostTime",
                            fontSize = 11.5.sp,
                            color = secondaryTextColor,
                            fontFamily = InterFontFamily,
                            modifier = Modifier.testTag("post_detail_author_handle")
                        )
                    }

                    run {
                        var showDetailMoreMenu by remember { mutableStateOf(false) }
                        val localizedDetailStrings = com.example.data.LocalAppLanguage.current.localizedStrings
                        val menuAccentPurple = Color(0xFF5B21B6)
                        Box {
                            IconButton(
                                onClick = { showDetailMoreMenu = true },
                                modifier = Modifier
                                    .offset(x = 8.dp)
                                    .testTag("post_detail_more_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "More post options",
                                    tint = if (com.example.ui.theme.LocalIsDarkTheme.current) Color.White else menuAccentPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showDetailMoreMenu,
                                onDismissRequest = { showDetailMoreMenu = false },
                                modifier = Modifier.testTag("post_detail_menu_dropdown")
                            ) {
                                val detailOrbitPlayHandler = com.example.orbit.components.LocalOrbitPlayPostHandler.current
                                if (detailOrbitPlayHandler != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = null,
                                                    tint = menuAccentPurple,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Play in Orbit",
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        },
                                        onClick = {
                                            showDetailMoreMenu = false
                                            detailOrbitPlayHandler(post.effectiveOriginalId())
                                        },
                                        modifier = Modifier.testTag("post_detail_menu_play_in_orbit")
                                    )
                                }
                                if (onDeletePost != null && isSelfPost) {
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
                                                    text = localizedDetailStrings.deletePostLabel,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFEF4444)
                                                )
                                            }
                                        },
                                        onClick = {
                                            showDetailMoreMenu = false
                                            showDeletePostConfirmDialog = true
                                        },
                                        modifier = Modifier.testTag("post_detail_menu_delete_post")
                                    )
                                }
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.Repeat,
                                                contentDescription = null,
                                                tint = menuAccentPurple,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (effectiveIsReposted) localizedDetailStrings.removeRepostLabel else localizedDetailStrings.repostLabel,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    },
                                    onClick = {
                                        showDetailMoreMenu = false
                                        pendingDetailMenuAction = "REPOST"
                                    },
                                    modifier = Modifier.testTag("post_detail_menu_repost")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesomeMotion,
                                                contentDescription = null,
                                                tint = menuAccentPurple,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = localizedDetailStrings.addToStoryLabel,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    },
                                    onClick = {
                                        showDetailMoreMenu = false
                                        pendingDetailMenuAction = "ADD_TO_STORY"
                                    },
                                    modifier = Modifier.testTag("post_detail_menu_add_to_story")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.Link,
                                                contentDescription = null,
                                                tint = menuAccentPurple,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(localizedDetailStrings.copyLinkLabel, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    },
                                    onClick = {
                                        showDetailMoreMenu = false
                                        detailCoroutineScope.launch {
                                            val link = megaViewModel.ensurePostShareUrl(post)
                                            runCatching { clipboardManager.setText(AnnotatedString(link)) }
                                            copyPostTextToClipboard(context, link)
                                            Toast.makeText(context, "Post link copied to clipboard 🔗", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.testTag("post_detail_menu_copy_link")
                                )
                                if (post.contentText.isNotBlank()) {
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = null,
                                                    tint = menuAccentPurple,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(localizedDetailStrings.copyTextLabel, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        },
                                        onClick = {
                                            showDetailMoreMenu = false
                                            copyDetailPostTextAction()
                                        },
                                        modifier = Modifier.testTag("post_detail_menu_copy_text")
                                    )
                                }
                                if (!isSelfPost) {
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
                                            showDetailMoreMenu = false
                                            showDetailReportPostSheet = true
                                        },
                                        modifier = Modifier.testTag("post_detail_menu_report_post")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Post Text (10 lines for text-only, unlimited for others; "See more" / "See less" toggle)
            if (post.contentText.isNotBlank()) {
                item(key = "post_detail_text_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                    ) {
                        val isTextOnly = !hasImage
                        val maxLinesForPost = if (!isTextExpanded) lineLimit else Int.MAX_VALUE
                        val annotatedCaption = buildHighlightedPostText(post.contentText, primaryTextColor)
                        val captionMentions = annotatedCaption.getStringAnnotations("MENTION", 0, annotatedCaption.length)
                        val captionUrls = annotatedCaption.getStringAnnotations("URL", 0, annotatedCaption.length)
                        val captionHashtags = annotatedCaption.getStringAnnotations("HASHTAG", 0, annotatedCaption.length)

                        if (isTextExpanded && (textHasOverflow || isPostTooLong(post.contentText, lineLimit))) {
                            Text(
                                text = "See less",
                                color = DeepPurplePrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(bottom = 4.dp)
                                    .clickable { isTextExpanded = false }
                                    .testTag("post_detail_see_less")
                            )
                        }

                        Text(
                            text = annotatedCaption,
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp,
                            fontFamily = InterFontFamily,
                            maxLines = maxLinesForPost,
                            overflow = if (!isTextExpanded) TextOverflow.Ellipsis else TextOverflow.Clip,
                            onTextLayout = { layoutResult: TextLayoutResult ->
                                captionLayoutResult = layoutResult
                                if (!isTextExpanded) {
                                    textHasOverflow = layoutResult.hasVisualOverflow || layoutResult.didOverflowHeight || layoutResult.lineCount > lineLimit || isPostTooLong(post.contentText, lineLimit)
                                }
                            },
                            modifier = Modifier
                                .semantics {
                                    onLongClick(label = "Copy post text") {
                                        copyDetailPostTextAction()
                                        true
                                    }
                                }
                                .then(
                                    if (captionMentions.isNotEmpty() || captionUrls.isNotEmpty() || captionHashtags.isNotEmpty()) {
                                        val ambientInternalLinkClick = com.example.ui.components.LocalOnInternalLinkClick.current
                                        Modifier.pointerInput(annotatedCaption, ambientInternalLinkClick) {
                                            detectTapGestures(
                                                onTap = { tapPos ->
                                                    val layout = captionLayoutResult
                                                    if (layout != null) {
                                                        val charIdx = layout.getOffsetForPosition(tapPos)
                                                        val hitUrl = annotatedCaption.getStringAnnotations(
                                                            tag = "URL",
                                                            start = (charIdx - 1).coerceAtLeast(0),
                                                            end = (charIdx + 1).coerceAtMost(annotatedCaption.length)
                                                        ).firstOrNull()?.item
                                                        if (hitUrl != null) {
                                                            com.example.ui.components.handleMegaChatLinkClick(
                                                                rawUrl = hitUrl,
                                                                context = context,
                                                                onInternalLinkClick = ambientInternalLinkClick,
                                                                onMentionClick = openVerifiedMentionedPeep
                                                            )
                                                            return@detectTapGestures
                                                        }
                                                        val hitHashtag = annotatedCaption.getStringAnnotations(
                                                            tag = "HASHTAG",
                                                            start = (charIdx - 1).coerceAtLeast(0),
                                                            end = (charIdx + 1).coerceAtMost(annotatedCaption.length)
                                                        ).firstOrNull()?.item
                                                        if (hitHashtag != null) {
                                                            ambientInternalLinkClick?.invoke(hitHashtag)
                                                            return@detectTapGestures
                                                        }
                                                        val hitMention = annotatedCaption.getStringAnnotations(
                                                            tag = "MENTION",
                                                            start = (charIdx - 1).coerceAtLeast(0),
                                                            end = (charIdx + 1).coerceAtMost(annotatedCaption.length)
                                                        ).firstOrNull()?.item
                                                        if (hitMention != null) {
                                                            openVerifiedMentionedPeep(hitMention)
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    } else Modifier
                                )
                                .testTag("post_detail_caption")
                        )
                        if (!isTextExpanded && (textHasOverflow || isPostTooLong(post.contentText, lineLimit))) {
                            Text(
                                text = "See more",
                                color = DeepPurplePrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .clickable { isTextExpanded = true }
                                    .testTag("post_detail_see_more")
                            )
                        }
                    }
                }
            }



            // 3. Post Media (Photos/Videos Carousel)
            if (hasImage) {
                item(key = "post_detail_media_box") {
                    val currentDetailLiked by rememberUpdatedState(effectiveIsLiked)
                    val currentDetailCount by rememberUpdatedState(effectiveLikesCount)
                    val currentDetailToggleLike by rememberUpdatedState(onToggleLike)
                    com.example.ui.components.PostMedia(
                        entity = post,
                        modifier = Modifier.fillMaxWidth(),
                        onPhotoClick = { page -> initialFullScreenPhotoIndex = page; showFullScreenPhoto = true },
                        onVideoClick = { /* Handle video interaction if needed */ },
                        onDoubleTapLike = {
                            if (!currentDetailLiked) {
                                localToggledLiked = true
                                localToggledCount = (currentDetailCount + 1).coerceAtLeast(0)
                                currentDetailToggleLike()
                            }
                        },
                        isUpdatesFeed = false,
                        isAutoplay = true,
                        showDotsInternal = true
                    )
                }
            }

            // 4. Clean Action Bar: Like + Comments Count
            item(key = "post_detail_actions") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InstagramLikeButton(
                                isLiked = effectiveIsLiked,
                                onLikeClick = {
                                    val nextLiked = !effectiveIsLiked
                                    localToggledLiked = nextLiked
                                    localToggledCount = (effectiveLikesCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
                                    onToggleLike()
                                }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${effectiveLikesCount.coerceAtLeast(0)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = primaryTextColor,
                                fontFamily = InterFontFamily,
                                modifier = Modifier
                                    .clickable(
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() },
                                        onClick = onToggleLike
                                    )
                                    .testTag("post_detail_likes_count_text")
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                    onClick = {} // Already on details
                                )
                                .testTag("post_detail_comments_count")
                        ) {
                            Icon(
                                imageVector = if (post.isCommented) Icons.Filled.ChatBubble else Icons.Filled.ChatBubbleOutline,
                                contentDescription = "Comments",
                                tint = if (post.isCommented) Color(0xFF1D9BF0) else if (com.example.ui.theme.LocalIsDarkTheme.current) Color.White else Color(0xFF5B21B6),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${effectiveComments.size}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = primaryTextColor,
                                fontFamily = InterFontFamily
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                    onClick = { megaViewModel.sharePostToStory(post) }
                                )
                                .padding(vertical = 4.dp)
                                .testTag("post_detail_add_to_story_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesomeMotion,
                                contentDescription = com.example.data.LocalAppLanguage.current.localizedStrings.addToStoryLabel,
                                tint = if (com.example.ui.theme.LocalIsDarkTheme.current) Color.White else Color(0xFF5B21B6),
                                modifier = Modifier.size(22.dp)
                            )
                            if (detailStoryShareCount > 0) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "$detailStoryShareCount",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = primaryTextColor,
                                    fontFamily = InterFontFamily,
                                    modifier = Modifier.testTag("post_detail_add_to_story_count")
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                    onClick = { megaViewModel.repostUpdatePost(post) }
                                )
                                .semantics { selected = effectiveIsReposted }
                                .testTag("post_detail_repost_button")
                        ) {
                            if (effectiveIsReposted) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(DeepPurplePrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Repeat,
                                        contentDescription = "Reposted",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Repeat,
                                    contentDescription = "Repost",
                                    tint = if (com.example.ui.theme.LocalIsDarkTheme.current) Color.White else DeepPurplePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "$effectiveRepostCount",
                                fontWeight = if (effectiveIsReposted) FontWeight.Bold else FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = if (effectiveIsReposted) DeepPurplePrimary else primaryTextColor,
                                fontFamily = InterFontFamily,
                                modifier = Modifier.testTag("post_detail_repost_count")
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.8.dp, color = dividerColor)
            }

            // 5. Comments Section Header
            item(key = "post_detail_comments_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${com.example.data.LocalAppLanguage.current.localizedStrings.commentsLabel} (${effectiveComments.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = primaryTextColor,
                        fontFamily = InterFontFamily,
                        modifier = Modifier.testTag("post_detail_comments_header")
                    )
                    Text(
                        text = "Hold own to edit/delete • Double-tap peep's to like 💜",
                        fontSize = 10.sp,
                        color = secondaryTextColor,
                        fontFamily = InterFontFamily
                    )
                }
            }

            if (effectiveComments.isEmpty()) {
                item(key = "post_detail_no_comments") {
                    Text(
                        text = "No comments yet. Comment to $formattedAuthorHandle below!",
                        fontSize = 12.5.sp,
                        color = secondaryTextColor,
                        fontFamily = InterFontFamily,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            } else {
                val headerItemsCount = 3 + (if (post.contentText.isNotBlank()) 1 else 0) + (if (hasImage) 1 else 0)
                itemsIndexed(
                    items = effectiveComments,
                    key = { _, it -> it.id }
                ) { commentIdx, comment ->
                    val commentLazyIndex = headerItemsCount + commentIdx
                    val matchedCommentPeep = peeps.find {
                        (comment.userId.isNotBlank() && it.id == comment.userId) ||
                            (comment.authorHandle.isNotBlank() && it.handle.removePrefix("@").equals(comment.authorHandle.removePrefix("@"), ignoreCase = true)) ||
                            (comment.authorName.isNotBlank() && it.name.equals(comment.authorName, ignoreCase = true))
                    }
                    val displayCommentAuthorName = comment.authorName
                        .takeIf { it.isNotBlank() && !it.startsWith("@") && !it.equals("User", ignoreCase = true) }
                        ?: matchedCommentPeep?.name?.takeIf { it.isNotBlank() }
                        ?: comment.authorName.removePrefix("@").ifBlank { "User" }
                    val isCommentAuthorVerified = comment.isVerified || matchedCommentPeep?.isVerified == true
                    val isOwnComment = (comment.userId.isNotBlank() && comment.userId == userProfile.id) ||
                        comment.authorHandle.removePrefix("@").equals(
                            userProfile.handle.removePrefix("@"),
                            ignoreCase = true
                        ) || comment.authorName.equals(userProfile.name, ignoreCase = true) ||
                        (userProfile.fullName.isNotBlank() && comment.authorName.equals(userProfile.fullName, ignoreCase = true))

                    val commentTargetUserId = comment.userId.ifBlank {
                        matchedCommentPeep?.id.orEmpty()
                    }
                    val myUserId = userProfile.id.ifBlank {
                        com.example.network.SupabaseClient.auth.currentUserOrNull()?.id.orEmpty()
                    }
                    val isFollowingCommentAuthor = remember(followsPairs, commentTargetUserId, myUserId, matchedCommentPeep?.isAdded) {
                        (commentTargetUserId.isNotBlank() && myUserId.isNotBlank() &&
                            followsPairs.any { it.first == myUserId && it.second == commentTargetUserId }) ||
                            (matchedCommentPeep?.isAdded == true)
                    }

                    val triggerLikeOnComment = {
                        val nextLiked = !comment.isLiked
                        val delta = if (nextLiked) 1 else -1
                        val nextCount = (comment.likesCount + delta).coerceAtLeast(0)
                        localLikedCommentState = localLikedCommentState + (comment.id to (nextLiked to nextCount))
                        if (onToggleLikeComment != null) {
                            onToggleLikeComment(comment.id)
                        } else {
                            megaViewModel.toggleLikeCommentOnPost(targetOriginalPostId, comment.id)
                        }
                    }

                    val badgeDir = com.example.ui.components.LocalMegaChatBadgeDirectory.current
                    val isCommentAuthorOwner = (isOwnComment && userProfile.isOwner) ||
                        matchedCommentPeep?.isOwner == true ||
                        com.example.ui.components.isOwnerIdentity(
                            name = displayCommentAuthorName,
                            handle = comment.authorHandle,
                            userId = comment.userId,
                            directory = badgeDir
                        )
                    val commentBubblePrimaryText = when {
                        !isCommentAuthorOwner -> primaryTextColor
                        isOwnComment || isDark -> Color.White
                        else -> Color(0xFF1A0736)
                    }
                    val commentBubbleSecondaryText = when {
                        !isCommentAuthorOwner -> secondaryTextColor
                        isOwnComment || isDark -> Color.White.copy(alpha = 0.78f)
                        else -> Color(0xFF4C1D95).copy(alpha = 0.80f)
                    }
                    val commentBubbleMentionColor = when {
                        !isCommentAuthorOwner -> DeepPurplePrimary
                        isOwnComment || isDark -> Color(0xFFE9D5FF)
                        else -> DeepPurplePrimary
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (comment.isHighlighted) SoftPurpleTint.copy(alpha = 0.25f)
                                else Color.Transparent,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        if (comment.isHighlighted) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Highlighted Comment ✨", color = Color(0xFFF59E0B), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = false) {
                                    if (isOwnComment) {
                                        onLongClick(label = "Edit or delete comment") {
                                            selectedCommentIdForMenu = comment.id
                                            commentsListState.requestScrollToItem(commentLazyIndex)
                                            true
                                        }
                                    }
                                }
                                .pointerInput(comment.id, isOwnComment, comment.isLiked, comment.likesCount) {
                                    detectTapGestures(
                                        onLongPress = {
                                            if (isOwnComment) {
                                                selectedCommentIdForMenu = comment.id
                                                commentsListState.requestScrollToItem(commentLazyIndex)
                                            }
                                        },
                                        onDoubleTap = {
                                            triggerLikeOnComment()
                                        }
                                    )
                                }
                                .testTag("post_comment_item_${comment.id}"),
                            verticalAlignment = Alignment.Top
                        ) {
                            val isCommentAuthorOnline = if (isOwnComment) {
                                !userProfile.ghostMode
                            } else {
                                matchedCommentPeep?.isOnline == true
                            }
                            MegaAvatar(
                                avatarResName = comment.authorAvatarResName,
                                name = displayCommentAuthorName,
                                size = 32.dp,
                                isOnline = isCommentAuthorOnline
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            val commentBubbleSpec = remember(comment.bubbleStyle, isCommentAuthorOwner) {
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
                                            commentBubbleSpec.tier != com.example.ui.theme.AppearanceTier.FREE &&
                                                commentBubbleSpec.id != com.example.ui.theme.MegaAppearanceCatalog.OWNER_DEFAULT_COMMENT_BUBBLE_ID -> {
                                                Modifier.megaStyledCommentBubble(
                                                    spec = commentBubbleSpec,
                                                    isDarkMode = isDark
                                                )
                                            }
                                            isCommentAuthorOwner -> {
                                                ownerSpiderWebBubbleModifier(
                                                    isMine = isOwnComment,
                                                    isDarkMode = isDark,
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
                                        modifier = if (isCommentAuthorOwner) Modifier.padding(end = 16.dp) else Modifier
                                    ) {
                                        com.example.ui.components.OwnerNameBadge(
                                            name = displayCommentAuthorName,
                                            isVerified = isCommentAuthorVerified,
                                            isOwner = isCommentAuthorOwner,
                                            handle = comment.authorHandle,
                                            userId = comment.userId,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = commentBubblePrimaryText,
                                            fontFamily = InterFontFamily,
                                            badgeSize = 14.dp,
                                            badgeLeadingSpacing = 6.dp,
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .clickable {
                                                    if (matchedCommentPeep != null) {
                                                        onOpenAuthorProfile(matchedCommentPeep)
                                                    } else {
                                                        openVerifiedMentionedPeep(comment.authorHandle)
                                                    }
                                                }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        val editedSuffix = if (comment.isEdited) " • edited" else ""
                                        val relativeCommentTime = com.example.network.SupabaseClient
                                            .formatRelativeTimeFromEpoch(comment.createdAt)
                                            .ifBlank { com.example.network.SupabaseClient.formatSupabasePostTime(comment.timeAgo) }
                                            .ifBlank { comment.timeAgo.ifBlank { "Just now" } }
                                        Text(
                                            text = "$relativeCommentTime$editedSuffix",
                                            fontSize = 11.sp,
                                            color = commentBubbleSecondaryText,
                                            fontFamily = InterFontFamily,
                                            modifier = Modifier.clickable {
                                                if (matchedCommentPeep != null) {
                                                    onOpenAuthorProfile(matchedCommentPeep)
                                                } else {
                                                    openVerifiedMentionedPeep(comment.authorHandle)
                                                }
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val annotatedComment = buildHighlightedPostText(
                                        text = comment.text,
                                        baseColor = commentBubblePrimaryText,
                                        highlightColor = commentBubbleMentionColor,
                                        isOwn = isCommentAuthorOwner && (isOwnComment || isDark)
                                    )
                                    val commentMentions = annotatedComment.getStringAnnotations("MENTION", 0, annotatedComment.length)
                                    val commentUrls = annotatedComment.getStringAnnotations("URL", 0, annotatedComment.length)
                                    val ambientInternalLinkClick = com.example.ui.components.LocalOnInternalLinkClick.current
                                    var commentLayoutResult by remember(comment.id, comment.text) { mutableStateOf<TextLayoutResult?>(null) }
                                    Text(
                                        text = annotatedComment,
                                        fontSize = 13.sp,
                                        fontFamily = InterFontFamily,
                                        lineHeight = 17.sp,
                                        onTextLayout = { commentLayoutResult = it },
                                        modifier = Modifier
                                            .then(
                                                Modifier.pointerInput(comment.id, comment.text, isOwnComment, ambientInternalLinkClick) {
                                                    detectTapGestures(
                                                        onTap = { tapPos ->
                                                            val layout = commentLayoutResult
                                                            if (layout != null) {
                                                                val charIdx = layout.getOffsetForPosition(tapPos)
                                                                val hitUrl = annotatedComment.getStringAnnotations(
                                                                    tag = "URL",
                                                                    start = (charIdx - 1).coerceAtLeast(0),
                                                                    end = (charIdx + 1).coerceAtMost(annotatedComment.length)
                                                                ).firstOrNull()?.item
                                                                if (hitUrl != null) {
                                                                    com.example.ui.components.handleMegaChatLinkClick(
                                                                        rawUrl = hitUrl,
                                                                        context = context,
                                                                        onInternalLinkClick = ambientInternalLinkClick,
                                                                        onMentionClick = openVerifiedMentionedPeep
                                                                    )
                                                                    return@detectTapGestures
                                                                }
                                                                val hitHashtag = annotatedComment.getStringAnnotations(
                                                                    tag = "HASHTAG",
                                                                    start = (charIdx - 1).coerceAtLeast(0),
                                                                    end = (charIdx + 1).coerceAtMost(annotatedComment.length)
                                                                ).firstOrNull()?.item
                                                                if (hitHashtag != null) {
                                                                    ambientInternalLinkClick?.invoke(hitHashtag)
                                                                    return@detectTapGestures
                                                                }
                                                                val hitMention = annotatedComment.getStringAnnotations(
                                                                    tag = "MENTION",
                                                                    start = (charIdx - 1).coerceAtLeast(0),
                                                                    end = (charIdx + 1).coerceAtMost(annotatedComment.length)
                                                                ).firstOrNull()?.item
                                                                if (hitMention != null) {
                                                                    openVerifiedMentionedPeep(hitMention)
                                                                }
                                                            }
                                                        },
                                                        onLongPress = {
                                                            selectedCommentIdForMenu = comment.id
                                                        },
                                                        onDoubleTap = {
                                                            triggerLikeOnComment()
                                                        }
                                                    )
                                                }
                                            )
                                            .testTag("post_comment_text_${comment.id}")
                                    )
                                    val mentionedHandlesInComment = remember(comment.text) {
                                        extractMentionedHandlesFromText(comment.text)
                                    }
                                    if (mentionedHandlesInComment.isNotEmpty()) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(top = 3.dp)
                                        ) {
                                            mentionedHandlesInComment.forEach { mentionedHandle ->
                                                val cleanTag = mentionedHandle.removePrefix("@")
                                                Text(
                                                    text = mentionedHandle,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = commentBubbleMentionColor,
                                                    modifier = Modifier
                                                        .clickable {
                                                            openVerifiedMentionedPeep(mentionedHandle)
                                                        }
                                                        .testTag("comment_mentioned_peep_${comment.id}_$cleanTag")
                                                )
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

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                            ) {
                                if (!isOwnComment && commentTargetUserId.isNotBlank() && commentTargetUserId != myUserId && isCommentAuthorVerified && !isFollowingCommentAuthor) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = DeepPurplePrimary,
                                        modifier = Modifier
                                            .clickable {
                                                megaViewModel.followUser(commentTargetUserId)
                                            }
                                            .testTag("comment_follow_btn_${comment.id}")
                                    ) {
                                        Text(
                                            text = "Follow",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                CommentHeartLikeButton(
                                    isLiked = comment.isLiked,
                                    likesCount = comment.likesCount,
                                    onLikeClick = { triggerLikeOnComment() },
                                    testTagPrefix = comment.id,
                                    purpleColor = DeepPurplePrimary,
                                    unlikedColor = secondaryTextColor
                                )
                            }
                        }

                        // Own comment tap-and-hold options: Edit a comment & Delete a comment (only for comments the user has sent)
                        if (isOwnComment && selectedCommentIdForMenu == comment.id) {
                            Surface(
                                color = if (isDark) Color(0xFF23173D) else SoftPurpleTint,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .testTag("comment_owner_actions_${comment.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable {
                                                editingCommentId = comment.id
                                                editCommentDraft = comment.text
                                                selectedCommentIdForMenu = null
                                            }
                                            .padding(vertical = 4.dp, horizontal = 6.dp)
                                            .testTag("comment_edit_action_${comment.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit a comment",
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Edit a comment",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepPurplePrimary
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable {
                                                commentIdPendingDelete = comment.id
                                                selectedCommentIdForMenu = null
                                            }
                                            .padding(vertical = 4.dp, horizontal = 6.dp)
                                            .testTag("comment_delete_action_${comment.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete a comment",
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Delete a comment",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFEF4444)
                                        )
                                    }

                                    Spacer(modifier = Modifier.weight(1f))

                                    Text(
                                        text = "Cancel",
                                        fontSize = 11.5.sp,
                                        color = secondaryTextColor,
                                        modifier = Modifier.clickable { selectedCommentIdForMenu = null }
                                    )
                                }
                            }
                        }

                        if (!isOwnComment && selectedCommentIdForMenu == comment.id) {
                            Surface(
                                color = if (isDark) Color(0xFF23173D) else SoftPurpleTint,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .testTag("comment_report_actions_${comment.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable {
                                                reportingCommentTarget = Triple(
                                                    comment.id,
                                                    commentTargetUserId.takeIf { it.isNotBlank() },
                                                    comment.text
                                                )
                                                selectedCommentIdForMenu = null
                                            }
                                            .padding(vertical = 4.dp, horizontal = 6.dp)
                                            .testTag("comment_report_action_${comment.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Flag,
                                            contentDescription = "Report comment",
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Report comment",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFEF4444)
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    Text(
                                        text = "Cancel",
                                        fontSize = 11.5.sp,
                                        color = secondaryTextColor,
                                        modifier = Modifier.clickable { selectedCommentIdForMenu = null }
                                    )
                                }
                            }
                        }

                        // Inline Edit Comment Bar when editing own comment
                        if (isOwnComment && editingCommentId == comment.id) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .testTag("comment_edit_bar_${comment.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = editCommentDraft,
                                    onValueChange = { editCommentDraft = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontSize = 13.sp,
                                        color = primaryTextColor,
                                        fontFamily = InterFontFamily
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = primaryTextColor,
                                        unfocusedTextColor = primaryTextColor,
                                        cursorColor = DeepPurplePrimary,
                                        focusedBorderColor = DeepPurplePrimary,
                                        unfocusedBorderColor = dividerColor
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("edit_comment_input")
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        val updatedText = editCommentDraft.trim()
                                        if (updatedText.isNotBlank()) {
                                            localCommentEdits = localCommentEdits + (comment.id to updatedText)
                                            onEditComment(comment.id, updatedText)
                                            editingCommentId = null
                                            commentsListState.requestScrollToItem(0)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("save_edited_comment_button")
                                ) {
                                    Text("Save", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mention suggestions list when typing '@' (starts with 'highlight' which turns deep purple when tapped + user search bar)
        val lastAtIndex = commentDraft.lastIndexOf('@')
        val textAfterLastAt = if (lastAtIndex >= 0) commentDraft.substring(lastAtIndex + 1) else ""
        val isMentioning = lastAtIndex >= 0 && !textAfterLastAt.contains(" ") && !textAfterLastAt.contains("\n")
        val combinedMentionFilter = if (mentionSearchQuery.isNotBlank()) mentionSearchQuery.trim() else textAfterLastAt.trim()

        val matchingPeeps = remember(availablePeepsForMentions, combinedMentionFilter, isMentioning) {
            if (isMentioning) {
                availablePeepsForMentions.filter {
                    combinedMentionFilter.isBlank() ||
                        it.name.contains(combinedMentionFilter, ignoreCase = true) ||
                        it.handle.contains(combinedMentionFilter, ignoreCase = true)
                }
            } else emptyList()
        }

        if (isMentioning) {
            Surface(
                color = if (isDark) Color(0xFF1E1435) else SoftPurpleTint,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mention_suggestions_popup")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    // Search bar inside the '@' mention list so user can search the peep they want to mention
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
                                contentDescription = "Search user to mention",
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
                                        text = "Search user to mention...",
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
                                        color = primaryTextColor,
                                        fontFamily = InterFontFamily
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

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // 1. First item in the '@' list: 'highlight' which turns deep purple when tapped, writes @highlight in deep purple on keyboard, and spaces automatically
                        item(key = "mention_highlight_first_item") {
                            Surface(
                                color = if (isHighlightSelected) DeepPurplePrimary else (if (isDark) Color(0xFF2E1B50) else Color.White),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .clickable {
                                        isHighlightSelected = true
                                        val nextText = insertMentionWithAutoSpace(commentDraft, "highlight")
                                        commentFieldValue = androidx.compose.ui.text.input.TextFieldValue(
                                            text = nextText,
                                            selection = androidx.compose.ui.text.TextRange(nextText.length)
                                        )
                                        mentionSearchQuery = ""
                                        commentFocusRequester.requestFocus()
                                        keyboardController?.show()
                                    }
                                    .testTag("mention_highlight_option")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Highlight",
                                        tint = if (isHighlightSelected) Color.White else DeepPurplePrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "highlight",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isHighlightSelected) Color.White else DeepPurplePrimary
                                    )
                                }
                            }
                        }

                        // 2. Filtered users list
                        items(
                            items = matchingPeeps,
                            key = { it.id }
                        ) { peep ->
                            Surface(
                                color = if (isDark) Color(0xFF2E1B50) else Color.White,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .clickable {
                                        val nextText = insertMentionWithAutoSpace(commentDraft, peep.handle)
                                        commentFieldValue = androidx.compose.ui.text.input.TextFieldValue(
                                            text = nextText,
                                            selection = androidx.compose.ui.text.TextRange(nextText.length)
                                        )
                                        mentionSearchQuery = ""
                                        commentFocusRequester.requestFocus()
                                        keyboardController?.show()
                                    }
                                    .testTag("mention_suggestion_${peep.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .testTag("mention_peep_${peep.id}")
                                ) {
                                    MegaAvatar(
                                        avatarResName = peep.avatarResName,
                                        name = peep.name,
                                        size = 24.dp,
                                        isOnline = peep.isOnline,
                                        ownerId = peep.id,
                                        isConnectedPeep = peep.isAdded
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "@${peep.handle.removePrefix("@")}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepPurplePrimary
                                        )
                                        com.example.ui.components.OwnerNameBadge(
                                            name = peep.name,
                                            isVerified = peep.isVerified,
                                            handle = peep.handle,
                                            userId = peep.id,
                                            fontSize = 10.sp,
                                            color = secondaryTextColor,
                                            badgeSize = 12.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Add Comment Bar on top of keyboard with a small space and only the deep purple border on the input text
        val commentBarStrings = com.example.data.LocalAppLanguage.current.localizedStrings
        val commentPlaceholder = if (commentBarStrings.appLanguageTitle == "App Language") {
            "Comment to $formattedAuthorHandle..."
        } else {
            commentBarStrings.addCommentPlaceholder
        }
        val mentionVisualTransformation = remember(primaryTextColor) {
            DeepPurpleMentionVisualTransformation(
                baseColor = primaryTextColor,
                highlightColor = DeepPurplePrimary
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgColor)
                .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 12.dp)
                .testTag("post_detail_input_bar_container"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MegaAvatar(
                avatarResName = userProfile.effectiveUploadedAvatar(),
                name = userProfile.name,
                size = 34.dp,
                isOnline = true,
                ownerId = userProfile.id,
                isOwnProfileMedia = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                val isMultiLineDraft = commentDraft.contains("\n")
                OutlinedTextField(
                    value = commentFieldValue,
                    onValueChange = { commentFieldValue = it },
                    visualTransformation = mentionVisualTransformation,
                    textStyle = TextStyle(
                        fontSize = 13.5.sp,
                        color = primaryTextColor,
                        fontFamily = InterFontFamily
                    ),
                    singleLine = !isMultiLineDraft,
                    maxLines = if (isMultiLineDraft) 4 else 1,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Default
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (commentDraft.isNotBlank()) {
                                onAddComment(commentDraft.trim())
                                commentFieldValue = androidx.compose.ui.text.input.TextFieldValue("")
                                mentionSearchQuery = ""
                            }
                        }
                    ),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = primaryTextColor,
                        unfocusedTextColor = primaryTextColor,
                        cursorColor = DeepPurplePrimary,
                        focusedBorderColor = DeepPurplePrimary,
                        unfocusedBorderColor = DeepPurplePrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(commentFocusRequester)
                        .testTag("post_detail_comment_input")
                )
                if (commentDraft.isEmpty()) {
                    Text(
                        text = commentPlaceholder,
                        fontSize = 13.sp,
                        color = secondaryTextColor,
                        modifier = Modifier
                            .padding(start = 16.dp, end = 34.dp)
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
                            val cursor = commentFieldValue.selection.start.coerceIn(0, currentText.length)
                            val newText = currentText.substring(0, cursor) + "\n" + currentText.substring(cursor)
                            commentFieldValue = androidx.compose.ui.text.input.TextFieldValue(
                                text = newText,
                                selection = androidx.compose.ui.text.TextRange(cursor + 1)
                            )
                        }
                        .testTag("comment_shift_down_button")
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    val textToSubmit = commentDraft.trim()
                    if (textToSubmit.isNotBlank()) {
                        onAddComment(textToSubmit)
                        commentFieldValue = androidx.compose.ui.text.input.TextFieldValue("")
                        mentionSearchQuery = ""
                    }
                },
                enabled = commentDraft.isNotBlank(),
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
                Text(
                    text = commentBarStrings.sendLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// CreatePostScreen moved to its own file: CreatePostScreen.kt
// CreateStoryScreen moved to its own file: CreateStoryScreen.kt


/**
 * Activity Notifications Screen showing all live activity:
 * Mentions ⚡, Messages 💬, Waves 🌊, Stories 📸, Comments 💭, and Posts.
 */
@Composable
fun MegaNotificationsScreen(
    notifications: List<ActivityNotificationItem>,
    posts: List<UpdatePostEntity>,
    peeps: List<PeepEntity> = emptyList(),
    channels: List<ChannelEntity> = emptyList(),
    userProfile: UserProfileState = UserProfileState(),
    postComments: Map<String, List<PostCommentItem>> = emptyMap(),
    followsPairs: List<Pair<String, String>> = emptyList(),
    activeLiveStreams: List<com.example.network.LiveStreamRow> = emptyList(),
    onFollowBack: ((ActivityNotificationItem) -> Unit)? = null,
    onAcceptFollowRequest: ((ActivityNotificationItem) -> Unit)? = null,
    onDeclineFollowRequest: ((ActivityNotificationItem) -> Unit)? = null,
    onMarkNotificationRead: (String) -> Unit = {},
    onMarkAllRead: () -> Unit = {},
    onToggleLikePost: (UpdatePostEntity) -> Unit = {},
    onAddCommentToPost: (UpdatePostEntity, String) -> Unit = { _, _ -> },
    onOpenAuthorProfile: (PeepEntity) -> Unit = {},
    onOpenWave: ((String) -> Unit)? = null,
    onOpenStoryById: (String) -> Unit = {},
    onOpenChat: ((String) -> Unit)? = null,
    onOpenPost: ((String) -> Unit)? = null,
    onOpenLiveNotification: ((ActivityNotificationItem) -> Unit)? = null,
    onOpenOrbitNotification: ((ActivityNotificationItem) -> Unit)? = null,
    onJoinLiveStream: ((com.example.network.LiveStreamRow) -> Unit)? = null,
    localBroadcasts: List<com.example.maintenance.BroadcastRecord> = emptyList(),
    onMarkBroadcastRead: ((String) -> Unit)? = null,
    onOpenMaintenanceDetails: (() -> Unit)? = null,
    onOpenAnnouncementApp: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedFilter by rememberSaveable { mutableStateOf("ALL") }
    var selectedPostIdForDetail by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedCommentIdForDetail by rememberSaveable { mutableStateOf<String?>(null) }
    var showPeepsSheet by rememberSaveable { mutableStateOf(false) }
    var activePeepsSheetPostId by rememberSaveable { mutableStateOf("") }
    var activePeepsSheetIsLike by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        onMarkAllRead()
    }

    var fetchedNotifPostsById by remember { mutableStateOf<Map<String, UpdatePostEntity>>(emptyMap()) }
    val allKnownPosts = remember(posts, fetchedNotifPostsById) {
        if (fetchedNotifPostsById.isEmpty()) posts
        else (posts + fetchedNotifPostsById.values).distinctBy { it.id }
    }

    LaunchedEffect(notifications, posts) {
        val candidatePostIds = notifications.mapNotNull { n ->
            val link = n.commentId.trim()
            val linkPid = when {
                link.startsWith("/p/", true) -> link.removePrefix("/p/")
                link.startsWith("p/", true) -> link.removePrefix("p/")
                link.startsWith("/s/", true) -> link.removePrefix("/s/")
                link.startsWith("/share/", true) -> link.removePrefix("/share/")
                else -> ""
            }.substringBefore("/").substringBefore("?").trim()
            val rawPid = n.postId.removePrefix("/p/").removePrefix("/s/").removePrefix("/share/")
                .substringBefore("/").substringBefore("?").trim()
                .ifBlank { linkPid }
            val norm = UpdatePostEntity.normalizeOriginalPostId(rawPid)
            val isNonPost = n.type == ActivityNotificationType.NEW_FOLLOWER ||
                n.type == ActivityNotificationType.FOLLOW_REQUEST ||
                n.type == ActivityNotificationType.WAVE_NOTIFICATION ||
                n.type == ActivityNotificationType.ORBIT_LIVE ||
                n.type == ActivityNotificationType.LIVE_NOTIFICATION ||
                n.type == ActivityNotificationType.NEW_MESSAGE
            if (isNonPost || norm.isBlank()) null else norm
        }.distinct().filter { pid ->
            allKnownPosts.none { it.id == pid || it.effectiveOriginalId() == pid || it.shareLinkId == pid }
        }.take(25)

        if (candidatePostIds.isNotEmpty()) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val newlyFetched = mutableMapOf<String, UpdatePostEntity>()
                for (pid in candidatePostIds) {
                    val fetched = runCatching { SupabaseClient.fetchPostById(pid) }.getOrNull()
                    if (fetched != null) {
                        newlyFetched[fetched.id] = fetched
                        newlyFetched[pid] = fetched
                    }
                }
                if (newlyFetched.isNotEmpty()) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        fetchedNotifPostsById = fetchedNotifPostsById + newlyFetched
                    }
                }
            }
        }
    }

    LaunchedEffect(selectedPostIdForDetail) {
        val targetId = selectedPostIdForDetail?.trim().orEmpty()
        if (targetId.isBlank()) return@LaunchedEffect
        val normTarget = UpdatePostEntity.normalizeOriginalPostId(targetId)
        val alreadyHas = allKnownPosts.any {
            it.id == targetId || it.id == normTarget || it.effectiveOriginalId() == normTarget || it.shareLinkId == targetId
        }
        if (!alreadyHas) {
            val fetched = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { SupabaseClient.fetchPostById(normTarget.ifBlank { targetId }) }.getOrNull()
            }
            if (fetched != null) {
                fetchedNotifPostsById = fetchedNotifPostsById + mapOf(fetched.id to fetched, normTarget to fetched, targetId to fetched)
            }
        }
    }

    val openedPost = remember(allKnownPosts, selectedPostIdForDetail, notifications) {
        val targetId = selectedPostIdForDetail?.trim().orEmpty()
        if (targetId.isEmpty()) null
        else {
            val normTarget = UpdatePostEntity.normalizeOriginalPostId(targetId)
            allKnownPosts.find {
                it.id == targetId || it.id == normTarget || it.effectiveOriginalId() == normTarget || it.shareLinkId == targetId
            } ?: notifications.find {
                val cleanN = UpdatePostEntity.normalizeOriginalPostId(
                    it.postId.removePrefix("/p/").removePrefix("/s/").removePrefix("/share/").substringBefore("/").substringBefore("?").trim()
                )
                cleanN == normTarget || it.postId == targetId ||
                    it.commentId.removePrefix("/p/").substringBefore("/").substringBefore("?").trim() == targetId
            }?.let { notif ->
                UpdatePostEntity(
                    id = normTarget.ifBlank { targetId },
                    authorName = notif.actorName.ifBlank { "User" },
                    authorHandle = notif.actorHandle.ifBlank { "@user" },
                    authorAvatarResName = notif.actorAvatarResName,
                    contentText = notif.previewText.ifBlank { notif.titleText.ifBlank { "Post" } },
                    imageResName = notif.postImageResName,
                    timeAgo = notif.timeAgo
                )
            }
        }
    }
    if (openedPost != null) {
        MegaPostDetailScreen(
            post = openedPost,
            peeps = peeps,
            userProfile = userProfile,
            comments = postComments[openedPost.id].orEmpty(),
            highlightedCommentId = selectedCommentIdForDetail,
            onToggleLike = { onToggleLikePost(openedPost) },
            onAddComment = { text -> onAddCommentToPost(openedPost, text) },
            onOpenAuthorProfile = { peep ->
                selectedPostIdForDetail = null
                selectedCommentIdForDetail = null
                onOpenAuthorProfile(peep)
            },
            onBack = { 
                selectedPostIdForDetail = null 
                selectedCommentIdForDetail = null
            }
        )
        return
    }

    BackHandler {
        onBack()
    }

    val broadcastItems = remember(localBroadcasts) {
        localBroadcasts.map { rec ->
            val mappedType = when (rec.type.lowercase()) {
                com.example.maintenance.MaintenanceManager.TYPE_MAINTENANCE -> ActivityNotificationType.BROADCAST_MAINTENANCE
                com.example.maintenance.MaintenanceManager.TYPE_MAINTENANCE_DONE -> ActivityNotificationType.BROADCAST_MAINTENANCE_DONE
                else -> ActivityNotificationType.BROADCAST_ANNOUNCEMENT
            }
            val diffMin = ((System.currentTimeMillis() - rec.timestampMs) / 60_000L).coerceAtLeast(0L)
            val timeLabel = when {
                diffMin < 1L -> "Just now"
                diffMin < 60L -> "${diffMin}m ago"
                diffMin < 1440L -> "${diffMin / 60L}h ago"
                else -> "${diffMin / 1440L}d ago"
            }
            ActivityNotificationItem(
                id = "broadcast_${rec.id}",
                type = mappedType,
                postId = "",
                actorName = "MegaChat Go",
                actorHandle = "MegaChat Go",
                actorAvatarResName = "MC",
                titleText = rec.title,
                previewText = rec.body,
                timeAgo = timeLabel,
                isRead = rec.isRead,
                createdAtEpoch = rec.timestampMs,
                commentId = rec.tag
            )
        }
    }

    val visibleNotifications = remember(notifications, posts, broadcastItems) {
        val remoteVisible = notifications.filter { notif ->
            // Exclude message reactions and push-only verification notices from Notifications screen
            val isReaction = notif.type.name.contains("REACTION", ignoreCase = true) ||
                notif.titleText.contains("reacted", ignoreCase = true) ||
                notif.previewText.contains("reacted", ignoreCase = true)
            if (isReaction) return@filter false

            // WAVE MENTIONS ONLY: Notifications screen show wave mentions ONLY.
            // Filter out wave_like / wave_comment / wave_post / wave_update, keep wave_mention / mention.
            val typeStr = notif.type.name.lowercase()
            val titleLower = notif.titleText.lowercase()
            val previewLower = notif.previewText.lowercase()
            val linkClean = notif.commentId.trim().lowercase()

            val isImpersonationReport = typeStr.contains("impersonat") ||
                linkClean.contains("impersonat") ||
                titleLower.contains("impersonation") ||
                previewLower.contains("tried to use your name") ||
                previewLower.contains("protected account report")
            if (isImpersonationReport) return@filter false

            val isWaveLike = typeStr.contains("like") || titleLower.contains("liked")
            val isWaveComment = typeStr.contains("comment") || titleLower.contains("commented")
            val isWavePost = typeStr.contains("post") || typeStr.contains("update") || typeStr.contains("notification")
            val isWaveMention = typeStr.contains("mention") || titleLower.contains("mentioned") || previewLower.contains("mentioned")

            val isWaveRelated = typeStr.contains("wave") || linkClean.contains("wave") || notif.channelId.isNotBlank()
            if (isWaveRelated) {
                if (!isWaveMention) return@filter false
            } else if (isWaveLike || isWaveComment || isWavePost) {
                if (!isWaveMention) return@filter false
            }

            // Hide notification if the associated post is deleted
            if (notif.postId.isNotBlank()) {
                val post = posts.find { it.id == notif.postId }
                if (post != null && post.isDeleted) return@filter false
            }

            true
        }
        (broadcastItems + remoteVisible).sortedByDescending { it.createdAtEpoch }
    }

    val visibleForCurrentUser = remember(visibleNotifications, userProfile.handle, userProfile.name) {
        val currentHandleClean = userProfile.handle.trim().removePrefix("@")
        visibleNotifications.filter { notif ->
            val excludedClean = notif.excludedActorHandle.trim().removePrefix("@")
            val isExcludedSender = excludedClean.isNotEmpty() &&
                excludedClean.equals(currentHandleClean, ignoreCase = true)
            val recipientClean = notif.recipientHandle.trim().removePrefix("@")
            val matchesRecipient = recipientClean.isEmpty() ||
                recipientClean.equals(currentHandleClean, ignoreCase = true)
            !isExcludedSender && matchesRecipient
        }
    }

    val myResolvedIds = remember(userProfile.id) {
        setOfNotNull(
            userProfile.id.trim().takeIf { it.isNotBlank() && it != "self_user" },
            com.example.network.SupabaseClient.auth.currentUserOrNull()?.id?.trim()?.takeIf { it.isNotBlank() }
        )
    }

    val followerItemsWithFallback = remember(visibleForCurrentUser, followsPairs, peeps, myResolvedIds) {
        val existingFollowerKeys = visibleForCurrentUser
            .filter { it.type == ActivityNotificationType.NEW_FOLLOWER || it.type == ActivityNotificationType.FOLLOW_REQUEST }
            .flatMap { item ->
                listOfNotNull(
                    item.actorId.trim().takeIf { it.isNotBlank() },
                    item.postId.trim().takeIf { it.isNotBlank() },
                    item.actorHandle.removePrefix("@").trim().lowercase().takeIf { it.isNotBlank() }
                )
            }
            .toSet()

        val followerIdsFromPairs = followsPairs
            .filter { (_, followingId) -> followingId in myResolvedIds }
            .map { it.first.trim() }
            .filter { it.isNotBlank() && it !in myResolvedIds }
            .distinct()

        followerIdsFromPairs.mapNotNull { followerId ->
            val peep = peeps.firstOrNull { it.id == followerId } ?: return@mapNotNull null
            val handleKey = peep.handle.removePrefix("@").trim().lowercase()
            if (followerId in existingFollowerKeys || (handleKey.isNotBlank() && handleKey in existingFollowerKeys)) {
                null
            } else {
                ActivityNotificationItem(
                    id = "follower_entry_$followerId",
                    type = ActivityNotificationType.NEW_FOLLOWER,
                    postId = followerId,
                    actorId = followerId,
                    actorName = peep.name,
                    actorHandle = peep.handle,
                    actorAvatarResName = peep.avatarResName,
                    titleText = "New Follower",
                    previewText = "${peep.name} started following you",
                    timeAgo = "Following you",
                    isRead = true,
                    isVerified = peep.isVerified,
                    commentId = if (handleKey.isNotBlank()) "/@$handleKey" else ""
                )
            }
        }
    }

    val followRequests = remember(visibleForCurrentUser) {
        visibleForCurrentUser.filter { it.type == ActivityNotificationType.FOLLOW_REQUEST }
    }

    val requestsTabItems = remember(visibleForCurrentUser, followerItemsWithFallback) {
        val direct = visibleForCurrentUser.filter {
            it.type == ActivityNotificationType.FOLLOW_REQUEST || it.type == ActivityNotificationType.NEW_FOLLOWER
        }
        (direct + followerItemsWithFallback).distinctBy { it.id }
    }

    val cachedLikerAvatarsByPost = remember(visibleForCurrentUser) {
        com.example.data.LikesAndCommentsCache.getPostLikerAvatars(context)
    }

    val groupedNotifications = remember(visibleForCurrentUser, allKnownPosts, peeps, channels, cachedLikerAvatarsByPost) {
        fun resolvePostThumb(postObj: UpdatePostEntity?, fallbackThumb: String): String {
            val mediaThumb = postObj?.allMedia()?.firstOrNull()?.let { m ->
                m.thumbnail?.trim()?.takeIf { it.isNotBlank() } ?: m.url.trim().takeIf { it.isNotBlank() }
            }
            val raw = mediaThumb
                ?: postObj?.thumbnailUrl?.trim()?.ifBlank { null }
                ?: postObj?.mediaUrl?.trim()?.ifBlank { null }
                ?: postObj?.photoUrl?.trim()?.ifBlank { null }
                ?: postObj?.imageResName?.substringBefore(",")?.trim()?.ifBlank { null }
                ?: fallbackThumb.trim()
            return if (raw.endsWith(".mp4", ignoreCase = true) || raw.contains("megachat_videos", ignoreCase = true)) {
                raw.replace(Regex("""\.[a-zA-Z0-9]+$"""), ".jpg")
            } else {
                raw
            }
        }

        fun resolveWaveForMention(item: ActivityNotificationItem): ChannelEntity? {
            val cleanLink = item.commentId.trim()
            val resolvedWaveId = item.channelId.trim().ifBlank {
                when {
                    cleanLink.startsWith("/wave/", true) -> cleanLink.removePrefix("/wave/")
                    cleanLink.startsWith("wave/", true) -> cleanLink.removePrefix("wave/")
                    cleanLink.startsWith("/join/", true) -> cleanLink.removePrefix("/join/")
                    else -> ""
                }.substringBefore("/").substringBefore("?").substringBefore("#").trim()
            }.ifBlank { item.postId.trim() }
            val targetWaveName = item.waveName.trim().ifBlank { item.actorName.trim() }
            return channels.firstOrNull { ch ->
                (resolvedWaveId.isNotBlank() && (ch.id.equals(resolvedWaveId, ignoreCase = true) || ch.shareLinkId.equals(resolvedWaveId, ignoreCase = true))) ||
                    (targetWaveName.isNotBlank() && ch.name.equals(targetWaveName, ignoreCase = true))
            }
        }

        fun resolveActorAvatar(item: ActivityNotificationItem): String {
            if (item.type == ActivityNotificationType.WAVE_MENTION) {
                val matchedWave = resolveWaveForMention(item)
                val waveAvatarFromChannel = matchedWave?.imageResName?.trim()?.takeIf {
                    it.isNotBlank() &&
                        !it.equals("null", ignoreCase = true) &&
                        !it.equals("none", ignoreCase = true) &&
                        !it.equals("MC", ignoreCase = true)
                }
                if (waveAvatarFromChannel != null) return waveAvatarFromChannel
                val explicitWaveAvatar = item.waveAvatar.trim().takeIf {
                    it.isNotBlank() &&
                        !it.equals("null", ignoreCase = true) &&
                        !it.equals("none", ignoreCase = true) &&
                        !it.equals("MC", ignoreCase = true)
                }
                if (explicitWaveAvatar != null) return explicitWaveAvatar
                // Never use the wave admin's profile picture for Wave mentions
                val adminPeep = peeps.firstOrNull { peep ->
                    (item.actorId.isNotBlank() && peep.id == item.actorId) ||
                        (item.actorHandle.isNotBlank() && peep.handle.removePrefix("@").equals(item.actorHandle.removePrefix("@"), ignoreCase = true))
                }
                val fallbackDirect = item.actorAvatarResName.trim().takeIf {
                    it.isNotBlank() &&
                        !it.equals("null", ignoreCase = true) &&
                        !it.equals("none", ignoreCase = true) &&
                        !it.equals("MC", ignoreCase = true) &&
                        (adminPeep == null || !it.equals(adminPeep.avatarResName.trim(), ignoreCase = true))
                }
                return if (matchedWave != null) "" else fallbackDirect.orEmpty()
            }
            val direct = item.actorAvatarResName.trim()
            if (direct.isNotBlank() &&
                !direct.equals("null", ignoreCase = true) &&
                !direct.equals("none", ignoreCase = true) &&
                !direct.equals("MC", ignoreCase = true)
            ) return direct
            if (item.type == ActivityNotificationType.VERIFIED) return ""
            val cleanHandle = item.actorHandle.removePrefix("@").trim()
            val matched = peeps.firstOrNull { peep ->
                (item.actorId.isNotBlank() && peep.id == item.actorId) ||
                    (cleanHandle.isNotBlank() && peep.handle.removePrefix("@").equals(cleanHandle, ignoreCase = true)) ||
                    (item.actorName.isNotBlank() && peep.name.equals(item.actorName, ignoreCase = true))
            }
            return matched?.avatarResName.orEmpty().trim()
                .takeIf {
                    it.isNotBlank() &&
                        !it.equals("null", ignoreCase = true) &&
                        !it.equals("none", ignoreCase = true) &&
                        !it.equals("MC", ignoreCase = true)
                }
                .orEmpty()
        }

        val nonPostItems = mutableListOf<ActivityNotificationItem>()
        val postLikesMap = mutableMapOf<String, MutableList<ActivityNotificationItem>>()
        val postCommentsMap = mutableMapOf<String, MutableList<ActivityNotificationItem>>()

        for (notif in visibleForCurrentUser) {
            if (notif.type == ActivityNotificationType.BROADCAST_MAINTENANCE ||
                notif.type == ActivityNotificationType.BROADCAST_MAINTENANCE_DONE ||
                notif.type == ActivityNotificationType.BROADCAST_ANNOUNCEMENT
            ) {
                nonPostItems.add(notif)
                continue
            }
            val rawLinkCheck = notif.commentId.trim()
            val isOrbitLiveNotif = notif.type == ActivityNotificationType.ORBIT_LIVE ||
                rawLinkCheck.contains("/orbit", ignoreCase = true)
            val isLiveNotif = !isOrbitLiveNotif && (
                notif.type == ActivityNotificationType.LIVE_NOTIFICATION ||
                    rawLinkCheck.startsWith("/live", ignoreCase = true) ||
                    rawLinkCheck.startsWith("live/", ignoreCase = true) ||
                    notif.titleText.contains("went live", ignoreCase = true) ||
                    notif.titleText.contains("is live", ignoreCase = true)
                )
            val isWaveMentionNotif = notif.type == ActivityNotificationType.WAVE_MENTION
            val isWaveNotif = !isWaveMentionNotif && (
                notif.type == ActivityNotificationType.WAVE_NOTIFICATION ||
                    notif.channelId.isNotBlank() ||
                    rawLinkCheck.startsWith("/wave/", ignoreCase = true) ||
                    rawLinkCheck.startsWith("wave/", ignoreCase = true) ||
                    rawLinkCheck.startsWith("/join/", ignoreCase = true)
                )
            val isFollowNotif = notif.type == ActivityNotificationType.NEW_FOLLOWER ||
                notif.type == ActivityNotificationType.FOLLOW_REQUEST
            val isCommentHighlight = notif.type == ActivityNotificationType.COMMENT_HIGHLIGHT ||
                notif.titleText.contains("highlighted a comment", ignoreCase = true) ||
                notif.previewText.contains("highlighted a comment", ignoreCase = true)
            val isLike = !isCommentHighlight && !isOrbitLiveNotif && !isLiveNotif && !isWaveMentionNotif && !isWaveNotif && !isFollowNotif && (
                notif.type.name.contains("LIKE", true) ||
                    notif.titleText.contains("like", true) ||
                    notif.previewText.contains("liked", true)
                )
            val isComment = !isCommentHighlight && !isOrbitLiveNotif && !isLiveNotif && !isWaveMentionNotif && !isWaveNotif && !isFollowNotif && (
                notif.type == ActivityNotificationType.POST_COMMENT ||
                    notif.titleText.contains("comment", true) ||
                    notif.previewText.contains("comment", true)
                )
            val linkPostId = when {
                rawLinkCheck.startsWith("/p/", true) -> rawLinkCheck.removePrefix("/p/")
                rawLinkCheck.startsWith("p/", true) -> rawLinkCheck.removePrefix("p/")
                rawLinkCheck.startsWith("/s/", true) -> rawLinkCheck.removePrefix("/s/")
                rawLinkCheck.startsWith("/share/", true) -> rawLinkCheck.removePrefix("/share/")
                else -> ""
            }.substringBefore("/").substringBefore("?").trim()
            val rawPostId = notif.postId.removePrefix("/p/").removePrefix("/s/").removePrefix("/share/")
                .substringBefore("/").substringBefore("?").trim()
                .ifBlank { linkPostId }
            val postId = UpdatePostEntity.normalizeOriginalPostId(rawPostId)
            val resolvedActorAv = resolveActorAvatar(notif)
            val baseNotif = if (resolvedActorAv != notif.actorAvatarResName && (resolvedActorAv.isNotBlank() || notif.actorAvatarResName.equals("MC", ignoreCase = true))) {
                notif.copy(actorAvatarResName = resolvedActorAv)
            } else {
                notif
            }

            if (isCommentHighlight) {
                val postObj = if (postId.isNotBlank()) {
                    allKnownPosts.find { it.id == postId || it.effectiveOriginalId() == postId || it.shareLinkId == postId }
                } else null
                val resolvedThumb = resolvePostThumb(postObj, baseNotif.postImageResName)
                val cleanHandle = baseNotif.actorHandle.removePrefix("@").trim()
                val matchedPeep = peeps.firstOrNull { peep ->
                    (baseNotif.actorId.isNotBlank() && peep.id == baseNotif.actorId) ||
                        (cleanHandle.isNotBlank() && peep.handle.removePrefix("@").equals(cleanHandle, ignoreCase = true))
                }
                val extractedFromBody = Regex("""^(.+?)\s+highlighted a comment""", RegexOption.IGNORE_CASE)
                    .find(baseNotif.titleText.ifBlank { baseNotif.previewText }.replace("✨️", "").replace("✨", "").trim())
                    ?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val actorDisplay = baseNotif.actorName
                    .takeIf { it.isNotBlank() && !it.equals("User", ignoreCase = true) }
                    ?: matchedPeep?.name?.takeIf { it.isNotBlank() }
                    ?: extractedFromBody.takeIf { it.isNotBlank() }
                    ?: cleanHandle.ifBlank { "Someone" }
                nonPostItems.add(
                    baseNotif.copy(
                        type = ActivityNotificationType.COMMENT_HIGHLIGHT,
                        postId = postId.ifBlank { baseNotif.postId },
                        actorName = actorDisplay,
                        titleText = "$actorDisplay highlighted a comment for you to check out",
                        previewText = "On your post",
                        actorAvatarResName = resolvedActorAv,
                        postImageResName = if (resolvedThumb.isNotBlank()) resolvedThumb else baseNotif.postImageResName
                    )
                )
            } else if (isOrbitLiveNotif) {
                nonPostItems.add(baseNotif.copy(type = ActivityNotificationType.ORBIT_LIVE, postImageResName = ""))
            } else if (isLiveNotif) {
                nonPostItems.add(baseNotif.copy(type = ActivityNotificationType.LIVE_NOTIFICATION, postImageResName = ""))
            } else if (isWaveMentionNotif) {
                val matchedWave = resolveWaveForMention(baseNotif)
                nonPostItems.add(
                    baseNotif.copy(
                        type = ActivityNotificationType.WAVE_MENTION,
                        waveName = matchedWave?.name?.ifBlank { baseNotif.waveName } ?: baseNotif.waveName,
                        waveAvatar = resolvedActorAv,
                        actorAvatarResName = resolvedActorAv,
                        isVerified = matchedWave?.isVerified ?: baseNotif.isVerified,
                        postImageResName = ""
                    )
                )
            } else if (isWaveNotif) {
                // Wave post updates are excluded from Notifications screen
                continue
            } else if (isFollowNotif) {
                nonPostItems.add(baseNotif.copy(postImageResName = ""))
            } else if (postId.isNotBlank() && (isLike || isComment)) {
                val postObj = allKnownPosts.find { it.id == postId || it.effectiveOriginalId() == postId || it.shareLinkId == postId }
                val resolvedThumb = resolvePostThumb(postObj, baseNotif.postImageResName)
                val thumbNotif = baseNotif.copy(
                    postId = postId,
                    postImageResName = if (resolvedThumb.isNotBlank()) resolvedThumb else baseNotif.postImageResName
                )
                if (isLike) {
                    postLikesMap.getOrPut(postId) { mutableListOf() }.add(thumbNotif)
                } else {
                    postCommentsMap.getOrPut(postId) { mutableListOf() }.add(thumbNotif)
                }
            } else if (postId.isNotBlank() && baseNotif.type != ActivityNotificationType.NEW_MESSAGE && baseNotif.type != ActivityNotificationType.STORY_NOTIFICATION && baseNotif.type != ActivityNotificationType.STORY_MENTION) {
                val postObj = allKnownPosts.find { it.id == postId || it.effectiveOriginalId() == postId || it.shareLinkId == postId }
                val resolvedThumb = resolvePostThumb(postObj, baseNotif.postImageResName)
                nonPostItems.add(
                    baseNotif.copy(
                        postId = postId,
                        postImageResName = if (resolvedThumb.isNotBlank()) resolvedThumb else baseNotif.postImageResName
                    )
                )
            } else {
                nonPostItems.add(baseNotif)
            }
        }

        val result = mutableListOf<ActivityNotificationItem>()
        // Add aggregated post likes groups
        for ((postId, list) in postLikesMap) {
            val latest = list.maxByOrNull { it.createdAtEpoch } ?: list.first()
            val postObj = allKnownPosts.find { it.id == postId || it.effectiveOriginalId() == postId || it.shareLinkId == postId }
            val thumbnail = resolvePostThumb(postObj, latest.postImageResName)

            val orderedLikers = linkedMapOf<String, Pair<String, String>>() // key -> (avatar, name)
            list.sortedByDescending { it.createdAtEpoch }.forEach { item ->
                item.actorAvatars.forEachIndexed { idx, av ->
                    val trimmed = av.trim()
                    if (trimmed.isNotBlank()) {
                        val name = item.actorNames.getOrNull(idx).orEmpty().ifBlank { item.actorName }
                        orderedLikers.putIfAbsent("av_$trimmed", trimmed to name)
                    }
                }
                val av = resolveActorAvatar(item)
                val actorKey = item.actorId.ifBlank { item.actorHandle.removePrefix("@").lowercase() }.ifBlank { item.actorName.lowercase() }.ifBlank { av }
                if (av.isNotBlank()) {
                    orderedLikers.putIfAbsent(actorKey, av to item.actorName)
                }
            }
            cachedLikerAvatarsByPost[postId].orEmpty().forEach { cachedAv ->
                val trimmed = cachedAv.trim()
                if (trimmed.isNotBlank() && orderedLikers.values.none { it.first == trimmed }) {
                    orderedLikers.putIfAbsent("cache_$trimmed", trimmed to "")
                }
            }

            val stackedAvatars = orderedLikers.values.map { it.first }.filter { it.isNotBlank() }.distinct().take(3)
            val stackedNames = orderedLikers.values.map { it.second }.filter { it.isNotBlank() }.distinct().take(3)
            val totalLikesCount = maxOf(
                list.size,
                list.maxOfOrNull { it.actorsTotalCount } ?: 1,
                stackedAvatars.size
            )
            val titleText = if (totalLikesCount > 1) "$totalLikesCount+ new likes" else "1 new like"
            result.add(
                latest.copy(
                    id = "grouped_likes_$postId",
                    postId = postId,
                    titleText = titleText,
                    previewText = "On your post",
                    postImageResName = thumbnail,
                    actorAvatarResName = stackedAvatars.firstOrNull() ?: latest.actorAvatarResName,
                    actorAvatars = stackedAvatars,
                    actorNames = stackedNames.ifEmpty { latest.actorNames },
                    actorsTotalCount = totalLikesCount,
                    isRead = list.all { it.isRead }
                )
            )
        }

        // Add aggregated post comments groups
        for ((postId, list) in postCommentsMap) {
            val latest = list.maxByOrNull { it.createdAtEpoch } ?: list.first()
            val postObj = allKnownPosts.find { it.id == postId || it.effectiveOriginalId() == postId || it.shareLinkId == postId }
            val thumbnail = resolvePostThumb(postObj, latest.postImageResName)

            val orderedCommenters = linkedMapOf<String, Pair<String, String>>() // key -> (avatar, name)
            list.sortedByDescending { it.createdAtEpoch }.forEach { item ->
                item.actorAvatars.forEachIndexed { idx, av ->
                    val trimmed = av.trim()
                    if (trimmed.isNotBlank()) {
                        val name = item.actorNames.getOrNull(idx).orEmpty().ifBlank { item.actorName }
                        orderedCommenters.putIfAbsent("av_$trimmed", trimmed to name)
                    }
                }
                val av = resolveActorAvatar(item)
                val actorKey = item.actorId.ifBlank { item.actorHandle.removePrefix("@").lowercase() }.ifBlank { item.actorName.lowercase() }.ifBlank { av }
                if (av.isNotBlank()) {
                    orderedCommenters.putIfAbsent(actorKey, av to item.actorName)
                }
            }

            val stackedAvatars = orderedCommenters.values.map { it.first }.filter { it.isNotBlank() }.distinct().take(3)
            val stackedNames = orderedCommenters.values.map { it.second }.filter { it.isNotBlank() }.distinct().take(3)
            val totalCommentsCount = maxOf(
                list.size,
                list.maxOfOrNull { it.actorsTotalCount } ?: 1,
                stackedAvatars.size
            )
            val titleText = if (totalCommentsCount > 1) "$totalCommentsCount+ new comments" else "1 new comment"
            result.add(
                latest.copy(
                    id = "grouped_comments_$postId",
                    titleText = titleText,
                    previewText = "On your post",
                    postImageResName = thumbnail,
                    actorAvatarResName = stackedAvatars.firstOrNull() ?: latest.actorAvatarResName,
                    actorAvatars = stackedAvatars,
                    actorNames = stackedNames.ifEmpty { latest.actorNames },
                    actorsTotalCount = totalCommentsCount,
                    isRead = list.all { it.isRead }
                )
            )
        }

        (nonPostItems + result).sortedByDescending { it.createdAtEpoch }
    }

    val filteredNotifications = remember(groupedNotifications, requestsTabItems, selectedFilter) {
        when (selectedFilter) {
            "REQUESTS" -> requestsTabItems
            "MENTION" -> groupedNotifications.filter {
                it.type == ActivityNotificationType.STORY_MENTION ||
                    it.type == ActivityNotificationType.WAVE_MENTION ||
                    it.type == ActivityNotificationType.COMMENT_HIGHLIGHT ||
                    it.titleText.contains("mention", true) ||
                    it.previewText.contains("@")
            }
            "WAVE" -> groupedNotifications.filter {
                it.type == ActivityNotificationType.WAVE_MENTION
            }
            "STORY" -> groupedNotifications.filter {
                it.type == ActivityNotificationType.STORY_NOTIFICATION || it.type == ActivityNotificationType.STORY_MENTION
            }
            "POST_COMMENT" -> groupedNotifications.filter {
                it.type == ActivityNotificationType.POST_COMMENT || it.type == ActivityNotificationType.COMMENT_HIGHLIGHT || it.titleText.contains("comment", true)
            }
            "NEW_POST" -> groupedNotifications.filter {
                it.type == ActivityNotificationType.NEW_POST
            }
            else -> groupedNotifications.filter { it.type != ActivityNotificationType.FOLLOW_REQUEST }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("mega_notifications_screen")
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 0.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("notifications_screen_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_notification_bolt),
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val notifStrings = com.example.data.LocalAppLanguage.current.localizedStrings
                    Text(
                        text = notifStrings.notificationsTitle,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("notifications_header_title")
                    )
                }
            }

            val notifActionStrings = com.example.data.LocalAppLanguage.current.localizedStrings
            TextButton(
                onClick = {
                    localBroadcasts.forEach { onMarkBroadcastRead?.invoke(it.id) }
                    onMarkAllRead()
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("notifications_mark_all_read_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = DeepPurplePrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(notifActionStrings.markAllReadLabel, color = DeepPurplePrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Subtitle
        Text(
            text = "Live Activity • Requests✨️ • Mentions ⚡ • Waves • Stories • Comments",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 4.dp)
        )

        // Filter Chips: All | Requests✨️ | Mentions ⚡ | Waves 🌊 | Stories 📸 | Comments 💭 | Posts
        val notifChipStrings = com.example.data.LocalAppLanguage.current.localizedStrings
        val filterOptions = remember(notifChipStrings) {
            listOf(
                "LIVES" to "Lives 🔴",
                "ALL" to notifChipStrings.allLabel,
                "REQUESTS" to "${notifChipStrings.requestsLabel}✨️",
                "MENTION" to "Mentions ⚡",
                "WAVE" to "${notifChipStrings.channelsTab} 🌊",
                "STORY" to "Stories 📸",
                "POST_COMMENT" to "${notifChipStrings.commentsLabel} 💭",
                "NEW_POST" to "Posts"
            )
        }
        val filterScrollState = rememberScrollState()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(filterScrollState)
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("notifications_filter_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filterOptions.forEach { (key, label) ->
                val isReqTab = key == "REQUESTS"
                val reqCount = requestsTabItems.count {
                    it.type == ActivityNotificationType.FOLLOW_REQUEST || !it.isRead
                }
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key },
                    label = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, fontSize = 12.sp)
                            if (isReqTab && reqCount > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (selectedFilter == key) Color.White.copy(alpha = 0.25f)
                                            else DeepPurplePrimary
                                        )
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = reqCount.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DeepPurplePrimary,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("notifications_filter_$key")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

        var horizontalDragAccumulator by remember { mutableStateOf(0f) }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(selectedFilter) {
                    detectHorizontalDragGestures(
                        onDragStart = { horizontalDragAccumulator = 0f },
                        onDragEnd = {
                            val currentIndex = filterOptions.indexOfFirst { it.first == selectedFilter }.coerceAtLeast(0)
                            if (horizontalDragAccumulator < -80f && currentIndex < filterOptions.lastIndex) {
                                selectedFilter = filterOptions[currentIndex + 1].first
                            } else if (horizontalDragAccumulator > 80f && currentIndex > 0) {
                                selectedFilter = filterOptions[currentIndex - 1].first
                            }
                            horizontalDragAccumulator = 0f
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            horizontalDragAccumulator += dragAmount
                        }
                    )
                }
                .testTag("notifications_list"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedFilter == "LIVES") {
                if (activeLiveStreams.isEmpty()) {
                    item(key = "empty_lives_item") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No live broadcasts right now", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    items(activeLiveStreams.size, key = { index -> "live_stream_${activeLiveStreams[index].id}" }) { index ->
                        val stream = activeLiveStreams[index]
                        val isEnded = stream.status.equals("ended", true) || stream.ended_at != null
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onJoinLiveStream?.invoke(stream)
                                }
                                .testTag("live_notification_item_${stream.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .border(2.dp, Color.Red, CircleShape)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                ) {
                                    MegaAvatar(
                                        avatarResName = stream.host_avatar_url.orEmpty(),
                                        name = stream.host_name.orEmpty().ifBlank { "User" },
                                        size = 44.dp,
                                        isOnline = !isEnded,
                                        useLogoFallback = true
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isEnded) "${stream.host_name.orEmpty()} Live ended" else "${stream.host_name.orEmpty().ifBlank { "User" }} is Live!",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = if (isEnded) "Ended" else "Tap to watch • ${stream.title.ifBlank { "Live broadcast" }}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (selectedFilter == "ALL" && followRequests.isNotEmpty()) {
                item(key = "follow_requests_summary_banner") {
                    Surface(
                        color = SoftPurpleTint.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedFilter = "REQUESTS" }
                            .testTag("notifications_follow_requests_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurplePrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PersonAdd,
                                    contentDescription = "Follow requests",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Follow Requests (${followRequests.size})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = followRequests.firstOrNull()?.let {
                                        "${it.actorName} and ${followRequests.size - 1} others"
                                            .takeIf { followRequests.size > 1 }
                                            ?: "${it.actorName} requested to follow you"
                                    } ?: "Approve or ignore requests",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "View requests",
                                tint = DeepPurplePrimary
                            )
                        }
                    }
                }
            }

            if (filteredNotifications.isEmpty()) {
                item(key = "empty_notifications_item") {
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
                                    imageVector = if (selectedFilter == "REQUESTS") Icons.Filled.PersonAdd else Icons.Filled.NotificationsNone,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary.copy(alpha = alphaAnim),
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = when (selectedFilter) {
                                    "REQUESTS" -> "No new followers or follow requests yet"
                                    "WAVE" -> "No Wave mentions yet"
                                    else -> "Empty state,your pop ups for posts and comments will appear here"
                                },
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary.copy(alpha = alphaAnim),
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp,
                                modifier = Modifier.testTag("notifications_empty_state_text")
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredNotifications,
                    key = { it.id }
                ) { notif ->
                val openNotifTarget: () -> Unit = openNotif@{
                            val isBroadcastMaint = notif.type == ActivityNotificationType.BROADCAST_MAINTENANCE ||
                                notif.type == ActivityNotificationType.BROADCAST_MAINTENANCE_DONE
                            val isBroadcastAnnounce = notif.type == ActivityNotificationType.BROADCAST_ANNOUNCEMENT
                            if (isBroadcastMaint || isBroadcastAnnounce) {
                                val rawBroadcastKey = notif.id.removePrefix("broadcast_")
                                onMarkBroadcastRead?.invoke(rawBroadcastKey)
                                if (isBroadcastMaint) {
                                    onOpenMaintenanceDetails?.invoke()
                                } else {
                                    onOpenAnnouncementApp?.invoke() ?: onBack()
                                }
                                return@openNotif
                            }

                            // 1. Mark as read
                            onMarkNotificationRead(notif.id)

                            // 1a. Orbit live notification: open Orbit join / ended summary / already inside safely
                            val link = notif.commentId.ifBlank { notif.postId }.trim()
                            val isOrbitLiveClick = notif.type == ActivityNotificationType.ORBIT_LIVE ||
                                link.contains("/orbit", ignoreCase = true)
                            if (isOrbitLiveClick) {
                                onOpenOrbitNotification?.invoke(notif)
                                return@openNotif
                            }

                            // 1b. Live notification: validate active stream and open Live or toast "Live is no longer ongoing"
                            val isLiveNotifClick = notif.type == ActivityNotificationType.LIVE_NOTIFICATION ||
                                link.startsWith("/live", ignoreCase = true) ||
                                link.startsWith("live/", ignoreCase = true) ||
                                notif.titleText.contains("went live", ignoreCase = true) ||
                                notif.titleText.contains("is live", ignoreCase = true)
                            if (isLiveNotifClick) {
                                if (onOpenLiveNotification != null) {
                                    onOpenLiveNotification(notif)
                                } else {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Live is no longer ongoing",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                                return@openNotif
                            }

                            // 1aa. Verified notification: open own profile
                            if (notif.type == ActivityNotificationType.VERIFIED ||
                                link.equals("/profile", ignoreCase = true)
                            ) {
                                val selfPeep = PeepEntity(
                                    id = "self_user",
                                    name = userProfile.name.ifBlank { notif.actorName.ifBlank { "Me" } },
                                    handle = userProfile.handle,
                                    city = userProfile.city,
                                    roleBio = userProfile.bio,
                                    avatarResName = userProfile.avatarResName,
                                    isVerified = userProfile.isVerified
                                )
                                onOpenAuthorProfile(selfPeep)
                                return@openNotif
                            }

                            // 1b. Follow / Follow request notification: open actor's profile
                            if (notif.type == ActivityNotificationType.NEW_FOLLOWER ||
                                notif.type == ActivityNotificationType.FOLLOW_REQUEST
                            ) {
                                val targetActorId = notif.actorId.ifBlank { notif.postId }
                                val cleanHandle = notif.actorHandle.removePrefix("@").trim()
                                val matchedPeep = peeps.firstOrNull {
                                    (targetActorId.isNotBlank() && it.id == targetActorId) ||
                                        (cleanHandle.isNotBlank() && it.handle.removePrefix("@").equals(cleanHandle, ignoreCase = true))
                                } ?: PeepEntity(
                                    id = targetActorId.ifBlank { cleanHandle },
                                    name = notif.actorName.ifBlank { cleanHandle.ifBlank { "User" } },
                                    handle = if (cleanHandle.isNotBlank()) "@$cleanHandle" else "@user",
                                    city = "",
                                    roleBio = "",
                                    avatarResName = notif.actorAvatarResName
                                )
                                onOpenAuthorProfile(matchedPeep)
                                return@openNotif
                            }

                            // 2. Comment Notification: Always open full-screen post with comments internally
                            // so navigating back returns to Notifications screen and NEVER to Updates screen
                            val isCommentNotif = notif.type == ActivityNotificationType.POST_COMMENT ||
                                notif.type == ActivityNotificationType.COMMENT_HIGHLIGHT ||
                                notif.titleText.contains("comment", ignoreCase = true) ||
                                notif.previewText.contains("commented", ignoreCase = true)

                            if (isCommentNotif) {
                                val targetPostId = notif.postId.removePrefix("/p/").removePrefix("/s/").substringBefore("/").substringBefore("?").trim().ifBlank {
                                    if (notif.commentId.startsWith("/p/")) {
                                        notif.commentId.removePrefix("/p/").substringBefore("/").substringBefore("?").trim()
                                    } else ""
                                }
                                if (targetPostId.isNotBlank()) {
                                    if (!notif.commentId.startsWith("/")) {
                                        selectedCommentIdForDetail = notif.commentId.ifBlank { null }
                                    }
                                    selectedPostIdForDetail = targetPostId
                                    return@openNotif
                                }
                            }

                            // 2b. Wave Notification / Wave Mention: open exact waveId + highlight postId if present
                            if (notif.type == ActivityNotificationType.WAVE_MENTION ||
                                notif.type == ActivityNotificationType.WAVE_NOTIFICATION ||
                                link.startsWith("/wave/", ignoreCase = true) ||
                                link.startsWith("wave/", ignoreCase = true) ||
                                link.startsWith("/join/", ignoreCase = true)
                            ) {
                                val targetWaveId = notif.channelId.ifBlank {
                                    link.removePrefix("/wave/")
                                        .removePrefix("wave/")
                                        .removePrefix("/join/")
                                        .substringBefore("/")
                                        .substringBefore("?")
                                        .substringBefore("#")
                                        .trim()
                                        .ifBlank { notif.postId.trim() }
                                }
                                val targetPostFromLink = link.substringAfter("#post=", "")
                                    .ifBlank { notif.postId.takeIf { it.isNotBlank() && it != targetWaveId }.orEmpty() }
                                    .trim()
                                if (targetWaveId.isNotBlank()) {
                                    val targetRouteArg = if (targetPostFromLink.isNotBlank()) {
                                        "$targetWaveId#post=$targetPostFromLink"
                                    } else {
                                        targetWaveId
                                    }
                                    onOpenWave?.invoke(targetRouteArg)
                                    return@openNotif
                                }
                            }

                            // 3. Navigate other links using link_url
                            when {
                                link.startsWith("/p/") -> {
                                    val postId = link.removePrefix("/p/").substringBefore("/").substringBefore("?").trim()
                                    if (postId.isNotBlank()) {
                                        if (onOpenPost != null) {
                                            onOpenPost(postId)
                                        } else {
                                            selectedPostIdForDetail = postId
                                        }
                                    } else if (notif.postId.isNotBlank()) {
                                        val altPostId = notif.postId.removePrefix("/p/").substringBefore("/").substringBefore("?").trim()
                                        if (onOpenPost != null) {
                                            onOpenPost(altPostId)
                                        } else {
                                            selectedPostIdForDetail = altPostId
                                        }
                                    }
                                }
                                link.startsWith("/s/") || link.startsWith("/share/") -> {
                                    val postId = link.removePrefix("/s/").removePrefix("/share/").substringBefore("/").substringBefore("?").trim()
                                    if (postId.isNotBlank()) {
                                        if (onOpenPost != null) {
                                            onOpenPost(postId)
                                        } else {
                                            selectedPostIdForDetail = postId
                                        }
                                    }
                                }
                                link.startsWith("/@") -> {
                                    val username = link.removePrefix("/@").substringBefore("/").trim()
                                    if (username.isNotBlank()) {
                                        val peep = peeps.firstOrNull { it.handle.removePrefix("@").equals(username, ignoreCase = true) }
                                        if (peep != null) {
                                            onOpenAuthorProfile(peep)
                                        } else {
                                            onOpenAuthorProfile(PeepEntity(id = username, name = username, handle = "@$username", city = "", roleBio = ""))
                                        }
                                    }
                                }
                                link.startsWith("/messages") -> {
                                    val targetChat = notif.targetChatId.ifBlank { notif.postId }
                                    onOpenChat?.invoke(targetChat)
                                }
                                link.isBlank() -> {
                                    // OLD notifications where link_url = NULL/blank
                                    val cleanPostId = notif.postId.removePrefix("/p/").removePrefix("/s/").substringBefore("/").substringBefore("?").trim()
                                    if (cleanPostId.isNotBlank()) {
                                        if (onOpenPost != null) {
                                            onOpenPost(cleanPostId)
                                        } else {
                                            selectedPostIdForDetail = cleanPostId
                                        }
                                    }
                                }
                                else -> {
                                    val cleanPostId = notif.postId.removePrefix("/p/").removePrefix("/s/").removePrefix("/share/").substringBefore("/").substringBefore("?").trim()
                                    if (cleanPostId.isNotBlank()) {
                                        if (onOpenPost != null) {
                                            onOpenPost(cleanPostId)
                                        } else {
                                            selectedPostIdForDetail = cleanPostId
                                        }
                                    }
                                }
                            }
                        }
                val bgTint = if (!notif.isRead) SoftPurpleTint.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                Surface(
                    color = bgTint,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { openNotifTarget() }
                        .testTag("notification_item_${notif.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val cleanPostId = notif.postId.removePrefix("/p/").removePrefix("/s/").substringBefore("/").substringBefore("?").trim()
                            .ifBlank { notif.id.removePrefix("grouped_likes_").removePrefix("grouped_comments_") }
                        val isLikeRow = notif.type.name.contains("LIKE", ignoreCase = true) ||
                            notif.titleText.contains("like", ignoreCase = true) ||
                            notif.previewText.contains("liked", ignoreCase = true)
                        val isCommentRow = notif.type == ActivityNotificationType.POST_COMMENT ||
                            notif.titleText.contains("comment", ignoreCase = true) ||
                            notif.previewText.contains("comment", ignoreCase = true)
                        val stackedAvatars = notif.actorAvatars.filter { it.isNotBlank() }.distinct().take(3)
                        val isStackedRow = (isLikeRow || isCommentRow) && stackedAvatars.size > 1
                        val isBroadcastRow = notif.type == ActivityNotificationType.BROADCAST_MAINTENANCE ||
                            notif.type == ActivityNotificationType.BROADCAST_MAINTENANCE_DONE ||
                            notif.type == ActivityNotificationType.BROADCAST_ANNOUNCEMENT
                        val isWaveMentionRow = notif.type == ActivityNotificationType.WAVE_MENTION
                        val matchedNotifWave = if (isWaveMentionRow) {
                            val cleanLink = notif.commentId.trim()
                            val resolvedWaveId = notif.channelId.trim().ifBlank {
                                when {
                                    cleanLink.startsWith("/wave/", true) -> cleanLink.removePrefix("/wave/")
                                    cleanLink.startsWith("wave/", true) -> cleanLink.removePrefix("wave/")
                                    cleanLink.startsWith("/join/", true) -> cleanLink.removePrefix("/join/")
                                    else -> ""
                                }.substringBefore("/").substringBefore("?").substringBefore("#").trim()
                            }.ifBlank { notif.postId.trim() }
                            val targetWaveName = notif.waveName.trim().ifBlank { notif.actorName.trim() }
                            channels.firstOrNull { ch ->
                                (resolvedWaveId.isNotBlank() && (ch.id.equals(resolvedWaveId, ignoreCase = true) || ch.shareLinkId.equals(resolvedWaveId, ignoreCase = true))) ||
                                    (targetWaveName.isNotBlank() && ch.name.equals(targetWaveName, ignoreCase = true))
                            }
                        } else null
                        if (isBroadcastRow) {
                            val emojiIcon = when (notif.type) {
                                ActivityNotificationType.BROADCAST_MAINTENANCE -> "🛠️"
                                ActivityNotificationType.BROADCAST_MAINTENANCE_DONE -> "✅"
                                else -> "📢"
                            }
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4A0E8A).copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = emojiIcon, fontSize = 22.sp)
                            }
                        } else if (isStackedRow) {
                            Box(
                                modifier = Modifier
                                    .width((28 + (stackedAvatars.size - 1) * 13 + 14).dp)
                                    .height(46.dp)
                                    .clickable {
                                        activePeepsSheetPostId = cleanPostId
                                        activePeepsSheetIsLike = isLikeRow
                                        showPeepsSheet = true
                                    }
                                    .testTag("notification_stacked_avatars_${notif.id}"),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                stackedAvatars.forEachIndexed { idx, avatarSrc ->
                                    val circleSize = 28.dp
                                    val offsetX = (idx * 13).dp
                                    Box(
                                        modifier = Modifier
                                            .offset(x = offsetX)
                                            .size(circleSize)
                                            .clip(CircleShape)
                                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                            .clickable {
                                                activePeepsSheetPostId = cleanPostId
                                                activePeepsSheetIsLike = isLikeRow
                                                showPeepsSheet = true
                                            }
                                            .testTag("notification_stacked_avatar_${notif.id}_$idx")
                                    ) {
                                        MegaAvatar(
                                            avatarResName = avatarSrc,
                                            name = notif.actorNames.getOrNull(idx).orEmpty().ifBlank { notif.actorName },
                                            size = circleSize,
                                            isOnline = false,
                                            useLogoFallback = true
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(if (isLikeRow) Color(0xFFEF4444) else DeepPurplePrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isLikeRow) Icons.Filled.Favorite else Icons.Filled.ChatBubble,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = if (cleanPostId.isNotBlank() && (isLikeRow || isCommentRow)) {
                                    Modifier.clickable {
                                        activePeepsSheetPostId = cleanPostId
                                        activePeepsSheetIsLike = isLikeRow
                                        showPeepsSheet = true
                                    }
                                } else Modifier
                            ) {
                                val matchedActorPeep = peeps.firstOrNull { p ->
                                    (notif.actorId.isNotBlank() && p.id == notif.actorId) ||
                                        (notif.actorHandle.isNotBlank() && p.handle.removePrefix("@").equals(notif.actorHandle.removePrefix("@"), ignoreCase = true))
                                }
                                val waveMentionAvatar = if (isWaveMentionRow) {
                                    matchedActorPeep?.avatarResName?.trim()?.takeIf {
                                        it.isNotBlank() && !it.equals("null", true) && !it.equals("none", true) && !it.equals("MC", true)
                                    } ?: notif.actorAvatarResName.trim().takeIf {
                                        it.isNotBlank() && !it.equals("null", true) && !it.equals("none", true) && !it.equals("MC", true)
                                    }.orEmpty()
                                } else {
                                    stackedAvatars.firstOrNull() ?: notif.actorAvatarResName
                                }
                                val avatarDisplayName = if (isWaveMentionRow) {
                                    notif.actorName.ifBlank { notif.actorHandle.removePrefix("@").ifBlank { "User" } }
                                } else {
                                    notif.actorName
                                }
                                MegaAvatar(
                                    avatarResName = waveMentionAvatar,
                                    name = avatarDisplayName,
                                    size = 46.dp,
                                    isOnline = if (isWaveMentionRow) false else (matchedActorPeep?.isOnline == true),
                                    useLogoFallback = if (isWaveMentionRow) false else true
                                )
                                val badgeColor = when {
                                    isLikeRow -> Color(0xFFEF4444)
                                    notif.type == ActivityNotificationType.VERIFIED -> Color(0xFF4A0E8A)
                                    notif.type == ActivityNotificationType.ORBIT_LIVE -> Color(0xFF7C3AED)
                                    notif.type == ActivityNotificationType.LIVE_NOTIFICATION -> Color(0xFFEF4444)
                                    notif.type == ActivityNotificationType.STORY_MENTION -> Color(0xFFF59E0B)
                                    notif.type == ActivityNotificationType.NEW_MESSAGE -> Color(0xFF2563EB)
                                    notif.type == ActivityNotificationType.WAVE_NOTIFICATION ||
                                        notif.type == ActivityNotificationType.WAVE_MENTION -> Color(0xFF7C3AED)
                                    notif.type == ActivityNotificationType.STORY_NOTIFICATION -> Color(0xFFEC4899)
                                    notif.type == ActivityNotificationType.POST_COMMENT -> DeepPurplePrimary
                                    notif.type == ActivityNotificationType.COMMENT_HIGHLIGHT -> Color(0xFFF59E0B)
                                    notif.type == ActivityNotificationType.NEW_FOLLOWER -> Color(0xFF7C3AED)
                                    notif.type == ActivityNotificationType.FOLLOW_REQUEST -> DeepPurplePrimary
                                    else -> DeepPurplePrimary
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (notif.type == ActivityNotificationType.ORBIT_LIVE) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_notification_orbit_planet),
                                            contentDescription = "Orbit live",
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    } else if (notif.type == ActivityNotificationType.STORY_MENTION) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_notification_bolt),
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = when {
                                                isLikeRow -> Icons.Filled.Favorite
                                                notif.type == ActivityNotificationType.VERIFIED -> Icons.Filled.Verified
                                                notif.type == ActivityNotificationType.LIVE_NOTIFICATION -> Icons.Filled.Videocam
                                                notif.type == ActivityNotificationType.NEW_MESSAGE -> Icons.Filled.ChatBubbleOutline
                                                notif.type == ActivityNotificationType.WAVE_NOTIFICATION ||
                                                    notif.type == ActivityNotificationType.WAVE_MENTION -> Icons.Filled.AutoAwesome
                                                notif.type == ActivityNotificationType.STORY_NOTIFICATION -> Icons.Filled.AddPhotoAlternate
                                                notif.type == ActivityNotificationType.POST_COMMENT -> Icons.Filled.ChatBubbleOutline
                                                notif.type == ActivityNotificationType.NEW_FOLLOWER ||
                                                    notif.type == ActivityNotificationType.FOLLOW_REQUEST -> Icons.Filled.PersonAdd
                                                else -> Icons.Filled.AutoAwesome
                                            },
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        val isMentionLike = notif.type == ActivityNotificationType.STORY_MENTION ||
                            notif.type == ActivityNotificationType.COMMENT_HIGHLIGHT ||
                            notif.titleText.contains("mention", true) ||
                            notif.titleText.contains("highlight", true) ||
                            notif.previewText.contains("mention", true) ||
                            notif.previewText.contains("highlighted a comment", true)
                        val displayTitle = if (notif.type == ActivityNotificationType.WAVE_MENTION) {
                            notif.titleText.ifBlank { notif.waveName.ifBlank { notif.actorName.ifBlank { "Wave" } } }
                        } else if (isMentionLike) {
                            notif.titleText.replace("✨️", "").replace("✨", "").trim()
                        } else {
                            notif.titleText
                        }
                        val displayPreview = if (notif.type == ActivityNotificationType.WAVE_MENTION) {
                            notif.previewText
                        } else if (isMentionLike) {
                            notif.previewText.replace("✨️", "").replace("✨", "").trim()
                        } else {
                            notif.previewText
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            val badgeDir = com.example.ui.components.LocalMegaChatBadgeDirectory.current
                            val isNotifActorOwner = com.example.ui.components.isOwnerIdentity(
                                name = notif.actorName,
                                handle = notif.actorHandle,
                                userId = notif.actorId,
                                directory = badgeDir
                            )
                            val isWaveRow = notif.type == ActivityNotificationType.WAVE_MENTION
                            val effectiveRowIsOwner = if (isWaveRow) false else isNotifActorOwner
                            val showVerified = if (isWaveRow) {
                                (matchedNotifWave?.isVerified == true) || notif.isVerified || isNotifActorOwner
                            } else {
                                (notif.isVerified || isNotifActorOwner) &&
                                    notif.type != ActivityNotificationType.STORY_MENTION &&
                                    !notif.titleText.contains("mention", true) &&
                                    !notif.previewText.contains("mention", true)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isWaveRow) {
                                    val mentionerName = notif.actorName.ifBlank { notif.actorHandle.removePrefix("@").ifBlank { "Someone" } }
                                    val annotatedMentionTitle = buildAnnotatedString {
                                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)) {
                                            append(mentionerName)
                                        }
                                        withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = MaterialTheme.colorScheme.onBackground)) {
                                            append(" mentioned you in a Wave")
                                        }
                                    }
                                    Text(
                                        text = annotatedMentionTitle,
                                        fontSize = 13.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                } else {
                                    Text(
                                        text = displayTitle,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (showVerified || effectiveRowIsOwner) {
                                        com.example.ui.components.MegaChatVerifiedAndOwnerBadges(
                                            isVerified = showVerified,
                                            isOwner = effectiveRowIsOwner,
                                            badgeSize = 15.dp,
                                            leadingSpacing = 6.dp
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            if (notif.type == ActivityNotificationType.WAVE_MENTION) {
                                val mentionBodyColor = MaterialTheme.colorScheme.onSurfaceVariant
                                com.example.ui.components.LinkifiedText(
                                    text = displayPreview,
                                    color = mentionBodyColor,
                                    mentionColor = DeepPurplePrimary,
                                    mentionFontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = displayPreview,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (notif.type == ActivityNotificationType.BROADCAST_MAINTENANCE ||
                                        notif.type == ActivityNotificationType.BROADCAST_MAINTENANCE_DONE ||
                                        notif.type == ActivityNotificationType.BROADCAST_ANNOUNCEMENT
                                    ) {
                                        "MegaChat Go • ${notif.timeAgo}"
                                    } else if (notif.type == ActivityNotificationType.WAVE_MENTION ||
                                        (notif.type == ActivityNotificationType.VERIFIED && (notif.actorHandle.isBlank() || notif.actorHandle == "@user"))
                                    ) {
                                        notif.timeAgo
                                    } else {
                                        "${notif.actorHandle} • ${notif.timeAgo}"
                                    },
                                    fontSize = 11.sp,
                                    color = DeepPurplePrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                if (!isWaveRow && (showVerified || effectiveRowIsOwner)) {
                                    com.example.ui.components.MegaChatVerifiedAndOwnerBadges(
                                        isVerified = showVerified,
                                        isOwner = effectiveRowIsOwner,
                                        badgeSize = 12.dp,
                                        leadingSpacing = 6.dp
                                    )
                                }
                            }
                        }

                        if (notif.type == ActivityNotificationType.FOLLOW_REQUEST) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = DeepPurplePrimary,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onAcceptFollowRequest?.invoke(notif) }
                                        .testTag("follow_request_accept_${notif.id}")
                                ) {
                                    Text(
                                        text = "Accept",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onDeclineFollowRequest?.invoke(notif) }
                                        .testTag("follow_request_decline_${notif.id}")
                                ) {
                                    Text(
                                        text = "Decline",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        } else if (notif.type == ActivityNotificationType.NEW_FOLLOWER && onFollowBack != null) {
                            val targetActorId = notif.actorId.ifBlank { notif.postId }
                            val cleanHandle = notif.actorHandle.removePrefix("@").trim()
                            val isAlreadyFollowing = (targetActorId.isNotBlank() && followsPairs.any { (followerId, followingId) ->
                                followerId in myResolvedIds && followingId == targetActorId
                            }) ||
                                peeps.any {
                                    ((targetActorId.isNotBlank() && it.id == targetActorId) ||
                                        (cleanHandle.isNotBlank() && it.handle.removePrefix("@").equals(cleanHandle, ignoreCase = true))) &&
                                        it.isAdded
                                }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = if (isAlreadyFollowing) DeepPurplePrimary.copy(alpha = 0.14f) else DeepPurplePrimary,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(enabled = !isAlreadyFollowing) {
                                        onMarkNotificationRead(notif.id)
                                        onFollowBack(notif)
                                    }
                                    .testTag("notification_follow_back_${notif.id}")
                            ) {
                                Text(
                                    text = if (isAlreadyFollowing) "Following" else "Follow back",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAlreadyFollowing) DeepPurplePrimary else Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        } else if (notif.type == ActivityNotificationType.NEW_MESSAGE) {
                            Spacer(modifier = Modifier.width(10.dp))
                            MegaAvatar(
                                avatarResName = notif.actorAvatarResName,
                                name = notif.actorName,
                                size = 46.dp,
                                isOnline = false,
                                useLogoFallback = true,
                                ownerId = notif.actorId,
                                modifier = Modifier.testTag("notification_message_right_avatar_${notif.id}")
                            )
                        } else if (notif.type == ActivityNotificationType.BROADCAST_MAINTENANCE ||
                            notif.type == ActivityNotificationType.BROADCAST_MAINTENANCE_DONE ||
                            notif.type == ActivityNotificationType.BROADCAST_ANNOUNCEMENT
                        ) {
                            if (!notif.isRead) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF4A0E8A))
                                        .testTag("broadcast_unread_dot_${notif.id}")
                                )
                            }
                        } else if (isWaveMentionRow) {
                            val rawWaveThumb = notif.postImageResName.trim().takeIf { it.isNotBlank() }
                                ?: matchedNotifWave?.imageResName?.trim()?.takeIf { it.isNotBlank() && !it.equals("MC", true) }
                                ?: notif.waveAvatar.trim().takeIf { it.isNotBlank() && !it.equals("MC", true) }
                                ?: ""
                            if (rawWaveThumb.isNotBlank()) {
                                val effectiveWaveThumb = if (rawWaveThumb.endsWith(".mp4", ignoreCase = true) || rawWaveThumb.contains("megachat_videos", ignoreCase = true)) {
                                    rawWaveThumb.replace(Regex("""\.[a-zA-Z0-9]+$"""), ".jpg")
                                } else rawWaveThumb
                                val waveThumbRes = resolveDrawableId(effectiveWaveThumb)
                                if (waveThumbRes != null) {
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Image(
                                        painter = painterResource(id = waveThumbRes),
                                        contentDescription = "Wave thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { openNotifTarget() }
                                            .testTag("notification_wave_thumbnail_${notif.id}")
                                    )
                                } else {
                                    Spacer(modifier = Modifier.width(10.dp))
                                    AsyncImage(
                                        model = effectiveWaveThumb,
                                        contentDescription = "Wave thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { openNotifTarget() }
                                            .testTag("notification_wave_thumbnail_${notif.id}")
                                    )
                                }
                            }
                        } else if (notif.type != ActivityNotificationType.WAVE_NOTIFICATION &&
                            notif.type != ActivityNotificationType.WAVE_MENTION &&
                            notif.type != ActivityNotificationType.ORBIT_LIVE &&
                            notif.type != ActivityNotificationType.LIVE_NOTIFICATION &&
                            notif.type != ActivityNotificationType.NEW_FOLLOWER &&
                            notif.type != ActivityNotificationType.FOLLOW_REQUEST &&
                            notif.type != ActivityNotificationType.VERIFIED
                        ) {
                            val rawThumb = notif.postImageResName.trim()
                            val thumbRes = resolveDrawableId(rawThumb)
                            if (thumbRes != null) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Image(
                                    painter = painterResource(id = thumbRes),
                                    contentDescription = "Post thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { openNotifTarget() }
                                        .testTag("notification_post_thumbnail_${notif.id}")
                                )
                            } else if (rawThumb.isNotBlank()) {
                                Spacer(modifier = Modifier.width(10.dp))
                                val effectiveThumbUrl = if (rawThumb.endsWith(".mp4", ignoreCase = true) || rawThumb.contains("megachat_videos", ignoreCase = true)) {
                                    rawThumb.replace(Regex("""\.[a-zA-Z0-9]+$"""), ".jpg")
                                } else rawThumb
                                AsyncImage(
                                    model = effectiveThumbUrl,
                                    contentDescription = "Post thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { openNotifTarget() }
                                        .testTag("notification_post_thumbnail_${notif.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPeepsSheet && activePeepsSheetPostId.isNotBlank()) {
            PostActivityPeepsSheet(
                postId = activePeepsSheetPostId,
                isLike = activePeepsSheetIsLike,
                notifications = notifications,
                postComments = postComments,
                peeps = peeps,
                onDismiss = { showPeepsSheet = false },
                onOpenAuthorProfile = { peep ->
                    showPeepsSheet = false
                    onOpenAuthorProfile(peep)
                }
            )
        }
    }
}

data class PostActivityPeepItem(
    val id: String,
    val fullName: String,
    val handle: String,
    val avatarResName: String,
    val isVerified: Boolean,
    val timestampMillis: Long,
    val formattedTime: String = "",
    val peepEntity: PeepEntity
)

fun formatPostActivityPeepTimestamp(
    timestampMillis: Long,
    fallbackString: String = "",
    nowMs: Long = System.currentTimeMillis()
): String {
    val cleanFallback = fallbackString.trim()
    if (cleanFallback.equals("Just now", ignoreCase = true) ||
        cleanFallback.startsWith("Today ", ignoreCase = true) ||
        cleanFallback.startsWith("Yesterday ", ignoreCase = true) ||
        Regex("""^\d{1,2}\s+[A-Za-z]+\s+\d{4}$""").matches(cleanFallback)
    ) {
        return cleanFallback
    }

    if (timestampMillis <= 0L) return "Just now"

    val diffMs = (nowMs - timestampMillis).coerceAtLeast(0L)
    if (diffMs < 60_000L) {
        return "Just now"
    }

    val zone = java.time.ZoneId.systemDefault()
    val nowZoned = java.time.Instant.ofEpochMilli(nowMs).atZone(zone)
    val itemZoned = java.time.Instant.ofEpochMilli(timestampMillis).atZone(zone)
    val nowDate = nowZoned.toLocalDate()
    val itemDate = itemZoned.toLocalDate()

    return when {
        nowDate.isEqual(itemDate) -> {
            val timePart = itemZoned.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.US))
            "Today $timePart"
        }
        nowDate.minusDays(1).isEqual(itemDate) -> {
            val timePart = itemZoned.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.US))
            "Yesterday $timePart"
        }
        else -> {
            itemZoned.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.US))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostActivityPeepsSheet(
    postId: String,
    isLike: Boolean,
    notifications: List<ActivityNotificationItem>,
    postComments: Map<String, List<PostCommentItem>>,
    peeps: List<PeepEntity>,
    onDismiss: () -> Unit,
    onOpenAuthorProfile: (PeepEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var remotePeepItems by remember { mutableStateOf<List<PostActivityPeepItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    val cleanTargetPostId = remember(postId) {
        postId.removePrefix("/p/").removePrefix("/s/").substringBefore("/").substringBefore("?").trim()
    }

    // Build initial list from notifications and postComments
    val localPeepItems = remember(cleanTargetPostId, isLike, notifications, postComments, peeps) {
        val result = mutableListOf<PostActivityPeepItem>()
        val seenKeys = mutableSetOf<String>()

        fun addCandidate(
            rawId: String,
            rawName: String,
            rawHandle: String,
            rawAvatar: String,
            rawVerified: Boolean,
            timestampEpoch: Long,
            timeAgoText: String
        ) {
            val cleanHandle = rawHandle.removePrefix("@").trim()
            val matched = peeps.firstOrNull { p ->
                (rawId.isNotBlank() && p.id.equals(rawId, ignoreCase = true)) ||
                (cleanHandle.isNotBlank() && p.handle.removePrefix("@").equals(cleanHandle, ignoreCase = true)) ||
                (rawName.isNotBlank() && p.name.equals(rawName, ignoreCase = true))
            }

            val finalId = matched?.id ?: rawId.ifBlank { cleanHandle.ifBlank { java.util.UUID.randomUUID().toString() } }
            val key = finalId.lowercase()
            if (seenKeys.contains(key)) return
            seenKeys.add(key)

            val fullName = matched?.name?.takeIf { it.isNotBlank() } ?: rawName.takeIf { it.isNotBlank() } ?: cleanHandle.ifBlank { "User" }
            val finalAvatar = matched?.avatarResName?.takeIf { it.isNotBlank() && !it.equals("MC", true) } ?: rawAvatar.takeIf { it.isNotBlank() && !it.equals("MC", true) }.orEmpty()
            val finalVerified = matched?.isVerified ?: rawVerified
            val finalHandle = matched?.handle ?: (if (cleanHandle.isNotBlank()) "@$cleanHandle" else "@user")

            val finalPeepEntity = matched ?: PeepEntity(
                id = finalId,
                name = fullName,
                handle = finalHandle,
                city = "",
                avatarResName = finalAvatar,
                isVerified = finalVerified
            )

            val formattedTime = formatPostActivityPeepTimestamp(
                timestampMillis = timestampEpoch,
                fallbackString = timeAgoText
            )

            result.add(
                PostActivityPeepItem(
                    id = finalId,
                    fullName = fullName,
                    handle = finalHandle,
                    avatarResName = finalAvatar,
                    isVerified = finalVerified,
                    timestampMillis = timestampEpoch,
                    formattedTime = formattedTime,
                    peepEntity = finalPeepEntity
                )
            )
        }

        if (isLike) {
            val matchingLikesNotifs = notifications.filter { n ->
                val notifPostId = n.postId.removePrefix("/p/").removePrefix("/s/").substringBefore("/").substringBefore("?").trim()
                    .ifBlank { n.id.removePrefix("grouped_likes_").removePrefix("grouped_comments_") }
                notifPostId == cleanTargetPostId && (
                    n.type.name.contains("LIKE", ignoreCase = true) ||
                    n.titleText.contains("like", ignoreCase = true) ||
                    n.previewText.contains("liked", ignoreCase = true)
                )
            }
            matchingLikesNotifs.forEach { notif ->
                if (notif.actorAvatars.isNotEmpty()) {
                    notif.actorAvatars.forEachIndexed { idx, av ->
                        val name = notif.actorNames.getOrNull(idx).orEmpty().ifBlank { notif.actorName }
                        addCandidate(
                            rawId = if (idx == 0) notif.actorId else "",
                            rawName = name,
                            rawHandle = if (idx == 0) notif.actorHandle else "",
                            rawAvatar = av,
                            rawVerified = notif.isVerified,
                            timestampEpoch = notif.createdAtEpoch,
                            timeAgoText = notif.timeAgo
                        )
                    }
                } else {
                    addCandidate(
                        rawId = notif.actorId,
                        rawName = notif.actorName,
                        rawHandle = notif.actorHandle,
                        rawAvatar = notif.actorAvatarResName,
                        rawVerified = notif.isVerified,
                        timestampEpoch = notif.createdAtEpoch,
                        timeAgoText = notif.timeAgo
                    )
                }
            }
        } else {
            val comments = postComments[cleanTargetPostId].orEmpty()
            comments.forEach { comment ->
                addCandidate(
                    rawId = comment.userId,
                    rawName = comment.authorName,
                    rawHandle = comment.authorHandle,
                    rawAvatar = comment.authorAvatarResName,
                    rawVerified = comment.isVerified,
                    timestampEpoch = comment.createdAt,
                    timeAgoText = comment.timeAgo
                )
            }
            val matchingCommentNotifs = notifications.filter { n ->
                val notifPostId = n.postId.removePrefix("/p/").removePrefix("/s/").substringBefore("/").substringBefore("?").trim()
                    .ifBlank { n.id.removePrefix("grouped_likes_").removePrefix("grouped_comments_") }
                notifPostId == cleanTargetPostId && (
                    n.type == ActivityNotificationType.POST_COMMENT ||
                    n.titleText.contains("comment", ignoreCase = true) ||
                    n.previewText.contains("comment", ignoreCase = true)
                )
            }
            matchingCommentNotifs.forEach { notif ->
                addCandidate(
                    rawId = notif.actorId,
                    rawName = notif.actorName,
                    rawHandle = notif.actorHandle,
                    rawAvatar = notif.actorAvatarResName,
                    rawVerified = notif.isVerified,
                    timestampEpoch = notif.createdAtEpoch,
                    timeAgoText = notif.timeAgo
                )
            }
        }

        result
    }

    LaunchedEffect(cleanTargetPostId, isLike) {
        if (cleanTargetPostId.isBlank()) return@LaunchedEffect
        isLoading = true
        try {
            val fetched = mutableListOf<PostActivityPeepItem>()
            val seenKeys = mutableSetOf<String>()

            if (isLike) {
                val rows = com.example.network.SupabaseClient.from("post_likes").select {
                    filter { eq("post_id", cleanTargetPostId) }
                    order("created_at", ascending = false)
                }.decodeList<kotlinx.serialization.json.JsonObject>()

                for (row in rows) {
                    val uid = row["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (uid.isBlank()) continue
                    val createdAtStr = row["created_at"]?.jsonPrimitive?.contentOrNull
                    val epoch = com.example.network.SupabaseClient.parseTimestamptzToMillis(createdAtStr)
                    val matched = peeps.firstOrNull { it.id.equals(uid, ignoreCase = true) }
                    val prof = if (matched == null) com.example.network.SupabaseClient.fetchProfileById(uid) else null
                    val fullName = matched?.name?.takeIf { it.isNotBlank() } ?: prof?.full_name?.takeIf { it.isNotBlank() } ?: prof?.username ?: "User"
                    val handle = matched?.handle ?: prof?.username?.let { if (it.startsWith("@")) it else "@$it" } ?: "@user"
                    val avatar = matched?.avatarResName?.takeIf { it.isNotBlank() && !it.equals("MC", true) } ?: prof?.avatar_url.orEmpty().takeIf { it.isNotBlank() && !it.equals("MC", true) }.orEmpty()
                    val isVerified = matched?.isVerified ?: prof?.is_verified ?: false
                    val peepEntity = matched ?: PeepEntity(id = uid, name = fullName, handle = handle, city = "", avatarResName = avatar, isVerified = isVerified)
                    val key = uid.lowercase()
                    if (seenKeys.add(key)) {
                        fetched.add(
                            PostActivityPeepItem(
                                id = uid,
                                fullName = fullName,
                                handle = handle,
                                avatarResName = avatar,
                                isVerified = isVerified,
                                timestampMillis = epoch,
                                formattedTime = formatPostActivityPeepTimestamp(epoch, com.example.network.SupabaseClient.formatSupabasePostTime(createdAtStr)),
                                peepEntity = peepEntity
                            )
                        )
                    }
                }
            } else {
                val comments = com.example.network.SupabaseClient.fetchComments(cleanTargetPostId)
                for (row in comments) {
                    val uid = row["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val cid = row["id"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { java.util.UUID.randomUUID().toString() }
                    val createdAtStr = row["created_at"]?.jsonPrimitive?.contentOrNull
                    val epoch = com.example.network.SupabaseClient.parseTimestamptzToMillis(createdAtStr)
                    val matched = peeps.firstOrNull { it.id.equals(uid, ignoreCase = true) }
                    val prof = if (matched == null && uid.isNotBlank()) com.example.network.SupabaseClient.fetchProfileById(uid) else null
                    val rowName = row["full_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val rowUsername = row["username"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val fullName = matched?.name?.takeIf { it.isNotBlank() } ?: prof?.full_name?.takeIf { it.isNotBlank() } ?: rowName.ifBlank { prof?.username ?: rowUsername.ifBlank { "User" } }
                    val handle = matched?.handle ?: prof?.username?.let { if (it.startsWith("@")) it else "@$it" } ?: rowUsername.let { if (it.isNotBlank()) if (it.startsWith("@")) it else "@$it" else "@user" }
                    val avatar = matched?.avatarResName?.takeIf { it.isNotBlank() && !it.equals("MC", true) } ?: prof?.avatar_url.orEmpty().ifBlank { row["avatar_url"]?.jsonPrimitive?.contentOrNull.orEmpty() }.takeIf { it.isNotBlank() && !it.equals("MC", true) }.orEmpty()
                    val isVerified = matched?.isVerified ?: prof?.is_verified ?: false
                    val peepEntity = matched ?: PeepEntity(id = uid.ifBlank { cid }, name = fullName, handle = handle, city = "", avatarResName = avatar, isVerified = isVerified)
                    val key = (uid.takeIf { it.isNotBlank() } ?: cid).lowercase()
                    if (seenKeys.add(key)) {
                        fetched.add(
                            PostActivityPeepItem(
                                id = uid.ifBlank { cid },
                                fullName = fullName,
                                handle = handle,
                                avatarResName = avatar,
                                isVerified = isVerified,
                                timestampMillis = epoch,
                                formattedTime = formatPostActivityPeepTimestamp(epoch, com.example.network.SupabaseClient.formatSupabasePostTime(createdAtStr)),
                                peepEntity = peepEntity
                            )
                        )
                    }
                }
            }
            if (fetched.isNotEmpty()) {
                remotePeepItems = fetched
            }
        } catch (_: Exception) {
            // Keep local fallback
        } finally {
            isLoading = false
        }
    }

    val allItems = remember(localPeepItems, remotePeepItems) {
        val combined = (remotePeepItems + localPeepItems).distinctBy { it.id.lowercase() }
        combined.sortedByDescending { it.timestampMillis }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("post_activity_peeps_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isLike) "Likes" else "Comments",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("peeps_sheet_title")
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp).testTag("peeps_sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            if (allItems.isEmpty() && isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp,
                        color = Color(0xFF5B21B6)
                    )
                }
            } else if (allItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isLike) "No likes yet" else "No comments yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .testTag("peeps_activity_list")
                ) {
                    items(allItems, key = { it.id }) { peepItem ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss()
                                    onOpenAuthorProfile(peepItem.peepEntity)
                                }
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                                .testTag("peep_activity_item_${peepItem.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MegaAvatar(
                                avatarResName = peepItem.avatarResName,
                                name = peepItem.fullName,
                                size = 44.dp,
                                isOnline = false,
                                useLogoFallback = true,
                                ownerId = peepItem.id,
                                modifier = Modifier.testTag("peep_avatar_${peepItem.id}")
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            com.example.ui.components.OwnerNameBadge(
                                name = peepItem.fullName,
                                isVerified = peepItem.isVerified,
                                handle = peepItem.handle,
                                userId = peepItem.id,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                badgeSize = 16.dp,
                                badgeLeadingSpacing = 6.dp,
                                textTestTag = "peep_name_${peepItem.id}",
                                verifiedTestTag = "peep_verified_badge_${peepItem.id}",
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = peepItem.formattedTime,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = Color.Gray,
                                modifier = Modifier.testTag("peep_timestamp_${peepItem.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoViewerScreen(
    postId: String,
    mediaIndex: Int,
    navController: NavHostController,
    megaViewModel: MegaViewModel = viewModel()
) {
    val context = LocalContext.current
    val updatePosts by megaViewModel.updatePosts.collectAsStateWithLifecycle()
    val post = updatePosts.firstOrNull { it.id == postId || it.shareLinkId == postId }

    val imageList = remember(post?.imageResName) {
        val resName = post?.imageResName ?: ""
        parsePostImageList(resName).filter {
            resolveDrawableId(it) != null || isCustomImageUri(it)
        }.ifEmpty {
            if (resName.isNotBlank()) listOf(resName.trim()) else emptyList()
        }
    }

    val safeIndex = mediaIndex.coerceIn(0, (imageList.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(
        initialPage = safeIndex,
        pageCount = { imageList.size.coerceAtLeast(1) }
    )
    val coroutineScope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }

    val navigateBackToPost: () -> Unit = {
        navController.previousBackStackEntry?.savedStateHandle?.set("last_viewed_post_id", postId)
        navController.previousBackStackEntry?.savedStateHandle?.set("restore_post_id", postId)
        megaViewModel.setLastViewedPostId(postId)
        megaViewModel.requestRestoreViewedPost(postId)
        if (!navController.popBackStack()) navController.navigate(MegaNavRoutes.ROUTE_UPDATES)
    }

    DisposableEffect(postId) {
        onDispose {
            navController.currentBackStackEntry?.savedStateHandle?.set("last_viewed_post_id", postId)
            navController.currentBackStackEntry?.savedStateHandle?.set("restore_post_id", postId)
            megaViewModel.setLastViewedPostId(postId)
            megaViewModel.requestRestoreViewedPost(postId)
        }
    }

    BackHandler(onBack = navigateBackToPost)

    Surface(
        color = Color.Black,
        modifier = Modifier.fillMaxSize()
    ) {
        var viewerZoomScale by remember { mutableFloatStateOf(1f) }
        LaunchedEffect(pagerState.currentPage) {
            viewerZoomScale = 1f
        }
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = viewerZoomScale <= 1.02f,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val currentSource = imageList.getOrElse(page) { post?.imageResName ?: "" }
                val pageDrawable = resolveDrawableId(currentSource)
                val pageIsCustomUri = isCustomImageUri(currentSource)

                ZoomableMediaBox(
                    modifier = Modifier.fillMaxSize(),
                    onScaleChanged = { newScale ->
                        if (page == pagerState.currentPage) {
                            viewerZoomScale = newScale
                        }
                    }
                ) { zoomModifier ->
                    if (pageIsCustomUri) {
                        AsyncImage(
                            model = Uri.parse(currentSource),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(zoomModifier)
                        )
                    } else if (pageDrawable != null) {
                        Image(
                            painter = painterResource(id = pageDrawable),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(zoomModifier)
                        )
                    } else {
                        AsyncImage(
                            model = currentSource,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(zoomModifier)
                        )
                    }
                }
            }

            // Top Bar: X Close + Author info + More
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = navigateBackToPost,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color.White
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = post?.authorName ?: "Post Photo",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val relativeFullScreenTime = post?.let { p ->
                        com.example.network.SupabaseClient.formatSupabasePostTime(p.createdAt)
                            .ifBlank { com.example.network.SupabaseClient.formatSupabasePostTime(p.timeAgo) }
                            .ifBlank { p.timeAgo }
                    } ?: ""
                    Text(
                        text = relativeFullScreenTime,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }

                if (imageList.size > 1) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${imageList.size}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(40.dp))
                }
            }

            // Bottom Bar: [Save to Gallery]
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            isSaving = true
                            val currentIdx = pagerState.currentPage
                            val currentImg = imageList.getOrElse(currentIdx) { post?.imageResName ?: "" }
                            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                try {
                                    savePostPhotoToGallery(context, currentImg, postId, currentIdx)
                                } catch (e: Exception) {
                                    false
                                }
                            }
                            isSaving = false
                            val msg = if (ok) "Saved to Gallery ✅" else "Failed to save. Try again."
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    if (isSaving) {
                        androidx.compose.material3.CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(imageVector = Icons.Filled.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Save to Gallery", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PostDetailScreen(
    postId: String,
    navController: NavHostController,
    megaViewModel: MegaViewModel = viewModel()
) {
    val updatePosts by megaViewModel.updatePosts.collectAsStateWithLifecycle()
    val selectedPost by megaViewModel.selectedPost.collectAsStateWithLifecycle()
    val selectedProfile by megaViewModel.selectedProfile.collectAsStateWithLifecycle()
    val postComments by megaViewModel.postComments.collectAsStateWithLifecycle()
    val likedPostIds by megaViewModel.likedPostIds.collectAsStateWithLifecycle()
    val postLikesCounts by megaViewModel.postLikesCounts.collectAsStateWithLifecycle()
    val peeps by megaViewModel.peeps.collectAsStateWithLifecycle()
    val userProfile by megaViewModel.userProfile.collectAsStateWithLifecycle()
    val deletedAccountIds by megaViewModel.deletedAccountIds.collectAsStateWithLifecycle()
    val postDetailContext = LocalContext.current

    val isResolvingDeepLinkPost by megaViewModel.isResolvingDeepLinkPost.collectAsStateWithLifecycle()
    val followsPairs by megaViewModel.followsPairs.collectAsStateWithLifecycle()
    val detailCoroutineScope = rememberCoroutineScope()

    val matchedFromFeed = updatePosts.firstOrNull {
        it.id == postId || it.effectiveOriginalId() == postId || it.shareLinkId == postId
    }
    val cachedPreviewPost = remember(postId, updatePosts.size, deletedAccountIds) {
        if (matchedFromFeed != null) null
        else com.example.ui.components.SharedPostPreviewCache.getImmediate(
            context = postDetailContext,
            codeOrId = postId,
            viewerId = userProfile.id,
            followedIds = followsPairs.filter { it.first == userProfile.id }.map { it.second }.toSet(),
            peeps = peeps,
            localPosts = updatePosts,
            deletedAccountIds = deletedAccountIds
        )?.post
    }
    val post = matchedFromFeed ?: selectedPost?.takeIf {
        it.id == postId || it.share_link_id == postId
    }?.let { raw ->
        val ownerId = raw.user_id ?: raw.author_id ?: ""
        val selProf = selectedProfile
        val matchingPeep = peeps.firstOrNull {
            it.id == ownerId ||
                (selProf != null && selProf.username != null && it.handle.removePrefix("@").equals(selProf.username!!.removePrefix("@"), ignoreCase = true))
        }
        val realAuthorName = when {
            selProf != null && !selProf.full_name.isNullOrBlank() -> selProf.full_name!!
            selProf != null && !selProf.username.isNullOrBlank() -> selProf.username!!
            matchingPeep != null && matchingPeep.name.isNotBlank() -> matchingPeep.name
            ownerId == userProfile.id -> userProfile.fullName.ifBlank { userProfile.name }
            else -> "User"
        }
        val realAuthorHandle = when {
            selProf != null && !selProf.username.isNullOrBlank() -> {
                val h = selProf.username!!
                if (h.startsWith("@")) h else "@$h"
            }
            matchingPeep != null && matchingPeep.handle.isNotBlank() -> matchingPeep.handle
            ownerId == userProfile.id -> userProfile.handle
            else -> "@user"
        }
        val realAvatarUrl = selProf?.avatar_url
            ?: matchingPeep?.avatarResName
            ?: (if (ownerId == userProfile.id) userProfile.avatarResName else "")
        val isVerified = selProf?.is_verified ?: matchingPeep?.isVerified ?: false
        val postMediaUrls = raw.allMedia()
        UpdatePostEntity(
            id = raw.id,
            authorName = realAuthorName,
            authorHandle = realAuthorHandle,
            authorAvatarResName = realAvatarUrl,
            location = "",
            timeAgo = "Just now",
            contentText = raw.content ?: "",
            imageResName = postMediaUrls.joinToString(",") { it.url },
            mediaUrl = postMediaUrls.firstOrNull()?.url,
            mediaType = raw.media_type ?: "NONE",
            duration = raw.duration ?: 0,
            likesCount = postLikesCounts[raw.id] ?: raw.likes_count,
            commentsCount = raw.comments_count,
            isLiked = raw.id in likedPostIds,
            isVerified = isVerified,
            adminId = ownerId,
            shareLinkId = raw.share_link_id
        )
    } ?: cachedPreviewPost

    LaunchedEffect(deletedAccountIds, post?.adminId, selectedPost?.user_id, selectedPost?.author_id) {
        val cleanAdmin = (post?.adminId ?: selectedPost?.user_id ?: selectedPost?.author_id.orEmpty())
            .removePrefix("peep_")
            .trim()
        if (cleanAdmin.isNotBlank() && (cleanAdmin in deletedAccountIds || "peep_$cleanAdmin" in deletedAccountIds)) {
            Toast.makeText(postDetailContext, "This account is no longer available", Toast.LENGTH_SHORT).show()
            if (!navController.popBackStack()) {
                navController.navigate(MegaNavRoutes.ROUTE_UPDATES)
            }
        }
    }

    LaunchedEffect(postId) {
        megaViewModel.fetchLikesForPost(postId)
        if (matchedFromFeed == null && cachedPreviewPost == null) {
            megaViewModel.handleDeepLink("/s/$postId", navigateWhenDone = false)
        }
    }

    if (post == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (isResolvingDeepLinkPost) {
                CircularProgressIndicator(color = DeepPurplePrimary)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Post not found", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = { if (!navController.popBackStack()) navController.navigate(MegaNavRoutes.ROUTE_UPDATES) }) {
                        Text("Go Back", color = DeepPurplePrimary)
                    }
                }
            }
        }
        return
    }

    val currentComments = postComments[post.id] ?: emptyList()

    LaunchedEffect(post.id) {
        megaViewModel.fetchLikesForPost(post.id)
        megaViewModel.fetchCommentsForPost(post.id)
    }

    MegaPostDetailScreen(
        post = post,
        peeps = peeps,
        userProfile = userProfile,
        comments = currentComments,
        megaViewModel = megaViewModel,
        onToggleLike = { megaViewModel.toggleLikePost(post) },
        onAddComment = { text -> megaViewModel.addCommentToPost(post, text) },
        onEditComment = { commentId, newText -> megaViewModel.editCommentOnPost(post.id, commentId, newText) },
        onDeleteComment = { commentId -> megaViewModel.deleteCommentOnPost(post, commentId) },
        onToggleLikeComment = { commentId -> megaViewModel.toggleLikeCommentOnPost(post.id, commentId) },
        onSharePost = {
            detailCoroutineScope.launch {
                val shareUrl = megaViewModel.ensurePostShareUrl(post)
                megaViewModel.sendMessage(
                    chatId = "chat_gaborone_devs",
                    text = "Check out this post: $shareUrl"
                )
                megaViewModel.showToast("Shared post to Gaborone Devs Hub 🇧🇼")
            }
        },
        onDeletePost = {
            megaViewModel.deleteUpdatePost(post.id)
            navController.popBackStack()
        },
        onOpenAuthorProfile = { authorPeep ->
            if (authorPeep.handle.equals(userProfile.handle, ignoreCase = true)) {
                navController.navigate(MegaNavRoutes.ROUTE_PROFILE) { launchSingleTop = true }
            } else {
                navController.navigate(MegaNavRoutes.peepProfileRoute(authorPeep.id)) { launchSingleTop = true }
            }
        },
        onBack = {
            if (!navController.popBackStack()) {
                navController.navigate(MegaNavRoutes.ROUTE_UPDATES)
            }
        }
    )
}
