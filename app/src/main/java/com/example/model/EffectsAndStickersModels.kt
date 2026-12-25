package com.example.model

import java.util.UUID

enum class VideoEffectCategory(val label: String) {
    BLUR_LENS("Lens & Blur"),
    DYNAMIC("Opening & Flash"),
    SHAKE_MOTION("Shake & Beat"),
    LIGHT_SPARKLE("Glow & Light"),
    RETRO_FILM("Retro & VHS"),
    WEATHER_FX("Weather & Particles"),
    GLITCH_CYBER("Glitch & Distort"),
    SPLIT_MIRROR("Split & Mirror"),
    PHOTO_EFFECTS("Comic & Art"),
    BODY_EFFECTS("Body & Aura"),
    FOUR_D_FX("4D & Depth")
}

enum class VideoEffectType(
    val id: String,
    val displayName: String,
    val category: VideoEffectCategory,
    val shaderId: Int,
    val defaultIntensity: Float = 0.65f,
    val defaultSpeed: Float = 0.5f,
    val shaderVariant: Int = 0,
    val defaultTintHex: Long = 0xFF00E5FFL
) {
    // 1. Lens & Blur
    HALO_BLUR("halo_blur", "Halo Blur", VideoEffectCategory.BLUR_LENS, 4, 0.72f, 0.45f, 0, 0xFFFDE047L),
    DIAMOND_ZOOM("diamond_zoom", "Diamond Zoom", VideoEffectCategory.BLUR_LENS, 8, 0.72f, 0.55f, 1, 0xFF00E5FFL),
    MINI_ZOOM("mini_zoom", "Mini Zoom", VideoEffectCategory.BLUR_LENS, 6, 0.58f, 0.50f, 6),
    CAMERA_FOCUS("camera_focus", "Camera Focus", VideoEffectCategory.BLUR_LENS, 7, 0.70f, 0.50f, 1),
    BACK_TO_FOCUS("back_to_focus", "Back to Focus", VideoEffectCategory.BLUR_LENS, 7, 0.74f, 0.55f, 2),
    FOCUS_FX("focus_fx", "Focus", VideoEffectCategory.BLUR_LENS, 7, 0.65f, 0.40f, 3),
    VERTICAL_BLUR("vertical_blur", "Vertical Blur", VideoEffectCategory.BLUR_LENS, 1, 0.68f, 0.40f, 1),
    HORIZONTAL_BLUR("horizontal_blur", "Horizontal Blur", VideoEffectCategory.BLUR_LENS, 1, 0.68f, 0.40f, 2),
    OBLIQUE_BLUR("oblique_blur", "Oblique Blur", VideoEffectCategory.BLUR_LENS, 1, 0.68f, 0.40f, 3),
    CHROME_BLUR("chrome_blur", "Chrome Blur", VideoEffectCategory.BLUR_LENS, 1, 0.72f, 0.45f, 4, 0xFF00E5FFL),
    FUZZY_BLUR("fuzzy_blur", "Fuzzy", VideoEffectCategory.BLUR_LENS, 1, 0.62f, 0.40f, 5),
    MOTION_BLUR("motion_blur", "Motion Blur", VideoEffectCategory.BLUR_LENS, 2, 0.68f, 0.55f, 0),
    BASIC_BLUR("basic_blur", "Blur", VideoEffectCategory.BLUR_LENS, 1, 0.65f, 0.40f, 0),
    GAUSSIAN_BLUR("gaussian_blur", "Gaussian Blur", VideoEffectCategory.BLUR_LENS, 1, 0.65f, 0.40f, 0),
    LENS_BLUR("lens_blur", "Lens Blur", VideoEffectCategory.BLUR_LENS, 1, 0.72f, 0.40f, 6),
    RADIAL_BLUR("radial_blur", "Radial Blur", VideoEffectCategory.BLUR_LENS, 3, 0.68f, 0.50f, 1),
    RADIAL_ZOOM_BLUR("radial_zoom_blur", "Radial Zoom Blur", VideoEffectCategory.BLUR_LENS, 3, 0.70f, 0.55f, 0),
    PIXEL_BLUR("pixel_blur", "Pixel Blur", VideoEffectCategory.BLUR_LENS, 19, 0.60f, 0.40f, 1),
    MOSAIC_FX("mosaic_fx", "Mosaic", VideoEffectCategory.BLUR_LENS, 19, 0.65f, 0.40f, 2),
    TILT_SHIFT("tilt_shift", "Tilt-Shift", VideoEffectCategory.BLUR_LENS, 7, 0.70f, 0.40f, 0),
    BOKEH_LENS("bokeh_lens", "Bokeh", VideoEffectCategory.BLUR_LENS, 25, 0.72f, 0.45f, 1, 0xFFFDE047L),
    SMART_SHARPEN("smart_sharpen", "Smart Sharpen", VideoEffectCategory.BLUR_LENS, 53, 0.72f, 0.30f, 0),
    HDR_FX("hdr_fx", "HDR", VideoEffectCategory.BLUR_LENS, 53, 0.75f, 0.30f, 1),
    EDGE_GLOW("edge_glow", "Edge Glow", VideoEffectCategory.BLUR_LENS, 4, 0.72f, 0.45f, 7, 0xFF00E5FFL),
    SOFT_FX("soft_fx", "Soft", VideoEffectCategory.BLUR_LENS, 1, 0.55f, 0.35f, 7),
    SOFT_GLOW("soft_glow", "Soft Glow", VideoEffectCategory.BLUR_LENS, 4, 0.68f, 0.40f, 3, 0xFFFFF1F2L),
    CREAMY_GLOW("creamy_glow", "Creamy Glow", VideoEffectCategory.BLUR_LENS, 4, 0.68f, 0.38f, 4, 0xFFFEF3C7L),
    HAZY_FX("hazy_fx", "Hazy", VideoEffectCategory.BLUR_LENS, 4, 0.65f, 0.35f, 5, 0xFFE2E8F0L),
    ANGEL_GLOW("angel_glow", "Angel", VideoEffectCategory.BLUR_LENS, 4, 0.76f, 0.45f, 6, 0xFFFFFBEBL),
    VIGNETTE_FX("vignette_fx", "Vignette", VideoEffectCategory.BLUR_LENS, 35, 0.70f, 0.30f, 1),
    DAMAGED_VIGNETTE("damaged_vignette", "Damaged Vignette", VideoEffectCategory.BLUR_LENS, 35, 0.78f, 0.55f, 2),
    WIDE_ANGLE("wide_angle", "Wide Angle", VideoEffectCategory.BLUR_LENS, 6, 0.62f, 0.40f, 1),
    TV_ANGLE("tv_angle", "TV Angle", VideoEffectCategory.BLUR_LENS, 6, 0.68f, 0.45f, 2),
    MULTI_ANGLE("multi_angle", "Multi Angle", VideoEffectCategory.BLUR_LENS, 6, 0.70f, 0.50f, 4),
    FISH_EYE("fish_eye", "Fisheye", VideoEffectCategory.BLUR_LENS, 6, 0.72f, 0.40f, 0),
    STARLIGHT_FISHEYE("starlight_fisheye", "Starlight Fisheye", VideoEffectCategory.BLUR_LENS, 6, 0.74f, 0.55f, 3, 0xFFFDE047L),
    ZOOM_LENS("zoom_lens", "Zoom Lens", VideoEffectCategory.BLUR_LENS, 6, 0.68f, 0.55f, 5),
    ZOOM_3D("zoom_3d", "3D Zoom", VideoEffectCategory.BLUR_LENS, 14, 0.72f, 0.55f, 1),
    FPS_LAG("fps_lag", "FPS Lag", VideoEffectCategory.BLUR_LENS, 54, 0.70f, 0.45f, 0),
    CHROMATIC_ABERRATION("chromatic_aberration", "Chromatic Aberration", VideoEffectCategory.BLUR_LENS, 5, 0.65f, 0.45f, 0),
    DIAMOND_BLUR("diamond_blur", "Diamond Blur", VideoEffectCategory.BLUR_LENS, 8, 0.65f, 0.45f, 0),

    // 2. Opening, Closing & Flash
    HORIZONTAL_OPEN("horizontal_open", "Horizontal Open", VideoEffectCategory.DYNAMIC, 52, 0.80f, 0.55f, 0),
    VERTICAL_OPEN("vertical_open", "Vertical Open", VideoEffectCategory.DYNAMIC, 52, 0.80f, 0.55f, 1),
    BLUR_OPEN("blur_open", "Blur Open", VideoEffectCategory.DYNAMIC, 52, 0.80f, 0.50f, 2),
    TV_OFF("tv_off", "TV Off", VideoEffectCategory.DYNAMIC, 52, 0.85f, 0.60f, 4, 0xFF00E5FFL),
    CURTAIN_OPEN("curtain_open", "Curtain Open", VideoEffectCategory.DYNAMIC, 52, 0.80f, 0.50f, 3),
    BLACK_FLASH("black_flash", "Black Flash", VideoEffectCategory.DYNAMIC, 13, 0.75f, 0.65f, 1),
    BLACK_FLASH_2("black_flash_2", "Black Flash II", VideoEffectCategory.DYNAMIC, 13, 0.80f, 0.78f, 2),
    WHITE_FLASH("white_flash", "White Flash", VideoEffectCategory.DYNAMIC, 13, 0.75f, 0.65f, 3),
    FLASH_FLICKER("flash_flicker", "Flash Flicker", VideoEffectCategory.DYNAMIC, 13, 0.75f, 0.82f, 4),
    FLASH_LIGHT("flash_light", "Flash Light", VideoEffectCategory.DYNAMIC, 13, 0.74f, 0.55f, 5, 0xFFFEF08AL),
    MOTION_TRAIL_ECHO("motion_trail_echo", "Motion Trail Clone", VideoEffectCategory.DYNAMIC, 34, 0.68f, 0.55f, 0),
    SPOTLIGHT_FOCUS("spotlight_focus", "Spotlight Vignette", VideoEffectCategory.DYNAMIC, 35, 0.72f, 0.45f, 0),

    // 3. Shake, Beat & Club
    SHAKE_FX("shake_fx", "Shake", VideoEffectCategory.SHAKE_MOTION, 9, 0.72f, 0.65f, 1),
    CAMERA_SHAKE("camera_shake", "Camera Shake", VideoEffectCategory.SHAKE_MOTION, 9, 0.65f, 0.55f, 0),
    VERTICAL_SHAKE("vertical_shake", "Vertical Shake", VideoEffectCategory.SHAKE_MOTION, 9, 0.68f, 0.65f, 2),
    HORIZONTAL_SHAKE("horizontal_shake", "Horizontal Shake", VideoEffectCategory.SHAKE_MOTION, 9, 0.68f, 0.65f, 3),
    MILD_SHAKE("mild_shake", "Mild Shake", VideoEffectCategory.SHAKE_MOTION, 9, 0.42f, 0.45f, 4),
    VIBRATION_FLASH("vibration_flash", "Vibration Flash", VideoEffectCategory.SHAKE_MOTION, 9, 0.76f, 0.80f, 5),
    PLAY_PENDULUM("play_pendulum", "Play Pendulum", VideoEffectCategory.SHAKE_MOTION, 12, 0.72f, 0.55f, 1),
    REBOUND_SWING("rebound_swing", "Rebound Swing", VideoEffectCategory.SHAKE_MOTION, 11, 0.72f, 0.60f, 1),
    FLASH_FX("flash_fx", "Flash", VideoEffectCategory.SHAKE_MOTION, 13, 0.72f, 0.68f, 0),
    WHITE_BLINK("white_blink", "White Blink", VideoEffectCategory.SHAKE_MOTION, 13, 0.72f, 0.74f, 3),
    BLINKING_FX("blinking_fx", "Blinking", VideoEffectCategory.SHAKE_MOTION, 13, 0.70f, 0.70f, 1),
    BEAT_SHOTS("beat_shots", "Beat Shots", VideoEffectCategory.SHAKE_MOTION, 10, 0.78f, 0.72f, 1),
    FLICKERY_SHOTS("flickery_shots", "Flickery Shots", VideoEffectCategory.SHAKE_MOTION, 10, 0.75f, 0.80f, 2),
    COLOR_FLASH("color_flash", "Color Flash", VideoEffectCategory.SHAKE_MOTION, 13, 0.76f, 0.72f, 6, 0xFFEC4899L),
    ROCK_VERTICAL("rock_vertical", "Rock Vertical", VideoEffectCategory.SHAKE_MOTION, 9, 0.72f, 0.60f, 6),
    ROCK_HORIZONTAL("rock_horizontal", "Rock Horizontal", VideoEffectCategory.SHAKE_MOTION, 9, 0.72f, 0.60f, 7),
    STROBE_FX("strobe_fx", "Strobe", VideoEffectCategory.SHAKE_MOTION, 13, 0.76f, 0.85f, 7),
    STROBE_LIGHT("strobe_light", "Strobe Light", VideoEffectCategory.SHAKE_MOTION, 13, 0.80f, 0.88f, 7, 0xFF00E5FFL),
    CLUB_FX("club_fx", "Club", VideoEffectCategory.SHAKE_MOTION, 13, 0.78f, 0.76f, 6, 0xFFA855F7L),
    ASTRAL_FX("astral_fx", "Astral", VideoEffectCategory.SHAKE_MOTION, 14, 0.74f, 0.55f, 2, 0xFFA855F7L),
    BEAT_IMPACT_SHAKE("beat_impact_shake", "Beat Impact Shake", VideoEffectCategory.SHAKE_MOTION, 10, 0.75f, 0.7f, 0),
    BOUNCE_MOTION("bounce_motion", "Bounce Motion", VideoEffectCategory.SHAKE_MOTION, 11, 0.65f, 0.55f, 0),
    PENDULUM_SWAY("pendulum_sway", "Pendulum Sway", VideoEffectCategory.SHAKE_MOTION, 12, 0.65f, 0.50f, 0),
    FLASH_STROBE_SHAKE("flash_strobe_shake", "Flash Strobe", VideoEffectCategory.SHAKE_MOTION, 13, 0.7f, 0.8f, 0),
    ZOOM_PULSE_FX("zoom_pulse_fx", "Zoom In/Out Pulse", VideoEffectCategory.SHAKE_MOTION, 14, 0.65f, 0.55f, 0),

    // 4. Glow, Light, Sparkle & Celebration
    GLOW_FX("glow_fx", "Glow", VideoEffectCategory.LIGHT_SPARKLE, 4, 0.72f, 0.45f, 1, 0xFFFEF08AL),
    BLOOM_FX("bloom_fx", "Bloom", VideoEffectCategory.LIGHT_SPARKLE, 4, 0.78f, 0.40f, 2, 0xFFFFFFFFL),
    LIGHT_LEAKS_FX("light_leaks_fx", "Light Leaks", VideoEffectCategory.LIGHT_SPARKLE, 23, 0.72f, 0.45f, 0, 0xFFF97316L),
    LENS_FLARE("lens_flare", "Lens Flare", VideoEffectCategory.LIGHT_SPARKLE, 23, 0.75f, 0.50f, 1, 0xFF38BDF8L),
    TREE_SHADE("tree_shade", "Tree Shade", VideoEffectCategory.LIGHT_SPARKLE, 23, 0.68f, 0.35f, 3, 0xFFFEF3C7L),
    TREE_SHADE_2("tree_shade_2", "Tree Shade 2", VideoEffectCategory.LIGHT_SPARKLE, 23, 0.72f, 0.45f, 4, 0xFFFDE68AL),
    INTO_STARDUST("into_stardust", "Into Stardust", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.78f, 0.58f, 6, 0xFFE879F9L),
    SPARKLING_FX("sparkling_fx", "Sparkling", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.75f, 0.60f, 1, 0xFFFEF08AL),
    SPARK_FX("spark_fx", "Spark", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.75f, 0.70f, 2, 0xFFF97316L),
    STAR_FX("star_fx", "Star", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.72f, 0.50f, 3, 0xFFFACC15L),
    STARLIGHT_FX("starlight_fx", "Starlight", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.74f, 0.52f, 4, 0xFF7DD3FCL),
    BLING_FX("bling_fx", "Bling", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.80f, 0.62f, 5, 0xFFFFFFFFL),
    NEON_GLOW_FX("neon_glow_fx", "Neon Glow", VideoEffectCategory.LIGHT_SPARKLE, 21, 0.78f, 0.55f, 1, 0xFFEC4899L),
    SPECTRUM_SCAN("spectrum_scan", "Spectrum Scan", VideoEffectCategory.LIGHT_SPARKLE, 27, 0.75f, 0.60f, 2, 0xFF00E5FFL),
    PRISM_FX("prism_fx", "Prism", VideoEffectCategory.LIGHT_SPARKLE, 5, 0.76f, 0.50f, 3, 0xFFEC4899L),
    RAINBOW_FX("rainbow_fx", "Rainbow", VideoEffectCategory.LIGHT_SPARKLE, 27, 0.72f, 0.50f, 3, 0xFFEC4899L),
    FAIRY_WAND("fairy_wand", "Fairy Wand", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.78f, 0.62f, 7, 0xFFFDE047L),
    FIREFLIES_FX("fireflies_fx", "Fireflies", VideoEffectCategory.LIGHT_SPARKLE, 25, 0.75f, 0.45f, 2, 0xFFFACC15L),
    DIZZY_BUTTERFLY("dizzy_butterfly", "Dizzy Butterfly", VideoEffectCategory.LIGHT_SPARKLE, 58, 0.76f, 0.65f, 1, 0xFFE879F9L),
    BUTTERFLY_FX("butterfly_fx", "Butterfly", VideoEffectCategory.LIGHT_SPARKLE, 58, 0.74f, 0.50f, 0, 0xFF38BDF8L),
    BUBBLE_FX("bubble_fx", "Bubble", VideoEffectCategory.LIGHT_SPARKLE, 25, 0.72f, 0.48f, 3, 0xFF7DD3FCL),
    SUN_RAYS("sun_rays", "Sun Rays", VideoEffectCategory.LIGHT_SPARKLE, 23, 0.74f, 0.40f, 2, 0xFFFDE047L),
    SPOTLIGHT_FX("spotlight_fx", "Spotlight", VideoEffectCategory.LIGHT_SPARKLE, 35, 0.76f, 0.45f, 0, 0xFFFFFFFFL),
    FIREWORKS_FX("fireworks_fx", "Fireworks", VideoEffectCategory.LIGHT_SPARKLE, 25, 0.80f, 0.65f, 7, 0xFFF97316L),
    CONFETTI_FX("confetti_fx", "Confetti", VideoEffectCategory.LIGHT_SPARKLE, 25, 0.78f, 0.55f, 5, 0xFFEC4899L),
    HEARTS_FX("hearts_fx", "Hearts", VideoEffectCategory.LIGHT_SPARKLE, 25, 0.78f, 0.50f, 6, 0xFFF43F5EL),
    WARM_LIGHT_LEAK("warm_light_leak", "Warm Light Leaks", VideoEffectCategory.LIGHT_SPARKLE, 23, 0.68f, 0.45f, 0, 0xFFF97316L),
    SPARKLE_STARBURST("sparkle_starburst", "Sparkle Starburst", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.72f, 0.55f, 0, 0xFFFEF08AL),
    BOKEH_PARTICLES("bokeh_particles", "Bokeh Particles", VideoEffectCategory.LIGHT_SPARKLE, 25, 0.70f, 0.45f, 0, 0xFF00E5FFL),

    // 5. Retro, VHS, Film & TV
    FAULT_CASSETTE("fault_cassette", "Fault Cassette", VideoEffectCategory.RETRO_FILM, 16, 0.78f, 0.68f, 4),
    RETRO_DV("retro_dv", "Retro DV", VideoEffectCategory.RETRO_FILM, 16, 0.68f, 0.45f, 5),
    DV_CAM("dv_cam", "DV", VideoEffectCategory.RETRO_FILM, 16, 0.62f, 0.40f, 6),
    REC_CAM("rec_cam", "REC", VideoEffectCategory.RETRO_FILM, 16, 0.72f, 0.50f, 7, 0xFFEF4444L),
    RETRO_1998("retro_1998", "1998", VideoEffectCategory.RETRO_FILM, 16, 0.70f, 0.42f, 7, 0xFFF59E0BL),
    VHS_CLASSIC("vhs_classic", "VHS", VideoEffectCategory.RETRO_FILM, 16, 0.70f, 0.52f, 0),
    VHS_II("vhs_ii", "VHS II", VideoEffectCategory.RETRO_FILM, 16, 0.76f, 0.62f, 1),
    VHS_III("vhs_iii", "VHS III", VideoEffectCategory.RETRO_FILM, 16, 0.80f, 0.70f, 2),
    WHITE_WAVE_VHS("white_wave_vhs", "White Wave VHS", VideoEffectCategory.RETRO_FILM, 16, 0.76f, 0.65f, 3),
    VINTAGE_FLASH("vintage_flash", "Vintage Flash", VideoEffectCategory.RETRO_FILM, 22, 0.74f, 0.68f, 5, 0xFFFDE68AL),
    FILM_GRAIN("film_grain", "Film Grain", VideoEffectCategory.RETRO_FILM, 22, 0.64f, 0.55f, 2),
    FILM_FRAME("film_frame", "Film Frame", VideoEffectCategory.RETRO_FILM, 22, 0.78f, 0.40f, 3),
    OLD_FILM("old_film", "Old Film", VideoEffectCategory.RETRO_FILM, 22, 0.76f, 0.50f, 1),
    CINEMA_FX("cinema_fx", "Cinema", VideoEffectCategory.RETRO_FILM, 22, 0.80f, 0.30f, 4),
    NOISE_FX("noise_fx", "Noise", VideoEffectCategory.RETRO_FILM, 20, 0.62f, 0.65f, 3),
    OLD_TV("old_tv", "Old TV", VideoEffectCategory.RETRO_FILM, 17, 0.76f, 0.50f, 2),
    BAD_TV("bad_tv", "Bad TV", VideoEffectCategory.RETRO_FILM, 20, 0.78f, 0.68f, 1),
    TV_STATIC("tv_static", "TV Static", VideoEffectCategory.RETRO_FILM, 20, 0.75f, 0.78f, 2),
    PLAYER_2("player_2", "Player 2", VideoEffectCategory.RETRO_FILM, 17, 0.76f, 0.55f, 3, 0xFF22C55EL),
    COLOR_NEGATIVE("color_negative", "Color Negative", VideoEffectCategory.RETRO_FILM, 27, 0.85f, 0.30f, 1),
    FILM_8MM("film_8mm", "8mm Film Scratches", VideoEffectCategory.RETRO_FILM, 22, 0.70f, 0.50f, 0),
    VHS_DISTORTION("vhs_distortion", "VHS Tape", VideoEffectCategory.RETRO_FILM, 16, 0.70f, 0.55f, 0),
    CRT_SCANLINES("crt_scanlines", "CRT Scanlines", VideoEffectCategory.RETRO_FILM, 17, 0.68f, 0.45f, 0),
    BAD_TV_STATIC("bad_tv_static", "Bad TV Static", VideoEffectCategory.RETRO_FILM, 20, 0.70f, 0.65f, 0),
    NIGHT_VISION("night_vision", "Night Vision", VideoEffectCategory.RETRO_FILM, 27, 0.75f, 0.45f, 0),

    // 6. Weather & Particles
    RAIN_FX("rain_fx", "Rain", VideoEffectCategory.WEATHER_FX, 55, 0.74f, 0.68f, 0, 0xFFBAE6FDL),
    SNOW_FX("snow_fx", "Snow", VideoEffectCategory.WEATHER_FX, 55, 0.76f, 0.45f, 1, 0xFFFFFFFFL),
    FOG_FX("fog_fx", "Fog", VideoEffectCategory.WEATHER_FX, 56, 0.68f, 0.35f, 0, 0xFFE2E8F0L),
    SMOKE_FX("smoke_fx", "Smoke", VideoEffectCategory.WEATHER_FX, 56, 0.74f, 0.52f, 1, 0xFFCBD5E1L),
    DUST_PARTICLES("dust_particles", "Dust Particles", VideoEffectCategory.WEATHER_FX, 25, 0.70f, 0.40f, 4, 0xFFFEF3C7L),

    // 7. Glitch, Chromatic & Distortion
    GLITCH_FX("glitch_fx", "Glitch", VideoEffectCategory.GLITCH_CYBER, 15, 0.74f, 0.65f, 1),
    RGB_GLITCH("rgb_glitch", "RGB Glitch", VideoEffectCategory.GLITCH_CYBER, 15, 0.78f, 0.70f, 2),
    DIGITAL_GLITCH("digital_glitch", "Digital Glitch", VideoEffectCategory.GLITCH_CYBER, 15, 0.70f, 0.60f, 0),
    GLITCH_GLOW("glitch_glow", "Glitch Glow", VideoEffectCategory.GLITCH_CYBER, 15, 0.78f, 0.65f, 3, 0xFF00E5FFL),
    GRID_GLITCH("grid_glitch", "Grid Glitch", VideoEffectCategory.GLITCH_CYBER, 15, 0.76f, 0.68f, 4, 0xFFEC4899L),
    RGB_SPLIT("rgb_split", "RGB Split", VideoEffectCategory.GLITCH_CYBER, 5, 0.74f, 0.55f, 2),
    CHROMATIC_FX("chromatic_fx", "Chromatic", VideoEffectCategory.GLITCH_CYBER, 5, 0.70f, 0.45f, 0),
    CHROMATIC_QUIRK("chromatic_quirk", "Chromatic Quirk", VideoEffectCategory.GLITCH_CYBER, 5, 0.76f, 0.72f, 1),
    BAD_SIGNAL("bad_signal", "Bad Signal", VideoEffectCategory.GLITCH_CYBER, 15, 0.80f, 0.75f, 5),
    SCAN_LINE("scan_line", "Scan Line", VideoEffectCategory.GLITCH_CYBER, 17, 0.72f, 0.60f, 1, 0xFF00E5FFL),
    RIPPLE_DISTORTION("ripple_distortion", "Ripple Distortion", VideoEffectCategory.GLITCH_CYBER, 57, 0.72f, 0.55f, 0),
    WATER_RIPPLE("water_ripple", "Water Ripple", VideoEffectCategory.GLITCH_CYBER, 57, 0.74f, 0.50f, 1),
    TURBULENCE_FX("turbulence_fx", "Turbulence", VideoEffectCategory.GLITCH_CYBER, 57, 0.72f, 0.62f, 2),
    SWIRL_FX("swirl_fx", "Swirl", VideoEffectCategory.GLITCH_CYBER, 57, 0.72f, 0.48f, 3),
    SHOCKWAVE_FX("shockwave_fx", "Shockwave", VideoEffectCategory.GLITCH_CYBER, 40, 0.78f, 0.65f, 1, 0xFF00E5FFL),
    DOUBLE_VISION("double_vision", "Double Vision", VideoEffectCategory.GLITCH_CYBER, 18, 0.72f, 0.52f, 1),
    RGB_SHIFT("rgb_shift", "RGB Shift", VideoEffectCategory.GLITCH_CYBER, 18, 0.68f, 0.55f, 0),
    PIXELATE_MOSAIC("pixelate_mosaic", "Pixelate / Mosaic", VideoEffectCategory.GLITCH_CYBER, 19, 0.65f, 0.45f, 0),
    NEON_EDGE_GLOW("neon_edge_glow", "Neon Edge Glow", VideoEffectCategory.GLITCH_CYBER, 21, 0.75f, 0.50f, 0, 0xFF00E5FFL),

    // 8. Split Screen & Mirror
    KALEIDOSCOPE("kaleidoscope", "Kaleidoscope", VideoEffectCategory.SPLIT_MIRROR, 33, 0.70f, 0.50f, 0),
    KALEIDOSCOPE_ZOOM("kaleidoscope_zoom", "Kaleidoscope Zoom", VideoEffectCategory.SPLIT_MIRROR, 33, 0.76f, 0.60f, 1),
    MIRROR_HORIZONTAL("mirror_horizontal", "Mirror", VideoEffectCategory.SPLIT_MIRROR, 32, 0.65f, 0.40f, 0),
    SPLIT_2_SCREEN("split_2_screen", "2-Screen", VideoEffectCategory.SPLIT_MIRROR, 28, 0.70f, 0.40f, 0),
    SPLIT_3_SCREEN("split_3_screen", "3-Screen", VideoEffectCategory.SPLIT_MIRROR, 29, 0.70f, 0.40f, 0),
    SPLIT_4_GRID("split_4_grid", "4-Screen", VideoEffectCategory.SPLIT_MIRROR, 30, 0.70f, 0.40f, 0),
    SPLIT_9_GRID("split_9_grid", "9-Screen", VideoEffectCategory.SPLIT_MIRROR, 31, 0.70f, 0.40f, 0),

    // 9. Comic, Anime & Photo Art
    BW_SKETCH("bw_sketch", "B&W Sketch", VideoEffectCategory.PHOTO_EFFECTS, 46, 0.85f, 0.25f, 1),
    SKETCH_FX("sketch_fx", "Sketch", VideoEffectCategory.PHOTO_EFFECTS, 46, 0.80f, 0.25f, 2),
    COMIC_FX("comic_fx", "Comic", VideoEffectCategory.PHOTO_EFFECTS, 26, 0.80f, 0.30f, 1),
    MANGA_FX("manga_fx", "Manga", VideoEffectCategory.PHOTO_EFFECTS, 26, 0.85f, 0.30f, 2),
    CARTOON_FX("cartoon_fx", "Cartoon", VideoEffectCategory.PHOTO_EFFECTS, 26, 0.78f, 0.30f, 3),
    CARTOON_3D("cartoon_3d", "3D Cartoon", VideoEffectCategory.PHOTO_EFFECTS, 26, 0.80f, 0.35f, 4),
    ANIME_FX("anime_fx", "Anime", VideoEffectCategory.PHOTO_EFFECTS, 26, 0.80f, 0.35f, 5),
    JP_ANIME("jp_anime", "JP Anime", VideoEffectCategory.PHOTO_EFFECTS, 26, 0.82f, 0.35f, 6),
    PHOTO_OIL_CANVAS("photo_oil_canvas", "Oil Painting", VideoEffectCategory.PHOTO_EFFECTS, 47, 0.75f, 0.25f, 0),
    COMIC_HALFTONE("comic_halftone", "Comic Halftone", VideoEffectCategory.PHOTO_EFFECTS, 26, 0.75f, 0.30f, 0),
    PHOTO_3D_ZOOM("photo_3d_zoom", "3D Zoom Pro", VideoEffectCategory.PHOTO_EFFECTS, 44, 0.72f, 0.50f, 0),
    PHOTO_PARALLAX("photo_parallax", "Parallax Depth", VideoEffectCategory.PHOTO_EFFECTS, 45, 0.68f, 0.45f, 0),
    PHOTO_COMIC_SKETCH("photo_comic_sketch", "Comic Sketch", VideoEffectCategory.PHOTO_EFFECTS, 46, 0.80f, 0.30f, 0),
    PHOTO_POLAROID("photo_polaroid", "Polaroid Frame", VideoEffectCategory.PHOTO_EFFECTS, 48, 0.85f, 0.20f, 0),
    PHOTO_POP_ART("photo_pop_art", "Pop Art Quad", VideoEffectCategory.PHOTO_EFFECTS, 49, 0.82f, 0.35f, 0),
    PHOTO_DUOTONE("photo_duotone", "Studio Duotone", VideoEffectCategory.PHOTO_EFFECTS, 50, 0.78f, 0.30f, 0),
    PHOTO_DREAM_HALO("photo_dream_halo", "Dreamy Soft", VideoEffectCategory.PHOTO_EFFECTS, 51, 0.70f, 0.40f, 0),

    // 10. Body Effects, Superpower & Aura
    BODY_OUTLINE_CLONES("body_outline_clones", "Body Outline Clones", VideoEffectCategory.BODY_EFFECTS, 37, 0.78f, 0.60f, 1, 0xFF00E5FFL),
    FLASHING_BODY("flashing_body", "Flashing Body", VideoEffectCategory.BODY_EFFECTS, 37, 0.80f, 0.75f, 2, 0xFFFACC15L),
    BODY_GLITCH("body_glitch", "Body Glitch", VideoEffectCategory.BODY_EFFECTS, 41, 0.76f, 0.75f, 1, 0xFFEC4899L),
    LIGHTNING_EYE("lightning_eye", "Lightning Eye", VideoEffectCategory.BODY_EFFECTS, 36, 0.82f, 0.75f, 3, 0xFF38BDF8L),
    LASER_EYES("laser_eyes", "Laser Eyes", VideoEffectCategory.BODY_EFFECTS, 42, 0.84f, 0.65f, 1, 0xFFEF4444L),
    GLOWING_LINES("glowing_lines", "Glowing Lines", VideoEffectCategory.BODY_EFFECTS, 21, 0.78f, 0.58f, 2, 0xFF00E5FFL),
    BODY_NEON_OUTLINE("body_neon_outline", "Neon Outline", VideoEffectCategory.BODY_EFFECTS, 37, 0.78f, 0.55f, 0, 0xFF00E5FFL),
    BODY_STROKE("body_stroke", "Stroke", VideoEffectCategory.BODY_EFFECTS, 21, 0.76f, 0.50f, 3, 0xFFFFFFFFL),
    BODY_CLONE("body_clone", "Clone", VideoEffectCategory.BODY_EFFECTS, 38, 0.72f, 0.55f, 1),
    SHADOW_CLONE("shadow_clone", "Shadow Clone", VideoEffectCategory.BODY_EFFECTS, 34, 0.75f, 0.55f, 3, 0xFFA855F7L),
    GHOST_FX("ghost_fx", "Ghost", VideoEffectCategory.BODY_EFFECTS, 34, 0.74f, 0.48f, 2, 0xFF7DD3FCL),
    MOTION_TRAILS("motion_trails", "Motion Trails", VideoEffectCategory.BODY_EFFECTS, 34, 0.74f, 0.60f, 1, 0xFF00E5FFL),
    ELECTRIC_FX("electric_fx", "Electric", VideoEffectCategory.BODY_EFFECTS, 36, 0.80f, 0.75f, 1, 0xFF00E5FFL),
    LIGHTNING_FX("lightning_fx", "Lightning", VideoEffectCategory.BODY_EFFECTS, 36, 0.82f, 0.80f, 2, 0xFF93C5FDL),
    FIRE_FX("fire_fx", "Fire", VideoEffectCategory.BODY_EFFECTS, 39, 0.82f, 0.72f, 1, 0xFFF97316L),
    SUPERPOWER_FX("superpower_fx", "Superpower", VideoEffectCategory.BODY_EFFECTS, 39, 0.84f, 0.75f, 2, 0xFFFACC15L),
    AURA_FX("aura_fx", "Aura", VideoEffectCategory.BODY_EFFECTS, 40, 0.78f, 0.62f, 2, 0xFFA855F7L),
    WINGS_FX("wings_fx", "Wings", VideoEffectCategory.BODY_EFFECTS, 43, 0.80f, 0.55f, 1, 0xFFFFFBEBL),
    HALO_FX("halo_fx", "Halo", VideoEffectCategory.BODY_EFFECTS, 43, 0.82f, 0.48f, 2, 0xFFFACC15L),
    BODY_ELECTRIC_AURA("body_electric_aura", "Electric Aura", VideoEffectCategory.BODY_EFFECTS, 36, 0.72f, 0.65f, 0, 0xFF00E5FFL),
    BODY_CLONE_TRAIL("body_clone_trail", "Clone Trail", VideoEffectCategory.BODY_EFFECTS, 38, 0.65f, 0.50f, 0),
    BODY_FIRE_HALO("body_fire_halo", "Fire Halo", VideoEffectCategory.BODY_EFFECTS, 39, 0.75f, 0.70f, 0, 0xFFF97316L),
    BODY_ENERGY_PULSE("body_energy_pulse", "Energy Pulse", VideoEffectCategory.BODY_EFFECTS, 40, 0.70f, 0.65f, 0, 0xFF00E5FFL),
    BODY_GLITCH_BODY("body_glitch_body", "Glitch Silhouette", VideoEffectCategory.BODY_EFFECTS, 41, 0.70f, 0.75f, 0, 0xFFEC4899L),
    BODY_LASER_SCAN("body_laser_scan", "Laser Scan", VideoEffectCategory.BODY_EFFECTS, 42, 0.68f, 0.60f, 0, 0xFF00E5FFL),
    BODY_RAINBOW_AURA("body_rainbow_aura", "Rainbow Aura", VideoEffectCategory.BODY_EFFECTS, 43, 0.72f, 0.55f, 0, 0xFFEC4899L),

    // 11. 4D FX & Volumetric Depth
    TIME_ECHO_4D("time_echo_4d", "4D Time Echo", VideoEffectCategory.FOUR_D_FX, 59, 0.78f, 0.55f, 0, 0xFF00E5FFL),
    SEISMIC_4D("seismic_4d", "4D Seismic Bass", VideoEffectCategory.FOUR_D_FX, 59, 0.80f, 0.65f, 1, 0xFFA855F7L),
    DEPTH_PARALLAX_4D("depth_parallax_4d", "4D Parallax Depth", VideoEffectCategory.FOUR_D_FX, 59, 0.76f, 0.50f, 2, 0xFF38BDF8L),
    HOLO_WARP_4D("holo_warp_4d", "4D Holo Matrix", VideoEffectCategory.FOUR_D_FX, 59, 0.78f, 0.60f, 3, 0xFFEC4899L),

    // 12. Pro Cinema Optics, Thermal, Cyber & Stylize FX
    ANAMORPHIC_STREAK("anamorphic_streak", "Anamorphic Streak", VideoEffectCategory.LIGHT_SPARKLE, 60, 0.76f, 0.45f, 0, 0xFF38BDF8L),
    HALATION_CINEMA("halation_cinema", "Cinema Halation", VideoEffectCategory.LIGHT_SPARKLE, 60, 0.74f, 0.40f, 1, 0xFFFF5722L),
    THERMAL_INFRARED("thermal_infrared", "Thermal Predator", VideoEffectCategory.GLITCH_CYBER, 61, 0.84f, 0.50f, 0, 0xFFFF6B00L),
    NIGHT_INFRARED("night_infrared", "IR Night Stalker", VideoEffectCategory.RETRO_FILM, 61, 0.82f, 0.45f, 1, 0xFFEF4444L),
    BLUEPRINT_WIRE("blueprint_wire", "Blueprint Wire", VideoEffectCategory.PHOTO_EFFECTS, 62, 0.82f, 0.45f, 0, 0xFF00E5FFL),
    ASCII_TERMINAL("ascii_terminal", "ASCII Terminal", VideoEffectCategory.GLITCH_CYBER, 62, 0.80f, 0.50f, 1, 0xFF22C55EL),
    MATRIX_CYBER_RAIN("matrix_cyber_rain", "Matrix Rain", VideoEffectCategory.GLITCH_CYBER, 62, 0.78f, 0.65f, 2, 0xFF22C55EL),
    CRT_CURVE_TUBE("crt_curve_tube", "CRT Tube Curve", VideoEffectCategory.RETRO_FILM, 63, 0.80f, 0.50f, 0, 0xFF38BDF8L),
    TUNNEL_VORTEX("tunnel_vortex", "Hyperspace Vortex", VideoEffectCategory.DYNAMIC, 63, 0.82f, 0.65f, 1, 0xFFA855F7L),
    PIXEL_MELT("pixel_melt", "Pixel Melt Drip", VideoEffectCategory.GLITCH_CYBER, 63, 0.78f, 0.55f, 2, 0xFFEC4899L),
    SPLIT_PRISM_6("split_prism_6", "6-Way Hex Prism", VideoEffectCategory.SPLIT_MIRROR, 64, 0.76f, 0.50f, 0, 0xFF00E5FFL),
    NEON_SPEED_LINES("neon_speed_lines", "Anime Speed Lines", VideoEffectCategory.DYNAMIC, 65, 0.82f, 0.75f, 0, 0xFFFFFFFFL),
    DUOTONE_GOLD("duotone_gold", "Luxury Gold Tone", VideoEffectCategory.PHOTO_EFFECTS, 66, 0.78f, 0.40f, 0, 0xFFFACC15L),
    CYBER_VAPORWAVE("cyber_vaporwave", "Vaporwave Sunset", VideoEffectCategory.RETRO_FILM, 66, 0.80f, 0.50f, 1, 0xFFEC4899L),

    // 13. Dedicated Pro Analog Glitch & Cyberpunk Laser Shaders
    ANALOG_GLITCH("analog_glitch", "Analog Glitch", VideoEffectCategory.GLITCH_CYBER, 67, 0.78f, 0.65f, 0, 0xFF00E5FFL),
    CYBERPUNK_LASER("cyberpunk_laser", "Cyberpunk Laser", VideoEffectCategory.GLITCH_CYBER, 68, 0.82f, 0.62f, 0, 0xFFEC4899L),

    // 14. Blockbuster Cinema Optics, Datamosh, Pixel Sort & Strobe FX
    SPLIT_DIOPTER("split_diopter", "Split Diopter", VideoEffectCategory.BLUR_LENS, 69, 0.72f, 0.40f, 0),
    VELOCITY_RADIAL_BLUR("velocity_radial_blur", "Velocity Radial Blur", VideoEffectCategory.BLUR_LENS, 69, 0.76f, 0.65f, 1),
    DATAMOSH_TEAR("datamosh_tear", "Datamosh Drift", VideoEffectCategory.GLITCH_CYBER, 70, 0.80f, 0.65f, 0, 0xFF00E5FFL),
    PIXEL_SORT_GLITCH("pixel_sort_glitch", "Pixel Sort", VideoEffectCategory.GLITCH_CYBER, 70, 0.78f, 0.55f, 1, 0xFFEC4899L),
    LIQUID_CHROME_WAVE("liquid_chrome_wave", "Liquid Chrome", VideoEffectCategory.PHOTO_EFFECTS, 71, 0.76f, 0.50f, 0, 0xFFBAE6FDL),
    HEAT_MIRAGE("heat_mirage", "Desert Heat Mirage", VideoEffectCategory.WEATHER_FX, 71, 0.74f, 0.60f, 1, 0xFFF97316L),
    RAINBOW_PRISM_LEAK("rainbow_prism_leak", "Prism Rainbow Leak", VideoEffectCategory.LIGHT_SPARKLE, 72, 0.78f, 0.45f, 0, 0xFFEC4899L),
    GOLD_BOKEH_RAIN("gold_bokeh_rain", "Golden Bokeh Orbs", VideoEffectCategory.LIGHT_SPARKLE, 72, 0.75f, 0.48f, 1, 0xFFFACC15L),
    CINEMA_BARS_235("cinema_bars_235", "2.35:1 Cinema Letterbox", VideoEffectCategory.RETRO_FILM, 73, 0.85f, 0.30f, 0),
    VHS_TRACKING_GLITCH("vhs_tracking_glitch", "VHS Tracking Tear", VideoEffectCategory.RETRO_FILM, 73, 0.76f, 0.68f, 1, 0xFF38BDF8L),
    XRAY_NEON_EDGE("xray_neon_edge", "X-Ray Neon Edge", VideoEffectCategory.BODY_EFFECTS, 74, 0.82f, 0.55f, 0, 0xFF00E5FFL),
    STROBE_FLASHBANG("strobe_flashbang", "Flashbang Strobe", VideoEffectCategory.DYNAMIC, 74, 0.80f, 0.75f, 1, 0xFFFFFFFFL),

    // 15. Mega Lens & Optics Pack (+30)
    BOKEH_GOLD_CREAM("bokeh_gold_cream", "Bokeh Gold Cream", VideoEffectCategory.BLUR_LENS, 25, 0.74f, 0.36f, 2, 0xFFFDE047L),
    BOKEH_NEON_PINK("bokeh_neon_pink", "Bokeh Neon Pink", VideoEffectCategory.BLUR_LENS, 25, 0.78f, 0.44f, 3, 0xFFEC4899L),
    BOKEH_ARCTIC_ICE("bokeh_arctic_ice", "Bokeh Arctic Ice", VideoEffectCategory.BLUR_LENS, 25, 0.72f, 0.32f, 4, 0xFF7DD3FCL),
    BOKEH_EMERALD_GLOW("bokeh_emerald_glow", "Bokeh Emerald", VideoEffectCategory.BLUR_LENS, 25, 0.76f, 0.40f, 5, 0xFF10B981L),
    BLUR_MICRO_SOFT("blur_micro_soft", "Micro Soft Blur", VideoEffectCategory.BLUR_LENS, 1, 0.32f, 0.25f, 0),
    BLUR_VELVET_DEEP("blur_velvet_deep", "Velvet Deep Blur", VideoEffectCategory.BLUR_LENS, 1, 0.90f, 0.22f, 6),
    BLUR_SWIPE_LEFT("blur_swipe_left", "Swipe Blur Left", VideoEffectCategory.BLUR_LENS, 2, 0.78f, 0.70f, 1),
    BLUR_SWIPE_RIGHT("blur_swipe_right", "Swipe Blur Right", VideoEffectCategory.BLUR_LENS, 2, 0.78f, 0.70f, 2),
    BLUR_SWIPE_VERTICAL("blur_swipe_vertical", "Vertical Whip Blur", VideoEffectCategory.BLUR_LENS, 2, 0.82f, 0.75f, 3),
    RADIAL_SPIN_SOFT("radial_spin_soft", "Radial Spin Soft", VideoEffectCategory.BLUR_LENS, 3, 0.50f, 0.38f, 2),
    RADIAL_SPIN_TURBO("radial_spin_turbo", "Radial Spin Turbo", VideoEffectCategory.BLUR_LENS, 3, 0.88f, 0.82f, 3),
    RADIAL_ZOOM_HERO("radial_zoom_hero", "Hero Zoom Blur", VideoEffectCategory.BLUR_LENS, 3, 0.84f, 0.68f, 4),
    HALO_BLUR_ROSE("halo_blur_rose", "Rose Halo Blur", VideoEffectCategory.BLUR_LENS, 4, 0.76f, 0.40f, 2, 0xFFF43F5EL),
    HALO_BLUR_CYAN("halo_blur_cyan", "Cyan Halo Blur", VideoEffectCategory.BLUR_LENS, 4, 0.76f, 0.42f, 3, 0xFF00E5FFL),
    HALO_BLUR_SUNSET("halo_blur_sunset", "Sunset Halo Blur", VideoEffectCategory.BLUR_LENS, 4, 0.80f, 0.38f, 4, 0xFFF97316L),
    LENS_PRISM_CYAN("lens_prism_cyan", "Prism Cyan Lens", VideoEffectCategory.BLUR_LENS, 5, 0.72f, 0.46f, 4, 0xFF00E5FFL),
    LENS_PRISM_GOLD("lens_prism_gold", "Prism Gold Lens", VideoEffectCategory.BLUR_LENS, 5, 0.72f, 0.44f, 5, 0xFFFACC15L),
    FISHEYE_ULTRA_16("fisheye_ultra_16", "Fisheye Ultra 16mm", VideoEffectCategory.BLUR_LENS, 6, 0.86f, 0.35f, 6),
    FISHEYE_SKATE_90("fisheye_skate_90", "Skateboard Fisheye", VideoEffectCategory.BLUR_LENS, 6, 0.92f, 0.50f, 7),
    TILT_SHIFT_CITY("tilt_shift_city", "Tilt-Shift City", VideoEffectCategory.BLUR_LENS, 7, 0.82f, 0.30f, 4),
    TILT_SHIFT_MACRO("tilt_shift_macro", "Tilt-Shift Macro", VideoEffectCategory.BLUR_LENS, 7, 0.90f, 0.25f, 5),
    DIAMOND_ZOOM_GOLD("diamond_zoom_gold", "Diamond Zoom Gold", VideoEffectCategory.BLUR_LENS, 8, 0.76f, 0.58f, 2, 0xFFFACC15L),
    DIAMOND_ZOOM_PINK("diamond_zoom_pink", "Diamond Zoom Pink", VideoEffectCategory.BLUR_LENS, 8, 0.78f, 0.62f, 3, 0xFFEC4899L),
    SHARPEN_CRISP_4K("sharpen_crisp_4k", "Crisp 4K Clarify", VideoEffectCategory.BLUR_LENS, 53, 0.85f, 0.20f, 2),
    HDR_ULTRA_POP("hdr_ultra_pop", "HDR Ultra Pop", VideoEffectCategory.BLUR_LENS, 53, 0.92f, 0.25f, 3),
    DIOPTER_WARM_SPLIT("diopter_warm_split", "Warm Split Diopter", VideoEffectCategory.BLUR_LENS, 69, 0.78f, 0.35f, 2, 0xFFF59E0BL),
    DIOPTER_CYBER_SPLIT("diopter_cyber_split", "Cyber Split Diopter", VideoEffectCategory.BLUR_LENS, 69, 0.80f, 0.42f, 3, 0xFF00E5FFL),
    VELOCITY_WARP_SOFT("velocity_warp_soft", "Velocity Soft Blur", VideoEffectCategory.BLUR_LENS, 69, 0.62f, 0.55f, 4),
    VELOCITY_WARP_MAX("velocity_warp_max", "Velocity Max Blur", VideoEffectCategory.BLUR_LENS, 69, 0.94f, 0.88f, 5),
    FOCUS_BREATHE_PRO("focus_breathe_pro", "Cinema Focus Breathe", VideoEffectCategory.BLUR_LENS, 7, 0.72f, 0.48f, 6),

    // 16. Opening, Flash & Reveal Pack (+26)
    OPEN_CURTAIN_GOLD("open_curtain_gold", "Gold Curtain Open", VideoEffectCategory.DYNAMIC, 52, 0.86f, 0.52f, 5, 0xFFFACC15L),
    OPEN_IRIS_CINEMA("open_iris_cinema", "Cinema Iris Open", VideoEffectCategory.DYNAMIC, 52, 0.84f, 0.48f, 6),
    OPEN_SHUTTERS_FAST("open_shutters_fast", "Fast Shutter Open", VideoEffectCategory.DYNAMIC, 52, 0.88f, 0.72f, 7),
    FLASH_GOLD_BURST("flash_gold_burst", "Golden Flash Burst", VideoEffectCategory.DYNAMIC, 13, 0.82f, 0.70f, 0, 0xFFFACC15L),
    FLASH_NEON_CYAN("flash_neon_cyan", "Neon Cyan Flash", VideoEffectCategory.DYNAMIC, 13, 0.80f, 0.74f, 1, 0xFF00E5FFL),
    FLASH_MAGENTA_POP("flash_magenta_pop", "Magenta Flash Pop", VideoEffectCategory.DYNAMIC, 13, 0.82f, 0.76f, 2, 0xFFEC4899L),
    FLASH_CRIMSON_BEAT("flash_crimson_beat", "Crimson Beat Flash", VideoEffectCategory.DYNAMIC, 13, 0.84f, 0.78f, 3, 0xFFEF4444L),
    FLASH_EMERALD_PULSE("flash_emerald_pulse", "Emerald Flash Pulse", VideoEffectCategory.DYNAMIC, 13, 0.78f, 0.68f, 4, 0xFF22C55EL),
    SPEED_LINES_GOLD("speed_lines_gold", "Anime Lines Gold", VideoEffectCategory.DYNAMIC, 65, 0.84f, 0.78f, 1, 0xFFFACC15L),
    SPEED_LINES_CYAN("speed_lines_cyan", "Anime Lines Cyan", VideoEffectCategory.DYNAMIC, 65, 0.84f, 0.80f, 2, 0xFF00E5FFL),
    SPEED_LINES_RED("speed_lines_red", "Anime Lines Crimson", VideoEffectCategory.DYNAMIC, 65, 0.86f, 0.82f, 3, 0xFFEF4444L),
    SPEED_LINES_VIOLET("speed_lines_violet", "Anime Lines Violet", VideoEffectCategory.DYNAMIC, 65, 0.82f, 0.76f, 4, 0xFFA855F7L),
    VORTEX_HYPER_CYAN("vortex_hyper_cyan", "Hyper Vortex Cyan", VideoEffectCategory.DYNAMIC, 63, 0.86f, 0.72f, 3, 0xFF00E5FFL),
    VORTEX_HYPER_GOLD("vortex_hyper_gold", "Hyper Vortex Gold", VideoEffectCategory.DYNAMIC, 63, 0.86f, 0.70f, 4, 0xFFFACC15L),
    VORTEX_HYPER_RED("vortex_hyper_red", "Hyper Vortex Red", VideoEffectCategory.DYNAMIC, 63, 0.88f, 0.76f, 5, 0xFFEF4444L),
    TRAIL_ECHO_CYAN("trail_echo_cyan", "Echo Trail Cyan", VideoEffectCategory.DYNAMIC, 34, 0.76f, 0.58f, 4, 0xFF00E5FFL),
    TRAIL_ECHO_MAGENTA("trail_echo_magenta", "Echo Trail Pink", VideoEffectCategory.DYNAMIC, 34, 0.78f, 0.62f, 5, 0xFFEC4899L),
    TRAIL_ECHO_GOLD("trail_echo_gold", "Echo Trail Gold", VideoEffectCategory.DYNAMIC, 34, 0.74f, 0.56f, 6, 0xFFFACC15L),
    SPOTLIGHT_AMBER("spotlight_amber", "Amber Spotlight", VideoEffectCategory.DYNAMIC, 35, 0.80f, 0.40f, 3, 0xFFF59E0BL),
    SPOTLIGHT_BLUE("spotlight_blue", "Stage Blue Spot", VideoEffectCategory.DYNAMIC, 35, 0.82f, 0.42f, 4, 0xFF38BDF8L),
    SPOTLIGHT_CRIMSON("spotlight_crimson", "Crimson Stage Spot", VideoEffectCategory.DYNAMIC, 35, 0.82f, 0.44f, 5, 0xFFEF4444L),
    FLASHBANG_SOFT("flashbang_soft", "Flashbang Soft", VideoEffectCategory.DYNAMIC, 74, 0.56f, 0.60f, 2, 0xFFFFFFFFL),
    FLASHBANG_TURBO("flashbang_turbo", "Flashbang Turbo", VideoEffectCategory.DYNAMIC, 74, 0.96f, 0.92f, 3, 0xFFFFFFFFL),
    FLASHBANG_CYAN("flashbang_cyan", "Flashbang Cyan", VideoEffectCategory.DYNAMIC, 74, 0.86f, 0.80f, 4, 0xFF00E5FFL),
    FLASHBANG_GOLD("flashbang_gold", "Flashbang Gold", VideoEffectCategory.DYNAMIC, 74, 0.86f, 0.78f, 5, 0xFFFACC15L),
    CURTAIN_CLOSE_DRAMA("curtain_close_drama", "Drama Curtain Wipe", VideoEffectCategory.DYNAMIC, 52, 0.90f, 0.46f, 0),

    // 17. Desi Dhol, Beat Drop & Shake Pack (+30)
    DESI_DHOL_PUNCH("desi_dhol_punch", "Desi Dhol Punch", VideoEffectCategory.SHAKE_MOTION, 10, 0.88f, 0.78f, 3),
    DESI_BASS_QUAKE("desi_bass_quake", "Desi Bass Quake", VideoEffectCategory.SHAKE_MOTION, 9, 0.90f, 0.84f, 0),
    CRICKET_SIX_SHAKE("cricket_six_shake", "Cricket Six Shake", VideoEffectCategory.SHAKE_MOTION, 10, 0.92f, 0.82f, 4, 0xFFFACC15L),
    GAMING_CLUTCH_HIT("gaming_clutch_hit", "Clutch Hit Shake", VideoEffectCategory.SHAKE_MOTION, 10, 0.94f, 0.90f, 5, 0xFF00E5FFL),
    BIKE_REV_SHAKE("bike_rev_shake", "Superbike Rev Shake", VideoEffectCategory.SHAKE_MOTION, 9, 0.84f, 0.88f, 1),
    SHAKE_SLOW_HANDHELD("shake_slow_handheld", "Handheld Float", VideoEffectCategory.SHAKE_MOTION, 9, 0.34f, 0.28f, 2),
    SHAKE_MICRO_VLOG("shake_micro_vlog", "Vlog Micro Shake", VideoEffectCategory.SHAKE_MOTION, 9, 0.44f, 0.38f, 3),
    SHAKE_EARTH_QUAKE("shake_earth_quake", "Earthquake Max", VideoEffectCategory.SHAKE_MOTION, 9, 0.96f, 0.92f, 4),
    SHAKE_SNAP_DOWN("shake_snap_down", "Beat Snap Down", VideoEffectCategory.SHAKE_MOTION, 9, 0.80f, 0.72f, 5),
    SHAKE_WHIP_LEFT("shake_whip_left", "Whip Shake Left", VideoEffectCategory.SHAKE_MOTION, 9, 0.82f, 0.76f, 6),
    SHAKE_WHIP_RIGHT("shake_whip_right", "Whip Shake Right", VideoEffectCategory.SHAKE_MOTION, 9, 0.82f, 0.76f, 7),
    BOUNCE_SOFT_BEAT("bounce_soft_beat", "Bounce Soft Beat", VideoEffectCategory.SHAKE_MOTION, 11, 0.52f, 0.48f, 2),
    BOUNCE_HARD_DROP("bounce_hard_drop", "Bounce Hard Drop", VideoEffectCategory.SHAKE_MOTION, 11, 0.90f, 0.82f, 3),
    BOUNCE_HIPHOP_808("bounce_hiphop_808", "808 Hip-Hop Bounce", VideoEffectCategory.SHAKE_MOTION, 11, 0.86f, 0.76f, 4),
    BOUNCE_EDM_JUMP("bounce_edm_jump", "EDM Festival Jump", VideoEffectCategory.SHAKE_MOTION, 11, 0.92f, 0.86f, 5),
    PENDULUM_DREAM("pendulum_dream", "Dream Pendulum", VideoEffectCategory.SHAKE_MOTION, 12, 0.48f, 0.34f, 2),
    PENDULUM_SLOW_MO("pendulum_slow_mo", "Slow-Mo Sway", VideoEffectCategory.SHAKE_MOTION, 12, 0.60f, 0.26f, 3),
    PENDULUM_HYPE("pendulum_hype", "Hype Pendulum", VideoEffectCategory.SHAKE_MOTION, 12, 0.86f, 0.78f, 4),
    PENDULUM_CLUB("pendulum_club", "Club Beat Swing", VideoEffectCategory.SHAKE_MOTION, 12, 0.88f, 0.84f, 5),
    STROBE_NEON_BLUE("strobe_neon_blue", "Neon Blue Strobe", VideoEffectCategory.SHAKE_MOTION, 13, 0.84f, 0.86f, 0, 0xFF38BDF8L),
    STROBE_GOLD_VIP("strobe_gold_vip", "VIP Gold Strobe", VideoEffectCategory.SHAKE_MOTION, 13, 0.82f, 0.80f, 1, 0xFFFACC15L),
    STROBE_PINK_RAVE("strobe_pink_rave", "Rave Pink Strobe", VideoEffectCategory.SHAKE_MOTION, 13, 0.88f, 0.90f, 2, 0xFFEC4899L),
    STROBE_PURPLE_NIGHT("strobe_purple_night", "Purple Night Strobe", VideoEffectCategory.SHAKE_MOTION, 13, 0.86f, 0.84f, 3, 0xFFA855F7L),
    ZOOM_PULSE_TRAP("zoom_pulse_trap", "Trap Zoom Pulse", VideoEffectCategory.SHAKE_MOTION, 14, 0.84f, 0.76f, 3),
    ZOOM_PULSE_PHONK("zoom_pulse_phonk", "Phonk Drift Pulse", VideoEffectCategory.SHAKE_MOTION, 14, 0.92f, 0.86f, 4),
    ZOOM_PULSE_SOFT("zoom_pulse_soft", "Breath Zoom Pulse", VideoEffectCategory.SHAKE_MOTION, 14, 0.46f, 0.34f, 5),
    ZOOM_PULSE_BOLLYWOOD("zoom_pulse_bollywood", "Bollywood Beat Zoom", VideoEffectCategory.SHAKE_MOTION, 14, 0.78f, 0.66f, 6, 0xFFF59E0BL),
    BEAT_STROBE_RED("beat_strobe_red", "Crimson Beat Shots", VideoEffectCategory.SHAKE_MOTION, 10, 0.86f, 0.82f, 6, 0xFFEF4444L),
    BEAT_STROBE_GREEN("beat_strobe_green", "Cyber Beat Shots", VideoEffectCategory.SHAKE_MOTION, 10, 0.84f, 0.80f, 7, 0xFF22C55EL),
    REBOUND_TURBO_HIT("rebound_turbo_hit", "Turbo Rebound Hit", VideoEffectCategory.SHAKE_MOTION, 11, 0.94f, 0.88f, 6),

    // 18. Diwali, Wedding, Glow & Sparkle Pack (+30)
    DIWALI_SPARKLER_GOLD("diwali_sparkler_gold", "Diwali Sparkler", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.86f, 0.58f, 0, 0xFFFACC15L),
    DIWALI_DIYA_GLOW("diwali_diya_glow", "Diya Warm Glow", VideoEffectCategory.LIGHT_SPARKLE, 23, 0.82f, 0.36f, 1, 0xFFF97316L),
    DIWALI_CRACKER_SKY("diwali_cracker_sky", "Skyshot Fireworks", VideoEffectCategory.LIGHT_SPARKLE, 25, 0.90f, 0.72f, 0, 0xFFFDE047L),
    WEDDING_ROYAL_GOLD("wedding_royal_gold", "Royal Wedding Glow", VideoEffectCategory.LIGHT_SPARKLE, 4, 0.78f, 0.32f, 0, 0xFFFDE68AL),
    WEDDING_ROSE_PETAL("wedding_rose_petal", "Rose Blush Bloom", VideoEffectCategory.LIGHT_SPARKLE, 23, 0.76f, 0.38f, 2, 0xFFF43F5EL),
    WEDDING_CHAMPAGNE("wedding_champagne", "Champagne Sparkle", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.80f, 0.46f, 1, 0xFFFEF3C7L),
    HOLI_RAINBOW_SPLASH("holi_rainbow_splash", "Holi Color Leak", VideoEffectCategory.LIGHT_SPARKLE, 72, 0.88f, 0.52f, 2, 0xFFEC4899L),
    HOLI_FEST_PRISM("holi_fest_prism", "Holi Prism Glow", VideoEffectCategory.LIGHT_SPARKLE, 72, 0.86f, 0.48f, 3, 0xFF00E5FFL),
    ANAMORPHIC_AMBER("anamorphic_amber", "Anamorphic Amber", VideoEffectCategory.LIGHT_SPARKLE, 60, 0.82f, 0.42f, 2, 0xFFF59E0BL),
    ANAMORPHIC_RUBY("anamorphic_ruby", "Anamorphic Ruby", VideoEffectCategory.LIGHT_SPARKLE, 60, 0.84f, 0.46f, 3, 0xFFEF4444L),
    ANAMORPHIC_EMERALD("anamorphic_emerald", "Anamorphic Emerald", VideoEffectCategory.LIGHT_SPARKLE, 60, 0.80f, 0.44f, 4, 0xFF10B981L),
    ANAMORPHIC_VIOLET("anamorphic_violet", "Anamorphic Violet", VideoEffectCategory.LIGHT_SPARKLE, 60, 0.82f, 0.48f, 5, 0xFFA855F7L),
    HALATION_35MM_RED("halation_35mm_red", "35mm Red Halation", VideoEffectCategory.LIGHT_SPARKLE, 60, 0.82f, 0.35f, 6, 0xFFEF4444L),
    HALATION_WARM_KODAK("halation_warm_kodak", "Kodak Warm Halation", VideoEffectCategory.LIGHT_SPARKLE, 60, 0.78f, 0.32f, 7, 0xFFF97316L),
    FLARE_SCIFI_BLUE("flare_scifi_blue", "Sci-Fi Blue Flare", VideoEffectCategory.LIGHT_SPARKLE, 23, 0.84f, 0.52f, 5, 0xFF38BDF8L),
    FLARE_GOLDEN_SUN("flare_golden_sun", "Golden Sun Flare", VideoEffectCategory.LIGHT_SPARKLE, 23, 0.86f, 0.40f, 6, 0xFFFACC15L),
    FLARE_SUNSET_ORANGE("flare_sunset_orange", "Sunset Orange Leak", VideoEffectCategory.LIGHT_SPARKLE, 23, 0.82f, 0.38f, 7, 0xFFEA580CL),
    BLOOM_HEAVEN_WHITE("bloom_heaven_white", "Heaven White Bloom", VideoEffectCategory.LIGHT_SPARKLE, 4, 0.86f, 0.35f, 5, 0xFFFFFFFFL),
    BLOOM_CYBER_PINK("bloom_cyber_pink", "Cyber Pink Bloom", VideoEffectCategory.LIGHT_SPARKLE, 4, 0.82f, 0.48f, 6, 0xFFEC4899L),
    BLOOM_NEON_AQUA("bloom_neon_aqua", "Neon Aqua Bloom", VideoEffectCategory.LIGHT_SPARKLE, 4, 0.80f, 0.44f, 7, 0xFF00E5FFL),
    SPARKLE_DIAMOND_ICE("sparkle_diamond_ice", "Diamond Ice Twinkle", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.88f, 0.56f, 2, 0xFFBAE6FDL),
    SPARKLE_ROSE_GOLD("sparkle_rose_gold", "Rose Gold Twinkle", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.84f, 0.52f, 3, 0xFFFDA4AFL),
    SPARKLE_EMERALD_DUST("sparkle_emerald_dust", "Emerald Fairy Dust", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.82f, 0.48f, 4, 0xFF34D399L),
    BOKEH_RUBY_RAIN("bokeh_ruby_rain", "Ruby Bokeh Orbs", VideoEffectCategory.LIGHT_SPARKLE, 72, 0.80f, 0.46f, 4, 0xFFEF4444L),
    BOKEH_SAPPHIRE_RAIN("bokeh_sapphire_rain", "Sapphire Bokeh Orbs", VideoEffectCategory.LIGHT_SPARKLE, 72, 0.80f, 0.44f, 5, 0xFF3B82F6L),
    BOKEH_VIOLET_DREAM("bokeh_violet_dream", "Violet Bokeh Dream", VideoEffectCategory.LIGHT_SPARKLE, 72, 0.82f, 0.42f, 6, 0xFFA855F7L),
    NEON_GLOW_GOLD("neon_glow_gold", "Neon Gold Glow", VideoEffectCategory.LIGHT_SPARKLE, 21, 0.84f, 0.50f, 4, 0xFFFACC15L),
    NEON_GLOW_GREEN("neon_glow_green", "Neon Lime Glow", VideoEffectCategory.LIGHT_SPARKLE, 21, 0.82f, 0.54f, 5, 0xFF22C55EL),
    NEON_GLOW_VIOLET("neon_glow_violet", "Neon Violet Glow", VideoEffectCategory.LIGHT_SPARKLE, 21, 0.86f, 0.56f, 6, 0xFFA855F7L),
    STARLIGHT_COMET("starlight_comet", "Comet Starlight", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.84f, 0.66f, 5, 0xFF38BDF8L),

    // 19. Vintage Cinema, 90s Bollywood & Retro VHS Pack (+28)
    BOLLYWOOD_90S_FILM("bollywood_90s_film", "90s Bollywood Film", VideoEffectCategory.RETRO_FILM, 22, 0.78f, 0.42f, 5, 0xFFF59E0BL),
    SUPER8_HOME_REEL("super8_home_reel", "Super 8 Home Reel", VideoEffectCategory.RETRO_FILM, 22, 0.82f, 0.54f, 6, 0xFFFDE68AL),
    FILM_16MM_DOC("film_16mm_doc", "16mm Documentary", VideoEffectCategory.RETRO_FILM, 22, 0.74f, 0.46f, 7),
    FILM_35MM_FINE("film_35mm_fine", "35mm Fine Grain", VideoEffectCategory.RETRO_FILM, 22, 0.42f, 0.35f, 0),
    FILM_35MM_HEAVY("film_35mm_heavy", "35mm Heavy Grain", VideoEffectCategory.RETRO_FILM, 22, 0.88f, 0.65f, 1),
    VHS_1985_HOME("vhs_1985_home", "VHS 1985 Tape", VideoEffectCategory.RETRO_FILM, 16, 0.80f, 0.58f, 0),
    VHS_1992_TRACK("vhs_1992_track", "VHS 1992 Tracking", VideoEffectCategory.RETRO_FILM, 16, 0.84f, 0.68f, 1),
    VHS_2000_CAM("vhs_2000_cam", "Y2K Handycam", VideoEffectCategory.RETRO_FILM, 16, 0.70f, 0.48f, 2),
    VHS_NEON_NIGHT("vhs_neon_night", "VHS Neon Night", VideoEffectCategory.RETRO_FILM, 16, 0.82f, 0.60f, 3, 0xFFEC4899L),
    VHS_TEAR_HEAVY("vhs_tear_heavy", "Heavy Tracking Tear", VideoEffectCategory.RETRO_FILM, 73, 0.90f, 0.80f, 2, 0xFF38BDF8L),
    VHS_TEAR_SUBTLE("vhs_tear_subtle", "Subtle Tape Drift", VideoEffectCategory.RETRO_FILM, 73, 0.48f, 0.42f, 3),
    CINEMA_BARS_239("cinema_bars_239", "2.39:1 Anamorphic", VideoEffectCategory.RETRO_FILM, 73, 0.92f, 0.20f, 4),
    CINEMA_BARS_200("cinema_bars_200", "2.00:1 Univisium", VideoEffectCategory.RETRO_FILM, 73, 0.68f, 0.20f, 5),
    CRT_ARCADE_80S("crt_arcade_80s", "80s Arcade CRT", VideoEffectCategory.RETRO_FILM, 17, 0.84f, 0.55f, 4, 0xFF00E5FFL),
    CRT_AMBER_TERM("crt_amber_term", "Amber Monitor CRT", VideoEffectCategory.RETRO_FILM, 17, 0.80f, 0.48f, 5, 0xFFF59E0BL),
    CRT_GREEN_PHOS("crt_green_phos", "Green Phosphor CRT", VideoEffectCategory.RETRO_FILM, 17, 0.82f, 0.50f, 6, 0xFF22C55EL),
    CRT_TUBE_DEEP("crt_tube_deep", "Deep Curve Tube", VideoEffectCategory.RETRO_FILM, 63, 0.92f, 0.40f, 6),
    NOISE_ANALOG_SOFT("noise_analog_soft", "Analog Soft Noise", VideoEffectCategory.RETRO_FILM, 20, 0.40f, 0.45f, 4),
    NOISE_BROADCAST("noise_broadcast", "Dead Channel Snow", VideoEffectCategory.RETRO_FILM, 20, 0.92f, 0.88f, 5),
    NOISE_DUST_RETRO("noise_dust_retro", "Retro Tape Static", VideoEffectCategory.RETRO_FILM, 20, 0.72f, 0.60f, 6),
    VAPORWAVE_MIAMI("vaporwave_miami", "Miami 84 Sunset", VideoEffectCategory.RETRO_FILM, 66, 0.86f, 0.46f, 2, 0xFF00E5FFL),
    VAPORWAVE_TOKYO("vaporwave_tokyo", "Tokyo Synthwave", VideoEffectCategory.RETRO_FILM, 66, 0.88f, 0.52f, 3, 0xFFA855F7L),
    VAPORWAVE_RETRO_GOLD("vaporwave_retro_gold", "Retro Chrome Gold", VideoEffectCategory.RETRO_FILM, 66, 0.82f, 0.42f, 4, 0xFFFACC15L),
    IR_TACTICAL_RED("ir_tactical_red", "Tactical Red IR", VideoEffectCategory.RETRO_FILM, 61, 0.86f, 0.50f, 2, 0xFFEF4444L),
    IR_STEALTH_GREEN("ir_stealth_green", "Stealth NVG Green", VideoEffectCategory.RETRO_FILM, 61, 0.88f, 0.48f, 3, 0xFF22C55EL),
    NEG_CYANOTYPE("neg_cyanotype", "Cyanotype Negative", VideoEffectCategory.RETRO_FILM, 27, 0.84f, 0.28f, 4, 0xFF06B6D4L),
    NEG_SOLARIZE("neg_solarize", "Solarize Film", VideoEffectCategory.RETRO_FILM, 27, 0.86f, 0.35f, 5, 0xFFF97316L),
    NEG_SEPIA_ARCHIVE("neg_sepia_archive", "1920s Archive Reel", VideoEffectCategory.RETRO_FILM, 22, 0.86f, 0.40f, 4, 0xFF92400EL),

    // 20. Weather, Monsoon & Atmosphere Pack (+22)
    MONSOON_HEAVY_RAIN("monsoon_heavy_rain", "Monsoon Downpour", VideoEffectCategory.WEATHER_FX, 55, 0.94f, 0.86f, 2, 0xFF7DD3FCL),
    RAIN_DRIZZLE_SOFT("rain_drizzle_soft", "Soft Rain Drizzle", VideoEffectCategory.WEATHER_FX, 55, 0.48f, 0.45f, 3, 0xFFBAE6FDL),
    RAIN_NEON_STREET("rain_neon_street", "Neon Street Rain", VideoEffectCategory.WEATHER_FX, 55, 0.84f, 0.72f, 4, 0xFF00E5FFL),
    RAIN_CINEMA_NIGHT("rain_cinema_night", "Night Cinema Rain", VideoEffectCategory.WEATHER_FX, 55, 0.80f, 0.65f, 5, 0xFF93C5FDL),
    SNOW_BLIZZARD("snow_blizzard", "Heavy Blizzard", VideoEffectCategory.WEATHER_FX, 55, 0.92f, 0.78f, 6, 0xFFFFFFFFL),
    SNOW_WINTER_GENTLE("snow_winter_gentle", "Gentle Snowfall", VideoEffectCategory.WEATHER_FX, 55, 0.52f, 0.30f, 7, 0xFFE2E8F0L),
    FOG_MORNING_MIST("fog_morning_mist", "Morning Mist Fog", VideoEffectCategory.WEATHER_FX, 56, 0.50f, 0.24f, 2, 0xFFF1F5F9L),
    FOG_HORROR_DENSE("fog_horror_dense", "Horror Dense Fog", VideoEffectCategory.WEATHER_FX, 56, 0.90f, 0.38f, 3, 0xFF94A3B8L),
    SMOKE_CONCERT_CYAN("smoke_concert_cyan", "Stage Haze Cyan", VideoEffectCategory.WEATHER_FX, 56, 0.78f, 0.48f, 4, 0xFF00E5FFL),
    SMOKE_CONCERT_PINK("smoke_concert_pink", "Stage Haze Pink", VideoEffectCategory.WEATHER_FX, 56, 0.78f, 0.50f, 5, 0xFFEC4899L),
    SMOKE_GOLDEN_SUN("smoke_golden_sun", "Golden Haze Smoke", VideoEffectCategory.WEATHER_FX, 56, 0.74f, 0.40f, 6, 0xFFFDE68AL),
    SMOKE_CRIMSON_DRAMA("smoke_crimson_drama", "Crimson Battle Fog", VideoEffectCategory.WEATHER_FX, 56, 0.82f, 0.54f, 7, 0xFFEF4444L),
    MIRAGE_SAHARA_HEAT("mirage_sahara_heat", "Sahara Heat Wave", VideoEffectCategory.WEATHER_FX, 71, 0.88f, 0.72f, 2, 0xFFF97316L),
    MIRAGE_SUBTLE_WARM("mirage_subtle_warm", "Subtle Heat Haze", VideoEffectCategory.WEATHER_FX, 71, 0.48f, 0.42f, 3, 0xFFFBBF24L),
    MIRAGE_LAVA_SHIMMER("mirage_lava_shimmer", "Lava Heat Shimmer", VideoEffectCategory.WEATHER_FX, 71, 0.92f, 0.80f, 4, 0xFFEF4444L),
    DUST_CINEMA_GOLD("dust_cinema_gold", "Cinema Gold Dust", VideoEffectCategory.WEATHER_FX, 25, 0.68f, 0.32f, 5, 0xFFFACC15L),
    DUST_SUNBEAM_MOTE("dust_sunbeam_mote", "Sunbeam Motes", VideoEffectCategory.WEATHER_FX, 25, 0.58f, 0.28f, 6, 0xFFFEF3C7L),
    DUST_STORM_AMBER("dust_storm_amber", "Desert Dust Storm", VideoEffectCategory.WEATHER_FX, 56, 0.86f, 0.72f, 0, 0xFFD97706L),
    EMBER_RISE_ORANGE("ember_rise_orange", "Rising Fire Embers", VideoEffectCategory.WEATHER_FX, 25, 0.82f, 0.62f, 7, 0xFFF97316L),
    EMBER_RISE_GOLD("ember_rise_gold", "Golden Spark Embers", VideoEffectCategory.WEATHER_FX, 25, 0.78f, 0.54f, 1, 0xFFFACC15L),
    ASH_DRIFT_DARK("ash_drift_dark", "Volcanic Ash Drift", VideoEffectCategory.WEATHER_FX, 25, 0.74f, 0.36f, 2, 0xFFCBD5E1L),
    AURORA_MIST_GREEN("aurora_mist_green", "Aurora Borealis Mist", VideoEffectCategory.WEATHER_FX, 56, 0.76f, 0.40f, 1, 0xFF34D399L),

    // 21. Pro Glitch, Cyberpunk & Distortion Pack (+30)
    GLITCH_PHONK_CYAN("glitch_phonk_cyan", "Phonk Cyan Glitch", VideoEffectCategory.GLITCH_CYBER, 15, 0.88f, 0.82f, 6, 0xFF00E5FFL),
    GLITCH_PHONK_RED("glitch_phonk_red", "Phonk Red Glitch", VideoEffectCategory.GLITCH_CYBER, 15, 0.90f, 0.84f, 7, 0xFFEF4444L),
    GLITCH_MICRO_SNAP("glitch_micro_snap", "Micro Snap Glitch", VideoEffectCategory.GLITCH_CYBER, 15, 0.48f, 0.58f, 0),
    ANALOG_GLITCH_VHS("analog_glitch_vhs", "Analog Tape Tear", VideoEffectCategory.GLITCH_CYBER, 67, 0.86f, 0.72f, 1, 0xFFF59E0BL),
    ANALOG_GLITCH_PINK("analog_glitch_pink", "Analog Neon Tear", VideoEffectCategory.GLITCH_CYBER, 67, 0.88f, 0.76f, 2, 0xFFEC4899L),
    ANALOG_GLITCH_RED("analog_glitch_red", "Analog Error Red", VideoEffectCategory.GLITCH_CYBER, 67, 0.90f, 0.82f, 3, 0xFFEF4444L),
    CYBER_LASER_CYAN("cyber_laser_cyan", "Laser Grid Cyan", VideoEffectCategory.GLITCH_CYBER, 68, 0.86f, 0.66f, 1, 0xFF00E5FFL),
    CYBER_LASER_GOLD("cyber_laser_gold", "Laser Grid Gold", VideoEffectCategory.GLITCH_CYBER, 68, 0.84f, 0.62f, 2, 0xFFFACC15L),
    CYBER_LASER_GREEN("cyber_laser_green", "Laser Grid Matrix", VideoEffectCategory.GLITCH_CYBER, 68, 0.86f, 0.68f, 3, 0xFF22C55EL),
    CYBER_LASER_VIOLET("cyber_laser_violet", "Laser Grid Violet", VideoEffectCategory.GLITCH_CYBER, 68, 0.88f, 0.70f, 4, 0xFFA855F7L),
    DATAMOSH_HEAVY("datamosh_heavy", "Datamosh Extreme", VideoEffectCategory.GLITCH_CYBER, 70, 0.94f, 0.82f, 2, 0xFF00E5FFL),
    DATAMOSH_SUBTLE("datamosh_subtle", "Datamosh Soft Flow", VideoEffectCategory.GLITCH_CYBER, 70, 0.56f, 0.48f, 3, 0xFFA855F7L),
    PIXEL_SORT_CYAN("pixel_sort_cyan", "Pixel Sort Cyan", VideoEffectCategory.GLITCH_CYBER, 70, 0.84f, 0.60f, 4, 0xFF00E5FFL),
    PIXEL_SORT_GOLD("pixel_sort_gold", "Pixel Sort Gold", VideoEffectCategory.GLITCH_CYBER, 70, 0.82f, 0.58f, 5, 0xFFFACC15L),
    PIXEL_SORT_RED("pixel_sort_red", "Pixel Sort Crimson", VideoEffectCategory.GLITCH_CYBER, 70, 0.86f, 0.66f, 6, 0xFFEF4444L),
    MATRIX_RAIN_CYAN("matrix_rain_cyan", "Cyber Code Cyan", VideoEffectCategory.GLITCH_CYBER, 62, 0.82f, 0.70f, 3, 0xFF00E5FFL),
    MATRIX_RAIN_GOLD("matrix_rain_gold", "Cyber Code Gold", VideoEffectCategory.GLITCH_CYBER, 62, 0.80f, 0.68f, 4, 0xFFFACC15L),
    ASCII_AMBER_HACK("ascii_amber_hack", "ASCII Hacker Amber", VideoEffectCategory.GLITCH_CYBER, 62, 0.84f, 0.52f, 5, 0xFFF59E0BL),
    ASCII_CYAN_DECK("ascii_cyan_deck", "ASCII Deck Cyan", VideoEffectCategory.GLITCH_CYBER, 62, 0.84f, 0.54f, 6, 0xFF00E5FFL),
    PIXEL_MELT_GOLD("pixel_melt_gold", "Liquid Gold Melt", VideoEffectCategory.GLITCH_CYBER, 63, 0.82f, 0.56f, 7, 0xFFFACC15L),
    PIXEL_MELT_CYAN("pixel_melt_cyan", "Liquid Neon Melt", VideoEffectCategory.GLITCH_CYBER, 63, 0.84f, 0.60f, 0, 0xFF00E5FFL),
    THERMAL_ARCTIC("thermal_arctic", "Thermal Arctic Scan", VideoEffectCategory.GLITCH_CYBER, 61, 0.86f, 0.52f, 4, 0xFF38BDF8L),
    THERMAL_MAGMA("thermal_magma", "Thermal Magma Core", VideoEffectCategory.GLITCH_CYBER, 61, 0.90f, 0.58f, 5, 0xFFEF4444L),
    RIPPLE_BASS_SHOCK("ripple_bass_shock", "Bass Shock Ripple", VideoEffectCategory.GLITCH_CYBER, 57, 0.86f, 0.74f, 4),
    RIPPLE_HEAT_WAVE("ripple_heat_wave", "Dream Wave Ripple", VideoEffectCategory.GLITCH_CYBER, 57, 0.62f, 0.40f, 5),
    SWIRL_WARP_HARD("swirl_warp_hard", "Vortex Swirl Hard", VideoEffectCategory.GLITCH_CYBER, 57, 0.90f, 0.68f, 6),
    SWIRL_WARP_SOFT("swirl_warp_soft", "Vortex Swirl Soft", VideoEffectCategory.GLITCH_CYBER, 57, 0.48f, 0.36f, 7),
    MOSAIC_PIXEL_8BIT("mosaic_pixel_8bit", "Retro 8-Bit Mosaic", VideoEffectCategory.GLITCH_CYBER, 19, 0.84f, 0.30f, 3),
    MOSAIC_CENSOR_PRO("mosaic_censor_pro", "Heavy Block Censor", VideoEffectCategory.GLITCH_CYBER, 19, 0.92f, 0.20f, 4),
    RGB_SPLIT_TURBO("rgb_split_turbo", "RGB Split Turbo", VideoEffectCategory.GLITCH_CYBER, 18, 0.90f, 0.78f, 2),

    // 22. Split Screen, Prism & Kaleidoscope Pack (+18)
    KALEIDO_MANDALA("kaleido_mandala", "Mandala Prism", VideoEffectCategory.SPLIT_MIRROR, 33, 0.84f, 0.42f, 2),
    KALEIDO_DIAMOND("kaleido_diamond", "Diamond Kaleido", VideoEffectCategory.SPLIT_MIRROR, 33, 0.88f, 0.56f, 3),
    KALEIDO_CYBER_SPIN("kaleido_cyber_spin", "Cyber Spin Kaleido", VideoEffectCategory.SPLIT_MIRROR, 33, 0.92f, 0.72f, 4, 0xFF00E5FFL),
    KALEIDO_SLOW_DREAM("kaleido_slow_dream", "Dream Slow Kaleido", VideoEffectCategory.SPLIT_MIRROR, 33, 0.68f, 0.28f, 5),
    PRISM_HEX_GOLD("prism_hex_gold", "6-Way Prism Gold", VideoEffectCategory.SPLIT_MIRROR, 64, 0.80f, 0.48f, 1, 0xFFFACC15L),
    PRISM_HEX_PINK("prism_hex_pink", "6-Way Prism Pink", VideoEffectCategory.SPLIT_MIRROR, 64, 0.82f, 0.54f, 2, 0xFFEC4899L),
    PRISM_HEX_TURBO("prism_hex_turbo", "6-Way Prism Spin", VideoEffectCategory.SPLIT_MIRROR, 64, 0.88f, 0.72f, 3, 0xFF00E5FFL),
    MIRROR_VERTICAL_INV("mirror_vertical_inv", "Mirror Vertical", VideoEffectCategory.SPLIT_MIRROR, 32, 0.78f, 0.40f, 1),
    MIRROR_QUAD_REFLECT("mirror_quad_reflect", "Quad Reflection", VideoEffectCategory.SPLIT_MIRROR, 32, 0.84f, 0.45f, 2),
    MIRROR_PULSE_BEAT("mirror_pulse_beat", "Beat Mirror Flip", VideoEffectCategory.SPLIT_MIRROR, 32, 0.86f, 0.72f, 3),
    SPLIT_2_DUAL_PRO("split_2_dual_pro", "2-Split Cinema", VideoEffectCategory.SPLIT_MIRROR, 28, 0.84f, 0.35f, 1),
    SPLIT_2_MIRROR_V("split_2_mirror_v", "2-Split Twin Cam", VideoEffectCategory.SPLIT_MIRROR, 28, 0.90f, 0.45f, 2),
    SPLIT_3_TRIPLE_PRO("split_3_triple_pro", "3-Split Reel Stack", VideoEffectCategory.SPLIT_MIRROR, 29, 0.86f, 0.40f, 1),
    SPLIT_3_PANORAMA("split_3_panorama", "3-Split Panorama", VideoEffectCategory.SPLIT_MIRROR, 29, 0.80f, 0.30f, 2),
    SPLIT_4_CLUB_GRID("split_4_club_grid", "4-Screen Club Cam", VideoEffectCategory.SPLIT_MIRROR, 30, 0.88f, 0.55f, 1),
    SPLIT_4_RETRO_WALL("split_4_retro_wall", "4-Screen CCTV Wall", VideoEffectCategory.SPLIT_MIRROR, 30, 0.82f, 0.40f, 2),
    SPLIT_9_MATRIX_WALL("split_9_matrix_wall", "9-Screen Matrix", VideoEffectCategory.SPLIT_MIRROR, 31, 0.88f, 0.50f, 1),
    SPLIT_9_MEGA_GRID("split_9_mega_grid", "9-Screen Pop Grid", VideoEffectCategory.SPLIT_MIRROR, 31, 0.92f, 0.62f, 2),

    // 23. Comic, Anime, Painting & Art Pack (+24)
    COMIC_MARVEL_INK("comic_marvel_ink", "Superhero Ink", VideoEffectCategory.PHOTO_EFFECTS, 26, 0.88f, 0.30f, 7),
    ANIME_SHONEN_POP("anime_shonen_pop", "Shonen Anime Pop", VideoEffectCategory.PHOTO_EFFECTS, 26, 0.86f, 0.40f, 0),
    SKETCH_CHARCOAL("sketch_charcoal", "Charcoal Sketch", VideoEffectCategory.PHOTO_EFFECTS, 46, 0.90f, 0.22f, 3),
    SKETCH_BLUE_PEN("sketch_blue_pen", "Blue Ballpen Sketch", VideoEffectCategory.PHOTO_EFFECTS, 46, 0.84f, 0.24f, 4, 0xFF38BDF8L),
    SKETCH_GOLD_FOIL("sketch_gold_foil", "Gold Foil Sketch", VideoEffectCategory.PHOTO_EFFECTS, 46, 0.86f, 0.26f, 5, 0xFFFACC15L),
    OIL_PAINT_IMPRESS("oil_paint_impress", "Impressionist Oil", VideoEffectCategory.PHOTO_EFFECTS, 47, 0.86f, 0.24f, 1),
    OIL_PAINT_DARK("oil_paint_dark", "Renaissance Oil", VideoEffectCategory.PHOTO_EFFECTS, 47, 0.90f, 0.20f, 2),
    OIL_PAINT_PASTEL("oil_paint_pastel", "Pastel Canvas", VideoEffectCategory.PHOTO_EFFECTS, 47, 0.72f, 0.26f, 3),
    DUOTONE_CRIMSON("duotone_crimson", "Crimson Editorial", VideoEffectCategory.PHOTO_EFFECTS, 50, 0.84f, 0.28f, 1, 0xFFEF4444L),
    DUOTONE_EMERALD("duotone_emerald", "Emerald Editorial", VideoEffectCategory.PHOTO_EFFECTS, 50, 0.84f, 0.28f, 2, 0xFF10B981L),
    DUOTONE_VIOLET("duotone_violet", "Violet Editorial", VideoEffectCategory.PHOTO_EFFECTS, 50, 0.84f, 0.28f, 3, 0xFFA855F7L),
    DUOTONE_CYAN_GOLD("duotone_cyan_gold", "Cyan Gold Poster", VideoEffectCategory.PHOTO_EFFECTS, 66, 0.86f, 0.34f, 5, 0xFF00E5FFL),
    DUOTONE_PLATINUM("duotone_platinum", "Platinum Luxury", VideoEffectCategory.PHOTO_EFFECTS, 66, 0.82f, 0.30f, 6, 0xFFE2E8F0L),
    CHROME_LIQUID_GOLD("chrome_liquid_gold", "Liquid Gold Chrome", VideoEffectCategory.PHOTO_EFFECTS, 71, 0.84f, 0.48f, 5, 0xFFFACC15L),
    CHROME_LIQUID_ROSE("chrome_liquid_rose", "Liquid Rose Chrome", VideoEffectCategory.PHOTO_EFFECTS, 71, 0.84f, 0.50f, 6, 0xFFF43F5EL),
    CHROME_CYBER_SLV("chrome_cyber_slv", "Cyber Mercury", VideoEffectCategory.PHOTO_EFFECTS, 71, 0.88f, 0.56f, 7, 0xFFBAE6FDL),
    BLUEPRINT_DARK_PRO("blueprint_dark_pro", "Architect CAD", VideoEffectCategory.PHOTO_EFFECTS, 62, 0.88f, 0.38f, 7, 0xFF38BDF8L),
    POLAROID_VINTAGE("polaroid_vintage", "Polaroid 90s Fade", VideoEffectCategory.PHOTO_EFFECTS, 48, 0.88f, 0.22f, 1),
    POLAROID_WARM("polaroid_warm", "Polaroid Warm Cream", VideoEffectCategory.PHOTO_EFFECTS, 48, 0.82f, 0.20f, 2),
    POP_ART_NEON("pop_art_neon", "Warhol Neon Pop", VideoEffectCategory.PHOTO_EFFECTS, 49, 0.90f, 0.38f, 1, 0xFFEC4899L),
    POP_ART_RETRO("pop_art_retro", "Retro Poster Pop", VideoEffectCategory.PHOTO_EFFECTS, 49, 0.86f, 0.32f, 2, 0xFFFACC15L),
    ZOOM_3D_PHOTO_PRO("zoom_3d_photo_pro", "3D Photo Ken Burns", VideoEffectCategory.PHOTO_EFFECTS, 44, 0.82f, 0.46f, 1),
    PARALLAX_DEPTH_MAX("parallax_depth_max", "Parallax Deep 3D", VideoEffectCategory.PHOTO_EFFECTS, 45, 0.84f, 0.52f, 1),
    DREAM_HALO_PEACH("dream_halo_peach", "Dreamy Peach Soft", VideoEffectCategory.PHOTO_EFFECTS, 51, 0.76f, 0.38f, 1, 0xFFFDA4AFL),

    // 24. Body Aura, Superpower & Esports Pack (+24)
    AURA_SUPER_GOLD("aura_super_gold", "Super Saiyan Gold", VideoEffectCategory.BODY_EFFECTS, 39, 0.90f, 0.78f, 3, 0xFFFACC15L),
    AURA_BLUE_FLAME("aura_blue_flame", "Blue Plasma Aura", VideoEffectCategory.BODY_EFFECTS, 39, 0.88f, 0.76f, 4, 0xFF38BDF8L),
    AURA_CRIMSON_RAGE("aura_crimson_rage", "Crimson Rage Aura", VideoEffectCategory.BODY_EFFECTS, 39, 0.90f, 0.82f, 5, 0xFFEF4444L),
    AURA_PURPLE_VOID("aura_purple_void", "Void Shadow Aura", VideoEffectCategory.BODY_EFFECTS, 40, 0.86f, 0.68f, 3, 0xFFA855F7L),
    AURA_EMERALD_BEAST("aura_emerald_beast", "Emerald Beast Aura", VideoEffectCategory.BODY_EFFECTS, 40, 0.84f, 0.66f, 4, 0xFF22C55EL),
    OUTLINE_NEON_PINK("outline_neon_pink", "Outline Neon Pink", VideoEffectCategory.BODY_EFFECTS, 37, 0.86f, 0.58f, 3, 0xFFEC4899L),
    OUTLINE_NEON_GOLD("outline_neon_gold", "Outline Neon Gold", VideoEffectCategory.BODY_EFFECTS, 37, 0.86f, 0.56f, 4, 0xFFFACC15L),
    OUTLINE_NEON_GREEN("outline_neon_green", "Outline Neon Lime", VideoEffectCategory.BODY_EFFECTS, 37, 0.84f, 0.60f, 5, 0xFF22C55EL),
    OUTLINE_FLASH_WHITE("outline_flash_white", "Outline Flash White", VideoEffectCategory.BODY_EFFECTS, 37, 0.88f, 0.76f, 6, 0xFFFFFFFFL),
    CLONE_TRIPLE_CYBER("clone_triple_cyber", "Triple Cyber Clone", VideoEffectCategory.BODY_EFFECTS, 38, 0.82f, 0.58f, 2, 0xFF00E5FFL),
    CLONE_TRAIL_GOLD("clone_trail_gold", "Gold Echo Clone", VideoEffectCategory.BODY_EFFECTS, 38, 0.78f, 0.52f, 3, 0xFFFACC15L),
    ELECTRIC_ARC_PURPLE("electric_arc_purple", "Purple Storm Bolt", VideoEffectCategory.BODY_EFFECTS, 36, 0.88f, 0.80f, 4, 0xFFA855F7L),
    ELECTRIC_ARC_GOLD("electric_arc_gold", "Gold Zeus Bolt", VideoEffectCategory.BODY_EFFECTS, 36, 0.88f, 0.78f, 5, 0xFFFACC15L),
    ELECTRIC_ARC_RED("electric_arc_red", "Red Overdrive Bolt", VideoEffectCategory.BODY_EFFECTS, 36, 0.90f, 0.84f, 6, 0xFFEF4444L),
    LASER_SCAN_RED("laser_scan_red", "Terminator Scan", VideoEffectCategory.BODY_EFFECTS, 42, 0.86f, 0.66f, 2, 0xFFEF4444L),
    LASER_SCAN_GOLD("laser_scan_gold", "Gold Tech Scan", VideoEffectCategory.BODY_EFFECTS, 42, 0.82f, 0.62f, 3, 0xFFFACC15L),
    LASER_SCAN_GREEN("laser_scan_green", "Bio Matrix Scan", VideoEffectCategory.BODY_EFFECTS, 42, 0.84f, 0.64f, 4, 0xFF22C55EL),
    SILHOUETTE_GLITCH_C("silhouette_glitch_c", "Cyan Body Glitch", VideoEffectCategory.BODY_EFFECTS, 41, 0.84f, 0.78f, 2, 0xFF00E5FFL),
    SILHOUETTE_GLITCH_R("silhouette_glitch_r", "Crimson Body Glitch", VideoEffectCategory.BODY_EFFECTS, 41, 0.86f, 0.82f, 3, 0xFFEF4444L),
    WINGS_ANGEL_GOLD("wings_angel_gold", "Golden Angel Wings", VideoEffectCategory.BODY_EFFECTS, 43, 0.86f, 0.52f, 3, 0xFFFACC15L),
    WINGS_NEON_CYBER("wings_neon_cyber", "Cyber Neon Wings", VideoEffectCategory.BODY_EFFECTS, 43, 0.88f, 0.58f, 4, 0xFF00E5FFL),
    XRAY_EDGE_PINK("xray_edge_pink", "X-Ray Edge Pink", VideoEffectCategory.BODY_EFFECTS, 74, 0.86f, 0.58f, 6, 0xFFEC4899L),
    XRAY_EDGE_GOLD("xray_edge_gold", "X-Ray Edge Gold", VideoEffectCategory.BODY_EFFECTS, 74, 0.84f, 0.54f, 7, 0xFFFACC15L),
    GHOST_SHADOW_RED("ghost_shadow_red", "Red Phantom Ghost", VideoEffectCategory.BODY_EFFECTS, 34, 0.82f, 0.56f, 7, 0xFFEF4444L),

    // 25. 4D Spatial, Depth & Time Warp Pack (+16)
    FOUR_D_ECHO_GOLD("four_d_echo_gold", "4D Gold Time Echo", VideoEffectCategory.FOUR_D_FX, 59, 0.84f, 0.56f, 4, 0xFFFACC15L),
    FOUR_D_ECHO_CRIMSON("four_d_echo_crimson", "4D Crimson Echo", VideoEffectCategory.FOUR_D_FX, 59, 0.86f, 0.60f, 5, 0xFFEF4444L),
    FOUR_D_ECHO_EMERALD("four_d_echo_emerald", "4D Emerald Echo", VideoEffectCategory.FOUR_D_FX, 59, 0.82f, 0.54f, 6, 0xFF10B981L),
    FOUR_D_SEISMIC_BASS("four_d_seismic_bass", "4D Subwoofer Wave", VideoEffectCategory.FOUR_D_FX, 59, 0.90f, 0.78f, 7, 0xFFEC4899L),
    FOUR_D_PARALLAX_PRO("four_d_parallax_pro", "4D Cinema Parallax", VideoEffectCategory.FOUR_D_FX, 59, 0.84f, 0.48f, 0, 0xFF38BDF8L),
    FOUR_D_MATRIX_CYAN("four_d_matrix_cyan", "4D Cyber Matrix", VideoEffectCategory.FOUR_D_FX, 59, 0.86f, 0.64f, 1, 0xFF00E5FFL),
    FOUR_D_MATRIX_GOLD("four_d_matrix_gold", "4D Luxury Matrix", VideoEffectCategory.FOUR_D_FX, 59, 0.84f, 0.58f, 2, 0xFFFACC15L),
    FOUR_D_PULSE_TUNNEL("four_d_pulse_tunnel", "4D Warp Tunnel", VideoEffectCategory.FOUR_D_FX, 63, 0.88f, 0.70f, 2, 0xFFA855F7L),
    FOUR_D_QUANTUM_BLUR("four_d_quantum_blur", "4D Quantum Drift", VideoEffectCategory.FOUR_D_FX, 59, 0.80f, 0.66f, 3, 0xFF00E5FFL),
    FOUR_D_DEPTH_SHARP("four_d_depth_sharp", "4D Crisp Depth", VideoEffectCategory.FOUR_D_FX, 45, 0.86f, 0.44f, 2, 0xFF7DD3FCL),
    FOUR_D_ZOOM_DRIFT("four_d_zoom_drift", "4D Hero Zoom Drift", VideoEffectCategory.FOUR_D_FX, 44, 0.84f, 0.52f, 2, 0xFFFACC15L),
    FOUR_D_HOLO_PINK("four_d_holo_pink", "4D Holo Pink", VideoEffectCategory.FOUR_D_FX, 59, 0.86f, 0.62f, 4, 0xFFEC4899L),
    FOUR_D_HOLO_GREEN("four_d_holo_green", "4D Holo Green", VideoEffectCategory.FOUR_D_FX, 59, 0.84f, 0.60f, 5, 0xFF22C55EL),
    FOUR_D_WAVE_RIPPLE("four_d_wave_ripple", "4D Gravity Wave", VideoEffectCategory.FOUR_D_FX, 57, 0.86f, 0.66f, 0, 0xFF38BDF8L),
    FOUR_D_PRISM_SHIFT("four_d_prism_shift", "4D Prism Shift", VideoEffectCategory.FOUR_D_FX, 64, 0.84f, 0.58f, 4, 0xFFA855F7L),
    FOUR_D_HYPER_SHOUT("four_d_hyper_shout", "4D Hyper Impact", VideoEffectCategory.FOUR_D_FX, 59, 0.94f, 0.84f, 6, 0xFFFFFFFFL),

    // 26. Creator Signature & Viral Reel Pack (+14)
    REEL_INTRO_HOOK("reel_intro_hook", "Viral Hook Flash", VideoEffectCategory.DYNAMIC, 13, 0.88f, 0.72f, 7, 0xFFFACC15L),
    REEL_SLOWMO_DREAM("reel_slowmo_dream", "Dreamy Slow-Mo", VideoEffectCategory.BLUR_LENS, 4, 0.70f, 0.30f, 1, 0xFFFFF1F2L),
    REEL_CRISP_PORTRAIT("reel_crisp_portrait", "Crisp Portrait HD", VideoEffectCategory.BLUR_LENS, 53, 0.78f, 0.20f, 4),
    REEL_BG_BOKEH_SOFT("reel_bg_bokeh_soft", "DSLR Portrait Glow", VideoEffectCategory.BLUR_LENS, 7, 0.76f, 0.30f, 7),
    REEL_GYM_CONTRAST("reel_gym_contrast", "Gym Beast HDR", VideoEffectCategory.BLUR_LENS, 53, 0.94f, 0.28f, 5),
    REEL_TRAVEL_WARM("reel_travel_warm", "Travel Sunset Leak", VideoEffectCategory.LIGHT_SPARKLE, 23, 0.78f, 0.36f, 0, 0xFFF97316L),
    REEL_CAR_EDIT_PHONK("reel_car_edit_phonk", "Car Edit Phonk", VideoEffectCategory.SHAKE_MOTION, 10, 0.92f, 0.86f, 0, 0xFF00E5FFL),
    REEL_FOOD_VIBRANT("reel_food_vibrant", "Foodie Warm Glow", VideoEffectCategory.LIGHT_SPARKLE, 4, 0.66f, 0.30f, 2, 0xFFFDE047L),
    REEL_FASHION_FLASH("reel_fashion_flash", "Runway Flash Cut", VideoEffectCategory.DYNAMIC, 13, 0.82f, 0.68f, 5, 0xFFFFFFFFL),
    REEL_TECH_REVIEW("reel_tech_review", "Tech Cyan Edge", VideoEffectCategory.GLITCH_CYBER, 21, 0.72f, 0.44f, 7, 0xFF00E5FFL),
    REEL_PODCAST_CLEAN("reel_podcast_clean", "Podcast Crisp Light", VideoEffectCategory.BLUR_LENS, 53, 0.68f, 0.18f, 6),
    REEL_SAD_SHAYARI("reel_sad_shayari", "Shayari Rain Mood", VideoEffectCategory.WEATHER_FX, 55, 0.72f, 0.42f, 1, 0xFF93C5FDL),
    REEL_MOTIVATION_GRD("reel_motivation_grd", "Motivation 2.35", VideoEffectCategory.RETRO_FILM, 73, 0.88f, 0.25f, 6),
    REEL_FESTIVAL_GLOW("reel_festival_glow", "Festival Sparkle", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.88f, 0.60f, 7, 0xFFFACC15L),

    // 27. Extra Ultra-Tuned Shader Variants (+30 to cross 520!)
    ULTRA_GLOW_ROSE("ultra_glow_rose", "Velvet Rose Glow", VideoEffectCategory.LIGHT_SPARKLE, 4, 0.74f, 0.36f, 0, 0xFFF43F5EL),
    ULTRA_GLOW_AMBER("ultra_glow_amber", "Golden Hour Halo", VideoEffectCategory.LIGHT_SPARKLE, 4, 0.78f, 0.34f, 1, 0xFFF59E0BL),
    ULTRA_PRISM_RUBY("ultra_prism_ruby", "Ruby Prism Split", VideoEffectCategory.GLITCH_CYBER, 5, 0.80f, 0.56f, 6, 0xFFEF4444L),
    ULTRA_PRISM_AQUA("ultra_prism_aqua", "Aqua Prism Split", VideoEffectCategory.GLITCH_CYBER, 5, 0.80f, 0.54f, 7, 0xFF06B6D4L),
    ULTRA_BLUR_ZOOM_IN("ultra_blur_zoom_in", "Zoom Punch Blur", VideoEffectCategory.BLUR_LENS, 3, 0.78f, 0.64f, 5),
    ULTRA_BLUR_ZOOM_OUT("ultra_blur_zoom_out", "Zoom Pull Blur", VideoEffectCategory.BLUR_LENS, 3, 0.76f, 0.60f, 6),
    ULTRA_MOTION_DIAG("ultra_motion_diag", "Diagonal Speed Blur", VideoEffectCategory.BLUR_LENS, 2, 0.84f, 0.78f, 4),
    ULTRA_MOTION_SOFT("ultra_motion_soft", "Smooth Pan Blur", VideoEffectCategory.BLUR_LENS, 2, 0.56f, 0.44f, 5),
    ULTRA_VHS_PURPLE("ultra_vhs_purple", "VHS Synth Purple", VideoEffectCategory.RETRO_FILM, 16, 0.80f, 0.58f, 4, 0xFFA855F7L),
    ULTRA_VHS_GOLD("ultra_vhs_gold", "VHS Vintage Gold", VideoEffectCategory.RETRO_FILM, 16, 0.76f, 0.50f, 5, 0xFFFACC15L),
    ULTRA_SCAN_PINK("ultra_scan_pink", "Scanline Neon Pink", VideoEffectCategory.RETRO_FILM, 17, 0.78f, 0.54f, 7, 0xFFEC4899L),
    ULTRA_SCAN_WHITE("ultra_scan_white", "Broadcast Scanline", VideoEffectCategory.RETRO_FILM, 17, 0.66f, 0.46f, 0, 0xFFFFFFFFL),
    ULTRA_GLITCH_WAVE("ultra_glitch_wave", "Wave Tear Glitch", VideoEffectCategory.GLITCH_CYBER, 15, 0.84f, 0.74f, 1, 0xFF38BDF8L),
    ULTRA_GLITCH_BLOCK("ultra_glitch_block", "Block Error Glitch", VideoEffectCategory.GLITCH_CYBER, 15, 0.86f, 0.78f, 2, 0xFF22C55EL),
    ULTRA_NOISE_RAIN("ultra_noise_rain", "Static Rain Noise", VideoEffectCategory.RETRO_FILM, 20, 0.76f, 0.72f, 7),
    ULTRA_NOISE_CYBER("ultra_noise_cyber", "Cyber Snow Static", VideoEffectCategory.RETRO_FILM, 20, 0.82f, 0.80f, 0, 0xFF00E5FFL),
    ULTRA_EDGE_GOLD("ultra_edge_gold", "Golden Neon Edge", VideoEffectCategory.BODY_EFFECTS, 21, 0.84f, 0.52f, 0, 0xFFFACC15L),
    ULTRA_EDGE_CRIMSON("ultra_edge_crimson", "Crimson Neon Edge", VideoEffectCategory.BODY_EFFECTS, 21, 0.86f, 0.56f, 1, 0xFFEF4444L),
    ULTRA_SPARK_CYAN("ultra_spark_cyan", "Electric Sparkles", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.84f, 0.68f, 6, 0xFF00E5FFL),
    ULTRA_SPARK_RUBY("ultra_spark_ruby", "Ruby Glitter Burst", VideoEffectCategory.LIGHT_SPARKLE, 24, 0.84f, 0.64f, 7, 0xFFEF4444L),
    ULTRA_RAIN_GOLD("ultra_rain_gold", "Golden Glitter Rain", VideoEffectCategory.WEATHER_FX, 25, 0.82f, 0.58f, 3, 0xFFFACC15L),
    ULTRA_RAIN_CYAN("ultra_rain_cyan", "Neon Drop Rain", VideoEffectCategory.WEATHER_FX, 55, 0.84f, 0.74f, 0, 0xFF00E5FFL),
    ULTRA_SMOKE_GOLD("ultra_smoke_gold", "Royal Incense Mist", VideoEffectCategory.WEATHER_FX, 56, 0.74f, 0.34f, 2, 0xFFFDE68AL),
    ULTRA_SMOKE_VIOLET("ultra_smoke_violet", "Mystic Violet Fog", VideoEffectCategory.WEATHER_FX, 56, 0.80f, 0.44f, 3, 0xFFA855F7L),
    ULTRA_BUTTERFLY_GLD("ultra_butterfly_gld", "Gold Butterfly Drift", VideoEffectCategory.LIGHT_SPARKLE, 58, 0.80f, 0.52f, 2, 0xFFFACC15L),
    ULTRA_BUTTERFLY_PNK("ultra_butterfly_pnk", "Pink Butterfly Aura", VideoEffectCategory.LIGHT_SPARKLE, 58, 0.82f, 0.56f, 3, 0xFFEC4899L),
    ULTRA_SHATTER_CYBER("ultra_shatter_cyber", "Cyber Shard Echo", VideoEffectCategory.FOUR_D_FX, 59, 0.88f, 0.68f, 7, 0xFF00E5FFL),
    ULTRA_SHOCK_GOLD("ultra_shock_gold", "Shockwave Gold Ring", VideoEffectCategory.BODY_EFFECTS, 40, 0.88f, 0.74f, 5, 0xFFFACC15L),
    ULTRA_SHOCK_CRIMSON("ultra_shock_crimson", "Shockwave Red Ring", VideoEffectCategory.BODY_EFFECTS, 40, 0.90f, 0.78f, 6, 0xFFEF4444L),
    ULTRA_AURA_SILVER("ultra_aura_silver", "Ultra Instinct Silver", VideoEffectCategory.BODY_EFFECTS, 40, 0.92f, 0.80f, 7, 0xFFE2E8F0L)
}

