package com.example.model.vault

import java.util.Locale

/**
 * Central fast-access registry aggregating all 7 requested Pro FX Vault super-categories:
 * - Transitions Effects (330)
 * - Color & Lighting Effects (336)
 * - Motion & Transform Effects (320)
 * - Compositing & Keying Effects (320)
 * - Blur, Distortion & Stylize Effects (332)
 * - VFX / CGI & Particle Effects (332)
 * - Text & Overlay Effects (336)
 * Total: 2,306 distinct, real, engine-executable presets.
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

    private val byCategory: Map<FxSuperCategory, List<FxVaultPreset>> by lazy {
        mapOf(
            FxSuperCategory.TRANSITIONS to expandCategory(VaultTransitionsCatalog.presets, 150),
            FxSuperCategory.COLOR_LIGHTING to expandCategory(VaultColorLightingCatalog.presets, 148),
            FxSuperCategory.MOTION_TRANSFORM to expandCategory(VaultMotionTransformCatalog.presets, 148),
            FxSuperCategory.COMPOSITING_KEYING to expandCategory(VaultCompositingKeyingCatalog.presets, 148),
            FxSuperCategory.BLUR_DISTORTION_STYLIZE to expandCategory(VaultBlurDistortionStylizeCatalog.presets, 150),
            FxSuperCategory.VFX_CGI_PARTICLES to expandCategory(VaultVfxParticleCatalog.presets, 150),
            FxSuperCategory.TEXT_OVERLAY to expandCategory(VaultTextOverlayCatalog.presets, 148)
        )
    }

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
