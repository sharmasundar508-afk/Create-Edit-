package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.ClipSegment
import com.example.model.ExportConfig
import com.example.model.ExportOutputFormat
import com.example.model.ExportState
import com.example.model.StudioProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.coroutineContext
import kotlin.math.min

/**
 * Multi-format export & Cover Frame studio engine:
 * 1. Pure-Kotlin GIF89a LZW Animated GIF exporter (10fps looping GIF saved to Pictures/CreateEdit)
 * 2. Audio-Only exporter (Lossless Stereo WAV & Compact AAC M4A saved to Music/CreateEdit)
 * 3. Custom Cover / Thumbnail Frame extractor & stylized JPG cover saver
 */
object GifAndAudioExportEngine {

    /**
     * Extracts a video/image frame at [timelineMs] across [project] clips for Cover selection.
     */
    suspend fun extractCoverFrameBitmap(
        context: Context,
        project: StudioProject,
        timelineMs: Long,
        maxDim: Int = 720
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (project.clips.isEmpty()) return@withContext null
        var running = 0L
        var targetClip: ClipSegment = project.clips.first()
        var localMs = 0L
        for (clip in project.clips) {
            val end = running + clip.editedDurationMs
            if (timelineMs <= end || clip === project.clips.last()) {
                targetClip = clip
                localMs = (timelineMs - running).coerceIn(0L, clip.editedDurationMs)
                break
            }
            running = end
        }
        val raw = extractClipFrame(context, targetClip, localMs) ?: return@withContext null
        val scale = min(1f, maxDim.toFloat() / maxOf(raw.width, raw.height).coerceAtLeast(1))
        val outW = (raw.width * scale).toInt().coerceAtLeast(64)
        val outH = (raw.height * scale).toInt().coerceAtLeast(64)
        if (outW == raw.width && outH == raw.height) raw
        else Bitmap.createScaledBitmap(raw, outW, outH, true).also { raw.recycle() }
    }

    /**
     * Renders an optional title banner onto a Cover Frame and saves it as a high-quality JPEG
     * in app storage + MediaStore Pictures/CreateEdit.
     */
    suspend fun saveCoverThumbnailJpg(
        context: Context,
        project: StudioProject,
        coverTimeMs: Long,
        coverTitle: String,
        showTitleBanner: Boolean
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseBmp = extractCoverFrameBitmap(context, project, coverTimeMs, maxDim = 1080)
                ?: error("Could not extract cover frame from timeline.")
            val mutable = baseBmp.copy(Bitmap.Config.ARGB_8888, true)
            baseBmp.recycle()

            if (showTitleBanner && coverTitle.isNotBlank()) {
                val canvas = Canvas(mutable)
                val w = mutable.width.toFloat()
                val h = mutable.height.toFloat()
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                paint.color = Color.argb(175, 10, 14, 24)
                val padX = w * 0.08f
                val boxTop = h * 0.72f
                val boxBottom = h * 0.88f
                canvas.drawRoundRect(RectF(padX, boxTop, w - padX, boxBottom), 22f, 22f, paint)

                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.DEFAULT_BOLD
                    textSize = (w * 0.068f).coerceIn(24f, 68f)
                }
                val fm = textPaint.fontMetrics
                val cy = (boxTop + boxBottom) * 0.5f - (fm.ascent + fm.descent) * 0.5f
                canvas.drawText(coverTitle.take(36), w * 0.5f, cy, textPaint)
            }

