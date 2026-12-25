package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.Transform3DEngine
import com.example.model.Assistants3DState
import com.example.model.GizmoMode
import com.example.model.SocialSafeZonePlatform
import com.example.model.Transform3DConfig
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Active axis constraint picked during interactive 3D Gizmo manipulation.
 */
enum class GizmoAxis(val shortLabel: String) {
    FREE("XY"),
    X("X"),
    Y("Y"),
    Z("Z")
}

/**
 * Pure JVM-testable 3D Gizmo axis hit-testing math.
 * Returns the grabbed axis handle (X, Y, Z, or FREE) based on touch distance to each projected arm/ring.
 */
object GizmoHitTestMath {

    fun pickAxis(
        touchX: Float,
        touchY: Float,
        originX: Float,
        originY: Float,
        stageW: Float,
        stageH: Float,
        mode: GizmoMode
    ): GizmoAxis {
        val minDim = minOf(stageW, stageH).coerceAtLeast(100f)
        return when (mode) {
            GizmoMode.NONE -> GizmoAxis.FREE
            GizmoMode.TRANSLATE -> {
                val arm = minDim * 0.16f
                val zTipX = originX - arm * 0.65f
                val zTipY = originY + arm * 0.65f
                val dCenter = hypot(touchX - originX, touchY - originY)
                if (dCenter <= 34f) return GizmoAxis.FREE
                val dX = distToSegment(touchX, touchY, originX, originY, originX + arm, originY)
                val dY = distToSegment(touchX, touchY, originX, originY, originX, originY - arm)
                val dZ = distToSegment(touchX, touchY, originX, originY, zTipX, zTipY)
                val threshold = 44f
                when {
                    dX <= threshold && dX <= dY && dX <= dZ -> GizmoAxis.X
                    dY <= threshold && dY <= dX && dY <= dZ -> GizmoAxis.Y
                    dZ <= threshold && dZ <= dX && dZ <= dY -> GizmoAxis.Z
                    else -> GizmoAxis.FREE
                }
            }
            GizmoMode.ROTATE -> {
                val r = minDim * 0.19f
                val dist = hypot(touchX - originX, touchY - originY)
                // Grabbing near the outer blue ring rotates Z (roll); inside/center orbits X/Y
                if (kotlin.math.abs(dist - r) <= 30f) GizmoAxis.Z else GizmoAxis.FREE
            }
            GizmoMode.SCALE -> {
                val arm = minDim * 0.16f
                val dCenter = hypot(touchX - originX, touchY - originY)
                if (dCenter <= 34f) return GizmoAxis.FREE
                val dX = distToSegment(touchX, touchY, originX, originY, originX + arm, originY)
                val dY = distToSegment(touchX, touchY, originX, originY, originX, originY - arm)
                val threshold = 44f
                when {
                    dX <= threshold && dX <= dY -> GizmoAxis.X
                    dY <= threshold && dY < dX -> GizmoAxis.Y
                    else -> GizmoAxis.FREE
                }
            }
        }
    }

    private fun distToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val vx = x2 - x1
        val vy = y2 - y1
        val lenSq = vx * vx + vy * vy
        if (lenSq < 1e-4f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * vx + (py - y1) * vy) / lenSq).coerceIn(0f, 1f)
        return hypot(px - (x1 + t * vx), py - (y1 + t * vy))
    }
}

/**
 * Editor-only 3D Viewport Assistants Overlay (Alight Motion style), optimized for locked 60 FPS:
 * - Zero per-frame Pair / List / PathEffect / Stroke allocations inside Canvas
 * - Perspective 3D Floor Grid, XYZ Axes Helper, Safe-Area Guides, Camera Frustum Helper
 * - Interactive Move / Rotate / Scale Transform Gizmo with true X/Y/Z axis locking & active glow
 * - Live drag updates flow directly to the GPU without triggering CompositionPlayer rebuilds
 *
 * Rendered purely on the Compose editor viewport; never baked into final MP4 export.
 */
