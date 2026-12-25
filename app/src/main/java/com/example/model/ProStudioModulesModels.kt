package com.example.model

import java.util.UUID
import kotlin.math.abs

// ============================================================================
// MODULE 1: 3D EDITING & ASSISTANTS (ALIGHT MOTION STYLE)
// ============================================================================

/**
 * Cubic-Bezier easing curve defined by control points (0,0), (x1,y1), (x2,y2), (1,1).
 * Evaluates Y(t) using Newton-Raphson inversion for X(u) = t with zero heap allocations.
 */
data class CubicBezierEasing(
    val x1: Float = 0.42f,
    val y1: Float = 0.0f,
    val x2: Float = 0.58f,
    val y2: Float = 1.0f,
    val presetName: String = "Ease In-Out"
) {
    fun evaluate(tRaw: Float): Float {
        val t = tRaw.coerceIn(0f, 1f)
        if (t <= 0f) return 0f
        if (t >= 1f) return 1f
        val cx1 = x1.coerceIn(0.01f, 0.99f)
        val cx2 = x2.coerceIn(0.01f, 0.99f)
        if (abs(cx1 - y1) < 0.001f && abs(cx2 - y2) < 0.001f) return t

        // Solve bezierX(u) = t using bounded Newton-Raphson with bisection fallback
        var u = t
        var lo = 0f
        var hi = 1f
        for (iter in 0 until 8) {
            val inv = 1f - u
            val bx = 3f * inv * inv * u * cx1 + 3f * inv * u * u * cx2 + u * u * u
            val err = bx - t
            if (abs(err) < 0.0005f) break
            if (err < 0f) lo = u else hi = u
            val dbx = 3f * inv * inv * cx1 + 6f * inv * u * (cx2 - cx1) + 3f * u * u * (1f - cx2)
            val next = if (abs(dbx) > 1e-4f) u - err / dbx else (lo + hi) * 0.5f
            u = if (next > lo && next < hi) next else (lo + hi) * 0.5f
        }
        val inv = 1f - u
        val by = 3f * inv * inv * u * y1 + 3f * inv * u * u * y2 + u * u * u
        return if (by.isFinite()) by.coerceIn(-0.45f, 1.45f) else t
    }

    companion object {
        val LINEAR = CubicBezierEasing(0.33f, 0.33f, 0.67f, 0.67f, "Linear")
        val EASE_IN = CubicBezierEasing(0.42f, 0.0f, 1.0f, 1.0f, "Ease In")
        val EASE_OUT = CubicBezierEasing(0.0f, 0.0f, 0.58f, 1.0f, "Ease Out")
        val EASE_IN_OUT = CubicBezierEasing(0.42f, 0.0f, 0.58f, 1.0f, "Ease In-Out")
        val SNAPPY = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f, "Snappy")
        val OVERSHOOT = CubicBezierEasing(0.34f, 1.42f, 0.64f, 1.0f, "Overshoot")
        val ANTICIPATE = CubicBezierEasing(0.36f, -0.35f, 0.66f, 1.0f, "Anticipate")

        val PRESETS = listOf(
            LINEAR, EASE_IN, EASE_OUT, EASE_IN_OUT, SNAPPY, OVERSHOOT, ANTICIPATE
        )
    }
}

/**
 * Single 3D keyframe snapshot stored on a Clip, Text Overlay, or Null Object.
 */
data class Transform3DKeyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val posX: Float = 0f,
    val posY: Float = 0f,
    val posZ: Float = 0f,
    val rotX: Float = 0f,
    val rotY: Float = 0f,
    val rotZ: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val easing: CubicBezierEasing = CubicBezierEasing.EASE_IN_OUT
)

/**
 * Alight Motion-style 3D Transform layer configuration with Position X/Y/Z,
 * Rotation X/Y/Z, Scale, Anchor Point, Perspective FOV, Parent-Child Linking,
 * and Cubic-Bezier Keyframes.
 */
