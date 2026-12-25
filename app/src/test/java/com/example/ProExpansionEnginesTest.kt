package com.example

import com.example.ai.VideoAutoCaptionEngine
import com.example.data.TimelinePayloadSerializer
import com.example.media.ObjectTrackerEngine
import com.example.media.PureKotlinGifEncoder
import com.example.media.SrtAndSpeechCaptionsEngine
import com.example.media.VideoReverseEngine
import com.example.model.CaptionVisualStyle
import com.example.model.TextBubblePreset
import com.example.model.AdditionalAudioTrack
import com.example.model.AdjustmentLayerClip
import com.example.model.AnimatedStickerMotion
import com.example.model.AspectRatioOption
import com.example.model.AutoReframeConfig
import com.example.model.ClipSegment
import com.example.model.ColorFilterPreset
import com.example.model.CompoundClipGroup
import com.example.model.CustomFontEntry
import com.example.model.ObjectTrackConfig
import com.example.model.ObjectTrackKeyframe
import com.example.model.OpticalFlowConfig
import com.example.model.StickerOverlayItem
import com.example.model.StickerPreset
import com.example.model.StudioProject
import com.example.model.TextTitleFont
import com.example.model.TrackedAttachmentType
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class ProExpansionEnginesTest {

    @Test
    fun reversePcmFrames_reversesStereoFramesWithoutSwappingChannels() {
        // 3 stereo 16-bit PCM frames (4 bytes per frame: L_lo, L_hi, R_lo, R_hi)
        val input = byteArrayOf(
            1, 2, 3, 4,       // frame 0
            10, 20, 30, 40,   // frame 1
            100, 101, 102, 103 // frame 2
        )
        val reversed = VideoReverseEngine.reversePcmFrames(input, bytesPerFrame = 4)
        val expected = byteArrayOf(
            100, 101, 102, 103, // frame 2
            10, 20, 30, 40,     // frame 1
            1, 2, 3, 4          // frame 0
        )
        assertArrayEquals(expected, reversed)
    }

    @Test
    fun srtParseAndExport_roundTripsCuesAndDetectsDevanagariFont() {
        val sampleSrt = """
            1
            00:00:01,250 --> 00:00:03,750
            Welcome to Create Edit

            2
            00:00:04,000 --> 00:00:06,500
            नमस्ते दोस्तों!
        """.trimIndent()

        val overlays = SrtAndSpeechCaptionsEngine.parseSrtToTextOverlays(
            srtContent = sampleSrt,
            projectId = "proj-1",
            startOrderIndex = 0
        )
        assertEquals(2, overlays.size)
        assertEquals("Welcome to Create Edit", overlays[0].text)
        assertEquals(1250L, overlays[0].startTimeMs)
        assertEquals(2500L, overlays[0].durationMs)
        assertEquals(TextTitleFont.POPPINS, overlays[0].font)

        assertEquals("नमस्ते दोस्तों!", overlays[1].text)
        assertEquals(4000L, overlays[1].startTimeMs)
        assertEquals(TextTitleFont.NOTO_DEVANAGARI, overlays[1].font)

        val exported = SrtAndSpeechCaptionsEngine.exportTextOverlaysToSrt(overlays)
        assertTrue(exported.contains("00:00:01,250 --> 00:00:03,750"))
        assertTrue(exported.contains("Welcome to Create Edit"))
        assertTrue(exported.contains("00:00:04,000 --> 00:00:06,500"))
        assertTrue(exported.contains("नमस्ते दोस्तों!"))
    }

    @Test
    fun objectTrackerEvaluateTrackAtMs_smoothlyInterpolatesAndClampsBounds() {
        val keyframes = listOf(
            ObjectTrackKeyframe(timeMs = 1000L, x = -0.5f, y = -0.2f, scale = 1.0f),
            ObjectTrackKeyframe(timeMs = 3000L, x = 0.5f, y = 0.6f, scale = 1.4f)
        )

        val before = ObjectTrackerEngine.evaluateTrackAtMs(keyframes, 200L)
        assertEquals(-0.5f, before.x, 0.0001f)
        assertEquals(-0.2f, before.y, 0.0001f)

        val mid = ObjectTrackerEngine.evaluateTrackAtMs(keyframes, 2000L)
        assertEquals(0.0f, mid.x, 0.001f)
        assertEquals(0.2f, mid.y, 0.001f)
        assertEquals(1.2f, mid.scale, 0.001f)

        val after = ObjectTrackerEngine.evaluateTrackAtMs(keyframes, 5000L)
        assertEquals(0.5f, after.x, 0.0001f)
        assertEquals(0.6f, after.y, 0.0001f)
    }

    @Test
    fun proExpansionModels_enforceReversalPlaybackUriAndTimingInvariants() {
        val clip = ClipSegment(
            id = "clip-1",
            projectId = "proj-pro",
            orderIndex = 0,
            uriString = "file:///tmp/demo.mp4",
            displayName = "Demo.mp4",
            sourceDurationMs = 8_000L,
            trimStartMs = 0L,
            trimEndMs = 8_000L,
            isReversed = true,
            reversedUriString = "file:///tmp/demo_rev.mp4",
            opticalFlow = OpticalFlowConfig(enabled = true, smoothness = 0.85f, targetFps = 60),
            autoReframe = AutoReframeConfig(
                enabled = true,
                targetRatio = AspectRatioOption.RATIO_9_16,
                smoothing = 0.8f,
                zoomPadding = 1.12f,
                keyframes = listOf(ObjectTrackKeyframe(0L, 0.1f, -0.05f, 1.12f))
            ),
            objectTrack = ObjectTrackConfig(
                enabled = true,
                targetLabel = "Hero",
                anchorX = 0.2f,
                anchorY = -0.1f,
                boxSize = 0.25f,
                attachmentType = TrackedAttachmentType.STICKER,
                attachedLayerId = "st-1",
                keyframes = listOf(ObjectTrackKeyframe(500L, 0.22f, -0.08f, 1.0f))
            )
        )

        assertEquals("file:///tmp/demo_rev.mp4", clip.playbackUriString)
        assertEquals("file:///tmp/demo.mp4", clip.copy(isReversed = false).playbackUriString)
        assertTrue(clip.opticalFlow.isActive)
        assertTrue(clip.autoReframe.isActive)
        assertTrue(clip.objectTrack.isActive)

        val adj = AdjustmentLayerClip(
            id = "adj-1",
            label = "Cinema Grade",
            startTimeMs = 500L,
            durationMs = 4_000L,
            filterPreset = ColorFilterPreset.CINEMATIC
        )
        assertEquals(4_500L, adj.endTimeMs)

        val extraAudio = AdditionalAudioTrack(
            id = "aud-2",
            title = "SFX Whoosh",
            uriString = "file:///tmp/whoosh.wav",
            startOffsetMs = 1_200L,
            durationMs = 2_000L
        )
        assertEquals(3_200L, extraAudio.endOffsetMs)

        val project = StudioProject(
            id = "proj-pro",
            title = "Pro Showcase",
            aspectRatio = AspectRatioOption.RATIO_9_16,
            clips = listOf(clip),
            stickerOverlays = listOf(
                StickerOverlayItem(
                    id = "st-1",
                    preset = StickerPreset.CUSTOM_IMAGE,
                    customImageUriString = "file:///tmp/dance.gif",
                    customLabel = "Dance GIF",
                    isAnimatedGif = true,
                    animatedMotion = AnimatedStickerMotion.BOUNCE,
                    attachedTrackClipId = "clip-1"
                )
            ),
            adjustmentLayers = listOf(adj),
            compoundGroups = listOf(
                CompoundClipGroup(id = "cmp-1", label = "Intro Group", clipIds = listOf("clip-1"))
            ),
            extraAudioTracks = listOf(extraAudio),
            customFonts = listOf(
                CustomFontEntry(id = "fnt-1", displayName = "Bollywood Bold", filePath = "/data/user/0/fonts/bb.ttf")
            ),
            coverFrameTimeMs = 2_400L,
            coverTitleText = "EPIC EDIT"
        )

        assertEquals(1, project.adjustmentLayers.size)
        assertEquals(1, project.compoundGroups.size)
        assertEquals(1, project.extraAudioTracks.size)
        assertEquals(1, project.customFonts.size)
        assertEquals(2_400L, project.coverFrameTimeMs)
        assertEquals("EPIC EDIT", project.coverTitleText)
    }

    @Test
    fun pureKotlinGifEncoder_writesValidGif89aHeaderNetscapeLoopAndTrailer() {
        val baos = ByteArrayOutputStream()
        val encoder = PureKotlinGifEncoder(out = baos, width = 16, height = 16)
        encoder.writeHeader()
        encoder.finish()

        val bytes = baos.toByteArray()
        val ascii = String(bytes, Charsets.ISO_8859_1)
        assertTrue("Expected GIF89a magic header", ascii.startsWith("GIF89a"))
        assertTrue("Expected NETSCAPE2.0 looping extension", ascii.contains("NETSCAPE2.0"))
        assertEquals("Expected 0x3B GIF trailer byte", 0x3B.toByte(), bytes.last())
    }

    @Test
    fun videoAutoCaptionEngine_parsesStructuredSchemaAndSegmentsLiveSpeech() {
        val structuredJson = """
            {"captions":[
              {"startMs":200,"endMs":1600,"text":"Aaj hum seekhenge"},
              {"startMs":1650,"endMs":3200,"text":"pro editing tips"}
            ]}
        """.trimIndent()
        val cues = VideoAutoCaptionEngine.parseTimedCaptionsJson(
            rawJson = structuredJson,
            clipTimelineOffsetMs = 1_000L,
            maxClipDurationMs = 10_000L
        )
        assertEquals(2, cues.size)
        assertEquals(1_200L, cues[0].startMs)
        assertEquals(2_600L, cues[0].endMs)
        assertEquals("Aaj hum seekhenge", cues[0].text)

        val speechCues = VideoAutoCaptionEngine.segmentRecognizedSpeechToCues(
            spokenText = "Create Edit makes smooth reels fast and easy",
            startTimelineMs = 500L,
            spokenDurationMs = 3_200L,
            wordsPerChunk = 4,
            maxTimelineDurationMs = 10_000L
        )
        assertEquals(2, speechCues.size)
        assertEquals("Create Edit makes smooth", speechCues[0].text)
        assertEquals("reels fast and easy", speechCues[1].text)
        assertEquals(500L, speechCues[0].startMs)
        assertTrue(speechCues[1].endMs > speechCues[1].startMs)

        val overlays = VideoAutoCaptionEngine.buildStyledOverlays(
            cues = speechCues,
            style = CaptionVisualStyle.KARAOKE_POP,
            bubble = TextBubblePreset.NONE,
            projectId = "proj-1",
            startingOrderIndex = 0
        )
        assertEquals(2, overlays.size)
        assertTrue(overlays[0].wordHighlightEnabled)
        assertEquals(
            listOf("ALL_MEDIA", "AUDIO_TRACKS", "VIDEO_CLIPS"),
            com.example.model.CaptionAudioSourceMode.entries.map { it.name }
        )
    }
}

