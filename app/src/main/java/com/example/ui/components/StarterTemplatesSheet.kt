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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.example.model.StarterProjectTemplate
import com.example.model.StarterTemplateCatalog
import com.example.model.TemplateCategory
import com.example.model.TemplateFeedFilter
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Maps each template deterministically to one of the crisp bundled 9:16 vertical reel preview artworks.
 */
fun templateReelArtworkRes(template: StarterProjectTemplate): Int {
    val key = "${template.id} ${template.name} ${template.tags.joinToString(" ")}".lowercase()
    return when {
        key.contains("desi") || key.contains("wedding") || key.contains("festival") ||
            key.contains("diwali") || key.contains("bollywood") || key.contains("shaadi") ||
            key.contains("promo") || key.contains("sale") -> R.drawable.img_tpl_reel_desi
        key.contains("travel") || key.contains("cinematic") || key.contains("mountain") ||
            key.contains("drone") || key.contains("film") || key.contains("nature") ||
            key.contains("documentary") -> R.drawable.img_tpl_reel_cinematic
        key.contains("vlog") || key.contains("lifestyle") || key.contains("sunset") ||
            key.contains("car") || key.contains("road") || key.contains("summer") ||
            key.contains("aesthetic") || key.contains("fitness") -> R.drawable.img_tpl_reel_vlog
        key.contains("phonk") || key.contains("anime") || key.contains("neon") ||
            key.contains("cyber") || key.contains("gaming") || key.contains("reels") ||
            key.contains("viral") || key.contains("beat") -> R.drawable.img_tpl_reel_neon
        else -> when (template.category) {
            TemplateCategory.CINEMATIC -> R.drawable.img_tpl_reel_cinematic
            TemplateCategory.VLOG -> R.drawable.img_tpl_reel_vlog
            TemplateCategory.PROMO -> R.drawable.img_tpl_reel_desi
            TemplateCategory.YOUTUBE -> R.drawable.img_tpl_reel_cinematic
            TemplateCategory.REELS, TemplateCategory.ALL -> R.drawable.img_tpl_reel_neon
        }
    }
}

/**
 * Clean CapCut-style vertical 9:16 visual reel template card.
 * Shows full-bleed artwork, subtle bottom gradient, duration pill, play badge, 1-line title, and uses count.
 */
