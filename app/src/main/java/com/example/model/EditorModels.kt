package com.example.model

import android.graphics.Bitmap
import java.util.UUID

enum class ColorFilterPreset(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val swatchColors: List<Long>
) {
    ORIGINAL("original", "Original", "Neutral sensor", listOf(0xFF334155, 0xFF64748B)),
    CINEMATIC("cinematic", "Cinematic", "Deep film contrast", listOf(0xFF1E293B, 0xFFF59E0B)),
    TEAL_ORANGE("teal_orange", "Teal & Gold", "Blockbuster grade", listOf(0xFF0D9488, 0xFFF97316)),
    NOIR("noir", "Noir B&W", "Crisp monochrome", listOf(0xFF0F172A, 0xFFE2E8F0)),
    VINTAGE("vintage", "Vintage 98", "Warm faded analog", listOf(0xFF92400E, 0xFFFDE68A)),
    VIBRANT("vibrant", "Vibrant", "Punchy saturation", listOf(0xFFEC4899, 0xFF3B82F6)),
    WARM_SUNSET("warm_sunset", "Sunset", "Golden hour glow", listOf(0xFFEA580C, 0xFFFACC15)),
    CYBER_NEON("cyber_neon", "Cyber", "Cool electric tint", listOf(0xFF7C3AED, 0xFF06B6D4)),
    COOL_SLATE("cool_slate", "Arctic", "Crisp cold shadows", listOf(0xFF0284C7, 0xFFBAE6FD))
}

enum class VisualEffectPreset(
    val id: String,
    val displayName: String,
    val category: String,
    val description: String
) {
    NONE("none", "None", "All", "No active visual effect"),
    VIGNETTE("vignette", "Cinema Vignette", "Lens", "Soft darkened edges for dramatic focus"),
    ZOOM_PULSE("zoom_pulse", "Zoom Pulse", "Motion", "Rhythmic beat zoom animation"),
    CHROMATIC_GLITCH("chromatic_glitch", "RGB Glitch", "Glitch", "RGB channel split cyber distortion"),
    FILM_GRAIN("film_grain", "35mm Grain", "Retro", "Organic cinema film texture"),
    MIRROR_FLIP("mirror_flip", "Mirror X", "Transform", "Horizontal mirror reflection"),
    SOFT_GLOW("soft_glow", "Dream Bloom", "Lens", "Luminous highlight lift & contrast"),
    COLOR_INVERT("color_invert", "X-Ray Invert", "Stylize", "Negative film color inversion"),
    SCANLINES("scanlines", "CRT Scanlines", "Retro", "Classic broadcast monitor scanlines"),
    ROTATE_90("rotate_90", "Rotate 90°", "Transform", "Quarter-turn frame orientation")
}

enum class ChromaKeyColor(
    val id: String,
    val label: String,
    val argb: Long,
    val targetR: Float,
    val targetG: Float,
    val targetB: Float
) {
    GREEN("green", "Green Screen", 0xFF10B981, 0.08f, 0.85f, 0.16f),
    BLUE("blue", "Blue Screen", 0xFF2563EB, 0.10f, 0.28f, 0.90f),
    CYAN("cyan", "Cyan Key", 0xFF06B6D4, 0.06f, 0.78f, 0.86f),
    MAGENTA("magenta", "Magenta Key", 0xFFD946EF, 0.84f, 0.12f, 0.82f),
    CUSTOM("custom", "Picked Color", 0xFF14D92A, 0.08f, 0.85f, 0.16f)
}

enum class AspectRatioOption(
    val id: String,
    val label: String,
    val ratio: Float?
) {
    ORIGINAL("original", "Auto", null),
    RATIO_9_16("9_16", "9:16", 9f / 16f),
    RATIO_16_9("16_9", "16:9", 16f / 9f),
    RATIO_1_1("1_1", "1:1", 1f),
    RATIO_4_5("4_5", "4:5", 4f / 5f),
    RATIO_21_9("21_9", "21:9", 21f / 9f)
}

