package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoStable
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Vignette
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LocalPreferencesStore
import com.example.model.EditorTool
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EditorDarkBg
import com.example.ui.theme.EditorDarkBorder
import com.example.ui.theme.EditorDarkCard
import com.example.ui.theme.EditorDarkSurface
import com.example.ui.theme.EditorTextPrimary
import com.example.ui.theme.EditorTextSecondary
import com.example.ui.theme.RoseTrim

private enum class ClipToolCategory(val label: String) {
    BASICS("Basics"),
    VISUAL_AI("Visual & AI"),
    SOUND("Sound"),
    PRO_VFX("Pro VFX"),
    ALL("All")
}

private enum class DockViewMode {
    STANDARD,
    QUICK,
    PINNED
}

/**
 * Streamlined CapCut/VN-style bottom dock with Quick Search, Pinned Favorites, and Recents:
 * - Compact utility bar: [Search] | [Dock] | [★ Pinned (N)] | [All (54)]
 * - Inline Search filters all 54 studio tools in real time right above the timeline
 * - Long-press any tool icon to Pin/Unpin to Favorites
 * - Classic 2-level Dock preserves 100% of clip & timeline tools
 */
@Composable
fun ToolsBar(
    activeTool: EditorTool?,
    hasClips: Boolean,
    hasSelectedClip: Boolean,
    onSelectTool: (EditorTool) -> Unit,
    onAddClip: () -> Unit,
    onDeleteClip: () -> Unit,
    hasCopiedClip: Boolean = false,
    isSelectedClipReversed: Boolean = false,
    onReplaceClip: () -> Unit = {},
    onExtractAudio: () -> Unit = {},
    onCopyClip: () -> Unit = {},
    onPasteClip: () -> Unit = {},
    onDuplicateClip: () -> Unit = {},
    onToggleReverseClip: () -> Unit = {},
    pinnedToolIds: List<String> = LocalPreferencesStore.DEFAULT_PINNED_TOOL_IDS,
    recentToolIds: List<String> = emptyList(),
    onTogglePinTool: (EditorTool) -> Unit = {},
    onOpenMaterials: () -> Unit = {},
    applyNavBarPadding: Boolean = true,
    modifier: Modifier = Modifier
) {
    var inClipEditSubmenu by rememberSaveable { mutableStateOf(false) }
    var selectedClipCategoryName by rememberSaveable { mutableStateOf(ClipToolCategory.BASICS.name) }
    var dockModeName by rememberSaveable { mutableStateOf(DockViewMode.STANDARD.name) }
    var isInlineSearchOpen by rememberSaveable { mutableStateOf(false) }
    var inlineSearchQuery by rememberSaveable { mutableStateOf("") }
    var showAllToolsSheet by rememberSaveable { mutableStateOf(false) }

    val selectedClipCategory = ClipToolCategory.entries.firstOrNull { it.name == selectedClipCategoryName }
        ?: ClipToolCategory.BASICS
    val dockMode = DockViewMode.entries.firstOrNull { it.name == dockModeName } ?: DockViewMode.STANDARD
    val pinnedSet = remember(pinnedToolIds) { pinnedToolIds.toSet() }
    val pinnedTools = remember(pinnedToolIds) { EditorToolCatalog.resolveIds(pinnedToolIds) }
    val recentTools = remember(recentToolIds) { EditorToolCatalog.resolveIds(recentToolIds) }

    LaunchedEffect(hasSelectedClip) {
        if (!hasSelectedClip) {
            inClipEditSubmenu = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(EditorDarkBg)
            .let { if (applyNavBarPadding) it.navigationBarsPadding() else it }
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(EditorDarkCard)
        )

        if (!inClipEditSubmenu) {
            // Single clean CapCut-style main bottom toolbar line — NO extra boxes, NO "All (54)" strip, zero removed tools
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CapCutDarkDockItem(
                    label = "Edit",
                    icon = Icons.Filled.ContentCut,
                    isActive = activeTool in CLIP_SUBMENU_TOOLS,
                    enabled = hasSelectedClip,
                    tag = "tool_edit_submenu_button",
                    onClick = { inClipEditSubmenu = true }
                )
                CapCutDarkDockItem(
                    label = "Audio",
                    icon = Icons.Filled.MusicNote,
                    isActive = activeTool == EditorTool.AUDIO || activeTool == EditorTool.BEATS,
                    enabled = true,
                    tag = "tool_audio_button",
                    isPinned = EditorTool.AUDIO.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.AUDIO) },
                    onClick = { onSelectTool(EditorTool.AUDIO) }
                )
                CapCutDarkDockItem(
                    label = "Text",
                    icon = Icons.Filled.Title,
                    isActive = activeTool == EditorTool.TEXT_OVERLAY || activeTool == EditorTool.TEXT_TO_SPEECH || activeTool == EditorTool.AUTO_LYRICS,
                    enabled = hasClips,
                    tag = "tool_text_overlay_button",
                    isPinned = EditorTool.TEXT_OVERLAY.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.TEXT_OVERLAY) },
                    onClick = { onSelectTool(EditorTool.TEXT_OVERLAY) }
                )
                CapCutDarkDockItem(
                    label = "Materials",
                    icon = Icons.Filled.Collections,
                    isActive = false,
                    enabled = true,
                    tag = "tool_materials_button",
                    onClick = onOpenMaterials
                )
                CapCutDarkDockItem(
                    label = "Overlay",
                    icon = Icons.Filled.Layers,
                    isActive = activeTool == EditorTool.PIP_OVERLAY,
                    enabled = hasClips,
                    tag = "tool_pip_overlay_button",
                    isPinned = EditorTool.PIP_OVERLAY.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.PIP_OVERLAY) },
                    onClick = { onSelectTool(EditorTool.PIP_OVERLAY) }
                )
                CapCutDarkDockItem(
                    label = "Effects",
                    icon = Icons.Filled.AutoFixHigh,
                    isActive = activeTool == EditorTool.EFFECTS,
                    enabled = hasClips,
                    tag = "tool_effects_button",
                    isPinned = EditorTool.EFFECTS.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.EFFECTS) },
                    onClick = { onSelectTool(EditorTool.EFFECTS) }
                )
                CapCutDarkDockItem(
                    label = "Transitions",
                    icon = Icons.Filled.CompareArrows,
                    isActive = activeTool == EditorTool.TRANSITIONS,
                    enabled = hasClips,
                    tag = "tool_main_transitions_button",
                    isPinned = EditorTool.TRANSITIONS.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.TRANSITIONS) },
                    onClick = { onSelectTool(EditorTool.TRANSITIONS) }
                )
                CapCutDarkDockItem(
                    label = "Captions",
                    icon = Icons.Filled.ClosedCaption,
                    isActive = activeTool == EditorTool.AUTO_CAPTIONS,
                    enabled = hasClips,
                    tag = "tool_main_auto_captions_button",
                    isPinned = EditorTool.AUTO_CAPTIONS.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.AUTO_CAPTIONS) },
                    onClick = { onSelectTool(EditorTool.AUTO_CAPTIONS) }
                )
                CapCutDarkDockItem(
                    label = "Filters",
                    icon = Icons.Filled.FilterVintage,
                    isActive = activeTool == EditorTool.FILTERS,
                    enabled = hasSelectedClip,
                    tag = "tool_filters_button",
                    isPinned = EditorTool.FILTERS.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.FILTERS) },
                    onClick = { onSelectTool(EditorTool.FILTERS) }
                )
                CapCutDarkDockItem(
                    label = "Adjust",
                    icon = Icons.Filled.Palette,
                    isActive = activeTool == EditorTool.COLOR_GRADE,
                    enabled = hasSelectedClip,
                    tag = "tool_color_grade_button",
                    isPinned = EditorTool.COLOR_GRADE.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.COLOR_GRADE) },
                    onClick = { onSelectTool(EditorTool.COLOR_GRADE) }
                )
                CapCutDarkDockItem(
                    label = "Stickers",
                    icon = Icons.Filled.EmojiEmotions,
                    isActive = activeTool == EditorTool.STICKERS,
                    enabled = hasClips,
                    tag = "tool_stickers_button",
                    isPinned = EditorTool.STICKERS.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.STICKERS) },
                    onClick = { onSelectTool(EditorTool.STICKERS) }
                )
                CapCutDarkDockItem(
                    label = "Canvas",
                    icon = Icons.Filled.AspectRatio,
                    isActive = activeTool == EditorTool.CANVAS,
                    enabled = hasSelectedClip,
                    tag = "tool_canvas_button",
                    isPinned = EditorTool.CANVAS.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.CANVAS) },
                    onClick = { onSelectTool(EditorTool.CANVAS) }
                )
                CapCutDarkDockItem(
                    label = "Enhance",
                    icon = Icons.Filled.AutoAwesome,
                    isActive = activeTool == EditorTool.ENHANCE,
                    enabled = hasSelectedClip,
                    tag = "tool_enhance_button",
                    isPinned = EditorTool.ENHANCE.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.ENHANCE) },
                    onClick = { onSelectTool(EditorTool.ENHANCE) }
                )
                CapCutDarkDockItem(
                    label = "Voiceover",
                    icon = Icons.Filled.RecordVoiceOver,
                    isActive = activeTool == EditorTool.RECORD_VOICEOVER,
                    enabled = true,
                    tag = "tool_voiceover_button",
                    isPinned = EditorTool.RECORD_VOICEOVER.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.RECORD_VOICEOVER) },
                    onClick = { onSelectTool(EditorTool.RECORD_VOICEOVER) }
                )
                CapCutDarkDockItem(
                    label = "Voice",
                    icon = Icons.Filled.Mic,
                    isActive = false,
                    enabled = true,
                    tag = "tool_voice_daw_button",
                    isPinned = EditorTool.VOICE_STUDIO.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.VOICE_STUDIO) },
                    onClick = { onSelectTool(EditorTool.VOICE_STUDIO) }
                )
                CapCutDarkDockItem(
                    label = "AI Studio",
                    icon = Icons.Filled.AutoAwesome,
                    isActive = activeTool == EditorTool.AI_STUDIO,
                    enabled = true,
                    tag = "tool_ai_studio_button",
                    isPinned = EditorTool.AI_STUDIO.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.AI_STUDIO) },
                    onClick = { onSelectTool(EditorTool.AI_STUDIO) }
                )
                CapCutDarkDockItem(
                    label = "AI Chat",
                    icon = Icons.Filled.RecordVoiceOver,
                    isActive = activeTool == EditorTool.AI_ASSISTANT,
                    enabled = true,
                    tag = "tool_ai_assistant_button",
                    isPinned = EditorTool.AI_ASSISTANT.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.AI_ASSISTANT) },
                    onClick = { onSelectTool(EditorTool.AI_ASSISTANT) }
                )
                CapCutDarkDockItem(
                    label = "Next-Gen",
                    icon = Icons.Filled.AutoAwesome,
                    isActive = activeTool == EditorTool.DIRECTOR_LAB,
                    enabled = hasClips,
                    tag = "tool_director_lab_main_button",
                    isPinned = EditorTool.DIRECTOR_LAB.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.DIRECTOR_LAB) },
                    onClick = { onSelectTool(EditorTool.DIRECTOR_LAB) }
                )
                CapCutDarkDockItem(
                    label = "Draw",
                    icon = Icons.Filled.Brush,
                    isActive = activeTool == EditorTool.DRAW,
                    enabled = hasClips,
                    tag = "tool_draw_button",
                    isPinned = EditorTool.DRAW.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.DRAW) },
                    onClick = { onSelectTool(EditorTool.DRAW) }
                )
                CapCutDarkDockItem(
                    label = "Adj Layer",
                    icon = Icons.Filled.Layers,
                    isActive = activeTool == EditorTool.ADJUSTMENT_LAYER,
                    enabled = hasClips,
                    tag = "tool_adjustment_layer_button",
                    isPinned = EditorTool.ADJUSTMENT_LAYER.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.ADJUSTMENT_LAYER) },
                    onClick = { onSelectTool(EditorTool.ADJUSTMENT_LAYER) }
                )
                CapCutDarkDockItem(
                    label = "Camera",
                    icon = Icons.Filled.Videocam,
                    isActive = false,
                    enabled = true,
                    tag = "tool_teleprompter_camera_button",
                    isPinned = EditorTool.TELEPROMPTER_CAMERA.name in pinnedSet,
                    onLongClick = { onTogglePinTool(EditorTool.TELEPROMPTER_CAMERA) },
                    onClick = { onSelectTool(EditorTool.TELEPROMPTER_CAMERA) }
                )
                CapCutDarkDockItem(
                    label = "Add",
                    icon = Icons.Filled.AddCircleOutline,
                    isActive = false,
                    enabled = true,
                    tag = "tool_add_clip_button",
                    onClick = onAddClip
                )
            }
        } else {
            // Single clean CapCut nested Clip Edit line — left back button (<) + ALL clip tools inline (zero extra category boxes!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(width = 36.dp, height = 46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(EditorDarkSurface)
                        .border(0.8.dp, EditorDarkBorder, RoundedCornerShape(8.dp))
                        .clickable { inClipEditSubmenu = false }
                        .testTag("tool_edit_submenu_back"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = EditorTextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CapCutDarkDockItem("Split", Icons.Filled.ContentCut, false, hasClips, "tool_split_button", EditorTool.SPLIT.name in pinnedSet, { onTogglePinTool(EditorTool.SPLIT) }) {
                        onSelectTool(EditorTool.SPLIT)
                    }
                    CapCutDarkDockItem("Speed", Icons.Filled.Speed, activeTool == EditorTool.SPEED, hasSelectedClip, "tool_speed_button", EditorTool.SPEED.name in pinnedSet, { onTogglePinTool(EditorTool.SPEED) }) {
                        onSelectTool(EditorTool.SPEED)
                    }
                    CapCutDarkDockItem("Volume", Icons.Filled.VolumeUp, activeTool == EditorTool.AUDIO_KEYFRAMES, hasSelectedClip, "tool_volume_keyframes_button", EditorTool.AUDIO_KEYFRAMES.name in pinnedSet, { onTogglePinTool(EditorTool.AUDIO_KEYFRAMES) }) {
                        onSelectTool(EditorTool.AUDIO_KEYFRAMES)
                    }
                    CapCutDarkDockItem("Animation", Icons.Filled.Animation, activeTool == EditorTool.ANIMATION, hasSelectedClip, "tool_animation_button", EditorTool.ANIMATION.name in pinnedSet, { onTogglePinTool(EditorTool.ANIMATION) }) {
                        onSelectTool(EditorTool.ANIMATION)
                    }
                    CapCutDarkDockItem("Trim", Icons.Filled.Tune, activeTool == EditorTool.TRIM, hasSelectedClip, "tool_trim_button", EditorTool.TRIM.name in pinnedSet, { onTogglePinTool(EditorTool.TRIM) }) {
                        onSelectTool(EditorTool.TRIM)
                    }
                    CapCutDarkDockItem("Transform", Icons.Filled.Crop, activeTool == EditorTool.CROP, hasSelectedClip, "tool_crop_button", EditorTool.CROP.name in pinnedSet, { onTogglePinTool(EditorTool.CROP) }) {
                        onSelectTool(EditorTool.CROP)
                    }
                    CapCutDarkDockItem("Remove BG", Icons.Filled.PersonOff, activeTool == EditorTool.REMOVE_BG, hasSelectedClip, "tool_remove_bg_button", EditorTool.REMOVE_BG.name in pinnedSet, { onTogglePinTool(EditorTool.REMOVE_BG) }) {
                        onSelectTool(EditorTool.REMOVE_BG)
                    }
                    CapCutDarkDockItem("Chroma Key", Icons.Filled.Colorize, activeTool == EditorTool.CHROMA_KEY, hasSelectedClip, "tool_chroma_key_button", EditorTool.CHROMA_KEY.name in pinnedSet, { onTogglePinTool(EditorTool.CHROMA_KEY) }) {
                        onSelectTool(EditorTool.CHROMA_KEY)
                    }
                    CapCutDarkDockItem("Delete", Icons.Filled.DeleteOutline, false, hasSelectedClip, "tool_delete_clip_button", isDestructive = true) {
                        onDeleteClip()
                    }
                    CapCutDarkDockItem("Duplicate", Icons.Filled.Layers, false, hasSelectedClip, "tool_duplicate_clip_button") {
                        onDuplicateClip()
                    }
                    CapCutDarkDockItem("Reverse", Icons.Filled.Replay, isSelectedClipReversed, hasSelectedClip, "tool_reverse_clip_button") {
                        onToggleReverseClip()
                    }
                    CapCutDarkDockItem("Freeze", Icons.Filled.AcUnit, false, hasClips, "tool_freeze_button", EditorTool.FREEZE.name in pinnedSet, { onTogglePinTool(EditorTool.FREEZE) }) {
                        onSelectTool(EditorTool.FREEZE)
                    }
                    CapCutDarkDockItem("Replace", Icons.Filled.SwapHoriz, false, hasSelectedClip, "tool_replace_clip_button") {
                        onReplaceClip()
                    }
                    CapCutDarkDockItem("Copy", Icons.Filled.ContentCopy, false, hasSelectedClip, "tool_copy_clip_button") {
                        onCopyClip()
                    }
                    if (hasCopiedClip) {
                        CapCutDarkDockItem("Paste", Icons.Filled.ContentPaste, true, true, "tool_paste_clip_button") {
                            onPasteClip()
                        }
                    }
                    CapCutDarkDockItem("Extract", Icons.Filled.LibraryMusic, false, hasSelectedClip, "tool_extract_audio_button") {
                        onExtractAudio()
                    }
                    CapCutDarkDockItem("Transition", Icons.Filled.CompareArrows, activeTool == EditorTool.TRANSITIONS, hasClips, "tool_transitions_button", EditorTool.TRANSITIONS.name in pinnedSet, { onTogglePinTool(EditorTool.TRANSITIONS) }) {
                        onSelectTool(EditorTool.TRANSITIONS)
                    }
                    CapCutDarkDockItem("Style", Icons.Filled.Style, activeTool == EditorTool.STYLE, hasSelectedClip, "tool_style_button", EditorTool.STYLE.name in pinnedSet, { onTogglePinTool(EditorTool.STYLE) }) {
                        onSelectTool(EditorTool.STYLE)
                    }
                    CapCutDarkDockItem("Mask", Icons.Filled.Vignette, activeTool == EditorTool.MASK, hasSelectedClip, "tool_mask_button", EditorTool.MASK.name in pinnedSet, { onTogglePinTool(EditorTool.MASK) }) {
                        onSelectTool(EditorTool.MASK)
                    }
                    CapCutDarkDockItem("Opacity", Icons.Filled.Opacity, activeTool == EditorTool.OPACITY, hasSelectedClip, "tool_opacity_button", EditorTool.OPACITY.name in pinnedSet, { onTogglePinTool(EditorTool.OPACITY) }) {
                        onSelectTool(EditorTool.OPACITY)
                    }
                    CapCutDarkDockItem("Retouch", Icons.Filled.FaceRetouchingNatural, activeTool == EditorTool.RETOUCH, hasSelectedClip, "tool_retouch_button", EditorTool.RETOUCH.name in pinnedSet, { onTogglePinTool(EditorTool.RETOUCH) }) {
                        onSelectTool(EditorTool.RETOUCH)
                    }
                    CapCutDarkDockItem("Relight", Icons.Filled.WbSunny, activeTool == EditorTool.RELIGHT, hasSelectedClip, "tool_relight_button", EditorTool.RELIGHT.name in pinnedSet, { onTogglePinTool(EditorTool.RELIGHT) }) {
                        onSelectTool(EditorTool.RELIGHT)
                    }
                    CapCutDarkDockItem("Stabilize", Icons.Filled.VideoStable, activeTool == EditorTool.STABILIZE, hasSelectedClip, "tool_stabilize_button", EditorTool.STABILIZE.name in pinnedSet, { onTogglePinTool(EditorTool.STABILIZE) }) {
                        onSelectTool(EditorTool.STABILIZE)
                    }
                    CapCutDarkDockItem("Reframe", Icons.Filled.CropFree, activeTool == EditorTool.AUTO_REFRAME, hasSelectedClip, "tool_auto_reframe_button", EditorTool.AUTO_REFRAME.name in pinnedSet, { onTogglePinTool(EditorTool.AUTO_REFRAME) }) {
                        onSelectTool(EditorTool.AUTO_REFRAME)
                    }
                    CapCutDarkDockItem("Beauty", Icons.Filled.FaceRetouchingNatural, activeTool == EditorTool.FACE_BEAUTY, hasSelectedClip, "tool_face_beauty_button", EditorTool.FACE_BEAUTY.name in pinnedSet, { onTogglePinTool(EditorTool.FACE_BEAUTY) }) {
                        onSelectTool(EditorTool.FACE_BEAUTY)
                    }
                    CapCutDarkDockItem("Collage", Icons.Filled.Layers, activeTool == EditorTool.COLLAGE_GRID, hasSelectedClip, "tool_collage_grid_button", EditorTool.COLLAGE_GRID.name in pinnedSet, { onTogglePinTool(EditorTool.COLLAGE_GRID) }) {
                        onSelectTool(EditorTool.COLLAGE_GRID)
                    }
                    CapCutDarkDockItem("Voice FX", Icons.Filled.RecordVoiceOver, activeTool == EditorTool.VOICE_FX, hasSelectedClip, "tool_voice_fx_button", EditorTool.VOICE_FX.name in pinnedSet, { onTogglePinTool(EditorTool.VOICE_FX) }) {
                        onSelectTool(EditorTool.VOICE_FX)
                    }
                    CapCutDarkDockItem("Noise", Icons.Filled.NoiseAware, activeTool == EditorTool.NOISE_REDUCE, hasSelectedClip, "tool_noise_reduce_button", EditorTool.NOISE_REDUCE.name in pinnedSet, { onTogglePinTool(EditorTool.NOISE_REDUCE) }) {
                        onSelectTool(EditorTool.NOISE_REDUCE)
                    }
                    CapCutDarkDockItem("Isolate", Icons.Filled.GraphicEq, activeTool == EditorTool.AUDIO_ISOLATION, hasSelectedClip, "tool_audio_isolation_button", EditorTool.AUDIO_ISOLATION.name in pinnedSet, { onTogglePinTool(EditorTool.AUDIO_ISOLATION) }) {
                        onSelectTool(EditorTool.AUDIO_ISOLATION)
                    }
                    CapCutDarkDockItem("10-Band EQ", Icons.Filled.Tune, activeTool == EditorTool.TEN_BAND_EQ, hasSelectedClip, "tool_ten_band_eq_button", EditorTool.TEN_BAND_EQ.name in pinnedSet, { onTogglePinTool(EditorTool.TEN_BAND_EQ) }) {
                        onSelectTool(EditorTool.TEN_BAND_EQ)
                    }
                    CapCutDarkDockItem("Visualizer", Icons.Filled.GraphicEq, activeTool == EditorTool.AUDIO_VISUALIZER, hasSelectedClip, "tool_audio_visualizer_button", EditorTool.AUDIO_VISUALIZER.name in pinnedSet, { onTogglePinTool(EditorTool.AUDIO_VISUALIZER) }) {
                        onSelectTool(EditorTool.AUDIO_VISUALIZER)
                    }
                    CapCutDarkDockItem("Keyframes", Icons.Filled.Diamond, activeTool == EditorTool.KEYFRAMES, hasSelectedClip, "tool_motion_keyframes_button", EditorTool.KEYFRAMES.name in pinnedSet, { onTogglePinTool(EditorTool.KEYFRAMES) }) {
                        onSelectTool(EditorTool.KEYFRAMES)
                    }
                    CapCutDarkDockItem("Graph", Icons.Filled.Speed, activeTool == EditorTool.GRAPH_EDITOR, hasSelectedClip, "tool_graph_editor_button", EditorTool.GRAPH_EDITOR.name in pinnedSet, { onTogglePinTool(EditorTool.GRAPH_EDITOR) }) {
                        onSelectTool(EditorTool.GRAPH_EDITOR)
                    }
                    CapCutDarkDockItem("Particles", Icons.Filled.AutoAwesome, activeTool == EditorTool.PARTICLE_VFX, hasSelectedClip, "tool_particle_vfx_button", EditorTool.PARTICLE_VFX.name in pinnedSet, { onTogglePinTool(EditorTool.PARTICLE_VFX) }) {
                        onSelectTool(EditorTool.PARTICLE_VFX)
                    }
                    CapCutDarkDockItem("Next-Gen", Icons.Filled.AutoAwesome, activeTool == EditorTool.DIRECTOR_LAB, hasClips, "tool_director_lab_button", EditorTool.DIRECTOR_LAB.name in pinnedSet, { onTogglePinTool(EditorTool.DIRECTOR_LAB) }) {
                        onSelectTool(EditorTool.DIRECTOR_LAB)
                    }
                    CapCutDarkDockItem("3D Studio", Icons.Filled.ViewInAr, activeTool == EditorTool.TRANSFORM_3D, hasClips, "tool_3d_studio_button", EditorTool.TRANSFORM_3D.name in pinnedSet, { onTogglePinTool(EditorTool.TRANSFORM_3D) }) {
                        onSelectTool(EditorTool.TRANSFORM_3D)
                    }
                    CapCutDarkDockItem("Motion Blur", Icons.Filled.BlurOn, activeTool == EditorTool.MOTION_BLUR, hasSelectedClip, "tool_motion_blur_button", EditorTool.MOTION_BLUR.name in pinnedSet, { onTogglePinTool(EditorTool.MOTION_BLUR) }) {
                        onSelectTool(EditorTool.MOTION_BLUR)
                    }
                    CapCutDarkDockItem("Obj Track", Icons.Filled.GpsFixed, activeTool == EditorTool.OBJECT_TRACK, hasSelectedClip, "tool_object_track_button", EditorTool.OBJECT_TRACK.name in pinnedSet, { onTogglePinTool(EditorTool.OBJECT_TRACK) }) {
                        onSelectTool(EditorTool.OBJECT_TRACK)
                    }
                    CapCutDarkDockItem("Cam Track", Icons.Filled.CenterFocusStrong, activeTool == EditorTool.CAMERA_TRACKING, hasSelectedClip, "tool_camera_tracking_button", EditorTool.CAMERA_TRACKING.name in pinnedSet, { onTogglePinTool(EditorTool.CAMERA_TRACKING) }) {
                        onSelectTool(EditorTool.CAMERA_TRACKING)
                    }
                    CapCutDarkDockItem("Compound", Icons.Filled.FolderCopy, activeTool == EditorTool.COMPOUND_CLIP, hasClips, "tool_compound_clip_button", EditorTool.COMPOUND_CLIP.name in pinnedSet, { onTogglePinTool(EditorTool.COMPOUND_CLIP) }) {
                        onSelectTool(EditorTool.COMPOUND_CLIP)
                    }
                }
            }
        }
    }

    if (showAllToolsSheet) {
        ToolFinderBottomSheet(
            activeTool = activeTool,
            hasClips = hasClips,
            hasSelectedClip = hasSelectedClip,
            pinnedToolIds = pinnedToolIds,
            recentToolIds = recentToolIds,
            initialQuery = inlineSearchQuery,
            onSelectTool = onSelectTool,
            onTogglePinTool = onTogglePinTool,
            onDismiss = { showAllToolsSheet = false }
        )
    }
}

