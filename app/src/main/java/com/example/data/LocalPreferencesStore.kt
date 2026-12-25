package com.example.data

import android.content.Context
import com.example.model.ExportBitrateTier
import com.example.model.ExportConfig
import com.example.model.SpeechCaptionLanguage
import org.json.JSONArray
import org.json.JSONObject

data class ExportHistoryEntry(
    val fileName: String,
    val shareUriString: String,
    val resolutionLabel: String,
    val sizeMb: Float,
    val exportedAtMs: Long
)

/**
 * Local device preferences store for default export settings, studio settings,
 * quick-start onboarding state, and exported videos gallery history.
 */
class LocalPreferencesStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadExportConfig(): ExportConfig = runCatching {
        val height = prefs.getInt(KEY_EXPORT_HEIGHT, 1080)
        val fps = prefs.getInt(KEY_EXPORT_FPS, 60)
        val tierId = prefs.getString(KEY_EXPORT_BITRATE_TIER, ExportBitrateTier.HIGH.id)
        val tier = ExportBitrateTier.entries.find { it.id == tierId } ?: ExportBitrateTier.HIGH
        val autoEnhance = prefs.getBoolean(KEY_AUTO_ENHANCE, true)
        val useHevc = prefs.getBoolean(KEY_USE_HEVC, false)
        val audioBitrateKbps = prefs.getInt(KEY_AUDIO_BITRATE, 256).coerceIn(192, 320)
        val highPrecisionOverlays = prefs.getBoolean(KEY_HIGH_PREC_OVERLAYS, true)
        ExportConfig(
            resolutionHeight = height,
            fps = fps,
            bitrateTier = tier,
            autoEnhanceQuality = autoEnhance,
            useHevc = useHevc,
            audioBitrateKbps = audioBitrateKbps,
            highPrecisionOverlays = highPrecisionOverlays
        )
    }.getOrDefault(ExportConfig())

    fun saveExportConfig(config: ExportConfig) {
        runCatching {
            prefs.edit()
                .putInt(KEY_EXPORT_HEIGHT, config.resolutionHeight)
                .putInt(KEY_EXPORT_FPS, config.fps)
                .putString(KEY_EXPORT_BITRATE_TIER, config.bitrateTier.id)
                .putBoolean(KEY_AUTO_ENHANCE, config.autoEnhanceQuality)
                .putBoolean(KEY_USE_HEVC, config.useHevc)
                .putInt(KEY_AUDIO_BITRATE, config.audioBitrateKbps)
                .putBoolean(KEY_HIGH_PREC_OVERLAYS, config.highPrecisionOverlays)
                .apply()
        }
    }

    fun loadDefaultCaptionLanguage(): SpeechCaptionLanguage {
        val savedName = prefs.getString(KEY_CAPTION_LANGUAGE, SpeechCaptionLanguage.HINGLISH.name)
        return SpeechCaptionLanguage.entries.find { it.name == savedName } ?: SpeechCaptionLanguage.HINGLISH
    }

    fun saveDefaultCaptionLanguage(lang: SpeechCaptionLanguage) {
        runCatching { prefs.edit().putString(KEY_CAPTION_LANGUAGE, lang.name).apply() }
    }

    fun isHapticEnabled(): Boolean = prefs.getBoolean(KEY_HAPTICS, true)

    fun setHapticEnabled(enabled: Boolean) {
        runCatching { prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply() }
    }

    fun isAutoSaveEnabled(): Boolean = prefs.getBoolean(KEY_AUTOSAVE, true)

    fun setAutoSaveEnabled(enabled: Boolean) {
        runCatching { prefs.edit().putBoolean(KEY_AUTOSAVE, enabled).apply() }
    }

    fun isOnboardingSeen(): Boolean = prefs.getBoolean(KEY_ONBOARDING_SEEN, false)

    fun markOnboardingSeen() {
        runCatching { prefs.edit().putBoolean(KEY_ONBOARDING_SEEN, true).apply() }
    }

    fun loadExportHistory(): List<ExportHistoryEntry> = runCatching {
        val raw = prefs.getString(KEY_EXPORT_HISTORY, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = ArrayList<ExportHistoryEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                ExportHistoryEntry(
                    fileName = o.optString("fn", "video.mp4"),
                    shareUriString = o.optString("uri", ""),
                    resolutionLabel = o.optString("res", "1080p"),
                    sizeMb = o.optDouble("mb", 0.0).toFloat(),
                    exportedAtMs = o.optLong("ts", 0L)
                )
            )
        }
        list.filter { it.shareUriString.isNotBlank() }
    }.getOrDefault(emptyList())

    fun addExportHistory(entry: ExportHistoryEntry): List<ExportHistoryEntry> {
        val updated = (listOf(entry) + loadExportHistory().filter { it.shareUriString != entry.shareUriString })
            .take(24)
        runCatching {
            val arr = JSONArray()
            updated.forEach { e ->
                arr.put(JSONObject().apply {
                    put("fn", e.fileName)
                    put("uri", e.shareUriString)
                    put("res", e.resolutionLabel)
                    put("mb", e.sizeMb.toDouble())
                    put("ts", e.exportedAtMs)
                })
            }
            prefs.edit().putString(KEY_EXPORT_HISTORY, arr.toString()).apply()
        }
        return updated
    }

    fun isAutoTrendingSyncEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_TRENDING_SYNC, true)

    fun setAutoTrendingSyncEnabled(enabled: Boolean) {
        runCatching { prefs.edit().putBoolean(KEY_AUTO_TRENDING_SYNC, enabled).apply() }
    }

    fun getLastTrendingSyncEpochMs(): Long = prefs.getLong(KEY_LAST_TRENDING_SYNC_MS, 0L)

    fun setLastTrendingSyncEpochMs(epochMs: Long) {
        runCatching { prefs.edit().putLong(KEY_LAST_TRENDING_SYNC_MS, epochMs).apply() }
    }

    fun loadPinnedToolIds(defaultIds: List<String> = DEFAULT_PINNED_TOOL_IDS): List<String> = runCatching {
        if (!prefs.contains(KEY_PINNED_TOOLS)) return@runCatching defaultIds
        val raw = prefs.getString(KEY_PINNED_TOOLS, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val result = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val id = arr.optString(i, "")
            if (id.isNotBlank() && !result.contains(id)) result.add(id)
        }
        result
    }.getOrDefault(defaultIds)

    fun savePinnedToolIds(ids: List<String>) {
        runCatching {
            val arr = JSONArray()
            ids.distinct().take(MAX_PINNED_TOOLS).forEach { arr.put(it) }
            prefs.edit().putString(KEY_PINNED_TOOLS, arr.toString()).apply()
        }
    }

    fun loadRecentToolIds(): List<String> = runCatching {
        val raw = prefs.getString(KEY_RECENT_TOOLS, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val result = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val id = arr.optString(i, "")
            if (id.isNotBlank() && !result.contains(id)) result.add(id)
        }
        result.take(MAX_RECENT_TOOLS)
    }.getOrDefault(emptyList())

    fun saveRecentToolIds(ids: List<String>) {
        runCatching {
            val arr = JSONArray()
            ids.distinct().take(MAX_RECENT_TOOLS).forEach { arr.put(it) }
            prefs.edit().putString(KEY_RECENT_TOOLS, arr.toString()).apply()
        }
    }

    fun loadDefaultSafeZoneId(): String =
        prefs.getString(KEY_DEFAULT_SAFE_ZONE, "none") ?: "none"

    fun saveDefaultSafeZoneId(id: String) {
        runCatching { prefs.edit().putString(KEY_DEFAULT_SAFE_ZONE, id).apply() }
    }

    companion object {
        val DEFAULT_PINNED_TOOL_IDS = listOf(
            "SPLIT",
            "AUTO_CAPTIONS",
            "TRANSITIONS",
            "FILTERS",
            "RECORD_VOICEOVER"
        )
        const val MAX_PINNED_TOOLS = 12
        const val MAX_RECENT_TOOLS = 6

        private const val PREFS_NAME = "techie_rai_studio_prefs"
        private const val KEY_EXPORT_HEIGHT = "export_height"
        private const val KEY_EXPORT_FPS = "export_fps"
        private const val KEY_EXPORT_BITRATE_TIER = "export_bitrate_tier"
        private const val KEY_AUTO_ENHANCE = "export_auto_enhance"
        private const val KEY_USE_HEVC = "export_use_hevc"
        private const val KEY_AUDIO_BITRATE = "export_audio_bitrate"
        private const val KEY_HIGH_PREC_OVERLAYS = "export_high_precision_overlays"
        private const val KEY_CAPTION_LANGUAGE = "default_caption_language"
        private const val KEY_HAPTICS = "haptic_feedback_enabled"
        private const val KEY_AUTOSAVE = "auto_save_enabled"
        private const val KEY_ONBOARDING_SEEN = "quick_start_onboarding_seen"
        private const val KEY_EXPORT_HISTORY = "exported_videos_history_json"
        private const val KEY_AUTO_TRENDING_SYNC = "auto_trending_templates_sync_enabled"
        private const val KEY_LAST_TRENDING_SYNC_MS = "last_trending_templates_sync_ms"
        private const val KEY_PINNED_TOOLS = "pinned_favorite_tools_json"
        private const val KEY_RECENT_TOOLS = "recent_used_tools_json"
        private const val KEY_DEFAULT_SAFE_ZONE = "default_social_safe_zone_id"
    }
}
