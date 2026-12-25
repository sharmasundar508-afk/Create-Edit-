package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.vault.MegaTextStyleCatalog
import com.example.model.vault.TextStylePreset
import com.example.model.vault.ThumbnailBgTemplate
import com.example.model.vault.ThumbnailCanvasFormat
import com.example.model.vault.ThumbnailMaterialCatalog
import com.example.model.vault.ThumbnailMaterialItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private sealed class ThumbLayer(
    open val id: String,
    open val xNorm: Float, // 0..1
    open val yNorm: Float, // 0..1
    open val scale: Float,
    open val rotationDeg: Float
) {
    data class TextLayer(
        override val id: String = UUID.randomUUID().toString(),
        val text: String,
        val style: TextStylePreset,
        val fontSizeRatio: Float = 0.095f,
        override val xNorm: Float = 0.5f,
        override val yNorm: Float = 0.48f,
        override val scale: Float = 1f,
        override val rotationDeg: Float = 0f
    ) : ThumbLayer(id, xNorm, yNorm, scale, rotationDeg)

    data class MaterialLayer(
        override val id: String = UUID.randomUUID().toString(),
        val item: ThumbnailMaterialItem,
        override val xNorm: Float = 0.5f,
        override val yNorm: Float = 0.5f,
        override val scale: Float = 1f,
        override val rotationDeg: Float = 0f
    ) : ThumbLayer(id, xNorm, yNorm, scale, rotationDeg)
}

private enum class ThumbStudioTab(val label: String) {
    TEMPLATES("Templates"),
    BACKGROUND("BG"),
    TEXT("Text"),
    ASSETS("Stickers"),
    LAYERS("Layers")
}

private val TsBg = Color(0xFFFFFFFF)
private val TsSurface = Color(0xFFF7F8FA)
private val TsCard = Color(0xFFF0F2F5)
private val TsBorder = Color(0xFFD9DEE5)
private val TsCyan = Color(0xFF00C4D8)
private val TsPink = Color(0xFFEC4899)
private val TsGold = Color(0xFFD97706)
private val TsGreen = Color(0xFF059669)
private val TsText = Color(0xFF111318)
private val TsMuted = Color(0xFF525866)

/**
 * Full Canva-style Thumbnail Studio for YouTube, Shorts, Reels & Instagram.
 * Features:
 * - 5 exact social aspect presets (YouTube 16:9, Shorts/Reels 9:16, IG 1:1, IG 4:5, YT Banner)
 * - 1,036,800+ lazy procedural materials across 108 categories
 * - 1,200+ distinct text design styles across 20 categories
 * - Zero-permission Photo Picker background + gradient studio presets
 * - Live drag-to-move, scale, rotation, layer reorder, duplicate & delete
 * - Real high-res PNG export saved directly into Android Gallery (MediaStore)
 */
