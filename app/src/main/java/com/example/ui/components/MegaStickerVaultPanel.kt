package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.vault.MegaStickerCatalog
import com.example.model.vault.StickerVaultItem

private val StBg = Color(0xFF0A0F18)
private val StCard = Color(0xFF141D2B)
private val StBorder = Color(0xFF28374C)
private val StText = Color(0xFFF1F5F9)
private val StMuted = Color(0xFF94A3B8)
private val StCyan = Color(0xFF00E5FF)
private val StGreen = Color(0xFF10B981)

@Composable
fun MegaStickerVaultPanel(
    hasMainClips: Boolean,
    onAddVaultSticker: (StickerVaultItem) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategoryId by remember { mutableStateOf(MegaStickerCatalog.categories.first().id) }
    var selectedStyleId by remember { mutableStateOf<Int?>(null) }
    var selectedPaletteId by remember { mutableStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var lastAddedName by remember { mutableStateOf<String?>(null) }

    val activeCategory = remember(selectedCategoryId) {
        MegaStickerCatalog.categories.firstOrNull { it.id == selectedCategoryId }
            ?: MegaStickerCatalog.categories.first()
    }
    val accent = Color(activeCategory.accentHex)

    val displayedStickers = remember(selectedCategoryId, selectedStyleId, selectedPaletteId, searchQuery) {
        if (searchQuery.isNotBlank()) {
            MegaStickerCatalog.search(searchQuery, limit = 500, paletteId = selectedPaletteId)
        } else {
            MegaStickerCatalog.itemsFor(selectedCategoryId, selectedStyleId, paletteId = selectedPaletteId)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF111A2B), StBg)))
            .border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFFACC15), Color(0xFFEC4899))))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF041016),
                        modifier = Modifier.size(18.dp)
                    )
                }
                val totalFmt = remember { java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(MegaStickerCatalog.totalCount) }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sticker Vault • $totalFmt Stickers",
                        color = StText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "${displayedStickers.size} matches found"
                        } else {
                            "${MegaStickerCatalog.categories.size} categories • ${java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(MegaStickerCatalog.countForCategory(selectedCategoryId))} in ${activeCategory.label}"
                        },
                        color = StMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_sticker_vault_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Sticker Vault",
                    tint = StMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Instant Search across all 519K+ stickers
        val searchPlaceholderCount = remember { java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(MegaStickerCatalog.totalCount) }
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    "Search $searchPlaceholderCount stickers (diwali, cricket, love, neon...)",
                    color = StMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = StMuted, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = StCard,
                unfocusedContainerColor = StCard,
                focusedBorderColor = accent,
                unfocusedBorderColor = StBorder,
                focusedTextColor = StText,
                unfocusedTextColor = StText
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("sticker_vault_search_input")
        )

        // 25 Rich Category Chips (624 stickers each!)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(MegaStickerCatalog.categories, key = { it.id }) { cat ->
                val active = cat.id == selectedCategoryId && searchQuery.isBlank()
                val catColor = Color(cat.accentHex)
                val count = remember(cat.id) { MegaStickerCatalog.countForCategory(cat.id) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) catColor else StCard)
                        .border(1.dp, if (active) Color.White.copy(alpha = 0.65f) else StBorder, RoundedCornerShape(12.dp))
                        .clickable {
                            searchQuery = ""
                            selectedCategoryId = cat.id
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("sticker_vault_cat_${cat.id}")
                ) {
                    Text(cat.iconGlyph, fontSize = 15.sp)
                    Column {
                        Text(
                            text = cat.label,
                            color = if (active) Color(0xFF041016) else StText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "$count",
                            color = if (active) Color(0xCC041016) else catColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // 12 Visual Sticker Style Filters
        AnimatedVisibility(
            visible = searchQuery.isBlank(),
            enter = fadeIn(spring()),
            exit = fadeOut(spring())
        ) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(key = "style_all") {
                    val active = selectedStyleId == null
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) accent.copy(alpha = 0.24f) else StCard)
                            .border(1.dp, if (active) accent else StBorder, RoundedCornerShape(9.dp))
                            .clickable { selectedStyleId = null }
                            .padding(horizontal = 10.dp)
                    ) {
                        Text("All 12 Styles", color = if (active) accent else StText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                items(MegaStickerCatalog.styles, key = { it.id }) { st ->
                    val active = selectedStyleId == st.id
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) Color(st.colorA).copy(alpha = 0.24f) else StCard)
                            .border(1.dp, if (active) Color(st.colorA) else StBorder, RoundedCornerShape(9.dp))
                            .clickable { selectedStyleId = st.id }
                            .padding(horizontal = 10.dp)
                    ) {
                        Text(st.label, color = if (active) Color(st.colorA) else StText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 16 Color Palettes (powers 519,168+ unique renderable stickers!)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(MegaStickerCatalog.palettes, key = { it.id }) { pal ->
                val active = selectedPaletteId == pal.id
                val swColor = Color(pal.primaryHex)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) swColor.copy(alpha = 0.24f) else StCard)
                        .border(1.dp, if (active) swColor else StBorder, RoundedCornerShape(9.dp))
                        .clickable { selectedPaletteId = pal.id }
                        .padding(horizontal = 9.dp)
                        .testTag("sticker_palette_${pal.key}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(swColor)
                    )
                    Text(
                        text = pal.label,
                        color = if (active) swColor else StText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // Applied Confirmation Pill
        AnimatedVisibility(
            visible = lastAddedName != null,
            enter = fadeIn(spring()),
            exit = fadeOut(spring())
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StGreen.copy(alpha = 0.16f))
                    .border(1.dp, StGreen.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StGreen, modifier = Modifier.size(14.dp))
                Text(
                    text = "Added: ${lastAddedName.orEmpty()}",
                    color = Color(0xFFD1FAE5),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 2-Row Smooth 60fps Sticker Grid
        if (displayedStickers.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StCard)
                    .border(1.dp, StBorder, RoundedCornerShape(12.dp))
            ) {
                Text("No stickers match \"$searchQuery\"", color = StMuted, fontSize = 11.sp)
            }
        } else {
            LazyHorizontalGrid(
                rows = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 6.dp)
            ) {
                items(displayedStickers, key = { it.id }) { item ->
                    StickerVaultCard(
                        item = item,
                        enabled = hasMainClips,
                        onClick = {
                            onAddVaultSticker(item)
                            lastAddedName = "${item.glyph} ${item.name}"
                        }
                    )
                }
            }
        }

        if (!hasMainClips) {
            Text(
                text = "Tip: Add a video or photo clip first to place stickers.",
                color = Color(0xFFFBBF24),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun StickerVaultCard(
    item: StickerVaultItem,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val cA = Color(item.colorA)
    val cB = Color(item.colorB)
    val styleShape = when (item.styleId) {
        1, 4, 7, 11 -> CircleShape
        else -> RoundedCornerShape(12.dp)
    }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(86.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(cA.copy(alpha = 0.22f), cB.copy(alpha = 0.72f))
                )
            )
            .border(1.dp, cA.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(6.dp)
            .testTag("sticker_add_${item.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(styleShape)
                    .background(
                        when (item.styleId) {
                            7 -> androidx.compose.ui.graphics.SolidColor(Color.White)
                            3 -> Brush.linearGradient(listOf(cA, cB))
                            else -> Brush.linearGradient(listOf(cA.copy(alpha = 0.18f), Color(0xCC0B111C)))
                        }
                    )
                    .border(
                        width = if (item.styleId in listOf(1, 4, 6, 8)) 1.5.dp else 0.5.dp,
                        color = if (item.styleId == 0) Color.Transparent else cA,
                        shape = styleShape
                    )
            ) {
                Text(
                    text = item.glyph,
                    fontSize = if (item.glyph.length > 2) 11.sp else 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (item.styleId == 7) Color(0xFF041016) else Color.White,
                    maxLines = 1
                )
            }
            Text(
                text = item.name,
                color = StText,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
