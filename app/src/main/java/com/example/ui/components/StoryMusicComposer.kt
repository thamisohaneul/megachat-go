package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.ExifInterface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit
import kotlin.math.min
import kotlin.math.roundToInt

object StoryMusicComposer {
    private const val TAG = "StoryMusicComposer"
    private const val TARGET_SAMPLE_RATE = 44_100
    private const val TARGET_CHANNELS = 2
    private const val VIDEO_WIDTH = 720
    private const val VIDEO_HEIGHT = 1280
    private const val MAX_CLIP_DURATION_MS = 60_000L

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    suspend fun downloadAudioPreview(context: Context, previewUrl: String): File? = withContext(Dispatchers.IO) {
        if (previewUrl.isBlank()) return@withContext null
        kotlinx.coroutines.withTimeoutOrNull(2500L) {
            runCatching {
                val outDir = File(context.cacheDir, "story_music").apply { mkdirs() }
                val urlHash = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(previewUrl.toByteArray(Charsets.UTF_8))
                    .joinToString("") { "%02x".format(it) }
                    .take(24)
                val outFile = File(outDir, "preview_$urlHash.m4a")
                if (outFile.exists() && outFile.length() > 0L) {
                    return@runCatching outFile
                }
                val req = Request.Builder().url(previewUrl).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body ?: return@use null
                    FileOutputStream(outFile).use { fos ->
                        body.byteStream().copyTo(fos)
                    }
                }
                if (outFile.exists() && outFile.length() > 0L) outFile else null
            }.getOrNull()
        }
    }

    /**
     * Composes a 15-second MP4 video from photo URI(s) (with Fit scaling inside 720x1280)
     * plus the trimmed preview audio starting at [music.startTimeSeconds].
     */
    suspend fun composePhotoWithMusicToMp4(
        context: Context,
        photoSources: List<String>,
        filterName: String,
        music: StoryMusicSelection
    ): Uri? = withContext(Dispatchers.IO) {
        val audioFile = downloadAudioPreview(context, music.previewUrl) ?: return@withContext null
        val outDir = File(context.cacheDir, "story_music").apply { mkdirs() }
        val outFile = File(outDir, "story_photo_music_${System.currentTimeMillis()}.mp4")
        val bitmap = buildCompositeStoryBitmap(context, photoSources)
        if (bitmap == null) {
            return@withContext null
        }

        val ok = runCatching {
            val clipDurationSec = (music.endTimeSeconds - music.startTimeSeconds).coerceIn(5, 90)
            val storyDurationMs = (clipDurationSec * 1000L).coerceAtMost(MAX_CLIP_DURATION_MS)
            val durationUs = storyDurationMs * 1000L
            val musicSamples = decodeAudioFileToStereoPcm(
                filePath = audioFile.absolutePath,
                uri = null,
                context = context,
                startUs = music.startTimeSeconds.coerceAtLeast(0) * 1_000_000L,
                maxDurationUs = durationUs
            )
            if (musicSamples.isEmpty()) return@runCatching false

            val gain = (music.musicVolumePercent.coerceIn(0, 100) / 100f)
            val scaledPcm = ShortArray(musicSamples.size) { idx ->
                (musicSamples[idx] * gain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val audioSourcePcm = padOrTrimStereoPcm(scaledPcm, ((durationUs * TARGET_SAMPLE_RATE * TARGET_CHANNELS) / 1_000_000L).toInt())

            val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            try {
                val videoEncoder = createAvcSurfaceEncoder()
                val inputSurface = videoEncoder.createInputSurface()
                videoEncoder.start()

                val audioEncoder = createAacEncoder()
                audioEncoder.start()

                var videoTrackIdx = -1
                var audioTrackIdx = -1
                var muxerStarted = false

                val videoInfo = MediaCodec.BufferInfo()
                val audioInfo = MediaCodec.BufferInfo()
                val pendingVideoBuffers = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()
                val pendingAudioBuffers = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()

                val fps = 15
                val totalFrames = ((storyDurationMs / 1000L) * fps).toInt().coerceAtLeast(1)
                val frameStepUs = 1_000_000L / fps
                var frameIndex = 0
                var audioSampleOffset = 0
                var videoInputDone = false
                var audioInputDone = false
                var videoOutputDone = false
                var audioOutputDone = false

                while (!videoOutputDone || !audioOutputDone) {
                    if (!videoInputDone) {
                        if (frameIndex < totalFrames) {
                            val canvas = inputSurface.lockCanvas(null)
                            try {
                                canvas.drawBitmap(bitmap, 0f, 0f, null)
                            } finally {
                                inputSurface.unlockCanvasAndPost(canvas)
                            }
                            frameIndex++
                        } else {
                            videoEncoder.signalEndOfInputStream()
                            videoInputDone = true
                        }
                    }

                    if (!audioInputDone) {
                        val inIdx = audioEncoder.dequeueInputBuffer(5_000L)
                        if (inIdx >= 0) {
                            val inBuf = audioEncoder.getInputBuffer(inIdx)
                            if (audioSampleOffset >= audioSourcePcm.size) {
                                audioEncoder.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    (audioSampleOffset.toLong() * 1_000_000L) / (TARGET_SAMPLE_RATE * TARGET_CHANNELS),
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                audioInputDone = true
                            } else if (inBuf != null) {
                                inBuf.clear()
                                val maxShorts = inBuf.remaining() / 2
                                val count = min(maxShorts, audioSourcePcm.size - audioSampleOffset)
                                val ptsUs = (audioSampleOffset.toLong() * 1_000_000L) / (TARGET_SAMPLE_RATE * TARGET_CHANNELS)
                                val byteOrderBuf = inBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                byteOrderBuf.put(audioSourcePcm, audioSampleOffset, count)
                                audioSampleOffset += count
                                audioEncoder.queueInputBuffer(inIdx, 0, count * 2, ptsUs, 0)
                            }
                        }
                    }

                    if (!videoOutputDone) {
                        val outIdx = videoEncoder.dequeueOutputBuffer(videoInfo, 5_000L)
                        when {
                            outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                videoTrackIdx = muxer.addTrack(videoEncoder.outputFormat)
                                if (videoTrackIdx >= 0 && audioTrackIdx >= 0 && !muxerStarted) {
                                    muxer.start()
                                    muxerStarted = true
                                    flushPending(muxer, videoTrackIdx, pendingVideoBuffers)
                                    flushPending(muxer, audioTrackIdx, pendingAudioBuffers)
                                }
                            }
                            outIdx >= 0 -> {
                                val outBuf = videoEncoder.getOutputBuffer(outIdx)
                                if (outBuf != null && videoInfo.size > 0 && (videoInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                    val copyInfo = MediaCodec.BufferInfo().apply {
                                        val computedPts = if (frameStepUs > 0L) videoInfo.presentationTimeUs else 0L
                                        set(0, videoInfo.size, computedPts, videoInfo.flags)
                                    }
                                    val bytes = ByteArray(videoInfo.size)
                                    outBuf.position(videoInfo.offset)
                                    outBuf.limit(videoInfo.offset + videoInfo.size)
                                    outBuf.get(bytes)
                                    if (muxerStarted) {
                                        muxer.writeSampleData(videoTrackIdx, ByteBuffer.wrap(bytes), copyInfo)
                                    } else {
                                        pendingVideoBuffers.add(bytes to copyInfo)
                                    }
                                }
                                videoEncoder.releaseOutputBuffer(outIdx, false)
                                if ((videoInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                    videoOutputDone = true
                                }
                            }
                        }
                    }

                    if (!audioOutputDone) {
                        val outIdx = audioEncoder.dequeueOutputBuffer(audioInfo, 5_000L)
                        when {
                            outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                audioTrackIdx = muxer.addTrack(audioEncoder.outputFormat)
                                if (videoTrackIdx >= 0 && audioTrackIdx >= 0 && !muxerStarted) {
                                    muxer.start()
                                    muxerStarted = true
                                    flushPending(muxer, videoTrackIdx, pendingVideoBuffers)
                                    flushPending(muxer, audioTrackIdx, pendingAudioBuffers)
                                }
                            }
                            outIdx >= 0 -> {
                                val outBuf = audioEncoder.getOutputBuffer(outIdx)
                                if (outBuf != null && audioInfo.size > 0 && (audioInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                    val copyInfo = MediaCodec.BufferInfo().apply {
                                        set(0, audioInfo.size, audioInfo.presentationTimeUs, audioInfo.flags)
                                    }
                                    val bytes = ByteArray(audioInfo.size)
                                    outBuf.position(audioInfo.offset)
                                    outBuf.limit(audioInfo.offset + audioInfo.size)
                                    outBuf.get(bytes)
                                    if (muxerStarted) {
                                        muxer.writeSampleData(audioTrackIdx, ByteBuffer.wrap(bytes), copyInfo)
                                    } else {
                                        pendingAudioBuffers.add(bytes to copyInfo)
                                    }
                                }
                                audioEncoder.releaseOutputBuffer(outIdx, false)
                                if ((audioInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                    audioOutputDone = true
                                }
                            }
                        }
                    }
                }

                runCatching { videoEncoder.stop() }
                runCatching { videoEncoder.release() }
                runCatching { inputSurface.release() }
                runCatching { audioEncoder.stop() }
                runCatching { audioEncoder.release() }
                if (muxerStarted) runCatching { muxer.stop() }
                outFile.exists() && outFile.length() > 0L
            } finally {
                runCatching { muxer.release() }
            }
        }.onFailure { e ->
            Log.e(TAG, "composePhotoWithMusicToMp4 failed: ${e.message}", e)
        }.getOrDefault(false)

        bitmap.recycle()
        if (ok && outFile.exists() && outFile.length() > 0L) {
            Uri.fromFile(outFile)
        } else {
            runCatching { outFile.delete() }
            null
        }
    }

    /**
     * Muxes/mixes original video + trimmed music preview audio using [music.videoVolumePercent]
     * and [music.musicVolumePercent]. Original video track is copied losslessly.
     */
    suspend fun composeVideoWithMusicToMp4(
        context: Context,
        videoUri: Uri,
        music: StoryMusicSelection
    ): Uri? = withContext(Dispatchers.IO) {
        val audioFile = downloadAudioPreview(context, music.previewUrl) ?: return@withContext null
        val outDir = File(context.cacheDir, "story_music").apply { mkdirs() }
        val outFile = File(outDir, "story_video_music_${System.currentTimeMillis()}.mp4")

        val ok = runCatching {
            val videoExtractor = MediaExtractor()
            videoExtractor.setDataSource(context, videoUri, null)

            var srcVideoTrack = -1
            var srcVideoFormat: MediaFormat? = null
            var videoDurationUs = 15_000_000L
            for (i in 0 until videoExtractor.trackCount) {
                val fmt = videoExtractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/")) {
                    srcVideoTrack = i
                    srcVideoFormat = fmt
                    if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                        videoDurationUs = fmt.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1_000_000L)
                    }
                    break
                }
            }
            if (srcVideoTrack < 0 || srcVideoFormat == null) {
                videoExtractor.release()
                return@runCatching false
            }

            val rotationDeg = runCatching {
                val mmr = MediaMetadataRetriever()
                mmr.setDataSource(context, videoUri)
                val rot = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                mmr.release()
                rot
            }.getOrDefault(0)

            val origVideoPcm = if (music.videoVolumePercent > 0) {
                decodeAudioFileToStereoPcm(
                    filePath = null,
                    uri = videoUri,
                    context = context,
                    startUs = 0L,
                    maxDurationUs = videoDurationUs
                )
            } else {
                ShortArray(0)
            }

            val clipDurationUs = ((music.endTimeSeconds - music.startTimeSeconds).coerceIn(5, 90)) * 1_000_000L
            val musicRawPcm = if (music.musicVolumePercent > 0) {
                decodeAudioFileToStereoPcm(
                    filePath = audioFile.absolutePath,
                    uri = null,
                    context = context,
                    startUs = music.startTimeSeconds.coerceAtLeast(0) * 1_000_000L,
                    maxDurationUs = min(clipDurationUs, videoDurationUs)
                )
            } else {
                ShortArray(0)
            }

            val totalSamples = ((videoDurationUs * TARGET_SAMPLE_RATE * TARGET_CHANNELS) / 1_000_000L).toInt().coerceAtLeast(TARGET_SAMPLE_RATE * TARGET_CHANNELS)
            val vGain = music.videoVolumePercent.coerceIn(0, 100) / 100f
            val mGain = music.musicVolumePercent.coerceIn(0, 100) / 100f

            val mixedPcm = ShortArray(totalSamples) { i ->
                val vSample = if (i < origVideoPcm.size) origVideoPcm[i] * vGain else 0f
                val mSample = if (musicRawPcm.isNotEmpty()) {
                    musicRawPcm[i % musicRawPcm.size] * mGain
                } else {
                    0f
                }
                (vSample + mSample).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            if (rotationDeg != 0) {
                runCatching { muxer.setOrientationHint(rotationDeg) }
            }
            val audioEncoder = createAacEncoder()
            audioEncoder.start()

            try {
                val outVideoTrack = muxer.addTrack(srcVideoFormat)
                var outAudioTrack = -1
                var muxerStarted = false

                // Encode mixed PCM -> AAC and buffer until muxer starts
                val encodedAudioChunks = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()
                val audioInfo = MediaCodec.BufferInfo()
                var pcmOffset = 0
                var audioInputDone = false
                var audioOutputDone = false

                while (!audioOutputDone) {
                    if (!audioInputDone) {
                        val inIdx = audioEncoder.dequeueInputBuffer(5_000L)
                        if (inIdx >= 0) {
                            val inBuf = audioEncoder.getInputBuffer(inIdx)
                            if (pcmOffset >= mixedPcm.size) {
                                val eosPts = (pcmOffset.toLong() * 1_000_000L) / (TARGET_SAMPLE_RATE * TARGET_CHANNELS)
                                audioEncoder.queueInputBuffer(inIdx, 0, 0, eosPts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                audioInputDone = true
                            } else if (inBuf != null) {
                                inBuf.clear()
                                val maxShorts = inBuf.remaining() / 2
                                val count = min(maxShorts, mixedPcm.size - pcmOffset)
                                val ptsUs = (pcmOffset.toLong() * 1_000_000L) / (TARGET_SAMPLE_RATE * TARGET_CHANNELS)
                                inBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(mixedPcm, pcmOffset, count)
                                pcmOffset += count
                                audioEncoder.queueInputBuffer(inIdx, 0, count * 2, ptsUs, 0)
                            }
                        }
                    }

                    val outIdx = audioEncoder.dequeueOutputBuffer(audioInfo, 5_000L)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            outAudioTrack = muxer.addTrack(audioEncoder.outputFormat)
                            if (!muxerStarted && outVideoTrack >= 0 && outAudioTrack >= 0) {
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = audioEncoder.getOutputBuffer(outIdx)
                            if (outBuf != null && audioInfo.size > 0 && (audioInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                val copyInfo = MediaCodec.BufferInfo().apply {
                                    set(0, audioInfo.size, audioInfo.presentationTimeUs, audioInfo.flags)
                                }
                                val bytes = ByteArray(audioInfo.size)
                                outBuf.position(audioInfo.offset)
                                outBuf.limit(audioInfo.offset + audioInfo.size)
                                outBuf.get(bytes)
                                if (muxerStarted) {
                                    muxer.writeSampleData(outAudioTrack, ByteBuffer.wrap(bytes), copyInfo)
                                } else {
                                    encodedAudioChunks.add(bytes to copyInfo)
                                }
                            }
                            audioEncoder.releaseOutputBuffer(outIdx, false)
                            if ((audioInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                audioOutputDone = true
                            }
                        }
                    }
                }

                if (muxerStarted) {
                    flushPending(muxer, outAudioTrack, encodedAudioChunks)
                    videoExtractor.selectTrack(srcVideoTrack)
                    val maxBufSize = if (srcVideoFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        srcVideoFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(256 * 1024)
                    } else {
                        1024 * 1024
                    }
                    val videoBuf = ByteBuffer.allocate(maxBufSize)
                    val vInfo = MediaCodec.BufferInfo()
                    while (true) {
                        vInfo.offset = 0
                        vInfo.size = videoExtractor.readSampleData(videoBuf, 0)
                        if (vInfo.size < 0) break
                        vInfo.presentationTimeUs = videoExtractor.sampleTime
                        @Suppress("DEPRECATION")
                        vInfo.flags = videoExtractor.sampleFlags
                        muxer.writeSampleData(outVideoTrack, videoBuf, vInfo)
                        videoExtractor.advance()
                    }
                    runCatching { muxer.stop() }
                }

                outFile.exists() && outFile.length() > 0L
            } finally {
                runCatching { videoExtractor.release() }
                runCatching { audioEncoder.stop() }
                runCatching { audioEncoder.release() }
                runCatching { muxer.release() }
            }
        }.onFailure { e ->
            Log.e(TAG, "composeVideoWithMusicToMp4 failed: ${e.message}", e)
        }.getOrDefault(false)

        if (ok && outFile.exists() && outFile.length() > 0L) {
            Uri.fromFile(outFile)
        } else {
            runCatching { outFile.delete() }
            null
        }
    }

    private fun createAvcSurfaceEncoder(): MediaCodec {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, VIDEO_WIDTH, VIDEO_HEIGHT).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 2_500_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, 15)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        return MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
            configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        }
    }

    private fun createAacEncoder(): MediaCodec {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, TARGET_SAMPLE_RATE, TARGET_CHANNELS).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16 * 1024)
        }
        return MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
            configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        }
    }

    private fun flushPending(
        muxer: MediaMuxer,
        trackIndex: Int,
        pending: MutableList<Pair<ByteArray, MediaCodec.BufferInfo>>
    ) {
        if (trackIndex < 0) return
        pending.forEach { (bytes, info) ->
            muxer.writeSampleData(trackIndex, ByteBuffer.wrap(bytes), info)
        }
        pending.clear()
    }

    private fun padOrTrimStereoPcm(src: ShortArray, targetLength: Int): ShortArray {
        if (targetLength <= 0) return ShortArray(0)
        if (src.isEmpty()) return ShortArray(targetLength)
        return ShortArray(targetLength) { i -> src[i % src.size] }
    }

    private fun decodeAudioFileToStereoPcm(
        filePath: String?,
        uri: Uri?,
        context: Context,
        startUs: Long,
        maxDurationUs: Long
    ): ShortArray {
        val extractor = MediaExtractor()
        return try {
            if (!filePath.isNullOrBlank()) {
                extractor.setDataSource(filePath)
            } else if (uri != null) {
                extractor.setDataSource(context, uri, null)
            } else {
                return ShortArray(0)
            }

            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return ShortArray(0)

            extractor.selectTrack(audioTrackIndex)
            val trackDurationUs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                audioFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(0L)
            } else 0L
            val effectiveStartUs = if (trackDurationUs > 1_000_000L && startUs >= trackDurationUs - 1_000_000L) {
                0L
            } else {
                startUs.coerceAtLeast(0L)
            }
            if (effectiveStartUs > 0L) {
                extractor.seekTo(effectiveStartUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            val mime = audioFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            var srcSampleRate = if (audioFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else TARGET_SAMPLE_RATE
            var srcChannels = if (audioFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else TARGET_CHANNELS

            val decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(audioFormat, null, null, 0)
            decoder.start()

            val info = MediaCodec.BufferInfo()
            val decodedStereo = ShortArrayBuffer(TARGET_SAMPLE_RATE * TARGET_CHANNELS * 16)
            var inputDone = false
            var outputDone = false
            val endUs = effectiveStartUs + maxDurationUs

            try {
                while (!outputDone) {
                    if (!inputDone) {
                        val inIdx = decoder.dequeueInputBuffer(5_000L)
                        if (inIdx >= 0) {
                            val inBuf = decoder.getInputBuffer(inIdx)
                            val sampleSize = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                            val sampleTimeUs = extractor.sampleTime
                            if (sampleSize < 0 || sampleTimeUs > endUs) {
                                decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(inIdx, 0, sampleSize, sampleTimeUs, 0)
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = decoder.dequeueOutputBuffer(info, 5_000L)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val newFmt = decoder.outputFormat
                            if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                srcSampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            }
                            if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                srcChannels = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = decoder.getOutputBuffer(outIdx)
                            if (outBuf != null && info.size > 0 && info.presentationTimeUs >= effectiveStartUs) {
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                val shortBuf = outBuf.slice().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                val raw = ShortArray(shortBuf.remaining())
                                shortBuf.get(raw)
                                appendResampledStereo(raw, srcSampleRate, srcChannels, decodedStereo)
                            }
                            decoder.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                            }
                        }
                    }
                }
            } finally {
                runCatching { decoder.stop() }
                runCatching { decoder.release() }
            }

            decodedStereo.toShortArray()
        } catch (t: Throwable) {
            Log.w(TAG, "decodeAudioFileToStereoPcm error: ${t.message}")
            ShortArray(0)
        } finally {
            runCatching { extractor.release() }
        }
    }

    private class ShortArrayBuffer(initialCapacity: Int = 65_536) {
        private var data = ShortArray(initialCapacity.coerceAtLeast(1024))
        private var size = 0

        fun addStereo(left: Short, right: Short) {
            if (size + 2 > data.size) {
                val nextCap = (data.size * 2).coerceAtLeast(size + 8192)
                data = data.copyOf(nextCap)
            }
            data[size++] = left
            data[size++] = right
        }

        fun toShortArray(): ShortArray = data.copyOf(size)
    }

    private fun appendResampledStereo(
        raw: ShortArray,
        srcSampleRate: Int,
        srcChannels: Int,
        dest: ShortArrayBuffer
    ) {
        val safeChannels = srcChannels.coerceAtLeast(1)
        val srcFrames = raw.size / safeChannels
        if (srcFrames <= 0) return

        if (srcSampleRate == TARGET_SAMPLE_RATE) {
            for (f in 0 until srcFrames) {
                val base = f * safeChannels
                val left = raw[base]
                val right = if (safeChannels >= 2) raw[base + 1] else left
                dest.addStereo(left, right)
            }
        } else {
            val outFrames = ((srcFrames.toLong() * TARGET_SAMPLE_RATE) / srcSampleRate.coerceAtLeast(8000)).toInt().coerceAtLeast(1)
            for (of in 0 until outFrames) {
                val srcPos = ((of.toLong() * srcFrames) / outFrames).toInt().coerceIn(0, srcFrames - 1)
                val base = srcPos * safeChannels
                val left = raw[base]
                val right = if (safeChannels >= 2) raw[base + 1] else left
                dest.addStereo(left, right)
            }
        }
    }

    private fun buildCompositeStoryBitmap(context: Context, photoSources: List<String>): Bitmap? {
        if (photoSources.isEmpty()) return null
        val outBmp = Bitmap.createBitmap(VIDEO_WIDTH, VIDEO_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBmp)
        canvas.drawColor(android.graphics.Color.BLACK)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val bitmaps = photoSources.take(2).mapNotNull { loadBitmapForSource(context, it) }
        if (bitmaps.isEmpty()) {
            outBmp.recycle()
            return null
        }

        if (bitmaps.size == 1) {
            val src = bitmaps.first()
            val scale = min(
                VIDEO_WIDTH.toFloat() / src.width.toFloat().coerceAtLeast(1f),
                VIDEO_HEIGHT.toFloat() / src.height.toFloat().coerceAtLeast(1f)
            )
            val drawW = src.width * scale
            val drawH = src.height * scale
            val left = (VIDEO_WIDTH - drawW) / 2f
            val top = (VIDEO_HEIGHT - drawH) / 2f
            canvas.drawBitmap(src, null, RectF(left, top, left + drawW, top + drawH), paint)
            src.recycle()
        } else {
            val halfH = VIDEO_HEIGHT / 2f
            bitmaps.forEachIndexed { idx, src ->
                val destRect = if (idx == 0) RectF(0f, 0f, VIDEO_WIDTH.toFloat(), halfH - 2f)
                else RectF(0f, halfH + 2f, VIDEO_WIDTH.toFloat(), VIDEO_HEIGHT.toFloat())
                canvas.drawBitmap(src, null, destRect, paint)
                src.recycle()
            }
        }
        return outBmp
    }

    private fun loadBitmapForSource(context: Context, source: String): Bitmap? {
        return runCatching {
            val uri = if (source.startsWith("/")) Uri.fromFile(File(source)) else Uri.parse(source)
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return null

            val rotation = context.contentResolver.openInputStream(uri)?.use { exifStream ->
                val exif = ExifInterface(exifStream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f

            if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
        }.getOrNull()
    }
}
