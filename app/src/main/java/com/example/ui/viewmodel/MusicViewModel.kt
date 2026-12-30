package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.download.ActiveDownload
import com.example.data.model.AlbumDetail
import com.example.data.model.AlbumSummary
import com.example.data.model.ArtistDetail
import com.example.data.model.ArtistSummary
import com.example.data.model.AudioEffectsState
import com.example.data.model.ChartCountry
import com.example.data.model.EqualizerPreset
import com.example.data.model.HomeShelf
import com.example.data.model.IndianLanguageHub
import com.example.data.model.PlaylistWithTracks
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.data.repository.HomeHubBundle
import com.example.data.repository.MusicRepository
import com.example.data.repository.PresetSyncProgress
import com.example.data.repository.SearchBundle
import com.example.player.AudioFxController
import com.example.player.PlaybackUiState
import com.example.player.PulsePlayerController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Success(
        val shelves: List<HomeShelf>,
        val featuredArtists: List<ArtistSummary>,
        val featuredAlbums: List<AlbumSummary>,
    ) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

sealed interface CountryChartUiState {
    data object Loading : CountryChartUiState
    data class Success(
        val country: ChartCountry,
        val tracks: List<Track>,
    ) : CountryChartUiState
    data class Error(val message: String) : CountryChartUiState
}

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Results(val bundle: SearchBundle) : SearchUiState
    data class Error(val message: String) : SearchUiState
}

sealed interface ArtistDetailUiState {
    data object Loading : ArtistDetailUiState
    data class Success(val artist: ArtistDetail) : ArtistDetailUiState
    data class Error(val message: String) : ArtistDetailUiState
}

sealed interface AlbumDetailUiState {
    data object Loading : AlbumDetailUiState
    data class Success(val album: AlbumDetail) : AlbumDetailUiState
    data class Error(val message: String) : AlbumDetailUiState
}

enum class SearchResultTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists")
}

enum class LibraryTab(val label: String) {
    PLAYLISTS("Playlists"),
    FAVORITES("Liked Songs"),
    RECENT("Recent")
}

data class BrowseCategory(
    val title: String,
    val subtitle: String,
    val query: String,
    val colorIndex: Int,
)

