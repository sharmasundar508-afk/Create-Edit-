package com.example.model.vault

import com.example.model.VideoEffectType

/**
 * 320 real Motion & Transform Effects across 8 sub-categories.
 * Applies real [transformPresetId] keyframes, [MotionBlurConfig] shutter angle/strength,
 * flips/rotations, speed hints, and optional paired GPU motion shaders.
 */
object VaultMotionTransformCatalog {

    private data class MotionBase(
        val key: String,
        val name: String,
        val subCat: String,
        val transformId: String,
        val mbEnabled: Boolean,
        val mbAngle: Float,
        val flipH: Boolean? = null,
        val flipV: Boolean? = null,
        val rotateSteps: Int = 0,
        val speedHint: Float? = null,
        val fx: VideoEffectType? = null,
        val swatchA: Long,
        val swatchB: Long
    )

    private data class MotionTier(
        val key: String,
        val suffix: String,
        val badge: String,
        val mbStrength: Float,
        val fxInt: Float,
        val fxSpd: Float
    )

    private val tiers = listOf(
        MotionTier("subtle", "Subtle", "Soft", 0.25f, 0.42f, 0.38f),
        MotionTier("smooth", "Smooth", "Std", 0.48f, 0.62f, 0.52f),
        MotionTier("turbo", "Turbo", "Fast", 0.72f, 0.80f, 0.72f),
        MotionTier("extreme", "Max", "Pro", 0.94f, 0.96f, 0.88f)
    )

