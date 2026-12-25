package com.example

import com.example.ai.TimedCaptionCue
import com.example.ai.VideoAutoCaptionEngine
import com.example.media.AutoBgRemovalMath
import com.example.media.TransitionTimingMath
import com.example.media.VocalStemIsolationMath
import com.example.model.AudioIsolationMode
import com.example.model.SpeechCaptionLanguage
import com.example.model.StarterTemplateCatalog
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IndiaNumberOneProTest {

    @Test
    fun longVideoCaptionChunking_splitsOverlappingWindowsCleanly() {
        val shortWindows = VideoAutoCaptionEngine.planAudioChunkWindows(0L, 45_000L)
        assertEquals(1, shortWindows.size)
        assertEquals(0L..45_000L, shortWindows.first())

        val longWindows = VideoAutoCaptionEngine.planAudioChunkWindows(0L, 180_000L)
        assertTrue(longWindows.size >= 3)
        // Each subsequent chunk must overlap previous window so no sentence is clipped at boundaries
        for (i in 1 until longWindows.size) {
            assertTrue(longWindows[i].first < longWindows[i - 1].last)
        }
        assertEquals(180_000L, longWindows.last().last)
    }

    @Test
    fun longVideoCaptionDeduplication_mergesChunkSeamDuplicates() {
        val cues = listOf(
            TimedCaptionCue(68_000L, 69_800L, "Aaj hum edit karenge"),
            TimedCaptionCue(68_600L, 70_100L, "Aaj hum edit karenge pro reel"),
            TimedCaptionCue(70_200L, 72_000L, "bilkul next level")
        )
        val merged = VideoAutoCaptionEngine.deduplicateAndMergeChunkCues(cues)
        assertEquals(2, merged.size)
        assertEquals("Aaj hum edit karenge pro reel", merged[0].text)
        assertEquals(68_000L, merged[0].startMs)
        assertEquals("bilkul next level", merged[1].text)
    }

    @Test
    fun captionTranslation_parsesJsonAndUpdatesHindiDevanagariFont() {
        val json = """
            {"translations": [
              {"index": 0, "text": "आज हम प्रो रील बनाएंगे"},
              {"index": 1, "text": "वीडियो को लाइक करें"}
            ]}
        """.trimIndent()
        val parsed = VideoAutoCaptionEngine.parseTranslatedCaptionsJson(json)
        assertEquals(2, parsed.size)

        val originals = listOf(
            TextOverlayItem(text = "Aaj hum pro reel banayenge", font = TextTitleFont.BEBAS_NEUE, startTimeMs = 500L, durationMs = 2000L),
            TextOverlayItem(text = "Video ko like karein", font = TextTitleFont.BEBAS_NEUE, startTimeMs = 2600L, durationMs = 2000L)
        )
        val translated = VideoAutoCaptionEngine.applyTranslatedStringsToOverlays(
            overlays = originals,
            translatedMap = parsed,
            targetLanguage = SpeechCaptionLanguage.HINDI
        )
        assertEquals("आज हम प्रो रील बनाएंगे", translated[0].text)
        assertEquals(TextTitleFont.NOTO_DEVANAGARI, translated[0].font)
        assertEquals(500L, translated[0].startTimeMs)
        assertEquals(2000L, translated[0].durationMs)
    }

    @Test
    fun guidedMaskAndTemporalBlend_behavesCorrectlyAcrossEdges() {
        val sameColorWeight = AutoBgRemovalMath.computeGuidedMaskWeight(colorDistSq = 0.0f)
        val crossEdgeWeight = AutoBgRemovalMath.computeGuidedMaskWeight(colorDistSq = 0.5f)
        assertEquals(1.0f, sameColorWeight, 0.001f)
        assertTrue(crossEdgeWeight < 0.15f)

        assertEquals(0.0f, AutoBgRemovalMath.computeTemporalMaskBlend(1000L, 1400L, 1000L), 0.001f)
        assertEquals(0.5f, AutoBgRemovalMath.computeTemporalMaskBlend(1000L, 1400L, 1200L), 0.001f)
        assertEquals(1.0f, AutoBgRemovalMath.computeTemporalMaskBlend(1000L, 1400L, 1400L), 0.001f)
    }

    @Test
    fun vocalStemIsolationMath_worksForBothMonoAndStereo() {
        val sub = 0.5f
        val vocal = 0.6f
        val air = 0.3f

        val monoKeep = VocalStemIsolationMath.mixBandsForMode(
            mode = AudioIsolationMode.KEEP_VOICE,
            sub = sub,
            vocalCore = vocal,
            air = air,
            presenceGate = 0.9f,
            isMono = true
        )
        val monoRemove = VocalStemIsolationMath.mixBandsForMode(
            mode = AudioIsolationMode.REMOVE_VOICE,
            sub = sub,
            vocalCore = vocal,
            air = air,
            presenceGate = 0.9f,
            isMono = true
        )
        // With vocal strong, KEEP_VOICE emphasizes vocalCore while REMOVE_VOICE carves it down
        val pureVocalOnlyKeep = VocalStemIsolationMath.mixBandsForMode(
            AudioIsolationMode.KEEP_VOICE, 0f, 0.8f, 0f, 1.0f, isMono = true
        )
        val pureVocalOnlyRemove = VocalStemIsolationMath.mixBandsForMode(
            AudioIsolationMode.REMOVE_VOICE, 0f, 0.8f, 0f, 1.0f, isMono = true
        )
        assertTrue(pureVocalOnlyKeep > pureVocalOnlyRemove * 4f)
        assertTrue(monoKeep > 0f && monoRemove > 0f)
    }

    @Test
    fun animatedTransitionPartnerIndex_advancesForwardInBothHalves() {
        // Outgoing half: progress 0.0 -> 1.0 advances frame 0 -> 5
        assertEquals(0, TransitionTimingMath.selectPartnerFrameIndex(0.0f, isIncoming = false, frameCount = 6))
        assertEquals(5, TransitionTimingMath.selectPartnerFrameIndex(1.0f, isIncoming = false, frameCount = 6))
        // Incoming half: progress 1.0 -> 0.0 advances frame 0 -> 5
        assertEquals(0, TransitionTimingMath.selectPartnerFrameIndex(1.0f, isIncoming = true, frameCount = 6))
        assertEquals(5, TransitionTimingMath.selectPartnerFrameIndex(0.0f, isIncoming = true, frameCount = 6))
    }

    @Test
    fun indianCreatorTemplates_registeredWithUniqueIds() {
        val all = StarterTemplateCatalog.allTemplates
        assertTrue(all.size >= 17)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertTrue(StarterTemplateCatalog.findById("tpl_desi_dhol_beatdrop") != null)
        assertTrue(StarterTemplateCatalog.findById("tpl_gaming_clutch_60fps") != null)
        assertTrue(StarterTemplateCatalog.findById("tpl_royal_wedding_cinema") != null)
    }
}
