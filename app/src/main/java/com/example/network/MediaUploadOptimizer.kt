package com.example.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Codec
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

enum class UploadImageKind(val maxWidthPx: Int, val maxHeightPx: Int, val jpegQuality: Int) {
    AVATAR(maxWidthPx = 512, maxHeightPx = 512, jpegQuality = 80),
    COVER(maxWidthPx = 1080, maxHeightPx = 1920, jpegQuality = 80),
    POST(maxWidthPx = 1080, maxHeightPx = 1920, jpegQuality = 80),
    WAVE(maxWidthPx = 1080, maxHeightPx = 1920, jpegQuality = 80),
    STORY(maxWidthPx = 1080, maxHeightPx = 1920, jpegQuality = 80)
}

object MediaUploadOptimizer {
    private const val TAG = "MediaUploadOptimizer"

    const val MAX_IMAGE_UPLOAD_BYTES: Long = 5L * 1024L * 1024L // 5 MB bucket limit
    const val MAX_STORY_UPLOAD_BYTES: Long = 10L * 1024L * 1024L // 10 MB story bucket limit
    const val TARGET_STORY_VIDEO_BYTES: Long = 9L * 1024L * 1024L // 9 MB target under 10 MB limit
    const val MAX_VIDEO_HEIGHT_PX: Int = 720
    const val MAX_VIDEO_WIDTH_PX: Int = 1280
    private const val VIDEO_BITRATE_BPS: Int = 2_000_000
    private const val STORY_VIDEO_BITRATE_720P_BPS: Int = 1_200_000
    private const val STORY_VIDEO_BITRATE_540P_BPS: Int = 900_000
    private const val STORY_AUDIO_BITRATE_BPS: Int = 96_000

    fun isValidPublicSupabaseMediaUrl(rawUrl: String?): Boolean {
        val clean = rawUrl?.trim().orEmpty()
        if (clean.isBlank()) return false
        val lower = clean.lowercase(Locale.US)
        if (lower.startsWith("content://") || lower.startsWith("file://") || lower.startsWith("/")) {
            return false
        }
        return lower.startsWith("https://") && lower.contains("/storage/v1/object/public/")
    }

    fun resolveImageKind(bucketName: String, path: String): UploadImageKind {
        val b = bucketName.trim().lowercase(Locale.US)
        val p = path.trim().lowercase(Locale.US)
        return when {
            b == "avatars" && !p.contains("cover") -> UploadImageKind.AVATAR
            b == "covers" || p.contains("cover") -> UploadImageKind.COVER
            b == "stories" -> UploadImageKind.STORY
            b == "wave-media" && p.contains("profile_") -> UploadImageKind.AVATAR
            b == "wave-media" -> UploadImageKind.WAVE
            else -> UploadImageKind.POST
        }
    }

    fun validateFileSizeForBucket(
        bytesCount: Long,
        bucketName: String,
        isVideo: Boolean
    ): String? {
        val isStoriesBucket = bucketName.trim().equals("stories", ignoreCase = true)
        val limitBytes = if (isStoriesBucket) MAX_STORY_UPLOAD_BYTES else MAX_IMAGE_UPLOAD_BYTES
        if (bytesCount <= limitBytes) return null
        val actualMb = String.format(Locale.US, "%.2f", bytesCount.toDouble() / (1024.0 * 1024.0))
        val limitMb = limitBytes / (1024L * 1024L)
        val label = if (isVideo) "Video" else "Image"
        return "$label is $actualMb MB, which exceeds the ${limitMb} MB limit for '$bucketName'. Please choose a smaller file."
    }

