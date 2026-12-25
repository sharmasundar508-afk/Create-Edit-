package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ProjectRepository
import com.example.data.RaistarDatabase
import com.example.model.AspectRatioOption
import com.example.model.ChromaKeyColor
import com.example.model.ChromaKeyConfig
import com.example.model.ClipSegment
import com.example.model.ColorFilterPreset
import com.example.model.StudioProject
import com.example.model.VisualEffectPreset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RaistarRoomDatabaseTest {

    private lateinit var database: RaistarDatabase
    private lateinit var repository: ProjectRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = RaistarDatabase.createInMemory(context)
        repository = ProjectRepository(database.projectDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun saveAndLoadMultipleProjectsWithTimelineEditsAndEffects() = runTest {
        val clipA1 = ClipSegment(
            id = "clip-a1",
            uriString = "file:///data/media/intro.mp4",
            displayName = "Intro Shot",
            isImage = false,
            sourceDurationMs = 12_000L,
            trimStartMs = 1_500L,
            trimEndMs = 9_500L,
            speed = 1.5f,
            volume = 0.8f,
            isMuted = false,
            fadeInEnabled = true,
            fadeOutEnabled = false,
            filterPreset = ColorFilterPreset.CINEMATIC,
            filterIntensity = 0.9f,
            effectPreset = VisualEffectPreset.VIGNETTE,
            chromaKey = ChromaKeyConfig(
                enabled = true,
                keyColor = ChromaKeyColor.GREEN,
                sensitivity = 0.42f,
                smoothness = 0.18f,
                backdropColorHex = 0xFF1D4ED8
            )
        )
        val clipA2 = ClipSegment(
            id = "clip-a2",
            uriString = "file:///data/media/outro.png",
            displayName = "Outro Title",
            isImage = true,
            sourceDurationMs = 5_000L,
            trimStartMs = 0L,
            trimEndMs = 4_000L,
            speed = 1.0f,
            volume = 0f,
            isMuted = true,
            filterPreset = ColorFilterPreset.CYBER_NEON,
            filterIntensity = 0.75f,
            effectPreset = VisualEffectPreset.CHROMATIC_GLITCH
        )

        val projectA = StudioProject(
            id = "proj-a",
            title = "Cyberpunk Trailer",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            audioTrackTitle = "Cyber Drift Synth",
            audioTrackUriString = "file:///data/audio/cyber_drift.wav",
            audioVolume = 0.65f,
            audioLooping = true,
            clips = listOf(clipA1, clipA2),
            lastPlayheadMs = 3_400L,
            selectedClipId = "clip-a2",
            notes = "Director's cut vertical reel"
        )

        val clipB1 = ClipSegment(
            id = "clip-b1",
            uriString = "file:///data/media/vlog.mp4",
            displayName = "Street Vlog",
            sourceDurationMs = 20_000L,
            trimStartMs = 2_000L,
            trimEndMs = 18_000L,
            speed = 0.75f,
            filterPreset = ColorFilterPreset.NOIR,
            effectPreset = VisualEffectPreset.FILM_GRAIN
        )

        val projectB = StudioProject(
            id = "proj-b",
            title = "Tokyo Noir Vlog",
            aspectRatio = AspectRatioOption.RATIO_16_9,
            clips = listOf(clipB1),
            lastPlayheadMs = 5_100L,
            selectedClipId = "clip-b1",
            notes = "Slow-mo B&W pass"
        )

        repository.saveProject(projectA)
        Thread.sleep(5)
        repository.saveProject(projectB)

        val allProjects = repository.observeAllProjects().first()
        assertEquals(2, allProjects.size)
        // Ordered by updatedAtMs DESC -> projectB is most recent
        assertEquals("proj-b", allProjects[0].id)
        assertEquals("proj-a", allProjects[1].id)

        val loadedA = repository.getProject("proj-a")
        assertNotNull(loadedA)
        loadedA!!
        assertEquals("Cyberpunk Trailer", loadedA.title)
        assertEquals(AspectRatioOption.RATIO_9_16, loadedA.aspectRatio)
        assertEquals("Cyber Drift Synth", loadedA.audioTrackTitle)
        assertEquals(0.65f, loadedA.audioVolume, 0.001f)
        assertEquals(3_400L, loadedA.lastPlayheadMs)
        assertEquals("clip-a2", loadedA.selectedClipId)
        assertEquals("Director's cut vertical reel", loadedA.notes)
        assertEquals(2, loadedA.clips.size)

        val restoredFirst = loadedA.clips[0]
        assertEquals(1_500L, restoredFirst.trimStartMs)
        assertEquals(9_500L, restoredFirst.trimEndMs)
        assertEquals(1.5f, restoredFirst.speed, 0.001f)
        assertEquals(ColorFilterPreset.CINEMATIC, restoredFirst.filterPreset)
        assertEquals(0.9f, restoredFirst.filterIntensity, 0.001f)
        assertEquals(VisualEffectPreset.VIGNETTE, restoredFirst.effectPreset)
        assertTrue(restoredFirst.chromaKey.enabled)
        assertEquals(ChromaKeyColor.GREEN, restoredFirst.chromaKey.keyColor)
        assertEquals(0.42f, restoredFirst.chromaKey.sensitivity, 0.001f)
        assertEquals(0xFF1D4ED8, restoredFirst.chromaKey.backdropColorHex)

        val restoredSecond = loadedA.clips[1]
        assertEquals(1, restoredSecond.orderIndex)
        assertTrue(restoredSecond.isImage)
        assertTrue(restoredSecond.isMuted)
        assertEquals(VisualEffectPreset.CHROMATIC_GLITCH, restoredSecond.effectPreset)
    }

    @Test
    fun updateResumePositionAndDuplicateAndDeleteProject() = runTest {
        val originalClip = ClipSegment(
            id = "clip-orig",
            uriString = "file:///data/media/clip.mp4",
            displayName = "Main Clip",
            sourceDurationMs = 10_000L,
            trimStartMs = 500L,
            trimEndMs = 8_500L,
            speed = 2.0f,
            filterPreset = ColorFilterPreset.TEAL_ORANGE,
            effectPreset = VisualEffectPreset.ZOOM_PULSE
        )
        val original = StudioProject(
            id = "proj-orig",
            title = "Action Reel",
            clips = listOf(originalClip),
            lastPlayheadMs = 1_000L,
            selectedClipId = "clip-orig"
        )
        repository.saveProject(original)

        // Persist updated playhead position to resume later
        repository.updateResumePosition("proj-orig", playheadMs = 2_750L, selectedClipId = "clip-orig")
        val resumed = repository.getMostRecentProject()
        assertNotNull(resumed)
        assertEquals(2_750L, resumed!!.lastPlayheadMs)
        assertEquals("clip-orig", resumed.selectedClipId)

        // Duplicate project into an independent Room record
        val copy = repository.duplicateProject(resumed, copyTitle = "Action Reel v2")
        assertNotEquals(original.id, copy.id)
        assertEquals("Action Reel v2", copy.title)
        assertEquals(1, copy.clips.size)
        assertNotEquals(originalClip.id, copy.clips[0].id)
        assertEquals(ColorFilterPreset.TEAL_ORANGE, copy.clips[0].filterPreset)
        assertEquals(VisualEffectPreset.ZOOM_PULSE, copy.clips[0].effectPreset)
        assertEquals(copy.clips[0].id, copy.selectedClipId)

        // Search projects by title
        val searchHits = repository.searchProjects("v2").first()
        assertEquals(1, searchHits.size)
        assertEquals(copy.id, searchHits[0].id)

        // Deleting original leaves copy intact
        repository.deleteProject(original.id)
        assertNull(repository.getProject(original.id))
        assertNotNull(repository.getProject(copy.id))
        assertEquals(1, repository.getProjectCount())
    }
}
