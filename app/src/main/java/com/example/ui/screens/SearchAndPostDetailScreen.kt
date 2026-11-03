package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Brush
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.onLongClick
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ActivityNotificationItem
import com.example.data.ActivityNotificationType
import com.example.data.AudiencePrivacyOption
import com.example.data.PeepEntity
import com.example.data.PostCommentItem
import com.example.data.SavedAccount
import com.example.data.StoryEntity
import com.example.data.StoryTextStyle
import com.example.data.StoryVisualEffect
import com.example.data.UpdatePostEntity
import com.example.data.UserProfileState
import com.example.ui.components.MegaAvatar
import com.example.ui.components.resolveDrawableId
import com.example.ui.components.resolveVisibleProfileAvatar
import android.content.Intent
import androidx.compose.ui.text.style.TextDecoration
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleVerified
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.SoftPurpleTint

fun buildHighlightedPostText(
    text: String,
    baseColor: Color,
    highlightColor: Color = Color(0xFF1D9BF0),
    isOwn: Boolean = false
): AnnotatedString {
    val urlRegex = Regex("""(https?://[^\s]+|www\.[^\s]+|megachat\.go/[^\s]+|mc\.lyno/[^\s]+)""")
    val tokenRegex = Regex("""(https?://[^\s]+|www\.[^\s]+|megachat\.go/[^\s]+|mc\.lyno/[^\s]+|@[A-Za-z0-9_.]*|#[A-Za-z0-9_.]+)""")
    val linkColor = if (isOwn) Color(0xFFE9D5FF) else DeepPurplePrimary

    return buildAnnotatedString {
        var lastIndex = 0
        for (match in tokenRegex.findAll(text)) {
            if (match.range.first > lastIndex) {
                withStyle(style = SpanStyle(color = baseColor)) {
                    append(text.substring(lastIndex, match.range.first))
                }
            }
            val token = match.value
            val isUrl = urlRegex.matches(token)
            val isUserMention = token.startsWith("@") &&
                token.length > 1 &&
                !token.equals("@highlight", ignoreCase = true)

            if (isUrl) {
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
            } else if (isUserMention) {
                pushStringAnnotation(tag = "MENTION", annotation = token)
                pushStringAnnotation(tag = "MENTION_HANDLE", annotation = token)
                pushStringAnnotation(tag = "CLICKABLE", annotation = "MENTION:$token")
                withStyle(
                    style = SpanStyle(
                        color = Color(0xFF1D9BF0),
                        fontWeight = FontWeight.Medium
                    )
                ) {
                    append(token)
                }
                pop()
                pop()
                pop()
            } else {
                withStyle(
                    style = SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append(token)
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

fun savePostPhotoToGallery(context: Context, imageResName: String, postId: String): Boolean {
    return runCatching {
        val resolver = context.contentResolver
        val fileName = "MegaChatGo_${postId}_${System.currentTimeMillis()}.jpg"
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/MegaChatGo")
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: return false
        resolver.openOutputStream(uri)?.use { outStream ->
            val drawableId = resolveDrawableId(imageResName)
            val bitmap: Bitmap? = when {
                drawableId != null -> BitmapFactory.decodeResource(context.resources, drawableId)
                imageResName.startsWith("content://") || imageResName.startsWith("file://") -> {
                    resolver.openInputStream(Uri.parse(imageResName))?.use { input ->
                        BitmapFactory.decodeStream(input)
                    }
                }
                else -> null
            }
            val finalBitmap = bitmap ?: Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 92, outStream)
        }
        true
    }.getOrDefault(false)
}

class DeepPurpleMentionVisualTransformation(
    private val baseColor: Color,
    private val highlightColor: Color = DeepPurplePrimary
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val annotated = buildHighlightedPostText(
            text = text.text,
            baseColor = baseColor,
            highlightColor = highlightColor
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

fun isPostMoreThanFourLines(text: String): Boolean {
    return text.lines().size > 4 || estimatePostLineCount(text, charsPerLine = 52) > 4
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
            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = fullScreenPagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("post_fullscreen_photo_pager")
                ) { page ->
                    val currentSource = imageList.getOrElse(page) { imageResName }
                    val pageDrawable = resolveDrawableId(currentSource)
                    val pageIsCustomUri = isCustomImageUri(currentSource)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("post_fullscreen_photo_page_$page"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (pageIsCustomUri) {
                            AsyncImage(
                                model = Uri.parse(currentSource),
                                contentDescription = "$contentText (Photo ${page + 1} of ${imageList.size})",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (page == fullScreenPagerState.currentPage) {
                                            Modifier.testTag("post_fullscreen_photo_image")
                                        } else {
                                            Modifier
                                        }
                                    )
                            )
                        } else if (pageDrawable != null) {
                            Image(
                                painter = painterResource(id = pageDrawable),
                                contentDescription = "$contentText (Photo ${page + 1} of ${imageList.size})",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (page == fullScreenPagerState.currentPage) {
                                            Modifier.testTag("post_fullscreen_photo_image")
                                        } else {
                                            Modifier
                                        }
                                    )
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

                    Button(
                        onClick = {
                            val activeImg = imageList.getOrElse(fullScreenPagerState.currentPage) { imageResName }
                            savePostPhotoToGallery(context, activeImg, postId)
                            gallerySavedFeedback = "Saved photo to gallery 📸"
                            runCatching {
                                Toast.makeText(context, "Saved photo to gallery 📸", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("post_fullscreen_download_button")
                    ) {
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
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("post_fullscreen_photo_dots")
                        ) {
                            imageList.indices.forEach { idx ->
                                val isCurrent = fullScreenPagerState.currentPage == idx
                                Box(
                                    modifier = Modifier
                                        .size(if (isCurrent) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isCurrent) DeepPurplePrimary
                                            else Color.White.copy(alpha = 0.45f)
                                        )
                                )
                            }
                        }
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
/**
 * Live hearts bubbles 🫧 floating animation effect when liking a post
 */
@Composable
fun LiveHeartBubblesEffect(
    trigger: Int,
    modifier: Modifier = Modifier
) {
    if (trigger <= 0) return
    val animProgress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 850, easing = LinearOutSlowInEasing)
        )
    }

    val bubbleSpecs = remember(trigger) {
        listOf(
            Triple(-16f, -48f, Color(0xFFEC4899)),
            Triple(16f, -62f, Color(0xFFA855F7)),
            Triple(-8f, -76f, Color(0xFFF43F5E)),
            Triple(22f, -42f, Color(0xFFD946EF)),
            Triple(0f, -88f, Color(0xFF8B5CF6)),
            Triple(-20f, -56f, Color(0xFFFB7185))
        )
    }

    val progress = animProgress.value
    if (progress in 0.01f..0.99f) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            bubbleSpecs.forEachIndexed { idx, (xOffset, yOffset, bubbleColor) ->
                val delayOffset = idx * 0.07f
                val effectiveP = ((progress - delayOffset) / (1f - delayOffset)).coerceIn(0f, 1f)
                if (effectiveP > 0f) {
                    val currentX = xOffset * effectiveP
                    val currentY = yOffset * effectiveP
                    val currentScale = (0.5f + effectiveP * 0.7f).coerceIn(0.5f, 1.25f)
                    val currentAlpha = (1f - effectiveP).coerceIn(0f, 1f)
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = bubbleColor,
                        modifier = Modifier
                            .offset(x = currentX.dp, y = currentY.dp)
                            .scale(currentScale)
                            .graphicsLayer { alpha = currentAlpha }
                            .size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MegaPostCard(
    post: UpdatePostEntity,
    authorHasStoryRing: Boolean = false,
    commentsCountOverride: Int? = null,
    onOpenPost: () -> Unit = {},
    onOpenComments: () -> Unit = onOpenPost,
    onOpenAuthorProfile: (() -> Unit)? = null,
    onOpenMentionedPeep: ((String) -> Unit)? = null,
    onLike: () -> Unit,
    onDeletePost: (() -> Unit)? = null,
    onRepost: ((UpdatePostEntity) -> Unit)? = null,
    onRepostPost: ((UpdatePostEntity) -> Unit)? = onRepost,
    onAddToStory: ((UpdatePostEntity) -> Unit)? = null,
    modifier: Modifier = Modifier,
    cardTestTag: String = "update_post_card_${post.id}"
) {
    val imageList = remember(post.imageResName) {
        parsePostImageList(post.imageResName).filter {
            resolveDrawableId(it) != null || isCustomImageUri(it)
        }
    }
    val hasImage = imageList.isNotEmpty()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var isTextExpanded by rememberSaveable(post.id) { mutableStateOf(false) }
    var textHasOverflow by remember(post.contentText, hasImage) {
        mutableStateOf(
            hasImage && isPostMoreThanFourLines(post.contentText)
        )
    }
    var showCardFullScreenPhoto by rememberSaveable(post.id) { mutableStateOf(false) }
    var cardFullScreenInitialPage by rememberSaveable(post.id) { mutableIntStateOf(0) }
    var showPostMenu by remember { mutableStateOf(false) }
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

    if (showCardFullScreenPhoto && hasImage) {
        FullScreenPostImagesDialog(
            postId = post.id,
            contentText = post.contentText,
            imageResName = post.imageResName,
            initialPage = cardFullScreenInitialPage,
            onDismiss = { showCardFullScreenPhoto = false }
        )
    }

    if (pendingMenuAction != null) {
        val dialogQuestion = when (pendingMenuAction) {
            "DELETE" -> "Are you sure you want to delete this post ?"
            "REPOST" -> "Are you sure you want to repost this post ?"
            else -> "Are you sure you want to add this post to your story ?"
        }
        val confirmButtonLabel = when (pendingMenuAction) {
            "DELETE" -> "Delete"
            "REPOST" -> "Re-post"
            else -> "Add to story"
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
                        when (action) {
                            "DELETE" -> onDeletePost?.invoke()
                            "REPOST" -> onRepostPost?.invoke(post)
                            "ADD_TO_STORY" -> onAddToStory?.invoke(post)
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
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("post_action_confirm_dialog_${post.id}")
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenPost)
            .then(
                if (!cardTestTag.startsWith("profile_post_item_")) {
                    Modifier.testTag(cardTestTag)
                } else {
                    Modifier
                }
            )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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
            // Author Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .then(
                            if (onOpenAuthorProfile != null) {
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
                        size = 42.dp,
                        isOnline = false,
                        hasStoryRing = authorHasStoryRing
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (post.isVerified) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verified",
                                tint = DeepPurpleVerified,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = "${post.authorHandle} • ${post.location} • ${post.timeAgo}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 3-Dots Menu replacing the direct trash bin button
                Box {
                    IconButton(
                        onClick = { showPostMenu = true },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("post_more_button_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "More post options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showPostMenu,
                        onDismissRequest = { showPostMenu = false },
                        modifier = Modifier.testTag("post_menu_dropdown_${post.id}")
                    ) {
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
                                        Text("Delete post", color = Color(0xFFEF4444), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                },
                                onClick = {
                                    showPostMenu = false
                                    pendingMenuAction = "DELETE"
                                },
                                modifier = Modifier.testTag("post_menu_delete_${post.id}")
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
                                showPostMenu = false
                                pendingMenuAction = "REPOST"
                            },
                            modifier = Modifier.testTag("post_menu_repost_${post.id}")
                        )
                        if (hasImage) {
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
                                    showPostMenu = false
                                    pendingMenuAction = "ADD_TO_STORY"
                                },
                                modifier = Modifier.testTag("post_menu_add_to_story_${post.id}")
                            )
                        }
                        if (post.contentText.isNotBlank()) {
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
                                    showPostMenu = false
                                    copyPostTextAction()
                                },
                                modifier = Modifier.testTag("post_menu_copy_text_${post.id}")
                            )
                        }
                    }
                }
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
                            .padding(bottom = 4.dp)
                            .clickable { isTextExpanded = false }
                            .testTag("post_see_less_${post.id}")
                    )
                }

                // Post text
                val maxLinesForPost = if (isTextExpanded) Int.MAX_VALUE else 3
                val annotatedPostText = buildHighlightedPostText(post.contentText, MaterialTheme.colorScheme.onBackground)
                Text(
                    text = annotatedPostText,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    maxLines = maxLinesForPost,
                    overflow = if (isTextExpanded) TextOverflow.Clip else TextOverflow.Ellipsis,
                    onTextLayout = { layoutResult: TextLayoutResult ->
                        postTextLayoutResult = layoutResult
                        if (!isTextExpanded) {
                            textHasOverflow = layoutResult.didOverflowHeight
                        }
                    },
                    modifier = Modifier
                        .semantics {
                            onLongClick(label = "Copy post text") {
                                copyPostTextAction()
                                true
                            }
                        }
                        .then(
                            run {
                                val hasClickable = annotatedPostText.getStringAnnotations("CLICKABLE", 0, annotatedPostText.length).isNotEmpty()
                                if (hasClickable) {
                                    Modifier.pointerInput(annotatedPostText, onOpenMentionedPeep) {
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
                                                    val href = if (!urlMatch.startsWith("http://") && !urlMatch.startsWith("https://")) "https://$urlMatch" else urlMatch
                                                    runCatching {
                                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(href))
                                                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        context.startActivity(intent)
                                                    }
                                                    return@detectTapGestures
                                                }
                                                val clickedMention = annotatedPostText.getStringAnnotations(
                                                    tag = "MENTION",
                                                    start = (offset - 1).coerceAtLeast(0),
                                                    end = (offset + 1).coerceAtMost(annotatedPostText.length)
                                                ).firstOrNull()?.item
                                                if (clickedMention != null && onOpenMentionedPeep != null) {
                                                    onOpenMentionedPeep(clickedMention)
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
                            .padding(top = 2.dp)
                            .clickable { isTextExpanded = true }
                            .testTag("post_see_more_${post.id}")
                    )
                }
            }
            }

            if (hasImage) {
                Spacer(modifier = Modifier.height(8.dp))
                if (imageList.size == 1) {
                    val singleSource = imageList.first()
                    val singleImgId = resolveDrawableId(singleSource)
                    val isCustomUpload = isCustomImageUri(singleSource) && singleImgId == null
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isCustomUpload) Modifier.aspectRatio(1f)
                                else Modifier.height(220.dp)
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenPost)
                            .testTag("update_post_image_${post.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCustomImageUri(singleSource)) {
                            AsyncImage(
                                model = Uri.parse(singleSource),
                                contentDescription = post.contentText,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (singleImgId != null) {
                            Image(
                                painter = painterResource(id = singleImgId),
                                contentDescription = post.contentText,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    val pagerState = rememberPagerState(pageCount = { imageList.size })
                    val hasAnyCustomUpload = imageList.any { isCustomImageUri(it) && resolveDrawableId(it) == null }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (hasAnyCustomUpload) Modifier.aspectRatio(1f)
                                    else Modifier.height(220.dp)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .testTag("update_post_image_${post.id}")
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("post_carousel_pager_${post.id}")
                            ) { page ->
                                val imgSource = imageList[page]
                                val pageDrawableId = resolveDrawableId(imgSource)
                                if (isCustomImageUri(imgSource)) {
                                    AsyncImage(
                                        model = Uri.parse(imgSource),
                                        contentDescription = "${post.contentText} (Photo ${page + 1} of ${imageList.size})",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable(onClick = onOpenPost)
                                            .testTag("post_carousel_image_${post.id}_$page")
                                    )
                                } else if (pageDrawableId != null) {
                                    Image(
                                        painter = painterResource(id = pageDrawableId),
                                        contentDescription = "${post.contentText} (Photo ${page + 1} of ${imageList.size})",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable(onClick = onOpenPost)
                                            .testTag("post_carousel_image_${post.id}_$page")
                                    )
                                }
                            }

                            // Instagram-style top-right photo counter pill (e.g., 1/3)
                            Surface(
                                color = Color.Black.copy(alpha = 0.68f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .testTag("post_carousel_counter_${post.id}")
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1}/${imageList.size}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            // Left / Right quick navigation controls in addition to horizontal finger swipe
                            if (pagerState.currentPage > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(start = 6.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.52f))
                                        .clickable {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                            }
                                        }
                                        .testTag("post_carousel_prev_${post.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Previous photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (pagerState.currentPage < imageList.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 6.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.52f))
                                        .clickable {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(imageList.lastIndex))
                                            }
                                        }
                                        .testTag("post_carousel_next_${post.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Full-screen button to open full-screen swipeable photo viewer
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .clickable {
                                        cardFullScreenInitialPage = pagerState.currentPage
                                        showCardFullScreenPhoto = true
                                    }
                                    .testTag("post_carousel_fullscreen_${post.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Fullscreen,
                                    contentDescription = "View photos in full screen",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Instagram-style dot indicators below the multi-photo post
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("post_carousel_dots_${post.id}")
                        ) {
                            imageList.indices.forEach { idx ->
                                val isCurrent = pagerState.currentPage == idx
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
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Clean Action Row: ONLY Like & Comment (no Setswana AI, no download icon, no share icon)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable(onClick = {
                            heartBubbleTrigger++
                            onLike()
                        })
                        .padding(vertical = 4.dp)
                        .testTag("post_like_button_${post.id}")
                ) {
                    val scale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (post.isLiked) 1.3f else 1f,
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
                        ),
                        label = "like_scale"
                    )
                    val color by androidx.compose.animation.animateColorAsState(
                        targetValue = if (post.isLiked) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "like_color"
                    )
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (post.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Like",
                            tint = color,
                            modifier = Modifier.size(20.dp).scale(scale)
                        )
                        LiveHeartBubblesEffect(
                            trigger = heartBubbleTrigger,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = post.likesCount.toString(),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("post_likes_count_${post.id}")
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable(onClick = onOpenComments)
                        .padding(vertical = 4.dp)
                        .testTag("update_post_comments_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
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
    peeps: List<PeepEntity>,
    savedAccounts: List<SavedAccount> = emptyList(),
    posts: List<UpdatePostEntity>,
    userProfile: UserProfileState = UserProfileState(),
    postComments: Map<String, List<PostCommentItem>> = emptyMap(),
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

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var dismissedAccountIds by remember { mutableStateOf(setOf<String>()) }
    var selectedPostIdForDetail by rememberSaveable { mutableStateOf<String?>(null) }

    val allSupabaseAccounts = remember(peeps, savedAccounts, userProfile) {
        val merged = mutableListOf<PeepEntity>()
        val seenHandles = mutableSetOf<String>()

        peeps.forEach { peep ->
            val cleanKey = peep.handle.removePrefix("@").trim().lowercase()
            if (cleanKey.isNotBlank() && seenHandles.add(cleanKey)) {
                merged.add(peep)
            }
        }

        savedAccounts.forEach { acc ->
            val cleanKey = acc.handle.removePrefix("@").trim().lowercase()
            if (cleanKey.isNotBlank() && seenHandles.add(cleanKey)) {
                merged.add(
                    PeepEntity(
                        id = acc.id,
                        name = acc.name,
                        handle = if (acc.handle.startsWith("@")) acc.handle else "@${acc.handle}",
                        city = acc.city,
                        roleBio = acc.bio.ifBlank { "Registered on MegaChat Go • Supabase" },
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

        merged
    }

    val filteredAccounts = remember(allSupabaseAccounts, searchQuery, dismissedAccountIds) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            allSupabaseAccounts.filterNot { it.id in dismissedAccountIds }.filter { acc ->
                acc.name.contains(searchQuery, ignoreCase = true) ||
                    acc.handle.contains(searchQuery, ignoreCase = true) ||
                    acc.city.contains(searchQuery, ignoreCase = true) ||
                    acc.roleBio.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val megaChatPostsWithPhotos = remember(posts, searchQuery) {
        if (searchQuery.isBlank()) {
            posts
        } else {
            posts.filter { post ->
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
        onBack()
    }

    val isDark = userProfile.isDarkMode
    val bgColor = if (isDark) MaterialTheme.colorScheme.background else Color.White
    val primaryTextColor = if (isDark) Color.White else Color(0xFF111827)
    val secondaryTextColor = if (isDark) Color.White.copy(alpha = 0.65f) else Color(0xFF6B7280)
    val searchPillBgColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF3F4F6)
    val dividerColor = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.22f) else Color(0xFFE5E7EB)
    val rowDividerColor = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.14f) else Color(0xFFF3F4F6)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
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
                onClick = onBack,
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
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.None,
                                imeAction = ImeAction.Search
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
                                .clickable { searchQuery = "" }
                                .testTag("search_clear_query_button")
                        )
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.8.dp, color = dividerColor)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("search_content_list"),
            contentPadding = PaddingValues(bottom = 48.dp)
        ) {
            // Section 1: Accounts matching search query (only shown when searching)
            if (searchQuery.isNotBlank() && filteredAccounts.isNotEmpty()) {
                item(key = "search_accounts_header_item") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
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
                items(
                    items = filteredAccounts,
                    key = { "supabase_account_${it.id}" }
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
                                .clickable { onAccountClick(account) }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("search_account_row_${account.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MegaAvatar(
                                avatarResName = visibleAvatar,
                                name = account.name,
                                size = 44.dp,
                                isOnline = false
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = account.handle.removePrefix("@"),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = primaryTextColor,
                                        fontFamily = InterFontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (account.isVerified) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified",
                                            tint = DeepPurpleVerified,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = account.name,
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
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }

            // Section 2: "Recent Posts" Header
            item(key = "search_recent_posts_header_item") {
                Text(
                    text = "Recent Posts",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = primaryTextColor,
                    fontFamily = InterFontFamily,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
                        .testTag("search_recent_posts_header")
                )
            }

            // 3-Column Photo Grid of Posts Posted in MegaChat Go
            val postRows = megaChatPostsWithPhotos.chunked(3)
            itemsIndexed(
                items = postRows,
                key = { rowIndex, row -> "search_posts_row_${rowIndex}_${row.firstOrNull()?.id.orEmpty()}" }
            ) { rowIndex, rowPosts ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (colIndex in 0 until 3) {
                        val post = rowPosts.getOrNull(colIndex)
                        val globalIndex = rowIndex * 3 + colIndex
                        if (post != null) {
                            val firstImgSource = post.imageResName.substringBefore(",").trim()
                            val resolvedDrawable = resolveDrawableId(firstImgSource)
                                ?: R.drawable.img_botswana_sunset_1790436069455
                            val isCustomUri = isCustomImageUri(firstImgSource)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFF3F4F6))
                                    .clickable {
                                        selectedPostIdForDetail = post.id
                                    }
                                    .testTag("search_post_photo_${post.id}")
                            ) {
                                if (isCustomUri) {
                                    AsyncImage(
                                        model = Uri.parse(firstImgSource),
                                        contentDescription = "${post.authorName}'s post: ${post.contentText}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("search_post_photo_index_$globalIndex")
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = resolvedDrawable),
                                        contentDescription = "${post.authorName}'s post: ${post.contentText}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("search_post_photo_index_$globalIndex")
                                    )
                                }
                            }
                        } else {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        }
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
    onToggleLike: () -> Unit,
    onAddComment: (String) -> Unit,
    onEditComment: (commentId: String, newText: String) -> Unit = { _, _ -> },
    onDeleteComment: (commentId: String) -> Unit = {},
    onToggleLikeComment: (commentId: String) -> Unit = {},
    onSharePost: () -> Unit = {},
    onDeletePost: (() -> Unit)? = null,
    onOpenAuthorProfile: (PeepEntity) -> Unit = {},
    onBack: () -> Unit
) {
    var commentFieldValue by remember(post.id) {
        mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(""))
    }
    val commentDraft = commentFieldValue.text
    var mentionSearchQuery by rememberSaveable(post.id) { mutableStateOf("") }
    var isHighlightSelected by rememberSaveable(post.id) { mutableStateOf(false) }

    var selectedCommentIdForMenu by remember(post.id) { mutableStateOf<String?>(null) }
    var commentIdPendingDelete by remember(post.id) { mutableStateOf<String?>(null) }
    var showDeletePostConfirmDialog by remember(post.id) { mutableStateOf(false) }
    var editingCommentId by remember(post.id) { mutableStateOf<String?>(null) }
    var editCommentDraft by remember(post.id) { mutableStateOf("") }

    var localCommentEdits by remember(post.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var localDeletedCommentIds by remember(post.id) { mutableStateOf<Set<String>>(emptySet()) }
    var localLikedCommentState by remember(post.id) { mutableStateOf<Map<String, Pair<Boolean, Int>>>(emptyMap()) }

    val commentFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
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

    val isSelfPost = formattedAuthorHandle.equals(userProfile.handle, ignoreCase = true) ||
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
        targetPeepId = matchedAuthorPeep.id,
        isFollowingOrFollower = if (isSelfPost) true else matchedAuthorPeep.isAdded
    )

    val postImagesList = remember(post.imageResName) {
        parsePostImageList(post.imageResName).filter {
            resolveDrawableId(it) != null || isCustomImageUri(it)
        }
    }
    val resolvedDrawable = resolveDrawableId(post.imageResName)
    val isCustomUri = isCustomImageUri(post.imageResName.substringBefore(","))
    val hasImage = postImagesList.isNotEmpty() || resolvedDrawable != null || isCustomUri

    var isTextExpanded by rememberSaveable(post.id) { mutableStateOf(false) }
    var textHasOverflow by remember(post.contentText, hasImage) {
        mutableStateOf(
            hasImage && isPostMoreThanFourLines(post.contentText)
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

    val resolveMentionedPeep: (String) -> PeepEntity = { rawHandle ->
        val normalized = "@" + rawHandle.trim().removePrefix("@")
        val isSelfMention = normalized.equals(userProfile.handle, ignoreCase = true)
        if (isSelfMention) {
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
            availablePeepsForMentions.find {
                it.handle.equals(normalized, ignoreCase = true) ||
                    it.name.replace(" ", "_").equals(normalized.removePrefix("@"), ignoreCase = true)
            } ?: PeepEntity(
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
                        text = "Posted by ${post.authorName} ($formattedAuthorHandle) • ${post.timeAgo}",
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
                            isOnline = true
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = post.authorName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = primaryTextColor,
                                fontFamily = InterFontFamily,
                                modifier = Modifier
                                    .clickable { onOpenAuthorProfile(matchedAuthorPeep) }
                                    .testTag("post_detail_author_name")
                            )
                            if (post.isVerified) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified",
                                    tint = DeepPurpleVerified,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = "$formattedAuthorHandle • ${post.location} • ${post.timeAgo}",
                            fontSize = 11.5.sp,
                            color = secondaryTextColor,
                            fontFamily = InterFontFamily,
                            modifier = Modifier.testTag("post_detail_author_handle")
                        )
                    }

                    if (post.contentText.isNotBlank() || onDeletePost != null) {
                        var showDetailMoreMenu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(
                                onClick = { showDetailMoreMenu = true },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("post_detail_more_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "More post options",
                                    tint = secondaryTextColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showDetailMoreMenu,
                                onDismissRequest = { showDetailMoreMenu = false },
                                modifier = Modifier.testTag("post_detail_menu_dropdown")
                            ) {
                                if (post.contentText.isNotBlank()) {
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
                                            showDetailMoreMenu = false
                                            copyDetailPostTextAction()
                                        },
                                        modifier = Modifier.testTag("post_detail_menu_copy_text")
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
                                                    text = "Delete post",
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold,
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
                        val isTextOnly = post.imageResName.isBlank()
                        val maxLinesForPost = if (!isTextExpanded) 3 else Int.MAX_VALUE
                        val annotatedCaption = buildHighlightedPostText(post.contentText, primaryTextColor)
                        val captionMentions = annotatedCaption.getStringAnnotations("MENTION", 0, annotatedCaption.length)
                        val captionUrls = annotatedCaption.getStringAnnotations("URL", 0, annotatedCaption.length)

                        if (isTextExpanded && (textHasOverflow || isPostMoreThanFourLines(post.contentText))) {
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
                                textHasOverflow = layoutResult.didOverflowHeight || layoutResult.lineCount > 3 || isPostMoreThanFourLines(post.contentText)
                            },
                            modifier = Modifier
                                .semantics {
                                    onLongClick(label = "Copy post text") {
                                        copyDetailPostTextAction()
                                        true
                                    }
                                }
                                .then(
                                    if (captionMentions.isNotEmpty() || captionUrls.isNotEmpty()) {
                                        Modifier.pointerInput(annotatedCaption) {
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
                                                            try {
                                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(hitUrl))
                                                                context.startActivity(intent)
                                                                return@detectTapGestures
                                                            } catch (_: Exception) {}
                                                        }
                                                        val hitMention = annotatedCaption.getStringAnnotations(
                                                            tag = "MENTION",
                                                            start = (charIdx - 1).coerceAtLeast(0),
                                                            end = (charIdx + 1).coerceAtMost(annotatedCaption.length)
                                                        ).firstOrNull()?.item
                                                        if (hitMention != null) {
                                                            onOpenAuthorProfile(resolveMentionedPeep(hitMention))
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    } else Modifier
                                )
                                .testTag("post_detail_caption")
                        )
                        if (!isTextExpanded && (textHasOverflow || isPostMoreThanFourLines(post.contentText))) {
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



            // 3. Post Photo(s) (if uploaded with 1 or more images) - swipeable Instagram-style carousel + touch to view full screen
            if (hasImage) {
                item(key = "post_detail_image_box") {
                    if (postImagesList.size <= 1) {
                        val isCustomUpload = isCustomUri && resolvedDrawable == null
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .then(
                                    if (isCustomUpload) Modifier.aspectRatio(1f)
                                    else Modifier.height(145.dp)
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showFullScreenPhoto = true }
                                .testTag("post_detail_photo")
                        ) {
                            if (isCustomUri) {
                                AsyncImage(
                                    model = Uri.parse(post.imageResName.substringBefore(",")),
                                    contentDescription = post.contentText,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else if (resolvedDrawable != null) {
                                Image(
                                    painter = painterResource(id = resolvedDrawable),
                                    contentDescription = post.contentText,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Fullscreen,
                                        contentDescription = "Tap to view full screen",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Tap for full screen & save",
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    } else {
                        val detailPagerState = rememberPagerState(pageCount = { postImagesList.size })
                        val hasCustomUpload = postImagesList.any { isCustomImageUri(it) && resolveDrawableId(it) == null }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .then(
                                        if (hasCustomUpload) Modifier.aspectRatio(1f)
                                        else Modifier.height(155.dp)
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .testTag("post_detail_photo")
                            ) {
                                HorizontalPager(
                                    state = detailPagerState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("post_detail_carousel_pager")
                                ) { page ->
                                    val src = postImagesList[page]
                                    val dId = resolveDrawableId(src)
                                    if (isCustomImageUri(src)) {
                                        AsyncImage(
                                            model = Uri.parse(src),
                                            contentDescription = post.contentText,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable {
                                                    initialFullScreenPhotoIndex = page
                                                    showFullScreenPhoto = true
                                                }
                                        )
                                    } else if (dId != null) {
                                        Image(
                                            painter = painterResource(id = dId),
                                            contentDescription = post.contentText,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable {
                                                    initialFullScreenPhotoIndex = page
                                                    showFullScreenPhoto = true
                                                }
                                        )
                                    }
                                }
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "${detailPagerState.currentPage + 1}/${postImagesList.size}",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                postImagesList.indices.forEach { idx ->
                                    val isCurrent = detailPagerState.currentPage == idx
                                    Box(
                                        modifier = Modifier
                                            .size(if (isCurrent) 6.5.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(if (isCurrent) DeepPurplePrimary else secondaryTextColor.copy(alpha = 0.4f))
                                    )
                                }
                            }
                        }
                    }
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clickable(onClick = onToggleLike)
                                    .testTag("post_detail_like_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (post.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Like post",
                                    tint = if (post.isLiked) Color(0xFFEC4899) else primaryTextColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${post.likesCount}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = primaryTextColor,
                                fontFamily = InterFontFamily,
                                modifier = Modifier
                                    .clickable(onClick = onToggleLike)
                                    .testTag("post_detail_likes_count_text")
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("post_detail_comments_count")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChatBubbleOutline,
                                contentDescription = "Comments",
                                tint = primaryTextColor,
                                modifier = Modifier.size(19.dp)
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
                        text = "Comments (${effectiveComments.size})",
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
                    val isOwnComment = comment.authorHandle.removePrefix("@").equals(
                        userProfile.handle.removePrefix("@"),
                        ignoreCase = true
                    ) || comment.authorName.equals(userProfile.name, ignoreCase = true)

                    val triggerLikeOnOtherComment = {
                        if (!isOwnComment) {
                            val nextLiked = !comment.isLiked
                            val nextCount = if (nextLiked) comment.likesCount + 1 else (comment.likesCount - 1).coerceAtLeast(0)
                            localLikedCommentState = localLikedCommentState + (comment.id to (nextLiked to nextCount))
                            onToggleLikeComment(comment.id)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                    ) {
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
                                            if (!isOwnComment) {
                                                triggerLikeOnOtherComment()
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
                                size = 32.dp,
                                isOnline = false
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = comment.authorName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = primaryTextColor,
                                        fontFamily = InterFontFamily
                                    )
                                    if (comment.isVerified) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified",
                                            tint = DeepPurpleVerified,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val editedSuffix = if (comment.isEdited) " • edited" else ""
                                    Text(
                                        text = "${comment.authorHandle} • ${comment.timeAgo}$editedSuffix",
                                        fontSize = 11.sp,
                                        color = secondaryTextColor,
                                        fontFamily = InterFontFamily
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                val annotatedComment = buildHighlightedPostText(comment.text, primaryTextColor)
                                val commentMentions = annotatedComment.getStringAnnotations("MENTION", 0, annotatedComment.length)
                                val commentUrls = annotatedComment.getStringAnnotations("URL", 0, annotatedComment.length)
                                var commentLayoutResult by remember(comment.id, comment.text) { mutableStateOf<TextLayoutResult?>(null) }
                                Text(
                                    text = annotatedComment,
                                    fontSize = 13.sp,
                                    fontFamily = InterFontFamily,
                                    lineHeight = 17.sp,
                                    onTextLayout = { commentLayoutResult = it },
                                    modifier = Modifier
                                        .then(
                                            Modifier.pointerInput(comment.id, comment.text, isOwnComment) {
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
                                                                try {
                                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(hitUrl))
                                                                    context.startActivity(intent)
                                                                    return@detectTapGestures
                                                                } catch (_: Exception) {}
                                                            }
                                                            val hitMention = annotatedComment.getStringAnnotations(
                                                                tag = "MENTION",
                                                                start = (charIdx - 1).coerceAtLeast(0),
                                                                end = (charIdx + 1).coerceAtMost(annotatedComment.length)
                                                            ).firstOrNull()?.item
                                                            if (hitMention != null) {
                                                                onOpenAuthorProfile(resolveMentionedPeep(hitMention))
                                                            }
                                                        }
                                                    },
                                                    onLongPress = {
                                                        if (isOwnComment) {
                                                            selectedCommentIdForMenu = comment.id
                                                        }
                                                    },
                                                    onDoubleTap = {
                                                        if (!isOwnComment) {
                                                            triggerLikeOnOtherComment()
                                                        }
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
                                                color = DeepPurplePrimary,
                                                modifier = Modifier
                                                    .clickable {
                                                        onOpenAuthorProfile(resolveMentionedPeep(mentionedHandle))
                                                    }
                                                    .testTag("comment_mentioned_peep_${comment.id}_$cleanTag")
                                            )
                                        }
                                    }
                                }
                            }

                            if (!isOwnComment) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clickable { triggerLikeOnOtherComment() }
                                            .testTag("comment_like_button_${comment.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (comment.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = if (comment.isLiked) "Liked comment" else "Double tap to like comment",
                                            tint = if (comment.isLiked) DeepPurplePrimary else secondaryTextColor,
                                            modifier = Modifier
                                                .size(17.dp)
                                                .testTag("comment_like_heart_${comment.id}")
                                        )
                                    }
                                    if (comment.likesCount > 0 || comment.isLiked) {
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "${comment.likesCount.coerceAtLeast(if (comment.isLiked) 1 else 0)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (comment.isLiked) DeepPurplePrimary else secondaryTextColor,
                                            modifier = Modifier
                                                .clickable { triggerLikeOnOtherComment() }
                                                .testTag("comment_like_count_${comment.id}")
                                        )
                                    }
                                }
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
                                        isOnline = peep.isOnline
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "@${peep.handle.removePrefix("@")}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepPurplePrimary
                                        )
                                        Text(
                                            text = peep.name,
                                            fontSize = 10.sp,
                                            color = secondaryTextColor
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
        val commentPlaceholder = "Comment to $formattedAuthorHandle..."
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
                isOnline = true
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
                    text = "Post",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Full-screen Create a Post screen:
 * - Upload an image (optional) or choose text-only
 * - Write unlimited text which previews LIVE while typing on how the post will look on the feed
 * - Audience settings where user chooses who can view the post
 * - Delete post option
 */
@Composable
fun CreatePostScreen(
    userProfile: UserProfileState = UserProfileState(),
    onPublishPost: (content: String, location: String, includePhoto: Boolean, imageResOrUri: String, audience: AudiencePrivacyOption) -> Unit,
    onDeletePost: () -> Unit,
    onBack: () -> Unit
) {
    var postText by rememberSaveable { mutableStateOf("") }
    var locationText by rememberSaveable { mutableStateOf(userProfile.city.ifBlank { "Gaborone, Botswana 🇧🇼" }) }
    var selectedImagesCsv by rememberSaveable { mutableStateOf("") } // Supports 1, 2, or more images in user-chosen order
    var selectedAudience by rememberSaveable { mutableStateOf(AudiencePrivacyOption.PUBLIC) }

    val selectedImages = remember(selectedImagesCsv) {
        parsePostImageList(selectedImagesCsv)
    }

    val sampleFallbackPool = remember {
        listOf(
            "img_botswana_sunset_1790436069455",
            "img_avatar_lesego_1790436047817",
            "img_avatar_thabo_1790436058384",
            "img_avatar_kabelo_1790436036130"
        )
    }

    val appendFallbackPhoto: () -> Unit = {
        val nextPhoto = sampleFallbackPool.firstOrNull { it !in selectedImages }
            ?: sampleFallbackPool[selectedImages.size % sampleFallbackPool.size]
        selectedImagesCsv = (selectedImages + nextPhoto).joinToString(",")
    }

    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            selectedImagesCsv = (selectedImages + uris.map { it.toString() }).joinToString(",")
        } else {
            appendFallbackPhoto()
        }
    }

    val canPublishPost = postText.isNotBlank() || selectedImages.isNotEmpty()

    BackHandler {
        onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("create_post_screen")
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("create_post_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Create a post",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        postText = ""
                        selectedImagesCsv = ""
                        onDeletePost()
                    },
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("create_post_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete post",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete post", fontSize = 12.sp, color = Color(0xFFEF4444), fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        if (canPublishPost) {
                            onPublishPost(
                                postText.trim(),
                                locationText,
                                selectedImages.isNotEmpty(),
                                selectedImages.joinToString(","),
                                selectedAudience
                            )
                        }
                    },
                    enabled = canPublishPost,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepPurplePrimary,
                        contentColor = Color.White,
                        disabledContainerColor = DeepPurplePrimary.copy(alpha = 0.38f),
                        disabledContentColor = Color.White.copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("create_post_publish_button")
                ) {
                    Text(
                        text = "Publish",
                        color = if (canPublishPost) Color.White else Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Audience Settings: Who can view this post
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_post_audience_section")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Who can view this post: ${selectedAudience.label}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                val postAudienceOptions = remember {
                    AudiencePrivacyOption.entries.filter { it != AudiencePrivacyOption.NO_ONE }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(postAudienceOptions) { option ->
                        val selected = selectedAudience == option
                        FilterChip(
                            selected = selected,
                            onClick = { selectedAudience = option },
                            label = { Text(option.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepPurplePrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("create_post_audience_${option.name}")
                        )
                    }
                }
            }

            // 2. Unlimited Text Input
            OutlinedTextField(
                value = postText,
                onValueChange = { postText = it },
                label = { Text("Write your post (unlimited text)...") },
                placeholder = { Text("What's on your mind? Preview updates live below while you type...") },
                minLines = 3,
                maxLines = Int.MAX_VALUE,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_post_text_input")
            )

            // 3. Multi-Image Upload & Arrangement Section (Instagram-style 2+ photos & custom ordering)
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedImages.isEmpty()) "Upload Photos (1, 2 or more)" else "Uploaded Photos (${selectedImages.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Tap Upload Photo to add 2+ photos and arrange which photo starts first",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                multiPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }.onFailure {
                                appendFallbackPhoto()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("create_post_upload_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = "Upload Image",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedImages.isEmpty()) "Upload Photo" else "Add Another Photo",
                            fontSize = 12.sp,
                            color = DeepPurplePrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (selectedImages.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Arrange photo order (choose 1st start photo, 2nd, 3rd...):",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepPurplePrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_post_photo_order_list")
                    ) {
                        itemsIndexed(selectedImages) { index, imgSource ->
                            val ordinalLabel = when (index) {
                                0 -> "1st (Start)"
                                1 -> "2nd"
                                2 -> "3rd"
                                else -> "${index + 1}th"
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .width(124.dp)
                                    .testTag("create_post_photo_item_$index")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                    ) {
                                        val drawableId = resolveDrawableId(imgSource)
                                        if (isCustomImageUri(imgSource)) {
                                            AsyncImage(
                                                model = Uri.parse(imgSource),
                                                contentDescription = "Selected photo ${index + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else if (drawableId != null) {
                                            Image(
                                                painter = painterResource(id = drawableId),
                                                contentDescription = "Selected photo ${index + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Surface(
                                            color = if (index == 0) DeepPurplePrimary else Color.Black.copy(alpha = 0.7f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp)
                                                .testTag("create_post_photo_badge_$index")
                                        ) {
                                            Text(
                                                text = ordinalLabel,
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.65f))
                                                .clickable {
                                                    val updated = selectedImages.toMutableList().also { it.removeAt(index) }
                                                    selectedImagesCsv = updated.joinToString(",")
                                                }
                                                .testTag("create_post_remove_photo_$index"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Remove photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Reorder controls: Move Left (<), Make 1st (Start), Move Right (>)
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (index > 0) DeepPurplePrimary.copy(alpha = 0.16f)
                                                    else Color.Transparent
                                                )
                                                .clickable(enabled = index > 0) {
                                                    if (index > 0) {
                                                        val mutable = selectedImages.toMutableList()
                                                        val item = mutable.removeAt(index)
                                                        mutable.add(index - 1, item)
                                                        selectedImagesCsv = mutable.joinToString(",")
                                                    }
                                                }
                                                .testTag("create_post_move_left_$index"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                contentDescription = "Move photo earlier",
                                                tint = if (index > 0) DeepPurplePrimary else Color.Gray.copy(alpha = 0.4f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        if (index > 0) {
                                            Text(
                                                text = "Make 1st",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = DeepPurplePrimary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        val mutable = selectedImages.toMutableList()
                                                        val item = mutable.removeAt(index)
                                                        mutable.add(0, item)
                                                        selectedImagesCsv = mutable.joinToString(",")
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                                    .testTag("create_post_make_first_$index")
                                            )
                                        } else {
                                            Text(
                                                text = "Start ★",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = DeepPurplePrimary
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (index < selectedImages.lastIndex) DeepPurplePrimary.copy(alpha = 0.16f)
                                                    else Color.Transparent
                                                )
                                                .clickable(enabled = index < selectedImages.lastIndex) {
                                                    if (index < selectedImages.lastIndex) {
                                                        val mutable = selectedImages.toMutableList()
                                                        val item = mutable.removeAt(index)
                                                        mutable.add(index + 1, item)
                                                        selectedImagesCsv = mutable.joinToString(",")
                                                    }
                                                }
                                                .testTag("create_post_move_right_$index"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "Move photo later",
                                                tint = if (index < selectedImages.lastIndex) DeepPurplePrimary else Color.Gray.copy(alpha = 0.4f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = { selectedImagesCsv = "" },
                            label = { Text("Remove Image (Text Only)", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeepPurplePrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("create_post_no_image_chip")
                        )
                    }
                }
            }

            // 4. Live Preview While Typing
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_post_live_preview_section")
            ) {
                Text(
                    text = "Live Post Preview (previews while typing)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = DeepPurplePrimary
                )
                Spacer(modifier = Modifier.height(4.dp))

                val previewPost = remember(postText, locationText, selectedImagesCsv, selectedAudience, userProfile) {
                    UpdatePostEntity(
                        id = "live_preview",
                        authorName = userProfile.name,
                        authorHandle = userProfile.handle,
                        authorAvatarResName = userProfile.effectiveUploadedAvatar(),
                        location = "$locationText • ${selectedAudience.label}",
                        timeAgo = "Live Preview",
                        contentText = postText.ifBlank { "Your post text will preview right here as you type..." },
                        imageResName = selectedImagesCsv,
                        likesCount = 1,
                        commentsCount = 0,
                        isLiked = true
                    )
                }

                MegaPostCard(
                    post = previewPost,
                    onLike = {},
                    onDeletePost = {
                        postText = ""
                        selectedImagesCsv = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    cardTestTag = "create_post_live_preview_card"
                )
            }
        }
    }
}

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
    userProfile: UserProfileState = UserProfileState(),
    postComments: Map<String, List<PostCommentItem>> = emptyMap(),
    onMarkNotificationRead: (String) -> Unit = {},
    onMarkAllRead: () -> Unit = {},
    onToggleLikePost: (UpdatePostEntity) -> Unit = {},
    onAddCommentToPost: (UpdatePostEntity, String) -> Unit = { _, _ -> },
    onOpenAuthorProfile: (PeepEntity) -> Unit = {},
    onOpenWave: ((String) -> Unit)? = null,
    onOpenStoryById: (String) -> Unit = {},
    onOpenChat: ((String) -> Unit)? = null,
    onBack: () -> Unit
) {
    var selectedFilter by rememberSaveable { mutableStateOf("ALL") }
    var selectedPostIdForDetail by rememberSaveable { mutableStateOf<String?>(null) }

    val openedPost = remember(posts, selectedPostIdForDetail) {
        posts.find { it.id == selectedPostIdForDetail }
    }
    if (openedPost != null) {
        MegaPostDetailScreen(
            post = openedPost,
            peeps = peeps,
            userProfile = userProfile,
            comments = postComments[openedPost.id].orEmpty(),
            onToggleLike = { onToggleLikePost(openedPost) },
            onAddComment = { text -> onAddCommentToPost(openedPost, text) },
            onOpenAuthorProfile = { peep ->
                selectedPostIdForDetail = null
                onOpenAuthorProfile(peep)
            },
            onBack = { selectedPostIdForDetail = null }
        )
        return
    }

    BackHandler {
        onBack()
    }

    val filteredNotifications = remember(notifications, selectedFilter, userProfile.handle, userProfile.name) {
        val currentHandleClean = userProfile.handle.trim().removePrefix("@")
        val visibleForCurrentUser = notifications.filter { notif ->
            val excludedClean = notif.excludedActorHandle.trim().removePrefix("@")
            val isExcludedSender = excludedClean.isNotEmpty() &&
                excludedClean.equals(currentHandleClean, ignoreCase = true)
            val recipientClean = notif.recipientHandle.trim().removePrefix("@")
            val matchesRecipient = recipientClean.isEmpty() ||
                recipientClean.equals(currentHandleClean, ignoreCase = true)
            !isExcludedSender && matchesRecipient
        }
        when (selectedFilter) {
            "MENTION" -> visibleForCurrentUser.filter {
                it.type == ActivityNotificationType.STORY_MENTION ||
                    it.titleText.contains("mention", true) ||
                    it.previewText.contains("@")
            }
            "WAVE" -> visibleForCurrentUser.filter {
                it.type == ActivityNotificationType.WAVE_NOTIFICATION || it.channelId.isNotBlank()
            }
            "STORY" -> visibleForCurrentUser.filter {
                it.type == ActivityNotificationType.STORY_NOTIFICATION || it.type == ActivityNotificationType.STORY_MENTION
            }
            "POST_COMMENT" -> visibleForCurrentUser.filter {
                it.type == ActivityNotificationType.POST_COMMENT
            }
            "NEW_POST" -> visibleForCurrentUser.filter {
                it.type == ActivityNotificationType.NEW_POST
            }
            else -> visibleForCurrentUser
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
                    Text(
                        text = "Notifications",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("notifications_header_title")
                    )
                }
            }

            TextButton(
                onClick = onMarkAllRead,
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
                Text("Mark all read", color = DeepPurplePrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Subtitle
        Text(
            text = "Live Activity • Mentions ⚡ • Waves • Stories • Comments",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 4.dp)
        )

        // Filter Chips: All | Mentions ⚡ | Waves 🌊 | Stories 📸 | Comments 💭 | Posts
        val filterOptions = remember {
            listOf(
                "ALL" to "All",
                "MENTION" to "Mentions ⚡",
                "WAVE" to "Waves 🌊",
                "STORY" to "Stories 📸",
                "POST_COMMENT" to "Comments 💭",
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
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key },
                    label = { Text(label, fontSize = 12.sp) },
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
                                    imageVector = Icons.Filled.NotificationsNone,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary.copy(alpha = alphaAnim),
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Empty state,your pop ups for posts and comments will appear here",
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
                val bgTint = if (!notif.isRead) SoftPurpleTint.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                Surface(
                    color = bgTint,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onMarkNotificationRead(notif.id)
                            if (notif.type == ActivityNotificationType.NEW_MESSAGE || notif.targetChatId.isNotBlank()) {
                                val targetChat = notif.targetChatId.ifBlank { notif.postId }
                                onOpenChat?.invoke(targetChat)
                            } else if (notif.type == ActivityNotificationType.STORY_NOTIFICATION || notif.type == ActivityNotificationType.STORY_MENTION) {
                                onOpenStoryById(notif.postId)
                            } else if (notif.type == ActivityNotificationType.WAVE_NOTIFICATION || notif.channelId.isNotBlank()) {
                                onOpenWave?.invoke(notif.channelId.ifBlank { notif.postId })
                            } else {
                                selectedPostIdForDetail = notif.postId
                            }
                        }
                        .testTag("notification_item_${notif.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            MegaAvatar(
                                avatarResName = notif.actorAvatarResName,
                                name = notif.actorName,
                                size = 46.dp,
                                isOnline = true
                            )
                            val badgeColor = when (notif.type) {
                                ActivityNotificationType.STORY_MENTION -> Color(0xFFF59E0B)
                                ActivityNotificationType.NEW_MESSAGE -> Color(0xFF2563EB)
                                ActivityNotificationType.WAVE_NOTIFICATION -> Color(0xFF7C3AED)
                                ActivityNotificationType.STORY_NOTIFICATION -> Color(0xFFEC4899)
                                ActivityNotificationType.POST_COMMENT -> DeepPurplePrimary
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
                                if (notif.type == ActivityNotificationType.STORY_MENTION) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_notification_bolt),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = when (notif.type) {
                                            ActivityNotificationType.NEW_MESSAGE -> Icons.Filled.ChatBubbleOutline
                                            ActivityNotificationType.WAVE_NOTIFICATION -> Icons.Filled.AutoAwesome
                                            ActivityNotificationType.STORY_NOTIFICATION -> Icons.Filled.AddPhotoAlternate
                                            ActivityNotificationType.POST_COMMENT -> Icons.Filled.ChatBubbleOutline
                                            else -> Icons.Filled.AutoAwesome
                                        },
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            val showVerified = notif.isVerified && notif.type != ActivityNotificationType.STORY_MENTION && !notif.titleText.contains("mention", true) && !notif.previewText.contains("mention", true)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = notif.titleText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (showVerified) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Verified",
                                        tint = DeepPurpleVerified,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = notif.previewText,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${notif.actorHandle} • ${notif.timeAgo}",
                                    fontSize = 11.sp,
                                    color = DeepPurplePrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                if (showVerified) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Verified",
                                        tint = DeepPurpleVerified,
                                        modifier = Modifier.size(11.5.dp)
                                    )
                                }
                            }
                        }

                        val thumbRes = resolveDrawableId(notif.postImageResName)
                        if (thumbRes != null) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Image(
                                painter = painterResource(id = thumbRes),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}
}
