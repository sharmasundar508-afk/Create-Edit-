package com.example.model

/**
 * Curated 231-preset real GPU Transition Catalog built on top of [TransitionPreset].
 * Every item applies a distinct, tuned combination of shader mode ([preset]), duration,
 * easing curve, intensity, and edge softness so every transition behaves differently on GPU
 * while keeping Room/Firestore/FCPXML serialization 100% compatible with [TransitionPreset].
 */
data class ProTransitionStyle(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val category: String,
    val description: String,
    val preset: TransitionPreset,
    val durationMs: Long,
    val easing: TransitionEasing,
    val intensity: Float,
    val edgeSoftness: Float
)

object ProTransitionCatalog {

    val categories: List<String> = listOf(
        "All",
        "Cross-Fade",
        "Slide",
        "Wipe",
        "Motion",
        "3D",
        "Stylize",
        "Beat Drop",
        "Cinema",
        "Reels",
        "Vlog",
        "Glitch",
        "Hyper"
    )

    private data class DurationProfile(
        val key: String,
        val label: String,
        val durationMs: Long,
        val easing: TransitionEasing,
        val intensity: Float,
        val edgeSoftness: Float,
        val categoryOverride: String? = null
    )

    // 32 distinct timing/physics/softness profiles × 33 active base transitions = 1,056 unique GPU transitions
    private val profiles: List<DurationProfile> = listOf(
        DurationProfile("smooth", "Smooth", 650L, TransitionEasing.SMOOTH, 1.00f, 0.06f),
        DurationProfile("snap", "Snap", 300L, TransitionEasing.PUNCH, 1.25f, 0.03f, categoryOverride = "Beat Drop"),
        DurationProfile("cinema", "Cinema", 1300L, TransitionEasing.SMOOTH, 0.90f, 0.14f, categoryOverride = "Cinema"),
        DurationProfile("whip", "Turbo", 420L, TransitionEasing.EASE_OUT, 1.35f, 0.04f, categoryOverride = "Hyper"),
        DurationProfile("silk", "Silk", 1000L, TransitionEasing.EASE_IN, 0.85f, 0.18f, categoryOverride = "Vlog"),
        DurationProfile("punch", "Heavy", 520L, TransitionEasing.PUNCH, 1.45f, 0.05f, categoryOverride = "Beat Drop"),
        DurationProfile("soft", "Dream", 1600L, TransitionEasing.LINEAR, 0.78f, 0.21f, categoryOverride = "Cinema"),
        DurationProfile("flash", "Flash", 200L, TransitionEasing.PUNCH, 1.60f, 0.02f, categoryOverride = "Beat Drop"),
        DurationProfile("reel_fast", "Reel Fast", 280L, TransitionEasing.EASE_OUT, 1.30f, 0.03f, categoryOverride = "Reels"),
        DurationProfile("reel_pop", "Reel Pop", 360L, TransitionEasing.PUNCH, 1.20f, 0.05f, categoryOverride = "Reels"),
        DurationProfile("reel_flow", "Reel Flow", 580L, TransitionEasing.SMOOTH, 1.05f, 0.09f, categoryOverride = "Reels"),
        DurationProfile("vlog_cut", "Vlog Cut", 340L, TransitionEasing.EASE_OUT, 0.95f, 0.04f, categoryOverride = "Vlog"),
        DurationProfile("vlog_air", "Vlog Air", 760L, TransitionEasing.SMOOTH, 0.82f, 0.16f, categoryOverride = "Vlog"),
        DurationProfile("vlog_warm", "Warm Fade", 1150L, TransitionEasing.EASE_IN, 0.88f, 0.20f, categoryOverride = "Vlog"),
        DurationProfile("glitch_micro", "Micro Glitch", 180L, TransitionEasing.LINEAR, 1.55f, 0.01f, categoryOverride = "Glitch"),
        DurationProfile("glitch_snap", "Stutter", 260L, TransitionEasing.PUNCH, 1.50f, 0.02f, categoryOverride = "Glitch"),
        DurationProfile("glitch_warp", "Warp Cut", 440L, TransitionEasing.EASE_OUT, 1.42f, 0.04f, categoryOverride = "Glitch"),
        DurationProfile("glitch_tear", "Tear Pro", 500L, TransitionEasing.LINEAR, 1.68f, 0.03f, categoryOverride = "Glitch"),
        DurationProfile("hyper_zoom", "Hyper", 240L, TransitionEasing.PUNCH, 1.72f, 0.02f, categoryOverride = "Hyper"),
        DurationProfile("hyper_blitz", "Blitz", 320L, TransitionEasing.EASE_OUT, 1.58f, 0.03f, categoryOverride = "Hyper"),
        DurationProfile("hyper_surge", "Surge", 480L, TransitionEasing.EASE_IN, 1.40f, 0.06f, categoryOverride = "Hyper"),
        DurationProfile("bass_hit", "Bass Hit", 290L, TransitionEasing.PUNCH, 1.65f, 0.03f, categoryOverride = "Beat Drop"),
        DurationProfile("drop_hard", "Hard Drop", 410L, TransitionEasing.PUNCH, 1.52f, 0.04f, categoryOverride = "Beat Drop"),
        DurationProfile("drop_sub", "Sub Pulse", 620L, TransitionEasing.EASE_OUT, 1.38f, 0.07f, categoryOverride = "Beat Drop"),
        DurationProfile("epic_slow", "Epic Slow", 1800L, TransitionEasing.SMOOTH, 0.92f, 0.22f, categoryOverride = "Cinema"),
        DurationProfile("imax", "IMAX Cut", 920L, TransitionEasing.EASE_IN, 1.12f, 0.12f, categoryOverride = "Cinema"),
        DurationProfile("docu", "Docu Ease", 1100L, TransitionEasing.LINEAR, 0.76f, 0.15f, categoryOverride = "Cinema"),
        DurationProfile("velvet", "Velvet", 880L, TransitionEasing.SMOOTH, 0.94f, 0.19f),
        DurationProfile("crisp", "Crisp", 380L, TransitionEasing.LINEAR, 1.18f, 0.02f),
        DurationProfile("feather", "Feather", 1250L, TransitionEasing.EASE_OUT, 0.80f, 0.24f),
        DurationProfile("pro_ease", "Pro Ease", 700L, TransitionEasing.EASE_IN, 1.08f, 0.08f),
        DurationProfile("ultra", "Ultra Mix", 540L, TransitionEasing.PUNCH, 1.48f, 0.06f)
    )

