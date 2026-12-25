package com.example.model.vault

import com.example.model.ChromaKeyColor
import com.example.model.MaskShape
import com.example.model.OverlayBlendMode

/**
 * 320 real Compositing & Keying Effects across 8 sub-categories.
 * Drives [OverlayBlendMode], [ClipMaskConfig], [ChromaKeyConfig], and clip opacity.
 */
object VaultCompositingKeyingCatalog {

    private data class CompBase(
        val key: String,
        val name: String,
        val subCat: String,
        val blend: OverlayBlendMode = OverlayBlendMode.NORMAL,
        val mask: MaskShape = MaskShape.NONE,
        val maskInverted: Boolean = false,
        val maskRot: Float = 0f,
        val maskW: Float = 0.65f,
        val maskH: Float = 0.65f,
        val maskCorner: Float = 0.08f,
        val chroma: Boolean = false,
        val chromaColor: ChromaKeyColor = ChromaKeyColor.GREEN,
        val swatchA: Long,
        val swatchB: Long
    )

    private data class CompTier(
        val key: String,
        val suffix: String,
        val badge: String,
        val opacity: Float,
        val feather: Float,
        val similarity: Float,
        val smoothness: Float,
        val spill: Float
    )

    private val tiers = listOf(
        CompTier("soft", "Soft", "35%", 0.45f, 0.16f, 0.28f, 0.18f, 0.22f),
        CompTier("bal", "Balanced", "70%", 0.72f, 0.08f, 0.38f, 0.12f, 0.38f),
        CompTier("crisp", "Crisp", "90%", 0.90f, 0.03f, 0.46f, 0.08f, 0.54f),
        CompTier("full", "Studio Max", "100%", 1.00f, 0.01f, 0.55f, 0.05f, 0.72f)
    )