@Composable
fun StarterTemplateCarouselCard(
    template: StarterProjectTemplate,
    isLoading: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentA = remember(template.accentHexA) { Color(template.accentHexA) }
    val artworkRes = remember(template.id, template.category) { templateReelArtworkRes(template) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(artworkRes) else null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(9f / 14f)
            .clip(RoundedCornerShape(14.dp))
            .background(StudioSurface)
            .border(0.8.dp, StudioBorder, RoundedCornerShape(14.dp))
            .clickable(enabled = !isLoading, onClick = onSelect)
            .testTag("home_template_card_${template.id}")
    ) {
        AsyncImage(
            model = artworkRes,
            contentDescription = template.name,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle color-tone wash tied to each template's own mood so cards feel varied like real reels
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.25f),
                            0.45f to accentA.copy(alpha = 0.14f),
                            1.0f to Color.Black.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        // Top badges: Duration left, crisp status dot/play right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${(template.totalDurationMs / 1000L).coerceAtLeast(1L)}s • ${template.aspectRatio.label}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.52f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.52f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Preview template",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // Bottom minimal caption (1-line bold title + tiny uses count)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val tagText = when {
                template.isLiveOnline -> "LIVE"
                template.isTrending -> "HOT"
                template.isNew -> "NEW"
                else -> null
            }
            if (tagText != null) {
                Text(
                    text = tagText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (template.isLiveOnline) Color(0xFF0A0A0C) else Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            when {
                                template.isLiveOnline -> Color(0xFF21C780)
                                template.isTrending -> Color(0xFFFF4F6D)
                                else -> CyanLaser
                            }
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
            Text(
                text = template.name,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${template.popularityLabel} • ${template.scenes.size} clips",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Full filterable Starter Project Templates gallery bottom sheet accessible inside the studio workspace.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarterTemplatesBottomSheet(
    isLoadingTemplate: Boolean,
    liveTrendingTemplates: List<StarterProjectTemplate> = emptyList(),
    isRefreshingTrending: Boolean = false,
    liveTrendingError: String? = null,
    autoTrendingSyncEnabled: Boolean = true,
    lastTrendingSyncTimeMs: Long = 0L,
    trendingTopicsBanner: List<String> = emptyList(),
    onToggleAutoTrendingSync: (Boolean) -> Unit = {},
    onRefreshLiveTrending: (String) -> Unit = {},
    onSelectTemplate: (StarterProjectTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedFeed by remember { mutableStateOf(TemplateFeedFilter.TRENDING) }
    var selectedCategory by remember { mutableStateOf(TemplateCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    val templates = remember(selectedFeed, selectedCategory, searchQuery, liveTrendingTemplates) {
        StarterTemplateCatalog.searchAndFilter(
            feedFilter = selectedFeed,
            category = selectedCategory,
            query = searchQuery,
            extraLiveTemplates = liveTrendingTemplates
        )
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isLoadingTemplate) onDismiss() },
        containerColor = StudioSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = CyanAccentText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Starter Project Templates",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = formatAutoSyncStatusLabel(
                            liveCount = liveTrendingTemplates.size,
                            studioCount = StarterTemplateCatalog.allTemplates.size,
                            autoEnabled = autoTrendingSyncEnabled,
                            lastSyncedMs = lastTrendingSyncTimeMs,
                            isOnline = true
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (autoTrendingSyncEnabled) "Auto ON" else "Auto OFF",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (autoTrendingSyncEnabled) Color(0xFF10B981) else TextSecondary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (autoTrendingSyncEnabled) Color(0x2210B981) else StudioElevated)
                            .border(
                                0.8.dp,
                                if (autoTrendingSyncEnabled) Color(0xFF10B981).copy(alpha = 0.6f) else StudioBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onToggleAutoTrendingSync(!autoTrendingSyncEnabled) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("sheet_auto_trending_toggle")
                    )
                    IconButton(
                        onClick = { onRefreshLiveTrending(searchQuery) },
                        enabled = !isRefreshingTrending && !isLoadingTemplate,
                        modifier = Modifier.testTag("sheet_refresh_trending_button")
                    ) {
                        if (isRefreshingTrending) {
                            CircularProgressIndicator(
                                color = CyanLaser,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Fetch live online trending templates",
                                tint = CyanAccentText
                            )
                        }
                    }
                    if (!isLoadingTemplate) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close templates sheet", tint = TextSecondary)
                        }
                    }
                }
            }

            if (trendingTopicsBanner.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live Trends:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF10B981)
                    )
                    trendingTopicsBanner.forEach { topic ->
                        Text(
                            text = "#$topic",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = CyanAccentText,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(StudioElevated)
                                .border(0.8.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .clickable {
                                    searchQuery = topic
                                    onRefreshLiveTrending(topic)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search phonk, anime, desi, vlog, gaming...", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = CyanAccentText)
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = StudioElevated,
                    unfocusedContainerColor = StudioElevated,
                    focusedBorderColor = CyanLaser,
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_template_search_input")
            )

            // Trending / New / All Feed Filter Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TemplateFeedFilter.entries.forEach { feed ->
                    FilterChip(
                        selected = selectedFeed == feed,
                        onClick = { selectedFeed = feed },
                        leadingIcon = if (feed == TemplateFeedFilter.TRENDING) {
                            { Icon(Icons.Filled.Whatshot, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = {
                            Text(
                                text = feed.label,
                                fontWeight = if (selectedFeed == feed) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFEC4899),
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                            containerColor = StudioElevated,
                            labelColor = TextPrimary
                        ),
                        modifier = Modifier.testTag("sheet_template_feed_${feed.name.lowercase()}")
                    )
                }
            }

            // Category Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TemplateCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = {
                            Text(
                                text = cat.label,
                                fontWeight = if (selectedCategory == cat) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = Color.White,
                            containerColor = StudioElevated,
                            labelColor = TextPrimary
                        ),
                        modifier = Modifier.testTag("template_cat_${cat.name.lowercase()}")
                    )
                }
            }

            if (!liveTrendingError.isNullOrBlank()) {
                Text(
                    text = liveTrendingError,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFCA5A5),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x33EF4444))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            if (isLoadingTemplate) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = CyanLaser, strokeWidth = 3.dp)
                        Text(
                            text = "Building studio scenes, titles & audio tracks...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(templates, key = { it.id }) { tpl ->
                        val accentA = Color(tpl.accentHexA)
                        val accentB = Color(tpl.accentHexB)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(StudioElevated)
                                .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                                .clickable { onSelectTemplate(tpl) }
                                .padding(10.dp)
                                .testTag("sheet_template_item_${tpl.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val rowArt = remember(tpl.id, tpl.category) { templateReelArtworkRes(tpl) }
                            val rowPreviewPainter = if (LocalInspectionMode.current) painterResource(rowArt) else null
                            Box(
                                modifier = Modifier
                                    .size(width = 62.dp, height = 86.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioCard),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = rowArt,
                                    contentDescription = tpl.name,
                                    placeholder = rowPreviewPainter,
                                    error = rowPreviewPainter,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.25f))
                                )
                                Text(
                                    text = "${(tpl.totalDurationMs / 1000L).coerceAtLeast(1L)}s",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.6f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = tpl.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    val pillLabel = when {
                                        tpl.isLiveOnline -> "LIVE"
                                        tpl.isTrending -> "HOT"
                                        tpl.isNew -> "NEW"
                                        else -> null
                                    }
                                    if (pillLabel != null) {
                                        Text(
                                            text = pillLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    when {
                                                        tpl.isLiveOnline -> Color(0xFF10B981)
                                                        tpl.isTrending -> Color(0xFFEF4444)
                                                        else -> Color(0xFFEC4899)
                                                    }
                                                )
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = tpl.tagline,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${tpl.popularityLabel} • ${tpl.featureChips.joinToString(" • ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { onSelectTemplate(tpl) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricBlue,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Use", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun formatAutoSyncStatusLabel(
    liveCount: Int,
    studioCount: Int,
    autoEnabled: Boolean,
    lastSyncedMs: Long,
    isOnline: Boolean
): String {
    val timeAgo = if (lastSyncedMs <= 0L) {
        if (isOnline) "syncing automatically…" else "offline cache ready"
    } else {
        val elapsedMin = ((System.currentTimeMillis() - lastSyncedMs).coerceAtLeast(0L) / 60_000L)
        when {
            elapsedMin < 1L -> "updated just now"
            elapsedMin < 60L -> "updated ${elapsedMin}m ago"
            elapsedMin < 24L * 60L -> "updated ${elapsedMin / 60L}h ago"
            else -> "updated ${elapsedMin / (24L * 60L)}d ago"
        }
    }
    val prefix = if (autoEnabled) "Auto-Sync ON" else "Auto-Sync OFF"
    return "$liveCount live + $studioCount studio • $prefix • $timeAgo"
}
