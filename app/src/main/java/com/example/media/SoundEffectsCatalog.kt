package com.example.media

import android.content.Context
import android.net.Uri
import com.example.model.AudioTrackItem
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Modular Sound Effects Catalog providing 124 professional studio sound effects
 * (+ 8 core SFX in OfflineAudioSynthesizer = 132 total SFX) with realistic procedural DSP
 * synthesis and lazy on-demand WAV caching (zero startup delay, 100% offline).
 */
object SoundEffectsCatalog {

    enum class SfxRecipe {
        FAST_SHORT_WHOOSH,
        DEEP_CINEMATIC_WHOOSH,
        SOFT_AIRY_SWISH,
        WHIP_PAN_WHOOSH,
        GLITCH_TRANSITION,
        CAMERA_SHUTTER_TRANSITION,
        TAPE_STOP_VINYL_BRAKE,
        REVERSE_CYMBAL_WHOOSH,
        SOFT_BUBBLE_POP,
        CRISP_MOUSE_CLICK,
        MODERN_DIGITAL_TAP,
        MECHANICAL_KEYBOARD,
        PAPER_SLIDE_SWIPE,
        MARKER_DRAW,
        NOTIFICATION_DING,
        SUB_BASS_DROP,
        CINEMATIC_TENSION_RISER,
        METALLIC_SHIMMER,
        SCIFI_SERVO_WHIR,
        LOW_IMPACT_THUD,
        ELECTRICAL_POWER_UP,
        DSLR_SHUTTER_CLICK,
        CARDBOARD_UNBOXING,
        PLASTIC_PEEL,
        SMARTPHONE_VIBRATE,
        WATER_SPLASH_UNDERWATER,
        ELECTRONIC_POWER_DOWN,
        DIGITAL_LASER_SCANNER,
        CASH_REGISTER_CHACHING,
        COIN_DROP_CLINK,
        SUCCESS_CHIME,
        WRONG_ANSWER_BUZZER,
        CLOCK_TICKING,
        BOXING_BELL,
        LEVEL_UP_RETRO,
        RECORD_SCRATCH,
        VINE_BOOM,
        CRICKET_CHIRPING,
        SAD_TROMBONE,
        CARTOON_BOING,
        SWOOSH_POP_COMBO,
        TV_STATIC_GLITCH_BUZZ,
        // Nature & Ambience (10)
        RAIN_LOOP,
        THUNDER_CLAP,
        OCEAN_WAVES,
        FOREST_BIRDS,
        CAMPFIRE_CRACKLE,
        NIGHT_WIND,
        WATERFALL_RUSH,
        FOOTSTEPS_GRAVEL,
        FOOTSTEPS_WOOD,
        HEARTBEAT_PULSE,
        // Action & Foley (10)
        PUNCH_IMPACT,
        SWORD_SLASH,
        GUNSHOT_CRISP,
        DOOR_SLAM,
        GLASS_BREAK,
        ZIP_FLYBY,
        POLICE_SIREN,
        CAR_HORN_HONK,
        HELICOPTER_ROTOR,
        EXPLOSION_BOOM,
        // Human & Crowd (10)
        CROWD_APPLAUSE,
        CROWD_CHEERING,
        COMEDY_LAUGH_TRACK,
        DRAMATIC_GASP,
        CROWD_BOOING,
        HEAVY_SIGH,
        FINGER_SNAP,
        WOLF_WHISTLE,
        THROAT_CLEAR,
        SHHH_WHISPER,
        // Viral & Indian Meme SFX (10)
        TABLA_DHOL_ROLL,
        BANSURI_FLUTE_RIFF,
        DESI_SHEHNAI,
        COMEDY_RIMSHOT,
        INDIAN_SOAP_DRAMATIC,
        MEME_WAIT_WHAT_SWEEP,
        MLG_AIRHORN,
        CENSOR_BLEEP_1KHZ,
        BRUH_LOW_SYNTH,
        ANIME_SPARKLE_CHIME,
        // Gaming & Esports (8)
        GAME_VICTORY_FANFARE,
        GAME_COIN_COLLECT,
        GAME_HEADSHOT_DING,
        GAME_SHIELD_BREAK,
        GAME_LASER_PEW,
        GAME_8BIT_JUMP,
        GAME_COUNTDOWN_321,
        GAME_POWER_SHIELD_UP,
        // Creator / Vlog / UI (10)
        UI_SUBSCRIBE_BELL,
        UI_CAMERA_AF_BEEP,
        UI_KEY_SINGLE_TAP,
        UI_POP_BUBBLE_TRIO,
        UI_TYPEWRITER_RETURN,
        UI_PAGE_FLIP,
        UI_PEN_SIGN,
        UI_GLITCH_STATIC_BURST,
        UI_VINYL_NEEDLE_DROP,
        UI_TEXT_WHOOSH_SNAP,
        // Cinematic / Horror / Action (12)
        HORROR_BRAAM_DRONE,
        HORROR_JUMPSCARE_STING,
        SCIFI_TELEPORT_WARP,
        SCIFI_RADAR_PING,
        CINEMA_MONSTER_ROAR,
        ACTION_SWORD_CLASH,
        ACTION_BOW_ARROW,
        CINEMA_FIREBALL_WHOOSH,
        FOLEY_ICE_SHATTER,
        SCIFI_ELECTRIC_ARC,
        CINEMA_BASS_THUMP,
        CINEMA_ORCHESTRA_HIT,
        // Comedy / Meme / Desi (12)
        DESI_SITAR_STING,
        DESI_DHOLAK_FILL,
        DESI_HARMONIUM_CHORD,
        DESI_TEMPLE_GHANTI,
        MEME_KID_GIGGLE,
        MEME_CLOWN_HONK,
        MEME_DUCK_QUACK,
        MEME_SLIDE_WHISTLE,
        MEME_RECORD_REWIND,
        ALERT_JACKPOT_COINS,
        ALERT_SIREN_ALARM,
        CROWD_WOOHOO_CHEER
    }

    enum class CustomSfxWaveform(val label: String) {
        SINE("Sine Sub/Tone"),
        SAW("Analog Saw"),
        SQUARE("Retro Square"),
        NOISE_BURST("Filtered Noise/Impact"),
        FM_BELL("FM Metallic Bell")
    }

    data class AiSfxParameters(
        val title: String = "AI Custom SFX",
        val baseFreqHz: Float = 220f,
        val endFreqHz: Float = 80f,
        val noiseMix: Float = 0.25f,
        val decayRate: Float = 3.2f,
        val modHz: Float = 12f,
        val durationMs: Long = 1200L,
        val waveform: CustomSfxWaveform = CustomSfxWaveform.SINE
    )

    data class SfxSpec(
        val id: String,
        val title: String,
        val categoryTag: String,
        val durationMs: Long,
        val recipe: SfxRecipe
    )

