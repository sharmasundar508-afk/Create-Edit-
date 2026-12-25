package com.example.media

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.OverlaySettings
import androidx.media3.common.VideoCompositorSettings
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.DefaultVideoFrameProcessor
import androidx.media3.effect.FrameDropEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.model.AspectRatioOption
import com.example.model.ClipSegment
import com.example.model.ExportConfig
import com.example.model.ExportState
import com.example.model.OverlayClipSegment
import com.example.model.StudioProject
import com.example.model.TextDepthLayer
import com.example.model.Transform3DConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@UnstableApi
class VideoExportManager(private val context: Context) {

    private var activeTransformer: Transformer? = null
    private var progressJob: Job? = null

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    fun buildComposition(
        project: StudioProject,
        exportResolutionHeight: Int? = null,
        exportFps: Int = 30,
        autoEnhanceOnExport: Boolean = false,
        smartHdrOnExport: Boolean = false,
        highPrecisionOverlays: Boolean = true,
        previewQualityHeight: Int? = null,
        bypassAllEffects: Boolean = false,
        colorCompareHold: Boolean = false,
        colorSplitWipeX: Float? = null,
        hdr10BitHlg: Boolean = false
    ): Composition? {
        if (project.clips.isEmpty()) return null

        val isExport = exportResolutionHeight != null
        val totalTimelineMs = project.totalDurationMs.coerceAtLeast(1000L)
        val safeImageFps = exportFps.coerceIn(24, 120)

        val overlayCanvasRes = if (isExport) {
            if (highPrecisionOverlays) (exportResolutionHeight ?: 1080).coerceIn(1080, 2160) else 1080
        } else {
            (previewQualityHeight ?: 1080).coerceIn(360, 1080)
        }

        // Build unified 3D parent lookup table (Null Objects + Clips + Text Overlays) for parent-child linking
        val parentLookup: Map<String, Transform3DConfig> = buildMap {
            project.nullObjects.forEach { put(it.id, it.transform3D) }
            project.clips.forEach { put(it.id, it.transform3D) }
            project.textOverlays.forEach { put(it.id, it.transform3D) }
        }

        // Route Z-Depth BEHIND_SUBJECT text layers into clips that have BG Removal + Behind-Subject enabled
        val visibleTexts = project.textOverlays.filter { !it.isHidden }
        val anyBehindSubjectClip = project.clips.any { it.bgRemoval.isActive && it.bgRemoval.placeTextBehindSubject }
        val behindSubjectTexts = if (anyBehindSubjectClip) {
            visibleTexts.filter { it.zDepthLayer == TextDepthLayer.BEHIND_SUBJECT }
        } else emptyList()
        val frontTexts = if (behindSubjectTexts.isNotEmpty()) {
            visibleTexts.filter { it.zDepthLayer != TextDepthLayer.BEHIND_SUBJECT }
        } else visibleTexts

        val objectTrackLookup = mutableMapOf<String, Pair<Long, com.example.model.ObjectTrackConfig>>()
        var runningTimelineMs = 0L
        val editedVideoClips = project.clips.mapIndexed { index, clip ->
            val clipStartOffsetMs = runningTimelineMs
            runningTimelineMs += clip.editedDurationMs
            if (clip.objectTrack.isActive) {
                objectTrackLookup[clip.id] = clipStartOffsetMs to clip.objectTrack
            }

            val usingRenderedReverse = clip.isReversed && !clip.reversedUriString.isNullOrBlank()
            val chosenPlaybackUri = if (isExport) {
                clip.playbackUriString
            } else {
                clip.previewPlaybackUri(preferProxy = previewQualityHeight != null)
            }
            val mediaItemBuilder = MediaItem.Builder()
                .setUri(Uri.parse(chosenPlaybackUri))

            if (clip.isImage) {
                val durMs = clip.editedDurationMs.coerceAtLeast(500L)
                mediaItemBuilder.setImageDurationMs(durMs)
            } else if (!usingRenderedReverse) {
                val safeStart = clip.trimStartMs.coerceAtLeast(0L)
                val safeEnd = clip.trimEndMs.coerceAtLeast(safeStart + 300L)
                val isActuallyTrimmed = safeStart > 20L || (clip.sourceDurationMs > 300L && safeEnd < clip.sourceDurationMs - 80L)
                if (isActuallyTrimmed) {
                    mediaItemBuilder.setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(safeStart)
                            .setEndPositionMs(safeEnd)
                            .build()
                    )
                }
            }

            val incomingTransition = if (index > 0) project.clips[index - 1].transitionOut else null
            val outgoingTransition = if (index < project.clips.lastIndex) clip.transitionOut else null

            val bgmPeaksForClip = if (!project.audioTrackUriString.isNullOrBlank() && project.bgmWaveformPeaks.isNotEmpty()) {
                val clipDur = clip.editedDurationMs.coerceAtLeast(300L)
                val totalSpan = project.totalDurationMs.coerceAtLeast(clipStartOffsetMs + clipDur).coerceAtLeast(1_000L)
                val fullMapped = AudioWaveformMath.mapBgmPeaksToTimeline(
                    bgmPeaks = project.bgmWaveformPeaks,
                    bgmDurationMs = totalSpan.coerceAtLeast(16_000L),
                    timelineDurationMs = totalSpan,
                    audioStartOffsetMs = project.audioStartOffsetMs,
                    looping = project.audioLooping,
                    targetBarCount = 128
                )
                AudioWaveformMath.slicePeaksForRange(
                    fullPeaks = fullMapped,
                    sourceDurationMs = totalSpan,
                    trimStartMs = clipStartOffsetMs,
                    trimEndMs = clipStartOffsetMs + clipDur,
                    targetBarCount = 64
                )
            } else emptyList()

            val effectiveVisualizerPeaks = when {
                clip.proUltraEffects.beatReactive.isActive && bgmPeaksForClip.isNotEmpty() -> {
                    if (clip.waveformPeaks.isEmpty() || clip.isMuted || clip.isImage) {
                        bgmPeaksForClip
                    } else {
                        val cSz = clip.waveformPeaks.size
                        bgmPeaksForClip.mapIndexed { idx, bgmP ->
                            val cIdx = ((idx.toFloat() / bgmPeaksForClip.size.coerceAtLeast(1)) * cSz).toInt().coerceIn(0, cSz - 1)
                            maxOf(bgmP, clip.waveformPeaks[cIdx] * 0.85f)
                        }
                    }
                }
                clip.waveformPeaks.isNotEmpty() -> clip.waveformPeaks
                bgmPeaksForClip.isNotEmpty() -> bgmPeaksForClip
                project.beatMarkers.isNotEmpty() -> {
                    val bins = 48
                    List(bins) { idx ->
                        val tMs = clipStartOffsetMs + (clip.editedDurationMs * idx) / bins
                        val nearBeat = project.beatMarkers.minOfOrNull { kotlin.math.abs(it.timeMs - tMs) } ?: 9999L
                        if (nearBeat < 120L) 0.96f else if (nearBeat < 260L) 0.55f else 0.20f
                    }
                }
                else -> emptyList()
            }

            val prevClip = if (index > 0) project.clips[index - 1] else null
            val nextClip = if (index < project.clips.lastIndex) project.clips[index + 1] else null
            val inPartnerBmp = if (incomingTransition?.isActive == true) {
                TransitionBoundaryFrameCache.getBoundaryBitmap(prevClip, isTail = true)
            } else null
            val outPartnerBmp = if (outgoingTransition?.isActive == true) {
                TransitionBoundaryFrameCache.getBoundaryBitmap(nextClip, isTail = false)
            } else null
            val inPartnerSeq = if (incomingTransition?.isActive == true) {
                TransitionBoundaryFrameCache.getBoundarySequence(prevClip, isTail = true)
            } else emptyList()
            val outPartnerSeq = if (outgoingTransition?.isActive == true) {
                TransitionBoundaryFrameCache.getBoundarySequence(nextClip, isTail = false)
            } else emptyList()

            val baseEffects = Media3EffectsFactory.buildEffectsForClip(
                clip = clip,
                incomingTransition = incomingTransition,
                outgoingTransition = outgoingTransition,
                autoEnhanceOnExport = isExport && autoEnhanceOnExport,
                smartHdrOnExport = isExport && smartHdrOnExport,
                bypassAllEffects = !isExport && bypassAllEffects,
                colorCompareHold = !isExport && colorCompareHold,
                colorSplitWipeX = if (isExport) null else colorSplitWipeX,
                parentLookup = parentLookup,
                behindSubjectTexts = behindSubjectTexts,
                clipTimelineOffsetMs = clipStartOffsetMs,
                maxOverlayResolution = overlayCanvasRes,
                isExport = isExport,
                visualizerPeaks = effectiveVisualizerPeaks,
                camera3D = project.camera3D,
                incomingTransitionPartnerBitmap = inPartnerBmp,
                outgoingTransitionPartnerBitmap = outPartnerBmp,
                incomingTransitionPartnerFrames = inPartnerSeq,
                outgoingTransitionPartnerFrames = outPartnerSeq,
                projectLoudnessGain = project.loudnessGainFactor
            )
            val allAudioProcessors = baseEffects.audioProcessors.toMutableList()
            val allVideoEffects = baseEffects.videoEffects.toMutableList()

            // Apply true variable-speed ramping (SpeedProvider) when a Speed Curve is active,
            // or constant speed for normal speed edits — synchronized across video & audio!
            if (clip.speedCurve.isActive && !clip.isImage) {
                val clipDurUs = (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(400L) * 1000L
                val speedPair = Effects.createExperimentalSpeedChangingEffect(
                    CurveSpeedProvider(clip.speedCurve, clipDurUs)
                )
                allAudioProcessors.add(speedPair.first)
                allVideoEffects.add(speedPair.second)
            } else {
                val targetSpeed = clip.effectivePlaybackSpeed
                if (abs(targetSpeed - 1.0f) > 0.01f && !clip.isImage) {
                    val sonic = SonicAudioProcessor().apply { setSpeed(targetSpeed) }
                    allAudioProcessors.add(sonic)
                    allVideoEffects.add(SpeedChangeEffect(targetSpeed))
                }
            }

            if (exportResolutionHeight != null) {
                // Only throttle frame rate when exporting at 24/30fps so 60/120fps exports never drop VFR frames.
                if (!clip.isImage && exportFps in listOf(24, 30)) {
                    allVideoEffects.add(FrameDropEffect.createDefaultFrameDropEffect(exportFps.toFloat()))
                }
                allVideoEffects.add(Presentation.createForHeight(exportResolutionHeight))
            } else if (previewQualityHeight != null && (allVideoEffects.isNotEmpty() || previewQualityHeight < 1080)) {
                // Smart preview downscaling for locked 60fps playback on lower-end GPUs (skip unnecessary pass on raw 1080p clips)
                allVideoEffects.add(Presentation.createForHeight(previewQualityHeight))
            }

            val finalEffects = Effects(allAudioProcessors, allVideoEffects)

            val builder = EditedMediaItem.Builder(mediaItemBuilder.build())
                .setEffects(finalEffects)

            val usingAudioOnlyReverse = !clip.isImage &&
                !clip.isMuted &&
                !usingRenderedReverse &&
                clip.voiceFx.audioReversed &&
                !clip.voiceFx.reversedAudioUriString.isNullOrBlank()

            if (clip.isImage) {
                builder.setFrameRate(safeImageFps)
            } else {
                builder.setDurationUs(clip.sourceDurationMs.coerceAtLeast(500L) * 1000L)
                if (clip.isMuted || usingAudioOnlyReverse) {
                    builder.setRemoveAudio(true)
                }
            }
            builder.build()
        }

        val mainVideoSequence = EditedMediaItemSequence.Builder(editedVideoClips).build()

        // Active PiP overlay clips that fall inside the project timeline.
        // In Media3 DefaultVideoCompositor, lower inputId is composited ON TOP of higher inputId,
        // so we list overlays from front-most (highest orderIndex) to back-most, followed by the main track.
        val visibleOverlays = project.overlayClips
            .filter { !it.isHidden && it.timelineStartMs < totalTimelineMs }
        val anySoloOverlay = visibleOverlays.any { it.isSolo }
        val activeOverlays = visibleOverlays
            .filter { !anySoloOverlay || it.isSolo }
            .sortedWith(
                compareByDescending<OverlayClipSegment> { it.trackIndex }
                    .thenByDescending { it.orderIndex }
            )

        val sequences = mutableListOf<EditedMediaItemSequence>()
        val overlayByInputId = mutableMapOf<Int, OverlayClipSegment>()

        activeOverlays.forEach { overlay ->
            val startMs = overlay.timelineStartMs.coerceIn(0L, (totalTimelineMs - 250L).coerceAtLeast(0L))
            val availableMs = (totalTimelineMs - startMs).coerceAtLeast(250L)
            val visibleDurMs = overlay.editedDurationMs.coerceAtMost(availableMs)
            val trailingGapMs = (totalTimelineMs - (startMs + visibleDurMs)).coerceAtLeast(0L)

            val itemBuilder = MediaItem.Builder().setUri(Uri.parse(overlay.uriString))
            if (overlay.isImage) {
                itemBuilder.setImageDurationMs(visibleDurMs)
            } else {
                val safeOvStart = overlay.trimStartMs.coerceAtLeast(0L)
                val clipEndMs = (safeOvStart + visibleDurMs).coerceAtMost(overlay.sourceDurationMs.coerceAtLeast(safeOvStart + 250L))
                itemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(safeOvStart)
                        .setEndPositionMs(clipEndMs.coerceAtLeast(safeOvStart + 250L))
                        .build()
                )
            }

            val overlayEffects = Media3EffectsFactory.buildEffectsForOverlay(
                overlay = overlay,
                bypassAllEffects = bypassAllEffects && !isExport,
                projectLoudnessGain = project.loudnessGainFactor
            )
            val editedBuilder = EditedMediaItem.Builder(itemBuilder.build())
                .setEffects(overlayEffects)

            if (overlay.isImage) {
                editedBuilder.setFrameRate(safeImageFps)
            } else {
                editedBuilder.setDurationUs(overlay.sourceDurationMs.coerceAtLeast(500L) * 1000L)
                if (overlay.isMuted) {
                    editedBuilder.setRemoveAudio(true)
                }
            }

            val seqBuilder = EditedMediaItemSequence.Builder(emptyList())
                .experimentalSetForceVideoTrack(true)
            if (startMs > 0L) {
                seqBuilder.addGap(startMs * 1000L)
            }
            seqBuilder.addItem(editedBuilder.build())
            if (trailingGapMs > 0L) {
                seqBuilder.addGap(trailingGapMs * 1000L)
            }

            val inputId = sequences.size
            overlayByInputId[inputId] = overlay
            sequences.add(seqBuilder.build())
        }