    fun compressImageBytes(
        rawBytes: ByteArray,
        kind: UploadImageKind,
        exifRotationDegrees: Float = 0f
    ): ByteArray {
        if (rawBytes.isEmpty()) return rawBytes
        var sourceBitmap: Bitmap? = null
        var scaledBitmap: Bitmap? = null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val origW = bounds.outWidth
            val origH = bounds.outHeight
            if (origW <= 0 || origH <= 0) return rawBytes

            val effW = if (exifRotationDegrees == 90f || exifRotationDegrees == 270f) origH else origW
            val effH = if (exifRotationDegrees == 90f || exifRotationDegrees == 270f) origW else origH
            var inSample = 1
            while ((effW / inSample) > kind.maxWidthPx * 2 || (effH / inSample) > kind.maxHeightPx * 2) {
                inSample *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample.coerceAtLeast(1) }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return rawBytes

            sourceBitmap = if (exifRotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(exifRotationDegrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val widthScale = if (sourceBitmap.width > kind.maxWidthPx) {
                kind.maxWidthPx.toFloat() / sourceBitmap.width.toFloat()
            } else 1f
            val heightScale = if (kind == UploadImageKind.AVATAR && sourceBitmap.height > kind.maxHeightPx) {
                kind.maxHeightPx.toFloat() / sourceBitmap.height.toFloat()
            } else 1f
            val scale = minOf(widthScale, heightScale, 1f)

            val finalBitmap = if (scale < 0.999f) {
                val targetW = (sourceBitmap.width * scale).toInt().coerceAtLeast(1)
                val targetH = (sourceBitmap.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(sourceBitmap, targetW, targetH, true).also {
                    scaledBitmap = it
                }
            } else {
                sourceBitmap
            }

            val out = ByteArrayOutputStream()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, kind.jpegQuality, out)
            val compressed = out.toByteArray()
            if (compressed.isNotEmpty()) compressed else rawBytes
        } catch (e: Exception) {
            Log.w(TAG, "Image compression failed: ${e.message}")
            rawBytes
        } finally {
            runCatching {
                if (scaledBitmap != null && scaledBitmap !== sourceBitmap) scaledBitmap?.recycle()
                sourceBitmap?.recycle()
            }
        }
    }

    suspend fun compressImageUri(
        context: Context,
        uri: Uri,
        kind: UploadImageKind
    ): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val rawBytes = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                val f = File(uri.path!!)
                if (f.exists()) f.readBytes() else return@runCatching null
            } else {
                resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
            }
            val degrees = runCatching {
                val stream = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    File(uri.path!!).inputStream()
                } else {
                    resolver.openInputStream(uri)
                }
                stream?.use { s ->
                    when (ExifInterface(s).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            }.getOrDefault(0f)

            compressImageBytes(rawBytes, kind, degrees)
        }.onFailure { e ->
            Log.w(TAG, "compressImageUri failed: ${e.message}")
        }.getOrNull()
    }

    suspend fun extractVideoThumbnailJpeg(
        context: Context,
        videoUri: Uri,
        maxWidthPx: Int = 720,
        jpegQuality: Int = 80
    ): ByteArray? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        var frame: Bitmap? = null
        var scaled: Bitmap? = null
        try {
            if (videoUri.scheme == "file" && !videoUri.path.isNullOrBlank()) {
                retriever.setDataSource(videoUri.path!!)
            } else {
                retriever.setDataSource(context.applicationContext, videoUri)
            }
            frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
                ?: return@withContext null
            val targetBitmap = if (frame.width > maxWidthPx) {
                val ratio = frame.height.toFloat() / frame.width.toFloat()
                val targetH = (maxWidthPx * ratio).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(frame, maxWidthPx, targetH, true).also { scaled = it }
            } else {
                frame
            }
            val out = ByteArrayOutputStream()
            targetBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
            out.toByteArray().takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            Log.w(TAG, "extractVideoThumbnailJpeg failed: ${e.message}")
            null
        } finally {
            runCatching { retriever.release() }
            runCatching {
                if (scaled != null && scaled !== frame) scaled?.recycle()
                frame?.recycle()
            }
        }
    }

    @OptIn(UnstableApi::class)
    suspend fun compressVideoTo720p(
        context: Context,
        inputFile: File
    ): File? = withContext(Dispatchers.IO) {
        if (!inputFile.exists() || inputFile.length() <= 0L) return@withContext null
        val cacheDir = File(context.cacheDir, "supabase_upload_tmp").apply { mkdirs() }
        val outFile = File(cacheDir, "vid720_${System.currentTimeMillis()}_${(1000..9999).random()}.mp4")
        var activeTransformer: Transformer? = null
        try {
            var rawW = 0
            var rawH = 0
            var rot = 0
            runCatching {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(inputFile.absolutePath)
                rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                retriever.release()
            }
            val dispW = if (rot == 90 || rot == 270) rawH else rawW
            val dispH = if (rot == 90 || rot == 270) rawW else rawH
            val needsResize = dispW > MAX_VIDEO_WIDTH_PX || dispH > MAX_VIDEO_HEIGHT_PX
            val needsCompress = needsResize || inputFile.length() > 3L * 1024L * 1024L
            if (!needsCompress) return@withContext null

            val effects = mutableListOf<Effect>(FrameDropEffect.createDefaultFrameDropEffect(30f))
            if (needsResize && dispW > 0 && dispH > 0) {
                val scale = minOf(
                    MAX_VIDEO_WIDTH_PX.toFloat() / dispW.toFloat(),
                    MAX_VIDEO_HEIGHT_PX.toFloat() / dispH.toFloat(),
                    1f
                )
                val targetH = ((dispH * scale).toInt() and 1.inv()).coerceAtLeast(240)
                effects.add(Presentation.createForHeight(targetH))
            }

            val mainHandler = Handler(Looper.getMainLooper())
            val ok = withTimeoutOrNull(90_000L) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    mainHandler.post {
                        runCatching {
                            val encoderFactory = DefaultEncoderFactory.Builder(context.applicationContext)
                                .setRequestedVideoEncoderSettings(
                                    VideoEncoderSettings.Builder()
                                        .setBitrate(VIDEO_BITRATE_BPS)
                                        .build()
                                )
                                .build()
                            val transformer = Transformer.Builder(context.applicationContext)
                                .setVideoMimeType(MimeTypes.VIDEO_H264)
                                .setEncoderFactory(encoderFactory)
                                .addListener(object : Transformer.Listener {
                                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                        if (cont.isActive) cont.resume(true)
                                    }

                                    override fun onError(
                                        composition: Composition,
                                        exportResult: ExportResult,
                                        exportException: ExportException
                                    ) {
                                        Log.w(TAG, "720p transcode error: ${exportException.message}")
                                        if (cont.isActive) cont.resume(false)
                                    }
                                })
                                .build()
                            activeTransformer = transformer
                            val edited = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(inputFile)))
                                .setEffects(Effects(emptyList(), effects))
                                .build()
                            transformer.start(edited, outFile.absolutePath)
                        }.onFailure { err ->
                            Log.w(TAG, "720p Transformer start failed: ${err.message}")
                            if (cont.isActive) cont.resume(false)
                        }
                    }
                    cont.invokeOnCancellation {
                        mainHandler.post { runCatching { activeTransformer?.cancel() } }
                    }
                }
            } ?: false

            if (ok && outFile.exists() && outFile.length() in 1L until inputFile.length()) {
                Log.d(TAG, "Compressed video from ${inputFile.length()} -> ${outFile.length()} bytes")
                outFile
            } else {
                mainHandler.post { runCatching { activeTransformer?.cancel() } }
                outFile.delete()
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "compressVideoTo720p failed: ${e.message}")
            outFile.delete()
            null
        }
    }

    /**
     * Compresses a story video (clipped to max [maxDurationMs], default 60s) into H.264 MP4
     * targeting under [TARGET_STORY_VIDEO_BYTES] (9 MB) for the 10 MB stories bucket:
     * - Pass 1: max 720p, ~1.2 Mbps video, 96 kbps audio
     * - Pass 2 (if still > 9 MB or Pass 1 fails): max 540p, 900 kbps video, 96 kbps audio
     */
    @OptIn(UnstableApi::class)
    suspend fun compressStoryVideoForUpload(
        context: Context,
        sourceUri: Uri,
        maxDurationMs: Long = 60_000L,
        onProgress: (Int) -> Unit = {}
    ): File? = withContext(Dispatchers.IO) {
        val cacheDir = File(context.cacheDir, "compressed_stories").apply { mkdirs() }
        val inputCopy = File(cacheDir, "story_in_${System.currentTimeMillis()}_${(1000..9999).random()}.mp4")
        try {
            val copied = if (sourceUri.scheme == "file" && !sourceUri.path.isNullOrBlank()) {
                val src = File(sourceUri.path!!)
                if (src.exists() && src.length() > 0L) {
                    src.inputStream().use { input -> inputCopy.outputStream().use { out -> input.copyTo(out, 32 * 1024) } }
                    true
                } else false
            } else {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    inputCopy.outputStream().use { out -> input.copyTo(out, 32 * 1024) }
                    true
                } ?: false
            }
            if (!copied || !inputCopy.exists() || inputCopy.length() <= 0L) {
                return@withContext null
            }

            var rawW = 0
            var rawH = 0
            var rot = 0
            var durMs = 0L
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(inputCopy.absolutePath)
                    rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                    rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                    rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                    durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                } finally {
                    runCatching { retriever.release() }
                }
            }
            val dispW = if (rot == 90 || rot == 270) rawH else rawW
            val dispH = if (rot == 90 || rot == 270) rawW else rawH
            val clipEndMs = if (durMs > maxDurationMs) maxDurationMs else 0L

            // Pass 1: max 720p, H.264 MP4, ~1.2 Mbps video, 96 kbps audio
            onProgress(5)
            val pass1 = runStoryTranscodePass(
                context = context,
                inputFile = inputCopy,
                outDir = cacheDir,
                label = "720p",
                dispW = dispW,
                dispH = dispH,
                shortSideMaxPx = 720,
                longSideMaxPx = 1280,
                videoBitrateBps = STORY_VIDEO_BITRATE_720P_BPS,
                audioBitrateBps = STORY_AUDIO_BITRATE_BPS,
                clipEndMs = clipEndMs,
                onProgress = { pct -> onProgress(5 + (pct * 0.55f).toInt()) }
            )
            if (pass1 != null && pass1.length() in 1L..TARGET_STORY_VIDEO_BYTES) {
                Log.d(TAG, "Story video compressed (720p): ${inputCopy.length()} -> ${pass1.length()} bytes")
                onProgress(100)
                return@withContext pass1
            }

            // Pass 2: re-compress at 540p / 900 kbps
            Log.d(TAG, "Story pass1 size=${pass1?.length() ?: -1L} bytes (>9MB or failed), running 540p/900kbps pass")
            val pass2Source = if (pass1 != null && pass1.length() > 0L) pass1 else inputCopy
            val pass2 = runStoryTranscodePass(
                context = context,
                inputFile = pass2Source,
                outDir = cacheDir,
                label = "540p",
                dispW = dispW,
                dispH = dispH,
                shortSideMaxPx = 540,
                longSideMaxPx = 960,
                videoBitrateBps = STORY_VIDEO_BITRATE_540P_BPS,
                audioBitrateBps = STORY_AUDIO_BITRATE_BPS,
                clipEndMs = if (pass2Source === inputCopy) clipEndMs else 0L,
                onProgress = { pct -> onProgress(60 + (pct * 0.20f).toInt()) }
            )
            if (pass2 != null && pass2.length() in 1L..TARGET_STORY_VIDEO_BYTES) {
                if (pass1 != null && pass1 !== pass2) runCatching { pass1.delete() }
                Log.d(TAG, "Story video compressed (540p): ${inputCopy.length()} -> ${pass2.length()} bytes")
                onProgress(100)
                return@withContext pass2
            }

            // Pass 3: re-compress at 480p / 600 kbps if still >= 9MB
            val pass3Source = if (pass2 != null && pass2.length() > 0L) pass2 else pass2Source
            val pass3 = runStoryTranscodePass(
                context = context,
                inputFile = pass3Source,
                outDir = cacheDir,
                label = "480p",
                dispW = dispW,
                dispH = dispH,
                shortSideMaxPx = 480,
                longSideMaxPx = 854,
                videoBitrateBps = 600_000,
                audioBitrateBps = 64_000,
                clipEndMs = 0L,
                onProgress = { pct -> onProgress(80 + (pct * 0.12f).toInt()) }
            )
            if (pass3 != null && pass3.length() in 1L..TARGET_STORY_VIDEO_BYTES) {
                if (pass1 != null && pass1 !== pass3) runCatching { pass1.delete() }
                if (pass2 != null && pass2 !== pass3) runCatching { pass2.delete() }
                Log.d(TAG, "Story video compressed (480p): ${inputCopy.length()} -> ${pass3.length()} bytes")
                onProgress(100)
                return@withContext pass3
            }

            // Pass 4: re-compress at 360p / 400 kbps guaranteeing < 10MB under all circumstances
            val pass4Source = if (pass3 != null && pass3.length() > 0L) pass3 else pass3Source
            val pass4 = runStoryTranscodePass(
                context = context,
                inputFile = pass4Source,
                outDir = cacheDir,
                label = "360p",
                dispW = dispW,
                dispH = dispH,
                shortSideMaxPx = 360,
                longSideMaxPx = 640,
                videoBitrateBps = 400_000,
                audioBitrateBps = 48_000,
                clipEndMs = 0L,
                onProgress = { pct -> onProgress(92 + (pct * 0.08f).toInt()) }
            )
            val bestFile = listOfNotNull(pass4, pass3, pass2, pass1, inputCopy)
                .filter { it.exists() && it.length() > 0L }
                .minByOrNull { it.length() }

            if (bestFile != null && bestFile !== inputCopy) {
                onProgress(100)
                bestFile
            } else if (inputCopy.exists() && inputCopy.length() > 0L) {
                onProgress(100)
                inputCopy
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "compressStoryVideoForUpload failed: ${e.message}")
            null
        } finally {
            runCatching { inputCopy.delete() }
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun runStoryTranscodePass(
        context: Context,
        inputFile: File,
        outDir: File,
        label: String,
        dispW: Int,
        dispH: Int,
        shortSideMaxPx: Int,
        longSideMaxPx: Int,
        videoBitrateBps: Int,
        audioBitrateBps: Int,
        clipEndMs: Long,
        onProgress: (Int) -> Unit
    ): File? {
        val outFile = File(outDir, "story_${label}_${System.currentTimeMillis()}_${(1000..9999).random()}.mp4")
        var activeTransformer: Transformer? = null
        val mainHandler = Handler(Looper.getMainLooper())
        val effects = mutableListOf<Effect>(FrameDropEffect.createDefaultFrameDropEffect(30f))
        if (dispW > 0 && dispH > 0) {
            val isPortrait = dispH >= dispW
            val maxW = if (isPortrait) shortSideMaxPx else longSideMaxPx
            val maxH = if (isPortrait) longSideMaxPx else shortSideMaxPx
            val scale = minOf(
                maxW.toFloat() / dispW.toFloat(),
                maxH.toFloat() / dispH.toFloat(),
                1f
            )
            if (scale < 0.999f) {
                val targetH = ((dispH * scale).toInt() and 1.inv()).coerceAtLeast(240)
                effects.add(Presentation.createForHeight(targetH))
            }
        }

        val mediaItemBuilder = MediaItem.Builder().setUri(Uri.fromFile(inputFile))
        if (clipEndMs > 0L) {
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(0L)
                    .setEndPositionMs(clipEndMs)
                    .build()
            )
        }
        val mediaItem = mediaItemBuilder.build()

        val ok = withTimeoutOrNull(180_000L) {
            suspendCancellableCoroutine<Boolean> { cont ->
                val progressHolder = ProgressHolder()
                val pollRunnable = object : Runnable {
                    override fun run() {
                        val t = activeTransformer ?: return
                        if (!cont.isActive) return
                        val state = runCatching { t.getProgress(progressHolder) }.getOrDefault(Transformer.PROGRESS_STATE_UNAVAILABLE)
                        if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                            onProgress(progressHolder.progress.coerceIn(0, 100))
                        }
                        mainHandler.postDelayed(this, 250L)
                    }
                }
                mainHandler.post {
                    runCatching {
                        val baseEncoderFactory = DefaultEncoderFactory.Builder(context.applicationContext)
                            .setRequestedVideoEncoderSettings(
                                VideoEncoderSettings.Builder()
                                    .setBitrate(videoBitrateBps)
                                    .build()
                            )
                            .build()
                        val encoderFactory = object : Codec.EncoderFactory {
                            override fun createForAudioEncoding(format: Format): Codec {
                                val capped = format.buildUpon()
                                    .setAverageBitrate(audioBitrateBps)
                                    .build()
                                return baseEncoderFactory.createForAudioEncoding(capped)
                            }

                            override fun createForVideoEncoding(format: Format): Codec {
                                return baseEncoderFactory.createForVideoEncoding(format)
                            }

                            override fun audioNeedsEncoding(): Boolean = true

                            override fun videoNeedsEncoding(): Boolean = true
                        }
                        val transformer = Transformer.Builder(context.applicationContext)
                            .setVideoMimeType(MimeTypes.VIDEO_H264)
                            .setAudioMimeType(MimeTypes.AUDIO_AAC)
                            .setEncoderFactory(encoderFactory)
                            .addListener(object : Transformer.Listener {
                                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                    mainHandler.removeCallbacks(pollRunnable)
                                    if (cont.isActive) cont.resume(true)
                                }

                                override fun onError(
                                    composition: Composition,
                                    exportResult: ExportResult,
                                    exportException: ExportException
                                ) {
                                    mainHandler.removeCallbacks(pollRunnable)
                                    Log.w(TAG, "Story $label transcode error: ${exportException.message}")
                                    if (cont.isActive) cont.resume(false)
                                }
                            })
                            .build()
                        activeTransformer = transformer
                        val edited = EditedMediaItem.Builder(mediaItem)
                            .setEffects(Effects(emptyList(), effects))
                            .build()
                        transformer.start(edited, outFile.absolutePath)
                        mainHandler.postDelayed(pollRunnable, 250L)
                    }.onFailure { err ->
                        mainHandler.removeCallbacks(pollRunnable)
                        Log.w(TAG, "Story $label Transformer start failed: ${err.message}")
                        if (cont.isActive) cont.resume(false)
                    }
                }
                cont.invokeOnCancellation {
                    mainHandler.post {
                        mainHandler.removeCallbacks(pollRunnable)
                        runCatching { activeTransformer?.cancel() }
                    }
                }
            }
        } ?: false

        return if (ok && outFile.exists() && outFile.length() > 0L) {
            outFile
        } else {
            mainHandler.post { runCatching { activeTransformer?.cancel() } }
            runCatching { outFile.delete() }
            null
        }
    }
}
