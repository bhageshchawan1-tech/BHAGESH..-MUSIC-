package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.PlaylistWithTracks
import com.example.model.Track
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.BrightLavender
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SoftViolet

@Composable
fun PlaylistDetailScreen(
  playlist: PlaylistWithTracks?,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  onBack: () -> Unit,
  onPlayTracks: (List<Track>, Int) -> Unit,
  onToggleFavorite: (Track) -> Unit,
  onAddToPlaylist: (Track) -> Unit,
  onPlayNext: (Track) -> Unit,
  onAddToQueue: (Track) -> Unit,
  onRemoveFromPlaylist: (String) -> Unit,
  bottomContentPadding: Dp,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxSize().padding(top = 12.dp).testTag("playlist_detail_screen")) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("playlist_back_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = BrightLavender)
      }
      Spacer(modifier = Modifier.width(4.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = playlist?.name ?: "Playlist",
          style = MaterialTheme.typography.headlineSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${playlist?.tracks?.size ?: 0} songs",
          style = MaterialTheme.typography.bodyMedium,
          color = MutedPlum,
        )
      }
    }

    val tracks = playlist?.tracks.orEmpty()
    if (tracks.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        EmptyStateCard(
          icon = Icons.AutoMirrored.Rounded.QueueMusic,
          title = "Playlist is Empty",
          subtitle = "Tap the three-dot menu on any song in Discover, Search, or Library to add it here.",
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomContentPadding + 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { onPlayTracks(tracks, 0) },
              colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Play All")
            }
            OutlinedButton(
              onClick = { onPlayTracks(tracks.shuffled(), 0) },
              border = BorderStroke(1.dp, GlassBorder),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = SoftViolet)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Shuffle", color = BrightLavender)
            }
          }
        }
        itemsIndexed(tracks, key = { _, t -> "pl_${t.id}" }) { index, track ->
          TrackRowItem(
            track = track,
            isCurrentTrack = track.id == currentTrackId,
            isPlaying = isPlaying,
            isFavorite = favoriteIds.contains(track.id),
            onClick = { onPlayTracks(tracks, index) },
            onToggleFavorite = { onToggleFavorite(track) },
            onAddToPlaylist = { onAddToPlaylist(track) },
            onPlayNext = { onPlayNext(track) },
            onAddToQueue = { onAddToQueue(track) },
            onRemoveFromPlaylist = { onRemoveFromPlaylist(track.id) },
          )
        }
      }
    }
  }
}
