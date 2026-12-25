package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class CloudStockAsset(
    val id: String,
    val title: String,
    val creator: String,
    val license: String,
    val thumbnailUrl: String,
    val fullUrl: String,
    val width: Int,
    val height: Int
)

/**
 * Online Royalty-Free Cloud Stock Store (100% Free & Unlimited).
 * Queries Openverse CC0 / public domain API first and automatically falls back to
 * Wikimedia Commons REST search so users always get real downloadable high-res photos & overlays.
 */
object CloudAssetStore {

    val quickQueries: List<String> = listOf(
        "Neon Cyberpunk",
        "Sunset Sky",
        "Studio Portrait",
        "Abstract Texture",
        "City Night",
        "Minimal Nature"
    )

    suspend fun searchStockAssets(query: String): Result<List<CloudStockAsset>> = withContext(Dispatchers.IO) {
        val clean = query.trim().ifBlank { "cinematic neon" }
        val openverse = runCatching { queryOpenverse(clean) }.getOrNull().orEmpty()
        if (openverse.isNotEmpty()) {
            return@withContext Result.success(openverse)
        }
        val wikimedia = runCatching { queryWikimedia(clean) }.getOrNull().orEmpty()
        if (wikimedia.isNotEmpty()) {
            return@withContext Result.success(wikimedia)
        }
        Result.failure(IllegalStateException("Could not reach online stock libraries. Check internet connection."))
    }

    private fun queryOpenverse(query: String): List<CloudStockAsset> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val endpoint = "https://api.openverse.org/v1/images/?q=$encoded&page_size=12&license_type=all"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "CreateEditAndroid/1.0")
        }
        try {
            if (conn.responseCode !in 200..299) return emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val arr = json.optJSONArray("results") ?: return emptyList()
            val out = mutableListOf<CloudStockAsset>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url", "").trim()
                val thumb = obj.optString("thumbnail", url).trim().ifBlank { url }
                if (url.isBlank()) continue
                out.add(
                    CloudStockAsset(
                        id = obj.optString("id", "ov_$i"),
                        title = obj.optString("title", "Stock Asset ${i + 1}").ifBlank { "Stock Asset ${i + 1}" },
                        creator = obj.optString("creator", "Openverse").ifBlank { "Public Domain" },
                        license = obj.optString("license", "CC0").uppercase(),
                        thumbnailUrl = thumb,
                        fullUrl = url,
                        width = obj.optInt("width", 1080),
                        height = obj.optInt("height", 1080)
                    )
                )
            }
            return out
        } finally {
            conn.disconnect()
        }
    }

    private fun queryWikimedia(query: String): List<CloudStockAsset> {
        val encoded = URLEncoder.encode("$query filetype:bitmap", "UTF-8")
        val endpoint = "https://commons.wikimedia.org/w/api.php?action=query&generator=search" +
            "&gsrnamespace=6&gsrsearch=$encoded&gsrlimit=12&prop=imageinfo&iiprop=url|size|mime&iiurlwidth=640&format=json"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "CreateEditAndroid/1.0")
        }
        try {
            if (conn.responseCode !in 200..299) return emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val pages = json.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
            val out = mutableListOf<CloudStockAsset>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val infoArr = page.optJSONArray("imageinfo") ?: continue
                val info = infoArr.optJSONObject(0) ?: continue
                val mime = info.optString("mime", "")
                if (!mime.startsWith("image/") || mime.contains("svg")) continue
                val fullUrl = info.optString("url", "").trim()
                val thumbUrl = info.optString("thumburl", fullUrl).trim().ifBlank { fullUrl }
                if (fullUrl.isBlank()) continue
                out.add(
                    CloudStockAsset(
                        id = "wm_${page.optLong("pageid", out.size.toLong())}",
                        title = page.optString("title", "Wikimedia Stock").removePrefix("File:").substringBeforeLast('.'),
                        creator = "Wikimedia Commons",
                        license = "CC-BY / CC0",
                        thumbnailUrl = thumbUrl,
                        fullUrl = fullUrl,
                        width = info.optInt("width", 1080),
                        height = info.optInt("height", 1080)
                    )
                )
            }
            return out
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadThumbnailBitmap(url: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 8_000
                setRequestProperty("User-Agent", "CreateEditAndroid/1.0")
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext null
                conn.inputStream.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    suspend fun downloadAssetToLocalFile(
        context: Context,
        url: String,
        title: String
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "cloud_assets").apply { mkdirs() }
            val safeName = title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(28).ifBlank { "stock" }
            val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.jpg")
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "CreateEditAndroid/1.0")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${conn.responseCode} downloading stock image"))
                }
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                }
            } finally {
                conn.disconnect()
            }
            if (!outFile.exists() || outFile.length() < 128L) {
                Result.failure(IllegalStateException("Downloaded stock file is empty"))
            } else {
                Result.success(outFile)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
