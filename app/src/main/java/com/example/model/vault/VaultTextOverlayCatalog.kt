package com.example.model.vault

import com.example.model.AeKineticAnimator
import com.example.model.AeTextPreset
import com.example.model.OverlayBlendMode
import com.example.model.TextAnimationPreset
import com.example.model.TextBubblePreset
import com.example.model.TextLoopAnimation
import com.example.model.TextTitleFont

/**
 * 336 real Text & Overlay Effects across 12 sub-categories.
 * Every preset applies real fonts, gradients, glows, outlines, bubbles, extrusions,
 * kinetic animators, curves, and blend modes to a live [TextOverlayItem].
 */
object VaultTextOverlayCatalog {

    private data class TextBase(
        val key: String,
        val name: String,
        val sample: String,
        val subCat: String,
        val font: TextTitleFont,
        val color: Long,
        val gradEnd: Long,
        val gradMid: Long,
        val stroke: Long,
        val glow: Long,
        val bg: Long,
        val bubble: TextBubblePreset,
        val aePreset: AeTextPreset,
        val curve: Float = 0f,
        val spacing: Float = 0f,
        val blend: OverlayBlendMode = OverlayBlendMode.NORMAL
    )

    private data class AnimTier(
        val key: String,
        val suffix: String,
        val badge: String,
        val entry: TextAnimationPreset,
        val loop: TextLoopAnimation,
        val animator: AeKineticAnimator,
        val strokeW: Float,
        val glowInt: Float,
        val shadowBlur: Float,
        val extrude: Float
    )

    private val tiers = listOf(
        AnimTier("pop", "Pop", "Pop", TextAnimationPreset.POP_SCALE, TextLoopAnimation.NONE, AeKineticAnimator.BOUNCE_POP, 3.0f, 0.55f, 4f, 0f),
        AnimTier("type", "Type", "Type", TextAnimationPreset.TYPEWRITER, TextLoopAnimation.NONE, AeKineticAnimator.TYPEWRITER, 2.2f, 0.45f, 3f, 2f),
        AnimTier("wave", "Wave", "Wave", TextAnimationPreset.SLIDE_UP, TextLoopAnimation.WAVE, AeKineticAnimator.WAVE_FLOAT, 2.8f, 0.72f, 6f, 4f),
        AnimTier("3d", "3D Glitch", "3D", TextAnimationPreset.GLITCH, TextLoopAnimation.PULSE, AeKineticAnimator.GLITCH_BURST, 3.6f, 0.90f, 8f, 8f)
    )

