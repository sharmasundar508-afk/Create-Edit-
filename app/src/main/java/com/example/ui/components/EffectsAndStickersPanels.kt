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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.OverlayBlendMode
import com.example.model.StickerAnimPreset
import com.example.model.StickerCategory
import com.example.model.StickerOverlayItem
import com.example.model.StickerPreset
import com.example.model.VideoEffectCategory
import com.example.model.VideoEffectClip
import com.example.model.VideoEffectKeyframeMath
import com.example.model.VideoEffectType
import com.example.model.vault.FxVaultPreset
import com.example.model.vault.MegaStickerCatalog
import com.example.model.vault.ProFxVaultRegistry
import com.example.model.vault.StickerVaultItem
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val FxBg = Color(0xFF0E131B)
private val FxCard = Color(0xFF17202D)
private val FxBorder = Color(0xFF283548)
private val FxCyan = Color(0xFF00E5FF)
private val FxViolet = Color(0xFFA855F7)
private val FxAmber = Color(0xFFF59E0B)
private val FxRose = Color(0xFFF43F5E)
private val FxText = Color(0xFFF1F5F9)
private val FxMuted = Color(0xFF94A3B8)

@Composable
fun VideoEffectsStudioPanel(
    effectClips: List<VideoEffectClip>,
    selectedEffect: VideoEffectClip?,
    playheadMs: Long = 0L,
    hasMainClips: Boolean,
    bypassAllEffects: Boolean,
    sampleBitmap: android.graphics.Bitmap? = null,
    onToggleBypassAll: () -> Unit,
    onAddEffect: (VideoEffectType) -> Unit,
    onSelectEffect: (String) -> Unit,
    onUpdateEffect: (String?, String, (VideoEffectClip) -> VideoEffectClip) -> Unit,
    onDuplicateEffect: () -> Unit,
    onSplitEffect: () -> Unit,
    onDeleteEffect: () -> Unit,
    onUpsertEffectKeyframe: () -> Unit = {},
    onDeleteEffectKeyframe: () -> Unit = {},
    onJumpEffectKeyframe: (Boolean) -> Unit = {},
    onApplyEffectKeyframePreset: (String) -> Unit = {},
    onClearEffectKeyframes: () -> Unit = {},
    onApplyVaultPreset: ((FxVaultPreset) -> Unit)? = null
) {
    var selectedCategory by remember { mutableStateOf(VideoEffectCategory.BLUR_LENS) }
    var searchQuery by remember { mutableStateOf("") }
    var showVaultPanel by remember { mutableStateOf(false) }
    val previewPhase = rememberPreviewLoopPhase(durationMs = 2400)

    val filteredEffects = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isNotEmpty()) {
            VideoEffectType.entries.filter { it.displayName.lowercase(Locale.US).contains(q) }
        } else {
            VideoEffectType.entries.filter { it.category == selectedCategory }
        }
    }

    val tintSwatches = listOf(0xFF00E5FFL, 0xFFEC4899L, 0xFFFACC15L, 0xFF22C55EL, 0xFFA855F7L, 0xFFF97316L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FxBg)
            .border(1.dp, FxBorder, RoundedCornerShape(14.dp))
            .padding(10.dp)
            .heightIn(max = 330.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Pro FX Vault Launch Banner (2,306 presets across 7 requested categories)
        if (onApplyVaultPreset != null) {
            if (showVaultPanel) {
                ProFxVaultPanel(
                    hasMainClips = hasMainClips,
                    onApplyPreset = onApplyVaultPreset,
                    onClose = { showVaultPanel = false }
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                listOf(Color(0xFF0E2A3A), Color(0xFF281642))
                            )
                        )
                        .border(1.dp, FxCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .clickable { showVaultPanel = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("open_pro_fx_vault_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = FxCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pro FX Vault • ${ProFxVaultRegistry.totalCount} Effects",
                            color = FxText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Transitions • Color • Motion • Keying • Blur • VFX • Text (320+ each)",
                            color = FxCyan,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(FxCyan)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "OPEN",
                            color = Color(0xFF041016),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Search + Bypass All FX Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${VideoEffectType.entries.size} GPU Video FX...", color = FxMuted, fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = FxCyan, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = FxCard,
                    unfocusedContainerColor = FxCard,
                    focusedBorderColor = FxCyan,
                    unfocusedBorderColor = FxBorder,
                    focusedTextColor = FxText,
                    unfocusedTextColor = FxText
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (bypassAllEffects) FxAmber.copy(alpha = 0.25f) else FxCard)
                    .border(1.dp, if (bypassAllEffects) FxAmber else FxBorder, RoundedCornerShape(10.dp))
                    .clickable { onToggleBypassAll() }
                    .padding(horizontal = 10.dp)
                    .testTag("fx_bypass_all_button")
            ) {
                Text(
                    text = if (bypassAllEffects) "FX OFF" else "Bypass FX",
                    color = if (bypassAllEffects) FxAmber else FxText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 10 Category Tabs with live effect counts
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VideoEffectCategory.entries.forEach { cat ->
                val active = cat == selectedCategory && searchQuery.isBlank()
                val count = remember(cat) { VideoEffectType.entries.count { it.category == cat } }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) FxCyan else FxCard)
                        .border(1.dp, if (active) FxCyan else FxBorder, RoundedCornerShape(8.dp))
                        .clickable {
                            searchQuery = ""
                            selectedCategory = cat
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("fx_cat_${cat.name.lowercase()}")
                ) {
                    Text(
                        text = "${cat.label} ($count)",
                        color = if (active) Color(0xFF041016) else FxText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Effect Picker Cards with live animated mini-video previews (LazyRow for 60fps across 190+ FX)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredEffects, key = { it.id }) { fxType ->
                val isApplied = effectClips.any { it.type == fxType && !it.isHidden }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(92.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isApplied) FxViolet.copy(alpha = 0.20f) else FxCard)
                        .border(if (isApplied) 1.5.dp else 1.dp, if (isApplied) FxCyan else FxBorder, RoundedCornerShape(10.dp))
                        .clickable(enabled = hasMainClips) { onAddEffect(fxType) }
                        .padding(5.dp)
                        .testTag("fx_add_${fxType.id}")
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                        EffectAnimatedPreviewThumbnail(
                            effectType = fxType,
                            sampleBitmap = sampleBitmap,
                            phase = previewPhase,
                            modifier = Modifier.fillMaxWidth().height(54.dp)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(0xCC0A0F18))
                                .border(1.dp, FxCyan, CircleShape)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = FxCyan, modifier = Modifier.size(12.dp))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = fxType.displayName,
                        color = if (isApplied) FxCyan else FxText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Active Stacked Effects Selector + Controls
        if (effectClips.isNotEmpty() && selectedEffect != null) {
            Text("STACKED EFFECTS TRACK (${effectClips.size} active — tap to tune)", color = FxCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                effectClips.forEachIndexed { idx, clip ->
                    val sel = clip.id == selectedEffect.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) FxViolet.copy(alpha = 0.28f) else FxCard)
                            .border(1.dp, if (sel) FxViolet else FxBorder, RoundedCornerShape(8.dp))
                            .clickable { onSelectEffect(clip.id) }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("fx_layer_$idx")
                    ) {
                        Text(
                            text = "FX${idx + 1}: ${clip.type.displayName}${if (clip.isHidden) " (Off)" else ""}",
                            color = if (sel) Color.White else FxMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                StudioMiniBtn(Icons.Rounded.ContentCut, FxAmber, "Split FX", onSplitEffect)
                StudioMiniBtn(Icons.Rounded.ContentCopy, FxCyan, "Duplicate FX", onDuplicateEffect)
                StudioMiniBtn(
                    if (selectedEffect.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    if (selectedEffect.isLocked) FxAmber else FxMuted,
                    "Lock FX"
                ) { onUpdateEffect(null, "Lock FX") { it.copy(isLocked = !it.isLocked) } }
                StudioMiniBtn(
                    if (selectedEffect.isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    if (selectedEffect.isHidden) FxRose else FxMuted,
                    "Hide FX"
                ) { onUpdateEffect(null, "Hide FX") { it.copy(isHidden = !it.isHidden) } }
                StudioMiniBtn(Icons.Rounded.DeleteOutline, FxRose, "Delete FX", onDeleteEffect)
            }

            val localTimeMs = (playheadMs - selectedEffect.startTimeMs).coerceIn(0L, selectedEffect.durationMs.coerceAtLeast(300L))
            val evaluated = remember(selectedEffect, localTimeMs) {
                VideoEffectKeyframeMath.evaluateAt(selectedEffect, localTimeMs)
            }
            val hasKfNearPlayhead = remember(selectedEffect.keyframes, localTimeMs) {
                selectedEffect.keyframes.any { abs(it.timeMs - localTimeMs) <= 120L }
            }

            // Keyframe Animation Row (Intensity, Speed, Frequency, Radius, Mix over timeline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(FxCard)
                    .border(1.dp, if (selectedEffect.keyframes.isNotEmpty()) FxAmber else FxBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedEffect.keyframes.isEmpty()) "FX Keyframes (Static)" else "${selectedEffect.keyframes.size} FX Keyframes • @${formatTimecode(localTimeMs)}",
                        color = if (selectedEffect.keyframes.isNotEmpty()) FxAmber else FxText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Animate intensity, glitch burst & laser mix along timeline",
                        color = FxMuted,
                        fontSize = 9.5.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (selectedEffect.keyframes.isNotEmpty()) {
                        StudioMiniBtn(Icons.Rounded.ArrowBack, FxMuted, "Prev FX Keyframe") { onJumpEffectKeyframe(false) }
                        StudioMiniBtn(Icons.Rounded.ArrowForward, FxMuted, "Next FX Keyframe") { onJumpEffectKeyframe(true) }
                    }
                    OutlinedButton(
                        onClick = if (hasKfNearPlayhead) onDeleteEffectKeyframe else onUpsertEffectKeyframe,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(32.dp)
                            .testTag("fx_keyframe_toggle_button")
                    ) {
                        Icon(
                            Icons.Rounded.Diamond,
                            contentDescription = if (hasKfNearPlayhead) "Delete FX keyframe" else "Add FX keyframe",
                            tint = if (hasKfNearPlayhead) FxRose else FxAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (hasKfNearPlayhead) "Del KF" else "+ KF",
                            color = FxText,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // Keyframe Curve Envelope Quick Presets
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Curves:", color = FxMuted, fontSize = 10.sp)
                listOf("fade_in" to "Fade In", "peak_drop" to "Peak Drop", "pulse" to "Beat Pulse").forEach { (pid, label) ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(FxCard)
                            .border(1.dp, FxBorder, RoundedCornerShape(8.dp))
                            .clickable { onApplyEffectKeyframePreset(pid) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("fx_curve_$pid")
                    ) {
                        Text(label, color = FxCyan, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (selectedEffect.keyframes.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(FxCard)
                            .border(1.dp, FxRose.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .clickable { onClearEffectKeyframes() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("fx_clear_kfs_button")
                    ) {
                        Text("Clear KFs", color = FxRose, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Deep Per-Effect Sliders (updates active keyframe when keyframes exist, plus base value)
            FxSliderRow("Intensity", "${(evaluated.intensity * 100).roundToInt()}%", evaluated.intensity, 0f..1f) { v ->
                onUpdateEffect("fx_int", "FX Intensity") { clip ->
                    if (clip.keyframes.isEmpty()) clip.copy(intensity = v)
                    else clip.copy(
                        intensity = v,
                        keyframes = VideoEffectKeyframeMath.upsertKeyframe(clip, localTimeMs, intensity = v)
                    )
                }
            }
            FxSliderRow("Speed", "${(evaluated.speed * 100).roundToInt()}%", evaluated.speed, 0.05f..1f) { v ->
                onUpdateEffect("fx_spd", "FX Speed") { clip ->
                    if (clip.keyframes.isEmpty()) clip.copy(speed = v)
                    else clip.copy(
                        speed = v,
                        keyframes = VideoEffectKeyframeMath.upsertKeyframe(clip, localTimeMs, speed = v)
                    )
                }
            }
            FxSliderRow("Frequency", "${(evaluated.frequency * 100).roundToInt()}%", evaluated.frequency, 0.05f..1f) { v ->
                onUpdateEffect("fx_frq", "FX Frequency") { clip ->
                    if (clip.keyframes.isEmpty()) clip.copy(frequency = v)
                    else clip.copy(
                        frequency = v,
                        keyframes = VideoEffectKeyframeMath.upsertKeyframe(clip, localTimeMs, frequency = v)
                    )
                }
            }
            FxSliderRow("Radius / Spread", "${(evaluated.radius * 100).roundToInt()}%", evaluated.radius, 0.05f..1f) { v ->
                onUpdateEffect("fx_rad", "FX Radius") { clip ->
                    if (clip.keyframes.isEmpty()) clip.copy(radius = v)
                    else clip.copy(
                        radius = v,
                        keyframes = VideoEffectKeyframeMath.upsertKeyframe(clip, localTimeMs, radius = v)
                    )
                }
            }
            FxSliderRow("Mix / Opacity", "${(evaluated.mix * 100).roundToInt()}%", evaluated.mix, 0f..1f) { v ->
                onUpdateEffect("fx_mix", "FX Mix") { clip ->
                    if (clip.keyframes.isEmpty()) clip.copy(mix = v)
                    else clip.copy(
                        mix = v,
                        keyframes = VideoEffectKeyframeMath.upsertKeyframe(clip, localTimeMs, mix = v)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Glow / Tint:", color = FxMuted, fontSize = 11.sp)
                tintSwatches.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (selectedEffect.tintColorHex == hex) 2.dp else 1.dp, Color.White, CircleShape)
                            .clickable { onUpdateEffect(null, "FX Tint") { it.copy(tintColorHex = hex) } }
                    )
                }
            }
        }
    }
}

@Composable
fun StickersStudioPanel(
    stickers: List<StickerOverlayItem>,
    selectedSticker: StickerOverlayItem?,
    playheadMs: Long,
    hasMainClips: Boolean,
    onAddPresetSticker: (StickerPreset) -> Unit,
    onPickCustomSticker: () -> Unit,
    onSelectSticker: (String) -> Unit,
    onUpdateSticker: (String?, String, (StickerOverlayItem) -> StickerOverlayItem) -> Unit,
    onAddStickerKeyframe: () -> Unit,
    onRemoveStickerKeyframe: () -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onDuplicateSticker: () -> Unit,
    onSplitSticker: () -> Unit,
    onDeleteSticker: () -> Unit,
    onImportAnimatedGif: () -> Unit = {},
    onAddVaultSticker: ((StickerVaultItem) -> Unit)? = null
) {
    var selectedCategory by remember { mutableStateOf(StickerCategory.SOCIAL) }
    var searchQuery by remember { mutableStateOf("") }
    var showStickerVault by remember { mutableStateOf(false) }

    val filteredPresets = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isNotEmpty()) {
            StickerPreset.entries.filter { it != StickerPreset.CUSTOM_IMAGE && it.displayName.lowercase(Locale.US).contains(q) }
        } else {
            StickerPreset.entries.filter { it.category == selectedCategory && it != StickerPreset.CUSTOM_IMAGE }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FxBg)
            .border(1.dp, FxBorder, RoundedCornerShape(14.dp))
            .padding(10.dp)
            .heightIn(max = 330.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Mega Sticker Vault Launch Banner (15,600 stickers across 25 categories)
        if (onAddVaultSticker != null) {
            if (showStickerVault) {
                MegaStickerVaultPanel(
                    hasMainClips = hasMainClips,
                    onAddVaultSticker = onAddVaultSticker,
                    onClose = { showStickerVault = false }
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                listOf(Color(0xFF0E2A3A), Color(0xFF33153B))
                            )
                        )
                        .border(1.dp, FxCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .clickable { showStickerVault = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("open_sticker_vault_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = FxCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sticker Vault • ${java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(MegaStickerCatalog.totalCount)} Stickers",
                            color = FxText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${MegaStickerCatalog.categories.size} Categories • ${java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(MegaStickerCatalog.countForCategory(MegaStickerCatalog.categories.first().id))}/cat • ${MegaStickerCatalog.palettes.size} Palettes",
                            color = FxCyan,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(FxCyan)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "OPEN",
                            color = Color(0xFF041016),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Search + Custom PNG/WebP/GIF Upload Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search stickers & overlays...", color = FxMuted, fontSize = 11.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = FxCyan, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = FxCard,
                    unfocusedContainerColor = FxCard,
                    focusedBorderColor = FxCyan,
                    unfocusedBorderColor = FxBorder,
                    focusedTextColor = FxText,
                    unfocusedTextColor = FxText
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            )
            Button(
                onClick = onPickCustomSticker,
                enabled = hasMainClips,
                colors = ButtonDefaults.buttonColors(containerColor = FxCyan, contentColor = Color(0xFF041016)),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("sticker_upload_custom_button")
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = "Upload PNG", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("PNG", fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
            Button(
                onClick = onImportAnimatedGif,
                enabled = hasMainClips,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA855F7), contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("sticker_upload_gif_button")
            ) {
                Text("+ GIF", fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
        }

        // Category Tabs
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StickerCategory.entries.filter { it != StickerCategory.CUSTOM }.forEach { cat ->
                val active = cat == selectedCategory && searchQuery.isBlank()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) FxCyan else FxCard)
                        .border(1.dp, if (active) FxCyan else FxBorder, RoundedCornerShape(8.dp))
                        .clickable {
                            searchQuery = ""
                            selectedCategory = cat
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("sticker_cat_${cat.name.lowercase()}")
                ) {
                    Text(cat.label, color = if (active) Color(0xFF041016) else FxText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Sticker Catalog Cards with live vector artwork previews
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filteredPresets.forEach { preset ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(82.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(FxCard)
                        .border(1.dp, FxBorder, RoundedCornerShape(10.dp))
                        .clickable(enabled = hasMainClips) { onAddPresetSticker(preset) }
                        .padding(5.dp)
                        .testTag("sticker_add_${preset.id}")
                ) {
                    StickerVisualThumbnail(
                        preset = preset,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = preset.displayName,
                        color = FxText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Active Sticker Inspector & Keyframe Tracking
        if (stickers.isNotEmpty() && selectedSticker != null) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                stickers.forEachIndexed { idx, st ->
                    val sel = st.id == selectedSticker.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) FxCyan.copy(alpha = 0.22f) else FxCard)
                            .border(1.dp, if (sel) FxCyan else FxBorder, RoundedCornerShape(8.dp))
                            .clickable { onSelectSticker(st.id) }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("sticker_layer_$idx")
                    ) {
                        Text(
                            text = "S${idx + 1}: ${st.customLabel.take(10)}",
                            color = if (sel) FxCyan else FxMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                StudioMiniBtn(Icons.Rounded.ArrowUpward, FxCyan, "Bring Forward", onBringForward)
                StudioMiniBtn(Icons.Rounded.ArrowDownward, FxMuted, "Send Backward", onSendBackward)
                StudioMiniBtn(Icons.Rounded.ContentCut, FxAmber, "Split Sticker", onSplitSticker)
                StudioMiniBtn(Icons.Rounded.ContentCopy, FxCyan, "Duplicate Sticker", onDuplicateSticker)
                StudioMiniBtn(
                    if (selectedSticker.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    if (selectedSticker.isLocked) FxAmber else FxMuted,
                    "Lock Sticker"
                ) { onUpdateSticker(null, "Lock Sticker") { it.copy(isLocked = !it.isLocked) } }
                StudioMiniBtn(
                    if (selectedSticker.isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    if (selectedSticker.isHidden) FxRose else FxMuted,
                    "Hide Sticker"
                ) { onUpdateSticker(null, "Hide Sticker") { it.copy(isHidden = !it.isHidden) } }
                StudioMiniBtn(Icons.Rounded.DeleteOutline, FxRose, "Delete Sticker", onDeleteSticker)
            }

            // Keyframe Tracking Diamond Row (Position, Scale, Rotation over time)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Motion Keyframes (${selectedSticker.keyframes.size}) • @${formatTimecode((playheadMs - selectedSticker.startTimeMs).coerceAtLeast(0L))}",
                    color = FxAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onAddStickerKeyframe,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(30.dp).testTag("sticker_add_kf_button")
                    ) {
                        Icon(Icons.Rounded.Diamond, contentDescription = null, tint = FxAmber, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("+ Keyframe", color = FxText, fontSize = 10.sp)
                    }
                    if (selectedSticker.keyframes.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onRemoveStickerKeyframe,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("Clear KF", color = FxRose, fontSize = 10.sp)
                        }
                    }
                }
            }

            // Flip H / V + Blend Mode
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedSticker.flipHorizontal,
                    onClick = { onUpdateSticker(null, "Flip H") { it.copy(flipHorizontal = !it.flipHorizontal) } },
                    label = { Text("Flip H", fontSize = 10.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(14.dp)) }
                )
                FilterChip(
                    selected = selectedSticker.flipVertical,
                    onClick = { onUpdateSticker(null, "Flip V") { it.copy(flipVertical = !it.flipVertical) } },
                    label = { Text("Flip V", fontSize = 10.sp) }
                )
                OverlayBlendMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedSticker.blendMode == mode,
                        onClick = { onUpdateSticker(null, "Sticker Blend ${mode.label}") { it.copy(blendMode = mode) } },
                        label = { Text(mode.label, fontSize = 10.sp) }
                    )
                }
            }

            FxSliderRow("Scale", "${(selectedSticker.scale * 100).roundToInt()}%", selectedSticker.scale, 0.2f..2.6f) { v ->
                onUpdateSticker("st_sc", "Sticker Scale") { it.copy(scale = v) }
            }
            FxSliderRow("Rotation", "${selectedSticker.rotationDegrees.roundToInt()}°", selectedSticker.rotationDegrees, -180f..180f) { v ->
                onUpdateSticker("st_rot", "Sticker Rotate") { it.copy(rotationDegrees = v) }
            }
            FxSliderRow("Opacity", "${(selectedSticker.opacity * 100).roundToInt()}%", selectedSticker.opacity, 0.1f..1f) { v ->
                onUpdateSticker("st_op", "Sticker Opacity") { it.copy(opacity = v) }
            }

            // In / Out / Loop Animations + Speed
            Text("Loop Animation", color = FxMuted, fontSize = 10.sp)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    StickerAnimPreset.NONE,
                    StickerAnimPreset.PULSE,
                    StickerAnimPreset.FLOAT,
                    StickerAnimPreset.WIGGLE,
                    StickerAnimPreset.SPIN,
                    StickerAnimPreset.BOUNCE
                ).forEach { anim ->
                    FilterChip(
                        selected = selectedSticker.loopAnimation == anim,
                        onClick = { onUpdateSticker(null, "Sticker Loop ${anim.label}") { it.copy(loopAnimation = anim) } },
                        label = { Text(anim.label, fontSize = 10.sp) }
                    )
                }
            }
            FxSliderRow("Anim Speed", "${String.format(Locale.US, "%.1fx", selectedSticker.animationSpeed)}", selectedSticker.animationSpeed, 0.4f..2.2f) { v ->
                onUpdateSticker("st_spd", "Sticker Anim Speed") { it.copy(animationSpeed = v) }
            }
            Text("Kinetic Motion Loop", color = FxMuted, fontSize = 10.sp)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                com.example.model.AnimatedStickerMotion.entries.forEach { motion ->
                    FilterChip(
                        selected = selectedSticker.animatedMotion == motion,
                        onClick = {
                            onUpdateSticker(null, "Sticker Motion ${motion.label}") {
                                it.copy(animatedMotion = motion)
                            }
                        },
                        label = { Text(motion.label, fontSize = 10.sp) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioMiniBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    desc: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(FxCard)
            .border(1.dp, FxBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun FxSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = FxMuted, fontSize = 11.sp)
            Text(valueText, color = FxCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = FxCyan,
                activeTrackColor = FxCyan,
                inactiveTrackColor = FxCard
            ),
            modifier = Modifier.height(26.dp)
        )
    }
}
