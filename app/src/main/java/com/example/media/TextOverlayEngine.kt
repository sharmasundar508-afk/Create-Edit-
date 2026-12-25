package com.example.media

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.OverlayBlendMode
import com.example.model.SocialSafeZonePlatform
import com.example.model.TextAlignOption
import com.example.model.TextAnimationPreset
import com.example.model.TextCaseOption
import com.example.model.TextLoopAnimation
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

data class EvaluatedTextOverlayState(
    val isVisible: Boolean,
    val alpha: Float = 1.0f,
    val offsetXNorm: Float = 0.0f,
    val offsetYNorm: Float = 0.0f,
    val scale: Float = 1.0f,
    val rotationDeltaDeg: Float = 0.0f,
    val blurRadiusPx: Float = 0.0f,
    val glitchShiftNorm: Float = 0.0f,
    val visibleCharCount: Int = Int.MAX_VALUE
)

/**
 * Pure JVM-testable animation evaluator, casing formatter, magnetic center-snap helper,
 * and viral template factory for the Video Text & Typography Studio.
 */
object TextOverlayEngine {

    fun formatTextCase(raw: String, textCase: TextCaseOption): String {
        return when (textCase) {
            TextCaseOption.NORMAL -> raw
            TextCaseOption.UPPERCASE -> raw.uppercase(Locale.getDefault())
            TextCaseOption.LOWERCASE -> raw.lowercase(Locale.getDefault())
            TextCaseOption.TITLE_CASE -> raw.split(" ").joinToString(" ") { word ->
                if (word.isEmpty()) word
                else word.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
                }
            }
        }
    }

    /**
     * Magnetic snap-to-center alignment helper for direct on-canvas dragging.
     * Returns snapped (x, y, snappedHorizontalCenter, snappedVerticalCenter).
     */
    fun applyMagneticSnap(
        x: Float,
        y: Float,
        threshold: Float = 0.045f
    ): MagneticSnapResult {
        val snapX = abs(x) <= threshold
        val snapY = abs(y) <= threshold
        return MagneticSnapResult(
            x = if (snapX) 0f else x.coerceIn(-0.95f, 0.95f),
            y = if (snapY) 0f else y.coerceIn(-0.95f, 0.95f),
            snappedVerticalAxis = snapX,
            snappedHorizontalAxis = snapY
        )
    }

    /**
     * Precision Reels / Shorts Safe-Zone + Rule-of-Thirds + Center magnetic snap evaluator
     * used across Text, Sticker, and PiP overlay layers on the preview canvas.
     */
    fun applyPrecisionSnap(
        x: Float,
        y: Float,
        safeZone: SocialSafeZonePlatform = SocialSafeZonePlatform.NONE,
        threshold: Float = 0.045f,
        minX: Float = -0.92f,
        maxX: Float = 0.92f,
        minY: Float = -0.92f,
        maxY: Float = 0.92f
    ): PrecisionSnapResult {
        val clampedX = x.coerceIn(minX, maxX)
        val clampedY = y.coerceIn(minY, maxY)
        val bounds = safeZoneNdcBounds(safeZone)

        // X axis snap priority: Center (0f) -> Safe margins -> Rule of Thirds (+/-0.333f)
        var outX = clampedX
        var snappedCenterX = false
        var snappedSafeLeft = false
        var snappedSafeRight = false
        var snappedThirdX: Float? = null

        when {
            abs(clampedX) <= threshold -> {
                outX = 0f
                snappedCenterX = true
            }
            bounds != null && abs(clampedX - bounds.leftNdc) <= threshold -> {
                outX = bounds.leftNdc
                snappedSafeLeft = true
            }
            bounds != null && abs(clampedX - bounds.rightNdc) <= threshold -> {
                outX = bounds.rightNdc
                snappedSafeRight = true
            }
            abs(clampedX - (-0.333f)) <= threshold * 0.8f -> {
                outX = -0.333f
                snappedThirdX = -0.333f
            }
            abs(clampedX - 0.333f) <= threshold * 0.8f -> {
                outX = 0.333f
                snappedThirdX = 0.333f
            }
        }

        // Y axis snap priority: Center (0f) -> Safe margins -> Rule of Thirds (+/-0.333f)
        var outY = clampedY
        var snappedCenterY = false
        var snappedSafeTop = false
        var snappedSafeBottom = false
        var snappedThirdY: Float? = null

        when {
            abs(clampedY) <= threshold -> {
                outY = 0f
                snappedCenterY = true
            }
            bounds != null && abs(clampedY - bounds.topNdc) <= threshold -> {
                outY = bounds.topNdc
                snappedSafeTop = true
            }
            bounds != null && abs(clampedY - bounds.bottomNdc) <= threshold -> {
                outY = bounds.bottomNdc
                snappedSafeBottom = true
            }
            abs(clampedY - (-0.333f)) <= threshold * 0.8f -> {
                outY = -0.333f
                snappedThirdY = -0.333f
            }
            abs(clampedY - 0.333f) <= threshold * 0.8f -> {
                outY = 0.333f
                snappedThirdY = 0.333f
            }
        }

        val isOutside = bounds != null && (
            outX < bounds.leftNdc - 0.01f ||
                outX > bounds.rightNdc + 0.01f ||
                outY > bounds.topNdc + 0.01f ||
                outY < bounds.bottomNdc - 0.01f
            )

        return PrecisionSnapResult(
            x = outX.coerceIn(minX, maxX),
            y = outY.coerceIn(minY, maxY),
            snappedCenterX = snappedCenterX,
            snappedCenterY = snappedCenterY,
            snappedSafeTop = snappedSafeTop,
            snappedSafeBottom = snappedSafeBottom,
            snappedSafeLeft = snappedSafeLeft,
            snappedSafeRight = snappedSafeRight,
            snappedThirdX = snappedThirdX,
            snappedThirdY = snappedThirdY,
            isOutsideSafeZone = isOutside
        )
    }

    fun safeZoneNdcBounds(safeZone: SocialSafeZonePlatform): SafeZoneNdcBounds? = when (safeZone) {
        SocialSafeZonePlatform.NONE -> null
        SocialSafeZonePlatform.REELS_TIKTOK -> SafeZoneNdcBounds(
            leftNdc = -0.90f,
            rightNdc = 0.58f,
            topNdc = 0.72f,
            bottomNdc = -0.54f
        )
        SocialSafeZonePlatform.YOUTUBE_SHORTS -> SafeZoneNdcBounds(
            leftNdc = -0.92f,
            rightNdc = 0.62f,
            topNdc = 0.76f,
            bottomNdc = -0.62f
        )
        SocialSafeZonePlatform.YOUTUBE_16_9 -> SafeZoneNdcBounds(
            leftNdc = -0.86f,
            rightNdc = 0.86f,
            topNdc = 0.84f,
            bottomNdc = -0.72f
        )
    }

    /**
     * Maps [localMs] within [durationMs] to the active 0-based word index in [text]
     * for CapCut/Hormozi style word-by-word pop captions. Returns -1 if there are no words.
     */
    fun activeWordIndex(text: String, localMs: Long, durationMs: Long): Int {
        val wordCount = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        if (wordCount <= 0) return -1
        if (wordCount == 1) return 0
        val safeDur = durationMs.coerceAtLeast(300L).toFloat()
        val frac = (localMs.toFloat() / safeDur).coerceIn(0f, 0.9999f)
        return (frac * wordCount).toInt().coerceIn(0, wordCount - 1)
    }

    /**
     * Returns an IntArray matching [text].length where each non-whitespace char holds its
     * 0-based word index, and whitespace chars hold -1.
     */
    fun charToWordIndices(text: String): IntArray {
        val out = IntArray(text.length) { -1 }
        var wordIdx = -1
        var inWord = false
        for (i in text.indices) {
            if (text[i].isWhitespace()) {
                inWord = false
            } else {
                if (!inWord) {
                    wordIdx++
                    inWord = true
                }
                out[i] = wordIdx
            }
        }
        return out
    }

    fun evaluateAt(
        overlay: TextOverlayItem,
        timelineTimeMs: Long
    ): EvaluatedTextOverlayState {
        if (overlay.isHidden) {
            return EvaluatedTextOverlayState(isVisible = false, alpha = 0f, visibleCharCount = 0)
        }
        val text = formatTextCase(overlay.text, overlay.textCase)
        if (text.isBlank()) {
            return EvaluatedTextOverlayState(isVisible = false, alpha = 0f, visibleCharCount = 0)
        }

        val start = overlay.startTimeMs.coerceAtLeast(0L)
        val duration = overlay.durationMs.coerceAtLeast(400L)
        val end = start + duration
        if (timelineTimeMs < start || timelineTimeMs > end) {
            return EvaluatedTextOverlayState(isVisible = false, alpha = 0f, visibleCharCount = 0)
        }

        val localMs = timelineTimeMs - start
        val maxAnimDur = (duration / 2L).coerceAtLeast(150L)
        val animDur = overlay.animationDurationMs.coerceIn(150L, maxAnimDur)

        var alpha = overlay.opacity.coerceIn(0f, 1f)
        var offsetX = 0.0f
        var offsetY = 0.0f
        var scale = overlay.scale.coerceIn(0.25f, 3.0f)
        var rotDelta = 0.0f
        var blurRadius = 0.0f
        var glitchShift = 0.0f
        var visibleChars = text.length

        // Entry phase: [0 .. animDur]
        if (overlay.entryAnimation != TextAnimationPreset.NONE && localMs < animDur) {
            val raw = (localMs.toFloat() / animDur.toFloat()).coerceIn(0f, 1f)
            val eased = easeOutCubic(raw)
            when (overlay.entryAnimation) {
                TextAnimationPreset.NONE -> Unit
                TextAnimationPreset.FADE -> alpha *= eased
                TextAnimationPreset.SLIDE_UP -> {
                    alpha *= eased
                    offsetY -= (1f - eased) * 0.24f
                }
                TextAnimationPreset.SLIDE_DOWN -> {
                    alpha *= eased
                    offsetY += (1f - eased) * 0.24f
                }
                TextAnimationPreset.SLIDE_LEFT -> {
                    alpha *= eased
                    offsetX += (1f - eased) * 0.35f
                }
                TextAnimationPreset.SLIDE_RIGHT -> {
                    alpha *= eased
                    offsetX -= (1f - eased) * 0.35f
                }
                TextAnimationPreset.POP_SCALE -> {
                    alpha *= (raw * 1.8f).coerceIn(0f, 1f)
                    scale *= easeOutBack(raw)
                }
                TextAnimationPreset.TYPEWRITER -> {
                    visibleChars = ceil(text.length * raw).toInt().coerceIn(1, text.length.coerceAtLeast(1))
                }
                TextAnimationPreset.BLUR_REVEAL -> {
                    alpha *= eased
                    blurRadius = (1f - eased) * 20f
                    scale *= (1.16f - 0.16f * eased)
                }
                TextAnimationPreset.GLITCH -> {
                    alpha *= (raw * 2.2f).coerceIn(0f, 1f)
                    val pulse = sin(raw * 34.0).toFloat()
                    glitchShift = (1f - raw) * 0.045f * pulse
                    offsetX += glitchShift
                }
                TextAnimationPreset.ZOOM_OUT -> {
                    alpha *= eased
                    scale *= (1.65f - 0.65f * eased)
                }
            }
        }

        // Loop Animation phase (active across visible clip duration)
        if (overlay.loopAnimation != TextLoopAnimation.NONE) {
            val sec = localMs / 1000.0
            when (overlay.loopAnimation) {
                TextLoopAnimation.NONE -> Unit
                TextLoopAnimation.PULSE -> {
                    scale *= (1.0f + 0.08f * sin(sec * 2.0 * PI * 1.6).toFloat())
                }
                TextLoopAnimation.FLOAT -> {
                    offsetY += 0.032f * sin(sec * 2.0 * PI * 0.85).toFloat()
                }
                TextLoopAnimation.WAVE -> {
                    rotDelta += 4.5f * sin(sec * 2.0 * PI * 1.2).toFloat()
                    offsetY += 0.018f * cos(sec * 2.0 * PI * 1.2).toFloat()
                }
                TextLoopAnimation.SHAKE -> {
                    offsetX += 0.014f * sin(sec * 2.0 * PI * 11.0).toFloat()
                    offsetY += 0.010f * cos(sec * 2.0 * PI * 13.0).toFloat()
                }
            }
        }

        // Exit phase: [duration - animDur .. duration]
        val exitStart = (duration - animDur).coerceAtLeast(0L)
        if (overlay.exitAnimation != TextAnimationPreset.NONE && localMs > exitStart) {
            val raw = ((localMs - exitStart).toFloat() / animDur.toFloat()).coerceIn(0f, 1f)
            val eased = easeInCubic(raw)
            when (overlay.exitAnimation) {
                TextAnimationPreset.NONE -> Unit
                TextAnimationPreset.FADE -> alpha *= (1f - eased)
                TextAnimationPreset.SLIDE_UP -> {
                    alpha *= (1f - eased)
                    offsetY += eased * 0.24f
                }
                TextAnimationPreset.SLIDE_DOWN -> {
                    alpha *= (1f - eased)
                    offsetY -= eased * 0.24f
                }
                TextAnimationPreset.SLIDE_LEFT -> {
                    alpha *= (1f - eased)
                    offsetX -= eased * 0.35f
                }
                TextAnimationPreset.SLIDE_RIGHT -> {
                    alpha *= (1f - eased)
                    offsetX += eased * 0.35f
                }
                TextAnimationPreset.POP_SCALE, TextAnimationPreset.ZOOM_OUT -> {
                    alpha *= (1f - eased)
                    scale *= (1f - eased * 0.60f).coerceAtLeast(0.25f)
                }
                TextAnimationPreset.TYPEWRITER -> {
                    val remaining = ceil(text.length * (1f - raw)).toInt().coerceIn(0, text.length)
                    visibleChars = visibleChars.coerceAtMost(remaining)
                    if (visibleChars == 0) alpha = 0f
                }
                TextAnimationPreset.BLUR_REVEAL -> {
                    alpha *= (1f - eased)
                    blurRadius = maxOf(blurRadius, eased * 20f)
                }
                TextAnimationPreset.GLITCH -> {
                    alpha *= (1f - eased)
                    glitchShift = eased * 0.05f * sin(raw * 36.0).toFloat()
                    offsetX += glitchShift
                }
            }
        }

        return EvaluatedTextOverlayState(
            isVisible = alpha > 0.01f && visibleChars > 0,
            alpha = alpha.coerceIn(0f, 1f),
            offsetXNorm = offsetX,
            offsetYNorm = offsetY,
            scale = scale.coerceIn(0.2f, 3.2f),
            rotationDeltaDeg = rotDelta,
            blurRadiusPx = blurRadius,
            glitchShiftNorm = glitchShift,
            visibleCharCount = visibleChars.coerceIn(0, text.length)
        )
    }

    fun buildTemplate(
        templateId: String,
        projectId: String,
        orderIndex: Int,
        startTimeMs: Long,
        maxTimelineMs: Long
    ): TextOverlayItem {
        val dur = 3_000L.coerceAtMost((maxTimelineMs - startTimeMs).coerceAtLeast(1_000L))
        return when (templateId) {
            "reels_yellow", "vlog_pop" -> TextOverlayItem(
                projectId = projectId,
                orderIndex = orderIndex,
                text = "WAIT FOR IT!",
                font = TextTitleFont.BEBAS_NEUE,
                fontSizeSp = 62f,
                fontWeight = 800,
                textCase = TextCaseOption.UPPERCASE,
                textColorHex = 0xFFFACC15,
                outlineColorHex = 0xFF090D16,
                outlineWidthDp = 6.5f,
                shadowColorHex = 0xFF000000,
                shadowBlur = 10f,
                shadowOffsetY = 6f,
                shadowOpacity = 0.75f,
                positionX = 0f,
                positionY = 0.15f,
                startTimeMs = startTimeMs,
                durationMs = dur,
                entryAnimation = TextAnimationPreset.POP_SCALE,
                exitAnimation = TextAnimationPreset.ZOOM_OUT,
                loopAnimation = TextLoopAnimation.PULSE,
                animationDurationMs = 380L
            )
            "cinema_minimal", "cinema" -> TextOverlayItem(
                projectId = projectId,
                orderIndex = orderIndex,
                text = "CHAPTER ONE",
                font = TextTitleFont.PLAYFAIR,
                fontSizeSp = 48f,
                fontWeight = 500,
                letterSpacingEm = 0.22f,
                textCase = TextCaseOption.UPPERCASE,
                textColorHex = 0xFFF8FAFC,
                outlineWidthDp = 0f,
                shadowColorHex = 0xFF000000,
                shadowBlur = 12f,
                shadowOpacity = 0.65f,
                positionX = 0f,
                positionY = 0.04f,
                startTimeMs = startTimeMs,
                durationMs = dur,
                entryAnimation = TextAnimationPreset.BLUR_REVEAL,
                exitAnimation = TextAnimationPreset.FADE,
                animationDurationMs = 650L
            )
            "neon_cyber", "neon_type" -> TextOverlayItem(
                projectId = projectId,
                orderIndex = orderIndex,
                text = "CYBER STUDIO",
                font = TextTitleFont.SPACE_GROTESK,
                fontSizeSp = 52f,
                fontWeight = 800,
                textCase = TextCaseOption.UPPERCASE,
                textColorHex = 0xFF00E5FF,
                useGradient = true,
                gradientEndColorHex = 0xFFEC4899,
                outlineColorHex = 0xFF06131F,
                outlineWidthDp = 2.5f,
                glowColorHex = 0xFF00E5FF,
                glowIntensity = 0.90f,
                blendMode = OverlayBlendMode.SCREEN,
                positionX = 0f,
                positionY = 0.0f,
                startTimeMs = startTimeMs,
                durationMs = dur,
                entryAnimation = TextAnimationPreset.GLITCH,
                exitAnimation = TextAnimationPreset.GLITCH,
                loopAnimation = TextLoopAnimation.PULSE,
                animationDurationMs = 480L
            )
            "podcast_box", "lower_third" -> TextOverlayItem(
                projectId = projectId,
                orderIndex = orderIndex,
                text = "Subscribe for daily pro tips",
                font = TextTitleFont.POPPINS,
                fontSizeSp = 32f,
                fontWeight = 700,
                textAlign = TextAlignOption.CENTER,
                textColorHex = 0xFFFFFFFF,
                outlineWidthDp = 0f,
                backgroundColorHex = 0xFF0F172A,
                backgroundOpacity = 0.88f,
                backgroundPaddingDp = 16f,
                backgroundCornerRadiusDp = 16f,
                positionX = 0f,
                positionY = -0.60f,
                startTimeMs = startTimeMs,
                durationMs = dur,
                entryAnimation = TextAnimationPreset.SLIDE_UP,
                exitAnimation = TextAnimationPreset.SLIDE_DOWN,
                animationDurationMs = 400L
            )
            "retro_3d" -> TextOverlayItem(
                projectId = projectId,
                orderIndex = orderIndex,
                text = "RETRO POP",
                font = TextTitleFont.OSWALD,
                fontSizeSp = 58f,
                fontWeight = 800,
                textCase = TextCaseOption.UPPERCASE,
                textColorHex = 0xFFFF4D6D,
                useGradient = true,
                gradientEndColorHex = 0xFFFDE047,
                outlineColorHex = 0xFF1E1B4B,
                outlineWidthDp = 5.5f,
                shadowColorHex = 0xFF00E5FF,
                shadowBlur = 2f,
                shadowOffsetX = 7f,
                shadowOffsetY = 7f,
                shadowOpacity = 0.95f,
                curveDegrees = 18f,
                positionX = 0f,
                positionY = 0.08f,
                startTimeMs = startTimeMs,
                durationMs = dur,
                entryAnimation = TextAnimationPreset.POP_SCALE,
                exitAnimation = TextAnimationPreset.ZOOM_OUT,
                loopAnimation = TextLoopAnimation.FLOAT,
                animationDurationMs = 420L
            )
            else -> TextOverlayItem(
                projectId = projectId,
                orderIndex = orderIndex,
                text = "CREATE EDIT",
                font = TextTitleFont.POPPINS,
                fontSizeSp = 50f,
                fontWeight = 700,
                textColorHex = 0xFFFFFFFF,
                outlineColorHex = 0xFF000000,
                outlineWidthDp = 4.0f,
                positionX = 0f,
                positionY = 0f,
                startTimeMs = startTimeMs,
                durationMs = dur,
                entryAnimation = TextAnimationPreset.SLIDE_UP,
                exitAnimation = TextAnimationPreset.FADE,
                animationDurationMs = 450L
            )
        }
    }

    private fun easeOutCubic(t: Float): Float {
        val inv = 1f - t.coerceIn(0f, 1f)
        return 1f - inv * inv * inv
    }

    private fun easeInCubic(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * x
    }

    private fun easeOutBack(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        val c1 = 1.70158f
        val c3 = c1 + 1f
        val p = x - 1f
        return (1f + c3 * p * p * p + c1 * p * p).coerceIn(0.35f, 1.30f)
    }
}

