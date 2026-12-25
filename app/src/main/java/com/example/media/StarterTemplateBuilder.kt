package com.example.media

import android.content.Context
import com.example.model.AudioTrackItem
import com.example.model.QualityEnhanceConfig
import com.example.model.StarterProjectTemplate
import com.example.model.StudioProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Instantiates a playable, fully editable StudioProject from a StarterProjectTemplate,
 * generating on-device aspect-matched scene slates, transitions, color grading, titles,
 * stacked effects, animated stickers, and offline synthesized BGM with waveform peaks.
 */
object StarterTemplateBuilder {

    suspend fun buildProjectFromTemplate(
        context: Context,
        template: StarterProjectTemplate,
        audioLibrary: List<AudioTrackItem>
    ): StudioProject = withContext(Dispatchers.IO) {
        val projectId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val qualityConfig = QualityEnhanceConfig.fromPreset(template.qualityPreset)

        val clips = template.scenes.mapIndexed { idx, scene ->
            val baseClip = LocalMediaFactory.createTemplateSceneClip(
                context = context,
                projectId = projectId,
                orderIndex = idx,
                aspectRatio = template.aspectRatio,
                sceneTag = scene.sceneTag,
                headline = scene.headline,
                subtitle = scene.subtitle,
                startColorInt = scene.startColorInt,
                midColorInt = scene.midColorInt,
                endColorInt = scene.endColorInt,
                durationMs = scene.durationMs
            )
            baseClip.copy(
                transitionOut = scene.transitionOut,
                transformKeyframes = scene.transformKeyframes,
                colorGrading = template.colorGrading,
                qualityEnhance = qualityConfig
            )
        }

        val texts = template.textOverlays.mapIndexed { idx, overlay ->
            overlay.copy(
                id = UUID.randomUUID().toString(),
                projectId = projectId,
                orderIndex = idx
            )
        }

        val effects = template.effectClips.mapIndexed { idx, fx ->
            fx.copy(
                id = UUID.randomUUID().toString(),
                orderIndex = idx
            )
        }

        val stickers = template.stickerOverlays.mapIndexed { idx, st ->
            st.copy(
                id = UUID.randomUUID().toString(),
                orderIndex = idx
            )
        }

        val resolvedLibrary = audioLibrary.ifEmpty {
            OfflineAudioSynthesizer.getOrCreateLibrary(context)
        }
        val matchedTrack = resolvedLibrary.find { it.id == template.audioTrackId }
            ?: resolvedLibrary.firstOrNull()

        val bgmPeaks = if (matchedTrack != null) {
            AudioWaveformExtractor.extractWaveform(context, matchedTrack.uriString)
        } else {
            emptyList()
        }

        StudioProject(
            id = projectId,
            title = template.name,
            aspectRatio = template.aspectRatio,
            audioTrackTitle = matchedTrack?.title,
            audioTrackUriString = matchedTrack?.uriString,
            audioVolume = template.audioVolume,
            audioLooping = true,
            audioStartOffsetMs = 0L,
            bgmVolumeKeyframes = template.bgmVolumeKeyframes,
            bgmWaveformPeaks = bgmPeaks,
            clips = clips,
            overlayClips = emptyList(),
            textOverlays = texts,
            effectClips = effects,
            stickerOverlays = stickers,
            autoEnhanceExport = true,
            lastPlayheadMs = 0L,
            selectedClipId = clips.firstOrNull()?.id,
            notes = "Created from ${template.name} template — tap any clip or layer to customize.",
            createdAtMs = now,
            updatedAtMs = now
        )
    }
}