class MusicViewModel(
    private val repository: MusicRepository,
    private val playerController: PulsePlayerController,
    private val audioFxController: AudioFxController,
) : ViewModel() {

    private val currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)

    val spotlightArtistChips: List<String> = listOf(
        "Karan Aujla",
        "Sidhu Moose Wala",
        "Dhanda Nyoliwala",
        "Masoom Sharma",
        "Diljit Dosanjh",
        "Shubh",
        "Arijit Singh",
        "AP Dhillon",
        "Khasa Aala Chahar",
        "Cheema Y",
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
        "The Weeknd",
        "Bad Bunny",
        "BTS",
        "Taylor Swift",
        "Michael Jackson",
        "Queen",
        "Eminem",
        "Shakira",
        "Drake",
        "Burna Boy",
    )

    val browseEras: List<BrowseCategory> = listOf(
        BrowseCategory("2020s Hits", "New & Viral", "Top Hits $currentYear 2020s Hindi Punjabi English", 0),
        BrowseCategory("2010s Hits", "Modern Favorites", "Best Bollywood Punjabi English Songs 2010s", 1),
        BrowseCategory("2000s Gold", "KK, Sonu & Emraan", "2000s Bollywood Hits KK Sonu Nigam Shaan", 2),
        BrowseCategory("90s Era", "Kumar Sanu & Alka", "90s Bollywood Romantic Superhits Kumar Sanu Udit", 3),
        BrowseCategory("80s Retro", "Classic Synth & Pop", "80s Hindi Bollywood Retro Songs Kishore Lata", 4),
        BrowseCategory("70s Golden", "Evergreen Classics", "70s Golden Era Hindi Songs RD Burman Rafi", 5),
        BrowseCategory("60s Vintage", "Timeless Melodies", "60s Old Evergreen Hindi Songs Lata Rafi", 6),
        BrowseCategory("Global Classics", "60s–2000s World", "Greatest Classic English Pop Rock 80s 90s 2000s", 7),
    )

    val browseCategories: List<BrowseCategory> = listOf(
        BrowseCategory("Punjabi Bangers", "Karan Aujla & Sidhu", "Karan Aujla Sidhu Moose Wala Punjabi", 1),
        BrowseCategory("Haryanvi Bass", "Dhanda & Masoom", "Dhanda Nyoliwala Masoom Sharma Haryanvi", 2),
        BrowseCategory("Bollywood & Hindi", "Latest $currentYear Hits", "Latest Bollywood Hindi Hits $currentYear", 0),
        BrowseCategory("New Releases", "Fresh Global & Desi", "Latest New Hindi Punjabi English Songs $currentYear", 4),
        BrowseCategory("Old Bollywood Gold", "60s, 70s & 80s", "Old Evergreen Classic Hindi Songs Kishore Lata Rafi", 6),
        BrowseCategory("90s Romantic", "Sanu, Udit & Alka", "90s Bollywood Romantic Songs Kumar Sanu Alka", 3),
        BrowseCategory("Classic Punjabi", "Legends & Folk", "Old Classic Punjabi Songs Gurdas Maan Babbu Maan", 5),
        BrowseCategory("Old Haryanvi Ragini", "Classic Desi Folk", "Old Haryanvi Ragini Folk Lakhmi Chand", 7),
        BrowseCategory("Global Pop", "USA, UK & World", "Top English Pop Hits $currentYear", 5),
        BrowseCategory("Global Classics", "MJ, Queen & 80s–90s", "Michael Jackson Queen Backstreet Boys Classic Pop Rock", 0),
        BrowseCategory("K-Pop & J-Pop", "Korea & Japan", "K-Pop BTS Blackpink NewJeans Yoasobi", 3),
        BrowseCategory("Latin & Reggaeton", "Spain, MX & Brazil", "Latin Reggaeton Bad Bunny Feid Karol G", 6),
        BrowseCategory("Afrobeats & World", "Nigeria & SA", "Afrobeats Amapiano Burna Boy Rema Wizkid Tyla", 7),
        BrowseCategory("Arabic & Middle East", "Gulf & North Africa", "Top Arabic Songs Amr Diab Nancy Ajram Saad", 4),
        BrowseCategory("European Dance & Pop", "FR, DE, IT & EDM", "European Pop Dance EDM David Guetta Calvin Harris", 2),
        BrowseCategory("Rock & Metal", "Classic & Modern", "Classic Rock Hard Rock Linkin Park Metallica AC DC", 1),
        BrowseCategory("Phonk & Gym EDM", "Bass & Workout", "Phonk Electronic Dance Workout Gym Music", 0),
        BrowseCategory("Desi Hip-Hop", "Rap & Indie", "Indian Hip Hop Divine Raftaar KRSNA Seedhe Maut", 3),
        BrowseCategory("Tamil & Telugu", "South Blockbusters", "Latest Tamil Telugu Hits Anirudh AR Rahman", 4),
        BrowseCategory("Devotional", "Bhajan & Aarti", "Hindi Bhajan Shiv Devotional Hansraj", 6),
        BrowseCategory("Ghazals & Sufi", "Soulful Legends", "Jagjit Singh Ghazal Sufi Rahat Fateh Ali Khan Nusrat", 7),
    )

    val speedOptions: List<Float> = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    private val hubCache = mutableMapOf<IndianLanguageHub, HomeHubBundle>()
    private val countryChartCache = mutableMapOf<ChartCountry, List<Track>>()

    private val _selectedHub = MutableStateFlow(IndianLanguageHub.ALL)
    val selectedHub: StateFlow<IndianLanguageHub> = _selectedHub.asStateFlow()

    private val _rawHomeState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)

    private val _selectedCountry = MutableStateFlow(ChartCountry.INDIA)
    val selectedCountry: StateFlow<ChartCountry> = _selectedCountry.asStateFlow()

    private val _rawCountryChartState = MutableStateFlow<CountryChartUiState>(CountryChartUiState.Loading)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedSearchTab = MutableStateFlow(SearchResultTab.SONGS)
    val selectedSearchTab: StateFlow<SearchResultTab> = _selectedSearchTab.asStateFlow()

    private val _rawSearchState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)

    private val _isLoadingMoreSearch = MutableStateFlow(false)
    val isLoadingMoreSearch: StateFlow<Boolean> = _isLoadingMoreSearch.asStateFlow()

    private val _rawArtistState = MutableStateFlow<ArtistDetailUiState>(ArtistDetailUiState.Loading)
    private val _rawAlbumState = MutableStateFlow<AlbumDetailUiState>(AlbumDetailUiState.Loading)

    private val _selectedLibraryTab = MutableStateFlow(LibraryTab.PLAYLISTS)
    val selectedLibraryTab: StateFlow<LibraryTab> = _selectedLibraryTab.asStateFlow()

    private val _isNowPlayingExpanded = MutableStateFlow(false)
    val isNowPlayingExpanded: StateFlow<Boolean> = _isNowPlayingExpanded.asStateFlow()

    private val _isQueueSheetOpen = MutableStateFlow(false)
    val isQueueSheetOpen: StateFlow<Boolean> = _isQueueSheetOpen.asStateFlow()

    private val _isEqualizerSheetOpen = MutableStateFlow(false)
    val isEqualizerSheetOpen: StateFlow<Boolean> = _isEqualizerSheetOpen.asStateFlow()

    private val _isSleepTimerSheetOpen = MutableStateFlow(false)
    val isSleepTimerSheetOpen: StateFlow<Boolean> = _isSleepTimerSheetOpen.asStateFlow()

    private val _isSpeedSheetOpen = MutableStateFlow(false)
    val isSpeedSheetOpen: StateFlow<Boolean> = _isSpeedSheetOpen.asStateFlow()

    private val _trackForPlaylistSheet = MutableStateFlow<Track?>(null)
    val trackForPlaylistSheet: StateFlow<Track?> = _trackForPlaylistSheet.asStateFlow()

    private val _isCreatePlaylistDialogOpen = MutableStateFlow(false)
    val isCreatePlaylistDialogOpen: StateFlow<Boolean> = _isCreatePlaylistDialogOpen.asStateFlow()

    private val _isPlaylistImportSheetOpen = MutableStateFlow(false)
    val isPlaylistImportSheetOpen: StateFlow<Boolean> = _isPlaylistImportSheetOpen.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val audioEffectsState: StateFlow<AudioEffectsState> = audioFxController.state

    val offlineTracks: StateFlow<List<Track>> = repository.offlineTracks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val likedTracks: StateFlow<List<Track>> = repository.likedTracks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val recentTracks: StateFlow<List<Track>> = repository.recentTracks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val playlists: StateFlow<List<UserPlaylist>> = repository.playlists.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val activeDownloads: StateFlow<Map<String, ActiveDownload>> = repository.activeDownloads
    val downloadErrors: StateFlow<Map<String, String>> = repository.downloadErrors
    val presetSyncProgress: StateFlow<Map<String, PresetSyncProgress>> = repository.presetSyncProgress
    val remoteFeedSource: StateFlow<String> = repository.remoteFeedSource

    val homeUiState: StateFlow<HomeUiState> = combine(
        _rawHomeState,
        offlineTracks,
        likedTracks,
    ) { raw, offline, liked ->
        when (raw) {
            is HomeUiState.Success -> raw.copy(
                shelves = raw.shelves.map { shelf ->
                    shelf.copy(tracks = enrichTracks(shelf.tracks, offline, liked))
                }
            )
            else -> raw
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState.Loading,
    )

    val countryChartUiState: StateFlow<CountryChartUiState> = combine(
        _rawCountryChartState,
        offlineTracks,
        likedTracks,
    ) { raw, offline, liked ->
        when (raw) {
            is CountryChartUiState.Success -> raw.copy(
                tracks = enrichTracks(raw.tracks, offline, liked)
            )
            else -> raw
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CountryChartUiState.Loading,
    )

    val searchUiState: StateFlow<SearchUiState> = combine(
        _rawSearchState,
        offlineTracks,
        likedTracks,
    ) { raw, offline, liked ->
        when (raw) {
            is SearchUiState.Results -> SearchUiState.Results(
                raw.bundle.copy(songs = enrichTracks(raw.bundle.songs, offline, liked))
            )
            else -> raw
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState.Idle,
    )

    val artistDetailUiState: StateFlow<ArtistDetailUiState> = combine(
        _rawArtistState,
        offlineTracks,
        likedTracks,
    ) { raw, offline, liked ->
        when (raw) {
            is ArtistDetailUiState.Success -> ArtistDetailUiState.Success(
                raw.artist.copy(topSongs = enrichTracks(raw.artist.topSongs, offline, liked))
            )
            else -> raw
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ArtistDetailUiState.Loading,
    )

    val albumDetailUiState: StateFlow<AlbumDetailUiState> = combine(
        _rawAlbumState,
        offlineTracks,
        likedTracks,
    ) { raw, offline, liked ->
        when (raw) {
            is AlbumDetailUiState.Success -> AlbumDetailUiState.Success(
                raw.album.copy(songs = enrichTracks(raw.album.songs, offline, liked))
            )
            else -> raw
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlbumDetailUiState.Loading,
    )

    val playbackState: StateFlow<PlaybackUiState> = combine(
        playerController.playbackState,
        offlineTracks,
        likedTracks,
    ) { playback, offline, liked ->
        val offlineById = offline.associateBy { it.id }
        val likedIds = liked.map { it.id }.toSet()
        playback.copy(
            currentTrack = playback.currentTrack?.let { enrichTrack(it, offlineById, likedIds) },
            queue = playback.queue.map { enrichTrack(it, offlineById, likedIds) },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlaybackUiState(),
    )

    private var homeJob: Job? = null
    private var countryChartJob: Job? = null
    private var searchJob: Job? = null
    private var artistJob: Job? = null
    private var albumJob: Job? = null

    init {
        playerController.connect()
        playerController.onTrackStarted = { track ->
            viewModelScope.launch { repository.recordRecentPlay(track) }
        }
        playerController.onSleepTimerCompleted = {
            showSnackbar("Sleep timer finished — playback paused")
        }
        loadHomeHub(IndianLanguageHub.ALL)
        loadCountryChart(ChartCountry.INDIA)
        viewModelScope.launch { repository.syncPresetPlaylists() }
    }

    fun resyncPresetPlaylist(playlistName: String) {
        viewModelScope.launch {
            showSnackbar("Syncing songs for $playlistName…")
            repository.syncPresetPlaylists(forcePlaylistName = playlistName)
        }
    }

    fun selectLanguageHub(hub: IndianLanguageHub) {
        if (_selectedHub.value == hub && _rawHomeState.value is HomeUiState.Success) return
        _selectedHub.value = hub
        loadHomeHub(hub)
    }

    fun refreshCurrentHub() {
        hubCache.remove(_selectedHub.value)
        countryChartCache.remove(_selectedCountry.value)
        showSnackbar("Refreshing latest releases & live charts…")
        loadHomeHub(_selectedHub.value)
        loadCountryChart(_selectedCountry.value)
    }

    fun selectCountry(country: ChartCountry) {
        if (_selectedCountry.value == country && _rawCountryChartState.value is CountryChartUiState.Success) return
        _selectedCountry.value = country
        loadCountryChart(country)
    }

    fun refreshCountryChart() {
        countryChartCache.remove(_selectedCountry.value)
        loadCountryChart(_selectedCountry.value)
    }

    private fun loadCountryChart(country: ChartCountry) {
        countryChartJob?.cancel()
        val cached = countryChartCache[country]
        if (cached != null) {
            _rawCountryChartState.value = CountryChartUiState.Success(country, cached)
            return
        }
        countryChartJob = viewModelScope.launch {
            _rawCountryChartState.value = CountryChartUiState.Loading
            repository.fetchCountryChartTracks(country)
                .onSuccess { tracks ->
                    countryChartCache[country] = tracks
                    _rawCountryChartState.value = CountryChartUiState.Success(country, tracks)
                }
                .onFailure { err ->
                    _rawCountryChartState.value = CountryChartUiState.Error(
                        err.localizedMessage ?: "Unable to sync ${country.displayName} chart right now."
                    )
                }
        }
    }

    private fun loadHomeHub(hub: IndianLanguageHub) {
        homeJob?.cancel()
        val cached = hubCache[hub]
        if (cached != null) {
            _rawHomeState.value = HomeUiState.Success(
                shelves = cached.shelves,
                featuredArtists = cached.featuredArtists,
                featuredAlbums = cached.featuredAlbums,
            )
            return
        }
        homeJob = viewModelScope.launch {
            _rawHomeState.value = HomeUiState.Loading
            repository.fetchHomeHub(hub)
                .onSuccess { bundle ->
                    hubCache[hub] = bundle
                    _rawHomeState.value = HomeUiState.Success(
                        shelves = bundle.shelves,
                        featuredArtists = bundle.featuredArtists,
                        featuredAlbums = bundle.featuredAlbums,
                    )
                }
                .onFailure { err ->
                    _rawHomeState.value = HomeUiState.Error(
                        err.localizedMessage ?: "Unable to connect to music catalog."
                    )
                }
        }
    }

    fun playQuickHubMix(hub: IndianLanguageHub) {
        val currentState = homeUiState.value
        if (currentState is HomeUiState.Success) {
            val matchingShelf = currentState.shelves.firstOrNull { it.hub == hub }
            if (matchingShelf != null && matchingShelf.tracks.isNotEmpty()) {
                playFromList(matchingShelf.tracks, 0)
                return
            }
        }
        viewModelScope.launch {
            showSnackbar("Loading ${hub.shortLabel} mix…")
            repository.fetchHomeHub(hub).onSuccess { bundle ->
                hubCache[hub] = bundle
                val tracks = bundle.shelves.firstOrNull()?.tracks.orEmpty()
                if (tracks.isNotEmpty()) {
                    playFromList(tracks, 0)
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        _isLoadingMoreSearch.value = false
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _rawSearchState.value = SearchUiState.Idle
            return
        }
        searchJob = viewModelScope.launch {
            delay(380L)
            executeSearch(trimmed)
        }
    }

    fun submitSearch(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        _isLoadingMoreSearch.value = false
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _rawSearchState.value = SearchUiState.Idle
            return
        }
        searchJob = viewModelScope.launch { executeSearch(trimmed) }
    }

    fun selectSearchTab(tab: SearchResultTab) {
        _selectedSearchTab.value = tab
    }

    private suspend fun executeSearch(trimmed: String) {
        _isLoadingMoreSearch.value = false
        _rawSearchState.value = SearchUiState.Loading
        repository.searchAll(trimmed, page = 0)
            .onSuccess { bundle -> _rawSearchState.value = SearchUiState.Results(bundle) }
            .onFailure { err ->
                _rawSearchState.value = SearchUiState.Error(
                    err.localizedMessage ?: "Search failed. Please check your connection."
                )
            }
    }

    fun loadMoreSearchResults() {
        val current = _rawSearchState.value as? SearchUiState.Results ?: return
        if (_isLoadingMoreSearch.value) return
        val nextPage = current.bundle.page + 1
        _isLoadingMoreSearch.value = true
        viewModelScope.launch {
            repository.searchAll(current.bundle.query, page = nextPage)
                .onSuccess { more ->
                    val mergedSongs = (current.bundle.songs + more.songs).distinctBy { it.id }
                    val mergedAlbums = (current.bundle.albums + more.albums).distinctBy { it.id }
                    val mergedArtists = (current.bundle.artists + more.artists).distinctBy { it.id }
                    val newSongsAdded = mergedSongs.size > current.bundle.songs.size
                    val newAlbumsAdded = mergedAlbums.size > current.bundle.albums.size
                    val newArtistsAdded = mergedArtists.size > current.bundle.artists.size
                    _rawSearchState.value = SearchUiState.Results(
                        current.bundle.copy(
                            songs = mergedSongs,
                            albums = mergedAlbums,
                            artists = mergedArtists,
                            page = nextPage,
                            hasMoreSongs = more.hasMoreSongs && newSongsAdded,
                            hasMoreAlbums = more.hasMoreAlbums && newAlbumsAdded,
                            hasMoreArtists = more.hasMoreArtists && newArtistsAdded,
                        )
                    )
                }
                .onFailure { err ->
                    showSnackbar(err.localizedMessage ?: "Could not load more results.")
                }
            _isLoadingMoreSearch.value = false
        }
    }

    fun loadArtistDetail(artistId: String) {
        artistJob?.cancel()
        artistJob = viewModelScope.launch {
            _rawArtistState.value = ArtistDetailUiState.Loading
            repository.fetchArtistDetail(artistId)
                .onSuccess { _rawArtistState.value = ArtistDetailUiState.Success(it) }
                .onFailure { err ->
                    _rawArtistState.value = ArtistDetailUiState.Error(
                        err.localizedMessage ?: "Could not load artist profile."
                    )
                }
        }
    }

    fun loadAlbumDetail(albumId: String) {
        albumJob?.cancel()
        albumJob = viewModelScope.launch {
            _rawAlbumState.value = AlbumDetailUiState.Loading
            repository.fetchAlbumDetail(albumId)
                .onSuccess { _rawAlbumState.value = AlbumDetailUiState.Success(it) }
                .onFailure { err ->
                    _rawAlbumState.value = AlbumDetailUiState.Error(
                        err.localizedMessage ?: "Could not load album tracks."
                    )
                }
        }
    }

    fun observePlaylistDetail(playlistId: Long): Flow<PlaylistWithTracks?> {
        return repository.observePlaylistWithTracks(playlistId)
    }

    fun selectLibraryTab(tab: LibraryTab) {
        _selectedLibraryTab.value = tab
    }

    // Playback controls
    fun playFromList(tracks: List<Track>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val offlineById = offlineTracks.value.associateBy { it.id }
        val likedIds = likedTracks.value.map { it.id }.toSet()
        val resolved = tracks.map { enrichTrack(it, offlineById, likedIds) }
        playerController.playQueue(resolved, startIndex)
    }

    fun playOfflineAll(shuffle: Boolean = false) {
        val list = offlineTracks.value
        if (list.isEmpty()) {
            showSnackbar("No offline tracks saved in the app yet.")
            return
        }
        val queue = if (shuffle) list.shuffled() else list
        playerController.playQueue(queue, 0)
    }

    fun togglePlayPause() = playerController.togglePlayPause()
    fun seekTo(positionMs: Long) = playerController.seekTo(positionMs)
    fun skipNext() = playerController.skipNext()
    fun skipPrevious() = playerController.skipPrevious()
    fun toggleShuffle() = playerController.toggleShuffle()
    fun cycleRepeatMode() = playerController.cycleRepeatMode()
    fun playQueueIndex(index: Int) = playerController.playTrackAtQueueIndex(index)
    fun clearPlaybackError() = playerController.clearError()

    // Pro Audio Controls: Speed, Sleep Timer, 5-Band EQ & Bass Boost
    fun setPlaybackSpeed(speed: Float) {
        playerController.setPlaybackSpeed(speed)
        showSnackbar("Playback speed set to ${speed}x")
    }

    fun setSleepTimerMinutes(minutes: Int) {
        playerController.setSleepTimerMinutes(minutes)
        if (minutes > 0) showSnackbar("Sleep timer set for $minutes minutes")
    }

    fun setSleepTimerEndOfTrack() {
        playerController.setSleepTimerEndOfTrack()
        showSnackbar("Playback will pause after this song")
    }

    fun cancelSleepTimer() {
        playerController.cancelSleepTimer()
        showSnackbar("Sleep timer turned off")
    }

    fun setEqualizerEnabled(enabled: Boolean) = audioFxController.setEnabled(enabled)
    fun selectEqualizerPreset(preset: EqualizerPreset) = audioFxController.selectPreset(preset)
    fun setEqualizerBandLevel(bandIndex: Int, levelMb: Int) = audioFxController.setBandLevel(bandIndex, levelMb)
    fun setBassBoostStrength(strength: Int) = audioFxController.setBassBoostStrength(strength)

    // In-App Private Offline Downloads
    fun toggleDownload(track: Track) {
        if (activeDownloads.value.containsKey(track.id)) {
            repository.cancelDownload(track.id)
            showSnackbar("Cancelled download for \"${track.title}\"")
            return
        }
        if (track.isDownloaded) {
            viewModelScope.launch {
                repository.removeDownload(track.id)
                showSnackbar("Removed \"${track.title}\" from app vault")
            }
        } else {
            repository.startDownload(track)
            showSnackbar("Saving \"${track.title}\" inside app for offline playback…")
        }
    }

    fun removeOfflineTrack(track: Track) {
        viewModelScope.launch {
            repository.removeDownload(track.id)
            showSnackbar("Removed \"${track.title}\" from app vault")
        }
    }

    fun downloadTracksBatch(tracks: List<Track>, label: String) {
        val offlineIds = offlineTracks.value.map { it.id }.toSet()
        val targets = tracks.filter { it.id !in offlineIds && !activeDownloads.value.containsKey(it.id) }
        if (targets.isEmpty()) {
            showSnackbar("All tracks in $label are already saved offline.")
            return
        }
        targets.forEach { repository.startDownload(it) }
        showSnackbar("Saving ${targets.size} track(s) from $label inside app…")
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch { repository.toggleFavorite(track) }
    }

    // Custom Playlists
    fun createPlaylist(name: String, description: String = "", initialTrack: Track? = null) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val id = repository.createPlaylist(cleanName, description)
            if (initialTrack != null) {
                repository.addTrackToPlaylist(id, initialTrack)
                showSnackbar("Created \"$cleanName\" & added \"${initialTrack.title}\"")
            } else {
                showSnackbar("Playlist \"$cleanName\" created")
            }
        }
    }

    fun deletePlaylist(playlist: UserPlaylist) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist.id)
            showSnackbar("Deleted playlist \"${playlist.name}\"")
        }
    }

    fun addTrackToPlaylist(playlist: UserPlaylist, track: Track) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlist.id, track)
            showSnackbar("Added \"${track.title}\" to ${playlist.name}")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, track.id)
            showSnackbar("Removed \"${track.title}\" from playlist")
        }
    }

    fun importPastedPlaylist(playlistName: String, rawText: String) {
        viewModelScope.launch {
            showSnackbar("Importing songs into \"${playlistName.trim()}\"…")
            repository.importPlaylistFromText(playlistName, rawText)
                .onSuccess { (_, added) ->
                    showSnackbar("Added $added song(s) to \"${playlistName.trim()}\"")
                }
                .onFailure { err ->
                    showSnackbar(err.localizedMessage ?: "Could not import playlist songs.")
                }
        }
    }

    fun saveAndSyncRemoteFeed(source: String) {
        repository.setRemoteFeedSource(source)
        viewModelScope.launch {
            showSnackbar("Syncing live playlists from GitHub…")
            repository.syncPresetPlaylists()
                .onSuccess { added ->
                    val msg = if (added > 0) {
                        "Live sync complete — added $added new song(s)"
                    } else {
                        "Live sync complete — all playlists up to date"
                    }
                    showSnackbar(msg)
                }
                .onFailure { err ->
                    showSnackbar(err.localizedMessage ?: "Live sync failed — check repo URL and connection.")
                }
        }
    }

    // Sheet & Modal state setters
    fun setNowPlayingExpanded(expanded: Boolean) { _isNowPlayingExpanded.value = expanded }
    fun setQueueSheetOpen(open: Boolean) { _isQueueSheetOpen.value = open }
    fun setEqualizerSheetOpen(open: Boolean) { _isEqualizerSheetOpen.value = open }
    fun setSleepTimerSheetOpen(open: Boolean) { _isSleepTimerSheetOpen.value = open }
    fun setSpeedSheetOpen(open: Boolean) { _isSpeedSheetOpen.value = open }
    fun openAddToPlaylistSheet(track: Track) { _trackForPlaylistSheet.value = track }
    fun dismissAddToPlaylistSheet() { _trackForPlaylistSheet.value = null }
    fun setCreatePlaylistDialogOpen(open: Boolean) { _isCreatePlaylistDialogOpen.value = open }
    fun setPlaylistImportSheetOpen(open: Boolean) { _isPlaylistImportSheetOpen.value = open }

    fun consumeSnackbar() { _snackbarMessage.value = null }
    private fun showSnackbar(message: String) { _snackbarMessage.value = message }

    private fun enrichTracks(
        tracks: List<Track>,
        offlineList: List<Track>,
        likedList: List<Track>,
    ): List<Track> {
        val offlineById = offlineList.associateBy { it.id }
        val likedIds = likedList.map { it.id }.toSet()
        return tracks.map { enrichTrack(it, offlineById, likedIds) }
    }

    private fun enrichTrack(
        track: Track,
        offlineById: Map<String, Track>,
        likedIds: Set<String>,
    ): Track {
        val offline = offlineById[track.id]
        return track.copy(
            localAudioPath = offline?.localAudioPath ?: track.localAudioPath,
            localArtworkPath = offline?.localArtworkPath ?: track.localArtworkPath,
            fileSizeBytes = offline?.fileSizeBytes ?: track.fileSizeBytes,
            downloadedAt = offline?.downloadedAt ?: track.downloadedAt,
            isFavorite = track.id in likedIds,
        )
    }

    class Factory(
        private val repository: MusicRepository,
        private val playerController: PulsePlayerController,
        private val audioFxController: AudioFxController,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MusicViewModel(repository, playerController, audioFxController) as T
        }
    }
}
