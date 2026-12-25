package com.example.model

import java.util.UUID
import kotlin.math.abs
import kotlin.math.pow

data class NormalizedPoint(
    val x: Float = 0.5f,
    val y: Float = 0.5f
)

/**
 * Interactive touch-draggable Cubic-Bezier Graph Curve (Node Video / Alight Motion / CapCut style).
 */
data class CustomBezierGraph(
    val p1x: Float = 0.25f,
    val p1y: Float = 0.10f,
    val p2x: Float = 0.25f,
    val p2y: Float = 1.00f,
    val presetName: String = "Smooth Ease"
) {
    fun evaluate(progress: Float): Float {
        val x = progress.coerceIn(0f, 1f)
        if (x <= 0f) return 0f
        if (x >= 1f) return 1f
        // Newton-Raphson / binary search solve for t given x
        var lo = 0f
        var hi = 1f
        var t = x
        repeat(12) {
            val bx = sampleBezier(t, p1x, p2x)
            if (bx < x) lo = t else hi = t
            t = (lo + hi) * 0.5f
        }
        return sampleBezier(t, p1y, p2y)
    }

    private fun sampleBezier(t: Float, c1: Float, c2: Float): Float {
        val u = 1f - t
        return 3f * u * u * t * c1 + 3f * u * t * t * c2 + t * t * t
    }

    companion object {
        val PRESETS: List<CustomBezierGraph> = listOf(
            CustomBezierGraph(0.25f, 0.10f, 0.25f, 1.00f, "Smooth Ease"),
            CustomBezierGraph(0.05f, 0.90f, 0.15f, 1.00f, "Whip Out"),
            CustomBezierGraph(0.85f, 0.00f, 0.95f, 0.15f, "Snap In"),
            CustomBezierGraph(0.34f, 1.38f, 0.64f, 1.00f, "Overshoot"),
            CustomBezierGraph(0.68f, -0.35f, 0.27f, 1.35f, "Elastic Bounce"),
            CustomBezierGraph(0.12f, 0.00f, 0.12f, 1.00f, "Bullet Ramp"),
            CustomBezierGraph(0.50f, 0.50f, 0.50f, 0.50f, "Linear")
        )
    }
}

enum class ParticleVfxType(val id: String, val label: String, val shaderId: Int) {
    NONE("none", "None", 0),
    RAIN("rain", "Cinema Rain", 1),
    SNOW("snow", "Soft Snow", 2),
    FIRE_SPARKS("sparks", "Fire Sparks", 3),
    GOLD_CONFETTI("confetti", "Gold Confetti", 4),
    CINEMA_SMOKE("smoke", "Atmospheric Fog", 5),
    NEON_BOKEH("bokeh", "Neon Bokeh", 6)
}

enum class WarpVfxType(val id: String, val label: String, val shaderId: Int) {
    NONE("none", "None", 0),
    LIQUID_MORPH("liquid", "Liquid Morph", 1),
    SHATTER_GLASS("shatter", "Glass Shatter", 2),
    MESH_WAVE("mesh", "Mesh Warp", 3),
    SWIRL_PORTAL("swirl", "Swirl Portal", 4)
}

data class ParticleAndNodeVfxConfig(
    val particleType: ParticleVfxType = ParticleVfxType.NONE,
    val particleIntensity: Float = 0.65f,
    val particleSpeed: Float = 1.0f,
    val warpType: WarpVfxType = WarpVfxType.NONE,
    val warpStrength: Float = 0.45f,
    val penMaskPoints: List<NormalizedPoint> = emptyList(),
    val penMaskFeather: Float = 0.04f,
    val penMaskInvert: Boolean = false
) {
    val isActive: Boolean
        get() = particleType != ParticleVfxType.NONE ||
            warpType != WarpVfxType.NONE ||
            penMaskPoints.size >= 3
}

data class FaceBeautyProConfig(
    val skinSmooth: Float = 0f,
    val faceSlim: Float = 0f,
    val eyeBrighten: Float = 0f,
    val teethWhiten: Float = 0f,
    val lipTint: Float = 0f,
    val bodyElongate: Float = 0f
) {
    val isActive: Boolean
        get() = skinSmooth > 0.01f || faceSlim > 0.01f || eyeBrighten > 0.01f ||
            teethWhiten > 0.01f || lipTint > 0.01f || bodyElongate > 0.01f
}