        val mainVideoInputId = sequences.size
        sequences.add(mainVideoSequence)

        // Schedule reversed-audio-only sequences for clips with Audio-Only Reverse enabled
        var offsetCursorMs = 0L
        project.clips.forEach { clip ->
            val clipStartMs = offsetCursorMs
            val clipDurMs = clip.editedDurationMs.coerceAtLeast(250L)
            offsetCursorMs += clipDurMs
            val usingRenderedReverse = clip.isReversed && !clip.reversedUriString.isNullOrBlank()
            val revAudioUri = clip.voiceFx.reversedAudioUriString
            if (!clip.isImage && !clip.isMuted && !usingRenderedReverse &&
                clip.voiceFx.audioReversed && !revAudioUri.isNullOrBlank()
            ) {
                val revFileOk = Uri.parse(revAudioUri).path?.let { File(it).exists() && File(it).length() > 44L } == true
                if (revFileOk) {
                    val revDurMs = extractDurationMs(revAudioUri).coerceAtLeast(clipDurMs)
                    val revSeq = EditedMediaItemSequence.Builder(emptyList())
                    if (clipStartMs > 0L) revSeq.addGap(clipStartMs * 1000L)
                    val audioOnlyEffects = Media3EffectsFactory.buildEffectsForClip(
                        clip = clip.copy(isReversed = false),
                        bypassAllEffects = true
                    ).audioProcessors.let { baseProcs ->
                        if (clip.voiceFx.isActive) {
                            listOf(ClipVoiceFxAudioProcessor(clip.voiceFx.copy(audioReversed = false))) + baseProcs
                        } else baseProcs
                    }
                    val itemBuilder = MediaItem.Builder().setUri(Uri.parse(revAudioUri))
                    if (revDurMs > clipDurMs) {
                        itemBuilder.setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(0L)
                                .setEndPositionMs(clipDurMs)
                                .build()
                        )
                    }
                    revSeq.addItem(
                        EditedMediaItem.Builder(itemBuilder.build())
                            .setDurationUs(revDurMs * 1000L)
                            .setEffects(Effects(audioOnlyEffects, emptyList()))
                            .build()
                    )
                    val trailMs = (totalTimelineMs - (clipStartMs + clipDurMs)).coerceAtLeast(0L)
                    if (trailMs > 0L) revSeq.addGap(trailMs * 1000L)
                    sequences.add(revSeq.setIsLooping(false).build())
                }
            }
        }

        // Secondary audio track (BGM, Sound FX, or Voiceover) with exact timeline duration parity
        // and leading/trailing gap alignment so preview playback and MP4 export stay sample-locked.
        val audioUri = project.audioTrackUriString
        var hasSecondaryAudio = false
        if (!audioUri.isNullOrBlank()) {
            // Ensure built-in 44.1kHz stereo WAV exists on disk before Media3 opens it
            OfflineAudioSynthesizer.ensureBuiltInUriReadySync(context, audioUri)
            val parsedAudioUri = Uri.parse(audioUri)
            val audioPath = parsedAudioUri.path
            val audioSourceAvailable = if (parsedAudioUri.scheme == "file" && !audioPath.isNullOrEmpty()) {
                File(audioPath).let { it.exists() && it.length() > 44L }
            } else true

            if (audioSourceAvailable) {
                val audioDurMs = extractDurationMs(audioUri).coerceAtLeast(150L)
                val bgmKeyframes = project.bgmVolumeKeyframes
                val plan = AudioTimelineSyncMath.planAudioSequence(
                    totalTimelineMs = totalTimelineMs,
                    audioDurMs = audioDurMs,
                    requestedStartOffsetMs = project.audioStartOffsetMs,
                    looping = project.audioLooping,
                    maxSlices = 32
                )

                if (plan.slices.isNotEmpty()) {
                    val seqBuilder = EditedMediaItemSequence.Builder(emptyList())
                    if (plan.leadingGapMs > 0L) {
                        seqBuilder.addGap(plan.leadingGapMs * 1000L)
                    }
                    val audioGain = (project.audioVolume * project.loudnessGainFactor).coerceIn(0f, 2.0f)
                    for (slice in plan.slices) {
                        val mediaItemBuilder = MediaItem.Builder().setUri(parsedAudioUri)
                        if (slice.shouldClipSource) {
                            mediaItemBuilder.setClippingConfiguration(
                                MediaItem.ClippingConfiguration.Builder()
                                    .setStartPositionMs(0L)
                                    .setEndPositionMs(slice.clipDurationMs)
                                    .build()
                            )
                        }
                        val procs = mutableListOf<androidx.media3.common.audio.AudioProcessor>()
                        if (bgmKeyframes.isNotEmpty()) {
                            procs.add(
                                KeyframeVolumeAudioProcessor(
                                    keyframes = bgmKeyframes,
                                    fallbackVolume = project.audioVolume.coerceIn(0f, 1.5f),
                                    isMuted = false,
                                    timeScale = 1.0f,
                                    timelineOffsetMs = slice.timelineStartMs
                                )
                            )
                            val lufsGain = project.loudnessGainFactor.coerceIn(0.25f, 2.2f)
                            if (abs(lufsGain - 1.0f) > 0.02f) {
                                procs.add(
                                    ChannelMixingAudioProcessor().apply {
                                        putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(1, 1).scaleBy(lufsGain))
                                        putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(2, 2).scaleBy(lufsGain))
                                    }
                                )
                            }
                        } else {
                            procs.add(
                                ChannelMixingAudioProcessor().apply {
                                    putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(1, 1).scaleBy(audioGain))
                                    putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(2, 2).scaleBy(audioGain))
                                }
                            )
                        }
                        seqBuilder.addItem(
                            EditedMediaItem.Builder(mediaItemBuilder.build())
                                .setDurationUs(audioDurMs * 1000L)
                                .setEffects(Effects(procs, emptyList()))
                                .build()
                        )
                    }
                    if (plan.trailingGapMs > 0L) {
                        seqBuilder.addGap(plan.trailingGapMs * 1000L)
                    }
                    sequences.add(seqBuilder.setIsLooping(false).build())
                    hasSecondaryAudio = true
                }
            }
        }

        // Additional Multi-Track Audio layers (Extra Voiceovers, SFX, Music stems)
        var extraAudioSequenceCount = 0
        val anySoloTrack = project.extraAudioTracks.any { it.isSolo && !it.isMuted }
        project.extraAudioTracks
            .filter {
                !it.isMuted &&
                    (!anySoloTrack || it.isSolo) &&
                    it.uriString.isNotBlank() &&
                    it.startOffsetMs < totalTimelineMs
            }
            .take(6)
            .forEach { extraTrack ->
                OfflineAudioSynthesizer.ensureBuiltInUriReadySync(context, extraTrack.uriString)
                val uri = Uri.parse(extraTrack.uriString)
                val extraPath = uri.path
                val fileOk = if (uri.scheme == "file" && !extraPath.isNullOrEmpty()) {
                    File(extraPath).let { it.exists() && it.length() > 44L }
                } else true
                if (fileOk) {
                    val durMs = extractDurationMs(extraTrack.uriString).coerceAtLeast(extraTrack.durationMs.coerceAtLeast(250L))
                    val plan = AudioTimelineSyncMath.planAudioSequence(
                        totalTimelineMs = totalTimelineMs,
                        audioDurMs = durMs,
                        requestedStartOffsetMs = extraTrack.startOffsetMs,
                        looping = false,
                        maxSlices = 8
                    )
                    if (plan.slices.isNotEmpty()) {
                        val seqBuilder = EditedMediaItemSequence.Builder(emptyList())
                        if (plan.leadingGapMs > 0L) seqBuilder.addGap(plan.leadingGapMs * 1000L)
                        val gain = (extraTrack.volume * project.loudnessGainFactor).coerceIn(0f, 2.0f)
                        val effectiveKeyframes = AudioVolumeEnvelope.resolveEffectiveExtraTrackKeyframes(
                            track = extraTrack,
                            overrideDurationMs = durMs
                        )

                        for (slice in plan.slices) {
                            val miBuilder = MediaItem.Builder().setUri(uri)
                            if (slice.shouldClipSource) {
                                miBuilder.setClippingConfiguration(
                                    MediaItem.ClippingConfiguration.Builder()
                                        .setStartPositionMs(0L)
                                        .setEndPositionMs(slice.clipDurationMs)
                                        .build()
                                )
                            }
                            val gainProc: androidx.media3.common.audio.AudioProcessor = if (effectiveKeyframes.isNotEmpty()) {
                                KeyframeVolumeAudioProcessor(
                                    keyframes = effectiveKeyframes,
                                    fallbackVolume = gain,
                                    isMuted = false,
                                    timeScale = 1.0f,
                                    timelineOffsetMs = 0L
                                )
                            } else {
                                ChannelMixingAudioProcessor().apply {
                                    putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(1, 1).scaleBy(gain))
                                    putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(2, 2).scaleBy(gain))
                                }
                            }
                            seqBuilder.addItem(
                                EditedMediaItem.Builder(miBuilder.build())
                                    .setDurationUs(durMs * 1000L)
                                    .setEffects(Effects(listOf(gainProc), emptyList()))
                                    .build()
                            )
                        }
                        if (plan.trailingGapMs > 0L) seqBuilder.addGap(plan.trailingGapMs * 1000L)
                        sequences.add(seqBuilder.setIsLooping(false).build())
                        extraAudioSequenceCount++
                    }
                }
            }

        val hdrMode = if (hdr10BitHlg && Build.VERSION.SDK_INT >= 33) {
            Composition.HDR_MODE_KEEP_HDR
        } else {
            Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL
        }
        val compBuilder = Composition.Builder(sequences)
            .setHdrMode(hdrMode)

        if (overlayByInputId.isNotEmpty()) {
            compBuilder.setVideoCompositorSettings(object : VideoCompositorSettings {
                override fun getOutputSize(inputSizes: List<Size>): Size {
                    return inputSizes.getOrElse(mainVideoInputId) { inputSizes.firstOrNull() ?: Size(1080, 1920) }
                }

                override fun getOverlaySettings(inputId: Int, presentationTimeUs: Long): OverlaySettings {
                    val overlay = overlayByInputId[inputId]
                        ?: return StaticOverlaySettings.Builder().build()

                    val timeMs = (presentationTimeUs / 1000L).coerceAtLeast(0L)
                    val isVisible = timeMs in overlay.timelineStartMs..overlay.timelineEndMs
                    if (!isVisible) {
                        return StaticOverlaySettings.Builder()
                            .setScale(0.01f, 0.01f)
                            .setAlphaScale(0f)
                            .build()
                    }

                    val localTimeMs = (timeMs - overlay.timelineStartMs).coerceAtLeast(0L)
                    val eval = if (overlay.transformKeyframes.isNotEmpty()) {
                        TransformKeyframeEngine.evaluateTransform(
                            keyframes = overlay.transformKeyframes,
                            timeMs = localTimeMs,
                            fallback = EvaluatedTransform(
                                scale = overlay.scale,
                                positionX = overlay.positionX,
                                positionY = overlay.positionY,
                                opacity = overlay.opacity
                            )
                        )
                    } else {
                        EvaluatedTransform(
                            scale = overlay.scale,
                            positionX = overlay.positionX,
                            positionY = overlay.positionY,
                            opacity = overlay.opacity
                        )
                    }

                    val clampedScale = eval.scale.coerceIn(0.15f, 1.0f)
                    val clampedX = eval.positionX.coerceIn(-0.95f, 0.95f)
                    val clampedY = eval.positionY.coerceIn(-0.95f, 0.95f)
                    val clampedAlpha = eval.opacity.coerceIn(0.0f, 1.0f)

                    return StaticOverlaySettings.Builder()
                        .setScale(clampedScale, clampedScale)
                        .setOverlayFrameAnchor(0f, 0f)
                        .setBackgroundFrameAnchor(clampedX, clampedY)
                        .setAlphaScale(clampedAlpha)
                        .build()
                }
            })
        }

        val compositionVideoEffects = mutableListOf<androidx.media3.common.Effect>()
        compositionVideoEffects.addAll(
            buildAspectPresentation(project.aspectRatio, exportResolutionHeight ?: previewQualityHeight)
        )
        val visibleAdjustmentLayers = project.adjustmentLayers.filter { !it.isHidden }
        if ((!bypassAllEffects || isExport) && visibleAdjustmentLayers.isNotEmpty()) {
            compositionVideoEffects.add(AdjustmentLayerGlEffect(visibleAdjustmentLayers))
        }
        val visibleEffectClips = project.effectClips.filter { !it.isHidden }
        if ((!bypassAllEffects || isExport) && visibleEffectClips.isNotEmpty()) {
            compositionVideoEffects.add(
                StackedEffectsGlEffect(
                    effectClips = visibleEffectClips,
                    bypassAll = false
                )
            )
        }
        val visibleStickers = project.stickerOverlays.filter { !it.isHidden }
        if (visibleStickers.isNotEmpty()) {
            compositionVideoEffects.add(
                StickerOverlayGlEffect(
                    stickers = visibleStickers,
                    maxCanvasResolution = overlayCanvasRes,
                    objectTrackLookup = objectTrackLookup
                )
            )
        }
        if (frontTexts.isNotEmpty()) {
            compositionVideoEffects.add(
                TextOverlayGlEffect(
                    overlays = frontTexts,
                    maxCanvasResolution = overlayCanvasRes,
                    parentLookup = parentLookup,
                    objectTrackLookup = objectTrackLookup,
                    allowLiveOverrides = !isExport
                )
            )
        }
        if (project.drawingStrokes.isNotEmpty() ||
            project.vectorShapes.isNotEmpty() ||
            project.models3D.any { !it.isHidden }
        ) {
            compositionVideoEffects.add(
                DrawingOverlayGlEffect(
                    strokes = project.drawingStrokes,
                    maxCanvasResolution = overlayCanvasRes,
                    vectorShapes = project.vectorShapes,
                    models3D = project.models3D,
                    camera3D = project.camera3D
                )
            )
        }
        if (isExport && project.brandWatermark.enabled &&
            (project.brandWatermark.handleText.isNotBlank() || !project.brandWatermark.logoUriString.isNullOrBlank())
        ) {
            compositionVideoEffects.add(BrandWatermarkGlEffect(project.brandWatermark))
        }
        val hasMainAudio = project.clips.any { !it.isImage && !it.isMuted }
        val hasOverlayAudio = activeOverlays.any { !it.isImage && !it.isMuted }
        val activeAudioTrackCount = (if (hasMainAudio) 1 else 0) +
            (if (hasOverlayAudio) 1 else 0) +
            (if (hasSecondaryAudio) 1 else 0) +
            extraAudioSequenceCount
        val compositionAudioProcessors = if (activeAudioTrackCount >= 2) {
            listOf(SoftLimiterAudioProcessor())
        } else {
            emptyList()
        }

        if (compositionAudioProcessors.isNotEmpty() || compositionVideoEffects.isNotEmpty()) {
            compBuilder.setEffects(Effects(compositionAudioProcessors, compositionVideoEffects))
        }
        return compBuilder.build()
    }

    private fun buildAspectPresentation(
        aspectRatio: AspectRatioOption,
        exportHeight: Int?
    ): List<androidx.media3.common.Effect> {
        val ratio = aspectRatio.ratio ?: return emptyList()
        val targetH = exportHeight ?: 1080
        val targetW = (targetH * ratio).toInt().coerceAtLeast(360)
        // Ensure even dimensions for hardware H.264/H.265 encoders
        val evenW = if (targetW % 2 == 0) targetW else targetW + 1
        val evenH = if (targetH % 2 == 0) targetH else targetH + 1
        return listOf(
            Presentation.createForWidthAndHeight(evenW, evenH, Presentation.LAYOUT_SCALE_TO_FIT)
        )
    }

    fun startExport(
        project: StudioProject,
        config: ExportConfig,
        scope: CoroutineScope
    ) {
        if (project.clips.isEmpty()) {
            _exportState.value = ExportState.Error("Add at least one clip to export.")
            return
        }
        if (project.totalDurationMs < 100L || project.clips.none { it.editedDurationMs >= 100L }) {
            _exportState.value = ExportState.Error("Trimmed video duration is too short. Keep at least 0.1s to export.")
            return
        }
        cancelExport()
        val startedAtMs = System.currentTimeMillis()
        when (config.outputFormat) {
            com.example.model.ExportOutputFormat.ANIMATED_GIF -> {
                progressJob = scope.launch {
                    val result = GifAndAudioExportEngine.exportAnimatedGif(
                        context = context,
                        project = project,
                        onProgress = { pct, label ->
                            _exportState.value = ExportState.Exporting(
                                progressPercent = pct,
                                stageLabel = label,
                                elapsedMs = System.currentTimeMillis() - startedAtMs,
                                estimatedRemainingMs = null,
                                codecSummary = "Animated GIF89a • 10fps",
                                bitrateMbps = 0f
                            )
                        }
                    )
                    _exportState.value = result
                }
            }
            com.example.model.ExportOutputFormat.AUDIO_WAV,
            com.example.model.ExportOutputFormat.AUDIO_M4A -> {
                progressJob = scope.launch {
                    val codecLabel = if (config.outputFormat == com.example.model.ExportOutputFormat.AUDIO_M4A) {
                        "AAC M4A • ${config.audioBitrateKbps}kbps"
                    } else {
                        "Lossless WAV • 44.1kHz Stereo"
                    }
                    val result = GifAndAudioExportEngine.exportAudioOnly(
                        context = context,
                        project = project,
                        config = config,
                        onProgress = { pct, label ->
                            _exportState.value = ExportState.Exporting(
                                progressPercent = pct,
                                stageLabel = label,
                                elapsedMs = System.currentTimeMillis() - startedAtMs,
                                estimatedRemainingMs = null,
                                codecSummary = codecLabel,
                                bitrateMbps = 0f
                            )
                        }
                    )
                    _exportState.value = result
                }
            }
            com.example.model.ExportOutputFormat.TRANSPARENT_PNG_SEQUENCE -> {
                progressJob = scope.launch {
                    val result = GifAndAudioExportEngine.exportTransparentPngSequence(
                        context = context,
                        project = project,
                        config = config,
                        onProgress = { pct, label ->
                            _exportState.value = ExportState.Exporting(
                                progressPercent = pct,
                                stageLabel = label,
                                elapsedMs = System.currentTimeMillis() - startedAtMs,
                                estimatedRemainingMs = null,
                                codecSummary = "ARGB PNG Seq • ZIP",
                                bitrateMbps = 0f
                            )
                        }
                    )
                    _exportState.value = result
                }
            }
            com.example.model.ExportOutputFormat.MP4_VIDEO -> {
                val hwProfile = DevicePerformanceTuner.probeDevice(context)
                val safeConfig = DevicePerformanceTuner.sanitizeExportConfig(config, hwProfile)
                if (project.clips.any { it.transitionOut.isActive }) {
                    _exportState.value = ExportState.Exporting(
                        progressPercent = 0,
                        stageLabel = "Preparing transition frames...",
                        elapsedMs = 0L,
                        estimatedRemainingMs = null,
                        codecSummary = "${safeConfig.codecLabel} • ${safeConfig.audioBitrateKbps}kbps AAC",
                        bitrateMbps = safeConfig.targetBitrateMbps()
                    )
                    progressJob = scope.launch {
                        TransitionBoundaryFrameCache.warmForClips(context, project.clips)
                        withContext(Dispatchers.Main) {
                            launchExportAttempt(
                                project = project,
                                config = safeConfig,
                                scope = scope,
                                attemptIndex = 0,
                                startedAtMs = startedAtMs
                            )
                        }
                    }
                } else {
                    launchExportAttempt(
                        project = project,
                        config = safeConfig,
                        scope = scope,
                        attemptIndex = 0,
                        startedAtMs = startedAtMs
                    )
                }
            }
        }
    }

    /**
     * Sequentially renders 16:9, 9:16, and 1:1 MP4 deliverables for the same timeline in 1 tap.
     */
    fun startBatchMultiRatioExport(
        project: StudioProject,
        baseConfig: ExportConfig,
        scope: CoroutineScope
    ) {
        if (project.clips.isEmpty()) {
            _exportState.value = ExportState.Error("Add at least one clip for batch export.")
            return
        }
        cancelExport()
        val startedAtMs = System.currentTimeMillis()
        val ratios = listOf(
            AspectRatioOption.RATIO_16_9,
            AspectRatioOption.RATIO_9_16,
            AspectRatioOption.RATIO_1_1
        )
        val hwProfile = DevicePerformanceTuner.probeDevice(context)
        val safeConfig = DevicePerformanceTuner.sanitizeExportConfig(
            baseConfig.copy(outputFormat = com.example.model.ExportOutputFormat.MP4_VIDEO),
            hwProfile
        )

        progressJob = scope.launch {
            var totalBytes = 0L
            var lastShareUri = ""
            var lastSavedUri = ""
            var lastFileName = ""
            for ((idx, ratio) in ratios.withIndex()) {
                val batchProj = project.copy(
                    title = "${project.title}_${ratio.id}",
                    aspectRatio = ratio
                )
                val outcome = exportSingleMp4ForBatch(
                    project = batchProj,
                    config = safeConfig,
                    scope = scope,
                    batchIndex = idx,
                    batchTotal = ratios.size,
                    batchLabel = ratio.label,
                    startedAtMs = startedAtMs
                )
                if (outcome is ExportState.Success) {
                    totalBytes += outcome.sizeBytes
                    lastShareUri = outcome.shareUriString
                    lastSavedUri = outcome.outputUriString
                    lastFileName = outcome.fileName
                } else if (outcome is ExportState.Error) {
                    _exportState.value = outcome
                    return@launch
                }
            }
            val elapsed = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(100L)
            _exportState.value = ExportState.Success(
                outputUriString = lastSavedUri,
                shareUriString = lastShareUri,
                fileName = "3 Ratios Exported (16:9, 9:16, 1:1) • $lastFileName",
                sizeBytes = totalBytes,
                resolutionLabel = safeConfig.resolutionLabel,
                fps = safeConfig.fps,
                autoEnhanced = safeConfig.autoEnhanceQuality,
                codecLabel = "Batch ${safeConfig.codecLabel} (3 MP4s)",
                dimensionsLabel = "16:9 + 9:16 + 1:1",
                durationRenderMs = elapsed
            )
        }
    }

    private suspend fun exportSingleMp4ForBatch(
        project: StudioProject,
        config: ExportConfig,
        scope: CoroutineScope,
        batchIndex: Int,
        batchTotal: Int,
        batchLabel: String,
        startedAtMs: Long
    ): ExportState = kotlinx.coroutines.suspendCancellableCoroutine { cont ->
        val composition = runCatching {
            buildComposition(
                project = project,
                exportResolutionHeight = config.resolutionHeight,
                exportFps = config.fps,
                autoEnhanceOnExport = config.autoEnhanceQuality,
                smartHdrOnExport = config.smartHdr,
                highPrecisionOverlays = config.highPrecisionOverlays
            )
        }.getOrNull()
        if (composition == null) {
            cont.resumeWith(Result.success(ExportState.Error("Failed preparing batch ratio $batchLabel.")))
            return@suspendCancellableCoroutine
        }

        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeTitle = project.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "CreateEdit" }
        val fileName = "${safeTitle}_${config.resolutionLabel}_${config.fps}fps_$timestamp.mp4"
        val tempOutFile = File(exportsDir, fileName)
        if (tempOutFile.exists()) tempOutFile.delete()

        val batchMime = if (config.useHevc) MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264
        val batchBitrateBps = clampBitrateToHardwareRange(
            mimeType = batchMime,
            requestedBps = config.targetVideoBitrateBps(),
            width = config.outputDimensionsFor(project.aspectRatio).first,
            height = config.outputDimensionsFor(project.aspectRatio).second
        )
        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setEnableFallback(true)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(batchBitrateBps)
                    .setBitrateMode(android.media.MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)
                    .build()
            )
            .build()
        val vfp = DefaultVideoFrameProcessor.Factory.Builder()
            .setGlObjectsProvider(SafeSdrGlObjectsProvider())
            .build()

        var poller: Job? = null
        val transformer = Transformer.Builder(context)
            .setEncoderFactory(encoderFactory)
            .setVideoFrameProcessorFactory(vfp)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setVideoMimeType(batchMime)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    poller?.cancel()
                    activeTransformer = null
                    scope.launch(Dispatchers.IO) {
                        val savedUri = saveToMediaStore(tempOutFile, fileName)
                        val shareUri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            tempOutFile
                        )
                        if (cont.isActive) {
                            cont.resumeWith(
                                Result.success(
                                    ExportState.Success(
                                        outputUriString = (savedUri ?: shareUri).toString(),
                                        shareUriString = shareUri.toString(),
                                        fileName = fileName,
                                        sizeBytes = tempOutFile.length(),
                                        resolutionLabel = config.resolutionLabel,
                                        fps = config.fps,
                                        autoEnhanced = config.autoEnhanceQuality
                                    )
                                )
                            )
                        }
                    }
                }

                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    poller?.cancel()
                    activeTransformer = null
                    if (cont.isActive) {
                        cont.resumeWith(Result.success(ExportState.Error(exportException.localizedMessage ?: "Batch $batchLabel failed.")))
                    }
                }
            })
            .build()

        activeTransformer = transformer
        try {
            transformer.start(composition, tempOutFile.absolutePath)
        } catch (e: Exception) {
            activeTransformer = null
            if (cont.isActive) {
                cont.resumeWith(Result.success(ExportState.Error(e.localizedMessage ?: "Failed starting batch $batchLabel.")))
            }
            return@suspendCancellableCoroutine
        }

        val holder = ProgressHolder()
        poller = scope.launch(Dispatchers.Main) {
            while (isActive && cont.isActive) {
                val st = transformer.getProgress(holder)
                val itemPct = if (st == Transformer.PROGRESS_STATE_AVAILABLE) holder.progress.coerceIn(0, 99) else 0
                val overallPct = (((batchIndex * 100) + itemPct) / batchTotal).coerceIn(0, 99)
                _exportState.value = ExportState.Exporting(
                    progressPercent = overallPct,
                    stageLabel = "Batch Export ${batchIndex + 1}/$batchTotal ($batchLabel)...",
                    elapsedMs = System.currentTimeMillis() - startedAtMs,
                    estimatedRemainingMs = null,
                    codecSummary = "${config.codecLabel} • Batch Queue",
                    bitrateMbps = batchBitrateBps / 1_000_000f
                )
                delay(160L)
            }
        }
        cont.invokeOnCancellation {
            poller.cancel()
            activeTransformer = null
            runCatching { transformer.cancel() }
        }
    }

    private fun launchExportAttempt(
        project: StudioProject,
        config: ExportConfig,
        scope: CoroutineScope,
        attemptIndex: Int,
        startedAtMs: Long
    ) {
        val isFallbackRetry = attemptIndex > 0
        val useHdrExport = config.hdr10BitHlg && Build.VERSION.SDK_INT >= 33
        val composition = runCatching {
            buildComposition(
                project = project,
                exportResolutionHeight = config.resolutionHeight,
                exportFps = config.fps,
                autoEnhanceOnExport = config.autoEnhanceQuality,
                smartHdrOnExport = config.smartHdr,
                highPrecisionOverlays = config.highPrecisionOverlays,
                hdr10BitHlg = useHdrExport
            )
        }.getOrNull() ?: run {
            _exportState.value = ExportState.Error("Could not prepare export pipeline for these clips.")
            return
        }

        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeTitle = project.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "CreateEdit" }
        val fileName = "${safeTitle}_${config.resolutionLabel}_${config.fps}fps_$timestamp.mp4"
        val tempOutFile = File(exportsDir, fileName)
        if (tempOutFile.exists()) tempOutFile.delete()

        val (outW, outH) = config.outputDimensionsFor(project.aspectRatio)
        val dimensionsLabel = "${outW}×${outH}"
        val codecSummary = "${config.codecLabel} • ${config.audioBitrateKbps}kbps AAC"
        val bitrateMbps = config.targetBitrateMbps()

        val initialLabel = when {
            isFallbackRetry -> "Hardware-safe retry: ${config.resolutionLabel} ${config.fps}fps H.264 MP4..."
            config.autoEnhanceQuality -> "Auto-Enhancing & preparing ${config.resolutionLabel} ${config.fps}fps MP4..."
            else -> "Preparing ${config.resolutionLabel} ${config.fps}fps MP4 pipeline..."
        }
        _exportState.value = ExportState.Exporting(
            progressPercent = 0,
            stageLabel = initialLabel,
            elapsedMs = System.currentTimeMillis() - startedAtMs,
            estimatedRemainingMs = null,
            codecSummary = codecSummary,
            bitrateMbps = bitrateMbps
        )

        val targetVideoMime = if (config.useHevc || useHdrExport) MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264
        val rawBitrateBps = if (isFallbackRetry) {
            config.targetVideoBitrateBps().coerceAtMost(42_000_000)
        } else {
            config.targetVideoBitrateBps()
        }
        val effectiveBitrateBps = clampBitrateToHardwareRange(
            mimeType = targetVideoMime,
            requestedBps = rawBitrateBps,
            width = outW,
            height = outH
        )

        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setEnableFallback(true)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate(effectiveBitrateBps)
                    .setBitrateMode(android.media.MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)
                    .build()
            )
            .build()

        val vfpBuilder = DefaultVideoFrameProcessor.Factory.Builder()
        if (!useHdrExport) {
            vfpBuilder.setGlObjectsProvider(SafeSdrGlObjectsProvider())
        }
        val videoFrameProcessorFactory = vfpBuilder.build()

        val transformerBuilder = Transformer.Builder(context)
            .setEncoderFactory(encoderFactory)
            .setVideoFrameProcessorFactory(videoFrameProcessorFactory)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setVideoMimeType(targetVideoMime)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    progressJob?.cancel()
                    activeTransformer = null
                    val renderElapsedMs = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(100L)
                    scope.launch {
                        val savedUri = saveToMediaStore(tempOutFile, fileName)
                        val shareUri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            tempOutFile
                        )
                        _exportState.value = ExportState.Success(
                            outputUriString = (savedUri ?: shareUri).toString(),
                            shareUriString = shareUri.toString(),
                            fileName = fileName,
                            sizeBytes = tempOutFile.length(),
                            resolutionLabel = config.resolutionLabel,
                            fps = config.fps,
                            autoEnhanced = config.autoEnhanceQuality,
                            codecLabel = "${config.codecLabel} MP4",
                            dimensionsLabel = dimensionsLabel,
                            durationRenderMs = renderElapsedMs,
                            usedFallbackCodec = isFallbackRetry
                        )
                    }
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    progressJob?.cancel()
                    activeTransformer = null
                    // Automatic multi-step hardware resilience: 10-bit HLG -> 4K HEVC -> 4K H.264 -> 1080p H.264
                    if (attemptIndex < 2 && config.hdr10BitHlg) {
                        val sdrFallback = config.copy(hdr10BitHlg = false, useHevc = false)
                        launchExportAttempt(
                            project = project,
                            config = sdrFallback,
                            scope = scope,
                            attemptIndex = attemptIndex + 1,
                            startedAtMs = startedAtMs
                        )
                        return
                    }
                    if (attemptIndex < 2 && config.useHevc) {
                        val h264Fallback = config.copy(useHevc = false)
                        launchExportAttempt(
                            project = project,
                            config = h264Fallback,
                            scope = scope,
                            attemptIndex = attemptIndex + 1,
                            startedAtMs = startedAtMs
                        )
                        return
                    }
                    if (attemptIndex < 2 && config.resolutionHeight > 1080) {
                        val safe1080Fallback = config.copy(
                            resolutionHeight = 1080,
                            useHevc = false
                        )
                        launchExportAttempt(
                            project = project,
                            config = safe1080Fallback,
                            scope = scope,
                            attemptIndex = attemptIndex + 1,
                            startedAtMs = startedAtMs
                        )
                        return
                    }
                    _exportState.value = ExportState.Error(
                        exportException.localizedMessage
                            ?: "Export failed during encoding. Try 1080p 60fps H.264 MP4 if this device encoder limits 4K."
                    )
                }
            })

        val transformer = transformerBuilder.build()
        activeTransformer = transformer

        try {
            transformer.start(composition, tempOutFile.absolutePath)
        } catch (e: Exception) {
            activeTransformer = null
            _exportState.value = ExportState.Error(
                e.localizedMessage ?: "Unable to start MP4 export pipeline on this device."
            )
            return
        }

        val progressHolder = ProgressHolder()
        progressJob = scope.launch {
            while (isActive) {
                val state = transformer.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    val pct = progressHolder.progress.coerceIn(0, 99)
                    val elapsedMs = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(1L)
                    val etaMs = if (pct in 4..98) {
                        ((elapsedMs.toDouble() / pct.toDouble()) * (100 - pct)).toLong().coerceAtLeast(500L)
                    } else null
                    val stage = when {
                        config.autoEnhanceQuality && pct < 32 ->
                            "Auto-enhancing HDR & detail ($dimensionsLabel • ${config.fps}fps)..."
                        pct < 88 ->
                            "Rendering ${config.resolutionLabel} ${config.fps}fps MP4 ($dimensionsLabel)..."
                        else ->
                            "Muxing ${config.audioBitrateKbps}kbps AAC & finalizing MP4..."
                    }
                    _exportState.value = ExportState.Exporting(
                        progressPercent = pct,
                        stageLabel = stage,
                        elapsedMs = elapsedMs,
                        estimatedRemainingMs = etaMs,
                        codecSummary = codecSummary,
                        bitrateMbps = bitrateMbps
                    )
                }
                delay(150L)
            }
        }
    }

    fun cancelExport() {
        progressJob?.cancel()
        progressJob = null
        activeTransformer?.cancel()
        activeTransformer = null
    }

    fun release() {
        cancelExport()
        audioDurationCache.clear()
    }

    fun resetExportState() {
        _exportState.value = ExportState.Idle
    }

    /**
     * Clamps a requested custom bitrate to the device's hardware video encoder advertised range
     * so ultra-high 4K custom bitrates never fail encoder initialization or drop frames.
     */
    private fun clampBitrateToHardwareRange(
        mimeType: String,
        requestedBps: Int,
        width: Int,
        height: Int
    ): Int {
        val safeRequested = requestedBps.coerceIn(2_000_000, 85_000_000)
        return runCatching {
            val codecList = android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS)
            val bestRange = codecList.codecInfos
                .asSequence()
                .filter { it.isEncoder && it.supportedTypes.any { t -> t.equals(mimeType, ignoreCase = true) } }
                .mapNotNull { info ->
                    runCatching {
                        val vCaps = info.getCapabilitiesForType(mimeType).videoCapabilities ?: return@runCatching null
                        if (vCaps.isSizeSupported(width, height) || vCaps.isSizeSupported(height, width)) {
                            vCaps.bitrateRange
                        } else null
                    }.getOrNull()
                }
                .maxByOrNull { it.upper }
            if (bestRange != null) {
                safeRequested.coerceIn(bestRange.lower, bestRange.upper)
            } else {
                safeRequested
            }
        }.getOrDefault(safeRequested)
    }

    private suspend fun saveToMediaStore(sourceFile: File, displayName: String): Uri? =
        withContext(Dispatchers.IO) {
            if (!sourceFile.exists()) return@withContext null
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext null

            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/CreateEdit")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching null

                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                }
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            }.getOrNull()
        }

    private val audioDurationCache = java.util.concurrent.ConcurrentHashMap<String, Long>()

    private fun extractDurationMs(uriString: String): Long {
        if (audioDurationCache.size > 256) {
            audioDurationCache.clear()
        }
        val parsedUri = Uri.parse(uriString)
        val parsedPath = parsedUri.path
        val fileLen = if (parsedUri.scheme == "file" && !parsedPath.isNullOrEmpty()) {
            runCatching { File(parsedPath).length() }.getOrDefault(0L)
        } else -1L
        val cacheKey = if (fileLen >= 0L) "$uriString#$fileLen" else uriString
        audioDurationCache[cacheKey]?.let { return it }
        val retriever = android.media.MediaMetadataRetriever()
        val duration = try {
            if (parsedUri.scheme == "file" && parsedUri.path != null) {
                retriever.setDataSource(parsedUri.path)
            } else {
                retriever.setDataSource(context, parsedUri)
            }
            retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 16_000L
        } catch (_: Exception) {
            16_000L
        } finally {
            runCatching { retriever.release() }
        }
        audioDurationCache[cacheKey] = duration
        return duration
    }
}
