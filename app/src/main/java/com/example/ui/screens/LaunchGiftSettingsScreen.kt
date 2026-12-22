package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.LaunchGiftApi
import com.example.network.LaunchGiftSettings
import com.example.ui.theme.DeepPurplePrimary
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerLaunchGiftSettingsScreen(
    isOwner: Boolean,
    isDarkMode: Boolean,
    initialSettings: LaunchGiftSettings?,
    onSaved: (LaunchGiftSettings) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (!isOwner) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    var isLoading by remember { mutableStateOf(initialSettings == null) }
    var isSaving by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var startDate by remember(initialSettings) { mutableStateOf(initialSettings?.parsedStartDate()) }
    var endDate by remember(initialSettings) { mutableStateOf(initialSettings?.parsedEndDate()) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isLoading = true
        loadError = null
        LaunchGiftApi.fetchLaunchGiftSettings()
            .onSuccess { fetched ->
                startDate = fetched.parsedStartDate()
                endDate = fetched.parsedEndDate()
            }
            .onFailure { err ->
                if (startDate == null || endDate == null) {
                    loadError = err.message ?: "Failed to load Launch Gift settings"
                }
            }
        isLoading = false
    }

    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    }

    val bgColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("owner_launch_gift_settings_screen")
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
                    modifier = Modifier.testTag("owner_launch_gift_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = textColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Launch Gift",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "Owner window control (Africa/Gaborone)",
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
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Surface(
                    color = cardColor,
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = if (isDarkMode) 0.dp else 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(DeepPurplePrimary.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CardGiftcard,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Global claim window",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                            Text(
                                text = "Changes take effect immediately for all users without an app update.",
                                fontSize = 12.sp,
                                color = subColor,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                if (isLoading) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp)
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

                    DateSelectorCard(
                        label = "Start date",
                        value = startDate?.format(dateFormatter) ?: "Select start date",
                        cardColor = cardColor,
                        textColor = textColor,
                        subColor = subColor,
                        testTag = "owner_launch_gift_start_date",
                        onClick = { showStartPicker = true }
                    )

                    DateSelectorCard(
                        label = "End date",
                        value = endDate?.format(dateFormatter) ?: "Select end date",
                        cardColor = cardColor,
                        textColor = textColor,
                        subColor = subColor,
                        testTag = "owner_launch_gift_end_date",
                        onClick = { showEndPicker = true }
                    )

                    val s = startDate
                    val e = endDate
                    if (s != null && e != null) {
                        val today = LaunchGiftApi.todayInGaborone()
                        val statusLabel = when {
                            today.isBefore(s) -> "Scheduled (starts ${s.format(dateFormatter)})"
                            today.isAfter(e) -> "Ended on ${e.format(dateFormatter)}"
                            else -> "Active now (Africa/Gaborone today: ${today.format(dateFormatter)})"
                        }
                        Surface(
                            color = DeepPurplePrimary.copy(alpha = if (isDarkMode) 0.24f else 0.10f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusLabel,
                                color = if (isDarkMode) Color(0xFFE9D5FF) else DeepPurplePrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val s = startDate
                    val e = endDate
                    if (s == null || e == null) {
                        Toast.makeText(context, "Select both start and end dates", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (e.isBefore(s)) {
                        Toast.makeText(context, "End date cannot be before start date", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    isSaving = true
                    scope.launch {
                        LaunchGiftApi.updateLaunchGiftSettings(
                            startDate = s.toString(),
                            endDate = e.toString()
                        ).onSuccess { saved ->
                            onSaved(saved)
                            Toast.makeText(context, "Launch Gift dates saved", Toast.LENGTH_SHORT).show()
                            onBack()
                        }.onFailure { err ->
                            Toast.makeText(
                                context,
                                err.message ?: "Failed to update Launch Gift dates",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        isSaving = false
                    }
                },
                enabled = !isLoading && !isSaving && startDate != null && endDate != null,
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .height(52.dp)
                    .testTag("owner_launch_gift_save_button")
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

    if (showStartPicker) {
        val initialMillis = (startDate ?: LaunchGiftApi.todayInGaborone())
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        startDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showStartPicker = false
                }) { Text("OK", color = DeepPurplePrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showEndPicker) {
        val initialMillis = (endDate ?: startDate ?: LaunchGiftApi.todayInGaborone())
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        endDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showEndPicker = false
                }) { Text("OK", color = DeepPurplePrimary) }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DateSelectorCard(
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