    val allSpecs: List<SfxSpec> = listOf(
        // Transition & Whoosh
        SfxSpec("sfx_42_fast_whoosh", "Fast Short Whoosh", "SFX • Whoosh", 650L, SfxRecipe.FAST_SHORT_WHOOSH),
        SfxSpec("sfx_42_deep_whoosh", "Deep Cinematic Whoosh / Bass Whoosh", "SFX • Whoosh", 1800L, SfxRecipe.DEEP_CINEMATIC_WHOOSH),
        SfxSpec("sfx_42_airy_swish", "Soft Airy Swish", "SFX • Whoosh", 800L, SfxRecipe.SOFT_AIRY_SWISH),
        SfxSpec("sfx_42_whip_pan", "Whip Pan Whoosh Sound Effect", "SFX • Transition", 750L, SfxRecipe.WHIP_PAN_WHOOSH),
        SfxSpec("sfx_42_glitch_tr", "Glitch Transition Sound Effect", "SFX • Transition", 950L, SfxRecipe.GLITCH_TRANSITION),
        SfxSpec("sfx_42_cam_tr", "Camera Shutter Transition Sound", "SFX • Transition", 700L, SfxRecipe.CAMERA_SHUTTER_TRANSITION),
        SfxSpec("sfx_42_tape_stop", "Tape Stop / Vinyl Brake Sound Effect", "SFX • Transition", 1300L, SfxRecipe.TAPE_STOP_VINYL_BRAKE),
        SfxSpec("sfx_42_rev_cymbal", "Reverse Cymbal / Reverse Whoosh", "SFX • Transition", 1900L, SfxRecipe.REVERSE_CYMBAL_WHOOSH),
        // UI & Motion
        SfxSpec("sfx_42_bubble_pop", "Soft Bubble Pop Sound Effect", "SFX • UI / Pop", 450L, SfxRecipe.SOFT_BUBBLE_POP),
        SfxSpec("sfx_42_mouse_click", "Crisp Mouse Click / UI Click Sound", "SFX • UI", 300L, SfxRecipe.CRISP_MOUSE_CLICK),
        SfxSpec("sfx_42_digital_tap", "Modern Digital UI Tap / Blip", "SFX • UI", 350L, SfxRecipe.MODERN_DIGITAL_TAP),
        SfxSpec("sfx_42_mech_kbd", "Mechanical Keyboard Typing Sound Effect", "SFX • UI / Tech", 1800L, SfxRecipe.MECHANICAL_KEYBOARD),
        SfxSpec("sfx_42_paper_slide", "Paper Slide / Card Swipe Sound Effect", "SFX • Foley", 650L, SfxRecipe.PAPER_SLIDE_SWIPE),
        SfxSpec("sfx_42_marker_draw", "Marker / Highlighter Draw Sound Effect", "SFX • Foley", 950L, SfxRecipe.MARKER_DRAW),
        SfxSpec("sfx_42_notif_ding", "Notification Ding / Soft Ping", "SFX • Alert", 900L, SfxRecipe.NOTIFICATION_DING),
        // Cinematic & Sci-Fi
        SfxSpec("sfx_42_sub_drop", "Cinematic Sub Bass Drop / Deep Boom", "SFX • Cinematic", 2400L, SfxRecipe.SUB_BASS_DROP),
        SfxSpec("sfx_42_tension_riser", "Cinematic Tension Riser", "SFX • Cinematic", 2800L, SfxRecipe.CINEMATIC_TENSION_RISER),
        SfxSpec("sfx_42_shimmer", "Shimmer / Metallic Shine Sound Effect", "SFX • Cinematic", 1400L, SfxRecipe.METALLIC_SHIMMER),
        SfxSpec("sfx_42_scifi_servo", "Sci-Fi Servo / Robotic Whir Sound Effect", "SFX • Sci-Fi", 1200L, SfxRecipe.SCIFI_SERVO_WHIR),
        SfxSpec("sfx_42_low_thud", "Low Impact Thud / Cinematic Hit", "SFX • Impact", 1100L, SfxRecipe.LOW_IMPACT_THUD),
        SfxSpec("sfx_42_elec_charge", "Electrical Charge / Power Up Sound", "SFX • Sci-Fi", 1500L, SfxRecipe.ELECTRICAL_POWER_UP),
        // Tech, ASMR & Foley
        SfxSpec("sfx_42_dslr_click", "DSLR Camera Shutter Click Sound", "SFX • Tech", 550L, SfxRecipe.DSLR_SHUTTER_CLICK),
        SfxSpec("sfx_42_cardboard", "Cardboard Box Slide / Unboxing ASMR Sound", "SFX • ASMR", 1400L, SfxRecipe.CARDBOARD_UNBOXING),
        SfxSpec("sfx_42_plastic_peel", "Plastic Peel / Screen Protector Peel Sound", "SFX • ASMR", 1300L, SfxRecipe.PLASTIC_PEEL),
        SfxSpec("sfx_42_phone_vibe", "Smartphone Vibrate / Haptic Buzz Sound", "SFX • Tech", 1100L, SfxRecipe.SMARTPHONE_VIBRATE),
        SfxSpec("sfx_42_water_splash", "Water Splash / Underwater Muffle Sound", "SFX • Foley", 1500L, SfxRecipe.WATER_SPLASH_UNDERWATER),
        SfxSpec("sfx_42_power_down", "Electronic Power Down / Shutdown Sound", "SFX • Tech", 1300L, SfxRecipe.ELECTRONIC_POWER_DOWN),
        SfxSpec("sfx_42_laser_scan", "Digital Scanner / Laser Scan Beep", "SFX • Sci-Fi", 1100L, SfxRecipe.DIGITAL_LASER_SCANNER),
        // Alerts, Money & Games
        SfxSpec("sfx_42_chaching", "Cash Register Cha-Ching Sound Effect", "SFX • Alert", 1200L, SfxRecipe.CASH_REGISTER_CHACHING),
        SfxSpec("sfx_42_coin_drop", "Coin Drop / Coin Clink Sound", "SFX • Foley", 950L, SfxRecipe.COIN_DROP_CLINK),
        SfxSpec("sfx_42_success_chime", "Success Chime / Correct Answer Ding", "SFX • Alert", 1100L, SfxRecipe.SUCCESS_CHIME),
        SfxSpec("sfx_42_wrong_buzzer", "Wrong Answer Buzzer / Error Beep", "SFX • Alert", 1000L, SfxRecipe.WRONG_ANSWER_BUZZER),
        SfxSpec("sfx_42_clock_tick", "Clock Ticking / Stopwatch Beep", "SFX • Timer", 2000L, SfxRecipe.CLOCK_TICKING),
        SfxSpec("sfx_42_boxing_bell", "Boxing Bell Ding Ding", "SFX • Impact", 1700L, SfxRecipe.BOXING_BELL),
        SfxSpec("sfx_42_level_up", "Level Up / Retro Power Up Chime", "SFX • Game", 1250L, SfxRecipe.LEVEL_UP_RETRO),
        // Viral & Comedy
        SfxSpec("sfx_42_record_scratch", "Record Scratch Sound Effect", "SFX • Viral", 850L, SfxRecipe.RECORD_SCRATCH),
        SfxSpec("sfx_42_vine_boom", "Vine Boom / Dramatic Thud", "SFX • Viral", 1600L, SfxRecipe.VINE_BOOM),
        SfxSpec("sfx_42_cricket", "Cricket Chirping Sound Effect", "SFX • Comedy", 2000L, SfxRecipe.CRICKET_CHIRPING),
        SfxSpec("sfx_42_sad_trombone", "Sad Trombone (Wah Wah Waaah)", "SFX • Comedy", 2300L, SfxRecipe.SAD_TROMBONE),
        SfxSpec("sfx_42_boing", "Cartoon Boing / Spring Bounce", "SFX • Comedy", 1050L, SfxRecipe.CARTOON_BOING),
        SfxSpec("sfx_42_swoosh_pop", "Swoosh + Pop Combo", "SFX • Transition", 850L, SfxRecipe.SWOOSH_POP_COMBO),
        SfxSpec("sfx_42_tv_static", "TV Static / Glitch Buzz", "SFX • Glitch", 1200L, SfxRecipe.TV_STATIC_GLITCH_BUZZ),
        // Nature & Ambience (10)
        SfxSpec("sfx_nat_rain", "Steady Rainshower Ambience", "SFX • Nature", 3000L, SfxRecipe.RAIN_LOOP),
        SfxSpec("sfx_nat_thunder", "Distant Rolling Thunder Clap", "SFX • Nature", 3200L, SfxRecipe.THUNDER_CLAP),
        SfxSpec("sfx_nat_ocean", "Calm Ocean Waves Crash", "SFX • Nature", 3200L, SfxRecipe.OCEAN_WAVES),
        SfxSpec("sfx_nat_birds", "Morning Forest Birds Chirp", "SFX • Nature", 2600L, SfxRecipe.FOREST_BIRDS),
        SfxSpec("sfx_nat_campfire", "Cozy Campfire Wood Crackle", "SFX • Nature", 2800L, SfxRecipe.CAMPFIRE_CRACKLE),
        SfxSpec("sfx_nat_wind", "Cinematic Mountain Night Wind", "SFX • Nature", 3000L, SfxRecipe.NIGHT_WIND),
        SfxSpec("sfx_nat_waterfall", "Mighty Waterfall Mist Rush", "SFX • Nature", 2800L, SfxRecipe.WATERFALL_RUSH),
        SfxSpec("sfx_nat_steps_gravel", "Footsteps on Gravel Path", "SFX • Foley", 2200L, SfxRecipe.FOOTSTEPS_GRAVEL),
        SfxSpec("sfx_nat_steps_wood", "Footsteps on Wooden Floor", "SFX • Foley", 2200L, SfxRecipe.FOOTSTEPS_WOOD),
        SfxSpec("sfx_nat_heartbeat", "Tension Heartbeat Lub-Dub", "SFX • Dramatic", 2400L, SfxRecipe.HEARTBEAT_PULSE),
        // Action & Foley (10)
        SfxSpec("sfx_act_punch", "Heavy Action Punch Impact", "SFX • Action", 750L, SfxRecipe.PUNCH_IMPACT),
        SfxSpec("sfx_act_sword", "Sharp Katana Sword Slash", "SFX • Action", 900L, SfxRecipe.SWORD_SLASH),
        SfxSpec("sfx_act_gunshot", "Crisp Movie Gunshot Crack", "SFX • Action", 1100L, SfxRecipe.GUNSHOT_CRISP),
        SfxSpec("sfx_act_door_slam", "Heavy Wooden Door Slam", "SFX • Foley", 1050L, SfxRecipe.DOOR_SLAM),
        SfxSpec("sfx_act_glass_break", "Shattering Window Glass Break", "SFX • Foley", 1400L, SfxRecipe.GLASS_BREAK),
        SfxSpec("sfx_act_zip_flyby", "High Speed Doppler Flyby", "SFX • Action", 1100L, SfxRecipe.ZIP_FLYBY),
        SfxSpec("sfx_act_police_siren", "Emergency Police Siren Wail", "SFX • Urban", 2600L, SfxRecipe.POLICE_SIREN),
        SfxSpec("sfx_act_car_horn", "Double Car Horn Beep-Beep", "SFX • Urban", 1250L, SfxRecipe.CAR_HORN_HONK),
        SfxSpec("sfx_act_helicopter", "Helicopter Chopper Blades", "SFX • Action", 2800L, SfxRecipe.HELICOPTER_ROTOR),
        SfxSpec("sfx_act_explosion", "Blockbuster Deep Explosion", "SFX • Action", 2600L, SfxRecipe.EXPLOSION_BOOM),
        // Human & Crowd (10)
        SfxSpec("sfx_hum_applause", "Warm Studio Crowd Applause", "SFX • Crowd", 2800L, SfxRecipe.CROWD_APPLAUSE),
        SfxSpec("sfx_hum_cheer", "Stadium Crowd Cheering Roar", "SFX • Crowd", 2600L, SfxRecipe.CROWD_CHEERING),
        SfxSpec("sfx_hum_laugh", "Sitcom Comedy Laugh Burst", "SFX • Comedy", 2200L, SfxRecipe.COMEDY_LAUGH_TRACK),
        SfxSpec("sfx_hum_gasp", "Shocked Crowd Gasp", "SFX • Crowd", 1100L, SfxRecipe.DRAMATIC_GASP),
        SfxSpec("sfx_hum_boo", "Crowd Disappointed Booing", "SFX • Crowd", 2000L, SfxRecipe.CROWD_BOOING),
        SfxSpec("sfx_hum_sigh", "Exhausted Heavy Exhale Sigh", "SFX • Human", 1400L, SfxRecipe.HEAVY_SIGH),
        SfxSpec("sfx_hum_snap", "Crisp Double Finger Snap", "SFX • Human", 750L, SfxRecipe.FINGER_SNAP),
        SfxSpec("sfx_hum_whistle", "Cheerful Reaction Whistle", "SFX • Human", 1200L, SfxRecipe.WOLF_WHISTLE),
        SfxSpec("sfx_hum_throat_clear", "Awkward Ahem Throat Clear", "SFX • Comedy", 1050L, SfxRecipe.THROAT_CLEAR),
        SfxSpec("sfx_hum_shhh", "Quiet Shhh Whisper Hush", "SFX • Human", 1100L, SfxRecipe.SHHH_WHISPER),
        // Viral & Indian Meme SFX (10)
        SfxSpec("sfx_ind_tabla_roll", "Fast Tabla / Dhol Tasha Roll", "SFX • Desi", 1800L, SfxRecipe.TABLA_DHOL_ROLL),
        SfxSpec("sfx_ind_bansuri", "Soulful Bansuri Flute Phrase", "SFX • Desi", 2200L, SfxRecipe.BANSURI_FLUTE_RIFF),
        SfxSpec("sfx_ind_shehnai", "Festive Desi Wedding Shehnai", "SFX • Desi", 2000L, SfxRecipe.DESI_SHEHNAI),
        SfxSpec("sfx_meme_rimshot", "Ba-Dum-Tss Comedy Rimshot", "SFX • Comedy", 1400L, SfxRecipe.COMEDY_RIMSHOT),
        SfxSpec("sfx_ind_soap_drama", "Daily Soap Dramatic Sting", "SFX • Viral", 1900L, SfxRecipe.INDIAN_SOAP_DRAMATIC),
        SfxSpec("sfx_meme_wait_what", "Wait What!? Confusion Sweep", "SFX • Viral", 1300L, SfxRecipe.MEME_WAIT_WHAT_SWEEP),
        SfxSpec("sfx_meme_airhorn", "Viral Hype Stadium Airhorn", "SFX • Viral", 1500L, SfxRecipe.MLG_AIRHORN),
        SfxSpec("sfx_meme_bleep", "TV Censor 1kHz Bleep", "SFX • Viral", 900L, SfxRecipe.CENSOR_BLEEP_1KHZ),
        SfxSpec("sfx_meme_bruh", "Deadpan Bruh Bass Drop", "SFX • Viral", 1100L, SfxRecipe.BRUH_LOW_SYNTH),
        SfxSpec("sfx_meme_anime_sparkle", "Anime Sparkle Flash Chime", "SFX • Anime", 1300L, SfxRecipe.ANIME_SPARKLE_CHIME),
        // Gaming & Esports (8)
        SfxSpec("sfx_pro_game_victory", "Victory Fanfare Brass", "SFX • Game", 2200L, SfxRecipe.GAME_VICTORY_FANFARE),
        SfxSpec("sfx_pro_game_coin", "Arcade Coin Collect", "SFX • Game", 700L, SfxRecipe.GAME_COIN_COLLECT),
        SfxSpec("sfx_pro_game_headshot", "Esports Hitmarker Ding", "SFX • Game", 600L, SfxRecipe.GAME_HEADSHOT_DING),
        SfxSpec("sfx_pro_game_shield", "Energy Shield Break", "SFX • Game", 1100L, SfxRecipe.GAME_SHIELD_BREAK),
        SfxSpec("sfx_pro_game_laser_pew", "Sci-Fi Laser Pew", "SFX • Sci-Fi", 650L, SfxRecipe.GAME_LASER_PEW),
        SfxSpec("sfx_pro_game_jump", "8-Bit Retro Jump", "SFX • Game", 550L, SfxRecipe.GAME_8BIT_JUMP),
        SfxSpec("sfx_pro_game_countdown", "Race Countdown 3-2-1 Go", "SFX • Timer", 2800L, SfxRecipe.GAME_COUNTDOWN_321),
        SfxSpec("sfx_pro_game_shield_up", "Power Shield Recharge", "SFX • Game", 1300L, SfxRecipe.GAME_POWER_SHIELD_UP),
        // Creator / Vlog / UI (10)
        SfxSpec("sfx_pro_ui_sub_bell", "YouTube Bell Subscribe Ting", "SFX • Alert", 1300L, SfxRecipe.UI_SUBSCRIBE_BELL),
        SfxSpec("sfx_pro_ui_af_beep", "Camera Autofocus Double Beep", "SFX • Tech", 650L, SfxRecipe.UI_CAMERA_AF_BEEP),
        SfxSpec("sfx_pro_ui_key_tap", "Crisp Single Keycap Press", "SFX • UI", 320L, SfxRecipe.UI_KEY_SINGLE_TAP),
        SfxSpec("sfx_pro_ui_pop_trio", "Triple Chat Bubble Pop", "SFX • UI / Pop", 950L, SfxRecipe.UI_POP_BUBBLE_TRIO),
        SfxSpec("sfx_pro_ui_typewriter", "Typewriter Bell Carriage", "SFX • Foley", 1400L, SfxRecipe.UI_TYPEWRITER_RETURN),
        SfxSpec("sfx_pro_ui_page_flip", "Book Page Flip", "SFX • Foley", 750L, SfxRecipe.UI_PAGE_FLIP),
        SfxSpec("sfx_pro_ui_pen_sign", "Quick Pen Signature Scratch", "SFX • ASMR", 900L, SfxRecipe.UI_PEN_SIGN),
        SfxSpec("sfx_pro_ui_glitch_burst", "Digital Glitch Data Burst", "SFX • Glitch", 850L, SfxRecipe.UI_GLITCH_STATIC_BURST),
        SfxSpec("sfx_pro_ui_vinyl_drop", "Vinyl Record Needle Drop", "SFX • Lo-Fi", 1200L, SfxRecipe.UI_VINYL_NEEDLE_DROP),
        SfxSpec("sfx_pro_ui_text_snap", "Kinetic Text Snap Whoosh", "SFX • Transition", 600L, SfxRecipe.UI_TEXT_WHOOSH_SNAP),
        // Cinematic / Horror / Action (12)
        SfxSpec("sfx_pro_horror_drone", "Dark Horror Suspense Drone", "SFX • Horror", 3000L, SfxRecipe.HORROR_BRAAM_DRONE),
        SfxSpec("sfx_pro_horror_scare", "Violin Jump Scare Sting", "SFX • Horror", 1400L, SfxRecipe.HORROR_JUMPSCARE_STING),
        SfxSpec("sfx_pro_scifi_teleport", "Quantum Teleport Warp", "SFX • Sci-Fi", 1500L, SfxRecipe.SCIFI_TELEPORT_WARP),
        SfxSpec("sfx_pro_scifi_radar", "Sonar Radar Ping", "SFX • Sci-Fi", 1600L, SfxRecipe.SCIFI_RADAR_PING),
        SfxSpec("sfx_pro_cinema_roar", "Deep Creature Growl Roar", "SFX • Action", 2200L, SfxRecipe.CINEMA_MONSTER_ROAR),
        SfxSpec("sfx_pro_act_sword_clash", "Steel Sword Clash Ring", "SFX • Action", 1200L, SfxRecipe.ACTION_SWORD_CLASH),
        SfxSpec("sfx_pro_act_arrow", "Bow Twang & Arrow Flyby", "SFX • Action", 950L, SfxRecipe.ACTION_BOW_ARROW),
        SfxSpec("sfx_pro_cinema_fireball", "Blazing Fireball Whoosh", "SFX • Whoosh", 1500L, SfxRecipe.CINEMA_FIREBALL_WHOOSH),
        SfxSpec("sfx_pro_foley_ice", "Crystal Ice Freeze Shatter", "SFX • Foley", 1300L, SfxRecipe.FOLEY_ICE_SHATTER),
        SfxSpec("sfx_pro_scifi_elec_arc", "High Voltage Electric Arc", "SFX • Glitch", 1250L, SfxRecipe.SCIFI_ELECTRIC_ARC),
        SfxSpec("sfx_pro_cinema_thump", "Trailer Deep Chest Thump", "SFX • Impact", 1350L, SfxRecipe.CINEMA_BASS_THUMP),
        SfxSpec("sfx_pro_cinema_orch_hit", "Dramatic Orchestra Hit", "SFX • Cinematic", 1500L, SfxRecipe.CINEMA_ORCHESTRA_HIT),
        // Comedy / Meme / Desi (12)
        SfxSpec("sfx_pro_desi_sitar_sting", "Desi Sitar Meend Sting", "SFX • Desi", 1600L, SfxRecipe.DESI_SITAR_STING),
        SfxSpec("sfx_pro_desi_dholak_fill", "Desi Dholak Na-Dhin Fill", "SFX • Desi", 1700L, SfxRecipe.DESI_DHOLAK_FILL),
        SfxSpec("sfx_pro_desi_harmonium", "Desi Harmonium Swell", "SFX • Desi", 2000L, SfxRecipe.DESI_HARMONIUM_CHORD),
        SfxSpec("sfx_pro_desi_ghanti", "Sacred Temple Bell Ghanti", "SFX • Desi", 2400L, SfxRecipe.DESI_TEMPLE_GHANTI),
        SfxSpec("sfx_pro_meme_giggle", "Playful Cartoon Giggle", "SFX • Comedy", 1250L, SfxRecipe.MEME_KID_GIGGLE),
        SfxSpec("sfx_pro_meme_honk", "Comedy Clown Horn Honk", "SFX • Comedy", 950L, SfxRecipe.MEME_CLOWN_HONK),
        SfxSpec("sfx_pro_meme_quack", "Cartoon Duck Quack-Quack", "SFX • Comedy", 850L, SfxRecipe.MEME_DUCK_QUACK),
        SfxSpec("sfx_pro_meme_slide_whistle", "Slide Whistle Up & Down", "SFX • Comedy", 1300L, SfxRecipe.MEME_SLIDE_WHISTLE),
        SfxSpec("sfx_pro_meme_rewind", "Tape Record Rewind Zip", "SFX • Viral", 1050L, SfxRecipe.MEME_RECORD_REWIND),
        SfxSpec("sfx_pro_alert_jackpot", "Jackpot Win Coin Cascade", "SFX • Alert", 1800L, SfxRecipe.ALERT_JACKPOT_COINS),
        SfxSpec("sfx_pro_alert_siren", "Red Alert Warning Alarm", "SFX • Alert", 1800L, SfxRecipe.ALERT_SIREN_ALARM),
        SfxSpec("sfx_pro_crowd_woohoo", "Excited Group Woohoo!", "SFX • Crowd", 1500L, SfxRecipe.CROWD_WOOHOO_CHEER)
    )

