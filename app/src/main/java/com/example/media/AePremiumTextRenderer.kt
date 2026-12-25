package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Camera
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.model.AeKineticAnimator
import com.example.model.AeTextPreset
import com.example.model.TextAlignOption
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import com.example.model.Transform3DConfig
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure JVM-testable per-character kinetic animator math for After Effects-style text animators:
 * - Typewriter
 * - Decoder Scramble
 * - Bounce Pop
 * - Wave Float
 * - 3D Flip Cascade
 * - Tracking Expand
 * - Glitch Burst
 */
object AeKineticTextMath {

    private const val SCRAMBLE_GLYPHS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789#@%&*+/<>"

    data class CharAnimationState(
        val char: Char,
        val visible: Boolean = true,
        val offsetXFactor: Float = 0f,
        val offsetYFactor: Float = 0f,
        val scaleX: Float = 1f,
        val scaleY: Float = 1f,
        val alpha: Float = 1f,
        val rgbGlitchShift: Float = 0f,
        val extraTrackingEm: Float = 0f
    )

    fun isPremiumPipelineRequired(item: TextOverlayItem): Boolean {
        return item.aePreset != AeTextPreset.NONE ||
            item.aeAnimator != AeKineticAnimator.NONE ||
            item.aeExtrusionDepth > 0.25f ||
            item.aeGlassBlur > 0.05f ||
            item.aeStrokeGradient ||
            item.transform3D.enabled
    }

    fun evaluateCharacter(
        ch: Char,
        index: Int,
        totalChars: Int,
        localTimeSec: Float,
        animator: AeKineticAnimator,
        speed: Float
    ): CharAnimationState {
        val sp = speed.coerceIn(0.25f, 3.0f)
        val t = (localTimeSec * sp).coerceAtLeast(0f)
        val safeTotal = totalChars.coerceAtLeast(1)

        return when (animator) {
            AeKineticAnimator.NONE -> CharAnimationState(char = ch)

            AeKineticAnimator.TYPEWRITER -> {
                val revealed = (t * 14f).toInt()
                CharAnimationState(char = ch, visible = index <= revealed)
            }

            AeKineticAnimator.DECODER_SCRAMBLE -> {
                val lockTime = index * 0.075f + 0.18f
                when {
                    t < index * 0.03f -> CharAnimationState(char = ch, visible = false)
                    t < lockTime -> {
                        val tick = (t * 24f).toInt()
                        val glyphIdx = abs((index * 31 + tick * 17) % SCRAMBLE_GLYPHS.length)
                        val display = if (ch.isWhitespace()) ch else SCRAMBLE_GLYPHS[glyphIdx]
                        CharAnimationState(char = display, alpha = 0.88f, rgbGlitchShift = 0.04f)
                    }
                    else -> CharAnimationState(char = ch, alpha = 1f)
                }
            }

            AeKineticAnimator.BOUNCE_POP -> {
                val p = ((t * 3.8f) - index * 0.14f).coerceIn(0f, 1.35f)
                if (p <= 0.01f) {
                    CharAnimationState(char = ch, visible = false, alpha = 0f)
                } else {
                    val norm = p.coerceAtMost(1f)
                    val overshoot = if (norm < 1f) {
                        val c1 = 1.70158f
                        val c3 = c1 + 1f
                        val u = norm - 1f
                        (1f + c3 * u * u * u + c1 * u * u).coerceIn(0.05f, 1.32f)
                    } else 1f
                    CharAnimationState(
                        char = ch,
                        scaleX = overshoot,
                        scaleY = overshoot,
                        offsetYFactor = (1f - norm) * 0.35f,
                        alpha = (norm * 2f).coerceIn(0f, 1f)
                    )
                }
            }

            AeKineticAnimator.WAVE_FLOAT -> {
                val waveY = sin(t * 5.2f + index * 0.58f) * 0.16f
                val pulse = 1f + 0.05f * cos(t * 5.2f + index * 0.58f)
                CharAnimationState(
                    char = ch,
                    offsetYFactor = waveY,
                    scaleX = pulse,
                    scaleY = pulse
                )
            }

            AeKineticAnimator.FLIP_3D_CASCADE -> {
                val p = ((t * 2.8f) - index * 0.11f).coerceIn(0f, 1f)
                if (p <= 0.01f) {
                    CharAnimationState(char = ch, visible = false, alpha = 0f)
                } else {
                    // Cosine foreshortening simulates 90° -> 0° 3D Y-axis card flip per character
                    val angle = (1f - p) * (PI.toFloat() * 0.5f)
                    val sx = cos(angle).coerceAtLeast(0.06f)
                    CharAnimationState(
                        char = ch,
                        scaleX = sx,
                        scaleY = 1f + (1f - p) * 0.12f,
                        alpha = (p * 1.6f).coerceIn(0f, 1f)
                    )
                }
            }

            AeKineticAnimator.TRACKING_EXPAND -> {
                val p = (t * 1.4f).coerceIn(0f, 1f)
                val eased = 1f - (1f - p) * (1f - p) * (1f - p)
                val centerBias = index - (safeTotal - 1) * 0.5f
                val spread = (1f - eased) * 0.32f
                CharAnimationState(
                    char = ch,
                    offsetXFactor = -centerBias * spread,
                    alpha = (p * 1.8f).coerceIn(0f, 1f),
                    extraTrackingEm = eased * 0.12f
                )
            }

            AeKineticAnimator.GLITCH_BURST -> {
                val burst = sin(t * 28f + index * 1.9f)
                val spike = if (abs(burst) > 0.72f) burst else 0f
                val jitterX = spike * 0.12f
                val jitterY = cos(t * 33f + index * 2.3f) * (if (abs(spike) > 0f) 0.06f else 0f)
                CharAnimationState(
                    char = ch,
                    offsetXFactor = jitterX,
                    offsetYFactor = jitterY,
                    rgbGlitchShift = abs(spike) * 0.16f + 0.04f
                )
            }
        }
    }
}

