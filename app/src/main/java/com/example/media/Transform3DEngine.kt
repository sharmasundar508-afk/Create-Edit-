package com.example.media

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.example.model.Camera3DConfig
import com.example.model.Camera3DKeyframe
import com.example.model.CameraOrbitPath
import com.example.model.CubicBezierEasing
import com.example.model.Transform3DConfig
import com.example.model.Transform3DKeyframe
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

data class EvaluatedTransform3D(
    val posX: Float = 0f,
    val posY: Float = 0f,
    val posZ: Float = 0f,
    val rotX: Float = 0f,
    val rotY: Float = 0f,
    val rotZ: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val anchorX: Float = 0f,
    val anchorY: Float = 0f,
    val perspectiveFov: Float = 50f
)

/**
 * Reusable mutable scratch struct for zero-allocation 60 FPS OpenGL frame evaluation.
 */
class MutableTransform3D {
    var posX: Float = 0f
    var posY: Float = 0f
    var posZ: Float = 0f
    var rotX: Float = 0f
    var rotY: Float = 0f
    var rotZ: Float = 0f
    var scaleX: Float = 1f
    var scaleY: Float = 1f
    var anchorX: Float = 0f
    var anchorY: Float = 0f
    var perspectiveFov: Float = 50f

    fun resetIdentity() {
        posX = 0f; posY = 0f; posZ = 0f
        rotX = 0f; rotY = 0f; rotZ = 0f
        scaleX = 1f; scaleY = 1f
        anchorX = 0f; anchorY = 0f
        perspectiveFov = 50f
    }

    fun toImmutable(): EvaluatedTransform3D = EvaluatedTransform3D(
        posX = posX, posY = posY, posZ = posZ,
        rotX = rotX, rotY = rotY, rotZ = rotZ,
        scaleX = scaleX, scaleY = scaleY,
        anchorX = anchorX, anchorY = anchorY,
        perspectiveFov = perspectiveFov
    )
}

