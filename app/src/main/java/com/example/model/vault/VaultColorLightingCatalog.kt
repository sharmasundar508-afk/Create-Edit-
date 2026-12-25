package com.example.model.vault

import com.example.model.ColorFilterPreset
import com.example.model.ColorLutPreset

/**
 * 336 real Color & Lighting Effects (12 sub-categories × 7 curated base grades ×
 * 4 optical exposure/contrast/mood variants) backed by [ColorGradingConfig] & [ColorLutPreset].
 */
object VaultColorLightingCatalog {

    private data class BaseGrade(
        val key: String,
        val name: String,
        val subCat: String,
        val filter: ColorFilterPreset,
        val lut: ColorLutPreset,
        val swatchA: Long,
        val swatchB: Long,
        val contrast: Float,
        val saturation: Float,
        val vibrance: Float,
        val temp: Float,
        val tint: Float,
        val highlights: Float = 0f,
        val shadows: Float = 0f,
        val clarity: Float = 0f,
        val fade: Float = 0f,
        val vignette: Float = 0f,
        val grain: Float = 0f,
        val redShift: Float = 0f,
        val greenShift: Float = 0f,
        val blueShift: Float = 0f,
        val skinSmooth: Float = 0f,
        val relight: Float = 0f
    )

    private data class LightVariant(
        val key: String,
        val suffix: String,
        val badge: String,
        val expDelta: Float,
        val contrastDelta: Float,
        val lutScale: Float,
        val satDelta: Float,
        val tempDelta: Float,
        val vignetteAdd: Float,
        val clarityAdd: Float
    )

    private val variants = listOf(
        LightVariant("natural", "Natural", "Base", 0.00f, 0.00f, 0.72f, 0.00f, 0.00f, 0.00f, 0.05f),
        LightVariant("punch", "Punch", "Pro+", 0.06f, 0.16f, 0.92f, 0.14f, 0.04f, 0.12f, 0.18f),
        LightVariant("soft", "Soft Lift", "Silk", 0.10f, -0.08f, 0.58f, -0.06f, -0.02f, 0.04f, 0.00f),
        LightVariant("deep", "Deep Drama", "Max", -0.10f, 0.24f, 1.00f, 0.08f, -0.06f, 0.26f, 0.22f)
    )

