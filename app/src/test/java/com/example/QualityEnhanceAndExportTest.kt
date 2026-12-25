package com.example

import com.example.media.QualityEnhanceMath
import com.example.model.ExportBitrateTier
import com.example.model.ExportConfig
import com.example.model.QualityEnhanceConfig
import com.example.model.QualityEnhancePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QualityEnhanceAndExportTest {

    @Test
    fun mergeForExportAppliesCapCutBoostWhenClipHasNoManualEnhance() {
        val raw = QualityEnhanceConfig()
        assertFalse(raw.isActive)

        val merged = QualityEnhanceMath.mergeForExport(raw, autoEnhanceOnExport = true)
        assertTrue(merged.isActive)
        assertEquals(QualityEnhanceConfig.CAPCUT_AUTO_EXPORT_BOOST, merged)
    }

    @Test
    fun mergeForExportSoftBlendsWithoutClippingWhenManualPresetActive() {
        val ultra4k = QualityEnhanceConfig.fromPreset(QualityEnhancePreset.ULTRA_4K)
        val merged = QualityEnhanceMath.mergeForExport(ultra4k, autoEnhanceOnExport = true)

        assertTrue(merged.sharpness >= ultra4k.sharpness)
        assertTrue(merged.sharpness <= 1.0f)
        assertTrue(merged.clarity >= ultra4k.clarity)
        assertTrue(merged.clarity <= 1.0f)
        assertTrue(merged.hdrRange <= 1.0f)
    }

    @Test
    fun mergeForExportPreservesRawWhenAutoEnhanceDisabled() {
        val raw = QualityEnhanceConfig()
        val merged = QualityEnhanceMath.mergeForExport(raw, autoEnhanceOnExport = false)
        assertFalse(merged.isActive)
        assertEquals(0, QualityEnhanceMath.computeBoostScorePercent(merged))
    }

    @Test
    fun exportConfig4K60FpsCalculatesHighBitrateAndFileSize() {
        val cfg4k60 = ExportConfig(
            resolutionHeight = 2160,
            fps = 60,
            bitrateTier = ExportBitrateTier.HIGH,
            autoEnhanceQuality = true,
            useHevc = false
        )
        val cfg1080p30 = ExportConfig(
            resolutionHeight = 1080,
            fps = 30,
            bitrateTier = ExportBitrateTier.STANDARD,
            autoEnhanceQuality = true,
            useHevc = false
        )

        assertEquals("4K", cfg4k60.resolutionLabel)
        assertEquals("1080P", cfg1080p30.resolutionLabel)
        assertTrue(cfg4k60.targetVideoBitrateBps() > cfg1080p30.targetVideoBitrateBps() * 3)
        assertTrue(cfg4k60.estimateFileSizeBytes(10_000L) > cfg1080p30.estimateFileSizeBytes(10_000L))
    }
}