enum class TransitionPreset(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val category: String,
    val description: String,
    val shaderModeId: Int
) {
    NONE("none", "None", "Cut", "All", "Instant hard cut between clips", 0),
    CROSS_FADE("cross_fade", "Cross-Fade", "XFade", "Cross-Fade", "Silky audio & video cross-fade between clips", 12),
    DISSOLVE("dissolve", "Dissolve", "Dslv", "Cross-Fade", "Soft organic filmic cross-dissolve", 3),
    FADE_BLACK("fade_black", "Fade Black", "Fade", "Cross-Fade", "Smooth cinematic dip to black", 1),
    FADE_WHITE("fade_white", "Flash White", "Flash", "Cross-Fade", "Bright luminous flash cut", 2),
    SLIDE_LEFT("slide_left", "Slide Left", "Slide L", "Slide", "Horizontal push entering from right", 4),
    SLIDE_RIGHT("slide_right", "Slide Right", "Slide R", "Slide", "Horizontal push entering from left", 5),
    SLIDE_UP("slide_up", "Slide Up", "Slide U", "Slide", "Vertical push rising from bottom", 6),
    SLIDE_DOWN("slide_down", "Slide Down", "Slide D", "Slide", "Vertical push dropping from top", 7),
    WIPE_LEFT("wipe_left", "Wipe Left", "Wipe L", "Wipe", "Feathered right-to-left curtain wipe", 8),
    WIPE_RIGHT("wipe_right", "Wipe Right", "Wipe R", "Wipe", "Feathered left-to-right curtain wipe", 13),
    WIPE_UP("wipe_up", "Wipe Up", "Wipe U", "Wipe", "Feathered bottom-to-top vertical wipe", 14),
    WIPE_DOWN("wipe_down", "Wipe Down", "Wipe D", "Wipe", "Feathered top-to-bottom vertical wipe", 15),
    CIRCLE_IRIS("circle_iris", "Circle Iris", "Iris", "Wipe", "Classic cinema circular iris reveal", 9),
    ZOOM_IN("zoom_in", "Zoom In", "Zoom+", "Motion", "High-energy dynamic zoom punch into next clip", 10),
    ZOOM_OUT("zoom_out", "Zoom Out", "Zoom-", "Motion", "Smooth cinematic zoom pull-back reveal", 16),
    GLITCH_CUT("glitch_cut", "RGB Glitch", "Glitch", "Motion", "Cyber chromatic tear across the cut", 11),
    CUBE_3D("cube_3d", "3D Cube Spin", "Cube", "3D", "3D perspective cube rotation between cuts", 17),
    PAGE_FLIP("page_flip", "3D Page Turn", "Page", "3D", "Clean editorial page fold reveal", 18),
    SWIRL_SPIN("swirl_spin", "Spin Vortex", "Swirl", "3D", "Dynamic rotational vortex transition", 19),
    WHIP_BLUR("whip_blur", "Whip Pan Blur", "Whip", "Motion", "Directional motion-blurred whip cut", 20),
    LUMA_FADE("luma_fade", "Luma Matte", "Luma", "Cross-Fade", "Luminance threshold organic dissolve", 21),
    INK_BLEED("ink_bleed", "Ink Bleed", "Ink", "Stylize", "Organic liquid ink blot expansion reveal", 22),
    LIGHT_LEAK_CUT("light_leak_cut", "Light Leak", "Leak", "Stylize", "Anamorphic warm film burn transition", 23),
    FILM_ROLL("film_roll", "35mm Film Roll", "Film", "Stylize", "Vertical cinema film strip roll cut", 24),
    HEART_WIPE("heart_wipe", "Heart Iris", "Heart", "Wipe", "Smooth geometric heart iris reveal", 25),
    STAR_WIPE("star_wipe", "Star Iris", "Star", "Wipe", "Sharp 5-point star burst wipe", 26),
    GLASS_SHATTER("glass_shatter", "Glass Shatter", "Glass", "Stylize", "Faceted crystal shatter fracture transition", 27),
    PULL_OUT_BLUR("pull_out_blur", "Rack Out Blur", "Defocus", "Motion", "Dreamy optical defocus pull transition", 28),
    ANAMORPHIC_SWEEP("anamorphic_sweep", "Anamorphic Sweep", "Sweep", "Stylize", "Cinema cyan horizontal flare sweep cut", 29),
    LIQUID_DISTORT("liquid_distort", "Liquid Warp", "Liquid", "3D", "Organic fluid wave morph transition", 30),
    RADIAL_BLUR_CUT("radial_blur_cut", "Radial Spin Zoom", "SpinZoom", "Motion", "High-velocity radial spin blur cut", 31),
    SHUTTER_SLICE("shutter_slice", "Shutter Slices", "Blinds", "Wipe", "Multi-slat vertical cinema shutter wipe", 32),
    RGB_STRETCH("rgb_stretch", "RGB Pixel Stretch", "Stretch", "Motion", "Chromatic horizontal pixel smear cut", 33)
}

enum class TransitionEasing(
    val id: String,
    val displayName: String
) {
    SMOOTH("smooth", "Smooth"),
    LINEAR("linear", "Linear"),
    EASE_IN("ease_in", "Ease In"),
    EASE_OUT("ease_out", "Ease Out"),
    PUNCH("punch", "Punch")
}

data class TransitionConfig(
    val preset: TransitionPreset = TransitionPreset.NONE,
    val durationMs: Long = 600L,
    val easing: TransitionEasing = TransitionEasing.SMOOTH,
    val intensity: Float = 1.0f,
    val edgeSoftness: Float = 0.06f
) {
    val isActive: Boolean
        get() = preset != TransitionPreset.NONE && durationMs >= 150L
}

data class VolumeKeyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val volume: Float
)

enum class AudioAutomationTarget(val label: String) {
    BGM("Music (BGM)"),
    CLIP("Clip Audio"),
    EXTRA_TRACK("Audio Layer")
}

enum class StabilizationPreset(
    val id: String,
    val label: String,
    val strength: Float,
    val maxCropFraction: Float,
    val description: String
) {
    SUBTLE("subtle", "Minimal Crop", 0.45f, 0.06f, "Gentle micro-jitter damping (6% max crop)"),
    BALANCED("balanced", "Balanced", 0.72f, 0.10f, "Everyday handheld smoothing (10% max crop)"),
    CINEMATIC("cinematic", "Cinematic", 0.90f, 0.14f, "Silky gimbal-like glide (14% max crop)"),
    ACTION("action", "Hyper Lock", 1.0f, 0.18f, "Maximum shake removal for action (18% max crop)")
}

data class StabilizationSample(
    val timeMs: Long,
    val shakeX: Float,
    val shakeY: Float,
    val shakeRollDeg: Float
)

