package com.example

import com.example.media.AutoCaptionsAndLyricsEngine
import com.example.media.BeatDetectorEngine
import com.example.media.TransformKeyframeEngine
import com.example.model.BeatMarker
import com.example.model.ClipSegment
import com.example.model.ExportConfig
import com.example.model.KeyframeEasingGraph
import com.example.model.SpeedCurveConfig
import com.example.model.SpeedCurvePreset
import com.example.model.StickerCategory
import com.example.model.StickerPreset
import com.example.model.TextBubblePreset
import com.example.model.TransformKeyframe
import com.example.model.VideoEffectCategory
import com.example.model.VideoEffectType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CapCutProFeaturesUnitTest {

    @Test
    fun speedCurveConfig_evaluatesAverageAndCustomPoints() {
        val montage = SpeedCurveConfig(preset = SpeedCurvePreset.MONTAGE, points = SpeedCurvePreset.MONTAGE.points)
        assertTrue(montage.isActive)
        val avg = montage.effectiveAverageSpeed()
        assertTrue("Expected Montage average speed within 0.5..3.0, got $avg", avg in 0.5f..3.0f)

        val clip = ClipSegment(
            projectId = "p1",
            uriString = "file:///sample.mp4",
            displayName = "Sample",
            sourceDurationMs = 10_000L,
            trimStartMs = 0L,
            trimEndMs = 10_000L,
            speed = 1.0f,
            speedCurve = montage
        )
        assertEquals(avg, clip.effectivePlaybackSpeed, 0.01f)
    }

    @Test
    fun keyframeEasingGraph_interpolatesBoundaryValuesAndShapes() {
        KeyframeEasingGraph.entries.forEach { graph ->
            assertEquals(0f, graph.apply(0f), 0.001f)
            assertEquals(1f, graph.apply(1f), 0.001f)
        }
        val kfs = listOf(
            TransformKeyframe(timeMs = 0L, scale = 1.0f),
            TransformKeyframe(timeMs = 1000L, scale = 2.0f)
        )
        val linearMid = TransformKeyframeEngine.evaluateTransform(kfs, 500L, easing = KeyframeEasingGraph.LINEAR)
        val easeInMid = TransformKeyframeEngine.evaluateTransform(kfs, 500L, easing = KeyframeEasingGraph.EASE_IN)
        val easeOutMid = TransformKeyframeEngine.evaluateTransform(kfs, 500L, easing = KeyframeEasingGraph.EASE_OUT)
        assertEquals(1.5f, linearMid.scale, 0.01f)
        assertTrue("Ease-In midpoint should lag behind linear", easeInMid.scale < linearMid.scale)
        assertTrue("Ease-Out midpoint should lead ahead of linear", easeOutMid.scale > linearMid.scale)
    }

    @Test
    fun beatDetectorEngine_detectsPeaksAndFallbackGrid() {
        val peaks = listOf(0.1f, 0.2f, 0.9f, 0.2f, 0.1f, 0.15f, 0.85f, 0.2f, 0.1f, 0.95f, 0.1f)
        val detected = BeatDetectorEngine.detectBeats(peaks, totalDurationMs = 5_000L, minIntervalMs = 350L)
        assertTrue("Should detect strong onset peaks", detected.size >= 2)
        assertTrue("Beats should be sorted ascending", detected.zipWithNext().all { it.first.timeMs < it.second.timeMs })

        val fallback = BeatDetectorEngine.detectBeats(emptyList(), totalDurationMs = 4_000L)
        assertTrue("Fallback beat grid should populate markers", fallback.size >= 4)
    }

    @Test
    fun autoCaptionsAndAutoLyrics_generateTimedOverlays() {
        val captions = AutoCaptionsAndLyricsEngine.generateTimedCaptions(
            scriptText = "Create cinematic edits effortlessly on Android with Create Edit",
            projectId = "p1",
            startOrderIndex = 0,
            totalDurationMs = 6_000L,
            wordsPerCaption = 3,
            bubblePreset = TextBubblePreset.SPEECH_BUBBLE
        )
        assertEquals(3, captions.size)
        assertEquals(TextBubblePreset.SPEECH_BUBBLE, captions.first().bubblePreset)
        assertTrue(captions.all { it.durationMs >= 500L })

        val lyrics = AutoCaptionsAndLyricsEngine.generateBeatSyncedLyrics(
            lyricsText = "Line one\nLine two\nLine three",
            beatMarkers = listOf(BeatMarker(timeMs = 500L), BeatMarker(timeMs = 1500L), BeatMarker(timeMs = 2500L)),
            projectId = "p1",
            startOrderIndex = 3,
            totalDurationMs = 5_000L
        )
        assertEquals(3, lyrics.size)
        assertEquals(500L, lyrics[0].startTimeMs)
        assertEquals(1500L, lyrics[1].startTimeMs)
        assertEquals(2500L, lyrics[2].startTimeMs)
    }

    @Test
    fun bodyAndPhotoEffectsAndSmartHdr_areRegistered() {
        val bodyEffects = VideoEffectType.entries.filter { it.category == VideoEffectCategory.BODY_EFFECTS }
        val photoEffects = VideoEffectType.entries.filter { it.category == VideoEffectCategory.PHOTO_EFFECTS }
        assertTrue("Expected at least 20 body effects, got ${bodyEffects.size}", bodyEffects.size >= 20)
        assertTrue("Expected at least 16 photo effects, got ${photoEffects.size}", photoEffects.size >= 16)

        val hdrConfig = ExportConfig(smartHdr = true)
        assertTrue(hdrConfig.smartHdr)
    }

    @Test
    fun allRequestedVideoEffectsAndEmojis_areRegisteredWithUniqueIds() {
        val requestedEffects = listOf(
            "Halo Blur", "Diamond Zoom", "Mini Zoom", "Camera Focus", "Back to Focus", "Focus",
            "Horizontal Open", "Vertical Open", "Blur Open", "TV Off", "Curtain Open",
            "Black Flash", "Black Flash II", "White Flash", "Flash Flicker", "Flash Light",
            "Vertical Blur", "Horizontal Blur", "Oblique Blur", "Chrome Blur", "Fuzzy",
            "Motion Blur", "Blur", "Lens Blur", "Radial Blur", "Pixel Blur", "Mosaic",
            "Tilt-Shift", "Bokeh", "Smart Sharpen", "HDR", "Edge Glow", "Soft", "Soft Glow",
            "Creamy Glow", "Hazy", "Angel", "Vignette", "Damaged Vignette", "Wide Angle",
            "TV Angle", "Multi Angle", "Fisheye", "Starlight Fisheye", "Zoom Lens", "3D Zoom",
            "FPS Lag", "Shake", "Camera Shake", "Vertical Shake", "Horizontal Shake", "Mild Shake",
            "Vibration Flash", "Play Pendulum", "Rebound Swing", "Flash", "White Blink", "Blinking",
            "Beat Shots", "Flickery Shots", "Color Flash", "Rock Vertical", "Rock Horizontal",
            "Strobe", "Strobe Light", "Club", "Astral", "Glow", "Bloom", "Light Leaks", "Lens Flare",
            "Tree Shade", "Tree Shade 2", "Into Stardust", "Sparkling", "Spark", "Star", "Starlight",
            "Bling", "Neon Glow", "Spectrum Scan", "Prism", "Rainbow", "Fairy Wand", "Fireflies",
            "Dizzy Butterfly", "Butterfly", "Bubble", "Sun Rays", "Spotlight", "Fireworks",
            "Confetti", "Hearts", "Fault Cassette", "Retro DV", "DV", "REC", "1998", "VHS",
            "VHS II", "VHS III", "White Wave VHS", "Vintage Flash", "Film Grain", "Film Frame",
            "Old Film", "Cinema", "Noise", "Old TV", "Bad TV", "TV Static", "Player 2",
            "Color Negative", "Rain", "Snow", "Fog", "Smoke", "Dust Particles", "Glitch",
            "RGB Glitch", "Digital Glitch", "Glitch Glow", "Grid Glitch", "RGB Split", "Chromatic",
            "Chromatic Quirk", "Bad Signal", "Scan Line", "Ripple Distortion", "Water Ripple",
            "Turbulence", "Swirl", "Shockwave", "Double Vision", "Kaleidoscope", "Kaleidoscope Zoom",
            "Mirror", "2-Screen", "3-Screen", "4-Screen", "9-Screen", "B&W Sketch", "Sketch",
            "Comic", "Manga", "Cartoon", "3D Cartoon", "Anime", "JP Anime", "Oil Painting",
            "Body Outline Clones", "Flashing Body", "Body Glitch", "Lightning Eye", "Laser Eyes",
            "Glowing Lines", "Neon Outline", "Stroke", "Clone", "Shadow Clone", "Ghost",
            "Motion Trails", "Electric", "Lightning", "Fire", "Superpower", "Aura", "Wings", "Halo"
        )

        val registeredDisplayNames = VideoEffectType.entries.map { it.displayName }.toSet()
        val missing = requestedEffects.filterNot { it in registeredDisplayNames }
        assertTrue("Missing requested video effects: $missing", missing.isEmpty())

        val ids = VideoEffectType.entries.map { it.id }
        assertEquals("Duplicate VideoEffectType ids found", ids.size, ids.toSet().size)
        assertTrue(
            "All shaderId values must be within 1..74",
            VideoEffectType.entries.all { it.shaderId in 1..74 }
        )

        val stickerIds = StickerPreset.entries.map { it.id }
        assertEquals("Duplicate StickerPreset ids found", stickerIds.size, stickerIds.toSet().size)
        val emojiCount = StickerPreset.entries.count { it.category == StickerCategory.EXPRESSIONS }
        assertTrue("Expected at least 12 expression emojis, got $emojiCount", emojiCount >= 12)
    }
}
