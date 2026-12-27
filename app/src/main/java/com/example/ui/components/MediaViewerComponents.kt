package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint
import java.io.File

data class ViewableMediaItem(
    val id: String,
    val title: String,
    val caption: String,
    val authorName: String,
    val authorHandle: String,
    val authorAvatarResName: String,
    val locationOrSubtitle: String,
    val drawableResId: Int? = null,
    val imageUri: String = "",
    val initialLikesCount: Int = 0,
    val isProfilePicture: Boolean = false,
    val isVerified: Boolean = false,
    val isCommented: Boolean = false
)

fun buildProfilePostsList(
    ownerId: String,
    ownerName: String,
    ownerHandle: String,
    ownerAvatar: String,
    ownerCity: String
): List<ViewableMediaItem> {
    return emptyList()
}


suspend fun saveMediaToGallery(
    context: Context,
    title: String,
    drawableResId: Int? = null,
    imageUri: String = "",
    avatarResName: String = "",
    authorName: String = "",
    isProfilePicture: Boolean = false
): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    val cleanUri = imageUri.trim()

    val isVideo = com.example.data.isVideoUrlString(cleanUri) ||
        cleanUri.endsWith(".mp4", ignoreCase = true) ||
        cleanUri.contains("megachat_videos", ignoreCase = true)
    if (isVideo) {
        val ok = com.example.ui.screens.saveVideoToGallery(context, cleanUri, title)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            android.widget.Toast.makeText(
                context,
                if (ok) "Video saved to gallery! ✅" else "Failed to download video.",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
        return@withContext ok
    }

    val bitmapFromUri: Bitmap? = if (cleanUri.isNotBlank()) {
        runCatching {
            when {
                cleanUri.startsWith("drawable://") -> {
                    val resName = cleanUri.removePrefix("drawable://")
                    val resId = resolveDrawableId(resName)
                    if (resId != null) BitmapFactory.decodeResource(context.resources, resId) else null
                }
                cleanUri.startsWith("file://") -> {
                    val path = Uri.parse(cleanUri).path
                    if (!path.isNullOrBlank() && File(path).exists()) {
                        BitmapFactory.decodeFile(path)
                    } else null
                }
                cleanUri.startsWith("content://") -> {
                    context.contentResolver.openInputStream(Uri.parse(cleanUri))?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                cleanUri.startsWith("http://") || cleanUri.startsWith("https://") -> {
                    val req = okhttp3.Request.Builder().url(cleanUri).build()
                    okhttp3.OkHttpClient().newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            resp.body?.byteStream()?.use { stream ->
                                BitmapFactory.decodeStream(stream)
                            }
                        } else null
                    }
                }
                else -> {
                    val resId = resolveDrawableId(cleanUri)
                    if (resId != null) BitmapFactory.decodeResource(context.resources, resId) else null
                }
            }
        }.getOrNull()
    } else null

    val bitmap: Bitmap? = bitmapFromUri ?: runCatching {
        if (cleanUri.isBlank() && drawableResId != null && drawableResId != 0) {
            BitmapFactory.decodeResource(context.resources, drawableResId)
        } else null
    }.getOrNull() ?: runCatching {
        if (cleanUri.isBlank() && avatarResName.isNotBlank()) {
            val cleanAvatar = avatarResName.trim()
            when {
                cleanAvatar.startsWith("http://") || cleanAvatar.startsWith("https://") -> {
                    val req = okhttp3.Request.Builder().url(cleanAvatar).build()
                    okhttp3.OkHttpClient().newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) resp.body?.byteStream()?.use { BitmapFactory.decodeStream(it) } else null
                    }
                }
                cleanAvatar.startsWith("content://") -> {
                    context.contentResolver.openInputStream(Uri.parse(cleanAvatar))?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                cleanAvatar.startsWith("file://") -> {
                    val p = Uri.parse(cleanAvatar).path
                    if (!p.isNullOrBlank() && File(p).exists()) BitmapFactory.decodeFile(p) else null
                }
                else -> {
                    val resId = resolveDrawableId(cleanAvatar)
                    if (resId != null) BitmapFactory.decodeResource(context.resources, resId) else null
                }
            }
        } else null
    }.getOrNull()

    val finalBitmap: Bitmap = bitmap ?: if (isProfilePicture && cleanUri.isBlank()) {
        createExactAvatarBitmap(authorName.ifBlank { title }, avatarResName, context)
    } else {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            runCatching { Toast.makeText(context, "Failed to download image. Try again.", Toast.LENGTH_SHORT).show() }
        }
        return@withContext false
    }

    val cleanTitle = title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(32).ifBlank { "MegaChat_Media" }
    val filename = "${cleanTitle}_${System.currentTimeMillis()}.jpg"

    val savedToMediaStore = runCatching {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/MegaChatGo")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        if (uri != null) {
            resolver.openOutputStream(uri)?.use { outStream ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 94, outStream)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            }
            true
        } else {
            false
        }
    }.getOrDefault(false)

    val savedFallback = if (!savedToMediaStore) {
        runCatching {
            val galleryDir = File(context.filesDir, "saved_gallery").apply { mkdirs() }
            val outFile = File(galleryDir, filename)
            outFile.outputStream().use { outStream ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 94, outStream)
            }
            true
        }.getOrDefault(false)
    } else false

    val ok = savedToMediaStore || savedFallback
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
        runCatching {
            Toast.makeText(
                context,
                if (ok) "Saved to Gallery 📸" else "Failed to download image.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    ok
}

private fun createExactAvatarBitmap(name: String, avatarResName: String, context: Context): Bitmap {
    val cleanRes = avatarResName.removePrefix("drawable://").trim()
    val resId = resolveDrawableId(cleanRes) ?: resolveDrawableId(name)
    if (resId != null) {
        val bmp = runCatching { BitmapFactory.decodeResource(context.resources, resId) }.getOrNull()
        if (bmp != null) return bmp
    }
    val size = 800
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#1B1230")
    }
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

    val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#4B0082")
    }
    canvas.drawCircle(size / 2f, size / 2f, size * 0.42f, circlePaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#8A2BE2")
        style = Paint.Style.STROKE
        strokeWidth = 14f
    }
    canvas.drawCircle(size / 2f, size / 2f, size * 0.42f, borderPaint)

    val initials = name.split(" ")
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .take(2)
        .joinToString("")
        .ifBlank { name.take(2).uppercase() }

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 140f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    val yPos = (size / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
    canvas.drawText(initials, size / 2f, yPos, textPaint)
    return bmp
}

