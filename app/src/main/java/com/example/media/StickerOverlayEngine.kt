package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.opengl.GLES20
import android.opengl.GLUtils
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.model.StickerAnimPreset
import com.example.model.StickerKeyframe
import com.example.model.StickerOverlayItem
import com.example.model.StickerPreset
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

data class EvaluatedStickerState(
    val isVisible: Boolean,
    val posX: Float = 0f,
    val posY: Float = 0f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val alpha: Float = 1f
)

/**
 * Pure JVM-testable evaluator for Sticker overlays:
 * - Smooth keyframe interpolation (Position X/Y, Scale, Rotation) over time
 * - In, Out, and Loop animations with adjustable animationSpeed
 */
object StickerOverlayEngine {

    fun evaluateAt(item: StickerOverlayItem, timelineTimeMs: Long): EvaluatedStickerState {
        if (item.isHidden) return EvaluatedStickerState(isVisible = false, alpha = 0f)
        val start = item.startTimeMs.coerceAtLeast(0L)
        val duration = item.durationMs.coerceAtLeast(400L)
        val end = start + duration
        if (timelineTimeMs < start || timelineTimeMs > end) {
            return EvaluatedStickerState(isVisible = false, alpha = 0f)
        }

        val localMs = timelineTimeMs - start
        val speed = item.animationSpeed.coerceIn(0.35f, 2.5f)

        // 1. Keyframe interpolation (smooth ease-in-out between adjacent keyframes)
        var posX = item.positionX
        var posY = item.positionY
        var scale = item.scale
        var rotDeg = item.rotationDegrees

        val sortedKfs = item.keyframes.sortedBy { it.timeMs }
        if (sortedKfs.isNotEmpty()) {
            val first = sortedKfs.first()
            val last = sortedKfs.last()
            when {
                localMs <= first.timeMs -> {
                    posX = first.positionX
                    posY = first.positionY
                    scale = first.scale
                    rotDeg = first.rotationDegrees
                }
                localMs >= last.timeMs -> {
                    posX = last.positionX
                    posY = last.positionY
                    scale = last.scale
                    rotDeg = last.rotationDegrees
                }
                else -> {
                    for (i in 0 until sortedKfs.lastIndex) {
                        val a = sortedKfs[i]
                        val b = sortedKfs[i + 1]
                        if (localMs in a.timeMs..b.timeMs) {
                            val span = (b.timeMs - a.timeMs).coerceAtLeast(1L).toFloat()
                            val raw = ((localMs - a.timeMs) / span).coerceIn(0f, 1f)
                            val t = raw * raw * (3f - 2f * raw) // smoothstep
                            posX = a.positionX + (b.positionX - a.positionX) * t
                            posY = a.positionY + (b.positionY - a.positionY) * t
                            scale = a.scale + (b.scale - a.scale) * t
                            rotDeg = a.rotationDegrees + (b.rotationDegrees - a.rotationDegrees) * t
                            break
                        }
                    }
                }
            }
        }

        var alpha = item.opacity.coerceIn(0f, 1f)
        val animDur = (420f / speed).toLong().coerceIn(140L, (duration / 2L).coerceAtLeast(140L))

        // 2. Entry animation (keep a visible floor on frame 0 so paused newly-placed stickers are never invisible)
        if (item.inAnimation != StickerAnimPreset.NONE && localMs < animDur) {
            val raw = (localMs.toFloat() / animDur).coerceIn(0f, 1f)
            val eased = 1f - (1f - raw) * (1f - raw) * (1f - raw)
            when (item.inAnimation) {
                StickerAnimPreset.POP_IN -> {
                    alpha *= (0.55f + raw * 0.90f).coerceIn(0f, 1f)
                    scale *= (0.48f + 0.52f * eased + 0.14f * sin(raw * PI).toFloat())
                }
                StickerAnimPreset.FADE -> alpha *= (0.35f + 0.65f * eased)
                StickerAnimPreset.SLIDE_UP -> {
                    alpha *= (0.45f + 0.55f * eased)
                    posY -= (1f - eased) * 0.22f
                }
                StickerAnimPreset.SPIN -> {
                    alpha *= (0.45f + 0.55f * eased)
                    rotDeg -= (1f - eased) * 180f
                    scale *= (0.55f + 0.45f * eased)
                }
                StickerAnimPreset.BOUNCE -> {
                    alpha *= (0.50f + 0.50f * eased)
                    posY += abs(sin(raw * PI * 2.0)).toFloat() * (1f - raw) * 0.18f
                }
                else -> alpha *= (0.45f + 0.55f * eased)
            }
        }

        // 3. Loop animation (explicit loopAnimation OR animatedMotion style)
        val effectiveLoop = when {
            item.loopAnimation != StickerAnimPreset.NONE -> item.loopAnimation
            item.animatedMotion == com.example.model.AnimatedStickerMotion.BOUNCE -> StickerAnimPreset.BOUNCE
            item.animatedMotion == com.example.model.AnimatedStickerMotion.PULSE -> StickerAnimPreset.PULSE
            item.animatedMotion == com.example.model.AnimatedStickerMotion.FLOAT -> StickerAnimPreset.FLOAT
            item.animatedMotion == com.example.model.AnimatedStickerMotion.SPIN -> StickerAnimPreset.SPIN
            item.animatedMotion == com.example.model.AnimatedStickerMotion.WIGGLE -> StickerAnimPreset.WIGGLE
            else -> StickerAnimPreset.NONE
        }
        if (effectiveLoop != StickerAnimPreset.NONE) {
            val sec = (localMs / 1000.0) * speed
            when (effectiveLoop) {
                StickerAnimPreset.PULSE -> scale *= (1f + 0.10f * sin(sec * 2.0 * PI * 1.4).toFloat())
                StickerAnimPreset.FLOAT -> posY += 0.035f * sin(sec * 2.0 * PI * 0.9).toFloat()
                StickerAnimPreset.WIGGLE -> rotDeg += 10f * sin(sec * 2.0 * PI * 2.4).toFloat()
                StickerAnimPreset.SPIN -> rotDeg += ((sec * 120.0) % 360.0).toFloat()
                StickerAnimPreset.BOUNCE -> posY += abs(sin(sec * PI * 2.2)).toFloat() * 0.055f
                else -> Unit
            }
        }

        // 4. Exit animation
        val exitStart = (duration - animDur).coerceAtLeast(0L)
        if (item.outAnimation != StickerAnimPreset.NONE && localMs > exitStart) {
            val raw = ((localMs - exitStart).toFloat() / animDur).coerceIn(0f, 1f)
            val eased = raw * raw * raw
            when (item.outAnimation) {
                StickerAnimPreset.FADE -> alpha *= (1f - eased)
                StickerAnimPreset.POP_IN -> {
                    alpha *= (1f - eased)
                    scale *= (1f - eased * 0.65f).coerceAtLeast(0.2f)
                }
                StickerAnimPreset.SLIDE_UP -> {
                    alpha *= (1f - eased)
                    posY += eased * 0.25f
                }
                StickerAnimPreset.SPIN -> {
                    alpha *= (1f - eased)
                    rotDeg += eased * 180f
                }
                else -> alpha *= (1f - eased)
            }
        }

        return EvaluatedStickerState(
            isVisible = alpha > 0.01f,
            posX = posX.coerceIn(-0.95f, 0.95f),
            posY = posY.coerceIn(-0.95f, 0.95f),
            scale = scale.coerceIn(0.15f, 3.2f),
            rotationDeg = rotDeg,
            alpha = alpha.coerceIn(0f, 1f)
        )
    }

    fun upsertKeyframe(
        existing: List<StickerKeyframe>,
        timeMs: Long,
        posX: Float,
        posY: Float,
        scale: Float,
        rotationDeg: Float,
        mergeThresholdMs: Long = 120L
    ): List<StickerKeyframe> {
        val clampedMs = timeMs.coerceAtLeast(0L)
        val filtered = existing.filter { abs(it.timeMs - clampedMs) > mergeThresholdMs }
        return (filtered + StickerKeyframe(
            timeMs = clampedMs,
            positionX = posX,
            positionY = posY,
            scale = scale,
            rotationDegrees = rotationDeg
        )).sortedBy { it.timeMs }
    }
}

