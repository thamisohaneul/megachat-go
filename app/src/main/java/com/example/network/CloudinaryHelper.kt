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
import com.example.cache.LocalStorageAndNetworkManager
import com.example.cache.TrafficCategory
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicIntegerArray
import kotlin.coroutines.resume

object CloudinaryHelper {
    const val CLOUD_NAME = "bwcsftpt"
    const val PRESET_VIDEOS = "megachat_videos"
    const val PRESET_IMAGES = "megachat_images"
    const val PRESET_VOICE_MESSAGES = "megachat_voice_messages"
    private const val VIDEO_CHUNK_SIZE = 6 * 1024 * 1024 // 6MB chunk size

    private data class UploadResumeState(
        val tempFile: File,
        val uniqueUploadId: String,
        val totalSize: Long,
        val uploadedBytes: Long
    )

    private val activeVideoUploads = ConcurrentHashMap<String, UploadResumeState>()

    private class CountingBytesRequestBody(
        private val bytes: ByteArray,
        private val contentType: MediaType?,
        private val onBytesWritten: (Long) -> Unit
    ) : RequestBody() {
        override fun contentType(): MediaType? = contentType
        override fun contentLength(): Long = bytes.size.toLong()
        override fun writeTo(sink: BufferedSink) {
            val bufferStep = 32 * 1024
            var offset = 0
            while (offset < bytes.size) {
                val count = minOf(bufferStep, bytes.size - offset)
                sink.write(bytes, offset, count)
                offset += count
                onBytesWritten(offset.toLong())
            }
        }
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    data class CloudinaryResult(
        val url: String,
        val cloudinaryId: String,
        val mediaType: String, // "image", "video", "video_note", "voice_note"
        val thumbnailUrl: String? = null,
        val duration: Int = 0,
        val deleteToken: String? = null,
        val width: Int? = null,
        val height: Int? = null,
        val fileSize: Long? = null,
        val mimeType: String? = null
    )

    private val deleteTokensByPublicId = ConcurrentHashMap<String, String>()

    private fun rememberDeleteToken(publicId: String, token: String?) {
        if (publicId.isNotBlank() && !token.isNullOrBlank()) {
            deleteTokensByPublicId[publicId] = token
        }
    }

    fun getOptimizedImage(url: String): String {
        if (!url.contains("cloudinary")) return url
        if (url.contains("q_auto")) return url
        return url.replace("/upload/", "/upload/q_auto,f_auto,w_800/")
    }

    fun applyDataSaverTransform(url: String, isVideo: Boolean): String {
        if (url.isBlank() || !url.contains("cloudinary") || !url.contains("/upload/")) return url
        if (url.contains("q_auto:good")) return url
        val transform = if (isVideo) "q_auto:good,w_1280,h_720,c_limit" else "q_auto:good,w_1280"
        return url.replace("/upload/", "/upload/$transform/")
    }

    suspend fun compressImageForDataSaver(context: Context, uri: Uri): File? = withContext(Dispatchers.IO) {
        var sourceBitmap: Bitmap? = null
        var scaledBitmap: Bitmap? = null
        try {
            val resolver = context.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            val origWidth = boundsOpts.outWidth
            val origHeight = boundsOpts.outHeight
            if (origWidth <= 0 || origHeight <= 0) return@withContext null

            val exifRotationDegrees = runCatching {
                resolver.openInputStream(uri)?.use { stream ->
                    when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            }.getOrDefault(0f)

            val effectiveWidth = if (exifRotationDegrees == 90f || exifRotationDegrees == 270f) origHeight else origWidth
            var inSampleSize = 1
            while ((effectiveWidth / inSampleSize) > 2560) {
                inSampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                ?: return@withContext null
            sourceBitmap = if (exifRotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(exifRotationDegrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val maxTargetWidth = 1280
            val finalBitmap = if (sourceBitmap.width > maxTargetWidth) {
                val targetHeight = ((sourceBitmap.height.toFloat() / sourceBitmap.width.toFloat()) * maxTargetWidth).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(sourceBitmap, maxTargetWidth, targetHeight, true).also {
                    scaledBitmap = it
                }
            } else {
                sourceBitmap
            }

            val cacheDir = File(context.cacheDir, "data_saver_tmp").apply { mkdirs() }
            val outFile = File(cacheDir, "ds_img_${System.currentTimeMillis()}_${(1000..9999).random()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 80, fos)
                fos.flush()
            }
            if (outFile.exists() && outFile.length() > 0L) outFile else null
        } catch (e: Exception) {
            Log.w("CloudinaryHelper", "DataSaver image compression fallback to original: ${e.message}")
            null
        } finally {
            runCatching {
                if (scaledBitmap != null && scaledBitmap !== sourceBitmap) scaledBitmap?.recycle()
                sourceBitmap?.recycle()
            }
        }
    }

    @OptIn(UnstableApi::class)
    suspend fun compressVideoForDataSaver(context: Context, uri: Uri): File? = withContext(Dispatchers.IO) {
        val cacheDir = File(context.cacheDir, "data_saver_tmp").apply { mkdirs() }
        val inputCopy = File(cacheDir, "ds_in_${System.currentTimeMillis()}_${(1000..9999).random()}.mp4")
        val outFile = File(cacheDir, "ds_vid_${System.currentTimeMillis()}_${(1000..9999).random()}.mp4")
        var activeTransformer: Transformer? = null
        try {
            val resolver = context.contentResolver
            val copied = resolver.openInputStream(uri)?.use { input ->
                inputCopy.outputStream().use { output -> input.copyTo(output, bufferSize = 32 * 1024) }
                true
            } ?: false
            if (!copied || !inputCopy.exists() || inputCopy.length() <= 0L) {
                inputCopy.delete()
                return@withContext null
            }

            var rawWidth = 0
            var rawHeight = 0
            var rotation = 0
            runCatching {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(inputCopy.absolutePath)
                rawWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                rawHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                retriever.release()
            }
            val displayWidth = if (rotation == 90 || rotation == 270) rawHeight else rawWidth
            val displayHeight = if (rotation == 90 || rotation == 270) rawWidth else rawHeight

            val videoEffects = mutableListOf<Effect>(
                FrameDropEffect.createDefaultFrameDropEffect(30f)
            )
            if (displayWidth > 0 && displayHeight > 0 && (displayWidth > 1280 || displayHeight > 720)) {
                val scaleW = 1280f / displayWidth.toFloat()
                val scaleH = 720f / displayHeight.toFloat()
                val scale = minOf(scaleW, scaleH, 1f)
                val targetH = ((displayHeight * scale).toInt() and 1.inv()).coerceAtLeast(240)
                videoEffects.add(Presentation.createForHeight(targetH))
            }

            val inputUri = Uri.fromFile(inputCopy)
            val mainHandler = Handler(Looper.getMainLooper())
            val succeeded = withTimeoutOrNull(60_000L) {
                suspendCancellableCoroutine<Boolean> { cont ->
                    mainHandler.post {
                        runCatching {
                            val encoderFactory = DefaultEncoderFactory.Builder(context.applicationContext)
                                .setRequestedVideoEncoderSettings(
                                    VideoEncoderSettings.Builder()
                                        .setBitrate(2_500_000)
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
                                        Log.w("CloudinaryHelper", "DataSaver video transcode error: ${exportException.message}")
                                        if (cont.isActive) cont.resume(false)
                                    }
                                })
                                .build()
                            activeTransformer = transformer
                            val editedMediaItem = EditedMediaItem.Builder(
                                androidx.media3.common.MediaItem.fromUri(inputUri)
                            )
                                .setEffects(Effects(emptyList(), videoEffects))
                                .build()
                            transformer.start(editedMediaItem, outFile.absolutePath)
                        }.onFailure { err ->
                            Log.w("CloudinaryHelper", "DataSaver Transformer start failed: ${err.message}")
                            if (cont.isActive) cont.resume(false)
                        }
                    }
                    cont.invokeOnCancellation {
                        mainHandler.post { runCatching { activeTransformer?.cancel() } }
                    }
                }
            } ?: false

            if (succeeded && outFile.exists() && outFile.length() in 1L until inputCopy.length()) {
                outFile
            } else {
                mainHandler.post { runCatching { activeTransformer?.cancel() } }
                outFile.delete()
                null
            }
        } catch (e: Exception) {
            Log.w("CloudinaryHelper", "DataSaver video compression fallback to original: ${e.message}")
            outFile.delete()
            null
        } finally {
            inputCopy.delete()
        }
    }

    // Upload ONE image - used for POSTS + CHATS
    suspend fun uploadImage(
        context: Context,
        uri: Uri,
        folder: String,
        compressForDataSaver: Boolean = false,
        onProgress: ((Int) -> Unit)? = null
    ): CloudinaryResult? = withContext(Dispatchers.IO) {
        var compressedFile: File? = null
        try {
            val resolver = context.contentResolver
            val mimeType: String
            val bytes: ByteArray
            if (compressForDataSaver) {
                compressedFile = compressImageForDataSaver(context, uri)
            }
            if (compressedFile != null && compressedFile.exists() && compressedFile.length() > 0L) {
                mimeType = "image/jpeg"
                bytes = compressedFile.readBytes()
                val origLen = runCatching {
                    resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
                }.getOrDefault(0L)
                if (origLen > bytes.size.toLong()) {
                    LocalStorageAndNetworkManager.recordDataSavedBytes(context, origLen - bytes.size.toLong())
                }
            } else {
                mimeType = resolver.getType(uri) ?: "image/jpeg"
                val inputStream: InputStream = resolver.openInputStream(uri) ?: return@withContext null
                bytes = inputStream.use { it.readBytes() }
            }
            if (bytes.isEmpty()) return@withContext null

            val totalSize = bytes.size.toLong().coerceAtLeast(1L)
            var lastReportedPct = 0
            onProgress?.invoke(0)

            val fileName = "img_${System.currentTimeMillis()}.${if (mimeType.contains("png")) "png" else "jpg"}"
            val requestFile = CountingBytesRequestBody(
                bytes = bytes,
                contentType = mimeType.toMediaTypeOrNull(),
                onBytesWritten = { written ->
                    val pct = ((written.toDouble() / totalSize.toDouble()) * 99.0).toInt().coerceIn(1, 99)
                    if (pct > lastReportedPct) {
                        lastReportedPct = pct
                        onProgress?.invoke(pct)
                    }
                }
            )

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", fileName, requestFile)
                .addFormDataPart("upload_preset", PRESET_IMAGES)
                .addFormDataPart("folder", folder)
                .build()

            val request = Request.Builder()
                .url("https://api.cloudinary.com/v1_1/$CLOUD_NAME/image/upload")
                .post(requestBody)
                .build()

            val response = httpClient.newCall(request).execute()
            LocalStorageAndNetworkManager.recordSentBytes(context, totalSize, TrafficCategory.MEDIA)
            val responseBody = response.body?.string().orEmpty()
            if (responseBody.isNotEmpty()) {
                LocalStorageAndNetworkManager.recordReceivedBytes(context, responseBody.toByteArray().size.toLong(), TrafficCategory.MEDIA)
            }
            if (!response.isSuccessful) {
                Log.e("CloudinaryHelper", "Image upload failed: HTTP ${response.code} -> $responseBody")
                return@withContext null
            }

            val json = JSONObject(responseBody)
            val rawSecureUrl = json.optString("secure_url").ifBlank { json.optString("url") }
            val secureUrl = rawSecureUrl
            val publicId = json.optString("public_id")
            val deleteToken = json.optString("delete_token").ifBlank { null }

            if (secureUrl.isNotBlank()) {
                rememberDeleteToken(publicId, deleteToken)
                onProgress?.invoke(100)
                Log.d("CloudinaryHelper", "Image uploaded successfully: $secureUrl (id: $publicId)")
                val format = json.optString("format").trim().lowercase()
                val resolvedMime = when {
                    format == "png" -> "image/png"
                    format == "webp" -> "image/webp"
                    format == "gif" -> "image/gif"
                    format == "jpg" || format == "jpeg" -> "image/jpeg"
                    else -> mimeType
                }
                CloudinaryResult(
                    url = secureUrl,
                    cloudinaryId = publicId,
                    mediaType = "image",
                    thumbnailUrl = null,
                    duration = 0,
                    deleteToken = deleteToken,
                    width = json.optInt("width", 0).takeIf { it > 0 },
                    height = json.optInt("height", 0).takeIf { it > 0 },
                    fileSize = json.optLong("bytes", 0L).takeIf { it > 0L },
                    mimeType = resolvedMime
                )
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("CloudinaryHelper", "Exception during image upload: ${e.message}", e)
            null
        } finally {
            compressedFile?.delete()
        }
    }

    // Upload ONE video - resilient chunked upload with retries, auto-compression for large files, and /auto fallback
    suspend fun uploadVideoChunked(
        context: Context,
        uri: Uri,
        folder: String,
        resumeKey: String? = null,
        compressForDataSaver: Boolean = false,
        onProgress: ((Int) -> Unit)? = null
    ): CloudinaryResult? = withContext(Dispatchers.IO) {
        suspend fun copyUriToUploadFile(targetFile: File, tryCompress: Boolean): Boolean {
            var compressed: File? = null
            return try {
                if (tryCompress) {
                    compressed = compressVideoForDataSaver(context, uri)
                }
                if (compressed != null && compressed.exists() && compressed.length() > 0L) {
                    compressed.inputStream().use { input ->
                        targetFile.outputStream().use { out -> input.copyTo(out, bufferSize = 32 * 1024) }
                    }
                    true
                } else if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    val srcFile = File(uri.path!!)
                    if (!srcFile.exists() || srcFile.length() <= 0L) return false
                    srcFile.inputStream().use { input ->
                        targetFile.outputStream().use { out -> input.copyTo(out, bufferSize = 32 * 1024) }
                    }
                    true
                } else {
                    val inputStream: InputStream = context.contentResolver.openInputStream(uri) ?: return false
                    inputStream.use { input ->
                        targetFile.outputStream().use { out -> input.copyTo(out, bufferSize = 32 * 1024) }
                    }
                    true
                }
            } catch (e: Exception) {
                Log.w("CloudinaryHelper", "Failed preparing video upload file: ${e.message}")
                false
            } finally {
                compressed?.delete()
            }
        }

        suspend fun attemptUploadFile(
            fileToUpload: File,
            mimeType: String,
            endpointType: String,
            uploadId: String,
            startOffset: Long,
            resumeState: UploadResumeState?
        ): CloudinaryResult? {
            val totalSize = fileToUpload.length()
            if (totalSize <= 0L) return null
            val chunkSize = VIDEO_CHUNK_SIZE.toLong()
            val endpointUrl = "https://api.cloudinary.com/v1_1/$CLOUD_NAME/$endpointType/upload"
            var lastReportedPct = ((startOffset.toDouble() / totalSize.toDouble()) * 99.0).toInt().coerceIn(0, 99)
            onProgress?.invoke(lastReportedPct)

            fun reportProgress(bytesSentSoFar: Long) {
                val pct = ((bytesSentSoFar.toDouble() / totalSize.toDouble()) * 99.0).toInt().coerceIn(0, 99)
                if (pct > lastReportedPct) {
                    lastReportedPct = pct
                    onProgress?.invoke(pct)
                }
            }

            if (totalSize <= chunkSize) {
                val fileName = "vid_${System.currentTimeMillis()}.mp4"
                for (attempt in 1..3) {
                    try {
                        val fileBytes = fileToUpload.readBytes()
                        val requestFile = CountingBytesRequestBody(
                            bytes = fileBytes,
                            contentType = mimeType.toMediaTypeOrNull(),
                            onBytesWritten = { written -> reportProgress(written) }
                        )
                        val requestBody = MultipartBody.Builder()
                            .setType(MultipartBody.FORM)
                            .addFormDataPart("file", fileName, requestFile)
                            .addFormDataPart("upload_preset", PRESET_VIDEOS)
                            .addFormDataPart("folder", folder)
                            .build()
                        val request = Request.Builder()
                            .url(endpointUrl)
                            .post(requestBody)
                            .build()
                        httpClient.newCall(request).execute().use { response ->
                            LocalStorageAndNetworkManager.recordSentBytes(context, fileBytes.size.toLong(), TrafficCategory.MEDIA)
                            val responseBody = response.body?.string().orEmpty()
                            if (responseBody.isNotEmpty()) {
                                LocalStorageAndNetworkManager.recordReceivedBytes(context, responseBody.toByteArray().size.toLong(), TrafficCategory.MEDIA)
                            }
                            if (response.isSuccessful) {
                                val json = JSONObject(responseBody)
                                val secureUrl = json.optString("secure_url").ifBlank { json.optString("url") }
                                val publicId = json.optString("public_id")
                                val deleteToken = json.optString("delete_token").ifBlank { null }
                                val duration = json.optDouble("duration", 0.0).toInt()
                                val thumbnailUrl = if (secureUrl.isNotBlank()) {
                                    secureUrl.replace(Regex("""\.[a-zA-Z0-9]+$"""), ".jpg")
                                } else null
                                if (secureUrl.isNotBlank()) {
                                    rememberDeleteToken(publicId, deleteToken)
                                    onProgress?.invoke(100)
                                    val format = json.optString("format").trim().lowercase()
                                    val resolvedMime = if (format.isNotBlank()) "video/$format" else mimeType
                                    return CloudinaryResult(
                                        url = secureUrl,
                                        cloudinaryId = publicId,
                                        mediaType = "video",
                                        thumbnailUrl = thumbnailUrl,
                                        duration = duration,
                                        deleteToken = deleteToken,
                                        width = json.optInt("width", 0).takeIf { it > 0 },
                                        height = json.optInt("height", 0).takeIf { it > 0 },
                                        fileSize = json.optLong("bytes", 0L).takeIf { it > 0L },
                                        mimeType = resolvedMime
                                    )
                                }
                            } else {
                                Log.e("CloudinaryHelper", "Video upload attempt $attempt failed ($endpointType): HTTP ${response.code} -> $responseBody")
                                if (response.code in 400..499 && response.code != 408 && response.code != 429) {
                                    return null
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.w("CloudinaryHelper", "Video upload attempt $attempt exception ($endpointType): ${e.message}")
                    }
                    if (attempt < 3) kotlinx.coroutines.delay(700L * attempt)
                }
                return null
            } else {
                var offset = startOffset.coerceIn(0L, totalSize)
                var finalResult: CloudinaryResult? = null
                RandomAccessFile(fileToUpload, "r").use { raf ->
                    while (offset < totalSize) {
                        val currentChunkSize = minOf(chunkSize, totalSize - offset).toInt()
                        val chunkBytes = ByteArray(currentChunkSize)
                        raf.seek(offset)
                        raf.readFully(chunkBytes)

                        val startByte = offset
                        val endByte = offset + currentChunkSize - 1L
                        val chunkBaseOffset = offset

                        var chunkSuccess = false
                        var lastChunkBody = ""
                        for (attempt in 1..3) {
                            try {
                                val requestFile = CountingBytesRequestBody(
                                    bytes = chunkBytes,
                                    contentType = "application/octet-stream".toMediaTypeOrNull(),
                                    onBytesWritten = { writtenInChunk ->
                                        reportProgress(chunkBaseOffset + writtenInChunk)
                                    }
                                )
                                val requestBody = MultipartBody.Builder()
                                    .setType(MultipartBody.FORM)
                                    .addFormDataPart("file", "blob", requestFile)
                                    .addFormDataPart("upload_preset", PRESET_VIDEOS)
                                    .addFormDataPart("folder", folder)
                                    .build()
                                val request = Request.Builder()
                                    .url(endpointUrl)
                                    .addHeader("Content-Range", "bytes $startByte-$endByte/$totalSize")
                                    .addHeader("X-Unique-Upload-Id", uploadId)
                                    .post(requestBody)
                                    .build()
                                httpClient.newCall(request).execute().use { response ->
                                    LocalStorageAndNetworkManager.recordSentBytes(context, currentChunkSize.toLong(), TrafficCategory.MEDIA)
                                    val responseBody = response.body?.string().orEmpty()
                                    if (responseBody.isNotEmpty()) {
                                        LocalStorageAndNetworkManager.recordReceivedBytes(context, responseBody.toByteArray().size.toLong(), TrafficCategory.MEDIA)
                                    }
                                    if (response.isSuccessful) {
                                        chunkSuccess = true
                                        lastChunkBody = responseBody
                                    } else {
                                        Log.e("CloudinaryHelper", "Chunked upload attempt $attempt failed at $startByte-$endByte: HTTP ${response.code} -> $responseBody")
                                        if (response.code in 400..499 && response.code != 408 && response.code != 429) {
                                            return null
                                        }
                                    }
                                }
                                if (chunkSuccess) break
                            } catch (e: Exception) {
                                Log.w("CloudinaryHelper", "Chunked upload attempt $attempt exception at $startByte-$endByte: ${e.message}")
                            }
                            if (attempt < 3) kotlinx.coroutines.delay(700L * attempt)
                        }

                        if (!chunkSuccess) return null

                        offset += currentChunkSize
                        if (resumeKey != null && resumeState != null) {
                            activeVideoUploads[resumeKey] = resumeState.copy(uploadedBytes = offset)
                        }
                        reportProgress(offset)

                        if (offset >= totalSize && lastChunkBody.isNotBlank()) {
                            val json = JSONObject(lastChunkBody)
                            val secureUrl = json.optString("secure_url").ifBlank { json.optString("url") }
                            val publicId = json.optString("public_id")
                            val deleteToken = json.optString("delete_token").ifBlank { null }
                            val duration = json.optDouble("duration", 0.0).toInt()
                            val thumbnailUrl = if (secureUrl.isNotBlank()) {
                                secureUrl.replace(Regex("""\.[a-zA-Z0-9]+$"""), ".jpg")
                            } else null
                            if (secureUrl.isNotBlank()) {
                                rememberDeleteToken(publicId, deleteToken)
                                onProgress?.invoke(100)
                                val format = json.optString("format").trim().lowercase()
                                val resolvedMime = if (format.isNotBlank()) "video/$format" else mimeType
                                finalResult = CloudinaryResult(
                                    url = secureUrl,
                                    cloudinaryId = publicId,
                                    mediaType = "video",
                                    thumbnailUrl = thumbnailUrl,
                                    duration = duration,
                                    deleteToken = deleteToken,
                                    width = json.optInt("width", 0).takeIf { it > 0 },
                                    height = json.optInt("height", 0).takeIf { it > 0 },
                                    fileSize = json.optLong("bytes", 0L).takeIf { it > 0L },
                                    mimeType = resolvedMime
                                )
                            }
                        }
                    }
                }
                return finalResult
            }
        }

        var tempFileToCleanup: File? = null
        var compressedFallbackFile: File? = null
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "video/mp4"
            val existingState = resumeKey?.let { activeVideoUploads[it] }
                ?.takeIf { it.tempFile.exists() && it.tempFile.length() == it.totalSize && it.totalSize > 0L }

            val state: UploadResumeState = if (existingState != null) {
                existingState
            } else {
                val uploadCacheDir = File(context.cacheDir, "upload_tmp").apply { mkdirs() }
                val safeKey = (resumeKey ?: "vid_${System.currentTimeMillis()}_${(1000..9999).random()}")
                    .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val tmpFile = File(uploadCacheDir, "upload_$safeKey.mp4")

                val prepared = copyUriToUploadFile(tmpFile, tryCompress = compressForDataSaver)
                if (!prepared || !tmpFile.exists() || tmpFile.length() <= 0L) {
                    tmpFile.delete()
                    return@withContext null
                }
                // Auto-compress very large raw videos (> 45MB) to prevent Cloudinary size/timeout failure
                if (!compressForDataSaver && tmpFile.length() > 45L * 1024L * 1024L) {
                    val autoCompressed = compressVideoForDataSaver(context, uri)
                    if (autoCompressed != null && autoCompressed.exists() && autoCompressed.length() in 1L until tmpFile.length()) {
                        autoCompressed.inputStream().use { input ->
                            tmpFile.outputStream().use { out -> input.copyTo(out, bufferSize = 32 * 1024) }
                        }
                        autoCompressed.delete()
                    } else {
                        autoCompressed?.delete()
                    }
                }
                val newState = UploadResumeState(
                    tempFile = tmpFile,
                    uniqueUploadId = "vid_${System.currentTimeMillis()}_${(1000..9999).random()}",
                    totalSize = tmpFile.length(),
                    uploadedBytes = 0L
                )
                if (resumeKey != null) {
                    activeVideoUploads[resumeKey] = newState
                } else {
                    tempFileToCleanup = tmpFile
                }
                newState
            }

            var result = attemptUploadFile(
                fileToUpload = state.tempFile,
                mimeType = mimeType,
                endpointType = "video",
                uploadId = state.uniqueUploadId,
                startOffset = state.uploadedBytes,
                resumeState = state
            )

            // Fallback 1: try /auto/upload if /video/upload rejected the container/codec
            if (result == null) {
                result = attemptUploadFile(
                    fileToUpload = state.tempFile,
                    mimeType = mimeType,
                    endpointType = "auto",
                    uploadId = "auto_${System.currentTimeMillis()}_${(1000..9999).random()}",
                    startOffset = 0L,
                    resumeState = null
                )
            }

            // Fallback 2: compress large/recorded video and retry
            if (result == null && !compressForDataSaver) {
                compressedFallbackFile = compressVideoForDataSaver(context, uri)
                if (compressedFallbackFile != null && compressedFallbackFile.exists() && compressedFallbackFile.length() > 0L) {
                    result = attemptUploadFile(
                        fileToUpload = compressedFallbackFile,
                        mimeType = "video/mp4",
                        endpointType = "video",
                        uploadId = "cmp_${System.currentTimeMillis()}_${(1000..9999).random()}",
                        startOffset = 0L,
                        resumeState = null
                    ) ?: attemptUploadFile(
                        fileToUpload = compressedFallbackFile,
                        mimeType = "video/mp4",
                        endpointType = "auto",
                        uploadId = "cmpauto_${System.currentTimeMillis()}_${(1000..9999).random()}",
                        startOffset = 0L,
                        resumeState = null
                    )
                }
            }

            if (result != null) {
                resumeKey?.let { activeVideoUploads.remove(it) }
                state.tempFile.delete()
            }
            result
        } catch (e: Exception) {
            Log.e("CloudinaryHelper", "Exception during chunked video upload: ${e.message}", e)
            null
        } finally {
            compressedFallbackFile?.delete()
            tempFileToCleanup?.delete()
        }
    }

    suspend fun uploadVideo(
        context: Context,
        uri: Uri,
        folder: String,
        compressForDataSaver: Boolean = false,
        onProgress: ((Int) -> Unit)? = null
    ): CloudinaryResult? =
        uploadVideoChunked(
            context = context,
            uri = uri,
            folder = folder,
            compressForDataSaver = compressForDataSaver,
            onProgress = onProgress
        )

    suspend fun uploadVoiceNote(
        context: Context,
        fileOrUri: String,
        durationSeconds: Int = 0,
        uploadPreset: String = PRESET_VOICE_MESSAGES,
        onProgress: ((Int) -> Unit)? = null
    ): CloudinaryResult? = withContext(Dispatchers.IO) {
        if (fileOrUri.isBlank()) return@withContext null
        try {
            val bytes = when {
                fileOrUri.startsWith("content://") || fileOrUri.startsWith("file://") -> {
                    val uri = Uri.parse(fileOrUri)
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }
                else -> {
                    val file = File(fileOrUri)
                    if (file.exists() && file.length() > 0L) file.readBytes() else null
                }
            }
            if (bytes == null || bytes.isEmpty()) return@withContext null

            val totalBytes = bytes.size.toLong().coerceAtLeast(1L)
            var lastReportedPct = 0
            onProgress?.invoke(0)

            val countingBody = CountingBytesRequestBody(
                bytes = bytes,
                contentType = "audio/mp4".toMediaTypeOrNull()
            ) { written ->
                val pct = ((written.toDouble() / totalBytes.toDouble()) * 95.0).toInt().coerceIn(0, 95)
                if (pct > lastReportedPct) {
                    lastReportedPct = pct
                    onProgress?.invoke(pct)
                }
            }

            val resolvedPreset = uploadPreset.ifBlank { PRESET_VOICE_MESSAGES }
            val fileName = "voice_note_${System.currentTimeMillis()}.m4a"
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", fileName, countingBody)
                .addFormDataPart("upload_preset", resolvedPreset)
                .addFormDataPart("folder", resolvedPreset)
                .build()

            val request = Request.Builder()
                .url("https://api.cloudinary.com/v1_1/$CLOUD_NAME/auto/upload")
                .post(requestBody)
                .build()

            val response = httpClient.newCall(request).execute()
            LocalStorageAndNetworkManager.recordSentBytes(context, totalBytes, TrafficCategory.MEDIA)
            val bodyStr = response.body?.string().orEmpty()
            if (bodyStr.isNotEmpty()) {
                LocalStorageAndNetworkManager.recordReceivedBytes(context, bodyStr.toByteArray().size.toLong(), TrafficCategory.MEDIA)
            }
            if (!response.isSuccessful) {
                Log.e("CloudinaryHelper", "Voice note upload failed HTTP ${response.code}: $bodyStr")
                return@withContext null
            }

            val json = JSONObject(bodyStr)
            val secureUrl = json.optString("secure_url").ifBlank { json.optString("url") }
            if (secureUrl.isBlank()) return@withContext null
            val publicId = json.optString("public_id")
            val deleteToken = json.optString("delete_token").ifBlank { null }
            val resolvedDuration = json.optDouble("duration", 0.0).toInt().takeIf { it > 0 } ?: durationSeconds
            rememberDeleteToken(publicId, deleteToken)

            // Cache uploaded audio under chat_media so local playback hits disk immediately
            runCatching {
                val mediaDir = File(context.filesDir, "chat_media").apply { mkdirs() }
                val leafName = secureUrl.substringAfterLast("/").substringBefore("?").ifBlank { fileName }
                val cachedFile = File(mediaDir, leafName)
                cachedFile.writeBytes(bytes)
            }

            onProgress?.invoke(100)
            val format = json.optString("format").trim().lowercase()
            val resolvedMime = when (format) {
                "mp3" -> "audio/mpeg"
                "ogg" -> "audio/ogg"
                "wav" -> "audio/wav"
                "aac" -> "audio/aac"
                "m4a", "mp4" -> "audio/mp4"
                else -> "audio/mp4"
            }
            CloudinaryResult(
                url = secureUrl,
                cloudinaryId = publicId,
                mediaType = "voice_note",
                thumbnailUrl = null,
                duration = resolvedDuration,
                deleteToken = deleteToken,
                width = null,
                height = null,
                fileSize = json.optLong("bytes", 0L).takeIf { it > 0L } ?: totalBytes,
                mimeType = resolvedMime
            )
        } catch (e: Exception) {
            Log.e("CloudinaryHelper", "uploadVoiceNote exception: ${e.message}", e)
            null
        }
    }

    suspend fun uploadVideoNote(
        context: Context,
        fileOrUri: String,
        durationSeconds: Int = 0,
        compressForDataSaver: Boolean = false,
        onProgress: ((Int) -> Unit)? = null
    ): CloudinaryResult? = withContext(Dispatchers.IO) {
        if (fileOrUri.isBlank()) return@withContext null
        try {
            val uri = when {
                fileOrUri.startsWith("content://") || fileOrUri.startsWith("file://") -> Uri.parse(fileOrUri)
                else -> Uri.fromFile(File(fileOrUri))
            }
            val uploaded = uploadVideoChunked(
                context = context,
                uri = uri,
                folder = PRESET_VIDEOS,
                compressForDataSaver = compressForDataSaver,
                onProgress = onProgress
            ) ?: return@withContext null

            val resolvedDuration = durationSeconds.takeIf { it > 0 } ?: uploaded.duration.coerceAtLeast(1)
            runCatching {
                val srcFile = File(fileOrUri.removePrefix("file://"))
                if (srcFile.exists() && srcFile.length() > 0L) {
                    val mediaDir = File(context.filesDir, "chat_media").apply { mkdirs() }
                    val leafName = uploaded.url.substringAfterLast("/").substringBefore("?")
                        .ifBlank { "video_note_${System.currentTimeMillis()}.mp4" }
                    val cachedFile = File(mediaDir, leafName)
                    if (!cachedFile.exists() || cachedFile.length() <= 0L) {
                        srcFile.copyTo(cachedFile, overwrite = true)
                    }
                }
            }

            uploaded.copy(
                mediaType = "video_note",
                duration = resolvedDuration
            )
        } catch (e: Exception) {
            Log.e("CloudinaryHelper", "uploadVideoNote exception: ${e.message}", e)
            null
        }
    }

    // Upload MULTIPLE in parallel - for POSTS + CHATS - same function!
    suspend fun uploadMultiple(
        context: Context,
        uris: List<Uri>,
        folder: String,
        compressForDataSaver: Boolean = false,
        onProgress: ((Int) -> Unit)? = null
    ): List<CloudinaryResult> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext emptyList()
        val progressByIndex = AtomicIntegerArray(uris.size)
        val totalItems = uris.size
        var lastOverall = -1
        fun emitOverall(index: Int, pct: Int) {
            progressByIndex.set(index, pct.coerceIn(0, 100))
            var sum = 0
            for (i in 0 until totalItems) {
                sum += progressByIndex.get(i)
            }
            val avg = (sum / totalItems).coerceIn(0, 100)
            if (avg > lastOverall) {
                lastOverall = avg
                onProgress?.invoke(avg)
            }
        }
        coroutineScope {
            uris.mapIndexed { index, uri ->
                async(Dispatchers.IO) {
                    val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase()
                    val path = uri.toString().lowercase()
                    val isVideo = mime.startsWith("video") || path.endsWith(".mp4") || path.endsWith(".mov") || path.endsWith(".mkv") || path.endsWith(".webm")

                    val targetFolder = if (isVideo) {
                        if (folder == "megachat_images") "megachat_videos" else folder
                    } else {
                        folder
                    }

                    if (isVideo) {
                        uploadVideo(
                            context = context,
                            uri = uri,
                            folder = targetFolder,
                            compressForDataSaver = compressForDataSaver
                        ) { pct -> emitOverall(index, pct) }
                    } else {
                        uploadImage(
                            context = context,
                            uri = uri,
                            folder = targetFolder,
                            compressForDataSaver = compressForDataSaver
                        ) { pct -> emitOverall(index, pct) }
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    fun extractPublicIdFromUrl(url: String): String? {
        val clean = url.trim().substringBefore("?")
        if (!clean.contains("res.cloudinary.com", ignoreCase = true) || !clean.contains("/upload/")) return null
        val afterUpload = clean.substringAfter("/upload/")
        val withoutVersion = afterUpload.replace(Regex("^v\\d+/"), "")
        val noExt = withoutVersion.substringBeforeLast(".")
        return noExt.takeIf { it.isNotBlank() }
    }

    fun buildVideoThumbnailUrl(videoUrl: String): String {
        val clean = videoUrl.trim()
        if (!clean.contains("res.cloudinary.com", ignoreCase = true)) return ""
        val withoutQuery = clean.substringBefore("?")
        return if (withoutQuery.contains("/video/upload/")) {
            withoutQuery.replace(Regex("\\.(mp4|mov|webm|mkv|m4v)$", RegexOption.IGNORE_CASE), ".jpg")
        } else ""
    }

    suspend fun deleteMediaByIds(context: Context, publicIds: List<String>): Int = withContext(Dispatchers.IO) {
        val uniqueIds = publicIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (uniqueIds.isEmpty()) return@withContext 0
        var deletedCount = 0
        val edgeDeleted = runCatching {
            SupabaseClient.deleteCloudinaryAssets(uniqueIds)
        }.getOrDefault(false)
        if (edgeDeleted) {
            deletedCount += uniqueIds.size
        }
        val mediaDir = File(context.filesDir, "chat_media")
        for (publicId in uniqueIds) {
            val token = deleteTokensByPublicId.remove(publicId)
            if (!token.isNullOrBlank()) {
                val ok = runCatching {
                    val body = MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("token", token)
                        .build()
                    val req = Request.Builder()
                        .url("https://api.cloudinary.com/v1_1/$CLOUD_NAME/delete_by_token")
                        .post(body)
                        .build()
                    httpClient.newCall(req).execute().use { it.isSuccessful }
                }.getOrDefault(false)
                if (ok) deletedCount++
            }
            // Clean any locally cached file matching the publicId
            val leafName = publicId.substringAfterLast("/")
            if (leafName.isNotBlank() && mediaDir.exists()) {
                mediaDir.listFiles()?.filter { it.name.contains(leafName) }?.forEach { it.delete() }
            }
        }
        Log.d("CloudinaryHelper", "Processed deletion for ${uniqueIds.size} cloudinary_ids (edge=$edgeDeleted, remote tokens deleted: $deletedCount)")
        uniqueIds.size
    }

    // Local caching helper for offline viewing and playback with real download progress
    suspend fun cacheMediaLocally(
        context: Context,
        url: String,
        onProgress: ((Int) -> Unit)? = null
    ): File? = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext null
        if (url.startsWith("file://") || url.startsWith("content://")) {
            onProgress?.invoke(100)
            return@withContext File(Uri.parse(url).path ?: "")
        }

        try {
            val mediaDir = File(context.filesDir, "chat_media").apply { mkdirs() }
            val cleanName = url.substringAfterLast("/").substringBefore("?").ifBlank { "media_${url.hashCode()}" }
            val localFile = File(mediaDir, cleanName)
            if (localFile.exists() && localFile.length() > 0) {
                onProgress?.invoke(100)
                return@withContext localFile
            }
            val partFile = File(mediaDir, "$cleanName.part")
            val request = Request.Builder().url(url).build()
            val response = httpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val body = response.body ?: return@withContext null
                val contentLength = body.contentLength()
                var totalRead = 0L
                var lastPct = 0
                onProgress?.invoke(0)

                body.byteStream().use { input ->
                    partFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            totalRead += read
                            val pct = if (contentLength > 0L) {
                                ((totalRead.toDouble() / contentLength.toDouble()) * 99.0).toInt().coerceIn(0, 99)
                            } else {
                                (10 + (totalRead / (256 * 1024)).toInt() * 5).coerceIn(10, 95)
                            }
                            if (pct > lastPct) {
                                lastPct = pct
                                onProgress?.invoke(pct)
                            }
                        }
                    }
                }

                if (totalRead > 0L) {
                    LocalStorageAndNetworkManager.recordReceivedBytes(context, totalRead, TrafficCategory.MEDIA)
                }

                if (partFile.exists() && partFile.length() > 0) {
                    if (localFile.exists()) localFile.delete()
                    partFile.renameTo(localFile)
                    onProgress?.invoke(100)
                    return@withContext localFile
                }
            }
            partFile.delete()
            null
        } catch (e: Exception) {
            Log.e("CloudinaryHelper", "cacheMediaLocally failed: ${e.message}", e)
            null
        }
    }

    fun getLocalOrRemoteMediaUrl(context: Context, url: String): String {
        if (url.isBlank()) return url
        if (url.startsWith("file://") || url.startsWith("content://")) return url
        val cleanName = url.substringAfterLast("/").substringBefore("?").ifBlank { "media_${url.hashCode()}" }
        val localFile = File(File(context.filesDir, "chat_media"), cleanName)
        return if (localFile.exists() && localFile.length() > 0) {
            Uri.fromFile(localFile).toString()
        } else {
            url
        }
    }
}
