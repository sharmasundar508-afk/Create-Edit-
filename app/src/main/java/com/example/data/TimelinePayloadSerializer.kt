package com.example.data

import com.example.media.AudioVolumeEnvelope
import com.example.media.StabilizationTrajectoryMath
import com.example.media.TransformKeyframeEngine
import com.example.model.AdditionalAudioTrack
import com.example.model.AdjustmentLayerClip
import com.example.model.AeKineticAnimator
import com.example.model.AeTextPreset
import com.example.model.AnimatedStickerMotion
import com.example.model.AspectRatioOption
import com.example.model.AudioEqTenBandConfig
import com.example.model.AudioIsolationMode
import com.example.model.AudioVisualizerConfig
import com.example.model.AudioVisualizerStyle
import com.example.model.AutoReframeConfig
import com.example.model.BeatReactiveMode
import com.example.model.BeatReactiveVfxConfig
import com.example.model.BgRemovalConfig
import com.example.model.BgRemovalMode
import com.example.model.BrandWatermarkConfig
import com.example.model.BuiltIn3DProp
import com.example.model.Camera3DConfig
import com.example.model.Camera3DKeyframe
import com.example.model.CameraOrbitPath
import com.example.model.CanvasBackgroundMode
import com.example.model.ChromaKeyColor
import com.example.model.ChromaKeyConfig
import com.example.model.ClipAudioCleanupConfig
import com.example.model.ClipCropTransformConfig
import com.example.model.ClipMaskConfig
import com.example.model.ClipSegment
import com.example.model.ClipVoiceFxConfig
import com.example.model.ColorFilterPreset
import com.example.model.ColorGradeKeyframe
import com.example.model.ColorGradingConfig
import com.example.model.ColorLutPreset
import com.example.model.ColorWheelOffset
import com.example.model.CompoundClipGroup
import com.example.model.CropAspectPreset
import com.example.model.CubicBezierEasing
import com.example.model.CustomCubeLutProfile
import com.example.model.CustomFontEntry
import com.example.model.EffectKeyframe
import com.example.model.MaskKeyframe
import com.example.model.MaskShape
import com.example.model.HslChannelAdjust
import com.example.model.HslColorChannel
import com.example.model.Material3DStyle
import com.example.model.NullObjectLayer
import com.example.model.Obj3DLayerItem
import com.example.model.ObjectTrackConfig
import com.example.model.ObjectTrackKeyframe
import com.example.model.OpticalFlowConfig
import com.example.model.TrackedAttachmentType
import com.example.model.OverlayBlendMode
import com.example.model.OverlayClipSegment
import com.example.model.QualityEnhanceConfig
import com.example.model.QualityEnhancePreset
import com.example.model.StabilizationConfig
import com.example.model.StabilizationPreset
import com.example.model.StickerAnimPreset
import com.example.model.StickerKeyframe
import com.example.model.StickerOverlayItem
import com.example.model.StickerPreset
import com.example.model.StudioProject
import com.example.model.TextAlignOption
import com.example.model.TextAnimationPreset
import com.example.model.TextCaseOption
import com.example.model.TextDepthLayer
import com.example.model.TextLoopAnimation
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import com.example.model.ToneCurveValues
import com.example.model.Transform3DConfig
import com.example.model.Transform3DKeyframe
import com.example.model.TransitionConfig
import com.example.model.TransitionEasing
import com.example.model.TransitionPreset
import com.example.model.VectorShapeKind
import com.example.model.VectorTrimShapeItem
import com.example.model.VideoEffectClip
import com.example.model.VideoEffectType
import com.example.model.VisualEffectPreset
import com.example.model.VoiceEffectPreset
import com.example.model.CollageLayoutConfig
import com.example.model.CollageLayoutMode
import com.example.model.CustomBezierGraph
import com.example.model.FaceBeautyProConfig
import com.example.model.NormalizedPoint
import com.example.model.ParticleAndNodeVfxConfig
import com.example.model.ParticleVfxType
import com.example.model.ProUltraClipEffects
import com.example.model.WarpVfxType
import com.example.model.WatermarkCorner
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class DecodedTimelinePayload(
    val audioTrackUriString: String? = null,
    val audioLooping: Boolean = true,
    val bgmVolumeKeyframes: List<com.example.model.VolumeKeyframe> = emptyList(),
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
    val vectorShapes: List<VectorTrimShapeItem> = emptyList(),
    val camera3D: Camera3DConfig = Camera3DConfig(),
    val models3D: List<Obj3DLayerItem> = emptyList(),
    val loudnessStandard: com.example.media.LoudnessTargetStandard = com.example.media.LoudnessTargetStandard.OFF,
    val loudnessGainFactor: Float = 1.0f
)

/**
 * Local JSON serializer for full studio timeline state (Color Grading, Custom .cube LUTs,
 * Quality Enhancer, Extended Typography, Stacked Video FX, Animated Stickers, Adjustment Layers,
 * Compound Clips, Multi-Track Audio, Custom Fonts, Optical Flow, Auto Reframe & Object Tracking).
 */
object TimelinePayloadSerializer {

    private const val MAX_PAYLOAD_CHARS = 390_000

    fun encode(project: StudioProject): String = runCatching {
        fun buildJson(includeStabilizationSamples: Boolean): JSONObject = JSONObject().apply {
            if (!project.audioTrackUriString.isNullOrBlank()) {
                put("audioTrackUriString", project.audioTrackUriString)
            }
            put("audioLooping", project.audioLooping)
            put("bgmVolumeKeyframes", AudioVolumeEnvelope.serialize(project.bgmVolumeKeyframes))
            put("clips", encodeClips(project.clips, includeStabilizationSamples = includeStabilizationSamples))
            put("overlayClips", encodeOverlays(project.overlayClips))
            put("textOverlays", encodeTextOverlays(project.textOverlays))
            put("effectClips", encodeEffectClips(project.effectClips))
            put("stickerOverlays", encodeStickerOverlays(project.stickerOverlays))
            if (project.nullObjects.isNotEmpty()) {
                put("nullObjects", encodeNullObjects(project.nullObjects))
            }
            if (project.adjustmentLayers.isNotEmpty()) {
                put("adjustmentLayers", encodeAdjustmentLayers(project.adjustmentLayers))
            }
            if (project.compoundGroups.isNotEmpty()) {
                put("compoundGroups", encodeCompoundGroups(project.compoundGroups))
            }
            if (project.extraAudioTracks.isNotEmpty()) {
                put("extraAudioTracks", encodeExtraAudioTracks(project.extraAudioTracks))
            }
            if (project.customFonts.isNotEmpty()) {
                put("customFonts", encodeCustomFonts(project.customFonts))
            }
            if (project.coverFrameTimeMs > 0L) {
                put("coverFrameTimeMs", project.coverFrameTimeMs)
            }
            if (project.coverTitleText.isNotBlank()) {
                put("coverTitleText", project.coverTitleText)
            }
            val wm = project.brandWatermark
            if (wm.enabled || wm.handleText.isNotBlank() || !wm.logoUriString.isNullOrBlank() || wm.corner != WatermarkCorner.BOTTOM_RIGHT) {
                put("brandWatermark", encodeBrandWatermark(wm))
            }
            if (project.vectorShapes.isNotEmpty()) {
                put("vectorShapes", encodeVectorShapes(project.vectorShapes))
            }
            if (project.camera3D.enabled) {
                put("camera3D", encodeCamera3D(project.camera3D))
            }
            if (project.models3D.isNotEmpty()) {
                put("models3D", encodeModels3D(project.models3D))
            }
            if (project.loudnessStandard != com.example.media.LoudnessTargetStandard.OFF) {
                put("lufsStd", project.loudnessStandard.name)
                put("lufsGain", project.loudnessGainFactor.toDouble())
            }
        }
        val raw = buildJson(includeStabilizationSamples = true).toString()
        if (raw.length <= MAX_PAYLOAD_CHARS) return@runCatching raw
        buildJson(includeStabilizationSamples = false).toString().take(MAX_PAYLOAD_CHARS)
    }.getOrDefault("")

    fun decode(projectId: String, payloadJson: String): DecodedTimelinePayload? {
        if (payloadJson.isBlank()) return null
        return runCatching {
            val root = JSONObject(payloadJson)
            val audioUri = root.optString("audioTrackUriString", "").takeIf { it.isNotBlank() }
            val audioLoop = root.optBoolean("audioLooping", true)
            val bgmKf = AudioVolumeEnvelope.deserialize(root.optString("bgmVolumeKeyframes", ""))
            val clips = decodeClips(projectId, root.optJSONArray("clips"))
            val overlays = decodeOverlays(projectId, root.optJSONArray("overlayClips"))
            val texts = decodeTextOverlays(projectId, root.optJSONArray("textOverlays"))
            val effects = decodeEffectClips(root.optJSONArray("effectClips"))
            val stickers = decodeStickerOverlays(root.optJSONArray("stickerOverlays"))
            val nulls = decodeNullObjects(root.optJSONArray("nullObjects"))
            val adjLayers = decodeAdjustmentLayers(root.optJSONArray("adjustmentLayers"))
            val compounds = decodeCompoundGroups(root.optJSONArray("compoundGroups"))
            val extraAudios = decodeExtraAudioTracks(root.optJSONArray("extraAudioTracks"))
            val customFonts = decodeCustomFonts(root.optJSONArray("customFonts"))
            val coverTimeMs = root.optLong("coverFrameTimeMs", 0L).coerceAtLeast(0L)
            val coverTitle = root.optString("coverTitleText", "")
            val brandWatermark = decodeBrandWatermark(root.optJSONObject("brandWatermark"))
            val vectorShapes = decodeVectorShapes(root.optJSONArray("vectorShapes"))
            val camera3D = decodeCamera3D(root.optJSONObject("camera3D"))
            val models3D = decodeModels3D(root.optJSONArray("models3D"))
            val lufsStd = com.example.media.LoudnessTargetStandard.entries
                .find { it.name == root.optString("lufsStd") }
                ?: com.example.media.LoudnessTargetStandard.OFF
            val lufsGain = root.optDouble("lufsGain", 1.0).toFloat().coerceIn(0.25f, 2.5f)
            DecodedTimelinePayload(
                audioTrackUriString = audioUri,
                audioLooping = audioLoop,
                bgmVolumeKeyframes = bgmKf,
                clips = clips,
                overlayClips = overlays,
                textOverlays = texts,
                effectClips = effects,
                stickerOverlays = stickers,
                nullObjects = nulls,
                adjustmentLayers = adjLayers,
                compoundGroups = compounds,
                extraAudioTracks = extraAudios,
                customFonts = customFonts,
                coverFrameTimeMs = coverTimeMs,
                coverTitleText = coverTitle,
                brandWatermark = brandWatermark,
                vectorShapes = vectorShapes,
                camera3D = camera3D,
                models3D = models3D,
                loudnessStandard = lufsStd,
                loudnessGainFactor = lufsGain
            )
        }.getOrNull()
    }