data class StabilizationConfig(
    val enabled: Boolean = false,
    val preset: StabilizationPreset = StabilizationPreset.BALANCED,
    val strength: Float = 0.72f,
    val maxCropFraction: Float = 0.10f,
    val lockHorizon: Boolean = true,
    val samples: List<StabilizationSample> = emptyList(),
    val shakeReductionPercent: Int = 0
)

data class TransformKeyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val scale: Float = 1.0f,
    val positionX: Float = 0.0f,
    val positionY: Float = 0.0f,
    val opacity: Float = 1.0f,
    val rotationDegrees: Float = 0.0f
)

data class OverlayClipSegment(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String = "",
    val orderIndex: Int = 0,
    val uriString: String,
    val displayName: String,
    val isImage: Boolean = false,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val timelineStartMs: Long = 0L,
    val scale: Float = 0.42f,
    val positionX: Float = 0.45f,
    val positionY: Float = 0.45f,
    val opacity: Float = 1.0f,
    val blendMode: OverlayBlendMode = OverlayBlendMode.NORMAL,
    val cornerRadius: Float = 0.08f,
    val volume: Float = 0.8f,
    val isMuted: Boolean = true,
    val filterPreset: ColorFilterPreset = ColorFilterPreset.ORIGINAL,
    val filterIntensity: Float = 0.85f,
    val colorGrading: ColorGradingConfig = ColorGradingConfig(),
    val chromaKey: ChromaKeyConfig = ChromaKeyConfig(),
    val planarPin: PlanarPinConfig = PlanarPinConfig(),
    val trackIndex: Int = 1,
    val isLocked: Boolean = false,
    val isHidden: Boolean = false,
    val isSolo: Boolean = false,
    val transformKeyframes: List<TransformKeyframe> = emptyList(),
    val thumbnails: List<Bitmap> = emptyList(),
    val waveformPeaks: List<Float> = emptyList()
) {
    val editedDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(400L)

    val timelineEndMs: Long
        get() = timelineStartMs.coerceAtLeast(0L) + editedDurationMs
}

enum class TextTitleFont(
    val id: String,
    val displayName: String,
    val styleTag: String
) {
    POPPINS("poppins", "Poppins", "Modern"),
    MONTSERRAT("montserrat", "Montserrat", "Studio"),
    BEBAS_NEUE("bebas_neue", "Bebas Neue", "Impact"),
    NOTO_DEVANAGARI("noto_sans_devanagari", "Noto Devanagari", "Hindi"),
    SPACE_GROTESK("space_grotesk", "Space Modern", "Clean"),
    PLAYFAIR("playfair_display", "Playfair Serif", "Cinema"),
    PACIFICO("pacifico", "Pacifico Script", "Hand"),
    OSWALD("oswald", "Oswald Impact", "Trailer"),
    PLUS_JAKARTA("plus_jakarta_sans", "Jakarta Sans", "UI"),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono", "Tech")
}

enum class TextAnimationPreset(
    val id: String,
    val displayName: String
) {
    NONE("none", "None"),
    FADE("fade", "Fade"),
    POP_SCALE("pop_scale", "Pop Bounce"),
    SLIDE_UP("slide_up", "Slide Up"),
    SLIDE_DOWN("slide_down", "Slide Down"),
    SLIDE_LEFT("slide_left", "Slide Left"),
    SLIDE_RIGHT("slide_right", "Slide Right"),
    TYPEWRITER("typewriter", "Typewriter"),
    BLUR_REVEAL("blur_reveal", "Blur Reveal"),
    GLITCH("glitch", "Glitch"),
    ZOOM_OUT("zoom_out", "Zoom Out")
}

enum class TextLoopAnimation(
    val id: String,
    val displayName: String
) {
    NONE("none", "None"),
    PULSE("pulse", "Pulse"),
    FLOAT("float", "Float"),
    WAVE("wave", "Wave"),
    SHAKE("shake", "Shake")
}

enum class TextAlignOption(val id: String, val label: String) {
    LEFT("left", "Left"),
    CENTER("center", "Center"),
    RIGHT("right", "Right")
}

enum class TextCaseOption(val id: String, val label: String) {
    NORMAL("normal", "Aa"),
    UPPERCASE("upper", "AA"),
    LOWERCASE("lower", "aa"),
    TITLE_CASE("title", "Title")
}

