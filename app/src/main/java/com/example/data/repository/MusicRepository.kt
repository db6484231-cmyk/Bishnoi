package com.example.data.repository

import android.content.Context
import com.example.data.download.ActiveDownload
import com.example.data.download.TrackDownloadManager
import com.example.data.local.LikedTrackEntity
import com.example.data.local.MusicDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.RecentTrackEntity
import com.example.data.model.AlbumDetail
import com.example.data.model.AlbumSummary
import com.example.data.model.ArtistDetail
import com.example.data.model.ArtistSummary
import com.example.data.model.ChartCountry
import com.example.data.model.HomeShelf
import com.example.data.model.IndianLanguageHub
import com.example.data.model.PlaylistWithTracks
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.data.remote.AudiusNetworkClient
import com.example.data.remote.GlobalChartsClient
import com.example.data.remote.IndianCatalogClient
import com.example.data.remote.toDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File

data class HomeHubBundle(
    val shelves: List<HomeShelf>,
    val featuredArtists: List<ArtistSummary>,
    val featuredAlbums: List<AlbumSummary>,
)

data class SearchBundle(
    val query: String,
    val songs: List<Track>,
    val albums: List<AlbumSummary>,
    val artists: List<ArtistSummary>,
    val page: Int = 0,
    val hasMoreSongs: Boolean = false,
    val hasMoreAlbums: Boolean = false,
    val hasMoreArtists: Boolean = false,
)

