package com.example

import com.example.data.ClipEntity
import com.example.data.OverlayClipEntity
import com.example.data.ProjectDao
import com.example.data.ProjectEntity
import com.example.data.ProjectRepository
import com.example.data.ProjectWithClips
import com.example.data.TextOverlayEntity
import com.example.model.AspectRatioOption
import com.example.model.ChromaKeyColor
import com.example.model.ChromaKeyConfig
import com.example.model.ClipSegment
import com.example.model.ColorFilterPreset
import com.example.model.OverlayClipSegment
import com.example.model.StabilizationConfig
import com.example.model.StabilizationPreset
import com.example.model.StabilizationSample
import com.example.model.StudioProject
import com.example.model.TextAnimationPreset
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import com.example.model.TransformKeyframe
import com.example.model.TransitionConfig
import com.example.model.TransitionEasing
import com.example.model.TransitionPreset
import com.example.model.VisualEffectPreset
import com.example.model.VolumeKeyframe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectRepositoryUnitTest {

    private class InMemoryProjectDao : ProjectDao {
        private val projects = linkedMapOf<String, ProjectEntity>()
        private val clipsByProject = linkedMapOf<String, MutableList<ClipEntity>>()
        private val overlaysByProject = linkedMapOf<String, MutableList<OverlayClipEntity>>()
        private val textOverlaysByProject = linkedMapOf<String, MutableList<TextOverlayEntity>>()
        private val state = MutableStateFlow<List<ProjectWithClips>>(emptyList())

        private fun emitSnapshot() {
            state.value = projects.values
                .sortedByDescending { it.updatedAtMs }
                .map { proj ->
                    ProjectWithClips(
                        project = proj,
                        clips = clipsByProject[proj.id]?.toList() ?: emptyList(),
                        overlayClips = overlaysByProject[proj.id]?.toList() ?: emptyList(),
                        textOverlays = textOverlaysByProject[proj.id]?.toList() ?: emptyList()
                    )
                }
        }

        override fun observeAllProjectsWithClips(): Flow<List<ProjectWithClips>> = state

        override fun searchProjectsWithClips(query: String): Flow<List<ProjectWithClips>> =
            state.map { list ->
                list.filter {
                    it.project.title.contains(query, ignoreCase = true) ||
                        it.project.notes.contains(query, ignoreCase = true)
                }
            }

        override suspend fun getMostRecentProjectWithClips(): ProjectWithClips? =
            state.value.firstOrNull()

        override suspend fun getProjectWithClips(projectId: String): ProjectWithClips? =
            projects[projectId]?.let { proj ->
                ProjectWithClips(
                    project = proj,
                    clips = clipsByProject[projectId]?.toList() ?: emptyList(),
                    overlayClips = overlaysByProject[projectId]?.toList() ?: emptyList(),
                    textOverlays = textOverlaysByProject[projectId]?.toList() ?: emptyList()
                )
            }

        override suspend fun getProjectCount(): Int = projects.size

        override suspend fun upsertProject(project: ProjectEntity) {
            projects[project.id] = project
            emitSnapshot()
        }

        override suspend fun insertClips(clips: List<ClipEntity>) {
            clips.groupBy { it.projectId }.forEach { (projId, list) ->
                val target = clipsByProject.getOrPut(projId) { mutableListOf() }
                target.addAll(list)
            }
            emitSnapshot()
        }

        override suspend fun insertOverlayClips(overlays: List<OverlayClipEntity>) {
            overlays.groupBy { it.projectId }.forEach { (projId, list) ->
                val target = overlaysByProject.getOrPut(projId) { mutableListOf() }
                target.addAll(list)
            }
            emitSnapshot()
        }

        override suspend fun insertTextOverlays(textOverlays: List<TextOverlayEntity>) {
            textOverlays.groupBy { it.projectId }.forEach { (projId, list) ->
                val target = textOverlaysByProject.getOrPut(projId) { mutableListOf() }
                target.addAll(list)
            }
            emitSnapshot()
        }

        override suspend fun updateResumeState(
            projectId: String,
            playheadMs: Long,
            selectedClipId: String?,
            updatedAtMs: Long
        ) {
            val existing = projects[projectId] ?: return
            projects[projectId] = existing.copy(
                lastPlayheadMs = playheadMs,
                selectedClipId = selectedClipId,
                updatedAtMs = updatedAtMs
            )
            emitSnapshot()
        }

        override suspend fun deleteClipsForProject(projectId: String) {
            clipsByProject.remove(projectId)
            emitSnapshot()
        }

        override suspend fun deleteOverlayClipsForProject(projectId: String) {
            overlaysByProject.remove(projectId)
            emitSnapshot()
        }

        override suspend fun deleteTextOverlaysForProject(projectId: String) {
            textOverlaysByProject.remove(projectId)
            emitSnapshot()
        }

        override suspend fun deleteProjectById(projectId: String) {
            projects.remove(projectId)
            clipsByProject.remove(projectId)
            overlaysByProject.remove(projectId)
            textOverlaysByProject.remove(projectId)
            emitSnapshot()
        }
    }

    @Test
    fun saveLoadResumeDuplicateAndDeleteMultipleProjects() = runTest {
        val repository = ProjectRepository(InMemoryProjectDao())

        val clip1 = ClipSegment(
            id = "clip-1",
            uriString = "file:///media/scene1.mp4",
            displayName = "Scene 1",
            sourceDurationMs = 10_000L,
            trimStartMs = 1_000L,
            trimEndMs = 8_000L,
            speed = 1.5f,
            volume = 0.85f,
            filterPreset = ColorFilterPreset.CINEMATIC,
            filterIntensity = 0.9f,
            effectPreset = VisualEffectPreset.VIGNETTE,
            chromaKey = ChromaKeyConfig(
                enabled = true,
                keyColor = ChromaKeyColor.CUSTOM,
                customKeyColorHex = 0xFF22CC44,
                sensitivity = 0.4f,
                smoothness = 0.15f,
                spillSuppression = 0.60f,
                backdropColorHex = 0xFF000000
            ),
            stabilization = StabilizationConfig(
                enabled = true,
                preset = StabilizationPreset.CINEMATIC,
                strength = 0.90f,
                maxCropFraction = 0.14f,
                lockHorizon = true,
                samples = listOf(
                    StabilizationSample(timeMs = 1_000L, shakeX = 0.015f, shakeY = -0.012f, shakeRollDeg = 0.6f),
                    StabilizationSample(timeMs = 4_000L, shakeX = -0.018f, shakeY = 0.010f, shakeRollDeg = -0.5f)
                ),
                shakeReductionPercent = 76
            ),
            transitionOut = TransitionConfig(
                preset = TransitionPreset.ZOOM_OUT,
                durationMs = 800L,
                easing = TransitionEasing.PUNCH,
                intensity = 1.35f,
                edgeSoftness = 0.12f
            ),
            volumeKeyframes = listOf(
                VolumeKeyframe(id = "ck-1", timeMs = 0L, volume = 0.0f),
                VolumeKeyframe(id = "ck-2", timeMs = 1_500L, volume = 0.85f)
            ),
            transformKeyframes = listOf(
                TransformKeyframe(id = "tk-1", timeMs = 0L, scale = 1.0f, positionX = -0.1f, positionY = 0.0f, opacity = 0.5f),
                TransformKeyframe(id = "tk-2", timeMs = 3_000L, scale = 1.35f, positionX = 0.12f, positionY = -0.05f, opacity = 1.0f)
            )
        )
        val clip2 = ClipSegment(
            id = "clip-2",
            uriString = "file:///media/title.png",
            displayName = "Title Card",
            isImage = true,
            sourceDurationMs = 5_000L,
            trimStartMs = 0L,
            trimEndMs = 4_000L,
            isMuted = true,
            filterPreset = ColorFilterPreset.CYBER_NEON,
            effectPreset = VisualEffectPreset.CHROMATIC_GLITCH
        )
        val pipOverlay = OverlayClipSegment(
            id = "pip-1",
            uriString = "file:///media/cam_reaction.mp4",
            displayName = "Reaction Cam",
            sourceDurationMs = 6_000L,
            trimStartMs = 500L,
            trimEndMs = 4_500L,
            timelineStartMs = 1_000L,
            scale = 0.36f,
            positionX = 0.55f,
            positionY = -0.45f,
            opacity = 0.92f,
            isMuted = false,
            volume = 0.65f
        )

        val titleOverlay = TextOverlayItem(
            id = "txt-1",
            text = "NEON NIGHTS",
            font = TextTitleFont.BEBAS_NEUE,
            fontSizeSp = 56f,
            textColorHex = 0xFFFACC15,
            outlineColorHex = 0xFF000000,
            outlineWidthDp = 5.5f,
            backgroundColorHex = 0xCC0F172A,
            positionX = 0.05f,
            positionY = -0.45f,
            startTimeMs = 500L,
            durationMs = 2_800L,
            entryAnimation = TextAnimationPreset.POP_SCALE,
            exitAnimation = TextAnimationPreset.SLIDE_DOWN,
            animationDurationMs = 400L
        )

        val project1 = StudioProject(
            id = "p-1",
            title = "Neon Montage",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            audioTrackTitle = "Cyber Drift Synth",
            audioTrackUriString = "file:///audio/cyber.wav",
            audioVolume = 0.7f,
            audioStartOffsetMs = 1_200L,
            bgmVolumeKeyframes = listOf(
                VolumeKeyframe(id = "bk-1", timeMs = 0L, volume = 0.7f),
                VolumeKeyframe(id = "bk-2", timeMs = 2_000L, volume = 0.22f),
                VolumeKeyframe(id = "bk-3", timeMs = 5_000L, volume = 0.7f)
            ),
            clips = listOf(clip1, clip2),
            overlayClips = listOf(pipOverlay),
            textOverlays = listOf(titleOverlay),
            lastPlayheadMs = 2_400L,
            selectedClipId = "clip-2",
            notes = "Final color pass"
        )
        val project2 = StudioProject(
            id = "p-2",
            title = "Travel Vlog",
            aspectRatio = AspectRatioOption.RATIO_16_9,
            clips = listOf(clip1.copy(id = "clip-3", filterPreset = ColorFilterPreset.NOIR)),
            lastPlayheadMs = 1_200L,
            selectedClipId = "clip-3"
        )

        repository.saveProject(project1)
        Thread.sleep(5)
        repository.saveProject(project2)

        assertEquals(2, repository.getProjectCount())

        val loaded1 = repository.getProject("p-1")
        assertNotNull(loaded1)
        loaded1!!
        assertEquals("Neon Montage", loaded1.title)
        assertEquals(AspectRatioOption.RATIO_9_16, loaded1.aspectRatio)
        assertEquals(2_400L, loaded1.lastPlayheadMs)
        assertEquals("clip-2", loaded1.selectedClipId)
        assertEquals("Final color pass", loaded1.notes)
        assertEquals(2, loaded1.clips.size)
        assertEquals(ColorFilterPreset.CINEMATIC, loaded1.clips[0].filterPreset)
        assertEquals(VisualEffectPreset.VIGNETTE, loaded1.clips[0].effectPreset)
        assertTrue(loaded1.clips[0].chromaKey.enabled)
        assertEquals(ChromaKeyColor.CUSTOM, loaded1.clips[0].chromaKey.keyColor)
        assertEquals(0xFF22CC44L, loaded1.clips[0].chromaKey.customKeyColorHex)
        assertEquals(0.60f, loaded1.clips[0].chromaKey.spillSuppression, 0.002f)
        assertEquals(VisualEffectPreset.CHROMATIC_GLITCH, loaded1.clips[1].effectPreset)
        assertEquals(TransitionPreset.ZOOM_OUT, loaded1.clips[0].transitionOut.preset)
        assertEquals(800L, loaded1.clips[0].transitionOut.durationMs)
        assertEquals(TransitionEasing.PUNCH, loaded1.clips[0].transitionOut.easing)
        assertEquals(1.35f, loaded1.clips[0].transitionOut.intensity, 0.002f)
        assertEquals(0.12f, loaded1.clips[0].transitionOut.edgeSoftness, 0.002f)
        assertEquals(2, loaded1.clips[0].volumeKeyframes.size)
        assertEquals(0.0f, loaded1.clips[0].volumeKeyframes[0].volume, 0.001f)
        assertEquals(1_500L, loaded1.clips[0].volumeKeyframes[1].timeMs)
        assertEquals(2, loaded1.clips[0].transformKeyframes.size)
        assertEquals(1.35f, loaded1.clips[0].transformKeyframes[1].scale, 0.002f)
        assertEquals(0.12f, loaded1.clips[0].transformKeyframes[1].positionX, 0.002f)
        assertEquals(1_200L, loaded1.audioStartOffsetMs)
        assertEquals(1, loaded1.overlayClips.size)
        assertEquals("Reaction Cam", loaded1.overlayClips[0].displayName)
        assertEquals(0.36f, loaded1.overlayClips[0].scale, 0.002f)
        assertEquals(0.55f, loaded1.overlayClips[0].positionX, 0.002f)
        assertEquals(-0.45f, loaded1.overlayClips[0].positionY, 0.002f)
        assertEquals(0.92f, loaded1.overlayClips[0].opacity, 0.002f)
        assertEquals(1_000L, loaded1.overlayClips[0].timelineStartMs)
        assertEquals(1, loaded1.textOverlays.size)
        assertEquals("NEON NIGHTS", loaded1.textOverlays[0].text)
        assertEquals(TextTitleFont.BEBAS_NEUE, loaded1.textOverlays[0].font)
        assertEquals(TextAnimationPreset.POP_SCALE, loaded1.textOverlays[0].entryAnimation)
        assertEquals(TextAnimationPreset.SLIDE_DOWN, loaded1.textOverlays[0].exitAnimation)
        assertEquals(5.5f, loaded1.textOverlays[0].outlineWidthDp, 0.01f)
        assertEquals(3, loaded1.bgmVolumeKeyframes.size)
        assertEquals(0.22f, loaded1.bgmVolumeKeyframes[1].volume, 0.001f)
        assertTrue(loaded1.clips[0].stabilization.enabled)
        assertEquals(StabilizationPreset.CINEMATIC, loaded1.clips[0].stabilization.preset)
        assertEquals(0.90f, loaded1.clips[0].stabilization.strength, 0.001f)
        assertEquals(2, loaded1.clips[0].stabilization.samples.size)
        assertEquals(76, loaded1.clips[0].stabilization.shakeReductionPercent)
        assertTrue(
            loaded1.appliedEffectLabels.containsAll(
                listOf(
                    "Cinematic", "Cinema Vignette", "Chroma Key", "Stabilized",
                    "1.5x", "Zoom Out", "BGM", "Vol Curve", "Keyframes", "PiP", "Text"
                )
            )
        )

        // Update resume state & verify latest project restores it
        repository.updateResumePosition("p-1", playheadMs = 4_150L, selectedClipId = "clip-1")
        val latest = repository.getMostRecentProject()
        assertEquals("p-1", latest?.id)
        assertEquals(4_150L, latest?.lastPlayheadMs)
        assertEquals("clip-1", latest?.selectedClipId)

        // Duplicate project into independent metadata record
        val copy = repository.duplicateProject(latest!!, copyTitle = "Neon Montage v2")
        assertNotEquals(latest.id, copy.id)
        assertEquals(2, copy.clips.size)
        assertEquals(TransitionPreset.ZOOM_OUT, copy.clips[0].transitionOut.preset)
        assertEquals(TransitionEasing.PUNCH, copy.clips[0].transitionOut.easing)
        assertEquals(800L, copy.clips[0].transitionOut.durationMs)
        assertEquals(2, copy.clips[0].volumeKeyframes.size)
        assertEquals(2, copy.clips[0].transformKeyframes.size)
        assertEquals(1_200L, copy.audioStartOffsetMs)
        assertEquals(1, copy.overlayClips.size)
        assertNotEquals(latest.overlayClips[0].id, copy.overlayClips[0].id)
        assertEquals(copy.id, copy.overlayClips[0].projectId)
        assertEquals(1, copy.textOverlays.size)
        assertNotEquals(latest.textOverlays[0].id, copy.textOverlays[0].id)
        assertEquals(copy.id, copy.textOverlays[0].projectId)
        assertEquals("NEON NIGHTS", copy.textOverlays[0].text)
        assertEquals(3, copy.bgmVolumeKeyframes.size)
        assertEquals(0.22f, copy.bgmVolumeKeyframes[1].volume, 0.001f)
        assertTrue(copy.clips[0].stabilization.enabled)
        assertEquals(2, copy.clips[0].stabilization.samples.size)
        assertNotEquals(latest.clips[0].id, copy.clips[0].id)
        assertEquals(copy.clips[0].id, copy.selectedClipId)
        assertEquals(3, repository.getProjectCount())

        // Search
        val hits = repository.searchProjects("v2").first()
        assertEquals(1, hits.size)
        assertEquals(copy.id, hits[0].id)

        // Delete
        repository.deleteProject("p-2")
        assertNull(repository.getProject("p-2"))
        assertEquals(2, repository.getProjectCount())
    }
}
