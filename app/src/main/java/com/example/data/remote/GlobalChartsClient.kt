package com.example.data.remote

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class LiveChartEntry(
    val rank: Int,
    val title: String,
    val artistName: String,
    val artworkUrl: String?,
    val releaseDate: String?,
)

/**
 * Fetches live, daily-updated top music charts from Apple's official public RSS v2 feed
 * across countries worldwide (no API key required). Because this feed updates continuously,
 * newly released songs from any country automatically surface without app updates.
 */
class GlobalChartsClient(
    private val okHttpClient: OkHttpClient,
) {
    fun fetchTopSongs(countryCode: String, limit: Int = 20): List<LiveChartEntry> {
        val code = countryCode.lowercase().trim()
        val url = "https://rss.marketingtools.apple.com/api/v2/$code/music/most-played/$limit/songs.json"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "PulseWave-Android/2.0")
            .build()

        return okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Chart feed HTTP ${response.code}")
            }
            val raw = response.body?.string().orEmpty()
            if (raw.isBlank()) return emptyList()

            val root = JSONObject(raw)
            val feed = root.optJSONObject("feed") ?: return emptyList()
            val results = feed.optJSONArray("results") ?: return emptyList()

            buildList {
                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val title = item.optString("name").trim()
                    val artist = item.optString("artistName").trim()
                    if (title.isBlank() || artist.isBlank()) continue
                    val art = item.optString("artworkUrl100")
                        .takeIf { it.startsWith("http") }
                        ?.replace("100x100bb", "500x500bb")
                    val releaseDate = item.optString("releaseDate").takeIf { it.isNotBlank() }
                    add(
                        LiveChartEntry(
                            rank = i + 1,
                            title = title,
                            artistName = artist,
                            artworkUrl = art,
                            releaseDate = releaseDate,
                        )
                    )
                }
            }
        }
    }
}