/**
 * Shared vector sticker renderer used identically in GPU Media3 preview/export,
 * live interactive canvas drag preview, and Stickers Studio catalog thumbnails.
 * Uses pure Android Canvas vector paths so every sticker renders crisply on all devices
 * without relying on missing system emoji glyphs.
 */
object StickerVectorDrawer {

    fun drawPreset(
        canvas: Canvas,
        preset: StickerPreset,
        unit: Float,
        timeMs: Long,
        alpha: Float,
        isThumbnail: Boolean = false
    ) {
        val aInt = (alpha * 255f).roundToInt().coerceIn(0, 255)
        if (aInt <= 1) return
        val sec = timeMs / 1000.0
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }

        when (preset) {
            StickerPreset.SUBSCRIBE_PILL -> {
                val rect = RectF(-unit * 1.18f, -unit * 0.40f, unit * 1.18f, unit * 0.40f)
                paint.color = Color.argb(aInt, 229, 9, 20)
                canvas.drawRoundRect(rect, unit * 0.22f, unit * 0.22f, paint)
                strokePaint.color = Color.argb((aInt * 0.45f).roundToInt(), 255, 255, 255)
                strokePaint.strokeWidth = unit * 0.04f
                canvas.drawRoundRect(rect, unit * 0.22f, unit * 0.22f, strokePaint)
                // Crisp vector Play triangle
                paint.color = Color.argb(aInt, 255, 255, 255)
                val tri = Path().apply {
                    moveTo(-unit * 0.90f, -unit * 0.16f)
                    lineTo(-unit * 0.90f, unit * 0.16f)
                    lineTo(-unit * 0.62f, 0f)
                    close()
                }
                canvas.drawPath(tri, paint)
                textPaint.color = Color.argb(aInt, 255, 255, 255)
                textPaint.textSize = unit * 0.31f
                canvas.drawText("SUBSCRIBE", unit * 0.18f, unit * 0.11f, textPaint)
            }
            StickerPreset.LIKE_THUMBS_UP -> {
                paint.color = Color.argb(aInt, 0, 200, 255)
                canvas.drawCircle(0f, 0f, unit * 0.62f, paint)
                strokePaint.color = Color.argb(aInt, 255, 255, 255)
                strokePaint.strokeWidth = unit * 0.06f
                canvas.drawCircle(0f, 0f, unit * 0.56f, strokePaint)
                // Vector Thumbs-Up Silhouette
                paint.color = Color.argb(aInt, 255, 255, 255)
                canvas.drawRoundRect(
                    RectF(-unit * 0.34f, -unit * 0.06f, -unit * 0.14f, unit * 0.32f),
                    unit * 0.06f, unit * 0.06f, paint
                )
                val hand = Path().apply {
                    moveTo(-unit * 0.10f, -unit * 0.06f)
                    lineTo(unit * 0.04f, -unit * 0.34f)
                    quadTo(unit * 0.16f, -unit * 0.36f, unit * 0.14f, -unit * 0.10f)
                    lineTo(unit * 0.34f, -unit * 0.10f)
                    quadTo(unit * 0.42f, -unit * 0.08f, unit * 0.36f, unit * 0.24f)
                    quadTo(unit * 0.32f, unit * 0.32f, unit * 0.18f, unit * 0.32f)
                    lineTo(-unit * 0.10f, unit * 0.32f)
                    close()
                }
                canvas.drawPath(hand, paint)
            }
            StickerPreset.BELL_NOTIFY -> {
                val rect = RectF(-unit * 1.02f, -unit * 0.36f, unit * 1.02f, unit * 0.36f)
                paint.color = Color.argb(aInt, 250, 204, 21)
                canvas.drawRoundRect(rect, unit * 0.34f, unit * 0.34f, paint)
                // Vector Bell Icon on left
                paint.color = Color.argb(aInt, 15, 23, 42)
                val bx = -unit * 0.62f
                val bell = Path().apply {
                    moveTo(bx, -unit * 0.20f)
                    quadTo(bx + unit * 0.18f, -unit * 0.18f, bx + unit * 0.18f, unit * 0.06f)
                    lineTo(bx + unit * 0.23f, unit * 0.14f)
                    lineTo(bx - unit * 0.23f, unit * 0.14f)
                    lineTo(bx - unit * 0.18f, unit * 0.06f)
                    quadTo(bx - unit * 0.18f, -unit * 0.18f, bx, -unit * 0.20f)
                    close()
                }
                canvas.drawPath(bell, paint)
                canvas.drawCircle(bx, unit * 0.20f, unit * 0.06f, paint)
                textPaint.color = Color.argb(aInt, 15, 23, 42)
                textPaint.textSize = unit * 0.31f
                canvas.drawText("NOTIFY", unit * 0.20f, unit * 0.11f, textPaint)
            }
            StickerPreset.SOCIAL_HANDLE -> {
                val rect = RectF(-unit * 1.25f, -unit * 0.36f, unit * 1.25f, unit * 0.36f)
                paint.color = Color.argb((aInt * 0.90f).roundToInt(), 15, 23, 42)
                canvas.drawRoundRect(rect, unit * 0.34f, unit * 0.34f, paint)
                strokePaint.color = Color.argb(aInt, 0, 229, 255)
                strokePaint.strokeWidth = unit * 0.06f
                canvas.drawRoundRect(rect, unit * 0.34f, unit * 0.34f, strokePaint)
                textPaint.color = Color.argb(aInt, 255, 255, 255)
                textPaint.textSize = unit * 0.32f
                canvas.drawText("@CreateEdit", 0f, unit * 0.11f, textPaint)
            }
            StickerPreset.SHARE_BADGE -> {
                val rect = RectF(-unit * 0.96f, -unit * 0.36f, unit * 0.96f, unit * 0.36f)
                paint.color = Color.argb(aInt, 16, 185, 129)
                canvas.drawRoundRect(rect, unit * 0.22f, unit * 0.22f, paint)
                textPaint.color = Color.argb(aInt, 255, 255, 255)
                textPaint.textSize = unit * 0.31f
                canvas.drawText("SHARE", -unit * 0.16f, unit * 0.11f, textPaint)
                // Vector Share Arrow
                strokePaint.color = Color.argb(aInt, 255, 255, 255)
                strokePaint.strokeWidth = unit * 0.07f
                canvas.drawLine(unit * 0.44f, unit * 0.12f, unit * 0.72f, -unit * 0.12f, strokePaint)
                canvas.drawLine(unit * 0.72f, -unit * 0.12f, unit * 0.50f, -unit * 0.14f, strokePaint)
                canvas.drawLine(unit * 0.72f, -unit * 0.12f, unit * 0.70f, unit * 0.08f, strokePaint)
            }
            StickerPreset.HAND_ARROW -> {
                strokePaint.color = Color.argb((aInt * 0.35f).roundToInt(), 0, 229, 255)
                strokePaint.strokeWidth = unit * 0.22f
                val p = Path().apply {
                    moveTo(-unit * 0.80f, unit * 0.35f)
                    quadTo(-unit * 0.10f, -unit * 0.48f, unit * 0.74f, -unit * 0.08f)
                }
                canvas.drawPath(p, strokePaint)
                strokePaint.color = Color.argb(aInt, 0, 229, 255)
                strokePaint.strokeWidth = unit * 0.12f
                canvas.drawPath(p, strokePaint)
                canvas.drawLine(unit * 0.74f, -unit * 0.08f, unit * 0.36f, -unit * 0.38f, strokePaint)
                canvas.drawLine(unit * 0.74f, -unit * 0.08f, unit * 0.44f, unit * 0.28f, strokePaint)
            }
            StickerPreset.NEON_CIRCLE -> {
                val oval = RectF(-unit * 0.82f, -unit * 0.56f, unit * 0.82f, unit * 0.56f)
                strokePaint.color = Color.argb((aInt * 0.35f).roundToInt(), 250, 204, 21)
                strokePaint.strokeWidth = unit * 0.20f
                canvas.drawOval(oval, strokePaint)
                strokePaint.color = Color.argb(aInt, 250, 204, 21)
                strokePaint.strokeWidth = unit * 0.10f
                canvas.drawOval(oval, strokePaint)
            }
            StickerPreset.CALLOUT_RING -> {
                val pulse = if (isThumbnail) 1.0f else (0.90f + 0.12f * sin(sec * 5.0).toFloat())
                val sweep = if (isThumbnail) 270f else ((sec * 140.0) % 360.0).toFloat()
                val outer = RectF(-unit * 0.78f * pulse, -unit * 0.78f * pulse, unit * 0.78f * pulse, unit * 0.78f * pulse)
                strokePaint.color = Color.argb((aInt * 0.30f).roundToInt(), 0, 229, 255)
                strokePaint.strokeWidth = unit * 0.14f
                canvas.drawOval(outer, strokePaint)
                strokePaint.color = Color.argb(aInt, 0, 229, 255)
                strokePaint.strokeWidth = unit * 0.08f
                canvas.drawArc(outer, sweep, 250f, false, strokePaint)
                // Callout pointer line + tag
                strokePaint.color = Color.argb(aInt, 255, 255, 255)
                strokePaint.strokeWidth = unit * 0.055f
                canvas.drawLine(unit * 0.55f, -unit * 0.55f, unit * 0.96f, -unit * 0.82f, strokePaint)
                canvas.drawLine(unit * 0.96f, -unit * 0.82f, unit * 1.25f, -unit * 0.82f, strokePaint)
                paint.color = Color.argb(aInt, 0, 229, 255)
                canvas.drawCircle(0f, 0f, unit * 0.12f, paint)
            }
            StickerPreset.PROGRESS_BAR -> {
                val track = RectF(-unit * 1.25f, -unit * 0.16f, unit * 1.25f, unit * 0.16f)
                paint.color = Color.argb((aInt * 0.55f).roundToInt(), 15, 23, 42)
                canvas.drawRoundRect(track, unit * 0.16f, unit * 0.16f, paint)
                val fillFrac = if (isThumbnail) 0.72f else ((sec * 0.35) % 1.0).toFloat().coerceIn(0.08f, 1.0f)
                val fillRight = -unit * 1.25f + (unit * 2.50f * fillFrac)
                paint.color = Color.argb(aInt, 0, 229, 255)
                canvas.drawRoundRect(RectF(-unit * 1.25f, -unit * 0.16f, fillRight, unit * 0.16f), unit * 0.16f, unit * 0.16f, paint)
                strokePaint.color = Color.argb((aInt * 0.8f).roundToInt(), 255, 255, 255)
                strokePaint.strokeWidth = unit * 0.04f
                canvas.drawRoundRect(track, unit * 0.16f, unit * 0.16f, strokePaint)
            }
            StickerPreset.LOWER_THIRD_BAR -> {
                val bg = RectF(-unit * 1.32f, -unit * 0.36f, unit * 1.32f, unit * 0.36f)
                paint.color = Color.argb((aInt * 0.88f).roundToInt(), 12, 18, 28)
                canvas.drawRoundRect(bg, unit * 0.12f, unit * 0.12f, paint)
                paint.color = Color.argb(aInt, 0, 229, 255)
                canvas.drawRoundRect(RectF(-unit * 1.32f, -unit * 0.36f, -unit * 1.12f, unit * 0.36f), unit * 0.08f, unit * 0.08f, paint)
                textPaint.color = Color.argb(aInt, 255, 255, 255)
                textPaint.textSize = unit * 0.28f
                canvas.drawText("PRO STUDIO", unit * 0.08f, unit * 0.02f, textPaint)
                textPaint.color = Color.argb((aInt * 0.8f).roundToInt(), 148, 163, 184)
                textPaint.textSize = unit * 0.17f
                canvas.drawText("CREATOR SERIES", unit * 0.08f, unit * 0.24f, textPaint)
            }
            StickerPreset.NEON_TRIANGLE -> {
                val tri = Path().apply {
                    moveTo(0f, -unit * 0.76f)
                    lineTo(unit * 0.74f, unit * 0.56f)
                    lineTo(-unit * 0.74f, unit * 0.56f)
                    close()
                }
                strokePaint.color = Color.argb((aInt * 0.35f).roundToInt(), 236, 72, 153)
                strokePaint.strokeWidth = unit * 0.20f
                canvas.drawPath(tri, strokePaint)
                strokePaint.color = Color.argb(aInt, 236, 72, 153)
                strokePaint.strokeWidth = unit * 0.09f
                canvas.drawPath(tri, strokePaint)
            }
            StickerPreset.ACCENT_UNDERLINE -> {
                val p = Path().apply {
                    moveTo(-unit * 1.10f, unit * 0.10f)
                    quadTo(0f, -unit * 0.22f, unit * 1.10f, unit * 0.06f)
                }
                strokePaint.color = Color.argb((aInt * 0.35f).roundToInt(), 244, 63, 94)
                strokePaint.strokeWidth = unit * 0.24f
                canvas.drawPath(p, strokePaint)
                strokePaint.color = Color.argb(aInt, 244, 63, 94)
                strokePaint.strokeWidth = unit * 0.13f
                canvas.drawPath(p, strokePaint)
            }
            StickerPreset.HIGHLIGHT_BOX -> {
                val r = RectF(-unit * 0.95f, -unit * 0.55f, unit * 0.95f, unit * 0.55f)
                paint.color = Color.argb((aInt * 0.24f).roundToInt(), 0, 229, 255)
                canvas.drawRoundRect(r, unit * 0.12f, unit * 0.12f, paint)
                strokePaint.color = Color.argb(aInt, 0, 229, 255)
                strokePaint.strokeWidth = unit * 0.08f
                canvas.drawRoundRect(r, unit * 0.12f, unit * 0.12f, strokePaint)
            }
            StickerPreset.SPEECH_BUBBLE -> {
                val r = RectF(-unit * 0.92f, -unit * 0.56f, unit * 0.92f, unit * 0.34f)
                paint.color = Color.argb(aInt, 255, 255, 255)
                canvas.drawRoundRect(r, unit * 0.26f, unit * 0.26f, paint)
                val tail = Path().apply {
                    moveTo(-unit * 0.20f, unit * 0.30f)
                    lineTo(-unit * 0.45f, unit * 0.72f)
                    lineTo(unit * 0.16f, unit * 0.30f)
                    close()
                }
                canvas.drawPath(tail, paint)
                strokePaint.color = Color.argb(aInt, 15, 23, 42)
                strokePaint.strokeWidth = unit * 0.06f
                canvas.drawRoundRect(r, unit * 0.26f, unit * 0.26f, strokePaint)
                textPaint.color = Color.argb(aInt, 18, 18, 18)
                textPaint.textSize = unit * 0.34f
                canvas.drawText("WOW!", 0f, unit * 0.02f, textPaint)
            }
            StickerPreset.VFX_FIRE, StickerPreset.EMOJI_FIRE -> {
                val flicker = 1f + 0.10f * sin(sec * 14.0).toFloat()
                paint.color = Color.argb(aInt, 239, 68, 68)
                val outer = Path().apply {
                    moveTo(0f, -unit * 0.90f * flicker)
                    quadTo(unit * 0.72f, -unit * 0.12f, unit * 0.48f, unit * 0.58f)
                    quadTo(0f, unit * 0.84f, -unit * 0.48f, unit * 0.58f)
                    quadTo(-unit * 0.72f, -unit * 0.12f, 0f, -unit * 0.90f * flicker)
                    close()
                }
                canvas.drawPath(outer, paint)
                paint.color = Color.argb(aInt, 249, 115, 22)
                val mid = Path().apply {
                    moveTo(0f, -unit * 0.56f * flicker)
                    quadTo(unit * 0.46f, 0f, unit * 0.30f, unit * 0.50f)
                    quadTo(0f, unit * 0.68f, -unit * 0.30f, unit * 0.50f)
                    quadTo(-unit * 0.46f, 0f, 0f, -unit * 0.56f * flicker)
                    close()
                }
                canvas.drawPath(mid, paint)
                paint.color = Color.argb(aInt, 254, 240, 138)
                canvas.drawCircle(0f, unit * 0.24f, unit * 0.24f * flicker, paint)
            }
            StickerPreset.VFX_LIGHTNING -> {
                val bolt = Path().apply {
                    moveTo(unit * 0.18f, -unit * 0.86f)
                    lineTo(-unit * 0.46f, unit * 0.06f)
                    lineTo(unit * 0.02f, unit * 0.06f)
                    lineTo(-unit * 0.22f, unit * 0.86f)
                    lineTo(unit * 0.46f, -unit * 0.10f)
                    lineTo(0f, -unit * 0.10f)
                    close()
                }
                paint.color = Color.argb(aInt, 250, 204, 21)
                canvas.drawPath(bolt, paint)
                strokePaint.color = Color.argb(aInt, 255, 255, 255)
                strokePaint.strokeWidth = unit * 0.05f
                canvas.drawPath(bolt, strokePaint)
            }
            StickerPreset.VFX_SPARKLES -> {
                val pulse = 0.85f + 0.18f * sin(sec * 8.0).toFloat()
                paint.color = Color.argb(aInt, 254, 240, 138)
                drawStar4(canvas, 0f, 0f, unit * 0.74f * pulse, paint)
                paint.color = Color.argb(aInt, 0, 229, 255)
                drawStar4(canvas, unit * 0.56f, -unit * 0.44f, unit * 0.36f * pulse, paint)
                paint.color = Color.argb(aInt, 236, 72, 153)
                drawStar4(canvas, -unit * 0.52f, unit * 0.42f, unit * 0.30f * pulse, paint)
            }
            StickerPreset.VFX_SMOKE -> {
                paint.color = Color.argb((aInt * 0.78f).roundToInt(), 226, 232, 240)
                canvas.drawCircle(-unit * 0.36f, unit * 0.12f, unit * 0.38f, paint)
                canvas.drawCircle(unit * 0.34f, unit * 0.14f, unit * 0.34f, paint)
                paint.color = Color.argb((aInt * 0.90f).roundToInt(), 248, 250, 252)
                canvas.drawCircle(0f, -unit * 0.16f, unit * 0.46f, paint)
            }
            StickerPreset.VFX_EXPLOSION -> {
                val burst = Path()
                val pts = 12
                for (i in 0 until pts) {
                    val ang = (i.toDouble() / pts) * 2.0 * PI
                    val rad = if (i % 2 == 0) unit * 0.92f else unit * 0.52f
                    val px = (cos(ang) * rad).toFloat()
                    val py = (sin(ang) * rad).toFloat()
                    if (i == 0) burst.moveTo(px, py) else burst.lineTo(px, py)
                }
                burst.close()
                paint.color = Color.argb(aInt, 239, 68, 68)
                canvas.drawPath(burst, paint)
                strokePaint.color = Color.argb(aInt, 250, 204, 21)
                strokePaint.strokeWidth = unit * 0.06f
                canvas.drawPath(burst, strokePaint)
                textPaint.color = Color.argb(aInt, 254, 240, 138)
                textPaint.textSize = unit * 0.35f
                canvas.drawText("BOOM!", 0f, unit * 0.13f, textPaint)
            }
            StickerPreset.VFX_HEARTS -> {
                paint.color = Color.argb(aInt, 244, 63, 94)
                drawVectorHeart(canvas, 0f, unit * 0.08f, unit * 0.56f, paint)
                paint.color = Color.argb(aInt, 236, 72, 153)
                drawVectorHeart(canvas, unit * 0.52f, -unit * 0.38f, unit * 0.30f, paint)
                paint.color = Color.argb(aInt, 251, 113, 133)
                drawVectorHeart(canvas, -unit * 0.50f, -unit * 0.24f, unit * 0.24f, paint)
            }
            StickerPreset.CINEMA_REC -> {
                val blink = isThumbnail || ((timeMs / 500L) % 2L) == 0L
                val r = RectF(-unit * 0.88f, -unit * 0.34f, unit * 0.88f, unit * 0.34f)
                paint.color = Color.argb((aInt * 0.82f).roundToInt(), 10, 14, 22)
                canvas.drawRoundRect(r, unit * 0.14f, unit * 0.14f, paint)
                strokePaint.color = Color.argb((aInt * 0.5f).roundToInt(), 239, 68, 68)
                strokePaint.strokeWidth = unit * 0.04f
                canvas.drawRoundRect(r, unit * 0.14f, unit * 0.14f, strokePaint)
                if (blink) {
                    paint.color = Color.argb(aInt, 239, 68, 68)
                    canvas.drawCircle(-unit * 0.46f, 0f, unit * 0.15f, paint)
                }
                textPaint.color = Color.argb(aInt, 255, 255, 255)
                textPaint.textSize = unit * 0.34f
                canvas.drawText("REC", unit * 0.18f, unit * 0.12f, textPaint)
            }
            StickerPreset.CINEMA_TIMECODE -> {
                val totalSec = timeMs / 1000L
                val mins = totalSec / 60L
                val secs = totalSec % 60L
                val frames = ((timeMs % 1000L) * 30L) / 1000L
                val tc = String.format(Locale.US, "%02d:%02d:%02d", mins, secs, frames)
                val r = RectF(-unit * 1.12f, -unit * 0.32f, unit * 1.12f, unit * 0.32f)
                paint.color = Color.argb((aInt * 0.85f).roundToInt(), 8, 12, 18)
                canvas.drawRoundRect(r, unit * 0.10f, unit * 0.10f, paint)
                strokePaint.color = Color.argb(aInt, 0, 229, 255)
                strokePaint.strokeWidth = unit * 0.04f
                canvas.drawRoundRect(r, unit * 0.10f, unit * 0.10f, strokePaint)
                textPaint.color = Color.argb(aInt, 0, 229, 255)
                textPaint.textSize = unit * 0.30f
                canvas.drawText("TC $tc", 0f, unit * 0.10f, textPaint)
            }
            StickerPreset.CINEMA_BARS -> {
                val frame = RectF(-unit * 1.0f, -unit * 0.65f, unit * 1.0f, unit * 0.65f)
                paint.color = Color.argb(aInt, 30, 41, 59)
                canvas.drawRoundRect(frame, unit * 0.10f, unit * 0.10f, paint)
                paint.color = Color.argb(aInt, 0, 0, 0)
                canvas.drawRect(-unit * 1.0f, -unit * 0.65f, unit * 1.0f, -unit * 0.36f, paint)
                canvas.drawRect(-unit * 1.0f, unit * 0.36f, unit * 1.0f, unit * 0.65f, paint)
                textPaint.color = Color.argb(aInt, 226, 232, 240)
                textPaint.textSize = unit * 0.28f
                canvas.drawText("2.35:1", 0f, unit * 0.10f, textPaint)
            }
            StickerPreset.CINEMA_SCRATCH -> {
                val frame = RectF(-unit * 0.95f, -unit * 0.62f, unit * 0.95f, unit * 0.62f)
                paint.color = Color.argb((aInt * 0.65f).roundToInt(), 58, 43, 28)
                canvas.drawRoundRect(frame, unit * 0.10f, unit * 0.10f, paint)
                strokePaint.color = Color.argb(aInt, 254, 243, 199)
                strokePaint.strokeWidth = unit * 0.045f
                canvas.drawLine(-unit * 0.32f, -unit * 0.56f, -unit * 0.32f, unit * 0.56f, strokePaint)
                canvas.drawLine(unit * 0.44f, -unit * 0.56f, unit * 0.44f, unit * 0.56f, strokePaint)
                paint.color = Color.argb(aInt, 255, 255, 255)
                canvas.drawCircle(-unit * 0.62f, -unit * 0.20f, unit * 0.06f, paint)
                canvas.drawCircle(unit * 0.14f, unit * 0.26f, unit * 0.05f, paint)
                canvas.drawCircle(unit * 0.68f, -unit * 0.12f, unit * 0.04f, paint)
            }
            StickerPreset.EMOJI_100 -> {
                textPaint.color = Color.argb(aInt, 239, 68, 68)
                textPaint.textSize = unit * 0.72f
                canvas.drawText("100", 0f, unit * 0.12f, textPaint)
                strokePaint.color = Color.argb(aInt, 239, 68, 68)
                strokePaint.strokeWidth = unit * 0.10f
                canvas.drawLine(-unit * 0.62f, unit * 0.30f, unit * 0.62f, unit * 0.22f, strokePaint)
                canvas.drawLine(-unit * 0.56f, unit * 0.48f, unit * 0.56f, unit * 0.40f, strokePaint)
            }
            StickerPreset.EMOJI_MIND_BLOWN -> {
                // Colorful explosion puff on top of expressive face
                paint.color = Color.argb(aInt, 249, 115, 22)
                canvas.drawCircle(-unit * 0.28f, -unit * 0.44f, unit * 0.26f, paint)
                paint.color = Color.argb(aInt, 239, 68, 68)
                canvas.drawCircle(unit * 0.28f, -unit * 0.44f, unit * 0.26f, paint)
                paint.color = Color.argb(aInt, 253, 224, 71)
                canvas.drawCircle(0f, -unit * 0.56f, unit * 0.30f, paint)
                // Face
                paint.color = Color.argb(aInt, 250, 204, 21)
                canvas.drawCircle(0f, unit * 0.12f, unit * 0.52f, paint)
                paint.color = Color.argb(aInt, 15, 23, 42)
                canvas.drawCircle(-unit * 0.18f, unit * 0.04f, unit * 0.07f, paint)
                canvas.drawCircle(unit * 0.18f, unit * 0.04f, unit * 0.07f, paint)
                canvas.drawOval(RectF(-unit * 0.14f, unit * 0.20f, unit * 0.14f, unit * 0.46f), paint)
            }
            StickerPreset.EMOJI_CLAP -> {
                // Radiant clap sparks
                strokePaint.color = Color.argb(aInt, 0, 229, 255)
                strokePaint.strokeWidth = unit * 0.07f
                canvas.drawLine(-unit * 0.28f, -unit * 0.54f, -unit * 0.44f, -unit * 0.72f, strokePaint)
                canvas.drawLine(0f, -unit * 0.60f, 0f, -unit * 0.80f, strokePaint)
                canvas.drawLine(unit * 0.28f, -unit * 0.54f, unit * 0.44f, -unit * 0.72f, strokePaint)
                // Two angled gold hands
                canvas.save()
                canvas.rotate(-22f)
                paint.color = Color.argb(aInt, 245, 158, 11)
                canvas.drawRoundRect(RectF(-unit * 0.34f, -unit * 0.32f, unit * 0.10f, unit * 0.48f), unit * 0.18f, unit * 0.18f, paint)
                canvas.restore()
                canvas.save()
                canvas.rotate(18f)
                paint.color = Color.argb(aInt, 250, 204, 21)
                canvas.drawRoundRect(RectF(-unit * 0.06f, -unit * 0.32f, unit * 0.38f, unit * 0.48f), unit * 0.18f, unit * 0.18f, paint)
                canvas.restore()
            }
            StickerPreset.EMOJI_CROWN -> {
                val crown = Path().apply {
                    moveTo(-unit * 0.70f, unit * 0.40f)
                    lineTo(-unit * 0.78f, -unit * 0.34f)
                    lineTo(-unit * 0.30f, unit * 0.04f)
                    lineTo(0f, -unit * 0.52f)
                    lineTo(unit * 0.30f, unit * 0.04f)
                    lineTo(unit * 0.78f, -unit * 0.34f)
                    lineTo(unit * 0.70f, unit * 0.40f)
                    close()
                }
                paint.color = Color.argb(aInt, 250, 204, 21)
                canvas.drawPath(crown, paint)
                strokePaint.color = Color.argb(aInt, 217, 119, 6)
                strokePaint.strokeWidth = unit * 0.06f
                canvas.drawPath(crown, strokePaint)
                // Royal jewels
                paint.color = Color.argb(aInt, 239, 68, 68)
                canvas.drawCircle(0f, unit * 0.18f, unit * 0.10f, paint)
                paint.color = Color.argb(aInt, 0, 229, 255)
                canvas.drawCircle(-unit * 0.38f, unit * 0.20f, unit * 0.08f, paint)
                canvas.drawCircle(unit * 0.38f, unit * 0.20f, unit * 0.08f, paint)
            }
            StickerPreset.EMOJI_HEART_EYES -> {
                paint.color = Color.argb(aInt, 250, 204, 21)
                canvas.drawCircle(0f, 0f, unit * 0.62f, paint)
                paint.color = Color.argb(aInt, 244, 63, 94)
                drawVectorHeart(canvas, -unit * 0.24f, -unit * 0.12f, unit * 0.22f, paint)
                drawVectorHeart(canvas, unit * 0.24f, -unit * 0.12f, unit * 0.22f, paint)
                // Big happy smile
                strokePaint.color = Color.argb(aInt, 15, 23, 42)
                strokePaint.strokeWidth = unit * 0.08f
                canvas.drawArc(
                    RectF(-unit * 0.32f, -unit * 0.04f, unit * 0.32f, unit * 0.42f),
                    15f, 150f, false, strokePaint
                )
            }
            StickerPreset.EMOJI_LAUGH -> {
                paint.color = Color.argb(aInt, 250, 204, 21)
                canvas.drawCircle(0f, 0f, unit * 0.62f, paint)
                // Happy squinting eyes
                strokePaint.color = Color.argb(aInt, 15, 23, 42)
                strokePaint.strokeWidth = unit * 0.08f
                canvas.drawArc(RectF(-unit * 0.36f, -unit * 0.24f, -unit * 0.08f, -unit * 0.02f), 200f, 140f, false, strokePaint)
                canvas.drawArc(RectF(unit * 0.08f, -unit * 0.24f, unit * 0.36f, -unit * 0.02f), 200f, 140f, false, strokePaint)
                // Joy tears
                paint.color = Color.argb(aInt, 56, 189, 248)
                canvas.drawCircle(-unit * 0.44f, unit * 0.04f, unit * 0.12f, paint)
                canvas.drawCircle(unit * 0.44f, unit * 0.04f, unit * 0.12f, paint)
                // Open laughing mouth
                paint.color = Color.argb(aInt, 15, 23, 42)
                canvas.drawArc(RectF(-unit * 0.34f, unit * 0.02f, unit * 0.34f, unit * 0.44f), 0f, 180f, true, paint)
                paint.color = Color.argb(aInt, 255, 255, 255)
                canvas.drawRect(-unit * 0.26f, unit * 0.06f, unit * 0.26f, unit * 0.16f, paint)
            }
            StickerPreset.EMOJI_COOL -> {
                paint.color = Color.argb(aInt, 250, 204, 21)
                canvas.drawCircle(0f, 0f, unit * 0.62f, paint)
                // Sleek sunglasses
                paint.color = Color.argb(aInt, 15, 23, 42)
                canvas.drawRoundRect(RectF(-unit * 0.50f, -unit * 0.24f, -unit * 0.04f, unit * 0.06f), unit * 0.08f, unit * 0.08f, paint)
                canvas.drawRoundRect(RectF(unit * 0.04f, -unit * 0.24f, unit * 0.50f, unit * 0.06f), unit * 0.08f, unit * 0.08f, paint)
                canvas.drawRect(-unit * 0.08f, -unit * 0.18f, unit * 0.08f, -unit * 0.08f, paint)
                // Lens cyan highlight
                strokePaint.color = Color.argb(aInt, 0, 229, 255)
                strokePaint.strokeWidth = unit * 0.05f
                canvas.drawLine(-unit * 0.42f, -unit * 0.16f, -unit * 0.22f, -unit * 0.04f, strokePaint)
                canvas.drawLine(unit * 0.12f, -unit * 0.16f, unit * 0.32f, -unit * 0.04f, strokePaint)
                // Confident smirk
                strokePaint.color = Color.argb(aInt, 15, 23, 42)
                strokePaint.strokeWidth = unit * 0.08f
                canvas.drawArc(RectF(-unit * 0.26f, unit * 0.10f, unit * 0.28f, unit * 0.40f), 10f, 145f, false, strokePaint)
            }
            StickerPreset.EMOJI_STARSTRUCK -> {
                paint.color = Color.argb(aInt, 250, 204, 21)
                canvas.drawCircle(0f, 0f, unit * 0.62f, paint)
                paint.color = Color.argb(aInt, 239, 68, 68)
                drawStar4(canvas, -unit * 0.24f, -unit * 0.12f, unit * 0.22f, paint)
                drawStar4(canvas, unit * 0.24f, -unit * 0.12f, unit * 0.22f, paint)
                paint.color = Color.argb(aInt, 15, 23, 42)
                canvas.drawArc(RectF(-unit * 0.32f, unit * 0.06f, unit * 0.32f, unit * 0.44f), 0f, 180f, true, paint)
            }
            StickerPreset.EMOJI_PARTY -> {
                // Gold party popper cone
                val cone = Path().apply {
                    moveTo(-unit * 0.56f, unit * 0.56f)
                    lineTo(-unit * 0.14f, -unit * 0.18f)
                    lineTo(unit * 0.22f, unit * 0.18f)
                    close()
                }
                paint.color = Color.argb(aInt, 245, 158, 11)
                canvas.drawPath(cone, paint)
                // Colorful confetti bursts
                paint.color = Color.argb(aInt, 236, 72, 153)
                canvas.drawCircle(unit * 0.10f, -unit * 0.46f, unit * 0.11f, paint)
                paint.color = Color.argb(aInt, 0, 229, 255)
                canvas.drawCircle(unit * 0.44f, -unit * 0.22f, unit * 0.10f, paint)
                paint.color = Color.argb(aInt, 34, 197, 94)
                canvas.drawCircle(unit * 0.36f, -unit * 0.52f, unit * 0.08f, paint)
                paint.color = Color.argb(aInt, 250, 204, 21)
                drawStar4(canvas, unit * 0.48f, unit * 0.06f, unit * 0.14f, paint)
            }
            StickerPreset.EMOJI_SHOCKED -> {
                paint.color = Color.argb(aInt, 250, 204, 21)
                canvas.drawCircle(0f, 0f, unit * 0.62f, paint)
                // Wide white eyes with tiny pupils
                paint.color = Color.argb(aInt, 255, 255, 255)
                canvas.drawCircle(-unit * 0.22f, -unit * 0.14f, unit * 0.15f, paint)
                canvas.drawCircle(unit * 0.22f, -unit * 0.14f, unit * 0.15f, paint)
                paint.color = Color.argb(aInt, 15, 23, 42)
                canvas.drawCircle(-unit * 0.22f, -unit * 0.14f, unit * 0.06f, paint)
                canvas.drawCircle(unit * 0.22f, -unit * 0.14f, unit * 0.06f, paint)
                // Tall open O mouth
                canvas.drawOval(RectF(-unit * 0.18f, unit * 0.08f, unit * 0.18f, unit * 0.46f), paint)
            }
            StickerPreset.EMOJI_SKULL -> {
                paint.color = Color.argb(aInt, 241, 245, 249)
                canvas.drawCircle(0f, -unit * 0.10f, unit * 0.50f, paint)
                canvas.drawRoundRect(RectF(-unit * 0.28f, unit * 0.16f, unit * 0.28f, unit * 0.56f), unit * 0.12f, unit * 0.12f, paint)
                // Dark hollow eyes + nose
                paint.color = Color.argb(aInt, 15, 23, 42)
                canvas.drawCircle(-unit * 0.19f, -unit * 0.08f, unit * 0.13f, paint)
                canvas.drawCircle(unit * 0.19f, -unit * 0.08f, unit * 0.13f, paint)
                canvas.drawCircle(0f, unit * 0.14f, unit * 0.07f, paint)
                // Teeth slots
                strokePaint.color = Color.argb(aInt, 15, 23, 42)
                strokePaint.strokeWidth = unit * 0.06f
                canvas.drawLine(-unit * 0.12f, unit * 0.36f, -unit * 0.12f, unit * 0.54f, strokePaint)
                canvas.drawLine(0f, unit * 0.36f, 0f, unit * 0.54f, strokePaint)
                canvas.drawLine(unit * 0.12f, unit * 0.36f, unit * 0.12f, unit * 0.54f, strokePaint)
            }
            StickerPreset.CUSTOM_IMAGE -> {
                val r = RectF(-unit * 0.70f, -unit * 0.54f, unit * 0.70f, unit * 0.54f)
                paint.color = Color.argb(aInt, 30, 41, 59)
                canvas.drawRoundRect(r, unit * 0.14f, unit * 0.14f, paint)
                strokePaint.color = Color.argb(aInt, 0, 229, 255)
                strokePaint.strokeWidth = unit * 0.06f
                canvas.drawRoundRect(r, unit * 0.14f, unit * 0.14f, strokePaint)
                textPaint.color = Color.argb(aInt, 0, 229, 255)
                textPaint.textSize = unit * 0.32f
                canvas.drawText("PNG", 0f, unit * 0.11f, textPaint)
            }
        }
    }

    private fun drawStar4(canvas: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
        val path = Path().apply {
            moveTo(cx, cy - r)
            quadTo(cx, cy, cx + r, cy)
            quadTo(cx, cy, cx, cy + r)
            quadTo(cx, cy, cx - r, cy)
            quadTo(cx, cy, cx, cy - r)
            close()
        }
        canvas.drawPath(path, p)
    }

    private fun drawVectorHeart(canvas: Canvas, cx: Float, cy: Float, r: Float, p: Paint) {
        val path = Path().apply {
            moveTo(cx, cy + r * 0.85f)
            cubicTo(cx - r * 1.15f, cy + r * 0.15f, cx - r * 0.95f, cy - r * 0.85f, cx, cy - r * 0.22f)
            cubicTo(cx + r * 0.95f, cy - r * 0.85f, cx + r * 1.15f, cy + r * 0.15f, cx, cy + r * 0.85f)
            close()
        }
        canvas.drawPath(path, p)
    }

    /**
     * Renders any of the 15,600+ Mega Sticker Vault items across 12 distinct visual styles
     * directly on the live preview / export GL canvas with zero APK bloat.
     */
    fun drawVaultSticker(
        canvas: Canvas,
        parsed: com.example.model.vault.ParsedVaultSticker,
        unit: Float,
        alpha: Float
    ) {
        val aInt = (alpha * 255f).roundToInt().coerceIn(0, 255)
        if (aInt <= 1) return

        val colA = Color.argb(aInt, Color.red(parsed.colorA.toInt()), Color.green(parsed.colorA.toInt()), Color.blue(parsed.colorA.toInt()))
        val colB = Color.argb(aInt, Color.red(parsed.colorB.toInt()), Color.green(parsed.colorB.toInt()), Color.blue(parsed.colorB.toInt()))
        val colDark = Color.argb((aInt * 0.86f).roundToInt(), 11, 16, 26)
        val colWhite = Color.argb(aInt, 255, 255, 255)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = colWhite
            typeface = Typeface.DEFAULT_BOLD
        }

        val tagText = parsed.label.split(" ").firstOrNull().orEmpty().take(9).uppercase(java.util.Locale.US)
        when (parsed.styleId) {
            1 -> { // Neon Glow Ring
                fill.color = Color.argb((aInt * 0.25f).roundToInt(), Color.red(colA), Color.green(colA), Color.blue(colA))
                canvas.drawCircle(0f, 0f, unit * 0.88f, fill)
                fill.color = colDark
                canvas.drawCircle(0f, 0f, unit * 0.68f, fill)
                stroke.color = colA
                stroke.strokeWidth = unit * 0.08f
                canvas.drawCircle(0f, 0f, unit * 0.70f, stroke)
                glyphPaint.textSize = unit * 0.72f
                canvas.drawText(parsed.glyph, 0f, unit * 0.25f, glyphPaint)
            }
            2 -> { // Glass Tag
                val rect = RectF(-unit * 1.15f, -unit * 0.44f, unit * 1.15f, unit * 0.44f)
                fill.color = Color.argb((aInt * 0.72f).roundToInt(), 17, 24, 39)
                canvas.drawRoundRect(rect, unit * 0.28f, unit * 0.28f, fill)
                stroke.color = Color.argb((aInt * 0.78f).roundToInt(), 224, 242, 254)
                stroke.strokeWidth = unit * 0.05f
                canvas.drawRoundRect(rect, unit * 0.28f, unit * 0.28f, stroke)
                glyphPaint.textSize = unit * 0.50f
                canvas.drawText(parsed.glyph, -unit * 0.62f, unit * 0.18f, glyphPaint)
                glyphPaint.textSize = unit * 0.26f
                glyphPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(tagText, -unit * 0.26f, unit * 0.10f, glyphPaint)
            }
            3 -> { // Gradient Pill
                val rect = RectF(-unit * 1.18f, -unit * 0.44f, unit * 1.18f, unit * 0.44f)
                fill.shader = android.graphics.LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    colA, colB, android.graphics.Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, unit * 0.44f, unit * 0.44f, fill)
                fill.shader = null
                stroke.color = colWhite
                stroke.strokeWidth = unit * 0.045f
                canvas.drawRoundRect(rect, unit * 0.44f, unit * 0.44f, stroke)
                glyphPaint.textSize = unit * 0.48f
                canvas.drawText(parsed.glyph, -unit * 0.64f, unit * 0.17f, glyphPaint)
                glyphPaint.textSize = unit * 0.26f
                glyphPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(tagText, -unit * 0.28f, unit * 0.10f, glyphPaint)
            }
            4 -> { // Retro Stamp Seal
                canvas.save()
                canvas.rotate(-10f)
                fill.color = Color.argb((aInt * 0.85f).roundToInt(), Color.red(colB), Color.green(colB), Color.blue(colB))
                canvas.drawCircle(0f, 0f, unit * 0.78f, fill)
                stroke.color = colA
                stroke.strokeWidth = unit * 0.07f
                canvas.drawCircle(0f, 0f, unit * 0.74f, stroke)
                stroke.strokeWidth = unit * 0.03f
                canvas.drawCircle(0f, 0f, unit * 0.58f, stroke)
                glyphPaint.textSize = unit * 0.62f
                canvas.drawText(parsed.glyph, 0f, unit * 0.21f, glyphPaint)
                canvas.restore()
            }
            5 -> { // Comic Burst
                val burst = Path()
                val pts = 16
                for (i in 0 until pts) {
                    val ang = (Math.PI * 2.0 * i) / pts
                    val r = if (i % 2 == 0) unit * 0.92f else unit * 0.60f
                    val px = (Math.cos(ang) * r).toFloat()
                    val py = (Math.sin(ang) * r).toFloat()
                    if (i == 0) burst.moveTo(px, py) else burst.lineTo(px, py)
                }
                burst.close()
                fill.color = colA
                canvas.drawPath(burst, fill)
                stroke.color = colB
                stroke.strokeWidth = unit * 0.07f
                canvas.drawPath(burst, stroke)
                glyphPaint.textSize = unit * 0.66f
                canvas.drawText(parsed.glyph, 0f, unit * 0.23f, glyphPaint)
            }
            6 -> { // Gold Luxury Crest
                val rect = RectF(-unit * 0.82f, -unit * 0.82f, unit * 0.82f, unit * 0.82f)
                fill.color = Color.argb((aInt * 0.92f).roundToInt(), 20, 15, 8)
                canvas.drawRoundRect(rect, unit * 0.24f, unit * 0.24f, fill)
                stroke.color = colA
                stroke.strokeWidth = unit * 0.08f
                canvas.drawRoundRect(rect, unit * 0.24f, unit * 0.24f, stroke)
                glyphPaint.textSize = unit * 0.72f
                canvas.drawText(parsed.glyph, 0f, unit * 0.25f, glyphPaint)
            }
            7 -> { // White Die-Cut Sticker
                fill.color = colWhite
                canvas.drawCircle(0f, 0f, unit * 0.72f, fill)
                glyphPaint.textSize = unit * 0.84f
                canvas.drawText(parsed.glyph, 0f, unit * 0.29f, glyphPaint)
            }
            8 -> { // Cyber HUD Corners
                val r = unit * 0.72f
                fill.color = Color.argb((aInt * 0.60f).roundToInt(), 6, 16, 28)
                canvas.drawRect(-r, -r, r, r, fill)
                stroke.color = colA
                stroke.strokeWidth = unit * 0.07f
                val arm = unit * 0.28f
                canvas.drawLine(-r, -r, -r + arm, -r, stroke)
                canvas.drawLine(-r, -r, -r, -r + arm, stroke)
                canvas.drawLine(r, -r, r - arm, -r, stroke)
                canvas.drawLine(r, -r, r, -r + arm, stroke)
                canvas.drawLine(-r, r, -r + arm, r, stroke)
                canvas.drawLine(-r, r, -r, r - arm, stroke)
                canvas.drawLine(r, r, r - arm, r, stroke)
                canvas.drawLine(r, r, r, r - arm, stroke)
                glyphPaint.textSize = unit * 0.68f
                canvas.drawText(parsed.glyph, 0f, unit * 0.24f, glyphPaint)
            }
            9 -> { // Speech Bubble Tag
                val rect = RectF(-unit * 1.12f, -unit * 0.50f, unit * 1.12f, unit * 0.34f)
                fill.color = colDark
                canvas.drawRoundRect(rect, unit * 0.26f, unit * 0.26f, fill)
                val tail = Path().apply {
                    moveTo(-unit * 0.18f, unit * 0.32f)
                    lineTo(-unit * 0.36f, unit * 0.62f)
                    lineTo(unit * 0.14f, unit * 0.32f)
                    close()
                }
                canvas.drawPath(tail, fill)
                stroke.color = colA
                stroke.strokeWidth = unit * 0.055f
                canvas.drawRoundRect(rect, unit * 0.26f, unit * 0.26f, stroke)
                glyphPaint.textSize = unit * 0.46f
                canvas.drawText(parsed.glyph, -unit * 0.62f, unit * 0.08f, glyphPaint)
                glyphPaint.textSize = unit * 0.25f
                glyphPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(tagText, -unit * 0.26f, unit * 0.01f, glyphPaint)
            }
            10 -> { // Ribbon Banner
                val rect = RectF(-unit * 1.24f, -unit * 0.40f, unit * 1.24f, unit * 0.40f)
                fill.color = colB
                canvas.drawRoundRect(rect, unit * 0.14f, unit * 0.14f, fill)
                fill.color = colA
                canvas.drawRect(rect.left, rect.top, rect.left + unit * 0.14f, rect.bottom, fill)
                glyphPaint.textSize = unit * 0.44f
                canvas.drawText(parsed.glyph, -unit * 0.72f, unit * 0.16f, glyphPaint)
                glyphPaint.textSize = unit * 0.26f
                glyphPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(tagText, -unit * 0.34f, unit * 0.09f, glyphPaint)
            }
            11 -> { // Soft Pastel Cloud
                val rect = RectF(-unit * 0.88f, -unit * 0.64f, unit * 0.88f, unit * 0.64f)
                fill.color = Color.argb((aInt * 0.82f).roundToInt(), Color.red(colA), Color.green(colA), Color.blue(colA))
                canvas.drawOval(rect, fill)
                glyphPaint.textSize = unit * 0.74f
                canvas.drawText(parsed.glyph, 0f, unit * 0.26f, glyphPaint)
            }
            else -> { // 0: Clean Large Floating Emoji
                fill.color = Color.argb((aInt * 0.26f).roundToInt(), 0, 0, 0)
                canvas.drawCircle(0f, unit * 0.16f, unit * 0.56f, fill)
                glyphPaint.textSize = unit * 1.02f
                canvas.drawText(parsed.glyph, 0f, unit * 0.35f, glyphPaint)
            }
        }
    }
}

