package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.download.ActiveDownload
import com.example.data.model.MusicFormatters
import com.example.data.model.PlaylistWithTracks
import com.example.data.model.PresetPlaylistsCatalog
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.data.repository.PresetSyncProgress
import com.example.player.PlaybackUiState
import com.example.ui.components.AlbumShelfCard
import com.example.ui.components.ArtworkImage
import com.example.ui.components.TrackRowItem
import com.example.ui.viewmodel.AlbumDetailUiState
import com.example.ui.viewmodel.ArtistDetailUiState

@Composable
fun ArtistDetailScreen(
    uiState: ArtistDetailUiState,
    playbackState: PlaybackUiState,
    activeDownloads: Map<String, ActiveDownload>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onDownloadAll: (List<Track>, String) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenAlbum: (String) -> Unit,
    contentBottomPadding: PaddingValues,
) {
    when (uiState) {
        is ArtistDetailUiState.Loading -> DetailLoadingView(onBack)
        is ArtistDetailUiState.Error -> DetailErrorView(uiState.message, onBack, onRetry)
        is ArtistDetailUiState.Success -> {
            val artist = uiState.artist
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("artist_detail_screen"),
                contentPadding = PaddingValues(bottom = contentBottomPadding.calculateBottomPadding() + 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "artist_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                        MaterialTheme.colorScheme.background,
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start,
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("artist_back_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.cd_back),
                                    )
                                }
                            }

                            ArtworkImage(
                                urlOrPath = artist.artworkUrl,
                                isCircular = true,
                                modifier = Modifier.size(164.dp),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val meta = buildList {
                                add(artist.role)
                                if (artist.followerCount > 0L) {
                                    add("${MusicFormatters.formatPlayCount(artist.followerCount)} listeners")
                                }
                                if (artist.topSongs.isNotEmpty()) {
                                    add("${artist.topSongs.size} popular songs")
                                }
                            }.joinToString(" • ")
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            DetailActionBar(
                                canPlay = artist.topSongs.isNotEmpty(),
                                onPlay = { onPlayTracks(artist.topSongs, 0) },
                                onShuffle = { onPlayTracks(artist.topSongs.shuffled(), 0) },
                                onDownloadAll = { onDownloadAll(artist.topSongs, artist.name) },
                            )
                        }
                    }
                }

                if (artist.topSongs.isNotEmpty()) {
                    item(key = "artist_popular_title") {
                        Text(
                            text = "Popular",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    itemsIndexed(artist.topSongs, key = { _, t -> "art_s_${t.id}" }) { index, track ->
                        TrackRowItem(
                            track = track,
                            rankNumber = index + 1,
                            isCurrentTrack = playbackState.currentTrack?.id == track.id,
                            isPlaying = playbackState.isPlaying,
                            activeDownload = activeDownloads[track.id],
                            onPlayClick = { onPlayTracks(artist.topSongs, index) },
                            onDownloadClick = { onToggleDownload(track) },
                            onFavoriteClick = { onToggleFavorite(track) },
                            onAddToPlaylistClick = { onAddToPlaylist(track) },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                }

                if (artist.topAlbums.isNotEmpty()) {
                    item(key = "artist_albums_title") {
                        Text(
                            text = "Albums & Releases",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                    item(key = "artist_albums_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(artist.topAlbums, key = { it.id }) { album ->
                                AlbumShelfCard(
                                    album = album,
                                    onClick = { onOpenAlbum(album.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumDetailScreen(
    uiState: AlbumDetailUiState,
    playbackState: PlaybackUiState,
    activeDownloads: Map<String, ActiveDownload>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onDownloadAll: (List<Track>, String) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    contentBottomPadding: PaddingValues,
) {
    when (uiState) {
        is AlbumDetailUiState.Loading -> DetailLoadingView(onBack)
        is AlbumDetailUiState.Error -> DetailErrorView(uiState.message, onBack, onRetry)
        is AlbumDetailUiState.Success -> {
            val album = uiState.album
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("album_detail_screen"),
                contentPadding = PaddingValues(bottom = contentBottomPadding.calculateBottomPadding() + 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "album_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                                        MaterialTheme.colorScheme.background,
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start,
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("album_back_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.cd_back),
                                    )
                                }
                            }

                            ArtworkImage(
                                urlOrPath = album.artworkUrl,
                                cornerRadius = 12.dp,
                                modifier = Modifier.size(204.dp),
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = album.artistName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (album.artistId != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = album.artistId != null) {
                                        album.artistId?.let(onOpenArtist)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                            val sub = listOfNotNull(
                                "Album",
                                album.year,
                                album.language,
                                "${album.songs.size} songs",
                            ).joinToString(" • ")
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            DetailActionBar(
                                canPlay = album.songs.isNotEmpty(),
                                onPlay = { onPlayTracks(album.songs, 0) },
                                onShuffle = { onPlayTracks(album.songs.shuffled(), 0) },
                                onDownloadAll = { onDownloadAll(album.songs, album.name) },
                            )
                        }
                    }
                }

                itemsIndexed(album.songs, key = { _, t -> "alb_s_${t.id}" }) { index, track ->
                    TrackRowItem(
                        track = track,
                        rankNumber = index + 1,
                        isCurrentTrack = playbackState.currentTrack?.id == track.id,
                        isPlaying = playbackState.isPlaying,
                        activeDownload = activeDownloads[track.id],
                        onPlayClick = { onPlayTracks(album.songs, index) },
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

@Composable
fun PlaylistDetailScreen(
    data: PlaylistWithTracks?,
    syncProgress: PresetSyncProgress?,
    playbackState: PlaybackUiState,
    activeDownloads: Map<String, ActiveDownload>,
    onBack: () -> Unit,
    onResyncPlaylist: (String) -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onDownloadAll: (List<Track>, String) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onRemoveTrack: (Long, Track) -> Unit,
    onDeletePlaylist: (UserPlaylist) -> Unit,
    contentBottomPadding: PaddingValues,
) {
    if (data == null) {
        DetailLoadingView(onBack)
        return
    }
    val playlist = data.playlist
    val tracks = data.tracks
    val isPresetPlaylist = PresetPlaylistsCatalog.findByName(playlist.name) != null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("playlist_detail_screen"),
        contentPadding = PaddingValues(bottom = contentBottomPadding.calculateBottomPadding() + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "playlist_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                MaterialTheme.colorScheme.background,
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("playlist_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isPresetPlaylist) {
                                IconButton(
                                    onClick = { onResyncPlaylist(playlist.name) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("playlist_sync_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Sync playlist songs",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    onDeletePlaylist(playlist)
                                    onBack()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("playlist_delete_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete playlist",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    if (!playlist.coverArtworkUrl.isNullOrBlank()) {
                        ArtworkImage(
                            urlOrPath = playlist.coverArtworkUrl,
                            cornerRadius = 12.dp,
                            modifier = Modifier.size(180.dp),
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(180.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PlaylistPlay,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(72.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (playlist.description.isNotBlank()) {
                        Text(
                            text = playlist.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (syncProgress != null && syncProgress.isSyncing) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Syncing songs (${syncProgress.syncedCount}/${syncProgress.totalCount})…",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else {
                        Text(
                            text = "${tracks.size} track(s) • Saved in PulseWave",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    DetailActionBar(
                        canPlay = tracks.isNotEmpty(),
                        onPlay = { onPlayTracks(tracks, 0) },
                        onShuffle = { onPlayTracks(tracks.shuffled(), 0) },
                        onDownloadAll = { onDownloadAll(tracks, playlist.name) },
                    )
                }
            }
        }

        if (tracks.isEmpty()) {
            item(key = "playlist_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No songs in this playlist yet. Tap the playlist icon on any track to add songs here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            itemsIndexed(tracks, key = { _, t -> "pl_t_${t.id}" }) { index, track ->
                TrackRowItem(
                    track = track,
                    rankNumber = index + 1,
                    isCurrentTrack = playbackState.currentTrack?.id == track.id,
                    isPlaying = playbackState.isPlaying,
                    activeDownload = activeDownloads[track.id],
                    onPlayClick = { onPlayTracks(tracks, index) },
                    onDownloadClick = { onToggleDownload(track) },
                    onFavoriteClick = { onToggleFavorite(track) },
                    onRemoveFromPlaylistClick = { onRemoveTrack(playlist.id, track) },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun DetailActionBar(
    canPlay: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onDownloadAll: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onDownloadAll,
                enabled = canPlay,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.testTag("detail_download_all"),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_download_all))
            }

            IconButton(
                onClick = onShuffle,
                enabled = canPlay,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("detail_shuffle"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = stringResource(R.string.cd_shuffle),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Surface(
            onClick = onPlay,
            enabled = canPlay,
            color = MaterialTheme.colorScheme.primary,
            shape = CircleShape,
            modifier = Modifier
                .size(56.dp)
                .testTag("detail_play_all"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}

@Composable
private fun DetailLoadingView(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .padding(8.dp)
                .minimumInteractiveComponentSize(),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
        }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun DetailErrorView(message: String, onBack: () -> Unit, onRetry: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .padding(8.dp)
                .minimumInteractiveComponentSize(),
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(text = message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(onClick = onRetry) {
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}
