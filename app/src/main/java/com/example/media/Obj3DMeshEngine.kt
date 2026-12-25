package com.example.media

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import com.example.model.BuiltIn3DProp
import com.example.model.Camera3DConfig
import com.example.model.Material3DStyle
import com.example.model.Obj3DLayerItem
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class Vec3(val x: Float, val y: Float, val z: Float)

data class ObjFace(
    val a: Int,
    val b: Int,
    val c: Int,
    val nx: Float,
    val ny: Float,
    val nz: Float
)

data class ParsedObjMesh(
    val name: String,
    val vertices: List<Vec3>,
    val faces: List<ObjFace>
)

data class ProjectedTriangle3D(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val x3: Float,
    val y3: Float,
    val avgDepth: Float,
    val lightFactor: Float,
    val rimFactor: Float
)

/**
 * Pure Kotlin Wavefront `.obj` parser, built-in 3D procedural geometry builder,
 * software 3D perspective projector, and Canvas renderer shared by live preview
 * and Transformer MP4 export via `DrawingOverlayGlEffect`.
 */
object Obj3DMeshEngine {

    private val builtInCache = ConcurrentHashMap<BuiltIn3DProp, ParsedObjMesh>()
    private val customUriCache = ConcurrentHashMap<String, ParsedObjMesh>()
    private val failedUriCache = ConcurrentHashMap<String, Long>()

    fun getBuiltInMesh(prop: BuiltIn3DProp): ParsedObjMesh {
        return builtInCache.getOrPut(prop) { createBuiltInMesh(prop) }
    }

    fun resolveMesh(context: Context?, item: Obj3DLayerItem): ParsedObjMesh? {
        val uriStr = item.objUriString?.takeIf { it.isNotBlank() }
        if (uriStr != null) {
            customUriCache[uriStr]?.let { return it }
            if (context != null) {
                loadObjFromUri(context, uriStr, item.displayName)?.let { return it }
            }
        }
        return item.builtInProp?.let { getBuiltInMesh(it) }
    }

    fun cacheParsedObj(uriString: String, mesh: ParsedObjMesh) {
        failedUriCache.remove(uriString)
        customUriCache[uriString] = mesh
    }

    fun loadObjFromUri(
        context: Context,
        uriString: String,
        displayName: String = "Imported 3D Model"
    ): ParsedObjMesh? {
        customUriCache[uriString]?.let { return it }
        val lastFail = failedUriCache[uriString]
        if (lastFail != null && System.currentTimeMillis() - lastFail < 10_000L) {
            return null
        }
        val raw = runCatching {
            val uri = Uri.parse(uriString)
            val objPath = uri.path
            if (uri.scheme == "file" && !objPath.isNullOrBlank()) {
                File(objPath).takeIf { it.exists() }?.readText(Charsets.UTF_8)
            } else {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    // Cap read to ~2.5 MB to protect mobile memory
                    val chars = CharArray(2_500_000)
                    val read = it.read(chars)
                    if (read > 0) String(chars, 0, read) else ""
                }
            }
        }.getOrNull()