enum class CollageLayoutMode(val id: String, val label: String, val shaderId: Int) {
    SINGLE("single", "Single", 0),
    SPLIT_VERTICAL_2("split_v2", "2-Split Side", 1),
    SPLIT_HORIZONTAL_2("split_h2", "2-Split Stack", 2),
    GRID_3_VERTICAL("grid_3", "3-Panel Grid", 3),
    QUAD_2X2("quad_2x2", "2x2 Quad", 4),
    DIAGONAL_SPLIT("diag_2", "Diagonal Cut", 5)
}

data class CollageLayoutConfig(
    val mode: CollageLayoutMode = CollageLayoutMode.SINGLE,
    val borderWidth: Float = 0.014f,
    val borderColorHex: Long = 0xFFFFFFFFL
) {
    val isActive: Boolean get() = mode != CollageLayoutMode.SINGLE
}

enum class AudioVisualizerStyle(val id: String, val label: String, val shaderId: Int) {
    NONE("none", "Off", 0),
    SPECTRUM_BARS("bars", "Spectrum Bars", 1),
    MIRROR_WAVE("mirror", "Mirror Wave", 2),
    NEON_RING("ring", "Neon Ring", 3),
    PULSE_LINE("line", "Pulse Line", 4)
}

data class AudioVisualizerConfig(
    val style: AudioVisualizerStyle = AudioVisualizerStyle.NONE,
    val colorHex: Long = 0xFF00E5FFL,
    val accentColorHex: Long = 0xFFA855F7L,
    val sensitivity: Float = 0.75f,
    val verticalPosition: Float = 0.84f
) {
    val isActive: Boolean get() = style != AudioVisualizerStyle.NONE
}

enum class WatermarkCorner(val id: String, val label: String) {
    TOP_LEFT("TOP_LEFT", "Top Left"),
    TOP_RIGHT("TOP_RIGHT", "Top Right"),
    BOTTOM_LEFT("BOTTOM_LEFT", "Bottom Left"),
    BOTTOM_RIGHT("BOTTOM_RIGHT", "Bottom Right")
}

data class BrandWatermarkConfig(
    val enabled: Boolean = false,
    val brandName: String = "Create Edit Studio",
    val handleText: String = "",
    val logoUriString: String? = null,
    val logoScale: Float = 1.0f,
    val primaryColorHex: Long = 0xFF00E5FFL,
    val accentColorHex: Long = 0xFFA855F7L,
    val corner: WatermarkCorner = WatermarkCorner.BOTTOM_RIGHT,
    val opacity: Float = 0.85f,
    val scale: Float = 1.0f
)

data class AudioEqTenBandConfig(
    val enabled: Boolean = false,
    val presetName: String = "Flat",
    val bandsDb: List<Float> = List(10) { 0f },
    val lCutOffsetMs: Long = 0L // Negative = J-Cut (audio leads), Positive = L-Cut (audio lags)
) {
    val isActive: Boolean
        get() = (enabled && bandsDb.any { abs(it) > 0.25f }) || lCutOffsetMs != 0L

    companion object {
        val FREQUENCIES = listOf("31", "62", "125", "250", "500", "1K", "2K", "4K", "8K", "16K")
        val PRESETS: Map<String, List<Float>> = mapOf(
            "Flat" to listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
            "Vocal Crisp" to listOf(-3f, -2f, -1f, 0f, 1.5f, 3f, 4f, 3.5f, 2f, 1f),
            "Deep Bass" to listOf(6f, 5.5f, 4f, 2f, 0f, -1f, 0f, 1f, 1.5f, 1f),
            "Podcast Pro" to listOf(-5f, -3f, 1f, 2.5f, 1.5f, 1f, 2.5f, 3.5f, 2f, 0.5f),
            "Broadcast Warm" to listOf(-2f, 1.5f, 3f, 2f, 0.5f, 0f, 1.5f, 3f, 2.5f, 1f),
            "Treble Boost" to listOf(-1f, -1f, 0f, 0f, 0.5f, 1.5f, 3f, 4.5f, 5.5f, 6f),
            "Cinema Trailer" to listOf(5f, 4f, 2f, 0f, -1f, 1f, 2.5f, 3f, 4f, 3.5f)
        )
    }
}