data class Transform3DConfig(
    val enabled: Boolean = false,
    val posX: Float = 0f,           // -1.5 .. 1.5 normalized stage width
    val posY: Float = 0f,           // -1.5 .. 1.5 normalized stage height
    val posZ: Float = 0f,           // -2.0 (far) .. +1.2 (near camera)
    val rotX: Float = 0f,           // -180 .. 180 degrees (pitch)
    val rotY: Float = 0f,           // -180 .. 180 degrees (yaw)
    val rotZ: Float = 0f,           // -180 .. 180 degrees (roll)
    val scaleX: Float = 1f,         // 0.1 .. 4.0
    val scaleY: Float = 1f,         // 0.1 .. 4.0
    val anchorX: Float = 0f,        // -0.5 .. 0.5 normalized pivot offset
    val anchorY: Float = 0f,        // -0.5 .. 0.5 normalized pivot offset
    val perspectiveFov: Float = 50f, // 25 .. 110 degrees
    val parentLayerId: String? = null, // NullObjectLayer.id, ClipSegment.id, or TextOverlayItem.id
    val keyframes: List<Transform3DKeyframe> = emptyList(),
    val defaultEasing: CubicBezierEasing = CubicBezierEasing.EASE_IN_OUT
) {
    val isActive: Boolean
        get() = enabled && (
            abs(posX) > 0.002f || abs(posY) > 0.002f || abs(posZ) > 0.002f ||
                abs(rotX) > 0.1f || abs(rotY) > 0.1f || abs(rotZ) > 0.1f ||
                abs(scaleX - 1f) > 0.005f || abs(scaleY - 1f) > 0.005f ||
                abs(anchorX) > 0.002f || abs(anchorY) > 0.002f ||
                parentLayerId != null ||
                keyframes.isNotEmpty()
            )
}

/**
 * Null Object controller layer for parent-child 3D hierarchies (Alight Motion / After Effects style).
 */
data class NullObjectLayer(
    val id: String = "null_${UUID.randomUUID().toString().take(8)}",
    val name: String = "Null 1",
    val transform3D: Transform3DConfig = Transform3DConfig(enabled = true)
)

enum class GizmoMode(val id: String, val label: String) {
    NONE("none", "Off"),
    TRANSLATE("translate", "Move"),
    ROTATE("rotate", "Rotate"),
    SCALE("scale", "Scale")
}

enum class SocialSafeZonePlatform(val id: String, val label: String) {
    NONE("none", "Off"),
    REELS_TIKTOK("reels", "Reels / TikTok"),
    YOUTUBE_SHORTS("shorts", "YT Shorts"),
    YOUTUBE_16_9("yt_16_9", "YT End-Screen")
}

/**
 * Editor-only 3D Viewport Assistants state. Automatically excluded during final MP4 export.
 */
data class Assistants3DState(
    val showFloorGrid: Boolean = false,
    val showXyzAxes: Boolean = false,
    val showSafeAreaGuides: Boolean = false,
    val showCameraFrustum: Boolean = false,
    val gizmoMode: GizmoMode = GizmoMode.NONE,
    val previewQuality: PreviewQualityMode = PreviewQualityMode.AUTO,
    val socialSafeZone: SocialSafeZonePlatform = SocialSafeZonePlatform.NONE
) {
    val anyVisualHelperVisible: Boolean
        get() = showFloorGrid || showXyzAxes || showSafeAreaGuides ||
            showCameraFrustum || gizmoMode != GizmoMode.NONE ||
            socialSafeZone != SocialSafeZonePlatform.NONE
}

// ============================================================================
// MODULE 2: Z-DEPTH LAYERING FOR AI BACKGROUND REMOVAL + 3D TEXT BEHIND SUBJECT
// ============================================================================

enum class TextDepthLayer(val id: String, val label: String) {
    FRONT("front", "In Front of Subject"),
    BEHIND_SUBJECT("behind_subject", "Behind Cutout Subject")
}

// ============================================================================
// MODULE 3: AFTER EFFECTS PREMIUM TEXT FX & KINETIC ANIMATORS
// ============================================================================

