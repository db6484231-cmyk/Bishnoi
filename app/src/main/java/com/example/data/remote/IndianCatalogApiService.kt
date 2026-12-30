package com.example.data.remote

import com.example.data.model.AlbumDetail
import com.example.data.model.AlbumSummary
import com.example.data.model.ArtistDetail
import com.example.data.model.ArtistSummary
import com.example.data.model.MusicFormatters
import com.example.data.model.Track
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query

interface IndianCatalogApiService {
    @GET("api/search/songs")
    suspend fun searchSongs(
        @Query("query") query: String,
        @Query("page") page: Int = 0,
        @Query("limit") limit: Int = 25,
    ): ResponseBody

    @GET("api/search/albums")
    suspend fun searchAlbums(
        @Query("query") query: String,
        @Query("page") page: Int = 0,
        @Query("limit") limit: Int = 15,
    ): ResponseBody

    @GET("api/search/artists")
    suspend fun searchArtists(
        @Query("query") query: String,
        @Query("page") page: Int = 0,
        @Query("limit") limit: Int = 15,
    ): ResponseBody

    @GET("api/albums")
    suspend fun getAlbumById(
        @Query("id") id: String,
    ): ResponseBody

    @GET("api/artists")
    suspend fun getArtistById(
        @Query("id") id: String,
        @Query("songCount") songCount: Int = 20,
        @Query("albumCount") albumCount: Int = 12,
    ): ResponseBody

    companion object {
        val MIRROR_BASE_URLS = listOf(
            "https://saavn.sumit.co/",
            "https://saavn.dev/",
        )
    }
}

