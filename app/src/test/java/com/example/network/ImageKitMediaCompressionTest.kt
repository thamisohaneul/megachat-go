package com.example.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import com.sun.net.httpserver.HttpServer
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImageKitMediaCompressionTest {

    private lateinit var context: Context
    private lateinit var tempDir: File
    private val recordedToasts = CopyOnWriteArrayList<String>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempDir = File(context.cacheDir, "ik_test_${System.currentTimeMillis()}").apply { mkdirs() }
        recordedToasts.clear()
        CloudinaryHelper.MEDIA_PROVIDER = CloudinaryHelper.MEDIA_PROVIDER_IMAGEKIT
        ImageKitMediaProcessor.resetTestHooks()
        ImageKitMediaProcessor.feedbackNotifier = object : ImageKitMediaProcessor.FeedbackNotifier {
            override fun showToast(context: Context, message: String) {
                recordedToasts.add(message)
            }
        }
    }

    @After
    fun tearDown() {
        ImageKitMediaProcessor.resetTestHooks()
        CloudinaryHelper.MEDIA_PROVIDER = CloudinaryHelper.MEDIA_PROVIDER_IMAGEKIT
        CloudinaryHelper.imageKitUploadUrlOverride = null
        CloudinaryHelper.imageKitAuthProviderOverride = null
        tempDir.deleteRecursively()
        File(context.cacheDir, "ik_media_tmp").deleteRecursively()
    }

    private fun createHighEntropyBitmap(width: Int, height: Int, withAlphaHole: Boolean = false): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.setHasAlpha(withAlphaHole)
        bmp.eraseColor(Color.WHITE)
        val canvas = Canvas(bmp)
        val paint = Paint()
        val rng = Random(42)
        // Natural textured tiles (~1-3MB PNG / ~200KB compressed JPEG)
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                paint.color = Color.rgb(rng.nextInt(256), rng.nextInt(256), rng.nextInt(256))
                canvas.drawRect(x.toFloat(), y.toFloat(), (x + 32).toFloat(), (y + 32).toFloat(), paint)
                x += 32
            }
            y += 32
        }
        if (withAlphaHole) {
            val clearPixels = IntArray(60 * 60) { Color.TRANSPARENT }
            bmp.setPixels(clearPixels, 0, 60, 100, 100, 60, 60)
        }
        return bmp
    }

    private fun startMockImageKitUploadServer(
        returnedUrlPrefix: String = "https://ik.imagekit.io/0j6mxvpf7o"
    ): Pair<HttpServer, CopyOnWriteArrayList<Map<String, String>>> {
        val received = CopyOnWriteArrayList<Map<String, String>>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/upload") { exchange ->
            val rawBody = exchange.requestBody.readBytes()
            val bodyStr = String(rawBody, Charsets.ISO_8859_1)
            val folderMatch = Regex("""name="folder"[^\r\n]*\r\n(?:[^\r\n]+\r\n)*\r\n([^\r\n]+)""")
                .find(bodyStr)?.groupValues?.getOrNull(1).orEmpty()
            val fileNameMatch = Regex("""name="fileName"[^\r\n]*\r\n(?:[^\r\n]+\r\n)*\r\n([^\r\n]+)""")
                .find(bodyStr)?.groupValues?.getOrNull(1) ?: "file.bin"
            received.add(
                mapOf(
                    "folder" to folderMatch,
                    "fileName" to fileNameMatch,
                    "bytes" to rawBody.size.toString()
                )
            )
            val url = "$returnedUrlPrefix/${folderMatch.trim('/')}/$fileNameMatch"
            val json = """{"url":"$url","fileId":"ik_file_${received.size}","size":${rawBody.size}}"""
            val respBytes = json.toByteArray(Charsets.UTF_8)
            exchange.sendResponseHeaders(200, respBytes.size.toLong())
            exchange.responseBody.use { it.write(respBytes) }
        }
        server.start()
        return server to received
    }

    // ==================== 5. IMAGES: LARGE PHOTO, EXIF, ALPHA PNG, OPAQUE PNG, GIF ====================

    @Test
    fun image_largePhotoWithExifAndGps_resizesMax1280_stripsExif_under500Kb() = runTest {
        val srcFile = File(tempDir, "large_photo_exif.jpg")
        val bmp = createHighEntropyBitmap(2400, 1600)
        srcFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 98, it) }
        bmp.recycle()

        // Inject EXIF rotation (90 deg -> oriented portrait 1600x2400) + GPS & camera tags
        val exifBefore = ExifInterface(srcFile.absolutePath)
        exifBefore.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
        exifBefore.setAttribute(ExifInterface.TAG_GPS_LATITUDE, "37/1,46/1,30/1")
        exifBefore.setAttribute(ExifInterface.TAG_GPS_LONGITUDE, "122/1,25/1,10/1")
        exifBefore.setAttribute(ExifInterface.TAG_MAKE, "MegaCameraPro")
        exifBefore.saveAttributes()

        val origBytes = srcFile.length()
        val processed = ImageKitMediaProcessor.processImage(context, Uri.fromFile(srcFile))
        assertNotNull(processed)
        processed!!

        assertEquals("image/jpeg", processed.mimeType)
        assertEquals("jpg", processed.extension)
        // Rotated 90 deg from 2400x1600 -> 1600x2400 -> scaled preserving aspect ratio to max 1280px height
        assertEquals(1280, maxOf(processed.width, processed.height))
        assertTrue("Expected aspect ratio preserved (portrait after 90deg EXIF)", processed.height > processed.width)
        assertTrue("Expected compressed <= 500 KB, was ${processed.finalSizeBytes}", processed.finalSizeBytes <= ImageKitMediaProcessor.IMAGE_TARGET_BYTES)
        assertTrue("Expected size reduction from $origBytes to ${processed.finalSizeBytes}", processed.finalSizeBytes < origBytes)

        val exifAfter = ExifInterface(processed.file.absolutePath)
        assertNull("GPS latitude must be stripped", exifAfter.getAttribute(ExifInterface.TAG_GPS_LATITUDE))
        assertNull("GPS longitude must be stripped", exifAfter.getAttribute(ExifInterface.TAG_GPS_LONGITUDE))
        assertNull("Camera make must be stripped", exifAfter.getAttribute(ExifInterface.TAG_MAKE))
        val afterOrient = exifAfter.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED)
        assertTrue("EXIF orientation should be stripped/normal ($afterOrient)", afterOrient == ExifInterface.ORIENTATION_UNDEFINED || afterOrient == ExifInterface.ORIENTATION_NORMAL)

        println("MATRIX_IMAGE_LARGE: orig=${origBytes}B (2400x1600+EXIF90+GPS) -> final=${processed.finalSizeBytes}B (${processed.width}x${processed.height} stripped JPG)")
    }

    @Test
    fun image_smallPhoto_neverUpscaled() = runTest {
        val srcFile = File(tempDir, "small_photo.jpg")
        val bmp = createHighEntropyBitmap(800, 600)
        srcFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        bmp.recycle()

        val origBytes = srcFile.length()
        val processed = ImageKitMediaProcessor.processImage(context, Uri.fromFile(srcFile))!!
        assertEquals(800, processed.width)
        assertEquals(600, processed.height)
        assertTrue(processed.finalSizeBytes <= ImageKitMediaProcessor.IMAGE_TARGET_BYTES)
        println("MATRIX_IMAGE_SMALL_NO_UPSCALE: orig=${origBytes}B (800x600) -> final=${processed.finalSizeBytes}B (${processed.width}x${processed.height})")
    }

    @Test
    fun image_transparentPngKeptPng_opaquePngConvertedToJpeg() = runTest {
        // Transparent PNG
        val transFile = File(tempDir, "transparent.png")
        val transBmp = createHighEntropyBitmap(600, 600, withAlphaHole = true)
        transFile.outputStream().use { transBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        transBmp.recycle()

        val transResult = ImageKitMediaProcessor.processImage(context, Uri.fromFile(transFile))!!
        assertEquals("image/png", transResult.mimeType)
        assertEquals("png", transResult.extension)

        // Opaque PNG -> must convert to JPEG
        val opaqueFile = File(tempDir, "opaque.png")
        val opaqueBmp = createHighEntropyBitmap(1500, 1000, withAlphaHole = false)
        opaqueFile.outputStream().use { opaqueBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        opaqueBmp.recycle()

        val opaqueOrig = opaqueFile.length()
        val decodedOpaque = android.graphics.BitmapFactory.decodeFile(opaqueFile.absolutePath)
        val hasAlphaDetected = decodedOpaque != null && ImageKitMediaProcessor.bitmapHasTransparency(decodedOpaque)
        val samplePixel = decodedOpaque?.getPixel(0, 0) ?: 0
        decodedOpaque?.recycle()
        val opaqueResult = ImageKitMediaProcessor.processImage(context, Uri.fromFile(opaqueFile))!!
        assertEquals(
            "Opaque PNG must convert to JPEG (hasAlphaDetected=$hasAlphaDetected, samplePixel=0x${Integer.toHexString(samplePixel)})",
            "image/jpeg",
            opaqueResult.mimeType
        )
        assertEquals("jpg", opaqueResult.extension)
        assertEquals(1280, maxOf(opaqueResult.width, opaqueResult.height))
        assertTrue(opaqueResult.finalSizeBytes <= ImageKitMediaProcessor.IMAGE_TARGET_BYTES)

        println("MATRIX_PNG_ALPHA: orig=${transFile.length()}B -> final=${transResult.finalSizeBytes}B (mime=${transResult.mimeType})")
        println("MATRIX_PNG_OPAQUE: orig=${opaqueOrig}B -> final=${opaqueResult.finalSizeBytes}B (mime=${opaqueResult.mimeType})")
    }

    @Test
    fun image_gifUnder5MbPasses_gifOver5MbFriendlyRejected() = runTest {
        val smallGif = File(tempDir, "small.gif")
        smallGif.writeBytes("GIF89a".toByteArray() + ByteArray(2048) { 1 })
        val smallRes = ImageKitMediaProcessor.processImage(context, Uri.fromFile(smallGif))
        assertNotNull(smallRes)
        assertEquals("image/gif", smallRes!!.mimeType)
        assertEquals(smallGif.length(), smallRes.finalSizeBytes)

        val hugeGif = File(tempDir, "huge.gif")
        hugeGif.writeBytes("GIF89a".toByteArray() + ByteArray(5 * 1024 * 1024 + 64))
        val hugeRes = ImageKitMediaProcessor.processImage(context, Uri.fromFile(hugeGif))
        assertNull("GIF >= 5 MB must be rejected", hugeRes)
        assertEquals("gif_too_large", ImageKitMediaProcessor.lastRejectReason)
        assertTrue(recordedToasts.any { it.contains("GIF is too large", ignoreCase = true) })

        println("MATRIX_GIF_SMALL: orig=${smallGif.length()}B -> final=${smallRes.finalSizeBytes}B (PASS)")
        println("MATRIX_GIF_OVER_5MB: orig=${hugeGif.length()}B -> REJECTED (${ImageKitMediaProcessor.lastRejectReason})")
    }

    // ==================== 7. CORRUPTED / UNREADABLE IMAGE ====================

    @Test
    fun image_corruptAndEmpty_rejectedCleanlyWithToast() = runTest {
        val corruptFile = File(tempDir, "corrupt.jpg")
        corruptFile.writeBytes(byteArrayOf(0x01, 0x02, 0x03, 0x44, 0x55, 0x66))
        val res1 = ImageKitMediaProcessor.processImage(context, Uri.fromFile(corruptFile))
        assertNull(res1)
        assertEquals("corrupt_image", ImageKitMediaProcessor.lastRejectReason)

        val missingUri = Uri.fromFile(File(tempDir, "does_not_exist.jpg"))
        val res2 = ImageKitMediaProcessor.processImage(context, missingUri)
        assertNull(res2)
        assertEquals("unreadable_image", ImageKitMediaProcessor.lastRejectReason)
        assertTrue(recordedToasts.isNotEmpty())
        println("MATRIX_CORRUPT_IMAGE: rejected cleanly (${ImageKitMediaProcessor.lastRejectReason})")
    }

    // ==================== DELIVERY URL TRANSFORMS & SUPABASE ISOLATION ====================

    @Test
    fun deliveryUrls_imageKitTransformsDisplayOnly_storiesSupabaseUntouched() {
        val storedPhoto = "https://ik.imagekit.io/0j6mxvpf7o/chats/u1_123_ab.jpg"
        val storedVideo = "https://ik.imagekit.io/0j6mxvpf7o/waves/u1_123_cd.mp4"
        val supabaseStory = "https://abcdef.supabase.co/storage/v1/object/public/stories/story_1.jpg"
        val supabaseAvatar = "https://abcdef.supabase.co/storage/v1/object/public/avatars/u1.jpg"

        assertEquals(
            "https://ik.imagekit.io/0j6mxvpf7o/chats/u1_123_ab.jpg?tr=w-720,q-80",
            CloudinaryHelper.getImageKitThumbnailUrl(storedPhoto)
        )
        assertEquals(
            "https://ik.imagekit.io/0j6mxvpf7o/chats/u1_123_ab.jpg?tr=w-1280,q-82",
            CloudinaryHelper.getImageKitFullUrl(storedPhoto)
        )
        assertEquals(
            "https://ik.imagekit.io/0j6mxvpf7o/chats/u1_123_ab.jpg?tr=w-1280,q-82",
            CloudinaryHelper.getOptimizedImage(storedPhoto)
        )
        assertEquals(
            "https://ik.imagekit.io/0j6mxvpf7o/chats/u1_123_ab.jpg?tr=w-720,q-80",
            CloudinaryHelper.applyDataSaverTransform(storedPhoto, isVideo = false)
        )
        assertEquals(
            "https://ik.imagekit.io/0j6mxvpf7o/waves/u1_123_cd.mp4/ik-thumbnail.jpg?tr=w-720,q-80",
            CloudinaryHelper.getImageKitThumbnailUrl(storedVideo)
        )
        // Stories & Supabase URLs stay untouched
        assertEquals(supabaseStory, CloudinaryHelper.getOptimizedImage(supabaseStory))
        assertEquals(supabaseStory, CloudinaryHelper.getImageKitThumbnailUrl(supabaseStory))
        assertEquals(supabaseAvatar, CloudinaryHelper.getImageKitFullUrl(supabaseAvatar))
        assertEquals(supabaseStory, CloudinaryHelper.applyDataSaverTransform(supabaseStory, isVideo = false))
    }

    // ==================== 1, 2, 3, 4. CHAT/POST/WAVE VIDEO TRIM + COMPRESSION MATRIX ====================

    private class FakeVideoBackend(
        private val inputDurationMs: Long,
        private val inputSizeBytes: Long,
        private val inputWidth: Int = 1920,
        private val inputHeight: Int = 1080,
        private val failPrimaryTranscode: Boolean = false,
        private val oversizePrimaryOutputBytes: Long? = null,
        private val failFallback480p: Boolean = false,
        private val failLosslessTrim: Boolean = false,
        private val inputAudioChannels: Int = 2,
        private val inputAudioBitrate: Int = 128_000,
        private val inputAudioCodec: String = "audio/mp4a-latm"
    ) : ImageKitMediaProcessor.VideoBackend {
        var lastSpec: ImageKitMediaProcessor.VideoEncodeSpec? = null
        val attemptedSpecs = mutableListOf<ImageKitMediaProcessor.VideoEncodeSpec>()
        var losslessTrimCalled = false
        var trimmedOutDurationMs: Long = 0L

        override fun probe(file: File): ImageKitMediaProcessor.MediaMetadata? {
            if (!file.exists() || file.length() <= 0L) return null
            val name = file.name
            return when {
                name.startsWith("vid_trim_") || name.startsWith("voice_trim_") -> {
                    ImageKitMediaProcessor.MediaMetadata(
                        durationMs = trimmedOutDurationMs,
                        width = inputWidth,
                        height = inputHeight,
                        rotationDegrees = 0,
                        audioChannelCount = inputAudioChannels,
                        audioBitrateBps = inputAudioBitrate,
                        audioCodecMime = inputAudioCodec
                    )
                }
                name.startsWith("vid_cmp_") || name.startsWith("vid_fb480_") -> {
                    val spec = lastSpec!!
                    val dims = ImageKitMediaProcessor.computeTargetDimensions(
                        inputWidth, inputHeight, spec.maxLongSide, spec.maxShortSide
                    ) ?: (inputWidth to inputHeight)
                    val targetDur = trimmedOutDurationMs.takeIf { it > 0L } ?: inputDurationMs
                    ImageKitMediaProcessor.MediaMetadata(
                        durationMs = targetDur,
                        width = dims.first,
                        height = dims.second,
                        rotationDegrees = 0
                    )
                }
                name.startsWith("voice_cmp_") -> {
                    val targetDur = trimmedOutDurationMs.takeIf { it > 0L } ?: inputDurationMs
                    ImageKitMediaProcessor.MediaMetadata(
                        durationMs = targetDur,
                        width = 0,
                        height = 0,
                        rotationDegrees = 0,
                        audioChannelCount = 1,
                        audioBitrateBps = ImageKitMediaProcessor.VOICE_TARGET_BITRATE_BPS,
                        audioCodecMime = "audio/mp4a-latm",
                        hasVideoTrack = false,
                        hasAudioTrack = true
                    )
                }
                else -> ImageKitMediaProcessor.MediaMetadata(
                    durationMs = inputDurationMs,
                    width = inputWidth,
                    height = inputHeight,
                    rotationDegrees = 0,
                    audioChannelCount = inputAudioChannels,
                    audioBitrateBps = inputAudioBitrate,
                    audioCodecMime = inputAudioCodec
                )
            }
        }

        override suspend fun losslessTrim(
            srcFile: File,
            outFile: File,
            maxDurationMs: Long,
            rotationDegrees: Int
        ): Boolean {
            losslessTrimCalled = true
            if (failLosslessTrim) return false
            trimmedOutDurationMs = minOf(inputDurationMs, maxDurationMs)
            val ratio = trimmedOutDurationMs.toDouble() / inputDurationMs.coerceAtLeast(1L).toDouble()
            val estimatedBytes = (srcFile.length() * ratio).toLong().coerceAtLeast(1024L)
            writeSparseSizedFile(outFile, estimatedBytes)
            return true
        }

        override suspend fun transcodeVideo(
            context: Context,
            srcFile: File,
            outFile: File,
            spec: ImageKitMediaProcessor.VideoEncodeSpec,
            clipEndMs: Long?,
            srcMeta: ImageKitMediaProcessor.MediaMetadata,
            cancelKey: String?,
            onProgress: (Int) -> Unit
        ): Boolean {
            lastSpec = spec
            attemptedSpecs.add(spec)
            onProgress(50)
            if (!spec.preferSoftwareEncoder && failPrimaryTranscode) return false
            if (spec.preferSoftwareEncoder && failFallback480p) return false

            val outDurationMs = clipEndMs?.let { minOf(srcMeta.durationMs, it) } ?: srcMeta.durationMs
            trimmedOutDurationMs = outDurationMs
            val estimatedBytes = if (!spec.preferSoftwareEncoder && oversizePrimaryOutputBytes != null) {
                oversizePrimaryOutputBytes
            } else {
                (((spec.videoBitrateBps + spec.audioBitrateBps).toLong() * (outDurationMs / 1000L)) / 8L)
                    .coerceAtLeast(4096L)
            }
            writeSparseSizedFile(outFile, estimatedBytes)
            onProgress(100)
            return true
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
            if (failPrimaryTranscode) return false
            val outDurMs = clipEndMs?.let { minOf(inputDurationMs, it) } ?: inputDurationMs
            trimmedOutDurationMs = outDurMs
            val estimatedBytes = ((bitrateBps.toLong() * (outDurMs / 1000L)) / 8L).coerceAtLeast(512L)
            writeSparseSizedFile(outFile, estimatedBytes)
            return true
        }

        private fun writeSparseSizedFile(file: File, sizeBytes: Long) {
            java.io.RandomAccessFile(file, "rw").use { raf ->
                raf.setLength(sizeBytes)
            }
        }
    }

    private fun makeDummyFileOfSize(name: String, sizeBytes: Long): File {
        val f = File(tempDir, name)
        java.io.RandomAccessFile(f, "rw").use { it.setLength(sizeBytes) }
        return f
    }

    @Test
    fun video_chat7Min_autoTrimsTo5Min_compresses540pUnder30Mb_andStreamsUpload() = runTest {
        val origSize = 48L * 1024L * 1024L // 48 MB 7-minute source
        val srcFile = makeDummyFileOfSize("chat_7min.mp4", origSize)
        val backend = FakeVideoBackend(inputDurationMs = 420_000L, inputSizeBytes = origSize)
        ImageKitMediaProcessor.videoBackend = backend

        val (server, uploadedCalls) = startMockImageKitUploadServer()
        try {
            val port = server.address.port
            CloudinaryHelper.imageKitUploadUrlOverride = "http://127.0.0.1:$port/upload"
            CloudinaryHelper.imageKitAuthProviderOverride = {
                CloudinaryHelper.ImageKitAuthParams("tok", 1999999999L, "sig")
            }

            val stages = mutableListOf<ImageKitMediaProcessor.UploadStage>()
            val result = CloudinaryHelper.uploadVideo(
                context = context,
                uri = Uri.fromFile(srcFile),
                folder = "chats"
            ) { pct ->
                stages.add(CloudinaryHelper.uploadStageFlow.value.stage)
            }

            assertNotNull(result)
            result!!
            assertTrue(backend.losslessTrimCalled)
            assertTrue(recordedToasts.contains("Video trimmed to first 5 minutes"))
            assertEquals(300, result.duration)
            assertEquals(960, result.width)
            assertEquals(540, result.height)
            assertTrue("Expected < 30 MB, got ${result.fileSize}", (result.fileSize ?: Long.MAX_VALUE) < 30L * 1024L * 1024L)
            assertEquals("imagekit", result.mediaProvider)
            assertTrue("DB url must be original untrimmed-query URL", !result.url.contains("tr="))
            assertEquals("${result.url}/ik-thumbnail.jpg", result.thumbnailUrl)
            assertEquals("chats", uploadedCalls.single()["folder"])
            assertEquals(ImageKitMediaProcessor.UploadStage.IDLE, CloudinaryHelper.uploadStageFlow.value.stage)
            assertTrue(stages.contains(ImageKitMediaProcessor.UploadStage.UPLOADING))

            println("MATRIX_CHAT_VIDEO_7MIN: orig=${origSize / (1024 * 1024)}MB / 420s -> trimmed=${result.duration}s / final=${(result.fileSize ?: 0L) / (1024 * 1024)}MB (${result.width}x${result.height})")
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun video_post7Min_autoTrimsTo5Min_compresses540pUnder30Mb() = runTest {
        val origSize = 52L * 1024L * 1024L // 52 MB 7-minute post video
        val srcFile = makeDummyFileOfSize("post_7min.mp4", origSize)
        val backend = FakeVideoBackend(inputDurationMs = 420_000L, inputSizeBytes = origSize)
        ImageKitMediaProcessor.videoBackend = backend

        val processed = ImageKitMediaProcessor.processVideo(context, Uri.fromFile(srcFile), folder = "posts")!!
        assertTrue(processed.wasTrimmed)
        assertEquals(300_000L, processed.trimmedDurationMs)
        assertEquals(300, processed.durationSeconds)
        assertEquals(960, processed.width)
        assertEquals(540, processed.height)
        assertTrue(processed.finalSizeBytes < 30L * 1024L * 1024L)
        assertTrue(backend.attemptedSpecs.single().videoBitrateBps <= 700_000)
        assertEquals(64_000, backend.attemptedSpecs.single().audioBitrateBps)
        assertTrue(recordedToasts.contains("Video trimmed to first 5 minutes"))

        println("MATRIX_POST_VIDEO_7MIN: orig=${origSize / (1024 * 1024)}MB / 420s -> trimmed=${processed.durationSeconds}s / final=${processed.finalSizeBytes / (1024 * 1024)}MB (${processed.width}x${processed.height})")
    }

    @Test
    fun video_chat30s_noTrim_compresses720pAt1_2Mbps() = runTest {
        val origSize = 18L * 1024L * 1024L
        val srcFile = makeDummyFileOfSize("chat_30s.mp4", origSize)
        val backend = FakeVideoBackend(inputDurationMs = 30_000L, inputSizeBytes = origSize)
        ImageKitMediaProcessor.videoBackend = backend

        val processed = ImageKitMediaProcessor.processVideo(context, Uri.fromFile(srcFile), folder = "chats")!!
        assertFalse(processed.wasTrimmed)
        assertEquals(30, processed.durationSeconds)
        assertEquals(1280, processed.width)
        assertEquals(720, processed.height)
        assertEquals(1_200_000, backend.attemptedSpecs.single().videoBitrateBps)
        assertEquals(96_000, backend.attemptedSpecs.single().audioBitrateBps)
        assertTrue(processed.finalSizeBytes < origSize)

        println("MATRIX_CHAT_VIDEO_30S: orig=${origSize / (1024 * 1024)}MB / 30s -> final=${processed.finalSizeBytes / 1024}KB / ${processed.durationSeconds}s (${processed.width}x${processed.height})")
    }

    @Test
    fun video_wave90s_autoTrimsTo60s_compresses720pUnder25Mb_andVideoNoteSavesTrimmedDuration() = runTest {
        val origSize = 42L * 1024L * 1024L
        val srcFile = makeDummyFileOfSize("wave_90s.mp4", origSize)
        val backend = FakeVideoBackend(inputDurationMs = 90_000L, inputSizeBytes = origSize)
        ImageKitMediaProcessor.videoBackend = backend

        val (server, uploadedCalls) = startMockImageKitUploadServer()
        try {
            val port = server.address.port
            CloudinaryHelper.imageKitUploadUrlOverride = "http://127.0.0.1:$port/upload"
            CloudinaryHelper.imageKitAuthProviderOverride = {
                CloudinaryHelper.ImageKitAuthParams("tok", 1999999999L, "sig")
            }

            val res = CloudinaryHelper.uploadVideoNote(
                context = context,
                fileOrUri = srcFile.absolutePath,
                durationSeconds = 90,
                folder = "waves"
            )!!

            assertTrue(recordedToasts.contains("Video trimmed to 60 seconds"))
            assertEquals("video_note", res.mediaType)
            assertEquals(60, res.duration) // Trimmed duration overrides 90s caller hint
            assertEquals(1280, res.width)
            assertEquals(720, res.height)
            assertTrue((res.fileSize ?: Long.MAX_VALUE) < 25L * 1024L * 1024L)
            assertEquals("waves", uploadedCalls.single()["folder"])
            assertEquals(1_500_000, backend.attemptedSpecs.single().videoBitrateBps)

            println("MATRIX_WAVE_VIDEO_90S: orig=${origSize / (1024 * 1024)}MB / 90s -> trimmed=${res.duration}s / final=${(res.fileSize ?: 0L) / (1024 * 1024)}MB (${res.width}x${res.height})")
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun video_fallbackChain_retries480pSoftware_andNeverUploadsUntrimmedOverLimit() = runTest {
        // Case A: Primary exceeds 25 MB on Wave -> falls back to 480p software-preferring encoder
        val srcA = makeDummyFileOfSize("wave_fallback_a.mp4", 35L * 1024L * 1024L)
        val backendA = FakeVideoBackend(
            inputDurationMs = 55_000L,
            inputSizeBytes = 35L * 1024L * 1024L,
            oversizePrimaryOutputBytes = 27L * 1024L * 1024L // Exceeds 25MB Wave cap
        )
        ImageKitMediaProcessor.videoBackend = backendA

        val resA = ImageKitMediaProcessor.processVideo(context, Uri.fromFile(srcA), folder = "waves")
        assertNotNull(resA)
        assertTrue(resA!!.fallbackReason?.startsWith("480p_software") == true)
        assertTrue("Expected 480p width <= 854, was ${resA.width}", resA.width in 850..854)
        assertEquals(480, resA.height)
        assertTrue(backendA.attemptedSpecs.last().preferSoftwareEncoder)
        assertTrue(resA.finalSizeBytes <= ImageKitMediaProcessor.WAVE_MAX_VIDEO_BYTES)

        // Case B: Transcodes both fail, trimmed original is under cap -> uses trimmed original
        val srcB = makeDummyFileOfSize("chat_trim_fallback.mp4", 20L * 1024L * 1024L)
        val backendB = FakeVideoBackend(
            inputDurationMs = 400_000L,
            inputSizeBytes = 20L * 1024L * 1024L,
            failPrimaryTranscode = true,
            failFallback480p = true
        )
        ImageKitMediaProcessor.videoBackend = backendB
        val resB = ImageKitMediaProcessor.processVideo(context, Uri.fromFile(srcB), folder = "chats")
        assertNotNull(resB)
        assertEquals(300_000L, resB!!.finalDurationMs)
        assertTrue(resB.fallbackReason?.startsWith("trimmed_original_under_cap") == true)

        // Case C: Video > 5 min AND lossless trim fails AND transcoders fail -> MUST reject (never upload untrimmed!)
        val srcC = makeDummyFileOfSize("chat_untrimmed_fail.mp4", 12L * 1024L * 1024L)
        val backendC = FakeVideoBackend(
            inputDurationMs = 400_000L,
            inputSizeBytes = 12L * 1024L * 1024L,
            failLosslessTrim = true,
            failPrimaryTranscode = true,
            failFallback480p = true
        )
        ImageKitMediaProcessor.videoBackend = backendC
        val resC = ImageKitMediaProcessor.processVideo(context, Uri.fromFile(srcC), folder = "chats")
        assertNull("Must NEVER upload an untrimmed over-limit video", resC)
        assertEquals("video_over_cap_or_untrimmed", ImageKitMediaProcessor.lastRejectReason)

        println("MATRIX_VIDEO_FALLBACK_480P: primaryOverCap=27MB -> fallback480p=${resA.finalSizeBytes / 1024}KB (${resA.width}x${resA.height})")
        println("MATRIX_VIDEO_FALLBACK_UNTRIMMED_BLOCKED: rejected cleanly (${ImageKitMediaProcessor.lastRejectReason})")
    }

    // ==================== 6. VOICE NOTES ====================

    @Test
    fun voiceNote_transcodesMono32Kbps_trimsOver5Min_andFallbackUnder10Mb() = runTest {
        // Stereo 128kbps 45s -> mono AAC 32kbps
        val voiceFile = makeDummyFileOfSize("voice_45s.m4a", 720L * 1024L)
        val backend = FakeVideoBackend(
            inputDurationMs = 45_000L,
            inputSizeBytes = voiceFile.length(),
            inputAudioChannels = 2,
            inputAudioBitrate = 128_000
        )
        ImageKitMediaProcessor.videoBackend = backend

        val (server, uploadedCalls) = startMockImageKitUploadServer()
        try {
            val port = server.address.port
            CloudinaryHelper.imageKitUploadUrlOverride = "http://127.0.0.1:$port/upload"
            CloudinaryHelper.imageKitAuthProviderOverride = {
                CloudinaryHelper.ImageKitAuthParams("tok", 1999999999L, "sig")
            }

            val res = CloudinaryHelper.uploadVoiceNote(
                context = context,
                fileOrUri = voiceFile.absolutePath,
                durationSeconds = 45,
                uploadPreset = "chats/voice"
            )!!
            assertEquals("voice_note", res.mediaType)
            assertEquals("chats/voice", uploadedCalls.single()["folder"])
            assertEquals(45, res.duration)
            assertTrue("Expected ~180KB at 32kbps, got ${res.fileSize}", (res.fileSize ?: Long.MAX_VALUE) < 250_000L)

            // Fallback under 10 MB when transcode fails
            val voiceFallbackFile = makeDummyFileOfSize("voice_fallback.m4a", 1_500_000L)
            ImageKitMediaProcessor.videoBackend = FakeVideoBackend(
                inputDurationMs = 90_000L,
                inputSizeBytes = voiceFallbackFile.length(),
                failPrimaryTranscode = true
            )
            val fbRes = ImageKitMediaProcessor.processVoiceNote(context, voiceFallbackFile.absolutePath, "chats/voice", 90)!!
            assertEquals("original_under_10mb", fbRes.fallbackReason)
            assertEquals(1_500_000L, fbRes.finalSizeBytes)

            // > 10 MB fallback rejected cleanly
            val hugeVoice = makeDummyFileOfSize("voice_huge.m4a", 11L * 1024L * 1024L)
            ImageKitMediaProcessor.videoBackend = FakeVideoBackend(
                inputDurationMs = 400_000L,
                inputSizeBytes = hugeVoice.length(),
                failLosslessTrim = true,
                failPrimaryTranscode = true
            )
            val hugeRes = ImageKitMediaProcessor.processVoiceNote(context, hugeVoice.absolutePath, "waves", 400)
            assertNull(hugeRes)
            assertEquals("voice_over_10mb", ImageKitMediaProcessor.lastRejectReason)

            println("MATRIX_VOICE_NOTE: orig=${voiceFile.length() / 1024}KB -> final=${(res.fileSize ?: 0L) / 1024}KB (${res.duration}s mono 32kbps); fallback_under_10mb=PASS; over_10mb=REJECT")
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun cancellation_cleansTempFilesAndResetsStage() = runTest {
        val srcFile = makeDummyFileOfSize("cancel_video.mp4", 10L * 1024L * 1024L)
        val slowBackend = object : ImageKitMediaProcessor.VideoBackend {
            override fun probe(file: File) = ImageKitMediaProcessor.MediaMetadata(30_000L, 1280, 720, 0)
            override suspend fun losslessTrim(srcFile: File, outFile: File, maxDurationMs: Long, rotationDegrees: Int) = false
            override suspend fun transcodeVideo(
                context: Context,
                srcFile: File,
                outFile: File,
                spec: ImageKitMediaProcessor.VideoEncodeSpec,
                clipEndMs: Long?,
                srcMeta: ImageKitMediaProcessor.MediaMetadata,
                cancelKey: String?,
                onProgress: (Int) -> Unit
            ): Boolean {
                CloudinaryHelper.cancelMediaUpload(cancelKey)
                kotlinx.coroutines.delay(5_000L)
                return false
            }
            override suspend fun transcodeVoiceToMonoAac(
                context: Context, srcFile: File, outFile: File, bitrateBps: Int, clipEndMs: Long?, channelCount: Int, cancelKey: String?
            ) = false
        }
        ImageKitMediaProcessor.videoBackend = slowBackend

        var result: CloudinaryHelper.CloudinaryResult? = null
        val uploadJob = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            result = CloudinaryHelper.uploadVideoChunked(
                context = context,
                uri = Uri.fromFile(srcFile),
                folder = "chats",
                resumeKey = "cancel_key_1"
            )
        }
        uploadJob.join()
        assertTrue("Upload job should be cancelled", uploadJob.isCancelled)
        assertNull(result)
        assertEquals(ImageKitMediaProcessor.UploadStage.IDLE, CloudinaryHelper.uploadStageFlow.value.stage)
        val leftovers = File(context.cacheDir, "ik_media_tmp").listFiles()?.toList().orEmpty()
        assertEquals("Temp files must be cleaned up in finally (found: ${leftovers.map { it.name }})", 0, leftovers.size)
    }
}
