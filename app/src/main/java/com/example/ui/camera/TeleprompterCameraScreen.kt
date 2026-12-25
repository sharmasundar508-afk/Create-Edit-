package com.example.ui.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Size
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.model.TeleprompterConfig
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.EditorDarkBg
import com.example.ui.theme.RoseTrim
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full-screen In-App Camera + Floating Teleprompter Studio using Android Camera2 + MediaRecorder.
 * Records real H.264/AAC MP4 clips directly into the Create Edit timeline while scrolling the
 * user's script smoothly at customizable WPM speed, font size, mirror mode, and countdown timer.
 */
@Composable
fun TeleprompterCameraScreen(
    onClose: () -> Unit,
    onVideoRecorded: (uriString: String, displayName: String, beautyPresetIndex: Int, dualCamEnabled: Boolean) -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    var hasPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermissions = (result[Manifest.permission.CAMERA] == true) &&
            (result[Manifest.permission.RECORD_AUDIO] == true)
    }

    LaunchedEffect(Unit) {
        if (!hasPermissions) {
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    var useFrontCamera by remember { mutableStateOf(true) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var countdownLeft by remember { mutableIntStateOf(0) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var teleprompter by remember { mutableStateOf(TeleprompterConfig()) }
    var showTeleprompter by remember { mutableStateOf(true) }
    var isScrolling by remember { mutableStateOf(false) }
    var showScriptEditor by remember { mutableStateOf(false) }
    var liveBeautyPreset by remember { mutableIntStateOf(0) } // 0=Normal, 1=Soft Glow, 2=Warm Cine, 3=Crisp Cool
    var dualCamReactionMode by remember { mutableStateOf(false) }
    val scriptScrollState = rememberScrollState()

    val controller = remember { Camera2TeleprompterController(context.applicationContext) }
    var activeTextureView by remember { mutableStateOf<TextureView?>(null) }

    DisposableEffect(Unit) {
        onDispose { controller.release() }
    }

    // Re-open camera when permission or lens facing changes
    LaunchedEffect(hasPermissions, useFrontCamera, activeTextureView) {
        val tv = activeTextureView
        if (hasPermissions && tv != null && tv.isAvailable && !isRecording) {
            controller.openCamera(tv, useFrontCamera) { err -> statusMessage = err }
        }
    }

    // Apply live GPU RenderEffect ColorMatrix on Android 12+ for real-time AR Beauty / Cinema presets
    LaunchedEffect(activeTextureView, liveBeautyPreset) {
        val tv = activeTextureView ?: return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val matrix = when (liveBeautyPreset) {
                1 -> android.graphics.ColorMatrix(
                    floatArrayOf(
                        1.06f, 0.02f, 0.02f, 0f, 10f,
                        0.01f, 1.03f, 0.01f, 0f, 8f,
                        0.02f, 0.01f, 1.04f, 0f, 12f,
                        0f, 0f, 0f, 1f, 0f
                    )
                ) // Soft Glow
                2 -> android.graphics.ColorMatrix(
                    floatArrayOf(
                        1.14f, 0.04f, 0f, 0f, 6f,
                        0f, 1.02f, 0f, 0f, 2f,
                        0f, 0f, 0.88f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                ) // Warm Cine
                3 -> android.graphics.ColorMatrix(
                    floatArrayOf(
                        0.96f, 0f, 0.02f, 0f, -4f,
                        0f, 1.04f, 0.04f, 0f, 2f,
                        0.02f, 0.04f, 1.15f, 0f, 8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                ) // Crisp Cool
                else -> null
            }
            val effect = matrix?.let {
                android.graphics.RenderEffect.createColorFilterEffect(
                    android.graphics.ColorMatrixColorFilter(it)
                )
            }
            tv.setRenderEffect(effect)
        }
    }

    // Recording timer
    LaunchedEffect(isRecording) {
        if (isRecording) {
            elapsedSec = 0L
            while (isRecording) {
                delay(1000L)
                elapsedSec += 1L
            }
        }
    }

    // Smooth Teleprompter Auto-Scroll loop
    LaunchedEffect(isScrolling, teleprompter.scrollSpeedWpm) {
        while (isScrolling) {
            val pxPerTick = (teleprompter.scrollSpeedWpm / 45f).coerceIn(1f, 8f).toInt()
            if (scriptScrollState.value < scriptScrollState.maxValue) {
                scriptScrollState.scrollTo((scriptScrollState.value + pxPerTick).coerceAtMost(scriptScrollState.maxValue))
            } else {
                isScrolling = false
            }
            delay(33L)
        }
    }

    // Countdown before starting recording
    LaunchedEffect(countdownLeft) {
        if (countdownLeft > 0) {
            delay(1000L)
            if (countdownLeft == 1) {
                countdownLeft = 0
                val tv = activeTextureView
                if (tv != null) {
                    val started = controller.startRecording(tv) { err -> statusMessage = err }
                    if (started) {
                        isRecording = true
                        isScrolling = showTeleprompter
                        statusMessage = "Recording..."
                    }
                }
            } else {
                countdownLeft -= 1
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EditorDarkBg)
    ) {
        if (hasPermissions) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                                activeTextureView = this@apply
                                controller.openCamera(this@apply, useFrontCamera) { err -> statusMessage = err }
                            }
                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = Unit
                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                controller.release()
                                return true
                            }
                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            // Live Beauty Filter real-time visual tone glaze
            val glazeColor = when (liveBeautyPreset) {
                1 -> Color(0xFFFFD8E8).copy(alpha = 0.14f)
                2 -> Color(0xFFFFB76B).copy(alpha = 0.16f)
                3 -> Color(0xFF7DD3FC).copy(alpha = 0.14f)
                else -> Color.Transparent
            }
            if (glazeColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(glazeColor)
                )
            }
            // Dual-Cam Reaction PiP Framing Guide Overlay
            if (dualCamReactionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 156.dp)
                        .size(width = 104.dp, height = 148.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(2.dp, CyanLaser, RoundedCornerShape(16.dp))
                        .padding(8.dp)
                        .testTag("camera_dual_cam_pip_frame"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(22.dp))
                        Text(
                            text = if (useFrontCamera) "REACTION\nBACK PIP" else "REACTION\nSELFIE PIP",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            lineHeight = 11.sp
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.Videocam, contentDescription = null, tint = CyanLaser, modifier = Modifier.size(48.dp))
                Text(
                    text = "Camera & Microphone Access Needed",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Allow camera and microphone permissions to record videos with the scrolling Teleprompter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = {
                        permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanLaser, contentColor = Color.Black),
                    modifier = Modifier.testTag("camera_grant_permission_button")
                ) {
                    Text("Grant Camera & Mic Permission", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Top Bar Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (isRecording) {
                        controller.stopRecording()?.let { (uri, name) ->
                            onVideoRecorded(uri, name, liveBeautyPreset, dualCamReactionMode)
                        }
                        isRecording = false
                    }
                    onClose()
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .testTag("camera_close_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close camera", tint = Color.White)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) RoseTrim else CyanLaser)
                )
                Text(
                    text = if (isRecording) {
                        String.format(Locale.US, "REC %02d:%02d", elapsedSec / 60, elapsedSec % 60)
                    } else "Teleprompter Camera",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = {
                        val next = when (teleprompter.countdownSeconds) {
                            0 -> 3
                            3 -> 5
                            else -> 0
                        }
                        teleprompter = teleprompter.copy(countdownSeconds = next)
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("camera_timer_button")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Timer, contentDescription = "Countdown timer", tint = CyanLaser, modifier = Modifier.size(16.dp))
                        Text("${teleprompter.countdownSeconds}s", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                IconButton(
                    onClick = { if (!isRecording) useFrontCamera = !useFrontCamera },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .testTag("camera_switch_button")
                ) {
                    Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch camera", tint = Color.White)
                }
            }
        }

        // Floating Teleprompter Script HUD
        if (showTeleprompter) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 66.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = teleprompter.overlayOpacity.coerceIn(0.25f, 0.90f)))
                    .border(1.dp, CyanLaser.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TELEPROMPTER • ${teleprompter.scrollSpeedWpm} WPM",
                        color = CyanLaser,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = { showScriptEditor = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit script", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { teleprompter = teleprompter.copy(mirrorText = !teleprompter.mirrorText) }
                        ) {
                            Icon(
                                Icons.Filled.Flip,
                                contentDescription = "Mirror text",
                                tint = if (teleprompter.mirrorText) CyanLaser else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = { isScrolling = !isScrolling }) {
                            Icon(
                                if (isScrolling) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Toggle scroll",
                                tint = CyanLaser,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 90.dp, max = 185.dp)
                        .verticalScroll(scriptScrollState)
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = teleprompter.script,
                        color = Color.White,
                        fontSize = teleprompter.fontSizeSp.sp,
                        lineHeight = (teleprompter.fontSizeSp * 1.38f).sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { scaleX = if (teleprompter.mirrorText) -1f else 1f }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Speed", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                    Slider(
                        value = teleprompter.scrollSpeedWpm.toFloat(),
                        onValueChange = { teleprompter = teleprompter.copy(scrollSpeedWpm = it.toInt()) },
                        valueRange = 60f..240f,
                        colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser),
                        modifier = Modifier.weight(1f).height(26.dp)
                    )
                    Text("Size", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                    Slider(
                        value = teleprompter.fontSizeSp,
                        onValueChange = { teleprompter = teleprompter.copy(fontSizeSp = it) },
                        valueRange = 16f..38f,
                        colors = SliderDefaults.colors(thumbColor = CyanLaser, activeTrackColor = CyanLaser),
                        modifier = Modifier.weight(1f).height(26.dp)
                    )
                }
            }
        }

        // Countdown Overlay
        if (countdownLeft > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(2.dp, CyanLaser, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = countdownLeft.toString(),
                    color = CyanLaser,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Bottom Record & Teleprompter Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.65f))
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            statusMessage?.let { msg ->
                Text(msg, color = CyanLaser, style = MaterialTheme.typography.labelSmall)
            }
            // Live Beauty Filter & Dual-Cam Reaction Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Normal", "Soft Glow", "Warm Cine", "Crisp").forEachIndexed { idx, label ->
                    val active = liveBeautyPreset == idx
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) CyanLaser.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.12f))
                            .border(0.8.dp, if (active) CyanLaser else Color.White.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                            .clickable { liveBeautyPreset = idx }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("camera_beauty_filter_$idx")
                    ) {
                        Text(
                            text = label,
                            color = if (active) CyanLaser else Color.White,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (dualCamReactionMode) Color(0xFFA855F7).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.12f))
                        .border(0.8.dp, if (dualCamReactionMode) Color(0xFFC084FC) else Color.White.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                        .clickable { dualCamReactionMode = !dualCamReactionMode }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                        .testTag("camera_dual_cam_toggle")
                ) {
                    Text(
                        text = if (dualCamReactionMode) "Dual-Cam ON" else "Dual-Cam",
                        color = if (dualCamReactionMode) Color(0xFFE9D5FF) else Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { showTeleprompter = !showTeleprompter },
                    modifier = Modifier.testTag("camera_toggle_teleprompter_button")
                ) {
                    Text(
                        text = if (showTeleprompter) "Hide Script" else "Show Script",
                        color = if (showTeleprompter) CyanLaser else Color.White
                    )
                }

                // Shutter / Record Button
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(if (isRecording) RoundedCornerShape(14.dp) else CircleShape)
                        .background(RoseTrim)
                        .clickable(enabled = hasPermissions) {
                            val tv = activeTextureView ?: return@clickable
                            if (isRecording) {
                                isRecording = false
                                isScrolling = false
                                val recorded = controller.stopRecording()
                                if (recorded != null) {
                                    onVideoRecorded(recorded.first, recorded.second, liveBeautyPreset, dualCamReactionMode)
                                } else {
                                    statusMessage = "Recording saved empty — try recording for at least 1s."
                                }
                            } else if (teleprompter.countdownSeconds > 0 && countdownLeft == 0) {
                                countdownLeft = teleprompter.countdownSeconds
                            } else {
                                val started = controller.startRecording(tv) { err -> statusMessage = err }
                                if (started) {
                                    isRecording = true
                                    isScrolling = showTeleprompter
                                    statusMessage = "Recording..."
                                }
                            }
                        }
                        .testTag("camera_record_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRecording) {
                        Icon(Icons.Filled.Stop, contentDescription = "Stop recording", tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                }

                TextButton(
                    onClick = { showScriptEditor = true },
                    modifier = Modifier.testTag("camera_edit_script_button")
                ) {
                    Text("Edit Script", color = Color.White)
                }
            }
        }
    }

    if (showScriptEditor) {
        var draft by remember(teleprompter.script) { mutableStateOf(teleprompter.script) }
        AlertDialog(
            onDismissRequest = { showScriptEditor = false },
            title = { Text("Teleprompter Script") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 5,
                    maxLines = 10,
                    label = { Text("Paste or type your script") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    teleprompter = teleprompter.copy(script = draft.ifBlank { teleprompter.script })
                    showScriptEditor = false
                }) {
                    Text("Save Script")
                }
            },
            dismissButton = {
                TextButton(onClick = { showScriptEditor = false }) { Text("Cancel") }
            }
        )
    }
}

