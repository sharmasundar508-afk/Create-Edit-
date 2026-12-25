package com.example.media

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import com.example.model.ClipSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext

/**
 * Real on-device Video + Audio Reversal Engine.
 * Decodes frames in reverse chronological order via MediaMetadataRetriever, encodes
 * hardware H.264 via MediaCodec InputSurface, reverses decoded PCM audio samples into AAC,
 * and muxes a playable, export-ready reversed MP4 cached under filesDir/reversed_clips/.
 */
object VideoReverseEngine {

    private const val TAG = "VideoReverseEngine"

    suspend fun renderReversedClip(
        context: Context,
        clip: ClipSegment,
        onProgress: (Int) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        if (clip.isImage) {
            return@withContext Result.success(clip.uriString)
        }
        val outDir = File(context.filesDir, "reversed_clips").apply { mkdirs() }
        val keyHash = "${clip.uriString}_${clip.trimStartMs}_${clip.trimEndMs}".hashCode().toUInt().toString(16)
        val outFile = File(outDir, "rev_${keyHash}.mp4")
        if (outFile.exists() && outFile.length() > 4096L) {
            onProgress(100)
            return@withContext Result.success(Uri.fromFile(outFile).toString())
        }

        val tempFile = File(outDir, "rev_${keyHash}_tmp.mp4")
        if (tempFile.exists()) tempFile.delete()

        val retriever = MediaMetadataRetriever()
        var videoEncoder: MediaCodec? = null
        var audioEncoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            val uri = Uri.parse(clip.uriString)
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }

            val srcW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 720
            val srcH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1280
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val orientedW = if (rot == 90 || rot == 270) srcH else srcW
            val orientedH = if (rot == 90 || rot == 270) srcW else srcH

            val maxDim = 960
            val scale = minOf(1f, maxDim.toFloat() / maxOf(orientedW, orientedH).coerceAtLeast(1))
            val encW = ((orientedW * scale).toInt().coerceAtLeast(160) / 16) * 16
            val encH = ((orientedH * scale).toInt().coerceAtLeast(160) / 16) * 16

            val startMs = clip.trimStartMs.coerceAtLeast(0L)
            val endMs = clip.trimEndMs.coerceAtLeast(startMs + 350L)
            val spanMs = (endMs - startMs).coerceAtLeast(350L)
            val targetFps = 24
            val totalFrames = ((spanMs / 1000.0) * targetFps).toInt().coerceIn(8, 720)
            val frameDurationUs = (spanMs * 1000L) / totalFrames

            // 1. Extract & reverse PCM audio if present
            val reversedAudio = runCatching {
                extractAndReverseAudioPcm(context, uri, startMs * 1000L, endMs * 1000L)
            }.getOrNull()

            // 2. Configure H.264 video encoder
            val videoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, encW, encH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 4_500_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, targetFps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            videoEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            videoEncoder.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = videoEncoder.createInputSurface()
            videoEncoder.start()