    private val bases: List<BaseGrade> = listOf(
        // 1. Hollywood LUTs
        BaseGrade("hw_teal_gold", "Blockbuster Teal", "Hollywood LUTs", ColorFilterPreset.TEAL_ORANGE, ColorLutPreset.TEAL_ORANGE, 0xFF0D9488, 0xFFF97316, 0.22f, 0.16f, 0.18f, 0.10f, -0.04f, -0.12f, 0.08f, 0.16f, 0f, 0.22f, 0.05f, 0.08f, -0.02f, -0.06f),
        BaseGrade("hw_kodak", "Kodak 2383 Print", "Hollywood LUTs", ColorFilterPreset.CINEMATIC, ColorLutPreset.KODAK_2383, 0xFF0F766E, 0xFFF59E0B, 0.26f, 0.12f, 0.14f, 0.12f, 0.02f, -0.15f, -0.06f, 0.14f, 0.08f, 0.20f, 0.18f, 0.06f, 0.02f, -0.04f),
        BaseGrade("hw_arri", "ARRI Log-C Film", "Hollywood LUTs", ColorFilterPreset.CINEMATIC, ColorLutPreset.ARRI_REC709, 0xFF1E3A8A, 0xFFFDE68A, 0.14f, 0.04f, 0.12f, 0.04f, 0.00f, -0.22f, 0.18f, 0.10f, 0.12f, 0.14f, 0.10f, 0.02f, 0.02f, 0.00f),
        BaseGrade("hw_bleach", "Bleach Bypass", "Hollywood LUTs", ColorFilterPreset.NOIR, ColorLutPreset.BLEACH_BYPASS, 0xFF1F2937, 0xFF9CA3AF, 0.34f, -0.42f, -0.20f, -0.08f, 0.00f, -0.10f, -0.16f, 0.28f, 0.04f, 0.30f, 0.22f),
        BaseGrade("hw_a24", "A24 Indie Matte", "Hollywood LUTs", ColorFilterPreset.VINTAGE, ColorLutPreset.MATTE_CREAM, 0xFF57534E, 0xFFFDE68A, 0.08f, -0.14f, 0.06f, 0.14f, 0.06f, -0.18f, 0.22f, 0.04f, 0.26f, 0.16f, 0.16f, 0.05f, 0.04f, -0.02f),
        BaseGrade("hw_imax", "IMAX Epic Crisp", "Hollywood LUTs", ColorFilterPreset.CINEMATIC, ColorLutPreset.TEAL_ORANGE, 0xFF0284C7, 0xFFF59E0B, 0.28f, 0.18f, 0.22f, 0.02f, 0.00f, -0.08f, 0.05f, 0.30f, 0f, 0.18f, 0.04f),
        BaseGrade("hw_thriller", "Fincher Green Noir", "Hollywood LUTs", ColorFilterPreset.COOL_SLATE, ColorLutPreset.MOODY_DARK, 0xFF064E3B, 0xFF475569, 0.30f, -0.22f, -0.08f, -0.18f, -0.14f, -0.20f, -0.18f, 0.22f, 0.06f, 0.34f, 0.14f, -0.08f, 0.08f, -0.02f),

        // 2. Bollywood & Desi Cinema
        BaseGrade("bw_royal_wedding", "Royal Shaadi Gold", "Bollywood & Desi Cinema", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.GOLDEN_HOUR, 0xFFB45309, 0xFFFACC15, 0.16f, 0.24f, 0.28f, 0.26f, 0.04f, -0.08f, 0.14f, 0.12f, 0f, 0.16f, 0.06f, 0.10f, 0.02f, -0.08f, 0.25f, 0.22f),
        BaseGrade("bw_90s_srk", "90s Yashraj Dream", "Bollywood & Desi Cinema", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.WARM_VINTAGE, 0xFFEC4899, 0xFFFDE68A, 0.08f, 0.18f, 0.22f, 0.20f, 0.10f, 0.06f, 0.20f, -0.04f, 0.18f, 0.14f, 0.12f, 0.08f, 0.00f, 0.02f, 0.30f, 0.30f),
        BaseGrade("bw_bhansali", "Bhansali Amber Glow", "Bollywood & Desi Cinema", ColorFilterPreset.CINEMATIC, ColorLutPreset.KODAK_2383, 0xFF7C2D12, 0xFFF59E0B, 0.28f, 0.20f, 0.16f, 0.30f, -0.02f, -0.14f, -0.04f, 0.18f, 0.04f, 0.32f, 0.16f, 0.12f, 0.00f, -0.10f),
        BaseGrade("bw_south_mass", "South Mass Contrast", "Bollywood & Desi Cinema", ColorFilterPreset.TEAL_ORANGE, ColorLutPreset.BLEACH_BYPASS, 0xFF0F172A, 0xFFEA580C, 0.38f, 0.14f, 0.24f, 0.12f, -0.04f, -0.12f, -0.14f, 0.34f, 0f, 0.28f, 0.10f),
        BaseGrade("bw_punjabi_pop", "Punjabi Music Pop", "Bollywood & Desi Cinema", ColorFilterPreset.VIBRANT, ColorLutPreset.ANIME_VIBRANT, 0xFFF59E0B, 0xFF06B6D4, 0.22f, 0.32f, 0.34f, 0.08f, 0.04f, -0.04f, 0.12f, 0.20f, 0f, 0.12f, 0.02f),
        BaseGrade("bw_diwali_diya", "Diwali Warm Diya", "Bollywood & Desi Cinema", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.GOLDEN_HOUR, 0xFFD97706, 0xFFFDE047, 0.20f, 0.26f, 0.22f, 0.36f, 0.02f, 0.04f, 0.10f, 0.10f, 0.04f, 0.24f, 0.08f, 0.12f, 0.03f, -0.10f),
        BaseGrade("bw_mumbai_rain", "Mumbai Monsoon Blue", "Bollywood & Desi Cinema", ColorFilterPreset.COOL_SLATE, ColorLutPreset.MOODY_DARK, 0xFF0369A1, 0xFF64748B, 0.22f, -0.10f, 0.08f, -0.26f, 0.04f, -0.14f, 0.04f, 0.18f, 0.06f, 0.26f, 0.12f, -0.06f, 0.00f, 0.10f),

        // 3. Golden Hour & Sun
        BaseGrade("gh_honey", "Honey Sunset", "Golden Hour & Sun", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.GOLDEN_HOUR, 0xFFEA580C, 0xFFFACC15, 0.12f, 0.20f, 0.24f, 0.34f, 0.04f, -0.06f, 0.16f, 0.08f, 0.06f, 0.16f, 0.06f),
        BaseGrade("gh_sahara", "Sahara Gold", "Golden Hour & Sun", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.WARM_VINTAGE, 0xFFD97706, 0xFFFDE68A, 0.18f, 0.12f, 0.18f, 0.40f, 0.00f, -0.12f, 0.12f, 0.14f, 0.10f, 0.20f, 0.12f),
        BaseGrade("gh_peach", "Peach Horizon", "Golden Hour & Sun", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.MATTE_CREAM, 0xFFFB7185, 0xFFFDBA74, 0.06f, 0.16f, 0.20f, 0.22f, 0.16f, -0.04f, 0.22f, 0.02f, 0.16f, 0.10f, 0.06f),
        BaseGrade("gh_amber_beam", "Amber Sunbeam", "Golden Hour & Sun", ColorFilterPreset.CINEMATIC, ColorLutPreset.KODAK_2383, 0xFFB45309, 0xFFFDE047, 0.24f, 0.18f, 0.16f, 0.32f, -0.02f, 0.08f, 0.06f, 0.10f, 0.04f, 0.22f, 0.08f),
        BaseGrade("gh_summer_glow", "Summer Beach Glow", "Golden Hour & Sun", ColorFilterPreset.VIBRANT, ColorLutPreset.CRISP_VLOG, 0xFF0EA5E9, 0xFFFACC15, 0.14f, 0.26f, 0.28f, 0.16f, 0.02f, -0.06f, 0.16f, 0.16f, 0.02f, 0.08f, 0.02f),
        BaseGrade("gh_copper_dusk", "Copper Dusk", "Golden Hour & Sun", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.TEAL_ORANGE, 0xFF9A3412, 0xFFFB923C, 0.20f, 0.14f, 0.18f, 0.28f, 0.08f, -0.14f, 0.02f, 0.14f, 0.08f, 0.24f, 0.10f),
        BaseGrade("gh_champagne", "Champagne Mist", "Golden Hour & Sun", ColorFilterPreset.VINTAGE, ColorLutPreset.MATTE_CREAM, 0xFFA16207, 0xFFFEF3C7, 0.04f, 0.06f, 0.12f, 0.24f, 0.04f, 0.06f, 0.24f, 0.00f, 0.20f, 0.12f, 0.08f),

        // 4. Night & Neon Cyber
        BaseGrade("nn_cyber_2099", "Cyberpunk 2099", "Night & Neon Cyber", ColorFilterPreset.CYBER_NEON, ColorLutPreset.CYBERPUNK_NEON, 0xFF312E81, 0xFFEC4899, 0.30f, 0.28f, 0.32f, -0.24f, 0.28f, -0.08f, -0.10f, 0.26f, 0f, 0.30f, 0.10f, 0.08f, -0.08f, 0.14f),
        BaseGrade("nn_tokyo", "Tokyo Neon Rain", "Night & Neon Cyber", ColorFilterPreset.CYBER_NEON, ColorLutPreset.CYBERPUNK_NEON, 0xFF0E7490, 0xFFF43F5E, 0.28f, 0.22f, 0.26f, -0.28f, 0.18f, -0.12f, 0.02f, 0.22f, 0.04f, 0.28f, 0.14f),
        BaseGrade("nn_synthwave", "Synthwave Violet", "Night & Neon Cyber", ColorFilterPreset.CYBER_NEON, ColorLutPreset.ANIME_VIBRANT, 0xFF7C3AED, 0xFFEC4899, 0.24f, 0.30f, 0.30f, -0.18f, 0.34f, 0.04f, 0.00f, 0.18f, 0.06f, 0.24f, 0.08f),
        BaseGrade("nn_emerald_matrix", "Emerald Code", "Night & Neon Cyber", ColorFilterPreset.COOL_SLATE, ColorLutPreset.MOODY_DARK, 0xFF065F46, 0xFF10B981, 0.32f, 0.08f, 0.16f, -0.20f, -0.32f, -0.10f, -0.14f, 0.26f, 0f, 0.34f, 0.12f),
        BaseGrade("nn_midnight_drive", "Midnight Car Drive", "Night & Neon Cyber", ColorFilterPreset.COOL_SLATE, ColorLutPreset.TEAL_ORANGE, 0xFF0F172A, 0xFF38BDF8, 0.34f, 0.12f, 0.18f, -0.32f, 0.04f, -0.06f, -0.22f, 0.24f, 0.02f, 0.36f, 0.14f),
        BaseGrade("nn_laser_club", "Laser Club Pulse", "Night & Neon Cyber", ColorFilterPreset.CYBER_NEON, ColorLutPreset.CYBERPUNK_NEON, 0xFF4F46E5, 0xFF00E5FF, 0.32f, 0.34f, 0.34f, -0.22f, 0.22f, 0.06f, -0.12f, 0.28f, 0f, 0.28f, 0.06f),
        BaseGrade("nn_blade_amber", "Blade Runner Haze", "Night & Neon Cyber", ColorFilterPreset.CINEMATIC, ColorLutPreset.TEAL_ORANGE, 0xFF164E63, 0xFFF59E0B, 0.26f, 0.16f, 0.20f, -0.10f, -0.06f, -0.16f, -0.08f, 0.18f, 0.14f, 0.34f, 0.18f),

        // 5. Moody & Dark Film
        BaseGrade("md_obsidian", "Obsidian Dark", "Moody & Dark Film", ColorFilterPreset.NOIR, ColorLutPreset.MOODY_DARK, 0xFF090D16, 0xFF334155, 0.32f, -0.24f, -0.10f, -0.12f, 0.00f, -0.22f, -0.24f, 0.24f, 0.06f, 0.38f, 0.16f),
        BaseGrade("md_forest", "Moody Pine Forest", "Moody & Dark Film", ColorFilterPreset.COOL_SLATE, ColorLutPreset.MOODY_DARK, 0xFF14532D, 0xFF3F6212, 0.22f, -0.18f, 0.04f, -0.08f, -0.18f, -0.16f, -0.10f, 0.18f, 0.10f, 0.28f, 0.12f),
        BaseGrade("md_espresso", "Espresso Shadow", "Moody & Dark Film", ColorFilterPreset.VINTAGE, ColorLutPreset.WARM_VINTAGE, 0xFF451A03, 0xFF92400E, 0.24f, -0.16f, 0.00f, 0.18f, 0.04f, -0.18f, -0.18f, 0.14f, 0.12f, 0.32f, 0.16f),
        BaseGrade("md_slate_storm", "Slate Storm", "Moody & Dark Film", ColorFilterPreset.COOL_SLATE, ColorLutPreset.BLEACH_BYPASS, 0xFF1E293B, 0xFF64748B, 0.26f, -0.28f, -0.12f, -0.24f, 0.02f, -0.16f, -0.16f, 0.26f, 0.06f, 0.30f, 0.14f),
        BaseGrade("md_gothic", "Gothic Velvet", "Moody & Dark Film", ColorFilterPreset.CINEMATIC, ColorLutPreset.MOODY_DARK, 0xFF3B0764, 0xFF1E293B, 0.30f, -0.14f, 0.04f, -0.10f, 0.18f, -0.20f, -0.22f, 0.20f, 0.08f, 0.40f, 0.18f),
        BaseGrade("md_charcoal", "Charcoal Matte", "Moody & Dark Film", ColorFilterPreset.NOIR, ColorLutPreset.MATTE_CREAM, 0xFF18181B, 0xFF52525B, 0.16f, -0.34f, -0.16f, -0.06f, 0.00f, -0.18f, 0.08f, 0.16f, 0.24f, 0.26f, 0.16f),
        BaseGrade("md_midnight_sea", "Midnight Ocean", "Moody & Dark Film", ColorFilterPreset.COOL_SLATE, ColorLutPreset.MOODY_DARK, 0xFF0C4A6E, 0xFF0F172A, 0.26f, -0.12f, 0.08f, -0.30f, -0.04f, -0.14f, -0.14f, 0.20f, 0.06f, 0.34f, 0.10f),

        // 6. B&W & Silver Noir
        BaseGrade("bw_noir_hard", "Classic Film Noir", "B&W & Silver Noir", ColorFilterPreset.NOIR, ColorLutPreset.BW_NOIR, 0xFF020617, 0xFFE2E8F0, 0.42f, -1.0f, 0f, 0f, 0f, 0.10f, -0.26f, 0.28f, 0.00f, 0.36f, 0.22f),
        BaseGrade("bw_leica", "Leica Monochrom", "B&W & Silver Noir", ColorFilterPreset.NOIR, ColorLutPreset.BW_NOIR, 0xFF0F172A, 0xFFF8FAFC, 0.28f, -1.0f, 0f, 0f, 0f, -0.06f, -0.08f, 0.34f, 0.04f, 0.18f, 0.14f),
        BaseGrade("bw_silver_gel", "Silver Gelatin", "B&W & Silver Noir", ColorFilterPreset.NOIR, ColorLutPreset.BW_NOIR, 0xFF1E293B, 0xFFCBD5E1, 0.20f, -1.0f, 0f, 0.04f, 0f, -0.10f, 0.14f, 0.16f, 0.16f, 0.22f, 0.20f),
        BaseGrade("bw_sepia", "Warm Sepia Arch", "B&W & Silver Noir", ColorFilterPreset.VINTAGE, ColorLutPreset.BW_NOIR, 0xFF451A03, 0xFFD6D3D1, 0.18f, -0.78f, 0f, 0.34f, 0.04f, -0.08f, 0.10f, 0.10f, 0.18f, 0.28f, 0.24f),
        BaseGrade("bw_cyanotype", "Blue Cyanotype", "B&W & Silver Noir", ColorFilterPreset.COOL_SLATE, ColorLutPreset.BW_NOIR, 0xFF0C4A6E, 0xFFBAE6FD, 0.24f, -0.70f, 0f, -0.40f, -0.04f, -0.08f, 0.04f, 0.16f, 0.12f, 0.24f, 0.18f),
        BaseGrade("bw_fade_art", "Matte Fine Art", "B&W & Silver Noir", ColorFilterPreset.NOIR, ColorLutPreset.MATTE_CREAM, 0xFF27272A, 0xFFD4D4D8, 0.10f, -1.0f, 0f, 0f, 0f, -0.14f, 0.26f, 0.08f, 0.30f, 0.18f, 0.14f),
        BaseGrade("bw_gritty", "Gritty Street 400", "B&W & Silver Noir", ColorFilterPreset.NOIR, ColorLutPreset.BLEACH_BYPASS, 0xFF09090B, 0xFFA1A1AA, 0.38f, -1.0f, 0f, 0f, 0f, 0.04f, -0.18f, 0.40f, 0.02f, 0.30f, 0.36f),

        // 7. Vintage & 90s Analog
        BaseGrade("vt_portra", "Portra 400 Soft", "Vintage & 90s Analog", ColorFilterPreset.VINTAGE, ColorLutPreset.WARM_VINTAGE, 0xFF92400E, 0xFFFDE68A, 0.08f, -0.04f, 0.10f, 0.16f, 0.06f, -0.16f, 0.18f, 0.04f, 0.16f, 0.12f, 0.18f),
        BaseGrade("vt_super8", "Super 8 Home", "Vintage & 90s Analog", ColorFilterPreset.VINTAGE, ColorLutPreset.WARM_VINTAGE, 0xFF78350F, 0xFFFDBA74, 0.18f, -0.12f, 0.06f, 0.26f, 0.04f, -0.10f, 0.10f, 0.08f, 0.20f, 0.30f, 0.34f),
        BaseGrade("vt_fuji_green", "Fuji Superia Green", "Vintage & 90s Analog", ColorFilterPreset.VINTAGE, ColorLutPreset.MATTE_CREAM, 0xFF065F46, 0xFFFDE68A, 0.12f, -0.06f, 0.08f, -0.06f, -0.14f, -0.12f, 0.16f, 0.06f, 0.18f, 0.16f, 0.22f),
        BaseGrade("vt_polaroid", "Polaroid 600 Fade", "Vintage & 90s Analog", ColorFilterPreset.VINTAGE, ColorLutPreset.WARM_VINTAGE, 0xFF57534E, 0xFFFEF08A, 0.04f, -0.16f, 0.02f, 0.18f, 0.08f, 0.06f, 0.24f, -0.04f, 0.28f, 0.24f, 0.20f),
        BaseGrade("vt_vhs_1994", "VHS 1994 Cam", "Vintage & 90s Analog", ColorFilterPreset.VINTAGE, ColorLutPreset.WARM_VINTAGE, 0xFF4C1D95, 0xFFF59E0B, 0.16f, 0.10f, 0.04f, 0.10f, 0.12f, -0.04f, 0.14f, -0.12f, 0.22f, 0.26f, 0.36f),
        BaseGrade("vt_cinestill", "CineStill 800T", "Vintage & 90s Analog", ColorFilterPreset.CYBER_NEON, ColorLutPreset.TEAL_ORANGE, 0xFF0E7490, 0xFFFB7185, 0.24f, 0.14f, 0.18f, -0.22f, 0.08f, -0.04f, 0.08f, 0.14f, 0.08f, 0.22f, 0.26f),
        BaseGrade("vt_ektachrome", "Ektachrome Slide", "Vintage & 90s Analog", ColorFilterPreset.VIBRANT, ColorLutPreset.KODAK_2383, 0xFF0284C7, 0xFFF43F5E, 0.26f, 0.20f, 0.22f, -0.04f, 0.04f, -0.08f, 0.00f, 0.18f, 0.04f, 0.20f, 0.20f),

        // 8. Portrait & Skin Glow
        BaseGrade("pt_porcelain", "Porcelain Beauty", "Portrait & Skin Glow", ColorFilterPreset.ORIGINAL, ColorLutPreset.CRISP_VLOG, 0xFFFFE4E6, 0xFFFDA4AF, 0.06f, -0.04f, 0.12f, 0.06f, 0.06f, -0.08f, 0.18f, -0.04f, 0.06f, 0.08f, 0.02f, 0f, 0f, 0f, 0.55f, 0.42f),
        BaseGrade("pt_warm_skin", "Warm Caramel Skin", "Portrait & Skin Glow", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.GOLDEN_HOUR, 0xFFD97706, 0xFFFDE68A, 0.10f, 0.06f, 0.18f, 0.18f, 0.02f, -0.10f, 0.16f, 0.02f, 0.04f, 0.12f, 0.04f, 0f, 0f, 0f, 0.45f, 0.36f),
        BaseGrade("pt_studio_key", "Studio Softbox", "Portrait & Skin Glow", ColorFilterPreset.ORIGINAL, ColorLutPreset.CRISP_VLOG, 0xFFCBD5E1, 0xFFF8FAFC, 0.12f, 0.02f, 0.14f, 0.02f, 0.02f, -0.12f, 0.20f, 0.08f, 0.04f, 0.10f, 0.00f, 0f, 0f, 0f, 0.48f, 0.60f),
        BaseGrade("pt_editorial", "Vogue Editorial", "Portrait & Skin Glow", ColorFilterPreset.CINEMATIC, ColorLutPreset.MATTE_CREAM, 0xFF57534E, 0xFFFED7AA, 0.18f, -0.08f, 0.10f, 0.08f, 0.04f, -0.14f, 0.10f, 0.14f, 0.14f, 0.18f, 0.10f, 0f, 0f, 0f, 0.38f, 0.35f),
        BaseGrade("pt_rose_glow", "Rose Quartz Glow", "Portrait & Skin Glow", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.MATTE_CREAM, 0xFFEC4899, 0xFFFCE7F3, 0.06f, 0.08f, 0.18f, 0.10f, 0.18f, -0.04f, 0.20f, 0.00f, 0.12f, 0.10f, 0.04f, 0f, 0f, 0f, 0.52f, 0.45f),
        BaseGrade("pt_podcast", "Clean Podcast Pro", "Portrait & Skin Glow", ColorFilterPreset.ORIGINAL, ColorLutPreset.CRISP_VLOG, 0xFF0284C7, 0xFFE0F2FE, 0.14f, 0.04f, 0.16f, -0.02f, 0.02f, -0.12f, 0.16f, 0.16f, 0.00f, 0.12f, 0.00f, 0f, 0f, 0f, 0.32f, 0.38f),
        BaseGrade("pt_golden_selfie", "Golden Ringlight", "Portrait & Skin Glow", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.GOLDEN_HOUR, 0xFFF59E0B, 0xFFFEF9C3, 0.10f, 0.08f, 0.20f, 0.20f, 0.04f, -0.06f, 0.22f, 0.06f, 0.02f, 0.10f, 0.02f, 0f, 0f, 0f, 0.58f, 0.55f),

        // 9. HDR & Clarity Pop
        BaseGrade("hd_ultra_4k", "4K HDR Ultra", "HDR & Clarity Pop", ColorFilterPreset.VIBRANT, ColorLutPreset.CRISP_VLOG, 0xFF0284C7, 0xFF22D3EE, 0.28f, 0.20f, 0.28f, 0.02f, 0.00f, -0.24f, 0.26f, 0.42f, 0.00f, 0.12f, 0.00f),
        BaseGrade("hd_sports", "Cricket Broadcast", "HDR & Clarity Pop", ColorFilterPreset.VIBRANT, ColorLutPreset.CRISP_VLOG, 0xFF16A34A, 0xFF38BDF8, 0.24f, 0.28f, 0.32f, 0.04f, -0.02f, -0.18f, 0.20f, 0.36f, 0.00f, 0.08f, 0.00f),
        BaseGrade("hd_food", "Food Porn Pop", "HDR & Clarity Pop", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.GOLDEN_HOUR, 0xFFEA580C, 0xFF22C55E, 0.20f, 0.30f, 0.34f, 0.16f, 0.02f, -0.12f, 0.18f, 0.28f, 0.00f, 0.10f, 0.00f),
        BaseGrade("hd_automotive", "Supercar Metal", "HDR & Clarity Pop", ColorFilterPreset.CINEMATIC, ColorLutPreset.BLEACH_BYPASS, 0xFF0F172A, 0xFF00E5FF, 0.36f, 0.08f, 0.20f, -0.10f, 0.00f, -0.20f, 0.16f, 0.48f, 0.00f, 0.24f, 0.04f),
        BaseGrade("hd_travel_drone", "Drone Landscape", "HDR & Clarity Pop", ColorFilterPreset.VIBRANT, ColorLutPreset.TEAL_ORANGE, 0xFF0EA5E9, 0xFF10B981, 0.22f, 0.22f, 0.30f, 0.02f, -0.02f, -0.28f, 0.24f, 0.38f, 0.00f, 0.12f, 0.00f),
        BaseGrade("hd_tech_review", "Crisp Tech Desk", "HDR & Clarity Pop", ColorFilterPreset.COOL_SLATE, ColorLutPreset.CRISP_VLOG, 0xFF334155, 0xFF38BDF8, 0.22f, 0.08f, 0.18f, -0.08f, 0.02f, -0.14f, 0.16f, 0.40f, 0.00f, 0.10f, 0.00f),
        BaseGrade("hd_gym", "Gym Beast Grit", "HDR & Clarity Pop", ColorFilterPreset.NOIR, ColorLutPreset.BLEACH_BYPASS, 0xFF18181B, 0xFFF97316, 0.38f, -0.14f, 0.10f, -0.06f, 0.00f, -0.16f, 0.10f, 0.52f, 0.00f, 0.30f, 0.12f),

        // 10. Pastel & Matte Cream
        BaseGrade("pm_korean_cafe", "Korean Cafe Latte", "Pastel & Matte Cream", ColorFilterPreset.VINTAGE, ColorLutPreset.MATTE_CREAM, 0xFFD6D3D1, 0xFFFED7AA, 0.02f, -0.16f, 0.04f, 0.16f, 0.04f, -0.18f, 0.26f, -0.04f, 0.28f, 0.08f, 0.06f),
        BaseGrade("pm_mint_milk", "Mint Milk Tea", "Pastel & Matte Cream", ColorFilterPreset.COOL_SLATE, ColorLutPreset.MATTE_CREAM, 0xFF6EE7B7, 0xFFF0FDFA, 0.04f, -0.14f, 0.06f, -0.14f, -0.10f, -0.14f, 0.24f, -0.02f, 0.26f, 0.06f, 0.04f),
        BaseGrade("pm_lavender", "Lavender Cloud", "Pastel & Matte Cream", ColorFilterPreset.CYBER_NEON, ColorLutPreset.MATTE_CREAM, 0xFFC4B5FD, 0xFFF5F3FF, 0.04f, -0.10f, 0.10f, -0.12f, 0.20f, -0.10f, 0.24f, -0.06f, 0.28f, 0.08f, 0.06f),
        BaseGrade("pm_sakura", "Sakura Blossom", "Pastel & Matte Cream", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.MATTE_CREAM, 0xFFFBCFE8, 0xFFFFF1F2, 0.02f, -0.06f, 0.12f, 0.08f, 0.22f, -0.08f, 0.26f, -0.04f, 0.24f, 0.06f, 0.04f),
        BaseGrade("pm_matcha", "Matcha Aesthetic", "Pastel & Matte Cream", ColorFilterPreset.VINTAGE, ColorLutPreset.MATTE_CREAM, 0xFF84CC16, 0xFFECFCCB, 0.06f, -0.12f, 0.08f, 0.04f, -0.16f, -0.14f, 0.22f, 0.00f, 0.26f, 0.10f, 0.08f),
        BaseGrade("pm_butter_cream", "Butter Cream", "Pastel & Matte Cream", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.WARM_VINTAGE, 0xFFFEF08A, 0xFFFFFBEB, 0.04f, -0.10f, 0.08f, 0.22f, 0.00f, -0.12f, 0.24f, -0.02f, 0.26f, 0.08f, 0.06f),
        BaseGrade("pm_sky_airy", "Airy Sky Minimal", "Pastel & Matte Cream", ColorFilterPreset.COOL_SLATE, ColorLutPreset.CRISP_VLOG, 0xFFBAE6FD, 0xFFF0F9FF, 0.04f, -0.08f, 0.10f, -0.16f, 0.02f, -0.16f, 0.28f, 0.00f, 0.22f, 0.04f, 0.02f),

        // 11. Seasonal & Weather Tone
        BaseGrade("sw_winter_ice", "Winter Frost Ice", "Seasonal & Weather Tone", ColorFilterPreset.COOL_SLATE, ColorLutPreset.ARRI_REC709, 0xFF0284C7, 0xFFE0F2FE, 0.14f, -0.18f, 0.06f, -0.34f, 0.00f, -0.08f, 0.14f, 0.16f, 0.12f, 0.14f, 0.06f),
        BaseGrade("sw_autumn", "Autumn Maple", "Seasonal & Weather Tone", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.WARM_VINTAGE, 0xFFC2410C, 0xFFF59E0B, 0.18f, 0.18f, 0.20f, 0.30f, 0.08f, -0.12f, 0.06f, 0.14f, 0.06f, 0.18f, 0.10f),
        BaseGrade("sw_spring_bloom", "Spring Fresh", "Seasonal & Weather Tone", ColorFilterPreset.VIBRANT, ColorLutPreset.CRISP_VLOG, 0xFF22C55E, 0xFFFDA4AF, 0.10f, 0.22f, 0.26f, 0.06f, -0.04f, -0.06f, 0.18f, 0.12f, 0.04f, 0.06f, 0.02f),
        BaseGrade("sw_monsoon_mist", "Monsoon Mist", "Seasonal & Weather Tone", ColorFilterPreset.COOL_SLATE, ColorLutPreset.MOODY_DARK, 0xFF0F766E, 0xFF94A3B8, 0.16f, -0.14f, 0.04f, -0.22f, -0.08f, -0.14f, 0.08f, 0.14f, 0.18f, 0.22f, 0.12f),
        BaseGrade("sw_desert_heat", "Desert Mirage", "Seasonal & Weather Tone", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.GOLDEN_HOUR, 0xFFD97706, 0xFFFDE68A, 0.20f, 0.10f, 0.16f, 0.42f, 0.02f, -0.08f, 0.08f, 0.18f, 0.10f, 0.18f, 0.10f),
        BaseGrade("sw_nordic_fog", "Nordic Cold Fog", "Seasonal & Weather Tone", ColorFilterPreset.COOL_SLATE, ColorLutPreset.BLEACH_BYPASS, 0xFF475569, 0xFFCBD5E1, 0.12f, -0.32f, -0.10f, -0.28f, -0.04f, -0.16f, 0.16f, 0.10f, 0.24f, 0.20f, 0.12f),
        BaseGrade("sw_jungle", "Deep Rainforest", "Seasonal & Weather Tone", ColorFilterPreset.CINEMATIC, ColorLutPreset.KODAK_2383, 0xFF14532D, 0xFF22C55E, 0.22f, 0.14f, 0.20f, -0.06f, -0.20f, -0.14f, 0.02f, 0.24f, 0.04f, 0.24f, 0.08f),

        // 12. RGB Split-Tone & Curves
        BaseGrade("rg_cyan_red", "Cyan/Red Split", "RGB Split-Tone & Curves", ColorFilterPreset.CYBER_NEON, ColorLutPreset.TEAL_ORANGE, 0xFF06B6D4, 0xFFEF4444, 0.24f, 0.16f, 0.18f, -0.04f, 0.04f, 0f, 0f, 0.16f, 0.04f, 0.20f, 0.06f, 0.16f, -0.06f, 0.10f),
        BaseGrade("rg_amber_indigo", "Amber/Indigo Curve", "RGB Split-Tone & Curves", ColorFilterPreset.CINEMATIC, ColorLutPreset.KODAK_2383, 0xFF4338CA, 0xFFF59E0B, 0.26f, 0.14f, 0.16f, 0.08f, 0.04f, -0.08f, -0.04f, 0.14f, 0.06f, 0.22f, 0.08f, 0.12f, 0.02f, -0.12f),
        BaseGrade("rg_emerald_pink", "Emerald/Rose Split", "RGB Split-Tone & Curves", ColorFilterPreset.VIBRANT, ColorLutPreset.ANIME_VIBRANT, 0xFF10B981, 0xFFEC4899, 0.22f, 0.20f, 0.22f, -0.06f, 0.10f, 0f, 0.06f, 0.12f, 0.06f, 0.16f, 0.04f, 0.10f, 0.10f, -0.04f),
        BaseGrade("rg_gold_teal", "Gold/Teal S-Curve", "RGB Split-Tone & Curves", ColorFilterPreset.TEAL_ORANGE, ColorLutPreset.TEAL_ORANGE, 0xFF0D9488, 0xFFFACC15, 0.28f, 0.18f, 0.20f, 0.10f, -0.04f, -0.10f, 0.04f, 0.18f, 0.02f, 0.18f, 0.04f, 0.08f, 0.04f, -0.10f),
        BaseGrade("rg_violet_lime", "Violet/Lime Acid", "RGB Split-Tone & Curves", ColorFilterPreset.CYBER_NEON, ColorLutPreset.CYBERPUNK_NEON, 0xFF7C3AED, 0xFF84CC16, 0.26f, 0.28f, 0.26f, -0.14f, 0.16f, 0f, 0f, 0.20f, 0f, 0.20f, 0.06f, -0.08f, 0.14f, 0.12f),
        BaseGrade("rg_sunset_blue", "Sunset/Blue Matte", "RGB Split-Tone & Curves", ColorFilterPreset.WARM_SUNSET, ColorLutPreset.MATTE_CREAM, 0xFF2563EB, 0xFFFB923C, 0.14f, 0.12f, 0.16f, 0.12f, 0.06f, -0.10f, 0.16f, 0.08f, 0.20f, 0.14f, 0.08f, 0.14f, -0.02f, 0.08f),
        BaseGrade("rg_copper_steel", "Copper & Steel", "RGB Split-Tone & Curves", ColorFilterPreset.CINEMATIC, ColorLutPreset.BLEACH_BYPASS, 0xFF475569, 0xFFD97706, 0.30f, -0.04f, 0.10f, 0.06f, -0.02f, -0.12f, -0.08f, 0.24f, 0.06f, 0.24f, 0.12f, 0.10f, -0.02f, -0.08f)
    )