/**
 * Composition-level Media3 GPU GlEffect rendering all procedural Animated Stickers, Cinematic HUDs,
 * and custom user-uploaded PNG/WebP/GIF stickers with Flip H/V, Keyframe tracking, Blend Modes,
 * and strict bitmap/texture lifecycle disposal.
 */
@UnstableApi
class StickerOverlayGlEffect(
    private val stickers: List<StickerOverlayItem>,
    private val maxCanvasResolution: Int = 1080,
    private val objectTrackLookup: Map<String, Pair<Long, com.example.model.ObjectTrackConfig>> = emptyMap()
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return StickerOverlayShaderProgram(
            context = context.applicationContext,
            useHdr = useHdr,
            stickers = stickers.filter { !it.isHidden }.sortedBy { it.orderIndex },
            maxCanvasResolution = maxCanvasResolution,
            objectTrackLookup = objectTrackLookup
        )
    }

    private class StickerOverlayShaderProgram(
        private val context: Context,
        useHdr: Boolean,
        private val stickers: List<StickerOverlayItem>,
        private val maxCanvasResolution: Int,
        private val objectTrackLookup: Map<String, Pair<Long, com.example.model.ObjectTrackConfig>>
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

        private val customBitmaps = mutableMapOf<String, Bitmap>()
        private var overlayTexId: Int = 0
        private var overlayBitmap: Bitmap? = null
        private var overlayCanvas: Canvas? = null
        private var frameWidth: Int = 0
        private var frameHeight: Int = 0
        private var lastSignature: String = ""
        private var hasVisible: Boolean = false
        private var activeBlendMode: Int = 0

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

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
                lastSignature = ""
            }
            if (overlayTexId == 0) {
                val ids = IntArray(1)
                GLES20.glGenTextures(1, ids, 0)
                overlayTexId = ids[0]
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
            val timeMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
            updateTextureIfNeeded(timeMs)

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setSamplerTexIdUniform("uOverlaySampler", overlayTexId, 1)
            glProgram.setIntUniform("uHasOverlay", if (hasVisible) 1 else 0)
            glProgram.setIntUniform("uBlendMode", activeBlendMode)
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }

        private fun updateTextureIfNeeded(timeMs: Long) {
            val bmp = overlayBitmap ?: return
            val canvas = overlayCanvas ?: return

            val active = ArrayList<Pair<StickerOverlayItem, EvaluatedStickerState>>(stickers.size)
            val sig = StringBuilder()

            for (st in stickers) {
                val baseEval = StickerOverlayEngine.evaluateAt(st, timeMs)
                if (baseEval.isVisible) {
                    val trackPair = st.attachedTrackClipId?.let { objectTrackLookup[it] }
                    val eval = if (trackPair != null && trackPair.second.isActive) {
                        val localMs = (timeMs - trackPair.first).coerceAtLeast(0L)
                        val pt = ObjectTrackerEngine.evaluateTrackAtMs(
                            trackPair.second.keyframes,
                            localMs,
                            trackPair.second.anchorX,
                            trackPair.second.anchorY
                        )
                        baseEval.copy(posX = pt.x, posY = -pt.y)
                    } else baseEval
                    active.add(st to eval)
                    val tick = if (st.isAnimatedGif ||
                        st.preset == StickerPreset.CINEMA_TIMECODE ||
                        st.preset == StickerPreset.CINEMA_REC ||
                        st.preset == StickerPreset.VFX_FIRE ||
                        st.preset == StickerPreset.VFX_SPARKLES ||
                        st.preset == StickerPreset.CALLOUT_RING ||
                        st.preset == StickerPreset.PROGRESS_BAR
                    ) (timeMs / 65L) else 0L
                    sig.append(st.id).append(':')
                        .append((eval.posX * 200f).roundToInt()).append(',')
                        .append((eval.posY * 200f).roundToInt()).append(',')
                        .append((eval.scale * 100f).roundToInt()).append(',')
                        .append((eval.rotationDeg * 10f).roundToInt()).append(',')
                        .append((eval.alpha * 100f).roundToInt()).append(',')
                        .append(tick).append(';')
                }
            }

            if (active.isEmpty()) {
                hasVisible = false
                lastSignature = ""
                return
            }

            hasVisible = true
            activeBlendMode = active.last().first.blendMode.shaderMode
            val sigStr = sig.toString()
            if (sigStr == lastSignature) return
            lastSignature = sigStr

            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            val cw = bmp.width.toFloat()
            val ch = bmp.height.toFloat()
            val unit = minOf(cw, ch) * 0.18f

            for ((st, eval) in active) {
                if (st.preset == StickerPreset.CINEMA_BARS) {
                    drawCinemaBars(canvas, cw, ch, eval.alpha)
                    continue
                }
                if (st.preset == StickerPreset.CINEMA_SCRATCH) {
                    drawFilmScratchFrame(canvas, cw, ch, timeMs, eval.alpha)
                    continue
                }

                val cx = ((eval.posX + 1f) * 0.5f) * cw
                val cy = ((1f - eval.posY) * 0.5f) * ch

                canvas.save()
                canvas.translate(cx, cy)
                canvas.rotate(eval.rotationDeg)
                val sx = eval.scale * if (st.flipHorizontal) -1f else 1f
                val sy = eval.scale * if (st.flipVertical) -1f else 1f
                canvas.scale(sx, sy)

                if (st.preset == StickerPreset.CUSTOM_IMAGE && !st.customImageUriString.isNullOrBlank()) {
                    val parsedVault = com.example.model.vault.MegaStickerCatalog.parseVaultUri(st.customImageUriString)
                    if (parsedVault != null) {
                        StickerVectorDrawer.drawVaultSticker(canvas, parsedVault, unit, eval.alpha)
                    } else {
                        val customBmp = if (st.isAnimatedGif) {
                            CustomFontAndGifManager.decodeAnimatedGif(context, st.customImageUriString)
                                ?.frameAt((timeMs - st.startTimeMs).coerceAtLeast(0L))
                                ?: loadCustomBitmapCached(st.customImageUriString)
                        } else {
                            loadCustomBitmapCached(st.customImageUriString)
                        }
                        if (customBmp != null) {
                            paint.reset()
                            paint.isAntiAlias = true
                            paint.alpha = (eval.alpha * 255f).roundToInt().coerceIn(0, 255)
                            val halfW = unit * 0.9f
                            val aspect = customBmp.height.toFloat() / customBmp.width.coerceAtLeast(1)
                            val halfH = halfW * aspect
                            canvas.drawBitmap(customBmp, null, RectF(-halfW, -halfH, halfW, halfH), paint)
                        }
                    }
                } else {
                    StickerVectorDrawer.drawPreset(canvas, st.preset, unit, timeMs, eval.alpha, isThumbnail = false)
                }
                canvas.restore()
            }

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTexId)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        }

        private fun drawCinemaBars(canvas: Canvas, w: Float, h: Float, alpha: Float) {
            paint.reset()
            paint.color = Color.argb((alpha * 255f).roundToInt().coerceIn(0, 255), 0, 0, 0)
            val barH = h * 0.12f
            canvas.drawRect(0f, 0f, w, barH, paint)
            canvas.drawRect(0f, h - barH, w, h, paint)
        }

        private fun drawFilmScratchFrame(canvas: Canvas, w: Float, h: Float, timeMs: Long, alpha: Float) {
            strokePaint.color = Color.argb((alpha * 180f).roundToInt(), 255, 250, 230)
            strokePaint.strokeWidth = 2f
            val phase = (timeMs / 90L).toInt()
            val x1 = ((phase * 97) % 100) / 100f * w
            canvas.drawLine(x1, 0f, x1, h, strokePaint)
            paint.color = Color.argb((alpha * 140f).roundToInt(), 255, 255, 255)
            for (i in 0..5) {
                val dx = (((phase * 31 + i * 53) % 100) / 100f) * w
                val dy = (((phase * 17 + i * 71) % 100) / 100f) * h
                canvas.drawCircle(dx, dy, 2.5f + (i % 3), paint)
            }
        }

        private fun loadCustomBitmapCached(uriStr: String): Bitmap? {
            customBitmaps[uriStr]?.let { if (!it.isRecycled) return it }
            val loaded = runCatching {
                val uri = Uri.parse(uriStr)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                var sample = 1
                val maxDim = 1024
                while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            }.getOrNull() ?: return null
            if (customBitmaps.size >= 8) {
                val oldestKey = customBitmaps.keys.firstOrNull()
                if (oldestKey != null) {
                    customBitmaps.remove(oldestKey)?.recycle()
                }
            }
            customBitmaps[uriStr] = loaded
            return loaded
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
            customBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
            customBitmaps.clear()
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
