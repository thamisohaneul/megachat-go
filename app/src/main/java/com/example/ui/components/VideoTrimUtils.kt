package com.example.ui.components

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

const val STORY_MAX_VIDEO_DURATION_MS = 60_000L

suspend fun getVideoDurationMillis(context: Context, uri: Uri): Long = withContext(Dispatchers.IO) {
    runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrDefault(0L)
}

/**
 * Trims a video to the first 60 seconds cleanly using MediaExtractor + MediaMuxer
 * without re-encoding, preserving audio, video, and rotation metadata.
 */
suspend fun trimVideoToFirst60Seconds(
    context: Context,
    sourceUri: Uri,
    maxDurationMs: Long = STORY_MAX_VIDEO_DURATION_MS
): Uri = trimVideoToFirst90Seconds(context, sourceUri, maxDurationMs)

suspend fun trimVideoToFirst90Seconds(
    context: Context,
    sourceUri: Uri,
    maxDurationMs: Long = STORY_MAX_VIDEO_DURATION_MS
): Uri = withContext(Dispatchers.IO) {
    val maxUs = maxDurationMs * 1000L
    val outDir = File(context.cacheDir, "trimmed_stories").apply { mkdirs() }
    val outFile = File(outDir, "story_trim_${System.currentTimeMillis()}.mp4")

    val rotationDegrees = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, sourceUri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrDefault(0)

    val extractor = MediaExtractor()
    var muxer: MediaMuxer? = null
    try {
        extractor.setDataSource(context, sourceUri, null)
        val trackCount = extractor.trackCount
        val indexMap = HashMap<Int, Int>(trackCount)
        muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        if (rotationDegrees != 0) {
            runCatching { muxer.setOrientationHint(rotationDegrees) }
        }

        var maxBufferSize = 1024 * 1024
        for (i in 0 until trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                extractor.selectTrack(i)
                val dstIdx = muxer.addTrack(format)
                indexMap[i] = dstIdx
                if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    val req = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                    if (req > maxBufferSize) maxBufferSize = req
                }
            }
        }

        if (indexMap.isEmpty()) {
            return@withContext sourceUri
        }

        muxer.start()
        val buffer = ByteBuffer.allocate(maxBufferSize)
        val bufferInfo = MediaCodec.BufferInfo()
        val firstSamplePtsUs = HashMap<Int, Long>()

        while (true) {
            bufferInfo.offset = 0
            val sampleSize = extractor.readSampleData(buffer, 0)
            if (sampleSize < 0) break

            val trackIndex = extractor.sampleTrackIndex
            val dstIndex = indexMap[trackIndex]
            if (dstIndex != null) {
                val sampleTimeUs = extractor.sampleTime
                val basePts = firstSamplePtsUs.getOrPut(trackIndex) { sampleTimeUs.coerceAtLeast(0L) }
                val relativePtsUs = (sampleTimeUs - basePts).coerceAtLeast(0L)
                if (relativePtsUs <= maxUs) {
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = relativePtsUs
                    @Suppress("DEPRECATION")
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstIndex, buffer, bufferInfo)
                } else {
                    // Unselect this track once it exceeds maxDurationMs; stop when all tracks finish
                    extractor.unselectTrack(trackIndex)
                    indexMap.remove(trackIndex)
                    if (indexMap.isEmpty()) break
                }
            }
            extractor.advance()
        }

        muxer.stop()
        muxer.release()
        muxer = null
        if (outFile.exists() && outFile.length() > 0L) {
            Uri.fromFile(outFile)
        } else {
            runCatching { outFile.delete() }
            sourceUri
        }
    } catch (_: Exception) {
        runCatching { muxer?.release() }
        runCatching { outFile.delete() }
        sourceUri
    } finally {
        runCatching { extractor.release() }
    }
}
