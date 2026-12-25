package com.example.model.vault

import com.example.model.VideoEffectType

/**
 * 332 real VFX / CGI & Particle Effects across 10 sub-categories.
 * Every preset applies a real GPU particle/aura/4D/lighting shader [VideoEffectType] with
 * calibrated intensity, speed, frequency, radius, and tint hex.
 */
object VaultVfxParticleCatalog {

    private data class VfxBase(
        val key: String,
        val name: String,
        val subCat: String,
        val fx: VideoEffectType,
        val tint: Long,
        val swatchB: Long
    )

    private data class VfxTier(
        val key: String,
        val suffix: String,
        val badge: String,
        val intScale: Float,
        val spdScale: Float,
        val freq: Float,
        val radius: Float
    )

    private val tiers = listOf(
        VfxTier("light", "Ambient", "Low", 0.48f, 0.58f, 0.32f, 0.42f),
        VfxTier("cinema", "Cinema", "Mid", 0.76f, 0.85f, 0.52f, 0.58f),
        VfxTier("epic", "Epic", "High", 0.96f, 1.12f, 0.74f, 0.74f),
        VfxTier("storm", "Overdrive", "Max", 1.15f, 1.38f, 0.92f, 0.90f)
    )

    // 83 curated VFX/CGI bases × 4 energy tiers = 332 real presets
    private val bases: List<VfxBase> = listOf(
        // 1. Fire, Sparks & Embers (8)
        VfxBase("fe_fire", "Inferno Fire", "Fire, Sparks & Embers", VideoEffectType.FIRE_FX, 0xFFF97316, 0xFF7F1D1D),
        VfxBase("fe_ember_o", "Rising Orange Embers", "Fire, Sparks & Embers", VideoEffectType.EMBER_RISE_ORANGE, 0xFFEA580C, 0xFF450A0A),
        VfxBase("fe_ember_g", "Golden Ember Drift", "Fire, Sparks & Embers", VideoEffectType.EMBER_RISE_GOLD, 0xFFFACC15, 0xFF78350F),
        VfxBase("fe_spark", "Spark Burst", "Fire, Sparks & Embers", VideoEffectType.SPARK_FX, 0xFFFDE047, 0xFFEA580C),
        VfxBase("fe_spark_c", "Cyan Welding Sparks", "Fire, Sparks & Embers", VideoEffectType.ULTRA_SPARK_CYAN, 0xFF00E5FF, 0xFF0F172A),
        VfxBase("fe_spark_r", "Ruby Flame Sparks", "Fire, Sparks & Embers", VideoEffectType.ULTRA_SPARK_RUBY, 0xFFF43F5E, 0xFF450A0A),
        VfxBase("fe_ash", "Volcanic Ash Drift", "Fire, Sparks & Embers", VideoEffectType.ASH_DRIFT_DARK, 0xFF94A3B8, 0xFF18181B),
        VfxBase("fe_halo_f", "Fire Halo Body", "Fire, Sparks & Embers", VideoEffectType.BODY_FIRE_HALO, 0xFFF97316, 0xFF450A0A),

        // 2. Lightning & Electric (8)
        VfxBase("le_bolt", "Storm Lightning", "Lightning & Electric", VideoEffectType.LIGHTNING_FX, 0xFF00E5FF, 0xFF1E3A8A),
        VfxBase("le_elec", "High-Volt Electric", "Lightning & Electric", VideoEffectType.ELECTRIC_FX, 0xFF38BDF8, 0xFF312E81),
        VfxBase("le_arc_p", "Plasma Arc Purple", "Lightning & Electric", VideoEffectType.ELECTRIC_ARC_PURPLE, 0xFFA855F7, 0xFF1E1B4B),
        VfxBase("le_arc_g", "Thunder Arc Gold", "Lightning & Electric", VideoEffectType.ELECTRIC_ARC_GOLD, 0xFFFACC15, 0xFF713F12),
        VfxBase("le_arc_r", "Crimson Voltage Arc", "Lightning & Electric", VideoEffectType.ELECTRIC_ARC_RED, 0xFFEF4444, 0xFF450A0A),
        VfxBase("le_eye", "Lightning Eyes VFX", "Lightning & Electric", VideoEffectType.LIGHTNING_EYE, 0xFF00E5FF, 0xFF0F172A),
        VfxBase("le_laser_e", "Laser Eyes Beam", "Lightning & Electric", VideoEffectType.LASER_EYES, 0xFFEF4444, 0xFF18181B),
        VfxBase("le_shock", "Shockwave Pulse", "Lightning & Electric", VideoEffectType.SHOCKWAVE_FX, 0xFF22D3EE, 0xFF4F46E5),

        // 3. Rain, Snow & Storm (8)
        VfxBase("rs_rain", "Cinema Rain", "Rain, Snow & Storm", VideoEffectType.RAIN_FX, 0xFF7DD3FC, 0xFF0F172A),
        VfxBase("rs_monsoon", "Monsoon Heavy Rain", "Rain, Snow & Storm", VideoEffectType.MONSOON_HEAVY_RAIN, 0xFF0EA5E9, 0xFF0C4A6E),
        VfxBase("rs_drizzle", "Soft Drizzle Mist", "Rain, Snow & Storm", VideoEffectType.RAIN_DRIZZLE_SOFT, 0xFFBAE6FD, 0xFF1E293B),
        VfxBase("rs_neon_r", "Neon Street Rain", "Rain, Snow & Storm", VideoEffectType.RAIN_NEON_STREET, 0xFFEC4899, 0xFF0E7490),
        VfxBase("rs_gold_r", "Golden Light Rain", "Rain, Snow & Storm", VideoEffectType.ULTRA_RAIN_GOLD, 0xFFFACC15, 0xFF422006),
        VfxBase("rs_snow", "Winter Snowfall", "Rain, Snow & Storm", VideoEffectType.SNOW_FX, 0xFFF8FAFC, 0xFF334155),
        VfxBase("rs_blizz", "Arctic Blizzard", "Rain, Snow & Storm", VideoEffectType.SNOW_BLIZZARD, 0xFFE0F2FE, 0xFF0F172A),
        VfxBase("rs_gentle", "Gentle Snowflakes", "Rain, Snow & Storm", VideoEffectType.SNOW_WINTER_GENTLE, 0xFFBAE6FD, 0xFF1E3A8A),

        // 4. Fog, Smoke & Atmosphere (8)
        VfxBase("fs_fog", "Ambient Fog Layer", "Fog, Smoke & Atmosphere", VideoEffectType.FOG_FX, 0xFFCBD5E1, 0xFF1E293B),
        VfxBase("fs_mist", "Morning Valley Mist", "Fog, Smoke & Atmosphere", VideoEffectType.FOG_MORNING_MIST, 0xFFE2E8F0, 0xFF334155),
        VfxBase("fs_horror", "Horror Dense Fog", "Fog, Smoke & Atmosphere", VideoEffectType.FOG_HORROR_DENSE, 0xFF64748B, 0xFF020617),
        VfxBase("fs_smoke", "Stage Smoke Plume", "Fog, Smoke & Atmosphere", VideoEffectType.SMOKE_FX, 0xFF94A3B8, 0xFF0F172A),
        VfxBase("fs_sm_c", "Concert Smoke Cyan", "Fog, Smoke & Atmosphere", VideoEffectType.SMOKE_CONCERT_CYAN, 0xFF00E5FF, 0xFF083344),
        VfxBase("fs_sm_p", "Concert Smoke Pink", "Fog, Smoke & Atmosphere", VideoEffectType.SMOKE_CONCERT_PINK, 0xFFEC4899, 0xFF500724),
        VfxBase("fs_sm_g", "Royal Golden Smoke", "Fog, Smoke & Atmosphere", VideoEffectType.SMOKE_GOLDEN_SUN, 0xFFF59E0B, 0xFF451A03),
        VfxBase("fs_aurora", "Aurora Sky Mist", "Fog, Smoke & Atmosphere", VideoEffectType.AURORA_MIST_GREEN, 0xFF10B981, 0xFF0F172A),

        // 5. Bokeh, Dust & Fireflies (8)
        VfxBase("bd_dust", "Floating Dust Motes", "Bokeh, Dust & Fireflies", VideoEffectType.DUST_PARTICLES, 0xFFFDE68A, 0xFF1E293B),
        VfxBase("bd_sun_d", "Sunbeam Dust Float", "Bokeh, Dust & Fireflies", VideoEffectType.DUST_SUNBEAM_MOTE, 0xFFFEF08A, 0xFF78350F),
        VfxBase("bd_firefly", "Magic Fireflies", "Bokeh, Dust & Fireflies", VideoEffectType.FIREFLIES_FX, 0xFFFACC15, 0xFF14532D),
        VfxBase("bd_bokeh_g", "Gold Bokeh Rain", "Bokeh, Dust & Fireflies", VideoEffectType.GOLD_BOKEH_RAIN, 0xFFF59E0B, 0xFF451A03),
        VfxBase("bd_bokeh_p", "Neon Pink Bokeh", "Bokeh, Dust & Fireflies", VideoEffectType.BOKEH_NEON_PINK, 0xFFEC4899, 0xFF4A044E),
        VfxBase("bd_bokeh_i", "Arctic Ice Bokeh", "Bokeh, Dust & Fireflies", VideoEffectType.BOKEH_ARCTIC_ICE, 0xFF7DD3FC, 0xFF0C4A6E),
        VfxBase("bd_bubble", "Floating Bubbles", "Bokeh, Dust & Fireflies", VideoEffectType.BUBBLE_FX, 0xFFBAE6FD, 0xFF1E3A8A),
        VfxBase("bd_stardust", "Cosmic Stardust", "Bokeh, Dust & Fireflies", VideoEffectType.INTO_STARDUST, 0xFFE879F9, 0xFF312E81),

        // 6. Fireworks & Confetti (8)
        VfxBase("fc_fw", "Sky Fireworks Burst", "Fireworks & Confetti", VideoEffectType.FIREWORKS_FX, 0xFFF97316, 0xFF1E1B4B),
        VfxBase("fc_conf", "Party Confetti", "Fireworks & Confetti", VideoEffectType.CONFETTI_FX, 0xFFEC4899, 0xFFFACC15),
        VfxBase("fc_hearts", "Floating Hearts", "Fireworks & Confetti", VideoEffectType.HEARTS_FX, 0xFFF43F5E, 0xFF881337),
        VfxBase("fc_bling", "Diamond Bling FX", "Fireworks & Confetti", VideoEffectType.BLING_FX, 0xFFFFFFFF, 0xFF334155),
        VfxBase("fc_fairy", "Fairy Wand Sparkle", "Fireworks & Confetti", VideoEffectType.FAIRY_WAND, 0xFFFDE047, 0xFFA855F7),
        VfxBase("fc_butter", "Dream Butterflies", "Fireworks & Confetti", VideoEffectType.BUTTERFLY_FX, 0xFF38BDF8, 0xFF581C87),
        VfxBase("fc_star_b", "Starburst Twinkle", "Fireworks & Confetti", VideoEffectType.SPARKLE_STARBURST, 0xFFFEF08A, 0xFF1E293B),
        VfxBase("fc_comet", "Starlight Comet", "Fireworks & Confetti", VideoEffectType.STARLIGHT_COMET, 0xFF7DD3FC, 0xFF312E81),

        // 7. Light Leaks & Lens Flare (9)
        VfxBase("ll_leak", "Warm Light Leaks", "Light Leaks & Lens Flare", VideoEffectType.WARM_LIGHT_LEAK, 0xFFF97316, 0xFF451A03),
        VfxBase("ll_flare", "Anamorphic Flare", "Light Leaks & Lens Flare", VideoEffectType.LENS_FLARE, 0xFF38BDF8, 0xFF0F172A),
        VfxBase("ll_streak", "Cinema Streak Flare", "Light Leaks & Lens Flare", VideoEffectType.ANAMORPHIC_STREAK, 0xFF00E5FF, 0xFF1E3A8A),
        VfxBase("ll_amber", "Amber Anamorphic", "Light Leaks & Lens Flare", VideoEffectType.ANAMORPHIC_AMBER, 0xFFF59E0B, 0xFF451A03),
        VfxBase("ll_ruby", "Ruby Anamorphic", "Light Leaks & Lens Flare", VideoEffectType.ANAMORPHIC_RUBY, 0xFFF43F5E, 0xFF4C0519),
        VfxBase("ll_sun", "Golden Sun Rays", "Light Leaks & Lens Flare", VideoEffectType.SUN_RAYS, 0xFFFDE047, 0xFF713F12),
        VfxBase("ll_hal", "35mm Red Halation", "Light Leaks & Lens Flare", VideoEffectType.HALATION_35MM_RED, 0xFFEF4444, 0xFF18181B),
        VfxBase("ll_bloom", "Heaven White Bloom", "Light Leaks & Lens Flare", VideoEffectType.BLOOM_HEAVEN_WHITE, 0xFFFFFFFF, 0xFF475569),
        VfxBase("ll_scifi", "Sci-Fi Blue Flare", "Light Leaks & Lens Flare", VideoEffectType.FLARE_SCIFI_BLUE, 0xFF00E5FF, 0xFF172554),

        // 8. Body Aura & Superpower (9)
        VfxBase("ba_aura", "Energy Body Aura", "Body Aura & Superpower", VideoEffectType.AURA_FX, 0xFF00E5FF, 0xFF312E81),
        VfxBase("ba_gold", "Super Saiyan Gold", "Body Aura & Superpower", VideoEffectType.AURA_SUPER_GOLD, 0xFFFACC15, 0xFF78350F),
        VfxBase("ba_blue", "Blue Flame Aura", "Body Aura & Superpower", VideoEffectType.AURA_BLUE_FLAME, 0xFF38BDF8, 0xFF1E3A8A),
        VfxBase("ba_rage", "Crimson Rage Aura", "Body Aura & Superpower", VideoEffectType.AURA_CRIMSON_RAGE, 0xFFEF4444, 0xFF450A0A),
        VfxBase("ba_void", "Purple Void Aura", "Body Aura & Superpower", VideoEffectType.AURA_PURPLE_VOID, 0xFFA855F7, 0xFF2E1065),
        VfxBase("ba_wings", "Angel Gold Wings", "Body Aura & Superpower", VideoEffectType.WINGS_ANGEL_GOLD, 0xFFFDE047, 0xFF422006),
        VfxBase("ba_nwings", "Neon Cyber Wings", "Body Aura & Superpower", VideoEffectType.WINGS_NEON_CYBER, 0xFF00E5FF, 0xFFEC4899),
        VfxBase("ba_clone", "Shadow Clone Trail", "Body Aura & Superpower", VideoEffectType.SHADOW_CLONE, 0xFF6366F1, 0xFF0F172A),
        VfxBase("ba_laser", "Laser Body Scan", "Body Aura & Superpower", VideoEffectType.BODY_LASER_SCAN, 0xFF22C55E, 0xFF052E16),

        // 9. 4D Depth & Hologram (9)
        VfxBase("fd_echo", "4D Time Echo", "4D Depth & Hologram", VideoEffectType.FOUR_D_ECHO_GOLD, 0xFFFACC15, 0xFF1E293B),
        VfxBase("fd_seis", "4D Seismic Bass", "4D Depth & Hologram", VideoEffectType.FOUR_D_SEISMIC_BASS, 0xFFEF4444, 0xFF0F172A),
        VfxBase("fd_para", "4D Depth Parallax", "4D Depth & Hologram", VideoEffectType.FOUR_D_PARALLAX_PRO, 0xFF00E5FF, 0xFF1E3A8A),
        VfxBase("fd_holo", "4D Hologram Warp", "4D Depth & Hologram", VideoEffectType.HOLO_WARP_4D, 0xFF22D3EE, 0xFF7C3AED),
        VfxBase("fd_hpink", "Hologram Pink Pulse", "4D Depth & Hologram", VideoEffectType.FOUR_D_HOLO_PINK, 0xFFEC4899, 0xFF3B0764),
        VfxBase("fd_tun", "Hyperspace Tunnel", "4D Depth & Hologram", VideoEffectType.TUNNEL_VORTEX, 0xFF00E5FF, 0xFF312E81),
        VfxBase("fd_mat", "Matrix Cyber Rain", "4D Depth & Hologram", VideoEffectType.MATRIX_CYBER_RAIN, 0xFF10B981, 0xFF020617),
        VfxBase("fd_therm", "Thermal Infrared", "4D Depth & Hologram", VideoEffectType.THERMAL_MAGMA, 0xFFF97316, 0xFF3B0764),
        VfxBase("fd_xray", "X-Ray Neon Edge", "4D Depth & Hologram", VideoEffectType.XRAY_NEON_EDGE, 0xFF00E5FF, 0xFF020617),

        // 10. Diwali, Holi & Desi VFX (8)
        VfxBase("dh_spark", "Diwali Sparkler Gold", "Diwali, Holi & Desi VFX", VideoEffectType.DIWALI_SPARKLER_GOLD, 0xFFFACC15, 0xFF78350F),
        VfxBase("dh_diya", "Diwali Diya Glow", "Diwali, Holi & Desi VFX", VideoEffectType.DIWALI_DIYA_GLOW, 0xFFF59E0B, 0xFF451A03),
        VfxBase("dh_sky", "Diwali Sky Cracker", "Diwali, Holi & Desi VFX", VideoEffectType.DIWALI_CRACKER_SKY, 0xFFF97316, 0xFF1E1B4B),
        VfxBase("dh_wed_g", "Royal Wedding Gold", "Diwali, Holi & Desi VFX", VideoEffectType.WEDDING_ROYAL_GOLD, 0xFFFDE047, 0xFF7C2D12),
        VfxBase("dh_wed_r", "Wedding Rose Petals", "Diwali, Holi & Desi VFX", VideoEffectType.WEDDING_ROSE_PETAL, 0xFFFB7185, 0xFF881337),
        VfxBase("dh_wed_c", "Champagne Fizz", "Diwali, Holi & Desi VFX", VideoEffectType.WEDDING_CHAMPAGNE, 0xFFFEF3C7, 0xFF78350F),
        VfxBase("dh_holi", "Holi Rainbow Splash", "Diwali, Holi & Desi VFX", VideoEffectType.HOLI_RAINBOW_SPLASH, 0xFFEC4899, 0xFF06B6D4),
        VfxBase("dh_holi_p", "Holi Festival Prism", "Diwali, Holi & Desi VFX", VideoEffectType.HOLI_FEST_PRISM, 0xFFA855F7, 0xFFFACC15)
    )

    val presets: List<FxVaultPreset> by lazy {
        buildList(bases.size * tiers.size) {
            bases.forEach { b ->
                tiers.forEach { t ->
                    add(
                        FxVaultPreset(
                            id = "vv_${b.key}_${t.key}",
                            name = if (t.key == "cinema") b.name else "${b.name} ${t.suffix}",
                            superCategory = FxSuperCategory.VFX_CGI_PARTICLES,
                            subCategory = b.subCat,
                            badge = t.badge,
                            swatchA = b.tint,
                            swatchB = b.swatchB,
                            payload = FxVaultPayload.EffectShader(
                                effectType = b.fx,
                                intensity = (b.fx.defaultIntensity * t.intScale).coerceIn(0.18f, 1.0f),
                                speed = (b.fx.defaultSpeed * t.spdScale).coerceIn(0.12f, 1.0f),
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