enum class BeatReactiveMode(val id: String, val label: String, val shaderId: Int, val tagline: String) {
    NONE("none", "Off", 0, "Manual mode"),
    ZOOM_PUNCH("zoom_punch", "Beat Zoom", 1, "Camera punches in on every bass drop"),
    RGB_SHOCKWAVE("rgb_shockwave", "Bass Shockwave", 2, "Radial warp + RGB split on beats"),
    NEON_FLASH("neon_flash", "Neon Edge Pulse", 3, "Glowing edges flash on transients"),
    SEISMIC_KICK("seismic_kick", "Seismic Kick", 4, "Tilt kick + strobe flash on snares"),
    GLITCH_PULSE("glitch_pulse", "Beat Glitch", 5, "Scanline tear triggered on beats"),
    ATTITUDE_COMBO("attitude_combo", "Attitude 4D", 6, "Zoom + Shockwave + Neon + Shake combo")
}

data class BeatReactiveVfxConfig(
    val mode: BeatReactiveMode = BeatReactiveMode.NONE,
    val sensitivity: Float = 0.80f,
    val threshold: Float = 0.48f,
    val accentColorHex: Long = 0xFF00E5FFL,
    val beatFlashAmount: Float = 0.35f
) {
    val isActive: Boolean get() = mode != BeatReactiveMode.NONE
}

data class ProUltraClipEffects(
    val particleVfx: ParticleAndNodeVfxConfig = ParticleAndNodeVfxConfig(),
    val faceBeauty: FaceBeautyProConfig = FaceBeautyProConfig(),
    val collageLayout: CollageLayoutConfig = CollageLayoutConfig(),
    val audioVisualizer: AudioVisualizerConfig = AudioVisualizerConfig(),
    val customGraph: CustomBezierGraph = CustomBezierGraph(),
    val audioEqTenBand: AudioEqTenBandConfig = AudioEqTenBandConfig(),
    val beatReactive: BeatReactiveVfxConfig = BeatReactiveVfxConfig()
) {
    val hasVisualGpuEffect: Boolean
        get() = particleVfx.isActive || faceBeauty.isActive || collageLayout.isActive ||
            audioVisualizer.isActive || beatReactive.isActive
}

enum class VectorShapeKind(val id: String, val label: String) {
    CIRCLE("circle", "Circle"),
    RECTANGLE("rectangle", "Box"),
    ARROW("arrow", "Arrow"),
    STAR("star", "Star"),
    HEART("heart", "Heart"),
    UNDERLINE("underline", "Underline")
}

data class VectorTrimShapeItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val kind: VectorShapeKind = VectorShapeKind.CIRCLE,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val size: Float = 0.24f,
    val colorHex: Long = 0xFF00E5FFL,
    val strokeWidthDp: Float = 6f,
    val trimStart: Float = 0.0f,
    val trimEnd: Float = 1.0f,
    val animateDrawOn: Boolean = true,
    val startTimeMs: Long = 0L,
    val durationMs: Long = 6_000L,
    val drawDurationMs: Long = 950L,
    val rotationDegrees: Float = 0f
)

enum class CameraOrbitPath(val id: String, val label: String) {
    NONE("none", "Manual"),
    CIRCLE_ORBIT("circle_orbit", "360° Orbit"),
    HELIX_DOLLY("helix_dolly", "Helical Dolly"),
    FIGURE_EIGHT("figure_eight", "Figure-8 Swoop"),
    VERTIGO_DOLLY("vertigo_dolly", "Vertigo Dolly"),
    PENDULUM_ARC("pendulum_arc", "Cinema Arc")
}

data class Camera3DKeyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val panZ: Float = 0f,
    val tiltXDeg: Float = 0f,
    val orbitYDeg: Float = 0f,
    val rollZDeg: Float = 0f,
    val focalLengthMm: Float = 35f,
    val focalDistanceZ: Float = 0f,
    val apertureBlur: Float = 0f
)

