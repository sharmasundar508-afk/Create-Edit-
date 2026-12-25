package com.example.data

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.example.ai.ProOnlineAiEngines
import com.example.model.AspectRatioOption
import com.example.model.ColorGradingConfig
import com.example.model.ColorLutPreset
import com.example.model.ExportPreset
import com.example.model.QualityEnhancePreset
import com.example.model.StarterProjectTemplate
import com.example.model.TemplateCategory
import com.example.model.TemplateSceneSpec
import com.example.model.TextAnimationPreset
import com.example.model.TextOverlayItem
import com.example.model.TextTitleFont
import com.example.model.TransitionConfig
import com.example.model.TransitionEasing
import com.example.model.TransitionPreset
import com.example.model.VideoEffectClip
import com.example.model.VideoEffectType
import com.example.network.TrendSignalHarvestEngine
import com.example.network.TrendingTemplateSyncJobService
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

data class TrendingCacheSnapshot(
    val templates: List<StarterProjectTemplate> = emptyList(),
    val topics: List<String> = emptyList(),
    val syncedAtMs: Long = 0L
)

data class AutoSyncOutcome(
    val templates: List<StarterProjectTemplate>,
    val topics: List<String>,
    val syncedAtMs: Long,
    val publishedToCloudCount: Int
)

/**
 * Coordinates automatic discovery, AI template blueprint generation, disk caching (offline availability),
 * and signed-in Firestore cloud broadcasting for viral trending templates.
 */
object AutoTrendingTemplateSyncManager {

    private const val TAG = "AutoTrendSync"
    private const val CACHE_FILE_NAME = "trending_templates_cache.json"
    private const val SYNC_JOB_ID = 7041
    const val SYNC_INTERVAL_MS = 6L * 60L * 60L * 1000L
    const val BACKGROUND_JOB_INTERVAL_MS = 12L * 60L * 60L * 1000L

    private val syncMutex = Mutex()
    private val fileLock = Any()

    private val palettePairs = listOf(
        0xFF00E5FFL to 0xFF7C3AEDL,
        0xFFEC4899L to 0xFF38BDF8L,
        0xFFF97316L to 0xFFFACC15L,
        0xFF10B981L to 0xFF0EA5E9L
    )

    fun isCacheStale(
        lastSyncMs: Long,
        nowMs: Long = System.currentTimeMillis(),
        intervalMs: Long = SYNC_INTERVAL_MS
    ): Boolean {
        if (lastSyncMs <= 0L) return true
        return (nowMs - lastSyncMs) >= intervalMs
    }

