package com.example.media

import android.app.ActivityManager
import android.content.Context
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import android.os.PowerManager
import com.example.model.ExportConfig
import com.example.model.PreviewQualityMode
import java.util.Locale

enum class DeviceTier(val label: String, val badge: String) {
    FLAGSHIP("Flagship Pro", "PRO TIER"),
    MID_RANGE("Balanced Studio", "MID TIER"),
    ENTRY_BUDGET("Lightweight Turbo", "LITE TIER")
}

enum class ThermalHealth(val label: String) {
    COOL("Cool & Optimal"),
    MODERATE("Warm • Balanced"),
    THROTTLING("Hot • Thermal Guard Active")
}

data class DeviceHardwareProfile(
    val deviceName: String,
    val totalRamMb: Int,
    val availableRamMb: Int,
    val cpuCores: Int,
    val glesVersion: String,
    val thermalHealth: ThermalHealth,
    val h264MaxHeight: Int,
    val h264Supports60Fps: Boolean,
    val hevcHardwareSupported: Boolean,
    val hevcMaxHeight: Int,
    val performanceScore: Int,
    val tier: DeviceTier,
    val recommendedPreviewQuality: PreviewQualityMode,
    val recommendedProxyHeight: Int,
    val recommendedMaxExportHeight: Int,
    val recommendedMaxExportFps: Int,
    val recommendedThumbCacheKb: Int,
    val preferHevc: Boolean,
    val recommendedVfxStackBudget: Int,
    val autoTuneSummary: String
) {
    val encoderMatrixSummary: String
        get() {
            val avc = "H.264 ${heightLabel(h264MaxHeight)}${if (h264Supports60Fps) " 60fps" else " 30fps"}"
            val hevc = if (hevcHardwareSupported) "HEVC ${heightLabel(hevcMaxHeight)} ✓" else "HEVC N/A"
            return "$avc  •  $hevc"
        }

    private fun heightLabel(h: Int): String = when {
        h >= 2160 -> "4K"
        h >= 1440 -> "2K"
        h >= 1080 -> "1080p"
        else -> "720p"
    }
}

/**
 * Smart Device Performance Auto-Tuner & Hardware Diagnostics Engine.
 * Inspects real Android RAM, CPU cores, OpenGL ES version, Thermal API status, and MediaCodec
 * hardware video encoder capabilities so Create Edit automatically tunes preview quality,
 * proxy resolution, thumbnail LRU cache size, and export codec limits for every phone tier.
 */
object DevicePerformanceTuner {

    @Volatile
    private var cachedProfile: DeviceHardwareProfile? = null

