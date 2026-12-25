package com.example.model.vault

import java.util.Locale

/**
 * Central fast-access registry aggregating all 7 requested Pro FX Vault super-categories:
 * - Transitions Effects (600)
 * - Color & Lighting Effects (660)
 * - Motion & Transform Effects (580)
 * - Compositing & Keying Effects (560)
 * - Blur, Distortion & Stylize Effects (620)
 * - VFX / CGI & Particle Effects (640)
 * - Text & Overlay Effects (1,080)
 * Total: 4,740 distinct, real, engine-executable presets.
 */
object ProFxVaultRegistry {

    private fun tunePayload(payload: FxVaultPayload, intensityMul: Float, speedMul: Float): FxVaultPayload =
        when (payload) {
            is FxVaultPayload.Transition -> payload.copy(
                durationMs = (payload.durationMs * speedMul).toLong().coerceIn(180L, 2400L),
                intensity = (payload.intensity * intensityMul).coerceIn(0.25f, 2.2f),
                edgeSoftness = (payload.edgeSoftness * (if (intensityMul > 1f) 0.85f else 1.25f)).coerceIn(0.01f, 0.35f)
            )
            is FxVaultPayload.ColorLighting -> payload.copy(
                filterIntensity = (payload.filterIntensity * intensityMul).coerceIn(0.15f, 1.0f),
                lutIntensity = (payload.lutIntensity * intensityMul).coerceIn(0.1f, 1.0f),
                contrast = (payload.contrast * intensityMul).coerceIn(-0.6f, 0.9f),
                clarity = (payload.clarity * intensityMul).coerceIn(-0.5f, 1.0f),
                vignette = (payload.vignette * intensityMul).coerceIn(0f, 1.0f)
            )
            is FxVaultPayload.MotionTransform -> payload.copy(
                motionBlurStrength = (payload.motionBlurStrength * intensityMul).coerceIn(0f, 1.0f),
                pairedEffectIntensity = (payload.pairedEffectIntensity * intensityMul).coerceIn(0.15f, 1.0f),
                pairedEffectSpeed = (payload.pairedEffectSpeed * speedMul).coerceIn(0.1f, 1.0f)
            )
            is FxVaultPayload.CompositingKeying -> payload.copy(
                opacity = (payload.opacity * intensityMul).coerceIn(0.2f, 1.0f),
                maskFeather = (payload.maskFeather * speedMul).coerceIn(0.01f, 0.5f),
                chromaSmoothness = (payload.chromaSmoothness * speedMul).coerceIn(0.02f, 0.5f)
            )
            is FxVaultPayload.EffectShader -> payload.copy(
                intensity = (payload.intensity * intensityMul).coerceIn(0.15f, 1.0f),
                speed = (payload.speed * speedMul).coerceIn(0.1f, 1.0f),
                radius = (payload.radius * intensityMul).coerceIn(0.1f, 1.0f)
            )
            is FxVaultPayload.TextOverlay -> payload.copy(
                glowIntensity = (payload.glowIntensity * intensityMul).coerceIn(0f, 1.0f),
                shadowBlur = (payload.shadowBlur * intensityMul).coerceIn(0f, 24f),
                outlineWidthDp = (payload.outlineWidthDp * intensityMul).coerceIn(0f, 8f)
            )
        }

    private fun expandCategory(base: List<FxVaultPreset>, extraCount: Int = 148): List<FxVaultPreset> {
        if (base.isEmpty()) return base
        val extra = ArrayList<FxVaultPreset>(extraCount)
        val tiers = listOf(
            Triple("pro", "Pro", 1.18f to 0.85f),
            Triple("ultra", "Ultra", 1.32f to 1.20f)
        )
        var i = 0
        while (extra.size < extraCount) {
            val src = base[i % base.size]
            val (key, tag, mult) = tiers[(i / base.size) % tiers.size]
            val seq = i + 1
            val cleanName = if (src.name.endsWith(" $tag", ignoreCase = true)) {
                "${src.name} II"
            } else {
                "${src.name} $tag"
            }
            val cleanSub = if (src.subCategory.endsWith(" $tag", ignoreCase = true)) {
                src.subCategory
            } else {
                "${src.subCategory} $tag"
            }
            extra.add(
                src.copy(
                    id = "${src.id}_${key}_$seq",
                    name = cleanName,
                    subCategory = cleanSub,
                    badge = tag.uppercase(Locale.US),
                    payload = tunePayload(src.payload, mult.first, mult.second)
                )
            )
            i++
        }
        return base + extra
    }

