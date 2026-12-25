package com.example.media

import android.content.Context
import android.net.Uri
import com.example.model.AudioTrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Royalty-Free Offline Studio Music & Beat Synthesizer.
 * Provides 36 multi-genre creator music tracks (Reels Phonk, Desi Fusion, Vlog, Gaming,
 * Cinematic, Lo-Fi, Hip-Hop, Pop) + 8 core SFX + 124 pro Sound FX (168 built-in tracks total).
 * Synthesizes 44.1kHz 16-bit Stereo PCM WAV files lazily on demand for zero startup stall,
 * instant preview playback, waveform extraction, and lossless Media3 export mixing.
 */
object OfflineAudioSynthesizer {

    data class TrackSpec(
        val id: String,
        val title: String,
        val categoryTag: String,
        val durationSec: Int,
        val bpm: Double,
        val rootHz: Double,
        val style: Style,
        val isSfx: Boolean = false
    )

    enum class Style {
        CYBER_SYNTH,
        LOFI_BEAT,
        CINEMATIC_SUB,
        NEON_ARP,
        AMBIENT_PAD,
        TRAP_GROOVE,
        DRIFT_PHONK,
        BRAZIL_FUNK,
        HYPERPOP_RUSH,
        DESI_LOFI_SITAR,
        BOLLYWOOD_STRINGS,
        BHANGRA_DHOL,
        ACOUSTIC_VLOG,
        COFFEE_JAZZ_HOP,
        TROPICAL_HOUSE,
        ESPORTS_DUBSTEP,
        CYBER_DARKWAVE,
        ANIME_FIGHT_SYNTH,
        EPIC_TRAILER_BRASS,
        MINIMAL_PIANO,
        GYM_PHONK_BEAST,
        SYNTHWAVE_OUTRUN,
        DESI_GARBA_NAVRATRI,
        DESI_ROMANTIC_ACOUSTIC,
        DESI_GULLY_HIPHOP,
        KPOP_DANCE_POP,
        DARK_HORROR_SUSPENSE,
        LOFI_RAINY_STUDY,
        CYBER_BOSS_FIGHT,
        WORKOUT_HIIT_DRUMLINE,
        INDIE_ROADTRIP_GUITAR,
        LUXURY_FASHION_TRAP,
        ORCHESTRAL_VICTORY,
        ANIME_SAD_PIANO,
        SLAP_HOUSE_BASS,
        RETRO_8BIT_ARCADE,
        SFX_WHOOSH,
        SFX_POP,
        SFX_SHUTTER,
        SFX_GLITCH_HIT,
        SFX_BASS_DROP,
        SFX_DING,
        SFX_RISER,
        SFX_CLICK
    }