    // 84 curated title recipes (12 sub-categories × 7) × 4 animation/depth variants = 336 real presets
    private val bases: List<TextBase> = listOf(
        // 1. Neon & Cyber Saber (7)
        TextBase("nc_cyan", "Neon Saber Cyan", "CYBER", "Neon & Cyber Saber", TextTitleFont.BEBAS_NEUE, 0xFF00F5FF, 0xFF7B61FF, 0xFF38BDF8, 0xFFFFFFFF, 0xFF00F5FF, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NEON_SABER),
        TextBase("nc_pink", "Neon Pink Pulse", "VIBE", "Neon & Cyber Saber", TextTitleFont.MONTSERRAT, 0xFFEC4899, 0xFFF43F5E, 0xFFA855F7, 0xFFFFFFFF, 0xFFEC4899, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NEON_SABER),
        TextBase("nc_lime", "Acid Lime Glow", "DROP", "Neon & Cyber Saber", TextTitleFont.OSWALD, 0xFF84CC16, 0xFF22D3EE, 0xFF4ADE80, 0xFF090D16, 0xFF84CC16, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NEON_SABER),
        TextBase("nc_violet", "Plasma Violet", "NIGHT", "Neon & Cyber Saber", TextTitleFont.SPACE_GROTESK, 0xFFA855F7, 0xFFEC4899, 0xFF6366F1, 0xFFFFFFFF, 0xFFA855F7, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NEON_SABER),
        TextBase("nc_pill", "Neon Pill Tag", "LIVE NOW", "Neon & Cyber Saber", TextTitleFont.POPPINS, 0xFFFFFFFF, 0xFF00E5FF, 0xFF38BDF8, 0xFF00E5FF, 0xFF00E5FF, 0xCC09131F, TextBubblePreset.NEON_PILL, AeTextPreset.NEON_SABER),
        TextBase("nc_add", "Additive Glow Title", "GLOW", "Neon & Cyber Saber", TextTitleFont.BEBAS_NEUE, 0xFF22D3EE, 0xFFF43F5E, 0xFFA855F7, 0xFFFFFFFF, 0xFF22D3EE, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NEON_SABER, blend = OverlayBlendMode.ADD),
        TextBase("nc_laser", "Laser Amber Beam", "SPEED", "Neon & Cyber Saber", TextTitleFont.OSWALD, 0xFFFACC15, 0xFFF97316, 0xFFFDE047, 0xFF451A03, 0xFFF59E0B, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NEON_SABER),

        // 2. Luxury Gold & Chrome (7)
        TextBase("lg_gold", "Luxury 3D Gold", "ROYAL", "Luxury Gold & Chrome", TextTitleFont.PLAYFAIR, 0xFFFFF6C2, 0xFF7A4B00, 0xFFD4AF37, 0xFFFFE58F, 0xFFFFD54F, 0x00000000, TextBubblePreset.NONE, AeTextPreset.LUXURY_GOLD, spacing = 0.08f),
        TextBase("lg_chrome", "Liquid Chrome", "METAL", "Luxury Gold & Chrome", TextTitleFont.MONTSERRAT, 0xFFFFFFFF, 0xFF1F2937, 0xFF8B9BB4, 0xFFE5F2FF, 0xFFBDE0FE, 0x00000000, TextBubblePreset.NONE, AeTextPreset.LIQUID_CHROME, spacing = 0.06f),
        TextBase("lg_rose", "Rose Gold Luxe", "WEDDING", "Luxury Gold & Chrome", TextTitleFont.PLAYFAIR, 0xFFFFE4E6, 0xFF9F1239, 0xFFFDA4AF, 0xFFFFF1F2, 0xFFFB7185, 0x00000000, TextBubblePreset.NONE, AeTextPreset.LUXURY_GOLD),
        TextBase("lg_platinum", "Platinum Trophy", "NUMBER 1", "Luxury Gold & Chrome", TextTitleFont.BEBAS_NEUE, 0xFFF8FAFC, 0xFF475569, 0xFFCBD5E1, 0xFFFFFFFF, 0xFF94A3B8, 0x00000000, TextBubblePreset.NONE, AeTextPreset.LIQUID_CHROME, spacing = 0.10f),
        TextBase("lg_amber", "Bronze Crown", "CHAMPION", "Luxury Gold & Chrome", TextTitleFont.OSWALD, 0xFFFDE68A, 0xFF78350F, 0xFFD97706, 0xFF451A03, 0xFFF59E0B, 0x00000000, TextBubblePreset.NONE, AeTextPreset.LUXURY_GOLD),
        TextBase("lg_ribbon", "Gold Ribbon Banner", "PREMIUM", "Luxury Gold & Chrome", TextTitleFont.MONTSERRAT, 0xFFFFF6C2, 0xFFD4AF37, 0xFFF59E0B, 0xFF451A03, 0xFFFACC15, 0xCC1E1405, TextBubblePreset.RIBBON, AeTextPreset.LUXURY_GOLD),
        TextBase("lg_silver", "Titanium Edge", "PRO CUT", "Luxury Gold & Chrome", TextTitleFont.SPACE_GROTESK, 0xFFE2E8F0, 0xFF0F172A, 0xFF64748B, 0xFFF8FAFC, 0xFF38BDF8, 0x00000000, TextBubblePreset.NONE, AeTextPreset.LIQUID_CHROME),

        // 3. Glassmorphism & Blur (7)
        TextBase("gm_frost", "Frosted Glass Card", "MINIMAL", "Glassmorphism & Blur", TextTitleFont.PLUS_JAKARTA, 0xFFFFFFFF, 0xFFC4B5FD, 0xFFE0F2FE, 0xCCFFFFFF, 0xFF38BDF8, 0x660F172A, TextBubblePreset.TAG_BADGE, AeTextPreset.GLASSMORPHISM),
        TextBase("gm_clear", "Crystal Clear", "AESTHETIC", "Glassmorphism & Blur", TextTitleFont.SPACE_GROTESK, 0xFFF8FAFC, 0xFFBAE6FD, 0xFFE0F2FE, 0xAAFFFFFF, 0xFF7DD3FC, 0x441E293B, TextBubblePreset.NONE, AeTextPreset.GLASSMORPHISM, spacing = 0.14f),
        TextBase("gm_aqua", "Aqua Glass Pill", "NEW DROP", "Glassmorphism & Blur", TextTitleFont.POPPINS, 0xFFE0F2FE, 0xFF00E5FF, 0xFF7DD3FC, 0xCC00E5FF, 0xFF00E5FF, 0x55083344, TextBubblePreset.NEON_PILL, AeTextPreset.GLASSMORPHISM),
        TextBase("gm_rose", "Blush Frosted", "SOFT VIBE", "Glassmorphism & Blur", TextTitleFont.PLAYFAIR, 0xFFFFF1F2, 0xFFFBCFE8, 0xFFFCE7F3, 0xCCFFFFFF, 0xFFFDA4AF, 0x554C0519, TextBubblePreset.TAG_BADGE, AeTextPreset.GLASSMORPHISM),
        TextBase("gm_dark", "Obsidian Glass", "STUDIO", "Glassmorphism & Blur", TextTitleFont.MONTSERRAT, 0xFFF1F5F9, 0xFF94A3B8, 0xFFCBD5E1, 0x88FFFFFF, 0xFF38BDF8, 0x88020617, TextBubblePreset.CINEMA_BAR, AeTextPreset.GLASSMORPHISM),
        TextBase("gm_mint", "Mint Frost Badge", "FRESH", "Glassmorphism & Blur", TextTitleFont.PLUS_JAKARTA, 0xFFECFDF5, 0xFF6EE7B7, 0xFFA7F3D0, 0xCC6EE7B7, 0xFF10B981, 0x55064E3B, TextBubblePreset.TAG_BADGE, AeTextPreset.GLASSMORPHISM),
        TextBase("gm_violet", "Aurora Glass", "DREAM", "Glassmorphism & Blur", TextTitleFont.SPACE_GROTESK, 0xFFF5F3FF, 0xFFEC4899, 0xFFC4B5FD, 0xCCFFFFFF, 0xFFA855F7, 0x552E1065, TextBubblePreset.NONE, AeTextPreset.GLASSMORPHISM),

        // 4. Fire & Ember Titles (7)
        TextBase("fe_inferno", "Inferno Blaze", "ON FIRE", "Fire & Ember Titles", TextTitleFont.BEBAS_NEUE, 0xFFFFF8B8, 0xFFA80000, 0xFFFF6A00, 0xFF3D0600, 0xFFFF5722, 0x00000000, TextBubblePreset.NONE, AeTextPreset.FIRE_EMBER),
        TextBase("fe_lava", "Molten Lava", "EXPLOSIVE", "Fire & Ember Titles", TextTitleFont.OSWALD, 0xFFFDE047, 0xFF7F1D1D, 0xFFEF4444, 0xFF1C0404, 0xFFEA580C, 0x00000000, TextBubblePreset.NONE, AeTextPreset.FIRE_EMBER),
        TextBase("fe_diwali", "Diwali Spark Title", "SHUBH DIWALI", "Fire & Ember Titles", TextTitleFont.PLAYFAIR, 0xFFFEF08A, 0xFFB45309, 0xFFF97316, 0xFF451A03, 0xFFFACC15, 0x88451A03, TextBubblePreset.RIBBON, AeTextPreset.FIRE_EMBER),
        TextBase("fe_magma", "Magma Strike", "BOOM", "Fire & Ember Titles", TextTitleFont.MONTSERRAT, 0xFFFFEDD5, 0xFF991B1B, 0xFFFB923C, 0xFF2B0707, 0xFFF97316, 0x00000000, TextBubblePreset.NONE, AeTextPreset.FIRE_EMBER),
        TextBase("fe_phoenix", "Phoenix Gold", "RISE UP", "Fire & Ember Titles", TextTitleFont.BEBAS_NEUE, 0xFFFEF9C3, 0xFFEA580C, 0xFFFACC15, 0xFF431407, 0xFFF59E0B, 0x00000000, TextBubblePreset.NONE, AeTextPreset.FIRE_EMBER),
        TextBase("fe_ember_b", "Ember Brush Tag", "HOT TAKE", "Fire & Ember Titles", TextTitleFont.POPPINS, 0xFFFFF8B8, 0xFFEA580C, 0xFFF97316, 0xFF3D0600, 0xFFEF4444, 0xCC2A0A04, TextBubblePreset.BRUSH_BANNER, AeTextPreset.FIRE_EMBER),
        TextBase("fe_blue_f", "Blue Plasma Flame", "ICE FIRE", "Fire & Ember Titles", TextTitleFont.OSWALD, 0xFFE0F2FE, 0xFF1D4ED8, 0xFF00E5FF, 0xFF0F172A, 0xFF38BDF8, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NEON_SABER),

        // 5. Kinetic Typewriter (7)
        TextBase("kt_mono", "Code Terminal", "> RUN_EDIT", "Kinetic Typewriter", TextTitleFont.JETBRAINS_MONO, 0xFF4ADE80, 0xFF00E5FF, 0xFF10B981, 0xFF052E16, 0xFF22C55E, 0xCC020617, TextBubblePreset.TAG_BADGE, AeTextPreset.NONE),
        TextBase("kt_doc", "Documentary Sub", "CHAPTER 01", "Kinetic Typewriter", TextTitleFont.SPACE_GROTESK, 0xFFF8FAFC, 0xFFCBD5E1, 0xFFE2E8F0, 0xFF0F172A, 0xFF94A3B8, 0x99020617, TextBubblePreset.CINEMA_BAR, AeTextPreset.NONE, spacing = 0.12f),
        TextBase("kt_yellow", "News Flash Type", "BREAKING", "Kinetic Typewriter", TextTitleFont.OSWALD, 0xFFFACC15, 0xFFF59E0B, 0xFFFEF08A, 0xFF090D16, 0xFFFACC15, 0xCC0F172A, TextBubblePreset.CINEMA_BAR, AeTextPreset.NONE),
        TextBase("kt_vlog", "Clean Vlog Type", "DAY IN LIFE", "Kinetic Typewriter", TextTitleFont.PLUS_JAKARTA, 0xFFFFFFFF, 0xFFE0F2FE, 0xFFF8FAFC, 0xFF1E293B, 0xFF38BDF8, 0x880F172A, TextBubblePreset.TAG_BADGE, AeTextPreset.NONE),
        TextBase("kt_amber", "Amber Console", "LOADING...", "Kinetic Typewriter", TextTitleFont.JETBRAINS_MONO, 0xFFFDE68A, 0xFFF97316, 0xFFF59E0B, 0xFF451A03, 0xFFF59E0B, 0xCC1C1917, TextBubblePreset.TAG_BADGE, AeTextPreset.NONE),
        TextBase("kt_red", "REC Timestamp", "● REC 00:12", "Kinetic Typewriter", TextTitleFont.JETBRAINS_MONO, 0xFFFFFFFF, 0xFFEF4444, 0xFFFCA5A5, 0xFF7F1D1D, 0xFFEF4444, 0xCC09090B, TextBubblePreset.TAG_BADGE, AeTextPreset.NONE),
        TextBase("kt_poem", "Minimal Quote", "keep creating", "Kinetic Typewriter", TextTitleFont.PLAYFAIR, 0xFFF8FAFC, 0xFFFDE68A, 0xFFE2E8F0, 0xFF0F172A, 0xFFFDE68A, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NONE, spacing = 0.06f),

        // 6. Glitch & Hacker Titles (7)
        TextBase("gh_cyber", "Cyberpunk Glitch", "SYSTEM ERR", "Glitch & Hacker Titles", TextTitleFont.JETBRAINS_MONO, 0xFF00FFE7, 0xFFFF0055, 0xFFFFFFFF, 0xFF0B0F19, 0xFFFF0055, 0x00000000, TextBubblePreset.NONE, AeTextPreset.CYBERPUNK_GLITCH),
        TextBase("gh_matrix", "Matrix Access", "ACCESS OK", "Glitch & Hacker Titles", TextTitleFont.JETBRAINS_MONO, 0xFF22C55E, 0xFF064E3B, 0xFF86EFAC, 0xFF020617, 0xFF10B981, 0xCC020617, TextBubblePreset.TAG_BADGE, AeTextPreset.CYBERPUNK_GLITCH),
        TextBase("gh_rgb", "RGB Chromatic", "NO SIGNAL", "Glitch & Hacker Titles", TextTitleFont.BEBAS_NEUE, 0xFFFFFFFF, 0xFFEC4899, 0xFF00E5FF, 0xFF090D16, 0xFF00E5FF, 0x00000000, TextBubblePreset.NONE, AeTextPreset.CYBERPUNK_GLITCH),
        TextBase("gh_crimson", "Crimson Alert", "WARNING", "Glitch & Hacker Titles", TextTitleFont.OSWALD, 0xFFFECACA, 0xFF991B1B, 0xFFEF4444, 0xFF450A0A, 0xFFEF4444, 0xAA180404, TextBubblePreset.CINEMA_BAR, AeTextPreset.CYBERPUNK_GLITCH),
        TextBase("gh_synth", "Synthwave Tear", "RETRO 84", "Glitch & Hacker Titles", TextTitleFont.MONTSERRAT, 0xFFEC4899, 0xFF38BDF8, 0xFFA855F7, 0xFF1E1B4B, 0xFFEC4899, 0x00000000, TextBubblePreset.NONE, AeTextPreset.CYBERPUNK_GLITCH),
        TextBase("gh_vhs", "VHS Tracking Title", "PLAY ▸", "Glitch & Hacker Titles", TextTitleFont.JETBRAINS_MONO, 0xFFFDE68A, 0xFF38BDF8, 0xFFFFFFFF, 0xFF0F172A, 0xFF00E5FF, 0x88090D16, TextBubblePreset.NONE, AeTextPreset.CYBERPUNK_GLITCH),
        TextBase("gh_phonk", "Phonk Brutal", "DRIFT", "Glitch & Hacker Titles", TextTitleFont.BEBAS_NEUE, 0xFF00F5FF, 0xFFA855F7, 0xFFFFFFFF, 0xFF020617, 0xFFFF0055, 0x00000000, TextBubblePreset.NONE, AeTextPreset.CYBERPUNK_GLITCH),

        // 7. Bold Viral Reels (7)
        TextBase("bv_hook", "Viral Hook Yellow", "WAIT FOR IT", "Bold Viral Reels", TextTitleFont.BEBAS_NEUE, 0xFFFACC15, 0xFFF59E0B, 0xFFFEF08A, 0xFF000000, 0xFFFACC15, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NONE),
        TextBase("bv_white", "Clean White Punch", "MUST WATCH", "Bold Viral Reels", TextTitleFont.MONTSERRAT, 0xFFFFFFFF, 0xFFE2E8F0, 0xFFF8FAFC, 0xFF000000, 0xFF00E5FF, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NONE),
        TextBase("bv_red", "Urgent Red Alert", "DON'T SKIP", "Bold Viral Reels", TextTitleFont.OSWALD, 0xFFFFFFFF, 0xFFEF4444, 0xFFFCA5A5, 0xFF7F1D1D, 0xFFEF4444, 0xDDDC2626, TextBubblePreset.TAG_BADGE, AeTextPreset.NONE),
        TextBase("bv_cyan", "Creator Cyan Pop", "PRO TIP", "Bold Viral Reels", TextTitleFont.POPPINS, 0xFF041016, 0xFF00E5FF, 0xFF38BDF8, 0xFFFFFFFF, 0xFF00E5FF, 0xEE00E5FF, TextBubblePreset.NEON_PILL, AeTextPreset.NONE),
        TextBase("bv_grad", "Reel Gradient 3D", "EPIC EDIT", "Bold Viral Reels", TextTitleFont.BEBAS_NEUE, 0xFF38BDF8, 0xFFEC4899, 0xFFA855F7, 0xFFFFFFFF, 0xFFA855F7, 0x00000000, TextBubblePreset.NONE, AeTextPreset.GRADIENT_EXTRUSION),
        TextBase("bv_green", "Money Green Pop", "TOP SECRET", "Bold Viral Reels", TextTitleFont.MONTSERRAT, 0xFF4ADE80, 0xFF16A34A, 0xFF86EFAC, 0xFF052E16, 0xFF22C55E, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NONE),
        TextBase("bv_brush", "Brush Swipe Hook", "OMG LOOK", "Bold Viral Reels", TextTitleFont.POPPINS, 0xFFFFFFFF, 0xFFFACC15, 0xFFFEF08A, 0xFF000000, 0xFFF97316, 0xDD7C3AED, TextBubblePreset.BRUSH_BANNER, AeTextPreset.GRADIENT_EXTRUSION),

        // 8. Hindi & Desi Creator (7)
        TextBase("hd_namaste", "Desi Gold Title", "नमस्ते", "Hindi & Desi Creator", TextTitleFont.NOTO_DEVANAGARI, 0xFFFFF6C2, 0xFFB45309, 0xFFFACC15, 0xFF451A03, 0xFFF59E0B, 0x00000000, TextBubblePreset.NONE, AeTextPreset.LUXURY_GOLD),
        TextBase("hd_dhamaka", "Dhamaka Neon", "धमाका", "Hindi & Desi Creator", TextTitleFont.NOTO_DEVANAGARI, 0xFFFACC15, 0xFFEC4899, 0xFFF97316, 0xFF090D16, 0xFFEC4899, 0x00000000, TextBubblePreset.NONE, AeTextPreset.GRADIENT_EXTRUSION),
        TextBase("hd_shayari", "Shayari Velvet", "दिल की बात", "Hindi & Desi Creator", TextTitleFont.NOTO_DEVANAGARI, 0xFFFCE7F3, 0xFFFB7185, 0xFFFBCFE8, 0xFF4C0519, 0xFFEC4899, 0x881E1B4B, TextBubblePreset.NONE, AeTextPreset.GLASSMORPHISM),
        TextBase("hd_holi", "Holi Color Pop", "हैप्पी होली", "Hindi & Desi Creator", TextTitleFont.NOTO_DEVANAGARI, 0xFF00F5FF, 0xFFEC4899, 0xFFFACC15, 0xFFFFFFFF, 0xFFEC4899, 0x00000000, TextBubblePreset.NONE, AeTextPreset.GRADIENT_EXTRUSION),
        TextBase("hd_shaadi", "Shaadi Royal Card", "शुभ विवाह", "Hindi & Desi Creator", TextTitleFont.NOTO_DEVANAGARI, 0xFFFEF08A, 0xFF7C2D12, 0xFFD97706, 0xFF451A03, 0xFFFACC15, 0xCC7F1D1D, TextBubblePreset.RIBBON, AeTextPreset.LUXURY_GOLD),
        TextBase("hd_cricket", "Cricket Six Hype", "SIXER!", "Hindi & Desi Creator", TextTitleFont.BEBAS_NEUE, 0xFF4ADE80, 0xFF00E5FF, 0xFFFACC15, 0xFF052E16, 0xFF22C55E, 0x00000000, TextBubblePreset.NONE, AeTextPreset.GRADIENT_EXTRUSION),
        TextBase("hd_hinglish", "Hinglish Vlog Sub", "BHAI OP!", "Hindi & Desi Creator", TextTitleFont.POPPINS, 0xFFFFFFFF, 0xFFFACC15, 0xFF00E5FF, 0xFF000000, 0xFFFACC15, 0xBB0F172A, TextBubblePreset.SPEECH_BUBBLE, AeTextPreset.NONE),

        // 9. Cinema & Trailer Cards (7)
        TextBase("ct_epic", "IMAX Trailer Title", "THE BEGINNING", "Cinema & Trailer Cards", TextTitleFont.OSWALD, 0xFFF8FAFC, 0xFF94A3B8, 0xFFCBD5E1, 0xFF020617, 0xFF38BDF8, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NONE, spacing = 0.22f),
        TextBase("ct_serif", "Oscar Serif Card", "Memories", "Cinema & Trailer Cards", TextTitleFont.PLAYFAIR, 0xFFFEF3C7, 0xFFD97706, 0xFFFDE68A, 0xFF1C1917, 0xFFF59E0B, 0x00000000, TextBubblePreset.NONE, AeTextPreset.LUXURY_GOLD, spacing = 0.10f),
        TextBase("ct_bar", "Letterbox Title", "DIRECTED BY YOU", "Cinema & Trailer Cards", TextTitleFont.SPACE_GROTESK, 0xFFE2E8F0, 0xFF64748B, 0xFFCBD5E1, 0xFF020617, 0xFF00E5FF, 0xDD020617, TextBubblePreset.CINEMA_BAR, AeTextPreset.NONE, spacing = 0.18f),
        TextBase("ct_noir", "Noir Detective", "MIDNIGHT", "Cinema & Trailer Cards", TextTitleFont.PLAYFAIR, 0xFFFFFFFF, 0xFF475569, 0xFF94A3B8, 0xFF000000, 0xFFE2E8F0, 0x00000000, TextBubblePreset.NONE, AeTextPreset.LIQUID_CHROME, spacing = 0.16f),
        TextBase("ct_scifi", "Sci-Fi Horizon", "HORIZON", "Cinema & Trailer Cards", TextTitleFont.SPACE_GROTESK, 0xFFE0F2FE, 0xFF0284C7, 0xFF38BDF8, 0xFF082F49, 0xFF00E5FF, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NEON_SABER, spacing = 0.26f),
        TextBase("ct_coming", "Coming Soon", "COMING SOON", "Cinema & Trailer Cards", TextTitleFont.BEBAS_NEUE, 0xFFFDE68A, 0xFFF97316, 0xFFFACC15, 0xFF090D16, 0xFFF59E0B, 0xAA020617, TextBubblePreset.CINEMA_BAR, AeTextPreset.NONE, spacing = 0.16f),
        TextBase("ct_end", "Credits End Card", "FIN.", "Cinema & Trailer Cards", TextTitleFont.PLAYFAIR, 0xFFF8FAFC, 0xFFE2E8F0, 0xFFFFFFFF, 0xFF000000, 0xFFFFFFFF, 0x00000000, TextBubblePreset.NONE, AeTextPreset.GLASSMORPHISM, spacing = 0.20f),

        // 10. Comic & Speech Bubbles (7)
        TextBase("cb_speech", "Speech Callout", "HEY GUYS!", "Comic & Speech Bubbles", TextTitleFont.POPPINS, 0xFF0F172A, 0xFF1E293B, 0xFF334155, 0xFFFFFFFF, 0xFF38BDF8, 0xEEFFFFFF, TextBubblePreset.SPEECH_BUBBLE, AeTextPreset.NONE),
        TextBase("cb_cloud", "Comic Cloud Boom", "BOOM!", "Comic & Speech Bubbles", TextTitleFont.BEBAS_NEUE, 0xFFDC2626, 0xFFF59E0B, 0xFFFACC15, 0xFF090D16, 0xFFFACC15, 0xEEFACC15, TextBubblePreset.COMIC_CLOUD, AeTextPreset.NONE),
        TextBase("cb_wow", "Comic WOW Pop", "WOW!", "Comic & Speech Bubbles", TextTitleFont.MONTSERRAT, 0xFFFFFFFF, 0xFFEC4899, 0xFF38BDF8, 0xFF000000, 0xFFEC4899, 0xEEEC4899, TextBubblePreset.COMIC_CLOUD, AeTextPreset.GRADIENT_EXTRUSION),
        TextBase("cb_talk", "Podcast Bubble", "LISTEN...", "Comic & Speech Bubbles", TextTitleFont.PLUS_JAKARTA, 0xFFF8FAFC, 0xFF7DD3FC, 0xFF38BDF8, 0xFF0C4A6E, 0xFF00E5FF, 0xDD0F172A, TextBubblePreset.SPEECH_BUBBLE, AeTextPreset.GLASSMORPHISM),
        TextBase("cb_brush", "Brush Paint Quote", "REAL TALK", "Comic & Speech Bubbles", TextTitleFont.PACIFICO, 0xFFFFFFFF, 0xFFFDE047, 0xFFFB7185, 0xFF1E1B4B, 0xFFEC4899, 0xDD9333EA, TextBubblePreset.BRUSH_BANNER, AeTextPreset.NONE),
        TextBase("cb_tag", "Price/Tag Callout", "SAVE THIS", "Comic & Speech Bubbles", TextTitleFont.POPPINS, 0xFF041016, 0xFF10B981, 0xFF34D399, 0xFFFFFFFF, 0xFF10B981, 0xEE34D399, TextBubblePreset.TAG_BADGE, AeTextPreset.NONE),
        TextBase("cb_rib", "Victory Ribbon", "WINNER", "Comic & Speech Bubbles", TextTitleFont.OSWALD, 0xFFFEF9C3, 0xFFD97706, 0xFFFACC15, 0xFF451A03, 0xFFFACC15, 0xDDB45309, TextBubblePreset.RIBBON, AeTextPreset.LUXURY_GOLD),

        // 11. Soft Gradient & Curve (7)
        TextBase("sg_arc_up", "Rainbow Arc Up", "SUMMER VIBES", "Soft Gradient & Curve", TextTitleFont.PACIFICO, 0xFFFACC15, 0xFFEC4899, 0xFF38BDF8, 0xFF1E1B4B, 0xFFEC4899, 0x00000000, TextBubblePreset.NONE, AeTextPreset.GRADIENT_EXTRUSION, curve = 38f),
        TextBase("sg_arc_dn", "Sunset Arc Down", "GOLDEN HOUR", "Soft Gradient & Curve", TextTitleFont.POPPINS, 0xFFFDE68A, 0xFFEA580C, 0xFFF59E0B, 0xFF431407, 0xFFF97316, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NONE, curve = -36f),
        TextBase("sg_halo", "Halo Ring Title", "CELEBRATE", "Soft Gradient & Curve", TextTitleFont.MONTSERRAT, 0xFFFFFFFF, 0xFFC4B5FD, 0xFF7DD3FC, 0xFF312E81, 0xFFA855F7, 0x00000000, TextBubblePreset.NONE, AeTextPreset.GLASSMORPHISM, curve = 55f),
        TextBase("sg_peach", "Peach Script Curve", "aesthetic", "Soft Gradient & Curve", TextTitleFont.PACIFICO, 0xFFFFE4E6, 0xFFFB923C, 0xFFFDA4AF, 0xFF7C2D12, 0xFFFDBA74, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NONE, curve = 24f),
        TextBase("sg_aqua", "Ocean Wave Curve", "TRAVEL DIARY", "Soft Gradient & Curve", TextTitleFont.SPACE_GROTESK, 0xFFBAE6FD, 0xFF0D9488, 0xFF38BDF8, 0xFF042F2E, 0xFF22D3EE, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NEON_SABER, curve = -28f),
        TextBase("sg_mint", "Mint Blossom", "SPRING 2026", "Soft Gradient & Curve", TextTitleFont.PLUS_JAKARTA, 0xFFD1FAE5, 0xFFEC4899, 0xFF6EE7B7, 0xFF064E3B, 0xFF34D399, 0x00000000, TextBubblePreset.NONE, AeTextPreset.NONE, curve = 30f),
        TextBase("sg_lilac", "Lilac Dream Arc", "sweet dreams", "Soft Gradient & Curve", TextTitleFont.PACIFICO, 0xFFF5F3FF, 0xFFEC4899, 0xFFC4B5FD, 0xFF4C1D95, 0xFFA855F7, 0x00000000, TextBubblePreset.NONE, AeTextPreset.GLASSMORPHISM, curve = 42f),

        // 12. Lower-Third & HUD Badges (7)
        TextBase("lt_sub", "Subscribe Pill", "SUBSCRIBE", "Lower-Third & HUD Badges", TextTitleFont.POPPINS, 0xFFFFFFFF, 0xFFDC2626, 0xFFEF4444, 0xFFFFFFFF, 0xFFEF4444, 0xEEDC2626, TextBubblePreset.NEON_PILL, AeTextPreset.NONE),
        TextBase("lt_follow", "Follow Handle", "@createedit", "Lower-Third & HUD Badges", TextTitleFont.PLUS_JAKARTA, 0xFFF8FAFC, 0xFF38BDF8, 0xFF00E5FF, 0xFF00E5FF, 0xFF00E5FF, 0xCC0F172A, TextBubblePreset.NEON_PILL, AeTextPreset.GLASSMORPHISM),
        TextBase("lt_news", "Studio Lower-Third", "BREAKING NEWS", "Lower-Third & HUD Badges", TextTitleFont.MONTSERRAT, 0xFFFFFFFF, 0xFF0EA5E9, 0xFF38BDF8, 0xFF0284C7, 0xFF38BDF8, 0xDD0F172A, TextBubblePreset.CINEMA_BAR, AeTextPreset.NONE),
        TextBase("lt_host", "Podcast Speaker", "HOST • NAME", "Lower-Third & HUD Badges", TextTitleFont.SPACE_GROTESK, 0xFFF8FAFC, 0xFFF59E0B, 0xFFFDE68A, 0xFFF59E0B, 0xFFF59E0B, 0xCC090D16, TextBubblePreset.TAG_BADGE, AeTextPreset.NONE),
        TextBase("lt_loc", "Location Pin Tag", "MUMBAI, IN", "Lower-Third & HUD Badges", TextTitleFont.PLUS_JAKARTA, 0xFFECFDF5, 0xFF10B981, 0xFF34D399, 0xFF10B981, 0xFF10B981, 0xCC064E3B, TextBubblePreset.TAG_BADGE, AeTextPreset.NONE),
        TextBase("lt_step", "Tutorial Step Badge", "STEP 01", "Lower-Third & HUD Badges", TextTitleFont.JETBRAINS_MONO, 0xFF041016, 0xFF00E5FF, 0xFF7DD3FC, 0xFFFFFFFF, 0xFF00E5FF, 0xEE00E5FF, TextBubblePreset.TAG_BADGE, AeTextPreset.NONE),
        TextBase("lt_part", "Part 2 Ribbon", "PART 02", "Lower-Third & HUD Badges", TextTitleFont.BEBAS_NEUE, 0xFFFEF08A, 0xFFA855F7, 0xFFEC4899, 0xFFFFFFFF, 0xFFA855F7, 0xDD3B0764, TextBubblePreset.RIBBON, AeTextPreset.GRADIENT_EXTRUSION)
    )