@Composable
fun Assistants3DOverlay(
    assistants: Assistants3DState,
    activeTransform3D: Transform3DConfig?,
    onTransformDragDelta: (dxNorm: Float, dyNorm: Float, mode: GizmoMode, axis: GizmoAxis) -> Unit,
    onTransformDragEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (!assistants.anyVisualHelperVisible) return

    val fov = (activeTransform3D?.perspectiveFov ?: 50f).coerceIn(25f, 110f)
    val latestOnDrag by rememberUpdatedState(onTransformDragDelta)
    val latestOnDragEnd by rememberUpdatedState(onTransformDragEnd)
    val latestTransform by rememberUpdatedState(activeTransform3D)
    val gizmoMode = assistants.gizmoMode

    var activeAxis by remember(gizmoMode) { mutableStateOf<GizmoAxis?>(null) }

    // Pre-allocated drawing styles & scratch buffers (ZERO per-frame GC allocations at 60fps)
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }
    val dashedStroke = remember(dashEffect) { Stroke(width = 1.5f, pathEffect = dashEffect) }
    val centerRingStroke = remember { Stroke(width = 2.4f) }
    val activeRingStroke = remember { Stroke(width = 3.8f) }
    val rotOuterStroke = remember { Stroke(width = 3.0f) }
    val rotOvalStroke = remember { Stroke(width = 2.6f) }
    val safeZoneBorderStroke = remember { Stroke(width = 2.0f) }
    val ptA = remember { FloatArray(2) }
    val ptB = remember { FloatArray(2) }
    val originPt = remember { FloatArray(2) }
    val nearX = remember { FloatArray(4) }
    val nearY = remember { FloatArray(4) }
    val nearValid = remember { BooleanArray(4) }
    val farX = remember { FloatArray(4) }
    val farY = remember { FloatArray(4) }
    val farValid = remember { BooleanArray(4) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (gizmoMode != GizmoMode.NONE) {
                    Modifier.pointerInput(gizmoMode) {
                        var lockedAxis = GizmoAxis.FREE
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val tf = latestTransform
                                val curFov = (tf?.perspectiveFov ?: 50f).coerceIn(25f, 110f)
                                val hitOrigin = FloatArray(2)
                                val hasOrigin = Transform3DEngine.projectPointInto(
                                    tf?.posX ?: 0f,
                                    tf?.posY ?: 0f,
                                    tf?.posZ ?: 0f,
                                    curFov,
                                    w,
                                    h,
                                    hitOrigin
                                )
                                val ox = if (hasOrigin) hitOrigin[0] else w * 0.5f
                                val oy = if (hasOrigin) hitOrigin[1] else h * 0.5f
                                lockedAxis = GizmoHitTestMath.pickAxis(
                                    touchX = startOffset.x,
                                    touchY = startOffset.y,
                                    originX = ox,
                                    originY = oy,
                                    stageW = w,
                                    stageH = h,
                                    mode = gizmoMode
                                )
                                activeAxis = lockedAxis
                            },
                            onDragEnd = {
                                activeAxis = null
                                latestOnDragEnd()
                            },
                            onDragCancel = {
                                activeAxis = null
                                latestOnDragEnd()
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            latestOnDrag(dragAmount.x / w, dragAmount.y / h, gizmoMode, lockedAxis)
                        }
                    }
                } else Modifier
            )
            .testTag("assistants_3d_overlay")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 4f || h <= 4f) return@Canvas

            // 1. Perspective 3D Floor Grid (y = -0.68 in world space) — zero allocations
            if (assistants.showFloorGrid) {
                val floorY = -0.68f
                val gridExtent = 2.4f
                val steps = 8
                val gridColor = Color(0x4700F5FF)
                val centerLineColor = Color(0x8C00F5FF)
                for (i in -steps..steps) {
                    val coord = (i.toFloat() / steps) * gridExtent
                    val lineCol = if (i == 0) centerLineColor else gridColor
                    val strokeW = if (i == 0) 2.0f else 1.1f

                    if (Transform3DEngine.projectPointInto(coord, floorY, -2.2f, fov, w, h, ptA) &&
                        Transform3DEngine.projectPointInto(coord, floorY, 0.85f, fov, w, h, ptB)
                    ) {
                        drawLine(lineCol, Offset(ptA[0], ptA[1]), Offset(ptB[0], ptB[1]), strokeW)
                    }

                    val zDepth = -2.2f + ((i + steps).toFloat() / (steps * 2)) * 3.05f
                    if (Transform3DEngine.projectPointInto(-gridExtent, floorY, zDepth, fov, w, h, ptA) &&
                        Transform3DEngine.projectPointInto(gridExtent, floorY, zDepth, fov, w, h, ptB)
                    ) {
                        drawLine(gridColor, Offset(ptA[0], ptA[1]), Offset(ptB[0], ptB[1]), 1.1f)
                    }
                }
            }

            // 2. Safe-Area Guides (Action Safe 90%, Title Safe 80%, Rule of Thirds)
            if (assistants.showSafeAreaGuides) {
                drawRect(
                    color = Color(0x8CFACC15),
                    topLeft = Offset(w * 0.05f, h * 0.05f),
                    size = Size(w * 0.90f, h * 0.90f),
                    style = dashedStroke
                )
                drawRect(
                    color = Color(0xA638BDF8),
                    topLeft = Offset(w * 0.10f, h * 0.10f),
                    size = Size(w * 0.80f, h * 0.80f),
                    style = dashedStroke
                )
                val thirdColor = Color(0x38FFFFFF)
                drawLine(thirdColor, Offset(w / 3f, 0f), Offset(w / 3f, h), 1f)
                drawLine(thirdColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), 1f)
                drawLine(thirdColor, Offset(0f, h / 3f), Offset(w, h / 3f), 1f)
                drawLine(thirdColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), 1f)
                val crossColor = Color(0x8CFFFFFF)
                drawLine(crossColor, Offset(w * 0.5f - 10f, h * 0.5f), Offset(w * 0.5f + 10f, h * 0.5f), 1.6f)
                drawLine(crossColor, Offset(w * 0.5f, h * 0.5f - 10f), Offset(w * 0.5f, h * 0.5f + 10f), 1.6f)
            }

            // 2b. Social Platform Safe-Zone HUD (Editor-only preview guides)
            when (assistants.socialSafeZone) {
                SocialSafeZonePlatform.NONE -> Unit
                SocialSafeZonePlatform.REELS_TIKTOK -> {
                    val dangerFill = Color(0x2EFF2D55)
                    val guideStroke = Color(0xCCFF4D6D)
                    val safeBorder = Color(0x9910B981)
                    // Top header bar (Reels / TikTok status & search)
                    drawRect(dangerFill, Offset(0f, 0f), Size(w, h * 0.13f))
                    drawLine(guideStroke, Offset(0f, h * 0.13f), Offset(w, h * 0.13f), 1.6f, pathEffect = dashEffect)
                    // Right-side like / comment / share / remix stack
                    drawRect(dangerFill, Offset(w * 0.80f, h * 0.44f), Size(w * 0.20f, h * 0.36f))
                    // Mock action icon circles inside right rail
                    val railX = w * 0.90f
                    drawCircle(Color(0x55FFFFFF), minOf(w, h) * 0.036f, Offset(railX, h * 0.51f))
                    drawCircle(Color(0x55FFFFFF), minOf(w, h) * 0.036f, Offset(railX, h * 0.59f))
                    drawCircle(Color(0x55FFFFFF), minOf(w, h) * 0.036f, Offset(railX, h * 0.67f))
                    drawCircle(Color(0x55FFFFFF), minOf(w, h) * 0.036f, Offset(railX, h * 0.75f))
                    // Bottom username + caption + audio ticker block
                    drawRect(dangerFill, Offset(0f, h * 0.78f), Size(w, h * 0.22f))
                    drawLine(guideStroke, Offset(0f, h * 0.78f), Offset(w, h * 0.78f), 1.6f, pathEffect = dashEffect)
                    // Inner clean safe zone
                    drawRect(
                        color = safeBorder,
                        topLeft = Offset(w * 0.05f, h * 0.14f),
                        size = Size(w * 0.74f, h * 0.63f),
                        style = dashedStroke
                    )
                }
                SocialSafeZonePlatform.YOUTUBE_SHORTS -> {
                    val dangerFill = Color(0x2EEF4444)
                    val guideStroke = Color(0xCCFB7185)
                    val safeBorder = Color(0x9938BDF8)
                    // Top camera / search controls
                    drawRect(dangerFill, Offset(0f, 0f), Size(w, h * 0.11f))
                    // Right action buttons
                    drawRect(dangerFill, Offset(w * 0.82f, h * 0.42f), Size(w * 0.18f, h * 0.42f))
                    val railX = w * 0.91f
                    drawCircle(Color(0x55FFFFFF), minOf(w, h) * 0.035f, Offset(railX, h * 0.49f))
                    drawCircle(Color(0x55FFFFFF), minOf(w, h) * 0.035f, Offset(railX, h * 0.58f))
                    drawCircle(Color(0x55FFFFFF), minOf(w, h) * 0.035f, Offset(railX, h * 0.67f))
                    drawCircle(Color(0x55FFFFFF), minOf(w, h) * 0.035f, Offset(railX, h * 0.76f))
                    // Bottom channel pill + Shorts title + Subscribe area
                    drawRect(dangerFill, Offset(0f, h * 0.82f), Size(w, h * 0.18f))
                    drawLine(guideStroke, Offset(0f, h * 0.82f), Offset(w, h * 0.82f), 1.6f, pathEffect = dashEffect)
                    drawRect(
                        color = safeBorder,
                        topLeft = Offset(w * 0.04f, h * 0.12f),
                        size = Size(w * 0.77f, h * 0.69f),
                        style = dashedStroke
                    )
                }
                SocialSafeZonePlatform.YOUTUBE_16_9 -> {
                    val cardFill = Color(0x28FACC15)
                    val cardStroke = Color(0xCCFACC15)
                    // Two 16:9 End-Screen recommended video card boxes + center-right Subscribe circle
                    drawRect(
                        color = cardFill,
                        topLeft = Offset(w * 0.07f, h * 0.24f),
                        size = Size(w * 0.30f, h * 0.30f)
                    )
                    drawRect(
                        color = cardStroke,
                        topLeft = Offset(w * 0.07f, h * 0.24f),
                        size = Size(w * 0.30f, h * 0.30f),
                        style = safeZoneBorderStroke
                    )
                    drawRect(
                        color = cardFill,
                        topLeft = Offset(w * 0.63f, h * 0.24f),
                        size = Size(w * 0.30f, h * 0.30f)
                    )
                    drawRect(
                        color = cardStroke,
                        topLeft = Offset(w * 0.63f, h * 0.24f),
                        size = Size(w * 0.30f, h * 0.30f),
                        style = safeZoneBorderStroke
                    )
                    val subRadius = minOf(w, h) * 0.11f
                    drawCircle(cardFill, subRadius, Offset(w * 0.50f, h * 0.40f))
                    drawCircle(cardStroke, subRadius, Offset(w * 0.50f, h * 0.40f), style = safeZoneBorderStroke)
                    // Bottom YouTube scrubber bar margin
                    drawRect(Color(0x2AEF4444), Offset(0f, h * 0.86f), Size(w, h * 0.14f))
                }
            }

            // 3. Camera Frustum Helper (zero List/Pair allocations)
            if (assistants.showCameraFrustum) {
                nearValid[0] = Transform3DEngine.projectPointInto(-0.92f, 0.92f, 0.35f, fov, w, h, ptA)
                nearX[0] = ptA[0]; nearY[0] = ptA[1]
                nearValid[1] = Transform3DEngine.projectPointInto(0.92f, 0.92f, 0.35f, fov, w, h, ptA)
                nearX[1] = ptA[0]; nearY[1] = ptA[1]
                nearValid[2] = Transform3DEngine.projectPointInto(0.92f, -0.92f, 0.35f, fov, w, h, ptA)
                nearX[2] = ptA[0]; nearY[2] = ptA[1]
                nearValid[3] = Transform3DEngine.projectPointInto(-0.92f, -0.92f, 0.35f, fov, w, h, ptA)
                nearX[3] = ptA[0]; nearY[3] = ptA[1]

                farValid[0] = Transform3DEngine.projectPointInto(-0.92f, 0.92f, -1.65f, fov, w, h, ptB)
                farX[0] = ptB[0]; farY[0] = ptB[1]
                farValid[1] = Transform3DEngine.projectPointInto(0.92f, 0.92f, -1.65f, fov, w, h, ptB)
                farX[1] = ptB[0]; farY[1] = ptB[1]
                farValid[2] = Transform3DEngine.projectPointInto(0.92f, -0.92f, -1.65f, fov, w, h, ptB)
                farX[2] = ptB[0]; farY[2] = ptB[1]
                farValid[3] = Transform3DEngine.projectPointInto(-0.92f, -0.92f, -1.65f, fov, w, h, ptB)
                farX[3] = ptB[0]; farY[3] = ptB[1]

                val nearCol = Color(0xB3A855F7)
                val farCol = Color(0x8CA855F7)
                val edgeCol = Color(0x73A855F7)
                for (i in 0..3) {
                    val nxt = (i + 1) and 3
                    if (nearValid[i] && nearValid[nxt]) {
                        drawLine(nearCol, Offset(nearX[i], nearY[i]), Offset(nearX[nxt], nearY[nxt]), 1.8f)
                    }
                    if (farValid[i] && farValid[nxt]) {
                        drawLine(farCol, Offset(farX[i], farY[i]), Offset(farX[nxt], farY[nxt]), 1.4f)
                    }
                    if (nearValid[i] && farValid[i]) {
                        drawLine(edgeCol, Offset(nearX[i], nearY[i]), Offset(farX[i], farY[i]), 1.3f, pathEffect = dashEffect)
                    }
                }
            }

            // Pivot origin for XYZ Axes and Transform Gizmo
            val px = activeTransform3D?.posX ?: 0f
            val py = activeTransform3D?.posY ?: 0f
            val pz = activeTransform3D?.posZ ?: 0f
            val hasOrigin = Transform3DEngine.projectPointInto(px, py, pz, fov, w, h, originPt)
            val originOff = if (hasOrigin) Offset(originPt[0], originPt[1]) else Offset(w * 0.5f, h * 0.5f)

            // 4. XYZ Axes Helper (Red X, Green Y, Blue Z)
            if (assistants.showXyzAxes) {
                if (Transform3DEngine.projectPointInto(px + 0.48f, py, pz, fov, w, h, ptA)) {
                    val end = Offset(ptA[0], ptA[1])
                    drawLine(Color(0xFFFF4D6D), originOff, end, 3.4f)
                    drawCircle(Color(0xFFFF4D6D), 6f, end)
                }
                if (Transform3DEngine.projectPointInto(px, py + 0.48f, pz, fov, w, h, ptA)) {
                    val end = Offset(ptA[0], ptA[1])
                    drawLine(Color(0xFF22C55E), originOff, end, 3.4f)
                    drawCircle(Color(0xFF22C55E), 6f, end)
                }
                if (Transform3DEngine.projectPointInto(px, py, pz + 0.55f, fov, w, h, ptA)) {
                    val end = Offset(ptA[0], ptA[1])
                    drawLine(Color(0xFF38BDF8), originOff, end, 3.4f)
                    drawCircle(Color(0xFF38BDF8), 6f, end)
                }
                drawCircle(Color.White, 5f, originOff)
            }

            // 5. Interactive Transform Gizmo (Move / Rotate / Scale) with axis-lock highlighting
            val curAxis = activeAxis
            when (gizmoMode) {
                GizmoMode.NONE -> Unit
                GizmoMode.TRANSLATE -> {
                    val arm = minOf(w, h) * 0.16f
                    val xActive = curAxis == GizmoAxis.X
                    val yActive = curAxis == GizmoAxis.Y
                    val zActive = curAxis == GizmoAxis.Z
                    val freeActive = curAxis == GizmoAxis.FREE

                    val xEnd = Offset(originOff.x + arm, originOff.y)
                    val xCol = if (xActive) Color.White else Color(0xFFFF4D6D)
                    drawLine(xCol, originOff, xEnd, if (xActive) 5.8f else 4.0f)
                    drawCircle(xCol, if (xActive) 10f else 8f, xEnd)

                    val yEnd = Offset(originOff.x, originOff.y - arm)
                    val yCol = if (yActive) Color.White else Color(0xFF22C55E)
                    drawLine(yCol, originOff, yEnd, if (yActive) 5.8f else 4.0f)
                    drawCircle(yCol, if (yActive) 10f else 8f, yEnd)

                    val zEnd = Offset(originOff.x - arm * 0.65f, originOff.y + arm * 0.65f)
                    val zCol = if (zActive) Color.White else Color(0xFF38BDF8)
                    drawLine(zCol, originOff, zEnd, if (zActive) 5.4f else 3.6f)
                    drawCircle(zCol, if (zActive) 9.5f else 7.5f, zEnd)

                    drawCircle(Color(0x4000F5FF), if (freeActive) 20f else 16f, originOff)
                    drawCircle(
                        color = if (freeActive) Color.White else Color(0xFF00F5FF),
                        radius = if (freeActive) 20f else 16f,
                        center = originOff,
                        style = if (freeActive) activeRingStroke else centerRingStroke
                    )
                }
                GizmoMode.ROTATE -> {
                    val r = minOf(w, h) * 0.19f
                    val zActive = curAxis == GizmoAxis.Z
                    drawCircle(
                        color = if (zActive) Color.White else Color(0xFF38BDF8),
                        radius = r,
                        center = originOff,
                        style = if (zActive) activeRingStroke else rotOuterStroke
                    )
                    drawOval(
                        color = if (curAxis == GizmoAxis.FREE) Color(0xFFFF4D6D) else Color(0xD1FF4D6D),
                        topLeft = Offset(originOff.x - r, originOff.y - r * 0.36f),
                        size = Size(r * 2f, r * 0.72f),
                        style = rotOvalStroke
                    )
                    drawOval(
                        color = if (curAxis == GizmoAxis.FREE) Color(0xFF22C55E) else Color(0xD122C55E),
                        topLeft = Offset(originOff.x - r * 0.36f, originOff.y - r),
                        size = Size(r * 0.72f, r * 2f),
                        style = rotOvalStroke
                    )
                    drawCircle(Color.White, 5.5f, originOff)
                }
                GizmoMode.SCALE -> {
                    val arm = minOf(w, h) * 0.16f
                    val xActive = curAxis == GizmoAxis.X
                    val yActive = curAxis == GizmoAxis.Y
                    val freeActive = curAxis == GizmoAxis.FREE
                    val xBox = Offset(originOff.x + arm, originOff.y)
                    val yBox = Offset(originOff.x, originOff.y - arm)
                    val xCol = if (xActive) Color.White else Color(0xFFF59E0B)
                    val yCol = if (yActive) Color.White else Color(0xFF22C55E)
                    drawLine(xCol, originOff, xBox, if (xActive) 5.5f else 3.8f)
                    drawLine(yCol, originOff, yBox, if (yActive) 5.5f else 3.8f)
                    drawRect(xCol, Offset(xBox.x - 8f, xBox.y - 8f), Size(16f, 16f))
                    drawRect(yCol, Offset(yBox.x - 8f, yBox.y - 8f), Size(16f, 16f))
                    drawRect(
                        color = if (freeActive) Color.White else Color(0xFF00F5FF),
                        topLeft = Offset(originOff.x - 9f, originOff.y - 9f),
                        size = Size(18f, 18f),
                        style = if (freeActive) activeRingStroke else centerRingStroke
                    )
                }
            }
        }

        // Compact non-intrusive HUD readout with live numeric telemetry during Gizmo drag or Safe-Zone
        if (assistants.showCameraFrustum || gizmoMode != GizmoMode.NONE || assistants.socialSafeZone != SocialSafeZonePlatform.NONE) {
            val tf = activeTransform3D
            val hudLabel = buildString {
                if (assistants.socialSafeZone != SocialSafeZonePlatform.NONE) {
                    append("${assistants.socialSafeZone.label} Safe-Zone")
                }
                if (gizmoMode != GizmoMode.NONE) {
                    if (isNotEmpty()) append(" • ")
                    val axisTag = activeAxis?.let { " [${it.shortLabel}]" } ?: ""
                    append("3D ${gizmoMode.label}$axisTag")
                    if (tf != null) {
                        when (gizmoMode) {
                            GizmoMode.TRANSLATE -> append(
                                String.format(Locale.US, " X%.2f Y%.2f Z%.2f", tf.posX, tf.posY, tf.posZ)
                            )
                            GizmoMode.ROTATE -> append(
                                String.format(Locale.US, " X%d° Y%d° Z%d°", tf.rotX.roundToInt(), tf.rotY.roundToInt(), tf.rotZ.roundToInt())
                            )
                            GizmoMode.SCALE -> append(
                                String.format(Locale.US, " %.2fx × %.2fx", tf.scaleX, tf.scaleY)
                            )
                            GizmoMode.NONE -> Unit
                        }
                    }
                }
                if (assistants.showCameraFrustum) {
                    if (isNotEmpty()) append(" • ")
                    append("FOV ${fov.roundToInt()}°")
                }
            }
            Text(
                text = hudLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                color = if (activeAxis != null) Color.White else Color(0xFF00F5FF),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xCC090D16))
                    .border(
                        0.8.dp,
                        (if (activeAxis != null) Color.White else Color(0xFF00F5FF)).copy(alpha = 0.55f),
                        RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