    val specs: List<TrackSpec> = listOf(
        // Trending Reels & Phonk
        TrackSpec("drift_phonk_808", "Drift Phonk Cowbell 808", "Reels • Phonk • 130 BPM", 18, 130.0, 61.74, Style.DRIFT_PHONK),
        TrackSpec("brazil_funk_bounce", "Montagem Funk Bounce", "Reels • Viral • 132 BPM", 16, 132.0, 58.27, Style.BRAZIL_FUNK),
        TrackSpec("hyperpop_rush", "Hyperpop Glitch Rush", "Reels • Fast • 148 BPM", 16, 148.0, 146.83, Style.HYPERPOP_RUSH),

        // Desi & Indian Creator Fusion
        TrackSpec("desi_lofi_sitar", "Desi Lo-Fi Sitar Chill", "Desi • Chill • 84 BPM", 20, 84.0, 130.81, Style.DESI_LOFI_SITAR),
        TrackSpec("bollywood_strings", "Desi Cinema Strings", "Desi • Emotional • 92 BPM", 20, 92.0, 110.0, Style.BOLLYWOOD_STRINGS),
        TrackSpec("bhangra_dhol_energy", "Bhangra Dhol Energy", "Desi • Dance • 128 BPM", 16, 128.0, 98.0, Style.BHANGRA_DHOL),

        // Vlog & Lifestyle
        TrackSpec("sunny_acoustic_vlog", "Sunny Acoustic Vlog", "Vlog • Upbeat • 108 BPM", 18, 108.0, 164.81, Style.ACOUSTIC_VLOG),
        TrackSpec("coffee_jazz_hop", "Coffee Shop Jazz Hop", "Vlog • Lo-Fi • 88 BPM", 18, 88.0, 138.59, Style.COFFEE_JAZZ_HOP),
        TrackSpec("tropical_travel_house", "Tropical Travel House", "Vlog • Travel • 120 BPM", 18, 120.0, 123.47, Style.TROPICAL_HOUSE),

        // Gaming & Montage
        TrackSpec("esports_dubstep", "Esports Montage Drop", "Gaming • Bass • 140 BPM", 16, 140.0, 55.0, Style.ESPORTS_DUBSTEP),
        TrackSpec("cyber_darkwave", "Cyberpunk Darkwave", "Gaming • Synth • 118 BPM", 18, 118.0, 73.42, Style.CYBER_DARKWAVE),
        TrackSpec("anime_fight_synth", "Anime AMV Hyper Synth", "Gaming • Anime • 150 BPM", 16, 150.0, 164.81, Style.ANIME_FIGHT_SYNTH),

        // Cinematic & Documentary
        TrackSpec("epic_trailer_brass", "Epic Trailer Brass", "Cinematic • Trailer • 96 BPM", 18, 96.0, 65.41, Style.EPIC_TRAILER_BRASS),
        TrackSpec("minimal_emotional_piano", "Emotional Piano Story", "Cinematic • Piano • 74 BPM", 20, 74.0, 130.81, Style.MINIMAL_PIANO),

        // Core Studio Classics
        TrackSpec("cyber_drift", "Cyber Drift Synth", "Electronic • 124 BPM", 16, 124.0, 110.0, Style.CYBER_SYNTH),
        TrackSpec("lofi_vinyl", "Lo-Fi Midnight Tape", "Chill • 82 BPM", 16, 82.0, 146.83, Style.LOFI_BEAT),
        TrackSpec("cinema_sub", "Cinematic Sub Pulse", "Cinematic • 96 BPM", 14, 96.0, 65.41, Style.CINEMATIC_SUB),
        TrackSpec("neon_arp", "Neon Action Arp", "Reels • Upbeat • 132 BPM", 16, 132.0, 130.81, Style.NEON_ARP),
        TrackSpec("ambient_horizon", "Horizon Pad Wash", "Ambient • 72 BPM", 18, 72.0, 98.0, Style.AMBIENT_PAD),
        TrackSpec("trap_groove", "808 Studio Groove", "Hip-Hop • 140 BPM", 16, 140.0, 55.0, Style.TRAP_GROOVE),

        // Expanded Pro Creator Library (16 New Tracks)
        TrackSpec("gym_phonk_beast", "Gym Phonk Beast 808", "Reels • Phonk • 138 BPM", 18, 138.0, 58.27, Style.GYM_PHONK_BEAST),
        TrackSpec("synthwave_outrun_80s", "Synthwave Outrun 80s", "Reels • Pop • Synthwave • 118 BPM", 18, 118.0, 110.0, Style.SYNTHWAVE_OUTRUN),
        TrackSpec("desi_garba_navratri", "Desi Garba Navratri Beat", "Desi • Dance • 126 BPM", 18, 126.0, 130.81, Style.DESI_GARBA_NAVRATRI),
        TrackSpec("desi_romantic_acoustic", "Desi Romantic Guitar & Flute", "Desi • Chill • 86 BPM", 20, 86.0, 146.83, Style.DESI_ROMANTIC_ACOUSTIC),
        TrackSpec("desi_gully_hiphop", "Desi Gully Hip-Hop 808", "Desi • Hip-Hop • 98 BPM", 18, 98.0, 61.74, Style.DESI_GULLY_HIPHOP),
        TrackSpec("kpop_dance_pop", "Neon K-Pop Dance Drop", "Reels • Pop • 128 BPM", 16, 128.0, 138.59, Style.KPOP_DANCE_POP),
        TrackSpec("dark_horror_suspense", "Dark Horror Suspense Pulse", "Cinematic • Horror • 76 BPM", 20, 76.0, 46.25, Style.DARK_HORROR_SUSPENSE),
        TrackSpec("lofi_rainy_study", "Lo-Fi Rainy Study Rhodes", "Chill • Vlog • 78 BPM", 20, 78.0, 130.81, Style.LOFI_RAINY_STUDY),
        TrackSpec("cyber_boss_fight", "Cyber Boss Fight Bass", "Gaming • Bass • 144 BPM", 16, 144.0, 55.0, Style.CYBER_BOSS_FIGHT),
        TrackSpec("workout_hiit_drumline", "Workout HIIT Drumline", "Reels • Action • 134 BPM", 16, 134.0, 65.41, Style.WORKOUT_HIIT_DRUMLINE),
        TrackSpec("indie_roadtrip_guitar", "Indie Roadtrip Guitar", "Vlog • Travel • 114 BPM", 18, 114.0, 164.81, Style.INDIE_ROADTRIP_GUITAR),
        TrackSpec("luxury_fashion_trap", "Luxury Runway Trap Beat", "Hip-Hop • Reels • 122 BPM", 18, 122.0, 58.27, Style.LUXURY_FASHION_TRAP),
        TrackSpec("orchestral_victory_score", "Orchestral Victory Rise", "Cinematic • Epic • 104 BPM", 18, 104.0, 98.0, Style.ORCHESTRAL_VICTORY),
        TrackSpec("anime_sad_piano_strings", "Anime Sad Piano & Strings", "Cinematic • Chill • 76 BPM", 20, 76.0, 116.54, Style.ANIME_SAD_PIANO),
        TrackSpec("brazilian_slap_house", "Slap House Club Bounce", "Gaming • Pop • 126 BPM", 16, 126.0, 55.0, Style.SLAP_HOUSE_BASS),
        TrackSpec("retro_8bit_arcade", "Retro 8-Bit Arcade Chip", "Gaming • Vlog • 142 BPM", 16, 142.0, 196.0, Style.RETRO_8BIT_ARCADE),

        // Core Quick Sound FX
        TrackSpec("sfx_whoosh", "Cinematic Whoosh", "SFX • Transition", 2, 120.0, 220.0, Style.SFX_WHOOSH, true),
        TrackSpec("sfx_pop", "Bubble Pop", "SFX • UI / Text", 1, 120.0, 520.0, Style.SFX_POP, true),
        TrackSpec("sfx_shutter", "Camera Shutter", "SFX • Photo", 1, 120.0, 800.0, Style.SFX_SHUTTER, true),
        TrackSpec("sfx_glitch_hit", "Cyber Glitch Hit", "SFX • Impact", 2, 120.0, 180.0, Style.SFX_GLITCH_HIT, true),
        TrackSpec("sfx_bass_drop", "808 Bass Drop", "SFX • Epic Drop", 3, 120.0, 110.0, Style.SFX_BASS_DROP, true),
        TrackSpec("sfx_ding", "Magic Chime Ding", "SFX • Notification", 2, 120.0, 1046.5, Style.SFX_DING, true),
        TrackSpec("sfx_riser", "Tension Riser", "SFX • Buildup", 3, 120.0, 140.0, Style.SFX_RISER, true),
        TrackSpec("sfx_click", "Crisp Switch Click", "SFX • Beat / UI", 1, 120.0, 900.0, Style.SFX_CLICK, true)
    )

    val musicGenres: List<String> = listOf("All", "Reels", "Desi", "Vlog", "Gaming", "Cinematic", "Chill", "Hip-Hop", "Pop")

    private const val NATIVE_SAMPLE_RATE = 44100
    private const val NATIVE_CHANNELS = 2
    private val synthLock = Any()

    fun builtInMusicCount(): Int = specs.count { !it.isSfx }

    fun builtInSfxCount(): Int = specs.count { it.isSfx } + SoundEffectsCatalog.allSpecs.size

    suspend fun getOrCreateLibrary(context: Context): List<AudioTrackItem> = withContext(Dispatchers.IO) {
        val dir = runCatching { File(context.filesDir, "audio_library").apply { mkdirs() } }
            .getOrNull() ?: return@withContext emptyList()
        val coreTracks = specs.map { spec ->
            val outFile = File(dir, "${spec.id}.wav")
            AudioTrackItem(
                id = spec.id,
                title = spec.title,
                categoryTag = spec.categoryTag,
                durationMs = spec.durationSec * 1000L,
                uriString = Uri.fromFile(outFile).toString(),
                isBuiltIn = true,
                isSoundFx = spec.isSfx
            )
        }
        val sfx42 = SoundEffectsCatalog.buildAudioTrackItems(dir)
        coreTracks + sfx42
    }

    suspend fun ensureTrackFileReady(context: Context, track: AudioTrackItem): AudioTrackItem =
        withContext(Dispatchers.IO) {
            ensureTrackIdReadySync(context, track.id)?.let { readyFile ->
                return@withContext track.copy(uriString = Uri.fromFile(readyFile).toString())
            }
            track
        }

    fun ensureBuiltInUriReadySync(context: Context, uriString: String): Boolean {
        val sfxId = SoundEffectsCatalog.findSpecIdFromUri(uriString)
        if (sfxId != null) {
            return SoundEffectsCatalog.ensureTrackSynthesized(context, sfxId) != null
        }
        val fileName = uriString.substringAfterLast('/').substringBefore('?')
        if (!fileName.endsWith(".wav")) return true
        val trackId = fileName.removeSuffix(".wav")
        if (specs.any { it.id == trackId }) {
            return ensureTrackIdReadySync(context, trackId) != null
        }
        return true
    }

