package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AudiencePrivacyOption
import com.example.data.PeepEntity
import com.example.data.UserProfileState
import com.example.ui.components.*
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.LightPurpleAccent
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

@Composable
fun CreateStoryScreen(
    userProfile: UserProfileState = UserProfileState(),
    allPeeps: List<PeepEntity> = emptyList(),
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
    // When no gallery photo is chosen, starts blank ("") so glowing live spectrum is displayed
    var selectedImageSource by rememberSaveable { mutableStateOf("") }
    var selectedAudience by rememberSaveable {
        mutableStateOf(
            if (userProfile.storyPrivacy == AudiencePrivacyOption.NO_ONE) AudiencePrivacyOption.PUBLIC
            else userProfile.storyPrivacy
        )
    }

    // Photo filter selection
    var selectedFilter by rememberSaveable { mutableStateOf("Normal") }
    var showFilterBar by remember { mutableStateOf(false) }

    // Story Text State (up to 150 characters)
    var storyText by rememberSaveable { mutableStateOf("") }
    var isAddingText by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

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

    // Canvas dimensions for normalizing touch points
    var canvasWidthPx by remember { mutableFloatStateOf(1080f) }
    var canvasHeightPx by remember { mutableFloatStateOf(1920f) }

    // Context and Draft state
    val context = androidx.compose.ui.platform.LocalContext.current
    var hasSavedDraft by remember { mutableStateOf(StoryDraftManager.hasDraft(context)) }

    val restoreSavedDraft = remember(context, canvasWidthPx, canvasHeightPx) {
        {
            val draft = StoryDraftManager.loadDraft(context)
            if (draft != null) {
                selectedImageSource = draft.imageSource
                selectedFilter = draft.filter
                storyText = draft.text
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
                android.widget.Toast.makeText(context, "Draft loaded! 💾", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageSource = uri.toString()
            showFilterBar = true
        }
    }

    BackHandler {
        if (isAddingText || isDrawingMode || showPeepPicker || showEmojiPicker || showLocationPicker || showFilterBar) {
            isAddingText = false
            isDrawingMode = false
            showPeepPicker = false
            showEmojiPicker = false
            showLocationPicker = false
            showFilterBar = false
        } else {
            onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (coords.size.width > 0 && coords.size.height > 0) {
                    canvasWidthPx = coords.size.width.toFloat()
                    canvasHeightPx = coords.size.height.toFloat()
                }
            }
            .testTag("create_story_screen")
    ) {
        // 1. Background: Glowing live spectrum colors if no gallery photo selected; else filtered image
        if (selectedImageSource.isBlank()) {
            GlowingLiveSpectrumCanvas(modifier = Modifier.fillMaxSize())
        } else {
            AsyncImage(
                model = selectedImageSource,
                contentDescription = "Story background",
                contentScale = ContentScale.Crop,
                colorFilter = StoryPhotoFilters.getColorFilter(selectedFilter),
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Persistent Drawing Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isDrawingMode, selectedDrawColor, canvasWidthPx, canvasHeightPx) {
                    if (!isDrawingMode) return@pointerInput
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
                .pointerInput(isDrawingMode, selectedDrawColor, canvasWidthPx, canvasHeightPx) {
                    if (!isDrawingMode) return@pointerInput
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
                        if (item.type == "MENTION") DeepPurplePrimary.copy(alpha = 0.85f) else Color.Transparent,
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

        // 4. Story Text Overlay (Live typing banner)
        if (storyText.isNotEmpty() && !isAddingText) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .clickable { isAddingText = true }
                    .testTag("story_text_display_overlay")
            ) {
                Text(
                    text = storyText,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        // 5. Scrim Gradient for top and bottom bars legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.50f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.70f)
                        )
                    )
                )
        )

        // 6. Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(38.dp).testTag("create_story_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Text(
                    text = if (selectedImageSource.isBlank()) "Live Spectrum Story" else "Create Story",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("create_story_title")
                )

                if (isDrawingMode) {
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Undo, contentDescription = "Undo", tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Undo", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (hasSavedDraft) {
                    TextButton(onClick = restoreSavedDraft) {
                        Text("Draft 💾", color = LightPurpleAccent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                } else if (selectedImageSource.isNotBlank()) {
                    TextButton(
                        onClick = {
                            selectedImageSource = ""
                            selectedFilter = "Normal"
                        }
                    ) {
                        Text("Spectrum", color = LightPurpleAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }
        }

        // 7. Right Rail Icons (Reduced snug size)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 70.dp, end = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
            if (selectedImageSource.isNotBlank()) {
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
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 80.dp)
                    .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val colors = listOf(Color.White, Color(0xFFEF4444), Color(0xFFFBBF24), Color(0xFF10B981), Color(0xFF06B6D4), DeepPurplePrimary, Color(0xFFEC4899))
                colors.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selectedDrawColor == color) 2.5.dp else 0.dp,
                                color = Color.White,
                                shape = CircleShape
                            )
                            .clickable { selectedDrawColor = color }
                    )
                }
            }
        }

        // 9. Floating Photo Filter Carousel (Positioned directly on top of "Who can see your story?")
        val isFilterRowVisible = selectedImageSource.isNotBlank() && (showFilterBar || selectedFilter != "Normal")
        if (isFilterRowVisible) {
            StoryPhotoFilterRow(
                selectedFilterId = selectedFilter,
                onFilterSelected = { selectedFilter = it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 155.dp)
            )
        }

        // 10. "Select from gallery" / "Change photo" and "Spectrum" action button row (Positioned directly on top of Filter row)
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = if (isFilterRowVisible) 265.dp else 180.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier
                    .clickable {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("create_story_gallery_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = "Select from gallery",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (selectedImageSource.isBlank()) "Select from gallery" else "Change photo",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (selectedImageSource.isNotBlank()) {
                Surface(
                    color = DeepPurplePrimary.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .clickable {
                            selectedImageSource = ""
                            selectedFilter = "Normal"
                        }
                        .testTag("create_story_use_spectrum_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text("✨ Live Spectrum", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 11. Location Badge under canvas
        if (selectedLocation.isNotEmpty()) {
            Surface(
                color = DeepPurplePrimary.copy(alpha = 0.90f),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, LightPurpleAccent),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = if (isFilterRowVisible) 245.dp else 160.dp)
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
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { selectedLocation = "" }
                    )
                }
            }
        }

        // 12. Bottom Privacy & Posting Panel
        Surface(
            color = Color.Black.copy(alpha = 0.88f),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Who can see your story?",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Privacy Selector Pill Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        icon = Icons.Filled.Chat,
                        label = "Conversational",
                        isSelected = selectedAudience == AudiencePrivacyOption.CONVERSATIONAL_PEEPS,
                        onClick = { selectedAudience = AudiencePrivacyOption.CONVERSATIONAL_PEEPS }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Buttons Row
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
                            filter = selectedFilter,
                            text = storyText,
                            location = selectedLocation,
                            drawingData = drawingData,
                            stickersData = stickersData,
                            mentionsData = mentionsData,
                            audience = selectedAudience.name
                        )
                        hasSavedDraft = true
                        android.widget.Toast.makeText(context, "Story saved as draft! 💾", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    SmallBottomButton(icon = Icons.Filled.Visibility, label = "Preview") {
                        android.widget.Toast.makeText(context, "Story preview ready ✨", android.widget.Toast.LENGTH_SHORT).show()
                    }

                    Button(
                        onClick = {
                            val mentionedPeepIds = draggableItems.filter { it.type == "MENTION" }.map { it.id }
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

                            if (onPublishStoryFull != null) {
                                onPublishStoryFull(
                                    storyText,
                                    selectedLocation,
                                    selectedImageSource,
                                    selectedAudience,
                                    mentionedPeepIds,
                                    selectedFilter,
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
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                    ) {
                        Text("POST STORY", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                }
            }
        }

        // Overlay: Text Input (Strict 150-char limit)
        if (isAddingText) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .clickable { isAddingText = false },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = "${storyText.length}/150",
                        color = if (storyText.length >= 140) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.End)
                    )
                    BasicTextField(
                        value = storyText,
                        onValueChange = { if (it.length <= 150) storyText = it },
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(Color.White),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                    )

                    LaunchedEffect(Unit) {
                        focusRequester.requestFocus()
                        keyboardController?.show()
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { isAddingText = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Overlay: Peep Picker (Mentions)
        if (showPeepPicker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(top = 100.dp)
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Mention Peep", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                            IconButton(onClick = { showPeepPicker = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Black)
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
                                        Text(peep.name, fontWeight = FontWeight.Bold, color = Color.Black)
                                        Text(peep.handle, fontSize = 12.sp, color = Color.Gray)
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
                    .background(Color.Black.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Add Live Emoji", fontWeight = FontWeight.Bold, color = Color.Black)
                            IconButton(onClick = { showEmojiPicker = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Black)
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

        // Overlay: Location Picker (Customized to Botswana places)
        if (showLocationPicker) {
            val country = userProfile.country.ifBlank { "Botswana" }
            val locations = when (country.lowercase()) {
                "botswana" -> listOf("Gaborone", "Francistown", "Maun", "Serowe", "Kasane", "Palapye", "Lobatse", "Selebi-Phikwe", "Jwaneng", "Molepolole", "Kanye", "Mochudi", "Orapa", "Ghanzi")
                else -> listOf("Downtown", "City Center", "Central Park", "Metro Area", "Airport", "Main Street")
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.padding(24.dp).fillMaxHeight(0.6f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Locations in $country 🇧🇼", fontWeight = FontWeight.Bold, color = Color.Black)
                            IconButton(onClick = { showLocationPicker = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Black)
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
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = DeepPurplePrimary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(loc, color = Color.Black, fontWeight = FontWeight.Medium)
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
private fun StoryRailItem(
    icon: ImageVector,
    label: String,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .width(52.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(
                    if (isActive) DeepPurplePrimary else Color.Black.copy(alpha = 0.40f),
                    CircleShape
                )
                .border(
                    width = if (isActive) 1.5.dp else 0.dp,
                    color = LightPurpleAccent,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = if (isActive) LightPurpleAccent else Color.White,
            fontSize = 9.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SmallBottomButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.height(38.dp),
        shape = RoundedCornerShape(19.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 10.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, fontSize = 11.sp)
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
        color = if (isSelected) DeepPurplePrimary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.1f),
        shape = RoundedCornerShape(16.dp),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, DeepPurplePrimary) else null,
        modifier = Modifier.height(28.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) LightPurpleAccent else Color.White,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = if (isSelected) LightPurpleAccent else Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
