package com.example.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Codec
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.EncoderSelector
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.google.common.collect.ImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pre-upload media processor used ONLY for ImageKit-migrated surfaces
 * (chats, posts, Waves, official announcements).
 *
 * Stories, profile pictures, and all Supabase Storage uploads bypass CloudinaryHelper
 * and are completely untouched by this processor.
 */
object ImageKitMediaProcessor {

    const val TAG_MEDIA_TRIM = "MEDIA_TRIM"
    const val TAG_MEDIA_COMPRESS = "MEDIA_COMPRESS"

    const val IMAGE_MAX_LONGEST_SIDE = 1280
    const val IMAGE_FALLBACK_MAX_SIDE = 640
    const val IMAGE_TARGET_BYTES = 500L * 1024L // 500 KB
    const val IMAGE_HARD_CAP_BYTES = 5L * 1024L * 1024L // 5 MB (GIF & raw fallback cap)
    val IMAGE_QUALITY_STEPS = intArrayOf(82, 78, 74, 70, 65)

    const val CHAT_POST_MAX_VIDEO_MS = 300_000L // 5:00
    const val CHAT_POST_LONG_VIDEO_THRESHOLD_MS = 60_000L // 1:00
    const val CHAT_POST_MAX_VIDEO_BYTES = 30L * 1024L * 1024L // 30 MB
    const val WAVE_MAX_VIDEO_MS = 60_000L // 60s
    const val WAVE_MAX_VIDEO_BYTES = 25L * 1024L * 1024L // 25 MB

    const val VOICE_MAX_DURATION_MS = 300_000L // 5:00
    const val VOICE_TARGET_BITRATE_BPS = 32_000
    const val VOICE_SKIP_MAX_BITRATE_BPS = 40_000
    const val VOICE_HARD_CAP_BYTES = 10L * 1024L * 1024L // 10 MB

    enum class Surface {
        CHAT_OR_POST,
        WAVE
    }

    enum class UploadStage {
        IDLE,
        TRIMMING,
        COMPRESSING,
        UPLOADING
    }

    data class StageState(
        val stage: UploadStage = UploadStage.IDLE,
        val progressPct: Int = 0,
        val key: String? = null
    )

    data class ProcessedImage(
        val file: File,
        val mimeType: String,
        val extension: String,
        val width: Int,
        val height: Int,
        val originalSizeBytes: Long,
        val finalSizeBytes: Long,
        val fallbackReason: String? = null,
        val tempFilesToCleanup: List<File> = listOf(file)
    )

    data class ProcessedVideo(
        val file: File,
        val mimeType: String,
        val extension: String,
        val originalDurationMs: Long,
        val trimmedDurationMs: Long,
        val finalDurationMs: Long,
        val durationSeconds: Int,
        val originalSizeBytes: Long,
        val finalSizeBytes: Long,
        val width: Int,
        val height: Int,
        val wasTrimmed: Boolean,
        val fallbackReason: String? = null,
        val tempFilesToCleanup: List<File> = listOf(file)
    )

    data class ProcessedVoice(
        val file: File,
        val mimeType: String,
        val extension: String,
        val originalDurationMs: Long,
        val finalDurationMs: Long,
        val durationSeconds: Int,
        val originalSizeBytes: Long,
        val finalSizeBytes: Long,
        val wasTrimmed: Boolean,
        val fallbackReason: String? = null,
        val tempFilesToCleanup: List<File> = emptyList()
    )

    data class MediaMetadata(
        val durationMs: Long,
        val width: Int,
        val height: Int,
        val rotationDegrees: Int,
        val videoBitrateBps: Int = 0,
        val audioBitrateBps: Int = 0,
        val audioChannelCount: Int = 0,
        val audioCodecMime: String? = null,
        val hasVideoTrack: Boolean = true,
        val hasAudioTrack: Boolean = true
    )

    data class VideoEncodeSpec(
        val maxLongSide: Int,
        val maxShortSide: Int,
        val videoBitrateBps: Int,
        val audioBitrateBps: Int,
        val maxFps: Float = 30f,
        val preferSoftwareEncoder: Boolean = false
    )

    internal interface VideoBackend {
        fun probe(file: File): MediaMetadata?
        suspend fun losslessTrim(
            srcFile: File,
            outFile: File,
            maxDurationMs: Long,
            rotationDegrees: Int
        ): Boolean
        suspend fun transcodeVideo(
            context: Context,
            srcFile: File,
            outFile: File,
            spec: VideoEncodeSpec,
            clipEndMs: Long?,
            srcMeta: MediaMetadata,
            cancelKey: String?,
            onProgress: (Int) -> Unit
        ): Boolean
        suspend fun transcodeVoiceToMonoAac(
            context: Context,
            srcFile: File,
            outFile: File,
            bitrateBps: Int,
            clipEndMs: Long?,
            channelCount: Int,
            cancelKey: String?
        ): Boolean
    }

    internal interface FeedbackNotifier {
        fun showToast(context: Context, message: String)
    }