class MusicRepository(
    context: Context,
    okHttpClient: OkHttpClient,
    private val indianCatalogClient: IndianCatalogClient,
    private val globalChartsClient: GlobalChartsClient,
    private val audiusFallbackClient: AudiusNetworkClient,
    private val musicDao: MusicDao,
    private val downloadManager: TrackDownloadManager,
) {
    private val presetSyncer = PresetPlaylistSyncer(
        context = context,
        okHttpClient = okHttpClient,
        indianCatalogClient = indianCatalogClient,
        audiusFallbackClient = audiusFallbackClient,
        musicDao = musicDao,
    )

    val activeDownloads: StateFlow<Map<String, ActiveDownload>> = downloadManager.activeDownloads
    val downloadErrors: StateFlow<Map<String, String>> = downloadManager.downloadErrors
    val presetSyncProgress: StateFlow<Map<String, PresetSyncProgress>> = presetSyncer.syncProgress
    val remoteFeedSource: StateFlow<String> = presetSyncer.remoteFeedSource

    suspend fun syncPresetPlaylists(forcePlaylistName: String? = null): Result<Int> {
        return presetSyncer.ensureAndSyncAll(forcePlaylistName)
    }

    fun setRemoteFeedSource(source: String) {
        presetSyncer.setRemoteFeedSource(source)
    }

    suspend fun importPlaylistFromText(playlistName: String, rawText: String): Result<Pair<Long, Int>> {
        return presetSyncer.importFromPastedText(playlistName, rawText)
    }

    val offlineTracks: Flow<List<Track>> = combine(
        musicDao.observeOfflineTracks(),
        musicDao.observeLikedTracks(),
    ) { offlineList, likedList ->
        val likedIds = likedList.map { it.id }.toSet()
        offlineList
            .filter { File(it.localAudioPath).exists() }
            .map { entity -> entity.toDomain(isFavorite = entity.id in likedIds) }
    }

    val likedTracks: Flow<List<Track>> = combine(
        musicDao.observeLikedTracks(),
        musicDao.observeOfflineTracks(),
    ) { likedList, offlineList ->
        val offlineById = offlineList
            .filter { File(it.localAudioPath).exists() }
            .associateBy { it.id }
        likedList.map { it.toDomain(offlineById[it.id]) }
    }

    val recentTracks: Flow<List<Track>> = combine(
        musicDao.observeRecentTracks(),
        musicDao.observeOfflineTracks(),
        musicDao.observeLikedTracks(),
    ) { recentList, offlineList, likedList ->
        val offlineById = offlineList
            .filter { File(it.localAudioPath).exists() }
            .associateBy { it.id }
        val likedIds = likedList.map { it.id }.toSet()
        recentList.map { it.toDomain(offlineById[it.id], isFavorite = it.id in likedIds) }
    }

    val playlists: Flow<List<UserPlaylist>> = combine(
        musicDao.observePlaylists(),
        musicDao.observeAllPlaylistTracks(),
    ) { playlistEntities, allEntries ->
        val byPlaylist = allEntries.groupBy { it.playlistId }
        playlistEntities.map { entity ->
            val items = byPlaylist[entity.id].orEmpty()
            UserPlaylist(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                createdAt = entity.createdAt,
                trackCount = items.size,
                coverArtworkUrl = items.firstOrNull()?.remoteArtworkUrl,
            )
        }
    }

    fun observePlaylistWithTracks(playlistId: Long): Flow<PlaylistWithTracks?> = combine(
        musicDao.observePlaylistById(playlistId),
        musicDao.observeTracksForPlaylist(playlistId),
        musicDao.observeOfflineTracks(),
        musicDao.observeLikedTracks(),
    ) { playlist, entries, offlineList, likedList ->
        val entity = playlist ?: return@combine null
        val offlineById = offlineList
            .filter { File(it.localAudioPath).exists() }
            .associateBy { it.id }
        val likedIds = likedList.map { it.id }.toSet()
        val tracks = entries.map { it.toDomain(offlineById[it.trackId], isFavorite = it.trackId in likedIds) }
        PlaylistWithTracks(
            playlist = UserPlaylist(
                id = entity.id,
                name = entity.name,
                description = entity.description,
                createdAt = entity.createdAt,
                trackCount = tracks.size,
                coverArtworkUrl = tracks.firstOrNull()?.remoteArtworkUrl,
            ),
            tracks = tracks,
        )
    }

    /**
     * Fetches live, daily-updated top songs for any country worldwide via Apple's public RSS v2 chart
     * and resolves each charting song into a full playable/downloadable track. Because charts refresh
     * continuously every day, future songs released worldwide automatically appear without app updates.
     */
    suspend fun fetchCountryChartTracks(country: ChartCountry): Result<List<Track>> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                val entries = runCatching {
                    globalChartsClient.fetchTopSongs(country.code, limit = 15)
                }.getOrElse { emptyList() }

                val resolved = entries.map { entry ->
                    async {
                        val match = runCatching {
                            indianCatalogClient.searchSongs(
                                query = "${entry.title} ${entry.artistName}",
                                limit = 1,
                                languageHint = country.displayName,
                            ).firstOrNull()
                        }.getOrNull()
                        match?.let { track ->
                            if (track.remoteArtworkUrl.isNullOrBlank() && !entry.artworkUrl.isNullOrBlank()) {
                                track.copy(remoteArtworkUrl = entry.artworkUrl)
                            } else {
                                track
                            }
                        }
                    }
                }.awaitAll().filterNotNull().distinctBy { it.id }

                val finalTracks = if (resolved.size >= 6) {
                    resolved
                } else {
                    val supplement = runCatching {
                        indianCatalogClient.searchSongs(
                            query = country.fallbackQuery,
                            limit = 20,
                            languageHint = country.displayName,
                        )
                    }.getOrElse { emptyList() }
                    (resolved + supplement).distinctBy { it.id }
                }

                if (finalTracks.isNotEmpty()) {
                    finalTracks
                } else {
                    val fallback = fetchAudiusFallback(country.fallbackQuery)
                    if (fallback.isEmpty()) {
                        throw IllegalStateException("Unable to load ${country.displayName} chart right now.")
                    }
                    fallback
                }
            }
        }
    }

    private suspend fun fetchSpotlightArtists(names: List<String>): List<ArtistSummary> = coroutineScope {
        names.map { name ->
            async {
                runCatching {
                    indianCatalogClient.searchArtists(name, limit = 1).firstOrNull()
                }.getOrNull()
            }
        }.awaitAll().filterNotNull().distinctBy { it.id }
    }

    private suspend fun fetchInterleavedArtistTracks(
        artistQueries: List<String>,
        perArtistLimit: Int,
        languageHint: String,
    ): List<Track> = coroutineScope {
        val groups = artistQueries.map { query ->
            async {
                runCatching {
                    indianCatalogClient.searchSongs(query, limit = perArtistLimit, languageHint = languageHint)
                }.getOrElse { emptyList() }
            }
        }.awaitAll()

        val maxLen = groups.maxOfOrNull { it.size } ?: 0
        val interleaved = buildList {
            for (i in 0 until maxLen) {
                for (group in groups) {
                    if (i < group.size) add(group[i])
                }
            }
        }
        interleaved.distinctBy { it.id }
    }

    suspend fun fetchHomeHub(hub: IndianLanguageHub): Result<HomeHubBundle> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
                when (hub) {
                    IndianLanguageHub.ALL -> {
                        val legendsDeferred = async {
                            val tracks = fetchInterleavedArtistTracks(
                                artistQueries = listOf(
                                    "Karan Aujla",
                                    "Sidhu Moose Wala",
                                    "Dhanda Nyoliwala",
                                    "Masoom Sharma",
                                ),
                                perArtistLimit = 5,
                                languageHint = "Punjabi & Haryanvi",
                            )
                            HomeShelf(
                                id = "punjabi_haryanvi_legends",
                                title = "Punjabi & Haryanvi Icons",
                                subtitle = "Karan Aujla, Sidhu Moose Wala, Dhanda Nyoliwala & Masoom Sharma",
                                hub = IndianLanguageHub.PUNJABI,
                                tracks = tracks,
                            )
                        }
                        val shelfSpecs = listOf(
                            Triple("new_drops", "Latest Releases & New Drops", IndianLanguageHub.NEW_RELEASES),
                            Triple("global_hits", "Worldwide Global Hits", IndianLanguageHub.GLOBAL),
                            Triple("old_gold", "Evergreen Old & Retro Gold", IndianLanguageHub.OLD_CLASSICS),
                            Triple("hindi_hits", "Latest Bollywood & Hindi", IndianLanguageHub.HINDI),
                            Triple("punjabi_hits", "Punjabi Bangers", IndianLanguageHub.PUNJABI),
                            Triple("haryanvi_hits", "Haryanvi Bass & Hits", IndianLanguageHub.HARYANVI),
                            Triple("desi_hiphop", "Desi Hip-Hop & Indie", IndianLanguageHub.DESI_HIPHOP),
                            Triple("tamil_telugu", "Tamil & Telugu Charts", IndianLanguageHub.TAMIL_TELUGU),
                            Triple("devotional_sufi", "Devotional & Sufi", IndianLanguageHub.DEVOTIONAL_SUFI),
                        )
                        val shelvesDeferred = shelfSpecs.map { (id, title, langHub) ->
                            async {
                                val query = when (langHub) {
                                    IndianLanguageHub.NEW_RELEASES,
                                    IndianLanguageHub.HINDI,
                                    IndianLanguageHub.GLOBAL -> langHub.dynamicYearQuery(langHub.primaryQuery)
                                    else -> langHub.primaryQuery
                                }
                                val tracks = runCatching {
                                    indianCatalogClient.searchSongs(
                                        query = query,
                                        limit = 16,
                                        languageHint = langHub.shortLabel,
                                    )
                                }.getOrElse { emptyList() }
                                HomeShelf(
                                    id = id,
                                    title = title,
                                    subtitle = langHub.label,
                                    hub = langHub,
                                    tracks = tracks,
                                )
                            }
                        }
                        val artistsDeferred = async {
                            fetchSpotlightArtists(
                                listOf(
                                    "Karan Aujla",
                                    "Sidhu Moose Wala",
                                    "Dhanda Nyoliwala",
                                    "Masoom Sharma",
                                    "Diljit Dosanjh",
                                    "Shubh",
                                    "Arijit Singh",
                                    "AP Dhillon",
                                    "Khasa Aala Chahar",
                                    "Anirudh Ravichander",
                                    "The Weeknd",
                                    "Bad Bunny",
                                )
                            )
                        }
                        val albumsDeferred = async {
                            runCatching {
                                indianCatalogClient.searchAlbums(
                                    hub.dynamicYearQuery("Latest Bollywood Punjabi Haryanvi"),
                                    limit = 12,
                                    languageHint = "Indian",
                                )
                            }.getOrElse { emptyList() }
                        }

                        val allShelves = (listOf(legendsDeferred.await()) + shelvesDeferred.awaitAll())
                            .filter { it.tracks.isNotEmpty() }

                        if (allShelves.isEmpty()) {
                            val fallbackTracks = fetchAudiusFallback("Indian Hindi Punjabi Global")
                            if (fallbackTracks.isEmpty()) {
                                throw IllegalStateException("Unable to load music catalog. Check your connection.")
                            }
                            return@coroutineScope HomeHubBundle(
                                shelves = listOf(
                                    HomeShelf(
                                        id = "open_catalog",
                                        title = "Trending Open Catalog",
                                        subtitle = "Ad-Free Releases",
                                        hub = IndianLanguageHub.ALL,
                                        tracks = fallbackTracks,
                                    )
                                ),
                                featuredArtists = emptyList(),
                                featuredAlbums = emptyList(),
                            )
                        }
                        HomeHubBundle(
                            shelves = allShelves,
                            featuredArtists = artistsDeferred.await(),
                            featuredAlbums = albumsDeferred.await(),
                        )
                    }

                    IndianLanguageHub.NEW_RELEASES -> {
                        val indiaLiveDeferred = async {
                            fetchCountryChartTracks(ChartCountry.INDIA).getOrElse { emptyList() }
                        }
                        val globalLiveDeferred = async {
                            fetchCountryChartTracks(ChartCountry.USA).getOrElse { emptyList() }
                        }
                        val punjabiHaryanviNewDeferred = async {
                            runCatching {
                                indianCatalogClient.searchSongs(
                                    hub.dynamicYearQuery("Latest New Punjabi Haryanvi Songs"),
                                    limit = 20,
                                    languageHint = "Punjabi & Haryanvi",
                                )
                            }.getOrElse { emptyList() }
                        }
                        val bollywoodNewDeferred = async {
                            runCatching {
                                indianCatalogClient.searchSongs(
                                    hub.dynamicYearQuery("Latest New Bollywood Hindi Songs"),
                                    limit = 20,
                                    languageHint = "Hindi",
                                )
                            }.getOrElse { emptyList() }
                        }
                        val artistsDeferred = async {
                            fetchSpotlightArtists(
                                listOf(
                                    "Karan Aujla",
                                    "Dhanda Nyoliwala",
                                    "Masoom Sharma",
                                    "Sidhu Moose Wala",
                                    "Diljit Dosanjh",
                                    "Shubh",
                                    "Arijit Singh",
                                    "The Weeknd",
                                )
                            )
                        }
                        val albumsDeferred = async {
                            runCatching {
                                indianCatalogClient.searchAlbums(
                                    hub.dynamicYearQuery("New Releases Hindi Punjabi"),
                                    limit = 12,
                                    languageHint = "New Releases",
                                )
                            }.getOrElse { emptyList() }
                        }

                        val shelves = buildList {
                            val indiaLive = indiaLiveDeferred.await()
                            if (indiaLive.isNotEmpty()) {
                                add(
                                    HomeShelf(
                                        id = "new_india_live",
                                        title = "Live India Top Releases",
                                        subtitle = "Auto-updated daily",
                                        hub = hub,
                                        tracks = indiaLive,
                                    )
                                )
                            }
                            val phNew = punjabiHaryanviNewDeferred.await()
                            if (phNew.isNotEmpty()) {
                                add(
                                    HomeShelf(
                                        id = "new_punjabi_haryanvi",
                                        title = "Fresh Punjabi & Haryanvi Drops",
                                        subtitle = "Latest releases",
                                        hub = IndianLanguageHub.PUNJABI,
                                        tracks = phNew,
                                    )
                                )
                            }
                            val bNew = bollywoodNewDeferred.await()
                            if (bNew.isNotEmpty()) {
                                add(
                                    HomeShelf(
                                        id = "new_bollywood",
                                        title = "Fresh Bollywood & Hindi",
                                        subtitle = "Latest drops",
                                        hub = IndianLanguageHub.HINDI,
                                        tracks = bNew,
                                    )
                                )
                            }
                            val globalLive = globalLiveDeferred.await()
                            if (globalLive.isNotEmpty()) {
                                add(
                                    HomeShelf(
                                        id = "new_global_live",
                                        title = "Live Global New Hits",
                                        subtitle = "Auto-updated worldwide",
                                        hub = IndianLanguageHub.GLOBAL,
                                        tracks = globalLive,
                                    )
                                )
                            }
                        }
                        if (shelves.isEmpty()) {
                            throw IllegalStateException("Could not refresh new releases. Please try again.")
                        }
                        HomeHubBundle(
                            shelves = shelves,
                            featuredArtists = artistsDeferred.await(),
                            featuredAlbums = albumsDeferred.await(),
                        )
                    }

                    IndianLanguageHub.GLOBAL -> {
                        val globalSpecs = listOf(
                            Triple("global_pop", "Global English & Pop Hits", hub.dynamicYearQuery("Top English Pop Hits")),
                            Triple("global_hiphop", "Global Hip-Hop & R&B", "The Weeknd Drake Travis Scott Kendrick Lamar"),
                            Triple("global_classics", "Global Classics (60s–2000s)", "Michael Jackson Queen Eminem Linkin Park Akon"),
                            Triple("global_kpop", "K-Pop & J-Pop Charts", "BTS Blackpink Jungkook NewJeans Yoasobi"),
                            Triple("global_latin", "Latin & Reggaeton", "Bad Bunny Feid Karol G Shakira Latin"),
                            Triple("global_afro", "Afrobeats & Amapiano", "Burna Boy Rema Wizkid Tyla Afrobeats"),
                            Triple("global_arabic", "Arabic & Middle East", "Arabic Pop Amr Diab Sherine Nancy Ajram"),
                            Triple("global_euro_edm", "European Pop & EDM", "Avicii Martin Garrix David Guetta Dua Lipa"),
                        )
                        val shelvesDeferred = globalSpecs.map { (id, title, query) ->
                            async {
                                val tracks = runCatching {
                                    indianCatalogClient.searchSongs(query, limit = 16, languageHint = "Global")
                                }.getOrElse { emptyList() }
                                HomeShelf(
                                    id = id,
                                    title = title,
                                    subtitle = "Worldwide Ad-Free",
                                    hub = IndianLanguageHub.GLOBAL,
                                    tracks = tracks,
                                )
                            }
                        }
                        val artistsDeferred = async {
                            fetchSpotlightArtists(
                                listOf(
                                    "The Weeknd",
                                    "Taylor Swift",
                                    "Drake",
                                    "Bad Bunny",
                                    "BTS",
                                    "Billie Eilish",
                                    "Ed Sheeran",
                                    "Burna Boy",
                                    "Justin Bieber",
                                    "Dua Lipa",
                                )
                            )
                        }
                        val albumsDeferred = async {
                            runCatching {
                                indianCatalogClient.searchAlbums(
                                    hub.dynamicYearQuery("Global English Pop Albums"),
                                    limit = 12,
                                    languageHint = "English",
                                )
                            }.getOrElse { emptyList() }
                        }
                        val shelves = shelvesDeferred.awaitAll().filter { it.tracks.isNotEmpty() }
                        if (shelves.isEmpty()) {
                            val fallback = fetchAudiusFallback("Global Pop Hip Hop")
                            if (fallback.isEmpty()) {
                                throw IllegalStateException("Could not load Global music right now.")
                            }
                            HomeHubBundle(
                                shelves = listOf(
                                    HomeShelf("global_fallback", "Global Mix", "Open Catalog", hub, fallback)
                                ),
                                featuredArtists = emptyList(),
                                featuredAlbums = emptyList(),
                            )
                        } else {
                            HomeHubBundle(
                                shelves = shelves,
                                featuredArtists = artistsDeferred.await(),
                                featuredAlbums = albumsDeferred.await(),
                            )
                        }
                    }

                    IndianLanguageHub.OLD_CLASSICS -> {
                        val oldSpecs = listOf(
                            Triple("old_golden_era", "Evergreen Bollywood (60s–80s)", "Kishore Kumar Lata Mangeshkar Mohammed Rafi Old"),
                            Triple("old_90s_2000s", "90s & 2000s Bollywood Hits", "Kumar Sanu Udit Narayan Alka Yagnik 90s Hindi"),
                            Triple("old_2000s_soul", "2000s KK, Sonu Nigam & Shaan", "KK Sonu Nigam Shaan Emraan Hashmi Hits"),
                            Triple("old_punjabi_legends", "Classic Punjabi Legends", "Gurdas Maan Kuldeep Manak Babbu Maan Jazzy B"),
                            Triple("old_haryanvi_folk", "Old Haryanvi & Folk Ragini", "Haryanvi Ragini Old Folk Classics Lakhmi Chand"),
                            Triple("old_ghazals", "Ghazals & Timeless Sufi", "Jagjit Singh Ghulam Ali Nusrat Fateh Ali Khan"),
                            Triple("old_global_legends", "Global Classics (60s–2000s)", "Michael Jackson Queen Eminem Tupac Beatles Backstreet Boys"),
                        )
                        val shelvesDeferred = oldSpecs.map { (id, title, query) ->
                            async {
                                val tracks = runCatching {
                                    indianCatalogClient.searchSongs(query, limit = 18, languageHint = "Classic")
                                }.getOrElse { emptyList() }
                                HomeShelf(
                                    id = id,
                                    title = title,
                                    subtitle = "Timeless Classics",
                                    hub = IndianLanguageHub.OLD_CLASSICS,
                                    tracks = tracks,
                                )
                            }
                        }
                        val artistsDeferred = async {
                            fetchSpotlightArtists(
                                listOf(
                                    "Kishore Kumar",
                                    "Lata Mangeshkar",
                                    "Mohammed Rafi",
                                    "Kumar Sanu",
                                    "Udit Narayan",
                                    "KK",
                                    "Sonu Nigam",
                                    "Gurdas Maan",
                                    "Babbu Maan",
                                    "Jagjit Singh",
                                    "Michael Jackson",
                                    "Queen",
                                    "Eminem",
                                )
                            )
                        }
                        val albumsDeferred = async {
                            runCatching {
                                indianCatalogClient.searchAlbums(
                                    "Old Classic Bollywood Evergreen 90s",
                                    limit = 12,
                                    languageHint = "Classic",
                                )
                            }.getOrElse { emptyList() }
                        }
                        val shelves = shelvesDeferred.awaitAll().filter { it.tracks.isNotEmpty() }
                        if (shelves.isEmpty()) {
                            val fallback = fetchAudiusFallback("Classic Retro Gold")
                            if (fallback.isEmpty()) {
                                throw IllegalStateException("Could not load classic songs right now.")
                            }
                            HomeHubBundle(
                                shelves = listOf(
                                    HomeShelf("old_fallback", "Classic Mix", "Open Catalog", hub, fallback)
                                ),
                                featuredArtists = emptyList(),
                                featuredAlbums = emptyList(),
                            )
                        } else {
                            HomeHubBundle(
                                shelves = shelves,
                                featuredArtists = artistsDeferred.await(),
                                featuredAlbums = albumsDeferred.await(),
                            )
                        }
                    }

                    IndianLanguageHub.PUNJABI -> {
                        val legendsDeferred = async {
                            fetchInterleavedArtistTracks(
                                artistQueries = listOf("Karan Aujla", "Sidhu Moose Wala"),
                                perArtistLimit = 10,
                                languageHint = "Punjabi",
                            )
                        }
                        val latestDeferred = async {
                            runCatching {
                                indianCatalogClient.searchSongs(
                                    hub.dynamicYearQuery("Latest Punjabi Songs"),
                                    limit = 20,
                                    languageHint = "Punjabi",
                                )
                            }.getOrElse { emptyList() }
                        }
                        val moreDeferred = async {
                            fetchInterleavedArtistTracks(
                                artistQueries = listOf("Diljit Dosanjh", "Shubh", "AP Dhillon", "Cheema Y"),
                                perArtistLimit = 5,
                                languageHint = "Punjabi",
                            )
                        }
                        val artistsDeferred = async {
                            fetchSpotlightArtists(
                                listOf(
                                    "Karan Aujla",
                                    "Sidhu Moose Wala",
                                    "Diljit Dosanjh",
                                    "Shubh",
                                    "AP Dhillon",
                                    "Cheema Y",
                                    "Arjan Dhillon",
                                    "Parmish Verma",
                                )
                            )
                        }
                        val albumsDeferred = async {
                            runCatching {
                                indianCatalogClient.searchAlbums(hub.albumSeedQuery, limit = 12, languageHint = "Punjabi")
                            }.getOrElse { emptyList() }
                        }
                        val shelves = buildList {
                            val legends = legendsDeferred.await()
                            if (legends.isNotEmpty()) {
                                add(
                                    HomeShelf(
                                        id = "punjabi_legends",
                                        title = "Karan Aujla & Sidhu Moose Wala",
                                        subtitle = "Punjabi Legends",
                                        hub = hub,
                                        tracks = legends,
                                    )
                                )
                            }
                            val latest = latestDeferred.await()
                            if (latest.isNotEmpty()) {
                                add(
                                    HomeShelf(
                                        id = "punjabi_latest",
                                        title = "Latest Punjabi Releases",
                                        subtitle = "Fresh drops",
                                        hub = hub,
                                        tracks = latest,
                                    )
                                )
                            }
                            val more = moreDeferred.await()
                            if (more.isNotEmpty()) {
                                add(
                                    HomeShelf(
                                        id = "punjabi_stars",
                                        title = "Diljit, Shubh, AP Dhillon & Cheema Y",
                                        subtitle = "Non-stop Punjabi hits",
                                        hub = hub,
                                        tracks = more,
                                    )
                                )
                            }
                        }
                        if (shelves.isEmpty()) {
                            throw IllegalStateException("Could not load Punjabi tracks. Please try again.")
                        }
                        HomeHubBundle(
                            shelves = shelves,
                            featuredArtists = artistsDeferred.await(),
                            featuredAlbums = albumsDeferred.await(),
                        )
                    }

                    IndianLanguageHub.HARYANVI -> {
                        val legendsDeferred = async {
                            fetchInterleavedArtistTracks(
                                artistQueries = listOf("Dhanda Nyoliwala", "Masoom Sharma"),
                                perArtistLimit = 10,
                                languageHint = "Haryanvi",
                            )
                        }
                        val latestDeferred = async {
                            runCatching {
                                indianCatalogClient.searchSongs(
                                    hub.dynamicYearQuery("Latest Haryanvi Songs"),
                                    limit = 20,
                                    languageHint = "Haryanvi",
                                )
                            }.getOrElse { emptyList() }
                        }
                        val moreDeferred = async {
                            fetchInterleavedArtistTracks(
                                artistQueries = listOf("Khasa Aala Chahar", "Gulzaar Chhaniwala", "Sapna Choudhary"),
                                perArtistLimit = 6,
                                languageHint = "Haryanvi",
                            )
                        }
                        val artistsDeferred = async {
                            fetchSpotlightArtists(
                                listOf(
                                    "Dhanda Nyoliwala",
                                    "Masoom Sharma",
                                    "Khasa Aala Chahar",
                                    "Sapna Choudhary",
                                    "Gulzaar Chhaniwala",
                                    "Renuka Panwar",
                                    "KD Desirock",
                                )
                            )
                        }
                        val albumsDeferred = async {
                            runCatching {
                                indianCatalogClient.searchAlbums(hub.albumSeedQuery, limit = 12, languageHint = "Haryanvi")
                            }.getOrElse { emptyList() }
                        }
                        val shelves = buildList {
                            val legends = legendsDeferred.await()
                            if (legends.isNotEmpty()) {
                                add(
                                    HomeShelf(
                                        id = "haryanvi_legends",
                                        title = "Dhanda Nyoliwala & Masoom Sharma",
                                        subtitle = "Haryanvi Icons",
                                        hub = hub,
                                        tracks = legends,
                                    )
                                )
                            }
                            val latest = latestDeferred.await()
                            if (latest.isNotEmpty()) {
                                add(
                                    HomeShelf(
                                        id = "haryanvi_latest",
                                        title = "Latest Haryanvi Releases",
                                        subtitle = "Desi Bass & DJ",
                                        hub = hub,
                                        tracks = latest,
                                    )
                                )
                            }
                            val more = moreDeferred.await()
                            if (more.isNotEmpty()) {
                                add(
                                    HomeShelf(
                                        id = "haryanvi_stars",
                                        title = "Khasa Aala Chahar & Haryanvi Bass",
                                        subtitle = "Most played Haryanvi picks",
                                        hub = hub,
                                        tracks = more,
                                    )
                                )
                            }
                        }
                        if (shelves.isEmpty()) {
                            throw IllegalStateException("Could not load Haryanvi tracks. Please try again.")
                        }
                        HomeHubBundle(
                            shelves = shelves,
                            featuredArtists = artistsDeferred.await(),
                            featuredAlbums = albumsDeferred.await(),
                        )
                    }

                    else -> {
                        val primaryDeferred = async {
                            runCatching {
                                indianCatalogClient.searchSongs(
                                    hub.dynamicYearQuery(hub.primaryQuery),
                                    limit = 24,
                                    languageHint = hub.shortLabel,
                                )
                            }.getOrElse { emptyList() }
                        }
                        val secondaryDeferred = async {
                            runCatching {
                                indianCatalogClient.searchSongs(hub.secondaryQuery, limit = 18, languageHint = hub.shortLabel)
                            }.getOrElse { emptyList() }
                        }
                        val artistsDeferred = async {
                            runCatching {
                                indianCatalogClient.searchArtists(hub.artistSeedQuery, limit = 10)
                            }.getOrElse { emptyList() }
                        }
                        val albumsDeferred = async {
                            runCatching {
                                indianCatalogClient.searchAlbums(hub.albumSeedQuery, limit = 12, languageHint = hub.shortLabel)
                            }.getOrElse { emptyList() }
                        }

                        val primaryTracks = primaryDeferred.await()
                        val secondaryTracks = secondaryDeferred.await()
                        val shelves = buildList {
                            if (primaryTracks.isNotEmpty()) {
                                add(
                                    HomeShelf(
                                        id = "${hub.name}_top",
                                        title = "Top ${hub.label}",
                                        subtitle = "Latest ad-free hits",
                                        hub = hub,
                                        tracks = primaryTracks,
                                    )
                                )
                            }
                            if (secondaryTracks.isNotEmpty()) {
                                add(
                                    HomeShelf(
                                        id = "${hub.name}_vibes",
                                        title = "More ${hub.shortLabel} Picks",
                                        subtitle = "Curated for non-stop play",
                                        hub = hub,
                                        tracks = secondaryTracks,
                                    )
                                )
                            }
                        }

                        if (shelves.isEmpty()) {
                            val fallback = fetchAudiusFallback(hub.shortLabel)
                            if (fallback.isEmpty()) {
                                throw IllegalStateException("Could not load ${hub.label} tracks. Please try again.")
                            }
                            HomeHubBundle(
                                shelves = listOf(
                                    HomeShelf(
                                        id = "${hub.name}_fallback",
                                        title = "${hub.label} Mix",
                                        subtitle = "Open Catalog",
                                        hub = hub,
                                        tracks = fallback,
                                    )
                                ),
                                featuredArtists = emptyList(),
                                featuredAlbums = emptyList(),
                            )
                        } else {
                            HomeHubBundle(
                                shelves = shelves,
                                featuredArtists = artistsDeferred.await(),
                                featuredAlbums = albumsDeferred.await(),
                            )
                        }
                    }
                }
            }
        }
    }

    suspend fun searchAll(query: String, page: Int = 0): Result<SearchBundle> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.success(SearchBundle("", emptyList(), emptyList(), emptyList()))
        }
        val songLimit = 30
        val albumLimit = 15
        val artistLimit = 15
        runCatching {
            coroutineScope {
                val songsDeferred = async {
                    val primary = runCatching {
                        indianCatalogClient.searchSongs(trimmed, limit = songLimit, page = page)
                    }.getOrElse { emptyList() }
                    if (page == 0 && primary.isEmpty()) {
                        fetchAudiusFallback(trimmed)
                    } else if (page == 0 && primary.size < 10) {
                        (primary + fetchAudiusFallback(trimmed)).distinctBy { it.id }
                    } else {
                        primary
                    }
                }
                val albumsDeferred = async {
                    runCatching { indianCatalogClient.searchAlbums(trimmed, limit = albumLimit, page = page) }
                        .getOrElse { emptyList() }
                }
                val artistsDeferred = async {
                    runCatching { indianCatalogClient.searchArtists(trimmed, limit = artistLimit, page = page) }
                        .getOrElse { emptyList() }
                }
                val songs = songsDeferred.await()
                val albums = albumsDeferred.await()
                val artists = artistsDeferred.await()
                SearchBundle(
                    query = trimmed,
                    songs = songs,
                    albums = albums,
                    artists = artists,
                    page = page,
                    hasMoreSongs = songs.size >= 18,
                    hasMoreAlbums = albums.size >= albumLimit,
                    hasMoreArtists = artists.size >= artistLimit,
                )
            }
        }
    }

    suspend fun fetchAlbumDetail(albumId: String): Result<AlbumDetail> = withContext(Dispatchers.IO) {
        runCatching {
            indianCatalogClient.getAlbumDetail(albumId)
                ?: throw IllegalStateException("Album details unavailable right now.")
        }
    }

    suspend fun fetchArtistDetail(artistId: String): Result<ArtistDetail> = withContext(Dispatchers.IO) {
        runCatching {
            indianCatalogClient.getArtistDetail(artistId)
                ?: throw IllegalStateException("Artist profile unavailable right now.")
        }
    }

    private suspend fun fetchAudiusFallback(query: String): List<Track> {
        return runCatching {
            audiusFallbackClient.fetchWithFallback { service, baseUrl ->
                val searched = service.searchTracks(query = query, limit = 20)
                    .data
                    .mapNotNull { it.toDomain(baseUrl) }
                if (searched.isNotEmpty()) {
                    searched
                } else {
                    service.getTrendingTracks(limit = 20).data.mapNotNull { it.toDomain(baseUrl) }
                }
            }
        }.getOrElse { emptyList() }
    }

    // Downloads (strictly in-app private vault)
    fun startDownload(track: Track) = downloadManager.startDownload(track)
    fun cancelDownload(trackId: String) = downloadManager.cancelDownload(trackId)
    suspend fun removeDownload(trackId: String) = downloadManager.deleteDownload(trackId)

    // Favorites & History
    suspend fun toggleFavorite(track: Track) {
        if (musicDao.isTrackLiked(track.id)) {
            musicDao.deleteLikedTrack(track.id)
        } else {
            musicDao.upsertLikedTrack(
                LikedTrackEntity(
                    id = track.id,
                    title = track.title,
                    artistName = track.artistName,
                    artistHandle = track.artistHandle,
                    artistId = track.artistId,
                    albumId = track.albumId,
                    albumName = track.albumName,
                    language = track.language,
                    year = track.year,
                    genre = track.genre,
                    mood = track.mood,
                    durationSeconds = track.durationSeconds,
                    playCount = track.playCount,
                    remoteArtworkUrl = track.remoteArtworkUrl,
                    streamUrl = track.streamUrl,
                    likedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun recordRecentPlay(track: Track) {
        musicDao.upsertRecentTrack(
            RecentTrackEntity(
                id = track.id,
                title = track.title,
                artistName = track.artistName,
                artistHandle = track.artistHandle,
                artistId = track.artistId,
                albumId = track.albumId,
                albumName = track.albumName,
                language = track.language,
                year = track.year,
                genre = track.genre,
                mood = track.mood,
                durationSeconds = track.durationSeconds,
                playCount = track.playCount,
                remoteArtworkUrl = track.remoteArtworkUrl,
                streamUrl = track.streamUrl,
                playedAt = System.currentTimeMillis(),
            )
        )
    }

    // Custom Playlists
    suspend fun createPlaylist(name: String, description: String = ""): Long {
        return musicDao.insertPlaylist(
            PlaylistEntity(
                name = name.trim(),
                description = description.trim(),
                createdAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deletePlaylist(playlistId: Long) {
        musicDao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, track: Track) {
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
                addedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        musicDao.removeTrackFromPlaylist(playlistId, trackId)
    }
}
