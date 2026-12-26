package com.kalm.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class YouTubeChannelSearchResult(
    val channelId: String,
    val title: String,
    val handle: String,
    val subscriberCountText: String,
    val thumbnailUrl: String,
)

class YouTubeChannelSearchRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun searchChannels(
        query: String,
        apiKey: String = "",
    ): Result<List<YouTubeChannelSearchResult>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext Result.success(emptyList())

        runCatching {
            if (apiKey.isNotBlank()) {
                searchViaDataApi(trimmed, apiKey.trim())
            } else {
                searchViaPublicWeb(trimmed)
            }
        }
    }

    private fun searchViaDataApi(query: String, apiKey: String): List<YouTubeChannelSearchResult> {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val url = "https://www.googleapis.com/youtube/v3/search" +
            "?part=snippet&type=channel&maxResults=8&q=$encodedQuery&key=$apiKey"
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("YouTube API error (${response.code})")
            }
            val body = response.body?.string().orEmpty()
            val root = JSONObject(body)
            val items = root.optJSONArray("items") ?: return emptyList()
            val results = mutableListOf<YouTubeChannelSearchResult>()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val snippet = item.optJSONObject("snippet") ?: continue
                val channelId = snippet.optString("channelId")
                    .ifBlank { item.optJSONObject("id")?.optString("channelId").orEmpty() }
                val title = snippet.optString("title")
                val thumbs = snippet.optJSONObject("thumbnails")
                val thumbUrl = thumbs?.optJSONObject("medium")?.optString("url")
                    ?: thumbs?.optJSONObject("default")?.optString("url")
                    ?: ""
                if (title.isNotBlank()) {
                    results.add(
                        YouTubeChannelSearchResult(
                            channelId = channelId,
                            title = title,
                            handle = "",
                            subscriberCountText = "YouTube Channel",
                            thumbnailUrl = thumbUrl,
                        ),
                    )
                }
            }
            return results.take(8)
        }
    }

    private fun searchViaPublicWeb(query: String): List<YouTubeChannelSearchResult> {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val url = "https://www.youtube.com/results?search_query=$encodedQuery&sp=EgIQAg%253D%253D"
        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
            )
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Search failed (${response.code})")
            }
            val html = response.body?.string().orEmpty()
            val jsonStr = extractYtInitialDataJson(html)
                ?: throw IllegalStateException("Could not parse YouTube search results")
            val root = JSONObject(jsonStr)
            val collected = LinkedHashMap<String, YouTubeChannelSearchResult>()
            collectChannelRenderers(root, collected)
            return collected.values.take(8)
        }
    }

    private fun extractYtInitialDataJson(html: String): String? {
        val markers = listOf("var ytInitialData = ", "window[\"ytInitialData\"] = ")
        for (marker in markers) {
            val startIdx = html.indexOf(marker)
            if (startIdx == -1) continue
            val jsonStart = html.indexOf('{', startIdx + marker.length)
            if (jsonStart == -1) continue
            var depth = 0
            var inString = false
            var escaped = false
            for (i in jsonStart until html.length) {
                val c = html[i]
                if (escaped) {
                    escaped = false
                    continue
                }
                if (c == '\\' && inString) {
                    escaped = true
                    continue
                }
                if (c == '"') {
                    inString = !inString
                    continue
                }
                if (!inString) {
                    if (c == '{') depth++
                    else if (c == '}') {
                        depth--
                        if (depth == 0) {
                            return html.substring(jsonStart, i + 1)
                        }
                    }
                }
            }
        }
        return null
    }

    private fun collectChannelRenderers(
        node: Any?,
        out: MutableMap<String, YouTubeChannelSearchResult>,
    ) {
        if (out.size >= 8 || node == null) return
        when (node) {
            is JSONObject -> {
                if (node.has("channelRenderer")) {
                    parseChannelRenderer(node.optJSONObject("channelRenderer"))?.let { result ->
                        val key = result.channelId.ifBlank { result.title }
                        out.putIfAbsent(key, result)
                    }
                }
                val keys = node.keys()
                while (keys.hasNext() && out.size < 8) {
                    val key = keys.next()
                    collectChannelRenderers(node.opt(key), out)
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    if (out.size >= 8) break
                    collectChannelRenderers(node.opt(i), out)
                }
            }
        }
    }

    private fun parseChannelRenderer(renderer: JSONObject?): YouTubeChannelSearchResult? {
        if (renderer == null) return null
        val channelId = renderer.optString("channelId")
        val title = renderer.optJSONObject("title")?.optString("simpleText").orEmpty()
        if (title.isBlank()) return null

        val canonicalUrl = renderer.optJSONObject("navigationEndpoint")
            ?.optJSONObject("browseEndpoint")
            ?.optString("canonicalBaseUrl")
            .orEmpty()
        val webUrl = renderer.optJSONObject("navigationEndpoint")
            ?.optJSONObject("commandMetadata")
            ?.optJSONObject("webCommandMetadata")
            ?.optString("url")
            .orEmpty()

        val rawSubText = renderer.optJSONObject("subscriberCountText")?.optString("simpleText").orEmpty()
        val rawVideoCountText = renderer.optJSONObject("videoCountText")?.optString("simpleText").orEmpty()

        val handleFromUrl = listOf(canonicalUrl, webUrl)
            .firstOrNull { it.startsWith("/@") }
            ?.removePrefix("/")
            .orEmpty()

        val handle = when {
            handleFromUrl.isNotBlank() -> handleFromUrl
            rawSubText.startsWith("@") -> rawSubText
            else -> ""
        }

        val subscriberText = when {
            rawSubText.isNotBlank() && !rawSubText.startsWith("@") -> rawSubText
            rawVideoCountText.isNotBlank() -> rawVideoCountText
            else -> ""
        }

        val thumbs = renderer.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
        var thumbUrl = ""
        if (thumbs != null && thumbs.length() > 0) {
            thumbUrl = thumbs.optJSONObject(thumbs.length() - 1)?.optString("url").orEmpty()
            if (thumbUrl.startsWith("//")) {
                thumbUrl = "https:$thumbUrl"
            }
        }

        return YouTubeChannelSearchResult(
            channelId = channelId,
            title = title,
            handle = handle,
            subscriberCountText = subscriberText,
            thumbnailUrl = thumbUrl,
        )
    }
}