    private fun ensureTrackIdReadySync(context: Context, trackId: String): File? {
        SoundEffectsCatalog.ensureTrackSynthesized(context, trackId)?.let { return it }
        val spec = specs.firstOrNull { it.id == trackId } ?: return null
        val dir = runCatching { File(context.filesDir, "audio_library").apply { mkdirs() } }.getOrNull()
            ?: return null
        val outFile = File(dir, "${spec.id}.wav")
        if (SoundEffectsCatalog.isValidNativeStereoWav(outFile)) return outFile
        synchronized(synthLock) {
            if (!SoundEffectsCatalog.isValidNativeStereoWav(outFile)) {
                runCatching { synthesizeWavAtomic(outFile, spec) }
            }
        }
        return outFile.takeIf { SoundEffectsCatalog.isValidNativeStereoWav(it) }
    }

    private fun synthesizeWavAtomic(file: File, spec: TrackSpec) {
        val sampleRate = NATIVE_SAMPLE_RATE
        val totalSamples = sampleRate * spec.durationSec
        val pcmBytes = ByteArray(totalSamples * NATIVE_CHANNELS * 2)
        val beatDurationSec = 60.0 / spec.bpm
        val rng = Random(spec.id.hashCode())

        val minorScale = doubleArrayOf(1.0, 1.1892, 1.3348, 1.4983, 1.7818, 2.0)
        val majorScale = doubleArrayOf(1.0, 1.1225, 1.2599, 1.3348, 1.4983, 1.6818, 2.0)
        val bhairavScale = doubleArrayOf(1.0, 1.0595, 1.2599, 1.3348, 1.4983, 1.5874, 1.8877, 2.0)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val beatPos = (t / beatDurationSec)
            val beatInt = beatPos.toInt()
            val beatFrac = beatPos - beatInt
            val barStep = beatInt % 8
            val subStep = (beatPos * 4.0).toInt()
            val subFrac = (beatPos * 4.0) - subStep

            var sampleL = 0.0
            var sampleR = 0.0

            when (spec.style) {
                Style.DRIFT_PHONK -> {
                    val kickEnv = exp(-beatFrac * 13.0)
                    val bass808 = tanh(sin(2.0 * PI * (spec.rootHz + 68.0 * kickEnv) * t) * 2.1) * kickEnv * 0.62
                    // Iconic metallic phonk cowbell melody
                    val cowPattern = intArrayOf(0, 3, 4, 3, 0, 5, 4, 2)
                    val cowFreq = 540.0 * minorScale[cowPattern[(subStep / 2) % cowPattern.size] % minorScale.size]
                    val cowTrig = ((beatPos * 2.0) - (beatPos * 2.0).toInt())
                    val cowEnv = exp(-cowTrig * 12.0)
                    val cowbell = (if (sin(2.0 * PI * cowFreq * t) >= 0) 0.25 else -0.25) +
                        sin(2.0 * PI * cowFreq * 1.48 * t) * 0.22
                    val hat = (rng.nextDouble() - 0.5) * exp(-subFrac * 30.0) * 0.20
                    sampleL = bass808 + cowbell * cowEnv * 0.72 + hat
                    sampleR = bass808 + cowbell * cowEnv * 0.66 - hat * 0.8
                }
                Style.BRAZIL_FUNK -> {
                    // Syncopated 3-3-2 tamborzão rhythm
                    val step16 = subStep % 16
                    val isPunch = step16 == 0 || step16 == 3 || step16 == 6 || step16 == 8 || step16 == 11 || step16 == 14
                    val kick = if (isPunch) {
                        val env = exp(-subFrac * 9.0)
                        tanh(sin(2.0 * PI * (spec.rootHz + 115.0 * env) * subFrac * beatDurationSec * 0.25) * 1.8) * env * 0.68
                    } else 0.0
                    val vocalChopNote = spec.rootHz * 4.0 * minorScale[step16 % 4]
                    val chop = sin(2.0 * PI * vocalChopNote * t) * exp(-subFrac * 7.0) * (if (step16 % 4 == 0) 0.28 else 0.12)
                    sampleL = kick + chop
                    sampleR = kick + chop * 0.92
                }
                Style.HYPERPOP_RUSH -> {
                    val kickEnv = exp(-beatFrac * 16.0)
                    val kick = sin(2.0 * PI * (56.0 + 130.0 * kickEnv) * beatFrac * beatDurationSec) * kickEnv * 0.55
                    val leadNote = spec.rootHz * 2.0 * majorScale[subStep % majorScale.size]
                    val sawL = (((t * leadNote) % 1.0) * 2.0 - 1.0) * 0.24
                    val sawR = (((t * leadNote * 1.005) % 1.0) * 2.0 - 1.0) * 0.24
                    val env = exp(-subFrac * 5.0)
                    val clap = if (barStep % 2 == 1) (rng.nextDouble() - 0.5) * exp(-beatFrac * 18.0) * 0.35 else 0.0
                    sampleL = kick + sawL * env + clap
                    sampleR = kick + sawR * env + clap
                }
                Style.DESI_LOFI_SITAR -> {
                    // Warm sitar-inspired plucked harmonics in Raag Bhairav over lo-fi chill groove
                    val ragaIdx = (beatInt / 2) % bhairavScale.size
                    val noteHz = spec.rootHz * 2.0 * bhairavScale[ragaIdx]
                    val pluckFrac = (beatPos * 0.5) - (beatPos * 0.5).toInt()
                    val pluckEnv = exp(-pluckFrac * 4.2)
                    val sitar = (sin(2.0 * PI * noteHz * t) * 0.45 +
                        sin(2.0 * PI * noteHz * 2.0 * t) * 0.28 +
                        sin(2.0 * PI * noteHz * 3.01 * t) * 0.16) * pluckEnv * 0.42
                    val tanpura = (sin(2.0 * PI * spec.rootHz * t) + sin(2.0 * PI * spec.rootHz * 1.4983 * t) * 0.6) * 0.14
                    val kick = if (barStep % 2 == 0) sin(2.0 * PI * 54.0 * beatFrac * beatDurationSec) * exp(-beatFrac * 12.0) * 0.42 else 0.0
                    val crackle = (rng.nextDouble() - 0.5) * 0.018
                    sampleL = tanpura + sitar + kick + crackle
                    sampleR = tanpura + sitar * 0.85 + kick - crackle
                }
                Style.BOLLYWOOD_STRINGS -> {
                    val chordRoot = spec.rootHz * (when ((beatInt / 4) % 4) {
                        0 -> 1.0
                        1 -> 1.1892
                        2 -> 1.3348
                        else -> 1.4983
                    })
                    val swell = 0.55 + 0.45 * sin(2.0 * PI * t * 0.35)
                    val vib = 1.0 + 0.004 * sin(2.0 * PI * 5.2 * t)
                    val strL = (sin(2.0 * PI * chordRoot * vib * t) +
                        sin(2.0 * PI * chordRoot * 1.1892 * t) * 0.75 +
                        sin(2.0 * PI * chordRoot * 1.4983 * t) * 0.65 +
                        sin(2.0 * PI * chordRoot * 2.0 * vib * t) * 0.35) * 0.14 * swell
                    val strR = (sin(2.0 * PI * chordRoot * 1.003 * vib * t) +
                        sin(2.0 * PI * chordRoot * 1.1892 * 0.998 * t) * 0.75 +
                        sin(2.0 * PI * chordRoot * 1.4983 * t) * 0.65) * 0.15 * swell
                    val tabla = if (barStep % 2 == 0) sin(2.0 * PI * (120.0 + 70.0 * exp(-beatFrac * 14.0)) * beatFrac * beatDurationSec) * exp(-beatFrac * 10.0) * 0.25 else 0.0
                    sampleL = strL + tabla
                    sampleR = strR + tabla
                }
                Style.BHANGRA_DHOL -> {
                    // Energetic 8-beat Chaal dhol pattern + tumbi riff
                    val dholStep = subStep % 8
                    val dagga = if (dholStep == 0 || dholStep == 3 || dholStep == 6) {
                        val env = exp(-subFrac * 8.0)
                        sin(2.0 * PI * (68.0 + 55.0 * env) * subFrac * beatDurationSec * 0.25) * env * 0.62
                    } else 0.0
                    val tilli = if (dholStep == 2 || dholStep == 5 || dholStep == 7) {
                        val env = exp(-subFrac * 18.0)
                        (sin(2.0 * PI * 360.0 * t) * 0.35 + (rng.nextDouble() - 0.5) * 0.25) * env * 0.5
                    } else 0.0
                    val tumbiNotes = doubleArrayOf(1.0, 1.1225, 1.2599, 1.1225, 1.0, 1.3348, 1.2599, 1.1225)
                    val tumbiHz = spec.rootHz * 3.0 * tumbiNotes[dholStep]
                    val tumbi = (sin(2.0 * PI * tumbiHz * t) + sin(2.0 * PI * tumbiHz * 2.0 * t) * 0.4) * exp(-subFrac * 7.0) * 0.28
                    sampleL = dagga + tilli + tumbi
                    sampleR = dagga + tilli * 0.85 + tumbi * 0.9
                }
                Style.ACOUSTIC_VLOG -> {
                    val chordStep = (beatInt / 4) % 4
                    val root = spec.rootHz * when (chordStep) {
                        0 -> 1.0; 1 -> 1.4983; 2 -> 1.6818; else -> 1.3348
                    }
                    val strumFrac = (beatPos * 2.0) - (beatPos * 2.0).toInt()
                    val strumEnv = exp(-strumFrac * 5.2)
                    val guitar = (sin(2.0 * PI * root * t) * 0.4 +
                        sin(2.0 * PI * root * 1.2599 * t) * 0.32 +
                        sin(2.0 * PI * root * 1.4983 * t) * 0.28 +
                        sin(2.0 * PI * root * 2.0 * t) * 0.14) * strumEnv * 0.36
                    val snap = if (barStep % 2 == 1) (rng.nextDouble() - 0.5) * exp(-beatFrac * 24.0) * 0.24 else 0.0
                    val softKick = if (barStep % 2 == 0) sin(2.0 * PI * 60.0 * beatFrac * beatDurationSec) * exp(-beatFrac * 15.0) * 0.34 else 0.0
                    sampleL = guitar + snap + softKick
                    sampleR = guitar * 0.92 + snap * 0.7 + softKick
                }
                Style.COFFEE_JAZZ_HOP -> {
                    val rhodesRoot = spec.rootHz * (if ((beatInt / 4) % 2 == 0) 1.0 else 1.3348)
                    val bellEnv = exp(-((beatPos * 0.5) - (beatPos * 0.5).toInt()) * 2.4)
                    val rhodes = (sin(2.0 * PI * rhodesRoot * t) +
                        sin(2.0 * PI * rhodesRoot * 1.1892 * t) * 0.75 +
                        sin(2.0 * PI * rhodesRoot * 1.4983 * t) * 0.7 +
                        sin(2.0 * PI * rhodesRoot * 1.7818 * t) * 0.55) * 0.16 * bellEnv
                    val kick = if (barStep == 0 || barStep == 3 || barStep == 4) {
                        sin(2.0 * PI * 52.0 * beatFrac * beatDurationSec) * exp(-beatFrac * 14.0) * 0.42
                    } else 0.0
                    val brush = (rng.nextDouble() - 0.5) * exp(-subFrac * 22.0) * 0.08
                    sampleL = rhodes + kick + brush
                    sampleR = rhodes * 0.94 + kick - brush
                }
                Style.TROPICAL_HOUSE -> {
                    val kickEnv = exp(-beatFrac * 14.0)
                    val kick = sin(2.0 * PI * (50.0 + 80.0 * kickEnv) * beatFrac * beatDurationSec) * kickEnv * 0.52
                    val marimbaPattern = intArrayOf(0, 2, 4, 2, 5, 4, 2, 1)
                    val noteHz = spec.rootHz * 2.0 * majorScale[marimbaPattern[subStep % marimbaPattern.size] % majorScale.size]
                    val marimba = (sin(2.0 * PI * noteHz * t) * 0.65 + sin(2.0 * PI * noteHz * 4.0 * t) * 0.12) * exp(-subFrac * 9.0) * 0.36
                    val offHat = if (subStep % 4 == 2) (rng.nextDouble() - 0.5) * exp(-subFrac * 16.0) * 0.22 else 0.0
                    sampleL = kick + marimba + offHat
                    sampleR = kick + marimba * 0.88 + offHat * 0.9
                }
                Style.ESPORTS_DUBSTEP -> {
                    val kickEnv = exp(-beatFrac * 12.0)
                    val kick = if (barStep % 2 == 0) sin(2.0 * PI * (48.0 + 120.0 * kickEnv) * beatFrac * beatDurationSec) * kickEnv * 0.62 else 0.0
                    val snare = if (barStep % 2 == 1) (rng.nextDouble() - 0.5) * exp(-beatFrac * 14.0) * 0.48 else 0.0
                    val wobbleRate = if (barStep < 4) 4.0 else 8.0
                    val wobble = 0.5 + 0.5 * sin(2.0 * PI * wobbleRate * (spec.bpm / 60.0) * 0.25 * t)
                    val growl = tanh((sin(2.0 * PI * spec.rootHz * t) + sin(2.0 * PI * spec.rootHz * 2.0 * t) * wobble) * 2.2) * 0.34
                    sampleL = kick + snare + growl
                    sampleR = kick + snare + growl * 0.94
                }
                Style.CYBER_DARKWAVE -> {
                    val bassStep = subStep % 8
                    val bassHz = spec.rootHz * (if (bassStep < 4) 1.0 else if (bassStep < 6) 1.1892 else 1.4983)
                    val saw = ((t * bassHz) % 1.0) * 2.0 - 1.0
                    val bassEnv = exp(-subFrac * 6.5)
                    val arpHz = spec.rootHz * 4.0 * minorScale[subStep % minorScale.size]
                    val arp = sin(2.0 * PI * arpHz * t) * exp(-subFrac * 8.0) * 0.22
                    val kick = sin(2.0 * PI * 50.0 * beatFrac * beatDurationSec) * exp(-beatFrac * 15.0) * 0.48
                    sampleL = saw * bassEnv * 0.30 + arp + kick
                    sampleR = saw * bassEnv * 0.28 + arp * 0.85 + kick
                }
                Style.ANIME_FIGHT_SYNTH -> {
                    val kick = sin(2.0 * PI * (58.0 + 110.0 * exp(-beatFrac * 16.0)) * beatFrac * beatDurationSec) * exp(-beatFrac * 16.0) * 0.50
                    val riff = intArrayOf(0, 2, 3, 5, 4, 3, 2, 1)
                    val leadHz = spec.rootHz * 2.0 * minorScale[riff[subStep % riff.size] % minorScale.size]
                    val lead = tanh((sin(2.0 * PI * leadHz * t) + (((t * leadHz) % 1.0) * 2.0 - 1.0) * 0.5) * 1.4) * exp(-subFrac * 5.0) * 0.30
                    val snare = if (barStep % 2 == 1) (rng.nextDouble() - 0.5) * exp(-beatFrac * 20.0) * 0.32 else 0.0
                    sampleL = kick + lead + snare
                    sampleR = kick + lead * 0.92 + snare
                }
                Style.EPIC_TRAILER_BRASS -> {
                    val barProgress = (beatPos % 4.0) / 4.0
                    val braamEnv = if (barProgress < 0.55) exp(-barProgress * 2.4) else 0.0
                    val brass = tanh((sin(2.0 * PI * spec.rootHz * t) +
                        sin(2.0 * PI * spec.rootHz * 2.0 * t) * 0.55 +
                        sin(2.0 * PI * spec.rootHz * 3.0 * t) * 0.30) * 1.7) * braamEnv * 0.52
                    val taiko = if (barStep == 0 || barStep == 6) {
                        sin(2.0 * PI * (62.0 + 45.0 * exp(-beatFrac * 10.0)) * beatFrac * beatDurationSec) * exp(-beatFrac * 8.0) * 0.55
                    } else 0.0
                    val tensionPad = sin(2.0 * PI * spec.rootHz * 4.0 * t) * 0.09
                    sampleL = brass + taiko + tensionPad
                    sampleR = brass * 0.94 + taiko + tensionPad
                }
                Style.MINIMAL_PIANO -> {
                    val notes = doubleArrayOf(1.0, 1.4983, 2.0, 1.4983, 1.1892, 1.4983, 2.0, 1.7818)
                    val noteIdx = (beatPos * 2.0).toInt() % notes.size
                    val noteFrac = (beatPos * 2.0) - (beatPos * 2.0).toInt()
                    val noteHz = spec.rootHz * 2.0 * notes[noteIdx]
                    val pianoEnv = exp(-noteFrac * 3.2)
                    val piano = (sin(2.0 * PI * noteHz * t) * 0.55 +
                        sin(2.0 * PI * noteHz * 2.0 * t) * 0.22 +
                        sin(2.0 * PI * noteHz * 3.0 * t) * 0.08) * pianoEnv * 0.44
                    val warmPad = sin(2.0 * PI * spec.rootHz * t) * 0.14 * (0.6 + 0.4 * sin(2.0 * PI * t * 0.2))
                    sampleL = piano + warmPad
                    sampleR = piano * 0.92 + warmPad
                }
                Style.CYBER_SYNTH -> {
                    val kickEnv = exp(-beatFrac * 14.0)
                    val kick = sin(2.0 * PI * (48.0 + 90.0 * kickEnv) * beatFrac * beatDurationSec) * kickEnv * 0.55
                    val bassFreq = spec.rootHz * (if (barStep < 4) 1.0 else if (barStep < 6) 1.1892 else 1.3348)
                    val saw = ((t * bassFreq) % 1.0) * 2.0 - 1.0
                    val leadNote = spec.rootHz * 2.0 * minorScale[(beatPos * 2).toInt() % minorScale.size]
                    val lead = sin(2.0 * PI * leadNote * t) * exp(-((beatFrac * 2.0) % 1.0) * 5.0) * 0.25
                    val s = kick + saw * 0.22 + lead
                    sampleL = s; sampleR = s
                }
                Style.LOFI_BEAT -> {
                    val chordEnv = 0.35 + 0.15 * sin(2.0 * PI * t * 0.5)
                    val chord = (sin(2.0 * PI * spec.rootHz * t) +
                        sin(2.0 * PI * spec.rootHz * 1.1892 * t) +
                        sin(2.0 * PI * spec.rootHz * 1.4983 * t)) * 0.16 * chordEnv
                    val kick = if (barStep % 2 == 0) {
                        val env = exp(-beatFrac * 12.0)
                        sin(2.0 * PI * 55.0 * beatFrac * beatDurationSec) * env * 0.45
                    } else 0.0
                    val vinyl = (rng.nextDouble() - 0.5) * 0.025
                    sampleL = chord + kick + vinyl
                    sampleR = chord + kick - vinyl
                }
                Style.CINEMATIC_SUB -> {
                    val pulse = exp(-((t % (beatDurationSec * 2)) * 3.0))
                    val sub = sin(2.0 * PI * spec.rootHz * t) * (0.45 + 0.35 * pulse)
                    val shimmer = sin(2.0 * PI * spec.rootHz * 3.0 * t) * 0.15 * (0.5 + 0.5 * sin(2.0 * PI * 0.25 * t))
                    sampleL = sub + shimmer; sampleR = sub + shimmer * 0.9
                }
                Style.NEON_ARP -> {
                    val note = spec.rootHz * 2.0 * minorScale[subStep % minorScale.size]
                    val env = exp(-subFrac * 6.0)
                    val arp = sin(2.0 * PI * note * t) * env * 0.35
                    val kickEnv = exp(-beatFrac * 16.0)
                    val kick = sin(2.0 * PI * 52.0 * beatFrac * beatDurationSec) * kickEnv * 0.45
                    sampleL = arp + kick; sampleR = arp * 0.9 + kick
                }
                Style.AMBIENT_PAD -> {
                    val swell = 0.5 + 0.5 * sin(2.0 * PI * (t / 4.0))
                    val f1 = sin(2.0 * PI * spec.rootHz * t) * 0.25
                    val f2 = sin(2.0 * PI * spec.rootHz * 1.5 * t) * 0.20 * swell
                    val f3 = sin(2.0 * PI * spec.rootHz * 2.0 * t) * 0.15 * (1.0 - swell * 0.5)
                    sampleL = f1 + f2 + f3; sampleR = f1 + f2 * 0.9 + f3 * 1.05
                }
                Style.TRAP_GROOVE -> {
                    val kickEnv = exp(-beatFrac * 10.0)
                    val bass808 = sin(2.0 * PI * (spec.rootHz + 60.0 * kickEnv) * t) * kickEnv * 0.60
                    val hat = (rng.nextDouble() - 0.5) * exp(-subFrac * 28.0) * 0.25
                    sampleL = bass808 + hat; sampleR = bass808 - hat * 0.8
                }
                Style.GYM_PHONK_BEAST -> {
                    val kickEnv = exp(-beatFrac * 11.0)
                    val bass808 = tanh(sin(2.0 * PI * (spec.rootHz + 82.0 * kickEnv) * t) * 2.5) * kickEnv * 0.68
                    val cowNotes = intArrayOf(0, 2, 4, 2, 5, 4, 3, 1)
                    val cowHz = 590.0 * minorScale[cowNotes[(subStep / 2) % cowNotes.size] % minorScale.size]
                    val cowFrac = (beatPos * 2.0) - (beatPos * 2.0).toInt()
                    val cow = (if (sin(2.0 * PI * cowHz * t) >= 0.0) 0.30 else -0.30) * exp(-cowFrac * 10.0)
                    val snare = if (barStep % 2 == 1) (rng.nextDouble() - 0.5) * exp(-beatFrac * 18.0) * 0.36 else 0.0
                    sampleL = bass808 + cow + snare; sampleR = bass808 + cow * 0.88 + snare
                }
                Style.SYNTHWAVE_OUTRUN -> {
                    val arpNotes = doubleArrayOf(1.0, 1.1892, 1.4983, 2.0)
                    val arpHz = spec.rootHz * 2.0 * arpNotes[subStep % arpNotes.size]
                    val sawL = (((t * arpHz) % 1.0) * 2.0 - 1.0) * 0.24 * exp(-subFrac * 4.5)
                    val sawR = (((t * arpHz * 1.006) % 1.0) * 2.0 - 1.0) * 0.24 * exp(-subFrac * 4.5)
                    val kick = sin(2.0 * PI * (52.0 + 95.0 * exp(-beatFrac * 14.0)) * beatFrac * beatDurationSec) * exp(-beatFrac * 14.0) * 0.5
                    val snare = if (barStep % 2 == 1) (rng.nextDouble() - 0.5) * exp(-beatFrac * 9.0) * 0.32 else 0.0
                    sampleL = kick + sawL + snare; sampleR = kick + sawR + snare * 0.9
                }
                Style.DESI_GARBA_NAVRATRI -> {
                    val step6 = subStep % 6
                    val dhol = if (step6 == 0 || step6 == 2 || step6 == 4) {
                        val env = exp(-subFrac * 10.0)
                        sin(2.0 * PI * (74.0 + 62.0 * env) * subFrac * beatDurationSec * 0.25) * env * 0.58
                    } else 0.0
                    val clap = if (step6 == 3 || step6 == 5) (rng.nextDouble() - 0.5) * exp(-subFrac * 22.0) * 0.35 else 0.0
                    val shehnaiHz = spec.rootHz * 3.0 * bhairavScale[step6 % bhairavScale.size]
                    val melody = sin(2.0 * PI * shehnaiHz * t) * exp(-subFrac * 6.0) * 0.30
                    sampleL = dhol + clap + melody; sampleR = dhol + clap * 0.85 + melody * 0.95
                }
                Style.DESI_ROMANTIC_ACOUSTIC -> {
                    val ragaNote = spec.rootHz * 2.0 * bhairavScale[(beatInt / 2) % bhairavScale.size]
                    val vib = 1.0 + 0.012 * sin(2.0 * PI * 5.0 * t)
                    val flute = sin(2.0 * PI * ragaNote * vib * t) * 0.28 * sin(PI * beatFrac).coerceAtLeast(0.35)
                    val strumEnv = exp(-((beatPos * 2.0) - (beatPos * 2.0).toInt()) * 5.0)
                    val guitar = (sin(2.0 * PI * spec.rootHz * t) + sin(2.0 * PI * spec.rootHz * 1.4983 * t) * 0.7) * 0.22 * strumEnv
                    val softTabla = if (barStep % 2 == 0) sin(2.0 * PI * 92.0 * beatFrac * beatDurationSec) * exp(-beatFrac * 14.0) * 0.28 else 0.0
                    sampleL = flute + guitar + softTabla; sampleR = flute * 0.88 + guitar + softTabla
                }
                Style.DESI_GULLY_HIPHOP -> {
                    val kick = if (barStep == 0 || barStep == 3 || barStep == 5) {
                        val env = exp(-beatFrac * 11.0)
                        tanh(sin(2.0 * PI * (spec.rootHz + 65.0 * env) * t) * 1.8) * env * 0.62
                    } else 0.0
                    val tumbiStep = subStep % 8
                    val tumbiHz = spec.rootHz * 3.0 * minorScale[tumbiStep % minorScale.size]
                    val tumbi = (sin(2.0 * PI * tumbiHz * t) + sin(2.0 * PI * tumbiHz * 2.0 * t) * 0.35) * exp(-subFrac * 8.0) * 0.30
                    val hat = (rng.nextDouble() - 0.5) * exp(-subFrac * 30.0) * 0.18
                    sampleL = kick + tumbi + hat; sampleR = kick + tumbi * 0.9 - hat
                }
                Style.KPOP_DANCE_POP -> {
                    val kick = sin(2.0 * PI * (56.0 + 120.0 * exp(-beatFrac * 16.0)) * beatFrac * beatDurationSec) * exp(-beatFrac * 16.0) * 0.56
                    val chordHz = spec.rootHz * 2.0 * majorScale[(beatInt / 2) % majorScale.size]
                    val stab = (sin(2.0 * PI * chordHz * t) + sin(2.0 * PI * chordHz * 1.2599 * t) * 0.7 + sin(2.0 * PI * chordHz * 1.4983 * t) * 0.6) *
                        exp(-subFrac * 6.5) * 0.22
                    val clap = if (barStep % 2 == 1) (rng.nextDouble() - 0.5) * exp(-beatFrac * 20.0) * 0.30 else 0.0
                    sampleL = kick + stab + clap; sampleR = kick + stab * 0.92 + clap
                }
                Style.DARK_HORROR_SUSPENSE -> {
                    val drone = sin(2.0 * PI * spec.rootHz * t) * 0.35 + sin(2.0 * PI * spec.rootHz * 1.0595 * t) * 0.28
                    val ping = if (barStep == 0 || barStep == 4) sin(2.0 * PI * 880.0 * t) * exp(-beatFrac * 5.0) * 0.22 else 0.0
                    val pulse = if (beatInt % 2 == 0) exp(-beatFrac * 18.0) * sin(2.0 * PI * 48.0 * beatFrac * beatDurationSec) * 0.45 else 0.0
                    val wind = (rng.nextDouble() - 0.5) * 0.04
                    sampleL = drone + ping + pulse + wind; sampleR = drone * 0.9 + ping * 0.8 + pulse - wind
                }
                Style.LOFI_RAINY_STUDY -> {
                    val chordRoot = spec.rootHz * (if ((beatInt / 4) % 2 == 0) 1.0 else 1.1892)
                    val keys = (sin(2.0 * PI * chordRoot * t) + sin(2.0 * PI * chordRoot * 1.1892 * t) * 0.75 +
                        sin(2.0 * PI * chordRoot * 1.4983 * t) * 0.65) * 0.16 * exp(-((beatPos * 0.5) - (beatPos * 0.5).toInt()) * 2.2)
                    val rainNoise = (rng.nextDouble() - 0.5) * 0.045
                    val kick = if (barStep % 2 == 0) sin(2.0 * PI * 50.0 * beatFrac * beatDurationSec) * exp(-beatFrac * 15.0) * 0.36 else 0.0
                    sampleL = keys + rainNoise + kick; sampleR = keys * 0.92 - rainNoise + kick
                }
                Style.CYBER_BOSS_FIGHT -> {
                    val saw = ((t * spec.rootHz * (if (barStep < 4) 1.0 else 1.1892)) % 1.0) * 2.0 - 1.0
                    val reese = tanh(saw * 2.2) * 0.36 * (0.65 + 0.35 * sin(2.0 * PI * 8.0 * t))
                    val kick = sin(2.0 * PI * (52.0 + 130.0 * exp(-beatFrac * 16.0)) * beatFrac * beatDurationSec) * exp(-beatFrac * 16.0) * 0.56
                    val arpHz = spec.rootHz * 4.0 * minorScale[subStep % minorScale.size]
                    val arp = (if (sin(2.0 * PI * arpHz * t) >= 0.0) 0.16 else -0.16) * exp(-subFrac * 7.0)
                    sampleL = reese + kick + arp; sampleR = reese * 0.94 + kick + arp * 0.85
                }
                Style.WORKOUT_HIIT_DRUMLINE -> {
                    val step4 = subStep % 4
                    val kick = if (step4 == 0 || step4 == 2) sin(2.0 * PI * 58.0 * subFrac * beatDurationSec * 0.25) * exp(-subFrac * 12.0) * 0.58 else 0.0
                    val snare = (rng.nextDouble() - 0.5) * exp(-subFrac * 16.0) * (if (step4 == 1 || step4 == 3) 0.42 else 0.14)
                    val tom = if (barStep == 7) sin(2.0 * PI * 140.0 * t) * exp(-subFrac * 10.0) * 0.42 else 0.0
                    sampleL = kick + snare + tom; sampleR = kick - snare * 0.5 + tom
                }
                Style.INDIE_ROADTRIP_GUITAR -> {
                    val root = spec.rootHz * when ((beatInt / 4) % 4) { 0 -> 1.0; 1 -> 1.4983; 2 -> 1.2599; else -> 1.3348 }
                    val env = exp(-((beatPos * 2.0) - (beatPos * 2.0).toInt()) * 5.8)
                    val uke = (sin(2.0 * PI * root * 2.0 * t) * 0.45 + sin(2.0 * PI * root * 2.52 * t) * 0.32 + sin(2.0 * PI * root * 3.0 * t) * 0.22) * env * 0.34
                    val kick = if (barStep % 2 == 0) sin(2.0 * PI * 62.0 * beatFrac * beatDurationSec) * exp(-beatFrac * 16.0) * 0.34 else 0.0
                    val tambourine = if (barStep % 2 == 1) (rng.nextDouble() - 0.5) * exp(-beatFrac * 22.0) * 0.20 else 0.0
                    sampleL = uke + kick + tambourine; sampleR = uke * 0.9 + kick - tambourine
                }
                Style.LUXURY_FASHION_TRAP -> {
                    val env = exp(-beatFrac * 10.0)
                    val sub808 = tanh(sin(2.0 * PI * (spec.rootHz + 55.0 * env) * t) * 1.5) * env * 0.58
                    val snap = if (barStep % 2 == 1) exp(-beatFrac * 24.0) * sin(2.0 * PI * 1850.0 * t) * 0.35 else 0.0
                    val flutePad = sin(2.0 * PI * spec.rootHz * 4.0 * minorScale[(beatInt / 2) % 4] * t) * 0.16 * (0.5 + 0.5 * sin(2.0 * PI * 0.5 * t))
                    sampleL = sub808 + snap + flutePad; sampleR = sub808 + snap * 0.8 + flutePad * 0.92
                }
                Style.ORCHESTRAL_VICTORY -> {
                    val chordHz = spec.rootHz * majorScale[(beatInt / 4) % majorScale.size]
                    val strings = (sin(2.0 * PI * chordHz * t) + sin(2.0 * PI * chordHz * 1.2599 * t) * 0.8 +
                        sin(2.0 * PI * chordHz * 1.4983 * t) * 0.7 + sin(2.0 * PI * chordHz * 2.0 * t) * 0.4) * 0.22
                    val timpani = if (barStep == 0 || barStep == 4 || barStep == 6) {
                        sin(2.0 * PI * (64.0 + 48.0 * exp(-beatFrac * 12.0)) * beatFrac * beatDurationSec) * exp(-beatFrac * 7.5) * 0.52
                    } else 0.0
                    sampleL = strings + timpani; sampleR = strings * 0.92 + timpani
                }
                Style.ANIME_SAD_PIANO -> {
                    val notes = doubleArrayOf(1.0, 1.1892, 1.4983, 1.7818, 2.0, 1.4983)
                    val idx = (beatPos * 2.0).toInt() % notes.size
                    val frac = (beatPos * 2.0) - (beatPos * 2.0).toInt()
                    val hz = spec.rootHz * 2.0 * notes[idx]
                    val piano = (sin(2.0 * PI * hz * t) * 0.55 + sin(2.0 * PI * hz * 2.0 * t) * 0.24) * exp(-frac * 2.9) * 0.42
                    val cello = sin(2.0 * PI * spec.rootHz * t) * 0.18 * (0.65 + 0.35 * sin(2.0 * PI * t * 0.25))
                    sampleL = piano + cello; sampleR = piano * 0.9 + cello
                }
                Style.SLAP_HOUSE_BASS -> {
                    val kick = sin(2.0 * PI * (50.0 + 95.0 * exp(-beatFrac * 15.0)) * beatFrac * beatDurationSec) * exp(-beatFrac * 15.0) * 0.55
                    val slapHz = spec.rootHz * (if (subStep % 8 < 4) 1.0 else 1.1892)
                    val slap = tanh((sin(2.0 * PI * slapHz * t) + sin(2.0 * PI * slapHz * 2.0 * t) * 0.6) * 2.0) * exp(-subFrac * 8.0) * 0.40
                    val hat = if (subStep % 4 == 2) (rng.nextDouble() - 0.5) * exp(-subFrac * 18.0) * 0.22 else 0.0
                    sampleL = kick + slap + hat; sampleR = kick + slap * 0.92 - hat
                }
                Style.RETRO_8BIT_ARCADE -> {
                    val chipNotes = intArrayOf(0, 2, 4, 5, 4, 2, 3, 1)
                    val leadHz = spec.rootHz * 2.0 * majorScale[chipNotes[subStep % chipNotes.size] % majorScale.size]
                    val leadSq = (if (sin(2.0 * PI * leadHz * t) >= 0.0) 0.28 else -0.28) * exp(-subFrac * 5.0)
                    val bassSq = if (sin(2.0 * PI * spec.rootHz * 0.5 * t) >= 0.0) 0.22 else -0.22
                    val chipDrum = if (barStep % 2 == 1) (rng.nextDouble() - 0.5) * exp(-beatFrac * 26.0) * 0.24 else 0.0
                    sampleL = leadSq + bassSq + chipDrum; sampleR = leadSq * 0.9 + bassSq + chipDrum
                }
                Style.SFX_WHOOSH -> {
                    val p = t / spec.durationSec.toDouble()
                    val env = sin(PI * p)
                    val sweep = sin(2.0 * PI * (120.0 + 480.0 * env) * t) * 0.25
                    val air = (rng.nextDouble() - 0.5) * 0.72
                    val s = (sweep + air) * env * env
                    sampleL = s; sampleR = s
                }
                Style.SFX_POP -> {
                    val env = exp(-t * 18.0)
                    val freq = 260.0 + 740.0 * env
                    val s = sin(2.0 * PI * freq * t) * env * 0.85
                    sampleL = s; sampleR = s
                }
                Style.SFX_SHUTTER -> {
                    val c1 = exp(-t * 55.0) * (rng.nextDouble() - 0.5)
                    val c2 = if (t > 0.08) exp(-(t - 0.08) * 65.0) * (rng.nextDouble() - 0.5) else 0.0
                    val s = (c1 + c2 * 0.85) * 1.4
                    sampleL = s; sampleR = s
                }
                Style.SFX_GLITCH_HIT -> {
                    val env = exp(-t * 5.0)
                    val stepFreq = if (((t * 24.0).toInt() % 2) == 0) 180.0 else 540.0
                    val sq = if (sin(2.0 * PI * stepFreq * t) >= 0.0) 0.55 else -0.55
                    val s = (sq + (rng.nextDouble() - 0.5) * 0.5) * env
                    sampleL = s; sampleR = s
                }
                Style.SFX_BASS_DROP -> {
                    val p = (t / spec.durationSec.toDouble()).coerceIn(0.0, 1.0)
                    val freq = 135.0 * exp(-p * 1.8) + 32.0
                    val env = exp(-p * 2.2)
                    val s = sin(2.0 * PI * freq * t) * env * 0.88
                    sampleL = s; sampleR = s
                }
                Style.SFX_DING -> {
                    val env = exp(-t * 3.2)
                    val s = (sin(2.0 * PI * 1046.5 * t) * 0.6 + sin(2.0 * PI * 2093.0 * t) * 0.28) * env
                    sampleL = s; sampleR = s
                }
                Style.SFX_RISER -> {
                    val p = (t / spec.durationSec.toDouble()).coerceIn(0.0, 1.0)
                    val freq = 120.0 + 980.0 * p * p
                    val saw = ((t * freq) % 1.0) * 2.0 - 1.0
                    val s = (saw * 0.45 + (rng.nextDouble() - 0.5) * 0.35) * p
                    sampleL = s; sampleR = s
                }
                Style.SFX_CLICK -> {
                    val env = exp(-t * 75.0)
                    val s = (sin(2.0 * PI * 1400.0 * t) * 0.6 + (rng.nextDouble() - 0.5) * 0.5) * env
                    sampleL = s; sampleR = s
                }
            }

            // Smooth edge fade to prevent loop clicks
            val fadeSamples = (sampleRate * (if (spec.isSfx) 0.02 else 0.2)).toInt().coerceAtLeast(1)
            val fadeGain = when {
                i < fadeSamples -> i.toDouble() / fadeSamples
                i > totalSamples - fadeSamples -> (totalSamples - i).toDouble() / fadeSamples
                else -> 1.0
            }

            val pcmL = ((sampleL * fadeGain).coerceIn(-0.92, 0.92) * 32767.0).toInt().toShort()
            val pcmR = ((sampleR * fadeGain).coerceIn(-0.92, 0.92) * 32767.0).toInt().toShort()
            val base = i * 4
            pcmBytes[base] = (pcmL.toInt() and 0xFF).toByte()
            pcmBytes[base + 1] = ((pcmL.toInt() shr 8) and 0xFF).toByte()
            pcmBytes[base + 2] = (pcmR.toInt() and 0xFF).toByte()
            pcmBytes[base + 3] = ((pcmR.toInt() shr 8) and 0xFF).toByte()
        }

        val tmpFile = File(file.parentFile, "${file.name}.tmp")
        FileOutputStream(tmpFile).use { fos ->
            val header = createWavHeader(
                pcmDataSize = pcmBytes.size,
                sampleRate = sampleRate,
                channels = NATIVE_CHANNELS,
                bitsPerSample = 16
            )
            fos.write(header)
            fos.write(pcmBytes)
            fos.flush()
        }
        if (!tmpFile.renameTo(file)) {
            tmpFile.copyTo(file, overwrite = true)
            tmpFile.delete()
        }
    }

    private fun createWavHeader(
        pcmDataSize: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val buffer = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + pcmDataSize)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(1.toShort())
        buffer.putShort(channels.toShort())
        buffer.putInt(sampleRate)
        buffer.putInt(byteRate)
        buffer.putShort(blockAlign)
        buffer.putShort(bitsPerSample.toShort())
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(pcmDataSize)
        return buffer.array()
    }
}