        val parsed = raw?.let { parseObjText(it, name = displayName) }
        if (parsed != null) {
            customUriCache[uriString] = parsed
            failedUriCache.remove(uriString)
        } else {
            failedUriCache[uriString] = System.currentTimeMillis()
        }
        return parsed
    }

    /**
     * Parses Wavefront `.obj` text into normalized, centered triangles.
     * Supports `v x y z`, positive & negative vertex indices (`f a b c`, `f a/vt/vn`, `f a//vn`),
     * and fan-triangulation for quads & n-gons.
     */
    fun parseObjText(
        rawText: String,
        maxVertices: Int = 2500,
        maxFaces: Int = 4500,
        name: String = "Imported OBJ"
    ): ParsedObjMesh? {
        if (rawText.isBlank()) return null
        val rawVerts = ArrayList<Vec3>(256)
        val rawIndices = ArrayList<Triple<Int, Int, Int>>(512)
        val faceIndices = ArrayList<Int>(8)

        rawText.lineSequence().forEach { lineRaw ->
            val line = lineRaw.trim()
            if (line.isEmpty() || line.startsWith('#')) return@forEach
            if (line.startsWith("v ") || line.startsWith("v\t")) {
                if (rawVerts.size >= maxVertices) return@forEach
                val parts = line.split(Regex("\\s+"))
                if (parts.size >= 4) {
                    val x = parts[1].toFloatOrNull()
                    val y = parts[2].toFloatOrNull()
                    val z = parts[3].toFloatOrNull()
                    if (x != null && y != null && z != null && x.isFinite() && y.isFinite() && z.isFinite()) {
                        rawVerts.add(Vec3(x, y, z))
                    }
                }
            } else if (line.startsWith("f ") || line.startsWith("f\t")) {
                if (rawIndices.size >= maxFaces || rawVerts.isEmpty()) return@forEach
                val parts = line.split(Regex("\\s+"))
                if (parts.size < 4) return@forEach
                faceIndices.clear()
                for (i in 1 until parts.size) {
                    val token = parts[i].substringBefore('/')
                    val parsedIdx = token.toIntOrNull() ?: continue
                    val resolved = if (parsedIdx > 0) parsedIdx - 1 else rawVerts.size + parsedIdx
                    if (resolved in rawVerts.indices) {
                        faceIndices.add(resolved)
                    }
                }
                if (faceIndices.size >= 3) {
                    val i0 = faceIndices[0]
                    for (k in 1 until faceIndices.size - 1) {
                        if (rawIndices.size >= maxFaces) break
                        rawIndices.add(Triple(i0, faceIndices[k], faceIndices[k + 1]))
                    }
                }
            }
        }

        if (rawVerts.isEmpty() || rawIndices.isEmpty()) return null
        return normalizeAndBuildMesh(name, rawVerts, rawIndices)
    }

    fun createBuiltInMesh(prop: BuiltIn3DProp): ParsedObjMesh {
        val verts = ArrayList<Vec3>()
        val tris = ArrayList<Triple<Int, Int, Int>>()

        when (prop) {
            BuiltIn3DProp.CUBE -> {
                verts.addAll(
                    listOf(
                        Vec3(-1f, -1f, -1f), Vec3(1f, -1f, -1f), Vec3(1f, 1f, -1f), Vec3(-1f, 1f, -1f),
                        Vec3(-1f, -1f, 1f), Vec3(1f, -1f, 1f), Vec3(1f, 1f, 1f), Vec3(-1f, 1f, 1f)
                    )
                )
                val quads = listOf(
                    intArrayOf(4, 5, 6, 7),
                    intArrayOf(1, 0, 3, 2),
                    intArrayOf(0, 4, 7, 3),
                    intArrayOf(5, 1, 2, 6),
                    intArrayOf(3, 7, 6, 2),
                    intArrayOf(0, 1, 5, 4)
                )
                quads.forEach { q ->
                    tris.add(Triple(q[0], q[1], q[2]))
                    tris.add(Triple(q[0], q[2], q[3]))
                }
            }

            BuiltIn3DProp.PYRAMID -> {
                verts.addAll(
                    listOf(
                        Vec3(0f, 1.15f, 0f),
                        Vec3(-1f, -0.85f, 1f),
                        Vec3(1f, -0.85f, 1f),
                        Vec3(1f, -0.85f, -1f),
                        Vec3(-1f, -0.85f, -1f)
                    )
                )
                tris.add(Triple(0, 1, 2))
                tris.add(Triple(0, 2, 3))
                tris.add(Triple(0, 3, 4))
                tris.add(Triple(0, 4, 1))
                tris.add(Triple(1, 4, 3))
                tris.add(Triple(1, 3, 2))
            }

            BuiltIn3DProp.OCTAHEDRON -> {
                verts.addAll(
                    listOf(
                        Vec3(0f, 1.2f, 0f),
                        Vec3(0f, -1.2f, 0f),
                        Vec3(1f, 0f, 0f),
                        Vec3(0f, 0f, 1f),
                        Vec3(-1f, 0f, 0f),
                        Vec3(0f, 0f, -1f)
                    )
                )
                tris.add(Triple(0, 3, 2))
                tris.add(Triple(0, 4, 3))
                tris.add(Triple(0, 5, 4))
                tris.add(Triple(0, 2, 5))
                tris.add(Triple(1, 2, 3))
                tris.add(Triple(1, 3, 4))
                tris.add(Triple(1, 4, 5))
                tris.add(Triple(1, 5, 2))
            }

            BuiltIn3DProp.SPHERE -> {
                val stacks = 9
                val slices = 14
                for (i in 0..stacks) {
                    val phi = PI * i / stacks
                    val y = cos(phi).toFloat()
                    val r = sin(phi).toFloat()
                    for (j in 0 until slices) {
                        val theta = 2.0 * PI * j / slices
                        verts.add(Vec3((r * cos(theta)).toFloat(), y, (r * sin(theta)).toFloat()))
                    }
                }
                for (i in 0 until stacks) {
                    for (j in 0 until slices) {
                        val nextJ = (j + 1) % slices
                        val a = i * slices + j
                        val b = i * slices + nextJ
                        val c = (i + 1) * slices + nextJ
                        val d = (i + 1) * slices + j
                        tris.add(Triple(a, d, c))
                        tris.add(Triple(a, c, b))
                    }
                }
            }

            BuiltIn3DProp.TORUS_RING -> {
                val majorSegs = 18
                val minorSegs = 10
                val majorR = 0.78f
                val minorR = 0.25f
                for (i in 0 until majorSegs) {
                    val u = 2.0 * PI * i / majorSegs
                    val cu = cos(u).toFloat()
                    val su = sin(u).toFloat()
                    for (j in 0 until minorSegs) {
                        val v = 2.0 * PI * j / minorSegs
                        val cv = cos(v).toFloat()
                        val sv = sin(v).toFloat()
                        val x = (majorR + minorR * cv) * cu
                        val y = (majorR + minorR * cv) * su
                        val z = minorR * sv
                        verts.add(Vec3(x, y, z))
                    }
                }
                for (i in 0 until majorSegs) {
                    val nextI = (i + 1) % majorSegs
                    for (j in 0 until minorSegs) {
                        val nextJ = (j + 1) % minorSegs
                        val a = i * minorSegs + j
                        val b = nextI * minorSegs + j
                        val c = nextI * minorSegs + nextJ
                        val d = i * minorSegs + nextJ
                        tris.add(Triple(a, b, c))
                        tris.add(Triple(a, c, d))
                    }
                }
            }

            BuiltIn3DProp.PLAY_PRISM -> {
                // Rounded 3D extruded Creator Play Plaque + Play triangle prism
                val basePoly = listOf(
                    -0.95f to 0.65f,
                    0.95f to 0.65f,
                    1.05f to 0f,
                    0.95f to -0.65f,
                    -0.95f to -0.65f,
                    -1.05f to 0f
                )
                addExtrudedPolygon(verts, tris, basePoly, halfDepth = 0.22f)
                // Raised inner play triangle on +Z
                val playTri = listOf(-0.28f to 0.36f, -0.28f to -0.36f, 0.42f to 0f)
                addExtrudedPolygon(verts, tris, playTri, halfDepth = 0.30f)
            }

            BuiltIn3DProp.STAR_BADGE -> {
                val starPts = ArrayList<Pair<Float, Float>>(10)
                for (i in 0 until 10) {
                    val ang = PI / 2.0 + i * PI / 5.0
                    val rad = if (i % 2 == 0) 1.0f else 0.44f
                    starPts.add((rad * cos(ang)).toFloat() to (rad * sin(ang)).toFloat())
                }
                addExtrudedPolygon(verts, tris, starPts, halfDepth = 0.22f)
            }

            BuiltIn3DProp.PHONE_FRAME -> {
                val frame = listOf(
                    -0.52f to 0.96f,
                    0.52f to 0.96f,
                    0.56f to 0.88f,
                    0.56f to -0.88f,
                    0.52f to -0.96f,
                    -0.52f to -0.96f,
                    -0.56f to -0.88f,
                    -0.56f to 0.88f
                )
                addExtrudedPolygon(verts, tris, frame, halfDepth = 0.10f)
                // Raised camera bump on back
                val camBump = listOf(
                    -0.42f to 0.82f,
                    -0.06f to 0.82f,
                    -0.06f to 0.46f,
                    -0.42f to 0.46f
                )
                addExtrudedPolygon(verts, tris, camBump, halfDepth = 0.14f)
            }
        }

        return normalizeAndBuildMesh(prop.label, verts, tris)
    }

    private fun addExtrudedPolygon(
        verts: MutableList<Vec3>,
        tris: MutableList<Triple<Int, Int, Int>>,
        poly: List<Pair<Float, Float>>,
        halfDepth: Float
    ) {
        val n = poly.size
        if (n < 3) return
        val frontCenterIdx = verts.size
        var cx = 0f
        var cy = 0f
        poly.forEach {
            cx += it.first
            cy += it.second
        }
        cx /= n
        cy /= n
        verts.add(Vec3(cx, cy, halfDepth))
        val backCenterIdx = verts.size
        verts.add(Vec3(cx, cy, -halfDepth))

        val frontStart = verts.size
        poly.forEach { verts.add(Vec3(it.first, it.second, halfDepth)) }
        val backStart = verts.size
        poly.forEach { verts.add(Vec3(it.first, it.second, -halfDepth)) }

        for (i in 0 until n) {
            val next = (i + 1) % n
            tris.add(Triple(frontCenterIdx, frontStart + i, frontStart + next))
            tris.add(Triple(backCenterIdx, backStart + next, backStart + i))
            tris.add(Triple(frontStart + i, backStart + i, backStart + next))
            tris.add(Triple(frontStart + i, backStart + next, frontStart + next))
        }
    }

    private fun normalizeAndBuildMesh(
        name: String,
        rawVerts: List<Vec3>,
        rawTris: List<Triple<Int, Int, Int>>
    ): ParsedObjMesh {
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        for (v in rawVerts) {
            if (v.x < minX) minX = v.x
            if (v.x > maxX) maxX = v.x
            if (v.y < minY) minY = v.y
            if (v.y > maxY) maxY = v.y
            if (v.z < minZ) minZ = v.z
            if (v.z > maxZ) maxZ = v.z
        }
        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        var maxR = 0.0001f
        val centered = rawVerts.map { v ->
            val dx = v.x - cx
            val dy = v.y - cy
            val dz = v.z - cz
            val r = sqrt(dx * dx + dy * dy + dz * dz)
            if (r > maxR) maxR = r
            Vec3(dx, dy, dz)
        }
        val invR = 1f / maxR
        val normalized = centered.map { Vec3(it.x * invR, it.y * invR, it.z * invR) }

        val faces = ArrayList<ObjFace>(rawTris.size)
        for ((a, b, c) in rawTris) {
            if (a !in normalized.indices || b !in normalized.indices || c !in normalized.indices) continue
            val va = normalized[a]
            val vb = normalized[b]
            val vc = normalized[c]
            val ux = vb.x - va.x
            val uy = vb.y - va.y
            val uz = vb.z - va.z
            val vx = vc.x - va.x
            val vy = vc.y - va.y
            val vz = vc.z - va.z
            val nx = uy * vz - uz * vy
            val ny = uz * vx - ux * vz
            val nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            if (len > 1e-6f) {
                faces.add(ObjFace(a, b, c, nx / len, ny / len, nz / len))
            }
        }
        return ParsedObjMesh(name = name, vertices = normalized, faces = faces)
    }

    /**
     * Projects 3D mesh triangles into sorted 2D canvas coordinates for painting.
     */
    fun projectMeshTriangles(
        mesh: ParsedObjMesh,
        timeMs: Long,
        item: Obj3DLayerItem,
        cw: Float,
        ch: Float,
        timeOffsetMs: Long = 0L,
        camera3D: Camera3DConfig = Camera3DConfig(),
        evaluatedCamera: EvaluatedCamera3D? = null
    ): List<ProjectedTriangle3D> {
        if (mesh.vertices.isEmpty() || mesh.faces.isEmpty()) return emptyList()
        val effectiveTimeMs = (timeMs + timeOffsetMs).coerceAtLeast(0L)
        val tSec = effectiveTimeMs / 1000.0
        val cam = evaluatedCamera ?: if (camera3D.enabled) {
            Transform3DEngine.evaluateCamera3D(camera3D, effectiveTimeMs)
        } else null

        val rx = Math.toRadians(item.rotXDeg + item.spinSpeedX * tSec * 45.0 + (cam?.tiltXDeg ?: 0f))
        val ry = Math.toRadians(item.rotYDeg + item.spinSpeedY * tSec * 45.0 + (cam?.orbitYDeg ?: 0f))
        val rz = Math.toRadians(item.rotZDeg.toDouble() + (cam?.rollZDeg ?: 0f))

        val cosX = cos(rx).toFloat()
        val sinX = sin(rx).toFloat()
        val cosY = cos(ry).toFloat()
        val sinY = sin(ry).toFloat()
        val cosZ = cos(rz).toFloat()
        val sinZ = sin(rz).toFloat()

        val camPanXNorm = -(cam?.panX ?: 0f) * 0.45f
        val camPanYNorm = (cam?.panY ?: 0f) * 0.45f
        val centerX = (item.posX + camPanXNorm).coerceIn(-0.35f, 1.35f) * cw
        val centerY = (item.posY + camPanYNorm).coerceIn(-0.35f, 1.35f) * ch
        val lensScale = if (cam != null) {
            val fovRad = Math.toRadians(Transform3DEngine.focalLengthMmToFovDeg(cam.focalLengthMm).toDouble())
            (tan(Math.toRadians(54.4 * 0.5)) / tan(fovRad * 0.5)).toFloat().coerceIn(0.45f, 3.2f)
        } else 1f
        val focal = min(cw, ch) * 0.72f * item.scale.coerceIn(0.2f, 3.0f) * lensScale
        val cameraZ = (3.1f - (cam?.panZ ?: 0f) * 1.15f).coerceIn(1.25f, 5.8f)

        val vx = FloatArray(mesh.vertices.size)
        val vy = FloatArray(mesh.vertices.size)
        val vz = FloatArray(mesh.vertices.size)

        for (i in mesh.vertices.indices) {
            val v = mesh.vertices[i]
            // Rotate X
            val y1 = v.y * cosX - v.z * sinX
            val z1 = v.y * sinX + v.z * cosX
            // Rotate Y
            val x2 = v.x * cosY + z1 * sinY
            val z2 = -v.x * sinY + z1 * cosY
            // Rotate Z
            val x3 = x2 * cosZ - y1 * sinZ
            val y3 = x2 * sinZ + y1 * cosZ

            val denom = (cameraZ - z2).coerceAtLeast(0.6f)
            vx[i] = centerX + (x3 * focal) / denom
            vy[i] = centerY - (y3 * focal) / denom
            vz[i] = denom
        }

        // Light vector (top-left-front)
        val lx = -0.38f
        val ly = 0.56f
        val lz = 0.73f
        val wireframeOrHolo = item.materialStyle == Material3DStyle.NEON_WIRE ||
            item.materialStyle == Material3DStyle.HOLOGRAM_4D

        val out = ArrayList<ProjectedTriangle3D>(mesh.faces.size)
        for (face in mesh.faces) {
            val ny1 = face.ny * cosX - face.nz * sinX
            val nz1 = face.ny * sinX + face.nz * cosX
            val nx2 = face.nx * cosY + nz1 * sinY
            val nz2 = -face.nx * sinY + nz1 * cosY
            val nx3 = nx2 * cosZ - ny1 * sinZ
            val ny3 = nx2 * sinZ + ny1 * cosZ

            // Backface culling for opaque/metallic/clay styles; keep double-sided for wire/holo
            if (!wireframeOrHolo && nz2 < -0.05f) continue

            val dotLight = (nx3 * lx + ny3 * ly + nz2 * lz).coerceIn(-1f, 1f)
            val lightFactor = (0.28f + 0.72f * max(0f, dotLight)).coerceIn(0.18f, 1.0f)
            val rimFactor = (1f - abs(nz2)).coerceIn(0f, 1f)
            val avgDepth = (vz[face.a] + vz[face.b] + vz[face.c]) / 3f

            out.add(
                ProjectedTriangle3D(
                    x1 = vx[face.a], y1 = vy[face.a],
                    x2 = vx[face.b], y2 = vy[face.b],
                    x3 = vx[face.c], y3 = vy[face.c],
                    avgDepth = avgDepth,
                    lightFactor = lightFactor,
                    rimFactor = rimFactor
                )
            )
        }
        out.sortByDescending { it.avgDepth }
        return out
    }

    fun renderModelsToCanvas(
        context: Context?,
        canvas: Canvas,
        models: List<Obj3DLayerItem>,
        timeMs: Long,
        cw: Float,
        ch: Float,
        camera3D: Camera3DConfig = Camera3DConfig()
    ) {
        if (models.isEmpty()) return
        val camEval = if (camera3D.enabled) {
            Transform3DEngine.evaluateCamera3D(camera3D, timeMs)
        } else null
        val dofBlurPx = if (camEval != null && camEval.apertureBlur > 0.02f) {
            val zDelta = abs(-camEval.panZ - camEval.focalDistanceZ)
            (zDelta * camEval.apertureBlur * min(cw, ch) * 0.018f).coerceIn(0f, 18f)
        } else 0f
        val dofMask = if (dofBlurPx > 0.6f) BlurMaskFilter(dofBlurPx, BlurMaskFilter.Blur.NORMAL) else null
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            maskFilter = dofMask
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            maskFilter = dofMask
        }
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            maskFilter = BlurMaskFilter(max(3f, min(cw, ch) * 0.008f + dofBlurPx * 0.5f), BlurMaskFilter.Blur.NORMAL)
        }
        val path = Path()

        models.forEach { item ->
            if (item.isHidden) return@forEach
            if (timeMs < item.startTimeMs || timeMs > item.endTimeMs) return@forEach
            val mesh = resolveMesh(context, item) ?: return@forEach
            val alphaMul = item.opacity.coerceIn(0.05f, 1f)
            val baseColor = item.tintColorHex.toInt()
            val baseR = Color.red(baseColor)
            val baseG = Color.green(baseColor)
            val baseB = Color.blue(baseColor)

            // 4D Hologram draws a chromatic trailing temporal echo first
            if (item.materialStyle == Material3DStyle.HOLOGRAM_4D) {
                val echoItem = item.copy(
                    posX = (item.posX - 0.018f).coerceIn(0.05f, 0.95f),
                    rotYDeg = item.rotYDeg - 12f
                )
                val echoTris = projectMeshTriangles(
                    mesh = mesh,
                    timeMs = timeMs,
                    item = echoItem,
                    cw = cw,
                    ch = ch,
                    timeOffsetMs = -180L,
                    camera3D = camera3D
                )
                strokePaint.strokeWidth = max(1.2f, min(cw, ch) * 0.0025f)
                strokePaint.color = Color.argb((125 * alphaMul).toInt().coerceIn(0, 255), 236, 72, 153)
                echoTris.forEach { tri ->
                    path.reset()
                    path.moveTo(tri.x1, tri.y1)
                    path.lineTo(tri.x2, tri.y2)
                    path.lineTo(tri.x3, tri.y3)
                    path.close()
                    canvas.drawPath(path, strokePaint)
                }
            }

            val tris = projectMeshTriangles(
                mesh = mesh,
                timeMs = timeMs,
                item = item,
                cw = cw,
                ch = ch,
                camera3D = camera3D,
                evaluatedCamera = camEval
            )
            val strokeW = max(1.5f, min(cw, ch) * 0.003f)

            tris.forEach { tri ->
                path.reset()
                path.moveTo(tri.x1, tri.y1)
                path.lineTo(tri.x2, tri.y2)
                path.lineTo(tri.x3, tri.y3)
                path.close()

                when (item.materialStyle) {
                    Material3DStyle.METALLIC -> {
                        val spec = (tri.lightFactor * tri.lightFactor * 0.72f + tri.rimFactor * 0.25f)
                            .coerceIn(0f, 1f)
                        val r = ((baseR * (0.35f + 0.65f * tri.lightFactor)) + (255 - baseR) * spec * 0.55f)
                            .toInt().coerceIn(0, 255)
                        val g = ((baseG * (0.35f + 0.65f * tri.lightFactor)) + (255 - baseG) * spec * 0.55f)
                            .toInt().coerceIn(0, 255)
                        val b = ((baseB * (0.35f + 0.65f * tri.lightFactor)) + (255 - baseB) * spec * 0.55f)
                            .toInt().coerceIn(0, 255)
                        fillPaint.color = Color.argb((245 * alphaMul).toInt().coerceIn(0, 255), r, g, b)
                        canvas.drawPath(path, fillPaint)
                        strokePaint.strokeWidth = strokeW * 0.55f
                        strokePaint.color = Color.argb((85 * alphaMul).toInt().coerceIn(0, 255), 255, 255, 255)
                        canvas.drawPath(path, strokePaint)
                    }

                    Material3DStyle.CLAY_MATTE -> {
                        val shade = (0.42f + 0.58f * tri.lightFactor).coerceIn(0.30f, 1f)
                        fillPaint.color = Color.argb(
                            (245 * alphaMul).toInt().coerceIn(0, 255),
                            (baseR * shade).toInt().coerceIn(0, 255),
                            (baseG * shade).toInt().coerceIn(0, 255),
                            (baseB * shade).toInt().coerceIn(0, 255)
                        )
                        canvas.drawPath(path, fillPaint)
                    }

                    Material3DStyle.NEON_WIRE -> {
                        fillPaint.color = Color.argb(
                            (45 * alphaMul).toInt().coerceIn(0, 255),
                            baseR / 3,
                            baseG / 3,
                            baseB / 3
                        )
                        canvas.drawPath(path, fillPaint)
                        glowPaint.strokeWidth = strokeW * 2.2f
                        glowPaint.color = Color.argb((120 * alphaMul).toInt().coerceIn(0, 255), baseR, baseG, baseB)
                        canvas.drawPath(path, glowPaint)
                        strokePaint.strokeWidth = strokeW * 0.9f
                        strokePaint.color = Color.argb(
                            (235 * alphaMul).toInt().coerceIn(0, 255),
                            min(255, baseR + 70),
                            min(255, baseG + 70),
                            min(255, baseB + 70)
                        )
                        canvas.drawPath(path, strokePaint)
                    }

                    Material3DStyle.HOLOGRAM_4D -> {
                        val pulse = 0.72f + 0.28f * sin(timeMs / 180.0).toFloat()
                        fillPaint.color = Color.argb(
                            (70 * alphaMul * pulse).toInt().coerceIn(0, 255),
                            baseR,
                            baseG,
                            baseB
                        )
                        canvas.drawPath(path, fillPaint)
                        strokePaint.strokeWidth = strokeW * 0.85f
                        strokePaint.color = Color.argb(
                            (185 * alphaMul * pulse).toInt().coerceIn(0, 255),
                            0,
                            229,
                            255
                        )
                        canvas.drawPath(path, strokePaint)
                    }
                }
            }
        }
    }
}
