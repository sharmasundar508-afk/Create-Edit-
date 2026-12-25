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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EditorTool
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EditorDarkBg
import com.example.ui.theme.EditorDarkBorder
import com.example.ui.theme.EditorDarkCard
import com.example.ui.theme.EditorDarkSurface
import com.example.ui.theme.EditorTextPrimary
import com.example.ui.theme.EditorTextSecondary

/**
 * Fast, categorized Tool Finder & Favorites customizer covering all 54 studio tools.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolFinderBottomSheet(
    activeTool: EditorTool?,
    hasClips: Boolean,
    hasSelectedClip: Boolean,
    pinnedToolIds: List<String>,
    recentToolIds: List<String>,
    initialQuery: String = "",
    onSelectTool: (EditorTool) -> Unit,
    onTogglePinTool: (EditorTool) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var selectedCategory by rememberSaveable { mutableStateOf(ToolCatalogCategory.ALL) }

    val pinnedSet = remember(pinnedToolIds) { pinnedToolIds.toSet() }
    val recentTools = remember(recentToolIds) { EditorToolCatalog.resolveIds(recentToolIds) }
    val results = remember(query, selectedCategory) {
        EditorToolCatalog.searchTools(query = query, category = selectedCategory)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EditorDarkSurface,
        contentColor = EditorTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "All Tools (${EditorToolCatalog.allTools.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EditorTextPrimary
                    )
                    Text(
                        text = "Tap any tool to open • Star to pin to your dock",
                        style = MaterialTheme.typography.labelSmall,
                        color = EditorTextSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tool_finder_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close all tools",
                        tint = EditorTextSecondary
                    )
                }
            }

            // Instant search field
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Search tools (e.g. captions, green screen, mic, lut)...",
                        style = MaterialTheme.typography.bodySmall,
                        color = EditorTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = CyanLaser,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = EditorTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanLaser,
                    unfocusedBorderColor = EditorDarkBorder,
                    focusedContainerColor = EditorDarkBg,
                    unfocusedContainerColor = EditorDarkBg,
                    focusedTextColor = EditorTextPrimary,
                    unfocusedTextColor = EditorTextPrimary,
                    cursorColor = CyanLaser
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_finder_search_input")
            )

            // Recent tools quick row (shown when search is empty and user has history)
            if (query.isBlank() && recentTools.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "RECENTLY USED",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = EditorTextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        recentTools.forEach { meta ->
                            val enabled = meta.isEnabled(hasClips, hasSelectedClip)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(EditorDarkCard)
                                    .border(0.7.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .clickable(enabled = enabled) {
                                        onSelectTool(meta.tool)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("tool_finder_recent_${meta.tool.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = meta.icon,
                                    contentDescription = null,
                                    tint = if (enabled) CyanLaser else EditorTextSecondary.copy(alpha = 0.4f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = meta.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (enabled) EditorTextPrimary else EditorTextSecondary.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }

            // Category filter tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolCatalogCategory.entries.forEach { category ->
                    val isSelected = selectedCategory == category
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) CyanLaser.copy(alpha = 0.16f) else EditorDarkCard)
                            .border(
                                0.8.dp,
                                if (isSelected) CyanLaser else EditorDarkBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedCategory = category }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("tool_finder_category_${category.id}")
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) CyanLaser else EditorTextSecondary
                        )
                    }
                }
            }

            // Results list
            if (results.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "No tools matched \"$query\"",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = EditorTextPrimary
                    )
                    Text(
                        text = "Try searching \"captions\", \"green screen\", \"mic\", or \"lut\"",
                        style = MaterialTheme.typography.labelSmall,
                        color = EditorTextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(results, key = { it.tool.name }) { meta ->
                        val enabled = meta.isEnabled(hasClips, hasSelectedClip)
                        val isActive = activeTool == meta.tool
                        val isPinned = meta.tool.name in pinnedSet

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isActive) CyanLaser.copy(alpha = 0.14f) else EditorDarkCard
                                )
                                .border(
                                    0.7.dp,
                                    if (isActive) CyanLaser.copy(alpha = 0.7f) else EditorDarkBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(enabled = enabled) {
                                    onSelectTool(meta.tool)
                                    onDismiss()
                                }
                                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                                .testTag("tool_finder_item_${meta.tool.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        if (enabled) CyanLaser.copy(alpha = 0.12f)
                                        else Color.White.copy(alpha = 0.04f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = meta.icon,
                                    contentDescription = null,
                                    tint = if (enabled) CyanLaser else EditorTextSecondary.copy(alpha = 0.4f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = meta.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (enabled) EditorTextPrimary else EditorTextSecondary.copy(alpha = 0.45f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!enabled) {
                                        val hint = if (meta.requiresSelectedClip && hasClips) "Select clip" else "Add clip"
                                        Text(
                                            text = hint,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = AmberSpeed,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(AmberSpeed.copy(alpha = 0.14f))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = meta.subtitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = EditorTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = { onTogglePinTool(meta.tool) },
                                modifier = Modifier.testTag("tool_finder_pin_${meta.tool.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Filled.Star else Icons.Filled.StarOutline,
                                    contentDescription = if (isPinned) "Unpin ${meta.label}" else "Pin ${meta.label} to favorites",
                                    tint = if (isPinned) AmberSpeed else EditorTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