data class TextOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String = "",
    val orderIndex: Int = 0,
    val text: String = "YOUR TITLE",
    val font: TextTitleFont = TextTitleFont.POPPINS,
    val fontSizeSp: Float = 48f,
    val fontWeight: Int = 700,
    val lineHeightMult: Float = 1.15f,
    val letterSpacingEm: Float = 0.0f,
    val textAlign: TextAlignOption = TextAlignOption.CENTER,
    val textCase: TextCaseOption = TextCaseOption.NORMAL,
    val textColorHex: Long = 0xFFFFFFFF,
    val useGradient: Boolean = false,
    val gradientEndColorHex: Long = 0xFF00E5FF,
    val outlineColorHex: Long = 0xFF000000,
    val outlineWidthDp: Float = 4.0f,
    val shadowColorHex: Long = 0xFF000000,
    val shadowBlur: Float = 0.0f,
    val shadowOffsetX: Float = 3.0f,
    val shadowOffsetY: Float = 3.0f,
    val shadowOpacity: Float = 0.0f,
    val glowColorHex: Long = 0xFF00E5FF,
    val glowIntensity: Float = 0.0f,
    val backgroundColorHex: Long = 0x00000000,
    val backgroundOpacity: Float = 0.85f,
    val backgroundPaddingDp: Float = 12f,
    val backgroundCornerRadiusDp: Float = 10f,
    val curveDegrees: Float = 0.0f,
    val bubblePreset: TextBubblePreset = TextBubblePreset.NONE,
    val opacity: Float = 1.0f,
    val blendMode: OverlayBlendMode = OverlayBlendMode.NORMAL,
    val positionX: Float = 0.0f,
    val positionY: Float = 0.0f,
    val scale: Float = 1.0f,
    val rotationDegrees: Float = 0.0f,
    val startTimeMs: Long = 0L,
    val durationMs: Long = 3_000L,
    val entryAnimation: TextAnimationPreset = TextAnimationPreset.POP_SCALE,
    val exitAnimation: TextAnimationPreset = TextAnimationPreset.FADE,
    val loopAnimation: TextLoopAnimation = TextLoopAnimation.NONE,
    val animationDurationMs: Long = 450L,
    val aePreset: AeTextPreset = AeTextPreset.NONE,
    val aeAnimator: AeKineticAnimator = AeKineticAnimator.NONE,
    val aeAnimatorSpeed: Float = 1.0f,
    val aeGradientMidColorHex: Long = 0xFFA855F7,
    val aeExtrusionDepth: Float = 0.0f,
    val aeExtrusionColorHex: Long = 0xFF111827,
    val aeStrokeGradient: Boolean = false,
    val aeGlassBlur: Float = 0.0f,
    val transform3D: Transform3DConfig = Transform3DConfig(),
    val zDepthLayer: TextDepthLayer = TextDepthLayer.FRONT,
    val customFontPath: String? = null,
    val attachedTrackClipId: String? = null,
    val wordHighlightEnabled: Boolean = false,
    val highlightColorHex: Long = 0xFFFACC15L,
    val keyframes: List<TransformKeyframe> = emptyList(),
    val keyframeEasing: KeyframeEasingGraph = KeyframeEasingGraph.EASE_IN_OUT,
    val isLocked: Boolean = false,
    val isHidden: Boolean = false
) {
    val endTimeMs: Long
        get() = startTimeMs.coerceAtLeast(0L) + durationMs.coerceAtLeast(400L)
}

enum class QualityEnhancePreset(
    val id: String,
    val displayName: String,
    val badge: String,
    val description: String,
    val sharpness: Float,
    val clarity: Float,
    val hdrRange: Float,
    val vibrancy: Float,
    val denoise: Float
) {
    OFF("off", "Original", "Raw", "No quality enhancement applied", 0f, 0f, 0f, 0f, 0f),
    AUTO_HD("auto_hd", "Auto HD", "Smart", "Balanced detail, clarity, and color boost", 0.55f, 0.48f, 0.42f, 0.28f, 0.25f),
    ULTRA_4K("ultra_4k", "Ultra 4K", "4K+", "Crisp edge reconstruction & micro-contrast for 4K", 0.85f, 0.72f, 0.52f, 0.30f, 0.30f),
    VIVID_HDR("vivid_hdr", "Vivid HDR", "HDR", "Expanded dynamic range, deep blacks & luminous color", 0.50f, 0.58f, 0.82f, 0.65f, 0.20f),
    LOW_LIGHT("low_light", "Night Clean", "Denoise", "Lifts dim shadows while smoothing low-light grain", 0.35f, 0.30f, 0.68f, 0.22f, 0.80f),
    PORTRAIT("portrait", "Portrait Pro", "Face", "Crisp eyes & natural warm skin-tone polish", 0.45f, 0.35f, 0.38f, 0.24f, 0.45f)
}

data class QualityEnhanceConfig(
    val enabled: Boolean = false,
    val preset: QualityEnhancePreset = QualityEnhancePreset.OFF,
    val sharpness: Float = 0f,
    val clarity: Float = 0f,
    val hdrRange: Float = 0f,
    val vibrancy: Float = 0f,
    val denoise: Float = 0f
) {
    val isActive: Boolean
        get() = enabled && (
            sharpness > 0.01f ||
                clarity > 0.01f ||
                hdrRange > 0.01f ||
                vibrancy > 0.01f ||
                denoise > 0.01f
            )

    companion object {
        fun fromPreset(preset: QualityEnhancePreset): QualityEnhanceConfig = QualityEnhanceConfig(
            enabled = preset != QualityEnhancePreset.OFF,
            preset = preset,
            sharpness = preset.sharpness,
            clarity = preset.clarity,
            hdrRange = preset.hdrRange,
            vibrancy = preset.vibrancy,
            denoise = preset.denoise
        )

        /** Subtle automatic CapCut-style export polish applied when Auto Quality Enhance is toggled on. */
        val CAPCUT_AUTO_EXPORT_BOOST = QualityEnhanceConfig(
            enabled = true,
            preset = QualityEnhancePreset.AUTO_HD,
            sharpness = 0.40f,
            clarity = 0.35f,
            hdrRange = 0.32f,
            vibrancy = 0.20f,
            denoise = 0.22f
        )
    }
}

enum class MaskShape(
    val id: String,
    val label: String,
    val shaderId: Int
) {
    NONE("none", "None", 0),
    SPLIT("split", "Split", 1),
    FILMSTRIP("filmstrip", "Filmstrip", 2),
    CIRCLE("circle", "Circle", 3),
    RECTANGLE("rectangle", "Rectangle", 4),
    HEART("heart", "Heart", 5),
    STAR("star", "Star", 6)
}

