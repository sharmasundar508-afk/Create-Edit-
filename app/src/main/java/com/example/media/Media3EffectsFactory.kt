package com.example.media

import android.content.Context
import android.graphics.Color
import android.graphics.Matrix
import android.opengl.GLES20
import androidx.media3.common.Effect
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Effects
import com.example.model.BgRemovalConfig
import com.example.model.ChromaKeyConfig
import com.example.model.ClipSegment
import com.example.model.ColorFilterPreset
import com.example.model.TextOverlayItem
import com.example.model.Transform3DConfig
import com.example.model.TransitionConfig
import com.example.model.VisualEffectPreset
import kotlin.math.abs
import kotlin.math.sin

@UnstableApi
object Media3EffectsFactory {

    fun buildEffectsForClip(
        clip: ClipSegment,
        incomingTransition: TransitionConfig? = null,
        outgoingTransition: TransitionConfig? = null,
        autoEnhanceOnExport: Boolean = false,
        smartHdrOnExport: Boolean = false,
        bypassAllEffects: Boolean = false,
        colorCompareHold: Boolean = false,
        colorSplitWipeX: Float? = null,
        parentLookup: Map<String, Transform3DConfig> = emptyMap(),
        behindSubjectTexts: List<TextOverlayItem> = emptyList(),
        clipTimelineOffsetMs: Long = 0L,
        maxOverlayResolution: Int = 960,
        isExport: Boolean = false,
        visualizerPeaks: List<Float> = clip.waveformPeaks,
        camera3D: com.example.model.Camera3DConfig = com.example.model.Camera3DConfig(),
        incomingTransitionPartnerBitmap: android.graphics.Bitmap? = null,
        outgoingTransitionPartnerBitmap: android.graphics.Bitmap? = null,
        incomingTransitionPartnerFrames: List<android.graphics.Bitmap> = emptyList(),
        outgoingTransitionPartnerFrames: List<android.graphics.Bitmap> = emptyList(),
        projectLoudnessGain: Float = 1.0f
    ): Effects {
        val videoEffects = mutableListOf<Effect>()
        val audioProcessors = mutableListOf<AudioProcessor>()

        // 0. Video Stabilization (Media3 MatrixTransformation - applied before quality enhance & filters)
        if (!bypassAllEffects && !clip.isImage && clip.stabilization.enabled) {
            videoEffects.add(
                VideoStabilizationEffect(
                    config = clip.stabilization,
                    trimStartMs = clip.trimStartMs
                )
            )
        }

        // 0.5. Photo & Video Quality Enhancement + Smart HDR Export boost
        val baseEnhance = QualityEnhanceMath.mergeForExport(
            clipConfig = clip.qualityEnhance,
            autoEnhanceOnExport = autoEnhanceOnExport
        )
        val effectiveEnhance = if (smartHdrOnExport) {
            baseEnhance.copy(
                enabled = true,
                hdrRange = maxOf(baseEnhance.hdrRange, 0.72f),
                vibrancy = maxOf(baseEnhance.vibrancy, 0.42f),
                clarity = maxOf(baseEnhance.clarity, 0.45f)
            )
        } else baseEnhance
        if (!bypassAllEffects && effectiveEnhance.isActive) {
            videoEffects.add(QualityEnhanceGlEffect(effectiveEnhance))
        }

        // 0.75. Pro Color Grading & LUT Studio (18 Basic Adjust + 8-ch HSL + RGB Curves + 3-Way Wheels + LUT)
        if (!bypassAllEffects && clip.colorGrading.isActive) {
            videoEffects.add(
                ColorGradingGlEffect(
                    config = clip.colorGrading,
                    compareBypass = colorCompareHold,
                    splitCompareX = colorSplitWipeX,
                    clipSpeed = if (clip.isImage) 1.0f else clip.effectivePlaybackSpeed
                )
            )
        }

        // 1. Color Filter Preset
        if (!bypassAllEffects) {
            buildFilterEffects(clip.filterPreset, clip.filterIntensity, videoEffects)
        }

        // 2. Visual Effect Preset
        if (!bypassAllEffects) {
            buildVisualEffect(clip.effectPreset, videoEffects)
        }

        // 3. Chroma Key GLSL Shader
        if (!bypassAllEffects && clip.chromaKey.enabled) {
            videoEffects.add(ChromaKeyGlEffect(clip.chromaKey))
        }

        // 3.5. Keyframe Animation (Scale, Position X/Y, Opacity + Easing / Custom Bezier Graphs)
        if (clip.transformKeyframes.isNotEmpty()) {
            val activeCustomGraph = clip.proUltraEffects.customGraph
                .takeIf { it != com.example.model.CustomBezierGraph() }
            videoEffects.add(
                TransformKeyframeGlEffect(
                    keyframes = clip.transformKeyframes,
                    clipSpeed = if (clip.isImage) 1.0f else clip.effectivePlaybackSpeed,
                    easing = clip.keyframeEasing,
                    customGraph = activeCustomGraph
                )
            )
        }

        // 3.55. Dedicated Premiere/AE Automatic AI BG Removal, Pro Chroma, Luma Key & Z-Depth Behind-Subject Text
        val isPreviewSession = !isExport
        if (!bypassAllEffects && clip.bgRemoval.isActive) {
            videoEffects.add(
                AutoBgRemovalGlEffect(
                    clipId = clip.id,
                    config = clip.bgRemoval,
                    behindSubjectTexts = if (clip.bgRemoval.placeTextBehindSubject) behindSubjectTexts else emptyList(),
                    clipTimelineOffsetMs = clipTimelineOffsetMs,
                    maxTextResolution = maxOverlayResolution,
                    parentLookup = parentLookup,
                    allowLiveOverrides = isPreviewSession
                )
            )
        }

        // 3.6. CapCut Pro Unified Pass: Clip Animation, Style, Retouch, Motion Blur, Camera Tracking & Relight
        if (!bypassAllEffects && CapCutProGlEffect.isRequiredForClip(clip)) {
            videoEffects.add(
                CapCutProGlEffect(
                    animation = clip.clipAnimation,
                    clipDurationMs = clip.editedDurationMs,
                    style = clip.styleConfig,
                    bgRemoval = BgRemovalConfig(),
                    retouch = clip.retouch,
                    motionBlur = clip.motionBlur,
                    tracking = clip.cameraTracking,
                    relight = clip.relight
                )
            )
        }

        // 3.65. Alight Motion-Style 3D Perspective Transform + Parent/Null Layer Linking + Shared 3D Camera + DoF
        if (!bypassAllEffects && (clip.transform3D.isActive || camera3D.enabled)) {
            videoEffects.add(
                Transform3DGlEffect(
                    layerId = clip.id,
                    config = clip.transform3D,
                    clipSpeed = if (clip.isImage) 1.0f else clip.effectivePlaybackSpeed,
                    parentLookup = parentLookup,
                    allowLiveOverrides = isPreviewSession,
                    camera3D = camera3D
                )
            )
        }

        // 3.68. Optical Flow Temporal Slow-Motion Interpolation & Auto Reframe / Tracked Blur Censor
        if (!bypassAllEffects && !clip.isImage && clip.opticalFlow.isActive) {
            videoEffects.add(
                OpticalFlowGlEffect(
                    config = clip.opticalFlow,
                    playbackSpeed = clip.effectivePlaybackSpeed
                )
            )
        }
        if (!bypassAllEffects && (clip.autoReframe.isActive ||
                (clip.objectTrack.isActive && clip.objectTrack.attachmentType == com.example.model.TrackedAttachmentType.MOSAIC_BLUR))
        ) {
            videoEffects.add(
                AutoReframeAndTrackGlEffect(
                    reframe = clip.autoReframe,
                    objectTrack = clip.objectTrack,
                    clipSpeed = if (clip.isImage) 1.0f else clip.effectivePlaybackSpeed
                )
            )
        }

        // 3.70. Pro Ultra GPU Pass: 3D Particles, Liquid/Shatter Warp, Freehand Pen Mask, Face Beauty Pro, Collage Grid & Beat-Driven Audio Visualizer
        if (!bypassAllEffects && clip.proUltraEffects.hasVisualGpuEffect) {
            videoEffects.add(
                ProUltraGlEffect(
                    config = clip.proUltraEffects,
                    audioEnergyPeaks = visualizerPeaks,
                    clipDurationMs = clip.editedDurationMs
                )
            )
        }

        // 3.72. GPU Video AI Object Eraser / Moving-Region Temporal Inpainting
        if (!bypassAllEffects && clip.videoInpaint.isActive) {
            videoEffects.add(
                VideoInpaintGlEffect(
                    inpaint = clip.videoInpaint,
                    objectTrack = clip.objectTrack,
                    clipSpeed = if (clip.isImage) 1.0f else clip.effectivePlaybackSpeed
                )
            )
        }

        // 3.75. CapCut-Style Mask, Crop, Rotate, Flip, Opacity & Canvas Background (Single GPU Pass)
        if (ClipMaskAndCropMath.isEffectRequired(
                mask = clip.mask,
                crop = clip.cropTransform,
                opacity = clip.opacity,
                canvasBgMode = clip.canvasBgMode
            )
        ) {
            videoEffects.add(
                ClipMaskAndCropGlEffect(
                    mask = clip.mask,
                    crop = clip.cropTransform,
                    opacity = clip.opacity,
                    canvasBgMode = clip.canvasBgMode,
                    canvasBgColorHex = clip.canvasBgColorHex,
                    clipSpeed = if (clip.isImage) 1.0f else clip.effectivePlaybackSpeed
                )
            )
        }

        // 3.80. Main Clip Blend Mode tonal transfer
        if (!bypassAllEffects) {
            when (clip.blendMode) {
                com.example.model.OverlayBlendMode.NORMAL -> Unit
                com.example.model.OverlayBlendMode.SCREEN,
                com.example.model.OverlayBlendMode.LIGHTEN -> {
                    videoEffects.add(Brightness(0.12f))
                    videoEffects.add(Contrast(0.16f))
                }
                com.example.model.OverlayBlendMode.ADD -> {
                    videoEffects.add(Brightness(0.20f))
                    videoEffects.add(Contrast(0.24f))
                }
                com.example.model.OverlayBlendMode.MULTIPLY,
                com.example.model.OverlayBlendMode.DARKEN -> {
                    videoEffects.add(Brightness(-0.14f))
                    videoEffects.add(Contrast(0.22f))
                }
                com.example.model.OverlayBlendMode.COLOR_BURN -> {
                    videoEffects.add(Brightness(-0.20f))
                    videoEffects.add(Contrast(0.34f))
                }
                com.example.model.OverlayBlendMode.OVERLAY,
                com.example.model.OverlayBlendMode.SOFT_LIGHT,
                com.example.model.OverlayBlendMode.HARD_LIGHT -> {
                    videoEffects.add(Contrast(0.28f))
                    videoEffects.add(HslAdjustment.Builder().adjustSaturation(16f).build())
                }
            }
        }

        // 4. Boundary Transitions (Incoming head & Outgoing tail)
        val transitionWindow = TransitionTimingMath.computeClipTransitionWindow(
            clip = clip,
            incomingConfig = incomingTransition,
            outgoingConfig = outgoingTransition
        )
        if (!bypassAllEffects && transitionWindow.hasAnyTransition) {
            videoEffects.add(
                TransitionGlEffect(
                    window = transitionWindow,
                    incomingPartnerBitmap = incomingTransitionPartnerBitmap,
                    outgoingPartnerBitmap = outgoingTransitionPartnerBitmap,
                    incomingPartnerFrames = incomingTransitionPartnerFrames,
                    outgoingPartnerFrames = outgoingTransitionPartnerFrames
                )
            )
        }

        // 5. Audio Noise Reduction / Hum Removal / Voice Clarity (Real-time DSP before volume gain)
        if (!clip.isImage && !clip.isMuted && clip.audioCleanup.isActive) {
            audioProcessors.add(ClipNoiseReductionAudioProcessor(clip.audioCleanup))
        }

        // 5.5. Voice Effects & Audio Isolation DSP
        if (!clip.isImage && !clip.isMuted && clip.voiceFx.isActive) {
            audioProcessors.add(ClipVoiceFxAudioProcessor(clip.voiceFx))
        }

        // 5.75. 10-Band Peaking Parametric Equalizer (31Hz - 16kHz)
        val eqConfig = clip.proUltraEffects.audioEqTenBand
        if (!clip.isImage && !clip.isMuted && eqConfig.enabled && eqConfig.bandsDb.any { abs(it) > 0.25f }) {
            audioProcessors.add(TenBandEqualizerAudioProcessor(eqConfig))
        }

        // 6. Audio Volume / Keyframe Envelope / Transition Cross-Fade / Mute
        val effectiveKeyframes = AudioVolumeEnvelope.resolveEffectiveClipKeyframes(
            clip = clip,
            incomingTransition = incomingTransition,
            outgoingTransition = outgoingTransition
        )
        if (effectiveKeyframes.isNotEmpty() && !clip.isMuted) {
            val timeScale = if (clip.isImage) 1.0f else (1.0f / clip.effectivePlaybackSpeed.coerceIn(0.25f, 4.0f))
            audioProcessors.add(
                KeyframeVolumeAudioProcessor(
                    keyframes = effectiveKeyframes,
                    fallbackVolume = clip.volume,
                    isMuted = false,
                    timeScale = timeScale
                )
            )
            val lufsGain = projectLoudnessGain.coerceIn(0.25f, 2.2f)
            if (abs(lufsGain - 1.0f) > 0.02f) {
                val processor = ChannelMixingAudioProcessor().apply {
                    putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(1, 1).scaleBy(lufsGain))
                    putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(2, 2).scaleBy(lufsGain))
                }
                audioProcessors.add(processor)
            }
        } else {
            val gain = if (clip.isMuted) 0f else (clip.volume * projectLoudnessGain).coerceIn(0f, 2.4f)
            if (abs(gain - 1.0f) > 0.01f) {
                val processor = ChannelMixingAudioProcessor().apply {
                    putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(1, 1).scaleBy(gain))
                    putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(2, 2).scaleBy(gain))
                }
                audioProcessors.add(processor)
            }
        }

        return Effects(audioProcessors, videoEffects)
    }

    fun buildEffectsForOverlay(
        overlay: com.example.model.OverlayClipSegment,
        bypassAllEffects: Boolean = false,
        projectLoudnessGain: Float = 1.0f
    ): Effects {
        val audioProcessors = mutableListOf<AudioProcessor>()
        val videoEffects = mutableListOf<Effect>()

        if (!bypassAllEffects) {
            if (overlay.colorGrading.isActive) {
                videoEffects.add(
                    ColorGradingGlEffect(
                        config = overlay.colorGrading,
                        compareBypass = false,
                        splitCompareX = null,
                        clipSpeed = 1.0f
                    )
                )
            }

            buildFilterEffects(overlay.filterPreset, overlay.filterIntensity, videoEffects)

            if (overlay.planarPin.isActive) {
                videoEffects.add(PlanarPinGlEffect(overlay.planarPin))
            }

            if (overlay.chromaKey.enabled) {
                videoEffects.add(ChromaKeyGlEffect(overlay.chromaKey, transparentAlpha = true))
            }

            when (overlay.blendMode) {
                com.example.model.OverlayBlendMode.NORMAL -> Unit
                com.example.model.OverlayBlendMode.SCREEN,
                com.example.model.OverlayBlendMode.LIGHTEN -> {
                    videoEffects.add(Brightness(0.14f))
                    videoEffects.add(Contrast(0.18f))
                }
                com.example.model.OverlayBlendMode.ADD -> {
                    videoEffects.add(Brightness(0.22f))
                    videoEffects.add(Contrast(0.25f))
                }
                com.example.model.OverlayBlendMode.MULTIPLY,
                com.example.model.OverlayBlendMode.DARKEN -> {
                    videoEffects.add(Brightness(-0.14f))
                    videoEffects.add(Contrast(0.24f))
                }
                com.example.model.OverlayBlendMode.COLOR_BURN -> {
                    videoEffects.add(Brightness(-0.20f))
                    videoEffects.add(Contrast(0.36f))
                }
                com.example.model.OverlayBlendMode.OVERLAY,
                com.example.model.OverlayBlendMode.SOFT_LIGHT,
                com.example.model.OverlayBlendMode.HARD_LIGHT -> {
                    videoEffects.add(Contrast(0.30f))
                    videoEffects.add(HslAdjustment.Builder().adjustSaturation(18f).build())
                }
            }
        }

        if (!overlay.isMuted && !overlay.isImage) {
            val gain = (overlay.volume * projectLoudnessGain).coerceIn(0f, 2.0f)
            if (abs(gain - 1.0f) > 0.01f) {
                val processor = ChannelMixingAudioProcessor().apply {
                    putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(1, 1).scaleBy(gain))
                    putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(2, 2).scaleBy(gain))
                }
                audioProcessors.add(processor)
            }
        }
        return Effects(audioProcessors, videoEffects)
    }

    private fun buildFilterEffects(
        preset: ColorFilterPreset,
        intensity: Float,
        out: MutableList<Effect>
    ) {
        val t = intensity.coerceIn(0f, 1f)
        if (preset == ColorFilterPreset.ORIGINAL || t <= 0.01f) return

        when (preset) {
            ColorFilterPreset.ORIGINAL -> Unit
            ColorFilterPreset.CINEMATIC -> {
                out.add(Contrast(0.24f * t))
                out.add(HslAdjustment.Builder().adjustSaturation(-12f * t).build())
                out.add(TintRgbMatrix(1.06f, 1.01f, 0.92f, t))
            }
            ColorFilterPreset.TEAL_ORANGE -> {
                out.add(Contrast(0.22f * t))
                out.add(HslAdjustment.Builder().adjustSaturation(18f * t).build())
                out.add(TintRgbMatrix(1.12f, 0.99f, 0.90f, t))
            }
            ColorFilterPreset.NOIR -> {
                if (t > 0.65f) {
                    out.add(RgbFilter.createGrayscaleFilter())
                    out.add(Contrast(0.30f * t))
                } else {
                    out.add(HslAdjustment.Builder().adjustSaturation(-100f * t).build())
                    out.add(Contrast(0.25f * t))
                }
            }
            ColorFilterPreset.VINTAGE -> {
                out.add(Brightness(0.05f * t))
                out.add(Contrast(-0.08f * t))
                out.add(HslAdjustment.Builder().adjustSaturation(-22f * t).build())
                out.add(TintRgbMatrix(1.14f, 1.04f, 0.80f, t))
            }
            ColorFilterPreset.VIBRANT -> {
                out.add(HslAdjustment.Builder().adjustSaturation(45f * t).build())
                out.add(Contrast(0.14f * t))
            }
            ColorFilterPreset.WARM_SUNSET -> {
                out.add(HslAdjustment.Builder().adjustHue(-8f * t).adjustSaturation(22f * t).build())
                out.add(TintRgbMatrix(1.18f, 1.02f, 0.84f, t))
            }
            ColorFilterPreset.CYBER_NEON -> {
                out.add(HslAdjustment.Builder().adjustHue(18f * t).adjustSaturation(38f * t).build())
                out.add(TintRgbMatrix(0.95f, 0.94f, 1.18f, t))
            }
            ColorFilterPreset.COOL_SLATE -> {
                out.add(Contrast(0.15f * t))
                out.add(TintRgbMatrix(0.86f, 0.98f, 1.16f, t))
            }
        }
    }

    private fun buildVisualEffect(
        effect: VisualEffectPreset,
        out: MutableList<Effect>
    ) {
        when (effect) {
            VisualEffectPreset.NONE -> Unit
            VisualEffectPreset.VIGNETTE -> out.add(ShaderPresetGlEffect(ShaderMode.VIGNETTE))
            VisualEffectPreset.ZOOM_PULSE -> {
                val reusableMatrix = Matrix()
                out.add(MatrixTransformation { presentationTimeUs ->
                    val sec = presentationTimeUs / 1_000_000.0
                    val scale = 1.08f + (0.07f * sin(sec * Math.PI * 2.0)).toFloat()
                    reusableMatrix.reset()
                    reusableMatrix.postScale(scale, scale)
                    reusableMatrix
                })
            }
            VisualEffectPreset.CHROMATIC_GLITCH -> out.add(ShaderPresetGlEffect(ShaderMode.GLITCH))
            VisualEffectPreset.FILM_GRAIN -> out.add(ShaderPresetGlEffect(ShaderMode.GRAIN))
            VisualEffectPreset.MIRROR_FLIP -> {
                val mirrorMatrix = Matrix().apply { postScale(-1f, 1f) }
                out.add(MatrixTransformation { _ -> mirrorMatrix })
            }
            VisualEffectPreset.SOFT_GLOW -> {
                out.add(Brightness(0.10f))
                out.add(Contrast(0.18f))
                out.add(HslAdjustment.Builder().adjustLightness(8f).adjustSaturation(14f).build())
            }
            VisualEffectPreset.COLOR_INVERT -> out.add(RgbFilter.createInvertedFilter())
            VisualEffectPreset.SCANLINES -> out.add(ShaderPresetGlEffect(ShaderMode.SCANLINES))
            VisualEffectPreset.ROTATE_90 -> {
                out.add(ScaleAndRotateTransformation.Builder().setRotationDegrees(90f).build())
            }
        }
    }

    private class TintRgbMatrix(
        private val rMul: Float,
        private val gMul: Float,
        private val bMul: Float,
        private val intensity: Float
    ) : RgbMatrix {
        private val matrix = floatArrayOf(
            1f + (rMul - 1f) * intensity, 0f, 0f, 0f,
            0f, 1f + (gMul - 1f) * intensity, 0f, 0f,
            0f, 0f, 1f + (bMul - 1f) * intensity, 0f,
            0f, 0f, 0f, 1f
        )

        override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray = matrix
    }

    private enum class ShaderMode(val modeId: Int) {
        VIGNETTE(1),
        GLITCH(2),
        GRAIN(3),
        SCANLINES(4)
    }

    private class ChromaKeyGlEffect(
        private val config: ChromaKeyConfig,
        private val transparentAlpha: Boolean = false
    ) : GlEffect {
        override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
            return ChromaKeyShaderProgram(useHdr, config, transparentAlpha)
        }
    }

    private class ShaderPresetGlEffect(private val mode: ShaderMode) : GlEffect {
        override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
            return PresetEffectShaderProgram(useHdr, mode)
        }
    }

    private class ChromaKeyShaderProgram(
        useHdr: Boolean,
        private val config: ChromaKeyConfig,
        private val transparentAlpha: Boolean = false
    ) : BaseGlShaderProgram(useHdr, 1) {

        private val glProgram = GlProgram(VERTEX_SHADER, CHROMA_FRAGMENT_SHADER).apply {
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

        private val keyColorUniform = config.resolvedTargetRgb().let { (r, g, b) -> floatArrayOf(r, g, b) }
        private val backdropColorUniform = config.backdropColorHex.toInt().let { argb ->
            floatArrayOf(Color.red(argb) / 255f, Color.green(argb) / 255f, Color.blue(argb) / 255f)
        }
        private val sensitivityUniform = config.sensitivity.coerceIn(0.05f, 0.85f)
        private val smoothnessUniform = config.smoothness.coerceIn(0.02f, 0.45f)
        private val spillUniform = config.spillSuppression.coerceIn(0.0f, 1.0f)

        override fun configure(inputWidth: Int, inputHeight: Int): Size =
            Size(inputWidth, inputHeight)

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatsUniform("uKeyColor", keyColorUniform)
            glProgram.setFloatsUniform("uBackdropColor", backdropColorUniform)
            glProgram.setFloatUniform("uSensitivity", sensitivityUniform)
            glProgram.setFloatUniform("uSmoothness", smoothnessUniform)
            glProgram.setFloatUniform("uSpillSuppression", spillUniform)
            glProgram.setIntUniform("uTransparentAlpha", if (transparentAlpha) 1 else 0)
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }

        override fun release() {
            runCatching { super.release() }
            glProgram.deleteSafely()
        }
    }

    private class PresetEffectShaderProgram(
        useHdr: Boolean,
        private val mode: ShaderMode
    ) : BaseGlShaderProgram(useHdr, 1) {

        private val glProgram = GlProgram(VERTEX_SHADER, PRESET_EFFECT_FRAGMENT_SHADER).apply {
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

        override fun configure(inputWidth: Int, inputHeight: Int): Size =
            Size(inputWidth, inputHeight)

        override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setIntUniform("uMode", mode.modeId)
            glProgram.setFloatUniform("uTimeSec", (presentationTimeUs / 1_000_000.0).toFloat())
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }

        override fun release() {
            runCatching { super.release() }
            glProgram.deleteSafely()
        }
    }

    private const val VERTEX_SHADER = """
        attribute vec4 aFramePosition;
        attribute vec4 aTexSamplingCoord;
        varying vec2 vTexSamplingCoord;
        void main() {
          gl_Position = aFramePosition;
          vTexSamplingCoord = aTexSamplingCoord.xy;
        }
    """

    private const val CHROMA_FRAGMENT_SHADER = """
        precision mediump float;
        uniform sampler2D uTexSampler;
        uniform vec3 uKeyColor;
        uniform vec3 uBackdropColor;
        uniform float uSensitivity;
        uniform float uSmoothness;
        uniform float uSpillSuppression;
        uniform int uTransparentAlpha;
        varying vec2 vTexSamplingCoord;

        vec2 rgbToCbCr(vec3 c) {
          float cb = -0.1146 * c.r - 0.3854 * c.g + 0.5000 * c.b;
          float cr =  0.5000 * c.r - 0.4542 * c.g - 0.0458 * c.b;
          return vec2(cb, cr);
        }

        void main() {
          vec4 src = texture2D(uTexSampler, vTexSamplingCoord);
          vec2 srcCbCr = rgbToCbCr(src.rgb);
          vec2 keyCbCr = rgbToCbCr(uKeyColor);
          float chromaDist = distance(srcCbCr, keyCbCr);
          float srcY = dot(src.rgb, vec3(0.2126, 0.7152, 0.0722));
          float keyY = dot(uKeyColor, vec3(0.2126, 0.7152, 0.0722));
          float dist = chromaDist + abs(srcY - keyY) * 0.18;

          float edge0 = uSensitivity * 0.65;
          float edge1 = edge0 + uSmoothness * 0.65;
          float alpha = smoothstep(edge0, edge1, dist);

          // Despill: neutralize key-color bounce around foreground edges while preserving luma
          float spillWeight = (1.0 - smoothstep(edge0, edge1 + 0.24, dist)) * uSpillSuppression;
          vec3 fg = mix(src.rgb, vec3(srcY), clamp(spillWeight, 0.0, 0.85));

          if (uTransparentAlpha == 1) {
            gl_FragColor = vec4(fg * alpha, src.a * alpha);
          } else {
            vec3 mixed = mix(uBackdropColor, fg, alpha);
            gl_FragColor = vec4(mixed, src.a);
          }
        }
    """

    private const val PRESET_EFFECT_FRAGMENT_SHADER = """
        precision mediump float;
        uniform sampler2D uTexSampler;
        uniform int uMode;
        uniform float uTimeSec;
        varying vec2 vTexSamplingCoord;

        float rand(vec2 co) {
          return fract(sin(dot(co.xy, vec2(12.9898, 78.233))) * 43758.5453);
        }

        void main() {
          vec2 uv = vTexSamplingCoord;
          vec4 src = texture2D(uTexSampler, uv);

          if (uMode == 1) {
            // Cinema Vignette
            float d = distance(uv, vec2(0.5, 0.5));
            float vig = smoothstep(0.85, 0.28, d);
            gl_FragColor = vec4(src.rgb * mix(0.28, 1.0, vig), src.a);
          } else if (uMode == 2) {
            // Chromatic Glitch
            float shift = 0.014 * sin(uTimeSec * 12.0 + uv.y * 18.0);
            float r = texture2D(uTexSampler, vec2(clamp(uv.x + shift, 0.0, 1.0), uv.y)).r;
            float g = src.g;
            float b = texture2D(uTexSampler, vec2(clamp(uv.x - shift, 0.0, 1.0), uv.y)).b;
            gl_FragColor = vec4(r, g, b, src.a);
          } else if (uMode == 3) {
            // 35mm Film Grain
            float noise = (rand(uv + fract(uTimeSec)) - 0.5) * 0.16;
            gl_FragColor = vec4(clamp(src.rgb + noise, 0.0, 1.0), src.a);
          } else if (uMode == 4) {
            // CRT Scanlines
            float scan = 0.84 + 0.16 * sin(uv.y * 520.0);
            gl_FragColor = vec4(src.rgb * scan, src.a);
          } else {
            gl_FragColor = src;
          }
        }
    """
}
