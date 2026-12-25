package com.example

import com.example.media.TimelineScaleMath
import com.example.model.AspectRatioOption
import com.example.model.ExportBitrateTier
import com.example.model.ExportConfig
import com.example.model.ExportPreset
import com.example.model.StarterTemplateCatalog
import com.example.model.TemplateCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ExportTimelineAndTemplatesTest {

    @Test
    fun exportConfig4k60ComputesEvenHardwareDimensionsAndHighBitrate() {
        val master = ExportPreset.MASTER_4K_60.toExportConfig()
        assertEquals(2160, master.resolutionHeight)
        assertEquals(60, master.fps)
        assertEquals("4K", master.resolutionLabel)
        assertEquals("H.265 HEVC", master.codecLabel)
        assertEquals(320, master.audioBitrateKbps)
        assertTrue(master.highPrecisionOverlays)

        val (w16, h16) = master.outputDimensionsFor(AspectRatioOption.RATIO_16_9)
        assertEquals(3840, w16)
        assertEquals(2160, h16)
        assertEquals(0, w16 % 2)
        assertEquals(0, h16 % 2)

        val (w9, h9) = master.outputDimensionsFor(AspectRatioOption.RATIO_9_16)
        assertEquals(0, w9 % 2)
        assertEquals(2160, h9)

        val h264Config = ExportConfig(
            resolutionHeight = 2160,
            fps = 60,
            bitrateTier = ExportBitrateTier.HIGH,
            useHevc = false,
            audioBitrateKbps = 256
        )
        val hevcConfig = h264Config.copy(useHevc = true)
        assertTrue(hevcConfig.targetVideoBitrateBps() < h264Config.targetVideoBitrateBps())
        assertTrue(h264Config.estimateFileSizeBytes(10_000L) > 20_000_000L)
    }

    @Test
    fun timelinePinchZoomKeepsFocalTimestampAnchored() {
        val density = 3.0f
        val startZoom = 52f
        val startScrollPx = 420f
        val centroidX = 360f

        val anchorSecondsBefore = (startScrollPx + centroidX) / (startZoom * density)
        val (newZoom, newScrollPx) = TimelineScaleMath.computePinchZoom(
            currentZoomDpPerSec = startZoom,
            zoomGestureFactor = 1.4f,
            currentScrollPx = startScrollPx,
            centroidViewportX = centroidX,
            density = density
        )
        assertTrue(newZoom > startZoom)
        val anchorSecondsAfter = (newScrollPx + centroidX) / (newZoom * density)
        assertTrue(abs(anchorSecondsAfter - anchorSecondsBefore) < 0.01f)
    }

    @Test
    fun timelineAdaptiveRulerAndFitToScreenBehaveAcrossZoomRange() {
        val (majorHigh, minorHigh) = TimelineScaleMath.adaptiveRulerStepMs(150f)
        assertEquals(500L, majorHigh)
        assertEquals(100L, minorHigh)

        val (majorLow, minorLow) = TimelineScaleMath.adaptiveRulerStepMs(20f)
        assertEquals(10_000L, majorLow)
        assertEquals(2000L, minorLow)

        val fit = TimelineScaleMath.computeFitToScreenZoom(totalDurationMs = 10_000L, viewportWidthDp = 360f)
        assertTrue(fit in TimelineScaleMath.MIN_DP_PER_SEC..TimelineScaleMath.MAX_DP_PER_SEC)
    }

    @Test
    fun starterTemplateCatalogProvidesValidMultiSceneTemplatesAcrossCategories() {
        val all = StarterTemplateCatalog.allTemplates
        assertTrue(all.size >= 6)
        assertEquals(all.size, all.map { it.id }.toSet().size)

        all.forEach { tpl ->
            assertTrue("Template ${tpl.id} must have >= 2 scenes", tpl.scenes.size >= 2)
            assertTrue("Template ${tpl.id} must have duration > 5s", tpl.totalDurationMs >= 5000L)
            assertTrue("Template ${tpl.id} must have text overlays", tpl.textOverlays.isNotEmpty())
            assertNotNull(StarterTemplateCatalog.findById(tpl.id))
        }

        assertTrue(StarterTemplateCatalog.filterByCategory(TemplateCategory.REELS).isNotEmpty())
        assertTrue(StarterTemplateCatalog.filterByCategory(TemplateCategory.CINEMATIC).isNotEmpty())
        assertTrue(StarterTemplateCatalog.filterByCategory(TemplateCategory.YOUTUBE).isNotEmpty())
        assertTrue(StarterTemplateCatalog.filterByCategory(TemplateCategory.PROMO).isNotEmpty())
        assertTrue(StarterTemplateCatalog.filterByCategory(TemplateCategory.VLOG).isNotEmpty())
    }
}