    private val bases: List<CompBase> = listOf(
        // 1. Blend Modes Studio (10)
        CompBase("bm_normal", "Normal Composite", "Blend Modes Studio", blend = OverlayBlendMode.NORMAL, swatchA = 0xFF64748B, swatchB = 0xFF1E293B),
        CompBase("bm_overlay", "Cinema Overlay", "Blend Modes Studio", blend = OverlayBlendMode.OVERLAY, swatchA = 0xFFF59E0B, swatchB = 0xFF0F172A),
        CompBase("bm_screen", "Light Screen", "Blend Modes Studio", blend = OverlayBlendMode.SCREEN, swatchA = 0xFF00E5FF, swatchB = 0xFF334155),
        CompBase("bm_multiply", "Ink Multiply", "Blend Modes Studio", blend = OverlayBlendMode.MULTIPLY, swatchA = 0xFF3B0764, swatchB = 0xFF475569),
        CompBase("bm_add", "Linear Dodge Glow", "Blend Modes Studio", blend = OverlayBlendMode.ADD, swatchA = 0xFF38BDF8, swatchB = 0xFFEC4899),
        CompBase("bm_darken", "Darken Matte", "Blend Modes Studio", blend = OverlayBlendMode.DARKEN, swatchA = 0xFF0F172A, swatchB = 0xFF334155),
        CompBase("bm_lighten", "Lighten Ghost", "Blend Modes Studio", blend = OverlayBlendMode.LIGHTEN, swatchA = 0xFFE2E8F0, swatchB = 0xFF0EA5E9),
        CompBase("bm_soft", "Soft Light Silk", "Blend Modes Studio", blend = OverlayBlendMode.SOFT_LIGHT, swatchA = 0xFFFDE68A, swatchB = 0xFF475569),
        CompBase("bm_hard", "Hard Light Punch", "Blend Modes Studio", blend = OverlayBlendMode.HARD_LIGHT, swatchA = 0xFFEC4899, swatchB = 0xFF1E293B),
        CompBase("bm_burn", "Deep Color Burn", "Blend Modes Studio", blend = OverlayBlendMode.COLOR_BURN, swatchA = 0xFF9A3412, swatchB = 0xFF090D16),

        // 2. Green Screen Keying (10)
        CompBase("gs_studio", "Studio Green Key", "Green Screen Keying", chroma = true, chromaColor = ChromaKeyColor.GREEN, swatchA = 0xFF10B981, swatchB = 0xFF064E3B),
        CompBase("gs_hair", "Fine Hair Edge Key", "Green Screen Keying", chroma = true, chromaColor = ChromaKeyColor.GREEN, swatchA = 0xFF22C55E, swatchB = 0xFF14532D),
        CompBase("gs_overlay", "Green + Overlay Blend", "Green Screen Keying", blend = OverlayBlendMode.OVERLAY, chroma = true, chromaColor = ChromaKeyColor.GREEN, swatchA = 0xFF34D399, swatchB = 0xFF0F172A),
        CompBase("gs_screen", "Green + Screen VFX", "Green Screen Keying", blend = OverlayBlendMode.SCREEN, chroma = true, chromaColor = ChromaKeyColor.GREEN, swatchA = 0xFF10B981, swatchB = 0xFF00E5FF),
        CompBase("gs_circle", "Green + Circle Mask", "Green Screen Keying", mask = MaskShape.CIRCLE, chroma = true, chromaColor = ChromaKeyColor.GREEN, swatchA = 0xFF059669, swatchB = 0xFF38BDF8),
        CompBase("gs_rect", "Green + Frame Crop", "Green Screen Keying", mask = MaskShape.RECTANGLE, chroma = true, chromaColor = ChromaKeyColor.GREEN, swatchA = 0xFF10B981, swatchB = 0xFFF59E0B),
        CompBase("gs_split", "Green + Split Stage", "Green Screen Keying", mask = MaskShape.SPLIT, chroma = true, chromaColor = ChromaKeyColor.GREEN, swatchA = 0xFF22C55E, swatchB = 0xFF6366F1),
        CompBase("gs_add", "Green + Energy Add", "Green Screen Keying", blend = OverlayBlendMode.ADD, chroma = true, chromaColor = ChromaKeyColor.GREEN, swatchA = 0xFF4ADE80, swatchB = 0xFFA855F7),
        CompBase("gs_soft", "Green + Soft Glow", "Green Screen Keying", blend = OverlayBlendMode.SOFT_LIGHT, chroma = true, chromaColor = ChromaKeyColor.GREEN, swatchA = 0xFF10B981, swatchB = 0xFFFDE047),
        CompBase("gs_hard", "Green + Spill Lock", "Green Screen Keying", blend = OverlayBlendMode.NORMAL, mask = MaskShape.RECTANGLE, maskW = 0.90f, maskH = 0.90f, chroma = true, chromaColor = ChromaKeyColor.GREEN, swatchA = 0xFF047857, swatchB = 0xFF334155),

        // 3. Blue & Cyan Screen (10)
        CompBase("bs_studio", "Hollywood Blue Key", "Blue & Cyan Screen", chroma = true, chromaColor = ChromaKeyColor.BLUE, swatchA = 0xFF2563EB, swatchB = 0xFF1E3A8A),
        CompBase("bs_sky", "Blue Sky Replace", "Blue & Cyan Screen", chroma = true, chromaColor = ChromaKeyColor.BLUE, mask = MaskShape.SPLIT, maskW = 1.0f, maskH = 0.6f, swatchA = 0xFF3B82F6, swatchB = 0xFF0EA5E9),
        CompBase("bs_night", "Night Blue Key", "Blue & Cyan Screen", blend = OverlayBlendMode.SCREEN, chroma = true, chromaColor = ChromaKeyColor.BLUE, swatchA = 0xFF1D4ED8, swatchB = 0xFF0F172A),
        CompBase("bs_soft", "Blue Soft Blend", "Blue & Cyan Screen", blend = OverlayBlendMode.SOFT_LIGHT, chroma = true, chromaColor = ChromaKeyColor.BLUE, swatchA = 0xFF60A5FA, swatchB = 0xFF312E81),
        CompBase("bs_circle", "Blue + Portal Mask", "Blue & Cyan Screen", mask = MaskShape.CIRCLE, chroma = true, chromaColor = ChromaKeyColor.BLUE, swatchA = 0xFF2563EB, swatchB = 0xFF00E5FF),
        CompBase("cy_studio", "Cyan Backdrop Key", "Blue & Cyan Screen", chroma = true, chromaColor = ChromaKeyColor.CYAN, swatchA = 0xFF06B6D4, swatchB = 0xFF164E63),
        CompBase("cy_neon", "Cyan Cyber Screen", "Blue & Cyan Screen", blend = OverlayBlendMode.ADD, chroma = true, chromaColor = ChromaKeyColor.CYAN, swatchA = 0xFF22D3EE, swatchB = 0xFFA855F7),
        CompBase("cy_water", "Cyan Pool Key", "Blue & Cyan Screen", blend = OverlayBlendMode.OVERLAY, chroma = true, chromaColor = ChromaKeyColor.CYAN, swatchA = 0xFF0891B2, swatchB = 0xFF0EA5E9),
        CompBase("cy_star", "Cyan + Star Mask", "Blue & Cyan Screen", mask = MaskShape.STAR, chroma = true, chromaColor = ChromaKeyColor.CYAN, swatchA = 0xFF06B6D4, swatchB = 0xFFFACC15),
        CompBase("cy_rect", "Cyan + Studio Box", "Blue & Cyan Screen", mask = MaskShape.RECTANGLE, chroma = true, chromaColor = ChromaKeyColor.CYAN, swatchA = 0xFF0E7490, swatchB = 0xFF475569),

        // 4. Magenta & VFX Key (10)
        CompBase("mg_studio", "Magenta VFX Key", "Magenta & VFX Key", chroma = true, chromaColor = ChromaKeyColor.MAGENTA, swatchA = 0xFFD946EF, swatchB = 0xFF701A75),
        CompBase("mg_add", "Magenta Energy Add", "Magenta & VFX Key", blend = OverlayBlendMode.ADD, chroma = true, chromaColor = ChromaKeyColor.MAGENTA, swatchA = 0xFFEC4899, swatchB = 0xFF00E5FF),
        CompBase("mg_screen", "Magenta Screen FX", "Magenta & VFX Key", blend = OverlayBlendMode.SCREEN, chroma = true, chromaColor = ChromaKeyColor.MAGENTA, swatchA = 0xFFE879F9, swatchB = 0xFF312E81),
        CompBase("mg_heart", "Magenta + Heart Key", "Magenta & VFX Key", mask = MaskShape.HEART, chroma = true, chromaColor = ChromaKeyColor.MAGENTA, swatchA = 0xFFF43F5E, swatchB = 0xFFA855F7),
        CompBase("mg_star", "Magenta + Star Cut", "Magenta & VFX Key", mask = MaskShape.STAR, chroma = true, chromaColor = ChromaKeyColor.MAGENTA, swatchA = 0xFFD946EF, swatchB = 0xFFFACC15),
        CompBase("cv_custom", "Custom Picker Key", "Magenta & VFX Key", chroma = true, chromaColor = ChromaKeyColor.CUSTOM, swatchA = 0xFF14D92A, swatchB = 0xFF0F172A),
        CompBase("cv_add", "Custom Glow Screen", "Magenta & VFX Key", blend = OverlayBlendMode.ADD, chroma = true, chromaColor = ChromaKeyColor.CUSTOM, swatchA = 0xFF00E5FF, swatchB = 0xFFF97316),
        CompBase("cv_mult", "Custom Shadow Key", "Magenta & VFX Key", blend = OverlayBlendMode.MULTIPLY, chroma = true, chromaColor = ChromaKeyColor.CUSTOM, swatchA = 0xFF475569, swatchB = 0xFF090D16),
        CompBase("cv_film", "Custom + Filmstrip", "Magenta & VFX Key", mask = MaskShape.FILMSTRIP, chroma = true, chromaColor = ChromaKeyColor.CUSTOM, swatchA = 0xFFF59E0B, swatchB = 0xFF1E293B),
        CompBase("cv_hard", "Custom + Hard Light", "Magenta & VFX Key", blend = OverlayBlendMode.HARD_LIGHT, chroma = true, chromaColor = ChromaKeyColor.CUSTOM, swatchA = 0xFFEC4899, swatchB = 0xFF0EA5E9),

        // 5. Shape Masks & Framing (10)
        CompBase("mk_circle_sm", "Circle Spotlight", "Shape Masks & Framing", mask = MaskShape.CIRCLE, maskW = 0.50f, maskH = 0.50f, swatchA = 0xFF00E5FF, swatchB = 0xFF0F172A),
        CompBase("mk_circle_lg", "Circle Wide Iris", "Shape Masks & Framing", mask = MaskShape.CIRCLE, maskW = 0.80f, maskH = 0.80f, swatchA = 0xFF38BDF8, swatchB = 0xFF1E293B),
        CompBase("mk_oval", "Vertical Oval Frame", "Shape Masks & Framing", mask = MaskShape.CIRCLE, maskW = 0.52f, maskH = 0.84f, swatchA = 0xFFA855F7, swatchB = 0xFF0F172A),
        CompBase("mk_rect_card", "Rounded Card Frame", "Shape Masks & Framing", mask = MaskShape.RECTANGLE, maskW = 0.78f, maskH = 0.78f, maskCorner = 0.16f, swatchA = 0xFF10B981, swatchB = 0xFF1E293B),
        CompBase("mk_rect_sharp", "Sharp Editorial Box", "Shape Masks & Framing", mask = MaskShape.RECTANGLE, maskW = 0.72f, maskH = 0.72f, maskCorner = 0.01f, swatchA = 0xFFF59E0B, swatchB = 0xFF1E293B),
        CompBase("mk_diamond", "Diamond Rhombus", "Shape Masks & Framing", mask = MaskShape.RECTANGLE, maskRot = 45f, maskW = 0.58f, maskH = 0.58f, maskCorner = 0.04f, swatchA = 0xFF00E5FF, swatchB = 0xFF7C3AED),
        CompBase("mk_heart", "Romantic Heart", "Shape Masks & Framing", mask = MaskShape.HEART, maskW = 0.68f, maskH = 0.68f, swatchA = 0xFFF43F5E, swatchB = 0xFFEC4899),
        CompBase("mk_star", "Hero 5-Point Star", "Shape Masks & Framing", mask = MaskShape.STAR, maskW = 0.72f, maskH = 0.72f, swatchA = 0xFFFACC15, swatchB = 0xFFF97316),
        CompBase("mk_star_rot", "Tilted Star Badge", "Shape Masks & Framing", mask = MaskShape.STAR, maskRot = 24f, maskW = 0.66f, maskH = 0.66f, swatchA = 0xFFE879F9, swatchB = 0xFF312E81),
        CompBase("mk_portrait", "Portrait Window", "Shape Masks & Framing", mask = MaskShape.RECTANGLE, maskW = 0.54f, maskH = 0.88f, maskCorner = 0.20f, swatchA = 0xFF06B6D4, swatchB = 0xFF334155),

        // 6. Split Screen & Filmstrip (10)
        CompBase("ss_horiz", "Horizontal Split", "Split Screen & Filmstrip", mask = MaskShape.SPLIT, maskRot = 0f, swatchA = 0xFF0EA5E9, swatchB = 0xFF0F172A),
        CompBase("ss_vert", "Vertical Split", "Split Screen & Filmstrip", mask = MaskShape.SPLIT, maskRot = 90f, swatchA = 0xFF10B981, swatchB = 0xFF0F172A),
        CompBase("ss_diag_p", "Diagonal Slash +45°", "Split Screen & Filmstrip", mask = MaskShape.SPLIT, maskRot = 45f, swatchA = 0xFFA855F7, swatchB = 0xFF0F172A),
        CompBase("ss_diag_n", "Diagonal Slash -45°", "Split Screen & Filmstrip", mask = MaskShape.SPLIT, maskRot = -45f, swatchA = 0xFFEC4899, swatchB = 0xFF0F172A),
        CompBase("ss_film_h", "Cinema Filmstrip H", "Split Screen & Filmstrip", mask = MaskShape.FILMSTRIP, maskRot = 0f, maskH = 0.52f, swatchA = 0xFFF59E0B, swatchB = 0xFF090D16),
        CompBase("ss_film_w", "Anamorphic Strip", "Split Screen & Filmstrip", mask = MaskShape.FILMSTRIP, maskRot = 0f, maskH = 0.38f, swatchA = 0xFFFACC15, swatchB = 0xFF0F172A),
        CompBase("ss_film_v", "Vertical Filmstrip", "Split Screen & Filmstrip", mask = MaskShape.FILMSTRIP, maskRot = 90f, maskW = 0.48f, swatchA = 0xFF00E5FF, swatchB = 0xFF0F172A),
        CompBase("ss_film_d", "Tilted Film Slice", "Split Screen & Filmstrip", mask = MaskShape.FILMSTRIP, maskRot = 20f, maskH = 0.48f, swatchA = 0xFFF43F5E, swatchB = 0xFF1E293B),
        CompBase("ss_split_s", "Subtle Tilt Split", "Split Screen & Filmstrip", mask = MaskShape.SPLIT, maskRot = 15f, swatchA = 0xFF38BDF8, swatchB = 0xFF334155),
        CompBase("ss_split_c", "Steep Angle Split", "Split Screen & Filmstrip", mask = MaskShape.SPLIT, maskRot = 72f, swatchA = 0xFF14B8A6, swatchB = 0xFF1E293B),

        // 7. Inverted Cutouts (10)
        CompBase("in_circle", "Hole Punch Circle", "Inverted Cutouts", mask = MaskShape.CIRCLE, maskInverted = true, maskW = 0.46f, maskH = 0.46f, swatchA = 0xFF00E5FF, swatchB = 0xFF020617),
        CompBase("in_oval", "Hollow Oval Portal", "Inverted Cutouts", mask = MaskShape.CIRCLE, maskInverted = true, maskW = 0.48f, maskH = 0.72f, swatchA = 0xFFA855F7, swatchB = 0xFF090D16),
        CompBase("in_rect", "Hollow Frame Cutout", "Inverted Cutouts", mask = MaskShape.RECTANGLE, maskInverted = true, maskW = 0.56f, maskH = 0.56f, maskCorner = 0.08f, swatchA = 0xFF10B981, swatchB = 0xFF090D16),
        CompBase("in_diamond", "Hollow Diamond Cut", "Inverted Cutouts", mask = MaskShape.RECTANGLE, maskInverted = true, maskRot = 45f, maskW = 0.48f, maskH = 0.48f, swatchA = 0xFFF59E0B, swatchB = 0xFF090D16),
        CompBase("in_heart", "Heart Cutout Window", "Inverted Cutouts", mask = MaskShape.HEART, maskInverted = true, maskW = 0.58f, maskH = 0.58f, swatchA = 0xFFF43F5E, swatchB = 0xFF090D16),
        CompBase("in_star", "Star Cutout Window", "Inverted Cutouts", mask = MaskShape.STAR, maskInverted = true, maskW = 0.58f, maskH = 0.58f, swatchA = 0xFFFACC15, swatchB = 0xFF090D16),
        CompBase("in_film", "Inverted Letterbox", "Inverted Cutouts", mask = MaskShape.FILMSTRIP, maskInverted = true, maskH = 0.45f, swatchA = 0xFF64748B, swatchB = 0xFF020617),
        CompBase("in_split_h", "Reverse Split H", "Inverted Cutouts", mask = MaskShape.SPLIT, maskInverted = true, maskRot = 0f, swatchA = 0xFF38BDF8, swatchB = 0xFF020617),
        CompBase("in_split_v", "Reverse Split V", "Inverted Cutouts", mask = MaskShape.SPLIT, maskInverted = true, maskRot = 90f, swatchA = 0xFFEC4899, swatchB = 0xFF020617),
        CompBase("in_split_d", "Reverse Slash Cut", "Inverted Cutouts", mask = MaskShape.SPLIT, maskInverted = true, maskRot = 45f, swatchA = 0xFF6366F1, swatchB = 0xFF020617),

        // 8. Soft Double Exposure (10)
        CompBase("de_screen_cir", "Dream Double Circle", "Soft Double Exposure", blend = OverlayBlendMode.SCREEN, mask = MaskShape.CIRCLE, maskW = 0.78f, maskH = 0.78f, swatchA = 0xFF00E5FF, swatchB = 0xFFA855F7),
        CompBase("de_add_star", "Starlight Double Exp", "Soft Double Exposure", blend = OverlayBlendMode.ADD, mask = MaskShape.STAR, swatchA = 0xFFFACC15, swatchB = 0xFF38BDF8),
        CompBase("de_soft_heart", "Romantic Ghost Heart", "Soft Double Exposure", blend = OverlayBlendMode.SOFT_LIGHT, mask = MaskShape.HEART, swatchA = 0xFFFB7185, swatchB = 0xFFFDE68A),
        CompBase("de_mult_film", "Analog Film Double", "Soft Double Exposure", blend = OverlayBlendMode.MULTIPLY, mask = MaskShape.FILMSTRIP, swatchA = 0xFF92400E, swatchB = 0xFF1E293B),
        CompBase("de_over_split", "Dual Story Split", "Soft Double Exposure", blend = OverlayBlendMode.OVERLAY, mask = MaskShape.SPLIT, maskRot = 45f, swatchA = 0xFFEC4899, swatchB = 0xFF0EA5E9),
        CompBase("de_light_rect", "Window Ghost Blend", "Soft Double Exposure", blend = OverlayBlendMode.LIGHTEN, mask = MaskShape.RECTANGLE, maskCorner = 0.14f, swatchA = 0xFFE2E8F0, swatchB = 0xFF475569),
        CompBase("de_dark_cir", "Shadow Silhouette", "Soft Double Exposure", blend = OverlayBlendMode.DARKEN, mask = MaskShape.CIRCLE, swatchA = 0xFF0F172A, swatchB = 0xFF475569),
        CompBase("de_hard_diag", "Bold Dual Exposure", "Soft Double Exposure", blend = OverlayBlendMode.HARD_LIGHT, mask = MaskShape.SPLIT, maskRot = -30f, swatchA = 0xFFF97316, swatchB = 0xFF7C3AED),
        CompBase("de_burn_film", "Burned Cinema Double", "Soft Double Exposure", blend = OverlayBlendMode.COLOR_BURN, mask = MaskShape.FILMSTRIP, swatchA = 0xFF7C2D12, swatchB = 0xFF090D16),
        CompBase("de_screen_pure", "Ethereal Full Ghost", "Soft Double Exposure", blend = OverlayBlendMode.SCREEN, mask = MaskShape.NONE, swatchA = 0xFFBAE6FD, swatchB = 0xFFE879F9)
    )

    val presets: List<FxVaultPreset> by lazy {
        buildList(bases.size * tiers.size) {
            bases.forEach { b ->
                tiers.forEach { t ->
                    add(
                        FxVaultPreset(
                            id = "vk_${b.key}_${t.key}",
                            name = if (t.key == "bal") b.name else "${b.name} ${t.suffix}",
                            superCategory = FxSuperCategory.COMPOSITING_KEYING,
                            subCategory = b.subCat,
                            badge = t.badge,
                            swatchA = b.swatchA,
                            swatchB = b.swatchB,
                            payload = FxVaultPayload.CompositingKeying(
                                blendMode = b.blend,
                                opacity = t.opacity,
                                maskShape = b.mask,
                                maskFeather = t.feather,
                                maskInverted = b.maskInverted,
                                maskCornerRadius = b.maskCorner,
                                maskRotationDeg = b.maskRot,
                                maskWidth = b.maskW,
                                maskHeight = b.maskH,
                                chromaEnabled = b.chroma,
                                chromaColor = b.chromaColor,
                                chromaSimilarity = t.similarity,
                                chromaSmoothness = t.smoothness,
                                chromaSpill = t.spill
                            )
                        )
                    )
                }
            }
        }
    }
}
