package com.example.data.repository

import android.content.Context
import com.example.data.local.MusicDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.model.PresetPlaylistSpec
import com.example.data.model.PresetPlaylistsCatalog
import com.example.data.model.PresetSongSpec
import com.example.data.model.Track
import com.example.data.remote.AudiusNetworkClient
import com.example.data.remote.IndianCatalogClient
import com.example.data.remote.toDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class PresetSyncProgress(
    val syncedCount: Int,
    val totalCount: Int,
    val isSyncing: Boolean,
)

/**
 * Automatically creates and populates the user's pre-configured playlists (Playlist 1, Playlist 2,
 * Playlist 3) inside the local Room database, supports live over-the-air JSON playlist feed sync
 * from GitHub without reinstalling the APK, and supports instant in-app bulk paste-to-playlist import.
 */
class PresetPlaylistSyncer(
    context: Context,
    private val okHttpClient: OkHttpClient,
    private val indianCatalogClient: IndianCatalogClient,
    private val audiusFallbackClient: AudiusNetworkClient,
    private val musicDao: MusicDao,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val syncMutex = Mutex()

    private val _syncProgress = MutableStateFlow<Map<String, PresetSyncProgress>>(emptyMap())
    val syncProgress: StateFlow<Map<String, PresetSyncProgress>> = _syncProgress.asStateFlow()

    private val _remoteFeedSource = MutableStateFlow(prefs.getString(KEY_REMOTE_FEED, "").orEmpty())
    val remoteFeedSource: StateFlow<String> = _remoteFeedSource.asStateFlow()

    fun setRemoteFeedSource(source: String) {
        val cleaned = source.trim()
        prefs.edit().putString(KEY_REMOTE_FEED, cleaned).apply()
        _remoteFeedSource.value = cleaned
    }

    suspend fun ensureAndSyncAll(forcePlaylistName: String? = null): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            syncMutex.withLock {
                val remoteSpecs = fetchRemotePlaylistsIfConfigured()
                val mergedCatalog = mergeSpecs(PresetPlaylistsCatalog.all, remoteSpecs)

                val targets = if (forcePlaylistName != null) {
                    mergedCatalog.filter { it.name.equals(forcePlaylistName, ignoreCase = true) }
                } else {
                    mergedCatalog
                }
                if (targets.isEmpty()) return@withLock 0

                val playlistPairs = targets.mapIndexed { idx, spec ->
                    val existing = musicDao.getPlaylistByName(spec.name)
                    val playlistId = existing?.id ?: musicDao.insertPlaylist(
                        PlaylistEntity(
                            name = spec.name,
                            description = spec.description,
                            createdAt = (mergedCatalog.indexOf(spec).coerceAtLeast(idx) + 1) * 1_000L,
                        )
                    )
                    playlistId to spec
                }

                var totalAdded = 0
                for ((playlistId, spec) in playlistPairs) {
                    totalAdded += syncSinglePlaylist(playlistId, spec, forceResync = forcePlaylistName != null || remoteSpecs.isNotEmpty())
                }
                totalAdded
            }
        }
    }

    /**
     * Parses a user-pasted text list of songs (e.g. "Russian Bandana – Dhanda Nyoliwala")
     * right inside the app, creates or appends to the named playlist, and resolves every track live.
     */
    suspend fun importFromPastedText(
        playlistName: String,
        rawText: String,
    ): Result<Pair<Long, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = playlistName.trim().ifBlank { "My Imported Playlist" }
            val songSpecs = parsePastedLines(rawText)
            if (songSpecs.isEmpty()) {
                throw IllegalArgumentException("Paste at least one song line (for example: Wavy - Karan Aujla).")
            }
            syncMutex.withLock {
                val existing = musicDao.getPlaylistByName(cleanName)
                val playlistId = existing?.id ?: musicDao.insertPlaylist(
                    PlaylistEntity(
                        name = cleanName,
                        description = "Imported in-app • ${songSpecs.size} tracks",
                        createdAt = System.currentTimeMillis(),
                    )
                )
                val spec = PresetPlaylistSpec(
                    name = cleanName,
                    description = "Imported in-app",
                    songs = songSpecs,
                )
                val added = syncSinglePlaylist(playlistId, spec, forceResync = true)
                playlistId to added
            }
        }
    }

    private fun parsePastedLines(rawText: String): List<PresetSongSpec> {
        return rawText.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                // Strip leading numbering like "1. " or "01) "
                val stripped = line.replace(Regex("^\\d+[.)\\s-]+"), "").trim()
                if (stripped.isBlank()) return@mapNotNull null

                val separators = listOf(" – ", " — ", " - ", "–", "—")
                var title = stripped
                var artist = ""
                for (sep in separators) {
                    val idx = stripped.indexOf(sep)
                    if (idx > 0) {
                        title = stripped.substring(0, idx).trim()
                        artist = stripped.substring(idx + sep.length).trim()
                        break
                    }
                }
                if (title.isBlank()) return@mapNotNull null
                val primaryArtist = artist.split(",").firstOrNull()?.trim().orEmpty()
                val primaryQuery = if (primaryArtist.isNotBlank()) "$title $primaryArtist" else title
                val fallbackQuery = if (artist.isNotBlank()) "$title $artist" else title
                PresetSongSpec(
                    title = title,
                    artistDisplay = artist,
                    primaryQuery = primaryQuery,
                    fallbackQuery = fallbackQuery,
                    languageHint = "Indian",
                )
            }
    }

    private fun fetchRemotePlaylistsIfConfigured(): List<PresetPlaylistSpec> {
        val rawSource = _remoteFeedSource.value.trim()
        if (rawSource.isBlank()) return emptyList()

        val candidateUrls = buildCandidateFeedUrls(rawSource)
        for (url in candidateUrls) {
            val parsed = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "PulseWave-Android/2.0")
                    .build()
                okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val body = resp.body?.string().orEmpty()
                    parseRemotePlaylistsJson(body)
                }
            }.getOrElse { emptyList() }
            if (parsed.isNotEmpty()) return parsed
        }
        return emptyList()
    }

    private fun buildCandidateFeedUrls(source: String): List<String> {
        val trimmed = source.trim().removeSuffix("/")
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            // Convert standard github.com/owner/repo URL to raw content URL if needed
            val ghMatch = Regex("^https?://github\\.com/([^/]+)/([^/]+).*$").find(trimmed)
            if (ghMatch != null && !trimmed.endsWith(".json")) {
                val owner = ghMatch.groupValues[1]
                val repo = ghMatch.groupValues[2].removeSuffix(".git")
                return listOf(
                    "https://raw.githubusercontent.com/$owner/$repo/main/playlists/custom_playlists.json",
                    "https://raw.githubusercontent.com/$owner/$repo/master/playlists/custom_playlists.json",
                )
            }
            return listOf(trimmed)
        }
        // Short "owner/repo" syntax
        val parts = trimmed.split("/").filter { it.isNotBlank() }
        if (parts.size >= 2) {
            val owner = parts[0]
            val repo = parts[1].removeSuffix(".git")
            return listOf(
                "https://raw.githubusercontent.com/$owner/$repo/main/playlists/custom_playlists.json",
                "https://raw.githubusercontent.com/$owner/$repo/master/playlists/custom_playlists.json",
            )
        }
        return emptyList()
    }

    private fun parseRemotePlaylistsJson(raw: String): List<PresetPlaylistSpec> {
        if (raw.isBlank()) return emptyList()
        val root = JSONObject(raw)
        val arr = root.optJSONArray("playlists") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isBlank()) continue
                val desc = obj.optString("description").trim()
                val songsArr = obj.optJSONArray("songs") ?: continue
                val songs = buildList {
                    for (j in 0 until songsArr.length()) {
                        val s = songsArr.optJSONObject(j) ?: continue
                        val title = s.optString("title").trim()
                        if (title.isBlank()) continue
                        val artist = s.optString("artist").trim()
                        val lang = s.optString("language").trim().ifBlank { "Indian" }
                        val firstArtist = artist.split(",").firstOrNull()?.trim().orEmpty()
                        val primaryQ = s.optString("query").trim()
                            .ifBlank { if (firstArtist.isNotBlank()) "$title $firstArtist" else title }
                        val fallbackQ = if (artist.isNotBlank()) "$title $artist" else title
                        add(PresetSongSpec(title, artist, primaryQ, fallbackQ, lang))
                    }
                }
                if (songs.isNotEmpty()) {
                    add(
                        PresetPlaylistSpec(
                            name = name,
                            description = desc.ifBlank { "${songs.size} tracks • Synced live" },
                            songs = songs,
                        )
                    )
                }
            }
        }
    }

    private fun mergeSpecs(
        bundled: List<PresetPlaylistSpec>,
        remote: List<PresetPlaylistSpec>,
    ): List<PresetPlaylistSpec> {
        if (remote.isEmpty()) return bundled
        val byName = LinkedHashMap<String, PresetPlaylistSpec>()
        bundled.forEach { byName[it.name.lowercase()] = it }
        remote.forEach { remoteSpec ->
            val key = remoteSpec.name.lowercase()
            val existing = byName[key]
            if (existing == null) {
                byName[key] = remoteSpec
            } else {
                val combinedSongs = (existing.songs + remoteSpec.songs)
                    .distinctBy { "${normalizeText(it.title)}|${normalizeText(it.artistDisplay)}" }
                byName[key] = remoteSpec.copy(songs = combinedSongs)
            }
        }
        return byName.values.toList()
    }

    private suspend fun syncSinglePlaylist(
        playlistId: Long,
        spec: PresetPlaylistSpec,
        forceResync: Boolean,
    ): Int {
        val existingTracks = musicDao.getTracksForPlaylistOnce(playlistId)
        val existingNormalizedTitles = existingTracks.map { normalizeText(it.title) }.toSet()

        if (!forceResync && existingTracks.size >= spec.songs.size) {
            return 0
        }

        val missingIndexed = spec.songs.mapIndexedNotNull { index, songSpec ->
            val normTarget = normalizeText(songSpec.title)
            val alreadyPresent = existingNormalizedTitles.any { existingTitle ->
                existingTitle == normTarget ||
                    existingTitle.contains(normTarget) ||
                    (normTarget.length >= 4 && normTarget.contains(existingTitle))
            }
            if (alreadyPresent) null else (index to songSpec)
        }

        if (missingIndexed.isEmpty()) return 0

        var syncedSoFar = existingTracks.size
        var addedNow = 0
        val targetTotal = (existingTracks.size + missingIndexed.size).coerceAtLeast(spec.songs.size)
        val baseAddedAt = (existingTracks.maxOfOrNull { it.addedAt } ?: 10_000L) + 1_000L

        updateProgress(spec.name, syncedSoFar, targetTotal, isSyncing = true)

        try {
            for (chunk in missingIndexed.chunked(4)) {
                val resolvedChunk = coroutineScope {
                    chunk.map { (orderIndex, songSpec) ->
                        async {
                            orderIndex to resolveBestMatch(songSpec)
                        }
                    }.awaitAll()
                }

                for ((orderIndex, track) in resolvedChunk) {
                    if (track != null) {
                        musicDao.addTrackToPlaylist(
                            PlaylistTrackEntity(
                                playlistId = playlistId,
                                trackId = track.id,
                                title = track.title,
                                artistName = track.artistName,
                                artistHandle = track.artistHandle,
                                artistId = track.artistId,
                                albumId = track.albumId,
                                albumName = track.albumName,
                                language = track.language,
                                year = track.year,
                                genre = track.genre,
                                durationSeconds = track.durationSeconds,
                                playCount = track.playCount,
                                remoteArtworkUrl = track.remoteArtworkUrl,
                                streamUrl = track.streamUrl,
                                addedAt = if (existingTracks.isEmpty()) {
                                    10_000L + (orderIndex * 1_000L)
                                } else {
                                    baseAddedAt + (orderIndex * 1_000L)
                                },
                            )
                        )
                        syncedSoFar += 1
                        addedNow += 1
                    }
                }
                updateProgress(
                    spec.name,
                    syncedSoFar.coerceAtMost(targetTotal),
                    targetTotal,
                    isSyncing = true,
                )
            }
        } finally {
            updateProgress(
                spec.name,
                syncedSoFar.coerceAtMost(targetTotal),
                targetTotal,
                isSyncing = false,
            )
        }
        return addedNow
    }

    private suspend fun resolveBestMatch(spec: PresetSongSpec): Track? {
        val primaryCandidates = runCatching {
            indianCatalogClient.searchSongs(
                query = spec.primaryQuery,
                limit = 6,
                languageHint = spec.languageHint,
            )
        }.getOrElse { emptyList() }

        val bestPrimary = pickBestCandidate(primaryCandidates, spec)
        if (bestPrimary != null) return bestPrimary

        if (spec.fallbackQuery != spec.primaryQuery) {
            val fallbackCandidates = runCatching {
                indianCatalogClient.searchSongs(
                    query = spec.fallbackQuery,
                    limit = 6,
                    languageHint = spec.languageHint,
                )
            }.getOrElse { emptyList() }

            val bestFallback = pickBestCandidate(fallbackCandidates, spec)
            if (bestFallback != null) return bestFallback
        }

        val titleOnlyCandidates = runCatching {
            indianCatalogClient.searchSongs(
                query = spec.title,
                limit = 6,
                languageHint = spec.languageHint,
            )
        }.getOrElse { emptyList() }

        val bestTitleOnly = pickBestCandidate(titleOnlyCandidates, spec)
        if (bestTitleOnly != null) return bestTitleOnly

        val audiusCandidates = runCatching {
            audiusFallbackClient.fetchWithFallback { service, baseUrl ->
                service.searchTracks(query = spec.primaryQuery, limit = 5)
                    .data
                    .mapNotNull { it.toDomain(baseUrl) }
            }
        }.getOrElse { emptyList() }
        return pickBestCandidate(audiusCandidates, spec)
    }

    private fun pickBestCandidate(candidates: List<Track>, spec: PresetSongSpec): Track? {
        if (candidates.isEmpty()) return null
        val targetTitle = normalizeText(spec.title)
        val titleTokens = targetTitle.split(" ").filter { it.length >= 2 }.toSet()
        val artistTokens = normalizeText(spec.artistDisplay)
            .split(" ")
            .filter { it.length >= 2 }
            .toSet()

        return candidates.maxByOrNull { candidate ->
            var score = 0
            val candTitle = normalizeText(candidate.title)
            val candArtist = normalizeText(candidate.artistName)

            when {
                candTitle == targetTitle -> score += 100
                candTitle.startsWith(targetTitle) -> score += 75
                candTitle.contains(targetTitle) -> score += 55
                titleTokens.isNotEmpty() -> {
                    val matchedTitleWords = titleTokens.count { candTitle.contains(it) }
                    score += (matchedTitleWords * 40) / titleTokens.size
                }
            }

            if (artistTokens.isNotEmpty()) {
                val matchedArtistWords = artistTokens.count { candArtist.contains(it) }
                score += (matchedArtistWords * 60) / artistTokens.size
            }

            if ((candTitle.contains("slowed") || candTitle.contains("reverb") || candTitle.contains("lofi")) &&
                !targetTitle.contains("slowed") && !targetTitle.contains("lofi")
            ) {
                score -= 20
            }

            score += when {
                candidate.playCount >= 1_000_000L -> 12
                candidate.playCount >= 100_000L -> 8
                candidate.playCount >= 10_000L -> 4
                else -> 0
            }
            score
        }
    }

    private fun normalizeText(raw: String): String {
        return raw.lowercase()
            .replace("$", "s")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun updateProgress(name: String, synced: Int, total: Int, isSyncing: Boolean) {
        _syncProgress.update { current ->
            if (!isSyncing) {
                current - name
            } else {
                current + (name to PresetSyncProgress(synced, total, true))
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "pulsewave_playlist_sync"
        private const val KEY_REMOTE_FEED = "remote_feed_source"
    }
}
