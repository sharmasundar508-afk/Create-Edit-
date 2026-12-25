package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import com.example.model.ClipSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * On-device optical motion analyzer that samples downscaled frames across a video clip's
 * trimmed range using [MediaMetadataRetriever] and computes real frame-to-frame camera shake.
 */
object VideoStabilizationAnalyzer {

    private const val ANALYSIS_WIDTH = 80
    private const val ANALYSIS_HEIGHT = 45
    private const val MIN_SAMPLES = 8
    private const val MAX_SAMPLES = 48

    suspend fun analyzeClipMotion(
        context: Context,
        clip: ClipSegment,
        onProgress: (Float) -> Unit = {}
    ): StabilizationAnalysisResult = withContext(Dispatchers.Default) {
        if (clip.isImage) {
            onProgress(1f)
            return@withContext StabilizationAnalysisResult(
                samples = emptyList(),
                shakeReductionPercent = 0,
                rawShakeRms = 0f,
                stabilizedShakeRms = 0f
            )
        }

        val startMs = clip.trimStartMs.coerceAtLeast(0L)
        val endMs = clip.trimEndMs.coerceAtLeast(startMs + 300L)
        val spanMs = (endMs - startMs).coerceAtLeast(300L)
        // Sample roughly 6 frames per second, clamped to [8..48] for responsive mobile UX
        val sampleCount = ((spanMs / 160L).toInt() + 1).coerceIn(MIN_SAMPLES, MAX_SAMPLES)
        val stepMs = spanMs.toFloat() / (sampleCount - 1).coerceAtLeast(1)

        val steps = ArrayList<OpticalMotionStep>(sampleCount)
        val retriever = MediaMetadataRetriever()

        try {
            val uri = Uri.parse(clip.uriString)
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }

            var prevLuma: FloatArray? = null
            for (i in 0 until sampleCount) {
                coroutineContext.ensureActive()
                val timeMs = (startMs + (i * stepMs).toLong()).coerceIn(startMs, endMs)
                val frame = extractScaledGrayscaleFrame(retriever, timeMs * 1_000L)
                if (frame != null) {
                    val prev = prevLuma
                    if (prev == null) {
                        steps.add(OpticalMotionStep(timeMs = timeMs, dx = 0f, dy = 0f, dRollDeg = 0f))
                    } else {
                        steps.add(
                            StabilizationTrajectoryMath.estimateFramePairMotion(
                                prevLuma = prev,
                                currLuma = frame,
                                width = ANALYSIS_WIDTH,
                                height = ANALYSIS_HEIGHT,
                                timeMs = timeMs
                            )
                        )
                    }
                    prevLuma = frame
                }
                onProgress((i + 1).toFloat() / sampleCount.toFloat())
            }
        } catch (_: Throwable) {
            // Gracefully return any partial samples if codec or URI fails frame extraction
        } finally {
            try {
                retriever.release()
            } catch (_: Throwable) {
            }
        }

        onProgress(1f)
        StabilizationTrajectoryMath.computeStabilizationProfile(steps)
    }

    private fun extractScaledGrayscaleFrame(
        retriever: MediaMetadataRetriever,
        timeUs: Long
    ): FloatArray? {
        val rawBmp: Bitmap = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    timeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    ANALYSIS_WIDTH,
                    ANALYSIS_HEIGHT
                )
            } else {
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
        } catch (_: Throwable) {
            null
        } ?: return null

        val sizedBmp = if (rawBmp.width == ANALYSIS_WIDTH && rawBmp.height == ANALYSIS_HEIGHT) {
            rawBmp
        } else {
            Bitmap.createScaledBitmap(rawBmp, ANALYSIS_WIDTH, ANALYSIS_HEIGHT, true).also {
                if (it !== rawBmp) rawBmp.recycle()
            }
        }

        val pixels = IntArray(ANALYSIS_WIDTH * ANALYSIS_HEIGHT)
        sizedBmp.getPixels(pixels, 0, ANALYSIS_WIDTH, 0, 0, ANALYSIS_WIDTH, ANALYSIS_HEIGHT)
        sizedBmp.recycle()

        val luma = FloatArray(pixels.size)
        for (i in pixels.indices) {
            val px = pixels[i]
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            luma[i] = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        }
        return luma
    }
}
