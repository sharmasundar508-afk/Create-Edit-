package com.example

import com.example.media.AudioVolumeEnvelope
import com.example.model.ClipSegment
import com.example.model.StudioProject
import com.example.model.VolumeKeyframe
import com.example.ui.history.EditHistoryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioVolumeEnvelopeUnitTest {

    @Test
    fun evaluateGain_smoothstepInterpolationAndClamping() {
        // Empty returns clamped fallback
        assertEquals(0.75f, AudioVolumeEnvelope.evaluateGain(emptyList(), 2_000L, 0.75f), 0.0001f)
        assertEquals(1.5f, AudioVolumeEnvelope.evaluateGain(emptyList(), 2_000L, 3.0f), 0.0001f)

        // Single keyframe holds constant value
        val single = listOf(VolumeKeyframe(id = "k1", timeMs = 1_000L, volume = 0.6f))
        assertEquals(0.6f, AudioVolumeEnvelope.evaluateGain(single, 0L, 1.0f), 0.0001f)
        assertEquals(0.6f, AudioVolumeEnvelope.evaluateGain(single, 5_000L, 1.0f), 0.0001f)

        // Multi-keyframe smoothstep (intentionally unsorted input)
        val keyframes = listOf(
            VolumeKeyframe(id = "k2", timeMs = 3_000L, volume = 1.0f),
            VolumeKeyframe(id = "k1", timeMs = 1_000L, volume = 0.0f)
        )
        // Clamping outside range
        assertEquals(0.0f, AudioVolumeEnvelope.evaluateGain(keyframes, 0L, 0.5f), 0.0001f)
        assertEquals(0.0f, AudioVolumeEnvelope.evaluateGain(keyframes, 1_000L, 0.5f), 0.0001f)
        assertEquals(1.0f, AudioVolumeEnvelope.evaluateGain(keyframes, 3_000L, 0.5f), 0.0001f)
        assertEquals(1.0f, AudioVolumeEnvelope.evaluateGain(keyframes, 9_000L, 0.5f), 0.0001f)

        // Midpoint t = 0.5 -> smoothstep = 0.5
        assertEquals(0.5f, AudioVolumeEnvelope.evaluateGain(keyframes, 2_000L, 0.5f), 0.0001f)
        // Quarter t = 0.25 -> smoothstep = 0.25^2 * (3 - 0.5) = 0.15625
        assertEquals(0.15625f, AudioVolumeEnvelope.evaluateGain(keyframes, 1_500L, 0.5f), 0.0001f)
        // Three-quarters t = 0.75 -> smoothstep = 0.75^2 * (3 - 1.5) = 0.84375
        assertEquals(0.84375f, AudioVolumeEnvelope.evaluateGain(keyframes, 2_500L, 0.5f), 0.0001f)
    }

    @Test
    fun upsertRemoveAndNavigation_snapsWithinToleranceAndNavigates() {
        var kfs = emptyList<VolumeKeyframe>()
        kfs = AudioVolumeEnvelope.upsertKeyframe(kfs, timeMs = 4_000L, volume = 0.2f, maxDurationMs = 10_000L)
        kfs = AudioVolumeEnvelope.upsertKeyframe(kfs, timeMs = 1_000L, volume = 1.0f, maxDurationMs = 10_000L)
        kfs = AudioVolumeEnvelope.upsertKeyframe(kfs, timeMs = 7_500L, volume = 1.2f, maxDurationMs = 10_000L)

        // Sorted order preserved
        assertEquals(listOf(1_000L, 4_000L, 7_500L), kfs.map { it.timeMs })

        // Snaps onto 4_000L within 180ms tolerance instead of adding a duplicate
        val originalId = kfs[1].id
        kfs = AudioVolumeEnvelope.upsertKeyframe(kfs, timeMs = 4_120L, volume = 0.35f, maxDurationMs = 10_000L)
        assertEquals(3, kfs.size)
        assertEquals(originalId, kfs[1].id)
        assertEquals(0.35f, kfs[1].volume, 0.0001f)

        // Nearest / prev / next navigation
        assertNotNull(AudioVolumeEnvelope.findNearestKeyframe(kfs, 4_080L, toleranceMs = 200L))
        assertNull(AudioVolumeEnvelope.findNearestKeyframe(kfs, 5_500L, toleranceMs = 200L))
        assertEquals(1_000L, AudioVolumeEnvelope.findPreviousKeyframeTime(kfs, 4_000L))
        assertEquals(7_500L, AudioVolumeEnvelope.findNextKeyframeTime(kfs, 4_000L))
        assertNull(AudioVolumeEnvelope.findPreviousKeyframeTime(kfs, 1_000L))
        assertNull(AudioVolumeEnvelope.findNextKeyframeTime(kfs, 7_500L))

        // Delete nearest
        val afterRemove = AudioVolumeEnvelope.removeKeyframeAt(kfs, timeMs = 4_050L)
        assertEquals(2, afterRemove.size)
        assertEquals(listOf(1_000L, 7_500L), afterRemove.map { it.timeMs })
    }

    @Test
    fun presets_fadeInFadeOutInOutAndDucking() {
        val fadeIn = AudioVolumeEnvelope.buildFadeInPreset(durationMs = 8_000L, targetVolume = 0.8f, fadeDurationMs = 1_500L)
        assertEquals(2, fadeIn.size)
        assertEquals(0L, fadeIn[0].timeMs)
        assertEquals(0.0f, fadeIn[0].volume, 0.0001f)
        assertEquals(1_500L, fadeIn[1].timeMs)
        assertEquals(0.8f, fadeIn[1].volume, 0.0001f)

        val fadeOut = AudioVolumeEnvelope.buildFadeOutPreset(durationMs = 8_000L, targetVolume = 0.8f, fadeDurationMs = 1_500L)
        assertEquals(2, fadeOut.size)
        assertEquals(6_500L, fadeOut[0].timeMs)
        assertEquals(0.8f, fadeOut[0].volume, 0.0001f)
        assertEquals(8_000L, fadeOut[1].timeMs)
        assertEquals(0.0f, fadeOut[1].volume, 0.0001f)

        val inOut = AudioVolumeEnvelope.buildFadeInOutPreset(durationMs = 10_000L, targetVolume = 0.9f, fadeDurationMs = 1_200L)
        assertEquals(4, inOut.size)
        assertEquals(0.0f, AudioVolumeEnvelope.evaluateGain(inOut, 0L, 0.9f), 0.0001f)
        assertEquals(0.9f, AudioVolumeEnvelope.evaluateGain(inOut, 5_000L, 0.9f), 0.0001f)
        assertEquals(0.0f, AudioVolumeEnvelope.evaluateGain(inOut, 10_000L, 0.9f), 0.0001f)

        // Ducking preserves existing early fade-in while dipping around clip 4s..7s
        val ducked = AudioVolumeEnvelope.buildDuckingPreset(
            existing = fadeIn,
            duckStartMs = 4_000L,
            duckEndMs = 7_000L,
            normalVolume = 0.8f,
            duckVolume = 0.22f,
            rampMs = 450L,
            totalDurationMs = 12_000L
        )
        // Early fade-in kept
        assertEquals(0.0f, AudioVolumeEnvelope.evaluateGain(ducked, 0L, 0.8f), 0.0001f)
        assertEquals(0.8f, AudioVolumeEnvelope.evaluateGain(ducked, 2_000L, 0.8f), 0.0001f)
        // Inside ducking zone
        assertEquals(0.22f, AudioVolumeEnvelope.evaluateGain(ducked, 5_500L, 0.8f), 0.0001f)
        // Recovered after ramp-out
        assertEquals(0.8f, AudioVolumeEnvelope.evaluateGain(ducked, 8_000L, 0.8f), 0.0001f)
    }

    @Test
    fun splitClipKeyframes_preservesContinuityAndShiftsSecondHalf() {
        val original = listOf(
            VolumeKeyframe(id = "a", timeMs = 0L, volume = 0.0f),
            VolumeKeyframe(id = "b", timeMs = 10_000L, volume = 1.0f)
        )
        val (firstHalf, secondHalf) = AudioVolumeEnvelope.splitClipKeyframes(
            keyframes = original,
            splitOffsetEditedMs = 5_000L,
            fallbackVolume = 1.0f
        )

        assertEquals(2, firstHalf.size)
        assertEquals(0L, firstHalf.first().timeMs)
        assertEquals(5_000L, firstHalf.last().timeMs)
        assertEquals(0.5f, firstHalf.last().volume, 0.0001f)

        assertEquals(2, secondHalf.size)
        assertEquals(0L, secondHalf.first().timeMs)
        assertEquals(0.5f, secondHalf.first().volume, 0.0001f)
        assertEquals(5_000L, secondHalf.last().timeMs)
        assertEquals(1.0f, secondHalf.last().volume, 0.0001f)
    }

    @Test
    fun resolveEffectiveClipKeyframes_andTimelineRanges() {
        val legacyFadeClip = ClipSegment(
            id = "c1",
            uriString = "file:///a.mp4",
            displayName = "Clip 1",
            sourceDurationMs = 6_000L,
            trimStartMs = 0L,
            trimEndMs = 6_000L,
            volume = 0.9f,
            fadeInEnabled = true
        )
        val explicitClip = ClipSegment(
            id = "c2",
            uriString = "file:///b.mp4",
            displayName = "Clip 2",
            sourceDurationMs = 4_000L,
            trimStartMs = 0L,
            trimEndMs = 4_000L,
            fadeInEnabled = true,
            volumeKeyframes = listOf(
                VolumeKeyframe(id = "x1", timeMs = 500L, volume = 0.4f),
                VolumeKeyframe(id = "x2", timeMs = 2_000L, volume = 1.1f)
            )
        )

        val resolvedLegacy = AudioVolumeEnvelope.resolveEffectiveClipKeyframes(legacyFadeClip)
        assertEquals(2, resolvedLegacy.size)
        assertEquals(0.0f, resolvedLegacy.first().volume, 0.0001f)

        val resolvedExplicit = AudioVolumeEnvelope.resolveEffectiveClipKeyframes(explicitClip)
        assertEquals(explicitClip.volumeKeyframes, resolvedExplicit)

        val project = StudioProject(id = "p1", clips = listOf(legacyFadeClip, explicitClip))
        assertEquals(0L..6_000L, AudioVolumeEnvelope.clipTimelineRangeMs(project, "c1"))
        assertEquals(6_000L..10_000L, AudioVolumeEnvelope.clipTimelineRangeMs(project, "c2"))
        assertNull(AudioVolumeEnvelope.clipTimelineRangeMs(project, "missing"))
    }

    @Test
    fun serializeAndDeserialize_roundTripsAndSkipsMalformed() {
        val input = listOf(
            VolumeKeyframe(id = "kf-2", timeMs = 4_250L, volume = 0.225f),
            VolumeKeyframe(id = "kf-1", timeMs = 0L, volume = 1.35f)
        )
        val encoded = AudioVolumeEnvelope.serialize(input)
        val decoded = AudioVolumeEnvelope.deserialize(encoded)

        assertEquals(2, decoded.size)
        assertEquals("kf-1", decoded[0].id)
        assertEquals(0L, decoded[0].timeMs)
        assertEquals(1.35f, decoded[0].volume, 0.0005f)
        assertEquals("kf-2", decoded[1].id)
        assertEquals(4_250L, decoded[1].timeMs)
        assertEquals(0.225f, decoded[1].volume, 0.0005f)

        assertTrue(AudioVolumeEnvelope.deserialize("").isEmpty())
        val resilient = AudioVolumeEnvelope.deserialize("bad_entry;ok1|1500|0.65;ok2|notanumber|0.5")
        assertEquals(1, resilient.size)
        assertEquals("ok1", resilient[0].id)
        assertEquals(1_500L, resilient[0].timeMs)
        assertEquals(0.65f, resilient[0].volume, 0.0005f)
    }

    @Test
    fun undoRedoCoalescing_volumeKeyframeSliderDragCollapsesToOneStep() {
        var now = 5_000L
        val history = EditHistoryManager(maxStackSize = 50, coalesceWindowMs = 800L) { now }
        val base = StudioProject(
            id = "p1",
            audioTrackTitle = "Lo-Fi Beat",
            audioTrackUriString = "file:///lofi.wav",
            audioVolume = 0.8f
        )

        val step1 = base.copy(
            bgmVolumeKeyframes = AudioVolumeEnvelope.upsertKeyframe(base.bgmVolumeKeyframes, 2_000L, 0.6f, 10_000L)
        )
        val step2 = base.copy(
            bgmVolumeKeyframes = AudioVolumeEnvelope.upsertKeyframe(step1.bgmVolumeKeyframes, 2_000L, 0.25f, 10_000L)
        )

        history.recordChange(base, null, 2_000L, "BGM Vol 60%", coalesceKey = "vol_kf_bgm_20")
        now += 150L
        history.recordChange(step1, null, 2_000L, "BGM Vol 25%", coalesceKey = "vol_kf_bgm_20")

        assertEquals(1, history.meta().undoCount)
        val undone = history.undo(step2, null, 2_000L)!!
        assertTrue(undone.project.bgmVolumeKeyframes.isEmpty())

        val redone = history.redo(undone.project, null, 2_000L)!!
        assertEquals(1, redone.project.bgmVolumeKeyframes.size)
        assertEquals(0.25f, redone.project.bgmVolumeKeyframes[0].volume, 0.0001f)
    }

    @Test
    fun applyFadeDurations_andDetectFadeDurations_preserveInteriorKeyframes() {
        val interior = listOf(
            VolumeKeyframe(id = "mid1", timeMs = 4_000L, volume = 0.25f),
            VolumeKeyframe(id = "mid2", timeMs = 6_000L, volume = 1.15f)
        )
        val faded = AudioVolumeEnvelope.applyFadeDurations(
            existing = interior,
            durationMs = 10_000L,
            baseVolume = 0.9f,
            fadeInMs = 1_500L,
            fadeOutMs = 2_000L
        )

        // Interior keyframes are retained intact
        assertTrue(faded.any { it.timeMs == 4_000L && it.volume == 0.25f })
        assertTrue(faded.any { it.timeMs == 6_000L && it.volume == 1.15f })

        // Leading fade-in & trailing fade-out slopes work accurately
        assertEquals(0.0f, AudioVolumeEnvelope.evaluateGain(faded, 0L, 0.9f), 0.001f)
        assertEquals(0.0f, AudioVolumeEnvelope.evaluateGain(faded, 10_000L, 0.9f), 0.001f)

        val (detectedIn, detectedOut) = AudioVolumeEnvelope.detectFadeDurationsMs(faded, 10_000L)
        assertEquals(1_500L, detectedIn)
        assertEquals(2_000L, detectedOut)
    }

    @Test
    fun resolveEffectiveExtraTrackKeyframes_combinesFadeAndVolumeKeyframes() {
        val track = com.example.model.AdditionalAudioTrack(
            id = "vo-1",
            title = "Voiceover",
            uriString = "file:///vo.wav",
            startOffsetMs = 1_000L,
            durationMs = 8_000L,
            volume = 1.0f,
            fadeInMs = 1_000L,
            fadeOutMs = 1_200L,
            volumeKeyframes = listOf(
                VolumeKeyframe(id = "k1", timeMs = 4_000L, volume = 0.4f)
            ),
            isVoiceover = true
        )

        val effective = AudioVolumeEnvelope.resolveEffectiveExtraTrackKeyframes(track)
        assertEquals(0.0f, AudioVolumeEnvelope.evaluateGain(effective, 0L, 1.0f), 0.001f)
        assertEquals(0.4f, AudioVolumeEnvelope.evaluateGain(effective, 4_000L, 1.0f), 0.001f)
        assertEquals(0.0f, AudioVolumeEnvelope.evaluateGain(effective, 8_000L, 1.0f), 0.001f)
    }
}