private class Camera2TeleprompterController(private val context: Context) {
    private var bgThread: HandlerThread? = null
    private var bgHandler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var mediaRecorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var isFront: Boolean = true
    private var previewSize: Size = Size(1280, 720)

    private fun ensureThread() {
        if (bgThread == null) {
            val thread = HandlerThread("CreateEditCamera2").apply { start() }
            bgThread = thread
            bgHandler = Handler(thread.looper)
        }
    }

    @SuppressLint("MissingPermission")
    fun openCamera(textureView: TextureView, front: Boolean, onError: (String) -> Unit) {
        releaseSessionAndCamera()
        ensureThread()
        isFront = front
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: run {
            onError("Camera service unavailable.")
            return
        }
        val desiredFacing = if (front) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
        val cameraId = manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == desiredFacing
        } ?: manager.cameraIdList.firstOrNull() ?: run {
            onError("No camera found on this device.")
            return
        }

        val chars = manager.getCameraCharacteristics(cameraId)
        val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        previewSize = map?.getOutputSizes(SurfaceTexture::class.java)
            ?.firstOrNull { it.width <= 1280 && it.height <= 720 }
            ?: Size(1280, 720)

        runCatching {
            manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    startPreview(textureView, onError)
                }
                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    cameraDevice = null
                }
                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    cameraDevice = null
                    onError("Camera error ($error)")
                }
            }, bgHandler)
        }.onFailure {
            onError("Could not open camera: ${it.localizedMessage}")
        }
    }

    @Suppress("DEPRECATION")
    private fun startPreview(textureView: TextureView, onError: (String) -> Unit) {
        val device = cameraDevice ?: return
        val st = textureView.surfaceTexture ?: return
        st.setDefaultBufferSize(previewSize.width, previewSize.height)
        val surface = Surface(st)
        runCatching {
            val req = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(surface)
            }
            device.createCaptureSession(listOf(surface), object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    captureSession = session
                    runCatching { session.setRepeatingRequest(req.build(), null, bgHandler) }
                }
                override fun onConfigureFailed(session: CameraCaptureSession) {
                    onError("Camera preview configuration failed.")
                }
            }, bgHandler)
        }.onFailure {
            onError("Preview failed: ${it.localizedMessage}")
        }
    }

    @Suppress("DEPRECATION")
    fun startRecording(textureView: TextureView, onError: (String) -> Unit): Boolean {
        val device = cameraDevice ?: run {
            onError("Camera not ready yet.")
            return false
        }
        val st = textureView.surfaceTexture ?: return false
        return try {
            captureSession?.close()
            captureSession = null

            val dir = File(context.filesDir, "camera_recordings").apply { mkdirs() }
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(dir, "CreateEdit_Cam_$ts.mp4")
            outputFile = file

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setOutputFile(file.absolutePath)
                setVideoEncodingBitRate(6_000_000)
                setVideoFrameRate(30)
                setVideoSize(previewSize.width, previewSize.height)
                setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOrientationHint(if (isFront) 270 else 90)
                prepare()
            }
            mediaRecorder = recorder

            st.setDefaultBufferSize(previewSize.width, previewSize.height)
            val previewSurface = Surface(st)
            val recorderSurface = recorder.surface
            val req = device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                addTarget(previewSurface)
                addTarget(recorderSurface)
            }
            device.createCaptureSession(
                listOf(previewSurface, recorderSurface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        captureSession = session
                        runCatching {
                            session.setRepeatingRequest(req.build(), null, bgHandler)
                            recorder.start()
                        }.onFailure { onError("Recording start failed: ${it.localizedMessage}") }
                    }
                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        onError("Recording session failed.")
                    }
                },
                bgHandler
            )
            true
        } catch (t: Throwable) {
            onError("Could not start recording: ${t.localizedMessage}")
            false
        }
    }

    fun stopRecording(): Pair<String, String>? {
        runCatching { mediaRecorder?.stop() }
        runCatching { mediaRecorder?.reset() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        val f = outputFile
        return if (f != null && f.exists() && f.length() > 1024L) {
            Uri.fromFile(f).toString() to f.nameWithoutExtension
        } else null
    }

    private fun releaseSessionAndCamera() {
        runCatching { captureSession?.close() }
        captureSession = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
    }

    fun release() {
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        releaseSessionAndCamera()
        runCatching { bgThread?.quitSafely() }
        bgThread = null
        bgHandler = null
    }
}