    const val NATIVE_SAMPLE_RATE = 44100
    const val NATIVE_CHANNELS = 2
    private val synthesisLock = Any()

    private val specById: Map<String, SfxSpec> = allSpecs.associateBy { it.id }

    fun buildAudioTrackItems(audioDir: File): List<AudioTrackItem> {
        return allSpecs.map { spec ->
            val targetFile = File(audioDir, "${spec.id}.wav")
            AudioTrackItem(
                id = spec.id,
                title = spec.title,
                categoryTag = spec.categoryTag,
                durationMs = spec.durationMs,
                uriString = Uri.fromFile(targetFile).toString(),
                isBuiltIn = true,
                isSoundFx = true
            )
        }
    }

    /**
     * Checks whether [file] is a complete 44.1kHz 16-bit Stereo PCM WAV file matching Media3's native mixer format.
     */
    fun isValidNativeStereoWav(file: File): Boolean {
        if (!file.exists() || file.length() < 512L) return false
        return runCatching {
            val header = ByteArray(44)
            file.inputStream().use { ins ->
                if (ins.read(header) < 44) return@runCatching false
            }
            val bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            val channels = bb.getShort(22).toInt()
            val sampleRate = bb.getInt(24)
            channels == NATIVE_CHANNELS && sampleRate == NATIVE_SAMPLE_RATE
        }.getOrDefault(false)
    }

    /**
     * Lazily synthesizes a single 44.1kHz Stereo SFX WAV file on demand using atomic temp-file swap.
     * Guarantees zero startup delay, zero resampling latency in Media3 AudioMixer, and thread-safe caching.
     */
    fun ensureTrackSynthesized(context: Context, trackId: String): File? {
        val spec = specById[trackId] ?: return null
        val dir = runCatching { File(context.filesDir, "audio_library").apply { mkdirs() } }.getOrNull() ?: return null
        val outFile = File(dir, "${spec.id}.wav")
        if (isValidNativeStereoWav(outFile)) return outFile
        synchronized(synthesisLock) {
            if (!isValidNativeStereoWav(outFile)) {
                runCatching { synthesizeToFileAtomic(outFile, spec) }
            }
        }
        return outFile.takeIf { isValidNativeStereoWav(it) }
    }

    fun findSpecIdFromUri(uriString: String): String? {
        val fileName = uriString.substringAfterLast('/').substringBefore('?')
        if (!fileName.endsWith(".wav")) return null
        val id = fileName.removeSuffix(".wav")
        return id.takeIf { specById.containsKey(it) }
    }