@Composable
fun ThumbnailStudioScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeFormat by remember { mutableStateOf(ThumbnailCanvasFormat.YT_THUMBNAIL) }
    var activeTab by remember { mutableStateOf(ThumbStudioTab.TEMPLATES) }
    var bgTopHex by remember { mutableStateOf(0xFF041C2CL) }
    var bgBottomHex by remember { mutableStateOf(0xFF080312L) }
    var bgBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var bgVignette by remember { mutableStateOf(0.35f) }

    val defaultHeadlineStyle = remember { MegaTextStyleCatalog.allStyles.first() }
    val defaultSubStyle = remember { MegaTextStyleCatalog.allStyles.getOrNull(2) ?: defaultHeadlineStyle }
    val layers = remember {
        mutableStateListOf<ThumbLayer>(
            ThumbLayer.TextLayer(
                text = "4K PRO EDIT",
                style = defaultHeadlineStyle,
                fontSizeRatio = 0.115f,
                xNorm = 0.5f,
                yNorm = 0.42f
            ),
            ThumbLayer.TextLayer(
                text = "MADE EASY",
                style = defaultSubStyle,
                fontSizeRatio = 0.068f,
                xNorm = 0.5f,
                yNorm = 0.62f
            )
        )
    }
    var selectedLayerId by remember { mutableStateOf<String?>(layers.firstOrNull()?.id) }
    var exportBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { decodeScaledBgBitmap(context, uri) }
                if (bmp != null) {
                    // Drop reference without force-recycling so Compose frames and in-flight export never crash.
                    bgBitmap = bmp
                    statusIsError = false
                    statusMessage = "Background photo applied!"
                } else {
                    statusIsError = true
                    statusMessage = "Could not load selected image."
                }
            }
        }
    }

    val totalMaterialLabel = remember {
        NumberFormat.getNumberInstance(Locale.US).format(ThumbnailMaterialCatalog.totalCount)
    }

    fun applyTemplate(tpl: ThumbnailBgTemplate) {
        bgTopHex = tpl.colorTop
        bgBottomHex = tpl.colorBottom
        val resId = tpl.drawableResId
        if (resId != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) { decodeScaledResBitmap(context, resId, 1600) }
                bgBitmap = decoded
            }
        } else {
            bgBitmap = null
        }
        if (tpl.sampleHeadline.isNotBlank()) {
            val headStyle = MegaTextStyleCatalog.allStyles.firstOrNull {
                it.category.contains(tpl.category, ignoreCase = true)
            } ?: defaultHeadlineStyle
            val subStyle = defaultSubStyle.copy(fillHex = tpl.accentHex)
            layers.clear()
            val head = ThumbLayer.TextLayer(text = tpl.sampleHeadline, style = headStyle, fontSizeRatio = 0.11f, xNorm = 0.5f, yNorm = 0.42f)
            layers.add(head)
            if (tpl.sampleSubline.isNotBlank()) {
                val sub = ThumbLayer.TextLayer(text = tpl.sampleSubline, style = subStyle, fontSizeRatio = 0.068f, xNorm = 0.5f, yNorm = 0.63f)
                layers.add(sub)
            }
            selectedLayerId = head.id
        }
        statusIsError = false
        statusMessage = "Applied ${tpl.name}"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TsBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("thumb_studio_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home", tint = TsText)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Thumbnail Studio",
                    color = TsText,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${activeFormat.shortLabel} • ${activeFormat.widthPx}×${activeFormat.heightPx}",
                    color = TsCyan,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = {
                    if (exportBusy) return@Button
                    exportBusy = true
                    statusMessage = null
                    val snapshot = layers.toList()
                    val fmt = activeFormat
                    val top = bgTopHex
                    val bot = bgBottomHex
                    val bg = bgBitmap
                    val vig = bgVignette
                    scope.launch {
                        val uri = withContext(Dispatchers.IO) {
                            renderAndSaveThumbnailPng(context, fmt, top, bot, bg, vig, snapshot)
                        }
                        exportBusy = false
                        if (uri != null) {
                            statusIsError = false
                            statusMessage = "Saved ${fmt.shortLabel} PNG to Gallery!"
                        } else {
                            statusIsError = true
                            statusMessage = "Export failed — please try again."
                        }
                    }
                },
                enabled = !exportBusy,
                colors = ButtonDefaults.buttonColors(containerColor = TsCyan, contentColor = Color(0xFF041016)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("thumb_studio_export_button")
            ) {
                if (exportBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF041016))
                } else {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save HD", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Format Switcher Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ThumbnailCanvasFormat.entries.forEach { fmt ->
                val active = fmt == activeFormat
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) TsCyan.copy(alpha = 0.22f) else TsSurface)
                        .border(1.dp, if (active) TsCyan else TsBorder, RoundedCornerShape(10.dp))
                        .clickable { activeFormat = fmt }
                        .padding(horizontal = 12.dp)
                        .testTag("thumb_format_${fmt.id}")
                ) {
                    Text(
                        text = "${fmt.label} (${fmt.shortLabel})",
                        color = if (active) TsCyan else TsText,
                        fontSize = 10.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Status Feedback Pill (Success / Error aware)
        AnimatedVisibility(visible = statusMessage != null, enter = fadeIn(), exit = fadeOut()) {
            val pillAccent = if (statusIsError) Color(0xFFEF4444) else TsGreen
            val pillText = if (statusIsError) Color(0xFFFECACA) else Color(0xFFD1FAE5)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(pillAccent.copy(alpha = 0.16f))
                    .border(1.dp, pillAccent.copy(alpha = 0.48f), RoundedCornerShape(9.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("thumb_status_pill")
            ) {
                Icon(
                    imageVector = if (statusIsError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = pillAccent,
                    modifier = Modifier.size(15.dp)
                )
                Text(statusMessage.orEmpty(), color = pillText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            }
        }

        // Interactive Design Canvas
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.46f)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .aspectRatio(activeFormat.aspectRatio)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.5.dp, TsBorder, RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(bgTopHex), Color(bgBottomHex)))
                    )
            ) {
                val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                val activeBg = bgBitmap
                if (activeBg != null && !activeBg.isRecycled) {
                    Image(
                        bitmap = activeBg.asImageBitmap(),
                        contentDescription = "Thumbnail background image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Atmospheric Vignette
                if (bgVignette > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = bgVignette.coerceIn(0f, 0.8f)))
                                )
                            )
                    )
                }

                // Render draggable layers
                layers.forEachIndexed { idx, layer ->
                    val isSelected = layer.id == selectedLayerId
                    val offsetX = ((layer.xNorm - 0.5f) * canvasW).roundToInt()
                    val offsetY = ((layer.yNorm - 0.5f) * canvasH).roundToInt()
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset { IntOffset(offsetX, offsetY) }
                            .graphicsLayer {
                                scaleX = layer.scale
                                scaleY = layer.scale
                                rotationZ = layer.rotationDeg
                            }
                            .pointerInput(layer.id, canvasW, canvasH) {
                                detectDragGestures(
                                    onDragStart = { selectedLayerId = layer.id },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        val i = layers.indexOfFirst { it.id == layer.id }
                                        if (i >= 0) {
                                            val cur = layers[i]
                                            val nx = (cur.xNorm + drag.x / canvasW).coerceIn(0.05f, 0.95f)
                                            val ny = (cur.yNorm + drag.y / canvasH).coerceIn(0.05f, 0.95f)
                                            layers[i] = when (cur) {
                                                is ThumbLayer.TextLayer -> cur.copy(xNorm = nx, yNorm = ny)
                                                is ThumbLayer.MaterialLayer -> cur.copy(xNorm = nx, yNorm = ny)
                                            }
                                        }
                                    }
                                )
                            }
                            .clickable { selectedLayerId = layer.id }
                            .then(
                                if (isSelected) {
                                    Modifier.border(1.2.dp, TsCyan, RoundedCornerShape(6.dp))
                                } else Modifier
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        when (layer) {
                            is ThumbLayer.TextLayer -> {
                                val st = layer.style
                                val displayStr = if (st.allCaps) layer.text.uppercase(Locale.US) else layer.text
                                val density = LocalDensity.current
                                val scaledSp = with(density) { (canvasH * layer.fontSizeRatio).coerceIn(18f, canvasH * 0.24f).toSp() }
                                val textColor = if (st.fillHex == 0x00FFFFFFL) Color(st.strokeHex) else Color(st.fillHex)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (st.bgHex != null) Color(st.bgHex) else Color.Transparent)
                                        .then(
                                            if (st.fillHex == 0x00FFFFFFL) {
                                                Modifier.border(1.dp, Color(st.strokeHex).copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                            } else Modifier
                                        )
                                        .padding(horizontal = if (st.bgHex != null) 10.dp else 4.dp, vertical = if (st.bgHex != null) 4.dp else 1.dp)
                                ) {
                                    Text(
                                        text = displayStr,
                                        color = textColor,
                                        fontSize = scaledSp,
                                        fontWeight = if (st.bold) FontWeight.Black else FontWeight.Medium,
                                        fontStyle = if (st.italic) FontStyle.Italic else FontStyle.Normal,
                                        letterSpacing = st.letterSpacingSp.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                }
                            }
                            is ThumbLayer.MaterialLayer -> {
                                val it = layer.item
                                val cA = Color(it.colorA)
                                val cB = Color(it.colorB)
                                val shape = when (it.frameStyleId) {
                                    1, 9 -> CircleShape
                                    else -> RoundedCornerShape(10.dp)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(shape)
                                        .background(
                                            when (it.frameStyleId) {
                                                0 -> SolidColor(Color.Transparent)
                                                6 -> SolidColor(Color.White)
                                                else -> Brush.linearGradient(listOf(cA.copy(alpha = 0.9f), cB.copy(alpha = 0.92f)))
                                            }
                                        )
                                        .border(
                                            width = if (it.frameStyleId == 0) 0.dp else 1.5.dp,
                                            color = if (it.frameStyleId == 0) Color.Transparent else cA,
                                            shape = shape
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(it.glyph, fontSize = 22.sp)
                                    if (it.frameStyleId != 0) {
                                        Text(
                                            text = it.label.substringBefore(" "),
                                            color = if (it.frameStyleId == 6) Color(0xFF041016) else Color(it.textColor),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active Tool Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.42f)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                .background(TsSurface)
                .border(0.8.dp, TsBorder, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (activeTab) {
                ThumbStudioTab.TEMPLATES -> TemplatesBrowserTab(onApplyTemplate = ::applyTemplate)
                ThumbStudioTab.BACKGROUND -> BackgroundDesignerTab(
                    bgTopHex = bgTopHex,
                    bgBottomHex = bgBottomHex,
                    vignette = bgVignette,
                    onPickPhoto = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onClearPhoto = {
                        bgBitmap = null
                        statusIsError = false
                        statusMessage = "Background photo cleared."
                    },
                    onSelectBackground = { tpl ->
                        bgTopHex = tpl.colorTop
                        bgBottomHex = tpl.colorBottom
                        val resId = tpl.drawableResId
                        if (resId != null) {
                            scope.launch {
                                bgBitmap = withContext(Dispatchers.IO) { decodeScaledResBitmap(context, resId, 1600) }
                            }
                        } else {
                            bgBitmap = null
                        }
                    },
                    onVignetteChange = { bgVignette = it }
                )
                ThumbStudioTab.TEXT -> TextStylesDesignerTab(
                    selectedLayer = layers.firstOrNull { it.id == selectedLayerId } as? ThumbLayer.TextLayer,
                    onAddText = { txt, style ->
                        val nl = ThumbLayer.TextLayer(text = txt, style = style, yNorm = 0.5f)
                        layers.add(nl)
                        selectedLayerId = nl.id
                    },
                    onUpdateSelectedText = { txt, style ->
                        val i = layers.indexOfFirst { it.id == selectedLayerId }
                        if (i >= 0 && layers[i] is ThumbLayer.TextLayer) {
                            val cur = layers[i] as ThumbLayer.TextLayer
                            layers[i] = cur.copy(text = txt ?: cur.text, style = style ?: cur.style)
                        }
                    }
                )
                ThumbStudioTab.ASSETS -> MillionMaterialsVaultTab(
                    totalMaterialLabel = totalMaterialLabel,
                    onAddMaterial = { item ->
                        val nl = ThumbLayer.MaterialLayer(item = item, yNorm = 0.5f)
                        layers.add(nl)
                        selectedLayerId = nl.id
                        statusIsError = false
                        statusMessage = "Added ${item.glyph} ${item.label}"
                    }
                )
                ThumbStudioTab.LAYERS -> LayersInspectorTab(
                    layers = layers,
                    selectedId = selectedLayerId,
                    onSelect = { selectedLayerId = it },
                    onUpdateScale = { id, s ->
                        val i = layers.indexOfFirst { it.id == id }
                        if (i >= 0) {
                            val c = layers[i]
                            layers[i] = when (c) {
                                is ThumbLayer.TextLayer -> c.copy(scale = s)
                                is ThumbLayer.MaterialLayer -> c.copy(scale = s)
                            }
                        }
                    },
                    onUpdateRotation = { id, r ->
                        val i = layers.indexOfFirst { it.id == id }
                        if (i >= 0) {
                            val c = layers[i]
                            layers[i] = when (c) {
                                is ThumbLayer.TextLayer -> c.copy(rotationDeg = r)
                                is ThumbLayer.MaterialLayer -> c.copy(rotationDeg = r)
                            }
                        }
                    },
                    onMoveUp = { id ->
                        val i = layers.indexOfFirst { it.id == id }
                        if (i in 0 until layers.lastIndex) {
                            val tmp = layers[i]
                            layers[i] = layers[i + 1]
                            layers[i + 1] = tmp
                        }
                    },
                    onMoveDown = { id ->
                        val i = layers.indexOfFirst { it.id == id }
                        if (i > 0) {
                            val tmp = layers[i]
                            layers[i] = layers[i - 1]
                            layers[i - 1] = tmp
                        }
                    },
                    onDuplicate = { id ->
                        val c = layers.firstOrNull { it.id == id } ?: return@LayersInspectorTab
                        val copy = when (c) {
                            is ThumbLayer.TextLayer -> c.copy(id = UUID.randomUUID().toString(), yNorm = (c.yNorm + 0.08f).coerceAtMost(0.92f))
                            is ThumbLayer.MaterialLayer -> c.copy(id = UUID.randomUUID().toString(), xNorm = (c.xNorm + 0.08f).coerceAtMost(0.92f))
                        }
                        layers.add(copy)
                        selectedLayerId = copy.id
                    },
                    onDelete = { id ->
                        layers.removeAll { it.id == id }
                        selectedLayerId = layers.lastOrNull()?.id
                    }
                )
            }
        }

        // Bottom Studio Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF7F8FA))
                .border(0.6.dp, TsBorder)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ThumbStudioTab.entries.forEach { tab ->
                val active = tab == activeTab
                val icon = when (tab) {
                    ThumbStudioTab.TEMPLATES -> Icons.Filled.AutoAwesome
                    ThumbStudioTab.BACKGROUND -> Icons.Filled.Image
                    ThumbStudioTab.TEXT -> Icons.Filled.TextFields
                    ThumbStudioTab.ASSETS -> Icons.Filled.Palette
                    ThumbStudioTab.LAYERS -> Icons.Filled.Layers
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { activeTab = tab }
                        .testTag("thumb_tab_${tab.name.lowercase(Locale.US)}")
                ) {
                    Icon(icon, contentDescription = tab.label, tint = if (active) TsCyan else TsMuted, modifier = Modifier.size(20.dp))
                    Text(
                        text = tab.label,
                        color = if (active) TsCyan else TsMuted,
                        fontSize = 9.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplatesBrowserTab(onApplyTemplate: (ThumbnailBgTemplate) -> Unit) {
    var selectedCat by remember { mutableStateOf("All") }
    val filtered = remember(selectedCat) {
        if (selectedCat == "All") ThumbnailMaterialCatalog.backgrounds
        else ThumbnailMaterialCatalog.backgrounds.filter { it.category.equals(selectedCat, ignoreCase = true) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ThumbnailMaterialCatalog.backgroundCategories.forEach { cat ->
                val active = selectedCat == cat
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) TsCyan else TsCard)
                        .border(0.8.dp, if (active) TsCyan else TsBorder, RoundedCornerShape(8.dp))
                        .clickable { selectedCat = cat }
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = cat,
                        color = if (active) Color(0xFF0A0A0C) else TsText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        LazyHorizontalGrid(
            rows = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { tpl ->
                Box(
                    modifier = Modifier
                        .width(126.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(Color(tpl.colorTop), Color(tpl.colorBottom))))
                        .border(1.dp, TsBorder, RoundedCornerShape(12.dp))
                        .clickable { onApplyTemplate(tpl) }
                        .testTag("thumb_tpl_${tpl.id}")
                ) {
                    if (tpl.drawableResId != null) {
                        Image(
                            painter = androidx.compose.ui.res.painterResource(id = tpl.drawableResId),
                            contentDescription = tpl.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC0A0A0C))))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = tpl.name,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundDesignerTab(
    bgTopHex: Long,
    bgBottomHex: Long,
    vignette: Float,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onSelectBackground: (ThumbnailBgTemplate) -> Unit,
    onVignetteChange: (Float) -> Unit
) {
    var selectedCat by remember { mutableStateOf("All") }
    val filtered = remember(selectedCat) {
        if (selectedCat == "All") ThumbnailMaterialCatalog.backgrounds
        else ThumbnailMaterialCatalog.backgrounds.filter { it.category.equals(selectedCat, ignoreCase = true) }
    }
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onPickPhoto,
                colors = ButtonDefaults.buttonColors(containerColor = TsCyan, contentColor = Color(0xFF0A0A0C)),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("thumb_bg_pick_photo")
            ) {
                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Gallery Photo", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }
            OutlinedButton(
                onClick = onClearPhoto,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Reset BG", color = TsText, fontSize = 11.5.sp)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ThumbnailMaterialCatalog.backgroundCategories.forEach { cat ->
                val active = selectedCat == cat
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) TsCyan else TsCard)
                        .clickable { selectedCat = cat }
                        .padding(horizontal = 10.dp)
                ) {
                    Text(cat, color = if (active) Color(0xFF0A0A0C) else TsText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { "grad_${it.id}" }) { tpl ->
                val active = bgTopHex == tpl.colorTop && bgBottomHex == tpl.colorBottom
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(Color(tpl.colorTop), Color(tpl.colorBottom))))
                        .border(if (active) 2.dp else 1.dp, if (active) TsCyan else TsBorder, RoundedCornerShape(12.dp))
                        .clickable { onSelectBackground(tpl) }
                ) {
                    if (tpl.drawableResId != null) {
                        Image(
                            painter = androidx.compose.ui.res.painterResource(id = tpl.drawableResId),
                            contentDescription = tpl.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
        Text("Focus Vignette: ${(vignette * 100).roundToInt()}%", color = TsMuted, fontSize = 11.sp)
        Slider(
            value = vignette,
            onValueChange = onVignetteChange,
            valueRange = 0f..0.8f,
            colors = SliderDefaults.colors(thumbColor = TsCyan, activeTrackColor = TsCyan)
        )
    }
}

@Composable
private fun TextStylesDesignerTab(
    selectedLayer: ThumbLayer.TextLayer?,
    onAddText: (String, TextStylePreset) -> Unit,
    onUpdateSelectedText: (String?, TextStylePreset?) -> Unit
) {
    var draftText by remember(selectedLayer?.id) { mutableStateOf(selectedLayer?.text ?: "BIG NEWS!") }
    var selectedCat by remember { mutableStateOf("All") }
    var query by remember { mutableStateOf("") }

    val visibleStyles = remember(selectedCat, query) {
        MegaTextStyleCatalog.filter(selectedCat, query)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = draftText,
                onValueChange = {
                    draftText = it
                    if (selectedLayer != null) onUpdateSelectedText(it, null)
                },
                placeholder = { Text("Enter headline...", color = TsMuted, fontSize = 11.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = TsCard,
                    unfocusedContainerColor = TsCard,
                    focusedBorderColor = TsCyan,
                    unfocusedBorderColor = TsBorder,
                    focusedTextColor = TsText,
                    unfocusedTextColor = TsText
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            )
            Button(
                onClick = { onAddText(draftText.ifBlank { "HEADLINE" }, visibleStyles.firstOrNull() ?: MegaTextStyleCatalog.allStyles.first()) },
                colors = ButtonDefaults.buttonColors(containerColor = TsPink, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).testTag("thumb_add_text_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Add", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MegaTextStyleCatalog.categories.forEach { cat ->
                val active = cat == selectedCat && query.isBlank()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) TsCyan else TsCard)
                        .clickable {
                            query = ""
                            selectedCat = cat
                        }
                        .padding(horizontal = 10.dp)
                ) {
                    Text(cat, color = if (active) Color(0xFF041016) else TsText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text("${MegaTextStyleCatalog.totalCount} Text Styles (${selectedCat})", color = TsMuted, fontSize = 10.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visibleStyles, key = { it.id }) { st ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(104.dp)
                        .height(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (st.bgHex != null) Color(st.bgHex) else TsCard)
                        .border(1.dp, TsBorder, RoundedCornerShape(10.dp))
                        .clickable {
                            if (selectedLayer != null) onUpdateSelectedText(null, st) else onAddText(draftText.ifBlank { "PRO EDIT" }, st)
                        }
                        .padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = if (st.allCaps) "STYLE" else "Style",
                        color = if (st.fillHex == 0x00FFFFFFL) Color(st.strokeHex) else Color(st.fillHex),
                        fontSize = 14.sp,
                        fontWeight = if (st.bold) FontWeight.Black else FontWeight.Medium,
                        fontStyle = if (st.italic) FontStyle.Italic else FontStyle.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MillionMaterialsVaultTab(
    totalMaterialLabel: String,
    onAddMaterial: (ThumbnailMaterialItem) -> Unit
) {
    var selectedCatId by remember { mutableStateOf(ThumbnailMaterialCatalog.categories.first().id) }
    var selectedFrameId by remember { mutableStateOf<Int?>(null) }
    var query by remember { mutableStateOf("") }

    val itemsList = remember(selectedCatId, selectedFrameId, query) {
        if (query.isNotBlank()) ThumbnailMaterialCatalog.search(query, limit = 200)
        else ThumbnailMaterialCatalog.itemsFor(selectedCatId, frameStyleId = selectedFrameId)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search stickers & elements...", color = TsMuted, fontSize = 11.sp) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TsCyan, modifier = Modifier.size(16.dp)) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TsMuted, modifier = Modifier.size(16.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TsCard,
                unfocusedContainerColor = TsCard,
                focusedBorderColor = TsCyan,
                unfocusedBorderColor = TsBorder,
                focusedTextColor = TsText,
                unfocusedTextColor = TsText
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("thumb_assets_search")
        )
        if (query.isBlank()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item(key = "frame_all") {
                    val active = selectedFrameId == null
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) TsPink.copy(alpha = 0.25f) else TsCard)
                            .border(1.dp, if (active) TsPink else TsBorder, RoundedCornerShape(8.dp))
                            .clickable { selectedFrameId = null }
                            .padding(horizontal = 9.dp)
                    ) {
                        Text("All Frames", color = if (active) TsPink else TsText, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                items(ThumbnailMaterialCatalog.frameStyles, key = { it.id }) { fr ->
                    val active = selectedFrameId == fr.id
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) TsPink.copy(alpha = 0.25f) else TsCard)
                            .border(1.dp, if (active) TsPink else TsBorder, RoundedCornerShape(8.dp))
                            .clickable { selectedFrameId = fr.id }
                            .padding(horizontal = 9.dp)
                    ) {
                        Text(fr.name, color = if (active) TsPink else TsText, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (query.isBlank()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ThumbnailMaterialCatalog.categories, key = { it.id }) { cat ->
                    val active = cat.id == selectedCatId
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) Color(cat.accentHex) else TsCard)
                            .clickable { selectedCatId = cat.id }
                            .padding(horizontal = 10.dp)
                    ) {
                        Text("${cat.iconGlyph} ${cat.label}", color = if (active) Color(0xFF041016) else TsText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        LazyHorizontalGrid(
            rows = GridCells.Fixed(2),
            modifier = Modifier.fillMaxWidth().height(126.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(itemsList, key = { it.id }) { item ->
                val cA = Color(item.colorA)
                val cB = Color(item.colorB)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .width(74.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(cA.copy(alpha = 0.25f), cB.copy(alpha = 0.85f))))
                        .border(1.dp, cA.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .clickable { onAddMaterial(item) }
                        .padding(4.dp)
                ) {
                    Text(item.glyph, fontSize = 20.sp)
                    Text(item.label, color = TsText, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun LayersInspectorTab(
    layers: List<ThumbLayer>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onUpdateScale: (String, Float) -> Unit,
    onUpdateRotation: (String, Float) -> Unit,
    onMoveUp: (String) -> Unit,
    onMoveDown: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val active = layers.firstOrNull { it.id == selectedId }
    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (active != null) {
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { onMoveUp(active.id) }) { Icon(Icons.Filled.ArrowUpward, "Bring forward", tint = TsCyan) }
                IconButton(onClick = { onMoveDown(active.id) }) { Icon(Icons.Filled.ArrowDownward, "Send backward", tint = TsCyan) }
                IconButton(onClick = { onDuplicate(active.id) }) { Icon(Icons.Filled.ContentCopy, "Duplicate layer", tint = TsGold) }
                IconButton(onClick = { onDelete(active.id) }) { Icon(Icons.Filled.Delete, "Delete layer", tint = Color(0xFFEF4444)) }
            }
            Text("Scale: ${(active.scale * 100).roundToInt()}%  •  Rotate: ${active.rotationDeg.roundToInt()}°", color = TsMuted, fontSize = 10.sp)
            Slider(
                value = active.scale,
                onValueChange = { onUpdateScale(active.id, it) },
                valueRange = 0.4f..2.6f,
                colors = SliderDefaults.colors(thumbColor = TsCyan, activeTrackColor = TsCyan)
            )
            Slider(
                value = active.rotationDeg,
                onValueChange = { onUpdateRotation(active.id, it) },
                valueRange = -45f..45f,
                colors = SliderDefaults.colors(thumbColor = TsPink, activeTrackColor = TsPink)
            )
        }
        layers.reversed().forEach { l ->
            val sel = l.id == selectedId
            val title = when (l) {
                is ThumbLayer.TextLayer -> "T  ${l.text.take(22)}"
                is ThumbLayer.MaterialLayer -> "${l.item.glyph}  ${l.item.label}"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (sel) TsCyan.copy(alpha = 0.18f) else TsCard)
                    .border(1.dp, if (sel) TsCyan else TsBorder, RoundedCornerShape(9.dp))
                    .clickable { onSelect(l.id) }
                    .padding(horizontal = 12.dp)
            ) {
                Text(title, color = TsText, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun decodeScaledBgBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
    var sample = 1
    while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        ?: return@runCatching null
    val rotationDeg = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    }.getOrDefault(0f)
    if (rotationDeg == 0f) {
        raw
    } else {
        val matrix = Matrix().apply { postRotate(rotationDeg) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        rotated
    }
}.getOrNull()

private fun decodeScaledResBitmap(context: Context, resId: Int, maxDimPx: Int): Bitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(context.resources, resId, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) null
    else {
        var sample = 1
        while (bounds.outWidth / sample > maxDimPx || bounds.outHeight / sample > maxDimPx) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeResource(context.resources, resId, opts)
    }
} catch (_: Throwable) {
    null
}

private fun renderAndSaveThumbnailPng(
    context: Context,
    format: ThumbnailCanvasFormat,
    bgTopHex: Long,
    bgBottomHex: Long,
    bgBitmap: Bitmap?,
    vignette: Float,
    layers: List<ThumbLayer>
): Uri? {
    val out = try {
        Bitmap.createBitmap(format.widthPx, format.heightPx, Bitmap.Config.ARGB_8888)
    } catch (_: Throwable) {
        try {
            Bitmap.createBitmap((format.widthPx * 3) / 4, (format.heightPx * 3) / 4, Bitmap.Config.ARGB_8888)
        } catch (_: Throwable) {
            null
        }
    } ?: return null
    val w = out.width
    val h = out.height
    val resolver = context.contentResolver
    var insertedUri: Uri? = null
    return try {
        val canvas = Canvas(out)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), bgTopHex.toInt(), bgBottomHex.toInt(), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        if (bgBitmap != null && !bgBitmap.isRecycled) {
            val srcRatio = bgBitmap.width.toFloat() / bgBitmap.height.toFloat().coerceAtLeast(1f)
            val dstRatio = w.toFloat() / h.toFloat()
            val drawRect = if (srcRatio > dstRatio) {
                val drawW = h * srcRatio
                val left = (w - drawW) * 0.5f
                RectF(left, 0f, left + drawW, h.toFloat())
            } else {
                val drawH = w / srcRatio
                val top = (h - drawH) * 0.5f
                RectF(0f, top, w.toFloat(), top + drawH)
            }
            canvas.drawBitmap(bgBitmap, null, drawRect, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        // Radial vignette matching live preview
        if (vignette > 0.01f) {
            val vigAlpha = (vignette.coerceIn(0f, 0.8f) * 255f).toInt()
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w * 0.5f,
                    h * 0.5f,
                    maxOf(w, h) * 0.65f,
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.argb(vigAlpha, 0, 0, 0),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vigPaint)
        }

        layers.forEach { layer ->
            canvas.save()
            canvas.translate(layer.xNorm * w, layer.yNorm * h)
            canvas.rotate(layer.rotationDeg)
            canvas.scale(layer.scale, layer.scale)
            when (layer) {
                is ThumbLayer.TextLayer -> {
                    val st = layer.style
                    val str = if (st.allCaps) layer.text.uppercase(Locale.US) else layer.text
                    val textSizePx = (h * layer.fontSizeRatio).coerceIn(28f, h * 0.24f)
                    val baseTypeface = Typeface.create(
                        Typeface.SANS_SERIF,
                        when {
                            st.bold && st.italic -> Typeface.BOLD_ITALIC
                            st.bold -> Typeface.BOLD
                            st.italic -> Typeface.ITALIC
                            else -> Typeface.NORMAL
                        }
                    )
                    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = textSizePx
                        textAlign = Paint.Align.CENTER
                        typeface = baseTypeface
                        letterSpacing = (st.letterSpacingSp / 16f).coerceIn(-0.05f, 0.4f)
                        color = if (st.fillHex == 0x00FFFFFFL) st.strokeHex.toInt() else st.fillHex.toInt()
                        setShadowLayer(st.glowRadius.coerceAtLeast(4f), 0f, 4f, st.shadowHex.toInt())
                    }
                    val tw = fillPaint.measureText(str)
                    val fm = fillPaint.fontMetrics
                    val baseY = -(fm.ascent + fm.descent) * 0.5f
                    if (st.bgHex != null) {
                        val padX = textSizePx * 0.35f
                        val padY = textSizePx * 0.2f
                        val rect = RectF(-tw * 0.5f - padX, -textSizePx * 0.5f - padY, tw * 0.5f + padX, textSizePx * 0.5f + padY)
                        canvas.drawRoundRect(rect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = st.bgHex.toInt() })
                    }
                    if (st.strokeWidth > 0f) {
                        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            textSize = textSizePx
                            textAlign = Paint.Align.CENTER
                            typeface = baseTypeface
                            letterSpacing = fillPaint.letterSpacing
                            style = Paint.Style.STROKE
                            strokeJoin = Paint.Join.ROUND
                            strokeWidth = st.strokeWidth * (h / 720f)
                            color = st.strokeHex.toInt()
                        }
                        canvas.drawText(str, 0f, baseY, strokePaint)
                    }
                    canvas.drawText(str, 0f, baseY, fillPaint)
                }
                is ThumbLayer.MaterialLayer -> {
                    val it = layer.item
                    val badgeH = h * 0.115f
                    val shortWord = it.label.substringBefore(" ")
                    val glyphSize = badgeH * 0.58f
                    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = badgeH * 0.36f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        color = if (it.frameStyleId == 6) android.graphics.Color.rgb(4, 16, 22) else it.textColor.toInt()
                    }
                    val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = glyphSize
                        textAlign = Paint.Align.LEFT
                        color = android.graphics.Color.WHITE
                    }
                    val gW = glyphPaint.measureText(it.glyph)
                    val lW = if (it.frameStyleId != 0) labelPaint.measureText(shortWord) else 0f
                    val gap = if (it.frameStyleId != 0) badgeH * 0.16f else 0f
                    val padX = badgeH * 0.28f
                    val totalW = gW + gap + lW + padX * 2f
                    val pill = RectF(-totalW * 0.5f, -badgeH * 0.5f, totalW * 0.5f, badgeH * 0.5f)
                    val radius = if (it.frameStyleId == 1 || it.frameStyleId == 9) badgeH * 0.5f else badgeH * 0.26f

                    if (it.frameStyleId != 0) {
                        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            if (it.frameStyleId == 6) {
                                color = android.graphics.Color.WHITE
                            } else {
                                shader = LinearGradient(pill.left, pill.top, pill.right, pill.bottom, it.colorA.toInt(), it.colorB.toInt(), Shader.TileMode.CLAMP)
                            }
                        }
                        canvas.drawRoundRect(pill, radius, radius, fillPaint)
                        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = (h / 720f) * 3f
                            color = it.colorA.toInt()
                        }
                        canvas.drawRoundRect(pill, radius, radius, borderPaint)
                    }
                    val startX = pill.left + padX
                    val gFm = glyphPaint.fontMetrics
                    canvas.drawText(it.glyph, startX, -(gFm.ascent + gFm.descent) * 0.5f, glyphPaint)
                    if (it.frameStyleId != 0) {
                        val lFm = labelPaint.fontMetrics
                        canvas.drawText(shortWord, startX + gW + gap, -(lFm.ascent + lFm.descent) * 0.5f, labelPaint)
                    }
                }
            }
            canvas.restore()
        }

        val fileName = "CreateEdit_${format.id}_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CreateEdit")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        insertedUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        val stream = resolver.openOutputStream(insertedUri) ?: throw IllegalStateException("OutputStream unavailable")
        stream.use { out.compress(Bitmap.CompressFormat.PNG, 96, it) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(insertedUri, values, null, null)
        }
        insertedUri
    } catch (_: Exception) {
        if (insertedUri != null) {
            runCatching { resolver.delete(insertedUri, null, null) }
        }
        null
    } finally {
        if (!out.isRecycled) out.recycle()
    }
}