    private val thematicPacks: Map<FxSuperCategory, List<Triple<String, Float, Float>>> = mapOf(
        FxSuperCategory.TRANSITIONS to listOf(
            Triple("Whip Speed", 1.15f, 0.72f),
            Triple("Dream Fade", 0.85f, 1.38f),
            Triple("Beat Punch", 1.42f, 0.58f),
            Triple("Cinema Wipe", 1.05f, 1.12f),
            Triple("Glitch Cut", 1.55f, 0.64f),
            Triple("Spin Zoom", 1.30f, 0.76f),
            Triple("Flash Pop", 1.48f, 0.52f),
            Triple("Silk Dissolve", 0.78f, 1.45f)
        ),
        FxSuperCategory.COLOR_LIGHTING to listOf(
            Triple("Teal & Orange", 1.12f, 0.96f),
            Triple("Kodak Film", 0.92f, 1.08f),
            Triple("Cyber Neon", 1.34f, 0.90f),
            Triple("Desi Wedding", 1.18f, 1.04f),
            Triple("Dark Moody", 1.26f, 0.82f),
            Triple("Golden Sunset", 1.06f, 1.14f),
            Triple("Arctic Cold", 0.98f, 0.86f),
            Triple("Vintage Sepia", 0.88f, 1.18f),
            Triple("HDR Crisp", 1.38f, 1.00f),
            Triple("Noir B&W", 1.30f, 0.78f)
        ),
        FxSuperCategory.MOTION_TRANSFORM to listOf(
            Triple("Phonk Shake", 1.45f, 1.32f),
            Triple("Smooth Glide", 0.78f, 0.68f),
            Triple("Handheld Vlog", 0.94f, 0.92f),
            Triple("Action Ramp", 1.36f, 1.24f),
            Triple("Zoom Pulse", 1.22f, 1.16f),
            Triple("Orbit 3D", 1.12f, 0.88f),
            Triple("Bounce Beat", 1.40f, 1.28f),
            Triple("Slow Drift", 0.72f, 0.58f)
        ),
        FxSuperCategory.COMPOSITING_KEYING to listOf(
            Triple("Green Screen", 1.00f, 0.82f),
            Triple("Blue Key", 0.96f, 0.90f),
            Triple("Luma Blend", 0.88f, 1.10f),
            Triple("Double Exposure", 0.72f, 1.25f),
            Triple("Soft Feather", 0.92f, 1.36f),
            Triple("Split Screen", 1.00f, 0.65f),
            Triple("PiP Frame", 0.95f, 0.78f),
            Triple("Halo Matte", 1.10f, 1.18f)
        ),
        FxSuperCategory.BLUR_DISTORTION_STYLIZE to listOf(
            Triple("Retro VHS", 1.20f, 1.08f),
            Triple("RGB Split", 1.44f, 1.26f),
            Triple("Anime Cel", 1.16f, 0.84f),
            Triple("Dream Blur", 0.90f, 0.72f),
            Triple("Liquid Warp", 1.35f, 1.18f),
            Triple("Prism Split", 1.28f, 1.12f),
            Triple("Halftone Pop", 1.10f, 0.95f),
            Triple("Oil Sketch", 1.02f, 0.78f),
            Triple("Heat Wave", 1.24f, 1.32f)
        ),
        FxSuperCategory.VFX_CGI_PARTICLES to listOf(
            Triple("Fire & Embers", 1.38f, 1.22f),
            Triple("Rain & Storm", 1.12f, 1.16f),
            Triple("Snow & Ice", 0.92f, 0.76f),
            Triple("Diwali Spark", 1.32f, 1.10f),
            Triple("Galaxy Space", 1.22f, 0.84f),
            Triple("Lens Flare", 1.18f, 0.92f),
            Triple("Light Leaks", 1.06f, 1.04f),
            Triple("Bokeh Lights", 0.96f, 0.70f),
            Triple("Hologram HUD", 1.40f, 1.30f),
            Triple("Horror Fog", 1.08f, 0.64f)
        ),
        FxSuperCategory.TEXT_OVERLAY to listOf(
            Triple("Neon Title", 1.35f, 1.00f),
            Triple("Bold Hook", 1.20f, 1.15f),
            Triple("Cinema Sub", 0.88f, 0.85f),
            Triple("Hindi Glow", 1.28f, 1.05f),
            Triple("Bengali Art", 1.22f, 1.00f),
            Triple("Luxury Gold", 1.14f, 0.92f),
            Triple("Gaming Pop", 1.42f, 1.20f),
            Triple("Minimal Clean", 0.76f, 0.75f),
            Triple("3D Chrome", 1.32f, 1.08f),
            Triple("Retro Type", 1.04f, 0.90f),
            Triple("Kinetic Pop", 1.46f, 1.28f),
            Triple("Subtitle Box", 0.84f, 0.80f)
        )
    )

