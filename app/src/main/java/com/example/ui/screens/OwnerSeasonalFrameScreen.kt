package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.seasonal.SeasonalLiveFrameManager
import com.example.seasonal.SeasonalLiveFrameSettings
import com.example.ui.theme.DeepPurplePrimary
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class SeasonalDatePickerTarget {
    FRAME_START_DATE,
    FRAME_END_DATE,
    CAP_START_DATE,
    CAP_END_DATE
}

private enum class SeasonalTimePickerTarget {
    FRAME_START_TIME,
    FRAME_END_TIME,
    CAP_START_TIME,
    CAP_END_TIME
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerSeasonalFrameSettingsScreen(
    isOwner: Boolean,
    isDarkMode: Boolean,
    initialSettings: SeasonalLiveFrameSettings?,
    onSaved: (SeasonalLiveFrameSettings) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (!isOwner) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val gaborone = SeasonalLiveFrameManager.GABORONE_ZONE
    val defaultStartDate = remember { LocalDate.now(gaborone) }
    val defaultEndDate = remember { LocalDate.now(gaborone).plusDays(14) }
    val defaultStartTime = remember { LocalTime.of(0, 0) }
    val defaultEndTime = remember { LocalTime.of(23, 59, 59) }

    var isLoading by remember { mutableStateOf(initialSettings == null) }
    var isSaving by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var baseline by remember(initialSettings) {
        mutableStateOf(initialSettings ?: SeasonalLiveFrameSettings())
    }

    var enabled by remember(initialSettings) { mutableStateOf(initialSettings?.enabled ?: false) }
    var giftBubbles by remember(initialSettings) { mutableStateOf(initialSettings?.gift_bubbles_enabled ?: true) }
    var sparkles by remember(initialSettings) { mutableStateOf(initialSettings?.sparkles_enabled ?: true) }
    var santaCap by remember(initialSettings) { mutableStateOf(initialSettings?.santa_cap_enabled ?: true) }

    var frameStartDate by remember(initialSettings) {
        mutableStateOf(initialSettings?.parsedStartInstant()?.atZone(gaborone)?.toLocalDate() ?: defaultStartDate)
    }
    var frameStartTime by remember(initialSettings) {
        mutableStateOf(initialSettings?.parsedStartInstant()?.atZone(gaborone)?.toLocalTime() ?: defaultStartTime)
    }
    var frameEndDate by remember(initialSettings) {
        mutableStateOf(initialSettings?.parsedEndInstant()?.atZone(gaborone)?.toLocalDate() ?: defaultEndDate)
    }
    var frameEndTime by remember(initialSettings) {
        mutableStateOf(initialSettings?.parsedEndInstant()?.atZone(gaborone)?.toLocalTime() ?: defaultEndTime)
    }

    var capStartDate by remember(initialSettings) {
        mutableStateOf(initialSettings?.parsedCapStartInstant()?.atZone(gaborone)?.toLocalDate() ?: defaultStartDate)
    }
    var capStartTime by remember(initialSettings) {
        mutableStateOf(initialSettings?.parsedCapStartInstant()?.atZone(gaborone)?.toLocalTime() ?: defaultStartTime)
    }
    var capEndDate by remember(initialSettings) {
        mutableStateOf(initialSettings?.parsedCapEndInstant()?.atZone(gaborone)?.toLocalDate() ?: defaultEndDate)
    }
    var capEndTime by remember(initialSettings) {
        mutableStateOf(initialSettings?.parsedCapEndInstant()?.atZone(gaborone)?.toLocalTime() ?: defaultEndTime)
    }

    var frameStartDirty by remember { mutableStateOf(false) }
    var frameEndDirty by remember { mutableStateOf(false) }
    var capStartDirty by remember { mutableStateOf(false) }
    var capEndDirty by remember { mutableStateOf(false) }

    var activeDatePicker by remember { mutableStateOf<SeasonalDatePickerTarget?>(null) }
    var activeTimePicker by remember { mutableStateOf<SeasonalTimePickerTarget?>(null) }

    LaunchedEffect(Unit) {
        isLoading = true
        loadError = null
        SeasonalLiveFrameManager.fetchAndApply(context)
            .onSuccess { fetched ->
                baseline = fetched
                enabled = fetched.enabled
                giftBubbles = fetched.gift_bubbles_enabled
                sparkles = fetched.sparkles_enabled
                santaCap = fetched.santa_cap_enabled
                fetched.parsedStartInstant()?.atZone(gaborone)?.let {
                    frameStartDate = it.toLocalDate()
                    frameStartTime = it.toLocalTime().withNano(0)
                }
                fetched.parsedEndInstant()?.atZone(gaborone)?.let {
                    frameEndDate = it.toLocalDate()
                    frameEndTime = it.toLocalTime().withNano(0)
                }
                fetched.parsedCapStartInstant()?.atZone(gaborone)?.let {
                    capStartDate = it.toLocalDate()
                    capStartTime = it.toLocalTime().withNano(0)
                }
                fetched.parsedCapEndInstant()?.atZone(gaborone)?.let {
                    capEndDate = it.toLocalDate()
                    capEndTime = it.toLocalTime().withNano(0)
                }
                frameStartDirty = false
                frameEndDirty = false
                capStartDirty = false
                capEndDirty = false
            }
            .onFailure { err ->
                loadError = err.message ?: "Failed to load Seasonal Live Frame settings"
            }
        isLoading = false
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH) }
    val bgColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant

    val previewFrameStartIso = if (frameStartDirty) {
        frameStartDate.atTime(frameStartTime).atZone(gaborone).toInstant().toString()
    } else {
        baseline.starts_at
    }
    val previewFrameEndIso = if (frameEndDirty) {
        frameEndDate.atTime(frameEndTime).atZone(gaborone).toInstant().toString()
    } else {
        baseline.ends_at
    }
    val previewCapStartIso = if (capStartDirty) {
        capStartDate.atTime(capStartTime).atZone(gaborone).toInstant().toString()
    } else {
        baseline.cap_starts_at
    }
    val previewCapEndIso = if (capEndDirty) {
        capEndDate.atTime(capEndTime).atZone(gaborone).toInstant().toString()
    } else {
        baseline.cap_ends_at
    }

    val previewSettings = SeasonalLiveFrameSettings(
        id = baseline.id,
        enabled = enabled,
        theme = baseline.theme.ifBlank { "christmas" },
        gift_bubbles_enabled = giftBubbles,
        sparkles_enabled = sparkles,
        santa_cap_enabled = santaCap,
        starts_at = previewFrameStartIso,
        ends_at = previewFrameEndIso,
        cap_starts_at = previewCapStartIso,
        cap_ends_at = previewCapEndIso
    )
    val nowMs = System.currentTimeMillis()
    val isFrameActiveNow = previewSettings.isCurrentlyActive(nowMs)
    val isCapActiveNow = previewSettings.isSantaCapActive(nowMs)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("owner_seasonal_frame_settings_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("owner_seasonal_frame_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = textColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Seasonal Live Frame",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "Independent Frame & Santa Cap • Africa/Gaborone",
                        fontSize = 12.sp,
                        color = DeepPurplePrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                if (isLoading) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    ) {
                        CircularProgressIndicator(color = DeepPurplePrimary)
                    }
                } else {
                    if (!loadError.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = loadError.orEmpty(),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 12.5.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // --- Live Frame Card (independent schedule) ---
                    Surface(
                        color = cardColor,
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = if (isDarkMode) 0.dp else 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Live Frame",
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    Text(
                                        text = "Controls Christmas frame, gift bubbles & sparkles",
                                        fontSize = 12.sp,
                                        color = subColor
                                    )
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { enabled = it },
                                    modifier = Modifier.testTag("owner_seasonal_frame_enabled_switch")
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Christmas Gift Chat Bubbles",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textColor
                                    )
                                    Text(
                                        text = "Theme free bubbles (preserves owner & premium)",
                                        fontSize = 11.5.sp,
                                        color = subColor
                                    )
                                }
                                Switch(
                                    checked = giftBubbles,
                                    onCheckedChange = { giftBubbles = it },
                                    modifier = Modifier.testTag("owner_seasonal_frame_gift_bubbles_switch")
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sparkles & Twinkle Animation",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textColor
                                    )
                                    Text(
                                        text = "Gentle falling gold particles",
                                        fontSize = 11.5.sp,
                                        color = subColor
                                    )
                                }
                                Switch(
                                    checked = sparkles,
                                    onCheckedChange = { sparkles = it },
                                    modifier = Modifier.testTag("owner_seasonal_frame_sparkles_switch")
                                )
                            }

                            SeasonalDateTimeSelectorRow(
                                label = "Frame Start",
                                dateText = if (frameStartDirty || previewFrameStartIso.isNotBlank()) frameStartDate.format(dateFormatter) else "Not set",
                                timeText = if (frameStartDirty || previewFrameStartIso.isNotBlank()) frameStartTime.format(timeFormatter) else "--:--",
                                cardColor = bgColor,
                                textColor = textColor,
                                subColor = subColor,
                                dateTestTag = "owner_seasonal_frame_start_date",
                                timeTestTag = "owner_seasonal_frame_start_time",
                                onDateClick = { activeDatePicker = SeasonalDatePickerTarget.FRAME_START_DATE },
                                onTimeClick = { activeTimePicker = SeasonalTimePickerTarget.FRAME_START_TIME }
                            )

                            SeasonalDateTimeSelectorRow(
                                label = "Frame End",
                                dateText = if (frameEndDirty || previewFrameEndIso.isNotBlank()) frameEndDate.format(dateFormatter) else "Not set",
                                timeText = if (frameEndDirty || previewFrameEndIso.isNotBlank()) frameEndTime.format(timeFormatter) else "--:--",
                                cardColor = bgColor,
                                textColor = textColor,
                                subColor = subColor,
                                dateTestTag = "owner_seasonal_frame_end_date",
                                timeTestTag = "owner_seasonal_frame_end_time",
                                onDateClick = { activeDatePicker = SeasonalDatePickerTarget.FRAME_END_DATE },
                                onTimeClick = { activeTimePicker = SeasonalTimePickerTarget.FRAME_END_TIME }
                            )

                            SeasonalStatusBadge(
                                title = if (isFrameActiveNow) "Frame: Active" else "Frame: Inactive",
                                startFormatted = SeasonalLiveFrameManager.formatInGaborone(previewFrameStartIso),
                                endFormatted = SeasonalLiveFrameManager.formatInGaborone(previewFrameEndIso),
                                isActive = isFrameActiveNow,
                                isDarkMode = isDarkMode,
                                subColor = subColor,
                                testTag = "owner_seasonal_frame_status_badge"
                            )
                        }
                    }

                    // --- Santa Cap Card (completely independent schedule) ---
                    Surface(
                        color = cardColor,
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = if (isDarkMode) 0.dp else 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Santa Cap",
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    Text(
                                        text = "Independent animated cap on MegaChat wordmark",
                                        fontSize = 12.sp,
                                        color = subColor
                                    )
                                }
                                Switch(
                                    checked = santaCap,
                                    onCheckedChange = { santaCap = it },
                                    modifier = Modifier.testTag("owner_seasonal_frame_santa_cap_switch")
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            SeasonalDateTimeSelectorRow(
                                label = "Cap Start",
                                dateText = if (capStartDirty || previewCapStartIso.isNotBlank()) capStartDate.format(dateFormatter) else "Not set",
                                timeText = if (capStartDirty || previewCapStartIso.isNotBlank()) capStartTime.format(timeFormatter) else "--:--",
                                cardColor = bgColor,
                                textColor = textColor,
                                subColor = subColor,
                                dateTestTag = "owner_seasonal_cap_start_date",
                                timeTestTag = "owner_seasonal_cap_start_time",
                                onDateClick = { activeDatePicker = SeasonalDatePickerTarget.CAP_START_DATE },
                                onTimeClick = { activeTimePicker = SeasonalTimePickerTarget.CAP_START_TIME }
                            )

                            SeasonalDateTimeSelectorRow(
                                label = "Cap End",
                                dateText = if (capEndDirty || previewCapEndIso.isNotBlank()) capEndDate.format(dateFormatter) else "Not set",
                                timeText = if (capEndDirty || previewCapEndIso.isNotBlank()) capEndTime.format(timeFormatter) else "--:--",
                                cardColor = bgColor,
                                textColor = textColor,
                                subColor = subColor,
                                dateTestTag = "owner_seasonal_cap_end_date",
                                timeTestTag = "owner_seasonal_cap_end_time",
                                onDateClick = { activeDatePicker = SeasonalDatePickerTarget.CAP_END_DATE },
                                onTimeClick = { activeTimePicker = SeasonalTimePickerTarget.CAP_END_TIME }
                            )

                            SeasonalStatusBadge(
                                title = if (isCapActiveNow) "Cap: Active" else "Cap: Inactive",
                                startFormatted = SeasonalLiveFrameManager.formatInGaborone(previewCapStartIso),
                                endFormatted = SeasonalLiveFrameManager.formatInGaborone(previewCapEndIso),
                                isActive = isCapActiveNow,
                                isDarkMode = isDarkMode,
                                subColor = subColor,
                                testTag = "owner_seasonal_cap_status_badge"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Button(
                onClick = {
                    if (frameStartDirty || frameEndDirty) {
                        val sInst = SeasonalLiveFrameManager.parseStartTimestamp(previewFrameStartIso)
                        val eInst = SeasonalLiveFrameManager.parseEndTimestamp(previewFrameEndIso)
                        if (sInst != null && eInst != null && eInst.isBefore(sInst)) {
                            Toast.makeText(context, "Frame end cannot be before frame start", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                    }
                    if (capStartDirty || capEndDirty) {
                        val sInst = SeasonalLiveFrameManager.parseStartTimestamp(previewCapStartIso)
                        val eInst = SeasonalLiveFrameManager.parseEndTimestamp(previewCapEndIso)
                        if (sInst != null && eInst != null && eInst.isBefore(sInst)) {
                            Toast.makeText(context, "Cap end cannot be before cap start", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                    }

                    val changedFields = SeasonalLiveFrameManager.buildChangedFields(
                        baseline = baseline,
                        enabled = enabled,
                        theme = baseline.theme.ifBlank { "christmas" },
                        giftBubblesEnabled = giftBubbles,
                        sparklesEnabled = sparkles,
                        santaCapEnabled = santaCap,
                        startsAtIso = if (frameStartDirty) previewFrameStartIso else null,
                        endsAtIso = if (frameEndDirty) previewFrameEndIso else null,
                        capStartsAtIso = if (capStartDirty) previewCapStartIso else null,
                        capEndsAtIso = if (capEndDirty) previewCapEndIso else null
                    )

                    if (changedFields.keys.all { it == "updated_at" }) {
                        Toast.makeText(context, "No changes to save", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    isSaving = true
                    scope.launch {
                        SeasonalLiveFrameManager.patchSettings(context, changedFields)
                            .onSuccess { saved ->
                                baseline = saved
                                enabled = saved.enabled
                                giftBubbles = saved.gift_bubbles_enabled
                                sparkles = saved.sparkles_enabled
                                santaCap = saved.santa_cap_enabled
                                frameStartDirty = false
                                frameEndDirty = false
                                capStartDirty = false
                                capEndDirty = false
                                onSaved(saved)
                                Toast.makeText(context, "Seasonal settings saved", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure { err ->
                                Toast.makeText(context, err.message ?: "Failed to save settings", Toast.LENGTH_LONG).show()
                            }
                        isSaving = false
                    }
                },
                enabled = !isLoading && !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .height(52.dp)
                    .testTag("owner_seasonal_frame_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = "Save",
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    activeDatePicker?.let { target ->
        val currentSelectedDate = when (target) {
            SeasonalDatePickerTarget.FRAME_START_DATE -> frameStartDate
            SeasonalDatePickerTarget.FRAME_END_DATE -> frameEndDate
            SeasonalDatePickerTarget.CAP_START_DATE -> capStartDate
            SeasonalDatePickerTarget.CAP_END_DATE -> capEndDate
        }
        val initialMillis = currentSelectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { activeDatePicker = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        when (target) {
                            SeasonalDatePickerTarget.FRAME_START_DATE -> {
                                frameStartDate = picked
                                frameStartDirty = true
                            }
                            SeasonalDatePickerTarget.FRAME_END_DATE -> {
                                frameEndDate = picked
                                frameEndDirty = true
                            }
                            SeasonalDatePickerTarget.CAP_START_DATE -> {
                                capStartDate = picked
                                capStartDirty = true
                            }
                            SeasonalDatePickerTarget.CAP_END_DATE -> {
                                capEndDate = picked
                                capEndDirty = true
                            }
                        }
                    }
                    activeDatePicker = null
                }) { Text("OK", color = DeepPurplePrimary) }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePicker = null }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    activeTimePicker?.let { target ->
        val currentTime = when (target) {
            SeasonalTimePickerTarget.FRAME_START_TIME -> frameStartTime
            SeasonalTimePickerTarget.FRAME_END_TIME -> frameEndTime
            SeasonalTimePickerTarget.CAP_START_TIME -> capStartTime
            SeasonalTimePickerTarget.CAP_END_TIME -> capEndTime
        }
        val timePickerState = rememberTimePickerState(
            initialHour = currentTime.hour,
            initialMinute = currentTime.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { activeTimePicker = null },
            title = {
                Text(
                    text = "Select Time (Africa/Gaborone)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val second = if (target == SeasonalTimePickerTarget.FRAME_END_TIME || target == SeasonalTimePickerTarget.CAP_END_TIME) 59 else 0
                    val picked = LocalTime.of(timePickerState.hour, timePickerState.minute, second)
                    when (target) {
                        SeasonalTimePickerTarget.FRAME_START_TIME -> {
                            frameStartTime = picked
                            frameStartDirty = true
                        }
                        SeasonalTimePickerTarget.FRAME_END_TIME -> {
                            frameEndTime = picked
                            frameEndDirty = true
                        }
                        SeasonalTimePickerTarget.CAP_START_TIME -> {
                            capStartTime = picked
                            capStartDirty = true
                        }
                        SeasonalTimePickerTarget.CAP_END_TIME -> {
                            capEndTime = picked
                            capEndDirty = true
                        }
                    }
                    activeTimePicker = null
                }) { Text("OK", color = DeepPurplePrimary) }
            },
            dismissButton = {
                TextButton(onClick = { activeTimePicker = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun SeasonalDateTimeSelectorRow(
    label: String,
    dateText: String,
    timeText: String,
    cardColor: Color,
    textColor: Color,
    subColor: Color,
    dateTestTag: String,
    timeTestTag: String,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = subColor,
            fontWeight = FontWeight.Medium
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.22f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onDateClick)
                    .testTag(dateTestTag)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = dateText,
                        fontSize = 14.sp,
                        color = textColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = "Pick $label date",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                color = cardColor,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.22f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onTimeClick)
                    .testTag(timeTestTag)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = "Pick $label time",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = timeText,
                        fontSize = 14.sp,
                        color = textColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
internal fun SeasonalStatusBadge(
    title: String,
    startFormatted: String,
    endFormatted: String,
    isActive: Boolean,
    isDarkMode: Boolean,
    subColor: Color,
    testTag: String
) {
    val activeTint = if (isDarkMode) Color(0xFFE9D5FF) else DeepPurplePrimary
    Surface(
        color = if (isActive) {
            DeepPurplePrimary.copy(alpha = if (isDarkMode) 0.24f else 0.10f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isActive) DeepPurplePrimary.copy(alpha = 0.28f) else Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = title,
                color = if (isActive) activeTint else subColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Start: $startFormatted",
                color = subColor,
                fontSize = 11.sp
            )
            Text(
                text = "End: $endFormatted",
                color = subColor,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
internal fun SeasonalDateSelectorCard(
    label: String,
    value: String,
    cardColor: Color,
    textColor: Color,
    subColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = cardColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = subColor,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = value,
                    fontSize = 16.sp,
                    color = textColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = "Pick $label",
                tint = DeepPurplePrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
