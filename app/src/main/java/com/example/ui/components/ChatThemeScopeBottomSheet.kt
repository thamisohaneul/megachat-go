package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DeepPurplePrimary = Color(0xFF4A0E8A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatThemeScopeBottomSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    themeName: String,
    onApplyForMe: () -> Unit,
    onApplyForEveryone: () -> Unit,
    isApplyingEveryone: Boolean = false,
    isDarkMode: Boolean = false
) {
    if (!isOpen) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bgColor = if (isDarkMode) Color(0xFF140D26) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF1A1230)
    val subTextColor = if (isDarkMode) Color(0xFFB8A9D9) else Color(0xFF6B5E86)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bgColor,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .then(
                        Modifier.then(
                            androidx.compose.ui.Modifier
                        )
                    )
            ) {
                Surface(
                    color = if (isDarkMode) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(2.dp),
                    modifier = Modifier.matchParentSize()
                ) {}
            }
        },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.testTag("chat_theme_scope_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Apply theme",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = textColor,
                modifier = Modifier.testTag("chat_theme_scope_title")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Choose who sees \"$themeName\" in this chat",
                fontSize = 13.5.sp,
                color = subTextColor
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Option 1: Apply for me
            ThemeScopeOptionCard(
                icon = Icons.Filled.Person,
                title = "Apply for me",
                subtitle = "Only visible on your device in this chat",
                isDarkMode = isDarkMode,
                onClick = onApplyForMe,
                testTag = "chat_theme_scope_for_me_button"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Option 2: Apply for everyone
            ThemeScopeOptionCard(
                icon = Icons.Filled.Group,
                title = "Apply for everyone",
                subtitle = "Both of you will see this theme in this chat",
                isDarkMode = isDarkMode,
                isLoading = isApplyingEveryone,
                onClick = {
                    if (!isApplyingEveryone) {
                        onApplyForEveryone()
                    }
                },
                testTag = "chat_theme_scope_for_everyone_button"
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ThemeScopeOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDarkMode: Boolean,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val cardBg = if (isDarkMode) Color(0xFF20153B) else Color(0xFFF7F4FD)
    val borderColor = if (isDarkMode) Color(0xFF3B2A63) else Color(0xFFE2D6F6)
    val titleColor = if (isDarkMode) Color.White else Color(0xFF1E1338)
    val subColor = if (isDarkMode) Color(0xFFB5A4D8) else Color(0xFF6B5C87)

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Surface(
                color = DeepPurplePrimary.copy(alpha = if (isDarkMode) 0.35f else 0.14f),
                shape = CircleShape,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isDarkMode) Color(0xFFD6BBFC) else DeepPurplePrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = subColor,
                    lineHeight = 16.sp
                )
            }

            if (isLoading) {
                Spacer(modifier = Modifier.width(8.dp))
                CircularProgressIndicator(
                    color = DeepPurplePrimary,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