enum class AeTextPreset(
    val id: String,
    val displayName: String,
    val badge: String,
    val rampStartHex: Long,
    val rampMidHex: Long,
    val rampEndHex: Long,
    val strokeColorHex: Long,
    val strokeWidthDp: Float,
    val glowColorHex: Long,
    val glowIntensity: Float,
    val extrusionDepth: Float,
    val extrusionColorHex: Long,
    val glassBlur: Float = 0f,
    val hasRgbGlitch: Boolean = false,
    val hasEmbers: Boolean = false
) {
    NONE(
        id = "none",
        displayName = "Standard",
        badge = "Base",
        rampStartHex = 0xFFFFFFFF,
        rampMidHex = 0xFFFFFFFF,
        rampEndHex = 0xFFFFFFFF,
        strokeColorHex = 0xFF000000,
        strokeWidthDp = 0f,
        glowColorHex = 0xFF00E5FF,
        glowIntensity = 0f,
        extrusionDepth = 0f,
        extrusionColorHex = 0xFF0F172A
    ),
    NEON_SABER(
        id = "neon_saber",
        displayName = "Neon Saber Glow",
        badge = "Saber",
        rampStartHex = 0xFF00F5FF,
        rampMidHex = 0xFF7B61FF,
        rampEndHex = 0xFFFF00E5,
        strokeColorHex = 0xFFFFFFFF,
        strokeWidthDp = 2.2f,
        glowColorHex = 0xFF00F5FF,
        glowIntensity = 0.95f,
        extrusionDepth = 0f,
        extrusionColorHex = 0xFF003844
    ),
    LUXURY_GOLD(
        id = "luxury_gold",
        displayName = "Luxury 3D Gold",
        badge = "Gold",
        rampStartHex = 0xFFFFF6C2,
        rampMidHex = 0xFFD4AF37,
        rampEndHex = 0xFF7A4B00,
        strokeColorHex = 0xFFFFE58F,
        strokeWidthDp = 2.4f,
        glowColorHex = 0xFFFFD54F,
        glowIntensity = 0.42f,
        extrusionDepth = 9f,
        extrusionColorHex = 0xFF4A2B00
    ),
    LIQUID_CHROME(
        id = "liquid_chrome",
        displayName = "Liquid Chrome",
        badge = "Chrome",
        rampStartHex = 0xFFFFFFFF,
        rampMidHex = 0xFF8B9BB4,
        rampEndHex = 0xFF1F2937,
        strokeColorHex = 0xFFE5F2FF,
        strokeWidthDp = 2.6f,
        glowColorHex = 0xFFBDE0FE,
        glowIntensity = 0.35f,
        extrusionDepth = 10f,
        extrusionColorHex = 0xFF111827
    ),
    GLASSMORPHISM(
        id = "glassmorphism",
        displayName = "Glassmorphism",
        badge = "Glass",
        rampStartHex = 0xFFFFFFFF,
        rampMidHex = 0xFFE0F2FE,
        rampEndHex = 0xFFC4B5FD,
        strokeColorHex = 0xCCFFFFFF,
        strokeWidthDp = 1.8f,
        glowColorHex = 0xFF38BDF8,
        glowIntensity = 0.30f,
        extrusionDepth = 0f,
        extrusionColorHex = 0x440F172A,
        glassBlur = 0.85f
    ),
    CYBERPUNK_GLITCH(
        id = "cyberpunk_glitch",
        displayName = "Cyberpunk Glitch",
        badge = "Glitch",
        rampStartHex = 0xFF00FFE7,
        rampMidHex = 0xFFFFFFFF,
        rampEndHex = 0xFFFF0055,
        strokeColorHex = 0xFF0B0F19,
        strokeWidthDp = 2.4f,
        glowColorHex = 0xFFFF0055,
        glowIntensity = 0.65f,
        extrusionDepth = 3f,
        extrusionColorHex = 0xFF1E0024,
        hasRgbGlitch = true
    ),
    FIRE_EMBER(
        id = "fire_ember",
        displayName = "Fire / Ember",
        badge = "Fire",
        rampStartHex = 0xFFFFF8B8,
        rampMidHex = 0xFFFF6A00,
        rampEndHex = 0xFFA80000,
        strokeColorHex = 0xFF3D0600,
        strokeWidthDp = 2.5f,
        glowColorHex = 0xFFFF5722,
        glowIntensity = 0.88f,
        extrusionDepth = 5f,
        extrusionColorHex = 0xFF380400,
        hasEmbers = true
    ),
    GRADIENT_EXTRUSION(
        id = "gradient_extrusion",
        displayName = "Gradient 3D Stroke",
        badge = "3D FX",
        rampStartHex = 0xFF38BDF8,
        rampMidHex = 0xFFA855F7,
        rampEndHex = 0xFFEC4899,
        strokeColorHex = 0xFFFFFFFF,
        strokeWidthDp = 3.2f,
        glowColorHex = 0xFFA855F7,
        glowIntensity = 0.55f,
        extrusionDepth = 11f,
        extrusionColorHex = 0xFF2E1065
    )
}

