package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * Generates exact WhatsApp-style synthesized call sounds:
 * 1. Outgoing ringing: periodic dual-tone ring (440Hz + 480Hz) cadence
 * 2. Call ending: iconic WhatsApp "tu-tu" two-tone beep (480Hz / 420Hz)
 */
object WhatsAppCallAudioHelper {
    private const val TAG = "WhatsAppCallAudio"
    private const val SAMPLE_RATE = 44100

    @Volatile
    private var outgoingRingingJob: Job? = null

    /**
     * Starts the periodic WhatsApp outgoing calling ringtone.
     */
    @Synchronized
    fun startOutgoingRinging() {
        stopOutgoingRinging()
        outgoingRingingJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                // Cadence: Beep 400ms -> Pause 200ms -> Beep 400ms -> Pause 2000ms
                val tone1 = generateDualTonePcm(440.0, 480.0, 400)
                val tone2 = generateDualTonePcm(440.0, 480.0, 400)

                while (isActive) {
                    playPcmChunk(tone1, streamType = AudioManager.STREAM_VOICE_CALL)
                    if (!isActive) break
                    delay(200)
                    if (!isActive) break
                    playPcmChunk(tone2, streamType = AudioManager.STREAM_VOICE_CALL)
                    if (!isActive) break
                    delay(2000)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Outgoing ringing stopped or interrupted: ${e.message}")
            }
        }
    }

    /**
     * Stops outgoing ringing immediately.
     */
    @Synchronized
    fun stopOutgoingRinging() {
        outgoingRingingJob?.cancel()
        outgoingRingingJob = null
    }

    /**
     * Plays the iconic WhatsApp call end sound ("tu-tu" two descending beeps) using
     * notification-event audio usage so it never pulls AudioManager back into in-call mode.
     */
    fun playCallEndSound() {
        stopOutgoingRinging()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Tone 1: 480Hz for 110ms
                val beep1 = generateSineWavePcm(480.0, 110)
                // Tone 2: 420Hz for 160ms
                val beep2 = generateSineWavePcm(420.0, 160)

                playPcmChunk(
                    pcmData = beep1,
                    streamType = AudioManager.STREAM_NOTIFICATION,
                    audioUsage = AudioAttributes.USAGE_NOTIFICATION_EVENT,
                    audioContentType = AudioAttributes.CONTENT_TYPE_SONIFICATION
                )
                delay(70)
                playPcmChunk(
                    pcmData = beep2,
                    streamType = AudioManager.STREAM_NOTIFICATION,
                    audioUsage = AudioAttributes.USAGE_NOTIFICATION_EVENT,
                    audioContentType = AudioAttributes.CONTENT_TYPE_SONIFICATION
                )
            } catch (e: Exception) {
                Log.w(TAG, "Call end sound error: ${e.message}")
            }
        }
    }

    private fun generateSineWavePcm(freqHz: Double, durationMs: Int): ShortArray {
        val numSamples = (SAMPLE_RATE * (durationMs / 1000.0)).toInt()
        val samples = ShortArray(numSamples)
        val rampSamples = (SAMPLE_RATE * 0.012).toInt().coerceAtMost(numSamples / 4) // 12ms anti-click ramp

        for (i in 0 until numSamples) {
            val angle = 2.0 * Math.PI * i * freqHz / SAMPLE_RATE
            var amp = sin(angle)
            // Linear fade in / fade out to avoid clicks
            if (i < rampSamples) {
                amp *= (i.toDouble() / rampSamples)
            } else if (i > numSamples - rampSamples) {
                amp *= ((numSamples - i).toDouble() / rampSamples)
            }
            samples[i] = (amp * 26000.0).toInt().toShort()
        }
        return samples
    }

    private fun generateDualTonePcm(freq1: Double, freq2: Double, durationMs: Int): ShortArray {
        val numSamples = (SAMPLE_RATE * (durationMs / 1000.0)).toInt()
        val samples = ShortArray(numSamples)
        val rampSamples = (SAMPLE_RATE * 0.015).toInt().coerceAtMost(numSamples / 4)

        for (i in 0 until numSamples) {
            val angle1 = 2.0 * Math.PI * i * freq1 / SAMPLE_RATE
            val angle2 = 2.0 * Math.PI * i * freq2 / SAMPLE_RATE
            var amp = (sin(angle1) + sin(angle2)) * 0.5
            if (i < rampSamples) {
                amp *= (i.toDouble() / rampSamples)
            } else if (i > numSamples - rampSamples) {
                amp *= ((numSamples - i).toDouble() / rampSamples)
            }
            samples[i] = (amp * 24000.0).toInt().toShort()
        }
        return samples
    }

    private fun playPcmChunk(
        pcmData: ShortArray,
        streamType: Int,
        audioUsage: Int = AudioAttributes.USAGE_VOICE_COMMUNICATION,
        audioContentType: Int = AudioAttributes.CONTENT_TYPE_SPEECH
    ) {
        val bufferSize = pcmData.size * 2
        var track: AudioTrack? = null
        try {
            track = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(audioUsage)
                            .setContentType(audioContentType)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                AudioTrack(
                    streamType,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                    AudioTrack.MODE_STATIC
                )
            }
            track.write(pcmData, 0, pcmData.size)
            track.play()
            val durationMs = (pcmData.size.toDouble() / SAMPLE_RATE * 1000.0).toLong()
            Thread.sleep(durationMs)
        } catch (_: Exception) {
        } finally {
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }
}