private val CLIP_SUBMENU_TOOLS = setOf(
    EditorTool.SPLIT,
    EditorTool.TRIM,
    EditorTool.SPEED,
    EditorTool.ANIMATION,
    EditorTool.STYLE,
    EditorTool.REMOVE_BG,
    EditorTool.CROP,
    EditorTool.MASK,
    EditorTool.NOISE_REDUCE,
    EditorTool.CHROMA_KEY,
    EditorTool.OPACITY,
    EditorTool.RETOUCH,
    EditorTool.VOICE_FX,
    EditorTool.AUDIO_ISOLATION,
    EditorTool.MOTION_BLUR,
    EditorTool.CAMERA_TRACKING,
    EditorTool.RELIGHT,
    EditorTool.FREEZE,
    EditorTool.STABILIZE,
    EditorTool.KEYFRAMES,
    EditorTool.TRANSFORM_3D,
    EditorTool.AUTO_REFRAME,
    EditorTool.OBJECT_TRACK,
    EditorTool.COMPOUND_CLIP,
    EditorTool.TRANSITIONS,
    EditorTool.AUDIO_KEYFRAMES,
    EditorTool.GRAPH_EDITOR,
    EditorTool.PARTICLE_VFX,
    EditorTool.FACE_BEAUTY,
    EditorTool.COLLAGE_GRID,
    EditorTool.AUDIO_VISUALIZER,
    EditorTool.TEN_BAND_EQ,
    EditorTool.DIRECTOR_LAB
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CapCutDarkDockItem(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    enabled: Boolean,
    tag: String,
    isPinned: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val iconColor = when {
        !enabled -> EditorTextSecondary.copy(alpha = 0.35f)
        isDestructive -> RoseTrim
        isActive -> CyanLaser
        else -> EditorTextPrimary
    }
    val labelColor = when {
        !enabled -> EditorTextSecondary.copy(alpha = 0.35f)
        isDestructive -> RoseTrim
        isActive -> CyanLaser
        else -> EditorTextSecondary
    }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(60.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isActive) CyanLaser.copy(alpha = 0.12f) else Color.Transparent)
            .let { mod ->
                if (onLongClick != null) {
                    mod.combinedClickable(
                        enabled = enabled,
                        onClick = onClick,
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        }
                    )
                } else {
                    mod.clickable(enabled = enabled, onClick = onClick)
                }
            }
            .padding(horizontal = 3.dp, vertical = 4.dp)
            .testTag(tag)
    ) {
        if (isPinned) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = AmberSpeed,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 2.dp)
                    .size(9.dp)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .size(width = 12.dp, height = 2.dp)
                    .clip(CircleShape)
                    .background(if (isActive) CyanLaser else Color.Transparent)
            )
        }
    }
}
