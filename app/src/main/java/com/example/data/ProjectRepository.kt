package com.example.data

import com.example.media.AudioVolumeEnvelope
import com.example.media.StabilizationTrajectoryMath
import com.example.media.TransformKeyframeEngine
import com.example.model.AspectRatioOption
import com.example.model.ChromaKeyColor
import com.example.model.ChromaKeyConfig
import com.example.model.ClipSegment
import com.example.model.ColorFilterPreset
import com.example.model.OverlayClipSegment
import com.example.model.StabilizationConfig
import com.example.model.StabilizationPreset
import com.example.model.StudioProject
import com.example.model.TextAnimationPreset
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import com.example.model.TransitionConfig
import com.example.model.TransitionEasing
import com.example.model.TransitionPreset
import com.example.model.VisualEffectPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class ProjectRepository(private val projectDao: ProjectDao) {

    fun observeAllProjects(): Flow<List<StudioProject>> =
        projectDao.observeAllProjectsWithClips().map { list ->
            list.map { it.toDomain() }
        }

    fun searchProjects(query: String): Flow<List<StudioProject>> =
        if (query.isBlank()) {
            observeAllProjects()
        } else {
            projectDao.searchProjectsWithClips(query.trim()).map { list ->
                list.map { it.toDomain() }
            }
        }

    suspend fun getMostRecentProject(): StudioProject? =
        projectDao.getMostRecentProjectWithClips()?.toDomain()

    suspend fun getProject(projectId: String): StudioProject? =
        projectDao.getProjectWithClips(projectId)?.toDomain()

    suspend fun getProjectCount(): Int = projectDao.getProjectCount()

    suspend fun saveProject(project: StudioProject): StudioProject {
        val now = System.currentTimeMillis()
        val createdAt = if (project.createdAtMs > 0L) project.createdAtMs else now
        val savedProject = project.copy(
            createdAtMs = createdAt,
            updatedAtMs = now
        )
        val projectEntity = ProjectEntity(
            id = savedProject.id,
            title = savedProject.title,
            aspectRatioId = savedProject.aspectRatio.id,
            audioTrackTitle = savedProject.audioTrackTitle,
            audioTrackUriString = savedProject.audioTrackUriString,
            audioVolume = savedProject.audioVolume,
            audioLooping = savedProject.audioLooping,
            lastPlayheadMs = savedProject.lastPlayheadMs.coerceAtLeast(0L),
            selectedClipId = savedProject.selectedClipId,
            notes = savedProject.notes,
            createdAtMs = createdAt,
            updatedAtMs = now,
            bgmVolumeKeyframesData = AudioVolumeEnvelope.serialize(savedProject.bgmVolumeKeyframes),
            audioStartOffsetMs = savedProject.audioStartOffsetMs.coerceAtLeast(0L),
            autoEnhanceExport = savedProject.autoEnhanceExport,
            studioPayloadJson = TimelinePayloadSerializer.encode(savedProject)
        )
        val clipEntities = savedProject.clips.mapIndexed { index, clip ->
            ClipEntity(
                id = clip.id,
                projectId = savedProject.id,
                orderIndex = index,
                uriString = clip.uriString,
                displayName = clip.displayName,
                isImage = clip.isImage,
                sourceDurationMs = clip.sourceDurationMs,
                trimStartMs = clip.trimStartMs,
                trimEndMs = clip.trimEndMs,
                speed = clip.speed,
                volume = clip.volume,
                isMuted = clip.isMuted,
                fadeInEnabled = clip.fadeInEnabled,
                fadeOutEnabled = clip.fadeOutEnabled,
                filterPresetId = clip.filterPreset.id,
                filterIntensity = clip.filterIntensity,
                effectPresetId = clip.effectPreset.id,
                chromaEnabled = clip.chromaKey.enabled,
                chromaKeyColorId = clip.chromaKey.keyColor.id,
                chromaSensitivity = clip.chromaKey.sensitivity,
                chromaSmoothness = clip.chromaKey.smoothness,
                chromaBackdropHex = clip.chromaKey.backdropColorHex,
                transitionOutPresetId = clip.transitionOut.preset.id,
                transitionOutDurationMs = clip.transitionOut.durationMs.coerceIn(150L, 2500L),
                volumeKeyframesData = AudioVolumeEnvelope.serialize(clip.volumeKeyframes),
                stabilizationEnabled = clip.stabilization.enabled,
                stabilizationPresetId = clip.stabilization.preset.id,
                stabilizationStrength = clip.stabilization.strength.coerceIn(0f, 1f),
                stabilizationMaxCrop = clip.stabilization.maxCropFraction.coerceIn(0.04f, 0.20f),
                stabilizationLockHorizon = clip.stabilization.lockHorizon,
                stabilizationSamplesData = StabilizationTrajectoryMath.serializeSamples(clip.stabilization.samples),
                stabilizationReductionPct = clip.stabilization.shakeReductionPercent.coerceIn(0, 99),
                transformKeyframesData = TransformKeyframeEngine.serialize(clip.transformKeyframes),
                chromaCustomColorHex = clip.chromaKey.customKeyColorHex,
                chromaSpillSuppression = clip.chromaKey.spillSuppression.coerceIn(0f, 1f),
                transitionOutEasingId = clip.transitionOut.easing.id,
                transitionOutIntensity = clip.transitionOut.intensity.coerceIn(0.25f, 1.50f),
                transitionOutSoftness = clip.transitionOut.edgeSoftness.coerceIn(0.01f, 0.22f)
            )
        }
        val overlayEntities = savedProject.overlayClips.mapIndexed { index, overlay ->
            OverlayClipEntity(
                id = overlay.id,
                projectId = savedProject.id,
                orderIndex = index,
                uriString = overlay.uriString,
                displayName = overlay.displayName,
                isImage = overlay.isImage,
                sourceDurationMs = overlay.sourceDurationMs,
                trimStartMs = overlay.trimStartMs,
                trimEndMs = overlay.trimEndMs,
                timelineStartMs = overlay.timelineStartMs.coerceAtLeast(0L),
                scale = overlay.scale.coerceIn(0.15f, 1.0f),
                positionX = overlay.positionX.coerceIn(-0.95f, 0.95f),
                positionY = overlay.positionY.coerceIn(-0.95f, 0.95f),
                opacity = overlay.opacity.coerceIn(0f, 1f),
                cornerRadius = overlay.cornerRadius.coerceIn(0f, 0.4f),
                volume = overlay.volume.coerceIn(0f, 1.5f),
                isMuted = overlay.isMuted,
                transformKeyframesData = TransformKeyframeEngine.serialize(overlay.transformKeyframes)
            )
        }
        val textOverlayEntities = savedProject.textOverlays.mapIndexed { index, item ->
            TextOverlayEntity(
                id = item.id,
                projectId = savedProject.id,
                orderIndex = index,
                text = item.text,
                fontId = item.font.id,
                fontSizeSp = item.fontSizeSp.coerceIn(16f, 110f),
                textColorHex = item.textColorHex,
                outlineColorHex = item.outlineColorHex,
                outlineWidthDp = item.outlineWidthDp.coerceIn(0f, 14f),
                backgroundColorHex = item.backgroundColorHex,
                positionX = item.positionX.coerceIn(-0.90f, 0.90f),
                positionY = item.positionY.coerceIn(-0.90f, 0.90f),
                startTimeMs = item.startTimeMs.coerceAtLeast(0L),
                durationMs = item.durationMs.coerceAtLeast(400L),
                entryAnimationId = item.entryAnimation.id,
                exitAnimationId = item.exitAnimation.id,
                animationDurationMs = item.animationDurationMs.coerceIn(150L, 1500L)
            )
        }
        projectDao.saveProjectSnapshot(projectEntity, clipEntities, overlayEntities, textOverlayEntities)
        return savedProject
    }

    suspend fun updateResumePosition(
        projectId: String,
        playheadMs: Long,
        selectedClipId: String?
    ) {
        projectDao.updateResumeState(
            projectId = projectId,
            playheadMs = playheadMs.coerceAtLeast(0L),
            selectedClipId = selectedClipId,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    suspend fun duplicateProject(
        source: StudioProject,
        copyTitle: String = "${source.title} (Copy)"
    ): StudioProject {
        val now = System.currentTimeMillis()
        val newProjectId = UUID.randomUUID().toString()
        val oldToNewClipIds = mutableMapOf<String, String>()
        val clonedClips = source.clips.mapIndexed { index, clip ->
            val newClipId = UUID.randomUUID().toString()
            oldToNewClipIds[clip.id] = newClipId
            clip.copy(
                id = newClipId,
                projectId = newProjectId,
                orderIndex = index
            )
        }
        val clonedOverlays = source.overlayClips.mapIndexed { index, overlay ->
            overlay.copy(
                id = UUID.randomUUID().toString(),
                projectId = newProjectId,
                orderIndex = index
            )
        }
        val clonedTextOverlays = source.textOverlays.mapIndexed { index, text ->
            text.copy(
                id = UUID.randomUUID().toString(),
                projectId = newProjectId,
                orderIndex = index
            )
        }
        val clonedEffects = source.effectClips.mapIndexed { index, fx ->
            fx.copy(id = UUID.randomUUID().toString(), orderIndex = index)
        }
        val clonedStickers = source.stickerOverlays.mapIndexed { index, st ->
            st.copy(id = UUID.randomUUID().toString(), orderIndex = index)
        }
        val mappedSelectedClipId = source.selectedClipId?.let { oldToNewClipIds[it] }
            ?: clonedClips.firstOrNull()?.id

        val duplicated = source.copy(
            id = newProjectId,
            title = copyTitle.trim().ifBlank { "Untitled Copy" },
            clips = clonedClips,
            overlayClips = clonedOverlays,
            textOverlays = clonedTextOverlays,
            effectClips = clonedEffects,
            stickerOverlays = clonedStickers,
            models3D = source.models3D.map { it.copy(id = UUID.randomUUID().toString()) },
            selectedClipId = mappedSelectedClipId,
            createdAtMs = now,
            updatedAtMs = now
        )
        return saveProject(duplicated)
    }

    suspend fun deleteProject(projectId: String) {
        projectDao.deleteProjectById(projectId)
    }

    private fun ProjectWithClips.toDomain(): StudioProject {
        val ratio = AspectRatioOption.entries.find { it.id == project.aspectRatioId }
            ?: AspectRatioOption.ORIGINAL
        val domainClips = clips
            .sortedBy { it.orderIndex }
            .map { entity ->
                val filter = ColorFilterPreset.entries.find { it.id == entity.filterPresetId }
                    ?: ColorFilterPreset.ORIGINAL
                val effect = VisualEffectPreset.entries.find { it.id == entity.effectPresetId }
                    ?: VisualEffectPreset.NONE
                val keyColor = ChromaKeyColor.entries.find { it.id == entity.chromaKeyColorId }
                    ?: ChromaKeyColor.GREEN
                val transitionPreset = TransitionPreset.entries.find { it.id == entity.transitionOutPresetId }
                    ?: TransitionPreset.NONE
                val stabPreset = StabilizationPreset.entries.find { it.id == entity.stabilizationPresetId }
                    ?: StabilizationPreset.BALANCED
                val stabSamples = StabilizationTrajectoryMath.deserializeSamples(entity.stabilizationSamplesData)
                ClipSegment(
                    id = entity.id,
                    projectId = entity.projectId,
                    orderIndex = entity.orderIndex,
                    uriString = entity.uriString,
                    displayName = entity.displayName,
                    isImage = entity.isImage,
                    sourceDurationMs = entity.sourceDurationMs,
                    trimStartMs = entity.trimStartMs,
                    trimEndMs = entity.trimEndMs,
                    speed = entity.speed,
                    volume = entity.volume,
                    isMuted = entity.isMuted,
                    fadeInEnabled = entity.fadeInEnabled,
                    fadeOutEnabled = entity.fadeOutEnabled,
                    filterPreset = filter,
                    filterIntensity = entity.filterIntensity,
                    effectPreset = effect,
                    chromaKey = ChromaKeyConfig(
                        enabled = entity.chromaEnabled,
                        keyColor = keyColor,
                        customKeyColorHex = entity.chromaCustomColorHex,
                        sensitivity = entity.chromaSensitivity,
                        smoothness = entity.chromaSmoothness,
                        spillSuppression = entity.chromaSpillSuppression.coerceIn(0f, 1f),
                        backdropColorHex = entity.chromaBackdropHex
                    ),
                    stabilization = StabilizationConfig(
                        enabled = entity.stabilizationEnabled,
                        preset = stabPreset,
                        strength = entity.stabilizationStrength.coerceIn(0f, 1f),
                        maxCropFraction = entity.stabilizationMaxCrop.coerceIn(0.04f, 0.20f),
                        lockHorizon = entity.stabilizationLockHorizon,
                        samples = stabSamples,
                        shakeReductionPercent = entity.stabilizationReductionPct.coerceIn(0, 99)
                    ),
                    transitionOut = TransitionConfig(
                        preset = transitionPreset,
                        durationMs = entity.transitionOutDurationMs.coerceIn(150L, 2500L),
                        easing = TransitionEasing.entries.find { it.id == entity.transitionOutEasingId }
                            ?: TransitionEasing.SMOOTH,
                        intensity = entity.transitionOutIntensity.coerceIn(0.25f, 1.50f),
                        edgeSoftness = entity.transitionOutSoftness.coerceIn(0.01f, 0.22f)
                    ),
                    volumeKeyframes = AudioVolumeEnvelope.deserialize(entity.volumeKeyframesData),
                    transformKeyframes = TransformKeyframeEngine.deserialize(entity.transformKeyframesData)
                )
            }
        val domainOverlays = overlayClips
            .sortedBy { it.orderIndex }
            .map { ov ->
                OverlayClipSegment(
                    id = ov.id,
                    projectId = ov.projectId,
                    orderIndex = ov.orderIndex,
                    uriString = ov.uriString,
                    displayName = ov.displayName,
                    isImage = ov.isImage,
                    sourceDurationMs = ov.sourceDurationMs,
                    trimStartMs = ov.trimStartMs,
                    trimEndMs = ov.trimEndMs,
                    timelineStartMs = ov.timelineStartMs.coerceAtLeast(0L),
                    scale = ov.scale.coerceIn(0.15f, 1.0f),
                    positionX = ov.positionX.coerceIn(-0.95f, 0.95f),
                    positionY = ov.positionY.coerceIn(-0.95f, 0.95f),
                    opacity = ov.opacity.coerceIn(0f, 1f),
                    cornerRadius = ov.cornerRadius.coerceIn(0f, 0.4f),
                    volume = ov.volume.coerceIn(0f, 1.5f),
                    isMuted = ov.isMuted,
                    transformKeyframes = TransformKeyframeEngine.deserialize(ov.transformKeyframesData)
                )
            }
        val domainTextOverlays = textOverlays
            .sortedBy { it.orderIndex }
            .map { tx ->
                TextOverlayItem(
                    id = tx.id,
                    projectId = tx.projectId,
                    orderIndex = tx.orderIndex,
                    text = tx.text,
                    font = TextTitleFont.entries.find { it.id == tx.fontId } ?: TextTitleFont.BEBAS_NEUE,
                    fontSizeSp = tx.fontSizeSp.coerceIn(16f, 110f),
                    textColorHex = tx.textColorHex,
                    outlineColorHex = tx.outlineColorHex,
                    outlineWidthDp = tx.outlineWidthDp.coerceIn(0f, 14f),
                    backgroundColorHex = tx.backgroundColorHex,
                    positionX = tx.positionX.coerceIn(-0.90f, 0.90f),
                    positionY = tx.positionY.coerceIn(-0.90f, 0.90f),
                    startTimeMs = tx.startTimeMs.coerceAtLeast(0L),
                    durationMs = tx.durationMs.coerceAtLeast(400L),
                    entryAnimation = TextAnimationPreset.entries.find { it.id == tx.entryAnimationId }
                        ?: TextAnimationPreset.FADE,
                    exitAnimation = TextAnimationPreset.entries.find { it.id == tx.exitAnimationId }
                        ?: TextAnimationPreset.FADE,
                    animationDurationMs = tx.animationDurationMs.coerceIn(150L, 1500L)
                )
            }
        val decodedPayload = TimelinePayloadSerializer.decode(project.id, project.studioPayloadJson)
        val resolvedClips = if (decodedPayload != null && decodedPayload.clips.isNotEmpty()) {
            decodedPayload.clips
        } else {
            domainClips
        }
        val resolvedOverlays = if (decodedPayload != null && decodedPayload.overlayClips.isNotEmpty()) {
            decodedPayload.overlayClips
        } else {
            domainOverlays
        }
        val resolvedTextOverlays = if (decodedPayload != null && decodedPayload.textOverlays.isNotEmpty()) {
            decodedPayload.textOverlays
        } else {
            domainTextOverlays
        }
        val resolvedEffects = decodedPayload?.effectClips ?: emptyList()
        val resolvedStickers = decodedPayload?.stickerOverlays ?: emptyList()
        val resolvedNullObjects = decodedPayload?.nullObjects ?: emptyList()

        val validSelectedClipId = project.selectedClipId?.takeIf { id ->
            resolvedClips.any { it.id == id }
        } ?: resolvedClips.firstOrNull()?.id

        return StudioProject(
            id = project.id,
            title = project.title,
            aspectRatio = ratio,
            audioTrackTitle = project.audioTrackTitle,
            audioTrackUriString = decodedPayload?.audioTrackUriString ?: project.audioTrackUriString,
            audioVolume = project.audioVolume,
            audioLooping = decodedPayload?.audioLooping ?: project.audioLooping,
            audioStartOffsetMs = project.audioStartOffsetMs.coerceAtLeast(0L),
            bgmVolumeKeyframes = decodedPayload?.bgmVolumeKeyframes?.takeIf { it.isNotEmpty() }
                ?: AudioVolumeEnvelope.deserialize(project.bgmVolumeKeyframesData),
            clips = resolvedClips,
            overlayClips = resolvedOverlays,
            textOverlays = resolvedTextOverlays,
            effectClips = resolvedEffects,
            stickerOverlays = resolvedStickers,
            nullObjects = resolvedNullObjects,
            adjustmentLayers = decodedPayload?.adjustmentLayers ?: emptyList(),
            compoundGroups = decodedPayload?.compoundGroups ?: emptyList(),
            extraAudioTracks = decodedPayload?.extraAudioTracks ?: emptyList(),
            customFonts = decodedPayload?.customFonts ?: emptyList(),
            coverFrameTimeMs = decodedPayload?.coverFrameTimeMs ?: 0L,
            coverTitleText = decodedPayload?.coverTitleText ?: "",
            brandWatermark = decodedPayload?.brandWatermark ?: com.example.model.BrandWatermarkConfig(),
            vectorShapes = decodedPayload?.vectorShapes ?: emptyList(),
            camera3D = decodedPayload?.camera3D ?: com.example.model.Camera3DConfig(),
            models3D = decodedPayload?.models3D ?: emptyList(),
            loudnessStandard = decodedPayload?.loudnessStandard ?: com.example.media.LoudnessTargetStandard.OFF,
            loudnessGainFactor = decodedPayload?.loudnessGainFactor ?: 1.0f,
            autoEnhanceExport = project.autoEnhanceExport,
            lastPlayheadMs = project.lastPlayheadMs.coerceAtLeast(0L),
            selectedClipId = validSelectedClipId,
            notes = project.notes,
            createdAtMs = project.createdAtMs,
            updatedAtMs = project.updatedAtMs
        )
    }
}
