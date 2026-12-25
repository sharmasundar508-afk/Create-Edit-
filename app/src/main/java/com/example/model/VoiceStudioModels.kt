package com.example.model

enum class VoiceEqPreset(
    val id: String,
    val displayName: String,
    val bassDb: Float,
    val lowMidDb: Float,
    val midDb: Float,
    val highMidDb: Float,
    val trebleDb: Float,
    val deEsser: Float,
    val compThresholdDb: Float,
    val compRatio: Float
) {
    STUDIO_VOICE(
        id = "studio_voice",
        displayName = "Studio Voice",
        bassDb = 2.5f,
        lowMidDb = -2.0f,
        midDb = 1.0f,
        highMidDb = 3.5f,
        trebleDb = 2.5f,
        deEsser = 0.35f,
        compThresholdDb = -18f,
        compRatio = 3.5f
    ),
    PODCAST_WARM(
        id = "podcast_warm",
        displayName = "Podcast Warm",
        bassDb = 4.5f,
        lowMidDb = 1.5f,
        midDb = -1.0f,
        highMidDb = 1.5f,
        trebleDb = 1.0f,
        deEsser = 0.30f,
        compThresholdDb = -20f,
        compRatio = 3.0f
    ),
    BROADCAST_RADIO(
        id = "broadcast_radio",
        displayName = "Broadcast Radio",
        bassDb = 5.5f,
        lowMidDb = -3.0f,
        midDb = 2.5f,
        highMidDb = 4.5f,
        trebleDb = 3.5f,
        deEsser = 0.45f,
        compThresholdDb = -24f,
        compRatio = 5.5f
    ),
    CRISP_YOUTUBE(
        id = "crisp_youtube",
        displayName = "Crisp YouTube",
        bassDb = 1.5f,
        lowMidDb = -2.5f,
        midDb = 1.5f,
        highMidDb = 4.5f,
        trebleDb = 4.0f,
        deEsser = 0.40f,
        compThresholdDb = -16f,
        compRatio = 3.2f
    ),
    RESET(
        id = "reset",
        displayName = "Reset",
        bassDb = 0f,
        lowMidDb = 0f,
        midDb = 0f,
        highMidDb = 0f,
        trebleDb = 0f,
        deEsser = 0f,
        compThresholdDb = -18f,
        compRatio = 2.0f
    )
}

enum class StudioMicModel(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val bassDb: Float,
    val lowMidDb: Float,
    val midDb: Float,
    val highMidDb: Float,
    val trebleDb: Float,
    val warmthSaturation: Float,
    val airPresence: Float,
    val deEsser: Float,
    val noiseReduction: Float,
    val gateThresholdDb: Float,
    val deReverbEnabled: Boolean,
    val compThresholdDb: Float,
    val compRatio: Float
) {
    NEUMANN_U87(
        id = "neumann_u87",
        displayName = "Neumann U87",
        subtitle = "₹3L+ Condenser • Rich Warmth & Silk Air",
        bassDb = 3.2f,
        lowMidDb = -2.6f,
        midDb = 0.8f,
        highMidDb = 3.8f,
        trebleDb = 4.2f,
        warmthSaturation = 0.44f,
        airPresence = 0.48f,
        deEsser = 0.36f,
        noiseReduction = 0.52f,
        gateThresholdDb = -50f,
        deReverbEnabled = true,
        compThresholdDb = -20f,
        compRatio = 3.8f
    ),
    SONY_C800G(
        id = "sony_c800g",
        displayName = "Sony C-800G",
        subtitle = "₹15L Tube • Crystal Studio Brilliance",
        bassDb = 3.6f,
        lowMidDb = -2.2f,
        midDb = 1.0f,
        highMidDb = 4.5f,
        trebleDb = 5.4f,
        warmthSaturation = 0.62f,
        airPresence = 0.60f,
        deEsser = 0.42f,
        noiseReduction = 0.48f,
        gateThresholdDb = -52f,
        deReverbEnabled = true,
        compThresholdDb = -21f,
        compRatio = 4.0f
    ),
    SHURE_SM7B(
        id = "shure_sm7b",
        displayName = "Broadcast SM7B",
        subtitle = "Punchy Podcast • Strong Noise Rejection",
        bassDb = 4.8f,
        lowMidDb = -3.2f,
        midDb = 1.8f,
        highMidDb = 4.0f,
        trebleDb = 2.6f,
        warmthSaturation = 0.54f,
        airPresence = 0.38f,
        deEsser = 0.40f,
        noiseReduction = 0.66f,
        gateThresholdDb = -46f,
        deReverbEnabled = true,
        compThresholdDb = -23f,
        compRatio = 4.6f
    ),
    RE20_NARRATOR(
        id = "re20_narrator",
        displayName = "RE20 Story",
        subtitle = "Clean Documentary & Storytelling Depth",
        bassDb = 3.8f,
        lowMidDb = -1.8f,
        midDb = 0.8f,
        highMidDb = 2.8f,
        trebleDb = 2.2f,
        warmthSaturation = 0.38f,
        airPresence = 0.30f,
        deEsser = 0.30f,
        noiseReduction = 0.55f,
        gateThresholdDb = -49f,
        deReverbEnabled = true,
        compThresholdDb = -19f,
        compRatio = 3.3f
    ),
    RAW_PHONE_MIC(
        id = "raw_phone_mic",
        displayName = "Raw Phone Mic",
        subtitle = "Unprocessed Mobile Microphone Capsule",
        bassDb = 0f,
        lowMidDb = 0f,
        midDb = 0f,
        highMidDb = 0f,
        trebleDb = 0f,
        warmthSaturation = 0f,
        airPresence = 0f,
        deEsser = 0f,
        noiseReduction = 0f,
        gateThresholdDb = -65f,
        deReverbEnabled = false,
        compThresholdDb = -12f,
        compRatio = 1.2f
    )
}

