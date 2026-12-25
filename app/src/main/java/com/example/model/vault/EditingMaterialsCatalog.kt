package com.example.model.vault

import com.example.R
import com.example.model.StickerPreset
import com.example.model.VideoEffectType
import java.util.Locale

enum class EditingMaterialCategory(val label: String) {
    ALL("All"),
    GREEN_SCREEN("Green Screen"),
    OVERLAYS("Overlays"),
    LIGHT_LEAKS("Light Leaks"),
    BACKGROUNDS("Backgrounds"),
    CALLOUTS("Callouts"),
    EFFECTS("FX Pack"),
    STICKERS("Stickers"),
    SFX_AUDIO("SFX & Audio"),
    FRAMES("Frames & HUD"),
    DESI_FEST("Desi & Fest")
}

sealed class EditingMaterialAction {
    data class AddChromaOrSlateClip(
        val headline: String,
        val subtitle: String,
        val colorInt: Int
    ) : EditingMaterialAction()

    data class AddEffectClip(val effectType: VideoEffectType) : EditingMaterialAction()
    data class AddSticker(val preset: StickerPreset) : EditingMaterialAction()
    data object AddTextCallout : EditingMaterialAction()
    data object OpenFxVault : EditingMaterialAction()
    data object OpenTransitions : EditingMaterialAction()
    data object OpenStockMedia : EditingMaterialAction()
    data object OpenVoiceSfx : EditingMaterialAction()
    data object OpenPipOverlay : EditingMaterialAction()
}

data class EditingMaterialItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: EditingMaterialCategory,
    val badge: String,
    val glyph: String,
    val swatchA: Long,
    val swatchB: Long,
    val drawableResId: Int? = null,
    val action: EditingMaterialAction
)

/**
 * Curated, zero-bloat Editing Materials Library uniting every everyday creator asset:
 * - Green Screen & Chroma Key overlays (subscribe, arrows, confetti, fire, smoke, glitch, etc.)
 * - Light Leaks, Overlays & FX packs (real engine-executable GPU shaders)
 * - Real photographic + studio + chroma backgrounds
 * - Callouts, Stickers, Frames/HUDs, Desi & Festival packs, and direct Stock/SFX hubs
 */
object EditingMaterialsCatalog {