    fun probeDevice(context: Context, forceRefresh: Boolean = false): DeviceHardwareProfile {
        if (!forceRefresh) {
            cachedProfile?.let { return it }
        }
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { am?.getMemoryInfo(memInfo) }

        val totalRamMb = if (memInfo.totalMem > 0L) {
            (memInfo.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(1024)
        } else 4096
        val availRamMb = if (memInfo.availMem > 0L) {
            (memInfo.availMem / (1024L * 1024L)).toInt().coerceAtLeast(256)
        } else totalRamMb / 2

        val cpuCores = Runtime.getRuntime().availableProcessors().coerceIn(2, 16)
        val glesVersion = runCatching {
            am?.deviceConfigurationInfo?.glEsVersion ?: "3.0"
        }.getOrDefault("3.0")

        val thermalHealth = readThermalHealth(appCtx)
        val codecCaps = probeHardwareVideoEncoders()

        val brand = Build.MANUFACTURER.orEmpty().trim().replaceFirstChar { it.uppercase(Locale.US) }
        val model = Build.MODEL.orEmpty().trim()
        val deviceName = when {
            brand.isBlank() && model.isBlank() -> "Android Studio Device"
            model.startsWith(brand, ignoreCase = true) -> model
            else -> "$brand $model".trim()
        }

        val profile = computeProfileFromSpecs(
            deviceName = deviceName,
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            cpuCores = cpuCores,
            glesVersion = glesVersion,
            thermalHealth = thermalHealth,
            h264MaxHeight = codecCaps.h264MaxHeight,
            h264Supports60Fps = codecCaps.h264Supports60Fps,
            hevcHardwareSupported = codecCaps.hevcHardwareSupported,
            hevcMaxHeight = codecCaps.hevcMaxHeight
        )
        cachedProfile = profile
        return profile
    }

    /**
     * Pure JVM-testable scoring & recommendation engine.
     * Deterministically computes a 0..100 performance score and safe studio defaults.
     */
    fun computeProfileFromSpecs(
        deviceName: String,
        totalRamMb: Int,
        availableRamMb: Int,
        cpuCores: Int,
        glesVersion: String,
        thermalHealth: ThermalHealth,
        h264MaxHeight: Int,
        h264Supports60Fps: Boolean,
        hevcHardwareSupported: Boolean,
        hevcMaxHeight: Int
    ): DeviceHardwareProfile {
        val ramScore = when {
            totalRamMb >= 10_000 -> 34
            totalRamMb >= 7_200 -> 28
            totalRamMb >= 5_200 -> 21
            totalRamMb >= 3_600 -> 14
            else -> 7
        }
        val freeRamBonus = when {
            availableRamMb >= 3_000 -> 6
            availableRamMb >= 1_500 -> 3
            else -> 0
        }
        val cpuScore = when {
            cpuCores >= 8 -> 20
            cpuCores >= 6 -> 15
            cpuCores >= 4 -> 10
            else -> 5
        }
        val glesFloat = glesVersion.toFloatOrNull() ?: 3.0f
        val gpuScore = when {
            glesFloat >= 3.2f -> 15
            glesFloat >= 3.0f -> 10
            else -> 5
        }
        val encoderScore = buildEncoderScore(
            h264MaxHeight = h264MaxHeight,
            h264Supports60Fps = h264Supports60Fps,
            hevcHardwareSupported = hevcHardwareSupported,
            hevcMaxHeight = hevcMaxHeight
        )
        val thermalPenalty = when (thermalHealth) {
            ThermalHealth.COOL -> 0
            ThermalHealth.MODERATE -> 6
            ThermalHealth.THROTTLING -> 16
        }

        val score = (ramScore + freeRamBonus + cpuScore + gpuScore + encoderScore - thermalPenalty)
            .coerceIn(15, 100)

        val tier = when {
            score >= 76 && totalRamMb >= 7_000 && thermalHealth != ThermalHealth.THROTTLING -> DeviceTier.FLAGSHIP
            score >= 48 && totalRamMb >= 3_600 -> DeviceTier.MID_RANGE
            else -> DeviceTier.ENTRY_BUDGET
        }

        val maxSupportedHeight = maxOf(h264MaxHeight, if (hevcHardwareSupported) hevcMaxHeight else 0)
            .coerceIn(720, 2160)

        val recommendedPreview = when {
            thermalHealth == ThermalHealth.THROTTLING -> PreviewQualityMode.QUARTER
            tier == DeviceTier.FLAGSHIP -> PreviewQualityMode.AUTO
            tier == DeviceTier.MID_RANGE -> PreviewQualityMode.HALF
            else -> PreviewQualityMode.QUARTER
        }

        val recommendedProxyHeight = when {
            thermalHealth == ThermalHealth.THROTTLING -> 360
            tier == DeviceTier.FLAGSHIP -> 540
            tier == DeviceTier.MID_RANGE -> 480
            else -> 360
        }

        val recommendedExportHeight = when (tier) {
            DeviceTier.FLAGSHIP -> if (maxSupportedHeight >= 2160) 2160 else 1080
            DeviceTier.MID_RANGE -> if (maxSupportedHeight >= 1080) 1080 else 720
            DeviceTier.ENTRY_BUDGET -> 720
        }

        val recommendedExportFps = when {
            thermalHealth == ThermalHealth.THROTTLING -> 30
            tier == DeviceTier.FLAGSHIP && h264Supports60Fps -> 60
            tier == DeviceTier.MID_RANGE && h264Supports60Fps -> 30
            else -> 30
        }

        val recommendedCacheKb = when (tier) {
            DeviceTier.FLAGSHIP -> 32 * 1024 // 32 MB LRU thumbnail pool
            DeviceTier.MID_RANGE -> 16 * 1024 // 16 MB LRU thumbnail pool
            DeviceTier.ENTRY_BUDGET -> 8 * 1024 // 8 MB safe low-RAM pool
        }

        val vfxBudget = when (tier) {
            DeviceTier.FLAGSHIP -> 10
            DeviceTier.MID_RANGE -> 6
            DeviceTier.ENTRY_BUDGET -> 3
        }

        val preferHevc = tier == DeviceTier.FLAGSHIP && hevcHardwareSupported && hevcMaxHeight >= 2160

        val summary = when {
            thermalHealth == ThermalHealth.THROTTLING ->
                "Thermal Guard active: 360p proxy + Quarter preview + 30fps export keeps edits smooth without overheating."
            tier == DeviceTier.FLAGSHIP ->
                "Flagship GPU & RAM detected: Auto Proxy (540p), 32MB cache pool & up to ${recommendedExportHeight}p ${recommendedExportFps}fps export unlocked."
            tier == DeviceTier.MID_RANGE ->
                "Balanced Studio profile: Half preview + 480p proxies + 1080p ${recommendedExportFps}fps hardware H.264 export for zero-lag editing."
            else ->
                "Lightweight Turbo profile: Quarter preview + 360p proxies + 8MB safe RAM pool prevents crashes on low-memory devices."
        }

        return DeviceHardwareProfile(
            deviceName = deviceName,
            totalRamMb = totalRamMb,
            availableRamMb = availableRamMb,
            cpuCores = cpuCores,
            glesVersion = glesVersion,
            thermalHealth = thermalHealth,
            h264MaxHeight = h264MaxHeight,
            h264Supports60Fps = h264Supports60Fps,
            hevcHardwareSupported = hevcHardwareSupported,
            hevcMaxHeight = hevcMaxHeight,
            performanceScore = score,
            tier = tier,
            recommendedPreviewQuality = recommendedPreview,
            recommendedProxyHeight = recommendedProxyHeight,
            recommendedMaxExportHeight = recommendedExportHeight,
            recommendedMaxExportFps = recommendedExportFps,
            recommendedThumbCacheKb = recommendedCacheKb,
            preferHevc = preferHevc,
            recommendedVfxStackBudget = vfxBudget,
            autoTuneSummary = summary
        )
    }

    /**
     * Guards against hardware MediaCodec failures before starting export by capping unsupported
     * codecs or resolutions to what the device's physical encoder supports.
     */
    fun sanitizeExportConfig(config: ExportConfig, profile: DeviceHardwareProfile): ExportConfig {
        val safeHevc = config.useHevc && profile.hevcHardwareSupported
        val codecCapHeight = if (safeHevc) profile.hevcMaxHeight else profile.h264MaxHeight
        val safeHeight = config.resolutionHeight.coerceAtMost(codecCapHeight.coerceAtLeast(720))
        val safeFps = when {
            !profile.h264Supports60Fps && config.fps > 30 -> 30
            profile.tier == DeviceTier.ENTRY_BUDGET && config.fps > 60 -> 60
            else -> config.fps
        }
        return config.copy(
            resolutionHeight = safeHeight,
            fps = safeFps,
            useHevc = safeHevc
        )
    }

    private fun buildEncoderScore(
        h264MaxHeight: Int,
        h264Supports60Fps: Boolean,
        hevcHardwareSupported: Boolean,
        hevcMaxHeight: Int
    ): Int {
        var pts = 0
        pts += when {
            h264MaxHeight >= 2160 -> 12
            h264MaxHeight >= 1440 -> 9
            h264MaxHeight >= 1080 -> 7
            else -> 3
        }
        if (h264Supports60Fps) pts += 5
        if (hevcHardwareSupported) {
            pts += if (hevcMaxHeight >= 2160) 8 else 5
        }
        return pts
    }

    private data class EncoderCapabilities(
        val h264MaxHeight: Int,
        val h264Supports60Fps: Boolean,
        val hevcHardwareSupported: Boolean,
        val hevcMaxHeight: Int
    )

    private fun readThermalHealth(context: Context): ThermalHealth {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return ThermalHealth.COOL
        return runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            when (pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE) {
                PowerManager.THERMAL_STATUS_NONE,
                PowerManager.THERMAL_STATUS_LIGHT -> ThermalHealth.COOL
                PowerManager.THERMAL_STATUS_MODERATE -> ThermalHealth.MODERATE
                else -> ThermalHealth.THROTTLING
            }
        }.getOrDefault(ThermalHealth.COOL)
    }

