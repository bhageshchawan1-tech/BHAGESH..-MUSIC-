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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.LibraryUiState
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.PlaylistSummary
import com.example.model.Track
import com.example.ui.components.ArtistOrAlbumCard
import com.example.ui.components.CollectionTracksSheet
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.BrightLavender
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MidnightCard
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.RadiantOrchid
import com.example.ui.theme.SoftViolet

private enum class LibraryTab(val label: String) {
  SONGS("Device Songs"),
  FAVORITES("Favorites"),
  PLAYLISTS("Playlists"),
  ALBUMS("Albums"),
  ARTISTS("Artists"),
}

@Composable
fun LibraryScreen(
  libraryState: LibraryUiState,
  favorites: List<Track>,
  playlists: List<PlaylistSummary>,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  onRequestAudioPermission: () -> Unit,
  onPickAudioFile: () -> Unit,
  onRefreshLocal: () -> Unit,
  onPlayTracks: (List<Track>, Int) -> Unit,
  onToggleFavorite: (Track) -> Unit,
  onAddToPlaylist: (Track) -> Unit,
  onPlayNext: (Track) -> Unit,
  onAddToQueue: (Track) -> Unit,
  onCreatePlaylist: (String) -> Unit,
  onRenamePlaylist: (Long, String) -> Unit,
  onDeletePlaylist: (Long) -> Unit,
  onOpenPlaylist: (Long) -> Unit,
  bottomContentPadding: Dp,
  modifier: Modifier = Modifier,
) {
  var selectedTab by remember { mutableStateOf(LibraryTab.SONGS) }
  var showCreatePlaylist by remember { mutableStateOf(false) }
  var renamingPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }
  var selectedArtist by remember { mutableStateOf<ArtistSummary?>(null) }
  var selectedAlbum by remember { mutableStateOf<AlbumSummary?>(null) }

  Column(
    modifier = modifier.fillMaxSize().padding(top = 14.dp).testTag("library_screen"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = "Your Library",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "${libraryState.localTracks.size} offline • ${favorites.size} favorites • ${playlists.size} playlists",
          style = MaterialTheme.typography.bodyMedium,
          color = MutedPlum,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(
          onClick = onPickAudioFile,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("pick_audio_file_button"),
        ) {
          Icon(Icons.Rounded.AudioFile, contentDescription = "Pick audio file", tint = SoftViolet)
        }
        IconButton(
          onClick = onRefreshLocal,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_local_button"),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = "Scan device audio", tint = BrightLavender)
        }
      }
    }

    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(LibraryTab.entries) { tab ->
        val selected = selectedTab == tab
        FilterChip(
          selected = selected,
          onClick = { selectedTab = tab },
          label = { Text(tab.label) },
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
          modifier = Modifier.testTag("library_tab_${tab.name}"),
        )
      }
    }

    when (selectedTab) {
      LibraryTab.SONGS -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding + 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (!libraryState.hasAudioPermission) {
            item {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ElevatedCard.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(20.dp),
              ) {
                Column(
                  modifier = Modifier.padding(18.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = RadiantOrchid)
                    Text(
                      text = "Access Offline Device Music",
                      style = MaterialTheme.typography.titleMedium,
                    )
                  }
                  Text(
                    text =
                      "Grant audio access to automatically scan MP3, FLAC, AAC, and M4A tracks stored on your phone, or pick any file directly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedPlum,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                      onClick = onRequestAudioPermission,
                      colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                      modifier =
                        Modifier.minimumInteractiveComponentSize()
                          .testTag("grant_audio_permission_button"),
                    ) {
                      Text("Allow Audio Access")
                    }
                    OutlinedButton(
                      onClick = onPickAudioFile,
                      border = BorderStroke(1.dp, GlassBorder),
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Text("Open File", color = BrightLavender)
                    }
                  }
                }
              }
            }
          } else if (libraryState.isScanningLocal) {
            item {
              Box(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator(color = NeonViolet)
              }
            }
          } else if (libraryState.localTracks.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Rounded.MusicNote,
                title = "No Audio Files Found",
                subtitle = "Add MP3 or FLAC files to your phone's Music folder or open a file directly.",
                actionLabel = "Pick Audio File",
                onAction = onPickAudioFile,
              )
            }
          } else {
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Button(
                  onClick = { onPlayTracks(libraryState.localTracks, 0) },
                  colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Play All")
                }
                OutlinedButton(
                  onClick = { onPlayTracks(libraryState.localTracks.shuffled(), 0) },
                  border = BorderStroke(1.dp, GlassBorder),
                  modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = SoftViolet)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Shuffle", color = BrightLavender)
                }
              }
            }

            itemsIndexed(libraryState.localTracks, key = { _, t -> t.id }) { index, track ->
              TrackRowItem(
                track = track,
                isCurrentTrack = track.id == currentTrackId,
                isPlaying = isPlaying,
                isFavorite = favoriteIds.contains(track.id),
                onClick = { onPlayTracks(libraryState.localTracks, index) },
                onToggleFavorite = { onToggleFavorite(track) },
                onAddToPlaylist = { onAddToPlaylist(track) },
                onPlayNext = { onPlayNext(track) },
                onAddToQueue = { onAddToQueue(track) },
              )
            }
          }
        }
      }

      LibraryTab.FAVORITES -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding + 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (favorites.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Rounded.Favorite,
                title = "No Favorites Yet",
                subtitle = "Tap the heart icon on any online stream or offline song to save it here.",
              )
            }
          } else {
            item {
              Button(
                onClick = { onPlayTracks(favorites, 0) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play Favorites (${favorites.size})")
              }
            }
            itemsIndexed(favorites, key = { _, t -> "fav_${t.id}" }) { index, track ->
              TrackRowItem(
                track = track,
                isCurrentTrack = track.id == currentTrackId,
                isPlaying = isPlaying,
                isFavorite = true,
                onClick = { onPlayTracks(favorites, index) },
                onToggleFavorite = { onToggleFavorite(track) },
                onAddToPlaylist = { onAddToPlaylist(track) },
                onPlayNext = { onPlayNext(track) },
                onAddToQueue = { onAddToQueue(track) },
              )
            }
          }
        }
      }

      LibraryTab.PLAYLISTS -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding + 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            Button(
              onClick = { showCreatePlaylist = true },
              colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
              shape = RoundedCornerShape(16.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .height(52.dp)
                  .testTag("create_playlist_button"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Create New Playlist")
            }
          }

          if (playlists.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                title = "No Playlists Created",
                subtitle = "Create custom playlists mixing both online streaming hits and your offline library.",
              )
            }
          } else {
            items(playlists, key = { it.id }) { pl ->
              PlaylistCardItem(
                playlist = pl,
                onClick = { onOpenPlaylist(pl.id) },
                onRename = { renamingPlaylist = pl },
                onDelete = { onDeletePlaylist(pl.id) },
              )
            }
          }
        }
      }

      LibraryTab.ALBUMS -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding + 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (libraryState.localAlbums.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Rounded.Album,
                title = "No Offline Albums Yet",
                subtitle =
                  if (libraryState.hasAudioPermission) "No local albums scanned on device."
                  else "Allow audio permission to browse albums stored on your phone.",
                actionLabel = if (!libraryState.hasAudioPermission) "Allow Audio Access" else null,
                onAction = if (!libraryState.hasAudioPermission) onRequestAudioPermission else null,
              )
            }
          } else {
            items(libraryState.localAlbums, key = { "${it.name}::${it.artist}" }) { album ->
              ArtistOrAlbumCard(
                title = album.name,
                subtitle = "${album.artist} • ${album.trackCount} songs",
                artworkUri = album.artworkUri,
                isAlbum = true,
                onClick = { selectedAlbum = album },
              )
            }
          }
        }
      }

      LibraryTab.ARTISTS -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomContentPadding + 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (libraryState.localArtists.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Rounded.Person,
                title = "No Offline Artists Yet",
                subtitle =
                  if (libraryState.hasAudioPermission) "No local artists scanned on device."
                  else "Allow audio permission to browse artists stored on your phone.",
                actionLabel = if (!libraryState.hasAudioPermission) "Allow Audio Access" else null,
                onAction = if (!libraryState.hasAudioPermission) onRequestAudioPermission else null,
              )
            }
          } else {
            items(libraryState.localArtists, key = { it.name }) { artist ->
              ArtistOrAlbumCard(
                title = artist.name,
                subtitle = "${artist.trackCount} songs",
                artworkUri = artist.artworkUri,
                isAlbum = false,
                onClick = { selectedArtist = artist },
              )
            }
          }
        }
      }
    }
  }

  if (showCreatePlaylist) {
    CreatePlaylistDialog(
      onDismiss = { showCreatePlaylist = false },
      onCreate = { name ->
        showCreatePlaylist = false
        onCreatePlaylist(name)
      },
    )
  }

  renamingPlaylist?.let { pl ->
    CreatePlaylistDialog(
      initialName = pl.name,
      title = "Rename Playlist",
      confirmLabel = "Save",
      onDismiss = { renamingPlaylist = null },
      onCreate = { newName ->
        renamingPlaylist = null
        onRenamePlaylist(pl.id, newName)
      },
    )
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

@Composable
private fun PlaylistCardItem(
  playlist: PlaylistSummary,
  onClick: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .testTag("playlist_card_${playlist.id}"),
    color = MidnightCard.copy(alpha = 0.85f),
    border = BorderStroke(0.75.dp, GlassBorder.copy(alpha = 0.5f)),
    shape = RoundedCornerShape(18.dp),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(contentAlignment = Alignment.Center) {
        TrackArtwork(
          artworkUri = playlist.coverArtUri,
          contentDescription = playlist.name,
          modifier = Modifier.size(56.dp),
          cornerRadius = 14.dp,
        )
        if (playlist.coverArtUri.isNullOrBlank()) {
          Box(
            modifier =
              Modifier.size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                  Brush.linearGradient(
                    listOf(NeonViolet.copy(alpha = 0.35f), RadiantOrchid.copy(alpha = 0.25f))
                  )
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = BrightLavender)
          }
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = playlist.name,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${playlist.trackCount} songs",
          style = MaterialTheme.typography.bodyMedium,
          color = MutedPlum,
        )
      }
      Box {
        IconButton(
          onClick = { menuExpanded = true },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Rounded.MoreVert, contentDescription = "Playlist options", tint = MutedPlum)
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
          DropdownMenuItem(
            text = { Text("Rename") },
            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onRename()
            },
          )
          DropdownMenuItem(
            text = { Text("Delete") },
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onDelete()
            },
          )
        }
      }
    }
  }
}
