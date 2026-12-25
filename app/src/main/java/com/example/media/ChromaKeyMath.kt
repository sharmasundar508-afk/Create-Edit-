package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure JVM-testable HSV/RGB color picker math, YCbCr chroma keying math,
 * and spill-suppression calculations for precise green/blue-screen removal.
 */
object ChromaKeyMath {

    data class HsvColor(
        val hueDeg: Float,       // 0f..360f
        val saturation: Float,   // 0f..1f
        val value: Float         // 0f..1f
    )

    fun hsvToArgbLong(hueDeg: Float, saturation: Float, value: Float): Long {
        val h = ((hueDeg % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)
        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    fun argbLongToHsv(argb: Long): HsvColor {
        val color = argb.toInt()
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f

        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC

        val hue = when {
            delta < 1e-5f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val sat = if (maxC < 1e-5f) 0f else (delta / maxC)
        return HsvColor(hueDeg = hue, saturation = sat.coerceIn(0f, 1f), value = maxC.coerceIn(0f, 1f))
    }

    fun formatHexRgb(argb: Long): String {
        val rgb = (argb and 0xFFFFFFL).toInt()
        return String.format(Locale.US, "#%06X", rgb)
    }

    /**
     * Converts normalized RGB [0..1] to CbCr chrominance coordinates (Rec. 709)
     * so shadows and highlights on a green/blue screen key evenly without luminance artifacts.
     */
    fun rgbToCbCr(r: Float, g: Float, b: Float): Pair<Float, Float> {
        val cb = -0.1146f * r - 0.3854f * g + 0.5000f * b
        val cr = 0.5000f * r - 0.4542f * g - 0.0458f * b
        return cb to cr
    }

    /**
     * Evaluates foreground alpha [0 = keyed out, 1 = opaque foreground] using
     * chrominance-plane distance + subtle luminance weighting (matching GPU shader).
     */
    fun computeChromaAlpha(
        pixelR: Float,
        pixelG: Float,
        pixelB: Float,
        keyR: Float,
        keyG: Float,
        keyB: Float,
        sensitivity: Float,
        smoothness: Float
    ): Float {
        val (pCb, pCr) = rgbToCbCr(pixelR, pixelG, pixelB)
        val (kCb, kCr) = rgbToCbCr(keyR, keyG, keyB)
        val chromaDist = hypot((pCb - kCb).toDouble(), (pCr - kCr).toDouble()).toFloat()
        val pY = 0.2126f * pixelR + 0.7152f * pixelG + 0.0722f * pixelB
        val kY = 0.2126f * keyR + 0.7152f * keyG + 0.0722f * keyB
        val dist = chromaDist + abs(pY - kY) * 0.18f

        val edge0 = sensitivity.coerceIn(0.05f, 0.75f) * 0.65f
        val edge1 = edge0 + smoothness.coerceIn(0.02f, 0.45f) * 0.65f
        val t = ((dist - edge0) / (edge1 - edge0).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}

/**
 * Android frame sampler for the interactive on-canvas chroma key eyedropper tool.
 */
object VideoFrameColorSampler {

    suspend fun extractFrameAtMs(
        context: Context,
        uriString: String,
        isImage: Boolean,
        frameTimeMs: Long
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (uriString.isBlank()) return@withContext null
        val uri = Uri.parse(uriString)
        if (isImage) {
            return@withContext runCatching {
                val chromaPath = uri.path
                val input = if (uri.scheme == "file" && !chromaPath.isNullOrEmpty()) {
                    java.io.FileInputStream(chromaPath)
                } else {
                    context.contentResolver.openInputStream(uri)
                }
                input?.use { stream ->
                    val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }
                    android.graphics.BitmapFactory.decodeStream(stream, null, opts)
                }
            }.getOrNull()
        }

        val retriever = MediaMetadataRetriever()
        return@withContext try {
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            val timeUs = (frameTimeMs.coerceAtLeast(0L)) * 1_000L
            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(timeUs)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Averages a 5x5 pixel kernel around normalized (normX, normY) in [0..1] to suppress
     * video compression noise when sampling a green/blue screen backdrop.
     */
    fun sampleAverageColor(bitmap: Bitmap, normX: Float, normY: Float): Long {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return 0xFF14D92A
        val cx = (normX.coerceIn(0f, 1f) * (w - 1)).roundToInt()
        val cy = (normY.coerceIn(0f, 1f) * (h - 1)).roundToInt()
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        for (dy in -2..2) {
            val py = (cy + dy).coerceIn(0, h - 1)
            for (dx in -2..2) {
                val px = (cx + dx).coerceIn(0, w - 1)
                val pixel = bitmap.getPixel(px, py)
                rSum += (pixel shr 16) and 0xFF
                gSum += (pixel shr 8) and 0xFF
                bSum += pixel and 0xFF
                count++
            }
        }
        val r = (rSum / count.coerceAtLeast(1L)) and 0xFFL
        val g = (gSum / count.coerceAtLeast(1L)) and 0xFFL
        val b = (bSum / count.coerceAtLeast(1L)) and 0xFFL
        return (0xFFL shl 24) or (r shl 16) or (g shl 8) or b
    }
}