data class Camera3DConfig(
    val enabled: Boolean = false,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val panZ: Float = 0f,
    val tiltXDeg: Float = 0f,
    val orbitYDeg: Float = 0f,
    val rollZDeg: Float = 0f,
    val focalDistanceZ: Float = 0f,
    val apertureBlur: Float = 0f,
    val focalLengthMm: Float = 35f,
    val orbitPath: CameraOrbitPath = CameraOrbitPath.NONE,
    val orbitSpeed: Float = 0.45f,
    val orbitRadius: Float = 0.40f,
    val keyframes: List<Camera3DKeyframe> = emptyList()
)

/**
 * Pure-Kotlin silence segment result for Video Text-Based Editing & Auto Silence Jump-Cut.
 */
data class DetectedSpeechSegment(
    val startMs: Long,
    val endMs: Long,
    val isSilence: Boolean,
    val averageEnergy: Float,
    val keep: Boolean = !isSilence
)

object VideoSilenceJumpCutAnalyzer {
    /**
     * Analyzes normalized waveform peaks (0f..1f) over a clip duration and splits into
     * speech vs silent pause segments for automatic jump-cutting.
     */
    fun detectSegments(
        peaks: List<Float>,
        durationMs: Long,
        silenceThreshold: Float = 0.08f,
        minSilenceMs: Long = 450L
    ): List<DetectedSpeechSegment> {
        if (peaks.isEmpty() || durationMs <= 0L) return emptyList()
        val bucketMs = (durationMs.toDouble() / peaks.size.toDouble()).coerceAtLeast(10.0)
        val raw = mutableListOf<DetectedSpeechSegment>()

        var runStartIdx = 0
        var runIsSilent = peaks.first() < silenceThreshold
        var energySum = 0f
        var energyCount = 0

        for (i in peaks.indices) {
            val silent = peaks[i] < silenceThreshold
            if (silent != runIsSilent) {
                val startMs = (runStartIdx * bucketMs).toLong().coerceIn(0L, durationMs)
                val endMs = (i * bucketMs).toLong().coerceIn(startMs, durationMs)
                val avg = if (energyCount > 0) energySum / energyCount else 0f
                val effectiveSilent = runIsSilent && (endMs - startMs) >= minSilenceMs
                raw.add(DetectedSpeechSegment(startMs, endMs, effectiveSilent, avg, keep = !effectiveSilent))
                runStartIdx = i
                runIsSilent = silent
                energySum = 0f
                energyCount = 0
            }
            energySum += peaks[i]
            energyCount++
        }
        val finalStart = (runStartIdx * bucketMs).toLong().coerceIn(0L, durationMs)
        val finalAvg = if (energyCount > 0) energySum / energyCount else 0f
        val finalSilent = runIsSilent && (durationMs - finalStart) >= minSilenceMs
        raw.add(DetectedSpeechSegment(finalStart, durationMs, finalSilent, finalAvg, keep = !finalSilent))

        // Merge consecutive segments with the same silence classification
        val merged = mutableListOf<DetectedSpeechSegment>()
        for (seg in raw) {
            val prev = merged.lastOrNull()
            if (prev != null && prev.isSilence == seg.isSilence) {
                merged[merged.lastIndex] = prev.copy(
                    endMs = seg.endMs,
                    averageEnergy = (prev.averageEnergy + seg.averageEnergy) * 0.5f
                )
            } else if (seg.endMs - seg.startMs >= 80L) {
                merged.add(seg)
            }
        }
        return merged
    }
}

/**
 * Pure-Kotlin ISO/IEC 18004 Version 2 (25x25, ECC Level L) Byte-Mode QR Code generator
 * with GF(256) Reed-Solomon error correction for VN-style Preset / LUT QR sharing.
 * Scannable by ML Kit Barcode Scanner, Google Lens, and standard mobile camera apps.
 */
object QrPresetMatrixGenerator {
    const val SIZE = 25
    private const val DATA_CODEWORDS = 34
    private const val ECC_CODEWORDS = 10

