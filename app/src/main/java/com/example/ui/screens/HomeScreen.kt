package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.download.ActiveDownload
import com.example.data.model.ChartCountry
import com.example.data.model.IndianLanguageHub
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.data.repository.PresetSyncProgress
import com.example.player.PlaybackUiState
import com.example.ui.components.AlbumShelfCard
import com.example.ui.components.ArtistAvatarCard
import com.example.ui.components.ArtworkImage
import com.example.ui.components.SquareTrackCard
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.BrowseCategoryPalette
import com.example.ui.theme.QuickLikedGradientEnd
import com.example.ui.theme.QuickLikedGradientStart
import com.example.ui.theme.QuickOfflineGradientEnd
import com.example.ui.theme.QuickOfflineGradientStart
import com.example.ui.viewmodel.CountryChartUiState
import com.example.ui.viewmodel.HomeUiState

private data class QuickTileItem(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color,
    val onClick: () -> Unit,
)

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    selectedHub: IndianLanguageHub,
    selectedCountry: ChartCountry,
    countryChartUiState: CountryChartUiState,
    playlists: List<UserPlaylist>,
    presetSyncProgress: Map<String, PresetSyncProgress>,
    offlineCount: Int,
    likedCount: Int,
    playbackState: PlaybackUiState,
    activeDownloads: Map<String, ActiveDownload>,
    onSelectHub: (IndianLanguageHub) -> Unit,
    onSelectCountry: (ChartCountry) -> Unit,
    onRefreshCountryChart: () -> Unit,
    onRetry: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onPlayQuickHubMix: (IndianLanguageHub) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onDownloadAll: (List<Track>, String) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenOfflineTab: () -> Unit,
    onOpenLikedSongs: () -> Unit,
    contentBottomPadding: PaddingValues,
) {
    val quickTiles = listOf(
        QuickTileItem(
            id = "liked",
            title = if (likedCount > 0) "Liked Songs ($likedCount)" else "Liked Songs",
            icon = Icons.Filled.Favorite,
            startColor = QuickLikedGradientStart,
            endColor = QuickLikedGradientEnd,
            onClick = onOpenLikedSongs,
        ),
        QuickTileItem(
            id = "offline",
            title = if (offlineCount > 0) "Offline Vault ($offlineCount)" else "Offline Vault",
            icon = Icons.Filled.OfflinePin,
            startColor = QuickOfflineGradientStart,
            endColor = QuickOfflineGradientEnd,
            onClick = onOpenOfflineTab,
        ),
        QuickTileItem(
            id = "punjabi",
            title = "Punjabi Bangers",
            icon = Icons.Filled.Whatshot,
            startColor = BrowseCategoryPalette[1],
            endColor = BrowseCategoryPalette[1].copy(alpha = 0.72f),
            onClick = { onSelectHub(IndianLanguageHub.PUNJABI) },
        ),
        QuickTileItem(
            id = "haryanvi",
            title = "Haryanvi Bass",
            icon = Icons.Filled.GraphicEq,
            startColor = BrowseCategoryPalette[2],
            endColor = BrowseCategoryPalette[2].copy(alpha = 0.72f),
            onClick = { onSelectHub(IndianLanguageHub.HARYANVI) },
        ),
        QuickTileItem(
            id = "global",
            title = "Global Charts",
            icon = Icons.Filled.Public,
            startColor = BrowseCategoryPalette[5],
            endColor = BrowseCategoryPalette[4],
            onClick = { onSelectHub(IndianLanguageHub.GLOBAL) },
        ),
        QuickTileItem(
            id = "new_drops",
            title = "New Drops Live",
            icon = Icons.Filled.NewReleases,
            startColor = BrowseCategoryPalette[0],
            endColor = BrowseCategoryPalette[3],
            onClick = { onSelectHub(IndianLanguageHub.NEW_RELEASES) },
        ),
    )

    val showWorldwideCharts = selectedHub == IndianLanguageHub.ALL || selectedHub == IndianLanguageHub.GLOBAL

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = contentBottomPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Spotify-Style Header + Language / Global Filter Pills + Refresh Action
        item(key = "home_pills") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "P",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                LazyRow(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(IndianLanguageHub.entries, key = { it.name }) { hub ->
                        val selected = hub == selectedHub
                        Surface(
                            onClick = { onSelectHub(hub) },
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("hub_pill_${hub.name.lowercase()}"),
                        ) {
                            Text(
                                text = hub.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_catalog),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Spotify-Style 2-Column Quick-Access Grid (shown on All Hub)
        if (selectedHub == IndianLanguageHub.ALL) {
            item(key = "quick_grid") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickTiles.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { tile ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = tile.onClick)
                                        .testTag("quick_tile_${tile.id}"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxSize(),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(tile.startColor, tile.endColor)
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = tile.icon,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                        Text(
                                            text = tile.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (playlists.isNotEmpty()) {
                item(key = "home_user_playlists_header") {
                    Text(
                        text = "Your Playlists",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                item(key = "home_user_playlists_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(playlists, key = { "home_pl_${it.id}" }) { playlist ->
                            val sync = presetSyncProgress[playlist.name]
                            Surface(
                                onClick = { onOpenPlaylist(playlist.id) },
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .width(146.dp)
                                    .testTag("home_playlist_card_${playlist.id}"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    if (!playlist.coverArtworkUrl.isNullOrBlank()) {
                                        ArtworkImage(
                                            urlOrPath = playlist.coverArtworkUrl,
                                            cornerRadius = 8.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(126.dp),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(126.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                                            MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        )
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlaylistPlay,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(44.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (sync != null && sync.isSyncing) {
                                            "Syncing ${sync.syncedCount}/${sync.totalCount}…"
                                        } else {
                                            "${playlist.trackCount} songs"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sync != null && sync.isSyncing) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prominent Live Worldwide Country Charts at top when viewing Global hub
        if (selectedHub == IndianLanguageHub.GLOBAL) {
            item(key = "global_country_charts_top") {
                WorldwideCountryChartsSection(
                    selectedCountry = selectedCountry,
                    chartState = countryChartUiState,
                    playbackState = playbackState,
                    activeDownloads = activeDownloads,
                    onSelectCountry = onSelectCountry,
                    onRefreshChart = onRefreshCountryChart,
                    onPlayTracks = onPlayTracks,
                    onToggleDownload = onToggleDownload,
                    onDownloadAll = onDownloadAll,
                    onToggleFavorite = onToggleFavorite,
                    onAddToPlaylist = onAddToPlaylist,
                )
            }
        }

        when (uiState) {
            is HomeUiState.Loading -> {
                item(key = "home_loading") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Loading ${selectedHub.label} ad-free tracks…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            is HomeUiState.Error -> {
                item(key = "home_error") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(38.dp),
                            )
                            Text(
                                text = "Offline Mode Ready",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = uiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = onRetry,
                                    modifier = Modifier.testTag("home_retry_button"),
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_retry))
                                }
                                Button(
                                    onClick = onOpenOfflineTab,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier.testTag("home_go_offline_button"),
                                ) {
                                    Icon(Icons.Filled.OfflinePin, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Offline Vault")
                                }
                            }
                        }
                    }
                }
            }

            is HomeUiState.Success -> {
                val firstShelf = uiState.shelves.firstOrNull()
                val remainingShelves = uiState.shelves.drop(1)

                // Top Priority Shelf (e.g., Punjabi & Haryanvi Icons on ALL, Legends on Punjabi/Haryanvi)
                if (firstShelf != null) {
                    item(key = "shelf_header_${firstShelf.id}") {
                        ShelfHeaderRow(
                            title = firstShelf.title,
                            subtitle = firstShelf.subtitle,
                            shelfId = firstShelf.id,
                            onPlayAll = { onPlayTracks(firstShelf.tracks, 0) },
                        )
                    }
                    item(key = "shelf_row_${firstShelf.id}") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            itemsIndexed(
                                items = firstShelf.tracks.take(14),
                                key = { _, track -> "${firstShelf.id}_${track.id}" },
                            ) { index, track ->
                                SquareTrackCard(
                                    track = track,
                                    isCurrentTrack = playbackState.currentTrack?.id == track.id,
                                    isPlaying = playbackState.isPlaying,
                                    activeDownload = activeDownloads[track.id],
                                    onPlayClick = { onPlayTracks(firstShelf.tracks, index) },
                                    onDownloadClick = { onToggleDownload(track) },
                                )
                            }
                        }
                    }
                }

                // Spotlight Circular Artists Carousel right near the top!
                if (uiState.featuredArtists.isNotEmpty()) {
                    item(key = "artists_header") {
                        Text(
                            text = when (selectedHub) {
                                IndianLanguageHub.GLOBAL -> "Global Superstars"
                                IndianLanguageHub.OLD_CLASSICS -> "All-Time Indian & Global Legends"
                                IndianLanguageHub.PUNJABI -> "Punjabi Legends & Stars"
                                IndianLanguageHub.HARYANVI -> "Haryanvi Legends & Stars"
                                else -> "Spotlight Indian & Global Artists"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    item(key = "artists_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(uiState.featuredArtists, key = { it.id }) { artist ->
                                ArtistAvatarCard(
                                    artist = artist,
                                    onClick = { onOpenArtist(artist.id) },
                                )
                            }
                        }
                    }
                }

                // Live Worldwide Country Charts section on Home ALL hub
                if (showWorldwideCharts && selectedHub == IndianLanguageHub.ALL) {
                    item(key = "all_country_charts") {
                        WorldwideCountryChartsSection(
                            selectedCountry = selectedCountry,
                            chartState = countryChartUiState,
                            playbackState = playbackState,
                            activeDownloads = activeDownloads,
                            onSelectCountry = onSelectCountry,
                            onRefreshChart = onRefreshCountryChart,
                            onPlayTracks = onPlayTracks,
                            onToggleDownload = onToggleDownload,
                            onDownloadAll = onDownloadAll,
                            onToggleFavorite = onToggleFavorite,
                            onAddToPlaylist = onAddToPlaylist,
                        )
                    }
                }

                // Remaining Editorial Horizontal Shelves
                remainingShelves.forEach { shelf ->
                    item(key = "shelf_header_${shelf.id}") {
                        ShelfHeaderRow(
                            title = shelf.title,
                            subtitle = shelf.subtitle,
                            shelfId = shelf.id,
                            onPlayAll = { onPlayTracks(shelf.tracks, 0) },
                        )
                    }

                    item(key = "shelf_row_${shelf.id}") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            itemsIndexed(
                                items = shelf.tracks.take(12),
                                key = { _, track -> "${shelf.id}_${track.id}" },
                            ) { index, track ->
                                SquareTrackCard(
                                    track = track,
                                    isCurrentTrack = playbackState.currentTrack?.id == track.id,
                                    isPlaying = playbackState.isPlaying,
                                    activeDownload = activeDownloads[track.id],
                                    onPlayClick = { onPlayTracks(shelf.tracks, index) },
                                    onDownloadClick = { onToggleDownload(track) },
                                )
                            }
                        }
                    }
                }

                // Featured Albums Carousel
                if (uiState.featuredAlbums.isNotEmpty()) {
                    item(key = "albums_header") {
                        Text(
                            text = "Featured Albums",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    item(key = "albums_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(uiState.featuredAlbums, key = { it.id }) { album ->
                                AlbumShelfCard(
                                    album = album,
                                    onClick = { onOpenAlbum(album.id) },
                                )
                            }
                        }
                    }
                }

                // Ranked Full Tracklist for Focused Hubs (Punjabi, Haryanvi, Hindi, New Drops, etc.)
                if (selectedHub != IndianLanguageHub.ALL && selectedHub != IndianLanguageHub.GLOBAL && uiState.shelves.isNotEmpty()) {
                    val primaryTracks = uiState.shelves.first().tracks
                    item(key = "focused_list_title") {
                        Text(
                            text = "Top ${selectedHub.shortLabel} Chart",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    itemsIndexed(primaryTracks, key = { _, t -> "chart_${t.id}" }) { index, track ->
                        TrackRowItem(
                            track = track,
                            rankNumber = index + 1,
                            isCurrentTrack = playbackState.currentTrack?.id == track.id,
                            isPlaying = playbackState.isPlaying,
                            activeDownload = activeDownloads[track.id],
                            onPlayClick = { onPlayTracks(primaryTracks, index) },
                            onDownloadClick = { onToggleDownload(track) },
                            onFavoriteClick = { onToggleFavorite(track) },
                            onAddToPlaylistClick = { onAddToPlaylist(track) },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelfHeaderRow(
    title: String,
    subtitle: String,
    shelfId: String,
    onPlayAll: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        TextButton(
            onClick = onPlayAll,
            modifier = Modifier.testTag("shelf_play_all_$shelfId"),
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.action_play_all),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun WorldwideCountryChartsSection(
    selectedCountry: ChartCountry,
    chartState: CountryChartUiState,
    playbackState: PlaybackUiState,
    activeDownloads: Map<String, ActiveDownload>,
    onSelectCountry: (ChartCountry) -> Unit,
    onRefreshChart: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onDownloadAll: (List<Track>, String) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("worldwide_charts_section"),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Live Worldwide Charts",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = "${selectedCountry.displayName} Top Songs • ${ChartCountry.entries.size} countries • Auto-updated daily",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (chartState is CountryChartUiState.Success && chartState.tracks.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onDownloadAll(chartState.tracks, "${selectedCountry.displayName} Chart") },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("country_chart_download_all"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DownloadForOffline,
                                contentDescription = stringResource(R.string.action_download_all),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { onPlayTracks(chartState.tracks, 0) },
                            modifier = Modifier.testTag("country_chart_play_all"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.action_play_chart),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            // Horizontal Country Selector Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ChartCountry.entries, key = { it.name }) { country ->
                    val selected = country == selectedCountry
                    Surface(
                        onClick = { onSelectCountry(country) },
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("country_pill_${country.code}"),
                    ) {
                        Text(
                            text = "${country.tagCode} • ${country.displayName}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            when (chartState) {
                is CountryChartUiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Syncing live ${selectedCountry.displayName} chart…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is CountryChartUiState.Error -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = chartState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onRefreshChart,
                            modifier = Modifier.testTag("country_chart_retry"),
                        ) {
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                }

                is CountryChartUiState.Success -> {
                    val displayed = chartState.tracks.take(8)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        displayed.forEachIndexed { index, track ->
                            TrackRowItem(
                                track = track,
                                rankNumber = index + 1,
                                isCurrentTrack = playbackState.currentTrack?.id == track.id,
                                isPlaying = playbackState.isPlaying,
                                activeDownload = activeDownloads[track.id],
                                onPlayClick = { onPlayTracks(chartState.tracks, index) },
                                onDownloadClick = { onToggleDownload(track) },
                                onFavoriteClick = { onToggleFavorite(track) },
                                onAddToPlaylistClick = { onAddToPlaylist(track) },
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