    private val bases: List<MotionBase> = listOf(
        // 1. Dynamic Zoom (10)
        MotionBase("dz_push", "Cinema Push In", "Dynamic Zoom", "zoom_in", true, 0f, fx = null, swatchA = 0xFFA855F7, swatchB = 0xFF38BDF8),
        MotionBase("dz_hero", "Hero Zoom Lens", "Dynamic Zoom", "zoom_in", true, 0f, fx = VideoEffectType.ZOOM_LENS, swatchA = 0xFF7C3AED, swatchB = 0xFF00E5FF),
        MotionBase("dz_3d", "3D Depth Zoom", "Dynamic Zoom", "zoom_in", true, 15f, fx = VideoEffectType.ZOOM_3D, swatchA = 0xFF6366F1, swatchB = 0xFFEC4899),
        MotionBase("dz_diamond", "Diamond Punch Zoom", "Dynamic Zoom", "pop_in", true, 45f, fx = VideoEffectType.DIAMOND_ZOOM, swatchA = 0xFF00E5FF, swatchB = 0xFF9333EA),
        MotionBase("dz_pulse", "Rhythm Zoom Pulse", "Dynamic Zoom", "pop_in", true, 0f, fx = VideoEffectType.ZOOM_PULSE_FX, swatchA = 0xFFEC4899, swatchB = 0xFFF59E0B),
        MotionBase("dz_radial", "Velocity Zoom Blur", "Dynamic Zoom", "zoom_in", true, 0f, fx = VideoEffectType.VELOCITY_RADIAL_BLUR, swatchA = 0xFF06B6D4, swatchB = 0xFF3B82F6),
        MotionBase("dz_pop", "Snap Pop Scale", "Dynamic Zoom", "pop_in", true, 0f, fx = null, swatchA = 0xFFF59E0B, swatchB = 0xFFEC4899),
        MotionBase("dz_trap", "Trap Beat Zoom", "Dynamic Zoom", "pop_in", true, 0f, fx = VideoEffectType.ZOOM_PULSE_TRAP, swatchA = 0xFFEF4444, swatchB = 0xFF7C3AED),
        MotionBase("dz_phonk", "Phonk Drift Zoom", "Dynamic Zoom", "zoom_in", true, 20f, fx = VideoEffectType.ZOOM_PULSE_PHONK, swatchA = 0xFF10B981, swatchB = 0xFF0F172A),
        MotionBase("dz_bolly", "Bollywood Reveal Zoom", "Dynamic Zoom", "fade_reveal", true, 0f, fx = VideoEffectType.ZOOM_PULSE_BOLLYWOOD, swatchA = 0xFFFACC15, swatchB = 0xFFEC4899),

        // 2. Pan & Drift (10)
        MotionBase("pd_ken_burns", "Ken Burns Pan", "Pan & Drift", "ken_burns", false, 0f, swatchA = 0xFF0284C7, swatchB = 0xFF1E293B),
        MotionBase("pd_glide", "Smooth Doc Glide", "Pan & Drift", "ken_burns", true, 0f, swatchA = 0xFF0D9488, swatchB = 0xFF0F172A),
        MotionBase("pd_fade_drift", "Fade Reveal Drift", "Pan & Drift", "fade_reveal", false, 0f, swatchA = 0xFF64748B, swatchB = 0xFF38BDF8),
        MotionBase("pd_whip_l", "Whip Pan Left", "Pan & Drift", "ken_burns", true, 180f, fx = VideoEffectType.SHAKE_WHIP_LEFT, swatchA = 0xFF00E5FF, swatchB = 0xFF1D4ED8),
        MotionBase("pd_whip_r", "Whip Pan Right", "Pan & Drift", "ken_burns", true, 0f, fx = VideoEffectType.SHAKE_WHIP_RIGHT, swatchA = 0xFF38BDF8, swatchB = 0xFF7C3AED),
        MotionBase("pd_diag_up", "Diagonal Climb", "Pan & Drift", "ken_burns", true, 45f, fx = VideoEffectType.MOTION_BLUR, swatchA = 0xFFA855F7, swatchB = 0xFF0EA5E9),
        MotionBase("pd_diag_dn", "Diagonal Dive", "Pan & Drift", "ken_burns", true, 135f, fx = VideoEffectType.MOTION_BLUR, swatchA = 0xFF3B82F6, swatchB = 0xFF10B981),
        MotionBase("pd_handheld", "Handheld Float", "Pan & Drift", "fade_reveal", false, 0f, fx = VideoEffectType.SHAKE_SLOW_HANDHELD, swatchA = 0xFF94A3B8, swatchB = 0xFF334155),
        MotionBase("pd_vlog", "Micro Vlog Drift", "Pan & Drift", "fade_reveal", false, 0f, fx = VideoEffectType.SHAKE_MICRO_VLOG, swatchA = 0xFF06B6D4, swatchB = 0xFF475569),
        MotionBase("pd_pendulum", "Floating Pendulum", "Pan & Drift", "ken_burns", false, 0f, fx = VideoEffectType.PENDULUM_DREAM, swatchA = 0xFF8B5CF6, swatchB = 0xFF0F172A),

        // 3. Shake & Impact (10)
        MotionBase("si_camera", "Camera Shake", "Shake & Impact", "pop_in", true, 0f, fx = VideoEffectType.CAMERA_SHAKE, swatchA = 0xFFEF4444, swatchB = 0xFFF59E0B),
        MotionBase("si_vert", "Vertical Drop Shake", "Shake & Impact", "pop_in", true, 90f, fx = VideoEffectType.VERTICAL_SHAKE, swatchA = 0xFFF97316, swatchB = 0xFF7C3AED),
        MotionBase("si_horiz", "Horizontal Impact", "Shake & Impact", "pop_in", true, 0f, fx = VideoEffectType.HORIZONTAL_SHAKE, swatchA = 0xFF00E5FF, swatchB = 0xFFEF4444),
        MotionBase("si_dhol", "Desi Dhol Punch", "Shake & Impact", "pop_in", true, 90f, fx = VideoEffectType.DESI_DHOL_PUNCH, swatchA = 0xFFFACC15, swatchB = 0xFFDC2626),
        MotionBase("si_bass", "Sub-Bass Quake", "Shake & Impact", "pop_in", true, 45f, fx = VideoEffectType.DESI_BASS_QUAKE, swatchA = 0xFF9333EA, swatchB = 0xFFEC4899),
        MotionBase("si_cricket", "Cricket Six Impact", "Shake & Impact", "pop_in", true, 0f, fx = VideoEffectType.CRICKET_SIX_SHAKE, swatchA = 0xFF22C55E, swatchB = 0xFF0EA5E9),
        MotionBase("si_gaming", "Gaming Clutch Hit", "Shake & Impact", "pop_in", true, 30f, fx = VideoEffectType.GAMING_CLUTCH_HIT, swatchA = 0xFF00E5FF, swatchB = 0xFFEC4899),
        MotionBase("si_bike", "Bike Rev Rumble", "Shake & Impact", "zoom_in", true, 0f, fx = VideoEffectType.BIKE_REV_SHAKE, swatchA = 0xFFF97316, swatchB = 0xFF18181B),
        MotionBase("si_rock_v", "Rock Vertical Slam", "Shake & Impact", "pop_in", true, 90f, fx = VideoEffectType.ROCK_VERTICAL, swatchA = 0xFFEC4899, swatchB = 0xFF4F46E5),
        MotionBase("si_earth", "Earthquake Shake", "Shake & Impact", "pop_in", true, 45f, fx = VideoEffectType.SHAKE_EARTH_QUAKE, swatchA = 0xFFDC2626, swatchB = 0xFF0F172A),

        // 4. Spin & Roll (10)
        MotionBase("sr_reveal", "Spin Reveal Entry", "Spin & Roll", "spin_reveal", true, 45f, swatchA = 0xFFA855F7, swatchB = 0xFF00E5FF),
        MotionBase("sr_swirl", "Vortex Swirl Spin", "Spin & Roll", "spin_reveal", true, 90f, fx = VideoEffectType.SWIRL_FX, swatchA = 0xFF7C3AED, swatchB = 0xFFEC4899),
        MotionBase("sr_pend_play", "Play Pendulum", "Spin & Roll", "spin_reveal", true, 15f, fx = VideoEffectType.PLAY_PENDULUM, swatchA = 0xFF38BDF8, swatchB = 0xFF6366F1),
        MotionBase("sr_pend_club", "Club Swing Roll", "Spin & Roll", "spin_reveal", true, 25f, fx = VideoEffectType.PENDULUM_CLUB, swatchA = 0xFFEC4899, swatchB = 0xFF0F172A),
        MotionBase("sr_rot_90", "Quarter Turn 90°", "Spin & Roll", "pop_in", false, 0f, rotateSteps = 1, swatchA = 0xFF10B981, swatchB = 0xFF0284C7),
        MotionBase("sr_rot_180", "Upside Down 180°", "Spin & Roll", "fade_reveal", false, 0f, rotateSteps = 2, swatchA = 0xFFF59E0B, swatchB = 0xFF7C3AED),
        MotionBase("sr_rot_270", "Three-Quarter 270°", "Spin & Roll", "pop_in", false, 0f, rotateSteps = 3, swatchA = 0xFF06B6D4, swatchB = 0xFFEC4899),
        MotionBase("sr_radial_soft", "Radial Spin Soft", "Spin & Roll", "spin_reveal", true, 60f, fx = VideoEffectType.RADIAL_SPIN_SOFT, swatchA = 0xFF8B5CF6, swatchB = 0xFF38BDF8),
        MotionBase("sr_radial_turbo", "Radial Spin Turbo", "Spin & Roll", "spin_reveal", true, 90f, fx = VideoEffectType.RADIAL_SPIN_TURBO, swatchA = 0xFFF43F5E, swatchB = 0xFF00E5FF),
        MotionBase("sr_rock_h", "Rock Horizontal Roll", "Spin & Roll", "spin_reveal", true, 0f, fx = VideoEffectType.ROCK_HORIZONTAL, swatchA = 0xFF22D3EE, swatchB = 0xFF334155),

        // 5. Speed & Ramp Feel (10)
        MotionBase("sp_slow_05", "Silky Slow 0.5x", "Speed & Ramp Feel", "fade_reveal", true, 0f, speedHint = 0.5f, swatchA = 0xFF0EA5E9, swatchB = 0xFF0F172A),
        MotionBase("sp_slow_07", "Dream Slow 0.75x", "Speed & Ramp Feel", "ken_burns", true, 0f, speedHint = 0.75f, swatchA = 0xFF6366F1, swatchB = 0xFF1E293B),
        MotionBase("sp_real_10", "Locked Real 1.0x", "Speed & Ramp Feel", "ken_burns", false, 0f, speedHint = 1.0f, swatchA = 0xFF64748B, swatchB = 0xFF334155),
        MotionBase("sp_fast_15", "Energy Ramp 1.5x", "Speed & Ramp Feel", "zoom_in", true, 0f, speedHint = 1.5f, swatchA = 0xFFF59E0B, swatchB = 0xFFEA580C),
        MotionBase("sp_fast_20", "Hyper Rush 2.0x", "Speed & Ramp Feel", "pop_in", true, 0f, speedHint = 2.0f, swatchA = 0xFFEF4444, swatchB = 0xFFEC4899),
        MotionBase("sp_fast_30", "Timelapse 3.0x", "Speed & Ramp Feel", "zoom_in", true, 0f, speedHint = 3.0f, swatchA = 0xFF00E5FF, swatchB = 0xFF7C3AED),
        MotionBase("sp_fps_lag", "Stop-Motion Lag", "Speed & Ramp Feel", "fade_reveal", false, 0f, fx = VideoEffectType.FPS_LAG, swatchA = 0xFFFACC15, swatchB = 0xFF18181B),
        MotionBase("sp_lines_c", "Anime Speed Cyan", "Speed & Ramp Feel", "zoom_in", true, 0f, fx = VideoEffectType.SPEED_LINES_CYAN, swatchA = 0xFF00E5FF, swatchB = 0xFF0EA5E9),
        MotionBase("sp_lines_g", "Anime Speed Gold", "Speed & Ramp Feel", "zoom_in", true, 0f, fx = VideoEffectType.SPEED_LINES_GOLD, swatchA = 0xFFFACC15, swatchB = 0xFFF97316),
        MotionBase("sp_echo", "Time Echo Trail", "Speed & Ramp Feel", "fade_reveal", true, 0f, fx = VideoEffectType.TIME_ECHO_4D, swatchA = 0xFFA855F7, swatchB = 0xFF10B981),

        // 6. Motion Blur Shutter (10)
        MotionBase("mb_0", "Horizontal 180°", "Motion Blur Shutter", "ken_burns", true, 0f, swatchA = 0xFF38BDF8, swatchB = 0xFF0F172A),
        MotionBase("mb_45", "Diagonal 45°", "Motion Blur Shutter", "ken_burns", true, 45f, swatchA = 0xFF06B6D4, swatchB = 0xFF1E293B),
        MotionBase("mb_90", "Vertical 90°", "Motion Blur Shutter", "ken_burns", true, 90f, swatchA = 0xFF6366F1, swatchB = 0xFF0F172A),
        MotionBase("mb_135", "Reverse Diag 135°", "Motion Blur Shutter", "ken_burns", true, 135f, swatchA = 0xFF8B5CF6, swatchB = 0xFF1E293B),
        MotionBase("mb_smear", "Action Smear Blur", "Motion Blur Shutter", "zoom_in", true, 0f, fx = VideoEffectType.MOTION_BLUR, swatchA = 0xFFEC4899, swatchB = 0xFF312E81),
        MotionBase("mb_radial", "Center Radial Blur", "Motion Blur Shutter", "zoom_in", true, 0f, fx = VideoEffectType.RADIAL_BLUR, swatchA = 0xFF00E5FF, swatchB = 0xFF334155),
        MotionBase("mb_swipe_l", "Fast Swipe Left", "Motion Blur Shutter", "ken_burns", true, 180f, fx = VideoEffectType.BLUR_SWIPE_LEFT, swatchA = 0xFF14B8A6, swatchB = 0xFF0F172A),
        MotionBase("mb_swipe_r", "Fast Swipe Right", "Motion Blur Shutter", "ken_burns", true, 0f, fx = VideoEffectType.BLUR_SWIPE_RIGHT, swatchA = 0xFFF59E0B, swatchB = 0xFF0F172A),
        MotionBase("mb_swipe_v", "Fast Swipe Vertical", "Motion Blur Shutter", "ken_burns", true, 90f, fx = VideoEffectType.BLUR_SWIPE_VERTICAL, swatchA = 0xFFA855F7, swatchB = 0xFF0F172A),
        MotionBase("mb_trails", "Clone Motion Trail", "Motion Blur Shutter", "zoom_in", true, 0f, fx = VideoEffectType.MOTION_TRAIL_ECHO, swatchA = 0xFF22D3EE, swatchB = 0xFFEC4899),

        // 7. Mirror & Flip Geometry (10)
        MotionBase("mf_fliph", "Flip Horizontal", "Mirror & Flip Geometry", "fade_reveal", false, 0f, flipH = true, swatchA = 0xFF0EA5E9, swatchB = 0xFFEC4899),
        MotionBase("mf_flipv", "Flip Vertical", "Mirror & Flip Geometry", "fade_reveal", false, 0f, flipV = true, swatchA = 0xFF10B981, swatchB = 0xFF6366F1),
        MotionBase("mf_both", "Flip Both Axes", "Mirror & Flip Geometry", "pop_in", false, 0f, flipH = true, flipV = true, swatchA = 0xFFF59E0B, swatchB = 0xFF0EA5E9),
        MotionBase("mf_normal", "Reset Flip Normal", "Mirror & Flip Geometry", "fade_reveal", false, 0f, flipH = false, flipV = false, swatchA = 0xFF64748B, swatchB = 0xFF94A3B8),
        MotionBase("mf_mirror_h", "Symmetry Mirror H", "Mirror & Flip Geometry", "fade_reveal", false, 0f, fx = VideoEffectType.MIRROR_HORIZONTAL, swatchA = 0xFF00E5FF, swatchB = 0xFF7C3AED),
        MotionBase("mf_mirror_v", "Water Mirror V", "Mirror & Flip Geometry", "fade_reveal", false, 0f, fx = VideoEffectType.MIRROR_VERTICAL_INV, swatchA = 0xFF38BDF8, swatchB = 0xFF14B8A6),
        MotionBase("mf_quad", "Quad Kaleido Reflect", "Mirror & Flip Geometry", "zoom_in", false, 0f, fx = VideoEffectType.MIRROR_QUAD_REFLECT, swatchA = 0xFFEC4899, swatchB = 0xFFFACC15),
        MotionBase("mf_beat_mir", "Beat Flip Mirror", "Mirror & Flip Geometry", "pop_in", true, 0f, fx = VideoEffectType.MIRROR_PULSE_BEAT, swatchA = 0xFFA855F7, swatchB = 0xFFF43F5E),
        MotionBase("mf_tilt_h", "Flip + 90° Turn", "Mirror & Flip Geometry", "spin_reveal", false, 0f, flipH = true, rotateSteps = 1, swatchA = 0xFFF97316, swatchB = 0xFF38BDF8),
        MotionBase("mf_tilt_v", "Flip V + Zoom", "Mirror & Flip Geometry", "zoom_in", true, 90f, flipV = true, swatchA = 0xFF22C55E, swatchB = 0xFF7C3AED),

        // 8. Beat Bounce & Pulse (10)
        MotionBase("bb_bounce", "Bounce Beat Drop", "Beat Bounce & Pulse", "pop_in", true, 90f, fx = VideoEffectType.BOUNCE_MOTION, swatchA = 0xFFEC4899, swatchB = 0xFF00E5FF),
        MotionBase("bb_soft", "Soft Groove Bounce", "Beat Bounce & Pulse", "pop_in", false, 0f, fx = VideoEffectType.BOUNCE_SOFT_BEAT, swatchA = 0xFF38BDF8, swatchB = 0xFFA855F7),
        MotionBase("bb_hard", "Hard Drop Bounce", "Beat Bounce & Pulse", "pop_in", true, 90f, fx = VideoEffectType.BOUNCE_HARD_DROP, swatchA = 0xFFEF4444, swatchB = 0xFFFACC15),
        MotionBase("bb_808", "Hip-Hop 808 Jump", "Beat Bounce & Pulse", "pop_in", true, 90f, fx = VideoEffectType.BOUNCE_HIPHOP_808, swatchA = 0xFFF59E0B, swatchB = 0xFF0F172A),
        MotionBase("bb_edm", "EDM Festival Jump", "Beat Bounce & Pulse", "pop_in", true, 45f, fx = VideoEffectType.BOUNCE_EDM_JUMP, swatchA = 0xFF00E5FF, swatchB = 0xFFEC4899),
        MotionBase("bb_shots", "Beat Shots Stutter", "Beat Bounce & Pulse", "pop_in", true, 0f, fx = VideoEffectType.BEAT_SHOTS, swatchA = 0xFF7C3AED, swatchB = 0xFFF59E0B),
        MotionBase("bb_impact", "Beat Impact Hit", "Beat Bounce & Pulse", "pop_in", true, 0f, fx = VideoEffectType.BEAT_IMPACT_SHAKE, swatchA = 0xFFF43F5E, swatchB = 0xFF00E5FF),
        MotionBase("bb_rebound", "Rebound Swing", "Beat Bounce & Pulse", "spin_reveal", true, 20f, fx = VideoEffectType.REBOUND_SWING, swatchA = 0xFF10B981, swatchB = 0xFF38BDF8),
        MotionBase("bb_pend_h", "Hype Pendulum", "Beat Bounce & Pulse", "spin_reveal", true, 15f, fx = VideoEffectType.PENDULUM_HYPE, swatchA = 0xFFF97316, swatchB = 0xFF9333EA),
        MotionBase("bb_turbo_hit", "Turbo Rebound Hit", "Beat Bounce & Pulse", "pop_in", true, 0f, fx = VideoEffectType.REBOUND_TURBO_HIT, swatchA = 0xFFE879F9, swatchB = 0xFF06B6D4)
    )

    val presets: List<FxVaultPreset> by lazy {
        buildList(bases.size * tiers.size) {
            bases.forEach { b ->
                tiers.forEach { t ->
                    add(
                        FxVaultPreset(
                            id = "vm_${b.key}_${t.key}",
                            name = if (t.key == "smooth") b.name else "${b.name} ${t.suffix}",
                            superCategory = FxSuperCategory.MOTION_TRANSFORM,
                            subCategory = b.subCat,
                            badge = t.badge,
                            swatchA = b.swatchA,
                            swatchB = b.swatchB,
                            payload = FxVaultPayload.MotionTransform(
                                transformPresetId = b.transformId,
                                motionBlurEnabled = b.mbEnabled,
                                motionBlurStrength = if (b.mbEnabled) t.mbStrength else 0f,
                                motionBlurAngleDeg = b.mbAngle,
                                flipH = b.flipH,
                                flipV = b.flipV,
                                rotateSteps = b.rotateSteps,
                                speedHint = b.speedHint,
                                pairedEffect = b.fx,
                                pairedEffectIntensity = t.fxInt,
                                pairedEffectSpeed = t.fxSpd
                            )
                        )
                    )
                }
            }
        }
    }
}