            // 3. Configure AAC audio encoder if audio was extracted
            val hasAudio = reversedAudio != null && reversedAudio.pcmBytes.size >= 4096
            if (hasAudio && reversedAudio != null) {
                val audioFormat = MediaFormat.createAudioFormat(
                    MediaFormat.MIMETYPE_AUDIO_AAC,
                    reversedAudio.sampleRate,
                    reversedAudio.channelCount
                ).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
                }
                audioEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
                audioEncoder.configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                audioEncoder.start()
            }

            val activeMuxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = activeMuxer
            var videoTrackIndex = -1
            var audioTrackIndex = -1
            val pendingSamples = mutableListOf<PendingMuxSample>()

            fun maybeStartMuxer() {
                if (muxerStarted) return
                val videoReady = videoTrackIndex >= 0
                val audioReady = !hasAudio || audioTrackIndex >= 0
                if (videoReady && audioReady) {
                    activeMuxer.start()
                    muxerStarted = true
                    pendingSamples.forEach { sample ->
                        val trackIdx = if (sample.isVideo) videoTrackIndex else audioTrackIndex
                        if (trackIdx >= 0) {
                            activeMuxer.writeSampleData(trackIdx, sample.data, sample.info)
                        }
                    }
                    pendingSamples.clear()
                }
            }

            fun drainEncoder(codec: MediaCodec, isVideo: Boolean, endOfStream: Boolean) {
                if (endOfStream && isVideo) {
                    runCatching { codec.signalEndOfInputStream() }
                }
                val info = MediaCodec.BufferInfo()
                while (true) {
                    val outIndex = codec.dequeueOutputBuffer(info, if (endOfStream) 10_000L else 0L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (isVideo) {
                                videoTrackIndex = activeMuxer.addTrack(codec.outputFormat)
                            } else {
                                audioTrackIndex = activeMuxer.addTrack(codec.outputFormat)
                            }
                            maybeStartMuxer()
                        }
                        outIndex >= 0 -> {
                            val encoded = codec.getOutputBuffer(outIndex)
                            if (encoded != null && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0) {
                                encoded.position(info.offset)
                                encoded.limit(info.offset + info.size)
                                if (muxerStarted) {
                                    val idx = if (isVideo) videoTrackIndex else audioTrackIndex
                                    if (idx >= 0) activeMuxer.writeSampleData(idx, encoded, info)
                                } else {
                                    val copy = ByteBuffer.allocate(info.size)
                                    copy.put(encoded)
                                    copy.flip()
                                    val copyInfo = MediaCodec.BufferInfo().apply {
                                        set(0, info.size, info.presentationTimeUs, info.flags)
                                    }
                                    pendingSamples.add(PendingMuxSample(isVideo, copy, copyInfo))
                                }
                            }
                            codec.releaseOutputBuffer(outIndex, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            // Encode reversed audio first (fast in-memory PCM feed) so audio track format resolves early
            if (hasAudio && audioEncoder != null && reversedAudio != null) {
                val pcm = reversedAudio.pcmBytes
                val bytesPerSec = reversedAudio.sampleRate * reversedAudio.channelCount * 2
                var offset = 0
                var audioPtsUs = 0L
                val chunkSize = 4096
                while (offset < pcm.size) {
                    coroutineContext.ensureActive()
                    val inIdx = audioEncoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = audioEncoder.getInputBuffer(inIdx) ?: continue
                        inBuf.clear()
                        val toWrite = minOf(chunkSize, pcm.size - offset, inBuf.remaining())
                        inBuf.put(pcm, offset, toWrite)
                        val isLast = offset + toWrite >= pcm.size
                        audioEncoder.queueInputBuffer(
                            inIdx,
                            0,
                            toWrite,
                            audioPtsUs,
                            if (isLast) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
                        )
                        offset += toWrite
                        audioPtsUs += (toWrite.toLong() * 1_000_000L) / bytesPerSec.coerceAtLeast(1)
                    }
                    drainEncoder(audioEncoder, isVideo = false, endOfStream = false)
                }
                drainEncoder(audioEncoder, isVideo = false, endOfStream = true)
            }

            // Encode reversed video frames stepping from endMs -> startMs
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val dstRect = Rect(0, 0, encW, encH)
            var lastGoodBitmap: android.graphics.Bitmap? = null
            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()
                val fraction = if (totalFrames <= 1) 0f else frameIdx.toFloat() / (totalFrames - 1).toFloat()
                val sourceTimeUs = ((endMs - (spanMs * fraction)).toLong().coerceIn(startMs, endMs)) * 1000L
                val bmp = runCatching {
                    retriever.getFrameAtTime(sourceTimeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                        ?: retriever.getFrameAtTime(sourceTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }.getOrNull() ?: lastGoodBitmap

                if (bmp != null) {
                    if (lastGoodBitmap != null && lastGoodBitmap !== bmp) {
                        lastGoodBitmap.recycle()
                    }
                    lastGoodBitmap = bmp
                }

                val canvas: Canvas = inputSurface.lockHardwareCanvas()
                try {
                    canvas.drawColor(Color.BLACK)
                    lastGoodBitmap?.let { frameBmp ->
                        val srcRect = Rect(0, 0, frameBmp.width, frameBmp.height)
                        canvas.drawBitmap(frameBmp, srcRect, dstRect, paint)
                    }
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(videoEncoder, isVideo = true, endOfStream = false)
                val pct = ((frameIdx + 1) * 95 / totalFrames).coerceIn(1, 95)
                onProgress(pct)
            }
            lastGoodBitmap?.recycle()
            drainEncoder(videoEncoder, isVideo = true, endOfStream = true)

            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
            muxer = null

            if (tempFile.exists() && tempFile.length() > 2048L) {
                if (outFile.exists()) outFile.delete()
                tempFile.renameTo(outFile)
                onProgress(100)
                Result.success(Uri.fromFile(outFile).toString())
            } else {
                Result.failure(IllegalStateException("Reversed video output was empty."))
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Reverse rendering failed", t)
            if (tempFile.exists()) tempFile.delete()
            Result.failure(t)
        } finally {
            runCatching { videoEncoder?.stop() }
            runCatching { videoEncoder?.release() }
            runCatching { audioEncoder?.stop() }
            runCatching { audioEncoder?.release() }
            if (muxerStarted) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { retriever.release() }
        }
    }

    /**
     * Extracts and reverses ONLY the audio track of [clip] into a 16-bit PCM WAV under
     * filesDir/reversed_audio/, leaving video frames untouched for creative reverse-audio edits.
     */
    suspend fun reverseAudioOnlyToWav(
        context: Context,
        clip: ClipSegment
    ): Result<String> = withContext(Dispatchers.IO) {
        if (clip.isImage) {
            return@withContext Result.failure(IllegalArgumentException("Image clip has no audio to reverse."))
        }
        val outDir = File(context.filesDir, "reversed_audio").apply { mkdirs() }
        val keyHash = "${clip.uriString}_${clip.trimStartMs}_${clip.trimEndMs}".hashCode().toUInt().toString(16)
        val outFile = File(outDir, "revaud_${keyHash}.wav")
        if (outFile.exists() && outFile.length() > 512L) {
            return@withContext Result.success(Uri.fromFile(outFile).toString())
        }
        val startUs = clip.trimStartMs.coerceAtLeast(0L) * 1000L
        val endUs = clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 350L) * 1000L
        val reversed = extractAndReverseAudioPcm(context, Uri.parse(clip.uriString), startUs, endUs)
            ?: return@withContext Result.failure(IllegalStateException("No audio track found in clip."))
        return@withContext runCatching {
            val pcmSize = reversed.pcmBytes.size
            val byteRate = reversed.sampleRate * reversed.channelCount * 2
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray(Charsets.US_ASCII))
                putInt(36 + pcmSize)
                put("WAVE".toByteArray(Charsets.US_ASCII))
                put("fmt ".toByteArray(Charsets.US_ASCII))
                putInt(16)
                putShort(1.toShort())
                putShort(reversed.channelCount.toShort())
                putInt(reversed.sampleRate)
                putInt(byteRate)
                putShort((reversed.channelCount * 2).toShort())
                putShort(16.toShort())
                put("data".toByteArray(Charsets.US_ASCII))
                putInt(pcmSize)
            }.array()
            val tmpFile = File(outDir, "${outFile.name}.tmp")
            tmpFile.outputStream().use { fos ->
                fos.write(header)
                fos.write(reversed.pcmBytes)
                fos.flush()
            }
            if (!tmpFile.renameTo(outFile)) {
                tmpFile.copyTo(outFile, overwrite = true)
                tmpFile.delete()
            }
            Uri.fromFile(outFile).toString()
        }
    }

    private data class PendingMuxSample(
        val isVideo: Boolean,
        val data: ByteBuffer,
        val info: MediaCodec.BufferInfo
    )

    private data class ReversedPcmAudio(
        val pcmBytes: ByteArray,
        val sampleRate: Int,
        val channelCount: Int
    )

    private fun extractAndReverseAudioPcm(
        context: Context,
        uri: Uri,
        startUs: Long,
        endUs: Long
    ): ReversedPcmAudio? {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        return try {
            val revPath = uri.path
            if (uri.scheme == "file" && !revPath.isNullOrEmpty()) {
                extractor.setDataSource(revPath)
            } else {
                extractor.setDataSource(context, uri, null)
            }
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = f
                    break
                }
            }
            if (audioTrack < 0 || format == null) return null
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)

            extractor.selectTrack(audioTrack)
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(format, null, null, 0)
            decoder.start()

            val pcmOut = ByteArrayOutputStream()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val maxBytes = 24 * 1024 * 1024 // cap memory at 24 MB PCM

            while (!outputDone && pcmOut.size() < maxBytes) {
                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx) ?: continue
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        val pts = extractor.sampleTime
                        if (sampleSize < 0 || pts > endUs) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            decoder.queueInputBuffer(inIdx, 0, sampleSize, pts, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = decoder.dequeueOutputBuffer(info, 5_000L)
                if (outIdx >= 0) {
                    val outBuf = decoder.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0 && info.presentationTimeUs >= startUs) {
                        val chunk = ByteArray(info.size)
                        outBuf.position(info.offset)
                        outBuf.get(chunk)
                        pcmOut.write(chunk)
                    }
                    decoder.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                    break
                }
            }

            val raw = pcmOut.toByteArray()
            val frameSize = channelCount * 2
            if (raw.size < frameSize * 64) return null
            val reversed = reversePcmFrames(raw, frameSize)
            ReversedPcmAudio(reversed, sampleRate, channelCount)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
        }
    }

    /** Reverses 16-bit interleaved PCM audio frame-by-frame while preserving L/R channel order. */
    fun reversePcmFrames(pcmBytes: ByteArray, bytesPerFrame: Int): ByteArray {
        val safeFrame = bytesPerFrame.coerceAtLeast(2)
        val totalFrames = pcmBytes.size / safeFrame
        val out = ByteArray(totalFrames * safeFrame)
        for (i in 0 until totalFrames) {
            val srcPos = (totalFrames - 1 - i) * safeFrame
            val dstPos = i * safeFrame
            System.arraycopy(pcmBytes, srcPos, out, dstPos, safeFrame)
        }
        return out
    }
}