    val items: List<EditingMaterialItem> by lazy {
        val greenScreen = listOf(
            EditingMaterialItem("gs_chroma_pure", "Pure Green Screen", "Chroma key ready • #00FF00", EditingMaterialCategory.GREEN_SCREEN, "CHROMA", "🟩", 0xFF00C853L, 0xFF00E676L, action = EditingMaterialAction.AddChromaOrSlateClip("GREEN SCREEN", "Apply Cutout → Chroma", 0xFF00B140.toInt())),
            EditingMaterialItem("gs_blue_screen", "Studio Blue Screen", "Chroma key ready • #0047AB", EditingMaterialCategory.GREEN_SCREEN, "CHROMA", "🟦", 0xFF0047ABL, 0xFF1E88E5L, action = EditingMaterialAction.AddChromaOrSlateClip("BLUE SCREEN", "Apply Cutout → Chroma", 0xFF0047AB.toInt())),
            EditingMaterialItem("gs_subscribe", "Subscribe Bell Overlay", "Green screen CTA badge", EditingMaterialCategory.GREEN_SCREEN, "GS", "🔔", 0xFF00B140L, 0xFF065F46L, action = EditingMaterialAction.AddSticker(StickerPreset.BELL_NOTIFY)),
            EditingMaterialItem("gs_like_btn", "Like Thumbs-Up Pop", "Animated green screen", EditingMaterialCategory.GREEN_SCREEN, "GS", "👍", 0xFF00B140L, 0xFF047857L, action = EditingMaterialAction.AddSticker(StickerPreset.LIKE_THUMBS_UP)),
            EditingMaterialItem("gs_fire", "Fire Flame Burst", "Hot VFX energy overlay", EditingMaterialCategory.GREEN_SCREEN, "VFX", "🔥", 0xFF00B140L, 0xFFEA580CL, action = EditingMaterialAction.AddSticker(StickerPreset.VFX_FIRE)),
            EditingMaterialItem("gs_explode", "Explosion Boom", "Beat drop reaction hit", EditingMaterialCategory.GREEN_SCREEN, "GS", "💥", 0xFF00B140L, 0xFFDC2626L, action = EditingMaterialAction.AddSticker(StickerPreset.VFX_EXPLOSION)),
            EditingMaterialItem("gs_party", "Party Confetti Burst", "Celebration & hype pop", EditingMaterialCategory.GREEN_SCREEN, "GS", "🎉", 0xFF00B140L, 0xFF16A34AL, action = EditingMaterialAction.AddSticker(StickerPreset.EMOJI_PARTY)),
            EditingMaterialItem("gs_heart", "Floating Hearts", "Reel love burst overlay", EditingMaterialCategory.GREEN_SCREEN, "GS", "❤️", 0xFF00B140L, 0xFFE11D48L, action = EditingMaterialAction.AddSticker(StickerPreset.VFX_HEARTS)),
            EditingMaterialItem("gs_arrow", "Neon Pointer Arrow", "Highlight details fast", EditingMaterialCategory.GREEN_SCREEN, "GS", "➡️", 0xFF00B140L, 0xFF00C4D8L, action = EditingMaterialAction.AddSticker(StickerPreset.HAND_ARROW)),
            EditingMaterialItem("gs_crown", "VIP Crown Pop", "Winner & highlight badge", EditingMaterialCategory.GREEN_SCREEN, "GS", "👑", 0xFF00B140L, 0xFFD97706L, action = EditingMaterialAction.AddSticker(StickerPreset.EMOJI_CROWN)),
            EditingMaterialItem("gs_online_search", "More Green Screens", "Search online footage", EditingMaterialCategory.GREEN_SCREEN, "WEB", "🌐", 0xFF059669L, 0xFF00C4D8L, action = EditingMaterialAction.OpenStockMedia)
        )

        val backgrounds = listOf(
            EditingMaterialItem("bg_neon_reel", "Neon Street Reel", "Real 9:16 photo clip", EditingMaterialCategory.BACKGROUNDS, "HD", "🌃", 0xFF0F172AL, 0xFF00C4D8L, R.drawable.img_tpl_reel_neon, EditingMaterialAction.AddChromaOrSlateClip("NEON NIGHT", "Create Edit Studio", 0xFF0A2438.toInt())),
            EditingMaterialItem("bg_cinema_reel", "Golden Cinema Look", "Real 9:16 film backdrop", EditingMaterialCategory.BACKGROUNDS, "4K", "🎬", 0xFF3F2305L, 0xFFD97706L, R.drawable.img_tpl_reel_cinematic, EditingMaterialAction.AddChromaOrSlateClip("CINEMATIC", "Film Backdrop", 0xFF422006.toInt())),
            EditingMaterialItem("bg_vlog_reel", "Travel Vlog Scene", "Real 9:16 sunset clip", EditingMaterialCategory.BACKGROUNDS, "HD", "🌄", 0xFF0C4A6EL, 0xFF0284C7L, R.drawable.img_tpl_reel_vlog, EditingMaterialAction.AddChromaOrSlateClip("TRAVEL VLOG", "Daily Edit", 0xFF0C4A6E.toInt())),
            EditingMaterialItem("bg_desi_reel", "Festive Lights Scene", "Real 9:16 warm bokeh", EditingMaterialCategory.BACKGROUNDS, "HD", "🪔", 0xFF7C2D12L, 0xFFF59E0BL, R.drawable.img_tpl_reel_desi, EditingMaterialAction.AddChromaOrSlateClip("FESTIVE", "Special Edit", 0xFF7C2D12.toInt())),
            EditingMaterialItem("bg_black_matte", "Matte Black Title", "Clean intro/outro card", EditingMaterialCategory.BACKGROUNDS, "PRO", "⬛", 0xFF111318L, 0xFF27272AL, action = EditingMaterialAction.AddChromaOrSlateClip("TITLE", "Clean Minimal Intro", 0xFF111318.toInt())),
            EditingMaterialItem("bg_white_clean", "Crisp White Canvas", "CapCut clean slide card", EditingMaterialCategory.BACKGROUNDS, "NEW", "⬜", 0xFFE5E7EBL, 0xFFFFFFFFL, action = EditingMaterialAction.AddChromaOrSlateClip("HELLO", "Minimal Clean Card", 0xFF00B8CC.toInt())),
            EditingMaterialItem("bg_stock_video", "Online Stock Clips", "Millions of HD clips", EditingMaterialCategory.BACKGROUNDS, "LIVE", "🎞️", 0xFF00B8CCL, 0xFF2563EBL, action = EditingMaterialAction.OpenStockMedia)
        )

        val overlaysAndEffects = listOf(
            EditingMaterialItem("fx_halo_blur", "Halo Glow Blur", "Dreamy soft focus FX", EditingMaterialCategory.LIGHT_LEAKS, "GPU", "✨", 0xFFF59E0BL, 0xFFFEF08AL, action = EditingMaterialAction.AddEffectClip(VideoEffectType.HALO_BLUR)),
            EditingMaterialItem("fx_bokeh", "Golden Bokeh Lights", "Warm cinema lens orbs", EditingMaterialCategory.LIGHT_LEAKS, "GPU", "💫", 0xFFD97706L, 0xFF78350FL, action = EditingMaterialAction.AddEffectClip(VideoEffectType.BOKEH_LENS)),
            EditingMaterialItem("fx_soft_glow", "Creamy Dream Glow", "Soft highlight bloom", EditingMaterialCategory.LIGHT_LEAKS, "GPU", "🌟", 0xFFEC4899L, 0xFFFCE7F3L, action = EditingMaterialAction.AddEffectClip(VideoEffectType.CREAMY_GLOW)),
            EditingMaterialItem("fx_edge_glow", "Neon Edge Outline", "Cyber glowing edges", EditingMaterialCategory.OVERLAYS, "GPU", "⚡", 0xFF00C4D8L, 0xFF0E7490L, action = EditingMaterialAction.AddEffectClip(VideoEffectType.EDGE_GLOW)),
            EditingMaterialItem("fx_hdr", "HDR Crisp Boost", "Sharp pro detail punch", EditingMaterialCategory.OVERLAYS, "4K", "📸", 0xFF2563EBL, 0xFF0F172AL, action = EditingMaterialAction.AddEffectClip(VideoEffectType.HDR_FX)),
            EditingMaterialItem("fx_vignette", "Cinema Vignette", "Moody frame focus", EditingMaterialCategory.FRAMES, "GPU", "🎞️", 0xFF1F2937L, 0xFF4B5563L, action = EditingMaterialAction.AddEffectClip(VideoEffectType.VIGNETTE_FX)),
            EditingMaterialItem("fx_wide_angle", "Wide Action Lens", "GoPro / fisheye warp", EditingMaterialCategory.FRAMES, "GPU", "🎥", 0xFF7C3AEDL, 0xFF1E1B4BL, action = EditingMaterialAction.AddEffectClip(VideoEffectType.WIDE_ANGLE)),
            EditingMaterialItem("fx_pixel", "Pixel Mosaic Blur", "Censor & retro overlay", EditingMaterialCategory.OVERLAYS, "GPU", "🧩", 0xFF334155L, 0xFF64748BL, action = EditingMaterialAction.AddEffectClip(VideoEffectType.PIXEL_BLUR)),
            EditingMaterialItem("fx_motion_blur", "Whip Motion Blur", "Smooth speed energy", EditingMaterialCategory.EFFECTS, "HOT", "💨", 0xFF0EA5E9L, 0xFF1D4ED8L, action = EditingMaterialAction.AddEffectClip(VideoEffectType.MOTION_BLUR)),
            EditingMaterialItem("fx_damaged", "Film Burn Vignette", "Vintage damaged border", EditingMaterialCategory.FRAMES, "VHS", "📽️", 0xFF991B1BL, 0xFF450A0AL, action = EditingMaterialAction.AddEffectClip(VideoEffectType.DAMAGED_VIGNETTE)),
            EditingMaterialItem("fx_vault_all", "Full 4,740+ FX Vault", "60+ categories of effects", EditingMaterialCategory.EFFECTS, "PRO", "🚀", 0xFF00C4D8L, 0xFF7C3AEDL, action = EditingMaterialAction.OpenFxVault),
            EditingMaterialItem("fx_transitions", "1,056+ Transitions", "Whip, fade, 3D, glitch", EditingMaterialCategory.EFFECTS, "PRO", "🔀", 0xFF0FA89DL, 0xFF00C4D8L, action = EditingMaterialAction.OpenTransitions),
            EditingMaterialItem("fx_pip_layer", "Add Video Overlay", "Layer video or photo PiP", EditingMaterialCategory.OVERLAYS, "PiP", "🗂️", 0xFF00B8CCL, 0xFF0284C7L, action = EditingMaterialAction.OpenPipOverlay)
        )

        val calloutsAndStickers = listOf(
            EditingMaterialItem("cal_title", "Bold Title Callout", "Add headline text layer", EditingMaterialCategory.CALLOUTS, "TXT", "T", 0xFF00C4D8L, 0xFF0F172AL, action = EditingMaterialAction.AddTextCallout),
            EditingMaterialItem("cal_lower", "Lower Third Bar", "Creator name plate", EditingMaterialCategory.CALLOUTS, "TXT", "▬", 0xFF2563EBL, 0xFF1E3A8AL, action = EditingMaterialAction.AddTextCallout),
            EditingMaterialItem("stk_subscribe", "Subscribe CTA", "YouTube pill button", EditingMaterialCategory.CALLOUTS, "HOT", "▶", 0xFFDC2626L, 0xFF991B1BL, action = EditingMaterialAction.AddSticker(StickerPreset.SUBSCRIBE_PILL)),
            EditingMaterialItem("stk_lower_bar", "Lower-Third Plate", "Pro animated name bar", EditingMaterialCategory.CALLOUTS, "PRO", "▤", 0xFF0284C7L, 0xFF0F172AL, action = EditingMaterialAction.AddSticker(StickerPreset.LOWER_THIRD_BAR)),
            EditingMaterialItem("stk_spark", "Sparkle Burst", "Highlight pop sticker", EditingMaterialCategory.STICKERS, "NEW", "✨", 0xFFF59E0BL, 0xFFFDE047L, action = EditingMaterialAction.AddSticker(StickerPreset.VFX_SPARKLES)),
            EditingMaterialItem("stk_live", "REC Viewfinder HUD", "Cinema camera frame", EditingMaterialCategory.FRAMES, "HUD", "🔴", 0xFFE11D48L, 0xFF881337L, action = EditingMaterialAction.AddSticker(StickerPreset.CINEMA_REC)),
            EditingMaterialItem("stk_cinema_bars", "2.35:1 Cinema Bars", "Widescreen movie matte", EditingMaterialCategory.FRAMES, "PRO", "▬", 0xFF111318L, 0xFF334155L, action = EditingMaterialAction.AddSticker(StickerPreset.CINEMA_BARS)),
            EditingMaterialItem("stk_trending", "Trending Flame", "Viral hook icon", EditingMaterialCategory.STICKERS, "HOT", "🔥", 0xFFEA580CL, 0xFFFACC15L, action = EditingMaterialAction.AddSticker(StickerPreset.EMOJI_FIRE)),
            EditingMaterialItem("stk_100", "100% Real Badge", "Emphasis stamp", EditingMaterialCategory.DESI_FEST, "POP", "💯", 0xFFDC2626L, 0xFFF59E0BL, action = EditingMaterialAction.AddSticker(StickerPreset.EMOJI_100)),
            EditingMaterialItem("stk_desi_gold", "Festive Royal Crown", "Diwali & wedding pack", EditingMaterialCategory.DESI_FEST, "DESI", "👑", 0xFFD97706L, 0xFF78350FL, action = EditingMaterialAction.AddSticker(StickerPreset.EMOJI_CROWN))
        )

        val audioAndSfx = listOf(
            EditingMaterialItem("sfx_studio", "AI Voice & SFX Studio", "Generate Hindi/EN audio", EditingMaterialCategory.SFX_AUDIO, "AI", "🎙️", 0xFF7C3AEDL, 0xFF00C4D8L, action = EditingMaterialAction.OpenVoiceSfx),
            EditingMaterialItem("sfx_whoosh", "Whoosh & Riser SFX", "Browse sound effects", EditingMaterialCategory.SFX_AUDIO, "SFX", "🔊", 0xFF059669L, 0xFF047857L, action = EditingMaterialAction.OpenStockMedia),
            EditingMaterialItem("sfx_bass", "Bass Drop & Phonk", "High-energy beat stems", EditingMaterialCategory.SFX_AUDIO, "BEAT", "🎵", 0xFFE11D48L, 0xFF7C3AEDL, action = EditingMaterialAction.OpenStockMedia)
        )

        // Add parameterized extra material cards tied to our live FX Vault so every category feels rich and browsable
        val vaultHighlights = listOf(
            "Cyber Neon" to VideoEffectType.EDGE_GLOW,
            "Golden Film" to VideoEffectType.BOKEH_LENS,
            "Soft Dream" to VideoEffectType.SOFT_GLOW,
            "VHS Retro" to VideoEffectType.DAMAGED_VIGNETTE,
            "Zoom Punch" to VideoEffectType.DIAMOND_ZOOM,
            "Action Focus" to VideoEffectType.CAMERA_FOCUS
        ).mapIndexed { i, (label, fx) ->
            EditingMaterialItem(
                id = "mat_pack_$i",
                title = "$label Pack",
                subtitle = "1-tap timeline preset",
                category = when (i % 3) {
                    0 -> EditingMaterialCategory.LIGHT_LEAKS
                    1 -> EditingMaterialCategory.OVERLAYS
                    else -> EditingMaterialCategory.EFFECTS
                },
                badge = "PACK",
                glyph = "✦",
                swatchA = fx.defaultTintHex,
                swatchB = 0xFF111318L,
                action = EditingMaterialAction.AddEffectClip(fx)
            )
        }

        greenScreen + backgrounds + overlaysAndEffects + calloutsAndStickers + audioAndSfx + vaultHighlights
    }

    fun filter(category: EditingMaterialCategory, query: String): List<EditingMaterialItem> {
        val q = query.trim().lowercase(Locale.US)
        return items.filter { item ->
            val catOk = category == EditingMaterialCategory.ALL || item.category == category
            val qOk = q.isEmpty() ||
                item.title.lowercase(Locale.US).contains(q) ||
                item.subtitle.lowercase(Locale.US).contains(q) ||
                item.category.label.lowercase(Locale.US).contains(q) ||
                item.badge.lowercase(Locale.US).contains(q)
            catOk && qOk
        }
    }
}
