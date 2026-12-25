package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.Transform3DEngine
import com.example.model.Assistants3DState
import com.example.model.BuiltIn3DProp
import com.example.model.Camera3DConfig
import com.example.model.CameraOrbitPath
import com.example.model.CubicBezierEasing
import com.example.model.GizmoMode
import com.example.model.Material3DStyle
import com.example.model.NullObjectLayer
import com.example.model.Obj3DLayerItem
import com.example.model.PreviewQualityMode
import com.example.model.Transform3DConfig
import com.example.ui.theme.AmberSpeed
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RoseTrim
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletEffect
import java.util.Locale
import kotlin.math.roundToInt

private enum class Studio3DTab(val label: String) {
    TRANSFORM("3D Transform"),
    MODELS_3D("3D Models & OBJ"),
    CAMERA("Camera & DoF"),
    ASSISTANTS("Assistants"),
    PARENTING("Parent / Null"),
    KEYFRAMES("Keyframes & Curve")
}

/**
 * Modular Alight Motion-style 3D Editing & Assistants Inspector Panel.
 * Works seamlessly on the active Video/Image Clip OR selected Text Layer,
 * plus manages Null Objects, Shared 3D Camera + DoF Rack Focus, and Viewport Assistants.
 */
@Composable
fun Transform3DInspectorPanel(
    targetLabel: String,
    targetLayerId: String?,
    config: Transform3DConfig,
    assistants: Assistants3DState,
    nullObjects: List<NullObjectLayer>,
    parentCandidates: List<Pair<String, String>>,
    hasKeyframeAtPlayhead: Boolean,
    onUpdateTransform3D: ((Transform3DConfig) -> Transform3DConfig) -> Unit,
    onResetTransform3D: () -> Unit,
    onUpdateAssistants: ((Assistants3DState) -> Assistants3DState) -> Unit,
    onAddNullObject: () -> Unit,
    onUpdateNullObject: (String, (Transform3DConfig) -> Transform3DConfig) -> Unit,
    onDeleteNullObject: (String) -> Unit,
    onToggle3DKeyframe: () -> Unit,
    onClear3DKeyframes: () -> Unit,
    camera3D: Camera3DConfig = Camera3DConfig(),
    onUpdateCamera3D: ((Camera3DConfig) -> Camera3DConfig) -> Unit = {},
    playheadMs: Long = 0L,
    onUpsertCamera3DKeyframe: () -> Unit = {},
    onDeleteCamera3DKeyframe: () -> Unit = {},
    onClearCamera3DKeyframes: () -> Unit = {},
    models3D: List<Obj3DLayerItem> = emptyList(),
    selectedModel3DId: String? = null,
    onSelectModel3D: (String?) -> Unit = {},
    onAddBuiltIn3DProp: (BuiltIn3DProp) -> Unit = {},
    onPickObjModel: () -> Unit = {},
    onUpdateModel3D: (String, (Obj3DLayerItem) -> Obj3DLayerItem) -> Unit = { _, _ -> },
    onDeleteModel3D: (String) -> Unit = {}
) {
    var activeTab by remember { mutableStateOf(Studio3DTab.TRANSFORM) }
    var editingNullId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 315.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Master 3D Layer Toggle + Target Badge + Reset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.ViewInAr, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(18.dp))
                Column {
                    Text(
                        text = "3D Layer • $targetLabel",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (config.enabled) "Perspective 3D Active" else "Enable 3D position, rotation & FOV",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (config.enabled) {
                    OutlinedButton(
                        onClick = onResetTransform3D,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp).testTag("transform_3d_reset")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset 3D", modifier = Modifier.size(13.dp))
                    }
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = { enabled -> onUpdateTransform3D { it.copy(enabled = enabled) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = ElectricBlue),
                    modifier = Modifier.testTag("transform_3d_toggle")
                )
            }
        }

        // Sub-tab bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Studio3DTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("studio_3d_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (activeTab) {
            Studio3DTab.TRANSFORM -> {
                Studio3DSlider("Position X", String.format(Locale.US, "%.2f", config.posX), config.posX, -1.5f..1.5f) { v ->
                    onUpdateTransform3D { it.copy(enabled = true, posX = v) }
                }
                Studio3DSlider("Position Y", String.format(Locale.US, "%.2f", config.posY), config.posY, -1.5f..1.5f) { v ->
                    onUpdateTransform3D { it.copy(enabled = true, posY = v) }
                }
                Studio3DSlider("Position Z (Depth)", String.format(Locale.US, "%.2f", config.posZ), config.posZ, -2.0f..1.1f) { v ->
                    onUpdateTransform3D { it.copy(enabled = true, posZ = v) }
                }
                Studio3DSlider("Rotation X (Pitch)", "${config.rotX.roundToInt()}°", config.rotX, -180f..180f) { v ->
                    onUpdateTransform3D { it.copy(enabled = true, rotX = v) }
                }
                Studio3DSlider("Rotation Y (Yaw)", "${config.rotY.roundToInt()}°", config.rotY, -180f..180f) { v ->
                    onUpdateTransform3D { it.copy(enabled = true, rotY = v) }
                }
                Studio3DSlider("Rotation Z (Roll)", "${config.rotZ.roundToInt()}°", config.rotZ, -180f..180f) { v ->
                    onUpdateTransform3D { it.copy(enabled = true, rotZ = v) }
                }
                Studio3DSlider("Scale X", "${(config.scaleX * 100).roundToInt()}%", config.scaleX, 0.15f..3.0f) { v ->
                    onUpdateTransform3D { it.copy(enabled = true, scaleX = v) }
                }
                Studio3DSlider("Scale Y", "${(config.scaleY * 100).roundToInt()}%", config.scaleY, 0.15f..3.0f) { v ->
                    onUpdateTransform3D { it.copy(enabled = true, scaleY = v) }
                }
                Studio3DSlider("Anchor X", String.format(Locale.US, "%.2f", config.anchorX), config.anchorX, -0.5f..0.5f) { v ->
                    onUpdateTransform3D { it.copy(enabled = true, anchorX = v) }
                }
                Studio3DSlider("Anchor Y", String.format(Locale.US, "%.2f", config.anchorY), config.anchorY, -0.5f..0.5f) { v ->
                    onUpdateTransform3D { it.copy(enabled = true, anchorY = v) }
                }
                Studio3DSlider("Perspective FOV", "${config.perspectiveFov.roundToInt()}°", config.perspectiveFov, 25f..110f) { v ->
                    onUpdateTransform3D { it.copy(enabled = true, perspectiveFov = v) }
                }
            }

            Studio3DTab.MODELS_3D -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "3D Props & Wavefront .OBJ Import",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Add spinning 3D objects or import .obj meshes into video & export",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = onPickObjModel,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("import_obj_3d_button")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = "Import .OBJ", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Import .OBJ", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Text("Built-in 3D Objects (Tap to Add)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BuiltIn3DProp.entries.forEach { prop ->
                        FilterChip(
                            selected = false,
                            onClick = { onAddBuiltIn3DProp(prop) },
                            leadingIcon = {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            label = { Text(prop.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = StudioCard,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("add_3d_prop_${prop.id}")
                        )
                    }
                }

                if (models3D.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioCard)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "No 3D objects on timeline yet. Tap a built-in 3D shape above or Import .OBJ from storage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                } else {
                    val activeModel = models3D.find { it.id == selectedModel3DId } ?: models3D.last()
                    Text("Timeline 3D Layers (${models3D.size})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        models3D.forEach { item ->
                            val selected = item.id == activeModel.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectModel3D(item.id) },
                                label = {
                                    Text(
                                        text = if (item.isHidden) "${item.displayName} (Hidden)" else item.displayName,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanLaser,
                                    selectedLabelColor = Color.Black
                                ),
                                modifier = Modifier.testTag("select_3d_model_${item.id}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioCard)
                            .border(1.dp, StudioBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeModel.displayName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = CyanLaser)
                            Text(
                                text = "${activeModel.materialStyle.label} • ${(activeModel.startTimeMs / 1000f).let { String.format(Locale.US, "%.1fs", it) }}–${(activeModel.endTimeMs / 1000f).let { String.format(Locale.US, "%.1fs", it) }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Row {
                            IconButton(onClick = { onUpdateModel3D(activeModel.id) { it.copy(isHidden = !it.isHidden) } }) {
                                Icon(
                                    imageVector = if (activeModel.isHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle 3D model visibility",
                                    tint = if (activeModel.isHidden) TextSecondary else CyanLaser,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteModel3D(activeModel.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete 3D model",
                                    tint = RoseTrim,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Text("3D Material Shader", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Material3DStyle.entries.forEach { mat ->
                            FilterChip(
                                selected = activeModel.materialStyle == mat,
                                onClick = { onUpdateModel3D(activeModel.id) { it.copy(materialStyle = mat) } },
                                label = { Text(mat.label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VioletEffect,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    val tintPalette = remember {
                        listOf(
                            0xFF00E5FFL to "Cyan",
                            0xFFFACC15L to "Gold",
                            0xFFA855F7L to "Violet",
                            0xFFEF4444L to "Crimson",
                            0xFF22C55EL to "Mint",
                            0xFFFFFFFFL to "Silver"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tintPalette.forEach { (hex, label) ->
                            FilterChip(
                                selected = activeModel.tintColorHex == hex,
                                onClick = { onUpdateModel3D(activeModel.id) { it.copy(tintColorHex = hex) } },
                                label = { Text(label, fontSize = 11.sp) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(hex))
                                    )
                                }
                            )
                        }
                    }

                    Studio3DSlider("Stage X", "${(activeModel.posX * 100).roundToInt()}%", activeModel.posX, 0.08f..0.92f) { v ->
                        onUpdateModel3D(activeModel.id) { it.copy(posX = v) }
                    }
                    Studio3DSlider("Stage Y", "${(activeModel.posY * 100).roundToInt()}%", activeModel.posY, 0.08f..0.92f) { v ->
                        onUpdateModel3D(activeModel.id) { it.copy(posY = v) }
                    }
                    Studio3DSlider("3D Scale", "${(activeModel.scale * 100).roundToInt()}%", activeModel.scale, 0.25f..2.6f) { v ->
                        onUpdateModel3D(activeModel.id) { it.copy(scale = v) }
                    }
                    Studio3DSlider("Pitch X", "${activeModel.rotXDeg.roundToInt()}°", activeModel.rotXDeg, -180f..180f) { v ->
                        onUpdateModel3D(activeModel.id) { it.copy(rotXDeg = v) }
                    }
                    Studio3DSlider("Yaw Y", "${activeModel.rotYDeg.roundToInt()}°", activeModel.rotYDeg, -180f..180f) { v ->
                        onUpdateModel3D(activeModel.id) { it.copy(rotYDeg = v) }
                    }
                    Studio3DSlider("Roll Z", "${activeModel.rotZDeg.roundToInt()}°", activeModel.rotZDeg, -180f..180f) { v ->
                        onUpdateModel3D(activeModel.id) { it.copy(rotZDeg = v) }
                    }
                    Studio3DSlider("Auto-Spin Y", String.format(Locale.US, "%.2fx", activeModel.spinSpeedY), activeModel.spinSpeedY, -2.0f..2.0f) { v ->
                        onUpdateModel3D(activeModel.id) { it.copy(spinSpeedY = v) }
                    }
                    Studio3DSlider("Auto-Spin X", String.format(Locale.US, "%.2fx", activeModel.spinSpeedX), activeModel.spinSpeedX, -2.0f..2.0f) { v ->
                        onUpdateModel3D(activeModel.id) { it.copy(spinSpeedX = v) }
                    }
                    Studio3DSlider("Opacity", "${(activeModel.opacity * 100).roundToInt()}%", activeModel.opacity, 0.1f..1.0f) { v ->
                        onUpdateModel3D(activeModel.id) { it.copy(opacity = v) }
                    }
                    Studio3DSlider("Duration", String.format(Locale.US, "%.1fs", activeModel.durationMs / 1000f), activeModel.durationMs / 1000f, 0.5f..30f) { sec ->
                        onUpdateModel3D(activeModel.id) { it.copy(durationMs = (sec * 1000f).toLong().coerceAtLeast(400L)) }
                    }
                }
            }

            Studio3DTab.CAMERA -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioCard)
                        .border(1.dp, if (camera3D.enabled) CyanLaser else StudioBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("3D Cinematic Camera Mode", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text("Lens focal length, orbital paths & bokeh DoF rack focus", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Switch(
                        checked = camera3D.enabled,
                        onCheckedChange = { on -> onUpdateCamera3D { it.copy(enabled = on) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = ElectricBlue),
                        modifier = Modifier.testTag("camera_3d_toggle")
                    )
                }

                Text("Camera Lens & Rig Presets", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = camera3D.enabled && camera3D.focalLengthMm in 32f..38f && camera3D.orbitPath == CameraOrbitPath.NONE,
                        onClick = {
                            onUpdateCamera3D {
                                it.copy(
                                    enabled = true,
                                    focalLengthMm = 35f,
                                    orbitPath = CameraOrbitPath.NONE,
                                    apertureBlur = 0.25f,
                                    focalDistanceZ = 0f
                                )
                            }
                        },
                        label = { Text("35mm Cinema", fontSize = 11.sp) },
                        modifier = Modifier.testTag("camera_preset_35mm")
                    )
                    FilterChip(
                        selected = camera3D.enabled && camera3D.focalLengthMm <= 20f,
                        onClick = {
                            onUpdateCamera3D {
                                it.copy(
                                    enabled = true,
                                    focalLengthMm = 16f,
                                    panZ = 0.18f,
                                    apertureBlur = 0.08f
                                )
                            }
                        },
                        label = { Text("16mm Wide FPV", fontSize = 11.sp) },
                        modifier = Modifier.testTag("camera_preset_16mm")
                    )
                    FilterChip(
                        selected = camera3D.enabled && camera3D.focalLengthMm >= 80f && camera3D.apertureBlur >= 0.45f,
                        onClick = {
                            onUpdateCamera3D {
                                it.copy(
                                    enabled = true,
                                    focalLengthMm = 85f,
                                    focalDistanceZ = 0.12f,
                                    apertureBlur = 0.65f,
                                    orbitPath = CameraOrbitPath.PENDULUM_ARC,
                                    orbitSpeed = 0.30f,
                                    orbitRadius = 0.32f
                                )
                            }
                        },
                        label = { Text("85mm Portrait DOF", fontSize = 11.sp) },
                        modifier = Modifier.testTag("camera_preset_85mm")
                    )
                    FilterChip(
                        selected = camera3D.enabled && camera3D.orbitPath == CameraOrbitPath.CIRCLE_ORBIT,
                        onClick = {
                            onUpdateCamera3D {
                                it.copy(
                                    enabled = true,
                                    focalLengthMm = 35f,
                                    orbitPath = CameraOrbitPath.CIRCLE_ORBIT,
                                    orbitSpeed = 0.45f,
                                    orbitRadius = 0.48f,
                                    apertureBlur = 0.35f
                                )
                            }
                        },
                        label = { Text("Orbital Showcase", fontSize = 11.sp) },
                        modifier = Modifier.testTag("camera_preset_orbit")
                    )
                }

                val fovDeg = Transform3DEngine.focalLengthMmToFovDeg(camera3D.focalLengthMm).roundToInt()
                Studio3DSlider(
                    label = "Focal Length Lens",
                    valueText = "${camera3D.focalLengthMm.roundToInt()}mm ($fovDeg° FOV)",
                    value = camera3D.focalLengthMm,
                    range = 16f..135f
                ) { v ->
                    onUpdateCamera3D { it.copy(enabled = true, focalLengthMm = v) }
                }

                Text("Orbital Motion Path", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CameraOrbitPath.entries.forEach { path ->
                        FilterChip(
                            selected = camera3D.orbitPath == path,
                            onClick = {
                                onUpdateCamera3D {
                                    it.copy(
                                        enabled = if (path != CameraOrbitPath.NONE) true else it.enabled,
                                        orbitPath = path
                                    )
                                }
                            },
                            label = { Text(path.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletEffect,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("camera_orbit_${path.id}")
                        )
                    }
                }
                if (camera3D.orbitPath != CameraOrbitPath.NONE) {
                    Studio3DSlider("Orbit Speed", String.format(Locale.US, "%.2fx", camera3D.orbitSpeed), camera3D.orbitSpeed, 0.1f..2.0f) { v ->
                        onUpdateCamera3D { it.copy(enabled = true, orbitSpeed = v) }
                    }
                    Studio3DSlider("Orbit Radius", "${(camera3D.orbitRadius * 100).roundToInt()}%", camera3D.orbitRadius, 0.08f..1.0f) { v ->
                        onUpdateCamera3D { it.copy(enabled = true, orbitRadius = v) }
                    }
                }

                Studio3DSlider("Focus Distance Z", String.format(Locale.US, "%.2f", camera3D.focalDistanceZ), camera3D.focalDistanceZ, -1.5f..1.0f) { v ->
                    onUpdateCamera3D { it.copy(enabled = true, focalDistanceZ = v) }
                }
                Studio3DSlider("Aperture DoF Bokeh", "${(camera3D.apertureBlur * 100).roundToInt()}%", camera3D.apertureBlur, 0f..1f) { v ->
                    onUpdateCamera3D { it.copy(enabled = true, apertureBlur = v) }
                }

                val hasCamKfAtPlayhead = camera3D.keyframes.any { kotlin.math.abs(it.timeMs - playheadMs) <= 150L }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onUpsertCamera3DKeyframe,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasCamKfAtPlayhead) AmberSpeed else ElectricBlue,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("camera_3d_add_kf")
                    ) {
                        Icon(Icons.Filled.Diamond, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (hasCamKfAtPlayhead) "Update Cam KF" else "+ Cam KF (${camera3D.keyframes.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    if (hasCamKfAtPlayhead) {
                        OutlinedButton(
                            onClick = onDeleteCamera3DKeyframe,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(48.dp).testTag("camera_3d_del_kf")
                        ) {
                            Text("Del KF", fontSize = 11.sp, color = RoseTrim)
                        }
                    }
                    if (camera3D.keyframes.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onClearCamera3DKeyframes,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(48.dp).testTag("camera_3d_clear_kf")
                        ) {
                            Text("Clear", fontSize = 11.sp, color = RoseTrim)
                        }
                    }
                }

                Studio3DSlider("Camera Pan X", String.format(Locale.US, "%.2f", camera3D.panX), camera3D.panX, -1.5f..1.5f) { v ->
                    onUpdateCamera3D { it.copy(enabled = true, panX = v) }
                }
                Studio3DSlider("Camera Pan Y", String.format(Locale.US, "%.2f", camera3D.panY), camera3D.panY, -1.5f..1.5f) { v ->
                    onUpdateCamera3D { it.copy(enabled = true, panY = v) }
                }
                Studio3DSlider("Camera Dolly Z", String.format(Locale.US, "%.2f", camera3D.panZ), camera3D.panZ, -1.5f..1.2f) { v ->
                    onUpdateCamera3D { it.copy(enabled = true, panZ = v) }
                }
                Studio3DSlider("Orbit Yaw Y", "${camera3D.orbitYDeg.roundToInt()}°", camera3D.orbitYDeg, -90f..90f) { v ->
                    onUpdateCamera3D { it.copy(enabled = true, orbitYDeg = v) }
                }
                Studio3DSlider("Tilt Pitch X", "${camera3D.tiltXDeg.roundToInt()}°", camera3D.tiltXDeg, -60f..60f) { v ->
                    onUpdateCamera3D { it.copy(enabled = true, tiltXDeg = v) }
                }
                Studio3DSlider("Dutch Roll Z", "${camera3D.rollZDeg.roundToInt()}°", camera3D.rollZDeg, -90f..90f) { v ->
                    onUpdateCamera3D { it.copy(enabled = true, rollZDeg = v) }
                }
                OutlinedButton(
                    onClick = { onUpdateCamera3D { Camera3DConfig() } },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("camera_3d_reset")
                ) {
                    Text("Reset 3D Camera", fontSize = 11.sp, color = RoseTrim)
                }
            }

            Studio3DTab.ASSISTANTS -> {
                Text("Viewport 3D Assistants (Hidden on Export)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = assistants.showFloorGrid,
                        onClick = { onUpdateAssistants { it.copy(showFloorGrid = !it.showFloorGrid) } },
                        label = { Text("Floor Grid") },
                        modifier = Modifier.testTag("assistant_floor_grid")
                    )
                    FilterChip(
                        selected = assistants.showXyzAxes,
                        onClick = { onUpdateAssistants { it.copy(showXyzAxes = !it.showXyzAxes) } },
                        label = { Text("XYZ Axes") },
                        modifier = Modifier.testTag("assistant_xyz_axes")
                    )
                    FilterChip(
                        selected = assistants.showSafeAreaGuides,
                        onClick = { onUpdateAssistants { it.copy(showSafeAreaGuides = !it.showSafeAreaGuides) } },
                        label = { Text("Safe Guides") },
                        modifier = Modifier.testTag("assistant_safe_guides")
                    )
                    FilterChip(
                        selected = assistants.showCameraFrustum,
                        onClick = { onUpdateAssistants { it.copy(showCameraFrustum = !it.showCameraFrustum) } },
                        label = { Text("Camera Frustum") },
                        modifier = Modifier.testTag("assistant_camera_frustum")
                    )
                }

                Text("Transform Gizmo Mode", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GizmoMode.entries.forEach { mode ->
                        FilterChip(
                            selected = assistants.gizmoMode == mode,
                            onClick = { onUpdateAssistants { it.copy(gizmoMode = mode) } },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletEffect,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("assistant_gizmo_${mode.id}")
                        )
                    }
                }

                Text("Preview Resolution (Export Always Full Quality)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreviewQualityMode.entries.forEach { qMode ->
                        FilterChip(
                            selected = assistants.previewQuality == qMode,
                            onClick = { onUpdateAssistants { it.copy(previewQuality = qMode) } },
                            label = { Text(qMode.label) },
                            modifier = Modifier.testTag("preview_quality_${qMode.id}")
                        )
                    }
                }
            }

            Studio3DTab.PARENTING -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(16.dp))
                        Text("Parent Layer Link", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                    Button(
                        onClick = onAddNullObject,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(30.dp).testTag("add_null_object_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Null Object", fontSize = 11.sp)
                    }
                }

                // Parent selector chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = config.parentLayerId == null,
                        onClick = { onUpdateTransform3D { it.copy(parentLayerId = null) } },
                        label = { Text("None") },
                        modifier = Modifier.testTag("parent_link_none")
                    )
                    parentCandidates
                        .filter { it.first != targetLayerId }
                        .forEach { (id, name) ->
                            FilterChip(
                                selected = config.parentLayerId == id,
                                onClick = { onUpdateTransform3D { it.copy(enabled = true, parentLayerId = id) } },
                                label = { Text(name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VioletEffect,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("parent_link_$id")
                            )
                        }
                }

                // Null Objects controller list
                if (nullObjects.isNotEmpty()) {
                    Text("Null Object Controllers", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    nullObjects.forEach { nullObj ->
                        val expanded = editingNullId == nullObj.id
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioCard)
                                .border(1.dp, if (expanded) CyanLaser else StudioBorder, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = nullObj.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanLaser,
                                    modifier = Modifier.clickable { editingNullId = if (expanded) null else nullObj.id }
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { editingNullId = if (expanded) null else nullObj.id },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.height(26.dp)
                                    ) {
                                        Text(if (expanded) "Done" else "Edit", fontSize = 10.sp)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (editingNullId == nullObj.id) editingNullId = null
                                            onDeleteNullObject(nullObj.id)
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.height(26.dp)
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Null", tint = RoseTrim, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            if (expanded) {
                                val nt = nullObj.transform3D
                                Studio3DSlider("Null Pos X", String.format(Locale.US, "%.2f", nt.posX), nt.posX, -1.5f..1.5f) { v ->
                                    onUpdateNullObject(nullObj.id) { it.copy(enabled = true, posX = v) }
                                }
                                Studio3DSlider("Null Pos Y", String.format(Locale.US, "%.2f", nt.posY), nt.posY, -1.5f..1.5f) { v ->
                                    onUpdateNullObject(nullObj.id) { it.copy(enabled = true, posY = v) }
                                }
                                Studio3DSlider("Null Pos Z", String.format(Locale.US, "%.2f", nt.posZ), nt.posZ, -1.5f..1.0f) { v ->
                                    onUpdateNullObject(nullObj.id) { it.copy(enabled = true, posZ = v) }
                                }
                                Studio3DSlider("Null Rot Y", "${nt.rotY.roundToInt()}°", nt.rotY, -180f..180f) { v ->
                                    onUpdateNullObject(nullObj.id) { it.copy(enabled = true, rotY = v) }
                                }
                                Studio3DSlider("Null Rot Z", "${nt.rotZ.roundToInt()}°", nt.rotZ, -180f..180f) { v ->
                                    onUpdateNullObject(nullObj.id) { it.copy(enabled = true, rotZ = v) }
                                }
                                Studio3DSlider("Null Scale", "${(nt.scaleX * 100).roundToInt()}%", nt.scaleX, 0.25f..3.0f) { v ->
                                    onUpdateNullObject(nullObj.id) { it.copy(enabled = true, scaleX = v, scaleY = v) }
                                }
                            }
                        }
                    }
                }
            }

            Studio3DTab.KEYFRAMES -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onToggle3DKeyframe,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasKeyframeAtPlayhead) RoseTrim else ElectricBlue,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f).height(34.dp).testTag("toggle_3d_keyframe_button")
                    ) {
                        Icon(Icons.Filled.Diamond, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (hasKeyframeAtPlayhead) "Update / Remove KF" else "Add 3D Keyframe",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (config.keyframes.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onClear3DKeyframes,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Clear (${config.keyframes.size})", fontSize = 11.sp, color = RoseTrim)
                        }
                    }
                }

                // Cubic-Bezier Preset Strip
                Text("Cubic-Bezier Easing Curve", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CubicBezierEasing.PRESETS.forEach { preset ->
                        val selected = config.defaultEasing.presetName == preset.presetName
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateTransform3D { it.copy(defaultEasing = preset) } },
                            label = { Text(preset.presetName, fontSize = 11.sp) },
                            modifier = Modifier.testTag("bezier_preset_${preset.presetName.lowercase().replace(' ', '_')}")
                        )
                    }
                }

                // Visual Cubic-Bezier Curve Preview + Control Point Sliders
                CubicBezierCurvePreview(easing = config.defaultEasing)

                Studio3DSlider("Handle X1", String.format(Locale.US, "%.2f", config.defaultEasing.x1), config.defaultEasing.x1, 0.02f..0.98f) { v ->
                    onUpdateTransform3D { it.copy(defaultEasing = it.defaultEasing.copy(x1 = v, presetName = "Custom")) }
                }
                Studio3DSlider("Handle Y1", String.format(Locale.US, "%.2f", config.defaultEasing.y1), config.defaultEasing.y1, -0.4f..1.4f) { v ->
                    onUpdateTransform3D { it.copy(defaultEasing = it.defaultEasing.copy(y1 = v, presetName = "Custom")) }
                }
                Studio3DSlider("Handle X2", String.format(Locale.US, "%.2f", config.defaultEasing.x2), config.defaultEasing.x2, 0.02f..0.98f) { v ->
                    onUpdateTransform3D { it.copy(defaultEasing = it.defaultEasing.copy(x2 = v, presetName = "Custom")) }
                }
                Studio3DSlider("Handle Y2", String.format(Locale.US, "%.2f", config.defaultEasing.y2), config.defaultEasing.y2, -0.4f..1.4f) { v ->
                    onUpdateTransform3D { it.copy(defaultEasing = it.defaultEasing.copy(y2 = v, presetName = "Custom")) }
                }
            }
        }
    }
}

