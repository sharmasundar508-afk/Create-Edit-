package com.example.model.vault

import com.example.model.AeKineticAnimator
import com.example.model.AeTextPreset
import com.example.model.ChromaKeyColor
import com.example.model.ColorFilterPreset
import com.example.model.ColorLutPreset
import com.example.model.MaskShape
import com.example.model.OverlayBlendMode
import com.example.model.TextAnimationPreset
import com.example.model.TextBubblePreset
import com.example.model.TextLoopAnimation
import com.example.model.TextTitleFont
import com.example.model.TransitionEasing
import com.example.model.TransitionPreset
import com.example.model.VideoEffectType

enum class FxSuperCategory(
    val id: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val accentHex: Long,
    val targetHint: String
) {
    TRANSITIONS(
        id = "transitions",
        label = "Transitions Effects",
        shortLabel = "Transitions",
        subtitle = "Cuts, whips, 3D flips, leaks & beat drops",
        accentHex = 0xFF00E5FFL,
        targetHint = "Applies to selected clip cut"
    ),
    COLOR_LIGHTING(
        id = "color_lighting",
        label = "Color & Lighting Effects",
        shortLabel = "Color & Light",
        subtitle = "LUTs, tone curves, golden hour & neon grades",
        accentHex = 0xFFF59E0BL,
        targetHint = "Grades selected clip color"
    ),
    MOTION_TRANSFORM(
        id = "motion_transform",
        label = "Motion & Transform Effects",
        shortLabel = "Motion",
        subtitle = "Dynamic zooms, pans, shakes, blur & flips",
        accentHex = 0xFFA855F7L,
        targetHint = "Animates clip motion & shutter"
    ),
    COMPOSITING_KEYING(
        id = "compositing_keying",
        label = "Compositing & Keying Effects",
        shortLabel = "Key & Blend",
        subtitle = "Blend modes, chroma screen, masks & double exposure",
        accentHex = 0xFF10B981L,
        targetHint = "Sets blend, mask or chroma key"
    ),
    BLUR_DISTORTION_STYLIZE(
        id = "blur_distortion_stylize",
        label = "Blur, Distortion & Stylize Effects",
        shortLabel = "Blur & Stylize",
        subtitle = "Optical blurs, glitch, warp, VHS, comic & mirror",
        accentHex = 0xFFEC4899L,
        targetHint = "Adds GPU shader layer to FX track"
    ),
    VFX_CGI_PARTICLES(
        id = "vfx_cgi_particles",
        label = "VFX / CGI & Particle Effects",
        shortLabel = "VFX & CGI",
        subtitle = "Fire, lightning, rain, fog, fireworks, aura & 4D",
        accentHex = 0xFFF97316L,
        targetHint = "Adds VFX particle layer to FX track"
    ),
    TEXT_OVERLAY(
        id = "text_overlay",
        label = "Text & Overlay Effects",
        shortLabel = "Text & Overlay",
        subtitle = "Neon, 3D gold, glass, kinetic titles & bubbles",
        accentHex = 0xFF38BDF8L,
        targetHint = "Creates or styles title overlay"
    )
}

sealed interface FxVaultPayload {
    data class Transition(
        val preset: TransitionPreset,
        val durationMs: Long,
        val easing: TransitionEasing,
        val intensity: Float,
        val edgeSoftness: Float
    ) : FxVaultPayload

    data class ColorLighting(
        val filterPreset: ColorFilterPreset,
        val filterIntensity: Float,
        val lutPreset: ColorLutPreset,
        val lutIntensity: Float,
        val exposure: Float = 0f,
        val contrast: Float = 0f,
        val brightness: Float = 0f,
        val highlights: Float = 0f,
        val shadows: Float = 0f,
        val saturation: Float = 0f,
        val vibrance: Float = 0f,
        val temperature: Float = 0f,
        val tint: Float = 0f,
        val hue: Float = 0f,
        val clarity: Float = 0f,
        val sharpen: Float = 0f,
        val fade: Float = 0f,
        val vignette: Float = 0f,
        val filmGrain: Float = 0f,
        val redMidShift: Float = 0f,
        val greenMidShift: Float = 0f,
        val blueMidShift: Float = 0f,
        val skinSmooth: Float = 0f,
        val faceRelight: Float = 0f
    ) : FxVaultPayload

    data class MotionTransform(
        val transformPresetId: String,
        val motionBlurEnabled: Boolean = false,
        val motionBlurStrength: Float = 0f,
        val motionBlurAngleDeg: Float = 0f,
        val flipH: Boolean? = null,
        val flipV: Boolean? = null,
        val rotateSteps: Int = 0,
        val speedHint: Float? = null,
        val pairedEffect: VideoEffectType? = null,
        val pairedEffectIntensity: Float = 0.65f,
        val pairedEffectSpeed: Float = 0.55f
    ) : FxVaultPayload

    data class CompositingKeying(
        val blendMode: OverlayBlendMode = OverlayBlendMode.NORMAL,
        val opacity: Float = 1f,
        val maskShape: MaskShape = MaskShape.NONE,
        val maskFeather: Float = 0.04f,
        val maskInverted: Boolean = false,
        val maskCornerRadius: Float = 0.08f,
        val maskRotationDeg: Float = 0f,
        val maskWidth: Float = 0.65f,
        val maskHeight: Float = 0.65f,
        val chromaEnabled: Boolean = false,
        val chromaColor: ChromaKeyColor = ChromaKeyColor.GREEN,
        val chromaSimilarity: Float = 0.35f,
        val chromaSmoothness: Float = 0.12f,
        val chromaSpill: Float = 0.35f
    ) : FxVaultPayload

    data class EffectShader(
        val effectType: VideoEffectType,
        val intensity: Float,
        val speed: Float,
        val frequency: Float = 0.5f,
        val radius: Float = 0.5f,
        val tintHex: Long = 0xFF00E5FFL
    ) : FxVaultPayload

    data class TextOverlay(
        val sampleText: String,
        val font: TextTitleFont,
        val textColorHex: Long,
        val useGradient: Boolean,
        val gradientEndColorHex: Long,
        val aeGradientMidColorHex: Long,
        val outlineColorHex: Long,
        val outlineWidthDp: Float,
        val shadowBlur: Float,
        val shadowOpacity: Float,
        val glowColorHex: Long,
        val glowIntensity: Float,
        val backgroundColorHex: Long,
        val backgroundOpacity: Float,
        val bubblePreset: TextBubblePreset,
        val entryAnimation: TextAnimationPreset,
        val loopAnimation: TextLoopAnimation,
        val aePreset: AeTextPreset,
        val aeAnimator: AeKineticAnimator,
        val extrusionDepth: Float = 0f,
        val glassBlur: Float = 0f,
        val curveDegrees: Float = 0f,
        val letterSpacingEm: Float = 0f,
        val blendMode: OverlayBlendMode = OverlayBlendMode.NORMAL
    ) : FxVaultPayload
}

data class FxVaultPreset(
    val id: String,
    val name: String,
    val superCategory: FxSuperCategory,
    val subCategory: String,
    val badge: String,
    val swatchA: Long,
    val swatchB: Long,
    val payload: FxVaultPayload
)