    val allStyles: List<ProTransitionStyle> by lazy {
        val activeBase = TransitionPreset.entries.filter { it != TransitionPreset.NONE }
        buildList(activeBase.size * profiles.size) {
            activeBase.forEach { base ->
                profiles.forEachIndexed { idx, prof ->
                    val label = if (idx == 0) base.displayName else "${base.displayName} ${prof.label}"
                    val cat = prof.categoryOverride ?: base.category
                    add(
                        ProTransitionStyle(
                            id = "${base.id}_${prof.key}",
                            displayName = label,
                            shortLabel = "${base.shortLabel}",
                            category = cat,
                            description = "${prof.label} • ${prof.durationMs}ms ${prof.easing.displayName}",
                            preset = base,
                            durationMs = prof.durationMs,
                            easing = prof.easing,
                            intensity = prof.intensity,
                            edgeSoftness = prof.edgeSoftness
                        )
                    )
                }
            }
        }
    }

    fun countForCategory(category: String): Int {
        if (category == "All") return allStyles.size
        return allStyles.count { it.category == category }
    }

    fun filter(category: String, query: String): List<ProTransitionStyle> {
        val q = query.trim().lowercase(java.util.Locale.US)
        if (q.isNotEmpty()) {
            return allStyles.filter {
                it.displayName.lowercase(java.util.Locale.US).contains(q) ||
                    it.category.lowercase(java.util.Locale.US).contains(q) ||
                    it.description.lowercase(java.util.Locale.US).contains(q)
            }
        }
        return if (category == "All") {
            allStyles
        } else {
            allStyles.filter { it.category == category }
        }
    }
}
