package com.example

import com.example.media.VoiceDspChain
import com.example.media.VoiceStudioAudioMath
import com.example.model.StudioMicModel
import com.example.model.VoiceDspSettings
import com.example.model.VoiceEqPreset
import com.example.model.VoiceSilenceConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class VoiceStudioDspTest {

    private val sampleRate = 44_100

    private fun sineWave(freqHz: Double, durationSec: Double, amplitude: Float): FloatArray {
        val count = (sampleRate * durationSec).toInt()
        return FloatArray(count) { i ->
            (sin(2.0 * PI * freqHz * i / sampleRate) * amplitude).toFloat()
        }
    }

    private fun rms(samples: FloatArray, from: Int = 0, to: Int = samples.size): Float {
        if (to <= from) return 0f
        var sumSq = 0.0
        for (i in from until to) {
            val s = samples[i].toDouble()
            sumSq += s * s
        }
        return sqrt(sumSq / (to - from)).toFloat()
    }

    @Test
    fun eqPresetsPopulateAllFiveBandsAndDynamics() {
        val studio = VoiceDspSettings().withPreset(VoiceEqPreset.STUDIO_VOICE)
        assertEquals(VoiceEqPreset.STUDIO_VOICE, studio.activePreset)
        assertTrue(studio.eqHighMidDb > 0f)
        assertTrue(studio.compRatio >= 3.0f)

        val reset = studio.withPreset(VoiceEqPreset.RESET)
        assertEquals(0f, reset.eqBassDb, 0.001f)
        assertEquals(0f, reset.eqMidDb, 0.001f)
        assertEquals(0f, reset.eqTrebleDb, 0.001f)
    }

    @Test
    fun noiseGateAttenuatesLowLevelFloorWhilePreservingSpeech() {
        val chain = VoiceDspChain(sampleRate)
        val settings = VoiceDspSettings(
            noiseGateThresholdDb = -30f,
            noiseReductionAmount = 0.9f,
            compRatio = 1.0f,
            limiterNormalizeEnabled = false
        )
        // Very quiet fan hum (-46 dBFS approx)
        val quietHum = sineWave(180.0, 0.4, 0.005f)
        val processedQuiet = FloatArray(quietHum.size) { i ->
            chain.processSample(quietHum[i], 0f, settings)
        }
        // Check tail once gate envelope settles
        val inRms = rms(quietHum, quietHum.size / 2)
        val outRms = rms(processedQuiet, processedQuiet.size / 2)
        assertTrue("Noise gate should attenuate quiet floor (in=$inRms, out=$outRms)", outRms < inRms * 0.5f)
    }

    @Test
    fun bypassOriginalReturnsRawMixWithoutDspColoration() {
        val chain = VoiceDspChain(sampleRate)
        val settings = VoiceDspSettings(
            eqBassDb = 12f,
            reverbWet = 0.9f,
            voiceVolume = 0.8f,
            bgmVolume = 0.25f,
            bypassOriginal = true
        )
        val out = chain.processSample(voiceIn = 0.5f, bgmIn = 0.4f, settings = settings)
        assertEquals(0.5f * 0.8f + 0.4f * 0.25f, out, 0.0001f)
    }

    @Test
    fun autoDuckingLowersBackgroundMusicDuringVoiceSpeech() {
        val bgmOnly = sineWave(440.0, 0.5, 0.5f)
        val loudVoice = sineWave(220.0, 0.5, 0.5f)
        val silenceVoice = FloatArray(bgmOnly.size) { 0f }

        val duckOn = VoiceDspSettings(
            noiseReductionAmount = 0f,
            deEsserAmount = 0f,
            compRatio = 1.0f,
            limiterNormalizeEnabled = false,
            voiceVolume = 0.0f, // isolate ducked BGM output
            bgmVolume = 1.0f,
            autoDuckingEnabled = true
        )

        val chainSilent = VoiceDspChain(sampleRate)
        val bgmWhenSilent = FloatArray(bgmOnly.size) { i ->
            chainSilent.processSample(silenceVoice[i], bgmOnly[i], duckOn)
        }

        val chainSpeaking = VoiceDspChain(sampleRate)
        val bgmWhenSpeaking = FloatArray(bgmOnly.size) { i ->
            chainSpeaking.processSample(loudVoice[i], bgmOnly[i], duckOn)
        }

        val rmsSilent = rms(bgmWhenSilent, bgmOnly.size / 2)
        val rmsSpeaking = rms(bgmWhenSpeaking, bgmOnly.size / 2)
        assertTrue(
            "Auto-ducking should attenuate BGM when voice is active (silent=$rmsSilent, speaking=$rmsSpeaking)",
            rmsSpeaking < rmsSilent * 0.5f
        )
    }

    @Test
    fun autoRemoveSilenceCutsLongDeadAirBetweenSpeechSegments() {
        val speechA = sineWave(300.0, 0.5, 0.45f)
        val deadAir = FloatArray((sampleRate * 1.0).toInt()) { 0f }
        val speechB = sineWave(350.0, 0.5, 0.45f)
        val combined = speechA + deadAir + speechB

        val (trimmed, removedCount) = VoiceStudioAudioMath.autoRemoveSilence(
            samples = combined,
            sampleRate = sampleRate,
            config = VoiceSilenceConfig(thresholdDb = -36f, minPauseMs = 400)
        )

        assertEquals(1, removedCount)
        assertTrue(
            "Silence removal should shorten buffer significantly (${trimmed.size} vs ${combined.size})",
            trimmed.size < combined.size - (sampleRate * 0.6).toInt()
        )
    }

    @Test
    fun trimAndDeleteRegionProduceExpectedLengths() {
        val source = FloatArray(10_000) { 0.3f }
        val trimmed = VoiceStudioAudioMath.trimRegion(source, 0.25f, 0.75f)
        assertEquals(5_000, trimmed.size)

        val deleted = VoiceStudioAudioMath.deleteRegion(source, 0.2f, 0.5f)
        assertEquals(7_000, deleted.size)
    }

    @Test
    fun offlineRenderSupportsSpeedChangeAndNormalizationWithoutClipping() {
        val voice = sineWave(280.0, 0.4, 0.25f)
        val bgm = sineWave(180.0, 0.4, 0.15f)
        val settings = VoiceDspSettings()
            .withPreset(VoiceEqPreset.BROADCAST_RADIO)
            .copy(
                playbackSpeed = 1.5f,
                reverbWet = 0.2f,
                echoWet = 0.15f,
                limiterNormalizeEnabled = true
            )

        val rendered = VoiceStudioAudioMath.renderOfflineMix(
            voiceSamples = voice,
            bgmSamples = bgm,
            sampleRate = sampleRate,
            settings = settings
        )

        assertTrue(rendered.isNotEmpty())
        val expectedLen = (voice.size / 1.5f).toInt()
        assertTrue(abs(rendered.size - expectedLen) <= 4)
        val peak = rendered.maxOf { abs(it) }
        assertTrue("Normalized render should be audible and unclipped (peak=$peak)", peak in 0.4f..0.99f)
    }

    @Test
    fun wavEncodeAndDecodeRoundTripPreservesSampleRateAndPcm() {
        val original = sineWave(440.0, 0.1, 0.6f)
        val wavBytes = VoiceStudioAudioMath.encodeWavBytes(original, sampleRate)

        assertEquals('R'.code.toByte(), wavBytes[0])
        assertEquals('I'.code.toByte(), wavBytes[1])
        assertEquals('F'.code.toByte(), wavBytes[2])
        assertEquals('F'.code.toByte(), wavBytes[3])

        val decoded = VoiceStudioAudioMath.decodeWavBytes(wavBytes)
        assertNotNull(decoded)
        val (samples, decodedSr) = decoded!!
        assertEquals(sampleRate, decodedSr)
        assertEquals(original.size, samples.size)
        for (i in 0 until original.size step 50) {
            assertEquals(original[i], samples[i], 0.002f)
        }
    }

    @Test
    fun studioMicModelsCalibrateWarmthAirAndRawBypass() {
        val u87 = VoiceDspSettings().withMicModel(StudioMicModel.NEUMANN_U87)
        assertEquals(StudioMicModel.NEUMANN_U87, u87.studioMicModel)
        assertTrue(u87.studioMicActive)
        assertTrue(u87.warmthSaturation > 0.3f)
        assertTrue(u87.airPresence > 0.3f)
        assertTrue(u87.deReverbEnabled)
        assertTrue(u87.compRatio >= 3.5f)

        val c800 = VoiceDspSettings().withMicModel(StudioMicModel.SONY_C800G)
        assertTrue(c800.airPresence >= u87.airPresence)

        val raw = c800.withMicModel(StudioMicModel.RAW_PHONE_MIC)
        assertEquals(0f, raw.warmthSaturation, 0.001f)
        assertEquals(0f, raw.airPresence, 0.001f)
        assertTrue(!raw.studioMicActive && !raw.limiterNormalizeEnabled)
    }

    @Test
    fun analyzeAndAutoAdjustVoiceDetectsNoiseFloorAndMastersMobileRecording() {
        // Simulate typical raw phone voiceover: quiet noisy room segment + thin/boxy speech bursts
        val noisyPause = sineWave(140.0, 0.35, 0.012f)
        val rawSpeech = FloatArray((sampleRate * 0.7).toInt()) { i ->
            val t = i.toDouble() / sampleRate
            // Fundamental + boxy 320Hz room resonance + speech harmonic
            (sin(2.0 * PI * 190.0 * t) * 0.16 +
                sin(2.0 * PI * 320.0 * t) * 0.22 +
                sin(2.0 * PI * 2400.0 * t) * 0.06).toFloat()
        }
        val combined = noisyPause + rawSpeech + noisyPause

        val (adjusted, analysis) = VoiceStudioAudioMath.analyzeAndAutoAdjustVoice(
            samples = combined,
            sampleRate = sampleRate,
            baseModel = StudioMicModel.NEUMANN_U87
        )

        assertTrue("Noise floor should be measured cleanly (${analysis.noiseFloorDb})", analysis.noiseFloorDb in -80f..-25f)
        assertTrue("Boxy mud ratio should trigger low-mid cut (${adjusted.eqLowMidDb})", adjusted.eqLowMidDb < 0f)
        assertTrue("Auto-adjusted gate should sit above room noise floor (${adjusted.noiseGateThresholdDb} vs ${analysis.noiseFloorDb})", adjusted.noiseGateThresholdDb >= analysis.noiseFloorDb)
        assertTrue("Auto-adjusted settings should enable warmth & air", adjusted.warmthSaturation > 0.25f && adjusted.airPresence > 0.25f)
        assertTrue(analysis.summary.contains("Neumann U87"))

        val mastered = VoiceStudioAudioMath.renderOfflineMix(
            voiceSamples = combined,
            bgmSamples = null,
            sampleRate = sampleRate,
            settings = adjusted
        )
        val peak = mastered.maxOf { abs(it) }
        assertTrue("Mastered studio voiceover must be crisp & unclipped (peak=$peak)", peak in 0.45f..0.99f)
    }

    @Test
    fun warmthAndAirExcitersProcessAudioCleanlyWithinBounds() {
        val chain = VoiceDspChain(sampleRate)
        val settings = VoiceDspSettings.studioVoiceoverDefault(StudioMicModel.SONY_C800G).copy(
            warmthSaturation = 0.75f,
            airPresence = 0.75f,
            limiterNormalizeEnabled = true
        )
        val input = sineWave(220.0, 0.25, 0.35f)
        val out = FloatArray(input.size) { i -> chain.processSample(input[i], 0f, settings) }
        val peak = out.maxOf { abs(it) }
        val rmsOut = rms(out, out.size / 4)
        assertTrue("Processed studio vocal should be strong and never clip (peak=$peak, rms=$rmsOut)", peak in 0.1f..0.99f && rmsOut > 0.05f)
    }
}