    private val defaultFeedbackNotifier = object : FeedbackNotifier {
        override fun showToast(context: Context, message: String) {
            Handler(Looper.getMainLooper()).post {
                runCatching {
                    Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    @Volatile
    internal var feedbackNotifier: FeedbackNotifier = defaultFeedbackNotifier

    private val androidVideoBackend: VideoBackend by lazy { AndroidVideoBackend() }

    @Volatile
    internal var videoBackend: VideoBackend = androidVideoBackend

    internal fun resetTestHooks() {
        videoBackend = androidVideoBackend
        feedbackNotifier = defaultFeedbackNotifier
        lastRejectReason = null
    }

    @Volatile
    var lastRejectReason: String? = null
        private set

    // Single media queue so multiple attachments don't run concurrent transcodes and OOM.
    private val mediaQueueMutex = Mutex()

    private val _stageState = MutableStateFlow(StageState())
    val stageState: StateFlow<StageState> = _stageState.asStateFlow()

    private val activeTransformers = ConcurrentHashMap<String, Transformer>()
    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val activeJobs = ConcurrentHashMap<String, Job>()

    internal fun updateStage(stage: UploadStage, progressPct: Int = 0, key: String? = null) {
        _stageState.value = StageState(
            stage = stage,
            progressPct = progressPct.coerceIn(0, 100),
            key = key
        )
    }

    internal fun registerCall(key: String?, call: Call) {
        if (!key.isNullOrBlank()) {
            activeCalls[key] = call
        }
    }

    internal fun unregisterCall(key: String?) {
        if (!key.isNullOrBlank()) {
            activeCalls.remove(key)
        }
    }

    fun cancelUpload(key: String? = null) {
        val mainHandler = Handler(Looper.getMainLooper())
        if (key.isNullOrBlank()) {
            activeCalls.values.toList().forEach { runCatching { it.cancel() } }
            activeCalls.clear()
            activeTransformers.values.toList().forEach { t ->
                mainHandler.post { runCatching { t.cancel() } }
            }
            activeTransformers.clear()
            activeJobs.values.toList().forEach { runCatching { it.cancel() } }
            activeJobs.clear()
            updateStage(UploadStage.IDLE, 0, null)
        } else {
            activeCalls.remove(key)?.let { runCatching { it.cancel() } }
            activeTransformers.remove(key)?.let { t ->
                mainHandler.post { runCatching { t.cancel() } }
            }
            activeJobs.remove(key)?.let { runCatching { it.cancel() } }
            if (_stageState.value.key == key) {
                updateStage(UploadStage.IDLE, 0, null)
            }
        }
    }

    fun resolveSurface(folder: String): Surface {
        val clean = folder.trim().trim('/').lowercase()
        return when (clean) {
            "waves", "waves/voice", "wave_media", "megachat_waves" -> Surface.WAVE
            else -> Surface.CHAT_OR_POST
        }
    }

    internal fun computeTargetVideoSpec(
        surface: Surface,
        trimmedDurationMs: Long,
        isFallback480p: Boolean
    ): VideoEncodeSpec {
        val hardCap = if (surface == Surface.WAVE) WAVE_MAX_VIDEO_BYTES else CHAT_POST_MAX_VIDEO_BYTES
        val durSec = (trimmedDurationMs.coerceAtLeast(1000L) / 1000.0)
        if (isFallback480p) {
            val audioBps = 64_000
            val budgetBps = ((hardCap * 0.85 * 8.0) / durSec).toLong()
            val videoBps = min(450_000L, max(160_000L, budgetBps - audioBps)).toInt()
            return VideoEncodeSpec(
                maxLongSide = 854,
                maxShortSide = 480,
                videoBitrateBps = videoBps,
                audioBitrateBps = audioBps,
                maxFps = 30f,
                preferSoftwareEncoder = true
            )
        }

        return when {
            surface == Surface.WAVE -> {
                val audioBps = 96_000
                val budgetBps = ((hardCap * 0.90 * 8.0) / durSec).toLong()
                val videoBps = min(1_500_000L, max(250_000L, budgetBps - audioBps)).toInt()
                VideoEncodeSpec(
                    maxLongSide = 1280,
                    maxShortSide = 720,
                    videoBitrateBps = videoBps,
                    audioBitrateBps = audioBps,
                    maxFps = 30f,
                    preferSoftwareEncoder = false
                )
            }
            trimmedDurationMs > CHAT_POST_LONG_VIDEO_THRESHOLD_MS -> {
                val audioBps = 64_000
                val budgetBps = ((hardCap * 0.90 * 8.0) / durSec).toLong()
                val videoBps = min(700_000L, max(220_000L, budgetBps - audioBps)).toInt()
                VideoEncodeSpec(
                    maxLongSide = 960,
                    maxShortSide = 540,
                    videoBitrateBps = videoBps,
                    audioBitrateBps = audioBps,
                    maxFps = 30f,
                    preferSoftwareEncoder = false
                )
            }
            else -> {
                val audioBps = 96_000
                val budgetBps = ((hardCap * 0.90 * 8.0) / durSec).toLong()
                val videoBps = min(1_200_000L, max(250_000L, budgetBps - audioBps)).toInt()
                VideoEncodeSpec(
                    maxLongSide = 1280,
                    maxShortSide = 720,
                    videoBitrateBps = videoBps,
                    audioBitrateBps = audioBps,
                    maxFps = 30f,
                    preferSoftwareEncoder = false
                )
            }
        }
    }

    internal fun computeTargetDimensions(
        displayWidth: Int,
        displayHeight: Int,
        maxLongSide: Int,
        maxShortSide: Int
    ): Pair<Int, Int>? {
        if (displayWidth <= 0 || displayHeight <= 0) return null
        val origLong = max(displayWidth, displayHeight)
        val origShort = min(displayWidth, displayHeight)
        if (origLong <= maxLongSide && origShort <= maxShortSide) {
            return null // Never upscale
        }
        val scale = min(
            1f,
            min(maxLongSide.toFloat() / origLong.toFloat(), maxShortSide.toFloat() / origShort.toFloat())
        )
        val targetW = ((displayWidth * scale).toInt() and 1.inv()).coerceAtLeast(16)
        val targetH = ((displayHeight * scale).toInt() and 1.inv()).coerceAtLeast(16)
        return targetW to targetH
    }

    // ==================== IMAGE PIPELINE ====================

    suspend fun processImage(
        context: Context,
        uri: Uri,
        cancelKey: String? = null,
        compressForDataSaver: Boolean = false,
        onStageProgress: ((UploadStage, Int) -> Unit)? = null
    ): ProcessedImage? = withContext(Dispatchers.IO) {
        lastRejectReason = null
        mediaQueueMutex.withLock {
            val job = coroutineContext[Job]
            if (!cancelKey.isNullOrBlank() && job != null) activeJobs[cancelKey] = job
            val workDir = File(context.cacheDir, "ik_media_tmp").apply { mkdirs() }
            val srcFile = File(workDir, "img_src_${System.currentTimeMillis()}_${(1000..9999).random()}")
            var cleanupSrc = true
            try {
                updateStage(UploadStage.COMPRESSING, 5, cancelKey)
                onStageProgress?.invoke(UploadStage.COMPRESSING, 5)

                if (!copyUriToFile(context, uri, srcFile) || !srcFile.exists() || srcFile.length() <= 0L) {
                    lastRejectReason = "unreadable_image"
                    feedbackNotifier.showToast(context, "Could not read selected image.")
                    Log.w(TAG_MEDIA_COMPRESS, "kind=image status=rejected reason=unreadable_or_empty")
                    return@withContext null
                }

                val origSize = srcFile.length()
                val header = ByteArray(16)
                val headerLen = FileInputStream(srcFile).use { it.read(header) }
                val resolverMime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase()

                // 1. GIF policy: upload original only if < 5 MB, else friendly reject
                if (isGifHeader(header, headerLen) || resolverMime.contains("gif")) {
                    if (origSize >= IMAGE_HARD_CAP_BYTES) {
                        lastRejectReason = "gif_too_large"
                        feedbackNotifier.showToast(context, "GIF is too large (max 5 MB).")
                        Log.w(TAG_MEDIA_COMPRESS, "kind=image format=gif status=rejected origBytes=$origSize reason=over_5mb_cap")
                        return@withContext null
                    }
                    val outGif = File(workDir, "img_gif_${System.currentTimeMillis()}_${(1000..9999).random()}.gif")
                    srcFile.copyTo(outGif, overwrite = true)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    runCatching { BitmapFactory.decodeFile(outGif.absolutePath, bounds) }
                    Log.i(
                        TAG_MEDIA_COMPRESS,
                        "kind=image format=gif origBytes=$origSize finalBytes=${outGif.length()} dims=${bounds.outWidth.coerceAtLeast(0)}x${bounds.outHeight.coerceAtLeast(0)} fallback=none"
                    )
                    return@withContext ProcessedImage(
                        file = outGif,
                        mimeType = "image/gif",
                        extension = "gif",
                        width = bounds.outWidth.coerceAtLeast(0),
                        height = bounds.outHeight.coerceAtLeast(0),
                        originalSizeBytes = origSize,
                        finalSizeBytes = outGif.length(),
                        fallbackReason = null,
                        tempFilesToCleanup = listOf(outGif)
                    )
                }

                // 2. Inspect image bounds and header without loading full bitmap into memory
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                runCatching { BitmapFactory.decodeFile(srcFile.absolutePath, bounds) }
                val looksLikeImage = hasSupportedImageMagic(header, headerLen) ||
                    !bounds.outMimeType.isNullOrBlank()
                if (!looksLikeImage || bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    lastRejectReason = "corrupt_image"
                    feedbackNotifier.showToast(context, "Could not process this image. Please choose another.")
                    Log.w(TAG_MEDIA_COMPRESS, "kind=image status=rejected origBytes=$origSize reason=corrupt_or_invalid_bounds")
                    return@withContext null
                }

                val isPngSource = isPngHeader(header, headerLen) ||
                    resolverMime.contains("png") ||
                    (bounds.outMimeType?.lowercase()?.contains("png") == true)

                val orientation = runCatching {
                    ExifInterface(srcFile.absolutePath).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

                // Pass 1: standard compression (max 1280px, no upscale, EXIF applied & stripped, alpha-aware PNG/JPEG q82..65)
                val pass1 = runCatching {
                    compressBitmapFromFile(
                        srcFile = srcFile,
                        origWidth = bounds.outWidth,
                        origHeight = bounds.outHeight,
                        exifOrientation = orientation,
                        maxLongestSide = IMAGE_MAX_LONGEST_SIDE,
                        isPngSource = isPngSource,
                        qualitySteps = if (compressForDataSaver) intArrayOf(70, 65) else IMAGE_QUALITY_STEPS,
                        workDir = workDir
                    )
                }.getOrNull()

                if (pass1 != null) {
                    updateStage(UploadStage.COMPRESSING, 100, cancelKey)
                    onStageProgress?.invoke(UploadStage.COMPRESSING, 100)
                    Log.i(
                        TAG_MEDIA_COMPRESS,
                        "kind=image format=${pass1.extension} origBytes=$origSize origDims=${bounds.outWidth}x${bounds.outHeight} " +
                            "finalBytes=${pass1.finalSizeBytes} finalDims=${pass1.width}x${pass1.height} exifStripped=true fallback=none"
                    )
                    return@withContext pass1.copy(originalSizeBytes = origSize)
                }

                // Fallback 1: sampled half-size decode (<= 640px) at JPEG quality 75
                val fallback1 = runCatching {
                    compressBitmapFromFile(
                        srcFile = srcFile,
                        origWidth = bounds.outWidth,
                        origHeight = bounds.outHeight,
                        exifOrientation = orientation,
                        maxLongestSide = IMAGE_FALLBACK_MAX_SIDE,
                        isPngSource = false,
                        qualitySteps = intArrayOf(75),
                        workDir = workDir
                    )
                }.getOrNull()

                if (fallback1 != null) {
                    updateStage(UploadStage.COMPRESSING, 100, cancelKey)
                    onStageProgress?.invoke(UploadStage.COMPRESSING, 100)
                    Log.w(
                        TAG_MEDIA_COMPRESS,
                        "kind=image format=jpg origBytes=$origSize origDims=${bounds.outWidth}x${bounds.outHeight} " +
                            "finalBytes=${fallback1.finalSizeBytes} finalDims=${fallback1.width}x${fallback1.height} fallback=half_size_q75"
                    )
                    return@withContext fallback1.copy(originalSizeBytes = origSize, fallbackReason = "half_size_q75")
                }

                // Fallback 2: readable original under 5 MB
                if (origSize < IMAGE_HARD_CAP_BYTES) {
                    val mime = bounds.outMimeType?.takeIf { it.isNotBlank() } ?: resolverMime.ifBlank { "image/jpeg" }
                    val ext = when {
                        mime.contains("png") -> "png"
                        mime.contains("webp") -> "webp"
                        else -> "jpg"
                    }
                    val rawOut = File(workDir, "img_raw_${System.currentTimeMillis()}_${(1000..9999).random()}.$ext")
                    if (srcFile.renameTo(rawOut)) {
                        cleanupSrc = false
                    } else {
                        srcFile.copyTo(rawOut, overwrite = true)
                    }
                    Log.w(
                        TAG_MEDIA_COMPRESS,
                        "kind=image format=$ext origBytes=$origSize finalBytes=${rawOut.length()} fallback=original_under_5mb"
                    )
                    return@withContext ProcessedImage(
                        file = rawOut,
                        mimeType = mime,
                        extension = ext,
                        width = bounds.outWidth,
                        height = bounds.outHeight,
                        originalSizeBytes = origSize,
                        finalSizeBytes = rawOut.length(),
                        fallbackReason = "original_under_5mb",
                        tempFilesToCleanup = listOf(rawOut)
                    )
                }

                lastRejectReason = "image_over_5mb_uncompressible"
                feedbackNotifier.showToast(context, "Image could not be compressed under 5 MB.")
                Log.w(TAG_MEDIA_COMPRESS, "kind=image status=rejected origBytes=$origSize reason=over_5mb_after_fallbacks")
                null
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                lastRejectReason = "image_exception_${e.javaClass.simpleName}"
                feedbackNotifier.showToast(context, "Could not process this image.")
                Log.e(TAG_MEDIA_COMPRESS, "kind=image status=failed err=${e.message}", e)
                null
            } finally {
                if (!cancelKey.isNullOrBlank()) activeJobs.remove(cancelKey)
                if (cleanupSrc) srcFile.delete()
            }
        }
    }

    private fun compressBitmapFromFile(
        srcFile: File,
        origWidth: Int,
        origHeight: Int,
        exifOrientation: Int,
        maxLongestSide: Int,
        isPngSource: Boolean,
        qualitySteps: IntArray,
        workDir: File
    ): ProcessedImage? {
        var decoded: Bitmap? = null
        var oriented: Bitmap? = null
        var resized: Bitmap? = null
        try {
            val swapped = exifOrientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                exifOrientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                exifOrientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                exifOrientation == ExifInterface.ORIENTATION_TRANSVERSE
            val effectiveW = if (swapped) origHeight else origWidth
            val effectiveH = if (swapped) origWidth else origHeight
            val effectiveMax = max(effectiveW, effectiveH)

            var sampleSize = 1
            while ((effectiveMax / (sampleSize * 2)) >= maxLongestSide) {
                sampleSize *= 2
            }

            var attemptSample = sampleSize
            for (decodeTry in 0..2) {
                try {
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = attemptSample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    decoded = BitmapFactory.decodeFile(srcFile.absolutePath, opts)
                    if (decoded != null) break
                } catch (_: OutOfMemoryError) {
                    attemptSample *= 2
                }
            }
            val base = decoded ?: return null

            val matrix = buildExifMatrix(exifOrientation)
            oriented = if (!matrix.isIdentity) {
                Bitmap.createBitmap(base, 0, 0, base.width, base.height, matrix, true).also {
                    if (it !== base) base.recycle()
                }
            } else {
                base
            }

            val keepPng = isPngSource && bitmapHasTransparency(oriented)

            val curW = oriented.width
            val curH = oriented.height
            val curLongest = max(curW, curH)
            resized = if (curLongest > maxLongestSide && curW > 0 && curH > 0) {
                val scale = maxLongestSide.toFloat() / curLongest.toFloat()
                val targetW = (curW * scale).roundToInt().coerceAtLeast(1)
                val targetH = (curH * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
                    if (it !== oriented) oriented.recycle()
                }
            } else {
                oriented // Never upscale
            }

            return if (keepPng) {
                val outPng = File(workDir, "img_cmp_${System.currentTimeMillis()}_${(1000..9999).random()}.png")
                FileOutputStream(outPng).use { fos ->
                    if (!resized.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                        throw IllegalStateException("PNG compress returned false")
                    }
                    fos.flush()
                }
                if (!outPng.exists() || outPng.length() <= 0L) {
                    outPng.delete()
                    return null
                }
                ProcessedImage(
                    file = outPng,
                    mimeType = "image/png",
                    extension = "png",
                    width = resized.width,
                    height = resized.height,
                    originalSizeBytes = srcFile.length(),
                    finalSizeBytes = outPng.length(),
                    tempFilesToCleanup = listOf(outPng)
                )
            } else {
                // Convert opaque PNG or JPEG/WebP/HEIC to stripped JPEG using quality ladder 82/78/74/70/65
                var chosenBytes: ByteArray? = null
                for (q in qualitySteps) {
                    val baos = ByteArrayOutputStream()
                    val ok = resized.compress(Bitmap.CompressFormat.JPEG, q, baos)
                    if (!ok) continue
                    val candidate = baos.toByteArray()
                    chosenBytes = candidate
                    if (candidate.size <= IMAGE_TARGET_BYTES) {
                        break
                    }
                }
                val finalBytes = chosenBytes?.takeIf { it.isNotEmpty() } ?: return null
                val outJpg = File(workDir, "img_cmp_${System.currentTimeMillis()}_${(1000..9999).random()}.jpg")
                FileOutputStream(outJpg).use { fos ->
                    fos.write(finalBytes)
                    fos.flush()
                }
                ProcessedImage(
                    file = outJpg,
                    mimeType = "image/jpeg",
                    extension = "jpg",
                    width = resized.width,
                    height = resized.height,
                    originalSizeBytes = srcFile.length(),
                    finalSizeBytes = outJpg.length(),
                    tempFilesToCleanup = listOf(outJpg)
                )
            }
        } finally {
            runCatching {
                if (resized != null && resized !== oriented && !resized.isRecycled) resized.recycle()
                if (oriented != null && oriented !== decoded && !oriented.isRecycled) oriented.recycle()
                if (decoded != null && !decoded.isRecycled) decoded.recycle()
            }
        }
    }

    internal fun bitmapHasTransparency(bitmap: Bitmap): Boolean {
        if (bitmap.config == Bitmap.Config.RGB_565) return false
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return false
        val totalPixels = w.toLong() * h.toLong()
        val stepX = if (totalPixels <= 400_000L) 1 else max(1, w / 256)
        val stepY = if (totalPixels <= 400_000L) 1 else max(1, h / 256)
        val row = IntArray(w)
        var y = 0
        while (y < h) {
            bitmap.getPixels(row, 0, w, 0, y, w, 1)
            var x = 0
            while (x < w) {
                if (Color.alpha(row[x]) < 250) return true
                x += stepX
            }
            y += stepY
        }
        return false
    }

    private fun buildExifMatrix(orientation: Int): Matrix {
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                m.setRotate(90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> m.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                m.setRotate(-90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> m.setRotate(270f)
        }
        return m
    }

    private fun isGifHeader(bytes: ByteArray, len: Int): Boolean {
        if (len < 6) return false
        val sig = String(bytes, 0, 6, Charsets.US_ASCII)
        return sig == "GIF87a" || sig == "GIF89a"
    }

    private fun isPngHeader(bytes: ByteArray, len: Int): Boolean {
        if (len < 8) return false
        return (bytes[0].toInt() and 0xFF) == 0x89 &&
            bytes[1].toInt() == 'P'.code &&
            bytes[2].toInt() == 'N'.code &&
            bytes[3].toInt() == 'G'.code
    }

    private fun hasSupportedImageMagic(bytes: ByteArray, len: Int): Boolean {
        if (len < 4) return false
        if (isPngHeader(bytes, len) || isGifHeader(bytes, len)) return true
        // JPEG: FF D8
        if ((bytes[0].toInt() and 0xFF) == 0xFF && (bytes[1].toInt() and 0xFF) == 0xD8) return true
        // BMP: BM
        if (bytes[0].toInt() == 'B'.code && bytes[1].toInt() == 'M'.code) return true
        // WEBP: RIFF....WEBP
        if (len >= 12 &&
            bytes[0].toInt() == 'R'.code && bytes[1].toInt() == 'I'.code &&
            bytes[2].toInt() == 'F'.code && bytes[3].toInt() == 'F'.code &&
            bytes[8].toInt() == 'W'.code && bytes[9].toInt() == 'E'.code &&
            bytes[10].toInt() == 'B'.code && bytes[11].toInt() == 'P'.code
        ) return true
        // HEIC/AVIF ISO BMFF ftyp box
        if (len >= 12 &&
            bytes[4].toInt() == 'f'.code && bytes[5].toInt() == 't'.code &&
            bytes[6].toInt() == 'y'.code && bytes[7].toInt() == 'p'.code
        ) return true
        return false
    }

    // ==================== VIDEO PIPELINE ====================

    suspend fun processVideo(
        context: Context,
        uri: Uri,
        folder: String,
        cancelKey: String? = null,
        onStageProgress: ((UploadStage, Int) -> Unit)? = null
    ): ProcessedVideo? = withContext(Dispatchers.IO) {
        lastRejectReason = null
        mediaQueueMutex.withLock {
            val job = coroutineContext[Job]
            if (!cancelKey.isNullOrBlank() && job != null) activeJobs[cancelKey] = job
            val surface = resolveSurface(folder)
            val maxDurationMs = if (surface == Surface.WAVE) WAVE_MAX_VIDEO_MS else CHAT_POST_MAX_VIDEO_MS
            val hardCapBytes = if (surface == Surface.WAVE) WAVE_MAX_VIDEO_BYTES else CHAT_POST_MAX_VIDEO_BYTES

            val workDir = File(context.cacheDir, "ik_media_tmp").apply { mkdirs() }
            val tag = "${System.currentTimeMillis()}_${(1000..9999).random()}"
            val srcFile = File(workDir, "vid_src_$tag.mp4")
            val trimmedFile = File(workDir, "vid_trim_$tag.mp4")
            val compressedFile = File(workDir, "vid_cmp_$tag.mp4")
            val fallback480File = File(workDir, "vid_fb480_$tag.mp4")

            val keepFiles = mutableSetOf<File>()
            try {
                updateStage(UploadStage.TRIMMING, 0, cancelKey)
                onStageProgress?.invoke(UploadStage.TRIMMING, 0)

                if (!copyUriToFile(context, uri, srcFile) || !srcFile.exists() || srcFile.length() <= 0L) {
                    lastRejectReason = "unreadable_video"
                    feedbackNotifier.showToast(context, "Could not read selected video.")
                    Log.w(TAG_MEDIA_COMPRESS, "kind=video surface=$surface status=rejected reason=unreadable")
                    return@withContext null
                }

                val origSize = srcFile.length()
                val origMeta = videoBackend.probe(srcFile)
                if (origMeta == null || origMeta.durationMs <= 0L || !origMeta.hasVideoTrack) {
                    lastRejectReason = "corrupt_video"
                    feedbackNotifier.showToast(context, "Could not process this video. Please choose another.")
                    Log.w(TAG_MEDIA_COMPRESS, "kind=video surface=$surface status=rejected origBytes=$origSize reason=invalid_metadata")
                    return@withContext null
                }

                val origDurationMs = origMeta.durationMs
                val needsTrim = origDurationMs > maxDurationMs
                var workingFile = srcFile
                var workingMeta = origMeta
                var isVerifiedTrimmed = !needsTrim
                var trimMethod = "none"

                if (needsTrim) {
                    val toastMsg = if (surface == Surface.WAVE) {
                        "Video trimmed to 60 seconds"
                    } else {
                        "Video trimmed to first 5 minutes"
                    }
                    feedbackNotifier.showToast(context, toastMsg)

                    val losslessOk = try {
                        videoBackend.losslessTrim(
                            srcFile = srcFile,
                            outFile = trimmedFile,
                            maxDurationMs = maxDurationMs,
                            rotationDegrees = origMeta.rotationDegrees
                        )
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Exception) {
                        false
                    }

                    if (losslessOk && trimmedFile.exists() && trimmedFile.length() > 0L) {
                        val trimmedMeta = videoBackend.probe(trimmedFile)
                        if (trimmedMeta != null && trimmedMeta.durationMs in 500L..(maxDurationMs + 1_500L)) {
                            workingFile = trimmedFile
                            workingMeta = trimmedMeta
                            isVerifiedTrimmed = trimmedMeta.durationMs <= (maxDurationMs + 1_000L)
                            trimMethod = "lossless_muxer"
                        } else {
                            trimmedFile.delete()
                            trimMethod = "transformer_clip_pending"
                        }
                    } else {
                        trimmedFile.delete()
                        trimMethod = "transformer_clip_pending"
                    }

                    updateStage(UploadStage.TRIMMING, 100, cancelKey)
                    onStageProgress?.invoke(UploadStage.TRIMMING, 100)
                    Log.i(
                        TAG_MEDIA_TRIM,
                        "surface=$surface origDurationMs=$origDurationMs origBytes=$origSize " +
                            "trimmedDurationMs=${min(workingMeta.durationMs, maxDurationMs)} maxDurationMs=$maxDurationMs method=$trimMethod"
                    )
                } else {
                    updateStage(UploadStage.TRIMMING, 100, cancelKey)
                    onStageProgress?.invoke(UploadStage.TRIMMING, 100)
                }

                // If working video duration slightly exceeds maxDurationMs (either from keyframe overshoot or pending clip), pass clipEndMs to Transformer
                val clipEndMsForTranscode: Long? = if (needsTrim || workingMeta.durationMs > maxDurationMs) maxDurationMs else null
                val effectiveDurationMs = min(workingMeta.durationMs, maxDurationMs)

                updateStage(UploadStage.COMPRESSING, 0, cancelKey)
                onStageProgress?.invoke(UploadStage.COMPRESSING, 0)

                val primarySpec = computeTargetVideoSpec(
                    surface = surface,
                    trimmedDurationMs = effectiveDurationMs,
                    isFallback480p = false
                )

                val primaryOk = try {
                    videoBackend.transcodeVideo(
                        context = context,
                        srcFile = workingFile,
                        outFile = compressedFile,
                        spec = primarySpec,
                        clipEndMs = clipEndMsForTranscode,
                        srcMeta = workingMeta,
                        cancelKey = cancelKey,
                        onProgress = { pct ->
                            updateStage(UploadStage.COMPRESSING, pct, cancelKey)
                            onStageProgress?.invoke(UploadStage.COMPRESSING, pct)
                        }
                    )
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    false
                }

                if (primaryOk && compressedFile.exists() && compressedFile.length() in 1L..hardCapBytes) {
                    val finalMeta = videoBackend.probe(compressedFile) ?: workingMeta.copy(durationMs = effectiveDurationMs)
                    if (finalMeta.durationMs <= maxDurationMs + 1_000L) {
                        keepFiles.add(compressedFile)
                        val durSec = (finalMeta.durationMs.coerceAtLeast(1000L) / 1000.0).roundToInt().coerceAtLeast(1)
                        val dispDims = displayDims(finalMeta)
                        Log.i(
                            TAG_MEDIA_COMPRESS,
                            "kind=video surface=$surface origBytes=$origSize origDurationMs=$origDurationMs " +
                                "trimmedDurationMs=$effectiveDurationMs finalBytes=${compressedFile.length()} " +
                                "finalDurationMs=${finalMeta.durationMs} dims=${dispDims.first}x${dispDims.second} " +
                                "targetBitrate=${primarySpec.videoBitrateBps}+${primarySpec.audioBitrateBps} fallback=none"
                        )
                        return@withContext ProcessedVideo(
                            file = compressedFile,
                            mimeType = "video/mp4",
                            extension = "mp4",
                            originalDurationMs = origDurationMs,
                            trimmedDurationMs = effectiveDurationMs,
                            finalDurationMs = finalMeta.durationMs,
                            durationSeconds = durSec,
                            originalSizeBytes = origSize,
                            finalSizeBytes = compressedFile.length(),
                            width = dispDims.first,
                            height = dispDims.second,
                            wasTrimmed = needsTrim,
                            fallbackReason = null,
                            tempFilesToCleanup = listOf(compressedFile)
                        )
                    }
                }

                // Fallback 1: retry 480p software-preferring encoder with lower bitrate
                val primaryFailReason = when {
                    !primaryOk -> "primary_transcode_failed"
                    !compressedFile.exists() || compressedFile.length() <= 0L -> "primary_empty"
                    compressedFile.length() > hardCapBytes -> "primary_over_cap_${compressedFile.length()}"
                    else -> "primary_over_duration"
                }
                compressedFile.delete()

                val fallbackSpec = computeTargetVideoSpec(
                    surface = surface,
                    trimmedDurationMs = effectiveDurationMs,
                    isFallback480p = true
                )
                val fallbackOk = try {
                    videoBackend.transcodeVideo(
                        context = context,
                        srcFile = workingFile,
                        outFile = fallback480File,
                        spec = fallbackSpec,
                        clipEndMs = clipEndMsForTranscode,
                        srcMeta = workingMeta,
                        cancelKey = cancelKey,
                        onProgress = { pct ->
                            updateStage(UploadStage.COMPRESSING, pct, cancelKey)
                            onStageProgress?.invoke(UploadStage.COMPRESSING, pct)
                        }
                    )
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    false
                }

                if (fallbackOk && fallback480File.exists() && fallback480File.length() in 1L..hardCapBytes) {
                    val finalMeta = videoBackend.probe(fallback480File) ?: workingMeta.copy(durationMs = effectiveDurationMs)
                    if (finalMeta.durationMs <= maxDurationMs + 1_000L) {
                        keepFiles.add(fallback480File)
                        val durSec = (finalMeta.durationMs.coerceAtLeast(1000L) / 1000.0).roundToInt().coerceAtLeast(1)
                        val dispDims = displayDims(finalMeta)
                        Log.w(
                            TAG_MEDIA_COMPRESS,
                            "kind=video surface=$surface origBytes=$origSize origDurationMs=$origDurationMs " +
                                "trimmedDurationMs=$effectiveDurationMs finalBytes=${fallback480File.length()} " +
                                "finalDurationMs=${finalMeta.durationMs} dims=${dispDims.first}x${dispDims.second} " +
                                "fallback=480p_software($primaryFailReason)"
                        )
                        return@withContext ProcessedVideo(
                            file = fallback480File,
                            mimeType = "video/mp4",
                            extension = "mp4",
                            originalDurationMs = origDurationMs,
                            trimmedDurationMs = effectiveDurationMs,
                            finalDurationMs = finalMeta.durationMs,
                            durationSeconds = durSec,
                            originalSizeBytes = origSize,
                            finalSizeBytes = fallback480File.length(),
                            width = dispDims.first,
                            height = dispDims.second,
                            wasTrimmed = needsTrim,
                            fallbackReason = "480p_software($primaryFailReason)",
                            tempFilesToCleanup = listOf(fallback480File)
                        )
                    }
                }
                fallback480File.delete()

                // Fallback 2: trimmed original ONLY if already verified trimmed AND under hard cap.
                // NEVER upload an untrimmed or over-cap video!
                val canUseTrimmedOriginal = isVerifiedTrimmed &&
                    workingMeta.durationMs <= (maxDurationMs + 1_000L) &&
                    workingFile.exists() &&
                    workingFile.length() in 1L..hardCapBytes

                if (canUseTrimmedOriginal) {
                    keepFiles.add(workingFile)
                    val durSec = (workingMeta.durationMs.coerceAtLeast(1000L) / 1000.0).roundToInt().coerceAtLeast(1)
                    val dispDims = displayDims(workingMeta)
                    Log.w(
                        TAG_MEDIA_COMPRESS,
                        "kind=video surface=$surface origBytes=$origSize origDurationMs=$origDurationMs " +
                            "trimmedDurationMs=${workingMeta.durationMs} finalBytes=${workingFile.length()} " +
                            "finalDurationMs=${workingMeta.durationMs} fallback=trimmed_original_under_cap($primaryFailReason)"
                    )
                    return@withContext ProcessedVideo(
                        file = workingFile,
                        mimeType = "video/mp4",
                        extension = "mp4",
                        originalDurationMs = origDurationMs,
                        trimmedDurationMs = workingMeta.durationMs,
                        finalDurationMs = workingMeta.durationMs,
                        durationSeconds = durSec,
                        originalSizeBytes = origSize,
                        finalSizeBytes = workingFile.length(),
                        width = dispDims.first,
                        height = dispDims.second,
                        wasTrimmed = needsTrim,
                        fallbackReason = "trimmed_original_under_cap($primaryFailReason)",
                        tempFilesToCleanup = listOf(workingFile)
                    )
                }

                lastRejectReason = "video_over_cap_or_untrimmed"
                val maxMb = (hardCapBytes / (1024L * 1024L)).toInt()
                feedbackNotifier.showToast(context, "Video could not fit under $maxMb MB limit.")
                Log.e(
                    TAG_MEDIA_COMPRESS,
                    "kind=video surface=$surface status=rejected origBytes=$origSize origDurationMs=$origDurationMs " +
                        "trimmedDurationMs=$effectiveDurationMs verifiedTrim=$isVerifiedTrimmed reason=$primaryFailReason"
                )
                null
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                lastRejectReason = "video_exception_${e.javaClass.simpleName}"
                feedbackNotifier.showToast(context, "Could not process video.")
                Log.e(TAG_MEDIA_COMPRESS, "kind=video surface=$surface status=failed err=${e.message}", e)
                null
            } finally {
                if (!cancelKey.isNullOrBlank()) activeJobs.remove(cancelKey)
                listOf(srcFile, trimmedFile, compressedFile, fallback480File).forEach { f ->
                    if (!keepFiles.contains(f)) runCatching { f.delete() }
                }
            }
        }
    }

    // ==================== VOICE NOTE PIPELINE ====================

    suspend fun processVoiceNote(
        context: Context,
        fileOrUri: String,
        folder: String,
        hintDurationSeconds: Int = 0,
        cancelKey: String? = null
    ): ProcessedVoice? = withContext(Dispatchers.IO) {
        lastRejectReason = null
        mediaQueueMutex.withLock {
            val job = coroutineContext[Job]
            if (!cancelKey.isNullOrBlank() && job != null) activeJobs[cancelKey] = job
            val workDir = File(context.cacheDir, "ik_media_tmp").apply { mkdirs() }
            val tag = "${System.currentTimeMillis()}_${(1000..9999).random()}"
            val srcCopy = File(workDir, "voice_src_$tag.m4a")
            val outM4a = File(workDir, "voice_cmp_$tag.m4a")
            val trimmedCopy = File(workDir, "voice_trim_$tag.m4a")
            val keepFiles = mutableSetOf<File>()

            try {
                val origFile: File
                val copiedTmp: Boolean
                if (fileOrUri.startsWith("content://") || fileOrUri.startsWith("file://")) {
                    val uri = Uri.parse(fileOrUri)
                    if (!copyUriToFile(context, uri, srcCopy) || !srcCopy.exists() || srcCopy.length() <= 0L) {
                        lastRejectReason = "unreadable_voice"
                        feedbackNotifier.showToast(context, "Could not read voice note.")
                        return@withContext null
                    }
                    origFile = srcCopy
                    copiedTmp = true
                } else {
                    val f = File(fileOrUri)
                    if (!f.exists() || f.length() <= 0L) {
                        lastRejectReason = "unreadable_voice"
                        feedbackNotifier.showToast(context, "Could not read voice note.")
                        return@withContext null
                    }
                    origFile = f
                    copiedTmp = false
                }

                val origSize = origFile.length()
                val meta = videoBackend.probe(origFile)
                val origDurationMs = (meta?.durationMs ?: 0L)
                    .takeIf { it > 0L }
                    ?: (hintDurationSeconds.coerceAtLeast(0) * 1000L)

                val needsTrim = origDurationMs > VOICE_MAX_DURATION_MS
                if (needsTrim) {
                    feedbackNotifier.showToast(context, "Voice note trimmed to first 5 minutes")
                    Log.i(
                        TAG_MEDIA_TRIM,
                        "surface=${resolveSurface(folder)} kind=voice origDurationMs=$origDurationMs origBytes=$origSize trimmedDurationMs=$VOICE_MAX_DURATION_MS"
                    )
                }

                val isAlreadyCompact = !needsTrim &&
                    origSize <= VOICE_HARD_CAP_BYTES &&
                    meta != null &&
                    (meta.audioChannelCount in 1..1) &&
                    (meta.audioBitrateBps in 1..VOICE_SKIP_MAX_BITRATE_BPS) &&
                    (meta.audioCodecMime?.contains("aac") == true ||
                        meta.audioCodecMime?.contains("mp4a") == true ||
                        meta.audioCodecMime?.contains("opus") == true)

                if (isAlreadyCompact) {
                    val (mime, ext) = CloudinaryHelper.resolveAudioMimeAndExt(origFile.absolutePath, meta?.audioCodecMime)
                    val durSec = (origDurationMs / 1000.0).roundToInt().coerceAtLeast(hintDurationSeconds.coerceAtLeast(1))
                    if (copiedTmp) keepFiles.add(origFile)
                    Log.i(
                        TAG_MEDIA_COMPRESS,
                        "kind=voice folder=$folder origBytes=$origSize finalBytes=$origSize origDurationMs=$origDurationMs finalDurationMs=$origDurationMs skip=already_compact_mono"
                    )
                    return@withContext ProcessedVoice(
                        file = origFile,
                        mimeType = mime,
                        extension = ext,
                        originalDurationMs = origDurationMs,
                        finalDurationMs = origDurationMs,
                        durationSeconds = durSec,
                        originalSizeBytes = origSize,
                        finalSizeBytes = origSize,
                        wasTrimmed = false,
                        fallbackReason = "already_compact_mono",
                        tempFilesToCleanup = if (copiedTmp) listOf(origFile) else emptyList()
                    )
                }

                updateStage(UploadStage.COMPRESSING, 15, cancelKey)
                val clipEndMs = if (needsTrim) VOICE_MAX_DURATION_MS else null
                val transcodeOk = try {
                    videoBackend.transcodeVoiceToMonoAac(
                        context = context,
                        srcFile = origFile,
                        outFile = outM4a,
                        bitrateBps = VOICE_TARGET_BITRATE_BPS,
                        clipEndMs = clipEndMs,
                        channelCount = meta?.audioChannelCount ?: 1,
                        cancelKey = cancelKey
                    )
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    false
                }

                if (transcodeOk && outM4a.exists() && outM4a.length() in 1L..VOICE_HARD_CAP_BYTES) {
                    val finalMeta = videoBackend.probe(outM4a)
                    val finalDurMs = min(finalMeta?.durationMs?.takeIf { it > 0L } ?: origDurationMs, VOICE_MAX_DURATION_MS)
                    val durSec = (finalDurMs / 1000.0).roundToInt().coerceAtLeast(1)
                    keepFiles.add(outM4a)
                    Log.i(
                        TAG_MEDIA_COMPRESS,
                        "kind=voice folder=$folder origBytes=$origSize origDurationMs=$origDurationMs " +
                            "finalBytes=${outM4a.length()} finalDurationMs=$finalDurMs target=mono_aac_32kbps fallback=none"
                    )
                    return@withContext ProcessedVoice(
                        file = outM4a,
                        mimeType = "audio/mp4",
                        extension = "m4a",
                        originalDurationMs = origDurationMs,
                        finalDurationMs = finalDurMs,
                        durationSeconds = durSec,
                        originalSizeBytes = origSize,
                        finalSizeBytes = outM4a.length(),
                        wasTrimmed = needsTrim,
                        fallbackReason = null,
                        tempFilesToCleanup = listOf(outM4a)
                    )
                }
                outM4a.delete()

                // Fallback: trimmed original (if > 5m) or original if <= 5m AND under 10 MB
                var fallbackFile: File? = null
                var fallbackDurMs = origDurationMs
                if (needsTrim) {
                    val trimOk = runCatching {
                        videoBackend.losslessTrim(origFile, trimmedCopy, VOICE_MAX_DURATION_MS, 0)
                    }.getOrDefault(false)
                    if (trimOk && trimmedCopy.exists() && trimmedCopy.length() in 1L..VOICE_HARD_CAP_BYTES) {
                        fallbackFile = trimmedCopy
                        fallbackDurMs = min(videoBackend.probe(trimmedCopy)?.durationMs ?: VOICE_MAX_DURATION_MS, VOICE_MAX_DURATION_MS)
                        keepFiles.add(trimmedCopy)
                    }
                } else if (origSize <= VOICE_HARD_CAP_BYTES) {
                    fallbackFile = origFile
                    if (copiedTmp) keepFiles.add(origFile)
                }

                if (fallbackFile != null) {
                    val (mime, ext) = CloudinaryHelper.resolveAudioMimeAndExt(fileOrUri, meta?.audioCodecMime)
                    val durSec = (fallbackDurMs / 1000.0).roundToInt().coerceAtLeast(hintDurationSeconds.coerceAtLeast(1))
                    Log.w(
                        TAG_MEDIA_COMPRESS,
                        "kind=voice folder=$folder origBytes=$origSize origDurationMs=$origDurationMs " +
                            "finalBytes=${fallbackFile.length()} finalDurationMs=$fallbackDurMs fallback=original_under_10mb"
                    )
                    return@withContext ProcessedVoice(
                        file = fallbackFile,
                        mimeType = mime,
                        extension = ext,
                        originalDurationMs = origDurationMs,
                        finalDurationMs = fallbackDurMs,
                        durationSeconds = durSec,
                        originalSizeBytes = origSize,
                        finalSizeBytes = fallbackFile.length(),
                        wasTrimmed = needsTrim,
                        fallbackReason = "original_under_10mb",
                        tempFilesToCleanup = if (fallbackFile == trimmedCopy || copiedTmp) listOf(fallbackFile) else emptyList()
                    )
                }

                lastRejectReason = "voice_over_10mb"
                feedbackNotifier.showToast(context, "Voice note is too large (max 10 MB).")
                Log.e(TAG_MEDIA_COMPRESS, "kind=voice folder=$folder status=rejected origBytes=$origSize origDurationMs=$origDurationMs")
                null
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                lastRejectReason = "voice_exception_${e.javaClass.simpleName}"
                feedbackNotifier.showToast(context, "Could not process voice note.")
                Log.e(TAG_MEDIA_COMPRESS, "kind=voice folder=$folder status=failed err=${e.message}", e)
                null
            } finally {
                if (!cancelKey.isNullOrBlank()) activeJobs.remove(cancelKey)
                listOf(srcCopy, outM4a, trimmedCopy).forEach { f ->
                    if (!keepFiles.contains(f)) runCatching { f.delete() }
                }
            }
        }
    }

    private fun displayDims(meta: MediaMetadata): Pair<Int, Int> {
        return if (meta.rotationDegrees == 90 || meta.rotationDegrees == 270) {
            meta.height to meta.width
        } else {
            meta.width to meta.height
        }
    }

    private fun copyUriToFile(context: Context, uri: Uri, destFile: File): Boolean {
        return try {
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                val src = File(uri.path!!)
                if (!src.exists() || src.length() <= 0L) return false
                src.inputStream().use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output, bufferSize = 32 * 1024) }
                }
                true
            } else {
                val input = context.contentResolver.openInputStream(uri) ?: return false
                input.use { stream ->
                    destFile.outputStream().use { output -> stream.copyTo(output, bufferSize = 32 * 1024) }
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    // ==================== ANDROID MEDIA3 + MUXER BACKEND ====================

    @OptIn(UnstableApi::class)
    private class AndroidVideoBackend : VideoBackend {
        override fun probe(file: File): MediaMetadata? {
            if (!file.exists() || file.length() <= 0L) return null
            var durationMs = 0L
            var width = 0
            var height = 0
            var rotation = 0
            var videoBitrate = 0
            var hasVideo = false
            var hasAudio = false

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                videoBitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
                hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
                    ?.equals("yes", ignoreCase = true) == true || (width > 0 && height > 0)
                hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
                    ?.equals("yes", ignoreCase = true) == true
            } catch (_: Exception) {
                // Fall back to MediaExtractor probe below
            } finally {
                runCatching { retriever.release() }
            }

            var audioBitrate = 0
            var audioChannels = 0
            var audioCodecMime: String? = null
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(file.absolutePath)
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("video/")) {
                        hasVideo = true
                        if (width <= 0 && fmt.containsKey(MediaFormat.KEY_WIDTH)) {
                            width = fmt.getInteger(MediaFormat.KEY_WIDTH)
                        }
                        if (height <= 0 && fmt.containsKey(MediaFormat.KEY_HEIGHT)) {
                            height = fmt.getInteger(MediaFormat.KEY_HEIGHT)
                        }
                        if (durationMs <= 0L && fmt.containsKey(MediaFormat.KEY_DURATION)) {
                            durationMs = fmt.getLong(MediaFormat.KEY_DURATION) / 1000L
                        }
                    } else if (mime.startsWith("audio/")) {
                        hasAudio = true
                        audioCodecMime = mime
                        if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            audioChannels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                        if (fmt.containsKey(MediaFormat.KEY_BIT_RATE)) {
                            audioBitrate = fmt.getInteger(MediaFormat.KEY_BIT_RATE)
                        }
                        if (durationMs <= 0L && fmt.containsKey(MediaFormat.KEY_DURATION)) {
                            durationMs = fmt.getLong(MediaFormat.KEY_DURATION) / 1000L
                        }
                    }
                }
            } catch (_: Exception) {
                // Ignore if MediaExtractor fails
            } finally {
                runCatching { extractor.release() }
            }

            if (durationMs <= 0L && !hasVideo && !hasAudio) return null
            return MediaMetadata(
                durationMs = durationMs,
                width = width,
                height = height,
                rotationDegrees = rotation,
                videoBitrateBps = videoBitrate,
                audioBitrateBps = audioBitrate,
                audioChannelCount = audioChannels,
                audioCodecMime = audioCodecMime,
                hasVideoTrack = hasVideo,
                hasAudioTrack = hasAudio
            )
        }

        override suspend fun losslessTrim(
            srcFile: File,
            outFile: File,
            maxDurationMs: Long,
            rotationDegrees: Int
        ): Boolean {
            val extractor = MediaExtractor()
            var muxer: MediaMuxer? = null
            return try {
                extractor.setDataSource(srcFile.absolutePath)
                muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                if (rotationDegrees != 0) {
                    runCatching { muxer.setOrientationHint(rotationDegrees) }
                }

                val trackMap = HashMap<Int, Int>()
                var maxBufSize = 256 * 1024
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                        extractor.selectTrack(i)
                        val dstTrack = muxer.addTrack(fmt)
                        trackMap[i] = dstTrack
                        if (fmt.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                            maxBufSize = max(maxBufSize, fmt.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                        }
                    }
                }
                if (trackMap.isEmpty()) return false

                muxer.start()
                extractor.seekTo(0L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

                val buffer = ByteBuffer.allocate(maxBufSize)
                val bufferInfo = MediaCodec.BufferInfo()
                val maxEndUs = maxDurationMs * 1000L
                val firstPtsByTrack = HashMap<Int, Long>()
                val finishedTracks = HashSet<Int>()

                while (finishedTracks.size < trackMap.size) {
                    val trackIdx = extractor.sampleTrackIndex
                    if (trackIdx < 0) break
                    val dstTrack = trackMap[trackIdx]
                    if (dstTrack == null) {
                        extractor.advance()
                        continue
                    }

                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) {
                        finishedTracks.add(trackIdx)
                        extractor.advance()
                        continue
                    }

                    val rawPtsUs = extractor.sampleTime
                    val basePtsUs = firstPtsByTrack.getOrPut(trackIdx) { rawPtsUs }
                    val relPtsUs = (rawPtsUs - basePtsUs).coerceAtLeast(0L)

                    if (relPtsUs > maxEndUs) {
                        finishedTracks.add(trackIdx)
                        extractor.advance()
                        continue
                    }

                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = relPtsUs
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, buffer, bufferInfo)
                    extractor.advance()
                }
                muxer.stop()
                outFile.exists() && outFile.length() > 0L
            } catch (e: Exception) {
                Log.w(TAG_MEDIA_TRIM, "losslessTrim failed: ${e.message}")
                runCatching { outFile.delete() }
                false
            } finally {
                runCatching { muxer?.release() }
                runCatching { extractor.release() }
            }
        }

        override suspend fun transcodeVideo(
            context: Context,
            srcFile: File,
            outFile: File,
            spec: VideoEncodeSpec,
            clipEndMs: Long?,
            srcMeta: MediaMetadata,
            cancelKey: String?,
            onProgress: (Int) -> Unit
        ): Boolean {
            val (dispW, dispH) = displayDims(srcMeta)
            val videoEffects = mutableListOf<Effect>(
                FrameDropEffect.createDefaultFrameDropEffect(spec.maxFps)
            )
            val targetDims = computeTargetDimensions(dispW, dispH, spec.maxLongSide, spec.maxShortSide)
            if (targetDims != null) {
                videoEffects.add(Presentation.createForHeight(targetDims.second))
            }

            val mediaItemBuilder = MediaItem.Builder().setUri(Uri.fromFile(srcFile))
            if (clipEndMs != null && clipEndMs > 0L) {
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(0L)
                        .setEndPositionMs(clipEndMs)
                        .build()
                )
            }
            val editedMediaItem = EditedMediaItem.Builder(mediaItemBuilder.build())
                .setEffects(Effects(emptyList(), videoEffects))
                .build()

            val mainHandler = Handler(Looper.getMainLooper())
            val encoderSelector = if (spec.preferSoftwareEncoder) {
                softwarePreferringVideoEncoderSelector
            } else {
                EncoderSelector.DEFAULT
            }

            val baseEncoderFactory = DefaultEncoderFactory.Builder(context.applicationContext)
                .setVideoEncoderSelector(encoderSelector)
                .setRequestedVideoEncoderSettings(
                    VideoEncoderSettings.Builder()
                        .setBitrate(spec.videoBitrateBps)
                        .build()
                )
                .setEnableFallback(true)
                .build()

            val encoderFactory = AudioBitrateEncoderFactory(baseEncoderFactory, spec.audioBitrateBps)

            val succeeded = withTimeoutOrNull(240_000L) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    var transformerRef: Transformer? = null
                    mainHandler.post {
                        runCatching {
                            val transformer = Transformer.Builder(context.applicationContext)
                                .setVideoMimeType(MimeTypes.VIDEO_H264)
                                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                                .setEncoderFactory(encoderFactory)
                                .addListener(object : Transformer.Listener {
                                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                        if (!cancelKey.isNullOrBlank()) activeTransformers.remove(cancelKey)
                                        onProgress(100)
                                        if (cont.isActive) cont.resume(true)
                                    }

                                    override fun onError(
                                        composition: Composition,
                                        exportResult: ExportResult,
                                        exportException: ExportException
                                    ) {
                                        if (!cancelKey.isNullOrBlank()) activeTransformers.remove(cancelKey)
                                        Log.w(TAG_MEDIA_COMPRESS, "Transformer video error (sw=${spec.preferSoftwareEncoder}): ${exportException.message}")
                                        if (cont.isActive) cont.resume(false)
                                    }
                                })
                                .build()
                            transformerRef = transformer
                            if (!cancelKey.isNullOrBlank()) activeTransformers[cancelKey] = transformer
                            transformer.start(editedMediaItem, outFile.absolutePath)

                            val progressHolder = androidx.media3.transformer.ProgressHolder()
                            val progressPoller = object : Runnable {
                                override fun run() {
                                    val t = transformerRef ?: return
                                    if (!cont.isActive) return
                                    val state = t.getProgress(progressHolder)
                                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                                        onProgress(progressHolder.progress.coerceIn(0, 99))
                                    }
                                    if (cont.isActive) {
                                        mainHandler.postDelayed(this, 300L)
                                    }
                                }
                            }
                            mainHandler.postDelayed(progressPoller, 250L)
                        }.onFailure { err ->
                            if (!cancelKey.isNullOrBlank()) activeTransformers.remove(cancelKey)
                            Log.w(TAG_MEDIA_COMPRESS, "Transformer start failed: ${err.message}")
                            if (cont.isActive) cont.resume(false)
                        }
                    }
                    cont.invokeOnCancellation {
                        if (!cancelKey.isNullOrBlank()) activeTransformers.remove(cancelKey)
                        mainHandler.post { runCatching { transformerRef?.cancel() } }
                    }
                }
            } ?: false

            return succeeded && outFile.exists() && outFile.length() > 0L
        }

        override suspend fun transcodeVoiceToMonoAac(
            context: Context,
            srcFile: File,
            outFile: File,
            bitrateBps: Int,
            clipEndMs: Long?,
            channelCount: Int,
            cancelKey: String?
        ): Boolean {
            val mediaItemBuilder = MediaItem.Builder().setUri(Uri.fromFile(srcFile))
            if (clipEndMs != null && clipEndMs > 0L) {
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(0L)
                        .setEndPositionMs(clipEndMs)
                        .build()
                )
            }
            val audioProcessors = mutableListOf<AudioProcessor>()
            val mixer = ChannelMixingAudioProcessor()
            // Downmix any multi-channel input (e.g. stereo 2->1) to mono
            if (channelCount > 1) {
                mixer.putChannelMixingMatrix(ChannelMixingMatrix.create(channelCount, 1))
                audioProcessors.add(mixer)
            }

            val editedMediaItem = EditedMediaItem.Builder(mediaItemBuilder.build())
                .setRemoveVideo(true)
                .setEffects(Effects(audioProcessors, emptyList()))
                .build()

            val baseEncoderFactory = DefaultEncoderFactory.Builder(context.applicationContext)
                .setEnableFallback(true)
                .build()
            val encoderFactory = AudioBitrateEncoderFactory(baseEncoderFactory, bitrateBps, forceMono = true)
            val mainHandler = Handler(Looper.getMainLooper())

            val succeeded = withTimeoutOrNull(90_000L) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    var transformerRef: Transformer? = null
                    mainHandler.post {
                        runCatching {
                            val transformer = Transformer.Builder(context.applicationContext)
                                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                                .setEncoderFactory(encoderFactory)
                                .addListener(object : Transformer.Listener {
                                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                        if (!cancelKey.isNullOrBlank()) activeTransformers.remove(cancelKey)
                                        if (cont.isActive) cont.resume(true)
                                    }

                                    override fun onError(
                                        composition: Composition,
                                        exportResult: ExportResult,
                                        exportException: ExportException
                                    ) {
                                        if (!cancelKey.isNullOrBlank()) activeTransformers.remove(cancelKey)
                                        Log.w(TAG_MEDIA_COMPRESS, "Transformer voice error: ${exportException.message}")
                                        if (cont.isActive) cont.resume(false)
                                    }
                                })
                                .build()
                            transformerRef = transformer
                            if (!cancelKey.isNullOrBlank()) activeTransformers[cancelKey] = transformer
                            transformer.start(editedMediaItem, outFile.absolutePath)
                        }.onFailure { err ->
                            if (!cancelKey.isNullOrBlank()) activeTransformers.remove(cancelKey)
                            if (cont.isActive) cont.resume(false)
                        }
                    }
                    cont.invokeOnCancellation {
                        if (!cancelKey.isNullOrBlank()) activeTransformers.remove(cancelKey)
                        mainHandler.post { runCatching { transformerRef?.cancel() } }
                    }
                }
            } ?: false

            return succeeded && outFile.exists() && outFile.length() > 0L
        }
    }

    @OptIn(UnstableApi::class)
    private class AudioBitrateEncoderFactory(
        private val delegate: DefaultEncoderFactory,
        private val audioBitrateBps: Int,
        private val forceMono: Boolean = false
    ) : Codec.EncoderFactory {
        override fun createForAudioEncoding(format: Format): Codec {
            val builder = format.buildUpon()
                .setAverageBitrate(audioBitrateBps)
                .setPeakBitrate(audioBitrateBps)
            if (forceMono) {
                builder.setChannelCount(1)
            }
            return delegate.createForAudioEncoding(builder.build())
        }

        override fun createForVideoEncoding(format: Format): Codec {
            return delegate.createForVideoEncoding(format)
        }

        override fun audioNeedsEncoding(): Boolean = true
        override fun videoNeedsEncoding(): Boolean = delegate.videoNeedsEncoding()
    }

    @OptIn(UnstableApi::class)
    private val softwarePreferringVideoEncoderSelector = EncoderSelector { mimeType ->
        val encoders = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            .filter { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }
            }
        val sorted = encoders.sortedBy { info ->
            if (isSoftwareEncoder(info)) 0 else 1
        }
        ImmutableList.copyOf(sorted)
    }

    private fun isSoftwareEncoder(info: MediaCodecInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return info.isSoftwareOnly
        }
        val name = info.name.lowercase()
        return name.startsWith("omx.google.") ||
            name.startsWith("c2.android.") ||
            (!name.startsWith("omx.qcom.") && !name.startsWith("omx.exynos.") && !name.startsWith("omx.mtk.") && !name.startsWith("c2.qti."))
    }
}