data class EvaluatedCamera3D(
    val enabled: Boolean = false,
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

class MutableCamera3D {
    var enabled: Boolean = false
    var panX: Float = 0f
    var panY: Float = 0f
    var panZ: Float = 0f
    var tiltXDeg: Float = 0f
    var orbitYDeg: Float = 0f
    var rollZDeg: Float = 0f
    var focalLengthMm: Float = 35f
    var focalDistanceZ: Float = 0f
    var apertureBlur: Float = 0f

    fun reset() {
        enabled = false
        panX = 0f; panY = 0f; panZ = 0f
        tiltXDeg = 0f; orbitYDeg = 0f; rollZDeg = 0f
        focalLengthMm = 35f
        focalDistanceZ = 0f; apertureBlur = 0f
    }

    fun toImmutable(): EvaluatedCamera3D = EvaluatedCamera3D(
        enabled = enabled,
        panX = panX, panY = panY, panZ = panZ,
        tiltXDeg = tiltXDeg, orbitYDeg = orbitYDeg, rollZDeg = rollZDeg,
        focalLengthMm = focalLengthMm,
        focalDistanceZ = focalDistanceZ,
        apertureBlur = apertureBlur
    )
}

/**
 * Lock-free live GPU transform store shared between the Compose 3D Gizmo / Slider UI thread
 * and the Media3 OpenGL ES render thread.
 * Allows buttery smooth 60 FPS real-time 3D transformations without tearing down or rebuilding
 * Media3 CompositionPlayer on every drag frame.
 */
object LiveTransform3DStore {
    private val overrides = ConcurrentHashMap<String, Transform3DConfig>()
    private val versionCounter = AtomicLong(0L)

    val version: Long
        get() = versionCounter.get()

    fun update(layerId: String, config: Transform3DConfig) {
        overrides[layerId] = config
        versionCounter.incrementAndGet()
    }

    fun get(layerId: String): Transform3DConfig? = overrides[layerId]

    fun remove(layerId: String) {
        if (overrides.remove(layerId) != null) {
            versionCounter.incrementAndGet()
        }
    }

    fun clear() {
        if (overrides.isNotEmpty()) {
            overrides.clear()
            versionCounter.incrementAndGet()
        }
    }
}

/**
 * Pre-compiled parent-child hierarchy node with pre-sorted keyframes so OpenGL drawFrame()
 * performs zero allocations and zero sorting at 60 FPS even across deeply nested 3D chains.
 */
class CompiledTransform3DNode(
    val layerId: String,
    val fallbackConfig: Transform3DConfig,
    val sortedKeyframes: List<Transform3DKeyframe>
)

/**
 * Modular Alight Motion-style 3D Transform Math Engine:
 * - Pre-sorted O(log N) binary-search keyframe interpolation with Cubic-Bezier easing
 * - Full 3D (Rz * Ry * Rx) Parent-Child hierarchy resolution (Null Objects & nested layers) with cycle detection
 * - Pure JVM 4x4 perspective + model-view MVP matrix builder (zero per-frame heap allocations)
 * - Zero-allocation screen projection helper for 60 FPS Compose 3D Assistants & Gizmos
 */
object Transform3DEngine {

    fun upsertKeyframe(
        existing: List<Transform3DKeyframe>,
        timeMs: Long,
        config: Transform3DConfig,
        easing: CubicBezierEasing = config.defaultEasing,
        snapThresholdMs: Long = 100L
    ): List<Transform3DKeyframe> {
        val safeTime = timeMs.coerceAtLeast(0L)
        val filtered = existing.filterNot { kotlin.math.abs(it.timeMs - safeTime) <= snapThresholdMs }
        val newKf = Transform3DKeyframe(
            timeMs = safeTime,
            posX = safeFinite(config.posX, 0f).coerceIn(-1.5f, 1.5f),
            posY = safeFinite(config.posY, 0f).coerceIn(-1.5f, 1.5f),
            posZ = safeFinite(config.posZ, 0f).coerceIn(-2.0f, 1.2f),
            rotX = safeFinite(config.rotX, 0f).coerceIn(-180f, 180f),
            rotY = safeFinite(config.rotY, 0f).coerceIn(-180f, 180f),
            rotZ = safeFinite(config.rotZ, 0f).coerceIn(-180f, 180f),
            scaleX = safeFinite(config.scaleX, 1f).coerceIn(0.1f, 4.0f),
            scaleY = safeFinite(config.scaleY, 1f).coerceIn(0.1f, 4.0f),
            easing = easing
        )
        return (filtered + newKf).sortedBy { it.timeMs }
    }

    /**
     * Evaluates a single layer's local 3D transform at [timeMs] into [out] with ZERO allocations.
     */
    fun evaluateLocalInto(
        config: Transform3DConfig,
        timeMs: Long,
        sortedKeyframes: List<Transform3DKeyframe>,
        out: MutableTransform3D
    ) {
        if (!config.enabled) {
            out.resetIdentity()
            return
        }
        val fov = safeFinite(config.perspectiveFov, 50f).coerceIn(14f, 110f)
        val ax = safeFinite(config.anchorX, 0f).coerceIn(-0.5f, 0.5f)
        val ay = safeFinite(config.anchorY, 0f).coerceIn(-0.5f, 0.5f)
        out.anchorX = ax
        out.anchorY = ay
        out.perspectiveFov = fov

        val kfSize = sortedKeyframes.size
        if (kfSize == 0) {
            out.posX = safeFinite(config.posX, 0f)
            out.posY = safeFinite(config.posY, 0f)
            out.posZ = safeFinite(config.posZ, 0f)
            out.rotX = safeFinite(config.rotX, 0f)
            out.rotY = safeFinite(config.rotY, 0f)
            out.rotZ = safeFinite(config.rotZ, 0f)
            out.scaleX = safeFinite(config.scaleX, 1f).coerceIn(0.1f, 4.0f)
            out.scaleY = safeFinite(config.scaleY, 1f).coerceIn(0.1f, 4.0f)
            return
        }
        if (kfSize == 1 || timeMs <= sortedKeyframes[0].timeMs) {
            val k = sortedKeyframes[0]
            out.posX = k.posX; out.posY = k.posY; out.posZ = k.posZ
            out.rotX = k.rotX; out.rotY = k.rotY; out.rotZ = k.rotZ
            out.scaleX = k.scaleX.coerceIn(0.1f, 4.0f)
            out.scaleY = k.scaleY.coerceIn(0.1f, 4.0f)
            return
        }
        val last = sortedKeyframes[kfSize - 1]
        if (timeMs >= last.timeMs) {
            out.posX = last.posX; out.posY = last.posY; out.posZ = last.posZ
            out.rotX = last.rotX; out.rotY = last.rotY; out.rotZ = last.rotZ
            out.scaleX = last.scaleX.coerceIn(0.1f, 4.0f)
            out.scaleY = last.scaleY.coerceIn(0.1f, 4.0f)
            return
        }

        // Fast binary search for bracketing keyframes [lo, hi]
        var lo = 0
        var hi = kfSize - 1
        while (lo + 1 < hi) {
            val mid = (lo + hi) ushr 1
            if (sortedKeyframes[mid].timeMs <= timeMs) lo = mid else hi = mid
        }
        val a = sortedKeyframes[lo]
        val b = sortedKeyframes[hi]
        val span = (b.timeMs - a.timeMs).coerceAtLeast(1L)
        val rawT = ((timeMs - a.timeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        val easedT = a.easing.evaluate(rawT)

        out.posX = lerp(a.posX, b.posX, easedT)
        out.posY = lerp(a.posY, b.posY, easedT)
        out.posZ = lerp(a.posZ, b.posZ, easedT)
        out.rotX = lerp(a.rotX, b.rotX, easedT)
        out.rotY = lerp(a.rotY, b.rotY, easedT)
        out.rotZ = lerp(a.rotZ, b.rotZ, easedT)
        out.scaleX = lerp(a.scaleX, b.scaleX, easedT).coerceIn(0.1f, 4.0f)
        out.scaleY = lerp(a.scaleY, b.scaleY, easedT).coerceIn(0.1f, 4.0f)
    }

    /**
     * Evaluates a single layer's local 3D transform at [timeMs] using binary search on [sortedKeyframes].
     */
    fun evaluateLocal(
        config: Transform3DConfig,
        timeMs: Long,
        sortedKeyframes: List<Transform3DKeyframe> = config.keyframes.sortedBy { it.timeMs }
    ): EvaluatedTransform3D {
        val scratch = MutableTransform3D()
        evaluateLocalInto(config, timeMs, sortedKeyframes, scratch)
        return scratch.toImmutable()
    }

    /**
     * Pre-compiles the cycle-free hierarchy chain [self, parent, grandparent, ...] with pre-sorted keyframes
     * once at shader initialization time so per-frame GL evaluation allocates zero heap objects.
     */
    fun compileHierarchyChain(
        layerId: String,
        config: Transform3DConfig,
        parentLookup: Map<String, Transform3DConfig>
    ): List<CompiledTransform3DNode> {
        val chain = ArrayList<CompiledTransform3DNode>(4)
        chain.add(CompiledTransform3DNode(layerId, config, config.keyframes.sortedBy { it.timeMs }))
        var currentParentId = config.parentLayerId
        val visited = HashSet<String>(4).apply { add(layerId) }
        var depth = 0
        while (currentParentId != null && depth < 8) {
            if (!visited.add(currentParentId)) break
            val parentCfg = parentLookup[currentParentId] ?: break
            chain.add(
                CompiledTransform3DNode(
                    layerId = currentParentId,
                    fallbackConfig = parentCfg,
                    sortedKeyframes = parentCfg.keyframes.sortedBy { it.timeMs }
                )
            )
            currentParentId = parentCfg.parentLayerId
            depth++
        }
        return chain
    }

    /**
     * Evaluates a pre-compiled parent-child hierarchy into [out] with ZERO heap allocations,
     * applying full 3D (Rz * Ry * Rx) parent orbital rotation and live override lookups.
     */
    fun evaluateCompiledChainInto(
        chain: List<CompiledTransform3DNode>,
        timeMs: Long,
        readLiveOverrides: Boolean,
        out: MutableTransform3D,
        parentScratch: MutableTransform3D
    ) {
        if (chain.isEmpty()) {
            out.resetIdentity()
            return
        }
        val selfNode = chain[0]
        val selfCfg = (if (readLiveOverrides) LiveTransform3DStore.get(selfNode.layerId) else null)
            ?: selfNode.fallbackConfig
        val selfKfs = if (selfCfg === selfNode.fallbackConfig) selfNode.sortedKeyframes else selfCfg.keyframes
        evaluateLocalInto(selfCfg, timeMs, selfKfs, out)

        for (i in 1 until chain.size) {
            val pNode = chain[i]
            val pCfg = (if (readLiveOverrides) LiveTransform3DStore.get(pNode.layerId) else null)
                ?: pNode.fallbackConfig
            if (!pCfg.enabled) continue
            val pKfs = if (pCfg === pNode.fallbackConfig) pNode.sortedKeyframes else pCfg.keyframes
            evaluateLocalInto(pCfg, timeMs, pKfs, parentScratch)
            applyParentTransformInPlace(child = out, parent = parentScratch)
        }
    }

    /**
     * Composes [parent]'s full 3D transform (scale + Rz * Ry * Rx rotation + translation) onto [child] in place.
     */
    private fun applyParentTransformInPlace(child: MutableTransform3D, parent: MutableTransform3D) {
        val rx = Math.toRadians(parent.rotX.toDouble())
        val ry = Math.toRadians(parent.rotY.toDouble())
        val rz = Math.toRadians(parent.rotZ.toDouble())
        val cx = cos(rx).toFloat(); val sx = sin(rx).toFloat()
        val cy = cos(ry).toFloat(); val sy = sin(ry).toFloat()
        val cz = cos(rz).toFloat(); val sz = sin(rz).toFloat()

        // R = Rz * Ry * Rx
        val r00 = cz * cy
        val r10 = sz * cy
        val r20 = -sy
        val r01 = cz * sy * sx - sz * cx
        val r11 = sz * sy * sx + cz * cx
        val r21 = cy * sx
        val r02 = cz * sy * cx + sz * sx
        val r12 = sz * sy * cx - cz * sx
        val r22 = cy * cx

        val px = child.posX * parent.scaleX
        val py = child.posY * parent.scaleY
        val pz = child.posZ

        val rotXPos = r00 * px + r01 * py + r02 * pz
        val rotYPos = r10 * px + r11 * py + r12 * pz
        val rotZPos = r20 * px + r21 * py + r22 * pz

        child.posX = (parent.posX + rotXPos).coerceIn(-3f, 3f)
        child.posY = (parent.posY + rotYPos).coerceIn(-3f, 3f)
        child.posZ = (parent.posZ + rotZPos).coerceIn(-2.5f, 1.5f)
        child.rotX = (parent.rotX + child.rotX).coerceIn(-360f, 360f)
        child.rotY = (parent.rotY + child.rotY).coerceIn(-360f, 360f)
        child.rotZ = (parent.rotZ + child.rotZ).coerceIn(-360f, 360f)
        child.scaleX = (parent.scaleX * child.scaleX).coerceIn(0.05f, 5.0f)
        child.scaleY = (parent.scaleY * child.scaleY).coerceIn(0.05f, 5.0f)
        child.perspectiveFov = parent.perspectiveFov
    }

    /**
     * Resolves parent-child 3D hierarchy (including Null Objects) safely with cycle protection.
     */
    fun resolveWorldTransform(
        layerId: String,
        config: Transform3DConfig,
        timeMs: Long,
        parentLookup: Map<String, Transform3DConfig>,
        readLiveOverrides: Boolean = false
    ): EvaluatedTransform3D {
        val out = MutableTransform3D()
        val parentScratch = MutableTransform3D()
        val effectiveSelf = (if (readLiveOverrides) LiveTransform3DStore.get(layerId) else null) ?: config
        evaluateLocalInto(effectiveSelf, timeMs, effectiveSelf.keyframes.sortedBy { it.timeMs }, out)

        var currentParentId = effectiveSelf.parentLayerId
        val visited = HashSet<String>(4).apply { add(layerId) }
        var depth = 0
        while (currentParentId != null && depth < 8) {
            if (!visited.add(currentParentId)) break // Cycle guard
            val parentCfg = (if (readLiveOverrides) LiveTransform3DStore.get(currentParentId) else null)
                ?: parentLookup[currentParentId]
                ?: break
            if (parentCfg.enabled) {
                evaluateLocalInto(parentCfg, timeMs, parentCfg.keyframes.sortedBy { it.timeMs }, parentScratch)
                applyParentTransformInPlace(child = out, parent = parentScratch)
            }
            currentParentId = parentCfg.parentLayerId
            depth++
        }
        return out.toImmutable()
    }

    /**
     * Returns true if [config] or any ancestor in [parentLookup] has animated 3D keyframes.
     */
    fun hasAnimatedHierarchy(
        layerId: String,
        config: Transform3DConfig,
        parentLookup: Map<String, Transform3DConfig>
    ): Boolean {
        if (config.keyframes.isNotEmpty()) return true
        var cursor = config.parentLayerId
        val visited = HashSet<String>(4).apply { add(layerId) }
        var depth = 0
        while (cursor != null && depth < 8) {
            if (!visited.add(cursor)) break
            val p = parentLookup[cursor] ?: break
            if (p.enabled && p.keyframes.isNotEmpty()) return true
            cursor = p.parentLayerId
            depth++
        }
        return false
    }

    /**
     * Checks whether assigning [candidateParentId] to [childId] would create a cycle.
     */
    fun wouldCreateCycle(
        childId: String,
        candidateParentId: String?,
        parentLookup: Map<String, Transform3DConfig>
    ): Boolean {
        if (candidateParentId == null) return false
        if (candidateParentId == childId) return true
        var cursor: String? = candidateParentId
        val visited = HashSet<String>(6).apply { add(childId) }
        var steps = 0
        while (cursor != null && steps < 12) {
            if (!visited.add(cursor)) return true
            cursor = parentLookup[cursor]?.parentLayerId
            steps++
        }
        return false
    }

    /**
     * Builds a column-major 4x4 OpenGL MVP matrix into [outMvp] with zero allocations from immutable [eval].
     */
    fun buildMvpMatrixInto(
        outMvp: FloatArray,
        scratchA: FloatArray,
        scratchB: FloatArray,
        eval: EvaluatedTransform3D,
        aspectRatio: Float
    ) {
        buildMvpMatrixRawInto(
            outMvp = outMvp,
            scratchA = scratchA,
            scratchB = scratchB,
            posX = eval.posX,
            posY = eval.posY,
            posZ = eval.posZ,
            rotX = eval.rotX,
            rotY = eval.rotY,
            rotZ = eval.rotZ,
            scaleX = eval.scaleX,
            scaleY = eval.scaleY,
            anchorX = eval.anchorX,
            anchorY = eval.anchorY,
            perspectiveFov = eval.perspectiveFov,
            aspectRatio = aspectRatio
        )
    }

    /**
     * Zero-allocation MVP builder directly from mutable [eval] scratch struct for 60 FPS GL render loop.
     */
    fun buildMvpMatrixFromMutableInto(
        outMvp: FloatArray,
        scratchA: FloatArray,
        scratchB: FloatArray,
        eval: MutableTransform3D,
        aspectRatio: Float
    ) {
        buildMvpMatrixRawInto(
            outMvp = outMvp,
            scratchA = scratchA,
            scratchB = scratchB,
            posX = eval.posX,
            posY = eval.posY,
            posZ = eval.posZ,
            rotX = eval.rotX,
            rotY = eval.rotY,
            rotZ = eval.rotZ,
            scaleX = eval.scaleX,
            scaleY = eval.scaleY,
            anchorX = eval.anchorX,
            anchorY = eval.anchorY,
            perspectiveFov = eval.perspectiveFov,
            aspectRatio = aspectRatio
        )
    }

    private fun buildMvpMatrixRawInto(
        outMvp: FloatArray,
        scratchA: FloatArray,
        scratchB: FloatArray,
        posX: Float,
        posY: Float,
        posZ: Float,
        rotX: Float,
        rotY: Float,
        rotZ: Float,
        scaleX: Float,
        scaleY: Float,
        anchorX: Float,
        anchorY: Float,
        perspectiveFov: Float,
        aspectRatio: Float
    ) {
        val safeAspect = safeFinite(aspectRatio, 1f).coerceIn(0.25f, 4.0f)
        val fovRad = Math.toRadians(safeFinite(perspectiveFov, 50f).coerceIn(14f, 110f).toDouble())
        val f = (1.0 / tan(fovRad * 0.5)).toFloat().coerceIn(0.4f, 8.0f)
        val camDist = f
        val near = 0.08f
        val far = 30.0f

        java.util.Arrays.fill(scratchA, 0f)
        scratchA[0] = f / safeAspect
        scratchA[5] = f
        scratchA[10] = (far + near) / (near - far)
        scratchA[11] = -1f
        scratchA[14] = (2f * far * near) / (near - far)

        val rx = Math.toRadians(safeFinite(rotX, 0f).toDouble())
        val ry = Math.toRadians(safeFinite(rotY, 0f).toDouble())
        val rz = Math.toRadians(safeFinite(rotZ, 0f).toDouble())
        val cx = cos(rx).toFloat(); val sx = sin(rx).toFloat()
        val cy = cos(ry).toFloat(); val sy = sin(ry).toFloat()
        val cz = cos(rz).toFloat(); val sz = sin(rz).toFloat()

        val r00 = cz * cy
        val r10 = sz * cy
        val r20 = -sy

        val r01 = cz * sy * sx - sz * cx
        val r11 = sz * sy * sx + cz * cx
        val r21 = cy * sx

        val r02 = cz * sy * cx + sz * sx
        val r12 = sz * sy * cx - cz * sx
        val r22 = cy * cx

        val clampedScaleX = safeFinite(scaleX, 1f).coerceIn(0.05f, 5.0f)
        val clampedScaleY = safeFinite(scaleY, 1f).coerceIn(0.05f, 5.0f)
        val scX = clampedScaleX * safeAspect
        val scY = clampedScaleY

        val ax = safeFinite(anchorX, 0f).coerceIn(-0.5f, 0.5f) * 2f * safeAspect
        val ay = safeFinite(anchorY, 0f).coerceIn(-0.5f, 0.5f) * 2f

        val tx = safeFinite(posX, 0f) * safeAspect + ax
        val ty = safeFinite(posY, 0f) + ay
        val tz = -camDist + safeFinite(posZ, 0f) * (camDist * 0.55f)

        val px = -ax * clampedScaleX
        val py = -ay * clampedScaleY
        val offX = r00 * px + r01 * py
        val offY = r10 * px + r11 * py
        val offZ = r20 * px + r21 * py

        scratchB[0] = r00 * scX; scratchB[4] = r01 * scY; scratchB[8] = r02;  scratchB[12] = tx + offX
        scratchB[1] = r10 * scX; scratchB[5] = r11 * scY; scratchB[9] = r12;  scratchB[13] = ty + offY
        scratchB[2] = r20 * scX; scratchB[6] = r21 * scY; scratchB[10] = r22; scratchB[14] = tz + offZ
        scratchB[3] = 0f;        scratchB[7] = 0f;        scratchB[11] = 0f;  scratchB[15] = 1f

        multiply4x4(outMvp, scratchA, scratchB)
    }

    /**
     * Zero-allocation projection of a 3D world point onto 2D viewport pixel coordinates into [outXy].
     * Returns true if the point is in front of the near plane and valid.
     */
    fun projectPointInto(
        x: Float,
        y: Float,
        z: Float,
        fovDeg: Float,
        stageWidth: Float,
        stageHeight: Float,
        outXy: FloatArray
    ): Boolean {
        if (stageWidth <= 1f || stageHeight <= 1f) return false
        val aspect = (stageWidth / stageHeight).coerceIn(0.25f, 4.0f)
        val fovRad = Math.toRadians(fovDeg.coerceIn(14f, 110f).toDouble())
        val f = (1.0 / tan(fovRad * 0.5)).toFloat().coerceIn(0.4f, 8.0f)
        val zCam = z - f
        if (zCam >= -0.05f) return false
        val invNegZ = 1f / (-zCam)
        val ndcX = (x * (f / aspect)) * invNegZ
        val ndcY = (y * f) * invNegZ
        if (!ndcX.isFinite() || !ndcY.isFinite()) return false
        outXy[0] = (ndcX * 0.5f + 0.5f) * stageWidth
        outXy[1] = (0.5f - ndcY * 0.5f) * stageHeight
        return true
    }

    /**
     * Convenience projection returning a Pair for callers & unit tests.
     */
    fun projectPointToScreen(
        x: Float,
        y: Float,
        z: Float,
        fovDeg: Float,
        stageWidth: Float,
        stageHeight: Float
    ): Pair<Float, Float>? {
        val xy = FloatArray(2)
        return if (projectPointInto(x, y, z, fovDeg, stageWidth, stageHeight, xy)) {
            xy[0] to xy[1]
        } else null
    }

    private fun multiply4x4(out: FloatArray, a: FloatArray, b: FloatArray) {
        for (col in 0..3) {
            val c4 = col * 4
            val b0 = b[c4]
            val b1 = b[c4 + 1]
            val b2 = b[c4 + 2]
            val b3 = b[c4 + 3]
            out[c4] = a[0] * b0 + a[4] * b1 + a[8] * b2 + a[12] * b3
            out[c4 + 1] = a[1] * b0 + a[5] * b1 + a[9] * b2 + a[13] * b3
            out[c4 + 2] = a[2] * b0 + a[6] * b1 + a[10] * b2 + a[14] * b3
            out[c4 + 3] = a[3] * b0 + a[7] * b1 + a[11] * b2 + a[15] * b3
        }
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun safeFinite(v: Float, fallback: Float): Float = if (v.isFinite()) v else fallback

    /**
     * Converts a 35mm cinema lens focal length (16mm ultra-wide .. 135mm telephoto)
     * into vertical/horizontal perspective FOV degrees cleanly monotonic across the range.
     */
    fun focalLengthMmToFovDeg(focalMm: Float): Float {
        val safeMm = safeFinite(focalMm, 35f).coerceIn(16f, 135f)
        val fovDeg = (2.0 * atan(36.0 / (2.0 * safeMm)) * 180.0 / PI).toFloat()
        return fovDeg.coerceIn(14f, 105f)
    }

    fun upsertCamera3DKeyframe(
        existing: List<Camera3DKeyframe>,
        timeMs: Long,
        camera3D: Camera3DConfig,
        snapThresholdMs: Long = 100L
    ): List<Camera3DKeyframe> {
        val safeTime = timeMs.coerceAtLeast(0L)
        val filtered = existing.filterNot { abs(it.timeMs - safeTime) <= snapThresholdMs }
        val newKf = Camera3DKeyframe(
            timeMs = safeTime,
            panX = safeFinite(camera3D.panX, 0f).coerceIn(-1.5f, 1.5f),
            panY = safeFinite(camera3D.panY, 0f).coerceIn(-1.5f, 1.5f),
            panZ = safeFinite(camera3D.panZ, 0f).coerceIn(-1.5f, 1.2f),
            tiltXDeg = safeFinite(camera3D.tiltXDeg, 0f).coerceIn(-60f, 60f),
            orbitYDeg = safeFinite(camera3D.orbitYDeg, 0f).coerceIn(-90f, 90f),
            rollZDeg = safeFinite(camera3D.rollZDeg, 0f).coerceIn(-90f, 90f),
            focalLengthMm = safeFinite(camera3D.focalLengthMm, 35f).coerceIn(16f, 135f),
            focalDistanceZ = safeFinite(camera3D.focalDistanceZ, 0f).coerceIn(-1.5f, 1.0f),
            apertureBlur = safeFinite(camera3D.apertureBlur, 0f).coerceIn(0f, 1f)
        )
        return (filtered + newKf).sortedBy { it.timeMs }
    }

    fun removeCamera3DKeyframeNear(
        existing: List<Camera3DKeyframe>,
        timeMs: Long,
        snapThresholdMs: Long = 150L
    ): List<Camera3DKeyframe> {
        return existing.filterNot { abs(it.timeMs - timeMs) <= snapThresholdMs }
    }

    /**
     * Evaluates global 3D cinematic camera (keyframes + procedural orbital motion path + lens + DoF)
     * into [out] with zero heap allocations for 60fps OpenGL & 3D Canvas rendering.
     */
    fun evaluateCamera3DInto(
        camera3D: Camera3DConfig,
        timeMs: Long,
        sortedKeyframes: List<Camera3DKeyframe>,
        out: MutableCamera3D
    ) {
        if (!camera3D.enabled) {
            out.reset()
            return
        }
        out.enabled = true
        val kfSize = sortedKeyframes.size
        if (kfSize == 0) {
            out.panX = safeFinite(camera3D.panX, 0f)
            out.panY = safeFinite(camera3D.panY, 0f)
            out.panZ = safeFinite(camera3D.panZ, 0f)
            out.tiltXDeg = safeFinite(camera3D.tiltXDeg, 0f)
            out.orbitYDeg = safeFinite(camera3D.orbitYDeg, 0f)
            out.rollZDeg = safeFinite(camera3D.rollZDeg, 0f)
            out.focalLengthMm = safeFinite(camera3D.focalLengthMm, 35f).coerceIn(16f, 135f)
            out.focalDistanceZ = safeFinite(camera3D.focalDistanceZ, 0f)
            out.apertureBlur = safeFinite(camera3D.apertureBlur, 0f).coerceIn(0f, 1f)
        } else if (kfSize == 1 || timeMs <= sortedKeyframes[0].timeMs) {
            val k = sortedKeyframes[0]
            out.panX = k.panX; out.panY = k.panY; out.panZ = k.panZ
            out.tiltXDeg = k.tiltXDeg; out.orbitYDeg = k.orbitYDeg; out.rollZDeg = k.rollZDeg
            out.focalLengthMm = k.focalLengthMm.coerceIn(16f, 135f)
            out.focalDistanceZ = k.focalDistanceZ
            out.apertureBlur = k.apertureBlur.coerceIn(0f, 1f)
        } else {
            val last = sortedKeyframes[kfSize - 1]
            if (timeMs >= last.timeMs) {
                out.panX = last.panX; out.panY = last.panY; out.panZ = last.panZ
                out.tiltXDeg = last.tiltXDeg; out.orbitYDeg = last.orbitYDeg; out.rollZDeg = last.rollZDeg
                out.focalLengthMm = last.focalLengthMm.coerceIn(16f, 135f)
                out.focalDistanceZ = last.focalDistanceZ
                out.apertureBlur = last.apertureBlur.coerceIn(0f, 1f)
            } else {
                var lo = 0
                var hi = kfSize - 1
                while (lo + 1 < hi) {
                    val mid = (lo + hi) ushr 1
                    if (sortedKeyframes[mid].timeMs <= timeMs) lo = mid else hi = mid
                }
                val a = sortedKeyframes[lo]
                val b = sortedKeyframes[hi]
                val span = (b.timeMs - a.timeMs).coerceAtLeast(1L)
                val rawT = ((timeMs - a.timeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                val easedT = rawT * rawT * (3f - 2f * rawT)
                out.panX = lerp(a.panX, b.panX, easedT)
                out.panY = lerp(a.panY, b.panY, easedT)
                out.panZ = lerp(a.panZ, b.panZ, easedT)
                out.tiltXDeg = lerp(a.tiltXDeg, b.tiltXDeg, easedT)
                out.orbitYDeg = lerp(a.orbitYDeg, b.orbitYDeg, easedT)
                out.rollZDeg = lerp(a.rollZDeg, b.rollZDeg, easedT)
                out.focalLengthMm = lerp(a.focalLengthMm, b.focalLengthMm, easedT).coerceIn(16f, 135f)
                out.focalDistanceZ = lerp(a.focalDistanceZ, b.focalDistanceZ, easedT)
                out.apertureBlur = lerp(a.apertureBlur, b.apertureBlur, easedT).coerceIn(0f, 1f)
            }
        }

        if (camera3D.orbitPath != CameraOrbitPath.NONE) {
            val tSec = timeMs.coerceAtLeast(0L) / 1000.0
            val speed = safeFinite(camera3D.orbitSpeed, 0.45f).coerceIn(0.05f, 2.5f)
            val rad = safeFinite(camera3D.orbitRadius, 0.40f).coerceIn(0.05f, 1.0f)
            val theta = tSec * speed * 2.0 * PI
            val s = sin(theta).toFloat()
            val c = cos(theta).toFloat()
            when (camera3D.orbitPath) {
                CameraOrbitPath.NONE -> Unit
                CameraOrbitPath.CIRCLE_ORBIT -> {
                    out.panX = (out.panX + s * rad * 0.65f).coerceIn(-2.0f, 2.0f)
                    out.panZ = (out.panZ + (c - 1f) * rad * 0.42f).coerceIn(-2.0f, 1.5f)
                    out.orbitYDeg = (out.orbitYDeg + s * (20f * rad)).coerceIn(-120f, 120f)
                }
                CameraOrbitPath.HELIX_DOLLY -> {
                    out.panX = (out.panX + s * rad * 0.55f).coerceIn(-2.0f, 2.0f)
                    out.panY = (out.panY + sin(theta * 0.5).toFloat() * rad * 0.35f).coerceIn(-2.0f, 2.0f)
                    out.panZ = (out.panZ + c * rad * 0.48f).coerceIn(-2.0f, 1.5f)
                    out.orbitYDeg = (out.orbitYDeg + s * (16f * rad)).coerceIn(-120f, 120f)
                    out.tiltXDeg = (out.tiltXDeg + c * (8f * rad)).coerceIn(-80f, 80f)
                }
                CameraOrbitPath.FIGURE_EIGHT -> {
                    out.panX = (out.panX + s * rad * 0.65f).coerceIn(-2.0f, 2.0f)
                    out.panY = (out.panY + sin(2.0 * theta).toFloat() * rad * 0.32f).coerceIn(-2.0f, 2.0f)
                    out.orbitYDeg = (out.orbitYDeg + s * (14f * rad)).coerceIn(-120f, 120f)
                    out.rollZDeg = (out.rollZDeg + c * (7f * rad)).coerceIn(-90f, 90f)
                }
                CameraOrbitPath.VERTIGO_DOLLY -> {
                    // Hitchcock dolly-zoom: pushes Z while counter-zooming focal length
                    out.panZ = (out.panZ + s * rad * 0.52f).coerceIn(-2.0f, 1.5f)
                    out.focalLengthMm = (out.focalLengthMm * (1f + s * rad * 0.65f)).coerceIn(16f, 135f)
                }
                CameraOrbitPath.PENDULUM_ARC -> {
                    out.panX = (out.panX + s * rad * 0.48f).coerceIn(-2.0f, 2.0f)
                    out.orbitYDeg = (out.orbitYDeg + s * (22f * rad)).coerceIn(-120f, 120f)
                    out.rollZDeg = (out.rollZDeg + s * (8f * rad)).coerceIn(-90f, 90f)
                }
            }
        }
    }

    fun evaluateCamera3D(
        camera3D: Camera3DConfig,
        timeMs: Long,
        sortedKeyframes: List<Camera3DKeyframe> = camera3D.keyframes.sortedBy { it.timeMs }
    ): EvaluatedCamera3D {
        val scratch = MutableCamera3D()
        evaluateCamera3DInto(camera3D, timeMs, sortedKeyframes, scratch)
        return scratch.toImmutable()
    }
}

/**
 * Hardware-accelerated OpenGL ES 2.0 3D Perspective Transform GlEffect for Media3
 * preview and MP4 export.
 * - Pre-compiles parent-child chains & sorted keyframes once at init (zero GC per frame)
 * - Caches MVP matrix on static frames (zero trig/matrix math when unchanged)
 * - Reads lock-free LiveTransform3DStore during preview for instant 60 FPS Gizmo/Slider feedback
 *   without rebuilding CompositionPlayer!
 */
@UnstableApi
class Transform3DGlEffect(
    private val layerId: String,
    private val config: Transform3DConfig,
    private val clipSpeed: Float = 1.0f,
    private val parentLookup: Map<String, Transform3DConfig> = emptyMap(),
    private val allowLiveOverrides: Boolean = true,
    private val camera3D: Camera3DConfig = Camera3DConfig()
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return Transform3DShaderProgram(
            useHdr = useHdr,
            layerId = layerId,
            config = config,
            clipSpeed = clipSpeed.coerceIn(0.25f, 4.0f),
            parentLookup = parentLookup,
            allowLiveOverrides = allowLiveOverrides,
            camera3D = camera3D
        )
    }

    private class Transform3DShaderProgram(
        useHdr: Boolean,
        layerId: String,
        config: Transform3DConfig,
        private val clipSpeed: Float,
        parentLookup: Map<String, Transform3DConfig>,
        private val allowLiveOverrides: Boolean,
        private val camera3D: Camera3DConfig
    ) : BaseGlShaderProgram(useHdr, 1) {

        private val glProgram = GlProgram(VERTEX_SHADER_3D, FRAGMENT_SHADER_3D).apply {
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

        // Pre-compiled hierarchy chain + pre-allocated scratch buffers: ZERO heap allocations at 60fps
        private val compiledChain = Transform3DEngine.compileHierarchyChain(layerId, config, parentLookup)
        private val sortedCamKeyframes = camera3D.keyframes.sortedBy { it.timeMs }
        private val hasAnimatedCamera = camera3D.enabled &&
            (camera3D.orbitPath != CameraOrbitPath.NONE || sortedCamKeyframes.isNotEmpty())
        private val hasAnyKeyframes = compiledChain.any { it.sortedKeyframes.isNotEmpty() } || hasAnimatedCamera
        private val evaluatedScratch = MutableTransform3D()
        private val parentScratch = MutableTransform3D()
        private val camScratch = MutableCamera3D()
        private val mvpMatrix = FloatArray(16)
        private val scratchA = FloatArray(16)
        private val scratchB = FloatArray(16)
        private val texelSize = floatArrayOf(1f / 1080f, 1f / 1920f)
        private var frameAspect = 16f / 9f
        private var lastLiveVersion = -1L
        private var hasCachedStaticMvp = false
        private var cachedDofBlur = 0f

        override fun configure(inputWidth: Int, inputHeight: Int): Size {
            val w = inputWidth.coerceAtLeast(2)
            val h = inputHeight.coerceAtLeast(2)
            frameAspect = (w.toFloat() / h.toFloat()).coerceIn(0.25f, 4.0f)
            texelSize[0] = 1f / w.toFloat()
            texelSize[1] = 1f / h.toFloat()
            hasCachedStaticMvp = false
            return Size(w, h)
        }

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            val currentLiveVersion = if (allowLiveOverrides) LiveTransform3DStore.version else 0L
            val needsRecompute = hasAnyKeyframes || !hasCachedStaticMvp || currentLiveVersion != lastLiveVersion

            if (needsRecompute) {
                val rawTimeMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
                val editedTimeMs = (rawTimeMs / clipSpeed).toLong()
                Transform3DEngine.evaluateCompiledChainInto(
                    chain = compiledChain,
                    timeMs = editedTimeMs,
                    readLiveOverrides = allowLiveOverrides,
                    out = evaluatedScratch,
                    parentScratch = parentScratch
                )
                if (camera3D.enabled) {
                    Transform3DEngine.evaluateCamera3DInto(
                        camera3D = camera3D,
                        timeMs = rawTimeMs,
                        sortedKeyframes = sortedCamKeyframes,
                        out = camScratch
                    )
                    evaluatedScratch.posX = (evaluatedScratch.posX - camScratch.panX).coerceIn(-3f, 3f)
                    evaluatedScratch.posY = (evaluatedScratch.posY - camScratch.panY).coerceIn(-3f, 3f)
                    evaluatedScratch.posZ = (evaluatedScratch.posZ - camScratch.panZ).coerceIn(-2.5f, 1.5f)
                    evaluatedScratch.rotX = (evaluatedScratch.rotX + camScratch.tiltXDeg).coerceIn(-360f, 360f)
                    evaluatedScratch.rotY = (evaluatedScratch.rotY + camScratch.orbitYDeg).coerceIn(-360f, 360f)
                    evaluatedScratch.rotZ = (evaluatedScratch.rotZ + camScratch.rollZDeg).coerceIn(-360f, 360f)
                    val lensFov = Transform3DEngine.focalLengthMmToFovDeg(camScratch.focalLengthMm)
                    evaluatedScratch.perspectiveFov = if (abs(evaluatedScratch.perspectiveFov - 50f) > 2f) {
                        ((evaluatedScratch.perspectiveFov + lensFov) * 0.5f).coerceIn(14f, 105f)
                    } else {
                        lensFov
                    }
                    val zDelta = abs(evaluatedScratch.posZ - camScratch.focalDistanceZ)
                    cachedDofBlur = (zDelta * camScratch.apertureBlur * 1.65f).coerceIn(0f, 1f)
                } else {
                    cachedDofBlur = 0f
                }
                Transform3DEngine.buildMvpMatrixFromMutableInto(
                    outMvp = mvpMatrix,
                    scratchA = scratchA,
                    scratchB = scratchB,
                    eval = evaluatedScratch,
                    aspectRatio = frameAspect
                )
                lastLiveVersion = currentLiveVersion
                hasCachedStaticMvp = true
            }

            GLES20.glClearColor(0f, 0f, 0f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatsUniform("uMvpMatrix", mvpMatrix)
            glProgram.setFloatsUniform("uTexelSize", texelSize)
            glProgram.setFloatUniform("uDofBlur", cachedDofBlur)
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }

        override fun release() {
            runCatching { super.release() }
            glProgram.deleteSafely()
        }
    }

    private companion object {
        const val VERTEX_SHADER_3D = """
            attribute vec4 aFramePosition;
            attribute vec4 aTexSamplingCoord;
            uniform mat4 uMvpMatrix;
            varying vec2 vTexSamplingCoord;
            void main() {
              gl_Position = uMvpMatrix * aFramePosition;
              vTexSamplingCoord = aTexSamplingCoord.xy;
            }
        """

        const val FRAGMENT_SHADER_3D = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform vec2 uTexelSize;
            uniform float uDofBlur;
            varying vec2 vTexSamplingCoord;
            void main() {
              if (vTexSamplingCoord.x < 0.0 || vTexSamplingCoord.x > 1.0 ||
                  vTexSamplingCoord.y < 0.0 || vTexSamplingCoord.y > 1.0) {
                gl_FragColor = vec4(0.0, 0.0, 0.0, 0.0);
                return;
              }
              if (uDofBlur > 0.01) {
                vec2 r = uTexelSize * (2.5 + uDofBlur * 11.0);
                vec2 d = r * 0.7071;
                vec4 c0 = texture2D(uTexSampler, vTexSamplingCoord);
                vec4 c1 = texture2D(uTexSampler, clamp(vTexSamplingCoord + vec2(r.x, 0.0), 0.0, 1.0));
                vec4 c2 = texture2D(uTexSampler, clamp(vTexSamplingCoord - vec2(r.x, 0.0), 0.0, 1.0));
                vec4 c3 = texture2D(uTexSampler, clamp(vTexSamplingCoord + vec2(0.0, r.y), 0.0, 1.0));
                vec4 c4 = texture2D(uTexSampler, clamp(vTexSamplingCoord - vec2(0.0, r.y), 0.0, 1.0));
                vec4 c5 = texture2D(uTexSampler, clamp(vTexSamplingCoord + d, 0.0, 1.0));
                vec4 c6 = texture2D(uTexSampler, clamp(vTexSamplingCoord - d, 0.0, 1.0));
                vec4 c7 = texture2D(uTexSampler, clamp(vTexSamplingCoord + vec2(d.x, -d.y), 0.0, 1.0));
                vec4 c8 = texture2D(uTexSampler, clamp(vTexSamplingCoord + vec2(-d.x, d.y), 0.0, 1.0));
                vec4 bokeh = c0 * 0.20 + (c1 + c2 + c3 + c4 + c5 + c6 + c7 + c8) * 0.10;
                // Subtle cinematic highlight bloom inside bokeh disc
                float luma = dot(bokeh.rgb, vec3(0.299, 0.587, 0.114));
                bokeh.rgb += smoothstep(0.62, 1.0, luma) * uDofBlur * 0.10;
                gl_FragColor = clamp(bokeh, 0.0, 1.0);
                return;
              }
              gl_FragColor = texture2D(uTexSampler, vTexSamplingCoord);
            }
        """
    }
}