    private fun encodeClips(
        clips: List<ClipSegment>,
        includeStabilizationSamples: Boolean
    ): JSONArray = JSONArray().apply {
        clips.forEachIndexed { idx, clip ->
            put(JSONObject().apply {
                put("id", clip.id)
                put("orderIndex", idx)
                put("uriString", clip.uriString)
                put("displayName", clip.displayName)
                put("isImage", clip.isImage)
                put("sourceDurationMs", clip.sourceDurationMs)
                put("trimStartMs", clip.trimStartMs)
                put("trimEndMs", clip.trimEndMs)
                put("speed", clip.speed.toDouble())
                put("volume", clip.volume.toDouble())
                put("isMuted", clip.isMuted)
                put("fadeInEnabled", clip.fadeInEnabled)
                put("fadeOutEnabled", clip.fadeOutEnabled)
                put("filterPresetId", clip.filterPreset.id)
                put("filterIntensity", clip.filterIntensity.toDouble())
                put("effectPresetId", clip.effectPreset.id)

                put("qeEnabled", clip.qualityEnhance.enabled)
                put("qePresetId", clip.qualityEnhance.preset.id)
                put("qeSharpness", clip.qualityEnhance.sharpness.toDouble())
                put("qeClarity", clip.qualityEnhance.clarity.toDouble())
                put("qeHdr", clip.qualityEnhance.hdrRange.toDouble())
                put("qeVibrancy", clip.qualityEnhance.vibrancy.toDouble())
                put("qeDenoise", clip.qualityEnhance.denoise.toDouble())

                if (clip.colorGrading.isActive) {
                    put("colorGrading", encodeColorGrading(clip.colorGrading))
                }

                put("chromaEnabled", clip.chromaKey.enabled)
                put("chromaKeyColorId", clip.chromaKey.keyColor.id)
                put("chromaCustomColorHex", clip.chromaKey.customKeyColorHex)
                put("chromaSensitivity", clip.chromaKey.sensitivity.toDouble())
                put("chromaSmoothness", clip.chromaKey.smoothness.toDouble())
                put("chromaSpill", clip.chromaKey.spillSuppression.toDouble())
                put("chromaBackdropHex", clip.chromaKey.backdropColorHex)

                put("stabEnabled", clip.stabilization.enabled)
                put("stabPresetId", clip.stabilization.preset.id)
                put("stabStrength", clip.stabilization.strength.toDouble())
                put("stabMaxCrop", clip.stabilization.maxCropFraction.toDouble())
                put("stabLockHorizon", clip.stabilization.lockHorizon)
                put("stabReductionPct", clip.stabilization.shakeReductionPercent)
                if (includeStabilizationSamples && clip.stabilization.samples.isNotEmpty()) {
                    put("stabSamples", StabilizationTrajectoryMath.serializeSamples(clip.stabilization.samples))
                }

                put("trPresetId", clip.transitionOut.preset.id)
                put("trDurationMs", clip.transitionOut.durationMs)
                put("trEasingId", clip.transitionOut.easing.id)
                put("trIntensity", clip.transitionOut.intensity.toDouble())
                put("trSoftness", clip.transitionOut.edgeSoftness.toDouble())

                put("volKf", AudioVolumeEnvelope.serialize(clip.volumeKeyframes))
                put("tfKf", TransformKeyframeEngine.serialize(clip.transformKeyframes))

                if (clip.mask.isActive) {
                    put("mask", JSONObject().apply {
                        put("sh", clip.mask.shape.id)
                        put("cx", clip.mask.centerX.toDouble())
                        put("cy", clip.mask.centerY.toDouble())
                        put("w", clip.mask.width.toDouble())
                        put("h", clip.mask.height.toDouble())
                        put("rot", clip.mask.rotationDegrees.toDouble())
                        put("fe", clip.mask.feather.toDouble())
                        put("cr", clip.mask.cornerRadius.toDouble())
                        put("inv", clip.mask.inverted)
                        if (clip.mask.keyframes.isNotEmpty()) {
                            put("kfs", JSONArray().apply {
                                clip.mask.keyframes.forEach { mk ->
                                    put(JSONObject().apply {
                                        put("id", mk.id)
                                        put("t", mk.timeMs)
                                        put("cx", mk.centerX.toDouble())
                                        put("cy", mk.centerY.toDouble())
                                        put("w", mk.width.toDouble())
                                        put("h", mk.height.toDouble())
                                        put("rot", mk.rotationDegrees.toDouble())
                                        put("fe", mk.feather.toDouble())
                                    })
                                }
                            })
                        }
                    })
                }
                if (clip.cropTransform.isActive) {
                    put("crop", JSONObject().apply {
                        put("p", clip.cropTransform.preset.id)
                        put("l", clip.cropTransform.cropLeft.toDouble())
                        put("r", clip.cropTransform.cropRight.toDouble())
                        put("t", clip.cropTransform.cropTop.toDouble())
                        put("b", clip.cropTransform.cropBottom.toDouble())
                        put("r90", clip.cropTransform.rotation90Steps)
                        put("st", clip.cropTransform.straightenDegrees.toDouble())
                        put("fh", clip.cropTransform.flipHorizontal)
                        put("fv", clip.cropTransform.flipVertical)
                        put("z", clip.cropTransform.zoom.toDouble())
                    })
                }
                if (clip.audioCleanup.isActive) {
                    put("noise", JSONObject().apply {
                        put("en", clip.audioCleanup.reduceNoiseEnabled)
                        put("str", clip.audioCleanup.noiseReductionStrength.toDouble())
                        put("hum", clip.audioCleanup.deHumEnabled)
                        put("vc", clip.audioCleanup.voiceClarityBoost.toDouble())
                        put("vi", clip.audioCleanup.vocalIsolationEnabled)
                    })
                }
                put("opacity", clip.opacity.toDouble())
                if (clip.blendMode != OverlayBlendMode.NORMAL) {
                    put("blendModeId", clip.blendMode.id)
                }
                if (clip.voiceFx.isActive) {
                    put("voiceFx", encodeVoiceFx(clip.voiceFx))
                }
                put("canvasBgMode", clip.canvasBgMode.id)
                put("canvasBgColorHex", clip.canvasBgColorHex)
                if (clip.bgRemoval.isActive) {
                    put("bgRemoval", encodeBgRemoval(clip.bgRemoval))
                }
                if (clip.transform3D.isActive || clip.transform3D.parentLayerId != null) {
                    put("transform3D", encodeTransform3D(clip.transform3D))
                }
                if (clip.isReversed) {
                    put("isRev", true)
                    if (!clip.reversedUriString.isNullOrBlank()) put("revUri", clip.reversedUriString)
                }
                if (clip.opticalFlow.isActive) {
                    put("optFlow", JSONObject().apply {
                        put("en", clip.opticalFlow.enabled)
                        put("sm", clip.opticalFlow.smoothness.toDouble())
                        put("fps", clip.opticalFlow.targetFps)
                    })
                }
                if (clip.autoReframe.enabled) {
                    put("reframe", encodeAutoReframe(clip.autoReframe))
                }
                if (clip.objectTrack.enabled) {
                    put("objTrack", encodeObjectTrack(clip.objectTrack))
                }
                val pu = clip.proUltraEffects
                if (pu.hasVisualGpuEffect || pu.audioEqTenBand.isActive || pu.customGraph != CustomBezierGraph()) {
                    put("proUltra", encodeProUltraEffects(pu))
                }
                if (clip.videoInpaint.isActive) {
                    val vi = clip.videoInpaint
                    put("inpaint", JSONObject().apply {
                        put("en", vi.enabled)
                        put("cx", vi.centerX.toDouble())
                        put("cy", vi.centerY.toDouble())
                        put("rx", vi.radiusX.toDouble())
                        put("ry", vi.radiusY.toDouble())
                        put("fe", vi.feather.toDouble())
                        put("tg", vi.textureGrain.toDouble())
                        put("ft", vi.followObjectTrack)
                        if (vi.keyframes.isNotEmpty()) {
                            put("kfs", JSONArray().apply {
                                vi.keyframes.forEach { kf ->
                                    put(JSONObject().apply {
                                        put("t", kf.timeMs)
                                        put("x", kf.x.toDouble())
                                        put("y", kf.y.toDouble())
                                        put("s", kf.scale.toDouble())
                                    })
                                }
                            })
                        }
                    })
                }
            })
        }
    }

    private fun encodeColorGrading(g: ColorGradingConfig): JSONObject = JSONObject().apply {
        put("br", g.brightness.toDouble())
        put("co", g.contrast.toDouble())
        put("ex", g.exposure.toDouble())
        put("bl", g.brilliance.toDouble())
        put("hi", g.highlights.toDouble())
        put("sh", g.shadows.toDouble())
        put("wh", g.whites.toDouble())
        put("bk", g.blacks.toDouble())
        put("sa", g.saturation.toDouble())
        put("vb", g.vibrance.toDouble())
        put("tp", g.temperature.toDouble())
        put("tn", g.tint.toDouble())
        put("hu", g.hue.toDouble())
        put("sp", g.sharpen.toDouble())
        put("cl", g.clarity.toDouble())
        put("vg", g.vignette.toDouble())
        put("gr", g.filmGrain.toDouble())
        put("fd", g.fade.toDouble())
        if (g.skinSmooth > 0.001f) put("skS", g.skinSmooth.toDouble())
        if (g.skinBrighten > 0.001f) put("skB", g.skinBrighten.toDouble())
        if (g.faceRelight > 0.001f) put("fRl", g.faceRelight.toDouble())
        if (g.teethWhiten > 0.001f) put("tWh", g.teethWhiten.toDouble())
        if (g.hslChannels.isNotEmpty()) {
            put("hsl", JSONObject().apply {
                g.hslChannels.forEach { (ch, adj) ->
                    if (!adj.isNeutral) {
                        put(ch.id, JSONArray().apply {
                            put(adj.hueShift.toDouble())
                            put(adj.saturation.toDouble())
                            put(adj.luminance.toDouble())
                        })
                    }
                }
            })
        }
        fun encodeCurveArray(c: ToneCurveValues): JSONArray = JSONArray().apply {
            put(c.y0.toDouble()); put(c.y1.toDouble()); put(c.y2.toDouble()); put(c.y3.toDouble()); put(c.y4.toDouble())
        }
        fun putCurve(key: String, c: ToneCurveValues) {
            if (!c.isIdentity) put(key, encodeCurveArray(c))
        }
        putCurve("cm", g.masterCurve)
        putCurve("cr", g.redCurve)
        putCurve("cg", g.greenCurve)
        putCurve("cb", g.blueCurve)

        fun putWheel(key: String, w: ColorWheelOffset) {
            if (!w.isNeutral) {
                put(key, JSONArray().apply {
                    put(w.r.toDouble()); put(w.g.toDouble()); put(w.b.toDouble()); put(w.luma.toDouble())
                })
            }
        }
        putWheel("wl", g.liftWheel)
        putWheel("wg", g.gammaWheel)
        putWheel("wn", g.gainWheel)

        put("lut", g.lutPreset.id)
        put("lutI", g.lutIntensity.toDouble())
        g.customCubeLut?.let { cube ->
            put("cube", JSONObject().apply {
                put("t", cube.title)
                put("rc", encodeCurveArray(cube.redCurve))
                put("gc", encodeCurveArray(cube.greenCurve))
                put("bc", encodeCurveArray(cube.blueCurve))
                put("mr", cube.matrixScaleR.toDouble())
                put("mg", cube.matrixScaleG.toDouble())
                put("mb", cube.matrixScaleB.toDouble())
                put("sb", cube.saturationBoost.toDouble())
                if (!cube.cubeFilePath.isNullOrBlank()) put("fp", cube.cubeFilePath)
                if (cube.lut3dSize > 0) put("sz", cube.lut3dSize)
            })
        }
        if (g.keyframes.isNotEmpty()) {
            put("kfs", JSONArray().apply {
                g.keyframes.forEach { k ->
                    put(JSONObject().apply {
                        put("id", k.id)
                        put("t", k.timeMs)
                        put("br", k.brightness.toDouble())
                        put("co", k.contrast.toDouble())
                        put("ex", k.exposure.toDouble())
                        put("hi", k.highlights.toDouble())
                        put("sh", k.shadows.toDouble())
                        put("sa", k.saturation.toDouble())
                        put("vb", k.vibrance.toDouble())
                        put("tp", k.temperature.toDouble())
                        put("tn", k.tint.toDouble())
                        put("lutI", k.lutIntensity.toDouble())
                    })
                }
            })
        }
    }

    private fun decodeColorGrading(obj: JSONObject?): ColorGradingConfig {
        if (obj == null) return ColorGradingConfig()
        val hslMap = mutableMapOf<HslColorChannel, HslChannelAdjust>()
        obj.optJSONObject("hsl")?.let { hslObj ->
            HslColorChannel.entries.forEach { ch ->
                val arr = hslObj.optJSONArray(ch.id)
                if (arr != null && arr.length() >= 3) {
                    hslMap[ch] = HslChannelAdjust(
                        hueShift = arr.optDouble(0, 0.0).toFloat().coerceIn(-1f, 1f),
                        saturation = arr.optDouble(1, 0.0).toFloat().coerceIn(-1f, 1f),
                        luminance = arr.optDouble(2, 0.0).toFloat().coerceIn(-1f, 1f)
                    )
                }
            }
        }
        fun decodeCurveArray(arr: JSONArray?): ToneCurveValues {
            if (arr == null || arr.length() < 5) return ToneCurveValues()
            return ToneCurveValues(
                y0 = arr.optDouble(0, 0.0).toFloat().coerceIn(0f, 1f),
                y1 = arr.optDouble(1, 0.25).toFloat().coerceIn(0f, 1f),
                y2 = arr.optDouble(2, 0.50).toFloat().coerceIn(0f, 1f),
                y3 = arr.optDouble(3, 0.75).toFloat().coerceIn(0f, 1f),
                y4 = arr.optDouble(4, 1.0).toFloat().coerceIn(0f, 1f)
            )
        }
        fun optCurve(key: String): ToneCurveValues = decodeCurveArray(obj.optJSONArray(key))
        fun optWheel(key: String): ColorWheelOffset {
            val arr = obj.optJSONArray(key) ?: return ColorWheelOffset()
            if (arr.length() < 4) return ColorWheelOffset()
            return ColorWheelOffset(
                r = arr.optDouble(0, 0.0).toFloat().coerceIn(-1f, 1f),
                g = arr.optDouble(1, 0.0).toFloat().coerceIn(-1f, 1f),
                b = arr.optDouble(2, 0.0).toFloat().coerceIn(-1f, 1f),
                luma = arr.optDouble(3, 0.0).toFloat().coerceIn(-1f, 1f)
            )
        }
        val cubeObj = obj.optJSONObject("cube")
        val customCube = if (cubeObj != null) {
            CustomCubeLutProfile(
                title = cubeObj.optString("t", "Custom LUT"),
                redCurve = decodeCurveArray(cubeObj.optJSONArray("rc")),
                greenCurve = decodeCurveArray(cubeObj.optJSONArray("gc")),
                blueCurve = decodeCurveArray(cubeObj.optJSONArray("bc")),
                matrixScaleR = cubeObj.optDouble("mr", 1.0).toFloat(),
                matrixScaleG = cubeObj.optDouble("mg", 1.0).toFloat(),
                matrixScaleB = cubeObj.optDouble("mb", 1.0).toFloat(),
                saturationBoost = cubeObj.optDouble("sb", 0.0).toFloat(),
                cubeFilePath = cubeObj.optString("fp", "").takeIf { it.isNotBlank() },
                lut3dSize = cubeObj.optInt("sz", 0)
            )
        } else null

        val kfArr = obj.optJSONArray("kfs")
        val gradeKfs = buildList {
            if (kfArr != null) {
                for (i in 0 until kfArr.length()) {
                    val k = kfArr.optJSONObject(i) ?: continue
                    add(
                        ColorGradeKeyframe(
                            id = k.optString("id", UUID.randomUUID().toString()),
                            timeMs = k.optLong("t", 0L).coerceAtLeast(0L),
                            brightness = k.optDouble("br", 0.0).toFloat().coerceIn(-1f, 1f),
                            contrast = k.optDouble("co", 0.0).toFloat().coerceIn(-1f, 1f),
                            exposure = k.optDouble("ex", 0.0).toFloat().coerceIn(-1f, 1f),
                            highlights = k.optDouble("hi", 0.0).toFloat().coerceIn(-1f, 1f),
                            shadows = k.optDouble("sh", 0.0).toFloat().coerceIn(-1f, 1f),
                            saturation = k.optDouble("sa", 0.0).toFloat().coerceIn(-1f, 1f),
                            vibrance = k.optDouble("vb", 0.0).toFloat().coerceIn(-1f, 1f),
                            temperature = k.optDouble("tp", 0.0).toFloat().coerceIn(-1f, 1f),
                            tint = k.optDouble("tn", 0.0).toFloat().coerceIn(-1f, 1f),
                            lutIntensity = k.optDouble("lutI", 0.85).toFloat().coerceIn(0f, 1f)
                        )
                    )
                }
            }
        }.sortedBy { it.timeMs }

        return ColorGradingConfig(
            brightness = obj.optDouble("br", 0.0).toFloat().coerceIn(-1f, 1f),
            contrast = obj.optDouble("co", 0.0).toFloat().coerceIn(-1f, 1f),
            exposure = obj.optDouble("ex", 0.0).toFloat().coerceIn(-1f, 1f),
            brilliance = obj.optDouble("bl", 0.0).toFloat().coerceIn(-1f, 1f),
            highlights = obj.optDouble("hi", 0.0).toFloat().coerceIn(-1f, 1f),
            shadows = obj.optDouble("sh", 0.0).toFloat().coerceIn(-1f, 1f),
            whites = obj.optDouble("wh", 0.0).toFloat().coerceIn(-1f, 1f),
            blacks = obj.optDouble("bk", 0.0).toFloat().coerceIn(-1f, 1f),
            saturation = obj.optDouble("sa", 0.0).toFloat().coerceIn(-1f, 1f),
            vibrance = obj.optDouble("vb", 0.0).toFloat().coerceIn(-1f, 1f),
            temperature = obj.optDouble("tp", 0.0).toFloat().coerceIn(-1f, 1f),
            tint = obj.optDouble("tn", 0.0).toFloat().coerceIn(-1f, 1f),
            hue = obj.optDouble("hu", 0.0).toFloat().coerceIn(-1f, 1f),
            sharpen = obj.optDouble("sp", 0.0).toFloat().coerceIn(0f, 1f),
            clarity = obj.optDouble("cl", 0.0).toFloat().coerceIn(-1f, 1f),
            vignette = obj.optDouble("vg", 0.0).toFloat().coerceIn(0f, 1f),
            filmGrain = obj.optDouble("gr", 0.0).toFloat().coerceIn(0f, 1f),
            fade = obj.optDouble("fd", 0.0).toFloat().coerceIn(0f, 1f),
            hslChannels = hslMap,
            masterCurve = optCurve("cm"),
            redCurve = optCurve("cr"),
            greenCurve = optCurve("cg"),
            blueCurve = optCurve("cb"),
            liftWheel = optWheel("wl"),
            gammaWheel = optWheel("wg"),
            gainWheel = optWheel("wn"),
            lutPreset = ColorLutPreset.entries.find { it.id == obj.optString("lut") } ?: ColorLutPreset.NONE,
            lutIntensity = obj.optDouble("lutI", 0.85).toFloat().coerceIn(0f, 1f),
            customCubeLut = customCube,
            skinSmooth = obj.optDouble("skS", 0.0).toFloat().coerceIn(0f, 1f),
            skinBrighten = obj.optDouble("skB", 0.0).toFloat().coerceIn(0f, 1f),
            faceRelight = obj.optDouble("fRl", 0.0).toFloat().coerceIn(0f, 1f),
            teethWhiten = obj.optDouble("tWh", 0.0).toFloat().coerceIn(0f, 1f),
            keyframes = gradeKfs
        )
    }

