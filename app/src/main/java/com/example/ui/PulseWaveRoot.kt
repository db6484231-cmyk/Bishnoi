package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ui.components.AddToPlaylistBottomSheet
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.NowPlayingOverlay
import com.example.ui.components.PlaybackSpeedBottomSheet
import com.example.ui.components.PlaylistImportAndSyncSheet
import com.example.ui.components.QueueBottomSheet
import com.example.ui.components.SleepTimerBottomSheet
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.viewmodel.LibraryTab
import com.example.ui.viewmodel.MusicViewModel

object PulseRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_SEARCH = "search"
    const val ROUTE_DOWNLOADS = "downloads"
    const val ROUTE_LIBRARY = "library"
    const val ROUTE_ARTIST = "artist/{artistId}"
    const val ROUTE_ALBUM = "album/{albumId}"
    const val ROUTE_PLAYLIST = "playlist/{playlistId}"

    fun artistRoute(artistId: String) = "artist/$artistId"
    fun albumRoute(albumId: String) = "album/$albumId"
    fun playlistRoute(playlistId: Long) = "playlist/$playlistId"
}

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val PrimaryDestinations = listOf(
    NavDestinationItem(
        route = PulseRoutes.ROUTE_HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
    ),
    NavDestinationItem(
        route = PulseRoutes.ROUTE_SEARCH,
        labelRes = R.string.nav_search,
        selectedIcon = Icons.Filled.Search,
        unselectedIcon = Icons.Outlined.Search,
    ),
    NavDestinationItem(
        route = PulseRoutes.ROUTE_DOWNLOADS,
        labelRes = R.string.nav_downloads,
        selectedIcon = Icons.Filled.DownloadForOffline,
        unselectedIcon = Icons.Outlined.DownloadForOffline,
    ),
    NavDestinationItem(
        route = PulseRoutes.ROUTE_LIBRARY,
        labelRes = R.string.nav_library,
        selectedIcon = Icons.Filled.LibraryMusic,
        unselectedIcon = Icons.Outlined.LibraryMusic,
    ),
)

