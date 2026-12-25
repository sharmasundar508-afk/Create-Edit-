package com.example.model

import java.util.UUID
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

// --- 1. Curve Speed (Speed Ramping) ---

enum class SpeedCurvePreset(
    val id: String,
    val displayName: String,
    val points: List<Float> // 5 normalized speed control points (0.25x .. 4.0x)
) {
    NONE("none", "Normal", listOf(1.0f, 1.0f, 1.0f, 1.0f, 1.0f)),
    MONTAGE("montage", "Montage", listOf(0.5f, 2.2f, 0.7f, 2.5f, 0.8f)),
    BULLET("bullet", "Bullet Time", listOf(2.8f, 0.45f, 0.45f, 0.55f, 2.6f)),
    EASE_IN_OUT("ease_in_out", "Ease In-Out", listOf(0.45f, 1.35f, 2.25f, 1.35f, 0.45f)),
    HERO("hero", "Hero", listOf(2.2f, 1.8f, 0.35f, 1.9f, 2.4f)),
    JUMP_CUT("jump_cut", "Jump Cut", listOf(1.0f, 3.0f, 0.6f, 3.0f, 1.0f)),
    FLASH_IN("flash_in", "Flash In", listOf(3.2f, 1.8f, 1.0f, 1.0f, 1.0f)),
    FLASH_OUT("flash_out", "Flash Out", listOf(1.0f, 1.0f, 1.0f, 1.8f, 3.2f)),
    CUSTOM("custom", "Custom", listOf(1.0f, 1.4f, 0.6f, 1.6f, 1.0f))
}

