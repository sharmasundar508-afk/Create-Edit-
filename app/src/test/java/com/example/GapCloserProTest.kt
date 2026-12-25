package com.example

import com.example.media.LoudnessNormalizationMath
import com.example.media.LoudnessTargetStandard
import com.example.media.MultiCamAudioSyncMath
import com.example.media.PlanarPinHomographyMath
import com.example.media.ProjectInterchangeEngine
import com.example.media.SilenceDetectionMath
import com.example.media.VoiceCloningTimbreMath
import com.example.model.AspectRatioOption
import com.example.model.ClipSegment
import com.example.model.ColorFilterPreset
import com.example.model.ColorGradingConfig
import com.example.model.ColorLutPreset
import com.example.model.ObjectTrackKeyframe
import com.example.model.PlanarPinConfig
import com.example.model.ProTransitionCatalog
import com.example.model.SpeechCaptionLanguage
import com.example.model.StudioProject
import com.example.model.ToneCurveValues
import com.example.model.TransitionConfig
import com.example.model.TransitionPreset
import com.example.model.VideoEffectType
import com.example.model.vault.FxSuperCategory
import com.example.model.vault.FxVaultPayload
import com.example.model.vault.MegaStickerCatalog
import com.example.model.vault.MegaTextStyleCatalog
import com.example.model.vault.ProFxVaultRegistry
import com.example.model.vault.ThumbnailMaterialCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GapCloserProTest {

    @Test
    fun silenceDetection_removesLongPauseAndKeepsSpeechSegments() {
        val db = FloatArray(40) { idx ->
            when {
                idx in 0..9 -> -18f
                idx in 10..24 -> -60f
                else -> -20f
            }
        }
        val intervals = SilenceDetectionMath.detectSpeechIntervals(
            rmsDbWindows = db,
            windowMs = 40L,
            silenceThresholdDb = -34f,
            minPauseMs = 400L,
            paddingMs = 40L,
            totalDurationMs = 1600L
        )
        assertEquals(2, intervals.size)
        assertTrue(intervals[0].endMs < intervals[1].startMs)
        assertTrue(intervals[0].durationMs >= 300L)
        assertTrue(intervals[1].durationMs >= 450L)
    }

    @Test
    fun fillerWordCleaner_stripsCommonHindiAndEnglishFillers() {
        val raw = "Aaj hum, um, uh, create karenge hmm ek mast reel er ah final cut"
        val cleaned = SilenceDetectionMath.cleanTranscriptFillerWords(raw)
        assertFalse(Regex("\\b(um|uh|hmm|er|ah)\\b", RegexOption.IGNORE_CASE).containsMatchIn(cleaned))
        assertTrue(cleaned.contains("Aaj hum"))
        assertTrue(cleaned.contains("create karenge"))
        assertTrue(cleaned.contains("final cut"))
    }

    @Test
    fun loudnessNormalization_estimatesLufsAndComputesTargetGain() {
        val quietBins = FloatArray(20) { 0.05f }
        val loudBins = FloatArray(20) { 0.45f }

        val quietLufs = LoudnessNormalizationMath.estimateIntegratedLufs(quietBins)
        val loudLufs = LoudnessNormalizationMath.estimateIntegratedLufs(loudBins)
        assertTrue(loudLufs > quietLufs)

        val boostGain = LoudnessNormalizationMath.computeTargetGainLinear(quietLufs, -14f)
        val trimGain = LoudnessNormalizationMath.computeTargetGainLinear(loudLufs, -14f)
        assertTrue(boostGain > 1.2f)
        assertTrue(trimGain < 0.85f)
        assertEquals(1.0f, LoudnessNormalizationMath.computeTargetGainLinear(quietLufs, 0f), 0.001f)
    }

    @Test
    fun multiCamAudioSync_detectsKnownPositiveLagOffset() {
        val ref = FloatArray(100) { 0.02f }
        ref[30] = 0.95f; ref[31] = 0.70f; ref[45] = 0.88f; ref[46] = 0.55f
        val lagBins = 12
        val target = FloatArray(100) { idx ->
            val srcIdx = idx + lagBins
            if (srcIdx in ref.indices) ref[srcIdx] else 0.02f
        }
        val result = MultiCamAudioSyncMath.findBestLagMs(ref, target, binMs = 20L, maxLagMs = 2000L)
        assertEquals(lagBins * 20L, result.offsetMs)
        assertTrue(result.confidence > 0.9f)
    }

    @Test
    fun voiceTimbreClone_distinguishesDeepVsBrightPitch() {
        val sr = 16000
        val deepPcm = FloatArray(4000) { i -> sin(2.0 * Math.PI * 140.0 * i / sr).toFloat() * 0.5f }
        val brightPcm = FloatArray(4000) { i -> sin(2.0 * Math.PI * 950.0 * i / sr).toFloat() * 0.5f }

        val deepProfile = VoiceCloningTimbreMath.estimateTimbreFromPcm(deepPcm, sr)
        val brightProfile = VoiceCloningTimbreMath.estimateTimbreFromPcm(brightPcm, sr)
        assertTrue(brightProfile.detectedPitchHz > deepProfile.detectedPitchHz)
        assertTrue(brightProfile.brightnessScore > deepProfile.brightnessScore)
    }

    @Test
    fun planarPinHomography_mapsCenterAndRejectsOutsideQuad() {
        val identityPin = PlanarPinConfig(enabled = true)
        val centerHit = PlanarPinHomographyMath.mapQuadUvToSource(0.5f, 0.5f, identityPin)
        assertTrue(centerHit.inside)
        assertTrue(abs(centerHit.u - 0.5f) < 0.02f)
        assertTrue(abs(centerHit.v - 0.5f) < 0.02f)

        val billboardPin = PlanarPinConfig(
            enabled = true,
            tlX = -0.32f, tlY = -0.38f,
            trX = 0.36f, trY = -0.26f,
            brX = 0.42f, brY = 0.40f,
            blX = -0.40f, blY = 0.34f
        )
        assertTrue(billboardPin.isActive)
        val farCorner = PlanarPinHomographyMath.mapQuadUvToSource(0.02f, 0.02f, billboardPin)
        assertFalse(farCorner.inside)
    }

    @Test
    fun convertObjectTrackToMaskKeyframes_preservesTimesAndClampsBounds() {
        val track = listOf(
            ObjectTrackKeyframe(0L, -0.2f, 0.1f, 1.0f),
            ObjectTrackKeyframe(500L, 1.5f, -1.2f, 2.0f)
        )
        val masks = PlanarPinHomographyMath.convertObjectTrackToMaskKeyframes(track, 0.25f)
        assertEquals(2, masks.size)
        assertEquals(0L, masks[0].timeMs)
        assertEquals(0.85f, masks[1].centerX, 0.001f)
        assertEquals(-0.85f, masks[1].centerY, 0.001f)
        assertTrue(masks[1].width <= 0.80f)
    }

    @Test
    fun projectInterchange_generatesValidFcpxmlAndRoundTripsTemplateCode() {
        val clip = ClipSegment(
            uriString = "file:///storage/emulated/0/Movies/clip1.mp4",
            displayName = "Intro & Hook",
            sourceDurationMs = 5000L,
            trimStartMs = 500L,
            trimEndMs = 4500L,
            speed = 1.25f,
            filterPreset = ColorFilterPreset.TEAL_ORANGE,
            colorGrading = ColorGradingConfig(
                lutPreset = ColorLutPreset.TEAL_ORANGE,
                masterCurve = ToneCurveValues(y0 = 0.05f, y1 = 0.20f, y2 = 0.52f, y3 = 0.80f, y4 = 0.96f),
                redCurve = ToneCurveValues(y0 = 0.02f, y1 = 0.28f, y2 = 0.55f, y3 = 0.78f, y4 = 0.98f)
            ),
            transitionOut = TransitionConfig(preset = TransitionPreset.RADIAL_BLUR_CUT, durationMs = 700L)
        )
        val project = StudioProject(
            title = "Pro Reel <Final>",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            loudnessStandard = LoudnessTargetStandard.YOUTUBE_14,
            clips = listOf(clip)
        )

        val xml = ProjectInterchangeEngine.generateFcpxml(project)
        assertTrue(xml.contains("<fcpxml version=\"1.10\">"))
        assertTrue(xml.contains("width=\"1080\" height=\"1920\""))
        assertTrue(xml.contains("Intro &amp; Hook"))
        assertTrue(xml.contains("Pro Reel &lt;Final&gt;"))

        val code = ProjectInterchangeEngine.encodeTemplateShareCode(project)
        assertTrue(code.startsWith("CE1:"))
        val decoded = ProjectInterchangeEngine.decodeTemplateShareCode(code)
        assertNotNull(decoded)
        assertEquals("Pro Reel <Final>", decoded!!.title)
        assertEquals(AspectRatioOption.RATIO_9_16, decoded.aspectRatio)
        assertEquals(ColorFilterPreset.TEAL_ORANGE, decoded.filterPreset)
        assertEquals(TransitionPreset.RADIAL_BLUR_CUT, decoded.transitionPreset)
        assertEquals(700L, decoded.transitionDurationMs)
        assertEquals(LoudnessTargetStandard.YOUTUBE_14, decoded.loudnessStandard)
        assertEquals(0.05f, decoded.masterCurve.y0, 0.001f)
        assertEquals(0.55f, decoded.redCurve.y2, 0.001f)
        assertEquals(1.25f, decoded.clipSpeeds.first(), 0.001f)

        assertNull(ProjectInterchangeEngine.decodeTemplateShareCode("INVALID:abc"))
    }

    @Test
    fun newTransitionsAndEffects_registeredWithUniqueIds() {
        assertEquals(
            TransitionPreset.entries.size,
            TransitionPreset.entries.map { it.id }.toSet().size
        )
        assertTrue(TransitionPreset.entries.any { it == TransitionPreset.SHUTTER_SLICE })
        assertTrue(TransitionPreset.entries.any { it == TransitionPreset.RGB_STRETCH })

        assertEquals(
            VideoEffectType.entries.size,
            VideoEffectType.entries.map { it.id }.toSet().size
        )
        assertTrue(VideoEffectType.entries.any { it == VideoEffectType.SPLIT_DIOPTER })
        assertTrue(VideoEffectType.entries.any { it == VideoEffectType.DATAMOSH_TEAR })
        assertTrue(VideoEffectType.entries.any { it == VideoEffectType.CINEMA_BARS_235 })
        assertTrue(VideoEffectType.entries.any { it == VideoEffectType.STROBE_FLASHBANG })
    }

    @Test
    fun expandedEffectsCatalog_exceeds500UniqueGpuEffects() {
        val effects = VideoEffectType.entries
        assertTrue("Expected at least 500 video effects, got ${effects.size}", effects.size >= 500)
        assertEquals("Duplicate VideoEffectType ids found", effects.size, effects.map { it.id }.toSet().size)
        assertTrue("All video effects must map to GPU shaderId 1..74", effects.all { it.shaderId in 1..74 })
    }

    @Test
    fun proTransitionCatalog_exceeds200UniqueStylesAndFiltersCorrectly() {
        val styles = ProTransitionCatalog.allStyles
        assertTrue("Expected at least 200 pro transitions, got ${styles.size}", styles.size >= 200)
        assertEquals("Duplicate ProTransitionStyle ids found", styles.size, styles.map { it.id }.toSet().size)
        assertTrue("No transition style should map to NONE", styles.none { it.preset == TransitionPreset.NONE })

        val beatDrops = ProTransitionCatalog.filter("Beat Drop", "")
        assertTrue("Beat Drop category should contain styles", beatDrops.isNotEmpty())
        assertTrue(beatDrops.all { it.category == "Beat Drop" })

        val searchResults = ProTransitionCatalog.filter("All", "cinema")
        assertTrue("Search for 'cinema' should return matches", searchResults.isNotEmpty())
        assertEquals(styles.size, ProTransitionCatalog.countForCategory("All"))
    }

    @Test
    fun speechCaptionLanguages_supportsAtLeast10LanguagesIncludingIndianRegional() {
        val langs = SpeechCaptionLanguage.entries
        assertTrue("Expected at least 10 caption languages, got ${langs.size}", langs.size >= 10)
        assertTrue(langs.all { it.localeTag.isNotBlank() && it.label.isNotBlank() })
        assertTrue(langs.contains(SpeechCaptionLanguage.MARATHI))
        assertTrue(langs.contains(SpeechCaptionLanguage.PUNJABI))
        assertTrue(langs.contains(SpeechCaptionLanguage.TAMIL))
        assertTrue(langs.contains(SpeechCaptionLanguage.TELUGU))
        assertTrue(langs.contains(SpeechCaptionLanguage.BENGALI))
        assertTrue(langs.contains(SpeechCaptionLanguage.GUJARATI))
    }

    @Test
    fun proFxVault_allSevenCategoriesExceed300UniqueExecutablePresets() {
        val all = ProFxVaultRegistry.allPresets
        assertTrue("Expected at least 2100 vault presets total, got ${all.size}", all.size >= 2100)
        assertEquals("Duplicate Pro FX Vault preset ids found", all.size, all.map { it.id }.toSet().size)

        FxSuperCategory.entries.forEach { cat ->
            val items = ProFxVaultRegistry.presetsFor(cat)
            assertTrue("Category ${cat.label} must have >= 300 presets, got ${items.size}", items.size >= 300)
            val subCats = ProFxVaultRegistry.subCategoriesFor(cat).filter { it != "All" }
            assertTrue("Category ${cat.label} should have >= 6 sub-categories, got ${subCats.size}", subCats.size >= 6)
            assertTrue(items.all { it.name.isNotBlank() && it.subCategory.isNotBlank() && it.badge.isNotBlank() })
        }

        val transitionItems = ProFxVaultRegistry.presetsFor(FxSuperCategory.TRANSITIONS)
        assertTrue(
            transitionItems.all {
                it.payload is FxVaultPayload.Transition && (it.payload as FxVaultPayload.Transition).preset != TransitionPreset.NONE
            }
        )

        val searchHits = ProFxVaultRegistry.filter(FxSuperCategory.VFX_CGI_PARTICLES, "All", "diwali")
        assertTrue("Expected Diwali presets across vault search", searchHits.isNotEmpty())
    }

    @Test
    fun performanceEngine_trimsMemorySafelyUnderPressure() {
        com.example.media.ProPerformanceEngine.trimForMemoryPressure(aggressive = false)
        com.example.media.ProPerformanceEngine.trimForMemoryPressure(aggressive = true)
    }

    @Test
    fun proTransitionCatalog_exceeds1000UniqueStyles() {
        val styles = ProTransitionCatalog.allStyles
        assertTrue("Expected >= 1000 transitions, got ${styles.size}", styles.size >= 1_000)
        assertEquals("Duplicate ProTransitionStyle ids found", styles.size, styles.map { it.id }.toSet().size)
    }

    @Test
    fun proFxVault_exceeds3000UniqueExecutablePresets() {
        val all = ProFxVaultRegistry.allPresets
        assertTrue("Expected >= 3000 vault presets, got ${all.size}", all.size >= 3_000)
        assertEquals("Duplicate Pro FX Vault preset ids found", all.size, all.map { it.id }.toSet().size)
    }

    @Test
    fun thumbnailAndTextStyleCatalogs_meetMassiveCreatorTargets() {
        assertTrue(
            "Expected >= 100 thumbnail categories, got ${ThumbnailMaterialCatalog.categories.size}",
            ThumbnailMaterialCatalog.categories.size >= 100
        )
        assertTrue(
            "Expected >= 1,000,000 thumbnail materials, got ${ThumbnailMaterialCatalog.totalCount}",
            ThumbnailMaterialCatalog.totalCount >= 1_000_000L
        )
        assertTrue(
            "Expected >= 20 text style categories, got ${MegaTextStyleCatalog.categories.filter { it != "All" }.size}",
            MegaTextStyleCatalog.categories.filter { it != "All" }.size >= 20
        )
        assertTrue(
            "Expected >= 1,000 text styles, got ${MegaTextStyleCatalog.allStyles.size}",
            MegaTextStyleCatalog.allStyles.size >= 1_000
        )
        assertEquals(
            MegaTextStyleCatalog.allStyles.size,
            MegaTextStyleCatalog.allStyles.map { it.id }.toSet().size
        )
    }

    @Test
    fun megaStickerVault_exceeds500000StickersAcross50Categories() {
        assertTrue(
            "Expected at least 500000 stickers, got ${MegaStickerCatalog.totalCount}",
            MegaStickerCatalog.totalCount >= 500_000
        )
        assertTrue(
            "Expected at least 50 sticker categories, got ${MegaStickerCatalog.categories.size}",
            MegaStickerCatalog.categories.size >= 50
        )
        val seenIds = HashSet<String>()
        MegaStickerCatalog.categories.forEach { cat ->
            val count = MegaStickerCatalog.countForCategory(cat.id)
            assertTrue("Category ${cat.label} should have >= 9000 stickers, got $count", count >= 9_000)
            val page0 = MegaStickerCatalog.itemsFor(cat.id, paletteId = 0)
            assertTrue("Page 0 should be non-empty for ${cat.label}", page0.size >= 600)
            page0.forEach { item ->
                assertTrue("Duplicate sticker id: ${item.id}", seenIds.add(item.id))
            }
        }
        val page1 = MegaStickerCatalog.itemsFor(MegaStickerCatalog.categories.first().id, paletteId = 1)
        assertTrue(page1.isNotEmpty())
        assertTrue(seenIds.add(page1.first().id))

        val sample = MegaStickerCatalog.itemsFor(MegaStickerCatalog.categories.first().id)[5]
        val uri = sample.toVaultUri()
        assertTrue(MegaStickerCatalog.isVaultUri(uri))
        val parsed = MegaStickerCatalog.parseVaultUri(uri)
        assertNotNull(parsed)
        assertEquals(sample.glyph, parsed!!.glyph)
        assertEquals(sample.name.take(24), parsed.label)
        assertEquals(sample.colorA, parsed.colorA)
        assertEquals(sample.colorB, parsed.colorB)
        assertEquals(sample.styleId, parsed.styleId)

        assertTrue("Expected matches for 'diwali'", MegaStickerCatalog.search("diwali").isNotEmpty())
        assertTrue("Expected matches for 'cricket'", MegaStickerCatalog.search("cricket").isNotEmpty())
    }
}