    fun synthesizePcmSamples(spec: SfxSpec, sampleRate: Int = NATIVE_SAMPLE_RATE): ShortArray {
        val totalSamples = ((sampleRate * spec.durationMs) / 1000L).toInt().coerceAtLeast(2205)
        val out = ShortArray(totalSamples)
        val durSec = totalSamples.toDouble() / sampleRate.toDouble()
        val rng = Random(spec.id.hashCode())

        var lp1 = 0.0
        var lp2 = 0.0
        var bp = 0.0
        var phase = 0.0

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val p = (t / durSec).coerceIn(0.0, 1.0)
            val white = rng.nextDouble() * 2.0 - 1.0

            val sample = when (spec.recipe) {
                SfxRecipe.FAST_SHORT_WHOOSH -> {
                    val env = sin(PI * p) * sin(PI * p)
                    val cut = 0.06 + 0.34 * env
                    lp1 += cut * (white - lp1)
                    val tone = sin(2.0 * PI * (180.0 + 620.0 * env) * t) * 0.28
                    (lp1 * 1.6 + tone) * env
                }
                SfxRecipe.DEEP_CINEMATIC_WHOOSH -> {
                    val env = sin(PI * p)
                    lp1 += (0.02 + 0.14 * env) * (white - lp1)
                    val sub = sin(2.0 * PI * (48.0 + 95.0 * env) * t) * 0.65
                    (lp1 * 1.4 + sub) * env * env
                }
                SfxRecipe.SOFT_AIRY_SWISH -> {
                    val env = sin(PI * p)
                    lp1 += 0.18 * (white - lp1)
                    val highAir = (white - lp1) * 0.65
                    val body = sin(2.0 * PI * (420.0 + 380.0 * p) * t) * 0.14
                    (highAir + body) * env * 0.85
                }
                SfxRecipe.WHIP_PAN_WHOOSH -> {
                    val peak = exp(-((p - 0.38) * (p - 0.38)) / 0.032)
                    val freq = 140.0 + 1250.0 * peak
                    phase += 2.0 * PI * freq / sampleRate
                    lp1 += (0.08 + 0.45 * peak) * (white - lp1)
                    (sin(phase) * 0.42 + lp1 * 1.35) * peak
                }
                SfxRecipe.GLITCH_TRANSITION -> {
                    val env = sin(PI * p)
                    val gate = if (((t * 36.0).toInt() % 3) != 0) 1.0 else 0.15
                    val bitFreq = if (((t * 19.0).toInt() % 2) == 0) 210.0 else 680.0
                    val sq = if (sin(2.0 * PI * bitFreq * t) >= 0.0) 0.55 else -0.55
                    (sq * 0.6 + white * 0.55) * env * gate
                }
                SfxRecipe.CAMERA_SHUTTER_TRANSITION -> {
                    val s1 = exp(-t * 68.0) * (white * 0.8 + sin(2.0 * PI * 1850.0 * t) * 0.3)
                    val s2 = if (t > 0.075) exp(-(t - 0.075) * 75.0) * (white * 0.7 + sin(2.0 * PI * 1420.0 * t) * 0.3) else 0.0
                    val air = sin(PI * p) * white * 0.18
                    (s1 + s2 * 0.9 + air) * 1.1
                }
                SfxRecipe.TAPE_STOP_VINYL_BRAKE -> {
                    val speed = (1.0 - p * p).coerceAtLeast(0.02)
                    val freq = 340.0 * speed
                    phase += 2.0 * PI * freq / sampleRate
                    val tone = sin(phase) * 0.55 + sin(phase * 2.0) * 0.25 + sin(phase * 1.5) * 0.20
                    tone * (1.0 - p * 0.75) * exp(-p * 0.9)
                }
                SfxRecipe.REVERSE_CYMBAL_WHOOSH -> {
                    val ramp = p * p * p
                    lp1 += 0.25 * (white - lp1)
                    val shimmer = (white - lp1) * 0.75 + sin(2.0 * PI * (600.0 + 1800.0 * p) * t) * 0.18
                    shimmer * ramp * (if (p > 0.95) (1.0 - p) / 0.05 else 1.0)
                }
                SfxRecipe.SOFT_BUBBLE_POP -> {
                    val env = exp(-t * 22.0)
                    val freq = 280.0 + 820.0 * (1.0 - exp(-t * 32.0))
                    phase += 2.0 * PI * freq / sampleRate
                    sin(phase) * env * 0.92
                }
                SfxRecipe.CRISP_MOUSE_CLICK -> {
                    val click1 = exp(-t * 240.0) * (sin(2.0 * PI * 2800.0 * t) * 0.5 + white * 0.65)
                    val click2 = if (t > 0.055) exp(-(t - 0.055) * 260.0) * (sin(2.0 * PI * 2200.0 * t) * 0.4 + white * 0.5) else 0.0
                    (click1 + click2 * 0.75) * 1.25
                }
                SfxRecipe.MODERN_DIGITAL_TAP -> {
                    val env = exp(-t * 42.0)
                    val f = 920.0 + 480.0 * exp(-t * 60.0)
                    sin(2.0 * PI * f * t) * env * 0.85
                }
                SfxRecipe.MECHANICAL_KEYBOARD -> {
                    val keyRate = 9.5
                    val kFrac = (t * keyRate) - (t * keyRate).toInt()
                    val kIdx = (t * keyRate).toInt()
                    val pitchVar = 1500.0 + (kIdx * 233 % 700)
                    val env = exp(-kFrac * 38.0)
                    (white * 0.55 + sin(2.0 * PI * pitchVar * kFrac) * 0.45) * env * 0.9
                }
                SfxRecipe.PAPER_SLIDE_SWIPE -> {
                    val env = sin(PI * p)
                    lp1 += 0.35 * (white - lp1)
                    val crisp = (white - lp1) * 0.72 + lp1 * 0.25
                    crisp * env * (0.65 + 0.35 * sin(2.0 * PI * 14.0 * t))
                }
                SfxRecipe.MARKER_DRAW -> {
                    val env = sin(PI * p)
                    val squeak = sin(2.0 * PI * (1350.0 + 220.0 * sin(2.0 * PI * 5.0 * t)) * t) * 0.22
                    lp1 += 0.28 * (white - lp1)
                    ((white - lp1) * 0.45 + squeak) * env
                }
                SfxRecipe.NOTIFICATION_DING -> {
                    val env1 = exp(-t * 4.5)
                    val env2 = if (t > 0.12) exp(-(t - 0.12) * 3.8) else 0.0
                    sin(2.0 * PI * 1046.5 * t) * env1 * 0.55 + sin(2.0 * PI * 1567.98 * t) * env2 * 0.52
                }
                SfxRecipe.SUB_BASS_DROP -> {
                    val freq = 138.0 * exp(-p * 2.4) + 30.0
                    phase += 2.0 * PI * freq / sampleRate
                    val env = exp(-p * 1.85)
                    val punch = exp(-t * 45.0) * white * 0.3
                    tanh((sin(phase) * 1.15 + punch) * env)
                }
                SfxRecipe.CINEMATIC_TENSION_RISER -> {
                    val freq = 75.0 + 820.0 * p * p
                    phase += 2.0 * PI * freq / sampleRate
                    val saw = ((phase / (2.0 * PI)) % 1.0) * 2.0 - 1.0
                    val sub = sin(2.0 * PI * (55.0 + 90.0 * p) * t)
                    (saw * 0.38 + sub * 0.35 + white * 0.25 * p) * p * p
                }
                SfxRecipe.METALLIC_SHIMMER -> {
                    val env = sin(PI * p) * exp(-p * 1.2)
                    val s = sin(2.0 * PI * 1760.0 * t) * 0.35 +
                        sin(2.0 * PI * 2637.0 * t) * 0.28 +
                        sin(2.0 * PI * 3520.0 * t) * 0.22 +
                        sin(2.0 * PI * 4978.0 * t) * 0.15
                    s * env * (0.7 + 0.3 * sin(2.0 * PI * 9.0 * t))
                }
                SfxRecipe.SCIFI_SERVO_WHIR -> {
                    val mod = 240.0 + 420.0 * sin(PI * p) + 45.0 * sin(2.0 * PI * 18.0 * t)
                    phase += 2.0 * PI * mod / sampleRate
                    val env = sin(PI * p)
                    (sin(phase) * 0.5 + sin(phase * 2.0) * 0.25 + white * 0.12) * env
                }
                SfxRecipe.LOW_IMPACT_THUD -> {
                    val env = exp(-t * 5.2)
                    val freq = 110.0 * exp(-t * 9.0) + 36.0
                    phase += 2.0 * PI * freq / sampleRate
                    val snap = exp(-t * 60.0) * white * 0.55
                    tanh((sin(phase) * 0.95 + snap) * env)
                }
                SfxRecipe.ELECTRICAL_POWER_UP -> {
                    val freq = 110.0 + 1450.0 * p * p
                    phase += 2.0 * PI * freq / sampleRate
                    val buzz = if (sin(phase * 2.0) >= 0) 0.25 else -0.25
                    val env = sin(PI * p.coerceAtMost(0.92)) * (0.25 + 0.75 * p)
                    (sin(phase) * 0.5 + buzz + white * 0.18 * p) * env
                }
                SfxRecipe.DSLR_SHUTTER_CLICK -> {
                    val mirror = exp(-t * 95.0) * (white * 0.75 + sin(2.0 * PI * 1650.0 * t) * 0.35)
                    val curtain = if (t > 0.065) exp(-(t - 0.065) * 110.0) * (white * 0.75 + sin(2.0 * PI * 2150.0 * t) * 0.3) else 0.0
                    val motor = if (t > 0.13 && t < 0.28) sin(2.0 * PI * 420.0 * t) * 0.16 else 0.0
                    (mirror + curtain * 0.9 + motor) * 1.15
                }
                SfxRecipe.CARDBOARD_UNBOXING -> {
                    val env = sin(PI * p)
                    lp1 += 0.12 * (white - lp1)
                    lp2 += 0.04 * (lp1 - lp2)
                    val friction = (lp1 - lp2) * 2.2
                    friction * env * (0.7 + 0.3 * sin(2.0 * PI * 7.5 * t))
                }
                SfxRecipe.PLASTIC_PEEL -> {
                    val env = sin(PI * p)
                    val crackle = if (abs(white) > 0.78) white * 0.85 else white * 0.18
                    lp1 += 0.45 * (crackle - lp1)
                    (crackle - lp1 * 0.6) * env * 1.1
                }
                SfxRecipe.SMARTPHONE_VIBRATE -> {
                    val pulse = if ((t in 0.05..0.38) || (t in 0.52..0.88)) 1.0 else 0.0
                    val vib = sin(2.0 * PI * 165.0 * t) * 0.55 + sin(2.0 * PI * 330.0 * t) * 0.28 + sin(2.0 * PI * 82.0 * t) * 0.25
                    vib * pulse * 0.82
                }
                SfxRecipe.WATER_SPLASH_UNDERWATER -> {
                    val splash = exp(-t * 4.5) * white
                    val cutoff = (0.42 * exp(-p * 3.0) + 0.03).coerceIn(0.02, 0.5)
                    lp1 += cutoff * (splash - lp1)
                    val bubbles = sin(2.0 * PI * (280.0 + 340.0 * sin(2.0 * PI * 11.0 * t)) * t) * 0.28 * exp(-t * 2.2)
                    (lp1 * 1.45 + bubbles) * sin(PI * p.coerceAtMost(0.98))
                }
                SfxRecipe.ELECTRONIC_POWER_DOWN -> {
                    val freq = 960.0 * exp(-p * 3.2) + 42.0
                    phase += 2.0 * PI * freq / sampleRate
                    val env = (1.0 - p * 0.85) * exp(-p * 1.1)
                    (sin(phase) * 0.65 + sin(phase * 2.0) * 0.22) * env
                }
                SfxRecipe.DIGITAL_LASER_SCANNER -> {
                    val b1 = if (t < 0.22) sin(2.0 * PI * 2450.0 * t) * exp(-t * 6.0) else 0.0
                    val sweep = if (t in 0.26..0.85) {
                        val sp = (t - 0.26) / 0.59
                        sin(2.0 * PI * (1200.0 + 1400.0 * sp) * t) * 0.45 * sin(PI * sp)
                    } else 0.0
                    (b1 * 0.72 + sweep)
                }
                SfxRecipe.CASH_REGISTER_CHACHING -> {
                    val cha = if (t < 0.16) exp(-t * 24.0) * (white * 0.65 + sin(2.0 * PI * 900.0 * t) * 0.3) else 0.0
                    val ching = if (t >= 0.16) {
                        val ct = t - 0.16
                        val env = exp(-ct * 3.8)
                        (sin(2.0 * PI * 2093.0 * ct) * 0.5 + sin(2.0 * PI * 3136.0 * ct) * 0.35 + sin(2.0 * PI * 4186.0 * ct) * 0.22) * env
                    } else 0.0
                    (cha + ching) * 0.9
                }
                SfxRecipe.COIN_DROP_CLINK -> {
                    val c1 = exp(-t * 7.5) * (sin(2.0 * PI * 2637.0 * t) * 0.5 + sin(2.0 * PI * 5274.0 * t) * 0.35)
                    val c2 = if (t > 0.14) exp(-(t - 0.14) * 5.2) * (sin(2.0 * PI * 3136.0 * t) * 0.48 + sin(2.0 * PI * 6272.0 * t) * 0.3) else 0.0
                    (c1 + c2) * 0.85
                }
                SfxRecipe.SUCCESS_CHIME -> {
                    val n1 = if (t < 0.18) sin(2.0 * PI * 523.25 * t) * exp(-t * 6.0) else 0.0
                    val n2 = if (t in 0.16..0.38) sin(2.0 * PI * 659.25 * (t - 0.16)) * exp(-(t - 0.16) * 5.0) else 0.0
                    val n3 = if (t >= 0.32) (sin(2.0 * PI * 1046.5 * (t - 0.32)) * 0.6 + sin(2.0 * PI * 1567.98 * (t - 0.32)) * 0.3) * exp(-(t - 0.32) * 3.5) else 0.0
                    (n1 * 0.55 + n2 * 0.6 + n3 * 0.78)
                }
                SfxRecipe.WRONG_ANSWER_BUZZER -> {
                    val gate = if (t < 0.36 || t in 0.44..0.92) 1.0 else 0.0
                    val s1 = if (sin(2.0 * PI * 138.0 * t) >= 0) 0.45 else -0.45
                    val s2 = if (sin(2.0 * PI * 146.0 * t) >= 0) 0.35 else -0.35
                    (s1 + s2) * gate * exp(-p * 0.8) * 0.85
                }
                SfxRecipe.CLOCK_TICKING -> {
                    val tickStep = (t * 2.0).toInt()
                    val tickFrac = (t * 2.0) - tickStep
                    val freq = if (tickStep % 2 == 0) 2100.0 else 1650.0
                    val tick = exp(-tickFrac * 95.0) * (sin(2.0 * PI * freq * tickFrac) * 0.6 + white * 0.4)
                    val endBeep = if (t > 1.72) sin(2.0 * PI * 1760.0 * t) * exp(-(t - 1.72) * 8.0) * 0.65 else 0.0
                    (tick + endBeep) * 0.9
                }
                SfxRecipe.BOXING_BELL -> {
                    val strike1 = exp(-t * 2.6)
                    val strike2 = if (t > 0.38) exp(-(t - 0.38) * 2.4) else 0.0
                    val bell = sin(2.0 * PI * 880.0 * t) * 0.45 +
                        sin(2.0 * PI * 1348.0 * t) * 0.32 +
                        sin(2.0 * PI * 2180.0 * t) * 0.22 +
                        sin(2.0 * PI * 3290.0 * t) * 0.14
                    bell * (strike1 * 0.75 + strike2 * 0.85)
                }
                SfxRecipe.LEVEL_UP_RETRO -> {
                    val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.5)
                    val idx = (p * notes.size).toInt().coerceIn(0, notes.lastIndex)
                    val localP = (p * notes.size) - idx
                    val sq = if (sin(2.0 * PI * notes[idx] * t) >= 0.0) 0.55 else -0.55
                    sq * exp(-localP * 2.2) * 0.85
                }
                SfxRecipe.RECORD_SCRATCH -> {
                    val freq = 320.0 + 780.0 * sin(2.0 * PI * 3.5 * t) * (1.0 - p * 0.4)
                    phase += 2.0 * PI * abs(freq) / sampleRate
                    val env = sin(PI * p)
                    val saw = ((phase / (2.0 * PI)) % 1.0) * 2.0 - 1.0
                    (saw * 0.55 + white * 0.32) * env
                }
                SfxRecipe.VINE_BOOM -> {
                    val freq = 96.0 * exp(-t * 3.8) + 34.0
                    phase += 2.0 * PI * freq / sampleRate
                    val env = exp(-t * 2.15)
                    val thud = exp(-t * 28.0) * sin(2.0 * PI * 140.0 * t) * 0.45
                    tanh((sin(phase) * 1.45 + thud) * env)
                }
                SfxRecipe.CRICKET_CHIRPING -> {
                    val chirpGroup = (t % 0.65)
                    val pulseInGroup = if (chirpGroup < 0.28) {
                        val sub = (chirpGroup * 28.0) - (chirpGroup * 28.0).toInt()
                        if (sub < 0.55) 1.0 else 0.0
                    } else 0.0
                    (sin(2.0 * PI * 4350.0 * t) * 0.65 + sin(2.0 * PI * 4620.0 * t) * 0.35) * pulseInGroup * 0.55
                }
                SfxRecipe.SAD_TROMBONE -> {
                    val (f, localT) = when {
                        t < 0.48 -> 311.13 to t
                        t < 0.96 -> 293.66 to (t - 0.48)
                        t < 1.44 -> 277.18 to (t - 0.96)
                        else -> (261.63 - 34.0 * ((t - 1.44) / 0.86).coerceIn(0.0, 1.0)) to (t - 1.44)
                    }
                    val vib = if (t >= 1.44) 1.0 + 0.025 * sin(2.0 * PI * 6.0 * t) else 1.0
                    phase += 2.0 * PI * (f * vib) / sampleRate
                    val brass = sin(phase) * 0.55 + sin(phase * 2.0) * 0.3 + sin(phase * 3.0) * 0.18
                    val env = (1.0 - exp(-localT * 30.0)) * exp(-localT * (if (t >= 1.44) 1.2 else 2.4))
                    brass * env * 0.85
                }
                SfxRecipe.CARTOON_BOING -> {
                    val wobble = 210.0 + 185.0 * sin(2.0 * PI * 11.5 * t) * exp(-t * 2.2) + 140.0 * p
                    phase += 2.0 * PI * wobble / sampleRate
                    val env = exp(-t * 2.6)
                    (sin(phase) * 0.72 + sin(phase * 2.0) * 0.25) * env
                }
                SfxRecipe.SWOOSH_POP_COMBO -> {
                    val swoosh = if (p < 0.68) {
                        val sp = p / 0.68
                        val env = sin(PI * sp)
                        lp1 += (0.08 + 0.32 * env) * (white - lp1)
                        lp1 * 1.4 * env
                    } else 0.0
                    val pop = if (t >= durSec * 0.62) {
                        val pt = t - durSec * 0.62
                        val env = exp(-pt * 22.0)
                        sin(2.0 * PI * (340.0 + 780.0 * (1.0 - exp(-pt * 35.0))) * pt) * env * 0.88
                    } else 0.0
                    swoosh + pop
                }
                SfxRecipe.TV_STATIC_GLITCH_BUZZ -> {
                    val hum = sin(2.0 * PI * 120.0 * t) * 0.22 + (if (sin(2.0 * PI * 60.0 * t) >= 0) 0.14 else -0.14)
                    val burst = if (((t * 14.0).toInt() % 4) == 0) 1.0 else 0.55
                    bp = (white - lp1) * 0.65
                    lp1 += 0.22 * (white - lp1)
                    (bp + hum) * burst * sin(PI * p)
                }
                SfxRecipe.RAIN_LOOP -> {
                    lp1 += 0.14 * (white - lp1)
                    lp2 += 0.03 * (white - lp2)
                    val dropBurst = if (abs(white) > 0.88) (white * 0.55) else 0.0
                    val steady = (lp1 - lp2) * 0.85 + dropBurst
                    steady * sin(PI * p).coerceAtLeast(0.45)
                }
                SfxRecipe.THUNDER_CLAP -> {
                    val crack = exp(-t * 14.0) * white * 0.9
                    lp1 += 0.018 * (white - lp1)
                    val rumble = lp1 * 2.4 * exp(-t * 1.15) * (0.7 + 0.3 * sin(2.0 * PI * 3.5 * t))
                    tanh(crack + rumble)
                }
                SfxRecipe.OCEAN_WAVES -> {
                    val swell = 0.5 - 0.5 * kotlin.math.cos(2.0 * PI * p)
                    val cut = 0.02 + 0.20 * swell * swell
                    lp1 += cut * (white - lp1)
                    lp1 * 1.65 * (0.35 + 0.65 * swell)
                }
                SfxRecipe.FOREST_BIRDS -> {
                    val slot = (t * 2.5).toInt()
                    val lt = (t * 2.5) - slot
                    val fBase = 2400.0 + (slot * 430 % 900)
                    val chirp = sin(2.0 * PI * (fBase + 750.0 * sin(2.0 * PI * 14.0 * lt)) * lt) * exp(-lt * 6.5)
                    val rustle = (white - lp1) * 0.04
                    lp1 += 0.2 * (white - lp1)
                    chirp * 0.55 + rustle
                }
                SfxRecipe.CAMPFIRE_CRACKLE -> {
                    lp1 += 0.05 * (white - lp1)
                    val hiss = (white - lp1) * 0.14
                    val pop = if (abs(white) > 0.94) white * 0.95 else 0.0
                    lp2 += 0.35 * (pop - lp2)
                    (lp1 * 0.6 + hiss + lp2 * 1.2) * sin(PI * p).coerceAtLeast(0.5)
                }
                SfxRecipe.NIGHT_WIND -> {
                    val mod = 0.5 + 0.5 * sin(2.0 * PI * 0.45 * t)
                    lp1 += (0.015 + 0.075 * mod) * (white - lp1)
                    val whistle = sin(2.0 * PI * (310.0 + 180.0 * mod) * t) * 0.14 * mod
                    (lp1 * 1.8 + whistle) * sin(PI * p)
                }
                SfxRecipe.WATERFALL_RUSH -> {
                    lp1 += 0.24 * (white - lp1)
                    lp2 += 0.04 * (white - lp2)
                    val roar = lp2 * 1.1 + (lp1 - lp2) * 0.75
                    roar * sin(PI * p).coerceAtLeast(0.6) * 0.85
                }
                SfxRecipe.FOOTSTEPS_GRAVEL -> {
                    val stepFrac = (t * 2.1) - (t * 2.1).toInt()
                    val env = exp(-stepFrac * 18.0)
                    lp1 += 0.32 * (white - lp1)
                    val crunch = (white - lp1 * 0.5) * env * 0.95
                    crunch
                }
                SfxRecipe.FOOTSTEPS_WOOD -> {
                    val stepIdx = (t * 2.1).toInt()
                    val stepFrac = (t * 2.1) - stepIdx
                    val f = if (stepIdx % 2 == 0) 145.0 else 162.0
                    val thump = sin(2.0 * PI * f * stepFrac) * exp(-stepFrac * 24.0) * 0.65
                    val tap = white * exp(-stepFrac * 80.0) * 0.45
                    thump + tap
                }
                SfxRecipe.HEARTBEAT_PULSE -> {
                    val cycle = t % 0.85
                    val lub = exp(-cycle * 22.0) * sin(2.0 * PI * 54.0 * cycle) * 0.85
                    val dub = if (cycle > 0.22) exp(-(cycle - 0.22) * 26.0) * sin(2.0 * PI * 46.0 * (cycle - 0.22)) * 0.68 else 0.0
                    lub + dub
                }
                SfxRecipe.PUNCH_IMPACT -> {
                    val env = exp(-t * 9.5)
                    val f = 140.0 * exp(-t * 16.0) + 42.0
                    phase += 2.0 * PI * f / sampleRate
                    val smack = exp(-t * 65.0) * white * 0.75
                    tanh((sin(phase) * 1.1 + smack) * env * 1.4)
                }
                SfxRecipe.SWORD_SLASH -> {
                    val swish = sin(PI * p) * white * 0.45
                    val ringEnv = exp(-t * 4.5)
                    val blade = (sin(2.0 * PI * (1850.0 + 400.0 * exp(-t * 8.0)) * t) * 0.42 +
                        sin(2.0 * PI * 3240.0 * t) * 0.26) * ringEnv
                    swish + blade
                }
                SfxRecipe.GUNSHOT_CRISP -> {
                    val crack = exp(-t * 95.0) * white * 1.1
                    val boom = exp(-t * 8.5) * (lp1 + 0.08 * (white - lp1)).also { lp1 = it } * 1.5
                    tanh((crack + boom) * 1.2)
                }
                SfxRecipe.DOOR_SLAM -> {
                    val impact = exp(-t * 12.0) * (sin(2.0 * PI * 85.0 * t) * 0.75 + white * 0.6)
                    val rattle = if (t in 0.08..0.45) exp(-(t - 0.08) * 10.0) * sin(2.0 * PI * 210.0 * t) * 0.3 else 0.0
                    tanh((impact + rattle) * 1.2)
                }
                SfxRecipe.GLASS_BREAK -> {
                    val burst = exp(-t * 4.0)
                    val shardPhase = (t * 28.0).toInt()
                    val f1 = 3100.0 + (shardPhase * 617 % 2400)
                    val f2 = 4600.0 + (shardPhase * 911 % 2900)
                    val shards = (sin(2.0 * PI * f1 * t) * 0.45 + sin(2.0 * PI * f2 * t) * 0.35 + white * 0.55)
                    shards * burst * (0.4 + 0.6 * abs(sin(2.0 * PI * 19.0 * t)))
                }
                SfxRecipe.ZIP_FLYBY -> {
                    val doppler = 1.0 - p * 0.62
                    val freq = 380.0 * doppler
                    val env = exp(-((p - 0.45) * (p - 0.45)) / 0.04)
                    val engine = (sin(2.0 * PI * freq * t) * 0.45 + sin(2.0 * PI * freq * 2.0 * t) * 0.28 + white * 0.4)
                    engine * env * 1.1
                }
                SfxRecipe.POLICE_SIREN -> {
                    val sweep = 0.5 - 0.5 * kotlin.math.cos(2.0 * PI * 1.25 * t)
                    val freq = 640.0 + 480.0 * sweep
                    phase += 2.0 * PI * freq / sampleRate
                    (sin(phase) * 0.6 + sin(phase * 3.0) * 0.16) * 0.78 * sin(PI * p).coerceAtLeast(0.4)
                }
                SfxRecipe.CAR_HORN_HONK -> {
                    val gate = if (t < 0.35 || t in 0.48..1.08) 1.0 else 0.0
                    val horn = sin(2.0 * PI * 392.0 * t) * 0.45 + sin(2.0 * PI * 493.88 * t) * 0.42 +
                        sin(2.0 * PI * 784.0 * t) * 0.18
                    tanh(horn * 1.4) * gate * 0.78
                }
                SfxRecipe.HELICOPTER_ROTOR -> {
                    val blade = 0.25 + 0.75 * (0.5 + 0.5 * sin(2.0 * PI * 13.5 * t)).let { it * it }
                    lp1 += 0.06 * (white - lp1)
                    val turbine = sin(2.0 * PI * 145.0 * t) * 0.15
                    (lp1 * 1.7 * blade + turbine) * sin(PI * p).coerceAtLeast(0.5)
                }
                SfxRecipe.EXPLOSION_BOOM -> {
                    val blast = exp(-t * 32.0) * white * 0.95
                    lp1 += 0.025 * (white - lp1)
                    val roar = lp1 * 2.6 * exp(-t * 1.4) + sin(2.0 * PI * (48.0 * exp(-t * 1.8) + 28.0) * t) * exp(-t * 1.6) * 0.6
                    tanh(blast + roar)
                }
                SfxRecipe.CROWD_APPLAUSE -> {
                    val clapMod = 0.55 + 0.45 * abs(sin(2.0 * PI * 7.8 * t) * kotlin.math.cos(2.0 * PI * 11.3 * t))
                    lp1 += 0.34 * (white - lp1)
                    val hands = (lp1 * 0.7 + (white - lp1) * 0.45) * clapMod
                    hands * sin(PI * p).coerceAtLeast(0.35)
                }
                SfxRecipe.CROWD_CHEERING -> {
                    val roar = (lp1 + 0.16 * (white - lp1)).also { lp1 = it } * 1.3
                    val formant1 = sin(2.0 * PI * (420.0 + 40.0 * sin(2.0 * PI * 3.0 * t)) * t) * 0.16
                    val formant2 = sin(2.0 * PI * (780.0 + 60.0 * sin(2.0 * PI * 4.5 * t)) * t) * 0.12
                    (roar + formant1 + formant2) * sin(PI * p) * 0.9
                }
                SfxRecipe.COMEDY_LAUGH_TRACK -> {
                    val burstIdx = (t * 4.8).toInt()
                    val burstFrac = (t * 4.8) - burstIdx
                    val f = 320.0 + (burstIdx * 37 % 140)
                    val ha = (sin(2.0 * PI * f * t) * 0.4 + sin(2.0 * PI * (f * 2.1) * t) * 0.25 + white * 0.2) *
                        exp(-burstFrac * 5.5) * exp(-p * 0.8)
                    ha
                }
                SfxRecipe.DRAMATIC_GASP -> {
                    val inhaleEnv = if (p < 0.65) (p / 0.65) else exp(-(p - 0.65) * 10.0)
                    lp1 += 0.28 * (white - lp1)
                    val breath = (white - lp1 * 0.6) * 0.85 + sin(2.0 * PI * 680.0 * t) * 0.15
                    breath * inhaleEnv
                }
                SfxRecipe.CROWD_BOOING -> {
                    val f1 = sin(2.0 * PI * (155.0 - 25.0 * p) * t) * 0.35
                    val f2 = sin(2.0 * PI * (182.0 - 20.0 * p) * t) * 0.30
                    val air = (lp1 + 0.12 * (white - lp1)).also { lp1 = it } * 0.45
                    (f1 + f2 + air) * sin(PI * p)
                }
                SfxRecipe.HEAVY_SIGH -> {
                    val env = sin(PI * p) * exp(-p * 0.9)
                    lp1 += 0.18 * (white - lp1)
                    val pitchDrop = sin(2.0 * PI * (240.0 * (1.0 - 0.4 * p)) * t) * 0.22
                    ((white - lp1 * 0.7) * 0.65 + pitchDrop) * env
                }
                SfxRecipe.FINGER_SNAP -> {
                    val s1 = exp(-t * 160.0) * (sin(2.0 * PI * 2400.0 * t) * 0.65 + white * 0.55)
                    val s2 = if (t > 0.24) exp(-(t - 0.24) * 160.0) * (sin(2.0 * PI * 2550.0 * t) * 0.65 + white * 0.55) else 0.0
                    (s1 + s2) * 1.15
                }
                SfxRecipe.WOLF_WHISTLE -> {
                    val freq = when {
                        p < 0.32 -> 950.0 + 750.0 * (p / 0.32)
                        p < 0.42 -> 1200.0
                        else -> 1150.0 + 820.0 * sin(PI * ((p - 0.42) / 0.58)) - 420.0 * ((p - 0.42) / 0.58)
                    }
                    phase += 2.0 * PI * freq / sampleRate
                    val gate = if (p in 0.32..0.42) 0.1 else 1.0
                    (sin(phase) * 0.72 + white * 0.04) * gate * sin(PI * p).coerceAtLeast(0.3)
                }
                SfxRecipe.THROAT_CLEAR -> {
                    val g1 = if (t < 0.25) exp(-t * 8.0) else if (t in 0.34..0.75) exp(-(t - 0.34) * 5.0) else 0.0
                    val rasp = (sin(2.0 * PI * 145.0 * t) * 0.45 + white * 0.55)
                    rasp * g1 * 0.85
                }
                SfxRecipe.SHHH_WHISPER -> {
                    lp1 += 0.45 * (white - lp1)
                    val high = (white - lp1) * 1.15 + sin(2.0 * PI * 3400.0 * t) * 0.06
                    high * sin(PI * p) * exp(-p * 0.6)
                }
                SfxRecipe.TABLA_DHOL_ROLL -> {
                    val rate = 6.0 + 10.0 * p
                    val stepFrac = (t * rate) - (t * rate).toInt()
                    val stepIdx = (t * rate).toInt()
                    val isBaya = stepIdx % 3 == 0
                    val f = if (isBaya) 92.0 + 45.0 * exp(-stepFrac * 14.0) else 340.0 + 120.0 * exp(-stepFrac * 24.0)
                    val hit = sin(2.0 * PI * f * stepFrac / rate) * exp(-stepFrac * (if (isBaya) 8.0 else 16.0))
                    (hit + white * exp(-stepFrac * 35.0) * 0.25) * 0.85
                }
                SfxRecipe.BANSURI_FLUTE_RIFF -> {
                    val notes = doubleArrayOf(587.33, 659.25, 783.99, 880.0, 783.99, 1046.5)
                    val idx = (p * notes.size).toInt().coerceIn(0, notes.lastIndex)
                    val vib = 1.0 + 0.015 * sin(2.0 * PI * 5.8 * t)
                    phase += 2.0 * PI * (notes[idx] * vib) / sampleRate
                    val breath = (white - lp1.also { lp1 += 0.3 * (white - lp1) }) * 0.07
                    val flute = sin(phase) * 0.68 + sin(phase * 2.0) * 0.14 + breath
                    flute * sin(PI * p).coerceAtLeast(0.35)
                }
                SfxRecipe.DESI_SHEHNAI -> {
                    val notes = doubleArrayOf(523.25, 659.25, 783.99, 659.25, 783.99, 1046.5)
                    val idx = (p * notes.size).toInt().coerceIn(0, notes.lastIndex)
                    val glide = notes[idx] * (1.0 + 0.02 * sin(2.0 * PI * 6.5 * t))
                    phase += 2.0 * PI * glide / sampleRate
                    val reed = tanh((sin(phase) * 0.7 + sin(phase * 2.0) * 0.55 + sin(phase * 3.0) * 0.35) * 1.4)
                    reed * 0.65 * sin(PI * p).coerceAtLeast(0.3)
                }
                SfxRecipe.COMEDY_RIMSHOT -> {
                    val ba = if (t < 0.22) (sin(2.0 * PI * 210.0 * t) * 0.4 + white * 0.6) * exp(-t * 28.0) else 0.0
                    val dum = if (t in 0.22..0.46) (sin(2.0 * PI * 190.0 * (t - 0.22)) * 0.45 + white * 0.65) * exp(-(t - 0.22) * 26.0) else 0.0
                    val tss = if (t >= 0.46) (white - lp1.also { lp1 += 0.3 * (white - lp1) }) * exp(-(t - 0.46) * 3.8) * 0.8 else 0.0
                    (ba + dum + tss) * 0.95
                }
                SfxRecipe.INDIAN_SOAP_DRAMATIC -> {
                    val hitIdx = when {
                        t < 0.45 -> 0
                        t < 0.90 -> 1
                        else -> 2
                    }
                    val lt = when (hitIdx) {
                        0 -> t; 1 -> t - 0.45; else -> t - 0.90
                    }
                    val f = when (hitIdx) { 0 -> 110.0; 1 -> 103.8; else -> 92.5 }
                    val env = exp(-lt * (if (hitIdx == 2) 1.9 else 4.5))
                    val crash = (white * 0.55 + sin(2.0 * PI * f * lt) * 0.8 + sin(2.0 * PI * f * 1.5 * lt) * 0.45)
                    tanh(crash * 1.5) * env
                }
                SfxRecipe.MEME_WAIT_WHAT_SWEEP -> {
                    val sweep = if (p < 0.5) 260.0 + 980.0 * (p * 2.0) else 1240.0 - 700.0 * ((p - 0.5) * 2.0)
                    phase += 2.0 * PI * sweep / sampleRate
                    (sin(phase) * 0.6 + sin(phase * 1.5) * 0.25) * sin(PI * p)
                }
                SfxRecipe.MLG_AIRHORN -> {
                    val gate = if (t < 0.14 || t in 0.19..0.33 || t >= 0.38) 1.0 else 0.0
                    val s1 = ((t * 466.16) % 1.0) * 2.0 - 1.0
                    val s2 = ((t * 587.33) % 1.0) * 2.0 - 1.0
                    val s3 = ((t * 739.99) % 1.0) * 2.0 - 1.0
                    tanh((s1 + s2 + s3) * 0.65) * gate * exp(-p * 0.6) * 0.78
                }
                SfxRecipe.CENSOR_BLEEP_1KHZ -> {
                    sin(2.0 * PI * 1000.0 * t) * 0.72
                }
                SfxRecipe.BRUH_LOW_SYNTH -> {
                    val f = 148.0 * (1.0 - 0.48 * p)
                    phase += 2.0 * PI * f / sampleRate
                    val saw = ((phase / (2.0 * PI)) % 1.0) * 2.0 - 1.0
                    val env = (1.0 - exp(-t * 30.0)) * exp(-t * 2.2)
                    tanh((sin(phase) * 0.7 + saw * 0.4) * 1.3) * env
                }
                SfxRecipe.ANIME_SPARKLE_CHIME -> {
                    val sparkleFreqs = doubleArrayOf(1046.5, 1318.5, 1567.98, 2093.0, 2637.0, 3135.96)
                    val idx = (p * sparkleFreqs.size).toInt().coerceIn(0, sparkleFreqs.lastIndex)
                    val lt = (p * sparkleFreqs.size) - idx
                    val chime = sin(2.0 * PI * sparkleFreqs[idx] * t) * 0.55 + sin(2.0 * PI * sparkleFreqs[idx] * 2.0 * t) * 0.25
                    chime * exp(-lt * 2.0) * (1.0 - p * 0.4)
                }
                SfxRecipe.GAME_VICTORY_FANFARE -> {
                    val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
                    val idx = when {
                        p < 0.18 -> 0; p < 0.36 -> 1; p < 0.54 -> 2; else -> 3
                    }
                    val f = notes[idx]
                    val lt = when (idx) { 0 -> t; 1 -> t - durSec * 0.18; 2 -> t - durSec * 0.36; else -> t - durSec * 0.54 }
                    val brass = tanh((sin(2.0 * PI * f * t) + sin(2.0 * PI * f * 2.0 * t) * 0.6 + sin(2.0 * PI * f * 3.0 * t) * 0.3) * 1.4)
                    brass * exp(-lt * (if (idx == 3) 1.5 else 5.5)) * 0.72
                }
                SfxRecipe.GAME_COIN_COLLECT -> {
                    val f = if (t < 0.09) 987.77 else 1318.51
                    val lt = if (t < 0.09) t else (t - 0.09)
                    (sin(2.0 * PI * f * t) * 0.65 + sin(2.0 * PI * f * 2.0 * t) * 0.25) * exp(-lt * 6.5)
                }
                SfxRecipe.GAME_HEADSHOT_DING -> {
                    val tick = exp(-t * 90.0) * (white * 0.55 + sin(2.0 * PI * 2200.0 * t) * 0.4)
                    val ding = exp(-t * 10.0) * (sin(2.0 * PI * 2850.0 * t) * 0.65 + sin(2.0 * PI * 4275.0 * t) * 0.3)
                    (tick + ding) * 0.9
                }
                SfxRecipe.GAME_SHIELD_BREAK -> {
                    val f = 1400.0 * exp(-p * 2.5) + 180.0
                    phase += 2.0 * PI * f / sampleRate
                    val shatter = (white * 0.65 + sin(2.0 * PI * 3800.0 * t) * 0.25) * exp(-t * 4.5)
                    (sin(phase) * exp(-t * 3.5) * 0.6 + shatter) * 0.85
                }
                SfxRecipe.GAME_LASER_PEW -> {
                    val f = 1850.0 * exp(-p * 3.8) + 120.0
                    phase += 2.0 * PI * f / sampleRate
                    (sin(phase) * 0.75 + sin(phase * 2.0) * 0.22) * exp(-p * 2.2)
                }
                SfxRecipe.GAME_8BIT_JUMP -> {
                    val f = 220.0 + 680.0 * p
                    phase += 2.0 * PI * f / sampleRate
                    val sq = if (sin(phase) >= 0.0) 0.58 else -0.58
                    sq * sin(PI * p.coerceAtMost(0.95))
                }
                SfxRecipe.GAME_COUNTDOWN_321 -> {
                    val step = (t / 0.7).toInt().coerceIn(0, 3)
                    val lt = t - step * 0.7
                    val f = if (step < 3) 440.0 else 880.0
                    val durGate = if (step < 3) 0.26 else 0.55
                    if (lt < durGate) (sin(2.0 * PI * f * t) * 0.65 + sin(2.0 * PI * f * 2.0 * t) * 0.22) * exp(-lt * 3.5) else 0.0
                }
                SfxRecipe.GAME_POWER_SHIELD_UP -> {
                    val f = 180.0 + 720.0 * p + 60.0 * sin(2.0 * PI * 14.0 * t)
                    phase += 2.0 * PI * f / sampleRate
                    (sin(phase) * 0.55 + sin(phase * 1.5) * 0.32) * sin(PI * p)
                }
                SfxRecipe.UI_SUBSCRIBE_BELL -> {
                    val env = exp(-t * 3.0)
                    val strike = exp(-t * 50.0) * white * 0.22
                    val bell = sin(2.0 * PI * 1567.98 * t) * 0.52 + sin(2.0 * PI * 3135.96 * t) * 0.30 + sin(2.0 * PI * 4703.9 * t) * 0.16
                    bell * env + strike
                }
                SfxRecipe.UI_CAMERA_AF_BEEP -> {
                    val g = if (t < 0.09 || t in 0.16..0.28) 1.0 else 0.0
                    sin(2.0 * PI * 2750.0 * t) * g * 0.65
                }
                SfxRecipe.UI_KEY_SINGLE_TAP -> {
                    val click = exp(-t * 140.0) * (white * 0.6 + sin(2.0 * PI * 1950.0 * t) * 0.45)
                    val thock = exp(-t * 45.0) * sin(2.0 * PI * 290.0 * t) * 0.45
                    (click + thock) * 1.1
                }
                SfxRecipe.UI_POP_BUBBLE_TRIO -> {
                    val hits = doubleArrayOf(0.0, 0.24, 0.48)
                    val pitches = doubleArrayOf(340.0, 440.0, 580.0)
                    var sum = 0.0
                    for (k in 0..2) {
                        if (t >= hits[k]) {
                            val lt = t - hits[k]
                            val freq = pitches[k] + 620.0 * (1.0 - exp(-lt * 34.0))
                            sum += sin(2.0 * PI * freq * lt) * exp(-lt * 20.0) * 0.72
                        }
                    }
                    sum
                }
                SfxRecipe.UI_TYPEWRITER_RETURN -> {
                    val clack = if (t < 0.45) {
                        val lt = (t * 11.0) - (t * 11.0).toInt()
                        (white * 0.5 + sin(2.0 * PI * 1650.0 * lt) * 0.4) * exp(-lt * 35.0)
                    } else 0.0
                    val ding = if (t >= 0.48) {
                        val lt = t - 0.48
                        (sin(2.0 * PI * 2217.46 * lt) * 0.55 + sin(2.0 * PI * 4434.92 * lt) * 0.25) * exp(-lt * 3.8)
                    } else 0.0
                    clack + ding
                }
                SfxRecipe.UI_PAGE_FLIP -> {
                    val env = sin(PI * p) * exp(-p * 0.7)
                    lp1 += 0.36 * (white - lp1)
                    val flutter = 0.65 + 0.35 * sin(2.0 * PI * 22.0 * t)
                    (white - lp1 * 0.65) * env * flutter * 0.95
                }
                SfxRecipe.UI_PEN_SIGN -> {
                    val stroke = sin(PI * p) * (0.4 + 0.6 * abs(sin(2.0 * PI * 8.5 * t)))
                    lp1 += 0.28 * (white - lp1)
                    val squeak = sin(2.0 * PI * (1850.0 + 400.0 * sin(2.0 * PI * 9.0 * t)) * t) * 0.14
                    ((white - lp1) * 0.55 + squeak) * stroke
                }
                SfxRecipe.UI_GLITCH_STATIC_BURST -> {
                    val slice = ((t * 28.0).toInt() % 5)
                    val gate = if (slice == 1 || slice == 3) 0.18 else 1.0
                    val f = if (slice % 2 == 0) 320.0 else 1180.0
                    val sq = if (sin(2.0 * PI * f * t) >= 0.0) 0.45 else -0.45
                    (sq + white * 0.58) * gate * sin(PI * p)
                }
                SfxRecipe.UI_VINYL_NEEDLE_DROP -> {
                    val dropThud = exp(-t * 18.0) * sin(2.0 * PI * 95.0 * t) * 0.55
                    val scrape = if (t < 0.22) white * exp(-t * 14.0) * 0.45 else 0.0
                    val crackle = if (abs(white) > 0.87) white * 0.65 else white * 0.05
                    (dropThud + scrape + crackle) * (1.0 - p * 0.35)
                }
                SfxRecipe.UI_TEXT_WHOOSH_SNAP -> {
                    val whoosh = sin(PI * p) * (lp1 + 0.22 * (white - lp1)).also { lp1 = it } * 1.4
                    val snap = if (t >= durSec * 0.52) exp(-(t - durSec * 0.52) * 55.0) * sin(2.0 * PI * 1450.0 * (t - durSec * 0.52)) * 0.65 else 0.0
                    whoosh + snap
                }
                SfxRecipe.HORROR_BRAAM_DRONE -> {
                    val vib = 1.0 + 0.012 * sin(2.0 * PI * 2.2 * t)
                    val sub = sin(2.0 * PI * 42.0 * t) * 0.5 + sin(2.0 * PI * 44.5 * vib * t) * 0.45
                    val dissonant = sin(2.0 * PI * 116.54 * t) * 0.2 + sin(2.0 * PI * 123.47 * t) * 0.18
                    lp1 += 0.04 * (white - lp1)
                    tanh((sub + dissonant + lp1 * 0.8) * 1.2) * sin(PI * p).coerceAtLeast(0.25)
                }
                SfxRecipe.HORROR_JUMPSCARE_STING -> {
                    val env = exp(-t * 2.2)
                    val f1 = sin(2.0 * PI * (1244.5 + 180.0 * sin(2.0 * PI * 18.0 * t)) * t)
                    val f2 = sin(2.0 * PI * 1318.5 * t)
                    val hit = exp(-t * 24.0) * white * 0.75
                    tanh((f1 * 0.5 + f2 * 0.45 + hit) * 1.6) * env
                }
                SfxRecipe.SCIFI_TELEPORT_WARP -> {
                    val f = 140.0 + 1600.0 * sin(PI * p) + 120.0 * sin(2.0 * PI * 24.0 * t)
                    phase += 2.0 * PI * f / sampleRate
                    (sin(phase) * 0.55 + sin(phase * 1.5) * 0.3) * sin(PI * p)
                }
                SfxRecipe.SCIFI_RADAR_PING -> {
                    val lt = t % 0.78
                    val ping = sin(2.0 * PI * 1320.0 * lt) * exp(-lt * 4.8) * 0.72
                    val harmonic = sin(2.0 * PI * 2640.0 * lt) * exp(-lt * 9.0) * 0.22
                    ping + harmonic
                }
                SfxRecipe.CINEMA_MONSTER_ROAR -> {
                    val f = 68.0 - 22.0 * p + 12.0 * sin(2.0 * PI * 26.0 * t)
                    phase += 2.0 * PI * f / sampleRate
                    lp1 += 0.08 * (white - lp1)
                    tanh((sin(phase) * 0.9 + sin(phase * 2.0) * 0.5 + lp1 * 1.4) * 1.7) * sin(PI * p)
                }
                SfxRecipe.ACTION_SWORD_CLASH -> {
                    val clank = exp(-t * 65.0) * white * 0.75
                    val ring = (sin(2.0 * PI * 1680.0 * t) * 0.45 + sin(2.0 * PI * 2540.0 * t) * 0.35 + sin(2.0 * PI * 3790.0 * t) * 0.25) * exp(-t * 3.2)
                    (clank + ring) * 0.88
                }
                SfxRecipe.ACTION_BOW_ARROW -> {
                    val twang = exp(-t * 9.0) * sin(2.0 * PI * (185.0 + 40.0 * exp(-t * 15.0)) * t) * 0.65
                    val zip = if (t > 0.14) {
                        val zp = ((t - 0.14) / (durSec - 0.14)).coerceIn(0.0, 1.0)
                        lp1 += 0.25 * (white - lp1)
                        (white - lp1 * 0.4) * sin(PI * zp) * 0.75
                    } else 0.0
                    twang + zip
                }
                SfxRecipe.CINEMA_FIREBALL_WHOOSH -> {
                    val burst = exp(-t * 4.2) * sin(2.0 * PI * 68.0 * t) * 0.55
                    lp1 += (0.04 + 0.16 * sin(PI * p)) * (white - lp1)
                    val flame = lp1 * 1.8 * sin(PI * p) * (0.75 + 0.25 * sin(2.0 * PI * 16.0 * t))
                    tanh(burst + flame)
                }
                SfxRecipe.FOLEY_ICE_SHATTER -> {
                    val crack = exp(-t * 28.0) * (white * 0.7 + sin(2.0 * PI * 4200.0 * t) * 0.35)
                    val k = (t * 32.0).toInt()
                    val chimeFreq = 2900.0 + (k * 773 % 3400)
                    val crystals = sin(2.0 * PI * chimeFreq * t) * exp(-t * 3.5) * 0.48
                    crack + crystals
                }
                SfxRecipe.SCIFI_ELECTRIC_ARC -> {
                    val zapGate = if (((t * 22.0).toInt() % 3) != 1) 1.0 else 0.25
                    val buzz = if (sin(2.0 * PI * 120.0 * t) >= 0.0) 0.4 else -0.4
                    val arc = (white * 0.55 + buzz + sin(2.0 * PI * 2400.0 * t) * 0.2) * zapGate
                    arc * sin(PI * p).coerceAtLeast(0.35)
                }
                SfxRecipe.CINEMA_BASS_THUMP -> {
                    val f = 115.0 * exp(-t * 6.5) + 32.0
                    phase += 2.0 * PI * f / sampleRate
                    val transient = exp(-t * 50.0) * white * 0.4
                    tanh((sin(phase) * 1.25 + transient) * exp(-t * 2.8))
                }
                SfxRecipe.CINEMA_ORCHESTRA_HIT -> {
                    val env = exp(-t * 2.6)
                    val freqs = doubleArrayOf(130.81, 196.0, 261.63, 311.13, 392.0, 523.25)
                    var sum = 0.0
                    for (f in freqs) {
                        val saw = ((t * f) % 1.0) * 2.0 - 1.0
                        sum += (sin(2.0 * PI * f * t) * 0.5 + saw * 0.35)
                    }
                    tanh((sum / freqs.size * 2.4 + exp(-t * 35.0) * white * 0.4) * env)
                }
                SfxRecipe.DESI_SITAR_STING -> {
                    val f = 261.63 * (1.0 + 0.18 * sin(PI * p))
                    phase += 2.0 * PI * f / sampleRate
                    val jawari = sin(phase) * 0.42 + sin(phase * 2.0) * 0.32 + sin(phase * 3.02) * 0.24 + sin(phase * 4.05) * 0.14
                    jawari * exp(-t * 1.8)
                }
                SfxRecipe.DESI_DHOLAK_FILL -> {
                    val step = (t * 7.5).toInt()
                    val lt = (t * 7.5) - step
                    val bass = step % 3 == 0
                    val f = if (bass) 105.0 + 48.0 * exp(-lt * 14.0) else 390.0 + 130.0 * exp(-lt * 22.0)
                    (sin(2.0 * PI * f * lt / 7.5) * 0.8 + white * exp(-lt * 32.0) * 0.22) * exp(-lt * (if (bass) 7.5 else 15.0))
                }
                SfxRecipe.DESI_HARMONIUM_CHORD -> {
                    val swell = sin(PI * p).coerceAtLeast(0.25)
                    val notes = doubleArrayOf(261.63, 329.63, 392.0, 523.25)
                    var sum = 0.0
                    for (f in notes) {
                        sum += sin(2.0 * PI * f * t) * 0.4 + sin(2.0 * PI * f * 2.0 * t) * 0.2 + sin(2.0 * PI * f * 3.0 * t) * 0.1
                    }
                    tanh(sum / notes.size * 1.6) * swell
                }
                SfxRecipe.DESI_TEMPLE_GHANTI -> {
                    val env = exp(-t * 1.35)
                    val bell = sin(2.0 * PI * 740.0 * t) * 0.48 +
                        sin(2.0 * PI * 1488.0 * t) * 0.32 +
                        sin(2.0 * PI * 2240.0 * t) * 0.20 +
                        sin(2.0 * PI * 3190.0 * t) * 0.12
                    val clang = exp(-t * 45.0) * white * 0.25
                    bell * env + clang
                }
                SfxRecipe.MEME_KID_GIGGLE -> {
                    val idx = (t * 6.5).toInt()
                    val lt = (t * 6.5) - idx
                    val f = 540.0 + (idx % 3) * 95.0 - lt * 80.0
                    sin(2.0 * PI * f * t) * exp(-lt * 7.0) * (1.0 - p * 0.35) * 0.75
                }
                SfxRecipe.MEME_CLOWN_HONK -> {
                    val g = if (t < 0.28 || t in 0.36..0.82) 1.0 else 0.0
                    val saw = ((t * 349.23) % 1.0) * 2.0 - 1.0
                    val horn = sin(2.0 * PI * 349.23 * t) * 0.45 + saw * 0.45 + sin(2.0 * PI * 698.46 * t) * 0.25
                    tanh(horn * 1.5) * g * 0.72
                }
                SfxRecipe.MEME_DUCK_QUACK -> {
                    val g = if (t < 0.22 || t in 0.30..0.68) 1.0 else 0.0
                    val f = 310.0 + 75.0 * sin(2.0 * PI * 18.0 * t)
                    val quack = sin(2.0 * PI * f * t) * 0.4 + sin(2.0 * PI * f * 2.0 * t) * 0.35 + sin(2.0 * PI * f * 3.0 * t) * 0.25
                    tanh(quack * 1.7) * g * exp(-((t % 0.30) * 4.5))
                }
                SfxRecipe.MEME_SLIDE_WHISTLE -> {
                    val f = if (p < 0.5) 480.0 + 1320.0 * (p * 2.0) else 1800.0 - 1340.0 * ((p - 0.5) * 2.0)
                    phase += 2.0 * PI * f / sampleRate
                    (sin(phase) * 0.75 + white * 0.05) * sin(PI * p).coerceAtLeast(0.25)
                }
                SfxRecipe.MEME_RECORD_REWIND -> {
                    val f = 220.0 + 1450.0 * p * p
                    phase += 2.0 * PI * f / sampleRate
                    val saw = ((phase / (2.0 * PI)) % 1.0) * 2.0 - 1.0
                    (saw * 0.55 + white * 0.25) * sin(PI * p)
                }
                SfxRecipe.ALERT_JACKPOT_COINS -> {
                    val k = (t * 14.0).toInt()
                    val lt = (t * 14.0) - k
                    val f = 2200.0 + (k * 331 % 1800)
                    val clink = (sin(2.0 * PI * f * t) * 0.55 + sin(2.0 * PI * f * 1.5 * t) * 0.3) * exp(-lt * 10.0)
                    clink * sin(PI * p).coerceAtLeast(0.4)
                }
                SfxRecipe.ALERT_SIREN_ALARM -> {
                    val pulse = 0.5 + 0.5 * sin(2.0 * PI * 2.2 * t)
                    val f = 620.0 + 380.0 * pulse
                    phase += 2.0 * PI * f / sampleRate
                    val sq = if (sin(phase) >= 0.0) 0.55 else -0.55
                    (sin(phase) * 0.5 + sq * 0.35) * 0.72 * sin(PI * p).coerceAtLeast(0.45)
                }
                SfxRecipe.CROWD_WOOHOO_CHEER -> {
                    val woo = if (p < 0.45) 420.0 + 320.0 * (p / 0.45) else 740.0 - 180.0 * ((p - 0.45) / 0.55)
                    phase += 2.0 * PI * woo / sampleRate
                    val voice1 = sin(phase) * 0.45 + sin(phase * 2.0) * 0.22
                    val voice2 = sin(phase * 1.04) * 0.38
                    val crowd = (lp1 + 0.14 * (white - lp1)).also { lp1 = it } * 0.45
                    (voice1 + voice2 + crowd) * sin(PI * p)
                }
            }

