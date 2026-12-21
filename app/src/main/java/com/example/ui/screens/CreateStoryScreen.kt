package com.example.ui.screens

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.data.AudiencePrivacyOption
import com.example.data.PeepEntity
import com.example.data.UserProfileState
import com.example.data.isVideoUrlString
import com.example.ui.components.*
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.LightPurpleAccent
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class DragItem(
    val id: String,
    val text: String,
    var offset: Offset,
    val type: String = "MENTION" // "MENTION", "EMOJI"
)

data class DrawingPath(
    val path: Path,
    val color: Color,
    val strokeWidth: Float = 5f
)

private fun parseMediaUrisFromCsv(raw: String): List<String> =
    raw.split(",").map { it.trim() }.filter { it.isNotBlank() }

private fun inferMediaType(context: android.content.Context, uris: List<String>, explicitType: String): String {
    if (uris.isEmpty()) return "none"
    if (explicitType.equals("video", ignoreCase = true)) return "video"
    if (explicitType.equals("photo", ignoreCase = true) || explicitType.equals("image", ignoreCase = true)) {
        return "photo"
    }
    val first = uris.first()
    val mime = runCatching {
        context.contentResolver.getType(Uri.parse(first))
    }.getOrNull().orEmpty().lowercase()
    return if (mime.startsWith("video/") || isVideoUrlString(first)) "video" else "photo"
}

