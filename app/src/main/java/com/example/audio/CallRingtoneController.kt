package com.example.audio

import android.content.Context

/**
 * Ringtone Controller.
 * Per spec, incoming call ringtone is played strictly and exclusively by the
 * Android Notification Channel ("megachat_calls"), preventing double 2x ringtone playback.
 */
object CallRingtoneController {
    fun isRinging(): Boolean = false

    @Synchronized
    fun start(context: Context) {
        // Disabled per spec: Ringtone is played exclusively by notification channel sound
    }

    @Synchronized
    fun stop() {
        WhatsAppCallAudioHelper.stopOutgoingRinging()
    }
}

