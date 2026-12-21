package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.maintenance.MaintenanceManager
import com.example.network.SupabaseClient
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.launch

private val OwnerPurple = Color(0xFF4A0E8A)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerToolsSection(
    isDarkMode: Boolean,
    cardBackground: Color,
    dividerColor: Color
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config by MaintenanceManager.configFlow.collectAsStateWithLifecycle()
    val isQuotaRestricted by MaintenanceManager.isQuotaRestrictedFlow.collectAsStateWithLifecycle()

    var showConfirmMaintenanceOn by remember { mutableStateOf(false) }
    var isTogglingMaintenance by remember { mutableStateOf(false) }

    var broadcastTitle by remember { mutableStateOf("") }
    var broadcastBody by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(MaintenanceManager.TYPE_ANNOUNCEMENT) }
    var showConfirmSendBroadcast by remember { mutableStateOf(false) }
    var isSendingBroadcast by remember { mutableStateOf(false) }
    var lastBroadcastStatus by remember { mutableStateOf<String?>(null) }

    fun applyMaintenanceToggle(targetEnabled: Boolean) {
        isTogglingMaintenance = true
        scope.launch {
            val result = SupabaseClient.updateMaintenanceMode(targetEnabled)
            isTogglingMaintenance = false
            if (result.ok) {
                MaintenanceManager.applyLocalMaintenanceModeFlag(context, targetEnabled)
                Toast.makeText(
                    context,
                    if (targetEnabled) "Maintenance ON" else "Maintenance OFF",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                val msg = result.error ?: "Failed to update maintenance mode"
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    Surface(
        color = cardBackground,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = if (isDarkMode) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("owner_tools_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Maintenance Toggle Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Maintenance Mode",
                        fontFamily = InterFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = when {
                            isQuotaRestricted -> "Restricted / 402 detected (cached owner session)"
                            config.maintenanceMode -> "ON — non-owners see maintenance screen"
                            else -> "OFF — app is open to everyone"
                        },
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = if (config.maintenanceMode) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                if (isTogglingMaintenance) {
                    CircularProgressIndicator(
                        color = OwnerPurple,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Switch(
                        checked = config.maintenanceMode,
                        onCheckedChange = { turnOn ->
                            if (turnOn) {
                                showConfirmMaintenanceOn = true
                            } else {
                                applyMaintenanceToggle(false)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = OwnerPurple
                        ),
                        modifier = Modifier.testTag("owner_maintenance_mode_switch")
                    )
                }
            }

            HorizontalDivider(thickness = 0.7.dp, color = dividerColor)

            // Broadcast Push Composer
            Text(
                text = "Broadcast Push to All Users",
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            // Quick Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        broadcastTitle = MaintenanceManager.PRESET_WARNING_TITLE
                        broadcastBody = MaintenanceManager.PRESET_WARNING_BODY
                        selectedType = MaintenanceManager.TYPE_MAINTENANCE
                        lastBroadcastStatus = null
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("owner_preset_maintenance_warning")
                ) {
                    Text(
                        text = "🛠️ Preset Warning",
                        fontSize = 12.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.SemiBold,
                        color = OwnerPurple
                    )
                }
                OutlinedButton(
                    onClick = {
                        broadcastTitle = MaintenanceManager.PRESET_DONE_TITLE
                        broadcastBody = MaintenanceManager.PRESET_DONE_BODY
                        selectedType = MaintenanceManager.TYPE_MAINTENANCE_DONE
                        lastBroadcastStatus = null
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("owner_preset_maintenance_done")
                ) {
                    Text(
                        text = "✅ Preset Done",
                        fontSize = 12.sp,
                        maxLines = 1,
                        fontWeight = FontWeight.SemiBold,
                        color = OwnerPurple
                    )
                }
            }

            // Type Selector
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val typeOptions = listOf(
                    MaintenanceManager.TYPE_ANNOUNCEMENT to "Announcement",
                    MaintenanceManager.TYPE_MAINTENANCE to "Maintenance Warning",
                    MaintenanceManager.TYPE_MAINTENANCE_DONE to "Maintenance Done"
                )
                typeOptions.forEach { (typeKey, label) ->
                    FilterChip(
                        selected = selectedType == typeKey,
                        onClick = {
                            selectedType = typeKey
                            lastBroadcastStatus = null
                        },
                        label = {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OwnerPurple,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("owner_broadcast_type_$typeKey")
                    )
                }
            }

            OutlinedTextField(
                value = broadcastTitle,
                onValueChange = { broadcastTitle = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_broadcast_title_input")
            )

            OutlinedTextField(
                value = broadcastBody,
                onValueChange = { broadcastBody = it },
                label = { Text("Message body") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_broadcast_body_input")
            )

            val blockDoneWhileMaintenanceOn =
                selectedType == MaintenanceManager.TYPE_MAINTENANCE_DONE && config.maintenanceMode

            if (blockDoneWhileMaintenanceOn) {
                Text(
                    text = "Turn Maintenance OFF first",
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFDC2626),
                    modifier = Modifier.testTag("owner_turn_maintenance_off_warning")
                )
            }

            Button(
                onClick = {
                    val cleanTitle = broadcastTitle.trim()
                    val cleanBody = broadcastBody.trim()
                    when {
                        blockDoneWhileMaintenanceOn -> {
                            Toast.makeText(context, "Turn Maintenance OFF first", Toast.LENGTH_LONG).show()
                        }
                        cleanTitle.isBlank() || cleanBody.isBlank() -> {
                            Toast.makeText(context, "Enter both title and message body", Toast.LENGTH_SHORT).show()
                        }
                        else -> showConfirmSendBroadcast = true
                    }
                },
                enabled = !isSendingBroadcast && !blockDoneWhileMaintenanceOn &&
                    broadcastTitle.isNotBlank() && broadcastBody.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = OwnerPurple),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("owner_send_broadcast_button")
            ) {
                if (isSendingBroadcast) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sending...", color = Color.White, fontWeight = FontWeight.Bold)
                } else {
                    Text("Send to All Users", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            lastBroadcastStatus?.let { statusMsg ->
                Text(
                    text = statusMsg,
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("owner_broadcast_status_text")
                )
            }
        }
    }

    if (showConfirmMaintenanceOn) {
        AlertDialog(
            onDismissRequest = { showConfirmMaintenanceOn = false },
            title = {
                Text(
                    text = "Enable Maintenance Mode",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Users will see maintenance screen and cannot enter app. Continue?",
                    fontFamily = InterFontFamily
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmMaintenanceOn = false
                        applyMaintenanceToggle(true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OwnerPurple),
                    modifier = Modifier.testTag("owner_confirm_maintenance_on_button")
                ) {
                    Text("Continue", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmMaintenanceOn = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showConfirmSendBroadcast) {
        AlertDialog(
            onDismissRequest = { showConfirmSendBroadcast = false },
            title = {
                Text(
                    text = "Send Broadcast",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Send push to all MegaChat users?",
                    fontFamily = InterFontFamily
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmSendBroadcast = false
                        val t = broadcastTitle.trim()
                        val b = broadcastBody.trim()
                        val type = selectedType
                        isSendingBroadcast = true
                        lastBroadcastStatus = null
                        scope.launch {
                            val res = SupabaseClient.invokeBroadcastPushEdgeFunction(
                                title = t,
                                body = b,
                                type = type
                            )
                            isSendingBroadcast = false
                            if (res.ok) {
                                val summary = when {
                                    res.sent != null && res.total != null -> "Sent to ${res.sent}/${res.total} users"
                                    res.sent != null -> "Sent to ${res.sent} users"
                                    !res.message.isNullOrBlank() -> res.message
                                    else -> "Broadcast sent!"
                                }
                                lastBroadcastStatus = summary
                                Toast.makeText(context, summary, Toast.LENGTH_LONG).show()
                            } else {
                                val err = res.error ?: "Failed to send broadcast"
                                lastBroadcastStatus = "Error: $err"
                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OwnerPurple),
                    modifier = Modifier.testTag("owner_confirm_send_broadcast_button")
                ) {
                    Text("Send", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmSendBroadcast = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
