package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.LocalPreferencesStore
import com.example.media.TextOverlayEngine
import com.example.model.EditorTool
import com.example.model.SocialSafeZonePlatform
import com.example.ui.components.EditorToolCatalog
import com.example.ui.components.ToolCatalogCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ToolCatalogAndPrecisionSnapTest {

    @Test
    fun `tool catalog covers every EditorTool entry without duplicates`() {
        val catalogTools = EditorToolCatalog.allTools.map { it.tool }
        assertEquals(catalogTools.size, catalogTools.toSet().size)
        assertEquals(EditorTool.entries.toSet(), catalogTools.toSet())
    }

    @Test
    fun `tool catalog keyword and category search finds expected tools`() {
        val greenResults = EditorToolCatalog.searchTools("green screen")
        assertTrue(greenResults.any { it.tool == EditorTool.CHROMA_KEY })

        val captionResults = EditorToolCatalog.searchTools("subtitles")
        assertTrue(captionResults.any { it.tool == EditorTool.AUTO_CAPTIONS })

        val audioMicResults = EditorToolCatalog.searchTools("mic", ToolCatalogCategory.AUDIO_VOICE)
        assertTrue(audioMicResults.any { it.tool == EditorTool.RECORD_VOICEOVER })
        assertTrue(audioMicResults.all { it.category == ToolCatalogCategory.AUDIO_VOICE })
    }

    @Test
    fun `preferences store persists pinned tools recent tools and safe zone`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalPreferencesStore(context)

        // Default reels favorites seeded before user customizes
        val defaults = store.loadPinnedToolIds()
        assertTrue(defaults.contains(EditorTool.SPLIT.name))
        assertTrue(defaults.contains(EditorTool.AUTO_CAPTIONS.name))

        val customPins = listOf(EditorTool.CHROMA_KEY.name, EditorTool.FILTERS.name)
        store.savePinnedToolIds(customPins)
        assertEquals(customPins, store.loadPinnedToolIds())

        val recents = listOf(EditorTool.COLOR_GRADE.name, EditorTool.TRANSITIONS.name)
        store.saveRecentToolIds(recents)
        assertEquals(recents, store.loadRecentToolIds())

        store.saveDefaultSafeZoneId(SocialSafeZonePlatform.REELS_TIKTOK.id)
        assertEquals(SocialSafeZonePlatform.REELS_TIKTOK.id, store.loadDefaultSafeZoneId())
    }

    @Test
    fun `precision snap aligns to center thirds and reels safe boundaries`() {
        // Snap to exact center
        val centerSnap = TextOverlayEngine.applyPrecisionSnap(
            x = 0.02f,
            y = -0.03f,
            safeZone = SocialSafeZonePlatform.REELS_TIKTOK
        )
        assertEquals(0f, centerSnap.x, 0.001f)
        assertEquals(0f, centerSnap.y, 0.001f)
        assertTrue(centerSnap.snappedCenterX)
        assertTrue(centerSnap.snappedCenterY)
        assertFalse(centerSnap.isOutsideSafeZone)

        // Snap to Reels right safe margin (0.58f)
        val rightMarginSnap = TextOverlayEngine.applyPrecisionSnap(
            x = 0.56f,
            y = 0.15f,
            safeZone = SocialSafeZonePlatform.REELS_TIKTOK
        )
        assertEquals(0.58f, rightMarginSnap.x, 0.001f)
        assertTrue(rightMarginSnap.snappedSafeRight)
        assertFalse(rightMarginSnap.isOutsideSafeZone)

        // Flag outside Reels safe zone when placed behind right action icons or bottom caption bar
        val dangerPos = TextOverlayEngine.applyPrecisionSnap(
            x = 0.80f,
            y = -0.78f,
            safeZone = SocialSafeZonePlatform.REELS_TIKTOK
        )
        assertTrue(dangerPos.isOutsideSafeZone)

        // Snap to Rule-of-Thirds (+0.333f) when near third line
        val thirdsSnap = TextOverlayEngine.applyPrecisionSnap(
            x = 0.32f,
            y = -0.34f,
            safeZone = SocialSafeZonePlatform.NONE
        )
        assertEquals(0.333f, thirdsSnap.x, 0.001f)
        assertEquals(-0.333f, thirdsSnap.y, 0.001f)
    }
}