data class EffectKeyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val intensity: Float = 0.72f,
    val speed: Float = 0.50f,
    val frequency: Float = 0.50f,
    val radius: Float = 0.50f,
    val mix: Float = 1.0f
)

data class VideoEffectClip(
    val id: String = UUID.randomUUID().toString(),
    val orderIndex: Int = 0,
    val type: VideoEffectType,
    val startTimeMs: Long = 0L,
    val durationMs: Long = 3_000L,
    val intensity: Float = type.defaultIntensity,
    val speed: Float = type.defaultSpeed,
    val frequency: Float = 0.5f,
    val radius: Float = 0.5f,
    val tintColorHex: Long = type.defaultTintHex,
    val mix: Float = 1.0f,
    val keyframes: List<EffectKeyframe> = emptyList(),
    val isLocked: Boolean = false,
    val isHidden: Boolean = false
) {
    val endTimeMs: Long
        get() = startTimeMs.coerceAtLeast(0L) + durationMs.coerceAtLeast(300L)
}

object VideoEffectKeyframeMath {
    private fun smoothstep01(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    /**
     * Zero-allocation parameter evaluator for 60fps OpenGL shaders.
     * [out5] receives: [0]=intensity, [1]=speed, [2]=frequency, [3]=radius, [4]=mix.
     */
    fun evaluateSortedInto(
        clip: VideoEffectClip,
        sortedKeyframes: List<EffectKeyframe>,
        localTimeMs: Long,
        out5: FloatArray
    ) {
        if (sortedKeyframes.isEmpty()) {
            out5[0] = clip.intensity.coerceIn(0f, 1f)
            out5[1] = clip.speed.coerceIn(0.05f, 1f)
            out5[2] = clip.frequency.coerceIn(0.05f, 1f)
            out5[3] = clip.radius.coerceIn(0.05f, 1f)
            out5[4] = clip.mix.coerceIn(0f, 1f)
            return
        }
        val safeTime = localTimeMs.coerceAtLeast(0L)
        if (sortedKeyframes.size == 1 || safeTime <= sortedKeyframes[0].timeMs) {
            val k = sortedKeyframes[0]
            out5[0] = k.intensity.coerceIn(0f, 1f)
            out5[1] = k.speed.coerceIn(0.05f, 1f)
            out5[2] = k.frequency.coerceIn(0.05f, 1f)
            out5[3] = k.radius.coerceIn(0.05f, 1f)
            out5[4] = k.mix.coerceIn(0f, 1f)
            return
        }
        val last = sortedKeyframes[sortedKeyframes.size - 1]
        if (safeTime >= last.timeMs) {
            out5[0] = last.intensity.coerceIn(0f, 1f)
            out5[1] = last.speed.coerceIn(0.05f, 1f)
            out5[2] = last.frequency.coerceIn(0.05f, 1f)
            out5[3] = last.radius.coerceIn(0.05f, 1f)
            out5[4] = last.mix.coerceIn(0f, 1f)
            return
        }
        var lo = 0
        var hi = sortedKeyframes.size - 1
        while (lo + 1 < hi) {
            val mid = (lo + hi) ushr 1
            if (sortedKeyframes[mid].timeMs <= safeTime) lo = mid else hi = mid
        }
        val a = sortedKeyframes[lo]
        val b = sortedKeyframes[hi]
        val span = (b.timeMs - a.timeMs).coerceAtLeast(1L)
        val t = smoothstep01((safeTime - a.timeMs).toFloat() / span.toFloat())
        out5[0] = lerp(a.intensity, b.intensity, t).coerceIn(0f, 1f)
        out5[1] = lerp(a.speed, b.speed, t).coerceIn(0.05f, 1f)
        out5[2] = lerp(a.frequency, b.frequency, t).coerceIn(0.05f, 1f)
        out5[3] = lerp(a.radius, b.radius, t).coerceIn(0.05f, 1f)
        out5[4] = lerp(a.mix, b.mix, t).coerceIn(0f, 1f)
    }

    fun evaluateAt(clip: VideoEffectClip, localTimeMs: Long): EffectKeyframe {
        val out = FloatArray(5)
        val sorted = if (clip.keyframes.size <= 1) clip.keyframes else clip.keyframes.sortedBy { it.timeMs }
        evaluateSortedInto(clip, sorted, localTimeMs, out)
        return EffectKeyframe(
            timeMs = localTimeMs.coerceAtLeast(0L),
            intensity = out[0],
            speed = out[1],
            frequency = out[2],
            radius = out[3],
            mix = out[4]
        )
    }

    fun upsertKeyframe(
        clip: VideoEffectClip,
        localTimeMs: Long,
        intensity: Float? = null,
        speed: Float? = null,
        frequency: Float? = null,
        radius: Float? = null,
        mix: Float? = null,
        snapMs: Long = 100L
    ): List<EffectKeyframe> {
        val t = localTimeMs.coerceIn(0L, clip.durationMs.coerceAtLeast(300L))
        val cur = evaluateAt(clip, t)
        val filtered = clip.keyframes.filterNot { kotlin.math.abs(it.timeMs - t) <= snapMs }
        val next = EffectKeyframe(
            timeMs = t,
            intensity = (intensity ?: cur.intensity).coerceIn(0f, 1f),
            speed = (speed ?: cur.speed).coerceIn(0.05f, 1f),
            frequency = (frequency ?: cur.frequency).coerceIn(0.05f, 1f),
            radius = (radius ?: cur.radius).coerceIn(0.05f, 1f),
            mix = (mix ?: cur.mix).coerceIn(0f, 1f)
        )
        return (filtered + next).sortedBy { it.timeMs }
    }

    fun removeKeyframeNear(
        existing: List<EffectKeyframe>,
        localTimeMs: Long,
        snapMs: Long = 140L
    ): List<EffectKeyframe> = existing.filterNot { kotlin.math.abs(it.timeMs - localTimeMs) <= snapMs }

    fun buildPresetKeyframes(presetId: String, clip: VideoEffectClip): List<EffectKeyframe> {
        val dur = clip.durationMs.coerceAtLeast(600L)
        val peakInt = clip.intensity.coerceIn(0.35f, 1f)
        return when (presetId) {
            "fade_in" -> listOf(
                EffectKeyframe(timeMs = 0L, intensity = 0.05f, speed = clip.speed, frequency = clip.frequency, radius = clip.radius, mix = 0.25f),
                EffectKeyframe(timeMs = (dur * 0.7f).toLong(), intensity = peakInt, speed = clip.speed, frequency = clip.frequency, radius = clip.radius, mix = clip.mix),
                EffectKeyframe(timeMs = dur, intensity = peakInt, speed = clip.speed, frequency = clip.frequency, radius = clip.radius, mix = clip.mix)
            )
            "peak_drop" -> listOf(
                EffectKeyframe(timeMs = 0L, intensity = 0.12f, speed = clip.speed * 0.6f, frequency = clip.frequency, radius = 0.2f, mix = 0.4f),
                EffectKeyframe(timeMs = (dur * 0.35f).toLong(), intensity = 1.0f, speed = (clip.speed * 1.25f).coerceAtMost(1f), frequency = (clip.frequency * 1.3f).coerceAtMost(1f), radius = 0.85f, mix = 1.0f),
                EffectKeyframe(timeMs = dur, intensity = 0.10f, speed = clip.speed * 0.5f, frequency = clip.frequency, radius = 0.25f, mix = 0.35f)
            )
            else -> listOf(
                EffectKeyframe(timeMs = 0L, intensity = 0.15f, speed = clip.speed, frequency = clip.frequency, radius = clip.radius, mix = 0.5f),
                EffectKeyframe(timeMs = (dur * 0.25f).toLong(), intensity = peakInt, speed = clip.speed, frequency = clip.frequency, radius = (clip.radius * 1.2f).coerceAtMost(1f), mix = 1.0f),
                EffectKeyframe(timeMs = (dur * 0.50f).toLong(), intensity = 0.18f, speed = clip.speed, frequency = clip.frequency, radius = clip.radius, mix = 0.5f),
                EffectKeyframe(timeMs = (dur * 0.75f).toLong(), intensity = peakInt, speed = clip.speed, frequency = clip.frequency, radius = (clip.radius * 1.2f).coerceAtMost(1f), mix = 1.0f),
                EffectKeyframe(timeMs = dur, intensity = 0.10f, speed = clip.speed, frequency = clip.frequency, radius = clip.radius, mix = 0.4f)
            )
        }
    }
}

enum class OverlayBlendMode(val id: String, val label: String, val shaderMode: Int) {
    NORMAL("normal", "Normal", 0),
    OVERLAY("overlay", "Overlay", 1),
    SCREEN("screen", "Filter / Screen", 2),
    MULTIPLY("multiply", "Multiply", 3),
    ADD("add", "Linear Dodge", 4),
    DARKEN("darken", "Darken", 5),
    LIGHTEN("lighten", "Lighten", 6),
    SOFT_LIGHT("soft_light", "Soft Light", 7),
    HARD_LIGHT("hard_light", "Hard Light", 8),
    COLOR_BURN("color_burn", "Burn", 9)
}

enum class StickerCategory(val label: String) {
    SOCIAL("Social & Creator"),
    ARROWS("Arrows & Callouts"),
    VFX("VFX & Elements"),
    CINEMATIC("Cinematic HUD"),
    EXPRESSIONS("Emojis"),
    CUSTOM("My Stickers")
}

enum class StickerPreset(
    val id: String,
    val displayName: String,
    val category: StickerCategory,
    val badgeText: String
) {
    // Social & Creator
    SUBSCRIBE_PILL("subscribe_pill", "Subscribe Button", StickerCategory.SOCIAL, "SUB"),
    LIKE_THUMBS_UP("like_thumbs", "Like Thumbs Up", StickerCategory.SOCIAL, "LIKE"),
    BELL_NOTIFY("bell_notify", "Bell Notification", StickerCategory.SOCIAL, "BELL"),
    SOCIAL_HANDLE("social_handle", "@CreateEdit Tag", StickerCategory.SOCIAL, "@TAG"),
    SHARE_BADGE("share_badge", "Share Arrow", StickerCategory.SOCIAL, "SHARE"),

    // Arrows, Vector Shapes & Animated Callouts
    HAND_ARROW("hand_arrow", "Curved Arrow", StickerCategory.ARROWS, "ARR"),
    NEON_CIRCLE("neon_circle", "Focus Circle", StickerCategory.ARROWS, "CIR"),
    CALLOUT_RING("callout_ring", "Animated Callout Ring", StickerCategory.ARROWS, "RING"),
    PROGRESS_BAR("progress_bar", "Progress Bar", StickerCategory.ARROWS, "PROG"),
    LOWER_THIRD_BAR("lower_third_bar", "Pro Lower-Third", StickerCategory.ARROWS, "BAR"),
    NEON_TRIANGLE("neon_triangle", "Neon Triangle", StickerCategory.ARROWS, "TRI"),
    ACCENT_UNDERLINE("accent_underline", "Brush Underline", StickerCategory.ARROWS, "LINE"),
    HIGHLIGHT_BOX("highlight_box", "Highlight Box", StickerCategory.ARROWS, "BOX"),
    SPEECH_BUBBLE("speech_bubble", "Speech Bubble", StickerCategory.ARROWS, "TALK"),

    // VFX & Elements
    VFX_FIRE("vfx_fire", "Fire Flame", StickerCategory.VFX, "FIRE"),
    VFX_LIGHTNING("vfx_lightning", "Lightning Bolt", StickerCategory.VFX, "ZAP"),
    VFX_SPARKLES("vfx_sparkles", "Magic Sparkles", StickerCategory.VFX, "STAR"),
    VFX_SMOKE("vfx_smoke", "Smoke Burst", StickerCategory.VFX, "PUFF"),
    VFX_EXPLOSION("vfx_explosion", "Comic Boom", StickerCategory.VFX, "BOOM"),
    VFX_HEARTS("vfx_hearts", "Heart Particles", StickerCategory.VFX, "LOVE"),

    // Cinematic Overlays
    CINEMA_REC("cinema_rec", "REC ● Viewfinder", StickerCategory.CINEMATIC, "REC"),
    CINEMA_TIMECODE("cinema_timecode", "Live Timecode", StickerCategory.CINEMATIC, "TC"),
    CINEMA_BARS("cinema_bars", "2.35:1 Cinema Bars", StickerCategory.CINEMATIC, "2.35"),
    CINEMA_SCRATCH("cinema_scratch", "Film Dust Frame", StickerCategory.CINEMATIC, "DUST"),

    // Expressions & Emojis
    EMOJI_FIRE("emoji_fire", "🔥 Lit Fire", StickerCategory.EXPRESSIONS, "🔥"),
    EMOJI_100("emoji_100", "💯 Hundred", StickerCategory.EXPRESSIONS, "💯"),
    EMOJI_MIND_BLOWN("emoji_mind", "🤯 Mind Blown", StickerCategory.EXPRESSIONS, "🤯"),
    EMOJI_CLAP("emoji_clap", "👏 Clap", StickerCategory.EXPRESSIONS, "👏"),
    EMOJI_CROWN("emoji_crown", "👑 King", StickerCategory.EXPRESSIONS, "👑"),
    EMOJI_HEART_EYES("emoji_love", "😍 Love It", StickerCategory.EXPRESSIONS, "😍"),
    EMOJI_LAUGH("emoji_laugh", "😂 Laugh", StickerCategory.EXPRESSIONS, "😂"),
    EMOJI_COOL("emoji_cool", "😎 Cool", StickerCategory.EXPRESSIONS, "😎"),
    EMOJI_STARSTRUCK("emoji_starstruck", "🤩 Starstruck", StickerCategory.EXPRESSIONS, "🤩"),
    EMOJI_PARTY("emoji_party", "🎉 Party", StickerCategory.EXPRESSIONS, "🎉"),
    EMOJI_SHOCKED("emoji_shocked", "😱 Shocked", StickerCategory.EXPRESSIONS, "😱"),
    EMOJI_SKULL("emoji_skull", "💀 Skull", StickerCategory.EXPRESSIONS, "💀"),

    // Custom Uploaded PNG/WebP/GIF
    CUSTOM_IMAGE("custom_image", "Custom Sticker", StickerCategory.CUSTOM, "IMG")
}

enum class StickerAnimPreset(val id: String, val label: String) {
    NONE("none", "None"),
    POP_IN("pop_in", "Pop"),
    FADE("fade", "Fade"),
    SLIDE_UP("slide_up", "Slide Up"),
    SPIN("spin", "Spin"),
    BOUNCE("bounce", "Bounce"),
    PULSE("pulse", "Pulse"),
    FLOAT("float", "Float"),
    WIGGLE("wiggle", "Wiggle")
}

data class StickerKeyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val positionX: Float = 0f,
    val positionY: Float = 0f,
    val scale: Float = 1f,
    val rotationDegrees: Float = 0f
)