            val dir = File(context.filesDir, "covers").apply { mkdirs() }
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "CreateEdit_Cover_$ts.jpg"
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { fos ->
                mutable.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            mutable.recycle()

            saveImageToMediaStore(context, outFile, fileName, "image/jpeg")
            val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile).toString()
            shareUri to fileName
        }
    }

    /**
     * Exports the project timeline as an Animated Looping GIF (GIF89a) saved to Pictures/CreateEdit.
     */
    suspend fun exportAnimatedGif(
        context: Context,
        project: StudioProject,
        onProgress: (Int, String) -> Unit
    ): ExportState = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        try {
            if (project.clips.isEmpty()) return@withContext ExportState.Error("Add at least one clip to export GIF.")
            val totalMs = project.totalDurationMs.coerceIn(500L, 12_000L) // cap GIF at 12s for snappy size
            val gifFps = 10
            val frameCount = ((totalMs / 1000.0) * gifFps).toInt().coerceIn(6, 90)
            val delayCs = (100 / gifFps).coerceAtLeast(6)

            val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeTitle = project.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "CreateEdit" }
            val fileName = "${safeTitle}_Animated_$ts.gif"
            val outFile = File(exportsDir, fileName)

            val ratio = project.aspectRatio.ratio ?: (9f / 16f)
            val gifW = if (ratio >= 1f) 360 else 280
            val gifH = (gifW / ratio).toInt().coerceIn(180, 480)

            onProgress(5, "Sampling $frameCount frames for Animated GIF...")
            FileOutputStream(outFile).use { fos ->
                val encoder = PureKotlinGifEncoder(fos, gifW, gifH)
                encoder.writeHeader()
                for (i in 0 until frameCount) {
                    coroutineContext.ensureActive()
                    val tMs = (totalMs * i) / frameCount.coerceAtLeast(1)
                    val frameBmp = extractCoverFrameBitmap(context, project, tMs, maxDim = maxOf(gifW, gifH))
                    val scaled = if (frameBmp != null) {
                        Bitmap.createScaledBitmap(frameBmp, gifW, gifH, true).also {
                            if (it !== frameBmp) frameBmp.recycle()
                        }
                    } else {
                        Bitmap.createBitmap(gifW, gifH, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLACK) }
                    }
                    encoder.addFrame(scaled, delayCs)
                    scaled.recycle()
                    onProgress(((i + 1) * 92 / frameCount).coerceIn(5, 92), "Encoding GIF frame ${i + 1}/$frameCount...")
                }
                encoder.finish()
            }

            onProgress(96, "Saving Animated GIF to Gallery...")
            val savedUri = saveImageToMediaStore(context, outFile, fileName, "image/gif")
            val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile).toString()
            ExportState.Success(
                outputUriString = savedUri ?: shareUri,
                shareUriString = shareUri,
                fileName = fileName,
                sizeBytes = outFile.length(),
                resolutionLabel = "GIF",
                fps = gifFps,
                autoEnhanced = false,
                codecLabel = "Animated GIF89a",
                dimensionsLabel = "${gifW}×${gifH}",
                durationRenderMs = (System.currentTimeMillis() - started).coerceAtLeast(100L)
            )
        } catch (t: Throwable) {
            ExportState.Error("GIF export failed: ${t.localizedMessage ?: "Unknown error"}")
        }
    }

    /**
     * Exports frame-by-frame ARGB_8888 PNG sequence packaged inside a single .zip archive
     * (applying alpha transparency when Chroma Key cutout is active) saved to Downloads/CreateEdit.
     */
    suspend fun exportTransparentPngSequence(
        context: Context,
        project: StudioProject,
        config: ExportConfig,
        onProgress: (Int, String) -> Unit
    ): ExportState = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        try {
            if (project.clips.isEmpty()) return@withContext ExportState.Error("Add at least one clip to export PNG sequence.")
            val targetFps = config.fps.coerceIn(12, 30)
            val totalMs = project.totalDurationMs.coerceIn(400L, 10_000L)
            val frameCount = ((totalMs / 1000.0) * targetFps).toInt().coerceIn(8, 120)

            val ratio = project.aspectRatio.ratio ?: (9f / 16f)
            val outH = config.resolutionHeight.coerceIn(720, 1080)
            val outW = (outH * ratio).toInt().coerceIn(360, 1920)
            val safeW = if (outW % 2 == 0) outW else outW + 1
            val safeH = if (outH % 2 == 0) outH else outH + 1

            val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeTitle = project.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "CreateEdit" }
            val fileName = "${safeTitle}_PNGSeq_${safeH}p_$ts.zip"
            val outZip = File(exportsDir, fileName)

            val firstClip = project.clips.firstOrNull()
            val chroma = firstClip?.chromaKey

            onProgress(5, "Rendering $frameCount ARGB PNG frames...")
            java.util.zip.ZipOutputStream(FileOutputStream(outZip)).use { zos ->
                val baos = ByteArrayOutputStream()
                for (i in 0 until frameCount) {
                    coroutineContext.ensureActive()
                    val tMs = (totalMs * i) / frameCount.coerceAtLeast(1)
                    val frameBmp = extractCoverFrameBitmap(context, project, tMs, maxDim = maxOf(safeW, safeH))
                    val scaled = if (frameBmp != null) {
                        Bitmap.createScaledBitmap(frameBmp, safeW, safeH, true).also {
                            if (it !== frameBmp) frameBmp.recycle()
                        }
                    } else {
                        Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
                    }
                    val argb = if (scaled.config != Bitmap.Config.ARGB_8888) {
                        scaled.copy(Bitmap.Config.ARGB_8888, true).also { scaled.recycle() }
                    } else scaled

                    if (chroma != null && chroma.enabled) {
                        applyChromaAlphaMask(argb, chroma)
                    }

                    baos.reset()
                    argb.compress(Bitmap.CompressFormat.PNG, 100, baos)
                    argb.recycle()

                    val entryName = String.format(Locale.US, "frame_%04d.png", i + 1)
                    zos.putNextEntry(java.util.zip.ZipEntry(entryName))
                    zos.write(baos.toByteArray())
                    zos.closeEntry()

                    onProgress(((i + 1) * 92 / frameCount).coerceIn(5, 92), "Packing PNG frame ${i + 1}/$frameCount...")
                }
            }

            onProgress(96, "Saving PNG Sequence ZIP to Downloads...")
            val savedUri = saveZipToDownloadsMediaStore(context, outZip, fileName)
            val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outZip).toString()
            ExportState.Success(
                outputUriString = savedUri ?: shareUri,
                shareUriString = shareUri,
                fileName = fileName,
                sizeBytes = outZip.length(),
                resolutionLabel = "PNG ZIP",
                fps = targetFps,
                autoEnhanced = false,
                codecLabel = "ARGB_8888 PNG Sequence ($frameCount frames)",
                dimensionsLabel = "${safeW}×${safeH}",
                durationRenderMs = (System.currentTimeMillis() - started).coerceAtLeast(100L)
            )
        } catch (t: Throwable) {
            ExportState.Error("PNG Sequence export failed: ${t.localizedMessage ?: "Unknown error"}")
        }
    }

    private fun applyChromaAlphaMask(bmp: Bitmap, chroma: com.example.model.ChromaKeyConfig) {
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        val (tr, tg, tb) = chroma.resolvedTargetRgb()
        val kr = (tr * 255f).toInt()
        val kg = (tg * 255f).toInt()
        val kb = (tb * 255f).toInt()
        val thresh = (chroma.sensitivity * 220f).coerceIn(20f, 210f)
        val soft = (chroma.smoothness * 90f).coerceIn(4f, 80f)
        for (idx in pixels.indices) {
            val c = pixels[idx]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val dr = r - kr
            val dg = g - kg
            val db = b - kb
            val dist = kotlin.math.sqrt((dr * dr + dg * dg + db * db).toDouble()).toFloat()
            val alpha = when {
                dist <= thresh -> 0
                dist >= thresh + soft -> 255
                else -> (((dist - thresh) / soft) * 255f).toInt().coerceIn(0, 255)
            }
            pixels[idx] = (alpha shl 24) or (c and 0x00FFFFFF)
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    /**
     * Exports Audio-Only mix of the project timeline (main clip audio + primary BGM + extra tracks)
     * as either Lossless Stereo 44.1kHz WAV or Compact AAC M4A.
     */
    suspend fun exportAudioOnly(
        context: Context,
        project: StudioProject,
        config: ExportConfig,
        onProgress: (Int, String) -> Unit
    ): ExportState = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        try {
            val totalMs = project.totalDurationMs.coerceIn(500L, 180_000L)
            val sampleRate = 44_100
            val channels = 2
            val totalFrames = ((totalMs / 1000.0) * sampleRate).toInt().coerceIn(sampleRate / 2, sampleRate * 180)
            val mixBuffer = FloatArray(totalFrames * channels)

            onProgress(12, "Extracting & mixing main clip audio...")
            var timelineOffsetMs = 0L
            project.clips.forEach { clip ->
                coroutineContext.ensureActive()
                if (!clip.isImage && !clip.isMuted && clip.volume > 0.01f) {
                    val decoded = decodeAudioToStereo44k(
                        context = context,
                        uriString = clip.playbackUriString,
                        startMs = if (clip.isReversed && !clip.reversedUriString.isNullOrBlank()) 0L else clip.trimStartMs,
                        maxDurationMs = clip.editedDurationMs
                    )
                    if (decoded != null) {
                        mixInto(mixBuffer, decoded, timelineOffsetMs, sampleRate, clip.volume.coerceIn(0f, 2f))
                    }
                }
                timelineOffsetMs += clip.editedDurationMs
            }

            onProgress(45, "Mixing BGM & multi-track voiceovers...")
            if (!project.audioTrackUriString.isNullOrBlank() && project.audioVolume > 0.01f) {
                OfflineAudioSynthesizer.ensureBuiltInUriReadySync(context, project.audioTrackUriString)
                val decodedBgm = decodeAudioToStereo44k(
                    context = context,
                    uriString = project.audioTrackUriString,
                    startMs = 0L,
                    maxDurationMs = totalMs
                )
                if (decodedBgm != null) {
                    mixInto(mixBuffer, decodedBgm, project.audioStartOffsetMs, sampleRate, project.audioVolume.coerceIn(0f, 1.5f))
                }
            }

            project.extraAudioTracks.filter { !it.isMuted && it.volume > 0.01f }.forEach { extra ->
                coroutineContext.ensureActive()
                OfflineAudioSynthesizer.ensureBuiltInUriReadySync(context, extra.uriString)
                val decoded = decodeAudioToStereo44k(context, extra.uriString, 0L, extra.durationMs)
                if (decoded != null) {
                    mixInto(mixBuffer, decoded, extra.startOffsetMs, sampleRate, extra.volume.coerceIn(0f, 1.5f))
                }
            }

            // Soft-limit & convert to 16-bit PCM
            onProgress(70, "Mastering stereo audio...")
            val pcmBytes = ByteArray(mixBuffer.size * 2)
            val bb = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
            for (sample in mixBuffer) {
                val limited = kotlin.math.tanh(sample.toDouble()).toFloat()
                val s16 = (limited * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                bb.putShort(s16)
            }

            val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeTitle = project.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "CreateEdit" }
            val isM4a = config.outputFormat == ExportOutputFormat.AUDIO_M4A
            val fileName = if (isM4a) "${safeTitle}_Audio_$ts.m4a" else "${safeTitle}_Audio_$ts.wav"
            val outFile = File(exportsDir, fileName)

            if (isM4a) {
                onProgress(82, "Encoding AAC M4A audio...")
                encodePcmToM4a(pcmBytes, sampleRate, channels, config.audioBitrateKbps * 1000, outFile)
            } else {
                onProgress(82, "Writing lossless WAV file...")
                writeWavFile(outFile, pcmBytes, sampleRate, channels)
            }

            onProgress(95, "Saving audio to Music/CreateEdit...")
            val mime = if (isM4a) "audio/mp4" else "audio/wav"
            val savedUri = saveAudioToMediaStore(context, outFile, fileName, mime)
            val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile).toString()

            ExportState.Success(
                outputUriString = savedUri ?: shareUri,
                shareUriString = shareUri,
                fileName = fileName,
                sizeBytes = outFile.length(),
                resolutionLabel = if (isM4a) "M4A" else "WAV",
                fps = 0,
                autoEnhanced = false,
                codecLabel = if (isM4a) "AAC Stereo ${config.audioBitrateKbps}kbps" else "PCM 16-bit 44.1kHz WAV",
                dimensionsLabel = "Audio Only",
                durationRenderMs = (System.currentTimeMillis() - started).coerceAtLeast(100L)
            )
        } catch (t: Throwable) {
            ExportState.Error("Audio export failed: ${t.localizedMessage ?: "Unknown error"}")
        }
    }

    private fun extractClipFrame(context: Context, clip: ClipSegment, localMs: Long): Bitmap? {
        if (clip.isImage) {
            val uri = Uri.parse(clip.uriString)
            return runCatching {
                if (uri.scheme == "file" && uri.path != null) {
                    android.graphics.BitmapFactory.decodeFile(uri.path)
                } else {
                    context.contentResolver.openInputStream(uri)?.use {
                        android.graphics.BitmapFactory.decodeStream(it)
                    }
                }
            }.getOrNull()
        }
        val retriever = MediaMetadataRetriever()
        return try {
            val uri = Uri.parse(clip.playbackUriString)
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            val srcMs = if (clip.isReversed && !clip.reversedUriString.isNullOrBlank()) {
                localMs
            } else {
                clip.trimStartMs + (localMs * clip.effectivePlaybackSpeed).toLong()
            }
            retriever.getFrameAtTime(srcMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun mixInto(
        dest: FloatArray,
        srcStereo: ShortArray,
        offsetMs: Long,
        sampleRate: Int,
        gain: Float
    ) {
        val startSample = ((offsetMs.coerceAtLeast(0L) / 1000.0) * sampleRate).toInt() * 2
        val maxWrite = min(srcStereo.size, dest.size - startSample)
        if (maxWrite <= 0) return
        val inv = gain / 32768f
        for (i in 0 until maxWrite) {
            dest[startSample + i] += srcStereo[i] * inv
        }
    }

    private fun decodeAudioToStereo44k(
        context: Context,
        uriString: String,
        startMs: Long,
        maxDurationMs: Long
    ): ShortArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            val uri = Uri.parse(uriString)
            val audioPath = uri.path
            if (uri.scheme == "file" && !audioPath.isNullOrEmpty()) {
                extractor.setDataSource(audioPath)
            } else {
                extractor.setDataSource(context, uri, null)
            }
            var trackIdx = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                if ((f.getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) {
                    trackIdx = i
                    format = f
                    break
                }
            }
            if (trackIdx < 0 || format == null) return null
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val srcRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val srcCh = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
            extractor.selectTrack(trackIdx)
            val startUs = startMs.coerceAtLeast(0L) * 1000L
            val endUs = startUs + maxDurationMs.coerceAtLeast(250L) * 1000L
            if (startUs > 0L) extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val rawOut = ByteArrayOutputStream()
            val info = MediaCodec.BufferInfo()
            var inDone = false
            var outDone = false
            val maxBytes = 16 * 1024 * 1024

            while (!outDone && rawOut.size() < maxBytes) {
                if (!inDone) {
                    val idx = codec.dequeueInputBuffer(5_000L)
                    if (idx >= 0) {
                        val buf = codec.getInputBuffer(idx) ?: continue
                        val sz = extractor.readSampleData(buf, 0)
                        val pts = extractor.sampleTime
                        if (sz < 0 || pts > endUs) {
                            codec.queueInputBuffer(idx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inDone = true
                        } else {
                            codec.queueInputBuffer(idx, 0, sz, pts, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 5_000L)
                if (outIdx >= 0) {
                    val buf = codec.getOutputBuffer(outIdx)
                    if (buf != null && info.size > 0 && info.presentationTimeUs >= startUs) {
                        val arr = ByteArray(info.size)
                        buf.position(info.offset)
                        buf.get(arr)
                        rawOut.write(arr)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outDone = true
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inDone) {
                    break
                }
            }

            val bytes = rawOut.toByteArray()
            val srcSamples = ShortArray(bytes.size / 2)
            ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(srcSamples)
            val srcFrames = srcSamples.size / srcCh
            if (srcFrames <= 0) return null
            val dstFrames = ((srcFrames.toDouble() * 44_100.0) / srcRate.coerceAtLeast(8000)).toInt().coerceAtLeast(1)
            val dst = ShortArray(dstFrames * 2)
            for (f in 0 until dstFrames) {
                val sf = ((f.toDouble() * srcRate) / 44_100.0).toInt().coerceIn(0, srcFrames - 1)
                if (srcCh == 1) {
                    val v = srcSamples[sf]
                    dst[f * 2] = v
                    dst[f * 2 + 1] = v
                } else {
                    dst[f * 2] = srcSamples[sf * 2]
                    dst[f * 2 + 1] = srcSamples[sf * 2 + 1]
                }
            }
            dst
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun writeWavFile(file: File, pcmData: ByteArray, sampleRate: Int, channels: Int) {
        val byteRate = sampleRate * channels * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + pcmData.size)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * 2).toShort())
            putShort(16)
            put("data".toByteArray())
            putInt(pcmData.size)
        }.array()
        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(pcmData)
        }
    }

    private fun encodePcmToM4a(pcmData: ByteArray, sampleRate: Int, channels: Int, bitrateBps: Int, outFile: File) {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrateBps.coerceIn(96_000, 320_000))
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var started = false
        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()
            val info = MediaCodec.BufferInfo()
            val bytesPerSec = sampleRate * channels * 2
            var offset = 0
            var ptsUs = 0L
            var eosSent = false
            var eosRecv = false

            while (!eosRecv) {
                if (!eosSent) {
                    val inIdx = encoder.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val buf = encoder.getInputBuffer(inIdx) ?: continue
                        buf.clear()
                        val toWrite = min(4096, min(pcmData.size - offset, buf.remaining()))
                        if (toWrite <= 0) {
                            encoder.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            eosSent = true
                        } else {
                            buf.put(pcmData, offset, toWrite)
                            offset += toWrite
                            val isLast = offset >= pcmData.size
                            encoder.queueInputBuffer(
                                inIdx,
                                0,
                                toWrite,
                                ptsUs,
                                if (isLast) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
                            )
                            ptsUs += (toWrite.toLong() * 1_000_000L) / bytesPerSec
                            if (isLast) eosSent = true
                        }
                    }
                }
                val outIdx = encoder.dequeueOutputBuffer(info, 5_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        started = true
                    }
                    outIdx >= 0 -> {
                        val outBuf = encoder.getOutputBuffer(outIdx)
                        if (outBuf != null && started && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(trackIndex, outBuf, info)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) eosRecv = true
                    }
                }
            }
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            if (started) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun saveImageToMediaStore(context: Context, file: File, name: String, mime: String): String? = runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CreateEdit")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        context.contentResolver.openOutputStream(uri)?.use { out ->
            FileInputStream(file).use { input -> input.copyTo(out) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        }
        uri.toString()
    }.getOrNull()

    private fun saveAudioToMediaStore(context: Context, file: File, name: String, mime: String): String? = runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, name)
            put(MediaStore.Audio.Media.MIME_TYPE, mime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/CreateEdit")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        context.contentResolver.openOutputStream(uri)?.use { out ->
            FileInputStream(file).use { input -> input.copyTo(out) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Audio.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        }
        uri.toString()
    }.getOrNull()

    private fun saveZipToDownloadsMediaStore(context: Context, file: File, name: String): String? = runCatching {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, name)
            put(MediaStore.Downloads.MIME_TYPE, "application/zip")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/CreateEdit")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        context.contentResolver.openOutputStream(uri)?.use { out ->
            FileInputStream(file).use { input -> input.copyTo(out) }
        }
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        context.contentResolver.update(uri, values, null, null)
        uri.toString()
    }.getOrNull()
}

