package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.model.StarterProjectTemplate
import com.example.ui.theme.CapCutBlueEnd
import com.example.ui.theme.CapCutCyanStart
import com.example.ui.theme.CyanLaser
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

/**
 * Full-screen CapCut / Reels-style Template Video Preview Modal.
 * Lets users WATCH the animated multi-scene reel preview BEFORE tapping "Use Template" to enter the Editor.
 */
@Composable
fun TemplatePreviewModal(
    template: StarterProjectTemplate,
    isLoading: Boolean = false,
    onUseTemplate: (StarterProjectTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isLoading,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(enabled = !isLoading, onBack = onDismiss)

        var isPlaying by remember { mutableStateOf(true) }
        var elapsedMs by remember(template.id) { mutableLongStateOf(0L) }

        val totalMs = remember(template.id) { template.totalDurationMs.coerceAtLeast(3_000L) }
        val scenes = remember(template.id) { template.scenes }
        val accentA = remember(template.accentHexA) { Color(template.accentHexA) }
        val accentB = remember(template.accentHexB) { Color(template.accentHexB) }
        val artworkRes = remember(template.id, template.category) { templateReelArtworkRes(template) }

        // Smooth 30fps playback ticker advancing through every scene in the template
        LaunchedEffect(template.id, isPlaying) {
            val tickMs = 33L
            while (isPlaying) {
                delay(tickMs)
                elapsedMs = (elapsedMs + tickMs) % totalMs
            }
        }

        val (activeSceneIdx, sceneProgress) = remember(elapsedMs, scenes, totalMs) {
            if (scenes.isEmpty()) 0 to (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
            else {
                var acc = 0L
                var chosenIdx = scenes.lastIndex
                var chosenProg = 1f
                for (i in scenes.indices) {
                    val dur = scenes[i].durationMs.coerceAtLeast(600L)
                    if (elapsedMs < acc + dur) {
                        chosenIdx = i
                        chosenProg = ((elapsedMs - acc).toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                        break
                    }
                    acc += dur
                }
                chosenIdx to chosenProg
            }
        }
        val activeScene = scenes.getOrNull(activeSceneIdx)
        val sceneColorA = remember(activeScene?.startColorInt, accentA) {
            activeScene?.let { Color(it.startColorInt) } ?: accentA
        }
        val sceneColorB = remember(activeScene?.endColorInt, accentB) {
            activeScene?.let { Color(it.endColorInt) } ?: accentB
        }

        // Dynamic Ken Burns motion + beat flash synced to scene transitions
        val motionScale by animateFloatAsState(
            targetValue = if (activeSceneIdx % 2 == 0) 1.0f + sceneProgress * 0.16f else 1.16f - sceneProgress * 0.16f,
            animationSpec = tween(durationMillis = 80, easing = LinearEasing),
            label = "tpl_preview_scale"
        )
        val beatPulse = remember(elapsedMs) {
            val phase = (elapsedMs / 460f) * Math.PI.toFloat()
            abs(sin(phase)) * 0.16f
        }
        val cutFlash = if (activeSceneIdx > 0 && sceneProgress < 0.08f) {
            (1f - sceneProgress / 0.08f) * 0.55f
        } else 0f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable { isPlaying = !isPlaying }
        ) {
            // Animated 9:16 Studio Reel Stage
            AsyncImage(
                model = artworkRes,
                contentDescription = template.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = motionScale
                        scaleY = motionScale
                        translationX = (if (activeSceneIdx % 2 == 0) 1f else -1f) * (sceneProgress - 0.5f) * 38f
                        translationY = (sceneProgress - 0.5f) * 24f
                    }
            )

            // Scene color grading wash & rhythmic beat pulse
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.34f),
                                sceneColorA.copy(alpha = 0.16f + beatPulse * 0.5f),
                                sceneColorB.copy(alpha = 0.20f + beatPulse),
                                Color.Black.copy(alpha = 0.90f)
                            )
                        )
                    )
            )

            // Scene transition flash
            if (cutFlash > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = cutFlash))
                )
            }

            // Live animated scene title/subtitle overlay
            activeScene?.let { scene ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 28.dp)
                        .graphicsLayer {
                            val pop = (sceneProgress * 5.5f).coerceIn(0f, 1f)
                            alpha = pop
                            scaleX = 0.88f + pop * 0.12f
                            scaleY = 0.88f + pop * 0.12f
                        }
                ) {
                    if (scene.sceneTag.isNotBlank()) {
                        Text(
                            text = scene.sceneTag.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF061014),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(CyanLaser)
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    if (scene.headline.isNotBlank()) {
                        Text(
                            text = scene.headline,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 29.sp,
                                letterSpacing = 0.6.sp
                            ),
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (scene.subtitle.isNotBlank()) {
                        Text(
                            text = scene.subtitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Center Paused Play Icon
            if (!isPlaying) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.58f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        .clickable { isPlaying = true }
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Resume preview",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            // Top segmented reel progress bar + Close button
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val segCount = scenes.size.coerceAtLeast(1)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (i in 0 until segCount) {
                        val fill = when {
                            i < activeSceneIdx -> 1f
                            i == activeSceneIdx -> sceneProgress
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.28f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fill)
                                    .height(3.dp)
                                    .background(CyanLaser)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.52f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = CyanLaser,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Preview • Scene ${activeSceneIdx + 1}/$segCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    IconButton(
                        onClick = { if (!isLoading) onDismiss() },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.52f))
                            .testTag("template_preview_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close preview",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Bottom Template Info & Bold CapCut "Use Template" CTA
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.94f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = template.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "${(totalMs / 1000L).coerceAtLeast(1L)}s • ${template.aspectRatio.label}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF061014),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(CyanLaser)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = template.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${template.popularityLabel} • ${scenes.size} clips • ${template.featureChips.take(3).joinToString(" • ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .testTag("template_preview_play_pause")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Button(
                        onClick = { onUseTemplate(template) },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color(0xFF061014)
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(listOf(CapCutCyanStart, CyanLaser, CapCutBlueEnd))
                            )
                            .testTag("template_preview_use_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color(0xFF061014),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Loading...", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF061014))
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFF061014), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("Use Template", fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, color = Color(0xFF061014))
                        }
                    }
                }
            }
        }
    }
}