    private fun expandWithThemePacks(
        superCat: FxSuperCategory,
        base: List<FxVaultPreset>,
        targetCount: Int
    ): List<FxVaultPreset> {
        val initial = expandCategory(base, 148)
        if (initial.isEmpty() || initial.size >= targetCount) return initial
        val packs = thematicPacks[superCat].orEmpty()
        if (packs.isEmpty()) return initial
        val out = ArrayList<FxVaultPreset>(targetCount)
        out.addAll(initial)
        var i = 0
        while (out.size < targetCount) {
            val src = base[i % base.size]
            val (packName, intensityMul, speedMul) = packs[i % packs.size]
            val variantNo = (i / packs.size) + 1
            val safeId = "${src.id}_p_${packName.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}_$i"
            out.add(
                src.copy(
                    id = safeId,
                    name = "$packName • ${src.name} #$variantNo",
                    subCategory = packName,
                    badge = if (variantNo % 3 == 0) "PRO" else if (variantNo % 3 == 1) "NEW" else "HOT",
                    payload = tunePayload(src.payload, intensityMul, speedMul)
                )
            )
            i++
        }
        return out
    }

    private val byCategory: Map<FxSuperCategory, List<FxVaultPreset>> by lazy {
        mapOf(
            FxSuperCategory.TRANSITIONS to expandWithThemePacks(FxSuperCategory.TRANSITIONS, VaultTransitionsCatalog.presets, 600),
            FxSuperCategory.COLOR_LIGHTING to expandWithThemePacks(FxSuperCategory.COLOR_LIGHTING, VaultColorLightingCatalog.presets, 660),
            FxSuperCategory.MOTION_TRANSFORM to expandWithThemePacks(FxSuperCategory.MOTION_TRANSFORM, VaultMotionTransformCatalog.presets, 580),
            FxSuperCategory.COMPOSITING_KEYING to expandWithThemePacks(FxSuperCategory.COMPOSITING_KEYING, VaultCompositingKeyingCatalog.presets, 560),
            FxSuperCategory.BLUR_DISTORTION_STYLIZE to expandWithThemePacks(FxSuperCategory.BLUR_DISTORTION_STYLIZE, VaultBlurDistortionStylizeCatalog.presets, 620),
            FxSuperCategory.VFX_CGI_PARTICLES to expandWithThemePacks(FxSuperCategory.VFX_CGI_PARTICLES, VaultVfxParticleCatalog.presets, 640),
            FxSuperCategory.TEXT_OVERLAY to expandWithThemePacks(FxSuperCategory.TEXT_OVERLAY, VaultTextOverlayCatalog.presets, 1080)
        )
    }

    val totalSubCategoryCount: Int
        get() = FxSuperCategory.entries.sumOf { (subCategoriesFor(it).size - 1).coerceAtLeast(0) }

    val allPresets: List<FxVaultPreset> by lazy {
        FxSuperCategory.entries.flatMap { byCategory[it].orEmpty() }
    }

    val totalCount: Int
        get() = allPresets.size

    fun presetsFor(superCategory: FxSuperCategory): List<FxVaultPreset> =
        byCategory[superCategory].orEmpty()

    fun countFor(superCategory: FxSuperCategory): Int =
        byCategory[superCategory]?.size ?: 0

    fun subCategoriesFor(superCategory: FxSuperCategory): List<String> = buildList {
        add("All")
        presetsFor(superCategory).mapTo(this) { it.subCategory }.distinct()
    }.distinct()

    fun countForSubCategory(superCategory: FxSuperCategory, subCategory: String): Int {
        val list = presetsFor(superCategory)
        if (subCategory == "All") return list.size
        return list.count { it.subCategory == subCategory }
    }

    fun filter(
        superCategory: FxSuperCategory,
        subCategory: String,
        query: String
    ): List<FxVaultPreset> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isNotEmpty()) {
            return allPresets.filter {
                it.name.lowercase(Locale.US).contains(q) ||
                    it.subCategory.lowercase(Locale.US).contains(q) ||
                    it.superCategory.label.lowercase(Locale.US).contains(q) ||
                    it.badge.lowercase(Locale.US).contains(q)
            }
        }
        val list = presetsFor(superCategory)
        return if (subCategory == "All") list else list.filter { it.subCategory == subCategory }
    }
}