@Composable
fun PulseWaveRoot(
    viewModel: MusicViewModel,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: PulseRoutes.ROUTE_HOME

    val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
    val selectedHub by viewModel.selectedHub.collectAsStateWithLifecycle()
    val selectedCountry by viewModel.selectedCountry.collectAsStateWithLifecycle()
    val countryChartState by viewModel.countryChartUiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedSearchTab by viewModel.selectedSearchTab.collectAsStateWithLifecycle()
    val searchState by viewModel.searchUiState.collectAsStateWithLifecycle()
    val isLoadingMoreSearch by viewModel.isLoadingMoreSearch.collectAsStateWithLifecycle()
    val artistDetailState by viewModel.artistDetailUiState.collectAsStateWithLifecycle()
    val albumDetailState by viewModel.albumDetailUiState.collectAsStateWithLifecycle()
    val offlineTracks by viewModel.offlineTracks.collectAsStateWithLifecycle()
    val likedTracks by viewModel.likedTracks.collectAsStateWithLifecycle()
    val recentTracks by viewModel.recentTracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val presetSyncProgress by viewModel.presetSyncProgress.collectAsStateWithLifecycle()
    val selectedLibraryTab by viewModel.selectedLibraryTab.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val downloadErrors by viewModel.downloadErrors.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val audioEffectsState by viewModel.audioEffectsState.collectAsStateWithLifecycle()

    val isNowPlayingExpanded by viewModel.isNowPlayingExpanded.collectAsStateWithLifecycle()
    val isQueueSheetOpen by viewModel.isQueueSheetOpen.collectAsStateWithLifecycle()
    val isEqualizerSheetOpen by viewModel.isEqualizerSheetOpen.collectAsStateWithLifecycle()
    val isSleepTimerSheetOpen by viewModel.isSleepTimerSheetOpen.collectAsStateWithLifecycle()
    val isSpeedSheetOpen by viewModel.isSpeedSheetOpen.collectAsStateWithLifecycle()
    val trackForPlaylistSheet by viewModel.trackForPlaylistSheet.collectAsStateWithLifecycle()
    val isCreatePlaylistDialogOpen by viewModel.isCreatePlaylistDialogOpen.collectAsStateWithLifecycle()
    val isPlaylistImportSheetOpen by viewModel.isPlaylistImportSheetOpen.collectAsStateWithLifecycle()
    val remoteFeedSource by viewModel.remoteFeedSource.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    LaunchedEffect(playbackState.playbackError) {
        val err = playbackState.playbackError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(err)
        viewModel.clearPlaybackError()
    }

    LaunchedEffect(downloadErrors) {
        val latestError = downloadErrors.values.lastOrNull() ?: return@LaunchedEffect
        snackbarHostState.showSnackbar("Download failed: $latestError")
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openArtist(artistId: String) {
        viewModel.loadArtistDetail(artistId)
        navController.navigate(PulseRoutes.artistRoute(artistId))
    }

    fun openAlbum(albumId: String) {
        viewModel.loadAlbumDetail(albumId)
        navController.navigate(PulseRoutes.albumRoute(albumId))
    }

    fun openPlaylist(playlistId: Long) {
        navController.navigate(PulseRoutes.playlistRoute(playlistId))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 680.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .navigationBarsPadding(),
                    ) {
                        PrimaryDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        offlineBadgeCount = if (dest.route == PulseRoutes.ROUTE_DOWNLOADS) {
                                            activeDownloads.size.takeIf { it > 0 } ?: offlineTracks.size
                                        } else {
                                            0
                                        },
                                        isActivelyDownloading = dest.route == PulseRoutes.ROUTE_DOWNLOADS && activeDownloads.isNotEmpty(),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color.White,
                                    indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_rail_${dest.route}"),
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                        ) {
                            AnimatedVisibility(
                                visible = playbackState.currentTrack != null,
                                enter = slideInVertically { it } + fadeIn(),
                                exit = slideOutVertically { it } + fadeOut(),
                            ) {
                                MiniPlayerBar(
                                    playbackState = playbackState,
                                    onExpand = { viewModel.setNowPlayingExpanded(true) },
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onSkipNext = viewModel::skipNext,
                                    modifier = if (useNavigationRail) {
                                        Modifier.navigationBarsPadding()
                                    } else {
                                        Modifier
                                    },
                                )
                            }

                            if (!useNavigationRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    tonalElevation = 0.dp,
                                    windowInsets = WindowInsets.navigationBars,
                                ) {
                                    PrimaryDestinations.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(dest.route) },
                                            icon = {
                                                DestinationIcon(
                                                    dest = dest,
                                                    selected = selected,
                                                    offlineBadgeCount = if (dest.route == PulseRoutes.ROUTE_DOWNLOADS) {
                                                        activeDownloads.size.takeIf { it > 0 } ?: offlineTracks.size
                                                    } else {
                                                        0
                                                    },
                                                    isActivelyDownloading = dest.route == PulseRoutes.ROUTE_DOWNLOADS && activeDownloads.isNotEmpty(),
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(dest.labelRes),
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = Color.White,
                                                selectedTextColor = Color.White,
                                                indicatorColor = Color.Transparent,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                            modifier = Modifier.testTag("nav_tab_${dest.route}"),
                                        )
                                    }
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding()),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val contentModifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 960.dp)
                        val bottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())

                        NavHost(
                            navController = navController,
                            startDestination = PulseRoutes.ROUTE_HOME,
                            modifier = contentModifier,
                        ) {
                            composable(PulseRoutes.ROUTE_HOME) {
                                HomeScreen(
                                    uiState = homeState,
                                    selectedHub = selectedHub,
                                    selectedCountry = selectedCountry,
                                    countryChartUiState = countryChartState,
                                    playlists = playlists,
                                    presetSyncProgress = presetSyncProgress,
                                    offlineCount = offlineTracks.size,
                                    likedCount = likedTracks.size,
                                    playbackState = playbackState,
                                    activeDownloads = activeDownloads,
                                    onSelectHub = viewModel::selectLanguageHub,
                                    onSelectCountry = viewModel::selectCountry,
                                    onRefreshCountryChart = viewModel::refreshCountryChart,
                                    onRetry = viewModel::refreshCurrentHub,
                                    onPlayTracks = viewModel::playFromList,
                                    onPlayQuickHubMix = viewModel::playQuickHubMix,
                                    onToggleDownload = viewModel::toggleDownload,
                                    onDownloadAll = viewModel::downloadTracksBatch,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onAddToPlaylist = viewModel::openAddToPlaylistSheet,
                                    onOpenArtist = ::openArtist,
                                    onOpenAlbum = ::openAlbum,
                                    onOpenPlaylist = ::openPlaylist,
                                    onOpenOfflineTab = { navigateToTab(PulseRoutes.ROUTE_DOWNLOADS) },
                                    onOpenLikedSongs = {
                                        viewModel.selectLibraryTab(LibraryTab.FAVORITES)
                                        navigateToTab(PulseRoutes.ROUTE_LIBRARY)
                                    },
                                    contentBottomPadding = bottomPadding,
                                )
                            }

                            composable(PulseRoutes.ROUTE_SEARCH) {
                                SearchScreen(
                                    query = searchQuery,
                                    uiState = searchState,
                                    selectedTab = selectedSearchTab,
                                    categories = viewModel.browseCategories,
                                    eras = viewModel.browseEras,
                                    spotlightArtists = viewModel.spotlightArtistChips,
                                    isLoadingMore = isLoadingMoreSearch,
                                    playbackState = playbackState,
                                    activeDownloads = activeDownloads,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onSubmitSearch = viewModel::submitSearch,
                                    onSelectTab = viewModel::selectSearchTab,
                                    onLoadMore = viewModel::loadMoreSearchResults,
                                    onPlayTracks = viewModel::playFromList,
                                    onToggleDownload = viewModel::toggleDownload,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onAddToPlaylist = viewModel::openAddToPlaylistSheet,
                                    onOpenArtist = ::openArtist,
                                    onOpenAlbum = ::openAlbum,
                                    contentBottomPadding = bottomPadding,
                                )
                            }

                            composable(PulseRoutes.ROUTE_DOWNLOADS) {
                                DownloadsScreen(
                                    offlineTracks = offlineTracks,
                                    activeDownloads = activeDownloads,
                                    playbackState = playbackState,
                                    onPlayOfflineAll = viewModel::playOfflineAll,
                                    onPlayTrackAt = viewModel::playFromList,
                                    onCancelDownload = { trackId ->
                                        activeDownloads[trackId]?.track?.let { viewModel.toggleDownload(it) }
                                    },
                                    onRemoveDownload = viewModel::removeOfflineTrack,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onExploreClick = { navigateToTab(PulseRoutes.ROUTE_HOME) },
                                    contentBottomPadding = bottomPadding,
                                )
                            }

                            composable(PulseRoutes.ROUTE_LIBRARY) {
                                LibraryScreen(
                                    selectedTab = selectedLibraryTab,
                                    playlists = playlists,
                                    presetSyncProgress = presetSyncProgress,
                                    likedTracks = likedTracks,
                                    recentTracks = recentTracks,
                                    offlineCount = offlineTracks.size,
                                    playbackState = playbackState,
                                    activeDownloads = activeDownloads,
                                    onSelectTab = viewModel::selectLibraryTab,
                                    onCreatePlaylistClick = { viewModel.setCreatePlaylistDialogOpen(true) },
                                    onImportSyncClick = { viewModel.setPlaylistImportSheetOpen(true) },
                                    onOpenPlaylist = ::openPlaylist,
                                    onOpenOfflineTab = { navigateToTab(PulseRoutes.ROUTE_DOWNLOADS) },
                                    onPlayTracks = viewModel::playFromList,
                                    onToggleDownload = viewModel::toggleDownload,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onAddToPlaylist = viewModel::openAddToPlaylistSheet,
                                    onDownloadAllFavorites = {
                                        viewModel.downloadTracksBatch(likedTracks, "Liked Songs")
                                    },
                                    contentBottomPadding = bottomPadding,
                                )
                            }

                            composable(
                                route = PulseRoutes.ROUTE_ARTIST,
                                arguments = listOf(navArgument("artistId") { type = NavType.StringType }),
                            ) { entry ->
                                val artistId = entry.arguments?.getString("artistId").orEmpty()
                                ArtistDetailScreen(
                                    uiState = artistDetailState,
                                    playbackState = playbackState,
                                    activeDownloads = activeDownloads,
                                    onBack = { navController.popBackStack() },
                                    onRetry = { viewModel.loadArtistDetail(artistId) },
                                    onPlayTracks = viewModel::playFromList,
                                    onDownloadAll = viewModel::downloadTracksBatch,
                                    onToggleDownload = viewModel::toggleDownload,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onAddToPlaylist = viewModel::openAddToPlaylistSheet,
                                    onOpenAlbum = ::openAlbum,
                                    contentBottomPadding = bottomPadding,
                                )
                            }

                            composable(
                                route = PulseRoutes.ROUTE_ALBUM,
                                arguments = listOf(navArgument("albumId") { type = NavType.StringType }),
                            ) { entry ->
                                val albumId = entry.arguments?.getString("albumId").orEmpty()
                                AlbumDetailScreen(
                                    uiState = albumDetailState,
                                    playbackState = playbackState,
                                    activeDownloads = activeDownloads,
                                    onBack = { navController.popBackStack() },
                                    onRetry = { viewModel.loadAlbumDetail(albumId) },
                                    onPlayTracks = viewModel::playFromList,
                                    onDownloadAll = viewModel::downloadTracksBatch,
                                    onToggleDownload = viewModel::toggleDownload,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onAddToPlaylist = viewModel::openAddToPlaylistSheet,
                                    onOpenArtist = ::openArtist,
                                    contentBottomPadding = bottomPadding,
                                )
                            }

                            composable(
                                route = PulseRoutes.ROUTE_PLAYLIST,
                                arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
                            ) { entry ->
                                val playlistId = entry.arguments?.getLong("playlistId") ?: 0L
                                val playlistData by remember(playlistId) {
                                    viewModel.observePlaylistDetail(playlistId)
                                }.collectAsStateWithLifecycle(initialValue = null)

                                PlaylistDetailScreen(
                                    data = playlistData,
                                    syncProgress = playlistData?.playlist?.name?.let { presetSyncProgress[it] },
                                    playbackState = playbackState,
                                    activeDownloads = activeDownloads,
                                    onBack = { navController.popBackStack() },
                                    onResyncPlaylist = viewModel::resyncPresetPlaylist,
                                    onPlayTracks = viewModel::playFromList,
                                    onDownloadAll = viewModel::downloadTracksBatch,
                                    onToggleDownload = viewModel::toggleDownload,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onRemoveTrack = viewModel::removeTrackFromPlaylist,
                                    onDeletePlaylist = viewModel::deletePlaylist,
                                    contentBottomPadding = bottomPadding,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Now Playing Overlay
        AnimatedVisibility(
            visible = isNowPlayingExpanded && playbackState.currentTrack != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            val activeTrackDownload = playbackState.currentTrack?.let { activeDownloads[it.id] }
            NowPlayingOverlay(
                playbackState = playbackState,
                audioEffectsState = audioEffectsState,
                activeDownload = activeTrackDownload,
                onCollapse = { viewModel.setNowPlayingExpanded(false) },
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeekTo = viewModel::seekTo,
                onSkipNext = viewModel::skipNext,
                onSkipPrevious = viewModel::skipPrevious,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onToggleFavorite = viewModel::toggleFavorite,
                onToggleDownload = viewModel::toggleDownload,
                onAddToPlaylist = viewModel::openAddToPlaylistSheet,
                onOpenEqualizer = { viewModel.setEqualizerSheetOpen(true) },
                onOpenSleepTimer = { viewModel.setSleepTimerSheetOpen(true) },
                onOpenSpeed = { viewModel.setSpeedSheetOpen(true) },
                onOpenQueue = { viewModel.setQueueSheetOpen(true) },
                onOpenArtist = ::openArtist,
                onOpenAlbum = ::openAlbum,
            )
        }

        // Pro Audio & Playlist Sheets
        if (isQueueSheetOpen) {
            QueueBottomSheet(
                playbackState = playbackState,
                onDismiss = { viewModel.setQueueSheetOpen(false) },
                onSelectIndex = { index ->
                    viewModel.playQueueIndex(index)
                    viewModel.setQueueSheetOpen(false)
                },
            )
        }

        if (isEqualizerSheetOpen) {
            EqualizerBottomSheet(
                state = audioEffectsState,
                onDismiss = { viewModel.setEqualizerSheetOpen(false) },
                onToggleEnabled = viewModel::setEqualizerEnabled,
                onSelectPreset = viewModel::selectEqualizerPreset,
                onBandLevelChange = viewModel::setEqualizerBandLevel,
                onBassBoostChange = viewModel::setBassBoostStrength,
            )
        }

        if (isSleepTimerSheetOpen) {
            SleepTimerBottomSheet(
                sleepTimerState = playbackState.sleepTimerState,
                onDismiss = { viewModel.setSleepTimerSheetOpen(false) },
                onSelectMinutes = viewModel::setSleepTimerMinutes,
                onSelectEndOfTrack = viewModel::setSleepTimerEndOfTrack,
                onCancelTimer = viewModel::cancelSleepTimer,
            )
        }

        if (isSpeedSheetOpen) {
            PlaybackSpeedBottomSheet(
                currentSpeed = playbackState.playbackSpeed,
                speedOptions = viewModel.speedOptions,
                onDismiss = { viewModel.setSpeedSheetOpen(false) },
                onSelectSpeed = viewModel::setPlaybackSpeed,
            )
        }

        trackForPlaylistSheet?.let { track ->
            AddToPlaylistBottomSheet(
                track = track,
                playlists = playlists,
                onDismiss = viewModel::dismissAddToPlaylistSheet,
                onSelectPlaylist = { playlist -> viewModel.addTrackToPlaylist(playlist, track) },
                onCreatePlaylistWithTrack = { name, desc ->
                    viewModel.createPlaylist(name, desc, initialTrack = track)
                },
            )
        }

        if (isCreatePlaylistDialogOpen) {
            CreatePlaylistDialog(
                onDismiss = { viewModel.setCreatePlaylistDialogOpen(false) },
                onConfirm = { name, desc ->
                    viewModel.createPlaylist(name, desc)
                    viewModel.setCreatePlaylistDialogOpen(false)
                },
            )
        }

        if (isPlaylistImportSheetOpen) {
            PlaylistImportAndSyncSheet(
                currentRemoteFeed = remoteFeedSource,
                onDismiss = { viewModel.setPlaylistImportSheetOpen(false) },
                onImportPastedSongs = viewModel::importPastedPlaylist,
                onSaveAndSyncRemoteFeed = viewModel::saveAndSyncRemoteFeed,
            )
        }
    }
}

@Composable
private fun DestinationIcon(
    dest: NavDestinationItem,
    selected: Boolean,
    offlineBadgeCount: Int,
    isActivelyDownloading: Boolean,
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (offlineBadgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = if (isActivelyDownloading) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Text(text = offlineBadgeCount.toString())
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = stringResource(dest.labelRes),
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(dest.labelRes),
        )
    }
}
