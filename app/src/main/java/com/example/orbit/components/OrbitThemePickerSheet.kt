package com.example.orbit.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orbit.OrbitThemeCatalog
import com.example.orbit.OrbitThemeSpec
import kotlinx.coroutines.launch

/**
 * Exact halfway Host Theme Picker bottom sheet (54% default, drag up expands 82%, drag down closes).
 * Always deep purple glass `rgba(36,16,63,.96)` for readability even on light themes.
 * Top 46% Orbit behind remains live & visible (non-blocking tap outside closes sheet only).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OrbitThemePickerSheet(
    selectedThemeId: String,
    isDataSaverEnabled: Boolean,
    showHostControlsButton: Boolean,
    onSelectTheme: (OrbitThemeSpec) -> Unit,
    onDismiss: () -> Unit,
    onDone: () -> Unit,
    onOpenHostControls: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()

    val selectedTheme = remember(selectedThemeId) { OrbitThemeCatalog.getTheme(selectedThemeId) }
    var searchQuery by remember { mutableStateOf("") }
    var targetFraction by remember { mutableFloatStateOf(0.54f) }
    val sheetFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "theme_sheet_fraction"
    )
    val accentColor by animateColorAsState(selectedTheme.primary, tween(350), label = "picker_accent")
    val glowColor by animateColorAsState(selectedTheme.glowColor, tween(350), label = "picker_glow")

    val filteredThemes = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) OrbitThemeCatalog.allThemes
        else OrbitThemeCatalog.allThemes.filter {
            it.name.lowercase().contains(q) || it.id.lowercase().contains(q)
        }
    }

    LaunchedEffect(Unit) {
        val idx = OrbitThemeCatalog.allThemes.indexOfFirst { it.id == selectedThemeId }
        if (idx >= 8) {
            gridState.scrollToItem((idx - 4).coerceAtLeast(0))
        }
    }

    BackHandler(onBack = onDismiss)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val totalHeight = maxHeight

        // Non-blocking translucent top scrim — tapping closes sheet ONLY, does not leave Orbit
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight * (1f - sheetFraction).coerceIn(0.18f, 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = "Close theme picker",
                    onClick = onDismiss
                )
        )

        // Sheet Surface (54% default, expandable to 82%)
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Color(0xF524103F),
            border = BorderStroke(1.dp, glowColor.copy(alpha = 0.45f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(totalHeight * sheetFraction)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Drag handle + header (draggable up to 82%, down to 54%, down again closes)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var accumulatedDrag = 0f
                            detectVerticalDragGestures(
                                onDragStart = { accumulatedDrag = 0f },
                                onVerticalDrag = { _, dragAmount -> accumulatedDrag += dragAmount },
                                onDragEnd = {
                                    when {
                                        accumulatedDrag < -75f -> targetFraction = 0.82f
                                        accumulatedDrag > 120f && targetFraction > 0.65f -> targetFraction = 0.54f
                                        accumulatedDrag > 85f -> onDismiss()
                                    }
                                }
                            )
                        }
                        .padding(top = 10.dp, bottom = 8.dp, start = 20.dp, end = 20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFA78BFA).copy(alpha = 0.55f))
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Orbit Theme",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 21.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, glowColor),
                                    modifier = Modifier.clickable {
                                        Toast.makeText(context, "Everyone sees theme change live", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(glowColor))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("LIVE", color = glowColor, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Everyone sees change live",
                                color = Color(0xFFC4B5FD),
                                fontSize = 13.sp
                            )
                        }

                        // X circle top-right 36dp visual inside 44+ touch area
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(44.dp)
                                .orbitPressScaleClickable(pressedScale = 0.94f, onClickLabel = "Close") {
                                    onDismiss()
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Search bar + "50 themes" chip
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF17082E),
                    border = BorderStroke(1.dp, Color(0xFFA78BFA).copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(48.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text("Search themes...", color = Color(0xFFA78BFA).copy(alpha = 0.7f), fontSize = 14.sp)
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                                cursorBrush = SolidColor(accentColor),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clickable(onClickLabel = "Clear search") { searchQuery = "" }
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = Color(0xFFC4B5FD), modifier = Modifier.size(16.dp))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF6D28D9),
                            modifier = Modifier
                                .orbitPressScaleClickable(onClickLabel = "Show all 50 themes") {
                                    searchQuery = ""
                                    focusManager.clearFocus()
                                    scope.launch { gridState.animateScrollToItem(0) }
                                }
                        ) {
                            Text(
                                text = "50 themes",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 4-column planet grid (scrolls inside sheet ONLY)
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (filteredThemes.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize().padding(24.dp)
                        ) {
                            Text("No themes found", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = accentColor,
                                modifier = Modifier.orbitPressScaleClickable { searchQuery = "" }
                            ) {
                                Text("Clear search", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            state = gridState,
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredThemes, key = { it.id }) { item ->
                                val isSelected = item.id == selectedThemeId
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .combinedClickable(
                                            onClick = { onSelectTheme(item) },
                                            onLongClick = {
                                                Toast.makeText(context, item.name, Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        .padding(vertical = 4.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .then(
                                                if (isSelected) Modifier.border(2.5.dp, item.glowColor, CircleShape)
                                                else Modifier
                                            )
                                    ) {
                                        OrbitPlanetPreview(
                                            theme = item,
                                            size = 62.dp,
                                            showSatellite = isSelected,
                                            isDataSaverEnabled = isDataSaverEnabled
                                        )
                                        if (isSelected) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(item.primary)
                                                    .border(1.5.dp, Color.White, CircleShape)
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(12.dp))
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.name,
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isSelected) {
                                        Text(
                                            text = "Current",
                                            color = item.glowColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom sticky bar: Done pill + optional Host Controls sliders button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(selectedTheme.buttonGradient)
                            .orbitPressScaleClickable(pressedScale = 0.97f, onClickLabel = "Done") {
                                onDone()
                            }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text("Done", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (showHostControlsButton && onOpenHostControls != null) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, glowColor.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .size(54.dp)
                                .orbitPressScaleClickable(pressedScale = 0.94f, onClickLabel = "Host Controls") {
                                    onOpenHostControls()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Tune, contentDescription = "Host Controls", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