data class MaskKeyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val centerX: Float = 0.0f,
    val centerY: Float = 0.0f,
    val width: Float = 0.60f,
    val height: Float = 0.60f,
    val rotationDegrees: Float = 0.0f,
    val feather: Float = 0.02f
)

data class ClipMaskConfig(
    val shape: MaskShape = MaskShape.NONE,
    val centerX: Float = 0.0f,
    val centerY: Float = 0.0f,
    val width: Float = 0.60f,
    val height: Float = 0.60f,
    val rotationDegrees: Float = 0.0f,
    val feather: Float = 0.02f,
    val cornerRadius: Float = 0.08f,
    val inverted: Boolean = false,
    val keyframes: List<MaskKeyframe> = emptyList()
) {
    val isActive: Boolean
        get() = shape != MaskShape.NONE
}

enum class CropAspectPreset(
    val id: String,
    val label: String,
    val ratio: Float?
) {
    FREE("free", "Free", null),
    RATIO_1_1("1_1", "1:1", 1f),
    RATIO_9_16("9_16", "9:16", 9f / 16f),
    RATIO_16_9("16_9", "16:9", 16f / 9f),
    RATIO_4_3("4_3", "4:3", 4f / 3f),
    RATIO_3_4("3_4", "3:4", 3f / 4f),
    RATIO_4_5("4_5", "4:5", 4f / 5f)
}

data class ClipCropTransformConfig(
    val preset: CropAspectPreset = CropAspectPreset.FREE,
    val cropLeft: Float = 0.0f,
    val cropTop: Float = 0.0f,
    val cropRight: Float = 0.0f,
    val cropBottom: Float = 0.0f,
    val rotation90Steps: Int = 0,
    val straightenDegrees: Float = 0.0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val zoom: Float = 1.0f
) {
    val isActive: Boolean
        get() = cropLeft > 0.002f ||
            cropTop > 0.002f ||
            cropRight > 0.002f ||
            cropBottom > 0.002f ||
            (rotation90Steps % 360) != 0 ||
            kotlin.math.abs(straightenDegrees) > 0.25f ||
            flipHorizontal ||
            flipVertical ||
            kotlin.math.abs(zoom - 1.0f) > 0.01f
}

data class ClipAudioCleanupConfig(
    val reduceNoiseEnabled: Boolean = false,
    val noiseReductionStrength: Float = 0.60f,
    val deHumEnabled: Boolean = true,
    val voiceClarityBoost: Float = 0.0f,
    val vocalIsolationEnabled: Boolean = false
) {
    val isActive: Boolean
        get() = reduceNoiseEnabled || voiceClarityBoost > 0.02f || vocalIsolationEnabled
}

enum class CanvasBackgroundMode(
    val id: String,
    val label: String,
    val shaderId: Int
) {
    BLACK("black", "Black", 0),
    SOLID_COLOR("color", "Color", 1),
    BLUR("blur", "Blur", 2)
}

enum class EditorTool(val label: String) {
    ENHANCE("Enhance"),
    COLOR_GRADE("Adjust"),
    TEXT_OVERLAY("Text"),
    EFFECTS("Effects"),
    STICKERS("Stickers"),
    VOICE_STUDIO("Voice Studio"),
    SPLIT("Split"),
    SPEED("Speed"),
    ANIMATION("Animation"),
    STYLE("Style"),
    REMOVE_BG("Remove BG"),
    CROP("Crop"),
    MASK("Mask"),
    NOISE_REDUCE("Reduce Noise"),
    VOICE_FX("Voice FX"),
    AUDIO_ISOLATION("Isolate Voice"),
    RETOUCH("Retouch"),
    MOTION_BLUR("Motion Blur"),
    CAMERA_TRACKING("Track"),
    RELIGHT("Relight"),
    DRAW("Draw"),
    OPACITY("Opacity"),
    CANVAS("Canvas"),
    FREEZE("Freeze"),
    STABILIZE("Stabilize"),
    KEYFRAMES("Keyframes"),
    PIP_OVERLAY("Overlay"),
    CHROMA_KEY("Chroma Key"),
    FILTERS("Filters"),
    TRANSITIONS("Transitions"),
    AUDIO("Audio"),
    AUDIO_KEYFRAMES("Vol Curve"),
    BEATS("Beats"),
    RECORD_VOICEOVER("Voiceover"),
    AUTO_CAPTIONS("Auto Captions"),
    TEXT_TO_SPEECH("Text-to-Speech"),
    AUTO_LYRICS("Auto Lyrics"),
    TRANSFORM_3D("3D Studio"),
    ADJUSTMENT_LAYER("Adjust Layer"),
    AUTO_REFRAME("Auto Reframe"),
    OBJECT_TRACK("Object Track"),
    COMPOUND_CLIP("Compound"),
    TELEPROMPTER_CAMERA("Camera"),
    CLOUD_SYNC("Cloud Sync"),
    AI_STUDIO("AI Studio"),
    AI_ASSISTANT("AI Assistant"),
    GRAPH_EDITOR("Graph Curve"),
    PARTICLE_VFX("3D Particles"),
    FACE_BEAUTY("Face Beauty"),
    COLLAGE_GRID("Split Collage"),
    AUDIO_VISUALIZER("Visualizer"),
    TEN_BAND_EQ("10-Band EQ"),
    DIRECTOR_LAB("Next-Gen Lab"),
    TRIM("Trim")
}

