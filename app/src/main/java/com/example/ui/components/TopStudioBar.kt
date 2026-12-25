package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AspectRatioOption
import com.example.model.ExportConfig
import com.example.model.PreviewQualityMode
import com.example.model.ProjectSaveStatus
import com.example.ui.theme.CapCutExportCyan
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EditorDarkBg
import com.example.ui.theme.EditorDarkBorder
import com.example.ui.theme.EditorDarkCard
import com.example.ui.theme.EditorDarkSurface
import com.example.ui.theme.EditorTextPrimary
import com.example.ui.theme.EditorTextSecondary
import com.example.ui.theme.EmeraldChroma
import com.example.ui.theme.OnAccentInk
import com.example.ui.theme.RoseTrim

/**
 * Clean CapCut/VN-style dark matte top editor bar:
 * - Left: Close (X) back to Home, circular logo (Projects), Ratio chip ("9:16 ▾"),
 *   and an organized Studio Menu (⋮) housing Save, Preview Quality, Stock Media, AI Assistant,
 *   Cloud Sync, Device Auto-Tuner & Settings with clear beginner-friendly descriptions.
 * - Right: Compact "1080P ▾" / "4K ▾" resolution pill + bright cyan "Export" CTA.
 */
@Composable
fun TopStudioBar(
    projectTitle: String,
    clipCount: Int,
    savedProjectsCount: Int,
    saveStatus: ProjectSaveStatus,
    defaultExportConfig: ExportConfig = ExportConfig(),
    aspectRatio: AspectRatioOption,
    hasClips: Boolean,
    onBackToHome: () -> Unit = {},
    onOpenProjects: () -> Unit,
    onSaveProject: () -> Unit,
    onOpenCloudSync: () -> Unit = {},
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    onExportClick: () -> Unit,
    previewQuality: PreviewQualityMode = PreviewQualityMode.AUTO,
    onSelectPreviewQuality: (PreviewQualityMode) -> Unit = {},
    onOpenAiAssistant: () -> Unit = {},
    onOpenCacheManager: () -> Unit = {},
    onOpenStockMedia: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenProCreatorSuite: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showRatioMenu by remember { mutableStateOf(false) }
    var showStudioMenu by remember { mutableStateOf(false) }
    var showQualityMenu by remember { mutableStateOf(false) }

    val saveTint = when (saveStatus) {
        ProjectSaveStatus.SAVING -> CyanLaser
        ProjectSaveStatus.ERROR -> RoseTrim
        else -> if (clipCount > 0) EmeraldChroma else EditorTextSecondary
    }

    val saveSubtitle = when (saveStatus) {
        ProjectSaveStatus.SAVING -> "Saving your draft..."
        ProjectSaveStatus.ERROR -> "Tap to retry saving"
        else -> if (clipCount > 0) "Draft saved • Tap to save now" else "Save current project"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(EditorDarkBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Spacious, uncluttered core controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onBackToHome,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("back_to_home_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close editor and return home",
                        tint = EditorTextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.create_edit_icon_mark),
                    contentDescription = stringResource(R.string.cd_create_edit_logo),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF010005))
                        .border(1.2.dp, CyanLaser.copy(alpha = 0.75f), CircleShape)
                        .padding(2.dp)
                        .clickable { onOpenProjects() }
                        .testTag("header_brand_logo")
                )

                // Clean Aspect Ratio pill with friendly platform labels
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(EditorDarkCard)
                            .border(0.7.dp, EditorDarkBorder, RoundedCornerShape(8.dp))
                            .clickable { showRatioMenu = true }
                            .padding(start = 8.dp, end = 4.dp)
                            .testTag("aspect_ratio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AspectRatio,
                            contentDescription = "Canvas aspect ratio",
                            tint = CyanLaser,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = aspectRatio.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = EditorTextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = null,
                            tint = EditorTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showRatioMenu,
                        onDismissRequest = { showRatioMenu = false },
                        modifier = Modifier.background(EditorDarkSurface)
                    ) {
                        AspectRatioOption.entries.forEach { option ->
                            val ratioHint = when (option) {
                                AspectRatioOption.ORIGINAL -> "Keep original video size"
                                AspectRatioOption.RATIO_9_16 -> "Reels, Shorts & TikTok"
                                AspectRatioOption.RATIO_16_9 -> "YouTube & Widescreen"
                                AspectRatioOption.RATIO_1_1 -> "Instagram Square"
                                AspectRatioOption.RATIO_4_5 -> "Instagram Portrait Feed"
                                AspectRatioOption.RATIO_21_9 -> "Cinematic Ultrawide"
                            }
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = option.label,
                                                color = if (option == aspectRatio) CyanLaser else EditorTextPrimary,
                                                fontWeight = if (option == aspectRatio) FontWeight.Bold else FontWeight.SemiBold,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                text = ratioHint,
                                                color = EditorTextSecondary,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                                            )
                                        }
                                        if (option == aspectRatio) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = CyanLaser,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    showRatioMenu = false
                                    onSelectAspectRatio(option)
                                }
                            )
                        }
                    }
                }

                // Organized Studio Menu (⋮) — keeps every pro utility 1 tap away without clutter
                Box {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(EditorDarkCard)
                            .border(0.7.dp, EditorDarkBorder, RoundedCornerShape(8.dp))
                            .clickable { showStudioMenu = true }
                            .testTag("top_bar_more_menu_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Studio tools and settings menu",
                            tint = EditorTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        // Subtle status dot showing save state
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 5.dp, end = 5.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(saveTint)
                        )
                    }

                    DropdownMenu(
                        expanded = showStudioMenu,
                        onDismissRequest = { showStudioMenu = false },
                        modifier = Modifier
                            .width(268.dp)
                            .background(EditorDarkSurface)
                    ) {
                        StudioMenuRow(
                            icon = Icons.Filled.Save,
                            iconTint = saveTint,
                            title = "Save Project",
                            subtitle = saveSubtitle,
                            tag = "project_save_status",
                            onClick = {
                                showStudioMenu = false
                                onSaveProject()
                            }
                        )
                        StudioMenuRow(
                            icon = Icons.Filled.FolderOpen,
                            iconTint = CyanLaser,
                            title = "All Projects ($savedProjectsCount)",
                            subtitle = "Switch, duplicate or rename drafts",
                            tag = "top_bar_projects_menu_item",
                            onClick = {
                                showStudioMenu = false
                                onOpenProjects()
                            }
                        )
                        HorizontalDivider(color = EditorDarkBorder.copy(alpha = 0.7f))
                        StudioMenuRow(
                            icon = Icons.Filled.HighQuality,
                            iconTint = CyanLaser,
                            title = "Preview Quality: ${previewQuality.label}",
                            subtitle = "Lower for zero-lag editing (exports stay HD)",
                            tag = "preview_quality_pill",
                            onClick = {
                                showStudioMenu = false
                                showQualityMenu = true
                            }
                        )
                        StudioMenuRow(
                            icon = Icons.Filled.Collections,
                            iconTint = Color(0xFF38BDF8),
                            title = "Stock Media & Backdrops",
                            subtitle = "Free 1080p backgrounds & green screens",
                            tag = "top_bar_stock_media_button",
                            onClick = {
                                showStudioMenu = false
                                onOpenStockMedia()
                            }
                        )
                        StudioMenuRow(
                            icon = Icons.Filled.AutoAwesome,
                            iconTint = Color(0xFFC084FC),
                            title = "AI Editing Assistant",
                            subtitle = "Ask for scripts, hooks & editing tips",
                            tag = "top_bar_ai_assistant_button",
                            onClick = {
                                showStudioMenu = false
                                onOpenAiAssistant()
                            }
                        )
                        StudioMenuRow(
                            icon = Icons.Filled.AutoAwesome,
                            iconTint = CyanLaser,
                            title = "Online Pro Creator Suite",
                            subtitle = "AutoCut, Jump-Cut, Magic Eraser, Dub, Compress & QR",
                            tag = "top_bar_pro_creator_suite_button",
                            onClick = {
                                showStudioMenu = false
                                onOpenProCreatorSuite()
                            }
                        )
                        HorizontalDivider(color = EditorDarkBorder.copy(alpha = 0.7f))
                        StudioMenuRow(
                            icon = Icons.Filled.CloudUpload,
                            iconTint = Color(0xFF60A5FA),
                            title = "Cloud Sync & Templates",
                            subtitle = "Backup drafts & browse community looks",
                            tag = "top_bar_cloud_sync_button",
                            onClick = {
                                showStudioMenu = false
                                onOpenCloudSync()
                            }
                        )
                        StudioMenuRow(
                            icon = Icons.Filled.Memory,
                            iconTint = EmeraldChroma,
                            title = "Speed & Cache Auto-Tuner",
                            subtitle = "Optimize for your phone & free storage",
                            tag = "top_bar_cache_manager_button",
                            onClick = {
                                showStudioMenu = false
                                onOpenCacheManager()
                            }
                        )
                        StudioMenuRow(
                            icon = Icons.Filled.Settings,
                            iconTint = EditorTextSecondary,
                            title = "Studio Settings & Guide",
                            subtitle = "Export defaults, history & quick guide",
                            tag = "top_bar_settings_button",
                            onClick = {
                                showStudioMenu = false
                                onOpenSettings()
                            }
                        )
                    }

                    // Preview Quality Picker Submenu
                    DropdownMenu(
                        expanded = showQualityMenu,
                        onDismissRequest = { showQualityMenu = false },
                        modifier = Modifier
                            .width(250.dp)
                            .background(EditorDarkSurface)
                    ) {
                        PreviewQualityMode.entries.forEach { mode ->
                            val desc = when (mode) {
                                PreviewQualityMode.AUTO -> "Recommended — balances speed & sharpness"
                                PreviewQualityMode.FULL -> "Full 100% native sharpness"
                                PreviewQualityMode.HALF -> "Half 1/2 (540p) — smooth multi-layer scrubbing"
                                PreviewQualityMode.QUARTER -> "Quarter 1/4 (360p) — fastest on budget phones"
                            }
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = mode.label,
                                                color = if (mode == previewQuality) CyanLaser else EditorTextPrimary,
                                                fontWeight = if (mode == previewQuality) FontWeight.Bold else FontWeight.SemiBold,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                text = desc,
                                                color = EditorTextSecondary,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                                            )
                                        }
                                        if (mode == previewQuality) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = CyanLaser,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    showQualityMenu = false
                                    onSelectPreviewQuality(mode)
                                }
                            )
                        }
                    }
                }
            }

            // Right: Clean CapCut-style "1080P ▾" pill + bright cyan "Export" button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(EditorDarkCard)
                        .border(0.7.dp, EditorDarkBorder, RoundedCornerShape(8.dp))
                        .clickable(enabled = hasClips) { onExportClick() }
                        .padding(start = 10.dp, end = 4.dp)
                        .testTag("header_resolution_pill")
                ) {
                    Text(
                        text = defaultExportConfig.resolutionLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = if (hasClips) EditorTextPrimary else EditorTextSecondary
                    )
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = "Export resolution settings",
                        tint = if (hasClips) EditorTextPrimary else EditorTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Button(
                    onClick = onExportClick,
                    enabled = hasClips,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CapCutExportCyan,
                        contentColor = OnAccentInk,
                        disabledContainerColor = EditorDarkCard,
                        disabledContentColor = EditorTextSecondary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("export_button")
                ) {
                    Text(
                        text = "Export",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Filled.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(EditorDarkBorder)
        )
    }
}

@Composable
private fun StudioMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = EditorTextPrimary,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        color = EditorTextSecondary,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                    )
                }
            }
        },
        onClick = onClick,
        modifier = Modifier.testTag(tag)
    )
}
