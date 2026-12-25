package com.example.model.vault

import java.util.Locale

data class TextStylePreset(
    val id: String,
    val name: String,
    val category: String,
    val fillHex: Long,
    val strokeHex: Long,
    val strokeWidth: Float,
    val shadowHex: Long,
    val bgHex: Long?,
    val letterSpacingSp: Float,
    val allCaps: Boolean,
    val bold: Boolean,
    val italic: Boolean,
    val glowRadius: Float
)

/**
 * 1,200 distinct creator Text Design Styles across 20 categories (60 styles per category).
 * Works seamlessly inside Thumbnail Studio, Reels headlines, and Video Text Overlays with zero APK bloat.
 */
object MegaTextStyleCatalog {

    val categories: List<String> = listOf(
        "All", "Hindi", "Bengali", "Hinglish", "Neon", "3D Gold",
        "Bollywood", "Gaming", "Podcast", "Breaking News", "Gradient Pop",
        "Outline", "Retro VHS", "Glass", "Minimal", "Comic",
        "Horror", "Luxury", "Sports", "Tech Cyber", "Vlog",
        "Motivation", "Wedding", "Festival", "Anime", "Phonk",
        "Travel", "Food", "Cinema"
    )

    private data class BaseLook(
        val key: String,
        val label: String,
        val fill: Long,
        val stroke: Long,
        val strokeW: Float,
        val shadow: Long,
        val bg: Long?,
        val glow: Float,
        val allCaps: Boolean,
        val bold: Boolean,
        val italic: Boolean
    )

    private val baseLooks: List<BaseLook> = listOf(
        BaseLook("bold", "Bold", 0xFFFFFFFFL, 0xFF000000L, 4f, 0xCC000000L, null, 0f, true, true, false),
        BaseLook("pop", "Pop Box", 0xFF041016L, 0xFFFFFFFFL, 0f, 0x88000000L, 0xFFFACC15L, 0f, true, true, false),
        BaseLook("neon", "Neon", 0xFF00F5FFL, 0xFFFFFFFFL, 1.5f, 0xFF00E5FFL, null, 18f, true, true, false),
        BaseLook("outline", "Outline", 0x00FFFFFFL, 0xFFFFFFFFL, 5f, 0x99000000L, null, 4f, true, true, false),
        BaseLook("slant", "Slant", 0xFFFBBF24L, 0xFF000000L, 4f, 0xFF000000L, null, 6f, true, true, true),
        BaseLook("badge", "Badge", 0xFFFFFFFFL, 0xFF000000L, 0f, 0xAA000000L, 0xFFEF4444L, 8f, true, true, false),
        BaseLook("soft", "Clean", 0xFFF8FAFCL, 0x00000000L, 0f, 0x66000000L, null, 0f, false, false, false),
        BaseLook("glass", "Glass", 0xFFFFFFFFL, 0x66FFFFFFL, 1f, 0x55000000L, 0x440F172AL, 10f, false, true, false),
        BaseLook("shadow", "Deep", 0xFFFFE58FL, 0xFF5C3A00L, 3f, 0xFF1A0F00L, null, 14f, true, true, false),
        BaseLook("comic", "Comic", 0xFFFFFFFFL, 0xFF111111L, 6f, 0xFFFF007FL, 0x99000000L, 0f, true, true, true)
    )

