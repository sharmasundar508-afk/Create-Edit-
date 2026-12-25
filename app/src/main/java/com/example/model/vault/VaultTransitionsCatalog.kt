package com.example.model.vault

import com.example.model.TransitionEasing
import com.example.model.TransitionPreset

/**
 * 330 real GPU-powered Transition Effects (33 active [TransitionPreset] shader modes ×
 * 10 distinct timing, easing, intensity, and edge-softness profiles) across 10 sub-categories.
 */
object VaultTransitionsCatalog {

    private data class TimingProfile(
        val key: String,
        val suffix: String,
        val badge: String,
        val durationMs: Long,
        val easing: TransitionEasing,
        val intensity: Float,
        val edgeSoftness: Float,
        val swatchA: Long,
        val swatchB: Long,
        val subCatOverride: String? = null
    )

    private val profiles: List<TimingProfile> = listOf(
        TimingProfile("ultra_snap", "Ultra Snap", "180ms", 180L, TransitionEasing.PUNCH, 1.48f, 0.02f, 0xFF00E5FFL, 0xFF7C3AEDL, "Beat Drop Flash"),
        TimingProfile("beat_punch", "Beat Punch", "280ms", 280L, TransitionEasing.PUNCH, 1.35f, 0.03f, 0xFFEC4899L, 0xFFF59E0BL, "Beat Drop Flash"),
        TimingProfile("whip_fast", "Whip Fast", "380ms", 380L, TransitionEasing.EASE_OUT, 1.30f, 0.04f, 0xFF38BDF8L, 0xFF0EA5E9L, "Zoom & Whip Cuts"),
        TimingProfile("reel_crisp", "Reel Crisp", "480ms", 480L, TransitionEasing.SMOOTH, 1.12f, 0.05f, 0xFF22D3EEL, 0xFF6366F1L),
        TimingProfile("studio_std", "Studio", "650ms", 650L, TransitionEasing.SMOOTH, 1.00f, 0.07f, 0xFF00E5FFL, 0xFF1E293BL),
        TimingProfile("flow_in", "Flow In", "820ms", 820L, TransitionEasing.EASE_IN, 0.96f, 0.10f, 0xFFA855F7L, 0xFF0F172AL),
        TimingProfile("silk_glide", "Silk Glide", "1050ms", 1050L, TransitionEasing.EASE_OUT, 0.88f, 0.14f, 0xFF14B8A6L, 0xFF334155L),
        TimingProfile("film_fade", "Cinema", "1350ms", 1350L, TransitionEasing.SMOOTH, 0.86f, 0.16f, 0xFFF59E0BL, 0xFF0F172AL, "Cinema Slow Cuts"),
        TimingProfile("dream_drift", "Dream", "1750ms", 1750L, TransitionEasing.LINEAR, 0.78f, 0.21f, 0xFFE879F9L, 0xFF312E81L, "Cinema Slow Cuts"),
        TimingProfile("epic_slow", "Epic 2.2s", "2200ms", 2200L, TransitionEasing.SMOOTH, 0.72f, 0.24f, 0xFFFDE047L, 0xFF1E293BL, "Cinema Slow Cuts")
    )

    private fun baseSubCategory(preset: TransitionPreset): String = when (preset) {
        TransitionPreset.CROSS_FADE,
        TransitionPreset.DISSOLVE,
        TransitionPreset.FADE_BLACK,
        TransitionPreset.FADE_WHITE,
        TransitionPreset.LUMA_FADE -> "Cross-Fade & Dissolve"

        TransitionPreset.SLIDE_LEFT,
        TransitionPreset.SLIDE_RIGHT,
        TransitionPreset.SLIDE_UP,
        TransitionPreset.SLIDE_DOWN -> "Directional Slides"

        TransitionPreset.WIPE_LEFT,
        TransitionPreset.WIPE_RIGHT,
        TransitionPreset.WIPE_UP,
        TransitionPreset.WIPE_DOWN,
        TransitionPreset.CIRCLE_IRIS,
        TransitionPreset.HEART_WIPE,
        TransitionPreset.STAR_WIPE,
        TransitionPreset.SHUTTER_SLICE -> "Geometric Wipes"

        TransitionPreset.ZOOM_IN,
        TransitionPreset.ZOOM_OUT,
        TransitionPreset.WHIP_BLUR,
        TransitionPreset.PULL_OUT_BLUR,
        TransitionPreset.RADIAL_BLUR_CUT -> "Zoom & Whip Cuts"

        TransitionPreset.CUBE_3D,
        TransitionPreset.PAGE_FLIP,
        TransitionPreset.SWIRL_SPIN -> "3D Perspective & Flip"

        TransitionPreset.GLITCH_CUT,
        TransitionPreset.RGB_STRETCH -> "Glitch & RGB Tears"

        TransitionPreset.LIGHT_LEAK_CUT,
        TransitionPreset.ANAMORPHIC_SWEEP,
        TransitionPreset.FILM_ROLL -> "Light Burn & Leaks"

        TransitionPreset.INK_BLEED,
        TransitionPreset.GLASS_SHATTER,
        TransitionPreset.LIQUID_DISTORT -> "Liquid & Glass Shatter"

        TransitionPreset.NONE -> "Cross-Fade & Dissolve"
    }

    val presets: List<FxVaultPreset> by lazy {
        val active = TransitionPreset.entries.filter { it != TransitionPreset.NONE }
        buildList(active.size * profiles.size) {
            active.forEach { base ->
                profiles.forEach { prof ->
                    val subCat = prof.subCatOverride ?: baseSubCategory(base)
                    add(
                        FxVaultPreset(
                            id = "vt_${base.id}_${prof.key}",
                            name = "${base.displayName} ${prof.suffix}",
                            superCategory = FxSuperCategory.TRANSITIONS,
                            subCategory = subCat,
                            badge = prof.badge,
                            swatchA = prof.swatchA,
                            swatchB = prof.swatchB,
                            payload = FxVaultPayload.Transition(
                                preset = base,
                                durationMs = prof.durationMs,
                                easing = prof.easing,
                                intensity = prof.intensity,
                                edgeSoftness = prof.edgeSoftness
                            )
                        )
                    )
                }
            }
        }
    }
}
