package com.example.media

import com.example.model.CustomCubeLutProfile
import com.example.model.ToneCurveValues
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Packed 2D horizontal slice-atlas of a 3D LUT cube (size x size x size) in RGBA8888 format.
 * Width = cubeSize * cubeSize, Height = cubeSize.
 * Slice b (blue) sits at horizontal block [b * cubeSize .. (b + 1) * cubeSize - 1],
 * with X = red [0..cubeSize-1] and Y = green [0..cubeSize-1].
 * Works on 100% of Android OpenGL ES 2.0/3.0 GPUs without relying on GL_TEXTURE_3D.
 */
class CubeLut3dAtlas(
    val cubeSize: Int,
    val rgbaBytes: ByteArray
) {
    val textureWidth: Int get() = cubeSize * cubeSize
    val textureHeight: Int get() = cubeSize
}

/**
 * Pure JVM-testable parser for standard DaVinci Resolve / Adobe Premiere / Lightroom .cube 1D and 3D LUT files.
 * - Supports TITLE, LUT_3D_SIZE, LUT_1D_SIZE, DOMAIN_MIN, DOMAIN_MAX, and arbitrary comment lines.
 * - Produces both a compact CustomCubeLutProfile (for fallback & serialization) AND a full
 *   trilinearly-resampled 16x16x16 GPU 3D LUT atlas for cinema-accurate cross-channel color grading.
 */
object CubeLutParser {

    const val ATLAS_CUBE_SIZE: Int = 16

    private data class ParsedCubeData(
        val title: String,
        val lut3dSize: Int,
        val lut1dSize: Int,
        val domainMin: FloatArray,
        val domainMax: FloatArray,
        val triplets: List<FloatArray>
    )

