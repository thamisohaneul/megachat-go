package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

data class VoiceNoteRecordingResult(
    val file: File,
    val durationSeconds: Int,
    val waveformCsv: String
)

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L
    private var pausedAccumulatedMs: Long = 0L
    private var pauseStartedAtMs: Long = 0L
    private val rawSamples = mutableListOf<Float>()
    @Volatile
    private var isActive: Boolean = false
    @Volatile
    private var isPausedState: Boolean = false

    fun isRecording(): Boolean = isActive

    fun isPaused(): Boolean = isPausedState

    fun start(): Boolean {
        if (isActive) return true
        return try {
            val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
            val file = File(dir, "vn_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setAudioChannels(1)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            outputFile = file
            rawSamples.clear()
            startTimeMs = System.currentTimeMillis()
            pausedAccumulatedMs = 0L
            pauseStartedAtMs = 0L
            isPausedState = false
            isActive = true
            true
        } catch (e: Exception) {
            Log.e("VoiceNoteRecorder", "Failed to start MediaRecorder: ${e.message}", e)
            cleanupInternal(deleteFile = true)
            false
        }
    }

    fun pause(): Boolean {
        if (!isActive || isPausedState) return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                recorder?.pause()
            }
            pauseStartedAtMs = System.currentTimeMillis()
            isPausedState = true
            true
        }.getOrElse { e ->
            Log.w("VoiceNoteRecorder", "pause() failed: ${e.message}")
            false
        }
    }

    fun resume(): Boolean {
        if (!isActive || !isPausedState) return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                recorder?.resume()
            }
            if (pauseStartedAtMs > 0L) {
                pausedAccumulatedMs += (System.currentTimeMillis() - pauseStartedAtMs).coerceAtLeast(0L)
            }
            pauseStartedAtMs = 0L
            isPausedState = false
            true
        }.getOrElse { e ->
            Log.w("VoiceNoteRecorder", "resume() failed: ${e.message}")
            false
        }
    }

    fun sampleAmplitude(): Float {
        if (!isActive) return 0.15f
        if (isPausedState) {
            return synchronized(rawSamples) { rawSamples.lastOrNull() ?: 0.15f }
        }
        val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
        // Normalize 16-bit MediaRecorder amplitude into [0.14f, 1.0f]
        val normalized = ((amp.toFloat() / 16000f).coerceIn(0f, 1f) * 0.86f + 0.14f)
            .coerceIn(0.14f, 1.0f)
        synchronized(rawSamples) {
            rawSamples.add(normalized)
        }
        return normalized
    }

    fun elapsedSeconds(): Int {
        val ms = elapsedMillis()
        if (ms <= 0L) return 0
        return (ms / 1000L).toInt().coerceAtLeast(0)
    }

    fun elapsedMillis(): Long {
        if (!isActive || startTimeMs <= 0L) return 0L
        val now = if (isPausedState && pauseStartedAtMs > 0L) pauseStartedAtMs else System.currentTimeMillis()
        return (now - startTimeMs - pausedAccumulatedMs).coerceAtLeast(0L)
    }

    fun stopAndFinalize(): VoiceNoteRecordingResult? {
        if (!isActive) return null
        val elapsedMs = elapsedMillis()
        val file = outputFile
        isActive = false
        isPausedState = false
        pauseStartedAtMs = 0L
        pausedAccumulatedMs = 0L
        try {
            recorder?.stop()
        } catch (e: Exception) {
            Log.w("VoiceNoteRecorder", "stop() ignored: ${e.message}")
        }
        try {
            recorder?.reset()
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        outputFile = null

        if (file == null || !file.exists() || file.length() <= 0L || elapsedMs < 450L) {
            runCatching { file?.delete() }
            return null
        }

        val durationSec = ((elapsedMs + 499L) / 1000L).toInt().coerceAtLeast(1)
        val waveformCsv = buildWaveformCsv()
        return VoiceNoteRecordingResult(
            file = file,
            durationSeconds = durationSec,
            waveformCsv = waveformCsv
        )
    }

    fun cancelAndDelete() {
        isActive = false
        isPausedState = false
        cleanupInternal(deleteFile = true)
    }

    private fun cleanupInternal(deleteFile: Boolean) {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.reset()
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        if (deleteFile) {
            runCatching { outputFile?.delete() }
        }
        outputFile = null
        synchronized(rawSamples) { rawSamples.clear() }
        startTimeMs = 0L
        pausedAccumulatedMs = 0L
        pauseStartedAtMs = 0L
        isPausedState = false
    }

    private fun buildWaveformCsv(targetBars: Int = 28): String {
        val snapshot = synchronized(rawSamples) { rawSamples.toList() }
        val resampled = downsampleWaveform(snapshot, targetBars)
        return resampled.joinToString(",") { value ->
            ((value * 100f).roundToInt() / 100f).toString()
        }
    }
}

fun formatVoiceDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

fun downsampleWaveform(samples: List<Float>, targetCount: Int = 28): List<Float> {
    if (samples.isEmpty()) {
        return List(targetCount) { idx ->
            val pattern = floatArrayOf(0.28f, 0.55f, 0.82f, 0.45f, 0.92f, 0.64f, 0.35f, 0.76f)
            pattern[idx % pattern.size]
        }
    }
    if (samples.size <= targetCount) {
        return List(targetCount) { i ->
            val srcIdx = (i.toFloat() / targetCount.coerceAtLeast(1) * samples.size).toInt()
                .coerceIn(0, samples.lastIndex)
            samples[srcIdx].coerceIn(0.14f, 1.0f)
        }
    }
    val step = samples.size.toFloat() / targetCount.toFloat()
    return List(targetCount) { i ->
        val start = (i * step).toInt().coerceIn(0, samples.lastIndex)
        val end = ((i + 1) * step).toInt().coerceIn(start + 1, samples.size)
        var peak = 0.14f
        for (j in start until end) {
            if (samples[j] > peak) peak = samples[j]
        }
        peak.coerceIn(0.14f, 1.0f)
    }
}

fun parseVoiceWaveform(csv: String?, targetBars: Int = 28): List<Float> {
    if (csv.isNullOrBlank()) return downsampleWaveform(emptyList(), targetBars)
    val parsed = csv.split(",")
        .mapNotNull { it.trim().toFloatOrNull()?.coerceIn(0.14f, 1.0f) }
    return downsampleWaveform(parsed, targetBars)
}
