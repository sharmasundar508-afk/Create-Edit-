package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.model.OverlayBlendMode
import com.example.model.TextAlignOption
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Composition-level Media3 GPU GlEffect rendering studio-grade typography overlays:
 * Linear Gradient fill, Font Weight, Line Height, Letter Spacing, Alignment, Drop Shadow,
 * Neon Outer Glow, Customizable Background Pill, Curved Text along an arc path,
 * Rotation/Scale, In/Out/Loop animations, Blend Modes, and smart dirty-key offscreen caching.
 */
@UnstableApi
class TextOverlayGlEffect(
    private val overlays: List<TextOverlayItem>,
    private val maxCanvasResolution: Int = 1080,
    private val parentLookup: Map<String, com.example.model.Transform3DConfig> = emptyMap(),
    private val objectTrackLookup: Map<String, Pair<Long, com.example.model.ObjectTrackConfig>> = emptyMap(),
    private val allowLiveOverrides: Boolean = true
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return TextOverlayShaderProgram(
            context = context.applicationContext,
            useHdr = useHdr,
            overlays = overlays.filter { !it.isHidden }.sortedBy { it.orderIndex },
            maxCanvasResolution = maxCanvasResolution,
            parentLookup = parentLookup,
            objectTrackLookup = objectTrackLookup,
            allowLiveOverrides = allowLiveOverrides
        )
    }

    private class TextOverlayShaderProgram(
        private val context: Context,
        useHdr: Boolean,
        private val overlays: List<TextOverlayItem>,
        private val maxCanvasResolution: Int,
        private val parentLookup: Map<String, com.example.model.Transform3DConfig>,
        private val objectTrackLookup: Map<String, Pair<Long, com.example.model.ObjectTrackConfig>>,
        private val allowLiveOverrides: Boolean
    ) : BaseGlShaderProgram(useHdr, 1) {

        private val glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER).apply {
            setBufferAttribute(
                "aFramePosition",
                GlUtil.getNormalizedCoordinateBounds(),
                GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
            )
            setBufferAttribute(
                "aTexSamplingCoord",
                GlUtil.getTextureCoordinateBounds(),
                GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
            )
        }

        private val typefaces: Map<TextTitleFont, Typeface> = TextTitleFont.entries.associateWith { font ->
            TextFontResources.androidTypeface(context, font)
        }

        private var overlayTexId: Int = 0
        private var overlayBitmap: Bitmap? = null
        private var overlayCanvas: Canvas? = null
        private var frameWidth: Int = 0
        private var frameHeight: Int = 0
        private var lastRenderSignature: String = ""
        private var hasVisibleOverlay: Boolean = false
        private var activeBlendMode: Int = 0

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL_AND_STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val bubbleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val bubbleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        private val scratchRect = RectF()
        private val scratchPath = Path()

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            val w = inputWidth.coerceAtLeast(2)
            val h = inputHeight.coerceAtLeast(2)
            if (w != frameWidth || h != frameHeight || overlayBitmap == null) {
                frameWidth = w
                frameHeight = h
                val scale = (maxCanvasResolution.toFloat() / max(w, h).toFloat()).coerceAtMost(1f)
                val bmpW = (w * scale).roundToInt().coerceAtLeast(320)
                val bmpH = (h * scale).roundToInt().coerceAtLeast(240)
                overlayBitmap?.recycle()
                val created = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                overlayBitmap = created
                overlayCanvas = Canvas(created)
                lastRenderSignature = ""
            }
            if (overlayTexId == 0) {
                val texIds = IntArray(1)
                GLES20.glGenTextures(1, texIds, 0)
                overlayTexId = texIds[0]
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
                overlayBitmap?.let { GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, it, 0) }
            }
            return Size(w, h)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            val timelineMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
            updateOverlayTextureIfNeeded(timelineMs)

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setSamplerTexIdUniform("uOverlaySampler", overlayTexId, 1)
            glProgram.setIntUniform("uHasOverlay", if (hasVisibleOverlay) 1 else 0)
            glProgram.setIntUniform("uBlendMode", activeBlendMode)
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }

        private fun updateOverlayTextureIfNeeded(timelineMs: Long) {
            val bmp = overlayBitmap ?: return
            val canvas = overlayCanvas ?: return

            val activePairs = ArrayList<Pair<TextOverlayItem, EvaluatedTextOverlayState>>(overlays.size)
            val sigBuilder = StringBuilder()
            val liveVer = if (allowLiveOverrides) LiveTransform3DStore.version else 0L

            for (item in overlays) {
                val eval = TextOverlayEngine.evaluateAt(item, timelineMs)
                if (eval.isVisible) {
                    activePairs.add(item to eval)
                    val hasTrack = !item.attachedTrackClipId.isNullOrBlank() && objectTrackLookup.containsKey(item.attachedTrackClipId)
                    val hasKeyframes = item.keyframes.isNotEmpty()
                    val animBucket = if (hasTrack || hasKeyframes || AePremiumTextRenderer.isTimeAnimated(item, parentLookup)) ((timelineMs - item.startTimeMs) / 33L) else 0L
                    val has3dOrParent = item.transform3D.enabled || item.transform3D.parentLayerId != null
                    val activeWord = if (item.wordHighlightEnabled) {
                        TextOverlayEngine.activeWordIndex(item.text, (timelineMs - item.startTimeMs).coerceAtLeast(0L), item.durationMs)
                    } else -1
                    sigBuilder
                        .append(item.id).append(':')
                        .append((eval.alpha * 100f).roundToInt()).append(',')
                        .append((eval.offsetXNorm * 200f).roundToInt()).append(',')
                        .append((eval.offsetYNorm * 200f).roundToInt()).append(',')
                        .append((eval.scale * 100f).roundToInt()).append(',')
                        .append((eval.rotationDeltaDeg * 10f).roundToInt()).append(',')
                        .append((eval.blurRadiusPx * 10f).roundToInt()).append(',')
                        .append(eval.visibleCharCount).append(',')
                        .append(activeWord).append(',')
                        .append(item.wordHighlightEnabled).append(',')
                        .append(item.highlightColorHex).append(',')
                        .append(item.aePreset.id).append(',')
                        .append(item.aeAnimator.id).append(',')
                        .append(item.customFontPath ?: "").append(',')
                        .append(animBucket).append(',')
                        .append(if (has3dOrParent) liveVer else 0L).append(';')
                }
            }

            if (activePairs.isEmpty()) {
                hasVisibleOverlay = false
                lastRenderSignature = ""
                return
            }

            hasVisibleOverlay = true
            activeBlendMode = activePairs.last().first.blendMode.shaderMode
            val sig = sigBuilder.toString()
            if (sig == lastRenderSignature) return
            lastRenderSignature = sig

            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            val cw = bmp.width.toFloat()
            val ch = bmp.height.toFloat()
            val refUnit = minOf(cw, ch) / 420f

            for ((rawItem, baseEval) in activePairs) {
                val localTextMs = (timelineMs - rawItem.startTimeMs).coerceAtLeast(0L)
                val keyframedItem: TextOverlayItem
                val eval: EvaluatedTextOverlayState
                if (rawItem.keyframes.isNotEmpty()) {
                    val kf = TransformKeyframeEngine.evaluateTransform(
                        keyframes = rawItem.keyframes,
                        timeMs = localTextMs,
                        fallback = EvaluatedTransform(
                            scale = rawItem.scale,
                            positionX = rawItem.positionX,
                            positionY = rawItem.positionY,
                            opacity = rawItem.opacity,
                            rotationDegrees = rawItem.rotationDegrees
                        ),
                        easing = rawItem.keyframeEasing
                    )
                    keyframedItem = rawItem.copy(
                        positionX = kf.positionX,
                        positionY = kf.positionY,
                        scale = kf.scale,
                        rotationDegrees = kf.rotationDegrees,
                        opacity = kf.opacity
                    )
                    val baseScaleRatio = if (rawItem.scale > 0.01f) baseEval.scale / rawItem.scale else baseEval.scale
                    val baseAlphaRatio = if (rawItem.opacity > 0.01f) baseEval.alpha / rawItem.opacity else baseEval.alpha
                    eval = baseEval.copy(
                        scale = (kf.scale * baseScaleRatio).coerceIn(0.15f, 4.0f),
                        alpha = (kf.opacity * baseAlphaRatio).coerceIn(0f, 1f)
                    )
                } else {
                    keyframedItem = rawItem
                    eval = baseEval
                }

                val trackPair = keyframedItem.attachedTrackClipId?.let { objectTrackLookup[it] }
                val item = if (trackPair != null && trackPair.second.isActive) {
                    val localMs = (timelineMs - trackPair.first).coerceAtLeast(0L)
                    val pt = ObjectTrackerEngine.evaluateTrackAtMs(
                        trackPair.second.keyframes,
                        localMs,
                        trackPair.second.anchorX,
                        trackPair.second.anchorY
                    )
                    keyframedItem.copy(positionX = pt.x, positionY = -pt.y)
                } else keyframedItem

                val resolvedTypeface = CustomFontAndGifManager.resolveCustomTypeface(item.customFontPath)
                    ?: typefaces[item.font]
                    ?: Typeface.DEFAULT_BOLD

                if (AeKineticTextMath.isPremiumPipelineRequired(item)) {
                    AePremiumTextRenderer.drawPremiumTextItem(
                        canvas = canvas,
                        item = item,
                        eval = eval,
                        typeface = resolvedTypeface,
                        timelineMs = timelineMs,
                        canvasW = cw,
                        canvasH = ch,
                        refUnit = refUnit,
                        parentLookup = parentLookup,
                        readLiveOverrides = allowLiveOverrides
                    )
                    continue
                }
                val formatted = TextOverlayEngine.formatTextCase(item.text, item.textCase)
                val displayText = formatted.take(eval.visibleCharCount)
                if (displayText.isEmpty()) continue
                val lines = displayText.split("\n")

                val typeface = resolvedTypeface
                val textSizePx = (item.fontSizeSp.coerceIn(14f, 120f) * refUnit * eval.scale).coerceAtLeast(14f)
                val outlineWidthPx = (item.outlineWidthDp.coerceIn(0f, 16f) * refUnit * 1.4f * eval.scale)

                val align = when (item.textAlign) {
                    TextAlignOption.LEFT -> Paint.Align.LEFT
                    TextAlignOption.CENTER -> Paint.Align.CENTER
                    TextAlignOption.RIGHT -> Paint.Align.RIGHT
                }

                fillPaint.reset()
                fillPaint.isAntiAlias = true
                fillPaint.style = Paint.Style.FILL
                fillPaint.typeface = typeface
                fillPaint.textSize = textSizePx
                fillPaint.textAlign = align
                fillPaint.letterSpacing = item.letterSpacingEm.coerceIn(-0.1f, 0.6f)
                fillPaint.isFakeBoldText = item.fontWeight >= 700

                if (eval.blurRadiusPx > 0.6f) {
                    fillPaint.maskFilter = BlurMaskFilter(eval.blurRadiusPx * refUnit, BlurMaskFilter.Blur.NORMAL)
                }

                strokePaint.typeface = typeface
                strokePaint.textSize = textSizePx
                strokePaint.textAlign = align
                strokePaint.letterSpacing = fillPaint.letterSpacing
                strokePaint.isFakeBoldText = fillPaint.isFakeBoldText
                strokePaint.strokeWidth = outlineWidthPx * 2f
                strokePaint.color = applyAlphaToColor(item.outlineColorHex.toInt(), eval.alpha)

                val fm = fillPaint.fontMetrics
                val lineHeight = (fm.descent - fm.ascent) * item.lineHeightMult.coerceIn(0.85f, 2.0f)
                val totalHeight = lineHeight * lines.size
                var maxLineWidth = 0f
                for (line in lines) {
                    val w = fillPaint.measureText(line)
                    if (w > maxLineWidth) maxLineWidth = w
                }

                val finalX = (item.positionX + eval.offsetXNorm).coerceIn(-0.95f, 0.95f)
                val finalY = (item.positionY + eval.offsetYNorm).coerceIn(-0.95f, 0.95f)
                val centerX = ((finalX + 1f) * 0.5f) * cw
                val centerY = ((1f - finalY) * 0.5f) * ch

                canvas.save()
                canvas.translate(centerX, centerY)
                val totalRot = item.rotationDegrees + eval.rotationDeltaDeg
                if (abs(totalRot) > 0.1f) {
                    canvas.rotate(totalRot)
                }

                // 1. Text Bubble OR Background Box / Pill
                val bubble = item.bubblePreset
                if (bubble != com.example.model.TextBubblePreset.NONE) {
                    val padPx = (item.backgroundPaddingDp.coerceIn(8f, 40f) + 8f) * refUnit * eval.scale
                    scratchRect.set(
                        -maxLineWidth * 0.5f - padPx,
                        -totalHeight * 0.5f - padPx * 0.65f,
                        maxLineWidth * 0.5f + padPx,
                        totalHeight * 0.5f + padPx * 0.65f
                    )
                    val rect = scratchRect
                    val bubbleFill = bubbleFillPaint
                    val bubbleStroke = bubbleStrokePaint
                    bubbleStroke.strokeWidth = 3.2f * refUnit * eval.scale
                    when (bubble) {
                        com.example.model.TextBubblePreset.SPEECH_BUBBLE -> {
                            bubbleFill.color = applyAlphaToColor(0xFFFFFFFF.toInt(), eval.alpha * 0.94f)
                            bubbleStroke.color = applyAlphaToColor(0xFF0F172A.toInt(), eval.alpha)
                            val r = 20f * refUnit * eval.scale
                            canvas.drawRoundRect(rect, r, r, bubbleFill)
                            canvas.drawRoundRect(rect, r, r, bubbleStroke)
                            scratchPath.reset()
                            scratchPath.moveTo(-padPx * 0.4f, rect.bottom - 2f)
                            scratchPath.lineTo(-padPx * 0.9f, rect.bottom + padPx * 0.65f)
                            scratchPath.lineTo(padPx * 0.1f, rect.bottom - 2f)
                            scratchPath.close()
                            canvas.drawPath(scratchPath, bubbleFill)
                        }
                        com.example.model.TextBubblePreset.COMIC_CLOUD -> {
                            bubbleFill.color = applyAlphaToColor(0xFFFACC15.toInt(), eval.alpha * 0.96f)
                            bubbleStroke.color = applyAlphaToColor(0xFF090D16.toInt(), eval.alpha)
                            bubbleStroke.strokeWidth = 4.5f * refUnit * eval.scale
                            val r = 26f * refUnit * eval.scale
                            canvas.drawRoundRect(rect, r, r, bubbleFill)
                            canvas.drawRoundRect(rect, r, r, bubbleStroke)
                        }
                        com.example.model.TextBubblePreset.NEON_PILL -> {
                            bubbleFill.color = applyAlphaToColor(0xFF0A0F1E.toInt(), eval.alpha * 0.85f)
                            bubbleStroke.color = applyAlphaToColor(0xFF00E5FF.toInt(), eval.alpha)
                            val r = rect.height() * 0.5f
                            canvas.drawRoundRect(rect, r, r, bubbleFill)
                            canvas.drawRoundRect(rect, r, r, bubbleStroke)
                        }
                        com.example.model.TextBubblePreset.BRUSH_BANNER -> {
                            bubbleFill.color = applyAlphaToColor(0xFFEC4899.toInt(), eval.alpha * 0.90f)
                            val banner = Path().apply {
                                moveTo(rect.left + padPx * 0.25f, rect.top)
                                lineTo(rect.right + padPx * 0.2f, rect.top + 4f * refUnit)
                                lineTo(rect.right - padPx * 0.25f, rect.bottom)
                                lineTo(rect.left - padPx * 0.2f, rect.bottom - 4f * refUnit)
                                close()
                            }
                            canvas.drawPath(banner, bubbleFill)
                        }
                        com.example.model.TextBubblePreset.TAG_BADGE -> {
                            bubbleFill.color = applyAlphaToColor(0xFF2563EB.toInt(), eval.alpha * 0.94f)
                            val r = 10f * refUnit * eval.scale
                            canvas.drawRoundRect(rect, r, r, bubbleFill)
                            bubbleFill.color = applyAlphaToColor(0xFFFFFFFF.toInt(), eval.alpha)
                            canvas.drawCircle(rect.left + padPx * 0.45f, 0f, 4.5f * refUnit * eval.scale, bubbleFill)
                        }
                        com.example.model.TextBubblePreset.CINEMA_BAR -> {
                            bubbleFill.color = applyAlphaToColor(0xFF05070B.toInt(), eval.alpha * 0.86f)
                            canvas.drawRect(rect.left - padPx, rect.top, rect.right + padPx, rect.bottom, bubbleFill)
                            bubbleStroke.color = applyAlphaToColor(0xFFF59E0B.toInt(), eval.alpha * 0.9f)
                            canvas.drawLine(rect.left - padPx, rect.top, rect.right + padPx, rect.top, bubbleStroke)
                            canvas.drawLine(rect.left - padPx, rect.bottom, rect.right + padPx, rect.bottom, bubbleStroke)
                        }
                        com.example.model.TextBubblePreset.RIBBON -> {
                            bubbleFill.color = applyAlphaToColor(0xFF7C3AED.toInt(), eval.alpha * 0.92f)
                            val ribbon = Path().apply {
                                moveTo(rect.left - padPx * 0.4f, rect.top)
                                lineTo(rect.right + padPx * 0.4f, rect.top)
                                lineTo(rect.right, 0f)
                                lineTo(rect.right + padPx * 0.4f, rect.bottom)
                                lineTo(rect.left - padPx * 0.4f, rect.bottom)
                                lineTo(rect.left, 0f)
                                close()
                            }
                            canvas.drawPath(ribbon, bubbleFill)
                        }
                        com.example.model.TextBubblePreset.NONE -> Unit
                    }
                } else {
                    val rawBgAlpha = Color.alpha(item.backgroundColorHex.toInt())
                    if (rawBgAlpha > 4 && item.backgroundOpacity > 0.02f) {
                        val rgbBg = item.backgroundColorHex.toInt() or 0xFF000000.toInt()
                        bgPaint.color = applyAlphaToColor(rgbBg, eval.alpha * item.backgroundOpacity.coerceIn(0f, 1f))
                        val padPx = item.backgroundPaddingDp.coerceIn(2f, 40f) * refUnit * eval.scale
                        val rect = RectF(
                            -maxLineWidth * 0.5f - padPx,
                            -totalHeight * 0.5f - padPx * 0.65f,
                            maxLineWidth * 0.5f + padPx,
                            totalHeight * 0.5f + padPx * 0.65f
                        )
                        val radius = item.backgroundCornerRadiusDp.coerceIn(0f, 48f) * refUnit * eval.scale
                        canvas.drawRoundRect(rect, radius, radius, bgPaint)
                    }
                }

                // 2. Gradient or Solid Fill Shader
                if (item.useGradient) {
                    val c1 = applyAlphaToColor(item.textColorHex.toInt(), eval.alpha)
                    val c2 = applyAlphaToColor(item.gradientEndColorHex.toInt(), eval.alpha)
                    fillPaint.color = Color.WHITE
                    fillPaint.shader = LinearGradient(
                        -maxLineWidth * 0.5f,
                        -totalHeight * 0.5f,
                        maxLineWidth * 0.5f,
                        totalHeight * 0.5f,
                        c1,
                        c2,
                        Shader.TileMode.CLAMP
                    )
                } else {
                    fillPaint.shader = null
                    fillPaint.color = applyAlphaToColor(item.textColorHex.toInt(), eval.alpha)
                }

                // 3. Drop Shadow
                if (item.shadowOpacity > 0.02f) {
                    val shadowColor = applyAlphaToColor(
                        item.shadowColorHex.toInt() or 0xFF000000.toInt(),
                        eval.alpha * item.shadowOpacity.coerceIn(0f, 1f)
                    )
                    fillPaint.setShadowLayer(
                        (item.shadowBlur.coerceIn(0.5f, 30f) * refUnit * eval.scale),
                        item.shadowOffsetX * refUnit * eval.scale,
                        item.shadowOffsetY * refUnit * eval.scale,
                        shadowColor
                    )
                }

                val drawX = when (item.textAlign) {
                    TextAlignOption.LEFT -> -maxLineWidth * 0.5f
                    TextAlignOption.CENTER -> 0f
                    TextAlignOption.RIGHT -> maxLineWidth * 0.5f
                }

                val curveDeg = item.curveDegrees.coerceIn(-120f, 120f)
                val useCurve = abs(curveDeg) >= 4f && lines.size == 1 && maxLineWidth > 10f

                val activeWordIdx = if (item.wordHighlightEnabled) {
                    TextOverlayEngine.activeWordIndex(displayText, localTextMs, item.durationMs)
                } else -1
                if (useCurve) {
                    val line = lines.first()
                    val path = buildCurvedTextPath(maxLineWidth, curveDeg)
                    // Glow pass
                    if (item.glowIntensity > 0.02f) {
                        configureGlowPaint(item, typeface, textSizePx, align, refUnit, eval)
                        canvas.drawTextOnPath(line, path, 0f, 0f, glowPaint)
                    }
                    if (outlineWidthPx > 0.5f) {
                        canvas.drawTextOnPath(line, path, 0f, 0f, strokePaint)
                    }
                    canvas.drawTextOnPath(line, path, 0f, 0f, fillPaint)
                } else if (activeWordIdx >= 0) {
                    val charWordMap = TextOverlayEngine.charToWordIndices(displayText)
                    val savedShader = fillPaint.shader
                    val savedColor = fillPaint.color
                    var baselineY = -totalHeight * 0.5f - fm.ascent + (lineHeight - (fm.descent - fm.ascent)) * 0.5f
                    var globalIdx = 0
                    for (line in lines) {
                        val lineW = fillPaint.measureText(line)
                        var cursorX = when (item.textAlign) {
                            TextAlignOption.LEFT -> -maxLineWidth * 0.5f
                            TextAlignOption.CENTER -> -lineW * 0.5f
                            TextAlignOption.RIGHT -> maxLineWidth * 0.5f - lineW
                        }
                        for (ch in line) {
                            val chStr = ch.toString()
                            val cw = fillPaint.measureText(chStr)
                            val isActiveWord = globalIdx < charWordMap.size && charWordMap[globalIdx] == activeWordIdx
                            globalIdx++
                            canvas.save()
                            canvas.translate(cursorX + cw * 0.5f, baselineY)
                            if (isActiveWord) canvas.scale(1.14f, 1.14f)
                            fillPaint.textAlign = Paint.Align.CENTER
                            strokePaint.textAlign = Paint.Align.CENTER
                            if (item.glowIntensity > 0.02f) {
                                configureGlowPaint(item, typeface, textSizePx, Paint.Align.CENTER, refUnit, eval)
                                canvas.drawText(chStr, 0f, 0f, glowPaint)
                            }
                            if (outlineWidthPx > 0.5f) {
                                canvas.drawText(chStr, 0f, 0f, strokePaint)
                            }
                            if (isActiveWord) {
                                fillPaint.shader = null
                                fillPaint.color = applyAlphaToColor(item.highlightColorHex.toInt() or 0xFF000000.toInt(), eval.alpha)
                            } else {
                                fillPaint.shader = savedShader
                                fillPaint.color = savedColor
                            }
                            canvas.drawText(chStr, 0f, 0f, fillPaint)
                            canvas.restore()
                            cursorX += cw
                        }
                        globalIdx++ // account for '\n'
                        baselineY += lineHeight
                    }
                    fillPaint.textAlign = align
                    strokePaint.textAlign = align
                    fillPaint.shader = savedShader
                    fillPaint.color = savedColor
                } else {
                    var baselineY = -totalHeight * 0.5f - fm.ascent + (lineHeight - (fm.descent - fm.ascent)) * 0.5f
                    for (line in lines) {
                        // Neon Outer Glow pass
                        if (item.glowIntensity > 0.02f) {
                            configureGlowPaint(item, typeface, textSizePx, align, refUnit, eval)
                            canvas.drawText(line, drawX, baselineY, glowPaint)
                        }
                        if (outlineWidthPx > 0.5f) {
                            canvas.drawText(line, drawX, baselineY, strokePaint)
                        }
                        canvas.drawText(line, drawX, baselineY, fillPaint)
                        baselineY += lineHeight
                    }
                }
                canvas.restore()
            }

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        }

        private fun configureGlowPaint(
            item: TextOverlayItem,
            typeface: Typeface,
            textSizePx: Float,
            align: Paint.Align,
            refUnit: Float,
            eval: EvaluatedTextOverlayState
        ) {
            glowPaint.typeface = typeface
            glowPaint.textSize = textSizePx
            glowPaint.textAlign = align
            glowPaint.letterSpacing = fillPaint.letterSpacing
            glowPaint.isFakeBoldText = fillPaint.isFakeBoldText
            glowPaint.strokeWidth = (4f + item.glowIntensity * 14f) * refUnit * eval.scale
            val glowColor = item.glowColorHex.toInt() or 0xFF000000.toInt()
            glowPaint.color = applyAlphaToColor(glowColor, eval.alpha * item.glowIntensity.coerceIn(0f, 1f) * 0.78f)
            glowPaint.maskFilter = BlurMaskFilter(
                (6f + item.glowIntensity * 22f) * refUnit * eval.scale,
                BlurMaskFilter.Blur.NORMAL
            )
        }

        private fun buildCurvedTextPath(textWidth: Float, curveDegrees: Float): Path {
            val path = Path()
            val sweepRad = Math.toRadians(abs(curveDegrees).toDouble()).toFloat().coerceAtLeast(0.05f)
            val radius = (textWidth / sweepRad).coerceIn(textWidth * 0.35f, textWidth * 8f)
            val halfSweep = abs(curveDegrees) * 0.5f
            if (curveDegrees > 0f) {
                // Arch upward (rainbow curve)
                val oval = RectF(-radius, 0f, radius, radius * 2f)
                path.addArc(oval, -90f - halfSweep, abs(curveDegrees))
            } else {
                // Curve downward (smile curve)
                val oval = RectF(-radius, -radius * 2f, radius, 0f)
                path.addArc(oval, 90f + halfSweep, -abs(curveDegrees))
            }
            return path
        }

        private fun applyAlphaToColor(argb: Int, alphaMultiplier: Float): Int {
            val baseAlpha = Color.alpha(argb)
            val outAlpha = (baseAlpha * alphaMultiplier.coerceIn(0f, 1f)).roundToInt().coerceIn(0, 255)
            return Color.argb(outAlpha, Color.red(argb), Color.green(argb), Color.blue(argb))
        }

        override fun release() {
            runCatching { super.release() }
            glProgram.deleteSafely()
            if (overlayTexId != 0) {
                runCatching { GLES20.glDeleteTextures(1, intArrayOf(overlayTexId), 0) }
                overlayTexId = 0
            }
            overlayBitmap?.takeIf { !it.isRecycled }?.recycle()
            overlayBitmap = null
            overlayCanvas = null
        }
    }

    private companion object {
        const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            attribute vec4 aTexSamplingCoord;
            varying vec2 vTexSamplingCoord;
            void main() {
              gl_Position = aFramePosition;
              vTexSamplingCoord = aTexSamplingCoord.xy;
            }
        """

        const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform sampler2D uOverlaySampler;
            uniform int uHasOverlay;
            uniform int uBlendMode;
            varying vec2 vTexSamplingCoord;

            vec3 blendOverlay(vec3 base, vec3 blend) {
              return mix(2.0 * base * blend, 1.0 - 2.0 * (1.0 - base) * (1.0 - blend), step(0.5, base));
            }

            void main() {
              vec4 baseColor = texture2D(uTexSampler, vTexSamplingCoord);
              if (uHasOverlay == 0) {
                gl_FragColor = baseColor;
                return;
              }
              vec2 bmpUv = vec2(vTexSamplingCoord.x, 1.0 - vTexSamplingCoord.y);
              vec4 ov = texture2D(uOverlaySampler, bmpUv);
              if (ov.a <= 0.005) {
                gl_FragColor = baseColor;
                return;
              }
              vec3 ovRgb = clamp(ov.rgb / max(ov.a, 0.001), 0.0, 1.0);
              vec3 modeRgb = ovRgb;
              if (uBlendMode == 1) {
                modeRgb = blendOverlay(baseColor.rgb, ovRgb);
              } else if (uBlendMode == 2) {
                modeRgb = 1.0 - (1.0 - baseColor.rgb) * (1.0 - ovRgb);
              } else if (uBlendMode == 3) {
                modeRgb = baseColor.rgb * ovRgb;
              } else if (uBlendMode == 4) {
                modeRgb = min(baseColor.rgb + ovRgb, vec3(1.0));
              }
              vec3 blended = mix(baseColor.rgb, modeRgb, ov.a);
              gl_FragColor = vec4(blended, baseColor.a);
            }
        """
    }
}