enum class AeKineticAnimator(
    val id: String,
    val displayName: String,
    val badge: String
) {
    NONE("none", "None", "Off"),
    TYPEWRITER("typewriter", "Typewriter", "Type"),
    DECODER_SCRAMBLE("decoder_scramble", "Decoder Scramble", "Hack"),
    BOUNCE_POP("bounce_pop", "Bounce Pop", "Pop"),
    WAVE_FLOAT("wave_float", "Wave Float", "Wave"),
    FLIP_3D_CASCADE("flip_3d_cascade", "3D Flip Cascade", "3D Flip"),
    TRACKING_EXPAND("tracking_expand", "Tracking Expand", "Track"),
    GLITCH_BURST("glitch_burst", "Glitch Burst", "Glitch")
}

// ============================================================================
// MODULE 4: 3D PROPS & CUSTOM .OBJ MODEL LAYER ITEMS
// ============================================================================

enum class BuiltIn3DProp(val id: String, val label: String) {
    CUBE("cube", "3D Cube"),
    PYRAMID("pyramid", "Pyramid"),
    OCTAHEDRON("octahedron", "Diamond"),
    SPHERE("sphere", "Sphere"),
    TORUS_RING("torus_ring", "Neon Ring"),
    PLAY_PRISM("play_prism", "Play Button"),
    STAR_BADGE("star_badge", "Star Trophy"),
    PHONE_FRAME("phone_frame", "3D Phone")
}

enum class Material3DStyle(val id: String, val label: String) {
    METALLIC("metallic", "Chrome / Metallic"),
    CLAY_MATTE("clay_matte", "Soft Matte"),
    NEON_WIRE("neon_wire", "Neon Wireframe"),
    HOLOGRAM_4D("hologram_4d", "4D Hologram")
}

data class Obj3DLayerItem(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String = "3D Cube",
    val builtInProp: BuiltIn3DProp? = BuiltIn3DProp.CUBE,
    val objUriString: String? = null,
    val materialStyle: Material3DStyle = Material3DStyle.METALLIC,
    val tintColorHex: Long = 0xFF00E5FFL,
    val posX: Float = 0.5f,          // 0.05..0.95 normalized canvas X
    val posY: Float = 0.5f,          // 0.05..0.95 normalized canvas Y
    val scale: Float = 0.85f,        // 0.20..2.80
    val rotXDeg: Float = 22f,
    val rotYDeg: Float = -28f,
    val rotZDeg: Float = 0f,
    val spinSpeedX: Float = 0f,      // -2.0..2.0 rev factor
    val spinSpeedY: Float = 0.65f,   // -2.0..2.0 rev factor
    val opacity: Float = 1.0f,
    val startTimeMs: Long = 0L,
    val durationMs: Long = 8_000L,
    val isHidden: Boolean = false
) {
    val endTimeMs: Long
        get() = startTimeMs.coerceAtLeast(0L) + durationMs.coerceAtLeast(400L)
}

