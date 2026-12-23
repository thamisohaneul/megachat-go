package com.example.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.composed
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

/**
 * Shortest safe long-press threshold for chat bubbles and announcement bubbles (~250ms).
 * Fires immediately while the finger is still down with haptic feedback, without triggering
 * on normal taps, scrolling, or swipe-to-reply drags.
 */
const val CHAT_BUBBLE_LONG_PRESS_TIMEOUT_MS = 250L

fun Modifier.sensitiveBubbleGestures(
    key: Any? = Unit,
    enabled: Boolean = true,
    timeoutMs: Long = CHAT_BUBBLE_LONG_PRESS_TIMEOUT_MS,
    onClick: (() -> Unit)? = null,
    onDoubleTap: (() -> Unit)? = null,
    onLongPress: () -> Unit
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    if (!enabled) return@composed this

    var lastTapTimeMs = 0L

    this.pointerInput(key, enabled, timeoutMs) {
        val touchSlop = viewConfiguration.touchSlop
        val doubleTapTimeoutMs = viewConfiguration.doubleTapTimeoutMillis
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val startPos = down.position
            var cancelledByMove = false
            var liftedEarly = false

            val releasedEvent = withTimeoutOrNull(timeoutMs) {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull null
                    if (change.isConsumed) {
                        cancelledByMove = true
                        return@withTimeoutOrNull null
                    }
                    val dx = abs(change.position.x - startPos.x)
                    val dy = abs(change.position.y - startPos.y)
                    val delta = change.positionChange()
                    if (dx > touchSlop || dy > touchSlop || delta.getDistance() > touchSlop) {
                        cancelledByMove = true
                        return@withTimeoutOrNull null
                    }
                    if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                        liftedEarly = true
                        return@withTimeoutOrNull change
                    }
                }
            }

            if (!cancelledByMove && !liftedEarly && releasedEvent == null) {
                // Held still for timeoutMs -> fire haptic + long-press immediately (no waiting for lift)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongPress()
                // Consume remaining events until pointer lifts so release doesn't trigger click
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Main)
                    ev.changes.forEach { it.consume() }
                    if (ev.changes.none { it.pressed }) break
                }
            } else if (liftedEarly && releasedEvent != null && !cancelledByMove) {
                val now = System.currentTimeMillis()
                if (onDoubleTap != null && (now - lastTapTimeMs) in 40L..doubleTapTimeoutMs) {
                    lastTapTimeMs = 0L
                    onDoubleTap()
                } else {
                    lastTapTimeMs = now
                    onClick?.invoke()
                }
            }
        }
    }
}
