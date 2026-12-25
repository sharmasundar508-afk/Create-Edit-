package com.example.model

enum class HslColorChannel(val id: String, val displayName: String, val swatchHex: Long) {
    RED("red", "Red", 0xFFEF4444),
    ORANGE("orange", "Orange", 0xFFF97316),
    YELLOW("yellow", "Yellow", 0xFFEAB308),
    GREEN("green", "Green", 0xFF22C55E),
    CYAN("cyan", "Cyan", 0xFF06B6D4),
    BLUE("blue", "Blue", 0xFF3B82F6),
    PURPLE("purple", "Purple", 0xFFA855F7),
    MAGENTA("magenta", "Magenta", 0xFFEC4899)
}

data class HslChannelAdjust(
    val hueShift: Float = 0f,       // -1f..1f (-30..+30 deg)
    val saturation: Float = 0f,     // -1f..1f
    val luminance: Float = 0f       // -1f..1f
) {
    val isNeutral: Boolean
        get() = kotlin.math.abs(hueShift) < 0.005f &&
            kotlin.math.abs(saturation) < 0.005f &&
            kotlin.math.abs(luminance) < 0.005f
}

enum class CurveChannel(val id: String, val label: String, val colorHex: Long) {
    MASTER("master", "Luma", 0xFFF8FAFC),
    RED("red", "Red", 0xFFEF4444),
    GREEN("green", "Green", 0xFF22C55E),
    BLUE("blue", "Blue", 0xFF3B82F6)
}

/**
 * 5-point editable tone curve at X = [0.0, 0.25, 0.5, 0.75, 1.0].
 * Default identity curve is [0f, 0.25f, 0.5f, 0.75f, 1f].
 */