@Composable
fun CreateStoryScreen(
    userProfile: UserProfileState = UserProfileState(),
    allPeeps: List<PeepEntity> = emptyList(),
    initialMediaUris: List<String> = emptyList(),
    initialMediaType: String = "none",
    onOpenMediaPicker: (() -> Unit)? = null,
    onPublishStory: (
        caption: String,
        location: String,
        imageResOrUri: String,
        audience: AudiencePrivacyOption,
        mentionedPeepIds: List<String>
    ) -> Unit = { _, _, _, _, _ -> },
    onPublishStoryFull: ((
        caption: String,
        location: String,
        imageResOrUri: String,
        audience: AudiencePrivacyOption,
        mentionedPeepIds: List<String>,
        filterName: String,
        drawingData: String,
        stickersData: String,
        mentionsData: String
    ) -> Unit)? = null,
    onDeleteStory: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current || isSystemInDarkTheme()
    val coroutineScope = rememberCoroutineScope()

    var selectedImageSource by rememberSaveable {
        mutableStateOf(initialMediaUris.joinToString(","))
    }
    var selectedMediaType by rememberSaveable {
        mutableStateOf(inferMediaType(context, initialMediaUris, initialMediaType))
    }

    val mediaUrisList = remember(selectedImageSource) {
        parseMediaUrisFromCsv(selectedImageSource)
    }

    var selectedAudience by rememberSaveable {
        mutableStateOf(
            if (userProfile.storyPrivacy == AudiencePrivacyOption.NO_ONE) AudiencePrivacyOption.PUBLIC
            else userProfile.storyPrivacy
        )
    }
    val excludedPeepIds = remember { mutableStateListOf<String>() }
    var showExcludePeepsSheet by remember { mutableStateOf(false) }
    var excludeSearchQuery by remember { mutableStateOf("") }
    var isTrimmingVideo by remember { mutableStateOf(false) }

    // Photo filter & Text wallpaper selection
    var selectedTextWallpaper by rememberSaveable { mutableStateOf("spectrum") }
    var selectedFilter by rememberSaveable {
        mutableStateOf(if (initialMediaUris.isEmpty()) "spectrum" else "Normal")
    }
    var showFilterBar by remember { mutableStateOf(false) }

    suspend fun handleSelectedVideoUri(rawVideoUri: Uri) {
        val durMs = getVideoDurationMillis(context, rawVideoUri)
        if (durMs > STORY_MAX_VIDEO_DURATION_MS) {
            Toast.makeText(
                context,
                "Your video is too long, it will be trimmed to first 60 seconds",
                Toast.LENGTH_LONG
            ).show()
            isTrimmingVideo = true
            val trimmedUri = trimVideoToFirst90Seconds(context, rawVideoUri, STORY_MAX_VIDEO_DURATION_MS)
            selectedImageSource = trimmedUri.toString()
            selectedMediaType = "video"
            selectedFilter = "Normal"
            showFilterBar = false
            isTrimmingVideo = false
        } else {
            selectedImageSource = rawVideoUri.toString()
            selectedMediaType = "video"
            selectedFilter = "Normal"
            showFilterBar = false
        }
    }

    LaunchedEffect(initialMediaUris, initialMediaType) {
        val nextCsv = initialMediaUris.joinToString(",")
        if (nextCsv.isNotBlank() || initialMediaType == "none") {
            val resolvedType = inferMediaType(context, initialMediaUris, initialMediaType)
            if (resolvedType == "video" && initialMediaUris.isNotEmpty()) {
                val parsedUri = Uri.parse(initialMediaUris.first())
                handleSelectedVideoUri(parsedUri)
            } else {
                selectedImageSource = nextCsv
                selectedMediaType = resolvedType
                if (initialMediaUris.isNotEmpty() && (selectedFilter == "spectrum" || selectedFilter.startsWith("wallpaper_"))) {
                    selectedFilter = "Normal"
                } else if (initialMediaUris.isEmpty() && selectedFilter == "Normal") {
                    selectedFilter = selectedTextWallpaper
                }
            }
        }
    }

    // Story Text State (up to 650 characters) + draggable position
    var storyText by rememberSaveable { mutableStateOf("") }
    var textXNorm by rememberSaveable { mutableFloatStateOf(0.5f) }
    var textYNorm by rememberSaveable { mutableFloatStateOf(0.5f) }
    var isAddingText by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Extracted frame for blurred video background while typing text
    var videoBlurFrameBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(mediaUrisList.firstOrNull(), selectedMediaType) {
        val firstMedia = mediaUrisList.firstOrNull()
        if (selectedMediaType == "video" && !firstMedia.isNullOrBlank()) {
            videoBlurFrameBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        val uri = if (firstMedia.startsWith("/")) {
                            Uri.fromFile(java.io.File(firstMedia))
                        } else {
                            Uri.parse(firstMedia)
                        }
                        retriever.setDataSource(context, uri)
                        retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?: retriever.getFrameAtTime(-1L)
                    } finally {
                        runCatching { retriever.release() }
                    }
                }.getOrNull()
            }
        } else {
            videoBlurFrameBitmap = null
        }
    }

    // Mentions & Draggable Items
    var draggableItems by remember { mutableStateOf(listOf<DragItem>()) }
    var showPeepPicker by remember { mutableStateOf(false) }

    // Drawing State
    var isDrawingMode by remember { mutableStateOf(false) }
    val drawPaths = remember { mutableStateListOf<DrawingPath>() }
    val normalizedStrokes = remember { mutableStateListOf<StoryNormalizedStroke>() }
    var currentPath by remember { mutableStateOf<Path?>(null) }
    var currentStrokePoints by remember { mutableStateOf<MutableList<Offset>?>(null) }
    var selectedDrawColor by remember { mutableStateOf(Color.White) }

    // Emoji Picker
    var showEmojiPicker by remember { mutableStateOf(false) }

    // Location Picker
    var showLocationPicker by remember { mutableStateOf(false) }
    var selectedLocation by rememberSaveable { mutableStateOf("") }

    // Music Selection (Photo + Video stories)
    var showMusicSheet by remember { mutableStateOf(false) }
    var selectedMusic by remember { mutableStateOf<StoryMusicSelection?>(null) }

    // Fullscreen Story Preview Overlay
    var showPreviewOverlay by remember { mutableStateOf(false) }

    // Canvas dimensions for normalizing touch points
    var canvasWidthPx by remember { mutableFloatStateOf(1080f) }
    var canvasHeightPx by remember { mutableFloatStateOf(1920f) }

    var hasSavedDraft by remember { mutableStateOf(StoryDraftManager.hasDraft(context)) }

    val restoreSavedDraft = remember(context, canvasWidthPx, canvasHeightPx) {
        {
            val draft = StoryDraftManager.loadDraft(context)
            if (draft != null) {
                selectedImageSource = draft.imageSource
                val loadedUris = parseMediaUrisFromCsv(draft.imageSource)
                selectedMediaType = inferMediaType(context, loadedUris, "")
                selectedFilter = draft.filter.ifBlank { if (loadedUris.isEmpty()) "spectrum" else "Normal" }
                if (loadedUris.isEmpty()) {
                    selectedTextWallpaper = StoryTextWallpapers.findById(selectedFilter).id
                }
                storyText = draft.text
                textXNorm = draft.textX
                textYNorm = draft.textY
                selectedLocation = draft.location
                if (draft.audience.isNotBlank()) {
                    runCatching { selectedAudience = AudiencePrivacyOption.valueOf(draft.audience) }
                }

                val reStrokes = StoryDrawingSerializer.deserialize(draft.drawingData)
                normalizedStrokes.clear()
                normalizedStrokes.addAll(reStrokes)
                drawPaths.clear()
                reStrokes.forEach { stroke ->
                    if (stroke.points.size >= 2) {
                        val path = Path().apply {
                            val first = stroke.points.first()
                            moveTo(first.x * canvasWidthPx, first.y * canvasHeightPx)
                            for (i in 1 until stroke.points.size) {
                                val pt = stroke.points[i]
                                lineTo(pt.x * canvasWidthPx, pt.y * canvasHeightPx)
                            }
                        }
                        drawPaths.add(DrawingPath(path, Color(stroke.colorArgb), stroke.strokeWidth))
                    }
                }

                val stickers = StoryStickersSerializer.deserialize(draft.stickersData)
                val mentions = StoryMentionsSerializer.deserialize(draft.mentionsData)
                val reItems = mutableListOf<DragItem>()
                stickers.forEach { s ->
                    reItems.add(
                        DragItem(
                            id = s.id,
                            text = s.text,
                            offset = Offset(s.xNorm * canvasWidthPx, s.yNorm * canvasHeightPx),
                            type = "EMOJI"
                        )
                    )
                }
                mentions.forEach { m ->
                    reItems.add(
                        DragItem(
                            id = m.peepId,
                            text = m.handle,
                            offset = Offset(m.xNorm * canvasWidthPx, m.yNorm * canvasHeightPx),
                            type = "MENTION"
                        )
                    )
                }
                draggableItems = reItems
                Toast.makeText(context, "Draft loaded! 💾", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(2)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            val firstMime = runCatching { context.contentResolver.getType(uris.first()) }.getOrNull().orEmpty().lowercase()
            if (firstMime.startsWith("video/")) {
                coroutineScope.launch {
                    handleSelectedVideoUri(uris.first())
                }
            } else {
                val photoUris = uris.take(2).map { it.toString() }
                selectedImageSource = photoUris.joinToString(",")
                selectedMediaType = "photo"
                selectedFilter = "Normal"
                showFilterBar = true
            }
        }
    }

    BackHandler {
        if (showExcludePeepsSheet || showPreviewOverlay || isAddingText || isDrawingMode || showPeepPicker || showEmojiPicker || showLocationPicker || showFilterBar || showMusicSheet) {
            showExcludePeepsSheet = false
            showPreviewOverlay = false
            isAddingText = false
            isDrawingMode = false
            showPeepPicker = false
            showEmojiPicker = false
            showLocationPicker = false
            showFilterBar = false
            showMusicSheet = false
        } else {
            onBack()
        }
    }

    val activeFilter = StoryPhotoFilters.getColorFilter(selectedFilter)
    val shouldBlurMediaForText = isAddingText && mediaUrisList.isNotEmpty()
    val density = LocalDensity.current
    var bottomSheetHeightPx by remember { mutableIntStateOf(0) }
    val bottomSheetHeightDp = if (bottomSheetHeightPx > 0) {
        with(density) { bottomSheetHeightPx.toDp() }
    } else {
        150.dp
    }
    val imeBottomDp = with(density) { WindowInsets.ime.getBottom(this).toDp() }
    val doneButtonBottomPadding = maxOf(bottomSheetHeightDp, imeBottomDp) + 16.dp
    val storyOverlayFontSize = if (storyText.length > 400) 18.sp else 22.sp
    val storyOverlayLineHeight = if (storyText.length > 400) 25.sp else 29.sp
    val displayTextScrollState = rememberScrollState()
    val editorTextScrollState = rememberScrollState()
    val previewTextScrollState = rememberScrollState()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onGloballyPositioned { coords ->
                if (coords.size.width > 0 && coords.size.height > 0) {
                    canvasWidthPx = coords.size.width.toFloat()
                    canvasHeightPx = coords.size.height.toFloat()
                }
            }
            .testTag("create_story_screen")
    ) {
        val screenHeightDp = maxHeight
        val maxTextOverlayHeight = screenHeightDp * 0.55f
        // 1. Background: Wallpaper/Spectrum OR 1 Photo (Fit) OR 2 Photos Auto Collage OR 1 Video (90s)
        StoryMediaBackgroundView(
            mediaUris = mediaUrisList,
            mediaType = selectedMediaType,
            photoFilter = activeFilter,
            wallpaperId = selectedTextWallpaper,
            videoControlsBottomPadding = 228.dp,
            allowControls = !isAddingText && !isDrawingMode,
            modifier = Modifier
                .fillMaxSize()
                .then(if (shouldBlurMediaForText) Modifier.blur(24.dp) else Modifier)
        )

        if (shouldBlurMediaForText && selectedMediaType == "video" && videoBlurFrameBitmap != null) {
            Image(
                bitmap = videoBlurFrameBitmap!!.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(26.dp)
            )
        }

        // 2. Persistent Drawing Canvas (only consumes touches when in drawing mode)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(if (shouldBlurMediaForText) Modifier.blur(18.dp) else Modifier)
                .then(
                    if (isDrawingMode) {
                        Modifier
                            .pointerInput(selectedDrawColor, canvasWidthPx, canvasHeightPx) {
                                detectTapGestures(
                                    onPress = { offset ->
                                        val path = Path().apply { moveTo(offset.x, offset.y) }
                                        currentPath = path
                                        drawPaths.add(DrawingPath(path, selectedDrawColor))
                                        val normPt = Offset(
                                            (offset.x / canvasWidthPx).coerceIn(0f, 1f),
                                            (offset.y / canvasHeightPx).coerceIn(0f, 1f)
                                        )
                                        val points = mutableListOf(normPt)
                                        currentStrokePoints = points
                                        normalizedStrokes.add(
                                            StoryNormalizedStroke(
                                                colorArgb = selectedDrawColor.toArgb(),
                                                strokeWidth = 6f,
                                                points = points
                                            )
                                        )
                                    }
                                )
                            }
                            .pointerInput(selectedDrawColor, canvasWidthPx, canvasHeightPx) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val path = Path().apply { moveTo(offset.x, offset.y) }
                                        currentPath = path
                                        drawPaths.add(DrawingPath(path, selectedDrawColor))
                                        val normPt = Offset(
                                            (offset.x / canvasWidthPx).coerceIn(0f, 1f),
                                            (offset.y / canvasHeightPx).coerceIn(0f, 1f)
                                        )
                                        val points = mutableListOf(normPt)
                                        currentStrokePoints = points
                                        normalizedStrokes.add(
                                            StoryNormalizedStroke(
                                                colorArgb = selectedDrawColor.toArgb(),
                                                strokeWidth = 6f,
                                                points = points
                                            )
                                        )
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val pos = change.position
                                        currentPath?.lineTo(pos.x, pos.y)
                                        val normPt = Offset(
                                            (pos.x / canvasWidthPx).coerceIn(0f, 1f),
                                            (pos.y / canvasHeightPx).coerceIn(0f, 1f)
                                        )
                                        currentStrokePoints?.add(normPt)
                                    },
                                    onDragEnd = {
                                        currentPath = null
                                        currentStrokePoints = null
                                    }
                                )
                            }
                    } else Modifier
                )
        ) {
            drawPaths.forEach { drawingPath ->
                drawPath(
                    path = drawingPath.path,
                    color = drawingPath.color,
                    style = Stroke(
                        width = drawingPath.strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }

        // 3. Draggable Mentions and Emojis
        draggableItems.forEachIndexed { index, item ->
            Box(
                modifier = Modifier
                    .offset { IntOffset(item.offset.x.roundToInt(), item.offset.y.roundToInt()) }
                    .pointerInput(item.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            draggableItems = draggableItems.toMutableList().also {
                                it[index] = it[index].copy(offset = it[index].offset + dragAmount)
                            }
                        }
                    }
                    .background(
                        if (item.type == "MENTION") DeepPurplePrimary.copy(alpha = 0.88f) else Color.Transparent,
                        RoundedCornerShape(12.dp)
                    )
                    .border(
                        width = if (item.type == "MENTION") 1.dp else 0.dp,
                        color = if (item.type == "MENTION") LightPurpleAccent else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("draggable_item_${item.id}")
            ) {
                Text(
                    text = item.text,
                    color = Color.White,
                    fontSize = if (item.type == "EMOJI") 42.sp else 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 4. Story Text Overlay (Draggable anywhere on canvas, tap to edit, no box/border, max 55% height + scroll)
        if (storyText.isNotEmpty() && !isAddingText) {
            Box(
                modifier = Modifier
                    .zIndex(10f)
                    .align(Alignment.Center)
                    .offset {
                        IntOffset(
                            ((textXNorm - 0.5f) * canvasWidthPx).roundToInt(),
                            ((textYNorm - 0.5f) * canvasHeightPx).roundToInt()
                        )
                    }
                    .padding(horizontal = 24.dp)
                    .heightIn(max = maxTextOverlayHeight)
                    .verticalScroll(displayTextScrollState)
                    .pointerInput(canvasWidthPx, canvasHeightPx) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val w = canvasWidthPx.coerceAtLeast(1f)
                            val h = canvasHeightPx.coerceAtLeast(1f)
                            textXNorm = (textXNorm + dragAmount.x / w).coerceIn(0.08f, 0.92f)
                            textYNorm = (textYNorm + dragAmount.y / h).coerceIn(0.10f, 0.84f)
                        }
                    }
                    .clickable { isAddingText = true }
                    .testTag("story_text_display_overlay")
            ) {
                Text(
                    text = storyText,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = storyOverlayFontSize,
                        lineHeight = storyOverlayLineHeight,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.72f),
                            offset = Offset(0f, 2f),
                            blurRadius = 10f
                        )
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // 5. Gradient Scrim behind top bar & bottom sheet (0.35f light, 0.25f dark)
        val topBottomScrimAlpha = if (isDark) 0.25f else 0.35f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(5f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = topBottomScrimAlpha),
                            Color.Transparent,
                            Color.Black.copy(alpha = topBottomScrimAlpha)
                        )
                    )
                )
        )

        // 6. Top Bar: X + "Live Spectrum Story" + Action (always on top at zIndex 100f)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(100f)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("create_story_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = if (mediaUrisList.isNotEmpty()) "Create Story" else "Live Spectrum Story",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .testTag("create_story_title")
                    )
                }

                if (isDrawingMode) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        TextButton(
                            onClick = {
                                if (drawPaths.isNotEmpty()) {
                                    drawPaths.removeAt(drawPaths.lastIndex)
                                }
                                if (normalizedStrokes.isNotEmpty()) {
                                    normalizedStrokes.removeAt(normalizedStrokes.lastIndex)
                                }
                            }
                        ) {
                            Icon(
                                Icons.Filled.Undo,
                                contentDescription = "Undo",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Undo", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (hasSavedDraft) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, DeepPurpleSecondary.copy(alpha = 0.45f))
                    ) {
                        TextButton(onClick = restoreSavedDraft) {
                            Text("Draft 💾", color = DeepPurpleSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (mediaUrisList.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, DeepPurpleSecondary.copy(alpha = 0.45f))
                    ) {
                        TextButton(
                            onClick = {
                                selectedImageSource = ""
                                selectedMediaType = "none"
                                selectedTextWallpaper = "spectrum"
                                selectedFilter = "spectrum"
                            },
                            modifier = Modifier.testTag("create_story_clear_media_button")
                        ) {
                            Text("Clear", color = DeepPurpleSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(44.dp))
                }
            }
        }

        // 7. Right Rail Icons (Add Text, Add Emoji, Location, Mention, Draw, Music, Filters)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(if (isAddingText) 6f else 15f)
                .statusBarsPadding()
                .padding(top = 66.dp, end = 10.dp, bottom = 128.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StoryRailItem(
                icon = Icons.Filled.TextFormat,
                label = "Add Text",
                onClick = { isAddingText = true }
            )
            StoryRailItem(
                icon = Icons.Filled.SentimentSatisfiedAlt,
                label = "Add Emoji",
                onClick = { showEmojiPicker = true }
            )
            StoryRailItem(
                icon = Icons.Filled.LocationOn,
                label = "Location",
                onClick = { showLocationPicker = true }
            )
            StoryRailItem(
                icon = Icons.Filled.AlternateEmail,
                label = "Mention",
                onClick = { showPeepPicker = true }
            )
            StoryRailItem(
                icon = Icons.Filled.Edit,
                label = "Draw",
                isActive = isDrawingMode,
                onClick = { isDrawingMode = !isDrawingMode }
            )
            StoryRailItem(
                icon = Icons.Filled.MusicNote,
                label = "Music",
                isActive = selectedMusic != null,
                modifier = Modifier.testTag("create_story_music_button"),
                onClick = { showMusicSheet = true }
            )
            if (mediaUrisList.isNotEmpty() && selectedMediaType == "photo") {
                StoryRailItem(
                    icon = Icons.Filled.AutoAwesome,
                    label = "Filters",
                    isActive = showFilterBar,
                    onClick = { showFilterBar = !showFilterBar }
                )
            }
        }

        // 8. Color Picker for drawing mode
        if (isDrawingMode) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(if (isAddingText) 6f else 15f)
                    .statusBarsPadding()
                    .padding(top = 74.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val colors = listOf(Color.White, Color(0xFFEF4444), Color(0xFFFBBF24), Color(0xFF10B981), Color(0xFF06B6D4), DeepPurpleSecondary, Color(0xFFEC4899))
                    colors.forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selectedDrawColor == color) 2.5.dp else 1.dp,
                                    color = if (selectedDrawColor == color) DeepPurpleSecondary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable { selectedDrawColor = color }
                        )
                    }
                }
            }
        }

        // 9. Floating Photo Filter Carousel OR Text Story Wallpaper Colors Picker
        val isFilterRowVisible = mediaUrisList.isNotEmpty() && selectedMediaType == "photo" && (showFilterBar || selectedFilter != "Normal")
        val isTextWallpaperRowVisible = mediaUrisList.isEmpty() && !isAddingText
        if (isFilterRowVisible) {
            StoryPhotoFilterRow(
                selectedFilterId = selectedFilter,
                onFilterSelected = { selectedFilter = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(if (isAddingText) 6f else 15f)
                    .navigationBarsPadding()
                    .padding(bottom = 162.dp)
            )
        } else if (isTextWallpaperRowVisible) {
            StoryTextWallpaperRow(
                selectedWallpaperId = selectedTextWallpaper,
                onWallpaperSelected = { wallpaperId ->
                    selectedTextWallpaper = wallpaperId
                    selectedFilter = wallpaperId
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(if (isAddingText) 6f else 15f)
                    .navigationBarsPadding()
                    .padding(bottom = 162.dp)
            )
        }

        val hasBottomCarousel = isFilterRowVisible || isTextWallpaperRowVisible

        // 10. Bottom left "Select from gallery" (hidden if user selected video)
        if (selectedMediaType != "video") {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .zIndex(if (isAddingText) 6f else 15f)
                    .navigationBarsPadding()
                    .padding(start = 14.dp, bottom = if (hasBottomCarousel) 268.dp else 186.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            if (onOpenMediaPicker != null) {
                                onOpenMediaPicker()
                            } else {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            }
                        }
                        .testTag("create_story_gallery_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = "Select from gallery",
                            tint = DeepPurpleSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Select from gallery",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Selected Music Sticker (Cover + Title - Artist, tap to change or remove)
        val activeMusic = selectedMusic
        if (activeMusic != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .zIndex(if (isAddingText) 6f else 15f)
                    .statusBarsPadding()
                    .padding(start = 14.dp, top = 66.dp, end = 82.dp)
                    .clickable { showMusicSheet = true }
                    .testTag("create_story_music_sticker")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    AsyncImage(
                        model = activeMusic.artworkUrl,
                        contentDescription = activeMusic.trackName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${activeMusic.trackName} - ${activeMusic.artistName}",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove music",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { selectedMusic = null }
                            .testTag("create_story_remove_music_button")
                    )
                }
            }
        }

        // 11. Location Badge under canvas
        if (selectedLocation.isNotEmpty()) {
            Surface(
                color = DeepPurpleSecondary.copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, LightPurpleAccent),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .zIndex(if (isAddingText) 6f else 15f)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = if (hasBottomCarousel) 268.dp else 160.dp)
                    .testTag("create_story_location_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = selectedLocation,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove location",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { selectedLocation = "" }
                    )
                }
            }
        }

        // 12. Bottom Privacy & Posting Panel ("Who can see your story?") - always above text overlay
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(50f)
                .onSizeChanged { bottomSheetHeightPx = it.height }
                .testTag("create_story_bottom_sheet")
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Who can see your story?",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Privacy Selector Pill Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrivacyPill(
                        icon = Icons.Filled.Public,
                        label = "Public",
                        isSelected = selectedAudience == AudiencePrivacyOption.PUBLIC,
                        onClick = { selectedAudience = AudiencePrivacyOption.PUBLIC }
                    )
                    PrivacyPill(
                        icon = Icons.Filled.People,
                        label = "Peeps",
                        isSelected = selectedAudience == AudiencePrivacyOption.PEEPS,
                        onClick = { selectedAudience = AudiencePrivacyOption.PEEPS }
                    )
                    PrivacyPill(
                        icon = Icons.Filled.VisibilityOff,
                        label = if (selectedAudience == AudiencePrivacyOption.PEEPS_EXCLUDING && excludedPeepIds.isNotEmpty()) {
                            "Peeps but excluding (${excludedPeepIds.size})"
                        } else {
                            "Peeps but excluding"
                        },
                        isSelected = selectedAudience == AudiencePrivacyOption.PEEPS_EXCLUDING,
                        onClick = {
                            selectedAudience = AudiencePrivacyOption.PEEPS_EXCLUDING
                            showExcludePeepsSheet = true
                        }
                    )
                    PrivacyPill(
                        icon = Icons.Filled.Chat,
                        label = "Conversational",
                        isSelected = selectedAudience == AudiencePrivacyOption.CONVERSATIONAL_PEEPS,
                        onClick = { selectedAudience = AudiencePrivacyOption.CONVERSATIONAL_PEEPS }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Buttons Row: Draft | Preview | POST STORY
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallBottomButton(icon = Icons.Filled.Save, label = "Draft") {
                        val drawingData = StoryDrawingSerializer.serialize(normalizedStrokes)
                        val stickersData = StoryStickersSerializer.serialize(
                            draggableItems.filter { it.type == "EMOJI" }.map {
                                StoryPlacedSticker(
                                    id = it.id,
                                    text = it.text,
                                    xNorm = (it.offset.x / canvasWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f),
                                    yNorm = (it.offset.y / canvasHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                )
                            }
                        )
                        val mentionsData = StoryMentionsSerializer.serialize(
                            draggableItems.filter { it.type == "MENTION" }.map {
                                StoryPlacedMention(
                                    peepId = it.id,
                                    handle = it.text,
                                    xNorm = (it.offset.x / canvasWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f),
                                    yNorm = (it.offset.y / canvasHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                )
                            }
                        )
                        StoryDraftManager.saveDraft(
                            context = context,
                            imageSource = selectedImageSource,
                            filter = if (mediaUrisList.isEmpty()) selectedTextWallpaper else selectedFilter,
                            text = storyText,
                            textX = textXNorm,
                            textY = textYNorm,
                            location = selectedLocation,
                            drawingData = drawingData,
                            stickersData = stickersData,
                            mentionsData = mentionsData,
                            audience = selectedAudience.name
                        )
                        hasSavedDraft = true
                        Toast.makeText(context, "Story saved as draft! 💾", Toast.LENGTH_SHORT).show()
                    }
                    SmallBottomButton(
                        icon = Icons.Filled.Visibility,
                        label = "Preview",
                        modifier = Modifier.testTag("create_story_preview_button")
                    ) {
                        showPreviewOverlay = true
                    }

                    Button(
                        onClick = {
                            val mentionedPeepIds = draggableItems.filter { it.type == "MENTION" }.map { it.id }
                            val drawingData = StoryDrawingSerializer.serialize(normalizedStrokes)
                            val rawStickersData = StoryStickersSerializer.serialize(
                                draggableItems.filter { it.type == "EMOJI" }.map {
                                    StoryPlacedSticker(
                                        id = it.id,
                                        text = it.text,
                                        xNorm = (it.offset.x / canvasWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f),
                                        yNorm = (it.offset.y / canvasHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                    )
                                }
                            )
                            val stickersData = StoryTextPositionCodec.encode(rawStickersData, textXNorm, textYNorm)
                            val mentionsData = StoryMentionsSerializer.serialize(
                                draggableItems.filter { it.type == "MENTION" }.map {
                                    StoryPlacedMention(
                                        peepId = it.id,
                                        handle = it.text,
                                        xNorm = (it.offset.x / canvasWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f),
                                        yNorm = (it.offset.y / canvasHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                    )
                                }
                            )

                            val effectiveFilterName = if (mediaUrisList.isEmpty()) selectedTextWallpaper else selectedFilter
                            val wallpaperColorHex = if (mediaUrisList.isEmpty()) {
                                StoryTextWallpapers.resolveColorHex(selectedTextWallpaper)
                            } else {
                                ""
                            }
                            StoryPublishExtras.set(
                                excludedPeepIds = if (selectedAudience == AudiencePrivacyOption.PEEPS_EXCLUDING) {
                                    excludedPeepIds.toList()
                                } else {
                                    emptyList()
                                },
                                wallpaperColorHex = wallpaperColorHex,
                                textXNorm = textXNorm,
                                textYNorm = textYNorm,
                                musicSelection = selectedMusic
                            )
                            if (onPublishStoryFull != null) {
                                onPublishStoryFull(
                                    storyText,
                                    selectedLocation,
                                    selectedImageSource,
                                    selectedAudience,
                                    mentionedPeepIds,
                                    effectiveFilterName,
                                    drawingData,
                                    stickersData,
                                    mentionsData
                                )
                            } else {
                                onPublishStory(
                                    storyText,
                                    selectedLocation,
                                    selectedImageSource,
                                    selectedAudience,
                                    mentionedPeepIds
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1.5f)
                            .height(42.dp)
                            .testTag("create_story_post_button"),
                        shape = RoundedCornerShape(21.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepPurpleSecondary,
                            contentColor = Color.White
                        )
                    ) {
                        Text("POST STORY", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Color.White)
                    }
                }
            }
        }

        // Overlay: Fullscreen Story Preview (shows exact photo / collage / video + Text / Emoji / Location / Mention / Draw)
        if (showPreviewOverlay) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(120f)
                    .background(MaterialTheme.colorScheme.background)
                    .testTag("story_fullscreen_preview_overlay")
            ) {
                StoryMediaBackgroundView(
                    mediaUris = mediaUrisList,
                    mediaType = selectedMediaType,
                    photoFilter = activeFilter,
                    wallpaperId = selectedTextWallpaper,
                    videoControlsBottomPadding = 32.dp,
                    modifier = Modifier.fillMaxSize()
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawPaths.forEach { drawingPath ->
                        drawPath(
                            path = drawingPath.path,
                            color = drawingPath.color,
                            style = Stroke(
                                width = drawingPath.strokeWidth,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                draggableItems.forEach { item ->
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(item.offset.x.roundToInt(), item.offset.y.roundToInt()) }
                            .background(
                                if (item.type == "MENTION") DeepPurplePrimary.copy(alpha = 0.88f) else Color.Transparent,
                                RoundedCornerShape(12.dp)
                            )
                            .border(
                                width = if (item.type == "MENTION") 1.dp else 0.dp,
                                color = if (item.type == "MENTION") LightPurpleAccent else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = item.text,
                            color = Color.White,
                            fontSize = if (item.type == "EMOJI") 42.sp else 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (storyText.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset {
                                IntOffset(
                                    ((textXNorm - 0.5f) * canvasWidthPx).roundToInt(),
                                    ((textYNorm - 0.5f) * canvasHeightPx).roundToInt()
                                )
                            }
                            .padding(horizontal = 24.dp)
                            .heightIn(max = maxTextOverlayHeight)
                            .verticalScroll(previewTextScrollState)
                            .pointerInput(canvasWidthPx, canvasHeightPx) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val w = canvasWidthPx.coerceAtLeast(1f)
                                    val h = canvasHeightPx.coerceAtLeast(1f)
                                    textXNorm = (textXNorm + dragAmount.x / w).coerceIn(0.08f, 0.92f)
                                    textYNorm = (textYNorm + dragAmount.y / h).coerceIn(0.10f, 0.84f)
                                }
                            }
                            .testTag("story_preview_text_overlay")
                    ) {
                        Text(
                            text = storyText,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = storyOverlayFontSize,
                                lineHeight = storyOverlayLineHeight,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.72f),
                                    offset = Offset(0f, 2f),
                                    blurRadius = 10f
                                )
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (selectedLocation.isNotEmpty()) {
                    Surface(
                        color = DeepPurpleSecondary.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .navigationBarsPadding()
                            .padding(start = 16.dp, bottom = 28.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(selectedLocation, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = "Story Preview",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        IconButton(
                            onClick = { showPreviewOverlay = false },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("story_preview_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close preview",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Overlay: Text Input (650-char limit, max 55% height + scroll + auto-scroll, zIndex 10f)
        if (isAddingText) {
            val safeTopForEditor = 72.dp
            val safeBottomForEditor = (doneButtonBottomPadding + 64.dp)
                .coerceAtMost((screenHeightDp - safeTopForEditor - 80.dp).coerceAtLeast(0.dp))

            LaunchedEffect(storyText, editorTextScrollState.maxValue) {
                editorTextScrollState.animateScrollTo(editorTextScrollState.maxValue)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(10f)
                    .background(Color.Black.copy(alpha = if (mediaUrisList.isNotEmpty()) 0.28f else 0.18f))
                    .pointerInput(Unit) {
                        detectTapGestures { isAddingText = false }
                    }
                    .testTag("story_text_editor_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(
                            top = safeTopForEditor,
                            bottom = safeBottomForEditor,
                            start = 24.dp,
                            end = 24.dp
                        )
                        .pointerInput(Unit) {
                            detectTapGestures { }
                        }
                ) {
                    Text(
                        text = "${storyText.length}/650",
                        color = if (storyText.length >= 620) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("story_text_char_counter")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = maxTextOverlayHeight)
                            .verticalScroll(editorTextScrollState)
                            .testTag("story_text_input_scroll_container"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (storyText.isEmpty()) {
                            Text(
                                text = "Type your story...",
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                        BasicTextField(
                            value = storyText,
                            onValueChange = { if (it.length <= 650) storyText = it },
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = storyOverlayFontSize,
                                lineHeight = storyOverlayLineHeight,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    offset = Offset(0f, 2f),
                                    blurRadius = 10f
                                )
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("story_text_input"),
                            cursorBrush = SolidColor(LightPurpleAccent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                        )
                    }

                    LaunchedEffect(Unit) {
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    }
                }
            }

            // Floating Done Button ALWAYS visible above bottom sheet / keyboard at highest elevation (zIndex 100f)
            Button(
                onClick = { isAddingText = false },
                modifier = Modifier
                    .zIndex(100f)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = doneButtonBottomPadding)
                    .defaultMinSize(minWidth = 96.dp, minHeight = 48.dp)
                    .testTag("story_text_done_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepPurpleSecondary,
                    contentColor = Color.White
                )
            ) {
                Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        // Overlay: Peep Picker (Mentions)
        if (showPeepPicker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(120f)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f))
                    .padding(top = 100.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Mention Peep",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(onClick = { showPeepPicker = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        LazyColumn {
                            items(allPeeps) { peep ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            draggableItems = draggableItems + DragItem(
                                                id = peep.id,
                                                text = peep.handle,
                                                offset = Offset(canvasWidthPx * 0.3f, canvasHeightPx * 0.4f),
                                                type = "MENTION"
                                            )
                                            showPeepPicker = false
                                        }
                                        .padding(vertical = 10.dp)
                                ) {
                                    MegaAvatar(avatarResName = peep.avatarResName, name = peep.name, size = 40.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(peep.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Text(peep.handle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Overlay: Emoji Picker
        if (showEmojiPicker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(120f)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Add Live Emoji", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            IconButton(onClick = { showEmojiPicker = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(4),
                            contentPadding = PaddingValues(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(LIVE_STORY_EMOJIS.size) { index ->
                                val (emoji, _) = LIVE_STORY_EMOJIS[index]
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable {
                                            draggableItems = draggableItems + DragItem(
                                                id = "emoji_${System.currentTimeMillis()}_$index",
                                                text = emoji,
                                                offset = Offset(canvasWidthPx * 0.4f, canvasHeightPx * 0.35f),
                                                type = "EMOJI"
                                            )
                                            showEmojiPicker = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(emoji, fontSize = 30.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Overlay: Location Picker
        if (showLocationPicker) {
            val country = userProfile.country.ifBlank { "Botswana" }
            val locations = when (country.lowercase()) {
                "botswana" -> listOf("Gaborone", "Francistown", "Maun", "Serowe", "Kasane", "Palapye", "Lobatse", "Selebi-Phikwe", "Jwaneng", "Molepolole", "Kanye", "Mochudi", "Orapa", "Ghanzi")
                else -> listOf("Downtown", "City Center", "Central Park", "Metro Area", "Airport", "Main Street")
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(120f)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxHeight(0.6f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Locations in $country 🇧🇼", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            IconButton(onClick = { showLocationPicker = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        LazyColumn {
                            items(locations) { loc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedLocation = "$loc, $country 🇧🇼"
                                            showLocationPicker = false
                                        }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = DeepPurpleSecondary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(loc, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }
        // Overlay: Peeps But Excluding Picker with Search
        if (showExcludePeepsSheet) {
            val filteredExcludePeeps = remember(allPeeps, excludeSearchQuery) {
                val q = excludeSearchQuery.trim().lowercase()
                if (q.isBlank()) allPeeps
                else allPeeps.filter {
                    it.name.lowercase().contains(q) || it.handle.lowercase().contains(q)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(120f)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f))
                    .padding(top = 88.dp)
                    .clickable { showExcludePeepsSheet = false }
                    .testTag("story_exclude_peeps_overlay")
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "Peeps but excluding",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Hide your story from selected peeps",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { showExcludePeepsSheet = false },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DeepPurpleSecondary,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Done (${excludedPeepIds.size})", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Search peeps",
                                    tint = DeepPurpleSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (excludeSearchQuery.isEmpty()) {
                                        Text(
                                            text = "Search peeps to exclude...",
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = excludeSearchQuery,
                                        onValueChange = { excludeSearchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(DeepPurpleSecondary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("story_exclude_peeps_search_input")
                                    )
                                }
                                if (excludeSearchQuery.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { excludeSearchQuery = "" }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (filteredExcludePeeps.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                Text(
                                    text = "No matching peeps found",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(filteredExcludePeeps, key = { it.id }) { peep ->
                                    val isExcluded = peep.id in excludedPeepIds
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (isExcluded) excludedPeepIds.remove(peep.id)
                                                else excludedPeepIds.add(peep.id)
                                            }
                                            .padding(vertical = 8.dp)
                                    ) {
                                        MegaAvatar(avatarResName = peep.avatarResName, name = peep.name, size = 40.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(peep.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                            if (peep.handle.isNotBlank()) {
                                                Text(peep.handle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Checkbox(
                                            checked = isExcluded,
                                            onCheckedChange = { checked ->
                                                if (checked && !isExcluded) excludedPeepIds.add(peep.id)
                                                else if (!checked) excludedPeepIds.remove(peep.id)
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = DeepPurpleSecondary,
                                                checkmarkColor = Color.White
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isTrimmingVideo) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(120f)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.padding(horizontal = 32.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        CircularProgressIndicator(
                            color = DeepPurpleSecondary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Trimming video to first 60s...",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        if (showMusicSheet) {
            StoryMusicBottomSheet(
                isVideoStory = selectedMediaType == "video",
                initialSelection = selectedMusic,
                onDismiss = { showMusicSheet = false },
                onDone = { music ->
                    selectedMusic = music
                    showMusicSheet = false
                },
                onRemoveMusic = {
                    selectedMusic = null
                    showMusicSheet = false
                }
            )
        }
    }
}

@Composable
private fun StoryMediaBackgroundView(
    mediaUris: List<String>,
    mediaType: String,
    photoFilter: ColorFilter?,
    wallpaperId: String = "spectrum",
    videoControlsBottomPadding: Dp,
    allowControls: Boolean = true,
    modifier: Modifier = Modifier
) {
    when {
        mediaUris.isEmpty() -> {
            StoryWallpaperBackground(wallpaperId = wallpaperId, modifier = modifier)
        }
        mediaType == "video" -> {
            VideoPlayer(
                videoUrl = mediaUris.first(),
                autoPlay = true,
                isLooping = true,
                isMutedDefault = false,
                allowControls = allowControls,
                cornerRadius = 0.dp,
                controlsBottomPadding = videoControlsBottomPadding,
                modifier = modifier
            )
        }
        mediaUris.size >= 2 -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.background)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = mediaUris[0],
                        contentDescription = "Story collage top photo",
                        contentScale = ContentScale.Crop,
                        colorFilter = photoFilter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    HorizontalDivider(thickness = 2.dp, color = Color.White)
                    AsyncImage(
                        model = mediaUris[1],
                        contentDescription = "Story collage bottom photo",
                        contentScale = ContentScale.Crop,
                        colorFilter = photoFilter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
                Surface(
                    color = DeepPurpleSecondary.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .testTag("story_auto_collage_badge")
                ) {
                    Text(
                        text = "2 photos collage auto",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
        else -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = mediaUris.first(),
                    contentDescription = "Story background",
                    contentScale = ContentScale.Fit,
                    colorFilter = photoFilter,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun StoryRailItem(
    icon: ImageVector,
    label: String,
    isActive: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .width(56.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(
                    if (isActive) DeepPurpleSecondary else MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                    CircleShape
                )
                .border(
                    width = 1.dp,
                    color = if (isActive) LightPurpleAccent else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Surface(
            color = if (isActive) DeepPurpleSecondary.copy(alpha = 0.92f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = label,
                color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface,
                fontSize = 8.5.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun SmallBottomButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(19.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 10.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PrivacyPill(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (isSelected) DeepPurpleSecondary else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.height(30.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