    private fun decodeClips(projectId: String, array: JSONArray?): List<ClipSegment> {
        if (array == null) return emptyList()
        val result = ArrayList<ClipSegment>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val uri = obj.optString("uriString", "")
            if (uri.isBlank()) continue
            val sourceDur = obj.optLong("sourceDurationMs", 5_000L).coerceAtLeast(300L)
            val trimStart = obj.optLong("trimStartMs", 0L).coerceIn(0L, sourceDur)
            val trimEnd = obj.optLong("trimEndMs", sourceDur).coerceIn(trimStart + 300L, sourceDur.coerceAtLeast(trimStart + 300L))
            val qePreset = QualityEnhancePreset.entries.find { it.id == obj.optString("qePresetId") }
                ?: QualityEnhancePreset.OFF

            result.add(
                ClipSegment(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    projectId = projectId,
                    orderIndex = obj.optInt("orderIndex", i),
                    uriString = uri,
                    displayName = obj.optString("displayName", "Clip ${i + 1}"),
                    isImage = obj.optBoolean("isImage", false),
                    sourceDurationMs = sourceDur,
                    trimStartMs = trimStart,
                    trimEndMs = trimEnd,
                    speed = obj.optDouble("speed", 1.0).toFloat().coerceIn(0.25f, 4.0f),
                    volume = obj.optDouble("volume", 1.0).toFloat().coerceIn(0f, 2.0f),
                    isMuted = obj.optBoolean("isMuted", false),
                    fadeInEnabled = obj.optBoolean("fadeInEnabled", false),
                    fadeOutEnabled = obj.optBoolean("fadeOutEnabled", false),
                    filterPreset = ColorFilterPreset.entries.find { it.id == obj.optString("filterPresetId") }
                        ?: ColorFilterPreset.ORIGINAL,
                    filterIntensity = obj.optDouble("filterIntensity", 0.85).toFloat().coerceIn(0f, 1f),
                    effectPreset = VisualEffectPreset.entries.find { it.id == obj.optString("effectPresetId") }
                        ?: VisualEffectPreset.NONE,
                    qualityEnhance = QualityEnhanceConfig(
                        enabled = obj.optBoolean("qeEnabled", false),
                        preset = qePreset,
                        sharpness = obj.optDouble("qeSharpness", 0.0).toFloat().coerceIn(0f, 1f),
                        clarity = obj.optDouble("qeClarity", 0.0).toFloat().coerceIn(0f, 1f),
                        hdrRange = obj.optDouble("qeHdr", 0.0).toFloat().coerceIn(0f, 1f),
                        vibrancy = obj.optDouble("qeVibrancy", 0.0).toFloat().coerceIn(0f, 1f),
                        denoise = obj.optDouble("qeDenoise", 0.0).toFloat().coerceIn(0f, 1f)
                    ),
                    colorGrading = decodeColorGrading(obj.optJSONObject("colorGrading")),
                    chromaKey = ChromaKeyConfig(
                        enabled = obj.optBoolean("chromaEnabled", false),
                        keyColor = ChromaKeyColor.entries.find { it.id == obj.optString("chromaKeyColorId") }
                            ?: ChromaKeyColor.GREEN,
                        customKeyColorHex = obj.optLong("chromaCustomColorHex", 0xFF14D92A),
                        sensitivity = obj.optDouble("chromaSensitivity", 0.36).toFloat().coerceIn(0.05f, 0.85f),
                        smoothness = obj.optDouble("chromaSmoothness", 0.14).toFloat().coerceIn(0.02f, 0.45f),
                        spillSuppression = obj.optDouble("chromaSpill", 0.35).toFloat().coerceIn(0f, 1f),
                        backdropColorHex = obj.optLong("chromaBackdropHex", 0xFF0F172A)
                    ),
                    stabilization = StabilizationConfig(
                        enabled = obj.optBoolean("stabEnabled", false),
                        preset = StabilizationPreset.entries.find { it.id == obj.optString("stabPresetId") }
                            ?: StabilizationPreset.BALANCED,
                        strength = obj.optDouble("stabStrength", 0.72).toFloat().coerceIn(0f, 1f),
                        maxCropFraction = obj.optDouble("stabMaxCrop", 0.10).toFloat().coerceIn(0.04f, 0.20f),
                        lockHorizon = obj.optBoolean("stabLockHorizon", true),
                        samples = StabilizationTrajectoryMath.deserializeSamples(obj.optString("stabSamples", "")),
                        shakeReductionPercent = obj.optInt("stabReductionPct", 0).coerceIn(0, 99)
                    ),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.entries.find { it.id == obj.optString("trPresetId") }
                            ?: TransitionPreset.NONE,
                        durationMs = obj.optLong("trDurationMs", 600L).coerceIn(150L, 2500L),
                        easing = TransitionEasing.entries.find { it.id == obj.optString("trEasingId") }
                            ?: TransitionEasing.SMOOTH,
                        intensity = obj.optDouble("trIntensity", 1.0).toFloat().coerceIn(0.25f, 1.5f),
                        edgeSoftness = obj.optDouble("trSoftness", 0.06).toFloat().coerceIn(0.01f, 0.22f)
                    ),
                    volumeKeyframes = AudioVolumeEnvelope.deserialize(obj.optString("volKf", "")),
                    transformKeyframes = TransformKeyframeEngine.deserialize(obj.optString("tfKf", "")),
                    mask = obj.optJSONObject("mask")?.let { m ->
                        val mkArr = m.optJSONArray("kfs")
                        val mkList = buildList {
                            if (mkArr != null) {
                                for (kIdx in 0 until mkArr.length()) {
                                    val mkObj = mkArr.optJSONObject(kIdx) ?: continue
                                    add(
                                        MaskKeyframe(
                                            id = mkObj.optString("id", UUID.randomUUID().toString()),
                                            timeMs = mkObj.optLong("t", 0L).coerceAtLeast(0L),
                                            centerX = mkObj.optDouble("cx", 0.0).toFloat().coerceIn(-0.95f, 0.95f),
                                            centerY = mkObj.optDouble("cy", 0.0).toFloat().coerceIn(-0.95f, 0.95f),
                                            width = mkObj.optDouble("w", 0.62).toFloat().coerceIn(0.08f, 1.4f),
                                            height = mkObj.optDouble("h", 0.62).toFloat().coerceIn(0.08f, 1.4f),
                                            rotationDegrees = mkObj.optDouble("rot", 0.0).toFloat().coerceIn(-180f, 180f),
                                            feather = mkObj.optDouble("fe", 0.04).toFloat().coerceIn(0f, 0.35f)
                                        )
                                    )
                                }
                            }
                        }.sortedBy { it.timeMs }
                        ClipMaskConfig(
                            shape = MaskShape.entries.find { it.id == m.optString("sh") } ?: MaskShape.NONE,
                            centerX = m.optDouble("cx", 0.0).toFloat().coerceIn(-0.95f, 0.95f),
                            centerY = m.optDouble("cy", 0.0).toFloat().coerceIn(-0.95f, 0.95f),
                            width = m.optDouble("w", 0.62).toFloat().coerceIn(0.08f, 1.4f),
                            height = m.optDouble("h", 0.62).toFloat().coerceIn(0.08f, 1.4f),
                            rotationDegrees = m.optDouble("rot", 0.0).toFloat().coerceIn(-180f, 180f),
                            feather = m.optDouble("fe", 0.04).toFloat().coerceIn(0f, 0.35f),
                            cornerRadius = m.optDouble("cr", 0.10).toFloat().coerceIn(0f, 0.5f),
                            inverted = m.optBoolean("inv", false),
                            keyframes = mkList
                        )
                    } ?: ClipMaskConfig(),
                    cropTransform = obj.optJSONObject("crop")?.let { c ->
                        ClipCropTransformConfig(
                            preset = CropAspectPreset.entries.find { it.id == c.optString("p") }
                                ?: CropAspectPreset.FREE,
                            cropLeft = c.optDouble("l", 0.0).toFloat().coerceIn(0f, 0.42f),
                            cropRight = c.optDouble("r", 0.0).toFloat().coerceIn(0f, 0.42f),
                            cropTop = c.optDouble("t", 0.0).toFloat().coerceIn(0f, 0.42f),
                            cropBottom = c.optDouble("b", 0.0).toFloat().coerceIn(0f, 0.42f),
                            rotation90Steps = c.optInt("r90", 0),
                            straightenDegrees = c.optDouble("st", 0.0).toFloat().coerceIn(-45f, 45f),
                            flipHorizontal = c.optBoolean("fh", false),
                            flipVertical = c.optBoolean("fv", false),
                            zoom = c.optDouble("z", 1.0).toFloat().coerceIn(1f, 3f)
                        )
                    } ?: ClipCropTransformConfig(),
                    audioCleanup = obj.optJSONObject("noise")?.let { n ->
                        ClipAudioCleanupConfig(
                            reduceNoiseEnabled = n.optBoolean("en", false),
                            noiseReductionStrength = n.optDouble("str", 0.55).toFloat().coerceIn(0f, 1f),
                            deHumEnabled = n.optBoolean("hum", true),
                            voiceClarityBoost = n.optDouble("vc", 0.0).toFloat().coerceIn(0f, 1f),
                            vocalIsolationEnabled = n.optBoolean("vi", false)
                        )
                    } ?: ClipAudioCleanupConfig(),
                    opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
                    blendMode = OverlayBlendMode.entries.find { it.id == obj.optString("blendModeId") }
                        ?: OverlayBlendMode.NORMAL,
                    voiceFx = decodeVoiceFx(obj.optJSONObject("voiceFx")),
                    canvasBgMode = CanvasBackgroundMode.entries.find { it.id == obj.optString("canvasBgMode") }
                        ?: CanvasBackgroundMode.BLACK,
                    canvasBgColorHex = obj.optLong("canvasBgColorHex", 0xFF000000),
                    bgRemoval = decodeBgRemoval(obj.optJSONObject("bgRemoval")),
                    transform3D = decodeTransform3D(obj.optJSONObject("transform3D")),
                    isReversed = obj.optBoolean("isRev", false),
                    reversedUriString = obj.optString("revUri", "").takeIf { it.isNotBlank() },
                    opticalFlow = obj.optJSONObject("optFlow")?.let { of ->
                        OpticalFlowConfig(
                            enabled = of.optBoolean("en", false),
                            smoothness = of.optDouble("sm", 0.75).toFloat().coerceIn(0f, 1f),
                            targetFps = of.optInt("fps", 60).coerceIn(24, 120)
                        )
                    } ?: OpticalFlowConfig(),
                    autoReframe = decodeAutoReframe(obj.optJSONObject("reframe")),
                    objectTrack = decodeObjectTrack(obj.optJSONObject("objTrack")),
                    videoInpaint = obj.optJSONObject("inpaint")?.let { vi ->
                        val kfArr = vi.optJSONArray("kfs")
                        val kfs = buildList {
                            if (kfArr != null) {
                                for (kIdx in 0 until kfArr.length()) {
                                    val ko = kfArr.optJSONObject(kIdx) ?: continue
                                    add(
                                        ObjectTrackKeyframe(
                                            timeMs = ko.optLong("t", 0L).coerceAtLeast(0L),
                                            x = ko.optDouble("x", 0.0).toFloat().coerceIn(-0.9f, 0.9f),
                                            y = ko.optDouble("y", 0.0).toFloat().coerceIn(-0.9f, 0.9f),
                                            scale = ko.optDouble("s", 1.0).toFloat().coerceIn(0.4f, 2.5f)
                                        )
                                    )
                                }
                            }
                        }
                        com.example.model.VideoInpaintConfig(
                            enabled = vi.optBoolean("en", false),
                            centerX = vi.optDouble("cx", 0.0).toFloat().coerceIn(-0.9f, 0.9f),
                            centerY = vi.optDouble("cy", 0.0).toFloat().coerceIn(-0.9f, 0.9f),
                            radiusX = vi.optDouble("rx", 0.14).toFloat().coerceIn(0.04f, 0.45f),
                            radiusY = vi.optDouble("ry", 0.10).toFloat().coerceIn(0.04f, 0.45f),
                            feather = vi.optDouble("fe", 0.35).toFloat().coerceIn(0.05f, 0.80f),
                            textureGrain = vi.optDouble("tg", 0.25).toFloat().coerceIn(0f, 1f),
                            followObjectTrack = vi.optBoolean("ft", true),
                            keyframes = kfs
                        )
                    } ?: com.example.model.VideoInpaintConfig(),
                    proUltraEffects = decodeProUltraEffects(obj.optJSONObject("proUltra"))
                )
            )
        }
        return result.sortedBy { it.orderIndex }
    }

    private fun encodeOverlays(overlays: List<OverlayClipSegment>): JSONArray = JSONArray().apply {
        overlays.forEachIndexed { idx, ov ->
            put(JSONObject().apply {
                put("id", ov.id)
                put("orderIndex", idx)
                put("uriString", ov.uriString)
                put("displayName", ov.displayName)
                put("isImage", ov.isImage)
                put("sourceDurationMs", ov.sourceDurationMs)
                put("trimStartMs", ov.trimStartMs)
                put("trimEndMs", ov.trimEndMs)
                put("timelineStartMs", ov.timelineStartMs)
                put("scale", ov.scale.toDouble())
                put("positionX", ov.positionX.toDouble())
                put("positionY", ov.positionY.toDouble())
                put("opacity", ov.opacity.toDouble())
                put("cornerRadius", ov.cornerRadius.toDouble())
                put("volume", ov.volume.toDouble())
                put("isMuted", ov.isMuted)
                put("tfKf", TransformKeyframeEngine.serialize(ov.transformKeyframes))
                if (ov.blendMode != OverlayBlendMode.NORMAL) {
                    put("blendModeId", ov.blendMode.id)
                }
                if (ov.filterPreset != ColorFilterPreset.ORIGINAL) {
                    put("filterPresetId", ov.filterPreset.id)
                }
                put("filterIntensity", ov.filterIntensity.toDouble())
                if (ov.colorGrading.isActive) {
                    put("colorGrading", encodeColorGrading(ov.colorGrading))
                }
                if (ov.chromaKey.enabled) {
                    put("chromaEnabled", true)
                    put("chromaKeyColorId", ov.chromaKey.keyColor.id)
                    put("chromaCustomColorHex", ov.chromaKey.customKeyColorHex)
                    put("chromaSensitivity", ov.chromaKey.sensitivity.toDouble())
                    put("chromaSmoothness", ov.chromaKey.smoothness.toDouble())
                    put("chromaSpill", ov.chromaKey.spillSuppression.toDouble())
                    put("chromaBackdropHex", ov.chromaKey.backdropColorHex)
                }
                if (ov.trackIndex != 1) put("trackIdx", ov.trackIndex)
                if (ov.isLocked) put("locked", true)
                if (ov.isHidden) put("hidden", true)
                if (ov.isSolo) put("solo", true)
                if (ov.planarPin.isActive) {
                    val pp = ov.planarPin
                    put("pin", JSONArray().apply {
                        put(pp.tlX.toDouble()); put(pp.tlY.toDouble())
                        put(pp.trX.toDouble()); put(pp.trY.toDouble())
                        put(pp.brX.toDouble()); put(pp.brY.toDouble())
                        put(pp.blX.toDouble()); put(pp.blY.toDouble())
                    })
                }
            })
        }
    }

    private fun decodeOverlays(projectId: String, array: JSONArray?): List<OverlayClipSegment> {
        if (array == null) return emptyList()
        val out = ArrayList<OverlayClipSegment>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val uri = obj.optString("uriString", "")
            if (uri.isBlank()) continue
            val sourceDur = obj.optLong("sourceDurationMs", 5_000L).coerceAtLeast(400L)
            val pinArr = obj.optJSONArray("pin")
            val planarPin = if (pinArr != null && pinArr.length() >= 8) {
                com.example.model.PlanarPinConfig(
                    enabled = true,
                    tlX = pinArr.optDouble(0, -0.5).toFloat().coerceIn(-0.9f, 0.9f),
                    tlY = pinArr.optDouble(1, -0.5).toFloat().coerceIn(-0.9f, 0.9f),
                    trX = pinArr.optDouble(2, 0.5).toFloat().coerceIn(-0.9f, 0.9f),
                    trY = pinArr.optDouble(3, -0.5).toFloat().coerceIn(-0.9f, 0.9f),
                    brX = pinArr.optDouble(4, 0.5).toFloat().coerceIn(-0.9f, 0.9f),
                    brY = pinArr.optDouble(5, 0.5).toFloat().coerceIn(-0.9f, 0.9f),
                    blX = pinArr.optDouble(6, -0.5).toFloat().coerceIn(-0.9f, 0.9f),
                    blY = pinArr.optDouble(7, 0.5).toFloat().coerceIn(-0.9f, 0.9f)
                )
            } else com.example.model.PlanarPinConfig()
            out.add(
                OverlayClipSegment(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    projectId = projectId,
                    orderIndex = obj.optInt("orderIndex", i),
                    trackIndex = obj.optInt("trackIdx", 1).coerceIn(1, 3),
                    uriString = uri,
                    displayName = obj.optString("displayName", "Overlay ${i + 1}"),
                    isImage = obj.optBoolean("isImage", false),
                    sourceDurationMs = sourceDur,
                    trimStartMs = obj.optLong("trimStartMs", 0L).coerceAtLeast(0L),
                    trimEndMs = obj.optLong("trimEndMs", sourceDur).coerceAtLeast(400L),
                    timelineStartMs = obj.optLong("timelineStartMs", 0L).coerceAtLeast(0L),
                    scale = obj.optDouble("scale", 0.42).toFloat().coerceIn(0.15f, 1.0f),
                    positionX = obj.optDouble("positionX", 0.45).toFloat().coerceIn(-0.95f, 0.95f),
                    positionY = obj.optDouble("positionY", 0.45).toFloat().coerceIn(-0.95f, 0.95f),
                    opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
                    cornerRadius = obj.optDouble("cornerRadius", 0.08).toFloat().coerceIn(0f, 0.4f),
                    volume = obj.optDouble("volume", 0.8).toFloat().coerceIn(0f, 1.5f),
                    isMuted = obj.optBoolean("isMuted", true),
                    isLocked = obj.optBoolean("locked", false),
                    isHidden = obj.optBoolean("hidden", false),
                    isSolo = obj.optBoolean("solo", false),
                    transformKeyframes = TransformKeyframeEngine.deserialize(obj.optString("tfKf", "")),
                    blendMode = OverlayBlendMode.entries.find { it.id == obj.optString("blendModeId") }
                        ?: OverlayBlendMode.NORMAL,
                    filterPreset = ColorFilterPreset.entries.find { it.id == obj.optString("filterPresetId") }
                        ?: ColorFilterPreset.ORIGINAL,
                    filterIntensity = obj.optDouble("filterIntensity", 0.85).toFloat().coerceIn(0f, 1f),
                    colorGrading = decodeColorGrading(obj.optJSONObject("colorGrading")),
                    chromaKey = ChromaKeyConfig(
                        enabled = obj.optBoolean("chromaEnabled", false),
                        keyColor = ChromaKeyColor.entries.find { it.id == obj.optString("chromaKeyColorId") }
                            ?: ChromaKeyColor.GREEN,
                        customKeyColorHex = obj.optLong("chromaCustomColorHex", 0xFF14D92A),
                        sensitivity = obj.optDouble("chromaSensitivity", 0.36).toFloat().coerceIn(0.05f, 0.85f),
                        smoothness = obj.optDouble("chromaSmoothness", 0.14).toFloat().coerceIn(0.02f, 0.45f),
                        spillSuppression = obj.optDouble("chromaSpill", 0.35).toFloat().coerceIn(0f, 1f),
                        backdropColorHex = obj.optLong("chromaBackdropHex", 0xFF0F172A)
                    ),
                    planarPin = planarPin
                )
            )
        }
        return out.sortedBy { it.orderIndex }
    }

    private fun encodeTextOverlays(items: List<TextOverlayItem>): JSONArray = JSONArray().apply {
        items.forEachIndexed { idx, item ->
            put(JSONObject().apply {
                put("id", item.id)
                put("orderIndex", idx)
                put("text", item.text)
                put("fontId", item.font.id)
                put("fontSizeSp", item.fontSizeSp.toDouble())
                put("fontWeight", item.fontWeight)
                put("lineHeightMult", item.lineHeightMult.toDouble())
                put("letterSpacingEm", item.letterSpacingEm.toDouble())
                put("textAlignId", item.textAlign.id)
                put("textCaseId", item.textCase.id)
                put("textColorHex", item.textColorHex)
                put("useGradient", item.useGradient)
                put("gradientEndColorHex", item.gradientEndColorHex)
                put("outlineColorHex", item.outlineColorHex)
                put("outlineWidthDp", item.outlineWidthDp.toDouble())
                put("shadowColorHex", item.shadowColorHex)
                put("shadowBlur", item.shadowBlur.toDouble())
                put("shadowOffsetX", item.shadowOffsetX.toDouble())
                put("shadowOffsetY", item.shadowOffsetY.toDouble())
                put("shadowOpacity", item.shadowOpacity.toDouble())
                put("glowColorHex", item.glowColorHex)
                put("glowIntensity", item.glowIntensity.toDouble())
                put("backgroundColorHex", item.backgroundColorHex)
                put("backgroundOpacity", item.backgroundOpacity.toDouble())
                put("backgroundPaddingDp", item.backgroundPaddingDp.toDouble())
                put("backgroundCornerRadiusDp", item.backgroundCornerRadiusDp.toDouble())
                put("curveDegrees", item.curveDegrees.toDouble())
                put("opacity", item.opacity.toDouble())
                put("blendModeId", item.blendMode.id)
                put("positionX", item.positionX.toDouble())
                put("positionY", item.positionY.toDouble())
                put("scale", item.scale.toDouble())
                put("rotationDegrees", item.rotationDegrees.toDouble())
                put("startTimeMs", item.startTimeMs)
                put("durationMs", item.durationMs)
                put("entryAnimId", item.entryAnimation.id)
                put("exitAnimId", item.exitAnimation.id)
                put("loopAnimId", item.loopAnimation.id)
                put("animDurMs", item.animationDurationMs)
                put("isLocked", item.isLocked)
                put("isHidden", item.isHidden)
                put("aePresetId", item.aePreset.id)
                put("aeAnimId", item.aeAnimator.id)
                put("aeAnimSpeed", item.aeAnimatorSpeed.toDouble())
                put("zDepthId", item.zDepthLayer.id)
                put("gradMidHex", item.aeGradientMidColorHex)
                put("useGradStroke", item.aeStrokeGradient)
                put("extrusion3D", item.aeExtrusionDepth.toDouble())
                put("extrusionColHex", item.aeExtrusionColorHex)
                put("glassBlur", item.aeGlassBlur.toDouble())
                if (item.transform3D.isActive || item.transform3D.parentLayerId != null) {
                    put("transform3D", encodeTransform3D(item.transform3D))
                }
                if (!item.customFontPath.isNullOrBlank()) put("customFontPath", item.customFontPath)
                if (!item.attachedTrackClipId.isNullOrBlank()) put("trackClipId", item.attachedTrackClipId)
                if (item.wordHighlightEnabled) put("whEn", true)
                if (item.highlightColorHex != 0xFFFACC15L) put("whCol", item.highlightColorHex)
                if (item.keyframes.isNotEmpty()) {
                    put("tfKf", TransformKeyframeEngine.serialize(item.keyframes))
                    put("kfEase", item.keyframeEasing.id)
                }
            })
        }
    }

    private fun decodeTextOverlays(projectId: String, array: JSONArray?): List<TextOverlayItem> {
        if (array == null) return emptyList()
        val out = ArrayList<TextOverlayItem>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            out.add(
                TextOverlayItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    projectId = projectId,
                    orderIndex = obj.optInt("orderIndex", i),
                    text = obj.optString("text", "YOUR TITLE"),
                    font = TextTitleFont.entries.find { it.id == obj.optString("fontId") }
                        ?: TextTitleFont.BEBAS_NEUE,
                    fontSizeSp = obj.optDouble("fontSizeSp", 48.0).toFloat().coerceIn(16f, 110f),
                    fontWeight = obj.optInt("fontWeight", 700).coerceIn(100, 900),
                    lineHeightMult = obj.optDouble("lineHeightMult", 1.15).toFloat().coerceIn(0.8f, 2.2f),
                    letterSpacingEm = obj.optDouble("letterSpacingEm", 0.0).toFloat().coerceIn(-0.08f, 0.45f),
                    textAlign = TextAlignOption.entries.find { it.id == obj.optString("textAlignId") }
                        ?: TextAlignOption.CENTER,
                    textCase = TextCaseOption.entries.find { it.id == obj.optString("textCaseId") }
                        ?: TextCaseOption.NORMAL,
                    textColorHex = obj.optLong("textColorHex", 0xFFFFFFFF),
                    useGradient = obj.optBoolean("useGradient", false),
                    gradientEndColorHex = obj.optLong("gradientEndColorHex", 0xFF00E5FF),
                    outlineColorHex = obj.optLong("outlineColorHex", 0xFF000000),
                    outlineWidthDp = obj.optDouble("outlineWidthDp", 4.0).toFloat().coerceIn(0f, 14f),
                    shadowColorHex = obj.optLong("shadowColorHex", 0xFF000000),
                    shadowBlur = obj.optDouble("shadowBlur", 0.0).toFloat().coerceIn(0f, 24f),
                    shadowOffsetX = obj.optDouble("shadowOffsetX", 3.0).toFloat().coerceIn(-24f, 24f),
                    shadowOffsetY = obj.optDouble("shadowOffsetY", 3.0).toFloat().coerceIn(-24f, 24f),
                    shadowOpacity = obj.optDouble("shadowOpacity", 0.0).toFloat().coerceIn(0f, 1f),
                    glowColorHex = obj.optLong("glowColorHex", 0xFF00E5FF),
                    glowIntensity = obj.optDouble("glowIntensity", 0.0).toFloat().coerceIn(0f, 1f),
                    backgroundColorHex = obj.optLong("backgroundColorHex", 0x00000000),
                    backgroundOpacity = obj.optDouble("backgroundOpacity", 0.85).toFloat().coerceIn(0f, 1f),
                    backgroundPaddingDp = obj.optDouble("backgroundPaddingDp", 12.0).toFloat().coerceIn(4f, 36f),
                    backgroundCornerRadiusDp = obj.optDouble("backgroundCornerRadiusDp", 10.0).toFloat().coerceIn(0f, 40f),
                    curveDegrees = obj.optDouble("curveDegrees", 0.0).toFloat().coerceIn(-180f, 180f),
                    opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
                    blendMode = OverlayBlendMode.entries.find { it.id == obj.optString("blendModeId") }
                        ?: OverlayBlendMode.NORMAL,
                    positionX = obj.optDouble("positionX", 0.0).toFloat().coerceIn(-0.90f, 0.90f),
                    positionY = obj.optDouble("positionY", 0.0).toFloat().coerceIn(-0.90f, 0.90f),
                    scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.35f, 3.0f),
                    rotationDegrees = obj.optDouble("rotationDegrees", 0.0).toFloat().coerceIn(-180f, 180f),
                    startTimeMs = obj.optLong("startTimeMs", 0L).coerceAtLeast(0L),
                    durationMs = obj.optLong("durationMs", 3_000L).coerceAtLeast(400L),
                    entryAnimation = TextAnimationPreset.entries.find { it.id == obj.optString("entryAnimId") }
                        ?: TextAnimationPreset.POP_SCALE,
                    exitAnimation = TextAnimationPreset.entries.find { it.id == obj.optString("exitAnimId") }
                        ?: TextAnimationPreset.FADE,
                    loopAnimation = TextLoopAnimation.entries.find { it.id == obj.optString("loopAnimId") }
                        ?: TextLoopAnimation.NONE,
                    animationDurationMs = obj.optLong("animDurMs", 450L).coerceIn(150L, 1500L),
                    isLocked = obj.optBoolean("isLocked", false),
                    isHidden = obj.optBoolean("isHidden", false),
                    aePreset = AeTextPreset.entries.find { it.id == obj.optString("aePresetId") }
                        ?: AeTextPreset.NONE,
                    aeAnimator = AeKineticAnimator.entries.find { it.id == obj.optString("aeAnimId") }
                        ?: AeKineticAnimator.NONE,
                    aeAnimatorSpeed = obj.optDouble("aeAnimSpeed", 1.0).toFloat().coerceIn(0.3f, 3.0f),
                    zDepthLayer = TextDepthLayer.entries.find { it.id == obj.optString("zDepthId") }
                        ?: TextDepthLayer.FRONT,
                    aeGradientMidColorHex = obj.optLong("gradMidHex", 0xFFA855F7),
                    aeStrokeGradient = obj.optBoolean("useGradStroke", false),
                    aeExtrusionDepth = obj.optDouble("extrusion3D", 0.0).toFloat().coerceIn(0f, 18f),
                    aeExtrusionColorHex = obj.optLong("extrusionColHex", 0xFF111827),
                    aeGlassBlur = obj.optDouble("glassBlur", 0.0).toFloat().coerceIn(0f, 1f),
                    transform3D = decodeTransform3D(obj.optJSONObject("transform3D")),
                    customFontPath = obj.optString("customFontPath", "").takeIf { it.isNotBlank() },
                    attachedTrackClipId = obj.optString("trackClipId", "").takeIf { it.isNotBlank() },
                    wordHighlightEnabled = obj.optBoolean("whEn", false),
                    highlightColorHex = obj.optLong("whCol", 0xFFFACC15L),
                    keyframes = TransformKeyframeEngine.deserialize(obj.optString("tfKf", "")),
                    keyframeEasing = com.example.model.KeyframeEasingGraph.entries.find {
                        it.id == obj.optString("kfEase")
                    } ?: com.example.model.KeyframeEasingGraph.EASE_IN_OUT
                )
            )
        }
        return out.sortedBy { it.orderIndex }
    }

    private fun encodeEffectClips(items: List<VideoEffectClip>): JSONArray = JSONArray().apply {
        items.forEachIndexed { idx, fx ->
            put(JSONObject().apply {
                put("id", fx.id)
                put("orderIndex", idx)
                put("typeId", fx.type.id)
                put("startTimeMs", fx.startTimeMs)
                put("durationMs", fx.durationMs)
                put("intensity", fx.intensity.toDouble())
                put("speed", fx.speed.toDouble())
                put("frequency", fx.frequency.toDouble())
                put("radius", fx.radius.toDouble())
                put("tintColorHex", fx.tintColorHex)
                put("mix", fx.mix.toDouble())
                put("isLocked", fx.isLocked)
                put("isHidden", fx.isHidden)
                if (fx.keyframes.isNotEmpty()) {
                    put("keyframes", JSONArray().apply {
                        fx.keyframes.forEach { kf ->
                            put(JSONObject().apply {
                                put("id", kf.id)
                                put("t", kf.timeMs)
                                put("in", kf.intensity.toDouble())
                                put("sp", kf.speed.toDouble())
                                put("fr", kf.frequency.toDouble())
                                put("rd", kf.radius.toDouble())
                                put("mx", kf.mix.toDouble())
                            })
                        }
                    })
                }
            })
        }
    }

    private fun decodeEffectClips(array: JSONArray?): List<VideoEffectClip> {
        if (array == null) return emptyList()
        val out = ArrayList<VideoEffectClip>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val type = VideoEffectType.entries.find { it.id == obj.optString("typeId") } ?: continue
            val kfArr = obj.optJSONArray("keyframes")
            val kfs = if (kfArr != null && kfArr.length() > 0) {
                ArrayList<EffectKeyframe>(kfArr.length()).apply {
                    for (kIdx in 0 until kfArr.length()) {
                        val kObj = kfArr.optJSONObject(kIdx) ?: continue
                        add(
                            EffectKeyframe(
                                id = kObj.optString("id", UUID.randomUUID().toString()),
                                timeMs = kObj.optLong("t", 0L).coerceAtLeast(0L),
                                intensity = kObj.optDouble("in", 0.72).toFloat().coerceIn(0f, 1f),
                                speed = kObj.optDouble("sp", 0.50).toFloat().coerceIn(0.05f, 1f),
                                frequency = kObj.optDouble("fr", 0.50).toFloat().coerceIn(0.05f, 1f),
                                radius = kObj.optDouble("rd", 0.50).toFloat().coerceIn(0.05f, 1f),
                                mix = kObj.optDouble("mx", 1.0).toFloat().coerceIn(0f, 1f)
                            )
                        )
                    }
                }.sortedBy { it.timeMs }
            } else emptyList()
            out.add(
                VideoEffectClip(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    orderIndex = obj.optInt("orderIndex", i),
                    type = type,
                    startTimeMs = obj.optLong("startTimeMs", 0L).coerceAtLeast(0L),
                    durationMs = obj.optLong("durationMs", 3_000L).coerceAtLeast(400L),
                    intensity = obj.optDouble("intensity", 0.65).toFloat().coerceIn(0f, 1f),
                    speed = obj.optDouble("speed", 0.50).toFloat().coerceIn(0.05f, 1f),
                    frequency = obj.optDouble("frequency", 0.50).toFloat().coerceIn(0.05f, 1f),
                    radius = obj.optDouble("radius", 0.50).toFloat().coerceIn(0.05f, 1f),
                    tintColorHex = obj.optLong("tintColorHex", 0xFF00E5FF),
                    mix = obj.optDouble("mix", 1.0).toFloat().coerceIn(0f, 1f),
                    keyframes = kfs,
                    isLocked = obj.optBoolean("isLocked", false),
                    isHidden = obj.optBoolean("isHidden", false)
                )
            )
        }
        return out.sortedBy { it.orderIndex }
    }

    private fun encodeStickerOverlays(items: List<StickerOverlayItem>): JSONArray = JSONArray().apply {
        items.forEachIndexed { idx, st ->
            put(JSONObject().apply {
                put("id", st.id)
                put("orderIndex", idx)
                put("presetId", st.preset.id)
                if (!st.customImageUriString.isNullOrBlank()) put("customUri", st.customImageUriString)
                put("label", st.customLabel)
                put("startTimeMs", st.startTimeMs)
                put("durationMs", st.durationMs)
                put("posX", st.positionX.toDouble())
                put("posY", st.positionY.toDouble())
                put("scale", st.scale.toDouble())
                put("rotDeg", st.rotationDegrees.toDouble())
                put("flipH", st.flipHorizontal)
                put("flipV", st.flipVertical)
                put("opacity", st.opacity.toDouble())
                put("blendModeId", st.blendMode.id)
                put("inAnimId", st.inAnimation.id)
                put("outAnimId", st.outAnimation.id)
                put("loopAnimId", st.loopAnimation.id)
                put("animSpeed", st.animationSpeed.toDouble())
                put("isLocked", st.isLocked)
                put("isHidden", st.isHidden)
                if (st.isAnimatedGif) put("isGif", true)
                if (st.animatedMotion != AnimatedStickerMotion.STATIC) put("animMot", st.animatedMotion.id)
                if (!st.attachedTrackClipId.isNullOrBlank()) put("trackClipId", st.attachedTrackClipId)
                if (st.keyframes.isNotEmpty()) {
                    put("kfs", JSONArray().apply {
                        st.keyframes.forEach { kf ->
                            put(JSONObject().apply {
                                put("t", kf.timeMs)
                                put("x", kf.positionX.toDouble())
                                put("y", kf.positionY.toDouble())
                                put("s", kf.scale.toDouble())
                                put("r", kf.rotationDegrees.toDouble())
                            })
                        }
                    })
                }
            })
        }
    }

    private fun decodeStickerOverlays(array: JSONArray?): List<StickerOverlayItem> {
        if (array == null) return emptyList()
        val out = ArrayList<StickerOverlayItem>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val preset = StickerPreset.entries.find { it.id == obj.optString("presetId") }
                ?: StickerPreset.SUBSCRIBE_PILL
            val kfsArr = obj.optJSONArray("kfs")
            val kfs = mutableListOf<StickerKeyframe>()
            if (kfsArr != null) {
                for (k in 0 until kfsArr.length()) {
                    val ko = kfsArr.optJSONObject(k) ?: continue
                    kfs.add(
                        StickerKeyframe(
                            timeMs = ko.optLong("t", 0L).coerceAtLeast(0L),
                            positionX = ko.optDouble("x", 0.0).toFloat().coerceIn(-0.95f, 0.95f),
                            positionY = ko.optDouble("y", 0.0).toFloat().coerceIn(-0.95f, 0.95f),
                            scale = ko.optDouble("s", 1.0).toFloat().coerceIn(0.15f, 3.0f),
                            rotationDegrees = ko.optDouble("r", 0.0).toFloat().coerceIn(-180f, 180f)
                        )
                    )
                }
            }
            out.add(
                StickerOverlayItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    orderIndex = obj.optInt("orderIndex", i),
                    preset = preset,
                    customImageUriString = obj.optString("customUri", "").takeIf { it.isNotBlank() },
                    customLabel = obj.optString("label", preset.displayName),
                    startTimeMs = obj.optLong("startTimeMs", 0L).coerceAtLeast(0L),
                    durationMs = obj.optLong("durationMs", 3_000L).coerceAtLeast(400L),
                    positionX = obj.optDouble("posX", 0.0).toFloat().coerceIn(-0.95f, 0.95f),
                    positionY = obj.optDouble("posY", 0.0).toFloat().coerceIn(-0.95f, 0.95f),
                    scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.15f, 3.0f),
                    rotationDegrees = obj.optDouble("rotDeg", 0.0).toFloat().coerceIn(-180f, 180f),
                    flipHorizontal = obj.optBoolean("flipH", false),
                    flipVertical = obj.optBoolean("flipV", false),
                    opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
                    blendMode = OverlayBlendMode.entries.find { it.id == obj.optString("blendModeId") }
                        ?: OverlayBlendMode.NORMAL,
                    inAnimation = StickerAnimPreset.entries.find { it.id == obj.optString("inAnimId") }
                        ?: StickerAnimPreset.POP_IN,
                    outAnimation = StickerAnimPreset.entries.find { it.id == obj.optString("outAnimId") }
                        ?: StickerAnimPreset.FADE,
                    loopAnimation = StickerAnimPreset.entries.find { it.id == obj.optString("loopAnimId") }
                        ?: StickerAnimPreset.NONE,
                    animationSpeed = obj.optDouble("animSpeed", 1.0).toFloat().coerceIn(0.35f, 2.5f),
                    keyframes = kfs,
                    isAnimatedGif = obj.optBoolean("isGif", false),
                    animatedMotion = AnimatedStickerMotion.entries.find { it.id == obj.optString("animMot") }
                        ?: AnimatedStickerMotion.STATIC,
                    attachedTrackClipId = obj.optString("trackClipId", "").takeIf { it.isNotBlank() },
                    isLocked = obj.optBoolean("isLocked", false),
                    isHidden = obj.optBoolean("isHidden", false)
                )
            )
        }
        return out.sortedBy { it.orderIndex }
    }

    private fun encodeBgRemoval(bg: BgRemovalConfig): JSONObject = JSONObject().apply {
        put("mode", bg.mode.id)
        put("sens", bg.sensitivity.toDouble())
        put("feath", bg.feather.toDouble())
        put("smooth", bg.edgeSmoothness.toDouble())
        put("choke", bg.matteChoke.toDouble())
        put("chromaHex", bg.chromaColorHex)
        put("spill", bg.spillSuppression.toDouble())
        put("lumaInv", bg.lumaInvert)
        put("behindTxt", bg.placeTextBehindSubject)
        put("cx", bg.customCenterX.toDouble())
        put("cy", bg.customCenterY.toDouble())
        put("rad", bg.customRadius.toDouble())
        put("inv", bg.invertSelection)
        put("bgHex", bg.backdropColorHex)
        put("blurBg", bg.blurBackdrop)
        put("outW", bg.subjectOutlineWidth.toDouble())
        put("outHex", bg.subjectOutlineColorHex)
        put("outPulse", bg.subjectOutlinePulse)
        put("bgDesat", bg.bgDesaturate.toDouble())
        put("bgDim", bg.bgDim.toDouble())
    }

    private fun decodeBgRemoval(obj: JSONObject?): BgRemovalConfig {
        if (obj == null) return BgRemovalConfig()
        return BgRemovalConfig(
            mode = BgRemovalMode.entries.find { it.id == obj.optString("mode") } ?: BgRemovalMode.NONE,
            sensitivity = obj.optDouble("sens", 0.52).toFloat().coerceIn(0.05f, 0.95f),
            feather = obj.optDouble("feath", 0.14).toFloat().coerceIn(0f, 0.40f),
            edgeSmoothness = obj.optDouble("smooth", 0.22).toFloat().coerceIn(0.01f, 1f),
            matteChoke = obj.optDouble("choke", 0.0).toFloat().coerceIn(-1f, 1f),
            chromaColorHex = obj.optLong("chromaHex", 0xFF00E640),
            spillSuppression = obj.optDouble("spill", 0.45).toFloat().coerceIn(0f, 1f),
            lumaInvert = obj.optBoolean("lumaInv", false),
            placeTextBehindSubject = obj.optBoolean("behindTxt", false),
            customCenterX = obj.optDouble("cx", 0.0).toFloat().coerceIn(-1f, 1f),
            customCenterY = obj.optDouble("cy", 0.0).toFloat().coerceIn(-1f, 1f),
            customRadius = obj.optDouble("rad", 0.42).toFloat().coerceIn(0.08f, 1f),
            invertSelection = obj.optBoolean("inv", false),
            backdropColorHex = obj.optLong("bgHex", 0xFF0B1120),
            blurBackdrop = obj.optBoolean("blurBg", false),
            subjectOutlineWidth = obj.optDouble("outW", 0.0).toFloat().coerceIn(0f, 1f),
            subjectOutlineColorHex = obj.optLong("outHex", 0xFF00E5FFL),
            subjectOutlinePulse = obj.optBoolean("outPulse", false),
            bgDesaturate = obj.optDouble("bgDesat", 0.0).toFloat().coerceIn(0f, 1f),
            bgDim = obj.optDouble("bgDim", 0.0).toFloat().coerceIn(0f, 1f)
        )
    }

    private fun encodeTransform3D(t: Transform3DConfig): JSONObject = JSONObject().apply {
        put("en", t.enabled)
        put("px", t.posX.toDouble())
        put("py", t.posY.toDouble())
        put("pz", t.posZ.toDouble())
        put("rx", t.rotX.toDouble())
        put("ry", t.rotY.toDouble())
        put("rz", t.rotZ.toDouble())
        put("sx", t.scaleX.toDouble())
        put("sy", t.scaleY.toDouble())
        put("ax", t.anchorX.toDouble())
        put("ay", t.anchorY.toDouble())
        put("fov", t.perspectiveFov.toDouble())
        if (!t.parentLayerId.isNullOrBlank()) put("pid", t.parentLayerId)
        put("ez", JSONArray().apply {
            put(t.defaultEasing.x1.toDouble())
            put(t.defaultEasing.y1.toDouble())
            put(t.defaultEasing.x2.toDouble())
            put(t.defaultEasing.y2.toDouble())
            put(t.defaultEasing.presetName)
        })
        if (t.keyframes.isNotEmpty()) {
            put("kfs", JSONArray().apply {
                t.keyframes.forEach { k ->
                    put(JSONObject().apply {
                        put("t", k.timeMs)
                        put("px", k.posX.toDouble())
                        put("py", k.posY.toDouble())
                        put("pz", k.posZ.toDouble())
                        put("rx", k.rotX.toDouble())
                        put("ry", k.rotY.toDouble())
                        put("rz", k.rotZ.toDouble())
                        put("sx", k.scaleX.toDouble())
                        put("sy", k.scaleY.toDouble())
                        put("x1", k.easing.x1.toDouble())
                        put("y1", k.easing.y1.toDouble())
                        put("x2", k.easing.x2.toDouble())
                        put("y2", k.easing.y2.toDouble())
                        put("enm", k.easing.presetName)
                    })
                }
            })
        }
    }

    private fun decodeTransform3D(obj: JSONObject?): Transform3DConfig {
        if (obj == null) return Transform3DConfig()
        val ezArr = obj.optJSONArray("ez")
        val defaultEasing = if (ezArr != null && ezArr.length() >= 4) {
            CubicBezierEasing(
                x1 = ezArr.optDouble(0, 0.42).toFloat().coerceIn(0.01f, 0.99f),
                y1 = ezArr.optDouble(1, 0.0).toFloat().coerceIn(-1f, 2f),
                x2 = ezArr.optDouble(2, 0.58).toFloat().coerceIn(0.01f, 0.99f),
                y2 = ezArr.optDouble(3, 1.0).toFloat().coerceIn(-1f, 2f),
                presetName = ezArr.optString(4, "Ease In-Out")
            )
        } else CubicBezierEasing.EASE_IN_OUT

        val kfsArr = obj.optJSONArray("kfs")
        val kfs = mutableListOf<Transform3DKeyframe>()
        if (kfsArr != null) {
            for (i in 0 until kfsArr.length()) {
                val ko = kfsArr.optJSONObject(i) ?: continue
                kfs.add(
                    Transform3DKeyframe(
                        timeMs = ko.optLong("t", 0L).coerceAtLeast(0L),
                        posX = ko.optDouble("px", 0.0).toFloat().coerceIn(-1.5f, 1.5f),
                        posY = ko.optDouble("py", 0.0).toFloat().coerceIn(-1.5f, 1.5f),
                        posZ = ko.optDouble("pz", 0.0).toFloat().coerceIn(-2.0f, 1.2f),
                        rotX = ko.optDouble("rx", 0.0).toFloat().coerceIn(-180f, 180f),
                        rotY = ko.optDouble("ry", 0.0).toFloat().coerceIn(-180f, 180f),
                        rotZ = ko.optDouble("rz", 0.0).toFloat().coerceIn(-180f, 180f),
                        scaleX = ko.optDouble("sx", 1.0).toFloat().coerceIn(0.1f, 4f),
                        scaleY = ko.optDouble("sy", 1.0).toFloat().coerceIn(0.1f, 4f),
                        easing = CubicBezierEasing(
                            x1 = ko.optDouble("x1", 0.42).toFloat().coerceIn(0.01f, 0.99f),
                            y1 = ko.optDouble("y1", 0.0).toFloat().coerceIn(-1f, 2f),
                            x2 = ko.optDouble("x2", 0.58).toFloat().coerceIn(0.01f, 0.99f),
                            y2 = ko.optDouble("y2", 1.0).toFloat().coerceIn(-1f, 2f),
                            presetName = ko.optString("enm", "Ease In-Out")
                        )
                    )
                )
            }
        }
        return Transform3DConfig(
            enabled = obj.optBoolean("en", false),
            posX = obj.optDouble("px", 0.0).toFloat().coerceIn(-1.5f, 1.5f),
            posY = obj.optDouble("py", 0.0).toFloat().coerceIn(-1.5f, 1.5f),
            posZ = obj.optDouble("pz", 0.0).toFloat().coerceIn(-2.0f, 1.2f),
            rotX = obj.optDouble("rx", 0.0).toFloat().coerceIn(-180f, 180f),
            rotY = obj.optDouble("ry", 0.0).toFloat().coerceIn(-180f, 180f),
            rotZ = obj.optDouble("rz", 0.0).toFloat().coerceIn(-180f, 180f),
            scaleX = obj.optDouble("sx", 1.0).toFloat().coerceIn(0.1f, 4f),
            scaleY = obj.optDouble("sy", 1.0).toFloat().coerceIn(0.1f, 4f),
            anchorX = obj.optDouble("ax", 0.0).toFloat().coerceIn(-0.5f, 0.5f),
            anchorY = obj.optDouble("ay", 0.0).toFloat().coerceIn(-0.5f, 0.5f),
            perspectiveFov = obj.optDouble("fov", 50.0).toFloat().coerceIn(25f, 110f),
            parentLayerId = obj.optString("pid", "").takeIf { it.isNotBlank() },
            defaultEasing = defaultEasing,
            keyframes = kfs.sortedBy { it.timeMs }
        )
    }

    private fun encodeNullObjects(nulls: List<NullObjectLayer>): JSONArray = JSONArray().apply {
        nulls.forEach { n ->
            put(JSONObject().apply {
                put("id", n.id)
                put("name", n.name)
                put("t3d", encodeTransform3D(n.transform3D))
            })
        }
    }

    private fun decodeNullObjects(array: JSONArray?): List<NullObjectLayer> {
        if (array == null) return emptyList()
        val out = ArrayList<NullObjectLayer>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            out.add(
                NullObjectLayer(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.optString("name", "Null ${i + 1}"),
                    transform3D = decodeTransform3D(obj.optJSONObject("t3d"))
                )
            )
        }
        return out
    }

    private fun encodeTrackKeyframes(kfs: List<ObjectTrackKeyframe>): JSONArray = JSONArray().apply {
        kfs.forEach { k ->
            put(JSONObject().apply {
                put("t", k.timeMs)
                put("x", k.x.toDouble())
                put("y", k.y.toDouble())
                put("s", k.scale.toDouble())
            })
        }
    }

    private fun decodeTrackKeyframes(arr: JSONArray?): List<ObjectTrackKeyframe> {
        if (arr == null) return emptyList()
        val out = ArrayList<ObjectTrackKeyframe>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                ObjectTrackKeyframe(
                    timeMs = o.optLong("t", 0L).coerceAtLeast(0L),
                    x = o.optDouble("x", 0.0).toFloat().coerceIn(-1f, 1f),
                    y = o.optDouble("y", 0.0).toFloat().coerceIn(-1f, 1f),
                    scale = o.optDouble("s", 1.0).toFloat().coerceIn(0.25f, 3f)
                )
            )
        }
        return out.sortedBy { it.timeMs }
    }

    private fun encodeAutoReframe(r: AutoReframeConfig): JSONObject = JSONObject().apply {
        put("en", r.enabled)
        put("ratio", r.targetRatio.id)
        put("sm", r.smoothing.toDouble())
        put("zp", r.zoomPadding.toDouble())
        if (r.keyframes.isNotEmpty()) put("kfs", encodeTrackKeyframes(r.keyframes))
    }

    private fun decodeAutoReframe(obj: JSONObject?): AutoReframeConfig {
        if (obj == null) return AutoReframeConfig()
        return AutoReframeConfig(
            enabled = obj.optBoolean("en", false),
            targetRatio = AspectRatioOption.entries.find { it.id == obj.optString("ratio") }
                ?: AspectRatioOption.RATIO_9_16,
            smoothing = obj.optDouble("sm", 0.72).toFloat().coerceIn(0f, 1f),
            zoomPadding = obj.optDouble("zp", 1.08).toFloat().coerceIn(1f, 1.8f),
            keyframes = decodeTrackKeyframes(obj.optJSONArray("kfs"))
        )
    }

    private fun encodeObjectTrack(o: ObjectTrackConfig): JSONObject = JSONObject().apply {
        put("en", o.enabled)
        put("lbl", o.targetLabel)
        put("ax", o.anchorX.toDouble())
        put("ay", o.anchorY.toDouble())
        put("bs", o.boxSize.toDouble())
        put("at", o.attachmentType.id)
        if (!o.attachedLayerId.isNullOrBlank()) put("aid", o.attachedLayerId)
        if (o.keyframes.isNotEmpty()) put("kfs", encodeTrackKeyframes(o.keyframes))
    }

    private fun decodeObjectTrack(obj: JSONObject?): ObjectTrackConfig {
        if (obj == null) return ObjectTrackConfig()
        return ObjectTrackConfig(
            enabled = obj.optBoolean("en", false),
            targetLabel = obj.optString("lbl", "Subject 1"),
            anchorX = obj.optDouble("ax", 0.0).toFloat().coerceIn(-0.9f, 0.9f),
            anchorY = obj.optDouble("ay", 0.0).toFloat().coerceIn(-0.9f, 0.9f),
            boxSize = obj.optDouble("bs", 0.24).toFloat().coerceIn(0.08f, 0.7f),
            attachmentType = TrackedAttachmentType.entries.find { it.id == obj.optString("at") }
                ?: TrackedAttachmentType.NONE,
            attachedLayerId = obj.optString("aid", "").takeIf { it.isNotBlank() },
            keyframes = decodeTrackKeyframes(obj.optJSONArray("kfs"))
        )
    }

    private fun encodeAdjustmentLayers(items: List<AdjustmentLayerClip>): JSONArray = JSONArray().apply {
        items.forEachIndexed { idx, a ->
            put(JSONObject().apply {
                put("id", a.id)
                put("lbl", a.label)
                put("st", a.startTimeMs)
                put("dur", a.durationMs)
                put("ord", idx)
                put("flt", a.filterPreset.id)
                put("fi", a.filterIntensity.toDouble())
                put("ex", a.exposure.toDouble())
                put("co", a.contrast.toDouble())
                put("sa", a.saturation.toDouble())
                put("wa", a.warmth.toDouble())
                put("vg", a.vignette.toDouble())
                put("op", a.opacity.toDouble())
                put("hid", a.isHidden)
                put("lck", a.isLocked)
            })
        }
    }

    private fun decodeAdjustmentLayers(arr: JSONArray?): List<AdjustmentLayerClip> {
        if (arr == null) return emptyList()
        val out = ArrayList<AdjustmentLayerClip>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                AdjustmentLayerClip(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    label = o.optString("lbl", "Adjustment ${i + 1}"),
                    startTimeMs = o.optLong("st", 0L).coerceAtLeast(0L),
                    durationMs = o.optLong("dur", 5_000L).coerceAtLeast(400L),
                    orderIndex = o.optInt("ord", i),
                    filterPreset = ColorFilterPreset.entries.find { it.id == o.optString("flt") }
                        ?: ColorFilterPreset.CINEMATIC,
                    filterIntensity = o.optDouble("fi", 0.75).toFloat().coerceIn(0f, 1f),
                    exposure = o.optDouble("ex", 0.0).toFloat().coerceIn(-1f, 1f),
                    contrast = o.optDouble("co", 0.0).toFloat().coerceIn(-1f, 1f),
                    saturation = o.optDouble("sa", 0.0).toFloat().coerceIn(-1f, 1f),
                    warmth = o.optDouble("wa", 0.0).toFloat().coerceIn(-1f, 1f),
                    vignette = o.optDouble("vg", 0.0).toFloat().coerceIn(0f, 1f),
                    opacity = o.optDouble("op", 1.0).toFloat().coerceIn(0f, 1f),
                    isHidden = o.optBoolean("hid", false),
                    isLocked = o.optBoolean("lck", false)
                )
            )
        }
        return out.sortedBy { it.orderIndex }
    }

    private fun encodeCompoundGroups(items: List<CompoundClipGroup>): JSONArray = JSONArray().apply {
        items.forEach { g ->
            put(JSONObject().apply {
                put("id", g.id)
                put("lbl", g.label)
                put("ids", JSONArray(g.clipIds))
                put("ts", g.createdAtMs)
            })
        }
    }

    private fun decodeCompoundGroups(arr: JSONArray?): List<CompoundClipGroup> {
        if (arr == null) return emptyList()
        val out = ArrayList<CompoundClipGroup>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val idsArr = o.optJSONArray("ids")
            val clipIds = buildList {
                if (idsArr != null) {
                    for (k in 0 until idsArr.length()) {
                        val id = idsArr.optString(k, "")
                        if (id.isNotBlank()) add(id)
                    }
                }
            }
            if (clipIds.isNotEmpty()) {
                out.add(
                    CompoundClipGroup(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        label = o.optString("lbl", "Compound ${i + 1}"),
                        clipIds = clipIds,
                        createdAtMs = o.optLong("ts", System.currentTimeMillis())
                    )
                )
            }
        }
        return out
    }

    private fun encodeExtraAudioTracks(items: List<AdditionalAudioTrack>): JSONArray = JSONArray().apply {
        items.forEachIndexed { idx, t ->
            put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("uri", t.uriString)
                put("st", t.startOffsetMs)
                put("dur", t.durationMs)
                put("vol", t.volume.toDouble())
                put("mut", t.isMuted)
                put("vo", t.isVoiceover)
                put("ord", idx)
                if (t.fadeInMs > 0L) put("fi", t.fadeInMs)
                if (t.fadeOutMs > 0L) put("fo", t.fadeOutMs)
                if (t.volumeKeyframes.isNotEmpty()) put("vkf", AudioVolumeEnvelope.serialize(t.volumeKeyframes))
                if (t.isSolo) put("solo", true)
                if (t.isLocked) put("lck", true)
            })
        }
    }

    private fun decodeExtraAudioTracks(arr: JSONArray?): List<AdditionalAudioTrack> {
        if (arr == null) return emptyList()
        val out = ArrayList<AdditionalAudioTrack>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val uri = o.optString("uri", "")
            if (uri.isBlank()) continue
            out.add(
                AdditionalAudioTrack(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    title = o.optString("title", "Audio Track ${i + 2}"),
                    uriString = uri,
                    startOffsetMs = o.optLong("st", 0L).coerceAtLeast(0L),
                    durationMs = o.optLong("dur", 4_000L).coerceAtLeast(250L),
                    volume = o.optDouble("vol", 0.85).toFloat().coerceIn(0f, 1.5f),
                    isMuted = o.optBoolean("mut", false),
                    isVoiceover = o.optBoolean("vo", false),
                    orderIndex = o.optInt("ord", i),
                    fadeInMs = o.optLong("fi", 0L).coerceIn(0L, 5_000L),
                    fadeOutMs = o.optLong("fo", 0L).coerceIn(0L, 5_000L),
                    volumeKeyframes = AudioVolumeEnvelope.deserialize(o.optString("vkf", "")),
                    isSolo = o.optBoolean("solo", false),
                    isLocked = o.optBoolean("lck", false)
                )
            )
        }
        return out.sortedBy { it.orderIndex }
    }

    private fun encodeCustomFonts(items: List<CustomFontEntry>): JSONArray = JSONArray().apply {
        items.forEach { f ->
            put(JSONObject().apply {
                put("id", f.id)
                put("name", f.displayName)
                put("path", f.filePath)
            })
        }
    }

    private fun decodeCustomFonts(arr: JSONArray?): List<CustomFontEntry> {
        if (arr == null) return emptyList()
        val out = ArrayList<CustomFontEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val path = o.optString("path", "")
            if (path.isBlank()) continue
            out.add(
                CustomFontEntry(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    displayName = o.optString("name", "Custom Font ${i + 1}"),
                    filePath = path
                )
            )
        }
        return out
    }

    private fun encodeBrandWatermark(wm: BrandWatermarkConfig): JSONObject = JSONObject().apply {
        put("en", wm.enabled)
        put("bn", wm.brandName)
        put("ht", wm.handleText)
        if (!wm.logoUriString.isNullOrBlank()) put("logo", wm.logoUriString)
        put("lsc", wm.logoScale.toDouble())
        put("pc", wm.primaryColorHex)
        put("ac", wm.accentColorHex)
        put("cr", wm.corner.id)
        put("op", wm.opacity.toDouble())
        put("sc", wm.scale.toDouble())
    }

    private fun decodeBrandWatermark(obj: JSONObject?): BrandWatermarkConfig {
        if (obj == null) return BrandWatermarkConfig()
        return BrandWatermarkConfig(
            enabled = obj.optBoolean("en", false),
            brandName = obj.optString("bn", "Create Edit Studio"),
            handleText = obj.optString("ht", ""),
            logoUriString = obj.optString("logo", "").takeIf { it.isNotBlank() },
            logoScale = obj.optDouble("lsc", 1.0).toFloat().coerceIn(0.5f, 2.0f),
            primaryColorHex = obj.optLong("pc", 0xFF00E5FFL),
            accentColorHex = obj.optLong("ac", 0xFFA855F7L),
            corner = WatermarkCorner.entries.find { it.id == obj.optString("cr") }
                ?: WatermarkCorner.BOTTOM_RIGHT,
            opacity = obj.optDouble("op", 0.85).toFloat().coerceIn(0.1f, 1f),
            scale = obj.optDouble("sc", 1.0).toFloat().coerceIn(0.5f, 1.8f)
        )
    }

    private fun encodeVoiceFx(v: ClipVoiceFxConfig): JSONObject = JSONObject().apply {
        put("ve", v.voiceEffect.id)
        put("ei", v.effectIntensity.toDouble())
        put("iso", v.isolationMode.id)
        put("fm", v.formantShift.toDouble())
        put("pitchSt", v.pitchSemitones.toDouble())
        if (v.audioReversed) put("rev", true)
        if (!v.reversedAudioUriString.isNullOrBlank()) put("revUri", v.reversedAudioUriString)
    }

    private fun decodeVoiceFx(obj: JSONObject?): ClipVoiceFxConfig {
        if (obj == null) return ClipVoiceFxConfig()
        return ClipVoiceFxConfig(
            voiceEffect = VoiceEffectPreset.entries.find { it.id == obj.optString("ve") } ?: VoiceEffectPreset.ORIGINAL,
            effectIntensity = obj.optDouble("ei", 0.75).toFloat().coerceIn(0f, 1f),
            isolationMode = AudioIsolationMode.entries.find { it.id == obj.optString("iso") } ?: AudioIsolationMode.OFF,
            formantShift = obj.optDouble("fm", 0.0).toFloat().coerceIn(-1f, 1f),
            pitchSemitones = obj.optDouble("pitchSt", 0.0).toFloat().coerceIn(-12f, 12f),
            audioReversed = obj.optBoolean("rev", false),
            reversedAudioUriString = obj.optString("revUri", "").takeIf { it.isNotBlank() }
        )
    }

    private fun encodeVectorShapes(items: List<VectorTrimShapeItem>): JSONArray = JSONArray().apply {
        items.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("k", s.kind.id)
                put("cx", s.centerX.toDouble())
                put("cy", s.centerY.toDouble())
                put("sz", s.size.toDouble())
                put("col", s.colorHex)
                put("sw", s.strokeWidthDp.toDouble())
                put("ts", s.trimStart.toDouble())
                put("te", s.trimEnd.toDouble())
                put("ad", s.animateDrawOn)
                put("st", s.startTimeMs)
                put("dur", s.durationMs)
                put("ddur", s.drawDurationMs)
                put("rot", s.rotationDegrees.toDouble())
            })
        }
    }

    private fun decodeVectorShapes(arr: JSONArray?): List<VectorTrimShapeItem> {
        if (arr == null) return emptyList()
        val out = ArrayList<VectorTrimShapeItem>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                VectorTrimShapeItem(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    kind = VectorShapeKind.entries.find { it.id == o.optString("k") } ?: VectorShapeKind.CIRCLE,
                    centerX = o.optDouble("cx", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                    centerY = o.optDouble("cy", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                    size = o.optDouble("sz", 0.24).toFloat().coerceIn(0.06f, 0.85f),
                    colorHex = o.optLong("col", 0xFF00E5FFL),
                    strokeWidthDp = o.optDouble("sw", 6.0).toFloat().coerceIn(2f, 24f),
                    trimStart = o.optDouble("ts", 0.0).toFloat().coerceIn(0f, 1f),
                    trimEnd = o.optDouble("te", 1.0).toFloat().coerceIn(0f, 1f),
                    animateDrawOn = o.optBoolean("ad", true),
                    startTimeMs = o.optLong("st", 0L).coerceAtLeast(0L),
                    durationMs = o.optLong("dur", 6_000L).coerceAtLeast(300L),
                    drawDurationMs = o.optLong("ddur", 950L).coerceAtLeast(150L),
                    rotationDegrees = o.optDouble("rot", 0.0).toFloat().coerceIn(-180f, 180f)
                )
            )
        }
        return out
    }

    private fun encodeCamera3D(c: Camera3DConfig): JSONObject = JSONObject().apply {
        put("en", c.enabled)
        put("px", c.panX.toDouble())
        put("py", c.panY.toDouble())
        put("pz", c.panZ.toDouble())
        put("tx", c.tiltXDeg.toDouble())
        put("oy", c.orbitYDeg.toDouble())
        put("rz", c.rollZDeg.toDouble())
        put("fz", c.focalDistanceZ.toDouble())
        put("ab", c.apertureBlur.toDouble())
        put("fl", c.focalLengthMm.toDouble())
        put("op", c.orbitPath.id)
        put("os", c.orbitSpeed.toDouble())
        put("or", c.orbitRadius.toDouble())
        if (c.keyframes.isNotEmpty()) {
            put("kf", JSONArray().apply {
                c.keyframes.forEach { k ->
                    put(JSONObject().apply {
                        put("id", k.id)
                        put("t", k.timeMs)
                        put("px", k.panX.toDouble())
                        put("py", k.panY.toDouble())
                        put("pz", k.panZ.toDouble())
                        put("tx", k.tiltXDeg.toDouble())
                        put("oy", k.orbitYDeg.toDouble())
                        put("rz", k.rollZDeg.toDouble())
                        put("fl", k.focalLengthMm.toDouble())
                        put("fz", k.focalDistanceZ.toDouble())
                        put("ab", k.apertureBlur.toDouble())
                    })
                }
            })
        }
    }

    private fun decodeCamera3D(o: JSONObject?): Camera3DConfig {
        if (o == null) return Camera3DConfig()
        val kfArr = o.optJSONArray("kf")
        val kfs = if (kfArr == null) emptyList() else buildList {
            for (i in 0 until kfArr.length()) {
                val ko = kfArr.optJSONObject(i) ?: continue
                add(
                    Camera3DKeyframe(
                        id = ko.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        timeMs = ko.optLong("t", 0L).coerceAtLeast(0L),
                        panX = ko.optDouble("px", 0.0).toFloat().coerceIn(-1.5f, 1.5f),
                        panY = ko.optDouble("py", 0.0).toFloat().coerceIn(-1.5f, 1.5f),
                        panZ = ko.optDouble("pz", 0.0).toFloat().coerceIn(-1.5f, 1.2f),
                        tiltXDeg = ko.optDouble("tx", 0.0).toFloat().coerceIn(-60f, 60f),
                        orbitYDeg = ko.optDouble("oy", 0.0).toFloat().coerceIn(-90f, 90f),
                        rollZDeg = ko.optDouble("rz", 0.0).toFloat().coerceIn(-90f, 90f),
                        focalLengthMm = ko.optDouble("fl", 35.0).toFloat().coerceIn(16f, 135f),
                        focalDistanceZ = ko.optDouble("fz", 0.0).toFloat().coerceIn(-1.5f, 1.0f),
                        apertureBlur = ko.optDouble("ab", 0.0).toFloat().coerceIn(0f, 1f)
                    )
                )
            }
        }
        val orbitId = o.optString("op", CameraOrbitPath.NONE.id)
        val orbit = CameraOrbitPath.entries.find { it.id == orbitId } ?: CameraOrbitPath.NONE
        return Camera3DConfig(
            enabled = o.optBoolean("en", false),
            panX = o.optDouble("px", 0.0).toFloat().coerceIn(-1.5f, 1.5f),
            panY = o.optDouble("py", 0.0).toFloat().coerceIn(-1.5f, 1.5f),
            panZ = o.optDouble("pz", 0.0).toFloat().coerceIn(-1.5f, 1.2f),
            tiltXDeg = o.optDouble("tx", 0.0).toFloat().coerceIn(-60f, 60f),
            orbitYDeg = o.optDouble("oy", 0.0).toFloat().coerceIn(-90f, 90f),
            rollZDeg = o.optDouble("rz", 0.0).toFloat().coerceIn(-90f, 90f),
            focalDistanceZ = o.optDouble("fz", 0.0).toFloat().coerceIn(-1.5f, 1.0f),
            apertureBlur = o.optDouble("ab", 0.0).toFloat().coerceIn(0f, 1f),
            focalLengthMm = o.optDouble("fl", 35.0).toFloat().coerceIn(16f, 135f),
            orbitPath = orbit,
            orbitSpeed = o.optDouble("os", 0.45).toFloat().coerceIn(0.05f, 2.5f),
            orbitRadius = o.optDouble("or", 0.40).toFloat().coerceIn(0.05f, 1.0f),
            keyframes = kfs.sortedBy { it.timeMs }
        )
    }

    private fun encodeModels3D(items: List<Obj3DLayerItem>): JSONArray = JSONArray().apply {
        items.forEach { m ->
            put(JSONObject().apply {
                put("id", m.id)
                put("nm", m.displayName)
                if (m.builtInProp != null) put("bp", m.builtInProp.id)
                if (!m.objUriString.isNullOrBlank()) put("uri", m.objUriString)
                put("mat", m.materialStyle.id)
                put("col", m.tintColorHex)
                put("px", m.posX.toDouble())
                put("py", m.posY.toDouble())
                put("sc", m.scale.toDouble())
                put("rx", m.rotXDeg.toDouble())
                put("ry", m.rotYDeg.toDouble())
                put("rz", m.rotZDeg.toDouble())
                put("sx", m.spinSpeedX.toDouble())
                put("sy", m.spinSpeedY.toDouble())
                put("op", m.opacity.toDouble())
                put("st", m.startTimeMs)
                put("dur", m.durationMs)
                put("hid", m.isHidden)
            })
        }
    }

    private fun decodeModels3D(arr: JSONArray?): List<Obj3DLayerItem> {
        if (arr == null) return emptyList()
        val out = ArrayList<Obj3DLayerItem>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val bpId = o.optString("bp", "")
            val builtIn = BuiltIn3DProp.entries.find { it.id == bpId }
            val uriStr = o.optString("uri", "").takeIf { it.isNotBlank() }
            if (builtIn == null && uriStr == null) continue
            out.add(
                Obj3DLayerItem(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    displayName = o.optString("nm", builtIn?.label ?: "3D Model"),
                    builtInProp = builtIn,
                    objUriString = uriStr,
                    materialStyle = Material3DStyle.entries.find { it.id == o.optString("mat") }
                        ?: Material3DStyle.METALLIC,
                    tintColorHex = o.optLong("col", 0xFF00E5FFL),
                    posX = o.optDouble("px", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                    posY = o.optDouble("py", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                    scale = o.optDouble("sc", 0.85).toFloat().coerceIn(0.2f, 2.8f),
                    rotXDeg = o.optDouble("rx", 22.0).toFloat().coerceIn(-180f, 180f),
                    rotYDeg = o.optDouble("ry", -28.0).toFloat().coerceIn(-180f, 180f),
                    rotZDeg = o.optDouble("rz", 0.0).toFloat().coerceIn(-180f, 180f),
                    spinSpeedX = o.optDouble("sx", 0.0).toFloat().coerceIn(-2f, 2f),
                    spinSpeedY = o.optDouble("sy", 0.65).toFloat().coerceIn(-2f, 2f),
                    opacity = o.optDouble("op", 1.0).toFloat().coerceIn(0.05f, 1f),
                    startTimeMs = o.optLong("st", 0L).coerceAtLeast(0L),
                    durationMs = o.optLong("dur", 8_000L).coerceAtLeast(400L),
                    isHidden = o.optBoolean("hid", false)
                )
            )
        }
        return out
    }

    private fun encodeProUltraEffects(pu: ProUltraClipEffects): JSONObject = JSONObject().apply {
        val pv = pu.particleVfx
        if (pv.isActive) {
            put("pv", JSONObject().apply {
                put("pt", pv.particleType.id)
                put("pi", pv.particleIntensity.toDouble())
                put("ps", pv.particleSpeed.toDouble())
                put("wt", pv.warpType.id)
                put("ws", pv.warpStrength.toDouble())
                put("pmf", pv.penMaskFeather.toDouble())
                put("pmi", pv.penMaskInvert)
                if (pv.penMaskPoints.isNotEmpty()) {
                    put("pmp", JSONArray().apply {
                        pv.penMaskPoints.forEach { pt ->
                            put(JSONArray().apply {
                                put(pt.x.toDouble())
                                put(pt.y.toDouble())
                            })
                        }
                    })
                }
            })
        }
        val fb = pu.faceBeauty
        if (fb.isActive) {
            put("fb", JSONObject().apply {
                put("ss", fb.skinSmooth.toDouble())
                put("fs", fb.faceSlim.toDouble())
                put("eb", fb.eyeBrighten.toDouble())
                put("tw", fb.teethWhiten.toDouble())
                put("lt", fb.lipTint.toDouble())
                put("be", fb.bodyElongate.toDouble())
            })
        }
        val cg = pu.collageLayout
        if (cg.isActive) {
            put("cg", JSONObject().apply {
                put("m", cg.mode.id)
                put("bw", cg.borderWidth.toDouble())
                put("bc", cg.borderColorHex)
            })
        }
        val av = pu.audioVisualizer
        if (av.isActive) {
            put("av", JSONObject().apply {
                put("st", av.style.id)
                put("c1", av.colorHex)
                put("c2", av.accentColorHex)
                put("sn", av.sensitivity.toDouble())
                put("yp", av.verticalPosition.toDouble())
            })
        }
        val bz = pu.customGraph
        if (bz != CustomBezierGraph()) {
            put("bez", JSONObject().apply {
                put("p1x", bz.p1x.toDouble())
                put("p1y", bz.p1y.toDouble())
                put("p2x", bz.p2x.toDouble())
                put("p2y", bz.p2y.toDouble())
                put("nm", bz.presetName)
            })
        }
        val eq = pu.audioEqTenBand
        if (eq.isActive || eq.presetName != "Flat") {
            put("eq", JSONObject().apply {
                put("en", eq.enabled)
                put("nm", eq.presetName)
                put("db", JSONArray().apply {
                    eq.bandsDb.forEach { put(it.toDouble()) }
                })
                put("lcut", eq.lCutOffsetMs)
            })
        }
        val br = pu.beatReactive
        if (br.isActive) {
            put("br", JSONObject().apply {
                put("m", br.mode.id)
                put("sn", br.sensitivity.toDouble())
                put("th", br.threshold.toDouble())
                put("c", br.accentColorHex)
                put("fl", br.beatFlashAmount.toDouble())
            })
        }
    }

    private fun decodeProUltraEffects(obj: JSONObject?): ProUltraClipEffects {
        if (obj == null) return ProUltraClipEffects()
        val pv = obj.optJSONObject("pv")?.let { o ->
            val ptsArr = o.optJSONArray("pmp")
            val pts = buildList {
                if (ptsArr != null) {
                    for (k in 0 until ptsArr.length()) {
                        val pair = ptsArr.optJSONArray(k) ?: continue
                        if (pair.length() >= 2) {
                            add(
                                NormalizedPoint(
                                    x = pair.optDouble(0, 0.5).toFloat().coerceIn(0f, 1f),
                                    y = pair.optDouble(1, 0.5).toFloat().coerceIn(0f, 1f)
                                )
                            )
                        }
                    }
                }
            }
            ParticleAndNodeVfxConfig(
                particleType = ParticleVfxType.entries.find { it.id == o.optString("pt") } ?: ParticleVfxType.NONE,
                particleIntensity = o.optDouble("pi", 0.65).toFloat().coerceIn(0f, 1f),
                particleSpeed = o.optDouble("ps", 1.0).toFloat().coerceIn(0.2f, 3f),
                warpType = WarpVfxType.entries.find { it.id == o.optString("wt") } ?: WarpVfxType.NONE,
                warpStrength = o.optDouble("ws", 0.45).toFloat().coerceIn(0f, 1f),
                penMaskPoints = pts,
                penMaskFeather = o.optDouble("pmf", 0.04).toFloat().coerceIn(0.005f, 0.25f),
                penMaskInvert = o.optBoolean("pmi", false)
            )
        } ?: ParticleAndNodeVfxConfig()

        val fb = obj.optJSONObject("fb")?.let { o ->
            FaceBeautyProConfig(
                skinSmooth = o.optDouble("ss", 0.0).toFloat().coerceIn(0f, 1f),
                faceSlim = o.optDouble("fs", 0.0).toFloat().coerceIn(0f, 1f),
                eyeBrighten = o.optDouble("eb", 0.0).toFloat().coerceIn(0f, 1f),
                teethWhiten = o.optDouble("tw", 0.0).toFloat().coerceIn(0f, 1f),
                lipTint = o.optDouble("lt", 0.0).toFloat().coerceIn(0f, 1f),
                bodyElongate = o.optDouble("be", 0.0).toFloat().coerceIn(0f, 1f)
            )
        } ?: FaceBeautyProConfig()

        val cg = obj.optJSONObject("cg")?.let { o ->
            CollageLayoutConfig(
                mode = CollageLayoutMode.entries.find { it.id == o.optString("m") } ?: CollageLayoutMode.SINGLE,
                borderWidth = o.optDouble("bw", 0.014).toFloat().coerceIn(0f, 0.05f),
                borderColorHex = o.optLong("bc", 0xFFFFFFFFL)
            )
        } ?: CollageLayoutConfig()

        val av = obj.optJSONObject("av")?.let { o ->
            AudioVisualizerConfig(
                style = AudioVisualizerStyle.entries.find { it.id == o.optString("st") } ?: AudioVisualizerStyle.NONE,
                colorHex = o.optLong("c1", 0xFF00E5FFL),
                accentColorHex = o.optLong("c2", 0xFFA855F7L),
                sensitivity = o.optDouble("sn", 0.75).toFloat().coerceIn(0.1f, 1.5f),
                verticalPosition = o.optDouble("yp", 0.84).toFloat().coerceIn(0.1f, 0.95f)
            )
        } ?: AudioVisualizerConfig()

        val bez = obj.optJSONObject("bez")?.let { o ->
            CustomBezierGraph(
                p1x = o.optDouble("p1x", 0.25).toFloat().coerceIn(0.01f, 0.99f),
                p1y = o.optDouble("p1y", 0.10).toFloat().coerceIn(-0.5f, 1.5f),
                p2x = o.optDouble("p2x", 0.25).toFloat().coerceIn(0.01f, 0.99f),
                p2y = o.optDouble("p2y", 1.00).toFloat().coerceIn(-0.5f, 1.5f),
                presetName = o.optString("nm", "Custom")
            )
        } ?: CustomBezierGraph()

        val eq = obj.optJSONObject("eq")?.let { o ->
            val dbArr = o.optJSONArray("db")
            val bands = MutableList(10) { idx ->
                dbArr?.optDouble(idx, 0.0)?.toFloat()?.coerceIn(-12f, 12f) ?: 0f
            }
            AudioEqTenBandConfig(
                enabled = o.optBoolean("en", false),
                presetName = o.optString("nm", "Flat"),
                bandsDb = bands,
                lCutOffsetMs = o.optLong("lcut", 0L).coerceIn(-2500L, 2500L)
            )
        } ?: AudioEqTenBandConfig()

        val br = obj.optJSONObject("br")?.let { o ->
            BeatReactiveVfxConfig(
                mode = BeatReactiveMode.entries.find { it.id == o.optString("m") } ?: BeatReactiveMode.NONE,
                sensitivity = o.optDouble("sn", 0.80).toFloat().coerceIn(0.1f, 1.5f),
                threshold = o.optDouble("th", 0.48).toFloat().coerceIn(0.15f, 0.90f),
                accentColorHex = o.optLong("c", 0xFF00E5FFL),
                beatFlashAmount = o.optDouble("fl", 0.35).toFloat().coerceIn(0f, 1f)
            )
        } ?: BeatReactiveVfxConfig()

        return ProUltraClipEffects(
            particleVfx = pv,
            faceBeauty = fb,
            collageLayout = cg,
            audioVisualizer = av,
            customGraph = bez,
            audioEqTenBand = eq,
            beatReactive = br
        )
    }
}