/**
 * Modular After Effects Premium Text FX Renderer with dirty-flag texture caching
 * and 3D Camera perspective projection.
 * Hooked directly into TextOverlayGlEffect (foreground) and AutoBgRemovalGlEffect (behind-subject Z-depth).
 */
object AePremiumTextRenderer {

    data class DirtyRenderResult(
        val hasVisibleContent: Boolean,
        val didRedraw: Boolean,
        val signature: String
    )

    // Pre-allocated thread-local scratch objects to avoid per-frame allocations at 60fps
    private val scratchPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val scratchStrokePaint = ThreadLocal.withInitial {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
    }
    private val scratchGlowPaint = ThreadLocal.withInitial {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL_AND_STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
    }
    private val scratchBoxPaint = ThreadLocal.withInitial { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val scratchCamera = ThreadLocal.withInitial { Camera() }
    private val scratchMatrix = ThreadLocal.withInitial { Matrix() }
    private val scratchRect = ThreadLocal.withInitial { RectF() }

    private val blurFilterCache = ThreadLocal.withInitial { java.util.HashMap<Int, BlurMaskFilter>(8) }

    private fun getCachedBlurFilter(radiusPx: Float): BlurMaskFilter {
        val bucket = (radiusPx * 2f).roundToInt().coerceIn(2, 160)
        val map = blurFilterCache.get()!!
        return map.getOrPut(bucket) {
            if (map.size > 16) map.clear()
            BlurMaskFilter(bucket * 0.5f, BlurMaskFilter.Blur.NORMAL)
        }
    }

    /**
     * Renders a list of text overlays (e.g., behind-subject text layers) into [bitmap]/[canvas]
     * ONLY when the dirty signature changes (static frames cost 0ms redraw!).
     */
    fun renderOverlaysToCanvasIfDirty(
        context: Context,
        overlays: List<TextOverlayItem>,
        timelineMs: Long,
        bitmap: Bitmap,
        canvas: Canvas,
        lastSignature: String,
        parentLookup: Map<String, Transform3DConfig> = emptyMap(),
        readLiveOverrides: Boolean = true
    ): DirtyRenderResult {
        val active = ArrayList<Pair<TextOverlayItem, EvaluatedTextOverlayState>>(overlays.size)
        val sig = StringBuilder(96)
        val liveVer = if (readLiveOverrides) LiveTransform3DStore.version else 0L

        for (item in overlays) {
            val eval = TextOverlayEngine.evaluateAt(item, timelineMs)
            if (eval.isVisible) {
                active.add(item to eval)
                val timeBucket = if (isTimeAnimated(item, parentLookup)) ((timelineMs - item.startTimeMs) / 33L) else 0L
                val activeWord = if (item.wordHighlightEnabled) {
                    TextOverlayEngine.activeWordIndex(item.text, (timelineMs - item.startTimeMs).coerceAtLeast(0L), item.durationMs)
                } else -1
                sig.append(item.id).append('|')
                    .append(item.text.hashCode()).append('|')
                    .append(item.aePreset.id).append('|')
                    .append(item.aeAnimator.id).append('|')
                    .append((item.aeExtrusionDepth * 10).roundToInt()).append('|')
                    .append((eval.alpha * 100).roundToInt()).append('|')
                    .append((eval.scale * 100).roundToInt()).append('|')
                    .append(activeWord).append('|')
                    .append(timeBucket).append('|')
                    .append(if (item.transform3D.enabled || item.transform3D.parentLayerId != null) liveVer else 0L)
                    .append(';')
            }
        }

        if (active.isEmpty()) {
            return DirtyRenderResult(hasVisibleContent = false, didRedraw = false, signature = "")
        }

        val signatureStr = sig.toString()
        if (signatureStr == lastSignature) {
            return DirtyRenderResult(hasVisibleContent = true, didRedraw = false, signature = signatureStr)
        }

        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        val cw = bitmap.width.toFloat()
        val ch = bitmap.height.toFloat()
        val refUnit = minOf(cw, ch) / 420f

        for ((item, eval) in active) {
            val typeface = TextFontResources.androidTypeface(context, item.font)
            drawPremiumTextItem(
                canvas = canvas,
                item = item,
                eval = eval,
                typeface = typeface,
                timelineMs = timelineMs,
                canvasW = cw,
                canvasH = ch,
                refUnit = refUnit,
                parentLookup = parentLookup,
                readLiveOverrides = readLiveOverrides
            )
        }

        return DirtyRenderResult(hasVisibleContent = true, didRedraw = true, signature = signatureStr)
    }

    fun isTimeAnimated(
        item: TextOverlayItem,
        parentLookup: Map<String, Transform3DConfig> = emptyMap()
    ): Boolean {
        return item.aeAnimator != AeKineticAnimator.NONE ||
            item.wordHighlightEnabled ||
            item.aePreset.hasRgbGlitch ||
            item.aePreset.hasEmbers ||
            Transform3DEngine.hasAnimatedHierarchy(item.id, item.transform3D, parentLookup) ||
            item.loopAnimation != com.example.model.TextLoopAnimation.NONE
    }

    /**
     * Draws one After Effects-styled / 3D-transformed text item onto [canvas].
     */
    fun drawPremiumTextItem(
        canvas: Canvas,
        item: TextOverlayItem,
        eval: EvaluatedTextOverlayState,
        typeface: Typeface,
        timelineMs: Long,
        canvasW: Float,
        canvasH: Float,
        refUnit: Float,
        parentLookup: Map<String, Transform3DConfig> = emptyMap(),
        readLiveOverrides: Boolean = true
    ) {
        val formatted = TextOverlayEngine.formatTextCase(item.text, item.textCase)
        val displayText = formatted.take(eval.visibleCharCount)
        if (displayText.isEmpty()) return

        val localMs = (timelineMs - item.startTimeMs).coerceAtLeast(0L)
        val localSec = localMs / 1000f
        val preset = item.aePreset

        val fillPaint = scratchPaint.get()!!
        val strokePaint = scratchStrokePaint.get()!!
        val glowPaint = scratchGlowPaint.get()!!
        val boxPaint = scratchBoxPaint.get()!!

        val textSizePx = (item.fontSizeSp.coerceIn(14f, 120f) * refUnit * eval.scale).coerceAtLeast(14f)
        fillPaint.reset()
        fillPaint.isAntiAlias = true
        fillPaint.style = Paint.Style.FILL
        fillPaint.typeface = typeface
        fillPaint.textSize = textSizePx
        fillPaint.textAlign = Paint.Align.CENTER
        fillPaint.letterSpacing = item.letterSpacingEm.coerceIn(-0.1f, 0.6f)
        fillPaint.isFakeBoldText = item.fontWeight >= 700 || preset != AeTextPreset.NONE

        val lines = displayText.split("\n")
        val fm = fillPaint.fontMetrics
        val lineHeight = (fm.descent - fm.ascent) * item.lineHeightMult.coerceIn(0.85f, 2.0f)
        val totalHeight = lineHeight * lines.size
        var maxLineW = 0f
        for (line in lines) {
            maxLineW = max(maxLineW, fillPaint.measureText(line))
        }

        // Compute world position & optional 3D Transform (reading lock-free live store during preview)
        val effectiveTfCfg = (if (readLiveOverrides) LiveTransform3DStore.get(item.id) else null) ?: item.transform3D
        val tf3d = if (effectiveTfCfg.enabled || effectiveTfCfg.parentLayerId != null) {
            Transform3DEngine.resolveWorldTransform(
                layerId = item.id,
                config = effectiveTfCfg,
                timeMs = localMs,
                parentLookup = parentLookup,
                readLiveOverrides = readLiveOverrides
            )
        } else null

        val posXNorm = (item.positionX + eval.offsetXNorm + (tf3d?.posX ?: 0f)).coerceIn(-0.95f, 0.95f)
        val posYNorm = (item.positionY + eval.offsetYNorm + (tf3d?.posY ?: 0f)).coerceIn(-0.95f, 0.95f)
        val centerX = ((posXNorm + 1f) * 0.5f) * canvasW
        val centerY = ((1f - posYNorm) * 0.5f) * canvasH

        canvas.save()
        canvas.translate(centerX, centerY)

        if (tf3d != null) {
            val cam = scratchCamera.get()!!
            val mat = scratchMatrix.get()!!
            cam.save()
            val camZ = (-8f * (50f / tf3d.perspectiveFov.coerceIn(25f, 110f))).coerceIn(-24f, -3f)
            cam.setLocation(0f, 0f, camZ)
            cam.translate(0f, 0f, -tf3d.posZ * 180f * refUnit)
            cam.rotateX(tf3d.rotX)
            cam.rotateY(tf3d.rotY)
            cam.rotateZ(-(tf3d.rotZ + item.rotationDegrees + eval.rotationDeltaDeg))
            cam.getMatrix(mat)
            cam.restore()
            val axPx = tf3d.anchorX * maxLineW
            val ayPx = tf3d.anchorY * totalHeight
            mat.preTranslate(-axPx, -ayPx)
            mat.postTranslate(axPx, ayPx)
            canvas.concat(mat)
            canvas.scale(tf3d.scaleX.coerceIn(0.15f, 4f), tf3d.scaleY.coerceIn(0.15f, 4f))
        } else {
            val totalRot = item.rotationDegrees + eval.rotationDeltaDeg
            if (abs(totalRot) > 0.1f) canvas.rotate(totalRot)
        }

        // Glassmorphism frosted card backdrop (when preset == GLASSMORPHISM or aeGlassBlur > 0.05f)
        val effectiveGlass = max(item.aeGlassBlur, preset.glassBlur)
        if (effectiveGlass > 0.05f) {
            val pad = 18f * refUnit * eval.scale
            val r = scratchRect.get()!!
            r.set(
                -maxLineW * 0.5f - pad,
                -totalHeight * 0.5f - pad * 0.72f,
                maxLineW * 0.5f + pad,
                totalHeight * 0.5f + pad * 0.72f
            )
            val corner = 18f * refUnit * eval.scale
            boxPaint.reset()
            boxPaint.isAntiAlias = true
            boxPaint.style = Paint.Style.FILL
            boxPaint.shader = LinearGradient(
                r.left, r.top, r.right, r.bottom,
                intArrayOf(
                    applyAlpha(0x55FFFFFF, eval.alpha * effectiveGlass),
                    applyAlpha(0x2894A3B8, eval.alpha * effectiveGlass),
                    applyAlpha(0x3D38BDF8, eval.alpha * effectiveGlass)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(r, corner, corner, boxPaint)

            boxPaint.shader = null
            boxPaint.style = Paint.Style.STROKE
            boxPaint.strokeWidth = 2.0f * refUnit * eval.scale
            boxPaint.color = applyAlpha(0xB8FFFFFF.toInt(), eval.alpha * effectiveGlass)
            canvas.drawRoundRect(r, corner, corner, boxPaint)
        }

        // Resolve 3-stop gradient ramp colors (user ramp overrides or AE preset colors)
        val cStart = if (preset != AeTextPreset.NONE && !item.useGradient) preset.rampStartHex else item.textColorHex
        val cMid = if (preset != AeTextPreset.NONE && !item.useGradient) preset.rampMidHex else item.aeGradientMidColorHex
        val cEnd = if (preset != AeTextPreset.NONE && !item.useGradient) preset.rampEndHex else item.gradientEndColorHex
        val use3StopRamp = preset != AeTextPreset.NONE || item.useGradient

        val extrusionSteps = max(item.aeExtrusionDepth, preset.extrusionDepth).roundToInt().coerceIn(0, 18)
        val extrColor = if (item.aeExtrusionDepth > 0.25f) item.aeExtrusionColorHex else preset.extrusionColorHex
        val effectiveGlow = max(item.glowIntensity, preset.glowIntensity).coerceIn(0f, 1.2f)
        val glowHex = if (item.glowIntensity > 0.05f) item.glowColorHex else preset.glowColorHex
        val strokeDp = max(item.outlineWidthDp, preset.strokeWidthDp)
        val strokePx = strokeDp * refUnit * 1.2f * eval.scale
        val strokeHex = if (item.outlineWidthDp > 0.2f) item.outlineColorHex else preset.strokeColorHex

        // Configure 3-stop gradient shader across text height
        if (use3StopRamp) {
            fillPaint.color = Color.WHITE
            fillPaint.shader = LinearGradient(
                0f, -textSizePx * 0.65f, 0f, textSizePx * 0.55f,
                intArrayOf(
                    applyAlpha(cStart.toInt(), eval.alpha),
                    applyAlpha(cMid.toInt(), eval.alpha),
                    applyAlpha(cEnd.toInt(), eval.alpha)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        } else {
            fillPaint.shader = null
            fillPaint.color = applyAlpha(item.textColorHex.toInt(), eval.alpha)
        }

        // Configure drop shadow
        if (item.shadowOpacity > 0.02f) {
            fillPaint.setShadowLayer(
                item.shadowBlur.coerceIn(0.5f, 28f) * refUnit * eval.scale,
                item.shadowOffsetX * refUnit * eval.scale,
                item.shadowOffsetY * refUnit * eval.scale,
                applyAlpha(item.shadowColorHex.toInt() or 0xFF000000.toInt(), eval.alpha * item.shadowOpacity)
            )
        }

        // Configure stroke paint (with optional gradient stroke!)
        strokePaint.typeface = typeface
        strokePaint.textSize = textSizePx
        strokePaint.textAlign = Paint.Align.CENTER
        strokePaint.isFakeBoldText = fillPaint.isFakeBoldText
        strokePaint.strokeWidth = strokePx
        if (item.aeStrokeGradient || preset == AeTextPreset.GRADIENT_EXTRUSION) {
            strokePaint.color = Color.WHITE
            strokePaint.shader = LinearGradient(
                -maxLineW * 0.5f, 0f, maxLineW * 0.5f, 0f,
                intArrayOf(
                    applyAlpha(cEnd.toInt(), eval.alpha),
                    applyAlpha(cStart.toInt(), eval.alpha),
                    applyAlpha(cMid.toInt(), eval.alpha)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        } else {
            strokePaint.shader = null
            strokePaint.color = applyAlpha(strokeHex.toInt(), eval.alpha)
        }

        // Configure multi-layer glow paint (cached BlurMaskFilter avoids per-frame native allocations)
        if (effectiveGlow > 0.02f) {
            glowPaint.typeface = typeface
            glowPaint.textSize = textSizePx
            glowPaint.textAlign = Paint.Align.CENTER
            glowPaint.isFakeBoldText = fillPaint.isFakeBoldText
            glowPaint.strokeWidth = (5f + effectiveGlow * 16f) * refUnit * eval.scale
            glowPaint.color = applyAlpha(glowHex.toInt() or 0xFF000000.toInt(), eval.alpha * effectiveGlow.coerceAtMost(1f) * 0.85f)
            glowPaint.maskFilter = getCachedBlurFilter((7f + effectiveGlow * 24f) * refUnit * eval.scale)
        }

        var baselineY = -totalHeight * 0.5f - fm.ascent + (lineHeight - (fm.descent - fm.ascent)) * 0.5f
        var globalCharIdx = 0
        val totalChars = displayText.length.coerceAtLeast(1)
        val activeWordIdx = if (item.wordHighlightEnabled) {
            TextOverlayEngine.activeWordIndex(displayText, localMs, item.durationMs)
        } else -1
        val charWordMap = if (activeWordIdx >= 0) TextOverlayEngine.charToWordIndices(displayText) else null
        val savedShader = fillPaint.shader
        val savedColor = fillPaint.color

        for (line in lines) {
            val lineW = fillPaint.measureText(line)
            var cursorX = when (item.textAlign) {
                TextAlignOption.LEFT -> -maxLineW * 0.5f
                TextAlignOption.CENTER -> -lineW * 0.5f
                TextAlignOption.RIGHT -> maxLineW * 0.5f - lineW
            }

            for (ch in line) {
                val chStr = ch.toString()
                val cw = fillPaint.measureText(chStr)
                val isWordActive = charWordMap != null && globalCharIdx < charWordMap.size && charWordMap[globalCharIdx] == activeWordIdx
                val charEval = AeKineticTextMath.evaluateCharacter(
                    ch = ch,
                    index = globalCharIdx,
                    totalChars = totalChars,
                    localTimeSec = localSec,
                    animator = item.aeAnimator,
                    speed = item.aeAnimatorSpeed
                )
                globalCharIdx++

                if (charEval.visible && charEval.alpha > 0.01f) {
                    val drawChar = charEval.char.toString()
                    val cx = cursorX + cw * 0.5f + charEval.offsetXFactor * textSizePx
                    val cy = baselineY + charEval.offsetYFactor * textSizePx

                    canvas.save()
                    canvas.translate(cx, cy)
                    val popMult = if (isWordActive) 1.14f else 1f
                    if (abs(charEval.scaleX * popMult - 1f) > 0.005f || abs(charEval.scaleY * popMult - 1f) > 0.005f) {
                        canvas.scale(charEval.scaleX * popMult, charEval.scaleY * popMult)
                    }

                    // Pass 1: 3D Depth Extrusion layers
                    if (extrusionSteps > 0) {
                        boxPaint.reset()
                        boxPaint.isAntiAlias = true
                        boxPaint.typeface = typeface
                        boxPaint.textSize = textSizePx
                        boxPaint.textAlign = Paint.Align.CENTER
                        boxPaint.isFakeBoldText = fillPaint.isFakeBoldText
                        val stepPx = 1.45f * refUnit * eval.scale
                        for (d in extrusionSteps downTo 1) {
                            val shade = (0.35f + 0.55f * (1f - d.toFloat() / (extrusionSteps + 1f)))
                            boxPaint.color = applyAlpha(extrColor.toInt() or 0xFF000000.toInt(), eval.alpha * charEval.alpha * shade)
                            canvas.drawText(drawChar, d * stepPx, d * stepPx, boxPaint)
                        }
                    }

                    // Pass 2: RGB Cyberpunk / Glitch Chromatic Split
                    val glitchShiftNorm = max(
                        charEval.rgbGlitchShift,
                        if (preset.hasRgbGlitch) abs(sin(localSec * 26f + globalCharIdx)) * 0.085f else 0f
                    )
                    if (glitchShiftNorm > 0.005f) {
                        val shiftPx = glitchShiftNorm * textSizePx * (if ((globalCharIdx % 2) == 0) 1f else -1f)
                        boxPaint.reset()
                        boxPaint.isAntiAlias = true
                        boxPaint.typeface = typeface
                        boxPaint.textSize = textSizePx
                        boxPaint.textAlign = Paint.Align.CENTER
                        boxPaint.isFakeBoldText = fillPaint.isFakeBoldText
                        boxPaint.color = applyAlpha(0xFF00FFE7.toInt(), eval.alpha * charEval.alpha * 0.72f)
                        canvas.drawText(drawChar, -shiftPx, 0f, boxPaint)
                        boxPaint.color = applyAlpha(0xFFFF0055.toInt(), eval.alpha * charEval.alpha * 0.72f)
                        canvas.drawText(drawChar, shiftPx, 0f, boxPaint)
                    }

                    // Pass 3: Neon Saber / Outer Glow Bloom
                    if (effectiveGlow > 0.02f) {
                        canvas.drawText(drawChar, 0f, 0f, glowPaint)
                    }

                    // Pass 4: Outline / Gradient Stroke
                    if (strokePx > 0.4f) {
                        canvas.drawText(drawChar, 0f, 0f, strokePaint)
                    }

                    // Pass 5: Primary / Word-Pop Highlight Fill
                    if (isWordActive) {
                        fillPaint.shader = null
                        fillPaint.color = applyAlpha(item.highlightColorHex.toInt() or 0xFF000000.toInt(), eval.alpha * charEval.alpha)
                    } else {
                        fillPaint.shader = savedShader
                        fillPaint.color = savedColor
                        fillPaint.alpha = (255 * eval.alpha * charEval.alpha).roundToInt().coerceIn(0, 255)
                    }
                    canvas.drawText(drawChar, 0f, 0f, fillPaint)

                    // Pass 6: Fire / Ember floating spark particles
                    if (preset.hasEmbers && !ch.isWhitespace()) {
                        boxPaint.reset()
                        boxPaint.isAntiAlias = true
                        val sparkY = -textSizePx * (0.55f + ((localSec * 1.4f + globalCharIdx * 0.27f) % 0.65f))
                        val sparkX = sin(localSec * 6f + globalCharIdx * 2.1f) * textSizePx * 0.28f
                        boxPaint.color = applyAlpha(0xFFFFD54F.toInt(), eval.alpha * 0.85f)
                        canvas.drawCircle(sparkX, sparkY, 2.4f * refUnit * eval.scale, boxPaint)
                    }

                    canvas.restore()
                }
                cursorX += cw + (charEval.extraTrackingEm * textSizePx)
            }
            baselineY += lineHeight
        }
        fillPaint.shader = savedShader
        fillPaint.color = savedColor

        canvas.restore()
    }

    private fun applyAlpha(argb: Int, alphaMultiplier: Float): Int {
        val baseA = Color.alpha(argb)
        val outA = (baseA * alphaMultiplier.coerceIn(0f, 1f)).roundToInt().coerceIn(0, 255)
        return Color.argb(outA, Color.red(argb), Color.green(argb), Color.blue(argb))
    }
}
