package com.example

import com.example.media.AeKineticTextMath
import com.example.media.AudioTimelineSyncMath
import com.example.media.AutoBgRemovalMath
import com.example.media.LiveTransform3DStore
import com.example.media.MutableTransform3D
import com.example.media.SoundEffectsCatalog
import com.example.media.Transform3DEngine
import com.example.model.AeKineticAnimator
import com.example.model.AeTextPreset
import com.example.model.BgRemovalConfig
import com.example.model.BgRemovalMode
import com.example.model.CubicBezierEasing
import com.example.model.GizmoMode
import com.example.model.TextOverlayItem
import com.example.model.Transform3DConfig
import com.example.model.Transform3DKeyframe
import com.example.ui.components.GizmoAxis
import com.example.ui.components.GizmoHitTestMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ProStudioModulesUnitTest {

    @Test
    fun cubicBezierEasing_evaluatesEndpointsAndCurvesCleanly() {
        CubicBezierEasing.PRESETS.forEach { preset ->
            assertEquals("Start endpoint for ${preset.presetName}", 0f, preset.evaluate(0f), 0.001f)
            assertEquals("End endpoint for ${preset.presetName}", 1f, preset.evaluate(1f), 0.001f)
            for (step in 0..20) {
                val y = preset.evaluate(step / 20f)
                assertTrue("Finite curve value for ${preset.presetName}", y.isFinite())
                assertTrue("Bounded curve value for ${preset.presetName}", y in -0.6f..1.6f)
            }
        }
        // Linear curve must equal input
        assertEquals(0.37f, CubicBezierEasing.LINEAR.evaluate(0.37f), 0.01f)
    }

    @Test
    fun transform3DEngine_binarySearchKeyframesAndParentChildNullObject() {
        val nullId = "null_1"
        val childId = "clip_1"
        val nullCfg = Transform3DConfig(
            enabled = true,
            posX = 0.25f,
            posY = -0.15f,
            rotY = 30f,
            scaleX = 1.5f,
            scaleY = 1.5f
        )
        val childCfg = Transform3DConfig(
            enabled = true,
            parentLayerId = nullId,
            keyframes = listOf(
                Transform3DKeyframe(timeMs = 0L, posX = 0f, rotZ = 0f, scaleX = 1f, scaleY = 1f, easing = CubicBezierEasing.LINEAR),
                Transform3DKeyframe(timeMs = 1000L, posX = 0.50f, rotZ = 90f, scaleX = 2f, scaleY = 2f, easing = CubicBezierEasing.LINEAR)
            )
        )
        val lookup = mapOf(nullId to nullCfg, childId to childCfg)
        val mid = Transform3DEngine.resolveWorldTransform(childId, childCfg, 500L, lookup)

        // Child local at 500ms: posX=0.25, rotZ=45, scale=1.5; parent scale (1.5) scales offset to (0.375, 0, 0),
        // then full 3D orbital Ry(30 deg) rotates it to (0.375 * cos 30, 0, -0.375 * sin 30) = (0.3248, 0, -0.1875)
        assertEquals(0.25f + 0.375f * 0.8660254f, mid.posX, 0.02f)
        assertEquals(-0.15f, mid.posY, 0.02f)
        assertEquals(-0.375f * 0.5f, mid.posZ, 0.02f)
        assertEquals(30f, mid.rotY, 0.05f)
        assertEquals(45f, mid.rotZ, 0.5f)
        assertEquals(2.25f, mid.scaleX, 0.05f)

        // Cycle protection test (A -> B -> A must never infinite-loop or throw)
        val cycA = Transform3DConfig(enabled = true, posX = 0.1f, parentLayerId = "cyc_b")
        val cycB = Transform3DConfig(enabled = true, posX = 0.2f, parentLayerId = "cyc_a")
        val cycWorld = Transform3DEngine.resolveWorldTransform("cyc_a", cycA, 0L, mapOf("cyc_a" to cycA, "cyc_b" to cycB))
        assertTrue(cycWorld.posX.isFinite())
        assertTrue(Transform3DEngine.wouldCreateCycle("cyc_a", "cyc_b", mapOf("cyc_a" to cycA, "cyc_b" to cycB)))

        // MVP matrix zero-alloc builder & projection helper
        val outMvp = FloatArray(16)
        val sA = FloatArray(16)
        val sB = FloatArray(16)
        Transform3DEngine.buildMvpMatrixInto(outMvp = outMvp, scratchA = sA, scratchB = sB, eval = mid, aspectRatio = 16f / 9f)
        assertTrue(outMvp.all { it.isFinite() })

        val screenPt = Transform3DEngine.projectPointToScreen(0f, 0f, 0f, 50f, 1080f, 1920f)
        assertNotNull(screenPt)
        assertEquals(540f, screenPt!!.first, 1.0f)
        assertEquals(960f, screenPt.second, 1.0f)
    }

    @Test
    fun autoBgRemovalMath_refineEdgeChokeAndInvert() {
        val normalCfg = BgRemovalConfig(
            mode = BgRemovalMode.AUTO_REMOVAL,
            sensitivity = 0.50f,
            edgeSmoothness = 0.20f,
            feather = 0.15f,
            matteChoke = 0.0f,
            invertSelection = false
        )
        val normalEdge = AutoBgRemovalMath.computeRefineEdge(normalCfg)
        assertTrue(normalEdge.edgeHigh > normalEdge.edgeLow)

        // Positive matte choke shrinks matte (raises edgeLow/edgeHigh)
        val chokedEdge = AutoBgRemovalMath.computeRefineEdge(normalCfg.copy(matteChoke = 0.8f))
        assertTrue(chokedEdge.edgeLow > normalEdge.edgeLow)

        val fgAlpha = AutoBgRemovalMath.evaluateSoftMatte(0.95f, normalEdge, invert = false)
        val bgAlpha = AutoBgRemovalMath.evaluateSoftMatte(0.05f, normalEdge, invert = false)
        val invFg = AutoBgRemovalMath.evaluateSoftMatte(0.95f, normalEdge, invert = true)
        assertTrue(fgAlpha > 0.9f)
        assertTrue(bgAlpha < 0.1f)
        assertTrue(invFg < 0.1f)
    }

    @Test
    fun aeKineticTextMath_evaluatesAllSevenAnimatorsAndPresets() {
        assertEquals(8, AeTextPreset.entries.size) // NONE + 7 pro presets
        assertEquals(8, AeKineticAnimator.entries.size) // NONE + 7 kinetic animators

        val sampleText = "TECHIE RAI"
        AeKineticAnimator.entries.forEach { animator ->
            for (idx in sampleText.indices) {
                val st = AeKineticTextMath.evaluateCharacter(
                    ch = sampleText[idx],
                    index = idx,
                    totalChars = sampleText.length,
                    localTimeSec = 0.65f,
                    animator = animator,
                    speed = 1.0f
                )
                assertTrue("Finite scaleX for $animator", st.scaleX.isFinite())
                assertTrue("Finite scaleY for $animator", st.scaleY.isFinite())
                assertTrue("Valid alpha for $animator", st.alpha in 0f..1f)
            }
        }

        // Verify pipeline detector triggers for premium presets and stays false for default item
        val plain = TextOverlayItem(text = "Plain")
        assertFalse(AeKineticTextMath.isPremiumPipelineRequired(plain))
        assertTrue(AeKineticTextMath.isPremiumPipelineRequired(plain.copy(aePreset = AeTextPreset.LUXURY_GOLD)))
        assertTrue(AeKineticTextMath.isPremiumPipelineRequired(plain.copy(aeAnimator = AeKineticAnimator.GLITCH_BURST)))
        assertTrue(AeKineticTextMath.isPremiumPipelineRequired(plain.copy(transform3D = Transform3DConfig(enabled = true))))
    }

    @Test
    fun soundEffectsCatalog_containsAll124RequestedSfxWithUniqueIdsAndValidPcm() {
        assertEquals("Must include all 124 studio sound effects", 124, SoundEffectsCatalog.allSpecs.size)
        val ids = SoundEffectsCatalog.allSpecs.map { it.id }.toSet()
        assertEquals("All 124 SFX IDs must be unique", 124, ids.size)

        val expectedKeywords = listOf(
            "Fast Short Whoosh",
            "Deep Cinematic Whoosh",
            "Soft Airy Swish",
            "Whip Pan Whoosh",
            "Glitch Transition",
            "Camera Shutter Transition",
            "Tape Stop",
            "Reverse Cymbal",
            "Soft Bubble Pop",
            "Crisp Mouse Click",
            "Modern Digital UI Tap",
            "Mechanical Keyboard",
            "Paper Slide",
            "Marker",
            "Notification Ding",
            "Cinematic Sub Bass Drop",
            "Cinematic Tension Riser",
            "Shimmer",
            "Sci-Fi Servo",
            "Low Impact Thud",
            "Electrical Charge",
            "DSLR Camera Shutter",
            "Cardboard Box Slide",
            "Plastic Peel",
            "Smartphone Vibrate",
            "Water Splash",
            "Electronic Power Down",
            "Digital Scanner",
            "Cash Register Cha-Ching",
            "Coin Drop",
            "Success Chime",
            "Wrong Answer Buzzer",
            "Clock Ticking",
            "Boxing Bell",
            "Level Up",
            "Record Scratch",
            "Vine Boom",
            "Cricket Chirping",
            "Sad Trombone",
            "Cartoon Boing",
            "Swoosh + Pop",
            "TV Static"
        )
        expectedKeywords.forEach { kw ->
            assertTrue(
                "Missing expected SFX matching '$kw'",
                SoundEffectsCatalog.allSpecs.any { it.title.contains(kw, ignoreCase = true) }
            )
        }

        // Verify native 44.1 kHz stereo format eliminates Media3 AudioMixer resampling overhead
        assertEquals(44100, SoundEffectsCatalog.NATIVE_SAMPLE_RATE)
        assertEquals(2, SoundEffectsCatalog.NATIVE_CHANNELS)

        // Verify every single SFX recipe synthesizes finite non-silent PCM audio at native 44.1 kHz
        SoundEffectsCatalog.allSpecs.forEach { spec ->
            val pcm = SoundEffectsCatalog.synthesizePcmSamples(spec)
            assertTrue("Non-empty PCM for ${spec.title}", pcm.size >= 8000)
            var peak = 0
            for (s in pcm) {
                val a = abs(s.toInt())
                if (a > peak) peak = a
            }
            assertTrue("Audible waveform for ${spec.title} (peak=$peak)", peak > 500)
        }
    }

    @Test
    fun audioTimelineSyncMath_guaranteesExactDurationParityAndHeadroom() {
        // 1. Short one-shot SFX placed at 2500ms inside a 10s timeline must have leading + trailing gaps summing to 10_000ms
        val sfxPlan = AudioTimelineSyncMath.planAudioSequence(
            totalTimelineMs = 10_000L,
            audioDurMs = 800L,
            requestedStartOffsetMs = 2_500L,
            looping = false
        )
        assertEquals(2_500L, sfxPlan.leadingGapMs)
        assertEquals(1, sfxPlan.slices.size)
        assertEquals(2_500L, sfxPlan.slices[0].timelineStartMs)
        assertEquals(800L, sfxPlan.slices[0].clipDurationMs)
        assertFalse(sfxPlan.slices[0].shouldClipSource)
        assertEquals(6_700L, sfxPlan.trailingGapMs)
        assertEquals(10_000L, sfxPlan.totalPlannedDurationMs)

        // 2. Oversized non-looping BGM must be clipped cleanly so export never hangs past video duration
        val clippedPlan = AudioTimelineSyncMath.planAudioSequence(
            totalTimelineMs = 12_000L,
            audioDurMs = 95_000L,
            requestedStartOffsetMs = 0L,
            looping = false
        )
        assertEquals(0L, clippedPlan.leadingGapMs)
        assertEquals(1, clippedPlan.slices.size)
        assertEquals(12_000L, clippedPlan.slices[0].clipDurationMs)
        assertTrue(clippedPlan.slices[0].shouldClipSource)
        assertEquals(0L, clippedPlan.trailingGapMs)
        assertEquals(12_000L, clippedPlan.totalPlannedDurationMs)

        // 3. Looping BGM tiles seamlessly to exact timeline duration
        val loopPlan = AudioTimelineSyncMath.planAudioSequence(
            totalTimelineMs = 10_000L,
            audioDurMs = 4_000L,
            requestedStartOffsetMs = 1_000L,
            looping = true
        )
        assertEquals(1_000L, loopPlan.leadingGapMs)
        assertEquals(3, loopPlan.slices.size) // 4000 + 4000 + 1000
        assertEquals(1_000L, loopPlan.slices.last().clipDurationMs)
        assertTrue(loopPlan.slices.last().shouldClipSource)
        assertEquals(0L, loopPlan.trailingGapMs)
        assertEquals(10_000L, loopPlan.totalPlannedDurationMs)

        // 4. Zero-latency soft-knee limiter is transparent below 0.85 and prevents clipping at 3x multi-track sum
        assertEquals(0.42f, AudioTimelineSyncMath.softLimitSample(0.42f), 0.0001f)
        assertEquals(-0.75f, AudioTimelineSyncMath.softLimitSample(-0.75f), 0.0001f)
        val loudPos = AudioTimelineSyncMath.softLimitSample(2.8f)
        val loudNeg = AudioTimelineSyncMath.softLimitSample(-3.2f)
        assertTrue("Soft limiter keeps loud positive peak below ceiling ($loudPos)", loudPos in 0.85f..0.985f)
        assertTrue("Soft limiter keeps loud negative peak above floor ($loudNeg)", loudNeg in -0.985f..-0.85f)
    }

    @Test
    fun transform3DCompiledChain_zeroAllocLiveStoreAndGizmoAxisHitTest() {
        val parentId = "null_orbit"
        val childId = "layer_child"
        val parentBase = Transform3DConfig(enabled = true, rotY = 90f)
        val childBase = Transform3DConfig(enabled = true, posX = 0.5f, parentLayerId = parentId)
        val compiled = Transform3DEngine.compileHierarchyChain(
            layerId = childId,
            config = childBase,
            parentLookup = mapOf(parentId to parentBase, childId to childBase)
        )
        val scratch = MutableTransform3D()
        val temp = MutableTransform3D()
        Transform3DEngine.evaluateCompiledChainInto(
            chain = compiled,
            timeMs = 0L,
            readLiveOverrides = false,
            out = scratch,
            parentScratch = temp
        )
        // Rotating (0.5, 0, 0) around Y by +90 deg puts it at (0, 0, -0.5)
        assertEquals(0f, scratch.posX, 0.01f)
        assertEquals(-0.5f, scratch.posZ, 0.01f)

        // LiveTransform3DStore override takes effect immediately in preview without touching compiled chain
        LiveTransform3DStore.clear()
        val vBefore = LiveTransform3DStore.version
        LiveTransform3DStore.update(childId, childBase.copy(posX = 0.8f))
        assertTrue(LiveTransform3DStore.version > vBefore)
        Transform3DEngine.evaluateCompiledChainInto(compiled, 0L, readLiveOverrides = true, out = scratch, parentScratch = temp)
        assertEquals(-0.8f, scratch.posZ, 0.01f)
        // Export mode ignores live preview overrides
        Transform3DEngine.evaluateCompiledChainInto(compiled, 0L, readLiveOverrides = false, out = scratch, parentScratch = temp)
        assertEquals(-0.5f, scratch.posZ, 0.01f)
        LiveTransform3DStore.clear()

        // Zero-allocation projection matches center screen
        val xy = FloatArray(2)
        assertTrue(Transform3DEngine.projectPointInto(0f, 0f, 0f, 50f, 1080f, 1920f, xy))
        assertEquals(540f, xy[0], 1f)
        assertEquals(960f, xy[1], 1f)

        // Gizmo axis hit testing on 1000x1000 viewport (arm = 160px, zTip = (396, 604), rotate ring r = 190px)
        assertEquals(
            GizmoAxis.X,
            GizmoHitTestMath.pickAxis(610f, 500f, 500f, 500f, 1000f, 1000f, GizmoMode.TRANSLATE)
        )
        assertEquals(
            GizmoAxis.Y,
            GizmoHitTestMath.pickAxis(500f, 380f, 500f, 500f, 1000f, 1000f, GizmoMode.TRANSLATE)
        )
        assertEquals(
            GizmoAxis.Z,
            GizmoHitTestMath.pickAxis(420f, 580f, 500f, 500f, 1000f, 1000f, GizmoMode.TRANSLATE)
        )
        assertEquals(
            GizmoAxis.FREE,
            GizmoHitTestMath.pickAxis(505f, 505f, 500f, 500f, 1000f, 1000f, GizmoMode.TRANSLATE)
        )
        assertEquals(
            GizmoAxis.Z,
            GizmoHitTestMath.pickAxis(500f + 190f, 500f, 500f, 500f, 1000f, 1000f, GizmoMode.ROTATE)
        )
        assertEquals(
            GizmoAxis.FREE,
            GizmoHitTestMath.pickAxis(510f, 510f, 500f, 500f, 1000f, 1000f, GizmoMode.ROTATE)
        )
        assertEquals(
            GizmoAxis.X,
            GizmoHitTestMath.pickAxis(615f, 500f, 500f, 500f, 1000f, 1000f, GizmoMode.SCALE)
        )
        assertEquals(
            GizmoAxis.Y,
            GizmoHitTestMath.pickAxis(500f, 385f, 500f, 500f, 1000f, 1000f, GizmoMode.SCALE)
        )
    }
}

