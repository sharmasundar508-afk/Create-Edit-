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
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Title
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.vault.FxSuperCategory
import com.example.model.vault.FxVaultPreset
import com.example.model.vault.ProFxVaultRegistry

private val VaultBg = Color(0xFF090D14)
private val VaultCard = Color(0xFF131B27)
private val VaultBorder = Color(0xFF263447)
private val VaultText = Color(0xFFF1F5F9)
private val VaultMuted = Color(0xFF94A3B8)
private val VaultCyan = Color(0xFF00E5FF)
private val VaultGreen = Color(0xFF10B981)

private fun iconForSuperCategory(cat: FxSuperCategory): ImageVector = when (cat) {
    FxSuperCategory.TRANSITIONS -> Icons.Rounded.CompareArrows
    FxSuperCategory.COLOR_LIGHTING -> Icons.Rounded.Palette
    FxSuperCategory.MOTION_TRANSFORM -> Icons.Rounded.SlowMotionVideo
    FxSuperCategory.COMPOSITING_KEYING -> Icons.Rounded.Layers
    FxSuperCategory.BLUR_DISTORTION_STYLIZE -> Icons.Rounded.BlurOn
    FxSuperCategory.VFX_CGI_PARTICLES -> Icons.Rounded.AutoAwesome
    FxSuperCategory.TEXT_OVERLAY -> Icons.Rounded.Title
}

@Composable
fun ProFxVaultPanel(
    hasMainClips: Boolean,
    onApplyPreset: (FxVaultPreset) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(FxSuperCategory.TRANSITIONS) }
    var selectedSubCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var lastAppliedName by remember { mutableStateOf<String?>(null) }

    val subCategories = remember(selectedCategory) {
        ProFxVaultRegistry.subCategoriesFor(selectedCategory)
    }

    val filteredPresets = remember(selectedCategory, selectedSubCategory, searchQuery) {
        ProFxVaultRegistry.filter(selectedCategory, selectedSubCategory, searchQuery)
    }

    val accent = Color(selectedCategory.accentHex)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF101826), VaultBg)
                )
            )
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header with total badge & close button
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
                        .background(
                            Brush.linearGradient(listOf(VaultCyan, Color(0xFFA855F7)))
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF041016),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pro FX Vault • ${ProFxVaultRegistry.totalCount} Effects",
                        color = VaultText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "${filteredPresets.size} matches across all 7 categories"
                        } else {
                            "${selectedCategory.subtitle} • ${selectedCategory.targetHint}"
                        },
                        color = VaultMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_pro_fx_vault_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Pro FX Vault",
                    tint = VaultMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Instant Search across all 2,306 presets
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    "Search all ${ProFxVaultRegistry.totalCount} effects, LUTs, VFX & titles...",
                    color = VaultMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = VaultMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = VaultCard,
                unfocusedContainerColor = VaultCard,
                focusedBorderColor = accent,
                unfocusedBorderColor = VaultBorder,
                focusedTextColor = VaultText,
                unfocusedTextColor = VaultText
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("vault_search_input")
        )

        // 7 Super-Category Pills with live counts (320-336+ each)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 4.dp)
        ) {
            items(FxSuperCategory.entries, key = { it.id }) { cat ->
                val isSelected = cat == selectedCategory && searchQuery.isBlank()
                val catAccent = Color(cat.accentHex)
                val catCount = remember(cat) { ProFxVaultRegistry.countFor(cat) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) {
                                Brush.linearGradient(
                                    listOf(catAccent.copy(alpha = 0.92f), catAccent.copy(alpha = 0.62f))
                                )
                            } else {
                                Brush.linearGradient(listOf(VaultCard, Color(0xFF0E1520)))
                            }
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) Color.White.copy(alpha = 0.6f) else VaultBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            searchQuery = ""
                            selectedCategory = cat
                            selectedSubCategory = "All"
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("vault_super_${cat.id}")
                ) {
                    Icon(
                        imageVector = iconForSuperCategory(cat),
                        contentDescription = null,
                        tint = if (isSelected) Color(0xFF041016) else catAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = cat.shortLabel,
                            color = if (isSelected) Color(0xFF041016) else VaultText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "$catCount FX",
                            color = if (isSelected) Color(0xCC041016) else catAccent,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Sub-Category Chips with live counts
        AnimatedVisibility(
            visible = searchQuery.isBlank(),
            enter = fadeIn(spring()),
            exit = fadeOut(spring())
        ) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(subCategories, key = { it }) { sub ->
                    val active = sub == selectedSubCategory
                    val count = remember(selectedCategory, sub) {
                        ProFxVaultRegistry.countForSubCategory(selectedCategory, sub)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) accent.copy(alpha = 0.22f) else VaultCard)
                            .border(
                                width = 1.dp,
                                color = if (active) accent else VaultBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedSubCategory = sub }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("vault_sub_${sub.lowercase().replace(Regex("[^a-z0-9]+"), "_")}")
                    ) {
                        Text(
                            text = "$sub ($count)",
                            color = if (active) accent else VaultText,
                            fontSize = 10.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Inline Applied Confirmation Pill
        AnimatedVisibility(
            visible = lastAppliedName != null,
            enter = fadeIn(spring()),
            exit = fadeOut(spring())
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(VaultGreen.copy(alpha = 0.16f))
                    .border(1.dp, VaultGreen.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = VaultGreen,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Applied: ${lastAppliedName.orEmpty()}",
                    color = Color(0xFFD1FAE5),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 2-Row Smooth 60fps Preset Grid
        if (filteredPresets.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(VaultCard)
                    .border(1.dp, VaultBorder, RoundedCornerShape(12.dp))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = VaultMuted, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(4.dp))
                    Text("No effects match \"$searchQuery\"", color = VaultMuted, fontSize = 11.sp)
                }
            }
        } else {
            LazyHorizontalGrid(
                rows = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 6.dp)
            ) {
                items(filteredPresets, key = { it.id }) { preset ->
                    VaultPresetCard(
                        preset = preset,
                        enabled = hasMainClips,
                        isLastApplied = lastAppliedName == preset.name,
                        onClick = {
                            onApplyPreset(preset)
                            lastAppliedName = preset.name
                        }
                    )
                }
            }
        }

        if (!hasMainClips) {
            Text(
                text = "Tip: Add a video or photo clip first to apply any effect.",
                color = Color(0xFFFBBF24),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun VaultPresetCard(
    preset: FxVaultPreset,
    enabled: Boolean,
    isLastApplied: Boolean,
    onClick: () -> Unit
) {
    val swatchA = Color(preset.swatchA)
    val swatchB = Color(preset.swatchB)
    val borderColor = if (isLastApplied) VaultGreen else swatchA.copy(alpha = 0.50f)

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(128.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    listOf(swatchA.copy(alpha = 0.30f), swatchB.copy(alpha = 0.85f))
                )
            )
            .border(if (isLastApplied) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(8.dp)
            .testTag("vault_apply_${preset.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(swatchA)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xB8090D16))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = preset.badge,
                        color = Color.White,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
            Column {
                Text(
                    text = preset.name,
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.subCategory,
                    color = Color(0xFFD1D5DB),
                    fontSize = 8.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