data class ChromaKeyConfig(
    val enabled: Boolean = false,
    val keyColor: ChromaKeyColor = ChromaKeyColor.GREEN,
    val customKeyColorHex: Long = 0xFF14D92A,
    val sensitivity: Float = 0.36f,
    val smoothness: Float = 0.14f,
    val spillSuppression: Float = 0.35f,
    val backdropColorHex: Long = 0xFF0F172A
) {
    val effectiveKeyColorHex: Long
        get() = if (keyColor == ChromaKeyColor.CUSTOM) customKeyColorHex else keyColor.argb

    fun resolvedTargetRgb(): Triple<Float, Float, Float> {
        return if (keyColor == ChromaKeyColor.CUSTOM) {
            val argb = customKeyColorHex.toInt()
            val r = ((argb shr 16) and 0xFF) / 255f
            val g = ((argb shr 8) and 0xFF) / 255f
            val b = (argb and 0xFF) / 255f
            Triple(r, g, b)
        } else {
            Triple(keyColor.targetR, keyColor.targetG, keyColor.targetB)
        }
    }
}

data class ClipSegment(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String = "",
    val orderIndex: Int = 0,
    val uriString: String,
    val displayName: String,
    val isImage: Boolean = false,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val speed: Float = 1.0f,
    val speedCurve: SpeedCurveConfig = SpeedCurveConfig(),
    val isReversed: Boolean = false,
    val reversedUriString: String? = null,
    val proxyUriString: String? = null,
    val opticalFlow: OpticalFlowConfig = OpticalFlowConfig(),
    val autoReframe: AutoReframeConfig = AutoReframeConfig(),
    val objectTrack: ObjectTrackConfig = ObjectTrackConfig(),
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val fadeInEnabled: Boolean = false,
    val fadeOutEnabled: Boolean = false,
    val filterPreset: ColorFilterPreset = ColorFilterPreset.ORIGINAL,
    val filterIntensity: Float = 0.85f,
    val effectPreset: VisualEffectPreset = VisualEffectPreset.NONE,
    val clipAnimation: ClipAnimationConfig = ClipAnimationConfig(),
    val styleConfig: ClipStyleConfig = ClipStyleConfig(),
    val bgRemoval: BgRemovalConfig = BgRemovalConfig(),
    val retouch: RetouchConfig = RetouchConfig(),
    val voiceFx: ClipVoiceFxConfig = ClipVoiceFxConfig(),
    val motionBlur: MotionBlurConfig = MotionBlurConfig(),
    val cameraTracking: CameraTrackingConfig = CameraTrackingConfig(),
    val relight: RelightConfig = RelightConfig(),
    val qualityEnhance: QualityEnhanceConfig = QualityEnhanceConfig(),
    val colorGrading: ColorGradingConfig = ColorGradingConfig(),
    val chromaKey: ChromaKeyConfig = ChromaKeyConfig(),
    val mask: ClipMaskConfig = ClipMaskConfig(),
    val cropTransform: ClipCropTransformConfig = ClipCropTransformConfig(),
    val audioCleanup: ClipAudioCleanupConfig = ClipAudioCleanupConfig(),
    val opacity: Float = 1.0f,
    val blendMode: OverlayBlendMode = OverlayBlendMode.NORMAL,
    val canvasBgMode: CanvasBackgroundMode = CanvasBackgroundMode.BLACK,
    val canvasBgColorHex: Long = 0xFF000000,
    val stabilization: StabilizationConfig = StabilizationConfig(),
    val transitionOut: TransitionConfig = TransitionConfig(),
    val volumeKeyframes: List<VolumeKeyframe> = emptyList(),
    val transformKeyframes: List<TransformKeyframe> = emptyList(),
    val keyframeEasing: KeyframeEasingGraph = KeyframeEasingGraph.EASE_IN_OUT,
    val transform3D: Transform3DConfig = Transform3DConfig(),
    val videoInpaint: VideoInpaintConfig = VideoInpaintConfig(),
    val proUltraEffects: ProUltraClipEffects = ProUltraClipEffects(),
    val thumbnails: List<Bitmap> = emptyList(),
    val waveformPeaks: List<Float> = emptyList()
) {
    /** Playback/export source URI: automatically uses rendered reversed MP4 when Reverse is active. */
    val playbackUriString: String
        get() = if (isReversed && !reversedUriString.isNullOrBlank()) reversedUriString else uriString

    /** Preview playback URI: uses lightweight proxy when available & preview mode is scaled, never for final export. */
    fun previewPlaybackUri(preferProxy: Boolean): String {
        if (isReversed && !reversedUriString.isNullOrBlank()) return reversedUriString
        if (preferProxy && !proxyUriString.isNullOrBlank()) return proxyUriString
        return uriString
    }

    val effectivePlaybackSpeed: Float
        get() = if (speedCurve.isActive) speedCurve.effectiveAverageSpeed() else speed.coerceIn(0.25f, 4.0f)

    val rawSelectedDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(300L)

    val editedDurationMs: Long
        get() = (rawSelectedDurationMs / effectivePlaybackSpeed).toLong().coerceAtLeast(250L)
}

data class AudioTrackItem(
    val id: String,
    val title: String,
    val categoryTag: String,
    val durationMs: Long,
    val uriString: String,
    val isBuiltIn: Boolean = true,
    val isSoundFx: Boolean = false
)

enum class ProjectSaveStatus {
    IDLE,
    SAVING,
    SAVED,
    RECONNECTING,
    ERROR
}

