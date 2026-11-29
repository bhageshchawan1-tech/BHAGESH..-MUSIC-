package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.SearchUiState
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.Track
import com.example.ui.components.ArtistOrAlbumCard
import com.example.ui.components.CollectionTracksSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.NeonViolet

private enum class SearchFilter(val label: String) {
  ALL("All"),
  ONLINE("Online"),
  LOCAL("On Device"),
  ARTISTS("Artists"),
  ALBUMS("Albums"),
}

@Composable
fun SearchScreen(
  state: SearchUiState,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  onQueryChange: (String) -> Unit,
  onSubmitSearch: () -> Unit,
  onPlayTracks: (List<Track>, Int) -> Unit,
  onToggleFavorite: (Track) -> Unit,
  onAddToPlaylist: (Track) -> Unit,
  onPlayNext: (Track) -> Unit,
  onAddToQueue: (Track) -> Unit,
  bottomContentPadding: Dp,
  modifier: Modifier = Modifier,
) {
  var activeFilter by remember { mutableStateOf(SearchFilter.ALL) }
  var selectedArtist by remember { mutableStateOf<ArtistSummary?>(null) }
  var selectedAlbum by remember { mutableStateOf<AlbumSummary?>(null) }

  Column(
    modifier = modifier.fillMaxSize().padding(top = 14.dp).testTag("search_screen"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "Search",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      OutlinedTextField(
        value = state.query,
        onValueChange = onQueryChange,
        placeholder = { Text("Songs, artists, albums (online & phone)") },
        leadingIcon = {
          Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonViolet)
        },
        trailingIcon = {
          if (state.query.isNotEmpty()) {
            IconButton(
              onClick = { onQueryChange("") },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_search_button"),
            ) {
              Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = MutedPlum)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeonViolet,
            unfocusedBorderColor = GlassBorder,
            focusedContainerColor = MidnightCard,
            unfocusedContainerColor = MidnightCard,
          ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
        modifier = Modifier.fillMaxWidth().testTag("search_input"),
      )
    }

    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(SearchFilter.entries) { filter ->
        val selected = activeFilter == filter
        FilterChip(
          selected = selected,
          onClick = { activeFilter = filter },
          label = { Text(filter.label) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = ElectricPurple,
              selectedLabelColor = Color.White,
              containerColor = MidnightCard,
              labelColor = MutedPlum,
            ),
          border =
            FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = selected,
              borderColor = GlassBorder.copy(alpha = 0.5f),
              selectedBorderColor = NeonViolet,
            ),
          modifier = Modifier.testTag("search_filter_${filter.name}"),
        )
      }
    }

    if (state.query.isBlank()) {
      Box(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 24.dp),
        contentAlignment = Alignment.TopCenter,
      ) {
        EmptyStateCard(
          icon = Icons.Rounded.Search,
          title = "Search Everywhere",
          subtitle =
            "Find trending online tracks, public domain recordings, or songs saved on your phone storage by title, artist, or album.",
        )
      }
    } else if (state.isSearching) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = NeonViolet)
      }
    } else {
      val onlineTracks = state.bundle.onlineTracks
      val localTracks = state.bundle.localTracks
      val artists = state.bundle.artists
      val albums = state.bundle.albums

      val displayedTracks =
        when (activeFilter) {
          SearchFilter.ALL -> localTracks + onlineTracks
          SearchFilter.ONLINE -> onlineTracks
          SearchFilter.LOCAL -> localTracks
          SearchFilter.ARTISTS,
          SearchFilter.ALBUMS -> emptyList()
        }

      val hasNoResults =
        when (activeFilter) {
          SearchFilter.ARTISTS -> artists.isEmpty()
          SearchFilter.ALBUMS -> albums.isEmpty()
          else -> displayedTracks.isEmpty() && artists.isEmpty() && albums.isEmpty()
        }

      if (hasNoResults) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
          EmptyStateCard(
            icon = Icons.Rounded.Search,
            title = "No Matches Found",
            subtitle =
              state.bundle.errorMessage
                ?: "Try another song title, artist name, or album keyword.",
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding + 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (activeFilter == SearchFilter.ARTISTS || (activeFilter == SearchFilter.ALL && artists.isNotEmpty())) {
            item {
              SectionHeader(title = "Artists (${artists.size})")
            }
            items(
              items = if (activeFilter == SearchFilter.ALL) artists.take(4) else artists,
              key = { "artist_${it.name}" },
            ) { artist ->
              ArtistOrAlbumCard(
                title = artist.name,
                subtitle = "${artist.trackCount} songs",
                artworkUri = artist.artworkUri,
                isAlbum = false,
                onClick = { selectedArtist = artist },
              )
            }
          }

          if (activeFilter == SearchFilter.ALBUMS || (activeFilter == SearchFilter.ALL && albums.isNotEmpty())) {
            item {
              SectionHeader(title = "Albums (${albums.size})")
            }
            items(
              items = if (activeFilter == SearchFilter.ALL) albums.take(4) else albums,
              key = { "album_${it.name}::${it.artist}" },
            ) { album ->
              ArtistOrAlbumCard(
                title = album.name,
                subtitle = "${album.artist} • ${album.trackCount} songs",
                artworkUri = album.artworkUri,
                isAlbum = true,
                onClick = { selectedAlbum = album },
              )
            }
          }

          if (displayedTracks.isNotEmpty()) {
            item {
              SectionHeader(title = "Songs (${displayedTracks.size})")
            }
            itemsIndexed(displayedTracks, key = { _, t -> "srch_${t.id}" }) { index, track ->
              TrackRowItem(
                track = track,
                isCurrentTrack = track.id == currentTrackId,
                isPlaying = isPlaying,
                isFavorite = favoriteIds.contains(track.id),
                onClick = { onPlayTracks(displayedTracks, index) },
                onToggleFavorite = { onToggleFavorite(track) },
                onAddToPlaylist = { onAddToPlaylist(track) },
                onPlayNext = { onPlayNext(track) },
                onAddToQueue = { onAddToQueue(track) },
              )
            }
          }
        }
      }
    }
  }

  selectedArtist?.let { artist ->
    CollectionTracksSheet(
      title = artist.name,
      subtitle = "Artist",
      artworkUri = artist.artworkUri,
      tracks = artist.tracks,
      currentTrackId = currentTrackId,
      isPlaying = isPlaying,
      favoriteIds = favoriteIds,
      onDismiss = { selectedArtist = null },
      onPlayAll = { idx ->
        onPlayTracks(artist.tracks, idx)
        selectedArtist = null
      },
      onToggleFavorite = onToggleFavorite,
      onAddToPlaylist = onAddToPlaylist,
      onPlayNext = onPlayNext,
      onAddToQueue = onAddToQueue,
    )
  }

  selectedAlbum?.let { album ->
    CollectionTracksSheet(
      title = album.name,
      subtitle = album.artist,
      artworkUri = album.artworkUri,
      tracks = album.tracks,
      currentTrackId = currentTrackId,
      isPlaying = isPlaying,
      favoriteIds = favoriteIds,
      onDismiss = { selectedAlbum = null },
      onPlayAll = { idx ->
        onPlayTracks(album.tracks, idx)
        selectedAlbum = null
      },
      onToggleFavorite = onToggleFavorite,
      onAddToPlaylist = onAddToPlaylist,
      onPlayNext = onPlayNext,
      onAddToQueue = onAddToQueue,
    )
  }
}