    fun loadCachedSnapshot(context: Context): TrendingCacheSnapshot {
        val file = File(context.applicationContext.filesDir, CACHE_FILE_NAME)
        val raw = synchronized(fileLock) {
            if (!file.exists()) return TrendingCacheSnapshot()
            runCatching { file.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
        }
        return decodeCachePayload(raw)
    }

    fun saveCachedSnapshot(
        context: Context,
        templates: List<StarterProjectTemplate>,
        topics: List<String>,
        syncedAtMs: Long
    ) {
        val bounded = templates.distinctBy { it.id }.take(24)
        val json = encodeCachePayload(
            TrendingCacheSnapshot(
                templates = bounded,
                topics = topics.distinct().take(10),
                syncedAtMs = syncedAtMs
            )
        )
        val appCtx = context.applicationContext
        val file = File(appCtx.filesDir, CACHE_FILE_NAME)
        synchronized(fileLock) {
            runCatching { file.writeText(json, Charsets.UTF_8) }
        }
        LocalPreferencesStore(appCtx).setLastTrendingSyncEpochMs(syncedAtMs)
    }

    suspend fun syncNow(
        context: Context,
        topicFilter: String = "",
        publishToCloud: Boolean = true
    ): Result<AutoSyncOutcome> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            try {
                val appCtx = context.applicationContext
                val harvest = runCatching { TrendSignalHarvestEngine.harvestLiveSignals() }
                    .getOrElse {
                        com.example.network.TrendHarvestResult(
                            signals = emptyList(),
                            summaryLine = "",
                            harvestedAtMs = System.currentTimeMillis()
                        )
                    }
                val liveTopics = harvest.signals.map { it.topic }.distinct().take(10)
                val generatedResult = ProOnlineAiEngines.fetchLiveTrendingTemplates(
                    topicFilter = topicFilter,
                    liveTrendSignals = harvest.signals
                )
                val fresh = generatedResult.getOrElse { err ->
                    return@withLock Result.failure(err)
                }

                val existing = loadCachedSnapshot(appCtx)
                val mergedTemplates = (fresh + existing.templates).distinctBy { it.id }.take(24)
                val mergedTopics = if (liveTopics.isNotEmpty()) liveTopics else existing.topics
                val nowMs = System.currentTimeMillis()
                saveCachedSnapshot(appCtx, mergedTemplates, mergedTopics, nowMs)

                var cloudPublished = 0
                val signedIn = runCatching {
                    com.google.firebase.FirebaseApp.getApps(appCtx).isNotEmpty() &&
                        FirebaseAuth.getInstance().currentUser != null
                }.getOrDefault(false)
                if (publishToCloud && signedIn) {
                    val primaryTopic = topicFilter.trim().ifBlank {
                        harvest.summaryLine.ifBlank { "Live Trends" }
                    }
                    cloudPublished = runCatching {
                        CloudSyncRepository(appCtx)
                            .publishTrendingTemplatesBatch(fresh, primaryTopic)
                            .getOrDefault(0)
                    }.getOrDefault(0)
                }

                Result.success(
                    AutoSyncOutcome(
                        templates = mergedTemplates,
                        topics = mergedTopics,
                        syncedAtMs = nowMs,
                        publishedToCloudCount = cloudPublished
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.w(TAG, "Auto trending template sync failed", t)
                Result.failure(if (t is Exception) t else RuntimeException(t))
            }
        }
    }

    fun scheduleBackgroundSync(context: Context, enabled: Boolean) {
        val appCtx = context.applicationContext
        val scheduler = appCtx.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        if (!enabled) {
            runCatching { scheduler.cancel(SYNC_JOB_ID) }
            return
        }
        val existing = scheduler.allPendingJobs.any { it.id == SYNC_JOB_ID }
        if (existing) return

        val component = ComponentName(appCtx, TrendingTemplateSyncJobService::class.java)
        val jobInfo = JobInfo.Builder(SYNC_JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(BACKGROUND_JOB_INTERVAL_MS)
            .setRequiresBatteryNotLow(true)
            .build()
        runCatching { scheduler.schedule(jobInfo) }
    }

    fun fromTrendingRecord(record: TrendingTemplateRecord, colorIndex: Int = 0): StarterProjectTemplate {
        val category = runCatching { TemplateCategory.valueOf(record.category) }
            .getOrDefault(TemplateCategory.REELS)
        val ratio = runCatching { AspectRatioOption.valueOf(record.aspectRatio) }
            .getOrDefault(AspectRatioOption.RATIO_9_16)
        val lut = runCatching { ColorLutPreset.valueOf(record.lutPreset) }
            .getOrDefault(ColorLutPreset.ANIME_VIBRANT)
        val fxType = runCatching { VideoEffectType.valueOf(record.effectType) }
            .getOrDefault(VideoEffectType.TIME_ECHO_4D)
        val trans = runCatching { TransitionPreset.valueOf(record.transitionPreset) }
            .getOrDefault(TransitionPreset.GLITCH_CUT)

        return buildTemplateFromBlueprint(
            id = "cloud_${record.id}",
            name = record.title.ifBlank { "Live Cloud Trend" },
            category = category,
            tagline = record.tagline.ifBlank { "Auto-synced cloud trending blueprint." },
            aspectRatio = ratio,
            audioTrackId = record.audioTrackId.ifBlank { "drift_phonk_808" },
            lutPreset = lut,
            effectType = fxType,
            transitionPreset = trans,
            popularityLabel = record.popularityLabel.ifBlank { "Cloud Live" },
            headline1 = record.headline1.ifBlank { "TRENDING NOW" },
            headline2 = record.headline2.ifBlank { "NEXT CLIP" },
            captionHook = record.captionHook.ifBlank { "WAIT FOR IT" },
            tags = (record.tags + listOf("live", "trending", "cloud")).distinct(),
            trendSourceLabel = record.trendTopic.ifBlank { "Cloud Trend Feed" },
            colorIndex = colorIndex
        )
    }

    fun buildTemplateFromBlueprint(
        id: String,
        name: String,
        category: TemplateCategory,
        tagline: String,
        aspectRatio: AspectRatioOption,
        audioTrackId: String,
        lutPreset: ColorLutPreset,
        effectType: VideoEffectType,
        transitionPreset: TransitionPreset,
        popularityLabel: String,
        headline1: String,
        headline2: String,
        captionHook: String,
        tags: List<String>,
        trendSourceLabel: String,
        colorIndex: Int = 0
    ): StarterProjectTemplate {
        val (accentA, accentB) = palettePairs[colorIndex.mod(palettePairs.size)]
        return StarterProjectTemplate(
            id = id,
            name = name,
            category = category,
            tagline = tagline,
            aspectRatio = aspectRatio,
            accentHexA = accentA,
            accentHexB = accentB,
            audioTrackId = audioTrackId,
            audioVolume = 0.80f,
            colorGrading = ColorGradingConfig(
                contrast = 0.16f,
                vibrance = 0.18f,
                lutPreset = lutPreset,
                lutIntensity = 0.72f
            ),
            qualityPreset = QualityEnhancePreset.VIVID_HDR,
            scenes = listOf(
                TemplateSceneSpec(
                    sceneTag = "TREND • 01",
                    headline = headline1.uppercase().take(34),
                    subtitle = "Tap to drop your opening clip",
                    durationMs = 2800L,
                    startColorInt = 0xFF090D16.toInt(),
                    midColorInt = accentA.toInt(),
                    endColorInt = 0xFF1E1B4B.toInt(),
                    transitionOut = TransitionConfig(
                        preset = transitionPreset,
                        durationMs = 400L,
                        easing = TransitionEasing.PUNCH
                    )
                ),
                TemplateSceneSpec(
                    sceneTag = "DROP • 02",
                    headline = headline2.uppercase().take(34),
                    subtitle = "Beat-synced main showcase clip",
                    durationMs = 3400L,
                    startColorInt = 0xFF0F172A.toInt(),
                    midColorInt = accentB.toInt(),
                    endColorInt = 0xFF090D16.toInt()
                )
            ),
            textOverlays = listOf(
                TextOverlayItem(
                    text = captionHook.take(40),
                    font = TextTitleFont.BEBAS_NEUE,
                    fontSizeSp = 50f,
                    textColorHex = 0xFFFFFFFF,
                    outlineColorHex = 0xFF000000,
                    outlineWidthDp = 4f,
                    glowColorHex = accentA,
                    glowIntensity = 0.80f,
                    positionX = 0f,
                    positionY = 0.56f,
                    startTimeMs = 250L,
                    durationMs = 2400L,
                    entryAnimation = TextAnimationPreset.POP_SCALE
                )
            ),
            effectClips = listOf(
                VideoEffectClip(
                    type = effectType,
                    startTimeMs = 2600L,
                    durationMs = 2800L,
                    intensity = effectType.defaultIntensity
                )
            ),
            recommendedExportPreset = if (aspectRatio == AspectRatioOption.RATIO_16_9) {
                ExportPreset.YOUTUBE_4K
            } else {
                ExportPreset.SOCIAL_1080_60
            },
            isTrending = true,
            isNew = true,
            popularityLabel = popularityLabel.take(24),
            tags = tags.filter { it.isNotBlank() }.distinct(),
            isLiveOnline = true,
            trendSourceLabel = trendSourceLabel
        )
    }

    private fun escapeJson(value: String): String = buildString(value.length + 4) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
    }

    fun encodeCachePayload(snapshot: TrendingCacheSnapshot): String = buildString {
        append("{")
        append("\"syncedAtMs\":").append(snapshot.syncedAtMs).append(",")
        append("\"topics\":[")
        snapshot.topics.forEachIndexed { idx, t ->
            if (idx > 0) append(",")
            append("\"").append(escapeJson(t)).append("\"")
        }
        append("],")
        append("\"templates\":[")
        snapshot.templates.forEachIndexed { idx, tpl ->
            if (idx > 0) append(",")
            append("{")
            append("\"id\":\"").append(escapeJson(tpl.id)).append("\",")
            append("\"name\":\"").append(escapeJson(tpl.name)).append("\",")
            append("\"category\":\"").append(escapeJson(tpl.category.name)).append("\",")
            append("\"tagline\":\"").append(escapeJson(tpl.tagline)).append("\",")
            append("\"aspectRatio\":\"").append(escapeJson(tpl.aspectRatio.name)).append("\",")
            append("\"audioTrackId\":\"").append(escapeJson(tpl.audioTrackId)).append("\",")
            append("\"lutPreset\":\"").append(escapeJson(tpl.colorGrading.lutPreset.name)).append("\",")
            val fxName = tpl.effectClips.firstOrNull()?.type?.name ?: VideoEffectType.TIME_ECHO_4D.name
            val transName = tpl.scenes.firstOrNull()?.transitionOut?.preset?.name ?: TransitionPreset.GLITCH_CUT.name
            append("\"effectType\":\"").append(escapeJson(fxName)).append("\",")
            append("\"transitionPreset\":\"").append(escapeJson(transName)).append("\",")
            append("\"popularityLabel\":\"").append(escapeJson(tpl.popularityLabel)).append("\",")
            append("\"headline1\":\"").append(escapeJson(tpl.scenes.getOrNull(0)?.headline ?: "TRENDING NOW")).append("\",")
            append("\"headline2\":\"").append(escapeJson(tpl.scenes.getOrNull(1)?.headline ?: "NEXT CLIP")).append("\",")
            append("\"captionHook\":\"").append(escapeJson(tpl.textOverlays.firstOrNull()?.text ?: tpl.name.uppercase())).append("\",")
            append("\"trendSourceLabel\":\"").append(escapeJson(tpl.trendSourceLabel)).append("\",")
            append("\"tags\":[")
            tpl.tags.forEachIndexed { tIdx, tag ->
                if (tIdx > 0) append(",")
                append("\"").append(escapeJson(tag)).append("\"")
            }
            append("]")
            append("}")
        }
        append("]")
        append("}")
    }

    fun decodeCachePayload(rawJson: String): TrendingCacheSnapshot {
        if (rawJson.isBlank()) return TrendingCacheSnapshot()
        return runCatching {
            val root = SimpleJsonReader(rawJson).parseValue() as? Map<*, *> ?: return TrendingCacheSnapshot()
            val syncedAtMs = (root["syncedAtMs"] as? Number)?.toLong() ?: 0L
            val topics = (root["topics"] as? List<*>)
                ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotBlank() } }
                .orEmpty()
            val rawTemplates = root["templates"] as? List<*> ?: emptyList<Any>()
            val templates = buildList {
                rawTemplates.forEachIndexed { i, entry ->
                    val o = entry as? Map<*, *> ?: return@forEachIndexed
                    val id = (o["id"] as? String)?.trim().orEmpty()
                    val name = (o["name"] as? String)?.trim().orEmpty()
                    if (id.isBlank() || name.isBlank()) return@forEachIndexed
                    val category = runCatching {
                        TemplateCategory.valueOf((o["category"] as? String) ?: "REELS")
                    }.getOrDefault(TemplateCategory.REELS)
                    val ratio = runCatching {
                        AspectRatioOption.valueOf((o["aspectRatio"] as? String) ?: "RATIO_9_16")
                    }.getOrDefault(AspectRatioOption.RATIO_9_16)
                    val lut = runCatching {
                        ColorLutPreset.valueOf((o["lutPreset"] as? String) ?: "ANIME_VIBRANT")
                    }.getOrDefault(ColorLutPreset.ANIME_VIBRANT)
                    val fx = runCatching {
                        VideoEffectType.valueOf((o["effectType"] as? String) ?: "TIME_ECHO_4D")
                    }.getOrDefault(VideoEffectType.TIME_ECHO_4D)
                    val trans = runCatching {
                        TransitionPreset.valueOf((o["transitionPreset"] as? String) ?: "GLITCH_CUT")
                    }.getOrDefault(TransitionPreset.GLITCH_CUT)
                    val tags = (o["tags"] as? List<*>)
                        ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotBlank() } }
                        .orEmpty()
                    add(
                        buildTemplateFromBlueprint(
                            id = id,
                            name = name,
                            category = category,
                            tagline = (o["tagline"] as? String) ?: "Auto-synced trending edit.",
                            aspectRatio = ratio,
                            audioTrackId = (o["audioTrackId"] as? String) ?: "drift_phonk_808",
                            lutPreset = lut,
                            effectType = fx,
                            transitionPreset = trans,
                            popularityLabel = (o["popularityLabel"] as? String) ?: "Live Hot",
                            headline1 = (o["headline1"] as? String) ?: "TRENDING NOW",
                            headline2 = (o["headline2"] as? String) ?: "NEXT CLIP",
                            captionHook = (o["captionHook"] as? String) ?: name.uppercase(),
                            tags = tags,
                            trendSourceLabel = (o["trendSourceLabel"] as? String) ?: "",
                            colorIndex = i
                        )
                    )
                }
            }
            TrendingCacheSnapshot(templates = templates, topics = topics, syncedAtMs = syncedAtMs)
        }.getOrDefault(TrendingCacheSnapshot())
    }

    private class SimpleJsonReader(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++ // '{'
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                if (pos < src.length && src[pos] == ':') pos++
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == '}') pos++
                    break
                }
            }
            return map
        }

        private fun parseArray(): List<Any?> {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list += parseValue()
                skipWhitespace()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else {
                    if (pos < src.length && src[pos] == ']') pos++
                    break
                }
            }
            return list
        }

        private fun parseString(): String {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> if (pos < src.length) {
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> if (pos + 4 <= src.length) {
                                val code = src.substring(pos, pos + 4).toIntOrNull(16)
                                if (code != null) sb.append(code.toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        private fun parseBoolean(): Boolean {
            return if (src.startsWith("true", pos)) {
                pos += 4
                true
            } else {
                pos += 5
                false
            }
        }

        private fun parseNull(): Any? {
            pos += 4
            return null
        }

        private fun parseNumber(): Number {
            val start = pos
            while (pos < src.length && src[pos] in "-0123456789.eE+") pos++
            val raw = src.substring(start, pos)
            return raw.toLongOrNull() ?: raw.toDoubleOrNull() ?: 0L
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
