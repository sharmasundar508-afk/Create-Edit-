package com.example.model

enum class TemplateCategory(val label: String) {
    ALL("All"),
    REELS("Reels & Shorts"),
    YOUTUBE("YouTube"),
    CINEMATIC("Cinematic"),
    PROMO("Promo"),
    VLOG("Vlog")
}

enum class TemplateFeedFilter(val label: String) {
    TRENDING("Trending"),
    NEW("New"),
    ALL("All")
}

data class TemplateSceneSpec(
    val sceneTag: String,
    val headline: String,
    val subtitle: String,
    val durationMs: Long,
    val startColorInt: Int,
    val midColorInt: Int,
    val endColorInt: Int,
    val transitionOut: TransitionConfig = TransitionConfig(),
    val transformKeyframes: List<TransformKeyframe> = emptyList()
)

data class StarterProjectTemplate(
    val id: String,
    val name: String,
    val category: TemplateCategory,
    val tagline: String,
    val aspectRatio: AspectRatioOption,
    val accentHexA: Long,
    val accentHexB: Long,
    val audioTrackId: String,
    val audioVolume: Float,
    val bgmVolumeKeyframes: List<VolumeKeyframe> = emptyList(),
    val colorGrading: ColorGradingConfig = ColorGradingConfig(),
    val qualityPreset: QualityEnhancePreset = QualityEnhancePreset.AUTO_HD,
    val scenes: List<TemplateSceneSpec>,
    val textOverlays: List<TextOverlayItem>,
    val effectClips: List<VideoEffectClip> = emptyList(),
    val stickerOverlays: List<StickerOverlayItem> = emptyList(),
    val recommendedExportPreset: ExportPreset = ExportPreset.YOUTUBE_4K,
    val isTrending: Boolean = false,
    val isNew: Boolean = false,
    val popularityLabel: String = "Popular",
    val tags: List<String> = emptyList(),
    val isLiveOnline: Boolean = false,
    val trendSourceLabel: String = ""
) {
    val totalDurationMs: Long
        get() = scenes.sumOf { it.durationMs }

    val badgeSummary: String
        get() = "${aspectRatio.label} • ${scenes.size} Scenes • ${(totalDurationMs / 1000L)}s"

    val featureChips: List<String>
        get() = buildList {
            if (textOverlays.isNotEmpty()) add("${textOverlays.size} Titles")
            if (effectClips.isNotEmpty()) add("${effectClips.size} FX")
            if (stickerOverlays.isNotEmpty()) add("${stickerOverlays.size} Stickers")
            if (colorGrading.lutPreset != ColorLutPreset.NONE) add(colorGrading.lutPreset.displayName)
            add("BGM")
        }
}

object StarterTemplateCatalog {

