package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Vignette
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.EditorTool
import com.example.model.ExportConfig
import com.example.model.StarterProjectTemplate
import com.example.model.StarterTemplateCatalog
import com.example.model.StudioProject
import com.example.model.TemplateCategory
import com.example.model.TemplateFeedFilter
import com.example.ui.theme.CapCutBlueEnd
import com.example.ui.theme.CapCutCyanMid
import com.example.ui.theme.CapCutCyanStart
import com.example.ui.theme.CyanAccentText
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private const val CREATOR_INSTAGRAM_URL =
    "https://www.instagram.com/sundarrsharma?cnvx=MWc5NWd6bHNhaXcwZA=="

private enum class HomeBottomTab {
    EDIT,
    TEMPLATES,
    THUMBNAILS
}

private data class HomeQuickToolSpec(
    val label: String,
    val icon: ImageVector,
    val tag: String,
    val tool: EditorTool?
)

/**
 * Clean, effortless CapCut/VN-inspired Home screen for Create Edit:
 * - Uncluttered top bar (Logo + Brand | Cloud Sync, Camera, Stock Media, Settings)
 * - Quick Tools row with crisp non-truncated labels + expandable pro tools tray
 * - Signature aqua-to-blue "+ New project" hero CTA with clear beginner hint
 * - AI Studio & AI Assistant pro cards
 * - Clickable "Projects" folder button (opens full Projects drawer with all saved edits) + Templates pill
 * - Stylish Creator Support Card right below Projects with Instagram contact link (@sundarrsharma)
 */
