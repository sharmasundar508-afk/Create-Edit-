package com.example.model

import java.util.UUID

/**
 * Models for the 7 Pro Expansion modules:
 * 1. Optical Flow smooth slow-motion interpolation
 * 2. Real Motion / Object Tracking & Auto Reframe
 * 3. Adjustment Layers, Compound Clips & Multi-Track Audio
 * 4. Custom Fonts (.ttf/.otf) & Animated Sticker / GIF motion
 * 5. Multi-Format Export (MP4, Animated GIF, Audio WAV/M4A) & Cover Frame
 */

data class ObjectTrackKeyframe(
    val timeMs: Long,
    val x: Float,
    val y: Float,
    val scale: Float = 1.0f
)

enum class TrackedAttachmentType(val id: String, val label: String) {
    NONE("none", "None"),
    TEXT("text", "Text Layer"),
    STICKER("sticker", "Sticker"),
    MOSAIC_BLUR("mosaic", "Blur Censor")
}

data class ObjectTrackConfig(
    val enabled: Boolean = false,
    val targetLabel: String = "Subject 1",
    val anchorX: Float = 0.0f,
    val anchorY: Float = 0.0f,
    val boxSize: Float = 0.24f,
    val attachmentType: TrackedAttachmentType = TrackedAttachmentType.NONE,
    val attachedLayerId: String? = null,
    val keyframes: List<ObjectTrackKeyframe> = emptyList()
) {
    val isActive: Boolean
        get() = enabled && keyframes.isNotEmpty()
}

data class AutoReframeConfig(
    val enabled: Boolean = false,
    val targetRatio: AspectRatioOption = AspectRatioOption.RATIO_9_16,
    val smoothing: Float = 0.72f,
    val zoomPadding: Float = 1.08f,
    val keyframes: List<ObjectTrackKeyframe> = emptyList()
) {
    val isActive: Boolean
        get() = enabled && targetRatio.ratio != null
}

data class OpticalFlowConfig(
    val enabled: Boolean = false,
    val smoothness: Float = 0.75f,
    val targetFps: Int = 60
) {
    val isActive: Boolean
        get() = enabled && smoothness > 0.05f
}

data class AdjustmentLayerClip(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Adjustment Layer",
    val startTimeMs: Long = 0L,
    val durationMs: Long = 5_000L,
    val orderIndex: Int = 0,
    val filterPreset: ColorFilterPreset = ColorFilterPreset.CINEMATIC,
    val filterIntensity: Float = 0.75f,
    val exposure: Float = 0.0f,
    val contrast: Float = 0.0f,
    val saturation: Float = 0.0f,
    val warmth: Float = 0.0f,
    val vignette: Float = 0.0f,
    val opacity: Float = 1.0f,
    val isLocked: Boolean = false,
    val isHidden: Boolean = false
) {
    val endTimeMs: Long
        get() = startTimeMs.coerceAtLeast(0L) + durationMs.coerceAtLeast(400L)
}

data class CompoundClipGroup(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Compound Clip",
    val clipIds: List<String> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis()
)

data class AdditionalAudioTrack(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Audio Track",
    val uriString: String,
    val startOffsetMs: Long = 0L,
    val durationMs: Long = 4_000L,
    val volume: Float = 0.85f,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val volumeKeyframes: List<VolumeKeyframe> = emptyList(),
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val isLocked: Boolean = false,
    val isVoiceover: Boolean = false,
    val waveformPeaks: List<Float> = emptyList(),
    val orderIndex: Int = 0
) {
    val endOffsetMs: Long
        get() = startOffsetMs.coerceAtLeast(0L) + durationMs.coerceAtLeast(250L)
}

data class CustomFontEntry(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val filePath: String
)

enum class AnimatedStickerMotion(val id: String, val label: String) {
    STATIC("static", "Static"),
    BOUNCE("bounce", "Bounce"),
    PULSE("pulse", "Pulse"),
    FLOAT("float", "Float"),
    SPIN("spin", "Spin"),
    WIGGLE("wiggle", "Wiggle")
}

enum class ExportOutputFormat(
    val id: String,
    val label: String,
    val extension: String,
    val mimeType: String,
    val subtitle: String
) {
    MP4_VIDEO("mp4", "MP4 Video", "mp4", "video/mp4", "Full HD / 4K video + audio"),
    ANIMATED_GIF("gif", "Animated GIF", "gif", "image/gif", "Looping shareable GIF"),
    TRANSPARENT_PNG_SEQUENCE("png_seq", "PNG Sequence", "zip", "application/zip", "Frame-by-frame ARGB PNGs (.zip)"),
    AUDIO_WAV("wav", "Audio WAV", "wav", "audio/wav", "Lossless stereo audio only"),
    AUDIO_M4A("m4a", "Audio M4A", "m4a", "audio/mp4", "Compact AAC stereo audio")
}