    private fun parseRaw(rawText: String, fallbackName: String): ParsedCubeData? {
        if (rawText.isBlank()) return null
        var title = fallbackName
        var lut3dSize = 0
        var lut1dSize = 0
        val domainMin = floatArrayOf(0f, 0f, 0f)
        val domainMax = floatArrayOf(1f, 1f, 1f)
        val triplets = ArrayList<FloatArray>(4096)

        rawText.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEach
            when {
                line.startsWith("TITLE", ignoreCase = true) -> {
                    val extracted = line.substringAfter(" ").trim().trim('"')
                    if (extracted.isNotBlank()) title = extracted.take(40)
                }
                line.startsWith("LUT_3D_SIZE", ignoreCase = true) -> {
                    lut3dSize = line.substringAfter(" ").trim().toIntOrNull() ?: 0
                }
                line.startsWith("LUT_1D_SIZE", ignoreCase = true) -> {
                    lut1dSize = line.substringAfter(" ").trim().toIntOrNull() ?: 0
                }
                line.startsWith("DOMAIN_MIN", ignoreCase = true) -> {
                    val parts = line.substringAfter(" ").trim().split(Regex("\\s+"))
                    if (parts.size >= 3) {
                        domainMin[0] = parts[0].toFloatOrNull() ?: 0f
                        domainMin[1] = parts[1].toFloatOrNull() ?: 0f
                        domainMin[2] = parts[2].toFloatOrNull() ?: 0f
                    }
                }
                line.startsWith("DOMAIN_MAX", ignoreCase = true) -> {
                    val parts = line.substringAfter(" ").trim().split(Regex("\\s+"))
                    if (parts.size >= 3) {
                        domainMax[0] = parts[0].toFloatOrNull() ?: 1f
                        domainMax[1] = parts[1].toFloatOrNull() ?: 1f
                        domainMax[2] = parts[2].toFloatOrNull() ?: 1f
                    }
                }
                line[0].isDigit() || line[0] == '-' || line[0] == '.' -> {
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 3) {
                        val r = parts[0].toFloatOrNull()
                        val g = parts[1].toFloatOrNull()
                        val b = parts[2].toFloatOrNull()
                        if (r != null && g != null && b != null) {
                            triplets.add(
                                floatArrayOf(
                                    r.coerceIn(0f, 1.5f),
                                    g.coerceIn(0f, 1.5f),
                                    b.coerceIn(0f, 1.5f)
                                )
                            )
                        }
                    }
                }
            }
        }
        if (triplets.size < 2) return null
        return ParsedCubeData(title, lut3dSize, lut1dSize, domainMin, domainMax, triplets)
    }

    fun parseCubeText(
        rawText: String,
        fallbackName: String = "Custom LUT",
        cubeFilePath: String? = null
    ): CustomCubeLutProfile? {
        val data = parseRaw(rawText, fallbackName) ?: return null
        val triplets = data.triplets
        val lut3dSize = data.lut3dSize
        val lut1dSize = data.lut1dSize

        val knots = floatArrayOf(0.0f, 0.25f, 0.50f, 0.75f, 1.0f)
        val rOut = FloatArray(5)
        val gOut = FloatArray(5)
        val bOut = FloatArray(5)

        if (lut3dSize >= 2 && triplets.size >= lut3dSize * lut3dSize * lut3dSize) {
            val n = lut3dSize
            for (k in 0..4) {
                val idx = (knots[k] * (n - 1)).roundToInt().coerceIn(0, n - 1)
                // Diagonal neutral index in CUBE order: r + g*n + b*n*n
                val flatIdx = (idx + idx * n + idx * n * n).coerceIn(0, triplets.lastIndex)
                val rgb = triplets[flatIdx]
                rOut[k] = rgb[0].coerceIn(0f, 1f)
                gOut[k] = rgb[1].coerceIn(0f, 1f)
                bOut[k] = rgb[2].coerceIn(0f, 1f)
            }

            // Measure saturation boost by sampling saturated red/green/blue corners of the 3D cube
            val mid = n / 2
            val redCorner = triplets[(n - 1) + mid * n + mid * n * n]
            val greenCorner = triplets[mid + (n - 1) * n + mid * n * n]
            val blueCorner = triplets[mid + mid * n + (n - 1) * n * n]
            val avgChroma = (
                (max(redCorner[0], max(redCorner[1], redCorner[2])) - min(redCorner[0], min(redCorner[1], redCorner[2]))) +
                    (max(greenCorner[0], max(greenCorner[1], greenCorner[2])) - min(greenCorner[0], min(greenCorner[1], greenCorner[2]))) +
                    (max(blueCorner[0], max(blueCorner[1], blueCorner[2])) - min(blueCorner[0], min(blueCorner[1], blueCorner[2])))
                ) / 3f
            val satDelta = ((avgChroma - 0.5f) * 1.4f).coerceIn(-0.8f, 0.8f)

            return CustomCubeLutProfile(
                title = data.title,
                redCurve = ToneCurveValues(rOut[0], rOut[1], rOut[2], rOut[3], rOut[4]),
                greenCurve = ToneCurveValues(gOut[0], gOut[1], gOut[2], gOut[3], gOut[4]),
                blueCurve = ToneCurveValues(bOut[0], bOut[1], bOut[2], bOut[3], bOut[4]),
                matrixScaleR = (redCorner[0] / 0.95f).coerceIn(0.65f, 1.35f),
                matrixScaleG = (greenCorner[1] / 0.95f).coerceIn(0.65f, 1.35f),
                matrixScaleB = (blueCorner[2] / 0.95f).coerceIn(0.65f, 1.35f),
                saturationBoost = if (abs(satDelta) < 0.04f) 0f else satDelta,
                cubeFilePath = cubeFilePath,
                lut3dSize = n
            )
        } else {
            // 1D LUT fallback
            val count = if (lut1dSize >= 2) min(lut1dSize, triplets.size) else triplets.size
            for (k in 0..4) {
                val idx = (knots[k] * (count - 1)).roundToInt().coerceIn(0, count - 1)
                val rgb = triplets[idx]
                rOut[k] = rgb[0].coerceIn(0f, 1f)
                gOut[k] = rgb[1].coerceIn(0f, 1f)
                bOut[k] = rgb[2].coerceIn(0f, 1f)
            }
            return CustomCubeLutProfile(
                title = data.title,
                redCurve = ToneCurveValues(rOut[0], rOut[1], rOut[2], rOut[3], rOut[4]),
                greenCurve = ToneCurveValues(gOut[0], gOut[1], gOut[2], gOut[3], gOut[4]),
                blueCurve = ToneCurveValues(bOut[0], bOut[1], bOut[2], bOut[3], bOut[4]),
                matrixScaleR = 1f,
                matrixScaleG = 1f,
                matrixScaleB = 1f,
                saturationBoost = 0f,
                cubeFilePath = cubeFilePath,
                lut3dSize = 0
            )
        }
    }

    /**
     * Parses a .cube 3D or 1D LUT into a packed RGBA8888 2D slice atlas (cubeSize*cubeSize x cubeSize)
     * with full trilinear resampling so any 17^3 / 33^3 / 65^3 DaVinci/Adobe .cube file runs
     * identically and accurately in OpenGL ES 2.0/3.0 at 60fps.
     */
    fun parseCubeTo3dAtlasRgba(
        rawText: String,
        targetSize: Int = ATLAS_CUBE_SIZE
    ): CubeLut3dAtlas? {
        val data = parseRaw(rawText, "Custom LUT") ?: return null
        val tSize = targetSize.coerceIn(4, 33)
        val width = tSize * tSize
        val height = tSize
        val rgba = ByteArray(width * height * 4)
        val is3d = data.lut3dSize >= 2 && data.triplets.size >= data.lut3dSize * data.lut3dSize * data.lut3dSize
        val outRgb = FloatArray(3)

        val dSpanR = (data.domainMax[0] - data.domainMin[0]).let { if (abs(it) < 1e-4f) 1f else it }
        val dSpanG = (data.domainMax[1] - data.domainMin[1]).let { if (abs(it) < 1e-4f) 1f else it }
        val dSpanB = (data.domainMax[2] - data.domainMin[2]).let { if (abs(it) < 1e-4f) 1f else it }

        val denom = (tSize - 1).coerceAtLeast(1).toFloat()
        for (gIdx in 0 until tSize) {
            val gNorm = ((gIdx / denom) - data.domainMin[1]) / dSpanG
            for (bIdx in 0 until tSize) {
                val bNorm = ((bIdx / denom) - data.domainMin[2]) / dSpanB
                for (rIdx in 0 until tSize) {
                    val rNorm = ((rIdx / denom) - data.domainMin[0]) / dSpanR
                    if (is3d) {
                        sample3dTrilinear(
                            triplets = data.triplets,
                            n = data.lut3dSize,
                            r = rNorm.coerceIn(0f, 1f),
                            g = gNorm.coerceIn(0f, 1f),
                            b = bNorm.coerceIn(0f, 1f),
                            outRgb = outRgb
                        )
                    } else {
                        val count = if (data.lut1dSize >= 2) min(data.lut1dSize, data.triplets.size) else data.triplets.size
                        outRgb[0] = sample1dChannel(data.triplets, count, rNorm.coerceIn(0f, 1f), 0)
                        outRgb[1] = sample1dChannel(data.triplets, count, gNorm.coerceIn(0f, 1f), 1)
                        outRgb[2] = sample1dChannel(data.triplets, count, bNorm.coerceIn(0f, 1f), 2)
                    }
                    val px = bIdx * tSize + rIdx
                    val py = gIdx
                    val offset = (py * width + px) * 4
                    rgba[offset] = (outRgb[0].coerceIn(0f, 1f) * 255f).roundToInt().toByte()
                    rgba[offset + 1] = (outRgb[1].coerceIn(0f, 1f) * 255f).roundToInt().toByte()
                    rgba[offset + 2] = (outRgb[2].coerceIn(0f, 1f) * 255f).roundToInt().toByte()
                    rgba[offset + 3] = 0xFF.toByte()
                }
            }
        }
        return CubeLut3dAtlas(cubeSize = tSize, rgbaBytes = rgba)
    }

    private fun sample1dChannel(triplets: List<FloatArray>, count: Int, u: Float, ch: Int): Float {
        val pos = u * (count - 1)
        val i0 = floor(pos).toInt().coerceIn(0, count - 1)
        val i1 = (i0 + 1).coerceAtMost(count - 1)
        val f = pos - i0
        val v0 = triplets[i0][ch]
        val v1 = triplets[i1][ch]
        return v0 + (v1 - v0) * f
    }

    private fun sample3dTrilinear(
        triplets: List<FloatArray>,
        n: Int,
        r: Float,
        g: Float,
        b: Float,
        outRgb: FloatArray
    ) {
        val maxIdx = (n - 1).toFloat()
        val rf = r * maxIdx
        val gf = g * maxIdx
        val bf = b * maxIdx
        val r0 = floor(rf).toInt().coerceIn(0, n - 1)
        val g0 = floor(gf).toInt().coerceIn(0, n - 1)
        val b0 = floor(bf).toInt().coerceIn(0, n - 1)
        val r1 = (r0 + 1).coerceAtMost(n - 1)
        val g1 = (g0 + 1).coerceAtMost(n - 1)
        val b1 = (b0 + 1).coerceAtMost(n - 1)
        val dr = rf - r0
        val dg = gf - g0
        val db = bf - b0

        val n2 = n * n
        val c000 = triplets[r0 + g0 * n + b0 * n2]
        val c100 = triplets[r1 + g0 * n + b0 * n2]
        val c010 = triplets[r0 + g1 * n + b0 * n2]
        val c110 = triplets[r1 + g1 * n + b0 * n2]
        val c001 = triplets[r0 + g0 * n + b1 * n2]
        val c101 = triplets[r1 + g0 * n + b1 * n2]
        val c011 = triplets[r0 + g1 * n + b1 * n2]
        val c111 = triplets[r1 + g1 * n + b1 * n2]

        for (ch in 0..2) {
            val c00 = c000[ch] + (c100[ch] - c000[ch]) * dr
            val c10 = c010[ch] + (c110[ch] - c010[ch]) * dr
            val c01 = c001[ch] + (c101[ch] - c001[ch]) * dr
            val c11 = c011[ch] + (c111[ch] - c011[ch]) * dr
            val c0 = c00 + (c10 - c00) * dg
            val c1 = c01 + (c11 - c01) * dg
            outRgb[ch] = c0 + (c1 - c0) * db
        }
    }
}

