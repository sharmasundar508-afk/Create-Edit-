package com.example.model.vault

import com.example.model.VideoEffectType

/**
 * 330 real Blur, Distortion & Stylize GPU Effects across 10 sub-categories.
 * Every preset applies a real GPU shader [VideoEffectType] with tuned intensity, speed,
 * frequency, radius, and tint color.
 */
object VaultBlurDistortionStylizeCatalog {

    private data class ShaderBase(
        val key: String,
        val name: String,
        val subCat: String,
        val fx: VideoEffectType,
        val tint: Long,
        val swatchB: Long
    )

    private data class ShaderTier(
        val key: String,
        val suffix: String,
        val badge: String,
        val intScale: Float,
        val spdScale: Float,
        val freq: Float,
        val radius: Float
    )

    private val tiers = listOf(
        ShaderTier("micro", "Micro", "25%", 0.45f, 0.55f, 0.30f, 0.35f),
        ShaderTier("std", "Studio", "55%", 0.72f, 0.85f, 0.50f, 0.52f),
        ShaderTier("heavy", "Heavy", "80%", 0.92f, 1.10f, 0.72f, 0.70f),
        ShaderTier("ultra", "Hyper", "100%", 1.12f, 1.35f, 0.88f, 0.86f)
    )

    // 83 curated GPU bases × 4 intensity/frequency profiles = 332 real presets
    private val bases: List<ShaderBase> = listOf(
        // 1. Gaussian & Optical Blur (9)
        ShaderBase("gb_gauss", "Gaussian Blur", "Gaussian & Optical Blur", VideoEffectType.GAUSSIAN_BLUR, 0xFF38BDF8, 0xFF0F172A),
        ShaderBase("gb_lens", "Optical Lens Blur", "Gaussian & Optical Blur", VideoEffectType.LENS_BLUR, 0xFF60A5FA, 0xFF1E293B),
        ShaderBase("gb_halo", "Halo Dream Blur", "Gaussian & Optical Blur", VideoEffectType.HALO_BLUR, 0xFFFDE047, 0xFF334155),
        ShaderBase("gb_chrome", "Chrome Blur", "Gaussian & Optical Blur", VideoEffectType.CHROME_BLUR, 0xFF00E5FF, 0xFF312E81),
        ShaderBase("gb_soft", "Velvet Soft Blur", "Gaussian & Optical Blur", VideoEffectType.BLUR_VELVET_DEEP, 0xFFA855F7, 0xFF1E293B),
        ShaderBase("gb_fuzzy", "Fuzzy Focus Blur", "Gaussian & Optical Blur", VideoEffectType.FUZZY_BLUR, 0xFF94A3B8, 0xFF0F172A),
        ShaderBase("gb_vert", "Vertical Blur", "Gaussian & Optical Blur", VideoEffectType.VERTICAL_BLUR, 0xFF22D3EE, 0xFF0F172A),
        ShaderBase("gb_horiz", "Horizontal Blur", "Gaussian & Optical Blur", VideoEffectType.HORIZONTAL_BLUR, 0xFF0EA5E9, 0xFF0F172A),
        ShaderBase("gb_oblique", "Oblique Angle Blur", "Gaussian & Optical Blur", VideoEffectType.OBLIQUE_BLUR, 0xFF818CF8, 0xFF0F172A),

        // 2. Motion & Radial Blur (8)
        ShaderBase("mr_motion", "Cinema Motion Blur", "Motion & Radial Blur", VideoEffectType.MOTION_BLUR, 0xFF38BDF8, 0xFF312E81),
        ShaderBase("mr_radial", "Radial Blur", "Motion & Radial Blur", VideoEffectType.RADIAL_BLUR, 0xFF00E5FF, 0xFF0F172A),
        ShaderBase("mr_rad_zoom", "Radial Zoom Blur", "Motion & Radial Blur", VideoEffectType.RADIAL_ZOOM_BLUR, 0xFFEC4899, 0xFF1E293B),
        ShaderBase("mr_spin_soft", "Spin Blur Soft", "Motion & Radial Blur", VideoEffectType.RADIAL_SPIN_SOFT, 0xFFA855F7, 0xFF1E293B),
        ShaderBase("mr_spin_turbo", "Spin Blur Turbo", "Motion & Radial Blur", VideoEffectType.RADIAL_SPIN_TURBO, 0xFFF43F5E, 0xFF0F172A),
        ShaderBase("mr_swipe_l", "Directional Swipe L", "Motion & Radial Blur", VideoEffectType.BLUR_SWIPE_LEFT, 0xFF14B8A6, 0xFF0F172A),
        ShaderBase("mr_swipe_r", "Directional Swipe R", "Motion & Radial Blur", VideoEffectType.BLUR_SWIPE_RIGHT, 0xFFF59E0B, 0xFF0F172A),
        ShaderBase("mr_vel_warp", "Velocity Warp Blur", "Motion & Radial Blur", VideoEffectType.VELOCITY_WARP_MAX, 0xFF06B6D4, 0xFF7C3AED),

        // 3. Tilt-Shift & Bokeh (8)
        ShaderBase("tb_tilt", "Tilt-Shift Miniature", "Tilt-Shift & Bokeh", VideoEffectType.TILT_SHIFT, 0xFFFACC15, 0xFF1E293B),
        ShaderBase("tb_city", "Tilt-Shift City", "Tilt-Shift & Bokeh", VideoEffectType.TILT_SHIFT_CITY, 0xFF38BDF8, 0xFF0F172A),
        ShaderBase("tb_macro", "Tilt-Shift Macro", "Tilt-Shift & Bokeh", VideoEffectType.TILT_SHIFT_MACRO, 0xFFFB7185, 0xFF1E293B),
        ShaderBase("tb_bokeh", "Creamy Lens Bokeh", "Tilt-Shift & Bokeh", VideoEffectType.BOKEH_LENS, 0xFFFDE047, 0xFF78350F),
        ShaderBase("tb_diopter", "Split Diopter", "Tilt-Shift & Bokeh", VideoEffectType.SPLIT_DIOPTER, 0xFF00E5FF, 0xFF1E293B),
        ShaderBase("tb_focus", "Camera Focus Pull", "Tilt-Shift & Bokeh", VideoEffectType.CAMERA_FOCUS, 0xFFCBD5E1, 0xFF0F172A),
        ShaderBase("tb_back_foc", "Back to Focus", "Tilt-Shift & Bokeh", VideoEffectType.BACK_TO_FOCUS, 0xFF7DD3FC, 0xFF1E293B),
        ShaderBase("tb_breathe", "Focus Breathe Pro", "Tilt-Shift & Bokeh", VideoEffectType.FOCUS_BREATHE_PRO, 0xFFC4B5FD, 0xFF0F172A),

        // 4. Glitch & Signal Error (9)
        ShaderBase("gs_glitch", "Cyber Glitch", "Glitch & Signal Error", VideoEffectType.GLITCH_FX, 0xFF00E5FF, 0xFFEC4899),
        ShaderBase("gs_rgb", "RGB Glitch Tear", "Glitch & Signal Error", VideoEffectType.RGB_GLITCH, 0xFFFF0055, 0xFF00E5FF),
        ShaderBase("gs_digital", "Digital Corruption", "Glitch & Signal Error", VideoEffectType.DIGITAL_GLITCH, 0xFF22D3EE, 0xFF7C3AED),
        ShaderBase("gs_grid", "Grid Matrix Glitch", "Glitch & Signal Error", VideoEffectType.GRID_GLITCH, 0xFF10B981, 0xFF0F172A),
        ShaderBase("gs_bad_sig", "Bad TV Signal", "Glitch & Signal Error", VideoEffectType.BAD_SIGNAL, 0xFF94A3B8, 0xFFEF4444),
        ShaderBase("gs_datamosh", "Datamosh Tear", "Glitch & Signal Error", VideoEffectType.DATAMOSH_TEAR, 0xFFEC4899, 0xFF312E81),
        ShaderBase("gs_pix_sort", "Pixel Sort Drift", "Glitch & Signal Error", VideoEffectType.PIXEL_SORT_GLITCH, 0xFF00E5FF, 0xFFFACC15),
        ShaderBase("gs_phonk", "Phonk Glitch Snap", "Glitch & Signal Error", VideoEffectType.GLITCH_PHONK_CYAN, 0xFF06B6D4, 0xFF0F172A),
        ShaderBase("gs_block", "Block Artifact Tear", "Glitch & Signal Error", VideoEffectType.ULTRA_GLITCH_BLOCK, 0xFFF43F5E, 0xFF18181B),

        // 5. Chromatic & Prism (8)
        ShaderBase("cp_aberr", "Chromatic Split", "Chromatic & Prism", VideoEffectType.CHROMATIC_ABERRATION, 0xFF00E5FF, 0xFFEC4899),
        ShaderBase("cp_rgb_s", "RGB Channel Split", "Chromatic & Prism", VideoEffectType.RGB_SPLIT, 0xFFEF4444, 0xFF3B82F6),
        ShaderBase("cp_rgb_t", "RGB Split Turbo", "Chromatic & Prism", VideoEffectType.RGB_SPLIT_TURBO, 0xFF00F5FF, 0xFFFF0055),
        ShaderBase("cp_prism", "Crystal Prism", "Chromatic & Prism", VideoEffectType.PRISM_FX, 0xFFEC4899, 0xFFFACC15),
        ShaderBase("cp_hex_g", "Hex Prism Gold", "Chromatic & Prism", VideoEffectType.PRISM_HEX_GOLD, 0xFFF59E0B, 0xFF1E293B),
        ShaderBase("cp_hex_p", "Hex Prism Pink", "Chromatic & Prism", VideoEffectType.PRISM_HEX_PINK, 0xFFEC4899, 0xFF7C3AED),
        ShaderBase("cp_quirk", "Chromatic Quirk", "Chromatic & Prism", VideoEffectType.CHROMATIC_QUIRK, 0xFF22D3EE, 0xFFA855F7),
        ShaderBase("cp_rain_p", "Rainbow Prism Leak", "Chromatic & Prism", VideoEffectType.RAINBOW_PRISM_LEAK, 0xFFF43F5E, 0xFF06B6D4),

        // 6. Ripple & Liquid Warp (8)
        ShaderBase("rl_ripple", "Ripple Distortion", "Ripple & Liquid Warp", VideoEffectType.RIPPLE_DISTORTION, 0xFF06B6D4, 0xFF0F172A),
        ShaderBase("rl_water", "Water Wave Surface", "Ripple & Liquid Warp", VideoEffectType.WATER_RIPPLE, 0xFF38BDF8, 0xFF0369A1),
        ShaderBase("rl_turb", "Turbulence Warp", "Ripple & Liquid Warp", VideoEffectType.TURBULENCE_FX, 0xFFA855F7, 0xFF1E293B),
        ShaderBase("rl_swirl", "Fluid Swirl Warp", "Ripple & Liquid Warp", VideoEffectType.SWIRL_WARP_HARD, 0xFFEC4899, 0xFF312E81),
        ShaderBase("rl_chrome", "Liquid Chrome Wave", "Ripple & Liquid Warp", VideoEffectType.LIQUID_CHROME_WAVE, 0xFFE2E8F0, 0xFF475569),
        ShaderBase("rl_heat", "Desert Heat Mirage", "Ripple & Liquid Warp", VideoEffectType.HEAT_MIRAGE, 0xFFF59E0B, 0xFF9A3412),
        ShaderBase("rl_melt", "Pixel Melt Flow", "Ripple & Liquid Warp", VideoEffectType.PIXEL_MELT, 0xFFFACC15, 0xFFEC4899),
        ShaderBase("rl_fisheye", "Fisheye Ultra 16mm", "Ripple & Liquid Warp", VideoEffectType.FISHEYE_ULTRA_16, 0xFF0EA5E9, 0xFF0F172A),

        // 7. Split & Mirror Grid (9)
        ShaderBase("sm_2", "2-Screen Split", "Split & Mirror Grid", VideoEffectType.SPLIT_2_SCREEN, 0xFF00E5FF, 0xFF1E293B),
        ShaderBase("sm_3", "3-Screen Cinema", "Split & Mirror Grid", VideoEffectType.SPLIT_3_SCREEN, 0xFF38BDF8, 0xFF312E81),
        ShaderBase("sm_4", "4-Grid Wall", "Split & Mirror Grid", VideoEffectType.SPLIT_4_GRID, 0xFFA855F7, 0xFF0F172A),
        ShaderBase("sm_9", "9-Matrix Wall", "Split & Mirror Grid", VideoEffectType.SPLIT_9_GRID, 0xFFEC4899, 0xFF0F172A),
        ShaderBase("sm_kaleid", "Kaleidoscope Mirror", "Split & Mirror Grid", VideoEffectType.KALEIDOSCOPE, 0xFFF59E0B, 0xFF7C3AED),
        ShaderBase("sm_mandala", "Mandala Prism", "Split & Mirror Grid", VideoEffectType.KALEIDO_MANDALA, 0xFFFACC15, 0xFFEC4899),
        ShaderBase("sm_mirror", "Mirror Symmetry", "Split & Mirror Grid", VideoEffectType.MIRROR_HORIZONTAL, 0xFF10B981, 0xFF0F172A),
        ShaderBase("sm_prism6", "6-Way Split Prism", "Split & Mirror Grid", VideoEffectType.SPLIT_PRISM_6, 0xFF00E5FF, 0xFFF43F5E),
        ShaderBase("sm_double", "Double Vision", "Split & Mirror Grid", VideoEffectType.DOUBLE_VISION, 0xFFC4B5FD, 0xFF1E293B),

        // 8. Comic, Anime & Sketch (8)
        ShaderBase("ca_sketch", "B&W Pencil Sketch", "Comic, Anime & Sketch", VideoEffectType.BW_SKETCH, 0xFFE2E8F0, 0xFF18181B),
        ShaderBase("ca_charcoal", "Charcoal Sketch", "Comic, Anime & Sketch", VideoEffectType.SKETCH_CHARCOAL, 0xFFCBD5E1, 0xFF0F172A),
        ShaderBase("ca_comic", "Comic Book Ink", "Comic, Anime & Sketch", VideoEffectType.COMIC_FX, 0xFFFACC15, 0xFFEF4444),
        ShaderBase("ca_manga", "Manga Action Panel", "Comic, Anime & Sketch", VideoEffectType.MANGA_FX, 0xFFFFFFFF, 0xFF09090B),
        ShaderBase("ca_anime", "Japanese Anime", "Comic, Anime & Sketch", VideoEffectType.JP_ANIME, 0xFFEC4899, 0xFF38BDF8),
        ShaderBase("ca_cartoon", "3D Toon Render", "Comic, Anime & Sketch", VideoEffectType.CARTOON_3D, 0xFFF97316, 0xFF7C3AED),
        ShaderBase("ca_oil", "Oil Canvas Paint", "Comic, Anime & Sketch", VideoEffectType.PHOTO_OIL_CANVAS, 0xFFD97706, 0xFF1E293B),
        ShaderBase("ca_pop", "Pop Art Neon", "Comic, Anime & Sketch", VideoEffectType.POP_ART_NEON, 0xFFEC4899, 0xFFFACC15),

        // 9. Retro VHS & CRT TV (8)
        ShaderBase("rv_vhs", "Classic VHS Tape", "Retro VHS & CRT TV", VideoEffectType.VHS_CLASSIC, 0xFFF59E0B, 0xFF1E293B),
        ShaderBase("rv_vhs_tr", "VHS Tracking Tear", "Retro VHS & CRT TV", VideoEffectType.VHS_TRACKING_GLITCH, 0xFFEC4899, 0xFF0F172A),
        ShaderBase("rv_crt", "CRT Scanlines", "Retro VHS & CRT TV", VideoEffectType.CRT_SCANLINES, 0xFF22C55E, 0xFF090D16),
        ShaderBase("rv_tube", "Curved CRT Tube", "Retro VHS & CRT TV", VideoEffectType.CRT_CURVE_TUBE, 0xFF00E5FF, 0xFF1E293B),
        ShaderBase("rv_oldtv", "Old Broadcast TV", "Retro VHS & CRT TV", VideoEffectType.OLD_TV, 0xFF94A3B8, 0xFF18181B),
        ShaderBase("rv_cass", "Fault Cassette", "Retro VHS & CRT TV", VideoEffectType.FAULT_CASSETTE, 0xFFD97706, 0xFF312E81),
        ShaderBase("rv_vapor", "Vaporwave Tokyo", "Retro VHS & CRT TV", VideoEffectType.VAPORWAVE_TOKYO, 0xFFEC4899, 0xFF06B6D4),
        ShaderBase("rv_ascii", "ASCII Terminal", "Retro VHS & CRT TV", VideoEffectType.ASCII_TERMINAL, 0xFF10B981, 0xFF020617),

        // 10. Film Grain & Halftone (8)
        ShaderBase("fg_grain", "35mm Film Grain", "Film Grain & Halftone", VideoEffectType.FILM_GRAIN, 0xFFFDE68A, 0xFF1E293B),
        ShaderBase("fg_8mm", "Super 8mm Home", "Film Grain & Halftone", VideoEffectType.FILM_8MM, 0xFFB45309, 0xFF0F172A),
        ShaderBase("fg_16mm", "16mm Documentary", "Film Grain & Halftone", VideoEffectType.FILM_16MM_DOC, 0xFFA8A29E, 0xFF1C1917),
        ShaderBase("fg_half", "Comic Halftone", "Film Grain & Halftone", VideoEffectType.COMIC_HALFTONE, 0xFFFACC15, 0xFF18181B),
        ShaderBase("fg_pixel", "8-Bit Pixel Mosaic", "Film Grain & Halftone", VideoEffectType.MOSAIC_PIXEL_8BIT, 0xFF00E5FF, 0xFF7C3AED),
        ShaderBase("fg_noise", "Analog Noise", "Film Grain & Halftone", VideoEffectType.NOISE_ANALOG_SOFT, 0xFFCBD5E1, 0xFF1E293B),
        ShaderBase("fg_neg", "Color Negative", "Film Grain & Halftone", VideoEffectType.COLOR_NEGATIVE, 0xFF38BDF8, 0xFFEA580C),
        ShaderBase("fg_bolly", "90s Bollywood Grain", "Film Grain & Halftone", VideoEffectType.BOLLYWOOD_90S_FILM, 0xFFF59E0B, 0xFF78350F)
    )

    val presets: List<FxVaultPreset> by lazy {
        buildList(bases.size * tiers.size) {
            bases.forEach { b ->
                tiers.forEach { t ->
                    add(
                        FxVaultPreset(
                            id = "vb_${b.key}_${t.key}",
                            name = if (t.key == "std") b.name else "${b.name} ${t.suffix}",
                            superCategory = FxSuperCategory.BLUR_DISTORTION_STYLIZE,
                            subCategory = b.subCat,
                            badge = t.badge,
                            swatchA = b.tint,
                            swatchB = b.swatchB,
                            payload = FxVaultPayload.EffectShader(
                                effectType = b.fx,
                                intensity = (b.fx.defaultIntensity * t.intScale).coerceIn(0.15f, 1.0f),
                                speed = (b.fx.defaultSpeed * t.spdScale).coerceIn(0.1f, 1.0f),
                                frequency = t.freq,
                                radius = t.radius,
                                tintHex = b.tint
                            )
                        )
                    )
                }
            }
        }
    }
}