enum class SpeechCaptionLanguage(val localeTag: String, val label: String) {
    HINGLISH("hi-IN", "Hinglish"),
    HINDI("hi-IN", "Hindi (हिन्दी)"),
    ENGLISH_INDIA("en-IN", "English (IN)"),
    ENGLISH_US("en-US", "English (US)"),
    MARATHI("mr-IN", "Marathi (मराठी)"),
    PUNJABI("pa-IN", "Punjabi (ਪੰਜਾਬੀ)"),
    TAMIL("ta-IN", "Tamil (தமிழ்)"),
    TELUGU("te-IN", "Telugu (తెలుగు)"),
    BENGALI("bn-IN", "Bengali (বাংলা)"),
    GUJARATI("gu-IN", "Gujarati (ગુજરાતી)")
}

enum class CaptionAudioSourceMode(val id: String, val label: String) {
    ALL_MEDIA("all", "Auto (Video + Audio)"),
    AUDIO_TRACKS("audio_tracks", "Audio Tracks"),
    VIDEO_CLIPS("video_clips", "Video Clips")
}

enum class CaptionVisualStyle(val id: String, val label: String) {
    KARAOKE_POP("karaoke_pop", "Karaoke Pop"),
    HORMOZI_BOUNCE("hormozi_bounce", "Hormozi Bounce"),
    DESI_GOLD_GLOW("desi_gold_glow", "Desi Gold Glow"),
    CLEAN_BOX("clean_box", "Clean Box"),
    NEON_GLOW("neon_glow", "Neon Glow"),
    BOLD_OUTLINE("bold_outline", "Bold Outline")
}

data class TeleprompterConfig(
    val script: String = "Welcome to Create Edit! Read your script smoothly while recording directly to your timeline.",
    val scrollSpeedWpm: Int = 120,
    val fontSizeSp: Float = 24f,
    val overlayOpacity: Float = 0.65f,
    val mirrorText: Boolean = false,
    val countdownSeconds: Int = 3
)

/**
 * Moving Video AI Object Eraser / Regional Temporal Inpainting configuration.
 */
data class VideoInpaintConfig(
    val enabled: Boolean = false,
    val centerX: Float = 0.0f,         // -0.9..0.9 normalized stage
    val centerY: Float = 0.0f,
    val radiusX: Float = 0.14f,        // 0.04..0.45
    val radiusY: Float = 0.10f,        // 0.04..0.45
    val feather: Float = 0.35f,        // 0.05..0.80
    val textureGrain: Float = 0.25f,   // 0..1 micro-grain blend
    val followObjectTrack: Boolean = true,
    val keyframes: List<ObjectTrackKeyframe> = emptyList()
) {
    val isActive: Boolean
        get() = enabled && radiusX > 0.02f && radiusY > 0.02f
}

/**
 * 4-Corner Planar Pin Perspective Quad for PiP overlays (CapCut / LumaFusion / After Effects).
 * Coordinates live in normalized overlay space [-0.5 .. +0.5], where defaults form an identity rectangle.
 */
data class PlanarPinConfig(
    val enabled: Boolean = false,
    val tlX: Float = -0.5f,
    val tlY: Float = -0.5f,
    val trX: Float = 0.5f,
    val trY: Float = -0.5f,
    val brX: Float = 0.5f,
    val brY: Float = 0.5f,
    val blX: Float = -0.5f,
    val blY: Float = 0.5f
) {
    val isActive: Boolean
        get() = enabled && (
            kotlin.math.abs(tlX + 0.5f) > 0.005f || kotlin.math.abs(tlY + 0.5f) > 0.005f ||
                kotlin.math.abs(trX - 0.5f) > 0.005f || kotlin.math.abs(trY + 0.5f) > 0.005f ||
                kotlin.math.abs(brX - 0.5f) > 0.005f || kotlin.math.abs(brY - 0.5f) > 0.005f ||
                kotlin.math.abs(blX + 0.5f) > 0.005f || kotlin.math.abs(blY - 0.5f) > 0.005f
            )
}

enum class TrimMode(val id: String, val label: String) {
    TRIM("trim", "Trim"),
    SLIP("slip", "Slip"),
    SLIDE("slide", "Slide")
}

