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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.download.ActiveDownload
import com.example.data.model.Track
import com.example.data.model.UserPlaylist
import com.example.data.repository.PresetSyncProgress
import com.example.player.PlaybackUiState
import com.example.ui.components.ArtworkImage
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.QuickLikedGradientEnd
import com.example.ui.theme.QuickLikedGradientStart
import com.example.ui.theme.QuickOfflineGradientEnd
import com.example.ui.theme.QuickOfflineGradientStart
import com.example.ui.viewmodel.LibraryTab

@Composable
fun LibraryScreen(
    selectedTab: LibraryTab,
    playlists: List<UserPlaylist>,
    presetSyncProgress: Map<String, PresetSyncProgress>,
    likedTracks: List<Track>,
    recentTracks: List<Track>,
    offlineCount: Int,
    playbackState: PlaybackUiState,
    activeDownloads: Map<String, ActiveDownload>,
    onSelectTab: (LibraryTab) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onImportSyncClick: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenOfflineTab: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onDownloadAllFavorites: () -> Unit,
    contentBottomPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("library_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = contentBottomPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "library_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.nav_library),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onImportSyncClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("library_import_sync_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudSync,
                            contentDescription = "Import song list or live sync playlists",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    IconButton(
                        onClick = onCreatePlaylistClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("library_create_playlist_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.create_playlist_title),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }

        // Spotify-Style Library Filter Pills
        item(key = "library_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LibraryTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    Surface(
                        onClick = { onSelectTab(tab) },
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}"),
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            LibraryTab.PLAYLISTS -> {
                // Pinned Smart Playlists (Liked Songs & Offline Vault)
                item(key = "pinned_liked") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTab(LibraryTab.FAVORITES) }
                            .padding(vertical = 6.dp)
                            .testTag("library_pinned_liked"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.linearGradient(listOf(QuickLikedGradientStart, QuickLikedGradientEnd))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Liked Songs",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Playlist • ${likedTracks.size} songs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                item(key = "pinned_offline") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenOfflineTab)
                            .padding(vertical = 6.dp)
                            .testTag("library_pinned_offline"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.linearGradient(listOf(QuickOfflineGradientStart, QuickOfflineGradientEnd))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.OfflinePin, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "In-App Offline Vault",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Downloaded • $offlineCount songs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                if (playlists.isEmpty()) {
                    item(key = "playlists_empty_cta") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlaylistPlay,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp),
                                )
                                Text(
                                    text = "Create Your First Playlist",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Build custom Punjabi gym mixes, Haryanvi drive playlists, or Bollywood favorites.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Button(
                                    onClick = onCreatePlaylistClick,
                                    shape = RoundedCornerShape(24.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier.testTag("library_empty_create_playlist"),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("New Playlist")
                                }
                            }
                        }
                    }
                } else {
                    items(playlists, key = { "pl_${it.id}" }) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenPlaylist(playlist.id) }
                                .padding(vertical = 6.dp)
                                .testTag("library_playlist_${playlist.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!playlist.coverArtworkUrl.isNullOrBlank()) {
                                ArtworkImage(
                                    urlOrPath = playlist.coverArtworkUrl,
                                    cornerRadius = 8.dp,
                                    modifier = Modifier.size(60.dp),
                                )
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.size(60.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.PlaylistPlay,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val sync = presetSyncProgress[playlist.name]
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (sync != null && sync.isSyncing) {
                                        "Syncing tracks (${sync.syncedCount}/${sync.totalCount})…"
                                    } else {
                                        "Playlist • ${playlist.trackCount} track(s)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (sync != null && sync.isSyncing) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            LibraryTab.FAVORITES -> {
                if (likedTracks.any { !it.isDownloaded }) {
                    item(key = "download_all_favorites") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "Download Liked Songs", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Save ${likedTracks.count { !it.isDownloaded }} song(s) privately inside app",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Button(
                                    onClick = onDownloadAllFavorites,
                                    shape = RoundedCornerShape(20.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier.testTag("library_download_all_favorites"),
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save")
                                }
                            }
                        }
                    }
                }
                if (likedTracks.isEmpty()) {
                    item {
                        EmptyLibraryNotice(
                            icon = Icons.Filled.FavoriteBorder,
                            title = "No Liked Songs Yet",
                            subtitle = "Tap the heart icon while playing any song to save it here.",
                        )
                    }
                } else {
                    itemsIndexed(likedTracks, key = { _, t -> "fav_${t.id}" }) { index, track ->
                        TrackRowItem(
                            track = track,
                            isCurrentTrack = playbackState.currentTrack?.id == track.id,
                            isPlaying = playbackState.isPlaying,
                            activeDownload = activeDownloads[track.id],
                            onPlayClick = { onPlayTracks(likedTracks, index) },
                            onDownloadClick = { onToggleDownload(track) },
                            onFavoriteClick = { onToggleFavorite(track) },
                            onAddToPlaylistClick = { onAddToPlaylist(track) },
                        )
                    }
                }
            }

            LibraryTab.RECENT -> {
                if (recentTracks.isEmpty()) {
                    item {
                        EmptyLibraryNotice(
                            icon = Icons.Filled.History,
                            title = "No Listening History",
                            subtitle = "Tracks you play online or offline will appear here.",
                        )
                    }
                } else {
                    itemsIndexed(recentTracks, key = { _, t -> "rec_${t.id}" }) { index, track ->
                        TrackRowItem(
                            track = track,
                            isCurrentTrack = playbackState.currentTrack?.id == track.id,
                            isPlaying = playbackState.isPlaying,
                            activeDownload = activeDownloads[track.id],
                            onPlayClick = { onPlayTracks(recentTracks, index) },
                            onDownloadClick = { onToggleDownload(track) },
                            onFavoriteClick = { onToggleFavorite(track) },
                            onAddToPlaylistClick = { onAddToPlaylist(track) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryNotice(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
