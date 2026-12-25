package com.example

import com.example.ai.VideoAutoCaptionEngine
import com.example.data.ProjectBundleManager
import com.example.data.TimelinePayloadSerializer
import com.example.media.StockMediaPreset
import com.example.media.TimelineScaleMath
import com.example.media.VoiceDspChain
import com.example.media.VoiceStudioAudioMath
import com.example.model.AspectRatioOption
import com.example.model.CaptionVisualStyle
import com.example.model.ChromaKeyColor
import com.example.model.ChromaKeyConfig
import com.example.model.ClipSegment
import com.example.model.ColorFilterPreset
import com.example.model.ColorGradingConfig
import com.example.model.ColorLutPreset
import com.example.model.CustomCubeLutProfile
import com.example.model.CustomFontEntry
import com.example.model.OverlayBlendMode
import com.example.model.OverlayClipSegment
import com.example.model.StarterTemplateCatalog
import com.example.model.StudioProject
import com.example.model.TextOverlayItem
import com.example.model.VoiceDspSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AllFiveFeaturesUnitTest {

    @Test
    fun feature1_overlayChromaKeyFilterAndColorGradeRoundTripSerialization() {
        val overlay = OverlayClipSegment(
            id = "ov_1",
            projectId = "proj_1",
            orderIndex = 0,
            uriString = "file:///tmp/pip.mp4",
            displayName = "Green Screen Reaction",
            sourceDurationMs = 5_000L,
            chromaKey = ChromaKeyConfig(
                enabled = true,
                keyColor = ChromaKeyColor.BLUE,
                sensitivity = 0.36f,
                smoothness = 0.14f,
                spillSuppression = 0.72f
            ),
            filterPreset = ColorFilterPreset.CYBER_NEON,
            filterIntensity = 0.85f,
            colorGrading = ColorGradingConfig(
                brightness = 0.12f,
                contrast = 0.18f,
                saturation = -0.10f,
                lutPreset = ColorLutPreset.TEAL_ORANGE,
                lutIntensity = 0.65f
            ),
            blendMode = OverlayBlendMode.SCREEN
        )
        val project = StudioProject(
            id = "proj_1",
            title = "PiP Test",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            overlayClips = listOf(overlay)
        )
        val encoded = TimelinePayloadSerializer.encode(project)
        val decoded = TimelinePayloadSerializer.decode(project.id, encoded)
        assertNotNull(decoded)

        assertEquals(1, decoded!!.overlayClips.size)
        val out = decoded.overlayClips.first()
        assertTrue(out.chromaKey.enabled)
        assertEquals(ChromaKeyColor.BLUE, out.chromaKey.keyColor)
        assertEquals(0.36f, out.chromaKey.sensitivity, 0.001f)
        assertEquals(0.14f, out.chromaKey.smoothness, 0.001f)
        assertEquals(0.72f, out.chromaKey.spillSuppression, 0.001f)
        assertEquals(ColorFilterPreset.CYBER_NEON, out.filterPreset)
        assertEquals(0.85f, out.filterIntensity, 0.001f)
        assertEquals(0.12f, out.colorGrading.brightness, 0.001f)
        assertEquals(ColorLutPreset.TEAL_ORANGE, out.colorGrading.lutPreset)
        assertEquals(OverlayBlendMode.SCREEN, out.blendMode)
    }

    @Test
    fun feature2_roomNoisePrintRecommendsHumCutAndDspAttenuates80HzHum() {
        val sampleRate = 44_100
        val count = sampleRate / 2
        val loudHum = FloatArray(count) { i ->
            (sin(2.0 * PI * 70.0 * i / sampleRate) * 0.06f).toFloat()
        }
        val profile = VoiceStudioAudioMath.analyzeRoomNoisePrint(loudHum, sampleRate)
        assertTrue(profile.lowHumCutRecommended)
        assertTrue(profile.lowHumRatio >= 0.34f)
        assertTrue(profile.measuredFloorDb > -40f)

        val chain = VoiceDspChain(sampleRate)
        val settings = VoiceDspSettings(
            roomNoiseLearned = true,
            learnedNoiseFloorDb = profile.measuredFloorDb,
            lowHumCutEnabled = true,
            noiseGateThresholdDb = profile.recommendedGateThresholdDb,
            noiseReductionAmount = profile.recommendedNoiseReduction,
            compRatio = 1.0f,
            limiterNormalizeEnabled = false
        )
        val processed = FloatArray(count) { i -> chain.processSample(loudHum[i], 0f, settings) }
        var inSq = 0.0
        var outSq = 0.0
        for (i in count / 2 until count) {
            inSq += loudHum[i] * loudHum[i]
            outSq += processed[i] * processed[i]
        }
        val inRms = sqrt(inSq / (count / 2))
        val outRms = sqrt(outSq / (count / 2))
        assertTrue("Expected 98Hz hum cut + learned floor gate to suppress 70Hz hum", outRms < inRms * 0.35)
    }

    @Test
    fun feature3_timelineDragDropTargetComputation() {
        val widths = listOf(100f, 100f, 100f)
        val spacing = 10f

        assertEquals(0, TimelineScaleMath.computeDropTargetIndex(0, 20f, widths, spacing))
        assertEquals(1, TimelineScaleMath.computeDropTargetIndex(0, 120f, widths, spacing))
        assertEquals(2, TimelineScaleMath.computeDropTargetIndex(0, 260f, widths, spacing))

        assertEquals(1, TimelineScaleMath.computeDropTargetIndex(2, -120f, widths, spacing))
        assertEquals(0, TimelineScaleMath.computeDropTargetIndex(2, -300f, widths, spacing))

        assertEquals(0, TimelineScaleMath.computeDropTargetIndex(0, 500f, listOf(120f), spacing))
    }

    @Test
    fun feature4_animatedMotionStockAndNewTemplatesExist() {
        val animatedPresets = StockMediaPreset.entries.filter { it.isAnimatedVideo }
        assertTrue("Expected at least 5 animated MP4 stock presets", animatedPresets.size >= 5)
        assertTrue(animatedPresets.any { it.category == "Chroma" })

        val hookTpl = StarterTemplateCatalog.findById("tpl_reels_subscribe_hook")
        val podcastTpl = StarterTemplateCatalog.findById("tpl_podcast_split_studio")
        assertNotNull(hookTpl)
        assertNotNull(podcastTpl)
        assertTrue((hookTpl?.scenes?.size ?: 0) >= 3)
        assertTrue((podcastTpl?.bgmVolumeKeyframes?.size ?: 0) >= 3)
    }

    @Test
    fun feature5_captionRestyleAllAndProjectBundleUriRewrite() {
        val baseCaption = TextOverlayItem(text = "bhai ekdum mast video hai")
        val hormozi = VideoAutoCaptionEngine.restyleTextOverlay(
            item = baseCaption,
            style = CaptionVisualStyle.HORMOZI_BOUNCE,
            wordPopEnabled = true,
            index = 1
        )
        assertEquals("BHAI EKDUM MAST VIDEO HAI", hormozi.text)
        assertTrue(hormozi.wordHighlightEnabled)
        assertTrue(hormozi.outlineWidthDp >= 5f)

        val desi = VideoAutoCaptionEngine.restyleTextOverlay(
            item = baseCaption,
            style = CaptionVisualStyle.DESI_GOLD_GLOW,
            wordPopEnabled = false,
            index = 0
        )
        assertFalse(desi.wordHighlightEnabled)
        assertTrue(desi.glowIntensity >= 0.45f)

        val project = StudioProject(
            title = "Bundle Backup Test",
            audioTrackUriString = "file:///storage/emulated/0/Music/bgm.mp3",
            clips = listOf(
                ClipSegment(
                    orderIndex = 0,
                    uriString = "content://media/picker/101",
                    displayName = "Clip 1",
                    sourceDurationMs = 5_000L,
                    colorGrading = ColorGradingConfig(
                        customCubeLut = CustomCubeLutProfile(
                            title = "Cine",
                            cubeFilePath = "/data/user/0/app/files/luts/cine.cube"
                        )
                    )
                )
            ),
            customFonts = listOf(
                CustomFontEntry(id = "f1", displayName = "CustomBold", filePath = "/data/user/0/app/files/fonts/bold.ttf")
            )
        )

        val uris = ProjectBundleManager.collectReferencedUris(project)
        assertEquals(4, uris.size)
        assertTrue(uris.contains("content://media/picker/101"))
        assertTrue(uris.contains("/data/user/0/app/files/fonts/bold.ttf"))

        val rewritten = ProjectBundleManager.rewriteProjectUris(
            project = project,
            uriMap = mapOf(
                "content://media/picker/101" to "file:///restored/media_0.mp4",
                "/data/user/0/app/files/fonts/bold.ttf" to "/restored/media_3.ttf"
            )
        )
        assertEquals("file:///restored/media_0.mp4", rewritten.clips.first().uriString)
        assertEquals("/restored/media_3.ttf", rewritten.customFonts.first().filePath)
    }
}
