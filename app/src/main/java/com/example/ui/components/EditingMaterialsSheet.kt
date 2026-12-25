package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.vault.EditingMaterialCategory
import com.example.model.vault.EditingMaterialItem
import com.example.model.vault.EditingMaterialsCatalog
import com.example.ui.theme.CyanLaser

private val MatBg = Color(0xFFFFFFFF)
private val MatCard = Color(0xFFF3F5F8)
private val MatBorder = Color(0xFFE3E7ED)
private val MatInk = Color(0xFF111318)
private val MatMuted = Color(0xFF5A6270)
private val MatCyanDark = Color(0xFF007D8F)

/**
 * CapCut-style Editing Materials Library Sheet opened right from the Editor bottom dock.
 * Clean White + Electric Aqua-Cyan + Jet Black aesthetic with zero APK bloat:
 * Green Screen / Chroma Key, Light Leaks, Overlays, Backgrounds, Callouts, Stickers, FX Pack, Frames/HUD, Desi & Fest, SFX & Stock Media.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditingMaterialsSheet(
    onSelectMaterial: (EditingMaterialItem) -> Unit,
    onOpenStockMedia: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategoryName by rememberSaveable { mutableStateOf(EditingMaterialCategory.ALL.name) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val selectedCategory = EditingMaterialCategory.entries.firstOrNull { it.name == selectedCategoryName }
        ?: EditingMaterialCategory.ALL

    val filteredItems = remember(selectedCategory, searchQuery) {
        EditingMaterialsCatalog.filter(selectedCategory, searchQuery)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MatBg,
        contentColor = MatInk,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MatBorder)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(580.dp)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CyanLaser.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Collections,
                            contentDescription = null,
                            tint = MatCyanDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Editing Materials",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MatInk
                        )
                        Text(
                            text = "Green screen, overlays, light leaks, FX & SFX",
                            style = MaterialTheme.typography.labelSmall,
                            color = MatMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("materials_sheet_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close materials",
                        tint = MatInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        "Search green screen, glow, fire, overlay...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MatMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MatMuted,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = MatMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MatCard,
                    unfocusedContainerColor = MatCard,
                    focusedBorderColor = CyanLaser,
                    unfocusedBorderColor = MatBorder,
                    focusedTextColor = MatInk,
                    unfocusedTextColor = MatInk,
                    cursorColor = CyanLaser
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("materials_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Online Stock Media Quick Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF00B8CC).copy(alpha = 0.14f), Color(0xFF2563EB).copy(alpha = 0.10f))
                        )
                    )
                    .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .clickable {
                        onDismiss()
                        onOpenStockMedia()
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("materials_online_stock_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(CyanLaser)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDownload,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Search Online Stock Videos, Green Screens & SFX",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MatInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Live HD clips & royalty-free audio on demand",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = MatMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MatCyanDark
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EditingMaterialCategory.entries.forEach { category ->
                    val isSelected = selectedCategory == category
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) MatInk else MatCard)
                            .border(
                                0.8.dp,
                                if (isSelected) MatInk else MatBorder,
                                RoundedCornerShape(20.dp)
                            )
                            .clickable { selectedCategoryName = category.name }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                            .testTag("materials_cat_${category.name.lowercase()}")
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) Color.White else MatInk,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3-Column Visual Material Cards Grid
            if (filteredItems.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Text(
                        text = "No matching materials. Try \"All\" or Online Stock.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MatMuted
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        MaterialPreviewCard(
                            item = item,
                            onClick = {
                                onSelectMaterial(item)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MaterialPreviewCard(
    item: EditingMaterialItem,
    onClick: () -> Unit
) {
    val colorA = remember(item.swatchA) { Color(item.swatchA) }
    val colorB = remember(item.swatchB) { Color(item.swatchB) }
    val isLightBg = item.swatchA == 0xFFE5E7EBL && item.swatchB == 0xFFFFFFFFL

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MatCard)
            .border(0.8.dp, MatBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("material_card_${item.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.0f)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(Brush.linearGradient(listOf(colorA, colorB)))
        ) {
            if (item.drawableResId != null) {
                AsyncImage(
                    model = item.drawableResId,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.16f))
                )
            } else {
                // Subtle chroma grid hint for green/blue screens
                if (item.category == EditingMaterialCategory.GREEN_SCREEN) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(22.dp)
                            .background(Color.Black.copy(alpha = 0.28f))
                    )
                }
                Text(
                    text = item.glyph,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isLightBg) MatInk else Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Crisp corner badge
            Text(
                text = item.badge,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, letterSpacing = 0.4.sp),
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF061014),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.White.copy(alpha = 0.90f))
                    .padding(horizontal = 5.dp, vertical = 1.5.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.Bold,
                color = MatInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = MatMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