data class SpeedCurveConfig(
    val preset: SpeedCurvePreset = SpeedCurvePreset.NONE,
    val points: List<Float> = listOf(1.0f, 1.0f, 1.0f, 1.0f, 1.0f)
) {
    val isActive: Boolean
        get() = preset != SpeedCurvePreset.NONE && points.any { abs(it - 1.0f) > 0.04f }

    fun effectiveAverageSpeed(): Float {
        if (!isActive || points.isEmpty()) return 1.0f
        return points.average().toFloat().coerceIn(0.25f, 4.0f)
    }

    /**
     * Smooth C1-continuous Catmull-Rom cubic spline evaluation across control points
     * for silky montage, bullet-time, and ease-in-out speed ramping.
     */
    fun evaluateAt(progress: Float): Float {
        val pts = if (points.size >= 5) points else SpeedCurvePreset.NONE.points
        val lastIdx = pts.lastIndex
        val x = progress.coerceIn(0f, 1f) * lastIdx
        val idx = x.toInt().coerceIn(0, (lastIdx - 1).coerceAtLeast(0))
        val t = (x - idx).coerceIn(0f, 1f)
        val p0 = pts[(idx - 1).coerceAtLeast(0)]
        val p1 = pts[idx]
        val p2 = pts[(idx + 1).coerceAtMost(lastIdx)]
        val p3 = pts[(idx + 2).coerceAtMost(lastIdx)]
        val t2 = t * t
        val t3 = t2 * t
        val catmull = 0.5f * (
            (2f * p1) +
                (-p0 + p2) * t +
                (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
                (-p0 + 3f * p1 - 3f * p2 + p3) * t3
            )
        return catmull.coerceIn(0.25f, 4.0f)
    }
}

// --- 2. Clip Animation (In / Out / Combo) ---

enum class ClipAnimationCategory(val label: String) {
    IN("In"),
    OUT("Out"),
    COMBO("Combo")
}

enum class ClipAnimationPreset(
    val id: String,
    val displayName: String,
    val category: ClipAnimationCategory,
    val shaderId: Int
) {
    NONE("none", "None", ClipAnimationCategory.IN, 0),
    // In
    FADE_IN("fade_in", "Fade In", ClipAnimationCategory.IN, 1),
    ZOOM_IN("zoom_in", "Zoom In", ClipAnimationCategory.IN, 2),
    SLIDE_LEFT_IN("slide_left_in", "Slide Left", ClipAnimationCategory.IN, 3),
    SLIDE_UP_IN("slide_up_in", "Slide Up", ClipAnimationCategory.IN, 4),
    SPIN_IN("spin_in", "Spin In", ClipAnimationCategory.IN, 5),
    SHAKE_IN("shake_in", "Shake In", ClipAnimationCategory.IN, 6),
    ROCK_IN("rock_in", "Rock Vertical", ClipAnimationCategory.IN, 7),
    // Out
    FADE_OUT("fade_out", "Fade Out", ClipAnimationCategory.OUT, 8),
    ZOOM_OUT("zoom_out", "Zoom Out", ClipAnimationCategory.OUT, 9),
    SLIDE_RIGHT_OUT("slide_right_out", "Slide Right", ClipAnimationCategory.OUT, 10),
    SPIN_OUT("spin_out", "Spin Out", ClipAnimationCategory.OUT, 11),
    // Combo
    PENDULUM("pendulum", "Pendulum", ClipAnimationCategory.COMBO, 12),
    BOUNCE_COMBO("bounce_combo", "Bounce", ClipAnimationCategory.COMBO, 13),
    DISTORT_ZOOM("distort_zoom", "3D Zoom", ClipAnimationCategory.COMBO, 14),
    SWAY_COMBO("sway_combo", "Sway", ClipAnimationCategory.COMBO, 15)
}

data class ClipAnimationConfig(
    val preset: ClipAnimationPreset = ClipAnimationPreset.NONE,
    val durationMs: Long = 700L
) {
    val isActive: Boolean get() = preset != ClipAnimationPreset.NONE
}

// --- 3. Clip Style (Comic, Manga, Sketch, Oil Paint, etc.) ---

enum class ClipStylePreset(
    val id: String,
    val displayName: String,
    val badge: String,
    val shaderId: Int
) {
    NONE("none", "Original", "Raw", 0),
    COMIC("comic", "Comic Art", "2D", 1),
    MANGA("manga", "Manga Ink", "B&W", 2),
    SKETCH("sketch", "Pencil Sketch", "Line", 3),
    OIL_PAINT("oil_paint", "Oil Paint", "Art", 4),
    NEON_CYBER("neon_cyber", "Neon Cyber", "Glow", 5),
    POP_ART("pop_art", "Pop Art", "Pop", 6),
    ZOOM_3D("zoom_3d", "3D Zoom Pro", "3D", 7),
    RETRO_POSTER("retro_poster", "Retro Poster", "Film", 8)
}

data class ClipStyleConfig(
    val preset: ClipStylePreset = ClipStylePreset.NONE,
    val intensity: Float = 0.85f
) {
    val isActive: Boolean get() = preset != ClipStylePreset.NONE && intensity > 0.02f
}

// --- 4. Remove BG (AI Subject Cutout / Pro Chroma Key / Luma Key / Custom Removal) ---

enum class BgRemovalMode(val id: String, val label: String, val shaderId: Int) {
    NONE("none", "Off", 0),
    AUTO_REMOVAL("auto", "AI Auto Cutout", 1),
    PRO_CHROMA_KEY("pro_chroma", "Pro Chroma Key", 3),
    LUMA_KEY("luma_key", "Luma Key", 4),
    CUSTOM_REMOVAL("custom", "Custom Focus", 2)
}

data class BgRemovalConfig(
    val mode: BgRemovalMode = BgRemovalMode.NONE,
    val sensitivity: Float = 0.52f,      // Threshold (0.05..0.95)
    val edgeSmoothness: Float = 0.20f,   // Edge Smoothness (0..1)
    val feather: Float = 0.12f,          // Feather (0..0.40)
    val matteChoke: Float = 0.0f,        // Matte Choke (-1.0 expand .. +1.0 shrink)
    val chromaColorHex: Long = 0xFF00FF00,
    val spillSuppression: Float = 0.45f, // 0..1 spill desaturation
    val lumaInvert: Boolean = false,     // false = key dark BG, true = key bright BG
    val customCenterX: Float = 0.0f,
    val customCenterY: Float = 0.0f,
    val customRadius: Float = 0.42f,
    val invertSelection: Boolean = false,
    val backdropColorHex: Long = 0xFF090D16,
    val blurBackdrop: Boolean = true,
    val placeTextBehindSubject: Boolean = false,
    val subjectOutlineWidth: Float = 0.0f, // 0..1 glowing Saber aura around cutout subject
    val subjectOutlineColorHex: Long = 0xFF00E5FF,
    val subjectOutlinePulse: Boolean = false,
    val bgDesaturate: Float = 0.0f,        // 0..1 Color-Pop (desaturates BG while keeping subject vivid)
    val bgDim: Float = 0.0f                // 0..1 Studio Spotlight dim behind cutout subject
) {
    val isActive: Boolean get() = mode != BgRemovalMode.NONE
}

// --- 5. Portrait Retouch ---

data class RetouchConfig(
    val skinSmooth: Float = 0f,   // 0..1
    val brighten: Float = 0f,     // 0..1
    val faceGlow: Float = 0f,     // 0..1
    val eyeClarity: Float = 0f,   // 0..1
    val contour: Float = 0f       // 0..1
) {
    val isActive: Boolean
        get() = skinSmooth > 0.01f || brighten > 0.01f || faceGlow > 0.01f ||
            eyeClarity > 0.01f || contour > 0.01f
}

// --- 6. Voice Effects & Audio Isolation ---

enum class VoiceEffectPreset(
    val id: String,
    val displayName: String,
    val pitchFactor: Float,
    val effectModeId: Int
) {
    ORIGINAL("original", "Original", 1.0f, 0),
    CHIPMUNK("chipmunk", "Chipmunk", 1.48f, 1),
    DEEP_BASS("deep_bass", "Deep", 0.72f, 2),
    ROBOT("robot", "Robot", 1.0f, 3),
    MEGAPHONE("megaphone", "Megaphone", 1.0f, 4),
    ECHO("echo", "Echo", 1.0f, 5),
    CAVE("cave", "Cave", 0.94f, 6),
    RADIO("radio", "Mic Radio", 1.0f, 7),
    LOFI("lofi", "Lo-Fi", 1.0f, 8),
    TREMOLO("tremolo", "Tremolo", 1.0f, 9)
}

enum class AudioIsolationMode(val id: String, val label: String) {
    OFF("off", "Off"),
    KEEP_VOICE("keep_voice", "Keep Voice"),
    REMOVE_VOICE("remove_voice", "Remove Voice")
}

data class ClipVoiceFxConfig(
    val voiceEffect: VoiceEffectPreset = VoiceEffectPreset.ORIGINAL,
    val effectIntensity: Float = 0.75f,
    val isolationMode: AudioIsolationMode = AudioIsolationMode.OFF,
    val formantShift: Float = 0.0f, // -1.0 (deep/dark throat) .. +1.0 (bright/high timbre)
    val pitchSemitones: Float = 0.0f, // -12.0 .. +12.0 semitones continuous pitch shift
    val audioReversed: Boolean = false,
    val reversedAudioUriString: String? = null
) {
    fun effectivePitchFactor(): Float {
        val semitoneRatio = 2.0.pow((pitchSemitones.coerceIn(-12f, 12f) / 12f).toDouble()).toFloat()
        return (voiceEffect.pitchFactor * semitoneRatio).coerceIn(0.45f, 2.25f)
    }

    val isActive: Boolean
        get() = voiceEffect != VoiceEffectPreset.ORIGINAL ||
            isolationMode != AudioIsolationMode.OFF ||
            abs(formantShift) > 0.03f ||
            abs(pitchSemitones) > 0.05f ||
            audioReversed
}

// --- 7. Motion Blur ---

enum class MotionBlurDirection(val id: String, val label: String, val shaderId: Int) {
    FORWARD("forward", "Forward", 1),
    BACKWARD("backward", "Backward", 2),
    BOTH("both", "Both", 3)
}

data class MotionBlurConfig(
    val enabled: Boolean = false,
    val blurAmount: Float = 0.45f,
    val blend: Float = 0.55f,
    val direction: MotionBlurDirection = MotionBlurDirection.BOTH,
    val highQualityPasses: Boolean = true // 4x vs 2x
) {
    val isActive: Boolean get() = enabled && blurAmount > 0.02f
}

// --- 8. Camera Tracking ---

enum class CameraTrackingTarget(val id: String, val label: String) {
    NONE("none", "Off"),
    FACE("face", "Face"),
    BODY("body", "Body"),
    HAND("hand", "Hand"),
    OBJECT("object", "Object")
}

data class CameraTrackingConfig(
    val target: CameraTrackingTarget = CameraTrackingTarget.NONE,
    val targetX: Float = 0.0f,     // -0.5..0.5
    val targetY: Float = 0.0f,     // -0.5..0.5
    val boxSize: Float = 0.32f,
    val followZoom: Float = 1.24f, // 1.0..1.8
    val lockPosition: Boolean = true,
    val smoothness: Float = 0.75f
) {
    val isActive: Boolean get() = target != CameraTrackingTarget.NONE
}

// --- 9. Relight (Studio 3D Lighting) ---

enum class RelightPreset(
    val id: String,
    val displayName: String,
    val colorHex: Long,
    val secondaryColorHex: Long,
    val shaderModeId: Int
) {
    NONE("none", "Off", 0xFFFFFFFF, 0xFF000000, 0),
    WARM_RIM("warm_rim", "Warm Rim", 0xFFFFB74D, 0xFF1E293B, 1),
    NEON_SPLIT("neon_split", "Neon Split", 0xFF00E5FF, 0xFFFF2E93, 2),
    SOFT_KEY("soft_key", "Soft Key", 0xFFFFF8E1, 0xFF334155, 3),
    SUNSET_GLOW("sunset_glow", "Sunset", 0xFFFF7043, 0xFF4A148C, 4),
    SPOTLIGHT("spotlight", "Spotlight", 0xFFFFFFFF, 0xFF05070B, 5),
    CYBER_DUAL("cyber_dual", "Cyber Dual", 0xFF38BDF8, 0xFFA855F7, 6)
}

data class RelightConfig(
    val preset: RelightPreset = RelightPreset.NONE,
    val intensity: Float = 0.65f,
    val radius: Float = 0.65f,
    val angleDegrees: Float = 35f,
    val customColorHex: Long = 0xFFFFB74D
) {
    val isActive: Boolean get() = preset != RelightPreset.NONE && intensity > 0.02f
}

// --- 10. Keyframe Easing Graphs ---

enum class KeyframeEasingGraph(val id: String, val displayName: String) {
    LINEAR("linear", "Linear"),
    EASE_IN("ease_in", "Ease In"),
    EASE_OUT("ease_out", "Ease Out"),
    EASE_IN_OUT("ease_in_out", "Ease In-Out"),
    BOUNCE("bounce", "Bounce"),
    ELASTIC("elastic", "Elastic"),
    OVERSHOOT("overshoot", "Overshoot");

    fun apply(tRaw: Float): Float {
        val t = tRaw.coerceIn(0f, 1f)
        return when (this) {
            LINEAR -> t
            EASE_IN -> t * t * t
            EASE_OUT -> 1f - (1f - t).pow(3)
            EASE_IN_OUT -> t * t * (3f - 2f * t)
            BOUNCE -> {
                val n1 = 7.5625f
                val d1 = 2.75f
                when {
                    t < 1f / d1 -> n1 * t * t
                    t < 2f / d1 -> {
                        val u = t - 1.5f / d1
                        n1 * u * u + 0.75f
                    }
                    t < 2.5f / d1 -> {
                        val u = t - 2.25f / d1
                        n1 * u * u + 0.9375f
                    }
                    else -> {
                        val u = t - 2.625f / d1
                        n1 * u * u + 0.984375f
                    }
                }
            }
            ELASTIC -> {
                if (t == 0f || t == 1f) t
                else {
                    val p = 0.35f
                    (2.0.pow((-10.0 * t)).toFloat() * sin((t - p / 4f) * (2f * Math.PI.toFloat()) / p) + 1f)
                        .coerceIn(0f, 1.18f)
                }
            }
            OVERSHOOT -> {
                val c1 = 1.70158f
                val c3 = c1 + 1f
                val u = t - 1f
                (1f + c3 * u * u * u + c1 * u * u).coerceIn(0f, 1.15f)
            }
        }
    }
}

// --- 11. Text Bubble Presets ---

enum class TextBubblePreset(val id: String, val displayName: String) {
    NONE("none", "None"),
    SPEECH_BUBBLE("speech_bubble", "Speech"),
    COMIC_CLOUD("comic_cloud", "Comic"),
    NEON_PILL("neon_pill", "Neon Pill"),
    BRUSH_BANNER("brush_banner", "Brush"),
    TAG_BADGE("tag_badge", "Tag"),
    CINEMA_BAR("cinema_bar", "Cinema"),
    RIBBON("ribbon", "Ribbon")
}

// --- 12. Canvas Freehand Drawing ---

enum class DrawBrushStyle(val id: String, val label: String) {
    PEN("pen", "Pen"),
    NEON("neon", "Neon"),
    MARKER("marker", "Marker"),
    HIGHLIGHTER("highlighter", "Highlight")
}

data class DrawPoint(val x: Float, val y: Float)

data class DrawingStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<DrawPoint> = emptyList(),
    val colorHex: Long = 0xFF00E5FF,
    val strokeWidthDp: Float = 8f,
    val brushStyle: DrawBrushStyle = DrawBrushStyle.NEON,
    val startTimeMs: Long = 0L,
    val durationMs: Long = 120_000L
)

// --- 13. Audio Beat Markers ---

data class BeatMarker(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val strength: Float = 1.0f
)

// --- 14. Text-to-Speech Voice Styles ---

enum class TtsVoiceStyle(
    val id: String,
    val displayName: String,
    val pitch: Float,
    val speechRate: Float
) {
    NARRATOR("narrator", "Narrator", 1.0f, 0.96f),
    ENERGETIC("energetic", "Energetic", 1.18f, 1.16f),
    DEEP("deep", "Deep Studio", 0.76f, 0.90f),
    WARM("warm", "Warm Story", 0.95f, 0.88f),
    FAST("fast", "Fast Viral", 1.08f, 1.32f)
}