@Composable
private fun CubicBezierCurvePreview(easing: CubicBezierEasing) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(StudioCard)
            .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(58.dp)) {
            val w = size.width
            val h = size.height
            val padX = 12f
            val padY = 10f
            val uw = (w - padX * 2f).coerceAtLeast(10f)
            val uh = (h - padY * 2f).coerceAtLeast(10f)

            // Reference diagonal
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = Offset(padX, padY + uh),
                end = Offset(padX + uw, padY),
                strokeWidth = 1.2f
            )

            // Control handles
            val p0 = Offset(padX, padY + uh)
            val p1 = Offset(padX + easing.x1 * uw, padY + (1f - easing.y1.coerceIn(-0.3f, 1.3f)) * uh)
            val p2 = Offset(padX + easing.x2 * uw, padY + (1f - easing.y2.coerceIn(-0.3f, 1.3f)) * uh)
            val p3 = Offset(padX + uw, padY)
            drawLine(Color(0xFFA855F7).copy(alpha = 0.7f), p0, p1, 1.5f)
            drawLine(Color(0xFFA855F7).copy(alpha = 0.7f), p3, p2, 1.5f)

            val path = Path().apply {
                moveTo(p0.x, p0.y)
                for (step in 1..28) {
                    val t = step / 28f
                    val y = easing.evaluate(t).coerceIn(-0.3f, 1.3f)
                    lineTo(padX + t * uw, padY + (1f - y) * uh)
                }
            }
            drawPath(path, color = CyanLaser, style = Stroke(width = 3.0f))
            drawCircle(Color(0xFFA855F7), 5f, p1)
            drawCircle(Color(0xFFA855F7), 5f, p2)
        }
    }
}

@Composable
private fun Studio3DSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = CyanLaser)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CyanLaser,
                activeTrackColor = ElectricBlue,
                inactiveTrackColor = StudioBorder
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}