@Composable
fun CapCutHomeScreen(
    savedProjects: List<StudioProject>,
    isProjectsLoading: Boolean,
    isLoadingTemplate: Boolean = false,
    defaultExportConfig: ExportConfig,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onNewProjectPickMedia: () -> Unit,
    onQuickToolClick: (EditorTool?) -> Unit,
    onSelectTemplate: (StarterProjectTemplate) -> Unit = {},
    onBrowseAllTemplates: () -> Unit = {},
    onOpenProject: (StudioProject) -> Unit,
    onDuplicateProject: (StudioProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onOpenProjectsSheet: () -> Unit = {},
    onOpenCloudSync: () -> Unit = {},
    onOpenCommunityMarketplace: () -> Unit = onOpenCloudSync,
    onOpenAiStudio: () -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onOpenCacheManager: () -> Unit = {},
    onOpenStockMedia: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenProCreatorSuite: (Int) -> Unit = {},
    onSignOut: () -> Unit = {},
    isSignedIn: Boolean = false,
    onlineNetworkState: com.example.network.OnlineNetworkState = com.example.network.OnlineNetworkState(),
    deviceHardwareProfile: com.example.media.DeviceHardwareProfile? = null,
    liveTrendingTemplates: List<StarterProjectTemplate> = emptyList(),
    isRefreshingTrending: Boolean = false,
    liveTrendingError: String? = null,
    autoTrendingSyncEnabled: Boolean = true,
    lastTrendingSyncTimeMs: Long = 0L,
    trendingTopicsBanner: List<String> = emptyList(),
    onToggleAutoTrendingSync: (Boolean) -> Unit = {},
    onRefreshLiveTrending: (String) -> Unit = {},
    onStartScreenRecord: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(HomeBottomTab.EDIT) }
    var showThumbnailStudio by rememberSaveable { mutableStateOf(false) }
    var toolsExpanded by rememberSaveable { mutableStateOf(false) }
    var selectedTemplateFeed by remember { mutableStateOf(TemplateFeedFilter.TRENDING) }
    var selectedTemplateCategory by remember { mutableStateOf(TemplateCategory.ALL) }
    var templateSearchQuery by rememberSaveable { mutableStateOf("") }

    val visibleTemplates = remember(
        selectedTemplateFeed,
        selectedTemplateCategory,
        templateSearchQuery,
        liveTrendingTemplates
    ) {
        StarterTemplateCatalog.searchAndFilter(
            feedFilter = selectedTemplateFeed,
            category = selectedTemplateCategory,
            query = templateSearchQuery,
            extraLiveTemplates = liveTrendingTemplates
        )
    }

    val primaryQuickTools = remember {
        listOf(
            HomeQuickToolSpec("Voice", Icons.Filled.Mic, "quick_tool_voice_daw", EditorTool.VOICE_STUDIO),
            HomeQuickToolSpec("Enhance", Icons.Filled.AutoAwesome, "quick_tool_enhance", EditorTool.ENHANCE),
            HomeQuickToolSpec("Color", Icons.Filled.Palette, "quick_tool_color_grade", EditorTool.COLOR_GRADE),
            HomeQuickToolSpec("Cutout", Icons.Filled.PersonOutline, "quick_tool_chroma", EditorTool.CHROMA_KEY)
        )
    }

    val extraQuickTools = remember {
        listOf(
            HomeQuickToolSpec("Camera", Icons.Filled.Videocam, "quick_tool_teleprompter", EditorTool.TELEPROMPTER_CAMERA),
            HomeQuickToolSpec("Screen Rec", Icons.Filled.VideoLibrary, "quick_tool_screen_rec", null),
            HomeQuickToolSpec("Titles", Icons.Filled.Title, "quick_tool_titles", EditorTool.TEXT_OVERLAY),
            HomeQuickToolSpec("Effects", Icons.Filled.AutoFixHigh, "quick_tool_effects", EditorTool.EFFECTS),
            HomeQuickToolSpec("Stickers", Icons.Filled.EmojiEmotions, "quick_tool_stickers", EditorTool.STICKERS),
            HomeQuickToolSpec("Overlay", Icons.Filled.Layers, "quick_tool_pip", EditorTool.PIP_OVERLAY),
            HomeQuickToolSpec("Mask", Icons.Filled.Vignette, "quick_tool_mask", EditorTool.MASK),
            HomeQuickToolSpec("Crop", Icons.Filled.Crop, "quick_tool_crop", EditorTool.CROP),
            HomeQuickToolSpec("Noise Fix", Icons.Filled.NoiseAware, "quick_tool_noise", EditorTool.NOISE_REDUCE),
            HomeQuickToolSpec("Studio", Icons.Filled.ContentCut, "quick_tool_studio", null)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioObsidian)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Clean, Uncluttered Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.create_edit_icon_mark),
                        contentDescription = stringResource(R.string.cd_create_edit_logo),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF010005))
                            .border(1.dp, StudioBorder, CircleShape)
                            .padding(2.dp)
                            .testTag("home_brand_logo")
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.sp,
                            letterSpacing = (-0.4).sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary,
                        modifier = Modifier.testTag("home_brand_name")
                    )
                    // Hybrid Offline + Online Studio live status badge
                    val badgeColor = if (onlineNetworkState.isOnline) Color(0xFF1FA971) else Color(0xFFD99B26)
                    val badgeText = if (onlineNetworkState.isOnline) {
                        onlineNetworkState.transport.label
                    } else {
                        "Offline Studio"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .border(0.7.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                            .testTag("home_online_cloud_badge")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(badgeColor)
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    IconButton(
                        onClick = onOpenCloudSync,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("home_header_cloud_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = "Cloud Sync & Community Templates",
                            tint = ElectricBlue,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = { onQuickToolClick(EditorTool.TELEPROMPTER_CAMERA) },
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("home_header_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Teleprompter Camera",
                            tint = TextPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenStockMedia,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("home_header_stock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Collections,
                            contentDescription = "Stock Media Library",
                            tint = CyanLaser,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("home_header_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Studio Settings & Exports",
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("home_header_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonOutline,
                            contentDescription = if (isSignedIn) "Sign Out of Cloud Account" else "Optional Cloud Sign-In",
                            tint = if (isSignedIn) Color(0xFF34D399) else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (activeTab == HomeBottomTab.EDIT) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Clean 5-Slot Quick Tools Row + Expandable Pro Tray
                    item(key = "quick_tools_grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                primaryQuickTools.forEach { spec ->
                                    CapCutQuickToolTile(
                                        label = spec.label,
                                        icon = spec.icon,
                                        tag = spec.tag,
                                        onClick = { onQuickToolClick(spec.tool) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                CapCutQuickToolTile(
                                    label = if (toolsExpanded) "Less" else "More",
                                    icon = if (toolsExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    tag = "quick_tool_expand_toggle",
                                    onClick = { toolsExpanded = !toolsExpanded },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            AnimatedVisibility(
                                visible = toolsExpanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    extraQuickTools.chunked(4).forEach { rowTools ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowTools.forEach { spec ->
                                                CapCutQuickToolTile(
                                                    label = spec.label,
                                                    icon = spec.icon,
                                                    tag = spec.tag,
                                                    onClick = {
                                                        if (spec.tag == "quick_tool_screen_rec") {
                                                            onStartScreenRecord()
                                                        } else {
                                                            onQuickToolClick(spec.tool)
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            repeat(4 - rowTools.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }

                                    // Performance Auto-Tuner inside expanded tools tray so Home stays super clean
                                    if (deviceHardwareProfile != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(StudioElevated)
                                                .border(1.dp, CyanLaser.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                                .clickable { onOpenCacheManager() }
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                                .testTag("home_device_auto_tuner_card"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Memory, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(18.dp))
                                                Column {
                                                    Text(
                                                        text = "Performance Auto-Tuner • ${deviceHardwareProfile.tier.badge}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TextPrimary
                                                    )
                                                    Text(
                                                        text = "Score ${deviceHardwareProfile.performanceScore}/100 • ${deviceHardwareProfile.recommendedProxyHeight}p Proxy",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "Tune ›",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = CyanLaser
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Signature Aqua-to-Sky-Blue "+ New project" Hero Banner
                    item(key = "hero_new_project") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(CapCutCyanStart, CapCutCyanMid, CapCutBlueEnd)
                                    )
                                )
                                .clickable { onNewProjectPickMedia() }
                                .testTag("home_new_project_hero_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF090D16)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "New project",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "New project",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 19.sp,
                                            letterSpacing = (-0.2).sp
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF090D16)
                                    )
                                }
                                Text(
                                    text = "Select videos or photos to start editing",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF090D16).copy(alpha = 0.72f)
                                )
                            }
                        }
                    }

                    // 3. AI Studio & AI Assistant Pro Cards
                    item(key = "hero_ai_suite") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF1A1E2E), Color(0xFF13263A))
                                        )
                                    )
                                    .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                    .clickable { onOpenAiStudio() }
                                    .padding(12.dp)
                                    .testTag("home_ai_studio_card"),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(18.dp))
                                    Text("AI Studio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                                }
                                Text(
                                    "Voice • Image • Video",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanLaser,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF1E1A2E), Color(0xFF28193B))
                                        )
                                    )
                                    .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                                    .clickable { onOpenAiAssistant() }
                                    .padding(12.dp)
                                    .testTag("home_ai_assistant_card"),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.AutoFixHigh, contentDescription = null, tint = Color(0xFFC084FC), modifier = Modifier.size(18.dp))
                                    Text("AI Assistant", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                                }
                                Text(
                                    "Scripts • Ideas • Help",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD8B4FE),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // 3B. Online Pro Creator Suite Strip (All 14 Competitor Flagship Modules 1 Tap Away)
                    item(key = "online_pro_creator_suite_strip") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioElevated)
                                .border(0.9.dp, CyanLaser.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "Online Pro Creator Suite",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = "Open All ›",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanLaser,
                                    modifier = Modifier
                                        .clickable { onOpenProCreatorSuite(0) }
                                        .testTag("home_open_pro_suite_all")
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                listOf(
                                    "AI AutoCut" to 0,
                                    "Jump-Cut" to 1,
                                    "Magic Eraser" to 2,
                                    "AI Dub & Clone" to 3,
                                    "AI SFX" to 4,
                                    "Stock Store" to 5,
                                    "Compressor" to 6,
                                    "Brand & QR" to 7,
                                    "Creator Hub" to 8
                                ).forEach { (chipLabel, tabIdx) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(StudioSurface)
                                            .border(0.7.dp, StudioBorder, RoundedCornerShape(10.dp))
                                            .clickable { onOpenProCreatorSuite(tabIdx) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("home_pro_chip_$tabIdx")
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Clickable Projects Folder Trigger + Templates Pill (All saved projects live inside!)
                    item(key = "projects_folder_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(StudioElevated)
                                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                                    .clickable { onOpenProjectsSheet() }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                    .testTag("home_open_projects_folder_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FolderOpen,
                                    contentDescription = "Open Projects folder",
                                    tint = CyanLaser,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Projects",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${savedProjects.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CyanAccentText,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(CyanLaser.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CyanLaser.copy(alpha = 0.11f))
                                    .border(1.dp, CyanLaser.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .clickable { activeTab = HomeBottomTab.TEMPLATES }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                                    .testTag("home_browse_all_templates_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = CyanAccentText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Templates",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CyanAccentText
                                )
                            }
                        }
                    }

                    // 5. Premium Creator Support & Instagram Contact Card (directly below Projects!)
                    item(key = "creator_instagram_support_card") {
                        CreatorInstagramSupportCard(
                            onOpenInstagram = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(CREATOR_INSTAGRAM_URL)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }

                    item(key = "home_bottom_pad") {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            } else {
                // Templates Tab Content (Community Marketplace + Instant Starter Templates)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "community_marketplace_banner") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF0F2942), Color(0xFF1D1B4B))
                                    )
                                )
                                .border(1.dp, CyanLaser.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                .clickable { onOpenCommunityMarketplace() }
                                .padding(14.dp)
                                .testTag("home_open_community_marketplace_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Community Template Marketplace",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = "Browse, apply & publish creator LUTs, Reels effects & titles",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanLaser
                                )
                            }
                            Text(
                                text = "Explore ›",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF090D16),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CyanLaser)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    item(key = "templates_tab_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Trending & Starter Templates",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = formatAutoSyncStatusLabel(
                                        liveCount = liveTrendingTemplates.size,
                                        studioCount = StarterTemplateCatalog.allTemplates.size,
                                        autoEnabled = autoTrendingSyncEnabled,
                                        lastSyncedMs = lastTrendingSyncTimeMs,
                                        isOnline = onlineNetworkState.isOnline
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { onRefreshLiveTrending(templateSearchQuery) },
                                    enabled = !isRefreshingTrending && !isLoadingTemplate,
                                    modifier = Modifier.testTag("home_refresh_trending_button")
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
                                            contentDescription = "Sync live online trending templates",
                                            tint = CyanAccentText
                                        )
                                    }
                                }
                                Text(
                                    text = if (autoTrendingSyncEnabled) "Auto ON" else "Auto OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (autoTrendingSyncEnabled) Color(0xFF10B981) else TextSecondary,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (autoTrendingSyncEnabled) Color(0x2210B981) else StudioElevated
                                        )
                                        .border(
                                            0.8.dp,
                                            if (autoTrendingSyncEnabled) Color(0xFF10B981).copy(alpha = 0.6f) else StudioBorder,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onToggleAutoTrendingSync(!autoTrendingSyncEnabled) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("home_auto_trending_toggle")
                                )
                                Text(
                                    text = "Catalog",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanAccentText,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CyanLaser.copy(alpha = 0.14f))
                                        .clickable { onBrowseAllTemplates() }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (trendingTopicsBanner.isNotEmpty()) {
                        item(key = "templates_live_topic_chips") {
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
                                                templateSearchQuery = topic
                                                onRefreshLiveTrending(topic)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "templates_search_bar") {
                        OutlinedTextField(
                            value = templateSearchQuery,
                            onValueChange = { templateSearchQuery = it },
                            placeholder = {
                                Text(
                                    "Search trending templates (phonk, anime, desi, vlog...)",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = CyanAccentText)
                            },
                            trailingIcon = {
                                if (templateSearchQuery.isNotBlank()) {
                                    IconButton(onClick = { templateSearchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear template search", tint = TextSecondary)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = StudioSurface,
                                unfocusedContainerColor = StudioSurface,
                                focusedBorderColor = CyanLaser,
                                unfocusedBorderColor = StudioBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_template_search_input")
                        )
                    }

                    item(key = "templates_feed_filters") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TemplateFeedFilter.entries.forEach { feed ->
                                FilterChip(
                                    selected = selectedTemplateFeed == feed,
                                    onClick = { selectedTemplateFeed = feed },
                                    leadingIcon = if (feed == TemplateFeedFilter.TRENDING) {
                                        { Icon(Icons.Filled.Whatshot, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    label = {
                                        Text(
                                            text = feed.label,
                                            fontWeight = if (selectedTemplateFeed == feed) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFEC4899),
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White,
                                        containerColor = StudioSurface,
                                        labelColor = TextPrimary
                                    ),
                                    modifier = Modifier.testTag("home_tpl_feed_${feed.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (!liveTrendingError.isNullOrBlank()) {
                        item(key = "templates_live_error") {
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
                    }

                    item(key = "templates_categories") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TemplateCategory.entries.forEach { cat ->
                                val active = selectedTemplateCategory == cat
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color.White else TextSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (active) ElectricBlue else StudioSurface)
                                        .clickable { selectedTemplateCategory = cat }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                        .testTag("home_tpl_cat_${cat.name.lowercase()}")
                                )
                            }
                        }
                    }

                    items(visibleTemplates.chunked(2), key = { row -> row.joinToString { it.id } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { template ->
                                Box(modifier = Modifier.weight(1f)) {
                                    StarterTemplateCarouselCard(
                                        template = template,
                                        isLoading = isLoadingTemplate,
                                        onSelect = { onSelectTemplate(template) }
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    item(key = "templates_bottom_pad") {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            // Bottom Navigation Bar (Edit | Templates | Thumbnails | AI Studio | Voice)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioObsidian)
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .background(StudioBorder)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CapCutHomeBottomNavItem(
                        label = "Edit",
                        icon = Icons.Filled.ContentCut,
                        selected = activeTab == HomeBottomTab.EDIT && !showThumbnailStudio,
                        tag = "home_nav_edit",
                        onClick = {
                            showThumbnailStudio = false
                            activeTab = HomeBottomTab.EDIT
                        },
                        modifier = Modifier.weight(1f)
                    )
                    CapCutHomeBottomNavItem(
                        label = "Templates",
                        icon = if (activeTab == HomeBottomTab.TEMPLATES && !showThumbnailStudio) Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary,
                        selected = activeTab == HomeBottomTab.TEMPLATES && !showThumbnailStudio,
                        tag = "home_nav_templates",
                        onClick = {
                            showThumbnailStudio = false
                            activeTab = HomeBottomTab.TEMPLATES
                        },
                        modifier = Modifier.weight(1f)
                    )
                    CapCutHomeBottomNavItem(
                        label = "Thumbnails",
                        icon = Icons.Filled.Palette,
                        selected = showThumbnailStudio,
                        tag = "home_nav_thumbnails",
                        onClick = { showThumbnailStudio = true },
                        accentHighlight = true,
                        modifier = Modifier.weight(1f)
                    )
                    CapCutHomeBottomNavItem(
                        label = "AI Studio",
                        icon = Icons.Filled.AutoAwesome,
                        selected = false,
                        tag = "home_nav_ai_studio",
                        onClick = onOpenAiStudio,
                        modifier = Modifier.weight(1f)
                    )
                    CapCutHomeBottomNavItem(
                        label = "Voice",
                        icon = Icons.Filled.Mic,
                        selected = false,
                        tag = "home_nav_voice",
                        onClick = { onQuickToolClick(EditorTool.VOICE_STUDIO) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showThumbnailStudio,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            ThumbnailStudioScreen(
                onBack = { showThumbnailStudio = false },
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            )
        }
    }
}

/**
 * Stylish, premium Creator Support & Direct Instagram Contact Card displayed cleanly
 * right below the Projects folder trigger on the Home Screen.
 */
@Composable
private fun CreatorInstagramSupportCard(
    onOpenInstagram: () -> Unit
) {
    val instaGradient = remember {
        Brush.linearGradient(
            listOf(
                Color(0xFFF58529),
                Color(0xFFDD2A7B),
                Color(0xFF8134AF),
                Color(0xFF515BD4)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF141726),
                        Color(0xFF10121E),
                        Color(0xFF171122)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color(0xFFDD2A7B).copy(alpha = 0.55f),
                        Color(0xFF8134AF).copy(alpha = 0.35f),
                        CyanLaser.copy(alpha = 0.35f)
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(horizontal = 20.dp, vertical = 22.dp)
            .testTag("home_creator_instagram_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Subtle pill badge
            Text(
                text = "CREATOR SUPPORT",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 1.8.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFF472B6),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFDD2A7B).copy(alpha = 0.14f))
                    .border(0.8.dp, Color(0xFFDD2A7B).copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )

            // Stylish, elevated message text
            Text(
                text = "If you have any problems using this app, you can let me know on Instagram.",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    lineHeight = 25.sp,
                    letterSpacing = 0.1.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            // Premium Clickable Instagram Link Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(instaGradient)
                    .clickable(onClick = onOpenInstagram)
                    .padding(horizontal = 16.dp, vertical = 13.dp)
                    .testTag("home_instagram_link_button")
            ) {
                InstagramGlyph(modifier = Modifier.size(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "@sundarrsharma",
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Tap to message on Instagram",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open Instagram profile",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun InstagramGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokePx = size.minDimension * 0.11f
        val inset = strokePx * 0.7f
        val boxSize = size.minDimension - inset * 2f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(boxSize, boxSize),
            cornerRadius = CornerRadius(boxSize * 0.28f, boxSize * 0.28f),
            style = Stroke(width = strokePx)
        )
        drawCircle(
            color = Color.White,
            radius = boxSize * 0.24f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = strokePx)
        )
        drawCircle(
            color = Color.White,
            radius = strokePx * 0.65f,
            center = Offset(size.width * 0.74f, size.height * 0.26f)
        )
    }
}

@Composable
private fun CapCutQuickToolTile(
    label: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(StudioElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = CyanLaser,
                modifier = Modifier.size(23.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CapCutHomeBottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    accentHighlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tint = when {
        selected -> CyanLaser
        accentHighlight -> Color(0xFFFFD166)
        else -> TextMuted
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(56.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        if (accentHighlight) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFEC4899), Color(0xFF7C3AED), Color(0xFF00E5FF))
                        )
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = if (selected || accentHighlight) FontWeight.Bold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
