package com.example

import com.example.media.CubeLutParser
import com.example.media.StickerOverlayEngine
import com.example.media.TextOverlayEngine
import com.example.model.ColorGradingConfig
import com.example.model.ColorLutPreset
import com.example.model.StickerAnimPreset
import com.example.model.StickerKeyframe
import com.example.model.StickerOverlayItem
import com.example.model.StickerPreset
import com.example.model.TextAnimationPreset
import com.example.model.TextCaseOption
import com.example.model.TextLoopAnimation
import com.example.model.TextOverlayItem
import com.example.model.ToneCurveValues
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioColorAndOverlaysTest {

    @Test
    fun cubeLutParserParsesValid3dCubeAndExtractsCurves() {
        val cube3d = buildString {
            appendLine("# Test 2x2x2 3D LUT")
            appendLine("TITLE \"Teal Cinema\"")
            appendLine("LUT_3D_SIZE 2")
            // Order: r varies fastest, then g, then b
            appendLine("0.05 0.08 0.12") // (0,0,0) lifted teal shadows
            appendLine("0.98 0.12 0.08") // (1,0,0)
            appendLine("0.08 0.92 0.14") // (0,1,0)
            appendLine("0.95 0.90 0.15") // (1,1,0)
            appendLine("0.10 0.15 0.90") // (0,0,1)
            appendLine("0.94 0.18 0.88") // (1,0,1)
            appendLine("0.12 0.92 0.94") // (0,1,1)
            appendLine("1.00 0.96 0.92") // (1,1,1) warm highlights
        }
        val parsed = CubeLutParser.parseCubeText(cube3d, fallbackName = "Fallback")
        assertNotNull(parsed)
        assertEquals("Teal Cinema", parsed!!.title)
        assertEquals(0.05f, parsed.redCurve.y0, 0.01f)
        assertEquals(0.12f, parsed.blueCurve.y0, 0.01f)
        assertEquals(1.00f, parsed.redCurve.y4, 0.01f)
        assertEquals(0.92f, parsed.blueCurve.y4, 0.01f)
    }

    @Test
    fun cubeLutParserParses1dCubeAndRejectsEmptyInput() {
        assertNull(CubeLutParser.parseCubeText("   "))
        assertNull(CubeLutParser.parseCubeText("# comment only\nTITLE \"Empty\""))

        val cube1d = """
            TITLE "Matte Film"
            LUT_1D_SIZE 5
            0.08 0.08 0.10
            0.28 0.27 0.28
            0.52 0.50 0.49
            0.78 0.76 0.74
            0.96 0.95 0.92
        """.trimIndent()
        val parsed = CubeLutParser.parseCubeText(cube1d)
        assertNotNull(parsed)
        assertEquals("Matte Film", parsed!!.title)
        assertEquals(0.08f, parsed.redCurve.y0, 0.005f)
        assertEquals(0.50f, parsed.greenCurve.y2, 0.005f)
        assertEquals(0.92f, parsed.blueCurve.y4, 0.005f)
    }

    @Test
    fun toneCurveValuesEvaluatesIdentityAndModifiedMidtones() {
        val identity = ToneCurveValues()
        assertTrue(identity.isIdentity)
        assertEquals(0.0f, identity.evaluate(0.0f), 0.01f)
        assertEquals(0.5f, identity.evaluate(0.5f), 0.01f)
        assertEquals(1.0f, identity.evaluate(1.0f), 0.01f)

        val boosted = identity.withPoint(2, 0.70f)
        assertFalse(boosted.isIdentity)
        assertEquals(0.70f, boosted.evaluate(0.5f), 0.01f)
    }

    @Test
    fun colorGradingConfigActiveFlagDetectsEditsAndLuts() {
        assertFalse(ColorGradingConfig().isActive)
        assertTrue(ColorGradingConfig(brightness = 0.25f).isActive)
        assertTrue(ColorGradingConfig(contrast = 0.2f).isActive)
        assertTrue(ColorGradingConfig(saturation = -0.35f).isActive)
        assertTrue(ColorGradingConfig(lutPreset = ColorLutPreset.TEAL_ORANGE, lutIntensity = 0.75f).isActive)
    }

    @Test
    fun multiTrackAudioLayeringPreservesBgmAndAutoDucksUnderVoiceover() {
        val voiceStem = com.example.model.AdditionalAudioTrack(
            title = "Voiceover (3s)",
            uriString = "file:///vo.wav",
            startOffsetMs = 2_000L,
            durationMs = 3_000L,
            volume = 1.0f,
            isVoiceover = true
        )
        val sfxStem = com.example.model.AdditionalAudioTrack(
            title = "SFX: Cinematic Whoosh",
            uriString = "file:///whoosh.wav",
            startOffsetMs = 1_500L,
            durationMs = 1_200L,
            volume = 0.95f,
            isVoiceover = false
        )
        val project = com.example.model.StudioProject(
            id = "mix_test",
            title = "Mix Test",
            audioTrackTitle = "Drift Phonk",
            audioTrackUriString = "file:///bgm.wav",
            audioVolume = 0.9f,
            extraAudioTracks = listOf(voiceStem, sfxStem)
        )
        assertEquals("Drift Phonk", project.audioTrackTitle)
        assertEquals(2, project.extraAudioTracks.size)
        assertTrue(project.extraAudioTracks[0].isVoiceover)
        assertFalse(project.extraAudioTracks[1].isVoiceover)

        val duckKfs = com.example.media.AudioVolumeEnvelope.buildAutoDuckKeyframes(
            voiceRanges = listOf(2_000L..5_000L),
            totalDurationMs = 8_000L,
            normalVolume = 0.9f,
            duckVolume = 0.22f
        )
        val gainBefore = com.example.media.AudioVolumeEnvelope.evaluateGain(duckKfs, 500L, 0.9f)
        val gainDuringVoice = com.example.media.AudioVolumeEnvelope.evaluateGain(duckKfs, 3_500L, 0.9f)
        val gainAfter = com.example.media.AudioVolumeEnvelope.evaluateGain(duckKfs, 7_000L, 0.9f)
        assertTrue("BGM should duck during voiceover", gainDuringVoice < gainBefore * 0.5f)
        assertTrue("BGM should recover after voiceover", gainAfter > gainDuringVoice * 2.0f)
    }

    @Test
    fun textOverlayEngineFormatsCasesSnapsCenterAndBuildsViralTemplates() {
        assertEquals("HELLO WORLD", TextOverlayEngine.formatTextCase("hello world", TextCaseOption.UPPERCASE))
        assertEquals("hello world", TextOverlayEngine.formatTextCase("HELLO WORLD", TextCaseOption.LOWERCASE))
        assertEquals("Hello World", TextOverlayEngine.formatTextCase("hello world", TextCaseOption.TITLE_CASE))

        val snapped = TextOverlayEngine.applyMagneticSnap(0.02f, -0.01f)
        assertEquals(0f, snapped.x, 0.0001f)
        assertEquals(0f, snapped.y, 0.0001f)
        assertTrue(snapped.snappedVerticalAxis)
        assertTrue(snapped.snappedHorizontalAxis)

        val notSnapped = TextOverlayEngine.applyMagneticSnap(0.4f, -0.3f)
        assertEquals(0.4f, notSnapped.x, 0.0001f)
        assertEquals(-0.3f, notSnapped.y, 0.0001f)
        assertFalse(notSnapped.snappedVerticalAxis)
        assertFalse(notSnapped.snappedHorizontalAxis)

        listOf("reels_yellow", "cinema_minimal", "neon_cyber", "podcast_box", "retro_3d").forEach { id ->
            val tpl = TextOverlayEngine.buildTemplate(id, "proj1", 0, 500L, 10_000L)
            assertTrue("Template $id should have non-blank text", tpl.text.isNotBlank())
            val state = TextOverlayEngine.evaluateAt(tpl, 1_500L)
            assertTrue("Template $id should be visible mid-clip", state.isVisible)
        }
    }

    @Test
    fun textOverlayEngineEvaluatesTypewriterAndLoopAnimations() {
        val item = TextOverlayItem(
            text = "TECHIE RAI",
            startTimeMs = 1_000L,
            durationMs = 4_000L,
            entryAnimation = TextAnimationPreset.TYPEWRITER,
            exitAnimation = TextAnimationPreset.NONE,
            loopAnimation = TextLoopAnimation.PULSE,
            animationDurationMs = 1_000L
        )
        assertFalse(TextOverlayEngine.evaluateAt(item, 500L).isVisible)

        val early = TextOverlayEngine.evaluateAt(item, 1_300L)
        assertTrue(early.isVisible)
        assertTrue("Typewriter should reveal partial characters early", early.visibleCharCount in 1 until item.text.length)

        val mid = TextOverlayEngine.evaluateAt(item, 2_500L)
        assertEquals(item.text.length, mid.visibleCharCount)
    }

    @Test
    fun stickerOverlayEngineInterpolatesKeyframesAndUpsertsCleanly() {
        val kfList = StickerOverlayEngine.upsertKeyframe(
            existing = listOf(
                StickerKeyframe(timeMs = 0L, positionX = -0.5f, positionY = 0f, scale = 0.5f, rotationDegrees = 0f),
                StickerKeyframe(timeMs = 2_000L, positionX = 0.5f, positionY = 0.4f, scale = 1.5f, rotationDegrees = 90f)
            ),
            timeMs = 2_050L, // within 120ms merge threshold of 2_000L
            posX = 0.6f,
            posY = 0.4f,
            scale = 1.5f,
            rotationDeg = 90f
        )
        assertEquals("Nearby keyframe should merge rather than duplicate", 2, kfList.size)

        val sticker = StickerOverlayItem(
            preset = StickerPreset.SUBSCRIBE_PILL,
            startTimeMs = 1_000L,
            durationMs = 4_000L,
            inAnimation = StickerAnimPreset.NONE,
            outAnimation = StickerAnimPreset.NONE,
            loopAnimation = StickerAnimPreset.NONE,
            keyframes = listOf(
                StickerKeyframe(timeMs = 0L, positionX = -0.4f, positionY = 0.0f, scale = 0.8f, rotationDegrees = 0f),
                StickerKeyframe(timeMs = 2_000L, positionX = 0.4f, positionY = 0.4f, scale = 1.6f, rotationDegrees = 90f)
            )
        )

        assertFalse(StickerOverlayEngine.evaluateAt(sticker, 500L).isVisible)
        val mid = StickerOverlayEngine.evaluateAt(sticker, 2_000L) // localMs = 1_000L (exact midpoint)
        assertTrue(mid.isVisible)
        assertEquals(0.0f, mid.posX, 0.01f)
        assertEquals(0.2f, mid.posY, 0.01f)
        assertEquals(1.2f, mid.scale, 0.01f)
        assertEquals(45.0f, mid.rotationDeg, 0.5f)
    }

    @Test
    fun cubeLutParserBuildsTrilinear3dAtlasWithDomainBoundsAnd1dSupport() {
        // Cross-channel 2x2x2 3D LUT swapping Red and Blue channels
        val swapCube = """
            TITLE "Channel Swap"
            DOMAIN_MIN 0.0 0.0 0.0
            DOMAIN_MAX 1.0 1.0 1.0
            LUT_3D_SIZE 2
            0.0 0.0 0.0
            0.0 0.0 1.0
            0.0 1.0 0.0
            0.0 1.0 1.0
            1.0 0.0 0.0
            1.0 0.0 1.0
            1.0 1.0 0.0
            1.0 1.0 1.0
        """.trimIndent()
        val atlas = CubeLutParser.parseCubeTo3dAtlasRgba(swapCube)
        assertNotNull(atlas)
        assertEquals(CubeLutParser.ATLAS_CUBE_SIZE, atlas!!.cubeSize)
        assertEquals(16 * 16, atlas.textureWidth)
        assertEquals(16, atlas.textureHeight)
        assertEquals(16 * 16 * 16 * 4, atlas.rgbaBytes.size)

        // Pure Red input (r=15, g=0, b=0) -> x = b*16 + r = 15, y = 0 -> should output Blue (0, 0, 255)
        val redIdx = (0 * atlas.textureWidth + 15) * 4
        assertEquals(0, atlas.rgbaBytes[redIdx].toInt() and 0xFF)
        assertEquals(0, atlas.rgbaBytes[redIdx + 1].toInt() and 0xFF)
        assertEquals(255, atlas.rgbaBytes[redIdx + 2].toInt() and 0xFF)

        // Pure Blue input (r=0, g=0, b=15) -> x = 15*16 + 0 = 240, y = 0 -> should output Red (255, 0, 0)
        val blueIdx = (0 * atlas.textureWidth + 240) * 4
        assertEquals(255, atlas.rgbaBytes[blueIdx].toInt() and 0xFF)
        assertEquals(0, atlas.rgbaBytes[blueIdx + 1].toInt() and 0xFF)
        assertEquals(0, atlas.rgbaBytes[blueIdx + 2].toInt() and 0xFF)
    }

    @Test
    fun speedCurvePresetsEvaluateSmoothCatmullRomRamps() {
        val ease = com.example.model.SpeedCurveConfig(
            preset = com.example.model.SpeedCurvePreset.EASE_IN_OUT,
            points = com.example.model.SpeedCurvePreset.EASE_IN_OUT.points
        )
        assertTrue(ease.isActive)
        assertEquals(0.45f, ease.evaluateAt(0f), 0.02f)
        assertEquals(2.25f, ease.evaluateAt(0.5f), 0.02f)
        assertEquals(0.45f, ease.evaluateAt(1f), 0.02f)
        val quarter = ease.evaluateAt(0.25f)
        assertTrue("Ease In-Out should ramp smoothly at 0.25", quarter in 1.1f..1.6f)

        val bullet = com.example.model.SpeedCurveConfig(
            preset = com.example.model.SpeedCurvePreset.BULLET,
            points = com.example.model.SpeedCurvePreset.BULLET.points
        )
        assertEquals("Bullet Time", com.example.model.SpeedCurvePreset.BULLET.displayName)
        assertTrue("Bullet Time should slow down sharply in middle", bullet.evaluateAt(0.5f) < 0.6f)
    }

    @Test
    fun transformKeyframeEngineInterpolatesRotationSplitsAndRoundTrips() {
        val spin = com.example.media.TransformKeyframeEngine.buildSpinRevealPreset(2_000L)
        assertEquals(3, spin.size)
        val halfToMid = spin[1].timeMs / 2L
        val mid = com.example.media.TransformKeyframeEngine.evaluateTransform(
            keyframes = spin,
            timeMs = halfToMid,
            easing = com.example.model.KeyframeEasingGraph.LINEAR
        )
        // Halfway between -22 deg and +4 deg is -9 deg
        assertEquals(-9f, mid.rotationDegrees, 0.5f)
        assertTrue(mid.opacity in 0.45f..0.55f)

        val encoded = com.example.media.TransformKeyframeEngine.serialize(spin)
        val decoded = com.example.media.TransformKeyframeEngine.deserialize(encoded)
        assertEquals(3, decoded.size)
        assertEquals(spin[0].rotationDegrees, decoded[0].rotationDegrees, 0.05f)
        assertEquals(spin[1].rotationDegrees, decoded[1].rotationDegrees, 0.05f)
        assertEquals(spin[2].rotationDegrees, decoded[2].rotationDegrees, 0.05f)

        // Legacy 5-column payload without rotation should still decode cleanly to 0f rotation
        val legacy = com.example.media.TransformKeyframeEngine.deserialize("0,1.0,0.0,0.0,1.0;1000,1.5,0.2,-0.1,0.8")
        assertEquals(2, legacy.size)
        assertEquals(0f, legacy[1].rotationDegrees, 0.01f)

        val (left, right) = com.example.media.TransformKeyframeEngine.splitClipKeyframes(spin, halfToMid)
        assertTrue(left.size >= 2)
        assertTrue(right.size >= 2)
        assertEquals(left.last().rotationDegrees, right.first().rotationDegrees, 0.2f)
    }

    @Test
    fun stickerOverlayIsImmediatelyVisibleOnFrameZeroForAllInAnimations() {
        listOf(
            StickerAnimPreset.NONE,
            StickerAnimPreset.POP_IN,
            StickerAnimPreset.FADE,
            StickerAnimPreset.SLIDE_UP,
            StickerAnimPreset.SPIN,
            StickerAnimPreset.BOUNCE
        ).forEach { inAnim ->
            val sticker = StickerOverlayItem(
                preset = StickerPreset.SUBSCRIBE_PILL,
                startTimeMs = 2_000L,
                durationMs = 3_000L,
                inAnimation = inAnim,
                outAnimation = StickerAnimPreset.NONE
            )
            val frameZero = StickerOverlayEngine.evaluateAt(sticker, 2_000L)
            assertTrue("Sticker with $inAnim must be visible at localMs=0", frameZero.isVisible)
            assertTrue("Sticker with $inAnim must have visible alpha at localMs=0", frameZero.alpha >= 0.30f)
        }
    }

    @Test
    fun timelineScaleMathPinchZoomAnchorsFocalTimeWithLeadingGutter() {
        val (nextZoom, nextScrollPx) = com.example.media.TimelineScaleMath.computePinchZoom(
            currentZoomDpPerSec = 40f,
            zoomGestureFactor = 2.0f,
            currentScrollPx = 100f,
            centroidViewportX = 300f,
            density = 2.0f,
            leadingGutterPx = 140f
        )
        assertEquals(80f, nextZoom, 0.01f)
        // oldPxPerSec=80, newPxPerSec=160; anchorSec=(100+300-140)/80=3.25 -> nextScroll=3.25*160+140-300=360
        assertEquals(360f, nextScrollPx, 1.0f)
    }
}

