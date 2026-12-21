package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

object MegaHaptics {
    fun lightImpact(context: Context, view: View? = null) {
        triggerOneShot(context = context, view = view, durationMs = 18L, amplitude = 85, fallbackConstant = HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun mediumImpact(context: Context, view: View? = null) {
        triggerOneShot(context = context, view = view, durationMs = 34L, amplitude = 155, fallbackConstant = HapticFeedbackConstants.CONTEXT_CLICK)
    }

    @Suppress("DEPRECATION")
    private fun triggerOneShot(
        context: Context,
        view: View?,
        durationMs: Long,
        amplitude: Int,
        fallbackConstant: Int
    ) {
        val vibrated = runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
                } else {
                    vibrator.vibrate(durationMs)
                }
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (!vibrated) {
            runCatching { view?.performHapticFeedback(fallbackConstant) }
        } else {
            runCatching { view?.performHapticFeedback(fallbackConstant) }
        }
    }
}
