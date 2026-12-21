package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.CallDirectionKind
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MissedCallRed
import java.util.Locale

fun formatCallDurationMmSs(durationSeconds: Int): String {
    val safe = durationSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

/**
 * Crisp WhatsApp-style vector call icon with directional arrow indicator (no emojis).
 * Outgoing = Deep Purple + arrow up-right.
 * Incoming = Deep Purple + arrow down-left.
 * Missed = Red + bounce missed arrow.
 * Active = Deep Purple (or white on Deep Purple banner) voice/video icon.
 */
@Composable
fun CallDirectionVectorIcon(
    isVideo: Boolean,
    direction: CallDirectionKind,
    modifier: Modifier = Modifier,
    iconSize: Dp = 16.dp,
    tintOverride: Color? = null
) {
    val effectiveTint = tintOverride ?: when (direction) {
        CallDirectionKind.MISSED -> MissedCallRed
        else -> DeepPurplePrimary
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.testTag("call_vector_icon_${if (isVideo) "video" else "voice"}_${direction.name.lowercase(Locale.US)}")
    ) {
        Icon(
            imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Call,
            contentDescription = when (direction) {
                CallDirectionKind.MISSED -> if (isVideo) "Missed video call" else "Missed voice call"
                CallDirectionKind.OUTGOING -> if (isVideo) "Outgoing video call" else "Outgoing voice call"
                CallDirectionKind.INCOMING -> if (isVideo) "Incoming video call" else "Incoming voice call"
                CallDirectionKind.ACTIVE -> if (isVideo) "Active video call" else "Active voice call"
            },
            tint = effectiveTint,
            modifier = Modifier.size(iconSize)
        )
        if (direction != CallDirectionKind.ACTIVE) {
            Spacer(modifier = Modifier.width(2.dp))
            val arrowSize = (iconSize.value * 0.68f).dp
            Canvas(modifier = Modifier.size(arrowSize)) {
                val w = size.width
                val h = size.height
                val strokeWidth = (w * 0.16f).coerceAtLeast(1.6f)
                when (direction) {
                    CallDirectionKind.OUTGOING -> {
                        // Diagonal arrow up-right
                        drawLine(
                            color = effectiveTint,
                            start = Offset(w * 0.15f, h * 0.85f),
                            end = Offset(w * 0.85f, h * 0.15f),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                        val head = Path().apply {
                            moveTo(w * 0.38f, h * 0.15f)
                            lineTo(w * 0.85f, h * 0.15f)
                            lineTo(w * 0.85f, h * 0.62f)
                        }
                        drawPath(
                            path = head,
                            color = effectiveTint,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    CallDirectionKind.INCOMING -> {
                        // Diagonal arrow down-left
                        drawLine(
                            color = effectiveTint,
                            start = Offset(w * 0.85f, h * 0.15f),
                            end = Offset(w * 0.15f, h * 0.85f),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                        val head = Path().apply {
                            moveTo(w * 0.15f, h * 0.38f)
                            lineTo(w * 0.15f, h * 0.85f)
                            lineTo(w * 0.62f, h * 0.85f)
                        }
                        drawPath(
                            path = head,
                            color = effectiveTint,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    CallDirectionKind.MISSED -> {
                        // V-shaped WhatsApp missed call bounce arrow
                        val bounce = Path().apply {
                            moveTo(w * 0.12f, h * 0.32f)
                            lineTo(w * 0.50f, h * 0.72f)
                            lineTo(w * 0.88f, h * 0.25f)
                        }
                        drawPath(
                            path = bounce,
                            color = effectiveTint,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        val head = Path().apply {
                            moveTo(w * 0.55f, h * 0.25f)
                            lineTo(w * 0.88f, h * 0.25f)
                            lineTo(w * 0.88f, h * 0.58f)
                        }
                        drawPath(
                            path = head,
                            color = effectiveTint,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    CallDirectionKind.ACTIVE -> Unit
                }
            }
        }
    }
}
