package com.example

import com.example.data.TimelinePayloadSerializer
import com.example.media.AudioVolumeEnvelope
import com.example.media.ClipNoiseReductionMath
import com.example.media.TenBandEqualizerAudioProcessor
import com.example.media.TransitionTimingMath
import com.example.model.AudioEqTenBandConfig
import com.example.model.AudioIsolationMode
import com.example.model.ClipAudioCleanupConfig
import com.example.model.ClipSegment
import com.example.model.ClipVoiceFxConfig
import com.example.model.ColorGradingConfig
import com.example.model.ColorLutPreset
import com.example.model.ProUltraClipEffects
import com.example.model.StudioProject
import com.example.model.TransitionConfig
import com.example.model.TransitionEasing
import com.example.model.TransitionPreset
import com.example.model.VoiceEffectPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AudioTransitionLutProTest {

    private fun makeClip(
        id: String = "clip_1",
        durationMs: Long = 4_000L,
        voiceFx: ClipVoiceFxConfig = ClipVoiceFxConfig(),
        audioCleanup: ClipAudioCleanupConfig = ClipAudioCleanupConfig(),
        eq: AudioEqTenBandConfig = AudioEqTenBandConfig(),
        transitionOut: TransitionConfig = TransitionConfig(),
        colorGrading: ColorGradingConfig = ColorGradingConfig()
    ): ClipSegment = ClipSegment(
        id = id,
        projectId = "proj_test",
        uriString = "file:///media/$id.mp4",
        displayName = "$id.mp4",
        sourceDurationMs = durationMs,
        trimStartMs = 0L,
        trimEndMs = durationMs,
        voiceFx = voiceFx,
        audioCleanup = audioCleanup,
        proUltraEffects = ProUltraClipEffects(audioEqTenBand = eq),
        transitionOut = transitionOut,
        colorGrading = colorGrading
    )

    @Test
    fun audioMixing_pitchSemitonesEqPresetsAndNoiseReductionWorkAccurately() {
        val neutralVoice = ClipVoiceFxConfig()
        assertFalse(neutralVoice.isActive)
        assertEquals(1.0f, neutralVoice.effectivePitchFactor(), 0.001f)

        val pitchedUp = ClipVoiceFxConfig(pitchSemitones = 12f)
        assertTrue(pitchedUp.isActive)
        assertEquals(2.0f, pitchedUp.effectivePitchFactor(), 0.01f)

        val pitchedDown = ClipVoiceFxConfig(pitchSemitones = -12f)
        assertTrue(pitchedDown.isActive)
        assertEquals(0.5f, pitchedDown.effectivePitchFactor(), 0.01f)

        val flatBank = TenBandEqualizerAudioProcessor.BandFilterBank(
            sampleRateHz = 48_000,
            channelCount = 2,
            bandsDb = AudioEqTenBandConfig.PRESETS.getValue("Flat")
        )
        assertFalse(flatBank.hasActiveBands)

        val warmBands = AudioEqTenBandConfig.PRESETS.getValue("Broadcast Warm")
        val trebleBands = AudioEqTenBandConfig.PRESETS.getValue("Treble Boost")
        assertEquals(10, warmBands.size)
        assertEquals(10, trebleBands.size)

        val warmBank = TenBandEqualizerAudioProcessor.BandFilterBank(
            sampleRateHz = 48_000,
            channelCount = 1,
            bandsDb = warmBands
        )
        assertTrue(warmBank.hasActiveBands)
        val shapedSample = warmBank.processSample(0, 0.5f)
        assertTrue(shapedSample.isFinite())

        val floorGain = ClipNoiseReductionMath.computeNoiseGateGain(envelope = 0.001f, strength = 0.85f)
        val speechGain = ClipNoiseReductionMath.computeNoiseGateGain(envelope = 0.25f, strength = 0.85f)
        assertTrue(floorGain < 0.35f)
        assertEquals(1.0f, speechGain, 0.001f)
    }

    @Test
    fun transitions_crossfadeAndSlideTimingAndAudioRampsAreConsistent() {
        val required = listOf(
            TransitionPreset.CROSS_FADE,
            TransitionPreset.SLIDE_LEFT,
            TransitionPreset.SLIDE_RIGHT,
            TransitionPreset.SLIDE_UP,
            TransitionPreset.SLIDE_DOWN,
            TransitionPreset.WIPE_LEFT,
            TransitionPreset.WIPE_RIGHT,
            TransitionPreset.ZOOM_IN
        )
        assertEquals(required.size, required.map { it.shaderModeId }.toSet().size)

        val clip = makeClip(durationMs = 5_000L)
        val crossFade = TransitionConfig(
            preset = TransitionPreset.CROSS_FADE,
            durationMs = 1_000L,
            easing = TransitionEasing.SMOOTH,
            intensity = 1.15f
        )
        val keyframes = AudioVolumeEnvelope.resolveEffectiveClipKeyframes(
            clip = clip,
            incomingTransition = crossFade,
            outgoingTransition = crossFade
        )
        assertEquals(4, keyframes.size)
        assertEquals(0.0f, keyframes.first().volume, 0.001f)
        assertEquals(0.0f, keyframes.last().volume, 0.001f)

        val slideWindow = TransitionTimingMath.computeClipTransitionWindow(
            clip = clip,
            incomingConfig = TransitionConfig(TransitionPreset.SLIDE_LEFT, durationMs = 800L),
            outgoingConfig = TransitionConfig(TransitionPreset.SLIDE_UP, durationMs = 800L)
        )
        assertTrue(slideWindow.hasAnyTransition)
        val endOut = TransitionTimingMath.evaluateFrame(slideWindow, 4_999_000L)
        assertEquals(TransitionPreset.SLIDE_UP, endOut.preset)
        assertFalse(endOut.isIncoming)
        assertTrue(endOut.progress > 0.9f)
    }

    @Test
    fun cinemaLutsAndExposure_activateConfigAndRoundTripThroughSerializer() {
        val cinemaLuts = listOf(
            ColorLutPreset.KODAK_2383,
            ColorLutPreset.ARRI_REC709,
            ColorLutPreset.BLEACH_BYPASS,
            ColorLutPreset.CYBERPUNK_NEON,
            ColorLutPreset.MATTE_CREAM
        )
        assertEquals(ColorLutPreset.entries.size, ColorLutPreset.entries.map { it.id }.toSet().size)
        assertEquals(ColorLutPreset.entries.size, ColorLutPreset.entries.map { it.shaderId }.toSet().size)

        cinemaLuts.forEach { lut ->
            assertTrue(ColorGradingConfig(lutPreset = lut, lutIntensity = 0.8f).isActive)
        }
        assertTrue(ColorGradingConfig(exposure = 0.55f).isActive)
        assertTrue(ColorGradingConfig(exposure = -0.40f).isActive)

        val clip = makeClip(
            voiceFx = ClipVoiceFxConfig(
                voiceEffect = VoiceEffectPreset.ORIGINAL,
                isolationMode = AudioIsolationMode.KEEP_VOICE,
                pitchSemitones = -3.5f,
                formantShift = 0.25f
            ),
            audioCleanup = ClipAudioCleanupConfig(
                reduceNoiseEnabled = true,
                noiseReductionStrength = 0.72f,
                deHumEnabled = true,
                voiceClarityBoost = 0.45f
            ),
            eq = AudioEqTenBandConfig(
                enabled = true,
                presetName = "Broadcast Warm",
                bandsDb = AudioEqTenBandConfig.PRESETS.getValue("Broadcast Warm")
            ),
            transitionOut = TransitionConfig(
                preset = TransitionPreset.SLIDE_LEFT,
                durationMs = 700L,
                intensity = 1.25f
            ),
            colorGrading = ColorGradingConfig(
                exposure = 0.45f,
                highlights = -0.20f,
                shadows = 0.30f,
                lutPreset = ColorLutPreset.KODAK_2383,
                lutIntensity = 0.90f
            )
        )
        val project = StudioProject(
            id = "proj_test",
            title = "Cinema Mix",
            clips = listOf(clip)
        )
        val json = TimelinePayloadSerializer.encode(project)
        val decoded = TimelinePayloadSerializer.decode("proj_test", json)!!
        val decodedClip = decoded.clips.single()

        assertEquals(-3.5f, decodedClip.voiceFx.pitchSemitones, 0.01f)
        assertEquals(AudioIsolationMode.KEEP_VOICE, decodedClip.voiceFx.isolationMode)
        assertTrue(decodedClip.audioCleanup.reduceNoiseEnabled)
        assertEquals(0.72f, decodedClip.audioCleanup.noiseReductionStrength, 0.01f)
        assertTrue(decodedClip.proUltraEffects.audioEqTenBand.enabled)
        assertEquals("Broadcast Warm", decodedClip.proUltraEffects.audioEqTenBand.presetName)
        assertEquals(TransitionPreset.SLIDE_LEFT, decodedClip.transitionOut.preset)
        assertEquals(1.25f, decodedClip.transitionOut.intensity, 0.01f)
        assertEquals(ColorLutPreset.KODAK_2383, decodedClip.colorGrading.lutPreset)
        assertEquals(0.45f, decodedClip.colorGrading.exposure, 0.01f)
    }
}