    val presets: List<FxVaultPreset> by lazy {
        buildList(bases.size * variants.size) {
            bases.forEach { b ->
                variants.forEach { v ->
                    add(
                        FxVaultPreset(
                            id = "vc_${b.key}_${v.key}",
                            name = if (v.key == "natural") b.name else "${b.name} ${v.suffix}",
                            superCategory = FxSuperCategory.COLOR_LIGHTING,
                            subCategory = b.subCat,
                            badge = v.badge,
                            swatchA = b.swatchA,
                            swatchB = b.swatchB,
                            payload = FxVaultPayload.ColorLighting(
                                filterPreset = b.filter,
                                filterIntensity = (0.78f * v.lutScale).coerceIn(0.35f, 1.0f),
                                lutPreset = b.lut,
                                lutIntensity = v.lutScale.coerceIn(0.35f, 1.0f),
                                exposure = v.expDelta.coerceIn(-1f, 1f),
                                contrast = (b.contrast + v.contrastDelta).coerceIn(-1f, 1f),
                                brightness = (v.expDelta * 0.45f).coerceIn(-1f, 1f),
                                highlights = b.highlights.coerceIn(-1f, 1f),
                                shadows = b.shadows.coerceIn(-1f, 1f),
                                saturation = (b.saturation + v.satDelta).coerceIn(-1f, 1f),
                                vibrance = (b.vibrance + v.satDelta * 0.5f).coerceIn(-1f, 1f),
                                temperature = (b.temp + v.tempDelta).coerceIn(-1f, 1f),
                                tint = b.tint.coerceIn(-1f, 1f),
                                clarity = (b.clarity + v.clarityAdd).coerceIn(0f, 1f),
                                sharpen = (b.clarity * 0.6f + v.clarityAdd * 0.4f).coerceIn(0f, 1f),
                                fade = b.fade.coerceIn(0f, 1f),
                                vignette = (b.vignette + v.vignetteAdd).coerceIn(0f, 1f),
                                filmGrain = b.grain.coerceIn(0f, 1f),
                                redMidShift = b.redShift.coerceIn(-0.4f, 0.4f),
                                greenMidShift = b.greenShift.coerceIn(-0.4f, 0.4f),
                                blueMidShift = b.blueShift.coerceIn(-0.4f, 0.4f),
                                skinSmooth = b.skinSmooth.coerceIn(0f, 1f),
                                faceRelight = b.relight.coerceIn(0f, 1f)
                            )
                        )
                    )
                }
            }
        }
    }
}