class IndianCatalogClient(
    private val okHttpClient: OkHttpClient,
) {
    private val services: List<IndianCatalogApiService> = IndianCatalogApiService.MIRROR_BASE_URLS.map { baseUrl ->
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .build()
            .create(IndianCatalogApiService::class.java)
    }

    private suspend fun executeRaw(call: suspend (IndianCatalogApiService) -> ResponseBody): String {
        var lastError: Exception? = null
        for (service in services) {
            try {
                val raw = call(service).use { it.string() }
                if (raw.isNotBlank() && raw.trimStart().startsWith("{")) {
                    return raw
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Indian music catalog is temporarily unreachable")
    }

    suspend fun searchSongs(
        query: String,
        limit: Int = 25,
        languageHint: String? = null,
        page: Int = 0,
    ): List<Track> {
        val raw = executeRaw { it.searchSongs(query = query, page = page, limit = limit) }
        val root = JSONObject(raw)
        val dataObj = root.optJSONObject("data") ?: return emptyList()
        val results = dataObj.optJSONArray("results") ?: return emptyList()
        return parseTrackArray(results, languageHint)
    }

    suspend fun searchAlbums(
        query: String,
        limit: Int = 15,
        languageHint: String? = null,
        page: Int = 0,
    ): List<AlbumSummary> {
        val raw = executeRaw { it.searchAlbums(query = query, page = page, limit = limit) }
        val root = JSONObject(raw)
        val dataObj = root.optJSONObject("data") ?: return emptyList()
        val results = dataObj.optJSONArray("results") ?: return emptyList()
        return parseAlbumSummaryArray(results, languageHint)
    }

    suspend fun searchArtists(
        query: String,
        limit: Int = 15,
        page: Int = 0,
    ): List<ArtistSummary> {
        val raw = executeRaw { it.searchArtists(query = query, page = page, limit = limit) }
        val root = JSONObject(raw)
        val dataObj = root.optJSONObject("data") ?: return emptyList()
        val results = dataObj.optJSONArray("results") ?: return emptyList()
        return parseArtistSummaryArray(results)
    }

    suspend fun getAlbumDetail(albumId: String): AlbumDetail? {
        val raw = executeRaw { it.getAlbumById(id = albumId) }
        val root = JSONObject(raw)
        val data = root.optJSONObject("data") ?: return null
        val id = data.optString("id").ifBlank { albumId }
        val name = MusicFormatters.decodeHtmlEntities(data.optString("name").ifBlank { data.optString("title") })
        val language = data.optString("language").replaceFirstChar { it.uppercase() }.ifBlank { "Hindi" }
        val year = data.optString("year").takeIf { it.isNotBlank() && it != "null" }
        val artwork = extractBestImage(data.optJSONArray("image"))
        val primaryArtist = extractPrimaryArtist(data)
        val songs = parseTrackArray(data.optJSONArray("songs"), language)
        val playCount = parseFlexibleLong(data.opt("playCount"))

        return AlbumDetail(
            id = id,
            name = name.ifBlank { "Album" },
            artistName = primaryArtist.first.ifBlank { songs.firstOrNull()?.artistName ?: "Various Artists" },
            artistId = primaryArtist.second ?: songs.firstOrNull()?.artistId,
            year = year,
            language = language,
            artworkUrl = artwork ?: songs.firstOrNull()?.remoteArtworkUrl,
            playCount = playCount,
            songs = songs,
        )
    }

    suspend fun getArtistDetail(artistId: String): ArtistDetail? {
        val raw = executeRaw { it.getArtistById(id = artistId) }
        val root = JSONObject(raw)
        val data = root.optJSONObject("data") ?: return null
        val id = data.optString("id").ifBlank { artistId }
        val name = MusicFormatters.decodeHtmlEntities(data.optString("name").ifBlank { "Artist" })
        val role = data.optString("dominantType").ifBlank { data.optString("role") }
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Artist" }
        val artwork = extractBestImage(data.optJSONArray("image"))
        val followerCount = parseFlexibleLong(data.opt("followerCount"))
        val topSongs = parseTrackArray(data.optJSONArray("topSongs"), null)
        val topAlbums = parseAlbumSummaryArray(data.optJSONArray("topAlbums"), null)

        return ArtistDetail(
            id = id,
            name = name,
            role = role,
            artworkUrl = artwork,
            followerCount = followerCount,
            topSongs = topSongs,
            topAlbums = topAlbums,
        )
    }

    private fun parseTrackArray(array: JSONArray?, languageHint: String?): List<Track> {
        if (array == null) return emptyList()
        val list = mutableListOf<Track>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            parseTrack(obj, languageHint)?.let { list.add(it) }
        }
        return list.distinctBy { it.id }
    }

    private fun parseTrack(obj: JSONObject, languageHint: String?): Track? {
        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return null
        val rawTitle = obj.optString("name").ifBlank { obj.optString("title") }
        val title = MusicFormatters.decodeHtmlEntities(rawTitle)
        if (title.isBlank()) return null

        val streams = extractStreamUrls(obj.optJSONArray("downloadUrl"))
        val bestStream = streams.firstOrNull() ?: return null
        val fallbackStream = streams.getOrNull(1)

        val (artistName, artistId) = extractPrimaryArtist(obj)
        val albumObj = obj.optJSONObject("album")
        val albumId = albumObj?.optString("id")?.takeIf { it.isNotBlank() && it != "null" }
        val albumName = albumObj?.optString("name")
            ?.takeIf { it.isNotBlank() && it != "null" }
            ?.let { MusicFormatters.decodeHtmlEntities(it) }

        val rawLang = obj.optString("language").takeIf { it.isNotBlank() && it != "null" }
        val language = (rawLang ?: languageHint ?: "Hindi").replaceFirstChar { it.uppercase() }
        val year = obj.optString("year").takeIf { it.isNotBlank() && it != "null" }
        val duration = parseFlexibleInt(obj.opt("duration"))
        val playCount = parseFlexibleLong(obj.opt("playCount"))
        val artwork = extractBestImage(obj.optJSONArray("image"))

        return Track(
            id = id,
            title = title,
            artistName = artistName.ifBlank { "Indian Artist" },
            artistHandle = albumName ?: language,
            artistId = artistId,
            albumId = albumId,
            albumName = albumName,
            language = language,
            year = year,
            genre = language,
            durationSeconds = duration,
            playCount = playCount,
            remoteArtworkUrl = artwork,
            streamUrl = bestStream,
            fallbackStreamUrl = fallbackStream,
        )
    }

    private fun parseAlbumSummaryArray(array: JSONArray?, languageHint: String?): List<AlbumSummary> {
        if (array == null) return emptyList()
        val list = mutableListOf<AlbumSummary>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
            val name = MusicFormatters.decodeHtmlEntities(obj.optString("name").ifBlank { obj.optString("title") })
            if (name.isBlank()) continue
            val (artistName, _) = extractPrimaryArtist(obj)
            val year = obj.optString("year").takeIf { it.isNotBlank() && it != "null" }
            val language = obj.optString("language")
                .takeIf { it.isNotBlank() && it != "null" }
                ?.replaceFirstChar { it.uppercase() }
                ?: languageHint
                ?: "Hindi"
            val artwork = extractBestImage(obj.optJSONArray("image"))
            val songCount = parseFlexibleInt(obj.opt("songCount"))
            list.add(
                AlbumSummary(
                    id = id,
                    name = name,
                    artistName = artistName.ifBlank { "Various Artists" },
                    year = year,
                    language = language,
                    artworkUrl = artwork,
                    songCount = songCount,
                )
            )
        }
        return list.distinctBy { it.id }
    }

    private fun parseArtistSummaryArray(array: JSONArray?): List<ArtistSummary> {
        if (array == null) return emptyList()
        val list = mutableListOf<ArtistSummary>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
            val name = MusicFormatters.decodeHtmlEntities(obj.optString("name").ifBlank { obj.optString("title") })
            if (name.isBlank()) continue
            val role = obj.optString("role").ifBlank { "Artist" }.replaceFirstChar { it.uppercase() }
            val artwork = extractBestImage(obj.optJSONArray("image"))
            list.add(
                ArtistSummary(
                    id = id,
                    name = name,
                    role = role,
                    artworkUrl = artwork,
                )
            )
        }
        return list.distinctBy { it.id }
    }

    private fun extractPrimaryArtist(obj: JSONObject): Pair<String, String?> {
        val artistsObj = obj.optJSONObject("artists")
        if (artistsObj != null) {
            val primary = artistsObj.optJSONArray("primary") ?: artistsObj.optJSONArray("all")
            if (primary != null && primary.length() > 0) {
                val names = mutableListOf<String>()
                var firstId: String? = null
                for (i in 0 until primary.length().coerceAtMost(3)) {
                    val a = primary.optJSONObject(i) ?: continue
                    val n = MusicFormatters.decodeHtmlEntities(a.optString("name"))
                    if (n.isNotBlank()) names.add(n)
                    if (firstId == null) {
                        firstId = a.optString("id").takeIf { it.isNotBlank() && it != "null" }
                    }
                }
                if (names.isNotEmpty()) {
                    return names.joinToString(", ") to firstId
                }
            }
        }
        val legacyPrimary = obj.optString("primaryArtists").takeIf { it.isNotBlank() && it != "null" }
        val legacyId = obj.optString("primaryArtistsId")
            .split(",")
            .firstOrNull()
            ?.trim()
            ?.takeIf { it.isNotBlank() && it != "null" }
        return MusicFormatters.decodeHtmlEntities(legacyPrimary ?: "") to legacyId
    }

    private fun extractBestImage(images: JSONArray?): String? {
        if (images == null || images.length() == 0) return null
        val urls = mutableListOf<Pair<String, String>>()
        for (i in 0 until images.length()) {
            val item = images.optJSONObject(i) ?: continue
            val quality = item.optString("quality")
            val url = item.optString("url").ifBlank { item.optString("link") }
            if (url.startsWith("http")) {
                urls.add(quality to url)
            }
        }
        return urls.firstOrNull { it.first.contains("500") }?.second
            ?: urls.lastOrNull()?.second
    }

    private fun extractStreamUrls(downloads: JSONArray?): List<String> {
        if (downloads == null || downloads.length() == 0) return emptyList()
        val parsed = mutableListOf<Pair<Int, String>>()
        for (i in 0 until downloads.length()) {
            val item = downloads.optJSONObject(i) ?: continue
            val quality = item.optString("quality")
            val url = item.optString("url").ifBlank { item.optString("link") }
            if (url.startsWith("http")) {
                val bitrate = quality.filter { it.isDigit() }.toIntOrNull() ?: 0
                parsed.add(bitrate to url)
            }
        }
        return parsed.sortedByDescending { it.first }.map { it.second }.distinct()
    }

    private fun parseFlexibleInt(raw: Any?): Int {
        return when (raw) {
            is Number -> raw.toInt().coerceAtLeast(0)
            is String -> raw.toDoubleOrNull()?.toInt()?.coerceAtLeast(0) ?: 0
            else -> 0
        }
    }

    private fun parseFlexibleLong(raw: Any?): Long {
        return when (raw) {
            is Number -> raw.toLong().coerceAtLeast(0L)
            is String -> raw.replace(",", "").toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            else -> 0L
        }
    }
}