    val allTemplates: List<StarterProjectTemplate> = listOf(
        // 1. Viral Reels / Shorts Hook (9:16)
        StarterProjectTemplate(
            id = "tpl_viral_reels_hook",
            name = "Viral Reels Hook",
            category = TemplateCategory.REELS,
            tagline = "High-retention 9:16 vertical opener with kinetic captions, glitch cuts & 808 groove.",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            accentHexA = 0xFF00E5FF,
            accentHexB = 0xFF7C3AED,
            audioTrackId = "trap_groove",
            isTrending = true,
            popularityLabel = "1.9M Uses",
            tags = listOf("viral", "reels", "shorts", "hook", "808", "glitch", "trending"),
            audioVolume = 0.78f,
            bgmVolumeKeyframes = listOf(
                VolumeKeyframe(timeMs = 0L, volume = 0.45f),
                VolumeKeyframe(timeMs = 700L, volume = 0.85f),
                VolumeKeyframe(timeMs = 8200L, volume = 0.85f),
                VolumeKeyframe(timeMs = 9600L, volume = 0.25f)
            ),
            colorGrading = ColorGradingConfig(
                contrast = 0.14f,
                vibrance = 0.22f,
                clarity = 0.25f,
                lutPreset = ColorLutPreset.ANIME_VIBRANT,
                lutIntensity = 0.55f
            ),
            qualityPreset = QualityEnhancePreset.VIVID_HDR,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "HOOK • 01",
                    headline = "STOP SCROLLING",
                    subtitle = "Drop your vertical hook clip here",
                    durationMs = 3000L,
                    startColorInt = 0xFF090D1A.toInt(),
                    midColorInt = 0xFF4C1D95.toInt(),
                    endColorInt = 0xFF06B6D4.toInt(),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.GLITCH_CUT,
                        durationMs = 450L,
                        easing = TransitionEasing.PUNCH
                    ),
                    transformKeyframes = listOf(
                        TransformKeyframe(timeMs = 0L, scale = 1.0f, opacity = 1f),
                        TransformKeyframe(timeMs = 2800L, scale = 1.12f, opacity = 1f)
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "REVEAL • 02",
                    headline = "THE BIG REVEAL",
                    subtitle = "Swap with your main showcase shot",
                    durationMs = 3600L,
                    startColorInt = 0xFF0F172A.toInt(),
                    midColorInt = 0xFF0E7490.toInt(),
                    endColorInt = 0xFF1E1B4B.toInt(),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.ZOOM_IN,
                        durationMs = 420L,
                        easing = TransitionEasing.EASE_OUT
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "CTA • 03",
                    headline = "FOLLOW FOR MORE",
                    subtitle = "Edited in Create Edit",
                    durationMs = 3000L,
                    startColorInt = 0xFF111827.toInt(),
                    midColorInt = 0xFFBE185D.toInt(),
                    endColorInt = 0xFF1E293B.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "WAIT FOR IT...",
                    font = TextTitleFont.BEBAS_NEUE,
                    fontSizeSp = 54f,
                    textColorHex = 0xFFFFFFFF,
                    outlineColorHex = 0xFF000000,
                    outlineWidthDp = 4f,
                    glowColorHex = 0xFF00E5FF,
                    glowIntensity = 0.85f,
                    positionX = 0f,
                    positionY = 0.56f,
                    startTimeMs = 150L,
                    durationMs = 2600L,
                    entryAnimation = TextAnimationPreset.POP_SCALE,
                    exitAnimation = TextAnimationPreset.ZOOM_OUT
                ),
                TextOverlayItem(
                    text = "NEXT-LEVEL EDIT",
                    font = TextTitleFont.MONTSERRAT,
                    fontSizeSp = 40f,
                    textColorHex = 0xFF00E5FF,
                    backgroundColorHex = 0xCC111827,
                    outlineWidthDp = 0f,
                    positionX = 0f,
                    positionY = -0.52f,
                    startTimeMs = 3100L,
                    durationMs = 3200L,
                    entryAnimation = TextAnimationPreset.SLIDE_UP,
                    exitAnimation = TextAnimationPreset.FADE
                )
            ),
            effectClips = listOf(
                VideoEffectClip(
                    type = VideoEffectType.RGB_SHIFT,
                    startTimeMs = 2600L,
                    durationMs = 900L,
                    intensity = 0.55f,
                    speed = 1.4f
                )
            ),
            stickerOverlays = listOf(
                StickerOverlayItem(
                    preset = StickerPreset.VFX_FIRE,
                    customLabel = "Fire Flame",
                    positionX = 0.56f,
                    positionY = 0.42f,
                    scale = 0.42f,
                    startTimeMs = 400L,
                    durationMs = 2400L
                ),
                StickerOverlayItem(
                    preset = StickerPreset.SUBSCRIBE_PILL,
                    customLabel = "Subscribe Button",
                    positionX = 0f,
                    positionY = -0.64f,
                    scale = 0.48f,
                    startTimeMs = 6800L,
                    durationMs = 2600L
                )
            ),
            recommendedExportPreset = ExportPreset.SOCIAL_1080_60
        ),

        // 2. Cinematic Travel Film (16:9)
        StarterProjectTemplate(
            id = "tpl_cinematic_travel",
            name = "Cinematic Travel Film",
            category = TemplateCategory.CINEMATIC,
            tagline = "Widescreen 4K blockbuster pacing with Teal & Orange grade, 2.35:1 bars & dissolve cuts.",
            aspectRatio = AspectRatioOption.RATIO_16_9,
            accentHexA = 0xFF0D9488,
            accentHexB = 0xFFF97316,
            audioTrackId = "cinema_sub",
            isTrending = true,
            popularityLabel = "840K Uses",
            tags = listOf("travel", "cinematic", "teal", "orange", "4k", "film"),
            audioVolume = 0.72f,
            bgmVolumeKeyframes = listOf(
                VolumeKeyframe(timeMs = 0L, volume = 0.30f),
                VolumeKeyframe(timeMs = 1500L, volume = 0.80f),
                VolumeKeyframe(timeMs = 10500L, volume = 0.80f),
                VolumeKeyframe(timeMs = 12000L, volume = 0.15f)
            ),
            colorGrading = ColorGradingConfig(
                contrast = 0.16f,
                shadows = -0.08f,
                highlights = 0.10f,
                vignette = 0.28f,
                lutPreset = ColorLutPreset.TEAL_ORANGE,
                lutIntensity = 0.82f
            ),
            qualityPreset = QualityEnhancePreset.ULTRA_4K,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "ACT I • DAWN",
                    headline = "HORIZON CALLING",
                    subtitle = "Wide establishing drone or landscape shot",
                    durationMs = 4000L,
                    startColorInt = 0xFF0B132B.toInt(),
                    midColorInt = 0xFF0F766E.toInt(),
                    endColorInt = 0xFF1C2541.toInt(),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.DISSOLVE,
                        durationMs = 850L,
                        easing = TransitionEasing.SMOOTH
                    ),
                    transformKeyframes = listOf(
                        TransformKeyframe(timeMs = 0L, scale = 1.0f, opacity = 1f),
                        TransformKeyframe(timeMs = 4000L, scale = 1.10f, opacity = 1f)
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "ACT II • JOURNEY",
                    headline = "INTO THE WILD",
                    subtitle = "Insert slow-motion travel B-roll here",
                    durationMs = 4000L,
                    startColorInt = 0xFF1E293B.toInt(),
                    midColorInt = 0xFFC2410C.toInt(),
                    endColorInt = 0xFF0F172A.toInt(),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.CROSS_FADE,
                        durationMs = 750L,
                        easing = TransitionEasing.SMOOTH
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "ACT III • FINALE",
                    headline = "THE ADVENTURE LIVES",
                    subtitle = "Sunset hero shot & closing credits",
                    durationMs = 4000L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = 0xFF115E59.toInt(),
                    endColorInt = 0xFF7C2D12.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "A CREATE EDIT FILM",
                    font = TextTitleFont.PLAYFAIR,
                    fontSizeSp = 44f,
                    textColorHex = 0xFFF8FAFC,
                    letterSpacingEm = 0.14f,
                    outlineWidthDp = 0f,
                    positionX = 0f,
                    positionY = 0.08f,
                    startTimeMs = 500L,
                    durationMs = 3000L,
                    entryAnimation = TextAnimationPreset.BLUR_REVEAL,
                    exitAnimation = TextAnimationPreset.FADE
                ),
                TextOverlayItem(
                    text = "CHAPTER 01 — GOLDEN COAST",
                    font = TextTitleFont.SPACE_GROTESK,
                    fontSizeSp = 28f,
                    textColorHex = 0xFFFDE68A,
                    backgroundColorHex = 0x99090D16,
                    outlineWidthDp = 0f,
                    positionX = 0f,
                    positionY = -0.62f,
                    startTimeMs = 4400L,
                    durationMs = 3200L,
                    entryAnimation = TextAnimationPreset.SLIDE_UP,
                    exitAnimation = TextAnimationPreset.FADE
                )
            ),
            effectClips = listOf(
                VideoEffectClip(
                    type = VideoEffectType.WARM_LIGHT_LEAK,
                    startTimeMs = 3600L,
                    durationMs = 2400L,
                    intensity = 0.45f
                )
            ),
            stickerOverlays = listOf(
                StickerOverlayItem(
                    preset = StickerPreset.CINEMA_BARS,
                    customLabel = "2.35:1 Cinema Bars",
                    positionX = 0f,
                    positionY = 0f,
                    scale = 1.0f,
                    startTimeMs = 0L,
                    durationMs = 12000L
                )
            ),
            recommendedExportPreset = ExportPreset.MASTER_4K_60
        ),

        // 3. YouTube Tech Review Intro (16:9)
        StarterProjectTemplate(
            id = "tpl_youtube_tech_review",
            name = "YouTube Tech Intro",
            category = TemplateCategory.YOUTUBE,
            tagline = "Clean 16:9 creator opener with chapter titles, wipe transitions, REC HUD & subscribe callout.",
            aspectRatio = AspectRatioOption.RATIO_16_9,
            accentHexA = 0xFF121212,
            accentHexB = 0xFF00E5FF,
            audioTrackId = "neon_arp",
            popularityLabel = "620K Uses",
            tags = listOf("youtube", "tech", "review", "unboxing", "intro"),
            audioVolume = 0.65f,
            colorGrading = ColorGradingConfig(
                contrast = 0.10f,
                clarity = 0.22f,
                sharpen = 0.20f,
                lutPreset = ColorLutPreset.CRISP_VLOG,
                lutIntensity = 0.60f
            ),
            qualityPreset = QualityEnhancePreset.ULTRA_4K,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "INTRO • 01",
                    headline = "CREATE EDIT REVIEW",
                    subtitle = "Drop your A-roll studio opener clip",
                    durationMs = 3500L,
                    startColorInt = 0xFF0B0F19.toInt(),
                    midColorInt = 0xFF0284C7.toInt(),
                    endColorInt = 0xFF111827.toInt(),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.WIPE_LEFT,
                        durationMs = 450L,
                        easing = TransitionEasing.SMOOTH
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "SPECS • 02",
                    headline = "KEY HIGHLIGHTS",
                    subtitle = "B-roll close-up of product or demo",
                    durationMs = 3500L,
                    startColorInt = 0xFF111827.toInt(),
                    midColorInt = 0xFF1D4ED8.toInt(),
                    endColorInt = 0xFF0F172A.toInt(),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.SLIDE_LEFT,
                        durationMs = 420L,
                        easing = TransitionEasing.EASE_OUT
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "VERDICT • 03",
                    headline = "FINAL SCORE",
                    subtitle = "Add your talking-head verdict & end screen",
                    durationMs = 3000L,
                    startColorInt = 0xFF0F172A.toInt(),
                    midColorInt = 0xFF0D9488.toInt(),
                    endColorInt = 0xFF111827.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "FULL STUDIO REVIEW",
                    font = TextTitleFont.PLUS_JAKARTA,
                    fontSizeSp = 40f,
                    textColorHex = 0xFFFFFFFF,
                    backgroundColorHex = 0xD9121212,
                    outlineColorHex = 0xFF00E5FF,
                    outlineWidthDp = 2f,
                    positionX = 0f,
                    positionY = -0.58f,
                    startTimeMs = 300L,
                    durationMs = 3000L,
                    entryAnimation = TextAnimationPreset.SLIDE_LEFT,
                    exitAnimation = TextAnimationPreset.FADE
                ),
                TextOverlayItem(
                    text = "01 • DESIGN & PERFORMANCE",
                    font = TextTitleFont.JETBRAINS_MONO,
                    fontSizeSp = 30f,
                    textColorHex = 0xFF00E5FF,
                    backgroundColorHex = 0xCC090D16,
                    outlineWidthDp = 0f,
                    positionX = 0f,
                    positionY = 0.62f,
                    startTimeMs = 3700L,
                    durationMs = 3000L,
                    entryAnimation = TextAnimationPreset.TYPEWRITER,
                    exitAnimation = TextAnimationPreset.FADE
                )
            ),
            stickerOverlays = listOf(
                StickerOverlayItem(
                    preset = StickerPreset.CINEMA_REC,
                    customLabel = "REC Viewfinder",
                    positionX = -0.68f,
                    positionY = 0.72f,
                    scale = 0.36f,
                    startTimeMs = 0L,
                    durationMs = 3500L
                ),
                StickerOverlayItem(
                    preset = StickerPreset.SUBSCRIBE_PILL,
                    customLabel = "Subscribe Button",
                    positionX = 0.56f,
                    positionY = -0.64f,
                    scale = 0.44f,
                    startTimeMs = 7000L,
                    durationMs = 2800L
                )
            ),
            recommendedExportPreset = ExportPreset.YOUTUBE_4K
        ),

        // 4. Product Promo Spotlight (1:1)
        StarterProjectTemplate(
            id = "tpl_product_promo",
            name = "Product Promo Ad",
            category = TemplateCategory.PROMO,
            tagline = "Square 1:1 launch commercial with zoom punches, sparkle FX & bold call-to-action pill.",
            aspectRatio = AspectRatioOption.RATIO_1_1,
            accentHexA = 0xFFEA580C,
            accentHexB = 0xFFFACC15,
            audioTrackId = "cyber_drift",
            popularityLabel = "510K Uses",
            tags = listOf("product", "promo", "ad", "ecommerce", "square"),
            audioVolume = 0.74f,
            colorGrading = ColorGradingConfig(
                contrast = 0.12f,
                saturation = 0.16f,
                brilliance = 0.12f,
                lutPreset = ColorLutPreset.GOLDEN_HOUR,
                lutIntensity = 0.48f
            ),
            qualityPreset = QualityEnhancePreset.VIVID_HDR,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "LAUNCH • 01",
                    headline = "NEW DROP",
                    subtitle = "Hero product photo or 360° spin",
                    durationMs = 2800L,
                    startColorInt = 0xFF18181B.toInt(),
                    midColorInt = 0xFFEA580C.toInt(),
                    endColorInt = 0xFF27272A.toInt(),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.ZOOM_IN,
                        durationMs = 400L,
                        easing = TransitionEasing.PUNCH
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "FEATURE • 02",
                    headline = "CRAFTED TO SHINE",
                    subtitle = "Close-up detail shot",
                    durationMs = 3000L,
                    startColorInt = 0xFF0F172A.toInt(),
                    midColorInt = 0xFFD97706.toInt(),
                    endColorInt = 0xFF1E293B.toInt(),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.FADE_WHITE,
                        durationMs = 380L
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "OFFER • 03",
                    headline = "SHOP NOW",
                    subtitle = "Add your brand logo & offer link",
                    durationMs = 2800L,
                    startColorInt = 0xFF121212.toInt(),
                    midColorInt = 0xFF0891B2.toInt(),
                    endColorInt = 0xFF18181B.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "LIMITED EDITION",
                    font = TextTitleFont.OSWALD,
                    fontSizeSp = 48f,
                    textColorHex = 0xFFFACC15,
                    outlineColorHex = 0xFF121212,
                    outlineWidthDp = 4f,
                    positionX = 0f,
                    positionY = 0.58f,
                    startTimeMs = 200L,
                    durationMs = 2500L,
                    entryAnimation = TextAnimationPreset.POP_SCALE,
                    exitAnimation = TextAnimationPreset.FADE
                ),
                TextOverlayItem(
                    text = "ORDER TODAY",
                    font = TextTitleFont.POPPINS,
                    fontSizeSp = 34f,
                    textColorHex = 0xFF121212,
                    backgroundColorHex = 0xFF00E5FF,
                    outlineWidthDp = 0f,
                    positionX = 0f,
                    positionY = -0.58f,
                    startTimeMs = 5900L,
                    durationMs = 2600L,
                    entryAnimation = TextAnimationPreset.SLIDE_UP,
                    exitAnimation = TextAnimationPreset.FADE
                )
            ),
            effectClips = listOf(
                VideoEffectClip(
                    type = VideoEffectType.SPARKLE_STARBURST,
                    startTimeMs = 2800L,
                    durationMs = 3000L,
                    intensity = 0.48f
                )
            ),
            stickerOverlays = listOf(
                StickerOverlayItem(
                    preset = StickerPreset.VFX_SPARKLES,
                    customLabel = "Magic Sparkles",
                    positionX = 0.52f,
                    positionY = 0.52f,
                    scale = 0.40f,
                    startTimeMs = 3000L,
                    durationMs = 2600L
                )
            ),
            recommendedExportPreset = ExportPreset.YOUTUBE_4K
        ),

        // 5. Aesthetic Daily Vlog (9:16)
        StarterProjectTemplate(
            id = "tpl_aesthetic_vlog",
            name = "Aesthetic Daily Vlog",
            category = TemplateCategory.VLOG,
            tagline = "Warm golden-hour diary edit with handwritten script titles, bokeh & Lo-Fi vinyl beats.",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            accentHexA = 0xFFD97706,
            accentHexB = 0xFFFDE68A,
            audioTrackId = "lofi_vinyl",
            isNew = true,
            popularityLabel = "1.2M Uses",
            tags = listOf("vlog", "aesthetic", "lofi", "daily", "golden hour"),
            audioVolume = 0.68f,
            colorGrading = ColorGradingConfig(
                temperature = 0.16f,
                fade = 0.12f,
                shadows = 0.10f,
                lutPreset = ColorLutPreset.WARM_VINTAGE,
                lutIntensity = 0.65f
            ),
            qualityPreset = QualityEnhancePreset.PORTRAIT,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "MORNING • 01",
                    headline = "SLOW MORNINGS",
                    subtitle = "Coffee pour or window sunlight clip",
                    durationMs = 3500L,
                    startColorInt = 0xFF451A03.toInt(),
                    midColorInt = 0xFFB45309.toInt(),
                    endColorInt = 0xFF78350F.toInt(),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.DISSOLVE,
                        durationMs = 700L
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "CITY WALK • 02",
                    headline = "GOLDEN HOUR",
                    subtitle = "Street stroll & candid moments",
                    durationMs = 3500L,
                    startColorInt = 0xFF7C2D12.toInt(),
                    midColorInt = 0xFFD97706.toInt(),
                    endColorInt = 0xFF1F2937.toInt(),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.CROSS_FADE,
                        durationMs = 650L
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "EVENING • 03",
                    headline = "UNTIL TOMORROW",
                    subtitle = "Cozy night lights & sign-off",
                    durationMs = 3200L,
                    startColorInt = 0xFF1E1B4B.toInt(),
                    midColorInt = 0xFF92400E.toInt(),
                    endColorInt = 0xFF0F172A.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "Day in My Life",
                    font = TextTitleFont.PACIFICO,
                    fontSizeSp = 48f,
                    textColorHex = 0xFFFFFBEB,
                    outlineColorHex = 0xFF78350F,
                    outlineWidthDp = 2.5f,
                    positionX = 0f,
                    positionY = 0.48f,
                    startTimeMs = 350L,
                    durationMs = 2900L,
                    entryAnimation = TextAnimationPreset.FADE,
                    exitAnimation = TextAnimationPreset.FADE
                ),
                TextOverlayItem(
                    text = "06:30 PM • SUNSET WALK",
                    font = TextTitleFont.POPPINS,
                    fontSizeSp = 28f,
                    textColorHex = 0xFFFEF3C7,
                    backgroundColorHex = 0x88451A03,
                    outlineWidthDp = 0f,
                    positionX = 0f,
                    positionY = -0.58f,
                    startTimeMs = 3900L,
                    durationMs = 2800L,
                    entryAnimation = TextAnimationPreset.SLIDE_UP,
                    exitAnimation = TextAnimationPreset.FADE
                )
            ),
            effectClips = listOf(
                VideoEffectClip(
                    type = VideoEffectType.BOKEH_PARTICLES,
                    startTimeMs = 0L,
                    durationMs = 6800L,
                    intensity = 0.40f
                )
            ),
            stickerOverlays = listOf(
                StickerOverlayItem(
                    preset = StickerPreset.VFX_HEARTS,
                    customLabel = "Heart Particles",
                    positionX = 0.54f,
                    positionY = -0.46f,
                    scale = 0.36f,
                    startTimeMs = 7200L,
                    durationMs = 2600L
                )
            ),
            recommendedExportPreset = ExportPreset.SOCIAL_1080_60
        ),

        // 6. Gaming & Cyber Montage (16:9)
        StarterProjectTemplate(
            id = "tpl_gaming_montage",
            name = "Gaming Cyber Montage",
            category = TemplateCategory.YOUTUBE,
            tagline = "Fast 60fps montage with RGB glitch cuts, neon edge glow, lightning VFX & synth beat.",
            aspectRatio = AspectRatioOption.RATIO_16_9,
            accentHexA = 0xFF7C3AED,
            accentHexB = 0xFF00E5FF,
            audioTrackId = "cyber_drift",
            isTrending = true,
            popularityLabel = "1.5M Uses",
            tags = listOf("gaming", "montage", "bgmi", "freefire", "valorant", "clutch"),
            audioVolume = 0.80f,
            colorGrading = ColorGradingConfig(
                contrast = 0.18f,
                saturation = 0.22f,
                clarity = 0.30f,
                lutPreset = ColorLutPreset.MOODY_DARK,
                lutIntensity = 0.55f
            ),
            qualityPreset = QualityEnhancePreset.ULTRA_4K,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "ROUND 01",
                    headline = "ENTER THE ARENA",
                    subtitle = "Drop your best gameplay intro clip",
                    durationMs = 2800L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = 0xFF5B21B6.toInt(),
                    endColorInt = 0xFF0891B2.toInt(),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.GLITCH_CUT,
                        durationMs = 360L,
                        easing = TransitionEasing.PUNCH
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "CLUTCH • 02",
                    headline = "UNSTOPPABLE STREAK",
                    subtitle = "High-action highlight moment",
                    durationMs = 3200L,
                    startColorInt = 0xFF1E1B4B.toInt(),
                    midColorInt = 0xFF0E7490.toInt(),
                    endColorInt = 0xFF7E22CE.toInt(),
                    transitionOut = TransitionConfig(
                        preset = TransitionPreset.ZOOM_IN,
                        durationMs = 350L,
                        easing = TransitionEasing.PUNCH
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "GG • 03",
                    headline = "VICTORY ROYALE",
                    subtitle = "Outro clip & creator tag",
                    durationMs = 2800L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = 0xFF0F766E.toInt(),
                    endColorInt = 0xFF3B0764.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "CLUTCH MODE",
                    font = TextTitleFont.BEBAS_NEUE,
                    fontSizeSp = 58f,
                    textColorHex = 0xFF00E5FF,
                    outlineColorHex = 0xFF121212,
                    outlineWidthDp = 4f,
                    glowColorHex = 0xFFA855F7,
                    glowIntensity = 0.90f,
                    positionX = 0f,
                    positionY = 0.56f,
                    startTimeMs = 2800L,
                    durationMs = 2800L,
                    entryAnimation = TextAnimationPreset.GLITCH,
                    exitAnimation = TextAnimationPreset.ZOOM_OUT
                )
            ),
            effectClips = listOf(
                VideoEffectClip(
                    type = VideoEffectType.NEON_EDGE_GLOW,
                    startTimeMs = 2600L,
                    durationMs = 3200L,
                    intensity = 0.55f
                ),
                VideoEffectClip(
                    type = VideoEffectType.CRT_SCANLINES,
                    startTimeMs = 0L,
                    durationMs = 2600L,
                    intensity = 0.35f
                )
            ),
            stickerOverlays = listOf(
                StickerOverlayItem(
                    preset = StickerPreset.VFX_LIGHTNING,
                    customLabel = "Lightning Bolt",
                    positionX = -0.58f,
                    positionY = 0.44f,
                    scale = 0.42f,
                    startTimeMs = 2900L,
                    durationMs = 2400L
                )
            ),
            recommendedExportPreset = ExportPreset.MASTER_4K_60
        ),

        // 7. Phonk Beat Velocity Reel (9:16)
        StarterProjectTemplate(
            id = "tpl_phonk_beat_velocity",
            name = "Phonk Beat Velocity",
            category = TemplateCategory.REELS,
            tagline = "Viral drift & gym phonk 9:16 edit with 4D Time Echo, beat shake & zoom punches.",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            accentHexA = 0xFFEF4444,
            accentHexB = 0xFF7C3AED,
            audioTrackId = "gym_phonk_beast",
            audioVolume = 0.85f,
            isTrending = true,
            isNew = true,
            popularityLabel = "2.4M Uses",
            tags = listOf("phonk", "gym", "velocity", "beat", "4d", "car", "reels", "viral"),
            colorGrading = ColorGradingConfig(
                contrast = 0.22f,
                clarity = 0.30f,
                vignette = 0.25f,
                lutPreset = ColorLutPreset.MOODY_DARK,
                lutIntensity = 0.65f
            ),
            qualityPreset = QualityEnhancePreset.VIVID_HDR,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "BUILD • 01",
                    headline = "LOCKED IN",
                    subtitle = "Slow-mo intro before the bass drop",
                    durationMs = 2600L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = 0xFF7F1D1D.toInt(),
                    endColorInt = 0xFF3B0764.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.WHIP_BLUR, durationMs = 340L, easing = TransitionEasing.PUNCH)
                ),
                TemplateSceneSpec(
                    sceneTag = "DROP • 02",
                    headline = "BEAST MODE",
                    subtitle = "High-energy action / drift highlight",
                    durationMs = 3200L,
                    startColorInt = 0xFF18181B.toInt(),
                    midColorInt = 0xFFDC2626.toInt(),
                    endColorInt = 0xFF1E1B4B.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.GLITCH_CUT, durationMs = 320L, easing = TransitionEasing.PUNCH)
                ),
                TemplateSceneSpec(
                    sceneTag = "FLEX • 03",
                    headline = "NO LIMITS",
                    subtitle = "Final hero pose or car shot",
                    durationMs = 2600L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = 0xFF6D28D9.toInt(),
                    endColorInt = 0xFF0F172A.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "NO EXCUSES",
                    font = TextTitleFont.BEBAS_NEUE,
                    fontSizeSp = 56f,
                    textColorHex = 0xFFFFFFFF,
                    outlineColorHex = 0xFFEF4444,
                    outlineWidthDp = 4f,
                    positionX = 0f,
                    positionY = 0.56f,
                    startTimeMs = 2600L,
                    durationMs = 3000L,
                    entryAnimation = TextAnimationPreset.POP_SCALE,
                    exitAnimation = TextAnimationPreset.ZOOM_OUT
                )
            ),
            effectClips = listOf(
                VideoEffectClip(type = VideoEffectType.TIME_ECHO_4D, startTimeMs = 2600L, durationMs = 3000L, intensity = 0.78f),
                VideoEffectClip(type = VideoEffectType.RGB_SHIFT, startTimeMs = 5600L, durationMs = 2000L, intensity = 0.55f)
            ),
            recommendedExportPreset = ExportPreset.SOCIAL_1080_60
        ),

        // 8. Anime AMV Glitch Edit (9:16)
        StarterProjectTemplate(
            id = "tpl_anime_amv_glitch",
            name = "Anime AMV Glitch",
            category = TemplateCategory.REELS,
            tagline = "Fast-cut AMV with Anime Speed Lines, vibrant LUT, lightning SFX & 4D Holo Matrix.",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            accentHexA = 0xFFEC4899,
            accentHexB = 0xFF00E5FF,
            audioTrackId = "anime_fight_synth",
            audioVolume = 0.82f,
            isTrending = true,
            isNew = true,
            popularityLabel = "1.8M Uses",
            tags = listOf("anime", "amv", "glitch", "manga", "speedlines", "edit"),
            colorGrading = ColorGradingConfig(
                contrast = 0.16f,
                saturation = 0.24f,
                lutPreset = ColorLutPreset.ANIME_VIBRANT,
                lutIntensity = 0.78f
            ),
            qualityPreset = QualityEnhancePreset.VIVID_HDR,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "SLASH • 01",
                    headline = "AWAKEN",
                    subtitle = "Drop your anime or action intro clip",
                    durationMs = 2400L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = 0xFFBE185D.toInt(),
                    endColorInt = 0xFF0E7490.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.SWIRL_SPIN, durationMs = 360L, easing = TransitionEasing.PUNCH)
                ),
                TemplateSceneSpec(
                    sceneTag = "IMPACT • 02",
                    headline = "FULL POWER",
                    subtitle = "Main fight / reveal clip",
                    durationMs = 3000L,
                    startColorInt = 0xFF1E1B4B.toInt(),
                    midColorInt = 0xFF0284C7.toInt(),
                    endColorInt = 0xFF831843.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "ULTRA INSTINCT",
                    font = TextTitleFont.OSWALD,
                    fontSizeSp = 48f,
                    textColorHex = 0xFF00E5FF,
                    outlineColorHex = 0xFF090D16,
                    outlineWidthDp = 4f,
                    glowColorHex = 0xFFEC4899,
                    glowIntensity = 0.9f,
                    positionX = 0f,
                    positionY = 0.54f,
                    startTimeMs = 2400L,
                    durationMs = 2600L,
                    entryAnimation = TextAnimationPreset.GLITCH
                )
            ),
            effectClips = listOf(
                VideoEffectClip(type = VideoEffectType.NEON_SPEED_LINES, startTimeMs = 2200L, durationMs = 2800L, intensity = 0.80f)
            ),
            stickerOverlays = listOf(
                StickerOverlayItem(preset = StickerPreset.VFX_LIGHTNING, customLabel = "Lightning Bolt", positionX = 0.55f, positionY = 0.45f, scale = 0.44f, startTimeMs = 2400L, durationMs = 2400L)
            ),
            recommendedExportPreset = ExportPreset.SOCIAL_1080_60
        ),

        // 9. Desi Wedding Highlights (16:9)
        StarterProjectTemplate(
            id = "tpl_desi_wedding_highlights",
            name = "Desi Wedding Highlights",
            category = TemplateCategory.CINEMATIC,
            tagline = "Festive Bhangra Dhol & Golden Hour cinema edit with light leaks & smooth dissolves.",
            aspectRatio = AspectRatioOption.RATIO_16_9,
            accentHexA = 0xFFD97706,
            accentHexB = 0xFFBE123C,
            audioTrackId = "bhangra_dhol_energy",
            audioVolume = 0.76f,
            isTrending = true,
            popularityLabel = "1.3M Uses",
            tags = listOf("desi", "indian", "wedding", "shaadi", "bhangra", "dhol", "cinematic"),
            colorGrading = ColorGradingConfig(
                temperature = 0.14f,
                contrast = 0.12f,
                lutPreset = ColorLutPreset.GOLDEN_HOUR,
                lutIntensity = 0.72f
            ),
            qualityPreset = QualityEnhancePreset.ULTRA_4K,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "BARAAT • 01",
                    headline = "ROYAL CELEBRATION",
                    subtitle = "Grand entry & dhol celebration",
                    durationMs = 3600L,
                    startColorInt = 0xFF450A0A.toInt(),
                    midColorInt = 0xFFB45309.toInt(),
                    endColorInt = 0xFF881337.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.LIGHT_LEAK_CUT, durationMs = 550L)
                ),
                TemplateSceneSpec(
                    sceneTag = "PHERE • 02",
                    headline = "FOREVER TOGETHER",
                    subtitle = "Couple slow-motion portrait shot",
                    durationMs = 4000L,
                    startColorInt = 0xFF451A03.toInt(),
                    midColorInt = 0xFFD97706.toInt(),
                    endColorInt = 0xFF7F1D1D.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "A Royal Celebration",
                    font = TextTitleFont.PLAYFAIR,
                    fontSizeSp = 46f,
                    textColorHex = 0xFFFEF3C7,
                    positionX = 0f,
                    positionY = 0.12f,
                    startTimeMs = 400L,
                    durationMs = 3000L,
                    entryAnimation = TextAnimationPreset.BLUR_REVEAL
                )
            ),
            effectClips = listOf(
                VideoEffectClip(type = VideoEffectType.WARM_LIGHT_LEAK, startTimeMs = 0L, durationMs = 6000L, intensity = 0.55f)
            ),
            recommendedExportPreset = ExportPreset.YOUTUBE_4K
        ),

        // 10. Desi Comedy Meme Roast (9:16)
        StarterProjectTemplate(
            id = "tpl_daily_soap_roast",
            name = "Meme & Roast Shake",
            category = TemplateCategory.REELS,
            tagline = "Viral Indian meme & roast reel with 4D Seismic Bass shake, Montagem Funk & bold captions.",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            accentHexA = 0xFFFACC15,
            accentHexB = 0xFFEC4899,
            audioTrackId = "brazil_funk_bounce",
            audioVolume = 0.80f,
            isTrending = true,
            isNew = true,
            popularityLabel = "950K Uses",
            tags = listOf("meme", "roast", "comedy", "indian", "desi", "funny", "reels"),
            qualityPreset = QualityEnhancePreset.AUTO_HD,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "SETUP • 01",
                    headline = "WAIT A SECOND...",
                    subtitle = "Reaction or funny setup clip",
                    durationMs = 2600L,
                    startColorInt = 0xFF18181B.toInt(),
                    midColorInt = 0xFFA16207.toInt(),
                    endColorInt = 0xFF1E293B.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.GLASS_SHATTER, durationMs = 380L, easing = TransitionEasing.PUNCH)
                ),
                TemplateSceneSpec(
                    sceneTag = "TWIST • 02",
                    headline = "EMOTIONAL DAMAGE",
                    subtitle = "Punchline reaction clip",
                    durationMs = 3000L,
                    startColorInt = 0xFF3B0764.toInt(),
                    midColorInt = 0xFFBE185D.toInt(),
                    endColorInt = 0xFF0F172A.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "BRO REALLY SAID THAT 💀",
                    font = TextTitleFont.BEBAS_NEUE,
                    fontSizeSp = 44f,
                    textColorHex = 0xFFFACC15,
                    outlineColorHex = 0xFF000000,
                    outlineWidthDp = 4f,
                    positionX = 0f,
                    positionY = 0.60f,
                    startTimeMs = 2600L,
                    durationMs = 2800L,
                    entryAnimation = TextAnimationPreset.POP_SCALE
                )
            ),
            effectClips = listOf(
                VideoEffectClip(type = VideoEffectType.SEISMIC_4D, startTimeMs = 2600L, durationMs = 2600L, intensity = 0.78f)
            ),
            stickerOverlays = listOf(
                StickerOverlayItem(preset = StickerPreset.EMOJI_LAUGH, customLabel = "Laugh", positionX = 0.56f, positionY = -0.45f, scale = 0.40f, startTimeMs = 2700L, durationMs = 2400L)
            ),
            recommendedExportPreset = ExportPreset.SOCIAL_1080_60
        ),

        // 11. Luxury 3D Product Promo (1:1)
        StarterProjectTemplate(
            id = "tpl_luxury_product_spin",
            name = "Luxury Runway 3D Ad",
            category = TemplateCategory.PROMO,
            tagline = "Studio-lit 1:1 commercial with Anamorphic Streak glow, Gold Duotone & 3D Cube cuts.",
            aspectRatio = AspectRatioOption.RATIO_1_1,
            accentHexA = 0xFFFACC15,
            accentHexB = 0xFF0F172A,
            audioTrackId = "luxury_fashion_trap",
            audioVolume = 0.76f,
            isNew = true,
            popularityLabel = "New Drop",
            tags = listOf("luxury", "fashion", "3d", "product", "gold", "promo"),
            colorGrading = ColorGradingConfig(
                contrast = 0.16f,
                highlights = 0.14f,
                lutPreset = ColorLutPreset.GOLDEN_HOUR,
                lutIntensity = 0.60f
            ),
            qualityPreset = QualityEnhancePreset.ULTRA_4K,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "DROP • 01",
                    headline = "SIGNATURE SERIES",
                    subtitle = "Studio product close-up",
                    durationMs = 3000L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = 0xFF78350F.toInt(),
                    endColorInt = 0xFF18181B.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.CUBE_3D, durationMs = 500L)
                ),
                TemplateSceneSpec(
                    sceneTag = "STYLE • 02",
                    headline = "PURE CRAFTSMANSHIP",
                    subtitle = "Macro texture or runway walk",
                    durationMs = 3200L,
                    startColorInt = 0xFF18181B.toInt(),
                    midColorInt = 0xFFA16207.toInt(),
                    endColorInt = 0xFF090D16.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "NEW COLLECTION",
                    font = TextTitleFont.PLAYFAIR,
                    fontSizeSp = 40f,
                    textColorHex = 0xFFFDE047,
                    positionX = 0f,
                    positionY = 0.54f,
                    startTimeMs = 300L,
                    durationMs = 2600L,
                    entryAnimation = TextAnimationPreset.BLUR_REVEAL
                )
            ),
            effectClips = listOf(
                VideoEffectClip(type = VideoEffectType.ANAMORPHIC_STREAK, startTimeMs = 0L, durationMs = 5800L, intensity = 0.68f)
            ),
            recommendedExportPreset = ExportPreset.YOUTUBE_4K
        ),

        // 12. Lyric Karaoke Aesthetic (9:16)
        StarterProjectTemplate(
            id = "tpl_lyric_karaoke_aesthetic",
            name = "Lyric Karaoke Aesthetic",
            category = TemplateCategory.VLOG,
            tagline = "Dreamy rainy Lo-Fi status edit with Cinema Halation, typewriter lyrics & cozy mood.",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            accentHexA = 0xFF38BDF8,
            accentHexB = 0xFF6366F1,
            audioTrackId = "lofi_rainy_study",
            audioVolume = 0.72f,
            isTrending = true,
            isNew = true,
            popularityLabel = "3.1M Uses",
            tags = listOf("lyrics", "status", "lofi", "aesthetic", "rain", "karaoke", "whatsapp"),
            colorGrading = ColorGradingConfig(
                contrast = 0.08f,
                fade = 0.14f,
                lutPreset = ColorLutPreset.MOODY_DARK,
                lutIntensity = 0.50f
            ),
            qualityPreset = QualityEnhancePreset.PORTRAIT,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "VERSE • 01",
                    headline = "MIDNIGHT RAIN",
                    subtitle = "Aesthetic window or street lights clip",
                    durationMs = 4000L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = 0xFF1E3A8A.toInt(),
                    endColorInt = 0xFF312E81.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.DISSOLVE, durationMs = 700L)
                ),
                TemplateSceneSpec(
                    sceneTag = "CHORUS • 02",
                    headline = "LOST IN THE ECHO",
                    subtitle = "Slow-mo night walk clip",
                    durationMs = 4000L,
                    startColorInt = 0xFF0F172A.toInt(),
                    midColorInt = 0xFF0369A1.toInt(),
                    endColorInt = 0xFF1E1B4B.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "listening to the rain...",
                    font = TextTitleFont.PACIFICO,
                    fontSizeSp = 38f,
                    textColorHex = 0xFFE0F2FE,
                    positionX = 0f,
                    positionY = 0.05f,
                    startTimeMs = 500L,
                    durationMs = 3400L,
                    entryAnimation = TextAnimationPreset.TYPEWRITER
                ),
                TextOverlayItem(
                    text = "some memories stay forever",
                    font = TextTitleFont.POPPINS,
                    fontSizeSp = 28f,
                    textColorHex = 0xFF7DD3FC,
                    positionX = 0f,
                    positionY = -0.15f,
                    startTimeMs = 4300L,
                    durationMs = 3300L,
                    entryAnimation = TextAnimationPreset.FADE
                )
            ),
            effectClips = listOf(
                VideoEffectClip(type = VideoEffectType.HALATION_CINEMA, startTimeMs = 0L, durationMs = 7500L, intensity = 0.55f)
            ),
            recommendedExportPreset = ExportPreset.SOCIAL_1080_60
        ),

        // 13. Viral Reels Hook + CTA (9:16)
        StarterProjectTemplate(
            id = "tpl_reels_subscribe_hook",
            name = "Viral Reels Hook + CTA",
            category = TemplateCategory.REELS,
            tagline = "Fast 3-second attention hook, punch zoom, kinetic pop titles & Subscribe CTA outro.",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            accentHexA = 0xFF00E5FF,
            accentHexB = 0xFFEC4899,
            audioTrackId = "brazil_funk_bounce",
            audioVolume = 0.78f,
            isTrending = true,
            isNew = true,
            popularityLabel = "4.8M Uses",
            tags = listOf("reels", "shorts", "hook", "subscribe", "cta", "viral"),
            colorGrading = ColorGradingConfig(
                contrast = 0.16f,
                saturation = 0.18f,
                sharpen = 0.25f,
                lutPreset = ColorLutPreset.TEAL_ORANGE,
                lutIntensity = 0.55f
            ),
            qualityPreset = QualityEnhancePreset.AUTO_HD,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "HOOK • 01",
                    headline = "WAIT FOR THE END!",
                    subtitle = "Drop your strongest 3s visual hook",
                    durationMs = 3000L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = 0xFF0284C7.toInt(),
                    endColorInt = 0xFFEC4899.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.ZOOM_IN, durationMs = 450L)
                ),
                TemplateSceneSpec(
                    sceneTag = "VALUE • 02",
                    headline = "THE PRO SECRET",
                    subtitle = "Main tutorial or reveal clip",
                    durationMs = 4000L,
                    startColorInt = 0xFF111827.toInt(),
                    midColorInt = 0xFF1D4ED8.toInt(),
                    endColorInt = 0xFF4F46E5.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.GLITCH_CUT, durationMs = 350L)
                ),
                TemplateSceneSpec(
                    sceneTag = "CTA • 03",
                    headline = "FOLLOW & SAVE",
                    subtitle = "End screen call-to-action",
                    durationMs = 2500L,
                    startColorInt = 0xFF0F172A.toInt(),
                    midColorInt = 0xFF7C3AED.toInt(),
                    endColorInt = 0xFF06B6D4.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "STOP SCROLLING!",
                    font = TextTitleFont.BEBAS_NEUE,
                    fontSizeSp = 40f,
                    textColorHex = 0xFFFACC15,
                    outlineWidthDp = 4.5f,
                    outlineColorHex = 0xFF000000,
                    positionX = 0f,
                    positionY = -0.18f,
                    startTimeMs = 200L,
                    durationMs = 2500L,
                    entryAnimation = TextAnimationPreset.POP_SCALE
                ),
                TextOverlayItem(
                    text = "FOLLOW FOR PART 2",
                    font = TextTitleFont.POPPINS,
                    fontSizeSp = 30f,
                    textColorHex = 0xFF00E5FF,
                    outlineWidthDp = 4.0f,
                    positionX = 0f,
                    positionY = 0.22f,
                    startTimeMs = 6800L,
                    durationMs = 2400L,
                    entryAnimation = TextAnimationPreset.SLIDE_UP
                )
            ),
            effectClips = listOf(
                VideoEffectClip(type = VideoEffectType.ANAMORPHIC_STREAK, startTimeMs = 0L, durationMs = 3000L, intensity = 0.6f)
            ),
            recommendedExportPreset = ExportPreset.SOCIAL_1080_60
        ),

        // 14. Studio Podcast Clip (9:16)
        StarterProjectTemplate(
            id = "tpl_podcast_split_studio",
            name = "Studio Podcast Clip",
            category = TemplateCategory.VLOG,
            tagline = "Talking-head clarity enhance, warm portrait grade, BGM auto-duck & bold quote captions.",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            accentHexA = 0xFFF59E0B,
            accentHexB = 0xFF10B981,
            audioTrackId = "lofi_rainy_study",
            audioVolume = 0.45f,
            bgmVolumeKeyframes = listOf(
                VolumeKeyframe(timeMs = 0L, volume = 0.55f),
                VolumeKeyframe(timeMs = 900L, volume = 0.22f),
                VolumeKeyframe(timeMs = 7000L, volume = 0.22f),
                VolumeKeyframe(timeMs = 8000L, volume = 0.50f)
            ),
            isTrending = true,
            isNew = true,
            popularityLabel = "2.6M Uses",
            tags = listOf("podcast", "voiceover", "talking head", "interview", "captions", "studio"),
            colorGrading = ColorGradingConfig(
                brightness = 0.04f,
                contrast = 0.12f,
                saturation = 0.06f,
                temperature = 0.15f,
                lutPreset = ColorLutPreset.GOLDEN_HOUR,
                lutIntensity = 0.38f
            ),
            qualityPreset = QualityEnhancePreset.PORTRAIT,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "QUOTE • 01",
                    headline = "HOT TAKE INTRO",
                    subtitle = "Drop your studio voiceover / podcast clip",
                    durationMs = 4200L,
                    startColorInt = 0xFF1C1917.toInt(),
                    midColorInt = 0xFF78350F.toInt(),
                    endColorInt = 0xFF0F172A.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.CROSS_FADE, durationMs = 450L)
                ),
                TemplateSceneSpec(
                    sceneTag = "INSIGHT • 02",
                    headline = "KEY TAKEAWAY",
                    subtitle = "Punch-in reaction or B-roll cutaway",
                    durationMs = 3800L,
                    startColorInt = 0xFF0F172A.toInt(),
                    midColorInt = 0xFF065F46.toInt(),
                    endColorInt = 0xFF18181B.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "HERE IS WHY MOST CREATORS MISS THIS:",
                    font = TextTitleFont.POPPINS,
                    fontSizeSp = 28f,
                    textColorHex = 0xFFFFFFFF,
                    bubblePreset = TextBubblePreset.CINEMA_BAR,
                    positionX = 0f,
                    positionY = 0.25f,
                    startTimeMs = 400L,
                    durationMs = 3600L,
                    entryAnimation = TextAnimationPreset.POP_SCALE
                ),
                TextOverlayItem(
                    text = "AUDIO QUALITY = RETENTION",
                    font = TextTitleFont.MONTSERRAT,
                    fontSizeSp = 28f,
                    textColorHex = 0xFFFDE047,
                    outlineWidthDp = 4.0f,
                    positionX = 0f,
                    positionY = 0.24f,
                    startTimeMs = 4300L,
                    durationMs = 3400L,
                    entryAnimation = TextAnimationPreset.SLIDE_UP
                )
            ),
            effectClips = listOf(
                VideoEffectClip(type = VideoEffectType.VIGNETTE_FX, startTimeMs = 0L, durationMs = 8000L, intensity = 0.40f)
            ),
            recommendedExportPreset = ExportPreset.SOCIAL_1080_60
        ),
        // 15. Desi Dhol Beat-Drop Reel (9:16)
        StarterProjectTemplate(
            id = "tpl_desi_dhol_beatdrop",
            name = "Desi Dhol Beat-Drop",
            category = TemplateCategory.REELS,
            tagline = "High-energy bhangra dhol drop, Kodak 2383 film punch, shake FX & Desi Gold titles.",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            accentHexA = 0xFFF59E0B,
            accentHexB = 0xFFEF4444,
            audioTrackId = "bhangra_dhol_energy",
            audioVolume = 0.85f,
            bgmVolumeKeyframes = listOf(
                VolumeKeyframe(timeMs = 0L, volume = 0.50f),
                VolumeKeyframe(timeMs = 1800L, volume = 0.92f),
                VolumeKeyframe(timeMs = 8500L, volume = 0.92f),
                VolumeKeyframe(timeMs = 9500L, volume = 0.25f)
            ),
            isTrending = true,
            isNew = true,
            popularityLabel = "3.2M Uses",
            tags = listOf("desi", "dhol", "bhangra", "reels", "beat drop", "india", "festival"),
            colorGrading = ColorGradingConfig(
                exposure = 0.08f,
                contrast = 0.16f,
                vibrance = 0.26f,
                lutPreset = ColorLutPreset.KODAK_2383,
                lutIntensity = 0.65f
            ),
            qualityPreset = QualityEnhancePreset.VIVID_HDR,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "BUILDUP • 01",
                    headline = "WAIT FOR THE DROP",
                    subtitle = "Slow-mo intro clip before the dhol hit",
                    durationMs = 2400L,
                    startColorInt = 0xFF451A03.toInt(),
                    midColorInt = 0xFFB45309.toInt(),
                    endColorInt = 0xFF7C2D12.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.ZOOM_IN, durationMs = 360L, easing = TransitionEasing.PUNCH)
                ),
                TemplateSceneSpec(
                    sceneTag = "DROP • 02",
                    headline = "FULL ENERGY",
                    subtitle = "Fast-cut dance or celebration clip",
                    durationMs = 3600L,
                    startColorInt = 0xFF7F1D1D.toInt(),
                    midColorInt = 0xFFD97706.toInt(),
                    endColorInt = 0xFF18181B.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.SLIDE_LEFT, durationMs = 380L, easing = TransitionEasing.EASE_OUT)
                ),
                TemplateSceneSpec(
                    sceneTag = "OUTRO • 03",
                    headline = "SHUKRIYA",
                    subtitle = "Clean hero portrait finish",
                    durationMs = 3500L,
                    startColorInt = 0xFF111827.toInt(),
                    midColorInt = 0xFF9A3412.toInt(),
                    endColorInt = 0xFF090D16.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "DESI SWAG 🔥",
                    font = TextTitleFont.OSWALD,
                    fontSizeSp = 44f,
                    textColorHex = 0xFFFACC15,
                    outlineColorHex = 0xFF451A03,
                    outlineWidthDp = 5.0f,
                    glowColorHex = 0xFFF59E0B,
                    glowIntensity = 0.80f,
                    positionX = 0f,
                    positionY = 0.45f,
                    startTimeMs = 2400L,
                    durationMs = 3200L,
                    entryAnimation = TextAnimationPreset.POP_SCALE
                )
            ),
            effectClips = listOf(
                VideoEffectClip(type = VideoEffectType.CAMERA_SHAKE, startTimeMs = 2300L, durationMs = 900L, intensity = 0.72f)
            ),
            recommendedExportPreset = ExportPreset.SOCIAL_1080_60
        ),
        // 16. Esports / Gaming Montage 60fps (16:9)
        StarterProjectTemplate(
            id = "tpl_gaming_clutch_60fps",
            name = "Esports Clutch 60fps",
            category = TemplateCategory.YOUTUBE,
            tagline = "Aggressive 60fps clutch montage with Cyberpunk 2099 LUT, velocity cuts & phonk 808.",
            aspectRatio = AspectRatioOption.RATIO_16_9,
            accentHexA = 0xFF06B6D4,
            accentHexB = 0xFFEC4899,
            audioTrackId = "gym_phonk_beast",
            audioVolume = 0.88f,
            bgmVolumeKeyframes = listOf(
                VolumeKeyframe(timeMs = 0L, volume = 0.65f),
                VolumeKeyframe(timeMs = 1500L, volume = 0.95f),
                VolumeKeyframe(timeMs = 9000L, volume = 0.88f)
            ),
            isTrending = true,
            isNew = true,
            popularityLabel = "2.1M Uses",
            tags = listOf("gaming", "bgmi", "valorant", "montage", "60fps", "phonk", "clutch"),
            colorGrading = ColorGradingConfig(
                contrast = 0.22f,
                clarity = 0.35f,
                lutPreset = ColorLutPreset.CYBERPUNK_NEON,
                lutIntensity = 0.72f
            ),
            qualityPreset = QualityEnhancePreset.ULTRA_4K,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "SETUP • 01",
                    headline = "1v4 CLUTCH",
                    subtitle = "Drop your pre-fight gameplay clip",
                    durationMs = 2800L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = 0xFF164E63.toInt(),
                    endColorInt = 0xFF701A75.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.GLITCH_CUT, durationMs = 340L, easing = TransitionEasing.PUNCH)
                ),
                TemplateSceneSpec(
                    sceneTag = "HEADSHOT • 02",
                    headline = "ELIMINATED",
                    subtitle = "Drop your slow-mo killcam moment",
                    durationMs = 3400L,
                    startColorInt = 0xFF0F172A.toInt(),
                    midColorInt = 0xFFBE185D.toInt(),
                    endColorInt = 0xFF0E7490.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.ZOOM_IN, durationMs = 360L, easing = TransitionEasing.PUNCH)
                ),
                TemplateSceneSpec(
                    sceneTag = "GG • 03",
                    headline = "CHICKEN DINNER",
                    subtitle = "Victory screen or channel handle",
                    durationMs = 2800L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = 0xFF1E3A8A.toInt(),
                    endColorInt = 0xFF020617.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "INSANE CLUTCH",
                    font = TextTitleFont.BEBAS_NEUE,
                    fontSizeSp = 48f,
                    textColorHex = 0xFF00E5FF,
                    outlineColorHex = 0xFF000000,
                    outlineWidthDp = 5.0f,
                    positionX = 0f,
                    positionY = 0.35f,
                    startTimeMs = 2700L,
                    durationMs = 2800L,
                    entryAnimation = TextAnimationPreset.POP_SCALE
                )
            ),
            effectClips = listOf(
                VideoEffectClip(type = VideoEffectType.RGB_SHIFT, startTimeMs = 2650L, durationMs = 700L, intensity = 0.85f)
            ),
            recommendedExportPreset = ExportPreset.YOUTUBE_4K
        ),
        // 17. Royal Wedding Cinema (9:16)
        StarterProjectTemplate(
            id = "tpl_royal_wedding_cinema",
            name = "Royal Shaadi Cinema",
            category = TemplateCategory.CINEMATIC,
            tagline = "Dreamy A24 Matte film curve, silky crossfades, soft glow & golden wedding typography.",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            accentHexA = 0xFFFDE047,
            accentHexB = 0xFFF97316,
            audioTrackId = "luxury_fashion_trap",
            audioVolume = 0.70f,
            bgmVolumeKeyframes = listOf(
                VolumeKeyframe(timeMs = 0L, volume = 0.30f),
                VolumeKeyframe(timeMs = 1200L, volume = 0.75f),
                VolumeKeyframe(timeMs = 9200L, volume = 0.75f),
                VolumeKeyframe(timeMs = 10400L, volume = 0.20f)
            ),
            isTrending = true,
            isNew = true,
            popularityLabel = "1.7M Uses",
            tags = listOf("wedding", "shaadi", "cinematic", "prewedding", "a24", "film", "royal"),
            colorGrading = ColorGradingConfig(
                exposure = 0.12f,
                temperature = 0.22f,
                highlights = -0.15f,
                lutPreset = ColorLutPreset.MATTE_CREAM,
                lutIntensity = 0.62f
            ),
            qualityPreset = QualityEnhancePreset.PORTRAIT,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "CHAPTER 01",
                    headline = "THE BEGINNING",
                    subtitle = "Bride / Groom slow-mo entry clip",
                    durationMs = 3600L,
                    startColorInt = 0xFF292524.toInt(),
                    midColorInt = 0xFF78350F.toInt(),
                    endColorInt = 0xFF1C1917.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.CROSS_FADE, durationMs = 750L, easing = TransitionEasing.SMOOTH)
                ),
                TemplateSceneSpec(
                    sceneTag = "CHAPTER 02",
                    headline = "FOREVER TOGETHER",
                    subtitle = "Varmala / couple portrait shot",
                    durationMs = 3800L,
                    startColorInt = 0xFF1C1917.toInt(),
                    midColorInt = 0xFF92400E.toInt(),
                    endColorInt = 0xFF0F172A.toInt(),
                    transitionOut = TransitionConfig(preset = TransitionPreset.LIGHT_LEAK_CUT, durationMs = 650L, easing = TransitionEasing.SMOOTH)
                ),
                TemplateSceneSpec(
                    sceneTag = "FINALE 03",
                    headline = "SAVE THE DATE",
                    subtitle = "Couple names & wedding date",
                    durationMs = 3000L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = 0xFF713F12.toInt(),
                    endColorInt = 0xFF18181B.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = "A LOVE STORY",
                    font = TextTitleFont.PLAYFAIR,
                    fontSizeSp = 36f,
                    textColorHex = 0xFFFEF08A,
                    outlineColorHex = 0xFF292524,
                    outlineWidthDp = 2.0f,
                    positionX = 0f,
                    positionY = 0.50f,
                    startTimeMs = 600L,
                    durationMs = 3200L,
                    entryAnimation = TextAnimationPreset.FADE
                )
            ),
            effectClips = listOf(
                VideoEffectClip(type = VideoEffectType.CREAMY_GLOW, startTimeMs = 0L, durationMs = 10400L, intensity = 0.45f)
            ),
            recommendedExportPreset = ExportPreset.MASTER_4K_60
        )
    )

    fun filterByCategory(category: TemplateCategory): List<StarterProjectTemplate> {
        if (category == TemplateCategory.ALL) return allTemplates
        return allTemplates.filter { it.category == category }
    }

    fun searchAndFilter(
        feedFilter: TemplateFeedFilter = TemplateFeedFilter.ALL,
        category: TemplateCategory = TemplateCategory.ALL,
        query: String = "",
        extraLiveTemplates: List<StarterProjectTemplate> = emptyList()
    ): List<StarterProjectTemplate> {
        val combined = (extraLiveTemplates + allTemplates).distinctBy { it.id }
        val q = query.trim().lowercase()
        return combined.filter { tpl ->
            val matchesFeed = when (feedFilter) {
                TemplateFeedFilter.TRENDING -> tpl.isTrending || tpl.isLiveOnline
                TemplateFeedFilter.NEW -> tpl.isNew || tpl.isLiveOnline
                TemplateFeedFilter.ALL -> true
            }
            val matchesCat = category == TemplateCategory.ALL || tpl.category == category
            val matchesQuery = q.isBlank() ||
                tpl.name.lowercase().contains(q) ||
                tpl.tagline.lowercase().contains(q) ||
                tpl.category.label.lowercase().contains(q) ||
                tpl.tags.any { it.lowercase().contains(q) }
            matchesFeed && matchesCat && matchesQuery
        }
    }

    fun findById(id: String): StarterProjectTemplate? = allTemplates.find { it.id == id }
}