/**
 * Self-contained GIF89a LZW Animated GIF Encoder (6x6x6 Web-Safe + Grayscale 256-color palette
 * with Netscape 2.0 infinite looping). Zero native/external dependencies.
 */
class PureKotlinGifEncoder(
    private val out: OutputStream,
    private val width: Int,
    private val height: Int
) {
    private val palette = ByteArray(256 * 3)

    init {
        // 6x6x6 RGB cube (216 colors) + 40 grayscale shades = 256 colors
        var p = 0
        for (r in 0..5) {
            for (g in 0..5) {
                for (b in 0..5) {
                    palette[p++] = (r * 51).toByte()
                    palette[p++] = (g * 51).toByte()
                    palette[p++] = (b * 51).toByte()
                }
            }
        }
        for (i in 0 until 40) {
            val v = ((i * 255) / 39).toByte()
            palette[p++] = v
            palette[p++] = v
            palette[p++] = v
        }
    }

    fun writeHeader() {
        out.write("GIF89a".toByteArray())
        writeShort(width)
        writeShort(height)
        out.write(0xF7) // Global Color Table flag (1), color res (7), sort (0), size (7 => 256)
        out.write(0)    // Background color index
        out.write(0)    // Pixel aspect ratio
        out.write(palette)
        // Netscape 2.0 Application Extension for infinite looping
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
        out.write("NETSCAPE2.0".toByteArray())
        out.write(byteArrayOf(0x03, 0x01, 0x00, 0x00, 0x00))
    }

    fun addFrame(bitmap: Bitmap, delayCentiseconds: Int) {
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val indexed = ByteArray(width * height)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (((c shr 16) and 0xFF) * 5 + 127) / 255
            val g = (((c shr 8) and 0xFF) * 5 + 127) / 255
            val b = ((c and 0xFF) * 5 + 127) / 255
            indexed[i] = (r * 36 + g * 6 + b).toByte()
        }

        // Graphic Control Extension
        out.write(byteArrayOf(0x21, 0xF9.toByte(), 0x04, 0x04))
        writeShort(delayCentiseconds.coerceAtLeast(4))
        out.write(0)
        out.write(0)

        // Image Descriptor
        out.write(0x2C)
        writeShort(0)
        writeShort(0)
        writeShort(width)
        writeShort(height)
        out.write(0) // No local color table

        // LZW Image Data (8-bit min code size)
        writeLzwCompressed(indexed, 8)
    }

    fun finish() {
        out.write(0x3B) // GIF Trailer
        out.flush()
    }

    private fun writeShort(v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
    }

    private fun writeLzwCompressed(indices: ByteArray, minCodeSize: Int) {
        out.write(minCodeSize)
        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1
        var codeSize = minCodeSize + 1
        var nextCode = eoiCode + 1
        val maxTable = 4096

        val subBlock = ByteArray(256)
        var subLen = 0
        var bitBuf = 0
        var bitCount = 0

        fun flushSubBlock() {
            if (subLen > 0) {
                out.write(subLen)
                out.write(subBlock, 0, subLen)
                subLen = 0
            }
        }

        fun emitCode(code: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += codeSize
            while (bitCount >= 8) {
                subBlock[subLen++] = (bitBuf and 0xFF).toByte()
                bitBuf = bitBuf ushr 8
                bitCount -= 8
                if (subLen == 254) flushSubBlock()
            }
        }

        val dict = HashMap<Int, Int>(4096)
        emitCode(clearCode)
        var prefix = indices[0].toInt() and 0xFF
        for (i in 1 until indices.size) {
            val k = indices[i].toInt() and 0xFF
            val key = (prefix shl 8) or k
            val existing = dict[key]
            if (existing != null) {
                prefix = existing
            } else {
                emitCode(prefix)
                if (nextCode < maxTable) {
                    dict[key] = nextCode++
                    if (nextCode > (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                } else {
                    emitCode(clearCode)
                    dict.clear()
                    codeSize = minCodeSize + 1
                    nextCode = eoiCode + 1
                }
                prefix = k
            }
        }
        emitCode(prefix)
        emitCode(eoiCode)
        if (bitCount > 0) {
            subBlock[subLen++] = (bitBuf and 0xFF).toByte()
        }
        flushSubBlock()
        out.write(0) // Block terminator
    }
}
