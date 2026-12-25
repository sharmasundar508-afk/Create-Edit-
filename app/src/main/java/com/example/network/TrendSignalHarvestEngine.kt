package com.example.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class TrendSignal(
    val topic: String,
    val source: String,
    val heatLabel: String = "",
    val categoryHint: String = "Reels"
)

data class TrendHarvestResult(
    val signals: List<TrendSignal>,
    val summaryLine: String,
    val harvestedAtMs: Long
)

/**
 * Fetches live real-world trending topics from public RSS feeds (Google Trends & Entertainment News)
 * so Create Edit's AI template generator automatically adapts to what's trending right now.
 */
object TrendSignalHarvestEngine {

    private const val TAG = "TrendSignalHarvest"
    private const val CONNECT_TIMEOUT_MS = 4500
    private const val READ_TIMEOUT_MS = 5500

    private val ITEM_REGEX = Regex("<item\\b[^>]*>(.*?)</item>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val TITLE_REGEX = Regex("<title\\b[^>]*>(.*?)</title>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val TRAFFIC_REGEX = Regex("<ht:approx_traffic\\b[^>]*>(.*?)</ht:approx_traffic>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    suspend fun harvestLiveSignals(maxSignals: Int = 10): TrendHarvestResult = withContext(Dispatchers.IO) {
        val feeds = listOf(
            "https://trends.google.com/trending/rss?geo=IN" to "Trends IN",
            "https://trends.google.com/trending/rss?geo=US" to "Trends Global",
            "https://news.google.com/rss/headlines/section/topic/ENTERTAINMENT?hl=en-IN&gl=IN&ceid=IN:en" to "Pop & Cinema"
        )

        val collected = mutableListOf<TrendSignal>()
        for ((url, source) in feeds) {
            val xml = fetchFeedText(url) ?: continue
            collected += parseRssXml(xml = xml, sourceLabel = source, maxItems = 6)
        }

        val unique = collected
            .filter { it.topic.length >= 2 }
            .distinctBy { it.topic.lowercase() }
            .take(maxSignals)

        val summary = unique.take(5).joinToString(" • ") { it.topic }
        TrendHarvestResult(
            signals = unique,
            summaryLine = summary,
            harvestedAtMs = System.currentTimeMillis()
        )
    }

    fun parseRssXml(
        xml: String,
        sourceLabel: String,
        maxItems: Int = 8
    ): List<TrendSignal> {
        if (xml.isBlank()) return emptyList()
        val results = mutableListOf<TrendSignal>()
        for (match in ITEM_REGEX.findAll(xml)) {
            if (results.size >= maxItems) break
            val block = match.groupValues.getOrNull(1) ?: continue
            val rawTitle = TITLE_REGEX.find(block)?.groupValues?.getOrNull(1).orEmpty()
            val cleanTitle = cleanXmlText(rawTitle)
                .substringBefore(" - Google")
                .substringBefore(" | ")
                .trim()
                .take(56)
            if (cleanTitle.isBlank()) continue
            val lower = cleanTitle.lowercase()
            if (lower == "daily search trends" || lower.startsWith("entertainment -")) continue

            val rawTraffic = TRAFFIC_REGEX.find(block)?.groupValues?.getOrNull(1).orEmpty()
            val heat = cleanXmlText(rawTraffic).take(16)
            val category = inferCategoryHint(lower)
            results += TrendSignal(
                topic = cleanTitle,
                source = sourceLabel,
                heatLabel = heat,
                categoryHint = category
            )
        }
        return results
    }

    private fun inferCategoryHint(lowerTopic: String): String = when {
        "trailer" in lowerTopic || "movie" in lowerTopic || "cinema" in lowerTopic || "film" in lowerTopic -> "Cinematic"
        "game" in lowerTopic || "esports" in lowerTopic || "bgmi" in lowerTopic || "youtube" in lowerTopic -> "YouTube"
        "vlog" in lowerTopic || "travel" in lowerTopic || "festival" in lowerTopic -> "Vlog"
        "launch" in lowerTopic || "iphone" in lowerTopic || "review" in lowerTopic -> "Promo"
        else -> "Reels"
    }

    private fun cleanXmlText(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("<![CDATA[") && text.endsWith("]]>")) {
            text = text.removePrefix("<![CDATA[").removeSuffix("]]>")
        }
        return text
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun fetchFeedText(urlString: String): String? = runCatching {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "CreateEditStudio/1.0 (Android)")
            setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml;q=0.9")
        }
        try {
            if (conn.responseCode !in 200..299) {
                Log.w(TAG, "Trend RSS $urlString returned HTTP ${conn.responseCode}")
                return@runCatching null
            }
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                reader.readText()
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
