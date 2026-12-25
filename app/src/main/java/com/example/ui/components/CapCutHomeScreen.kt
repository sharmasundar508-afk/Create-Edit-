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
import androidx.compose.material.icons.filled.AddPhotoAlternate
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
    onOpenImageToVideo: () -> Unit = {},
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
            HomeQuickToolSpec("Photo→Video", Icons.Filled.AddPhotoAlternate, "quick_tool_photo_to_video", null),
            HomeQuickToolSpec("Camera", Icons.Filled.Videocam, "quick_tool_teleprompter", EditorTool.TELEPROMPTER_CAMERA),
            HomeQuickToolSpec("Screen Rec", Icons.Filled.VideoLibrary, "quick_tool_screen_rec", null),
            HomeQuickToolSpec("Titles", Icons.Filled.Title, "quick_tool_titles", EditorTool.TEXT_OVERLAY),
            HomeQuickToolSpec("Effects", Icons.Filled.AutoFixHigh, "quick_tool_effects", EditorTool.EFFECTS),
            HomeQuickToolSpec("Stickers", Icons.Filled.EmojiEmotions, "quick_tool_stickers", EditorTool.STICKERS),
            HomeQuickToolSpec("Overlay", Icons.Filled.Layers, "quick_tool_pip", EditorTool.PIP_OVERLAY),
            HomeQuickToolSpec("Mask", Icons.Filled.Vignette, "quick_tool_mask", EditorTool.MASK),
            HomeQuickToolSpec("Crop", Icons.Filled.Crop, "quick_tool_crop", EditorTool.CROP),
            HomeQuickToolSpec("Noise Fix", Icons.Filled.NoiseAware, "quick_tool_noise", EditorTool.NOISE_REDUCE),
            HomeQuickToolSpec("Stock", Icons.Filled.Collections, "quick_tool_stock", null),
            HomeQuickToolSpec("Studio", Icons.Filled.ContentCut, "quick_tool_studio", null),
            HomeQuickToolSpec("Settings", Icons.Filled.Settings, "quick_tool_settings", null),
            HomeQuickToolSpec(if (isSignedIn) "Account" else "Sign in", Icons.Filled.PersonOutline, "quick_tool_account", null)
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
            // Top Bar matching screenshot layout with crisp HD CE logo & CapCut colors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.create_edit_icon_mark),
                        contentDescription = stringResource(R.string.cd_create_edit_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF010206))
                            .border(1.dp, StudioBorder, CircleShape)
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_brand_name")
                    )
                    val isOnline = onlineNetworkState.isOnline
                    val netLabel = if (!isOnline) "Offline Studio" else onlineNetworkState.transport.label
                    val badgeColor = if (isOnline) Color(0xFF10B981) else Color(0xFF6B7280)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .border(0.7.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("home_online_cloud_badge")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(badgeColor)
                        )
                        Text(
                            text = netLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isOnline) Color(0xFF047857) else TextMuted,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    IconButton(
                        onClick = onOpenCloudSync,
                        modifier = Modifier.testTag("home_header_cloud_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = "Cloud Sync",
                            tint = ElectricBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = { onQuickToolClick(EditorTool.TELEPROMPTER_CAMERA) },
                        modifier = Modifier.testTag("home_header_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Camera",
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenStockMedia,
                        modifier = Modifier.testTag("home_header_stock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Collections,
                            contentDescription = "Stock Media",
                            tint = CyanLaser,
                            modifier = Modifier.size(21.dp)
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
                    // 1. Primary 5-Slot Quick Tools Row (Voice | Enhance | Color | Cutout | More)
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
                                                        when (spec.tag) {
                                                            "quick_tool_photo_to_video" -> onOpenImageToVideo()
                                                            "quick_tool_screen_rec" -> onStartScreenRecord()
                                                            "quick_tool_stock" -> onOpenStockMedia()
                                                            "quick_tool_settings" -> onOpenSettings()
                                                            "quick_tool_account" -> onSignOut()
                                                            else -> onQuickToolClick(spec.tool)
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

                                    if (deviceHardwareProfile != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(StudioElevated)
                                                .border(0.8.dp, StudioBorder, RoundedCornerShape(12.dp))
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
                                                Text(
                                                    text = "Auto-Tuner • ${deviceHardwareProfile.tier.badge} (${deviceHardwareProfile.recommendedProxyHeight}p)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = TextPrimary
                                                )
                                            }
                                            Text(
                                                text = "Tune ›",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = CyanLaser
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Signature Aqua-to-Blue "+ New project" Hero Banner
                    item(key = "hero_new_project") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(114.dp)
                                .clip(RoundedCornerShape(20.dp))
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
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Color(0xFF0A0A0C)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "New project",
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Text(
                                        text = "New project",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 21.sp,
                                            letterSpacing = (-0.3).sp
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF0A0A0C)
                                    )
                                }
                            }
                        }
                    }

                    // 3. Side-by-Side AI Studio & AI Assistant Cards
                    item(key = "ai_cards_row") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                CyanLaser.copy(alpha = 0.16f),
                                                StudioElevated
                                            )
                                        )
                                    )
                                    .border(1.dp, CyanLaser.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                    .clickable { onOpenAiStudio() }
                                    .padding(horizontal = 14.dp, vertical = 16.dp)
                                    .testTag("home_ai_studio_card"),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "AI Studio",
                                        tint = CyanLaser,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = "AI Studio",
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF7C3AED).copy(alpha = 0.24f),
                                                StudioElevated
                                            )
                                        )
                                    )
                                    .border(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                    .clickable { onOpenAiAssistant() }
                                    .padding(horizontal = 14.dp, vertical = 16.dp)
                                    .testTag("home_ai_assistant_card"),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoFixHigh,
                                        contentDescription = "AI Assistant",
                                        tint = Color(0xFF7C3AED),
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = "AI Assistant",
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // 4. Online Pro Creator Suite Strip
                    item(key = "online_pro_creator_suite_strip") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioElevated)
                                .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = CyanLaser,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = "Online Pro Creator Suite",
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = "Open All ›",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = CyanLaser,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onOpenProCreatorSuite(0) }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("home_open_pro_suite_all")
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(StudioSurface)
                                            .border(0.9.dp, StudioBorder, RoundedCornerShape(10.dp))
                                            .clickable { onOpenProCreatorSuite(tabIdx) }
                                            .padding(horizontal = 13.dp, vertical = 8.dp)
                                            .testTag("home_pro_chip_$tabIdx")
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Projects [count] › Button + Templates Pill
                    item(key = "projects_folder_row") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(StudioElevated)
                                    .border(0.9.dp, StudioBorder, RoundedCornerShape(13.dp))
                                    .clickable { onOpenProjectsSheet() }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("home_open_projects_folder_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FolderOpen,
                                    contentDescription = "Projects",
                                    tint = CyanLaser,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "Projects",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(CyanLaser.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${savedProjects.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CyanLaser
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(StudioElevated)
                                    .border(0.9.dp, CyanLaser.copy(alpha = 0.4f), RoundedCornerShape(13.dp))
                                    .clickable { activeTab = HomeBottomTab.TEMPLATES }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("home_browse_all_templates_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = CyanLaser,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Templates",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = CyanAccentText
                                )
                            }
                        }
                    }

                    // 6. Full Creator Support Instagram Card matching screenshot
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
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            } else {
                // Clean CapCut-style Vertical Reels Templates Feed
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "templates_search_bar") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = templateSearchQuery,
                                onValueChange = { templateSearchQuery = it },
                                placeholder = {
                                    Text(
                                        "Search reels templates...",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    if (templateSearchQuery.isNotBlank()) {
                                        IconButton(onClick = { templateSearchQuery = "" }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(999.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = StudioElevated,
                                    unfocusedContainerColor = StudioElevated,
                                    focusedBorderColor = CyanLaser,
                                    unfocusedBorderColor = StudioBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_template_search_input")
                            )
                            IconButton(
                                onClick = { onRefreshLiveTrending(templateSearchQuery) },
                                enabled = !isRefreshingTrending && !isLoadingTemplate,
                                modifier = Modifier.testTag("home_refresh_trending_button")
                            ) {
                                if (isRefreshingTrending) {
                                    CircularProgressIndicator(color = CyanLaser, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh trending", tint = CyanLaser)
                                }
                            }
                            IconButton(
                                onClick = onOpenCommunityMarketplace,
                                modifier = Modifier.testTag("home_open_community_marketplace_banner")
                            ) {
                                Icon(Icons.Filled.CloudUpload, contentDescription = "Community templates", tint = TextPrimary)
                            }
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
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (active) Color(0xFF0A0A0C) else TextSecondary,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .background(if (active) CyanLaser else StudioElevated)
                                        .clickable { selectedTemplateCategory = cat }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                        .testTag("home_tpl_cat_${cat.name.lowercase()}")
                                )
                            }
                            TemplateFeedFilter.entries.forEach { feed ->
                                val active = selectedTemplateFeed == feed
                                Text(
                                    text = feed.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color.White else TextMuted,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .background(if (active) Color(0xFFEC4899) else StudioSurface)
                                        .border(0.7.dp, StudioBorder, RoundedCornerShape(50))
                                        .clickable { selectedTemplateFeed = feed }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                        .testTag("home_tpl_feed_${feed.name.lowercase()}")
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
        Brush.horizontalGradient(
            listOf(Color(0xFFF58529), Color(0xFFDD2A7B), Color(0xFF8134AF), Color(0xFF515BD4))
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFF1F6), Color(0xFFFFFFFF))
                )
            )
            .border(
                1.dp,
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFFDD2A7B).copy(alpha = 0.45f),
                        Color(0xFF8134AF).copy(alpha = 0.30f),
                        CyanLaser.copy(alpha = 0.40f)
                    )
                ),
                RoundedCornerShape(22.dp)
            )
            .padding(horizontal = 20.dp, vertical = 22.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFDD2A7B).copy(alpha = 0.12f))
                .border(0.8.dp, Color(0xFFDD2A7B).copy(alpha = 0.40f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 5.dp)
        ) {
            Text(
                text = "CREATOR SUPPORT",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    letterSpacing = 1.6.sp
                ),
                fontWeight = FontWeight.Bold,
                color = Color(0xFFBE185D)
            )
        }

        Text(
            text = "If you have any problems using this app, you can let me know on Instagram.",
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                lineHeight = 25.sp
            ),
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(instaGradient)
                .clickable(onClick = onOpenInstagram)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("home_instagram_link_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                InstagramGlyph(modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "@sundarrsharma",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tap to message on Instagram",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open Instagram",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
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