data class MagneticSnapResult(
    val x: Float,
    val y: Float,
    val snappedVerticalAxis: Boolean,
    val snappedHorizontalAxis: Boolean
)

data class SafeZoneNdcBounds(
    val leftNdc: Float,
    val rightNdc: Float,
    val topNdc: Float,
    val bottomNdc: Float
)

data class PrecisionSnapResult(
    val x: Float,
    val y: Float,
    val snappedCenterX: Boolean = false,
    val snappedCenterY: Boolean = false,
    val snappedSafeTop: Boolean = false,
    val snappedSafeBottom: Boolean = false,
    val snappedSafeLeft: Boolean = false,
    val snappedSafeRight: Boolean = false,
    val snappedThirdX: Float? = null,
    val snappedThirdY: Float? = null,
    val isOutsideSafeZone: Boolean = false
) {
    val anySnapped: Boolean
        get() = snappedCenterX || snappedCenterY || snappedSafeTop || snappedSafeBottom ||
            snappedSafeLeft || snappedSafeRight || snappedThirdX != null || snappedThirdY != null
}

/**
 * Android resource resolver mapping each bundled TextTitleFont to its local res/font TTF asset.
 */
object TextFontResources {

    fun fontResId(font: TextTitleFont): Int = when (font) {
        TextTitleFont.POPPINS -> R.font.poppins
        TextTitleFont.MONTSERRAT -> R.font.montserrat
        TextTitleFont.BEBAS_NEUE -> R.font.bebas_neue
        TextTitleFont.NOTO_DEVANAGARI -> R.font.noto_sans_devanagari
        TextTitleFont.SPACE_GROTESK -> R.font.space_grotesk
        TextTitleFont.PLAYFAIR -> R.font.playfair_display
        TextTitleFont.PACIFICO -> R.font.pacifico
        TextTitleFont.OSWALD -> R.font.oswald
        TextTitleFont.PLUS_JAKARTA -> R.font.plus_jakarta_sans
        TextTitleFont.JETBRAINS_MONO -> R.font.jetbrains_mono
    }

    fun composeFontFamily(font: TextTitleFont): FontFamily =
        FontFamily(Font(fontResId(font)))

    fun androidTypeface(context: Context, font: TextTitleFont): Typeface {
        return runCatching {
            ResourcesCompat.getFont(context, fontResId(font))
        }.getOrNull() ?: Typeface.DEFAULT_BOLD
    }
}