    val presets: List<FxVaultPreset> by lazy {
        buildList(bases.size * tiers.size) {
            bases.forEach { b ->
                tiers.forEach { t ->
                    add(
                        FxVaultPreset(
                            id = "vtx_${b.key}_${t.key}",
                            name = if (t.key == "pop") b.name else "${b.name} ${t.suffix}",
                            superCategory = FxSuperCategory.TEXT_OVERLAY,
                            subCategory = b.subCat,
                            badge = t.badge,
                            swatchA = b.color,
                            swatchB = b.gradEnd,
                            payload = FxVaultPayload.TextOverlay(
                                sampleText = b.sample,
                                font = b.font,
                                textColorHex = b.color,
                                useGradient = true,
                                gradientEndColorHex = b.gradEnd,
                                aeGradientMidColorHex = b.gradMid,
                                outlineColorHex = b.stroke,
                                outlineWidthDp = t.strokeW,
                                shadowBlur = t.shadowBlur,
                                shadowOpacity = if (t.shadowBlur > 0f) 0.72f else 0f,
                                glowColorHex = b.glow,
                                glowIntensity = t.glowInt,
                                backgroundColorHex = b.bg,
                                backgroundOpacity = if (b.bg == 0x00000000L) 0f else 0.88f,
                                bubblePreset = b.bubble,
                                entryAnimation = t.entry,
                                loopAnimation = t.loop,
                                aePreset = b.aePreset,
                                aeAnimator = t.animator,
                                extrusionDepth = t.extrude,
                                glassBlur = if (b.aePreset == AeTextPreset.GLASSMORPHISM) 0.75f else 0f,
                                curveDegrees = b.curve,
                                letterSpacingEm = b.spacing,
                                blendMode = b.blend
                            )
                        )
                    )
                }
            }
        }
    }
}
