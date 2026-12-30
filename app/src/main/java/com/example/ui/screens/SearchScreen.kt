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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.download.ActiveDownload
import com.example.data.model.Track
import com.example.player.PlaybackUiState
import com.example.ui.components.ArtworkImage
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.BrowseCategoryPalette
import com.example.ui.viewmodel.BrowseCategory
import com.example.ui.viewmodel.SearchResultTab
import com.example.ui.viewmodel.SearchUiState

@Composable
fun SearchScreen(
    query: String,
    uiState: SearchUiState,
    selectedTab: SearchResultTab,
    categories: List<BrowseCategory>,
    eras: List<BrowseCategory>,
    spotlightArtists: List<String>,
    isLoadingMore: Boolean,
    playbackState: PlaybackUiState,
    activeDownloads: Map<String, ActiveDownload>,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onSelectTab: (SearchResultTab) -> Unit,
    onLoadMore: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    contentBottomPadding: PaddingValues,
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp)
            .testTag("search_screen"),
    ) {
        Text(
            text = stringResource(R.string.nav_search),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(12.dp))

        // High-contrast Spotify-style Search Input
        TextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.search_placeholder),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.background,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("search_clear_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = MaterialTheme.colorScheme.background,
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    onSubmitSearch(query)
                    keyboardController?.hide()
                }
            ),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedTextColor = MaterialTheme.colorScheme.background,
                unfocusedTextColor = MaterialTheme.colorScheme.background,
                cursorColor = MaterialTheme.colorScheme.background,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("search_input"),
        )

        Spacer(modifier = Modifier.height(14.dp))

        when (uiState) {
            is SearchUiState.Idle -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        bottom = contentBottomPadding.calculateBottomPadding() + 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (eras.isNotEmpty()) {
                        item(key = "browse_eras_title") {
                            Text(
                                text = "Browse by Era (Old to New)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                        item(key = "browse_eras_row") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(eras, key = { "era_${it.title}" }) { era ->
                                    val baseColor = BrowseCategoryPalette[era.colorIndex % BrowseCategoryPalette.size]
                                    Surface(
                                        onClick = {
                                            onSubmitSearch(era.query)
                                            keyboardController?.hide()
                                        },
                                        color = baseColor.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("era_chip_${era.title.lowercase().replace(" ", "_")}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = era.title,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = era.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (spotlightArtists.isNotEmpty()) {
                        item(key = "spotlight_artists_title") {
                            Text(
                                text = "Spotlight New, Old & Global Artists",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                        item(key = "spotlight_artists_row") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(spotlightArtists, key = { it }) { artistName ->
                                    Surface(
                                        onClick = {
                                            onSubmitSearch(artistName)
                                            keyboardController?.hide()
                                        },
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("spotlight_artist_${artistName.lowercase().replace(" ", "_")}"),
                                    ) {
                                        Text(
                                            text = artistName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "browse_all_title") {
                        Text(
                            text = "Browse All Indian, Old & Worldwide Music",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp),
                        )
                    }

                    itemsIndexed(categories.chunked(2)) { _, pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { category ->
                                val baseColor = BrowseCategoryPalette[category.colorIndex % BrowseCategoryPalette.size]
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(baseColor, baseColor.copy(alpha = 0.72f))
                                            )
                                        )
                                        .clickable {
                                            onSubmitSearch(category.query)
                                            keyboardController?.hide()
                                        }
                                        .padding(14.dp)
                                        .testTag("browse_cat_${category.title.lowercase().replace(" ", "_")}"),
                                ) {
                                    Column(
                                        modifier = Modifier.align(Alignment.TopStart),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = category.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 2,
                                        )
                                        Text(
                                            text = category.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f),
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            is SearchUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is SearchUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = uiState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is SearchUiState.Results -> {
                // Songs / Albums / Artists Tab Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchResultTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val count = when (tab) {
                            SearchResultTab.SONGS -> uiState.bundle.songs.size
                            SearchResultTab.ALBUMS -> uiState.bundle.albums.size
                            SearchResultTab.ARTISTS -> uiState.bundle.artists.size
                        }
                        Surface(
                            onClick = { onSelectTab(tab) },
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("search_tab_${tab.name.lowercase()}"),
                        ) {
                            Text(
                                text = "${tab.label} ($count)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        bottom = contentBottomPadding.calculateBottomPadding() + 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    when (selectedTab) {
                        SearchResultTab.SONGS -> {
                            val songs = uiState.bundle.songs
                            if (songs.isEmpty()) {
                                item { EmptySearchTabNotice("No songs found for \"${uiState.bundle.query}\"") }
                            } else {
                                itemsIndexed(songs, key = { _, t -> "s_${t.id}" }) { index, track ->
                                    TrackRowItem(
                                        track = track,
                                        isCurrentTrack = playbackState.currentTrack?.id == track.id,
                                        isPlaying = playbackState.isPlaying,
                                        activeDownload = activeDownloads[track.id],
                                        onPlayClick = { onPlayTracks(songs, index) },
                                        onDownloadClick = { onToggleDownload(track) },
                                        onFavoriteClick = { onToggleFavorite(track) },
                                        onAddToPlaylistClick = { onAddToPlaylist(track) },
                                    )
                                }
                                if (uiState.bundle.hasMoreSongs) {
                                    item(key = "load_more_songs") {
                                        LoadMoreSearchButton(
                                            label = "Load More Songs",
                                            isLoading = isLoadingMore,
                                            onClick = onLoadMore,
                                        )
                                    }
                                }
                            }
                        }

                        SearchResultTab.ALBUMS -> {
                            val albums = uiState.bundle.albums
                            if (albums.isEmpty()) {
                                item { EmptySearchTabNotice("No albums found for \"${uiState.bundle.query}\"") }
                            } else {
                                items(albums, key = { "alb_${it.id}" }) { album ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onOpenAlbum(album.id) }
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                            .testTag("search_album_${album.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ArtworkImage(
                                            urlOrPath = album.artworkUrl,
                                            cornerRadius = 6.dp,
                                            modifier = Modifier.size(56.dp),
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = album.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = listOfNotNull("Album", album.artistName, album.year).joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (uiState.bundle.hasMoreAlbums) {
                                    item(key = "load_more_albums") {
                                        LoadMoreSearchButton(
                                            label = "Load More Albums",
                                            isLoading = isLoadingMore,
                                            onClick = onLoadMore,
                                        )
                                    }
                                }
                            }
                        }

                        SearchResultTab.ARTISTS -> {
                            val artists = uiState.bundle.artists
                            if (artists.isEmpty()) {
                                item { EmptySearchTabNotice("No artists found for \"${uiState.bundle.query}\"") }
                            } else {
                                items(artists, key = { "art_${it.id}" }) { artist ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onOpenArtist(artist.id) }
                                            .padding(horizontal = 8.dp, vertical = 8.dp)
                                            .testTag("search_artist_${artist.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ArtworkImage(
                                            urlOrPath = artist.artworkUrl,
                                            isCircular = true,
                                            modifier = Modifier.size(56.dp),
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = artist.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = artist.role,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (uiState.bundle.hasMoreArtists) {
                                    item(key = "load_more_artists") {
                                        LoadMoreSearchButton(
                                            label = "Load More Artists",
                                            isLoading = isLoadingMore,
                                            onClick = onLoadMore,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadMoreSearchButton(
    label: String,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        OutlinedButton(
            onClick = onClick,
            enabled = !isLoading,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("search_load_more_button"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = "Loading more…")
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}

@Composable
private fun EmptySearchTabNotice(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