data class StudioVoiceAnalysis(
    val noiseFloorDb: Float,
    val speechPeakDb: Float,
    val dynamicRangeDb: Float,
    val boxyMudRatio: Float,
    val sibilanceRatio: Float,
    val summary: String
)

data class RoomNoiseProfileResult(
    val measuredFloorDb: Float,
    val recommendedGateThresholdDb: Float,
    val recommendedNoiseReduction: Float,
    val lowHumRatio: Float,
    val lowHumCutRecommended: Boolean,
    val summary: String
)

data class VoiceDspSettings(
    val noiseGateThresholdDb: Float = -58f,
    val noiseReductionAmount: Float = 0.25f,
    val deEsserAmount: Float = 0.20f,
    val deReverbEnabled: Boolean = false,
    val eqBassDb: Float = 0f,
    val eqLowMidDb: Float = 0f,
    val eqMidDb: Float = 0f,
    val eqHighMidDb: Float = 0f,
    val eqTrebleDb: Float = 0f,
    val activePreset: VoiceEqPreset = VoiceEqPreset.RESET,
    val compThresholdDb: Float = -18f,
    val compRatio: Float = 3.0f,
    val compAttackMs: Float = 12f,
    val compReleaseMs: Float = 140f,
    val limiterNormalizeEnabled: Boolean = true,
    val voiceVolume: Float = 1.0f,
    val bgmVolume: Float = 0.35f,
    val autoDuckingEnabled: Boolean = true,
    val reverbRoomSize: Float = 0.35f,
    val reverbWet: Float = 0f,
    val echoDelayMs: Float = 240f,
    val echoFeedback: Float = 0.32f,
    val echoWet: Float = 0f,
    val pitchSemitones: Float = 0f,
    val playbackSpeed: Float = 1.0f,
    val bypassOriginal: Boolean = false,
    val warmthSaturation: Float = 0f,
    val airPresence: Float = 0f,
    val studioMicModel: StudioMicModel = StudioMicModel.NEUMANN_U87,
    val hardwareNoiseSuppression: Boolean = true,
    val studioMicActive: Boolean = false,
    val learnedNoiseFloorDb: Float = -58f,
    val roomNoiseLearned: Boolean = false,
    val lowHumCutEnabled: Boolean = true,
    val autoDuckBgmOnVoiceover: Boolean = true
) {
    fun withPreset(preset: VoiceEqPreset): VoiceDspSettings = copy(
        activePreset = preset,
        eqBassDb = preset.bassDb,
        eqLowMidDb = preset.lowMidDb,
        eqMidDb = preset.midDb,
        eqHighMidDb = preset.highMidDb,
        eqTrebleDb = preset.trebleDb,
        deEsserAmount = preset.deEsser,
        compThresholdDb = preset.compThresholdDb,
        compRatio = preset.compRatio
    )

    fun withMicModel(model: StudioMicModel): VoiceDspSettings {
        val gateDb = if (roomNoiseLearned && model != StudioMicModel.RAW_PHONE_MIC) {
            maxOf(model.gateThresholdDb, (learnedNoiseFloorDb + 5.5f).coerceIn(-62f, -26f))
        } else {
            model.gateThresholdDb
        }
        return copy(
            studioMicModel = model,
            studioMicActive = model != StudioMicModel.RAW_PHONE_MIC,
            bypassOriginal = false,
            noiseGateThresholdDb = gateDb,
            noiseReductionAmount = if (roomNoiseLearned && model != StudioMicModel.RAW_PHONE_MIC) {
                maxOf(model.noiseReduction, noiseReductionAmount)
            } else {
                model.noiseReduction
            },
            deEsserAmount = model.deEsser,
            deReverbEnabled = model.deReverbEnabled,
            eqBassDb = model.bassDb,
            eqLowMidDb = model.lowMidDb,
            eqMidDb = model.midDb,
            eqHighMidDb = model.highMidDb,
            eqTrebleDb = model.trebleDb,
            warmthSaturation = model.warmthSaturation,
            airPresence = model.airPresence,
            compThresholdDb = model.compThresholdDb,
            compRatio = model.compRatio,
            limiterNormalizeEnabled = model != StudioMicModel.RAW_PHONE_MIC,
            lowHumCutEnabled = model != StudioMicModel.RAW_PHONE_MIC,
            activePreset = when (model) {
                StudioMicModel.NEUMANN_U87, StudioMicModel.SONY_C800G -> VoiceEqPreset.STUDIO_VOICE
                StudioMicModel.SHURE_SM7B -> VoiceEqPreset.BROADCAST_RADIO
                StudioMicModel.RE20_NARRATOR -> VoiceEqPreset.PODCAST_WARM
                StudioMicModel.RAW_PHONE_MIC -> VoiceEqPreset.RESET
            }
        )
    }

    companion object {
        fun studioVoiceoverDefault(model: StudioMicModel = StudioMicModel.NEUMANN_U87): VoiceDspSettings =
            VoiceDspSettings().withMicModel(model)
    }
}