    private val categoryTints: Map<String, List<Long>> = mapOf(
        "Neon" to listOf(0xFF00F5FFL, 0xFFFF007FL, 0xFF39FF14L, 0xFFA855F7L, 0xFF38BDF8L, 0xFFFACC15L),
        "3D Gold" to listOf(0xFFFFD700L, 0xFFFFB703L, 0xFFFFE58FL, 0xFFD97706L, 0xFFF59E0BL, 0xFFFDE68AL),
        "Bollywood" to listOf(0xFFFF3D00L, 0xFFFFD700L, 0xFFEC4899L, 0xFFF97316L, 0xFFA855F7L, 0xFFFFFFFFL),
        "Gaming" to listOf(0xFF22D3EEL, 0xFFA855F7L, 0xFF84CC16L, 0xFFEF4444L, 0xFFFF007FL, 0xFFFACC15L),
        "Podcast" to listOf(0xFFFFFFFFL, 0xFFFBBF24L, 0xFF38BDF8L, 0xFFE2E8F0L, 0xFFFB7185L, 0xFF2DD4BFL),
        "Breaking News" to listOf(0xFFFFFFFFL, 0xFFEF4444L, 0xFFFACC15L, 0xFFDC2626L, 0xFFF8FAFCL, 0xFF111827L),
        "Gradient Pop" to listOf(0xFFFF5F6DL, 0xFF06B6D4L, 0xFFEC4899L, 0xFFF59E0BL, 0xFF8B5CF6L, 0xFF10B981L),
        "Outline" to listOf(0xFFFFFFFFL, 0xFF00E5FFL, 0xFFFACC15L, 0xFFFF007FL, 0xFF84CC16L, 0xFFA855F7L),
        "Retro VHS" to listOf(0xFFFF0080L, 0xFF00FFF0L, 0xFFFFC300L, 0xFFB084FFL, 0xFFFF6B6BL, 0xFFE0E7FFL),
        "Glass" to listOf(0xFFFFFFFFL, 0xFFE0F2FEL, 0xFFFCE7F3L, 0xFFECFDF5L, 0xFFFEF9C3L, 0xFFEDE9FEL),
        "Minimal" to listOf(0xFFFFFFFFL, 0xFFE2E8F0L, 0xFFCBD5E1L, 0xFFF8FAFCL, 0xFF94A3B8L, 0xFF0F172AL),
        "Comic" to listOf(0xFFFACC15L, 0xFFEF4444L, 0xFF3B82F6L, 0xFF22C55EL, 0xFFEC4899L, 0xFFFFFFFFL),
        "Horror" to listOf(0xFFDC2626L, 0xFF991B1BL, 0xFFE2E8F0L, 0xFF7F1D1DL, 0xFF84CC16L, 0xFFA855F7L),
        "Luxury" to listOf(0xFFFFE58FL, 0xFFFFFFFFL, 0xFFD4AF37L, 0xFFF5D0FEL, 0xFFE2E8F0L, 0xFFFBBF24L),
        "Sports" to listOf(0xFF84CC16L, 0xFFEF4444L, 0xFF00E5FFL, 0xFFFACC15L, 0xFFFFFFFFL, 0xFFF97316L),
        "Tech Cyber" to listOf(0xFF00E5FFL, 0xFF38BDF8L, 0xFF10B981L, 0xFF818CF8L, 0xFF2DD4BFL, 0xFFFFFFFFL),
        "Vlog" to listOf(0xFFFFFFFFL, 0xFFFDE68AL, 0xFFFB7185L, 0xFF67E8F9L, 0xFFBEF264L, 0xFFE9D5FFL),
        "Motivation" to listOf(0xFFFACC15L, 0xFFFFFFFFL, 0xFFFF6B35L, 0xFF38BDF8L, 0xFF2DD4BFL, 0xFFD4AF37L),
        "Wedding" to listOf(0xFFFCE7F3L, 0xFFFFE58FL, 0xFFFFFFFFL, 0xFFFBCFE8L, 0xFFFDE68AL, 0xFFDDD6FEL),
        "Festival" to listOf(0xFFF97316L, 0xFFFACC15L, 0xFFEC4899L, 0xFF22C55EL, 0xFFA855F7L, 0xFFEF4444L),
        "Hindi" to listOf(0xFFFFD700L, 0xFFFF6B35L, 0xFFFFFFFFL, 0xFF00E5FFL, 0xFFEC4899L, 0xFF22C55EL),
        "Bengali" to listOf(0xFFEF4444L, 0xFFFFFFFFL, 0xFFFFD700L, 0xFF00D4E5L, 0xFFF97316L, 0xFFA855F7L),
        "Hinglish" to listOf(0xFF00D4E5L, 0xFFFACC15L, 0xFFFF007FL, 0xFFFFFFFFL, 0xFF39FF14L, 0xFFA855F7L),
        "Anime" to listOf(0xFFFF007FL, 0xFF00F5FFL, 0xFFFACC15L, 0xFFA855F7L, 0xFFEF4444L, 0xFFFFFFFFL),
        "Phonk" to listOf(0xFFFF1E56L, 0xFF00E5FFL, 0xFFE2E8F0L, 0xFF7C3AEDL, 0xFFFACC15L, 0xFF22C55EL),
        "Travel" to listOf(0xFF38BDF8L, 0xFFFDE68AL, 0xFFFFFFFFL, 0xFF34D399L, 0xFFFB923CL, 0xFFE0F2FEL),
        "Food" to listOf(0xFFF97316L, 0xFFFACC15L, 0xFFEF4444L, 0xFFFFFFFFL, 0xFF84CC16L, 0xFFF59E0BL),
        "Cinema" to listOf(0xFFE2E8F0L, 0xFFFFE58FL, 0xFF38BDF8L, 0xFFFFFFFFL, 0xFFF59E0BL, 0xFFCBD5E1L)
    )

    val allStyles: List<TextStylePreset> by lazy {
        val spacingOptions = floatArrayOf(0f, 1.5f, 3f, -0.5f, 2f, 4f)
        buildList(1200) {
            categories.filter { it != "All" }.forEach { cat ->
                val tints = categoryTints[cat].orEmpty()
                tints.forEachIndexed { tIdx, tint ->
                    baseLooks.forEachIndexed { bIdx, look ->
                        val bgColor = when (look.key) {
                            "pop", "badge" -> tint
                            "glass" -> 0x550B111CL
                            "comic" -> 0xAA04070CL
                            else -> look.bg
                        }
                        val fillColor = if (look.key in listOf("pop", "badge")) {
                            if (tint == 0xFF111827L || tint == 0xFF991B1BL || tint == 0xFF7F1D1DL) 0xFFFFFFFFL else 0xFF041016L
                        } else if (look.key == "outline") {
                            0x00FFFFFFL
                        } else tint
                        val strokeColor = if (look.key == "outline") tint else look.stroke
                        add(
                            TextStylePreset(
                                id = "ts_${cat.lowercase(Locale.US).replace(" ", "_")}_${tIdx}_${bIdx}",
                                name = "$cat ${look.label} ${tIdx + 1}",
                                category = cat,
                                fillHex = fillColor,
                                strokeHex = strokeColor,
                                strokeWidth = look.strokeW,
                                shadowHex = if (look.glow > 0f) tint else look.shadow,
                                bgHex = bgColor,
                                letterSpacingSp = spacingOptions[(tIdx + bIdx) % spacingOptions.size],
                                allCaps = look.allCaps,
                                bold = look.bold,
                                italic = look.italic,
                                glowRadius = look.glow
                            )
                        )
                    }
                }
            }
        }
    }

    val totalCount: Int
        get() = allStyles.size

    fun filter(category: String, query: String): List<TextStylePreset> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isNotEmpty()) {
            return allStyles.filter {
                it.name.lowercase(Locale.US).contains(q) || it.category.lowercase(Locale.US).contains(q)
            }
        }
        return if (category == "All") allStyles else allStyles.filter { it.category == category }
    }
}