enum class ExportBitrateTier(
    val id: String,
    val label: String,
    val subtitle: String,
    val multiplier: Float
) {
    STANDARD("standard", "Recommended", "Fast upload & crisp quality", 1.0f),
    HIGH("high", "High", "Studio mastering clarity", 1.45f),
    ULTRA("ultra", "Ultra", "Max detail for 4K 60fps", 2.0f)
}

data class StudioProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Untitled Edit",
    val aspectRatio: AspectRatioOption = AspectRatioOption.ORIGINAL,
    val audioTrackTitle: String? = null,
    val audioTrackUriString: String? = null,
    val audioVolume: Float = 0.75f,
    val audioLooping: Boolean = true,
    val audioStartOffsetMs: Long = 0L,
    val autoEnhanceExport: Boolean = true,
    val bgmVolumeKeyframes: List<VolumeKeyframe> = emptyList(),
    val bgmWaveformPeaks: List<Float> = emptyList(),
    val beatMarkers: List<BeatMarker> = emptyList(),
    val drawingStrokes: List<DrawingStroke> = emptyList(),
    val vectorShapes: List<VectorTrimShapeItem> = emptyList(),
    val clips: List<ClipSegment> = emptyList(),
    val overlayClips: List<OverlayClipSegment> = emptyList(),
    val textOverlays: List<TextOverlayItem> = emptyList(),
    val effectClips: List<VideoEffectClip> = emptyList(),
    val stickerOverlays: List<StickerOverlayItem> = emptyList(),
    val nullObjects: List<NullObjectLayer> = emptyList(),
    val adjustmentLayers: List<AdjustmentLayerClip> = emptyList(),
    val compoundGroups: List<CompoundClipGroup> = emptyList(),
    val extraAudioTracks: List<AdditionalAudioTrack> = emptyList(),
    val customFonts: List<CustomFontEntry> = emptyList(),
    val coverFrameTimeMs: Long = 0L,
    val coverTitleText: String = "",
    val brandWatermark: BrandWatermarkConfig = BrandWatermarkConfig(),
    val camera3D: Camera3DConfig = Camera3DConfig(),
    val models3D: List<Obj3DLayerItem> = emptyList(),
    val loudnessStandard: com.example.media.LoudnessTargetStandard = com.example.media.LoudnessTargetStandard.OFF,
    val loudnessGainFactor: Float = 1.0f,
    val lastPlayheadMs: Long = 0L,
    val selectedClipId: String? = null,
    val notes: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val totalDurationMs: Long
        get() = clips.sumOf { it.editedDurationMs }

    val appliedEffectLabels: List<String>
        get() {
            val tags = LinkedHashSet<String>()
            var hasVolKeyframes = bgmVolumeKeyframes.isNotEmpty()
            var hasTransformKeyframes = false
            if (autoEnhanceExport) {
                tags.add("Auto HD Export")
            }
            clips.forEachIndexed { idx, clip ->
                if (clip.qualityEnhance.isActive) {
                    tags.add(
                        if (clip.qualityEnhance.preset != QualityEnhancePreset.OFF) {
                            clip.qualityEnhance.preset.displayName
                        } else "Enhanced"
                    )
                }
                if (clip.colorGrading.isActive) {
                    tags.add(
                        if (clip.colorGrading.lutPreset != ColorLutPreset.NONE) {
                            clip.colorGrading.lutPreset.displayName
                        } else "Color Grade"
                    )
                }
                if (clip.filterPreset != ColorFilterPreset.ORIGINAL) {
                    tags.add(clip.filterPreset.displayName)
                }
                if (clip.effectPreset != VisualEffectPreset.NONE) {
                    tags.add(clip.effectPreset.displayName)
                }
                if (clip.chromaKey.enabled) {
                    tags.add("Chroma Key")
                }
                if (clip.mask.isActive) {
                    tags.add("Mask: ${clip.mask.shape.label}")
                }
                if (clip.cropTransform.isActive) {
                    tags.add("Cropped")
                }
                if (clip.audioCleanup.isActive && !clip.isImage) {
                    tags.add("Noise Clean")
                }
                if (clip.stabilization.enabled && !clip.isImage) {
                    tags.add("Stabilized")
                }
                if (kotlin.math.abs(clip.speed - 1.0f) > 0.05f) {
                    tags.add("${clip.speed}x")
                }
                if (idx < clips.lastIndex && clip.transitionOut.isActive) {
                    tags.add(clip.transitionOut.preset.displayName)
                }
                if (clip.volumeKeyframes.isNotEmpty()) {
                    hasVolKeyframes = true
                }
                if (clip.transformKeyframes.isNotEmpty()) {
                    hasTransformKeyframes = true
                }
            }
            if (!audioTrackTitle.isNullOrBlank()) {
                tags.add("BGM")
            }
            if (hasVolKeyframes) {
                tags.add("Vol Curve")
            }
            if (hasTransformKeyframes) {
                tags.add("Keyframes")
            }
            if (overlayClips.isNotEmpty()) {
                tags.add("PiP")
            }
            if (textOverlays.isNotEmpty()) {
                tags.add("Text")
            }
            if (effectClips.any { !it.isHidden }) {
                tags.add("Video FX")
            }
            if (stickerOverlays.any { !it.isHidden }) {
                tags.add("Stickers")
            }
            if (models3D.any { !it.isHidden }) {
                tags.add("3D Models")
            }
            return tags.toList().take(25)
        }
}