            // Crisp micro-fade at edges to prevent clicks without dulling transient attacks
            val fadeInSamples = (sampleRate * 0.008).toInt().coerceAtLeast(1)
            val fadeOutSamples = (sampleRate * 0.035).toInt().coerceAtLeast(1)
            val edgeGain = when {
                i < fadeInSamples -> i.toDouble() / fadeInSamples
                i > totalSamples - fadeOutSamples -> (totalSamples - i).toDouble() / fadeOutSamples
                else -> 1.0
            }
            val clamped = (sample * edgeGain).coerceIn(-0.95, 0.95)
            out[i] = (clamped * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthesizeToFileAtomic(file: File, spec: SfxSpec) {
        val sampleRate = NATIVE_SAMPLE_RATE
        val samples = synthesizePcmSamples(spec, sampleRate)
        val pcmBytes = ByteArray(samples.size * NATIVE_CHANNELS * 2)
        for (i in samples.indices) {
            val v = samples[i].toInt()
            val lo = (v and 0xFF).toByte()
            val hi = ((v shr 8) and 0xFF).toByte()
            val base = i * 4
            // Interleaved stereo L + R so Media3 AudioMixer needs zero upmixing or resampling
            pcmBytes[base] = lo
            pcmBytes[base + 1] = hi
            pcmBytes[base + 2] = lo
            pcmBytes[base + 3] = hi
        }
        val tmpFile = File(file.parentFile, "${file.name}.tmp")
        FileOutputStream(tmpFile).use { fos ->
            fos.write(createWavHeader(pcmBytes.size, sampleRate, NATIVE_CHANNELS, 16))
            fos.write(pcmBytes)
            fos.flush()
        }
        if (!tmpFile.renameTo(file)) {
            tmpFile.copyTo(file, overwrite = true)
            tmpFile.delete()
        }
    }

    fun synthesizeCustomPcmSamples(
        params: AiSfxParameters,
        sampleRate: Int = NATIVE_SAMPLE_RATE
    ): ShortArray {
        val durMs = params.durationMs.coerceIn(250L, 4500L)
        val totalSamples = ((durMs / 1000.0) * sampleRate).toInt().coerceAtLeast(1024)
        val out = ShortArray(totalSamples)
        val rng = Random(params.title.hashCode().toLong() * 31L + params.baseFreqHz.toInt())
        val baseF = params.baseFreqHz.coerceIn(28f, 4800f).toDouble()
        val endF = params.endFreqHz.coerceIn(24f, 4800f).toDouble()
        val noiseMix = params.noiseMix.coerceIn(0f, 1f).toDouble()
        val decay = params.decayRate.coerceIn(0.4f, 14f).toDouble()
        val modHz = params.modHz.coerceIn(0f, 80f).toDouble()
        var phase = 0.0
        var lp = 0.0
        for (i in 0 until totalSamples) {
            val p = i.toDouble() / totalSamples
            val t = i.toDouble() / sampleRate
            val freq = baseF + (endF - baseF) * p
            val lfo = if (modHz > 0.2) 1.0 + 0.18 * sin(2.0 * PI * modHz * t) else 1.0
            phase += 2.0 * PI * (freq * lfo) / sampleRate
            val white = rng.nextDouble(-1.0, 1.0)
            lp += 0.24 * (white - lp)
            val tonal = when (params.waveform) {
                CustomSfxWaveform.SINE -> sin(phase)
                CustomSfxWaveform.SAW -> ((phase / (2.0 * PI)) % 1.0) * 2.0 - 1.0
                CustomSfxWaveform.SQUARE -> if (sin(phase) >= 0.0) 0.72 else -0.72
                CustomSfxWaveform.NOISE_BURST -> sin(phase) * 0.35 + lp * 1.15
                CustomSfxWaveform.FM_BELL -> sin(phase + 1.8 * sin(phase * 1.414) * exp(-t * 2.5))
            }
            val attack = (t / 0.012).coerceIn(0.0, 1.0)
            val env = attack * exp(-p * decay)
            val mixed = tonal * (1.0 - noiseMix * 0.55) + lp * noiseMix
            val fadeOut = ((totalSamples - i).toDouble() / (sampleRate * 0.035).coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
            val sample = tanh(mixed * env * 1.35) * fadeOut
            out[i] = (sample.coerceIn(-0.95, 0.95) * 32767.0).toInt().toShort()
        }
        return out
    }

    fun synthesizeCustomParametricWav(
        context: Context,
        title: String,
        params: AiSfxParameters
    ): Result<String> {
        return runCatching {
            val dir = File(context.filesDir, "sound_effects").apply { mkdirs() }
            val safe = title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24).ifBlank { "ai_sfx" }
            val outFile = File(dir, "${safe}_${System.currentTimeMillis()}.wav")
            val samples = synthesizeCustomPcmSamples(params, NATIVE_SAMPLE_RATE)
            val pcmBytes = ByteArray(samples.size * NATIVE_CHANNELS * 2)
            for (i in samples.indices) {
                val v = samples[i].toInt()
                val lo = (v and 0xFF).toByte()
                val hi = ((v shr 8) and 0xFF).toByte()
                val base = i * 4
                pcmBytes[base] = lo
                pcmBytes[base + 1] = hi
                pcmBytes[base + 2] = lo
                pcmBytes[base + 3] = hi
            }
            FileOutputStream(outFile).use { fos ->
                fos.write(createWavHeader(pcmBytes.size, NATIVE_SAMPLE_RATE, NATIVE_CHANNELS, 16))
                fos.write(pcmBytes)
                fos.flush()
            }
            Uri.fromFile(outFile).toString()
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
