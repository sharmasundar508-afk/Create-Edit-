package com.example

import com.example.data.AutoTrendingTemplateSyncManager
import com.example.media.BeatDetectorEngine
import com.example.media.DevicePerformanceTuner
import com.example.media.MutableTransform3D
import com.example.media.OfflineAudioSynthesizer
import com.example.media.SoundEffectsCatalog
import com.example.media.ThermalHealth
import com.example.media.Transform3DEngine
import com.example.model.StarterTemplateCatalog
import com.example.model.StudioProject
import com.example.model.TemplateCategory
import com.example.model.TemplateFeedFilter
import com.example.model.Transform3DConfig
import com.example.model.VideoEffectType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupInitializationUnitTest {

    @Test
    fun startupCatalogsAndSpecs_initializeWithoutError() {
        val templates = StarterTemplateCatalog.allTemplates
        assertTrue("Expected non-empty starter templates", templates.isNotEmpty())
        val filtered = StarterTemplateCatalog.searchAndFilter(
            feedFilter = TemplateFeedFilter.TRENDING,
            category = TemplateCategory.ALL,
            query = ""
        )
        assertTrue("Expected trending filter results", filtered.isNotEmpty())

        assertTrue("Expected audio specs", OfflineAudioSynthesizer.specs.isNotEmpty())
        assertTrue("Expected sound effects catalog specs", SoundEffectsCatalog.allSpecs.isNotEmpty())
        assertTrue("Expected video effects", VideoEffectType.entries.size >= 68)
    }

    @Test
    fun devicePerformanceTunerAnd3DEngine_evaluateCleanly() {
        val profile = DevicePerformanceTuner.computeProfileFromSpecs(
            deviceName = "Pixel Studio",
            totalRamMb = 8192,
            availableRamMb = 4096,
            cpuCores = 8,
            glesVersion = "3.2",
            thermalHealth = ThermalHealth.COOL,
            h264MaxHeight = 2160,
            h264Supports60Fps = true,
            hevcHardwareSupported = true,
            hevcMaxHeight = 2160
        )
        assertTrue(profile.performanceScore in 15..100)

        val out = MutableTransform3D()
        Transform3DEngine.evaluateLocalInto(
            config = Transform3DConfig(enabled = true, posZ = -0.25f, rotY = 18f),
            timeMs = 500L,
            sortedKeyframes = emptyList(),
            out = out
        )
        assertEquals(18f, out.rotY, 0.01f)
    }

    @Test
    fun beatDetectorAndTrendingCache_workWithoutThrows() {
        val peaks = listOf(0.1f, 0.9f, 0.2f, 0.1f, 0.85f, 0.15f, 0.92f, 0.2f)
        val beats = BeatDetectorEngine.detectBeats(peaks, totalDurationMs = 4_000L)
        assertFalse(beats.isEmpty())

        val emptyCache = AutoTrendingTemplateSyncManager.decodeCachePayload("")
        assertTrue(emptyCache.templates.isEmpty())
        val project = StudioProject(title = "Startup Safe Test")
        assertEquals("Startup Safe Test", project.title)
    }
}