data class VoiceRegionSelection(
    val startFraction: Float,
    val endFraction: Float
) {
    val minFraction: Float get() = minOf(startFraction, endFraction).coerceIn(0f, 1f)
    val maxFraction: Float get() = maxOf(startFraction, endFraction).coerceIn(0f, 1f)
    val isValid: Boolean get() = (maxFraction - minFraction) > 0.005f
}

data class VoiceSilenceConfig(
    val thresholdDb: Float = -38f,
    val minPauseMs: Int = 450
)

enum class VoiceExportFormat(
    val displayName: String,
    val extension: String,
    val mimeType: String
) {
    WAV_PCM("WAV Studio (Lossless)", "wav", "audio/wav"),
    M4A_AAC("M4A / AAC (High Quality)", "m4a", "audio/mp4")
}

sealed interface VoiceExportState {
    data object Idle : VoiceExportState
    data class Exporting(val progressPercent: Int, val stage: String) : VoiceExportState
    data class Success(
        val fileUriString: String,
        val shareUriString: String,
        val fileName: String,
        val sizeBytes: Long
    ) : VoiceExportState
    data class Error(val message: String) : VoiceExportState
}

enum class VoiceStudioTab(val label: String) {
    PRO_VOICEOVER("Voiceover"),
    CLEANUP("Cleanup"),
    EQUALIZER("5-Band EQ"),
    DYNAMICS("Dynamics"),
    MULTITRACK("BGM & Duck"),
    CREATIVE_FX("FX & Pitch")
}

data class VoiceBufferSnapshot(
    val samples: FloatArray,
    val sampleRate: Int,
    val splitMarkersFraction: List<Float> = emptyList(),
    val actionLabel: String = "Edit"
) {
    val durationMs: Long
        get() = if (sampleRate > 0) (samples.size * 1000L) / sampleRate else 0L
}
