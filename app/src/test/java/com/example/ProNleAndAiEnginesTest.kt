package com.example

import com.example.ai.AiStudioEngine
import com.example.ai.AiSuperAssistantEngine
import com.example.ai.AssistantOperatingMode
import com.example.ai.ProsodySegment
import com.example.ai.ScriptProsodyParser
import com.example.ai.TtsEmotion
import com.example.ai.VoiceChangerParams
import com.example.ai.VoiceChangerPreset
import com.example.media.EvaluatedTransform
import com.example.media.ProPerformanceEngine
import com.example.media.TransformKeyframeEngine
import com.example.model.ClipSegment
import com.example.model.KeyframeEasingGraph
import com.example.model.TextOverlayItem
import com.example.model.TransformKeyframe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class ProNleAndAiEnginesTest {

    @Test
    fun scriptProsodyParser_parsesEmotionsPausesBreathsAndCaps() {
        val script = "[excited] WELCOME BACK everyone! [pause 1.5s] [whisper] Listen closely [breath] to this."
        val segments = ScriptProsodyParser.parse(script)

        assertTrue(segments.any { it is ProsodySegment.Speech && it.emotion == TtsEmotion.EXCITED && it.emphasisBoost > 1.0f })
        assertTrue(segments.any { it is ProsodySegment.Pause && it.durationMs == 1500L })
        assertTrue(segments.any { it is ProsodySegment.Speech && it.emotion == TtsEmotion.WHISPER })
        assertTrue(segments.any { it is ProsodySegment.Breath && it.durationMs > 0L })
    }

    @Test
    fun voiceChangerPcm_appliesPitchShiftAndClampsCleanly() {
        val sampleRate = 48_000
        val input = FloatArray(4800) { i ->
            (0.6f * sin(2.0 * PI * 220.0 * i / sampleRate)).toFloat()
        }
        val preset = VoiceChangerPreset.DEEP_NARRATOR
        val params = VoiceChangerParams(
            pitchSemitones = preset.pitchSemitones,
            lowDb = preset.lowDb,
            midDb = preset.midDb,
            highDb = preset.highDb,
            reverbMix = preset.reverbMix,
            drive = preset.drive,
            clarity = preset.clarity,
            dryWet = preset.dryWet
        )
        val processed = AiStudioEngine.processVoiceChangerPcm(input, sampleRate, params)

        assertTrue("Down-pitched audio should lengthen sample buffer", processed.size > input.size)
        var maxAmp = 0f
        for (sample in processed) {
            assertTrue("Sample must be finite", sample.isFinite())
            assertTrue("Sample must stay clamped within [-1, 1]", sample in -1.0f..1.0f)
            if (abs(sample) > maxAmp) maxAmp = abs(sample)
        }
        assertTrue("Processed audio must retain audible signal energy", maxAmp > 0.1f)
    }

    @Test
    fun superAssistant_autoRoutesModesAndEnforcesMediaGenExclusion() {
        assertEquals(
            AssistantOperatingMode.CODER,
            AiSuperAssistantEngine.classifyMode("Write a Kotlin coroutine function to debounce search")
        )
        assertEquals(
            AssistantOperatingMode.ANALYST,
            AiSuperAssistantEngine.classifyMode("What is in this frame?", hasImageAttachment = true)
        )
        assertEquals(
            AssistantOperatingMode.RESEARCH,
            AiSuperAssistantEngine.classifyMode("Compare H.264 vs HEVC bitrate efficiency and explain why")
        )
        assertEquals(
            AssistantOperatingMode.CREATIVE,
            AiSuperAssistantEngine.classifyMode("Write a viral 30 second reel hook in Hinglish")
        )

        // Strict media generation exclusion
        assertTrue(AiSuperAssistantEngine.isMediaGenerationRequest("Generate an image of a neon cyberpunk city"))
        assertTrue(AiSuperAssistantEngine.isMediaGenerationRequest("Create a video of a spaceship launching"))
        assertTrue(AiSuperAssistantEngine.isMediaGenerationRequest("Make AI voiceover audio for this line"))

        // Script writing / prompt brainstorming MUST be allowed
        assertFalse(AiSuperAssistantEngine.isMediaGenerationRequest("Write a YouTube video script about camera lenses"))
        assertFalse(AiSuperAssistantEngine.isMediaGenerationRequest("Give me 5 image prompt ideas for thumbnails"))
    }

    @Test
    fun clipSegment_previewPlaybackUri_usesProxyOnlyForPreviewAndNeverForExport() {
        val clip = ClipSegment(
            uriString = "file:///storage/full_res_4k.mp4",
            displayName = "4K Clip",
            sourceDurationMs = 10_000L,
            proxyUriString = "file:///cache/proxy_480p.mp4"
        )
        assertEquals("file:///cache/proxy_480p.mp4", clip.previewPlaybackUri(preferProxy = true))
        assertEquals("file:///storage/full_res_4k.mp4", clip.previewPlaybackUri(preferProxy = false))

        val noProxyClip = ClipSegment(
            uriString = "file:///storage/clip.mp4",
            displayName = "Normal Clip",
            sourceDurationMs = 5_000L,
            proxyUriString = null
        )
        assertEquals("file:///storage/clip.mp4", noProxyClip.previewPlaybackUri(preferProxy = true))
    }

    @Test
    fun textOverlayKeyframes_interpolatePanZoomRotationAndOpacity() {
        val item = TextOverlayItem(
            text = "CREATE EDIT",
            startTimeMs = 1_000L,
            durationMs = 2_000L,
            keyframes = listOf(
                TransformKeyframe(timeMs = 0L, scale = 0.5f, positionX = -0.5f, positionY = 0.0f, opacity = 0.0f, rotationDegrees = -20f),
                TransformKeyframe(timeMs = 2_000L, scale = 1.5f, positionX = 0.5f, positionY = 0.0f, opacity = 1.0f, rotationDegrees = 20f)
            ),
            keyframeEasing = KeyframeEasingGraph.LINEAR
        )
        val mid = TransformKeyframeEngine.evaluateTransform(
            keyframes = item.keyframes,
            timeMs = 1_000L,
            fallback = EvaluatedTransform(),
            easing = item.keyframeEasing
        )
        assertEquals(1.0f, mid.scale, 0.02f)
        assertEquals(0.0f, mid.positionX, 0.02f)
        assertEquals(0.5f, mid.opacity, 0.02f)
        assertEquals(0.0f, mid.rotationDegrees, 0.5f)
    }

    @Test
    fun performanceEngine_formatBytes_handlesAllScales() {
        assertEquals("512 B", ProPerformanceEngine.formatBytes(512L))
        assertEquals("2 KB", ProPerformanceEngine.formatBytes(2048L))
        assertEquals("5.0 MB", ProPerformanceEngine.formatBytes(5L * 1024L * 1024L))
        assertEquals("1.50 GB", ProPerformanceEngine.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun curveSpeedProvider_remapsVariableSpeedPointsAndNextChangeTime() {
        val curve = com.example.model.SpeedCurveConfig(
            preset = com.example.model.SpeedCurvePreset.MONTAGE,
            points = listOf(0.5f, 2.0f, 3.5f, 1.0f, 0.4f)
        )
        val provider = com.example.media.CurveSpeedProvider(curve = curve, clipDurationUs = 4_000_000L)
        val startSpeed = provider.getSpeed(0L)
        val midSpeed = provider.getSpeed(2_000_000L)
        val endSpeed = provider.getSpeed(3_900_000L)
        assertTrue("Start speed should be slow", startSpeed < 1.0f)
        assertTrue("Mid speed should accelerate above 2x", midSpeed > 2.0f)
        assertTrue("End speed should slow down again", endSpeed < 1.0f)
        val nextUs = provider.getNextSpeedChangeTimeUs(0L)
        assertTrue("Next speed change timestamp should advance forward", nextUs > 0L && nextUs < 4_000_000L)
    }

    @Test
    fun videoAutoCaptionEngine_parsesHinglishJsonAndBuildsKaraokePopOverlays() {
        val raw = """
            ```json
            [
              {"startMs": 200, "endMs": 1400, "text": "Aaj hum banayenge"},
              {"startMs": 1450, "endMs": 2900, "text": "pro video edit"}
            ]
            ```
        """.trimIndent()
        val cues = com.example.ai.VideoAutoCaptionEngine.parseTimedCaptionsJson(
            rawJson = raw,
            clipTimelineOffsetMs = 1_000L,
            maxClipDurationMs = 5_000L
        )
        assertEquals(2, cues.size)
        assertEquals(1_200L, cues[0].startMs)
        assertEquals("Aaj hum banayenge", cues[0].text)

        val overlays = com.example.ai.VideoAutoCaptionEngine.buildStyledOverlays(
            cues = cues,
            style = com.example.model.CaptionVisualStyle.KARAOKE_POP,
            bubble = com.example.model.TextBubblePreset.NONE,
            projectId = "proj-1",
            startingOrderIndex = 0
        )
        assertEquals(2, overlays.size)
        assertEquals("AAJ HUM BANAYENGE", overlays[0].text)
        assertEquals(com.example.model.TextAnimationPreset.POP_SCALE, overlays[0].entryAnimation)
    }

    @Test
    fun colorMatchEngine_computesExposureAndWarmthCorrection() {
        val warmBrightRef = com.example.media.FrameColorStats(
            meanLuma = 0.68f, stdLuma = 0.22f, meanWarmth = 0.18f, meanSaturation = 0.52f
        )
        val coolDarkTarget = com.example.media.FrameColorStats(
            meanLuma = 0.35f, stdLuma = 0.12f, meanWarmth = -0.10f, meanSaturation = 0.30f
        )
        val matched = com.example.media.ColorMatchEngine.computeMatchedGrade(warmBrightRef, coolDarkTarget)
        assertTrue("Matched exposure should lift dark target", matched.exposure > 0.25f)
        assertTrue("Matched temperature should warm cool target", matched.temperature > 0.20f)
        assertTrue("Matched saturation should boost dull target", matched.saturation > 0.15f)
    }

    @Test
    fun audioVolumeEnvelope_autoDuckMergesNearbySpeechRangesAndDipsBgm() {
        val kfs = com.example.media.AudioVolumeEnvelope.buildAutoDuckKeyframes(
            voiceRanges = listOf(1_000L..2_500L, 2_700L..4_000L, 7_000L..8_500L),
            totalDurationMs = 10_000L,
            normalVolume = 1.0f,
            duckVolume = 0.22f,
            rampMs = 300L
        )
        assertTrue("Auto-duck should produce keyframes", kfs.size >= 6)
        val gainDuringSpeech = com.example.media.AudioVolumeEnvelope.evaluateGain(kfs, 2_000L, 1.0f)
        val gainBetweenSpeech = com.example.media.AudioVolumeEnvelope.evaluateGain(kfs, 5_500L, 1.0f)
        assertTrue("BGM should dip during speech", gainDuringSpeech <= 0.25f)
        assertTrue("BGM should recover between speech regions", gainBetweenSpeech >= 0.95f)
    }

    @Test
    fun devicePerformanceTuner_classifiesTiersThermalGuardAndSanitizesExport() {
        val flagship = com.example.media.DevicePerformanceTuner.computeProfileFromSpecs(
            deviceName = "Pixel Pro",
            totalRamMb = 12_288,
            availableRamMb = 5_000,
            cpuCores = 8,
            glesVersion = "3.2",
            thermalHealth = com.example.media.ThermalHealth.COOL,
            h264MaxHeight = 2160,
            h264Supports60Fps = true,
            hevcHardwareSupported = true,
            hevcMaxHeight = 2160
        )
        assertEquals(com.example.media.DeviceTier.FLAGSHIP, flagship.tier)
        assertEquals(2160, flagship.recommendedMaxExportHeight)
        assertEquals(60, flagship.recommendedMaxExportFps)
        assertEquals(540, flagship.recommendedProxyHeight)
        assertTrue(flagship.performanceScore >= 85)

        val budget = com.example.media.DevicePerformanceTuner.computeProfileFromSpecs(
            deviceName = "Budget Android",
            totalRamMb = 3_072,
            availableRamMb = 700,
            cpuCores = 4,
            glesVersion = "3.0",
            thermalHealth = com.example.media.ThermalHealth.COOL,
            h264MaxHeight = 1080,
            h264Supports60Fps = false,
            hevcHardwareSupported = false,
            hevcMaxHeight = 720
        )
        assertEquals(com.example.media.DeviceTier.ENTRY_BUDGET, budget.tier)
        assertEquals(360, budget.recommendedProxyHeight)
        assertEquals(720, budget.recommendedMaxExportHeight)
        assertEquals(com.example.model.PreviewQualityMode.QUARTER, budget.recommendedPreviewQuality)

        // Safe export sanitization should clamp 4K60 HEVC down to 1080p30 H.264 on budget phone
        val unsafeReq = com.example.model.ExportConfig(
            resolutionHeight = 2160,
            fps = 60,
            useHevc = true
        )
        val sanitized = com.example.media.DevicePerformanceTuner.sanitizeExportConfig(unsafeReq, budget)
        assertEquals(1080, sanitized.resolutionHeight)
        assertEquals(30, sanitized.fps)
        assertEquals(false, sanitized.useHevc)

        // Thermal throttling on flagship should immediately engage thermal guard
        val hotFlagship = com.example.media.DevicePerformanceTuner.computeProfileFromSpecs(
            deviceName = "Pixel Pro",
            totalRamMb = 12_288,
            availableRamMb = 5_000,
            cpuCores = 8,
            glesVersion = "3.2",
            thermalHealth = com.example.media.ThermalHealth.THROTTLING,
            h264MaxHeight = 2160,
            h264Supports60Fps = true,
            hevcHardwareSupported = true,
            hevcMaxHeight = 2160
        )
        assertEquals(com.example.model.PreviewQualityMode.QUARTER, hotFlagship.recommendedPreviewQuality)
        assertEquals(30, hotFlagship.recommendedMaxExportFps)
        assertEquals(360, hotFlagship.recommendedProxyHeight)
    }

    @Test
    fun offlineAudioSynthesizer_catalogContains36MusicTracksAnd132SfxWithUniqueIds() {
        assertEquals(36, com.example.media.OfflineAudioSynthesizer.builtInMusicCount())
        assertEquals(132, com.example.media.OfflineAudioSynthesizer.builtInSfxCount())
        val allIds = com.example.media.OfflineAudioSynthesizer.specs.map { it.id } +
            com.example.media.SoundEffectsCatalog.allSpecs.map { it.id }
        assertEquals("All 168 built-in track/SFX IDs must be unique", allIds.size, allIds.toSet().size)
        assertTrue(
            "Desi genre tracks should be present",
            com.example.media.OfflineAudioSynthesizer.specs.any { it.categoryTag.contains("Desi") }
        )
        assertTrue(
            "Phonk/Reels tracks should be present",
            com.example.media.OfflineAudioSynthesizer.specs.any { it.categoryTag.contains("Phonk") }
        )
    }

    @Test
    fun tenBandEqualizer_boostsSubBassAndCutsMidrange() {
        val sampleRate = 48_000
        val bands = listOf(10f, 8f, 0f, 0f, -10f, -12f, 0f, 0f, 0f, 0f)
        val bank = com.example.media.TenBandEqualizerAudioProcessor.BandFilterBank(
            sampleRateHz = sampleRate,
            channelCount = 1,
            bandsDb = bands
        )
        assertTrue(bank.hasActiveBands)

        // Measure steady-state RMS at 62Hz (boosted +8dB) vs 1000Hz (cut -12dB)
        fun measureRmsAfterWarmup(freqHz: Double): Double {
            bank.reset()
            var sumSq = 0.0
            val total = 4800
            val warmup = 1600
            for (i in 0 until total) {
                val input = (0.25 * sin(2.0 * PI * freqHz * i / sampleRate)).toFloat()
                val out = bank.processSample(0, input).toDouble()
                if (i >= warmup) sumSq += out * out
            }
            return kotlin.math.sqrt(sumSq / (total - warmup))
        }

        val dryRms = kotlin.math.sqrt(0.5 * 0.25 * 0.25)
        val bassRms = measureRmsAfterWarmup(62.0)
        val midRms = measureRmsAfterWarmup(1000.0)
        assertTrue("62Hz boosted band should noticeably exceed dry RMS ($bassRms vs $dryRms)", bassRms > dryRms * 1.8)
        assertTrue("1000Hz cut band should noticeably attenuate dry RMS ($midRms vs $dryRms)", midRms < dryRms * 0.45)
    }

    @Test
    fun audioVolumeEnvelope_appliesLCutAndJCutShaping() {
        val lCutClip = ClipSegment(
            uriString = "file:///storage/a.mp4",
            displayName = "A",
            sourceDurationMs = 5_000L,
            proUltraEffects = com.example.model.ProUltraClipEffects(
                audioEqTenBand = com.example.model.AudioEqTenBandConfig(lCutOffsetMs = 1_000L)
            )
        )
        val lKfs = com.example.media.AudioVolumeEnvelope.resolveEffectiveClipKeyframes(lCutClip)
        assertEquals(0.0f, com.example.media.AudioVolumeEnvelope.evaluateGain(lKfs, 0L, 1.0f), 0.02f)
        // Cubic smoothstep at t = 0.2 -> 0.104f
        assertEquals(0.104f, com.example.media.AudioVolumeEnvelope.evaluateGain(lKfs, 200L, 1.0f), 0.02f)
        assertEquals(1.0f, com.example.media.AudioVolumeEnvelope.evaluateGain(lKfs, 1_500L, 1.0f), 0.02f)

        val jCutClip = ClipSegment(
            uriString = "file:///storage/b.mp4",
            displayName = "B",
            sourceDurationMs = 5_000L,
            proUltraEffects = com.example.model.ProUltraClipEffects(
                audioEqTenBand = com.example.model.AudioEqTenBandConfig(lCutOffsetMs = -1_000L)
            )
        )
        val jKfs = com.example.media.AudioVolumeEnvelope.resolveEffectiveClipKeyframes(jCutClip)
        assertEquals(1.0f, com.example.media.AudioVolumeEnvelope.evaluateGain(jKfs, 1_500L, 1.0f), 0.02f)
        // Cubic smoothstep tail at t = 0.9 -> 0.028f
        assertEquals(0.028f, com.example.media.AudioVolumeEnvelope.evaluateGain(jKfs, 4_900L, 1.0f), 0.02f)
        assertEquals(0.0f, com.example.media.AudioVolumeEnvelope.evaluateGain(jKfs, 5_000L, 1.0f), 0.02f)
    }

    @Test
    fun customBezierGraph_drivesKeyframeEvaluation() {
        val kfs = listOf(
            TransformKeyframe(timeMs = 0L, scale = 1.0f),
            TransformKeyframe(timeMs = 1_000L, scale = 2.0f)
        )
        // Front-loaded fast curve: at t=250ms linear=0.25, fast curve rises much higher
        val snapCurve = com.example.model.CustomBezierGraph(p1x = 0.05f, p1y = 0.95f, p2x = 0.2f, p2y = 1.0f)
        val linear = TransformKeyframeEngine.evaluateTransform(kfs, 250L, EvaluatedTransform(), KeyframeEasingGraph.LINEAR, null)
        val curved = TransformKeyframeEngine.evaluateTransform(kfs, 250L, EvaluatedTransform(), KeyframeEasingGraph.LINEAR, snapCurve)
        assertEquals(1.25f, linear.scale, 0.02f)
        assertTrue("Custom Bezier curve should boost early progress > 1.7x (was ${curved.scale})", curved.scale > 1.7f)
    }

    @Test
    fun qrPresetMatrixGenerator_producesValidIsoV2Structure() {
        val m = com.example.model.QrPresetMatrixGenerator.generateMatrix("CEQR:demo1234567890")
        assertEquals(25, m.size)
        assertEquals(25, m[0].size)
        // Top-left 7x7 finder outer corners + center dark module
        assertTrue(m[0][0] && m[0][6] && m[6][0] && m[6][6] && m[3][3])
        // Separator ring around top-left finder
        assertFalse(m[7][0] || m[0][7] || m[7][7])
        // Top-right and bottom-left finder centers
        assertTrue(m[3][21] && m[21][3])
        // Version 2 Alignment pattern center at (18, 18) & border ring
        assertTrue(m[18][18] && m[16][16] && !m[17][18])
        // Mandatory ISO dark module at (x=8, y=17) -> m[17][8]
        assertTrue(m[17][8])
        // Timing pattern alternating along row 6
        assertTrue(m[6][8] && !m[6][9] && m[6][10])
    }

    @Test
    fun transitions_includeAll29UniqueShaderModesIncluding17Through28() {
        val modes = com.example.model.TransitionPreset.entries.map { it.shaderModeId }
        assertEquals(com.example.model.TransitionPreset.entries.size, modes.toSet().size)
        for (modeId in 17..28) {
            assertTrue("Missing pro transition shaderModeId $modeId", modeId in modes)
        }
    }

    @Test
    fun keyframedMaskAndColorGrading_interpolateSmoothlyAcrossTime() {
        val mask = com.example.model.ClipMaskConfig(
            shape = com.example.model.MaskShape.CIRCLE,
            keyframes = listOf(
                com.example.model.MaskKeyframe(timeMs = 0L, centerX = -0.4f, width = 0.2f, feather = 0.02f),
                com.example.model.MaskKeyframe(timeMs = 1_000L, centerX = 0.4f, width = 0.8f, feather = 0.22f)
            )
        )
        val midMask = com.example.media.ClipMaskAndCropMath.evaluateMaskAtTime(mask, 500L)
        assertEquals(0.0f, midMask.centerX, 0.02f)
        assertEquals(0.5f, midMask.width, 0.02f)
        assertEquals(0.12f, midMask.feather, 0.02f)

        val grade = com.example.model.ColorGradingConfig(
            keyframes = listOf(
                com.example.model.ColorGradeKeyframe(timeMs = 0L, exposure = -0.4f, saturation = 0.0f),
                com.example.model.ColorGradeKeyframe(timeMs = 2_000L, exposure = 0.6f, saturation = 0.8f)
            )
        )
        val midGrade = grade.evaluateAtTime(1_000L)
        assertEquals(0.1f, midGrade.exposure, 0.02f)
        assertEquals(0.4f, midGrade.saturation, 0.02f)
    }

    @Test
    fun vectorTrimShapeAndVoiceFx_validateActiveStates() {
        val shape = com.example.model.VectorTrimShapeItem(
            kind = com.example.model.VectorShapeKind.STAR,
            trimStart = 0.1f,
            trimEnd = 0.85f
        )
        assertTrue(shape.trimEnd > shape.trimStart)

        val formantOnly = com.example.model.ClipVoiceFxConfig(formantShift = 0.45f)
        assertTrue(formantOnly.isActive)

        val reverseAudioOnly = com.example.model.ClipVoiceFxConfig(audioReversed = true)
        assertTrue(reverseAudioOnly.isActive)

        val neutralVoiceFx = com.example.model.ClipVoiceFxConfig()
        assertFalse(neutralVoiceFx.isActive)
    }

    @Test
    fun textOverlayEngine_mapsWordIndicesAndActiveWordOverTime() {
        val caption = "Create Pro Edit"
        val indices = com.example.media.TextOverlayEngine.charToWordIndices(caption)
        assertEquals(caption.length, indices.size)
        assertEquals(0, indices[0])
        assertEquals(-1, indices[6]) // space
        assertEquals(1, indices[7])
        assertEquals(2, indices[11])

        assertEquals(0, com.example.media.TextOverlayEngine.activeWordIndex(caption, 100L, 1_500L))
        assertEquals(1, com.example.media.TextOverlayEngine.activeWordIndex(caption, 750L, 1_500L))
        assertEquals(2, com.example.media.TextOverlayEngine.activeWordIndex(caption, 1_400L, 1_500L))
    }

    @Test
    fun objectTrackerSadMatcher_recoversShiftedSyntheticTargetPatch() {
        val width = 48
        val height = 48
        val patchRadius = 5
        val prevFrame = IntArray(width * height) { 20 }
        val nextFrame = IntArray(width * height) { 20 }

        fun stampMarker(buf: IntArray, cx: Int, cy: Int) {
            for (y in (cy - patchRadius)..(cy + patchRadius)) {
                for (x in (cx - patchRadius)..(cx + patchRadius)) {
                    val dist = kotlin.math.abs(x - cx) + kotlin.math.abs(y - cy)
                    buf[y * width + x] = (230 - dist * 18).coerceIn(20, 255)
                }
            }
        }
        stampMarker(prevFrame, 18, 18)
        stampMarker(nextFrame, 25, 22) // shifted (+7, +4)

        val tplSize = (patchRadius * 2 + 1)
        val template = IntArray(tplSize * tplSize)
        var tIdx = 0
        for (dy in -patchRadius..patchRadius) {
            for (dx in -patchRadius..patchRadius) {
                template[tIdx++] = prevFrame[(18 + dy) * width + (18 + dx)]
            }
        }

        val (bestX, bestY, bestSad) = com.example.media.ObjectTrackerEngine.findBestSadMatchOffset(
            templateLuma = template,
            currLuma = nextFrame,
            width = width,
            height = height,
            prevCx = 18,
            prevCy = 18,
            patchRadius = patchRadius,
            searchRadius = 12
        )
        assertEquals(25, bestX)
        assertEquals(22, bestY)
        assertEquals(0L, bestSad)
    }

    @Test
    fun voiceCloneAnalyzerAndCadenceSync_analyzePitchAndAlignSpeech() {
        val sr = 48_000
        val sineVoice = FloatArray(sr / 2) { i ->
            (0.6 * sin(2.0 * PI * 145.0 * i / sr)).toFloat()
        }
        val profile = com.example.audio.VoiceCloneAnalyzer.analyzePcmSamples(
            samples = sineVoice,
            sampleRate = sr,
            profileName = "Creator Voice"
        )
        assertTrue(profile.fundamentalHz in 110f..190f)
        assertEquals("Creator Voice", profile.name)

        val clipPeaks = listOf(0.02f, 0.03f, 0.04f, 0.75f, 0.80f, 0.65f, 0.05f, 0.03f)
        val voicePeaks = listOf(0.05f, 0.70f, 0.85f, 0.60f, 0.05f, 0.03f, 0.02f, 0.02f)
        val cadence = com.example.audio.AiLipCadenceSync.computeCadenceSyncSuggestion(
            voiceoverPeaks = voicePeaks,
            targetClipPeaks = clipPeaks,
            clipDurationMs = 4_000L
        )
        assertTrue(cadence.startOffsetMs in 1_000L..2_000L)
        assertTrue(cadence.tempoMultiplier in 0.86f..1.16f)
    }

    @Test
    fun multiTrackAudioSync_alignsShiftedClapperEnvelopeOffset() {
        // Reference spike around bin 10..11 of 40 bins over 4000ms => ~1000ms
        val refPeaks = List(40) { i -> if (i == 10 || i == 11) 0.95f else 0.05f }
        // Target spike right at start (bin 0..1 of 20 bins over 2000ms)
        val targetPeaks = List(20) { i -> if (i == 0 || i == 1) 0.95f else 0.05f }
        val offsetMs = com.example.audio.MultiTrackAudioSync.findBestOffsetMs(
            referencePeaks = refPeaks,
            targetPeaks = targetPeaks,
            referenceDurationMs = 4_000L,
            targetDurationMs = 2_000L
        )
        assertTrue("Expected offset near 1000ms but got $offsetMs", offsetMs in 850L..1150L)
    }

    @Test
    fun soundEffectsCatalog_synthesizesNonSilentCustomAiSfx() {
        val pcm = com.example.media.SoundEffectsCatalog.synthesizeCustomPcmSamples(
            params = com.example.media.SoundEffectsCatalog.AiSfxParameters(
                title = "Laser Zap",
                baseFreqHz = 1200f,
                endFreqHz = 180f,
                noiseMix = 0.2f,
                decayRate = 4.0f,
                modHz = 18f,
                durationMs = 500L,
                waveform = com.example.media.SoundEffectsCatalog.CustomSfxWaveform.SAW
            ),
            sampleRate = 48_000
        )
        assertEquals(24_000, pcm.size)
        val peak = pcm.maxOf { abs(it.toInt()) }
        assertTrue("Synthesized SFX should produce audible waveform energy", peak > 4_000)
    }

    @Test
    fun proExportConfig_supports120FpsPngSequenceAndOptionalBrandWatermark() {
        val cfg60 = com.example.model.ExportConfig(resolutionHeight = 1080, fps = 60, useHevc = false)
        val cfg120 = com.example.model.ExportConfig(resolutionHeight = 1080, fps = 120, useHevc = false)
        assertTrue("120fps bitrate should exceed 60fps", cfg120.targetVideoBitrateBps() > cfg60.targetVideoBitrateBps())

        val pngSeq = com.example.model.ExportOutputFormat.TRANSPARENT_PNG_SEQUENCE
        assertEquals("zip", pngSeq.extension)
        assertEquals("application/zip", pngSeq.mimeType)

        val defaultBrand = com.example.model.BrandWatermarkConfig()
        assertFalse("Brand watermark must be OFF by default", defaultBrand.enabled)
        val customLogo = defaultBrand.copy(enabled = true, logoUriString = "file:///data/logo.png", logoScale = 1.4f)
        assertEquals(1.4f, customLogo.logoScale, 0.001f)
    }

    @Test
    fun obj3DMeshEngine_parsesWavefrontObjBuilds8PropsAndProjectsTriangles() {
        val quadObj = """
            # Unit tetrahedron + quad test
            v 0.0 1.0 0.0
            v -1.0 -1.0 1.0
            v 1.0 -1.0 1.0
            v 1.0 -1.0 -1.0
            v -1.0 -1.0 -1.0
            f 1 2 3 4
            f -4 -3 -1
        """.trimIndent()
        val parsed = com.example.media.Obj3DMeshEngine.parseObjText(quadObj, name = "TestMesh")
        assertTrue("Parsed OBJ mesh should not be null", parsed != null)
        assertEquals(5, parsed!!.vertices.size)
        assertEquals("Quad face fan-triangulates to 2 tris + 1 tri = 3 faces", 3, parsed.faces.size)

        // All 8 built-in 3D props must produce valid non-empty meshes and project finite 2D triangles
        assertEquals(8, com.example.model.BuiltIn3DProp.entries.size)
        for (prop in com.example.model.BuiltIn3DProp.entries) {
            val mesh = com.example.media.Obj3DMeshEngine.getBuiltInMesh(prop)
            assertTrue("${prop.name} must have vertices", mesh.vertices.isNotEmpty())
            assertTrue("${prop.name} must have faces", mesh.faces.isNotEmpty())
            val layer = com.example.model.Obj3DLayerItem(
                builtInProp = prop,
                materialStyle = com.example.model.Material3DStyle.NEON_WIRE
            )
            val projected = com.example.media.Obj3DMeshEngine.projectMeshTriangles(
                mesh = mesh,
                timeMs = 500L,
                item = layer,
                cw = 1080f,
                ch = 1920f
            )
            assertTrue("${prop.name} should project visible triangles", projected.isNotEmpty())
            assertTrue(projected.all { it.x1.isFinite() && it.y1.isFinite() && it.avgDepth > 0f })
        }
    }

    @Test
    fun videoEffectCatalog_includes4DFxAndProShaderIds59Through66() {
        val fourDFx = com.example.model.VideoEffectType.entries.filter {
            it.category == com.example.model.VideoEffectCategory.FOUR_D_FX
        }
        assertTrue("Expected at least 4 4D effects", fourDFx.size >= 4)
        val allShaderIds = com.example.model.VideoEffectType.entries.map { it.shaderId }.toSet()
        for (sid in 59..66) {
            assertTrue("Missing GPU video effect shaderId $sid", sid in allShaderIds)
        }
    }

    @Test
    fun starterTemplateCatalog_filtersTrendingNewSearchAndMergesLiveTemplates() {
        assertTrue(com.example.model.StarterTemplateCatalog.allTemplates.size >= 12)
        val trending = com.example.model.StarterTemplateCatalog.searchAndFilter(
            feedFilter = com.example.model.TemplateFeedFilter.TRENDING
        )
        assertTrue(trending.isNotEmpty() && trending.all { it.isTrending || it.isLiveOnline })

        val fresh = com.example.model.StarterTemplateCatalog.searchAndFilter(
            feedFilter = com.example.model.TemplateFeedFilter.NEW
        )
        assertTrue(fresh.isNotEmpty() && fresh.all { it.isNew || it.isLiveOnline })

        val phonkMatches = com.example.model.StarterTemplateCatalog.searchAndFilter(
            feedFilter = com.example.model.TemplateFeedFilter.ALL,
            query = "phonk"
        )
        assertTrue("Search for 'phonk' should match Phonk template", phonkMatches.any { it.id == "tpl_phonk_beat_velocity" })

        val liveTpl = com.example.model.StarterTemplateCatalog.allTemplates.first().copy(
            id = "tpl_live_test_1",
            name = "Live Neon Drift Test",
            isTrending = true,
            isNew = true,
            isLiveOnline = true
        )
        val merged = com.example.model.StarterTemplateCatalog.searchAndFilter(
            feedFilter = com.example.model.TemplateFeedFilter.TRENDING,
            extraLiveTemplates = listOf(liveTpl)
        )
        assertEquals("Live online template should appear first in feed", "tpl_live_test_1", merged.first().id)
    }

    @Test
    fun trendSignalHarvestEngine_parsesRssXmlFeedsAndInfersCategories() {
        val sampleRss = """
            <?xml version="1.0" encoding="UTF-8" ?>
            <rss version="2.0" xmlns:ht="https://trends.google.com/trending/rss">
              <channel>
                <title>Daily Search Trends</title>
                <item>
                  <title><![CDATA[Daily Search Trends]]></title>
                </item>
                <item>
                  <title><![CDATA[Pushpa 2 Trailer &amp; Songs]]></title>
                  <ht:approx_traffic>500K+</ht:approx_traffic>
                </item>
                <item>
                  <title>BGMI Esports Finals - Google News</title>
                  <ht:approx_traffic>200K+</ht:approx_traffic>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val signals = com.example.network.TrendSignalHarvestEngine.parseRssXml(sampleRss, "Trends IN")
        assertEquals(2, signals.size)
        assertEquals("Pushpa 2 Trailer & Songs", signals[0].topic)
        assertEquals("500K+", signals[0].heatLabel)
        assertEquals("Cinematic", signals[0].categoryHint)
        assertEquals("BGMI Esports Finals", signals[1].topic)
        assertEquals("YouTube", signals[1].categoryHint)
    }

    @Test
    fun autoTrendingTemplateSyncManager_roundTripsJsonCacheChecksStalenessAndMapsFirestoreRecord() {
        val now = 1_765_000_000_000L
        assertTrue(com.example.data.AutoTrendingTemplateSyncManager.isCacheStale(0L, now))
        assertFalse(com.example.data.AutoTrendingTemplateSyncManager.isCacheStale(now - 60_000L, now))
        assertTrue(
            com.example.data.AutoTrendingTemplateSyncManager.isCacheStale(
                lastSyncMs = now - com.example.data.AutoTrendingTemplateSyncManager.SYNC_INTERVAL_MS - 1L,
                nowMs = now
            )
        )

        val record = com.example.data.TrendingTemplateRecord(
            id = "auto_trend_42",
            authorId = "alice_1",
            title = "Neon Cricket Hype",
            category = "REELS",
            tagline = "Auto-synced viral sports velocity edit.",
            aspectRatio = "RATIO_9_16",
            audioTrackId = "drift_phonk_808",
            lutPreset = "ANIME_VIBRANT",
            effectType = "TIME_ECHO_4D",
            transitionPreset = "GLITCH_CUT",
            popularityLabel = "Auto Hot",
            trendTopic = "Cricket Highlights",
            headline1 = "MATCH POINT",
            headline2 = "PURE FIRE",
            captionHook = "UNBELIEVABLE SHOT",
            tags = listOf("cricket", "sports", "viral")
        )
        val mapped = com.example.data.AutoTrendingTemplateSyncManager.fromTrendingRecord(record)
        assertEquals("cloud_auto_trend_42", mapped.id)
        assertTrue(mapped.isLiveOnline)
        assertEquals("Cricket Highlights", mapped.trendSourceLabel)

        val encoded = com.example.data.AutoTrendingTemplateSyncManager.encodeCachePayload(
            com.example.data.TrendingCacheSnapshot(
                templates = listOf(mapped),
                topics = listOf("Cricket Highlights", "Phonk Edit"),
                syncedAtMs = now
            )
        )
        val decoded = com.example.data.AutoTrendingTemplateSyncManager.decodeCachePayload(encoded)
        assertEquals(now, decoded.syncedAtMs)
        assertEquals(listOf("Cricket Highlights", "Phonk Edit"), decoded.topics)
        assertEquals(1, decoded.templates.size)
        assertEquals("Neon Cricket Hype", decoded.templates.first().name)
        assertEquals(com.example.model.VideoEffectType.TIME_ECHO_4D, decoded.templates.first().effectClips.first().type)
        assertEquals("Cricket Highlights", decoded.templates.first().trendSourceLabel)
    }

    @Test
    fun aiAutoDirectorEngine_buildsDeterministicBlueprintsForMoodsAndParsesJson() {
        val attitude = com.example.ai.AiAutoDirectorEngine.buildOfflineBlueprint(
            prompt = "Attitude phonk gym edit with saber aura and text behind me",
            clipCount = 3,
            isOnlineFallback = false
        )
        assertEquals(com.example.model.BeatReactiveMode.ATTITUDE_COMBO, attitude.beatReactiveMode)
        assertEquals("gym_phonk_beast", attitude.bgmTrackId)
        assertTrue(attitude.enableColorPop)
        assertTrue(attitude.enableSubjectAura)
        assertEquals("BEAST MODE", attitude.behindSubjectTitle)
        assertEquals(3, attitude.slotDurationsMs.size)

        val gaming = com.example.ai.AiAutoDirectorEngine.buildOfflineBlueprint(
            prompt = "Fast BGMI esports montage with color pop and text behind person",
            clipCount = 2,
            isOnlineFallback = true
        )
        assertEquals(com.example.model.BeatReactiveMode.RGB_SHOCKWAVE, gaming.beatReactiveMode)
        assertEquals("esports_dubstep", gaming.bgmTrackId)
        assertEquals("CLUTCH GOD", gaming.behindSubjectTitle)
        assertTrue(gaming.engineSourceLabel.contains("Offline"))

        val ytDoc = com.example.ai.AiAutoDirectorEngine.buildOfflineBlueprint(
            prompt = "Moody documentary 16:9 story",
            clipCount = 2,
            isOnlineFallback = false
        )
        assertEquals(com.example.model.AspectRatioOption.RATIO_16_9, ytDoc.aspectRatio)
        assertEquals(com.example.model.ColorLutPreset.MOODY_DARK, ytDoc.lutPreset)
        assertTrue(ytDoc.enableColorPop)
    }

    @Test
    fun nextGenModels_flagActiveStatesAndSerializeSafely() {
        val bg = com.example.model.BgRemovalConfig(
            mode = com.example.model.BgRemovalMode.AUTO_REMOVAL,
            placeTextBehindSubject = true,
            subjectOutlineWidth = 0.65f,
            subjectOutlineColorHex = 0xFFFF0055L,
            subjectOutlinePulse = true,
            bgDesaturate = 0.90f,
            bgDim = 0.35f
        )
        assertTrue(bg.isActive)

        val beatCfg = com.example.model.BeatReactiveVfxConfig(
            mode = com.example.model.BeatReactiveMode.SEISMIC_KICK,
            sensitivity = 0.92f,
            threshold = 0.44f,
            accentColorHex = 0xFF00E5FFL,
            beatFlashAmount = 0.40f
        )
        val ultra = com.example.model.ProUltraClipEffects(beatReactive = beatCfg)
        assertTrue(beatCfg.isActive)
        assertTrue(ultra.hasVisualGpuEffect)

        val assistants = com.example.model.Assistants3DState(
            socialSafeZone = com.example.model.SocialSafeZonePlatform.REELS_TIKTOK
        )
        assertTrue(assistants.anyVisualHelperVisible)
    }

    @Test
    fun analogGlitchRgbVhsLaserShadersAndEffectKeyframes_evaluateSmoothly() {
        assertEquals(67, com.example.model.VideoEffectType.ANALOG_GLITCH.shaderId)
        assertEquals(68, com.example.model.VideoEffectType.CYBERPUNK_LASER.shaderId)
        assertEquals(5, com.example.model.VideoEffectType.RGB_SPLIT.shaderId)
        assertEquals(16, com.example.model.VideoEffectType.VHS_DISTORTION.shaderId)

        val clip = com.example.model.VideoEffectClip(
            type = com.example.model.VideoEffectType.ANALOG_GLITCH,
            startTimeMs = 1_000L,
            durationMs = 2_000L,
            intensity = 0.8f,
            speed = 0.5f,
            frequency = 0.6f,
            radius = 0.4f,
            mix = 0.9f
        )
        val pulseKfs = com.example.model.VideoEffectKeyframeMath.buildPresetKeyframes("pulse", clip)
        assertEquals(5, pulseKfs.size)

        val keyframed = clip.copy(
            keyframes = listOf(
                com.example.model.EffectKeyframe(timeMs = 0L, intensity = 0.1f, mix = 0.2f),
                com.example.model.EffectKeyframe(timeMs = 2_000L, intensity = 0.9f, mix = 1.0f)
            )
        )
        val out = FloatArray(5)
        val sorted = keyframed.keyframes.sortedBy { it.timeMs }
        com.example.model.VideoEffectKeyframeMath.evaluateSortedInto(keyframed, sorted, 1_000L, out)
        assertEquals(0.5f, out[0], 0.02f)
        assertEquals(0.6f, out[4], 0.02f)

        val upserted = com.example.model.VideoEffectKeyframeMath.upsertKeyframe(
            clip = keyframed,
            localTimeMs = 1_000L,
            intensity = 0.77f,
            speed = 0.65f,
            frequency = 0.5f,
            radius = 0.5f,
            mix = 0.88f
        )
        assertEquals(3, upserted.size)
        assertEquals(0.77f, upserted[1].intensity, 0.001f)
    }

    @Test
    fun beatSyncMath_detectsTransientsEstimatesBpmAndSnapsClipsToBeats() {
        // 64 bins across 8000ms (125ms per bin). Beats every 4 bins (500ms = 120 BPM)
        val peaks = List(64) { i ->
            if (i % 4 == 0) 0.95f else 0.12f
        }
        val analysis = com.example.ai.BeatSyncMath.analyzePeaksAndBeats(
            peaks = peaks,
            durationMs = 8_000L,
            sensitivity = 0.75f
        )
        assertTrue("Expected beats >= 8, got ${analysis.beats.size}", analysis.beats.size >= 8)
        assertTrue("Expected transient peaks >= 8, got ${analysis.transientTimesMs.size}", analysis.transientTimesMs.size >= 8)
        assertTrue("Estimated BPM should be near 120, was ${analysis.estimatedBpm}", analysis.estimatedBpm in 105..135)

        val clips = listOf(
            ClipSegment(
                id = "c1",
                uriString = "file:///storage/c1.mp4",
                displayName = "Clip 1",
                sourceDurationMs = 5_000L,
                trimStartMs = 0L,
                trimEndMs = 5_000L
            ),
            ClipSegment(
                id = "c2",
                uriString = "file:///storage/c2.mp4",
                displayName = "Clip 2",
                sourceDurationMs = 5_000L,
                trimStartMs = 0L,
                trimEndMs = 5_000L
            )
        )
        val (syncedClips, snappedCount) = com.example.ai.BeatSyncMath.snapClipsToBeats(
            clips = clips,
            beatMarkers = analysis.beats,
            estimatedBpm = analysis.estimatedBpm,
            preferredBeatTimesMs = listOf(2_000L, 4_500L),
            preferredTransitions = listOf("FADE_WHITE"),
            autoAssignTransitions = true
        )
        assertTrue("First clip cut should snap to a beat", snappedCount >= 1)
        assertTrue("First clip duration should tighten to beat window", syncedClips[0].editedDurationMs < 5_000L)
        assertEquals(com.example.model.TransitionPreset.FADE_WHITE, syncedClips[0].transitionOut.preset)
    }

    @Test
    fun transform3DCamera_focalLengthOrbitsAndKeyframesEvaluateAccurately() {
        val wideFov = com.example.media.Transform3DEngine.focalLengthMmToFovDeg(16f)
        val cinemaFov = com.example.media.Transform3DEngine.focalLengthMmToFovDeg(35f)
        val teleFov = com.example.media.Transform3DEngine.focalLengthMmToFovDeg(85f)
        val superTeleFov = com.example.media.Transform3DEngine.focalLengthMmToFovDeg(135f)
        assertTrue("16mm FOV ($wideFov) > 35mm ($cinemaFov) > 85mm ($teleFov) > 135mm ($superTeleFov)",
            wideFov > cinemaFov && cinemaFov > teleFov && teleFov > superTeleFov)

        val camWithKfs = com.example.model.Camera3DConfig(
            enabled = true,
            focalLengthMm = 35f,
            orbitPath = com.example.model.CameraOrbitPath.NONE,
            keyframes = listOf(
                com.example.model.Camera3DKeyframe(timeMs = 0L, panX = -0.5f, focalLengthMm = 24f, apertureBlur = 0.2f),
                com.example.model.Camera3DKeyframe(timeMs = 2_000L, panX = 0.5f, focalLengthMm = 85f, apertureBlur = 0.8f)
            )
        )
        val midCam = com.example.media.Transform3DEngine.evaluateCamera3D(camWithKfs, 1_000L)
        assertEquals(0.0f, midCam.panX, 0.02f)
        assertEquals(54.5f, midCam.focalLengthMm, 0.5f)
        assertEquals(0.5f, midCam.apertureBlur, 0.02f)

        val orbitCam = com.example.model.Camera3DConfig(
            enabled = true,
            orbitPath = com.example.model.CameraOrbitPath.CIRCLE_ORBIT,
            orbitSpeed = 0.5f,
            orbitRadius = 0.6f
        )
        val t0 = com.example.media.Transform3DEngine.evaluateCamera3D(orbitCam, 0L)
        val tQuarter = com.example.media.Transform3DEngine.evaluateCamera3D(orbitCam, 500L)
        assertTrue("Orbital path should animate panX and orbitYDeg", abs(tQuarter.panX - t0.panX) > 0.1f && abs(tQuarter.orbitYDeg - t0.orbitYDeg) > 1f)

        val vertigoCam = com.example.model.Camera3DConfig(
            enabled = true,
            focalLengthMm = 50f,
            orbitPath = com.example.model.CameraOrbitPath.VERTIGO_DOLLY,
            orbitSpeed = 0.5f,
            orbitRadius = 0.8f
        )
        val vertigoQuarter = com.example.media.Transform3DEngine.evaluateCamera3D(vertigoCam, 500L)
        assertTrue("Vertigo dolly should modulate focal length from base 50mm", vertigoQuarter.focalLengthMm > 60f)
    }
}