enum class ExportPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val resolutionHeight: Int,
    val fps: Int,
    val bitrateTier: ExportBitrateTier,
    val autoEnhanceQuality: Boolean,
    val useHevc: Boolean,
    val audioBitrateKbps: Int
) {
    MASTER_4K_60(
        id = "master_4k60",
        label = "4K 60fps Master",
        subtitle = "HEVC • Ultra • HDR",
        resolutionHeight = 2160,
        fps = 60,
        bitrateTier = ExportBitrateTier.ULTRA,
        autoEnhanceQuality = true,
        useHevc = true,
        audioBitrateKbps = 320
    ),
    YOUTUBE_4K(
        id = "youtube_4k",
        label = "YouTube 4K",
        subtitle = "H.264 • 60fps • High",
        resolutionHeight = 2160,
        fps = 60,
        bitrateTier = ExportBitrateTier.HIGH,
        autoEnhanceQuality = true,
        useHevc = false,
        audioBitrateKbps = 256
    ),
    SOCIAL_1080_60(
        id = "social_1080_60",
        label = "Reels / Shorts",
        subtitle = "1080p • 60fps • Crisp",
        resolutionHeight = 1080,
        fps = 60,
        bitrateTier = ExportBitrateTier.HIGH,
        autoEnhanceQuality = true,
        useHevc = false,
        audioBitrateKbps = 256
    ),
    COMPACT_MP4(
        id = "compact_mp4",
        label = "Fast Share",
        subtitle = "1080p • 30fps • Light",
        resolutionHeight = 1080,
        fps = 30,
        bitrateTier = ExportBitrateTier.STANDARD,
        autoEnhanceQuality = false,
        useHevc = false,
        audioBitrateKbps = 192
    );

    fun toExportConfig(): ExportConfig = ExportConfig(
        resolutionHeight = resolutionHeight,
        fps = fps,
        bitrateTier = bitrateTier,
        autoEnhanceQuality = autoEnhanceQuality,
        useHevc = useHevc,
        audioBitrateKbps = audioBitrateKbps,
        highPrecisionOverlays = resolutionHeight >= 1440
    )
}

data class ExportConfig(
    val resolutionHeight: Int = 2160,
    val fps: Int = 60,
    val bitrateTier: ExportBitrateTier = ExportBitrateTier.HIGH,
    val autoEnhanceQuality: Boolean = true,
    val smartHdr: Boolean = false,
    val hdr10BitHlg: Boolean = false,
    val useHevc: Boolean = false,
    val audioBitrateKbps: Int = 256,
    val highPrecisionOverlays: Boolean = true,
    val outputFormat: ExportOutputFormat = ExportOutputFormat.MP4_VIDEO,
    val coverFrameTimeMs: Long = 0L,
    val coverTitleText: String = "",
    val coverOverlayEnabled: Boolean = false
) {
    val resolutionLabel: String
        get() = when (resolutionHeight) {
            2160 -> "4K"
            1440 -> "2K"
            1080 -> "1080P"
            else -> "720P"
        }

    val codecLabel: String
        get() = if (useHevc) "H.265 HEVC" else "H.264 AVC"

    fun targetVideoBitrateBps(): Int {
        val baseBps = when (resolutionHeight) {
            2160 -> 34_000_000
            1440 -> 18_000_000
            1080 -> 10_000_000
            else -> 5_500_000
        }
        val fpsScale = when (fps) {
            120 -> 1.85f
            60 -> 1.45f
            24 -> 0.88f
            else -> 1.0f
        }
        val codecScale = if (useHevc) 0.78f else 1.0f
        return (baseBps * fpsScale * bitrateTier.multiplier * codecScale)
            .toInt()
            .coerceIn(3_000_000, 85_000_000)
    }

    fun targetBitrateMbps(): Float = targetVideoBitrateBps() / 1_000_000f

    fun outputDimensionsFor(aspectRatio: AspectRatioOption): Pair<Int, Int> {
        val ratio = aspectRatio.ratio ?: (16f / 9f)
        val rawH = resolutionHeight.coerceIn(720, 2160)
        val rawW = (rawH * ratio).toInt().coerceAtLeast(360)
        val evenW = if (rawW % 2 == 0) rawW else rawW + 1
        val evenH = if (rawH % 2 == 0) rawH else rawH + 1
        return evenW to evenH
    }

    fun estimateFileSizeBytes(durationMs: Long): Long {
        val seconds = (durationMs.coerceAtLeast(1000L)) / 1000.0
        val totalBps = targetVideoBitrateBps().toDouble() + (audioBitrateKbps.coerceIn(128, 320) * 1000.0)
        return ((totalBps / 8.0) * seconds).toLong()
    }
}

sealed interface ExportState {
    data object Idle : ExportState
    data class Exporting(
        val progressPercent: Int,
        val stageLabel: String = "Rendering timeline...",
        val elapsedMs: Long = 0L,
        val estimatedRemainingMs: Long? = null,
        val codecSummary: String = "",
        val bitrateMbps: Float = 0f
    ) : ExportState
    data class Success(
        val outputUriString: String,
        val shareUriString: String,
        val fileName: String,
        val sizeBytes: Long,
        val resolutionLabel: String = "4K",
        val fps: Int = 60,
        val autoEnhanced: Boolean = true,
        val codecLabel: String = "H.264 MP4",
        val dimensionsLabel: String = "",
        val durationRenderMs: Long = 0L,
        val usedFallbackCodec: Boolean = false
    ) : ExportState
    data class Error(val message: String) : ExportState
}