data class ToneCurveValues(
    val y0: Float = 0.0f,
    val y1: Float = 0.25f,
    val y2: Float = 0.50f,
    val y3: Float = 0.75f,
    val y4: Float = 1.0f
) {
    fun asList(): List<Float> = listOf(y0, y1, y2, y3, y4)

    fun withPoint(index: Int, value: Float): ToneCurveValues {
        val v = value.coerceIn(0f, 1f)
        return when (index) {
            0 -> copy(y0 = v)
            1 -> copy(y1 = v)
            2 -> copy(y2 = v)
            3 -> copy(y3 = v)
            4 -> copy(y4 = v)
            else -> this
        }
    }

    val isIdentity: Boolean
        get() = kotlin.math.abs(y0 - 0f) < 0.008f &&
            kotlin.math.abs(y1 - 0.25f) < 0.008f &&
            kotlin.math.abs(y2 - 0.50f) < 0.008f &&
            kotlin.math.abs(y3 - 0.75f) < 0.008f &&
            kotlin.math.abs(y4 - 1.0f) < 0.008f

    /** Piecewise smooth cubic-like evaluation for x in [0, 1]. */
    fun evaluate(x: Float): Float {
        val cx = x.coerceIn(0f, 1f)
        val pts = floatArrayOf(y0, y1, y2, y3, y4)
        val scaled = cx * 4f
        val idx = scaled.toInt().coerceIn(0, 3)
        val t = (scaled - idx).coerceIn(0f, 1f)
        val p0 = pts[(idx - 1).coerceAtLeast(0)]
        val p1 = pts[idx]
        val p2 = pts[idx + 1]
        val p3 = pts[(idx + 2).coerceAtMost(4)]
        // Catmull-Rom spline for silky studio curves
        val t2 = t * t
        val t3 = t2 * t
        val out = 0.5f * (
            (2f * p1) +
                (-p0 + p2) * t +
                (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
                (-p0 + 3f * p1 - 3f * p2 + p3) * t3
            )
        return out.coerceIn(0f, 1f)
    }
}

data class ColorWheelOffset(
    val r: Float = 0f, // -1f..1f
    val g: Float = 0f,
    val b: Float = 0f,
    val luma: Float = 0f // -1f..1f
) {
    val isNeutral: Boolean
        get() = kotlin.math.abs(r) < 0.005f &&
            kotlin.math.abs(g) < 0.005f &&
            kotlin.math.abs(b) < 0.005f &&
            kotlin.math.abs(luma) < 0.005f
}

enum class ColorLutPreset(
    val id: String,
    val displayName: String,
    val shaderId: Int,
    val swatchA: Long,
    val swatchB: Long
) {
    NONE("none", "None", 0, 0xFF334155, 0xFF64748B),
    TEAL_ORANGE("teal_orange", "Cinematic Teal & Orange", 1, 0xFF0D9488, 0xFFF97316),
    MOODY_DARK("moody_dark", "Moody Dark", 2, 0xFF0F172A, 0xFF475569),
    WARM_VINTAGE("warm_vintage", "Warm Vintage", 3, 0xFF92400E, 0xFFFDE68A),
    CRISP_VLOG("crisp_vlog", "Crisp Vlog", 4, 0xFF0284C7, 0xFF38BDF8),
    BW_NOIR("bw_noir", "B&W Noir", 5, 0xFF090D16, 0xFFE2E8F0),
    ANIME_VIBRANT("anime_vibrant", "Anime Vibrant", 6, 0xFFEC4899, 0xFF22D3EE),
    GOLDEN_HOUR("golden_hour", "Golden Hour", 7, 0xFFD97706, 0xFFFACC15),
    KODAK_2383("kodak_2383", "Kodak 2383 Print", 9, 0xFF0F766E, 0xFFF59E0B),
    ARRI_REC709("arri_rec709", "ARRI Log-C Film", 10, 0xFF1E3A8A, 0xFFFDE68A),
    BLEACH_BYPASS("bleach_bypass", "Bleach Bypass", 11, 0xFF1F2937, 0xFF9CA3AF),
    CYBERPUNK_NEON("cyberpunk_neon", "Cyberpunk 2099", 12, 0xFF312E81, 0xFFEC4899),
    MATTE_CREAM("matte_cream", "A24 Matte Film", 13, 0xFF57534E, 0xFFFDE68A),
    CUSTOM_CUBE("custom_cube", "Custom .cube", 8, 0xFF00E5FF, 0xFF6366F1)
}

/**
 * Compact parsed representation of an uploaded .cube LUT (1D/3D) that fits cleanly inside GLSL uniforms
 * and Firestore project JSON without bloating payloads.
 */
data class CustomCubeLutProfile(
    val title: String = "",
    val redCurve: ToneCurveValues = ToneCurveValues(),
    val greenCurve: ToneCurveValues = ToneCurveValues(),
    val blueCurve: ToneCurveValues = ToneCurveValues(),
    val matrixScaleR: Float = 1f,
    val matrixScaleG: Float = 1f,
    val matrixScaleB: Float = 1f,
    val saturationBoost: Float = 0f,
    val cubeFilePath: String? = null,
    val lut3dSize: Int = 0
)

enum class ColorGradingTab(val label: String) {
    BASIC("Basic"),
    HSL("HSL Mixer"),
    CURVES("Curves"),
    WHEELS("Wheels"),
    LUTS("LUTs"),
    RETOUCH("Retouch")
}

data class ColorGradeKeyframe(
    val id: String = java.util.UUID.randomUUID().toString(),
    val timeMs: Long,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val exposure: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val saturation: Float = 0f,
    val vibrance: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val lutIntensity: Float = 0.85f
)

data class ColorGradingConfig(
    // Basic Light Controls (-1f..1f)
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val exposure: Float = 0f,
    val brilliance: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val whites: Float = 0f,
    val blacks: Float = 0f,
    // Basic Color Controls (-1f..1f)
    val saturation: Float = 0f,
    val vibrance: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val hue: Float = 0f,
    // Detail & Finish (0f..1f)
    val sharpen: Float = 0f,
    val clarity: Float = 0f,
    val fade: Float = 0f,
    val vignette: Float = 0f,
    val filmGrain: Float = 0f,
    // 8-Channel HSL Mixer
    val hslChannels: Map<HslColorChannel, HslChannelAdjust> = emptyMap(),
    // RGB & Luma Curves
    val masterCurve: ToneCurveValues = ToneCurveValues(),
    val redCurve: ToneCurveValues = ToneCurveValues(),
    val greenCurve: ToneCurveValues = ToneCurveValues(),
    val blueCurve: ToneCurveValues = ToneCurveValues(),
    // 3-Way Color Wheels (Lift = Shadows, Gamma = Midtones, Gain = Highlights)
    val liftWheel: ColorWheelOffset = ColorWheelOffset(),
    val gammaWheel: ColorWheelOffset = ColorWheelOffset(),
    val gainWheel: ColorWheelOffset = ColorWheelOffset(),
    // Cinematic LUTs + Custom .cube LUT
    val lutPreset: ColorLutPreset = ColorLutPreset.NONE,
    val lutIntensity: Float = 0.85f,
    val customCubeLut: CustomCubeLutProfile? = null,
    // Portrait Face Beauty & Studio Relight (0f..1f)
    val skinSmooth: Float = 0f,
    val skinBrighten: Float = 0f,
    val faceRelight: Float = 0f,
    val teethWhiten: Float = 0f,
    // Color Grade Keyframes (animated exposure/contrast/sat/temp/LUT over clip duration)
    val keyframes: List<ColorGradeKeyframe> = emptyList()
) {
    fun hslFor(channel: HslColorChannel): HslChannelAdjust = hslChannels[channel] ?: HslChannelAdjust()

    fun evaluateAtTime(timeMs: Long): ColorGradingConfig {
        if (keyframes.isEmpty()) return this
        val sorted = keyframes.sortedBy { it.timeMs }
        if (sorted.size == 1 || timeMs <= sorted.first().timeMs) {
            val k = sorted.first()
            return applyKeyframe(k)
        }
        if (timeMs >= sorted.last().timeMs) {
            val k = sorted.last()
            return applyKeyframe(k)
        }
        var prev = sorted.first()
        var next = sorted.last()
        for (i in 0 until sorted.lastIndex) {
            if (timeMs >= sorted[i].timeMs && timeMs <= sorted[i + 1].timeMs) {
                prev = sorted[i]
                next = sorted[i + 1]
                break
            }
        }
        val span = (next.timeMs - prev.timeMs).coerceAtLeast(1L).toFloat()
        val rawT = ((timeMs - prev.timeMs) / span).coerceIn(0f, 1f)
        val t = rawT * rawT * (3f - 2f * rawT)
        fun lerp(a: Float, b: Float) = a + (b - a) * t
        return copy(
            brightness = lerp(prev.brightness, next.brightness),
            contrast = lerp(prev.contrast, next.contrast),
            exposure = lerp(prev.exposure, next.exposure),
            highlights = lerp(prev.highlights, next.highlights),
            shadows = lerp(prev.shadows, next.shadows),
            saturation = lerp(prev.saturation, next.saturation),
            vibrance = lerp(prev.vibrance, next.vibrance),
            temperature = lerp(prev.temperature, next.temperature),
            tint = lerp(prev.tint, next.tint),
            lutIntensity = lerp(prev.lutIntensity, next.lutIntensity)
        )
    }

    private fun applyKeyframe(k: ColorGradeKeyframe): ColorGradingConfig = copy(
        brightness = k.brightness,
        contrast = k.contrast,
        exposure = k.exposure,
        highlights = k.highlights,
        shadows = k.shadows,
        saturation = k.saturation,
        vibrance = k.vibrance,
        temperature = k.temperature,
        tint = k.tint,
        lutIntensity = k.lutIntensity
    )

    val isActive: Boolean
        get() {
            val anyBasic = listOf(
                brightness, contrast, exposure, brilliance, highlights, shadows, whites, blacks,
                saturation, vibrance, temperature, tint, hue, sharpen, clarity, fade, vignette, filmGrain,
                skinSmooth, skinBrighten, faceRelight, teethWhiten
            ).any { kotlin.math.abs(it) > 0.005f }
            val anyHsl = hslChannels.values.any { !it.isNeutral }
            val anyCurve = !masterCurve.isIdentity || !redCurve.isIdentity || !greenCurve.isIdentity || !blueCurve.isIdentity
            val anyWheel = !liftWheel.isNeutral || !gammaWheel.isNeutral || !gainWheel.isNeutral
            val anyLut = lutPreset != ColorLutPreset.NONE && lutIntensity > 0.01f
            return anyBasic || anyHsl || anyCurve || anyWheel || anyLut || keyframes.isNotEmpty()
        }
}