    // GF(256) exp/log tables with primitive polynomial 0x11d
    private val gfExp = IntArray(512).apply {
        var x = 1
        for (i in 0 until 255) {
            this[i] = x
            this[i + 255] = x
            x = x shl 1
            if (x >= 256) x = x xor 0x11d
        }
    }
    private val gfLog = IntArray(256).apply {
        for (i in 0 until 255) {
            this[gfExp[i]] = i
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private val eccGeneratorPoly: IntArray by lazy {
        var poly = intArrayOf(1)
        for (i in 0 until ECC_CODEWORDS) {
            val next = IntArray(poly.size + 1)
            val root = gfExp[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        poly
    }

    fun generateMatrix(payload: String): Array<BooleanArray> {
        val rawBytes = payload.toByteArray(Charsets.UTF_8)
        // Version 2-L Byte mode fits up to 32 UTF-8 bytes cleanly (34 data codewords - 2 overhead bytes)
        val clipped = if (rawBytes.size > 32) rawBytes.copyOf(32) else rawBytes

        val bits = ArrayList<Int>(DATA_CODEWORDS * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in (count - 1) downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }
        // Byte mode indicator (0100), 8-bit character count, data bytes, 4-bit terminator
        appendBits(0b0100, 4)
        appendBits(clipped.size, 8)
        for (b in clipped) appendBits(b.toInt() and 0xFF, 8)
        val maxDataBits = DATA_CODEWORDS * 8
        val termBits = minOf(4, maxDataBits - bits.size)
        repeat(termBits) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val dataCodewords = IntArray(DATA_CODEWORDS)
        var idx = 0
        var bitPtr = 0
        while (bitPtr < bits.size && idx < DATA_CODEWORDS) {
            var v = 0
            for (k in 0 until 8) {
                v = (v shl 1) or bits[bitPtr++]
            }
            dataCodewords[idx++] = v
        }
        var padAlt = true
        while (idx < DATA_CODEWORDS) {
            dataCodewords[idx++] = if (padAlt) 0xEC else 0x11
            padAlt = !padAlt
        }

        // Compute 10 Reed-Solomon ECC codewords
        val ecc = computeEcc(dataCodewords)
        val fullBits = ArrayList<Int>((DATA_CODEWORDS + ECC_CODEWORDS) * 8 + 7)
        for (cw in dataCodewords) {
            for (b in 7 downTo 0) fullBits.add((cw ushr b) and 1)
        }
        for (cw in ecc) {
            for (b in 7 downTo 0) fullBits.add((cw ushr b) and 1)
        }
        repeat(7) { fullBits.add(0) } // V2 remainder bits

        val isFunction = Array(SIZE) { BooleanArray(SIZE) }
        val base = Array(SIZE) { BooleanArray(SIZE) }
        drawFinder(base, isFunction, 0, 0)
        drawFinder(base, isFunction, SIZE - 7, 0)
        drawFinder(base, isFunction, 0, SIZE - 7)
        drawAlignment(base, isFunction, 18, 18)

        // Timing patterns
        for (i in 8 until SIZE - 8) {
            val dark = (i % 2 == 0)
            base[6][i] = dark; isFunction[6][i] = true
            base[i][6] = dark; isFunction[i][6] = true
        }
        // Dark module & reserve format info slots
        base[17][8] = true; isFunction[17][8] = true
        reserveFormatAreas(isFunction)

        // Place codewords in ISO zig-zag order
        var bitIdx = 0
        var right = SIZE - 1
        while (right >= 1) {
            if (right == 6) right--
            for (vert in 0 until SIZE) {
                for (j in 0..1) {
                    val x = right - j
                    val upward = ((right + 1) and 2) == 0
                    val y = if (upward) SIZE - 1 - vert else vert
                    if (!isFunction[y][x] && bitIdx < fullBits.size) {
                        base[y][x] = fullBits[bitIdx++] == 1
                    }
                }
            }
            right -= 2
        }

        // Pick best mask among masks 0..7
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestGrid = base
        for (mask in 0 until 8) {
            val candidate = Array(SIZE) { y ->
                BooleanArray(SIZE) { x ->
                    if (isFunction[y][x]) base[y][x] else (base[y][x] xor maskCondition(mask, x, y))
                }
            }
            writeFormatBits(candidate, mask)
            val p = computePenalty(candidate)
            if (p < bestPenalty) {
                bestPenalty = p
                bestMask = mask
                bestGrid = candidate
            }
        }
        writeFormatBits(bestGrid, bestMask)
        return bestGrid
    }

    private fun computeEcc(data: IntArray): IntArray {
        val res = IntArray(ECC_CODEWORDS)
        val gen = eccGeneratorPoly
        for (byteVal in data) {
            val factor = byteVal xor res[0]
            System.arraycopy(res, 1, res, 0, ECC_CODEWORDS - 1)
            res[ECC_CODEWORDS - 1] = 0
            for (j in 0 until ECC_CODEWORDS) {
                res[j] = res[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return res
    }

    private fun drawFinder(grid: Array<BooleanArray>, fn: Array<BooleanArray>, ox: Int, oy: Int) {
        for (dy in -1..7) {
            for (dx in -1..7) {
                val x = ox + dx
                val y = oy + dy
                if (x in 0 until SIZE && y in 0 until SIZE) {
                    val border = (dx == 0 || dx == 6) && dy in 0..6 || (dy == 0 || dy == 6) && dx in 0..6
                    val center = dx in 2..4 && dy in 2..4
                    grid[y][x] = border || center
                    fn[y][x] = true
                }
            }
        }
    }

    private fun drawAlignment(grid: Array<BooleanArray>, fn: Array<BooleanArray>, cx: Int, cy: Int) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dist = maxOf(abs(dx), abs(dy))
                grid[cy + dy][cx + dx] = (dist == 2 || dist == 0)
                fn[cy + dy][cx + dx] = true
            }
        }
    }

    private fun reserveFormatAreas(fn: Array<BooleanArray>) {
        for (i in 0..8) {
            if (i != 6) {
                fn[8][i] = true
                fn[i][8] = true
            }
        }
        for (i in (SIZE - 8) until SIZE) fn[8][i] = true
        for (i in (SIZE - 7) until SIZE) fn[i][8] = true
    }

    private fun maskCondition(mask: Int, x: Int, y: Int): Boolean = when (mask) {
        0 -> (x + y) % 2 == 0
        1 -> y % 2 == 0
        2 -> x % 3 == 0
        3 -> (x + y) % 3 == 0
        4 -> (y / 2 + x / 3) % 2 == 0
        5 -> (x * y) % 2 + (x * y) % 3 == 0
        6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
        else -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
    }

    private fun writeFormatBits(grid: Array<BooleanArray>, mask: Int) {
        // ECC Level L = 0b01
        val data = (0b01 shl 3) or mask
        var rem = data
        repeat(10) { rem = (rem shl 1) xor (((rem ushr 9) and 1) * 0x537) }
        val bits = ((data shl 10) or rem) xor 0x5412

        // First copy (around top-left finder: grid[y][x])
        for (i in 0..5) grid[i][8] = ((bits ushr i) and 1) != 0
        grid[7][8] = ((bits ushr 6) and 1) != 0
        grid[8][8] = ((bits ushr 7) and 1) != 0
        grid[8][7] = ((bits ushr 8) and 1) != 0
        for (i in 9..14) grid[8][14 - i] = ((bits ushr i) and 1) != 0

        // Second copy (top-right and bottom-left: grid[y][x])
        for (i in 0..7) grid[8][SIZE - 1 - i] = ((bits ushr i) and 1) != 0
        for (i in 8..14) grid[SIZE - 15 + i][8] = ((bits ushr i) and 1) != 0
        grid[17][8] = true
    }

    private fun computePenalty(grid: Array<BooleanArray>): Int {
        var penalty = 0
        for (y in 0 until SIZE) {
            var run = 1
            for (x in 1 until SIZE) {
                if (grid[y][x] == grid[y][x - 1]) run++ else {
                    if (run >= 5) penalty += 3 + (run - 5)
                    run = 1
                }
            }
            if (run >= 5) penalty += 3 + (run - 5)
        }
        for (x in 0 until SIZE) {
            var run = 1
            for (y in 1 until SIZE) {
                if (grid[y][x] == grid[y - 1][x]) run++ else {
                    if (run >= 5) penalty += 3 + (run - 5)
                    run = 1
                }
            }
            if (run >= 5) penalty += 3 + (run - 5)
        }
        for (y in 0 until SIZE - 1) {
            for (x in 0 until SIZE - 1) {
                val c = grid[y][x]
                if (grid[y][x + 1] == c && grid[y + 1][x] == c && grid[y + 1][x + 1] == c) {
                    penalty += 3
                }
            }
        }
        return penalty
    }
}