/**
 * Thread-safe bounded cache of parsed 3D LUT RGBA atlases keyed by absolute file path,
 * avoiding repeated disk IO during preview rebuilds and exports.
 */
object CubeLut3dAtlasCache {
    private const val MAX_ENTRIES = 6
    private val cache = ConcurrentHashMap<String, CubeLut3dAtlas>()

    fun getOrLoad(filePath: String?): CubeLut3dAtlas? {
        if (filePath.isNullOrBlank()) return null
        cache[filePath]?.let { return it }
        val file = File(filePath)
        if (!file.exists() || !file.isFile) return null
        val loaded = runCatching {
            CubeLutParser.parseCubeTo3dAtlasRgba(file.readText(), CubeLutParser.ATLAS_CUBE_SIZE)
        }.getOrNull() ?: return null
        if (cache.size >= MAX_ENTRIES) {
            val firstKey = cache.keys.firstOrNull()
            if (firstKey != null) cache.remove(firstKey)
        }
        cache[filePath] = loaded
        return loaded
    }

    fun put(filePath: String, atlas: CubeLut3dAtlas) {
        if (cache.size >= MAX_ENTRIES) {
            val firstKey = cache.keys.firstOrNull()
            if (firstKey != null) cache.remove(firstKey)
        }
        cache[filePath] = atlas
    }
}