    private fun probeHardwareVideoEncoders(): EncoderCapabilities {
        var h264MaxH = 1080
        var h26460Fps = false
        var hevcHw = false
        var hevcMaxH = 1080

        runCatching {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            for (info in list.codecInfos) {
                if (!info.isEncoder) continue
                val isHardware = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    info.isHardwareAccelerated
                } else {
                    val name = info.name.lowercase(Locale.US)
                    !name.startsWith("omx.google.") && !name.startsWith("c2.android.")
                }
                if (!isHardware) continue

                for (type in info.supportedTypes) {
                    if (type.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true)) {
                        val caps = runCatching { info.getCapabilitiesForType(type)?.videoCapabilities }.getOrNull()
                        if (caps != null) {
                            val supportedH = when {
                                caps.isSizeSupported(3840, 2160) || caps.isSizeSupported(2160, 3840) -> 2160
                                caps.isSizeSupported(2560, 1440) || caps.isSizeSupported(1440, 2560) -> 1440
                                caps.isSizeSupported(1920, 1080) || caps.isSizeSupported(1080, 1920) -> 1080
                                else -> 720
                            }
                            if (supportedH > h264MaxH) h264MaxH = supportedH
                            if (caps.areSizeAndRateSupported(1920, 1080, 60.0) ||
                                caps.areSizeAndRateSupported(1080, 1920, 60.0)
                            ) {
                                h26460Fps = true
                            }
                        }
                    } else if (type.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)) {
                        hevcHw = true
                        val caps = runCatching { info.getCapabilitiesForType(type)?.videoCapabilities }.getOrNull()
                        if (caps != null) {
                            val supportedH = when {
                                caps.isSizeSupported(3840, 2160) || caps.isSizeSupported(2160, 3840) -> 2160
                                caps.isSizeSupported(2560, 1440) || caps.isSizeSupported(1440, 2560) -> 1440
                                caps.isSizeSupported(1920, 1080) || caps.isSizeSupported(1080, 1920) -> 1080
                                else -> 720
                            }
                            if (supportedH > hevcMaxH) hevcMaxH = supportedH
                        }
                    }
                }
            }
        }

        return EncoderCapabilities(
            h264MaxHeight = h264MaxH,
            h264Supports60Fps = h26460Fps,
            hevcHardwareSupported = hevcHw,
            hevcMaxHeight = hevcMaxH
        )
    }
}