data class StickerOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val orderIndex: Int = 0,
    val preset: StickerPreset = StickerPreset.SUBSCRIBE_PILL,
    val customImageUriString: String? = null,
    val customLabel: String = preset.displayName,
    val positionX: Float = 0f,
    val positionY: Float = 0f,
    val scale: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val opacity: Float = 1.0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val blendMode: OverlayBlendMode = OverlayBlendMode.NORMAL,
    val startTimeMs: Long = 0L,
    val durationMs: Long = 3_000L,
    val inAnimation: StickerAnimPreset = StickerAnimPreset.POP_IN,
    val outAnimation: StickerAnimPreset = StickerAnimPreset.FADE,
    val loopAnimation: StickerAnimPreset = StickerAnimPreset.NONE,
    val animationSpeed: Float = 1.0f,
    val keyframes: List<StickerKeyframe> = emptyList(),
    val isAnimatedGif: Boolean = false,
    val animatedMotion: AnimatedStickerMotion = AnimatedStickerMotion.STATIC,
    val attachedTrackClipId: String? = null,
    val isLocked: Boolean = false,
    val isHidden: Boolean = false
) {
    val endTimeMs: Long
        get() = startTimeMs.coerceAtLeast(0L) + durationMs.coerceAtLeast(400L)
}

enum class PreviewQualityMode(
    val id: String,
    val label: String,
    val targetHeightPx: Int?
) {
    AUTO("auto", "Auto", 540),
    FULL("full", "Full", null),
    HALF("half", "1/2", 540),
    QUARTER("quarter", "1/4", 360)
}