@Composable
fun FullScreenMediaViewerModal(
    item: ViewableMediaItem,
    isLiked: Boolean,
    likesCount: Int,
    onToggleLike: () -> Unit,
    onDismiss: () -> Unit,
    onSavedToGallery: (String) -> Unit = {},
    items: List<ViewableMediaItem> = listOf(item),
    initialIndex: Int = items.indexOfFirst { it.id == item.id }.coerceAtLeast(0),
    isItemLiked: (ViewableMediaItem) -> Boolean = { isLiked },
    getItemLikesCount: (ViewableMediaItem) -> Int = { likesCount },
    onToggleItemLike: (ViewableMediaItem) -> Unit = { onToggleLike() },
    onAddToStory: ((ViewableMediaItem) -> Unit)? = null,
    showTextOverlay: Boolean = false,
    isOwnProfilePicture: Boolean = false,
    canShowProfilePicLikes: Boolean = true
) {
    val context = LocalContext.current
    val mediaList = remember(items, item) {
        val rawList = if (items.isNotEmpty()) items else listOf(item)
        rawList.flatMap { mediaItem ->
            val parts = mediaItem.imageUri.split(",").map { it.trim() }.filter { it.isNotBlank() }
            if (parts.size > 1) {
                parts.mapIndexed { idx, partUri ->
                    val partDrawable = resolveDrawableId(partUri.removePrefix("drawable://"))
                    mediaItem.copy(
                        id = if (idx == 0) mediaItem.id else "${mediaItem.id}_photo_$idx",
                        drawableResId = partDrawable ?: mediaItem.drawableResId,
                        imageUri = partUri
                    )
                }
            } else {
                listOf(mediaItem)
            }
        }
    }
    val safeInitialPage = initialIndex.coerceIn(0, (mediaList.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(
        initialPage = safeInitialPage,
        pageCount = { mediaList.size }
    )
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val currentItem = mediaList.getOrElse(pagerState.currentPage) { item }
    val currentLiked = isItemLiked(currentItem)
    val currentLikesCount = getItemLikesCount(currentItem)
    val isSelfPost = currentItem.authorHandle.removePrefix("@").equals("tebogo_seroke", ignoreCase = true) ||
        currentItem.authorName.contains("Tebogo", ignoreCase = true) ||
        currentItem.authorName.startsWith("You", ignoreCase = true)

    var downloadedJustNow by remember(currentItem.id) { mutableStateOf(false) }
    var statusBanner by remember(currentItem.id) { mutableStateOf<String?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<String?>(null) }
    var showHeartBurst by remember(currentItem.id) { mutableStateOf(false) }
    val likeButtonScale by animateFloatAsState(
        targetValue = if (currentLiked) 1.0f else 0.98f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "viewerLikeScale"
    )
    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            kotlinx.coroutines.delay(700L)
            showHeartBurst = false
        }
    }

    BackHandler {
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            color = Color(0xFF0D0819),
            modifier = Modifier
                .fillMaxSize()
                .testTag(if (currentItem.isProfilePicture) "profile_picture_viewer_modal" else "post_media_viewer_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Author Bar + Post Counter + Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        MegaAvatar(
                            avatarResName = currentItem.authorAvatarResName,
                            name = currentItem.authorName,
                            size = 44.dp,
                            isOnline = false
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            com.example.ui.components.OwnerNameBadge(
                                name = currentItem.authorName,
                                isVerified = currentItem.isVerified,
                                handle = currentItem.authorHandle,
                                color = Color.White,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                badgeSize = 16.dp,
                                badgeLeadingSpacing = 6.dp
                            )
                            Text(
                                text = "${currentItem.authorHandle} • ${currentItem.locationOrSubtitle}",
                                color = Color.White.copy(alpha = 0.72f),
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!currentItem.isProfilePicture && mediaList.size > 1) {
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("viewer_page_counter_badge")
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${mediaList.size}",
                                color = Color.White,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!currentItem.isProfilePicture) {
                            Box {
                                IconButton(
                                    onClick = { showMoreMenu = true },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .testTag("viewer_more_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "More options",
                                        tint = Color.White
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false }
                                ) {
                                    if (isSelfPost) {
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
                                                    Text("Delete post", color = Color(0xFFEF4444), fontWeight = FontWeight.SemiBold)
                                                }
                                            },
                                            onClick = {
                                                showMoreMenu = false
                                                pendingAction = "DELETE"
                                            }
                                        )
                                    }
                                    val isCurrentVideo = currentItem.imageUri.endsWith(".mp4", ignoreCase = true) ||
                                        currentItem.imageUri.endsWith(".mov", ignoreCase = true) ||
                                        currentItem.imageUri.contains("megachat_videos", ignoreCase = true) ||
                                        currentItem.title.contains("video", ignoreCase = true)

                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.FileDownload,
                                                    contentDescription = null,
                                                    tint = DeepPurplePrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(if (isCurrentVideo) "Save video" else "Save image", fontWeight = FontWeight.SemiBold)
                                            }
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            coroutineScope.launch {
                                                if (isCurrentVideo) {
                                                    Toast.makeText(context, "Saving video...", Toast.LENGTH_SHORT).show()
                                                }
                                                val ok = saveMediaToGallery(
                                                    context = context,
                                                    title = currentItem.title,
                                                    drawableResId = currentItem.drawableResId,
                                                    imageUri = currentItem.imageUri,
                                                    avatarResName = currentItem.authorAvatarResName,
                                                    authorName = currentItem.authorName,
                                                    isProfilePicture = currentItem.isProfilePicture
                                                )
                                                if (ok) {
                                                    downloadedJustNow = true
                                                    val feedback = if (isCurrentVideo) "Video saved to gallery! ✅" else "Saved to Gallery"
                                                    statusBanner = feedback
                                                    onSavedToGallery(feedback)
                                                }
                                            }
                                        }
                                    )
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
                                                Text("Re-post", fontWeight = FontWeight.SemiBold)
                                            }
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            pendingAction = "REPOST"
                                        }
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
                                                Text("Add to story", fontWeight = FontWeight.SemiBold)
                                            }
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            pendingAction = "ADD_TO_STORY"
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .testTag("viewer_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close viewer",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Center Swipeable Viewable Image (HorizontalPager for Posts or Single Profile Picture)
                var currentZoomScale by remember { mutableFloatStateOf(1f) }
                LaunchedEffect(pagerState.currentPage) {
                    currentZoomScale = 1f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = currentZoomScale <= 1.02f,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("viewer_posts_pager")
                    ) { page ->
                        val pageItem = mediaList[page]
                        val resolvedDrawable = pageItem.drawableResId
                            ?: if (pageItem.imageUri.startsWith("drawable://")) {
                                resolveDrawableId(pageItem.imageUri.removePrefix("drawable://"))
                                    ?: R.drawable.img_avatar_kabelo_1790436036130
                            } else {
                                resolveDrawableId(pageItem.imageUri)
                            }

                        val isCustomUri = pageItem.imageUri.startsWith("content://") ||
                            pageItem.imageUri.startsWith("file://") ||
                            pageItem.imageUri.startsWith("http://") ||
                            pageItem.imageUri.startsWith("https://")

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (pageItem.isProfilePicture) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .border(
                                            width = 3.dp,
                                            color = Color(0xFFA855F7),
                                            shape = CircleShape
                                        )
                                        .background(Color(0xFF1B1035))
                                        .pointerInput(pageItem.id, isOwnProfilePicture, canShowProfilePicLikes, currentLiked) {
                                            if (!isOwnProfilePicture && canShowProfilePicLikes) {
                                                detectTapGestures(
                                                    onDoubleTap = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        showHeartBurst = true
                                                        if (!isItemLiked(pageItem)) {
                                                            onToggleItemLike(pageItem)
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                        .then(
                                            if (page == pagerState.currentPage) {
                                                Modifier.testTag("viewer_media_image")
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        isCustomUri -> {
                                            AsyncImage(
                                                model = Uri.parse(pageItem.imageUri),
                                                contentDescription = pageItem.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        resolvedDrawable != null -> {
                                            Image(
                                                painter = painterResource(id = resolvedDrawable),
                                                contentDescription = pageItem.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        else -> {
                                            MegaAvatar(
                                                avatarResName = pageItem.authorAvatarResName,
                                                name = pageItem.authorName,
                                                size = 220.dp,
                                                isOnline = false
                                            )
                                        }
                                    }
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = showHeartBurst && page == pagerState.currentPage,
                                        enter = scaleIn(
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            ),
                                            initialScale = 0.4f
                                        ) + fadeIn(),
                                        exit = scaleOut(targetScale = 1.25f) + fadeOut()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Favorite,
                                            contentDescription = null,
                                            tint = Color(0xFFEC4899).copy(alpha = 0.92f),
                                            modifier = Modifier.size(96.dp)
                                        )
                                    }
                                }
                            } else {
                                ZoomableMediaBox(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black),
                                    onScaleChanged = { newScale ->
                                        if (page == pagerState.currentPage) {
                                            currentZoomScale = newScale
                                        }
                                    }
                                ) { zoomModifier ->
                                    val imageTagModifier = if (page == pagerState.currentPage) {
                                        Modifier.testTag("viewer_media_image")
                                    } else {
                                        Modifier
                                    }
                                    when {
                                        isCustomUri -> {
                                            AsyncImage(
                                                model = Uri.parse(pageItem.imageUri),
                                                contentDescription = pageItem.title,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .then(zoomModifier)
                                                    .then(imageTagModifier)
                                            )
                                        }
                                        resolvedDrawable != null -> {
                                            Image(
                                                painter = painterResource(id = resolvedDrawable),
                                                contentDescription = pageItem.title,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .then(zoomModifier)
                                                    .then(imageTagModifier)
                                            )
                                        }
                                        else -> {
                                            MegaAvatar(
                                                avatarResName = pageItem.authorAvatarResName,
                                                name = pageItem.authorName,
                                                size = 220.dp,
                                                isOnline = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Prev / Next quick navigation buttons + swipe hint for multi-post viewers
                    if (!currentItem.isProfilePicture && mediaList.size > 1) {
                        if (pagerState.currentPage > 0) {
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 6.dp)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.52f))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                    .testTag("viewer_prev_post_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous post",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        if (pagerState.currentPage < mediaList.size - 1) {
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 6.dp)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.52f))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                    .testTag("viewer_next_post_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next post",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Caption + Like (with count) + Download (saves to Gallery)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!currentItem.isProfilePicture && mediaList.size > 1) {
                        Text(
                            text = "Swipe left or right for next post",
                            color = Color.White.copy(alpha = 0.62f),
                            fontFamily = InterFontFamily,
                            fontSize = 11.5.sp,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("viewer_swipe_hint_text")
                        )
                    }

                    val isGenericTitle = currentItem.title.endsWith("'s Post", ignoreCase = true) ||
                        currentItem.title.endsWith("'s post", ignoreCase = true) ||
                        currentItem.title.contains("Tebogo Seroke's post", ignoreCase = true)
                    val displayTitle = if (isGenericTitle) "" else currentItem.title
                    val displayCaption = currentItem.caption

                    if (showTextOverlay && (displayTitle.isNotBlank() || displayCaption.isNotBlank())) {
                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                if (displayTitle.isNotBlank()) {
                                    Text(
                                        text = displayTitle,
                                        color = Color.White,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        modifier = Modifier.testTag("viewer_title_text")
                                    )
                                }
                                if (displayCaption.isNotBlank()) {
                                    if (displayTitle.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                    Text(
                                        text = displayCaption,
                                        color = Color.White.copy(alpha = 0.86f),
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp,
                                        modifier = Modifier.testTag("viewer_caption_text")
                                    )
                                }
                            }
                        }
                    }

                    statusBanner?.let { msg ->
                        Surface(
                            color = OnlineGreen.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("viewer_saved_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = OnlineGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = msg,
                                    color = Color.White,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Like button / count
                        if (currentItem.isProfilePicture && !canShowProfilePicLikes) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else if (currentItem.isProfilePicture && isOwnProfilePicture) {
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("viewer_like_count_readonly")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    Icon(
                                        imageVector = if (currentLikesCount > 0) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Profile picture likes",
                                        tint = if (currentLikesCount > 0) Color(0xFFEC4899) else Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (currentLikesCount == 1) "1 Like" else "$currentLikesCount Likes",
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color.White,
                                        modifier = Modifier.testTag("viewer_like_count")
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (!currentLiked) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showHeartBurst = true
                                    } else {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onToggleItemLike(currentItem)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (currentLiked) Color(0xFFEC4899) else Color.White.copy(alpha = 0.14f),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .scale(likeButtonScale)
                                    .testTag("viewer_like_button")
                            ) {
                                Icon(
                                    imageVector = if (currentLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Like",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (currentLikesCount == 1) "1 Like" else "$currentLikesCount Likes",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White,
                                    modifier = Modifier.testTag("viewer_like_count")
                                )
                            }
                        }

                        // Download button which saves to gallery
                        Button(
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
                                    if (ok) {
                                        downloadedJustNow = true
                                        val feedback = "Saved to Gallery"
                                        statusBanner = feedback
                                        onSavedToGallery(feedback)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (downloadedJustNow) OnlineGreen else DeepPurplePrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("viewer_download_button")
                        ) {
                            Icon(
                                imageVector = if (downloadedJustNow) Icons.Filled.Check else Icons.Filled.FileDownload,
                                contentDescription = "Save to Gallery",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (downloadedJustNow) "Saved to Gallery" else "Download",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    if (pendingAction != null) {
        val action = pendingAction
        val titleText = when (action) {
            "DELETE" -> "Delete post?"
            "REPOST" -> "Re-post this?"
            else -> "Add to story?"
        }
        val messageText = when (action) {
            "DELETE" -> "Are you sure you want to permanently delete this post from your profile? This cannot be undone."
            "REPOST" -> "Do you want to re-share this post to your updates feed?"
            else -> "Do you want to add this post's media directly to your Story?"
        }
        val confirmText = when (action) {
            "DELETE" -> "Delete"
            "REPOST" -> "Re-post"
            else -> "Add"
        }
        val buttonColor = if (action == "DELETE") Color(0xFFEF4444) else DeepPurplePrimary

        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text(titleText, fontWeight = FontWeight.Bold) },
            text = { Text(messageText) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingAction = null
                        if (action == "ADD_TO_STORY" && onAddToStory != null) {
                            onAddToStory(currentItem)
                        } else {
                            val feedback = when (action) {
                                "DELETE" -> "Post deleted successfully 🗑️"
                                "REPOST" -> "Post re-shared successfully! 🔁"
                                else -> "Added to your story! 📸"
                            }
                            Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                        }
                        if (action == "DELETE") {
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = buttonColor)
                ) {
                    Text(confirmText, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAction = null }) {
                    Text("Cancel", color = DeepPurplePrimary)
                }
            }
        )
    }
}
