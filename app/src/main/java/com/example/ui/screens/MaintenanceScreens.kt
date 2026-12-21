package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.maintenance.AppConfigState
import com.example.maintenance.BroadcastRecord
import com.example.maintenance.MaintenanceManager
import com.example.ui.theme.InterFontFamily

private val DeepPurpleBase = Color(0xFF4A0E8A)
private val DeepPurpleDark = Color(0xFF28054E)
private val DeepPurpleMid = Color(0xFF3B0582)

@Composable
fun MaintenanceScreen(
    config: AppConfigState,
    isChecking: Boolean,
    onTryAgain: () -> Unit,
    onSeeMaintenance: () -> Unit,
    onOwnerSignIn: () -> Unit
) {
    val context = LocalContext.current

    // Back must never go Home, Sign In, or Sign Up — exit/background app instead.
    BackHandler {
        (context as? Activity)?.moveTaskToBack(true)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepPurpleBase, DeepPurpleMid, DeepPurpleDark)
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("maintenance_screen")
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.megachat_white_bubble_purple_bolt_icon_1790579095122),
                contentDescription = "MegaChat Go Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(96.dp)
                    .shadow(14.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .testTag("maintenance_logo")
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = config.maintenanceTitle.ifBlank { MaintenanceManager.DEFAULT_TITLE },
                fontFamily = InterFontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("maintenance_title")
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = config.maintenanceMessage.ifBlank { MaintenanceManager.DEFAULT_MESSAGE },
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("maintenance_message")
            )

            Spacer(modifier = Modifier.height(30.dp))

            Button(
                onClick = onTryAgain,
                enabled = !isChecking,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = DeepPurpleBase,
                    disabledContainerColor = Color.White.copy(alpha = 0.6f),
                    disabledContentColor = DeepPurpleBase.copy(alpha = 0.6f)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("maintenance_try_again_button")
            ) {
                if (isChecking) {
                    CircularProgressIndicator(
                        color = DeepPurpleBase,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Checking...",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Try Again",
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Try Again",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onSeeMaintenance,
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("maintenance_see_details_button")
            ) {
                Text(
                    text = "See Maintenance",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            }
        }

        TextButton(
            onClick = onOwnerSignIn,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .testTag("maintenance_owner_sign_in_button")
        ) {
            Text(
                text = "Owner sign in",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.58f),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun MaintenanceDetailsScreen(
    config: AppConfigState,
    isChecking: Boolean,
    isMaintenanceOn: Boolean,
    onOpenApp: () -> Unit,
    onTryAgain: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepPurpleBase, DeepPurpleMid, DeepPurpleDark)
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("maintenance_details_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("maintenance_details_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Maintenance Details",
                    fontFamily = InterFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.megachat_white_bubble_purple_bolt_icon_1790579095122),
                    contentDescription = "MegaChat Go Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(10.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = config.maintenanceTitle.ifBlank { MaintenanceManager.DEFAULT_TITLE },
                    fontFamily = InterFontFamily,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isMaintenanceOn) Color(0xFFF59E0B).copy(alpha = 0.22f) else Color(0xFF10B981).copy(alpha = 0.22f),
                    border = BorderStroke(
                        1.dp,
                        if (isMaintenanceOn) Color(0xFFF59E0B).copy(alpha = 0.65f) else Color(0xFF10B981).copy(alpha = 0.65f)
                    )
                ) {
                    Text(
                        text = if (isMaintenanceOn) "Status: Under Maintenance" else "Status: Back Online",
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isMaintenanceOn) Color(0xFFFDE68A) else Color(0xFFA7F3D0),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val detailsText = config.maintenanceDetails.ifBlank { MaintenanceManager.DEFAULT_DETAILS }
                        val lines = detailsText.replace("\\n", "\n").lines()
                        lines.forEach { rawLine ->
                            val line = rawLine.trimEnd()
                            if (line.isBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                            } else {
                                val isBullet = line.trimStart().startsWith("•") || line.trimStart().startsWith("-")
                                Text(
                                    text = line,
                                    fontFamily = InterFontFamily,
                                    fontSize = if (isBullet) 14.sp else 14.5.sp,
                                    fontWeight = if (!isBullet && line.endsWith(":")) FontWeight.Bold else FontWeight.Normal,
                                    lineHeight = 21.sp,
                                    color = Color.White.copy(alpha = if (isBullet) 0.90f else 0.96f),
                                    modifier = Modifier.padding(start = if (isBullet) 6.dp else 0.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            if (isMaintenanceOn) {
                Button(
                    onClick = onTryAgain,
                    enabled = !isChecking,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = DeepPurpleBase
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("maintenance_details_try_again_button")
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            color = DeepPurpleBase,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (isChecking) "Checking..." else "Try Again",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            } else {
                Button(
                    onClick = onOpenApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = DeepPurpleBase
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("maintenance_details_open_app_button")
                ) {
                    Text(
                        text = "Open App",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onBack,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("maintenance_details_bottom_back_button")
            ) {
                Text(
                    text = "Back",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp
                )
            }
        }
    }
}

@Composable
fun OwnerMaintenanceBanner(
    isQuotaRestricted: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF4A0E8A),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenSettings)
            .testTag("owner_maintenance_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Build,
                    contentDescription = "Maintenance Mode",
                    tint = Color(0xFFFDE047),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isQuotaRestricted) "Maintenance Mode is ON (402 Quota)" else "Maintenance Mode is ON",
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Owner Tools",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Manage",
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFFDE047)
                )
            }
        }
    }
}

@Composable
fun BroadcastPopupDialog(
    record: BroadcastRecord,
    onPrimaryAction: () -> Unit,
    onLater: () -> Unit
) {
    val isMaintenanceType = MaintenanceManager.isMaintenanceBroadcastType(record.type)
    val emoji = MaintenanceManager.broadcastIconEmoji(record.type)
    val primaryLabel = if (isMaintenanceType) "See Maintenance" else "Open App"

    AlertDialog(
        onDismissRequest = onLater,
        containerColor = Color.White,
        titleContentColor = DeepPurpleBase,
        textContentColor = Color(0xFF1F2937),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = emoji, fontSize = 20.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = record.title,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = DeepPurpleBase
                )
            }
        },
        text = {
            Text(
                text = record.body,
                fontFamily = InterFontFamily,
                fontSize = 14.5.sp,
                lineHeight = 20.sp,
                color = Color(0xFF374151)
            )
        },
        confirmButton = {
            Button(
                onClick = onPrimaryAction,
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurpleBase),
                modifier = Modifier.testTag("broadcast_popup_primary_button")
            ) {
                Text(text = primaryLabel, color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onLater,
                modifier = Modifier.testTag("broadcast_popup_later_button")
            ) {
                Text(text = "Later", color = Color(0xFF6B7280), fontWeight = FontWeight.SemiBold)
            }
        },
        modifier = Modifier.testTag("broadcast_popup_dialog")
    )
}
